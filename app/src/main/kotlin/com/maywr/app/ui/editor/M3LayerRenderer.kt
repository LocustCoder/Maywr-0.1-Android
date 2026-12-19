package com.maywr.app.ui.editor

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp
import com.maywr.app.domain.model.FontFamilyOption
import com.maywr.app.domain.model.Layer
import kotlin.math.min

/** Сопоставление семейства шрифта слоя со стандартным семейством Compose. */
fun FontFamilyOption.toFontFamily(): FontFamily = when (this) {
    FontFamilyOption.SANS_SERIF -> FontFamily.SansSerif
    FontFamilyOption.SERIF -> FontFamily.Serif
    FontFamilyOption.MONOSPACE -> FontFamily.Monospace
    FontFamilyOption.CURSIVE -> FontFamily.Cursive
}

/**
 * Текстовый стиль слоя.
 * Размер задаётся в sp, но измерение выполняется при плотности 1 (1 sp = 1 мировая единица),
 * поэтому масштаб камеры и экспорта одинаково влияет на текст.
 */
fun Layer.textStyle(color: Color, fontSize: Float = this.fontSize): TextStyle = TextStyle(
    color = color,
    fontFamily = fontFamily.toFontFamily(),
    fontSize = fontSize.coerceAtLeast(1f).sp,
    fontWeight = FontWeight(fontWeight.coerceIn(100, 900)),
    fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal
)

/** Рисует текст, центрированный в прямоугольнике [boxTopLeft]–[boxSize] с внутренними отступами. */
internal fun DrawScope.drawCenteredText(
    textMeasurer: TextMeasurer,
    text: String,
    style: TextStyle,
    boxTopLeft: Offset,
    boxSize: Size,
    paddingHorizontal: Float = 0f,
    paddingVertical: Float = 0f,
    maxLines: Int = 1,
    softWrap: Boolean = false
) {
    if (text.isEmpty()) return
    val availableWidth = (boxSize.width - paddingHorizontal * 2f).coerceAtLeast(1f)
    val availableHeight = (boxSize.height - paddingVertical * 2f).coerceAtLeast(1f)
    val layout = textMeasurer.measure(
        text = text,
        style = style,
        overflow = TextOverflow.Ellipsis,
        softWrap = softWrap,
        maxLines = maxLines,
        constraints = Constraints(
            maxWidth = availableWidth.toInt().coerceAtLeast(1),
            maxHeight = availableHeight.toInt().coerceAtLeast(1)
        )
    )
    val x = boxTopLeft.x + (boxSize.width - layout.size.width) / 2f
    val y = boxTopLeft.y + (boxSize.height - layout.size.height) / 2f
    drawText(layout, topLeft = Offset(x, y))
}

/** Рисует однострочный текст с выравниванием по левому краю. */
internal fun DrawScope.drawStartText(
    textMeasurer: TextMeasurer,
    text: String,
    style: TextStyle,
    x: Float,
    centerY: Float,
    maxWidth: Float,
    maxLines: Int = 1,
    softWrap: Boolean = false
) {
    if (text.isEmpty()) return
    val layout = textMeasurer.measure(
        text = text,
        style = style,
        overflow = TextOverflow.Ellipsis,
        softWrap = softWrap,
        maxLines = maxLines,
        constraints = Constraints(maxWidth = maxWidth.toInt().coerceAtLeast(1))
    )
    drawText(layout, topLeft = Offset(x, centerY - layout.size.height / 2f))
}

/**
 * Отрисовка готовых компонентов Material 3 и элементов макетов в локальных координатах слоя
 * (центр в начале координат). Компоненты рисуются векторно, поэтому одинаково выглядят
 * на холсте и в экспортированном файле.
 */
