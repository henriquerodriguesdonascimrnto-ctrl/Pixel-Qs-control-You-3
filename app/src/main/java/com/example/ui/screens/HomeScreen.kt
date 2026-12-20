package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwipeDown
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppPrefsSnapshot
import com.example.data.BatteryState
import com.example.data.PermissionStatus
import com.example.ui.theme.ExpressiveColorDatabase
import com.example.ui.theme.PixelQsThemeTokens

@Composable
fun HomeScreen(
    prefs: AppPrefsSnapshot,
    serviceRunning: Boolean,
    battery: BatteryState,
    permissions: PermissionStatus,
    wallpaperAccessible: Boolean,
    onToggleService: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPreview: () -> Unit,
    onGrantOverlay: () -> Unit,
    onGrantWriteSettings: () -> Unit,
    onGrantNotifications: () -> Unit,
    onPickWallpaperImage: () -> Unit,
    onGrantAccessibility: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = PixelQsThemeTokens.current
    val palette = ExpressiveColorDatabase.getById(prefs.activePaletteId)
    val isColorPaused = prefs.pauseAtLowBatteryEnabled && battery.isLowAndNotCharging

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
            // Top bar: title + Settings Gear icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pixel Qs control You 3",
                        style = MaterialTheme.typography.headlineMedium,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Central em 2 estágios • Material 3 Expressive",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(tokens.surfaceCard),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Abrir configurações",
                            tint = tokens.textPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 1. Highlighted Main Service Switch Card (100% solid)
            val serviceCardColor by animateColorAsState(
                targetValue = if (serviceRunning) tokens.tileActive else tokens.surfaceCard,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "service_card_bg"
            )
            val serviceTextColor by animateColorAsState(
                targetValue = if (serviceRunning) tokens.onTileActive else tokens.textPrimary,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "service_card_fg"
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(serviceCardColor)
                    .clickable { onToggleService(!serviceRunning) }
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (serviceRunning) "Serviço persistente ativo" else "Ativar central de controle",
                        style = MaterialTheme.typography.titleLarge,
                        color = serviceTextColor
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (serviceRunning)
                            "Gesto de ${prefs.gestureHeightDp}dp (${prefs.triggerPosition.shortLabel}) ativo no topo"
                        else
                            "Toque para iniciar o serviço em segundo plano",
                        style = MaterialTheme.typography.bodyMedium,
                        color = serviceTextColor
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = serviceRunning,
                    onCheckedChange = onToggleService,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = tokens.tileActive,
                        checkedTrackColor = tokens.onTileActive,
                        uncheckedThumbColor = tokens.surfaceCard,
                        uncheckedTrackColor = tokens.tileInactive,
                        uncheckedBorderColor = tokens.outline
                    ),
                    modifier = Modifier.testTag("main_service_switch")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Instant Preview Button for testing Stage 1 & Stage 2 right away
            val previewInteraction = remember { MutableInteractionSource() }
            val previewPressed by previewInteraction.collectIsPressedAsState()
            val previewScale by animateFloatAsState(
                targetValue = if (previewPressed) 0.96f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "preview_btn_scale"
            )
            Button(
                onClick = onOpenPreview,
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.accentPrimary,
                    contentColor = tokens.onAccentPrimary
                ),
                interactionSource = previewInteraction,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .graphicsLayer {
                        scaleX = previewScale
                        scaleY = previewScale
                    }
                    .testTag("open_preview_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwipeDown,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Abrir prévia da Central (2 puxadas)",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 2. Solid Card: Active Color Palette + Battery Saver Status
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(tokens.tileActive),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = tokens.onTileActive,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Paleta ativa",
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.textSecondary
                            )
                            Text(
                                text = palette.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = tokens.textPrimary
                            )
                        }
                    }

                    // Solid pastel preview swatch dots
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(tokens.tileActive)
                        )
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(tokens.accentPrimary)
                        )
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(tokens.tileInactive)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Battery Saver <=20% rule status pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            if (isColorPaused) tokens.dangerContainer else tokens.surfaceCardElevated
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = when {
                                battery.isCharging -> Icons.Rounded.BatteryChargingFull
                                isColorPaused -> Icons.Rounded.BatterySaver
                                else -> Icons.Rounded.BatteryStd
                            },
                            contentDescription = null,
                            tint = if (isColorPaused) tokens.onDangerContainer else tokens.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = when {
                                    isColorPaused -> "AMOLED #000000 + Economia (≤ 20%)"
                                    !prefs.dynamicWallpaperEnabled -> "Modo manual fixo"
                                    battery.isCharging -> "Carregando • Cor automática ativa"
                                    else -> "Cor automática ativa (${battery.levelPercent}%)"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isColorPaused) tokens.onDangerContainer else tokens.textPrimary
                            )
                            Text(
                                text = if (isColorPaused)
                                    "Animações reduzidas e troca de cor pausada até carregar ou passar de 20%."
                                else
                                    "AMOLED ≤ 20% e pausa de cor: ${if (prefs.pauseAtLowBatteryEnabled) "ligada" else "desligada"}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isColorPaused) tokens.onDangerContainer else tokens.textSecondary
                            )
                        }
                    }
                    Text(
                        text = "${battery.levelPercent}%",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isColorPaused) tokens.onDangerContainer else tokens.textPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 3. Permissions Checklist
            Text(
                text = "Permissões necessárias",
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PermissionChecklistRow(
                    icon = Icons.Rounded.Layers,
                    title = "Sobrepor a outros apps",
                    subtitle = "Permite a barra de gesto e a central sobre qualquer tela",
                    granted = permissions.overlayGranted,
                    onClick = onGrantOverlay,
                    testTag = "perm_overlay_row"
                )
                PermissionChecklistRow(
                    icon = Icons.Rounded.Tune,
                    title = "Modificar configurações",
                    subtitle = "Controla brilho real da tela e rotação automática",
                    granted = permissions.writeSettingsGranted,
                    onClick = onGrantWriteSettings,
                    testTag = "perm_write_settings_row"
                )
                PermissionChecklistRow(
                    icon = Icons.Rounded.Notifications,
                    title = "Acesso às notificações",
                    subtitle = "Exibe e dispensa notificações reais no Estágio 1",
                    granted = permissions.notificationListenerGranted,
                    onClick = onGrantNotifications,
                    testTag = "perm_notifications_row"
                )
                PermissionChecklistRow(
                    icon = Icons.Rounded.PhotoLibrary,
                    title = "Armazenamento / Papel de parede",
                    subtitle = if (wallpaperAccessible)
                        "Leitura automática ativa • Toque para escolher imagem"
                    else
                        "Toque para selecionar imagem do papel de parede",
                    granted = wallpaperAccessible,
                    onClick = onPickWallpaperImage,
                    testTag = "perm_wallpaper_row"
                )
                PermissionChecklistRow(
                    icon = Icons.Rounded.AccessibilityNew,
                    title = "Acessibilidade (Opcional)",
                    subtitle = "Recolhe a barra original, captura tela e menu energia",
                    granted = permissions.accessibilityGranted,
                    onClick = onGrantAccessibility,
                    testTag = "perm_accessibility_row"
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun PermissionChecklistRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val tokens = PixelQsThemeTokens.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(tokens.surfaceCard)
            .testTag(testTag)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (granted) tokens.tileActive else tokens.tileInactive),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (granted) tokens.onTileActive else tokens.onTileInactive,
                modifier = Modifier.size(21.dp)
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
                color = tokens.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = if (granted) "Concedida" else "Pendente",
            tint = if (granted) tokens.accentPrimary else tokens.textSecondary,
            modifier = Modifier.size(22.dp)
        )
        if (!granted) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = tokens.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
