package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.example.data.NotificationItem
import com.example.data.RingerState
import com.example.data.SystemStatus
import com.example.data.TileId
import com.example.data.TilePlacement
import com.example.system.PermissionHelper
import com.example.system.SystemController
import com.example.ui.theme.PixelQsThemeTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class ResolvedTileSpec(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val active: Boolean,
    val onClick: () -> Unit
)

/**
 * Clean Android 16 QPR1 2-Stage Control Center & Notification Shade (v2.0):
 * - No top stage pill, no X close button, no bottom expand button
 * - Header starts right at top of panel with cutout safety (native status bar hidden on open)
 * - Discreet bottom pill drag handle
 * - Native vertical drag gestures (with NestedScrollConnection cooperation on notifications)
 * - Clickable notifications (PendingIntent / app launch fallback / auto-cancel)
 * - Rectangular 14.dp/4.dp brightness slider with primary-colored vertical divider
 * - 4-column grid with horizontal 64.dp small tiles (~1.25:1 pill <-> 18.dp rect)
 * - Full interactive Edit Mode (toggle size, reorder, move pages, hide/add, reset)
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
    val reducedMotion = PixelQsThemeTokens.reducedMotion
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var stage by remember { mutableIntStateOf(initialStage.coerceIn(1, 2)) }
    val dragOffsetY = remember { Animatable(0f) }

    var editMode by remember { mutableStateOf(false) }
    var editingTile by remember { mutableStateOf<TilePlacement?>(null) }
    var showFeedbackMessage by remember { mutableStateOf<String?>(null) }
    var showPowerDialog by remember { mutableStateOf(false) }

    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000L)
            nowMillis = System.currentTimeMillis()
            controller.refreshStatus()
        }
    }

    LaunchedEffect(showFeedbackMessage) {
        if (showFeedbackMessage != null) {
            delay(2_600L)
            showFeedbackMessage = null
        }
    }

    fun settleDrag() {
        scope.launch {
            val current = dragOffsetY.value
            when {
                stage == 1 && current > 120f -> {
                    stage = 2
                    dragOffsetY.animateTo(
                        0f,
                        if (reducedMotion) snap() else spring(stiffness = Spring.StiffnessMediumLow)
                    )
                }
                stage == 1 && current < -110f -> {
                    onClose()
                }
                stage == 2 && current < -120f -> {
                    editMode = false
                    stage = 1
                    dragOffsetY.animateTo(
                        0f,
                        if (reducedMotion) snap() else spring(stiffness = Spring.StiffnessMediumLow)
                    )
                }
                else -> {
                    dragOffsetY.animateTo(
                        0f,
                        if (reducedMotion) snap() else spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                }
            }
        }
    }

    // Allows notification LazyColumn to scroll normally while handing overscroll drags
    // at top (down -> Stage 2) and bottom (up -> close) straight to the panel gesture engine.
    val notificationsNestedScroll = remember(stage) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && available.y != 0f) {
                    scope.launch {
                        val next = (dragOffsetY.value + available.y * 0.55f).coerceIn(-280f, 280f)
                        dragOffsetY.snapTo(next)
                    }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (dragOffsetY.value != 0f) {
                    settleDrag()
                }
                return Velocity.Zero
            }
        }
    }

    LaunchedEffect(externalDragPx) {
        if (externalDragPx < 0f) {
            dragOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = if (reducedMotion) snap() else spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        } else if (externalDragPx > 0f && stage == 1) {
            if (externalDragPx > 380f) {
                stage = 2
                dragOffsetY.animateTo(
                    0f,
                    if (reducedMotion) snap() else spring(stiffness = Spring.StiffnessMedium)
                )
            }
        }
    }

    val clockText = remember(nowMillis) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMillis))
    }
    val dateText = remember(nowMillis) {
        SimpleDateFormat("EEE, d 'de' MMM", Locale("pt", "BR"))
            .format(Date(nowMillis))
            .replaceFirstChar { it.uppercase() }
    }

    val hasListenerAccess = remember(nowMillis) {
        PermissionHelper.isNotificationListenerEnabled(context)
    }
    val canWriteSettings = remember(nowMillis) {
        Settings.System.canWrite(context)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.panelBackground)
            .pointerInput(stage, editMode) {
                detectVerticalDragGestures(
                    onDragEnd = { settleDrag() },
                    onDragCancel = { settleDrag() },
                    onVerticalDrag = { _, delta ->
                        if (!editMode) {
                            scope.launch {
                                val next = (dragOffsetY.value + delta * 0.65f).coerceIn(-300f, 300f)
                                dragOffsetY.snapTo(next)
                            }
                        }
                    }
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.displayCutout.union(WindowInsets.navigationBars))
                .graphicsLayer {
                    translationY = dragOffsetY.value * 0.25f
                }
                .padding(horizontal = 16.dp)
                .padding(top = 14.dp, bottom = 6.dp)
        ) {
            AnimatedContent(
                targetState = stage,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(snap()) togetherWith fadeOut(snap())
                    } else {
                        fadeIn(spring(stiffness = Spring.StiffnessMedium)) togetherWith
                            fadeOut(spring(stiffness = Spring.StiffnessMedium))
                    }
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
                        nestedScrollConnection = notificationsNestedScroll,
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
                        controller = controller,
                        onToggleEditMode = { editMode = !editMode },
                        onSelectTileForEdit = { editingTile = it },
                        onAddHiddenTile = { tileId, targetPage ->
                            val maxOrder = tileLayout
                                .filter { it.page == targetPage && it.visible }
                                .maxOfOrNull { it.order } ?: -1
                            val updated = tileLayout.map { item ->
                                if (item.id == tileId) item.copy(
                                    visible = true,
                                    page = targetPage,
                                    order = maxOrder + 1
                                ) else item
                            }
                            onUpdateTileLayout(updated)
                        },
                        onResetTileLayout = {
                            onResetTileLayout()
                            showFeedbackMessage = "Layout padrão restaurado"
                        },
                        onFeedback = { showFeedbackMessage = it },
                        onRequestWriteSettings = { PermissionHelper.openWriteSettings(context) },
                        onOpenSettings = onOpenSettings,
                        onPowerPressed = {
                            if (!controller.triggerPowerDialog()) {
                                showPowerDialog = true
                            }
                        }
                    )
                }
            }

            AnimatedVisibility(visible = showFeedbackMessage != null) {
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

            // Discreet centered bottom pill drag handle (tap or drag)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .testTag("bottom_drag_handle")
                    .clickable {
                        if (stage == 1) stage = 2 else {
                            editMode = false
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
    }

    // Real interactive Tile Edit Dialog
    editingTile?.let { target ->
        val pageItems = tileLayout.filter { it.page == target.page && it.visible }.sortedBy { it.order }
        val idx = pageItems.indexOfFirst { it.id == target.id }

        TileQuickEditDialog(
            placement = target,
            canMoveBack = idx > 0,
            canMoveForward = idx in 0 until pageItems.lastIndex,
            onToggleSize = {
                val updated = tileLayout.map { item ->
                    if (item.id == target.id) item.copy(isLarge = !item.isLarge) else item
                }
                onUpdateTileLayout(updated)
            },
            onMoveBack = {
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
            },
            onMoveForward = {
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
            },
            onMoveOtherPage = {
                val destPage = if (target.page == 0) 1 else 0
                val maxOrder = tileLayout
                    .filter { it.page == destPage && it.visible }
                    .maxOfOrNull { it.order } ?: -1
                val updated = tileLayout.map { item ->
                    if (item.id == target.id) item.copy(page = destPage, order = maxOrder + 1)
                    else item
                }
                onUpdateTileLayout(updated)
            },
            onHide = {
                val updated = tileLayout.map { item ->
                    if (item.id == target.id) item.copy(visible = false) else item
                }
                onUpdateTileLayout(updated)
            },
            onDismiss = { editingTile = null }
        )
    }

    if (showPowerDialog) {
        AlertDialog(
            onDismissRequest = { showPowerDialog = false },
            containerColor = tokens.surfaceCard,
            titleContentColor = tokens.textPrimary,
            textContentColor = tokens.textSecondary,
            title = { Text("Menu de Energia") },
            text = {
                Text(
                    "Para abrir o menu nativo de desligar e reiniciar diretamente da central, ative o serviço opcional de Acessibilidade nas configurações."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPowerDialog = false
                        PermissionHelper.openAccessibilitySettings(context)
                    }
                ) {
                    Text("Ativar Acessibilidade", color = tokens.accentPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPowerDialog = false }) {
                    Text("Fechar", color = tokens.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun StageOneContent(
    clockText: String,
    dateText: String,
    systemStatus: SystemStatus,
    notifications: List<NotificationItem>,
    hasListenerAccess: Boolean,
    nestedScrollConnection: NestedScrollConnection,
    controller: SystemController,
    onFeedback: (String) -> Unit,
    onNotificationClick: (NotificationItem) -> Unit,
    onDismissNotification: (String) -> Unit,
    onClearAllNotifications: () -> Unit,
    onRequestNotificationAccess: () -> Unit
) {
    val tokens = PixelQsThemeTokens.current

    Column(modifier = Modifier.fillMaxSize()) {
        // Clean compact header right at the top of the panel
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

        // 4 Quick Pills (2x2 grid)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ExpressiveCompactPill(
                label = "Wi-Fi",
                icon = if (systemStatus.wifiEnabled) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                active = systemStatus.wifiEnabled,
                onClick = { controller.openWifiPanel() },
                modifier = Modifier.weight(1f),
                testTag = "stage1_wifi_pill"
            )
            ExpressiveCompactPill(
                label = "Bluetooth",
                icon = if (systemStatus.bluetoothEnabled) Icons.Rounded.Bluetooth else Icons.Rounded.BluetoothDisabled,
                active = systemStatus.bluetoothEnabled,
                onClick = { controller.openBluetoothSettings() },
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
                label = "Não perturbe",
                icon = Icons.Rounded.DoNotDisturbOn,
                active = systemStatus.dndEnabled,
                onClick = {
                    val ok = controller.toggleDnd()
                    if (!ok) onFeedback("Conceda acesso ao Não Perturbe")
                },
                modifier = Modifier.weight(1f),
                testTag = "stage1_dnd_pill"
            )
            ExpressiveCompactPill(
                label = "Lanterna",
                icon = if (systemStatus.flashlightEnabled) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                active = systemStatus.flashlightEnabled,
                onClick = {
                    val err = controller.toggleFlashlight()
                    if (err != null) onFeedback(err)
                },
                modifier = Modifier.weight(1f),
                testTag = "stage1_flash_pill"
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Clickable real notifications with seamless NestedScrollConnection
        NotificationsSection(
            notifications = notifications,
            hasListenerAccess = hasListenerAccess,
            nestedScrollConnection = nestedScrollConnection,
            onNotificationClick = onNotificationClick,
            onDismiss = onDismissNotification,
            onClearAll = onClearAllNotifications,
            onGrantAccess = onRequestNotificationAccess,
            modifier = Modifier.weight(1f)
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
    controller: SystemController,
    onToggleEditMode: () -> Unit,
    onSelectTileForEdit: (TilePlacement) -> Unit,
    onAddHiddenTile: (TileId, Int) -> Unit,
    onResetTileLayout: () -> Unit,
    onFeedback: (String) -> Unit,
    onRequestWriteSettings: () -> Unit,
    onOpenSettings: () -> Unit,
    onPowerPressed: () -> Unit
) {
    val tokens = PixelQsThemeTokens.current
    val reducedMotion = PixelQsThemeTokens.reducedMotion
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    val hiddenTiles = remember(tileLayout) { tileLayout.filter { !it.visible } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        // Large Clock & Date right at top; Carrier + Signal/WiFi/Battery on right
        Row(
            modifier = Modifier
                .fillMaxWidth()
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

        Spacer(modifier = Modifier.height(18.dp))

        // Rectangular Android 16 QPR1 Brightness Slider (14.dp outer, 4.dp inner, primary handle)
        ExpressiveBrightnessSlider(
            value = systemStatus.brightness,
            onValueChange = { value -> controller.setBrightness(value) },
            canWriteSettings = canWriteSettings,
            onRequestWriteSettings = onRequestWriteSettings
        )

        Spacer(modifier = Modifier.height(18.dp))

        // 2-Page HorizontalPager backed by persistent editable TilePlacement list
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("qs_tiles_pager"),
            pageSpacing = 12.dp,
            verticalAlignment = Alignment.Top
        ) { page ->
            val pageTiles = remember(tileLayout, page) {
                tileLayout.filter { it.page == page && it.visible }.sortedBy { it.order }
            }
            val packedRows = remember(pageTiles) { packTilesIntoRows(pageTiles) }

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
                            text = "Nenhum bloco nesta página",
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
                                    onFeedback = onFeedback
                                )
                                val weightVal = if (placement.isLarge) 2f else 1f
                                val clickHandler = {
                                    if (editMode) onSelectTileForEdit(placement)
                                    else spec.onClick()
                                }
                                if (placement.isLarge) {
                                    ExpressiveLargeTile(
                                        title = spec.title,
                                        subtitle = spec.subtitle,
                                        icon = spec.icon,
                                        active = spec.active,
                                        onClick = clickHandler,
                                        height = 64.dp,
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
                                        height = 64.dp,
                                        editMode = editMode,
                                        modifier = Modifier.weight(weightVal),
                                        testTag = "tile_${placement.id.name.lowercase()}"
                                    )
                                }
                            }
                            if (totalSpan < 4) {
                                Spacer(modifier = Modifier.weight((4 - totalSpan).toFloat()))
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Solid dot pager indicator (••)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(2) { idx ->
                val selected = pagerState.currentPage == idx
                val dotWidth by animateDpAsState(
                    targetValue = if (selected) 20.dp else 8.dp,
                    animationSpec = if (reducedMotion) snap() else spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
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

        // Real interactive Edit Mode drawer with hidden/available tiles tray
        AnimatedVisibility(visible = editMode) {
            HiddenTilesDrawer(
                hiddenTiles = hiddenTiles,
                activePage = pagerState.currentPage,
                onAddTile = { id -> onAddHiddenTile(id, pagerState.currentPage) },
                onResetLayout = onResetTileLayout,
                onDone = onToggleEditMode,
                modifier = Modifier.padding(top = 14.dp)
            )
        }

        Spacer(modifier = Modifier.weight(1f, fill = true))
        Spacer(modifier = Modifier.height(14.dp))

        // Footer bar: Page indicator + Edit, Settings Gear, Power
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(tokens.surfaceCard)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Página ${pagerState.currentPage + 1} de 2",
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.textSecondary
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FooterActionCircle(
                    icon = Icons.Rounded.Edit,
                    contentDescription = "Editar atalhos",
                    active = editMode,
                    onClick = onToggleEditMode,
                    testTag = "footer_edit_button"
                )
                FooterActionCircle(
                    icon = Icons.Rounded.Settings,
                    contentDescription = "Configurações",
                    active = false,
                    onClick = onOpenSettings,
                    testTag = "footer_settings_button"
                )
                FooterActionCircle(
                    icon = Icons.Rounded.PowerSettingsNew,
                    contentDescription = "Menu de energia",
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
    onFeedback: (String) -> Unit
): ResolvedTileSpec = when (id) {
    TileId.WIFI -> ResolvedTileSpec(
        title = "Wi-Fi",
        subtitle = systemStatus.wifiLabel,
        icon = if (systemStatus.wifiEnabled) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
        active = systemStatus.wifiEnabled,
        onClick = { controller.openWifiPanel() }
    )
    TileId.BLUETOOTH -> ResolvedTileSpec(
        title = "Bluetooth",
        subtitle = if (systemStatus.bluetoothEnabled) "Ativado" else "Desativado",
        icon = if (systemStatus.bluetoothEnabled) Icons.Rounded.Bluetooth else Icons.Rounded.BluetoothDisabled,
        active = systemStatus.bluetoothEnabled,
        onClick = { controller.openBluetoothSettings() }
    )
    TileId.FLASHLIGHT -> ResolvedTileSpec(
        title = "Lanterna",
        subtitle = if (systemStatus.flashlightEnabled) "Ligada" else "Desligada",
        icon = if (systemStatus.flashlightEnabled) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
        active = systemStatus.flashlightEnabled,
        onClick = {
            val err = controller.toggleFlashlight()
            if (err != null) onFeedback(err)
        }
    )
    TileId.MOBILE_DATA -> ResolvedTileSpec(
        title = "Dados móveis",
        subtitle = if (systemStatus.mobileDataEnabled) "Conectado" else "Desativado",
        icon = if (systemStatus.mobileDataEnabled) Icons.Rounded.SignalCellular4Bar else Icons.Rounded.SignalCellularOff,
        active = systemStatus.mobileDataEnabled,
        onClick = { controller.openMobileDataPanel() }
    )
    TileId.DND -> ResolvedTileSpec(
        title = "Não perturbe",
        subtitle = if (systemStatus.dndEnabled) "Ativado" else "Desativado",
        icon = Icons.Rounded.DoNotDisturbOn,
        active = systemStatus.dndEnabled,
        onClick = {
            val ok = controller.toggleDnd()
            if (!ok) onFeedback("Conceda acesso ao Não Perturbe")
        }
    )
    TileId.AIRPLANE -> ResolvedTileSpec(
        title = "Modo avião",
        subtitle = if (systemStatus.airplaneModeEnabled) "Ativado" else "Desativado",
        icon = Icons.Rounded.AirplanemodeActive,
        active = systemStatus.airplaneModeEnabled,
        onClick = { controller.openAirplaneSettings() }
    )
    TileId.AUTO_ROTATE -> ResolvedTileSpec(
        title = "Rotação",
        subtitle = if (systemStatus.autoRotateEnabled) "Automática" else "Travada",
        icon = Icons.Rounded.ScreenRotation,
        active = systemStatus.autoRotateEnabled,
        onClick = {
            val ok = controller.toggleAutoRotate()
            if (!ok) onFeedback("Permita Modificar configurações")
        }
    )
    TileId.RINGER -> ResolvedTileSpec(
        title = systemStatus.ringerMode.label,
        subtitle = systemStatus.ringerMode.subtitle,
        icon = when (systemStatus.ringerMode) {
            RingerState.NORMAL -> Icons.Rounded.NotificationsActive
            RingerState.VIBRATE -> Icons.Rounded.Vibration
            RingerState.SILENT -> Icons.Rounded.NotificationsOff
        },
        active = systemStatus.ringerMode != RingerState.SILENT,
        onClick = {
            val mode = controller.cycleRingerMode()
            onFeedback("Áudio: ${mode.label}")
        }
    )
    TileId.LOCATION -> ResolvedTileSpec(
        title = "Localização",
        subtitle = if (systemStatus.locationEnabled) "Ativado" else "Desativado",
        icon = if (systemStatus.locationEnabled) Icons.Rounded.LocationOn else Icons.Rounded.LocationOff,
        active = systemStatus.locationEnabled,
        onClick = { controller.openLocationSettings() }
    )
    TileId.HOTSPOT -> ResolvedTileSpec(
        title = "Roteador",
        subtitle = "Ponto de acesso",
        icon = Icons.Rounded.WifiTethering,
        active = false,
        onClick = { controller.openHotspotSettings() }
    )
    TileId.BATTERY_SAVER -> ResolvedTileSpec(
        title = "Economia",
        subtitle = if (systemStatus.batterySaverEnabled) "Ativada" else "Desativada",
        icon = Icons.Rounded.BatterySaver,
        active = systemStatus.batterySaverEnabled,
        onClick = { controller.openBatterySaverSettings() }
    )
    TileId.SCREENSHOT -> ResolvedTileSpec(
        title = "Captura",
        subtitle = "Capturar tela",
        icon = Icons.Rounded.Screenshot,
        active = false,
        onClick = {
            val ok = controller.triggerScreenshot()
            if (!ok) onFeedback("Ative Acessibilidade para capturar tela")
        }
    )
    TileId.CAFFEINE -> ResolvedTileSpec(
        title = "Cafeína",
        subtitle = if (systemStatus.caffeineEnabled) "Tela ligada" else "Desativado",
        icon = Icons.Rounded.Coffee,
        active = systemStatus.caffeineEnabled,
        onClick = {
            val active = controller.toggleCaffeine()
            onFeedback(if (active) "Cafeína ativa (30 min)" else "Cafeína desativada")
        }
    )
    TileId.PRIVATE_DNS -> ResolvedTileSpec(
        title = "DNS Privado",
        subtitle = "ADNS • Rede",
        icon = Icons.Rounded.Dns,
        active = false,
        onClick = { controller.openPrivateDnsSettings() }
    )
    TileId.COLOR_INVERSION -> ResolvedTileSpec(
        title = "Inversão",
        subtitle = if (systemStatus.colorInversionEnabled) "Ativada" else "Desativada",
        icon = Icons.Rounded.InvertColors,
        active = systemStatus.colorInversionEnabled,
        onClick = { controller.openColorInversionSettings() }
    )
    TileId.CALCULATOR -> ResolvedTileSpec(
        title = "Calculadora",
        subtitle = "Abrir app",
        icon = Icons.Rounded.Calculate,
        active = false,
        onClick = {
            if (!controller.openCalculator()) {
                onFeedback("Calculadora não encontrada")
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
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (showCarrier) {
            Text(
                text = systemStatus.carrierName,
                style = MaterialTheme.typography.labelMedium,
                color = tokens.textSecondary
            )
        }
        Icon(
            imageVector = if (systemStatus.airplaneModeEnabled) Icons.Rounded.SignalCellularOff else Icons.Rounded.SignalCellular4Bar,
            contentDescription = "Sinal",
            tint = tokens.textPrimary,
            modifier = Modifier.size(16.dp)
        )
        Icon(
            imageVector = if (systemStatus.wifiEnabled) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
            contentDescription = "Wi-Fi",
            tint = tokens.textPrimary,
            modifier = Modifier.size(16.dp)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (systemStatus.battery.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                contentDescription = "Bateria",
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
