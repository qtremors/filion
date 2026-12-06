@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.qtremors.filion.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.FilterListOff
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults
import androidx.compose.material3.ToggleFloatingActionButtonDefaults.animateIcon
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarState
import androidx.compose.material3.animateFloatingActionButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.filion.FolderItem
import dev.qtremors.filion.ModelTarget
import dev.qtremors.filion.R
import dev.qtremors.filion.belongsToFolder
import dev.qtremors.filion.settings.HomeViewMode
import dev.qtremors.filion.settings.ModelCollection
import dev.qtremors.filion.settings.ModelSortOrder
import dev.qtremors.filion.sortedByOrder
import dev.qtremors.filion.theme.FilionMotion
import dev.qtremors.filion.theme.bounceClickable
import dev.qtremors.filion.theme.expressiveSegmentedShapes
import dev.qtremors.filion.theme.spacing
import dev.qtremors.filion.ui.EmptyState
import dev.qtremors.filion.ui.FilionFastScrollbar
import dev.qtremors.filion.ui.FilionScreenScaffold
import dev.qtremors.filion.ui.FilionSectionHeader
import dev.qtremors.filion.ui.FilionTonalIconButton
import dev.qtremors.filion.ui.IconBadge
import dev.qtremors.filion.ui.LazyListScrollbarState
import dev.qtremors.filion.ui.ModelDetailsSheet
import dev.qtremors.filion.ui.filionConnectedGroupItemShape
import dev.qtremors.filion.ui.filionConnectedShapes
import dev.qtremors.filion.ui.filionConnectedToggleColors
import dev.qtremors.filion.ui.filionTopAppBarColors
import dev.qtremors.filion.ui.formatViewerFileSize
import dev.qtremors.filion.ui.rememberFilionHaptics
import dev.qtremors.filion.ui.showFilionToast
import dev.qtremors.filion.viewer.ModelThumbnail
import dev.qtremors.filion.viewer.modelFormatBadge
import kotlinx.coroutines.launch

