package com.maywr.app.domain.model

import androidx.compose.runtime.Immutable

/** Тип слоя: базовые фигуры, элементы макетов и готовые компоненты Material 3. */
enum class LayerType {
    RECTANGLE,
    ELLIPSE,
    LINE,
    IMAGE,

    /** Контейнерный блок (карточка-подложка) со скруглением углов. */
    CONTAINER,

    /** Текстовый слой. */
    TEXT,

    /** Кнопка с настраиваемым текстом, цветом и скруглением. */
    BUTTON,

    /** Ползунок прокрутки (скроллбар) для длинных макетов. */
    SCROLLBAR,

    // Готовые компоненты Material 3
    M3_SWITCH,
    M3_CHECKBOX,
    M3_SLIDER,
    M3_TEXTFIELD,
    M3_CARD,
    M3_CHIP,
    M3_TOP_APP_BAR,
    M3_NAVIGATION_BAR
}

/** Базовое семейство шрифтов (аналоги стандартных семейств CSS). */
enum class FontFamilyOption(val storageKey: String, val title: String) {
    SANS_SERIF("sans_serif", "Sans-serif"),
    SERIF("serif", "Serif"),
    MONOSPACE("monospace", "Monospace"),
    CURSIVE("cursive", "Cursive");

    companion object {
        fun fromKey(key: String?): FontFamilyOption =
            entries.firstOrNull { it.storageKey == key || it.name == key } ?: SANS_SERIF
    }
}

/**
 * Слой документа.
 * Координаты и размеры задаются в мировых единицах холста (не в пикселях экрана),
 * поворот выполняется вокруг центра слоя.
 *
 * @param centerX координата центра по оси X
 * @param centerY координата центра по оси Y
 * @param width ширина ограничивающего прямоугольника (для LINE — длина по X до поворота)
 * @param height высота ограничивающего прямоугольника (для LINE — не используется)
 * @param fillColor цвет заливки (для TEXT — цвет текста, для компонентов M3 — акцентный цвет)
 * @param strokeColor цвет обводки (для LINE — цвет линии, для SCROLLBAR — цвет дорожки)
 * @param strokeWidth толщина обводки в мировых единицах; 0 — без обводки
 * @param cornerRadius радиус скругления углов
 * @param opacity общая прозрачность слоя от 0 до 1
 * @param imageUri URI изображения (только для слоя IMAGE)
 * @param text текст для TEXT, BUTTON, TEXTFIELD, CARD, CHIP, TOP_APP_BAR
 * @param fontFamily семейство шрифта текстовых элементов
 * @param fontSize размер шрифта в мировых единицах
 * @param fontWeight начертание: 400 — обычное, 500 — среднее, 700 — полужирное
 * @param italic курсивное начертание
 * @param textColor цвет текста для BUTTON и компонентов M3
 * @param checked состояние Switch / Checkbox / Chip
 * @param sliderFraction положение ползунка Slider от 0 до 1
 * @param scrollFraction положение бегунка скроллбара от 0 до 1
 */
@Immutable
data class Layer(
    val id: String,
    val type: LayerType,
    val name: String,
    val centerX: Float,
    val centerY: Float,
    val width: Float,
    val height: Float,
    val rotation: Float = 0f,
    val fillColor: Long = 0xFF8FA8C8,
    val strokeColor: Long = 0xFFE4E6EA,
    val strokeWidth: Float = 0f,
    val cornerRadius: Float = 0f,
    val opacity: Float = 1f,
    val visible: Boolean = true,
    val locked: Boolean = false,
    val imageUri: String? = null,
    val text: String = "",
    val fontFamily: FontFamilyOption = FontFamilyOption.SANS_SERIF,
    val fontSize: Float = 32f,
    val fontWeight: Int = 400,
    val italic: Boolean = false,
    val textColor: Long = 0xFFE4E6EA,
    val checked: Boolean = true,
    val sliderFraction: Float = 0.5f,
    val scrollFraction: Float = 0.2f
) {
    /** Можно ли редактировать слой (видимый и не заблокированный). */
    val isEditable: Boolean get() = visible && !locked
}
