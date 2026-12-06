package dev.qtremors.filion

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.StrictMode
import android.os.Trace
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import dev.qtremors.filion.about.AboutScreen
import dev.qtremors.filion.about.LicensesScreen
import dev.qtremors.filion.about.PrivacyScreen
import dev.qtremors.filion.canvas.ui.CanvasScreen
import dev.qtremors.filion.home.HomeScreen
import dev.qtremors.filion.settings.FilionPreferences
import dev.qtremors.filion.settings.FolderAddResult
import dev.qtremors.filion.settings.HomeViewMode
import dev.qtremors.filion.settings.SettingsScreen
import dev.qtremors.filion.settings.ThemeMode
import dev.qtremors.filion.settings.resolveDarkTheme
import dev.qtremors.filion.theme.FilionMotion
import dev.qtremors.filion.theme.FilionTheme
import dev.qtremors.filion.ui.showFilionToast
import dev.qtremors.filion.viewer.ModelViewerScreen
import dev.qtremors.filion.viewer.isSupportedModelFile
import dev.qtremors.filion.viewer.resolveModelMimeType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
class MainActivity : ComponentActivity() {
    private var incomingIntentTarget by mutableStateOf<ModelTarget?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        resolveModelTarget(intent)?.let { target ->
            incomingIntentTarget = target
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installDebugStrictMode()
        val splashScreen = traceStartupSection("Filion.installSplashScreen") {
            installSplashScreen()
        }
        traceStartupSection("Filion.activityOnCreate") {
            super.onCreate(savedInstanceState)
        }

        enableEdgeToEdge()

        if (savedInstanceState == null) {
            incomingIntentTarget = resolveModelTarget(intent)
        }
        val preferences = FilionPreferences(applicationContext)

        var keepSplashScreen = true
        var preloadedModels by mutableStateOf<List<ModelTarget>>(emptyList())
        var preloadedFolders by mutableStateOf<List<FolderItem>>(emptyList())
        var preloadedRecents by mutableStateOf<List<ModelTarget>>(emptyList())
        var initialScanDone by mutableStateOf(false)

        lifecycleScope.launch {
            val themeDeferred = async(Dispatchers.IO) {
                preferences.themeMode
                preferences.themeAccent
                preferences.dynamicColor
            }
            val foldersDeferred = async(Dispatchers.IO) {
                loadSavedFolders(applicationContext)
            }
            val scanDeferred = async(Dispatchers.IO) {
                scanLocalGlbFiles(applicationContext)
            }
            val recentsDeferred = async(Dispatchers.IO) {
                preferences.recentModels()
            }
            try {
                traceStartupSection("Filion.splashPreload") {
                    withTimeoutOrNull(2000L) {
                        themeDeferred.await()
                        preloadedFolders = foldersDeferred.await()
                        preloadedModels = scanDeferred.await()
                        preloadedRecents = recentsDeferred.await()
                        initialScanDone = true
                    }
                }
            } finally {
                keepSplashScreen = false
            }
            // If splash timed out before scan finished, await the SAME in-flight jobs without rescanning
            if (!initialScanDone) {
                preloadedFolders = foldersDeferred.await()
                preloadedModels = scanDeferred.await()
                preloadedRecents = recentsDeferred.await()
                initialScanDone = true
            }
        }
        splashScreen.setKeepOnScreenCondition { keepSplashScreen }

        setContent {
            val context = LocalContext.current
            var themeMode by remember { mutableStateOf(preferences.themeMode) }
            var themeAccent by remember { mutableStateOf(preferences.themeAccent) }
            var dynamicColor by remember { mutableStateOf(preferences.dynamicColor) }
            var hapticsEnabled by remember { mutableStateOf(preferences.hapticsEnabled) }
            var defaultViewerBackground by remember { mutableStateOf(preferences.defaultViewerBackground) }
            var canvasHapticsLevel by remember { mutableStateOf(preferences.canvasHapticsLevel) }
            var canvasPinTopToolbar by remember { mutableStateOf(preferences.canvasPinTopToolbar) }
            var canvasProgressiveBlur by remember { mutableStateOf(preferences.canvasProgressiveBlur) }
            var canvasStylusOnlyMode by remember { mutableStateOf(preferences.canvasStylusOnlyMode) }
            var modelSortOrder by remember { mutableStateOf(preferences.modelSortOrder) }
            var homeViewMode by remember { mutableStateOf(preferences.homeViewMode) }
            var favoriteModelKeys by remember { mutableStateOf(preferences.favoriteModelKeys()) }
            var modelCollections by remember { mutableStateOf(preferences.modelCollections()) }
            val dynamicColorAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            val systemDark = isSystemInDarkTheme()
            val screenWidthDp = LocalConfiguration.current.screenWidthDp
            val adaptiveGridColumns = when {
                screenWidthDp >= 840 -> 4
                screenWidthDp >= 600 -> 3
                else -> 2
            }

            FilionTheme(
                themeMode = themeMode,
                themeAccent = themeAccent,
                dynamicColor = dynamicColor,
                hapticsEnabled = hapticsEnabled,
                darkTheme = systemDark
            ) {
                var activeTarget by rememberSaveable(stateSaver = ModelTargetSaver) {
                    mutableStateOf<ModelTarget?>(null)
                }
                var pendingCanvasUnderlay by remember { mutableStateOf<Bitmap?>(null) }
                var pendingCanvasUnderlayTitle by remember { mutableStateOf<String?>(null) }
                var viewerPlaylist by remember { mutableStateOf<List<ModelTarget>>(emptyList()) }
                var localModels by remember { mutableStateOf(preloadedModels) }
                var savedFolderItems by remember {
                    mutableStateOf(
                        preloadedFolders.ifEmpty {
                            preferences.folders().map { uri ->
                                FolderItem(
                                    uri = uri,
                                    displayName = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':')
                                        ?.ifBlank { "Folder" } ?: "Folder"
                                )
                            }
                        }
                    )
                }
                var recentModels by remember { mutableStateOf(preferences.recentModels()) }
                var isRefreshingModels by remember { mutableStateOf(false) }
                var refreshJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
                var destinationStack by rememberSaveable(stateSaver = DestinationStackSaver) {
                    mutableStateOf(listOf(AppDestination.HOME))
                }

                // Hoisted Home UI state so scroll, search, filter, and last-viewed item persist across navigation
                val homeListState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
                val homeTopAppBarState = rememberTopAppBarState()
                var homeSearchActive by rememberSaveable { mutableStateOf(false) }
                var homeSearchQuery by rememberSaveable { mutableStateOf("") }
                var homeShouldFocusSearch by remember { mutableStateOf(false) }
                var homeSelectedFolderUri by rememberSaveable { mutableStateOf<String?>(null) }
                var homeSelectedCollectionId by rememberSaveable { mutableStateOf<String?>(null) }
                var homeSelectedFormatBadge by rememberSaveable { mutableStateOf<String?>(null) }
                var homeShowFavoritesOnly by rememberSaveable { mutableStateOf(false) }
                var lastViewedModelKey by rememberSaveable { mutableStateOf<String?>(incomingIntentTarget?.canonicalKey) }

                val openModelTarget: (ModelTarget, List<ModelTarget>) -> Unit = { target, playlist ->
                    val previousRecents = preferences.recentModels()
                    preferences.addRecentModel(target)
                    val updatedRecents = preferences.recentModels()
                    val retainedKeys = updatedRecents.mapTo(HashSet(updatedRecents.size)) { it.canonicalKey }
                    val scannedFolderUris = preferences.folders().mapTo(HashSet()) { it.toString() }
                    previousRecents.forEach { old ->
                        if (old.canonicalKey !in retainedKeys &&
                            old.rootFolderUri.isBlank() &&
                            old.uri.toString() !in scannedFolderUris &&
                            old.uri.scheme == "content"
                        ) {
                            runCatching {
                                contentResolver.releasePersistableUriPermission(
                                    old.uri,
                                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                                )
                            }
                        }
                    }
                    recentModels = updatedRecents
                    lastViewedModelKey = target.canonicalKey
                    viewerPlaylist = playlist
                    activeTarget = target
                }

                LaunchedEffect(incomingIntentTarget) {
                    val incoming = incomingIntentTarget ?: return@LaunchedEffect
                    incomingIntentTarget = null
                    if (destinationStack.last() == AppDestination.CANVAS) {
                        destinationStack = destinationStack.pop()
                    }
                    openModelTarget(incoming, localModels)
                }

                LaunchedEffect(preloadedModels, preloadedFolders, preloadedRecents, initialScanDone) {
                    if (initialScanDone || preloadedModels.isNotEmpty()) {
                        localModels = preloadedModels
                    }
                    if (initialScanDone || preloadedFolders.isNotEmpty()) {
                        savedFolderItems = preloadedFolders
                    }
                    if (initialScanDone || preloadedRecents.isNotEmpty()) {
                        recentModels = preloadedRecents
                    }
                }

                val activeScreen = when {
                    destinationStack.last() == AppDestination.CANVAS -> ActiveScreen.Canvas
                    activeTarget != null -> ActiveScreen.Viewer(activeTarget!!)
                    else -> ActiveScreen.NavDestination(destinationStack.last())
                }

                BackHandler(enabled = activeScreen is ActiveScreen.NavDestination && destinationStack.size > 1) {
                    destinationStack = destinationStack.pop()
                }

                val pickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument(),
                    onResult = { uri ->
                        if (uri != null) {
                            runCatching {
                                contentResolver.takePersistableUriPermission(
                                    uri,
                                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                                )
                            }
                            val displayName = queryColumn(uri, OpenableColumns.DISPLAY_NAME) { cursor, index -> cursor.getString(index) }
                                ?: uri.lastPathSegment
                                ?: "Model.glb"
                            val mimeType = contentResolver.getType(uri) ?: "model/gltf-binary"
                            val isSupported = isSupportedModelFile(displayName, mimeType) ||
                                mimeType == "application/octet-stream"
                            if (isSupported) {
                                val sizeBytes = queryColumn(uri, OpenableColumns.SIZE) { cursor, index -> cursor.getLong(index) } ?: 0L
                                val resolvedMime = resolveModelMimeType(displayName, mimeType)
                                val target = ModelTarget(
                                    uri = uri,
                                    displayName = displayName,
                                    mimeType = resolvedMime,
                                    sizeBytes = sizeBytes,
                                    folderName = "External",
                                    canonicalKey = canonicalKeyForUri(uri)
                                )
                                openModelTarget(target, localModels)
                            } else {
                                showFilionToast(getString(R.string.only_glb_supported))
                            }
                        }
                    }
                )

                val refreshLocalModels: () -> Unit = {
                    refreshJob?.cancel()
                    refreshJob = lifecycleScope.launch(Dispatchers.IO) {
                        withContext(Dispatchers.Main) { isRefreshingModels = true }
                        try {
                            val folders = loadSavedFolders(context)
                            val files = scanLocalGlbFiles(context)
                            val recents = preferences.recentModels()
                            withContext(Dispatchers.Main) {
                                savedFolderItems = folders
                                localModels = files
                                recentModels = recents
                            }
                        } finally {
                            withContext(Dispatchers.Main) { isRefreshingModels = false }
                        }
                    }
                }

                val folderPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocumentTree(),
                    onResult = { uri ->
                        if (uri != null) {
                            runCatching {
                                contentResolver.takePersistableUriPermission(
                                    uri,
                                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                                )
                                val previousFolders = preferences.folders()
                                val result = preferences.addFolder(uri)
                                val currentFolderSet = preferences.folders().mapTo(HashSet()) { it.toString() }
                                previousFolders.forEach { oldUri ->
                                    if (oldUri.toString() !in currentFolderSet) {
                                        runCatching {
                                            contentResolver.releasePersistableUriPermission(
                                                oldUri,
                                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                                            )
                                        }
                                    }
                                }
                                when (result) {
                                    FolderAddResult.ADDED -> Unit
                                    FolderAddResult.ALREADY_EXISTS -> {
                                        showFilionToast(getString(R.string.folder_already_added))
                                    }
                                    FolderAddResult.COVERED_BY_PARENT -> {
                                        showFilionToast(getString(R.string.folder_already_covered))
                                    }
                                    FolderAddResult.REPLACED_CHILDREN -> {
                                        showFilionToast(getString(R.string.folder_subsumed_existing))
                                    }
                                }
                                refreshLocalModels()
                            }.onFailure { e ->
                                showFilionToast(
                                    getString(
                                        R.string.folder_permission_failed,
                                        e.localizedMessage ?: getString(R.string.unsupported_request)
                                    )
                                )
                            }
                        }
                    }
                )

