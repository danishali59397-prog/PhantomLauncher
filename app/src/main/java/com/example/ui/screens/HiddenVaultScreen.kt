package com.example.ui.screens

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.os.Build
import android.os.PersistableBundle
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppEntry
import com.example.data.DisguiseIcon
import com.example.data.IconCacheManager
import com.example.data.IconShapeOption
import com.example.data.VaultAlertEntry
import com.example.data.VaultNote
import com.example.ui.components.AppTile
import com.example.ui.components.DisguiseIconBadge
import com.example.ui.theme.LocalIsUltraMode
import com.example.ui.theme.LocalPhantomPalette
import com.example.ui.theme.PhantomCrimson
import com.example.ui.theme.phantomBubbleGlass
import com.example.ui.theme.phantomMinimalCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Theme-aware Aether-Noir Real Hidden Vault (v5.4.0):
 *  - Dynamically adopts the active luxury theme palette & Lite/Ultra mode
 *  - Floating bubble glass header & pill tab switcher
 *  - Smooth AnimatedContent crossfade between Apps, Notes, and Alerts
 */
@Composable
fun RealVaultScreen(
    hiddenApps: List<AppEntry>,
    notes: List<VaultNote>,
    vaultAlerts: List<VaultAlertEntry>,
    iconShape: IconShapeOption,
    iconCache: IconCacheManager,
    onLaunchApp: (String) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onSaveNote: (existingId: String?, title: String, content: String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onClearAlerts: () -> Unit,
    onNotify: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onClose() }
    val palette = LocalPhantomPalette.current
    val isUltra = LocalIsUltraMode.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var editingNote by remember { mutableStateOf<VaultNote?>(null) }
    var isCreatingNote by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg),
    ) {
        // Subtle ambient top horizon wash
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            palette.accent.copy(alpha = if (isUltra) 0.16f else 0.09f),
                            palette.bg.copy(alpha = 0f),
                        ),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 18.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 14.dp)
                    .phantomBubbleGlass(RoundedCornerShape(24.dp), palette, isUltra)
                    .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(palette.accentDim)
                        .border(0.8.dp, palette.accent.copy(alpha = 0.42f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = palette.accentBright,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Private Space",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary,
                    )
                    Text(
                        text = when (selectedTab) {
                            0 -> "${hiddenApps.size} hidden apps  ·  Long-press to manage"
                            1 -> "${notes.size} private locked notes"
                            else -> "${vaultAlerts.size} saved private alerts"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_real_vault_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Lock and close",
                        tint = palette.textSecondary,
                    )
                }
            }

            VaultTabSwitcher(
                tabs = listOf("Apps", "Notes", "Alerts"),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
            )

            Spacer(modifier = Modifier.height(14.dp))

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    (fadeIn(tween(180)) + scaleIn(
                        initialScale = 0.97f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    )) togetherWith fadeOut(tween(110))
                },
                label = "real_vault_tabs",
                modifier = Modifier.weight(1f),
            ) { tab ->
                when (tab) {
                    0 -> {
                        if (hiddenApps.isEmpty()) {
                            EmptyVaultPlaceholder(
                                icon = Icons.Rounded.VisibilityOff,
                                title = "No hidden apps yet",
                                subtitle = "Manage hidden apps inside Phantom Control → Apps & Stealth.",
                            )
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(4),
                                contentPadding = PaddingValues(vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("real_vault_grid"),
                            ) {
                                items(
                                    items = hiddenApps,
                                    key = { it.packageName },
                                    contentType = { "app_tile" },
                                ) { appEntry ->
                                    AppTile(
                                        entry = appEntry,
                                        iconCache = iconCache,
                                        onLaunch = onLaunchApp,
                                        onLongPress = onLongPressApp,
                                        iconSize = 48.dp,
                                        iconShape = iconShape,
                                    )
                                }
                            }
                        }
                    }
                    1 -> {
                        SecretNotesList(
                            notes = notes,
                            emptyTitle = "No secret notes yet",
                            emptySubtitle = "Tap + to save a locked private note on your phone.",
                            markClipboardSensitive = true,
                            onNoteClick = { editingNote = it },
                            onCopyMessage = onNotify,
                            onDeleteNote = onDeleteNote,
                        )
                    }
                    else -> {
                        VaultAlertsList(
                            alerts = vaultAlerts,
                            onClearAll = onClearAlerts,
                        )
                    }
                }
            }
        }

        if (selectedTab == 1) {
            FloatingActionButton(
                onClick = { isCreatingNote = true },
                containerColor = palette.accent,
                contentColor = palette.bg,
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(20.dp)
                    .testTag("add_real_note_fab"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "New encrypted note")
            }
        }
    }

    if (isCreatingNote || editingNote != null) {
        val current = editingNote
        NoteEditorDialog(
            dialogTitle = if (current == null) "New Encrypted Note" else "Edit Encrypted Note",
            initialTitle = current?.title.orEmpty(),
            initialContent = current?.content.orEmpty(),
            onDismiss = {
                isCreatingNote = false
                editingNote = null
            },
            onSave = { title, content ->
                onSaveNote(current?.id, title, content)
                isCreatingNote = false
                editingNote = null
            },
        )
    }
}

