package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

private val Context.phantomDataStore by preferencesDataStore(name = "phantom_prefs")

data class StoredLauncherData(
    val hiddenPackages: Set<String> = emptySet(),
    val lockedPackages: Set<String> = emptySet(),
    val guestShieldPackages: Set<String> = emptySet(),
    val dockPackages: List<String> = emptyList(),
    val favoritePackages: List<String> = emptyList(),
    val homePages: List<List<String>> = listOf(emptyList(), emptyList()),
    val customOverrides: Map<String, CustomAppOverride> = emptyMap(),
    val realPinHash: String? = null,
    val realPinSalt: String? = null,
    val decoyPinHash: String? = null,
    val decoyPinSalt: String? = null,
    val secretCode: String = "#786#",
    val fakeCrashMode: Boolean = false,
    val guestShieldActive: Boolean = false,
    val panicShakeEnabled: Boolean = false,
    val panicExitAppFirst: Boolean = true,
    val panicSensitivity: PanicSensitivity = PanicSensitivity.MEDIUM,
    val intruderTrapEnabled: Boolean = true,
    val biometricEnabled: Boolean = true,
    // v2.0 preferences
    val doubleTapToLockEnabled: Boolean = true,
    val swipeLeftAction: GestureAction = GestureAction.NONE,
    val swipeLeftAppPackage: String? = null,
    val swipeRightAction: GestureAction = GestureAction.NONE,
    val swipeRightAppPackage: String? = null,
    val showFrequentRow: Boolean = true,
    val gridColumns: Int = 4,
    val iconShape: IconShapeOption = IconShapeOption.SQUIRCLE,
    val iconSize: IconSizeOption = IconSizeOption.STANDARD,
    val hideHomeLabels: Boolean = false,
    val relockTimer: RelockTimer = RelockTimer.SCREEN_OFF,
    // v3.0 preferences
    val flipToLockEnabled: Boolean = false,
    val antiTamperEnabled: Boolean = false,
    val notificationCloakEnabled: Boolean = false,
    val notificationCloakMode: NotificationCloakMode = NotificationCloakMode.SILENT,
    val updateRepoSlug: String = AppUpdater.DEFAULT_REPO_SLUG,
    val lastUpdateCheckMillis: Long = 0L,
    // v4.0 preferences
    val performanceMode: PerformanceMode = PerformanceMode.AUTO,
    val luxuryTheme: LuxuryThemeOption = LuxuryThemeOption.OBSIDIAN_STEALTH,
    val iconStyle: IconStyleOption = IconStyleOption.ORIGINAL,
    val clockStyle: ClockStyleOption = ClockStyleOption.MINIMAL_DIGITAL,
    val showClockMeta: Boolean = true,
    val pureStealthTextMode: Boolean = false,
    val wallpaperDimPercent: Int = 45,
    val edgePanelEnabled: Boolean = false,
    val edgePanelSide: EdgePanelSide = EdgePanelSide.RIGHT,
    val edgePanelHeightPercent: Int = 28,
    val autoStealthEnabled: Boolean = false,
    val autoStealthStartMin: Int = 9 * 60,
    val autoStealthEndMin: Int = 17 * 60,
    val autoStealthGuestShield: Boolean = true,
    val autoStealthCalmNight: Boolean = false,
    val focusLimits: Map<String, Int> = emptyMap(),
    // v5.0 preferences
    val smartCommandBarEnabled: Boolean = true,
    val clipboardClearTimer: ClipboardClearTimer = ClipboardClearTimer.SEC_60,
    // v5.4 preferences
    val iconBubbleStyle: IconBubbleStyle = IconBubbleStyle.BUBBLE,
    val dontShowFreeformDialog: Boolean = false,
) {
    fun toSecuritySettings(): SecuritySettings = SecuritySettings(
        isPinConfigured = !realPinHash.isNullOrEmpty() && !realPinSalt.isNullOrEmpty(),
        hasDecoyPin = !decoyPinHash.isNullOrEmpty() && !decoyPinSalt.isNullOrEmpty(),
        secretCode = secretCode,
        fakeCrashMode = fakeCrashMode,
        guestShieldActive = guestShieldActive,
        panicShakeEnabled = panicShakeEnabled,
        flipToLockEnabled = flipToLockEnabled,
        panicExitAppFirst = panicExitAppFirst,
        panicSensitivity = panicSensitivity,
        intruderTrapEnabled = intruderTrapEnabled,
        biometricEnabled = biometricEnabled,
        antiTamperEnabled = antiTamperEnabled,
        notificationCloakEnabled = notificationCloakEnabled,
        notificationCloakMode = notificationCloakMode,
        hiddenCount = hiddenPackages.size,
        lockedCount = lockedPackages.size,
        guestShieldCount = guestShieldPackages.size,
        doubleTapToLockEnabled = doubleTapToLockEnabled,
        swipeLeftAction = swipeLeftAction,
        swipeLeftAppPackage = swipeLeftAppPackage,
        swipeRightAction = swipeRightAction,
        swipeRightAppPackage = swipeRightAppPackage,
        showFrequentRow = showFrequentRow,
        gridColumns = gridColumns,
        iconShape = iconShape,
        iconSize = iconSize,
        hideHomeLabels = hideHomeLabels,
        relockTimer = relockTimer,
        updateRepoSlug = updateRepoSlug,
        lastUpdateCheckMillis = lastUpdateCheckMillis,
        performanceMode = performanceMode,
        luxuryTheme = luxuryTheme,
        iconStyle = iconStyle,
        clockStyle = clockStyle,
        showClockMeta = showClockMeta,
        pureStealthTextMode = pureStealthTextMode,
        wallpaperDimPercent = wallpaperDimPercent,
        edgePanelEnabled = edgePanelEnabled,
        edgePanelSide = edgePanelSide,
        edgePanelHeightPercent = edgePanelHeightPercent,
        autoStealthEnabled = autoStealthEnabled,
        autoStealthStartMin = autoStealthStartMin,
        autoStealthEndMin = autoStealthEndMin,
        autoStealthGuestShield = autoStealthGuestShield,
        autoStealthCalmNight = autoStealthCalmNight,
        focusLimits = focusLimits,
        smartCommandBarEnabled = smartCommandBarEnabled,
        clipboardClearTimer = clipboardClearTimer,
        iconBubbleStyle = iconBubbleStyle,
        dontShowFreeformDialog = dontShowFreeformDialog,
    )
}

