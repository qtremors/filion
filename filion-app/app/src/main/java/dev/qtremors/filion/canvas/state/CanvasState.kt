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
    private var eraseSessionActive = false
    private var eraseSessionOriginalIndices: Map<Long, Int> = emptyMap()
    private val eraseSessionRemoved = mutableListOf<Pair<Int, CanvasStroke>>()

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

    fun beginEraseSession() {
        eraseSessionActive = true
        eraseSessionOriginalIndices = strokes.withIndex().associate { it.value.id to it.index }
        eraseSessionRemoved.clear()
    }

    fun endEraseSession() {
        if (!eraseSessionActive) return
        eraseSessionActive = false
        eraseSessionOriginalIndices = emptyMap()
        if (eraseSessionRemoved.isNotEmpty()) {
            val ordered = eraseSessionRemoved.toList()
            eraseSessionRemoved.clear()
            history.record(
                CanvasAction.RemoveStrokes(
                    removed = ordered.map { it.second },
                    removedIndices = ordered.map { it.first }
                )
            )
            notifyChanged()
        }
    }

    fun eraseStrokesAt(worldPoint: Offset, radius: Float = eraserRadius): Boolean {
        val removedEntries = mutableListOf<Pair<Int, CanvasStroke>>()
        strokes.forEachIndexed { idx, stroke ->
            if (strokeHitsPoint(stroke, worldPoint, radius)) {
                val origIdx = if (eraseSessionActive) {
                    eraseSessionOriginalIndices[stroke.id] ?: idx
                } else {
                    idx
                }
                removedEntries.add(origIdx to stroke)
            }
        }
        if (removedEntries.isNotEmpty()) {
            val removedIds = removedEntries.mapTo(HashSet(removedEntries.size)) { it.second.id }
            strokes = strokes.filterNot { it.id in removedIds }
            if (eraseSessionActive) {
                eraseSessionRemoved.addAll(removedEntries)
            } else {
                history.record(
                    CanvasAction.RemoveStrokes(
                        removed = removedEntries.map { it.second },
                        removedIndices = removedEntries.map { it.first }
                    )
                )
                notifyChanged()
            }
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

    fun previewTextFontSize(id: Long, fontSizeSp: Float) {
        textItems = textItems.map { item ->
            if (item.id == id) item.copy(fontSizeSp = fontSizeSp) else item
        }
    }

    fun commitTextEdit(id: Long, originalItem: CanvasTextItem) {
        val current = textItems.find { it.id == id } ?: return
        if (current != originalItem) {
            history.record(CanvasAction.EditText(originalItem, current))
            notifyChanged()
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

    fun previewUnderlayAlpha(alpha: Float) {
        val current = underlayImage ?: return
        underlayImage = current.copy(alpha = alpha.coerceIn(0.1f, 1f))
    }

    fun commitUnderlayChange(original: CanvasUnderlayImage?) {
        val current = underlayImage
        if (current != original) {
            history.record(CanvasAction.SetUnderlay(original, current))
            notifyChanged()
        }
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
        result.isToneInverted?.let { isToneInverted = it }
        notifyChanged()
    }

    fun redo() {
        val result = history.redoFull(strokes, textItems, underlayImage) ?: return
        strokes = result.strokes
        textItems = result.texts
        underlayImage = result.underlayImage
        result.isToneInverted?.let { isToneInverted = it }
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
        val oldStrokes = strokes
        val oldTexts = textItems
        val oldInverted = isToneInverted
        val newInverted = !oldInverted
        val newStrokes = oldStrokes.map { stroke ->
            stroke.copy(color = invertToneIfMonochrome(stroke.color))
        }
        val newTexts = oldTexts.map { item ->
            item.copy(color = invertToneIfMonochrome(item.color))
        }
        isToneInverted = newInverted
        strokes = newStrokes
        textItems = newTexts
        activeColor = invertToneIfMonochrome(activeColor)
        history.record(
            CanvasAction.InvertTones(
                oldStrokes = oldStrokes,
                newStrokes = newStrokes,
                oldTexts = oldTexts,
                newTexts = newTexts,
                oldInverted = oldInverted,
                newInverted = newInverted
            )
        )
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

private fun pointToSegmentDistSq(pt: Offset, a: Offset, b: Offset): Float {
    val segX = b.x - a.x
    val segY = b.y - a.y
    val segLenSq = segX * segX + segY * segY
    if (segLenSq <= 1e-6f) {
        val dx = pt.x - a.x
        val dy = pt.y - a.y
        return dx * dx + dy * dy
    }
    val t = (((pt.x - a.x) * segX + (pt.y - a.y) * segY) / segLenSq).coerceIn(0f, 1f)
    val projX = a.x + t * segX
    val projY = a.y + t * segY
    val dx = pt.x - projX
    val dy = pt.y - projY
    return dx * dx + dy * dy
}

private fun pointInTriangle(p: Offset, a: Offset, b: Offset, c: Offset): Boolean {
    fun sign(p1: Offset, p2: Offset, p3: Offset): Float =
        (p1.x - p3.x) * (p2.y - p3.y) - (p2.x - p3.x) * (p1.y - p3.y)
    val d1 = sign(p, a, b)
    val d2 = sign(p, b, c)
    val d3 = sign(p, c, a)
    val hasNeg = (d1 < 0f) || (d2 < 0f) || (d3 < 0f)
    val hasPos = (d1 > 0f) || (d2 > 0f) || (d3 > 0f)
    return !(hasNeg && hasPos)
}

/**
 * Accurate hit-test for all canvas stroke kinds (freehand, highlighter, arrows, lines,
 * rectangles, circles, and triangles — both outline and filled).
 */
internal fun strokeHitsPoint(stroke: CanvasStroke, worldPoint: Offset, radius: Float): Boolean {
    if (stroke.points.isEmpty()) return false
    val halfStroke = (if (stroke.tool == CanvasTool.HIGHLIGHTER) stroke.strokeWidth * 1.25f else stroke.strokeWidth * 0.5f)
    val effectiveRadius = radius + halfStroke
    val radiusSq = effectiveRadius * effectiveRadius

    if (stroke.tool == CanvasTool.SHAPE && stroke.points.size >= 2) {
        val start = stroke.points.first()
        val end = stroke.points.last()
        return when (stroke.shapeType) {
            CanvasShapeType.LINE -> pointToSegmentDistSq(worldPoint, start, end) <= radiusSq
            CanvasShapeType.RECTANGLE -> {
                val left = minOf(start.x, end.x)
                val right = maxOf(start.x, end.x)
                val top = minOf(start.y, end.y)
                val bottom = maxOf(start.y, end.y)
                if (stroke.isFilled &&
                    worldPoint.x in (left - radius)..(right + radius) &&
                    worldPoint.y in (top - radius)..(bottom + radius)
                ) {
                    true
                } else {
                    val tl = Offset(left, top)
                    val tr = Offset(right, top)
                    val br = Offset(right, bottom)
                    val bl = Offset(left, bottom)
                    pointToSegmentDistSq(worldPoint, tl, tr) <= radiusSq ||
                        pointToSegmentDistSq(worldPoint, tr, br) <= radiusSq ||
                        pointToSegmentDistSq(worldPoint, br, bl) <= radiusSq ||
                        pointToSegmentDistSq(worldPoint, bl, tl) <= radiusSq
                }
            }
            CanvasShapeType.CIRCLE -> {
                val r = kotlin.math.hypot(end.x - start.x, end.y - start.y)
                val dist = kotlin.math.hypot(worldPoint.x - start.x, worldPoint.y - start.y)
                if (stroke.isFilled) {
                    dist <= r + effectiveRadius
                } else {
                    kotlin.math.abs(dist - r) <= effectiveRadius
                }
            }
            CanvasShapeType.TRIANGLE -> {
                val left = minOf(start.x, end.x)
                val right = maxOf(start.x, end.x)
                val top = minOf(start.y, end.y)
                val bottom = maxOf(start.y, end.y)
                val apex = Offset((left + right) / 2f, top)
                val bl = Offset(left, bottom)
                val br = Offset(right, bottom)
                (stroke.isFilled && pointInTriangle(worldPoint, apex, br, bl)) ||
                    pointToSegmentDistSq(worldPoint, apex, br) <= radiusSq ||
                    pointToSegmentDistSq(worldPoint, br, bl) <= radiusSq ||
                    pointToSegmentDistSq(worldPoint, bl, apex) <= radiusSq
            }
        }
    }

    if (stroke.tool == CanvasTool.ARROW && stroke.points.size >= 2) {
        return pointToSegmentDistSq(worldPoint, stroke.points.first(), stroke.points.last()) <= radiusSq
    }

    if (stroke.points.size == 1) {
        val pt = stroke.points[0]
        val dx = pt.x - worldPoint.x
        val dy = pt.y - worldPoint.y
        return (dx * dx + dy * dy) <= radiusSq
    }
    for (i in 0 until stroke.points.size - 1) {
        if (pointToSegmentDistSq(worldPoint, stroke.points[i], stroke.points[i + 1]) <= radiusSq) {
            return true
        }
    }
    return false
}
