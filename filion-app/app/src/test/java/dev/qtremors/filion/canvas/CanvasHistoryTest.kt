package dev.qtremors.filion.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import dev.qtremors.filion.canvas.model.CanvasStroke
import dev.qtremors.filion.canvas.model.CanvasTextItem
import dev.qtremors.filion.canvas.model.CanvasTool
import dev.qtremors.filion.canvas.state.CanvasAction
import dev.qtremors.filion.canvas.state.CanvasHistory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CanvasHistoryTest {

    @Test
    fun `empty history has no undo or redo`() {
        val history = CanvasHistory()
        assertFalse(history.canUndo)
        assertFalse(history.canRedo)
    }

    @Test
    fun `adding stroke can be undone and redone`() {
        val history = CanvasHistory()
        val stroke = CanvasStroke(
            points = listOf(Offset(10f, 10f), Offset(20f, 20f)),
            color = Color.Black,
            strokeWidth = 4f,
            tool = CanvasTool.PEN
        )

        history.record(CanvasAction.AddStroke(stroke))
        assertTrue(history.canUndo)
        assertFalse(history.canRedo)

        val afterUndo = history.undo(listOf(stroke), emptyList())
        assertNotNull(afterUndo)
        assertTrue(afterUndo!!.first.isEmpty())
        assertFalse(history.canUndo)
        assertTrue(history.canRedo)

        val afterRedo = history.redo(afterUndo.first, afterUndo.second)
        assertNotNull(afterRedo)
        assertEquals(1, afterRedo!!.first.size)
        assertEquals(stroke.id, afterRedo.first.first().id)
        assertTrue(history.canUndo)
        assertFalse(history.canRedo)
    }

    @Test
    fun `clear action preserves previous state and can be restored`() {
        val history = CanvasHistory()
        val stroke = CanvasStroke(
            points = listOf(Offset(5f, 5f)),
            color = Color.Red,
            strokeWidth = 2f
        )
        val text = CanvasTextItem(
            text = "Note",
            position = Offset(100f, 100f),
            color = Color.Blue
        )

        history.record(CanvasAction.Clear(listOf(stroke), listOf(text)))
        val restored = history.undo(emptyList(), emptyList())

        assertNotNull(restored)
        assertEquals(1, restored!!.first.size)
        assertEquals(1, restored.second.size)
        assertEquals("Note", restored.second.first().text)
    }

    @Test
    fun `text edit can be undone to previous content`() {
        val history = CanvasHistory()
        val oldText = CanvasTextItem(id = 1L, text = "Hello", position = Offset.Zero, color = Color.Black)
        val newText = CanvasTextItem(id = 1L, text = "World", position = Offset.Zero, color = Color.Black)

        history.record(CanvasAction.EditText(oldText, newText))
        val undone = history.undo(emptyList(), listOf(newText))

        assertNotNull(undone)
        assertEquals("Hello", undone!!.second.first().text)

        val redone = history.redo(emptyList(), undone.second)
        assertNotNull(redone)
        assertEquals("World", redone!!.second.first().text)
    }
}
