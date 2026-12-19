package com.maywr.app.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maywr.app.R
import com.maywr.app.domain.model.FontFamilyOption
import com.maywr.app.domain.model.Layer
import com.maywr.app.domain.model.LayerType
import com.maywr.app.ui.components.MaywrButton
import com.maywr.app.ui.components.MaywrIconButton
import com.maywr.app.ui.components.MaywrPanel
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Инспектор свойств выделенного слоя.
 *
 * @param onUpdate немедленное изменение свойства с сохранением (выбор цвета, текста)
 * @param onPreview изменение свойства без сохранения (движение ползунка)
 * @param onCommit сохранение после окончания движения ползунка
 * @param onDelete удаление слоя
 */
@Composable
fun LayerInspector(
    layer: Layer,
    onUpdate: ((Layer) -> Layer) -> Unit,
    onPreview: ((Layer) -> Layer) -> Unit,
    onCommit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val enabled = layer.isEditable
    val maxCorner = (min(layer.width, layer.height) / 2f).coerceAtLeast(1f)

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
            // Заголовок: имя слоя, тип и кнопка удаления
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = layer.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = layerTypeTitle(layer.type),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                MaywrIconButton(onClick = onDelete, destructive = true) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.layer_delete_cd)
                    )
                }
            }

            if (!enabled) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.layer_locked_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            when (layer.type) {
                LayerType.RECTANGLE, LayerType.CONTAINER -> {
                    ColorSwatchRow(
                        label = stringResource(R.string.prop_fill),
                        selectedColor = layer.fillColor,
                        enabled = enabled,
                        onSelect = { color -> onUpdate { it.copy(fillColor = color) } }
                    )
                    ColorSwatchRow(
                        label = stringResource(R.string.prop_stroke),
                        selectedColor = layer.strokeColor,
                        enabled = enabled,
                        onSelect = { color -> onUpdate { it.copy(strokeColor = color) } }
                    )
                    PropertySlider(
                        label = stringResource(R.string.prop_stroke_width),
                        value = layer.strokeWidth.coerceIn(0f, MAX_STROKE_WIDTH),
                        valueRange = 0f..MAX_STROKE_WIDTH,
                        valueText = stringResource(R.string.prop_value_px, layer.strokeWidth.roundToInt()),
                        enabled = enabled,
                        onValueChange = { value -> onPreview { it.copy(strokeWidth = value) } },
                        onValueChangeFinished = onCommit
                    )
                    PropertySlider(
                        label = stringResource(R.string.prop_corner_radius),
                        value = layer.cornerRadius.coerceIn(0f, maxCorner),
                        valueRange = 0f..maxCorner,
                        valueText = stringResource(R.string.prop_value_px, layer.cornerRadius.roundToInt()),
                        enabled = enabled,
                        onValueChange = { value -> onPreview { it.copy(cornerRadius = value) } },
                        onValueChangeFinished = onCommit
                    )
                }

                LayerType.ELLIPSE -> {
                    ColorSwatchRow(
                        label = stringResource(R.string.prop_fill),
                        selectedColor = layer.fillColor,
                        enabled = enabled,
                        onSelect = { color -> onUpdate { it.copy(fillColor = color) } }
                    )
                    ColorSwatchRow(
                        label = stringResource(R.string.prop_stroke),
                        selectedColor = layer.strokeColor,
                        enabled = enabled,
                        onSelect = { color -> onUpdate { it.copy(strokeColor = color) } }
                    )
                    PropertySlider(
                        label = stringResource(R.string.prop_stroke_width),
                        value = layer.strokeWidth.coerceIn(0f, MAX_STROKE_WIDTH),
                        valueRange = 0f..MAX_STROKE_WIDTH,
                        valueText = stringResource(R.string.prop_value_px, layer.strokeWidth.roundToInt()),
                        enabled = enabled,
                        onValueChange = { value -> onPreview { it.copy(strokeWidth = value) } },
                        onValueChangeFinished = onCommit
                    )
                }

                LayerType.LINE -> {
                    ColorSwatchRow(
                        label = stringResource(R.string.prop_line_color),
                        selectedColor = layer.strokeColor,
                        enabled = enabled,
                        onSelect = { color -> onUpdate { it.copy(strokeColor = color) } }
                    )
                    PropertySlider(
                        label = stringResource(R.string.prop_line_width),
                        value = layer.strokeWidth.coerceIn(MIN_LINE_WIDTH, MAX_LINE_WIDTH),
                        valueRange = MIN_LINE_WIDTH..MAX_LINE_WIDTH,
                        valueText = stringResource(R.string.prop_value_px, layer.strokeWidth.roundToInt()),
                        enabled = enabled,
                        onValueChange = { value -> onPreview { it.copy(strokeWidth = value) } },
                        onValueChangeFinished = onCommit
                    )
                }

                // Для изображения из дополнительных свойств доступна только прозрачность
                LayerType.IMAGE -> Unit

                LayerType.TEXT -> {
                    TextContentRow(
                        label = stringResource(R.string.prop_text),
                        value = layer.text,
                        enabled = enabled,
                        onValueChange = { value -> onUpdate { it.copy(text = value.take(MAX_TEXT_LENGTH)) } }
                    )
                    FontFamilyRow(
                        selected = layer.fontFamily,
                        enabled = enabled,
                        onSelect = { family -> onUpdate { it.copy(fontFamily = family) } }
                    )
                    PropertySlider(
                        label = stringResource(R.string.prop_font_size),
                        value = layer.fontSize.coerceIn(MIN_FONT_SIZE, MAX_FONT_SIZE),
                        valueRange = MIN_FONT_SIZE..MAX_FONT_SIZE,
                        valueText = stringResource(R.string.prop_value_px, layer.fontSize.roundToInt()),
                        enabled = enabled,
                        onValueChange = { value -> onPreview { it.copy(fontSize = value) } },
                        onValueChangeFinished = onCommit
                    )
                    FontWeightRow(
                        weight = layer.fontWeight,
                        italic = layer.italic,
                        enabled = enabled,
                        onWeightChange = { weight -> onUpdate { it.copy(fontWeight = weight) } },
                        onItalicToggle = { onUpdate { it.copy(italic = !it.italic) } }
                    )
                    ColorSwatchRow(
                        label = stringResource(R.string.prop_text_color),
                        selectedColor = layer.fillColor,
                        enabled = enabled,
                        onSelect = { color -> onUpdate { it.copy(fillColor = color) } }
                    )
                }

                LayerType.BUTTON -> {
                    TextContentRow(
                        label = stringResource(R.string.prop_button_text),
                        value = layer.text,
                        enabled = enabled,
                        onValueChange = { value -> onUpdate { it.copy(text = value.take(MAX_TEXT_LENGTH)) } }
                    )
                    ColorSwatchRow(
                        label = stringResource(R.string.prop_button_color),
                        selectedColor = layer.fillColor,
                        enabled = enabled,
                        onSelect = { color -> onUpdate { it.copy(fillColor = color) } }
                    )
                    ColorSwatchRow(
                        label = stringResource(R.string.prop_text_color),
                        selectedColor = layer.textColor,
                        enabled = enabled,
                        onSelect = { color -> onUpdate { it.copy(textColor = color) } }
                    )
                    PropertySlider(
                        label = stringResource(R.string.prop_font_size),
                        value = layer.fontSize.coerceIn(MIN_FONT_SIZE, MAX_FONT_SIZE),
                        valueRange = MIN_FONT_SIZE..MAX_FONT_SIZE,
                        valueText = stringResource(R.string.prop_value_px, layer.fontSize.roundToInt()),
                        enabled = enabled,
                        onValueChange = { value -> onPreview { it.copy(fontSize = value) } },
                        onValueChangeFinished = onCommit
                    )
                    PropertySlider(
                        label = stringResource(R.string.prop_corner_radius),
                        value = layer.cornerRadius.coerceIn(0f, maxCorner),
                        valueRange = 0f..maxCorner,
                        valueText = stringResource(R.string.prop_value_px, layer.cornerRadius.roundToInt()),
                        enabled = enabled,
                        onValueChange = { value -> onPreview { it.copy(cornerRadius = value) } },
                        onValueChangeFinished = onCommit
                    )
                }

                LayerType.SCROLLBAR -> {
                    ColorSwatchRow(
                        label = stringResource(R.string.prop_scroll_thumb),
                        selectedColor = layer.fillColor,
                        enabled = enabled,
                        onSelect = { color -> onUpdate { it.copy(fillColor = color) } }
                    )
                    ColorSwatchRow(
                        label = stringResource(R.string.prop_scroll_track),
                        selectedColor = layer.strokeColor,
                        enabled = enabled,
                        onSelect = { color -> onUpdate { it.copy(strokeColor = color) } }
                    )
                    PropertySlider(
                        label = stringResource(R.string.prop_corner_radius),
                        value = layer.cornerRadius.coerceIn(0f, maxCorner),
                        valueRange = 0f..maxCorner,
                        valueText = stringResource(R.string.prop_value_px, layer.cornerRadius.roundToInt()),
                        enabled = enabled,
                        onValueChange = { value -> onPreview { it.copy(cornerRadius = value) } },
                        onValueChangeFinished = onCommit
                    )
                    PropertySlider(
                        label = stringResource(R.string.prop_scroll_position),
                        value = layer.scrollFraction.coerceIn(0f, 1f),
                        valueRange = 0f..1f,
                        valueText = stringResource(
                            R.string.prop_value_percent,
                            (layer.scrollFraction * 100f).roundToInt()
                        ),
                        enabled = enabled,
                        onValueChange = { value -> onPreview { it.copy(scrollFraction = value) } },
                        onValueChangeFinished = onCommit
                    )
                }

                LayerType.M3_SWITCH, LayerType.M3_CHECKBOX -> {
                    ToggleRow(
                        label = stringResource(R.string.prop_checked),
                        checked = layer.checked,
                        enabled = enabled,
                        onToggle = { onUpdate { it.copy(checked = !it.checked) } }
                    )
                    ColorSwatchRow(
                        label = stringResource(R.string.prop_accent_color),
                        selectedColor = layer.fillColor,
                        enabled = enabled,
                        onSelect = { color -> onUpdate { it.copy(fillColor = color) } }
                    )
                    if (layer.type == LayerType.M3_CHECKBOX) {
                        PropertySlider(
                            label = stringResource(R.string.prop_corner_radius),
                            value = layer.cornerRadius.coerceIn(0f, maxCorner),
                            valueRange = 0f..maxCorner,
                            valueText = stringResource(R.string.prop_value_px, layer.cornerRadius.roundToInt()),
                            enabled = enabled,
                            onValueChange = { value -> onPreview { it.copy(cornerRadius = value) } },
                            onValueChangeFinished = onCommit
                        )
                    }
                }

                LayerType.M3_SLIDER -> {
                    PropertySlider(
                        label = stringResource(R.string.prop_slider_value),
                        value = layer.sliderFraction.coerceIn(0f, 1f),
                        valueRange = 0f..1f,
                        valueText = stringResource(
                            R.string.prop_value_percent,
                            (layer.sliderFraction * 100f).roundToInt()
                        ),
                        enabled = enabled,
                        onValueChange = { value -> onPreview { it.copy(sliderFraction = value) } },
                        onValueChangeFinished = onCommit
                    )
                    ColorSwatchRow(
                        label = stringResource(R.string.prop_accent_color),
                        selectedColor = layer.fillColor,
                        enabled = enabled,
                        onSelect = { color -> onUpdate { it.copy(fillColor = color) } }
                    )
                }

                LayerType.M3_TEXTFIELD -> {
                    TextContentRow(
                        label = stringResource(R.string.prop_textfield_text),
                        value = layer.text,
                        enabled = enabled,
                        onValueChange = { value -> onUpdate { it.copy(text = value.take(MAX_TEXT_LENGTH)) } }
                    )
                    ColorSwatchRow(
                        label = stringResource(R.string.prop_outline_color),
                        selectedColor = layer.fillColor,
                        enabled = enabled,
                        onSelect = { color -> onUpdate { it.copy(fillColor = color) } }
                    )
                    ColorSwatchRow(
                        label = stringResource(R.string.prop_text_color),
                        selectedColor = layer.textColor,
                        enabled = enabled,
                        onSelect = { color -> onUpdate { it.copy(textColor = color) } }
                    )
                    PropertySlider(
                        label = stringResource(R.string.prop_font_size),
                        value = layer.fontSize.coerceIn(MIN_FONT_SIZE, MAX_FONT_SIZE),
                        valueRange = MIN_FONT_SIZE..MAX_FONT_SIZE,
                        valueText = stringResource(R.string.prop_value_px, layer.fontSize.roundToInt()),
                        enabled = enabled,
                        onValueChange = { value -> onPreview { it.copy(fontSize = value) } },
                        onValueChangeFinished = onCommit
                    )
                    PropertySlider(
                        label = stringResource(R.string.prop_corner_radius),
                        value = layer.cornerRadius.coerceIn(0f, maxCorner),
                        valueRange = 0f..maxCorner,
                        valueText = stringResource(R.string.prop_value_px, layer.cornerRadius.roundToInt()),
                        enabled = enabled,
                        onValueChange = { value -> onPreview { it.copy(cornerRadius = value) } },
                        onValueChangeFinished = onCommit
                    )
                }

                LayerType.M3_CARD -> {
                    TextContentRow(
                        label = stringResource(R.string.prop_text),
                        value = layer.text,
                        enabled = enabled,
                        onValueChange = { value -> onUpdate { it.copy(text = value.take(MAX_TEXT_LENGTH)) } }
                    )
                    ColorSwatchRow(
                        label = stringResource(R.string.prop_card_color),
                        selectedColor = layer.fillColor,
                        enabled = enabled,
                        onSelect = { color -> onUpdate { it.copy(fillColor = color) } }
                    )
                    ColorSwatchRow(
                        label = stringResource(R.string.prop_text_color),
                        selectedColor = layer.textColor,
                        enabled = enabled,
                        onSelect = { color -> onUpdate { it.copy(textColor = color) } }
                    )
                    ColorSwatchRow(
                        label = stringResource(R.string.prop_stroke),
                        selectedColor = layer.strokeColor,
                        enabled = enabled,
                        onSelect = { color -> onUpdate { it.copy(strokeColor = color) } }
                    )
                    PropertySlider(
                        label = stringResource(R.string.prop_font_size),
                        value = layer.fontSize.coerceIn(MIN_FONT_SIZE, MAX_FONT_SIZE),
                        valueRange = MIN_FONT_SIZE..MAX_FONT_SIZE,
                        valueText = stringResource(R.string.prop_value_px, layer.fontSize.roundToInt()),
                        enabled = enabled,
                        onValueChange = { value -> onPreview { it.copy(fontSize = value) } },
                        onValueChangeFinished = onCommit
                    )
                    PropertySlider(
                        label = stringResource(R.string.prop_corner_radius),
                        value = layer.cornerRadius.coerceIn(0f, maxCorner),
                        valueRange = 0f..maxCorner,
                        valueText = stringResource(R.string.prop_value_px, layer.cornerRadius.roundToInt()),
                        enabled = enabled,
                        onValueChange = { value -> onPreview { it.copy(cornerRadius = value) } },
                        onValueChangeFinished = onCommit
                    )
                }

                LayerType.M3_CHIP -> {
                    TextContentRow(
                        label = stringResource(R.string.prop_text),
                        value = layer.text,
                        enabled = enabled,
                        onValueChange = { value -> onUpdate { it.copy(text = value.take(MAX_TEXT_LENGTH)) } }
                    )
                    ToggleRow(
                        label = stringResource(R.string.prop_selected_state),
                        checked = layer.checked,
                        enabled = enabled,
                        onToggle = { onUpdate { it.copy(checked = !it.checked) } }
                    )
                    ColorSwatchRow(
                        label = stringResource(R.string.prop_accent_color),
                        selectedColor = layer.fillColor,
                        enabled = enabled,
                        onSelect = { color -> onUpdate { it.copy(fillColor = color) } }
                    )
                    ColorSwatchRow(
                        label = stringResource(R.string.prop_text_color),
                        selectedColor = layer.textColor,
                        enabled = enabled,
                        onSelect = { color -> onUpdate { it.copy(textColor = color) } }
                    )
                    PropertySlider(
                        label = stringResource(R.string.prop_font_size),
                        value = layer.fontSize.coerceIn(MIN_FONT_SIZE, MAX_FONT_SIZE),
                        valueRange = MIN_FONT_SIZE..MAX_FONT_SIZE,
                        valueText = stringResource(R.string.prop_value_px, layer.fontSize.roundToInt()),
                        enabled = enabled,
                        onValueChange = { value -> onPreview { it.copy(fontSize = value) } },
                        onValueChangeFinished = onCommit
                    )
                }

                LayerType.M3_TOP_APP_BAR -> {
                    TextContentRow(
                        label = stringResource(R.string.prop_title_text),
                        value = layer.text,
                        enabled = enabled,
                        onValueChange = { value -> onUpdate { it.copy(text = value.take(MAX_TEXT_LENGTH)) } }
                    )
                    ColorSwatchRow(
                        label = stringResource(R.string.prop_background_color),
                        selectedColor = layer.fillColor,
                        enabled = enabled,
                        onSelect = { color -> onUpdate { it.copy(fillColor = color) } }
                    )
                    ColorSwatchRow(
                        label = stringResource(R.string.prop_text_color),
                        selectedColor = layer.textColor,
                        enabled = enabled,
                        onSelect = { color -> onUpdate { it.copy(textColor = color) } }
                    )
                    PropertySlider(
                        label = stringResource(R.string.prop_font_size),
                        value = layer.fontSize.coerceIn(MIN_FONT_SIZE, MAX_FONT_SIZE),
                        valueRange = MIN_FONT_SIZE..MAX_FONT_SIZE,
                        valueText = stringResource(R.string.prop_value_px, layer.fontSize.roundToInt()),
                        enabled = enabled,
                        onValueChange = { value -> onPreview { it.copy(fontSize = value) } },
                        onValueChangeFinished = onCommit
                    )
                }

                LayerType.M3_NAVIGATION_BAR -> {
                    ColorSwatchRow(
                        label = stringResource(R.string.prop_background_color),
                        selectedColor = layer.fillColor,
                        enabled = enabled,
                        onSelect = { color -> onUpdate { it.copy(fillColor = color) } }
                    )
                    ColorSwatchRow(
                        label = stringResource(R.string.prop_accent_color),
                        selectedColor = layer.textColor,
                        enabled = enabled,
                        onSelect = { color -> onUpdate { it.copy(textColor = color) } }
                    )
                    PropertySlider(
                        label = stringResource(R.string.prop_corner_radius),
                        value = layer.cornerRadius.coerceIn(0f, maxCorner),
                        valueRange = 0f..maxCorner,
                        valueText = stringResource(R.string.prop_value_px, layer.cornerRadius.roundToInt()),
                        enabled = enabled,
                        onValueChange = { value -> onPreview { it.copy(cornerRadius = value) } },
                        onValueChangeFinished = onCommit
                    )
                }
            }

            PropertySlider(
                label = stringResource(R.string.prop_opacity),
                value = layer.opacity.coerceIn(0f, 1f),
                valueRange = 0f..1f,
                valueText = stringResource(R.string.prop_value_percent, (layer.opacity * 100f).roundToInt()),
                enabled = enabled,
                onValueChange = { value -> onPreview { it.copy(opacity = value) } },
                onValueChangeFinished = onCommit
            )
        }
    }
}

