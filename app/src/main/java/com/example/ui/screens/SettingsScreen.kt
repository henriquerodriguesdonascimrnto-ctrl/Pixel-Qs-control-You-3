package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppPrefsSnapshot
import com.example.data.SplashDurationOption
import com.example.data.ThemeMode
import com.example.data.TriggerPosition
import com.example.ui.theme.ExpressiveColorDatabase
import com.example.ui.theme.ExpressivePalette
import com.example.ui.theme.PixelQsThemeTokens
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    prefs: AppPrefsSnapshot,
    onBack: () -> Unit,
    onToggleDynamicWallpaper: (Boolean) -> Unit,
    onTogglePauseAtLowBattery: (Boolean) -> Unit,
    onChangeThemeMode: (ThemeMode) -> Unit,
    onChangeSplashDuration: (SplashDurationOption) -> Unit,
    onSelectPalette: (String) -> Unit,
    onChangeGestureHeight: (Int) -> Unit,
    onChangeTriggerPosition: (TriggerPosition) -> Unit,
    onRefreshWallpaperNow: () -> Unit,
    onPickWallpaperImage: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val tokens = PixelQsThemeTokens.current
    val darkPreview = when (prefs.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.panelBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            // Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(tokens.surfaceCard),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Voltar",
                            tint = tokens.textPrimary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Configurações",
                    style = MaterialTheme.typography.headlineMedium,
                    color = tokens.textPrimary
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 1. Dynamic Wallpaper & 20% Battery Rule switches
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(tokens.surfaceCard)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SettingsSwitchRow(
                    icon = Icons.Rounded.Wallpaper,
                    title = "Cor Dinâmica Automática (Wallpaper)",
                    subtitle = "Extrai a cor dominante (64×64px) ao trocar o papel de parede",
                    checked = prefs.dynamicWallpaperEnabled,
                    onCheckedChange = onToggleDynamicWallpaper,
                    testTag = "switch_dynamic_wallpaper"
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(tokens.tileInactive)
                )
                SettingsSwitchRow(
                    icon = Icons.Rounded.BatterySaver,
                    title = "Economia de bateria em ≤ 20%",
                    subtitle = "Ativa fundo preto AMOLED (#000000), reduz animações e pausa a cor automática",
                    checked = prefs.pauseAtLowBatteryEnabled,
                    onCheckedChange = onTogglePauseAtLowBattery,
                    testTag = "switch_pause_low_battery"
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Force refresh wallpaper + Photo Picker fallback
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onRefreshWallpaperNow,
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.tileActive,
                        contentColor = tokens.onTileActive
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("refresh_wallpaper_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Atualizar wallpaper",
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = onPickWallpaperImage,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .heightIn(min = 50.dp)
                        .testTag("pick_image_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        tint = tokens.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Imagem",
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.textPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Gesture height adjustment
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(tokens.surfaceCard)
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Barra de gatilho no topo",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.tileActive)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${prefs.gestureHeightDp} dp",
                            style = MaterialTheme.typography.labelLarge,
                            color = tokens.onTileActive
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Escolha a posição e a altura (28dp a 56dp) da zona invisível de puxar a Central.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                // Trigger bar position selector: Largura total / Lado esquerdo 50% / Lado direito 50%
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(tokens.surfaceCardElevated)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TriggerPosition.entries.forEach { pos ->
                        val selected = prefs.triggerPosition == pos
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) tokens.tileActive else tokens.surfaceCardElevated)
                                .testTag("trigger_pos_${pos.name.lowercase()}")
                                .clickable { onChangeTriggerPosition(pos) }
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = pos.shortLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) tokens.onTileActive else tokens.textSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Slider(
                    value = prefs.gestureHeightDp.toFloat(),
                    onValueChange = { onChangeGestureHeight(it.roundToInt()) },
                    valueRange = 28f..56f,
                    steps = 27,
                    colors = SliderDefaults.colors(
                        thumbColor = tokens.accentPrimary,
                        activeTrackColor = tokens.accentPrimary,
                        inactiveTrackColor = tokens.tileInactive
                    ),
                    modifier = Modifier.testTag("gesture_height_slider")
                )
                // Live preview strip showing exact configured position & dp height
                val previewAlignment = when (prefs.triggerPosition) {
                    TriggerPosition.FULL -> Alignment.Center
                    TriggerPosition.LEFT_HALF -> Alignment.CenterStart
                    TriggerPosition.RIGHT_HALF -> Alignment.CenterEnd
                }
                val previewFraction = when (prefs.triggerPosition) {
                    TriggerPosition.FULL -> 1f
                    TriggerPosition.LEFT_HALF, TriggerPosition.RIGHT_HALF -> 0.5f
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(prefs.gestureHeightDp.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.surfaceCardElevated),
                    contentAlignment = previewAlignment
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(previewFraction)
                            .height(prefs.gestureHeightDp.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.tileActive),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${prefs.triggerPosition.label} • ${prefs.gestureHeightDp}dp",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.onTileActive,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Theme mode switcher (Sistema / Claro / Escuro)
            Text(
                text = "Aparência sólida",
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(tokens.surfaceCard)
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ThemeMode.entries.forEach { mode ->
                    val selected = prefs.themeMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) tokens.tileActive else tokens.surfaceCard)
                            .testTag("theme_mode_${mode.name.lowercase()}")
                            .clickable { onChangeThemeMode(mode) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) tokens.onTileActive else tokens.textSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Splash screen duration selector (2s / 5s default = 5500ms / 8s)
            Text(
                text = "Duração da animação inicial",
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(tokens.surfaceCard)
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SplashDurationOption.entries.forEach { option ->
                    val selected = prefs.splashDuration == option
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) tokens.tileActive else tokens.surfaceCard)
                            .testTag("splash_duration_${option.name.lowercase()}")
                            .clickable { onChangeSplashDuration(option) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (option == SplashDurationOption.MEDIUM) "${option.label} (padrão)" else option.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) tokens.onTileActive else tokens.textSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 3. Manual selector grid of all 24 pastel palettes
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "24 Paletas Pastéis Sólidas",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary
                )
                Text(
                    text = "Toque p/ aplicar",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary
                )
            }

            val rows = remember { ExpressiveColorDatabase.palettes.chunked(3) }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { rowPalettes ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowPalettes.forEach { palette ->
                            PaletteSwatchCard(
                                palette = palette,
                                darkPreview = darkPreview,
                                selected = palette.id == prefs.activePaletteId,
                                onClick = { onSelectPalette(palette.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(3 - rowPalettes.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val tokens = PixelQsThemeTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (checked) tokens.tileActive else tokens.tileInactive),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) tokens.onTileActive else tokens.onTileInactive,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = tokens.onTileActive,
                checkedTrackColor = tokens.tileActive,
                uncheckedThumbColor = tokens.surfaceCard,
                uncheckedTrackColor = tokens.tileInactive,
                uncheckedBorderColor = tokens.outline
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun PaletteSwatchCard(
    palette: ExpressivePalette,
    darkPreview: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appTokens = PixelQsThemeTokens.current
    val preview = palette.tokens(darkPreview)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "palette_bounce"
    )

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(20.dp))
            .background(appTokens.surfaceCard)
            .then(
                if (selected) Modifier.border(
                    width = 2.5.dp,
                    color = appTokens.accentPrimary,
                    shape = RoundedCornerShape(20.dp)
                ) else Modifier
            )
            .testTag("palette_${palette.id}")
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Solid miniature Control Center tile preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(preview.panelBackground)
                .padding(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1.3f)
                        .height(30.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(preview.tileActive),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selecionada",
                            tint = preview.onTileActive,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(preview.tileInactive)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = palette.name,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = appTokens.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
