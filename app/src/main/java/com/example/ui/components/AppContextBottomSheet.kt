package com.example.ui.components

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppEntry
import com.example.data.DisguiseIcon
import com.example.data.IconCacheManager
import com.example.ui.theme.LocalPhantomPalette

/**
 * Clean, safe everyday app long-press menu.
 * Zero privacy/stealth controls are exposed here so anyone borrowing the phone
 * sees only normal launcher options: Add/Remove from Home (with reorder), Open as Bubble, App Info, and Share App (APK).
 * All Hide, Lock, Guest Shield, and Disguise settings live strictly inside Phantom Control Center.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppContextBottomSheet(
    appEntry: AppEntry,
    iconCache: IconCacheManager,
    showOpenAsBubble: Boolean = true,
    onDismiss: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onMoveFavorite: (String, Int) -> Unit,
    onOpenAsBubble: (AppEntry) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onShareApk: (AppEntry) -> Unit,
) {
    val palette = LocalPhantomPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surface,
        contentColor = palette.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            // App header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                val disguise = DisguiseIcon.fromKey(appEntry.disguiseIconKey)
                if (disguise != null) {
                    DisguiseIconBadge(disguise = disguise, size = 46.dp)
                } else {
                    AppCachedIcon(
                        packageName = appEntry.packageName,
                        customIconPath = appEntry.customIconPath,
                        label = appEntry.displayLabel,
                        iconVersion = appEntry.iconVersion,
                        iconCache = iconCache,
                        size = 46.dp,
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = appEntry.displayLabel,
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = appEntry.packageName,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = palette.borderSubtle)
            Spacer(modifier = Modifier.height(10.dp))

            // 1. Add to Home / Remove from Home (+ Move Left / Right)
            CleanContextActionRow(
                icon = if (appEntry.isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                title = if (appEntry.isFavorite) "Remove from Home" else "Add to Home",
                subtitle = if (appEntry.isFavorite) "Remove shortcut from your main screen" else "Pin this app to your Home screen",
                accent = palette.accent,
                testTag = "ctx_toggle_favorite",
                onClick = { onToggleFavorite(appEntry.packageName) },
            )

            if (appEntry.isFavorite) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { onMoveFavorite(appEntry.packageName, -1) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("ctx_move_fav_left"),
                    ) {
                        Text("← Move Left", color = palette.accent)
                    }
                    OutlinedButton(
                        onClick = { onMoveFavorite(appEntry.packageName, 1) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("ctx_move_fav_right"),
                    ) {
                        Text("Move Right →", color = palette.accent)
                    }
                }
            }

            // 2. Open as Bubble (Floating Bubble / Freeform Window)
            if (showOpenAsBubble) {
                CleanContextActionRow(
                    icon = Icons.Rounded.BubbleChart,
                    title = "Open as Bubble",
                    subtitle = "Float as a draggable bubble or freeform window",
                    accent = palette.accent,
                    testTag = "ctx_open_bubble",
                    onClick = { onOpenAsBubble(appEntry) },
                )
            }

            // 3. App Info
            CleanContextActionRow(
                icon = Icons.Rounded.Info,
                title = "App Info",
                subtitle = "Open Android app settings & storage",
                accent = palette.textSecondary,
                testTag = "ctx_app_info",
                onClick = { onOpenAppInfo(appEntry.packageName) },
            )

            // 4. Share App (APK)
            CleanContextActionRow(
                icon = Icons.Rounded.Share,
                title = "Share App (APK)",
                subtitle = "Send via WhatsApp, Bluetooth, or Quick Share",
                accent = palette.accent,
                testTag = "ctx_share_apk",
                onClick = { onShareApk(appEntry) },
            )
        }
    }
}

@Composable
private fun CleanContextActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    val palette = LocalPhantomPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.surfaceElevated)
                .border(1.dp, palette.borderSubtle, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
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
    }
}
