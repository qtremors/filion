package dev.qtremors.filion.canvas.input

import android.view.MotionEvent
import androidx.compose.ui.geometry.Offset
import dev.qtremors.filion.canvas.model.CanvasStylusPoint

/**
 * Helpers for hardware stylus detection, button/eraser events, and pressure/tilt mapping.
 */
object CanvasStylusHelper {

    fun isStylus(event: MotionEvent, pointerIndex: Int = 0): Boolean {
        if (pointerIndex < 0 || pointerIndex >= event.pointerCount) return false
        val toolType = event.getToolType(pointerIndex)
        return toolType == MotionEvent.TOOL_TYPE_STYLUS ||
            toolType == MotionEvent.TOOL_TYPE_ERASER
    }

    fun isEraserTip(event: MotionEvent, pointerIndex: Int = 0): Boolean {
        if (pointerIndex < 0 || pointerIndex >= event.pointerCount) return false
        return event.getToolType(pointerIndex) == MotionEvent.TOOL_TYPE_ERASER
    }

    fun isStylusButtonPressed(event: MotionEvent): Boolean {
        return (event.buttonState and MotionEvent.BUTTON_STYLUS_PRIMARY) != 0
    }

    fun extractStylusPoint(
        event: MotionEvent,
        pointerIndex: Int = 0,
        worldOffset: Offset? = null
    ): CanvasStylusPoint {
        val safeIndex = pointerIndex.coerceIn(0, (event.pointerCount - 1).coerceAtLeast(0))
        val pos = worldOffset ?: Offset(event.getX(safeIndex), event.getY(safeIndex))
        val pressure = event.getPressure(safeIndex).coerceIn(0f, 1f)
        val tilt = event.getAxisValue(MotionEvent.AXIS_TILT, safeIndex).coerceIn(0f, 1.57f)
        val orientation = event.getAxisValue(MotionEvent.AXIS_ORIENTATION, safeIndex)
        return CanvasStylusPoint(
            offset = pos,
            pressure = pressure,
            tilt = tilt,
            orientation = orientation
        )
    }

    fun calculatePressureWidth(
        baseWidth: Float,
        pressure: Float,
        minMultiplier: Float = 0.3f
    ): Float {
        val clampedPressure = pressure.coerceIn(0f, 1f)
        val clampedMin = minMultiplier.coerceIn(0.1f, 1f)
        val multiplier = clampedMin + (1f - clampedMin) * clampedPressure
        return (baseWidth * multiplier).coerceAtLeast(1f)
    }

    fun calculateTiltAlpha(
        tilt: Float,
        baseAlpha: Float = 1f,
        maxTilt: Float = 1.0f
    ): Float {
        val safeMax = maxTilt.coerceAtLeast(0.01f)
        val normalizedTilt = (tilt / safeMax).coerceIn(0f, 1f)
        val factor = 0.75f + (0.25f * normalizedTilt)
        return (baseAlpha * factor).coerceIn(0f, 1f)
    }
}
