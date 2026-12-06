package dev.qtremors.filion.canvas.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.InvertColors
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.qtremors.filion.R
import dev.qtremors.filion.settings.CanvasHapticsLevel
import dev.qtremors.filion.theme.FilionMotion
import dev.qtremors.filion.theme.LocalHapticsEnabled

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CanvasTopToolbar(
    visible: Boolean,
    onNavigateBack: () -> Unit,
    canUndo: Boolean,
    onUndo: () -> Unit,
    canRedo: Boolean,
    onRedo: () -> Unit,
    onToggleBackgroundPanel: () -> Unit,
    onToggleSettingsPanel: () -> Unit,
    onOpenSketchbook: () -> Unit = {},
    canClear: Boolean,
    onClear: () -> Unit,
    onExport: () -> Unit,
    onExportProject: () -> Unit,
    onImportProject: () -> Unit,
    onInvertTones: () -> Unit,
    isMenuOpen: Boolean,
    onToggleMenu: () -> Unit,
    hapticsLevel: CanvasHapticsLevel,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val effectiveHaptics = if (LocalHapticsEnabled.current) hapticsLevel else CanvasHapticsLevel.OFF
    val chromeBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    val floatSpring = FilionMotion.rememberSpring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium
    )
    val sizeSpring = FilionMotion.rememberSpring<IntSize>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
    val shrinkSpring = FilionMotion.rememberSpring<IntSize>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )
    val slideInSpring = FilionMotion.rememberSpring<IntOffset>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
    val slideOutSpring = FilionMotion.rememberSpring<IntOffset>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )

    val undoScale by animateFloatAsState(
        targetValue = if (canUndo) 1.0f else 0.85f,
        animationSpec = floatSpring,
        label = "undo_scale"
    )

    val redoScale by animateFloatAsState(
        targetValue = if (canRedo) 1.0f else 0.85f,
        animationSpec = floatSpring,
        label = "redo_scale"
    )

    val arrowRotation by animateFloatAsState(
        targetValue = if (isMenuOpen) 180f else 0f,
        animationSpec = floatSpring,
        label = "menu_arrow_rotation"
    )

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { -it }, animationSpec = slideInSpring) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }, animationSpec = slideOutSpring) + fadeOut(),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Pill: Back button + animated Undo / Redo buttons
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = chromeBorder,
                tonalElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                        .animateContentSize(animationSpec = sizeSpring),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = {
                            CanvasHaptics.performTap(haptic, effectiveHaptics)
                            onNavigateBack()
                        },
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    AnimatedVisibility(
                        visible = canUndo,
                        enter = expandHorizontally(animationSpec = sizeSpring) + fadeIn(),
                        exit = shrinkHorizontally(animationSpec = shrinkSpring) + fadeOut()
                    ) {
                        IconButton(
                            onClick = {
                                CanvasHaptics.performTap(haptic, effectiveHaptics)
                                onUndo()
                            },
                            shapes = IconButtonDefaults.shapes(),
                            modifier = Modifier
                                .size(42.dp)
                                .graphicsLayer {
                                    scaleX = undoScale
                                    scaleY = undoScale
                                }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = stringResource(R.string.canvas_undo),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = canRedo,
                        enter = expandHorizontally(animationSpec = sizeSpring) + fadeIn(),
                        exit = shrinkHorizontally(animationSpec = shrinkSpring) + fadeOut()
                    ) {
                        IconButton(
                            onClick = {
                                CanvasHaptics.performTap(haptic, effectiveHaptics)
                                onRedo()
                            },
                            shapes = IconButtonDefaults.shapes(),
                            modifier = Modifier
                                .size(42.dp)
                                .graphicsLayer {
                                    scaleX = redoScale
                                    scaleY = redoScale
                                }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Redo,
                                contentDescription = stringResource(R.string.canvas_redo),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Right Pill: Invert Tones, Expandable Menu, Export
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = chromeBorder,
                tonalElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                        .animateContentSize(animationSpec = sizeSpring),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = {
                            CanvasHaptics.performTap(haptic, effectiveHaptics)
                            onOpenSketchbook()
                        },
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CollectionsBookmark,
                            contentDescription = stringResource(R.string.canvas_sketchbook),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = {
                            CanvasHaptics.performTap(haptic, effectiveHaptics)
                            onInvertTones()
                        },
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.InvertColors,
                            contentDescription = stringResource(R.string.canvas_invert_tones),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    AnimatedVisibility(
                        visible = isMenuOpen,
                        enter = expandHorizontally(animationSpec = sizeSpring) + fadeIn(),
                        exit = shrinkHorizontally(animationSpec = shrinkSpring) + fadeOut()
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            IconButton(
                                onClick = {
                                    CanvasHaptics.performTap(haptic, effectiveHaptics)
                                    onToggleBackgroundPanel()
                                },
                                shapes = IconButtonDefaults.shapes(),
                                modifier = Modifier.size(42.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.GridOn,
                                    contentDescription = stringResource(R.string.canvas_background),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            IconButton(
                                onClick = {
                                    CanvasHaptics.performTap(haptic, effectiveHaptics)
                                    onExportProject()
                                },
                                shapes = IconButtonDefaults.shapes(),
                                modifier = Modifier.size(42.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.UploadFile,
                                    contentDescription = stringResource(R.string.canvas_export_project),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            IconButton(
                                onClick = {
                                    CanvasHaptics.performTap(haptic, effectiveHaptics)
                                    onImportProject()
                                },
                                shapes = IconButtonDefaults.shapes(),
                                modifier = Modifier.size(42.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FileDownload,
                                    contentDescription = stringResource(R.string.canvas_import_project),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            IconButton(
                                onClick = {
                                    CanvasHaptics.performTap(haptic, effectiveHaptics)
                                    onToggleSettingsPanel()
                                },
                                shapes = IconButtonDefaults.shapes(),
                                modifier = Modifier.size(42.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = stringResource(R.string.canvas_options),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            IconButton(
                                onClick = {
                                    if (canClear) {
                                        CanvasHaptics.performTap(haptic, effectiveHaptics)
                                        onClear()
                                    }
                                },
                                enabled = canClear,
                                shapes = IconButtonDefaults.shapes(),
                                modifier = Modifier.size(42.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteSweep,
                                    contentDescription = stringResource(R.string.canvas_clear),
                                    tint = if (canClear) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                    }
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = {
                            CanvasHaptics.performTap(haptic, effectiveHaptics)
                            onExport()
                        },
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.IosShare,
                            contentDescription = stringResource(R.string.canvas_export),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    IconButton(
                        onClick = {
                            CanvasHaptics.performTap(haptic, effectiveHaptics)
                            onToggleMenu()
                        },
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.canvas_more_options),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.graphicsLayer {
                                rotationZ = arrowRotation
                            }
                        )
                    }
                }
            }
        }
    }
}
