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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AnimationSpeed
import com.example.data.AppLanguage
import com.example.data.AppPreferences
import com.example.data.AppPrefsSnapshot
import com.example.data.LocaleHelper
import com.example.data.ThemeMode
import com.example.data.TriggerPosition
import com.example.service.ControlCenterService
import com.example.ui.theme.ExpressiveColorDatabase
import com.example.ui.theme.ExpressivePalette
import com.example.ui.theme.PixelQsThemeTokens
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    prefs: AppPrefsSnapshot,
    onBack: () -> Unit,
    onToggleDynamicWallpaper: (Boolean) -> Unit,
    onToggleAmoledDeepBlack: (Boolean) -> Unit,
    onToggleHolidayDecorations: (Boolean) -> Unit,
    onToggleBlockSystemShade: (Boolean) -> Unit,
    onChangeLanguage: (AppLanguage) -> Unit,
    onChangeThemeMode: (ThemeMode) -> Unit,
    onSelectPalette: (String) -> Unit,
    onChangeTriggerPosition: (TriggerPosition) -> Unit,
    onChangeTriggerHeight: (Int) -> Unit,
    onToggleShowTriggerGuide: (Boolean) -> Unit,
    onChangeTileHeight: (Int) -> Unit,
    onChangeBrightnessHeight: (Int) -> Unit,
    onChangePanelOpacity: (Float) -> Unit,
    onResetPanelOpacity: () -> Unit,
    onChangeTileInactiveOpacity: (Float) -> Unit,
    onResetTileInactiveOpacity: () -> Unit,
    onChangeAnimationSpeed: (AnimationSpeed) -> Unit,
    onResetDimensions: () -> Unit,
    onResetAllSettings: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onRefreshWallpaperNow: () -> Unit,
    onPickWallpaperImage: () -> Unit,
    usingAccessibilityOverlay: Boolean = false,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val tokens = PixelQsThemeTokens.current
    var showResetConfirmDialog by remember { mutableStateOf(false) }
    val darkPreview = when (prefs.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val detectedLang = remember { LocaleHelper.detectedSystemLanguageLabel() }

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
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            // Top Header (clean title — navigation handled by bottom Floating Toolbar)
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                color = tokens.textPrimary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Dynamic Wallpaper switch card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(tokens.surfaceCard)
                    .padding(16.dp)
            ) {
                SettingsSwitchRow(
                    icon = Icons.Rounded.Wallpaper,
                    title = stringResource(R.string.settings_dynamic_wp_title),
                    subtitle = stringResource(R.string.settings_dynamic_wp_desc),
                    checked = prefs.dynamicWallpaperEnabled,
                    onCheckedChange = onToggleDynamicWallpaper,
                    testTag = "switch_dynamic_wallpaper"
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Refresh wallpaper + Image picker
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
                        text = stringResource(R.string.settings_refresh_wp),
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
                        text = stringResource(R.string.settings_pick_image),
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.textPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Block original system shade (clean solid card)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(tokens.surfaceCard)
                    .padding(16.dp)
            ) {
                SettingsSwitchRow(
                    icon = Icons.Rounded.Block,
                    title = stringResource(R.string.settings_block_shade_title),
                    subtitle = stringResource(R.string.settings_block_shade_desc),
                    checked = prefs.blockSystemShade,
                    onCheckedChange = onToggleBlockSystemShade,
                    testTag = "switch_block_system_shade"
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Language selector (clean solid card)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(tokens.surfaceCard)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.tileActive),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = tokens.onTileActive,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.settings_language_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.settings_language_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LanguageChip(
                        label = stringResource(R.string.lang_system_default_fmt, detectedLang),
                        selected = prefs.appLanguage == AppLanguage.SYSTEM,
                        onClick = { onChangeLanguage(AppLanguage.SYSTEM) },
                        testTag = "settings_lang_system"
                    )
                    LanguageChip(
                        label = stringResource(R.string.lang_english),
                        selected = prefs.appLanguage == AppLanguage.EN,
                        onClick = { onChangeLanguage(AppLanguage.EN) },
                        testTag = "settings_lang_en"
                    )
                    LanguageChip(
                        label = stringResource(R.string.lang_portuguese),
                        selected = prefs.appLanguage == AppLanguage.PT,
                        onClick = { onChangeLanguage(AppLanguage.PT) },
                        testTag = "settings_lang_pt"
                    )
                    LanguageChip(
                        label = stringResource(R.string.lang_spanish),
                        selected = prefs.appLanguage == AppLanguage.ES,
                        onClick = { onChangeLanguage(AppLanguage.ES) },
                        testTag = "settings_lang_es"
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Trigger position + adjustable height slider (24dp–64dp, default 40dp) + optional visual guide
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
                        text = stringResource(R.string.settings_trigger_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.tileActive)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${prefs.triggerHeightDp} dp",
                            style = MaterialTheme.typography.labelLarge,
                            color = tokens.onTileActive
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.settings_trigger_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(
                        if (usingAccessibilityOverlay) R.string.settings_trigger_mode_a11y
                        else R.string.settings_trigger_mode_overlay
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (usingAccessibilityOverlay) tokens.accentPrimary else tokens.textSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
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
                                text = stringResource(pos.shortLabelRes),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) tokens.onTileActive else tokens.textSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${stringResource(R.string.settings_trigger_height_label)}: ${prefs.triggerHeightDp}dp",
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = { onChangeTriggerHeight(ControlCenterService.DEFAULT_TRIGGER_HEIGHT_DP) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("trigger_height_default_button")
                    ) {
                        Text(
                            text = stringResource(R.string.settings_trigger_default_40),
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.textPrimary
                        )
                    }
                }
                Slider(
                    value = prefs.triggerHeightDp.toFloat(),
                    onValueChange = { onChangeTriggerHeight(it.roundToInt()) },
                    valueRange = 24f..64f,
                    steps = 39,
                    colors = SliderDefaults.colors(
                        thumbColor = tokens.accentPrimary,
                        activeTrackColor = tokens.accentPrimary,
                        inactiveTrackColor = tokens.tileInactive
                    ),
                    modifier = Modifier.testTag("trigger_height_slider")
                )
                Spacer(modifier = Modifier.height(6.dp))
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
                        .height(prefs.triggerHeightDp.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.surfaceCardElevated),
                    contentAlignment = previewAlignment
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(previewFraction)
                            .height(prefs.triggerHeightDp.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.tileActive),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${stringResource(prefs.triggerPosition.labelRes)} • ${prefs.triggerHeightDp}dp",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.onTileActive,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(tokens.tileInactive)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleShowTriggerGuide(!prefs.showTriggerGuide) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_trigger_guide_title),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = tokens.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.settings_trigger_guide_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Switch(
                        checked = prefs.showTriggerGuide,
                        onCheckedChange = onToggleShowTriggerGuide,
                        thumbContent = if (prefs.showTriggerGuide) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = tokens.tileActive,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        } else null,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = tokens.onTileActive,
                            checkedTrackColor = tokens.tileActive,
                            uncheckedThumbColor = tokens.surfaceCard,
                            uncheckedTrackColor = tokens.tileInactive,
                            uncheckedBorderColor = tokens.outline
                        ),
                        modifier = Modifier.testTag("switch_trigger_visual_guide")
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Solid Appearance selector (System / Light / Dark)
            Text(
                text = stringResource(R.string.settings_appearance_title),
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
                            text = stringResource(mode.labelRes),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) tokens.onTileActive else tokens.textSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Manual Deep Black (AMOLED) right below Solid appearance (clean solid card)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(tokens.surfaceCard)
                    .padding(16.dp)
            ) {
                SettingsSwitchRow(
                    icon = Icons.Rounded.Contrast,
                    title = stringResource(R.string.settings_amoled_title),
                    subtitle = stringResource(R.string.settings_amoled_desc),
                    checked = prefs.amoledDeepBlack,
                    onCheckedChange = onToggleAmoledDeepBlack,
                    testTag = "switch_amoled_deep_black"
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Optional Holiday / Christmas Decorations toggle
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(tokens.surfaceCard)
                    .padding(16.dp)
            ) {
                SettingsSwitchRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = stringResource(R.string.settings_holiday_title),
                    subtitle = stringResource(R.string.settings_holiday_desc),
                    checked = prefs.holidayDecorationsEnabled,
                    onCheckedChange = onToggleHolidayDecorations,
                    testTag = "switch_holiday_decorations"
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Background Opacity card (60%–100%, default 88%) with inline "Restore Default" button
            OpacityControlCard(
                panelOpacity = prefs.panelOpacity,
                onChangePanelOpacity = onChangePanelOpacity,
                onResetPanelOpacity = onResetPanelOpacity
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Inactive Tiles & Unfilled Brightness Track Opacity card (20%–100%, default 70%)
            TileInactiveOpacityCard(
                tileInactiveOpacity = prefs.tileInactiveOpacity,
                onChangeTileInactiveOpacity = onChangeTileInactiveOpacity,
                onResetTileInactiveOpacity = onResetTileInactiveOpacity
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Animation Speed selector (Standard 60 FPS / Fast / Disabled Instant)
            AnimationSpeedCard(
                selectedSpeed = prefs.animationSpeed,
                onSelectSpeed = onChangeAnimationSpeed
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Dimensions / Height customization (Tiles & Brightness Bar — clean solid M3 surface)
            DimensionsCustomizationCard(
                tileHeightDp = prefs.tileHeightDp,
                brightnessHeightDp = prefs.brightnessHeightDp,
                panelOpacity = prefs.panelOpacity,
                tileInactiveOpacity = prefs.tileInactiveOpacity,
                onChangeTileHeight = onChangeTileHeight,
                onChangeBrightnessHeight = onChangeBrightnessHeight,
                onResetDimensions = onResetDimensions
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Backup & Restore (.json) section
            BackupRestoreCard(
                onExportBackup = onExportBackup,
                onImportBackup = onImportBackup
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Manual selector grid of all 24 solid pastel palettes
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.settings_palettes_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary
                )
                Text(
                    text = stringResource(R.string.settings_palettes_hint),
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

            Spacer(modifier = Modifier.height(22.dp))

            // Restore All Default Settings button with confirmation dialog
            OutlinedButton(
                onClick = { showResetConfirmDialog = true },
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("reset_all_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    tint = tokens.textPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.settings_reset_all_button),
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.textPrimary
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Discreet version footer showing exact package version + NOVO badge
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(tokens.surfaceCard)
                        .padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val cleanVersion = stringResource(R.string.splash_version).removePrefix("v")
                    Text(
                        text = "${stringResource(R.string.settings_version_fmt, cleanVersion)} •",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.textSecondary
                    )
                    NewFeatureBadge()
                }
            }

            Spacer(
                modifier = Modifier
                    .navigationBarsPadding()
                    .height(104.dp)
            )
        }
    }

    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            containerColor = tokens.surfaceCard,
            titleContentColor = tokens.textPrimary,
            textContentColor = tokens.textSecondary,
            title = {
                Text(
                    text = stringResource(R.string.settings_reset_all_dialog_title),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.settings_reset_all_dialog_desc),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetConfirmDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_reset_all_cancel),
                        color = tokens.textSecondary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirmDialog = false
                        onResetAllSettings()
                    },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.accentPrimary,
                        contentColor = tokens.onAccentPrimary
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("confirm_reset_all_settings_button")
                ) {
                    Text(text = stringResource(R.string.settings_reset_all_confirm))
                }
            }
        )
    }
}

