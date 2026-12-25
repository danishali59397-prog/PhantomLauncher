package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhotoCameraFront
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.AppEntry
import com.example.data.AppUpdater
import com.example.data.ClipboardClearTimer
import com.example.data.ClockStyleOption
import com.example.data.DisguiseIcon
import com.example.data.EdgePanelSide
import com.example.data.FeatureGuide
import com.example.data.GestureAction
import com.example.data.HardwareProfile
import com.example.data.IconBubbleStyle
import com.example.data.IconCacheManager
import com.example.data.IconShapeOption
import com.example.data.IconSizeOption
import com.example.data.IconStyleOption
import com.example.data.LuxuryThemeOption
import com.example.data.NotificationCloakMode
import com.example.data.PanicSensitivity
import com.example.data.PerformanceMode
import com.example.data.PermissionStatus
import com.example.data.RelockTimer
import com.example.data.SecuritySettings
import com.example.data.SimpleGuides
import com.example.data.UpdateUiState
import com.example.service.FreeformLauncher
import com.example.ui.components.FeatureGuideDialog
import com.example.ui.components.FeatureInfoButton
import com.example.ui.components.PhantomProgressPulse
import com.example.ui.theme.LocalIsUltraMode
import com.example.ui.theme.LocalPhantomPalette
import com.example.ui.theme.PhantomAmber
import com.example.ui.theme.PhantomAmberDim
import com.example.ui.theme.PhantomEmerald
import com.example.ui.theme.PhantomEmeraldDim
import com.example.ui.theme.PhantomIndigo
import com.example.ui.theme.phantomMinimalCard
import kotlin.math.roundToInt

