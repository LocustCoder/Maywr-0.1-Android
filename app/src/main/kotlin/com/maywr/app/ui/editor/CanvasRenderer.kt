package com.maywr.app.ui.editor

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImagePainter
import com.maywr.app.domain.model.CanvasMode
import com.maywr.app.domain.model.Document
import com.maywr.app.domain.model.Layer
import com.maywr.app.domain.model.LayerType
import kotlin.math.floor
import kotlin.math.min

// Шаги сетки в мировых единицах; выбирается первый, при котором клетка достаточно крупная на экране
private val GRID_STEPS = floatArrayOf(10f, 25f, 50f, 100f, 250f, 500f, 1000f, 2500f, 5000f)
private const val MIN_GRID_CELL_DP = 28f
private const val DEFAULT_LINE_STROKE = 4f
private const val IMAGE_PLACEHOLDER_CORNER = 12f
private const val HANDLE_RADIUS_DP = 6f
private const val ROTATE_HANDLE_RADIUS_DP = 7f

/**
 * Отрисовывает холст редактора: фон, сетку, фрейм, слои документа,
 * черновик создаваемой фигуры и маркеры трансформации выделенного слоя.
 */
fun DrawScope.drawEditorCanvas(
    document: Document,
    camera: CameraState,
    selectedLayerId: String?,
    draftLayer: Layer?,
    imagePainters: Map<String, Painter>,
    textMeasurer: TextMeasurer,
    backgroundColor: Color,
    gridColor: Color,
    frameBorderColor: Color,
    selectionColor: Color
) {
    // Внешний фон экрана (вокруг фрейма)
    drawRect(color = backgroundColor)

    val topLeftWorld = screenToWorld(Offset.Zero, camera)
    val bottomRightWorld = screenToWorld(Offset(size.width, size.height), camera)
    val visibleWorld = Rect(
        left = topLeftWorld.x,
        top = topLeftWorld.y,
        right = bottomRightWorld.x,
        bottom = bottomRightWorld.y
    )

    // Подбираем шаг сетки, чтобы клетки не сливались
    val minCellPx = MIN_GRID_CELL_DP.dp.toPx()
    val gridStep = GRID_STEPS.firstOrNull { step -> step * camera.scale >= minCellPx } ?: GRID_STEPS.last()

    when (document.mode) {
        CanvasMode.INFINITE -> {
            // Фон рабочей области бесконечного холста: цвет или градиент документа
            drawRect(
                brush = documentBackgroundBrush(document, Offset.Zero, size),
                topLeft = Offset.Zero,
                size = size
            )
            drawGrid(step = gridStep, camera = camera, color = gridColor, visibleWorld = visibleWorld)
        }

        CanvasMode.FRAME -> {
            val frameTopLeft = worldToScreen(Offset.Zero, camera)
            val frameSize = Size(document.frameWidth * camera.scale, document.frameHeight * camera.scale)

            // Мягкая тень под фреймом, чтобы он отделялся от тёмного фона
            drawRect(
                color = Color.Black.copy(alpha = 0.35f),
                topLeft = frameTopLeft + Offset(0f, 4.dp.toPx()),
                size = frameSize
            )
            // Фон фрейма: однотонный цвет или градиент под углом
            drawRect(
                brush = documentBackgroundBrush(document, frameTopLeft, frameSize),
                topLeft = frameTopLeft,
                size = frameSize
            )
            // Сетка рисуется только внутри фрейма
            clipRect(
                left = frameTopLeft.x,
                top = frameTopLeft.y,
                right = frameTopLeft.x + frameSize.width,
                bottom = frameTopLeft.y + frameSize.height
            ) {
                drawGrid(step = gridStep, camera = camera, color = gridColor, visibleWorld = visibleWorld)
            }
            drawRect(
                color = frameBorderColor,
                topLeft = frameTopLeft,
                size = frameSize,
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }

    // Слои от нижнего к верхнему
    drawDocumentLayers(document.layers, camera, imagePainters, textMeasurer)

    // Черновик создаваемой фигуры поверх остальных слоёв
    if (draftLayer != null) {
        drawLayerInWorld(
            draftLayer.copy(opacity = draftLayer.opacity * 0.9f),
            camera,
            imagePainters,
            textMeasurer
        )
    }

    // Маркеры трансформации выделенного слоя (в экранных координатах, постоянного размера)
    val selectedLayer = document.layers.firstOrNull { it.id == selectedLayerId && it.visible }
    if (selectedLayer != null) {
        drawSelectionOverlay(selectedLayer, camera, selectionColor)
    }
}

/**
 * Рисует переданные слои в порядке списка (от нижнего к верхнему).
 * Используется и холстом на экране, и экспортом документа.
 */
fun DrawScope.drawDocumentLayers(
    layers: List<Layer>,
    camera: CameraState,
    imagePainters: Map<String, Painter>,
    textMeasurer: TextMeasurer
) {
    layers.forEach { layer ->
        if (!layer.visible) return@forEach
        drawLayerInWorld(layer, camera, imagePainters, textMeasurer)
    }
}

/** Рисует слой в мировых координатах через трансформацию холста. */
private fun DrawScope.drawLayerInWorld(
    layer: Layer,
    camera: CameraState,
    imagePainters: Map<String, Painter>,
    textMeasurer: TextMeasurer
) {
    val screenCenter = worldToScreen(Offset(layer.centerX, layer.centerY), camera)
    withTransform({
        translate(left = screenCenter.x, top = screenCenter.y)
        rotate(degrees = layer.rotation, pivot = Offset.Zero)
        scale(scaleX = camera.scale, scaleY = camera.scale, pivot = Offset.Zero)
    }) {
        drawLayer(layer, imagePainters, textMeasurer)
    }
}

/** Рисует сетку с шагом [step] только в пределах видимой области мира [visibleWorld]. */
private fun DrawScope.drawGrid(
    step: Float,
    camera: CameraState,
    color: Color,
    visibleWorld: Rect
) {
    val topScreen = visibleWorld.top * camera.scale + camera.offset.y
    val bottomScreen = visibleWorld.bottom * camera.scale + camera.offset.y
    var x = floor(visibleWorld.left / step) * step
    while (x <= visibleWorld.right) {
        val screenX = x * camera.scale + camera.offset.x
        drawLine(
            color = color,
            start = Offset(screenX, topScreen),
            end = Offset(screenX, bottomScreen),
            strokeWidth = 1f
        )
        x += step
    }

    val leftScreen = visibleWorld.left * camera.scale + camera.offset.x
    val rightScreen = visibleWorld.right * camera.scale + camera.offset.x
    var y = floor(visibleWorld.top / step) * step
    while (y <= visibleWorld.bottom) {
        val screenY = y * camera.scale + camera.offset.y
        drawLine(
            color = color,
            start = Offset(leftScreen, screenY),
            end = Offset(rightScreen, screenY),
            strokeWidth = 1f
        )
        y += step
    }
}

/**
 * Рисует слой в локальных координатах: центр слоя в начале координат,
 * единицы измерения — мировые (масштаб и поворот уже применены трансформацией).
 */
private fun DrawScope.drawLayer(
    layer: Layer,
    imagePainters: Map<String, Painter>,
    textMeasurer: TextMeasurer
) {
    val opacity = layer.opacity.coerceIn(0f, 1f)
    val fill = Color(layer.fillColor).let { it.copy(alpha = it.alpha * opacity) }
    val stroke = Color(layer.strokeColor).let { it.copy(alpha = it.alpha * opacity) }
    val topLeft = Offset(-layer.width / 2f, -layer.height / 2f)
    val layerSize = Size(layer.width, layer.height)

    when (layer.type) {
        LayerType.RECTANGLE -> {
            val radius = layer.cornerRadius.coerceIn(0f, min(layer.width, layer.height) / 2f)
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

        LayerType.ELLIPSE -> {
            drawOval(color = fill, topLeft = topLeft, size = layerSize)
            if (layer.strokeWidth > 0f) {
                drawOval(
                    color = stroke,
                    topLeft = topLeft,
                    size = layerSize,
                    style = Stroke(width = layer.strokeWidth)
                )
            }
        }

        LayerType.LINE -> {
            val lineWidth = layer.strokeWidth.takeIf { it > 0f } ?: DEFAULT_LINE_STROKE
            drawLine(
                color = stroke,
                start = Offset(-layer.width / 2f, 0f),
                end = Offset(layer.width / 2f, 0f),
                strokeWidth = lineWidth,
                cap = StrokeCap.Round
            )
        }

        // Изображение рисуется загруженным painter'ом Coil (растр или SVG),
        // пока идёт загрузка или произошла ошибка — рисуется заглушка
        LayerType.IMAGE -> {
            val painter = imagePainters[layer.id] as? AsyncImagePainter
            if (painter != null && painter.state.value is AsyncImagePainter.State.Success) {
                with(painter) {
                    draw(size = layerSize, alpha = opacity)
                }
            } else {
                val corner = CornerRadius(IMAGE_PLACEHOLDER_CORNER, IMAGE_PLACEHOLDER_CORNER)
                drawRoundRect(
                    color = Color(0xFF25282E).copy(alpha = opacity),
                    topLeft = topLeft,
                    size = layerSize,
                    cornerRadius = corner
                )
                drawRoundRect(
                    color = stroke,
                    topLeft = topLeft,
                    size = layerSize,
                    cornerRadius = corner,
                    style = Stroke(width = 2f)
                )
                drawLine(
                    color = stroke.copy(alpha = stroke.alpha * 0.5f),
                    start = topLeft,
                    end = Offset(-topLeft.x, -topLeft.y),
                    strokeWidth = 2f
                )
                drawLine(
                    color = stroke.copy(alpha = stroke.alpha * 0.5f),
                    start = Offset(topLeft.x, -topLeft.y),
                    end = Offset(-topLeft.x, topLeft.y),
                    strokeWidth = 2f
                )
            }
        }

        // Контейнеры, текст, кнопки, скроллбар и готовые компоненты Material 3
        else -> drawComponentLayer(layer, opacity, textMeasurer)
    }
}

/**
 * Рамка выделения и маркеры трансформации поверх слоя.
 * Рисуется в экранных координатах, поэтому маркеры одинакового размера при любом масштабе.
 */
private fun DrawScope.drawSelectionOverlay(layer: Layer, camera: CameraState, color: Color) {
    val rotationOffsetWorld = ROTATION_HANDLE_OFFSET.toPx() / camera.scale
    val lineWidth = 1.5.dp.toPx()

    val outlinePoints: List<Offset>
    val handlePoints: List<Offset>

    if (layer.type == LayerType.LINE) {
        val (startWorld, endWorld) = layerLineEndpointsWorld(layer)
        val startScreen = worldToScreen(startWorld, camera)
        val endScreen = worldToScreen(endWorld, camera)
        // Рамка линии — сам отрезок между концами
        drawLine(color = color, start = startScreen, end = endScreen, strokeWidth = lineWidth)
        outlinePoints = listOf(startScreen, endScreen)
        handlePoints = listOf(startScreen, endScreen)
    } else {
        val corners = layerCornersWorld(layer).map { worldToScreen(it, camera) }
        val path = Path().apply {
            moveTo(corners[0].x, corners[0].y)
            lineTo(corners[1].x, corners[1].y)
            lineTo(corners[2].x, corners[2].y)
            lineTo(corners[3].x, corners[3].y)
            close()
        }
        drawPath(path = path, color = color, style = Stroke(width = lineWidth))
        outlinePoints = corners
        handlePoints = corners
    }

    // Линия от середины верхней грани к маркеру поворота
    val topCenterLocal = if (layer.type == LayerType.LINE) Offset.Zero else Offset(0f, -layer.height / 2f)
    val topCenterScreen = worldToScreen(localToWorld(layer, topCenterLocal), camera)
    val rotateScreen = worldToScreen(
        localToWorld(layer, Offset(0f, -layer.height / 2f - rotationOffsetWorld)),
        camera
    )
    drawLine(color = color, start = topCenterScreen, end = rotateScreen, strokeWidth = lineWidth)

    handlePoints.forEach { point -> drawHandle(point, color, HANDLE_RADIUS_DP) }
    drawHandle(rotateScreen, color, ROTATE_HANDLE_RADIUS_DP)
}

/** Круглый маркер с тёмной окантовкой, чтобы читался на любом фоне. */
private fun DrawScope.drawHandle(center: Offset, color: Color, radiusDp: Float) {
    val radius = radiusDp.dp.toPx()
    drawCircle(color = Color(0xFF121316), radius = radius + 2.dp.toPx(), center = center)
    drawCircle(color = color, radius = radius, center = center)
}