class PreferencesRepository(private val context: Context) {

    companion object {
        private const val MAX_INTRUDER_LOGS = 20
        const val DEFAULT_HOME_PAGES = 2
        const val MAX_HOME_PAGES = 6

        private val KEY_HIDDEN = stringSetPreferencesKey("hidden_pkgs")
        private val KEY_LOCKED = stringSetPreferencesKey("locked_pkgs")
        private val KEY_GUEST = stringSetPreferencesKey("guest_pkgs")
        private val KEY_DOCK_JSON = stringPreferencesKey("dock_pkgs_json")
        private val KEY_FAV_JSON = stringPreferencesKey("fav_pkgs_json")
        private val KEY_HOME_PAGES_JSON = stringPreferencesKey("v5_home_pages_json")
        private val KEY_OVERRIDES_JSON = stringPreferencesKey("custom_overrides_json")
        private val KEY_REAL_PIN_HASH = stringPreferencesKey("real_pin_hash")
        private val KEY_REAL_PIN_SALT = stringPreferencesKey("real_pin_salt")
        private val KEY_DECOY_PIN_HASH = stringPreferencesKey("decoy_pin_hash")
        private val KEY_DECOY_PIN_SALT = stringPreferencesKey("decoy_pin_salt")
        private val KEY_SECRET_CODE = stringPreferencesKey("secret_code")
        private val KEY_FAKE_CRASH = booleanPreferencesKey("fake_crash_mode")
        private val KEY_GUEST_ACTIVE = booleanPreferencesKey("guest_shield_active")
        private val KEY_PANIC_ENABLED = booleanPreferencesKey("panic_shake_enabled")
        private val KEY_PANIC_EXIT_FIRST = booleanPreferencesKey("panic_exit_app_first")
        private val KEY_PANIC_SENSITIVITY = stringPreferencesKey("panic_sensitivity")
        private val KEY_INTRUDER_ENABLED = booleanPreferencesKey("intruder_trap_enabled")
        private val KEY_BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")

        // v2.0 keys
        private val KEY_DOUBLE_TAP_LOCK = booleanPreferencesKey("double_tap_lock")
        private val KEY_SWIPE_LEFT_ACTION = stringPreferencesKey("swipe_left_action")
        private val KEY_SWIPE_LEFT_APP = stringPreferencesKey("swipe_left_app")
        private val KEY_SWIPE_RIGHT_ACTION = stringPreferencesKey("swipe_right_action")
        private val KEY_SWIPE_RIGHT_APP = stringPreferencesKey("swipe_right_app")
        private val KEY_SHOW_FREQUENT = booleanPreferencesKey("show_frequent_row")
        private val KEY_GRID_COLUMNS = intPreferencesKey("grid_columns")
        private val KEY_ICON_SHAPE = stringPreferencesKey("icon_shape")
        private val KEY_ICON_SIZE = stringPreferencesKey("icon_size")
        private val KEY_HIDE_HOME_LABELS = booleanPreferencesKey("hide_home_labels")
        private val KEY_RELOCK_TIMER = stringPreferencesKey("relock_timer")
        // v3.0 keys
        private val KEY_FLIP_TO_LOCK = booleanPreferencesKey("flip_to_lock")
        private val KEY_ANTI_TAMPER = booleanPreferencesKey("anti_tamper")
        private val KEY_NOTIF_CLOAK = booleanPreferencesKey("notif_cloak_enabled")
        private val KEY_NOTIF_CLOAK_MODE = stringPreferencesKey("notif_cloak_mode")
        private val KEY_UPDATE_REPO = stringPreferencesKey("update_repo_slug")
        private val KEY_LAST_UPDATE_CHECK = androidx.datastore.preferences.core.longPreferencesKey("last_update_check_ms")
        // v4.0 keys
        private val KEY_PERF_MODE = stringPreferencesKey("v4_perf_mode")
        private val KEY_LUXURY_THEME = stringPreferencesKey("v4_luxury_theme")
        private val KEY_ICON_STYLE = stringPreferencesKey("v4_icon_style")
        private val KEY_CLOCK_STYLE = stringPreferencesKey("v4_clock_style")
        private val KEY_SHOW_CLOCK_META = booleanPreferencesKey("v4_show_clock_meta")
        private val KEY_PURE_STEALTH_TEXT = booleanPreferencesKey("v4_pure_stealth_text")
        private val KEY_WALLPAPER_DIM = intPreferencesKey("v4_wallpaper_dim")
        private val KEY_EDGE_ENABLED = booleanPreferencesKey("v4_edge_enabled")
        private val KEY_EDGE_SIDE = stringPreferencesKey("v4_edge_side")
        private val KEY_EDGE_HEIGHT = intPreferencesKey("v4_edge_height")
        private val KEY_AUTO_STEALTH_ENABLED = booleanPreferencesKey("v4_auto_stealth_enabled")
        private val KEY_AUTO_STEALTH_START = intPreferencesKey("v4_auto_stealth_start")
        private val KEY_AUTO_STEALTH_END = intPreferencesKey("v4_auto_stealth_end")
        private val KEY_AUTO_STEALTH_GUEST = booleanPreferencesKey("v4_auto_stealth_guest")
        private val KEY_AUTO_STEALTH_NIGHT = booleanPreferencesKey("v4_auto_stealth_night")
        private val KEY_FOCUS_LIMITS_JSON = stringPreferencesKey("v4_focus_limits_json")
        // v5.0 keys
        private val KEY_SMART_COMMAND_BAR = booleanPreferencesKey("v5_smart_command_bar")
        private val KEY_CLIPBOARD_TIMER = stringPreferencesKey("v5_clipboard_clear_timer")
        // v5.4 keys
        private val KEY_ICON_BUBBLE_STYLE = stringPreferencesKey("v54_icon_bubble_style")
        private val KEY_DONT_SHOW_FREEFORM = booleanPreferencesKey("v54_dont_show_freeform_dialog")
    }

