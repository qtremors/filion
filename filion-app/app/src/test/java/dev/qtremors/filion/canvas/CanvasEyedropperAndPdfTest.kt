package dev.qtremors.filion.canvas

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import dev.qtremors.filion.canvas.drawing.CanvasExportHelper
import dev.qtremors.filion.canvas.model.CanvasShapeType
import dev.qtremors.filion.canvas.model.CanvasStroke
import dev.qtremors.filion.canvas.model.CanvasTextItem
import dev.qtremors.filion.canvas.model.CanvasTool
import dev.qtremors.filion.canvas.model.CanvasUnderlayImage
import dev.qtremors.filion.canvas.state.CanvasState
import dev.qtremors.filion.canvas.ui.sampleColorAtWorldPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CanvasEyedropperAndPdfTest {

    @Test
    fun `sampleColorAtWorldPoint respects z-order across text, shape strokes, underlay, and background`() {
        val state = CanvasState()
        val bg = Color(0xFF102030)

        // Create a 20x20 red underlay placed at (100, 100) with 50% opacity
        val bmp = Bitmap.createBitmap(20, 20, Bitmap.Config.ARGB_8888)
        val redPixels = IntArray(20 * 20) { AndroidColor.argb(255, 255, 0, 0) }
        bmp.setPixels(redPixels, 0, 20, 0, 0, 20, 20)
        state.underlayImage = CanvasUnderlayImage(
            bitmap = bmp,
            position = Offset(100f, 100f),
            alpha = 0.5f
        )

        // Add a green rectangle stroke from (100, 100) to (160, 160)
        state.strokes = listOf(
            CanvasStroke(
                tool = CanvasTool.SHAPE,
                shapeType = CanvasShapeType.RECTANGLE,
                color = Color(0xFF00FF00),
                strokeWidth = 8f,
                points = listOf(Offset(100f, 100f), Offset(160f, 160f))
            )
        )

        // Add a blue text item at (100, 100)
        state.textItems = listOf(
            CanvasTextItem(
                text = "Note",
                position = Offset(100f, 100f),
                color = Color(0xFF0000FF),
                fontSizeSp = 20f
            )
        )

        // 1. Inside text bounds -> returns text color
        assertEquals(
            Color(0xFF0000FF),
            sampleColorAtWorldPoint(state, Offset(110f, 110f), hitRadiusWorld = 16f, effectiveBgColor = bg)
        )

        // 2. On bottom edge of rectangle (outside text bounds) -> returns shape stroke color
        assertEquals(
            Color(0xFF00FF00),
            sampleColorAtWorldPoint(state, Offset(130f, 160f), hitRadiusWorld = 12f, effectiveBgColor = bg)
        )

        // 3. Remove text and stroke, sample underlay at (110, 110) -> alpha-blended red over bg
        state.textItems = emptyList()
        state.strokes = emptyList()
        val blended = sampleColorAtWorldPoint(state, Offset(110f, 110f), hitRadiusWorld = 12f, effectiveBgColor = bg)
        assertTrue("Expected red channel blended above background", blended.red > bg.red + 0.3f)
        assertEquals(1f, blended.alpha, 0.01f)

        // 4. Outside everything -> returns background
        assertEquals(
            bg,
            sampleColorAtWorldPoint(state, Offset(400f, 400f), hitRadiusWorld = 12f, effectiveBgColor = bg)
        )

        bmp.recycle()
    }

    @Test
    fun `computePdfPageSize scales large bitmaps to A4 bounds and preserves small bitmaps`() {
        val (landW, landH) = CanvasExportHelper.computePdfPageSize(1684, 1190)
        assertEquals(842, landW)
        assertEquals(595, landH)

        val (portW, portH) = CanvasExportHelper.computePdfPageSize(1190, 1684)
        assertEquals(595, portW)
        assertEquals(842, portH)

        val (smallW, smallH) = CanvasExportHelper.computePdfPageSize(320, 240)
        assertEquals(320, smallW)
        assertEquals(240, smallH)

        val (clampedW, clampedH) = CanvasExportHelper.computePdfPageSize(0, -10)
        assertEquals(1, clampedW)
        assertEquals(1, clampedH)
    }
}
