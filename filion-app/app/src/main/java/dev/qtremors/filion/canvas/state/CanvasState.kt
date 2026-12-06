package dev.qtremors.filion.canvas.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import dev.qtremors.filion.canvas.drawing.CanvasProjectSnapshot
import dev.qtremors.filion.canvas.model.CanvasBackgroundMode
import dev.qtremors.filion.canvas.model.CanvasShapeType
import dev.qtremors.filion.canvas.model.CanvasStroke
import dev.qtremors.filion.canvas.model.CanvasStylusPoint
import dev.qtremors.filion.canvas.model.CanvasTextItem
import dev.qtremors.filion.canvas.model.CanvasTool
import dev.qtremors.filion.canvas.model.CanvasUnderlayImage
import dev.qtremors.filion.canvas.model.PenStyle

/**
 * Secondary tool configuration panels.
 */
enum class CanvasPanelType {
    NONE,
    WIDTH,
    ERASER,
    COLOR,
    SHAPE,
    ARROW,
    TEXT_OPTIONS,
    BACKGROUND,
    SETTINGS
}

/**
 * Holds complete reactive state for the canvas screen.
 */
class CanvasState(
    initialColor: Color = Color(0xFF1A1C1E)
) {
    val history = CanvasHistory()

    var activeTool by mutableStateOf(CanvasTool.PEN)
    var activeColor by mutableStateOf(initialColor)
    var strokeWidth by mutableFloatStateOf(6f)
    var eraserRadius by mutableFloatStateOf(24f)
    var penStyle by mutableStateOf(PenStyle.NORMAL)
    var shapeType by mutableStateOf(CanvasShapeType.RECTANGLE)
    var shapeFilled by mutableStateOf(false)
    var shapeStrokeWidth by mutableFloatStateOf(6f)
    var arrowWidth by mutableFloatStateOf(6f)
    var backgroundMode by mutableStateOf(CanvasBackgroundMode.PLAIN)
    var customBackgroundColor by mutableStateOf<Color?>(null)
    var underlayImage by mutableStateOf<CanvasUnderlayImage?>(null)
    var isToneInverted by mutableStateOf(false)
    var isTopMenuOpen by mutableStateOf(false)

    var strokes by mutableStateOf<List<CanvasStroke>>(emptyList())
    var activeStrokePoints by mutableStateOf<List<Offset>>(emptyList())
    var activeStylusPoints by mutableStateOf<List<CanvasStylusPoint>>(emptyList())
    var isCurrentStrokeStylus by mutableStateOf(false)
    var isActivelyDrawing by mutableStateOf(false)
    var textItems by mutableStateOf<List<CanvasTextItem>>(emptyList())
    var selectedTextId by mutableStateOf<Long?>(null)

    var zoomScale by mutableFloatStateOf(1f)
    var panOffset by mutableStateOf(Offset.Zero)

    var canUndo by mutableStateOf(false)
    var canRedo by mutableStateOf(false)

    var isToolbarExpanded by mutableStateOf(true)
    var activePanel by mutableStateOf(CanvasPanelType.NONE)
    var showClearDialog by mutableStateOf(false)
    var showCropExport by mutableStateOf(false)
    var editingTextItem by mutableStateOf<CanvasTextItem?>(null)
    var showAddTextDialog by mutableStateOf(false)

    private var preStylusEraserTool: CanvasTool = CanvasTool.PEN

    var onChangeListener: (() -> Unit)? = null

    private fun notifyChanged() {
        canUndo = history.canUndo
        canRedo = history.canRedo
        onChangeListener?.invoke()
    }

    fun selectTool(tool: CanvasTool) {
        if (tool != CanvasTool.ERASER) {
            preStylusEraserTool = tool
        }
        activeTool = tool
        closePanels()
    }

    fun toggleStylusEraser() {
        if (activeTool == CanvasTool.ERASER) {
            activeTool = preStylusEraserTool
        } else {
            preStylusEraserTool = activeTool
            activeTool = CanvasTool.ERASER
        }
        closePanels()
    }

    fun commitCurrentStroke() {
        isActivelyDrawing = false
        if (activeStrokePoints.isEmpty()) {
            activeStylusPoints = emptyList()
            isCurrentStrokeStylus = false
            return
        }
        val effectiveWidth = when (activeTool) {
            CanvasTool.ARROW -> arrowWidth
            CanvasTool.SHAPE -> shapeStrokeWidth
            else -> strokeWidth
        }
        val stroke = CanvasStroke(
            points = activeStrokePoints,
            color = activeColor,
            strokeWidth = effectiveWidth,
            tool = activeTool,
            penStyle = penStyle,
            shapeType = shapeType,
            isFilled = shapeFilled,
            alpha = if (activeTool == CanvasTool.HIGHLIGHTER) 0.4f else 1f,
            stylusPoints = if (isCurrentStrokeStylus) activeStylusPoints else emptyList(),
            isFromStylus = isCurrentStrokeStylus && activeStylusPoints.isNotEmpty()
        )
        strokes = strokes + stroke
        activeStrokePoints = emptyList()
        activeStylusPoints = emptyList()
        isCurrentStrokeStylus = false
        history.record(CanvasAction.AddStroke(stroke))
        notifyChanged()
    }

    fun cancelCurrentStroke() {
        isActivelyDrawing = false
        activeStrokePoints = emptyList()
        activeStylusPoints = emptyList()
        isCurrentStrokeStylus = false
    }

    fun eraseStrokesAt(worldPoint: Offset, radius: Float = eraserRadius): Boolean {
        val radiusSquared = radius * radius
        val removed = strokes.filter { stroke ->
            if (stroke.points.any { pt ->
                val dx = pt.x - worldPoint.x
                val dy = pt.y - worldPoint.y
                (dx * dx + dy * dy) <= radiusSquared
            }) {
                true
            } else if (stroke.points.size >= 2) {
                stroke.points.zipWithNext().any { (p1, p2) ->
                    val segX = p2.x - p1.x
                    val segY = p2.y - p1.y
                    val segLenSq = segX * segX + segY * segY
                    if (segLenSq == 0f) false
                    else {
                        val t = (((worldPoint.x - p1.x) * segX + (worldPoint.y - p1.y) * segY) / segLenSq).coerceIn(0f, 1f)
                        val projX = p1.x + t * segX
                        val projY = p1.y + t * segY
                        val dx = worldPoint.x - projX
                        val dy = worldPoint.y - projY
                        (dx * dx + dy * dy) <= radiusSquared
                    }
                }
            } else false
        }
        if (removed.isNotEmpty()) {
            val removedIds = removed.map { it.id }.toSet()
            strokes = strokes.filterNot { it.id in removedIds }
            history.record(CanvasAction.RemoveStrokes(removed))
            notifyChanged()
            return true
        }
        return false
    }

    fun addText(text: String, position: Offset) {
        if (text.isBlank()) return
        val newItem = CanvasTextItem(
            text = text,
            position = position,
            color = activeColor,
            fontSizeSp = 20f
        )
        textItems = textItems + newItem
        history.record(CanvasAction.AddText(newItem))
        notifyChanged()
    }

    fun updateText(updated: CanvasTextItem) {
        val old = textItems.find { it.id == updated.id } ?: return
        textItems = textItems.map { if (it.id == updated.id) updated else it }
        history.record(CanvasAction.EditText(old, updated))
        notifyChanged()
    }

    fun moveTextPreview(id: Long, newPosition: Offset) {
        textItems = textItems.map { item ->
            if (item.id == id) item.copy(position = newPosition) else item
        }
    }

    fun commitTextMove(id: Long, originalItem: CanvasTextItem) {
        val current = textItems.find { it.id == id } ?: return
        if (current.position != originalItem.position) {
            history.record(CanvasAction.EditText(originalItem, current))
            notifyChanged()
        }
    }

    fun removeText(id: Long) {
        val item = textItems.find { it.id == id } ?: return
        textItems = textItems.filterNot { it.id == id }
        if (selectedTextId == id) selectedTextId = null
        history.record(CanvasAction.RemoveText(item))
        notifyChanged()
    }

    fun setUnderlay(image: CanvasUnderlayImage) {
        val old = underlayImage
        underlayImage = image
        history.record(CanvasAction.SetUnderlay(old, image))
        notifyChanged()
    }

    fun setUnderlayAlpha(alpha: Float) {
        val current = underlayImage ?: return
        underlayImage = current.copy(alpha = alpha.coerceIn(0.1f, 1f))
        notifyChanged()
    }

    fun removeUnderlay() {
        if (underlayImage == null) return
        val old = underlayImage
        underlayImage = null
        history.record(CanvasAction.SetUnderlay(old, null))
        notifyChanged()
    }

    fun setCustomBackground(color: Color?) {
        customBackgroundColor = color
        notifyChanged()
    }

    fun setBgMode(mode: CanvasBackgroundMode) {
        backgroundMode = mode
        notifyChanged()
    }

    fun loadSnapshot(snapshot: CanvasProjectSnapshot, notify: Boolean = false) {
        strokes = snapshot.strokes
        textItems = snapshot.textItems
        backgroundMode = snapshot.backgroundMode
        customBackgroundColor = snapshot.customBackgroundColor
        isToneInverted = snapshot.isToneInverted
        underlayImage = snapshot.underlayImage
        activeStrokePoints = emptyList()
        activeStylusPoints = emptyList()
        isCurrentStrokeStylus = false
        isActivelyDrawing = false
        selectedTextId = null
        zoomScale = 1f
        panOffset = Offset.Zero
        history.clear()
        canUndo = false
        canRedo = false
        if (notify) notifyChanged()
    }

    /**
     * Resets canvas state cleanly for a new or switched sketchbook project without recording
     * undo history from the prior project or triggering auto-save on the previous project ID.
     */
    fun resetForNewProject(
        underlay: CanvasUnderlayImage? = null,
        background: CanvasBackgroundMode = backgroundMode
    ) {
        strokes = emptyList()
        textItems = emptyList()
        activeStrokePoints = emptyList()
        activeStylusPoints = emptyList()
        isCurrentStrokeStylus = false
        isActivelyDrawing = false
        selectedTextId = null
        backgroundMode = background
        customBackgroundColor = null
        isToneInverted = false
        underlayImage = underlay
        zoomScale = 1f
        panOffset = Offset.Zero
        history.clear()
        canUndo = false
        canRedo = false
    }

    fun undo() {
        val result = history.undoFull(strokes, textItems, underlayImage) ?: return
        strokes = result.strokes
        textItems = result.texts
        underlayImage = result.underlayImage
        notifyChanged()
    }

    fun redo() {
        val result = history.redoFull(strokes, textItems, underlayImage) ?: return
        strokes = result.strokes
        textItems = result.texts
        underlayImage = result.underlayImage
        notifyChanged()
    }

    fun clearCanvas() {
        if (strokes.isEmpty() && textItems.isEmpty() && underlayImage == null) return
        history.record(CanvasAction.Clear(strokes, textItems, underlayImage))
        strokes = emptyList()
        textItems = emptyList()
        activeStrokePoints = emptyList()
        activeStylusPoints = emptyList()
        isCurrentStrokeStylus = false
        isActivelyDrawing = false
        selectedTextId = null
        underlayImage = null
        notifyChanged()
    }

    fun applyViewportTransform(centroid: Offset, pan: Offset, zoom: Float) {
        val prevScale = zoomScale
        val newScale = (prevScale * zoom).coerceIn(MIN_ZOOM, MAX_ZOOM)
        val worldCentroidX = (centroid.x - panOffset.x) / prevScale
        val worldCentroidY = (centroid.y - panOffset.y) / prevScale
        val newOffsetX = centroid.x - worldCentroidX * newScale + pan.x
        val newOffsetY = centroid.y - worldCentroidY * newScale + pan.y
        zoomScale = newScale
        panOffset = Offset(newOffsetX, newOffsetY)
    }

    fun resetZoomAndPan() {
        zoomScale = 1f
        panOffset = Offset.Zero
    }

    fun togglePanel(panel: CanvasPanelType) {
        activePanel = if (activePanel == panel) CanvasPanelType.NONE else panel
    }

    fun closePanels() {
        activePanel = CanvasPanelType.NONE
    }

    fun invertTones() {
        isToneInverted = !isToneInverted
        strokes = strokes.map { stroke ->
            stroke.copy(color = invertToneIfMonochrome(stroke.color))
        }
        textItems = textItems.map { item ->
            item.copy(color = invertToneIfMonochrome(item.color))
        }
        activeColor = invertToneIfMonochrome(activeColor)
        notifyChanged()
    }

    private fun invertToneIfMonochrome(color: Color): Color {
        val maxChannel = maxOf(color.red, color.green, color.blue)
        val minChannel = minOf(color.red, color.green, color.blue)
        val isMonochrome = (maxChannel - minChannel) < 0.15f
        return if (isMonochrome) {
            val lum = 0.299f * color.red + 0.587f * color.green + 0.114f * color.blue
            if (lum < 0.5f) Color.White else Color.Black
        } else {
            color
        }
    }

    companion object {
        const val MIN_ZOOM = 0.25f
        const val MAX_ZOOM = 6f
    }
}
