package com.maywr.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.maywr.app.ui.theme.MaywrBackground

/**
 * Спокойный размытый фон экранов: приглушённые холодные и тёплые пятна на тёмной основе.
 * На его фоне видна полупрозрачность стеклянных панелей Liquid Glass.
 */
@Composable
fun MaywrBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawRect(color = MaywrBackground)

        val coolCenter = Offset(size.width * 0.10f, size.height * 0.10f)
        val coolRadius = size.width * 0.95f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF2C3A4C).copy(alpha = 0.60f), Color.Transparent),
                center = coolCenter,
                radius = coolRadius
            ),
            radius = coolRadius,
            center = coolCenter
        )

        val warmCenter = Offset(size.width * 0.95f, size.height * 0.88f)
        val warmRadius = size.width * 0.90f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF3A3430).copy(alpha = 0.55f), Color.Transparent),
                center = warmCenter,
                radius = warmRadius
            ),
            radius = warmRadius,
            center = warmCenter
        )
    }
}
