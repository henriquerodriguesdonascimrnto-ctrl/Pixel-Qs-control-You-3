package com.example.ui.components

import android.os.SystemClock
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MediaPlaybackState
import com.example.ui.theme.PixelQsThemeTokens
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Swipe-to-dismiss wrapper around [DynamicMediaPlayerCard]: allows swiping left or right
 * to smoothly dismiss the active media card (reappearing only when a new track starts).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeableMediaPlayerCard(
    media: MediaPlaybackState,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onOpenOutput: () -> Unit,
    onOpenApp: () -> Unit,
    onDismiss: () -> Unit,
    isPanelVisible: Boolean = true,
    modifier: Modifier = Modifier
) {
    val mediaKey = "${media.packageName}|${media.title}|${media.artist}"
    key(mediaKey) {
        val dismissState = rememberSwipeToDismissBoxState(
            confirmValueChange = { value ->
                if (value == SwipeToDismissBoxValue.StartToEnd ||
                    value == SwipeToDismissBoxValue.EndToStart
                ) {
                    onDismiss()
                    true
                } else {
                    false
                }
            }
        )

        SwipeToDismissBox(
            state = dismissState,
            enableDismissFromStartToEnd = true,
            enableDismissFromEndToStart = true,
            modifier = modifier.fillMaxWidth(),
            backgroundContent = {
                Box(modifier = Modifier.background(Color.Transparent))
            }
        ) {
            val offsetFade = runCatching {
                val dx = dismissState.requireOffset()
                (1f - (abs(dx) / 480f)).coerceIn(0.16f, 1f)
            }.getOrDefault(1f)

            DynamicMediaPlayerCard(
                media = media,
                isPanelVisible = isPanelVisible,
                onPlayPause = onPlayPause,
                onPrevious = onPrevious,
                onNext = onNext,
                onSeekTo = onSeekTo,
                onOpenOutput = onOpenOutput,
                onOpenApp = onOpenApp,
                modifier = Modifier.graphicsLayer { alpha = offsetFade }
            )
        }
    }
}

/**
 * Android 16 QPR1 Dynamic Media Player Card shown in Stage 1 and Stage 2 only when real media
 * is active or recently paused. Uses softly darkened album art backdrop, Palette-extracted accent
 * color, and animated wavy "squiggly" progress bar with a taller vertical thumb pill for seeking.
 */
