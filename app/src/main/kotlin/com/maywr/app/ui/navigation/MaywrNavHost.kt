package com.maywr.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.maywr.app.data.image.ImageStore
import com.maywr.app.ui.AppViewModel
import com.maywr.app.ui.editor.EditorScreen
import com.maywr.app.ui.editor.EditorViewModel
import com.maywr.app.ui.projects.ProjectsScreen

/** Маршруты навигации приложения. */
object Routes {
    const val PROJECTS = "projects"
    const val ARG_PROJECT_ID = "projectId"
    const val EDITOR = "editor/{$ARG_PROJECT_ID}"

    fun editor(projectId: String): String = "editor/$projectId"
}

/**
 * Корневой граф навигации: экран проектов и редактор документа.
 */
@Composable
fun MaywrNavHost(appViewModel: AppViewModel) {
    val navController = rememberNavController()
    val projects by appViewModel.projects.collectAsState()
    val uiSkin by appViewModel.uiSkin.collectAsState()
    val context = LocalContext.current
    // Хранилище импортированных изображений общее для всех сессий редактора
    val imageStore = remember { ImageStore(context) }

    NavHost(
        navController = navController,
        startDestination = Routes.PROJECTS
    ) {
        composable(route = Routes.PROJECTS) {
            ProjectsScreen(
                projects = projects,
                uiSkin = uiSkin,
                onSkinSelected = appViewModel::setUiSkin,
                onCreateProject = { name, mode, frameWidth, frameHeight ->
                    appViewModel.createProject(name, mode, frameWidth, frameHeight) { newId ->
                        navController.navigate(Routes.editor(newId))
                    }
                },
                onRenameProject = appViewModel::renameProject,
                onDeleteProject = appViewModel::deleteProject,
                onOpenProject = { projectId ->
                    navController.navigate(Routes.editor(projectId))
                }
            )
        }

        composable(
            route = Routes.EDITOR,
            arguments = listOf(
                navArgument(Routes.ARG_PROJECT_ID) { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString(Routes.ARG_PROJECT_ID).orEmpty()

            // ViewModel редактора создаётся фабрикой с общим репозиторием проектов
            val editorViewModel: EditorViewModel = viewModel(
                key = "editor-$projectId",
                factory = object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T {
                        return EditorViewModel(projectId, appViewModel.projectRepository, imageStore) as T
                    }
                }
            )

            EditorScreen(
                viewModel = editorViewModel,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
