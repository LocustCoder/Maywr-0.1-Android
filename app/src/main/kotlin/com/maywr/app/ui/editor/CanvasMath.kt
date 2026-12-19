package com.maywr.app.ui.editor

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import com.maywr.app.domain.model.CanvasMode
import com.maywr.app.domain.model.Document
import com.maywr.app.domain.model.Layer
import com.maywr.app.domain.model.LayerType
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Пределы масштаба камеры. */
const val MIN_CAMERA_SCALE = 0.02f
const val MAX_CAMERA_SCALE = 32f

/** Шаг изменения масштаба кнопками «+» / «−». */
const val ZOOM_STEP = 1.25f

/** Минимальный размер слоя в мировых единицах. */
const val MIN_LAYER_SIZE = 4f

/** Смещение маркера поворота от верхней грани слоя на экране. */
val ROTATION_HANDLE_OFFSET = 36.dp

/** Радиус зоны попадания пальцем по маркеру трансформации. */
val HANDLE_TOUCH_RADIUS = 28.dp

/** Переводит точку из мировых координат в экранные. */
fun worldToScreen(point: Offset, camera: CameraState): Offset =
    Offset(point.x * camera.scale + camera.offset.x, point.y * camera.scale + camera.offset.y)

/** Переводит точку из экранных координат в мировые. */
fun screenToWorld(point: Offset, camera: CameraState): Offset =
    Offset((point.x - camera.offset.x) / camera.scale, (point.y - camera.offset.y) / camera.scale)

/**
 * Начальная камера, вписывающая документ в область просмотра.
 * Для фрейма — целиком с отступами [paddingPx]; для бесконечного холста —
 * начало координат в центре экрана с масштабом 100 %.
 */
fun computeFittedCamera(
    document: Document,
    viewportWidth: Float,
    viewportHeight: Float,
    paddingPx: Float
): CameraState {
    val viewportCenter = Offset(viewportWidth / 2f, viewportHeight / 2f)
    return when (document.mode) {
        CanvasMode.INFINITE -> CameraState(offset = viewportCenter, scale = 1f)

        CanvasMode.FRAME -> {
            val frameWidth = document.frameWidth.coerceAtLeast(1f)
            val frameHeight = document.frameHeight.coerceAtLeast(1f)
            val availableWidth = (viewportWidth - paddingPx * 2f).coerceAtLeast(1f)
            val availableHeight = (viewportHeight - paddingPx * 2f).coerceAtLeast(1f)
            val scale = min(availableWidth / frameWidth, availableHeight / frameHeight)
                .coerceIn(MIN_CAMERA_SCALE, MAX_CAMERA_SCALE)
            val frameCenter = Offset(frameWidth / 2f, frameHeight / 2f)
            CameraState(
                offset = viewportCenter - frameCenter * scale,
                scale = scale
            )
        }
    }
}

/**
 * Изменяет камеру жестом: [centroid] — центр жеста на экране, [pan] — сдвиг в пикселях,
 * [zoom] — множитель масштаба. Точка мира под [centroid] остаётся на месте.
 */
fun transformCamera(camera: CameraState, centroid: Offset, pan: Offset, zoom: Float): CameraState {
    val newScale = (camera.scale * zoom).coerceIn(MIN_CAMERA_SCALE, MAX_CAMERA_SCALE)
    val ratio = newScale / camera.scale
    val newOffset = (camera.offset + pan - centroid) * ratio + centroid
    return CameraState(offset = newOffset, scale = newScale)
}

/** Переводит локальную точку слоя (относительно центра, без поворота) в мировые координаты. */
fun localToWorld(layer: Layer, local: Offset): Offset {
    val radians = Math.toRadians(layer.rotation.toDouble())
    val cosA = cos(radians).toFloat()
    val sinA = sin(radians).toFloat()
    return Offset(
        x = layer.centerX + local.x * cosA - local.y * sinA,
        y = layer.centerY + local.x * sinA + local.y * cosA
    )
}

/** Переводит мировую точку в локальные координаты слоя (относительно центра, без поворота). */
fun worldToLocal(layer: Layer, world: Offset): Offset {
    val dx = world.x - layer.centerX
    val dy = world.y - layer.centerY
    val radians = Math.toRadians((-layer.rotation).toDouble())
    val cosA = cos(radians).toFloat()
    val sinA = sin(radians).toFloat()
    return Offset(
        x = dx * cosA - dy * sinA,
        y = dx * sinA + dy * cosA
    )
}

