package com.example.data

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * High-speed static downscaled StackBlur helper for real frosted-glass Control Center backdrop.
 * Blurs once on Dispatchers.IO at low resolution (~96px wide, two-pass Gaussian-like StackBlur)
 * so 60 FPS gestures on devices like LG K40s (Android 10) pay ZERO runtime GPU shader cost.
 *
 * Source priority:
 * 1. User-picked wallpaper image persisted in internal cache (always readable, zero permissions)
 * 2. System WallpaperManager (drawable -> fastDrawable -> peekDrawable -> getWallpaperFile)
 * 3. Smooth multi-stop frosted mesh generated from WallpaperManager.getWallpaperColors(FLAG_SYSTEM)
 */
object WallpaperBlurHelper {

    private const val BLUR_TARGET_WIDTH = 96
    private const val BLUR_TARGET_WIDTH_LEGACY = 72
    private const val BLUR_PASS_ONE_RADIUS = 14
    private const val BLUR_PASS_TWO_RADIUS = 10
    private const val BLUR_LEGACY_RADIUS = 12
    private const val CACHED_PICKED_FILE = "cached_picked_wallpaper_blur.png"
    private const val CACHED_SYSTEM_FILE = "cached_system_wallpaper_blur.png"

    private fun targetBlurWidth(): Int =
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) BLUR_TARGET_WIDTH_LEGACY else BLUR_TARGET_WIDTH

    private val _blurredBackdrop = MutableStateFlow<ImageBitmap?>(null)
    val blurredBackdrop: StateFlow<ImageBitmap?> = _blurredBackdrop.asStateFlow()

    @Volatile
    private var lastLoadedMillis: Long = 0L

    @Volatile
    private var lastSourceWasUserPick: Boolean = false

    suspend fun refreshFromSystemWallpaper(context: Context, force: Boolean = false) {
        val appCtx = context.applicationContext
        val now = System.currentTimeMillis()
        if (!force && _blurredBackdrop.value != null && now - lastLoadedMillis < 60_000L) return

        withContext(Dispatchers.IO) {
            // 1. Immediately hydrate memory from cached file on first cold start for zero flicker
            if (_blurredBackdrop.value == null) {
                loadCachedBitmap(appCtx, CACHED_PICKED_FILE)?.let { cached ->
                    _blurredBackdrop.value = cached.asImageBitmap()
                    lastSourceWasUserPick = true
                    lastLoadedMillis = now
                    if (!force) return@withContext
                } ?: loadCachedBitmap(appCtx, CACHED_SYSTEM_FILE)?.let { cached ->
                    _blurredBackdrop.value = cached.asImageBitmap()
                    lastLoadedMillis = now
                }
            }

            // If user explicitly picked a wallpaper image and caller isn't forcing a system reload, keep it
            if (!force && lastSourceWasUserPick && _blurredBackdrop.value != null) {
                return@withContext
            }

            // 2. Attempt real system wallpaper pixel capture via safe fallbacks
            val captured = tryReadSystemWallpaperBitmap(appCtx)
            if (captured != null) {
                val blurred = doubleStackBlur(captured)
                if (blurred !== captured) captured.recycle()
                saveCachedBitmap(appCtx, blurred, CACHED_SYSTEM_FILE)
                _blurredBackdrop.value = blurred.asImageBitmap()
                lastSourceWasUserPick = false
                lastLoadedMillis = System.currentTimeMillis()
                return@withContext
            }

            // 3. If OS blocked system wallpaper read, prefer persisted picked image if present
            loadCachedBitmap(appCtx, CACHED_PICKED_FILE)?.let { cached ->
                _blurredBackdrop.value = cached.asImageBitmap()
                lastSourceWasUserPick = true
                lastLoadedMillis = System.currentTimeMillis()
                return@withContext
            }

            // 4. Final fallback: generate a smooth frosted gradient mesh from live wallpaper colors
            val mesh = buildColorMeshFromSystemWallpaper(appCtx)
            if (mesh != null) {
                val blurred = doubleStackBlur(mesh)
                if (blurred !== mesh) mesh.recycle()
                saveCachedBitmap(appCtx, blurred, CACHED_SYSTEM_FILE)
                _blurredBackdrop.value = blurred.asImageBitmap()
                lastLoadedMillis = System.currentTimeMillis()
            }
        }
    }

    suspend fun refreshFromUri(context: Context, uri: Uri) {
        val appCtx = context.applicationContext
        withContext(Dispatchers.IO) {
            runCatching {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                appCtx.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                }
                val blurWidth = targetBlurWidth()
                var inSample = 1
                while (opts.outWidth / (inSample * 2) >= blurWidth &&
                    opts.outHeight / (inSample * 2) >= blurWidth
                ) {
                    inSample *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = inSample }
                val raw = appCtx.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, decodeOpts)
                } ?: return@runCatching

                val aspect = (raw.height.toFloat() / raw.width.coerceAtLeast(1)).coerceIn(0.8f, 2.3f)
                val targetH = (blurWidth * aspect).toInt().coerceIn(72, 220)
                val small = Bitmap.createScaledBitmap(raw, blurWidth, targetH, true)
                if (small !== raw) raw.recycle()
                val blurred = doubleStackBlur(small)
                if (blurred !== small) small.recycle()
                saveCachedBitmap(appCtx, blurred, CACHED_PICKED_FILE)
                _blurredBackdrop.value = blurred.asImageBitmap()
                lastSourceWasUserPick = true
                lastLoadedMillis = System.currentTimeMillis()
            }
        }
    }

    private fun tryReadSystemWallpaperBitmap(context: Context): Bitmap? {
        val wm = runCatching { WallpaperManager.getInstance(context) }.getOrNull() ?: return null

        val blurWidth = targetBlurWidth()
        // Try direct drawable APIs (works on Android 8–12 and devices permitting read)
        val drawable: Drawable? = runCatching { wm.drawable }.getOrNull()
            ?: runCatching { wm.fastDrawable }.getOrNull()
            ?: runCatching { wm.peekDrawable() }.getOrNull()

        if (drawable != null) {
            val bmp = runCatching { drawableToDownscaledBitmap(drawable, blurWidth) }.getOrNull()
            if (bmp != null) return bmp
        }

        // Fallback: open ParcelFileDescriptor (API 24+) with safe sampling
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val fdBmp = runCatching {
                wm.getWallpaperFile(WallpaperManager.FLAG_SYSTEM)?.use { pfd ->
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFileDescriptor(pfd.fileDescriptor, null, bounds)
                    var inSample = 1
                    while (bounds.outWidth / (inSample * 2) >= blurWidth &&
                        bounds.outHeight / (inSample * 2) >= blurWidth
                    ) {
                        inSample *= 2
                    }
                    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = inSample }
                    val raw = BitmapFactory.decodeFileDescriptor(pfd.fileDescriptor, null, decodeOpts)
                        ?: return@use null
                    val aspect = (raw.height.toFloat() / raw.width.coerceAtLeast(1)).coerceIn(0.8f, 2.3f)
                    val targetH = (blurWidth * aspect).toInt().coerceIn(72, 220)
                    val small = Bitmap.createScaledBitmap(raw, blurWidth, targetH, true)
                    if (small !== raw) raw.recycle()
                    small
                }
            }.getOrNull()
            if (fdBmp != null) return fdBmp
        }
        return null
    }

    private fun buildColorMeshFromSystemWallpaper(context: Context): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return null
        return runCatching {
            val wm = WallpaperManager.getInstance(context)
            val colors = wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM) ?: return@runCatching null
            val c1 = colors.primaryColor.toArgb()
            val c2 = colors.secondaryColor?.toArgb() ?: c1
            val c3 = colors.tertiaryColor?.toArgb() ?: c2

            val w = BLUR_TARGET_WIDTH
            val h = 192
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            paint.shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(c1, c2, c3, c1),
                floatArrayOf(0f, 0.36f, 0.72f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
            // Add soft radial highlights so it feels organic like real wallpaper light
            paint.shader = null
            paint.color = (c2 and 0x00FFFFFF) or (0x99 shl 24)
            canvas.drawCircle(w * 0.22f, h * 0.28f, w * 0.55f, paint)
            paint.color = (c3 and 0x00FFFFFF) or (0x88 shl 24)
            canvas.drawCircle(w * 0.80f, h * 0.72f, w * 0.62f, paint)
            bmp
        }.getOrNull()
    }

    private fun saveCachedBitmap(context: Context, bitmap: Bitmap, filename: String) {
        runCatching {
            val file = File(context.filesDir, filename)
            file.outputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 90, out)
            }
        }
    }

    private fun loadCachedBitmap(context: Context, filename: String): Bitmap? {
        return runCatching {
            val file = File(context.filesDir, filename)
            if (!file.exists()) return@runCatching null
            val opts = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.RGB_565 }
            } else {
                null
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()
    }

    private fun doubleStackBlur(src: Bitmap): Bitmap {
        val result = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            // Single fast pass on Android 8–11 halves CPU time and still renders silky-smooth when upscaled
            fastStackBlur(src, BLUR_LEGACY_RADIUS)
        } else {
            val pass1 = fastStackBlur(src, BLUR_PASS_ONE_RADIUS)
            val pass2 = fastStackBlur(pass1, BLUR_PASS_TWO_RADIUS)
            if (pass1 !== src && pass1 !== pass2) pass1.recycle()
            pass2
        }
        return if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && result.config != Bitmap.Config.RGB_565) {
            val compact = result.copy(Bitmap.Config.RGB_565, false)
            if (compact != null && compact !== result) {
                result.recycle()
                compact
            } else {
                result
            }
        } else {
            result
        }
    }

    private fun drawableToDownscaledBitmap(drawable: Drawable, targetWidth: Int): Bitmap {
        val intrinsicW = drawable.intrinsicWidth.takeIf { it > 0 } ?: 9
        val intrinsicH = drawable.intrinsicHeight.takeIf { it > 0 } ?: 16
        val aspect = (intrinsicH.toFloat() / intrinsicW.toFloat()).coerceIn(0.8f, 2.3f)
        val targetH = (targetWidth * aspect).toInt().coerceIn(96, 220)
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
