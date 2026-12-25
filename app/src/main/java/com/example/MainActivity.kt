package com.example

import android.Manifest
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.OverlayScreen
import com.example.service.EdgePanelManager
import com.example.service.FloatingBubbleOverlayManager
import com.example.service.PermissionHelper
import com.example.ui.LauncherViewModel
import com.example.ui.components.AppContextBottomSheet
import com.example.ui.components.PinPadScreen
import com.example.ui.screens.AppDrawerScreen
import com.example.ui.screens.BlackoutCurtainOverlay
import com.example.ui.screens.ControlCenterScreen
import com.example.ui.screens.DecoyVaultScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.RealVaultScreen
import com.example.ui.screens.SecurityLogScreen
import com.example.ui.theme.LocalPhantomPalette
import com.example.ui.theme.PhantomLauncherTheme

class MainActivity : FragmentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (intent?.getBooleanExtra(EdgePanelManager.EXTRA_ACTIVATE_BLACKOUT, false) == true) {
            viewModel.activateBlackoutCurtain()
        } else if (intent?.getBooleanExtra(FloatingBubbleOverlayManager.EXTRA_OPEN_DRAWER, false) == true) {
            viewModel.navigateTo(OverlayScreen.DRAWER)
            viewModel.postInfoMessage("Long-press any app → Open as Bubble")
        }

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            PhantomLauncherTheme(
                themeOption = state.settings.luxuryTheme,
                wallpaperAccentColor = state.wallpaperAccentArgb?.let { Color(it) },
                isUltraMode = state.hardwareProfile.effectiveUltra,
            ) {
                val snackbarHostState = remember { SnackbarHostState() }

                var pendingGalleryPackage by remember { mutableStateOf<String?>(null) }
                var pendingGalleryName by remember { mutableStateOf<String?>(null) }
                var pendingExportPassphrase by remember { mutableStateOf<String?>(null) }
                var pendingImportPassphrase by remember { mutableStateOf<String?>(null) }

                val cameraPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission(),
                ) {
                    viewModel.refreshPermissions()
                }

                val photoPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickVisualMedia(),
                ) { uri ->
                    val pkg = pendingGalleryPackage
                    val name = pendingGalleryName
                    pendingGalleryPackage = null
                    pendingGalleryName = null
                    if (uri != null && !pkg.isNullOrBlank()) {
                        viewModel.saveCustomIconFromUri(pkg, name, uri)
                    }
                }

                val exportBackupLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
                ) { uri ->
                    val pass = pendingExportPassphrase
                    pendingExportPassphrase = null
                    if (uri != null && !pass.isNullOrEmpty()) {
                        viewModel.exportEncryptedBackup(uri, pass)
                    }
                }

                val importBackupLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument(),
                ) { uri ->
                    val pass = pendingImportPassphrase
                    pendingImportPassphrase = null
                    if (uri != null && !pass.isNullOrEmpty()) {
                        viewModel.importEncryptedBackup(uri, pass)
                    }
                }

                LaunchedEffect(state.statusMessage) {
                    val msg = state.statusMessage ?: return@LaunchedEffect
                    snackbarHostState.showSnackbar(msg)
                    viewModel.consumeStatusMessage()
                }

                // Back button safety: never finish or blank the home launcher activity
                BackHandler(enabled = state.currentScreen == OverlayScreen.HOME && !state.isBlackoutActive) { }

                Scaffold(
                    containerColor = Color.Transparent,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                ) { _ ->
                    Box(modifier = Modifier.fillMaxSize()) {
                        AnimatedContent(
                            targetState = state.currentScreen,
                            transitionSpec = {
                                val enteringDrawer = targetState == OverlayScreen.DRAWER
                                val leavingDrawer = initialState == OverlayScreen.DRAWER && targetState == OverlayScreen.HOME
                                when {
                                    enteringDrawer -> (
                                        slideInVertically(
                                            animationSpec = tween(165, easing = FastOutSlowInEasing),
                                            initialOffsetY = { it / 7 },
                                        ) + fadeIn(animationSpec = tween(140))
                                        ) togetherWith fadeOut(animationSpec = tween(90))
                                    leavingDrawer -> fadeIn(animationSpec = tween(120)) togetherWith (
                                        slideOutVertically(
                                            animationSpec = tween(150, easing = FastOutSlowInEasing),
                                            targetOffsetY = { it / 7 },
                                        ) + fadeOut(animationSpec = tween(110))
                                        )
                                    else -> fadeIn(
                                        animationSpec = tween(145, easing = FastOutSlowInEasing),
                                    ) togetherWith fadeOut(animationSpec = tween(100))
                                }
                            },
                            label = "phantom_screen_transition",
                        ) { screen ->
                            when (screen) {
                                OverlayScreen.HOME -> {
                                    HomeScreen(
                                        homeFavorites = state.homeFavorites,
                                        dockApps = state.dockApps,
                                        visibleApps = state.visibleApps,
                                        secretCode = state.settings.secretCode,
                                        guestShieldActive = state.settings.guestShieldActive,
                                        gridColumns = state.settings.gridColumns,
                                        iconShape = state.settings.iconShape,
                                        iconSize = state.settings.iconSize,
                                        iconStyle = state.settings.iconStyle,
                                        clockStyle = state.settings.clockStyle,
                                        showClockMeta = state.settings.showClockMeta,
                                        pureStealthTextMode = state.settings.pureStealthTextMode,
                                        wallpaperDimPercent = state.settings.wallpaperDimPercent,
                                        hideHomeLabels = state.settings.hideHomeLabels,
                                        iconCache = viewModel.iconCache,
                                        onLaunchApp = viewModel::launchApp,
                                        onLongPressApp = viewModel::selectAppForContextMenu,
                                        onOpenDrawer = { viewModel.navigateTo(OverlayScreen.DRAWER) },
                                        onOpenControlCenter = { viewModel.navigateTo(OverlayScreen.CONTROL_CENTER) },
                                        onSwipeLeft = viewModel::handleSwipeLeftHome,
                                        onSwipeRight = viewModel::handleSwipeRightHome,
                                        onDoubleTapEmpty = viewModel::handleDoubleTapEmptySpace,
                                        onSecretCodeEntered = viewModel::handleSecretCodeTrigger,
                                        smartCommandBarEnabled = state.settings.smartCommandBarEnabled,
                                        onCommandAction = viewModel::executeCommandAction,
                                    )
                                }

                                OverlayScreen.DRAWER -> {
                                    AppDrawerScreen(
                                        apps = state.visibleApps,
                                        frequentApps = state.frequentApps,
                                        showFrequentRow = state.settings.showFrequentRow,
                                        gridColumns = state.settings.gridColumns,
                                        iconShape = state.settings.iconShape,
                                        iconSize = state.settings.iconSize,
                                        iconStyle = state.settings.iconStyle,
                                        secretCode = state.settings.secretCode,
                                        iconCache = viewModel.iconCache,
                                        onLaunchApp = viewModel::launchApp,
                                        onLongPressApp = viewModel::selectAppForContextMenu,
                                        onClose = viewModel::navigateHome,
                                        onSecretCodeEntered = viewModel::handleSecretCodeTrigger,
                                        smartCommandBarEnabled = state.settings.smartCommandBarEnabled,
                                        onCommandAction = viewModel::executeCommandAction,
                                    )
                                }

                                OverlayScreen.CONTROL_CENTER -> {
                                    ControlCenterScreen(
                                        settings = state.settings,
                                        permissions = state.permissions,
                                        intruderLogCount = state.intruderLogs.size,
                                        vaultAlertCount = state.vaultAlerts.size,
                                        iconCacheSizeKb = state.iconCacheSizeKb,
                                        updateState = state.updateState,
                                        allApps = state.allInstalledApps,
                                        onClose = viewModel::navigateHome,
                                        onToggleGuestShield = viewModel::onGuestShieldToggleClicked,
                                        onActivateBlackoutCurtain = viewModel::activateBlackoutCurtain,
                                        onRequestDefaultLauncher = {
                                            PermissionHelper.openDefaultLauncherSettings(this@MainActivity)
                                        },
                                        onRequestAccessibility = {
                                            PermissionHelper.openAccessibilitySettings(this@MainActivity)
                                        },
                                        onRequestOverlay = {
                                            PermissionHelper.openOverlaySettings(this@MainActivity)
                                        },
                                        onRequestCamera = {
                                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                        },
                                        onRequestBattery = {
                                            PermissionHelper.openBatteryOptimizationSettings(this@MainActivity)
                                        },
                                        onRequestNotificationAccess = {
                                            PermissionHelper.openNotificationListenerSettings(this@MainActivity)
                                        },
                                        onOpenSelfAppInfo = {
                                            PermissionHelper.openSelfAppInfo(this@MainActivity)
                                        },
                                        onSetFakeCrashMode = viewModel::setFakeCrashMode,
                                        onSetRelockTimer = viewModel::setRelockTimer,
                                        onToggleLockedApp = viewModel::toggleLockApp,
                                        onSetPanicShakeEnabled = viewModel::setPanicShakeEnabled,
                                        onSetFlipToLockEnabled = viewModel::setFlipToLockEnabled,
                                        onSetPanicExitFirst = viewModel::setPanicExitAppFirst,
                                        onSetPanicSensitivity = viewModel::setPanicSensitivity,
                                        onTestPanicAction = viewModel::testPanicAction,
                                        onSetDoubleTapToLock = viewModel::setDoubleTapToLockEnabled,
                                        onSetSwipeLeftAction = viewModel::setSwipeLeftAction,
                                        onSetSwipeRightAction = viewModel::setSwipeRightAction,
                                        onSetNotificationCloakEnabled = viewModel::setNotificationCloakEnabled,
                                        onSetNotificationCloakMode = viewModel::setNotificationCloakMode,
                                        onSetAntiTamperEnabled = viewModel::setAntiTamperEnabled,
                                        onSetShowFrequentRow = viewModel::setShowFrequentRow,
                                        onSetGridColumns = viewModel::setGridColumns,
                                        onSetIconShape = viewModel::setIconShape,
                                        onSetIconSize = viewModel::setIconSize,
                                        onSetHideHomeLabels = viewModel::setHideHomeLabels,
                                        onClearIconCache = viewModel::clearIconCacheAndResync,
                                        onSetRealPin = viewModel::setRealPin,
                                        onSetDecoyPin = viewModel::setDecoyPin,
                                        onSetSecretCode = viewModel::setSecretCode,
                                        onSetBiometricEnabled = viewModel::setBiometricEnabled,
                                        onSetIntruderTrapEnabled = viewModel::setIntruderTrapEnabled,
                                        onRequestExportBackup = { passphrase ->
                                            pendingExportPassphrase = passphrase
                                            exportBackupLauncher.launch("phantom_backup_v3.phantom")
                                        },
                                        onRequestImportBackup = { passphrase ->
                                            pendingImportPassphrase = passphrase
                                            importBackupLauncher.launch(arrayOf("*/*"))
                                        },
                                        onOpenSecurityLog = viewModel::openSecurityLogGate,
                                        onCheckForUpdates = { viewModel.checkForUpdates(manual = true) },
                                        onDownloadAndInstallUpdate = viewModel::downloadAndInstallUpdate,
                                        onSetUpdateRepoSlug = viewModel::setUpdateRepoSlug,
                                        hardwareProfile = state.hardwareProfile,
                                        wallpaperAccentArgb = state.wallpaperAccentArgb,
                                        focusUsageTodayMin = state.focusUsageTodayMin,
                                        onSetPerformanceMode = viewModel::setPerformanceMode,
                                        onSetLuxuryTheme = viewModel::setLuxuryTheme,
                                        onSetIconStyle = viewModel::setIconStyle,
                                        onSetClockStyle = viewModel::setClockStyle,
                                        onSetShowClockMeta = viewModel::setShowClockMeta,
                                        onSetPureStealthTextMode = viewModel::setPureStealthTextMode,
                                        onSetWallpaperDimPercent = viewModel::setWallpaperDimPercent,
                                        onSetEdgePanelEnabled = viewModel::setEdgePanelEnabled,
                                        onSetEdgePanelSide = viewModel::setEdgePanelSide,
                                        onSetEdgePanelHeightPercent = viewModel::setEdgePanelHeightPercent,
                                        onSetAutoStealthEnabled = viewModel::setAutoStealthEnabled,
                                        onSetAutoStealthWindow = viewModel::setAutoStealthWindow,
                                        onSetAutoStealthGuestShield = viewModel::setAutoStealthGuestShield,
                                        onSetAutoStealthCalmNight = viewModel::setAutoStealthCalmNight,
                                        onSetFocusLimit = viewModel::setFocusLimit,
                                        onResetFocusUsageToday = viewModel::resetFocusUsageToday,
                                        clipboardCountdownSec = state.clipboardCountdownSec,
                                        isPrivacyBlindActive = state.isPrivacyBlindActive,
                                        onTogglePrivacyBlind = viewModel::togglePrivacyBlind,
                                        onSetClipboardClearTimer = viewModel::setClipboardClearTimer,
                                        onWipeClipboardNow = viewModel::wipeClipboardNow,
                                        onSetSmartCommandBarEnabled = viewModel::setSmartCommandBarEnabled,
                                        onToggleHiddenApp = viewModel::toggleHideApp,
                                        onToggleGuestShieldApp = viewModel::toggleGuestShieldTag,
                                        onSaveDisguise = { entry, name, disguise, keepPhoto ->
                                            viewModel.saveCustomNameAndDisguise(
                                                packageName = entry.packageName,
                                                newName = name,
                                                disguiseIcon = disguise,
                                                existingCustomPath = entry.customIconPath,
                                                keepCustomPhoto = keepPhoto,
                                            )
                                        },
                                        onPickGalleryIcon = { entry, pendingName ->
                                            pendingGalleryPackage = entry.packageName
                                            pendingGalleryName = pendingName
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                            )
                                        },
                                        onResetDisguise = viewModel::resetAppDisguise,
                                    )
                                }

                                OverlayScreen.VAULT_GATE -> {
                                    BackHandler { viewModel.navigateHome() }
                                    PinPadScreen(
                                        badgeText = "Restricted",
                                        title = "Enter Access PIN",
                                        subtitle = "Real PIN or Decoy PIN accepted",
                                        errorMessage = state.pinErrorMessage,
                                        showBiometric = state.settings.biometricEnabled &&
                                            state.permissions.isBiometricAvailable &&
                                            state.settings.isPinConfigured,
                                        onSubmitPin = viewModel::submitVaultPin,
                                        onBiometricClick = {
                                            showBiometricPrompt(
                                                title = "Private Space",
                                                subtitle = "Authenticate to unlock",
                                                onSuccess = viewModel::onVaultBiometricSuccess,
                                            )
                                        },
                                        onCancel = viewModel::navigateHome,
                                    )
                                }

                                OverlayScreen.VAULT_REAL -> {
                                    RealVaultScreen(
                                        hiddenApps = state.hiddenApps,
                                        notes = state.realNotes,
                                        vaultAlerts = state.vaultAlerts,
                                        iconShape = state.settings.iconShape,
                                        iconCache = viewModel.iconCache,
                                        onLaunchApp = viewModel::launchApp,
                                        onLongPressApp = viewModel::selectAppForContextMenu,
                                        onSaveNote = viewModel::saveRealNote,
                                        onDeleteNote = viewModel::deleteRealNote,
                                        onClearAlerts = viewModel::clearVaultAlerts,
                                        onNotify = viewModel::postInfoMessage,
                                        onClose = viewModel::navigateHome,
                                    )
                                }

                                OverlayScreen.VAULT_DECOY -> {
                                    DecoyVaultScreen(
                                        allApps = state.allInstalledApps,
                                        decoyNotes = state.decoyNotes,
                                        onLaunchApp = viewModel::launchApp,
                                        onSaveDecoyNote = viewModel::saveDecoyNote,
                                        onDeleteDecoyNote = viewModel::deleteDecoyNote,
                                        onNotify = viewModel::postInfoMessage,
                                        onClose = viewModel::navigateHome,
                                    )
                                }

                                OverlayScreen.GUEST_UNLOCK_GATE -> {
                                    BackHandler { viewModel.navigateTo(OverlayScreen.CONTROL_CENTER) }
                                    PinPadScreen(
                                        badgeText = "Guest Shield",
                                        title = "Disable Guest Shield",
                                        subtitle = "Enter Real PIN to restore tagged apps",
                                        errorMessage = state.pinErrorMessage,
                                        showBiometric = state.settings.biometricEnabled &&
                                            state.permissions.isBiometricAvailable,
                                        submitLabel = "Restore",
                                        onSubmitPin = viewModel::submitGuestUnlockPin,
                                        onBiometricClick = {
                                            showBiometricPrompt(
                                                title = "Disable Guest Shield",
                                                subtitle = "Verify identity to restore apps",
                                                onSuccess = viewModel::onGuestUnlockBiometricSuccess,
                                            )
                                        },
                                        onCancel = { viewModel.navigateTo(OverlayScreen.CONTROL_CENTER) },
                                    )
                                }

                                OverlayScreen.SECURITY_LOG_GATE -> {
                                    BackHandler { viewModel.navigateTo(OverlayScreen.CONTROL_CENTER) }
                                    PinPadScreen(
                                        badgeText = "Security Log",
                                        title = "Protected Records",
                                        subtitle = "Enter Real PIN to view intruder captures",
                                        errorMessage = state.pinErrorMessage,
                                        showBiometric = state.settings.biometricEnabled &&
                                            state.permissions.isBiometricAvailable,
                                        onSubmitPin = viewModel::submitSecurityLogPin,
                                        onBiometricClick = {
                                            showBiometricPrompt(
                                                title = "Security Log",
                                                subtitle = "Verify identity to view records",
                                                onSuccess = viewModel::onSecurityLogBiometricSuccess,
                                            )
                                        },
                                        onCancel = { viewModel.navigateTo(OverlayScreen.CONTROL_CENTER) },
                                    )
                                }

                                OverlayScreen.SECURITY_LOG -> {
                                    SecurityLogScreen(
                                        logs = state.intruderLogs,
                                        onClearAll = viewModel::clearAllIntruderLogs,
                                        onBack = { viewModel.navigateTo(OverlayScreen.CONTROL_CENTER) },
                                    )
                                }

                                OverlayScreen.ANTI_TAMPER_GATE -> {
                                    BackHandler { viewModel.navigateHome() }
                                    PinPadScreen(
                                        badgeText = "Protection",
                                        title = "Protected Settings",
                                        subtitle = "Enter Real PIN to change security settings",
                                        errorMessage = state.pinErrorMessage,
                                        showBiometric = state.settings.biometricEnabled &&
                                            state.permissions.isBiometricAvailable,
                                        onSubmitPin = viewModel::submitAntiTamperPin,
                                        onBiometricClick = {
                                            showBiometricPrompt(
                                                title = "Anti-Tamper",
                                                subtitle = "Verify identity to continue",
                                                onSuccess = { viewModel.navigateTo(OverlayScreen.CONTROL_CENTER) },
                                            )
                                        },
                                        onCancel = viewModel::navigateHome,
                                    )
                                }
                            }
                        }

                        // Clean, safe long-press App Menu (no stealth controls exposed)
                        state.selectedApp?.let { appEntry ->
                            AppContextBottomSheet(
                                appEntry = appEntry,
                                iconCache = viewModel.iconCache,
                                showOpenAsBubble = appEntry.packageName != this@MainActivity.packageName,
                                onDismiss = { viewModel.selectAppForContextMenu(null) },
                                onToggleFavorite = viewModel::toggleHomeFavorite,
                                onMoveFavorite = viewModel::moveFavorite,
                                onOpenAsBubble = viewModel::openAppAsBubble,
                                onOpenAppInfo = viewModel::openAppInfo,
                                onShareApk = viewModel::shareAppApk,
                            )
                        }

                        // Gentle 1-tap permission guide when Floating Bubble needs overlay access
                        state.pendingBubblePermissionApp?.let { pendingApp ->
                            val palette = LocalPhantomPalette.current
                            AlertDialog(
                                onDismissRequest = viewModel::dismissBubblePermissionDialog,
                                containerColor = palette.surface,
                                titleContentColor = palette.textPrimary,
                                textContentColor = palette.textSecondary,
                                icon = {
                                    Icon(
                                        imageVector = Icons.Rounded.BubbleChart,
                                        contentDescription = null,
                                        tint = palette.accent,
                                    )
                                },
                                title = { Text("Allow Floating Bubbles") },
                                text = {
                                    Text(
                                        "To float ${pendingApp.displayLabel} on the edge of your screen, " +
                                            "please turn on \"Display over other apps\" for PhantomLauncher.",
                                    )
                                },
                                confirmButton = {
                                    Button(
                                        onClick = viewModel::confirmEnableBubbleOverlay,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.accent,
                                            contentColor = palette.bg,
                                        ),
                                        modifier = Modifier.testTag("bubble_permission_enable_button"),
                                    ) {
                                        Text("Enable")
                                    }
                                },
                                dismissButton = {
                                    TextButton(
                                        onClick = viewModel::dismissBubblePermissionDialog,
                                        modifier = Modifier.testTag("bubble_permission_cancel_button"),
                                    ) {
                                        Text("Not now", color = palette.textSecondary)
                                    }
                                },
                            )
                        }

                        // Pure #000000 AMOLED Blackout Curtain (topmost layer, zero animations)
                        if (state.isBlackoutActive) {
                            BlackoutCurtainOverlay(
                                onExit = viewModel::exitBlackoutCurtain,
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onForegroundResume()
    }

    override fun onPause() {
        viewModel.onForegroundPause()
        super.onPause()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EdgePanelManager.EXTRA_ACTIVATE_BLACKOUT, false)) {
            viewModel.activateBlackoutCurtain()
        } else if (intent.getBooleanExtra(FloatingBubbleOverlayManager.EXTRA_OPEN_DRAWER, false)) {
            viewModel.navigateTo(OverlayScreen.DRAWER)
            viewModel.postInfoMessage("Long-press any app → Open as Bubble")
        } else if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.navigateHome()
        }
    }

    private fun showBiometricPrompt(
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
    ) {
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }
            },
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText("Use PIN")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
            .build()
        runCatching { prompt.authenticate(info) }
    }
}
