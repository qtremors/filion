package dev.qtremors.filion.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import dev.qtremors.filion.canvas.model.CanvasShapeType
import dev.qtremors.filion.canvas.model.CanvasTool
import dev.qtremors.filion.canvas.state.CanvasState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CanvasStateTest {

    @Test
    fun `initial state defaults are correct`() {
        val state = CanvasState()
        assertEquals(CanvasTool.PEN, state.activeTool)
        assertTrue(state.isToolbarExpanded)
        assertFalse(state.canUndo)
        assertFalse(state.canRedo)
        assertTrue(state.strokes.isEmpty())
        assertTrue(state.textItems.isEmpty())
    }

    @Test
    fun `committing stroke updates history and undo state`() {
        val state = CanvasState()
        state.activeStrokePoints = listOf(Offset(0f, 0f), Offset(10f, 10f))
        state.commitCurrentStroke()

        assertEquals(1, state.strokes.size)
        assertTrue(state.canUndo)
        assertFalse(state.canRedo)

        state.undo()
        assertTrue(state.strokes.isEmpty())
        assertFalse(state.canUndo)
        assertTrue(state.canRedo)

        state.redo()
        assertEquals(1, state.strokes.size)
        assertTrue(state.canUndo)
        assertFalse(state.canRedo)
    }

    @Test
    fun `eraseStrokesAt erases via segment distance projection`() {
        val state = CanvasState()
        // Create a line segment from (0, 0) to (100, 0)
        state.activeStrokePoints = listOf(Offset(0f, 0f), Offset(100f, 0f))
        state.commitCurrentStroke()
        assertEquals(1, state.strokes.size)

        // Point (50, 5) is within radius 10 of the segment (0, 0) -> (100, 0)
        val erased = state.eraseStrokesAt(Offset(50f, 5f), radius = 10f)
        assertTrue(erased)
        assertTrue(state.strokes.isEmpty())
        assertTrue(state.canUndo)

        // Undo brings it back
        state.undo()
        assertEquals(1, state.strokes.size)

        // Point (50, 50) is outside radius 10
        val erasedFar = state.eraseStrokesAt(Offset(50f, 50f), radius = 10f)
        assertFalse(erasedFar)
        assertEquals(1, state.strokes.size)
    }

    @Test
    fun `triangle shape type can be configured`() {
        val state = CanvasState()
        state.shapeType = CanvasShapeType.TRIANGLE
        assertEquals(CanvasShapeType.TRIANGLE, state.shapeType)
        state.shapeFilled = true
        assertTrue(state.shapeFilled)
    }

    @Test
    fun `toolbar toggle changes expanded state`() {
        val state = CanvasState()
        assertTrue(state.isToolbarExpanded)
        state.isToolbarExpanded = false
        assertFalse(state.isToolbarExpanded)
    }
}
