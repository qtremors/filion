@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class
)

package dev.qtremors.filion.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.ToggleButtonColors
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Shared top app bar colors matching [FilionScreenScaffold]'s surfaceContainer page
 * at rest and elevating cleanly to surfaceContainerHigh when scrolled.
 */
@Composable
fun filionTopAppBarColors(): TopAppBarColors = TopAppBarDefaults.topAppBarColors(
    containerColor = MaterialTheme.colorScheme.surfaceContainer,
    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
    titleContentColor = MaterialTheme.colorScheme.onSurface,
    actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant
)

/**
 * Shared segmented list item colors keeping all rows calm and uniform on surfaceBright
 * (including checked switch rows, so the switch itself communicates toggle state).
 */
@Composable
fun filionSegmentedColors(): ListItemColors = ListItemDefaults.segmentedColors(
    containerColor = MaterialTheme.colorScheme.surfaceBright,
    selectedContainerColor = MaterialTheme.colorScheme.surfaceBright,
    contentColor = MaterialTheme.colorScheme.onSurface,
    selectedContentColor = MaterialTheme.colorScheme.onSurface,
    supportingContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    selectedSupportingContentColor = MaterialTheme.colorScheme.onSurfaceVariant
)

/**
 * Material 3 Expressive connected button group shapes for [index] inside a [count]-item group.
 */
@Composable
fun filionConnectedShapes(index: Int, count: Int): ToggleButtonShapes = when {
    count <= 1 -> ToggleButtonDefaults.shapesFor(ToggleButtonDefaults.MinHeight)
    index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
    index == count - 1 -> ButtonGroupDefaults.connectedTrailingButtonShapes()
    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
}

/**
 * Material 3 Expressive connected toggle button colors with high-contrast tonal surfaces
 * so unchecked segments stay clearly legible across Light, Dark, and pure-black OLED themes.
 */
@Composable
fun filionConnectedToggleColors(
    secondary: Boolean = false,
    uncheckedContainerColor: Color = MaterialTheme.colorScheme.surfaceBright
): ToggleButtonColors = ToggleButtonDefaults.colors(
    containerColor = uncheckedContainerColor,
    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    checkedContainerColor = if (secondary) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    },
    checkedContentColor = if (secondary) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }
)

/**
 * Shape for a button inside a connected icon-button group (pill outer ends, 8 dp shared inner edges).
 */
fun filionConnectedGroupItemShape(index: Int, count: Int): Shape = when {
    count <= 1 -> CircleShape
    index == 0 -> RoundedCornerShape(
        topStart = CornerSize(50),
        bottomStart = CornerSize(50),
        topEnd = CornerSize(8.dp),
        bottomEnd = CornerSize(8.dp)
    )
    index == count - 1 -> RoundedCornerShape(
        topStart = CornerSize(8.dp),
        bottomStart = CornerSize(8.dp),
        topEnd = CornerSize(50),
        bottomEnd = CornerSize(50)
    )
    else -> RoundedCornerShape(8.dp)
}

/**
 * Sculpted Material 3 Expressive circular tonal icon button for top bars, search controls,
 * and compact header actions.
 */
@Composable
fun FilionTonalIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    highlighted: Boolean = false,
    shape: Shape? = null,
    containerColor: Color = if (highlighted) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    },
    contentColor: Color = if (highlighted) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    },
    content: @Composable () -> Unit
) {
    FilledTonalIconButton(
        onClick = onClick,
        enabled = enabled,
        shapes = if (shape != null) {
            IconButtonDefaults.shapes(shape = shape)
        } else {
            IconButtonDefaults.shapes()
        },
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        modifier = modifier,
        content = content
    )
}

@Composable
fun FilionScreenScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    Scaffold(
        modifier = modifier,
        topBar = topBar,
        bottomBar = bottomBar,
        snackbarHost = snackbarHost,
        floatingActionButton = floatingActionButton,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { paddingValues ->
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer
        ) {
            content(paddingValues)
        }
    }
}
