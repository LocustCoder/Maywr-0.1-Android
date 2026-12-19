package com.maywr.app.ui.editor

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import com.maywr.app.domain.model.Document
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Заливка фона документа (фрейма или рабочей области бесконечного холста):
 * однотонный цвет или линейный градиент под углом [Document.backgroundGradientAngle].
 * Используется и холстом на экране, и экспортом, чтобы результат совпадал.
 */
fun documentBackgroundBrush(
    document: Document,
    topLeft: Offset,
    size: Size
): Brush {
    if (!document.backgroundGradientEnabled) {
        return SolidColor(Color(document.backgroundColor))
    }
    val startColor = Color(document.backgroundColor)
    val endColor = Color(document.backgroundGradientColor)
    val radians = Math.toRadians(document.backgroundGradientAngle.toDouble())
    val dirX = cos(radians).toFloat()
    val dirY = sin(radians).toFloat()
    val centerX = topLeft.x + size.width / 2f
    val centerY = topLeft.y + size.height / 2f
    // Половина проекции прямоугольника на направление градиента
    val halfExtent = (abs(dirX) * size.width + abs(dirY) * size.height) / 2f
    return Brush.linearGradient(
        colors = listOf(startColor, endColor),
        start = Offset(centerX - dirX * halfExtent, centerY - dirY * halfExtent),
        end = Offset(centerX + dirX * halfExtent, centerY + dirY * halfExtent)
    )
}
