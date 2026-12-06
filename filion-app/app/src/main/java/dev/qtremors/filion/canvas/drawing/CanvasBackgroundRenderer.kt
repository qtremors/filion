package dev.qtremors.filion.canvas.drawing

import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import dev.qtremors.filion.canvas.model.CanvasBackgroundMode

/**
 * Renders background patterns (dots, grid, plain, transparent) aligned to zoom and pan
 * with adaptive level-of-detail spacing and batched dot drawing.
 */
object CanvasBackgroundRenderer {

    private const val PATTERN_SPACING = 48f
    private const val MIN_VISIBLE_SPACING = 20f
    private const val DOT_RADIUS = 2.5f
    private const val GRID_STROKE_WIDTH = 1.2f

    internal fun effectivePatternSpacing(zoomScale: Float): Float {
        var spacing = (PATTERN_SPACING * zoomScale.coerceAtLeast(0.05f))
        while (spacing < MIN_VISIBLE_SPACING) {
            spacing *= 2f
        }
        return spacing
    }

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
        val scaledSpacing = effectivePatternSpacing(zoomScale)
        val startX = (panOffset.x % scaledSpacing + scaledSpacing) % scaledSpacing
        val startY = (panOffset.y % scaledSpacing + scaledSpacing) % scaledSpacing
        val cols = ((size.width + scaledSpacing) / scaledSpacing).toInt() + 1
        val rows = ((size.height + scaledSpacing) / scaledSpacing).toInt() + 1
        val points = ArrayList<Offset>(cols * rows)

        var y = startY
        while (y < size.height + scaledSpacing) {
            var x = startX
            while (x < size.width + scaledSpacing) {
                points.add(Offset(x, y))
                x += scaledSpacing
            }
            y += scaledSpacing
        }

        if (points.isNotEmpty()) {
            val dotDiameter = (DOT_RADIUS * 2f) * zoomScale.coerceIn(0.8f, 2f)
            drawPoints(
                points = points,
                pointMode = PointMode.Points,
                color = patternColor,
                strokeWidth = dotDiameter,
                cap = StrokeCap.Round
            )
        }
    }

    private fun DrawScope.drawGridPattern(
        patternColor: Color,
        panOffset: Offset,
        zoomScale: Float
    ) {
        val scaledSpacing = effectivePatternSpacing(zoomScale)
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
        val bgColor = customBackgroundColor ?: if (isDarkTheme) android.graphics.Color.BLACK else android.graphics.Color.WHITE
        if (!isTransparent && backgroundMode != CanvasBackgroundMode.TRANSPARENT) {
            canvas.drawColor(bgColor)
        }

        val effectiveDark = if (!isTransparent && backgroundMode != CanvasBackgroundMode.TRANSPARENT) {
            androidx.core.graphics.ColorUtils.calculateLuminance(bgColor) < 0.5
        } else {
            isDarkTheme
        }
        val patternColorInt = if (effectiveDark) {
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
