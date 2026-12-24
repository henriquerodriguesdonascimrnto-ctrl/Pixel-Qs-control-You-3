package com.example.system

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.Settings

/**
 * Discovered third-party Quick Settings TileService entry exposed by installed apps.
 */
data class ThirdPartyQsTile(
    val componentKey: String,
    val packageName: String,
    val serviceName: String,
    val label: String,
    val icon: Bitmap?,
    val isServiceIcon: Boolean = false
)

/**
 * Discovers installed Quick Settings tiles matching android.service.quicksettings.action.QS_TILE
 * and safely launches their owning app (since third-party apps cannot bind another app's TileService).
 */
object ThirdPartyTileDiscovery {
    private const val ACTION_QS_TILE = "android.service.quicksettings.action.QS_TILE"
    private const val MAX_ICON_PX = 64
    private const val MAX_TILES = 40

    fun queryInstalledQsTiles(context: Context): List<ThirdPartyQsTile> {
        val pm = context.packageManager
        val intent = Intent(ACTION_QS_TILE)
        val resolved = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentServices(
                    intent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.GET_META_DATA.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentServices(intent, PackageManager.GET_META_DATA)
            }
        } catch (_: Exception) {
            emptyList()
        }

        val seen = HashSet<String>()
        val result = ArrayList<ThirdPartyQsTile>()
        val ownPkg = context.packageName

        for (info in resolved) {
            if (result.size >= MAX_TILES) break
            val si = info.serviceInfo ?: continue
            val pkg = si.packageName ?: continue
            if (pkg == ownPkg) continue
            val cls = si.name ?: continue
            val key = "$pkg/$cls"
            if (!seen.add(key)) continue

            val label = runCatching {
                val serviceLabel = si.loadLabel(pm)?.toString()?.trim().orEmpty()
                if (serviceLabel.isNotBlank()) serviceLabel
                else si.applicationInfo?.loadLabel(pm)?.toString()?.trim().orEmpty()
            }.getOrDefault("").ifBlank { pkg.substringAfterLast('.') }

            val hasDedicatedIcon = si.icon != 0
            val iconBitmap = runCatching {
                val drawable = if (hasDedicatedIcon) {
                    si.loadIcon(pm)
                } else {
                    si.applicationInfo?.loadIcon(pm) ?: si.loadIcon(pm)
                }
                drawable?.let { drawableToSmallBitmap(it, MAX_ICON_PX) }
            }.getOrNull()

            result.add(
                ThirdPartyQsTile(
                    componentKey = key,
                    packageName = pkg,
                    serviceName = cls,
                    label = label,
                    icon = iconBitmap,
                    isServiceIcon = hasDedicatedIcon
                )
            )
        }

        return result.sortedBy { it.label.lowercase() }
    }

    fun launchThirdPartyTile(context: Context, tile: ThirdPartyQsTile): Boolean {
        val pm = context.packageManager
        val launchIntent = runCatching {
            pm.getLaunchIntentForPackage(tile.packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }
        }.getOrNull()

        if (launchIntent != null && PermissionHelper.safeStart(context, launchIntent)) {
            return true
        }

        // Fallback: try launching explicit TileService preferences intent if supported, else app info
        val qsPrefsIntent = Intent("android.service.quicksettings.action.QS_TILE_PREFERENCES").apply {
            putExtra(Intent.EXTRA_COMPONENT_NAME, ComponentName(tile.packageName, tile.serviceName))
            setPackage(tile.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (PermissionHelper.safeStart(context, qsPrefsIntent)) {
            return true
        }

        val detailsIntent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${tile.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return PermissionHelper.safeStart(context, detailsIntent)
    }

    private fun drawableToSmallBitmap(drawable: Drawable, maxPx: Int): Bitmap? {
        val w = drawable.intrinsicWidth.takeIf { it > 0 } ?: maxPx
        val h = drawable.intrinsicHeight.takeIf { it > 0 } ?: maxPx
        val scale = (maxPx.toFloat() / maxOf(w, h).toFloat()).coerceAtMost(1f)
        val outW = (w * scale).toInt().coerceIn(16, maxPx)
        val outH = (h * scale).toInt().coerceIn(16, maxPx)
        val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, outW, outH)
        drawable.draw(canvas)
        return bmp
    }
}
