package com.maywr.app.domain.model

import androidx.compose.runtime.Immutable

/**
 * Документ (проект) редактора.
 *
 * @param mode режим холста: бесконечный или фрейм
 * @param frameWidth ширина фрейма в мировых единицах (актуальна для [CanvasMode.FRAME])
 * @param frameHeight высота фрейма в мировых единицах (актуальна для [CanvasMode.FRAME])
 * @param layers слои в порядке отрисовки: от нижнего к верхнему
 * @param backgroundColor основной цвет фона фрейма/рабочей области в формате ARGB
 * @param backgroundGradientColor второй цвет градиента фона
 * @param backgroundGradientEnabled включён ли градиентный фон вместо однотонного
 * @param backgroundGradientAngle направление градиента в градусах (0 — слева направо)
 */
@Immutable
data class Document(
    val id: String,
    val name: String,
    val mode: CanvasMode,
    val frameWidth: Float = 1080f,
    val frameHeight: Float = 1080f,
    val backgroundColor: Long = 0xFF1B1D21,
    val backgroundGradientColor: Long = 0xFF2A3340,
    val backgroundGradientEnabled: Boolean = false,
    val backgroundGradientAngle: Float = 135f,
    val layers: List<Layer> = emptyList(),
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)
