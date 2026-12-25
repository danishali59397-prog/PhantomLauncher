package com.example.ui.screens

import android.os.SystemClock
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.rounded.Apps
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.ui.theme.ultraAmbientBlur
import kotlinx.coroutines.flow.distinctUntilChanged
import java.util.Calendar
import kotlin.math.abs

/**
 * Reimagined Monolith / Bento Spatial Home Screen across smooth Left/Right swipeable pages:
 *  - Atmospheric theme-reactive horizon wash (pure gradient in Lite 4GB, subtle blur in Ultra 8GB+)
 *  - Page 0: Sculptural Hero Clock Card + Asymmetric Bento Telemetry Strip (Day Horizon + Library Pill) + Glass App Stage
 *  - Page 1+: Editorial numbered Canvas pages with silky parallax depth/scale transitions
 *  - Floating spring-animated expanding pill indicator, sculpted glass Dock, and elevated Command Search Bar
 *
 * Strict preserved gestures:
 *  - Swipe LEFT / RIGHT -> Smooth HorizontalPager between Home pages (outer-edge triggers optional shortcuts)
 *  - Swipe UP           -> App Drawer
 *  - Double-tap empty   -> Lock screen (if enabled)
 *  - Long-press Clock   -> Phantom Control Center (NO swipe-down trigger!)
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

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .collect { page -> onActivePageChanged(page) }
    }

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

    // Smooth parallax shift for ambient light orb as user glides between pages
    val parallaxFraction by remember(pagerState) {
        derivedStateOf {
            (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                .coerceIn(0f, (pages.size - 1).coerceAtLeast(1).toFloat())
        }
    }

    val indicatorAlpha by animateFloatAsState(
        targetValue = if (pagerState.isScrollInProgress) 1f else 0.72f,
        animationSpec = tween(durationMillis = 200),
        label = "page_indicator_alpha",
    )

    // Lightweight day telemetry computed once per composition (minute-level info, zero background timer)
    val dayProgressInfo = remember(pagerState.currentPage) {
        val cal = Calendar.getInstance()
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val totalMin = hour * 60 + minute
        val fraction = (totalMin / 1440f).coerceIn(0f, 1f)
        val period = when (hour) {
            in 5..11 -> "MORNING"
            in 12..16 -> "AFTERNOON"
            in 17..20 -> "EVENING"
            else -> "NIGHT"
        }
        Triple(period, (fraction * 100).toInt(), fraction)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            // Deep obsidian atmospheric wash
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.bg.copy(alpha = (dimAlpha + 0.16f).coerceAtMost(0.96f)),
                        palette.bg.copy(alpha = (dimAlpha * 0.90f).coerceAtLeast(0.08f)),
                        palette.bg.copy(alpha = (dimAlpha + 0.28f).coerceAtMost(0.97f)),
                    ),
                ),
            )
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
        // Subtle parallax atmospheric horizon orb (zero GPU blur cost in Lite 4GB mode)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 70.dp, y = (-50).dp)
                .size(280.dp)
                .graphicsLayer {
                    translationX = -parallaxFraction * 52f
                    translationY = parallaxFraction * 18f
                }
                .ultraAmbientBlur(isUltra = isUltra, radiusPx = 42f)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            palette.accent.copy(alpha = if (isUltra) 0.20f else 0.10f),
                            Color.Transparent,
                        ),
                    ),
                    shape = CircleShape,
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .widthIn(max = 600.dp)
                .align(Alignment.Center)
                .padding(horizontal = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Smooth Left/Right Swipeable Pages with spatial depth & parallax interpolation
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
                val pageOffset = ((pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction)
                val absOffset = abs(pageOffset).coerceIn(0f, 1f)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val scale = 1f - (absOffset * 0.06f)
                            scaleX = scale
                            scaleY = scale
                            alpha = 1f - (absOffset * 0.34f)
                            translationX = -pageOffset * 24f
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (pageIndex == 0) {
                        // Sculptural Hero Clock Deck (long-press opens Phantom Control Center)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .phantomGlassSurface(
                                    shape = RoundedCornerShape(28.dp),
                                    palette = palette,
                                    isUltra = isUltra,
                                    alpha = if (isUltra) 0.44f else 0.64f,
                                    borderWidth = 0.7.dp,
                                )
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                // Micro editorial eyebrow line
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(if (guestShieldActive) Color(0xFFFFB020) else palette.accent),
                                        )
                                        Spacer(modifier = Modifier.width(7.dp))
                                        Text(
                                            text = if (guestShieldActive) "GUEST SHIELD" else "MONOLITH · 01",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                letterSpacing = 1.6.sp,
                                                fontWeight = FontWeight.Medium,
                                            ),
                                            color = palette.textSecondary.copy(alpha = 0.85f),
                                        )
                                    }
                                    Text(
                                        text = "${dayProgressInfo.first}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            letterSpacing = 1.4.sp,
                                        ),
                                        color = palette.textMuted,
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                ClockWidget(
                                    guestShieldActive = guestShieldActive,
                                    clockStyle = clockStyle,
                                    showClockMeta = showClockMeta,
                                    onOpenControlCenter = onOpenControlCenter,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Asymmetric Bento Telemetry Strip
                        if (!pureStealthTextMode) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                // Left Bento Card: Live Day Horizon Hairline
                                Column(
                                    modifier = Modifier
                                        .weight(1.38f)
                                        .phantomGlassSurface(
                                            shape = RoundedCornerShape(22.dp),
                                            palette = palette,
                                            isUltra = isUltra,
                                            alpha = if (isUltra) 0.42f else 0.62f,
                                            borderWidth = 0.6.dp,
                                        )
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "DAY HORIZON",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                letterSpacing = 1.3.sp,
                                            ),
                                            color = palette.textMuted,
                                        )
                                        Text(
                                            text = "${dayProgressInfo.second}%",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            color = palette.accent,
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(3.5.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.08f)),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(dayProgressInfo.third)
                                                .fillMaxHeight()
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.horizontalGradient(
                                                        colors = listOf(
                                                            palette.accent.copy(alpha = 0.55f),
                                                            palette.accentBright,
                                                        ),
                                                    ),
                                                ),
                                        )
                                    }
                                }

                                // Right Bento Pill: Sculpted App Library shortcut
                                BentoLibraryPill(
                                    appCount = visibleApps.size,
                                    onClick = onOpenDrawer,
                                    modifier = Modifier.weight(0.92f),
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        } else {
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    } else {
                        // Sculptural Header for Canvas Pages (02, 03, ...)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = String.format("%02d", pageIndex + 1),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    letterSpacing = 1.4.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = palette.accent,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "/ CANVAS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 1.8.sp,
                                ),
                                color = palette.textMuted,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(0.6.dp)
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                Color.White.copy(alpha = 0.16f),
                                                Color.Transparent,
                                            ),
                                        ),
                                    ),
                            )
                        }
                    }

                    // Sculptural Glass Stage for Pinned Apps
                    if (pageApps.isNotEmpty()) {
                        if (pureStealthTextMode && pageIndex == 0) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .padding(horizontal = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                pageApps.take(8).forEachIndexed { idx, appEntry ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = String.format("%02d", idx + 1),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                letterSpacing = 1.sp,
                                            ),
                                            color = palette.accent.copy(alpha = 0.65f),
                                            modifier = Modifier.width(26.dp),
                                        )
                                        StealthTextAppRow(
                                            entry = appEntry,
                                            onLaunch = onLaunchApp,
                                            onLongPress = onLongPressApp,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.TopCenter,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .phantomGlassSurface(
                                            shape = RoundedCornerShape(28.dp),
                                            palette = palette,
                                            isUltra = isUltra,
                                            alpha = if (isUltra) 0.34f else 0.50f,
                                            borderWidth = 0.6.dp,
                                        )
                                        .padding(horizontal = 10.dp, vertical = 14.dp),
                                ) {
                                    LazyVerticalGrid(
                                        columns = GridCells.Fixed(cols),
                                        horizontalArrangement = Arrangement.spacedBy(if (cols == 5) 2.dp else 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.fillMaxWidth(),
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
                            }
                        }
                    } else {
                        // Sculptural empty canvas card with direct 1-tap Browse Apps action
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp)
                                    .phantomGlassSurface(
                                        shape = RoundedCornerShape(28.dp),
                                        palette = palette,
                                        isUltra = isUltra,
                                        alpha = if (isUltra) 0.36f else 0.52f,
                                        borderWidth = 0.6.dp,
                                    )
                                    .padding(horizontal = 24.dp, vertical = 28.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.accentDim.copy(alpha = 0.72f))
                                        .border(0.6.dp, palette.accent.copy(alpha = 0.30f), RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "◇",
                                        color = palette.accent,
                                        fontSize = 18.sp,
                                    )
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "Clean Canvas ${String.format("%02d", pageIndex + 1)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary.copy(alpha = 0.88f),
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Open your app library and long-press any app to pin it directly here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary.copy(alpha = 0.74f),
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(palette.accentDim.copy(alpha = 0.88f))
                                        .border(0.6.dp, palette.accent.copy(alpha = 0.35f), RoundedCornerShape(99.dp))
                                        .clickable { onOpenDrawer() }
                                        .padding(horizontal = 20.dp, vertical = 12.dp)
                                        .testTag("empty_canvas_browse_btn"),
                                ) {
                                    Text(
                                        text = "Browse Apps",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.accent,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Inline instant search hits tray right above dock when typing
            if (searchResults.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .phantomGlassSurface(
                            shape = RoundedCornerShape(24.dp),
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
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Spring-animated expanding pill page indicator + whisper Drawer cue
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .alpha(indicatorAlpha)
                        .clip(RoundedCornerShape(99.dp))
                        .clickable { onOpenDrawer() }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("home_page_indicators"),
                ) {
                    repeat(pages.size) { idx ->
                        val selected = pagerState.currentPage == idx
                        val pillWidth by animateDpAsState(
                            targetValue = if (selected) 22.dp else 5.dp,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ),
                            label = "pill_width_$idx",
                        )
                        Box(
                            modifier = Modifier
                                .width(pillWidth)
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) palette.accent
                                    else palette.textMuted.copy(alpha = 0.42f),
                                ),
                        )
                    }
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Open app drawer",
                        tint = palette.textSecondary.copy(alpha = 0.78f),
                        modifier = Modifier.size(14.dp),
                    )
                }
            }

            // Sculptural Floating Glass Dock Island
            if (dockApps.isNotEmpty() && !pureStealthTextMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .phantomGlassSurface(
                            shape = RoundedCornerShape(30.dp),
                            palette = palette,
                            isUltra = isUltra,
                            alpha = if (isUltra) 0.54f else 0.76f,
                            borderWidth = 0.7.dp,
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

            // Refined Floating Command Search Pill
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

@Composable
private fun BentoLibraryPill(
    appCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPhantomPalette.current
    val isUltra = LocalIsUltraMode.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "bento_library_scale",
    )

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .phantomGlassSurface(
                shape = RoundedCornerShape(22.dp),
                palette = palette,
                isUltra = isUltra,
                alpha = if (isUltra) 0.42f else 0.62f,
                borderWidth = 0.6.dp,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 11.dp)
            .testTag("bento_apps_pill"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(
                text = "LIBRARY",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                color = palette.textMuted,
            )
            Text(
                text = "$appCount apps",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary,
            )
        }
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.accentDim.copy(alpha = 0.8f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = "Open all apps",
                tint = palette.accent,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