    val intrudersDir: File by lazy {
        File(context.filesDir, "intruders").apply { if (!exists()) mkdirs() }
    }

    private val intruderLogFile: File by lazy {
        File(intrudersDir, "log.json")
    }

    private val launchCountsFile: File by lazy {
        File(context.filesDir, "launch_counts.json")
    }

    private val _intruderLogsFlow = MutableStateFlow<List<IntruderLogEntry>>(emptyList())
    val intruderLogsFlow: StateFlow<List<IntruderLogEntry>> = _intruderLogsFlow.asStateFlow()

    private val _launchCountsFlow = MutableStateFlow<Map<String, Int>>(emptyMap())
    val launchCountsFlow: StateFlow<Map<String, Int>> = _launchCountsFlow.asStateFlow()

    val dataFlow: Flow<StoredLauncherData> = context.phantomDataStore.data.map { prefs ->
        mapPreferences(prefs)
    }

    suspend fun getSnapshot(): StoredLauncherData = dataFlow.first()

    private fun mapPreferences(prefs: Preferences): StoredLauncherData {
        val legacyFavs = decodeStringList(prefs[KEY_FAV_JSON])
        val resolvedPages = normalizeHomePages(
            decodeHomePages(prefs[KEY_HOME_PAGES_JSON]).ifEmpty {
                listOf(legacyFavs, emptyList())
            },
        )
        return StoredLauncherData(
            hiddenPackages = prefs[KEY_HIDDEN] ?: emptySet(),
            lockedPackages = prefs[KEY_LOCKED] ?: emptySet(),
            guestShieldPackages = prefs[KEY_GUEST] ?: emptySet(),
            dockPackages = decodeStringList(prefs[KEY_DOCK_JSON]),
            favoritePackages = resolvedPages.flatten().distinct(),
            homePages = resolvedPages,
            customOverrides = decodeOverrides(prefs[KEY_OVERRIDES_JSON]),
            realPinHash = prefs[KEY_REAL_PIN_HASH],
            realPinSalt = prefs[KEY_REAL_PIN_SALT],
            decoyPinHash = prefs[KEY_DECOY_PIN_HASH],
            decoyPinSalt = prefs[KEY_DECOY_PIN_SALT],
            secretCode = prefs[KEY_SECRET_CODE]?.takeIf { it.isNotBlank() } ?: "#786#",
            fakeCrashMode = prefs[KEY_FAKE_CRASH] ?: false,
            guestShieldActive = prefs[KEY_GUEST_ACTIVE] ?: false,
            panicShakeEnabled = prefs[KEY_PANIC_ENABLED] ?: false,
            panicExitAppFirst = prefs[KEY_PANIC_EXIT_FIRST] ?: true,
            panicSensitivity = PanicSensitivity.fromKey(prefs[KEY_PANIC_SENSITIVITY]),
            intruderTrapEnabled = prefs[KEY_INTRUDER_ENABLED] ?: true,
            biometricEnabled = prefs[KEY_BIOMETRIC_ENABLED] ?: true,
            doubleTapToLockEnabled = prefs[KEY_DOUBLE_TAP_LOCK] ?: true,
            swipeLeftAction = GestureAction.fromKey(prefs[KEY_SWIPE_LEFT_ACTION]),
            swipeLeftAppPackage = prefs[KEY_SWIPE_LEFT_APP]?.takeIf { it.isNotBlank() },
            swipeRightAction = GestureAction.fromKey(prefs[KEY_SWIPE_RIGHT_ACTION]),
            swipeRightAppPackage = prefs[KEY_SWIPE_RIGHT_APP]?.takeIf { it.isNotBlank() },
            showFrequentRow = prefs[KEY_SHOW_FREQUENT] ?: true,
            gridColumns = (prefs[KEY_GRID_COLUMNS] ?: 4).coerceIn(4, 5),
            iconShape = IconShapeOption.fromKey(prefs[KEY_ICON_SHAPE]),
            iconSize = IconSizeOption.fromKey(prefs[KEY_ICON_SIZE]),
            hideHomeLabels = prefs[KEY_HIDE_HOME_LABELS] ?: false,
            relockTimer = RelockTimer.fromKey(prefs[KEY_RELOCK_TIMER]),
            flipToLockEnabled = prefs[KEY_FLIP_TO_LOCK] ?: false,
            antiTamperEnabled = prefs[KEY_ANTI_TAMPER] ?: false,
            notificationCloakEnabled = prefs[KEY_NOTIF_CLOAK] ?: false,
            notificationCloakMode = NotificationCloakMode.fromKey(prefs[KEY_NOTIF_CLOAK_MODE]),
            updateRepoSlug = prefs[KEY_UPDATE_REPO]?.takeIf { it.isNotBlank() } ?: AppUpdater.DEFAULT_REPO_SLUG,
            lastUpdateCheckMillis = prefs[KEY_LAST_UPDATE_CHECK] ?: 0L,
            performanceMode = PerformanceMode.fromKey(prefs[KEY_PERF_MODE]),
            luxuryTheme = LuxuryThemeOption.fromKey(prefs[KEY_LUXURY_THEME]),
            iconStyle = IconStyleOption.fromKey(prefs[KEY_ICON_STYLE]),
            clockStyle = ClockStyleOption.fromKey(prefs[KEY_CLOCK_STYLE]),
            showClockMeta = prefs[KEY_SHOW_CLOCK_META] ?: true,
            pureStealthTextMode = prefs[KEY_PURE_STEALTH_TEXT] ?: false,
            wallpaperDimPercent = (prefs[KEY_WALLPAPER_DIM] ?: 45).coerceIn(0, 85),
            edgePanelEnabled = prefs[KEY_EDGE_ENABLED] ?: false,
            edgePanelSide = EdgePanelSide.fromKey(prefs[KEY_EDGE_SIDE]),
            edgePanelHeightPercent = (prefs[KEY_EDGE_HEIGHT] ?: 28).coerceIn(18, 48),
            autoStealthEnabled = prefs[KEY_AUTO_STEALTH_ENABLED] ?: false,
            autoStealthStartMin = (prefs[KEY_AUTO_STEALTH_START] ?: (9 * 60)).coerceIn(0, 1439),
            autoStealthEndMin = (prefs[KEY_AUTO_STEALTH_END] ?: (17 * 60)).coerceIn(0, 1439),
            autoStealthGuestShield = prefs[KEY_AUTO_STEALTH_GUEST] ?: true,
            autoStealthCalmNight = prefs[KEY_AUTO_STEALTH_NIGHT] ?: false,
            focusLimits = decodeIntMap(prefs[KEY_FOCUS_LIMITS_JSON]),
            smartCommandBarEnabled = prefs[KEY_SMART_COMMAND_BAR] ?: true,
            clipboardClearTimer = ClipboardClearTimer.fromKey(prefs[KEY_CLIPBOARD_TIMER]),
            iconBubbleStyle = IconBubbleStyle.fromKey(prefs[KEY_ICON_BUBBLE_STYLE]),
            dontShowFreeformDialog = prefs[KEY_DONT_SHOW_FREEFORM] ?: false,
        )
    }

