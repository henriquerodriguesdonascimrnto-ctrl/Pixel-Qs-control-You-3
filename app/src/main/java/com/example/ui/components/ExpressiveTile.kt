package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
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
import com.example.system.ThirdPartyQsTile
import com.example.ui.theme.PixelQsThemeTokens

private val FastColorTween = tween<androidx.compose.ui.graphics.Color>(durationMillis = 160, easing = FastOutSlowInEasing)
private val PressSpring = spring<Float>(dampingRatio = 0.75f, stiffness = 500f)
private val ReleaseOvershootSpring = spring<Float>(dampingRatio = 0.52f, stiffness = 360f)
private val ShapeMorphSpring = spring<Dp>(dampingRatio = 0.62f, stiffness = 380f)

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
    iconRotationDegrees: Float? = null,
    onLongClick: (() -> Unit)? = null,
    onPressChanged: (Boolean) -> Unit = {},
    testTag: String = "qs_tile_large"
) {
    val tokens = PixelQsThemeTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val stateLabel = stringResource(if (active) R.string.state_on else R.string.state_off)
    val editCd = stringResource(R.string.cd_edit_tiles)

    LaunchedEffect(isPressed) {
        onPressChanged(isPressed)
    }
    DisposableEffect(Unit) {
        onDispose { onPressChanged(false) }
    }

    val activeCorner = (height * 0.34f).coerceIn(16.dp, 26.dp)
    val inactiveCorner = (height / 2f).coerceAtLeast(24.dp)
    val cornerRadius by animateDpAsState(
        targetValue = if (active) activeCorner else inactiveCorner,
        animationSpec = ShapeMorphSpring,
        label = "tile_shape_large"
    )
    val iconSize = (height * 0.34f).coerceIn(20.dp, 26.dp)
    val horizPad = (height * 0.22f).coerceIn(12.dp, 18.dp)

    val containerColor by animateColorAsState(
        targetValue = if (active) tokens.tileActive.copy(alpha = 1f)
        else tokens.overlayTileInactive.copy(alpha = 0.55f),
        animationSpec = FastColorTween,
        label = "tile_bg_large"
    )

    val contentColor by animateColorAsState(
        targetValue = if (active) tokens.onTileActive else tokens.overlayOnTileInactive,
        animationSpec = FastColorTween,
        label = "tile_fg_large"
    )

    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .height(height)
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
            .padding(horizontal = horizPad),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (iconRotationDegrees != null) {
                val animatedIconRotation by animateFloatAsState(
                    targetValue = iconRotationDegrees,
                    animationSpec = spring(dampingRatio = 0.66f, stiffness = 340f),
                    label = "tile_icon_rot_large"
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier
                        .size(iconSize)
                        .graphicsLayer { rotationZ = animatedIconRotation }
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(iconSize)
                )
            }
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
                    color = contentColor.copy(alpha = if (active) 0.90f else 0.72f),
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
    iconRotationDegrees: Float? = null,
    onLongClick: (() -> Unit)? = null,
    onPressChanged: (Boolean) -> Unit = {},
    testTag: String = "qs_tile_small"
) {
    val tokens = PixelQsThemeTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val stateLabel = stringResource(if (active) R.string.state_on else R.string.state_off)
    val editCd = stringResource(R.string.cd_edit_tiles)

    LaunchedEffect(isPressed) {
        onPressChanged(isPressed)
    }
    DisposableEffect(Unit) {
        onDispose { onPressChanged(false) }
    }

    val activeCorner = (height * 0.28f).coerceIn(14.dp, 22.dp)
    val inactiveCorner = (height / 2f).coerceAtLeast(24.dp)
    val cornerRadius by animateDpAsState(
        targetValue = if (active) activeCorner else inactiveCorner,
        animationSpec = ShapeMorphSpring,
        label = "tile_shape_small"
    )
    val iconSize = (height * 0.36f).coerceIn(20.dp, 28.dp)

    val containerColor by animateColorAsState(
        targetValue = if (active) tokens.tileActive.copy(alpha = 1f)
        else tokens.overlayTileInactive.copy(alpha = 0.55f),
        animationSpec = FastColorTween,
        label = "tile_bg_small"
    )

    val contentColor by animateColorAsState(
        targetValue = if (active) tokens.onTileActive else tokens.overlayOnTileInactive,
        animationSpec = FastColorTween,
        label = "tile_fg_small"
    )

    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .height(height)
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
        if (iconRotationDegrees != null) {
            val animatedIconRotation by animateFloatAsState(
                targetValue = iconRotationDegrees,
                animationSpec = spring(dampingRatio = 0.66f, stiffness = 340f),
                label = "tile_icon_rot_small"
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier
                    .size(iconSize)
                    .graphicsLayer { rotationZ = animatedIconRotation }
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(iconSize)
            )
        }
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
    height: Dp = 54.dp,
    onLongClick: (() -> Unit)? = null,
    testTag: String = "qs_compact_pill"
) {
    val tokens = PixelQsThemeTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val stateLabel = stringResource(if (active) R.string.state_on else R.string.state_off)

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = if (isPressed) PressSpring else ReleaseOvershootSpring,
        label = "pill_bounce"
    )

    val activeCorner = (height * 0.34f).coerceIn(15.dp, 24.dp)
    val inactiveCorner = (height / 2f).coerceAtLeast(24.dp)
    val cornerRadius by animateDpAsState(
        targetValue = if (active) activeCorner else inactiveCorner,
        animationSpec = ShapeMorphSpring,
        label = "pill_shape"
    )
    val innerCircleSize = (height * 0.54f).coerceIn(26.dp, 36.dp)
    val innerIconSize = (height * 0.32f).coerceIn(15.dp, 22.dp)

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
            .height(height)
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
                    .size(innerCircleSize)
                    .clip(CircleShape)
                    .background(if (active) tokens.onTileActive else tokens.surfaceCard),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (active) tokens.tileActive else tokens.onTileInactive,
                    modifier = Modifier.size(innerIconSize)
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

