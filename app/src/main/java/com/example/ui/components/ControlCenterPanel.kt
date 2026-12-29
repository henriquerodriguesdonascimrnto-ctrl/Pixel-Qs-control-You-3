package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DataSaverOn
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.InvertColors
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SignalCellular4Bar
import androidx.compose.material.icons.rounded.StayCurrentPortrait
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.AnimationSpeed
import com.example.data.AppPreferences
import com.example.data.MediaPlaybackState
import com.example.data.NotificationActionItem
import com.example.data.NotificationItem
import com.example.data.RingerState
import com.example.data.SystemStatus
import com.example.data.TileId
import com.example.data.TileLayoutDefaults
import com.example.data.TilePlacement
import com.example.data.WallpaperBlurHelper
import com.example.service.PixelNotificationListener
import com.example.system.PermissionHelper
import com.example.system.SystemController
import com.example.system.ThirdPartyQsTile
import com.example.system.ThirdPartyTileDiscovery
import com.example.ui.theme.PixelQsThemeTokens
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private data class PressedTileSlot(
    val page: Int,
    val row: Int,
    val itemIndex: Int,
    val tileId: TileId
)

private data class ResolvedTileSpec(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val active: Boolean,
    val onClick: () -> Unit,
    val onLongClick: (() -> Unit)? = null,
    val iconRotationDegrees: Float? = null
)

private enum class DragAxis { UNDECIDED, VERTICAL, HORIZONTAL }

private const val STAGE_CLOSED = 0f
private const val STAGE_ONE = 1f
private const val STAGE_TWO = 2f
private const val LOCKED_TILE_EXPAND_STRENGTH = 0.14f

/**
 * Intercepts vertical drags on PointerEventPass.Initial so users can drag anywhere
 * on the Control Center (including free areas, header, tiles, and gaps) with zero velocity/fling
 * delay, while preserving taps, long presses, horizontal pager swipes, and notification swipes.
 */
private fun Modifier.panelVerticalDragInterceptor(
    enabled: Boolean,
    keys: Any?,
    onDragStart: () -> Unit = {},
    onDragDelta: (Float) -> Unit,
    onDragEnd: (Float) -> Unit
): Modifier = this.pointerInput(enabled, keys) {
    if (!enabled) return@pointerInput
    val touchSlop = viewConfiguration.touchSlop
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val velocityTracker = VelocityTracker()
        velocityTracker.addPosition(down.uptimeMillis, down.position)
        var totalDx = 0f
        var totalDy = 0f
        var axis = DragAxis.UNDECIDED
        var captured = false
        var ended = false

        try {
            while (true) {
                val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                velocityTracker.addPosition(change.uptimeMillis, change.position)
                if (!change.pressed) {
                    if (captured) {
                        ended = true
                        change.consume()
                        val vy = velocityTracker.calculateVelocity().y
                        onDragEnd(vy)
                    }
                    break
                }

                val delta = change.positionChange()
                totalDx += delta.x
                totalDy += delta.y

                if (axis == DragAxis.UNDECIDED) {
                    if (abs(totalDx) > touchSlop && abs(totalDx) > abs(totalDy)) {
                        axis = DragAxis.HORIZONTAL
                    } else if (abs(totalDy) > touchSlop && abs(totalDy) > abs(totalDx) * 1.15f) {
                        axis = DragAxis.VERTICAL
                        captured = true
                        onDragStart()
                    }
                }

                if (axis == DragAxis.HORIZONTAL) break

                if (captured) {
                    change.consume()
                    onDragDelta(delta.y)
                }
            }
        } finally {
            if (captured && !ended) {
                val vy = runCatching { velocityTracker.calculateVelocity().y }.getOrDefault(0f)
                onDragEnd(vy)
            }
        }
    }
}

/**
 * Opens native Android System Settings directly (used by the bottom-right Settings gear button).
 */
