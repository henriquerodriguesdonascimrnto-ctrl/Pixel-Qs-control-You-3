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
 * Thick Material 3 Expressive brightness slider (46.dp track) with solid pastel fill,
 * brightness icon anchored inside the left edge, and a crisp 2.dp x 54.dp vertical divider thumb.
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
            .height(56.dp),
        contentAlignment = Alignment.Center
    ) {
        Slider(
            value = clamped,
            onValueChange = onValueChange,
            valueRange = 0.02f..1f,
            interactionSource = interactionSource,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("brightness_slider"),
            thumb = {
                // Crisp vertical divider thumb (2.dp x 54.dp) framed by solid background gap
                Box(
                    modifier = Modifier
                        .width(10.dp)
                        .height(54.dp)
                        .background(tokens.panelBackground),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .height(54.dp)
                            .clip(RoundedCornerShape(1.dp))
                            .background(tokens.sliderThumb)
                    )
                }
            },
            track = { sliderState ->
                val fraction = ((sliderState.value - sliderState.valueRange.start) /
                    (sliderState.valueRange.endInclusive - sliderState.valueRange.start))
                    .coerceIn(0.08f, 1f)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(23.dp))
                        .background(tokens.sliderInactive)
                ) {
                    // Solid filled active portion
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .height(46.dp)
                            .clip(
                                RoundedCornerShape(
                                    topStart = 23.dp,
                                    bottomStart = 23.dp,
                                    topEnd = 10.dp,
                                    bottomEnd = 10.dp
                                )
                            )
                            .background(tokens.sliderActive)
                    )
                    // Anchored brightness icon + percentage label on the left edge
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
                                    .clip(RoundedCornerShape(10.dp))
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
