package com.example.service

import android.app.KeyguardManager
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
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.view.animation.AccelerateInterpolator
import java.util.function.Consumer
import kotlin.math.abs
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
import com.example.data.AnimationSpeed
import com.example.data.AppPreferences
import com.example.data.BatteryMonitor
import com.example.data.LocaleHelper
import com.example.data.ThemeMode
import com.example.data.TriggerPosition
import com.example.data.WallpaperBlurHelper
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
 * 1. Top gesture trigger overlay using TYPE_ACCESSIBILITY_OVERLAY when Accessibility is active
 *    (so it renders above the SystemUI status bar on Android 8–16), with automatic fallback to
 *    TYPE_APPLICATION_OVERLAY otherwise.
 * 2. Minimum non-zero alpha background (Color.argb(1, 0, 0, 0)) so Android's touch compositor
 *    never drops touches on the invisible strip.
 * 3. Adjustable height (24dp–64dp, default 40dp) with optional 3-second visual guide preview.
 * 4. 100% solid 4x4 Jetpack Compose Control Center overlay (also prefers TYPE_ACCESSIBILITY_OVERLAY).
 */
class ControlCenterService : Service() {

    private lateinit var appWindowManager: WindowManager
    private lateinit var prefs: AppPreferences
    private lateinit var systemController: SystemController
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())

    private var handleView: View? = null
    private var handleWindowManager: WindowManager? = null
    private var handleUsesA11yOverlay: Boolean = false

    private var panelView: ComposeView? = null
    private var panelWindowManager: WindowManager? = null
    private var panelUsesA11yOverlay: Boolean = false
    private var composeOwner: ServiceComposeOwner? = null

    private var wallpaperReceiver: WallpaperChangeReceiver? = null
    private var batteryReceiver: BroadcastReceiver? = null

    private val dragDeltaPx = MutableStateFlow(0f)
    private val triggerReleaseSeq = MutableStateFlow(0L)
    private val triggerReleaseVelocityY = MutableStateFlow(0f)
    private val _isPanelVisible = MutableStateFlow(false)
    private val _openedFromDrag = MutableStateFlow(false)
    private val _liveBlurActive = MutableStateFlow(false)
    private var lastAppliedBlurRadius: Int = -1
    private var crossWindowBlurListener: Consumer<Boolean>? = null
    private var guideHideRunnable: Runnable? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
        appWindowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        prefs = AppPreferences.getInstance(this)
        systemController = SystemController.getInstance(this)

        registerCrossWindowBlurListener()
        createNotificationChannel()
        startForegroundSafe()
        registerDynamicReceivers()
        setupTopGestureHandle()
        preloadPanelView()
        observePreferences()
        serviceScope.launch {
            WallpaperBlurHelper.refreshFromSystemWallpaper(this@ControlCenterService, force = false)
        }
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
                openStageOne(dismissNative = true)
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        guideHideRunnable?.let { mainHandler.removeCallbacks(it) }
        guideHideRunnable = null
        _isRunning.value = false
        _usingAccessibilityOverlay.value = false
        isPanelOpen = false
        isClosing = false
        _isPanelVisible.value = false
        _openedFromDrag.value = false
        unregisterCrossWindowBlurListener()
        removePanelView()
        removeHandleView()
        unregisterDynamicReceivers()
        serviceScope.cancel()
        if (instance === this) instance = null
        super.onDestroy()
    }

    private fun registerCrossWindowBlurListener() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                _liveBlurActive.value = appWindowManager.isCrossWindowBlurEnabled
                val listener = Consumer<Boolean> { enabled ->
                    _liveBlurActive.value = enabled
                    if (!enabled) {
                        lastAppliedBlurRadius = -1
                    }
                }
                crossWindowBlurListener = listener
                appWindowManager.addCrossWindowBlurEnabledListener(mainExecutor, listener)
            }.onFailure {
                _liveBlurActive.value = false
            }
        } else {
            _liveBlurActive.value = false
        }
    }

    private fun unregisterCrossWindowBlurListener() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            crossWindowBlurListener?.let { listener ->
                runCatching {
                    appWindowManager.removeCrossWindowBlurEnabledListener(listener)
                }
            }
        }
        crossWindowBlurListener = null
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
                if (handleView == null) {
                    setupTopGestureHandle()
                } else {
                    updateHandleLayout(snap.triggerPosition, snap.triggerHeightDp)
                }
                if (!snap.showTriggerGuide) {
                    clearGuideHighlight()
                }
            }
        }
    }

    private fun dpToPx(dp: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        dp.toFloat(),
        resources.displayMetrics
    ).toInt()

    private fun resolveTriggerHeightPx(heightDp: Int): Int =
        dpToPx(heightDp.coerceIn(MIN_TRIGGER_HEIGHT_DP, MAX_TRIGGER_HEIGHT_DP))

    /**
     * Exact Gravity.TOP or Gravity.START positioning with x=0 (FULL/LEFT_HALF) or x=screenWidth/2 (RIGHT_HALF).
     */
    private fun computeHandleBounds(position: TriggerPosition): Pair<Int, Int> {
        val screenWidth = resources.displayMetrics.widthPixels
        return when (position) {
            TriggerPosition.FULL -> WindowManager.LayoutParams.MATCH_PARENT to 0
            TriggerPosition.LEFT_HALF -> (screenWidth / 2) to 0
            TriggerPosition.RIGHT_HALF -> (screenWidth / 2) to (screenWidth / 2)
        }
    }

    private fun resolveOverlayTarget(): Triple<Context, WindowManager, Boolean>? {
        val a11y = PixelAccessibilityService.instance
        if (a11y != null) {
            val a11yWm = runCatching {
                a11y.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            }.getOrNull()
            if (a11yWm != null) {
                return Triple(a11y, a11yWm, true)
            }
        }
        return if (Settings.canDrawOverlays(this)) {
            Triple(this, appWindowManager, false)
        } else {
            null
        }
    }

    private fun reattachHandleForAccessibilityChange() {
        mainHandler.post {
            val a11yConnected = PixelAccessibilityService.instance != null
            if (handleView == null || handleUsesA11yOverlay != a11yConnected) {
                removeHandleView()
                setupTopGestureHandle()
            }
            if (panelView == null || panelUsesA11yOverlay != a11yConnected) {
                val reopenAfter = isPanelOpen
                removePanelView()
                preloadPanelView()
                if (reopenAfter) showPanel()
            }
        }
    }

    private fun buildTriggerTouchView(contextForView: Context): View = View(contextForView).apply {
        // Non-zero minimum alpha so Android's touch compositor never ignores touches
        setBackgroundColor(INVISIBLE_TOUCH_COLOR)
        var startY = 0f
        var opened = false
        var velocityTracker: VelocityTracker? = null

        fun finishDrag(event: MotionEvent?) {
            val vy = if (velocityTracker != null) {
                event?.let { velocityTracker?.addMovement(it) }
                velocityTracker?.computeCurrentVelocity(1000)
                val computed = velocityTracker?.yVelocity ?: 0f
                velocityTracker?.recycle()
                velocityTracker = null
                computed
            } else {
                0f
            }
            if (opened) {
                triggerReleaseVelocityY.value = vy
                triggerReleaseSeq.value = triggerReleaseSeq.value + 1L
                dragDeltaPx.value = -1f
            }
            opened = false
        }

        setOnTouchListener { _, event ->
            // NEVER drop an already-active drag gesture just because isPanelOpen flipped true mid-pull!
            // Only ignore starting a NEW gesture while open, closing, in cooldown, or screen off.
            if (!opened && (isPanelOpen || isClosing || isInCloseCooldown() || isScreenOff(this@ControlCenterService))) {
                return@setOnTouchListener false
            }
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    velocityTracker?.recycle()
                    velocityTracker = VelocityTracker.obtain().apply { addMovement(event) }
                    startY = event.rawY
                    opened = false
                    dragDeltaPx.value = 0f
                    markTriggerActivated()
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    velocityTracker?.addMovement(event)
                    val dy = event.rawY - startY
                    if (dy > 6f || opened) {
                        markTriggerActivated()
                        val clampedDy = dy.coerceAtLeast(1f)
                        if (!opened) {
                            opened = true
                            _openedFromDrag.value = true
                            dragDeltaPx.value = clampedDy
                            openStageOne(
                                dismissNative = prefs.state.value.blockSystemShade,
                                fromDrag = true
                            )
                        } else {
                            dragDeltaPx.value = clampedDy
                        }
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    finishDrag(event)
                    true
                }
                else -> true
            }
        }
    }

    private fun buildHandleLayoutParams(
        widthPx: Int,
        heightPx: Int,
        offsetX: Int,
        useA11yOverlay: Boolean
    ): WindowManager.LayoutParams {
        val windowType = when {
            useA11yOverlay -> WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ->
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else -> @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
        }

        @Suppress("DEPRECATION")
        val handleFlags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED

        return WindowManager.LayoutParams(
            widthPx,
            heightPx,
            windowType,
            handleFlags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = offsetX
            y = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                fitInsetsTypes = 0
            }
        }
    }

    private fun setupTopGestureHandle() {
        if (handleView != null) return

        val snap = prefs.state.value
        val (widthPx, offsetX) = computeHandleBounds(snap.triggerPosition)
        val heightPx = resolveTriggerHeightPx(snap.triggerHeightDp)

        val target = resolveOverlayTarget() ?: return
        val (targetCtx, targetWm, usesA11y) = target

        val primaryView = buildTriggerTouchView(targetCtx)
        val primaryParams = buildHandleLayoutParams(widthPx, heightPx, offsetX, usesA11y)

        val attachedPrimary = runCatching {
            targetWm.addView(primaryView, primaryParams)
            handleView = primaryView
            handleWindowManager = targetWm
            handleUsesA11yOverlay = usesA11y
            _usingAccessibilityOverlay.value = usesA11y
        }.isSuccess

        // If TYPE_ACCESSIBILITY_OVERLAY fails for any reason, fall back cleanly to TYPE_APPLICATION_OVERLAY
        if (!attachedPrimary && usesA11y && Settings.canDrawOverlays(this)) {
            val fallbackView = buildTriggerTouchView(this)
            val fallbackParams = buildHandleLayoutParams(widthPx, heightPx, offsetX, false)
            runCatching {
                appWindowManager.addView(fallbackView, fallbackParams)
                handleView = fallbackView
                handleWindowManager = appWindowManager
                handleUsesA11yOverlay = false
                _usingAccessibilityOverlay.value = false
            }
        }
    }

    private fun updateHandleLayout(position: TriggerPosition, heightDp: Int) {
        val v = handleView ?: return
        val wm = handleWindowManager ?: return
        val lp = v.layoutParams as? WindowManager.LayoutParams ?: return
        val targetHeight = resolveTriggerHeightPx(heightDp)
        val (targetWidth, targetOffsetX) = computeHandleBounds(position)

        if (lp.height != targetHeight ||
            lp.width != targetWidth ||
            lp.x != targetOffsetX ||
            lp.y != 0 ||
            lp.gravity != (Gravity.TOP or Gravity.START)
        ) {
            lp.height = targetHeight
            lp.width = targetWidth
            lp.gravity = Gravity.TOP or Gravity.START
            lp.x = targetOffsetX
            lp.y = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                lp.fitInsetsTypes = 0
            }
            runCatching {
                wm.updateViewLayout(v, lp)
            }
        }
    }

    private fun showGuideTemporarily() {
        mainHandler.post {
            val v = handleView ?: run {
                setupTopGestureHandle()
                handleView
            } ?: return@post
            v.setBackgroundColor(GUIDE_HIGHLIGHT_COLOR)
            guideHideRunnable?.let { mainHandler.removeCallbacks(it) }
            val hideTask = Runnable {
                handleView?.setBackgroundColor(INVISIBLE_TOUCH_COLOR)
            }
            guideHideRunnable = hideTask
            mainHandler.postDelayed(hideTask, GUIDE_FLASH_DURATION_MS)
        }
    }

    private fun clearGuideHighlight() {
        mainHandler.post {
            guideHideRunnable?.let { mainHandler.removeCallbacks(it) }
            guideHideRunnable = null
            handleView?.setBackgroundColor(INVISIBLE_TOUCH_COLOR)
        }
    }

    private fun removeHandleView() {
        val wm = handleWindowManager ?: appWindowManager
        handleView?.let {
            runCatching { wm.removeView(it) }
        }
        handleView = null
        handleWindowManager = null
        handleUsesA11yOverlay = false
    }

    fun openStageOne(dismissNative: Boolean = true, fromDrag: Boolean = false) {
        val action = {
            if (!isPanelOpen && !isClosing && !isInCloseCooldown() && !isScreenOff(this)) {
                markTriggerActivated()
                _openedFromDrag.value = fromDrag
                val isLocked = isKeyguardLocked(this)
                if (dismissNative && !isLocked && prefs.state.value.blockSystemShade) {
                    systemController.dismissNativeShade()
                }
                showPanel()
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action()
        } else {
            mainHandler.post { action() }
        }
    }

    @Suppress("DEPRECATION")
    private fun applyFullscreenImmersive(view: View) {
        view.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && view.isAttachedToWindow) {
            runCatching {
                view.windowInsetsController?.apply {
                    systemBarsBehavior =
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun restoreStatusBar(view: View) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && view.isAttachedToWindow) {
                view.windowInsetsController?.show(
                    WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars()
                )
            }
            view.systemUiVisibility = View.SYSTEM_UI_FLAG_VISIBLE
        }
    }

    private fun maxBlurRadiusPx(): Int = dpToPx(MAX_LIVE_BLUR_DP).coerceIn(1, 140)

    private fun buildPanelLayoutParams(
        useA11yOverlay: Boolean,
        interactive: Boolean,
        blurRadiusPx: Int = 0
    ): WindowManager.LayoutParams {
        val windowType = when {
            useA11yOverlay -> WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ->
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else -> @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
        }

        val applyLiveBlur = interactive &&
            blurRadiusPx > 0 &&
            _liveBlurActive.value &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

        @Suppress("DEPRECATION")
        var flags = if (interactive) {
            WindowManager.LayoutParams.FLAG_FULLSCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
        } else {
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
        }

        if (applyLiveBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            flags = flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
        }

        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            windowType,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = 0
            if (applyLiveBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                blurBehindRadius = blurRadiusPx.coerceIn(0, maxBlurRadiusPx())
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                fitInsetsTypes = 0
            }
        }
    }

    private fun updateLiveBlurRadius(openFrac: Float) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || !_liveBlurActive.value) return
        if (!isPanelOpen || isClosing) return
        val view = panelView ?: return
        val wm = panelWindowManager ?: return
        val maxR = maxBlurRadiusPx()
        val targetRadius = (openFrac.coerceIn(0f, 1f) * maxR).toInt()
        val atBoundary = targetRadius == 0 || targetRadius == maxR
        if (targetRadius == lastAppliedBlurRadius) return
        if (!atBoundary && abs(targetRadius - lastAppliedBlurRadius) < 4) return
        lastAppliedBlurRadius = targetRadius
        runCatching {
            wm.updateViewLayout(
                view,
                buildPanelLayoutParams(panelUsesA11yOverlay, interactive = true, blurRadiusPx = targetRadius)
            )
        }
    }

    /**
     * Pre-loads the ComposeView once and keeps it attached as View.GONE when closed so opening
     * and closing never pays addView/removeView or composition startup cost on Android 13/14.
     */
    private fun preloadPanelView() {
        if (panelView != null) return
        val target = resolveOverlayTarget() ?: return
        val (_, targetWm, usesA11y) = target

        val owner = ServiceComposeOwner()
        owner.onCreate()
        owner.onResume()
        composeOwner = owner

        val view = ComposeView(this).apply {
            visibility = View.GONE
            alpha = 0f
            translationY = -resources.displayMetrics.heightPixels.toFloat() * 0.12f
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setContent {
                val snap by prefs.state.collectAsState()
                val sysStatus by systemController.status.collectAsState()
                val notifications by PixelNotificationListener.notifications.collectAsState()
                val mediaState by PixelNotificationListener.mediaState.collectAsState()
                val visible by _isPanelVisible.collectAsState()
                val palette = ExpressiveColorDatabase.getById(snap.activePaletteId)
                val dark = when (snap.themeMode) {
                    ThemeMode.SYSTEM -> isSystemInDarkTheme()
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                }
                val dragOffset by dragDeltaPx.collectAsState()
                val dragReleaseSeq by triggerReleaseSeq.collectAsState()
                val dragReleaseVelY by triggerReleaseVelocityY.collectAsState()
                val liveBlurActive by _liveBlurActive.collectAsState()
                val openedFromDrag by _openedFromDrag.collectAsState()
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
                            mediaState = mediaState,
                            tileLayout = snap.tileLayout,
                            controller = systemController,
                            externalDragPx = dragOffset,
                            externalDragReleaseSeq = dragReleaseSeq,
                            externalDragVelocityY = dragReleaseVelY,
                            isPanelVisible = visible,
                            openedFromDrag = openedFromDrag,
                            useLiveWindowBlur = liveBlurActive,
                            onPullProgressChanged = { frac ->
                                updateLiveBlurRadius(frac)
                            },
                            tileHeightDp = snap.tileHeightDp,
                            brightnessHeightDp = snap.brightnessHeightDp,
                            panelOpacity = snap.panelOpacity,
                            animationSpeed = snap.animationSpeed,
                            pinnedThirdPartyTiles = snap.pinnedThirdPartyTiles,
                            onToggleThirdPartyTile = { key ->
                                prefs.togglePinnedThirdPartyTile(key)
                            },
                            onRequestBluetoothPermission = {
                                hidePanel(immediate = true)
                                val appDetails = Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    android.net.Uri.parse("package:$packageName")
                                )
                                PermissionHelper.safeStart(this@ControlCenterService, appDetails)
                            },
                            onUpdateTileLayout = { updated ->
                                prefs.setTileLayout(updated)
                            },
                            onResetTileLayout = {
                                prefs.resetTileLayout()
                            },
                            onOpenSettings = {
                                hidePanel(immediate = true)
                                com.example.ui.components.openAndroidSystemSettings(this@ControlCenterService)
                            },
                            onNotificationClick = { item ->
                                hidePanel(immediate = true)
                                PixelNotificationListener.openNotification(this@ControlCenterService, item)
                            },
                            onDismissNotification = { key ->
                                PixelNotificationListener.instance?.dismissNotification(key)
                            },
                            onClearAllNotifications = {
                                PixelNotificationListener.instance?.clearAllNotifications()
                            },
                            onRequestNotificationAccess = {
                                hidePanel(immediate = true)
                                PermissionHelper.openNotificationListenerSettings(this@ControlCenterService)
                            },
                            onClose = {
                                hidePanel(immediate = true)
                            }
                        )
                    }
                }
            }
        }

        val attachedPrimary = runCatching {
            targetWm.addView(view, buildPanelLayoutParams(usesA11y, interactive = false))
            panelView = view
            panelWindowManager = targetWm
            panelUsesA11yOverlay = usesA11y
        }.isSuccess

        if (!attachedPrimary) {
            if (usesA11y && Settings.canDrawOverlays(this)) {
                val attachedFallback = runCatching {
                    appWindowManager.addView(view, buildPanelLayoutParams(false, interactive = false))
                    panelView = view
                    panelWindowManager = appWindowManager
                    panelUsesA11yOverlay = false
                }.isSuccess
                if (attachedFallback) return
            }
            owner.onDestroy()
            composeOwner = null
        }
    }

    private fun showPanel() {
        if (isPanelOpen || isClosing) return
        if (panelView == null) {
            preloadPanelView()
        }
        val view = panelView ?: return
        val wm = panelWindowManager ?: appWindowManager

        isPanelOpen = true
        isClosing = false
        _isPanelVisible.value = true
        systemController.refreshStatus()
        PixelNotificationListener.instance?.refreshNotifications()
        PixelNotificationListener.instance?.refreshMediaSessions()
        serviceScope.launch {
            WallpaperBlurHelper.refreshFromSystemWallpaper(this@ControlCenterService, force = false)
        }

        lastAppliedBlurRadius = 0
        runCatching {
            wm.updateViewLayout(
                view,
                buildPanelLayoutParams(panelUsesA11yOverlay, interactive = true, blurRadiusPx = 0)
            )
        }

        // Let Compose's unified panelProgress Animatable + live blur drive the entire pull/open smoothly
        view.animate().cancel()
        view.alpha = 1f
        view.scaleX = 1f
        view.scaleY = 1f
        view.translationY = 0f
        view.visibility = View.VISIBLE
        applyFullscreenImmersive(view)
    }

    private fun hidePanel(immediate: Boolean = false) {
        if (!isPanelOpen && !isClosing && panelView?.visibility != View.VISIBLE) {
            dragDeltaPx.value = 0f
            _isPanelVisible.value = false
            _openedFromDrag.value = false
            lastAppliedBlurRadius = -1
            return
        }
        val view = panelView
        val wm = panelWindowManager ?: appWindowManager
        isPanelOpen = false
        lastCloseMillis = System.currentTimeMillis()
        lastAppliedBlurRadius = -1
        dragDeltaPx.value = 0f
        _isPanelVisible.value = false
        _openedFromDrag.value = false

        if (view == null) {
            isClosing = false
            return
        }

        val closeDurationMs = when (prefs.state.value.animationSpeed) {
            AnimationSpeed.STANDARD -> CLOSE_ANIM_MS
            AnimationSpeed.FAST -> CLOSE_ANIM_FAST_MS
            AnimationSpeed.DISABLED -> 0L
        }

        view.animate().cancel()
        if (immediate || closeDurationMs == 0L) {
            isClosing = false
            view.alpha = 0f
            view.translationY = 0f
            view.visibility = View.GONE
            restoreStatusBar(view)
            runCatching {
                wm.updateViewLayout(
                    view,
                    buildPanelLayoutParams(panelUsesA11yOverlay, interactive = false, blurRadiusPx = 0)
                )
            }
            return
        }

        isClosing = true
        view.animate()
            .translationY(-resources.displayMetrics.heightPixels.toFloat() * 0.10f)
            .alpha(0f)
            .setDuration(closeDurationMs)
            .setInterpolator(AccelerateInterpolator(1.4f))
            .withLayer()
            .withEndAction {
                view.visibility = View.GONE
                restoreStatusBar(view)
                runCatching {
                    wm.updateViewLayout(view, buildPanelLayoutParams(panelUsesA11yOverlay, interactive = false))
                }
                lastCloseMillis = System.currentTimeMillis()
                isClosing = false
            }
            .start()
    }

    private fun removePanelView() {
        val wm = panelWindowManager ?: appWindowManager
        panelView?.let { v ->
            v.animate().cancel()
            restoreStatusBar(v)
            runCatching {
                wm.removeView(v)
            }
        }
        panelView = null
        panelWindowManager = null
        panelUsesA11yOverlay = false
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
        private const val CLOSE_DEBOUNCE_MS = 450L
        private const val OPEN_ANIM_MS = 160L
        private const val CLOSE_ANIM_MS = 140L
        private const val OPEN_ANIM_FAST_MS = 90L
        private const val CLOSE_ANIM_FAST_MS = 80L
        private const val MAX_LIVE_BLUR_DP = 36
        private const val GUIDE_FLASH_DURATION_MS = 3000L
        const val MIN_TRIGGER_HEIGHT_DP = 24
        const val MAX_TRIGGER_HEIGHT_DP = 64
        const val DEFAULT_TRIGGER_HEIGHT_DP = 40

        // Minimum non-zero alpha so Android touch compositor never skips the invisible strip
        private val INVISIBLE_TOUCH_COLOR = Color.argb(1, 0, 0, 0)
        // Softly visible guide tint when testing touch area height
        private val GUIDE_HIGHLIGHT_COLOR = Color.argb(115, 103, 80, 164)

        const val ACTION_STOP = "com.example.action.STOP_QS_SERVICE"
        const val ACTION_OPEN_PANEL = "com.example.action.OPEN_QS_PANEL"

        @Volatile
        private var instance: ControlCenterService? = null

        @Volatile
        var isPanelOpen: Boolean = false
            private set

        @Volatile
        var isClosing: Boolean = false
            private set

        @Volatile
        private var lastCloseMillis: Long = 0L

        @Volatile
        private var lastTriggerMillis: Long = 0L

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        private val _usingAccessibilityOverlay = MutableStateFlow(false)
        val usingAccessibilityOverlay: StateFlow<Boolean> = _usingAccessibilityOverlay.asStateFlow()

        fun markTriggerActivated() {
            lastTriggerMillis = System.currentTimeMillis()
        }

        fun isWithinTriggerGuardWindow(): Boolean =
            System.currentTimeMillis() - lastTriggerMillis <= TRIGGER_GUARD_WINDOW_MS

        fun isInCloseCooldown(): Boolean =
            System.currentTimeMillis() - lastCloseMillis < CLOSE_DEBOUNCE_MS

        fun isScreenOff(context: Context): Boolean {
            val pm = runCatching {
                context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            }.getOrNull()
            return pm != null && !pm.isInteractive
        }

        fun isKeyguardLocked(context: Context): Boolean {
            val km = runCatching {
                context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            }.getOrNull()
            return km?.isKeyguardLocked == true
        }

        fun isKeyguardLockedOrScreenOff(context: Context): Boolean =
            isScreenOff(context) || isKeyguardLocked(context)

        fun onAccessibilityStateChanged() {
            instance?.reattachHandleForAccessibilityChange()
        }

        fun flashTriggerGuide() {
            instance?.showGuideTemporarily()
        }

        fun openPanelFromAccessibility(context: Context) {
            val svc = instance
            if (svc != null) {
                svc.openStageOne(dismissNative = false)
            } else {
                runCatching {
                    val intent = Intent(context, ControlCenterService::class.java).apply {
                        action = ACTION_OPEN_PANEL
                    }
                    ContextCompat.startForegroundService(context, intent)
                }
            }
        }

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
