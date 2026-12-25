package com.example.ui.screens

import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.ViewSidebar
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppEntry
import com.example.data.ClockStyleOption
import com.example.data.EdgePanelSide
import com.example.data.FeatureGuide
import com.example.data.HardwareProfile
import com.example.data.IconStyleOption
import com.example.data.LuxuryThemeOption
import com.example.data.PerformanceMode
import com.example.data.SecuritySettings
import com.example.data.SimpleGuides
import com.example.ui.components.FeatureInfoButton
import com.example.ui.theme.LocalIsUltraMode
import com.example.ui.theme.LocalPhantomPalette
import com.example.ui.theme.PhantomAmber
import com.example.ui.theme.PhantomAmberDim
import com.example.ui.theme.phantomGlassSurface
import kotlin.math.roundToInt

/**
 * Modular v4.0 Control Center sections in simple everyday English.
 * Every card adapts automatically to Lite faux-glass or Ultra mode and the active luxury palette.
 */

@Composable
fun PerformanceModeCard(
    hardwareProfile: HardwareProfile,
    selectedMode: PerformanceMode,
    onSelectMode: (PerformanceMode) -> Unit,
    onShowGuide: (FeatureGuide) -> Unit,
) {
    val palette = LocalPhantomPalette.current
    V4SectionCard(
        title = "SPEED & MEMORY MODE",
        guide = SimpleGuides.PERFORMANCE_MODE,
        onShowGuide = onShowGuide,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Speed,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = hardwareProfile.detectedSummary,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                )
                Text(
                    text = if (hardwareProfile.effectiveUltra) {
                        "Full glass effects • ${hardwareProfile.iconCacheCapMb}MB icon cache"
                    } else {
                        "Zero-lag faux glass • ${hardwareProfile.iconCacheCapMb}MB icon cache"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PerformanceMode.entries.forEach { mode ->
                val selected = mode == selectedMode
                val shortLabel = when (mode) {
                    PerformanceMode.AUTO -> "Auto (Best)"
                    PerformanceMode.LITE -> "Lite (Fast)"
                    PerformanceMode.ULTRA -> "Ultra"
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) palette.accentDim else palette.surfaceElevated)
                        .border(
                            width = 1.dp,
                            color = if (selected) palette.accent else palette.borderSubtle,
                            shape = RoundedCornerShape(12.dp),
                        )
                        .clickable { onSelectMode(mode) }
                        .testTag("perf_mode_${mode.key}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) palette.accent else palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (selectedMode == PerformanceMode.ULTRA && hardwareProfile.isLowRamDevice) {
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(PhantomAmberDim)
                    .border(1.dp, PhantomAmber.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                Text(
                    text = "Heads up: Ultra blur can feel heavier on ${hardwareProfile.totalRamGb}GB phones. Switch back to Auto or Lite anytime.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PhantomAmber,
                )
            }
        }
    }
}

@Composable
fun ThemesAndClocksCard(
    selectedTheme: LuxuryThemeOption,
    selectedClock: ClockStyleOption,
    showClockMeta: Boolean,
    wallpaperAccentArgb: Int?,
    onSelectTheme: (LuxuryThemeOption) -> Unit,
    onSelectClock: (ClockStyleOption) -> Unit,
    onToggleClockMeta: (Boolean) -> Unit,
    onShowGuide: (FeatureGuide) -> Unit,
) {
    val palette = LocalPhantomPalette.current
    V4SectionCard(
        title = "THEMES & CLOCKS",
        guide = SimpleGuides.THEMES_CLOCKS,
        onShowGuide = onShowGuide,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Palette,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Luxury Color Theme",
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LuxuryThemeOption.entries.forEach { option ->
                val selected = option == selectedTheme
                val swatchColor = if (option == LuxuryThemeOption.WALLPAPER_SYNC && wallpaperAccentArgb != null) {
                    Color(wallpaperAccentArgb)
                } else {
                    Color(option.previewHex)
                }
                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) palette.accentDim else palette.surfaceElevated)
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) swatchColor else palette.borderSubtle,
                            shape = RoundedCornerShape(14.dp),
                        )
                        .clickable { onSelectTheme(option) }
                        .padding(horizontal = 12.dp)
                        .testTag("theme_chip_${option.key}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                    )
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) palette.textPrimary else palette.textSecondary,
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = palette.borderSubtle)
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Home Clock Style",
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ClockStyleOption.entries.forEach { clock ->
                val selected = clock == selectedClock
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) palette.accentDim else palette.surfaceElevated)
                        .border(
                            width = 1.dp,
                            color = if (selected) palette.accent else palette.borderSubtle,
                            shape = RoundedCornerShape(12.dp),
                        )
                        .clickable { onSelectClock(clock) }
                        .padding(horizontal = 4.dp)
                        .testTag("clock_chip_${clock.key}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = clock.label.replace("Luxury ", "").replace(" Style", ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) palette.accent else palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        V4ToggleRow(
            icon = Icons.Rounded.Schedule,
            title = "Date & Battery Pill",
            subtitle = "Show date and battery % under clock",
            checked = showClockMeta,
            testTag = "toggle_clock_meta",
            onCheckedChange = onToggleClockMeta,
        )
        Text(
            text = "Tip: Long-press the Home clock anytime to open Phantom Control.",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textMuted,
        )
    }
}

