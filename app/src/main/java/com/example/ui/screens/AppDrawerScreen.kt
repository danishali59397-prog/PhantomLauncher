package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
import com.example.ui.components.PhantomPrismLoader
import com.example.ui.components.QuickSearchBar
import com.example.ui.theme.LocalIsUltraMode
import com.example.ui.theme.LocalPhantomPalette
import com.example.ui.theme.phantomBubbleGlass
import kotlinx.coroutines.launch

/**
 * Elevated Aether-Noir Floating Bubble App Drawer (v5.4.0):
 *  - Cohesive atmospheric top & bottom glow washes (zero GPU blur cost on Lite 4GB)
 *  - Floating glass header capsule with live count badge
 *  - Sculpted Frequent Apps floating bubble tray with specular accent notch
 *  - Compact 16.dp right-edge A–Z fast scroller with haptic ticks & spring-animated Bubble Letter popup
 *  - Scroll-to-top mini-bubble pill (48.dp touch target) when scrolled down
 *  - Smooth animateItem() filtering transitions
 */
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
    val haptics = LocalHapticFeedback.current

    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var activeLetter by remember { mutableStateOf<String?>(null) }

    val showScrollTop by remember {
        derivedStateOf { gridState.firstVisibleItemIndex >= 4 }
    }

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

    val tileIconDp = (iconSize.dpValue - if (columns == 5) 5 else 3).coerceAtLeast(38).dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg),
    ) {
        // Dual ambient aura glow washes matching HomeScreen (zero live blur cost on Lite 4GB)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            palette.accent.copy(alpha = if (isUltra) 0.16f else 0.09f),
                            palette.bg.copy(alpha = 0f),
                        ),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(140.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            palette.bg.copy(alpha = 0f),
                            palette.accent.copy(alpha = if (isUltra) 0.07f else 0.03f),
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
            // Floating Bubble Library Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .phantomBubbleGlass(
                        shape = RoundedCornerShape(24.dp),
                        palette = palette,
                        isUltra = isUltra,
                    )
                    .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(18.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(palette.accentBright, palette.accent.copy(alpha = 0.25f)),
                            ),
                        ),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Library",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "${filteredApps.size}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                    color = palette.accent,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.accentDim.copy(alpha = 0.88f))
                        .border(0.6.dp, palette.accent.copy(alpha = 0.30f), CircleShape)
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
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            )

            Spacer(modifier = Modifier.height(2.dp))

            Box(modifier = Modifier.fillMaxSize()) {
                if (filteredApps.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (query.isNotBlank()) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "No apps match \"$query\"",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary.copy(alpha = 0.82f),
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Try a shorter name, math, or a command",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted,
                                )
                            }
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                PhantomPrismLoader(size = 44.dp)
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
                        contentPadding = PaddingValues(start = 12.dp, end = 24.dp, top = 12.dp, bottom = 36.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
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
                                        .phantomBubbleGlass(
                                            shape = RoundedCornerShape(26.dp),
                                            palette = palette,
                                            isUltra = isUltra,
                                        )
                                        .testTag("frequent_apps_row"),
                                ) {
                                    // Top specular accent notch
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .width(42.dp)
                                            .height(2.dp)
                                            .clip(RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(
                                                        Color.Transparent,
                                                        palette.accentBright.copy(alpha = if (isUltra) 0.78f else 0.52f),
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
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    letterSpacing = 1.5.sp,
                                                ),
                                                color = palette.accent,
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(0.6.dp)
                                                    .background(
                                                        Brush.horizontalGradient(
                                                            listOf(
                                                                palette.accent.copy(alpha = 0.32f),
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
                                                    iconSize = 42.dp,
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
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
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
                                modifier = Modifier.animateItem(
                                    fadeInSpec = tween(140),
                                    fadeOutSpec = tween(100),
                                    placementSpec = spring(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow,
                                    ),
                                ),
                            )
                        }
                    }

                    // Top & bottom gradient melts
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
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(26.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, palette.bg.copy(alpha = 0.90f)),
                                ),
                            ),
                    )
                }

                // Compact, sleek right-edge A–Z Fast Scroll Bar
                if (alphabet.size > 1 && query.isEmpty()) {
                    var trackHeightPx by remember { mutableIntStateOf(1) }
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(16.dp)
                            .padding(end = 2.dp)
                            .clip(CircleShape)
                            .background(palette.surface.copy(alpha = 0.62f))
                            .border(0.6.dp, Color.White.copy(alpha = 0.10f), CircleShape)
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
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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
                            val isActive = activeLetter == letter
                            val letterScale by animateFloatAsState(
                                targetValue = if (isActive) 1.3f else 1f,
                                animationSpec = spring(stiffness = Spring.StiffnessHigh),
                                label = "az_letter_scale",
                            )
                            Text(
                                text = letter,
                                fontSize = 8.5.sp,
                                lineHeight = 10.sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                color = if (isActive) palette.accentBright else palette.textMuted,
                                modifier = Modifier.graphicsLayer {
                                    scaleX = letterScale
                                    scaleY = letterScale
                                },
                            )
                        }
                    }
                }

                // Spring-animated floating Bubble Letter Indicator when scrubbing A–Z
                androidx.compose.animation.AnimatedVisibility(
                    visible = activeLetter != null,
                    enter = fadeIn(tween(90)) + scaleIn(
                        initialScale = 0.65f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                    ),
                    exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.72f),
                    modifier = Modifier.align(Alignment.Center),
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .phantomBubbleGlass(
                                shape = CircleShape,
                                palette = palette,
                                isUltra = isUltra,
                                tintAccent = true,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = activeLetter.orEmpty(),
                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.accentBright,
                        )
                    }
                }

                // Sleek floating Scroll-to-Top mini bubble (48.dp touch target)
                androidx.compose.animation.AnimatedVisibility(
                    visible = showScrollTop && activeLetter == null,
                    enter = fadeIn(tween(160)) + scaleIn(
                        initialScale = 0.75f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    ),
                    exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.75f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 26.dp, bottom = 14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .phantomBubbleGlass(
                                shape = CircleShape,
                                palette = palette,
                                isUltra = isUltra,
                                tintAccent = true,
                            )
                            .clickable {
                                scope.launch { gridState.animateScrollToItem(0) }
                            }
                            .testTag("drawer_scroll_top_btn"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = "Scroll to top",
                            tint = palette.accentBright,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}