                // Keep active model visible in Home when cycling models inside the 3D Viewer
                val syncHomeScrollToTarget: (ModelTarget, List<ModelTarget>) -> Unit = { target, playlist ->
                    val idx = playlist.indexOfFirst { it.canonicalKey == target.canonicalKey }
                    if (idx >= 0) {
                        val headerOffset = if (homeSearchActive) {
                            1
                        } else {
                            (if (savedFolderItems.isNotEmpty() || localModels.isNotEmpty()) 1 else 0) +
                                (if (recentModels.isNotEmpty()) 1 else 0) + 1
                        }
                        val rowIndex = if (homeViewMode == HomeViewMode.GRID) idx / adaptiveGridColumns else idx
                        lifecycleScope.launch {
                            homeListState.scrollToItem((rowIndex + headerOffset).coerceAtLeast(0))
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AnimatedContent(
                        targetState = activeScreen,
                        contentKey = { screen ->
                            when (screen) {
                                is ActiveScreen.Viewer -> "viewer"
                                ActiveScreen.Canvas -> "canvas"
                                is ActiveScreen.NavDestination -> screen.destination
                            }
                        },
                        transitionSpec = {
                            val depth: (ActiveScreen) -> Int = { s ->
                                when (s) {
                                    is ActiveScreen.NavDestination -> when (s.destination) {
                                        AppDestination.HOME -> 0
                                        AppDestination.SETTINGS -> 1
                                        AppDestination.ABOUT -> 2
                                        AppDestination.PRIVACY -> 3
                                        AppDestination.LICENSES -> 3
                                        AppDestination.CANVAS -> 1
                                    }
                                    is ActiveScreen.Viewer -> 2
                                    ActiveScreen.Canvas -> 2
                                }
                            }
                            if (FilionMotion.reducedMotion) {
                                fadeIn(FilionMotion.tweenSpec(0)) togetherWith fadeOut(FilionMotion.tweenSpec(0))
                            } else if (depth(targetState) >= depth(initialState)) {
                                (slideInHorizontally(
                                    initialOffsetX = { it / 4 },
                                    animationSpec = FilionMotion.spatialSpring()
                                ) + fadeIn(FilionMotion.tweenSpec(180, delayMillis = 30))) togetherWith
                                    (scaleOut(
                                        targetScale = 0.96f,
                                        animationSpec = FilionMotion.spatialSpring()
                                    ) + fadeOut(FilionMotion.tweenSpec(160)))
                            } else {
                                (scaleIn(
                                    initialScale = 0.96f,
                                    animationSpec = FilionMotion.spatialSpring()
                                ) + fadeIn(FilionMotion.tweenSpec(180))) togetherWith
                                    (slideOutHorizontally(
                                        targetOffsetX = { it },
                                        animationSpec = FilionMotion.spatialSpring()
                                    ) + fadeOut(FilionMotion.tweenSpec(160)))
                            }
                        },
                        label = "activeScreenTransition"
                    ) { screen ->
                        when (screen) {
                            ActiveScreen.Canvas -> CanvasScreen(
                                onNavigateBack = {
                                    pendingCanvasUnderlay?.let { bmp ->
                                        if (!bmp.isRecycled) bmp.recycle()
                                    }
                                    pendingCanvasUnderlay = null
                                    pendingCanvasUnderlayTitle = null
                                    destinationStack = destinationStack.pop()
                                },
                                isDarkTheme = themeMode.resolveDarkTheme(systemDark),
                                isOledTheme = themeMode == ThemeMode.OLED,
                                pendingUnderlayBitmap = pendingCanvasUnderlay,
                                pendingUnderlayTitle = pendingCanvasUnderlayTitle,
                                onPendingUnderlayConsumed = {
                                    pendingCanvasUnderlay = null
                                    pendingCanvasUnderlayTitle = null
                                },
                                hapticsLevel = canvasHapticsLevel,
                                onHapticsLevelChange = { level ->
                                    preferences.canvasHapticsLevel = level
                                    canvasHapticsLevel = level
                                },
                                pinTopToolbar = canvasPinTopToolbar,
                                onPinTopToolbarChange = { pinned ->
                                    preferences.canvasPinTopToolbar = pinned
                                    canvasPinTopToolbar = pinned
                                },
                                progressiveBlur = canvasProgressiveBlur,
                                onProgressiveBlurChange = { enabled ->
                                    preferences.canvasProgressiveBlur = enabled
                                    canvasProgressiveBlur = enabled
                                },
                                stylusOnlyMode = canvasStylusOnlyMode,
                                onStylusOnlyModeChange = { enabled ->
                                    preferences.canvasStylusOnlyMode = enabled
                                    canvasStylusOnlyMode = enabled
                                }
                            )
                            is ActiveScreen.Viewer -> {
                                val currentIdx = viewerPlaylist.indexOfFirst {
                                    it.canonicalKey == screen.target.canonicalKey
                                }
                                val hasPrev = currentIdx > 0
                                val hasNext = currentIdx >= 0 && currentIdx < viewerPlaylist.lastIndex
                                val posLabel = if (currentIdx >= 0 && viewerPlaylist.size > 1) {
                                    getString(R.string.model_viewer_position, currentIdx + 1, viewerPlaylist.size)
                                } else {
                                    null
                                }
                                ModelViewerScreen(
                                    reference = screen.target.uri.toString(),
                                    title = screen.target.displayName,
                                    sizeBytes = screen.target.sizeBytes,
                                    mimeType = screen.target.mimeType,
                                    folderName = screen.target.folderName,
                                    canonicalKey = screen.target.canonicalKey,
                                    defaultBackground = defaultViewerBackground,
                                    onDefaultBackgroundChange = { bg ->
                                        preferences.defaultViewerBackground = bg
                                        defaultViewerBackground = bg
                                    },
                                    onNavigateBack = { activeTarget = null },
                                    onShare = { shareTarget(screen.target) },
                                    onOpenWith = { openTargetWithChooser(screen.target) },
                                    onOpenCanvas = {
                                        destinationStack = destinationStack.push(AppDestination.CANVAS)
                                    },
                                    onSketchSnapshot = { bitmap ->
                                        pendingCanvasUnderlay = bitmap
                                        pendingCanvasUnderlayTitle = screen.target.displayName.substringBeforeLast('.')
                                        destinationStack = destinationStack.push(AppDestination.CANVAS)
                                    },
                                    positionLabel = posLabel,
                                    isFavorite = screen.target.canonicalKey in favoriteModelKeys,
                                    onToggleFavorite = {
                                        preferences.toggleFavoriteModel(screen.target.canonicalKey)
                                        favoriteModelKeys = preferences.favoriteModelKeys()
                                    },
                                    playlist = viewerPlaylist,
                                    currentModelKey = screen.target.canonicalKey,
                                    favoriteModelKeys = favoriteModelKeys,
                                    onSelectPlaylistModel = { chosen ->
                                        openModelTarget(chosen, viewerPlaylist)
                                        syncHomeScrollToTarget(chosen, viewerPlaylist)
                                    },
                                    hasPrevious = hasPrev,
                                    hasNext = hasNext,
                                    onPreviousModel = if (hasPrev) {
                                        {
                                            val prev = viewerPlaylist[currentIdx - 1]
                                            openModelTarget(prev, viewerPlaylist)
                                            syncHomeScrollToTarget(prev, viewerPlaylist)
                                        }
                                    } else null,
                                    onNextModel = if (hasNext) {
                                        {
                                            val next = viewerPlaylist[currentIdx + 1]
                                            openModelTarget(next, viewerPlaylist)
                                            syncHomeScrollToTarget(next, viewerPlaylist)
                                        }
                                    } else null,
                                    onLoadError = { error ->
                                        if (error is SecurityException) {
                                            preferences.removeRecentModel(screen.target.uri)
                                            recentModels = preferences.recentModels()
                                        }
                                    }
                                )
                            }
                            is ActiveScreen.NavDestination -> when (screen.destination) {
                                AppDestination.HOME -> HomeScreen(
                                    localModels = localModels,
                                    folders = savedFolderItems,
                                    recentModels = recentModels,
                                    onSelectFile = { pickerLauncher.launch(arrayOf("*/*")) },
                                    onSelectLocalModel = openModelTarget,
                                    onAddFolder = { folderPickerLauncher.launch(null) },
                                    onOpenSettings = {
                                        destinationStack = destinationStack.push(AppDestination.SETTINGS)
                                    },
                                    onRefresh = refreshLocalModels,
                                    onClearRecentModels = {
                                        preferences.clearRecentModels()
                                        recentModels = emptyList()
                                    },
                                    onOpenCanvas = {
                                        destinationStack = destinationStack.push(AppDestination.CANVAS)
                                    },
                                    isRefreshing = isRefreshingModels,
                                    isInitialLoading = !initialScanDone,
                                    listState = homeListState,
                                    topAppBarState = homeTopAppBarState,
                                    isSearchActive = homeSearchActive,
                                    onSearchActiveChange = { active ->
                                        homeSearchActive = active
                                        homeShouldFocusSearch = active
                                    },
                                    searchQuery = homeSearchQuery,
                                    onSearchQueryChange = { homeSearchQuery = it },
                                    shouldFocusSearch = homeShouldFocusSearch,
                                    onSearchFocused = { homeShouldFocusSearch = false },
                                    selectedFolderUri = homeSelectedFolderUri,
                                    onSelectedFolderUriChange = { homeSelectedFolderUri = it },
                                    collections = modelCollections,
                                    selectedCollectionId = homeSelectedCollectionId,
                                    onSelectedCollectionIdChange = { homeSelectedCollectionId = it },
                                    selectedFormatBadge = homeSelectedFormatBadge,
                                    onSelectedFormatBadgeChange = { homeSelectedFormatBadge = it },
                                    onCreateCollection = { name, keys ->
                                        preferences.createCollection(name, keys)
                                        modelCollections = preferences.modelCollections()
                                    },
                                    onRenameCollection = { id, newName ->
                                        modelCollections = preferences.renameCollection(id, newName)
                                    },
                                    onDeleteCollection = { id ->
                                        modelCollections = preferences.deleteCollection(id)
                                    },
                                    onToggleModelInCollection = { colId, key ->
                                        modelCollections = preferences.toggleModelInCollection(colId, key)
                                    },
                                    onAddModelsToCollection = { colId, keys ->
                                        modelCollections = preferences.addModelsToCollection(colId, keys)
                                    },
                                    onBatchSetFavorite = { keys, fav ->
                                        preferences.setFavoriteModels(keys, fav)
                                        favoriteModelKeys = preferences.favoriteModelKeys()
                                    },
                                    onShareMultipleModels = { targets -> shareMultipleTargets(targets) },
                                    sortOrder = modelSortOrder,
                                    onSortOrderChange = { order ->
                                        preferences.modelSortOrder = order
                                        modelSortOrder = order
                                    },
                                    viewMode = homeViewMode,
                                    onViewModeChange = { mode ->
                                        preferences.homeViewMode = mode
                                        homeViewMode = mode
                                    },
                                    favoriteModelKeys = favoriteModelKeys,
                                    showFavoritesOnly = homeShowFavoritesOnly,
                                    onShowFavoritesOnlyChange = { homeShowFavoritesOnly = it },
                                    onToggleFavorite = { model ->
                                        preferences.toggleFavoriteModel(model.canonicalKey)
                                        favoriteModelKeys = preferences.favoriteModelKeys()
                                    },
                                    onRemoveRecentModel = { recent ->
                                        preferences.removeRecentModel(recent)
                                        recentModels = preferences.recentModels()
                                    },
                                    onShareModel = { model -> shareTarget(model) },
                                    onOpenModelWith = { model -> openTargetWithChooser(model) },
                                    lastViewedModelKey = lastViewedModelKey
                                )
                                AppDestination.CANVAS -> Unit
                                AppDestination.SETTINGS -> SettingsScreen(
                                    themeMode = themeMode,
                                    themeAccent = themeAccent,
                                    dynamicColor = dynamicColor,
                                    dynamicColorAvailable = dynamicColorAvailable,
                                    hapticsEnabled = hapticsEnabled,
                                    defaultViewerBackground = defaultViewerBackground,
                                    folders = savedFolderItems,
                                    canvasHapticsLevel = canvasHapticsLevel,
                                    canvasPinTopToolbar = canvasPinTopToolbar,
                                    canvasProgressiveBlur = canvasProgressiveBlur,
                                    canvasStylusOnlyMode = canvasStylusOnlyMode,
                                    onThemeModeChange = { mode ->
                                        preferences.themeMode = mode
                                        themeMode = mode
                                    },
                                    onThemeAccentChange = { accent ->
                                        preferences.themeAccent = accent
                                        themeAccent = accent
                                        if (dynamicColor) {
                                            preferences.dynamicColor = false
                                            dynamicColor = false
                                        }
                                    },
                                    onDynamicColorChange = { enabled ->
                                        preferences.dynamicColor = enabled
                                        dynamicColor = enabled
                                    },
                                    onHapticsEnabledChange = { enabled ->
                                        preferences.hapticsEnabled = enabled
                                        hapticsEnabled = enabled
                                    },
                                    onDefaultViewerBackgroundChange = { bg ->
                                        preferences.defaultViewerBackground = bg
                                        defaultViewerBackground = bg
                                    },
                                    onCanvasHapticsLevelChange = { level ->
                                        preferences.canvasHapticsLevel = level
                                        canvasHapticsLevel = level
                                    },
                                    onCanvasPinTopToolbarChange = { pinned ->
                                        preferences.canvasPinTopToolbar = pinned
                                        canvasPinTopToolbar = pinned
                                    },
                                    onCanvasProgressiveBlurChange = { enabled ->
                                        preferences.canvasProgressiveBlur = enabled
                                        canvasProgressiveBlur = enabled
                                    },
                                    onCanvasStylusOnlyModeChange = { enabled ->
                                        preferences.canvasStylusOnlyMode = enabled
                                        canvasStylusOnlyMode = enabled
                                    },
                                    onAddFolder = { folderPickerLauncher.launch(null) },
                                    onRemoveFolder = { uri ->
                                        preferences.removeFolder(uri)
                                        runCatching {
                                            contentResolver.releasePersistableUriPermission(
                                                uri,
                                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                                            )
                                        }
                                        refreshLocalModels()
                                    },
                                    onOpenAbout = {
                                        destinationStack = destinationStack.push(AppDestination.ABOUT)
                                    },
                                    onNavigateBack = { destinationStack = destinationStack.pop() }
                                )
                                AppDestination.ABOUT -> AboutScreen(
                                    onOpenLicenses = {
                                        destinationStack = destinationStack.push(AppDestination.LICENSES)
                                    },
                                    onOpenPrivacy = {
                                        destinationStack = destinationStack.push(AppDestination.PRIVACY)
                                    },
                                    onNavigateBack = { destinationStack = destinationStack.pop() }
                                )
                                AppDestination.PRIVACY -> PrivacyScreen(
                                    onNavigateBack = { destinationStack = destinationStack.pop() }
                                )
                                AppDestination.LICENSES -> LicensesScreen(
                                    onNavigateBack = { destinationStack = destinationStack.pop() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun resolveModelTarget(intent: Intent): ModelTarget? {
        if (intent.action != Intent.ACTION_VIEW && intent.action != Intent.ACTION_SEND) return null
        val uri = intent.data
            ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
            ?: return null
        runCatching {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val displayName = queryColumn(uri, OpenableColumns.DISPLAY_NAME) { cursor, index -> cursor.getString(index) }
            ?: uri.lastPathSegment
            ?: "Model.glb"
        val rawMime = intent.type?.takeIf { it != "*/*" } ?: contentResolver.getType(uri)
        val mimeType = resolveModelMimeType(displayName, rawMime)
        val sizeBytes = queryColumn(uri, OpenableColumns.SIZE) { cursor, index -> cursor.getLong(index) } ?: 0L

        return ModelTarget(
            uri = uri,
            displayName = displayName,
            mimeType = mimeType,
            sizeBytes = sizeBytes,
            folderName = "External",
            canonicalKey = canonicalKeyForUri(uri)
        )
    }

    private fun resolveShareableUri(uri: Uri): Uri {
        if (uri.scheme.equals("file", ignoreCase = true)) {
            val filePath = uri.path ?: return uri
            val file = File(filePath)
            return runCatching {
                FileProvider.getUriForFile(this, "${BuildConfig.APPLICATION_ID}.fileprovider", file)
            }.getOrDefault(uri)
        }
        return uri
    }

    private fun shareTarget(target: ModelTarget) {
        val shareUri = resolveShareableUri(target.uri)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = target.mimeType
            putExtra(Intent.EXTRA_STREAM, shareUri)
            clipData = ClipData.newUri(contentResolver, target.displayName, shareUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            startActivity(Intent.createChooser(sendIntent, getString(R.string.share)))
        } catch (_: ActivityNotFoundException) {
            showFilionToast(getString(R.string.no_app_found))
        } catch (_: SecurityException) {
            showFilionToast(getString(R.string.no_app_found))
        }
    }

    private fun shareMultipleTargets(targets: List<ModelTarget>) {
        if (targets.isEmpty()) return
        if (targets.size == 1) {
            shareTarget(targets.first())
            return
        }
        val shareUris = ArrayList<Uri>(targets.map { resolveShareableUri(it.uri) })
        val clip = ClipData.newUri(contentResolver, targets.first().displayName, shareUris.first()).apply {
            for (i in 1 until shareUris.size) {
                addItem(ClipData.Item(shareUris[i]))
            }
        }
        val sendIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "*/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, shareUris)
            clipData = clip
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            startActivity(Intent.createChooser(sendIntent, getString(R.string.share)))
        } catch (_: ActivityNotFoundException) {
            showFilionToast(getString(R.string.no_app_found))
        } catch (_: SecurityException) {
            showFilionToast(getString(R.string.no_app_found))
        }
    }

    private fun openTargetWithChooser(target: ModelTarget) {
        val shareUri = resolveShareableUri(target.uri)
        val openIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(shareUri, target.mimeType)
            clipData = ClipData.newUri(contentResolver, target.displayName, shareUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            startActivity(Intent.createChooser(openIntent, getString(R.string.image_gallery_open_with)))
        } catch (_: ActivityNotFoundException) {
            showFilionToast(getString(R.string.no_app_found))
        } catch (_: SecurityException) {
            showFilionToast(getString(R.string.no_app_found))
        }
    }

    private fun <T> queryColumn(uri: Uri, column: String, read: (Cursor, Int) -> T): T? =
        runCatching {
            contentResolver.query(uri, arrayOf(column), null, null, null)?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val index = cursor.getColumnIndex(column)
                if (index < 0 || cursor.isNull(index)) null else read(cursor, index)
            }
        }.getOrNull()

    private fun installDebugStrictMode() {
        if (!BuildConfig.DEBUG) return

        StrictMode.setThreadPolicy(
            StrictMode.ThreadPolicy.Builder()
                .detectDiskReads()
                .detectDiskWrites()
                .detectNetwork()
                .penaltyLog()
                .build()
        )
        StrictMode.setVmPolicy(
            StrictMode.VmPolicy.Builder()
                .detectLeakedClosableObjects()
                .detectActivityLeaks()
                .penaltyLog()
                .build()
        )
    }

    private inline fun <T> traceStartupSection(name: String, block: () -> T): T {
        Trace.beginSection(name)
        return try {
            block()
        } finally {
            Trace.endSection()
        }
    }
}

private fun getFolderDisplayName(context: Context, uri: Uri): String {
    if (uri.scheme == "file") {
        return uri.lastPathSegment ?: "Local Folder"
    }
    return runCatching {
        val documentId = DocumentsContract.getTreeDocumentId(uri)
        val documentUri = DocumentsContract.buildDocumentUriUsingTree(uri, documentId)
        context.contentResolver.query(documentUri, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                cursor.getString(0)
            } else null
        }
    }.getOrNull() ?: uri.lastPathSegment ?: "Storage Folder"
}

private fun loadSavedFolders(context: Context): List<FolderItem> {
    val uris = FilionPreferences(context).folders()
    return uris.map { uri ->
        FolderItem(uri, getFolderDisplayName(context, uri))
    }
}

private suspend fun scanLocalGlbFiles(context: Context): List<ModelTarget> {
    val results = mutableListOf<ModelTarget>()

    // App-specific external files dir (always accessible)
    val appExtDir = context.getExternalFilesDir(null)
    if (appExtDir != null) {
        scanFileDirectory(appExtDir, "App Storage", results)
    }

    // Saved tree URIs
    val savedFolders = FilionPreferences(context).folders()
    for (treeUri in savedFolders) {
        currentCoroutineContext().ensureActive()
        val folderName = getFolderDisplayName(context, treeUri)
        runCatching {
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            scanTreeUri(context, treeUri, docId, folderName, results)
        }
    }

    return results.distinctBy { it.canonicalKey }
}

private suspend fun scanFileDirectory(dir: File, folderName: String, list: MutableList<ModelTarget>, depth: Int = 0) {
    if (depth > 2) return
    currentCoroutineContext().ensureActive()
    val files = dir.listFiles() ?: return
    for (file in files) {
        currentCoroutineContext().ensureActive()
        if (file.isDirectory) {
            if (!file.name.startsWith(".") && file.name != "Android") {
                scanFileDirectory(file, file.name, list, depth + 1)
            }
        } else if (isSupportedModelFile(file.name)) {
            val uri = Uri.fromFile(file)
            val resolvedMime = resolveModelMimeType(file.name)
            list.add(
                ModelTarget(
                    uri = uri,
                    displayName = file.name,
                    mimeType = resolvedMime,
                    sizeBytes = file.length(),
                    folderName = folderName,
                    canonicalKey = canonicalKeyForUri(uri)
                )
            )
        }
    }
}

private suspend fun scanTreeUri(
    context: Context,
    treeUri: Uri,
    documentId: String,
    currentFolderName: String,
    results: MutableList<ModelTarget>,
    depth: Int = 0
) {
    if (depth > 2) return
    currentCoroutineContext().ensureActive()
    val contentResolver = context.contentResolver
    val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, documentId)
    val projection = arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_MIME_TYPE,
        DocumentsContract.Document.COLUMN_SIZE
    )

    runCatching {
        contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
            val sizeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
            if (idCol < 0) return@use

            while (cursor.moveToNext()) {
                currentCoroutineContext().ensureActive()
                val childId = if (!cursor.isNull(idCol)) cursor.getString(idCol) else continue
                val name = if (nameCol >= 0 && !cursor.isNull(nameCol)) cursor.getString(nameCol) else "unnamed"
                val mimeType = if (mimeCol >= 0 && !cursor.isNull(mimeCol)) cursor.getString(mimeCol) else ""
                val size = if (sizeCol >= 0 && !cursor.isNull(sizeCol)) cursor.getLong(sizeCol) else 0L

                if (mimeType == DocumentsContract.Document.MIME_TYPE_DIR) {
                    if (!name.startsWith(".")) {
                        scanTreeUri(context, treeUri, childId, name, results, depth + 1)
                    }
                } else if (isSupportedModelFile(name, mimeType)) {
                    val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                    val authority = treeUri.authority ?: "content"
                    val resolvedMime = resolveModelMimeType(name, mimeType)
                    results.add(
                        ModelTarget(
                            uri = fileUri,
                            displayName = name,
                            mimeType = resolvedMime,
                            sizeBytes = size,
                            folderName = currentFolderName,
                            canonicalKey = "$authority:$childId",
                            rootFolderUri = treeUri.toString()
                        )
                    )
                }
            }
        }
    }
}

internal fun canonicalKeyForUri(uri: Uri): String {
    if (uri.scheme.equals("file", ignoreCase = true)) {
        val path = uri.path
        if (!path.isNullOrBlank()) {
            val canonical = runCatching { File(path).canonicalPath }.getOrDefault(path)
            return "file:$canonical"
        }
    }
    if (uri.scheme.equals("content", ignoreCase = true)) {
        val docId = runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull()
        if (!docId.isNullOrBlank()) {
            val authority = uri.authority ?: "content"
            return "$authority:$docId"
        }
    }
    return uri.toString()
}

private val DestinationStackSaver = listSaver<List<AppDestination>, String>(
    save = { stack -> stack.map { it.name } },
    restore = { names ->
        val restored = names.mapNotNull { name ->
            AppDestination.entries.firstOrNull { it.name == name }
        }
        restored.ifEmpty { listOf(AppDestination.HOME) }
    }
)

private val ModelTargetSaver = listSaver<ModelTarget?, Any>(
    save = { target ->
        if (target == null) {
            emptyList()
        } else {
            listOf(
                target.uri.toString(),
                target.displayName,
                target.mimeType,
                target.sizeBytes,
                target.folderName,
                target.canonicalKey,
                target.lastOpenedTimestamp,
                target.rootFolderUri
            )
        }
    },
    restore = { items ->
        if (items.size < 8) {
            null
        } else {
            ModelTarget(
                uri = Uri.parse(items[0] as String),
                displayName = items[1] as String,
                mimeType = items[2] as String,
                sizeBytes = (items[3] as Number).toLong(),
                folderName = items[4] as String,
                canonicalKey = items[5] as String,
                lastOpenedTimestamp = (items[6] as Number).toLong(),
                rootFolderUri = items[7] as String
            )
        }
    }
)

private sealed interface ActiveScreen {
    data object Canvas : ActiveScreen
    data class Viewer(val target: ModelTarget) : ActiveScreen
    data class NavDestination(val destination: AppDestination) : ActiveScreen
}