@Composable
private fun NewFeatureBadge(modifier: Modifier = Modifier) {
    val tokens = PixelQsThemeTokens.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(tokens.accentPrimary)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.badge_new),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = tokens.onAccentPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun OpacityControlCard(
    panelOpacity: Float,
    onChangePanelOpacity: (Float) -> Unit,
    onResetPanelOpacity: () -> Unit
) {
    val tokens = PixelQsThemeTokens.current
    val safeOpacity = panelOpacity.coerceIn(
        AppPreferences.MIN_PANEL_OPACITY,
        AppPreferences.MAX_PANEL_OPACITY
    )
    val opacityPercent = (safeOpacity * 100f).roundToInt()
    val defaultPercent = (AppPreferences.DEFAULT_PANEL_OPACITY * 100f).roundToInt()
    val isDefault = opacityPercent == defaultPercent

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(tokens.surfaceCard)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.tileActive),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Opacity,
                    contentDescription = null,
                    tint = tokens.onTileActive,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.settings_opacity_label),
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary,
                modifier = Modifier.weight(1f)
            )
            NewFeatureBadge()
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(tokens.tileActive)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "$opacityPercent%",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = tokens.onTileActive
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Slider(
                value = opacityPercent.toFloat(),
                onValueChange = { next ->
                    val clampedPct = next.roundToInt().coerceIn(60, 100)
                    onChangePanelOpacity(clampedPct / 100f)
                },
                valueRange = 60f..100f,
                steps = 39,
                colors = SliderDefaults.colors(
                    thumbColor = tokens.accentPrimary,
                    activeTrackColor = tokens.accentPrimary,
                    inactiveTrackColor = tokens.tileInactive
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("slider_panel_opacity")
            )
            OutlinedButton(
                onClick = onResetPanelOpacity,
                enabled = !isDefault,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("reset_opacity_button")
            ) {
                Text(
                    text = stringResource(R.string.settings_opacity_reset),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isDefault) tokens.textSecondary else tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TileInactiveOpacityCard(
    tileInactiveOpacity: Float,
    onChangeTileInactiveOpacity: (Float) -> Unit,
    onResetTileInactiveOpacity: () -> Unit
) {
    val tokens = PixelQsThemeTokens.current
    val safeOpacity = tileInactiveOpacity.coerceIn(
        AppPreferences.MIN_TILE_INACTIVE_OPACITY,
        AppPreferences.MAX_TILE_INACTIVE_OPACITY
    )
    val opacityPercent = (safeOpacity * 100f).roundToInt()
    val defaultPercent = (AppPreferences.DEFAULT_TILE_INACTIVE_OPACITY * 100f).roundToInt()
    val isDefault = opacityPercent == defaultPercent

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(tokens.surfaceCard)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.tileActive),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = tokens.onTileActive,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_tile_opacity_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary
                )
                Text(
                    text = stringResource(R.string.settings_tile_opacity_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(tokens.tileActive)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "$opacityPercent%",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = tokens.onTileActive
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Slider(
                value = opacityPercent.toFloat(),
                onValueChange = { next ->
                    val clampedPct = next.roundToInt().coerceIn(20, 100)
                    onChangeTileInactiveOpacity(clampedPct / 100f)
                },
                valueRange = 20f..100f,
                steps = 79,
                colors = SliderDefaults.colors(
                    thumbColor = tokens.accentPrimary,
                    activeTrackColor = tokens.accentPrimary,
                    inactiveTrackColor = tokens.tileInactive
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("slider_tile_inactive_opacity")
            )
            OutlinedButton(
                onClick = onResetTileInactiveOpacity,
                enabled = !isDefault,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("reset_tile_opacity_button")
            ) {
                Text(
                    text = stringResource(R.string.settings_tile_opacity_reset),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isDefault) tokens.textSecondary else tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AnimationSpeedCard(
    selectedSpeed: AnimationSpeed,
    onSelectSpeed: (AnimationSpeed) -> Unit
) {
    val tokens = PixelQsThemeTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(tokens.surfaceCard)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.tileActive),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Speed,
                    contentDescription = null,
                    tint = tokens.onTileActive,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.settings_anim_speed_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    NewFeatureBadge()
                }
                Text(
                    text = stringResource(R.string.settings_anim_speed_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AnimationSpeed.entries.forEach { speed ->
                val selected = selectedSpeed == speed
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) tokens.tileActive else tokens.surfaceCardElevated)
                        .testTag("anim_speed_${speed.name.lowercase()}")
                        .clickable { onSelectSpeed(speed) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(speed.labelRes),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) tokens.onTileActive else tokens.textPrimary
                    )
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = tokens.onTileActive,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DimensionsCustomizationCard(
    tileHeightDp: Int,
    brightnessHeightDp: Int,
    panelOpacity: Float,
    tileInactiveOpacity: Float,
    onChangeTileHeight: (Int) -> Unit,
    onChangeBrightnessHeight: (Int) -> Unit,
    onResetDimensions: () -> Unit
) {
    val tokens = PixelQsThemeTokens.current
    val safeTileH = tileHeightDp.coerceIn(AppPreferences.MIN_TILE_HEIGHT_DP, AppPreferences.MAX_TILE_HEIGHT_DP)
    val safeBrightH = brightnessHeightDp.coerceIn(
        AppPreferences.MIN_BRIGHTNESS_HEIGHT_DP,
        AppPreferences.MAX_BRIGHTNESS_HEIGHT_DP
    )
    val safeOpacity = panelOpacity.coerceIn(
        AppPreferences.MIN_PANEL_OPACITY,
        AppPreferences.MAX_PANEL_OPACITY
    )
    val safeTileOpacity = tileInactiveOpacity.coerceIn(
        AppPreferences.MIN_TILE_INACTIVE_OPACITY,
        AppPreferences.MAX_TILE_INACTIVE_OPACITY
    )
    val isDefault = safeTileH == AppPreferences.DEFAULT_TILE_HEIGHT_DP &&
        safeBrightH == AppPreferences.DEFAULT_BRIGHTNESS_HEIGHT_DP

    val tileCorner = (safeTileH * 0.34f).coerceIn(16f, 26f).dp
    val brightnessOuterCorner = 12.dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(tokens.surfaceCard)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.tileActive),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = tokens.onTileActive,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_dimensions_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary
                )
                Text(
                    text = stringResource(R.string.settings_dimensions_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }
        }

        // Slider 1: Tiles & Pills Height (48dp - 84dp, default 64dp)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.settings_tile_height_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(tokens.tileActive)
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "${safeTileH}dp",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.onTileActive
                    )
                }
            }
            Slider(
                value = safeTileH.toFloat(),
                onValueChange = { onChangeTileHeight(it.roundToInt()) },
                valueRange = AppPreferences.MIN_TILE_HEIGHT_DP.toFloat()..AppPreferences.MAX_TILE_HEIGHT_DP.toFloat(),
                steps = AppPreferences.MAX_TILE_HEIGHT_DP - AppPreferences.MIN_TILE_HEIGHT_DP - 1,
                colors = SliderDefaults.colors(
                    thumbColor = tokens.accentPrimary,
                    activeTrackColor = tokens.accentPrimary,
                    inactiveTrackColor = tokens.tileInactive
                ),
                modifier = Modifier.testTag("slider_tile_height")
            )
        }

        // Slider 2: Brightness Bar Height (28dp - 60dp, default 40dp)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.settings_brightness_height_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(tokens.tileActive)
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "${safeBrightH}dp",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.onTileActive
                    )
                }
            }
            Slider(
                value = safeBrightH.toFloat(),
                onValueChange = { onChangeBrightnessHeight(it.roundToInt()) },
                valueRange = AppPreferences.MIN_BRIGHTNESS_HEIGHT_DP.toFloat()..AppPreferences.MAX_BRIGHTNESS_HEIGHT_DP.toFloat(),
                steps = AppPreferences.MAX_BRIGHTNESS_HEIGHT_DP - AppPreferences.MIN_BRIGHTNESS_HEIGHT_DP - 1,
                colors = SliderDefaults.colors(
                    thumbColor = tokens.accentPrimary,
                    activeTrackColor = tokens.accentPrimary,
                    inactiveTrackColor = tokens.tileInactive
                ),
                modifier = Modifier.testTag("slider_brightness_height")
            )
        }

        // Live translucent miniature preview
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(tokens.panelBackground.copy(alpha = safeOpacity))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(2f)
                        .height(safeTileH.dp)
                        .clip(RoundedCornerShape(tileCorner))
                        .background(tokens.tileActive)
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Wifi,
                            contentDescription = null,
                            tint = tokens.onTileActive,
                            modifier = Modifier.size((safeTileH * 0.34f).coerceIn(20f, 26f).dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.tile_wifi),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = tokens.onTileActive,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${safeTileH}dp",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.onTileActive,
                                maxLines = 1
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(safeTileH.dp)
                        .clip(RoundedCornerShape((safeTileH / 2f).coerceAtLeast(24f).dp))
                        .background(tokens.overlayTileInactive.copy(alpha = safeTileOpacity)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Contrast,
                        contentDescription = null,
                        tint = tokens.overlayOnTileInactive,
                        modifier = Modifier.size((safeTileH * 0.34f).coerceIn(20f, 26f).dp)
                    )
                }
            }

            // Live brightness slider preview (Android 16 QPR1 protruding vertical pill thumb)
            val previewBarH = safeBrightH.dp
            val previewThumbH = (safeBrightH + 12).dp
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(previewThumbH),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(0.62f)
                            .height(previewBarH)
                            .clip(
                                RoundedCornerShape(
                                    topStart = brightnessOuterCorner,
                                    bottomStart = brightnessOuterCorner,
                                    topEnd = 4.dp,
                                    bottomEnd = 4.dp
                                )
                            )
                            .background(tokens.sliderActive)
                    )
                    Spacer(modifier = Modifier.width(3.5.dp))
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(previewThumbH)
                            .clip(RoundedCornerShape(50))
                            .background(tokens.sliderThumb)
                    )
                    Spacer(modifier = Modifier.width(3.5.dp))
                    Box(
                        modifier = Modifier
                            .weight(0.38f)
                            .height(previewBarH)
                            .clip(
                                RoundedCornerShape(
                                    topStart = 4.dp,
                                    bottomStart = 4.dp,
                                    topEnd = brightnessOuterCorner,
                                    bottomEnd = brightnessOuterCorner
                                )
                            )
                            .background(tokens.overlayTileInactive.copy(alpha = safeTileOpacity))
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.BrightnessMedium,
                    contentDescription = null,
                    tint = tokens.onTileActive,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = (safeBrightH * 0.28f).coerceIn(10f, 16f).dp)
                        .size((safeBrightH * 0.48f).coerceIn(16f, 24f).dp)
                )
            }
        }

        // Reset button
        OutlinedButton(
            onClick = onResetDimensions,
            enabled = !isDefault,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .align(Alignment.End)
                .heightIn(min = 48.dp)
                .testTag("reset_dimensions_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.RestartAlt,
                contentDescription = null,
                tint = if (isDefault) tokens.textSecondary else tokens.textPrimary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.settings_dimensions_reset),
                style = MaterialTheme.typography.labelLarge,
                color = if (isDefault) tokens.textSecondary else tokens.textPrimary
            )
        }
    }
}

@Composable
private fun BackupRestoreCard(
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit
) {
    val tokens = PixelQsThemeTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(tokens.surfaceCard)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.tileActive),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SaveAlt,
                    contentDescription = null,
                    tint = tokens.onTileActive,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.settings_backup_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    NewFeatureBadge()
                }
                Text(
                    text = stringResource(R.string.settings_backup_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onExportBackup,
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.tileActive,
                    contentColor = tokens.onTileActive
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("backup_export_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.FileDownload,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.settings_backup_export),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            OutlinedButton(
                onClick = onImportBackup,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("backup_import_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.FileUpload,
                    contentDescription = null,
                    tint = tokens.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.settings_backup_import),
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LanguageChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val tokens = PixelQsThemeTokens.current
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) tokens.tileActive else tokens.surfaceCardElevated)
            .testTag(testTag)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = tokens.onTileActive,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) tokens.onTileActive else tokens.textPrimary
        )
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
            thumbContent = if (checked) {
                {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = tokens.tileActive,
                        modifier = Modifier.size(SwitchDefaults.IconSize)
                    )
                }
            } else null,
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
                            contentDescription = null,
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
