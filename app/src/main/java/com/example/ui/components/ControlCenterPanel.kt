package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.InvertColors
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SignalCellular4Bar
import androidx.compose.material.icons.rounded.SignalCellularOff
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.AnimationSpeed
import com.example.data.AppPreferences
import com.example.data.NotificationItem
import com.example.data.RingerState
import com.example.data.SystemStatus
import com.example.data.TileId
import com.example.data.TileLayoutDefaults
import com.example.data.TilePlacement
import com.example.system.PermissionHelper
import com.example.system.SystemController
import com.example.ui.theme.PixelQsThemeTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private data class ResolvedTileSpec(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val active: Boolean,
    val onClick: () -> Unit,
    val onLongClick: (() -> Unit)? = null
)

private enum class DragAxis { UNDECIDED, VERTICAL, HORIZONTAL }

private const val STAGE_CLOSED = 0f
private const val STAGE_ONE = 1f
private const val STAGE_TWO = 2f

// Native Pixel fling physics thresholds (px/s)
private const val FLING_CLOSE_FROM_STAGE2_VY = -1800f
private const val FLING_COLLAPSE_FROM_STAGE2_VY = -550f
private const val FLING_CLOSE_FROM_STAGE1_VY = -420f
private const val FLING_EXPAND_VY = 750f

/**
 * Intercepts vertical drags on PointerEventPass.Initial so users can drag anywhere
 * on the Control Center (including free areas, header, tiles, and gaps) with VelocityTracker,
 * while preserving taps, long presses, horizontal pager swipes, and notification swipes.
 */
