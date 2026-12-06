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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Category
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.filion.ModelTarget
import dev.qtremors.filion.R
import dev.qtremors.filion.settings.ModelCollection
import dev.qtremors.filion.theme.expressiveSegmentedShapes
import dev.qtremors.filion.ui.FilionSectionHeader
import dev.qtremors.filion.ui.IconBadge
import dev.qtremors.filion.ui.filionSegmentedColors
import dev.qtremors.filion.ui.formatViewerFileSize
import dev.qtremors.filion.ui.rememberFilionHaptics
import dev.qtremors.filion.viewer.ModelThumbnail
import dev.qtremors.filion.viewer.modelFormatBadge

@Immutable
data class FormatBreakdownEntry(
    val formatBadge: String,
    val count: Int,
    val totalBytes: Long,
    val fraction: Float
)

@Immutable
data class LibraryOverviewStats(
    val totalModels: Int,
    val totalBytes: Long,
    val favoriteCount: Int,
    val collectionCount: Int,
    val formatBreakdown: List<FormatBreakdownEntry>,
    val largestModels: List<ModelTarget>
)

fun computeLibraryOverview(
    models: List<ModelTarget>,
    favoriteKeys: Set<String>,
    collections: List<ModelCollection>
): LibraryOverviewStats {
    val totalBytes = models.sumOf { it.sizeBytes.coerceAtLeast(0L) }
    val totalCount = models.size.coerceAtLeast(1)
    val grouped = models.groupBy { modelFormatBadge(it.displayName, it.mimeType) }
        .map { (badge, items) ->
            FormatBreakdownEntry(
                formatBadge = badge,
                count = items.size,
                totalBytes = items.sumOf { it.sizeBytes.coerceAtLeast(0L) },
                fraction = (items.size.toFloat() / totalCount.toFloat()).coerceIn(0.05f, 1f)
            )
        }
        .sortedByDescending { it.count }

    return LibraryOverviewStats(
        totalModels = models.size,
        totalBytes = totalBytes,
        favoriteCount = models.count { it.canonicalKey in favoriteKeys },
        collectionCount = collections.size,
        formatBreakdown = grouped,
        largestModels = models.sortedByDescending { it.sizeBytes }.take(3)
    )
}

@Composable
fun LibraryOverviewSheet(
    models: List<ModelTarget>,
    favoriteKeys: Set<String>,
    collections: List<ModelCollection>,
    onFilterByFormat: (String) -> Unit,
    onOpenModel: (ModelTarget) -> Unit,
    onDismiss: () -> Unit
) {
    @Suppress("DEPRECATION")
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberFilionHaptics()
    val stats = remember(models, favoriteKeys, collections) {
        computeLibraryOverview(models, favoriteKeys, collections)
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
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                text = stringResource(R.string.library_overview),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            // Summary Stat Cards Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OverviewMetricCard(
                    value = stats.totalModels.toString(),
                    label = stringResource(R.string.library_total_models),
                    modifier = Modifier.weight(1f)
                )
                OverviewMetricCard(
                    value = formatViewerFileSize(stats.totalBytes),
                    label = stringResource(R.string.library_total_size),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OverviewMetricCard(
                    value = stats.favoriteCount.toString(),
                    label = stringResource(R.string.favorites),
                    modifier = Modifier.weight(1f)
                )
                OverviewMetricCard(
                    value = stats.collectionCount.toString(),
                    label = stringResource(R.string.collections),
                    modifier = Modifier.weight(1f)
                )
            }

            if (stats.formatBreakdown.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilionSectionHeader(text = stringResource(R.string.library_by_format))
                    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                        stats.formatBreakdown.forEachIndexed { index, entry ->
                            SegmentedListItem(
                                onClick = {
                                    haptics.tap()
                                    onFilterByFormat(entry.formatBadge)
                                    onDismiss()
                                },
                                shapes = expressiveSegmentedShapes(index = index, count = stats.formatBreakdown.size),
                                leadingContent = {
                                    IconBadge(icon = Icons.Default.Category, key = entry.formatBadge)
                                },
                                content = {
                                    Text(entry.formatBadge, fontWeight = FontWeight.SemiBold)
                                },
                                supportingContent = {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            stringResource(
                                                if (entry.count == 1) {
                                                    R.string.library_format_summary_singular
                                                } else {
                                                    R.string.library_format_summary
                                                },
                                                entry.count,
                                                formatViewerFileSize(entry.totalBytes)
                                            )
                                        )
                                        LinearWavyProgressIndicator(
                                            progress = { entry.fraction },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                },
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

            if (stats.largestModels.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilionSectionHeader(text = stringResource(R.string.library_largest_models))
                    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                        stats.largestModels.forEachIndexed { index, model ->
                            SegmentedListItem(
                                onClick = {
                                    haptics.tap()
                                    onDismiss()
                                    onOpenModel(model)
                                },
                                shapes = expressiveSegmentedShapes(index = index, count = stats.largestModels.size),
                                leadingContent = {
                                    ModelThumbnail(
                                        canonicalKey = model.canonicalKey,
                                        displayName = model.displayName,
                                        size = 40.dp,
                                        iconSize = 20.dp
                                    )
                                },
                                content = {
                                    Text(
                                        text = model.displayName,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                },
                                supportingContent = {
                                    Text(
                                        text = "${modelFormatBadge(model.displayName, model.mimeType)} • ${formatViewerFileSize(model.sizeBytes)}"
                                    )
                                },
                                colors = filionSegmentedColors()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewMetricCard(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceBright,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
