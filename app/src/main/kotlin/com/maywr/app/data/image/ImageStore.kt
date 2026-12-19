package com.maywr.app.data.image

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Результат импорта изображения в приватное хранилище приложения.
 *
 * @param uri URI файла-копии внутри files/images
 * @param width исходная ширина в пикселях (для SVG — размер по умолчанию)
 * @param height исходная высота в пикселях (для SVG — размер по умолчанию)
 */
data class ImportedImage(
    val uri: String,
    val width: Int,
    val height: Int
)

/**
 * Импорт изображений (растровых и SVG) в приватную папку files/images.
 * Копия нужна, чтобы документ не зависел от временного доступа к файлу из галереи.
 */
class ImageStore(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val appContext = context.applicationContext
    private val imagesDir = File(appContext.filesDir, "images")

    /** Копирует изображение по [uri] в хранилище; возвращает null при ошибке. */
    suspend fun import(uri: Uri): ImportedImage? = withContext(ioDispatcher) {
        runCatching {
            if (!imagesDir.exists()) imagesDir.mkdirs()

            val mime = appContext.contentResolver.getType(uri).orEmpty().lowercase()
            val extension = when {
                mime.contains("svg") -> "svg"
                mime.contains("png") -> "png"
                mime.contains("webp") -> "webp"
                mime.contains("gif") -> "gif"
                mime.contains("bmp") -> "bmp"
                else -> "jpg"
            }

            val target = File(imagesDir, "${UUID.randomUUID()}.$extension")
            val input = appContext.contentResolver.openInputStream(uri) ?: return@runCatching null
            input.use { source ->
                target.outputStream().use { output -> source.copyTo(output) }
            }
            if (target.length() == 0L) {
                target.delete()
                return@runCatching null
            }

            // Размеры SVG заранее не читаем: слой создаётся квадратным и масштабируется маркерами
            val (width, height) = if (extension == "svg") {
                DEFAULT_SVG_SIZE to DEFAULT_SVG_SIZE
            } else {
                readRasterSize(target)
            }
            ImportedImage(uri = Uri.fromFile(target).toString(), width = width, height = height)
        }.getOrNull()
    }

    private fun readRasterSize(file: File): Pair<Int, Int> {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, options)
        return if (options.outWidth > 0 && options.outHeight > 0) {
            options.outWidth to options.outHeight
        } else {
            DEFAULT_SVG_SIZE to DEFAULT_SVG_SIZE
        }
    }

    private companion object {
        const val DEFAULT_SVG_SIZE = 240
    }
}
