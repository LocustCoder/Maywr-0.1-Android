package com.maywr.app.ui.editor

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.maywr.app.R
import com.maywr.app.domain.model.CanvasMode
import com.maywr.app.domain.model.Document
import com.maywr.app.ui.components.MaywrButton
import com.maywr.app.ui.components.MaywrPanel
import kotlin.math.roundToInt

/**
 * Панель настройки фона рабочей области (фрейма или бесконечного холста):
 * однотонный цвет или линейный градиент из двух цветов с выбором угла.
 */
@Composable
fun CanvasBackgroundPanel(
    document: Document,
    onUpdate: ((Document) -> Document) -> Unit,
    onPreview: ((Document) -> Document) -> Unit,
    onCommit: () -> Unit,
    modifier: Modifier = Modifier
) {
    MaywrPanel(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 340.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = stringResource(R.string.background_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(
                    if (document.mode == CanvasMode.FRAME) {
                        R.string.background_hint_frame
                    } else {
                        R.string.background_hint_infinite
                    }
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Предпросмотр текущего фона
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                    .drawBehind {
                        drawRect(
                            brush = documentBackgroundBrush(document, Offset.Zero, size),
                            topLeft = Offset.Zero,
                            size = size
                        )
                    }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.background_gradient),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                MaywrButton(
                    onClick = {
                        onUpdate { it.copy(backgroundGradientEnabled = !it.backgroundGradientEnabled) }
                    },
                    selected = document.backgroundGradientEnabled
                ) {
                    Text(
                        text = stringResource(
                            if (document.backgroundGradientEnabled) {
                                R.string.prop_state_on
                            } else {
                                R.string.prop_state_off
                            }
                        ),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            ColorSwatchRow(
                label = stringResource(
                    if (document.backgroundGradientEnabled) {
                        R.string.background_color_start
                    } else {
                        R.string.background_color
                    }
                ),
                selectedColor = document.backgroundColor,
                enabled = true,
                swatches = BACKGROUND_SWATCHES,
                onSelect = { color -> onUpdate { it.copy(backgroundColor = color) } }
            )

            if (document.backgroundGradientEnabled) {
                ColorSwatchRow(
                    label = stringResource(R.string.background_color_end),
                    selectedColor = document.backgroundGradientColor,
                    enabled = true,
                    swatches = BACKGROUND_SWATCHES,
                    onSelect = { color -> onUpdate { it.copy(backgroundGradientColor = color) } }
                )
                val angle = ((document.backgroundGradientAngle % 360f) + 360f) % 360f
                PropertySlider(
                    label = stringResource(R.string.background_gradient_angle),
                    value = angle,
                    valueRange = 0f..360f,
                    valueText = stringResource(R.string.prop_value_degrees, angle.roundToInt()),
                    enabled = true,
                    onValueChange = { value -> onPreview { it.copy(backgroundGradientAngle = value) } },
                    onValueChangeFinished = onCommit
                )
            }
        }
    }
}
