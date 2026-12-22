package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.BrightnessLow
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalTileInactiveOpacity
import com.example.ui.theme.PixelQsThemeTokens
import kotlin.math.roundToInt

/**
 * Pixel Android 16 QPR1 Brightness Slider:
 * - Thinner sleek track (default 40dp, adjustable in Settings from 28dp to 60dp)
 * - Brightness icon pinned on the LEFT end inside the filled area with contrasting tint
 * - Pixel-accurate vertical divider pill thumb visibly taller than the track (protruding top & bottom)
 * - Exact ~3.5dp gap between filled track, thumb, and unfilled track across the entire 0%..100% range
 */
@Composable
fun ExpressiveBrightnessSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    canWriteSettings: Boolean,
    onRequestWriteSettings: () -> Unit,
    modifier: Modifier = Modifier,
    barHeightDp: Int = 40
) {
    val tokens = PixelQsThemeTokens.current
    val density = LocalDensity.current

    val currentCanWrite by rememberUpdatedState(canWriteSettings)
    val currentOnChange by rememberUpdatedState(onValueChange)
    val currentOnRequestWrite by rememberUpdatedState(onRequestWriteSettings)

    val inactiveOpacity = LocalTileInactiveOpacity.current
    val fillColor = tokens.sliderActive.copy(alpha = 1f)
    val thumbColor = tokens.sliderThumb
    val inactiveColor = tokens.overlayTileInactive.copy(alpha = inactiveOpacity)
    val onFillIconColor = tokens.onTileActive
    val onEmptyIconColor = tokens.overlayOnTileInactive

    val clamped = value.coerceIn(0f, 1f)
    val safeHeight = barHeightDp.coerceIn(28, 60)
    val barHeight = safeHeight.dp
    val thumbWidth = 4.dp
    val thumbGap = 3.5.dp
    val thumbHeight = (safeHeight + 14).dp
    val outerCorner = 12.dp
    val innerCorner = 4.dp
    val iconSize = (safeHeight * 0.48f).coerceIn(16f, 23f).dp
    val iconStartPad = (safeHeight * 0.28f).coerceIn(10f, 14f).dp

    val brightnessIcon = when {
        clamped < 0.35f -> Icons.Rounded.BrightnessLow
        clamped < 0.72f -> Icons.Rounded.BrightnessMedium
        else -> Icons.Rounded.BrightnessHigh
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(thumbHeight.coerceAtLeast(48.dp))
            .testTag("brightness_slider")
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    if (!currentCanWrite) currentOnRequestWrite()
                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    currentOnChange(frac.coerceAtLeast(0.01f))
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        if (!currentCanWrite) currentOnRequestWrite()
                        val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        currentOnChange(frac.coerceAtLeast(0.01f))
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        currentOnChange(frac.coerceAtLeast(0.01f))
                    }
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val totalWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val thumbWidthPx = with(density) { thumbWidth.toPx() }
        val thumbHalfPx = thumbWidthPx / 2f
        val gapPx = with(density) { thumbGap.toPx() }

        // Keep thumb strictly inside [thumbHalfPx .. totalWidthPx - thumbHalfPx] so 0% & 100% align cleanly
        val minCenterPx = thumbHalfPx + 2f
        val maxCenterPx = (totalWidthPx - thumbHalfPx - 2f).coerceAtLeast(minCenterPx)
        val thumbCenterPx = minCenterPx + (maxCenterPx - minCenterPx) * clamped

        val leftWidthPx = (thumbCenterPx - thumbHalfPx - gapPx).coerceAtLeast(0f)
        val rightStartPx = (thumbCenterPx + thumbHalfPx + gapPx).coerceAtMost(totalWidthPx)
        val rightWidthPx = (totalWidthPx - rightStartPx).coerceAtLeast(0f)

        val leftWidthDp = with(density) { leftWidthPx.toDp() }
        val rightStartDp = with(density) { rightStartPx.toDp() }
        val rightWidthDp = with(density) { rightWidthPx.toDp() }

        // 1. Filled active track (left)
        if (leftWidthPx > 2f) {
            Box(
                modifier = Modifier
                    .width(leftWidthDp)
                    .height(barHeight)
                    .clip(
                        RoundedCornerShape(
                            topStart = outerCorner,
                            bottomStart = outerCorner,
                            topEnd = innerCorner,
                            bottomEnd = innerCorner
                        )
                    )
                    .background(fillColor)
            )
        }

        // 2. Unfilled inactive track (right)
        if (rightWidthPx > 2f) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(rightStartPx.roundToInt(), 0) }
                    .width(rightWidthDp)
                    .height(barHeight)
                    .clip(
                        RoundedCornerShape(
                            topStart = innerCorner,
                            bottomStart = innerCorner,
                            topEnd = outerCorner,
                            bottomEnd = outerCorner
                        )
                    )
                    .background(inactiveColor)
            )
        }

        // 3. Brightness icon pinned on the LEFT end inside the filled area (Pixel Android 16 QPR1)
        val iconCoveredByFill = leftWidthPx >= with(density) { (iconStartPad + iconSize * 0.65f).toPx() }
        Icon(
            imageVector = brightnessIcon,
            contentDescription = stringResource(R.string.brightness_cd),
            tint = if (iconCoveredByFill) onFillIconColor else onEmptyIconColor,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = iconStartPad)
                .size(iconSize)
        )

        // 4. Vertical pill thumb protruding clearly above and below the track
        Box(
            modifier = Modifier
                .offset { IntOffset((thumbCenterPx - thumbHalfPx).roundToInt(), 0) }
                .width(thumbWidth)
                .height(thumbHeight)
                .clip(RoundedCornerShape(50))
                .background(thumbColor)
        )
    }
}
