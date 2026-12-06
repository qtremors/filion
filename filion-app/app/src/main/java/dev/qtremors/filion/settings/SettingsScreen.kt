@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.qtremors.filion.settings

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.filion.FolderItem
import dev.qtremors.filion.R
import dev.qtremors.filion.theme.expressiveSegmentedShapes
import dev.qtremors.filion.theme.spacing
import dev.qtremors.filion.ui.ExpressiveSwitch
import dev.qtremors.filion.ui.FilionListSurface
import dev.qtremors.filion.ui.FilionScreenScaffold
import dev.qtremors.filion.ui.FilionSectionHeader
import dev.qtremors.filion.ui.FilionStaticSegmentedItem
import dev.qtremors.filion.ui.FilionTonalIconButton
import dev.qtremors.filion.ui.IconBadge
import dev.qtremors.filion.ui.filionConnectedShapes
import dev.qtremors.filion.ui.filionConnectedToggleColors
import dev.qtremors.filion.ui.filionSegmentedColors
import dev.qtremors.filion.ui.filionTopAppBarColors
import dev.qtremors.filion.ui.formatViewerFileSize
import dev.qtremors.filion.ui.rememberFilionHaptics
import dev.qtremors.filion.ui.showFilionToast
import dev.qtremors.filion.viewer.ModelThumbnailCache
import dev.qtremors.filion.viewer.ModelViewerBackground
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    themeAccent: ThemeAccent,
    dynamicColor: Boolean,
    dynamicColorAvailable: Boolean,
    hapticsEnabled: Boolean,
    defaultViewerBackground: ModelViewerBackground,
    folders: List<FolderItem>,
    canvasHapticsLevel: CanvasHapticsLevel,
    canvasPinTopToolbar: Boolean,
    canvasProgressiveBlur: Boolean,
    canvasStylusOnlyMode: Boolean,
    onThemeModeChange: (ThemeMode) -> Unit,
    onThemeAccentChange: (ThemeAccent) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onHapticsEnabledChange: (Boolean) -> Unit,
    onDefaultViewerBackgroundChange: (ModelViewerBackground) -> Unit,
    onCanvasHapticsLevelChange: (CanvasHapticsLevel) -> Unit,
    onCanvasPinTopToolbarChange: (Boolean) -> Unit,
    onCanvasProgressiveBlurChange: (Boolean) -> Unit,
    onCanvasStylusOnlyModeChange: (Boolean) -> Unit,
    onAddFolder: () -> Unit,
    onRemoveFolder: (Uri) -> Unit,
    onOpenAbout: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val haptics = rememberFilionHaptics()
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    var folderPendingRemoval by remember { mutableStateOf<FolderItem?>(null) }
    var thumbCacheBytes by remember { mutableLongStateOf(0L) }
    val thumbRevision = ModelThumbnailCache.revision

    LaunchedEffect(thumbRevision) {
        thumbCacheBytes = withContext(Dispatchers.IO) {
            ModelThumbnailCache.cacheSizeBytes(context)
        }
    }

    FilionScreenScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings_title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = filionTopAppBarColors(),
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    FilionTonalIconButton(
                        onClick = {
                            haptics.tap()
                            onNavigateBack()
                        },
                        containerColor = MaterialTheme.colorScheme.surfaceBright,
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding())
                .padding(horizontal = MaterialTheme.spacing.screenGutter),
            contentPadding = PaddingValues(
                top = MaterialTheme.spacing.medium,
                bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                    MaterialTheme.spacing.large
            ),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Appearance Section
            item(key = "section_appearance") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FilionSectionHeader(text = stringResource(R.string.section_appearance))
                    FilionListSurface {
                        ThemeModeSelector(
                            currentMode = themeMode,
                            onModeSelected = onThemeModeChange
                        )
                    }
                    FilionListSurface {
                        AccentColorSelector(
                            currentAccent = themeAccent,
                            dynamicColorActive = dynamicColor && dynamicColorAvailable,
                            onAccentSelected = onThemeAccentChange
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                        SegmentedListItem(
                            checked = dynamicColor && dynamicColorAvailable,
                            onCheckedChange = onDynamicColorChange,
                            enabled = dynamicColorAvailable,
                            shapes = expressiveSegmentedShapes(index = 0, count = 2),
                            leadingContent = {
                                IconBadge(icon = Icons.Default.Palette, key = "dynamic_color")
                            },
                            content = { Text(stringResource(R.string.dynamic_color)) },
                            supportingContent = {
                                Text(
                                    if (dynamicColorAvailable) {
                                        stringResource(R.string.dynamic_color_description)
                                    } else {
                                        stringResource(R.string.dynamic_color_unavailable)
                                    }
                                )
                            },
                            trailingContent = {
                                ExpressiveSwitch(
                                    checked = dynamicColor && dynamicColorAvailable,
                                    onCheckedChange = null,
                                    enabled = dynamicColorAvailable
                                )
                            },
                            colors = filionSegmentedColors()
                        )
                        SegmentedListItem(
                            checked = hapticsEnabled,
                            onCheckedChange = onHapticsEnabledChange,
                            shapes = expressiveSegmentedShapes(index = 1, count = 2),
                            leadingContent = {
                                IconBadge(icon = Icons.Default.Vibration, key = "haptics")
                            },
                            content = { Text(stringResource(R.string.haptics_feedback)) },
                            supportingContent = { Text(stringResource(R.string.haptics_feedback_description)) },
                            trailingContent = {
                                ExpressiveSwitch(
                                    checked = hapticsEnabled,
                                    onCheckedChange = null
                                )
                            },
                            colors = filionSegmentedColors()
                        )
                    }
                }
            }

            // 3D Viewer Section
            item(key = "section_viewer") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FilionSectionHeader(text = stringResource(R.string.section_viewer))
                    FilionListSurface {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.viewer_default_background),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val modes = listOf(
                                ModelViewerBackground.Theme to stringResource(R.string.model_viewer_background_theme),
                                ModelViewerBackground.White to stringResource(R.string.model_viewer_background_white),
                                ModelViewerBackground.Black to stringResource(R.string.model_viewer_background_black)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                            ) {
                                modes.forEachIndexed { index, (mode, label) ->
                                    ToggleButton(
                                        checked = defaultViewerBackground == mode,
                                        onCheckedChange = {
                                            haptics.tap()
                                            onDefaultViewerBackgroundChange(mode)
                                        },
                                        modifier = Modifier.weight(1f),
                                        shapes = filionConnectedShapes(index, modes.size),
                                        colors = filionConnectedToggleColors(
                                            uncheckedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                        )
                                    ) {
                                        Text(label, maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }
                    }

                    SegmentedListItem(
                        onClick = {
                            if (thumbCacheBytes > 0L) {
                                haptics.tap()
                                scope.launch {
                                    ModelThumbnailCache.clear(context)
                                    thumbCacheBytes = 0L
                                    context.showFilionToast(resources.getString(R.string.thumbnail_cache_cleared))
                                }
                            }
                        },
                        enabled = thumbCacheBytes > 0L,
                        shapes = expressiveSegmentedShapes(index = 0, count = 1),
                        leadingContent = {
                            IconBadge(icon = Icons.Default.CleaningServices, key = "thumb_cache")
                        },
                        content = { Text(stringResource(R.string.thumbnail_cache_title)) },
                        supportingContent = {
                            Text(
                                if (thumbCacheBytes > 0L) {
                                    formatViewerFileSize(thumbCacheBytes)
                                } else {
                                    stringResource(R.string.thumbnail_cache_empty)
                                }
                            )
                        },
                        trailingContent = if (thumbCacheBytes > 0L) {
                            {
                                Text(
                                    text = stringResource(R.string.clear),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else null,
                        colors = filionSegmentedColors()
                    )
                }
            }

            // Scan Folders Section
            item(key = "section_folders") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilionSectionHeader(text = stringResource(R.string.section_scan_folders))
                        FilledTonalButton(
                            onClick = {
                                haptics.tap()
                                onAddFolder()
                            },
                            shapes = ButtonDefaults.shapes(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.add_folder))
                        }
                    }

                    if (folders.isEmpty()) {
                        SegmentedListItem(
                            onClick = onAddFolder,
                            shapes = expressiveSegmentedShapes(index = 0, count = 1),
                            content = {
                                Text(
                                    text = stringResource(R.string.no_scan_folders_settings),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            colors = filionSegmentedColors()
                        )
                    } else {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
                        ) {
                            folders.forEachIndexed { index, folder ->
                                val readablePath = remember(folder.uri) {
                                    formatReadableFolderPath(folder.uri)
                                }
                                FilionStaticSegmentedItem(
                                    index = index,
                                    count = folders.size,
                                    leadingContent = {
                                        IconBadge(icon = Icons.Default.Folder, key = folder.displayName)
                                    },
                                    headlineContent = { Text(folder.displayName) },
                                    supportingContent = {
                                        Text(
                                            text = readablePath,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    trailingContent = {
                                        IconButton(
                                            onClick = {
                                                haptics.tap()
                                                folderPendingRemoval = folder
                                            },
                                            shapes = IconButtonDefaults.shapes()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = stringResource(
                                                    R.string.remove_folder,
                                                    folder.displayName
                                                ),
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Canvas Section
            item(key = "section_canvas") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FilionSectionHeader(text = stringResource(R.string.section_canvas))
                    FilionListSurface {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.canvas_haptics),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                            ) {
                                val levels = listOf(
                                    CanvasHapticsLevel.OFF to stringResource(R.string.canvas_haptics_off),
                                    CanvasHapticsLevel.MINIMAL to stringResource(R.string.canvas_haptics_minimal),
                                    CanvasHapticsLevel.FULL to stringResource(R.string.canvas_haptics_full)
                                )
                                levels.forEachIndexed { index, (level, label) ->
                                    ToggleButton(
                                        checked = canvasHapticsLevel == level,
                                        onCheckedChange = {
                                            haptics.tap()
                                            onCanvasHapticsLevelChange(level)
                                        },
                                        modifier = Modifier.weight(1f),
                                        shapes = filionConnectedShapes(index, levels.size),
                                        colors = filionConnectedToggleColors(
                                            uncheckedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                        )
                                    ) {
                                        Text(label, maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
                    ) {
                        SegmentedListItem(
                            checked = canvasPinTopToolbar,
                            onCheckedChange = onCanvasPinTopToolbarChange,
                            shapes = expressiveSegmentedShapes(index = 0, count = 3),
                            leadingContent = {
                                IconBadge(icon = Icons.Default.PushPin, key = "pin_top_bar")
                            },
                            content = { Text(stringResource(R.string.canvas_pin_top_bar)) },
                            supportingContent = { Text(stringResource(R.string.canvas_pin_top_bar_description)) },
                            trailingContent = {
                                ExpressiveSwitch(
                                    checked = canvasPinTopToolbar,
                                    onCheckedChange = null
                                )
                            },
                            colors = filionSegmentedColors()
                        )

                        SegmentedListItem(
                            checked = canvasProgressiveBlur,
                            onCheckedChange = onCanvasProgressiveBlurChange,
                            shapes = expressiveSegmentedShapes(index = 1, count = 3),
                            leadingContent = {
                                IconBadge(icon = Icons.Default.BlurOn, key = "edge_blur")
                            },
                            content = { Text(stringResource(R.string.canvas_edge_blur)) },
                            supportingContent = { Text(stringResource(R.string.canvas_edge_blur_description)) },
                            trailingContent = {
                                ExpressiveSwitch(
                                    checked = canvasProgressiveBlur,
                                    onCheckedChange = null
                                )
                            },
                            colors = filionSegmentedColors()
                        )

                        SegmentedListItem(
                            checked = canvasStylusOnlyMode,
                            onCheckedChange = onCanvasStylusOnlyModeChange,
                            shapes = expressiveSegmentedShapes(index = 2, count = 3),
                            leadingContent = {
                                IconBadge(icon = Icons.Default.Edit, key = "stylus_only")
                            },
                            content = { Text(stringResource(R.string.canvas_stylus_only)) },
                            supportingContent = { Text(stringResource(R.string.canvas_stylus_only_description)) },
                            trailingContent = {
                                ExpressiveSwitch(
                                    checked = canvasStylusOnlyMode,
                                    onCheckedChange = null
                                )
                            },
                            colors = filionSegmentedColors()
                        )
                    }
                }
            }

            // Info Section
            item(key = "section_info") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FilionSectionHeader(text = stringResource(R.string.section_info))
                    SegmentedListItem(
                        onClick = {
                            haptics.tap()
                            onOpenAbout()
                        },
                        shapes = expressiveSegmentedShapes(index = 0, count = 1),
                        leadingContent = {
                            IconBadge(icon = Icons.Default.Info, key = "about")
                        },
                        content = { Text(stringResource(R.string.about_title)) },
                        supportingContent = { Text(stringResource(R.string.about_description)) },
                        trailingContent = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null
                            )
                        },
                        colors = filionSegmentedColors()
                    )
                }
            }
        }
    }

    val pendingFolder = folderPendingRemoval
    if (pendingFolder != null) {
        AlertDialog(
            onDismissRequest = { folderPendingRemoval = null },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            icon = {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text(stringResource(R.string.remove_folder_confirm_title)) },
            text = {
                Text(stringResource(R.string.remove_folder_confirm_message, pendingFolder.displayName))
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.tap()
                        folderPendingRemoval = null
                        onRemoveFolder(pendingFolder.uri)
                    },
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(stringResource(R.string.remove))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { folderPendingRemoval = null },
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(stringResource(R.string.canvas_cancel))
                }
            }
        )
    }
}
