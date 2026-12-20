package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * Material 3 Expressive Splash Screen (~5500ms default, configurable 2s/5s/8s)
 * smoothly morphing through 5 organic shapes with gentle rotation:
 * 1. Circle -> 2. Pill -> 3. Squircle -> 4. 8-Petal Flower -> 5. Rounded Shield
 */
@Composable
fun ExpressiveSplashScreen(
    durationMs: Long = 5500L,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = PixelQsThemeTokens.current
    val reducedMotion = PixelQsThemeTokens.reducedMotion
    val effectiveDuration = if (reducedMotion) 900L else durationMs.coerceIn(1500L, 8500L)

    val timeline = remember { Animatable(0f) }

    LaunchedEffect(effectiveDuration) {
        timeline.snapTo(0f)
        timeline.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = effectiveDuration.toInt(),
                easing = LinearEasing
            )
        )
        onFinished()
    }

    val blobOuter = tokens.tileActive
    val blobMid = tokens.secondaryContainer
    val blobAccent = tokens.accentPrimary

    val t = timeline.value
    val activeStageIndex = ((t * 5f).toInt()).coerceIn(0, 4)

    val titleAlpha = ((t - 0.08f) / 0.14f).coerceIn(0f, 1f)
    val fadeOutAlpha = if (t > 0.90f) {
        (1f - (t - 0.90f) / 0.10f).coerceIn(0f, 1f)
    } else 1f
    val iconScale = (0.78f + 0.22f * FastOutSlowInEasing.transform((t / 0.22f).coerceIn(0f, 1f)))

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = fadeOutAlpha }
            .background(tokens.panelBackground),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(290.dp)
                .graphicsLayer {
                    rotationZ = if (reducedMotion) 0f else t * 180f
                }
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.minDimension * 0.40f
            val shapePhase = t * 4f // cycles smoothly 0->1->2->3->4 across 5 shapes

            // Outer secondary morphing shape
            drawMorphingExpressiveShape(
                center = center,
                baseRadius = baseRadius * 1.12f,
                shapeProgress = (shapePhase + 0.55f).coerceAtMost(4f),
                color = blobMid
            )
            // Primary foreground morphing shape
            drawMorphingExpressiveShape(
                center = center,
                baseRadius = baseRadius * 0.92f,
                shapeProgress = shapePhase,
                color = blobOuter
            )
        }

        // Orbiting solid accent dot
        Canvas(
            modifier = Modifier
                .size(290.dp)
                .graphicsLayer {
                    rotationZ = if (reducedMotion) 0f else -t * 240f
                }
        ) {
            val orbitRadius = size.minDimension * 0.44f
            val dotCenter = Offset(size.width / 2f + orbitRadius, size.height / 2f)
            drawCircle(color = blobAccent, radius = 14f, center = dotCenter)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    }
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

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "Pixel Qs control You 3",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = tokens.textPrimary,
                modifier = Modifier.graphicsLayer {
                    alpha = titleAlpha
                    translationY = (1f - titleAlpha) * 20f
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 5 shape progression dots (circle -> pill -> squircle -> flower -> shield)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.graphicsLayer { alpha = titleAlpha }
            ) {
                repeat(5) { idx ->
                    val current = idx == activeStageIndex
                    Box(
                        modifier = Modifier
                            .width(if (current) 20.dp else 7.dp)
                            .height(7.dp)
                            .clip(CircleShape)
                            .background(if (current) blobAccent else tokens.tileInactive)
                    )
                }
            }
        }
    }
}

/**
 * Computes radial distance for each of the 5 M3 Expressive organic shapes at angle theta:
 * 0 = Circle
 * 1 = Horizontal Pill
 * 2 = Squircle (superellipse n=4)
 * 3 = 8-Petal Flower
 * 4 = Rounded Shield
 */
private fun shapeRadius(shapeIndex: Int, theta: Float, baseR: Float): Float {
    val c = cos(theta)
    val s = sin(theta)
    return when (shapeIndex) {
        0 -> baseR // Circle
        1 -> {
            // Wide horizontal pill / ellipse
            val rx = baseR * 1.18f
            val ry = baseR * 0.72f
            val denom = kotlin.math.sqrt((c * c) / (rx * rx) + (s * s) / (ry * ry)).coerceAtLeast(0.001f)
            1f / denom
        }
        2 -> {
            // Squircle (superellipse)
            val norm = (abs(c).toDouble().pow(4.0) + abs(s).toDouble().pow(4.0)).pow(0.25).toFloat()
            baseR / norm.coerceAtLeast(0.001f)
        }
        3 -> {
            // 8-Petal scalloped flower
            baseR * (0.94f + 0.16f * cos(8f * theta))
        }
        else -> {
            // Rounded Shield: broader top, tapered bottom
            val topBroad = if (s < 0f) 1.06f else (1.06f - 0.34f * s)
            val squircle = (abs(c).toDouble().pow(3.2) + abs(s).toDouble().pow(3.2)).pow(1.0 / 3.2).toFloat()
            (baseR * topBroad) / squircle.coerceAtLeast(0.001f)
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMorphingExpressiveShape(
    center: Offset,
    baseRadius: Float,
    shapeProgress: Float,
    color: Color
) {
    val clamped = shapeProgress.coerceIn(0f, 4f)
    val fromIdx = clamped.toInt().coerceIn(0, 3)
    val toIdx = (fromIdx + 1).coerceAtMost(4)
    val frac = FastOutSlowInEasing.transform(clamped - fromIdx)

    val steps = 96
    val path = Path()
    for (i in 0..steps) {
        val theta = (i.toFloat() / steps) * (2f * PI.toFloat())
        val rA = shapeRadius(fromIdx, theta, baseRadius)
        val rB = shapeRadius(toIdx, theta, baseRadius)
        val r = rA + (rB - rA) * frac
        val x = center.x + cos(theta) * r
        val y = center.y + sin(theta) * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = color)
}