@Composable
fun DynamicMediaPlayerCard(
    media: MediaPlaybackState,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onOpenOutput: () -> Unit,
    onOpenApp: () -> Unit,
    isPanelVisible: Boolean = true,
    modifier: Modifier = Modifier
) {
    val tokens = PixelQsThemeTokens.current

    val trackKey = "${media.packageName}|${media.title}|${media.artist}"
    var lockedAccentArgb by remember(trackKey) { mutableStateOf(media.accentColorArgb) }
    if (lockedAccentArgb == null && media.accentColorArgb != null) {
        lockedAccentArgb = media.accentColorArgb
    }
    val accentColor = remember(lockedAccentArgb, tokens.accentPrimary) {
        val raw = lockedAccentArgb
        if (raw != null) Color(0xFF000000L or (raw.toLong() and 0xFFFFFFL)) else tokens.accentPrimary
    }
    val onAccentColor = remember(accentColor) {
        if (accentColor.luminance() > 0.45f) Color(0xFF121212) else Color(0xFFFFFFFF)
    }

    var currentPositionMs by remember(media.positionMs, media.lastUpdateElapsedMs, media.isPlaying) {
        mutableLongStateOf(media.positionMs)
    }
    var isSeeking by remember { mutableStateOf(false) }

    LaunchedEffect(media.isPlaying, isPanelVisible, media.positionMs, media.lastUpdateElapsedMs, media.durationMs, isSeeking) {
        if (!media.isPlaying || !isPanelVisible || isSeeking) {
            if (!isSeeking) currentPositionMs = media.positionMs
            return@LaunchedEffect
        }
        while (true) {
            val elapsed = (SystemClock.elapsedRealtime() - media.lastUpdateElapsedMs).coerceAtLeast(0L)
            val computed = media.positionMs + elapsed
            currentPositionMs = if (media.durationMs > 0L) computed.coerceAtMost(media.durationMs) else computed
            delay(500L)
        }
    }

    val progress = if (media.durationMs > 0L) {
        (currentPositionMs.toFloat() / media.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val outputText = media.outputLabel.ifBlank { stringResource(R.string.media_output_phone) }
    val outputIcon = if (media.outputLabel.isNotBlank()) Icons.Rounded.Headphones else Icons.Rounded.Speaker

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(150.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(Color(0xFF1C1C20))
            .testTag("dynamic_media_player_card")
            .clickable(onClick = onOpenApp)
    ) {
        // Album art backdrop softly darkened
        if (media.albumArt != null && !media.albumArt.isRecycled) {
            Image(
                bitmap = remember(media.albumArt) { media.albumArt.asImageBitmap() },
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x99101014),
                                Color(0xC90E0E12)
                            )
                        )
                    )
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.48f),
                                Color(0xFF18181D)
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Row: App icon badge + Audio Output pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.20f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = media.appName,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Audio Output Pill: full pill when paused -> squircle when playing
                val mediaShapeSpring = spring<Dp>(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
                val outputCorner by animateDpAsState(
                    targetValue = if (media.isPlaying) 9.dp else 14.dp,
                    animationSpec = mediaShapeSpring,
                    label = "media_output_shape"
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(outputCorner))
                        .background(accentColor.copy(alpha = 0.90f))
                        .clickable(onClick = onOpenOutput)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                        .testTag("media_output_pill"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = outputIcon,
                        contentDescription = null,
                        tint = onAccentColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = outputText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = onAccentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Middle Row: Title/Artist + Play/Pause button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = media.title.ifBlank { media.appName },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (media.artist.isNotBlank()) {
                        Text(
                            text = media.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.80f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                val playInteraction = remember { MutableInteractionSource() }
                val isPlayPressed by playInteraction.collectIsPressedAsState()
                val playScale by animateFloatAsState(
                    targetValue = if (isPlayPressed) 0.92f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "media_play_spring"
                )
                val playCorner by animateDpAsState(
                    targetValue = if (media.isPlaying) 12.dp else 20.dp,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "media_play_shape"
                )
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .graphicsLayer {
                            scaleX = playScale
                            scaleY = playScale
                        }
                        .size(width = 56.dp, height = 40.dp)
                        .clip(RoundedCornerShape(playCorner))
                        .background(accentColor)
                        .clickable(
                            interactionSource = playInteraction,
                            indication = null,
                            onClick = onPlayPause
                        )
                        .testTag("media_play_pause_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(
                            if (media.isPlaying) R.string.media_pause_cd else R.string.media_play_cd
                        ),
                        tint = onAccentColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Bottom Row: Prev + Squiggly Seekbar + Next (actions morph pill <-> squircle with playback)
            val actionCorner by animateDpAsState(
                targetValue = if (media.isPlaying) 12.dp else 18.dp,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "media_action_shape"
            )
            val actionContainerColor = Color.White.copy(alpha = if (media.isPlaying) 0.16f else 0.10f)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onPrevious,
                    modifier = Modifier.testTag("media_prev_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 40.dp, height = 36.dp)
                            .clip(RoundedCornerShape(actionCorner))
                            .background(actionContainerColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = stringResource(R.string.media_prev_cd),
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                SquigglyProgressBar(
                    progress = progress,
                    isPlaying = media.isPlaying && isPanelVisible,
                    activeColor = accentColor,
                    inactiveColor = Color.White.copy(alpha = 0.34f),
                    onSeekStart = { isSeeking = true },
                    onSeekChange = { frac ->
                        if (media.durationMs > 0L) {
                            currentPositionMs = (frac * media.durationMs).toLong()
                        }
                    },
                    onSeekEnd = { frac ->
                        isSeeking = false
                        if (media.durationMs > 0L) {
                            val target = (frac * media.durationMs).toLong()
                            currentPositionMs = target
                            onSeekTo(target)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                )

                IconButton(
                    onClick = onNext,
                    modifier = Modifier.testTag("media_next_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 40.dp, height = 36.dp)
                            .clip(RoundedCornerShape(actionCorner))
                            .background(actionContainerColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = stringResource(R.string.media_next_cd),
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SquigglyProgressBar(
    progress: Float,
    isPlaying: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    onSeekStart: () -> Unit,
    onSeekChange: (Float) -> Unit,
    onSeekEnd: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val phase = if (isPlaying) {
        val infinite = rememberInfiniteTransition(label = "squiggly_wave")
        val animatedPhase by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "squiggly_phase"
        )
        animatedPhase
    } else {
        0f
    }

    val clamped = progress.coerceIn(0f, 1f)

    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onSeekEnd(frac)
                }
            }
            .pointerInput(Unit) {
                var lastFrac = clamped
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        onSeekStart()
                        lastFrac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onSeekChange(lastFrac)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        lastFrac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onSeekChange(lastFrac)
                    },
                    onDragEnd = { onSeekEnd(lastFrac) },
                    onDragCancel = { onSeekEnd(lastFrac) }
                )
            }
    ) {
        val cy = size.height / 2f
        val thumbW = 4.dp.toPx()
        val thumbH = 16.dp.toPx()
        val gap = 4.dp.toPx()
        val strokeW = 3.dp.toPx()

        val minX = thumbW / 2f
        val maxX = (size.width - thumbW / 2f).coerceAtLeast(minX)
        val thumbX = minX + (maxX - minX) * clamped

        val activeEnd = (thumbX - thumbW / 2f - gap).coerceAtLeast(0f)
        val inactiveStart = (thumbX + thumbW / 2f + gap).coerceAtMost(size.width)

        // Active track: wavy squiggle while playing, clean straight line when paused
        if (activeEnd > 2f) {
            if (isPlaying) {
                val amp = 3.2.dp.toPx()
                val wavelength = 24.dp.toPx()
                val path = Path()
                var x = 0f
                val step = 2.dp.toPx()
                path.moveTo(0f, cy + sin(phase) * amp)
                while (x < activeEnd) {
                    x = (x + step).coerceAtMost(activeEnd)
                    val y = cy + sin((x / wavelength) * 2f * PI.toFloat() - phase) * amp
                    path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = activeColor,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            } else {
                drawLine(
                    color = activeColor,
                    start = Offset(0f, cy),
                    end = Offset(activeEnd, cy),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
            }
        }

        // Inactive track
        if (inactiveStart < size.width - 2f) {
            drawLine(
                color = inactiveColor,
                start = Offset(inactiveStart, cy),
                end = Offset(size.width, cy),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
        }

        // Taller vertical thumb pill
        drawRoundRect(
            color = activeColor,
            topLeft = Offset(thumbX - thumbW / 2f, cy - thumbH / 2f),
            size = Size(thumbW, thumbH),
            cornerRadius = CornerRadius(thumbW / 2f, thumbW / 2f)
        )
    }
}
