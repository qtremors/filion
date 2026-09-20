package dev.qtremors.filion.canvas.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.filled.AutoFixNormal
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.qtremors.filion.R
import dev.qtremors.filion.canvas.model.CanvasTool
import dev.qtremors.filion.canvas.state.CanvasPanelType
import dev.qtremors.filion.theme.bounceClickable

@Composable
fun CanvasFloatingToolbar(
    currentTool: CanvasTool,
    onSelectTool: (CanvasTool) -> Unit,
    activeColor: Color,
    onOpenPanel: (CanvasPanelType) -> Unit,
    activePanel: CanvasPanelType,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current

    Surface(
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 6.dp,
        shadowElevation = 10.dp,
        modifier = modifier.animateContentSize(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    ) {
        if (!isExpanded) {
            // Collapsed compact pill
            Row(
                modifier = Modifier
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleExpand()
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Active tool icon
                val icon = getToolIcon(currentTool)
                val description = stringResource(getToolDescription(currentTool))
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleExpand()
                    },
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = description,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Active color indicator dot
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(activeColor)
                        .border(
                            width = 1.dp,
                            color = if (activeColor == Color.White) Color.LightGray else Color.Transparent,
                            shape = CircleShape
                        )
                )

                // Expand button
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleExpand()
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowUp,
                        contentDescription = stringResource(R.string.canvas_expand_toolbar),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        } else {
            // Expanded full toolbar
            Row(
                modifier = Modifier
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Collapse button
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleExpand()
                    },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.canvas_collapse_toolbar),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }

                // Hand (Pan/Zoom)
                ToolButton(
                    icon = Icons.Default.PanTool,
                    description = stringResource(R.string.canvas_tool_hand),
                    isSelected = currentTool == CanvasTool.HAND,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectTool(CanvasTool.HAND)
                    }
                )

                // Pen
                ToolButton(
                    icon = Icons.Default.Create,
                    description = stringResource(R.string.canvas_tool_pen),
                    isSelected = currentTool == CanvasTool.PEN,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (currentTool == CanvasTool.PEN) {
                            onOpenPanel(CanvasPanelType.WIDTH)
                        } else {
                            onSelectTool(CanvasTool.PEN)
                        }
                    }
                )

                // Highlighter
                ToolButton(
                    icon = Icons.Default.Highlight,
                    description = stringResource(R.string.canvas_tool_highlighter),
                    isSelected = currentTool == CanvasTool.HIGHLIGHTER,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (currentTool == CanvasTool.HIGHLIGHTER) {
                            onOpenPanel(CanvasPanelType.WIDTH)
                        } else {
                            onSelectTool(CanvasTool.HIGHLIGHTER)
                        }
                    }
                )

                // Eraser
                ToolButton(
                    icon = Icons.Default.AutoFixNormal,
                    description = stringResource(R.string.canvas_tool_eraser),
                    isSelected = currentTool == CanvasTool.ERASER,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectTool(CanvasTool.ERASER)
                    }
                )

                // Arrow
                ToolButton(
                    icon = Icons.AutoMirrored.Filled.TrendingFlat,
                    description = stringResource(R.string.canvas_tool_arrow),
                    isSelected = currentTool == CanvasTool.ARROW,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (currentTool == CanvasTool.ARROW) {
                            onOpenPanel(CanvasPanelType.WIDTH)
                        } else {
                            onSelectTool(CanvasTool.ARROW)
                        }
                    }
                )

                // Shape
                ToolButton(
                    icon = Icons.Default.Category,
                    description = stringResource(R.string.canvas_tool_shape),
                    isSelected = currentTool == CanvasTool.SHAPE,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (currentTool == CanvasTool.SHAPE) {
                            onOpenPanel(CanvasPanelType.SHAPE)
                        } else {
                            onSelectTool(CanvasTool.SHAPE)
                        }
                    }
                )

                // Text
                ToolButton(
                    icon = Icons.Default.TextFields,
                    description = stringResource(R.string.canvas_tool_text),
                    isSelected = currentTool == CanvasTool.TEXT,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectTool(CanvasTool.TEXT)
                    }
                )

                // Color indicator button
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .bounceClickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenPanel(CanvasPanelType.COLOR)
                        }
                        .padding(6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val isColorOpen = activePanel == CanvasPanelType.COLOR
                    val borderColor = if (isColorOpen) {
                        MaterialTheme.colorScheme.primary
                    } else if (activeColor == Color.White) {
                        Color.LightGray
                    } else {
                        Color.Transparent
                    }

                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(activeColor)
                            .border(
                                width = if (isColorOpen) 2.5.dp else 1.dp,
                                color = borderColor,
                                shape = CircleShape
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolButton(
    icon: ImageVector,
    description: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.1f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tool_scale"
    )

    IconButton(
        onClick = onClick,
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
            contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
        ),
        modifier = Modifier
            .size(42.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            modifier = Modifier.size(22.dp)
        )
    }
}

private fun getToolIcon(tool: CanvasTool): ImageVector = when (tool) {
    CanvasTool.HAND -> Icons.Default.PanTool
    CanvasTool.PEN -> Icons.Default.Create
    CanvasTool.HIGHLIGHTER -> Icons.Default.Highlight
    CanvasTool.ERASER -> Icons.Default.AutoFixNormal
    CanvasTool.ARROW -> Icons.AutoMirrored.Filled.TrendingFlat
    CanvasTool.SHAPE -> Icons.Default.Category
    CanvasTool.TEXT -> Icons.Default.TextFields
}

private fun getToolDescription(tool: CanvasTool): Int = when (tool) {
    CanvasTool.HAND -> R.string.canvas_tool_hand
    CanvasTool.PEN -> R.string.canvas_tool_pen
    CanvasTool.HIGHLIGHTER -> R.string.canvas_tool_highlighter
    CanvasTool.ERASER -> R.string.canvas_tool_eraser
    CanvasTool.ARROW -> R.string.canvas_tool_arrow
    CanvasTool.SHAPE -> R.string.canvas_tool_shape
    CanvasTool.TEXT -> R.string.canvas_tool_text
}