    // --- PIN & Security ---

    suspend fun setRealPin(pin: String) {
        val salt = SecurityUtils.generateSaltBase64()
        val hash = withContext(Dispatchers.Default) { SecurityUtils.hashPin(pin, salt) }
        context.phantomDataStore.edit {
            it[KEY_REAL_PIN_SALT] = salt
            it[KEY_REAL_PIN_HASH] = hash
        }
    }

    suspend fun setDecoyPin(pin: String) {
        val salt = SecurityUtils.generateSaltBase64()
        val hash = withContext(Dispatchers.Default) { SecurityUtils.hashPin(pin, salt) }
        context.phantomDataStore.edit {
            it[KEY_DECOY_PIN_SALT] = salt
            it[KEY_DECOY_PIN_HASH] = hash
        }
    }

    suspend fun verifyVaultPin(pin: String): VaultAuthMode = withContext(Dispatchers.Default) {
        val snap = getSnapshot()
        if (SecurityUtils.verifyPin(pin, snap.realPinHash, snap.realPinSalt)) {
            VaultAuthMode.REAL
        } else if (SecurityUtils.verifyPin(pin, snap.decoyPinHash, snap.decoyPinSalt)) {
            VaultAuthMode.DECOY
        } else {
            VaultAuthMode.NONE
        }
    }

    suspend fun verifyRealPin(pin: String): Boolean = withContext(Dispatchers.Default) {
        val snap = getSnapshot()
        SecurityUtils.verifyPin(pin, snap.realPinHash, snap.realPinSalt)
    }

    suspend fun setSecretCode(code: String) {
        val normalized = SecurityUtils.normalizeSecretCode(code)
        if (normalized.isEmpty()) return
        context.phantomDataStore.edit { it[KEY_SECRET_CODE] = normalized }
    }

    suspend fun setFakeCrashMode(enabled: Boolean) {
        context.phantomDataStore.edit { it[KEY_FAKE_CRASH] = enabled }
    }

    suspend fun setGuestShieldActive(active: Boolean) {
        context.phantomDataStore.edit { it[KEY_GUEST_ACTIVE] = active }
    }

    suspend fun setPanicShakeEnabled(enabled: Boolean) {
        context.phantomDataStore.edit { it[KEY_PANIC_ENABLED] = enabled }
    }

    suspend fun setPanicExitAppFirst(enabled: Boolean) {
        context.phantomDataStore.edit { it[KEY_PANIC_EXIT_FIRST] = enabled }
    }

    suspend fun setPanicSensitivity(sensitivity: PanicSensitivity) {
        context.phantomDataStore.edit { it[KEY_PANIC_SENSITIVITY] = sensitivity.key }
    }

    suspend fun setIntruderTrapEnabled(enabled: Boolean) {
        context.phantomDataStore.edit { it[KEY_INTRUDER_ENABLED] = enabled }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.phantomDataStore.edit { it[KEY_BIOMETRIC_ENABLED] = enabled }
    }

    // --- v2.0 Gestures, Layout & Re-lock Timer ---

    suspend fun setDoubleTapToLockEnabled(enabled: Boolean) {
        context.phantomDataStore.edit { it[KEY_DOUBLE_TAP_LOCK] = enabled }
    }

    suspend fun setSwipeLeftAction(action: GestureAction, appPackage: String?) {
        context.phantomDataStore.edit {
            it[KEY_SWIPE_LEFT_ACTION] = action.key
            if (appPackage.isNullOrBlank()) it.remove(KEY_SWIPE_LEFT_APP)
            else it[KEY_SWIPE_LEFT_APP] = appPackage
        }
    }

    suspend fun setSwipeRightAction(action: GestureAction, appPackage: String?) {
        context.phantomDataStore.edit {
            it[KEY_SWIPE_RIGHT_ACTION] = action.key
            if (appPackage.isNullOrBlank()) it.remove(KEY_SWIPE_RIGHT_APP)
            else it[KEY_SWIPE_RIGHT_APP] = appPackage
        }
    }

