@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.qtremors.filion.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.material3.SmallExtendedFloatingActionButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import dev.qtremors.filion.ui.IconBadge
import dev.qtremors.filion.ui.LazyListScrollbarState
import dev.qtremors.filion.ui.ModelDetailsSheet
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
    var selectedModelKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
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
        selectedModelKeys = if (key in selectedModelKeys) {
            selectedModelKeys - key
        } else {
            selectedModelKeys + key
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

    val labelForIndex = remember(displayedModels, headerItemCount, sortOrder, viewMode) {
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

    BackHandler(enabled = isSelectionMode) {
        selectedModelKeys = emptySet()
    }

    BackHandler(enabled = isSearchActive && !isSelectionMode) {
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
                        IconButton(
                            onClick = {
                                haptics.tap()
                                selectedModelKeys = emptySet()
                            },
                            shapes = IconButtonDefaults.shapes()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.clear_selection)
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                haptics.tap()
                                val allVisibleKeys = displayedModels.map { it.canonicalKey }.toSet()
                                selectedModelKeys = if (selectedModelKeys.containsAll(allVisibleKeys)) {
                                    emptySet()
                                } else {
                                    allVisibleKeys
                                }
                            },
                            shapes = IconButtonDefaults.shapes()
                        ) {
                            Icon(
                                imageVector = Icons.Default.SelectAll,
                                contentDescription = stringResource(R.string.select_all)
                            )
                        }
                        val allFav = selectedModelKeys.all { it in favoriteModelKeys }
                        IconButton(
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
                                selectedModelKeys = emptySet()
                            },
                            shapes = IconButtonDefaults.shapes()
                        ) {
                            Icon(
                                imageVector = if (allFav) Icons.Default.Star else Icons.Default.StarOutline,
                                contentDescription = stringResource(
                                    if (allFav) R.string.remove_from_favorites else R.string.pin_to_favorites
                                )
                            )
                        }
                        IconButton(
                            onClick = {
                                haptics.tap()
                                collectionsSheetTargets = selectedModelKeys
                            },
                            shapes = IconButtonDefaults.shapes()
                        ) {
                            Icon(
                                imageVector = Icons.Default.CollectionsBookmark,
                                contentDescription = stringResource(R.string.add_to_collection)
                            )
                        }
                        IconButton(
                            onClick = {
                                haptics.tap()
                                val chosen = localModels.filter { it.canonicalKey in selectedModelKeys }
                                if (chosen.isNotEmpty()) {
                                    onShareMultipleModels(chosen)
                                }
                                selectedModelKeys = emptySet()
                            },
                            shapes = IconButtonDefaults.shapes()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = stringResource(R.string.share)
                            )
                        }
                    }
                )
            } else if (isSearchActive) {
                TopAppBar(
                    title = {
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
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            trailingIcon = if (searchQuery.isNotEmpty()) {
                                {
                                    IconButton(
                                        onClick = { onSearchQueryChange("") },
                                        shapes = IconButtonDefaults.shapes()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = stringResource(R.string.clear_search),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            } else null,
                            singleLine = true,
                            shape = CircleShape,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceBright,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceBright
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 8.dp)
                                .focusRequester(focusRequester)
                        )
                    },
                    colors = filionTopAppBarColors(),
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                haptics.tap()
                                onSearchActiveChange(false)
                                onSearchQueryChange("")
                            },
                            shapes = IconButtonDefaults.shapes()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.back)
                            )
                        }
                    }
                )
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
                        if (localModels.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    haptics.tap()
                                    onSearchActiveChange(true)
                                },
                                shapes = IconButtonDefaults.shapes()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = stringResource(R.string.search_models)
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                haptics.tap()
                                onRefresh()
                            },
                            shapes = IconButtonDefaults.shapes()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.refresh_models)
                            )
                        }
                        IconButton(
                            onClick = {
                                haptics.tap()
                                onOpenCanvas()
                            },
                            shapes = IconButtonDefaults.shapes()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Draw,
                                contentDescription = stringResource(R.string.canvas_title)
                            )
                        }
                        IconButton(
                            onClick = {
                                haptics.tap()
                                onOpenSettings()
                            },
                            shapes = IconButtonDefaults.shapes()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = stringResource(R.string.open_settings)
                            )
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
                                        TextButton(
                                            onClick = onAddFolder,
                                            shapes = ButtonDefaults.shapes()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(stringResource(R.string.add_folder))
                                        }
                                    }

                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        contentPadding = PaddingValues(vertical = 2.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        item(key = "folder_all") {
                                            val isAllSelected = selectedFolderUri == null &&
                                                !showFavoritesOnly &&
                                                selectedCollectionId == null
                                            FilterChip(
                                                selected = isAllSelected,
                                                onClick = {
                                                    haptics.tap()
                                                    onShowFavoritesOnlyChange(false)
                                                    onSelectedCollectionIdChange(null)
                                                    onSelectedFolderUriChange(null)
                                                },
                                                label = {
                                                    Text(
                                                        stringResource(R.string.all_folders),
                                                        fontWeight = if (isAllSelected) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Default.FolderOpen,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                },
                                                trailingIcon = if (localModels.isNotEmpty()) {
                                                    {
                                                        Text(
                                                            text = localModels.size.toString(),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                } else null,
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                ),
                                                shape = CircleShape
                                            )
                                        }

                                        if (favoriteCount > 0 || showFavoritesOnly) {
                                            item(key = "folder_favorites") {
                                                FilterChip(
                                                    selected = showFavoritesOnly,
                                                    onClick = {
                                                        haptics.tap()
                                                        val next = !showFavoritesOnly
                                                        onShowFavoritesOnlyChange(next)
                                                        if (next) {
                                                            onSelectedFolderUriChange(null)
                                                            onSelectedCollectionIdChange(null)
                                                        }
                                                    },
                                                    label = {
                                                        Text(
                                                            stringResource(R.string.favorites),
                                                            fontWeight = if (showFavoritesOnly) FontWeight.Bold else FontWeight.Normal
                                                        )
                                                    },
                                                    leadingIcon = {
                                                        Icon(
                                                            imageVector = Icons.Default.Star,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    },
                                                    trailingIcon = {
                                                        Text(
                                                            text = favoriteCount.toString(),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                    ),
                                                    shape = CircleShape
                                                )
                                            }
                                        }

                                        items(collections, key = { "col_${it.id}" }) { col ->
                                            val isColSelected = !showFavoritesOnly && selectedCollectionId == col.id
                                            val colCount = localModels.count { it.canonicalKey in col.modelKeys }
                                            FilterChip(
                                                selected = isColSelected,
                                                onClick = {
                                                    haptics.tap()
                                                    onShowFavoritesOnlyChange(false)
                                                    onSelectedFolderUriChange(null)
                                                    onSelectedCollectionIdChange(if (isColSelected) null else col.id)
                                                },
                                                label = {
                                                    Text(
                                                        text = col.name,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        fontWeight = if (isColSelected) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Default.CollectionsBookmark,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                },
                                                trailingIcon = {
                                                    Text(
                                                        text = colCount.toString(),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                ),
                                                shape = CircleShape
                                            )
                                        }

                                        items(folders, key = { it.uri.toString() }) { folder ->
                                            val folderUriStr = folder.uri.toString()
                                            val isFolderSelected = !showFavoritesOnly &&
                                                selectedCollectionId == null &&
                                                selectedFolderUri == folderUriStr
                                            val folderModelCount = folderModelCounts[folderUriStr] ?: 0
                                            FilterChip(
                                                selected = isFolderSelected,
                                                onClick = {
                                                    haptics.tap()
                                                    onShowFavoritesOnlyChange(false)
                                                    onSelectedCollectionIdChange(null)
                                                    onSelectedFolderUriChange(if (isFolderSelected) null else folderUriStr)
                                                },
                                                label = {
                                                    Text(
                                                        text = folder.displayName,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        fontWeight = if (isFolderSelected) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Default.Folder,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                },
                                                trailingIcon = {
                                                    Text(
                                                        text = folderModelCount.toString(),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                ),
                                                shape = CircleShape
                                            )
                                        }

                                        item(key = "manage_collections") {
                                            FilterChip(
                                                selected = false,
                                                onClick = {
                                                    haptics.tap()
                                                    collectionsSheetTargets = emptySet()
                                                },
                                                label = { Text(stringResource(R.string.collections)) },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Default.Add,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                },
                                                shape = CircleShape
                                            )
                                        }
                                    }

                                    if (formatCounts.size > 1) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            item(key = "format_all") {
                                                val allFmt = selectedFormatBadge == null
                                                FilterChip(
                                                    selected = allFmt,
                                                    onClick = {
                                                        haptics.tap()
                                                        onSelectedFormatBadgeChange(null)
                                                    },
                                                    label = {
                                                        Text(
                                                            stringResource(R.string.format_all),
                                                            style = MaterialTheme.typography.labelMedium
                                                        )
                                                    },
                                                    shape = CircleShape,
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                                    )
                                                )
                                            }
                                            items(formatCounts, key = { "fmt_${it.key}" }) { (badge, count) ->
                                                val selected = selectedFormatBadge == badge
                                                FilterChip(
                                                    selected = selected,
                                                    onClick = {
                                                        haptics.tap()
                                                        onSelectedFormatBadgeChange(if (selected) null else badge)
                                                    },
                                                    label = {
                                                        Text(
                                                            "$badge • $count",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                        )
                                                    },
                                                    shape = CircleShape,
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                                    )
                                                )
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
                                        TextButton(
                                            onClick = {
                                                haptics.tap()
                                                showClearRecentsConfirm = true
                                            },
                                            shapes = ButtonDefaults.shapes()
                                        ) {
                                            Text(stringResource(R.string.clear_recents))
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
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    if (!isSearchActive && (selectedFolderItem != null || selectedCollection != null || selectedFormatBadge != null || showFavoritesOnly)) {
                                        TextButton(
                                            onClick = {
                                                onShowFavoritesOnlyChange(false)
                                                onSelectedCollectionIdChange(null)
                                                onSelectedFormatBadgeChange(null)
                                                onSelectedFolderUriChange(null)
                                            },
                                            shapes = ButtonDefaults.shapes()
                                        ) {
                                            Text(stringResource(R.string.show_all))
                                        }
                                    } else if (!isSearchActive && folders.isEmpty()) {
                                        TextButton(
                                            onClick = onAddFolder,
                                            shapes = ButtonDefaults.shapes()
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(stringResource(R.string.add_folder))
                                        }
                                    }

                                    if (!isSearchActive && localModels.isNotEmpty()) {
                                        IconButton(
                                            onClick = {
                                                haptics.tap()
                                                showOverviewSheet = true
                                            },
                                            shapes = IconButtonDefaults.shapes()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Insights,
                                                contentDescription = stringResource(R.string.library_overview),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    if (displayedModels.isNotEmpty()) {
                                        IconButton(
                                            onClick = {
                                                haptics.tap()
                                                onViewModeChange(
                                                    if (viewMode == HomeViewMode.LIST) HomeViewMode.GRID else HomeViewMode.LIST
                                                )
                                            },
                                            shapes = IconButtonDefaults.shapes()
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
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    if (displayedModels.size > 1) {
                                        Box {
                                            IconButton(
                                                onClick = {
                                                    haptics.tap()
                                                    sortMenuExpanded = true
                                                },
                                                shapes = IconButtonDefaults.shapes()
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.Sort,
                                                    contentDescription = stringResource(R.string.sort_models),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            DropdownMenuPopup(
                                                expanded = sortMenuExpanded,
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
                            key = { _, row -> "grid_${row.first().canonicalKey}" }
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
                            key = { _, model -> model.canonicalKey }
                        ) { index, model ->
                            val isLastViewed = lastViewedModelKey != null && model.canonicalKey == lastViewedModelKey
                            val isFav = model.canonicalKey in favoriteModelKeys
                            val isSelected = model.canonicalKey in selectedModelKeys
                            val metadata = if (model.folderName.isNotBlank()) {
                                "${model.folderName} • ${formatViewerFileSize(model.sizeBytes)}"
                            } else {
                                formatViewerFileSize(model.sizeBytes)
                            }
                            SegmentedListItem(
                                onClick = {
                                    if (isSelectionMode) {
                                        toggleModelSelection(model.canonicalKey)
                                    } else {
                                        haptics.tap()
                                        onSelectLocalModel(model, displayedModels)
                                    }
                                },
                                onLongClick = { toggleModelSelection(model.canonicalKey) },
                                shapes = expressiveSegmentedShapes(index = index, count = displayedModels.size),
                                leadingContent = {
                                    if (isSelected) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(42.dp)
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
                                        if (isFav) {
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
                                    val badge = modelFormatBadge(model.displayName, model.mimeType)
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
                                trailingContent = {
                                    ModelItemActionMenu(
                                        isFavorite = isFav,
                                        onToggleFavorite = { onToggleFavorite(model) },
                                        onAddToCollection = { collectionsSheetTargets = setOf(model.canonicalKey) },
                                        onShowDetails = { detailsModel = model },
                                        onOpenWith = { onOpenModelWith(model) },
                                        onShare = { onShareModel(model) }
                                    )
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

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        end = 16.dp,
                        bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp
                    )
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
                    modifier = Modifier.animateFloatingActionButton(
                        visible = showScrollToTop,
                        alignment = Alignment.BottomEnd
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowUp,
                        contentDescription = stringResource(R.string.scroll_to_top)
                    )
                }

                if (!isSearchActive && !isSelectionMode) {
                    SmallExtendedFloatingActionButton(
                        onClick = {
                            haptics.tap()
                            onSelectFile()
                        },
                        expanded = !showScrollToTop,
                        icon = {
                            Icon(
                                imageVector = Icons.Default.FolderOpen,
                                contentDescription = stringResource(R.string.open_model)
                            )
                        },
                        text = { Text(stringResource(R.string.open_model)) },
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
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
                    selectedModelKeys = emptySet()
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
                selectedModelKeys = emptySet()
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

            val gridBadge = modelFormatBadge(model.displayName, model.mimeType)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(end = 8.dp)
            ) {
                if (gridBadge != "GLB") {
                    ModelFormatPill(badge = gridBadge)
                }
                Text(
                    text = if (model.folderName.isNotBlank()) {
                        "${model.folderName} • ${formatViewerFileSize(model.sizeBytes)}"
                    } else {
                        formatViewerFileSize(model.sizeBytes)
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

        DropdownMenuPopup(
            expanded = expanded,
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
