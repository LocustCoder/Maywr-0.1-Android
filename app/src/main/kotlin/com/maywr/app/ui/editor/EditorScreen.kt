package com.maywr.app.ui.editor

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.CropPortrait
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SmartButton
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import coil3.svg.SvgDecoder
import com.maywr.app.R
import com.maywr.app.domain.model.CanvasMode
import com.maywr.app.domain.model.Document
import com.maywr.app.domain.model.Layer
import com.maywr.app.domain.model.LayerType
import com.maywr.app.ui.components.GlassBackdropState
import com.maywr.app.ui.components.LocalGlassBackdrop
import com.maywr.app.ui.components.MaywrButton
import com.maywr.app.ui.components.MaywrDialog
import com.maywr.app.ui.components.MaywrIconButton
import com.maywr.app.ui.components.MaywrPanel
import com.maywr.app.ui.components.glassBackdropSource
import com.maywr.app.ui.components.rememberGlassBackdropState
import com.maywr.app.ui.theme.MaywrBackground
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

/** Открытая дополнительная панель редактора. */
private enum class EditorSheet {
    NONE,
    LAYERS,
    PROPERTIES,
    BACKGROUND,
    ELEMENTS
}

/** Описание инструмента для нижней панели. */
private data class ToolItem(
    val tool: EditorTool,
    val icon: ImageVector,
    val labelRes: Int
)

private val TOOL_ITEMS = listOf(
    ToolItem(EditorTool.SELECT, Icons.Rounded.TouchApp, R.string.tool_select),
    ToolItem(EditorTool.RECTANGLE, Icons.Rounded.CropSquare, R.string.tool_rectangle),
    ToolItem(EditorTool.ELLIPSE, Icons.Rounded.Circle, R.string.tool_ellipse),
    ToolItem(EditorTool.LINE, Icons.Rounded.HorizontalRule, R.string.tool_line),
    ToolItem(EditorTool.CONTAINER, Icons.Rounded.CropPortrait, R.string.tool_container),
    ToolItem(EditorTool.TEXT, Icons.Rounded.TextFields, R.string.tool_text),
    ToolItem(EditorTool.BUTTON, Icons.Rounded.SmartButton, R.string.tool_button),
    ToolItem(EditorTool.SCROLLBAR, Icons.Rounded.SwapVert, R.string.tool_scrollbar)
)

/**
 * Экран редактора: холст с жестами рисования и трансформации,
 * верхняя панель с названием документа и нижний док с инструментами,
 * масштабом, слоями и свойствами выделенного слоя.
 */
