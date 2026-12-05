package dev.qtremors.filion.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private data class BadgePair(
    val lightContainer: Color,
    val lightContent: Color,
    val darkContainer: Color,
    val darkContent: Color
)

private val BadgePalette = listOf(
    BadgePair(Color(0xFFDCE8FF), Color(0xFF17459B), Color(0xFF1A2D4F), Color(0xFF9AC2FF)), // Blue
    BadgePair(Color(0xFFD5F3E3), Color(0xFF145C39), Color(0xFF163827), Color(0xFF8BE2B5)), // Green
    BadgePair(Color(0xFFFFE5CC), Color(0xFF8A4400), Color(0xFF422912), Color(0xFFFFC187)), // Amber
    BadgePair(Color(0xFFEBDDFD), Color(0xFF53288C), Color(0xFF2E1E47), Color(0xFFD2B4FF)), // Violet
    BadgePair(Color(0xFFD2F1F5), Color(0xFF0E5A64), Color(0xFF13363B), Color(0xFF84DCE8)), // Teal
    BadgePair(Color(0xFFFFDCE5), Color(0xFF8B2243), Color(0xFF441B29), Color(0xFFFFA8C0))  // Rose
)

/**
 * Circular tonal icon badge whose accent color is deterministically hashed from [key].
 * Uses pastel circles in light theme and deep circles with pastel icons in dark/OLED themes.
 */
@Composable
fun IconBadge(
    icon: ImageVector,
    key: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    shape: Shape = CircleShape
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f || isSystemInDarkTheme() && MaterialTheme.colorScheme.background.luminance() < 0.5f
    val index = (key.hashCode() and Int.MAX_VALUE) % BadgePalette.size
    val pair = BadgePalette[index]
    val container = if (isDark) pair.darkContainer else pair.lightContainer
    val content = if (isDark) pair.darkContent else pair.lightContent

    Surface(
        shape = shape,
        color = container,
        contentColor = content,
        modifier = modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}