    suspend fun setShowFrequentRow(enabled: Boolean) {
        context.phantomDataStore.edit { it[KEY_SHOW_FREQUENT] = enabled }
    }

    suspend fun setGridColumns(columns: Int) {
        context.phantomDataStore.edit { it[KEY_GRID_COLUMNS] = columns.coerceIn(4, 5) }
    }

    suspend fun setIconShape(shape: IconShapeOption) {
        context.phantomDataStore.edit { it[KEY_ICON_SHAPE] = shape.key }
    }

    suspend fun setIconSize(size: IconSizeOption) {
        context.phantomDataStore.edit { it[KEY_ICON_SIZE] = size.key }
    }

    suspend fun setHideHomeLabels(hide: Boolean) {
        context.phantomDataStore.edit { it[KEY_HIDE_HOME_LABELS] = hide }
    }

    suspend fun setRelockTimer(timer: RelockTimer) {
        context.phantomDataStore.edit { it[KEY_RELOCK_TIMER] = timer.key }
    }

    // --- v3.0 setters ---

    suspend fun setFlipToLockEnabled(enabled: Boolean) {
        context.phantomDataStore.edit { it[KEY_FLIP_TO_LOCK] = enabled }
    }

    suspend fun setAntiTamperEnabled(enabled: Boolean) {
        context.phantomDataStore.edit { it[KEY_ANTI_TAMPER] = enabled }
    }

    suspend fun setNotificationCloakEnabled(enabled: Boolean) {
        context.phantomDataStore.edit { it[KEY_NOTIF_CLOAK] = enabled }
    }

    suspend fun setNotificationCloakMode(mode: NotificationCloakMode) {
        context.phantomDataStore.edit { it[KEY_NOTIF_CLOAK_MODE] = mode.key }
    }

    suspend fun setUpdateRepoSlug(slug: String) {
        val cleaned = slug.trim().ifEmpty { AppUpdater.DEFAULT_REPO_SLUG }
        context.phantomDataStore.edit { it[KEY_UPDATE_REPO] = cleaned }
    }

    suspend fun setLastUpdateCheckMillis(ts: Long) {
        context.phantomDataStore.edit { it[KEY_LAST_UPDATE_CHECK] = ts }
    }

    // --- v4.0 setters ---

    suspend fun setPerformanceMode(mode: PerformanceMode) {
        context.phantomDataStore.edit { it[KEY_PERF_MODE] = mode.key }
    }

    suspend fun setLuxuryTheme(theme: LuxuryThemeOption) {
        context.phantomDataStore.edit { it[KEY_LUXURY_THEME] = theme.key }
    }

    suspend fun setIconStyle(style: IconStyleOption) {
        context.phantomDataStore.edit { it[KEY_ICON_STYLE] = style.key }
    }

    suspend fun setClockStyle(style: ClockStyleOption) {
        context.phantomDataStore.edit { it[KEY_CLOCK_STYLE] = style.key }
    }

    suspend fun setShowClockMeta(show: Boolean) {
        context.phantomDataStore.edit { it[KEY_SHOW_CLOCK_META] = show }
    }

    suspend fun setPureStealthTextMode(enabled: Boolean) {
        context.phantomDataStore.edit { it[KEY_PURE_STEALTH_TEXT] = enabled }
    }

    suspend fun setWallpaperDimPercent(percent: Int) {
        context.phantomDataStore.edit { it[KEY_WALLPAPER_DIM] = percent.coerceIn(0, 85) }
    }

    suspend fun setEdgePanelEnabled(enabled: Boolean) {
        context.phantomDataStore.edit { it[KEY_EDGE_ENABLED] = enabled }
    }

    suspend fun setEdgePanelSide(side: EdgePanelSide) {
        context.phantomDataStore.edit { it[KEY_EDGE_SIDE] = side.key }
    }

    suspend fun setEdgePanelHeightPercent(percent: Int) {
        context.phantomDataStore.edit { it[KEY_EDGE_HEIGHT] = percent.coerceIn(18, 48) }
    }

    suspend fun setAutoStealthEnabled(enabled: Boolean) {
        context.phantomDataStore.edit { it[KEY_AUTO_STEALTH_ENABLED] = enabled }
    }

    suspend fun setAutoStealthWindow(startMin: Int, endMin: Int) {
        context.phantomDataStore.edit {
            it[KEY_AUTO_STEALTH_START] = startMin.coerceIn(0, 1439)
            it[KEY_AUTO_STEALTH_END] = endMin.coerceIn(0, 1439)
        }
    }

    suspend fun setAutoStealthGuestShield(enabled: Boolean) {
        context.phantomDataStore.edit { it[KEY_AUTO_STEALTH_GUEST] = enabled }
    }

    suspend fun setAutoStealthCalmNight(enabled: Boolean) {
        context.phantomDataStore.edit { it[KEY_AUTO_STEALTH_NIGHT] = enabled }
    }

    suspend fun setFocusLimit(packageName: String, limitMinutes: Int) {
        context.phantomDataStore.edit { prefs ->
            val current = decodeIntMap(prefs[KEY_FOCUS_LIMITS_JSON]).toMutableMap()
            if (limitMinutes <= 0) current.remove(packageName) else current[packageName] = limitMinutes
            prefs[KEY_FOCUS_LIMITS_JSON] = encodeIntMap(current)
        }
    }

    // --- v5.0 Smart Command Bar & Clipboard Auto-Clear ---

    suspend fun setSmartCommandBarEnabled(enabled: Boolean) {
        context.phantomDataStore.edit { it[KEY_SMART_COMMAND_BAR] = enabled }
    }

