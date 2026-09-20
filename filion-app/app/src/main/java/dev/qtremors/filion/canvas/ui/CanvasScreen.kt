package dev.qtremors.filion.canvas.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.qtremors.filion.R
import dev.qtremors.filion.canvas.model.CanvasBackgroundMode
import dev.qtremors.filion.canvas.model.CanvasTool
import dev.qtremors.filion.canvas.state.CanvasPanelType
import dev.qtremors.filion.canvas.state.CanvasState
import dev.qtremors.filion.theme.bounceClickable
import dev.qtremors.filion.ui.FilionScreenScaffold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CanvasScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val initialColor = if (isDark) Color(0xFFE2E2E6) else Color(0xFF1A1C1E)
    val state = remember { CanvasState(initialColor = initialColor) }
    val haptic = LocalHapticFeedback.current

    var pendingTextPosition by remember { mutableStateOf<Offset?>(null) }

    val surfaceColor = MaterialTheme.colorScheme.surface
    val patternColor = if (isDark) {
        Color.White.copy(alpha = 0.22f)
    } else {
        Color.Black.copy(alpha = 0.18f)
    }

    BackHandler {
        when {
            state.showCropExport -> state.showCropExport = false
            state.activePanel != CanvasPanelType.NONE -> state.closePanels()
            state.selectedTextId != null -> state.selectedTextId = null
            else -> onNavigateBack()
        }
    }

    FilionScreenScaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.canvas_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.canvas_description),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.bounceClickable(onClick = onNavigateBack)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                actions = {
                    // Undo
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            state.undo()
                        },
                        enabled = state.canUndo
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = stringResource(R.string.canvas_undo),
                            tint = if (state.canUndo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        )
                    }

                    // Redo
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            state.redo()
                        },
                        enabled = state.canRedo
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Redo,
                            contentDescription = stringResource(R.string.canvas_redo),
                            tint = if (state.canRedo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        )
                    }

                    // Background Mode Switcher
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            state.backgroundMode = when (state.backgroundMode) {
                                CanvasBackgroundMode.PLAIN -> CanvasBackgroundMode.DOTS
                                CanvasBackgroundMode.DOTS -> CanvasBackgroundMode.GRID
                                CanvasBackgroundMode.GRID -> CanvasBackgroundMode.TRANSPARENT
                                CanvasBackgroundMode.TRANSPARENT -> CanvasBackgroundMode.PLAIN
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.GridOn,
                            contentDescription = stringResource(R.string.canvas_background)
                        )
                    }

                    // Clear Canvas
                    IconButton(
                        onClick = {
                            if (state.strokes.isNotEmpty() || state.textItems.isNotEmpty()) {
                                state.showClearDialog = true
                            }
                        },
                        enabled = state.strokes.isNotEmpty() || state.textItems.isNotEmpty()
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = stringResource(R.string.canvas_clear),
                            tint = if (state.strokes.isNotEmpty() || state.textItems.isNotEmpty()) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                            }
                        )
                    }

                    // Export / Share
                    IconButton(
                        onClick = {
                            state.closePanels()
                            state.showCropExport = true
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.IosShare,
                            contentDescription = stringResource(R.string.canvas_export),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Viewport
            CanvasViewport(
                state = state,
                surfaceColor = surfaceColor,
                patternColor = patternColor,
                onTapEmptyForText = { worldPoint ->
                    pendingTextPosition = worldPoint
                    state.showAddTextDialog = true
                }
            )

            // Reset Zoom Floating Button
            AnimatedVisibility(
                visible = state.zoomScale != 1f || state.panOffset != Offset.Zero,
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(16.dp)
            ) {
                FilledTonalButton(
                    onClick = { state.resetZoomAndPan() },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.canvas_reset_zoom),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            // Floating Panels and Toolbar container
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Secondary tool panels
                CanvasWidthPanel(
                    strokeWidth = state.strokeWidth,
                    onStrokeWidthChange = { state.strokeWidth = it },
                    penStyle = state.penStyle,
                    onPenStyleChange = { state.penStyle = it },
                    activeColor = state.activeColor,
                    visible = state.activePanel == CanvasPanelType.WIDTH
                )

                CanvasColorPicker(
                    selectedColor = state.activeColor,
                    onColorSelected = { state.activeColor = it },
                    visible = state.activePanel == CanvasPanelType.COLOR
                )

                CanvasShapePanel(
                    shapeType = state.shapeType,
                    onShapeTypeChange = { state.shapeType = it },
                    isFilled = state.shapeFilled,
                    onFilledChange = { state.shapeFilled = it },
                    visible = state.activePanel == CanvasPanelType.SHAPE
                )

                val selectedText = state.textItems.find { it.id == state.selectedTextId }
                if (selectedText != null) {
                    CanvasTextOptionsPanel(
                        selectedItem = selectedText,
                        onFontSizeChange = { newSize ->
                            state.updateText(selectedText.copy(fontSizeSp = newSize))
                        },
                        onDelete = {
                            state.removeText(selectedText.id)
                        },
                        onEdit = {
                            state.editingTextItem = selectedText
                        },
                        visible = state.activeTool == CanvasTool.TEXT
                    )
                }

                // Primary Bottom Floating Toolbar
                CanvasFloatingToolbar(
                    currentTool = state.activeTool,
                    onSelectTool = { tool ->
                        state.activeTool = tool
                        state.closePanels()
                    },
                    activeColor = state.activeColor,
                    onOpenPanel = { panel ->
                        state.togglePanel(panel)
                    },
                    activePanel = state.activePanel
                )
            }

            // Clear Canvas confirmation dialog
            if (state.showClearDialog) {
                AlertDialog(
                    onDismissRequest = { state.showClearDialog = false },
                    title = { Text(stringResource(R.string.canvas_clear_confirm_title)) },
                    text = { Text(stringResource(R.string.canvas_clear_confirm_message)) },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                state.clearCanvas()
                                state.showClearDialog = false
                            }
                        ) {
                            Text(
                                stringResource(R.string.canvas_clear_confirm_action),
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { state.showClearDialog = false }) {
                            Text(stringResource(R.string.canvas_cancel))
                        }
                    }
                )
            }

            // Add Text Dialog
            if (state.showAddTextDialog) {
                val pos = pendingTextPosition ?: Offset(100f, 200f)
                CanvasTextInputDialog(
                    initialText = "",
                    onConfirm = { text ->
                        state.addText(text, pos)
                        state.showAddTextDialog = false
                        pendingTextPosition = null
                    },
                    onDismiss = {
                        state.showAddTextDialog = false
                        pendingTextPosition = null
                    }
                )
            }

            // Edit Text Dialog
            val editingItem = state.editingTextItem
            if (editingItem != null) {
                CanvasTextInputDialog(
                    initialText = editingItem.text,
                    onConfirm = { text ->
                        state.updateText(editingItem.copy(text = text))
                        state.editingTextItem = null
                    },
                    onDismiss = {
                        state.editingTextItem = null
                    }
                )
            }

            // Crop & Export Overlay
            if (state.showCropExport) {
                CanvasCropOverlay(
                    strokes = state.strokes,
                    textItems = state.textItems,
                    backgroundMode = state.backgroundMode,
                    isDarkTheme = isDark,
                    onDismiss = { state.showCropExport = false }
                )
            }
        }
    }
}