private fun Modifier.panelVerticalDragInterceptor(
    enabled: Boolean,
    keys: Any?,
    onDragStart: () -> Unit = {},
    onDragDelta: (Float) -> Unit,
    onDragEnd: (velocityY: Float) -> Unit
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

        while (true) {
            val event = awaitPointerEvent(pass = PointerEventPass.Initial)
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) {
                if (captured) {
                    val vy = velocityTracker.calculateVelocity().y
                    change.consume()
                    onDragEnd(vy)
                }
                break
            }

            val delta = change.positionChange()
            totalDx += delta.x
            totalDy += delta.y
            velocityTracker.addPosition(change.uptimeMillis, change.position)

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
 * - Native Pixel gesture physics with VelocityTracker:
 *     * Stage 2 gentle swipe up -> Stage 1
 *     * Stage 2 fast fling up (vy < -1800) or long pull past Stage 1 -> closes directly to 0f
 *     * Stage 1 any swipe up -> closes completely to 0f
 *     * Stage 1 swipe down -> expands to Stage 2
 * - Zero bottom drag handle pill (clean Android 16 Pixel footer with Settings + Power only)
 * - Instant snapTo() during drag + fast tween(150ms, FastOutSlowInEasing) on release
 * - All motion evaluated strictly inside graphicsLayer / drawWithContent (zero Measure/Layout passes)
 */
@Composable
fun ControlCenterOverlayHost(
    systemStatus: SystemStatus,
    notifications: List<NotificationItem>,
    tileLayout: List<TilePlacement>,
    controller: SystemController,
    initialStage: Int = 1,
    externalDragPx: Float = 0f,
    isPanelVisible: Boolean = true,
    tileHeightDp: Int = AppPreferences.DEFAULT_TILE_HEIGHT_DP,
    brightnessHeightDp: Int = AppPreferences.DEFAULT_BRIGHTNESS_HEIGHT_DP,
    panelOpacity: Float = AppPreferences.DEFAULT_PANEL_OPACITY,
    animationSpeed: AnimationSpeed = AnimationSpeed.STANDARD,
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

    // Single unified progress Animatable: 0f = closed, 1f = Stage 1, 2f = Stage 2
    val initialProgress = if (initialStage >= 2) STAGE_TWO else STAGE_ONE
    val panelProgress = remember { Animatable(initialProgress) }

    var dragStartStage by remember { mutableIntStateOf(if (initialStage >= 2) 2 else 1) }
    var isDragging by remember { mutableStateOf(false) }

    var containerHeightPx by remember { mutableFloatStateOf(1600f) }
    var brightnessSlotHeightPx by remember {
        mutableFloatStateOf(with(density) { (brightnessHeightDp + 22).dp.toPx() })
    }
    var fullGridHeightPx by remember {
        mutableFloatStateOf(with(density) { (tileHeightDp * 4 + 30).dp.toPx() })
    }
    var isClosing by remember { mutableStateOf(false) }

    var editMode by remember { mutableStateOf(false) }
    var editingTile by remember { mutableStateOf<TilePlacement?>(null) }
    var showFeedbackMessage by remember { mutableStateOf<String?>(null) }
    var showPowerCard by remember { mutableStateOf(false) }

    val notificationsListState = rememberLazyListState()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })

    // Cached permission flags — refreshed only on panel open / 15s tick, NEVER during drag
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var hasListenerAccess by remember { mutableStateOf(false) }
    var canWriteSettings by remember { mutableStateOf(false) }

    val expandDistancePx = remember(containerHeightPx) {
        (containerHeightPx * 0.32f).coerceIn(220f, 420f)
    }
    val closeDistancePx = remember(containerHeightPx) {
        (containerHeightPx * 0.38f).coerceIn(240f, 520f)
    }

    LaunchedEffect(isPanelVisible) {
        if (isPanelVisible) {
            isClosing = false
            isDragging = false
            editMode = false
            editingTile = null
            showPowerCard = false
            val targetStage = if (initialStage >= 2) STAGE_TWO else STAGE_ONE
            dragStartStage = if (initialStage >= 2) 2 else 1
            panelProgress.snapTo(targetStage)
            nowMillis = System.currentTimeMillis()
            hasListenerAccess = PermissionHelper.isNotificationListenerEnabled(context)
            canWriteSettings = Settings.System.canWrite(context)
            while (true) {
                delay(15_000L)
                nowMillis = System.currentTimeMillis()
                hasListenerAccess = PermissionHelper.isNotificationListenerEnabled(context)
                canWriteSettings = Settings.System.canWrite(context)
                controller.refreshStatus()
            }
        }
    }

    LaunchedEffect(showFeedbackMessage) {
        if (showFeedbackMessage != null) {
            delay(2_400L)
            showFeedbackMessage = null
        }
    }

    // Crisp GPU-friendly animation specs on release (tween 150ms default)
    val settleSpec: AnimationSpec<Float> = remember(animationSpeed) {
        when (animationSpeed) {
            AnimationSpeed.STANDARD -> tween(durationMillis = 150, easing = FastOutSlowInEasing)
            AnimationSpeed.FAST -> tween(durationMillis = 90, easing = FastOutSlowInEasing)
            AnimationSpeed.DISABLED -> snap()
        }
    }
    val fadeDurationMs = remember(animationSpeed) {
        when (animationSpeed) {
            AnimationSpeed.STANDARD -> 140
            AnimationSpeed.FAST -> 80
            AnimationSpeed.DISABLED -> 0
        }
    }

    fun closeDirectly(initialVelocityPxPerSec: Float = 0f) {
        if (isClosing) return
        isClosing = true
        isDragging = false
        editMode = false
        editingTile = null
        scope.launch {
            if (animationSpeed == AnimationSpeed.DISABLED) {
                panelProgress.snapTo(STAGE_CLOSED)
            } else {
                val normalizedVel = (initialVelocityPxPerSec / closeDistancePx.coerceAtLeast(1f))
                    .coerceAtMost(-1.5f)
                panelProgress.animateTo(
                    targetValue = STAGE_CLOSED,
                    initialVelocity = normalizedVel,
                    animationSpec = settleSpec
                )
            }
            onClose()
        }
    }

    fun beginPanelDrag() {
        if (isClosing || isDragging) return
        isDragging = true
        dragStartStage = if (panelProgress.value >= 1.45f) 2 else 1
    }

    fun applyPanelDrag(deltaY: Float) {
        if (isClosing || editMode || editingTile != null || showPowerCard) return
        if (!isDragging) beginPanelDrag()
        val cur = panelProgress.value
        val next = when {
            cur >= STAGE_ONE && deltaY >= 0f -> {
                (cur + deltaY / expandDistancePx).coerceIn(STAGE_CLOSED, STAGE_TWO)
            }
            cur > STAGE_ONE && deltaY < 0f -> {
                val moved = cur + deltaY / expandDistancePx
                if (moved >= STAGE_ONE) {
                    moved
                } else {
                    val overflowPx = (STAGE_ONE - moved) * expandDistancePx
                    (STAGE_ONE - overflowPx / closeDistancePx).coerceIn(STAGE_CLOSED, STAGE_ONE)
                }
            }
            cur <= STAGE_ONE && deltaY < 0f -> {
                (cur + deltaY / closeDistancePx).coerceIn(STAGE_CLOSED, STAGE_ONE)
            }
            else -> {
                val moved = cur + deltaY / closeDistancePx
                if (moved <= STAGE_ONE) {
                    moved
                } else {
                    val overflowPx = (moved - STAGE_ONE) * closeDistancePx
                    (STAGE_ONE + overflowPx / expandDistancePx).coerceIn(STAGE_ONE, STAGE_TWO)
                }
            }
        }
        scope.launch {
            panelProgress.snapTo(next)
        }
    }

    fun settleDrag(velocityY: Float = 0f) {
        if (isClosing) return
        val cur = panelProgress.value
        val startedExpanded = dragStartStage >= 2
        isDragging = false

        when {
            // Fast aggressive fling up from Stage 2 (or long drag past Stage 1) -> skip Stage 1 & close!
            velocityY < FLING_CLOSE_FROM_STAGE2_VY || cur < 0.72f -> {
                closeDirectly(velocityY)
            }
            startedExpanded -> {
                if (velocityY < FLING_COLLAPSE_FROM_STAGE2_VY || cur < 1.60f) {
                    editMode = false
                    editingTile = null
                    scope.launch { panelProgress.animateTo(STAGE_ONE, settleSpec) }
                } else {
                    scope.launch { panelProgress.animateTo(STAGE_TWO, settleSpec) }
                }
            }
            else -> {
                // Started in Stage 1: any upward pull closes; downward pull expands to Stage 2
                when {
                    cur < 0.90f || velocityY < FLING_CLOSE_FROM_STAGE1_VY -> {
                        closeDirectly(velocityY)
                    }
                    cur > 1.28f || velocityY > FLING_EXPAND_VY -> {
                        scope.launch { panelProgress.animateTo(STAGE_TWO, settleSpec) }
                    }
                    else -> {
                        scope.launch { panelProgress.animateTo(STAGE_ONE, settleSpec) }
                    }
                }
            }
        }
    }

    // Handle continuous initial pull from the top status-bar trigger strip
    LaunchedEffect(externalDragPx) {
        if (externalDragPx < 0f) {
            settleDrag(0f)
        } else if (externalDragPx > 140f) {
            val mapped = STAGE_ONE + ((externalDragPx - 140f) / 360f).coerceIn(0f, 1f)
            if (mapped > panelProgress.value) {
                panelProgress.snapTo(mapped)
            }
        }
    }

    val gesturesEnabled = !editMode && editingTile == null && !showPowerCard && !isClosing
    val showNotificationsInteractive by remember {
        derivedStateOf { panelProgress.value < 1.55f }
    }
    val isExpandedEnough by remember {
        derivedStateOf { panelProgress.value > 1.35f }
    }

    val notificationsNestedScroll = remember(notificationsListState, gesturesEnabled) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!gesturesEnabled || source != NestedScrollSource.UserInput) return Offset.Zero
                val dy = available.y
                if (dy == 0f) return Offset.Zero

                if (panelProgress.value > STAGE_ONE && dy < 0f) {
                    applyPanelDrag(dy)
                    return Offset(0f, dy)
                }
                if (panelProgress.value < STAGE_ONE && dy > 0f) {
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
                if (!gesturesEnabled || source != NestedScrollSource.UserInput || available.y == 0f) {
                    return Offset.Zero
                }
                applyPanelDrag(available.y)
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (isDragging || panelProgress.value < STAGE_ONE || panelProgress.value in 1.01f..1.99f) {
                    settleDrag(available.y)
                    return available
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (isDragging || panelProgress.value < STAGE_ONE || panelProgress.value in 1.01f..1.99f) {
                    settleDrag(available.y)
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
    val rowGapDp = 10.dp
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

    // Root container — strictly GPU translationY/alpha driven by single Animatable(0f..2f)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                if (size.height > 0) containerHeightPx = size.height.toFloat()
            }
            .graphicsLayer {
                val openFrac = panelProgress.value.coerceIn(0f, 1f)
                translationY = -(1f - openFrac) * containerHeightPx * 0.72f
                alpha = (0.30f + 0.70f * openFrac).coerceIn(0f, 1f)
            }
            .background(panelSurfaceColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                // Navigation bar is hidden when panel is open — keep only displayCutout inset
                .windowInsetsPadding(WindowInsets.displayCutout)
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 14.dp)
        ) {
            // 1. Static Pre-measured Header (only GPU scaleX/scaleY/alpha animate)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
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
                            val e = (panelProgress.value - STAGE_ONE).coerceIn(0f, 1f)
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
                            val e = (panelProgress.value - STAGE_ONE).coerceIn(0f, 1f)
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
                            enabled = gesturesEnabled && !showNotificationsInteractive,
                            keys = "stage2_open_space",
                            onDragStart = ::beginPanelDrag,
                            onDragDelta = ::applyPanelDrag,
                            onDragEnd = ::settleDrag
                        )
                )

                // Expanded stack: Brightness + Full 4x4 Grid + Pager Dots / Inline Edit Pencil
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(1f)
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
                                val e = (panelProgress.value - STAGE_ONE).coerceIn(0f, 1f)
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
                                    if (isExpandedEnough) PermissionHelper.openWriteSettings(context)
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
                                val e = (panelProgress.value - STAGE_ONE).coerceIn(0f, 1f)
                                translationY = -(1f - e) * brightnessSlotHeightPx
                            }
                            .drawWithContent {
                                val e = (panelProgress.value - STAGE_ONE).coerceIn(0f, 1f)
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
                                    rows.forEach { rowItems ->
                                        val totalSpan = rowItems.sumOf { if (it.isLarge) 2 else 1 }
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            rowItems.forEach { placement ->
                                                val spec = resolveTileSpec(
                                                    id = placement.id,
                                                    systemStatus = systemStatus,
                                                    controller = controller,
                                                    context = context,
                                                    onFeedback = { showFeedbackMessage = it },
                                                    onScreenshotClick = handleScreenshotClick,
                                                    onRequestBluetoothPermission = onRequestBluetoothPermission
                                                )
                                                val weightVal = if (placement.isLarge) 2f else 1f
                                                val onTileClick = {
                                                    if (editMode) editingTile = placement
                                                    else spec.onClick()
                                                }
                                                val onTileLongClick: (() -> Unit)? =
                                                    if (editMode) null else spec.onLongClick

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
                                                        modifier = Modifier.weight(weightVal),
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
                                                        modifier = Modifier.weight(weightVal),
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
                            }
                        }
                    }

                    // Pager Dots + Small Inline Edit Pencil (NO circle bg) aligned right on same row
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .graphicsLayer {
                                val e = (panelProgress.value - STAGE_ONE).coerceIn(0f, 1f)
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
                                            else tokens.tileInactive.copy(alpha = 0.72f)
                                        )
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                if (panelProgress.value > 1.25f) {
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
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }

                // Stage 1 Notifications layer — anchored right under top 2 compact rows via GPU translationY
                val showEmptyCard = !hasListenerAccess || notifications.isEmpty()
                NotificationsSection(
                    notifications = notifications,
                    hasListenerAccess = hasListenerAccess,
                    listState = notificationsListState,
                    nestedScrollConnection = if (showNotificationsInteractive) notificationsNestedScroll else null,
                    onNotificationClick = { item ->
                        if (showNotificationsInteractive) onNotificationClick(item)
                    },
                    onDismiss = { key ->
                        if (showNotificationsInteractive) onDismissNotification(key)
                    },
                    onClearAll = {
                        if (showNotificationsInteractive) onClearAllNotifications()
                    },
                    onGrantAccess = {
                        if (showNotificationsInteractive) onRequestNotificationAccess()
                    },
                    headerModifier = Modifier.panelVerticalDragInterceptor(
                        enabled = gesturesEnabled && showNotificationsInteractive,
                        keys = "unified_notif_header",
                        onDragStart = ::beginPanelDrag,
                        onDragDelta = ::applyPanelDrag,
                        onDragEnd = ::settleDrag
                    ),
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(if (showNotificationsInteractive) 2f else -1f)
                        .padding(top = compactGridHeightDp + 12.dp)
                        .graphicsLayer {
                            val e = (panelProgress.value - STAGE_ONE).coerceIn(0f, 1f)
                            val travel = (brightnessSlotHeightPx + (fullGridHeightPx - compactGridHeightPx) + gridTopGapPx)
                                .coerceAtLeast(180f)
                            val computedAlpha = (1f - e * 1.9f).coerceIn(0f, 1f)
                            alpha = computedAlpha
                            // Park completely offscreen once invisible so it never steals touches in Stage 2
                            translationY = if (computedAlpha <= 0.01f) containerHeightPx else e * travel * 0.45f
                        }
                        .then(
                            if (showEmptyCard && showNotificationsInteractive) {
                                Modifier.panelVerticalDragInterceptor(
                                    enabled = gesturesEnabled,
                                    keys = "unified_empty_notifs",
                                    onDragStart = ::beginPanelDrag,
                                    onDragDelta = ::applyPanelDrag,
                                    onDragEnd = ::settleDrag
                                )
                            } else {
                                Modifier
                            }
                        )
                )
            }

            // Transient Feedback Banner (fade only)
            AnimatedVisibility(
                visible = showFeedbackMessage != null,
                enter = fadeIn(tween(fadeDurationMs)),
                exit = fadeOut(tween(fadeDurationMs))
            ) {
                showFeedbackMessage?.let { msg ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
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

            // 3. Clean Android 16 Pixel Footer: ONLY Settings (neutral) & Power (dynamic accent) — NO drag pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val e = (panelProgress.value - STAGE_ONE).coerceIn(0f, 1f)
                        alpha = ((e - 0.35f) / 0.55f).coerceIn(0f, 1f)
                        translationY = (1f - e) * 20f
                    }
                    .panelVerticalDragInterceptor(
                        enabled = gesturesEnabled,
                        keys = "unified_footer",
                        onDragStart = ::beginPanelDrag,
                        onDragDelta = ::applyPanelDrag,
                        onDragEnd = ::settleDrag
                    )
                    .padding(horizontal = 4.dp, vertical = 4.dp),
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
                            if (isExpandedEnough && !controller.triggerPowerDialog()) {
                                showPowerCard = true
                            }
                        },
                        testTag = "footer_power_button"
                    )
                }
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
    }
}

