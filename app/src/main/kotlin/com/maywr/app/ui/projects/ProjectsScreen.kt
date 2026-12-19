package com.maywr.app.ui.projects

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maywr.app.R
import com.maywr.app.domain.model.CanvasMode
import com.maywr.app.domain.model.Document
import com.maywr.app.ui.components.MaywrBackdrop
import com.maywr.app.ui.components.MaywrButton
import com.maywr.app.ui.components.MaywrDialog
import com.maywr.app.ui.components.LocalGlassBackdrop
import com.maywr.app.ui.components.MaywrIconButton
import com.maywr.app.ui.components.MaywrPanel
import com.maywr.app.ui.components.glassBackdropSource
import com.maywr.app.ui.components.rememberGlassBackdropState
import com.maywr.app.ui.skin.LocalUiSkin
import com.maywr.app.ui.skin.UiSkin
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val MAX_NAME_LENGTH = 60
private const val MIN_FRAME_SIZE = 1
private const val MAX_FRAME_SIZE = 10000
private const val DEFAULT_FRAME_SIZE = 1080f

/**
 * Экран списка проектов: создание, открытие, переименование и удаление,
 * а также переключатель оформления интерфейса.
 */
@Composable
fun ProjectsScreen(
    projects: List<Document>,
    uiSkin: UiSkin,
    onSkinSelected: (UiSkin) -> Unit,
    onCreateProject: (name: String, mode: CanvasMode, frameWidth: Float, frameHeight: Float) -> Unit,
    onRenameProject: (projectId: String, newName: String) -> Unit,
    onDeleteProject: (projectId: String) -> Unit,
    onOpenProject: (projectId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var showSkinDialog by remember { mutableStateOf(false) }
    var projectToRename by remember { mutableStateOf<Document?>(null) }
    var projectToDelete by remember { mutableStateOf<Document?>(null) }

    // Фон экрана — источник реального размытия под стеклянными панелями Liquid Glass
    val glassBackdrop = rememberGlassBackdropState()

    CompositionLocalProvider(LocalGlassBackdrop provides glassBackdrop) {
    Box(modifier = modifier.fillMaxSize()) {
        MaywrBackdrop(
            modifier = Modifier
                .matchParentSize()
                .glassBackdropSource(glassBackdrop)
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // Заголовок и кнопка настроек оформления
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.projects_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.app_tagline),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                MaywrIconButton(onClick = { showSkinDialog = true }) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = stringResource(R.string.skin_open_cd)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 12.dp,
                    bottom = 112.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (projects.isEmpty()) {
                    item(key = "empty") {
                        EmptyProjectsPanel(onCreate = { showCreateDialog = true })
                    }
                } else {
                    items(items = projects, key = { it.id }) { project ->
                        ProjectCard(
                            project = project,
                            onOpen = { onOpenProject(project.id) },
                            onRename = { projectToRename = project },
                            onDelete = { projectToDelete = project }
                        )
                    }
                }
            }
        }

        // Основная кнопка создания проекта закреплена внизу
        MaywrButton(
            onClick = { showCreateDialog = true },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            selected = true
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.projects_new),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
    }

    if (showCreateDialog) {
        CreateProjectDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name, mode, width, height ->
                showCreateDialog = false
                onCreateProject(name, mode, width, height)
            }
        )
    }

    if (showSkinDialog) {
        SkinDialog(
            uiSkin = uiSkin,
            onSkinSelected = onSkinSelected,
            onDismiss = { showSkinDialog = false }
        )
    }

    projectToRename?.let { project ->
        RenameProjectDialog(
            project = project,
            onDismiss = { projectToRename = null },
            onConfirm = { newName ->
                onRenameProject(project.id, newName)
                projectToRename = null
            }
        )
    }

    projectToDelete?.let { project ->
        DeleteProjectDialog(
            project = project,
            onDismiss = { projectToDelete = null },
            onConfirm = {
                onDeleteProject(project.id)
                projectToDelete = null
            }
        )
    }
}

@Composable
private fun EmptyProjectsPanel(onCreate: () -> Unit) {
    MaywrPanel(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.projects_empty_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.projects_empty_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        MaywrButton(onClick = onCreate, selected = true) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.projects_new),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun ProjectCard(
    project: Document,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val shape = if (LocalUiSkin.current == UiSkin.LIQUID_GLASS) {
        RoundedCornerShape(30.dp)
    } else {
        MaterialTheme.shapes.extraLarge
    }
    MaywrPanel(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onOpen),
        contentPadding = PaddingValues(start = 20.dp, top = 16.dp, bottom = 16.dp, end = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = project.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = projectMeta(project),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formatUpdatedAt(project.updatedAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            MaywrIconButton(onClick = onRename) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = stringResource(R.string.project_edit_cd)
                )
            }
            MaywrIconButton(onClick = onDelete, destructive = true) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.project_delete_cd)
                )
            }
        }
    }
}

@Composable
private fun projectMeta(project: Document): String {
    val modeText = when (project.mode) {
        CanvasMode.INFINITE -> stringResource(R.string.project_mode_infinite)
        CanvasMode.FRAME -> buildString {
            append(stringResource(R.string.project_mode_frame))
            append(' ')
            append(
                stringResource(
                    R.string.project_frame_size,
                    formatDimension(project.frameWidth),
                    formatDimension(project.frameHeight)
                )
            )
        }
    }
    return "$modeText · ${stringResource(R.string.project_layers_count, project.layers.size)}"
}

private fun formatDimension(value: Float): String =
    if (value % 1f == 0f) value.toInt().toString() else String.format(Locale.US, "%.1f", value)

