package com.example.service

import android.app.ActivityOptions
import android.app.Notification
import android.app.RemoteInput
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.LruCache
import androidx.palette.graphics.Palette
import com.example.data.MediaPlaybackState
import com.example.data.NotificationActionItem
import com.example.data.NotificationItem
import com.example.system.PermissionHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Streams real active Android notifications (including native Notification.Action & RemoteInput
 * inline replies) and active MediaSession playback state with Palette-extracted album art accents.
 */
class PixelNotificationListener : NotificationListenerService() {

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val iconCache = LruCache<String, Bitmap>(32)
    private val labelCache = HashMap<String, String>()

    @Volatile
    private var lastSignature: String = ""

    private var mediaSessionManager: MediaSessionManager? = null
    private var activeMediaController: MediaController? = null
    private val trackColorCache = LruCache<String, Int>(24)
    private var lastTrackKey: String = ""
    private var cachedArtBitmap: Bitmap? = null
    private var cachedArtColor: Int? = null
    private var colorComputedForTrack: Boolean = false
    private var lastPublishedIsPlaying: Boolean = false
    private var lastPublishedDurationMs: Long = 0L
    private var lastPublishedPosMs: Long = 0L

    private val sessionsChangedListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        bindBestMediaController(controllers, forcePublish = true)
    }

    private val mediaCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            publishMediaState(activeMediaController, forcePublish = true)
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            publishMediaState(activeMediaController, forcePublish = true)
        }

        override fun onSessionDestroyed() {
            refreshMediaSessions()
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        setupMediaSessionTracking()
        refreshNotifications()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        teardownMediaSessionTracking()
        instance = null
    }

    override fun onDestroy() {
        teardownMediaSessionTracking()
        ioScope.cancel()
        iconCache.evictAll()
        labelCache.clear()
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        refreshNotifications()
        refreshMediaSessions(forcePublish = false)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        refreshNotifications()
        refreshMediaSessions(forcePublish = false)
    }

    private fun setupMediaSessionTracking() {
        runCatching {
            val msm = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
            mediaSessionManager = msm
            val component = ComponentName(this, PixelNotificationListener::class.java)
            msm.addOnActiveSessionsChangedListener(sessionsChangedListener, component, mainHandler)
            bindBestMediaController(msm.getActiveSessions(component))
        }
    }

    private fun teardownMediaSessionTracking() {
        runCatching {
            mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener)
        }
        runCatching {
            activeMediaController?.unregisterCallback(mediaCallback)
        }
        activeMediaController = null
        mediaSessionManager = null
        _mediaState.value = MediaPlaybackState(isActive = false)
    }

    fun refreshMediaSessions(forcePublish: Boolean = true) {
        mainHandler.post {
            runCatching {
                val msm = mediaSessionManager
                    ?: (getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager)
                    ?: return@runCatching
                mediaSessionManager = msm
                val component = ComponentName(this, PixelNotificationListener::class.java)
                bindBestMediaController(msm.getActiveSessions(component), forcePublish = forcePublish)
            }
        }
    }

    private fun isRealMediaController(ctrl: MediaController): Boolean {
        val pkg = ctrl.packageName.orEmpty().lowercase()
        if (pkg.isBlank() || pkg == packageName.lowercase()) return false
        if (IGNORED_MEDIA_PACKAGES.contains(pkg)) return false

        val pb = ctrl.playbackState ?: return false
        val stateCode = pb.state
        val isActive = stateCode == PlaybackState.STATE_PLAYING ||
            stateCode == PlaybackState.STATE_BUFFERING ||
            stateCode == PlaybackState.STATE_PAUSED
        if (!isActive) return false

        val meta = ctrl.metadata
        val rawTitle = (meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE))
            ?.trim()
            .orEmpty()
        val rawArtist = (meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE))
            ?.trim()
            .orEmpty()
        val duration = (meta?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L).coerceAtLeast(0L)
        val hasArt = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) != null ||
            meta?.getBitmap(MediaMetadata.METADATA_KEY_ART) != null ||
            meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON) != null

        val lowerTitle = rawTitle.lowercase()
        val titleLooksUnknown = rawTitle.isBlank() ||
            lowerTitle == "<unknown>" ||
            lowerTitle == "unknown" ||
            lowerTitle == "desconhecido" ||
            lowerTitle == "desconocido" ||
            lowerTitle == "null"

        // Reject bogus / short system sound sessions with no real title/metadata
        if (titleLooksUnknown && rawArtist.isBlank() && !hasArt && duration < 5_000L) {
            return false
        }

        // Reject paused sessions that are stale (> 25 min old) or have zero duration and no title
        if (stateCode == PlaybackState.STATE_PAUSED) {
            val ageMs = SystemClock.elapsedRealtime() - pb.lastPositionUpdateTime
            if (pb.lastPositionUpdateTime > 0L && ageMs > STALE_PAUSED_THRESHOLD_MS) {
                return false
            }
            if (titleLooksUnknown && duration == 0L) {
                return false
            }
        }
        return true
    }

    private fun bindBestMediaController(controllers: List<MediaController>?, forcePublish: Boolean = true) {
        val valid = controllers.orEmpty().filter { isRealMediaController(it) }
        val chosen = valid.firstOrNull { ctrl ->
            val st = ctrl.playbackState?.state
            st == PlaybackState.STATE_PLAYING || st == PlaybackState.STATE_BUFFERING
        } ?: valid.firstOrNull { ctrl ->
            val st = ctrl.playbackState?.state
            st == PlaybackState.STATE_PAUSED
        }

        val controllerChanged = chosen?.sessionToken != activeMediaController?.sessionToken
        if (controllerChanged) {
            runCatching { activeMediaController?.unregisterCallback(mediaCallback) }
            activeMediaController = chosen
            runCatching { chosen?.registerCallback(mediaCallback, mainHandler) }
        }
        publishMediaState(chosen, forcePublish = forcePublish || controllerChanged)
    }

    private fun publishMediaState(controller: MediaController?, forcePublish: Boolean = true) {
        if (controller == null || !isRealMediaController(controller)) {
            if (_mediaState.value.isActive) {
                _mediaState.value = MediaPlaybackState(isActive = false)
            }
            return
        }
        val pbState = controller.playbackState
        val stateCode = pbState?.state ?: PlaybackState.STATE_NONE
        val isPlaying = stateCode == PlaybackState.STATE_PLAYING ||
            stateCode == PlaybackState.STATE_BUFFERING
        val meta = controller.metadata
        val pkg = controller.packageName.orEmpty()
        val appName = synchronized(labelCache) {
            labelCache.getOrPut(pkg) {
                runCatching {
                    val ai = packageManager.getApplicationInfo(pkg, 0)
                    packageManager.getApplicationLabel(ai).toString()
                }.getOrDefault(pkg)
            }
        }
        val rawTitle = (meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE))
            ?.trim()
            .orEmpty()
        val cleanTitle = if (rawTitle.isBlank() ||
            rawTitle.equals("<unknown>", ignoreCase = true) ||
            rawTitle.equals("unknown", ignoreCase = true)
        ) {
            appName
        } else {
            rawTitle
        }
        val rawArtist = (meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE))
            ?.trim()
            .orEmpty()
        val cleanArtist = if (rawArtist.equals("<unknown>", ignoreCase = true) ||
            rawArtist.equals("unknown", ignoreCase = true)
        ) {
            ""
        } else {
            rawArtist
        }
        val duration = (meta?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L).coerceAtLeast(0L)
        val position = (pbState?.position ?: 0L).coerceAtLeast(0L)
        val rawArt = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)

        val trackKey = "${pkg}|${cleanTitle}|${cleanArtist}"
        // Re-show automatically if a brand new track/session starts playing
        val dismissedKey = _dismissedMediaKey.value
        if (dismissedKey != null && dismissedKey == trackKey) {
            if (_mediaState.value.isActive) {
                _mediaState.value = MediaPlaybackState(isActive = false)
            }
            return
        } else if (dismissedKey != null && isPlaying && dismissedKey != trackKey) {
            _dismissedMediaKey.value = null
        }

        val isSameTrack = trackKey == lastTrackKey
        if (!forcePublish &&
            isSameTrack &&
            _mediaState.value.isActive &&
            isPlaying == lastPublishedIsPlaying &&
            duration == lastPublishedDurationMs &&
            kotlin.math.abs(position - lastPublishedPosMs) < 3_000L
        ) {
            // Avoid redundant recompositions / battery wakeups on identical notification refreshes
            return
        }

        val smallArt: Bitmap? = if (isSameTrack && cachedArtBitmap != null && !cachedArtBitmap!!.isRecycled) {
            cachedArtBitmap
        } else {
            val scaled = rawArt?.let { src ->
                runCatching {
                    val maxDim = 256
                    if (src.width > maxDim || src.height > maxDim) {
                        val scale = maxDim.toFloat() / maxOf(src.width, src.height)
                        Bitmap.createScaledBitmap(
                            src,
                            (src.width * scale).toInt().coerceAtLeast(1),
                            (src.height * scale).toInt().coerceAtLeast(1),
                            true
                        )
                    } else {
                        src
                    }
                }.getOrNull()
            }
            if (isSameTrack) {
                scaled ?: cachedArtBitmap
            } else {
                scaled
            }
        }

        val lruColor = trackColorCache.get(trackKey)
        if (!isSameTrack) {
            lastTrackKey = trackKey
            cachedArtBitmap = smallArt
            cachedArtColor = lruColor
            colorComputedForTrack = lruColor != null
        } else if (cachedArtBitmap == null && smallArt != null) {
            cachedArtBitmap = smallArt
        }

        val currentAccent = cachedArtColor ?: lruColor
        lastPublishedIsPlaying = isPlaying
        lastPublishedDurationMs = duration
        lastPublishedPosMs = position

        _mediaState.value = MediaPlaybackState(
            isActive = true,
            isPlaying = isPlaying,
            title = cleanTitle,
            artist = cleanArtist,
            appName = appName,
            packageName = pkg,
            albumArt = smallArt,
            accentColorArgb = currentAccent,
            durationMs = duration,
            positionMs = position,
            outputLabel = resolveAudioOutputLabel(),
            lastUpdateElapsedMs = SystemClock.elapsedRealtime()
        )

        // Extract Palette color strictly ONCE per unique track when album art is present
        if (!colorComputedForTrack && smallArt != null && !smallArt.isRecycled) {
            colorComputedForTrack = true
            val extractionKey = trackKey
            ioScope.launch {
                val color = runCatching {
                    val palette = Palette.from(smallArt).maximumColorCount(12).generate()
                    palette.getVibrantColor(
                        palette.getLightVibrantColor(
                            palette.getDominantColor(0xFF4A6CF7.toInt())
                        )
                    )
                }.getOrNull()
                if (color != null) {
                    trackColorCache.put(extractionKey, color)
                }
                if (lastTrackKey == extractionKey && color != null) {
                    cachedArtColor = color
                    _mediaState.value = _mediaState.value.copy(accentColorArgb = color)
                }
            }
        }
    }

    private fun resolveAudioOutputLabel(): String {
        return runCatching {
            val am = getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
            if (am != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val devices = am.getDevices(android.media.AudioManager.GET_DEVICES_OUTPUTS)
                val bt = devices.firstOrNull {
                    it.type == android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                        it.type == android.media.AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                        (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                            it.type == android.media.AudioDeviceInfo.TYPE_BLE_HEADSET)
                }
                if (bt != null) return@runCatching bt.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Bluetooth"
                val wired = devices.firstOrNull {
                    it.type == android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                        it.type == android.media.AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                        it.type == android.media.AudioDeviceInfo.TYPE_USB_HEADSET
                }
                if (wired != null) return@runCatching wired.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Headphones"
            }
            ""
        }.getOrDefault("")
    }

    fun refreshNotifications() {
        ioScope.launch {
            val list = runCatching {
                activeNotifications
                    ?.filter { it.packageName != packageName }
                    ?.sortedWith(
                        compareByDescending<StatusBarNotification> {
                            val flags = it.notification?.flags ?: 0
                            val persistent = it.isOngoing ||
                                (flags and Notification.FLAG_ONGOING_EVENT) != 0 ||
                                (flags and Notification.FLAG_NO_CLEAR) != 0
                            if (persistent) 0 else 1
                        }.thenByDescending { it.postTime }
                    )
                    ?.take(30)
                    ?.mapNotNull { sbn -> toItem(sbn) }
                    ?: emptyList()
            }.getOrDefault(emptyList())
            val sig = buildSignature(list)
            if (sig != lastSignature) {
                lastSignature = sig
                _notifications.value = list
            }
            val clearableHistory = list.filter { it.isClearable }
            if (clearableHistory.isNotEmpty()) {
                recordIntoHistory(clearableHistory)
            }
        }
    }

    private fun recordIntoHistory(items: List<NotificationItem>) {
        synchronized(historyLock) {
            val merged = LinkedHashMap<String, NotificationItem>()
            for (item in items) {
                merged["${item.key}|${item.postTime}"] = item
            }
            for (existing in _notificationHistory.value) {
                val id = "${existing.key}|${existing.postTime}"
                if (!merged.containsKey(id)) {
                    merged[id] = existing
                }
            }
            _notificationHistory.value = merged.values
                .sortedByDescending { it.postTime }
                .take(MAX_HISTORY_ITEMS)
        }
    }

    private fun buildSignature(items: List<NotificationItem>): String {
        if (items.isEmpty()) return ""
        return buildString(items.size * 64) {
            for (item in items) {
                append(item.key)
                append('|')
                append(item.postTime)
                append('|')
                append(item.title)
                append('|')
                append(item.text)
                append('|')
                append(item.isClearable)
                append('|')
                append(item.actions.size)
                append(';')
            }
        }
    }

    fun dismissNotification(key: String) {
        val target = _notifications.value.firstOrNull { it.key == key }
        if (target != null && !target.isClearable) return
        val next = _notifications.value.filterNot { it.key == key }
        lastSignature = buildSignature(next)
        _notifications.value = next
        ioScope.launch {
            runCatching { cancelNotification(key) }
        }
    }

    fun clearAllNotifications() {
        val current = _notifications.value
        val clearable = current.filter { it.isClearable }
        if (clearable.isEmpty()) return
        val remaining = current.filterNot { it.isClearable }
        lastSignature = buildSignature(remaining)
        _notifications.value = remaining
        ioScope.launch {
            for (item in clearable) {
                runCatching { cancelNotification(item.key) }
            }
        }
    }

    private fun toItem(sbn: StatusBarNotification): NotificationItem? {
        val notif = sbn.notification ?: return null
        val extras = notif.extras ?: return null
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

        val isAutoCancel = (notif.flags and Notification.FLAG_AUTO_CANCEL) != 0
        val isPersistent = sbn.isOngoing ||
            (notif.flags and Notification.FLAG_ONGOING_EVENT) != 0 ||
            (notif.flags and Notification.FLAG_NO_CLEAR) != 0
        val reallyClearable = sbn.isClearable && !isPersistent

        val parsedActions = notif.actions?.mapIndexedNotNull { idx, action ->
            val actionTitle = action.title?.toString()?.trim().orEmpty()
            if (actionTitle.isEmpty()) return@mapIndexedNotNull null
            val inputs = action.remoteInputs?.filterNotNull().orEmpty()
            val hasFreeFormInput = inputs.any { it.allowFreeFormInput }
            NotificationActionItem(
                index = idx,
                title = actionTitle,
                actionIntent = action.actionIntent,
                remoteInputs = inputs,
                isReply = hasFreeFormInput
            )
        }.orEmpty()

        return NotificationItem(
            key = sbn.key,
            packageName = pkg,
            appName = appName,
            title = title.ifEmpty { appName },
            text = text,
            postTime = sbn.postTime,
            icon = iconBitmap,
            isClearable = reallyClearable,
            contentIntent = notif.contentIntent,
            isAutoCancel = isAutoCancel,
            actions = parsedActions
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
        private val IGNORED_MEDIA_PACKAGES = setOf(
            "android",
            "com.android.systemui",
            "com.android.phone",
            "com.android.server.telecom",
            "com.android.providers.media",
            "com.google.android.providers.media.module",
            "com.android.incallui",
            "com.android.dialer"
        )
        private const val STALE_PAUSED_THRESHOLD_MS = 25L * 60L * 1000L

        private const val MAX_HISTORY_ITEMS = 40
        private val historyLock = Any()

        @Volatile
        var instance: PixelNotificationListener? = null
            private set

        private val _notifications = MutableStateFlow<List<NotificationItem>>(emptyList())
        val notifications: StateFlow<List<NotificationItem>> = _notifications.asStateFlow()

        private val _notificationHistory = MutableStateFlow<List<NotificationItem>>(emptyList())
        val notificationHistory: StateFlow<List<NotificationItem>> = _notificationHistory.asStateFlow()

        fun clearNotificationHistory() {
            synchronized(historyLock) {
                _notificationHistory.value = emptyList()
            }
        }

        private val _mediaState = MutableStateFlow(MediaPlaybackState(isActive = false))
        val mediaState: StateFlow<MediaPlaybackState> = _mediaState.asStateFlow()

        private val _dismissedMediaKey = MutableStateFlow<String?>(null)

        fun dismissCurrentMedia() {
            val current = _mediaState.value
            if (current.isActive) {
                _dismissedMediaKey.value = "${current.packageName}|${current.title}|${current.artist}"
            }
            _mediaState.value = MediaPlaybackState(isActive = false)
        }

        fun toggleMediaPlayPause() {
            val ctrl = instance?.activeMediaController ?: return
            runCatching {
                val st = ctrl.playbackState?.state
                if (st == PlaybackState.STATE_PLAYING || st == PlaybackState.STATE_BUFFERING) {
                    ctrl.transportControls.pause()
                } else {
                    ctrl.transportControls.play()
                }
            }
        }

        fun skipMediaNext() {
            runCatching { instance?.activeMediaController?.transportControls?.skipToNext() }
        }

        fun skipMediaPrevious() {
            runCatching { instance?.activeMediaController?.transportControls?.skipToPrevious() }
        }

        fun seekMediaTo(positionMs: Long) {
            runCatching {
                instance?.activeMediaController?.transportControls?.seekTo(positionMs.coerceAtLeast(0L))
            }
        }

        fun openMediaApp(context: Context) {
            val ctrl = instance?.activeMediaController ?: return
            val pi = ctrl.sessionActivity
            val launched = if (pi != null) {
                runCatching {
                    pi.send()
                    true
                }.getOrDefault(false)
            } else false
            if (!launched) {
                runCatching {
                    val pkg = ctrl.packageName
                    val intent = context.packageManager.getLaunchIntentForPackage(pkg)
                        ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    if (intent != null) context.startActivity(intent)
                }
            }
        }

        fun openAudioOutputSettings(context: Context) {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Intent(Settings.Panel.ACTION_VOLUME)
            } else {
                Intent(Settings.ACTION_SOUND_SETTINGS)
            }
            if (!PermissionHelper.safeStart(context, intent)) {
                PermissionHelper.safeStart(context, Intent(Settings.ACTION_SOUND_SETTINGS))
            }
        }

        fun triggerNotificationAction(
            context: Context,
            item: NotificationItem,
            action: NotificationActionItem
        ): Boolean {
            val pi = action.actionIntent ?: return false
            return runCatching {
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

        fun sendInlineReply(
            context: Context,
            action: NotificationActionItem,
            replyText: String
        ): Boolean {
            val pi = action.actionIntent ?: return false
            val inputs = action.remoteInputs.toTypedArray()
            if (inputs.isEmpty() || replyText.isBlank()) return false
            return runCatching {
                val fillIntent = Intent()
                val bundle = Bundle()
                for (ri in inputs) {
                    bundle.putCharSequence(ri.resultKey, replyText)
                }
                RemoteInput.addResultsToIntent(inputs, fillIntent, bundle)
                pi.send(context, 0, fillIntent)
                true
            }.getOrDefault(false)
        }

        fun canOpenNativeNotificationHistory(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
            return runCatching {
                val intent = Intent("android.settings.NOTIFICATION_HISTORY").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                intent.resolveActivity(context.packageManager) != null
            }.getOrDefault(false)
        }

        fun tryOpenNativeNotificationHistory(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
            return runCatching {
                val intent = Intent("android.settings.NOTIFICATION_HISTORY").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (intent.resolveActivity(context.packageManager) != null) {
                    context.startActivity(intent)
                    true
                } else {
                    false
                }
            }.getOrDefault(false)
        }

        fun openNotificationHistory(context: Context) {
            if (!tryOpenNativeNotificationHistory(context)) {
                // Intentionally no redirect to general notification settings here so callers can show internal modal
            }
        }

        fun openNotificationSettings(context: Context) {
            PermissionHelper.safeStart(context, Intent("android.settings.NOTIFICATION_SETTINGS"))
        }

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
