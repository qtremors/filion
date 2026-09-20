package dev.qtremors.filion.canvas.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import dev.qtremors.filion.canvas.model.CanvasBackgroundMode
import dev.qtremors.filion.canvas.model.CanvasShapeType
import dev.qtremors.filion.canvas.model.CanvasStroke
import dev.qtremors.filion.canvas.model.CanvasTextItem
import dev.qtremors.filion.canvas.model.CanvasTool
import dev.qtremors.filion.canvas.model.PenStyle

/**
 * Secondary tool configuration panels.
 */
enum class CanvasPanelType {
    NONE,
    WIDTH,
    COLOR,
    SHAPE,
    ARROW,
    TEXT_OPTIONS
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
    var penStyle by mutableStateOf(PenStyle.NORMAL)
    var shapeType by mutableStateOf(CanvasShapeType.RECTANGLE)
    var shapeFilled by mutableStateOf(false)
    var backgroundMode by mutableStateOf(CanvasBackgroundMode.PLAIN)

    var strokes by mutableStateOf<List<CanvasStroke>>(emptyList())
    var activeStrokePoints by mutableStateOf<List<Offset>>(emptyList())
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

    private fun updateUndoRedoState() {
        canUndo = history.canUndo
        canRedo = history.canRedo
    }

    fun commitCurrentStroke() {
        if (activeStrokePoints.isEmpty()) return
        val stroke = CanvasStroke(
            points = activeStrokePoints,
            color = activeColor,
            strokeWidth = strokeWidth,
            tool = activeTool,
            penStyle = penStyle,
            shapeType = shapeType,
            isFilled = shapeFilled,
            alpha = if (activeTool == CanvasTool.HIGHLIGHTER) 0.4f else 1f
        )
        strokes = strokes + stroke
        activeStrokePoints = emptyList()
        history.record(CanvasAction.AddStroke(stroke))
        updateUndoRedoState()
    }

    fun cancelCurrentStroke() {
        activeStrokePoints = emptyList()
    }

    fun eraseStrokesAt(worldPoint: Offset, radius: Float = 24f): Boolean {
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
            updateUndoRedoState()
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
        updateUndoRedoState()
    }

    fun updateText(updated: CanvasTextItem) {
        val old = textItems.find { it.id == updated.id } ?: return
        textItems = textItems.map { if (it.id == updated.id) updated else it }
        history.record(CanvasAction.EditText(old, updated))
        updateUndoRedoState()
    }

    fun removeText(id: Long) {
        val item = textItems.find { it.id == id } ?: return
        textItems = textItems.filterNot { it.id == id }
        if (selectedTextId == id) selectedTextId = null
        history.record(CanvasAction.RemoveText(item))
        updateUndoRedoState()
    }

    fun undo() {
        val result = history.undo(strokes, textItems) ?: return
        strokes = result.first
        textItems = result.second
        updateUndoRedoState()
    }

    fun redo() {
        val result = history.redo(strokes, textItems) ?: return
        strokes = result.first
        textItems = result.second
        updateUndoRedoState()
    }

    fun clearCanvas() {
        if (strokes.isEmpty() && textItems.isEmpty()) return
        history.record(CanvasAction.Clear(strokes, textItems))
        strokes = emptyList()
        textItems = emptyList()
        activeStrokePoints = emptyList()
        selectedTextId = null
        updateUndoRedoState()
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
}
