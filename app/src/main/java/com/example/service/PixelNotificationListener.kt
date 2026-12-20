package com.example.service

import android.app.ActivityOptions
import android.app.Notification
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.LruCache
import com.example.data.NotificationItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Streams real active Android notifications on Dispatchers.IO with in-memory
 * icon/app-label caches so scrolling and pulling the Control Center stays at 60 fps.
 */
class PixelNotificationListener : NotificationListenerService() {

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val iconCache = LruCache<String, Bitmap>(32)
    private val labelCache = HashMap<String, String>()
    @Volatile
    private var lastSignature: String = ""

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        refreshNotifications()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        instance = null
    }

    override fun onDestroy() {
        ioScope.cancel()
        iconCache.evictAll()
        labelCache.clear()
        super.onDestroy()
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
        ioScope.launch {
            val list = runCatching {
                activeNotifications
                    ?.filter { !it.isOngoing && it.packageName != packageName }
                    ?.sortedByDescending { it.postTime }
                    ?.take(25)
                    ?.mapNotNull { sbn -> toItem(sbn) }
                    ?: emptyList()
            }.getOrDefault(emptyList())
            val sig = buildSignature(list)
            if (sig != lastSignature) {
                lastSignature = sig
                _notifications.value = list
            }
        }
    }

    private fun buildSignature(items: List<NotificationItem>): String {
        if (items.isEmpty()) return ""
        return buildString(items.size * 48) {
            for (item in items) {
                append(item.key)
                append('|')
                append(item.postTime)
                append('|')
                append(item.title)
                append('|')
                append(item.text)
                append(';')
            }
        }
    }

    fun dismissNotification(key: String) {
        val next = _notifications.value.filterNot { it.key == key }
        lastSignature = buildSignature(next)
        _notifications.value = next
        ioScope.launch {
            runCatching { cancelNotification(key) }
        }
    }

    fun clearAllNotifications() {
        val next = _notifications.value.filterNot { it.isClearable }
        lastSignature = buildSignature(next)
        _notifications.value = next
        ioScope.launch {
            runCatching { cancelAllNotifications() }
        }
    }

    private fun toItem(sbn: StatusBarNotification): NotificationItem? {
        val extras = sbn.notification.extras ?: return null
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty().trim()
        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty().trim()
        if (title.isEmpty() && text.isEmpty()) return null

        val pkg = sbn.packageName
        val appName = synchronized(labelCache) {
            labelCache.getOrPut(pkg) {
                runCatching {
                    val ai = packageManager.getApplicationInfo(pkg, 0)
                    packageManager.getApplicationLabel(ai).toString()
                }.getOrDefault(pkg)
            }
        }

        val iconBitmap = iconCache.get(pkg) ?: runCatching {
            val drawable = packageManager.getApplicationIcon(pkg)
            val bmp = drawableToSmallBitmap(drawable, 64)
            iconCache.put(pkg, bmp)
            bmp
        }.getOrNull()

        val isAutoCancel = (sbn.notification.flags and Notification.FLAG_AUTO_CANCEL) != 0

        return NotificationItem(
            key = sbn.key,
            packageName = pkg,
            appName = appName,
            title = title.ifEmpty { appName },
            text = text,
            postTime = sbn.postTime,
            icon = iconBitmap,
            isClearable = sbn.isClearable,
            contentIntent = sbn.notification.contentIntent,
            isAutoCancel = isAutoCancel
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

        /**
         * Launches the notification's original PendingIntent (falling back to the app's launch
         * intent with FLAG_ACTIVITY_NEW_TASK), and cancels it if FLAG_AUTO_CANCEL is set.
         */
        fun openNotification(context: Context, item: NotificationItem) {
            var launched = false
            val pi = item.contentIntent
            if (pi != null) {
                launched = runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        val opts = ActivityOptions.makeBasic()
                            .setPendingIntentBackgroundActivityStartMode(
                                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                            )
                        pi.send(context, 0, null, null, null, null, opts.toBundle())
                    } else {
                        pi.send()
                    }
                    true
                }.getOrDefault(false)
            }

            if (!launched) {
                runCatching {
                    val launchIntent = context.packageManager.getLaunchIntentForPackage(item.packageName)
                        ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    if (launchIntent != null) {
                        context.startActivity(launchIntent)
                    }
                }
            }

            if (item.isAutoCancel) {
                instance?.dismissNotification(item.key)
            }
        }
    }
}
