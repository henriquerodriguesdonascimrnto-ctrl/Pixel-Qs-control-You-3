package com.example.ui.components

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.example.system.ThirdPartyQsTile
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.TileId
import com.example.data.TileLayoutDefaults
import com.example.data.TilePlacement
import com.example.ui.theme.PixelQsThemeTokens

/**
 * Packs a page's visible tiles cleanly into 4-column rows (small = 1 col, large = 2 cols).
 */
fun packTilesIntoRows(items: List<TilePlacement>): List<List<TilePlacement>> {
    val rows = mutableListOf<List<TilePlacement>>()
    var currentRow = mutableListOf<TilePlacement>()
    var usedCols = 0

    for (item in items.sortedBy { it.order }) {
        val span = if (item.isLarge) 2 else 1
        if (usedCols + span > TileLayoutDefaults.COLS_PER_ROW && currentRow.isNotEmpty()) {
            rows.add(currentRow)
            currentRow = mutableListOf()
            usedCols = 0
        }
        currentRow.add(item)
        usedCols += span
        if (usedCols == TileLayoutDefaults.COLS_PER_ROW) {
            rows.add(currentRow)
            currentRow = mutableListOf()
            usedCols = 0
        }
    }
    if (currentRow.isNotEmpty()) {
        rows.add(currentRow)
    }
    return rows
}

/**
 * Embedded in-tree overlay card for editing a tile WITHOUT creating a new Android Window.
 * Eliminates WindowManager$BadTokenException crashes when running inside TYPE_APPLICATION_OVERLAY Service.
 */
@Composable
fun TileQuickEditOverlayCard(
    placement: TilePlacement,
    canMoveBack: Boolean,
    canMoveForward: Boolean,
    onToggleSize: () -> Unit,
    onMoveBack: () -> Unit,
    onMoveForward: () -> Unit,
    onMoveOtherPage: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = PixelQsThemeTokens.current
    val otherPage = if (placement.page == 0) 2 else 1
    val dismissInteraction = remember { MutableInteractionSource() }
    val tileTitle = stringResource(placement.id.titleRes)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.panelBackground)
            .clickable(
                interactionSource = dismissInteraction,
                indication = null,
                onClick = onDismiss
            )
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = tokens.surfaceCard,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { /* consume tap inside card */ }
                )
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.edit_title_fmt, tileTitle),
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.textPrimary
                )

                EditActionRow(
                    icon = Icons.Rounded.AspectRatio,
                    title = stringResource(R.string.edit_toggle_size),
                    subtitle = stringResource(
                        if (placement.isLarge) R.string.edit_size_to_small
                        else R.string.edit_size_to_large
                    ),
                    onClick = {
                        runCatching { onToggleSize() }
                        onDismiss()
                    },
                    testTag = "edit_toggle_size_button"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactMoveChip(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        label = stringResource(R.string.edit_left),
                        enabled = canMoveBack,
                        onClick = { runCatching { onMoveBack() } },
                        modifier = Modifier.weight(1f),
                        testTag = "edit_move_back_button"
                    )
                    CompactMoveChip(
                        icon = Icons.AutoMirrored.Rounded.ArrowForward,
                        label = stringResource(R.string.edit_right),
                        enabled = canMoveForward,
                        onClick = { runCatching { onMoveForward() } },
                        modifier = Modifier.weight(1f),
                        testTag = "edit_move_forward_button"
                    )
                }

                EditActionRow(
                    icon = Icons.Rounded.SwapHoriz,
                    title = stringResource(R.string.edit_move_page_fmt, otherPage),
                    subtitle = stringResource(R.string.edit_move_page_desc),
                    onClick = {
                        runCatching { onMoveOtherPage() }
                        onDismiss()
                    },
                    testTag = "edit_switch_page_button"
                )

                EditActionRow(
                    icon = Icons.Rounded.VisibilityOff,
                    title = stringResource(R.string.edit_remove),
                    subtitle = stringResource(R.string.edit_remove_desc),
                    onClick = {
                        runCatching { onRemove() }
                        onDismiss()
                    },
                    isDanger = true,
                    testTag = "edit_hide_tile_button"
                )

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.tileInactive,
                        contentColor = tokens.onTileInactive
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("edit_close_options_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.edit_close_options))
                }
            }
        }
    }
}

/**
 * Embedded in-tree Power Action card (also replaces AlertDialog so Service overlay never crashes).
 */
