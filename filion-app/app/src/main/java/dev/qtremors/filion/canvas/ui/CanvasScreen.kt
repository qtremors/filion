package dev.qtremors.filion.canvas.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.PowerManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import kotlin.math.roundToInt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.qtremors.filion.R
import dev.qtremors.filion.canvas.drawing.CanvasProjectHelper
import dev.qtremors.filion.canvas.model.CanvasTool
import dev.qtremors.filion.canvas.model.CanvasUnderlayImage
import dev.qtremors.filion.canvas.persistence.CanvasPersistence
import dev.qtremors.filion.canvas.persistence.CanvasSketchbookStore
import dev.qtremors.filion.canvas.persistence.SketchProjectSummary
import dev.qtremors.filion.canvas.state.CanvasPanelType
import dev.qtremors.filion.canvas.state.CanvasState
import dev.qtremors.filion.settings.CanvasHapticsLevel
import dev.qtremors.filion.theme.LocalHapticsEnabled
import dev.qtremors.filion.ui.FilionScreenScaffold
import dev.qtremors.filion.ui.showFilionToast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CanvasScreen(
    onNavigateBack: () -> Unit,
    isDarkTheme: Boolean = isSystemInDarkTheme(),
    isOledTheme: Boolean = false,
    pendingUnderlayBitmap: Bitmap? = null,
    pendingUnderlayTitle: String? = null,
    onPendingUnderlayConsumed: () -> Unit = {},
    hapticsLevel: CanvasHapticsLevel = CanvasHapticsLevel.FULL,
    onHapticsLevelChange: (CanvasHapticsLevel) -> Unit = {},
    pinTopToolbar: Boolean = true,
    onPinTopToolbarChange: (Boolean) -> Unit = {},
    progressiveBlur: Boolean = true,
    onProgressiveBlurChange: (Boolean) -> Unit = {},
    stylusOnlyMode: Boolean = false,
    onStylusOnlyModeChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val globalHapticsEnabled = LocalHapticsEnabled.current
    val effectiveHapticsLevel = if (globalHapticsEnabled) hapticsLevel else CanvasHapticsLevel.OFF
    val initialColor = if (isDarkTheme) Color(0xFFEDEDF0) else Color(0xFF1E293B)
    val state = remember { CanvasState(initialColor = initialColor) }

    var pendingTextPosition by remember { mutableStateOf<Offset?>(null) }
    var sketchbookProjects by remember { mutableStateOf<List<SketchProjectSummary>>(emptyList()) }
    var activeProjectId by remember { mutableStateOf<String?>(null) }
    var activeProjectTitle by remember { mutableStateOf("") }
    var sketchbookLoaded by remember { mutableStateOf(false) }
    var showSketchbookSheet by remember { mutableStateOf(false) }
    var pendingSaveJob by remember { mutableStateOf<Job?>(null) }
    var hasDirtyChanges by remember { mutableStateOf(false) }

    // Pause AGSL progressive blur when system Power Save mode is active
    val powerManager = remember(context) {
        context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    }
    var isPowerSaveMode by remember(powerManager) {
        mutableStateOf(powerManager?.isPowerSaveMode == true)
    }
    DisposableEffect(context, powerManager) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                isPowerSaveMode = powerManager?.isPowerSaveMode == true
            }
        }
        val filter = IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        runCatching { context.registerReceiver(receiver, filter) }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    // Auto-restore persisted sketchbook or legacy snapshot on launch, then apply any 3D Viewer underlay
    LaunchedEffect(Unit) {
        val existingProjects = CanvasSketchbookStore.listProjects(context)
        if (existingProjects.isNotEmpty()) {
            sketchbookProjects = existingProjects
            val latest = existingProjects.first()
            activeProjectId = latest.id
            activeProjectTitle = latest.title
            val snap = CanvasSketchbookStore.loadProject(context, latest.id)
            if (snap != null) state.loadSnapshot(snap)
        } else {
            val legacySnapshot = CanvasPersistence.load(context)
            val initialId = CanvasSketchbookStore.newProjectId()
            val initialTitle = resources.getString(R.string.canvas_sketch_default_name, 1)
            activeProjectId = initialId
            activeProjectTitle = initialTitle
            if (legacySnapshot != null) {
                state.loadSnapshot(legacySnapshot)
            }
            val saved = CanvasSketchbookStore.saveProject(
                context = context,
                projectId = initialId,
                title = initialTitle,
                strokes = state.strokes,
                textItems = state.textItems,
                backgroundMode = state.backgroundMode,
                customBackgroundColor = state.customBackgroundColor,
                isToneInverted = state.isToneInverted,
                underlayImage = state.underlayImage,
                isDarkTheme = isDarkTheme
            )
            if (legacySnapshot != null) {
                CanvasPersistence.clear(context)
            }
            sketchbookProjects = listOf(saved)
        }
        sketchbookLoaded = true
    }

    suspend fun flushActiveProjectNow() {
        pendingSaveJob?.cancel()
        pendingSaveJob = null
        val projectId = activeProjectId ?: return
        if (!hasDirtyChanges) return
        hasDirtyChanges = false
        CanvasSketchbookStore.saveProject(
            context = context,
            projectId = projectId,
            title = activeProjectTitle.ifBlank {
                resources.getString(R.string.canvas_sketch_default_name, 1)
            },
            strokes = state.strokes,
            textItems = state.textItems,
            backgroundMode = state.backgroundMode,
            customBackgroundColor = state.customBackgroundColor,
            isToneInverted = state.isToneInverted,
            underlayImage = state.underlayImage,
            isDarkTheme = isDarkTheme
        )
        sketchbookProjects = CanvasSketchbookStore.listProjects(context)
    }

    LaunchedEffect(sketchbookLoaded, pendingUnderlayBitmap) {
        val incoming = pendingUnderlayBitmap
        if (sketchbookLoaded && incoming != null) {
            flushActiveProjectNow()
            val freshId = CanvasSketchbookStore.newProjectId()
            val freshTitle = pendingUnderlayTitle?.takeIf { it.isNotBlank() }?.let {
                resources.getString(R.string.canvas_sketch_model_name, it)
            } ?: resources.getString(R.string.canvas_sketch_default_name, sketchbookProjects.size + 1)
            activeProjectId = freshId
            activeProjectTitle = freshTitle
            state.resetForNewProject(underlay = CanvasUnderlayImage(bitmap = incoming, alpha = 0.85f))
            CanvasSketchbookStore.saveProject(
                context = context,
                projectId = freshId,
                title = freshTitle,
                strokes = state.strokes,
                textItems = state.textItems,
                backgroundMode = state.backgroundMode,
                customBackgroundColor = state.customBackgroundColor,
                isToneInverted = state.isToneInverted,
                underlayImage = state.underlayImage,
                isDarkTheme = isDarkTheme
            )
            sketchbookProjects = CanvasSketchbookStore.listProjects(context)
            onPendingUnderlayConsumed()
        }
    }

    val scheduleDebouncedSave: () -> Unit = {
        val projectId = activeProjectId
        if (projectId != null) {
            hasDirtyChanges = true
            pendingSaveJob?.cancel()
            pendingSaveJob = scope.launch {
                delay(600L)
                flushActiveProjectNow()
            }
        }
    }

    // Connect debounced auto-save listener and flush on exit
    DisposableEffect(state, activeProjectId, activeProjectTitle) {
        state.onChangeListener = {
            scheduleDebouncedSave()
        }
        onDispose {
            state.onChangeListener = null
            pendingSaveJob?.cancel()
            pendingSaveJob = null
            val projectId = activeProjectId
            if (hasDirtyChanges && projectId != null) {
                hasDirtyChanges = false
                val appContext = context.applicationContext
                val titleSnap = activeProjectTitle.ifBlank {
                    resources.getString(R.string.canvas_sketch_default_name, 1)
                }
                val strokesSnap = state.strokes.toList()
                val textsSnap = state.textItems.toList()
                val bgSnap = state.backgroundMode
                val customBgSnap = state.customBackgroundColor
                val invertedSnap = state.isToneInverted
                val underlaySnap = state.underlayImage
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    CanvasSketchbookStore.saveProject(
                        context = appContext,
                        projectId = projectId,
                        title = titleSnap,
                        strokes = strokesSnap,
                        textItems = textsSnap,
                        backgroundMode = bgSnap,
                        customBackgroundColor = customBgSnap,
                        isToneInverted = invertedSnap,
                        underlayImage = underlaySnap,
                        isDarkTheme = isDarkTheme
                    )
                }
            }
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
                    context.showFilionToast(resources.getString(R.string.canvas_project_exported))
                } else {
                    context.showFilionToast(
                        result.exceptionOrNull()?.message
                            ?: resources.getString(R.string.canvas_project_export_failed)
                    )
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
                        context.showFilionToast(resources.getString(R.string.canvas_project_imported))
                    }
                } else {
                    context.showFilionToast(
                        result.exceptionOrNull()?.message
                            ?: resources.getString(R.string.canvas_project_import_failed)
                    )
                }
            }
        }
    }

    val effectivelyDark = if (state.isToneInverted) !isDarkTheme else isDarkTheme
    val surfaceColor = when {
        effectivelyDark && isOledTheme -> Color.Black
        effectivelyDark -> Color(0xFF121214)
        else -> Color(0xFFFAFAFA)
    }
    val effectiveBgColor = state.customBackgroundColor ?: surfaceColor
    val patternColor = if (effectiveBgColor.luminance() < 0.5f) {
        Color.White.copy(alpha = 0.22f)
    } else {
        Color.Black.copy(alpha = 0.18f)
    }
    val topToolbarVisible = pinTopToolbar || !state.isActivelyDrawing
    val blurActive = progressiveBlur && !isPowerSaveMode

    BackHandler {
        when {
            showSketchbookSheet -> showSketchbookSheet = false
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
            // Edge-to-edge drawing viewport with AGSL progressive edge blur behind chrome
            CanvasViewport(
                state = state,
                surfaceColor = surfaceColor,
                patternColor = patternColor,
                hapticsLevel = effectiveHapticsLevel,
                stylusOnlyMode = stylusOnlyMode,
                onTapEmptyForText = { worldPoint ->
                    pendingTextPosition = worldPoint
                    state.showAddTextDialog = true
                },
                onEyedropperPickColor = { pickedColor ->
                    state.activeColor = pickedColor
                    state.selectTool(CanvasTool.PEN)
                    val hex = String.format(Locale.US, "#%06X", pickedColor.toArgb() and 0xFFFFFF)
                    context.showFilionToast(resources.getString(R.string.canvas_eyedropper_picked, hex))
                },
                onStylusButtonPressed = {
                    state.toggleStylusEraser()
                },
                modifier = Modifier.progressiveEdgeBlur(enabled = blurActive)
            )

            // Soft gradient scrims behind floating chrome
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
                visible = topToolbarVisible,
                onNavigateBack = onNavigateBack,
                canUndo = state.canUndo,
                onUndo = { state.undo() },
                canRedo = state.canRedo,
                onRedo = { state.redo() },
                onToggleBackgroundPanel = {
                    state.togglePanel(CanvasPanelType.BACKGROUND)
                },
                onToggleSettingsPanel = {
                    state.togglePanel(CanvasPanelType.SETTINGS)
                },
                onOpenSketchbook = {
                    state.closePanels()
                    scope.launch { flushActiveProjectNow() }
                    showSketchbookSheet = true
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
                hapticsLevel = effectiveHapticsLevel,
                modifier = Modifier.align(Alignment.TopCenter)
            )

            // Reset Zoom Floating Button
            AnimatedVisibility(
                visible = (state.zoomScale != 1f || state.panOffset != Offset.Zero) && topToolbarVisible,
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(top = 64.dp, start = 16.dp)
            ) {
                FilledTonalButton(
                    onClick = { state.resetZoomAndPan() },
                    shapes = ButtonDefaults.shapes(shape = RoundedCornerShape(16.dp))
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            R.string.canvas_zoom_percent,
                            (state.zoomScale * 100f).roundToInt()
                        ),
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
                CanvasWidthPanel(
                    strokeWidth = state.strokeWidth,
                    onStrokeWidthChange = { state.strokeWidth = it },
                    penStyle = state.penStyle,
                    onPenStyleChange = { state.penStyle = it },
                    activeColor = state.activeColor,
                    visible = state.activePanel == CanvasPanelType.WIDTH
                )

                CanvasEraserPanel(
                    eraserRadius = state.eraserRadius,
                    onEraserRadiusChange = { state.eraserRadius = it },
                    visible = state.activePanel == CanvasPanelType.ERASER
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
                    var fontSizeOrigin by remember(selectedText.id) { mutableStateOf<dev.qtremors.filion.canvas.model.CanvasTextItem?>(null) }
                    CanvasTextOptionsPanel(
                        selectedItem = selectedText,
                        onFontSizeChange = { newSize ->
                            if (fontSizeOrigin == null) {
                                fontSizeOrigin = selectedText
                            }
                            state.previewTextFontSize(selectedText.id, newSize)
                        },
                        onFontSizeChangeFinished = {
                            val origin = fontSizeOrigin
                            fontSizeOrigin = null
                            if (origin != null) {
                                state.commitTextEdit(selectedText.id, origin)
                            }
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

                var underlayAlphaOrigin by remember { mutableStateOf<CanvasUnderlayImage?>(null) }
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
                    onUnderlayAlphaChange = { alpha ->
                        if (underlayAlphaOrigin == null) {
                            underlayAlphaOrigin = state.underlayImage
                        }
                        state.previewUnderlayAlpha(alpha)
                    },
                    onUnderlayAlphaChangeFinished = {
                        val origin = underlayAlphaOrigin
                        underlayAlphaOrigin = null
                        if (origin != null) {
                            state.commitUnderlayChange(origin)
                        }
                    },
                    visible = state.activePanel == CanvasPanelType.BACKGROUND
                )

                CanvasSettingsPanel(
                    hapticsLevel = effectiveHapticsLevel,
                    onHapticsLevelChange = onHapticsLevelChange,
                    pinTopToolbar = pinTopToolbar,
                    onPinTopToolbarChange = onPinTopToolbarChange,
                    progressiveBlur = progressiveBlur,
                    onProgressiveBlurChange = onProgressiveBlurChange,
                    stylusOnlyMode = stylusOnlyMode,
                    onStylusOnlyModeChange = onStylusOnlyModeChange,
                    visible = state.activePanel == CanvasPanelType.SETTINGS
                )

                // Primary Bottom Expressive Floating Toolbar
                CanvasFloatingToolbar(
                    currentTool = state.activeTool,
                    onSelectTool = { tool ->
                        state.selectTool(tool)
                    },
                    activeColor = state.activeColor,
                    onOpenPanel = { panel ->
                        state.togglePanel(panel)
                    },
                    activePanel = state.activePanel,
                    isExpanded = state.isToolbarExpanded,
                    onToggleExpand = {
                        state.isToolbarExpanded = !state.isToolbarExpanded
                    },
                    hapticsLevel = hapticsLevel
                )
            }

            // Sketchbook Projects Gallery Sheet
            if (showSketchbookSheet) {
                CanvasProjectsSheet(
                    projects = sketchbookProjects,
                    activeProjectId = activeProjectId,
                    onSelectProject = { chosen ->
                        scope.launch {
                            flushActiveProjectNow()
                            val snap = CanvasSketchbookStore.loadProject(context, chosen.id)
                            activeProjectId = chosen.id
                            activeProjectTitle = chosen.title
                            if (snap != null) {
                                state.loadSnapshot(snap)
                            } else {
                                state.resetForNewProject()
                            }
                            context.showFilionToast(resources.getString(R.string.canvas_sketch_switched, chosen.title))
                        }
                    },
                    onCreateNewProject = {
                        scope.launch {
                            flushActiveProjectNow()
                            val newId = CanvasSketchbookStore.newProjectId()
                            val newTitle = resources.getString(
                                R.string.canvas_sketch_default_name,
                                sketchbookProjects.size + 1
                            )
                            activeProjectId = newId
                            activeProjectTitle = newTitle
                            state.resetForNewProject()
                            CanvasSketchbookStore.saveProject(
                                context = context,
                                projectId = newId,
                                title = newTitle,
                                strokes = emptyList(),
                                textItems = emptyList(),
                                backgroundMode = state.backgroundMode,
                                customBackgroundColor = null,
                                isToneInverted = false,
                                underlayImage = null,
                                isDarkTheme = isDarkTheme
                            )
                            sketchbookProjects = CanvasSketchbookStore.listProjects(context)
                            context.showFilionToast(resources.getString(R.string.canvas_sketch_created, newTitle))
                        }
                    },
                    onRenameProject = { target, newName ->
                        scope.launch {
                            sketchbookProjects = CanvasSketchbookStore.renameProject(context, target.id, newName)
                            if (activeProjectId == target.id) {
                                activeProjectTitle = newName.trim()
                            }
                        }
                    },
                    onDuplicateProject = { target ->
                        scope.launch {
                            flushActiveProjectNow()
                            CanvasSketchbookStore.duplicateProject(context, target.id)
                            sketchbookProjects = CanvasSketchbookStore.listProjects(context)
                        }
                    },
                    onDeleteProject = { target ->
                        scope.launch {
                            if (activeProjectId == target.id) {
                                pendingSaveJob?.cancel()
                                pendingSaveJob = null
                                hasDirtyChanges = false
                            }
                            val remaining = CanvasSketchbookStore.deleteProject(context, target.id)
                            sketchbookProjects = remaining
                            if (activeProjectId == target.id) {
                                val next = remaining.firstOrNull()
                                if (next != null) {
                                    activeProjectId = next.id
                                    activeProjectTitle = next.title
                                    val snap = CanvasSketchbookStore.loadProject(context, next.id)
                                    if (snap != null) state.loadSnapshot(snap) else state.resetForNewProject()
                                } else {
                                    val freshId = CanvasSketchbookStore.newProjectId()
                                    val freshTitle = resources.getString(R.string.canvas_sketch_default_name, 1)
                                    activeProjectId = freshId
                                    activeProjectTitle = freshTitle
                                    state.resetForNewProject()
                                }
                            }
                        }
                    },
                    onDismiss = { showSketchbookSheet = false }
                )
            }

            // Clear Canvas confirmation dialog
            if (state.showClearDialog) {
                AlertDialog(
                    onDismissRequest = { state.showClearDialog = false },
                    shape = RoundedCornerShape(28.dp),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    icon = {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                    },
                    title = { Text(stringResource(R.string.canvas_clear_confirm_title)) },
                    text = { Text(stringResource(R.string.canvas_clear_confirm_message)) },
                    confirmButton = {
                        Button(
                            onClick = {
                                state.clearCanvas()
                                state.showClearDialog = false
                                scope.launch {
                                    CanvasPersistence.clear(context)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            ),
                            shapes = ButtonDefaults.shapes()
                        ) {
                            Text(stringResource(R.string.canvas_clear_confirm_action))
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = { state.showClearDialog = false },
                            shapes = ButtonDefaults.shapes()
                        ) {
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
