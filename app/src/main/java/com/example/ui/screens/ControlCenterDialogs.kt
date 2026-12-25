package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppEntry
import com.example.data.DisguiseIcon
import com.example.data.GestureAction
import com.example.data.IconCacheManager
import com.example.data.NotificationCloakMode
import com.example.data.RelockTimer
import com.example.ui.components.AppCachedIcon
import com.example.ui.components.DisguiseIconBadge
import com.example.ui.theme.PhantomBg
import com.example.ui.theme.PhantomBorder
import com.example.ui.theme.PhantomCyan
import com.example.ui.theme.PhantomSurface
import com.example.ui.theme.PhantomTextMuted
import com.example.ui.theme.PhantomTextPrimary
import com.example.ui.theme.PhantomTextSecondary

@Composable
internal fun PinInputDialog(
    title: String,
    description: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PhantomSurface,
        title = { Text(title, color = PhantomTextPrimary) },
        text = {
            Column {
                Text(description, style = MaterialTheme.typography.bodySmall, color = PhantomTextSecondary)
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = pin,
                    onValueChange = { next ->
                        if (next.length <= 6 && next.all { it.isDigit() }) pin = next
                    },
                    label = { Text("4–6 digits") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PhantomCyan,
                        unfocusedBorderColor = PhantomBorder,
                        focusedTextColor = PhantomTextPrimary,
                        unfocusedTextColor = PhantomTextPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("dialog_pin_input"),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = PhantomTextSecondary) }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(pin) },
                enabled = pin.length in 4..6,
                colors = ButtonDefaults.buttonColors(containerColor = PhantomCyan, contentColor = PhantomBg),
                modifier = Modifier.testTag("dialog_pin_save_btn"),
            ) {
                Text("Save")
            }
        },
    )
}

@Composable
internal fun PassphraseDialog(
    title: String,
    description: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var passphrase by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PhantomSurface,
        title = { Text(title, color = PhantomTextPrimary) },
        text = {
            Column {
                Text(description, style = MaterialTheme.typography.bodySmall, color = PhantomTextSecondary)
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = { Text("Password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PhantomCyan,
                        unfocusedBorderColor = PhantomBorder,
                        focusedTextColor = PhantomTextPrimary,
                        unfocusedTextColor = PhantomTextPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("dialog_passphrase_input"),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = PhantomTextSecondary) }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(passphrase) },
                enabled = passphrase.length >= 4,
                colors = ButtonDefaults.buttonColors(containerColor = PhantomCyan, contentColor = PhantomBg),
                modifier = Modifier.testTag("dialog_passphrase_confirm_btn"),
            ) {
                Text(confirmLabel)
            }
        },
    )
}

@Composable
internal fun SecretCodeDialog(
    currentCode: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var code by remember { mutableStateOf(currentCode) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PhantomSurface,
        title = { Text("Secret Vault Code", color = PhantomTextPrimary) },
        text = {
            Column {
                Text(
                    "Type this code in the Search Bar to quietly open your PIN pad.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PhantomTextSecondary,
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    singleLine = true,
                    label = { Text("Example: #786#") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PhantomCyan,
                        unfocusedBorderColor = PhantomBorder,
                        focusedTextColor = PhantomTextPrimary,
                        unfocusedTextColor = PhantomTextPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("dialog_secret_code_input"),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = PhantomTextSecondary) }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(code) },
                enabled = code.trim().length >= 3,
                colors = ButtonDefaults.buttonColors(containerColor = PhantomCyan, contentColor = PhantomBg),
            ) {
                Text("Save")
            }
        },
    )
}

@Composable
internal fun RepoSlugDialog(
    currentSlug: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var slug by remember { mutableStateOf(currentSlug) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PhantomSurface,
        title = { Text("Update Source (GitHub)", color = PhantomTextPrimary) },
        text = {
            Column {
                Text(
                    "Change only if you moved PhantomLauncher to a different GitHub repo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PhantomTextSecondary,
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = slug,
                    onValueChange = { slug = it },
                    singleLine = true,
                    label = { Text("owner/repo") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PhantomCyan,
                        unfocusedBorderColor = PhantomBorder,
                        focusedTextColor = PhantomTextPrimary,
                        unfocusedTextColor = PhantomTextPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("dialog_repo_slug_input"),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = PhantomTextSecondary) }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(slug) },
                enabled = slug.contains("/") && slug.trim().length >= 5,
                colors = ButtonDefaults.buttonColors(containerColor = PhantomCyan, contentColor = PhantomBg),
            ) {
                Text("Save")
            }
        },
    )
}

@Composable
internal fun RelockTimerDialog(
    selected: RelockTimer,
    onSelect: (RelockTimer) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PhantomSurface,
        title = { Text("Re-Lock Timer", color = PhantomTextPrimary) },
        text = {
            Column {
                RelockTimer.entries.forEach { timer ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(timer) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = timer == selected,
                            onClick = { onSelect(timer) },
                            colors = RadioButtonDefaults.colors(selectedColor = PhantomCyan),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(timer.label, color = PhantomTextPrimary)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = PhantomCyan) }
        },
    )
}

