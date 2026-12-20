package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.TileId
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
        if (usedCols + span > 4 && currentRow.isNotEmpty()) {
            rows.add(currentRow)
            currentRow = mutableListOf()
            usedCols = 0
        }
        currentRow.add(item)
        usedCols += span
        if (usedCols == 4) {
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

@Composable
fun TileQuickEditDialog(
    placement: TilePlacement,
    canMoveBack: Boolean,
    canMoveForward: Boolean,
    onToggleSize: () -> Unit,
    onMoveBack: () -> Unit,
    onMoveForward: () -> Unit,
    onMoveOtherPage: () -> Unit,
    onHide: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = PixelQsThemeTokens.current
    val otherPage = if (placement.page == 0) 2 else 1

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.surfaceCard,
        titleContentColor = tokens.textPrimary,
        textContentColor = tokens.textSecondary,
        title = {
            Text(
                text = "Editar: ${placement.id.defaultTitle}",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                EditActionRow(
                    icon = Icons.Rounded.AspectRatio,
                    title = "Alternar Tamanho",
                    subtitle = if (placement.isLarge)
                        "Atual: Grande (2 colunas) → Pequeno (1 coluna)"
                    else
                        "Atual: Pequeno (1 coluna) → Grande (2 colunas)",
                    onClick = {
                        onToggleSize()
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
                        label = "Antes",
                        enabled = canMoveBack,
                        onClick = onMoveBack,
                        modifier = Modifier.weight(1f),
                        testTag = "edit_move_back_button"
                    )
                    CompactMoveChip(
                        icon = Icons.AutoMirrored.Rounded.ArrowForward,
                        label = "Depois",
                        enabled = canMoveForward,
                        onClick = onMoveForward,
                        modifier = Modifier.weight(1f),
                        testTag = "edit_move_forward_button"
                    )
                }

                EditActionRow(
                    icon = Icons.Rounded.SwapHoriz,
                    title = "Mover para Página $otherPage",
                    subtitle = "Transfere este atalho entre a Página 1 e a Página 2",
                    onClick = {
                        onMoveOtherPage()
                        onDismiss()
                    },
                    testTag = "edit_switch_page_button"
                )

                EditActionRow(
                    icon = Icons.Rounded.VisibilityOff,
                    title = "Ocultar bloco",
                    subtitle = "Envia para a gaveta inferior (pode readicionar depois)",
                    onClick = {
                        onHide()
                        onDismiss()
                    },
                    isDanger = true,
                    testTag = "edit_hide_tile_button"
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Fechar", color = tokens.accentPrimary)
            }
        }
    )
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
    modifier: Modifier = Modifier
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
            text = "Modo de Edição • Toque em qualquer bloco para editar",
            style = MaterialTheme.typography.labelLarge,
            color = tokens.textPrimary
        )

        if (hiddenTiles.isNotEmpty()) {
            Text(
                text = "Blocos disponíveis (toque p/ adicionar na Página ${activePage + 1}):",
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
                            .clickable { onAddTile(hidden.id) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Adicionar",
                            tint = tokens.onTileInactive,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = hidden.id.defaultTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = tokens.onTileInactive
                        )
                    }
                }
            }
        } else {
            Text(
                text = "Todos os 16 blocos estão visíveis na grade.",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TextButton(
                onClick = onResetLayout,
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
                Text("Restaurar", color = tokens.textSecondary)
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
                Text("Concluir")
            }
        }
    }
}
