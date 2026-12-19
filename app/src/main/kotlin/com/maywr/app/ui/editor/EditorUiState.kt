package com.maywr.app.ui.editor

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import com.maywr.app.domain.model.Document
import com.maywr.app.domain.model.Layer

/**
 * Камера холста.
 * Перевод мировых координат в экранные: `screen = world * scale + offset`.
 *
 * @param offset смещение начала мировых координат на экране в пикселях
 * @param scale масштаб: количество экранных пикселей на одну мировую единицу
 */
@Immutable
data class CameraState(
    val offset: Offset = Offset.Zero,
    val scale: Float = 1f
)

/** Активный инструмент редактора. */
enum class EditorTool {
    /** Выделение и трансформация существующих слоёв. */
    SELECT,

    /** Создание прямоугольника перетаскиванием. */
    RECTANGLE,

    /** Создание эллипса перетаскиванием. */
    ELLIPSE,

    /** Создание линии перетаскиванием. */
    LINE,

    /** Контейнерный блок (карточка-подложка). */
    CONTAINER,

    /** Текстовый слой. */
    TEXT,

    /** Кнопка. */
    BUTTON,

    /** Ползунок прокрутки для длинных макетов. */
    SCROLLBAR,

    /** Библиотека готовых компонентов Material 3. */
    M3_SWITCH,
    M3_CHECKBOX,
    M3_SLIDER,
    M3_TEXTFIELD,
    M3_CARD,
    M3_CHIP,
    M3_TOP_APP_BAR,
    M3_NAVIGATION_BAR
}

/** Маркер трансформации выделенного слоя. */
enum class TransformHandle {
    ROTATE,
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_RIGHT,
    BOTTOM_LEFT,
    LINE_START,
    LINE_END
}

/** Результат последнего экспорта для показа пользователю. */
enum class ExportStatus {
    SUCCESS,
    ERROR
}

/** Состояние экрана редактора. */
@Immutable
data class EditorUiState(
    val document: Document? = null,
    val isLoading: Boolean = true,
    val notFound: Boolean = false,
    val camera: CameraState = CameraState(),
    val cameraInitialized: Boolean = false,
    val selectedLayerId: String? = null,
    val tool: EditorTool = EditorTool.SELECT,
    /** Предпросмотр создаваемой фигуры во время перетаскивания. */
    val draftLayer: Layer? = null,
    /** Идёт рендер и запись экспортируемого файла. */
    val isExporting: Boolean = false,
    /** Итог последнего экспорта (сбрасывается после показа). */
    val exportStatus: ExportStatus? = null
)
