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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PictureInPictureAlt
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
 * sees only normal launcher options: Add/Remove from Home (with reorder), App Info, and Share App (APK).
 * All Hide, Lock, Guest Shield, and Disguise settings live strictly inside Phantom Control Center.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppContextBottomSheet(
    appEntry: AppEntry,
    iconCache: IconCacheManager,
    pageCount: Int = 2,
    currentPageIndex: Int = 0,
    onDismiss: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onMoveFavorite: (String, Int) -> Unit,
    onMoveToPage: (String, Int) -> Unit = { _, _ -> },
    onOpenInWindow: (AppEntry) -> Unit = {},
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
                FloatingBubbleIconFrame(
                    outerSize = 54.dp,
                    frameShape = CircleShape,
                ) {
                    if (disguise != null) {
                        DisguiseIconBadge(disguise = disguise, size = 44.dp)
                    } else {
                        AppCachedIcon(
                            packageName = appEntry.packageName,
                            customIconPath = appEntry.customIconPath,
                            label = appEntry.displayLabel,
                            iconVersion = appEntry.iconVersion,
                            iconCache = iconCache,
                            size = 44.dp,
                            iconShape = com.example.data.IconShapeOption.CIRCLE,
                        )
                    }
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Page",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textMuted,
                        modifier = Modifier.padding(end = 4.dp),
                    )
                    val safeCount = pageCount.coerceAtLeast(2)
                    repeat(safeCount) { idx ->
                        val selected = idx == currentPageIndex
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) palette.accentDim else palette.surfaceElevated)
                                .border(
                                    width = 0.75.dp,
                                    color = if (selected) palette.accent else Color.White.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .clickable { onMoveToPage(appEntry.packageName, idx) }
                                .testTag("ctx_move_page_$idx"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "P${idx + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) palette.accent else palette.textSecondary,
                            )
                        }
                    }
                    if (safeCount < com.example.data.PreferencesRepository.MAX_HOME_PAGES) {
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .width(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.surfaceElevated)
                                .border(
                                    width = 0.75.dp,
                                    color = Color.White.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .clickable { onMoveToPage(appEntry.packageName, safeCount) }
                                .testTag("ctx_move_page_new"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "+",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.accent,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            // 2. Open in Window (Native Android Freeform)
            CleanContextActionRow(
                icon = Icons.Rounded.PictureInPictureAlt,
                title = "Open in Window",
                subtitle = "Launch in Android's native floating window",
                accent = palette.accent,
                testTag = "ctx_open_in_window",
                onClick = { onOpenInWindow(appEntry) },
            )

            // 3. App Info
            CleanContextActionRow(
                icon = Icons.Rounded.Info,
                title = "App Info",
                subtitle = "Open Android app settings & storage",
                accent = palette.textSecondary,
                testTag = "ctx_app_info",
                onClick = { onOpenAppInfo(appEntry.packageName) },
            )

            // 3. Share App (APK)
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
                .background(palette.surfaceElevated.copy(alpha = 0.85f))
                .border(0.6.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(12.dp)),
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
