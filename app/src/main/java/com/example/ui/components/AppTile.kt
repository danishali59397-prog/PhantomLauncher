package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppEntry
import com.example.data.DisguiseIcon
import com.example.data.IconCacheManager
import com.example.data.IconShapeOption
import com.example.data.IconStyleOption
import com.example.ui.theme.LocalIsUltraMode
import com.example.ui.theme.LocalPhantomPalette

/**
 * Aether-Noir Signature Jewel-Cut App Tile:
 *  - Wraps every icon inside a micro-sculpted chamfered specular bezel (0 KB extra cache cost!)
 *    so wildly different third-party icons look unified like bespoke hardware keys.
 *  - Tactile spring press bounce (0.89f) + brief specular sheen flash on press.
 *  - Ultra mode adds subtle layered outer depth halo; Lite 4GB mode stays 100% locked 60fps.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppTile(
    entry: AppEntry,
    iconCache: IconCacheManager,
    onLaunch: (String) -> Unit,
    onLongPress: (AppEntry) -> Unit,
    showLabel: Boolean = true,
    iconSize: Dp = 52.dp,
    iconShape: IconShapeOption = IconShapeOption.SQUIRCLE,
    iconStyle: IconStyleOption = IconStyleOption.ORIGINAL,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPhantomPalette.current
    val isUltra = LocalIsUltraMode.current
    val haptics = LocalHapticFeedback.current
    val disguise = remember(entry.disguiseIconKey) { DisguiseIcon.fromKey(entry.disguiseIconKey) }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.89f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "app_tile_press_scale",
    )
    val pressSheen by animateFloatAsState(
        targetValue = if (isPressed) 0.22f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "app_tile_press_sheen",
    )
    val frameShape = remember(iconShape, iconSize) { iconClipShape(iconShape, iconSize + 4.dp) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = palette.accent.copy(alpha = 0.22f)),
                onClick = { onLaunch(entry.packageName) },
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongPress(entry)
                },
            )
            .padding(vertical = 8.dp, horizontal = 3.dp)
            .testTag("app_tile_${entry.packageName}"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Signature Jewel-Cut micro-bezel around every app icon
        Box(
            modifier = Modifier
                .size(iconSize + 4.dp)
                .clip(frameShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isUltra) 0.10f else 0.06f),
                            palette.bg.copy(alpha = if (isUltra) 0.34f else 0.22f),
                        ),
                    ),
                )
                .border(
                    width = 0.7.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isUltra) 0.26f else 0.17f),
                            Color.White.copy(alpha = 0.04f),
                        ),
                    ),
                    shape = frameShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (disguise != null) {
                DisguiseIconBadge(disguise = disguise, size = iconSize - 2.dp, shapeOption = iconShape)
            } else {
                AppCachedIcon(
                    packageName = entry.packageName,
                    customIconPath = entry.customIconPath,
                    label = entry.displayLabel,
                    iconVersion = entry.iconVersion,
                    iconCache = iconCache,
                    size = iconSize - 2.dp,
                    iconShape = iconShape,
                    iconStyle = iconStyle,
                    accentArgb = palette.accentArgb,
                )
            }
            if (pressSheen > 0.01f) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Color.White.copy(alpha = pressSheen)),
                )
            }
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(7.dp))
            Text(
                text = entry.displayLabel,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.5.sp,
                    letterSpacing = 0.15.sp,
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.65f),
                        offset = Offset(0f, 1.5f),
                        blurRadius = 4f,
                    ),
                ),
                color = palette.textPrimary.copy(alpha = 0.92f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * Pure Stealth Text Mode tile: typography-only Home entry with tactile spring feedback.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StealthTextAppRow(
    entry: AppEntry,
    onLaunch: (String) -> Unit,
    onLongPress: (AppEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPhantomPalette.current
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressAlpha by animateFloatAsState(
        targetValue = if (isPressed) 0.52f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "stealth_text_alpha",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = pressAlpha }
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = palette.accent.copy(alpha = 0.18f)),
                onClick = { onLaunch(entry.packageName) },
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongPress(entry)
                },
            )
            .padding(horizontal = 10.dp, vertical = 12.dp)
            .testTag("stealth_text_tile_${entry.packageName}"),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = entry.displayLabel,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Light),
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun AppCachedIcon(
    packageName: String,
    customIconPath: String?,
    label: String,
    iconVersion: Int,
    iconCache: IconCacheManager,
    size: Dp = 52.dp,
    iconShape: IconShapeOption = IconShapeOption.SQUIRCLE,
    iconStyle: IconStyleOption = IconStyleOption.ORIGINAL,
    accentArgb: Int = LocalPhantomPalette.current.accentArgb,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPhantomPalette.current
    var bitmap by remember(packageName, customIconPath, iconVersion, iconStyle, accentArgb) {
        mutableStateOf<ImageBitmap?>(
            iconCache.getCachedFromMemory(packageName, customIconPath, iconStyle, accentArgb),
        )
    }

    LaunchedEffect(packageName, customIconPath, iconVersion, iconStyle, accentArgb) {
        if (bitmap == null) {
            bitmap = iconCache.loadIcon(packageName, customIconPath, iconStyle, accentArgb)
        }
    }

    val shape = remember(iconShape, size) { iconClipShape(iconShape, size) }
    val loaded = bitmap
    if (loaded != null) {
        Image(
            bitmap = loaded,
            contentDescription = label,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(shape),
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .border(0.65.dp, Color.White.copy(alpha = 0.08f), shape),
            contentAlignment = Alignment.Center,
        ) {
            PhantomIconShimmer(modifier = Modifier.matchParentSize())
            Text(
                text = label.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                style = MaterialTheme.typography.titleMedium,
                color = palette.accent.copy(alpha = 0.72f),
            )
        }
    }
}
