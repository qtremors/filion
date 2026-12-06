@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class
)

package dev.qtremors.filion.ui

import android.content.ClipData
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.filion.R
import dev.qtremors.filion.settings.formatReadableFolderPath
import dev.qtremors.filion.theme.expressiveSegmentedShapes
import dev.qtremors.filion.viewer.ModelAssetStats
import dev.qtremors.filion.viewer.ModelFormat
import dev.qtremors.filion.viewer.ModelThumbnail
import dev.qtremors.filion.viewer.detectModelFormat
import dev.qtremors.filion.viewer.formatMeshDimensions
import dev.qtremors.filion.viewer.formatPrintEstimate
import kotlinx.coroutines.launch

@Composable
fun ViewerStatusCard(
    title: String,
    detail: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        tonalElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LoadingIndicator(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = detail,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun ViewerErrorCard(
    message: String,
    onOpenWith: () -> Unit,
    onNavigateBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        tonalElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onNavigateBack,
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(stringResource(R.string.back))
                }
                Button(
                    onClick = onOpenWith,
                    shapes = ButtonDefaults.shapes()
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.image_gallery_open_with))
                }
            }
        }
    }
}

@Composable
fun ModelDetailsSheet(
    title: String,
    reference: String,
    sizeBytes: Long,
    mimeType: String?,
    folderName: String = "",
    canonicalKey: String = reference,
    assetStats: ModelAssetStats? = null,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    onShare: () -> Unit,
    onOpenWith: () -> Unit,
    onOpenCanvas: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    @Suppress("DEPRECATION")
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val resources = LocalResources.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val haptics = rememberFilionHaptics()

    val displayName = title.ifBlank { reference.substringAfterLast('/') }
    val readableLocation = remember(reference) {
        runCatching { formatReadableFolderPath(Uri.parse(reference)) }.getOrDefault(reference)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ModelThumbnail(
                    canonicalKey = canonicalKey,
                    displayName = displayName,
                    size = 48.dp,
                    iconSize = 24.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    SelectionContainer {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    val subtitle = buildString {
                        if (sizeBytes > 0L) append(formatViewerFileSize(sizeBytes))
                        if (folderName.isNotBlank()) {
                            if (isNotEmpty()) append(" • ")
                            append(folderName)
                        }
                    }
                    if (subtitle.isNotEmpty()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (onToggleFavorite != null) {
                    IconButton(
                        onClick = {
                            haptics.tap()
                            onToggleFavorite()
                        },
                        shapes = IconButtonDefaults.shapes()
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarOutline,
                            contentDescription = stringResource(
                                if (isFavorite) R.string.remove_from_favorites else R.string.pin_to_favorites
                            ),
                            tint = if (isFavorite) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }

            // Metadata group
            Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                val stats = assetStats
                val hasGeometry = stats != null && (stats.meshCount > 0 || (stats.triangleCount ?: 0) > 0)
                val hasDims = stats != null && stats.hasDimensions
                val hasPrintVol = stats != null && stats.hasPrintVolume
                val hasAnimations = stats != null && stats.animationNames.isNotEmpty()
                val metaCount = (if (sizeBytes > 0L) 1 else 0) +
                    1 + // format
                    (if (hasGeometry) 1 else 0) +
                    (if (hasDims) 1 else 0) +
                    (if (hasPrintVol) 1 else 0) +
                    (if (hasAnimations) 1 else 0) +
                    1 // location
                var metaIdx = 0

                if (sizeBytes > 0L) {
                    FilionStaticSegmentedItem(
                        index = metaIdx++,
                        count = metaCount,
                        leadingContent = {
                            IconBadge(icon = Icons.Default.Storage, key = "size")
                        },
                        headlineContent = { Text(stringResource(R.string.model_detail_size)) },
                        supportingContent = { Text(formatViewerFileSize(sizeBytes)) }
                    )
                }

                val formatLabel = when (detectModelFormat(displayName, mimeType)) {
                    ModelFormat.GLB -> stringResource(R.string.model_format_glb)
                    ModelFormat.GLTF -> stringResource(R.string.model_format_gltf)
                    ModelFormat.STL -> stringResource(R.string.model_format_stl)
                    ModelFormat.OBJ -> stringResource(R.string.model_format_obj)
                    ModelFormat.PLY -> stringResource(R.string.model_format_ply)
                    ModelFormat.THREE_MF -> stringResource(R.string.model_format_3mf)
                    ModelFormat.OFF -> stringResource(R.string.model_format_off)
                    null -> mimeType?.takeIf { it.isNotBlank() } ?: stringResource(R.string.model_format_glb)
                }
                FilionStaticSegmentedItem(
                    index = metaIdx++,
                    count = metaCount,
                    leadingContent = {
                        IconBadge(icon = Icons.AutoMirrored.Filled.InsertDriveFile, key = "format")
                    },
                    headlineContent = { Text(stringResource(R.string.model_detail_format)) },
                    supportingContent = { Text(formatLabel) }
                )

                if (stats != null && (stats.meshCount > 0 || (stats.triangleCount ?: 0) > 0)) {
                    val geoSummary = if (stats.triangleCount != null) {
                        stringResource(R.string.model_detail_stats_stl, stats.triangleCount)
                    } else {
                        stringResource(R.string.model_detail_stats_glb, stats.meshCount, stats.materialCount)
                    }
                    FilionStaticSegmentedItem(
                        index = metaIdx++,
                        count = metaCount,
                        leadingContent = {
                            IconBadge(icon = Icons.Default.Category, key = "geometry")
                        },
                        headlineContent = { Text(stringResource(R.string.model_detail_geometry)) },
                        supportingContent = { Text(geoSummary) }
                    )
                }

                if (stats != null && stats.hasDimensions) {
                    FilionStaticSegmentedItem(
                        index = metaIdx++,
                        count = metaCount,
                        leadingContent = {
                            IconBadge(icon = Icons.Default.Straighten, key = "dimensions")
                        },
                        headlineContent = { Text(stringResource(R.string.model_detail_dimensions)) },
                        supportingContent = {
                            Text(
                                formatMeshDimensions(
                                    stats.rawWidth ?: 0f,
                                    stats.rawHeight ?: 0f,
                                    stats.rawDepth ?: 0f
                                )
                            )
                        }
                    )
                }

                if (stats != null && stats.hasPrintVolume) {
                    FilionStaticSegmentedItem(
                        index = metaIdx++,
                        count = metaCount,
                        leadingContent = {
                            IconBadge(icon = Icons.Default.Scale, key = "print_estimate")
                        },
                        headlineContent = { Text(stringResource(R.string.model_detail_print_estimate)) },
                        supportingContent = {
                            Text(
                                formatPrintEstimate(
                                    stats.volumeCubicUnits ?: 0f,
                                    stats.surfaceAreaSqUnits
                                )
                            )
                        }
                    )
                }

                if (stats != null && stats.animationNames.isNotEmpty()) {
                    FilionStaticSegmentedItem(
                        index = metaIdx++,
                        count = metaCount,
                        leadingContent = {
                            IconBadge(icon = Icons.Default.Animation, key = "animations")
                        },
                        headlineContent = { Text(stringResource(R.string.model_detail_animations)) },
                        supportingContent = {
                            Text(
                                text = stats.animationNames.joinToString(", "),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }

                SegmentedListItem(
                    onClick = {
                        haptics.tap()
                        scope.launch {
                            clipboard.setClipEntry(
                                ClipEntry(ClipData.newPlainText(displayName, readableLocation))
                            )
                            context.showFilionToast(resources.getString(R.string.copied_to_clipboard))
                        }
                    },
                    shapes = expressiveSegmentedShapes(index = metaIdx, count = metaCount),
                    leadingContent = {
                        IconBadge(icon = Icons.Default.Folder, key = "location")
                    },
                    content = { Text(stringResource(R.string.model_detail_location)) },
                    supportingContent = {
                        SelectionContainer {
                            Text(
                                text = readableLocation,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    trailingContent = {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = stringResource(R.string.copy_path),
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    colors = ListItemDefaults.segmentedColors(
                        containerColor = MaterialTheme.colorScheme.surfaceBright
                    )
                )
            }

            // Actions group
            Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                val actionCount = if (onOpenCanvas != null) 3 else 2
                var actionIdx = 0

                SegmentedListItem(
                    onClick = {
                        haptics.tap()
                        onDismiss()
                        onShare()
                    },
                    shapes = expressiveSegmentedShapes(index = actionIdx++, count = actionCount),
                    leadingContent = { IconBadge(icon = Icons.Default.Share, key = "share") },
                    content = { Text(stringResource(R.string.share)) },
                    colors = ListItemDefaults.segmentedColors(
                        containerColor = MaterialTheme.colorScheme.surfaceBright
                    )
                )

                SegmentedListItem(
                    onClick = {
                        haptics.tap()
                        onDismiss()
                        onOpenWith()
                    },
                    shapes = expressiveSegmentedShapes(index = actionIdx++, count = actionCount),
                    leadingContent = { IconBadge(icon = Icons.AutoMirrored.Filled.OpenInNew, key = "open_with") },
                    content = { Text(stringResource(R.string.image_gallery_open_with)) },
                    colors = ListItemDefaults.segmentedColors(
                        containerColor = MaterialTheme.colorScheme.surfaceBright
                    )
                )

                if (onOpenCanvas != null) {
                    SegmentedListItem(
                        onClick = {
                            haptics.tap()
                            onDismiss()
                            onOpenCanvas()
                        },
                        shapes = expressiveSegmentedShapes(index = actionIdx, count = actionCount),
                        leadingContent = { IconBadge(icon = Icons.Default.Draw, key = "canvas") },
                        content = { Text(stringResource(R.string.model_viewer_open_canvas)) },
                        colors = filionSegmentedColors()
                    )
                }
            }
        }
    }
}

fun formatViewerFileSize(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val units = arrayOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unit = -1
    do {
        value /= 1024.0
        unit++
    } while (value >= 1024.0 && unit < units.lastIndex)
    return if (value >= 10.0) "%.0f %s".format(value, units[unit]) else "%.1f %s".format(value, units[unit])
}