fun openAndroidSystemSettings(context: Context) {
    val intent = Intent(Settings.ACTION_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    PermissionHelper.safeStart(context, intent)
}

/**
 * Unified Single-Animatable GPU Control Center (v3.2.6 Beta 3):
 * - Single Animatable(0f): 0f = closed, 1f = Stage 1 (compact), 2f = Stage 2 (expanded)
 * - Simple, predictable vertical gestures (no VelocityTracker / fling):
 *     * Stage 2 any swipe up -> collapses smoothly to Stage 1
 *     * Stage 1 any swipe up -> closes completely to 0f
 *     * Stage 1 any swipe down -> expands smoothly to Stage 2
 * - Always completes animation to 0f, 1f, or 2f on release (never stops mid-screen)
 * - Zero bottom drag handle pill (clean Android 16 Pixel footer with Settings + Power only)
 * - Instant snapTo() during drag + fast tween(150ms, FastOutSlowInEasing) on release
 * - All motion evaluated strictly inside graphicsLayer / drawWithContent (zero Measure/Layout passes)
 */
@Composable
fun ControlCenterOverlayHost(
    systemStatus: SystemStatus,
    notifications: List<NotificationItem>,
    mediaState: MediaPlaybackState = MediaPlaybackState(isActive = false),
    tileLayout: List<TilePlacement>,
    controller: SystemController,
    initialStage: Int = 1,
    externalDragPx: Float = 0f,
    externalDragReleaseSeq: Long = 0L,
    externalDragVelocityY: Float = 0f,
    isPanelVisible: Boolean = true,
    openedFromDrag: Boolean = false,
    useLiveWindowBlur: Boolean = false,
    onPullProgressChanged: (Float) -> Unit = {},
    tileHeightDp: Int = AppPreferences.DEFAULT_TILE_HEIGHT_DP,
    brightnessHeightDp: Int = AppPreferences.DEFAULT_BRIGHTNESS_HEIGHT_DP,
    panelOpacity: Float = AppPreferences.DEFAULT_PANEL_OPACITY,
    animationSpeed: AnimationSpeed = AnimationSpeed.STANDARD,
    pinnedThirdPartyTiles: List<String> = emptyList(),
    onToggleThirdPartyTile: (String) -> Unit = {},
    onRequestBluetoothPermission: (() -> Unit)? = null,
    onUpdateTileLayout: (List<TilePlacement>) -> Unit,
    onResetTileLayout: () -> Unit,
    onOpenSettings: () -> Unit,
    onNotificationClick: (NotificationItem) -> Unit,
    onDismissNotification: (String) -> Unit,
    onClearAllNotifications: () -> Unit,
    onRequestNotificationAccess: () -> Unit,
    onClose: () -> Unit
) {
    val tokens = PixelQsThemeTokens.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val blurredBackdrop by WallpaperBlurHelper.blurredBackdrop.collectAsState()

    // Single animateFloatAsState drives Control Center open/close lifecycle:
    // - Open: expressive Pixel spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
    // - Close: fast tween(180ms, FastOutSlowInEasing) with finishedListener removing overlay at exact 0f
    var isClosing by remember { mutableStateOf(false) }
    var isOpenTargetReady by remember { mutableStateOf(!openedFromDrag) }
    var isDraggingOpen by remember { mutableStateOf(false) }
    var dragOpenStartFloor by remember { mutableFloatStateOf(0f) }
    var closeScaleRatio by remember { mutableFloatStateOf(1f) }

    val dragOpenProgress = remember { Animatable(if (openedFromDrag) 0f else 1f) }
    // Direct Stage 1 (0f) <-> Stage 2 (1f) Animatable (restored responsive feel, zero dragMode lock)
    val expandProgress = remember { Animatable(if (initialStage >= 2) 1f else 0f) }

    var dragStartStage by remember { mutableIntStateOf(if (initialStage >= 2) 2 else 1) }
    var dragTotalY by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var settleJob by remember { mutableStateOf<Job?>(null) }

    var containerHeightPx by remember { mutableFloatStateOf(1600f) }
    var brightnessSlotHeightPx by remember {
        mutableFloatStateOf(with(density) { (brightnessHeightDp + 22).dp.toPx() })
    }
    var fullGridHeightPx by remember {
        mutableFloatStateOf(with(density) { (tileHeightDp * 4 + 30).dp.toPx() })
    }

    var editMode by remember { mutableStateOf(false) }
    var editingTile by remember { mutableStateOf<TilePlacement?>(null) }
    var showFeedbackMessage by remember { mutableStateOf<String?>(null) }
    var showPowerCard by remember { mutableStateOf(false) }
    var showNotificationHistoryModal by remember { mutableStateOf(false) }
    var pressedTileSlot by remember { mutableStateOf<PressedTileSlot?>(null) }
    var tilePulseJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var discoveredThirdPartyTiles by remember { mutableStateOf<List<ThirdPartyQsTile>>(emptyList()) }
    val notificationHistory by PixelNotificationListener.notificationHistory.collectAsState()

    val notificationsListState = rememberLazyListState()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    var listConsumedInGesture by remember { mutableStateOf(false) }

    // Cached permission flags — refreshed AFTER opening animation settles, never mid-spring
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var hasListenerAccess by remember { mutableStateOf(PermissionHelper.isNotificationListenerEnabled(context)) }
    var canWriteSettings by remember { mutableStateOf(Settings.System.canWrite(context)) }

    val pullOpenDistancePx = remember(containerHeightPx) {
        (containerHeightPx * 0.34f).coerceIn(240f, 440f)
    }
    val expandDistancePx = remember(containerHeightPx) {
        (containerHeightPx * 0.28f).coerceIn(200f, 380f)
    }
    val closeDistancePx = remember(containerHeightPx) {
        (containerHeightPx * 0.36f).coerceIn(240f, 500f)
    }

    val openSpring: AnimationSpec<Float> = remember(animationSpeed) {
        when (animationSpeed) {
            AnimationSpeed.DISABLED -> snap()
            AnimationSpeed.FAST -> spring(
                dampingRatio = 0.78f,
                stiffness = Spring.StiffnessMedium,
                visibilityThreshold = 0.001f
            )
            AnimationSpeed.STANDARD -> spring(
                dampingRatio = 0.72f,
                stiffness = Spring.StiffnessMediumLow,
                visibilityThreshold = 0.001f
            )
        }
    }
    val expandSpring: AnimationSpec<Float> = remember(animationSpeed) {
        when (animationSpeed) {
            AnimationSpeed.DISABLED -> snap()
            AnimationSpeed.FAST -> spring(
                dampingRatio = 0.90f,
                stiffness = 680f,
                visibilityThreshold = 0.002f
            )
            AnimationSpeed.STANDARD -> spring(
                dampingRatio = 0.86f,
                stiffness = 420f,
                visibilityThreshold = 0.002f
            )
        }
    }
    val closeDurationMs = remember(animationSpeed) {
        when (animationSpeed) {
            AnimationSpeed.DISABLED -> 0
            AnimationSpeed.FAST -> 120
            AnimationSpeed.STANDARD -> 180
        }
    }
    val fadeDurationMs = remember(animationSpeed) {
        when (animationSpeed) {
            AnimationSpeed.STANDARD -> 140
            AnimationSpeed.FAST -> 80
            AnimationSpeed.DISABLED -> 0
        }
    }

    // Immediate frame-0 trigger on non-drag open so opening never stalls waiting for LaunchedEffect
    val openTarget = if (isPanelVisible && (!openedFromDrag || isOpenTargetReady) && !isClosing) 1f else 0f
    val openSpec: AnimationSpec<Float> = remember(isClosing, openSpring, closeDurationMs, animationSpeed) {
        when {
            animationSpeed == AnimationSpeed.DISABLED -> snap()
            isClosing -> tween(durationMillis = closeDurationMs, easing = FastOutSlowInEasing)
            else -> openSpring
        }
    }
    // Held as State<Float> (NOT delegated with `by`) so GPU layers read it with ZERO recompositions!
    val openProgressState = animateFloatAsState(
        targetValue = openTarget,
        animationSpec = openSpec,
        finishedListener = { finalValue ->
            if (finalValue <= 0.002f && isClosing) {
                isClosing = false
                closeScaleRatio = 1f
                dragOpenStartFloor = 0f
                onClose()
            }
        },
        label = "cc_open_progress"
    )

    fun currentOpenProgress(): Float = when {
        isDraggingOpen -> dragOpenProgress.value
        isClosing -> (openProgressState.value * closeScaleRatio).coerceAtLeast(0f)
        dragOpenStartFloor > 0f -> dragOpenStartFloor + (1f - dragOpenStartFloor) * openProgressState.value
        else -> openProgressState.value
    }

    // Reset state cleanly on open/hide; defer heavy refreshes until AFTER the opening spring settles
    LaunchedEffect(isPanelVisible) {
        if (isPanelVisible) {
            settleJob?.cancel()
            settleJob = null
            isClosing = false
            isDragging = false
            listConsumedInGesture = false
            dragTotalY = 0f
            closeScaleRatio = 1f
            dragOpenStartFloor = 0f
            editMode = false
            editingTile = null
            showPowerCard = false
            showNotificationHistoryModal = false
            tilePulseJob?.cancel()
            tilePulseJob = null
            pressedTileSlot = null

            val targetExpand = if (initialStage >= 2) 1f else 0f
            expandProgress.snapTo(targetExpand)
            dragStartStage = if (openedFromDrag) 0 else if (initialStage >= 2) 2 else 1

            if (openedFromDrag && externalDragPx > 0f) {
                val startProgress = (externalDragPx / pullOpenDistancePx).coerceIn(STAGE_CLOSED, STAGE_ONE)
                dragOpenProgress.snapTo(startProgress)
                isDraggingOpen = true
                isOpenTargetReady = false
            } else {
                isDraggingOpen = false
                dragOpenProgress.snapTo(0f)
                isOpenTargetReady = true
            }

            // Wait until opening spring finishes (~380ms) before running IPC/permission/wallpaper checks
            // so the animation NEVER hitches mid-way!
            delay(380L)
            nowMillis = System.currentTimeMillis()
            hasListenerAccess = PermissionHelper.isNotificationListenerEnabled(context)
            canWriteSettings = Settings.System.canWrite(context)
            scope.launch { WallpaperBlurHelper.refreshFromSystemWallpaper(context, force = false) }
            if (pinnedThirdPartyTiles.isNotEmpty() && discoveredThirdPartyTiles.isEmpty()) {
                scope.launch {
                    val found = withContext(Dispatchers.IO) {
                        ThirdPartyTileDiscovery.queryInstalledQsTiles(context)
                    }
                    discoveredThirdPartyTiles = found
                }
            }
            while (true) {
                delay(5_000L)
                nowMillis = System.currentTimeMillis()
                hasListenerAccess = PermissionHelper.isNotificationListenerEnabled(context)
                canWriteSettings = Settings.System.canWrite(context)
                controller.refreshStatus()
            }
        } else {
            settleJob?.cancel()
            settleJob = null
            isDragging = false
            isDraggingOpen = false
            isOpenTargetReady = false
            isClosing = false
            listConsumedInGesture = false
            dragTotalY = 0f
            dragOpenStartFloor = 0f
            closeScaleRatio = 1f
            dragOpenProgress.snapTo(0f)
            expandProgress.snapTo(0f)
        }
    }

    LaunchedEffect(notificationsListState.isScrollInProgress) {
        if (!notificationsListState.isScrollInProgress) {
            listConsumedInGesture = false
        }
    }

    LaunchedEffect(editMode) {
        if (editMode) {
            val found = withContext(Dispatchers.IO) {
                ThirdPartyTileDiscovery.queryInstalledQsTiles(context)
            }
            discoveredThirdPartyTiles = found
        }
    }

    LaunchedEffect(showFeedbackMessage) {
        if (showFeedbackMessage != null) {
            delay(2_400L)
            showFeedbackMessage = null
        }
    }

    fun closeDirectly() {
        if (isClosing) return
        settleJob?.cancel()
        settleJob = null
        val vis = currentOpenProgress().coerceIn(0f, 1f)
        val raw = openProgressState.value
        isDraggingOpen = false
        isDragging = false
        dragTotalY = 0f
        editMode = false
        editingTile = null
        if (animationSpeed == AnimationSpeed.DISABLED || vis <= 0.002f || raw <= 0.002f) {
            isClosing = false
            closeScaleRatio = 1f
            dragOpenStartFloor = 0f
            onClose()
        } else {
            closeScaleRatio = (vis / raw).coerceIn(0.05f, 1f)
            isClosing = true
        }
    }

    fun settleExpandTo(target: Float, velocityYPx: Float = 0f) {
        settleJob?.cancel()
        val normVel = (velocityYPx / expandDistancePx).coerceIn(-6f, 6f)
        settleJob = scope.launch {
            if (animationSpeed == AnimationSpeed.DISABLED) {
                expandProgress.snapTo(target)
            } else {
                expandProgress.animateTo(
                    targetValue = target,
                    initialVelocity = normVel,
                    animationSpec = expandSpring
                )
                expandProgress.snapTo(target)
            }
        }
    }

    fun beginPanelDrag() {
        if (isClosing) return
        settleJob?.cancel()
        settleJob = null
        val exp = expandProgress.value
        isDragging = true
        dragTotalY = 0f
        dragStartStage = if (exp >= 0.45f) 2 else 1
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            expandProgress.stop()
        }
    }

    // Restored direct Stage 1 <-> Stage 2 tracking:
    // No sticky dragMode lock — pulling down ANY time from Stage 1 directly opens Stage 2!
    fun applyPanelDrag(deltaY: Float) {
        if (isClosing || editMode || editingTile != null || showPowerCard || showNotificationHistoryModal) return
        if (!isDragging) beginPanelDrag()
        dragTotalY += deltaY

        val exp = expandProgress.value
        when {
            dragStartStage >= 2 || exp > 0.005f -> {
                // Smoothly drag Stage 1 <-> Stage 2
                val next = (exp + deltaY / expandDistancePx).coerceIn(0f, 1f)
                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                    if (!isClosing) expandProgress.snapTo(next)
                }
            }
            deltaY < 0f -> {
                // Pulling UP from settled Stage 1 slides openProgress toward closing (0f)
                val base = if (isDraggingOpen) dragOpenProgress.value else currentOpenProgress().coerceIn(0f, 1f)
                val next = (base + deltaY / closeDistancePx).coerceIn(0f, 1f)
                if (!isDraggingOpen) isDraggingOpen = true
                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                    if (!isClosing) dragOpenProgress.snapTo(next)
                }
            }
            isDraggingOpen && dragOpenProgress.value < 0.995f -> {
                // Reversing back DOWN while closing smoothly restores openProgress first, then overflows into Stage 2
                val curOpen = dragOpenProgress.value
                val nextOpen = curOpen + deltaY / closeDistancePx
                if (nextOpen >= 1f) {
                    val overflowPx = (nextOpen - 1f) * closeDistancePx
                    isDraggingOpen = false
                    val nextExp = (overflowPx / expandDistancePx).coerceIn(0f, 1f)
                    scope.launch(start = CoroutineStart.UNDISPATCHED) {
                        if (!isClosing) {
                            dragOpenProgress.snapTo(1f)
                            expandProgress.snapTo(nextExp)
                        }
                    }
                } else {
                    val clamped = nextOpen.coerceIn(0f, 1f)
                    scope.launch(start = CoroutineStart.UNDISPATCHED) {
                        if (!isClosing) dragOpenProgress.snapTo(clamped)
                    }
                }
            }
            else -> {
                // Deliberate pull DOWN from Stage 1 -> immediately expands straight to Stage 2!
                if (isDraggingOpen) isDraggingOpen = false
                val next = (exp + deltaY / expandDistancePx).coerceIn(0f, 1f)
                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                    if (!isClosing) expandProgress.snapTo(next)
                }
            }
        }
    }

    fun settleDrag(velocityYPx: Float = 0f) {
        if (isClosing) return
        val totalDy = dragTotalY
        val startedStage = dragStartStage
        val closingPull = isDraggingOpen && expandProgress.value <= 0.005f
        val curOpen = dragOpenProgress.value
        val curExp = expandProgress.value
        isDragging = false
        dragTotalY = 0f

        when {
            closingPull && curOpen < 0.999f -> {
                if (velocityYPx < -450f || curOpen < 0.86f || (velocityYPx <= 150f && totalDy < -28f)) {
                    closeDirectly()
                } else {
                    settleJob?.cancel()
                    settleJob = scope.launch {
                        if (animationSpeed == AnimationSpeed.DISABLED) {
                            dragOpenProgress.snapTo(1f)
                        } else {
                            dragOpenProgress.animateTo(1f, openSpring)
                            dragOpenProgress.snapTo(1f)
                        }
                        isDraggingOpen = false
                    }
                }
            }
            startedStage >= 2 -> {
                if (isDraggingOpen) isDraggingOpen = false
                // Stage 2: swipe up or release below threshold collapses cleanly to Stage 1
                if (velocityYPx < -500f || curExp < 0.82f || (velocityYPx <= 150f && totalDy < -24f)) {
                    editMode = false
                    editingTile = null
                    settleExpandTo(0f, velocityYPx)
                } else {
                    settleExpandTo(1f, velocityYPx)
                }
            }
            else -> {
                if (isDraggingOpen) isDraggingOpen = false
                // Stage 1: easy, natural pull down expands smoothly to Stage 2
                if (velocityYPx > 480f || curExp > 0.20f || (velocityYPx >= -150f && totalDy > 28f)) {
                    settleExpandTo(1f, velocityYPx)
                } else if (curExp > 0.001f) {
                    settleExpandTo(0f, velocityYPx)
                }
            }
        }
    }

    // Handle continuous initial pull from the top status-bar trigger strip:
    // STRICTLY capped to 0f..1f (Stage 1) so the first pull ALWAYS lands on Stage 1!
    LaunchedEffect(externalDragPx, externalDragReleaseSeq) {
        if (!isPanelVisible || isClosing) return@LaunchedEffect
        if (externalDragPx < 0f) {
            if (externalDragVelocityY < -500f) {
                closeDirectly()
            } else {
                dragOpenStartFloor = dragOpenProgress.value.coerceIn(0f, 1f)
                isDraggingOpen = false
                isOpenTargetReady = true
            }
        } else if (externalDragPx > 0f) {
            settleJob?.cancel()
            settleJob = null
            isDraggingOpen = true
            isOpenTargetReady = false
            val mapped = (externalDragPx / pullOpenDistancePx).coerceIn(0f, 1f)
            dragOpenProgress.snapTo(mapped)
        }
    }

    // Keep !isClosing OUT of gesturesEnabled so pointerInput/nestedScroll never tear down mid-close!
    val gesturesEnabled = !editMode && editingTile == null && !showPowerCard && !showNotificationHistoryModal
    val showNotificationsInteractive by remember {
        derivedStateOf { expandProgress.value < 0.55f }
    }
    val isExpandedEnough by remember {
        derivedStateOf { expandProgress.value > 0.35f }
    }

    val notificationsNestedScroll = remember(notificationsListState, gesturesEnabled) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!gesturesEnabled || isClosing || source != NestedScrollSource.UserInput) return Offset.Zero
                val dy = available.y
                if (dy == 0f) return Offset.Zero

                // Keep dragging the panel smoothly (up or down) once a panel drag is active
                if (isDragging) {
                    applyPanelDrag(dy)
                    return Offset(0f, dy)
                }
                if (expandProgress.value > 0.01f && dy < 0f) {
                    applyPanelDrag(dy)
                    return Offset(0f, dy)
                }
                if (isDraggingOpen || currentOpenProgress() < 0.99f) {
                    applyPanelDrag(dy)
                    return Offset(0f, dy)
                }
                val atTop = notificationsListState.firstVisibleItemIndex == 0 &&
                    notificationsListState.firstVisibleItemScrollOffset == 0
                if (atTop && dy > 0f) {
                    applyPanelDrag(dy)
                    return Offset(0f, dy)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (!gesturesEnabled || isClosing || source != NestedScrollSource.UserInput) {
                    return Offset.Zero
                }
                if (consumed.y != 0f) {
                    listConsumedInGesture = true
                }
                if (available.y == 0f) return Offset.Zero
                // Avoid abruptly closing on bottom overscroll during the same continuous list scroll gesture
                if (expandProgress.value == 0f && !isDraggingOpen && available.y < 0f && listConsumedInGesture) {
                    return Offset.Zero
                }
                applyPanelDrag(available.y)
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                val midExpand = expandProgress.value > 0.005f && expandProgress.value < 0.995f
                if (isDragging || isDraggingOpen || midExpand) {
                    listConsumedInGesture = false
                    settleDrag(available.y)
                    return available
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                listConsumedInGesture = false
                val midExpand = expandProgress.value > 0.005f && expandProgress.value < 0.995f
                if (isDragging || isDraggingOpen || midExpand) {
                    settleDrag(available.y)
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    // Pre-computed locale formatters & date/clock strings
    val activeLocale = Locale.getDefault()
    val clockFormatter = remember(activeLocale) { SimpleDateFormat("HH:mm", activeLocale) }
    val datePattern = remember(activeLocale) {
        if (activeLocale.language.startsWith("pt") || activeLocale.language.startsWith("es")) {
            "EEE, d 'de' MMM"
        } else {
            "EEE, MMM d"
        }
    }
    val dateFormatter = remember(datePattern, activeLocale) { SimpleDateFormat(datePattern, activeLocale) }
    val clockText by remember(nowMillis, clockFormatter) {
        derivedStateOf { clockFormatter.format(Date(nowMillis)) }
    }
    val dateText by remember(nowMillis, dateFormatter) {
        derivedStateOf { dateFormatter.format(Date(nowMillis)).replaceFirstChar { it.uppercase() } }
    }

    // Pre-computed 4x4 grid rows (never recalculated during drag)
    val page0Rows by remember(tileLayout) {
        derivedStateOf {
            packTilesIntoRows(
                tileLayout.filter { it.page == 0 && it.visible }.sortedBy { it.order }
            ).take(TileLayoutDefaults.MAX_ROWS_PER_PAGE)
        }
    }
    val page1Rows by remember(tileLayout) {
        derivedStateOf {
            packTilesIntoRows(
                tileLayout.filter { it.page == 1 && it.visible }.sortedBy { it.order }
            ).take(TileLayoutDefaults.MAX_ROWS_PER_PAGE)
        }
    }
    val hiddenTiles by remember(tileLayout) {
        derivedStateOf { tileLayout.filter { !it.visible } }
    }
    val pinnedThirdPartyKeySet by remember(pinnedThirdPartyTiles) {
        derivedStateOf { pinnedThirdPartyTiles.toSet() }
    }
    val pinnedThirdPartyItems by remember(discoveredThirdPartyTiles, pinnedThirdPartyTiles) {
        derivedStateOf {
            val byKey = discoveredThirdPartyTiles.associateBy { it.componentKey }
            pinnedThirdPartyTiles.mapNotNull { byKey[it] }
        }
    }
    val msgThirdPartyRemoved = stringResource(R.string.msg_third_party_removed)

    val safeOpacity = panelOpacity.coerceIn(
        AppPreferences.MIN_PANEL_OPACITY,
        AppPreferences.MAX_PANEL_OPACITY
    )
    // Default 88% translucent dynamic background (zero blur, zero shadowElevation)
    val panelSurfaceColor = tokens.panelBackground.copy(alpha = safeOpacity)

    val safeTileHeight = tileHeightDp.coerceIn(
        AppPreferences.MIN_TILE_HEIGHT_DP,
        AppPreferences.MAX_TILE_HEIGHT_DP
    )
    val rowGapDp = 6.dp
    val compactRowCount = minOf(2, maxOf(1, page0Rows.size))
    val compactGridHeightDp = remember(safeTileHeight, compactRowCount) {
        safeTileHeight.dp * compactRowCount + rowGapDp * (compactRowCount - 1)
    }
    val compactGridHeightPx = remember(compactGridHeightDp, density) {
        with(density) { compactGridHeightDp.toPx() }
    }
    val gridTopGapPx = remember(density) { with(density) { 12.dp.toPx() } }

    val msgPageFull = stringResource(R.string.msg_page_full)
    val msgLayoutRestored = stringResource(R.string.msg_layout_restored)
    val msgMissingAccessShot = stringResource(R.string.msg_enable_access_shot)

    val handleScreenshotClick: () -> Unit = remember(onClose, controller, context, msgMissingAccessShot) {
        {
            onClose()
            controller.triggerScreenshotDelayed(
                onMissingAccessibility = {
                    runCatching {
                        android.widget.Toast.makeText(
                            context,
                            msgMissingAccessShot,
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                delayMs = 400L
            )
        }
    }

    // Root container — real-time blur (Android 12+) or low-res StackBlur fallback (Android 10/11)
    val hasBlurBackdrop = !useLiveWindowBlur && blurredBackdrop != null
    val glassTintAlpha = when {
        safeOpacity >= 0.99f -> 1f
        useLiveWindowBlur -> (safeOpacity * 0.48f).coerceIn(0.24f, 0.72f)
        hasBlurBackdrop -> (safeOpacity * 0.64f).coerceIn(0.28f, 0.88f)
        else -> safeOpacity
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                if (size.height > 0) containerHeightPx = size.height.toFloat()
            }
    ) {
        // 1. Android 8-11 fallback: lightweight static blurred wallpaper bitmap (skip when scrim is opaque!)
        if (!useLiveWindowBlur && safeOpacity < 0.99f) {
            blurredBackdrop?.let { bmp ->
                Image(
                    bitmap = bmp,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = (currentOpenProgress() / 0.65f).coerceIn(0f, 1f)
                        }
                )
            }
        }
        // 2. Dynamic Material You translucent scrim (alpha-only, guaranteed 1f at Stage 1+)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = (currentOpenProgress() / 0.65f).coerceIn(0f, 1f)
                }
                .background(tokens.panelBackground.copy(alpha = glassTintAlpha))
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                // Navigation bar is hidden when panel is open — keep only displayCutout inset
                .windowInsetsPadding(WindowInsets.displayCutout)
                .padding(top = 12.dp)
        ) {
            // BLOCK 1A (0.0f..0.65f): Clock, date, carrier & status icons (-120f -> 0f, kink-free spring tail)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .graphicsLayer {
                        val p = currentOpenProgress()
                        val b1Pos = if (p <= 0.65f) {
                            val t = p.coerceAtLeast(0f) / 0.65f
                            1f - (1f - t) * (1f - t)
                        } else {
                            1f + (p - 1f).coerceAtLeast(0f) * 0.8f
                        }
                        alpha = (p / 0.65f).coerceIn(0f, 1f)
                        translationY = -120f * (1f - b1Pos)
                    }
                    .panelVerticalDragInterceptor(
                        enabled = gesturesEnabled,
                        keys = "unified_header",
                        onDragStart = ::beginPanelDrag,
                        onDragDelta = ::applyPanelDrag,
                        onDragEnd = ::settleDrag
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = clockText,
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Medium),
                        color = tokens.textPrimary,
                        modifier = Modifier.graphicsLayer {
                            val e = expandProgress.value.coerceIn(0f, 1f)
                            val s = 0.80f + 0.20f * e
                            scaleX = s
                            scaleY = s
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        }
                    )
                    Text(
                        text = systemStatus.carrierName.ifBlank { stringResource(R.string.carrier_fallback) },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        color = tokens.textPrimary,
                        modifier = Modifier.graphicsLayer {
                            val e = expandProgress.value.coerceIn(0f, 1f)
                            alpha = ((e - 0.15f) / 0.65f).coerceIn(0f, 1f)
                        }
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                        .padding(top = 2.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                        color = tokens.textSecondary
                    )
                    PixelStatusCluster(systemStatus = systemStatus)
                }
            }

            // 2. Pre-measured Single GPU Layer Body — ZERO Measure/Layout during Stage 1 <-> Stage 2
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                // Full-area vertical drag handler for Stage 2 open breathing space
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(0f)
                        .panelVerticalDragInterceptor(
                            enabled = gesturesEnabled,
                            keys = "stage2_open_space",
                            onDragStart = ::beginPanelDrag,
                            onDragDelta = ::applyPanelDrag,
                            onDragEnd = ::settleDrag
                        )
                )

                // BLOCK 1B (0.0f..0.65f): Quick tiles (-120f -> 0f, scale 0.88f -> 1.0f, kink-free spring tail)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .zIndex(1f)
                        .graphicsLayer {
                            val p = currentOpenProgress()
                            val b1Pos = if (p <= 0.65f) {
                                val t = p.coerceAtLeast(0f) / 0.65f
                                1f - (1f - t) * (1f - t)
                            } else {
                                1f + (p - 1f).coerceAtLeast(0f) * 0.8f
                            }
                            val s = 0.88f + 0.12f * b1Pos
                            alpha = (p / 0.65f).coerceIn(0f, 1f)
                            translationY = -120f * (1f - b1Pos)
                            scaleX = s
                            scaleY = s
                            transformOrigin = TransformOrigin(0.5f, 0.15f)
                        }
                        .panelVerticalDragInterceptor(
                            enabled = gesturesEnabled,
                            keys = "unified_qs_stack",
                            onDragStart = ::beginPanelDrag,
                            onDragDelta = ::applyPanelDrag,
                            onDragEnd = ::settleDrag
                        )
                ) {
                    // Brightness Slider (always full pre-measured height; GPU alpha + translationY only)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onSizeChanged { if (it.height > 0) brightnessSlotHeightPx = it.height.toFloat() }
                            .graphicsLayer {
                                val e = expandProgress.value.coerceIn(0f, 1f)
                                alpha = ((e - 0.10f) / 0.65f).coerceIn(0f, 1f)
                                translationY = (1f - e) * -18f
                            }
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            ExpressiveBrightnessSlider(
                                value = systemStatus.brightness,
                                onValueChange = { value ->
                                    if (isExpandedEnough) controller.setBrightness(value)
                                },
                                canWriteSettings = canWriteSettings,
                                onRequestWriteSettings = {
                                    if (isExpandedEnough) {
                                        PermissionHelper.openWriteSettings(context)
                                        closeDirectly()
                                    }
                                },
                                barHeightDp = brightnessHeightDp
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                        }
                    }

                    // Unified 4x4 Tile Grid: translates up into header slot when collapsed,
                    // clips bottom strictly in Draw phase (clipRect) — ZERO Measure/Layout passes!
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onSizeChanged { if (it.height > 0) fullGridHeightPx = it.height.toFloat() }
                            .graphicsLayer {
                                val e = expandProgress.value.coerceIn(0f, 1f)
                                translationY = -(1f - e) * brightnessSlotHeightPx
                            }
                            .drawWithContent {
                                val e = expandProgress.value.coerceIn(0f, 1f)
                                val minH = compactGridHeightPx.coerceIn(0f, size.height)
                                val clipBottom = minH + (size.height - minH) * e
                                clipRect(left = 0f, top = 0f, right = size.width, bottom = clipBottom) {
                                    this@drawWithContent.drawContent()
                                }
                            }
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            userScrollEnabled = isExpandedEnough && !editMode,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("qs_tiles_pager"),
                            pageSpacing = 12.dp,
                            verticalAlignment = Alignment.Top
                        ) { page ->
                            val rows = if (page == 0) page0Rows else page1Rows
                            Column(
                                verticalArrangement = Arrangement.spacedBy(rowGapDp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (rows.isEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(110.dp)
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(tokens.surfaceCard.copy(alpha = 0.88f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = stringResource(R.string.tile_empty_page),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = tokens.textSecondary
                                        )
                                    }
                                } else {
                                    rows.forEachIndexed { rowIdx, rowItems ->
                                        val baseWeights = rowItems.map { if (it.isLarge) 2f else 1f }
                                        val totalSpan = baseWeights.sum()
                                        val activeInRow = pressedTileSlot?.takeIf {
                                            it.page == page && it.row == rowIdx && rowItems.size >= 2
                                        }
                                        val pressedIdx = activeInRow?.itemIndex?.takeIf { it in rowItems.indices }

                                        // Anchored M3E weight distribution locked at 0.14f:
                                        // sum of weights is strictly invariant so left & right outer edges stay pinned.
                                        val safeExpand = LOCKED_TILE_EXPAND_STRENGTH
                                        val targetWeights = baseWeights.toMutableList()
                                        if (pressedIdx != null) {
                                            val lastIdx = rowItems.lastIndex
                                            when (pressedIdx) {
                                                0 -> {
                                                    val d = safeExpand.coerceAtMost(baseWeights[1] * 0.45f)
                                                    targetWeights[0] = baseWeights[0] + d
                                                    targetWeights[1] = baseWeights[1] - d
                                                }
                                                lastIdx -> {
                                                    val prevIdx = lastIdx - 1
                                                    val d = safeExpand.coerceAtMost(baseWeights[prevIdx] * 0.45f)
                                                    targetWeights[lastIdx] = baseWeights[lastIdx] + d
                                                    targetWeights[prevIdx] = baseWeights[prevIdx] - d
                                                }
                                                else -> {
                                                    val dL = (safeExpand * 0.65f).coerceAtMost(baseWeights[pressedIdx - 1] * 0.35f)
                                                    val dR = (safeExpand * 0.65f).coerceAtMost(baseWeights[pressedIdx + 1] * 0.35f)
                                                    targetWeights[pressedIdx] = baseWeights[pressedIdx] + dL + dR
                                                    targetWeights[pressedIdx - 1] = baseWeights[pressedIdx - 1] - dL
                                                    targetWeights[pressedIdx + 1] = baseWeights[pressedIdx + 1] - dR
                                                }
                                            }
                                        }

                                        val rowWeightSpring = spring<Float>(
                                            dampingRatio = 0.72f,
                                            stiffness = if (pressedIdx != null) 460f else 320f
                                        )

                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            rowItems.forEachIndexed { itemIdx, placement ->
                                                val animatedWeight by animateFloatAsState(
                                                    targetValue = targetWeights[itemIdx],
                                                    animationSpec = rowWeightSpring,
                                                    label = "tile_weight_${placement.id.name}"
                                                )

                                                val onPressChanged: (Boolean) -> Unit = { pressed ->
                                                    if (pressed) {
                                                        tilePulseJob?.cancel()
                                                        tilePulseJob = null
                                                        pressedTileSlot = PressedTileSlot(
                                                            page = page,
                                                            row = rowIdx,
                                                            itemIndex = itemIdx,
                                                            tileId = placement.id
                                                        )
                                                    } else if (tilePulseJob?.isActive != true &&
                                                        pressedTileSlot?.tileId == placement.id &&
                                                        pressedTileSlot?.page == page
                                                    ) {
                                                        pressedTileSlot = null
                                                    }
                                                }

                                                val spec = resolveTileSpec(
                                                    id = placement.id,
                                                    systemStatus = systemStatus,
                                                    controller = controller,
                                                    context = context,
                                                    onFeedback = { showFeedbackMessage = it },
                                                    onScreenshotClick = handleScreenshotClick,
                                                    onRequestBluetoothPermission = onRequestBluetoothPermission,
                                                    onClosePanel = ::closeDirectly
                                                )
                                                val onTileClick = {
                                                    if (editMode) {
                                                        editingTile = placement
                                                    } else {
                                                        tilePulseJob?.cancel()
                                                        pressedTileSlot = PressedTileSlot(
                                                            page = page,
                                                            row = rowIdx,
                                                            itemIndex = itemIdx,
                                                            tileId = placement.id
                                                        )
                                                        tilePulseJob = scope.launch {
                                                            delay(150L)
                                                            if (pressedTileSlot?.tileId == placement.id &&
                                                                pressedTileSlot?.page == page
                                                            ) {
                                                                pressedTileSlot = null
                                                            }
                                                        }
                                                        spec.onClick()
                                                    }
                                                }
                                                val onTileLongClick: (() -> Unit)? =
                                                    if (editMode) null else spec.onLongClick

                                                val tileModifier = Modifier.weight(animatedWeight.coerceAtLeast(0.2f))

                                                if (placement.isLarge) {
                                                    ExpressiveLargeTile(
                                                        title = spec.title,
                                                        subtitle = spec.subtitle,
                                                        icon = spec.icon,
                                                        active = spec.active,
                                                        onClick = onTileClick,
                                                        onLongClick = onTileLongClick,
                                                        height = safeTileHeight.dp,
                                                        editMode = editMode,
                                                        iconRotationDegrees = spec.iconRotationDegrees,
                                                        onPressChanged = onPressChanged,
                                                        modifier = tileModifier,
                                                        testTag = "tile_${placement.id.name.lowercase()}"
                                                    )
                                                } else {
                                                    ExpressiveSmallTile(
                                                        label = spec.title,
                                                        icon = spec.icon,
                                                        active = spec.active,
                                                        onClick = onTileClick,
                                                        onLongClick = onTileLongClick,
                                                        height = safeTileHeight.dp,
                                                        editMode = editMode,
                                                        iconRotationDegrees = spec.iconRotationDegrees,
                                                        onPressChanged = onPressChanged,
                                                        modifier = tileModifier,
                                                        testTag = "tile_${placement.id.name.lowercase()}"
                                                    )
                                                }
                                            }
                                            if (totalSpan < TileLayoutDefaults.COLS_PER_ROW) {
                                                Spacer(
                                                    modifier = Modifier.weight(
                                                        (TileLayoutDefaults.COLS_PER_ROW - totalSpan).toFloat()
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }

                                // Pinned third-party Quick Settings tiles shown on Page 2
                                if (page == 1 && pinnedThirdPartyItems.isNotEmpty()) {
                                    val thirdPartyRows = pinnedThirdPartyItems.chunked(TileLayoutDefaults.COLS_PER_ROW)
                                    thirdPartyRows.forEach { appRow ->
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            appRow.forEach { appTile ->
                                                ThirdPartyQsTileItem(
                                                    tile = appTile,
                                                    height = safeTileHeight.dp,
                                                    editMode = editMode,
                                                    onClick = {
                                                        if (editMode) {
                                                            onToggleThirdPartyTile(appTile.componentKey)
                                                            showFeedbackMessage = msgThirdPartyRemoved
                                                        } else {
                                                            ThirdPartyTileDiscovery.launchThirdPartyTile(context, appTile)
                                                            closeDirectly()
                                                        }
                                                    },
                                                    modifier = Modifier.weight(1f),
                                                    testTag = "tile_3p_${appTile.packageName}"
                                                )
                                            }
                                            if (appRow.size < TileLayoutDefaults.COLS_PER_ROW) {
                                                Spacer(
                                                    modifier = Modifier.weight(
                                                        (TileLayoutDefaults.COLS_PER_ROW - appRow.size).toFloat()
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Pager Dots + Small Inline Edit Pencil (NO circle bg) aligned right on same row
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .graphicsLayer {
                                val e = expandProgress.value.coerceIn(0f, 1f)
                                alpha = ((e - 0.30f) / 0.60f).coerceIn(0f, 1f)
                                translationY = -(1f - e) * (brightnessSlotHeightPx * 0.45f)
                            }
                    ) {
                        Row(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(2) { idx ->
                                val selected = pagerState.currentPage == idx
                                        Box(
                                            modifier = Modifier
                                                .width(if (selected) 20.dp else 7.dp)
                                                .height(7.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (selected) tokens.tileActive
                                                    else tokens.overlayTileInactive.copy(alpha = 0.72f)
                                                )
                                        )
                            }
                        }

                        IconButton(
                            onClick = {
                                if (expandProgress.value > 0.25f) {
                                    editMode = !editMode
                                    if (!editMode) editingTile = null
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .testTag("inline_edit_tiles_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.cd_edit_tiles),
                                tint = if (editMode) tokens.accentPrimary else tokens.textPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    // Edit Mode drawer (fade only — no height jump)
                    AnimatedVisibility(
                        visible = editMode,
                        enter = fadeIn(tween(fadeDurationMs)),
                        exit = fadeOut(tween(fadeDurationMs))
                    ) {
                        HiddenTilesDrawer(
                            hiddenTiles = hiddenTiles,
                            activePage = pagerState.currentPage,
                            onAddTile = { tileId ->
                                runCatching {
                                    val targetPage = pagerState.currentPage
                                    val currentItems = tileLayout.filter { it.page == targetPage && it.visible }
                                    val maxOrder = currentItems.maxOfOrNull { it.order } ?: -1
                                    val candidate = currentItems + tileLayout.first { it.id == tileId }
                                        .copy(visible = true, page = targetPage, order = maxOrder + 1)
                                    if (packTilesIntoRows(candidate).size > TileLayoutDefaults.MAX_ROWS_PER_PAGE) {
                                        showFeedbackMessage = msgPageFull
                                    } else {
                                        onUpdateTileLayout(
                                            tileLayout.map { item ->
                                                if (item.id == tileId) item.copy(
                                                    visible = true,
                                                    page = targetPage,
                                                    order = maxOrder + 1
                                                ) else item
                                            }
                                        )
                                    }
                                }
                            },
                            onResetLayout = {
                                runCatching {
                                    onResetTileLayout()
                                    showFeedbackMessage = msgLayoutRestored
                                }
                            },
                            onDone = {
                                editMode = false
                                editingTile = null
                            },
                            discoveredThirdPartyTiles = discoveredThirdPartyTiles,
                            pinnedThirdPartyKeys = pinnedThirdPartyKeySet,
                            onToggleThirdPartyTile = { key ->
                                onToggleThirdPartyTile(key)
                            },
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }

                    // Stage 2 Dynamic Media Player (directly below full tiles grid & edit pencil, above footer)
                    if (mediaState.isActive && !editMode) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                                .graphicsLayer {
                                    val e = expandProgress.value.coerceIn(0f, 1f)
                                    val computedAlpha = ((e - 0.35f) / 0.55f).coerceIn(0f, 1f)
                                    alpha = computedAlpha
                                    translationY = if (computedAlpha <= 0.01f) containerHeightPx else (1f - e) * 28f
                                }
                        ) {
                            SwipeableMediaPlayerCard(
                                media = mediaState,
                                isPanelVisible = isPanelVisible,
                                onPlayPause = { if (isExpandedEnough) PixelNotificationListener.toggleMediaPlayPause() },
                                onPrevious = { if (isExpandedEnough) PixelNotificationListener.skipMediaPrevious() },
                                onNext = { if (isExpandedEnough) PixelNotificationListener.skipMediaNext() },
                                onSeekTo = { pos -> if (isExpandedEnough) PixelNotificationListener.seekMediaTo(pos) },
                                onOpenOutput = {
                                    if (isExpandedEnough) {
                                        onClose()
                                        PixelNotificationListener.openAudioOutputSettings(context)
                                    }
                                },
                                onOpenApp = {
                                    if (isExpandedEnough) {
                                        onClose()
                                        PixelNotificationListener.openMediaApp(context)
                                    }
                                },
                                onDismiss = {
                                    if (isExpandedEnough) {
                                        PixelNotificationListener.dismissCurrentMedia()
                                    }
                                }
                            )
                        }
                    }
                }

                // Stage 1 Media Player + Notifications layer — anchored under compact top rows
                val showEmptyCard = !hasListenerAccess || (notifications.isEmpty() && !mediaState.isActive)
                val msgReplySent = stringResource(R.string.msg_reply_sent)
                val msgReplyErr = stringResource(R.string.msg_reply_failed)
                NotificationsSection(
                    notifications = notifications,
                    mediaState = mediaState,
                    hasListenerAccess = hasListenerAccess,
                    isPanelVisible = isPanelVisible,
                    listState = notificationsListState,
                    nestedScrollConnection = notificationsNestedScroll,
                    onNotificationClick = { item ->
                        if (showNotificationsInteractive) onNotificationClick(item)
                    },
                    onNotificationAction = { item, action ->
                        if (showNotificationsInteractive) {
                            PixelNotificationListener.triggerNotificationAction(context, item, action)
                        }
                    },
                    onSendInlineReply = { _, action, replyText ->
                        val ok = PixelNotificationListener.sendInlineReply(context, action, replyText)
                        showFeedbackMessage = if (ok) msgReplySent else msgReplyErr
                    },
                    onDismiss = { key ->
                        if (showNotificationsInteractive) onDismissNotification(key)
                    },
                    onClearAll = {
                        if (showNotificationsInteractive) onClearAllNotifications()
                    },
                    onOpenHistory = {
                        if (showNotificationsInteractive) {
                            if (PixelNotificationListener.canOpenNativeNotificationHistory(context)) {
                                closeDirectly()
                                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                                    PixelNotificationListener.tryOpenNativeNotificationHistory(context)
                                }, 120L)
                            } else {
                                showNotificationHistoryModal = true
                            }
                        }
                    },
                    onOpenNotificationSettings = {
                        if (showNotificationsInteractive) {
                            onClose()
                            PixelNotificationListener.openNotificationSettings(context)
                        }
                    },
                    onGrantAccess = {
                        if (showNotificationsInteractive) onRequestNotificationAccess()
                    },
                    onMediaPlayPause = { PixelNotificationListener.toggleMediaPlayPause() },
                    onMediaPrevious = { PixelNotificationListener.skipMediaPrevious() },
                    onMediaNext = { PixelNotificationListener.skipMediaNext() },
                    onMediaSeekTo = { pos -> PixelNotificationListener.seekMediaTo(pos) },
                    onMediaOpenOutput = {
                        onClose()
                        PixelNotificationListener.openAudioOutputSettings(context)
                    },
                    onMediaOpenApp = {
                        onClose()
                        PixelNotificationListener.openMediaApp(context)
                    },
                    onMediaDismiss = {
                        PixelNotificationListener.dismissCurrentMedia()
                    },
                    headerModifier = Modifier.panelVerticalDragInterceptor(
                        enabled = gesturesEnabled,
                        keys = "unified_notif_header",
                        onDragStart = ::beginPanelDrag,
                        onDragDelta = ::applyPanelDrag,
                        onDragEnd = ::settleDrag
                    ),
                    // BLOCK 2 (0.30f..1.0f): Single static GPU block (-80f -> 0f, alpha, zero per-card anims!)
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(if (showNotificationsInteractive) 2f else -1f)
                        .padding(top = compactGridHeightDp + 12.dp)
                        .graphicsLayer {
                            val b2Raw = (currentOpenProgress() - 0.30f) / 0.70f
                            val b2Alpha = b2Raw.coerceIn(0f, 1f)
                            val b2Pos = if (b2Raw <= 1f) {
                                val t = b2Raw.coerceIn(0f, 1f)
                                1f - (1f - t) * (1f - t)
                            } else {
                                b2Raw
                            }
                            val e = expandProgress.value.coerceIn(0f, 1f)
                            val travel = (brightnessSlotHeightPx + (fullGridHeightPx - compactGridHeightPx) + gridTopGapPx)
                                .coerceAtLeast(180f)
                            val stage1Fade = (1f - e * 1.9f).coerceIn(0f, 1f)
                            alpha = b2Alpha * stage1Fade
                            // Park completely offscreen once invisible in Stage 2 so it never steals touches
                            translationY = if (stage1Fade <= 0.01f) {
                                containerHeightPx
                            } else {
                                (e * travel * 0.45f) - 80f * (1f - b2Pos)
                            }
                        }
                        .panelVerticalDragInterceptor(
                            enabled = gesturesEnabled && showEmptyCard,
                            keys = "unified_empty_notifs",
                            onDragStart = ::beginPanelDrag,
                            onDragDelta = ::applyPanelDrag,
                            onDragEnd = ::settleDrag
                        )
                )
            }
        }

        // Transient Feedback Banner (fade only, sits above footer cleanly)
        AnimatedVisibility(
            visible = showFeedbackMessage != null,
            enter = fadeIn(tween(fadeDurationMs)),
            exit = fadeOut(tween(fadeDurationMs)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 72.dp)
        ) {
            showFeedbackMessage?.let { msg ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(tokens.surfaceCardElevated)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.textPrimary
                    )
                }
            }
        }

        // 3. Clean Android 16 Pixel Footer: ONLY Settings (neutral) & Power (dynamic accent)
        // Overlaid at bottom-end so Stage 1 notifications sheet reaches the very bottom edge seamlessly.
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .graphicsLayer {
                    val e = expandProgress.value.coerceIn(0f, 1f)
                    val computedAlpha = ((e - 0.35f) / 0.55f).coerceIn(0f, 1f)
                    alpha = computedAlpha
                    translationY = if (computedAlpha <= 0.01f) containerHeightPx else (1f - e) * 20f
                }
                .panelVerticalDragInterceptor(
                    enabled = gesturesEnabled && isExpandedEnough,
                    keys = "unified_footer",
                    onDragStart = ::beginPanelDrag,
                    onDragDelta = ::applyPanelDrag,
                    onDragEnd = ::settleDrag
                )
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FooterActionCircle(
                    icon = Icons.Rounded.Settings,
                    contentDescription = stringResource(R.string.cd_settings),
                    containerColor = tokens.surfaceCardElevated,
                    contentColor = tokens.textPrimary,
                    onClick = { if (isExpandedEnough) onOpenSettings() },
                    testTag = "footer_settings_button"
                )
                FooterActionCircle(
                    icon = Icons.Rounded.PowerSettingsNew,
                    contentDescription = stringResource(R.string.cd_power_menu),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    onClick = {
                        if (isExpandedEnough) {
                            if (controller.canTriggerPowerDialog()) {
                                closeDirectly()
                                controller.triggerPowerDialogDelayed(delayMs = 150L)
                            } else {
                                showPowerCard = true
                            }
                        }
                    },
                    testTag = "footer_power_button"
                )
            }
        }

        // Embedded in-tree Quick Edit Card (fade only — zero extra Android Window)
        AnimatedVisibility(
            visible = editingTile != null,
            enter = fadeIn(tween(fadeDurationMs, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(fadeDurationMs, easing = FastOutSlowInEasing))
        ) {
            editingTile?.let { target ->
                val pageItems = remember(tileLayout, target.page) {
                    tileLayout.filter { it.page == target.page && it.visible }.sortedBy { it.order }
                }
                val idx = pageItems.indexOfFirst { it.id == target.id }

                TileQuickEditOverlayCard(
                    placement = target,
                    canMoveBack = idx > 0,
                    canMoveForward = idx in 0 until pageItems.lastIndex,
                    onToggleSize = {
                        runCatching {
                            val updated = tileLayout.map { item ->
                                if (item.id == target.id) item.copy(isLarge = !item.isLarge) else item
                            }
                            if (packTilesIntoRows(
                                    updated.filter { it.page == target.page && it.visible }
                                ).size > TileLayoutDefaults.MAX_ROWS_PER_PAGE
                            ) {
                                showFeedbackMessage = msgPageFull
                            } else {
                                onUpdateTileLayout(updated)
                            }
                        }
                    },
                    onMoveBack = {
                        runCatching {
                            if (idx > 0) {
                                val prev = pageItems[idx - 1]
                                val updated = tileLayout.map { item ->
                                    when (item.id) {
                                        target.id -> item.copy(order = prev.order)
                                        prev.id -> item.copy(order = target.order)
                                        else -> item
                                    }
                                }
                                onUpdateTileLayout(updated)
                                editingTile = updated.firstOrNull { it.id == target.id }
                            }
                        }
                    },
                    onMoveForward = {
                        runCatching {
                            if (idx in 0 until pageItems.lastIndex) {
                                val next = pageItems[idx + 1]
                                val updated = tileLayout.map { item ->
                                    when (item.id) {
                                        target.id -> item.copy(order = next.order)
                                        next.id -> item.copy(order = target.order)
                                        else -> item
                                    }
                                }
                                onUpdateTileLayout(updated)
                                editingTile = updated.firstOrNull { it.id == target.id }
                            }
                        }
                    },
                    onMoveOtherPage = {
                        runCatching {
                            val destPage = if (target.page == 0) 1 else 0
                            val destItems = tileLayout.filter { it.page == destPage && it.visible }
                            val maxOrder = destItems.maxOfOrNull { it.order } ?: -1
                            val candidate = destItems + target.copy(page = destPage, order = maxOrder + 1)
                            if (packTilesIntoRows(candidate).size > TileLayoutDefaults.MAX_ROWS_PER_PAGE) {
                                showFeedbackMessage = msgPageFull
                            } else {
                                onUpdateTileLayout(
                                    tileLayout.map { item ->
                                        if (item.id == target.id) item.copy(page = destPage, order = maxOrder + 1)
                                        else item
                                    }
                                )
                            }
                        }
                    },
                    onRemove = {
                        runCatching {
                            onUpdateTileLayout(
                                tileLayout.map { item ->
                                    if (item.id == target.id) item.copy(visible = false) else item
                                }
                            )
                        }
                    },
                    onDismiss = { editingTile = null }
                )
            }
        }

        // Embedded in-tree Power Action Card (fade only)
        AnimatedVisibility(
            visible = showPowerCard,
            enter = fadeIn(tween(fadeDurationMs, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(fadeDurationMs, easing = FastOutSlowInEasing))
        ) {
            PowerActionOverlayCard(
                onOpenAccessibility = { PermissionHelper.openAccessibilitySettings(context) },
                onDismiss = { showPowerCard = false }
            )
        }

        // Embedded universal Notification History modal (Android 10 or older / fallback)
        AnimatedVisibility(
            visible = showNotificationHistoryModal,
            enter = fadeIn(tween(fadeDurationMs, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(fadeDurationMs, easing = FastOutSlowInEasing))
        ) {
            NotificationHistoryOverlayCard(
                historyItems = notificationHistory,
                onClearHistory = { PixelNotificationListener.clearNotificationHistory() },
                onDismiss = { showNotificationHistoryModal = false }
            )
        }
    }
}

@Composable
private fun PixelStatusCluster(systemStatus: SystemStatus) {
    val tokens = PixelQsThemeTokens.current
    val level = systemStatus.battery.levelPercent.coerceIn(0, 100)
    val isCharging = systemStatus.battery.isCharging
    val isLowBattery = level <= 20 && !isCharging

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Active Alarm icon
        if (systemStatus.alarmSet) {
            Icon(
                imageVector = Icons.Rounded.Alarm,
                contentDescription = stringResource(R.string.cd_alarm),
                tint = tokens.textPrimary,
                modifier = Modifier.size(14.dp)
            )
        }

        // Do Not Disturb icon
        if (systemStatus.dndEnabled) {
            Icon(
                imageVector = Icons.Rounded.DoNotDisturbOn,
                contentDescription = stringResource(R.string.tile_dnd),
                tint = tokens.textPrimary,
                modifier = Modifier.size(14.dp)
            )
        }

        // Airplane replaces cellular bars & network type
        if (systemStatus.airplaneModeEnabled) {
            Icon(
                imageVector = Icons.Rounded.AirplanemodeActive,
                contentDescription = stringResource(R.string.tile_airplane),
                tint = tokens.textPrimary,
                modifier = Modifier.size(15.dp)
            )
        } else {
            if (systemStatus.networkType.isNotBlank()) {
                Text(
                    text = systemStatus.networkType,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = tokens.textPrimary
                )
            }
            DynamicSignalBars(
                level = systemStatus.signalLevel.coerceIn(0, 4),
                activeColor = tokens.textPrimary,
                inactiveColor = tokens.textPrimary.copy(alpha = 0.28f)
            )
        }

        // Real Wi-Fi connected icon (hidden when disconnected or disabled)
        if (systemStatus.wifiConnected) {
            Icon(
                imageVector = Icons.Rounded.Wifi,
                contentDescription = stringResource(R.string.tile_wifi),
                tint = tokens.textPrimary,
                modifier = Modifier.size(15.dp)
            )
        }

        // Horizontal (lying down) Battery Capsule with split dynamic contrast percentage + charging bolt
        HorizontalPixelBattery(
            levelPercent = level,
            isCharging = isCharging,
            isLowBattery = isLowBattery,
            textColor = tokens.textPrimary,
            inverseTextColor = if (isLowBattery || isCharging) Color.White else tokens.panelBackground,
            chargingColor = Color(0xFF34A853),
            lowColor = Color(0xFFE53935),
            normalFillColor = tokens.textPrimary
        )
    }
}

@Composable
private fun DynamicSignalBars(
    level: Int,
    activeColor: Color,
    inactiveColor: Color
) {
    Canvas(modifier = Modifier.size(width = 14.dp, height = 12.dp)) {
        val barCount = 4
        val gap = 1.6.dp.toPx()
        val barW = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(1.5f)
        for (i in 0 until barCount) {
            val frac = (i + 1) / barCount.toFloat()
            val barH = size.height * (0.30f + 0.70f * frac)
            val x = i * (barW + gap)
            val y = size.height - barH
            drawRoundRect(
                color = if (i < level) activeColor else inactiveColor,
                topLeft = Offset(x, y),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}

/**
 * Android 16 QPR1 horizontal (lying down) battery capsule:
 * - Fill shrinks proportionally to the left (0%..100%)
 * - Turns alert red at <= 20% (unless charging)
 * - Turns vivid green + shows crisp lightning bolt when charging
 * - Renders percentage INSIDE the capsule with split contrast via clipRect
 */
@Composable
private fun HorizontalPixelBattery(
    levelPercent: Int,
    isCharging: Boolean,
    isLowBattery: Boolean,
    textColor: Color,
    inverseTextColor: Color,
    chargingColor: Color,
    lowColor: Color,
    normalFillColor: Color
) {
    val fillFraction = (levelPercent / 100f).coerceIn(0f, 1f)
    val fillColor = when {
        isCharging -> chargingColor
        isLowBattery -> lowColor
        else -> normalFillColor
    }
    val trackColor = textColor.copy(alpha = 0.26f)
    val capsuleWidth = 30.dp
    val capsuleHeight = 15.dp
    val percentText = "$levelPercent"

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(width = capsuleWidth, height = capsuleHeight)
                    .clip(RoundedCornerShape(4.5.dp))
                    .background(trackColor),
                contentAlignment = Alignment.Center
            ) {
                // Proportional left-to-right fill
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            val fw = size.width * fillFraction
                            if (fw > 0f) {
                                drawRoundRect(
                                    color = fillColor,
                                    topLeft = Offset.Zero,
                                    size = Size(fw, size.height),
                                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                                )
                            }
                            drawContent()
                        }
                )

                // Empty-area percentage text (base layer)
                Text(
                    text = percentText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.5.sp,
                        lineHeight = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = textColor,
                    maxLines = 1
                )

                // Filled-area percentage text clipped strictly to fillFraction (split dynamic contrast)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            clipRect(left = 0f, top = 0f, right = size.width * fillFraction, bottom = size.height) {
                                this@drawWithContent.drawContent()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = percentText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            lineHeight = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = inverseTextColor,
                        maxLines = 1
                    )
                }
            }

            // Battery right terminal nub
            Spacer(modifier = Modifier.width(1.5.dp))
            Box(
                modifier = Modifier
                    .size(width = 2.dp, height = 6.dp)
                    .clip(RoundedCornerShape(topEnd = 2.dp, bottomEnd = 2.dp))
                    .background(textColor.copy(alpha = 0.65f))
            )
        }

        // Sharp lightning bolt icon right beside battery tip when charging
        if (isCharging) {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = stringResource(R.string.cd_charging),
                tint = chargingColor,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun FooterActionCircle(
    icon: ImageVector,
    contentDescription: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(containerColor)
            .testTag(testTag)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = contentColor,
            modifier = Modifier.size(22.dp)
        )
    }
}

private fun resolveTileSpec(
    id: TileId,
    systemStatus: SystemStatus,
    controller: SystemController,
    context: Context,
    onFeedback: (String) -> Unit,
    onScreenshotClick: () -> Unit,
    onRequestBluetoothPermission: (() -> Unit)?,
    onClosePanel: () -> Unit
): ResolvedTileSpec = when (id) {
    TileId.WIFI -> {
        val internetActive = systemStatus.wifiEnabled || systemStatus.mobileDataEnabled
        val subtitleRes = when {
            systemStatus.wifiConnected || systemStatus.wifiEnabled -> R.string.state_connected
            systemStatus.mobileDataEnabled -> R.string.state_mobile_data_sub
            else -> R.string.state_off
        }
        val icon = when {
            systemStatus.wifiConnected || systemStatus.wifiEnabled -> Icons.Rounded.Wifi
            systemStatus.mobileDataEnabled -> Icons.Rounded.SignalCellular4Bar
            else -> Icons.Rounded.WifiOff
        }
        ResolvedTileSpec(
            title = context.getString(R.string.tile_wifi),
            subtitle = context.getString(subtitleRes),
            icon = icon,
            active = internetActive,
            onClick = {
                controller.openWifiPanel()
                onClosePanel()
            },
            onLongClick = {
                controller.openWifiPanel()
                onClosePanel()
            }
        )
    }
    TileId.BLUETOOTH -> ResolvedTileSpec(
        title = context.getString(R.string.tile_bluetooth),
        subtitle = context.getString(if (systemStatus.bluetoothEnabled) R.string.state_on else R.string.state_off),
        icon = if (systemStatus.bluetoothEnabled) Icons.Rounded.Bluetooth else Icons.Rounded.BluetoothDisabled,
        active = systemStatus.bluetoothEnabled,
        onClick = {
            controller.toggleBluetooth(
                onNeedsPermission = {
                    onFeedback(context.getString(R.string.msg_bt_perm_needed))
                    onRequestBluetoothPermission?.invoke()
                    onClosePanel()
                },
                onFallbackSettings = {
                    onFeedback(context.getString(R.string.msg_bt_fallback_settings))
                    onClosePanel()
                }
            )
        },
        onLongClick = {
            controller.openBluetoothSettings()
            onClosePanel()
        }
    )
    TileId.FLASHLIGHT -> ResolvedTileSpec(
        title = context.getString(R.string.tile_flashlight),
        subtitle = context.getString(if (systemStatus.flashlightEnabled) R.string.state_on else R.string.state_off),
        icon = if (systemStatus.flashlightEnabled) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
        active = systemStatus.flashlightEnabled,
        onClick = {
            val errRes = controller.toggleFlashlight()
            if (errRes != null) onFeedback(context.getString(errRes))
        }
    )
    TileId.AUTO_BRIGHTNESS -> ResolvedTileSpec(
        title = context.getString(R.string.tile_auto_brightness),
        subtitle = context.getString(if (systemStatus.autoBrightnessEnabled) R.string.state_auto else R.string.state_off),
        icon = Icons.Rounded.BrightnessAuto,
        active = systemStatus.autoBrightnessEnabled,
        onClick = {
            val ok = controller.toggleAutoBrightness()
            if (!ok) {
                onFeedback(context.getString(R.string.msg_grant_write))
                onClosePanel()
            }
        }
    )
    TileId.DND -> ResolvedTileSpec(
        title = context.getString(R.string.tile_dnd),
        subtitle = context.getString(if (systemStatus.dndEnabled) R.string.state_on else R.string.state_off),
        icon = Icons.Rounded.DoNotDisturbOn,
        active = systemStatus.dndEnabled,
        onClick = {
            val ok = controller.toggleDnd()
            if (!ok) {
                onFeedback(context.getString(R.string.msg_grant_dnd))
                onClosePanel()
            }
        },
        onLongClick = {
            PermissionHelper.openDndPolicySettings(context)
            onClosePanel()
        }
    )
    TileId.AIRPLANE -> ResolvedTileSpec(
        title = context.getString(R.string.tile_airplane),
        subtitle = context.getString(if (systemStatus.airplaneModeEnabled) R.string.state_on else R.string.state_off),
        icon = Icons.Rounded.AirplanemodeActive,
        active = systemStatus.airplaneModeEnabled,
        onClick = {
            controller.openAirplaneSettings()
            onClosePanel()
        },
        onLongClick = {
            controller.openAirplaneSettings()
            onClosePanel()
        }
    )
    TileId.AUTO_ROTATE -> ResolvedTileSpec(
        title = context.getString(R.string.tile_rotate),
        subtitle = context.getString(if (systemStatus.autoRotateEnabled) R.string.state_auto else R.string.state_locked),
        icon = Icons.Rounded.StayCurrentPortrait,
        active = systemStatus.autoRotateEnabled,
        iconRotationDegrees = if (systemStatus.autoRotateEnabled) -45f else 0f,
        onClick = {
            val ok = controller.toggleAutoRotate()
            if (!ok) {
                onFeedback(context.getString(R.string.msg_grant_write))
                onClosePanel()
            }
        }
    )
    TileId.RINGER -> ResolvedTileSpec(
        title = context.getString(systemStatus.ringerMode.labelRes),
        subtitle = context.getString(systemStatus.ringerMode.subtitleRes),
        icon = when (systemStatus.ringerMode) {
            RingerState.NORMAL -> Icons.Rounded.NotificationsActive
            RingerState.VIBRATE -> Icons.Rounded.Vibration
            RingerState.SILENT -> Icons.Rounded.NotificationsOff
        },
        active = systemStatus.ringerMode != RingerState.SILENT,
        onClick = {
            val mode = controller.cycleRingerMode(onRedirected = onClosePanel)
            onFeedback(context.getString(R.string.msg_audio_fmt, context.getString(mode.labelRes)))
        }
    )
    TileId.LOCATION -> ResolvedTileSpec(
        title = context.getString(R.string.tile_location),
        subtitle = context.getString(if (systemStatus.locationEnabled) R.string.state_on else R.string.state_off),
        icon = if (systemStatus.locationEnabled) Icons.Rounded.LocationOn else Icons.Rounded.LocationOff,
        active = systemStatus.locationEnabled,
        onClick = {
            controller.openLocationSettings()
            onClosePanel()
        },
        onLongClick = {
            controller.openLocationSettings()
            onClosePanel()
        }
    )
    TileId.HOTSPOT -> ResolvedTileSpec(
        title = context.getString(R.string.tile_hotspot),
        subtitle = context.getString(R.string.state_hotspot_sub),
        icon = Icons.Rounded.WifiTethering,
        active = false,
        onClick = {
            controller.openHotspotSettings()
            onClosePanel()
        },
        onLongClick = {
            controller.openHotspotSettings()
            onClosePanel()
        }
    )
    TileId.BATTERY_SAVER -> ResolvedTileSpec(
        title = context.getString(R.string.tile_battery_saver),
        subtitle = context.getString(if (systemStatus.batterySaverEnabled) R.string.state_on else R.string.state_off),
        icon = Icons.Rounded.BatterySaver,
        active = systemStatus.batterySaverEnabled,
        onClick = {
            controller.openBatterySaverSettings()
            onClosePanel()
        },
        onLongClick = {
            controller.openBatterySaverSettings()
            onClosePanel()
        }
    )
    TileId.SCREENSHOT -> ResolvedTileSpec(
        title = context.getString(R.string.tile_screenshot),
        subtitle = context.getString(R.string.state_take_shot),
        icon = Icons.Rounded.Screenshot,
        active = false,
        onClick = onScreenshotClick
    )
    TileId.CAFFEINE -> ResolvedTileSpec(
        title = context.getString(R.string.tile_caffeine),
        subtitle = context.getString(if (systemStatus.caffeineEnabled) R.string.state_screen_on else R.string.state_off),
        icon = Icons.Rounded.Coffee,
        active = systemStatus.caffeineEnabled,
        onClick = {
            val active = controller.toggleCaffeine()
            onFeedback(context.getString(if (active) R.string.msg_caffeine_on else R.string.msg_caffeine_off))
        }
    )
    TileId.PRIVATE_DNS -> ResolvedTileSpec(
        title = context.getString(R.string.tile_private_dns),
        subtitle = context.getString(R.string.state_dns_sub),
        icon = Icons.Rounded.Dns,
        active = false,
        onClick = {
            controller.openPrivateDnsSettings()
            onClosePanel()
        },
        onLongClick = {
            controller.openPrivateDnsSettings()
            onClosePanel()
        }
    )
    TileId.COLOR_INVERSION -> ResolvedTileSpec(
        title = context.getString(R.string.tile_color_inversion),
        subtitle = context.getString(if (systemStatus.colorInversionEnabled) R.string.state_on else R.string.state_off),
        icon = Icons.Rounded.InvertColors,
        active = systemStatus.colorInversionEnabled,
        onClick = {
            controller.openColorInversionSettings()
            onClosePanel()
        },
        onLongClick = {
            controller.openColorInversionSettings()
            onClosePanel()
        }
    )
    TileId.CALCULATOR -> ResolvedTileSpec(
        title = context.getString(R.string.tile_calculator),
        subtitle = context.getString(R.string.state_open_app),
        icon = Icons.Rounded.Calculate,
        active = false,
        onClick = {
            if (controller.openCalculator()) {
                onClosePanel()
            } else {
                onFeedback(context.getString(R.string.msg_calc_missing))
            }
        }
    )
    TileId.DARK_MODE -> ResolvedTileSpec(
        title = context.getString(R.string.tile_dark_mode),
        subtitle = context.getString(if (systemStatus.darkModeEnabled) R.string.state_dark_mode_on else R.string.state_light_mode),
        icon = Icons.Rounded.DarkMode,
        active = systemStatus.darkModeEnabled,
        onClick = {
            controller.openDarkModeSettings()
            onClosePanel()
        },
        onLongClick = {
            controller.openDarkModeSettings()
            onClosePanel()
        }
    )
    TileId.NFC -> ResolvedTileSpec(
        title = context.getString(R.string.tile_nfc),
        subtitle = context.getString(if (systemStatus.nfcEnabled) R.string.state_on else R.string.state_off),
        icon = Icons.Rounded.Nfc,
        active = systemStatus.nfcEnabled,
        onClick = {
            if (controller.openNfcSettings()) {
                onClosePanel()
            } else {
                onFeedback(context.getString(R.string.msg_nfc_unavailable))
            }
        },
        onLongClick = {
            if (controller.openNfcSettings()) {
                onClosePanel()
            } else {
                onFeedback(context.getString(R.string.msg_nfc_unavailable))
            }
        }
    )
    TileId.DATA_SAVER -> ResolvedTileSpec(
        title = context.getString(R.string.tile_data_saver),
        subtitle = context.getString(if (systemStatus.dataSaverEnabled) R.string.state_data_saver_on else R.string.state_off),
        icon = Icons.Rounded.DataSaverOn,
        active = systemStatus.dataSaverEnabled,
        onClick = {
            controller.openDataSaverSettings()
            onClosePanel()
        },
        onLongClick = {
            controller.openDataSaverSettings()
            onClosePanel()
        }
    )
}