/**
 * Compact 1-column tile displaying a discovered third-party app's Quick Settings TileService icon.
 * Tapping launches the owning app and auto-closes the Control Center (or unpins in edit mode).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ThirdPartyQsTileItem(
    tile: ThirdPartyQsTile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 64.dp,
    editMode: Boolean = false,
    onPressChanged: (Boolean) -> Unit = {},
    testTag: String = "qs_tile_third_party"
) {
    val tokens = PixelQsThemeTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val cornerRadius = (height / 2f).coerceAtLeast(24.dp)
    val iconSize = (height * 0.38f).coerceIn(22.dp, 28.dp)
    val shape = RoundedCornerShape(cornerRadius)
    val containerColor = tokens.overlayTileInactive.copy(alpha = 0.55f)
    val contentColor = tokens.overlayOnTileInactive

    val imageBitmap = remember(tile.componentKey, tile.icon) {
        tile.icon?.asImageBitmap()
    }

    LaunchedEffect(isPressed) {
        onPressChanged(isPressed)
    }
    DisposableEffect(Unit) {
        onDispose { onPressChanged(false) }
    }

    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(containerColor)
            .then(
                if (editMode) Modifier.border(2.dp, tokens.accentPrimary, shape)
                else Modifier
            )
            .testTag(testTag)
            .semantics { contentDescription = tile.label }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        if (imageBitmap != null) {
            Image(
                bitmap = imageBitmap,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                colorFilter = if (tile.isServiceIcon) ColorFilter.tint(contentColor) else null,
                modifier = Modifier.size(iconSize)
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(iconSize)
            )
        }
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
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.edit_remove),
                    tint = tokens.onAccentPrimary,
                    modifier = Modifier.size(10.dp)
                )
            }
        }
    }
}
