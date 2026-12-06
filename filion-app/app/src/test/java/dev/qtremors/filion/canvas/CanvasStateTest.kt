package dev.qtremors.filion.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import dev.qtremors.filion.canvas.drawing.CanvasProjectSnapshot
import dev.qtremors.filion.canvas.model.CanvasBackgroundMode
import dev.qtremors.filion.canvas.model.CanvasShapeType
import dev.qtremors.filion.canvas.model.CanvasStylusPoint
import dev.qtremors.filion.canvas.model.CanvasTextItem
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

    @Test
    fun `invertTones inverts black to white and flips tone flag`() {
        val state = CanvasState(initialColor = Color.Black)
        state.activeStrokePoints = listOf(Offset(0f, 0f), Offset(10f, 10f))
        state.commitCurrentStroke()
        state.addText("Invert Test", Offset(20f, 20f))

        assertFalse(state.isToneInverted)
        assertEquals(Color.Black, state.strokes.first().color)
        assertEquals(Color.Black, state.textItems.first().color)
        assertEquals(Color.Black, state.activeColor)

        state.invertTones()

        assertTrue(state.isToneInverted)
        assertEquals(Color.White, state.strokes.first().color)
        assertEquals(Color.White, state.textItems.first().color)
        assertEquals(Color.White, state.activeColor)

        state.invertTones()
        assertFalse(state.isToneInverted)
        assertEquals(Color.Black, state.strokes.first().color)
        assertEquals(Color.Black, state.textItems.first().color)
    }

    @Test
    fun `arrow and shape strokes use independent widths`() {
        val state = CanvasState()
        state.strokeWidth = 4f
        state.arrowWidth = 12f
        state.shapeStrokeWidth = 8f

        // Arrow stroke uses arrowWidth
        state.activeTool = CanvasTool.ARROW
        state.activeStrokePoints = listOf(Offset(0f, 0f), Offset(50f, 50f))
        state.commitCurrentStroke()
        assertEquals(12f, state.strokes.first().strokeWidth)

        // Shape stroke uses shapeStrokeWidth
        state.activeTool = CanvasTool.SHAPE
        state.activeStrokePoints = listOf(Offset(0f, 0f), Offset(100f, 100f))
        state.commitCurrentStroke()
        assertEquals(8f, state.strokes[1].strokeWidth)

        // Pen stroke uses standard strokeWidth
        state.activeTool = CanvasTool.PEN
        state.activeStrokePoints = listOf(Offset(0f, 0f), Offset(10f, 10f))
        state.commitCurrentStroke()
        assertEquals(4f, state.strokes[2].strokeWidth)
    }

    @Test
    fun `invertTones preserves chromatic colors while inverting monochrome`() {
        val state = CanvasState()
        // Chromatic stroke (pure red: r=1, g=0, b=0 -> delta = 1 > 0.15)
        state.activeColor = Color.Red
        state.activeStrokePoints = listOf(Offset(0f, 0f), Offset(10f, 10f))
        state.commitCurrentStroke()

        // Monochrome stroke (black)
        state.activeColor = Color.Black
        state.activeStrokePoints = listOf(Offset(20f, 20f), Offset(30f, 30f))
        state.commitCurrentStroke()

        state.invertTones()

        // Red remains Red
        assertEquals(Color.Red, state.strokes[0].color)
        // Black becomes White
        assertEquals(Color.White, state.strokes[1].color)
    }

    @Test
    fun `custom background color and mode can be updated`() {
        val state = CanvasState()
        var changed = false
        state.onChangeListener = { changed = true }

        state.setCustomBackground(Color.Yellow)
        assertEquals(Color.Yellow, state.customBackgroundColor)
        assertTrue(changed)

        changed = false
        state.setBgMode(CanvasBackgroundMode.GRID)
        assertEquals(CanvasBackgroundMode.GRID, state.backgroundMode)
        assertTrue(changed)
    }

    @Test
    fun `loadSnapshot updates state and clears history`() {
        val state = CanvasState()
        state.activeStrokePoints = listOf(Offset(0f, 0f), Offset(10f, 10f))
        state.commitCurrentStroke()
        assertTrue(state.canUndo)

        val snapshot = CanvasProjectSnapshot(
            strokes = emptyList(),
            textItems = listOf(CanvasTextItem(text = "Restored", position = Offset(10f, 10f))),
            backgroundMode = CanvasBackgroundMode.DOTS,
            customBackgroundColor = Color.Cyan,
            isToneInverted = true,
            underlayImage = null
        )

        state.loadSnapshot(snapshot)

        assertTrue(state.strokes.isEmpty())
        assertEquals(1, state.textItems.size)
        assertEquals("Restored", state.textItems.first().text)
        assertEquals(CanvasBackgroundMode.DOTS, state.backgroundMode)
        assertEquals(Color.Cyan, state.customBackgroundColor)
        assertTrue(state.isToneInverted)
        assertFalse(state.canUndo)
        assertFalse(state.canRedo)
    }

    @Test
    fun `applyViewportTransform anchors zoom around pinch centroid`() {
        val state = CanvasState()
        val centroid = Offset(200f, 300f)

        state.applyViewportTransform(centroid = centroid, pan = Offset.Zero, zoom = 2f)

        assertEquals(2f, state.zoomScale, 0.001f)
        // World point (200, 300) should still map to screen (200, 300)
        val screenX = 200f * state.zoomScale + state.panOffset.x
        val screenY = 300f * state.zoomScale + state.panOffset.y
        assertEquals(centroid.x, screenX, 0.01f)
        assertEquals(centroid.y, screenY, 0.01f)
    }

    @Test
    fun `toggleStylusEraser switches to eraser and restores previous tool`() {
        val state = CanvasState()
        state.selectTool(CanvasTool.HIGHLIGHTER)
        assertEquals(CanvasTool.HIGHLIGHTER, state.activeTool)

        state.toggleStylusEraser()
        assertEquals(CanvasTool.ERASER, state.activeTool)

        state.toggleStylusEraser()
        assertEquals(CanvasTool.HIGHLIGHTER, state.activeTool)
    }

    @Test
    fun `commitCurrentStroke preserves stylus points and clears active buffers`() {
        val state = CanvasState()
        state.isCurrentStrokeStylus = true
        state.isActivelyDrawing = true
        state.activeStrokePoints = listOf(Offset(0f, 0f), Offset(20f, 20f))
        state.activeStylusPoints = listOf(
            CanvasStylusPoint(Offset(0f, 0f), pressure = 0.4f, tilt = 0.2f),
            CanvasStylusPoint(Offset(20f, 20f), pressure = 0.9f, tilt = 0.5f)
        )

        state.commitCurrentStroke()

        assertFalse(state.isActivelyDrawing)
        assertFalse(state.isCurrentStrokeStylus)
        assertTrue(state.activeStylusPoints.isEmpty())
        assertEquals(1, state.strokes.size)
        val committed = state.strokes.first()
        assertTrue(committed.isFromStylus)
        assertEquals(2, committed.stylusPoints.size)
        assertEquals(0.4f, committed.stylusPoints[0].pressure, 0.01f)
    }

    @Test
    fun `moveTextPreview and commitTextMove record a single undo step`() {
        val state = CanvasState()
        state.addText("Label", Offset(10f, 10f))
        val original = state.textItems.first()

        state.moveTextPreview(original.id, Offset(30f, 40f))
        state.moveTextPreview(original.id, Offset(80f, 90f))
        state.commitTextMove(original.id, original)

        assertEquals(Offset(80f, 90f), state.textItems.first().position)

        // Single undo restores the original pre-drag position
        state.undo()
        assertEquals(Offset(10f, 10f), state.textItems.first().position)
    }

    @Test
    fun `eraserRadius governs default eraseStrokesAt hit area`() {
        val state = CanvasState()
        state.activeStrokePoints = listOf(Offset(0f, 0f), Offset(100f, 0f))
        state.commitCurrentStroke()

        state.eraserRadius = 12f
        assertFalse(state.eraseStrokesAt(Offset(50f, 20f)))
        assertEquals(1, state.strokes.size)

        state.eraserRadius = 32f
        assertTrue(state.eraseStrokesAt(Offset(50f, 20f)))
        assertTrue(state.strokes.isEmpty())
    }

    @Test
    fun `resetForNewProject clears canvas and history without firing onChangeListener`() {
        val state = CanvasState()
        state.activeStrokePoints = listOf(Offset(0f, 0f), Offset(50f, 50f))
        state.commitCurrentStroke()
        state.addText("Note", Offset(10f, 10f))
        state.setCustomBackground(Color.Yellow)
        state.zoomScale = 2.5f

        var changeCallbacks = 0
        state.onChangeListener = { changeCallbacks++ }

        state.resetForNewProject()

        assertEquals(0, changeCallbacks)
        assertTrue(state.strokes.isEmpty())
        assertTrue(state.textItems.isEmpty())
        assertEquals(1f, state.zoomScale)
        assertEquals(null, state.customBackgroundColor)
        assertFalse(state.canUndo)
    }

    @Test
    fun `batched erase session creates single undo entry and preserves stroke Z-order`() {
        val state = CanvasState()
        state.activeColor = Color.Red
        state.activeStrokePoints = listOf(Offset(0f, 0f), Offset(20f, 0f))
        state.commitCurrentStroke()
        val id0 = state.strokes[0].id

        state.activeColor = Color.Green
        state.activeStrokePoints = listOf(Offset(0f, 100f), Offset(20f, 100f))
        state.commitCurrentStroke()
        val id1 = state.strokes[1].id

        state.activeColor = Color.Blue
        state.activeStrokePoints = listOf(Offset(0f, 200f), Offset(20f, 200f))
        state.commitCurrentStroke()
        val id2 = state.strokes[2].id

        state.beginEraseSession()
        assertTrue(state.eraseStrokesAt(Offset(10f, 0f), radius = 8f))
        assertTrue(state.eraseStrokesAt(Offset(10f, 200f), radius = 8f))
        state.endEraseSession()

        assertEquals(listOf(id1), state.strokes.map { it.id })

        // Single undo restores both erased strokes in their exact original Z-order
        state.undo()
        assertEquals(listOf(id0, id1, id2), state.strokes.map { it.id })
    }

    @Test
    fun `invertTones is fully undoable and redoable`() {
        val state = CanvasState(initialColor = Color.Black)
        state.activeStrokePoints = listOf(Offset(0f, 0f), Offset(10f, 10f))
        state.commitCurrentStroke()

        state.invertTones()
        assertTrue(state.isToneInverted)
        assertEquals(Color.White, state.strokes.first().color)

        state.undo()
        assertFalse(state.isToneInverted)
        assertEquals(Color.Black, state.strokes.first().color)

        state.redo()
        assertTrue(state.isToneInverted)
        assertEquals(Color.White, state.strokes.first().color)
    }

    @Test
    fun `eraseStrokesAt accurately hits rectangle edges and filled circles`() {
        val state = CanvasState()
        state.activeTool = CanvasTool.SHAPE
        state.shapeType = CanvasShapeType.RECTANGLE
        state.shapeFilled = false
        state.activeStrokePoints = listOf(Offset(0f, 0f), Offset(100f, 100f))
        state.commitCurrentStroke()

        // Center of hollow rectangle misses
        assertFalse(state.eraseStrokesAt(Offset(50f, 50f), radius = 6f))
        // Right edge midpoint hits
        assertTrue(state.eraseStrokesAt(Offset(100f, 50f), radius = 6f))
        assertTrue(state.strokes.isEmpty())

        // Filled circle hits inside center
        state.shapeType = CanvasShapeType.CIRCLE
        state.shapeFilled = true
        state.activeStrokePoints = listOf(Offset(50f, 50f), Offset(90f, 50f))
        state.commitCurrentStroke()
        assertTrue(state.eraseStrokesAt(Offset(60f, 50f), radius = 4f))
        assertTrue(state.strokes.isEmpty())
    }
}
