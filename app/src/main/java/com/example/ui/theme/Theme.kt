package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.IconBubbleStyle
import com.example.data.LuxuryThemeOption

private val PhantomShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun PhantomLauncherTheme(
    themeOption: LuxuryThemeOption = LuxuryThemeOption.OBSIDIAN_STEALTH,
    wallpaperAccentColor: Color? = null,
    isUltraMode: Boolean = false,
    iconBubbleStyle: IconBubbleStyle = IconBubbleStyle.BUBBLE,
    content: @Composable () -> Unit,
) {
    val palette = remember(themeOption, wallpaperAccentColor) {
        resolveLuxuryPalette(themeOption, wallpaperAccentColor)
    }

    val colorScheme = remember(palette) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.bg,
            primaryContainer = palette.accentDim,
            onPrimaryContainer = palette.accentBright,
            secondary = palette.secondary,
            onSecondary = palette.bg,
            secondaryContainer = palette.secondaryDim,
            onSecondaryContainer = palette.textPrimary,
            tertiary = PhantomEmerald,
            onTertiary = palette.bg,
            tertiaryContainer = PhantomEmeraldDim,
            onTertiaryContainer = PhantomEmerald,
            error = PhantomCrimson,
            onError = palette.bg,
            errorContainer = PhantomCrimsonDim,
            onErrorContainer = PhantomCrimson,
            background = palette.bg,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            outlineVariant = palette.borderSubtle,
        )
    }

    CompositionLocalProvider(
        LocalPhantomPalette provides palette,
        LocalIsUltraMode provides isUltraMode,
        LocalIconBubbleStyle provides iconBubbleStyle,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PhantomTypography,
            shapes = PhantomShapes,
            content = content,
        )
    }
}
