package com.example.ui.theme

import android.app.WallpaperManager
import android.content.Context
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.IconBubbleStyle
import com.example.data.LuxuryThemeOption

@Immutable
data class PhantomPalette(
    val id: LuxuryThemeOption,
    val bg: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val border: Color,
    val borderSubtle: Color,
    val specularTop: Color,
    val accent: Color,
    val accentBright: Color,
    val accentDim: Color,
    val secondary: Color,
    val secondaryDim: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val ambientGlow: Color,
) {
    val accentArgb: Int
        get() = accent.toArgb()
}

val ObsidianStealthPalette = PhantomPalette(
    id = LuxuryThemeOption.OBSIDIAN_STEALTH,
    bg = Color(0xFF000000),
    surface = Color(0xFF0D1016),
    surfaceElevated = Color(0xFF151B25),
    border = Color(0xFF263042),
    borderSubtle = Color(0xFF1A2230),
    specularTop = Color(0x44DCE8F7),
    accent = Color(0xFF00E5FF),
    accentBright = Color(0xFF7DF0FF),
    accentDim = Color(0xFF062933),
    secondary = Color(0xFFC8D4E3),
    secondaryDim = Color(0xFF1C2330),
    textPrimary = Color(0xFFF3F6FA),
    textSecondary = Color(0xFF9AA7B8),
    textMuted = Color(0xFF647285),
    ambientGlow = Color(0x2A00E5FF),
)

val RoyalGoldNoirPalette = PhantomPalette(
    id = LuxuryThemeOption.ROYAL_GOLD_NOIR,
    bg = Color(0xFF09090B),
    surface = Color(0xFF131316),
    surfaceElevated = Color(0xFF1C1B1F),
    border = Color(0xFF332D22),
    borderSubtle = Color(0xFF231F19),
    specularTop = Color(0x50F2D88A),
    accent = Color(0xFFE5C158),
    accentBright = Color(0xFFF4DC8D),
    accentDim = Color(0xFF2D2510),
    secondary = Color(0xFFD6C7A3),
    secondaryDim = Color(0xFF252119),
    textPrimary = Color(0xFFFAF6EC),
    textSecondary = Color(0xFFB5AC98),
    textMuted = Color(0xFF7A7263),
    ambientGlow = Color(0x2AE5C158),
)

val CyberEmeraldPalette = PhantomPalette(
    id = LuxuryThemeOption.CYBER_EMERALD,
    bg = Color(0xFF050C0A),
    surface = Color(0xFF0B1612),
    surfaceElevated = Color(0xFF12231D),
    border = Color(0xFF1E3B30),
    borderSubtle = Color(0xFF142821),
    specularTop = Color(0x447CFFD1),
    accent = Color(0xFF00F5A0),
    accentBright = Color(0xFF6FFFC9),
    accentDim = Color(0xFF062E20),
    secondary = Color(0xFF38BDF8),
    secondaryDim = Color(0xFF0B2734),
    textPrimary = Color(0xFFF0FDF7),
    textSecondary = Color(0xFF8FB8A7),
    textMuted = Color(0xFF56796B),
    ambientGlow = Color(0x2800F5A0),
)

val CrimsonPhantomPalette = PhantomPalette(
    id = LuxuryThemeOption.CRIMSON_PHANTOM,
    bg = Color(0xFF0C0608),
    surface = Color(0xFF160B0F),
    surfaceElevated = Color(0xFF211117),
    border = Color(0xFF3B1E28),
    borderSubtle = Color(0xFF29141B),
    specularTop = Color(0x44FF889E),
    accent = Color(0xFFFF2E54),
    accentBright = Color(0xFFFF6D87),
    accentDim = Color(0xFF360B15),
    secondary = Color(0xFFD8C2C7),
    secondaryDim = Color(0xFF28191E),
    textPrimary = Color(0xFFFCF2F4),
    textSecondary = Color(0xFFB5969E),
    textMuted = Color(0xFF7B5E66),
    ambientGlow = Color(0x2AFF2E54),
)

val ArcticGlassPalette = PhantomPalette(
    id = LuxuryThemeOption.ARCTIC_GLASS,
    bg = Color(0xFF07101A),
    surface = Color(0xFF0F1B29),
    surfaceElevated = Color(0xFF17273B),
    border = Color(0xFF28425E),
    borderSubtle = Color(0xFF1B2E43),
    specularTop = Color(0x55CBEBFF),
    accent = Color(0xFF7DD3FC),
    accentBright = Color(0xFFBAE6FD),
    accentDim = Color(0xFF102E44),
    secondary = Color(0xFF93C5FD),
    secondaryDim = Color(0xFF182A44),
    textPrimary = Color(0xFFF0F9FF),
    textSecondary = Color(0xFF97B7CE),
    textMuted = Color(0xFF5B7B94),
    ambientGlow = Color(0x2E7DD3FC),
)

fun resolveLuxuryPalette(
    option: LuxuryThemeOption,
    wallpaperAccentColor: Color? = null,
): PhantomPalette = when (option) {
    LuxuryThemeOption.OBSIDIAN_STEALTH -> ObsidianStealthPalette
    LuxuryThemeOption.ROYAL_GOLD_NOIR -> RoyalGoldNoirPalette
    LuxuryThemeOption.CYBER_EMERALD -> CyberEmeraldPalette
    LuxuryThemeOption.CRIMSON_PHANTOM -> CrimsonPhantomPalette
    LuxuryThemeOption.ARCTIC_GLASS -> ArcticGlassPalette
    LuxuryThemeOption.WALLPAPER_SYNC -> {
        val accent = wallpaperAccentColor ?: ObsidianStealthPalette.accent
        val dim = Color(
            red = accent.red * 0.20f,
            green = accent.green * 0.20f,
            blue = accent.blue * 0.20f,
            alpha = 1f,
        )
        ObsidianStealthPalette.copy(
            id = LuxuryThemeOption.WALLPAPER_SYNC,
            bg = Color(0xFF06080C),
            accent = accent,
            accentBright = accent.copy(alpha = 0.9f),
            accentDim = dim,
            specularTop = accent.copy(alpha = 0.36f),
            ambientGlow = accent.copy(alpha = 0.20f),
        )
    }
}

