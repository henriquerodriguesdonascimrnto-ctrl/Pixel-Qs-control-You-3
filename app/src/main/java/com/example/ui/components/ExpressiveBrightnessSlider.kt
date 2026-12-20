package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.BrightnessLow
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.PixelQsThemeTokens
import kotlin.math.roundToInt

/**
 * Android 16 QPR1 rectangular Material 3 Expressive brightness slider:
 * - Outer corners: RoundedCornerShape(14.dp)
 * - Inner corners next to central divider: 4.dp
 * - Vertical divider handle colored with MaterialTheme.colorScheme.primary
 * 100% solid opaque colors.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpressiveBrightnessSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    canWriteSettings: Boolean,
    onRequestWriteSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = PixelQsThemeTokens.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val interactionSource = remember { MutableInteractionSource() }
    val clamped = value.coerceIn(0.02f, 1f)

    val brightnessIcon = when {
        clamped < 0.35f -> Icons.Rounded.BrightnessLow
        clamped < 0.72f -> Icons.Rounded.BrightnessMedium
        else -> Icons.Rounded.BrightnessHigh
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp),
        contentAlignment = Alignment.Center
    ) {
        Slider(
            value = clamped,
            onValueChange = onValueChange,
            valueRange = 0.02f..1f,
            interactionSource = interactionSource,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("brightness_slider"),
            thumb = {
                // Crisp vertical divider handle in MaterialTheme.colorScheme.primary
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .height(54.dp)
                        .background(tokens.panelBackground),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(52.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(primaryColor)
                    )
                }
            },
            track = { sliderState ->
                val fraction = ((sliderState.value - sliderState.valueRange.start) /
                    (sliderState.valueRange.endInclusive - sliderState.valueRange.start))
                    .coerceIn(0.08f, 0.96f)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.panelBackground)
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        // Left filled bar: 14.dp outer corners, 4.dp inner corners
                        Box(
                            modifier = Modifier
                                .weight(fraction)
                                .height(48.dp)
                                .clip(
                                    RoundedCornerShape(
                                        topStart = 14.dp,
                                        bottomStart = 14.dp,
                                        topEnd = 4.dp,
                                        bottomEnd = 4.dp
                                    )
                                )
                                .background(tokens.sliderActive)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        // Right unfilled track: 4.dp inner corners, 14.dp outer corners
                        val remaining = (1f - fraction).coerceAtLeast(0.04f)
                        Box(
                            modifier = Modifier
                                .weight(remaining)
                                .height(48.dp)
                                .clip(
                                    RoundedCornerShape(
                                        topStart = 4.dp,
                                        bottomStart = 4.dp,
                                        topEnd = 14.dp,
                                        bottomEnd = 14.dp
                                    )
                                )
                                .background(tokens.sliderInactive)
                        )
                    }

                    // Anchored brightness icon + percentage label
                    Row(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = brightnessIcon,
                            contentDescription = "Brilho da tela",
                            tint = tokens.onTileActive,
                            modifier = Modifier.size(20.dp)
                        )
                        if (!canWriteSettings) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Permitir brilho",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.onTileActive,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onRequestWriteSettings)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Text(
                        text = "${(clamped * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (fraction > 0.85f) tokens.onTileActive else tokens.onTileInactive,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 14.dp)
                    )
                }
            }
        )
    }
}