/** Углы слоя в мировых координатах: по часовой стрелке от верхнего левого. */
fun layerCornersWorld(layer: Layer): List<Offset> {
    val halfWidth = layer.width / 2f
    val halfHeight = layer.height / 2f
    return listOf(
        localToWorld(layer, Offset(-halfWidth, -halfHeight)),
        localToWorld(layer, Offset(halfWidth, -halfHeight)),
        localToWorld(layer, Offset(halfWidth, halfHeight)),
        localToWorld(layer, Offset(-halfWidth, halfHeight))
    )
}

/** Концы линии в мировых координатах: начало и конец. */
fun layerLineEndpointsWorld(layer: Layer): Pair<Offset, Offset> =
    localToWorld(layer, Offset(-layer.width / 2f, 0f)) to
        localToWorld(layer, Offset(layer.width / 2f, 0f))

/** Экранная позиция маркера трансформации [handle]. */
fun handleScreenPosition(
    layer: Layer,
    handle: TransformHandle,
    camera: CameraState,
    rotationOffsetWorld: Float
): Offset {
    val halfWidth = layer.width / 2f
    val halfHeight = layer.height / 2f
    val local = when (handle) {
        TransformHandle.ROTATE -> Offset(0f, -halfHeight - rotationOffsetWorld)
        TransformHandle.TOP_LEFT -> Offset(-halfWidth, -halfHeight)
        TransformHandle.TOP_RIGHT -> Offset(halfWidth, -halfHeight)
        TransformHandle.BOTTOM_RIGHT -> Offset(halfWidth, halfHeight)
        TransformHandle.BOTTOM_LEFT -> Offset(-halfWidth, halfHeight)
        TransformHandle.LINE_START -> Offset(-halfWidth, 0f)
        TransformHandle.LINE_END -> Offset(halfWidth, 0f)
    }
    return worldToScreen(localToWorld(layer, local), camera)
}

/**
 * Ищет маркер трансформации под точкой [screenPoint].
 * Маркер поворота проверяется первым, затем углы (или концы линии).
 */
fun findHandleHit(
    layer: Layer,
    camera: CameraState,
    screenPoint: Offset,
    touchRadiusPx: Float,
    rotationOffsetWorld: Float
): TransformHandle? {
    val candidates = buildList {
        add(TransformHandle.ROTATE)
        if (layer.type == LayerType.LINE) {
            add(TransformHandle.LINE_START)
            add(TransformHandle.LINE_END)
        } else {
            add(TransformHandle.TOP_LEFT)
            add(TransformHandle.TOP_RIGHT)
            add(TransformHandle.BOTTOM_RIGHT)
            add(TransformHandle.BOTTOM_LEFT)
        }
    }
    return candidates.firstOrNull { handle ->
        (handleScreenPosition(layer, handle, camera, rotationOffsetWorld) - screenPoint).getDistance() <= touchRadiusPx
    }
}

/**
 * Проверяет, попадает ли точка мира в слой с учётом его поворота.
 * [tolerance] — допуск в мировых единицах (например, для удобного попадания пальцем).
 */
fun isPointInsideLayer(point: Offset, layer: Layer, tolerance: Float): Boolean {
    val local = worldToLocal(layer, point)
    val halfWidth = layer.width / 2f + tolerance
    return when (layer.type) {
        LayerType.LINE -> {
            val halfStroke = layer.strokeWidth.coerceAtLeast(1f) / 2f + tolerance
            abs(local.x) <= halfWidth && abs(local.y) <= halfStroke
        }

        else -> abs(local.x) <= halfWidth && abs(local.y) <= layer.height / 2f + tolerance
    }
}

/** Угол вектора в градусах (0 — вправо, по часовой стрелке). */
fun angleDegrees(vector: Offset): Float =
    Math.toDegrees(atan2(vector.y.toDouble(), vector.x.toDouble())).toFloat()

/** Приводит угол к диапазону (-180; 180]. */
fun normalizeAngle(degrees: Float): Float {
    var angle = degrees % 360f
    if (angle > 180f) angle -= 360f
    if (angle <= -180f) angle += 360f
    return angle
}