internal fun DrawScope.drawComponentLayer(
    layer: Layer,
    opacity: Float,
    textMeasurer: TextMeasurer
) {
    fun tint(argb: Long): Color = Color(argb).let { it.copy(alpha = it.alpha * opacity) }
    fun alpha(argb: Long, a: Float): Color = Color(argb).let { it.copy(alpha = it.alpha * a * opacity) }

    val topLeft = Offset(-layer.width / 2f, -layer.height / 2f)
    val w = layer.width
    val h = layer.height
    val layerSize = Size(w, h)
    val fill = tint(layer.fillColor)
    val stroke = tint(layer.strokeColor)
    val textColor = tint(layer.textColor)
    val accent = fill

    when (layer.type) {
        com.maywr.app.domain.model.LayerType.CONTAINER -> {
            val radius = layer.cornerRadius.coerceIn(0f, min(w, h) / 2f)
            val corner = CornerRadius(radius, radius)
            drawRoundRect(color = fill, topLeft = topLeft, size = layerSize, cornerRadius = corner)
            if (layer.strokeWidth > 0f) {
                drawRoundRect(
                    color = stroke,
                    topLeft = topLeft,
                    size = layerSize,
                    cornerRadius = corner,
                    style = Stroke(width = layer.strokeWidth)
                )
            }
        }

        com.maywr.app.domain.model.LayerType.TEXT -> {
            drawCenteredText(
                textMeasurer = textMeasurer,
                text = layer.text.ifEmpty { "Текст" },
                style = layer.textStyle(color = fill),
                boxTopLeft = topLeft,
                boxSize = layerSize,
                paddingHorizontal = w * 0.02f,
                paddingVertical = h * 0.02f,
                maxLines = 12,
                softWrap = true
            )
        }

        com.maywr.app.domain.model.LayerType.BUTTON -> {
            val radius = layer.cornerRadius.coerceIn(0f, min(w, h) / 2f)
            val corner = CornerRadius(radius, radius)
            // Лёгкая тень под кнопкой
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.22f * opacity),
                topLeft = topLeft + Offset(0f, h * 0.04f),
                size = layerSize,
                cornerRadius = corner
            )
            drawRoundRect(color = fill, topLeft = topLeft, size = layerSize, cornerRadius = corner)
            if (layer.strokeWidth > 0f) {
                drawRoundRect(
                    color = stroke,
                    topLeft = topLeft,
                    size = layerSize,
                    cornerRadius = corner,
                    style = Stroke(width = layer.strokeWidth)
                )
            }
            drawCenteredText(
                textMeasurer = textMeasurer,
                text = layer.text,
                style = layer.textStyle(color = tint(layer.textColor)),
                boxTopLeft = topLeft,
                boxSize = layerSize,
                paddingHorizontal = w * 0.08f,
                paddingVertical = h * 0.1f,
                maxLines = 1
            )
        }

        com.maywr.app.domain.model.LayerType.SCROLLBAR -> {
            val trackWidth = (w * 0.5f).coerceAtLeast(2f)
            val trackLeft = -trackWidth / 2f
            val trackCorner = CornerRadius(
                min(layer.cornerRadius.coerceAtLeast(trackWidth / 2f), trackWidth / 2f),
                min(layer.cornerRadius.coerceAtLeast(trackWidth / 2f), trackWidth / 2f)
            )
            // Дорожка скроллбара
            drawRoundRect(
                color = Color(layer.strokeColor).let { it.copy(alpha = it.alpha * 0.38f * opacity) },
                topLeft = Offset(trackLeft, -h / 2f),
                size = Size(trackWidth, h),
                cornerRadius = trackCorner
            )
            // Бегунок
            val thumbHeight = (h * 0.28f).coerceAtLeast(12f).coerceAtMost(h)
            val travel = (h - thumbHeight).coerceAtLeast(0f)
            val thumbTop = -h / 2f + travel * layer.scrollFraction.coerceIn(0f, 1f)
            val thumbRadius = layer.cornerRadius.coerceIn(0f, min(w, thumbHeight) / 2f)
            drawRoundRect(
                color = fill,
                topLeft = Offset(-w / 2f, thumbTop),
                size = Size(w, thumbHeight),
                cornerRadius = CornerRadius(thumbRadius, thumbRadius)
            )
        }

        com.maywr.app.domain.model.LayerType.M3_SWITCH -> {
            val radius = h / 2f
            val trackCorner = CornerRadius(radius, radius)
            if (layer.checked) {
                drawRoundRect(color = accent, topLeft = topLeft, size = layerSize, cornerRadius = trackCorner)
            } else {
                drawRoundRect(
                    color = Color(0xFF434A54).let { it.copy(alpha = it.alpha * opacity) },
                    topLeft = topLeft,
                    size = layerSize,
                    cornerRadius = trackCorner
                )
                drawRoundRect(
                    color = Color(0xFF8B929C).let { it.copy(alpha = it.alpha * opacity) },
                    topLeft = topLeft,
                    size = layerSize,
                    cornerRadius = trackCorner,
                    style = Stroke(width = (h * 0.05f).coerceAtLeast(1.5f))
                )
            }
            val thumbRadius = h * 0.32f
            val thumbX = if (layer.checked) w / 2f - h / 2f else -w / 2f + h / 2f
            val thumbColor = if (layer.checked) Color(0xFF172130) else Color(0xFFC4CAD3)
            drawCircle(
                color = thumbColor.copy(alpha = thumbColor.alpha * opacity),
                radius = thumbRadius,
                center = Offset(thumbX, 0f)
            )
        }

        com.maywr.app.domain.model.LayerType.M3_CHECKBOX -> {
            val s = min(w, h)
            val boxTopLeft = Offset(-s / 2f, -s / 2f)
            val corner = CornerRadius(layer.cornerRadius.coerceIn(0f, s / 2f), layer.cornerRadius.coerceIn(0f, s / 2f))
            if (layer.checked) {
                drawRoundRect(color = accent, topLeft = boxTopLeft, size = Size(s, s), cornerRadius = corner)
                val check = Path().apply {
                    moveTo(-s * 0.26f, 0.02f * s)
                    lineTo(-s * 0.07f, 0.21f * s)
                    lineTo(s * 0.28f, -0.19f * s)
                }
                drawPath(
                    path = check,
                    color = Color(0xFF172130).copy(alpha = opacity),
                    style = Stroke(
                        width = s * 0.11f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            } else {
                drawRoundRect(
                    color = Color(0xFFA9AFB9).copy(alpha = 0.9f * opacity),
                    topLeft = boxTopLeft,
                    size = Size(s, s),
                    cornerRadius = corner,
                    style = Stroke(width = (s * 0.07f).coerceAtLeast(1.5f))
                )
            }
        }

        com.maywr.app.domain.model.LayerType.M3_SLIDER -> {
            val trackHeight = (h * 0.09f).coerceIn(3f, 8f)
            val trackCorner = CornerRadius(trackHeight / 2f, trackHeight / 2f)
            val thumbRadius = h * 0.22f
            val fraction = layer.sliderFraction.coerceIn(0f, 1f)
            val thumbX = -w / 2f + w * fraction
            // Неактивная часть дорожки
            drawRoundRect(
                color = Color(0xFF4A4F58).let { it.copy(alpha = it.alpha * opacity) },
                topLeft = Offset(-w / 2f, -trackHeight / 2f),
                size = Size(w, trackHeight),
                cornerRadius = trackCorner
            )
            // Активная часть дорожки
            if (fraction > 0f) {
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(-w / 2f, -trackHeight / 2f),
                    size = Size(w * fraction, trackHeight),
                    cornerRadius = trackCorner
                )
            }
            drawCircle(color = accent, radius = thumbRadius, center = Offset(thumbX, 0f))
        }

        com.maywr.app.domain.model.LayerType.M3_TEXTFIELD -> {
            val radius = layer.cornerRadius.coerceIn(0f, min(w, h) / 2f)
            val corner = CornerRadius(radius, radius)
            drawRoundRect(
                color = Color(0xFF1B1D21).copy(alpha = 0.55f * opacity),
                topLeft = topLeft,
                size = layerSize,
                cornerRadius = corner
            )
            drawRoundRect(
                color = fill,
                topLeft = topLeft,
                size = layerSize,
                cornerRadius = corner,
                style = Stroke(width = (h * 0.035f).coerceIn(1.5f, 3.5f))
            )
            val padding = (w * 0.05f).coerceIn(12f, 32f)
            drawStartText(
                textMeasurer = textMeasurer,
                text = layer.text,
                style = layer.textStyle(color = textColor),
                x = -w / 2f + padding,
                centerY = 0f,
                maxWidth = w - padding * 2f
            )
        }

        com.maywr.app.domain.model.LayerType.M3_CARD -> {
            val radius = layer.cornerRadius.coerceIn(0f, min(w, h) / 2f)
            val corner = CornerRadius(radius, radius)
            // Мягкая тень карточки
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.26f * opacity),
                topLeft = topLeft + Offset(0f, h * 0.03f),
                size = layerSize,
                cornerRadius = corner
            )
            drawRoundRect(color = fill, topLeft = topLeft, size = layerSize, cornerRadius = corner)
            if (layer.strokeWidth > 0f) {
                drawRoundRect(
                    color = stroke,
                    topLeft = topLeft,
                    size = layerSize,
                    cornerRadius = corner,
                    style = Stroke(width = layer.strokeWidth)
                )
            }
            val padding = (w * 0.06f).coerceIn(16f, 36f)
            drawStartText(
                textMeasurer = textMeasurer,
                text = layer.text,
                style = layer.textStyle(color = textColor),
                x = -w / 2f + padding,
                centerY = 0f,
                maxWidth = w - padding * 2f,
                maxLines = 3,
                softWrap = true
            )
        }

        com.maywr.app.domain.model.LayerType.M3_CHIP -> {
            val radius = (layer.cornerRadius.takeIf { it > 0f } ?: (h / 2f)).coerceIn(0f, h / 2f)
            val corner = CornerRadius(radius, radius)
            if (layer.checked) {
                drawRoundRect(
                    color = accent.copy(alpha = accent.alpha * 0.32f),
                    topLeft = topLeft,
                    size = layerSize,
                    cornerRadius = corner
                )
                drawRoundRect(
                    color = accent,
                    topLeft = topLeft,
                    size = layerSize,
                    cornerRadius = corner,
                    style = Stroke(width = (h * 0.035f).coerceIn(1.5f, 2.5f))
                )
            } else {
                drawRoundRect(
                    color = Color(0xFF25282E).let { it.copy(alpha = it.alpha * opacity) },
                    topLeft = topLeft,
                    size = layerSize,
                    cornerRadius = corner
                )
                drawRoundRect(
                    color = stroke,
                    topLeft = topLeft,
                    size = layerSize,
                    cornerRadius = corner,
                    style = Stroke(width = (h * 0.035f).coerceIn(1.5f, 2.5f))
                )
            }
            drawCenteredText(
                textMeasurer = textMeasurer,
                text = layer.text,
                style = layer.textStyle(color = textColor),
                boxTopLeft = topLeft,
                boxSize = layerSize,
                paddingHorizontal = h * 0.28f,
                maxLines = 1
            )
        }

        com.maywr.app.domain.model.LayerType.M3_TOP_APP_BAR -> {
            val radius = layer.cornerRadius.coerceIn(0f, min(w, h) / 2f)
            val corner = CornerRadius(radius, radius)
            drawRoundRect(color = fill, topLeft = topLeft, size = layerSize, cornerRadius = corner)
            val padding = (w * 0.05f).coerceIn(16f, 40f)
            drawStartText(
                textMeasurer = textMeasurer,
                text = layer.text,
                style = layer.textStyle(color = textColor),
                x = -w / 2f + padding,
                centerY = 0f,
                maxWidth = w - padding * 2f - h * 0.5f
            )
            // Иконка меню «три точки» справа
            val dotRadius = (h * 0.045f).coerceAtLeast(1.5f)
            val dotX = w / 2f - padding * 0.75f
            for (index in -1..1) {
                drawCircle(
                    color = textColor.copy(alpha = textColor.alpha * 0.8f),
                    radius = dotRadius,
                    center = Offset(dotX, index * h * 0.14f)
                )
            }
            // Тонкий разделитель у нижней кромки
            drawLine(
                color = Color.White.copy(alpha = 0.06f * opacity),
                start = Offset(-w / 2f, h / 2f - 1f),
                end = Offset(w / 2f, h / 2f - 1f),
                strokeWidth = 1f
            )
        }

        com.maywr.app.domain.model.LayerType.M3_NAVIGATION_BAR -> {
            val radius = layer.cornerRadius.coerceIn(0f, min(w, h) / 2f)
            val corner = CornerRadius(radius, radius)
            drawRoundRect(color = fill, topLeft = topLeft, size = layerSize, cornerRadius = corner)
            val items = 3
            val itemWidth = w / items
            val active = accent
            val inactive = Color(0xFFA9AFB9).let { it.copy(alpha = it.alpha * opacity) }
            for (index in 0 until items) {
                val centerX = -w / 2f + itemWidth * (index + 0.5f)
                val color = if (index == 0) active else inactive
                // Индикатор активного раздела
                if (index == 0) {
                    val pillWidth = itemWidth * 0.52f
                    val pillHeight = h * 0.30f
                    val pillTop = -h * 0.36f
                    drawRoundRect(
                        color = accent.copy(alpha = accent.alpha * 0.22f),
                        topLeft = Offset(centerX - pillWidth / 2f, pillTop),
                        size = Size(pillWidth, pillHeight),
                        cornerRadius = CornerRadius(pillHeight / 2f, pillHeight / 2f)
                    )
                }
                // Иконка
                drawCircle(
                    color = color,
                    radius = h * 0.085f,
                    center = Offset(centerX, -h * 0.21f)
                )
                // Подпись-полоска
                val labelWidth = itemWidth * 0.34f
                val labelHeight = (h * 0.065f).coerceAtLeast(2f)
                drawRoundRect(
                    color = color.copy(alpha = color.alpha * 0.85f),
                    topLeft = Offset(centerX - labelWidth / 2f, h * 0.18f),
                    size = Size(labelWidth, labelHeight),
                    cornerRadius = CornerRadius(labelHeight / 2f, labelHeight / 2f)
                )
            }
        }

        else -> Unit
    }
}
