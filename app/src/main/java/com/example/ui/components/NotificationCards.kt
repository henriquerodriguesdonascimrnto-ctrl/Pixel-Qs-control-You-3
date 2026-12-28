package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AnimationSpeed
import com.example.data.MediaPlaybackState
import com.example.data.NotificationActionItem
import com.example.data.NotificationItem
import com.example.ui.theme.PixelQsThemeTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@Composable
fun NotificationsSection(
    notifications: List<NotificationItem>,
    mediaState: MediaPlaybackState = MediaPlaybackState(isActive = false),
    hasListenerAccess: Boolean,
    isPanelVisible: Boolean = true,
    nestedScrollConnection: NestedScrollConnection? = null,
    listState: LazyListState = rememberLazyListState(),
    onNotificationClick: (NotificationItem) -> Unit,
    onNotificationAction: (NotificationItem, NotificationActionItem) -> Unit = { _, _ -> },
    onSendInlineReply: (NotificationItem, NotificationActionItem, String) -> Unit = { _, _, _ -> },
    onDismiss: (String) -> Unit,
    onClearAll: () -> Unit,
    onOpenHistory: () -> Unit = {},
    onOpenNotificationSettings: () -> Unit = {},
    onGrantAccess: () -> Unit,
    onMediaPlayPause: () -> Unit = {},
    onMediaPrevious: () -> Unit = {},
    onMediaNext: () -> Unit = {},
    onMediaSeekTo: (Long) -> Unit = {},
    onMediaOpenOutput: () -> Unit = {},
    onMediaOpenApp: () -> Unit = {},
    onMediaDismiss: () -> Unit = {},
    archProgressProvider: () -> Float = { 1f },
    cascadeEpoch: Long = 0L,
    animationSpeed: AnimationSpeed = AnimationSpeed.STANDARD,
    modifier: Modifier = Modifier,
    headerModifier: Modifier = Modifier
) {
    val tokens = PixelQsThemeTokens.current
    val archDropPx = with(androidx.compose.ui.platform.LocalDensity.current) { 32.dp.toPx() }
    val sharedTimeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    // One-shot cascade tracking per Control Center open — NEVER re-triggers while scrolling!
    val animatedKeys = remember(cascadeEpoch) { HashSet<String>(16) }
    var cascadeActive by remember(cascadeEpoch) { mutableStateOf(cascadeEpoch > 0L) }
    LaunchedEffect(cascadeEpoch, isPanelVisible) {
        if (!isPanelVisible || animationSpeed == AnimationSpeed.DISABLED) {
            cascadeActive = false
        } else if (cascadeEpoch > 0L) {
            cascadeActive = true
            delay(if (animationSpeed == AnimationSpeed.STANDARD) 750L else 420L)
            cascadeActive = false
        }
    }
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress && cascadeActive) {
            cascadeActive = false
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Dynamic Media Player sits directly above notifications (clean translationY + alpha only)
        AnimatedVisibility(
            visible = mediaState.isActive,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(160))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .then(headerModifier)
                    .graphicsLayer {
                        val arch = archProgressProvider()
                        alpha = (arch * 1.6f).coerceIn(0f, 1f)
                        translationY = (1f - arch) * (archDropPx * 0.45f)
                    }
            ) {
                SwipeableMediaPlayerCard(
                    media = mediaState,
                    isPanelVisible = isPanelVisible,
                    onPlayPause = onMediaPlayPause,
                    onPrevious = onMediaPrevious,
                    onNext = onMediaNext,
                    onSeekTo = onMediaSeekTo,
                    onOpenOutput = onMediaOpenOutput,
                    onOpenApp = onMediaOpenApp,
                    onDismiss = onMediaDismiss
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
        }

        // Edge-to-edge borderless Android 16 QPR1 notifications sheet (rounded top corners only)
        val sheetShape = RoundedCornerShape(
            topStart = 28.dp,
            topEnd = 28.dp,
            bottomStart = 0.dp,
            bottomEnd = 0.dp
        )
        val sheetFill = if (tokens.isDark) {
            Color.White.copy(alpha = 0.06f)
        } else {
            Color.White.copy(alpha = 0.16f)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = true)
                .graphicsLayer {
                    val arch = archProgressProvider()
                    translationY = (1f - arch) * archDropPx
                    alpha = (arch * 1.5f).coerceIn(0f, 1f)
                }
                .clip(sheetShape)
                .background(sheetFill)
                .testTag("notifications_arch_sheet")
        ) {
            // Top rounded arch handle zone so dragging up/down on the top lip always moves the panel
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .then(headerModifier)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = true)
                    .padding(start = 12.dp, end = 12.dp, bottom = 0.dp)
            ) {
                when {
                    !hasListenerAccess -> {
                        Box(modifier = Modifier.fillMaxSize().then(headerModifier)) {
                            SolidEmptyNotificationCard(
                                icon = Icons.Rounded.NotificationsOff,
                                title = stringResource(R.string.notif_access_off_title),
                                subtitle = stringResource(R.string.notif_access_off_desc),
                                actionLabel = stringResource(R.string.notif_grant_button),
                                onAction = onGrantAccess
                            )
                        }
                    }
                    notifications.isEmpty() && !mediaState.isActive -> {
                        Box(modifier = Modifier.fillMaxSize().then(headerModifier)) {
                            SolidEmptyNotificationCard(
                                icon = Icons.Rounded.Notifications,
                                title = stringResource(R.string.notif_empty_title),
                                subtitle = stringResource(R.string.notif_empty_desc),
                                actionLabel = null,
                                onAction = null
                            )
                        }
                    }
                    notifications.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize().then(headerModifier))
                    }
                    else -> {
                        LazyColumn(
                            state = listState,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .let { mod ->
                                    if (nestedScrollConnection != null) mod.nestedScroll(nestedScrollConnection)
                                    else mod
                                }
                        ) {
                        itemsIndexed(
                            items = notifications,
                            key = { _, item -> item.key },
                            contentType = { _, _ -> "notification_card" }
                        ) { index, item ->
                            val shouldCascade = cascadeActive &&
                                index < 8 &&
                                isPanelVisible &&
                                animationSpeed != AnimationSpeed.DISABLED &&
                                animatedKeys.add(item.key)

                            val entryScale = remember(cascadeEpoch, item.key) {
                                Animatable(if (shouldCascade) 0.94f else 1f)
                            }
                            val entryAlpha = remember(cascadeEpoch, item.key) {
                                Animatable(if (shouldCascade) 0f else 1f)
                            }

                            LaunchedEffect(cascadeEpoch, item.key) {
                                if (shouldCascade) {
                                    val staggerStepMs = if (animationSpeed == AnimationSpeed.STANDARD) 58L else 32L
                                    val alphaMs = if (animationSpeed == AnimationSpeed.STANDARD) 180 else 110
                                    val zoomPeakMs = if (animationSpeed == AnimationSpeed.STANDARD) 140 else 85
                                    delay(index * staggerStepMs)
                                    val aJob = launch {
                                        entryAlpha.animateTo(
                                            targetValue = 1f,
                                            animationSpec = tween(durationMillis = alphaMs, easing = FastOutSlowInEasing)
                                        )
                                    }
                                    val sJob = launch {
                                        entryScale.animateTo(
                                            targetValue = 1.022f,
                                            animationSpec = tween(durationMillis = zoomPeakMs, easing = FastOutSlowInEasing)
                                        )
                                        entryScale.animateTo(
                                            targetValue = 1f,
                                            animationSpec = spring(
                                                dampingRatio = 0.72f,
                                                stiffness = 440f,
                                                visibilityThreshold = 0.001f
                                            )
                                        )
                                        entryScale.snapTo(1f)
                                    }
                                    aJob.join()
                                    sJob.join()
                                }
                            }

                            Box(
                                modifier = Modifier.graphicsLayer {
                                    val s = entryScale.value
                                    scaleX = s
                                    scaleY = s
                                    alpha = entryAlpha.value
                                }
                            ) {
                                SwipeableNotificationCard(
                                    item = item,
                                    timeFormatter = sharedTimeFormatter,
                                    onClick = { onNotificationClick(item) },
                                    onAction = { action -> onNotificationAction(item, action) },
                                    onSendReply = { action, text -> onSendInlineReply(item, action, text) },
                                    onDismiss = { onDismiss(item.key) }
                                )
                            }
                        }

                        // Compact QPR1 bottom footer: [History pill]  [ Clear all wide pill ]  [Settings pill]
                        item(key = "notif_bottom_actions", contentType = "notification_footer") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp, bottom = 18.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 48.dp, height = 48.dp)
                                        .testTag("notif_history_button")
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = ripple(bounded = false, radius = 24.dp),
                                            role = Role.Button,
                                            onClick = onOpenHistory
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 44.dp, height = 34.dp)
                                            .clip(CircleShape)
                                            .background(tokens.overlayTileInactive),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.History,
                                            contentDescription = stringResource(R.string.notif_history_cd),
                                            tint = tokens.overlayOnTileInactive,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                val clearableCount = remember(notifications) {
                                    notifications.count { it.isClearable }
                                }
                                if (clearableCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("clear_all_notifications_button")
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = ripple(bounded = false, radius = 32.dp),
                                                role = Role.Button,
                                                onClick = onClearAll
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(34.dp)
                                                .clip(CircleShape)
                                                .background(tokens.overlayTileInactive),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = stringResource(R.string.notif_clear_all),
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = tokens.overlayOnTileInactive,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }

                                Box(
                                    modifier = Modifier
                                        .size(width = 48.dp, height = 48.dp)
                                        .testTag("notif_settings_button")
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = ripple(bounded = false, radius = 24.dp),
                                            role = Role.Button,
                                            onClick = onOpenNotificationSettings
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 44.dp, height = 34.dp)
                                            .clip(CircleShape)
                                            .background(tokens.overlayTileInactive),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Settings,
                                            contentDescription = stringResource(R.string.notif_settings_cd),
                                            tint = tokens.overlayOnTileInactive,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SolidEmptyNotificationCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String?,
    onAction: (() -> Unit)?
) {
    val tokens = PixelQsThemeTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(tokens.overlayTileInactive)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(tokens.tileActive),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tokens.onTileActive,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = tokens.overlayOnTileInactive
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.overlayOnTileInactive.copy(alpha = 0.72f)
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.tileActive,
                    contentColor = tokens.onTileActive
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("grant_notification_access_button")
            ) {
                Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SwipeableNotificationCard(
    item: NotificationItem,
    timeFormatter: SimpleDateFormat,
    onClick: () -> Unit,
    onAction: (NotificationActionItem) -> Unit,
    onSendReply: (NotificationActionItem, String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = PixelQsThemeTokens.current
    var expanded by remember(item.key) { mutableStateOf(false) }
    var activeReplyAction by remember(item.key) { mutableStateOf<NotificationActionItem?>(null) }
    var replyText by remember(item.key) { mutableStateOf("") }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (item.isClearable && (
                    value == SwipeToDismissBoxValue.StartToEnd ||
                        value == SwipeToDismissBoxValue.EndToStart
                    )
            ) {
                onDismiss()
                true
            } else {
                false
            }
        }
    )

    val diffMin = remember(item.postTime) {
        ((System.currentTimeMillis() - item.postTime) / 60_000L).coerceAtLeast(0)
    }
    val formattedTime = when {
        diffMin < 1 -> stringResource(R.string.notif_now)
        diffMin < 60 -> stringResource(R.string.notif_min_fmt, diffMin.toInt())
        else -> remember(item.postTime, timeFormatter) {
            timeFormatter.format(Date(item.postTime))
        }
    }
    val cachedIconBitmap = remember(item.key, item.icon) {
        item.icon?.asImageBitmap()
    }

    // Clean transparent background on swipe — NO red/pink background, NO trash icon
    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = item.isClearable,
        enableDismissFromEndToStart = item.isClearable,
        backgroundContent = {
            Box(modifier = Modifier.background(Color.Transparent))
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                // Read swipe offset strictly inside Draw phase (graphicsLayer) to avoid recomposition during scroll/swipe
                .graphicsLayer {
                    val offset = runCatching { dismissState.requireOffset() }.getOrDefault(0f)
                    alpha = (1f - (abs(offset) / 480f)).coerceIn(0.18f, 1f)
                }
                .clip(RoundedCornerShape(24.dp))
                .background(tokens.overlayTileInactive)
                .testTag("notification_card_${item.packageName}")
                .clickable(
                    role = Role.Button,
                    onClick = onClick
                )
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                if (cachedIconBitmap != null) {
                    Image(
                        bitmap = cachedIconBitmap,
                        contentDescription = item.appName,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.tileActive),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Notifications,
                            contentDescription = item.appName,
                            tint = tokens.onTileActive,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.appName,
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.overlayOnTileInactive.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Text(
                            text = " • $formattedTime",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.overlayOnTileInactive.copy(alpha = 0.60f),
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.overlayOnTileInactive,
                        maxLines = if (expanded) 4 else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.text.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = item.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.overlayOnTileInactive.copy(alpha = 0.78f),
                            maxLines = if (expanded) 10 else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Lightweight expand/collapse (^ / v) pill with Material ripple (no per-card animation coroutine)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("notif_expand_button_${item.packageName}")
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = false, radius = 22.dp),
                            role = Role.Button,
                            onClick = {
                                expanded = !expanded
                                if (!expanded) activeReplyAction = null
                            }
                        ),
                    contentAlignment = Alignment.TopEnd
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(width = 34.dp, height = 22.dp)
                            .clip(CircleShape)
                            .background(tokens.overlayOnTileInactive.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = stringResource(
                                if (expanded) R.string.notif_collapse_cd else R.string.notif_expand_cd
                            ),
                            tint = tokens.overlayOnTileInactive,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Expanded Native Actions (styled in Material You primary!) & Inline RemoteInput Reply
            AnimatedVisibility(visible = expanded && item.actions.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 50.dp, top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item.actions.forEach { action ->
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 38.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(tokens.accentPrimary)
                                    .testTag("notif_action_${item.packageName}_${action.index}")
                                    .clickable {
                                        if (action.isReply) {
                                            activeReplyAction = if (activeReplyAction?.index == action.index) null else action
                                        } else {
                                            onAction(action)
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = action.title,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = tokens.onAccentPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Inline RemoteInput reply box
                    activeReplyAction?.let { replyAction ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = replyText,
                                onValueChange = { replyText = it },
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.notif_reply_placeholder),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(22.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = tokens.accentPrimary,
                                    unfocusedBorderColor = tokens.overlayOnTileInactive.copy(alpha = 0.25f),
                                    focusedTextColor = tokens.overlayOnTileInactive,
                                    unfocusedTextColor = tokens.overlayOnTileInactive
                                ),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(
                                    onSend = {
                                        if (replyText.isNotBlank()) {
                                            onSendReply(replyAction, replyText.trim())
                                            replyText = ""
                                            activeReplyAction = null
                                        }
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("notif_reply_input")
                            )
                            IconButton(
                                onClick = {
                                    if (replyText.isNotBlank()) {
                                        onSendReply(replyAction, replyText.trim())
                                        replyText = ""
                                        activeReplyAction = null
                                    }
                                },
                                modifier = Modifier.testTag("notif_reply_send_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(tokens.accentPrimary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = stringResource(R.string.notif_send_reply_cd),
                                        tint = tokens.onAccentPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
