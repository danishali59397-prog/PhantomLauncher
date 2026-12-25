package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ClipboardClearTimer
import com.example.data.FeatureGuide
import com.example.data.SimpleGuides
import com.example.ui.components.FeatureInfoButton
import com.example.ui.theme.LocalIsUltraMode
import com.example.ui.theme.LocalPhantomPalette
import com.example.ui.theme.PhantomAmber
import com.example.ui.theme.PhantomAmberDim
import com.example.ui.theme.phantomGlassSurface

/**
 * v5.0 Next-Level Stealth & Daily Speed cards for Phantom Control Center:
 *  1. Privacy Reading Blind (draggable software peep-guard over any app)
 *  2. Clipboard Auto-Clear (wipes OTPs/passwords/notes automatically)
 *  3. Smart Search Bar (offline math, units, dialer, 1-tap stealth commands)
 */

@Composable
fun PrivacyBlindCard(
    isActive: Boolean,
    isOverlayGranted: Boolean,
    onToggleBlind: () -> Unit,
    onShowGuide: (FeatureGuide) -> Unit,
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
                text = "PRIVACY READING BLIND",
                style = MaterialTheme.typography.labelMedium,
                color = palette.accent,
            )
            FeatureInfoButton(
                guide = SimpleGuides.PRIVACY_BLIND,
                onShowGuide = onShowGuide,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.VisibilityOff,
                contentDescription = null,
                tint = if (isActive) PhantomAmber else palette.accent,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isActive) "Blind is Active" else "Peep-Guard Filter",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                )
                Text(
                    text = if (isOverlayGranted) {
                        "Darkens screen except your clear reading window"
                    } else {
                        "Allow 'Show Lock Screen on Apps' in Setup first"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = onToggleBlind,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isActive) PhantomAmberDim else palette.accent,
                contentColor = if (isActive) PhantomAmber else palette.bg,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("toggle_privacy_blind_btn"),
        ) {
            Text(
                text = if (isActive) "Close Privacy Blind" else "Open Privacy Blind",
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
fun ClipboardGuardCard(
    selectedTimer: ClipboardClearTimer,
    countdownSec: Int,
    onSelectTimer: (ClipboardClearTimer) -> Unit,
    onWipeNow: () -> Unit,
    onShowGuide: (FeatureGuide) -> Unit,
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
                text = "CLIPBOARD AUTO-CLEAR",
                style = MaterialTheme.typography.labelMedium,
                color = palette.accent,
            )
            FeatureInfoButton(
                guide = SimpleGuides.CLIPBOARD_GUARD,
                onShowGuide = onShowGuide,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.CleaningServices,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Erase Copied Secrets",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                )
                Text(
                    text = if (countdownSec > 0) {
                        "Clearing clipboard in ${countdownSec}s…"
                    } else {
                        "Auto-wipes OTPs, passwords & private notes"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (countdownSec > 0) PhantomAmber else palette.textSecondary,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ClipboardClearTimer.entries.forEach { timer ->
                val selected = timer == selectedTimer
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
                        .clickable { onSelectTimer(timer) }
                        .testTag("clip_timer_${timer.key}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = timer.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) palette.accent else palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onWipeNow,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("wipe_clipboard_now_btn"),
        ) {
            Text("Wipe Clipboard Now", color = palette.accent)
        }
    }
}

@Composable
fun SmartCommandBarCard(
    enabled: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onShowGuide: (FeatureGuide) -> Unit,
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
                .padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "SMART SEARCH BAR",
                style = MaterialTheme.typography.labelMedium,
                color = palette.accent,
            )
            FeatureInfoButton(
                guide = SimpleGuides.SMART_COMMAND_BAR,
                onShowGuide = onShowGuide,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoFixHigh,
                contentDescription = null,
                tint = if (enabled) palette.accent else palette.textSecondary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Offline Tools & Shortcuts",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                )
                Text(
                    text = "Units, dialer & commands inside Search",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = enabled,
                onCheckedChange = onToggleEnabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = palette.bg,
                    checkedTrackColor = palette.accent,
                    uncheckedThumbColor = palette.textSecondary,
                    uncheckedTrackColor = palette.surfaceElevated,
                ),
                modifier = Modifier.testTag("toggle_smart_command_bar"),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Try typing:  10km to mi  •  72f to c  •  lock  •  blind  •  wipe  •  wifi",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textMuted,
        )
    }
}
