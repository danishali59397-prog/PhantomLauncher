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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SpaceDashboard
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.ui.theme.PhantomAmber
import com.example.ui.theme.PhantomBg
import com.example.ui.theme.PhantomBorder
import com.example.ui.theme.PhantomBorderSubtle
import com.example.ui.theme.PhantomCrimson
import com.example.ui.theme.PhantomCyan
import com.example.ui.theme.PhantomCyanDim
import com.example.ui.theme.PhantomEmerald
import com.example.ui.theme.PhantomIndigo
import com.example.ui.theme.PhantomSurface
import com.example.ui.theme.PhantomSurfaceElevated
import com.example.ui.theme.PhantomTextMuted
import com.example.ui.theme.PhantomTextPrimary
import com.example.ui.theme.PhantomTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppContextBottomSheet(
    appEntry: AppEntry,
    iconCache: IconCacheManager,
    onDismiss: () -> Unit,
    onToggleHide: (String) -> Unit,
    onToggleLock: (String) -> Unit,
    onToggleGuestShield: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleDock: (String) -> Unit,
    onMoveFavorite: (String, Int) -> Unit,
    onMoveDock: (String, Int) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit,
    onSaveDisguise: (name: String, disguise: DisguiseIcon?, keepCustomPhoto: Boolean) -> Unit,
    onPickGalleryIcon: (pendingName: String) -> Unit,
    onResetDisguise: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDisguiseEditor by remember(appEntry.packageName) { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PhantomSurface,
        contentColor = PhantomTextPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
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
                    DisguiseIconBadge(disguise = disguise, size = 48.dp)
                } else {
                    AppCachedIcon(
                        packageName = appEntry.packageName,
                        customIconPath = appEntry.customIconPath,
                        label = appEntry.displayLabel,
                        iconVersion = appEntry.iconVersion,
                        iconCache = iconCache,
                        size = 48.dp,
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = appEntry.displayLabel,
                        style = MaterialTheme.typography.titleLarge,
                        color = PhantomTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (appEntry.displayLabel != appEntry.originalLabel) {
                            "Real name: ${appEntry.originalLabel}"
                        } else {
                            appEntry.packageName
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = PhantomTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = PhantomBorderSubtle)
            Spacer(modifier = Modifier.height(10.dp))

            if (showDisguiseEditor) {
                DisguiseEditorSection(
                    appEntry = appEntry,
                    onSave = { name, disguise, keepPhoto ->
                        onSaveDisguise(name, disguise, keepPhoto)
                    },
                    onPickGalleryIcon = onPickGalleryIcon,
                    onReset = onResetDisguise,
                    onBack = { showDisguiseEditor = false },
                )
            } else {
                ContextActionRow(
                    icon = Icons.Rounded.Edit,
                    title = "Change Name & Icon",
                    subtitle = "Rename, pick a photo, or hide behind a fake icon",
                    accent = PhantomCyan,
                    testTag = "ctx_edit_disguise",
                    onClick = { showDisguiseEditor = true },
                )
                ContextActionRow(
                    icon = if (appEntry.isHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                    title = if (appEntry.isHidden) "Show App Again" else "Hide App",
                    subtitle = if (appEntry.isHidden) "Put it back in your normal app list" else "Move it into your secret Hidden Vault",
                    accent = PhantomIndigo,
                    testTag = "ctx_toggle_hide",
                    onClick = { onToggleHide(appEntry.packageName) },
                )
                ContextActionRow(
                    icon = if (appEntry.isLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                    title = if (appEntry.isLocked) "Remove Lock" else "Lock App",
                    subtitle = if (appEntry.isLocked) "Stop asking for PIN on this app" else "Ask for PIN or show Fake Crash when opened",
                    accent = PhantomEmerald,
                    testTag = "ctx_toggle_lock",
                    onClick = { onToggleLock(appEntry.packageName) },
                )
                ContextActionRow(
                    icon = Icons.Rounded.Shield,
                    title = if (appEntry.isGuestShielded) "Remove from Guest Shield" else "Add to Guest Shield",
                    subtitle = if (appEntry.isGuestShielded) "Stay visible when Guest Mode is on" else "Hide instantly when you hand your phone to someone",
                    accent = PhantomAmber,
                    testTag = "ctx_toggle_guest",
                    onClick = { onToggleGuestShield(appEntry.packageName) },
                )
                ContextActionRow(
                    icon = if (appEntry.isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    title = if (appEntry.isFavorite) "Unpin from Home" else "Pin to Home",
                    subtitle = "Keep this app on your main screen",
                    accent = PhantomTextSecondary,
                    testTag = "ctx_toggle_favorite",
                    onClick = { onToggleFavorite(appEntry.packageName) },
                )
                if (appEntry.isFavorite) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onMoveFavorite(appEntry.packageName, -1) },
                            modifier = Modifier.weight(1f).height(44.dp).testTag("ctx_move_fav_left"),
                        ) {
                            Text("← Move Left", color = PhantomCyan)
                        }
                        OutlinedButton(
                            onClick = { onMoveFavorite(appEntry.packageName, 1) },
                            modifier = Modifier.weight(1f).height(44.dp).testTag("ctx_move_fav_right"),
                        ) {
                            Text("Move Right →", color = PhantomCyan)
                        }
                    }
                }
                ContextActionRow(
                    icon = Icons.Rounded.SpaceDashboard,
                    title = if (appEntry.isDocked) "Remove from Bottom Bar" else "Add to Bottom Bar",
                    subtitle = "Keep pinned above the search bar",
                    accent = PhantomTextSecondary,
                    testTag = "ctx_toggle_dock",
                    onClick = { onToggleDock(appEntry.packageName) },
                )
                if (appEntry.isDocked) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onMoveDock(appEntry.packageName, -1) },
                            modifier = Modifier.weight(1f).height(44.dp).testTag("ctx_move_dock_left"),
                        ) {
                            Text("← Dock Left", color = PhantomCyan)
                        }
                        OutlinedButton(
                            onClick = { onMoveDock(appEntry.packageName, 1) },
                            modifier = Modifier.weight(1f).height(44.dp).testTag("ctx_move_dock_right"),
                        ) {
                            Text("Dock Right →", color = PhantomCyan)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = PhantomBorderSubtle)
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = { onOpenAppInfo(appEntry.packageName) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("ctx_app_info"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = PhantomTextPrimary,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("App Info", color = PhantomTextPrimary)
                    }
                    OutlinedButton(
                        onClick = { onUninstall(appEntry.packageName) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("ctx_uninstall"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = PhantomCrimson,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Uninstall", color = PhantomCrimson)
                    }
                }
            }
        }
    }
}

