package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.PhantomApp
import com.example.data.AppEntry
import com.example.data.AppUpdater
import com.example.data.BackupManager
import com.example.data.ClipboardClearTimer
import com.example.data.ClockStyleOption
import com.example.data.CommandActionType
import com.example.data.CommandResult
import com.example.data.CustomAppOverride
import com.example.data.DisguiseIcon
import com.example.data.EdgePanelSide
import com.example.data.GestureAction
import com.example.data.HardwareProfileDetector
import com.example.data.IconShapeOption
import com.example.data.IconSizeOption
import com.example.data.IconStyleOption
import com.example.data.IntruderLogEntry
import com.example.data.LauncherUiState
import com.example.data.LuxuryThemeOption
import com.example.data.NotificationCloakMode
import com.example.data.OverlayScreen
import com.example.data.PanicSensitivity
import com.example.data.PerformanceMode
import com.example.data.RawAppInfo
import com.example.data.RelockTimer
import com.example.data.SecurityUtils
import com.example.data.StoredLauncherData
import com.example.data.UpdateUiState
import com.example.data.VaultAuthMode
import com.example.data.VaultNote
import com.example.service.FlashlightHelper
import com.example.service.FloatingBubbleOverlayManager
import com.example.service.IntruderCameraCapture
import com.example.service.PermissionHelper
import com.example.service.PhantomAccessibilityService
import com.example.service.PrivacyBlindOverlayManager
import com.example.ui.theme.extractWallpaperAccent
import com.example.ui.theme.resolveLuxuryPalette
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as PhantomApp
    private val prefsRepo = app.container.preferencesRepository
    private val notesRepo = app.container.notesVaultRepository
    private val vaultAlertsRepo = app.container.vaultAlertsRepository
    private val focusTracker = app.container.focusUsageTracker
    private val clipboardGuard = app.container.clipboardGuard
    private val appRepo = app.container.appRepository
    val iconCache = app.container.iconCache
    private val unlockSessions = app.container.unlockSessions

    private val _uiState = MutableStateFlow(LauncherUiState())
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    private var lastLoadedEpoch = 0
    private var lastPerformanceMode: PerformanceMode? = null
    private var lastThemeOption: LuxuryThemeOption? = null
    private var awaitingOverlayPermissionForBubble: AppEntry? = null

    init {
        refreshPermissions()
        viewModelScope.launch(Dispatchers.IO) {
            val snap = prefsRepo.getSnapshot()
            val profile = HardwareProfileDetector.detect(getApplication(), snap.performanceMode)
            lastPerformanceMode = snap.performanceMode
            lastThemeOption = snap.luxuryTheme
            iconCache.setUltraMode(profile.effectiveUltra)
            val wallpaperArgb = extractWallpaperAccent(getApplication())?.toArgb()
            _uiState.update {
                it.copy(
                    hardwareProfile = profile,
                    wallpaperAccentArgb = wallpaperArgb,
                )
            }

            val apps = appRepo.indexInstalledApps()
            seedInitialDockAndFavorites(apps)
            appRepo.warmInitialIcons(apps, limit = 24)
            prefsRepo.loadIntruderLogs()
            prefsRepo.loadLaunchCounts()
            notesRepo.loadDecoyNotes()
            vaultAlertsRepo.loadAlerts()
            focusTracker.loadToday()
            val cacheKb = iconCache.getDiskCacheSizeKb()
            _uiState.update { it.copy(iconCacheSizeKb = cacheKb) }
            // Silent auto-update check at most once every 12h when online
            val elapsed = System.currentTimeMillis() - snap.lastUpdateCheckMillis
            if (elapsed >= AppUpdater.AUTO_CHECK_INTERVAL_MS &&
                PermissionHelper.isNetworkAvailable(getApplication())
            ) {
                checkForUpdates(manual = false)
            }
        }

        viewModelScope.launch(Dispatchers.IO) {
            appRepo.refreshTrigger.collect { ts ->
                if (ts > 0L) {
                    appRepo.indexInstalledApps()
                }
            }
        }

        // Combine all lightweight state flows into one immutable UI snapshot off main thread
        viewModelScope.launch(Dispatchers.Default) {
            combine(
                appRepo.rawApps,
                prefsRepo.dataFlow,
                prefsRepo.intruderLogsFlow,
                prefsRepo.launchCountsFlow,
                notesRepo.realNotesFlow,
            ) { rawApps, stored, logs, launchCounts, realNotes ->
                buildUiSnapshot(
                    rawApps = rawApps,
                    stored = stored,
                    logs = logs,
                    launchCounts = launchCounts,
                    realNotes = realNotes,
                    decoyNotes = notesRepo.decoyNotesFlow.value,
                )
            }.collect { computed ->
                val mode = computed.settings.performanceMode
                val theme = computed.settings.luxuryTheme
                if (mode != lastPerformanceMode) {
                    lastPerformanceMode = mode
                    val updatedProfile = HardwareProfileDetector.detect(getApplication(), mode)
                    iconCache.setUltraMode(updatedProfile.effectiveUltra)
                    _uiState.update { it.copy(hardwareProfile = updatedProfile) }
                }
                clipboardGuard.updateTimerSetting(computed.settings.clipboardClearTimer)
                if (theme != lastThemeOption) {
                    lastThemeOption = theme
                    if (theme == LuxuryThemeOption.WALLPAPER_SYNC) {
                        viewModelScope.launch(Dispatchers.IO) {
                            val argb = extractWallpaperAccent(getApplication())?.toArgb()
                            _uiState.update { it.copy(wallpaperAccentArgb = argb) }
                        }
                    }
                }
                _uiState.update { current ->
                    current.copy(
                        isLoading = computed.isLoading,
                        visibleApps = computed.visibleApps,
                        frequentApps = computed.frequentApps,
                        homeFavorites = computed.homeFavorites,
                        dockApps = computed.dockApps,
                        hiddenApps = computed.hiddenApps,
                        allInstalledApps = computed.allInstalledApps,
                        realNotes = computed.realNotes,
                        decoyNotes = computed.decoyNotes,
                        settings = computed.settings,
                        intruderLogs = computed.intruderLogs,
                    )
                }
            }
        }

        // Also react independently when decoy notes, vault alerts, or focus usage change
        viewModelScope.launch(Dispatchers.Default) {
            notesRepo.decoyNotesFlow.collect { decoy ->
                _uiState.update { it.copy(decoyNotes = decoy) }
            }
        }

        viewModelScope.launch(Dispatchers.Default) {
            vaultAlertsRepo.alertsFlow.collect { alerts ->
                _uiState.update { it.copy(vaultAlerts = alerts) }
            }
        }

        viewModelScope.launch(Dispatchers.Default) {
            focusTracker.usageMinutesFlow.collect { usage ->
                _uiState.update { it.copy(focusUsageTodayMin = usage) }
            }
        }

        viewModelScope.launch(Dispatchers.Default) {
            clipboardGuard.remainingSeconds.collect { left ->
                _uiState.update { it.copy(clipboardCountdownSec = left) }
            }
        }

        viewModelScope.launch(Dispatchers.Default) {
            PrivacyBlindOverlayManager.isActive.collect { active ->
                _uiState.update { it.copy(isPrivacyBlindActive = active) }
            }
        }
    }

    fun onForegroundResume() {
        clipboardGuard.attachForegroundListener()
        refreshPermissions()
        val pending = awaitingOverlayPermissionForBubble
        if (pending != null) {
            awaitingOverlayPermissionForBubble = null
            if (Settings.canDrawOverlays(getApplication())) {
                createAndShowBubble(pending)
            }
        }
    }

    fun onForegroundPause() {
        clipboardGuard.detachForegroundListener()
    }

    private suspend fun seedInitialDockAndFavorites(rawApps: List<RawAppInfo>) {
        if (rawApps.isEmpty()) return
        val preferredDock = listOf("dialer", "phone", "message", "sms", "browser", "chrome", "camera", "gallery", "photo")
        val dockMatches = mutableListOf<String>()
        for (keyword in preferredDock) {
            if (dockMatches.size >= 4) break
            val match = rawApps.firstOrNull {
                it.packageName !in dockMatches &&
                    (it.label.contains(keyword, ignoreCase = true) ||
                        it.packageName.contains(keyword, ignoreCase = true))
            }
            if (match != null) dockMatches.add(match.packageName)
        }
        val finalDock = if (dockMatches.isNotEmpty()) dockMatches else rawApps.take(4).map { it.packageName }
        prefsRepo.setDockDefaultsIfEmpty(finalDock)

        val remainingFavs = rawApps.map { it.packageName }.filter { it !in finalDock }.take(8)
        prefsRepo.setFavoritesDefaultsIfEmpty(remainingFavs)
    }

    private fun buildUiSnapshot(
        rawApps: List<RawAppInfo>,
        stored: StoredLauncherData,
        logs: List<IntruderLogEntry>,
        launchCounts: Map<String, Int>,
        realNotes: List<VaultNote>,
        decoyNotes: List<VaultNote>,
    ): LauncherUiState {
        val allEntries = rawApps.map { raw ->
            val override = stored.customOverrides[raw.packageName]
            val display = override?.customName?.takeIf { it.isNotBlank() } ?: raw.label
            val firstChar = display.firstOrNull()?.uppercaseChar()?.let { ch ->
                if (ch in 'A'..'Z') ch.toString() else "#"
            } ?: "#"
            AppEntry(
                packageName = raw.packageName,
                activityName = raw.activityName,
                originalLabel = raw.label,
                displayLabel = display,
                sortLetter = firstChar,
                disguiseIconKey = override?.disguiseIconKey,
                customIconPath = override?.customIconPath,
                isHidden = raw.packageName in stored.hiddenPackages,
                isLocked = raw.packageName in stored.lockedPackages,
                isGuestShielded = raw.packageName in stored.guestShieldPackages,
                isDocked = raw.packageName in stored.dockPackages,
                isFavorite = raw.packageName in stored.favoritePackages,
                iconVersion = lastLoadedEpoch,
            )
        }.sortedBy { it.displayLabel.lowercase() }

        val byPackage = allEntries.associateBy { it.packageName }

        val visible = allEntries.filter { entry ->
            !entry.isHidden && !(stored.guestShieldActive && entry.isGuestShielded)
        }

        val visibleSet = visible.mapTo(HashSet()) { it.packageName }
        val frequent = launchCounts.entries
            .asSequence()
            .filter { it.value > 0 && it.key in visibleSet }
            .sortedByDescending { it.value }
            .take(5)
            .mapNotNull { byPackage[it.key] }
            .toList()

        val dock = stored.dockPackages.mapNotNull { pkg ->
            byPackage[pkg]?.takeIf { it.packageName in visibleSet }
        }
        val favorites = stored.favoritePackages.mapNotNull { pkg ->
            byPackage[pkg]?.takeIf { it.packageName in visibleSet }
        }
        val hidden = allEntries.filter { it.isHidden }

        return LauncherUiState(
            isLoading = rawApps.isEmpty(),
            visibleApps = visible,
            frequentApps = frequent,
            homeFavorites = favorites,
            dockApps = dock,
            hiddenApps = hidden,
            allInstalledApps = allEntries,
            realNotes = realNotes,
            decoyNotes = decoyNotes,
            settings = stored.toSecuritySettings(),
            intruderLogs = logs,
        )
    }

    fun refreshPermissions() {
        val status = PermissionHelper.checkAllPermissions(getApplication())
        _uiState.update { it.copy(permissions = status) }
    }

    fun navigateTo(screen: OverlayScreen) {
        _uiState.update {
            it.copy(
                currentScreen = screen,
                pinErrorMessage = null,
                wrongPinCount = 0,
                selectedApp = if (screen != OverlayScreen.HOME && screen != OverlayScreen.DRAWER) null else it.selectedApp,
            )
        }
        if (screen == OverlayScreen.CONTROL_CENTER) {
            refreshPermissions()
            viewModelScope.launch(Dispatchers.IO) {
                val kb = iconCache.getDiskCacheSizeKb()
                _uiState.update { it.copy(iconCacheSizeKb = kb) }
            }
        }
    }

    fun navigateHome() {
        navigateTo(OverlayScreen.HOME)
    }

    fun selectAppForContextMenu(appEntry: AppEntry?) {
        _uiState.update { it.copy(selectedApp = appEntry) }
    }

    fun launchApp(packageName: String) {
        if (packageName == app.packageName) {
            navigateTo(OverlayScreen.CONTROL_CENTER)
            return
        }
        val ok = appRepo.launchApp(packageName)
        if (ok) {
            viewModelScope.launch(Dispatchers.IO) {
                prefsRepo.recordAppLaunch(packageName)
            }
        } else {
            postStatus("Unable to launch app")
        }
    }

    fun openAppInfo(packageName: String) {
        _uiState.update { it.copy(selectedApp = null) }
        appRepo.openAppInfo(packageName)
    }

    fun requestUninstall(packageName: String) {
        _uiState.update { it.copy(selectedApp = null) }
        appRepo.requestUninstall(packageName)
    }

    fun shareAppApk(appEntry: AppEntry) {
        _uiState.update { it.copy(selectedApp = null) }
        postStatus("Preparing ${appEntry.displayLabel} APK…")
        viewModelScope.launch {
            val result = appRepo.shareAppApk(appEntry.packageName, appEntry.displayLabel)
            result.onFailure { err ->
                postStatus(err.message ?: "Unable to share this app")
            }
        }
    }

    fun openAppAsBubble(appEntry: AppEntry) {
        _uiState.update { it.copy(selectedApp = null) }
        if (appEntry.packageName == app.packageName) {
            postStatus("Floating bubbles are for other apps")
            return
        }
        if (!Settings.canDrawOverlays(getApplication())) {
            _uiState.update { it.copy(pendingBubblePermissionApp = appEntry) }
            return
        }
        createAndShowBubble(appEntry)
    }

    fun dismissBubblePermissionDialog() {
        awaitingOverlayPermissionForBubble = null
        _uiState.update { it.copy(pendingBubblePermissionApp = null) }
    }

    fun confirmEnableBubbleOverlay() {
        val pending = _uiState.value.pendingBubblePermissionApp
        awaitingOverlayPermissionForBubble = pending
        _uiState.update { it.copy(pendingBubblePermissionApp = null) }
        PermissionHelper.openOverlaySettings(getApplication())
    }

    private fun createAndShowBubble(appEntry: AppEntry) {
        val snapshot = _uiState.value
        val accentArgb = resolveLuxuryPalette(
            snapshot.settings.luxuryTheme,
            snapshot.wallpaperAccentArgb?.let { Color(it) },
        ).accent.toArgb()
        val iconStyle = snapshot.settings.iconStyle

        viewModelScope.launch(Dispatchers.IO) {
            val iconBitmap = runCatching {
                iconCache.loadIcon(
                    packageName = appEntry.packageName,
                    customIconPath = appEntry.customIconPath,
                    style = iconStyle,
                    accentArgb = accentArgb,
                )?.asAndroidBitmap()
            }.getOrNull()

            withContext(Dispatchers.Main) {
                val shown = FloatingBubbleOverlayManager.addOrFocusBubble(
                    context = app,
                    packageName = appEntry.packageName,
                    label = appEntry.displayLabel,
                    iconBitmap = iconBitmap,
                    accentArgb = accentArgb,
                    onTapLaunch = { targetPkg ->
                        launchBubbleTarget(targetPkg)
                    },
                    onAddRequested = {
                        val openDrawerIntent = Intent(app, com.example.MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                            putExtra(FloatingBubbleOverlayManager.EXTRA_OPEN_DRAWER, true)
                        }
                        runCatching { app.startActivity(openDrawerIntent) }
                    },
                    onStatus = { msg -> postStatus(msg) },
                )
                if (!shown) {
                    postStatus("Allow 'Display over other apps' to use bubbles")
                    return@withContext
                }
                val result = FloatingBubbleOverlayManager.launchInFreeformWindow(app, appEntry.packageName)
                when (result) {
                    FloatingBubbleOverlayManager.FreeformLaunchResult.FreeformAttempted -> {
                        viewModelScope.launch(Dispatchers.IO) {
                            prefsRepo.recordAppLaunch(appEntry.packageName)
                        }
                        if (!FloatingBubbleOverlayManager.isFreeformAdvertised(app)) {
                            postStatus("If full screen, turn on 'Enable freeform windows' in Developer Options")
                        }
                    }
                    FloatingBubbleOverlayManager.FreeformLaunchResult.StandardFallback -> {
                        viewModelScope.launch(Dispatchers.IO) {
                            prefsRepo.recordAppLaunch(appEntry.packageName)
                        }
                        postStatus("Opened ${appEntry.displayLabel} (OS blocked freeform popup)")
                    }
                    FloatingBubbleOverlayManager.FreeformLaunchResult.Failed -> {
                        postStatus("Unable to launch ${appEntry.displayLabel}")
                    }
                }
            }
        }
    }

    private fun launchBubbleTarget(targetPkg: String) {
        val result = FloatingBubbleOverlayManager.launchInFreeformWindow(app, targetPkg)
        when (result) {
            FloatingBubbleOverlayManager.FreeformLaunchResult.FreeformAttempted,
            FloatingBubbleOverlayManager.FreeformLaunchResult.StandardFallback,
            -> {
                viewModelScope.launch(Dispatchers.IO) {
                    prefsRepo.recordAppLaunch(targetPkg)
                }
            }
            FloatingBubbleOverlayManager.FreeformLaunchResult.Failed -> {
                postStatus("Unable to launch app")
            }
        }
    }

    // --- v2.0 Blackout Curtain & Invisible Home Gestures ---

    fun activateBlackoutCurtain() {
        _uiState.update { it.copy(isBlackoutActive = true, selectedApp = null) }
    }

    fun exitBlackoutCurtain() {
        _uiState.update { it.copy(isBlackoutActive = false) }
    }

    fun handleDoubleTapEmptySpace() {
        if (!_uiState.value.settings.doubleTapToLockEnabled) return
        val svc = PhantomAccessibilityService.instance
        if (svc != null) {
            svc.lockScreenOnly()
        } else {
            postStatus("Enable Accessibility Service for double-tap lock")
        }
    }

    fun handleSwipeLeftHome() {
        val s = _uiState.value.settings
        executeGestureAction(s.swipeLeftAction, s.swipeLeftAppPackage)
    }

    fun handleSwipeRightHome() {
        val s = _uiState.value.settings
        executeGestureAction(s.swipeRightAction, s.swipeRightAppPackage)
    }

    private fun executeGestureAction(action: GestureAction, targetPackage: String?) {
        when (action) {
            GestureAction.NONE -> Unit
            GestureAction.TOGGLE_GUEST_SHIELD -> onGuestShieldToggleClicked()
            GestureAction.BLACKOUT_CURTAIN -> activateBlackoutCurtain()
            GestureAction.TOGGLE_FLASHLIGHT -> toggleFlashlight()
            GestureAction.EXPAND_NOTIFICATIONS -> {
                val svc = PhantomAccessibilityService.instance
                if (svc != null) {
                    svc.expandNotifications()
                } else {
                    postStatus("Enable Accessibility Service to expand notifications")
                }
            }
            GestureAction.LAUNCH_APP -> {
                if (!targetPackage.isNullOrBlank()) {
                    launchApp(targetPackage)
                } else {
                    postStatus("Select an app for this gesture in Phantom Control")
                }
            }
        }
    }

    fun toggleFlashlight() {
        val next = !_uiState.value.isFlashlightOn
        val ok = FlashlightHelper.setTorchEnabled(getApplication(), next)
        if (ok) {
            _uiState.update { it.copy(isFlashlightOn = next) }
        } else {
            postStatus("Flashlight unavailable on this device")
        }
    }

    // --- Secret Vault & Dual-PIN Triggers ---

    fun handleSecretCodeTrigger() {
        _uiState.update {
            it.copy(
                currentScreen = OverlayScreen.VAULT_GATE,
                pinErrorMessage = null,
                wrongPinCount = 0,
                selectedApp = null,
            )
        }
    }

    fun submitVaultPin(pin: String) {
        viewModelScope.launch {
            val state = _uiState.value
            if (!state.settings.isPinConfigured) {
                _uiState.update {
                    it.copy(pinErrorMessage = "Set a Real PIN in Phantom Control first")
                }
                return@launch
            }
            when (prefsRepo.verifyVaultPin(pin)) {
                VaultAuthMode.REAL -> {
                    notesRepo.loadRealNotes()
                    vaultAlertsRepo.loadAlerts()
                    _uiState.update {
                        it.copy(
                            currentScreen = OverlayScreen.VAULT_REAL,
                            pinErrorMessage = null,
                            wrongPinCount = 0,
                        )
                    }
                }
                VaultAuthMode.DECOY -> {
                    notesRepo.loadDecoyNotes()
                    _uiState.update {
                        it.copy(
                            currentScreen = OverlayScreen.VAULT_DECOY,
                            pinErrorMessage = null,
                            wrongPinCount = 0,
                        )
                    }
                }
                VaultAuthMode.NONE -> {
                    handleFailedPinAttempt(targetAppName = "Hidden Vault", targetPkg = "vault")
                }
            }
        }
    }

    fun onVaultBiometricSuccess() {
        viewModelScope.launch {
            notesRepo.loadRealNotes()
            vaultAlertsRepo.loadAlerts()
            _uiState.update {
                it.copy(
                    currentScreen = OverlayScreen.VAULT_REAL,
                    pinErrorMessage = null,
                    wrongPinCount = 0,
                )
            }
        }
    }

    // --- Secret Notes CRUD (Real AES-256-GCM & Decoy) ---

    fun saveRealNote(existingId: String?, title: String, content: String) {
        viewModelScope.launch {
            notesRepo.saveRealNote(existingId, title, content)
            postStatus("Encrypted note saved")
        }
    }

    fun deleteRealNote(id: String) {
        viewModelScope.launch {
            notesRepo.deleteRealNote(id)
            postStatus("Note deleted")
        }
    }

    fun saveDecoyNote(existingId: String?, title: String, content: String) {
        viewModelScope.launch {
            notesRepo.saveDecoyNote(existingId, title, content)
            postStatus("Note saved")
        }
    }

    fun deleteDecoyNote(id: String) {
        viewModelScope.launch {
            notesRepo.deleteDecoyNote(id)
            postStatus("Note deleted")
        }
    }

    // --- Guest Shield & Security Log Gates ---

    fun onGuestUnlockBiometricSuccess() {
        viewModelScope.launch {
            prefsRepo.setGuestShieldActive(false)
            _uiState.update {
                it.copy(
                    currentScreen = OverlayScreen.CONTROL_CENTER,
                    pinErrorMessage = null,
                    wrongPinCount = 0,
                    statusMessage = "Guest Shield disabled",
                )
            }
        }
    }

    fun onSecurityLogBiometricSuccess() {
        viewModelScope.launch {
            prefsRepo.loadIntruderLogs()
            _uiState.update {
                it.copy(
                    currentScreen = OverlayScreen.SECURITY_LOG,
                    pinErrorMessage = null,
                    wrongPinCount = 0,
                )
            }
        }
    }

    fun submitGuestUnlockPin(pin: String) {
        viewModelScope.launch {
            if (prefsRepo.verifyRealPin(pin)) {
                prefsRepo.setGuestShieldActive(false)
                _uiState.update {
                    it.copy(
                        currentScreen = OverlayScreen.CONTROL_CENTER,
                        pinErrorMessage = null,
                        wrongPinCount = 0,
                        statusMessage = "Guest Shield disabled",
                    )
                }
            } else {
                handleFailedPinAttempt(targetAppName = "Guest Shield", targetPkg = "guest_shield")
            }
        }
    }

    fun submitSecurityLogPin(pin: String) {
        viewModelScope.launch {
            if (prefsRepo.verifyRealPin(pin)) {
                prefsRepo.loadIntruderLogs()
                _uiState.update {
                    it.copy(
                        currentScreen = OverlayScreen.SECURITY_LOG,
                        pinErrorMessage = null,
                        wrongPinCount = 0,
                    )
                }
            } else {
                handleFailedPinAttempt(targetAppName = "Security Log", targetPkg = "security_log")
            }
        }
    }

    fun submitAntiTamperPin(pin: String) {
        viewModelScope.launch {
            if (prefsRepo.verifyRealPin(pin)) {
                _uiState.update {
                    it.copy(
                        currentScreen = OverlayScreen.CONTROL_CENTER,
                        pinErrorMessage = null,
                        wrongPinCount = 0,
                    )
                }
            } else {
                handleFailedPinAttempt(targetAppName = "Anti-Tamper Guard", targetPkg = "anti_tamper")
            }
        }
    }

    private fun handleFailedPinAttempt(targetAppName: String, targetPkg: String) {
        val nextCount = _uiState.value.wrongPinCount + 1
        _uiState.update {
            it.copy(
                wrongPinCount = nextCount,
                pinErrorMessage = "Incorrect PIN. Try again.",
            )
        }
        if (nextCount >= 2 && nextCount % 2 == 0 && _uiState.value.settings.intruderTrapEnabled) {
            IntruderCameraCapture.captureSilentSelfie(
                context = getApplication(),
                preferencesRepository = prefsRepo,
                targetAppName = targetAppName,
                targetPackage = targetPkg,
            )
        }
    }

    fun onGuestShieldToggleClicked() {
        val state = _uiState.value
        if (!state.settings.guestShieldActive) {
            viewModelScope.launch {
                prefsRepo.setGuestShieldActive(true)
                postStatus("Guest Shield enabled")
            }
        } else {
            if (!state.settings.isPinConfigured) {
                viewModelScope.launch {
                    prefsRepo.setGuestShieldActive(false)
                    postStatus("Guest Shield disabled")
                }
            } else {
                _uiState.update {
                    it.copy(
                        currentScreen = OverlayScreen.GUEST_UNLOCK_GATE,
                        pinErrorMessage = null,
                        wrongPinCount = 0,
                    )
                }
            }
        }
    }

    // --- App Context Menu Mutations ---

    fun toggleHideApp(packageName: String) {
        viewModelScope.launch {
            prefsRepo.toggleHidden(packageName)
            _uiState.update { it.copy(selectedApp = null) }
        }
    }

    fun toggleLockApp(packageName: String) {
        viewModelScope.launch {
            val state = _uiState.value
            if (!state.settings.isPinConfigured && state.allInstalledApps.any { it.packageName == packageName && !it.isLocked }) {
                postStatus("Set a Real PIN in Phantom Control to activate App Locker")
            }
            prefsRepo.toggleLocked(packageName)
            unlockSessions.revokePackage(packageName)
            _uiState.update { it.copy(selectedApp = null) }
        }
    }

    fun toggleGuestShieldTag(packageName: String) {
        viewModelScope.launch {
            prefsRepo.toggleGuestShield(packageName)
            _uiState.update { it.copy(selectedApp = null) }
        }
    }

    fun toggleHomeFavorite(packageName: String) {
        viewModelScope.launch {
            prefsRepo.toggleFavoritePackage(packageName)
            _uiState.update { it.copy(selectedApp = null) }
        }
    }

    fun toggleDock(packageName: String) {
        viewModelScope.launch {
            prefsRepo.toggleDockPackage(packageName)
            _uiState.update { it.copy(selectedApp = null) }
        }
    }

    fun moveFavorite(packageName: String, delta: Int) {
        viewModelScope.launch {
            prefsRepo.moveFavorite(packageName, delta)
        }
    }

    fun moveDock(packageName: String, delta: Int) {
        viewModelScope.launch {
            prefsRepo.moveDock(packageName, delta)
        }
    }

    fun saveCustomNameAndDisguise(
        packageName: String,
        newName: String,
        disguiseIcon: DisguiseIcon?,
        existingCustomPath: String?,
        keepCustomPhoto: Boolean,
    ) {
        viewModelScope.launch {
            val cleanName = newName.trim().takeIf { it.isNotEmpty() }
            val nextCustomPath = if (keepCustomPhoto && disguiseIcon == null) existingCustomPath else null
            if (!keepCustomPhoto && !existingCustomPath.isNullOrEmpty()) {
                iconCache.deleteCustomIconFile(existingCustomPath)
            }
            prefsRepo.saveCustomOverride(
                packageName,
                CustomAppOverride(
                    customName = cleanName,
                    disguiseIconKey = disguiseIcon?.key,
                    customIconPath = nextCustomPath,
                ),
            )
            lastLoadedEpoch++
            _uiState.update { it.copy(selectedApp = null, iconCacheEpoch = lastLoadedEpoch) }
            postStatus("App disguise updated")
        }
    }

    fun saveCustomIconFromUri(packageName: String, customName: String?, uri: Uri) {
        viewModelScope.launch {
            val savedPath = iconCache.saveCustomIconFromUri(packageName, uri)
            if (savedPath == null) {
                postStatus("Could not process image")
                return@launch
            }
            val currentOverride = prefsRepo.getSnapshot().customOverrides[packageName]
            iconCache.deleteCustomIconFile(currentOverride?.customIconPath)
            val resolvedName = customName?.trim()?.takeIf { it.isNotEmpty() } ?: currentOverride?.customName
            prefsRepo.saveCustomOverride(
                packageName,
                CustomAppOverride(
                    customName = resolvedName,
                    disguiseIconKey = null,
                    customIconPath = savedPath,
                ),
            )
            lastLoadedEpoch++
            _uiState.update { it.copy(selectedApp = null, iconCacheEpoch = lastLoadedEpoch) }
            postStatus("Custom icon saved (128×128 WebP)")
        }
    }

    fun resetAppDisguise(packageName: String) {
        viewModelScope.launch {
            val currentOverride = prefsRepo.getSnapshot().customOverrides[packageName]
            iconCache.deleteCustomIconFile(currentOverride?.customIconPath)
            prefsRepo.saveCustomOverride(packageName, null)
            lastLoadedEpoch++
            _uiState.update { it.copy(selectedApp = null, iconCacheEpoch = lastLoadedEpoch) }
            postStatus("Reset to original icon & name")
        }
    }

    // --- Security, Customization & Gesture Settings ---

    fun setRealPin(pin: String) {
        if (!SecurityUtils.isValidPin(pin)) {
            postStatus("PIN must be 4–6 digits")
            return
        }
        viewModelScope.launch {
            prefsRepo.setRealPin(pin)
            postStatus("Real PIN saved securely")
        }
    }

    fun setDecoyPin(pin: String) {
        if (!SecurityUtils.isValidPin(pin)) {
            postStatus("Decoy PIN must be 4–6 digits")
            return
        }
        viewModelScope.launch {
            prefsRepo.setDecoyPin(pin)
            postStatus("Decoy PIN saved")
        }
    }

    fun setSecretCode(code: String) {
        val cleaned = SecurityUtils.normalizeSecretCode(code)
        if (cleaned.length < 3) {
            postStatus("Secret code must be at least 3 characters")
            return
        }
        viewModelScope.launch {
            prefsRepo.setSecretCode(cleaned)
            postStatus("Secret code updated to $cleaned")
        }
    }

    fun setFakeCrashMode(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setFakeCrashMode(enabled) }
    }

    fun setPanicShakeEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setPanicShakeEnabled(enabled) }
    }

    fun setPanicExitAppFirst(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setPanicExitAppFirst(enabled) }
    }

    fun setPanicSensitivity(sensitivity: PanicSensitivity) {
        viewModelScope.launch { prefsRepo.setPanicSensitivity(sensitivity) }
    }

    fun setIntruderTrapEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setIntruderTrapEnabled(enabled) }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setBiometricEnabled(enabled) }
    }

    fun setDoubleTapToLockEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setDoubleTapToLockEnabled(enabled) }
    }

    fun setSwipeLeftAction(action: GestureAction, appPackage: String?) {
        viewModelScope.launch { prefsRepo.setSwipeLeftAction(action, appPackage) }
    }

    fun setSwipeRightAction(action: GestureAction, appPackage: String?) {
        viewModelScope.launch { prefsRepo.setSwipeRightAction(action, appPackage) }
    }

    fun setShowFrequentRow(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setShowFrequentRow(enabled) }
    }

    fun setGridColumns(columns: Int) {
        viewModelScope.launch { prefsRepo.setGridColumns(columns) }
    }

    fun setIconShape(shape: IconShapeOption) {
        viewModelScope.launch { prefsRepo.setIconShape(shape) }
    }

    fun setIconSize(size: IconSizeOption) {
        viewModelScope.launch { prefsRepo.setIconSize(size) }
    }

    fun setHideHomeLabels(hide: Boolean) {
        viewModelScope.launch { prefsRepo.setHideHomeLabels(hide) }
    }

    fun setRelockTimer(timer: RelockTimer) {
        viewModelScope.launch {
            prefsRepo.setRelockTimer(timer)
            unlockSessions.clearAllSessions()
        }
    }

    // --- v4.0 Smart Auto-RAM, Luxury Themes, Icon Styles, Clocks, Edge Panel, Schedule & Focus Shield ---

    fun setPerformanceMode(mode: PerformanceMode) {
        viewModelScope.launch {
            prefsRepo.setPerformanceMode(mode)
            val profile = HardwareProfileDetector.detect(getApplication(), mode)
            iconCache.setUltraMode(profile.effectiveUltra)
            _uiState.update { it.copy(hardwareProfile = profile) }
            postStatus(
                if (profile.effectiveUltra && profile.isLowRamDevice) {
                    "Ultra effects turned ON (may feel slower on ${profile.totalRamGb}GB)"
                } else {
                    "Speed mode set to ${mode.label}"
                },
            )
        }
    }

    fun setLuxuryTheme(theme: LuxuryThemeOption) {
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepo.setLuxuryTheme(theme)
            val argb = if (theme == LuxuryThemeOption.WALLPAPER_SYNC) {
                extractWallpaperAccent(getApplication())?.toArgb()
            } else {
                _uiState.value.wallpaperAccentArgb
            }
            lastLoadedEpoch++
            val kb = iconCache.getDiskCacheSizeKb()
            _uiState.update {
                it.copy(
                    wallpaperAccentArgb = argb,
                    iconCacheEpoch = lastLoadedEpoch,
                    iconCacheSizeKb = kb,
                )
            }
        }
    }

    fun setIconStyle(style: IconStyleOption) {
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepo.setIconStyle(style)
            lastLoadedEpoch++
            val kb = iconCache.getDiskCacheSizeKb()
            _uiState.update {
                it.copy(
                    iconCacheEpoch = lastLoadedEpoch,
                    iconCacheSizeKb = kb,
                )
            }
        }
    }

    fun setClockStyle(style: ClockStyleOption) {
        viewModelScope.launch { prefsRepo.setClockStyle(style) }
    }

    fun setShowClockMeta(show: Boolean) {
        viewModelScope.launch { prefsRepo.setShowClockMeta(show) }
    }

    fun setPureStealthTextMode(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setPureStealthTextMode(enabled) }
    }

    fun setWallpaperDimPercent(percent: Int) {
        viewModelScope.launch { prefsRepo.setWallpaperDimPercent(percent) }
    }

    fun setEdgePanelEnabled(enabled: Boolean) {
        if (enabled && !_uiState.value.permissions.isOverlayGranted) {
            postStatus("Allow 'Show Lock Screen on Apps' in Setup first")
        }
        viewModelScope.launch { prefsRepo.setEdgePanelEnabled(enabled) }
    }

    fun setEdgePanelSide(side: EdgePanelSide) {
        viewModelScope.launch { prefsRepo.setEdgePanelSide(side) }
    }

    fun setEdgePanelHeightPercent(percent: Int) {
        viewModelScope.launch { prefsRepo.setEdgePanelHeightPercent(percent) }
    }

    fun setAutoStealthEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoStealthEnabled(enabled) }
    }

    fun setAutoStealthWindow(startMin: Int, endMin: Int) {
        viewModelScope.launch { prefsRepo.setAutoStealthWindow(startMin, endMin) }
    }

    fun setAutoStealthGuestShield(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoStealthGuestShield(enabled) }
    }

    fun setAutoStealthCalmNight(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoStealthCalmNight(enabled) }
    }

    fun setFocusLimit(packageName: String, limitMinutes: Int) {
        viewModelScope.launch { prefsRepo.setFocusLimit(packageName, limitMinutes) }
    }

    fun resetFocusUsageToday() {
        viewModelScope.launch {
            focusTracker.resetToday()
            postStatus("Today's focus timers reset")
        }
    }

    // --- v5.0 Smart Command Bar, Clipboard Auto-Clear & Privacy Reading Blind ---

    fun setSmartCommandBarEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setSmartCommandBarEnabled(enabled) }
    }

    fun setClipboardClearTimer(timer: ClipboardClearTimer) {
        clipboardGuard.updateTimerSetting(timer)
        viewModelScope.launch { prefsRepo.setClipboardClearTimer(timer) }
    }

    fun wipeClipboardNow() {
        val ok = clipboardGuard.wipeNow()
        postStatus(if (ok) "Clipboard wiped clean" else "Clipboard is already clear")
    }

    fun togglePrivacyBlind() {
        if (!Settings.canDrawOverlays(getApplication())) {
            postStatus("Allow 'Show Lock Screen on Apps' in Setup first")
            PermissionHelper.openOverlaySettings(getApplication())
            return
        }
        val active = PrivacyBlindOverlayManager.toggle(getApplication())
        if (!active) {
            postStatus("Privacy Blind closed")
        }
    }

    fun executeCommandAction(action: CommandResult.QuickAction) {
        val ctx = getApplication<Application>()
        when (action.type) {
            CommandActionType.LOCK_SCREEN -> {
                val svc = PhantomAccessibilityService.instance
                if (svc != null) svc.lockScreenOnly()
                else postStatus("Turn on Lock Protection in Setup to lock screen")
            }
            CommandActionType.TOGGLE_FLASHLIGHT -> toggleFlashlight()
            CommandActionType.BLACKOUT_SCREEN -> activateBlackoutCurtain()
            CommandActionType.PRIVACY_BLIND -> togglePrivacyBlind()
            CommandActionType.TOGGLE_GUEST_SHIELD -> onGuestShieldToggleClicked()
            CommandActionType.OPEN_CONTROL_CENTER -> navigateTo(OverlayScreen.CONTROL_CENTER)
            CommandActionType.WIPE_CLIPBOARD -> wipeClipboardNow()
            CommandActionType.OPEN_WIFI_SETTINGS -> {
                runCatching {
                    val intent = Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    ctx.startActivity(intent)
                }
            }
            CommandActionType.OPEN_BLUETOOTH_SETTINGS -> {
                runCatching {
                    val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    ctx.startActivity(intent)
                }
            }
            CommandActionType.DIAL_NUMBER -> {
                val num = action.payload.orEmpty()
                if (num.isNotEmpty()) {
                    runCatching {
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$num"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        ctx.startActivity(intent)
                    }
                }
            }
        }
    }

    // --- v3.0 Features: Flip-to-Lock, Anti-Tamper, Notification Cloaker, Cache, Auto-Updater ---

    fun setFlipToLockEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setFlipToLockEnabled(enabled) }
    }

    fun setAntiTamperEnabled(enabled: Boolean) {
        if (enabled && !_uiState.value.settings.isPinConfigured) {
            postStatus("Set a Real PIN first to protect settings")
        }
        viewModelScope.launch { prefsRepo.setAntiTamperEnabled(enabled) }
    }

    fun setNotificationCloakEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setNotificationCloakEnabled(enabled) }
    }

    fun setNotificationCloakMode(mode: NotificationCloakMode) {
        viewModelScope.launch { prefsRepo.setNotificationCloakMode(mode) }
    }

    fun clearVaultAlerts() {
        viewModelScope.launch {
            vaultAlertsRepo.clearAllAlerts()
            postStatus("Private alerts cleared")
        }
    }

    fun setUpdateRepoSlug(slug: String) {
        viewModelScope.launch {
            prefsRepo.setUpdateRepoSlug(slug)
            postStatus("Update source saved")
        }
    }

    fun clearIconCacheAndResync() {
        viewModelScope.launch(Dispatchers.IO) {
            iconCache.clearAllCache()
            val apps = appRepo.indexInstalledApps()
            appRepo.warmInitialIcons(apps, limit = 24)
            val kb = iconCache.getDiskCacheSizeKb()
            lastLoadedEpoch++
            _uiState.update {
                it.copy(
                    iconCacheSizeKb = kb,
                    iconCacheEpoch = lastLoadedEpoch,
                    statusMessage = "Icons refreshed and memory cleaned",
                )
            }
        }
    }

    fun checkForUpdates(manual: Boolean = true) {
        if (_uiState.value.updateState.isChecking || _uiState.value.updateState.isDownloading) return
        val repoSlug = _uiState.value.settings.updateRepoSlug
        _uiState.update {
            it.copy(
                updateState = it.updateState.copy(
                    isChecking = true,
                    statusText = if (manual) "Checking GitHub for updates…" else it.updateState.statusText,
                ),
            )
        }
        viewModelScope.launch {
            val result = AppUpdater.checkLatestRelease(repoSlug)
            prefsRepo.setLastUpdateCheckMillis(System.currentTimeMillis())
            result.fold(
                onSuccess = { info ->
                    val status = when {
                        info.isUpdateAvailable -> "New version v${info.versionName} is ready!"
                        manual -> "You already have the latest version"
                        else -> null
                    }
                    _uiState.update {
                        it.copy(
                            updateState = UpdateUiState(
                                isChecking = false,
                                latestVersion = info.versionName,
                                releaseNotes = info.releaseNotes,
                                apkDownloadUrl = info.apkDownloadUrl,
                                apkFileName = info.apkFileName,
                                isUpdateAvailable = info.isUpdateAvailable,
                                statusText = status,
                            ),
                        )
                    }
                    if (manual && status != null) postStatus(status)
                },
                onFailure = { err ->
                    val msg = err.message ?: "Could not check for updates"
                    _uiState.update {
                        it.copy(
                            updateState = it.updateState.copy(
                                isChecking = false,
                                statusText = if (manual) msg else it.updateState.statusText,
                            ),
                        )
                    }
                    if (manual) postStatus(msg)
                },
            )
        }
    }

    fun downloadAndInstallUpdate() {
        val current = _uiState.value.updateState
        val url = current.apkDownloadUrl
        val fileName = current.apkFileName ?: "PhantomLauncher-update.apk"
        if (current.isDownloading) return
        if (url.isNullOrBlank()) {
            postStatus("No APK file found in this release")
            return
        }
        if (!AppUpdater.canInstallPackages(getApplication())) {
            postStatus("Allow 'Install unknown apps' once, then tap Download again")
            AppUpdater.openInstallPermissionSettings(getApplication())
            return
        }
        _uiState.update {
            it.copy(
                updateState = current.copy(
                    isDownloading = true,
                    downloadProgress = 0,
                    statusText = "Downloading update…",
                ),
            )
        }
        viewModelScope.launch {
            val result = AppUpdater.downloadApk(
                context = getApplication(),
                downloadUrl = url,
                fileName = fileName,
                onProgress = { pct ->
                    _uiState.update {
                        it.copy(
                            updateState = it.updateState.copy(
                                isDownloading = true,
                                downloadProgress = pct,
                                statusText = "Downloading $pct%",
                            ),
                        )
                    }
                },
            )
            result.fold(
                onSuccess = { apkFile ->
                    _uiState.update {
                        it.copy(
                            updateState = it.updateState.copy(
                                isDownloading = false,
                                downloadProgress = 100,
                                statusText = "Opening installer…",
                            ),
                        )
                    }
                    val ok = AppUpdater.launchApkInstaller(getApplication(), apkFile)
                    if (!ok) postStatus("Could not open Android installer")
                },
                onFailure = { err ->
                    val msg = err.message ?: "Download failed"
                    _uiState.update {
                        it.copy(
                            updateState = it.updateState.copy(
                                isDownloading = false,
                                statusText = msg,
                            ),
                        )
                    }
                    postStatus(msg)
                },
            )
        }
    }

    // --- Encrypted .phantom Backup & Restore ---

    fun exportEncryptedBackup(uri: Uri, passphrase: String) {
        viewModelScope.launch {
            val result = BackupManager.exportBackup(
                context = getApplication(),
                uri = uri,
                passphrase = passphrase,
                prefsRepo = prefsRepo,
                notesRepo = notesRepo,
            )
            postStatus(
                result.fold(
                    onSuccess = { "Encrypted backup exported (.phantom)" },
                    onFailure = { it.message ?: "Backup failed" },
                ),
            )
        }
    }

    fun importEncryptedBackup(uri: Uri, passphrase: String) {
        viewModelScope.launch {
            val result = BackupManager.importBackup(
                context = getApplication(),
                uri = uri,
                passphrase = passphrase,
                prefsRepo = prefsRepo,
                notesRepo = notesRepo,
            )
            if (result.isSuccess) {
                lastLoadedEpoch++
                _uiState.update { it.copy(iconCacheEpoch = lastLoadedEpoch) }
            }
            postStatus(
                result.fold(
                    onSuccess = { "Backup restored successfully" },
                    onFailure = { it.message ?: "Restore failed" },
                ),
            )
        }
    }

    fun testPanicAction() {
        val svc = PhantomAccessibilityService.instance
        if (svc != null) {
            postStatus("Executing Panic Lock…")
            svc.triggerPanicAction()
        } else {
            postStatus("Enable Accessibility Service first to lock screen")
        }
    }

    fun openSecurityLogGate() {
        if (!_uiState.value.settings.isPinConfigured) {
            viewModelScope.launch {
                prefsRepo.loadIntruderLogs()
                navigateTo(OverlayScreen.SECURITY_LOG)
            }
        } else {
            navigateTo(OverlayScreen.SECURITY_LOG_GATE)
        }
    }

    fun clearAllIntruderLogs() {
        viewModelScope.launch {
            prefsRepo.clearAllIntruderLogs()
            postStatus("Security log cleared")
        }
    }

    fun postInfoMessage(message: String) {
        postStatus(message)
    }

    fun consumeStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun postStatus(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }
}
