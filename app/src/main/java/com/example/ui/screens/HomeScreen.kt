package com.example.ui.screens

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.pager.PagerDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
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
import com.example.ui.theme.phantomBubbleGlass
import com.example.ui.theme.phantomGlassSurface
import com.example.ui.theme.ultraAmbientBlur
import kotlinx.coroutines.flow.distinctUntilChanged
import java.util.Calendar
import kotlin.math.abs

/**
 * Aether-Noir Sculptural Home Screen (v5.3.0):
 *  - Asymmetric frameless Hero Timepiece anchored to a glowing vertical accent stem
 *  - Live Canvas Chronos Day-Rail with luminous progress spark + Bespoke 2x2 Prism Library Capsule
 *  - Open-air corner-hairlined App Stage with dynamic spatial parallax (and micro-tilt in Ultra mode)
 *  - Sculpted Jewel-Cut Dock Island + recessed glowing Command Search Pill
 *
 * STRICT Settings Rule:
 *  - Zero Control Center triggers anywhere on Home (no clock long-press, no header click, no swipe-down!).
 *  - Phantom Control Center opens ONLY by tapping the PhantomLauncher icon inside the App Drawer.
 *
 * Preserved everyday gestures:
 *  - Swipe LEFT / RIGHT -> Smooth HorizontalPager between Home pages (outer-edge triggers optional shortcuts)
 *  - Swipe UP           -> App Drawer
 *  - Double-tap empty   -> Lock screen (if enabled)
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

    val dayProgressInfo = remember(pagerState.currentPage) {
        val cal = Calendar.getInstance()
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val fraction = ((hour * 60 + minute) / 1440f).coerceIn(0f, 1f)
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
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.bg.copy(alpha = (dimAlpha + 0.16f).coerceAtMost(0.96f)),
                        palette.bg.copy(alpha = (dimAlpha * 0.88f).coerceAtLeast(0.06f)),
                        palette.bg.copy(alpha = (dimAlpha + 0.30f).coerceAtMost(0.97f)),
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
        // Dual atmospheric horizon lights drifting softly with horizontal page swipe (0 blur cost on Lite 4GB)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 80.dp, y = (-60).dp)
                .size(290.dp)
                .graphicsLayer {
                    translationX = -parallaxFraction * 58f
                    translationY = parallaxFraction * 20f
                }
                .ultraAmbientBlur(isUltra = isUltra, radiusPx = 46f)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            palette.accent.copy(alpha = if (isUltra) 0.22f else 0.11f),
                            Color.Transparent,
                        ),
                    ),
                    shape = CircleShape,
                ),
        )
        if (isUltra) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = (-90).dp, y = 40.dp)
                    .size(240.dp)
                    .graphicsLayer {
                        translationX = parallaxFraction * 36f
                    }
                    .ultraAmbientBlur(isUltra = true, radiusPx = 48f)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                palette.secondary.copy(alpha = 0.14f),
                                Color.Transparent,
                            ),
                        ),
                        shape = CircleShape,
                    ),
            )
        }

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
            Spacer(modifier = Modifier.height(10.dp))

            // Smooth Left/Right Swipeable Spatial Pages with responsive snap physics
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                flingBehavior = PagerDefaults.flingBehavior(
                    state = pagerState,
                    snapPositionalThreshold = 0.25f,
                ),
                key = { idx -> "home_page_$idx" },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("home_horizontal_pager"),
            ) { pageIndex ->
                val pageApps = pages.getOrElse(pageIndex) { emptyList() }
                val pageOffset = ((pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction)
                val absOffset = abs(pageOffset).coerceIn(0f, 1f)
                val easedOffset = absOffset * absOffset * (3f - 2f * absOffset)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val scale = 1f - (easedOffset * (if (isUltra) 0.08f else 0.05f))
                            scaleX = scale
                            scaleY = scale
                            alpha = 1f - (easedOffset * 0.38f)
                            translationX = -pageOffset * 32f
                            if (isUltra) {
                                rotationY = -pageOffset * 7f
                                cameraDistance = 15f * density
                            }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (pageIndex == 0) {
                        // Aether-Noir Architectural Top Micro-Rail (100% display-only, zero settings trigger)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "01",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.6.sp,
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
                                            colors = listOf(
                                                palette.accent.copy(alpha = 0.45f),
                                                Color.White.copy(alpha = 0.08f),
                                                Color.Transparent,
                                            ),
                                        ),
                                    ),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (guestShieldActive) "GUEST" else dayProgressInfo.first,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 1.6.sp,
                                ),
                                color = if (guestShieldActive) Color(0xFFFFB020) else palette.textMuted,
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Frameless Sculptural Hero Timepiece anchored to a glowing vertical accent stem
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (clockStyle != ClockStyleOption.VERTICAL_CYBER) {
                                Box(
                                    modifier = Modifier
                                        .width(2.5.dp)
                                        .height(64.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    palette.accent,
                                                    palette.accent.copy(alpha = 0.25f),
                                                    Color.Transparent,
                                                ),
                                            ),
                                        ),
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                            }
                            ClockWidget(
                                guestShieldActive = guestShieldActive,
                                clockStyle = clockStyle,
                                showClockMeta = showClockMeta,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // Asymmetric Dual-Node Strip: Canvas Chronos Rail + Prism Library Capsule
                        if (!pureStealthTextMode) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ChronosDayNode(
                                    dayPercent = dayProgressInfo.second,
                                    dayFraction = dayProgressInfo.third,
                                    modifier = Modifier.weight(1.38f),
                                )
                                PrismLibraryCapsule(
                                    appCount = visibleApps.size,
                                    onClick = onOpenDrawer,
                                    modifier = Modifier.weight(0.92f),
                                )
                            }
                            Spacer(modifier = Modifier.height(18.dp))
                        } else {
                            Spacer(modifier = Modifier.height(18.dp))
                        }
                    } else {
                        // Sculptural Numbered Studio Page Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = String.format("%02d", pageIndex + 1),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    letterSpacing = 1.6.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = palette.accent,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "·  STUDIO",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 2.sp,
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
                                                palette.accent.copy(alpha = 0.35f),
                                                Color.Transparent,
                                            ),
                                        ),
                                    ),
                            )
                        }
                    }

                    // Open-Air Architectural App Stage (with subtle corner-hairline glow on Page 0+)
                    if (pageApps.isNotEmpty()) {
                        if (pureStealthTextMode && pageIndex == 0) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .padding(horizontal = 6.dp),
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
                                            shape = RoundedCornerShape(30.dp),
                                            palette = palette,
                                            isUltra = isUltra,
                                            alpha = if (isUltra) 0.28f else 0.42f,
                                            borderWidth = 0.6.dp,
                                        )
                                        .padding(horizontal = 10.dp, vertical = 14.dp),
                                ) {
                                    // Subtle top specular accent notch centered on the stage frame
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterHorizontally)
                                            .width(38.dp)
                                            .height(1.5.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.horizontalGradient(
                                                    colors = listOf(
                                                        Color.Transparent,
                                                        palette.accent.copy(alpha = 0.55f),
                                                        Color.Transparent,
                                                    ),
                                                ),
                                            ),
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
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
                                        shape = RoundedCornerShape(30.dp),
                                        palette = palette,
                                        isUltra = isUltra,
                                        alpha = if (isUltra) 0.30f else 0.44f,
                                        borderWidth = 0.6.dp,
                                    )
                                    .padding(horizontal = 24.dp, vertical = 28.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.accentDim.copy(alpha = 0.75f))
                                        .border(0.6.dp, palette.accent.copy(alpha = 0.32f), RoundedCornerShape(12.dp)),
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
                                    text = "Studio ${String.format("%02d", pageIndex + 1)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary.copy(alpha = 0.90f),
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
                                        .border(0.6.dp, palette.accent.copy(alpha = 0.38f), RoundedCornerShape(99.dp))
                                        .clickable { onOpenDrawer() }
                                        .padding(horizontal = 20.dp, vertical = 12.dp)
                                        .testTag("empty_canvas_browse_btn"),
                                ) {
                                    Text(
                                        text = "Open Library",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.accent,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Smooth animated inline instant search hits tray right above dock
            AnimatedVisibility(
                visible = searchResults.isNotEmpty(),
                enter = fadeIn(tween(150)) + expandVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                ),
                exit = fadeOut(tween(110)) + shrinkVertically(tween(140)),
            ) {
                Column {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .phantomBubbleGlass(
                                shape = RoundedCornerShape(26.dp),
                                palette = palette,
                                isUltra = isUltra,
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
                                iconSize = 42.dp,
                                iconShape = iconShape,
                                iconStyle = iconStyle,
                                modifier = Modifier.width(74.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            // Spring-animated expanding capsule page indicator + whisper Drawer cue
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
                            targetValue = if (selected) 24.dp else 5.dp,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ),
                            label = "pill_width_$idx",
                        )
                        Box(
                            modifier = Modifier
                                .width(pillWidth)
                                .height(4.5.dp)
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
                        tint = palette.textSecondary.copy(alpha = 0.80f),
                        modifier = Modifier.size(14.dp),
                    )
                }
            }

            // Sculptural Floating Bubble Dock Island
            if (dockApps.isNotEmpty() && !pureStealthTextMode) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .phantomBubbleGlass(
                                shape = RoundedCornerShape(34.dp),
                                palette = palette,
                                isUltra = isUltra,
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
                    // Subtle accent glow hairline beneath dock island
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .width(84.dp)
                            .height(1.5.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        palette.accent.copy(alpha = if (isUltra) 0.72f else 0.45f),
                                        Color.Transparent,
                                    ),
                                ),
                            ),
                    )
                    // Subtle top specular highlight on dock rim
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .width(120.dp)
                            .height(1.dp)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = if (isUltra) 0.34f else 0.22f),
                                        Color.Transparent,
                                    ),
                                ),
                            ),
                    )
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

/**
 * Custom Canvas hairline Chronos Day-Rail with a glowing current-time spark dot.
 */
