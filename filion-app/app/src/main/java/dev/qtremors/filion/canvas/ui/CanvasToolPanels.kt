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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChangeHistory
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import dev.qtremors.filion.ui.filionConnectedShapes
import dev.qtremors.filion.ui.filionConnectedToggleColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.qtremors.filion.R
import dev.qtremors.filion.canvas.model.CanvasFontStyle
import dev.qtremors.filion.canvas.model.CanvasShapeType
import dev.qtremors.filion.canvas.model.CanvasTextItem
import dev.qtremors.filion.canvas.model.PenStyle
import dev.qtremors.filion.theme.FieldShape
import dev.qtremors.filion.ui.ExpressiveSwitch
import dev.qtremors.filion.ui.FilionSlider

@Composable
private fun CanvasSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    onValueChangeFinished: (() -> Unit)? = null
) {
    FilionSlider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        modifier = modifier,
        onValueChangeFinished = onValueChangeFinished
    )
}

@Composable
fun CanvasWidthPanel(
    strokeWidth: Float,
    onStrokeWidthChange: (Float) -> Unit,
    penStyle: PenStyle,
    onPenStyleChange: (PenStyle) -> Unit,
    activeColor: Color,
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.canvas_stroke_width),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    // Visual stroke width preview dot
                    Box(
                        modifier = Modifier.size(36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(strokeWidth.dp.coerceIn(2.dp, 34.dp))
                                .clip(CircleShape)
                                .background(activeColor)
                        )
                    }
                }

                CanvasSlider(
                    value = strokeWidth,
                    onValueChange = onStrokeWidthChange,
                    valueRange = 1f..50f,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                ) {
                    val presets = listOf(
                        2f to stringResource(R.string.canvas_preset_fine),
                        6f to stringResource(R.string.canvas_preset_regular),
                        14f to stringResource(R.string.canvas_preset_medium),
                        28f to stringResource(R.string.canvas_preset_bold)
                    )
                    presets.forEachIndexed { index, (width, label) ->
                        val selected = kotlin.math.abs(strokeWidth - width) < 1.5f
                        ToggleButton(
                            checked = selected,
                            onCheckedChange = { onStrokeWidthChange(width) },
                            shapes = filionConnectedShapes(index, presets.size),
                            colors = filionConnectedToggleColors(
                                uncheckedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width.dp.coerceIn(4.dp, 14.dp))
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(label, maxLines = 1, softWrap = false)
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.canvas_pen_style),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                    ) {
                        val styles = PenStyle.entries
                        styles.forEachIndexed { index, style ->
                            val (styleIcon, styleLabel) = when (style) {
                                PenStyle.NORMAL -> Icons.Default.Draw to stringResource(R.string.canvas_style_normal)
                                PenStyle.SMOOTH -> Icons.Default.Gesture to stringResource(R.string.canvas_style_smooth)
                                PenStyle.ROUGH -> Icons.Default.Grain to stringResource(R.string.canvas_style_rough)
                            }
                            ToggleButton(
                                checked = penStyle == style,
                                onCheckedChange = { onPenStyleChange(style) },
                                shapes = filionConnectedShapes(index, styles.size),
                                colors = filionConnectedToggleColors(
                                    secondary = true,
                                    uncheckedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                            ) {
                                Icon(
                                    imageVector = styleIcon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(styleLabel, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CanvasEraserPanel(
    eraserRadius: Float,
    onEraserRadiusChange: (Float) -> Unit,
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.canvas_eraser_size),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box(
                        modifier = Modifier.size(40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val previewDiameter = (eraserRadius * 0.6f).dp.coerceIn(10.dp, 38.dp)
                        Box(
                            modifier = Modifier
                                .size(previewDiameter)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                                .border(
                                    width = 1.5.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = CircleShape
                                )
                        )
                    }
                }

                CanvasSlider(
                    value = eraserRadius,
                    onValueChange = onEraserRadiusChange,
                    valueRange = 12f..64f,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                ) {
                    val presets = listOf(
                        16f to stringResource(R.string.canvas_eraser_small),
                        28f to stringResource(R.string.canvas_eraser_medium),
                        48f to stringResource(R.string.canvas_eraser_large)
                    )
                    presets.forEachIndexed { index, (radius, label) ->
                        val selected = kotlin.math.abs(eraserRadius - radius) < 3f
                        ToggleButton(
                            checked = selected,
                            onCheckedChange = { onEraserRadiusChange(radius) },
                            shapes = filionConnectedShapes(index, presets.size),
                            colors = filionConnectedToggleColors(
                                uncheckedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                        ) {
                            Text(label, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CanvasShapePanel(
    shapeType: CanvasShapeType,
    onShapeTypeChange: (CanvasShapeType) -> Unit,
    isFilled: Boolean,
    onFilledChange: (Boolean) -> Unit,
    shapeStrokeWidth: Float,
    onShapeStrokeWidthChange: (Float) -> Unit,
    activeColor: Color,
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.canvas_tool_shape),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box(
                        modifier = Modifier.size(36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(shapeStrokeWidth.dp.coerceIn(2.dp, 34.dp))
                                .clip(CircleShape)
                                .background(activeColor)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                ) {
                    val shapes = CanvasShapeType.entries
                    shapes.forEachIndexed { index, shape ->
                        val (icon, label) = when (shape) {
                            CanvasShapeType.LINE -> Icons.Default.HorizontalRule to stringResource(R.string.canvas_shape_line)
                            CanvasShapeType.RECTANGLE -> Icons.Default.CropSquare to stringResource(R.string.canvas_shape_rectangle)
                            CanvasShapeType.CIRCLE -> Icons.Default.Circle to stringResource(R.string.canvas_shape_circle)
                            CanvasShapeType.TRIANGLE -> Icons.Default.ChangeHistory to stringResource(R.string.canvas_shape_triangle)
                        }
                        ToggleButton(
                            checked = shapeType == shape,
                            onCheckedChange = { onShapeTypeChange(shape) },
                            shapes = filionConnectedShapes(index, shapes.size),
                            colors = filionConnectedToggleColors(
                                uncheckedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(label, maxLines = 1, softWrap = false)
                        }
                    }
                }

                CanvasSlider(
                    value = shapeStrokeWidth,
                    onValueChange = onShapeStrokeWidthChange,
                    valueRange = 1f..40f,
                    modifier = Modifier.fillMaxWidth()
                )

                if (shapeType != CanvasShapeType.LINE) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Switch) { onFilledChange(!isFilled) }
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.canvas_shape_fill),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        ExpressiveSwitch(
                            checked = isFilled,
                            onCheckedChange = null
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CanvasArrowPanel(
    arrowWidth: Float,
    onArrowWidthChange: (Float) -> Unit,
    activeColor: Color,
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.canvas_arrow_width),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box(
                        modifier = Modifier.size(36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(arrowWidth.dp.coerceIn(2.dp, 34.dp))
                                .clip(CircleShape)
                                .background(activeColor)
                        )
                    }
                }

                CanvasSlider(
                    value = arrowWidth,
                    onValueChange = onArrowWidthChange,
                    valueRange = 1f..40f,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CanvasTextInputDialog(
    initialText: String = "",
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf(initialText) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        icon = {
            Icon(
                imageVector = Icons.Default.TextFields,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                if (initialText.isBlank()) {
                    stringResource(R.string.canvas_text_add)
                } else {
                    stringResource(R.string.canvas_text_edit)
                }
            )
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text(stringResource(R.string.canvas_text_hint)) },
                shape = FieldShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                singleLine = false,
                maxLines = 4
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    if (text.isNotBlank()) {
                        onConfirm(text.trim())
                    }
                },
                enabled = text.isNotBlank(),
                shapes = ButtonDefaults.shapes()
            ) {
                Text(stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shapes = ButtonDefaults.shapes()
            ) {
                Text(stringResource(R.string.canvas_cancel))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CanvasTextOptionsPanel(
    selectedItem: CanvasTextItem,
    onFontSizeChange: (Float) -> Unit,
    onFontStyleChange: (CanvasFontStyle) -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit,
    visible: Boolean,
    modifier: Modifier = Modifier,
    onFontSizeChangeFinished: (() -> Unit)? = null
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
                        text = stringResource(R.string.canvas_text_size),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Live dynamic "A" character preview
                        Box(
                            modifier = Modifier.size(36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "A",
                                fontSize = (selectedItem.fontSizeSp * 0.7f).coerceIn(12f, 32f).sp,
                                color = selectedItem.color,
                                fontFamily = when (selectedItem.fontStyle) {
                                    CanvasFontStyle.SANS -> FontFamily.SansSerif
                                    CanvasFontStyle.CURSIVE -> FontFamily.Cursive
                                    CanvasFontStyle.SERIF -> FontFamily.Serif
                                    CanvasFontStyle.MONOSPACE -> FontFamily.Monospace
                                }
                            )
                        }

                        TextButton(
                            onClick = onEdit,
                            shapes = ButtonDefaults.shapes()
                        ) {
                            Text(stringResource(R.string.canvas_text_edit))
                        }
                        IconButton(
                            onClick = onDelete,
                            shapes = IconButtonDefaults.shapes()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.canvas_text_delete),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                CanvasSlider(
                    value = selectedItem.fontSizeSp,
                    onValueChange = onFontSizeChange,
                    onValueChangeFinished = onFontSizeChangeFinished,
                    valueRange = 12f..72f,
                    modifier = Modifier.fillMaxWidth()
                )

                // Font style selection chips
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.canvas_font_style),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                    ) {
                        val fontOptions = listOf(
                            CanvasFontStyle.SANS to stringResource(R.string.canvas_font_sans),
                            CanvasFontStyle.CURSIVE to stringResource(R.string.canvas_font_cursive),
                            CanvasFontStyle.SERIF to stringResource(R.string.canvas_font_serif),
                            CanvasFontStyle.MONOSPACE to stringResource(R.string.canvas_font_mono)
                        )
                        fontOptions.forEachIndexed { index, (style, label) ->
                            ToggleButton(
                                checked = selectedItem.fontStyle == style,
                                onCheckedChange = { onFontStyleChange(style) },
                                shapes = filionConnectedShapes(index, fontOptions.size),
                                colors = filionConnectedToggleColors(
                                    uncheckedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Text(label, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }
    }
}