@Composable
private fun DisguiseEditorSection(
    appEntry: AppEntry,
    onSave: (name: String, disguise: DisguiseIcon?, keepCustomPhoto: Boolean) -> Unit,
    onPickGalleryIcon: (pendingName: String) -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit,
) {
    var nameInput by remember(appEntry.packageName) { mutableStateOf(appEntry.displayLabel) }
    var selectedDisguise by remember(appEntry.packageName) {
        mutableStateOf(DisguiseIcon.fromKey(appEntry.disguiseIconKey))
    }
    var keepCustomPhoto by remember(appEntry.packageName) {
        mutableStateOf(!appEntry.customIconPath.isNullOrEmpty() && selectedDisguise == null)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "DISGUISE NAME & ICON",
            style = MaterialTheme.typography.labelMedium,
            color = PhantomCyan,
        )
        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = nameInput,
            onValueChange = { nameInput = it },
            label = { Text("Display name") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PhantomCyan,
                unfocusedBorderColor = PhantomBorder,
                focusedTextColor = PhantomTextPrimary,
                unfocusedTextColor = PhantomTextPrimary,
                focusedLabelColor = PhantomCyan,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("disguise_name_input"),
        )

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "1-tap quick disguises",
            style = MaterialTheme.typography.bodySmall,
            color = PhantomTextSecondary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(
                Triple("Calculator", DisguiseIcon.CALCULATOR, "Calc"),
                Triple("System Notes", DisguiseIcon.NOTES, "Notes"),
                Triple("Weather", DisguiseIcon.WEATHER, "Weather"),
                Triple("Calendar", DisguiseIcon.CALENDAR, "Calendar"),
            ).forEach { (presetName, presetIcon, chipLabel) ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(PhantomSurfaceElevated)
                        .border(1.dp, PhantomBorderSubtle, RoundedCornerShape(12.dp))
                        .clickable {
                            onSave(presetName, presetIcon, false)
                        }
                        .testTag("quick_disguise_${presetIcon.key}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = chipLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = PhantomCyan,
                        maxLines = 1,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Built-in disguise icons",
            style = MaterialTheme.typography.bodySmall,
            color = PhantomTextSecondary,
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            DisguiseIcon.entries.forEach { disguise ->
                val isSelected = selectedDisguise == disguise
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) PhantomCyanDim else Color.Transparent)
                        .border(
                            width = 1.dp,
                            color = if (isSelected) PhantomCyan else Color.Transparent,
                            shape = RoundedCornerShape(14.dp),
                        )
                        .clickable {
                            selectedDisguise = if (isSelected) null else disguise
                            keepCustomPhoto = false
                        }
                        .padding(4.dp)
                        .testTag("disguise_icon_${disguise.key}"),
                ) {
                    DisguiseIconBadge(disguise = disguise, size = 40.dp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = disguise.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) PhantomCyan else PhantomTextSecondary,
                        maxLines = 1,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = { onPickGalleryIcon(nameInput) },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("pick_gallery_icon_btn"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Image,
                    contentDescription = null,
                    tint = PhantomCyan,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Gallery Icon", color = PhantomTextPrimary)
            }
            OutlinedButton(
                onClick = onReset,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("reset_disguise_btn"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    tint = PhantomAmber,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Reset Original", color = PhantomAmber)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
            ) {
                Text("Back", color = PhantomTextSecondary)
            }
            Button(
                onClick = { onSave(nameInput, selectedDisguise, keepCustomPhoto) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = PhantomCyan,
                    contentColor = PhantomBg,
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("save_disguise_btn"),
            ) {
                Text("Save")
            }
        }
    }
}

@Composable
private fun ContextActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(PhantomSurfaceElevated)
                .border(1.dp, PhantomBorderSubtle, RoundedCornerShape(12.dp)),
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
                color = PhantomTextPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = PhantomTextSecondary,
            )
        }
    }
}
