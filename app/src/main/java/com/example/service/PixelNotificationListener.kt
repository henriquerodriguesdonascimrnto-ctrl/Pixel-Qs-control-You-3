package com.example.service

import android.app.Notification
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.data.NotificationItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Streams real active Android notifications into the Stage 1 Pixel QS panel.
 */
class PixelNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        refreshNotifications()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        instance = null
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        refreshNotifications()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        refreshNotifications()
    }

    fun refreshNotifications() {
        val list = try {
            activeNotifications
                ?.filter { !it.isOngoing && it.packageName != packageName }
                ?.sortedByDescending { it.postTime }
                ?.take(25)
                ?.mapNotNull { sbn -> toItem(sbn) }
                ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
        _notifications.value = list
    }

    fun dismissNotification(key: String) {
        try {
            cancelNotification(key)
        } catch (_: Exception) {
        }
        _notifications.value = _notifications.value.filterNot { it.key == key }
    }

    fun clearAllNotifications() {
        try {
            cancelAllNotifications()
        } catch (_: Exception) {
        }
        _notifications.value = _notifications.value.filterNot { it.isClearable }
    }

    private fun toItem(sbn: StatusBarNotification): NotificationItem? {
        val extras = sbn.notification.extras ?: return null
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty().trim()
        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty().trim()
        if (title.isEmpty() && text.isEmpty()) return null

        val appName = try {
            val ai = packageManager.getApplicationInfo(sbn.packageName, 0)
            packageManager.getApplicationLabel(ai).toString()
        } catch (_: PackageManager.NameNotFoundException) {
            sbn.packageName
        }

        val iconBitmap = try {
            val drawable = packageManager.getApplicationIcon(sbn.packageName)
            drawableToSmallBitmap(drawable, 72)
        } catch (_: Exception) {
            null
        }

        return NotificationItem(
            key = sbn.key,
            packageName = sbn.packageName,
            appName = appName,
            title = title.ifEmpty { appName },
            text = text,
            postTime = sbn.postTime,
            icon = iconBitmap,
            isClearable = sbn.isClearable
        )
    }

    private fun drawableToSmallBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return Bitmap.createScaledBitmap(drawable.bitmap, sizePx, sizePx, true)
        }
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(canvas)
        return bmp
    }

    companion object {
        @Volatile
        var instance: PixelNotificationListener? = null
            private set

        private val _notifications = MutableStateFlow<List<NotificationItem>>(emptyList())
        val notifications: StateFlow<List<NotificationItem>> = _notifications.asStateFlow()
    }
}