/**
 * Decoy Vault: opened with Decoy PIN. Shows believable harmless Utilities + editable everyday notes.
 */
@Composable
fun DecoyVaultScreen(
    allApps: List<AppEntry>,
    decoyNotes: List<VaultNote>,
    onLaunchApp: (String) -> Unit,
    onSaveDecoyNote: (existingId: String?, title: String, content: String) -> Unit,
    onDeleteDecoyNote: (String) -> Unit,
    onNotify: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onClose() }
    val palette = LocalPhantomPalette.current
    val isUltra = LocalIsUltraMode.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var editingNote by remember { mutableStateOf<VaultNote?>(null) }
    var isCreatingNote by remember { mutableStateOf(false) }

    val calcPkg = allApps.firstOrNull {
        it.originalLabel.contains("calc", ignoreCase = true) ||
            it.packageName.contains("calc", ignoreCase = true)
    }?.packageName
    val clockPkg = allApps.firstOrNull {
        it.originalLabel.contains("clock", ignoreCase = true) ||
            it.packageName.contains("clock", ignoreCase = true) ||
            it.packageName.contains("deskclock", ignoreCase = true)
    }?.packageName

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            palette.accent.copy(alpha = if (isUltra) 0.12f else 0.06f),
                            palette.bg.copy(alpha = 0f),
                        ),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 18.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 14.dp)
                    .phantomBubbleGlass(RoundedCornerShape(24.dp), palette, isUltra)
                    .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Utilities",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary,
                    )
                    Text(
                        text = when (selectedTab) {
                            0 -> "2 tools"
                            1 -> "${decoyNotes.size} notes"
                            else -> "0 alerts"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_decoy_vault_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = palette.textSecondary,
                    )
                }
            }

            VaultTabSwitcher(
                tabs = listOf("Apps", "Notes", "Alerts"),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
            )

            Spacer(modifier = Modifier.height(14.dp))

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    (fadeIn(tween(180)) + scaleIn(
                        initialScale = 0.97f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    )) togetherWith fadeOut(tween(110))
                },
                label = "decoy_vault_tabs",
                modifier = Modifier.weight(1f),
            ) { tab ->
                when (tab) {
                    0 -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .phantomBubbleGlass(RoundedCornerShape(26.dp), palette, isUltra)
                                .padding(vertical = 22.dp, horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { calcPkg?.let(onLaunchApp) }
                                    .padding(10.dp),
                            ) {
                                DisguiseIconBadge(disguise = DisguiseIcon.CALCULATOR, size = 56.dp)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Calculator", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { clockPkg?.let(onLaunchApp) }
                                    .padding(10.dp),
                            ) {
                                DisguiseIconBadge(disguise = DisguiseIcon.CLOCK, size = 56.dp)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Clock", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                            }
                        }
                    }
                    1 -> {
                        SecretNotesList(
                            notes = decoyNotes,
                            emptyTitle = "No notes",
                            emptySubtitle = "Tap + to jot down a quick note.",
                            markClipboardSensitive = false,
                            onNoteClick = { editingNote = it },
                            onCopyMessage = onNotify,
                            onDeleteNote = onDeleteDecoyNote,
                        )
                    }
                    else -> {
                        EmptyVaultPlaceholder(
                            icon = Icons.Rounded.NotificationsOff,
                            title = "No alerts",
                            subtitle = "No recent system messages.",
                        )
                    }
                }
            }
        }

        if (selectedTab == 1) {
            FloatingActionButton(
                onClick = { isCreatingNote = true },
                containerColor = palette.accent,
                contentColor = palette.bg,
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(20.dp)
                    .testTag("add_decoy_note_fab"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "New note")
            }
        }
    }

    if (isCreatingNote || editingNote != null) {
        val current = editingNote
        NoteEditorDialog(
            dialogTitle = if (current == null) "New Note" else "Edit Note",
            initialTitle = current?.title.orEmpty(),
            initialContent = current?.content.orEmpty(),
            onDismiss = {
                isCreatingNote = false
                editingNote = null
            },
            onSave = { title, content ->
                onSaveDecoyNote(current?.id, title, content)
                isCreatingNote = false
                editingNote = null
            },
        )
    }
}