@Composable
fun IconStylesCard(
    selectedStyle: IconStyleOption,
    pureStealthTextMode: Boolean,
    onSelectStyle: (IconStyleOption) -> Unit,
    onTogglePureStealthText: (Boolean) -> Unit,
    onShowGuide: (FeatureGuide) -> Unit,
) {
    val palette = LocalPhantomPalette.current
    V4SectionCard(
        title = "APP ICON STYLES",
        guide = SimpleGuides.ICON_STYLES,
        onShowGuide = onShowGuide,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Style,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Universal Look (No Extra Packs)",
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val rows = IconStyleOption.entries.chunked(2)
            rows.forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    pair.forEach { style ->
                        val selected = style == selectedStyle
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) palette.accentDim else palette.surfaceElevated)
                                .border(
                                    width = 1.dp,
                                    color = if (selected) palette.accent else palette.borderSubtle,
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .clickable { onSelectStyle(style) }
                                .testTag("icon_style_${style.key}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = style.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) palette.accent else palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        HorizontalDivider(color = palette.borderSubtle)
        V4ToggleRow(
            icon = Icons.Rounded.TextFields,
            title = "Text-Only Home",
            subtitle = "Hides app icons on Home for a sleek minimal look",
            checked = pureStealthTextMode,
            testTag = "toggle_pure_stealth_text",
            onCheckedChange = onTogglePureStealthText,
        )
    }
}

@Composable
fun WallpaperDimmerCard(
    dimPercent: Int,
    onChangeDimPercent: (Int) -> Unit,
    onShowGuide: (FeatureGuide) -> Unit,
) {
    val palette = LocalPhantomPalette.current
    var sliderValue by remember(dimPercent) { mutableFloatStateOf(dimPercent.toFloat()) }
    V4SectionCard(
        title = "WALLPAPER DIMMER",
        guide = SimpleGuides.WALLPAPER_DIMMER,
        onShowGuide = onShowGuide,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.BrightnessMedium,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Background Darkness",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                )
            }
            Text(
                text = "${sliderValue.roundToInt()}%",
                style = MaterialTheme.typography.labelLarge,
                color = palette.accent,
            )
        }
        Slider(
            value = sliderValue,
            onValueChange = { sliderValue = it },
            onValueChangeFinished = { onChangeDimPercent(sliderValue.roundToInt().coerceIn(0, 85)) },
            valueRange = 0f..85f,
            colors = SliderDefaults.colors(
                thumbColor = palette.accent,
                activeTrackColor = palette.accent,
                inactiveTrackColor = palette.surfaceElevated,
            ),
            modifier = Modifier.testTag("wallpaper_dimmer_slider"),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("0% (Bright)", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
            Text("85% (Deep Dark)", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
        }
    }
}

@Composable
fun EdgePanelCard(
    settings: SecuritySettings,
    isOverlayGranted: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectSide: (EdgePanelSide) -> Unit,
    onChangeHeightPercent: (Int) -> Unit,
    onShowGuide: (FeatureGuide) -> Unit,
) {
    val palette = LocalPhantomPalette.current
    var heightSlider by remember(settings.edgePanelHeightPercent) {
        mutableFloatStateOf(settings.edgePanelHeightPercent.toFloat())
    }
    V4SectionCard(
        title = "EDGE QUICK PANEL",
        guide = SimpleGuides.EDGE_PANEL,
        onShowGuide = onShowGuide,
    ) {
        V4ToggleRow(
            icon = Icons.Rounded.ViewSidebar,
            title = "Side Swipe Panel",
            subtitle = if (isOverlayGranted) {
                "Swipe edge inside any app for quick tools"
            } else {
                "Needs 'Show Lock Screen on Apps' in Setup"
            },
            checked = settings.edgePanelEnabled,
            testTag = "toggle_edge_panel",
            onCheckedChange = onToggleEnabled,
        )
        HorizontalDivider(color = palette.borderSubtle)
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            EdgePanelSide.entries.forEach { side ->
                val selected = side == settings.edgePanelSide
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) palette.accentDim else palette.surfaceElevated)
                        .border(
                            width = 1.dp,
                            color = if (selected) palette.accent else palette.borderSubtle,
                            shape = RoundedCornerShape(12.dp),
                        )
                        .clickable { onSelectSide(side) }
                        .testTag("edge_side_${side.key}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = side.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) palette.accent else palette.textSecondary,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Handle Height",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
            )
            Text(
                text = "${heightSlider.roundToInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = palette.accent,
            )
        }
        Slider(
            value = heightSlider,
            onValueChange = { heightSlider = it },
            onValueChangeFinished = { onChangeHeightPercent(heightSlider.roundToInt().coerceIn(18, 48)) },
            valueRange = 18f..48f,
            colors = SliderDefaults.colors(
                thumbColor = palette.accent,
                activeTrackColor = palette.accent,
                inactiveTrackColor = palette.surfaceElevated,
            ),
            modifier = Modifier.testTag("edge_height_slider"),
        )
    }
}

