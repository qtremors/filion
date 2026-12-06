@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class
)

package dev.qtremors.filion.canvas.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.filion.R
import dev.qtremors.filion.theme.bounceClickable
import dev.qtremors.filion.ui.rememberFilionHaptics
import java.util.Locale
import kotlin.math.roundToInt

private enum class PaletteTab {
    VIBRANT,
    PASTEL,
    DEEP,
    CUSTOM
}

private val VIBRANT_PALETTE = listOf(
    Color(0xFF1A1C1E), // Ink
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
    Color(0xFF000000), // Pure Black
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

internal fun hslToColor(hue: Float, saturation: Float, lightness: Float): Color {
    val h = ((hue % 360f) + 360f) % 360f
    val s = saturation.coerceIn(0f, 1f)
    val l = lightness.coerceIn(0f, 1f)
    val c = (1f - kotlin.math.abs(2f * l - 1f)) * s
    val x = c * (1f - kotlin.math.abs((h / 60f) % 2f - 1f))
    val m = l - c / 2f
    val (r1, g1, b1) = when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color(
        red = (r1 + m).coerceIn(0f, 1f),
        green = (g1 + m).coerceIn(0f, 1f),
        blue = (b1 + m).coerceIn(0f, 1f),
        alpha = 1f
    )
}

internal fun colorToHsl(color: Color): Triple<Float, Float, Float> {
    val r = color.red
    val g = color.green
    val b = color.blue
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min
    val l = (max + min) / 2f
    val s = if (delta == 0f) 0f else delta / (1f - kotlin.math.abs(2f * l - 1f))
    val h = when {
        delta == 0f -> 0f
        max == r -> 60f * (((g - b) / delta) % 6f)
        max == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }.let { if (it < 0f) it + 360f else it }
    return Triple(h, s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))
}

@Composable
fun CanvasColorPicker(
    selectedColor: Color,
    onColorSelected: (Color) -> Unit,
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    val haptics = rememberFilionHaptics()
    var activeTab by remember { mutableStateOf(PaletteTab.VIBRANT) }
    val initialHsl = remember(selectedColor) { colorToHsl(selectedColor) }
    var customHue by remember(activeTab) { mutableFloatStateOf(initialHsl.first) }
    var customSat by remember(activeTab) { mutableFloatStateOf(initialHsl.second) }
    var customLight by remember(activeTab) { mutableFloatStateOf(initialHsl.third) }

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
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.canvas_color_palette),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val hexText = remember(selectedColor) {
                        String.format(Locale.US, "#%06X", selectedColor.toArgb() and 0xFFFFFF)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = hexText,
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(selectedColor)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                        )
                    }
                }

                // Connected Palette Mode Selector
                val tabs = listOf(
                    PaletteTab.VIBRANT to R.string.canvas_palette_vibrant,
                    PaletteTab.PASTEL to R.string.canvas_palette_pastel,
                    PaletteTab.DEEP to R.string.canvas_palette_deep,
                    PaletteTab.CUSTOM to R.string.canvas_palette_custom
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                ) {
                    tabs.forEachIndexed { index, (tab, labelRes) ->
                        ToggleButton(
                            checked = activeTab == tab,
                            onCheckedChange = {
                                haptics.tap()
                                activeTab = tab
                            },
                            modifier = Modifier.weight(1f),
                            shapes = when (index) {
                                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                tabs.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                            }
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }

                if (activeTab == PaletteTab.CUSTOM) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HslSliderRow(
                            label = stringResource(R.string.canvas_color_hue),
                            valueLabel = "${customHue.roundToInt()}°",
                            value = customHue,
                            valueRange = 0f..360f,
                            onValueChange = {
                                customHue = it
                                onColorSelected(hslToColor(customHue, customSat, customLight))
                            }
                        )
                        HslSliderRow(
                            label = stringResource(R.string.canvas_color_saturation),
                            valueLabel = "${(customSat * 100f).roundToInt()}%",
                            value = customSat,
                            valueRange = 0f..1f,
                            onValueChange = {
                                customSat = it
                                onColorSelected(hslToColor(customHue, customSat, customLight))
                            }
                        )
                        HslSliderRow(
                            label = stringResource(R.string.canvas_color_lightness),
                            valueLabel = "${(customLight * 100f).roundToInt()}%",
                            value = customLight,
                            valueRange = 0.05f..0.95f,
                            onValueChange = {
                                customLight = it
                                onColorSelected(hslToColor(customHue, customSat, customLight))
                            }
                        )
                    }
                } else {
                    val colors = when (activeTab) {
                        PaletteTab.VIBRANT -> VIBRANT_PALETTE
                        PaletteTab.PASTEL -> PASTEL_PALETTE
                        PaletteTab.DEEP -> DEEP_PALETTE
                        PaletteTab.CUSTOM -> VIBRANT_PALETTE
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        colors.chunked(6).forEach { rowColors ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                rowColors.forEach { color ->
                                    ColorSwatch(
                                        color = color,
                                        isSelected = selectedColor == color,
                                        onClick = {
                                            haptics.tap()
                                            onColorSelected(color)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HslSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        @Suppress("DEPRECATION")
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ColorSwatch(
    color: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else if (color.luminance() > 0.85f) {
        MaterialTheme.colorScheme.outlineVariant
    } else {
        Color.Transparent
    }
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .bounceClickable(onClick = onClick)
            .background(color)
            .border(if (isSelected) 2.5.dp else 1.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            val indicatorColor = if (color.luminance() > 0.55f) Color.Black else Color.White
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = indicatorColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
