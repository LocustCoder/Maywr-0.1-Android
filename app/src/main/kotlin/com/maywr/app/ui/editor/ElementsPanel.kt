package com.maywr.app.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.maywr.app.R
import com.maywr.app.ui.components.MaywrButton
import com.maywr.app.ui.components.MaywrPanel

/** Элементы библиотеки Material 3, доступные для вставки на холст. */
private val M3_LIBRARY_ITEMS: List<Pair<EditorTool, Int>> = listOf(
    EditorTool.M3_SWITCH to R.string.element_m3_switch,
    EditorTool.M3_CHECKBOX to R.string.element_m3_checkbox,
    EditorTool.M3_SLIDER to R.string.element_m3_slider,
    EditorTool.M3_TEXTFIELD to R.string.element_m3_textfield,
    EditorTool.M3_CARD to R.string.element_m3_card,
    EditorTool.M3_CHIP to R.string.element_m3_chip,
    EditorTool.M3_TOP_APP_BAR to R.string.element_m3_top_app_bar,
    EditorTool.M3_NAVIGATION_BAR to R.string.element_m3_navigation_bar
)

/**
 * Панель «Библиотека Material 3»: вставка готовых компонентов в центр видимой области холста.
 * После вставки компонент сразу выделяется, и его свойства можно менять в инспекторе.
 */
@Composable
fun ElementsPanel(
    onInsert: (EditorTool) -> Unit,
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
                text = stringResource(R.string.elements_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.elements_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))

            // Компоненты располагаются по два в ряд
            M3_LIBRARY_ITEMS.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { (tool, labelRes) ->
                        MaywrButton(
                            onClick = { onInsert(tool) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.labelLarge,
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
