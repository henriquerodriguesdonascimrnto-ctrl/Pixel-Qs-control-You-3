package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.InvertColors
import androidx.compose.material.icons.rounded.KeyboardArrowDown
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
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.NotificationItem
import com.example.data.RingerState
import com.example.data.SystemStatus
import com.example.system.PermissionHelper
import com.example.system.SystemController
import com.example.ui.theme.PixelQsThemeTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Full 2-Stage (2 Pulls) Google Pixel Android 16 Control Center & Notification Shade.
 * - Stage 1: Compact header + 4 Quick Pills + Real Notification Cards
 * - Stage 2: Large clock/date + Carrier/Status + Expressive Brightness Slider +
 *            2-Page HorizontalPager with 4-column tile grid + Footer (Edit, Gear, Power)
 * 100% solid opaque surfaces throughout.
 */
@Composable
fun ControlCenterOverlayHost(
    systemStatus: SystemStatus,
    notifications: List<NotificationItem>,
    controller: SystemController,
    initialStage: Int = 1,
    externalDragPx: Float = 0f,
    onOpenSettings: () -> Unit,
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

    var showEditTip by remember { mutableStateOf(false) }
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

    LaunchedEffect(externalDragPx) {
        if (externalDragPx < 0f) {
            dragOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        } else if (externalDragPx > 0f && stage == 1) {
            if (externalDragPx > 420f) {
                stage = 2
                dragOffsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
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
            .pointerInput(stage) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        scope.launch {
                            val current = dragOffsetY.value
                            when {
                                stage == 1 && current > 140f -> {
                                    stage = 2
                                    dragOffsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                                }
                                stage == 1 && current < -130f -> {
                                    onClose()
                                }
                                stage == 2 && current < -140f -> {
                                    stage = 1
                                    dragOffsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                                }
                                else -> {
                                    dragOffsetY.animateTo(
                                        0f,
                                        spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    )
                                }
                            }
                        }
                    },
                    onVerticalDrag = { _, delta ->
                        scope.launch {
                            val next = (dragOffsetY.value + delta * 0.6f).coerceIn(-280f, 280f)
                            dragOffsetY.snapTo(next)
                        }
                    }
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .graphicsLayer {
                    translationY = dragOffsetY.value * 0.25f
                }
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Top bar with stage badge and close button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(tokens.surfaceCard)
                        .testTag("stage_indicator_chip")
                        .clickable {
                            stage = if (stage == 1) 2 else 1
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (stage == 1) "Estágio 1 • Puxe p/ controles" else "Estágio 2 • Central completa",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary
                    )
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_control_center_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Fechar central",
                        tint = tokens.textPrimary
                    )
                }
            }

            AnimatedContent(
                targetState = stage,
                transitionSpec = { fadeIn(spring(stiffness = Spring.StiffnessMedium)) togetherWith fadeOut(spring(stiffness = Spring.StiffnessMedium)) },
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
                        controller = controller,
                        onFeedback = { showFeedbackMessage = it },
                        onDismissNotification = onDismissNotification,
                        onClearAllNotifications = onClearAllNotifications,
                        onRequestNotificationAccess = onRequestNotificationAccess,
                        onExpandToStageTwo = { stage = 2 }
                    )
                } else {
                    StageTwoContent(
                        clockText = clockText,
                        dateText = dateText,
                        systemStatus = systemStatus,
                        canWriteSettings = canWriteSettings,
                        showEditTip = showEditTip,
                        controller = controller,
                        onToggleEditTip = { showEditTip = !showEditTip },
                        onFeedback = { showFeedbackMessage = it },
                        onRequestWriteSettings = { PermissionHelper.openWriteSettings(context) },
                        onOpenSettings = onOpenSettings,
                        onPowerPressed = {
                            if (!controller.triggerPowerDialog()) {
                                showPowerDialog = true
                            }
                        },
                        onCollapseToStageOne = { stage = 1 }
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

            // Bottom grab handle pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 4.dp)
                    .clickable {
                        if (stage == 1) stage = 2 else onClose()
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(tokens.outline)
                )
            }
        }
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
    controller: SystemController,
    onFeedback: (String) -> Unit,
    onDismissNotification: (String) -> Unit,
    onClearAllNotifications: () -> Unit,
    onRequestNotificationAccess: () -> Unit,
    onExpandToStageTwo: () -> Unit
) {
    val tokens = PixelQsThemeTokens.current

    Column(modifier = Modifier.fillMaxSize()) {
        Spacer(modifier = Modifier.height(6.dp))
        // Compact header: Clock/Date on left, Status icons on right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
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

        // Real Notifications
        NotificationsSection(
            notifications = notifications,
            hasListenerAccess = hasListenerAccess,
            onDismiss = onDismissNotification,
            onClearAll = onClearAllNotifications,
            onGrantAccess = onRequestNotificationAccess,
            modifier = Modifier.weight(1f)
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Expand pill to Stage 2
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(tokens.surfaceCard)
                .testTag("expand_to_stage2_button")
                .clickable(onClick = onExpandToStageTwo),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = tokens.textPrimary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Expandir todos os controles (2ª puxada)",
                style = MaterialTheme.typography.labelLarge,
                color = tokens.textPrimary
            )
        }
    }
}

