package dev.qtremors.filion.canvas.state

import dev.qtremors.filion.canvas.model.CanvasStroke
import dev.qtremors.filion.canvas.model.CanvasTextItem

/**
 * Encapsulates an individual atomic action performed on the canvas for undo/redo.
 */
sealed interface CanvasAction {
    data class AddStroke(val stroke: CanvasStroke) : CanvasAction
    data class RemoveStrokes(val removed: List<CanvasStroke>) : CanvasAction
    data class AddText(val text: CanvasTextItem) : CanvasAction
    data class RemoveText(val text: CanvasTextItem) : CanvasAction
    data class EditText(val oldItem: CanvasTextItem, val newItem: CanvasTextItem) : CanvasAction
    data class Clear(
        val previousStrokes: List<CanvasStroke>,
        val previousTexts: List<CanvasTextItem>
    ) : CanvasAction
}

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
        if (undoStack.isEmpty()) return null
        val action = undoStack.removeLast()
        redoStack.addLast(action)

        return when (action) {
            is CanvasAction.AddStroke -> {
                val updated = currentStrokes.filterNot { it.id == action.stroke.id }
                Pair(updated, currentTexts)
            }
            is CanvasAction.RemoveStrokes -> {
                val updated = currentStrokes + action.removed
                Pair(updated, currentTexts)
            }
            is CanvasAction.AddText -> {
                val updated = currentTexts.filterNot { it.id == action.text.id }
                Pair(currentStrokes, updated)
            }
            is CanvasAction.RemoveText -> {
                val updated = currentTexts + action.text
                Pair(currentStrokes, updated)
            }
            is CanvasAction.EditText -> {
                val updated = currentTexts.map { if (it.id == action.newItem.id) action.oldItem else it }
                Pair(currentStrokes, updated)
            }
            is CanvasAction.Clear -> {
                Pair(action.previousStrokes, action.previousTexts)
            }
        }
    }

    fun redo(
        currentStrokes: List<CanvasStroke>,
        currentTexts: List<CanvasTextItem>
    ): Pair<List<CanvasStroke>, List<CanvasTextItem>>? {
        if (redoStack.isEmpty()) return null
        val action = redoStack.removeLast()
        undoStack.addLast(action)

        return when (action) {
            is CanvasAction.AddStroke -> {
                val updated = currentStrokes + action.stroke
                Pair(updated, currentTexts)
            }
            is CanvasAction.RemoveStrokes -> {
                val removedIds = action.removed.map { it.id }.toSet()
                val updated = currentStrokes.filterNot { it.id in removedIds }
                Pair(updated, currentTexts)
            }
            is CanvasAction.AddText -> {
                val updated = currentTexts + action.text
                Pair(currentStrokes, updated)
            }
            is CanvasAction.RemoveText -> {
                val updated = currentTexts.filterNot { it.id == action.text.id }
                Pair(currentStrokes, updated)
            }
            is CanvasAction.EditText -> {
                val updated = currentTexts.map { if (it.id == action.oldItem.id) action.newItem else it }
                Pair(currentStrokes, updated)
            }
            is CanvasAction.Clear -> {
                Pair(emptyList(), emptyList())
            }
        }
    }

    fun clear() {
        undoStack.clear()
        redoStack.clear()
    }
}
