package com.maywr.app.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maywr.app.R
import com.maywr.app.domain.model.Layer
import com.maywr.app.ui.components.MaywrIconButton
import com.maywr.app.ui.components.MaywrPanel

/**
 * Панель слоёв: список сверху вниз (верхний слой — первым), видимость, блокировка,
 * а также действия над выделенным слоем: поднять, опустить, удалить.
 *
 * @param layers слои документа в порядке отрисовки (от нижнего к верхнему)
 */
@Composable
fun LayersPanel(
    layers: List<Layer>,
    selectedLayerId: String?,
    onSelect: (String) -> Unit,
    onToggleVisibility: (String) -> Unit,
    onToggleLock: (String) -> Unit,
    onMoveUp: (String) -> Unit,
    onMoveDown: (String) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedIndex = layers.indexOfFirst { it.id == selectedLayerId }

    MaywrPanel(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(12.dp)
    ) {
        Text(
            text = stringResource(R.string.layers_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )

        if (layers.isEmpty()) {
            Text(
                text = stringResource(R.string.layers_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
            )
            return@MaywrPanel
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 220.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // В списке верхний слой показывается первым
            items(items = layers.asReversed(), key = { it.id }) { layer ->
                LayerRow(
                    layer = layer,
                    selected = layer.id == selectedLayerId,
                    onSelect = { onSelect(layer.id) },
                    onToggleVisibility = { onToggleVisibility(layer.id) },
                    onToggleLock = { onToggleLock(layer.id) }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MaywrIconButton(
                onClick = { selectedLayerId?.let(onMoveUp) },
                enabled = selectedIndex in 0 until layers.lastIndex
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = stringResource(R.string.layer_move_up_cd)
                )
            }
            MaywrIconButton(
                onClick = { selectedLayerId?.let(onMoveDown) },
                enabled = selectedIndex > 0
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.layer_move_down_cd)
                )
            }
            MaywrIconButton(
                onClick = { selectedLayerId?.let(onDelete) },
                enabled = selectedIndex >= 0,
                destructive = true
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.layer_delete_cd)
                )
            }
        }
    }
}

@Composable
private fun LayerRow(
    layer: Layer,
    selected: Boolean,
    onSelect: () -> Unit,
    onToggleVisibility: () -> Unit,
    onToggleLock: () -> Unit
) {
    val rowShape = RoundedCornerShape(14.dp)
    val rowBackground = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
    } else {
        Color.Transparent
    }
    val titleColor = if (layer.visible) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .background(rowBackground),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MaywrIconButton(onClick = onToggleVisibility) {
            Icon(
                imageVector = if (layer.visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                contentDescription = stringResource(
                    if (layer.visible) R.string.layer_hide_cd else R.string.layer_show_cd
                )
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .clickable(role = Role.Button, onClick = onSelect)
                .padding(vertical = 8.dp)
        ) {
            Text(
                text = layer.name,
                style = MaterialTheme.typography.labelLarge,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = layerTypeTitle(layer.type),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        MaywrIconButton(onClick = onToggleLock) {
            Icon(
                imageVector = if (layer.locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                contentDescription = stringResource(
                    if (layer.locked) R.string.layer_unlock_cd else R.string.layer_lock_cd
                )
            )
        }
    }
}
