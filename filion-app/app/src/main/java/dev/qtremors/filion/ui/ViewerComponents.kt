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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedListItem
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
import kotlinx.coroutines.launch

@Composable
fun ViewerStatusCard(
    title: String,
    detail: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color.Black.copy(alpha = 0.72f))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LoadingIndicator(
            color = Color.White,
            modifier = Modifier.size(44.dp)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(title, color = Color.White, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = detail,
            color = Color.White.copy(alpha = 0.7f),
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun ViewerErrorCard(
    message: String,
    onOpenWith: () -> Unit,
    onNavigateBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color.Black.copy(alpha = 0.72f))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = message,
            color = Color.White,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onNavigateBack,
                shapes = ButtonDefaults.shapes(),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f))
            ) {
                Text(stringResource(R.string.back), color = Color.White)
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

@Composable
fun ModelDetailsSheet(
    title: String,
    reference: String,
    sizeBytes: Long,
    mimeType: String?,
    folderName: String = "",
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
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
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
                IconBadge(
                    icon = Icons.Default.ViewInAr,
                    key = displayName,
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
            }

            // Metadata group
            Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                val metaCount = if (sizeBytes > 0L) 3 else 2
                var metaIdx = 0

                if (sizeBytes > 0L) {
                    SegmentedListItem(
                        onClick = {},
                        shapes = expressiveSegmentedShapes(index = metaIdx++, count = metaCount),
                        leadingContent = {
                            IconBadge(icon = Icons.Default.Storage, key = "size")
                        },
                        content = { Text(stringResource(R.string.model_detail_size)) },
                        supportingContent = { Text(formatViewerFileSize(sizeBytes)) },
                        colors = ListItemDefaults.segmentedColors(
                            containerColor = MaterialTheme.colorScheme.surfaceBright
                        )
                    )
                }

                    val formatLabel = when (mimeType?.lowercase()) {
                        null, "", "application/octet-stream", "model/gltf-binary" ->
                            stringResource(R.string.model_format_glb)
                        else -> mimeType
                    }
                    SegmentedListItem(
                        onClick = {},
                        shapes = expressiveSegmentedShapes(index = metaIdx++, count = metaCount),
                        leadingContent = {
                            IconBadge(icon = Icons.AutoMirrored.Filled.InsertDriveFile, key = "format")
                        },
                        content = { Text(stringResource(R.string.model_detail_format)) },
                        supportingContent = { Text(formatLabel) },
                        colors = ListItemDefaults.segmentedColors(
                            containerColor = MaterialTheme.colorScheme.surfaceBright
                        )
                    )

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
                        colors = ListItemDefaults.segmentedColors(
                            containerColor = MaterialTheme.colorScheme.surfaceBright
                        )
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