@Composable
fun ControlCenterScreen(
    settings: SecuritySettings,
    permissions: PermissionStatus,
    intruderLogCount: Int,
    vaultAlertCount: Int,
    iconCacheSizeKb: Long,
    updateState: UpdateUiState,
    allApps: List<AppEntry>,
    iconCache: IconCacheManager,
    onClose: () -> Unit,
    onToggleGuestShield: () -> Unit,
    onActivateBlackoutCurtain: () -> Unit,
    onRequestDefaultLauncher: () -> Unit,
    onRequestAccessibility: () -> Unit,
    onRequestOverlay: () -> Unit,
    onRequestCamera: () -> Unit,
    onRequestBattery: () -> Unit,
    onRequestNotificationAccess: () -> Unit,
    onOpenSelfAppInfo: () -> Unit,
    onSetFakeCrashMode: (Boolean) -> Unit,
    onSetRelockTimer: (RelockTimer) -> Unit,
    onToggleLockedApp: (String) -> Unit,
    onSetPanicShakeEnabled: (Boolean) -> Unit,
    onSetFlipToLockEnabled: (Boolean) -> Unit,
    onSetPanicExitFirst: (Boolean) -> Unit,
    onSetPanicSensitivity: (PanicSensitivity) -> Unit,
    onTestPanicAction: () -> Unit,
    onSetDoubleTapToLock: (Boolean) -> Unit,
    onSetSwipeLeftAction: (GestureAction, String?) -> Unit,
    onSetSwipeRightAction: (GestureAction, String?) -> Unit,
    onSetNotificationCloakEnabled: (Boolean) -> Unit,
    onSetNotificationCloakMode: (NotificationCloakMode) -> Unit,
    onSetAntiTamperEnabled: (Boolean) -> Unit,
    onSetShowFrequentRow: (Boolean) -> Unit,
    onSetGridColumns: (Int) -> Unit,
    onSetIconShape: (IconShapeOption) -> Unit,
    onSetIconSize: (IconSizeOption) -> Unit,
    onSetHideHomeLabels: (Boolean) -> Unit,
    onClearIconCache: () -> Unit,
    onSetRealPin: (String) -> Unit,
    onSetDecoyPin: (String) -> Unit,
    onSetSecretCode: (String) -> Unit,
    onSetBiometricEnabled: (Boolean) -> Unit,
    onSetIntruderTrapEnabled: (Boolean) -> Unit,
    onRequestExportBackup: (passphrase: String) -> Unit,
    onRequestImportBackup: (passphrase: String) -> Unit,
    onOpenSecurityLog: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onDownloadAndInstallUpdate: () -> Unit,
    onSetUpdateRepoSlug: (String) -> Unit,
    hardwareProfile: HardwareProfile,
    wallpaperAccentArgb: Int?,
    focusUsageTodayMin: Map<String, Int>,
    onSetPerformanceMode: (PerformanceMode) -> Unit,
    onSetLuxuryTheme: (LuxuryThemeOption) -> Unit,
    onSetIconStyle: (IconStyleOption) -> Unit,
    onSetClockStyle: (ClockStyleOption) -> Unit,
    onSetShowClockMeta: (Boolean) -> Unit,
    onSetPureStealthTextMode: (Boolean) -> Unit,
    onSetWallpaperDimPercent: (Int) -> Unit,
    onSetEdgePanelEnabled: (Boolean) -> Unit,
    onSetEdgePanelSide: (EdgePanelSide) -> Unit,
    onSetEdgePanelHeightPercent: (Int) -> Unit,
    onSetAutoStealthEnabled: (Boolean) -> Unit,
    onSetAutoStealthWindow: (Int, Int) -> Unit,
    onSetAutoStealthGuestShield: (Boolean) -> Unit,
    onSetAutoStealthCalmNight: (Boolean) -> Unit,
    onSetFocusLimit: (String, Int) -> Unit,
    onResetFocusUsageToday: () -> Unit,
    clipboardCountdownSec: Int,
    isPrivacyBlindActive: Boolean,
    onTogglePrivacyBlind: () -> Unit,
    onSetClipboardClearTimer: (ClipboardClearTimer) -> Unit,
    onWipeClipboardNow: () -> Unit,
    onSetSmartCommandBarEnabled: (Boolean) -> Unit,
    onToggleHiddenApp: (String) -> Unit,
    onToggleGuestShieldApp: (String) -> Unit,
    onSaveDisguise: (AppEntry, String, DisguiseIcon?, Boolean) -> Unit,
    onPickGalleryIcon: (AppEntry, String) -> Unit,
    onResetDisguise: (String) -> Unit,
    onOpenDeveloperOptions: () -> Unit = {},
    onSetIconBubbleStyle: (IconBubbleStyle) -> Unit = {},
    onResetFreeformDialogPrompt: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    BackHandler { onClose() }

    val context = LocalContext.current
    val palette = LocalPhantomPalette.current
    val isUltra = LocalIsUltraMode.current
    var activeGuide by remember { mutableStateOf<FeatureGuide?>(null) }
    var showRealPinDialog by remember { mutableStateOf(false) }
    var showDecoyPinDialog by remember { mutableStateOf(false) }
    var showSecretCodeDialog by remember { mutableStateOf(false) }
    var showLockedAppsPicker by remember { mutableStateOf(false) }
    var showStealthAppsManager by remember { mutableStateOf(false) }
    var showRelockTimerDialog by remember { mutableStateOf(false) }
    var showNotifModeDialog by remember { mutableStateOf(false) }
    var showRepoSlugDialog by remember { mutableStateOf(false) }
    var gestureDialogSide by remember { mutableStateOf<String?>(null) }
    var backupDialogMode by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.accentDim.copy(alpha = 0.8f))
                        .border(0.6.dp, palette.accent.copy(alpha = 0.25f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Phantom Control",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}  ·  ${permissions.coreGrantedCount}/4 main steps ready",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (permissions.coreGrantedCount == 4) PhantomEmerald else PhantomAmber,
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_control_center_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close settings",
                        tint = palette.textSecondary,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Subtle Update Available Banner at top when a new release exists
                if (updateState.isUpdateAvailable && updateState.latestVersion != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(palette.accentDim.copy(alpha = 0.8f))
                            .border(0.6.dp, palette.accent.copy(alpha = 0.38f), RoundedCornerShape(22.dp))
                            .clickable { onDownloadAndInstallUpdate() }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("update_available_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Update Available (v${updateState.latestVersion})",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.accent,
                            )
                            Text(
                                text = if (updateState.isDownloading) {
                                    "Downloading ${updateState.downloadProgress}%…"
                                } else {
                                    "Tap to download and update safely"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textPrimary,
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = "Download update",
                            tint = palette.accent,
                        )
                    }
                }

                // 1. Quick Tiles Row: Guest Shield + Blackout Screen
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val guestActive = settings.guestShieldActive
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (guestActive) {
                                    Modifier
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(PhantomAmberDim.copy(alpha = 0.9f))
                                        .border(0.65.dp, PhantomAmber.copy(alpha = 0.40f), RoundedCornerShape(22.dp))
                                } else {
                                    Modifier.phantomMinimalCard(RoundedCornerShape(22.dp), palette, isUltra)
                                },
                            )
                            .clickable { onToggleGuestShield() }
                            .padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 16.dp)
                            .testTag("guest_shield_card"),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = if (guestActive) PhantomAmber else palette.accent,
                                modifier = Modifier.size(22.dp),
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(if (guestActive) PhantomAmber else palette.accentDim)
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                ) {
                                    Text(
                                        text = if (guestActive) "ON" else "OFF",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (guestActive) palette.bg else palette.accent,
                                    )
                                }
                                FeatureInfoButton(
                                    guide = SimpleGuides.GUEST_SHIELD,
                                    onShowGuide = { activeGuide = it },
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Guest Shield",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (guestActive) PhantomAmber else palette.textPrimary,
                        )
                        Text(
                            text = if (guestActive) "PIN to bring back" else "${settings.guestShieldCount} apps picked",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .phantomMinimalCard(RoundedCornerShape(22.dp), palette, isUltra)
                            .clickable { onActivateBlackoutCurtain() }
                            .padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 16.dp)
                            .testTag("blackout_curtain_tile"),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DarkMode,
                                contentDescription = null,
                                tint = PhantomIndigo,
                                modifier = Modifier.size(22.dp),
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(palette.surfaceElevated)
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                ) {
                                    Text(
                                        text = "TAP",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                    )
                                }
                                FeatureInfoButton(
                                    guide = SimpleGuides.BLACKOUT_SCREEN,
                                    onShowGuide = { activeGuide = it },
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Blackout",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                        )
                        Text(
                            text = "3-tap to wake",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                        )
                    }
                }

                // 2. Easy Setup Checklist
                SectionCard(title = "SETUP CHECKLIST") {
                    PermissionWizardRow(
                        icon = Icons.Rounded.Home,
                        title = "Use as Home Screen",
                        granted = permissions.isDefaultLauncher,
                        required = true,
                        testTag = "perm_default_launcher",
                        onClick = onRequestDefaultLauncher,
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.06f))
                    PermissionWizardRow(
                        icon = Icons.Rounded.Security,
                        title = "Turn On Lock Protection",
                        granted = permissions.isAccessibilityEnabled,
                        required = true,
                        testTag = "perm_accessibility",
                        onClick = onRequestAccessibility,
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.06f))
                    PermissionWizardRow(
                        icon = Icons.Rounded.Layers,
                        title = "Show Lock Screen on Apps",
                        granted = permissions.isOverlayGranted,
                        required = true,
                        testTag = "perm_overlay",
                        onClick = onRequestOverlay,
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.06f))
                    PermissionWizardRow(
                        icon = Icons.Rounded.BatteryChargingFull,
                        title = "Keep Running in Background",
                        granted = permissions.isBatteryUnrestricted,
                        required = true,
                        testTag = "perm_battery",
                        onClick = onRequestBattery,
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.06f))
                    PermissionWizardRow(
                        icon = Icons.Rounded.NotificationsActive,
                        title = "Hide App Notifications",
                        granted = permissions.isNotificationAccessGranted,
                        required = false,
                        testTag = "perm_notification_access",
                        onClick = onRequestNotificationAccess,
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.06f))
                    PermissionWizardRow(
                        icon = Icons.Rounded.CameraAlt,
                        title = "Camera (Intruder Selfie)",
                        granted = permissions.isCameraGranted,
                        required = false,
                        testTag = "perm_camera",
                        onClick = onRequestCamera,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onOpenSelfAppInfo,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("restricted_settings_helper_btn"),
                    ) {
                        Text(
                            text = "Fix Android 13–16 Locked Switch",
                            color = PhantomAmber,
                            maxLines = 1,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tip: If Android blocks a switch, tap 3 dots (⋮) in App Info → Allow restricted settings.",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted,
                    )
                }

                // 3. Memory & Speed Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .phantomMinimalCard(RoundedCornerShape(22.dp), palette, isUltra)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(PhantomEmeraldDim),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Cached,
                            contentDescription = null,
                            tint = PhantomEmerald,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Icon Cache: ${iconCacheSizeKb} KB",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                        )
                        Text(
                            text = "Fast storage mode for 4GB RAM phones",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                    TextButton(
                        onClick = onClearIconCache,
                        modifier = Modifier.testTag("clear_icon_cache_btn"),
                    ) {
                        Text("Refresh", color = palette.accent)
                    }
                }

                // 3b. v4.0 Smart Speed, Luxury Themes, Clocks, Icon Styles & Wallpaper Dimmer
                PerformanceModeCard(
                    hardwareProfile = hardwareProfile,
                    selectedMode = settings.performanceMode,
                    onSelectMode = onSetPerformanceMode,
                    onShowGuide = { activeGuide = it },
                )

                ThemesAndClocksCard(
                    selectedTheme = settings.luxuryTheme,
                    selectedClock = settings.clockStyle,
                    showClockMeta = settings.showClockMeta,
                    wallpaperAccentArgb = wallpaperAccentArgb,
                    onSelectTheme = onSetLuxuryTheme,
                    onSelectClock = onSetClockStyle,
                    onToggleClockMeta = onSetShowClockMeta,
                    onShowGuide = { activeGuide = it },
                )

                IconStylesCard(
                    selectedStyle = settings.iconStyle,
                    pureStealthTextMode = settings.pureStealthTextMode,
                    onSelectStyle = onSetIconStyle,
                    onTogglePureStealthText = onSetPureStealthTextMode,
                    onShowGuide = { activeGuide = it },
                )

                WallpaperDimmerCard(
                    dimPercent = settings.wallpaperDimPercent,
                    onChangeDimPercent = onSetWallpaperDimPercent,
                    onShowGuide = { activeGuide = it },
                )

                EdgePanelCard(
                    settings = settings,
                    isOverlayGranted = permissions.isOverlayGranted,
                    onToggleEnabled = onSetEdgePanelEnabled,
                    onSelectSide = onSetEdgePanelSide,
                    onChangeHeightPercent = onSetEdgePanelHeightPercent,
                    onShowGuide = { activeGuide = it },
                )

                AutoStealthScheduleCard(
                    settings = settings,
                    onToggleEnabled = onSetAutoStealthEnabled,
                    onUpdateWindow = onSetAutoStealthWindow,
                    onToggleGuestShield = onSetAutoStealthGuestShield,
                    onToggleCalmNight = onSetAutoStealthCalmNight,
                    onShowGuide = { activeGuide = it },
                )

                FocusShieldCard(
                    settings = settings,
                    allApps = allApps,
                    iconCache = iconCache,
                    focusUsageTodayMin = focusUsageTodayMin,
                    onSetFocusLimit = onSetFocusLimit,
                    onResetToday = onResetFocusUsageToday,
                    onShowGuide = { activeGuide = it },
                )

                // 3c. v5.0 Smart Tools & Public Privacy
                PrivacyBlindCard(
                    isActive = isPrivacyBlindActive,
                    isOverlayGranted = permissions.isOverlayGranted,
                    onToggleBlind = onTogglePrivacyBlind,
                    onShowGuide = { activeGuide = it },
                )

                ClipboardGuardCard(
                    selectedTimer = settings.clipboardClearTimer,
                    countdownSec = clipboardCountdownSec,
                    onSelectTimer = onSetClipboardClearTimer,
                    onWipeNow = onWipeClipboardNow,
                    onShowGuide = { activeGuide = it },
                )

                SmartCommandBarCard(
                    enabled = settings.smartCommandBarEnabled,
                    onToggleEnabled = onSetSmartCommandBarEnabled,
                    onShowGuide = { activeGuide = it },
                )

                // 4. App Locker & Fake Crash
                SectionCard(
                    title = "LOCK APPS & DISGUISE",
                    headerGuide = SimpleGuides.APP_LOCKER,
                    onShowGuide = { activeGuide = it },
                ) {
                    ActionSettingRow(
                        icon = Icons.Rounded.Lock,
                        title = "Pick Locked Apps",
                        subtitle = "${settings.lockedCount} apps ask for your PIN",
                        guide = SimpleGuides.APP_LOCKER,
                        onShowGuide = { activeGuide = it },
                        testTag = "manage_locked_apps_btn",
                        onClick = { showLockedAppsPicker = true },
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.06f))
                    ActionSettingRow(
                        icon = Icons.Rounded.VisibilityOff,
                        title = "Hidden, Guest & Disguised Apps",
                        subtitle = "${settings.hiddenCount} hidden • ${settings.guestShieldCount} guest • rename/fake icons",
                        guide = SimpleGuides.HIDDEN_VAULT,
                        onShowGuide = { activeGuide = it },
                        testTag = "manage_stealth_apps_btn",
                        onClick = { showStealthAppsManager = true },
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.06f))
                    ToggleSettingRow(
                        icon = Icons.Rounded.WarningAmber,
                        title = "Fake Crash Lock",
                        subtitle = "Shows a fake 'App keeps stopping' popup",
                        checked = settings.fakeCrashMode,
                        accent = PhantomIndigo,
                        guide = SimpleGuides.FAKE_CRASH,
                        onShowGuide = { activeGuide = it },
                        testTag = "toggle_fake_crash",
                        onCheckedChange = onSetFakeCrashMode,
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.06f))
                    ActionSettingRow(
                        icon = Icons.Rounded.LockClock,
                        title = "Re-Lock Timer",
                        subtitle = settings.relockTimer.label,
                        guide = SimpleGuides.RELOCK_TIMER,
                        onShowGuide = { activeGuide = it },
                        testTag = "config_relock_timer",
                        onClick = { showRelockTimerDialog = true },
                    )
                }

                // 5. Hide Notifications (Notification Cloaker)
                SectionCard(
                    title = "HIDE NOTIFICATIONS",
                    headerGuide = SimpleGuides.HIDE_NOTIFICATIONS,
                    onShowGuide = { activeGuide = it },
                ) {
                    ToggleSettingRow(
                        icon = Icons.Rounded.NotificationsOff,
                        title = "Hide Private Alerts",
                        subtitle = if (permissions.isNotificationAccessGranted) {
                            "Saves hidden alerts inside Vault ($vaultAlertCount saved)"
                        } else {
                            "Turn on Notification Access in Setup first"
                        },
                        checked = settings.notificationCloakEnabled,
                        accent = palette.accent,
                        guide = SimpleGuides.HIDE_NOTIFICATIONS,
                        onShowGuide = { activeGuide = it },
                        testTag = "toggle_notif_cloak",
                        onCheckedChange = onSetNotificationCloakEnabled,
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.06f))
                    ActionSettingRow(
                        icon = Icons.Rounded.NotificationsActive,
                        title = "What Should People See?",
                        subtitle = settings.notificationCloakMode.label,
                        guide = SimpleGuides.HIDE_NOTIFICATIONS,
                        onShowGuide = { activeGuide = it },
                        testTag = "config_notif_mode",
                        onClick = { showNotifModeDialog = true },
                    )
                }

                // 6. Quick Lock (Shake & Flip Face-Down)
                SectionCard(title = "QUICK LOCK TRICKS") {
                    ToggleSettingRow(
                        icon = Icons.Rounded.Vibration,
                        title = "Shake to Lock",
                        subtitle = "Shake twice to lock fast (safe in your pocket)",
                        checked = settings.panicShakeEnabled,
                        accent = palette.accent,
                        guide = SimpleGuides.SHAKE_TO_LOCK,
                        onShowGuide = { activeGuide = it },
                        testTag = "toggle_panic_shake",
                        onCheckedChange = onSetPanicShakeEnabled,
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.06f))
                    ToggleSettingRow(
                        icon = Icons.Rounded.ScreenRotation,
                        title = "Flip Face-Down to Lock",
                        subtitle = "Place phone face-down to lock quietly",
                        checked = settings.flipToLockEnabled,
                        accent = PhantomIndigo,
                        guide = SimpleGuides.FLIP_TO_LOCK,
                        onShowGuide = { activeGuide = it },
                        testTag = "toggle_flip_to_lock",
                        onCheckedChange = onSetFlipToLockEnabled,
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.06f))
                    ToggleSettingRow(
                        icon = Icons.Rounded.PhoneAndroid,
                        title = "Close App Before Locking",
                        subtitle = "Jumps to Home screen first, then locks",
                        checked = settings.panicExitAppFirst,
                        accent = palette.accent,
                        testTag = "toggle_panic_exit_first",
                        onCheckedChange = onSetPanicExitFirst,
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.06f))
                    Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp)) {
                        val currentStep = when (settings.panicSensitivity) {
                            PanicSensitivity.LOW -> 0f
                            PanicSensitivity.MEDIUM -> 1f
                            PanicSensitivity.HIGH -> 2f
                        }
                        var sliderValue by remember(currentStep) { mutableFloatStateOf(currentStep) }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Shake Strength",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                            )
                            Text(
                                text = settings.panicSensitivity.label.uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.accent,
                            )
                        }
                        Slider(
                            value = sliderValue,
                            onValueChange = { sliderValue = it },
                            onValueChangeFinished = {
                                val next = when (sliderValue.roundToInt()) {
                                    0 -> PanicSensitivity.LOW
                                    2 -> PanicSensitivity.HIGH
                                    else -> PanicSensitivity.MEDIUM
                                }
                                onSetPanicSensitivity(next)
                            },
                            valueRange = 0f..2f,
                            steps = 1,
                            colors = SliderDefaults.colors(
                                thumbColor = palette.accent,
                                activeTrackColor = palette.accent,
                                inactiveTrackColor = palette.surfaceElevated,
                            ),
                            modifier = Modifier.testTag("panic_sensitivity_slider"),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Hard", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                            Text("Normal", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                            Text("Light", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.06f))
                    Box(modifier = Modifier.padding(top = 10.dp)) {
                        OutlinedButton(
                            onClick = onTestPanicAction,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("test_panic_btn"),
                        ) {
                            Text("Try Lock Now", color = palette.accent)
                        }
                    }
                }

                // 7. Home Gestures
                SectionCard(
                    title = "HOME GESTURES",
                    headerGuide = SimpleGuides.HOME_GESTURES,
                    onShowGuide = { activeGuide = it },
                ) {
                    ToggleSettingRow(
                        icon = Icons.Rounded.TouchApp,
                        title = "Double-Tap to Lock",
                        subtitle = "Double-tap empty Home space to sleep screen",
                        checked = settings.doubleTapToLockEnabled,
                        accent = palette.accent,
                        guide = SimpleGuides.HOME_GESTURES,
                        onShowGuide = { activeGuide = it },
                        testTag = "toggle_double_tap_lock",
                        onCheckedChange = onSetDoubleTapToLock,
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.06f))
                    ActionSettingRow(
                        icon = Icons.Rounded.Swipe,
                        title = "Swipe Left Shortcut",
                        subtitle = gestureSubtitle(settings.swipeLeftAction, settings.swipeLeftAppPackage, allApps),
                        testTag = "config_swipe_left",
                        onClick = { gestureDialogSide = "left" },
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.06f))
                    ActionSettingRow(
                        icon = Icons.Rounded.Swipe,
                        title = "Swipe Right Shortcut",
                        subtitle = gestureSubtitle(settings.swipeRightAction, settings.swipeRightAppPackage, allApps),
                        testTag = "config_swipe_right",
                        onClick = { gestureDialogSide = "right" },
                    )
                }

                // 8. Visual Look & Icons
                SectionCard(
                    title = "LOOK & ICONS",
                    headerGuide = SimpleGuides.VISUAL_CUSTOMIZATION,
                    onShowGuide = { activeGuide = it },
                ) {
                    ToggleSettingRow(
                        icon = Icons.Rounded.GridView,
                        title = "Top 5 Most-Used Apps",
                        subtitle = "Shows your favorite apps at top of App Drawer",
                        checked = settings.showFrequentRow,
                        accent = palette.accent,
                        testTag = "toggle_frequent_row",
                        onCheckedChange = onSetShowFrequentRow,
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.06f))
                    ToggleSettingRow(
                        icon = Icons.Rounded.VisibilityOff,
                        title = "Hide Home Labels",
                        subtitle = "Shows clean icons with no text on Home",
                        checked = settings.hideHomeLabels,
                        accent = PhantomIndigo,
                        testTag = "toggle_hide_home_labels",
                        onCheckedChange = onSetHideHomeLabels,
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.06f))
                    ChipOptionRow(
                        title = "Apps Per Row",
                        options = listOf("4 Apps" to 4, "5 Apps" to 5),
                        selectedValue = settings.gridColumns,
                        onSelect = onSetGridColumns,
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.06f))
                    ChipOptionRow(
                        title = "Icon Shape",
                        options = IconShapeOption.entries.map { it.label to it },
                        selectedValue = settings.iconShape,
                        onSelect = onSetIconShape,
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.06f))
                    ChipOptionRow(
                        title = "Icon Size",
                        options = IconSizeOption.entries.map { it.label to it },
                        selectedValue = settings.iconSize,
                        onSelect = onSetIconSize,
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.06f))
                    ChipOptionRow(
                        title = "Bubble Style",
                        options = IconBubbleStyle.entries.map { it.label to it },
                        selectedValue = settings.iconBubbleStyle,
                        onSelect = onSetIconBubbleStyle,
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.06f))
                    val freeformFlagSeen = remember(context) { FreeformLauncher.isFreeformFlagDetected(context) }
                    ActionSettingRow(
                        icon = Icons.Rounded.PictureInPictureAlt,
                        title = "Floating Window Setup (System)",
                        subtitle = if (freeformFlagSeen) {
                            "Always tries native freeform • Long-press any app → Open in Window"
                        } else {
                            "Always tries native freeform (even if OS hides flag) • Tap for Developer Options"
                        },
                        guide = SimpleGuides.FREEFORM_WINDOW,
                        onShowGuide = { activeGuide = it },
                        testTag = "open_freeform_setup_btn",
                        onClick = onOpenDeveloperOptions,
                    )
                    if (settings.dontShowFreeformDialog) {
                        HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.06f))
                        ActionSettingRow(
                            icon = Icons.Rounded.Cached,
                            title = "Reset Floating Window Tip",
                            subtitle = "Show the setup dialog again if an app fails to open in a window",
                            testTag = "reset_freeform_tip_btn",
                            onClick = onResetFreeformDialogPrompt,
                        )
                    }
                }

                // 9. PINs, Anti-Tamper, Intruder Selfie, Secret Guides & Backup
                SectionCard(title = "PRIVACY & SECURITY") {
                    ActionSettingRow(
                        icon = Icons.Rounded.Key,
                        title = if (settings.isPinConfigured) "Change Real PIN" else "Set Real PIN (Needed First)",
                        subtitle = if (settings.isPinConfigured) "Real PIN is saved safely" else "Protects your vault and locked apps",
                        guide = SimpleGuides.HIDDEN_VAULT,
                        onShowGuide = { activeGuide = it },
                        testTag = "set_real_pin_btn",
                        onClick = { showRealPinDialog = true },
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.06f))
                    ActionSettingRow(
                        icon = Icons.Rounded.Lock,
                        title = if (settings.hasDecoyPin) "Change Decoy PIN" else "Set Decoy PIN (Fake Vault)",
                        subtitle = "Opens safe fake apps and notes instead",
                        guide = SimpleGuides.DECOY_PIN,
                        onShowGuide = { activeGuide = it },
                        testTag = "set_decoy_pin_btn",
                        onClick = { showDecoyPinDialog = true },
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.06f))
                    ActionSettingRow(
                        icon = Icons.Rounded.Description,
                        title = "Secret Vault & Notes Guide",
                        subtitle = "How to hide apps and write locked notes",
                        guide = SimpleGuides.SECRET_NOTES,
                        onShowGuide = { activeGuide = it },
                        testTag = "secret_notes_guide_row",
                        onClick = { activeGuide = SimpleGuides.SECRET_NOTES },
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.06f))
                    ActionSettingRow(
                        icon = Icons.Rounded.Security,
                        title = "Secret Search Code",
                        subtitle = "Type ${settings.secretCode} in the Search Bar to open Hidden Vault",
                        guide = SimpleGuides.HIDDEN_VAULT,
                        onShowGuide = { activeGuide = it },
                        testTag = "edit_secret_code_btn",
                        onClick = { showSecretCodeDialog = true },
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.06f))
                    ToggleSettingRow(
                        icon = Icons.Rounded.AdminPanelSettings,
                        title = "Anti-Tamper Protection",
                        subtitle = "Blocks uninstall or disabling locks without PIN",
                        checked = settings.antiTamperEnabled,
                        accent = PhantomAmber,
                        guide = SimpleGuides.ANTI_TAMPER,
                        onShowGuide = { activeGuide = it },
                        testTag = "toggle_anti_tamper",
                        onCheckedChange = onSetAntiTamperEnabled,
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.06f))
                    ToggleSettingRow(
                        icon = Icons.Rounded.Fingerprint,
                        title = "Use Fingerprint",
                        subtitle = if (permissions.isBiometricAvailable) "Ready to unlock quickly" else "No fingerprint added on phone",
                        checked = settings.biometricEnabled,
                        accent = PhantomEmerald,
                        testTag = "toggle_biometric",
                        onCheckedChange = onSetBiometricEnabled,
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.06f))
                    ToggleSettingRow(
                        icon = Icons.Rounded.PhotoCameraFront,
                        title = "Intruder Selfie",
                        subtitle = "Takes 1 photo after 2 wrong PIN tries",
                        checked = settings.intruderTrapEnabled,
                        accent = PhantomAmber,
                        guide = SimpleGuides.INTRUDER_SELFIE,
                        onShowGuide = { activeGuide = it },
                        testTag = "toggle_intruder_trap",
                        onCheckedChange = onSetIntruderTrapEnabled,
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.06f))
                    ActionSettingRow(
                        icon = Icons.Rounded.PhotoCameraFront,
                        title = "View Intruder Photos",
                        subtitle = "$intruderLogCount saved • Needs Real PIN",
                        testTag = "open_security_log_btn",
                        onClick = onOpenSecurityLog,
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.06f))
                    ActionSettingRow(
                        icon = Icons.Rounded.Save,
                        title = "Save Backup File",
                        subtitle = "Locks your setup into one .phantom file",
                        guide = SimpleGuides.BACKUP_RESTORE,
                        onShowGuide = { activeGuide = it },
                        testTag = "export_backup_btn",
                        onClick = { backupDialogMode = "export" },
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.06f))
                    ActionSettingRow(
                        icon = Icons.Rounded.UploadFile,
                        title = "Restore Backup File",
                        subtitle = "Brings back hidden lists, names, notes & layout",
                        guide = SimpleGuides.BACKUP_RESTORE,
                        onShowGuide = { activeGuide = it },
                        testTag = "import_backup_btn",
                        onClick = { backupDialogMode = "import" },
                    )
                }

                // 10. In-App GitHub Auto-Updater
                SectionCard(
                    title = "APP UPDATES",
                    headerGuide = SimpleGuides.APP_UPDATES,
                    onShowGuide = { activeGuide = it },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "This Version: v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                            )
                            Text(
                                text = updateState.statusText
                                    ?: updateState.latestVersion?.let { "Latest found: v$it" }
                                    ?: "Checks quietly every 12 hours when online",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (updateState.isUpdateAvailable) palette.accent else palette.textSecondary,
                            )
                        }
                        TextButton(
                            onClick = { showRepoSlugDialog = true },
                            modifier = Modifier.testTag("edit_update_repo_btn"),
                        ) {
                            Text("Source", color = palette.textMuted)
                        }
                    }

                    if (!updateState.releaseNotes.isNullOrBlank() && updateState.isUpdateAvailable) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.surfaceElevated)
                                .padding(12.dp),
                        ) {
                            Text(
                                text = "WHAT'S NEW IN v${updateState.latestVersion}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accent,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = updateState.releaseNotes,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                maxLines = 6,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (updateState.isDownloading) {
                        Spacer(modifier = Modifier.height(10.dp))
                        PhantomProgressPulse(
                            progress = (updateState.downloadProgress / 100f).coerceIn(0f, 1f),
                            height = 5.dp,
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onCheckForUpdates,
                            enabled = !updateState.isChecking && !updateState.isDownloading,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("check_updates_btn"),
                        ) {
                            Text(
                                text = if (updateState.isChecking) "Checking…" else "Check Now",
                                color = palette.accent,
                                maxLines = 1,
                            )
                        }
                        if (updateState.isUpdateAvailable && !updateState.apkDownloadUrl.isNullOrBlank()) {
                            Button(
                                onClick = onDownloadAndInstallUpdate,
                                enabled = !updateState.isDownloading,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accent,
                                    contentColor = palette.bg,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("download_update_btn"),
                            ) {
                                Text(
                                    text = if (updateState.isDownloading) "${updateState.downloadProgress}%" else "Install",
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    if (!AppUpdater.canInstallPackages(context)) {
                        Spacer(modifier = Modifier.height(6.dp))
                        TextButton(
                            onClick = { AppUpdater.openInstallPermissionSettings(context) },
                            modifier = Modifier.testTag("allow_install_apps_btn"),
                        ) {
                            Text(
                                text = "Allow updates from this source →",
                                style = MaterialTheme.typography.labelMedium,
                                color = PhantomAmber,
                            )
                        }
                    }
                }
            }
        }
    }

    activeGuide?.let { guide ->
        FeatureGuideDialog(
            guide = guide,
            onDismiss = { activeGuide = null },
        )
    }

    if (showRealPinDialog) {
        PinInputDialog(
            title = "Set Real PIN",
            description = "Pick 4–6 numbers. This opens your real vault and locked apps.",
            onDismiss = { showRealPinDialog = false },
            onConfirm = {
                onSetRealPin(it)
                showRealPinDialog = false
            },
        )
    }

    if (showDecoyPinDialog) {
        PinInputDialog(
            title = "Set Decoy PIN",
            description = "Pick a different 4–6 digit PIN that opens fake safe apps and notes.",
            onDismiss = { showDecoyPinDialog = false },
            onConfirm = {
                onSetDecoyPin(it)
                showDecoyPinDialog = false
            },
        )
    }

    if (showSecretCodeDialog) {
        SecretCodeDialog(
            currentCode = settings.secretCode,
            onDismiss = { showSecretCodeDialog = false },
            onConfirm = {
                onSetSecretCode(it)
                showSecretCodeDialog = false
            },
        )
    }

    if (showRepoSlugDialog) {
        RepoSlugDialog(
            currentSlug = settings.updateRepoSlug,
            onDismiss = { showRepoSlugDialog = false },
            onConfirm = {
                onSetUpdateRepoSlug(it)
                showRepoSlugDialog = false
            },
        )
    }

    if (showLockedAppsPicker) {
        LockedAppsPickerDialog(
            apps = allApps,
            iconCache = iconCache,
            onToggleLock = onToggleLockedApp,
            onDismiss = { showLockedAppsPicker = false },
        )
    }

    if (showStealthAppsManager) {
        StealthAppsManagerDialog(
            apps = allApps,
            iconCache = iconCache,
            selfPackageName = context.packageName,
            onToggleHide = onToggleHiddenApp,
            onToggleLock = onToggleLockedApp,
            onToggleGuestShield = onToggleGuestShieldApp,
            onSaveDisguise = onSaveDisguise,
            onPickGalleryIcon = onPickGalleryIcon,
            onResetDisguise = onResetDisguise,
            onDismiss = { showStealthAppsManager = false },
        )
    }

    if (showRelockTimerDialog) {
        RelockTimerDialog(
            selected = settings.relockTimer,
            onSelect = {
                onSetRelockTimer(it)
                showRelockTimerDialog = false
            },
            onDismiss = { showRelockTimerDialog = false },
        )
    }

    if (showNotifModeDialog) {
        NotificationModeDialog(
            selected = settings.notificationCloakMode,
            onSelect = {
                onSetNotificationCloakMode(it)
                showNotifModeDialog = false
            },
            onDismiss = { showNotifModeDialog = false },
        )
    }

    gestureDialogSide?.let { side ->
        val isLeft = side == "left"
        GesturePickerDialog(
            title = if (isLeft) "Swipe Left Shortcut" else "Swipe Right Shortcut",
            currentAction = if (isLeft) settings.swipeLeftAction else settings.swipeRightAction,
            currentPackage = if (isLeft) settings.swipeLeftAppPackage else settings.swipeRightAppPackage,
            allApps = allApps,
            iconCache = iconCache,
            onDismiss = { gestureDialogSide = null },
            onConfirm = { action, pkg ->
                if (isLeft) onSetSwipeLeftAction(action, pkg) else onSetSwipeRightAction(action, pkg)
                gestureDialogSide = null
            },
        )
    }

    backupDialogMode?.let { mode ->
        val isExport = mode == "export"
        PassphraseDialog(
            title = if (isExport) "Save Backup" else "Restore Backup",
            description = if (isExport) {
                "Pick a password (4+ letters or numbers) to lock your backup file."
            } else {
                "Type the same password you used when saving your backup file."
            },
            confirmLabel = if (isExport) "Pick Folder" else "Pick File",
            onDismiss = { backupDialogMode = null },
            onConfirm = { passphrase ->
                backupDialogMode = null
                if (isExport) onRequestExportBackup(passphrase) else onRequestImportBackup(passphrase)
            },
        )
    }
}

