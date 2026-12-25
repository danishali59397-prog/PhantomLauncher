package com.example.ui.screens

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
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
import kotlin.math.abs

/**
 * Minimalist AMOLED Home screen over live system wallpaper.
 * Gestures (never interfering with app icon taps/long-presses):
 *  - Swipe UP    -> App Drawer
 *  - Swipe DOWN  -> Phantom Control Center
 *  - Swipe LEFT  -> User-configured action (or None)
 *  - Swipe RIGHT -> User-configured action (or None)
 *  - Two-finger Pinch-Out -> Hidden Vault PIN gate
 *  - Double-tap empty space -> Lock screen (if enabled)
 *  - Type secret code in Search Bar -> Hidden Vault PIN gate
 */
@Composable
fun HomeScreen(
    homeFavorites: List<AppEntry>,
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

    var searchQuery by remember { mutableStateOf("") }
    val searchResults by remember(visibleApps, searchQuery) {
        derivedStateOf {
            val q = searchQuery.trim()
            if (q.isEmpty()) emptyList()
            else visibleApps.filter { SmartMathParser.matchesAppQuery(it.displayLabel, q) }.take(8)
        }
    }

    val tileIconDp = iconSize.dpValue.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.bg.copy(alpha = (dimAlpha + 0.14f).coerceAtMost(0.95f)),
                        palette.bg.copy(alpha = dimAlpha),
                        palette.bg.copy(alpha = (dimAlpha + 0.18f).coerceAtMost(0.96f)),
                    ),
                ),
            )
            // Unified gesture detector for pinch-out, 4-way swipe, and double-tap empty space
            .pointerInput(Unit) {
                val swipeThresholdPx = 110f
                val tapSlopPx = 28f
                var lastEmptyTapMs = 0L

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var totalDragY = 0f
                    var totalDragX = 0f
                    var maxPointers = 1
                    var accumulatedZoom = 1f
                    var vaultTriggered = false
                    var anyConsumedByChild = down.isConsumed
                    var lastY = down.position.y
                    var lastX = down.position.x

                    do {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.filter { it.pressed }
                        if (event.changes.any { it.isConsumed }) anyConsumedByChild = true
                        if (pressed.size > maxPointers) maxPointers = pressed.size

                        if (pressed.size >= 2) {
                            val zoom = event.calculateZoom()
                            if (zoom > 0f && !zoom.isNaN()) {
                                accumulatedZoom *= zoom
                            }
                            if (accumulatedZoom > 1.28f && !vaultTriggered) {
                                vaultTriggered = true
                                onSecretCodeEntered()
                            }
                        } else if (pressed.size == 1 && maxPointers == 1) {
                            val current = pressed.first()
                            totalDragY += current.position.y - lastY
                            totalDragX += current.position.x - lastX
                            lastY = current.position.y
                            lastX = current.position.x
                        }
                    } while (pressed.isNotEmpty())

                    if (vaultTriggered || maxPointers != 1) return@awaitEachGesture

                    val absX = abs(totalDragX)
                    val absY = abs(totalDragY)

                    when {
                        absY > swipeThresholdPx && absY > absX * 1.2f -> {
                            if (totalDragY < 0f) onOpenDrawer() else onOpenControlCenter()
                        }
                        absX > swipeThresholdPx && absX > absY * 1.25f -> {
                            if (totalDragX < 0f) onSwipeLeft() else onSwipeRight()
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
            // Subtle pull-down handle for Control Center
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenControlCenter() }
                    .padding(top = 6.dp, bottom = 10.dp)
                    .testTag("control_center_handle"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(palette.textMuted.copy(alpha = 0.50f)),
                )
            }

            ClockWidget(
                guestShieldActive = guestShieldActive,
                clockStyle = clockStyle,
                showClockMeta = showClockMeta,
                onOpenControlCenter = onOpenControlCenter,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 8.dp),
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Customizable Favorite App Grid OR Pure Stealth Text Mode
            if (homeFavorites.isNotEmpty()) {
                if (pureStealthTextMode) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        homeFavorites.take(7).forEach { appEntry ->
                            StealthTextAppRow(
                                entry = appEntry,
                                onLaunch = onLaunchApp,
                                onLongPress = onLongPressApp,
                            )
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(gridColumns.coerceIn(4, 5)),
                        horizontalArrangement = Arrangement.spacedBy(if (gridColumns == 5) 4.dp else 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        userScrollEnabled = false,
                    ) {
                        items(
                            items = homeFavorites,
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
                Spacer(modifier = Modifier.weight(1f))
            }

            // Inline instant search hits right above dock when typing on Home
            if (searchResults.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .phantomGlassSurface(
                            shape = RoundedCornerShape(20.dp),
                            palette = palette,
                            isUltra = isUltra,
                            alpha = 0.90f,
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

            // Subtle swipe-up drawer affordance
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .clickable { onOpenDrawer() }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("open_drawer_pill"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = "Open app drawer",
                    tint = palette.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Apps",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                )
            }

            // Bottom Dock (Hidden in Pure Stealth Text Mode for ultra-clean look)
            if (dockApps.isNotEmpty() && !pureStealthTextMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .phantomGlassSurface(
                            shape = RoundedCornerShape(24.dp),
                            palette = palette,
                            isUltra = isUltra,
                        )
                        .padding(horizontal = 8.dp, vertical = 6.dp),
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
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Isolated Smart Command Search Bar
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
