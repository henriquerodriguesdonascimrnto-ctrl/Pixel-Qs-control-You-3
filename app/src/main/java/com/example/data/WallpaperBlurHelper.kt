package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.app.WallpaperManager
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * High-speed static downscaled StackBlur helper for frosted glass Control Center backdrop.
 * Blurs once on Dispatchers.IO at tiny resolution (~72px wide) so 60 FPS gestures on devices
 * like LG K40s (Android 10) pay ZERO runtime GPU blur shader cost.
 */
object WallpaperBlurHelper {

    private const val BLUR_TARGET_WIDTH = 72
    private const val BLUR_RADIUS = 10

    private val _blurredBackdrop = MutableStateFlow<ImageBitmap?>(null)
    val blurredBackdrop: StateFlow<ImageBitmap?> = _blurredBackdrop.asStateFlow()

    @Volatile
    private var lastLoadedMillis: Long = 0L

    suspend fun refreshFromSystemWallpaper(context: Context, force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && _blurredBackdrop.value != null && now - lastLoadedMillis < 60_000L) return

        withContext(Dispatchers.IO) {
            runCatching {
                val wm = WallpaperManager.getInstance(context.applicationContext)
                val drawable = wm.drawable ?: return@runCatching
                val small = drawableToDownscaledBitmap(drawable, BLUR_TARGET_WIDTH)
                val blurred = fastStackBlur(small, BLUR_RADIUS)
                if (blurred !== small) small.recycle()
                _blurredBackdrop.value = blurred.asImageBitmap()
                lastLoadedMillis = System.currentTimeMillis()
            }
        }
    }

    suspend fun refreshFromUri(context: Context, uri: Uri) {
        withContext(Dispatchers.IO) {
            runCatching {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                }
                var inSample = 1
                while (opts.outWidth / (inSample * 2) >= BLUR_TARGET_WIDTH &&
                    opts.outHeight / (inSample * 2) >= BLUR_TARGET_WIDTH
                ) {
                    inSample *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = inSample }
                val raw = context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, decodeOpts)
                } ?: return@runCatching

                val aspect = (raw.height.toFloat() / raw.width.coerceAtLeast(1)).coerceIn(0.6f, 2.4f)
                val targetH = (BLUR_TARGET_WIDTH * aspect).toInt().coerceIn(48, 160)
                val small = Bitmap.createScaledBitmap(raw, BLUR_TARGET_WIDTH, targetH, true)
                if (small !== raw) raw.recycle()
                val blurred = fastStackBlur(small, BLUR_RADIUS)
                if (blurred !== small) small.recycle()
                _blurredBackdrop.value = blurred.asImageBitmap()
                lastLoadedMillis = System.currentTimeMillis()
            }
        }
    }

    private fun drawableToDownscaledBitmap(drawable: Drawable, targetWidth: Int): Bitmap {
        val intrinsicW = drawable.intrinsicWidth.takeIf { it > 0 } ?: 9
        val intrinsicH = drawable.intrinsicHeight.takeIf { it > 0 } ?: 16
        val aspect = (intrinsicH.toFloat() / intrinsicW.toFloat()).coerceIn(0.8f, 2.3f)
        val targetH = (targetWidth * aspect).toInt().coerceIn(64, 160)
        if (drawable is BitmapDrawable && drawable.bitmap != null && !drawable.bitmap.isRecycled) {
            return Bitmap.createScaledBitmap(drawable.bitmap, targetWidth, targetH, true)
        }
        val bmp = Bitmap.createBitmap(targetWidth, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, targetWidth, targetH)
        drawable.draw(canvas)
        return bmp
    }

    /**
     * Pure Kotlin integer StackBlur (Mario Klingemann algorithm) — super fast on tiny bitmaps,
     * works identically from Android 7 through Android 16 without RenderScript or AGSL.
     */
    private fun fastStackBlur(src: Bitmap, radius: Int): Bitmap {
        val r = radius.coerceIn(1, 24)
        val bitmap = src.copy(Bitmap.Config.ARGB_8888, true) ?: return src
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 2 || h <= 2) return bitmap

        val pix = IntArray(w * h)
        bitmap.getPixels(pix, 0, w, 0, 0, w, h)

        val wm = w - 1
        val hm = h - 1
        val wh = w * h
        val div = r + r + 1

        val rArr = IntArray(wh)
        val gArr = IntArray(wh)
        val bArr = IntArray(wh)
        val vmin = IntArray(max(w, h))

        var divsum = (div + 1) shr 1
        divsum *= divsum
        val dv = IntArray(256 * divsum)
        for (i in dv.indices) {
            dv[i] = i / divsum
        }

        var yw = 0
        var yi = 0

        val stack = Array(div) { IntArray(3) }
        val r1 = r + 1

        for (y in 0 until h) {
            var rinsum = 0
            var ginsum = 0
            var binsum = 0
            var routsum = 0
            var goutsum = 0
            var boutsum = 0
            var rsum = 0
            var gsum = 0
            var bsum = 0

            for (i in -r..r) {
                val p = pix[yi + min(wm, max(i, 0))]
                val sir = stack[i + r]
                sir[0] = (p and 0xff0000) shr 16
                sir[1] = (p and 0x00ff00) shr 8
                sir[2] = p and 0x0000ff
                val rbs = r1 - abs(i)
                rsum += sir[0] * rbs
                gsum += sir[1] * rbs
                bsum += sir[2] * rbs
                if (i > 0) {
                    rinsum += sir[0]
                    ginsum += sir[1]
                    binsum += sir[2]
                } else {
                    routsum += sir[0]
                    goutsum += sir[1]
                    boutsum += sir[2]
                }
            }
            var stackpointer = r

            for (x in 0 until w) {
                rArr[yi] = dv[rsum]
                gArr[yi] = dv[gsum]
                bArr[yi] = dv[bsum]

                rsum -= routsum
                gsum -= goutsum
                bsum -= boutsum

                val stackstart = stackpointer - r + div
                var sir = stack[stackstart % div]

                routsum -= sir[0]
                goutsum -= sir[1]
                boutsum -= sir[2]

                if (y == 0) {
                    vmin[x] = min(x + r + 1, wm)
                }
                val p = pix[yw + vmin[x]]

                sir[0] = (p and 0xff0000) shr 16
                sir[1] = (p and 0x00ff00) shr 8
                sir[2] = p and 0x0000ff

                rinsum += sir[0]
                ginsum += sir[1]
                binsum += sir[2]

                rsum += rinsum
                gsum += ginsum
                bsum += binsum

                stackpointer = (stackpointer + 1) % div
                sir = stack[stackpointer % div]

                routsum += sir[0]
                goutsum += sir[1]
                boutsum += sir[2]

                rinsum -= sir[0]
                ginsum -= sir[1]
                binsum -= sir[2]

                yi++
            }
            yw += w
        }

        for (x in 0 until w) {
            var rinsum = 0
            var ginsum = 0
            var binsum = 0
            var routsum = 0
            var goutsum = 0
            var boutsum = 0
            var rsum = 0
            var gsum = 0
            var bsum = 0
            var yp = -r * w

            for (i in -r..r) {
                yi = max(0, yp) + x
                val sir = stack[i + r]
                sir[0] = rArr[yi]
                sir[1] = gArr[yi]
                sir[2] = bArr[yi]

                val rbs = r1 - abs(i)
                rsum += rArr[yi] * rbs
                gsum += gArr[yi] * rbs
                bsum += bArr[yi] * rbs

                if (i > 0) {
                    rinsum += sir[0]
                    ginsum += sir[1]
                    binsum += sir[2]
                } else {
                    routsum += sir[0]
                    goutsum += sir[1]
                    boutsum += sir[2]
                }

                if (i < hm) {
                    yp += w
                }
            }
            yi = x
            var stackpointer = r
            for (y in 0 until h) {
                pix[yi] = (0xff000000.toInt()) or (dv[rsum] shl 16) or (dv[gsum] shl 8) or dv[bsum]

                rsum -= routsum
                gsum -= goutsum
                bsum -= boutsum

                val stackstart = stackpointer - r + div
                var sir = stack[stackstart % div]

                routsum -= sir[0]
                goutsum -= sir[1]
                boutsum -= sir[2]

                if (x == 0) {
                    vmin[y] = min(y + r1, hm) * w
                }
                val p = x + vmin[y]

                sir[0] = rArr[p]
                sir[1] = gArr[p]
                sir[2] = bArr[p]

                rinsum += sir[0]
                ginsum += sir[1]
                binsum += sir[2]

                rsum += rinsum
                gsum += ginsum
                bsum += binsum

                stackpointer = (stackpointer + 1) % div
                sir = stack[stackpointer]

                routsum += sir[0]
                goutsum += sir[1]
                boutsum += sir[2]

                rinsum -= sir[0]
                ginsum -= sir[1]
                binsum -= sir[2]

                yi += w
            }
        }

        bitmap.setPixels(pix, 0, w, 0, 0, w, h)
        return bitmap
    }
}