    suspend fun setClipboardClearTimer(timer: ClipboardClearTimer) {
        context.phantomDataStore.edit { it[KEY_CLIPBOARD_TIMER] = timer.key }
    }

    // --- v5.4 Floating Bubble Style & Freeform Prompt Preference ---

    suspend fun setIconBubbleStyle(style: IconBubbleStyle) {
        context.phantomDataStore.edit { it[KEY_ICON_BUBBLE_STYLE] = style.key }
    }

    suspend fun setDontShowFreeformDialog(suppress: Boolean) {
        context.phantomDataStore.edit { it[KEY_DONT_SHOW_FREEFORM] = suppress }
    }

    suspend fun moveFavorite(packageName: String, delta: Int) {
        context.phantomDataStore.edit { prefs ->
            val pages = readNormalizedPages(prefs).map { it.toMutableList() }.toMutableList()
            val pageIdx = pages.indexOfFirst { packageName in it }
            if (pageIdx < 0) return@edit
            val list = pages[pageIdx]
            val idx = list.indexOf(packageName)
            val target = (idx + delta).coerceIn(0, list.lastIndex)
            if (target == idx) return@edit
            val item = list.removeAt(idx)
            list.add(target, item)
            writeHomePages(prefs, pages)
        }
    }

    suspend fun moveFavoriteToPage(packageName: String, targetPage: Int) {
        context.phantomDataStore.edit { prefs ->
            val pages = readNormalizedPages(prefs).map { it.toMutableList() }.toMutableList()
            val safeTarget = targetPage.coerceIn(0, MAX_HOME_PAGES - 1)
            pages.forEach { it.remove(packageName) }
            while (pages.size <= safeTarget) pages.add(mutableListOf())
            if (packageName !in pages[safeTarget]) {
                pages[safeTarget].add(packageName)
            }
            writeHomePages(prefs, pages)
        }
    }

    suspend fun moveDock(packageName: String, delta: Int) {
        context.phantomDataStore.edit { prefs ->
            val list = decodeStringList(prefs[KEY_DOCK_JSON]).toMutableList()
            val idx = list.indexOf(packageName)
            if (idx < 0) return@edit
            val target = (idx + delta).coerceIn(0, list.lastIndex)
            if (target == idx) return@edit
            val item = list.removeAt(idx)
            list.add(target, item)
            prefs[KEY_DOCK_JSON] = encodeStringList(list)
        }
    }

    // --- App lists & Overrides ---

    suspend fun toggleHidden(packageName: String) {
        context.phantomDataStore.edit { prefs ->
            val current = (prefs[KEY_HIDDEN] ?: emptySet()).toMutableSet()
            if (packageName in current) current.remove(packageName) else current.add(packageName)
            prefs[KEY_HIDDEN] = current
        }
    }

    suspend fun toggleLocked(packageName: String) {
        context.phantomDataStore.edit { prefs ->
            val current = (prefs[KEY_LOCKED] ?: emptySet()).toMutableSet()
            if (packageName in current) current.remove(packageName) else current.add(packageName)
            prefs[KEY_LOCKED] = current
        }
    }

    suspend fun toggleGuestShield(packageName: String) {
        context.phantomDataStore.edit { prefs ->
            val current = (prefs[KEY_GUEST] ?: emptySet()).toMutableSet()
            if (packageName in current) current.remove(packageName) else current.add(packageName)
            prefs[KEY_GUEST] = current
        }
    }

    suspend fun saveCustomOverride(packageName: String, override: CustomAppOverride?) {
        context.phantomDataStore.edit { prefs ->
            val current = decodeOverrides(prefs[KEY_OVERRIDES_JSON]).toMutableMap()
            if (override == null ||
                (override.customName.isNullOrBlank() &&
                    override.disguiseIconKey.isNullOrBlank() &&
                    override.customIconPath.isNullOrBlank())
            ) {
                current.remove(packageName)
            } else {
                current[packageName] = override
            }
            prefs[KEY_OVERRIDES_JSON] = encodeOverrides(current)
        }
    }

    suspend fun toggleDockPackage(packageName: String) {
        context.phantomDataStore.edit { prefs ->
            val current = decodeStringList(prefs[KEY_DOCK_JSON]).toMutableList()
            if (current.contains(packageName)) {
                current.remove(packageName)
            } else {
                if (current.size >= 5) current.removeAt(0)
                current.add(packageName)
            }
            prefs[KEY_DOCK_JSON] = encodeStringList(current)
        }
    }

    suspend fun setDockDefaultsIfEmpty(packages: List<String>) {
        context.phantomDataStore.edit { prefs ->
            if (decodeStringList(prefs[KEY_DOCK_JSON]).isEmpty() && packages.isNotEmpty()) {
                prefs[KEY_DOCK_JSON] = encodeStringList(packages.take(5))
            }
        }
    }

    suspend fun toggleFavoritePackage(packageName: String, targetPage: Int = 0) {
        context.phantomDataStore.edit { prefs ->
            val pages = readNormalizedPages(prefs).map { it.toMutableList() }.toMutableList()
            val existingPage = pages.indexOfFirst { packageName in it }
            if (existingPage >= 0) {
                pages[existingPage].remove(packageName)
            } else {
                val safeTarget = targetPage.coerceIn(0, MAX_HOME_PAGES - 1)
                while (pages.size <= safeTarget) pages.add(mutableListOf())
                pages[safeTarget].add(packageName)
            }
            writeHomePages(prefs, pages)
        }
    }

    suspend fun setFavoritesDefaultsIfEmpty(packages: List<String>) {
        context.phantomDataStore.edit { prefs ->
            val existing = readNormalizedPages(prefs)
            if (existing.all { it.isEmpty() } && packages.isNotEmpty()) {
                val seeded = listOf(packages.take(8), emptyList())
                writeHomePages(prefs, seeded)
            }
        }
    }

