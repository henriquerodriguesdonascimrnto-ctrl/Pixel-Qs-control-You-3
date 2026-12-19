package com.example.data

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import androidx.palette.graphics.Palette
import com.example.ui.theme.ExpressiveColorDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Low-RAM/CPU dominant color extractor that downscales images to 64x64px
 * before running AndroidX Palette to match against the 24 pastel palettes.
 */
object WallpaperColorExtractor {

    private const val SAMPLE_SIZE_PX = 64

    suspend fun extractFromSystemWallpaper(
        context: Context,
        ignoreBatteryRule: Boolean = false
    ): ExtractionResult = withContext(Dispatchers.IO) {
        val prefs = AppPreferences.getInstance(context)
        val battery = BatteryMonitor.readCurrentBattery(context)
        if (!ignoreBatteryRule &&
            prefs.state.value.pauseAtLowBatteryEnabled &&
            battery.isLowAndNotCharging
        ) {
            return@withContext ExtractionResult.PAUSED_LOW_BATTERY
        }

        try {
            val wm = WallpaperManager.getInstance(context)
            // On Android 8.1+ WallpaperColors is zero-permission and ultra fast
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                val colors = wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                if (colors != null) {
                    val primaryInt = colors.primaryColor.toArgb()
                    val matched = ExpressiveColorDatabase.findClosestPalette(primaryInt)
                    prefs.setActivePaletteId(matched.id, primaryInt and 0xFFFFFF)
                    return@withContext ExtractionResult.SUCCESS_WALLPAPER
                }
            }

            val drawable: Drawable = wm.drawable ?: return@withContext ExtractionResult.BLOCKED_BY_OS
            val tiny = drawableToTinyBitmap(drawable)
            applyPaletteFromBitmap(tiny, prefs)
            tiny.recycle()
            ExtractionResult.SUCCESS_WALLPAPER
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
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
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

    private fun applyPaletteFromBitmap(tinyBitmap: Bitmap, prefs: AppPreferences) {
        val palette = Palette.from(tinyBitmap)
            .maximumColorCount(16)
            .clearFilters()
            .generate()

        // Pick largest population swatch (dominant area in wallpaper)
        val dominant = palette.swatches.maxByOrNull { it.population }?.rgb
            ?: palette.getDominantColor(ExpressiveColorDatabase.defaultPalette.seedHex)

        val matched = ExpressiveColorDatabase.findClosestPalette(dominant)
        prefs.setActivePaletteId(matched.id, dominant and 0xFFFFFF)
    }
}