@Composable
fun EditorScreen(
    viewModel: EditorViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val density = LocalDensity.current
    val fitPaddingPx = with(density) { 24.dp.toPx() }
    val handleTouchRadiusPx = with(density) { HANDLE_TOUCH_RADIUS.toPx() }
    val rotationHandleOffsetPx = with(density) { ROTATION_HANDLE_OFFSET.toPx() }
    val colorScheme = MaterialTheme.colorScheme
    val document = state.document

    // Измеритель текста с плотностью 1: размеры шрифта задаются в мировых единицах (1 sp = 1 ед.)
    val fontFamilyResolver = LocalFontFamilyResolver.current
    val textMeasurer = remember(fontFamilyResolver) {
        TextMeasurer(
            defaultFontFamilyResolver = fontFamilyResolver,
            defaultDensity = Density(1f),
            defaultLayoutDirection = LayoutDirection.Ltr,
            cacheSize = 16
        )
    }
    // Подложка Liquid Glass: холст записывается в графический слой,
    // а плавающие панели размывают его актуальное состояние
    val glassBackdrop: GlassBackdropState = rememberGlassBackdropState()
    LaunchedEffect(state.camera, state.document, state.draftLayer, state.selectedLayerId) {
        glassBackdrop.invalidate()
    }

    var sheet by remember { mutableStateOf(EditorSheet.NONE) }

    // Загрузчик Coil с поддержкой растровых изображений и SVG
    val context = LocalContext.current
    val imageLoader = remember {
        ImageLoader.Builder(context)
            .components { add(SvgDecoder.Factory()) }
            .build()
    }
    // Painter'ы для видимых слоёв-изображений; обновляются по мере загрузки
    val imagePainters = rememberImagePainters(
        layers = document?.layers.orEmpty(),
        imageLoader = imageLoader,
        context = context
    )
    // Системный выбор файла изображения (галерея / документы)
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importImage(uri)
    }

    // Экспорт: диалог параметров, затем системный выбор места сохранения
    val exporter = remember(context, imageLoader) { DocumentExporter(context, imageLoader) }
    var showExportDialog by remember { mutableStateOf(false) }
    var pendingExport by remember { mutableStateOf<ExportRequest?>(null) }

    fun handleExportDestination(uri: Uri?) {
        val request = pendingExport
        pendingExport = null
        if (uri != null && request != null) {
            viewModel.exportTo(uri, request.region, request.format, exporter)
        }
    }

    val pngSaver = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ExportFormat.PNG.mimeType)
    ) { uri -> handleExportDestination(uri) }
    val jpegSaver = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ExportFormat.JPEG.mimeType)
    ) { uri -> handleExportDestination(uri) }

    // Если выделение снято, инспектор свойств закрывается
    LaunchedEffect(state.selectedLayerId) {
        if (state.selectedLayerId == null && sheet == EditorSheet.PROPERTIES) {
            sheet = EditorSheet.NONE
        }
    }

    CompositionLocalProvider(LocalGlassBackdrop provides glassBackdrop) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaywrBackground)
    ) {
        if (document != null) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { size ->
                        viewModel.onViewportChanged(
                            width = size.width,
                            height = size.height,
                            paddingPx = fitPaddingPx,
                            handleTouchRadiusPx = handleTouchRadiusPx,
                            rotationHandleOffsetPx = rotationHandleOffsetPx
                        )
                    }
                    // Холст — источник фона для реального размытия под стеклянными панелями
                    .glassBackdropSource(glassBackdrop)
                    .pointerInput(Unit) {
                        detectCanvasGestures(
                            onGestureStart = { start, pointers ->
                                viewModel.onGestureStart(start, pointers)
                            },
                            onPointerDrag = { position -> viewModel.onPointerDrag(position) },
                            onCameraGesture = { centroid, pan, zoom ->
                                viewModel.onCameraGesture(centroid, pan, zoom)
                            },
                            onGestureEnd = { viewModel.onGestureEnd() },
                            onTap = { position -> viewModel.onCanvasTap(position) }
                        )
                    }
            ) {
                drawEditorCanvas(
                    document = document,
                    camera = state.camera,
                    selectedLayerId = state.selectedLayerId,
                    draftLayer = state.draftLayer,
                    imagePainters = imagePainters,
                    textMeasurer = textMeasurer,
                    backgroundColor = MaywrBackground,
                    gridColor = Color.White.copy(alpha = 0.05f),
                    frameBorderColor = Color.White.copy(alpha = 0.16f),
                    selectionColor = colorScheme.primary
                )
            }
        }

        // Верхняя панель: возврат и информация о документе
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 12.dp, end = 12.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MaywrIconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.editor_back_cd)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            MaywrPanel(
                modifier = Modifier
                    .weight(1f)
                    .blockPointerPassThrough(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = document?.name ?: stringResource(R.string.editor_unknown_document),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = editorModeLabel(document),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            MaywrIconButton(
                onClick = { showExportDialog = true },
                enabled = document != null && !state.isExporting
            ) {
                Icon(
                    imageVector = Icons.Rounded.FileDownload,
                    contentDescription = stringResource(R.string.editor_export_cd)
                )
            }
        }

        // Сообщение о ходе и результате экспорта
        if (state.isExporting || state.exportStatus != null) {
            if (state.exportStatus != null) {
                LaunchedEffect(state.exportStatus) {
                    delay(2500)
                    viewModel.clearExportStatus()
                }
            }
            MaywrPanel(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Text(
                    text = stringResource(
                        when {
                            state.isExporting -> R.string.export_in_progress
                            state.exportStatus == ExportStatus.SUCCESS -> R.string.export_success
                            else -> R.string.export_error
                        }
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Сообщение о загрузке или отсутствии проекта
        if (state.isLoading || state.notFound) {
            MaywrPanel(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Text(
                    text = stringResource(
                        if (state.isLoading) R.string.editor_loading else R.string.editor_not_found
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Нижний док: дополнительная панель, инструменты и масштаб
        if (document != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .blockPointerPassThrough(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (sheet) {
                    EditorSheet.LAYERS -> {
                        LayersPanel(
                            layers = document.layers,
                            selectedLayerId = state.selectedLayerId,
                            onSelect = { layerId -> viewModel.selectLayer(layerId) },
                            onToggleVisibility = { layerId -> viewModel.toggleLayerVisibility(layerId) },
                            onToggleLock = { layerId -> viewModel.toggleLayerLock(layerId) },
                            onMoveUp = { layerId -> viewModel.moveLayer(layerId, up = true) },
                            onMoveDown = { layerId -> viewModel.moveLayer(layerId, up = false) },
                            onDelete = { layerId -> viewModel.deleteLayer(layerId) }
                        )
                    }

                    EditorSheet.PROPERTIES -> {
                        val selectedLayer = document.layers.firstOrNull { it.id == state.selectedLayerId }
                        if (selectedLayer != null) {
                            LayerInspector(
                                layer = selectedLayer,
                                onUpdate = { transform -> viewModel.updateLayer(selectedLayer.id, transform) },
                                onPreview = { transform -> viewModel.previewLayer(selectedLayer.id, transform) },
                                onCommit = { viewModel.commitLayerChanges() },
                                onDelete = { viewModel.deleteLayer(selectedLayer.id) }
                            )
                        }
                    }

                    EditorSheet.BACKGROUND -> {
                        CanvasBackgroundPanel(
                            document = document,
                            onUpdate = { transform -> viewModel.updateDocument(transform) },
                            onPreview = { transform -> viewModel.previewDocument(transform) },
                            onCommit = { viewModel.commitDocumentChanges() }
                        )
                    }

                    EditorSheet.ELEMENTS -> {
                        ElementsPanel(
                            onInsert = { tool ->
                                viewModel.insertElement(tool)
                                sheet = EditorSheet.PROPERTIES
                            }
                        )
                    }

                    EditorSheet.NONE -> Unit
                }

                // Док инструментов и масштаба
                MaywrPanel(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    // Ряд инструментов
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TOOL_ITEMS.forEach { item ->
                            MaywrIconButton(
                                onClick = {
                                    viewModel.selectTool(item.tool)
                                    if (item.tool != EditorTool.SELECT) sheet = EditorSheet.NONE
                                },
                                selected = state.tool == item.tool
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = stringResource(item.labelRes)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .width(1.dp)
                                .height(28.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant)
                        )
                        MaywrIconButton(
                            onClick = {
                                sheet = if (sheet == EditorSheet.LAYERS) EditorSheet.NONE else EditorSheet.LAYERS
                            },
                            selected = sheet == EditorSheet.LAYERS
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Layers,
                                contentDescription = stringResource(R.string.editor_layers_cd)
                            )
                        }
                        MaywrIconButton(
                            onClick = {
                                sheet = if (sheet == EditorSheet.PROPERTIES) EditorSheet.NONE else EditorSheet.PROPERTIES
                            },
                            enabled = state.selectedLayerId != null,
                            selected = sheet == EditorSheet.PROPERTIES
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = stringResource(R.string.editor_properties_cd)
                            )
                        }
                        MaywrIconButton(
                            onClick = {
                                sheet = if (sheet == EditorSheet.BACKGROUND) EditorSheet.NONE else EditorSheet.BACKGROUND
                            },
                            selected = sheet == EditorSheet.BACKGROUND
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Wallpaper,
                                contentDescription = stringResource(R.string.background_open_cd)
                            )
                        }
                        MaywrIconButton(
                            onClick = {
                                sheet = if (sheet == EditorSheet.ELEMENTS) EditorSheet.NONE else EditorSheet.ELEMENTS
                            },
                            selected = sheet == EditorSheet.ELEMENTS
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Widgets,
                                contentDescription = stringResource(R.string.elements_open_cd)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    // Ряд масштаба
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MaywrIconButton(onClick = { viewModel.zoomBy(1f / ZOOM_STEP) }) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = stringResource(R.string.editor_zoom_out_cd)
                            )
                        }
                        Text(
                            text = stringResource(
                                R.string.editor_zoom_percent,
                                (state.camera.scale * 100f).roundToInt()
                            ),
                            modifier = Modifier.widthIn(min = 56.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        MaywrIconButton(onClick = { viewModel.zoomBy(ZOOM_STEP) }) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.editor_zoom_in_cd)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        MaywrButton(onClick = { viewModel.fitCamera(force = true) }) {
                            Text(
                                text = stringResource(R.string.editor_fit),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        MaywrIconButton(onClick = { imagePicker.launch(arrayOf("image/*")) }) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = stringResource(R.string.editor_add_image_cd)
                            )
                        }
                    }
                }
            }
        }
    }
    }

    if (showExportDialog && document != null) {
        ExportDialog(
            hasSelection = state.selectedLayerId != null,
            onDismiss = { showExportDialog = false },
            onConfirm = { region, format ->
                showExportDialog = false
                pendingExport = ExportRequest(region, format)
                val fileName = buildExportFileName(document.name, format)
                when (format) {
                    ExportFormat.PNG -> pngSaver.launch(fileName)
                    ExportFormat.JPEG -> jpegSaver.launch(fileName)
                }
            }
        )
    }
}

/** Параметры экспорта, ожидающие выбора места сохранения. */
private data class ExportRequest(val region: ExportRegion, val format: ExportFormat)

/** Безопасное имя файла на основе названия документа. */
private fun buildExportFileName(documentName: String, format: ExportFormat): String {
    val safeName = documentName.trim()
        .map { ch -> if (ch.isLetterOrDigit() || ch == '-' || ch == '_') ch else '_' }
        .joinToString("")
        .trim('_')
        .ifEmpty { "document" }
        .take(40)
    return "$safeName.${format.extension}"
}

/** Диалог выбора области и формата экспорта. */
@Composable
private fun ExportDialog(
    hasSelection: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (ExportRegion, ExportFormat) -> Unit
) {
    var region by remember { mutableStateOf(ExportRegion.WHOLE_DOCUMENT) }
    var format by remember { mutableStateOf(ExportFormat.PNG) }

    MaywrDialog(
        title = stringResource(R.string.export_dialog_title),
        onDismissRequest = onDismiss
    ) {
        Text(
            text = stringResource(R.string.export_region_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MaywrButton(
                onClick = { region = ExportRegion.WHOLE_DOCUMENT },
                modifier = Modifier.weight(1f),
                selected = region == ExportRegion.WHOLE_DOCUMENT
            ) {
                Text(
                    text = stringResource(R.string.export_region_whole),
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center
                )
            }
            MaywrButton(
                onClick = { region = ExportRegion.SELECTED_LAYER },
                modifier = Modifier.weight(1f),
                enabled = hasSelection,
                selected = region == ExportRegion.SELECTED_LAYER
            ) {
                Text(
                    text = stringResource(R.string.export_region_selection),
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.export_format_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MaywrButton(
                onClick = { format = ExportFormat.PNG },
                modifier = Modifier.weight(1f),
                selected = format == ExportFormat.PNG
            ) {
                Text(
                    text = stringResource(R.string.export_format_png),
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center
                )
            }
            MaywrButton(
                onClick = { format = ExportFormat.JPEG },
                modifier = Modifier.weight(1f),
                selected = format == ExportFormat.JPEG
            ) {
                Text(
                    text = stringResource(R.string.export_format_jpeg),
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(
                if (format == ExportFormat.PNG) R.string.export_hint_png else R.string.export_hint_jpeg
            ),
            style = MaterialTheme.typography.bodySmall,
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
                onClick = { onConfirm(region, format) },
                modifier = Modifier.weight(1f),
                selected = true
            ) {
                Text(
                    text = stringResource(R.string.export_confirm),
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Создаёт painter'ы Coil для видимых слоёв-изображений.
 * Ключ по идентификатору слоя сохраняет состояние загрузки при изменении списка слоёв.
 */
@Composable
private fun rememberImagePainters(
    layers: List<Layer>,
    imageLoader: ImageLoader,
    context: Context
): Map<String, Painter> {
    val painters = LinkedHashMap<String, Painter>()
    layers.forEach { layer ->
        val uri = layer.imageUri
        if (layer.type == LayerType.IMAGE && layer.visible && uri != null) {
            key(layer.id) {
                painters[layer.id] = rememberAsyncImagePainter(
                    model = ImageRequest.Builder(context).data(uri).build(),
                    imageLoader = imageLoader
                )
            }
        }
    }
    return painters
}

/** Подпись режима документа для верхней панели. */
@Composable
private fun editorModeLabel(document: Document?): String {
    if (document == null) return stringResource(R.string.app_name)
    return when (document.mode) {
        CanvasMode.INFINITE -> stringResource(R.string.project_mode_infinite)
        CanvasMode.FRAME -> buildString {
            append(stringResource(R.string.project_mode_frame))
            append(' ')
            append(
                stringResource(
                    R.string.project_frame_size,
                    formatDimension(document.frameWidth),
                    formatDimension(document.frameHeight)
                )
            )
        }
    }
}

private fun formatDimension(value: Float): String =
    if (value % 1f == 0f) value.toInt().toString() else String.format(Locale.US, "%.1f", value)

/**
 * Не даёт касаниям «проваливаться» сквозь панель на холст под ней.
 * Панель становится целью попадания для указателя, но события не потребляет,
 * поэтому кнопки и ползунки внутри неё продолжают работать как обычно.
 */
private fun Modifier.blockPointerPassThrough(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent()
        }
    }
}