    suspend fun removePackageReferences(packageName: String) {
        context.phantomDataStore.edit { prefs ->
            prefs[KEY_HIDDEN] = (prefs[KEY_HIDDEN] ?: emptySet()) - packageName
            prefs[KEY_LOCKED] = (prefs[KEY_LOCKED] ?: emptySet()) - packageName
            prefs[KEY_GUEST] = (prefs[KEY_GUEST] ?: emptySet()) - packageName
            prefs[KEY_DOCK_JSON] = encodeStringList(decodeStringList(prefs[KEY_DOCK_JSON]) - packageName)
            val pages = readNormalizedPages(prefs).map { page -> page.filterNot { it == packageName } }
            writeHomePages(prefs, pages)
            val overrides = decodeOverrides(prefs[KEY_OVERRIDES_JSON]).toMutableMap()
            overrides.remove(packageName)
            prefs[KEY_OVERRIDES_JSON] = encodeOverrides(overrides)
        }
    }

    suspend fun restoreFromBackup(
        hidden: Set<String>,
        locked: Set<String>,
        guest: Set<String>,
        dock: List<String>,
        favorites: List<String>,
        overrides: Map<String, CustomAppOverride>,
        secretCode: String,
        fakeCrashMode: Boolean,
        panicShakeEnabled: Boolean,
        panicExitAppFirst: Boolean,
        panicSensitivity: PanicSensitivity,
        intruderTrapEnabled: Boolean,
        biometricEnabled: Boolean,
        doubleTapToLock: Boolean,
        swipeLeftAction: GestureAction,
        swipeLeftApp: String?,
        swipeRightAction: GestureAction,
        swipeRightApp: String?,
        showFrequentRow: Boolean,
        gridColumns: Int,
        iconShape: IconShapeOption,
        iconSize: IconSizeOption,
        hideHomeLabels: Boolean,
        relockTimer: RelockTimer,
    ) {
        context.phantomDataStore.edit { prefs ->
            prefs[KEY_HIDDEN] = hidden
            prefs[KEY_LOCKED] = locked
            prefs[KEY_GUEST] = guest
            prefs[KEY_DOCK_JSON] = encodeStringList(dock)
            prefs[KEY_FAV_JSON] = encodeStringList(favorites)
            prefs[KEY_OVERRIDES_JSON] = encodeOverrides(overrides)
            if (secretCode.trim().length >= 3) prefs[KEY_SECRET_CODE] = secretCode.trim()
            prefs[KEY_FAKE_CRASH] = fakeCrashMode
            prefs[KEY_PANIC_ENABLED] = panicShakeEnabled
            prefs[KEY_PANIC_EXIT_FIRST] = panicExitAppFirst
            prefs[KEY_PANIC_SENSITIVITY] = panicSensitivity.key
            prefs[KEY_INTRUDER_ENABLED] = intruderTrapEnabled
            prefs[KEY_BIOMETRIC_ENABLED] = biometricEnabled
            prefs[KEY_DOUBLE_TAP_LOCK] = doubleTapToLock
            prefs[KEY_SWIPE_LEFT_ACTION] = swipeLeftAction.key
            if (swipeLeftApp.isNullOrBlank()) prefs.remove(KEY_SWIPE_LEFT_APP)
            else prefs[KEY_SWIPE_LEFT_APP] = swipeLeftApp
            prefs[KEY_SWIPE_RIGHT_ACTION] = swipeRightAction.key
            if (swipeRightApp.isNullOrBlank()) prefs.remove(KEY_SWIPE_RIGHT_APP)
            else prefs[KEY_SWIPE_RIGHT_APP] = swipeRightApp
            prefs[KEY_SHOW_FREQUENT] = showFrequentRow
            prefs[KEY_GRID_COLUMNS] = gridColumns.coerceIn(4, 5)
            prefs[KEY_ICON_SHAPE] = iconShape.key
            prefs[KEY_ICON_SIZE] = iconSize.key
            prefs[KEY_HIDE_HOME_LABELS] = hideHomeLabels
            prefs[KEY_RELOCK_TIMER] = relockTimer.key
        }
    }

    // --- Lightweight JSON App Launch Counter (off Main Thread) ---

    suspend fun loadLaunchCounts(): Map<String, Int> = withContext(Dispatchers.IO) {
        val map = if (!launchCountsFile.exists()) {
            emptyMap()
        } else {
            runCatching {
                val root = JSONObject(launchCountsFile.readText(Charsets.UTF_8))
                buildMap {
                    val keys = root.keys()
                    while (keys.hasNext()) {
                        val pkg = keys.next()
                        val count = root.optInt(pkg, 0)
                        if (count > 0) put(pkg, count)
                    }
                }
            }.getOrDefault(emptyMap())
        }
        _launchCountsFlow.value = map
        map
    }

    suspend fun recordAppLaunch(packageName: String) = withContext(Dispatchers.IO) {
        val updated = _launchCountsFlow.value.toMutableMap()
        updated[packageName] = (updated[packageName] ?: 0) + 1
        // Keep map compact on tiny devices (top 80 entries max)
        val trimmed = if (updated.size > 80) {
            updated.entries.sortedByDescending { it.value }.take(80).associate { it.key to it.value }
        } else {
            updated
        }
        _launchCountsFlow.value = trimmed
        runCatching {
            val obj = JSONObject()
            trimmed.forEach { (k, v) -> obj.put(k, v) }
            launchCountsFile.writeText(obj.toString(), Charsets.UTF_8)
        }
    }

    // --- Lightweight JSON Intruder Log (auto-pruned to latest 20 entries) ---

    suspend fun loadIntruderLogs(): List<IntruderLogEntry> = withContext(Dispatchers.IO) {
        val entries = readIntruderLogsInternal()
        _intruderLogsFlow.value = entries
        entries
    }

