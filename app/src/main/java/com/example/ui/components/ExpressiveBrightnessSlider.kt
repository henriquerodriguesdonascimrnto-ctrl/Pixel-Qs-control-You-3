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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.PixelQsThemeTokens

/**
 * Pure Android 16 QPR1 rectangular brightness slider (v2.1):
 * - Zero numeric percentage or text overlay inside the bar
 * - Outer corners: RoundedCornerShape(16.dp), inner corners next to divider: 4.dp
 * - Solid fill and prominent vertical divider marker in MaterialTheme.colorScheme.primary
 * - Clean brightness sun icon only on the left end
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
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary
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
            onValueChange = { next ->
                if (!canWriteSettings) {
                    onRequestWriteSettings()
                }
                onValueChange(next)
            },
            valueRange = 0.02f..1f,
            interactionSource = interactionSource,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("brightness_slider"),
            thumb = {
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
                    .coerceIn(0.10f, 0.96f)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(tokens.panelBackground)
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        // Left filled portion in solid primary color (16.dp outer, 4.dp inner)
                        Box(
                            modifier = Modifier
                                .weight(fraction)
                                .height(48.dp)
                                .clip(
                                    RoundedCornerShape(
                                        topStart = 16.dp,
                                        bottomStart = 16.dp,
                                        topEnd = 4.dp,
                                        bottomEnd = 4.dp
                                    )
                                )
                                .background(primaryColor)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        // Right unfilled track (4.dp inner, 16.dp outer)
                        val remaining = (1f - fraction).coerceAtLeast(0.04f)
                        Box(
                            modifier = Modifier
                                .weight(remaining)
                                .height(48.dp)
                                .clip(
                                    RoundedCornerShape(
                                        topStart = 4.dp,
                                        bottomStart = 4.dp,
                                        topEnd = 16.dp,
                                        bottomEnd = 16.dp
                                    )
                                )
                                .background(tokens.sliderInactive)
                        )
                    }

                    // Clean sun/brightness icon only on the left edge (zero text/percentage)
                    Icon(
                        imageVector = brightnessIcon,
                        contentDescription = stringResource(R.string.brightness_cd),
                        tint = onPrimaryColor,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 14.dp)
                            .size(22.dp)
                            .let { mod ->
                                if (!canWriteSettings) mod.clickable(onClick = onRequestWriteSettings)
                                else mod
                            }
                    )
                }
            }
        )
    }
}
