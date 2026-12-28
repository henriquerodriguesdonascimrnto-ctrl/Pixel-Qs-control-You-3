package com.example.data

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import androidx.palette.graphics.Palette
import com.example.ui.theme.ExpressiveColorDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Low-RAM/CPU dominant chromatic color extractor (64x64px) active at any battery level.
 * Filters out near-black, near-white, and ultra-desaturated pixels so dark/blue wallpapers
 * resolve to their true hue instead of drifting into mint/green palettes.
 */
object WallpaperColorExtractor {

    private const val SAMPLE_SIZE_PX = 64
    private const val HUE_BUCKETS = 36 // 10° per bucket

    suspend fun extractFromSystemWallpaper(context: Context): ExtractionResult =
        withContext(Dispatchers.IO) {
            val prefs = AppPreferences.getInstance(context)
            try {
                val wm = WallpaperManager.getInstance(context)

                // 1. Prefer real 64x64 pixel sampling when the OS allows reading the wallpaper drawable
                val drawable: Drawable? = runCatching { wm.drawable }.getOrNull()
                    ?: runCatching { wm.fastDrawable }.getOrNull()
                if (drawable != null) {
                    val tiny = drawableToTinyBitmap(drawable)
                    applyPaletteFromBitmap(tiny, prefs)
                    tiny.recycle()
                    return@withContext ExtractionResult.SUCCESS_WALLPAPER
                }

                // 2. Fallback: inspect ALL WallpaperColors candidates (primary/secondary/tertiary)
                // and pick the most chromatic non-black hue instead of blindly trusting primaryColor.
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    val colors = runCatching { wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM) }.getOrNull()
                    if (colors != null) {
                        val candidates = listOfNotNull(
                            colors.primaryColor.toArgb(),
                            colors.secondaryColor?.toArgb(),
                            colors.tertiaryColor?.toArgb()
                        )
                        val best = pickBestChromaticColor(candidates) ?: colors.primaryColor.toArgb()
                        val matched = ExpressiveColorDatabase.findClosestPalette(best)
                        prefs.setActivePaletteId(matched.id, best and 0xFFFFFF)
                        return@withContext ExtractionResult.SUCCESS_WALLPAPER
                    }
                }

