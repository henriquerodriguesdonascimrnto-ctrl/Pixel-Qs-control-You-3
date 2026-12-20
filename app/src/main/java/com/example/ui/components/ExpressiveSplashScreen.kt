package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.PixelQsThemeTokens
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Fast, fluid ~800ms Material 3 Expressive splash screen with solid animated organic
 * morphing blobs in the active dynamic palette colors surrounding the app icon.
 */
@Composable
fun ExpressiveSplashScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = PixelQsThemeTokens.current
    val reducedMotion = PixelQsThemeTokens.reducedMotion
    var progressTarget by remember { mutableFloatStateOf(0f) }

    val progress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(
            durationMillis = if (reducedMotion) 250 else 820,
            easing = FastOutSlowInEasing
        ),
        label = "splash_progress"
    )

    LaunchedEffect(Unit) {
        progressTarget = 1f
        delay(if (reducedMotion) 320L else 850L)
        onFinished()
    }

    val iconScale = if (reducedMotion) 1f else (0.76f + 0.24f * progress)
    val blobOuter = tokens.tileActive
    val blobMid = tokens.secondaryContainer
    val blobAccent = tokens.accentPrimary

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.panelBackground),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(280.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.minDimension * 0.42f
            val rotA = progress * 1.4f
            val rotB = -progress * 1.9f
            val pulse = if (reducedMotion) 1f else (0.86f + 0.16f * sin(progress * PI.toFloat()))

            drawOrganicBlob(
                center = center,
                radius = baseRadius * pulse,
                lobes = 6,
                amplitude = baseRadius * 0.12f,
                phase = rotA,
                color = blobMid
            )
            drawOrganicBlob(
                center = center,
                radius = baseRadius * 0.82f * pulse,
                lobes = 5,
                amplitude = baseRadius * 0.10f,
                phase = rotB + 0.7f,
                color = blobOuter
            )
            drawOrganicBlob(
                center = center + Offset(
                    x = cos(rotA * 2f) * 44f,
                    y = sin(rotA * 2f) * 44f
                ),
                radius = baseRadius * 0.16f,
                lobes = 4,
                amplitude = 6f,
                phase = rotA * 3f,
                color = blobAccent
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.graphicsLayer {
                scaleX = iconScale
                scaleY = iconScale
            }
        ) {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(tokens.surfaceCard),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_pixel_qs_foreground_1797713352863),
                    contentDescription = "Pixel Qs control You 3",
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(24.dp))
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "Pixel Qs control You 3",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = tokens.textPrimary
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawOrganicBlob(
    center: Offset,
    radius: Float,
    lobes: Int,
    amplitude: Float,
    phase: Float,
    color: Color
) {
    val steps = 64
    val path = Path()
    for (i in 0..steps) {
        val angle = (i.toFloat() / steps) * (2f * PI.toFloat())
        val r = radius + sin(angle * lobes + phase) * amplitude
        val x = center.x + cos(angle) * r
        val y = center.y + sin(angle) * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = color)
}
