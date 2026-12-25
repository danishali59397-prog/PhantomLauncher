package com.example.data

import androidx.compose.runtime.Immutable

@Immutable
enum class DisguiseIcon(val key: String, val label: String) {
    CALCULATOR("calculator", "Calculator"),
    NOTES("notes", "Notes"),
    CLOCK("clock", "Clock"),
    WEATHER("weather", "Weather"),
    CALENDAR("calendar", "Calendar"),
    FILES("files", "Files");

    companion object {
        fun fromKey(key: String?): DisguiseIcon? = entries.firstOrNull { it.key == key }
    }
}

@Immutable
enum class LuxuryThemeOption(val key: String, val label: String, val previewHex: Long) {
    OBSIDIAN_STEALTH("obsidian", "Obsidian", 0xFF00E5FF),
    ROYAL_GOLD_NOIR("gold", "Royal Gold", 0xFFE5C158),
    CYBER_EMERALD("emerald", "Emerald", 0xFF00F5A0),
    CRIMSON_PHANTOM("crimson", "Crimson", 0xFFFF2E54),
    ARCTIC_GLASS("arctic", "Arctic", 0xFF7DD3FC),
    WALLPAPER_SYNC("wallpaper", "Wallpaper", 0xFFA78BFA);

    companion object {
        fun fromKey(key: String?): LuxuryThemeOption =
            entries.firstOrNull { it.key == key } ?: OBSIDIAN_STEALTH
    }
}

@Immutable
enum class IconStyleOption(val key: String, val label: String) {
    ORIGINAL("original", "Original"),
    OBSIDIAN_METALLIC("metallic", "Metallic"),
    MONOCHROME("mono", "Mono Gold/Theme"),
    FROSTED_GLASS("glass", "Glass Badge");

    companion object {
        fun fromKey(key: String?): IconStyleOption =
            entries.firstOrNull { it.key == key } ?: ORIGINAL
    }
}

@Immutable
enum class IconBubbleStyle(val key: String, val label: String) {
    BUBBLE("bubble", "Glass Bubble"),
    JEWEL("jewel", "Jewel"),
    AURA("aura", "Aura Ring"),
    FROST("frost", "Frosted");

    companion object {
        fun fromKey(key: String?): IconBubbleStyle =
            entries.firstOrNull { it.key == key } ?: BUBBLE
    }
}

@Immutable
enum class ClockStyleOption(val key: String, val label: String) {
    MINIMAL_DIGITAL("minimal", "Minimal"),
    LUXURY_THIN("luxury_thin", "Luxury Thin"),
    BOLD_SPLIT_TILE("split_tile", "Split Tile"),
    VERTICAL_CYBER("cyber_stack", "Cyber Stack");

    companion object {
        fun fromKey(key: String?): ClockStyleOption =
            entries.firstOrNull { it.key == key } ?: MINIMAL_DIGITAL
    }
}

@Immutable
enum class EdgePanelSide(val key: String, val label: String) {
    RIGHT("right", "Right Edge"),
    LEFT("left", "Left Edge");

    companion object {
        fun fromKey(key: String?): EdgePanelSide =
            entries.firstOrNull { it.key == key } ?: RIGHT
    }
}

@Immutable
enum class PanicSensitivity(val key: String, val label: String, val gThreshold: Float) {
    LOW("low", "Low", 3.1f),
    MEDIUM("medium", "Medium", 2.35f),
    HIGH("high", "High", 1.75f);

    companion object {
        fun fromKey(key: String?): PanicSensitivity =
            entries.firstOrNull { it.key == key } ?: MEDIUM
    }
}

@Immutable
enum class GestureAction(val key: String, val label: String) {
    NONE("none", "None"),
    TOGGLE_GUEST_SHIELD("toggle_guest_shield", "Turn Guest Shield On/Off"),
    BLACKOUT_CURTAIN("blackout_curtain", "Turn On Blackout Screen"),
    TOGGLE_FLASHLIGHT("toggle_flashlight", "Turn Flashlight On/Off"),
    EXPAND_NOTIFICATIONS("expand_notifications", "Pull Down Notifications"),
    LAUNCH_APP("launch_app", "Open a Chosen App");

