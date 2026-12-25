package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalIsUltraMode
import com.example.ui.theme.LocalPhantomPalette
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom minimal Obsidian Prism orbital loader (zero default Android spinner).
 * Lightweight pure Canvas — silky 60fps in Lite mode, soft layered glow in Ultra mode.
 */
@Composable
fun PhantomPrismLoader(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    accent: Color = LocalPhantomPalette.current.accent,
) {
    val isUltra = LocalIsUltraMode.current
    val transition = rememberInfiniteTransition(label = "phantom_prism_loader")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "prism_orbit_angle",
    )
    val breathe by transition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "prism_core_breathe",
    )

    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val radius = minOf(cx, cy) * 0.82f

        // Subtle outer track ring
        drawCircle(
            color = Color.White.copy(alpha = 0.08f),
            radius = radius,
            center = Offset(cx, cy),
            style = Stroke(width = 1.6.dp.toPx()),
        )

        // Sweeping orbital arc
        rotate(degrees = angle, pivot = Offset(cx, cy)) {
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color.Transparent,
                        accent.copy(alpha = 0.25f),
                        accent,
                    ),
                ),
                startAngle = 0f,
                sweepAngle = 220f,
                useCenter = false,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
            )
            // Tiny leading luminous spark
            val rad = Math.toRadians(220.0)
            val sx = cx + (radius * cos(rad)).toFloat()
            val sy = cy + (radius * sin(rad)).toFloat()
            drawCircle(
                color = accent,
                radius = if (isUltra) 2.6.dp.toPx() else 2.dp.toPx(),
                center = Offset(sx, sy),
            )
        }

        // Inner breathing diamond prism
        val coreR = radius * 0.36f * breathe
        val prism = Path().apply {
            moveTo(cx, cy - coreR)
            lineTo(cx + coreR * 0.82f, cy)
            lineTo(cx, cy + coreR)
            lineTo(cx - coreR * 0.82f, cy)
            close()
        }
        if (isUltra) {
            drawCircle(
                color = accent.copy(alpha = 0.16f * breathe),
                radius = coreR * 1.4f,
                center = Offset(cx, cy),
            )
        }
        drawPath(
            path = prism,
            color = accent.copy(alpha = 0.22f),
        )
        drawPath(
            path = prism,
            color = accent.copy(alpha = 0.90f),
            style = Stroke(width = 1.2.dp.toPx()),
        )
    }
}

/**
 * Ultra-light diagonal sheen shimmer used while icons or cards hydrate from disk/IO.
 */
@Composable
fun PhantomIconShimmer(
    modifier: Modifier = Modifier,
) {
    val palette = LocalPhantomPalette.current
    val transition = rememberInfiniteTransition(label = "phantom_shimmer")
    val shift by transition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmer_shift",
    )

    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                colors = listOf(
                    palette.surfaceElevated.copy(alpha = 0.72f),
                    Color.White.copy(alpha = 0.11f),
                    palette.surfaceElevated.copy(alpha = 0.72f),
                ),
                start = Offset(shift * 140f, 0f),
                end = Offset((shift + 0.9f) * 140f, 140f),
            ),
        ),
    )
}

/**
 * Sleek minimal hairline download / activity progress rail with luminous head.
 */
@Composable
fun PhantomProgressPulse(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 4.dp,
) {
    val palette = LocalPhantomPalette.current
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(99.dp))
            .background(Color.White.copy(alpha = 0.08f)),
    ) {
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(99.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                palette.accent.copy(alpha = 0.65f),
                                palette.accentBright,
                            ),
                        ),
                    ),
            )
        }
    }
}
