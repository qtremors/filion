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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.qtremors.filion.R
import dev.qtremors.filion.canvas.model.CanvasBackgroundMode
import dev.qtremors.filion.canvas.model.CanvasTool
import dev.qtremors.filion.canvas.state.CanvasPanelType
import dev.qtremors.filion.canvas.state.CanvasState
import dev.qtremors.filion.ui.FilionScreenScaffold

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import dev.qtremors.filion.canvas.drawing.CanvasProjectHelper
import dev.qtremors.filion.canvas.model.CanvasUnderlayImage
import dev.qtremors.filion.canvas.persistence.CanvasPersistence
import dev.qtremors.filion.ui.showFilionToast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CanvasScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = isSystemInDarkTheme()
    val initialColor = if (isDark) Color(0xFFEDEDF0) else Color(0xFF1E293B)
    val state = remember { CanvasState(initialColor = initialColor) }

    var pendingTextPosition by remember { mutableStateOf<Offset?>(null) }

    // Auto-restore persisted state on launch
    LaunchedEffect(Unit) {
        val snapshot = CanvasPersistence.load(context)
        if (snapshot != null) {
            state.loadSnapshot(snapshot)
        }
    }

    // Connect auto-save listener
    DisposableEffect(state) {
        state.onChangeListener = {
            CanvasPersistence.saveDebounced(
                context = context,
                scope = scope,
                strokes = state.strokes,
                textItems = state.textItems,
                backgroundMode = state.backgroundMode,
                customBackgroundColor = state.customBackgroundColor,
                isToneInverted = state.isToneInverted,
                underlayImage = state.underlayImage
            )
        }
        onDispose {
            state.onChangeListener = null
        }
    }

    // Photo picker launcher for image underlay
    val underlayPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bitmap = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                            BitmapFactory.decodeStream(stream, null, options)
                            context.contentResolver.openInputStream(uri)?.use { secondStream ->
                                val sampleSize = maxOf(1, maxOf(options.outWidth, options.outHeight) / 2048)
                                val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                                BitmapFactory.decodeStream(secondStream, null, decodeOptions)
                            }
                        }
                    }.getOrNull()
                }
                if (bitmap != null) {
                    state.setUnderlay(CanvasUnderlayImage(bitmap = bitmap, uriString = uri.toString()))
                }
            }
        }
    }

    // Project file export launcher (.filioncanvas)
    val projectExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = CanvasProjectHelper.exportProject(
                    context = context,
                    outputUri = uri,
                    strokes = state.strokes,
                    textItems = state.textItems,
                    backgroundMode = state.backgroundMode,
                    customBackgroundColor = state.customBackgroundColor,
                    isToneInverted = state.isToneInverted,
                    underlayImage = state.underlayImage
                )
                if (result.isSuccess) {
                    context.showFilionToast(context.getString(R.string.canvas_project_exported))
                } else {
                    context.showFilionToast(result.exceptionOrNull()?.message ?: "Export failed")
                }
            }
        }
    }

    // Project file import launcher
    val projectImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = CanvasProjectHelper.importProject(context, uri)
                if (result.isSuccess) {
                    val snapshot = result.getOrNull()
                    if (snapshot != null) {
                        state.loadSnapshot(snapshot)
                        context.showFilionToast(context.getString(R.string.canvas_project_imported))
                    }
                } else {
                    context.showFilionToast(result.exceptionOrNull()?.message ?: "Import failed")
                }
            }
        }
    }

    val effectivelyDark = if (state.isToneInverted) !isDark else isDark
    val surfaceColor = if (effectivelyDark) Color(0xFF121214) else Color(0xFFFAFAFA)
    val patternColor = if (effectivelyDark) {
        Color.White.copy(alpha = 0.22f)
    } else {
        Color.Black.copy(alpha = 0.18f)
    }

    BackHandler {
        when {
            state.showCropExport -> state.showCropExport = false
            state.isTopMenuOpen -> state.isTopMenuOpen = false
            state.activePanel != CanvasPanelType.NONE -> state.closePanels()
            state.selectedTextId != null -> state.selectedTextId = null
            else -> onNavigateBack()
        }
    }

    FilionScreenScaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {}
    ) { _ ->
        Box(
            modifier = Modifier.fillMaxSize()
        ) {
            // Edge-to-edge drawing viewport
            CanvasViewport(
                state = state,
                surfaceColor = surfaceColor,
                patternColor = patternColor,
                onTapEmptyForText = { worldPoint ->
                    pendingTextPosition = worldPoint
                    state.showAddTextDialog = true
                }
            )

            // Progressive soft edge gradient overlays behind floating chrome
            ProgressiveEdgeOverlay(
                direction = EdgeDirection.TOP,
                modifier = Modifier.align(Alignment.TopCenter)
            )
            ProgressiveEdgeOverlay(
                direction = EdgeDirection.BOTTOM,
                modifier = Modifier.align(Alignment.BottomCenter)
            )

            // Top Floating Toolbar overlay
            CanvasTopToolbar(
                onNavigateBack = onNavigateBack,
                canUndo = state.canUndo,
                onUndo = { state.undo() },
                canRedo = state.canRedo,
                onRedo = { state.redo() },
                onToggleBackgroundPanel = {
                    state.togglePanel(CanvasPanelType.BACKGROUND)
                },
                canClear = state.strokes.isNotEmpty() || state.textItems.isNotEmpty() || state.underlayImage != null,
                onClear = {
                    state.showClearDialog = true
                },
                onExport = {
                    state.closePanels()
                    state.showCropExport = true
                },
                onExportProject = {
                    state.closePanels()
                    val timestamp = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US).format(java.util.Date())
                    projectExportLauncher.launch("canvas_$timestamp.filioncanvas")
                },
                onImportProject = {
                    state.closePanels()
                    projectImportLauncher.launch(arrayOf("application/octet-stream", "*/*"))
                },
                onInvertTones = {
                    state.invertTones()
                },
                isMenuOpen = state.isTopMenuOpen,
                onToggleMenu = {
                    state.isTopMenuOpen = !state.isTopMenuOpen
                },
                modifier = Modifier.align(Alignment.TopCenter)
            )

            // Reset Zoom Floating Button
            AnimatedVisibility(
                visible = state.zoomScale != 1f || state.panOffset != Offset.Zero,
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(top = 64.dp, start = 16.dp)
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

            // Floating Panels and Bottom Toolbar container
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
                    shapeStrokeWidth = state.shapeStrokeWidth,
                    onShapeStrokeWidthChange = { state.shapeStrokeWidth = it },
                    activeColor = state.activeColor,
                    visible = state.activePanel == CanvasPanelType.SHAPE
                )

                CanvasArrowPanel(
                    arrowWidth = state.arrowWidth,
                    onArrowWidthChange = { state.arrowWidth = it },
                    activeColor = state.activeColor,
                    visible = state.activePanel == CanvasPanelType.ARROW
                )

                val selectedText = state.textItems.find { it.id == state.selectedTextId }
                if (selectedText != null) {
                    CanvasTextOptionsPanel(
                        selectedItem = selectedText,
                        onFontSizeChange = { newSize ->
                            state.updateText(selectedText.copy(fontSizeSp = newSize))
                        },
                        onFontStyleChange = { newStyle ->
                            state.updateText(selectedText.copy(fontStyle = newStyle))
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

                CanvasBackgroundPanel(
                    currentMode = state.backgroundMode,
                    onModeChange = { state.setBgMode(it) },
                    currentColor = state.customBackgroundColor,
                    onColorChange = { state.setCustomBackground(it) },
                    underlayImage = state.underlayImage,
                    onPickUnderlayImage = {
                        underlayPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onRemoveUnderlayImage = {
                        state.removeUnderlay()
                    },
                    visible = state.activePanel == CanvasPanelType.BACKGROUND
                )

                // Primary Bottom Floating Toolbar (collapsible / expandable)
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
                    activePanel = state.activePanel,
                    isExpanded = state.isToolbarExpanded,
                    onToggleExpand = {
                        state.isToolbarExpanded = !state.isToolbarExpanded
                    }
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
                                scope.launch {
                                    CanvasPersistence.clear(context)
                                }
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
                    isDarkTheme = effectivelyDark,
                    customBackgroundColor = state.customBackgroundColor,
                    underlayImage = state.underlayImage,
                    onDismiss = { state.showCropExport = false }
                )
            }
        }
    }
}
