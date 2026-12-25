package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppEntry
import com.example.data.CommandResult
import com.example.data.IconCacheManager
import com.example.data.IconShapeOption
import com.example.data.IconSizeOption
import com.example.data.IconStyleOption
import com.example.data.SmartMathParser
import com.example.ui.components.AppTile
import com.example.ui.components.QuickSearchBar
import com.example.ui.theme.LocalPhantomPalette
import com.example.ui.theme.PhantomBg
import com.example.ui.theme.PhantomBorder
import com.example.ui.theme.PhantomBorderSubtle
import com.example.ui.theme.PhantomCyan
import com.example.ui.theme.PhantomCyanDim
import com.example.ui.theme.PhantomSurface
import com.example.ui.theme.PhantomTextMuted
import com.example.ui.theme.PhantomTextPrimary
import com.example.ui.theme.PhantomTextSecondary
import kotlinx.coroutines.launch

@Composable
fun AppDrawerScreen(
    apps: List<AppEntry>,
    frequentApps: List<AppEntry>,
    showFrequentRow: Boolean,
    gridColumns: Int,
    iconShape: IconShapeOption,
    iconSize: IconSizeOption,
    iconStyle: IconStyleOption = IconStyleOption.ORIGINAL,
    secretCode: String,
    iconCache: IconCacheManager,
    onLaunchApp: (String) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onClose: () -> Unit,
    onSecretCodeEntered: () -> Unit,
    smartCommandBarEnabled: Boolean = true,
    onCommandAction: (CommandResult.QuickAction) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    BackHandler { onClose() }
    val palette = LocalPhantomPalette.current

    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var activeLetter by remember { mutableStateOf<String?>(null) }

    val filteredApps by remember(apps, query) {
        derivedStateOf {
            val q = query.trim()
            if (q.isEmpty()) apps
            else apps.filter { SmartMathParser.matchesAppQuery(it.displayLabel, q) }
        }
    }

    val columns = gridColumns.coerceIn(4, 5)
    val shouldShowFrequent = showFrequentRow && query.isEmpty() && frequentApps.isNotEmpty()
    val frequentHeaderOffset = if (shouldShowFrequent) 2 else 0

    val letterIndexMap by remember(filteredApps, frequentHeaderOffset) {
        derivedStateOf {
            buildMap<String, Int> {
                filteredApps.forEachIndexed { index, entry ->
                    if (!containsKey(entry.sortLetter)) {
                        put(entry.sortLetter, index + frequentHeaderOffset)
                    }
                }
            }
        }
    }

    val alphabet = remember(letterIndexMap) {
        val base = listOf("#") + ('A'..'Z').map { it.toString() }
        base.filter { letterIndexMap.containsKey(it) }
    }

    val tileIconDp = (iconSize.dpValue - if (columns == 5) 4 else 2).coerceAtLeast(40).dp

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
            .widthIn(max = 680.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "All Apps",
                style = MaterialTheme.typography.titleLarge,
                color = PhantomTextPrimary,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${filteredApps.size}",
                style = MaterialTheme.typography.labelMedium,
                color = PhantomCyan,
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(PhantomCyanDim)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
            Spacer(modifier = Modifier.weight(1f))
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("close_drawer_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Back to home",
                    tint = PhantomTextSecondary,
                )
            }
        }

        QuickSearchBar(
            secretCode = secretCode,
            placeholder = "Search apps, math, or commands…",
            smartEnabled = smartCommandBarEnabled,
            onQueryChange = { query = it },
            onSecretCodeEntered = {
                query = ""
                onSecretCodeEntered()
            },
            onCommandAction = onCommandAction,
            onSearchAction = {
                filteredApps.firstOrNull()?.let { onLaunchApp(it.packageName) }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
        )

        Spacer(modifier = Modifier.height(6.dp))

        Box(modifier = Modifier.fillMaxSize()) {
            if (filteredApps.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (query.isNotBlank()) "No apps match \"$query\"" else "Loading apps…",
                        style = MaterialTheme.typography.bodyLarge,
                        color = PhantomTextMuted,
                    )
                }
            } else {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(columns),
                    contentPadding = PaddingValues(start = 12.dp, end = 24.dp, top = 6.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("app_drawer_grid"),
                ) {
                    if (shouldShowFrequent) {
                        item(
                            key = "frequent_header_block",
                            span = { GridItemSpan(maxLineSpan) },
                            contentType = "frequent_header",
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(PhantomSurface)
                                    .border(1.dp, PhantomBorderSubtle, RoundedCornerShape(18.dp))
                                    .padding(horizontal = 8.dp, vertical = 10.dp)
                                    .testTag("frequent_apps_row"),
                            ) {
                                Text(
                                    text = "FREQUENT",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PhantomCyan,
                                    modifier = Modifier.padding(start = 6.dp, bottom = 6.dp),
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                ) {
                                    frequentApps.forEach { freq ->
                                        AppTile(
                                            entry = freq,
                                            iconCache = iconCache,
                                            onLaunch = onLaunchApp,
                                            onLongPress = onLongPressApp,
                                            showLabel = true,
                                            iconSize = 44.dp,
                                            iconShape = iconShape,
                                            iconStyle = iconStyle,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }
                        item(
                            key = "frequent_divider",
                            span = { GridItemSpan(maxLineSpan) },
                            contentType = "divider",
                        ) {
                            HorizontalDivider(
                                color = PhantomBorderSubtle,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    items(
                        items = filteredApps,
                        key = { it.packageName },
                        contentType = { "app_tile" },
                    ) { appEntry ->
                        AppTile(
                            entry = appEntry,
                            iconCache = iconCache,
                            onLaunch = onLaunchApp,
                            onLongPress = onLongPressApp,
                            showLabel = true,
                            iconSize = tileIconDp,
                            iconShape = iconShape,
                            iconStyle = iconStyle,
                        )
                    }
                }
            }

            // Compact, sleek right-edge A–Z Fast Scroll Bar
            if (alphabet.size > 1 && query.isEmpty()) {
                var trackHeightPx by remember { mutableStateOf(1) }
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(16.dp)
                        .padding(end = 2.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(palette.surface.copy(alpha = 0.70f))
                        .border(0.75.dp, palette.borderSubtle.copy(alpha = 0.7f), RoundedCornerShape(99.dp))
                        .onSizeChanged { trackHeightPx = it.height.coerceAtLeast(1) }
                        .pointerInput(alphabet, letterIndexMap) {
                            detectVerticalDragGestures(
                                onDragEnd = { activeLetter = null },
                                onDragCancel = { activeLetter = null },
                                onVerticalDrag = { change, _ ->
                                    change.consume()
                                    val fraction = (change.position.y / trackHeightPx).coerceIn(0f, 0.999f)
                                    val idx = (fraction * alphabet.size).toInt().coerceIn(0, alphabet.lastIndex)
                                    val letter = alphabet[idx]
                                    if (activeLetter != letter) {
                                        activeLetter = letter
                                        letterIndexMap[letter]?.let { targetIdx ->
                                            scope.launch { gridState.scrollToItem(targetIdx) }
                                        }
                                    }
                                },
                            )
                        }
                        .padding(vertical = 5.dp)
                        .testTag("fast_scroll_bar"),
                    verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    alphabet.forEach { letter ->
                        Text(
                            text = letter,
                            fontSize = 8.5.sp,
                            lineHeight = 10.sp,
                            color = if (activeLetter == letter) palette.accent else palette.textMuted,
                        )
                    }
                }
            }

            activeLetter?.let { letter ->
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(palette.surface.copy(alpha = 0.95f))
                        .border(1.5.dp, palette.accent, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = letter,
                        style = MaterialTheme.typography.headlineLarge,
                        color = palette.accent,
                    )
                }
            }
        }
    }
}
