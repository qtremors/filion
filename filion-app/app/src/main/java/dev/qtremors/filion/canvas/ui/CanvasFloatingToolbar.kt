package dev.qtremors.filion.canvas.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.qtremors.filion.R
import dev.qtremors.filion.canvas.model.CanvasTool
import dev.qtremors.filion.canvas.state.CanvasPanelType
import dev.qtremors.filion.settings.CanvasHapticsLevel
import dev.qtremors.filion.theme.FilionMotion
import dev.qtremors.filion.theme.LocalHapticsEnabled
import dev.qtremors.filion.theme.bounceClickable

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CanvasFloatingToolbar(
    currentTool: CanvasTool,
    onSelectTool: (CanvasTool) -> Unit,
    activeColor: Color,
    onOpenPanel: (CanvasPanelType) -> Unit,
    activePanel: CanvasPanelType,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    hapticsLevel: CanvasHapticsLevel,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val effectiveHaptics = if (LocalHapticsEnabled.current) hapticsLevel else CanvasHapticsLevel.OFF
    val morphSpring = FilionMotion.rememberSpring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    HorizontalFloatingToolbar(
        expanded = isExpanded,
        colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
            toolbarContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            toolbarContentColor = MaterialTheme.colorScheme.onSurface
        ),
        modifier = modifier,
        floatingActionButton = {
            FilledTonalIconButton(
                onClick = {
                    CanvasHaptics.performTap(haptic, effectiveHaptics)
                    onToggleExpand()
                },
                shapes = IconButtonDefaults.shapes(),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier.size(48.dp)
            ) {
                AnimatedContent(
                    targetState = isExpanded to currentTool,
                    transitionSpec = {
                        (fadeIn() + scaleIn(initialScale = 0.85f, animationSpec = morphSpring)) togetherWith
                            (fadeOut() + scaleOut(targetScale = 0.85f, animationSpec = morphSpring))
                    },
                    label = "toolbar_fab_morph"
                ) { (expanded, tool) ->
                    Icon(
                        imageVector = if (expanded) Icons.Default.KeyboardArrowDown else getToolIcon(tool),
                        contentDescription = stringResource(
                            if (expanded) R.string.canvas_collapse_toolbar else R.string.canvas_expand_toolbar
                        ),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    ) {
        ToolButton(
            icon = Icons.Default.PanTool,
            description = stringResource(R.string.canvas_tool_hand),
            isSelected = currentTool == CanvasTool.HAND,
            onClick = {
                CanvasHaptics.performTap(haptic, effectiveHaptics)
                onSelectTool(CanvasTool.HAND)
            }
        )

        ToolButton(
            icon = Icons.Default.Draw,
            description = stringResource(R.string.canvas_tool_pen),
            isSelected = currentTool == CanvasTool.PEN,
            onClick = {
                CanvasHaptics.performTap(haptic, effectiveHaptics)
                if (currentTool == CanvasTool.PEN) {
                    onOpenPanel(CanvasPanelType.WIDTH)
                } else {
                    onSelectTool(CanvasTool.PEN)
                }
            }
        )

        ToolButton(
            icon = Icons.Default.Highlight,
            description = stringResource(R.string.canvas_tool_highlighter),
            isSelected = currentTool == CanvasTool.HIGHLIGHTER,
            onClick = {
                CanvasHaptics.performTap(haptic, effectiveHaptics)
                if (currentTool == CanvasTool.HIGHLIGHTER) {
                    onOpenPanel(CanvasPanelType.WIDTH)
                } else {
                    onSelectTool(CanvasTool.HIGHLIGHTER)
                }
            }
        )

        ToolButton(
            icon = Icons.Default.CleaningServices,
            description = stringResource(R.string.canvas_tool_eraser),
            isSelected = currentTool == CanvasTool.ERASER,
            onClick = {
                CanvasHaptics.performTap(haptic, effectiveHaptics)
                if (currentTool == CanvasTool.ERASER) {
                    onOpenPanel(CanvasPanelType.ERASER)
                } else {
                    onSelectTool(CanvasTool.ERASER)
                }
            }
        )

        ToolButton(
            icon = Icons.Default.NorthEast,
            description = stringResource(R.string.canvas_tool_arrow),
            isSelected = currentTool == CanvasTool.ARROW,
            onClick = {
                CanvasHaptics.performTap(haptic, effectiveHaptics)
                if (currentTool == CanvasTool.ARROW) {
                    onOpenPanel(CanvasPanelType.ARROW)
                } else {
                    onSelectTool(CanvasTool.ARROW)
                }
            }
        )

        ToolButton(
            icon = Icons.Default.Category,
            description = stringResource(R.string.canvas_tool_shape),
            isSelected = currentTool == CanvasTool.SHAPE,
            onClick = {
                CanvasHaptics.performTap(haptic, effectiveHaptics)
                if (currentTool == CanvasTool.SHAPE) {
                    onOpenPanel(CanvasPanelType.SHAPE)
                } else {
                    onSelectTool(CanvasTool.SHAPE)
                }
            }
        )

        ToolButton(
            icon = Icons.Default.TextFields,
            description = stringResource(R.string.canvas_tool_text),
            isSelected = currentTool == CanvasTool.TEXT,
            onClick = {
                CanvasHaptics.performTap(haptic, effectiveHaptics)
                onSelectTool(CanvasTool.TEXT)
            }
        )

        ToolButton(
            icon = Icons.Default.Colorize,
            description = stringResource(R.string.canvas_tool_eyedropper),
            isSelected = currentTool == CanvasTool.EYEDROPPER,
            onClick = {
                CanvasHaptics.performTap(haptic, effectiveHaptics)
                onSelectTool(CanvasTool.EYEDROPPER)
            }
        )

        // Active color swatch button
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .bounceClickable {
                    CanvasHaptics.performTap(haptic, effectiveHaptics)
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
                    .size(28.dp)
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ToolButton(
    icon: ImageVector,
    description: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val scaleSpring = FilionMotion.rememberSpring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium
    )
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.08f else 1.0f,
        animationSpec = scaleSpring,
        label = "tool_scale"
    )

    IconToggleButton(
        checked = isSelected,
        onCheckedChange = { onClick() },
        shapes = IconButtonDefaults.toggleableShapes(),
        colors = IconButtonDefaults.iconToggleButtonColors(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer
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
    CanvasTool.PEN -> Icons.Default.Draw
    CanvasTool.HIGHLIGHTER -> Icons.Default.Highlight
    CanvasTool.ERASER -> Icons.Default.CleaningServices
    CanvasTool.ARROW -> Icons.Default.NorthEast
    CanvasTool.SHAPE -> Icons.Default.Category
    CanvasTool.TEXT -> Icons.Default.TextFields
    CanvasTool.EYEDROPPER -> Icons.Default.Colorize
}
