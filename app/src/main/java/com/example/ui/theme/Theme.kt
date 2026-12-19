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
import androidx.compose.ui.unit.dp

val LocalExpressiveTokens = staticCompositionLocalOf {
    ExpressiveColorDatabase.defaultPalette.light
}

val PixelShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun PixelQsTheme(
    palette: ExpressivePalette = ExpressiveColorDatabase.defaultPalette,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val tokens = palette.tokens(darkTheme)
    val colorScheme = if (darkTheme) {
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

    CompositionLocalProvider(LocalExpressiveTokens provides tokens) {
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
}