private fun gestureSubtitle(
    action: GestureAction,
    pkg: String?,
    allApps: List<AppEntry>,
): String {
    if (action != GestureAction.LAUNCH_APP) return action.label
    val appName = allApps.firstOrNull { it.packageName == pkg }?.displayLabel ?: pkg ?: "Not chosen"
    return "Open: $appName"
}

@Composable
private fun SectionCard(
    title: String,
    headerGuide: FeatureGuide? = null,
    onShowGuide: ((FeatureGuide) -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val palette = LocalPhantomPalette.current
    val isUltra = LocalIsUltraMode.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .phantomMinimalCard(RoundedCornerShape(22.dp), palette, isUltra)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = palette.accent,
                letterSpacing = 1.1.sp,
            )
            if (headerGuide != null && onShowGuide != null) {
                FeatureInfoButton(
                    guide = headerGuide,
                    onShowGuide = onShowGuide,
                )
            }
        }
        content()
    }
}

@Composable
private fun <T> ChipOptionRow(
    title: String,
    options: List<Pair<String, T>>,
    selectedValue: T,
    onSelect: (T) -> Unit,
) {
    val palette = LocalPhantomPalette.current
    Column(modifier = Modifier.padding(vertical = 10.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = palette.textPrimary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEach { (label, value) ->
                val selected = value == selectedValue
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) palette.accentDim.copy(alpha = 0.85f) else palette.surfaceElevated.copy(alpha = 0.72f))
                        .border(
                            width = 0.65.dp,
                            color = if (selected) palette.accent.copy(alpha = 0.50f) else Color.White.copy(alpha = 0.06f),
                            shape = RoundedCornerShape(14.dp),
                        )
                        .clickable { onSelect(value) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) palette.accent else palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionWizardRow(
    icon: ImageVector,
    title: String,
    granted: Boolean,
    required: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val palette = LocalPhantomPalette.current
    val badgeBg = when {
        granted -> PhantomEmeraldDim
        required -> PhantomAmberDim
        else -> palette.surfaceElevated
    }
    val badgeColor = when {
        granted -> PhantomEmerald
        required -> PhantomAmber
        else -> palette.textSecondary
    }
    val badgeText = when {
        granted -> "DONE"
        required -> "NEEDED"
        else -> "OPTIONAL"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 2.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (granted) PhantomEmeraldDim.copy(alpha = 0.7f) else palette.surfaceElevated.copy(alpha = 0.8f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else icon,
                contentDescription = null,
                tint = if (granted) PhantomEmerald else palette.textSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = palette.textPrimary,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(99.dp))
                .background(badgeBg)
                .padding(horizontal = 9.dp, vertical = 4.dp),
        ) {
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall,
                color = badgeColor,
            )
        }
    }
}

@Composable
private fun ToggleSettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    guide: FeatureGuide? = null,
    onShowGuide: ((FeatureGuide) -> Unit)? = null,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    val palette = LocalPhantomPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = if (checked) 0.16f else 0.08f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
            )
        }
        if (guide != null && onShowGuide != null) {
            FeatureInfoButton(guide = guide, onShowGuide = onShowGuide)
        } else {
            Spacer(modifier = Modifier.width(8.dp))
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.bg,
                checkedTrackColor = accent,
                uncheckedThumbColor = palette.textSecondary,
                uncheckedTrackColor = palette.surfaceElevated,
                uncheckedBorderColor = Color.White.copy(alpha = 0.08f),
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun ActionSettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    guide: FeatureGuide? = null,
    onShowGuide: ((FeatureGuide) -> Unit)? = null,
    testTag: String,
    onClick: () -> Unit,
) {
    val palette = LocalPhantomPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 2.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.surfaceElevated.copy(alpha = 0.85f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.textSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
            )
        }
        if (guide != null && onShowGuide != null) {
            FeatureInfoButton(guide = guide, onShowGuide = onShowGuide)
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = palette.textMuted,
        )
    }
}