@Composable
internal fun NotificationModeDialog(
    selected: NotificationCloakMode,
    onSelect: (NotificationCloakMode) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PhantomSurface,
        title = { Text("How to Hide Alerts", color = PhantomTextPrimary) },
        text = {
            Column {
                NotificationCloakMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(mode) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = mode == selected,
                            onClick = { onSelect(mode) },
                            colors = RadioButtonDefaults.colors(selectedColor = PhantomCyan),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(mode.label, color = PhantomTextPrimary)
                            Text(
                                text = if (mode == NotificationCloakMode.SILENT) {
                                    "Removes the alert with zero popup"
                                } else {
                                    "Replaces it with 'Background sync complete'"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = PhantomTextMuted,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = PhantomCyan) }
        },
    )
}

@Composable
internal fun GesturePickerDialog(
    title: String,
    currentAction: GestureAction,
    currentPackage: String?,
    allApps: List<AppEntry>,
    iconCache: IconCacheManager,
    onDismiss: () -> Unit,
    onConfirm: (GestureAction, String?) -> Unit,
) {
    var selectedAction by remember { mutableStateOf(currentAction) }
    var selectedPkg by remember { mutableStateOf(currentPackage) }
    var pickingApp by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PhantomSurface,
        title = { Text(if (pickingApp) "Pick App (Hidden included)" else title, color = PhantomTextPrimary) },
        text = {
            if (pickingApp) {
                LazyColumn(modifier = Modifier.fillMaxWidth().height(320.dp)) {
                    items(
                        items = allApps,
                        key = { it.packageName },
                        contentType = { "gesture_app_row" },
                    ) { entry ->
                        val disguise = remember(entry.disguiseIconKey) { DisguiseIcon.fromKey(entry.disguiseIconKey) }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedPkg = entry.packageName
                                    selectedAction = GestureAction.LAUNCH_APP
                                    pickingApp = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (disguise != null) {
                                DisguiseIconBadge(disguise = disguise, size = 38.dp)
                            } else {
                                AppCachedIcon(
                                    packageName = entry.packageName,
                                    customIconPath = entry.customIconPath,
                                    label = entry.displayLabel,
                                    iconVersion = entry.iconVersion,
                                    iconCache = iconCache,
                                    size = 38.dp,
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (entry.isHidden) "${entry.displayLabel} (Hidden)" else entry.displayLabel,
                                    color = if (entry.isHidden) PhantomCyan else PhantomTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = entry.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PhantomTextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            RadioButton(
                                selected = selectedPkg == entry.packageName,
                                onClick = {
                                    selectedPkg = entry.packageName
                                    selectedAction = GestureAction.LAUNCH_APP
                                    pickingApp = false
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = PhantomCyan),
                            )
                        }
                    }
                }
            } else {
                Column {
                    GestureAction.entries.forEach { action ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedAction = action
                                    if (action == GestureAction.LAUNCH_APP) pickingApp = true
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = selectedAction == action,
                                onClick = {
                                    selectedAction = action
                                    if (action == GestureAction.LAUNCH_APP) pickingApp = true
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = PhantomCyan),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(action.label, color = PhantomTextPrimary)
                                if (action == GestureAction.LAUNCH_APP && !selectedPkg.isNullOrBlank()) {
                                    val label = allApps.firstOrNull { it.packageName == selectedPkg }?.displayLabel ?: selectedPkg
                                    Text("Chosen: $label", style = MaterialTheme.typography.labelSmall, color = PhantomCyan)
                                }
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = { if (pickingApp) pickingApp = false else onDismiss() }) {
                Text(if (pickingApp) "Back" else "Cancel", color = PhantomTextSecondary)
            }
        },
        confirmButton = {
            if (!pickingApp) {
                Button(
                    onClick = { onConfirm(selectedAction, if (selectedAction == GestureAction.LAUNCH_APP) selectedPkg else null) },
                    colors = ButtonDefaults.buttonColors(containerColor = PhantomCyan, contentColor = PhantomBg),
                ) {
                    Text("Save")
                }
            }
        },
    )
}

@Composable
internal fun LockedAppsPickerDialog(
    apps: List<AppEntry>,
    iconCache: IconCacheManager,
    onToggleLock: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PhantomSurface,
        title = { Text("Pick Locked Apps", color = PhantomTextPrimary) },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp),
            ) {
                items(
                    items = apps,
                    key = { it.packageName },
                    contentType = { "locked_app_row" },
                ) { entry ->
                    val disguise = remember(entry.disguiseIconKey) { DisguiseIcon.fromKey(entry.disguiseIconKey) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleLock(entry.packageName) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (disguise != null) {
                            DisguiseIconBadge(disguise = disguise, size = 38.dp)
                        } else {
                            AppCachedIcon(
                                packageName = entry.packageName,
                                customIconPath = entry.customIconPath,
                                label = entry.displayLabel,
                                iconVersion = entry.iconVersion,
                                iconCache = iconCache,
                                size = 38.dp,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.displayLabel,
                                color = PhantomTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = entry.packageName,
                                style = MaterialTheme.typography.labelSmall,
                                color = PhantomTextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Checkbox(
                            checked = entry.isLocked,
                            onCheckedChange = { onToggleLock(entry.packageName) },
                            colors = CheckboxDefaults.colors(
                                checkedColor = PhantomCyan,
                                checkmarkColor = PhantomBg,
                            ),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done", color = PhantomCyan) }
        },
    )
}
