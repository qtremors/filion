package dev.qtremors.filion.viewer

import android.app.Activity
import android.content.ContextWrapper
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import dev.qtremors.filion.ModelTarget
import dev.qtremors.filion.R
import dev.qtremors.filion.canvas.drawing.CanvasExportHelper
import dev.qtremors.filion.theme.FilionMotion
import dev.qtremors.filion.ui.ModelDetailsSheet
import dev.qtremors.filion.ui.ViewerErrorCard
import dev.qtremors.filion.ui.ViewerStatusCard
import dev.qtremors.filion.ui.rememberFilionHaptics
import dev.qtremors.filion.ui.showFilionToast
import io.github.sceneview.SceneView
import io.github.sceneview.SurfaceType
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.math.Scale
import io.github.sceneview.model.ModelInstance
import io.github.sceneview.node.Node
import io.github.sceneview.rememberCameraManipulator
import io.github.sceneview.rememberCameraNode
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberEnvironment
import io.github.sceneview.rememberEnvironmentLoader
import io.github.sceneview.rememberFillLightNode
import io.github.sceneview.rememberMainLightNode
import io.github.sceneview.rememberModelLoader
import io.github.sceneview.rememberOnGestureListener
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ModelViewerScreen(
    reference: String,
    title: String,
    sizeBytes: Long,
    mimeType: String?,
    folderName: String = "",
    canonicalKey: String = reference,
    defaultBackground: ModelViewerBackground = ModelViewerBackground.Theme,
    onDefaultBackgroundChange: (ModelViewerBackground) -> Unit = {},
    onNavigateBack: () -> Unit,
    onShare: () -> Unit,
    onOpenWith: () -> Unit,
    onOpenCanvas: () -> Unit = {},
    onSketchSnapshot: ((Bitmap) -> Unit)? = null,
    positionLabel: String? = null,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    playlist: List<ModelTarget> = emptyList(),
    currentModelKey: String? = null,
    favoriteModelKeys: Set<String> = emptySet(),
    onSelectPlaylistModel: ((ModelTarget) -> Unit)? = null,
    hasPrevious: Boolean = false,
    hasNext: Boolean = false,
    onPreviousModel: (() -> Unit)? = null,
    onNextModel: (() -> Unit)? = null,
    onLoadError: ((Throwable) -> Unit)? = null
) {
    var viewerState by remember(reference) {
        mutableStateOf(ModelViewerState(backgroundMode = defaultBackground))
    }
    var playlistVisible by remember { mutableStateOf(false) }
    var autoRotationAngle by remember(reference) { mutableFloatStateOf(0f) }
    var cameraResetTick by remember(reference) { mutableIntStateOf(0) }

    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val resources = LocalResources.current
    val haptics = rememberFilionHaptics()

    val formatBadge = remember(title, mimeType) { modelFormatBadge(title, mimeType) }

    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = false
        }
    }

    // Lifecycle-aware turntable rotation loop that pauses automatically when backgrounded
    LaunchedEffect(lifecycleOwner, viewerState.autoRotate, viewerState.autoRotateSpeed) {
        if (viewerState.autoRotate) {
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                var lastTime = withFrameNanos { it }
                while (isActive) {
                    withFrameNanos { currentTime ->
                        val dt = ((currentTime - lastTime) / 1_000_000_000f).coerceIn(0f, MAX_FRAME_DELTA_SECONDS)
                        lastTime = currentTime
                        autoRotationAngle = (autoRotationAngle + dt * viewerState.autoRotateSpeed) % 360f
                    }
                }
            }
        }
    }

    val animatedZoomScale by animateFloatAsState(
        targetValue = viewerState.zoomScale,
        animationSpec = FilionMotion.spatialSpring(),
        label = "modelZoomScale"
    )
    val animatedLightBrightness by animateFloatAsState(
        targetValue = viewerState.lightBrightness,
        animationSpec = FilionMotion.spatialSpring(),
        label = "modelLightBrightness"
    )
    val animatedRotationX by animateFloatAsState(
        targetValue = viewerState.rotationX,
        animationSpec = FilionMotion.spatialSpring(),
        label = "modelRotationX"
    )
    val animatedRotationY by animateFloatAsState(
        targetValue = viewerState.rotationY,
        animationSpec = FilionMotion.spatialSpring(),
        label = "modelRotationY"
    )

    val engine = rememberEngine()
    val modelLoader = rememberModelLoader(engine)
    val environmentLoader = rememberEnvironmentLoader(engine)
    val environment = rememberEnvironment(environmentLoader, isOpaque = false)
    val mainLightNode = rememberMainLightNode(engine) {
        intensity = MAIN_LIGHT_INTENSITY * animatedLightBrightness
    }
    val fillLightNode = rememberFillLightNode(engine) {
        intensity = FILL_LIGHT_INTENSITY * animatedLightBrightness
    }
    val cameraNode = rememberCameraNode(engine) {
        position = Position(0f, CAMERA_HOME_Y, CAMERA_HOME_Z)
    }
    val cameraManipulator = key(reference, cameraResetTick) {
        rememberCameraManipulator(
            orbitHomePosition = Position(0f, CAMERA_HOME_Y, CAMERA_HOME_Z),
            targetPosition = Position(0f, 0f, 0f)
        )
    }

    var modelInstance by remember(reference) { mutableStateOf<ModelInstance?>(null) }
    var assetStats by remember(reference) { mutableStateOf<ModelAssetStats?>(null) }
    var parsedMesh by remember(reference) { mutableStateOf<ParsedMesh?>(null) }
    var appliedMeshMaterial by remember(reference) { mutableStateOf(MeshMaterialPreset.Slate) }

    val modelViewerError = stringResource(R.string.model_viewer_error)
    val backgroundColor = when (viewerState.backgroundMode) {
        ModelViewerBackground.Theme -> MaterialTheme.colorScheme.surface
        ModelViewerBackground.White -> Color.White
        ModelViewerBackground.Black -> Color.Black
    }

    LaunchedEffect(environment, animatedLightBrightness) {
        environment.indirectLight?.intensity = MAIN_LIGHT_INTENSITY * animatedLightBrightness
    }

    val activity = remember(context) {
        generateSequence(context) { if (it is ContextWrapper) it.baseContext else null }
            .filterIsInstance<Activity>()
            .firstOrNull()
    }

    DisposableEffect(activity, viewerState.uiVisible) {
        val window = activity?.window
        if (window != null) {
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            if (!viewerState.uiVisible) {
                insetsController.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                insetsController.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                insetsController.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            activity?.window?.let {
                WindowCompat.getInsetsController(it, it.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    val resetView = {
        autoRotationAngle = 0f
        cameraResetTick += 1
        viewerState = viewerState.copy(
            zoomScale = 1f,
            rotationX = 0f,
            rotationY = 0f,
            rotationZ = 0f,
            panX = 0f,
            panY = 0f,
            activeControl = ModelViewerControl.None
        )
    }

    val applyCameraPreset: (CameraAnglePreset) -> Unit = { preset ->
        autoRotationAngle = 0f
        cameraResetTick += 1
        viewerState = viewerState.copy(
            autoRotate = false,
            rotationX = preset.rotationX,
            rotationY = preset.rotationY,
            rotationZ = 0f,
            panX = 0f,
            panY = 0f
        )
    }

    BackHandler {
        when {
            playlistVisible -> playlistVisible = false
            viewerState.infoVisible -> viewerState = viewerState.copy(infoVisible = false)
            viewerState.activeControl != ModelViewerControl.None -> {
                viewerState = viewerState.copy(activeControl = ModelViewerControl.None)
            }
            else -> onNavigateBack()
        }
    }

    LaunchedEffect(reference, title, mimeType, modelLoader) {
        viewerState = viewerState.copy(loading = true, errorMessage = null, activeAnimationIndex = 0)
        modelInstance = null
        assetStats = null
        parsedMesh = null
        try {
            val result = loadAnyModelInstance(
                context = context,
                modelLoader = modelLoader,
                reference = reference,
                displayName = title,
                mimeType = mimeType,
                material = viewerState.meshMaterial
            )
            modelInstance = result.instance
            assetStats = result.stats
            parsedMesh = result.parsedMesh
            appliedMeshMaterial = viewerState.meshMaterial
            viewerState = viewerState.copy(loading = false)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            viewerState = viewerState.copy(
                loading = false,
                errorMessage = when (error) {
                    is SecurityException -> resources.getString(R.string.model_viewer_permission_denied)
                    is ExternalGltfResourcesException -> resources.getString(R.string.model_viewer_external_gltf_error)
                    else -> error.localizedMessage ?: modelViewerError
                }
            )
            onLoadError?.invoke(error)
        }
    }

    // Re-tint untextured procedural meshes (STL/OBJ/PLY/3MF) instantaneously without re-parsing disk files
    LaunchedEffect(parsedMesh, viewerState.meshMaterial) {
        val mesh = parsedMesh
        if (mesh != null && !mesh.hasVertexColors && viewerState.meshMaterial != appliedMeshMaterial) {
            val glbBuffer = withContext(Dispatchers.Default) {
                buildGlbBufferFromMesh(mesh, viewerState.meshMaterial)
            }
            modelInstance = modelLoader.createModelInstance(glbBuffer)
            appliedMeshMaterial = viewerState.meshMaterial
        }
    }

    // Capture a real 3D render thumbnail once the first rendered frame settles
    LaunchedEffect(reference, canonicalKey, viewerState.loading, viewerState.errorMessage) {
        if (!viewerState.loading && viewerState.errorMessage == null && modelInstance != null) {
            delay(450L)
            val textureView = findTextureView(view.rootView)
            val rawBitmap = runCatching { textureView?.bitmap }.getOrNull()
            if (rawBitmap != null) {
                try {
                    ModelThumbnailCache.saveFromTextureBitmap(context, canonicalKey, rawBitmap)
                } finally {
                    rawBitmap.recycle()
                }
            }
        }
    }

    val captureCurrentRender: () -> Bitmap? = {
        val textureView = findTextureView(view.rootView)
        runCatching { textureView?.bitmap }.getOrNull()
    }

    val saveRenderSnapshot: () -> Unit = {
        val snapshot = captureCurrentRender()
        if (snapshot == null) {
            context.showFilionToast(resources.getString(R.string.model_viewer_snapshot_failed))
        } else {
            scope.launch {
                val base = title.substringBeforeLast('.').ifBlank { "Model" }
                val result = CanvasExportHelper.saveToGallery(context, snapshot, baseName = "Render_$base")
                snapshot.recycle()
                if (result.isSuccess) {
                    context.showFilionToast(resources.getString(R.string.model_viewer_snapshot_saved))
                } else {
                    context.showFilionToast(resources.getString(R.string.model_viewer_snapshot_failed))
                }
            }
        }
    }

    val sketchCurrentView: (() -> Unit)? = if (onSketchSnapshot != null) {
        {
            val snapshot = captureCurrentRender()
            if (snapshot == null) {
                context.showFilionToast(resources.getString(R.string.model_viewer_snapshot_failed))
            } else {
                onSketchSnapshot(snapshot)
            }
        }
    } else null

    Surface(modifier = Modifier.fillMaxSize(), color = backgroundColor) {
        Box(modifier = Modifier.fillMaxSize()) {
            SceneView(
                modifier = Modifier.fillMaxSize(),
                surfaceType = SurfaceType.TextureSurface,
                engine = engine,
                modelLoader = modelLoader,
                cameraNode = cameraNode,
                cameraManipulator = cameraManipulator,
                isOpaque = false,
                environment = environment,
                mainLightNode = mainLightNode,
                fillLightNode = fillLightNode,
                autoFitContent = false,
                onGestureListener = rememberOnGestureListener(
                    onSingleTapConfirmed = { _, _ ->
                        viewerState = viewerState.copy(
                            uiVisible = !viewerState.uiVisible,
                            activeControl = ModelViewerControl.None
                        )
                    },
                    onDoubleTap = { _, _ ->
                        haptics.tap()
                        resetView()
                    }
                )
            ) {
                val currentGlb = modelInstance
                val selectedAnimationName = assetStats?.animationNames
                    ?.getOrNull(viewerState.activeAnimationIndex)
                if (currentGlb != null) {
                    Node(
                        scale = Scale(animatedZoomScale),
                        rotation = Rotation(
                            x = animatedRotationX,
                            y = animatedRotationY + autoRotationAngle,
                            z = viewerState.rotationZ
                        ),
                        position = Position(x = viewerState.panX, y = viewerState.panY, z = 0f)
                    ) {
                        ModelNode(
                            modelInstance = currentGlb,
                            autoAnimate = viewerState.playAnimation,
                            animationName = selectedAnimationName,
                            scaleToUnits = 1.0f,
                            centerOrigin = Position(0f, 0f, 0f)
                        )
                    }
                }
            }

            if (viewerState.loading) {
                ViewerStatusCard(
                    title = stringResource(R.string.model_viewer_loading),
                    detail = title.ifBlank { reference.substringAfterLast('/') },
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            viewerState.errorMessage?.let { message ->
                ViewerErrorCard(
                    message = message.ifBlank { modelViewerError },
                    onOpenWith = onOpenWith,
                    onNavigateBack = onNavigateBack,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            ModelViewerTopOverlay(
                visible = viewerState.uiVisible && !viewerState.infoVisible && !playlistVisible,
                title = title.ifBlank { reference.substringAfterLast('/') },
                formatBadge = formatBadge,
                positionLabel = positionLabel,
                isFavorite = isFavorite,
                onToggleFavorite = onToggleFavorite,
                onOpenPlaylist = if (playlist.size > 1 && onSelectPlaylistModel != null) {
                    {
                        viewerState = viewerState.copy(activeControl = ModelViewerControl.None)
                        playlistVisible = true
                    }
                } else null,
                hasPrevious = hasPrevious,
                hasNext = hasNext,
                onPreviousModel = onPreviousModel,
                onNextModel = onNextModel,
                onNavigateBack = onNavigateBack,
                modifier = Modifier.align(Alignment.TopCenter)
            )
            ModelViewerBottomOverlay(
                visible = viewerState.uiVisible && !viewerState.infoVisible && !playlistVisible,
                state = viewerState,
                animationNames = assetStats?.animationNames.orEmpty(),
                supportsMeshMaterial = parsedMesh != null && parsedMesh?.hasVertexColors == false,
                onStateChange = { updated ->
                    if (updated.backgroundMode != viewerState.backgroundMode) {
                        onDefaultBackgroundChange(updated.backgroundMode)
                    }
                    viewerState = updated
                },
                onSelectCameraPreset = applyCameraPreset,
                onResetView = resetView,
                onSaveSnapshot = if (!viewerState.loading && viewerState.errorMessage == null) saveRenderSnapshot else null,
                onSketchView = if (!viewerState.loading && viewerState.errorMessage == null) sketchCurrentView else null,
                onShare = onShare,
                onOpenWith = onOpenWith,
                onOpenCanvas = onOpenCanvas,
                modifier = Modifier.align(Alignment.BottomCenter)
            )

            if (playlistVisible && onSelectPlaylistModel != null) {
                ModelPlaylistSheet(
                    playlist = playlist,
                    currentModelKey = currentModelKey,
                    favoriteKeys = favoriteModelKeys,
                    onSelectModel = onSelectPlaylistModel,
                    onDismiss = { playlistVisible = false }
                )
            }

            if (viewerState.infoVisible) {
                ModelDetailsSheet(
                    title = title,
                    reference = reference,
                    sizeBytes = sizeBytes,
                    mimeType = mimeType,
                    folderName = folderName,
                    canonicalKey = canonicalKey,
                    assetStats = assetStats,
                    isFavorite = isFavorite,
                    onToggleFavorite = onToggleFavorite,
                    onShare = onShare,
                    onOpenWith = onOpenWith,
                    onOpenCanvas = onOpenCanvas,
                    onDismiss = { viewerState = viewerState.copy(infoVisible = false) }
                )
            }
        }
    }
}

private const val MAIN_LIGHT_INTENSITY = 10_000f
private const val FILL_LIGHT_INTENSITY = 3_000f
private const val MAX_FRAME_DELTA_SECONDS = 0.05f
private const val CAMERA_HOME_Y = 0.22f
private const val CAMERA_HOME_Z = 2.5f
