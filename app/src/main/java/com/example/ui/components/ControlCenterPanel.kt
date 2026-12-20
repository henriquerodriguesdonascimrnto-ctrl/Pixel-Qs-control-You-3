package com.example.ui.components

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.BatteryStd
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.ripple
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.example.R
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
import kotlin.math.roundToInt

private data class ResolvedTileSpec(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val active: Boolean,
    val onClick: () -> Unit,
    val onLongClick: (() -> Unit)? = null
)

private enum class DragAxis { UNDECIDED, VERTICAL, HORIZONTAL }

/**
 * Reusable vertical-slop interceptor running on PointerEventPass.Initial so users can drag
 * straight down (expand Stage 1 -> 2) or up (collapse/close) from anywhere — including right over
 * tiles, pills, header, and gaps — WITHOUT breaking quick taps, long clicks, or horizontal swipes.
 */
private fun Modifier.panelVerticalDragInterceptor(
    enabled: Boolean,
    keys: Any?,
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
                }
            }

            if (axis == DragAxis.HORIZONTAL) {
                // Yield completely to horizontal gestures (SwipeToDismissBox, HorizontalPager, Slider)
                break
            }

            if (captured) {
                change.consume()
                onDragDelta(delta.y)
            }
        }
    }
}

/**
 * High-performance 60 fps Android 16 QPR1 2-Stage Control Center (v3.0 beta 2):
 * - Natural whole-panel vertical gestures: expand Stage 1 -> 2 and collapse from anywhere
 * - Seamless NestedScroll handoff when notifications list is at top (index 0, offset 0)
 * - Fast fling closes smoothly off the top of the screen
 * - Preserves quick taps, long clicks, and horizontal swipe-to-dismiss 100%
 * - 100% solid opaque surfaces throughout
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
    tileHeightDp: Int = 64,
    brightnessHeightDp: Int = 48,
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
    val scope = rememberCoroutineScope()

    var stage by remember { mutableIntStateOf(initialStage.coerceIn(1, 2)) }
    val dragOffsetY = remember { Animatable(0f) }
    var containerHeightPx by remember { mutableFloatStateOf(1600f) }
    var isClosing by remember { mutableStateOf(false) }

    var editMode by remember { mutableStateOf(false) }
    var editingTile by remember { mutableStateOf<TilePlacement?>(null) }
    var showFeedbackMessage by remember { mutableStateOf<String?>(null) }
    var showPowerCard by remember { mutableStateOf(false) }

    val notificationsListState = rememberLazyListState()
    val stage2ScrollState = rememberScrollState()

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    // Pause background ticker completely when pre-loaded overlay is hidden (View.GONE)
    LaunchedEffect(isPanelVisible) {
        if (isPanelVisible) {
            stage = initialStage.coerceIn(1, 2)
            isClosing = false
            editMode = false
            editingTile = null
            showPowerCard = false
            dragOffsetY.snapTo(0f)
            nowMillis = System.currentTimeMillis()
            while (true) {
                delay(15_000L)
                nowMillis = System.currentTimeMillis()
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

    val panelSpring = remember {
        spring<Float>(
            dampingRatio = 0.82f,
            stiffness = Spring.StiffnessMediumLow
        )
    }

    fun closeSmoothly(initialVelocity: Float = 0f) {
        if (isClosing) return
        isClosing = true
        scope.launch {
            val target = -containerHeightPx.coerceAtLeast(900f)
            dragOffsetY.animateTo(
                targetValue = target,
                initialVelocity = initialVelocity.coerceAtMost(-800f),
                animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing)
            )
            onClose()
        }
    }

    fun applyPanelDrag(deltaY: Float) {
        if (isClosing || editMode || editingTile != null || showPowerCard) return
        scope.launch {
            val current = dragOffsetY.value
            val next = if (stage == 2 && deltaY > 0f) {
                // Absorb downward drag softly when already on Stage 2 (never leak to SystemUI)
                (current + deltaY * 0.22f).coerceAtMost(72f)
            } else if (stage == 1 && deltaY > 0f) {
                (current + deltaY * 0.90f).coerceAtMost(containerHeightPx * 0.48f)
            } else {
                // 1:1 upward drag feels natural when collapsing or dismissing
                (current + deltaY).coerceIn(-containerHeightPx, containerHeightPx * 0.48f)
            }
            dragOffsetY.snapTo(next)
        }
    }

    fun settleDrag(velocityY: Float = 0f) {
        if (isClosing) return
        val current = dragOffsetY.value
        val expandThreshold = (containerHeightPx * 0.14f).coerceIn(110f, 220f)
        val stage1CloseThreshold = (containerHeightPx * 0.25f).coerceIn(160f, 420f)
        val stage2CollapseThreshold = (containerHeightPx * 0.14f).coerceIn(110f, 240f)
        val flingThreshold = 1100f
        val fastFlingCloseThreshold = 2300f

        when {
            // Stage 1 -> Stage 2 on downward pull or fling
            stage == 1 && (current > expandThreshold || (current > 24f && velocityY > flingThreshold)) -> {
                stage = 2
                scope.launch {
                    dragOffsetY.animateTo(0f, panelSpring)
                }
            }
            // Stage 1 -> close smoothly on upward drag >= ~25% height or fast upward fling
            stage == 1 && (current < -stage1CloseThreshold || (current < -28f && velocityY < -flingThreshold)) -> {
                closeSmoothly(velocityY)
            }
            // Stage 2 -> close completely on very fast upward fling
            stage == 2 && current < -40f && velocityY < -fastFlingCloseThreshold -> {
                closeSmoothly(velocityY)
            }
            // Stage 2 -> Stage 1 on upward drag or fling
            stage == 2 && (current < -stage2CollapseThreshold || (current < -24f && velocityY < -flingThreshold)) -> {
                editMode = false
                editingTile = null
                stage = 1
                scope.launch {
                    dragOffsetY.animateTo(0f, panelSpring)
                }
            }
            else -> {
                scope.launch {
                    dragOffsetY.animateTo(0f, panelSpring)
                }
            }
        }
    }

    val gesturesEnabled = !editMode && editingTile == null && !showPowerCard && !isClosing

    // Stage 1 LazyColumn handoff: expand when pulling down at top (index 0, offset 0);
    // collapse when pulling up past bottom; preserve scrolling in the middle.
    val notificationsNestedScroll = remember(stage, notificationsListState, gesturesEnabled) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!gesturesEnabled || source != NestedScrollSource.UserInput) return Offset.Zero
                val dy = available.y
                if (dy == 0f) return Offset.Zero

                // Unwind active panel drag before resuming list scroll
                if (dy < 0f && dragOffsetY.value > 0f) {
                    applyPanelDrag(dy)
                    return Offset(0f, dy)
                }
                if (dy > 0f && dragOffsetY.value < 0f) {
                    applyPanelDrag(dy)
                    return Offset(0f, dy)
                }

                // When list is strictly at top and dragging down, immediately pull into Stage 2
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
                if (dragOffsetY.value != 0f) {
                    settleDrag(available.y)
                    return available
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (dragOffsetY.value != 0f) {
                    settleDrag(available.y)
                }
                return Velocity.Zero
            }
        }
    }

    // Stage 2 scroll handoff: let user scroll if taller than screen, collapse naturally at bottom
    // (or anywhere when grid already fits on screen), and softly absorb downward drags.
    val stage2NestedScroll = remember(stage, stage2ScrollState, gesturesEnabled) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!gesturesEnabled || source != NestedScrollSource.UserInput) return Offset.Zero
                val dy = available.y
                if (dy == 0f) return Offset.Zero

                if (dy > 0f && dragOffsetY.value < 0f) {
                    applyPanelDrag(dy)
                    return Offset(0f, dy)
                }
                if (dy < 0f && dragOffsetY.value > 0f) {
                    applyPanelDrag(dy)
                    return Offset(0f, dy)
                }
                // Pulling down while at top absorbs softly without leaking to SystemUI
                if (dy > 0f && stage2ScrollState.value == 0) {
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
                // When scroll cannot move further upward/downward, drive the panel collapse
                applyPanelDrag(available.y)
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (dragOffsetY.value != 0f) {
                    settleDrag(available.y)
                    return available
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (dragOffsetY.value != 0f) {
                    settleDrag(available.y)
                } else if (gesturesEnabled && !stage2ScrollState.canScrollForward && available.y < -1100f) {
                    settleDrag(available.y)
                }
                return Velocity.Zero
            }
        }
    }

    LaunchedEffect(externalDragPx) {
        if (externalDragPx < 0f) {
            dragOffsetY.animateTo(0f, panelSpring)
        } else if (externalDragPx > 380f && stage == 1) {
            stage = 2
            dragOffsetY.animateTo(0f, panelSpring)
        }
    }

    val activeLocale = Locale.getDefault()
    val clockFormatter = remember(activeLocale) { SimpleDateFormat("HH:mm", activeLocale) }
    val datePattern = remember(activeLocale) {
        when {
            activeLocale.language.startsWith("pt") -> "EEE, d 'de' MMM"
            activeLocale.language.startsWith("es") -> "EEE, d 'de' MMM"
            else -> "EEE, MMM d"
        }
    }
    val dateFormatter = remember(datePattern, activeLocale) { SimpleDateFormat(datePattern, activeLocale) }

    val clockText by remember(nowMillis, clockFormatter) {
        derivedStateOf { clockFormatter.format(Date(nowMillis)) }
    }
    val dateText by remember(nowMillis, dateFormatter) {
        derivedStateOf {
            dateFormatter.format(Date(nowMillis)).replaceFirstChar { it.uppercase() }
        }
    }

    val hasListenerAccess by remember(nowMillis) {
        derivedStateOf { PermissionHelper.isNotificationListenerEnabled(context) }
    }
    val canWriteSettings by remember(nowMillis) {
        derivedStateOf { Settings.System.canWrite(context) }
    }

    val msgPageFull = stringResource(R.string.msg_page_full)
    val msgLayoutRestored = stringResource(R.string.msg_layout_restored)
    val msgMissingAccessShot = stringResource(R.string.msg_enable_access_shot)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                if (size.height > 0) containerHeightPx = size.height.toFloat()
            }
            .background(tokens.panelBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.displayCutout.union(WindowInsets.navigationBars))
                .graphicsLayer {
                    val offset = dragOffsetY.value
                    translationY = when {
                        offset < 0f -> offset
                        stage == 1 -> offset * 0.42f
                        else -> offset * 0.25f
                    }
                    alpha = if (offset < 0f) {
                        (1f - (abs(offset) / (containerHeightPx * 1.15f))).coerceIn(0.65f, 1f)
                    } else 1f
                }
                .padding(horizontal = 16.dp)
                .padding(top = 14.dp, bottom = 6.dp)
        ) {
            AnimatedContent(
                targetState = stage,
                transitionSpec = {
                    fadeIn(tween(200, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(160, easing = FastOutSlowInEasing))
                },
                label = "qs_stage_transition",
                modifier = Modifier.weight(1f)
            ) { currentStage ->
                if (currentStage == 1) {
                    StageOneContent(
                        clockText = clockText,
                        dateText = dateText,
                        systemStatus = systemStatus,
                        notifications = notifications,
                        hasListenerAccess = hasListenerAccess,
                        listState = notificationsListState,
                        nestedScrollConnection = notificationsNestedScroll,
                        gesturesEnabled = gesturesEnabled,
                        tileHeightDp = tileHeightDp,
                        onRequestBluetoothPermission = onRequestBluetoothPermission,
                        onVerticalDragDelta = ::applyPanelDrag,
                        onVerticalDragEnd = ::settleDrag,
                        controller = controller,
                        onFeedback = { showFeedbackMessage = it },
                        onNotificationClick = onNotificationClick,
                        onDismissNotification = onDismissNotification,
                        onClearAllNotifications = onClearAllNotifications,
                        onRequestNotificationAccess = onRequestNotificationAccess
                    )
                } else {
                    StageTwoContent(
                        clockText = clockText,
                        dateText = dateText,
                        systemStatus = systemStatus,
                        tileLayout = tileLayout,
                        canWriteSettings = canWriteSettings,
                        editMode = editMode,
                        scrollState = stage2ScrollState,
                        nestedScrollConnection = stage2NestedScroll,
                        gesturesEnabled = gesturesEnabled,
                        tileHeightDp = tileHeightDp,
                        brightnessHeightDp = brightnessHeightDp,
                        onRequestBluetoothPermission = onRequestBluetoothPermission,
                        onVerticalDragDelta = ::applyPanelDrag,
                        onVerticalDragEnd = ::settleDrag,
                        controller = controller,
                        context = context,
                        onToggleEditMode = {
                            editMode = !editMode
                            if (!editMode) editingTile = null
                        },
                        onSelectTileForEdit = { editingTile = it },
                        onAddHiddenTile = { tileId, targetPage ->
                            runCatching {
                                val currentItems = tileLayout
                                    .filter { it.page == targetPage && it.visible }
                                val maxOrder = currentItems.maxOfOrNull { it.order } ?: -1
                                val candidate = currentItems + tileLayout.first { it.id == tileId }
                                    .copy(visible = true, page = targetPage, order = maxOrder + 1)
                                if (packTilesIntoRows(candidate).size > TileLayoutDefaults.MAX_ROWS_PER_PAGE) {
                                    showFeedbackMessage = msgPageFull
                                } else {
                                    val updated = tileLayout.map { item ->
                                        if (item.id == tileId) item.copy(
                                            visible = true,
                                            page = targetPage,
                                            order = maxOrder + 1
                                        ) else item
                                    }
                                    onUpdateTileLayout(updated)
                                }
                            }
                        },
                        onResetTileLayout = {
                            runCatching {
                                onResetTileLayout()
                                showFeedbackMessage = msgLayoutRestored
                            }
                        },
                        onFeedback = { showFeedbackMessage = it },
                        onScreenshotClick = {
                            // Close Control Center FIRST, then fire screenshot after 400ms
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
                        },
                        onRequestWriteSettings = { PermissionHelper.openWriteSettings(context) },
                        onOpenSettings = onOpenSettings,
                        onPowerPressed = {
                            if (!controller.triggerPowerDialog()) {
                                showPowerCard = true
                            }
                        }
                    )
                }
            }

            AnimatedVisibility(
                visible = showFeedbackMessage != null,
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(150))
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

            // Discreet bottom pill drag handle — visual indicator & also interactive
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .testTag("bottom_drag_handle")
                    .panelVerticalDragInterceptor(
                        enabled = gesturesEnabled,
                        keys = stage,
                        onDragDelta = ::applyPanelDrag,
                        onDragEnd = ::settleDrag
                    )
                    .clickable(
                        interactionSource = null,
                        indication = ripple(bounded = false)
                    ) {
                        if (stage == 1) stage = 2 else {
                            editMode = false
                            editingTile = null
                            stage = 1
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(tokens.outline)
                )
            }
        }

        // Embedded in-tree Quick Edit Card (zero new Android Window -> prevents BadTokenException)
        AnimatedVisibility(
            visible = editingTile != null,
            enter = fadeIn(tween(180, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(150, easing = FastOutSlowInEasing))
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
                            val targetPageRows = packTilesIntoRows(
                                updated.filter { it.page == target.page && it.visible }
                            )
                            if (targetPageRows.size > TileLayoutDefaults.MAX_ROWS_PER_PAGE) {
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
                                val updated = tileLayout.map { item ->
                                    if (item.id == target.id) item.copy(page = destPage, order = maxOrder + 1)
                                    else item
                                }
                                onUpdateTileLayout(updated)
                            }
                        }
                    },
                    onRemove = {
                        runCatching {
                            val updated = tileLayout.map { item ->
                                if (item.id == target.id) item.copy(visible = false) else item
                            }
                            onUpdateTileLayout(updated)
                        }
                    },
                    onDismiss = { editingTile = null }
                )
            }
        }

        // Embedded in-tree Power Action Card
        AnimatedVisibility(
            visible = showPowerCard,
            enter = fadeIn(tween(180, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(150, easing = FastOutSlowInEasing))
        ) {
            PowerActionOverlayCard(
                onOpenAccessibility = { PermissionHelper.openAccessibilitySettings(context) },
                onDismiss = { showPowerCard = false }
            )
        }
    }
}

@Composable
private fun StageOneContent(
    clockText: String,
    dateText: String,
    systemStatus: SystemStatus,
    notifications: List<NotificationItem>,
    hasListenerAccess: Boolean,
    listState: LazyListState,
    nestedScrollConnection: NestedScrollConnection,
    gesturesEnabled: Boolean,
    tileHeightDp: Int,
    onRequestBluetoothPermission: (() -> Unit)?,
    onVerticalDragDelta: (Float) -> Unit,
    onVerticalDragEnd: (Float) -> Unit,
    controller: SystemController,
    onFeedback: (String) -> Unit,
    onNotificationClick: (NotificationItem) -> Unit,
    onDismissNotification: (String) -> Unit,
    onClearAllNotifications: () -> Unit,
    onRequestNotificationAccess: () -> Unit
) {
    val tokens = PixelQsThemeTokens.current
    val context = LocalContext.current
    val showEmptyCard = !hasListenerAccess || notifications.isEmpty()
    val pillHeight = (tileHeightDp * 0.85f).roundToInt().coerceIn(48, 72).dp

    Column(modifier = Modifier.fillMaxSize()) {
        // Header + 4 quick pills + gaps: vertical drag works anywhere (even starting on pills!)
        // while taps, long-presses, and horizontal drags remain 100% preserved.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .panelVerticalDragInterceptor(
                    enabled = gesturesEnabled,
                    keys = "stage1_top",
                    onDragDelta = onVerticalDragDelta,
                    onDragEnd = onVerticalDragEnd
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = clockText,
                        style = MaterialTheme.typography.headlineMedium,
                        color = tokens.textPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
                StatusCluster(systemStatus = systemStatus, showCarrier = false)
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExpressiveCompactPill(
                    label = stringResource(R.string.tile_wifi),
                    icon = if (systemStatus.wifiEnabled) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                    active = systemStatus.wifiEnabled,
                    onClick = { controller.openWifiPanel() },
                    onLongClick = { controller.openWifiPanel() },
                    height = pillHeight,
                    modifier = Modifier.weight(1f),
                    testTag = "stage1_wifi_pill"
                )
                ExpressiveCompactPill(
                    label = stringResource(R.string.tile_bluetooth),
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
                    onLongClick = { controller.openBluetoothSettings() },
                    height = pillHeight,
                    modifier = Modifier.weight(1f),
                    testTag = "stage1_bt_pill"
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExpressiveCompactPill(
                    label = stringResource(R.string.tile_dnd_short),
                    icon = Icons.Rounded.DoNotDisturbOn,
                    active = systemStatus.dndEnabled,
                    onClick = {
                        val ok = controller.toggleDnd()
                        if (!ok) onFeedback(context.getString(R.string.msg_grant_dnd))
                    },
                    onLongClick = { PermissionHelper.openDndPolicySettings(context) },
                    height = pillHeight,
                    modifier = Modifier.weight(1f),
                    testTag = "stage1_dnd_pill"
                )
                ExpressiveCompactPill(
                    label = stringResource(R.string.tile_flashlight),
                    icon = if (systemStatus.flashlightEnabled) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                    active = systemStatus.flashlightEnabled,
                    onClick = {
                        val errRes = controller.toggleFlashlight()
                        if (errRes != null) onFeedback(context.getString(errRes))
                    },
                    height = pillHeight,
                    modifier = Modifier.weight(1f),
                    testTag = "stage1_flash_pill"
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // Notifications area:
        // - When empty or access disabled, drag works directly anywhere on this area too.
        // - When populated, NestedScrollConnection handles top pull-to-expand and bottom pull-to-close,
        //   while keeping LazyColumn scrolling and SwipeToDismissBox horizontal swipes 100% intact.
        NotificationsSection(
            notifications = notifications,
            hasListenerAccess = hasListenerAccess,
            listState = listState,
            nestedScrollConnection = nestedScrollConnection,
            onNotificationClick = onNotificationClick,
            onDismiss = onDismissNotification,
            onClearAll = onClearAllNotifications,
            onGrantAccess = onRequestNotificationAccess,
            headerModifier = Modifier.panelVerticalDragInterceptor(
                enabled = gesturesEnabled,
                keys = "stage1_notif_header",
                onDragDelta = onVerticalDragDelta,
                onDragEnd = onVerticalDragEnd
            ),
            modifier = Modifier
                .weight(1f)
                .then(
                    if (showEmptyCard) {
                        Modifier.panelVerticalDragInterceptor(
                            enabled = gesturesEnabled,
                            keys = "stage1_empty_notifs",
                            onDragDelta = onVerticalDragDelta,
                            onDragEnd = onVerticalDragEnd
                        )
                    } else {
                        Modifier
                    }
                )
        )
    }
}

@Composable
private fun StageTwoContent(
    clockText: String,
    dateText: String,
    systemStatus: SystemStatus,
    tileLayout: List<TilePlacement>,
    canWriteSettings: Boolean,
    editMode: Boolean,
    scrollState: androidx.compose.foundation.ScrollState,
    nestedScrollConnection: NestedScrollConnection,
    gesturesEnabled: Boolean,
    tileHeightDp: Int,
    brightnessHeightDp: Int,
    onRequestBluetoothPermission: (() -> Unit)?,
    onVerticalDragDelta: (Float) -> Unit,
    onVerticalDragEnd: (Float) -> Unit,
    controller: SystemController,
    context: Context,
    onToggleEditMode: () -> Unit,
    onSelectTileForEdit: (TilePlacement) -> Unit,
    onAddHiddenTile: (TileId, Int) -> Unit,
    onResetTileLayout: () -> Unit,
    onFeedback: (String) -> Unit,
    onScreenshotClick: () -> Unit,
    onRequestWriteSettings: () -> Unit,
    onOpenSettings: () -> Unit,
    onPowerPressed: () -> Unit
) {
    val tokens = PixelQsThemeTokens.current
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    val hiddenTiles by remember(tileLayout) {
        derivedStateOf { tileLayout.filter { !it.visible } }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(nestedScrollConnection)
            .verticalScroll(scrollState)
    ) {
        // Header: vertical drag works directly here even if screen is scrollable
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .panelVerticalDragInterceptor(
                    enabled = gesturesEnabled,
                    keys = "stage2_header",
                    onDragDelta = onVerticalDragDelta,
                    onDragEnd = onVerticalDragEnd
                )
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column {
                Text(
                    text = clockText,
                    style = MaterialTheme.typography.displayLarge,
                    color = tokens.textPrimary
                )
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textSecondary
                )
            }
            Box(modifier = Modifier.padding(top = 14.dp)) {
                StatusCluster(systemStatus = systemStatus, showCarrier = true)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Android 16 QPR1 rectangular brightness slider (zero percentage text)
        ExpressiveBrightnessSlider(
            value = systemStatus.brightness,
            onValueChange = { value -> controller.setBrightness(value) },
            canWriteSettings = canWriteSettings,
            onRequestWriteSettings = onRequestWriteSettings,
            barHeightDp = brightnessHeightDp
        )

        Spacer(modifier = Modifier.height(18.dp))

        // 4x4 grid (4 columns x up to 4 rows per page)
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("qs_tiles_pager"),
            pageSpacing = 12.dp,
            verticalAlignment = Alignment.Top
        ) { page ->
            val packedRows by remember(tileLayout, page) {
                derivedStateOf {
                    packTilesIntoRows(
                        tileLayout.filter { it.page == page && it.visible }.sortedBy { it.order }
                    ).take(TileLayoutDefaults.MAX_ROWS_PER_PAGE)
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (packedRows.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(tokens.surfaceCard),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.tile_empty_page),
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary
                        )
                    }
                } else {
                    packedRows.forEach { rowItems ->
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
                                    onFeedback = onFeedback,
                                    onScreenshotClick = onScreenshotClick,
                                    onRequestBluetoothPermission = onRequestBluetoothPermission
                                )
                                val weightVal = if (placement.isLarge) 2f else 1f
                                val clickHandler = {
                                    if (editMode) onSelectTileForEdit(placement)
                                    else spec.onClick()
                                }
                                val longClickHandler: (() -> Unit)? = if (editMode) null else spec.onLongClick
                                if (placement.isLarge) {
                                    ExpressiveLargeTile(
                                        title = spec.title,
                                        subtitle = spec.subtitle,
                                        icon = spec.icon,
                                        active = spec.active,
                                        onClick = clickHandler,
                                        onLongClick = longClickHandler,
                                        height = tileHeightDp.dp,
                                        editMode = editMode,
                                        modifier = Modifier.weight(weightVal),
                                        testTag = "tile_${placement.id.name.lowercase()}"
                                    )
                                } else {
                                    ExpressiveSmallTile(
                                        label = spec.title,
                                        icon = spec.icon,
                                        active = spec.active,
                                        onClick = clickHandler,
                                        onLongClick = longClickHandler,
                                        height = tileHeightDp.dp,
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

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .panelVerticalDragInterceptor(
                    enabled = gesturesEnabled,
                    keys = "stage2_dots",
                    onDragDelta = onVerticalDragDelta,
                    onDragEnd = onVerticalDragEnd
                ),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(2) { idx ->
                val selected = pagerState.currentPage == idx
                val dotWidth by animateDpAsState(
                    targetValue = if (selected) 20.dp else 8.dp,
                    animationSpec = tween(200, easing = FastOutSlowInEasing),
                    label = "pager_dot_w"
                )
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .width(dotWidth)
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(if (selected) tokens.accentPrimary else tokens.tileInactive)
                )
            }
        }

        AnimatedVisibility(
            visible = editMode,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(150))
        ) {
            HiddenTilesDrawer(
                hiddenTiles = hiddenTiles,
                activePage = pagerState.currentPage,
                onAddTile = { id -> onAddHiddenTile(id, pagerState.currentPage) },
                onResetLayout = onResetTileLayout,
                onDone = onToggleEditMode,
                modifier = Modifier.padding(top = 14.dp)
            )
        }

        Spacer(
            modifier = Modifier
                .weight(1f, fill = true)
                .fillMaxWidth()
                .panelVerticalDragInterceptor(
                    enabled = gesturesEnabled,
                    keys = "stage2_spacer",
                    onDragDelta = onVerticalDragDelta,
                    onDragEnd = onVerticalDragEnd
                )
        )
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .panelVerticalDragInterceptor(
                    enabled = gesturesEnabled,
                    keys = "stage2_footer",
                    onDragDelta = onVerticalDragDelta,
                    onDragEnd = onVerticalDragEnd
                )
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FooterActionCircle(
                    icon = Icons.Rounded.Edit,
                    contentDescription = stringResource(R.string.cd_edit_tiles),
                    active = editMode,
                    onClick = onToggleEditMode,
                    testTag = "footer_edit_button"
                )
                FooterActionCircle(
                    icon = Icons.Rounded.Settings,
                    contentDescription = stringResource(R.string.cd_settings),
                    active = false,
                    onClick = onOpenSettings,
                    testTag = "footer_settings_button"
                )
                FooterActionCircle(
                    icon = Icons.Rounded.PowerSettingsNew,
                    contentDescription = stringResource(R.string.cd_power_menu),
                    active = false,
                    onClick = onPowerPressed,
                    testTag = "footer_power_button"
                )
            }
        }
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

@Composable
private fun StatusCluster(
    systemStatus: SystemStatus,
    showCarrier: Boolean
) {
    val tokens = PixelQsThemeTokens.current
    val carrierText = systemStatus.carrierName.ifBlank { stringResource(R.string.carrier_fallback) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (showCarrier) {
            Text(
                text = carrierText,
                style = MaterialTheme.typography.labelMedium,
                color = tokens.textSecondary
            )
        }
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
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (systemStatus.battery.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                contentDescription = stringResource(R.string.cd_battery),
                tint = tokens.textPrimary,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = "${systemStatus.battery.levelPercent}%",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = tokens.textPrimary
            )
        }
    }
}

@Composable
private fun FooterActionCircle(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val tokens = PixelQsThemeTokens.current
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (active) tokens.tileActive else tokens.surfaceCard)
            .testTag(testTag)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) tokens.onTileActive else tokens.textPrimary,
            modifier = Modifier.size(22.dp)
        )
    }
}