@Composable
fun PowerActionOverlayCard(
    onOpenAccessibility: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = PixelQsThemeTokens.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.panelBackground)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = tokens.surfaceCard,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { /* consume tap */ }
                )
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.power_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.textPrimary
                )
                Text(
                    text = stringResource(R.string.power_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(R.string.action_close), color = tokens.textSecondary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onDismiss()
                            runCatching { onOpenAccessibility() }
                        },
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.accentPrimary,
                            contentColor = tokens.onAccentPrimary
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(R.string.power_enable_access))
                    }
                }
            }
        }
    }
}

@Composable
private fun EditActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    isDanger: Boolean = false,
    testTag: String
) {
    val tokens = PixelQsThemeTokens.current
    val bg = if (isDanger) tokens.dangerContainer else tokens.surfaceCardElevated
    val fg = if (isDanger) tokens.onDangerContainer else tokens.textPrimary
    val subFg = if (isDanger) tokens.onDangerContainer else tokens.textSecondary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .testTag(testTag)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = fg
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = subFg
            )
        }
    }
}

@Composable
private fun CompactMoveChip(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    val tokens = PixelQsThemeTokens.current
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (enabled) tokens.tileActive else tokens.tileInactive)
            .testTag(testTag)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) tokens.onTileActive else tokens.textSecondary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) tokens.onTileActive else tokens.textSecondary
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HiddenTilesDrawer(
    hiddenTiles: List<TilePlacement>,
    activePage: Int,
    onAddTile: (TileId) -> Unit,
    onResetLayout: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    discoveredThirdPartyTiles: List<ThirdPartyQsTile> = emptyList(),
    pinnedThirdPartyKeys: Set<String> = emptySet(),
    onToggleThirdPartyTile: (String) -> Unit = {}
) {
    val tokens = PixelQsThemeTokens.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(tokens.surfaceCard)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stringResource(R.string.edit_banner),
            style = MaterialTheme.typography.labelLarge,
            color = tokens.textPrimary
        )

        if (hiddenTiles.isNotEmpty()) {
            Text(
                text = stringResource(R.string.edit_available_fmt, activePage + 1),
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textSecondary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                hiddenTiles.forEach { hidden ->
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(tokens.tileInactive)
                            .testTag("add_hidden_tile_${hidden.id.name.lowercase()}")
                            .clickable { runCatching { onAddTile(hidden.id) } }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = tokens.onTileInactive,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(hidden.id.titleRes),
                            style = MaterialTheme.typography.labelLarge,
                            color = tokens.onTileInactive
                        )
                    }
                }
            }
        } else {
            Text(
                text = stringResource(R.string.edit_all_visible),
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary
            )
        }

        // Third-party Quick Settings tiles discovered via android.service.quicksettings.action.QS_TILE
        Text(
            text = stringResource(R.string.edit_third_party_tiles),
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textSecondary
        )
        if (discoveredThirdPartyTiles.isEmpty()) {
            Text(
                text = stringResource(R.string.edit_third_party_empty),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary.copy(alpha = 0.8f)
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                discoveredThirdPartyTiles.take(18).forEach { appTile ->
                    val isPinned = appTile.componentKey in pinnedThirdPartyKeys
                    val chipBg = if (isPinned) tokens.tileActive else tokens.tileInactive
                    val chipFg = if (isPinned) tokens.onTileActive else tokens.onTileInactive
                    val bmp = androidx.compose.runtime.remember(appTile.componentKey, appTile.icon) {
                        appTile.icon?.asImageBitmap()
                    }
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(chipBg)
                            .testTag("toggle_third_party_${appTile.packageName}")
                            .clickable { runCatching { onToggleThirdPartyTile(appTile.componentKey) } }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (bmp != null) {
                            Image(
                                bitmap = bmp,
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                colorFilter = if (appTile.isServiceIcon) ColorFilter.tint(chipFg) else null,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Apps,
                                contentDescription = null,
                                tint = chipFg,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = appTile.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = chipFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isPinned) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = chipFg,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TextButton(
                onClick = { runCatching { onResetLayout() } },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("edit_reset_layout_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    tint = tokens.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.edit_restore), color = tokens.textSecondary)
            }
            Spacer(modifier = Modifier.weight(1f))
            Button(
                onClick = onDone,
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.accentPrimary,
                    contentColor = tokens.onAccentPrimary
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("edit_done_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.edit_done))
            }
        }
    }
}
