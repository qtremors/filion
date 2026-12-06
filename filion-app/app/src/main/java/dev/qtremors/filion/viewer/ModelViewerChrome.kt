@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class
)

package dev.qtremors.filion.viewer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import dev.qtremors.filion.ui.filionConnectedShapes
import dev.qtremors.filion.ui.filionConnectedToggleColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.filion.R
import dev.qtremors.filion.settings.CameraBookmark
import dev.qtremors.filion.theme.FilionMotion
import dev.qtremors.filion.ui.ExpressiveSwitch
import dev.qtremors.filion.ui.FilionSlider
import dev.qtremors.filion.ui.ViewerSplitButtonGroup
import dev.qtremors.filion.ui.ViewerToolbarAction
import dev.qtremors.filion.ui.rememberFilionHaptics
import kotlin.math.roundToInt

val LocalViewerMarqueeFilenames = staticCompositionLocalOf { false }

@Composable
internal fun ModelViewerTopOverlay(
    visible: Boolean,
    title: String,
    formatBadge: String = "GLB",
    positionLabel: String? = null,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    onOpenPlaylist: (() -> Unit)? = null,
    hasPrevious: Boolean = false,
    hasNext: Boolean = false,
    onPreviousModel: (() -> Unit)? = null,
    onNextModel: (() -> Unit)? = null,
    onNavigateBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val marqueeEnabled = LocalViewerMarqueeFilenames.current
    val haptics = rememberFilionHaptics()
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = FilionMotion.rememberTween(180)) +
            slideInVertically(initialOffsetY = { -it / 2 }, animationSpec = FilionMotion.spatialSpring()),
        exit = fadeOut(animationSpec = FilionMotion.rememberTween(150)) +
            slideOutVertically(targetOffsetY = { -it / 2 }, animationSpec = FilionMotion.spatialSpring()),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            val chromeContainer = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f)
            val chromeBorder = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            val chromeContent = MaterialTheme.colorScheme.onSurface
            val chromeSecondary = MaterialTheme.colorScheme.onSurfaceVariant

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = chromeContainer,
                contentColor = chromeContent,
                border = BorderStroke(1.dp, chromeBorder),
                tonalElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    IconButton(
                        onClick = {
                            haptics.tap()
                            onNavigateBack()
                        },
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = chromeContent
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column(
                        horizontalAlignment = Alignment.Start,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .then(
                                if (onOpenPlaylist != null) {
                                    Modifier.clickable {
                                        haptics.tap()
                                        onOpenPlaylist()
                                    }
                                } else {
                                    Modifier
                                }
                            )
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = title,
                            color = chromeContent,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = if (marqueeEnabled) TextOverflow.Clip else TextOverflow.Ellipsis,
                            modifier = if (marqueeEnabled) Modifier.basicMarquee() else Modifier
                        )
                        val subtitle = if (!positionLabel.isNullOrBlank()) {
                            "$positionLabel • $formatBadge"
                        } else {
                            "$formatBadge • ${stringResource(R.string.model_viewer_multi_touch_hint)}"
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = subtitle,
                                color = chromeSecondary,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = if (marqueeEnabled) TextOverflow.Clip else TextOverflow.Ellipsis,
                                modifier = if (marqueeEnabled) {
                                    Modifier.weight(1f, fill = false).basicMarquee()
                                } else {
                                    Modifier.weight(1f, fill = false)
                                }
                            )
                            if (onOpenPlaylist != null) {
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = stringResource(R.string.model_playlist_open),
                                    tint = chromeSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    if (onToggleFavorite != null) {
                        IconButton(
                            onClick = {
                                haptics.tap()
                                onToggleFavorite()
                            },
                            shapes = IconButtonDefaults.shapes(),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarOutline,
                                contentDescription = stringResource(
                                    if (isFavorite) R.string.remove_from_favorites else R.string.pin_to_favorites
                                ),
                                tint = if (isFavorite) MaterialTheme.colorScheme.primary else chromeContent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    if (hasPrevious || hasNext) {
                        IconButton(
                            onClick = {
                                haptics.tap()
                                onPreviousModel?.invoke()
                            },
                            enabled = hasPrevious,
                            shapes = IconButtonDefaults.shapes(),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.NavigateBefore,
                                contentDescription = stringResource(R.string.model_viewer_previous),
                                tint = if (hasPrevious) chromeContent else chromeContent.copy(alpha = 0.32f)
                            )
                        }
                        IconButton(
                            onClick = {
                                haptics.tap()
                                onNextModel?.invoke()
                            },
                            enabled = hasNext,
                            shapes = IconButtonDefaults.shapes(),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.NavigateNext,
                                contentDescription = stringResource(R.string.model_viewer_next),
                                tint = if (hasNext) chromeContent else chromeContent.copy(alpha = 0.32f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ModelViewerBottomOverlay(
    visible: Boolean,
    state: ModelViewerState,
    animationNames: List<String> = emptyList(),
    bookmarks: List<CameraBookmark> = emptyList(),
    supportsMeshModes: Boolean = false,
    supportsMeshMaterial: Boolean = false,
    hasDimensions: Boolean = false,
    onStateChange: (ModelViewerState) -> Unit,
    onSelectCameraPreset: (CameraAnglePreset) -> Unit = {},
    onSaveBookmark: () -> Unit = {},
    onApplyBookmark: (CameraBookmark) -> Unit = {},
    onDeleteBookmark: (CameraBookmark) -> Unit = {},
    onStartShowcase: () -> Unit = {},
    onResetView: () -> Unit,
    onSaveSnapshot: (() -> Unit)? = null,
    onSketchView: (() -> Unit)? = null,
    onExportGlb: (() -> Unit)? = null,
    onShare: () -> Unit,
    onOpenWith: () -> Unit,
    onOpenCanvas: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = FilionMotion.rememberTween(180)) +
            slideInVertically(initialOffsetY = { it / 2 }, animationSpec = FilionMotion.spatialSpring()),
        exit = fadeOut(animationSpec = FilionMotion.rememberTween(150)) +
            slideOutVertically(targetOffsetY = { it / 2 }, animationSpec = FilionMotion.spatialSpring()),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            AnimatedVisibility(
                visible = state.activeControl != ModelViewerControl.None,
                enter = fadeIn(animationSpec = FilionMotion.rememberTween(160)) +
                    slideInVertically(initialOffsetY = { it / 3 }, animationSpec = FilionMotion.spatialSpring()),
                exit = fadeOut(animationSpec = FilionMotion.rememberTween(140)) +
                    slideOutVertically(targetOffsetY = { it / 3 }, animationSpec = FilionMotion.spatialSpring())
            ) {
                ModelViewerControlDrawer(
                    state = state,
                    animationNames = animationNames,
                    bookmarks = bookmarks,
                    supportsMeshModes = supportsMeshModes,
                    supportsMeshMaterial = supportsMeshMaterial,
                    hasDimensions = hasDimensions,
                    onStateChange = onStateChange,
                    onSelectCameraPreset = onSelectCameraPreset,
                    onSaveBookmark = onSaveBookmark,
                    onApplyBookmark = onApplyBookmark,
                    onDeleteBookmark = onDeleteBookmark,
                    onStartShowcase = onStartShowcase,
                    onResetView = onResetView
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ModelViewerControlButtons(state, onStateChange)
                Spacer(Modifier.weight(1f))
                ModelViewerOverflowMenu(
                    onResetView = onResetView,
                    onSaveSnapshot = onSaveSnapshot,
                    onSketchView = onSketchView,
                    onExportGlb = onExportGlb,
                    onOpenCanvas = onOpenCanvas,
                    onInfo = {
                        onStateChange(state.copy(activeControl = ModelViewerControl.None, infoVisible = true))
                    },
                    onOpenWith = onOpenWith,
                    onShare = onShare
                )
            }
        }
    }
}

@Composable
private fun ModelViewerControlButtons(
    state: ModelViewerState,
    onStateChange: (ModelViewerState) -> Unit
) {
    val haptics = rememberFilionHaptics()
    val chromeContainer = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f)
    val chromeContent = MaterialTheme.colorScheme.onSurface
    val activeContainer = MaterialTheme.colorScheme.primaryContainer
    val activeContent = MaterialTheme.colorScheme.onPrimaryContainer

    ViewerSplitButtonGroup(
        actions = listOf(
            ViewerToolbarAction(
                icon = Icons.Default.ZoomIn,
                contentDescription = stringResource(R.string.model_viewer_zoom),
                tint = if (state.activeControl == ModelViewerControl.Zoom) activeContent else chromeContent,
                containerColor = if (state.activeControl == ModelViewerControl.Zoom) activeContainer else null,
                onClick = {
                    haptics.tap()
                    onStateChange(state.copy(activeControl = state.activeControl.toggled(ModelViewerControl.Zoom)))
                }
            ),
            ViewerToolbarAction(
                icon = Icons.Default.Autorenew,
                contentDescription = stringResource(R.string.model_viewer_auto_rotate),
                tint = if (state.activeControl == ModelViewerControl.AutoRotate || state.autoRotate) activeContent else chromeContent,
                containerColor = if (state.activeControl == ModelViewerControl.AutoRotate || state.autoRotate) activeContainer else null,
                onClick = {
                    haptics.tap()
                    onStateChange(state.copy(activeControl = state.activeControl.toggled(ModelViewerControl.AutoRotate)))
                }
            ),
            ViewerToolbarAction(
                icon = Icons.Default.WbSunny,
                contentDescription = stringResource(R.string.model_viewer_brightness),
                tint = if (state.activeControl == ModelViewerControl.Brightness) activeContent else chromeContent,
                containerColor = if (state.activeControl == ModelViewerControl.Brightness) activeContainer else null,
                onClick = {
                    haptics.tap()
                    onStateChange(state.copy(activeControl = state.activeControl.toggled(ModelViewerControl.Brightness)))
                }
            ),
            ViewerToolbarAction(
                icon = Icons.Default.Palette,
                contentDescription = stringResource(R.string.model_viewer_background),
                tint = if (state.activeControl == ModelViewerControl.Background) activeContent else chromeContent,
                containerColor = if (state.activeControl == ModelViewerControl.Background) activeContainer else null,
                onClick = {
                    haptics.tap()
                    onStateChange(state.copy(activeControl = state.activeControl.toggled(ModelViewerControl.Background)))
                }
            )
        ),
        containerColor = chromeContainer,
        contentColor = chromeContent,
        height = 52.dp,
        minWidth = 52.dp,
        iconSize = 24.dp
    )
}

private data class ViewerMenuEntry(
    val textRes: Int,
    val icon: ImageVector,
    val onClick: () -> Unit
)

@Composable
private fun ModelViewerOverflowMenu(
    onResetView: () -> Unit,
    onSaveSnapshot: (() -> Unit)?,
    onSketchView: (() -> Unit)?,
    onExportGlb: (() -> Unit)?,
    onOpenCanvas: () -> Unit,
    onInfo: () -> Unit,
    onOpenWith: () -> Unit,
    onShare: () -> Unit
) {
    var menuVisible by remember { mutableStateOf(false) }
    val haptics = rememberFilionHaptics()
    Box {
        Surface(
            onClick = {
                haptics.tap()
                menuVisible = true
            },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f),
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
            tonalElevation = 4.dp,
            modifier = Modifier.size(52.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = stringResource(R.string.action_more_options),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        DropdownMenuPopup(
            expanded = menuVisible,
            onDismissRequest = { menuVisible = false }
        ) {
            val primaryEntries = buildList {
                add(
                    ViewerMenuEntry(R.string.model_viewer_reset_view, Icons.Default.RestartAlt) {
                        menuVisible = false
                        onResetView()
                    }
                )
                if (onSaveSnapshot != null) {
                    add(
                        ViewerMenuEntry(R.string.model_viewer_snapshot, Icons.Default.PhotoCamera) {
                            menuVisible = false
                            onSaveSnapshot()
                        }
                    )
                }
                if (onSketchView != null) {
                    add(
                        ViewerMenuEntry(R.string.model_viewer_sketch_view, Icons.Default.Draw) {
                            menuVisible = false
                            onSketchView()
                        }
                    )
                } else {
                    add(
                        ViewerMenuEntry(R.string.model_viewer_open_canvas, Icons.Default.Draw) {
                            menuVisible = false
                            onOpenCanvas()
                        }
                    )
                }
                add(
                    ViewerMenuEntry(R.string.action_info, Icons.Default.Info) {
                        menuVisible = false
                        onInfo()
                    }
                )
            }
            val shareEntries = buildList {
                if (onExportGlb != null) {
                    add(
                        ViewerMenuEntry(R.string.model_viewer_export_glb, Icons.Default.FileDownload) {
                            menuVisible = false
                            onExportGlb()
                        }
                    )
                }
                add(
                    ViewerMenuEntry(R.string.image_gallery_open_with, Icons.AutoMirrored.Filled.OpenInNew) {
                        menuVisible = false
                        onOpenWith()
                    }
                )
                add(
                    ViewerMenuEntry(R.string.share, Icons.Default.Share) {
                        menuVisible = false
                        onShare()
                    }
                )
            }

            DropdownMenuGroup(
                shapes = MenuDefaults.groupShape(0, 2),
                containerColor = MenuDefaults.groupVibrantContainerColor
            ) {
                primaryEntries.forEachIndexed { index, entry ->
                    DropdownMenuItem(
                        text = { Text(stringResource(entry.textRes), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        leadingIcon = { Icon(entry.icon, contentDescription = null) },
                        onClick = entry.onClick,
                        shape = MenuDefaults.itemShape(index, primaryEntries.size).shape,
                        colors = MenuDefaults.itemVibrantColors()
                    )
                }
            }

            Spacer(modifier = Modifier.size(MenuDefaults.GroupSpacing))

            DropdownMenuGroup(
                shapes = MenuDefaults.groupShape(1, 2),
                containerColor = MenuDefaults.groupVibrantContainerColor
            ) {
                shareEntries.forEachIndexed { index, entry ->
                    DropdownMenuItem(
                        text = { Text(stringResource(entry.textRes), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        leadingIcon = { Icon(entry.icon, contentDescription = null) },
                        onClick = entry.onClick,
                        shape = MenuDefaults.itemShape(index, shareEntries.size).shape,
                        colors = MenuDefaults.itemVibrantColors()
                    )
                }
            }
        }
    }
}

@Composable
private fun ViewerSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>
) {
    FilionSlider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange
    )
}

@Composable
internal fun ModelViewerControlDrawer(
    state: ModelViewerState,
    animationNames: List<String> = emptyList(),
    bookmarks: List<CameraBookmark> = emptyList(),
    supportsMeshModes: Boolean = false,
    supportsMeshMaterial: Boolean = false,
    hasDimensions: Boolean = false,
    onStateChange: (ModelViewerState) -> Unit,
    onSelectCameraPreset: (CameraAnglePreset) -> Unit = {},
    onSaveBookmark: () -> Unit = {},
    onApplyBookmark: (CameraBookmark) -> Unit = {},
    onDeleteBookmark: (CameraBookmark) -> Unit = {},
    onStartShowcase: () -> Unit = {},
    onResetView: () -> Unit
) {
    val haptics = rememberFilionHaptics()
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        tonalElevation = 6.dp,
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .heightIn(max = 360.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (state.activeControl) {
                ModelViewerControl.AutoRotate -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Switch) {
                                haptics.tap()
                                onStateChange(state.copy(autoRotate = !state.autoRotate))
                            }
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = stringResource(R.string.model_viewer_auto_rotate),
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = stringResource(R.string.model_viewer_auto_rotate_description),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        ExpressiveSwitch(
                            checked = state.autoRotate,
                            onCheckedChange = null
                        )
                    }

                    if (animationNames.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(role = Role.Switch) {
                                    haptics.tap()
                                    onStateChange(state.copy(playAnimation = !state.playAnimation))
                                }
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = stringResource(R.string.model_viewer_animation),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = stringResource(R.string.model_viewer_animation_description),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            ExpressiveSwitch(
                                checked = state.playAnimation,
                                onCheckedChange = null
                            )
                        }

                        if (state.playAnimation && animationNames.size > 1) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = stringResource(R.string.model_viewer_animation_clip),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                                ) {
                                    animationNames.forEachIndexed { idx, clipName ->
                                        val selected = state.activeAnimationIndex == idx
                                        ToggleButton(
                                            checked = selected,
                                            onCheckedChange = {
                                                haptics.tap()
                                                onStateChange(state.copy(activeAnimationIndex = idx))
                                            },
                                            shapes = filionConnectedShapes(idx, animationNames.size),
                                            colors = filionConnectedToggleColors(
                                                uncheckedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                            ),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                            modifier = Modifier.height(36.dp)
                                        ) {
                                            Text(clipName, maxLines = 1, softWrap = false)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (state.autoRotate) {
                        DrawerHeader(
                            title = stringResource(R.string.model_viewer_rotation_speed),
                            value = stringResource(R.string.model_viewer_rotation_speed_value, state.autoRotateSpeed.roundToInt())
                        )
                        ViewerSlider(
                            value = state.autoRotateSpeed,
                            onValueChange = { onStateChange(state.copy(autoRotateSpeed = it)) },
                            valueRange = 5f..45f
                        )
                        val presets = listOf(
                            stringResource(R.string.model_viewer_speed_slow) to 8f,
                            stringResource(R.string.model_viewer_speed_smooth) to 15f,
                            stringResource(R.string.model_viewer_speed_fast) to 30f
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                        ) {
                            presets.forEachIndexed { index, (label, speed) ->
                                val selected = state.autoRotateSpeed.roundToInt() == speed.roundToInt()
                                ToggleButton(
                                    checked = selected,
                                    onCheckedChange = {
                                        haptics.tap()
                                        onStateChange(state.copy(autoRotateSpeed = speed))
                                    },
                                    modifier = Modifier.weight(1f),
                                    shapes = filionConnectedShapes(index, presets.size),
                                    colors = filionConnectedToggleColors(
                                        uncheckedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                    )
                                ) {
                                    Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }

                    FilledTonalButton(
                        onClick = {
                            haptics.tap()
                            onStartShowcase()
                        },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fullscreen,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.model_viewer_showcase_mode))
                    }
                }
                ModelViewerControl.Zoom -> {
                    DrawerHeader(
                        title = stringResource(R.string.model_viewer_zoom),
                        value = stringResource(R.string.model_viewer_zoom_value, (state.zoomScale * 100).roundToInt())
                    )
                    ViewerSlider(
                        value = state.zoomScale,
                        onValueChange = { onStateChange(state.copy(zoomScale = it)) },
                        valueRange = 0.3f..4f
                    )
                    val zoomPresets = listOf(0.5f, 1.0f, 2.0f)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                    ) {
                        zoomPresets.forEachIndexed { index, zoom ->
                            val selected = kotlin.math.abs(state.zoomScale - zoom) < 0.08f
                            ToggleButton(
                                checked = selected,
                                onCheckedChange = {
                                    haptics.tap()
                                    onStateChange(state.copy(zoomScale = zoom))
                                },
                                modifier = Modifier.weight(1f),
                                shapes = filionConnectedShapes(index, zoomPresets.size),
                                colors = filionConnectedToggleColors(
                                    uncheckedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                )
                            ) {
                                Text(
                                    text = stringResource(R.string.model_viewer_zoom_value, (zoom * 100).roundToInt()),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Text(
                        text = stringResource(R.string.model_viewer_camera_angle),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium
                    )
                    val anglePresets = CameraAnglePreset.entries
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                    ) {
                        anglePresets.forEachIndexed { index, preset ->
                            val selected = !state.autoRotate &&
                                kotlin.math.abs(state.rotationX - preset.rotationX) < 1f &&
                                kotlin.math.abs(state.rotationY - preset.rotationY) < 1f
                            ToggleButton(
                                checked = selected,
                                onCheckedChange = {
                                    haptics.tap()
                                    onSelectCameraPreset(preset)
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp),
                                modifier = Modifier.weight(1f),
                                shapes = filionConnectedShapes(index, anglePresets.size),
                                colors = filionConnectedToggleColors(
                                    uncheckedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                )
                            ) {
                                Text(
                                    text = preset.label(),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Text(
                        text = stringResource(R.string.model_viewer_saved_views),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = {
                                haptics.tap()
                                onSaveBookmark()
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
                            Text(stringResource(R.string.model_viewer_save_view), maxLines = 1, softWrap = false)
                        }
                        bookmarks.forEach { bookmark ->
                            InputChip(
                                selected = false,
                                onClick = {
                                    haptics.tap()
                                    onApplyBookmark(bookmark)
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Bookmark,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(bookmark.label, maxLines = 1, softWrap = false) },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(R.string.model_viewer_delete_view),
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                haptics.tap()
                                                onDeleteBookmark(bookmark)
                                            }
                                    )
                                },
                                shape = CircleShape,
                                colors = InputChipDefaults.inputChipColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                    labelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    leadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    trailingIconColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            haptics.tap()
                            onResetView()
                        },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.model_viewer_reset_view))
                    }
                }
                ModelViewerControl.Brightness -> {
                    val isLightingModified = kotlin.math.abs(state.lightBrightness - 1f) > 0.01f ||
                        kotlin.math.abs(state.lightAzimuthDeg - 45f) > 1f ||
                        state.lightPreset != StudioLightPreset.Neutral

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.model_viewer_lighting),
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.titleSmall
                        )
                        if (isLightingModified) {
                            FilledTonalButton(
                                onClick = {
                                    haptics.tap()
                                    onStateChange(
                                        state.copy(
                                            lightBrightness = 1f,
                                            lightAzimuthDeg = 45f,
                                            lightPreset = StudioLightPreset.Neutral
                                        )
                                    )
                                },
                                shapes = ButtonDefaults.shapes(),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.RestartAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.canvas_crop_reset),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioBrightnessDial(
                            value = state.lightBrightness,
                            onValueChange = { updated ->
                                onStateChange(state.copy(lightBrightness = updated))
                            },
                            modifier = Modifier.weight(1f)
                        )
                        StudioLightOrbitDial(
                            azimuthDeg = state.lightAzimuthDeg,
                            lightPreset = state.lightPreset,
                            onAzimuthChange = { updated ->
                                onStateChange(state.copy(lightAzimuthDeg = updated))
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(
                        text = stringResource(R.string.model_viewer_light_preset),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium
                    )
                    val lightPresets = StudioLightPreset.entries
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                    ) {
                        lightPresets.forEachIndexed { index, preset ->
                            ToggleButton(
                                checked = state.lightPreset == preset,
                                onCheckedChange = {
                                    haptics.tap()
                                    onStateChange(state.copy(lightPreset = preset))
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp),
                                modifier = Modifier.weight(1f),
                                shapes = filionConnectedShapes(index, lightPresets.size),
                                colors = filionConnectedToggleColors(
                                    uncheckedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                )
                            ) {
                                Text(preset.label(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                ModelViewerControl.Background -> {
                    DrawerHeader(
                        title = stringResource(R.string.model_viewer_background),
                        value = state.backgroundMode.label()
                    )
                    val modes = ModelViewerBackground.entries
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        modes.forEachIndexed { index, mode ->
                            ToggleButton(
                                checked = mode == state.backgroundMode,
                                onCheckedChange = {
                                    haptics.tap()
                                    onStateChange(state.copy(backgroundMode = mode))
                                },
                                modifier = Modifier.weight(1f),
                                shapes = filionConnectedShapes(index, modes.size),
                                colors = filionConnectedToggleColors(
                                    uncheckedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                )
                            ) {
                                Text(mode.label(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Switch) {
                                haptics.tap()
                                onStateChange(state.copy(showGroundGrid = !state.showGroundGrid))
                            }
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = stringResource(R.string.model_viewer_ground_grid),
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = stringResource(R.string.model_viewer_ground_grid_description),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        ExpressiveSwitch(
                            checked = state.showGroundGrid,
                            onCheckedChange = null
                        )
                    }

                    if (hasDimensions) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(role = Role.Switch) {
                                    haptics.tap()
                                    onStateChange(state.copy(showDimensionsHud = !state.showDimensionsHud))
                                }
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = stringResource(R.string.model_viewer_dimensions_hud),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = stringResource(R.string.model_viewer_dimensions_hud_description),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            ExpressiveSwitch(
                                checked = state.showDimensionsHud,
                                onCheckedChange = null
                            )
                        }
                    }

                    if (supportsMeshModes) {
                        DrawerHeader(
                            title = stringResource(R.string.model_viewer_render_mode),
                            value = state.renderMode.label()
                        )
                        val renderModes = MeshRenderMode.entries
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                        ) {
                            renderModes.forEachIndexed { index, rMode ->
                                ToggleButton(
                                    checked = state.renderMode == rMode,
                                    onCheckedChange = {
                                        haptics.tap()
                                        onStateChange(state.copy(renderMode = rMode))
                                    },
                                    modifier = Modifier.weight(1f),
                                    shapes = filionConnectedShapes(index, renderModes.size),
                                    colors = filionConnectedToggleColors(
                                        uncheckedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                    )
                                ) {
                                    Text(rMode.label(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }

                    if (supportsMeshMaterial) {
                        DrawerHeader(
                            title = stringResource(R.string.model_viewer_mesh_material),
                            value = state.meshMaterial.label()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MeshMaterialPreset.entries.forEach { preset ->
                                val selected = state.meshMaterial == preset
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            haptics.tap()
                                            onStateChange(state.copy(meshMaterial = preset))
                                        }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(preset.swatchArgb),
                                        border = BorderStroke(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            }
                                        ),
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        if (selected) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = Color(0xFF1A1C1E),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = preset.label(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
                ModelViewerControl.None -> Unit
            }
        }
    }
}

internal const val BRIGHTNESS_MIN = 0.10f
internal const val BRIGHTNESS_ORIGINAL = 1.0f
internal const val BRIGHTNESS_MAX = 3.0f

/**
 * Maps brightness [0.10..3.0] onto dial fraction [0..1] with 100% Original centered at 0.5 (12 o'clock).
 */
internal fun brightnessToDialFraction(brightness: Float): Float {
    val b = brightness.takeIf { it.isFinite() }?.coerceIn(BRIGHTNESS_MIN, BRIGHTNESS_MAX) ?: BRIGHTNESS_ORIGINAL
    return if (b <= BRIGHTNESS_ORIGINAL) {
        0.5f * ((b - BRIGHTNESS_MIN) / (BRIGHTNESS_ORIGINAL - BRIGHTNESS_MIN))
    } else {
        0.5f + 0.5f * ((b - BRIGHTNESS_ORIGINAL) / (BRIGHTNESS_MAX - BRIGHTNESS_ORIGINAL))
    }.coerceIn(0f, 1f)
}

/**
 * Inverse of [brightnessToDialFraction]: maps dial fraction [0..1] back to brightness [0.10..3.0],
 * with a gentle snap to 100% Original around 12 o'clock.
 */
internal fun dialFractionToBrightness(fraction: Float, snapToOriginal: Boolean = true): Float {
    val f = fraction.coerceIn(0f, 1f)
    if (snapToOriginal && kotlin.math.abs(f - 0.5f) < 0.025f) return BRIGHTNESS_ORIGINAL
    return if (f <= 0.5f) {
        BRIGHTNESS_MIN + (f / 0.5f) * (BRIGHTNESS_ORIGINAL - BRIGHTNESS_MIN)
    } else {
        BRIGHTNESS_ORIGINAL + ((f - 0.5f) / 0.5f) * (BRIGHTNESS_MAX - BRIGHTNESS_ORIGINAL)
    }.coerceIn(BRIGHTNESS_MIN, BRIGHTNESS_MAX)
}

/**
 * Advances a 270-degree rotary dial angle (`0..270`, starting at 135° bottom-left and ending at 45° bottom-right)
 * from a touch screen angle (`0..360`, where 0° = right, 90° = down), enforcing hard physical end stops so
 * dragging past min or max into the bottom gap can never wrap around.
 */
internal fun stepDialSweepDeg(
    screenDeg: Float,
    previousSweepDeg: Float?,
    isInitialDown: Boolean
): Float? {
    val deg = ((screenDeg % 360f) + 360f) % 360f
    val inBottomGap = deg > 45f && deg < 135f
    if (inBottomGap) {
        if (isInitialDown) return null
        val prev = previousSweepDeg ?: return null
        return if (prev < 135f) 0f else 270f
    }
    val candidate = if (deg >= 135f) deg - 135f else deg + 225f
    if (!isInitialDown && previousSweepDeg != null) {
        val delta = candidate - previousSweepDeg
        if (delta > 140f) return 0f
        if (delta < -140f) return 270f
    }
    return candidate.coerceIn(0f, 270f)
}

@Composable
private fun StudioBrightnessDial(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberFilionHaptics()
    val latestOnChange by rememberUpdatedState(onValueChange)
    val latestValue by rememberUpdatedState(value)
    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val knobCenterFill = MaterialTheme.colorScheme.surfaceContainerHigh

    val fraction = brightnessToDialFraction(value)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(116.dp)
                    .pointerInput(Unit) {
                        var lastStep = -1
                        var currentSweepDeg: Float? = null
                        fun updateFromOffset(pos: Offset, isInitialDown: Boolean) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val dx = pos.x - cx
                            val dy = pos.y - cy
                            if (dx * dx + dy * dy < 36f) return
                            var deg = Math.toDegrees(kotlin.math.atan2(dy.toDouble(), dx.toDouble())).toFloat()
                            if (deg < 0f) deg += 360f
                            val nextSweep = stepDialSweepDeg(
                                screenDeg = deg,
                                previousSweepDeg = currentSweepDeg,
                                isInitialDown = isInitialDown
                            ) ?: return
                            currentSweepDeg = nextSweep
                            val mapped = dialFractionToBrightness(nextSweep / 270f, snapToOriginal = true)
                            val step = (mapped * 5f).roundToInt()
                            if (step != lastStep) {
                                lastStep = step
                                haptics.tap()
                            }
                            latestOnChange(mapped)
                        }
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            currentSweepDeg = brightnessToDialFraction(latestValue) * 270f
                            lastStep = (latestValue * 5f).roundToInt()
                            updateFromOffset(down.position, isInitialDown = true)
                            while (true) {
                                val event = awaitPointerEvent()
                                val active = event.changes.firstOrNull { it.pressed } ?: break
                                active.consume()
                                updateFromOffset(active.position, isInitialDown = false)
                            }
                            currentSweepDeg = null
                        }
                    }
            ) {
                Canvas(modifier = Modifier.size(116.dp)) {
                    val strokePx = 10.dp.toPx()
                    val radius = (size.minDimension - strokePx * 2.2f) / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val topLeft = Offset(center.x - radius, center.y - radius)
                    val arcSize = Size(radius * 2f, radius * 2f)

                    // Inner dial face
                    drawCircle(
                        color = knobCenterFill,
                        radius = radius - strokePx * 0.72f,
                        center = center
                    )

                    // 270-degree background arc
                    drawArc(
                        color = trackColor,
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )

                    // Active brightness arc
                    drawArc(
                        color = primary,
                        startAngle = 135f,
                        sweepAngle = (270f * fraction).coerceAtLeast(2f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )

                    // Original 100% baseline notch at 12 o'clock (top center)
                    drawLine(
                        color = primary.copy(alpha = 0.75f),
                        start = Offset(center.x, center.y - radius - strokePx * 0.65f),
                        end = Offset(center.x, center.y - radius + strokePx * 0.65f),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    // Draggable rotary handle
                    val handleDeg = 135f + 270f * fraction
                    val handleRad = Math.toRadians(handleDeg.toDouble())
                    val handlePos = Offset(
                        x = center.x + (kotlin.math.cos(handleRad) * radius).toFloat(),
                        y = center.y + (kotlin.math.sin(handleRad) * radius).toFloat()
                    )
                    drawCircle(
                        color = primaryContainer,
                        radius = 10.dp.toPx(),
                        center = handlePos
                    )
                    drawCircle(
                        color = primary,
                        radius = 6.5.dp.toPx(),
                        center = handlePos
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.WbSunny,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.model_viewer_brightness_value, (value * 100).roundToInt()),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Text(
                text = stringResource(R.string.model_viewer_brightness),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StudioLightOrbitDial(
    azimuthDeg: Float,
    lightPreset: StudioLightPreset,
    onAzimuthChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberFilionHaptics()
    val latestOnChange by rememberUpdatedState(onAzimuthChange)
    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val ringColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val innerFill = MaterialTheme.colorScheme.surfaceContainerHigh
    val lightTint = Color(lightPreset.mainR, lightPreset.mainG, lightPreset.mainB)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(116.dp)
                    .pointerInput(Unit) {
                        var lastOctant = -1
                        fun updateFromOffset(pos: Offset) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val dx = pos.x - cx
                            val dy = pos.y - cy
                            if (dx * dx + dy * dy < 16f) return
                            // 0° = front (+Y/bottom), 90° = right (+X), 180° = back (-Y/top), 270° = left (-X)
                            var deg = Math.toDegrees(kotlin.math.atan2(dx.toDouble(), dy.toDouble())).toFloat()
                            if (deg < 0f) deg += 360f
                            val octant = ((deg + 22.5f) / 45f).toInt() % 8
                            if (octant != lastOctant) {
                                lastOctant = octant
                                haptics.tap()
                            }
                            latestOnChange(deg)
                        }
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            updateFromOffset(down.position)
                            while (true) {
                                val event = awaitPointerEvent()
                                val active = event.changes.firstOrNull { it.pressed } ?: break
                                active.consume()
                                updateFromOffset(active.position)
                            }
                        }
                    }
            ) {
                Canvas(modifier = Modifier.size(116.dp)) {
                    val strokePx = 2.dp.toPx()
                    val orbitRadius = (size.minDimension - 22.dp.toPx()) / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)

                    // Inner studio floor disc
                    drawCircle(
                        color = innerFill,
                        radius = orbitRadius,
                        center = center
                    )

                    // Outer 360-degree orbit track
                    drawCircle(
                        color = ringColor,
                        radius = orbitRadius,
                        center = center,
                        style = Stroke(width = strokePx)
                    )

                    // Inner guide ring
                    drawCircle(
                        color = ringColor.copy(alpha = 0.35f),
                        radius = orbitRadius * 0.56f,
                        center = center,
                        style = Stroke(width = 1.dp.toPx())
                    )

                    // Cardinal tick marks around the orbit ring
                    for (angle in listOf(0, 90, 180, 270)) {
                        val aRad = Math.toRadians(angle.toDouble())
                        val sinA = kotlin.math.sin(aRad).toFloat()
                        val cosA = kotlin.math.cos(aRad).toFloat()
                        drawLine(
                            color = ringColor,
                            start = Offset(center.x + sinA * (orbitRadius - 5.dp.toPx()), center.y + cosA * (orbitRadius - 5.dp.toPx())),
                            end = Offset(center.x + sinA * orbitRadius, center.y + cosA * orbitRadius),
                            strokeWidth = 1.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    // Orbiting sun source position
                    val rad = Math.toRadians(azimuthDeg.toDouble())
                    val handlePos = Offset(
                        x = center.x + (kotlin.math.sin(rad) * orbitRadius).toFloat(),
                        y = center.y + (kotlin.math.cos(rad) * orbitRadius).toFloat()
                    )

                    // Soft directional light ray from sun handle toward the center model
                    drawLine(
                        color = primary.copy(alpha = 0.45f),
                        start = handlePos,
                        end = center,
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    // Orbiting sun handle
                    drawCircle(
                        color = primaryContainer,
                        radius = 10.5.dp.toPx(),
                        center = handlePos
                    )
                    drawCircle(
                        color = primary,
                        radius = 7.dp.toPx(),
                        center = handlePos
                    )
                    drawCircle(
                        color = lightTint,
                        radius = 3.5.dp.toPx(),
                        center = handlePos
                    )
                }

                // Center orb readout showing current azimuth angle
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, primary.copy(alpha = 0.45f)),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(R.string.model_viewer_light_angle_value, azimuthDeg.roundToInt()),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1
                        )
                    }
                }
            }
            Text(
                text = stringResource(R.string.model_viewer_light_angle),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DrawerHeader(title: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ModelViewerBackground.label(): String =
    when (this) {
        ModelViewerBackground.Theme -> stringResource(R.string.model_viewer_background_theme)
        ModelViewerBackground.White -> stringResource(R.string.model_viewer_background_white)
        ModelViewerBackground.Black -> stringResource(R.string.model_viewer_background_black)
    }

@Composable
private fun CameraAnglePreset.label(): String =
    when (this) {
        CameraAnglePreset.Front -> stringResource(R.string.model_viewer_angle_front)
        CameraAnglePreset.Side -> stringResource(R.string.model_viewer_angle_side)
        CameraAnglePreset.Top -> stringResource(R.string.model_viewer_angle_top)
        CameraAnglePreset.Iso -> stringResource(R.string.model_viewer_angle_iso)
    }

@Composable
private fun MeshMaterialPreset.label(): String =
    when (this) {
        MeshMaterialPreset.Slate -> stringResource(R.string.model_viewer_material_slate)
        MeshMaterialPreset.Clay -> stringResource(R.string.model_viewer_material_clay)
        MeshMaterialPreset.Bronze -> stringResource(R.string.model_viewer_material_bronze)
        MeshMaterialPreset.Mint -> stringResource(R.string.model_viewer_material_mint)
        MeshMaterialPreset.Chalk -> stringResource(R.string.model_viewer_material_chalk)
    }

@Composable
private fun StudioLightPreset.label(): String =
    when (this) {
        StudioLightPreset.Neutral -> stringResource(R.string.model_viewer_light_neutral)
        StudioLightPreset.Warm -> stringResource(R.string.model_viewer_light_warm)
        StudioLightPreset.Cool -> stringResource(R.string.model_viewer_light_cool)
        StudioLightPreset.Dramatic -> stringResource(R.string.model_viewer_light_dramatic)
    }

@Composable
private fun MeshRenderMode.label(): String =
    when (this) {
        MeshRenderMode.Solid -> stringResource(R.string.model_viewer_mode_solid)
        MeshRenderMode.Wireframe -> stringResource(R.string.model_viewer_mode_wireframe)
        MeshRenderMode.SolidWire -> stringResource(R.string.model_viewer_mode_solid_wire)
    }

internal fun ModelViewerControl.toggled(control: ModelViewerControl): ModelViewerControl =
    if (this == control) ModelViewerControl.None else control
