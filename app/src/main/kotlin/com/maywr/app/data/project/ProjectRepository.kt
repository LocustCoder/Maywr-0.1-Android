package com.maywr.app.data.project

import android.content.Context
import com.maywr.app.domain.model.CanvasMode
import com.maywr.app.domain.model.Document
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/** Хранилище проектов (документов) редактора. */
interface ProjectRepository {

    /** Список проектов, отсортированный по времени последнего изменения (сначала новые). */
    val projects: StateFlow<List<Document>>

    /** true после завершения первой загрузки проектов с диска. */
    val isLoaded: StateFlow<Boolean>

    /** Загружает проекты с диска; вызывается один раз при старте приложения. */
    suspend fun load()

    /** Создаёт новый пустой проект и сохраняет его. */
    suspend fun createProject(
        name: String,
        mode: CanvasMode,
        frameWidth: Float = 1080f,
        frameHeight: Float = 1080f
    ): Document

    /** Сохраняет документ (создаёт или перезаписывает). */
    suspend fun save(document: Document)

    /** Удаляет проект по идентификатору. */
    suspend fun delete(projectId: String)
}

/**
 * Файловая реализация хранилища: каждый документ — отдельный JSON-файл
 * в приватной папке приложения files/projects.
 */
class FileProjectRepository(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ProjectRepository {

    private val projectsDir = File(context.applicationContext.filesDir, "projects")
    private val mutex = Mutex()

    private val _projects = MutableStateFlow<List<Document>>(emptyList())
    override val projects: StateFlow<List<Document>> = _projects.asStateFlow()

    private val _isLoaded = MutableStateFlow(false)
    override val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    override suspend fun load() = withContext(ioDispatcher) {
        mutex.withLock {
            val loaded = projectsDir.listFiles { file -> file.isFile && file.extension == "json" }
                ?.mapNotNull { file -> runCatching { DocumentJson.decode(file.readText()) }.getOrNull() }
                ?: emptyList()
            _projects.value = loaded.sortedByDescending { it.updatedAt }
            _isLoaded.value = true
        }
    }

    override suspend fun createProject(
        name: String,
        mode: CanvasMode,
        frameWidth: Float,
        frameHeight: Float
    ): Document = withContext(ioDispatcher) {
        val now = System.currentTimeMillis()
        val document = Document(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifEmpty { DEFAULT_NAME },
            mode = mode,
            frameWidth = frameWidth.coerceAtLeast(MIN_FRAME_SIZE),
            frameHeight = frameHeight.coerceAtLeast(MIN_FRAME_SIZE),
            createdAt = now,
            updatedAt = now
        )
        saveInternal(document)
        document
    }

    override suspend fun save(document: Document) = withContext(ioDispatcher) {
        saveInternal(document.copy(updatedAt = System.currentTimeMillis()))
    }

    override suspend fun delete(projectId: String) = withContext(ioDispatcher) {
        mutex.withLock {
            runCatching { fileFor(projectId).delete() }
            _projects.update { list -> list.filterNot { it.id == projectId } }
        }
    }

    private suspend fun saveInternal(document: Document) {
        mutex.withLock {
            if (!projectsDir.exists()) projectsDir.mkdirs()
            // Запись через временный файл, чтобы не повредить документ при сбое
            val target = fileFor(document.id)
            val temp = File(projectsDir, "${document.id}.json.tmp")
            temp.writeText(DocumentJson.encode(document))
            if (target.exists()) target.delete()
            if (!temp.renameTo(target)) {
                target.writeText(temp.readText())
                temp.delete()
            }
            _projects.update { list ->
                (list.filterNot { it.id == document.id } + document)
                    .sortedByDescending { it.updatedAt }
            }
        }
    }

    private fun fileFor(projectId: String): File = File(projectsDir, "$projectId.json")

    private companion object {
        const val DEFAULT_NAME = "Новый проект"
        const val MIN_FRAME_SIZE = 1f
    }
}