@Composable
private fun VaultTabSwitcher(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    val palette = LocalPhantomPalette.current
    val isUltra = LocalIsUltraMode.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .phantomMinimalCard(CircleShape, palette, isUltra)
            .padding(4.dp),
    ) {
        tabs.forEachIndexed { idx, label ->
            val selected = selectedIndex == idx
            val bgColor by animateColorAsState(
                targetValue = if (selected) palette.accentDim else Color.Transparent,
                animationSpec = tween(180),
                label = "vault_tab_bg_$idx",
            )
            val txtColor by animateColorAsState(
                targetValue = if (selected) palette.accentBright else palette.textSecondary,
                animationSpec = tween(180),
                label = "vault_tab_txt_$idx",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(CircleShape)
                    .background(bgColor)
                    .border(
                        width = if (selected) 0.75.dp else 0.dp,
                        color = if (selected) palette.accent.copy(alpha = 0.48f) else Color.Transparent,
                        shape = CircleShape,
                    )
                    .clickable { onSelect(idx) }
                    .testTag("vault_tab_$idx"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = txtColor,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun VaultAlertsList(
    alerts: List<VaultAlertEntry>,
    onClearAll: () -> Unit,
) {
    val palette = LocalPhantomPalette.current
    val isUltra = LocalIsUltraMode.current
    if (alerts.isEmpty()) {
        EmptyVaultPlaceholder(
            icon = Icons.Rounded.NotificationsOff,
            title = "No hidden alerts yet",
            subtitle = "Turn on 'Hide Notifications' in Phantom Control to catch alerts from hidden, locked, or guest-shielded apps.",
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Latest ${alerts.size} of 50 max",
                style = MaterialTheme.typography.labelMedium,
                color = palette.textMuted,
            )
            TextButton(
                onClick = onClearAll,
                modifier = Modifier.testTag("clear_vault_alerts_btn"),
            ) {
                Text("Clear All", color = PhantomCrimson)
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("vault_alerts_list"),
        ) {
            items(items = alerts, key = { it.id }) { alert ->
                val timestamp = remember(alert.timestampMillis) {
                    SimpleDateFormat("MMM d • HH:mm", Locale.getDefault())
                        .format(Date(alert.timestampMillis))
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .phantomBubbleGlass(RoundedCornerShape(20.dp), palette, isUltra)
                        .padding(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = alert.appName,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = timestamp,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted,
                        )
                    }
                    if (alert.title.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = alert.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (alert.text.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = alert.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SecretNotesList(
    notes: List<VaultNote>,
    emptyTitle: String,
    emptySubtitle: String,
    markClipboardSensitive: Boolean,
    onNoteClick: (VaultNote) -> Unit,
    onCopyMessage: (String) -> Unit,
    onDeleteNote: (String) -> Unit,
) {
    val context = LocalContext.current
    val palette = LocalPhantomPalette.current
    val isUltra = LocalIsUltraMode.current
    if (notes.isEmpty()) {
        EmptyVaultPlaceholder(
            icon = Icons.Rounded.Description,
            title = emptyTitle,
            subtitle = emptySubtitle,
        )
    } else {
        LazyColumn(
            contentPadding = PaddingValues(top = 4.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("vault_notes_list"),
        ) {
            items(items = notes, key = { it.id }) { note ->
                val timestamp = remember(note.updatedAtMillis) {
                    SimpleDateFormat("MMM d • HH:mm", Locale.getDefault())
                        .format(Date(note.updatedAtMillis))
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .phantomBubbleGlass(RoundedCornerShape(20.dp), palette, isUltra)
                        .clickable { onNoteClick(note) }
                        .padding(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = note.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = timestamp,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textMuted,
                            )
                        }
                        IconButton(
                            onClick = {
                                val cm = context.getSystemService(ClipboardManager::class.java)
                                val clip = ClipData.newPlainText("Note", note.content)
                                if (markClipboardSensitive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    clip.description.extras = PersistableBundle().apply {
                                        putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                                    }
                                }
                                cm?.setPrimaryClip(clip)
                                if (markClipboardSensitive) {
                                    (context.applicationContext as? com.example.PhantomApp)
                                        ?.container?.clipboardGuard?.notifyCopiedSensitive(fallbackSeconds = 60)
                                    onCopyMessage("Copied • auto-clears soon")
                                } else {
                                    onCopyMessage("Copied to clipboard")
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy note",
                                tint = palette.accent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = { onDeleteNote(note.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete note",
                                tint = PhantomCrimson,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    if (note.content.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = note.content,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyVaultPlaceholder(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    val palette = LocalPhantomPalette.current
    val isUltra = LocalIsUltraMode.current
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 24.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .phantomBubbleGlass(CircleShape, palette, isUltra, tintAccent = true),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.accentBright.copy(alpha = 0.85f),
                    modifier = Modifier.size(30.dp),
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun NoteEditorDialog(
    dialogTitle: String,
    initialTitle: String,
    initialContent: String,
    onDismiss: () -> Unit,
    onSave: (title: String, content: String) -> Unit,
) {
    val palette = LocalPhantomPalette.current
    var title by remember { mutableStateOf(initialTitle) }
    var content by remember { mutableStateOf(initialContent) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        shape = RoundedCornerShape(26.dp),
        title = { Text(dialogTitle, color = palette.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.border,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("note_title_input"),
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Content") },
                    minLines = 5,
                    maxLines = 10,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.border,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("note_content_input"),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = palette.textSecondary) }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, content) },
                enabled = title.isNotBlank() || content.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.bg,
                ),
                modifier = Modifier.testTag("note_save_btn"),
            ) {
                Text("Save")
            }
        },
    )
}
