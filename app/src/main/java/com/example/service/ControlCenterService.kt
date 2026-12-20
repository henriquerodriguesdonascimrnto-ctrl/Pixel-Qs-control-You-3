package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.R
import com.example.data.AppPreferences
import com.example.data.BatteryMonitor
import com.example.data.LocaleHelper
import com.example.data.ThemeMode
import com.example.data.TriggerPosition
import com.example.receiver.WallpaperChangeReceiver
import com.example.system.PermissionHelper
import com.example.system.SystemController
import com.example.ui.components.ControlCenterOverlayHost
import com.example.ui.theme.ExpressiveColorDatabase
import com.example.ui.theme.PixelQsTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Persistent ForegroundService hosting:
 * 1. Invisible top trigger bar sitting EXACTLY over status_bar_height (min 24.dp),
 *    with x=0, y=0, FLAG_LAYOUT_IN_SCREEN, FLAG_LAYOUT_NO_LIMITS, SHORT_EDGES, and fitInsetsTypes=0 (API 30+).
 * 2. 100% solid 4x4 Jetpack Compose Control Center overlay covering the entire status bar area.
 * 3. Instant native SystemUI shade blocking when blockSystemShade is enabled.
 */
class ControlCenterService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var prefs: AppPreferences
    private lateinit var systemController: SystemController
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var handleView: View? = null
    private var panelView: ComposeView? = null
    private var composeOwner: ServiceComposeOwner? = null

    private var wallpaperReceiver: WallpaperChangeReceiver? = null
    private var batteryReceiver: BroadcastReceiver? = null

    private val dragDeltaPx = MutableStateFlow(0f)

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        prefs = AppPreferences.getInstance(this)
        systemController = SystemController.getInstance(this)

        createNotificationChannel()
        startForegroundSafe()
        registerDynamicReceivers()
        setupTopGestureHandle()
        observePreferences()
        _isRunning.value = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                prefs.setServiceEnabled(false)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_OPEN_PANEL -> {
                markTriggerActivated()
                if (prefs.state.value.blockSystemShade) {
                    systemController.dismissNativeShade()
                }
                showPanel()
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        _isRunning.value = false
        isPanelOpen = false
        removePanelView()
        removeHandleView()
        unregisterDynamicReceivers()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val localized = LocaleHelper.wrapContext(this, prefs.state.value.appLanguage)
            val channel = NotificationChannel(
                CHANNEL_ID,
                localized.getString(R.string.service_notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = localized.getString(R.string.service_notification_channel_desc)
                setShowBadge(false)
                setSound(null, null)
                enableVibration(false)
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    private fun startForegroundSafe() {
        val localized = LocaleHelper.wrapContext(this, prefs.state.value.appLanguage)
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(localized.getString(R.string.app_name))
            .setContentText(localized.getString(R.string.service_notification_text))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openAppIntent)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun registerDynamicReceivers() {
        wallpaperReceiver = WallpaperChangeReceiver()
        ContextCompat.registerReceiver(
            this,
            wallpaperReceiver,
            IntentFilter(Intent.ACTION_WALLPAPER_CHANGED),
            ContextCompat.RECEIVER_EXPORTED
        )

        batteryReceiver = BatteryMonitor.createReceiver { _, _ ->
            systemController.refreshStatus()
        }
        ContextCompat.registerReceiver(
            this,
            batteryReceiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    private fun unregisterDynamicReceivers() {
        runCatching { wallpaperReceiver?.let { unregisterReceiver(it) } }
        runCatching { batteryReceiver?.let { unregisterReceiver(it) } }
        wallpaperReceiver = null
        batteryReceiver = null
    }

    private fun observePreferences() {
        serviceScope.launch {
            prefs.state.collect { snap ->
                updateHandleLayout(snap.triggerPosition)
            }
        }
    }

    private fun dpToPx(dp: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        dp.toFloat(),
        resources.displayMetrics
    ).toInt()

    /**
     * Exact system status bar height (minimum 24.dp), never spilling below the status bar.
     */
    private fun getExactStatusBarHeightPx(): Int =
        readSystemStatusBarHeightPx(this)

    private fun computeHandleWidthAndGravity(position: TriggerPosition): Pair<Int, Int> {
        val screenWidth = resources.displayMetrics.widthPixels
        return when (position) {
            TriggerPosition.FULL ->
                WindowManager.LayoutParams.MATCH_PARENT to (Gravity.TOP or Gravity.START)
            TriggerPosition.LEFT_HALF ->
                (screenWidth / 2) to (Gravity.TOP or Gravity.START)
            TriggerPosition.RIGHT_HALF ->
                (screenWidth / 2) to (Gravity.TOP or Gravity.END)
        }
    }

    private fun setupTopGestureHandle() {
        if (!Settings.canDrawOverlays(this)) return
        if (handleView != null) return

        val view = View(this).apply {
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            var startY = 0f
            var opened = false
            setOnTouchListener { _, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        startY = event.rawY
                        opened = false
                        markTriggerActivated()
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dy = event.rawY - startY
                        if (dy > 8f) {
                            markTriggerActivated()
                            if (!opened) {
                                opened = true
                                if (prefs.state.value.blockSystemShade) {
                                    systemController.dismissNativeShade()
                                }
                                showPanel()
                            }
                            dragDeltaPx.value = dy.coerceAtLeast(0f)
                        }
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        if (opened) {
                            dragDeltaPx.value = -1f
                        }
                        opened = false
                        true
                    }
                    else -> true
                }
            }
        }

        val snap = prefs.state.value
        val (widthPx, gravity) = computeHandleWidthAndGravity(snap.triggerPosition)

        val params = WindowManager.LayoutParams(
            widthPx,
            getExactStatusBarHeightPx(),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            this.gravity = gravity
            x = 0
            y = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                fitInsetsTypes = 0
            }
        }

        runCatching {
            windowManager.addView(view, params)
            handleView = view
        }
    }

    private fun updateHandleLayout(position: TriggerPosition) {
        val v = handleView ?: return
        val lp = v.layoutParams as? WindowManager.LayoutParams ?: return
        val targetHeight = getExactStatusBarHeightPx()
        val (targetWidth, targetGravity) = computeHandleWidthAndGravity(position)
        if (lp.height != targetHeight || lp.width != targetWidth || lp.gravity != targetGravity) {
            lp.height = targetHeight
            lp.width = targetWidth
            lp.gravity = targetGravity
            lp.x = 0
            lp.y = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                lp.fitInsetsTypes = 0
            }
            runCatching {
                windowManager.updateViewLayout(v, lp)
            }
        }
    }

    private fun removeHandleView() {
        handleView?.let {
            runCatching { windowManager.removeView(it) }
        }
        handleView = null
    }

    @Suppress("DEPRECATION")
    private fun applyFullscreenImmersive(view: View) {
        view.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            view.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                override fun onViewAttachedToWindow(v: View) {
                    v.windowInsetsController?.apply {
                        systemBarsBehavior =
                            WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                        hide(WindowInsets.Type.statusBars())
                    }
                }
                override fun onViewDetachedFromWindow(v: View) {
                    v.removeOnAttachStateChangeListener(this)
                }
            })
        }
    }

    private fun showPanel() {
        if (!Settings.canDrawOverlays(this)) return
        isPanelOpen = true
        systemController.refreshStatus()
        PixelNotificationListener.instance?.refreshNotifications()

        if (panelView != null) return

        val owner = ServiceComposeOwner()
        owner.onCreate()
        owner.onResume()
        composeOwner = owner

        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            applyFullscreenImmersive(this)
            setContent {
                val snap by prefs.state.collectAsState()
                val sysStatus by systemController.status.collectAsState()
                val notifications by PixelNotificationListener.notifications.collectAsState()
                val palette = ExpressiveColorDatabase.getById(snap.activePaletteId)
                val dark = when (snap.themeMode) {
                    ThemeMode.SYSTEM -> isSystemInDarkTheme()
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                }
                val dragOffset by dragDeltaPx.collectAsState()
                val localizedCtx = remember(snap.appLanguage) {
                    LocaleHelper.wrapContext(this@ControlCenterService, snap.appLanguage)
                }

                CompositionLocalProvider(LocalContext provides localizedCtx) {
                    PixelQsTheme(
                        palette = palette,
                        darkTheme = dark,
                        amoledDeepBlack = snap.amoledDeepBlack
                    ) {
                        ControlCenterOverlayHost(
                            systemStatus = sysStatus,
                            notifications = notifications,
                            tileLayout = snap.tileLayout,
                            controller = systemController,
                            externalDragPx = dragOffset,
                            onUpdateTileLayout = { updated ->
                                prefs.setTileLayout(updated)
                            },
                            onResetTileLayout = {
                                prefs.resetTileLayout()
                            },
                            onOpenSettings = {
                                hidePanel()
                                val intent = Intent(this@ControlCenterService, MainActivity::class.java).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                    putExtra(MainActivity.EXTRA_OPEN_SETTINGS, true)
                                }
                                startActivity(intent)
                            },
                            onNotificationClick = { item ->
                                hidePanel()
                                PixelNotificationListener.openNotification(this@ControlCenterService, item)
                            },
                            onDismissNotification = { key ->
                                PixelNotificationListener.instance?.dismissNotification(key)
                            },
                            onClearAllNotifications = {
                                PixelNotificationListener.instance?.clearAllNotifications()
                            },
                            onRequestNotificationAccess = {
                                hidePanel()
                                PermissionHelper.openNotificationListenerSettings(this@ControlCenterService)
                            },
                            onClose = {
                                hidePanel()
                            }
                        )
                    }
                }
            }
        }

        @Suppress("DEPRECATION")
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_FULLSCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.OPAQUE
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                fitInsetsTypes = 0
            }
        }

        runCatching {
            windowManager.addView(view, params)
            panelView = view
        }.onFailure {
            isPanelOpen = false
            owner.onDestroy()
            composeOwner = null
        }
    }

    private fun hidePanel() {
        isPanelOpen = false
        dragDeltaPx.value = 0f
        removePanelView()
    }

    @Suppress("DEPRECATION")
    private fun removePanelView() {
        panelView?.let { v ->
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    v.windowInsetsController?.show(WindowInsets.Type.statusBars())
                }
                v.systemUiVisibility = View.SYSTEM_UI_FLAG_VISIBLE
                windowManager.removeView(v)
            }
        }
        panelView = null
        composeOwner?.onDestroy()
        composeOwner = null
    }

    private class ServiceComposeOwner :
        SavedStateRegistryOwner,
        ViewModelStoreOwner {
        private val lifecycleRegistry = LifecycleRegistry(this)
        private val savedStateRegistryController = SavedStateRegistryController.create(this)
        override val viewModelStore = ViewModelStore()
        override val lifecycle: Lifecycle get() = lifecycleRegistry
        override val savedStateRegistry: SavedStateRegistry
            get() = savedStateRegistryController.savedStateRegistry

        fun onCreate() {
            savedStateRegistryController.performRestore(null)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        }

        fun onResume() {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }

        fun onDestroy() {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
            viewModelStore.clear()
        }
    }

    companion object {
        private const val CHANNEL_ID = "pixel_qs_persistent_channel"
        private const val NOTIFICATION_ID = 1601
        private const val TRIGGER_GUARD_WINDOW_MS = 1800L
        const val ACTION_STOP = "com.example.action.STOP_QS_SERVICE"
        const val ACTION_OPEN_PANEL = "com.example.action.OPEN_QS_PANEL"

        @Volatile
        var isPanelOpen: Boolean = false
            private set

        @Volatile
        private var lastTriggerMillis: Long = 0L

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun markTriggerActivated() {
            lastTriggerMillis = System.currentTimeMillis()
        }

        fun isWithinTriggerGuardWindow(): Boolean =
            System.currentTimeMillis() - lastTriggerMillis <= TRIGGER_GUARD_WINDOW_MS

        fun readSystemStatusBarHeightPx(context: Context): Int {
            val minPx = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                24f,
                context.resources.displayMetrics
            ).toInt()
            val resId = context.resources.getIdentifier("status_bar_height", "dimen", "android")
            val sysPx = if (resId > 0) context.resources.getDimensionPixelSize(resId) else minPx
            return sysPx.coerceAtLeast(minPx)
        }

        fun readSystemStatusBarHeightDp(context: Context): Int {
            val px = readSystemStatusBarHeightPx(context)
            return (px / context.resources.displayMetrics.density).toInt().coerceAtLeast(24)
        }

        fun start(context: Context) {
            val intent = Intent(context, ControlCenterService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, ControlCenterService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.stopService(intent) }
        }
    }
}
