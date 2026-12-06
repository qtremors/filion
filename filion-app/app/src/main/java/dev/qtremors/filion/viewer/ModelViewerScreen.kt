package dev.qtremors.filion.viewer

import android.app.Activity
import android.content.ContextWrapper
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.romainguy.kotlin.math.Float3
import dev.romainguy.kotlin.math.Float4
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import dev.qtremors.filion.ModelTarget
import dev.qtremors.filion.R
import dev.qtremors.filion.canvas.drawing.CanvasExportHelper
import dev.qtremors.filion.settings.CameraBookmark
import dev.qtremors.filion.settings.FilionPreferences
import dev.qtremors.filion.theme.FilionMotion
import dev.qtremors.filion.ui.ModelDetailsSheet
import dev.qtremors.filion.ui.ViewerErrorCard
import dev.qtremors.filion.ui.ViewerStatusCard
import dev.qtremors.filion.ui.rememberFilionHaptics
import dev.qtremors.filion.ui.showFilionToast
import io.github.sceneview.RenderInvalidator
import io.github.sceneview.SceneView
import io.github.sceneview.SurfaceType
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.math.Scale
import io.github.sceneview.model.ModelInstance
import io.github.sceneview.node.ModelNode as FilamentModelNode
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
import java.nio.channels.Channels
import kotlin.math.pow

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
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val resources = LocalResources.current
    val haptics = rememberFilionHaptics()
    val preferences = remember(context) { FilionPreferences(context.applicationContext) }

    var viewerState by remember(reference) {
        mutableStateOf(
            ModelViewerState(
                backgroundMode = defaultBackground,
                lightBrightness = preferences.viewerLightBrightness,
                lightAzimuthDeg = preferences.viewerLightAzimuthDeg,
                lightPreset = preferences.viewerLightPreset
            )
        )
    }
    var playlistVisible by remember { mutableStateOf(false) }
    var autoRotationAngle by remember(reference) { mutableFloatStateOf(0f) }
    var cameraResetTick by remember(reference) { mutableIntStateOf(0) }
    var cameraHomePosition by remember(reference) { mutableStateOf(Position(0f, CAMERA_HOME_Y, CAMERA_HOME_Z)) }
    var preShowcaseAutoRotate by remember(reference) { mutableStateOf(false) }
    var pendingExportSnapshot by remember { mutableStateOf<Pair<ParsedMesh, MeshMaterialPreset>?>(null) }
    var capturingOriginalThumbnail by remember(reference, canonicalKey) {
        mutableStateOf(!ModelThumbnailCache.hasThumbnail(context, canonicalKey))
    }
    var cameraBookmarks by remember(canonicalKey) {
        mutableStateOf(preferences.cameraBookmarksFor(canonicalKey))
    }
    var showcaseExitHintVisible by remember(reference) { mutableStateOf(false) }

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
    val renderInvalidator = remember { RenderInvalidator() }
    val environment = rememberEnvironment(environmentLoader, isOpaque = false)
    val mainLightNode = rememberMainLightNode(engine) {
        intensity = ORIGINAL_MAIN_LIGHT_INTENSITY
    }
    val fillLightNode = rememberFillLightNode(engine) {
        intensity = ORIGINAL_FILL_LIGHT_INTENSITY
    }
    val cameraNode = rememberCameraNode(engine) {
        position = Position(0f, CAMERA_HOME_Y, CAMERA_HOME_Z)
        setExposure(ORIGINAL_CAMERA_APERTURE, CAMERA_SHUTTER_SPEED, ORIGINAL_CAMERA_ISO)
    }
    val cameraManipulator = key(reference, cameraResetTick) {
        rememberCameraManipulator(
            orbitHomePosition = cameraHomePosition,
            targetPosition = Position(0f, 0f, 0f)
        )
    }

    var modelInstance by remember(reference) { mutableStateOf<ModelInstance?>(null) }
    var activeModelNode by remember(reference) { mutableStateOf<FilamentModelNode?>(null) }
    var assetStats by remember(reference) { mutableStateOf<ModelAssetStats?>(null) }
    var parsedMesh by remember(reference) { mutableStateOf<ParsedMesh?>(null) }
    var appliedMeshMaterial by remember(reference) { mutableStateOf(MeshMaterialPreset.Slate) }
    var appliedRenderMode by remember(reference) { mutableStateOf(MeshRenderMode.Solid) }
    var gridInstance by remember { mutableStateOf<ModelInstance?>(null) }
    var renderedFramesAfterLoad by remember(reference) { mutableIntStateOf(0) }

    DisposableEffect(modelInstance, modelLoader) {
        val instance = modelInstance
        onDispose {
            activeModelNode = null
            if (instance != null) {
                runCatching { modelLoader.destroyModel(instance.asset) }
            }
        }
    }

    DisposableEffect(gridInstance, modelLoader) {
        val instance = gridInstance
        onDispose {
            if (instance != null) {
                runCatching { modelLoader.destroyModel(instance.asset) }
            }
        }
    }

    val modelViewerError = stringResource(R.string.model_viewer_error)
    val backgroundColor = when (viewerState.backgroundMode) {
        ModelViewerBackground.Theme -> MaterialTheme.colorScheme.surface
        ModelViewerBackground.White -> Color.White
        ModelViewerBackground.Black -> Color.Black
    }
    val isDarkBackdrop = backgroundColor.luminance() < 0.5f

    val applyLightingToScene: () -> Unit = {
        val effectiveBrightness = if (capturingOriginalThumbnail) 1.0f else viewerState.lightBrightness
        val effectiveAzimuth = if (capturingOriginalThumbnail) 45f else viewerState.lightAzimuthDeg
        val effectivePreset = if (capturingOriginalThumbnail) StudioLightPreset.Neutral else viewerState.lightPreset
        val lighting = computeStudioLightingParams(effectiveBrightness, effectivePreset)
        val rad = Math.toRadians(effectiveAzimuth.toDouble())
        val dx = (-kotlin.math.sin(rad) * 0.85).toFloat()
        val dy = -0.52f
        val dz = (-kotlin.math.cos(rad) * 0.85).toFloat()
        mainLightNode.lightDirection = Float3(dx, dy, dz)
        mainLightNode.color = Float4(effectivePreset.mainR, effectivePreset.mainG, effectivePreset.mainB, 1f)
        mainLightNode.intensity = lighting.mainIntensity
        // Opposite wrap light angled gently upward to illuminate undersides and recessed cavities
        fillLightNode.lightDirection = Float3(-dx, 0.22f, -dz)
        fillLightNode.color = Float4(effectivePreset.fillR, effectivePreset.fillG, effectivePreset.fillB, 1f)
        fillLightNode.intensity = lighting.fillIntensity
        environment.indirectLight?.intensity = lighting.iblIntensity
        cameraNode.setExposure(lighting.cameraAperture, lighting.cameraShutterSpeed, lighting.cameraIso)
    }

    val latestApplyLighting by rememberUpdatedState(applyLightingToScene)

    SideEffect {
        applyLightingToScene()
        renderInvalidator.requestRender()
    }

    LaunchedEffect(viewerState.showGroundGrid, viewerState.loading, isDarkBackdrop, parsedMesh, modelLoader) {
        if (viewerState.showGroundGrid && !viewerState.loading) {
            val yOffset = (parsedMesh?.minBounds?.getOrNull(1)?.minus(0.01f) ?: -0.52f).coerceIn(-1.2f, 0.2f)
            val created = runCatching {
                val gridGlb = withContext(Dispatchers.Default) {
                    buildGroundGridGlbBuffer(yOffset = yOffset, isDarkBackdrop = isDarkBackdrop)
                }
                modelLoader.createModelInstance(gridGlb)
            }.getOrNull()
            if (created != null) {
                gridInstance = created
            }
        } else if (!viewerState.showGroundGrid) {
            gridInstance = null
        }
    }

    val exportGlbLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("model/gltf-binary")
    ) { targetUri ->
        val snapshot = pendingExportSnapshot
        pendingExportSnapshot = null
        val mesh = snapshot?.first ?: parsedMesh ?: return@rememberLauncherForActivityResult
        val material = snapshot?.second ?: viewerState.meshMaterial
        if (targetUri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    val glb = buildGlbBufferFromMesh(mesh, material, MeshRenderMode.Solid)
                    context.contentResolver.openOutputStream(targetUri)?.use { out ->
                        Channels.newChannel(out).use { channel ->
                            while (glb.hasRemaining()) {
                                channel.write(glb)
                            }
                        }
                    } ?: error("Unable to open output stream")
                }.isSuccess
            }
            context.showFilionToast(
                resources.getString(
                    if (saved) R.string.model_viewer_export_glb_success else R.string.model_viewer_export_glb_failed
                )
            )
        }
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
        cameraHomePosition = Position(0f, CAMERA_HOME_Y, CAMERA_HOME_Z)
        cameraNode.position = cameraHomePosition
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
        cameraHomePosition = Position(0f, CAMERA_HOME_Y, CAMERA_HOME_Z)
        cameraNode.position = cameraHomePosition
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

    val saveCameraBookmark: () -> Unit = {
        val nextNum = (cameraBookmarks.mapNotNull { bm ->
            Regex("(\\d+)$").find(bm.label.trim())?.groupValues?.getOrNull(1)?.toIntOrNull()
        }.maxOrNull() ?: 0) + 1
        val eye = cameraNode.position
        val validEye = eye.x.isFinite() && eye.y.isFinite() && eye.z.isFinite() &&
            (eye.x * eye.x + eye.y * eye.y + eye.z * eye.z) > 0.01f
        val bookmark = CameraBookmark(
            id = "bm_${System.currentTimeMillis()}",
            label = resources.getString(R.string.model_viewer_view_label, nextNum),
            zoomScale = viewerState.zoomScale,
            rotationX = viewerState.rotationX,
            rotationY = (viewerState.rotationY + autoRotationAngle) % 360f,
            lightBrightness = viewerState.lightBrightness,
            lightAzimuthDeg = viewerState.lightAzimuthDeg,
            lightPreset = viewerState.lightPreset,
            backgroundMode = viewerState.backgroundMode,
            meshMaterial = viewerState.meshMaterial,
            cameraEyeX = if (validEye) eye.x else null,
            cameraEyeY = if (validEye) eye.y else null,
            cameraEyeZ = if (validEye) eye.z else null
        )
        cameraBookmarks = preferences.saveCameraBookmark(canonicalKey, bookmark)
        context.showFilionToast(resources.getString(R.string.model_viewer_view_saved))
    }

    val applyCameraBookmark: (CameraBookmark) -> Unit = { bookmark ->
        autoRotationAngle = 0f
        val ex = bookmark.cameraEyeX
        val ey = bookmark.cameraEyeY
        val ez = bookmark.cameraEyeZ
        cameraHomePosition = if (ex != null && ey != null && ez != null &&
            ex.isFinite() && ey.isFinite() && ez.isFinite() &&
            (ex * ex + ey * ey + ez * ez) > 0.01f
        ) {
            Position(ex, ey, ez)
        } else {
            Position(0f, CAMERA_HOME_Y, CAMERA_HOME_Z)
        }
        cameraNode.position = cameraHomePosition
        cameraResetTick += 1
        preferences.viewerLightBrightness = bookmark.lightBrightness
        preferences.viewerLightAzimuthDeg = bookmark.lightAzimuthDeg
        preferences.viewerLightPreset = bookmark.lightPreset
        viewerState = viewerState.copy(
            autoRotate = false,
            zoomScale = bookmark.zoomScale,
            rotationX = bookmark.rotationX,
            rotationY = bookmark.rotationY,
            rotationZ = 0f,
            panX = 0f,
            panY = 0f,
            lightBrightness = bookmark.lightBrightness,
            lightAzimuthDeg = bookmark.lightAzimuthDeg,
            lightPreset = bookmark.lightPreset,
            backgroundMode = bookmark.backgroundMode,
            meshMaterial = bookmark.meshMaterial
        )
    }

    val deleteCameraBookmark: (CameraBookmark) -> Unit = { bookmark ->
        cameraBookmarks = preferences.removeCameraBookmark(canonicalKey, bookmark.id)
    }

    val enterShowcaseMode: () -> Unit = {
        preShowcaseAutoRotate = viewerState.autoRotate
        showcaseExitHintVisible = true
        viewerState = viewerState.copy(
            showcaseMode = true,
            uiVisible = false,
            autoRotate = true,
            activeControl = ModelViewerControl.None
        )
    }

    val exitShowcaseMode: () -> Unit = {
        showcaseExitHintVisible = false
        viewerState = viewerState.copy(
            showcaseMode = false,
            uiVisible = true,
            autoRotate = preShowcaseAutoRotate
        )
    }

    LaunchedEffect(viewerState.showcaseMode, showcaseExitHintVisible) {
        if (viewerState.showcaseMode && showcaseExitHintVisible) {
            delay(3200L)
            showcaseExitHintVisible = false
        }
    }

    BackHandler {
        when {
            viewerState.showcaseMode -> exitShowcaseMode()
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
        renderedFramesAfterLoad = 0
        modelInstance = null
        assetStats = null
        parsedMesh = null
        var loadedResult: LoadedModelResult? = null
        try {
            loadedResult = loadAnyModelInstance(
                context = context,
                modelLoader = modelLoader,
                reference = reference,
                displayName = title,
                mimeType = mimeType,
                material = viewerState.meshMaterial
            )
            if (!isActive) {
                runCatching { modelLoader.destroyModel(loadedResult.instance.asset) }
                return@LaunchedEffect
            }
            modelInstance = loadedResult.instance
            assetStats = loadedResult.stats
            parsedMesh = loadedResult.parsedMesh
            appliedMeshMaterial = viewerState.meshMaterial
            appliedRenderMode = MeshRenderMode.Solid
            viewerState = viewerState.copy(loading = false, renderMode = MeshRenderMode.Solid)
        } catch (error: CancellationException) {
            if (loadedResult != null && modelInstance !== loadedResult.instance) {
                runCatching { modelLoader.destroyModel(loadedResult.instance.asset) }
            }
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

    // Re-tint or switch wireframe mode on parsed meshes instantaneously without re-reading disk files
    LaunchedEffect(parsedMesh, viewerState.meshMaterial, viewerState.renderMode) {
        val mesh = parsedMesh
        val materialChanged = mesh?.hasVertexColors == false && viewerState.meshMaterial != appliedMeshMaterial
        val modeChanged = viewerState.renderMode != appliedRenderMode
        if (mesh != null && (materialChanged || modeChanged)) {
            var rebuilt: ModelInstance? = null
            try {
                val glbBuffer = withContext(Dispatchers.Default) {
                    buildGlbBufferFromMesh(mesh, viewerState.meshMaterial, viewerState.renderMode)
                }
                rebuilt = modelLoader.createModelInstance(glbBuffer)
                if (!isActive) {
                    runCatching { modelLoader.destroyModel(rebuilt.asset) }
                    return@LaunchedEffect
                }
                renderedFramesAfterLoad = 0
                modelInstance = rebuilt
                appliedMeshMaterial = viewerState.meshMaterial
                appliedRenderMode = viewerState.renderMode
            } catch (error: CancellationException) {
                if (rebuilt != null && modelInstance !== rebuilt) {
                    runCatching { modelLoader.destroyModel(rebuilt.asset) }
                }
                throw error
            } catch (_: Throwable) {
                context.showFilionToast(modelViewerError)
            }
        }
    }

    // Drive glTF animation playback explicitly by index so pause and unnamed clips both work reliably
    LaunchedEffect(activeModelNode, modelInstance, viewerState.playAnimation, viewerState.activeAnimationIndex, assetStats) {
        val node = activeModelNode ?: return@LaunchedEffect
        val animCount = assetStats?.animationNames?.size ?: node.animationCount
        node.playingAnimations.keys.toList().forEach { idx ->
            runCatching { node.stopAnimation(idx) }
        }
        if (viewerState.playAnimation && animCount > 0) {
            val idx = viewerState.activeAnimationIndex.coerceIn(0, animCount - 1)
            runCatching { node.playAnimation(idx, loop = true) }
        }
    }

    // Capture a real 3D render thumbnail once with original unmodified lighting, then apply persisted lighting
    LaunchedEffect(reference, canonicalKey, modelInstance, viewerState.loading, viewerState.errorMessage) {
        if (!capturingOriginalThumbnail) return@LaunchedEffect
        if (!viewerState.loading && viewerState.errorMessage == null && modelInstance != null) {
            try {
                var waited = 0
                while (waited < 30 && (modelLoader.isLoading || modelLoader.progress < 1f || renderedFramesAfterLoad < 4)) {
                    delay(80L)
                    waited++
                }
                delay(140L)
                val backdropArgb = backgroundColor.toArgb()
                repeat(2) { attempt ->
                    val textureView = findTextureView(view.rootView)
                    val rawBitmap = runCatching { textureView?.bitmap }.getOrNull()
                    if (rawBitmap != null) {
                        val saved = try {
                            ModelThumbnailCache.saveFromTextureBitmap(
                                context = context,
                                canonicalKey = canonicalKey,
                                source = rawBitmap,
                                backdropColorArgb = backdropArgb
                            )
                        } finally {
                            rawBitmap.recycle()
                        }
                        if (saved) return@LaunchedEffect
                    }
                    if (attempt == 0) delay(350L)
                }
            } finally {
                capturingOriginalThumbnail = false
            }
        } else if (!viewerState.loading && viewerState.errorMessage != null) {
            capturingOriginalThumbnail = false
        }
    }

    val captureCurrentRender: () -> Bitmap? = {
        val textureView = findTextureView(view.rootView)
        val raw = runCatching { textureView?.bitmap }.getOrNull()
        if (raw != null) {
            compositeOverBackdrop(raw, backgroundColor.toArgb())
        } else {
            null
        }
    }

    val saveRenderSnapshot: () -> Unit = {
        val snapshot = captureCurrentRender()
        if (snapshot == null) {
            context.showFilionToast(resources.getString(R.string.model_viewer_snapshot_failed))
        } else {
            scope.launch {
                val base = title.substringBeforeLast('.').ifBlank { "Model" }
                val result = try {
                    CanvasExportHelper.saveToGallery(context, snapshot, baseName = "Render_$base")
                } finally {
                    snapshot.recycle()
                }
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
                renderInvalidator = renderInvalidator,
                cameraNode = cameraNode,
                cameraManipulator = cameraManipulator,
                isOpaque = false,
                environment = environment,
                mainLightNode = mainLightNode,
                fillLightNode = fillLightNode,
                autoFitContent = false,
                onFrame = {
                    latestApplyLighting()
                    if (!viewerState.loading &&
                        modelInstance != null &&
                        !modelLoader.isLoading &&
                        modelLoader.progress >= 1f &&
                        renderedFramesAfterLoad < 6
                    ) {
                        renderedFramesAfterLoad++
                    }
                },
                onGestureListener = rememberOnGestureListener(
                    onSingleTapConfirmed = { _, _ ->
                        if (viewerState.showcaseMode) {
                            showcaseExitHintVisible = !showcaseExitHintVisible
                        } else {
                            viewerState = viewerState.copy(
                                uiVisible = !viewerState.uiVisible,
                                activeControl = ModelViewerControl.None
                            )
                        }
                    },
                    onDoubleTap = { _, _ ->
                        haptics.tap()
                        resetView()
                    }
                )
            ) {
                val currentGlb = modelInstance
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
                            autoAnimate = false,
                            animationName = null,
                            scaleToUnits = 1.0f,
                            centerOrigin = Position(0f, 0f, 0f),
                            apply = {
                                if (activeModelNode !== this) {
                                    activeModelNode = this
                                }
                            }
                        )
                        val activeGrid = gridInstance
                        if (activeGrid != null) {
                            ModelNode(
                                modelInstance = activeGrid,
                                autoAnimate = false
                            )
                        }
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

            val stats = assetStats
            AnimatedVisibility(
                visible = viewerState.showDimensionsHud &&
                    viewerState.uiVisible &&
                    !viewerState.infoVisible &&
                    !playlistVisible &&
                    stats != null &&
                    stats.hasDimensions,
                enter = fadeIn(FilionMotion.rememberTween(180)),
                exit = fadeOut(FilionMotion.rememberTween(140)),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(top = 78.dp, start = 16.dp, end = 16.dp)
            ) {
                if (stats != null && stats.hasDimensions) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                        tonalElevation = 4.dp
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Straighten,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Column {
                                Text(
                                    text = formatMeshDimensions(
                                        stats.rawWidth ?: 0f,
                                        stats.rawHeight ?: 0f,
                                        stats.rawDepth ?: 0f
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (stats.hasPrintVolume) {
                                    Text(
                                        text = formatPrintEstimate(
                                            stats.volumeCubicUnits ?: 0f,
                                            stats.surfaceAreaSqUnits
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val exportGlbCallback: (() -> Unit)? = if (parsedMesh != null && !viewerState.loading && viewerState.errorMessage == null) {
                {
                    val mesh = parsedMesh
                    if (mesh != null) {
                        pendingExportSnapshot = mesh to viewerState.meshMaterial
                        val base = title.substringBeforeLast('.').ifBlank { "Model" }
                        exportGlbLauncher.launch("$base.glb")
                    }
                }
            } else null

            ModelViewerBottomOverlay(
                visible = viewerState.uiVisible && !viewerState.infoVisible && !playlistVisible,
                state = viewerState,
                animationNames = assetStats?.animationNames.orEmpty(),
                bookmarks = cameraBookmarks,
                supportsMeshModes = parsedMesh != null,
                supportsMeshMaterial = parsedMesh != null && parsedMesh?.hasVertexColors == false,
                hasDimensions = assetStats?.hasDimensions == true,
                onStateChange = { updated ->
                    if (updated.backgroundMode != viewerState.backgroundMode) {
                        onDefaultBackgroundChange(updated.backgroundMode)
                    }
                    val lightingChanged = updated.lightBrightness != viewerState.lightBrightness ||
                        updated.lightAzimuthDeg != viewerState.lightAzimuthDeg ||
                        updated.lightPreset != viewerState.lightPreset
                    if (lightingChanged) {
                        capturingOriginalThumbnail = false
                    }
                    if (updated.lightBrightness != viewerState.lightBrightness) {
                        preferences.viewerLightBrightness = updated.lightBrightness
                    }
                    if (updated.lightAzimuthDeg != viewerState.lightAzimuthDeg) {
                        preferences.viewerLightAzimuthDeg = updated.lightAzimuthDeg
                    }
                    if (updated.lightPreset != viewerState.lightPreset) {
                        preferences.viewerLightPreset = updated.lightPreset
                    }
                    viewerState = updated
                    if (lightingChanged) {
                        renderInvalidator.requestRender()
                    }
                },
                onSelectCameraPreset = applyCameraPreset,
                onSaveBookmark = saveCameraBookmark,
                onApplyBookmark = applyCameraBookmark,
                onDeleteBookmark = deleteCameraBookmark,
                onStartShowcase = enterShowcaseMode,
                onResetView = resetView,
                onSaveSnapshot = if (!viewerState.loading && viewerState.errorMessage == null) saveRenderSnapshot else null,
                onSketchView = if (!viewerState.loading && viewerState.errorMessage == null) sketchCurrentView else null,
                onExportGlb = exportGlbCallback,
                onShare = onShare,
                onOpenWith = onOpenWith,
                onOpenCanvas = onOpenCanvas,
                modifier = Modifier.align(Alignment.BottomCenter)
            )

            @OptIn(ExperimentalMaterial3ExpressiveApi::class)
            AnimatedVisibility(
                visible = viewerState.showcaseMode && showcaseExitHintVisible,
                enter = fadeIn(FilionMotion.rememberTween(180)),
                exit = fadeOut(FilionMotion.rememberTween(180)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        haptics.tap()
                        exitShowcaseMode()
                    },
                    shapes = ButtonDefaults.shapes()
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.model_viewer_exit_showcase))
                }
            }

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

private fun compositeOverBackdrop(raw: Bitmap, backdropArgb: Int): Bitmap {
    return try {
        val out = Bitmap.createBitmap(raw.width.coerceAtLeast(1), raw.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(out)
        canvas.drawColor(backdropArgb)
        canvas.drawBitmap(raw, 0f, 0f, null)
        out
    } finally {
        raw.recycle()
    }
}

internal data class StudioLightingParams(
    val mainIntensity: Float,
    val fillIntensity: Float,
    val iblIntensity: Float,
    val cameraAperture: Float,
    val cameraShutterSpeed: Float,
    val cameraIso: Float
)

/**
 * Computes continuous physically calibrated Filament lighting parameters where:
 * - 1.0f (100%) is the original unmodified baseline lighting
 * - < 1.0f (35%..99%) dims smoothly below original
 * - > 1.0f (101%..300%) boosts smoothly into studio lighting for dark PBR models
 */
internal fun computeStudioLightingParams(
    brightness: Float,
    preset: StudioLightPreset
): StudioLightingParams {
    val b = brightness.takeIf { it.isFinite() }?.coerceIn(0.10f, 3.0f) ?: 1.0f
    val fillPresetScale = preset.fillRatio / StudioLightPreset.Neutral.fillRatio
    return if (b <= 1.0f) {
        StudioLightingParams(
            mainIntensity = ORIGINAL_MAIN_LIGHT_INTENSITY * b,
            fillIntensity = ORIGINAL_FILL_LIGHT_INTENSITY * fillPresetScale * b,
            iblIntensity = ORIGINAL_IBL_INTENSITY * preset.iblRatio * b,
            cameraAperture = ORIGINAL_CAMERA_APERTURE,
            cameraShutterSpeed = CAMERA_SHUTTER_SPEED,
            cameraIso = (ORIGINAL_CAMERA_ISO * b.pow(1.4f)).coerceIn(8f, ORIGINAL_CAMERA_ISO)
        )
    } else {
        val t = ((b - 1.0f) / 2.0f).coerceIn(0f, 1f)
        val main = ORIGINAL_MAIN_LIGHT_INTENSITY + (MAX_MAIN_LIGHT_INTENSITY - ORIGINAL_MAIN_LIGHT_INTENSITY) * t
        val fill = (ORIGINAL_FILL_LIGHT_INTENSITY + (MAX_FILL_LIGHT_INTENSITY - ORIGINAL_FILL_LIGHT_INTENSITY) * t) * fillPresetScale
        val ibl = (ORIGINAL_IBL_INTENSITY + (MAX_IBL_INTENSITY - ORIGINAL_IBL_INTENSITY) * t) * preset.iblRatio
        val aperture = ORIGINAL_CAMERA_APERTURE + (BOOST_CAMERA_APERTURE - ORIGINAL_CAMERA_APERTURE) * (t * 1.5f).coerceIn(0f, 1f)
        val iso = (ORIGINAL_CAMERA_ISO * b.pow(1.9f)).coerceIn(ORIGINAL_CAMERA_ISO, 2400f)
        StudioLightingParams(
            mainIntensity = main,
            fillIntensity = fill,
            iblIntensity = ibl,
            cameraAperture = aperture,
            cameraShutterSpeed = CAMERA_SHUTTER_SPEED,
            cameraIso = iso
        )
    }
}

private const val ORIGINAL_MAIN_LIGHT_INTENSITY = 25_000f
private const val ORIGINAL_FILL_LIGHT_INTENSITY = 6_000f
private const val ORIGINAL_IBL_INTENSITY = 18_000f
private const val MAX_MAIN_LIGHT_INTENSITY = 255_000f
private const val MAX_FILL_LIGHT_INTENSITY = 135_000f
private const val MAX_IBL_INTENSITY = 165_000f
private const val ORIGINAL_CAMERA_APERTURE = 12.0f
private const val BOOST_CAMERA_APERTURE = 8.0f
private const val CAMERA_SHUTTER_SPEED = 0.008f
private const val ORIGINAL_CAMERA_ISO = 160f
private const val MAX_FRAME_DELTA_SECONDS = 0.05f
private const val CAMERA_HOME_Y = 0.22f
private const val CAMERA_HOME_Z = 2.5f
