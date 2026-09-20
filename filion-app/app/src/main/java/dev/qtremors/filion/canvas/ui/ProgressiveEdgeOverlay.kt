package dev.qtremors.filion.canvas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Direction for progressive edge overlay.
 */
enum class EdgeDirection {
    TOP,
    BOTTOM
}

/**
 * Expressive progressive soft gradient overlay for edges behind floating toolbars.
 */
@Composable
fun ProgressiveEdgeOverlay(
    direction: EdgeDirection,
    modifier: Modifier = Modifier,
    height: Dp = 100.dp,
    baseColor: Color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)
) {
    val brush = when (direction) {
        EdgeDirection.TOP -> Brush.verticalGradient(
            colors = listOf(baseColor, Color.Transparent)
        )
        EdgeDirection.BOTTOM -> Brush.verticalGradient(
            colors = listOf(Color.Transparent, baseColor)
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(brush)
    )
}
