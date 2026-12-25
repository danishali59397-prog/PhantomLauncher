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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.example.ui.theme.LocalIsUltraMode
import com.example.ui.theme.LocalPhantomPalette
import com.example.ui.theme.phantomMinimalCard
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
    val isUltra = LocalIsUltraMode.current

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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg),
    ) {
        // Subtle Aether-Noir ambient top horizon glow (zero live blur cost on Lite 4GB)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            palette.accent.copy(alpha = if (isUltra) 0.13f else 0.08f),
                            palette.bg.copy(alpha = 0f),
                        ),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 10.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(palette.accent, palette.accent.copy(alpha = 0.25f)),
                            ),
                        ),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "All Apps",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "${filteredApps.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.accent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(palette.accentDim.copy(alpha = 0.85f))
                        .border(0.6.dp, palette.accent.copy(alpha = 0.26f), RoundedCornerShape(99.dp))
                        .padding(horizontal = 9.dp, vertical = 2.dp),
                )
                Spacer(modifier = Modifier.weight(1f))
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_drawer_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Back to home",
                        tint = palette.textSecondary,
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

        Spacer(modifier = Modifier.height(2.dp))

        Box(modifier = Modifier.fillMaxSize()) {
            if (filteredApps.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    if (query.isNotBlank()) {
                        Text(
                            text = "No apps match \"$query\"",
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.textMuted,
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            com.example.ui.components.PhantomPrismLoader(size = 42.dp)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Syncing library…",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textMuted,
                            )
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(columns),
                    contentPadding = PaddingValues(start = 12.dp, end = 24.dp, top = 12.dp, bottom = 28.dp),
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
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                                    .phantomMinimalCard(RoundedCornerShape(22.dp), palette, isUltra)
                                    .testTag("frequent_apps_row"),
                            ) {
                                // Top specular accent notch
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .width(34.dp)
                                        .height(2.dp)
                                        .clip(RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    Color.Transparent,
                                                    palette.accent.copy(alpha = if (isUltra) 0.72f else 0.48f),
                                                    Color.Transparent,
                                                ),
                                            ),
                                        ),
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 12.dp),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 6.dp, bottom = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "FREQUENT",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.accent,
                                            letterSpacing = 1.4.sp,
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(0.5.dp)
                                                .background(
                                                    Brush.horizontalGradient(
                                                        listOf(
                                                            palette.accent.copy(alpha = 0.28f),
                                                            Color.Transparent,
                                                        ),
                                                    ),
                                                ),
                                        )
                                    }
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
                        }
                        item(
                            key = "frequent_divider",
                            span = { GridItemSpan(maxLineSpan) },
                            contentType = "divider",
                        ) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = Color.White.copy(alpha = 0.06f),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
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

                // Subtle top gradient fade so scrolling icons blend cleanly beneath the search bar
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(18.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(palette.bg, Color.Transparent),
                            ),
                        ),
                )

                // Subtle bottom gradient fade so icons melt smoothly above the gesture bar
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(22.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, palette.bg.copy(alpha = 0.88f)),
                            ),
                        ),
                )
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
                        .background(palette.surface.copy(alpha = 0.58f))
                        .border(0.6.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(99.dp))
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
}