@Composable
private fun StageTwoContent(
    clockText: String,
    dateText: String,
    systemStatus: SystemStatus,
    canWriteSettings: Boolean,
    showEditTip: Boolean,
    controller: SystemController,
    onToggleEditTip: () -> Unit,
    onFeedback: (String) -> Unit,
    onRequestWriteSettings: () -> Unit,
    onOpenSettings: () -> Unit,
    onPowerPressed: () -> Unit,
    onCollapseToStageOne: () -> Unit
) {
    val tokens = PixelQsThemeTokens.current
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        // Large Clock & Date on left; Carrier + Signal/WiFi/Battery on right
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
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.padding(top = 10.dp)
            ) {
                StatusCluster(systemStatus = systemStatus, showCarrier = true)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Voltar às notificações",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.accentPrimary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onCollapseToStageOne)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Material 3 Expressive Thick Brightness Slider (46.dp track + 2.dp x 54.dp thumb)
        ExpressiveBrightnessSlider(
            value = systemStatus.brightness,
            onValueChange = { value ->
                controller.setBrightness(value)
            },
            canWriteSettings = canWriteSettings,
            onRequestWriteSettings = onRequestWriteSettings
        )

        Spacer(modifier = Modifier.height(18.dp))

        // 2-Page HorizontalPager with 4-column balanced Pixel Android 16 grids
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("qs_tiles_pager"),
            pageSpacing = 12.dp
        ) { page ->
            if (page == 0) {
                QuickSettingsPageOne(
                    systemStatus = systemStatus,
                    controller = controller,
                    onFeedback = onFeedback
                )
            } else {
                QuickSettingsPageTwo(
                    systemStatus = systemStatus,
                    controller = controller,
                    onFeedback = onFeedback
                )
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
                    animationSpec = spring(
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

        AnimatedVisibility(visible = showEditTip) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(tokens.surfaceCard)
                    .padding(14.dp)
            ) {
                Text(
                    text = "Modo de organização: deslize para o lado para alternar entre as 2 páginas (16 controles rápidos reais). Use a engrenagem para personalizar as 24 paletas e a altura do gesto.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f, fill = true))
        Spacer(modifier = Modifier.height(16.dp))

        // Footer bar: Edit, Settings Gear, Power
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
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
                    active = showEditTip,
                    onClick = onToggleEditTip,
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

@Composable
private fun QuickSettingsPageOne(
    systemStatus: SystemStatus,
    controller: SystemController,
    onFeedback: (String) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        // Row 1: Wi-Fi (2x1), Bluetooth (2x1)
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            ExpressiveLargeTile(
                title = "Wi-Fi",
                subtitle = systemStatus.wifiLabel,
                icon = if (systemStatus.wifiEnabled) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                active = systemStatus.wifiEnabled,
                onClick = { controller.openWifiPanel() },
                modifier = Modifier.weight(2f),
                testTag = "tile_wifi"
            )
            ExpressiveLargeTile(
                title = "Bluetooth",
                subtitle = if (systemStatus.bluetoothEnabled) "Ativado" else "Desativado",
                icon = if (systemStatus.bluetoothEnabled) Icons.Rounded.Bluetooth else Icons.Rounded.BluetoothDisabled,
                active = systemStatus.bluetoothEnabled,
                onClick = { controller.openBluetoothSettings() },
                modifier = Modifier.weight(2f),
                testTag = "tile_bluetooth"
            )
        }
        // Row 2: Lanterna (1x1), Dados Móveis (1x1), Não Perturbar (2x1)
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            ExpressiveSmallTile(
                label = "Lanterna",
                icon = if (systemStatus.flashlightEnabled) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                active = systemStatus.flashlightEnabled,
                onClick = {
                    val err = controller.toggleFlashlight()
                    if (err != null) onFeedback(err)
                },
                modifier = Modifier.weight(1f),
                testTag = "tile_flashlight"
            )
            ExpressiveSmallTile(
                label = "Dados móveis",
                icon = if (systemStatus.mobileDataEnabled) Icons.Rounded.SignalCellular4Bar else Icons.Rounded.SignalCellularOff,
                active = systemStatus.mobileDataEnabled,
                onClick = { controller.openMobileDataPanel() },
                modifier = Modifier.weight(1f),
                testTag = "tile_mobile_data"
            )
            ExpressiveLargeTile(
                title = "Não perturbe",
                subtitle = if (systemStatus.dndEnabled) "Ativado" else "Desativado",
                icon = Icons.Rounded.DoNotDisturbOn,
                active = systemStatus.dndEnabled,
                onClick = {
                    val ok = controller.toggleDnd()
                    if (!ok) onFeedback("Conceda acesso ao Não Perturbe")
                },
                modifier = Modifier.weight(2f),
                testTag = "tile_dnd"
            )
        }
        // Row 3: Modo Avião (1x1), Rotação Automática (1x1), Som/Vibração (2x1)
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            ExpressiveSmallTile(
                label = "Modo avião",
                icon = Icons.Rounded.AirplanemodeActive,
                active = systemStatus.airplaneModeEnabled,
                onClick = { controller.openAirplaneSettings() },
                modifier = Modifier.weight(1f),
                testTag = "tile_airplane"
            )
            ExpressiveSmallTile(
                label = "Rotação automática",
                icon = Icons.Rounded.ScreenRotation,
                active = systemStatus.autoRotateEnabled,
                onClick = {
                    val ok = controller.toggleAutoRotate()
                    if (!ok) onFeedback("Permita Modificar configurações")
                },
                modifier = Modifier.weight(1f),
                testTag = "tile_rotation"
            )
            ExpressiveLargeTile(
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
                },
                modifier = Modifier.weight(2f),
                testTag = "tile_ringer"
            )
        }
    }
}

