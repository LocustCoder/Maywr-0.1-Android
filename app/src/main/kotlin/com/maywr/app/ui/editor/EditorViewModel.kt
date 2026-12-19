package com.maywr.app.ui.editor

import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maywr.app.data.image.ImageStore
import com.maywr.app.data.project.ProjectRepository
import com.maywr.app.domain.model.CanvasMode
import com.maywr.app.domain.model.Document
import com.maywr.app.domain.model.Layer
import com.maywr.app.domain.model.LayerType
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * ViewModel экрана редактора: документ, камера холста, активный инструмент,
 * выделенный слой и сессия жеста на холсте.
 *
 * Документ хранится локально в [uiState] и сохраняется в репозиторий
 * в конце жеста или сразу после дискретного изменения.
 */
class EditorViewModel(
    private val projectId: String,
    private val repository: ProjectRepository,
    private val imageStore: ImageStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    // Размеры области просмотра и параметры маркеров в пикселях
    private var viewportWidth = 0
    private var viewportHeight = 0
    private var paddingPx = 0f
    private var handleTouchRadiusPx = 0f
    private var rotationHandleOffsetPx = 0f

    // Текущая сессия жеста на холсте
    private var gesture: GestureSession = GestureSession.None

    init {
        viewModelScope.launch {
            combine(repository.projects, repository.isLoaded) { projects, loaded ->
                projects to loaded
            }.collect { (projects, loaded) ->
                val incoming = projects.firstOrNull { it.id == projectId }
                _uiState.update { state ->
                    when {
                        // Документ ещё не загружен в редактор — берём версию из репозитория
                        state.document == null -> state.copy(
                            document = incoming,
                            isLoading = !loaded,
                            notFound = loaded && incoming == null
                        )

                        // Документ удалён из репозитория
                        incoming == null && loaded -> state.copy(
                            document = null,
                            isLoading = false,
                            notFound = true,
                            selectedLayerId = null,
                            draftLayer = null
                        )

                        // Локальная копия уже открыта — не перезаписываем её несохранёнными правками
                        else -> state
                    }
                }
                if (_uiState.value.document != null) {
                    fitCamera(force = false)
                }
            }
        }
    }

    // ---------- Камера ----------

    /** Сообщает ViewModel актуальные размеры области просмотра и параметры маркеров. */
    fun onViewportChanged(
        width: Int,
        height: Int,
        paddingPx: Float,
        handleTouchRadiusPx: Float,
        rotationHandleOffsetPx: Float
    ) {
        if (width <= 0 || height <= 0) return
        viewportWidth = width
        viewportHeight = height
        this.paddingPx = paddingPx
        this.handleTouchRadiusPx = handleTouchRadiusPx
        this.rotationHandleOffsetPx = rotationHandleOffsetPx
        fitCamera(force = false)
    }

    /**
     * Вписывает документ в область просмотра.
     * При [force] = false выполняется только один раз (при первом появлении холста).
     */
    fun fitCamera(force: Boolean) {
        val state = _uiState.value
        val document = state.document ?: return
        if (viewportWidth <= 0 || viewportHeight <= 0) return
        if (state.cameraInitialized && !force) return

        val camera = computeFittedCamera(
            document = document,
            viewportWidth = viewportWidth.toFloat(),
            viewportHeight = viewportHeight.toFloat(),
            paddingPx = paddingPx
        )
        _uiState.update { current -> current.copy(camera = camera, cameraInitialized = true) }
    }

    /** Изменяет масштаб относительно центра области просмотра. */
    fun zoomBy(factor: Float) {
        if (viewportWidth <= 0 || viewportHeight <= 0) return
        val center = Offset(viewportWidth / 2f, viewportHeight / 2f)
        _uiState.update { state ->
            state.copy(camera = transformCamera(state.camera, center, Offset.Zero, factor))
        }
    }

    // ---------- Инструменты и выделение ----------

    /** Переключает активный инструмент; выделение и черновик сбрасываются. */
    fun selectTool(tool: EditorTool) {
        _uiState.update { state ->
            state.copy(
                tool = tool,
                selectedLayerId = if (tool == EditorTool.SELECT) state.selectedLayerId else null,
                draftLayer = null
            )
        }
    }

    /** Выделяет слой по идентификатору (null — снять выделение). */
    fun selectLayer(layerId: String?) {
        _uiState.update { state ->
            state.copy(
                selectedLayerId = layerId,
                tool = if (layerId != null) EditorTool.SELECT else state.tool,
                draftLayer = null
            )
        }
    }

    /** Обрабатывает касание холста без перетаскивания. */
    fun onCanvasTap(screenPoint: Offset) {
        val state = _uiState.value
        val document = state.document ?: return

        // С активным инструментом фигуры касание создаёт фигуру обычного размера
        if (state.tool != EditorTool.SELECT) {
            val worldPoint = screenToWorld(screenPoint, state.camera)
            val base = defaultLayerForTool(state.tool, worldPoint) ?: return
            addLayerToDocument(document, base)
            return
        }

        val worldPoint = screenToWorld(screenPoint, state.camera)
        // Допуск 12 dp переводим в мировые единицы
        val tolerance = 12f / state.camera.scale.coerceAtLeast(MIN_CAMERA_SCALE)
        val hit = document.layers.asReversed().firstOrNull { layer ->
            layer.isEditable && isPointInsideLayer(worldPoint, layer, tolerance)
        }
        _uiState.update { current -> current.copy(selectedLayerId = hit?.id) }
    }

    /**
     * Импортирует изображение (растровое или SVG) и добавляет его слоем
     * в центр фрейма или видимой области бесконечного холста.
     */
    fun importImage(uri: Uri) {
        viewModelScope.launch {
            val imported = imageStore.import(uri) ?: return@launch
            val state = _uiState.value
            val document = state.document ?: return@launch

            val centerWorld = when (document.mode) {
                CanvasMode.FRAME -> Offset(document.frameWidth / 2f, document.frameHeight / 2f)
                CanvasMode.INFINITE -> if (viewportWidth > 0 && viewportHeight > 0) {
                    screenToWorld(Offset(viewportWidth / 2f, viewportHeight / 2f), state.camera)
                } else {
                    Offset.Zero
                }
            }

            // Вписываем изображение примерно в 60 % меньшей стороны фрейма или ширины экрана
            val maxWorldSize = when (document.mode) {
                CanvasMode.FRAME -> min(document.frameWidth, document.frameHeight) * 0.6f
                CanvasMode.INFINITE -> if (viewportWidth > 0) {
                    viewportWidth * 0.6f / state.camera.scale.coerceAtLeast(MIN_CAMERA_SCALE)
                } else {
                    DEFAULT_IMPORT_SIZE
                }
            }.coerceAtLeast(MIN_LAYER_SIZE)

            val sourceMax = max(imported.width, imported.height).coerceAtLeast(1).toFloat()
            val factor = maxWorldSize / sourceMax
            val base = Layer(
                id = DRAFT_LAYER_ID,
                type = LayerType.IMAGE,
                name = "",
                centerX = centerWorld.x,
                centerY = centerWorld.y,
                width = (imported.width * factor).coerceAtLeast(MIN_LAYER_SIZE),
                height = (imported.height * factor).coerceAtLeast(MIN_LAYER_SIZE),
                strokeColor = DEFAULT_STROKE_COLOR,
                imageUri = imported.uri
            )
            addLayerToDocument(document, base)
        }
    }

    /**
     * Вставляет элемент выбранного инструмента (например, компонент Material 3 из библиотеки)
     * в центр видимой области холста и сразу выделяет его.
     */
    fun insertElement(tool: EditorTool) {
        val state = _uiState.value
        val document = state.document ?: return
        if (tool == EditorTool.SELECT) return
        val centerWorld = if (viewportWidth > 0 && viewportHeight > 0) {
            screenToWorld(Offset(viewportWidth / 2f, viewportHeight / 2f), state.camera)
        } else {
            when (document.mode) {
                CanvasMode.FRAME -> Offset(document.frameWidth / 2f, document.frameHeight / 2f)
                CanvasMode.INFINITE -> Offset.Zero
            }
        }
        val base = defaultLayerForTool(tool, centerWorld) ?: return
        addLayerToDocument(document, base)
    }

    // ---------- Фон документа ----------

    /** Меняет свойства документа (например, фон рабочей области) и сразу сохраняет. */
    fun updateDocument(transform: (Document) -> Document) {
        mutateDocument(persist = true, transform = transform)
    }

    /** Меняет свойства документа без немедленного сохранения (движение ползунка). */
    fun previewDocument(transform: (Document) -> Document) {
        mutateDocument(persist = false, transform = transform)
    }

    /** Сохраняет документ после серии предпросмотров. */
    fun commitDocumentChanges() {
        _uiState.value.document?.let { persist(it) }
    }

    private fun mutateDocument(persist: Boolean, transform: (Document) -> Document) {
        val document = _uiState.value.document ?: return
        val updated = transform(document)
        if (updated == document) return
        val stamped = updated.copy(updatedAt = System.currentTimeMillis())
        _uiState.update { it.copy(document = stamped) }
        if (persist) persist(stamped)
    }

    // ---------- Экспорт ----------

    /**
     * Запускает экспорт документа или выделенного слоя в файл [destination].
     * Результат публикуется в [EditorUiState.exportStatus].
     */
    fun exportTo(
        destination: Uri,
        region: ExportRegion,
        format: ExportFormat,
        exporter: DocumentExporter
    ) {
        val state = _uiState.value
        val document = state.document ?: return
        if (state.isExporting) return
        val selectedLayer = document.layers.firstOrNull { it.id == state.selectedLayerId }
        if (region == ExportRegion.SELECTED_LAYER && selectedLayer == null) return

        _uiState.update { it.copy(isExporting = true, exportStatus = null) }
        viewModelScope.launch {
            val success = exporter.export(document, region, selectedLayer, format, destination)
            _uiState.update {
                it.copy(
                    isExporting = false,
                    exportStatus = if (success) ExportStatus.SUCCESS else ExportStatus.ERROR
                )
            }
        }
    }

    /** Сбрасывает сообщение о результате экспорта. */
    fun clearExportStatus() {
        _uiState.update { it.copy(exportStatus = null) }
    }

    // ---------- Жесты холста ----------

    /**
     * Начинает жест после превышения порога касания.
     * @return true, если жест управляет камерой (pan/zoom), иначе — слоем или черновиком.
     */
    fun onGestureStart(startScreen: Offset, pointerCount: Int): Boolean {
        val state = _uiState.value
        val document = state.document ?: return false
        val camera = state.camera

        // Два и более пальцев всегда управляют камерой
        if (pointerCount >= 2) {
            gesture = GestureSession.Camera
            return true
        }

        // Активный инструмент фигуры: одним пальцем рисуем черновик
        if (state.tool != EditorTool.SELECT) {
            val startWorld = screenToWorld(startScreen, camera)
            if (!isDragResizableTool(state.tool)) {
                // Тексты, кнопки и компоненты M3 вставляются сразу фиксированного размера
                val base = defaultLayerForTool(state.tool, startWorld) ?: return false
                gesture = GestureSession.None
                addLayerToDocument(document, base)
                return false
            }
            gesture = GestureSession.Create(state.tool, startWorld)
            _uiState.update { it.copy(draftLayer = buildDraftLayer(state.tool, startWorld, startWorld)) }
            return false
        }

        // Выделенный редактируемый слой: сначала проверяем маркеры трансформации
        val selected = document.layers.firstOrNull { it.id == state.selectedLayerId && it.isEditable }
        if (selected != null) {
            val rotationOffsetWorld = rotationHandleOffsetPx / camera.scale
            val handle = findHandleHit(selected, camera, startScreen, handleTouchRadiusPx, rotationOffsetWorld)
            if (handle != null) {
                gesture = createHandleSession(selected, handle, startScreen, camera)
                return false
            }
        }

        // Слой под пальцем: выделяем и перетаскиваем
        val worldPoint = screenToWorld(startScreen, camera)
        val tolerance = 12f / camera.scale.coerceAtLeast(MIN_CAMERA_SCALE)
        val hitLayer = document.layers.asReversed().firstOrNull { layer ->
            layer.isEditable && isPointInsideLayer(worldPoint, layer, tolerance)
        }
        if (hitLayer != null) {
            _uiState.update { it.copy(selectedLayerId = hitLayer.id) }
            gesture = GestureSession.Move(
                layerId = hitLayer.id,
                startScreen = startScreen,
                startCenter = Offset(hitLayer.centerX, hitLayer.centerY)
            )
            return false
        }

        // Пустое место — панорамирование и масштабирование камеры
        gesture = GestureSession.Camera
        return true
    }

    /** Обрабатывает жест камеры (pan/zoom относительно [centroid]). */
    fun onCameraGesture(centroid: Offset, pan: Offset, zoom: Float) {
        if (gesture !is GestureSession.Camera) return
        _uiState.update { state ->
            state.copy(camera = transformCamera(state.camera, centroid, pan, zoom))
        }
    }

    /** Обрабатывает перемещение ведущего пальца для жестов слоя или черновика. */
    fun onPointerDrag(currentScreen: Offset) {
        val state = _uiState.value
        val camera = state.camera
        when (val session = gesture) {
            is GestureSession.Create -> {
                val currentWorld = screenToWorld(currentScreen, camera)
                _uiState.update { current ->
                    current.copy(draftLayer = buildDraftLayer(session.tool, session.startWorld, currentWorld))
                }
            }

            is GestureSession.Move -> {
                val worldDelta = (currentScreen - session.startScreen) / camera.scale
                mutateLayer(session.layerId, persist = false) { layer ->
                    layer.copy(
                        centerX = session.startCenter.x + worldDelta.x,
                        centerY = session.startCenter.y + worldDelta.y
                    )
                }
            }

            is GestureSession.Scale -> applyScale(session, currentScreen, camera)
            is GestureSession.Rotate -> applyRotation(session, currentScreen)
            is GestureSession.LineEndpoint -> applyLineEndpoint(session, currentScreen, camera)
            else -> Unit
        }
    }

    /** Завершает жест: фиксирует черновик как слой или сохраняет изменённый слой. */
    fun onGestureEnd() {
        val state = _uiState.value
        when (gesture) {
            is GestureSession.Create -> {
                val draft = state.draftLayer
                val document = state.document
                if (draft != null && document != null) {
                    addLayerToDocument(document, draft, switchToSelect = true)
                } else {
                    _uiState.update { it.copy(draftLayer = null) }
                }
            }

            is GestureSession.Move,
            is GestureSession.Scale,
            is GestureSession.Rotate,
            is GestureSession.LineEndpoint -> {
                _uiState.value.document?.let { persist(it) }
            }

            else -> Unit
        }
        gesture = GestureSession.None
    }

    private fun createHandleSession(
        layer: Layer,
        handle: TransformHandle,
        startScreen: Offset,
        camera: CameraState
    ): GestureSession {
        val halfWidth = layer.width / 2f
        val halfHeight = layer.height / 2f
        return when (handle) {
            TransformHandle.ROTATE -> {
                val centerScreen = worldToScreen(Offset(layer.centerX, layer.centerY), camera)
                GestureSession.Rotate(
                    layerId = layer.id,
                    snapshot = layer,
                    centerScreen = centerScreen,
                    startAngle = angleDegrees(startScreen - centerScreen)
                )
            }

            TransformHandle.LINE_START, TransformHandle.LINE_END -> {
                val (startWorld, endWorld) = layerLineEndpointsWorld(layer)
                // Неподвижен противоположный конец линии
                val fixedWorld = if (handle == TransformHandle.LINE_START) endWorld else startWorld
                GestureSession.LineEndpoint(layer.id, layer, fixedWorld)
            }

            else -> {
                // Неподвижен угол, противоположный перетаскиваемому
                val anchorLocal = when (handle) {
                    TransformHandle.TOP_LEFT -> Offset(halfWidth, halfHeight)
                    TransformHandle.TOP_RIGHT -> Offset(-halfWidth, halfHeight)
                    TransformHandle.BOTTOM_RIGHT -> Offset(-halfWidth, -halfHeight)
                    TransformHandle.BOTTOM_LEFT -> Offset(halfWidth, -halfHeight)
                    else -> Offset.Zero
                }
                GestureSession.Scale(
                    layerId = layer.id,
                    snapshot = layer,
                    anchorWorld = localToWorld(layer, anchorLocal),
                    handle = handle
                )
            }
        }
    }

    private fun applyScale(session: GestureSession.Scale, currentScreen: Offset, camera: CameraState) {
        val snapshot = session.snapshot
        val (signX, signY) = handleSigns(session.handle)
        val pointerWorld = screenToWorld(currentScreen, camera)
        val pointerLocal = worldToLocal(snapshot, pointerWorld)
        val anchorLocal = worldToLocal(snapshot, session.anchorWorld)

        val halfWidth = (((pointerLocal.x - anchorLocal.x) * signX) / 2f).coerceAtLeast(MIN_LAYER_SIZE / 2f)
        val halfHeight = (((pointerLocal.y - anchorLocal.y) * signY) / 2f).coerceAtLeast(MIN_LAYER_SIZE / 2f)
        val centerLocal = Offset(anchorLocal.x + signX * halfWidth, anchorLocal.y + signY * halfHeight)
        val centerWorld = localToWorld(snapshot, centerLocal)

        mutateLayer(session.layerId, persist = false) { layer ->
            layer.copy(
                centerX = centerWorld.x,
                centerY = centerWorld.y,
                width = halfWidth * 2f,
                height = halfHeight * 2f
            )
        }
    }

    private fun applyRotation(session: GestureSession.Rotate, currentScreen: Offset) {
        val angle = angleDegrees(currentScreen - session.centerScreen)
        val delta = normalizeAngle(angle - session.startAngle)
        val newRotation = normalizeAngle(session.snapshot.rotation + delta)
        mutateLayer(session.layerId, persist = false) { layer ->
            layer.copy(rotation = newRotation)
        }
    }

    private fun applyLineEndpoint(session: GestureSession.LineEndpoint, currentScreen: Offset, camera: CameraState) {
        val pointerWorld = screenToWorld(currentScreen, camera)
        val dx = pointerWorld.x - session.fixedWorld.x
        val dy = pointerWorld.y - session.fixedWorld.y
        val length = hypot(dx.toDouble(), dy.toDouble()).toFloat()
        val safeLength = length.coerceAtLeast(MIN_LAYER_SIZE)
        val center = Offset(
            (session.fixedWorld.x + pointerWorld.x) / 2f,
            (session.fixedWorld.y + pointerWorld.y) / 2f
        )
        val angle = if (length < MIN_LAYER_SIZE) {
            session.snapshot.rotation
        } else {
            Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
        }
        mutateLayer(session.layerId, persist = false) { layer ->
            layer.copy(
                centerX = center.x,
                centerY = center.y,
                width = safeLength,
                height = 0f,
                rotation = angle
            )
        }
    }

    private fun handleSigns(handle: TransformHandle): Pair<Float, Float> = when (handle) {
        TransformHandle.TOP_LEFT -> -1f to -1f
        TransformHandle.TOP_RIGHT -> 1f to -1f
        TransformHandle.BOTTOM_RIGHT -> 1f to 1f
        TransformHandle.BOTTOM_LEFT -> -1f to 1f
        else -> 1f to 1f
    }

    // ---------- Редактирование слоёв ----------

    /** Меняет свойство слоя и сразу сохраняет документ (дискретные действия). */
    fun updateLayer(layerId: String, transform: (Layer) -> Layer) {
        mutateLayer(layerId, persist = true, transform = transform)
    }

    /** Меняет свойство слоя без немедленного сохранения (для ползунков). */
    fun previewLayer(layerId: String, transform: (Layer) -> Layer) {
        mutateLayer(layerId, persist = false, transform = transform)
    }

    /** Сохраняет документ после серии предпросмотров (например, отпускание ползунка). */
    fun commitLayerChanges() {
        _uiState.value.document?.let { persist(it) }
    }

    /** Удаляет слой. */
    fun deleteLayer(layerId: String) {
        val document = _uiState.value.document ?: return
        if (document.layers.none { it.id == layerId }) return
        val updated = document.copy(
            layers = document.layers.filterNot { it.id == layerId },
            updatedAt = System.currentTimeMillis()
        )
        _uiState.update { state ->
            state.copy(
                document = updated,
                selectedLayerId = state.selectedLayerId?.takeIf { it != layerId }
            )
        }
        persist(updated)
    }

    /** Удаляет выделенный слой. */
    fun deleteSelectedLayer() {
        _uiState.value.selectedLayerId?.let(::deleteLayer)
    }

    /** Переключает видимость слоя; скрытый выделенный слой снимается с выбора. */
    fun toggleLayerVisibility(layerId: String) {
        val layer = _uiState.value.document?.layers?.firstOrNull { it.id == layerId } ?: return
        val newVisible = !layer.visible
        mutateLayer(layerId, persist = true) { it.copy(visible = newVisible) }
        if (!newVisible) clearSelectionIf(layerId)
    }

    /** Переключает блокировку слоя; заблокированный выделенный слой снимается с выбора. */
    fun toggleLayerLock(layerId: String) {
        val layer = _uiState.value.document?.layers?.firstOrNull { it.id == layerId } ?: return
        val newLocked = !layer.locked
        mutateLayer(layerId, persist = true) { it.copy(locked = newLocked) }
        if (newLocked) clearSelectionIf(layerId)
    }

    /** Перемещает слой на один шаг выше ([up] = true) или ниже по стеку отрисовки. */
    fun moveLayer(layerId: String, up: Boolean) {
        val document = _uiState.value.document ?: return
        val index = document.layers.indexOfFirst { it.id == layerId }
        if (index < 0) return
        val target = if (up) index + 1 else index - 1
        if (target !in document.layers.indices) return

        val mutable = document.layers.toMutableList()
        val item = mutable.removeAt(index)
        mutable.add(target, item)
        val updated = document.copy(layers = mutable, updatedAt = System.currentTimeMillis())
        _uiState.update { it.copy(document = updated) }
        persist(updated)
    }

    private fun clearSelectionIf(layerId: String) {
        _uiState.update { state ->
            if (state.selectedLayerId == layerId) state.copy(selectedLayerId = null) else state
        }
    }

    /** Добавляет фигуру в документ: присваивает идентификатор и имя, выделяет и сохраняет. */
    private fun addLayerToDocument(document: Document, draft: Layer, switchToSelect: Boolean = true) {
        val layer = draft.copy(
            id = UUID.randomUUID().toString(),
            name = nextLayerName(document, draft.type),
            width = draft.width.coerceAtLeast(MIN_LAYER_SIZE),
            height = if (draft.type == LayerType.LINE) 0f else draft.height.coerceAtLeast(MIN_LAYER_SIZE)
        )
        val updated = document.copy(
            layers = document.layers + layer,
            updatedAt = System.currentTimeMillis()
        )
        _uiState.update { state ->
            state.copy(
                document = updated,
                draftLayer = null,
                selectedLayerId = layer.id,
                tool = if (switchToSelect) EditorTool.SELECT else state.tool
            )
        }
        persist(updated)
    }

    private fun nextLayerName(document: Document, type: LayerType): String {
        val base = layerTypeTitle(type)
        val count = document.layers.count { it.type == type } + 1
        return "$base $count"
    }

    private fun mutateLayer(layerId: String, persist: Boolean, transform: (Layer) -> Layer) {
        val document = _uiState.value.document ?: return
        var changed = false
        val newLayers = document.layers.map { layer ->
            if (layer.id == layerId) {
                val updated = transform(layer)
                if (updated != layer) changed = true
                updated
            } else {
                layer
            }
        }
        if (!changed) return
        val updated = document.copy(layers = newLayers, updatedAt = System.currentTimeMillis())
        _uiState.update { it.copy(document = updated) }
        if (persist) persist(updated)
    }

    /** Сохраняет документ, не отменяя запись при закрытии экрана. */
    private fun persist(document: Document) {
        viewModelScope.launch {
            withContext(NonCancellable) {
                repository.save(document)
            }
        }
    }

    // ---------- Внутренние типы сессии жеста ----------

    private companion object {
        const val DEFAULT_IMPORT_SIZE = 360f
    }

    private sealed interface GestureSession {
        data object None : GestureSession
        data object Camera : GestureSession
        data class Create(val tool: EditorTool, val startWorld: Offset) : GestureSession
        data class Move(val layerId: String, val startScreen: Offset, val startCenter: Offset) : GestureSession
        data class Scale(
            val layerId: String,
            val snapshot: Layer,
            val anchorWorld: Offset,
            val handle: TransformHandle
        ) : GestureSession

        data class Rotate(
            val layerId: String,
            val snapshot: Layer,
            val centerScreen: Offset,
            val startAngle: Float
        ) : GestureSession

        data class LineEndpoint(
            val layerId: String,
            val snapshot: Layer,
            val fixedWorld: Offset
        ) : GestureSession
    }
}
