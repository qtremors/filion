package dev.qtremors.filion.canvas

import android.view.MotionEvent
import androidx.compose.ui.geometry.Offset
import dev.qtremors.filion.canvas.input.CanvasStylusHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CanvasStylusHelperTest {

    @Test
    fun `pressure width scales smoothly and clamps bounds`() {
        assertEquals(3f, CanvasStylusHelper.calculatePressureWidth(10f, 0f, minMultiplier = 0.3f), 0.01f)
        assertEquals(6.5f, CanvasStylusHelper.calculatePressureWidth(10f, 0.5f, minMultiplier = 0.3f), 0.01f)
        assertEquals(10f, CanvasStylusHelper.calculatePressureWidth(10f, 1f, minMultiplier = 0.3f), 0.01f)
        assertEquals(10f, CanvasStylusHelper.calculatePressureWidth(10f, 2f, minMultiplier = 0.3f), 0.01f)
        assertEquals(1f, CanvasStylusHelper.calculatePressureWidth(1f, 0f, minMultiplier = 0.3f), 0.01f)
    }

    @Test
    fun `tilt alpha increases opacity with tilt and stays in range`() {
        assertEquals(0.75f, CanvasStylusHelper.calculateTiltAlpha(0f, baseAlpha = 1f), 0.01f)
        assertEquals(0.875f, CanvasStylusHelper.calculateTiltAlpha(0.5f, baseAlpha = 1f), 0.01f)
        assertEquals(1f, CanvasStylusHelper.calculateTiltAlpha(1f, baseAlpha = 1f), 0.01f)
        assertEquals(0.35f, CanvasStylusHelper.calculateTiltAlpha(1f, baseAlpha = 0.35f), 0.01f)
    }

    @Test
    fun `motion event helpers distinguish stylus eraser tip and touch`() {
        val stylusEvent = createMotionEvent(
            toolType = MotionEvent.TOOL_TYPE_STYLUS,
            buttonState = MotionEvent.BUTTON_STYLUS_PRIMARY,
            pressure = 0.65f,
            tilt = 0.4f
        )
        assertTrue(CanvasStylusHelper.isStylus(stylusEvent))
        assertFalse(CanvasStylusHelper.isEraserTip(stylusEvent))
        assertTrue(CanvasStylusHelper.isStylusButtonPressed(stylusEvent))

        val point = CanvasStylusHelper.extractStylusPoint(stylusEvent, worldOffset = Offset(12f, 34f))
        assertEquals(12f, point.offset.x, 0.01f)
        assertEquals(34f, point.offset.y, 0.01f)
        assertEquals(0.65f, point.pressure, 0.01f)
        assertEquals(0.4f, point.tilt, 0.01f)
        stylusEvent.recycle()

        val eraserEvent = createMotionEvent(toolType = MotionEvent.TOOL_TYPE_ERASER)
        assertTrue(CanvasStylusHelper.isStylus(eraserEvent))
        assertTrue(CanvasStylusHelper.isEraserTip(eraserEvent))
        assertFalse(CanvasStylusHelper.isStylusButtonPressed(eraserEvent))
        eraserEvent.recycle()

        val fingerEvent = createMotionEvent(toolType = MotionEvent.TOOL_TYPE_FINGER)
        assertFalse(CanvasStylusHelper.isStylus(fingerEvent))
        assertFalse(CanvasStylusHelper.isEraserTip(fingerEvent))
        fingerEvent.recycle()
    }

    private fun createMotionEvent(
        toolType: Int,
        buttonState: Int = 0,
        pressure: Float = 1f,
        tilt: Float = 0f
    ): MotionEvent {
        val properties = arrayOf(
            MotionEvent.PointerProperties().apply {
                id = 0
                this.toolType = toolType
            }
        )
        val coords = arrayOf(
            MotionEvent.PointerCoords().apply {
                x = 100f
                y = 200f
                this.pressure = pressure
                setAxisValue(MotionEvent.AXIS_TILT, tilt)
            }
        )
        return MotionEvent.obtain(
            0L,
            0L,
            MotionEvent.ACTION_MOVE,
            1,
            properties,
            coords,
            0,
            buttonState,
            1f,
            1f,
            0,
            0,
            0,
            0
        )
    }
}
