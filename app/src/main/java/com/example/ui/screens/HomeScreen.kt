package com.example.ui.screens

import android.os.SystemClock
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.AppEntry
import com.example.data.ClockStyleOption
import com.example.data.CommandResult
import com.example.data.IconCacheManager
import com.example.data.IconShapeOption
import com.example.data.IconSizeOption
import com.example.data.IconStyleOption
import com.example.data.SmartMathParser
import com.example.ui.components.AppTile
import com.example.ui.components.ClockWidget
import com.example.ui.components.QuickSearchBar
import com.example.ui.components.StealthTextAppRow
import com.example.ui.theme.LocalIsUltraMode
import com.example.ui.theme.LocalPhantomPalette
import com.example.ui.theme.phantomGlassSurface
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.abs

/**
 * Minimalist Pixel / Nothing-inspired Home Screen with smooth Left/Right swipeable pages.
 * Gestures (never interfering with app icon taps/long-presses or horizontal paging):
 *  - Swipe LEFT / RIGHT -> Smoothly glide between Home Screen pages (outer edge triggers shortcuts)
 *  - Swipe UP           -> App Drawer
 *  - Double-tap empty   -> Lock screen (if enabled)
 *  - Long-press Clock   -> Phantom Control Center
 *  - Search Bar code    -> Hidden Vault PIN gate (Search Bar ONLY)
 */
