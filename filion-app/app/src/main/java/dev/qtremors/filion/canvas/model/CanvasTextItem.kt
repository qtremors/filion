package dev.qtremors.filion.canvas.model

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color

/**
 * Font styles for canvas text annotations.
 */
enum class CanvasFontStyle {
    SANS,
    CURSIVE,
    SERIF,
    MONOSPACE
}

/**
 * Model representing an editable text item placed on the canvas.
 */
data class CanvasTextItem(
    val id: Long = System.nanoTime(),
    val text: String,
    val position: Offset,
    val color: Color = Color.Black,
    val fontSizeSp: Float = 20f,
    val fontStyle: CanvasFontStyle = CanvasFontStyle.SANS
)
