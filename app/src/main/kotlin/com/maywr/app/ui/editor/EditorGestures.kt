package com.maywr.app.ui.editor

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.positionChanged

/**
 * Единый обработчик жестов холста.
 *
 * В отличие от стандартных детекторов, режим жеста выбирается в момент начала движения:
 * - маркер или фигура под пальцем — трансформация слоя (ведёт один палец);
 * - пустое место или два пальца — камера (панорама и масштаб);
 * - касание без движения — [onTap].
 *
 * [onGestureStart] возвращает true, если жест управляет камерой.
 */
internal suspend fun PointerInputScope.detectCanvasGestures(
    onGestureStart: (start: Offset, pointerCount: Int) -> Boolean,
    onPointerDrag: (position: Offset) -> Unit,
    onCameraGesture: (centroid: Offset, pan: Offset, zoom: Float) -> Unit,
    onGestureEnd: () -> Unit,
    onTap: (position: Offset) -> Unit
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val start = down.position
        down.consume()

        var started = false
        var cameraMode = false

        while (true) {
            val event = awaitPointerEvent()
            val pressed = event.changes.filter { it.pressed }
            if (pressed.isEmpty()) break

            if (!started) {
                // Ждём превышения порога касания, чтобы отличить тап от перетаскивания
                val movedEnough = pressed.any { change ->
                    (change.position - start).getDistance() > viewConfiguration.touchSlop
                }
                if (!movedEnough) continue
                started = true
                cameraMode = onGestureStart(start, pressed.size)
            }

            if (cameraMode) {
                // Центроид берётся по предыдущим позициям — как в detectTransformGestures
                val zoom = event.calculateZoom()
                val pan = event.calculatePan()
                val centroid = event.calculateCentroid(useCurrent = false)
                onCameraGesture(centroid, pan, zoom)
            } else {
                // Жесты слоя и черновика ведёт палец, начавший жест
                val primary = event.changes.firstOrNull { it.id == down.id && it.pressed }
                    ?: pressed.firstOrNull()
                if (primary != null) onPointerDrag(primary.position)
            }

            event.changes.forEach { change ->
                if (change.positionChanged()) change.consume()
            }
        }

        if (started) onGestureEnd() else onTap(start)
    }
}