@Composable
fun AutoStealthScheduleCard(
    settings: SecuritySettings,
    onToggleEnabled: (Boolean) -> Unit,
    onUpdateWindow: (startMin: Int, endMin: Int) -> Unit,
    onToggleGuestShield: (Boolean) -> Unit,
    onToggleCalmNight: (Boolean) -> Unit,
    onShowGuide: (FeatureGuide) -> Unit,
) {
    val palette = LocalPhantomPalette.current
    val context = LocalContext.current
    V4SectionCard(
        title = "AUTO-STEALTH SCHEDULE",
        guide = SimpleGuides.AUTO_STEALTH_SCHEDULE,
        onShowGuide = onShowGuide,
    ) {
        V4ToggleRow(
            icon = Icons.Rounded.Schedule,
            title = "Daily Auto Schedule",
            subtitle = "Runs quietly with zero battery alarms",
            checked = settings.autoStealthEnabled,
            testTag = "toggle_auto_stealth",
            onCheckedChange = onToggleEnabled,
        )
        HorizontalDivider(color = palette.borderSubtle)
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TimePickBox(
                label = "Start Time",
                value = formatMinutesOfDay(settings.autoStealthStartMin),
                testTag = "auto_stealth_start_btn",
                modifier = Modifier.weight(1f),
                onClick = {
                    val h = settings.autoStealthStartMin / 60
                    val m = settings.autoStealthStartMin % 60
                    TimePickerDialog(
                        context,
                        { _, hour, minute ->
                            onUpdateWindow(hour * 60 + minute, settings.autoStealthEndMin)
                        },
                        h,
                        m,
                        false,
                    ).show()
                },
            )
            TimePickBox(
                label = "End Time",
                value = formatMinutesOfDay(settings.autoStealthEndMin),
                testTag = "auto_stealth_end_btn",
                modifier = Modifier.weight(1f),
                onClick = {
                    val h = settings.autoStealthEndMin / 60
                    val m = settings.autoStealthEndMin % 60
                    TimePickerDialog(
                        context,
                        { _, hour, minute ->
                            onUpdateWindow(settings.autoStealthStartMin, hour * 60 + minute)
                        },
                        h,
                        m,
                        false,
                    ).show()
                },
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        V4ToggleRow(
            icon = Icons.Rounded.Shield,
            title = "Turn Guest Shield ON",
            subtitle = "Hides Guest Shield apps during these hours",
            checked = settings.autoStealthGuestShield,
            testTag = "toggle_schedule_guest",
            onCheckedChange = onToggleGuestShield,
        )
        HorizontalDivider(color = palette.borderSubtle)
        V4ToggleRow(
            icon = Icons.Rounded.DarkMode,
            title = "Calm Night Look",
            subtitle = "Switches to Obsidian theme during these hours",
            checked = settings.autoStealthCalmNight,
            testTag = "toggle_schedule_calm",
            onCheckedChange = onToggleCalmNight,
        )
    }
}

@Composable
fun FocusShieldCard(
    settings: SecuritySettings,
    allApps: List<AppEntry>,
    iconCache: com.example.data.IconCacheManager,
    focusUsageTodayMin: Map<String, Int>,
    onSetFocusLimit: (pkg: String, limitMin: Int) -> Unit,
    onResetToday: () -> Unit,
    onShowGuide: (FeatureGuide) -> Unit,
) {
    val palette = LocalPhantomPalette.current
    var showPicker by remember { mutableStateOf(false) }
    val limitedCount = settings.focusLimits.count { it.value > 0 }

    V4SectionCard(
        title = "FOCUS TIME LIMIT",
        guide = SimpleGuides.FOCUS_SHIELD,
        onShowGuide = onShowGuide,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { showPicker = true }
                .padding(vertical = 8.dp)
                .testTag("open_focus_picker_btn"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.HourglassTop,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Pick Focus Apps",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                )
                Text(
                    text = if (limitedCount == 0) {
                        "Set 15m, 30m, or 60m daily limits"
                    } else {
                        "$limitedCount app${if (limitedCount == 1) "" else "s"} limited • resets at midnight"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = palette.textMuted,
            )
        }
        if (focusUsageTodayMin.values.any { it > 0 } || limitedCount > 0) {
            HorizontalDivider(color = palette.borderSubtle)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = palette.textMuted,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Used today: ${focusUsageTodayMin.values.sum()} min",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary,
                    )
                }
                TextButton(
                    onClick = onResetToday,
                    modifier = Modifier.testTag("reset_focus_today_btn"),
                ) {
                    Text("Reset Today", color = palette.accent)
                }
            }
        }
    }

    if (showPicker) {
        FocusAppsPickerDialog(
            apps = allApps,
            iconCache = iconCache,
            currentLimits = settings.focusLimits,
            usageTodayMin = focusUsageTodayMin,
            onSetLimit = onSetFocusLimit,
            onDismiss = { showPicker = false },
        )
    }
}