@Composable
fun HomeScreen(
    homePages: List<List<AppEntry>>,
    activeHomePage: Int,
    dockApps: List<AppEntry>,
    visibleApps: List<AppEntry>,
    secretCode: String,
    guestShieldActive: Boolean,
    gridColumns: Int,
    iconShape: IconShapeOption,
    iconSize: IconSizeOption,
    iconStyle: IconStyleOption,
    clockStyle: ClockStyleOption,
    showClockMeta: Boolean,
    pureStealthTextMode: Boolean,
    wallpaperDimPercent: Int,
    hideHomeLabels: Boolean,
    iconCache: IconCacheManager,
    onLaunchApp: (String) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onActivePageChanged: (Int) -> Unit,
    onSwipeLeft: () -> Unit,
    onSwipeRight: () -> Unit,
    onDoubleTapEmpty: () -> Unit,
    onSecretCodeEntered: () -> Unit,
    smartCommandBarEnabled: Boolean = true,
    onCommandAction: (CommandResult.QuickAction) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val palette = LocalPhantomPalette.current
    val isUltra = LocalIsUltraMode.current
    val dimAlpha = (wallpaperDimPercent.coerceIn(0, 85) / 100f)

    val pages = remember(homePages) {
        if (homePages.size >= 2) homePages
        else if (homePages.size == 1) listOf(homePages[0], emptyList())
        else listOf(emptyList(), emptyList())
    }

    val pagerState = rememberPagerState(
        initialPage = activeHomePage.coerceIn(0, pages.lastIndex),
        pageCount = { pages.size },
    )

    // Keep ViewModel aware of active page so Drawer "Add to Home" pins to the page user is viewing
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .collect { page -> onActivePageChanged(page) }
    }

    // Smoothly follow external activeHomePage updates (e.g., "Move to Page 2")
    LaunchedEffect(activeHomePage, pages.size) {
        val target = activeHomePage.coerceIn(0, pages.lastIndex)
        if (target != pagerState.currentPage && !pagerState.isScrollInProgress) {
            pagerState.animateScrollToPage(target)
        }
    }

    var searchQuery by remember { mutableStateOf("") }
    val searchResults by remember(visibleApps, searchQuery) {
        derivedStateOf {
            val q = searchQuery.trim()
            if (q.isEmpty()) emptyList()
            else visibleApps.filter { SmartMathParser.matchesAppQuery(it.displayLabel, q) }.take(8)
        }
    }

    val tileIconDp = iconSize.dpValue.dp
    val cols = gridColumns.coerceIn(4, 5)
    val indicatorAlpha by animateFloatAsState(
        targetValue = if (pagerState.isScrollInProgress) 1f else 0.62f,
        animationSpec = tween(durationMillis = 180),
        label = "page_indicator_alpha",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.bg.copy(alpha = (dimAlpha + 0.14f).coerceAtMost(0.95f)),
                        palette.bg.copy(alpha = (dimAlpha * 0.92f).coerceAtLeast(0f)),
                        palette.bg.copy(alpha = (dimAlpha + 0.22f).coerceAtMost(0.96f)),
                    ),
                ),
            )
            // Lightweight gesture watcher: Swipe UP (Drawer), double-tap lock, outer-edge horizontal shortcuts.
            // Never consumes normal horizontal swipes so HorizontalPager glides at locked 60/120fps.
            .pointerInput(pages.size, pagerState) {
                val verticalSwipePx = 92f
                val edgeOverscrollPx = 155f
                val tapSlopPx = 28f
                var lastEmptyTapMs = 0L

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var totalDragY = 0f
                    var totalDragX = 0f
                    var maxPointers = 1
                    var anyConsumedByChild = down.isConsumed
                    var lastY = down.position.y
                    var lastX = down.position.x
                    val pageAtStart = pagerState.currentPage

                    do {
                        val event = awaitPointerEvent()
                        val pressed = event.changes
                        var activeCount = 0
                        for (i in pressed.indices) {
                            val ch = pressed[i]
                            if (ch.isConsumed) anyConsumedByChild = true
                            if (ch.pressed) activeCount++
                        }
                        if (activeCount > maxPointers) maxPointers = activeCount

                        if (activeCount == 1 && maxPointers == 1) {
                            val current = pressed.firstOrNull { it.pressed }
                            if (current != null) {
                                totalDragY += current.position.y - lastY
                                totalDragX += current.position.x - lastX
                                lastY = current.position.y
                                lastX = current.position.x
                            }
                        }
                    } while (activeCount > 0)

                    if (maxPointers != 1) return@awaitEachGesture

                    val absX = abs(totalDragX)
                    val absY = abs(totalDragY)

                    when {
                        totalDragY < -verticalSwipePx && absY > absX * 1.25f -> {
                            onOpenDrawer()
                        }
                        pageAtStart == 0 && totalDragX > edgeOverscrollPx && absX > absY * 1.5f -> {
                            onSwipeRight()
                        }
                        pageAtStart == pages.lastIndex && totalDragX < -edgeOverscrollPx && absX > absY * 1.5f -> {
                            onSwipeLeft()
                        }
                        absX < tapSlopPx && absY < tapSlopPx && !anyConsumedByChild -> {
                            val now = SystemClock.elapsedRealtime()
                            if (now - lastEmptyTapMs in 50L..340L) {
                                lastEmptyTapMs = 0L
                                onDoubleTapEmpty()
                            } else {
                                lastEmptyTapMs = now
                            }
                        }
                    }
                }
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .widthIn(max = 600.dp)
                .align(Alignment.Center)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            // Smooth Left / Right Swipeable Home Screen Pages
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                key = { idx -> "home_page_$idx" },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("home_horizontal_pager"),
            ) { pageIndex ->
                val pageApps = pages.getOrElse(pageIndex) { emptyList() }
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (pageIndex == 0) {
                        Spacer(modifier = Modifier.height(12.dp))
                        ClockWidget(
                            guestShieldActive = guestShieldActive,
                            clockStyle = clockStyle,
                            showClockMeta = showClockMeta,
                            onOpenControlCenter = onOpenControlCenter,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                        )
                        Spacer(modifier = Modifier.height(22.dp))
                    } else {
                        Spacer(modifier = Modifier.height(20.dp))
                    }

                    if (pageApps.isNotEmpty()) {
                        if (pureStealthTextMode && pageIndex == 0) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                pageApps.take(8).forEach { appEntry ->
                                    StealthTextAppRow(
                                        entry = appEntry,
                                        onLaunch = onLaunchApp,
                                        onLongPress = onLongPressApp,
                                    )
                                }
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(cols),
                                horizontalArrangement = Arrangement.spacedBy(if (cols == 5) 4.dp else 10.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                userScrollEnabled = false,
                            ) {
                                items(
                                    items = pageApps,
                                    key = { it.packageName },
                                    contentType = { "app_tile" },
                                ) { appEntry ->
                                    AppTile(
                                        entry = appEntry,
                                        iconCache = iconCache,
                                        onLaunch = onLaunchApp,
                                        onLongPress = onLongPressApp,
                                        showLabel = !hideHomeLabels,
                                        iconSize = tileIconDp,
                                        iconShape = iconShape,
                                        iconStyle = iconStyle,
                                    )
                                }
                            }
                        }
                    } else {
                        // Calm minimalist empty page canvas
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (pageIndex > 0) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 24.dp),
                                ) {
                                    Text(
                                        text = "Page ${pageIndex + 1}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textSecondary.copy(alpha = 0.55f),
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Swipe up to open Apps, then long-press any app to pin it here.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted.copy(alpha = 0.60f),
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Inline instant search hits right above dock when typing on Home
            if (searchResults.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .phantomGlassSurface(
                            shape = RoundedCornerShape(22.dp),
                            palette = palette,
                            isUltra = isUltra,
                            alpha = if (isUltra) 0.72f else 0.88f,
                        )
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    items(
                        items = searchResults,
                        key = { it.packageName },
                    ) { entry ->
                        AppTile(
                            entry = entry,
                            iconCache = iconCache,
                            onLaunch = {
                                searchQuery = ""
                                onLaunchApp(it)
                            },
                            onLongPress = onLongPressApp,
                            iconSize = 44.dp,
                            iconShape = iconShape,
                            iconStyle = iconStyle,
                            modifier = Modifier.width(72.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Minimal Page Indicator Dots + whisper-subtle Drawer cue
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
            ) {
                if (pages.size > 1) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .alpha(indicatorAlpha)
                            .clip(RoundedCornerShape(99.dp))
                            .clickable { onOpenDrawer() }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("home_page_indicators"),
                    ) {
                        repeat(pages.size) { idx ->
                            val selected = pagerState.currentPage == idx
                            val dotWidth by animateDpAsState(
                                targetValue = if (selected) 16.dp else 5.dp,
                                animationSpec = tween(durationMillis = 180),
                                label = "dot_width_$idx",
                            )
                            Box(
                                modifier = Modifier
                                    .width(dotWidth)
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) palette.accent
                                        else palette.textMuted.copy(alpha = 0.45f),
                                    ),
                            )
                        }
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = "Open app drawer",
                            tint = palette.textSecondary.copy(alpha = 0.72f),
                            modifier = Modifier.size(14.dp),
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .clickable { onOpenDrawer() }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .testTag("open_drawer_pill"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = "Open app drawer",
                            tint = palette.textSecondary.copy(alpha = 0.72f),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            // Sleek Bottom Dock (Hidden in Pure Stealth Text Mode for ultra-clean look)
            if (dockApps.isNotEmpty() && !pureStealthTextMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .phantomGlassSurface(
                            shape = RoundedCornerShape(28.dp),
                            palette = palette,
                            isUltra = isUltra,
                            alpha = if (isUltra) 0.56f else 0.76f,
                            borderWidth = 0.65.dp,
                        )
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    dockApps.forEach { appEntry ->
                        AppTile(
                            entry = appEntry,
                            iconCache = iconCache,
                            onLaunch = onLaunchApp,
                            onLongPress = onLongPressApp,
                            showLabel = false,
                            iconSize = (iconSize.dpValue - 2).coerceAtLeast(42).dp,
                            iconShape = iconShape,
                            iconStyle = iconStyle,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Refined Floating Pill Search Bar (clean spacing above gesture bar)
            QuickSearchBar(
                secretCode = secretCode,
                smartEnabled = smartCommandBarEnabled,
                onQueryChange = { searchQuery = it },
                onSecretCodeEntered = {
                    searchQuery = ""
                    onSecretCodeEntered()
                },
                onCommandAction = onCommandAction,
                onSearchAction = {
                    searchResults.firstOrNull()?.let { first ->
                        searchQuery = ""
                        onLaunchApp(first.packageName)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 12.dp),
            )
        }
    }
}
