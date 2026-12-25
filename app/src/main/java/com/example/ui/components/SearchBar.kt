package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.PhantomApp
import com.example.data.CommandActionType
import com.example.data.CommandBarEngine
import com.example.data.CommandResult
import com.example.ui.theme.LocalIsUltraMode
import com.example.ui.theme.LocalPhantomPalette
import com.example.ui.theme.phantomGlassSurface

/**
 * Isolated Smart Command Search Bar (v5.0):
 * - Instant offline math calculator (+, -, *, /, %, parentheses)
 * - Offline unit converter (km/mi/m/ft/cm/in, kg/lb/g/oz, c/f, l/gal, gb/mb/kb)
 * - 1-tap stealth & system shortcuts (lock, flash, blackout, blind, guest, wipe, wifi, bt)
 * - Safe dialer shortcut (ACTION_DIAL, no CALL_PHONE permission)
 * - Secret vault code interception (default #786#)
 * - Keeps its own text state so typing never recomposes Home clock or unselected tiles
 */
@Composable
fun QuickSearchBar(
    secretCode: String,
    placeholder: String = "Search apps, math, or commands…",
    initialQuery: String = "",
    smartEnabled: Boolean = true,
    onQueryChange: (String) -> Unit,
    onSecretCodeEntered: () -> Unit,
    onCommandAction: (CommandResult.QuickAction) -> Unit = {},
    onSearchAction: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val palette = LocalPhantomPalette.current
    val isUltra = LocalIsUltraMode.current
    var query by remember(initialQuery) { mutableStateOf(initialQuery) }
    var copiedBanner by remember { mutableStateOf(false) }
    var isFocused by remember { mutableStateOf(false) }
    val searchIconTint by animateColorAsState(
        targetValue = if (isFocused) palette.accent else palette.textSecondary.copy(alpha = 0.85f),
        animationSpec = tween(durationMillis = 180),
        label = "search_icon_tint",
    )
    val focusBorderColor by animateColorAsState(
        targetValue = if (isFocused) {
            palette.accent.copy(alpha = if (isUltra) 0.58f else 0.42f)
        } else {
            androidx.compose.ui.graphics.Color.Transparent
        },
        animationSpec = tween(durationMillis = 180),
        label = "search_focus_border",
    )

    val commandResult by remember(smartEnabled) {
        derivedStateOf { CommandBarEngine.evaluate(query, smartEnabled = smartEnabled) }
    }

    val shape = RoundedCornerShape(28.dp)

    Column(modifier = modifier) {
        when (val result = commandResult) {
            is CommandResult.MathOrUnit -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.accentDim)
                        .border(1.dp, palette.accent.copy(alpha = 0.48f), RoundedCornerShape(16.dp))
                        .clickable {
                            val cm = context.getSystemService(ClipboardManager::class.java)
                            cm?.setPrimaryClip(ClipData.newPlainText(result.label, result.value))
                            (context.applicationContext as? PhantomApp)
                                ?.container?.clipboardGuard?.notifyCopiedSensitive(fallbackSeconds = 0)
                            copiedBanner = true
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("search_math_result_pill"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (result.isUnitConversion) Icons.Rounded.SwapHoriz else Icons.Rounded.Calculate,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        if (result.isUnitConversion) {
                            Text(
                                text = result.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                            )
                        }
                        Text(
                            text = if (result.isUnitConversion) result.value else "= ${result.value}",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copy answer",
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (copiedBanner) "Copied" else "Copy",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accent,
                    )
                }
            }

            is CommandResult.QuickAction -> {
                val icon = when (result.type) {
                    CommandActionType.LOCK_SCREEN -> Icons.Rounded.Lock
                    CommandActionType.TOGGLE_FLASHLIGHT -> Icons.Rounded.FlashlightOn
                    CommandActionType.BLACKOUT_SCREEN -> Icons.Rounded.DarkMode
                    CommandActionType.PRIVACY_BLIND -> Icons.Rounded.VisibilityOff
                    CommandActionType.TOGGLE_GUEST_SHIELD -> Icons.Rounded.Shield
                    CommandActionType.OPEN_WIFI_SETTINGS -> Icons.Rounded.Wifi
                    CommandActionType.OPEN_BLUETOOTH_SETTINGS -> Icons.Rounded.Bluetooth
                    CommandActionType.WIPE_CLIPBOARD -> Icons.Rounded.CleaningServices
                    CommandActionType.DIAL_NUMBER -> Icons.Rounded.Call
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.accentDim)
                        .border(1.dp, palette.accent.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                        .clickable {
                            query = ""
                            copiedBanner = false
                            onQueryChange("")
                            onCommandAction(result)
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("search_quick_action_pill"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = result.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                        )
                        Text(
                            text = result.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                    Text(
                        text = "RUN",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accent,
                    )
                }
            }

            null -> Unit
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .phantomGlassSurface(
                    shape = shape,
                    palette = palette,
                    isUltra = isUltra,
                    alpha = if (isUltra) 0.56f else 0.78f,
                    borderWidth = 0.65.dp,
                )
                .border(
                    width = if (isFocused) 1.dp else 0.dp,
                    color = focusBorderColor,
                    shape = shape,
                )
                .padding(start = 18.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search",
                tint = searchIconTint,
                modifier = Modifier.size(19.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textMuted,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = { next ->
                        copiedBanner = false
                        if (secretCode.isNotBlank() && next.trim() == secretCode.trim()) {
                            query = ""
                            onQueryChange("")
                            onSecretCodeEntered()
                        } else {
                            query = next
                            onQueryChange(next)
                        }
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.textPrimary),
                    cursorBrush = SolidColor(palette.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (secretCode.isNotBlank() && query.trim() == secretCode.trim()) {
                                query = ""
                                onQueryChange("")
                                onSecretCodeEntered()
                            } else {
                                val cmd = commandResult
                                if (cmd is CommandResult.QuickAction) {
                                    query = ""
                                    onQueryChange("")
                                    onCommandAction(cmd)
                                } else {
                                    onSearchAction(query)
                                }
                            }
                        },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isFocused = it.isFocused }
                        .testTag("quick_search_input"),
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = {
                        query = ""
                        copiedBanner = false
                        onQueryChange("")
                    },
                    modifier = Modifier.testTag("clear_search_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = palette.textMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(0.dp))
    }
}
