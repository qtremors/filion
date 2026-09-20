package dev.qtremors.filion.canvas.drawing

import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import dev.qtremors.filion.canvas.model.CanvasBackgroundMode
import kotlin.math.floor

/**
 * Renders background patterns (dots, grid, plain, transparent) aligned to zoom and pan.
 */
object CanvasBackgroundRenderer {

    private const val PATTERN_SPACING = 48f
    private const val DOT_RADIUS = 2.5f
    private const val GRID_STROKE_WIDTH = 1.2f

    fun DrawScope.drawCanvasBackground(
        backgroundMode: CanvasBackgroundMode,
        backgroundColor: Color,
        patternColor: Color,
        panOffset: Offset,
        zoomScale: Float
    ) {
        if (backgroundMode != CanvasBackgroundMode.TRANSPARENT) {
            drawRect(color = backgroundColor, size = size)
        }

        when (backgroundMode) {
            CanvasBackgroundMode.PLAIN, CanvasBackgroundMode.TRANSPARENT -> Unit
            CanvasBackgroundMode.DOTS -> {
                drawDotsPattern(patternColor, panOffset, zoomScale)
            }
            CanvasBackgroundMode.GRID -> {
                drawGridPattern(patternColor, panOffset, zoomScale)
            }
        }
    }

    private fun DrawScope.drawDotsPattern(
        patternColor: Color,
        panOffset: Offset,
        zoomScale: Float
    ) {
        val scaledSpacing = PATTERN_SPACING * zoomScale
        val startX = (panOffset.x % scaledSpacing + scaledSpacing) % scaledSpacing
        val startY = (panOffset.y % scaledSpacing + scaledSpacing) % scaledSpacing

        var y = startY
        while (y < size.height + scaledSpacing) {
            var x = startX
            while (x < size.width + scaledSpacing) {
                drawCircle(
                    color = patternColor,
                    radius = DOT_RADIUS * zoomScale.coerceIn(0.8f, 2f),
                    center = Offset(x, y)
                )
                x += scaledSpacing
            }
            y += scaledSpacing
        }
    }

    private fun DrawScope.drawGridPattern(
        patternColor: Color,
        panOffset: Offset,
        zoomScale: Float
    ) {
        val scaledSpacing = PATTERN_SPACING * zoomScale
        val startX = (panOffset.x % scaledSpacing + scaledSpacing) % scaledSpacing
        val startY = (panOffset.y % scaledSpacing + scaledSpacing) % scaledSpacing

        var x = startX
        while (x < size.width + scaledSpacing) {
            drawLine(
                color = patternColor,
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = GRID_STROKE_WIDTH
            )
            x += scaledSpacing
        }

        var y = startY
        while (y < size.height + scaledSpacing) {
            drawLine(
                color = patternColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = GRID_STROKE_WIDTH
            )
            y += scaledSpacing
        }
    }

    fun renderBackgroundToAndroidCanvas(
        canvas: android.graphics.Canvas,
        backgroundMode: CanvasBackgroundMode,
        width: Int,
        height: Int,
        isDarkTheme: Boolean,
        customBackgroundColor: Int? = null,
        isTransparent: Boolean = false
    ) {
        if (!isTransparent && backgroundMode != CanvasBackgroundMode.TRANSPARENT) {
            val bgColor = customBackgroundColor ?: if (isDarkTheme) android.graphics.Color.BLACK else android.graphics.Color.WHITE
            canvas.drawColor(bgColor)
        }

        val patternColorInt = if (isDarkTheme) {
            android.graphics.Color.argb(70, 255, 255, 255)
        } else {
            android.graphics.Color.argb(50, 0, 0, 0)
        }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = patternColorInt
        }

        when (backgroundMode) {
            CanvasBackgroundMode.PLAIN, CanvasBackgroundMode.TRANSPARENT -> Unit
            CanvasBackgroundMode.DOTS -> {
                var y = PATTERN_SPACING
                while (y < height) {
                    var x = PATTERN_SPACING
                    while (x < width) {
                        canvas.drawCircle(x, y, DOT_RADIUS, paint)
                        x += PATTERN_SPACING
                    }
                    y += PATTERN_SPACING
                }
            }
            CanvasBackgroundMode.GRID -> {
                paint.strokeWidth = GRID_STROKE_WIDTH
                var x = PATTERN_SPACING
                while (x < width) {
                    canvas.drawLine(x, 0f, x, height.toFloat(), paint)
                    x += PATTERN_SPACING
                }
                var y = PATTERN_SPACING
                while (y < height) {
                    canvas.drawLine(0f, y, width.toFloat(), y, paint)
                    y += PATTERN_SPACING
                }
            }
        }
    }
}
