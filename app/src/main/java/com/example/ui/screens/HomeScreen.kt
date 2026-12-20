package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Notifications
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppPrefsSnapshot
import com.example.data.PermissionStatus
import com.example.service.ControlCenterService
import com.example.ui.theme.PixelQsThemeTokens

@Composable
fun HomeScreen(
    prefs: AppPrefsSnapshot,
    serviceRunning: Boolean,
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
    val context = LocalContext.current
    val statusBarHeightDp = remember(context) {
        ControlCenterService.readSystemStatusBarHeightDp(context)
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
            // Top bar: title + Settings Gear icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.app_subtitle),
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
                            contentDescription = stringResource(R.string.home_settings_cd),
                            tint = tokens.textPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 1. Highlighted Main Service Switch Card (M3E check-mark thumb)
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
                        text = stringResource(
                            if (serviceRunning) R.string.home_service_active
                            else R.string.home_service_inactive
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        color = serviceTextColor
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (serviceRunning)
                            stringResource(
                                R.string.home_service_active_desc,
                                stringResource(prefs.triggerPosition.shortLabelRes),
                                statusBarHeightDp
                            )
                        else
                            stringResource(R.string.home_service_inactive_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = serviceTextColor
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = serviceRunning,
                    onCheckedChange = onToggleService,
                    thumbContent = if (serviceRunning) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = tokens.onTileActive,
                                modifier = Modifier.size(SwitchDefaults.IconSize)
                            )
                        }
                    } else null,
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

            // Discreet warning notice shown when active + native shade blocking enabled
            AnimatedVisibility(
                visible = serviceRunning && prefs.blockSystemShade,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(tokens.secondaryContainer)
                        .testTag("home_block_warning_card")
                        .clickable(onClick = onOpenSettings)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = tokens.textPrimary,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.home_block_warning),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Instant Preview Button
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
                    text = stringResource(R.string.home_preview_button),
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Required Permissions Checklist
            Text(
                text = stringResource(R.string.home_permissions_title),
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PermissionChecklistRow(
                    icon = Icons.Rounded.Layers,
                    title = stringResource(R.string.perm_overlay_title),
                    subtitle = stringResource(R.string.perm_overlay_desc),
                    granted = permissions.overlayGranted,
                    onClick = onGrantOverlay,
                    testTag = "perm_overlay_row"
                )
                PermissionChecklistRow(
                    icon = Icons.Rounded.Tune,
                    title = stringResource(R.string.perm_write_title),
                    subtitle = stringResource(R.string.perm_write_desc),
                    granted = permissions.writeSettingsGranted,
                    onClick = onGrantWriteSettings,
                    testTag = "perm_write_settings_row"
                )
                PermissionChecklistRow(
                    icon = Icons.Rounded.Notifications,
                    title = stringResource(R.string.perm_notif_title),
                    subtitle = stringResource(R.string.perm_notif_desc),
                    granted = permissions.notificationListenerGranted,
                    onClick = onGrantNotifications,
                    testTag = "perm_notifications_row"
                )
                PermissionChecklistRow(
                    icon = Icons.Rounded.PhotoLibrary,
                    title = stringResource(R.string.perm_wallpaper_title),
                    subtitle = stringResource(
                        if (wallpaperAccessible) R.string.perm_wallpaper_desc_ok
                        else R.string.perm_wallpaper_desc_pick
                    ),
                    granted = wallpaperAccessible,
                    onClick = onPickWallpaperImage,
                    testTag = "perm_wallpaper_row"
                )
                PermissionChecklistRow(
                    icon = Icons.Rounded.AccessibilityNew,
                    title = stringResource(R.string.perm_access_title),
                    subtitle = stringResource(R.string.perm_access_desc),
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
            contentDescription = stringResource(if (granted) R.string.perm_granted_cd else R.string.perm_pending_cd),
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
