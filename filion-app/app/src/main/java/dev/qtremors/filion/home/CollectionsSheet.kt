@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class
)

package dev.qtremors.filion.home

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.filion.R
import dev.qtremors.filion.settings.ModelCollection
import dev.qtremors.filion.theme.FieldShape
import dev.qtremors.filion.theme.expressiveSegmentedShapes
import dev.qtremors.filion.ui.EmptyState
import dev.qtremors.filion.ui.IconBadge
import dev.qtremors.filion.ui.filionSegmentedColors
import dev.qtremors.filion.ui.rememberFilionHaptics

/**
 * Material 3 Expressive modal bottom sheet for creating, renaming, deleting, and assigning
 * 3D models to user-defined [ModelCollection] groups.
 */
@Composable
fun CollectionsSheet(
    collections: List<ModelCollection>,
    targetModelKeys: Set<String> = emptySet(),
    onCreateCollection: (String, Set<String>) -> Unit,
    onRenameCollection: (String, String) -> Unit,
    onDeleteCollection: (String) -> Unit,
    onToggleModelInCollection: (String, String) -> Unit,
    onAddModelsToCollection: (String, Set<String>) -> Unit,
    onSelectCollectionFilter: ((String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    @Suppress("DEPRECATION")
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberFilionHaptics()
    val isAssignMode = targetModelKeys.isNotEmpty()

    var newCollectionName by remember { mutableStateOf("") }
    var collectionPendingRename by remember { mutableStateOf<ModelCollection?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var collectionPendingDelete by remember { mutableStateOf<ModelCollection?>(null) }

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(
                    if (isAssignMode) R.string.add_to_collection else R.string.collections
                ),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            // Inline Create Collection row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newCollectionName,
                    onValueChange = { newCollectionName = it },
                    placeholder = { Text(stringResource(R.string.collection_name_hint)) },
                    singleLine = true,
                    shape = FieldShape,
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(
                    onClick = {
                        val trimmed = newCollectionName.trim()
                        if (trimmed.isNotEmpty()) {
                            haptics.tap()
                            onCreateCollection(trimmed, targetModelKeys)
                            newCollectionName = ""
                            if (isAssignMode && targetModelKeys.size > 1) {
                                onDismiss()
                            }
                        }
                    },
                    enabled = newCollectionName.isNotBlank(),
                    shapes = ButtonDefaults.shapes()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.create))
                }
            }

            if (collections.isEmpty()) {
                EmptyState(
                    icon = Icons.Default.CollectionsBookmark,
                    title = stringResource(R.string.no_collections_title),
                    description = stringResource(R.string.no_collections_description)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                    collections.forEachIndexed { index, collection ->
                        val allAssigned = isAssignMode && targetModelKeys.all { it in collection.modelKeys }
                        val singleKey = targetModelKeys.singleOrNull()
                        SegmentedListItem(
                            onClick = {
                                haptics.tap()
                                if (singleKey != null) {
                                    onToggleModelInCollection(collection.id, singleKey)
                                } else if (isAssignMode) {
                                    onAddModelsToCollection(collection.id, targetModelKeys)
                                    onDismiss()
                                } else if (onSelectCollectionFilter != null) {
                                    onSelectCollectionFilter(collection.id)
                                    onDismiss()
                                }
                            },
                            shapes = expressiveSegmentedShapes(index = index, count = collections.size),
                            leadingContent = {
                                IconBadge(
                                    icon = Icons.Default.CollectionsBookmark,
                                    key = collection.name
                                )
                            },
                            content = {
                                Text(
                                    text = collection.name,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            supportingContent = {
                                Text(stringResource(R.string.collection_model_count, collection.modelKeys.size))
                            },
                            trailingContent = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (allAssigned) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    if (!isAssignMode) {
                                        IconButton(
                                            onClick = {
                                                haptics.tap()
                                                renameInput = collection.name
                                                collectionPendingRename = collection
                                            },
                                            shapes = IconButtonDefaults.shapes()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = stringResource(R.string.collection_rename),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                haptics.tap()
                                                collectionPendingDelete = collection
                                            },
                                            shapes = IconButtonDefaults.shapes()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = stringResource(R.string.collection_delete),
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            },
                            colors = filionSegmentedColors()
                        )
                    }
                }
            }
        }
    }

    val renaming = collectionPendingRename
    if (renaming != null) {
        AlertDialog(
            onDismissRequest = { collectionPendingRename = null },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            icon = {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text(stringResource(R.string.collection_rename)) },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    placeholder = { Text(stringResource(R.string.collection_name_hint)) },
                    singleLine = true,
                    shape = FieldShape,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.tap()
                        onRenameCollection(renaming.id, renameInput)
                        collectionPendingRename = null
                    },
                    enabled = renameInput.isNotBlank(),
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { collectionPendingRename = null },
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(stringResource(R.string.canvas_cancel))
                }
            }
        )
    }

    val deleting = collectionPendingDelete
    if (deleting != null) {
        AlertDialog(
            onDismissRequest = { collectionPendingDelete = null },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            icon = {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text(stringResource(R.string.collection_delete_confirm_title)) },
            text = { Text(stringResource(R.string.collection_delete_confirm_message, deleting.name)) },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.tap()
                        onDeleteCollection(deleting.id)
                        collectionPendingDelete = null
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
                    onClick = { collectionPendingDelete = null },
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(stringResource(R.string.canvas_cancel))
                }
            }
        )
    }
}
