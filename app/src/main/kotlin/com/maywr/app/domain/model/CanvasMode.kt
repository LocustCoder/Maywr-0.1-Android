package com.maywr.app.domain.model

/** Режим работы холста документа. */
enum class CanvasMode {
    /** Бесконечный холст без жёстких границ. */
    INFINITE,

    /** Рабочая область (фрейм) с заданными пользователем размерами. */
    FRAME
}