/**
 * Extracts a vibrant accent color from the user's current wallpaper on Dispatchers.IO.
 * Zero storage permission required (uses WallpaperManager.getWallpaperColors on API 27+).
 */
fun extractWallpaperAccent(context: Context): Color? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return null
    return runCatching {
        val wm = context.getSystemService(WallpaperManager::class.java) ?: return null
        val wc = wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM) ?: return null
        val picked = wc.secondaryColor ?: wc.primaryColor
        val argb = picked.toArgb()
        val raw = Color(argb)
        // Ensure strong readability against dark obsidian surfaces
        val maxChannel = maxOf(raw.red, raw.green, raw.blue)
        if (maxChannel < 0.45f) {
            val scale = 0.78f / maxChannel.coerceAtLeast(0.15f)
            Color(
                red = (raw.red * scale).coerceIn(0f, 1f),
                green = (raw.green * scale).coerceIn(0f, 1f),
                blue = (raw.blue * scale).coerceIn(0f, 1f),
                alpha = 1f,
            )
        } else {
            raw.copy(alpha = 1f)
        }
    }.getOrNull()
}

val LocalPhantomPalette = compositionLocalOf { ObsidianStealthPalette }
val LocalIsUltraMode = compositionLocalOf { false }
val LocalIconBubbleStyle = compositionLocalOf { IconBubbleStyle.BUBBLE }

/**
 * Adaptive glass surface (Pixel / Nothing-inspired minimalism):
 *  - Lite mode (<=5GB RAM): Faux-glass translucent fill + whisper-thin hairline border (0% GPU blur cost).
 *  - Ultra mode (>=6GB RAM): Lighter translucent tint for crisp frosted depth over wallpaper.
 */
@Composable
fun Modifier.phantomGlassSurface(
    shape: Shape,
    palette: PhantomPalette = LocalPhantomPalette.current,
    isUltra: Boolean = LocalIsUltraMode.current,
    alpha: Float = if (isUltra) 0.56f else 0.78f,
    borderWidth: Dp = 0.65.dp,
): Modifier {
    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            palette.surfaceElevated.copy(alpha = (alpha + 0.05f).coerceAtMost(0.92f)),
            palette.surface.copy(alpha = alpha),
        ),
    )
    val borderBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = if (isUltra) 0.14f else 0.10f),
            Color.White.copy(alpha = 0.04f),
        ),
    )
    return this
        .clip(shape)
        .background(bgBrush)
        .border(borderWidth, borderBrush, shape)
}

/**
 * Clean flagship settings card: soft tonal fill + subtle hairline edge, zero harsh neon borders.
 */
@Composable
fun Modifier.phantomMinimalCard(
    shape: Shape,
    palette: PhantomPalette = LocalPhantomPalette.current,
    isUltra: Boolean = LocalIsUltraMode.current,
): Modifier {
    return this
        .clip(shape)
        .background(palette.surface.copy(alpha = if (isUltra) 0.80f else 0.90f))
        .border(0.6.dp, Color.White.copy(alpha = 0.07f), shape)
}

/**
 * Floating bubble-glass capsule surface: airy translucent depth with dual specular rim highlight
 * for pills, floating chips, docks, and modal cards (zero GPU blur cost on Lite 4GB).
 */
@Composable
fun Modifier.phantomBubbleGlass(
    shape: Shape,
    palette: PhantomPalette = LocalPhantomPalette.current,
    isUltra: Boolean = LocalIsUltraMode.current,
    tintAccent: Boolean = false,
): Modifier {
    val bgBrush = if (tintAccent) {
        Brush.linearGradient(
            colors = listOf(
                palette.accent.copy(alpha = if (isUltra) 0.24f else 0.18f),
                palette.surfaceElevated.copy(alpha = if (isUltra) 0.64f else 0.80f),
            ),
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isUltra) 0.10f else 0.06f),
                palette.surface.copy(alpha = if (isUltra) 0.56f else 0.78f),
                palette.bg.copy(alpha = if (isUltra) 0.44f else 0.68f),
            ),
        )
    }
    val rimBrush = Brush.verticalGradient(
        colors = listOf(
            if (tintAccent) palette.accentBright.copy(alpha = 0.52f) else Color.White.copy(alpha = if (isUltra) 0.28f else 0.18f),
            palette.accent.copy(alpha = if (isUltra) 0.12f else 0.06f),
            Color.White.copy(alpha = 0.04f),
        ),
    )
    return this
        .clip(shape)
        .background(bgBrush)
        .border(0.75.dp, rimBrush, shape)
}

/**
 * Optional decorative ambient blur glow used strictly in Auto-Ultra / forced Ultra mode on API 31+.
 */
fun Modifier.ultraAmbientBlur(
    isUltra: Boolean,
    radiusPx: Float = 28f,
): Modifier {
    if (!isUltra || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return this
    return this.graphicsLayer {
        renderEffect = RenderEffect.createBlurEffect(
            radiusPx,
            radiusPx,
            Shader.TileMode.CLAMP,
        ).asComposeRenderEffect()
    }
}
