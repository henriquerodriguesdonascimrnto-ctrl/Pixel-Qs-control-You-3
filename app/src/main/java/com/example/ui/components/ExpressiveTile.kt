package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.PixelQsThemeTokens

private val FastExpressiveTween = tween<Float>(durationMillis = 160, easing = FastOutSlowInEasing)
private val FastDpTween = tween<Dp>(durationMillis = 200, easing = FastOutSlowInEasing)
private val FastColorTween = tween<androidx.compose.ui.graphics.Color>(durationMillis = 200, easing = FastOutSlowInEasing)

/**
 * Large 2-column Material 3 Expressive tile (icon + title + subtitle).
 * Lightweight 200ms GPU-friendly transitions with 0.dp shadow elevation.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExpressiveLargeTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 64.dp,
    editMode: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    testTag: String = "qs_tile_large"
) {
    val tokens = PixelQsThemeTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val stateLabel = stringResource(if (active) R.string.state_on else R.string.state_off)
    val editCd = stringResource(R.string.cd_edit_tiles)

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = FastExpressiveTween,
        label = "tile_bounce_large"
    )

    val cornerRadius by animateDpAsState(
        targetValue = if (active) 22.dp else (height / 2f),
        animationSpec = FastDpTween,
        label = "tile_shape_large"
    )

    val containerColor by animateColorAsState(
        targetValue = if (active) tokens.tileActive else tokens.tileInactive,
        animationSpec = FastColorTween,
        label = "tile_bg_large"
    )

    val contentColor by animateColorAsState(
        targetValue = if (active) tokens.onTileActive else tokens.onTileInactive,
        animationSpec = FastColorTween,
        label = "tile_fg_large"
    )

    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(containerColor)
            .then(
                if (editMode) Modifier.border(2.dp, tokens.accentPrimary, shape)
                else Modifier
            )
            .testTag(testTag)
            .semantics {
                contentDescription = "$title, $stateLabel, $subtitle"
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (editMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(tokens.accentPrimary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = editCd,
                    tint = tokens.onAccentPrimary,
                    modifier = Modifier.size(11.dp)
                )
            }
        }
    }
}

/**
 * Small 1-column horizontal tile in 4-column grid.
 * Inactive = horizontal oval pill; Active = RoundedCornerShape(18.dp).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExpressiveSmallTile(
    label: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 64.dp,
    editMode: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    testTag: String = "qs_tile_small"
) {
    val tokens = PixelQsThemeTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val stateLabel = stringResource(if (active) R.string.state_on else R.string.state_off)
    val editCd = stringResource(R.string.cd_edit_tiles)

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = FastExpressiveTween,
        label = "tile_bounce_small"
    )

    val cornerRadius by animateDpAsState(
        targetValue = if (active) 18.dp else (height / 2f),
        animationSpec = FastDpTween,
        label = "tile_shape_small"
    )

    val containerColor by animateColorAsState(
        targetValue = if (active) tokens.tileActive else tokens.tileInactive,
        animationSpec = FastColorTween,
        label = "tile_bg_small"
    )

    val contentColor by animateColorAsState(
        targetValue = if (active) tokens.onTileActive else tokens.onTileInactive,
        animationSpec = FastColorTween,
        label = "tile_fg_small"
    )

    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(containerColor)
            .then(
                if (editMode) Modifier.border(2.dp, tokens.accentPrimary, shape)
                else Modifier
            )
            .testTag(testTag)
            .semantics {
                contentDescription = "$label, $stateLabel"
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(24.dp)
        )
        if (editMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(tokens.accentPrimary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = editCd,
                    tint = tokens.onAccentPrimary,
                    modifier = Modifier.size(10.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExpressiveCompactPill(
    label: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    testTag: String = "qs_compact_pill"
) {
    val tokens = PixelQsThemeTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val stateLabel = stringResource(if (active) R.string.state_on else R.string.state_off)

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = FastExpressiveTween,
        label = "pill_bounce"
    )

    val cornerRadius by animateDpAsState(
        targetValue = if (active) 20.dp else 28.dp,
        animationSpec = FastDpTween,
        label = "pill_shape"
    )

    val containerColor by animateColorAsState(
        targetValue = if (active) tokens.tileActive else tokens.tileInactive,
        animationSpec = FastColorTween,
        label = "pill_bg"
    )

    val contentColor by animateColorAsState(
        targetValue = if (active) tokens.onTileActive else tokens.onTileInactive,
        animationSpec = FastColorTween,
        label = "pill_fg"
    )

    Box(
        modifier = modifier
            .height(54.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(cornerRadius))
            .background(containerColor)
            .testTag(testTag)
            .semantics {
                contentDescription = "$label, $stateLabel"
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(if (active) tokens.onTileActive else tokens.surfaceCard),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (active) tokens.tileActive else tokens.onTileInactive,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
