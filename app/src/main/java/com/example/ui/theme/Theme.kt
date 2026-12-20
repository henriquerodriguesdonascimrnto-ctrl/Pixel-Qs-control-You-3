package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalExpressiveTokens = staticCompositionLocalOf {
    ExpressiveColorDatabase.defaultPalette.light
}

/**
 * When battery is <= 20% and not charging (with battery-saver rule enabled),
 * animations are reduced and AMOLED pure black (#000000) background is activated.
 */
val LocalReducedMotion = staticCompositionLocalOf { false }

val PixelShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

private val AmoledBlack = Color(0xFF000000)
private val AmoledCard = Color(0xFF141416)
private val AmoledCardElevated = Color(0xFF1E1E22)
private val AmoledTileInactive = Color(0xFF202025)

@Composable
fun PixelQsTheme(
    palette: ExpressivePalette = ExpressiveColorDatabase.defaultPalette,
    darkTheme: Boolean = isSystemInDarkTheme(),
    amoledLowBatteryMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val effectiveDark = darkTheme || amoledLowBatteryMode
    val baseTokens = palette.tokens(effectiveDark)
    val tokens = if (amoledLowBatteryMode) {
        baseTokens.copy(
            panelBackground = AmoledBlack,
            surfaceCard = AmoledCard,
            surfaceCardElevated = AmoledCardElevated,
            tileInactive = AmoledTileInactive,
            sliderInactive = AmoledTileInactive,
            statusBarTint = AmoledBlack,
            outline = Color(0xFF34343C)
        )
    } else {
        baseTokens
    }

    val colorScheme = if (effectiveDark) {
        darkColorScheme(
            primary = tokens.accentPrimary,
            onPrimary = tokens.onAccentPrimary,
            primaryContainer = tokens.tileActive,
            onPrimaryContainer = tokens.onTileActive,
            secondary = tokens.tileActive,
            onSecondary = tokens.onTileActive,
            secondaryContainer = tokens.secondaryContainer,
            onSecondaryContainer = tokens.onSecondaryContainer,
            background = tokens.panelBackground,
            onBackground = tokens.textPrimary,
            surface = tokens.surfaceCard,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.tileInactive,
            onSurfaceVariant = tokens.textSecondary,
            outline = tokens.outline,
            errorContainer = tokens.dangerContainer,
            onErrorContainer = tokens.onDangerContainer
        )
    } else {
        lightColorScheme(
            primary = tokens.accentPrimary,
            onPrimary = tokens.onAccentPrimary,
            primaryContainer = tokens.tileActive,
            onPrimaryContainer = tokens.onTileActive,
            secondary = tokens.tileActive,
            onSecondary = tokens.onTileActive,
            secondaryContainer = tokens.secondaryContainer,
            onSecondaryContainer = tokens.onSecondaryContainer,
            background = tokens.panelBackground,
            onBackground = tokens.textPrimary,
            surface = tokens.surfaceCard,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.tileInactive,
            onSurfaceVariant = tokens.textSecondary,
            outline = tokens.outline,
            errorContainer = tokens.dangerContainer,
            onErrorContainer = tokens.onDangerContainer
        )
    }

    CompositionLocalProvider(
        LocalExpressiveTokens provides tokens,
        LocalReducedMotion provides amoledLowBatteryMode
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PixelTypography,
            shapes = PixelShapes,
            content = content
        )
    }
}

object PixelQsThemeTokens {
    val current: ExpressiveColorTokens
        @Composable get() = LocalExpressiveTokens.current

    val reducedMotion: Boolean
        @Composable get() = LocalReducedMotion.current
}