internal fun filterAndSortModels(
    localModels: List<ModelTarget>,
    selectedFolder: FolderItem?,
    searchQuery: String,
    sortOrder: ModelSortOrder,
    favoritesOnly: Boolean = false,
    favoriteKeys: Set<String> = emptySet(),
    selectedCollection: ModelCollection? = null,
    selectedFormatBadge: String? = null
): List<ModelTarget> {
    val baseFiltered = when {
        favoritesOnly -> localModels.filter { it.canonicalKey in favoriteKeys }
        selectedCollection != null -> localModels.filter { it.canonicalKey in selectedCollection.modelKeys }
        selectedFolder != null -> localModels.filter { it.belongsToFolder(selectedFolder) }
        else -> localModels
    }
    val formatFiltered = if (selectedFormatBadge.isNullOrBlank()) {
        baseFiltered
    } else {
        baseFiltered.filter {
            modelFormatBadge(it.displayName, it.mimeType).equals(selectedFormatBadge, ignoreCase = true)
        }
    }
    val trimmed = searchQuery.trim()
    val queryFiltered = if (trimmed.isEmpty()) {
        formatFiltered
    } else {
        formatFiltered.filter {
            it.displayName.contains(trimmed, ignoreCase = true) ||
                it.folderName.contains(trimmed, ignoreCase = true) ||
                modelFormatBadge(it.displayName, it.mimeType).contains(trimmed, ignoreCase = true)
        }
    }
    return queryFiltered.sortedByOrder(sortOrder)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    localModels: List<ModelTarget>,
    folders: List<FolderItem>,
    recentModels: List<ModelTarget>,
    onSelectFile: () -> Unit,
    onSelectLocalModel: (ModelTarget, List<ModelTarget>) -> Unit,
    onAddFolder: () -> Unit,
    onOpenSettings: () -> Unit,
    onRefresh: () -> Unit,
    onClearRecentModels: () -> Unit,
    onOpenCanvas: () -> Unit = {},
    isRefreshing: Boolean = false,
    isInitialLoading: Boolean = false,
    listState: LazyListState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() },
    topAppBarState: TopAppBarState = rememberTopAppBarState(),
    isSearchActive: Boolean = false,
    onSearchActiveChange: (Boolean) -> Unit = {},
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
    shouldFocusSearch: Boolean = false,
    onSearchFocused: () -> Unit = {},
    selectedFolderUri: String? = null,
    onSelectedFolderUriChange: (String?) -> Unit = {},
    collections: List<ModelCollection> = emptyList(),
    selectedCollectionId: String? = null,
    onSelectedCollectionIdChange: (String?) -> Unit = {},
    selectedFormatBadge: String? = null,
    onSelectedFormatBadgeChange: (String?) -> Unit = {},
    onCreateCollection: (String, Set<String>) -> Unit = { _, _ -> },
    onRenameCollection: (String, String) -> Unit = { _, _ -> },
    onDeleteCollection: (String) -> Unit = {},
    onToggleModelInCollection: (String, String) -> Unit = { _, _ -> },
    onAddModelsToCollection: (String, Set<String>) -> Unit = { _, _ -> },
    onBatchSetFavorite: (Set<String>, Boolean) -> Unit = { _, _ -> },
    onShareMultipleModels: (List<ModelTarget>) -> Unit = {},
    sortOrder: ModelSortOrder = ModelSortOrder.NAME_ASC,
    onSortOrderChange: (ModelSortOrder) -> Unit = {},
    viewMode: HomeViewMode = HomeViewMode.LIST,
    onViewModeChange: (HomeViewMode) -> Unit = {},
    favoriteModelKeys: Set<String> = emptySet(),
    showFavoritesOnly: Boolean = false,
    onShowFavoritesOnlyChange: (Boolean) -> Unit = {},
    onToggleFavorite: (ModelTarget) -> Unit = {},
    onRemoveRecentModel: (ModelTarget) -> Unit = {},
    onShareModel: (ModelTarget) -> Unit = {},
    onOpenModelWith: (ModelTarget) -> Unit = {},
    lastViewedModelKey: String? = null,
    modifier: Modifier = Modifier
) {
    val scrollbarState = remember(listState) { LazyListScrollbarState(listState) }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(topAppBarState)
    val pullRefreshState = rememberPullToRefreshState()
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val context = LocalContext.current
    val resources = LocalResources.current
    val haptics = rememberFilionHaptics()
    val scope = rememberCoroutineScope()
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var detailsModel by remember { mutableStateOf<ModelTarget?>(null) }
    var showClearRecentsConfirm by remember { mutableStateOf(false) }
    var showOverviewSheet by remember { mutableStateOf(false) }
    var collectionsSheetTargets by remember { mutableStateOf<Set<String>?>(null) }
    var selectedModelKeyList by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
    val selectedModelKeys = remember(selectedModelKeyList) { selectedModelKeyList.toSet() }
    var fabMenuExpanded by remember { mutableStateOf(false) }
    val isSelectionMode = selectedModelKeys.isNotEmpty()

    val folderModelCounts = remember(localModels, folders) {
        folders.associate { folder ->
            folder.uri.toString() to localModels.count { it.belongsToFolder(folder) }
        }
    }

    val formatCounts = remember(localModels) {
        localModels.groupingBy { modelFormatBadge(it.displayName, it.mimeType) }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
    }

    val favoriteCount = remember(localModels, favoriteModelKeys) {
        localModels.count { it.canonicalKey in favoriteModelKeys }
    }

    val selectedFolderItem = remember(folders, selectedFolderUri) {
        folders.firstOrNull { it.uri.toString() == selectedFolderUri }
    }

    val selectedCollection = remember(collections, selectedCollectionId) {
        collections.firstOrNull { it.id == selectedCollectionId }
    }

    // Clear stale filters if their backing folder, collection, or format disappears after refresh/deletion
    LaunchedEffect(folders, selectedFolderUri) {
        if (selectedFolderUri != null && folders.none { it.uri.toString() == selectedFolderUri }) {
            onSelectedFolderUriChange(null)
        }
    }
    LaunchedEffect(collections, selectedCollectionId) {
        if (selectedCollectionId != null && collections.none { it.id == selectedCollectionId }) {
            onSelectedCollectionIdChange(null)
        }
    }
    LaunchedEffect(formatCounts, selectedFormatBadge) {
        if (selectedFormatBadge != null && formatCounts.none { it.key.equals(selectedFormatBadge, ignoreCase = true) }) {
            onSelectedFormatBadgeChange(null)
        }
    }

    val displayedModels = remember(
        localModels,
        selectedFolderItem,
        selectedCollection,
        selectedFormatBadge,
        searchQuery,
        sortOrder,
        showFavoritesOnly,
        favoriteModelKeys
    ) {
        filterAndSortModels(
            localModels = localModels,
            selectedFolder = selectedFolderItem,
            searchQuery = searchQuery,
            sortOrder = sortOrder,
            favoritesOnly = showFavoritesOnly,
            favoriteKeys = favoriteModelKeys,
            selectedCollection = selectedCollection,
            selectedFormatBadge = selectedFormatBadge
        )
    }

    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val adaptiveGridColumns = remember(configuration.screenWidthDp) {
        when {
            configuration.screenWidthDp >= 840 -> 4
            configuration.screenWidthDp >= 600 -> 3
            else -> 2
        }
    }

    val gridRows = remember(displayedModels, viewMode, adaptiveGridColumns) {
        if (viewMode == HomeViewMode.GRID) displayedModels.chunked(adaptiveGridColumns) else emptyList()
    }

    val showHeader = (isSearchActive && searchQuery.isNotBlank()) ||
        selectedFolderItem != null ||
        selectedCollection != null ||
        selectedFormatBadge != null ||
        showFavoritesOnly ||
        displayedModels.isNotEmpty()

    val toggleModelSelection: (String) -> Unit = { key ->
        haptics.tap()
        selectedModelKeyList = if (key in selectedModelKeys) {
            selectedModelKeyList.filterNot { it == key }
        } else {
            selectedModelKeyList + key
        }
    }

    // Exact number of LazyColumn header items preceding the models list
    val headerItemCount = remember(isSearchActive, folders, localModels, recentModels, showHeader) {
        var count = 0
        if (!isSearchActive) {
            if (folders.isNotEmpty() || localModels.isNotEmpty()) count += 1 // folders_section
            if (recentModels.isNotEmpty()) count += 1 // recently_opened_section
        }
        if (showHeader) count += 1 // models_header
        count
    }

    val labelForIndex = remember(displayedModels, headerItemCount, sortOrder, viewMode, adaptiveGridColumns) {
        { rawLazyIndex: Int ->
            if (displayedModels.isEmpty()) {
                ""
            } else {
                val multiplier = if (viewMode == HomeViewMode.GRID) adaptiveGridColumns else 1
                val modelIndex = ((rawLazyIndex - headerItemCount) * multiplier)
                    .coerceIn(0, displayedModels.lastIndex)
                val model = displayedModels[modelIndex]
                when (sortOrder) {
                    ModelSortOrder.SIZE_DESC,
                    ModelSortOrder.SIZE_ASC -> formatViewerFileSize(model.sizeBytes)
                    ModelSortOrder.NAME_ASC,
                    ModelSortOrder.NAME_DESC -> {
                        val firstChar = model.displayName.trim().firstOrNull()?.uppercaseChar()
                        if (firstChar != null && (firstChar.isLetter() || firstChar.isDigit())) {
                            firstChar.toString()
                        } else {
                            "#"
                        }
                    }
                }
            }
        }
    }

    val showScrollToTop by remember(listState, headerItemCount, viewMode) {
        val threshold = if (viewMode == HomeViewMode.GRID) 4 else 6
        derivedStateOf { listState.firstVisibleItemIndex >= headerItemCount + threshold }
    }

    BackHandler(enabled = fabMenuExpanded) {
        fabMenuExpanded = false
    }

    BackHandler(enabled = isSelectionMode && !fabMenuExpanded) {
        selectedModelKeyList = emptyList()
    }

    BackHandler(enabled = isSearchActive && !isSelectionMode && !fabMenuExpanded) {
        onSearchActiveChange(false)
        onSearchQueryChange("")
    }

    // Focus search field only when explicitly opened, not when returning from a model
    LaunchedEffect(isSearchActive, shouldFocusSearch) {
        if (isSearchActive && shouldFocusSearch) {
            focusRequester.requestFocus()
            onSearchFocused()
        }
    }

    FilionScreenScaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            if (isSelectionMode) {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.selection_count, selectedModelKeys.size),
                            fontWeight = FontWeight.Bold
                        )
                    },
                    colors = filionTopAppBarColors(),
                    navigationIcon = {
                        FilionTonalIconButton(
                            onClick = {
                                haptics.tap()
                                selectedModelKeyList = emptyList()
                            },
                            modifier = Modifier.padding(start = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.clear_selection)
                            )
                        }
                    },
                    actions = {
                        val allFav = selectedModelKeys.all { it in favoriteModelKeys }
                        Row(
                            modifier = Modifier.padding(end = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilionTonalIconButton(
                                onClick = {
                                    haptics.tap()
                                    val allVisibleKeys = displayedModels.map { it.canonicalKey }.toSet()
                                    selectedModelKeyList = if (selectedModelKeys.containsAll(allVisibleKeys)) {
                                        emptyList()
                                    } else {
                                        allVisibleKeys.toList()
                                    }
                                },
                                shape = filionConnectedGroupItemShape(0, 4)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SelectAll,
                                    contentDescription = stringResource(R.string.select_all)
                                )
                            }
                            FilionTonalIconButton(
                                onClick = {
                                    haptics.tap()
                                    val keys = selectedModelKeys
                                    val targetFav = !allFav
                                    onBatchSetFavorite(keys, targetFav)
                                    context.showFilionToast(
                                        resources.getString(
                                            if (targetFav) R.string.batch_favorite_added else R.string.batch_favorite_removed,
                                            keys.size
                                        )
                                    )
                                    selectedModelKeyList = emptyList()
                                },
                                highlighted = allFav,
                                shape = filionConnectedGroupItemShape(1, 4)
                            ) {
                                Icon(
                                    imageVector = if (allFav) Icons.Default.Star else Icons.Default.StarOutline,
                                    contentDescription = stringResource(
                                        if (allFav) R.string.remove_from_favorites else R.string.pin_to_favorites
                                    )
                                )
                            }
                            FilionTonalIconButton(
                                onClick = {
                                    haptics.tap()
                                    collectionsSheetTargets = selectedModelKeys
                                },
                                shape = filionConnectedGroupItemShape(2, 4)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CollectionsBookmark,
                                    contentDescription = stringResource(R.string.add_to_collection)
                                )
                            }
                            FilionTonalIconButton(
                                onClick = {
                                    haptics.tap()
                                    val chosen = localModels.filter { it.canonicalKey in selectedModelKeys }
                                    if (chosen.isNotEmpty()) {
                                        onShareMultipleModels(chosen)
                                    }
                                    selectedModelKeyList = emptyList()
                                },
                                shape = filionConnectedGroupItemShape(3, 4)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = stringResource(R.string.share)
                                )
                            }
                        }
                    }
                )
            } else if (isSearchActive) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilionTonalIconButton(
                            onClick = {
                                haptics.tap()
                                onSearchActiveChange(false)
                                onSearchQueryChange("")
                            },
                            containerColor = MaterialTheme.colorScheme.surfaceBright,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.back)
                            )
                        }

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            placeholder = {
                                Text(
                                    stringResource(R.string.search_placeholder),
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            singleLine = true,
                            shape = CircleShape,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                unfocusedBorderColor = Color.Transparent,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceBright,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceBright
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(focusRequester)
                        )

                        FilionTonalIconButton(
                            onClick = {
                                haptics.tap()
                                if (searchQuery.isNotEmpty()) {
                                    onSearchQueryChange("")
                                } else {
                                    onSearchActiveChange(false)
                                }
                            },
                            highlighted = searchQuery.isNotEmpty(),
                            containerColor = if (searchQuery.isNotEmpty()) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceBright
                            },
                            contentColor = if (searchQuery.isNotEmpty()) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(
                                    if (searchQuery.isNotEmpty()) R.string.clear_search else R.string.close_search
                                )
                            )
                        }
                    }
                }
            } else {
                LargeFlexibleTopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.app_name),
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = filionTopAppBarColors(),
                    scrollBehavior = scrollBehavior,
                    actions = {
                        val showSearch = localModels.isNotEmpty()
                        val actionCount = if (showSearch) 2 else 1
                        Row(
                            modifier = Modifier.padding(end = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (showSearch) {
                                FilionTonalIconButton(
                                    onClick = {
                                        haptics.tap()
                                        fabMenuExpanded = false
                                        onSearchActiveChange(true)
                                    },
                                    containerColor = MaterialTheme.colorScheme.surfaceBright,
                                    shape = filionConnectedGroupItemShape(0, actionCount)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = stringResource(R.string.search_models)
                                    )
                                }
                            }
                            FilionTonalIconButton(
                                onClick = {
                                    haptics.tap()
                                    fabMenuExpanded = false
                                    onOpenSettings()
                                },
                                containerColor = MaterialTheme.colorScheme.surfaceBright,
                                shape = filionConnectedGroupItemShape(if (showSearch) 1 else 0, actionCount)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = stringResource(R.string.open_settings)
                                )
                            }
                        }
                    }
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding())
        ) {
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = {
                    haptics.threshold()
                    onRefresh()
                },
                state = pullRefreshState,
                indicator = {
                    PullToRefreshDefaults.LoadingIndicator(
                        state = pullRefreshState,
                        isRefreshing = isRefreshing,
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                },
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = MaterialTheme.spacing.screenGutter),
                    contentPadding = PaddingValues(
                        top = MaterialTheme.spacing.small,
                        bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
                ) {
                    if (!isSearchActive) {
                        // Horizontal Folders Row
                        if (folders.isNotEmpty() || localModels.isNotEmpty()) {
                            item(key = "folders_section") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp, bottom = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FilionSectionHeader(text = stringResource(R.string.section_folders))
                                        FilledTonalButton(
                                            onClick = {
                                                haptics.tap()
                                                onAddFolder()
                                            },
                                            shapes = ButtonDefaults.shapes(),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                            modifier = Modifier.height(34.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = stringResource(R.string.add_folder),
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    }

                                    val showFavItem = favoriteCount > 0 || showFavoritesOnly
                                    val filterGroupCount = 1 + (if (showFavItem) 1 else 0) + collections.size + folders.size
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                                        verticalAlignment = Alignment.CenterVertically,
                                        contentPadding = PaddingValues(vertical = 2.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        var groupIdx = 0
                                        val allIndex = groupIdx++
                                        item(key = "folder_all") {
                                            val isAllSelected = selectedFolderUri == null &&
                                                !showFavoritesOnly &&
                                                selectedCollectionId == null
                                            ToggleButton(
                                                checked = isAllSelected,
                                                onCheckedChange = {
                                                    haptics.tap()
                                                    onShowFavoritesOnlyChange(false)
                                                    onSelectedCollectionIdChange(null)
                                                    onSelectedFolderUriChange(null)
                                                },
                                                shapes = filionConnectedShapes(allIndex, filterGroupCount),
                                                colors = filionConnectedToggleColors(),
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                                modifier = Modifier.height(38.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.FolderOpen,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = stringResource(R.string.all_folders),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = if (isAllSelected) FontWeight.Bold else FontWeight.Medium,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                                if (localModels.isNotEmpty()) {
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = localModels.size.toString(),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }

                                        if (showFavItem) {
                                            val favIndex = groupIdx++
                                            item(key = "folder_favorites") {
                                                ToggleButton(
                                                    checked = showFavoritesOnly,
                                                    onCheckedChange = {
                                                        haptics.tap()
                                                        val next = !showFavoritesOnly
                                                        onShowFavoritesOnlyChange(next)
                                                        if (next) {
                                                            onSelectedFolderUriChange(null)
                                                            onSelectedCollectionIdChange(null)
                                                        }
                                                    },
                                                    shapes = filionConnectedShapes(favIndex, filterGroupCount),
                                                    colors = filionConnectedToggleColors(),
                                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                                    modifier = Modifier.height(38.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Star,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = stringResource(R.string.favorites),
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = if (showFavoritesOnly) FontWeight.Bold else FontWeight.Medium,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = favoriteCount.toString(),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }

                                        val colBaseIdx = groupIdx
                                        groupIdx += collections.size
                                        itemsIndexed(collections, key = { _, col -> "col_${col.id}" }) { offset, col ->
                                            val isColSelected = !showFavoritesOnly && selectedCollectionId == col.id
                                            val colCount = localModels.count { it.canonicalKey in col.modelKeys }
                                            ToggleButton(
                                                checked = isColSelected,
                                                onCheckedChange = {
                                                    haptics.tap()
                                                    onShowFavoritesOnlyChange(false)
                                                    onSelectedFolderUriChange(null)
                                                    onSelectedCollectionIdChange(if (isColSelected) null else col.id)
                                                },
                                                shapes = filionConnectedShapes(colBaseIdx + offset, filterGroupCount),
                                                colors = filionConnectedToggleColors(),
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                                modifier = Modifier.height(38.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.CollectionsBookmark,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = col.name,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    fontWeight = if (isColSelected) FontWeight.Bold else FontWeight.Medium
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = colCount.toString(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }

                                        val folderBaseIdx = groupIdx
                                        itemsIndexed(folders, key = { _, folder -> folder.uri.toString() }) { offset, folder ->
                                            val folderUriStr = folder.uri.toString()
                                            val isFolderSelected = !showFavoritesOnly &&
                                                selectedCollectionId == null &&
                                                selectedFolderUri == folderUriStr
                                            val folderModelCount = folderModelCounts[folderUriStr] ?: 0
                                            ToggleButton(
                                                checked = isFolderSelected,
                                                onCheckedChange = {
                                                    haptics.tap()
                                                    onShowFavoritesOnlyChange(false)
                                                    onSelectedCollectionIdChange(null)
                                                    onSelectedFolderUriChange(if (isFolderSelected) null else folderUriStr)
                                                },
                                                shapes = filionConnectedShapes(folderBaseIdx + offset, filterGroupCount),
                                                colors = filionConnectedToggleColors(),
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                                modifier = Modifier.height(38.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Folder,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = folder.displayName,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    fontWeight = if (isFolderSelected) FontWeight.Bold else FontWeight.Medium
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = folderModelCount.toString(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }

                                        item(key = "manage_collections") {
                                            Row {
                                                Spacer(modifier = Modifier.width(8.dp))
                                                FilledTonalButton(
                                                    onClick = {
                                                        haptics.tap()
                                                        collectionsSheetTargets = emptySet()
                                                    },
                                                    shapes = ButtonDefaults.shapes(),
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                    modifier = Modifier.height(38.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Add,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = stringResource(R.string.collections),
                                                        style = MaterialTheme.typography.labelLarge,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (formatCounts.size > 1) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        val formatTotal = formatCounts.size + 1
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            item(key = "format_all") {
                                                val allFmt = selectedFormatBadge == null
                                                ToggleButton(
                                                    checked = allFmt,
                                                    onCheckedChange = {
                                                        haptics.tap()
                                                        onSelectedFormatBadgeChange(null)
                                                    },
                                                    shapes = filionConnectedShapes(0, formatTotal),
                                                    colors = filionConnectedToggleColors(secondary = true),
                                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                                    modifier = Modifier.height(34.dp)
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.format_all),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = if (allFmt) FontWeight.Bold else FontWeight.Medium,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }
                                            itemsIndexed(formatCounts, key = { _, entry -> "fmt_${entry.key}" }) { idx, (badge, count) ->
                                                val selected = selectedFormatBadge == badge
                                                ToggleButton(
                                                    checked = selected,
                                                    onCheckedChange = {
                                                        haptics.tap()
                                                        onSelectedFormatBadgeChange(if (selected) null else badge)
                                                    },
                                                    shapes = filionConnectedShapes(idx + 1, formatTotal),
                                                    colors = filionConnectedToggleColors(secondary = true),
                                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                                    modifier = Modifier.height(34.dp)
                                                ) {
                                                    Text(
                                                        text = "$badge • $count",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Recently Opened Shelf
                        if (recentModels.isNotEmpty()) {
                            item(key = "recently_opened_section") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp, bottom = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FilionSectionHeader(text = stringResource(R.string.recently_opened))
                                        FilledTonalButton(
                                            onClick = {
                                                haptics.tap()
                                                showClearRecentsConfirm = true
                                            },
                                            shapes = ButtonDefaults.shapes(),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                            modifier = Modifier.height(34.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.clear_recents),
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    }

                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        contentPadding = PaddingValues(vertical = 2.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        items(recentModels, key = { "recent_${it.canonicalKey}" }) { recent ->
                                            val isFav = recent.canonicalKey in favoriteModelKeys
                                            Card(
                                                shape = RoundedCornerShape(20.dp),
                                                colors = CardDefaults.cardColors(
                                                    containerColor = MaterialTheme.colorScheme.surfaceBright
                                                ),
                                                modifier = Modifier
                                                    .width(184.dp)
                                                    .bounceClickable { onSelectLocalModel(recent, displayedModels) }
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(
                                                        start = 14.dp,
                                                        end = 6.dp,
                                                        top = 12.dp,
                                                        bottom = 14.dp
                                                    )
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalAlignment = Alignment.Top,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        ModelThumbnail(
                                                            canonicalKey = recent.canonicalKey,
                                                            displayName = recent.displayName,
                                                            size = 40.dp,
                                                            iconSize = 20.dp
                                                        )
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            if (isFav) {
                                                                Icon(
                                                                    imageVector = Icons.Default.Star,
                                                                    contentDescription = null,
                                                                    tint = MaterialTheme.colorScheme.primary,
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                            }
                                                            ModelItemActionMenu(
                                                                isFavorite = isFav,
                                                                onToggleFavorite = { onToggleFavorite(recent) },
                                                                onAddToCollection = { collectionsSheetTargets = setOf(recent.canonicalKey) },
                                                                onShowDetails = { detailsModel = recent },
                                                                onOpenWith = { onOpenModelWith(recent) },
                                                                onShare = { onShareModel(recent) },
                                                                onRemoveRecent = { onRemoveRecentModel(recent) }
                                                            )
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.height(8.dp))
                                                    Text(
                                                        text = recent.displayName,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.padding(end = 8.dp)
                                                    )
                                                    Spacer(modifier = Modifier.height(2.dp))
                                                    val recentBadge = modelFormatBadge(recent.displayName, recent.mimeType)
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        modifier = Modifier.padding(end = 8.dp)
                                                    ) {
                                                        if (recentBadge != "GLB") {
                                                            ModelFormatPill(badge = recentBadge)
                                                        }
                                                        Text(
                                                            text = if (recent.folderName.isNotBlank()) {
                                                                "${recent.folderName} • ${formatViewerFileSize(recent.sizeBytes)}"
                                                            } else {
                                                                formatViewerFileSize(recent.sizeBytes)
                                                            },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Header row for Models with Sort menu
                    if (showHeader) {
                        item(key = "models_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp, bottom = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = if (isSearchActive && searchQuery.isNotBlank()) {
                                            stringResource(R.string.search_matching_count, displayedModels.size)
                                        } else if (showFavoritesOnly) {
                                            stringResource(R.string.favorites)
                                        } else if (selectedCollection != null) {
                                            selectedCollection.name
                                        } else if (selectedFolderItem != null) {
                                            stringResource(R.string.models_in_folder, selectedFolderItem.displayName)
                                        } else {
                                            stringResource(R.string.models_discovered)
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    if (!isSearchActive && displayedModels.isNotEmpty()) {
                                        Surface(
                                            onClick = {
                                                haptics.tap()
                                                showOverviewSheet = true
                                            },
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                                        ) {
                                            Text(
                                                text = displayedModels.size.toString(),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (!isSearchActive && (selectedFolderItem != null || selectedCollection != null || selectedFormatBadge != null || showFavoritesOnly)) {
                                        FilledTonalButton(
                                            onClick = {
                                                haptics.tap()
                                                onShowFavoritesOnlyChange(false)
                                                onSelectedCollectionIdChange(null)
                                                onSelectedFormatBadgeChange(null)
                                                onSelectedFolderUriChange(null)
                                            },
                                            shapes = ButtonDefaults.shapes(),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                            modifier = Modifier.height(36.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.show_all),
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    } else if (!isSearchActive && folders.isEmpty()) {
                                        FilledTonalButton(
                                            onClick = {
                                                haptics.tap()
                                                onAddFolder()
                                            },
                                            shapes = ButtonDefaults.shapes(),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                            modifier = Modifier.height(36.dp)
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = stringResource(R.string.add_folder),
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    }

                                    val showInsightsBtn = !isSearchActive && localModels.isNotEmpty()
                                    val showViewBtn = displayedModels.isNotEmpty()
                                    val showSortBtn = displayedModels.size > 1
                                    val headerBtnCount = (if (showInsightsBtn) 1 else 0) +
                                        (if (showViewBtn) 1 else 0) +
                                        (if (showSortBtn) 1 else 0)

                                    if (headerBtnCount > 0) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                                        ) {
                                            var hIdx = 0
                                            if (showInsightsBtn) {
                                                val idx = hIdx++
                                                FilionTonalIconButton(
                                                    onClick = {
                                                        haptics.tap()
                                                        showOverviewSheet = true
                                                    },
                                                    containerColor = MaterialTheme.colorScheme.surfaceBright,
                                                    shape = filionConnectedGroupItemShape(idx, headerBtnCount),
                                                    modifier = Modifier.size(38.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Insights,
                                                        contentDescription = stringResource(R.string.library_overview),
                                                        modifier = Modifier.size(19.dp)
                                                    )
                                                }
                                            }

                                            if (showViewBtn) {
                                                val idx = hIdx++
                                                val isGrid = viewMode == HomeViewMode.GRID
                                                FilionTonalIconButton(
                                                    onClick = {
                                                        haptics.tap()
                                                        onViewModeChange(
                                                            if (viewMode == HomeViewMode.LIST) HomeViewMode.GRID else HomeViewMode.LIST
                                                        )
                                                    },
                                                    highlighted = isGrid,
                                                    containerColor = if (isGrid) {
                                                        MaterialTheme.colorScheme.primaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceBright
                                                    },
                                                    shape = filionConnectedGroupItemShape(idx, headerBtnCount),
                                                    modifier = Modifier.size(38.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (viewMode == HomeViewMode.LIST) {
                                                            Icons.Default.GridView
                                                        } else {
                                                            Icons.AutoMirrored.Filled.ViewList
                                                        },
                                                        contentDescription = stringResource(
                                                            if (viewMode == HomeViewMode.LIST) {
                                                                R.string.view_mode_grid
                                                            } else {
                                                                R.string.view_mode_list
                                                            }
                                                        ),
                                                        modifier = Modifier.size(19.dp)
                                                    )
                                                }
                                            }

                                            if (showSortBtn) {
                                                val idx = hIdx
                                                val isCustomSort = sortOrder != ModelSortOrder.NAME_ASC
                                                Box {
                                                    FilionTonalIconButton(
                                                        onClick = {
                                                            haptics.tap()
                                                            sortMenuExpanded = true
                                                        },
                                                        highlighted = isCustomSort || sortMenuExpanded,
                                                        containerColor = if (isCustomSort || sortMenuExpanded) {
                                                            MaterialTheme.colorScheme.primaryContainer
                                                        } else {
                                                            MaterialTheme.colorScheme.surfaceBright
                                                        },
                                                        shape = filionConnectedGroupItemShape(idx, headerBtnCount),
                                                        modifier = Modifier.size(38.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.AutoMirrored.Filled.Sort,
                                                            contentDescription = stringResource(R.string.sort_models),
                                                            modifier = Modifier.size(19.dp)
                                                        )
                                                    }
                                                    if (sortMenuExpanded) {
                                                        DropdownMenuPopup(
                                                            expanded = true,
                                                            onDismissRequest = { sortMenuExpanded = false }
                                                        ) {
                                                            val sortOptions = listOf(
                                                                ModelSortOrder.NAME_ASC to R.string.sort_name_asc,
                                                                ModelSortOrder.NAME_DESC to R.string.sort_name_desc,
                                                                ModelSortOrder.SIZE_DESC to R.string.sort_size_desc,
                                                                ModelSortOrder.SIZE_ASC to R.string.sort_size_asc
                                                            )
                                                            DropdownMenuGroup(
                                                                shapes = MenuDefaults.groupShape(0, 1),
                                                                containerColor = MenuDefaults.groupVibrantContainerColor
                                                            ) {
                                                                sortOptions.forEachIndexed { index, (order, labelRes) ->
                                                                    DropdownMenuItem(
                                                                        onClick = {
                                                                            haptics.tap()
                                                                            onSortOrderChange(order)
                                                                            sortMenuExpanded = false
                                                                        },
                                                                        text = { Text(stringResource(labelRes)) },
                                                                        trailingContent = if (sortOrder == order) {
                                                                            { Icon(Icons.Default.Check, contentDescription = null) }
                                                                        } else null,
                                                                        shape = MenuDefaults.itemShape(index, sortOptions.size).shape,
                                                                        colors = MenuDefaults.itemVibrantColors()
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Initial Loading / Models List / Empty State
                    if (isInitialLoading && localModels.isEmpty()) {
                        item(key = "initial_loading") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                LoadingIndicator(modifier = Modifier.size(44.dp))
                                Text(
                                    text = stringResource(R.string.scanning_models),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else if (displayedModels.isEmpty()) {
                        item(key = "empty_state") {
                            if (isSearchActive && searchQuery.isNotBlank()) {
                                EmptyState(
                                    icon = Icons.Default.SearchOff,
                                    title = stringResource(R.string.no_search_results),
                                    description = stringResource(R.string.no_search_results_description)
                                )
                            } else if (showFavoritesOnly) {
                                EmptyState(
                                    icon = Icons.Default.StarOutline,
                                    title = stringResource(R.string.no_favorites_title),
                                    description = stringResource(R.string.no_favorites_description),
                                    actionLabel = stringResource(R.string.show_all),
                                    actionIcon = Icons.Default.FilterListOff,
                                    onAction = { onShowFavoritesOnlyChange(false) }
                                )
                            } else if (selectedCollection != null) {
                                EmptyState(
                                    icon = Icons.Default.CollectionsBookmark,
                                    title = stringResource(R.string.no_models_in_collection),
                                    description = stringResource(R.string.no_models_in_collection_description),
                                    actionLabel = stringResource(R.string.show_all),
                                    actionIcon = Icons.Default.FilterListOff,
                                    onAction = { onSelectedCollectionIdChange(null) }
                                )
                            } else if (selectedFolderItem != null) {
                                EmptyState(
                                    icon = Icons.Default.FolderOpen,
                                    title = stringResource(R.string.no_models_in_folder),
                                    description = stringResource(R.string.no_models_in_folder_description),
                                    actionLabel = stringResource(R.string.show_all),
                                    actionIcon = Icons.Default.FilterListOff,
                                    onAction = { onSelectedFolderUriChange(null) }
                                )
                            } else {
                                EmptyState(
                                    icon = Icons.Default.ViewInAr,
                                    title = stringResource(R.string.no_models_found),
                                    description = stringResource(R.string.no_models_description),
                                    actionLabel = stringResource(R.string.add_scan_folder),
                                    actionIcon = Icons.Default.Add,
                                    onAction = onAddFolder
                                )
                            }
                        }
                    } else if (viewMode == HomeViewMode.GRID) {
                        itemsIndexed(
                            items = gridRows,
                            key = { _, row -> "grid_${row.first().canonicalKey}" },
                            contentType = { _, _ -> "grid_row" }
                        ) { _, row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                row.forEach { model ->
                                    val isLastViewed = lastViewedModelKey != null && model.canonicalKey == lastViewedModelKey
                                    val isFav = model.canonicalKey in favoriteModelKeys
                                    val isSelected = model.canonicalKey in selectedModelKeys
                                    ModelGridCard(
                                        model = model,
                                        isLastViewed = isLastViewed,
                                        isFavorite = isFav,
                                        isSelected = isSelected,
                                        isSelectionMode = isSelectionMode,
                                        onClick = {
                                            if (isSelectionMode) {
                                                toggleModelSelection(model.canonicalKey)
                                            } else {
                                                haptics.tap()
                                                onSelectLocalModel(model, displayedModels)
                                            }
                                        },
                                        onLongClick = { toggleModelSelection(model.canonicalKey) },
                                        onToggleFavorite = { onToggleFavorite(model) },
                                        onAddToCollection = { collectionsSheetTargets = setOf(model.canonicalKey) },
                                        onShowDetails = { detailsModel = model },
                                        onOpenWith = { onOpenModelWith(model) },
                                        onShare = { onShareModel(model) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(adaptiveGridColumns - row.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = displayedModels,
                            key = { _, model -> model.canonicalKey },
                            contentType = { _, _ -> "model_row" }
                        ) { index, model ->
                            val isLastViewed = lastViewedModelKey != null && model.canonicalKey == lastViewedModelKey
                            val isFav = model.canonicalKey in favoriteModelKeys
                            val isSelected = model.canonicalKey in selectedModelKeys
                            ModelListRow(
                                model = model,
                                index = index,
                                totalCount = displayedModels.size,
                                isLastViewed = isLastViewed,
                                isFavorite = isFav,
                                isSelected = isSelected,
                                isSelectionMode = isSelectionMode,
                                onClick = {
                                    if (isSelectionMode) {
                                        toggleModelSelection(model.canonicalKey)
                                    } else {
                                        haptics.tap()
                                        onSelectLocalModel(model, displayedModels)
                                    }
                                },
                                onLongClick = { toggleModelSelection(model.canonicalKey) },
                                onToggleFavorite = { onToggleFavorite(model) },
                                onAddToCollection = { collectionsSheetTargets = setOf(model.canonicalKey) },
                                onShowDetails = { detailsModel = model },
                                onOpenWith = { onOpenModelWith(model) },
                                onShare = { onShareModel(model) }
                            )
                        }
                    }
                }
            }

            if (displayedModels.size > 8) {
                FilionFastScrollbar(
                    scrollbarState = scrollbarState,
                    labelForIndex = labelForIndex,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(
                            bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 8.dp
                        )
                )
            }

            AnimatedVisibility(
                visible = fabMenuExpanded,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.36f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            fabMenuExpanded = false
                        }
                )
            }

            if (!isSearchActive && !isSelectionMode) {
                val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(bottom = navBottom + 4.dp)
                ) {
                    SmallFloatingActionButton(
                        onClick = {
                            haptics.tap()
                            scope.launch {
                                listState.animateScrollToItem(0)
                            }
                        },
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier
                            .padding(end = 16.dp)
                            .animateFloatingActionButton(
                                visible = showScrollToTop && !fabMenuExpanded,
                                alignment = Alignment.BottomEnd
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowUp,
                            contentDescription = stringResource(R.string.scroll_to_top)
                        )
                    }

                    FloatingActionButtonMenu(
                        expanded = fabMenuExpanded,
                        button = {
                            ToggleFloatingActionButton(
                                checked = fabMenuExpanded,
                                onCheckedChange = {
                                    haptics.tap()
                                    fabMenuExpanded = it
                                },
                                containerColor = ToggleFloatingActionButtonDefaults.containerColor(
                                    initialColor = MaterialTheme.colorScheme.primaryContainer,
                                    finalColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                val iconVector = if (checkedProgress > 0.5f) Icons.Default.Close else Icons.Default.Add
                                Icon(
                                    imageVector = iconVector,
                                    contentDescription = stringResource(R.string.fab_menu_toggle),
                                    modifier = Modifier.animateIcon(
                                        checkedProgress = { checkedProgress },
                                        color = ToggleFloatingActionButtonDefaults.iconColor(
                                            initialColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            finalColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    )
                                )
                            }
                        }
                    ) {
                        FloatingActionButtonMenuItem(
                            onClick = {
                                haptics.tap()
                                fabMenuExpanded = false
                                onSelectFile()
                            },
                            icon = { Icon(Icons.Default.FolderOpen, contentDescription = null) },
                            text = { Text(stringResource(R.string.open_model)) },
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        FloatingActionButtonMenuItem(
                            onClick = {
                                haptics.tap()
                                fabMenuExpanded = false
                                onOpenCanvas()
                            },
                            icon = { Icon(Icons.Default.Draw, contentDescription = null) },
                            text = { Text(stringResource(R.string.canvas_title)) },
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        FloatingActionButtonMenuItem(
                            onClick = {
                                haptics.tap()
                                fabMenuExpanded = false
                                onAddFolder()
                            },
                            icon = { Icon(Icons.Default.CreateNewFolder, contentDescription = null) },
                            text = { Text(stringResource(R.string.add_folder)) },
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            } else if (showScrollToTop) {
                SmallFloatingActionButton(
                    onClick = {
                        haptics.tap()
                        scope.launch {
                            listState.animateScrollToItem(0)
                        }
                    },
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(
                            end = 16.dp,
                            bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp
                        )
                        .animateFloatingActionButton(
                            visible = true,
                            alignment = Alignment.BottomEnd
                        )
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowUp,
                        contentDescription = stringResource(R.string.scroll_to_top)
                    )
                }
            }
        }
    }

    val activeDetails = detailsModel
    if (activeDetails != null) {
        ModelDetailsSheet(
            reference = activeDetails.uri.toString(),
            title = activeDetails.displayName,
            sizeBytes = activeDetails.sizeBytes,
            mimeType = activeDetails.mimeType,
            folderName = activeDetails.folderName,
            canonicalKey = activeDetails.canonicalKey,
            isFavorite = activeDetails.canonicalKey in favoriteModelKeys,
            onToggleFavorite = { onToggleFavorite(activeDetails) },
            onShare = { onShareModel(activeDetails) },
            onOpenWith = { onOpenModelWith(activeDetails) },
            onOpenCanvas = onOpenCanvas,
            onDismiss = { detailsModel = null }
        )
    }

    if (showOverviewSheet) {
        LibraryOverviewSheet(
            models = localModels,
            favoriteKeys = favoriteModelKeys,
            collections = collections,
            onFilterByFormat = { badge ->
                onSelectedFormatBadgeChange(badge)
            },
            onOpenModel = { target ->
                onSelectLocalModel(target, displayedModels)
            },
            onDismiss = { showOverviewSheet = false }
        )
    }

    val colTargets = collectionsSheetTargets
    if (colTargets != null) {
        CollectionsSheet(
            collections = collections,
            targetModelKeys = colTargets,
            onCreateCollection = { name, keys ->
                onCreateCollection(name, keys)
                if (keys.isNotEmpty()) {
                    context.showFilionToast(resources.getString(R.string.added_to_collection, name))
                    selectedModelKeyList = emptyList()
                }
            },
            onRenameCollection = onRenameCollection,
            onDeleteCollection = { id ->
                if (selectedCollectionId == id) onSelectedCollectionIdChange(null)
                onDeleteCollection(id)
            },
            onToggleModelInCollection = onToggleModelInCollection,
            onAddModelsToCollection = { colId, keys ->
                onAddModelsToCollection(colId, keys)
                val colName = collections.firstOrNull { it.id == colId }?.name.orEmpty()
                if (colName.isNotBlank()) {
                    context.showFilionToast(resources.getString(R.string.added_to_collection, colName))
                }
                selectedModelKeyList = emptyList()
            },
            onSelectCollectionFilter = { colId ->
                onShowFavoritesOnlyChange(false)
                onSelectedFolderUriChange(null)
                onSelectedCollectionIdChange(colId)
            },
            onDismiss = { collectionsSheetTargets = null }
        )
    }

    if (showClearRecentsConfirm) {
        AlertDialog(
            onDismissRequest = { showClearRecentsConfirm = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            icon = {
                Icon(
                    imageVector = Icons.Default.DeleteSweep,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text(stringResource(R.string.clear_recents_confirm_title)) },
            text = { Text(stringResource(R.string.clear_recents_confirm_message)) },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.tap()
                        showClearRecentsConfirm = false
                        onClearRecentModels()
                    },
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(stringResource(R.string.clear))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearRecentsConfirm = false },
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(stringResource(R.string.canvas_cancel))
                }
            }
        )
    }
}

@Composable
private fun ModelListRow(
    model: ModelTarget,
    index: Int,
    totalCount: Int,
    isLastViewed: Boolean,
    isFavorite: Boolean,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToCollection: () -> Unit,
    onShowDetails: () -> Unit,
    onOpenWith: () -> Unit,
    onShare: () -> Unit
) {
    val metadata = remember(model.folderName, model.sizeBytes) {
        if (model.folderName.isNotBlank()) {
            "${model.folderName} • ${formatViewerFileSize(model.sizeBytes)}"
        } else {
            formatViewerFileSize(model.sizeBytes)
        }
    }
    val badge = remember(model.displayName, model.mimeType) {
        modelFormatBadge(model.displayName, model.mimeType)
    }

    SegmentedListItem(
        onClick = onClick,
        onLongClick = onLongClick,
        shapes = expressiveSegmentedShapes(index = index, count = totalCount),
        leadingContent = {
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            } else {
                ModelThumbnail(
                    canonicalKey = model.canonicalKey,
                    displayName = model.displayName,
                    size = 42.dp,
                    iconSize = 22.dp,
                    highlighted = isLastViewed
                )
            }
        },
        content = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = model.displayName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isLastViewed) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isFavorite) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        },
        supportingContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (badge != "GLB") {
                    ModelFormatPill(badge = badge)
                }
                Text(
                    text = metadata,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        trailingContent = if (isSelectionMode) null else {
            {
                ModelItemActionMenu(
                    isFavorite = isFavorite,
                    onToggleFavorite = onToggleFavorite,
                    onAddToCollection = onAddToCollection,
                    onShowDetails = onShowDetails,
                    onOpenWith = onOpenWith,
                    onShare = onShare
                )
            }
        },
        colors = ListItemDefaults.segmentedColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
            } else if (isLastViewed) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surfaceBright
            }
        )
    )
}

@Composable
private fun ModelFormatPill(badge: String) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Text(
            text = badge,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ModelGridCard(
    model: ModelTarget,
    isLastViewed: Boolean,
    isFavorite: Boolean,
    isSelected: Boolean = false,
    isSelectionMode: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onToggleFavorite: () -> Unit,
    onAddToCollection: () -> Unit = {},
    onShowDetails: () -> Unit,
    onOpenWith: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = when {
        isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        isLastViewed -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
        else -> MaterialTheme.colorScheme.surfaceBright
    }
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Column(
            modifier = Modifier.padding(
                start = 14.dp,
                end = 6.dp,
                top = 12.dp,
                bottom = 14.dp
            )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (isSelected) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                } else {
                    ModelThumbnail(
                        canonicalKey = model.canonicalKey,
                        displayName = model.displayName,
                        size = 44.dp,
                        iconSize = 22.dp,
                        highlighted = isLastViewed
                    )
                }

                if (!isSelectionMode) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isFavorite) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        ModelItemActionMenu(
                            isFavorite = isFavorite,
                            onToggleFavorite = onToggleFavorite,
                            onAddToCollection = onAddToCollection,
                            onShowDetails = onShowDetails,
                            onOpenWith = onOpenWith,
                            onShare = onShare
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = model.displayName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (isLastViewed) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(end = 8.dp)
            )

            Spacer(modifier = Modifier.height(4.dp))

            val gridBadge = remember(model.displayName, model.mimeType) {
                modelFormatBadge(model.displayName, model.mimeType)
            }
            val gridMeta = remember(model.folderName, model.sizeBytes) {
                if (model.folderName.isNotBlank()) {
                    "${model.folderName} • ${formatViewerFileSize(model.sizeBytes)}"
                } else {
                    formatViewerFileSize(model.sizeBytes)
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(end = 8.dp)
            ) {
                if (gridBadge != "GLB") {
                    ModelFormatPill(badge = gridBadge)
                }
                Text(
                    text = gridMeta,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ModelItemActionMenu(
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onAddToCollection: (() -> Unit)? = null,
    onShowDetails: () -> Unit,
    onOpenWith: () -> Unit,
    onShare: () -> Unit,
    onRemoveRecent: (() -> Unit)? = null
) {
    val haptics = rememberFilionHaptics()
    var expanded by remember { mutableStateOf(false) }

    Box {
        IconButton(
            onClick = {
                haptics.tap()
                expanded = true
            },
            shapes = IconButtonDefaults.shapes(),
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = stringResource(R.string.model_actions),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                modifier = Modifier.size(18.dp)
            )
        }

        if (expanded) {
            DropdownMenuPopup(
                expanded = true,
                onDismissRequest = { expanded = false }
            ) {
                val primaryCount = 2 + (if (onAddToCollection != null) 1 else 0) + (if (onRemoveRecent != null) 1 else 0)
                DropdownMenuGroup(
                    shapes = MenuDefaults.groupShape(0, 2),
                    containerColor = MenuDefaults.groupVibrantContainerColor
                ) {
                    var idx = 0
                    DropdownMenuItem(
                        onClick = {
                            haptics.tap()
                            expanded = false
                            onToggleFavorite()
                        },
                        text = {
                            Text(
                                stringResource(
                                    if (isFavorite) R.string.remove_from_favorites else R.string.pin_to_favorites
                                )
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarOutline,
                                contentDescription = null
                            )
                        },
                        shape = MenuDefaults.itemShape(idx++, primaryCount).shape,
                        colors = MenuDefaults.itemVibrantColors()
                    )
                    if (onAddToCollection != null) {
                        DropdownMenuItem(
                            onClick = {
                                haptics.tap()
                                expanded = false
                                onAddToCollection()
                            },
                            text = { Text(stringResource(R.string.add_to_collection)) },
                            leadingIcon = {
                                Icon(imageVector = Icons.Default.CollectionsBookmark, contentDescription = null)
                            },
                            shape = MenuDefaults.itemShape(idx++, primaryCount).shape,
                            colors = MenuDefaults.itemVibrantColors()
                        )
                    }
                    DropdownMenuItem(
                        onClick = {
                            haptics.tap()
                            expanded = false
                            onShowDetails()
                        },
                        text = { Text(stringResource(R.string.model_details)) },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Info, contentDescription = null)
                        },
                        shape = MenuDefaults.itemShape(idx++, primaryCount).shape,
                        colors = MenuDefaults.itemVibrantColors()
                    )
                    if (onRemoveRecent != null) {
                        DropdownMenuItem(
                            onClick = {
                                haptics.tap()
                                expanded = false
                                onRemoveRecent()
                            },
                            text = { Text(stringResource(R.string.remove_from_recents)) },
                            leadingIcon = {
                                Icon(imageVector = Icons.Default.Close, contentDescription = null)
                            },
                            shape = MenuDefaults.itemShape(idx, primaryCount).shape,
                            colors = MenuDefaults.itemVibrantColors()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(MenuDefaults.GroupSpacing))

                DropdownMenuGroup(
                    shapes = MenuDefaults.groupShape(1, 2),
                    containerColor = MenuDefaults.groupVibrantContainerColor
                ) {
                    DropdownMenuItem(
                        onClick = {
                            haptics.tap()
                            expanded = false
                            onOpenWith()
                        },
                        text = { Text(stringResource(R.string.image_gallery_open_with)) },
                        leadingIcon = {
                            Icon(imageVector = Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                        },
                        shape = MenuDefaults.itemShape(0, 2).shape,
                        colors = MenuDefaults.itemVibrantColors()
                    )
                    DropdownMenuItem(
                        onClick = {
                            haptics.tap()
                            expanded = false
                            onShare()
                        },
                        text = { Text(stringResource(R.string.share)) },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Share, contentDescription = null)
                        },
                        shape = MenuDefaults.itemShape(1, 2).shape,
                        colors = MenuDefaults.itemVibrantColors()
                    )
                }
            }
        }
    }
}
