package dev.qtremors.filion.viewer

import android.app.Activity
import android.content.ContextWrapper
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import dev.qtremors.filion.theme.FilionMotion
import dev.qtremors.filion.ui.ModelDetailsSheet
import dev.qtremors.filion.ui.ViewerErrorCard
import dev.qtremors.filion.ui.ViewerStatusCard
import io.github.sceneview.SceneView
import io.github.sceneview.SurfaceType
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.math.Scale
import io.github.sceneview.model.ModelInstance
import io.github.sceneview.node.ModelNode
import io.github.sceneview.node.Node
import io.github.sceneview.rememberCameraManipulator
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberEnvironment
import io.github.sceneview.rememberEnvironmentLoader
import io.github.sceneview.rememberFillLightNode
import io.github.sceneview.rememberMainLightNode
import io.github.sceneview.rememberModelLoader
import io.github.sceneview.rememberOnGestureListener
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.isActive

@Composable
fun ModelViewerScreen(
    reference: String,
    title: String,
    sizeBytes: Long,
    mimeType: String?,
    folderName: String = "",
    defaultBackground: ModelViewerBackground = ModelViewerBackground.Theme,
    onDefaultBackgroundChange: (ModelViewerBackground) -> Unit = {},
    onNavigateBack: () -> Unit,
    onShare: () -> Unit,
    onOpenWith: () -> Unit,
    onOpenCanvas: () -> Unit = {},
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

    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current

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
    val cameraManipulator = rememberCameraManipulator()
    var modelInstance by remember(reference) { mutableStateOf<ModelInstance?>(null) }
    val modelViewerError = stringResource(R.string.model_viewer_error)
    val backgroundColor = when (viewerState.backgroundMode) {
        ModelViewerBackground.Theme -> MaterialTheme.colorScheme.surface
        ModelViewerBackground.White -> Color.White
        ModelViewerBackground.Black -> Color.Black
    }

    LaunchedEffect(environment, animatedLightBrightness) {
        environment.indirectLight?.intensity = MAIN_LIGHT_INTENSITY * animatedLightBrightness
    }

    val context = LocalContext.current
    val resources = LocalResources.current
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
            val disposeWindow = activity?.window
            if (disposeWindow != null) {
                val insetsController = WindowCompat.getInsetsController(disposeWindow, disposeWindow.decorView)
                insetsController.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    val resetView = remember(reference) {
        {
            autoRotationAngle = 0f
            viewerState = viewerState.copy(
                zoomScale = 1f,
                rotationX = 0f,
                rotationY = 0f,
                rotationZ = 0f,
                panX = 0f,
                panY = 0f
            )
        }
    }

    BackHandler {
        when {
            playlistVisible -> {
                playlistVisible = false
            }
            viewerState.infoVisible -> {
                viewerState = viewerState.copy(infoVisible = false)
            }
            viewerState.activeControl != ModelViewerControl.None -> {
                viewerState = viewerState.copy(activeControl = ModelViewerControl.None)
            }
            else -> onNavigateBack()
        }
    }

    LaunchedEffect(reference, modelLoader) {
        viewerState = viewerState.copy(loading = true, errorMessage = null)
        modelInstance = null
        try {
            modelInstance = loadSceneViewModelInstance(context, modelLoader, reference)
            viewerState = viewerState.copy(loading = false)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            viewerState = viewerState.copy(
                loading = false,
                errorMessage = if (error is SecurityException) {
                    resources.getString(R.string.model_viewer_permission_denied)
                } else {
                    error.localizedMessage ?: modelViewerError
                }
            )
            onLoadError?.invoke(error)
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = backgroundColor) {
        Box(modifier = Modifier.fillMaxSize()) {
            SceneView(
                modifier = Modifier.fillMaxSize(),
                surfaceType = SurfaceType.TextureSurface,
                engine = engine,
                modelLoader = modelLoader,
                cameraManipulator = cameraManipulator,
                isOpaque = false,
                environment = environment,
                mainLightNode = mainLightNode,
                fillLightNode = fillLightNode,
                autoFitContent = true,
                onGestureListener = rememberOnGestureListener(
                    onSingleTapConfirmed = { _, _ ->
                        viewerState = if (viewerState.activeControl != ModelViewerControl.None) {
                            viewerState.copy(activeControl = ModelViewerControl.None)
                        } else {
                            viewerState.copy(uiVisible = !viewerState.uiVisible)
                        }
                    },
                    onDoubleTap = { _, _ ->
                        resetView()
                    }
                )
            ) {
                modelInstance?.let { instance ->
                    Node(
                        rotation = Rotation(0f, autoRotationAngle, 0f),
                        scale = Scale(animatedZoomScale)
                    ) {
                        ModelNode(
                            modelInstance = instance,
                            autoAnimate = viewerState.playAnimation,
                            scaleToUnits = 1.25f,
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
                onStateChange = { updated ->
                    if (updated.backgroundMode != viewerState.backgroundMode) {
                        onDefaultBackgroundChange(updated.backgroundMode)
                    }
                    viewerState = updated
                },
                onResetView = resetView,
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