                ExtractionResult.BLOCKED_BY_OS
            } catch (_: SecurityException) {
                ExtractionResult.BLOCKED_BY_OS
            } catch (_: Exception) {
                ExtractionResult.FAILED
            }
        }

    suspend fun extractFromUri(context: Context, uri: Uri): ExtractionResult =
        withContext(Dispatchers.IO) {
            try {
                val prefs = AppPreferences.getInstance(context)
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                }
                var inSample = 1
                while (opts.outWidth / (inSample * 2) >= SAMPLE_SIZE_PX &&
                    opts.outHeight / (inSample * 2) >= SAMPLE_SIZE_PX
                ) {
                    inSample *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = inSample }
                val raw = context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, decodeOpts)
                } ?: return@withContext ExtractionResult.FAILED

                val tiny = Bitmap.createScaledBitmap(raw, SAMPLE_SIZE_PX, SAMPLE_SIZE_PX, true)
                if (tiny !== raw) raw.recycle()

                applyPaletteFromBitmap(tiny, prefs)
                tiny.recycle()
                ExtractionResult.SUCCESS_PICKER
            } catch (_: Exception) {
                ExtractionResult.FAILED
            }
        }

    private fun drawableToTinyBitmap(drawable: Drawable): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null && !drawable.bitmap.isRecycled) {
            return Bitmap.createScaledBitmap(
                drawable.bitmap,
                SAMPLE_SIZE_PX,
                SAMPLE_SIZE_PX,
                true
            )
        }
        val bitmap = Bitmap.createBitmap(SAMPLE_SIZE_PX, SAMPLE_SIZE_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, SAMPLE_SIZE_PX, SAMPLE_SIZE_PX)
        drawable.draw(canvas)
        return bitmap
    }

    /**
     * Computes the dominant real hue from a 64x64 bitmap using a weighted circular HSV histogram.
     * Very dark (V < 0.14), near-white (V > 0.96 & S < 0.12), and desaturated gray (S < 0.10)
     * pixels are excluded so dark blue / petrol backgrounds never collapse to black or mint.
     */
    private fun extractDominantChromaticColor(bitmap: Bitmap): Int? {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        val bucketWeight = FloatArray(HUE_BUCKETS)
        val bucketSin = FloatArray(HUE_BUCKETS)
        val bucketCos = FloatArray(HUE_BUCKETS)
        val bucketSat = FloatArray(HUE_BUCKETS)
        val bucketVal = FloatArray(HUE_BUCKETS)
        val hsv = FloatArray(3)
        var totalWeight = 0f

        for (pixel in pixels) {
            if (Color.alpha(pixel) < 128) continue
            Color.colorToHSV(pixel, hsv)
            val hue = hsv[0]
            val sat = hsv[1]
            val v = hsv[2]

            // Skip near-black, near-white, and almost-neutral gray pixels
            if (v < 0.14f) continue
            if (v > 0.96f && sat < 0.12f) continue
            if (sat < 0.10f) continue

            // Favor genuinely saturated colors while still respecting darker rich blues/petrols
            val weight = sat * sat * sqrt(v)
            val bucket = ((hue / 360f) * HUE_BUCKETS).toInt().coerceIn(0, HUE_BUCKETS - 1)
            val rad = Math.toRadians(hue.toDouble())

            bucketWeight[bucket] += weight
            bucketSin[bucket] += (sin(rad) * weight).toFloat()
            bucketCos[bucket] += (cos(rad) * weight).toFloat()
            bucketSat[bucket] += sat * weight
            bucketVal[bucket] += v * weight
            totalWeight += weight
        }

        if (totalWeight <= 0.01f) return null

        // Smooth each bucket slightly with its two immediate circular neighbors to merge split hues
        var bestIdx = 0
        var bestScore = -1f
        for (i in 0 until HUE_BUCKETS) {
            val prev = (i + HUE_BUCKETS - 1) % HUE_BUCKETS
            val next = (i + 1) % HUE_BUCKETS
            val smoothed = bucketWeight[prev] * 0.5f + bucketWeight[i] + bucketWeight[next] * 0.5f
            if (smoothed > bestScore) {
                bestScore = smoothed
                bestIdx = i
            }
        }

        val prev = (bestIdx + HUE_BUCKETS - 1) % HUE_BUCKETS
        val next = (bestIdx + 1) % HUE_BUCKETS
        val wSum = bucketWeight[prev] * 0.5f + bucketWeight[bestIdx] + bucketWeight[next] * 0.5f
        if (wSum <= 0.001f) return null

        val sinSum = bucketSin[prev] * 0.5f + bucketSin[bestIdx] + bucketSin[next] * 0.5f
        val cosSum = bucketCos[prev] * 0.5f + bucketCos[bestIdx] + bucketCos[next] * 0.5f
        var avgHue = Math.toDegrees(kotlin.math.atan2(sinSum.toDouble(), cosSum.toDouble())).toFloat()
        if (avgHue < 0f) avgHue += 360f

        val avgSat = ((bucketSat[prev] * 0.5f + bucketSat[bestIdx] + bucketSat[next] * 0.5f) / wSum)
            .coerceIn(0.28f, 0.90f)
        val avgVal = ((bucketVal[prev] * 0.5f + bucketVal[bestIdx] + bucketVal[next] * 0.5f) / wSum)
            .coerceIn(0.45f, 0.92f)

        return Color.HSVToColor(floatArrayOf(avgHue, avgSat, avgVal))
    }

    private fun pickBestChromaticColor(colors: List<Int>): Int? {
        if (colors.isEmpty()) return null
        val hsv = FloatArray(3)
        return colors.maxByOrNull { argb ->
            Color.colorToHSV(argb, hsv)
            val s = hsv[1]
            val v = hsv[2]
            when {
                v < 0.14f -> -1f + s * 0.2f
                s < 0.10f -> v * 0.1f
                else -> s * 1.4f + sqrt(v) * 0.6f
            }
        }
    }

    private fun applyPaletteFromBitmap(tinyBitmap: Bitmap, prefs: AppPreferences) {
        val hueWinner = extractDominantChromaticColor(tinyBitmap)
        val selected = hueWinner ?: run {
            val palette = Palette.from(tinyBitmap)
                .maximumColorCount(16)
                .generate()
            val candidates = listOfNotNull(
                palette.vibrantSwatch?.rgb,
                palette.lightVibrantSwatch?.rgb,
                palette.darkVibrantSwatch?.rgb,
                palette.mutedSwatch?.rgb,
                palette.dominantSwatch?.rgb
            )
            pickBestChromaticColor(candidates) ?: ExpressiveColorDatabase.defaultPalette.seedHex
        }

        val matched = ExpressiveColorDatabase.findClosestPalette(selected)
        prefs.setActivePaletteId(matched.id, selected and 0xFFFFFF)
    }
}
