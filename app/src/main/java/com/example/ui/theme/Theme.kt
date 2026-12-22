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

val PixelShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

private val AmoledBlack = Color(0xFF000000)
private val AmoledCard = Color(0xFF141416)
private val AmoledCardElevated = Color(0xFF1E1E20)
private val AmoledTileInactive = Color(0xFF212124)
private val AmoledOverlayTileInactive = Color(0xCC1F1F22)

@Composable
fun PixelQsTheme(
    palette: ExpressivePalette = ExpressiveColorDatabase.defaultPalette,
    darkTheme: Boolean = isSystemInDarkTheme(),
    amoledDeepBlack: Boolean = false,
    content: @Composable () -> Unit
) {
    val baseTokens = palette.tokens(darkTheme)
    // Pure #000000 AMOLED applies ONLY when darkTheme is active AND manual switch is enabled
    val tokens = if (darkTheme && amoledDeepBlack) {
        baseTokens.copy(
            panelBackground = AmoledBlack,
            surfaceCard = AmoledCard,
            surfaceCardElevated = AmoledCardElevated,
            tileInactive = AmoledTileInactive,
            overlayTileInactive = AmoledOverlayTileInactive,
            overlayOnTileInactive = Color(0xFFFFFFFF),
            sliderInactive = AmoledOverlayTileInactive,
            statusBarTint = AmoledBlack,
            outline = Color(0xFF343438)
        )
    } else {
        baseTokens
    }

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