    companion object {
        fun fromKey(key: String?): GestureAction =
            entries.firstOrNull { it.key == key } ?: NONE
    }
}

@Immutable
enum class NotificationCloakMode(val key: String, val label: String) {
    SILENT("silent", "Total Silence"),
    DECOY("decoy", "Show Fake Sync Note");

    companion object {
        fun fromKey(key: String?): NotificationCloakMode =
            entries.firstOrNull { it.key == key } ?: SILENT
    }
}

@Immutable
enum class IconShapeOption(val key: String, val label: String) {
    SYSTEM("system", "Normal"),
    CIRCLE("circle", "Circle"),
    SQUIRCLE("squircle", "Soft"),
    ROUNDED_SQUARE("rounded", "Square");

    companion object {
        fun fromKey(key: String?): IconShapeOption =
            entries.firstOrNull { it.key == key } ?: SQUIRCLE
    }
}

@Immutable
enum class IconSizeOption(val key: String, val label: String, val dpValue: Int) {
    COMPACT("compact", "Small", 44),
    STANDARD("standard", "Medium", 52),
    LARGE("large", "Large", 58);

    companion object {
        fun fromKey(key: String?): IconSizeOption =
            entries.firstOrNull { it.key == key } ?: STANDARD
    }
}

@Immutable
enum class RelockTimer(val key: String, val label: String, val timeoutMs: Long) {
    IMMEDIATELY("immediate", "Right Away", 0L),
    AFTER_30S("30s", "After 30 Seconds", 30_000L),
    AFTER_1M("1m", "After 1 Minute", 60_000L),
    SCREEN_OFF("screen_off", "When Screen Turns Off", Long.MAX_VALUE);

    companion object {
        fun fromKey(key: String?): RelockTimer =
            entries.firstOrNull { it.key == key } ?: SCREEN_OFF
    }
}

@Immutable
enum class OverlayScreen {
    HOME,
    DRAWER,
    CONTROL_CENTER,
    VAULT_GATE,
    VAULT_REAL,
    VAULT_DECOY,
    SECURITY_LOG_GATE,
    SECURITY_LOG,
    GUEST_UNLOCK_GATE,
    ANTI_TAMPER_GATE,
}

@Immutable
enum class VaultAuthMode {
    REAL,
    DECOY,
    NONE,
}

@Immutable
data class CustomAppOverride(
    val customName: String? = null,
    val disguiseIconKey: String? = null,
    val customIconPath: String? = null,
)

@Immutable
data class AppEntry(
    val packageName: String,
    val activityName: String,
    val originalLabel: String,
    val displayLabel: String,
    val sortLetter: String,
    val disguiseIconKey: String? = null,
    val customIconPath: String? = null,
    val isHidden: Boolean = false,
    val isLocked: Boolean = false,
    val isGuestShielded: Boolean = false,
    val isDocked: Boolean = false,
    val isFavorite: Boolean = false,
    val iconVersion: Int = 0,
)

@Immutable
data class VaultNote(
    val id: String,
    val title: String,
    val content: String,
    val updatedAtMillis: Long,
)

@Immutable
data class VaultAlertEntry(
    val id: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val timestampMillis: Long,
)

@Immutable
data class UpdateUiState(
    val isChecking: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadProgress: Int = 0,
    val latestVersion: String? = null,
    val releaseNotes: String? = null,
    val apkDownloadUrl: String? = null,
    val apkFileName: String? = null,
    val isUpdateAvailable: Boolean = false,
    val statusText: String? = null,
)

