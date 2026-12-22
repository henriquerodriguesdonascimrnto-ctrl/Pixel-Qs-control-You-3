package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate

/**
 * Clean, subtle tilted vector Santa hat drawn in Canvas so it stays sharp at any size
 * (used on Splash Screen app icon corner and on the first letter of the Home greeting).
 */
@Composable
fun SantaHatBadge(
    modifier: Modifier = Modifier,
    tiltDegrees: Float = -18f
) {
    val hatRed = Color(0xFFD62828)
    val hatRedDark = Color(0xFFB51D1D)
    val fluffWhite = Color(0xFFFAFAFA)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        rotate(degrees = tiltDegrees, pivot = Offset(w * 0.45f, h * 0.65f)) {
            // Hat main red cone drooping playfully to the right
            val bodyPath = Path().apply {
                moveTo(w * 0.14f, h * 0.70f)
                cubicTo(
                    w * 0.22f, h * 0.22f,
                    w * 0.56f, h * 0.08f,
                    w * 0.86f, h * 0.44f
                )
                cubicTo(
                    w * 0.72f, h * 0.34f,
                    w * 0.66f, h * 0.52f,
                    w * 0.72f, h * 0.70f
                )
                close()
            }
            drawPath(path = bodyPath, color = hatRed)

            // Soft shadow crease along lower cone edge
            val foldPath = Path().apply {
                moveTo(w * 0.52f, h * 0.30f)
                cubicTo(
                    w * 0.66f, h * 0.32f,
                    w * 0.76f, h * 0.36f,
                    w * 0.86f, h * 0.44f
                )
                lineTo(w * 0.72f, h * 0.54f)
                close()
            }
            drawPath(path = foldPath, color = hatRedDark.copy(alpha = 0.45f))

            // White fluffy brim
            drawRoundRect(
                color = fluffWhite,
                topLeft = Offset(w * 0.06f, h * 0.64f),
                size = Size(w * 0.72f, h * 0.22f),
                cornerRadius = CornerRadius(h * 0.11f, h * 0.11f)
            )

            // Cute white pom-pom at tip
            drawCircle(
                color = fluffWhite,
                radius = h * 0.135f,
                center = Offset(w * 0.86f, h * 0.48f)
            )
        }
    }
}
