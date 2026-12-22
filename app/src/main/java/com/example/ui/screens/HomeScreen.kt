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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SwipeDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppPrefsSnapshot
import com.example.ui.components.SantaHatBadge
import com.example.ui.theme.PixelQsThemeTokens

/**
 * Clean Essentials-style Home Screen:
 * - No top-right gear icon (moved to bottom Floating Toolbar)
 * - No permissions checklist (moved to fullscreen automatic gate)
 * - Personalized greeting with optional festive Santa hat on the first letter
 * - Persistent service card (with subtle holiday accent when enabled)
 * - Blocking notice card and Control Center preview button
 */
@Composable
fun HomeScreen(
    prefs: AppPrefsSnapshot,
    serviceRunning: Boolean,
    onToggleService: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = PixelQsThemeTokens.current
    val holidayOn = prefs.holidayDecorationsEnabled
    val greetingText = if (prefs.userName.isNotBlank()) {
        stringResource(R.string.home_greeting_named, prefs.userName)
    } else {
        stringResource(R.string.home_greeting_default)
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
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            // Personalized Greeting with optional tiny tilted Santa hat on first letter
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.padding(top = if (holidayOn) 14.dp else 0.dp)) {
                    Text(
                        text = greetingText,
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                        color = tokens.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("home_greeting_text")
                    )
                    if (holidayOn) {
                        SantaHatBadge(
                            tiltDegrees = -22f,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .size(28.dp)
                                .graphicsLayer {
                                    translationX = (-8).dp.toPx()
                                    translationY = (-16).dp.toPx()
                                }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 1. Highlighted Main Service Switch Card (M3E check-mark thumb + subtle optional holiday accent)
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

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(serviceCardColor)
                    .clickable { onToggleService(!serviceRunning) }
            ) {
                if (holidayOn) {
                    // Subtle festive top-right dot garland accent
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 12.dp, end = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFD62828).copy(alpha = 0.85f))
                        )
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF2D936C).copy(alpha = 0.85f))
                        )
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFF4A261).copy(alpha = 0.90f))
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        if (holidayOn) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(bottom = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (serviceRunning) serviceTextColor else tokens.accentPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(R.string.splash_holiday_greeting),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (serviceRunning) serviceTextColor.copy(alpha = 0.9f) else tokens.accentPrimary
                                )
                            }
                        }
                        Text(
                            text = stringResource(
                                if (serviceRunning) R.string.home_service_active
                                else R.string.home_service_inactive
                            ),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = serviceTextColor
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (serviceRunning)
                                stringResource(
                                    R.string.home_service_active_desc,
                                    stringResource(prefs.triggerPosition.shortLabelRes),
                                    prefs.triggerHeightDp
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
                        .padding(top = 14.dp)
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

            Spacer(modifier = Modifier.height(16.dp))

            // Instant Preview Button (2 pulls)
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
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.accentPrimary,
                    contentColor = tokens.onAccentPrimary
                ),
                interactionSource = previewInteraction,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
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

            // Clearance for the bottom Floating Toolbar
            Spacer(
                modifier = Modifier
                    .navigationBarsPadding()
                    .height(104.dp)
            )
        }
    }
}