@Composable
private fun PixelStatusCluster(systemStatus: SystemStatus) {
    val tokens = PixelQsThemeTokens.current
    val batteryBg = if (systemStatus.battery.isCharging) tokens.tileActive else tokens.textPrimary
    val batteryFg = if (systemStatus.battery.isCharging) tokens.onTileActive else tokens.panelBackground

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = if (systemStatus.airplaneModeEnabled) Icons.Rounded.SignalCellularOff else Icons.Rounded.SignalCellular4Bar,
            contentDescription = stringResource(R.string.cd_signal),
            tint = tokens.textPrimary,
            modifier = Modifier.size(16.dp)
        )
        Icon(
            imageVector = if (systemStatus.wifiEnabled) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
            contentDescription = stringResource(R.string.tile_wifi),
            tint = tokens.textPrimary,
            modifier = Modifier.size(16.dp)
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(batteryBg)
                .padding(horizontal = 5.dp, vertical = 1.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "${systemStatus.battery.levelPercent}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = batteryFg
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
    onRequestBluetoothPermission: (() -> Unit)?
): ResolvedTileSpec = when (id) {
    TileId.WIFI -> ResolvedTileSpec(
        title = context.getString(R.string.tile_wifi),
        subtitle = context.getString(if (systemStatus.wifiEnabled) R.string.state_connected else R.string.state_off),
        icon = if (systemStatus.wifiEnabled) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
        active = systemStatus.wifiEnabled,
        onClick = { controller.openWifiPanel() },
        onLongClick = { controller.openWifiPanel() }
    )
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
                },
                onFallbackSettings = {
                    onFeedback(context.getString(R.string.msg_bt_fallback_settings))
                }
            )
        },
        onLongClick = { controller.openBluetoothSettings() }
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
    TileId.MOBILE_DATA -> ResolvedTileSpec(
        title = context.getString(R.string.tile_mobile_data),
        subtitle = context.getString(if (systemStatus.mobileDataEnabled) R.string.state_connected else R.string.state_off),
        icon = if (systemStatus.mobileDataEnabled) Icons.Rounded.SignalCellular4Bar else Icons.Rounded.SignalCellularOff,
        active = systemStatus.mobileDataEnabled,
        onClick = { controller.openMobileDataPanel() },
        onLongClick = { controller.openMobileDataPanel() }
    )
    TileId.DND -> ResolvedTileSpec(
        title = context.getString(R.string.tile_dnd),
        subtitle = context.getString(if (systemStatus.dndEnabled) R.string.state_on else R.string.state_off),
        icon = Icons.Rounded.DoNotDisturbOn,
        active = systemStatus.dndEnabled,
        onClick = {
            val ok = controller.toggleDnd()
            if (!ok) onFeedback(context.getString(R.string.msg_grant_dnd))
        },
        onLongClick = { PermissionHelper.openDndPolicySettings(context) }
    )
    TileId.AIRPLANE -> ResolvedTileSpec(
        title = context.getString(R.string.tile_airplane),
        subtitle = context.getString(if (systemStatus.airplaneModeEnabled) R.string.state_on else R.string.state_off),
        icon = Icons.Rounded.AirplanemodeActive,
        active = systemStatus.airplaneModeEnabled,
        onClick = { controller.openAirplaneSettings() },
        onLongClick = { controller.openAirplaneSettings() }
    )
    TileId.AUTO_ROTATE -> ResolvedTileSpec(
        title = context.getString(R.string.tile_rotate),
        subtitle = context.getString(if (systemStatus.autoRotateEnabled) R.string.state_auto else R.string.state_locked),
        icon = Icons.Rounded.ScreenRotation,
        active = systemStatus.autoRotateEnabled,
        onClick = {
            val ok = controller.toggleAutoRotate()
            if (!ok) onFeedback(context.getString(R.string.msg_grant_write))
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
            val mode = controller.cycleRingerMode()
            onFeedback(context.getString(R.string.msg_audio_fmt, context.getString(mode.labelRes)))
        }
    )
    TileId.LOCATION -> ResolvedTileSpec(
        title = context.getString(R.string.tile_location),
        subtitle = context.getString(if (systemStatus.locationEnabled) R.string.state_on else R.string.state_off),
        icon = if (systemStatus.locationEnabled) Icons.Rounded.LocationOn else Icons.Rounded.LocationOff,
        active = systemStatus.locationEnabled,
        onClick = { controller.openLocationSettings() },
        onLongClick = { controller.openLocationSettings() }
    )
    TileId.HOTSPOT -> ResolvedTileSpec(
        title = context.getString(R.string.tile_hotspot),
        subtitle = context.getString(R.string.state_hotspot_sub),
        icon = Icons.Rounded.WifiTethering,
        active = false,
        onClick = { controller.openHotspotSettings() },
        onLongClick = { controller.openHotspotSettings() }
    )
    TileId.BATTERY_SAVER -> ResolvedTileSpec(
        title = context.getString(R.string.tile_battery_saver),
        subtitle = context.getString(if (systemStatus.batterySaverEnabled) R.string.state_on else R.string.state_off),
        icon = Icons.Rounded.BatterySaver,
        active = systemStatus.batterySaverEnabled,
        onClick = { controller.openBatterySaverSettings() },
        onLongClick = { controller.openBatterySaverSettings() }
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
        onClick = { controller.openPrivateDnsSettings() },
        onLongClick = { controller.openPrivateDnsSettings() }
    )
    TileId.COLOR_INVERSION -> ResolvedTileSpec(
        title = context.getString(R.string.tile_color_inversion),
        subtitle = context.getString(if (systemStatus.colorInversionEnabled) R.string.state_on else R.string.state_off),
        icon = Icons.Rounded.InvertColors,
        active = systemStatus.colorInversionEnabled,
        onClick = { controller.openColorInversionSettings() },
        onLongClick = { controller.openColorInversionSettings() }
    )
    TileId.CALCULATOR -> ResolvedTileSpec(
        title = context.getString(R.string.tile_calculator),
        subtitle = context.getString(R.string.state_open_app),
        icon = Icons.Rounded.Calculate,
        active = false,
        onClick = {
            if (!controller.openCalculator()) {
                onFeedback(context.getString(R.string.msg_calc_missing))
            }
        }
    )
}
