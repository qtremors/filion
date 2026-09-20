package dev.qtremors.filion.canvas.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.qtremors.filion.R
import dev.qtremors.filion.theme.bounceClickable

private val VIBRANT_PALETTE = listOf(
    Color(0xFF1A1C1E), // Black/Dark
    Color(0xFFFFFFFF), // White
    Color(0xFFE53935), // Red
    Color(0xFFFB8C00), // Orange
    Color(0xFFFDD835), // Yellow
    Color(0xFF43A047), // Green
    Color(0xFF00ACC1), // Cyan
    Color(0xFF1E88E5), // Blue
    Color(0xFF5E35B1), // Deep Purple
    Color(0xFFD81B60), // Pink
    Color(0xFF6D4C41), // Brown
    Color(0xFF78909C)  // Blue Gray
)

private val PASTEL_PALETTE = listOf(
    Color(0xFF424242), // Charcoal
    Color(0xFFEEEEEE), // Light Gray
    Color(0xFFFFCDD2), // Pastel Red
    Color(0xFFFFE0B2), // Pastel Orange
    Color(0xFFFFF9C4), // Pastel Yellow
    Color(0xFFC8E6C9), // Pastel Green
    Color(0xFFB2EBF2), // Pastel Cyan
    Color(0xFFBBDEFB), // Pastel Blue
    Color(0xFFD1C4E9), // Pastel Purple
    Color(0xFFF8BBD0), // Pastel Pink
    Color(0xFFD7CCC8), // Pastel Brown
    Color(0xFFCFD8DC)  // Pastel Slate
)

private val DEEP_PALETTE = listOf(
    Color(0xFF000000), // Pure black
    Color(0xFF616161), // Slate
    Color(0xFFB71C1C), // Deep Red
    Color(0xFFE65100), // Deep Orange
    Color(0xFFF57F17), // Deep Amber
    Color(0xFF1B5E20), // Deep Green
    Color(0xFF006064), // Deep Teal
    Color(0xFF0D47A1), // Deep Blue
    Color(0xFF311B92), // Deep Indigo
    Color(0xFF880E4F), // Deep Pink
    Color(0xFF3E2723), // Deep Brown
    Color(0xFF263238)  // Deep Blue Grey
)

@Composable
fun CanvasColorPicker(
    selectedColor: Color,
    onColorSelected: (Color) -> Unit,
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            initialOffsetY = { it / 2 },
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
        ) + fadeIn(),
        exit = slideOutVertically(
            targetOffsetY = { it / 2 },
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
        ) + fadeOut(),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.canvas_color_palette),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Vibrant row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VIBRANT_PALETTE.forEach { color ->
                        ColorSwatch(
                            color = color,
                            isSelected = selectedColor == color,
                            onClick = { onColorSelected(color) }
                        )
                    }
                }

                // Pastel row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PASTEL_PALETTE.forEach { color ->
                        ColorSwatch(
                            color = color,
                            isSelected = selectedColor == color,
                            onClick = { onColorSelected(color) }
                        )
                    }
                }

                // Deep row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DEEP_PALETTE.forEach { color ->
                        ColorSwatch(
                            color = color,
                            isSelected = selectedColor == color,
                            onClick = { onColorSelected(color) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorSwatch(
    color: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (color == Color.White) Color.LightGray else Color.Transparent
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .bounceClickable(onClick = onClick)
            .background(color)
            .border(1.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            val indicatorColor = if (color == Color.White || color == Color(0xFFEEEEEE) || color == Color(0xFFFFF9C4)) {
                Color.Black
            } else {
                Color.White
            }
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(indicatorColor)
            )
        }
    }
}
