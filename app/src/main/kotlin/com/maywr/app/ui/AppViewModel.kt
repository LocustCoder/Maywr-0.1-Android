package com.maywr.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.maywr.app.data.project.FileProjectRepository
import com.maywr.app.data.project.ProjectRepository
import com.maywr.app.data.settings.UserSettingsRepository
import com.maywr.app.domain.model.CanvasMode
import com.maywr.app.domain.model.Document
import com.maywr.app.ui.skin.UiSkin
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Корневая ViewModel приложения: общие настройки интерфейса и список проектов.
 * Экземпляр репозитория проектов общий для всех экранов.
 */
class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = UserSettingsRepository(application)

    /** Репозиторий проектов; используется также редактором. */
    val projectRepository: ProjectRepository = FileProjectRepository(application)

    /** Выбранный скин интерфейса. */
    val uiSkin: StateFlow<UiSkin> = settingsRepository.uiSkin
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = UiSkin.Default
        )

    /** Список проектов для экрана «Проекты». */
    val projects: StateFlow<List<Document>> = projectRepository.projects

    init {
        viewModelScope.launch {
            projectRepository.load()
        }
    }

    /** Переключает скин интерфейса и сохраняет выбор в DataStore. */
    fun setUiSkin(skin: UiSkin) {
        viewModelScope.launch {
            settingsRepository.setUiSkin(skin)
        }
    }

    /** Создаёт проект; после сохранения вызывает [onCreated] с идентификатором нового документа. */
    fun createProject(
        name: String,
        mode: CanvasMode,
        frameWidth: Float,
        frameHeight: Float,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            val document = projectRepository.createProject(name, mode, frameWidth, frameHeight)
            onCreated(document.id)
        }
    }

    /** Переименовывает проект, сохраняя остальные свойства документа. */
    fun renameProject(projectId: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val document = projectRepository.projects.value.firstOrNull { it.id == projectId } ?: return@launch
            projectRepository.save(document.copy(name = trimmed))
        }
    }

    /** Удаляет проект по идентификатору. */
    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            projectRepository.delete(projectId)
        }
    }
}
