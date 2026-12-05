@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class
)

package dev.qtremors.filion.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.filion.R
import dev.qtremors.filion.theme.expressiveSegmentedShapes
import dev.qtremors.filion.theme.spacing
import dev.qtremors.filion.ui.FilionScreenScaffold
import dev.qtremors.filion.ui.FilionSectionHeader
import dev.qtremors.filion.ui.IconBadge
import dev.qtremors.filion.ui.rememberFilionHaptics

private data class PrivacyItem(
    val key: String,
    val icon: ImageVector,
    val titleRes: Int,
    val bodyRes: Int
)

@Composable
fun PrivacyScreen(
    onNavigateBack: () -> Unit
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val haptics = rememberFilionHaptics()

    val guarantees = listOf(
        PrivacyItem(
            key = "offline",
            icon = Icons.Default.CloudOff,
            titleRes = R.string.privacy_offline_title,
            bodyRes = R.string.privacy_offline_body
        ),
        PrivacyItem(
            key = "no_collection",
            icon = Icons.Default.Shield,
            titleRes = R.string.privacy_no_collection_title,
            bodyRes = R.string.privacy_no_collection_body
        ),
        PrivacyItem(
            key = "no_trackers",
            icon = Icons.Default.Policy,
            titleRes = R.string.privacy_no_trackers_title,
            bodyRes = R.string.privacy_no_trackers_body
        )
    )

    val deviceAccess = listOf(
        PrivacyItem(
            key = "saf_folders",
            icon = Icons.Default.FolderShared,
            titleRes = R.string.privacy_files_title,
            bodyRes = R.string.privacy_files_body
        ),
        PrivacyItem(
            key = "local_prefs",
            icon = Icons.Default.Save,
            titleRes = R.string.privacy_storage_title,
            bodyRes = R.string.privacy_storage_body
        )
    )

    FilionScreenScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.privacy_policy),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    IconButton(
                        onClick = {
                            haptics.tap()
                            onNavigateBack()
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
            item(key = "privacy_guarantees") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FilionSectionHeader(text = stringResource(R.string.privacy_section_guarantees))
                    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                        guarantees.forEachIndexed { index, item ->
                            SegmentedListItem(
                                onClick = {},
                                shapes = expressiveSegmentedShapes(index = index, count = guarantees.size),
                                leadingContent = { IconBadge(icon = item.icon, key = item.key) },
                                content = { Text(stringResource(item.titleRes)) },
                                supportingContent = { Text(stringResource(item.bodyRes)) },
                                colors = ListItemDefaults.segmentedColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceBright
                                )
                            )
                        }
                    }
                }
            }

            item(key = "privacy_device_access") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FilionSectionHeader(text = stringResource(R.string.privacy_section_device))
                    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                        deviceAccess.forEachIndexed { index, item ->
                            SegmentedListItem(
                                onClick = {},
                                shapes = expressiveSegmentedShapes(index = index, count = deviceAccess.size),
                                leadingContent = { IconBadge(icon = item.icon, key = item.key) },
                                content = { Text(stringResource(item.titleRes)) },
                                supportingContent = { Text(stringResource(item.bodyRes)) },
                                colors = ListItemDefaults.segmentedColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceBright
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