    suspend fun addIntruderLog(
        targetAppName: String,
        targetPackage: String,
        photoPath: String,
    ) = withContext(Dispatchers.IO) {
        val current = readIntruderLogsInternal().toMutableList()
        current.add(
            0,
            IntruderLogEntry(
                id = UUID.randomUUID().toString(),
                timestampMillis = System.currentTimeMillis(),
                targetAppName = targetAppName,
                targetPackage = targetPackage,
                photoPath = photoPath,
            ),
        )
        if (current.size > MAX_INTRUDER_LOGS) {
            val removed = current.subList(MAX_INTRUDER_LOGS, current.size).toList()
            removed.forEach { entry ->
                if (entry.photoPath.isNotEmpty()) {
                    runCatching { File(entry.photoPath).delete() }
                }
            }
            current.subList(MAX_INTRUDER_LOGS, current.size).clear()
        }
        writeIntruderLogsInternal(current)
        _intruderLogsFlow.value = current
    }

    suspend fun clearAllIntruderLogs() = withContext(Dispatchers.IO) {
        val current = readIntruderLogsInternal()
        current.forEach { entry ->
            if (entry.photoPath.isNotEmpty()) {
                runCatching { File(entry.photoPath).delete() }
            }
        }
        intrudersDir.listFiles()?.forEach { file ->
            if (file.extension.equals("jpg", ignoreCase = true) ||
                file.extension.equals("jpeg", ignoreCase = true)
            ) {
                runCatching { file.delete() }
            }
        }
        runCatching { intruderLogFile.delete() }
        _intruderLogsFlow.value = emptyList()
    }

    private fun readIntruderLogsInternal(): List<IntruderLogEntry> {
        if (!intruderLogFile.exists()) return emptyList()
        return runCatching {
            val array = JSONArray(intruderLogFile.readText())
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        IntruderLogEntry(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            timestampMillis = obj.optLong("ts", 0L),
                            targetAppName = obj.optString("app", "Unknown"),
                            targetPackage = obj.optString("pkg", ""),
                            photoPath = obj.optString("photo", ""),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun writeIntruderLogsInternal(entries: List<IntruderLogEntry>) {
        runCatching {
            val array = JSONArray()
            entries.forEach { entry ->
                array.put(
                    JSONObject().apply {
                        put("id", entry.id)
                        put("ts", entry.timestampMillis)
                        put("app", entry.targetAppName)
                        put("pkg", entry.targetPackage)
                        put("photo", entry.photoPath)
                    },
                )
            }
            intruderLogFile.writeText(array.toString())
        }
    }

    private fun readNormalizedPages(prefs: Preferences): List<List<String>> {
        val raw = decodeHomePages(prefs[KEY_HOME_PAGES_JSON]).ifEmpty {
            listOf(decodeStringList(prefs[KEY_FAV_JSON]), emptyList())
        }
        return normalizeHomePages(raw)
    }

    private fun writeHomePages(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        pages: List<List<String>>,
    ) {
        val normalized = normalizeHomePages(pages)
        prefs[KEY_HOME_PAGES_JSON] = encodeHomePages(normalized)
        prefs[KEY_FAV_JSON] = encodeStringList(normalized.flatten().distinct())
    }

    private fun normalizeHomePages(raw: List<List<String>>): List<List<String>> {
        val seen = HashSet<String>()
        val cleaned = raw.take(MAX_HOME_PAGES).map { page ->
            page.filter { it.isNotBlank() && seen.add(it) }
        }.toMutableList()
        while (cleaned.size > DEFAULT_HOME_PAGES && cleaned.last().isEmpty()) {
            cleaned.removeAt(cleaned.lastIndex)
        }
        while (cleaned.size < DEFAULT_HOME_PAGES) {
            cleaned.add(emptyList())
        }
        return cleaned
    }

    private fun decodeHomePages(json: String?): List<List<String>> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val outer = JSONArray(json)
            List(outer.length()) { i ->
                val inner = outer.optJSONArray(i) ?: return@List emptyList()
                List(inner.length()) { j -> inner.optString(j) }.filter { it.isNotBlank() }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeHomePages(pages: List<List<String>>): String {
        val outer = JSONArray()
        pages.forEach { page ->
            val inner = JSONArray()
            page.forEach { inner.put(it) }
            outer.put(inner)
        }
        return outer.toString()
    }

    private fun decodeStringList(json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { i -> arr.getString(i) }
        }.getOrDefault(emptyList())
    }

    private fun encodeStringList(items: List<String>): String {
        val arr = JSONArray()
        items.forEach { arr.put(it) }
        return arr.toString()
    }

    private fun decodeOverrides(json: String?): Map<String, CustomAppOverride> {
        if (json.isNullOrBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(json)
            buildMap {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val pkg = keys.next()
                    val obj = root.getJSONObject(pkg)
                    put(
                        pkg,
                        CustomAppOverride(
                            customName = obj.optString("name").takeIf { it.isNotBlank() },
                            disguiseIconKey = obj.optString("disguise").takeIf { it.isNotBlank() },
                            customIconPath = obj.optString("iconPath").takeIf { it.isNotBlank() },
                        ),
                    )
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun encodeOverrides(map: Map<String, CustomAppOverride>): String {
        val root = JSONObject()
        map.forEach { (pkg, override) ->
            root.put(
                pkg,
                JSONObject().apply {
                    override.customName?.let { put("name", it) }
                    override.disguiseIconKey?.let { put("disguise", it) }
                    override.customIconPath?.let { put("iconPath", it) }
                },
            )
        }
        return root.toString()
    }

    private fun decodeIntMap(json: String?): Map<String, Int> {
        if (json.isNullOrBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(json)
            buildMap {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = root.optInt(k, 0)
                    if (v > 0) put(k, v)
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun encodeIntMap(map: Map<String, Int>): String {
        val root = JSONObject()
        map.forEach { (k, v) -> root.put(k, v) }
        return root.toString()
    }
}