@Composable
private fun FocusAppsPickerDialog(
    apps: List<AppEntry>,
    iconCache: com.example.data.IconCacheManager,
    currentLimits: Map<String, Int>,
    usageTodayMin: Map<String, Int>,
    onSetLimit: (String, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalPhantomPalette.current
    val options = listOf(0 to "Off", 15 to "15m", 30 to "30m", 60 to "60m")
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = {
            Text(
                text = "Daily Focus Limits",
                color = palette.textPrimary,
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(
                    items = apps,
                    key = { it.packageName },
                    contentType = { "focus_app_row" },
                ) { app ->
                    val current = currentLimits[app.packageName] ?: 0
                    val used = usageTodayMin[app.packageName] ?: 0
                    val disguise = remember(app.disguiseIconKey) { com.example.data.DisguiseIcon.fromKey(app.disguiseIconKey) }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.surfaceElevated)
                            .border(1.dp, palette.borderSubtle, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (disguise != null) {
                                com.example.ui.components.DisguiseIconBadge(disguise = disguise, size = 36.dp)
                            } else {
                                com.example.ui.components.AppCachedIcon(
                                    packageName = app.packageName,
                                    customIconPath = app.customIconPath,
                                    label = app.displayLabel,
                                    iconVersion = app.iconVersion,
                                    iconCache = iconCache,
                                    size = 36.dp,
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.displayLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = app.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (used > 0 || current > 0) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (current > 0) "$used/$current min" else "$used min",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (current > 0 && used >= current) PhantomAmber else palette.textSecondary,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            options.forEach { (minutes, label) ->
                                val selected = current == minutes
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) palette.accentDim else palette.bg.copy(alpha = 0.55f))
                                        .border(
                                            width = 1.dp,
                                            color = if (selected) palette.accent else palette.borderSubtle,
                                            shape = RoundedCornerShape(8.dp),
                                        )
                                        .clickable { onSetLimit(app.packageName, minutes) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) palette.accent else palette.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = palette.accent)
            }
        },
    )
}

@Composable
private fun TimePickBox(
    label: String,
    value: String,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val palette = LocalPhantomPalette.current
    Column(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surfaceElevated)
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textMuted,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = palette.accent,
        )
    }
}

@Composable
private fun V4SectionCard(
    title: String,
    guide: FeatureGuide,
    onShowGuide: (FeatureGuide) -> Unit,
    content: @Composable () -> Unit,
) {
    val palette = LocalPhantomPalette.current
    val isUltra = LocalIsUltraMode.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .phantomGlassSurface(
                shape = RoundedCornerShape(20.dp),
                palette = palette,
                isUltra = isUltra,
            )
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
                style = MaterialTheme.typography.labelMedium,
                color = palette.accent,
            )
            FeatureInfoButton(
                guide = guide,
                onShowGuide = onShowGuide,
            )
        }
        content()
    }
}

@Composable
private fun V4ToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    val palette = LocalPhantomPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked) palette.accent else palette.textSecondary,
            modifier = Modifier.size(20.dp),
        )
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
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.bg,
                checkedTrackColor = palette.accent,
                uncheckedThumbColor = palette.textSecondary,
                uncheckedTrackColor = palette.surfaceElevated,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}

private fun formatMinutesOfDay(totalMinutes: Int): String {
    val clamped = ((totalMinutes % 1440) + 1440) % 1440
    val hour24 = clamped / 60
    val min = clamped % 60
    val amPm = if (hour24 < 12) "AM" else "PM"
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return "%d:%02d %s".format(hour12, min, amPm)
}