@Composable
private fun ChronosDayNode(
    dayPercent: Int,
    dayFraction: Float,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPhantomPalette.current
    val isUltra = LocalIsUltraMode.current
    Column(
        modifier = modifier
            .phantomGlassSurface(
                shape = RoundedCornerShape(22.dp),
                palette = palette,
                isUltra = isUltra,
                alpha = if (isUltra) 0.36f else 0.56f,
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
                text = "CHRONOS",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                color = palette.textMuted,
            )
            Text(
                text = "$dayPercent%",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.accent,
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp),
        ) {
            val y = size.height / 2f
            val endX = size.width * dayFraction.coerceIn(0.03f, 0.98f)
            // Subtle architectural quarter-day micro-ticks
            for (i in 0..4) {
                val tx = size.width * (i / 4f)
                drawLine(
                    color = Color.White.copy(alpha = if (i == 2) 0.24f else 0.12f),
                    start = Offset(tx, y - 3.dp.toPx()),
                    end = Offset(tx, y + 3.dp.toPx()),
                    strokeWidth = 0.9.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
            drawLine(
                color = Color.White.copy(alpha = 0.10f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(palette.accent.copy(alpha = 0.40f), palette.accentBright),
                    startX = 0f,
                    endX = endX,
                ),
                start = Offset(0f, y),
                end = Offset(endX, y),
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round,
            )
            if (isUltra) {
                drawCircle(
                    color = palette.accent.copy(alpha = 0.34f),
                    radius = 5.8.dp.toPx(),
                    center = Offset(endX, y),
                )
            }
            drawCircle(
                color = palette.accentBright,
                radius = 2.7.dp.toPx(),
                center = Offset(endX, y),
            )
        }
    }
}

/**
 * Bespoke sculpted Library capsule with geometric 2x2 diamond-dot emblem.
 */
@Composable
private fun PrismLibraryCapsule(
    appCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPhantomPalette.current
    val isUltra = LocalIsUltraMode.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "prism_library_scale",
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
                alpha = if (isUltra) 0.36f else 0.56f,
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
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.3.sp),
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
                .background(palette.accentDim.copy(alpha = 0.78f))
                .border(0.6.dp, palette.accent.copy(alpha = 0.28f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(12.dp)) {
                val r = 2.dp.toPx()
                val off = 2.5.dp.toPx()
                drawCircle(palette.accent, r, Offset(off, off))
                drawCircle(palette.accent.copy(alpha = 0.55f), r, Offset(size.width - off, off))
                drawCircle(palette.accent.copy(alpha = 0.55f), r, Offset(off, size.height - off))
                drawCircle(palette.accentBright, r, Offset(size.width - off, size.height - off))
            }
        }
    }
}