@Composable
private fun QuickSettingsPageTwo(
    systemStatus: SystemStatus,
    controller: SystemController,
    onFeedback: (String) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        // Row 1: Localização (2x1), Ponto de Acesso (2x1)
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            ExpressiveLargeTile(
                title = "Localização",
                subtitle = if (systemStatus.locationEnabled) "Ativado" else "Desativado",
                icon = if (systemStatus.locationEnabled) Icons.Rounded.LocationOn else Icons.Rounded.LocationOff,
                active = systemStatus.locationEnabled,
                onClick = { controller.openLocationSettings() },
                modifier = Modifier.weight(2f),
                testTag = "tile_location"
            )
            ExpressiveLargeTile(
                title = "Roteador",
                subtitle = "Ponto de acesso",
                icon = Icons.Rounded.WifiTethering,
                active = false,
                onClick = { controller.openHotspotSettings() },
                modifier = Modifier.weight(2f),
                testTag = "tile_hotspot"
            )
        }
        // Row 2: Economia de Bateria (1x1), Captura de Tela (1x1), Cafeína (2x1)
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            ExpressiveSmallTile(
                label = "Economia de bateria",
                icon = Icons.Rounded.BatterySaver,
                active = systemStatus.batterySaverEnabled,
                onClick = { controller.openBatterySaverSettings() },
                modifier = Modifier.weight(1f),
                testTag = "tile_battery_saver"
            )
            ExpressiveSmallTile(
                label = "Captura de tela",
                icon = Icons.Rounded.Screenshot,
                active = false,
                onClick = {
                    val ok = controller.triggerScreenshot()
                    if (!ok) onFeedback("Ative Acessibilidade para capturar tela")
                },
                modifier = Modifier.weight(1f),
                testTag = "tile_screenshot"
            )
            ExpressiveLargeTile(
                title = "Cafeína",
                subtitle = if (systemStatus.caffeineEnabled) "Tela ligada" else "Desativado",
                icon = Icons.Rounded.Coffee,
                active = systemStatus.caffeineEnabled,
                onClick = {
                    val active = controller.toggleCaffeine()
                    onFeedback(if (active) "Cafeína ativa (30 min)" else "Cafeína desativada")
                },
                modifier = Modifier.weight(2f),
                testTag = "tile_caffeine"
            )
        }
        // Row 3: ADNS / DNS Privado (2x1), Inversão de Cor (1x1), Calculadora (1x1)
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            ExpressiveLargeTile(
                title = "DNS Privado",
                subtitle = "ADNS • Rede",
                icon = Icons.Rounded.Dns,
                active = false,
                onClick = { controller.openPrivateDnsSettings() },
                modifier = Modifier.weight(2f),
                testTag = "tile_private_dns"
            )
            ExpressiveSmallTile(
                label = "Inversão de cor",
                icon = Icons.Rounded.InvertColors,
                active = systemStatus.colorInversionEnabled,
                onClick = { controller.openColorInversionSettings() },
                modifier = Modifier.weight(1f),
                testTag = "tile_color_inversion"
            )
            ExpressiveSmallTile(
                label = "Calculadora",
                icon = Icons.Rounded.Calculate,
                active = false,
                onClick = {
                    if (!controller.openCalculator()) {
                        onFeedback("Calculadora não encontrada")
                    }
                },
                modifier = Modifier.weight(1f),
                testTag = "tile_calculator"
            )
        }
    }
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
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
