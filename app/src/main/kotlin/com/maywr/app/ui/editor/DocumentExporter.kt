package com.maywr.app.ui.editor

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import coil3.ImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.toBitmap
import com.maywr.app.domain.model.CanvasMode
import com.maywr.app.domain.model.Document
import com.maywr.app.domain.model.Layer
import com.maywr.app.domain.model.LayerType
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/** Что экспортировать из документа. */
enum class ExportRegion {
    /** Весь документ: фрейм целиком или все видимые слои бесконечного холста. */
    WHOLE_DOCUMENT,

    /** Только выделенный слой. */
    SELECTED_LAYER
}

/** Формат экспортируемого файла. */
enum class ExportFormat(val mimeType: String, val extension: String) {
    PNG("image/png", "png"),
    JPEG("image/jpeg", "jpg")
}

/**
 * Экспорт документа в растровый файл через системный выбор места сохранения (SAF).
 * Рендер выполняется тем же кодом DrawScope, что и холст, поэтому результат совпадает с экраном.
 */
class DocumentExporter(
    context: Context,
    private val imageLoader: ImageLoader,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val appContext = context.applicationContext

    /**
     * Рендерит документ и записывает файл в [destination].
     * @return true при успешной записи.
     */
    suspend fun export(
        document: Document,
        region: ExportRegion,
        selectedLayer: Layer?,
        format: ExportFormat,
        destination: Uri
    ): Boolean = withContext(ioDispatcher) {
        runCatching {
            val layers = when (region) {
                ExportRegion.SELECTED_LAYER -> listOfNotNull(selectedLayer)
                ExportRegion.WHOLE_DOCUMENT -> document.layers.filter { it.visible }
            }
            if (region == ExportRegion.SELECTED_LAYER && layers.isEmpty()) return@runCatching false

            val bounds = computeWorldBounds(document, region, layers)
            val maxSide = max(bounds.width, bounds.height).coerceAtLeast(1f)
            // Крупные документы уменьшаем до MAX_EXPORT_SIDE, мелкие — увеличиваем для чёткости
            val scale = (MAX_EXPORT_SIDE / maxSide)
                .coerceAtMost(MAX_UPSCALE)
                .coerceAtLeast(MIN_EXPORT_SCALE)
            val width = ceil(bounds.width * scale).toInt().coerceIn(1, MAX_EXPORT_SIDE)
            val height = ceil(bounds.height * scale).toInt().coerceIn(1, MAX_EXPORT_SIDE)

            // Загружаем изображения-слои заранее: для растра и SVG используется один загрузчик Coil
            val painters = HashMap<String, Painter>()
            layers.forEach { layer ->
                val imageUri = layer.imageUri
                if (layer.type == LayerType.IMAGE && imageUri != null) {
                    val request = ImageRequest.Builder(appContext).data(imageUri).build()
                    val result = imageLoader.execute(request)
                    if (result is SuccessResult) {
                        val bitmap = result.image.toBitmap()
                        painters[layer.id] = BitmapPainter(bitmap.asImageBitmap())
                    }
                }
            }

            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            try {
                val imageBitmap: ImageBitmap = bitmap.asImageBitmap()
                val composeCanvas = Canvas(imageBitmap)
                val camera = CameraState(
                    offset = Offset(-bounds.left * scale, -bounds.top * scale),
                    scale = scale
                )
                // Измеритель текста с плотностью 1: 1 sp = 1 мировая единица
                val textMeasurer = TextMeasurer(
                    defaultFontFamilyResolver = createFontFamilyResolver(appContext),
                    defaultDensity = Density(1f),
                    defaultLayoutDirection = LayoutDirection.Ltr,
                    cacheSize = 16
                )
                // Фон: PNG выделения и бесконечного холста — прозрачный,
                // фрейм целиком и JPEG — цвет или градиент фона документа
                val drawDocumentBackground = format == ExportFormat.JPEG ||
                    (region == ExportRegion.WHOLE_DOCUMENT && document.mode == CanvasMode.FRAME)
                val outputSize = Size(width.toFloat(), height.toFloat())

                CanvasDrawScope().draw(
                    density = Density(1f),
                    layoutDirection = LayoutDirection.Ltr,
                    canvas = composeCanvas,
                    size = outputSize
                ) {
                    if (drawDocumentBackground) {
                        drawRect(
                            brush = documentBackgroundBrush(document, Offset.Zero, outputSize),
                            topLeft = Offset.Zero,
                            size = outputSize
                        )
                    }
                    drawDocumentLayers(
                        layers = layers,
                        camera = camera,
                        imagePainters = painters,
                        textMeasurer = textMeasurer
                    )
                }

                val bytes = ByteArrayOutputStream().use { stream ->
                    val compressFormat = when (format) {
                        ExportFormat.PNG -> Bitmap.CompressFormat.PNG
                        ExportFormat.JPEG -> Bitmap.CompressFormat.JPEG
                    }
                    val quality = if (format == ExportFormat.PNG) 100 else JPEG_QUALITY
                    bitmap.compress(compressFormat, quality, stream)
                    stream.toByteArray()
                }
                val output = appContext.contentResolver.openOutputStream(destination)
                    ?: return@runCatching false
                output.use { it.write(bytes) }
            } finally {
                bitmap.recycle()
            }
            true
        }.getOrElse { false }
    }

    /** Мировые границы экспортируемой области. */
    private fun computeWorldBounds(
        document: Document,
        region: ExportRegion,
        layers: List<Layer>
    ): Rect {
        if (region == ExportRegion.WHOLE_DOCUMENT && document.mode == CanvasMode.FRAME) {
            return Rect(0f, 0f, document.frameWidth.coerceAtLeast(1f), document.frameHeight.coerceAtLeast(1f))
        }

        var left = Float.POSITIVE_INFINITY
        var top = Float.POSITIVE_INFINITY
        var right = Float.NEGATIVE_INFINITY
        var bottom = Float.NEGATIVE_INFINITY
        layers.forEach { layer ->
            val bounds = layerBoundsWorld(layer)
            left = min(left, bounds.left)
            top = min(top, bounds.top)
            right = max(right, bounds.right)
            bottom = max(bottom, bounds.bottom)
        }
        if (left > right || top > bottom) {
            // Пустой бесконечный холст — отдаём квадрат с фоном
            return Rect(0f, 0f, EMPTY_EXPORT_SIZE, EMPTY_EXPORT_SIZE)
        }
        val padding = if (region == ExportRegion.SELECTED_LAYER) SELECTION_PADDING else INFINITE_PADDING
        return Rect(left - padding, top - padding, right + padding, bottom + padding)
    }

    /** Ограничивающий прямоугольник слоя в мировых координатах с учётом поворота и толщины линии. */
    private fun layerBoundsWorld(layer: Layer): Rect {
        val corners = layerCornersWorld(layer)
        var left = corners.minOf { it.x }
        var top = corners.minOf { it.y }
        var right = corners.maxOf { it.x }
        var bottom = corners.maxOf { it.y }
        if (layer.type == LayerType.LINE) {
            val halfStroke = (layer.strokeWidth.takeIf { it > 0f } ?: 4f) / 2f
            left -= halfStroke
            top -= halfStroke
            right += halfStroke
            bottom += halfStroke
        }
        return Rect(left, top, right, bottom)
    }

    private companion object {
        const val MAX_EXPORT_SIDE = 4096
        const val MAX_UPSCALE = 4f
        const val MIN_EXPORT_SCALE = 0.01f
        const val JPEG_QUALITY = 92
        const val EMPTY_EXPORT_SIZE = 512f
        const val INFINITE_PADDING = 24f
        const val SELECTION_PADDING = 12f
    }
}