private const val MAX_STROKE_WIDTH = 24f
private const val MIN_LINE_WIDTH = 1f
private const val MAX_LINE_WIDTH = 40f
private const val MIN_FONT_SIZE = 8f
private const val MAX_FONT_SIZE = 240f
private const val MAX_TEXT_LENGTH = 300

@Composable
private fun TextContentRow(
    label: String,
    value: String,
    enabled: Boolean,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        enabled = enabled,
        label = { Text(label) },
        textStyle = MaterialTheme.typography.bodyMedium,
        maxLines = 3
    )
}

@Composable
private fun FontFamilyRow(
    selected: FontFamilyOption,
    enabled: Boolean,
    onSelect: (FontFamilyOption) -> Unit
) {
    OptionRow(
        label = stringResource(R.string.prop_font_family),
        options = FontFamilyOption.entries.map { it.title to (it == selected) },
        enabled = enabled,
        onSelect = { index -> onSelect(FontFamilyOption.entries[index]) }
    )
}

@Composable
private fun FontWeightRow(
    weight: Int,
    italic: Boolean,
    enabled: Boolean,
    onWeightChange: (Int) -> Unit,
    onItalicToggle: () -> Unit
) {
    val weights = listOf(400 to "Обычное", 500 to "Среднее", 700 to "Полужирное")
    OptionRow(
        label = stringResource(R.string.prop_font_weight),
        options = weights.map { (value, title) -> title to (value == weight) },
        enabled = enabled,
        onSelect = { index -> onWeightChange(weights[index].first) }
    )
    OptionRow(
        label = stringResource(R.string.prop_font_style),
        options = listOf("Прямое" to !italic, "Курсив" to italic),
        enabled = enabled,
        onSelect = { index -> if ((index == 1) != italic) onItalicToggle() }
    )
}

@Composable
private fun OptionRow(
    label: String,
    options: List<Pair<String, Boolean>>,
    enabled: Boolean,
    onSelect: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEachIndexed { index, (title, isSelected) ->
                MaywrButton(
                    onClick = { onSelect(index) },
                    enabled = enabled,
                    selected = isSelected,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        MaywrButton(onClick = onToggle, enabled = enabled, selected = checked) {
            Text(
                text = stringResource(if (checked) R.string.prop_state_on else R.string.prop_state_off),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
internal fun ColorSwatchRow(
    label: String,
    selectedColor: Long,
    enabled: Boolean,
    onSelect: (Long) -> Unit,
    swatches: List<Long> = LAYER_SWATCHES
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            swatches.forEach { color ->
                val isSelected = color == selectedColor
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .semantics { selected = isSelected }
                        .clickable(enabled = enabled, role = Role.Button) { onSelect(color) },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(color))
                            .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                    )
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PropertySlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    valueText: String,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            valueRange = valueRange,
            onValueChangeFinished = onValueChangeFinished
        )
    }
}
