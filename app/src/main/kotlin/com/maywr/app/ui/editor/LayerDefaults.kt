package com.maywr.app.ui.editor

import androidx.compose.ui.geometry.Offset
import com.maywr.app.domain.model.FontFamilyOption
import com.maywr.app.domain.model.Layer
import com.maywr.app.domain.model.LayerType
import kotlin.math.abs
import kotlin.math.hypot

/** Сдержанная палитра заливок и обводок для инспектора свойств. */
val LAYER_SWATCHES: List<Long> = listOf(
    0xFF8FA8C8, // пыльно-синий
    0xFFA9B4C2, // серо-голубой
    0xFF6F8796, // сине-серый
    0xFF8C9A84, // шалфей
    0xFFBFA37E, // охра
    0xFFC98F86, // терракота
    0xFF9B90B5, // приглушённая лаванда
    0xFFE4E6EA, // светлый
    0xFF4A4F58, // графит
    0xFF1B1D21, // тёмный
    0xFF25282E, // поверхность карточки
    0xFF172130  // тёмный текст на акценте
)

/** Палитра фонов рабочей области: сдержанные тёмные и светлые тона. */
val BACKGROUND_SWATCHES: List<Long> = listOf(
    0xFF1B1D21,
    0xFF25282E,
    0xFF121316,
    0xFF202A36,
    0xFF2A3340,
    0xFF33465E,
    0xFF3A3430,
    0xFF3D3A4A,
    0xFF2E3B35,
    0xFF4A4F58,
    0xFFE4E6EA,
    0xFFF2F0EA
)

const val DEFAULT_RECT_FILL = 0xFF8FA8C8
const val DEFAULT_ELLIPSE_FILL = 0xFFA9B4C2
const val DEFAULT_STROKE_COLOR = 0xFFE4E6EA
const val DEFAULT_LINE_WIDTH = 4f
const val DEFAULT_CORNER_RADIUS = 12f
const val DEFAULT_TEXT_COLOR = 0xFFE4E6EA
const val DEFAULT_ACCENT_COLOR = 0xFF8FA8C8
const val DEFAULT_SURFACE_COLOR = 0xFF25282E

private const val DEFAULT_RECT_WIDTH = 240f
private const val DEFAULT_RECT_HEIGHT = 160f
private const val DEFAULT_ELLIPSE_SIZE = 180f
private const val DEFAULT_LINE_LENGTH = 220f

/** Идентификатор черновика фигуры до фиксации на холсте. */
const val DRAFT_LAYER_ID = "__draft__"

/** Инструменты, которые создаются перетаскиванием с произвольным размером. */
fun isDragResizableTool(tool: EditorTool): Boolean = when (tool) {
    EditorTool.RECTANGLE, EditorTool.ELLIPSE, EditorTool.LINE -> true
    else -> false
}

/** Тип слоя, создаваемый инструментом (null для выделения). */
fun layerTypeForTool(tool: EditorTool): LayerType? = when (tool) {
    EditorTool.SELECT -> null
    EditorTool.RECTANGLE -> LayerType.RECTANGLE
    EditorTool.ELLIPSE -> LayerType.ELLIPSE
    EditorTool.LINE -> LayerType.LINE
    EditorTool.CONTAINER -> LayerType.CONTAINER
    EditorTool.TEXT -> LayerType.TEXT
    EditorTool.BUTTON -> LayerType.BUTTON
    EditorTool.SCROLLBAR -> LayerType.SCROLLBAR
    EditorTool.M3_SWITCH -> LayerType.M3_SWITCH
    EditorTool.M3_CHECKBOX -> LayerType.M3_CHECKBOX
    EditorTool.M3_SLIDER -> LayerType.M3_SLIDER
    EditorTool.M3_TEXTFIELD -> LayerType.M3_TEXTFIELD
    EditorTool.M3_CARD -> LayerType.M3_CARD
    EditorTool.M3_CHIP -> LayerType.M3_CHIP
    EditorTool.M3_TOP_APP_BAR -> LayerType.M3_TOP_APP_BAR
    EditorTool.M3_NAVIGATION_BAR -> LayerType.M3_NAVIGATION_BAR
}

