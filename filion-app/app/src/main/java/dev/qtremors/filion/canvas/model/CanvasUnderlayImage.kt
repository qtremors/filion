package dev.qtremors.filion.canvas.model

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset

/**
 * Model representing an image underlay positioned on the canvas.
 */
data class CanvasUnderlayImage(
    val bitmap: Bitmap,
    val uriString: String? = null,
    val position: Offset = Offset.Zero,
    val scale: Float = 1f,
    val alpha: Float = 1f
)
