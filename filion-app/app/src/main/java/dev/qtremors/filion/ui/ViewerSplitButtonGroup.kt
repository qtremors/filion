@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.qtremors.filion.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class ViewerToolbarAction(
    val icon: ImageVector,
    val contentDescription: String,
    val checked: Boolean = false,
    val tint: Color? = null,
    val containerColor: Color? = null,
    val onClick: () -> Unit
)

/**
 * Material 3 Expressive connected toggle button group with press-morphing shapes for viewer actions.
 */
@Composable
fun ViewerSplitButtonGroup(
    actions: List<ViewerToolbarAction>,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    height: Dp = 52.dp,
    minWidth: Dp = 52.dp,
    iconSize: Dp = 24.dp,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
    ) {
        actions.forEachIndexed { index, action ->
            val shapes = when {
                actions.size == 1 && trailingContent == null -> ToggleButtonDefaults.shapesFor(height)
                index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                index == actions.lastIndex && trailingContent == null -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
            }
            val isActive = action.checked || action.containerColor != null
            val activeContainer = action.containerColor ?: MaterialTheme.colorScheme.primaryContainer
            val activeContent = action.tint ?: MaterialTheme.colorScheme.onPrimaryContainer
            ToggleButton(
                checked = isActive,
                onCheckedChange = { action.onClick() },
                shapes = shapes,
                colors = ToggleButtonDefaults.colors(
                    containerColor = containerColor,
                    contentColor = contentColor,
                    checkedContainerColor = activeContainer,
                    checkedContentColor = activeContent
                ),
                border = if (isActive) null else BorderStroke(1.dp, borderColor),
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier
                    .height(height)
                    .widthIn(min = minWidth)
            ) {
                Icon(
                    imageVector = action.icon,
                    contentDescription = action.contentDescription,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        if (trailingContent != null) {
            Box(modifier = Modifier.height(height).widthIn(min = minWidth)) {
                trailingContent()
            }
        }
    }
}