private fun formatUpdatedAt(timestamp: Long): String =
    if (timestamp <= 0L) "" else SimpleDateFormat("d MMM yyyy, HH:mm", Locale.getDefault()).format(Date(timestamp))

@Composable
private fun CreateProjectDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, mode: CanvasMode, frameWidth: Float, frameHeight: Float) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(CanvasMode.INFINITE) }
    var widthText by remember { mutableStateOf("1080") }
    var heightText by remember { mutableStateOf("1080") }

    val width = widthText.toFloatOrNull()
    val height = heightText.toFloatOrNull()
    val widthValid = width != null && width in MIN_FRAME_SIZE.toFloat()..MAX_FRAME_SIZE.toFloat()
    val heightValid = height != null && height in MIN_FRAME_SIZE.toFloat()..MAX_FRAME_SIZE.toFloat()
    val isSizeValid = mode == CanvasMode.INFINITE || (widthValid && heightValid)
    val defaultName = stringResource(R.string.project_default_name)

    MaywrDialog(
        title = stringResource(R.string.dialog_create_title),
        onDismissRequest = onDismiss
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { value -> name = value.take(MAX_NAME_LENGTH) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.dialog_name_label)) },
            placeholder = { Text(defaultName) },
            singleLine = true
        )
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(R.string.dialog_mode_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MaywrButton(
                onClick = { mode = CanvasMode.INFINITE },
                modifier = Modifier.weight(1f),
                selected = mode == CanvasMode.INFINITE
            ) {
                Text(
                    text = stringResource(R.string.dialog_mode_infinite),
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center
                )
            }
            MaywrButton(
                onClick = { mode = CanvasMode.FRAME },
                modifier = Modifier.weight(1f),
                selected = mode == CanvasMode.FRAME
            ) {
                Text(
                    text = stringResource(R.string.dialog_mode_frame),
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(
                if (mode == CanvasMode.INFINITE) {
                    R.string.dialog_mode_infinite_hint
                } else {
                    R.string.dialog_mode_frame_hint
                }
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (mode == CanvasMode.FRAME) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = widthText,
                    onValueChange = { value -> widthText = value.filter(Char::isDigit).take(5) },
                    modifier = Modifier.weight(1f),
                    label = { Text(stringResource(R.string.dialog_width_label)) },
                    suffix = { Text(stringResource(R.string.dialog_px)) },
                    singleLine = true,
                    isError = !widthValid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = heightText,
                    onValueChange = { value -> heightText = value.filter(Char::isDigit).take(5) },
                    modifier = Modifier.weight(1f),
                    label = { Text(stringResource(R.string.dialog_height_label)) },
                    suffix = { Text(stringResource(R.string.dialog_px)) },
                    singleLine = true,
                    isError = !heightValid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
            if (!isSizeValid) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.dialog_size_error),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MaywrButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.dialog_cancel),
                    style = MaterialTheme.typography.labelLarge
                )
            }
            MaywrButton(
                onClick = {
                    onCreate(
                        name.trim().ifEmpty { defaultName },
                        mode,
                        if (mode == CanvasMode.FRAME) width ?: DEFAULT_FRAME_SIZE else DEFAULT_FRAME_SIZE,
                        if (mode == CanvasMode.FRAME) height ?: DEFAULT_FRAME_SIZE else DEFAULT_FRAME_SIZE
                    )
                },
                modifier = Modifier.weight(1f),
                enabled = isSizeValid,
                selected = true
            ) {
                Text(
                    text = stringResource(R.string.dialog_create_confirm),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun RenameProjectDialog(
    project: Document,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember(project.id) { mutableStateOf(project.name) }

    MaywrDialog(
        title = stringResource(R.string.dialog_rename_title),
        onDismissRequest = onDismiss
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { value -> name = value.take(MAX_NAME_LENGTH) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.dialog_name_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = { if (name.isNotBlank()) onConfirm(name.trim()) }
            )
        )
        Spacer(modifier = Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MaywrButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.dialog_cancel),
                    style = MaterialTheme.typography.labelLarge
                )
            }
            MaywrButton(
                onClick = { onConfirm(name.trim()) },
                modifier = Modifier.weight(1f),
                enabled = name.isNotBlank(),
                selected = true
            ) {
                Text(
                    text = stringResource(R.string.dialog_save),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun DeleteProjectDialog(
    project: Document,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    MaywrDialog(
        title = stringResource(R.string.dialog_delete_title),
        onDismissRequest = onDismiss
    ) {
        Text(
            text = stringResource(R.string.dialog_delete_message, project.name),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MaywrButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.dialog_cancel),
                    style = MaterialTheme.typography.labelLarge
                )
            }
            MaywrButton(
                onClick = onConfirm,
                modifier = Modifier.weight(1f),
                selected = true,
                destructive = true
            ) {
                Text(
                    text = stringResource(R.string.dialog_delete_confirm),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun SkinDialog(
    uiSkin: UiSkin,
    onSkinSelected: (UiSkin) -> Unit,
    onDismiss: () -> Unit
) {
    MaywrDialog(
        title = stringResource(R.string.skin_section_title),
        onDismissRequest = onDismiss
    ) {
        Text(
            text = stringResource(R.string.skin_section_description),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            UiSkin.entries.forEach { skin ->
                MaywrButton(
                    onClick = { onSkinSelected(skin) },
                    modifier = Modifier.fillMaxWidth(),
                    selected = skin == uiSkin
                ) {
                    Text(
                        text = stringResource(skin.titleRes),
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.skin_saved_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        MaywrButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.skin_done),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}