@Immutable
data class SecuritySettings(
    val isPinConfigured: Boolean = false,
    val hasDecoyPin: Boolean = false,
    val secretCode: String = "#786#",
    val fakeCrashMode: Boolean = false,
    val guestShieldActive: Boolean = false,
    val panicShakeEnabled: Boolean = false,
    val flipToLockEnabled: Boolean = false,
    val panicExitAppFirst: Boolean = true,
    val panicSensitivity: PanicSensitivity = PanicSensitivity.MEDIUM,
    val intruderTrapEnabled: Boolean = true,
    val biometricEnabled: Boolean = true,
    val antiTamperEnabled: Boolean = false,
    val notificationCloakEnabled: Boolean = false,
    val notificationCloakMode: NotificationCloakMode = NotificationCloakMode.SILENT,
    val hiddenCount: Int = 0,
    val lockedCount: Int = 0,
    val guestShieldCount: Int = 0,
    // v2.0 settings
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
    // v3.0 updater settings
    val updateRepoSlug: String = AppUpdater.DEFAULT_REPO_SLUG,
    val lastUpdateCheckMillis: Long = 0L,
    // v4.0 flagship adaptive, luxury look, edge panel, schedule & focus shield settings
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
    val autoStealthStartMin: Int = 9 * 60, // 09:00
    val autoStealthEndMin: Int = 17 * 60,  // 17:00
    val autoStealthGuestShield: Boolean = true,
    val autoStealthCalmNight: Boolean = false,
    val focusLimits: Map<String, Int> = emptyMap(),
    // v5.0 smart tools & stealth extras
    val smartCommandBarEnabled: Boolean = true,
    val clipboardClearTimer: ClipboardClearTimer = ClipboardClearTimer.SEC_60,
    // v5.4 floating bubble styles & freeform dialog suppression
    val iconBubbleStyle: IconBubbleStyle = IconBubbleStyle.BUBBLE,
    val dontShowFreeformDialog: Boolean = false,
)

@Immutable
data class IntruderLogEntry(
    val id: String,
    val timestampMillis: Long,
    val targetAppName: String,
    val targetPackage: String,
    val photoPath: String,
)

@Immutable
data class PermissionStatus(
    val isDefaultLauncher: Boolean = false,
    val isAccessibilityEnabled: Boolean = false,
    val isOverlayGranted: Boolean = false,
    val isCameraGranted: Boolean = false,
    val isBatteryUnrestricted: Boolean = false,
    val isNotificationAccessGranted: Boolean = false,
    val isBiometricAvailable: Boolean = false,
) {
    val coreGrantedCount: Int
        get() = listOf(
            isDefaultLauncher,
            isAccessibilityEnabled,
            isOverlayGranted,
            isBatteryUnrestricted,
        ).count { it }
}

@Immutable
data class LauncherUiState(
    val isLoading: Boolean = true,
    val visibleApps: List<AppEntry> = emptyList(),
    val frequentApps: List<AppEntry> = emptyList(),
    val homeFavorites: List<AppEntry> = emptyList(),
    val homePages: List<List<AppEntry>> = listOf(emptyList(), emptyList()),
    val activeHomePage: Int = 0,
    val dockApps: List<AppEntry> = emptyList(),
    val hiddenApps: List<AppEntry> = emptyList(),
    val allInstalledApps: List<AppEntry> = emptyList(),
    val realNotes: List<VaultNote> = emptyList(),
    val decoyNotes: List<VaultNote> = emptyList(),
    val vaultAlerts: List<VaultAlertEntry> = emptyList(),
    val settings: SecuritySettings = SecuritySettings(),
    val permissions: PermissionStatus = PermissionStatus(),
    val intruderLogs: List<IntruderLogEntry> = emptyList(),
    val updateState: UpdateUiState = UpdateUiState(),
    val hardwareProfile: HardwareProfile = HardwareProfile(),
    val focusUsageTodayMin: Map<String, Int> = emptyMap(),
    val wallpaperAccentArgb: Int? = null,
    val iconCacheSizeKb: Long = 0L,
    val currentScreen: OverlayScreen = OverlayScreen.HOME,
    val selectedApp: AppEntry? = null,
    val isBlackoutActive: Boolean = false,
    val isFlashlightOn: Boolean = false,
    val statusMessage: String? = null,
    val pinErrorMessage: String? = null,
    val wrongPinCount: Int = 0,
    val iconCacheEpoch: Int = 0,
    val clipboardCountdownSec: Int = 0,
    val isPrivacyBlindActive: Boolean = false,
    val freeformSetupApp: AppEntry? = null,
    val freeformFailureReason: String? = null,
)
