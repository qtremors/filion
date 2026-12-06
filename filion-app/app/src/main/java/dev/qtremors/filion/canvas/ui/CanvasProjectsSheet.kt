@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class
)

package dev.qtremors.filion.canvas.ui

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.filion.R
import dev.qtremors.filion.canvas.persistence.SketchProjectSummary
import dev.qtremors.filion.theme.FieldShape
import dev.qtremors.filion.theme.expressiveSegmentedShapes
import dev.qtremors.filion.ui.IconBadge
import dev.qtremors.filion.ui.filionSegmentedColors
import dev.qtremors.filion.ui.rememberFilionHaptics
import java.text.DateFormat
import java.util.Date

@Composable
fun CanvasProjectsSheet(
    projects: List<SketchProjectSummary>,
    activeProjectId: String?,
    onSelectProject: (SketchProjectSummary) -> Unit,
    onCreateNewProject: () -> Unit,
    onRenameProject: (SketchProjectSummary, String) -> Unit,
    onDuplicateProject: (SketchProjectSummary) -> Unit,
    onDeleteProject: (SketchProjectSummary) -> Unit,
    onDismiss: () -> Unit
) {
    @Suppress("DEPRECATION")
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberFilionHaptics()
    val dateFormat = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }
    val thumbCache = remember { LruCache<String, ImageBitmap>(24) }

    var pendingRename by remember { mutableStateOf<SketchProjectSummary?>(null) }
    var renameText by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<SketchProjectSummary?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.canvas_sketchbook),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FilledTonalButton(
                    onClick = {
                        haptics.tap()
                        onCreateNewProject()
                        onDismiss()
                    },
                    shapes = ButtonDefaults.shapes()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.canvas_new_sketch))
                }
            }

            if (projects.isNotEmpty()) {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                    contentPadding = PaddingValues(bottom = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                ) {
                    itemsIndexed(projects, key = { _, p -> p.id }) { index, project ->
                        val isActive = project.id == activeProjectId
                        var menuOpen by remember(project.id) { mutableStateOf(false) }
                        val cacheKey = "${project.thumbnailPath}_${project.updatedAtMs}"
                        val thumbBitmap by produceState<ImageBitmap?>(
                            initialValue = thumbCache.get(cacheKey),
                            key1 = cacheKey
                        ) {
                            val path = project.thumbnailPath
                            if (path == null) {
                                value = null
                            } else {
                                value = thumbCache.get(cacheKey) ?: withContext(Dispatchers.IO) {
                                    runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
                                }?.also { thumbCache.put(cacheKey, it) }
                            }
                        }

                        SegmentedListItem(
                            onClick = {
                                haptics.tap()
                                onSelectProject(project)
                                onDismiss()
                            },
                            shapes = expressiveSegmentedShapes(index = index, count = projects.size),
                            leadingContent = {
                                val thumb = thumbBitmap
                                if (thumb != null) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(
                                            width = if (isActive) 2.dp else 1.dp,
                                            color = if (isActive) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                            }
                                        ),
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Image(
                                            bitmap = thumb,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                } else {
                                    IconBadge(icon = Icons.Default.Draw, key = project.title)
                                }
                            },
                            content = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = project.title,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isActive) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            },
                            supportingContent = {
                                Text(
                                    text = "${stringResource(R.string.canvas_sketch_strokes_count, project.strokeCount)} • ${dateFormat.format(Date(project.updatedAtMs))}",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            trailingContent = {
                                Box {
                                    IconButton(
                                        onClick = {
                                            haptics.tap()
                                            menuOpen = true
                                        },
                                        shapes = IconButtonDefaults.shapes()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MoreVert,
                                            contentDescription = stringResource(R.string.action_more_options)
                                        )
                                    }
                                    DropdownMenuPopup(
                                        expanded = menuOpen,
                                        onDismissRequest = { menuOpen = false }
                                    ) {
                                        DropdownMenuGroup(
                                            shapes = MenuDefaults.groupShape(0, 1),
                                            containerColor = MenuDefaults.groupVibrantContainerColor
                                        ) {
                                            DropdownMenuItem(
                                                onClick = {
                                                    haptics.tap()
                                                    menuOpen = false
                                                    renameText = project.title
                                                    pendingRename = project
                                                },
                                                text = { Text(stringResource(R.string.canvas_sketch_rename)) },
                                                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                                shape = MenuDefaults.itemShape(0, 3).shape,
                                                colors = MenuDefaults.itemVibrantColors()
                                            )
                                            DropdownMenuItem(
                                                onClick = {
                                                    haptics.tap()
                                                    menuOpen = false
                                                    onDuplicateProject(project)
                                                },
                                                text = { Text(stringResource(R.string.canvas_sketch_duplicate)) },
                                                leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                                                shape = MenuDefaults.itemShape(1, 3).shape,
                                                colors = MenuDefaults.itemVibrantColors()
                                            )
                                            DropdownMenuItem(
                                                onClick = {
                                                    haptics.tap()
                                                    menuOpen = false
                                                    pendingDelete = project
                                                },
                                                text = { Text(stringResource(R.string.canvas_sketch_delete)) },
                                                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                                                shape = MenuDefaults.itemShape(2, 3).shape,
                                                colors = MenuDefaults.itemVibrantColors()
                                            )
                                        }
                                    }
                                }
                            },
                            colors = ListItemDefaults.segmentedColors(
                                containerColor = if (isActive) {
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
    }

    val renaming = pendingRename
    if (renaming != null) {
        AlertDialog(
            onDismissRequest = { pendingRename = null },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            icon = {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text(stringResource(R.string.canvas_sketch_rename)) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    placeholder = { Text(stringResource(R.string.canvas_sketch_name_hint)) },
                    singleLine = true,
                    shape = FieldShape,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.tap()
                        onRenameProject(renaming, renameText)
                        pendingRename = null
                    },
                    enabled = renameText.isNotBlank(),
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingRename = null },
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(stringResource(R.string.canvas_cancel))
                }
            }
        )
    }

    val deleting = pendingDelete
    if (deleting != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            icon = {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text(stringResource(R.string.canvas_sketch_delete_confirm_title)) },
            text = { Text(stringResource(R.string.canvas_sketch_delete_confirm_message, deleting.title)) },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.tap()
                        onDeleteProject(deleting)
                        pendingDelete = null
                    },
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDelete = null },
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(stringResource(R.string.canvas_cancel))
                }
            }
        )
    }
}
