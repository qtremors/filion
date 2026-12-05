@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.qtremors.filion.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ViewInAr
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
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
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
import dev.qtremors.filion.ui.LazyListScrollbarState
import dev.qtremors.filion.ui.formatViewerFileSize
import dev.qtremors.filion.ui.rememberFilionHaptics
import kotlinx.coroutines.launch

internal fun filterAndSortModels(
    localModels: List<ModelTarget>,
    selectedFolder: FolderItem?,
    searchQuery: String,
    sortOrder: ModelSortOrder
): List<ModelTarget> {
    val folderFiltered = if (selectedFolder == null) {
        localModels
    } else {
        localModels.filter { it.belongsToFolder(selectedFolder) }
    }
    val trimmed = searchQuery.trim()
    val queryFiltered = if (trimmed.isEmpty()) {
        folderFiltered
    } else {
        folderFiltered.filter {
            it.displayName.contains(trimmed, ignoreCase = true) ||
                it.folderName.contains(trimmed, ignoreCase = true)
        }
    }
    return queryFiltered.sortedByOrder(sortOrder)
}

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
    sortOrder: ModelSortOrder = ModelSortOrder.NAME_ASC,
    onSortOrderChange: (ModelSortOrder) -> Unit = {},
    lastViewedModelKey: String? = null,
    modifier: Modifier = Modifier
) {
    val scrollbarState = remember(listState) { LazyListScrollbarState(listState) }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(topAppBarState)
    val pullRefreshState = rememberPullToRefreshState()
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val haptics = rememberFilionHaptics()
    val scope = rememberCoroutineScope()
    var sortMenuExpanded by remember { mutableStateOf(false) }

    val folderModelCounts = remember(localModels, folders) {
        folders.associate { folder ->
            folder.uri.toString() to localModels.count { it.belongsToFolder(folder) }
        }
    }

    val selectedFolderItem = remember(folders, selectedFolderUri) {
        folders.firstOrNull { it.uri.toString() == selectedFolderUri }
    }

    val displayedModels = remember(localModels, selectedFolderItem, searchQuery, sortOrder) {
        filterAndSortModels(
            localModels = localModels,
            selectedFolder = selectedFolderItem,
            searchQuery = searchQuery,
            sortOrder = sortOrder
        )
    }

    val showHeader = (isSearchActive && searchQuery.isNotBlank()) ||
        selectedFolderItem != null ||
        displayedModels.isNotEmpty()

    // Exact number of LazyColumn header items preceding the models list
    val headerItemCount = remember(isSearchActive, folders, localModels, recentModels, showHeader) {
        var count = 0
        if (!isSearchActive) {
            count += 1 // hero_action_card
            if (folders.isNotEmpty() || localModels.isNotEmpty()) count += 1 // folders_section
            if (recentModels.isNotEmpty()) count += 1 // recently_opened_section
        }
        if (showHeader) count += 1 // models_header
        count
    }

    val labelForIndex = remember(displayedModels, headerItemCount, sortOrder) {
        { rawLazyIndex: Int ->
            if (displayedModels.isEmpty()) {
                ""
            } else {
                val modelIndex = (rawLazyIndex - headerItemCount).coerceIn(0, displayedModels.lastIndex)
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

    val showScrollToTop by remember(listState, headerItemCount) {
        derivedStateOf { listState.firstVisibleItemIndex >= headerItemCount + 6 }
    }

    BackHandler(enabled = isSearchActive) {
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
            if (isSearchActive) {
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
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 8.dp)
                                .focusRequester(focusRequester)
                        )
                    },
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
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = MaterialTheme.spacing.screenGutter),
                    contentPadding = PaddingValues(
                        top = MaterialTheme.spacing.medium,
                        bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 72.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
                ) {
                    // Hero Action Card (only visible when not actively searching)
                    if (!isSearchActive) {
                        item(key = "hero_action_card") {
                            Card(
                                shape = RoundedCornerShape(24.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp)
                                    .bounceClickable(onClick = onSelectFile)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(52.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.FolderOpen,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.open_model),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = stringResource(R.string.open_model_description),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.6f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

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
                                            val isAllSelected = selectedFolderUri == null
                                            FilterChip(
                                                selected = isAllSelected,
                                                onClick = {
                                                    haptics.tap()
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

                                        items(folders, key = { it.uri.toString() }) { folder ->
                                            val folderUriStr = folder.uri.toString()
                                            val isFolderSelected = selectedFolderUri == folderUriStr
                                            val folderModelCount = folderModelCounts[folderUriStr] ?: 0
                                            FilterChip(
                                                selected = isFolderSelected,
                                                onClick = {
                                                    haptics.tap()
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
                                            onClick = onClearRecentModels,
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
                                            Card(
                                                shape = RoundedCornerShape(18.dp),
                                                colors = CardDefaults.cardColors(
                                                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                                                ),
                                                modifier = Modifier
                                                    .width(180.dp)
                                                    .bounceClickable { onSelectLocalModel(recent, displayedModels) }
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(14.dp)
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = MaterialTheme.colorScheme.primaryContainer,
                                                        modifier = Modifier.size(40.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = Icons.Default.ViewInAr,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                                modifier = Modifier.size(22.dp)
                                                            )
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.height(10.dp))
                                                    Text(
                                                        text = recent.displayName,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Spacer(modifier = Modifier.height(2.dp))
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
                                    if (!isSearchActive && selectedFolderItem != null) {
                                        TextButton(
                                            onClick = { onSelectedFolderUriChange(null) },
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
                            } else if (selectedFolderItem != null) {
                                EmptyState(
                                    icon = Icons.Default.FolderOpen,
                                    title = stringResource(R.string.no_models_in_folder),
                                    description = stringResource(R.string.no_models_in_folder_description),
                                    actionLabel = stringResource(R.string.show_all),
                                    onAction = { onSelectedFolderUriChange(null) }
                                )
                            } else {
                                EmptyState(
                                    icon = Icons.Default.ViewInAr,
                                    title = stringResource(R.string.no_models_found),
                                    description = stringResource(R.string.no_models_description),
                                    actionLabel = stringResource(R.string.add_scan_folder),
                                    onAction = onAddFolder
                                )
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = displayedModels,
                            key = { _, model -> model.canonicalKey }
                        ) { index, model ->
                            val isLastViewed = lastViewedModelKey != null && model.canonicalKey == lastViewedModelKey
                            val metadata = if (model.folderName.isNotBlank()) {
                                "${model.folderName} • ${formatViewerFileSize(model.sizeBytes)}"
                            } else {
                                formatViewerFileSize(model.sizeBytes)
                            }
                            SegmentedListItem(
                                onClick = {
                                    haptics.tap()
                                    onSelectLocalModel(model, displayedModels)
                                },
                                shapes = expressiveSegmentedShapes(index = index, count = displayedModels.size),
                                leadingContent = {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isLastViewed) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                        },
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.ViewInAr,
                                                contentDescription = null,
                                                tint = if (isLastViewed) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    MaterialTheme.colorScheme.primary
                                                },
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                },
                                content = {
                                    Text(
                                        text = model.displayName,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (isLastViewed) FontWeight.Bold else FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                supportingContent = {
                                    Text(
                                        text = metadata,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                trailingContent = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = if (isLastViewed) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                colors = ListItemDefaults.segmentedColors(
                                    containerColor = if (isLastViewed) {
                                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainer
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

            AnimatedVisibility(
                visible = showScrollToTop,
                enter = scaleIn(animationSpec = FilionMotion.spatialSpring()) + fadeIn(FilionMotion.rememberTween(160)),
                exit = scaleOut(animationSpec = FilionMotion.spatialSpring()) + fadeOut(FilionMotion.rememberTween(140)),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        end = 24.dp,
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
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowUp,
                        contentDescription = stringResource(R.string.scroll_to_top)
                    )
                }
            }
        }
    }
}
