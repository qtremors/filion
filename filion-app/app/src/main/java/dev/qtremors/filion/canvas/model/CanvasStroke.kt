package dev.qtremors.filion.canvas.model

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color

/**
 * Model representing a drawn stroke or shape on the canvas.
 */
data class CanvasStroke(
    val id: Long = System.nanoTime(),
    val points: List<Offset>,
    val color: Color,
    val strokeWidth: Float,
    val tool: CanvasTool = CanvasTool.PEN,
    val penStyle: PenStyle = PenStyle.NORMAL,
    val shapeType: CanvasShapeType = CanvasShapeType.RECTANGLE,
    val isFilled: Boolean = false,
    val alpha: Float = 1f
)
