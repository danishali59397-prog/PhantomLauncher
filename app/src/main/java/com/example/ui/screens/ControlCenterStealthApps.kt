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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppEntry
import com.example.data.DisguiseIcon
import com.example.data.IconCacheManager
import com.example.ui.components.AppCachedIcon
import com.example.ui.components.DisguiseIconBadge
import com.example.ui.theme.LocalPhantomPalette
import com.example.ui.theme.PhantomAmber
import com.example.ui.theme.PhantomEmerald

/**
 * Private Stealth App Manager kept strictly inside Phantom Control Center
 * so the normal Home / App Drawer long-press menu stays 100% clean and innocent.
 * Supports: Hide/Unhide, Lock/Unlock, Guest Shield tag, and Name/Icon Disguise.
 */
@Composable
fun StealthAppsManagerDialog(
    apps: List<AppEntry>,
    iconCache: IconCacheManager,
    selfPackageName: String,
    onToggleHide: (String) -> Unit,
    onToggleLock: (String) -> Unit,
    onToggleGuestShield: (String) -> Unit,
    onSaveDisguise: (AppEntry, String, DisguiseIcon?, Boolean) -> Unit,
    onPickGalleryIcon: (AppEntry, String) -> Unit,
    onResetDisguise: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalPhantomPalette.current
    var editingApp by remember { mutableStateOf<AppEntry?>(null) }
    var search by remember { mutableStateOf("") }

    val filtered = remember(apps, search, selfPackageName) {
        val base = apps.filter { it.packageName != selfPackageName }
        val q = search.trim().lowercase()
        if (q.isEmpty()) base else base.filter {
            it.displayLabel.lowercase().contains(q) || it.originalLabel.lowercase().contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = {
            if (editingApp != null) editingApp = null else onDismiss()
        },
        containerColor = palette.surface,
        title = {
            Text(
                text = editingApp?.let { "Disguise ${it.originalLabel}" } ?: "Manage Stealth Apps",
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        text = {
            val target = editingApp
            if (target != null) {
                ControlDisguiseEditor(
                    appEntry = target,
                    onSave = { name, disguise, keepPhoto ->
                        onSaveDisguise(target, name, disguise, keepPhoto)
                        editingApp = null
                    },
                    onPickGalleryIcon = { pendingName ->
                        onPickGalleryIcon(target, pendingName)
                        editingApp = null
                    },
                    onReset = {
                        onResetDisguise(target.packageName)
                        editingApp = null
                    },
                    onBack = { editingApp = null },
                )
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        singleLine = true,
                        placeholder = { Text("Search apps…", color = palette.textMuted) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.border,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(
                            items = filtered,
                            key = { it.packageName },
                            contentType = { "stealth_app_row" },
                        ) { entry ->
                            val disguise = remember(entry.disguiseIconKey) { DisguiseIcon.fromKey(entry.disguiseIconKey) }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.surfaceElevated)
                                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(12.dp))
                                    .padding(start = 10.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (disguise != null) {
                                    DisguiseIconBadge(disguise = disguise, size = 36.dp)
                                } else {
                                    AppCachedIcon(
                                        packageName = entry.packageName,
                                        customIconPath = entry.customIconPath,
                                        label = entry.displayLabel,
                                        iconVersion = entry.iconVersion,
                                        iconCache = iconCache,
                                        size = 36.dp,
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.displayLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val tags = buildList {
                                        if (entry.isHidden) add("Hidden")
                                        if (entry.isLocked) add("Locked")
                                        if (entry.isGuestShielded) add("Guest")
                                        if (entry.disguiseIconKey != null || entry.customIconPath != null || entry.displayLabel != entry.originalLabel) {
                                            add("Disguised")
                                        }
                                    }.joinToString(" • ").ifEmpty { "Normal" }
                                    Text(
                                        text = tags,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (tags == "Normal") palette.textMuted else palette.accent,
                                        maxLines = 1,
                                    )
                                }
                                IconButton(
                                    onClick = { onToggleHide(entry.packageName) },
                                    modifier = Modifier.testTag("stealth_hide_${entry.packageName}"),
                                ) {
                                    Icon(
                                        imageVector = if (entry.isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (entry.isHidden) "Unhide app" else "Hide app",
                                        tint = if (entry.isHidden) palette.accent else palette.textMuted,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { onToggleLock(entry.packageName) },
                                    modifier = Modifier.testTag("stealth_lock_${entry.packageName}"),
                                ) {
                                    Icon(
                                        imageVector = if (entry.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                        contentDescription = if (entry.isLocked) "Unlock app" else "Lock app",
                                        tint = if (entry.isLocked) PhantomEmerald else palette.textMuted,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { onToggleGuestShield(entry.packageName) },
                                    modifier = Modifier.testTag("stealth_guest_${entry.packageName}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shield,
                                        contentDescription = if (entry.isGuestShielded) "Remove from Guest Shield" else "Add to Guest Shield",
                                        tint = if (entry.isGuestShielded) PhantomAmber else palette.textMuted,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { editingApp = entry },
                                    modifier = Modifier.testTag("stealth_disguise_${entry.packageName}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Edit name and icon",
                                        tint = palette.accent,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (editingApp == null) {
                TextButton(onClick = onDismiss) {
                    Text("Done", color = palette.accent)
                }
            }
        },
    )
}

@Composable
private fun ControlDisguiseEditor(
    appEntry: AppEntry,
    onSave: (name: String, disguise: DisguiseIcon?, keepCustomPhoto: Boolean) -> Unit,
    onPickGalleryIcon: (pendingName: String) -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit,
) {
    val palette = LocalPhantomPalette.current
    var nameInput by remember(appEntry.packageName) { mutableStateOf(appEntry.displayLabel) }
    var selectedDisguise by remember(appEntry.packageName) {
        mutableStateOf(DisguiseIcon.fromKey(appEntry.disguiseIconKey))
    }
    var keepCustomPhoto by remember(appEntry.packageName) {
        mutableStateOf(!appEntry.customIconPath.isNullOrEmpty() && selectedDisguise == null)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
    ) {
        OutlinedTextField(
            value = nameInput,
            onValueChange = { nameInput = it },
            label = { Text("Fake display name") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = palette.accent,
                unfocusedBorderColor = palette.border,
                focusedTextColor = palette.textPrimary,
                unfocusedTextColor = palette.textPrimary,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text("1-tap quick disguises", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(
                Triple("Calculator", DisguiseIcon.CALCULATOR, "Calc"),
                Triple("System Notes", DisguiseIcon.NOTES, "Notes"),
                Triple("Weather", DisguiseIcon.WEATHER, "Weather"),
                Triple("Calendar", DisguiseIcon.CALENDAR, "Cal"),
            ).forEach { (presetName, presetIcon, chipLabel) ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.surfaceElevated)
                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(10.dp))
                        .clickable { onSave(presetName, presetIcon, false) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(chipLabel, style = MaterialTheme.typography.labelSmall, color = palette.accent, maxLines = 1)
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            DisguiseIcon.entries.forEach { disguise ->
                val isSelected = selectedDisguise == disguise
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) palette.accentDim else Color.Transparent)
                        .border(
                            1.dp,
                            if (isSelected) palette.accent else Color.Transparent,
                            RoundedCornerShape(10.dp),
                        )
                        .clickable {
                            selectedDisguise = if (isSelected) null else disguise
                            keepCustomPhoto = false
                        }
                        .padding(4.dp),
                ) {
                    DisguiseIconBadge(disguise = disguise, size = 34.dp)
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = { onPickGalleryIcon(nameInput) },
                modifier = Modifier.weight(1f).height(48.dp),
            ) {
                Icon(Icons.Rounded.Image, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Photo", color = palette.textPrimary, maxLines = 1)
            }
            OutlinedButton(
                onClick = onReset,
                modifier = Modifier.weight(1f).height(48.dp),
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = PhantomAmber, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Reset", color = PhantomAmber, maxLines = 1)
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f).height(48.dp)) {
                Text("Back", color = palette.textSecondary)
            }
            Button(
                onClick = { onSave(nameInput, selectedDisguise, keepCustomPhoto) },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.bg),
                modifier = Modifier.weight(1f).height(48.dp),
            ) {
                Text("Save")
            }
        }
    }
}