/** Фигура по умолчанию для касания холста с активным инструментом. */
fun defaultLayerForTool(tool: EditorTool, center: Offset): Layer? {
    val type = layerTypeForTool(tool) ?: return null
    val layer = when (tool) {
        EditorTool.RECTANGLE -> Layer(
            id = DRAFT_LAYER_ID,
            type = LayerType.RECTANGLE,
            name = "",
            centerX = center.x,
            centerY = center.y,
            width = DEFAULT_RECT_WIDTH,
            height = DEFAULT_RECT_HEIGHT,
            fillColor = DEFAULT_RECT_FILL,
            cornerRadius = DEFAULT_CORNER_RADIUS
        )

        EditorTool.ELLIPSE -> Layer(
            id = DRAFT_LAYER_ID,
            type = LayerType.ELLIPSE,
            name = "",
            centerX = center.x,
            centerY = center.y,
            width = DEFAULT_ELLIPSE_SIZE,
            height = DEFAULT_ELLIPSE_SIZE,
            fillColor = DEFAULT_ELLIPSE_FILL
        )

        EditorTool.LINE -> Layer(
            id = DRAFT_LAYER_ID,
            type = LayerType.LINE,
            name = "",
            centerX = center.x,
            centerY = center.y,
            width = DEFAULT_LINE_LENGTH,
            height = 0f,
            strokeColor = DEFAULT_STROKE_COLOR,
            strokeWidth = DEFAULT_LINE_WIDTH
        )

        EditorTool.CONTAINER -> Layer(
            id = DRAFT_LAYER_ID,
            type = LayerType.CONTAINER,
            name = "",
            centerX = center.x,
            centerY = center.y,
            width = 320f,
            height = 200f,
            fillColor = DEFAULT_SURFACE_COLOR,
            strokeColor = 0xFF4A4F58,
            strokeWidth = 1.5f,
            cornerRadius = 24f
        )

        EditorTool.TEXT -> Layer(
            id = DRAFT_LAYER_ID,
            type = LayerType.TEXT,
            name = "",
            centerX = center.x,
            centerY = center.y,
            width = 360f,
            height = 96f,
            fillColor = DEFAULT_TEXT_COLOR,
            text = "Текст",
            fontFamily = FontFamilyOption.SANS_SERIF,
            fontSize = 48f,
            fontWeight = 500
        )

        EditorTool.BUTTON -> Layer(
            id = DRAFT_LAYER_ID,
            type = LayerType.BUTTON,
            name = "",
            centerX = center.x,
            centerY = center.y,
            width = 220f,
            height = 72f,
            fillColor = DEFAULT_ACCENT_COLOR,
            textColor = 0xFF172130,
            text = "Кнопка",
            fontSize = 28f,
            fontWeight = 500,
            cornerRadius = 24f
        )

        EditorTool.SCROLLBAR -> Layer(
            id = DRAFT_LAYER_ID,
            type = LayerType.SCROLLBAR,
            name = "",
            centerX = center.x,
            centerY = center.y,
            width = 16f,
            height = 320f,
            fillColor = 0xFFA9B4C2,
            strokeColor = 0xFF4A4F58,
            cornerRadius = 8f,
            scrollFraction = 0.2f
        )

        EditorTool.M3_SWITCH -> Layer(
            id = DRAFT_LAYER_ID,
            type = LayerType.M3_SWITCH,
            name = "",
            centerX = center.x,
            centerY = center.y,
            width = 84f,
            height = 48f,
            fillColor = DEFAULT_ACCENT_COLOR,
            checked = true
        )

        EditorTool.M3_CHECKBOX -> Layer(
            id = DRAFT_LAYER_ID,
            type = LayerType.M3_CHECKBOX,
            name = "",
            centerX = center.x,
            centerY = center.y,
            width = 40f,
            height = 40f,
            fillColor = DEFAULT_ACCENT_COLOR,
            cornerRadius = 4f,
            checked = true
        )

        EditorTool.M3_SLIDER -> Layer(
            id = DRAFT_LAYER_ID,
            type = LayerType.M3_SLIDER,
            name = "",
            centerX = center.x,
            centerY = center.y,
            width = 300f,
            height = 48f,
            fillColor = DEFAULT_ACCENT_COLOR,
            sliderFraction = 0.5f
        )

        EditorTool.M3_TEXTFIELD -> Layer(
            id = DRAFT_LAYER_ID,
            type = LayerType.M3_TEXTFIELD,
            name = "",
            centerX = center.x,
            centerY = center.y,
            width = 320f,
            height = 64f,
            fillColor = DEFAULT_ACCENT_COLOR,
            strokeColor = 0xFF4A4F58,
            textColor = 0xFFA9AFB9,
            text = "Введите текст",
            fontSize = 26f,
            cornerRadius = 12f
        )

        EditorTool.M3_CARD -> Layer(
            id = DRAFT_LAYER_ID,
            type = LayerType.M3_CARD,
            name = "",
            centerX = center.x,
            centerY = center.y,
            width = 320f,
            height = 180f,
            fillColor = DEFAULT_SURFACE_COLOR,
            strokeColor = 0xFF343941,
            strokeWidth = 1.5f,
            textColor = DEFAULT_TEXT_COLOR,
            text = "Карточка",
            fontSize = 30f,
            fontWeight = 500,
            cornerRadius = 20f
        )

        EditorTool.M3_CHIP -> Layer(
            id = DRAFT_LAYER_ID,
            type = LayerType.M3_CHIP,
            name = "",
            centerX = center.x,
            centerY = center.y,
            width = 140f,
            height = 48f,
            fillColor = DEFAULT_ACCENT_COLOR,
            textColor = 0xFFD7E3F4,
            text = "Чип",
            fontSize = 24f,
            fontWeight = 500,
            cornerRadius = 24f,
            checked = true
        )

        EditorTool.M3_TOP_APP_BAR -> Layer(
            id = DRAFT_LAYER_ID,
            type = LayerType.M3_TOP_APP_BAR,
            name = "",
            centerX = center.x,
            centerY = center.y,
            width = 400f,
            height = 80f,
            fillColor = 0xFF202328,
            textColor = DEFAULT_TEXT_COLOR,
            text = "Заголовок",
            fontSize = 30f,
            fontWeight = 500
        )

        EditorTool.M3_NAVIGATION_BAR -> Layer(
            id = DRAFT_LAYER_ID,
            type = LayerType.M3_NAVIGATION_BAR,
            name = "",
            centerX = center.x,
            centerY = center.y,
            width = 400f,
            height = 88f,
            fillColor = 0xFF202328,
            textColor = DEFAULT_ACCENT_COLOR,
            cornerRadius = 28f
        )

        EditorTool.SELECT -> return null
    }
    return layer.copy(type = type)
}

