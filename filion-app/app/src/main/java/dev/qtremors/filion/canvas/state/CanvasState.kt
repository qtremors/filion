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
    COLOR,
    SHAPE,
    ARROW,
    TEXT_OPTIONS,
    BACKGROUND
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
    var shapeStrokeWidth by mutableFloatStateOf(6f)
    var arrowWidth by mutableFloatStateOf(6f)
    var backgroundMode by mutableStateOf(CanvasBackgroundMode.PLAIN)
    var customBackgroundColor by mutableStateOf<Color?>(null)
    var underlayImage by mutableStateOf<CanvasUnderlayImage?>(null)
    var isToneInverted by mutableStateOf(false)
    var isTopMenuOpen by mutableStateOf(false)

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

    var onChangeListener: (() -> Unit)? = null

    private fun notifyChanged() {
        canUndo = history.canUndo
        canRedo = history.canRedo
        onChangeListener?.invoke()
    }

    fun commitCurrentStroke() {
        if (activeStrokePoints.isEmpty()) return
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
            alpha = if (activeTool == CanvasTool.HIGHLIGHTER) 0.4f else 1f
        )
        strokes = strokes + stroke
        activeStrokePoints = emptyList()
        history.record(CanvasAction.AddStroke(stroke))
        notifyChanged()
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

    fun loadSnapshot(snapshot: CanvasProjectSnapshot) {
        strokes = snapshot.strokes
        textItems = snapshot.textItems
        backgroundMode = snapshot.backgroundMode
        customBackgroundColor = snapshot.customBackgroundColor
        isToneInverted = snapshot.isToneInverted
        underlayImage = snapshot.underlayImage
        history.clear()
        notifyChanged()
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
        selectedTextId = null
        underlayImage = null
        notifyChanged()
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
        textItems = textItems.map { textItem ->
            textItem.copy(color = invertToneIfMonochrome(textItem.color))
        }
        activeColor = invertToneIfMonochrome(activeColor)
        notifyChanged()
    }

    private fun invertToneIfMonochrome(c: Color): Color {
        val r = c.red
        val g = c.green
        val b = c.blue
        val delta = maxOf(r, g, b) - minOf(r, g, b)
        // Invert only if color is monochromatic/grayscale (delta < 0.15f)
        return if (delta < 0.15f) {
            if (c == Color.Black) Color.White
            else if (c == Color.White) Color.Black
            else Color(1f - r, 1f - g, 1f - b, c.alpha)
        } else {
            c
        }
    }
}
