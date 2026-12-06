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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Square
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import kotlin.math.roundToInt
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.qtremors.filion.R
import dev.qtremors.filion.canvas.model.CanvasBackgroundMode
import dev.qtremors.filion.canvas.model.CanvasUnderlayImage
import dev.qtremors.filion.ui.FilionSlider
import dev.qtremors.filion.ui.filionConnectedShapes
import dev.qtremors.filion.ui.filionConnectedToggleColors
import dev.qtremors.filion.ui.rememberFilionHaptics

data class BgColorOption(
    val labelRes: Int,
    val color: Color?,
    val isThemeDefault: Boolean = false
)

val CANVAS_BG_COLOR_PRESETS = listOf(
    BgColorOption(R.string.canvas_bg_preset_default, null, isThemeDefault = true),
    BgColorOption(R.string.canvas_bg_preset_white, Color.White),
    BgColorOption(R.string.canvas_bg_preset_cream, Color(0xFFFFFDF5)),
    BgColorOption(R.string.canvas_bg_preset_mist, Color(0xFFF1F5F9)),
    BgColorOption(R.string.canvas_bg_preset_slate, Color(0xFF1E293B)),
    BgColorOption(R.string.canvas_bg_preset_black, Color.Black)
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CanvasBackgroundPanel(
    currentMode: CanvasBackgroundMode,
    onModeChange: (CanvasBackgroundMode) -> Unit,
    currentColor: Color?,
    onColorChange: (Color?) -> Unit,
    underlayImage: CanvasUnderlayImage?,
    onPickUnderlayImage: () -> Unit,
    onRemoveUnderlayImage: () -> Unit,
    onUnderlayAlphaChange: (Float) -> Unit = {},
    onUnderlayAlphaChangeFinished: (() -> Unit)? = null,
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    val haptics = rememberFilionHaptics()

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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Text(
                    text = stringResource(R.string.canvas_background),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Pattern Toggle Button Group
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                ) {
                    val patterns = listOf(
                        CanvasBackgroundMode.PLAIN to stringResource(R.string.canvas_bg_plain),
                        CanvasBackgroundMode.DOTS to stringResource(R.string.canvas_bg_dots),
                        CanvasBackgroundMode.GRID to stringResource(R.string.canvas_bg_grid)
                    )

                    patterns.forEachIndexed { index, (mode, label) ->
                        val isSelected = currentMode == mode
                        ToggleButton(
                            checked = isSelected,
                            onCheckedChange = {
                                haptics.tap()
                                onModeChange(mode)
                            },
                            modifier = Modifier.weight(1f),
                            shapes = filionConnectedShapes(index, patterns.size),
                            colors = filionConnectedToggleColors(
                                uncheckedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                        ) {
                            Text(label, maxLines = 1, softWrap = false)
                        }
                    }
                }

                // Color Presets Row
                Text(
                    text = stringResource(R.string.canvas_bg_color),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CANVAS_BG_COLOR_PRESETS.forEach { option ->
                        val isSelected = if (option.isThemeDefault) {
                            currentColor == null
                        } else {
                            currentColor == option.color
                        }

                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable {
                                    haptics.tap()
                                    onColorChange(option.color)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            val dotColor = option.color ?: MaterialTheme.colorScheme.surface
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = if (dotColor.luminance() < 0.5f) Color.White else Color.Black,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Underlay Image Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = {
                            haptics.tap()
                            onPickUnderlayImage()
                        },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddPhotoAlternate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (underlayImage == null) {
                                stringResource(R.string.canvas_underlay_image)
                            } else {
                                stringResource(R.string.canvas_change_underlay_image)
                            }
                        )
                    }

                    if (underlayImage != null) {
                        OutlinedButton(
                            onClick = {
                                haptics.tap()
                                onRemoveUnderlayImage()
                            },
                            shapes = ButtonDefaults.shapes()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.canvas_remove_underlay_image),
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                if (underlayImage != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.canvas_underlay_opacity),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(
                                    R.string.canvas_zoom_percent,
                                    (underlayImage.alpha * 100f).roundToInt()
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        FilionSlider(
                            value = underlayImage.alpha.coerceIn(0.1f, 1f),
                            onValueChange = onUnderlayAlphaChange,
                            onValueChangeFinished = onUnderlayAlphaChangeFinished,
                            valueRange = 0.1f..1f,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