/**
 * Строит предпросмотр фигуры по двум мировым точкам: начало и текущее положение пальца.
 * Для инструментов с фиксированным размером возвращает элемент в точке начала жеста.
 */
fun buildDraftLayer(tool: EditorTool, start: Offset, end: Offset): Layer? {
    if (!isDragResizableTool(tool)) return defaultLayerForTool(tool, start)
    val dx = end.x - start.x
    val dy = end.y - start.y
    return when (tool) {
        EditorTool.RECTANGLE -> Layer(
            id = DRAFT_LAYER_ID,
            type = LayerType.RECTANGLE,
            name = "",
            centerX = start.x + dx / 2f,
            centerY = start.y + dy / 2f,
            width = abs(dx).coerceAtLeast(MIN_LAYER_SIZE),
            height = abs(dy).coerceAtLeast(MIN_LAYER_SIZE),
            fillColor = DEFAULT_RECT_FILL,
            cornerRadius = DEFAULT_CORNER_RADIUS
        )

        EditorTool.ELLIPSE -> Layer(
            id = DRAFT_LAYER_ID,
            type = LayerType.ELLIPSE,
            name = "",
            centerX = start.x + dx / 2f,
            centerY = start.y + dy / 2f,
            width = abs(dx).coerceAtLeast(MIN_LAYER_SIZE),
            height = abs(dy).coerceAtLeast(MIN_LAYER_SIZE),
            fillColor = DEFAULT_ELLIPSE_FILL
        )

        EditorTool.LINE -> {
            val length = hypot(dx.toDouble(), dy.toDouble()).toFloat()
            Layer(
                id = DRAFT_LAYER_ID,
                type = LayerType.LINE,
                name = "",
                centerX = start.x + dx / 2f,
                centerY = start.y + dy / 2f,
                width = length.coerceAtLeast(MIN_LAYER_SIZE),
                height = 0f,
                rotation = if (length < MIN_LAYER_SIZE) 0f else angleDegrees(Offset(dx, dy)),
                strokeColor = DEFAULT_STROKE_COLOR,
                strokeWidth = DEFAULT_LINE_WIDTH
            )
        }

        else -> null
    }
}

/** Название типа слоя для списка слоёв и инспектора. */
fun layerTypeTitle(type: LayerType): String = when (type) {
    LayerType.RECTANGLE -> "Прямоугольник"
    LayerType.ELLIPSE -> "Эллипс"
    LayerType.LINE -> "Линия"
    LayerType.IMAGE -> "Изображение"
    LayerType.CONTAINER -> "Контейнер"
    LayerType.TEXT -> "Текст"
    LayerType.BUTTON -> "Кнопка"
    LayerType.SCROLLBAR -> "Ползунок прокрутки"
    LayerType.M3_SWITCH -> "M3 Switch"
    LayerType.M3_CHECKBOX -> "M3 Checkbox"
    LayerType.M3_SLIDER -> "M3 Slider"
    LayerType.M3_TEXTFIELD -> "M3 TextField"
    LayerType.M3_CARD -> "M3 Card"
    LayerType.M3_CHIP -> "M3 Chip"
    LayerType.M3_TOP_APP_BAR -> "M3 TopAppBar"
    LayerType.M3_NAVIGATION_BAR -> "M3 NavigationBar"
}
