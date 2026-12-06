package dev.qtremors.filion.canvas.state

import dev.qtremors.filion.canvas.model.CanvasStroke
import dev.qtremors.filion.canvas.model.CanvasTextItem
import dev.qtremors.filion.canvas.model.CanvasUnderlayImage

/**
 * Encapsulates an individual atomic action performed on the canvas for undo/redo.
 */
sealed interface CanvasAction {
    data class AddStroke(val stroke: CanvasStroke) : CanvasAction
    data class RemoveStrokes(
        val removed: List<CanvasStroke>,
        val removedIndices: List<Int> = emptyList()
    ) : CanvasAction
    data class AddText(val text: CanvasTextItem) : CanvasAction
    data class RemoveText(val text: CanvasTextItem) : CanvasAction
    data class EditText(val oldItem: CanvasTextItem, val newItem: CanvasTextItem) : CanvasAction
    data class SetUnderlay(val oldImage: CanvasUnderlayImage?, val newImage: CanvasUnderlayImage?) : CanvasAction
    data class InvertTones(
        val oldStrokes: List<CanvasStroke>,
        val newStrokes: List<CanvasStroke>,
        val oldTexts: List<CanvasTextItem>,
        val newTexts: List<CanvasTextItem>,
        val oldInverted: Boolean,
        val newInverted: Boolean
    ) : CanvasAction
    data class Clear(
        val previousStrokes: List<CanvasStroke>,
        val previousTexts: List<CanvasTextItem>,
        val previousUnderlay: CanvasUnderlayImage? = null
    ) : CanvasAction
}

/**
 * Result of a full undo/redo operation including underlay image and tone inversion state.
 */
data class CanvasHistoryResult(
    val strokes: List<CanvasStroke>,
    val texts: List<CanvasTextItem>,
    val underlayImage: CanvasUnderlayImage?,
    val isToneInverted: Boolean? = null
)

/**
 * Manages undo and redo stacks with configurable history capacity.
 */
class CanvasHistory(private val maxCapacity: Int = 50) {
    private val undoStack = ArrayDeque<CanvasAction>()
    private val redoStack = ArrayDeque<CanvasAction>()

    val canUndo: Boolean
        get() = undoStack.isNotEmpty()

    val canRedo: Boolean
        get() = redoStack.isNotEmpty()

    fun record(action: CanvasAction) {
        if (undoStack.size >= maxCapacity) {
            undoStack.removeFirst()
        }
        undoStack.addLast(action)
        redoStack.clear()
    }

    fun undo(
        currentStrokes: List<CanvasStroke>,
        currentTexts: List<CanvasTextItem>
    ): Pair<List<CanvasStroke>, List<CanvasTextItem>>? {
        val result = undoFull(currentStrokes, currentTexts, null) ?: return null
        return Pair(result.strokes, result.texts)
    }

    fun undoFull(
        currentStrokes: List<CanvasStroke>,
        currentTexts: List<CanvasTextItem>,
        currentUnderlay: CanvasUnderlayImage?
    ): CanvasHistoryResult? {
        if (undoStack.isEmpty()) return null
        val action = undoStack.removeLast()
        redoStack.addLast(action)

        return when (action) {
            is CanvasAction.AddStroke -> {
                val updated = currentStrokes.filterNot { it.id == action.stroke.id }
                CanvasHistoryResult(updated, currentTexts, currentUnderlay)
            }
            is CanvasAction.RemoveStrokes -> {
                val updated = if (action.removedIndices.size == action.removed.size && action.removed.isNotEmpty()) {
                    val mutable = currentStrokes.toMutableList()
                    val pairs = action.removedIndices.zip(action.removed).sortedBy { it.first }
                    for ((idx, stroke) in pairs) {
                        mutable.add(idx.coerceIn(0, mutable.size), stroke)
                    }
                    mutable.toList()
                } else {
                    currentStrokes + action.removed
                }
                CanvasHistoryResult(updated, currentTexts, currentUnderlay)
            }
            is CanvasAction.AddText -> {
                val updated = currentTexts.filterNot { it.id == action.text.id }
                CanvasHistoryResult(currentStrokes, updated, currentUnderlay)
            }
            is CanvasAction.RemoveText -> {
                val updated = currentTexts + action.text
                CanvasHistoryResult(currentStrokes, updated, currentUnderlay)
            }
            is CanvasAction.EditText -> {
                val updated = currentTexts.map { if (it.id == action.newItem.id) action.oldItem else it }
                CanvasHistoryResult(currentStrokes, updated, currentUnderlay)
            }
            is CanvasAction.SetUnderlay -> {
                CanvasHistoryResult(currentStrokes, currentTexts, action.oldImage)
            }
            is CanvasAction.InvertTones -> {
                CanvasHistoryResult(action.oldStrokes, action.oldTexts, currentUnderlay, action.oldInverted)
            }
            is CanvasAction.Clear -> {
                CanvasHistoryResult(action.previousStrokes, action.previousTexts, action.previousUnderlay)
            }
        }
    }

    fun redo(
        currentStrokes: List<CanvasStroke>,
        currentTexts: List<CanvasTextItem>
    ): Pair<List<CanvasStroke>, List<CanvasTextItem>>? {
        val result = redoFull(currentStrokes, currentTexts, null) ?: return null
        return Pair(result.strokes, result.texts)
    }

    fun redoFull(
        currentStrokes: List<CanvasStroke>,
        currentTexts: List<CanvasTextItem>,
        currentUnderlay: CanvasUnderlayImage?
    ): CanvasHistoryResult? {
        if (redoStack.isEmpty()) return null
        val action = redoStack.removeLast()
        undoStack.addLast(action)

        return when (action) {
            is CanvasAction.AddStroke -> {
                val updated = currentStrokes + action.stroke
                CanvasHistoryResult(updated, currentTexts, currentUnderlay)
            }
            is CanvasAction.RemoveStrokes -> {
                val removedIds = action.removed.map { it.id }.toSet()
                val updated = currentStrokes.filterNot { it.id in removedIds }
                CanvasHistoryResult(updated, currentTexts, currentUnderlay)
            }
            is CanvasAction.AddText -> {
                val updated = currentTexts + action.text
                CanvasHistoryResult(currentStrokes, updated, currentUnderlay)
            }
            is CanvasAction.RemoveText -> {
                val updated = currentTexts.filterNot { it.id == action.text.id }
                CanvasHistoryResult(currentStrokes, updated, currentUnderlay)
            }
            is CanvasAction.EditText -> {
                val updated = currentTexts.map { if (it.id == action.oldItem.id) action.newItem else it }
                CanvasHistoryResult(currentStrokes, updated, currentUnderlay)
            }
            is CanvasAction.SetUnderlay -> {
                CanvasHistoryResult(currentStrokes, currentTexts, action.newImage)
            }
            is CanvasAction.InvertTones -> {
                CanvasHistoryResult(action.newStrokes, action.newTexts, currentUnderlay, action.newInverted)
            }
            is CanvasAction.Clear -> {
                CanvasHistoryResult(emptyList(), emptyList(), null)
            }
        }
    }

    fun clear() {
        undoStack.clear()
        redoStack.clear()
    }
}
