@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.qtremors.filion.about

import android.content.ClipData
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Source
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.filion.BuildConfig
import dev.qtremors.filion.R
import dev.qtremors.filion.theme.expressiveSegmentedShapes
import dev.qtremors.filion.theme.spacing
import dev.qtremors.filion.ui.FilionScreenScaffold
import dev.qtremors.filion.ui.FilionSectionHeader
import dev.qtremors.filion.ui.IconBadge
import dev.qtremors.filion.ui.rememberFilionHaptics
import dev.qtremors.filion.ui.showFilionToast
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AboutScreen(
    onOpenLicenses: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val uriHandler = LocalUriHandler.current
    val clipboard = LocalClipboard.current
    val coroutineScope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val haptics = rememberFilionHaptics()

    val copyToClipboard = { text: String ->
        haptics.tap()
        coroutineScope.launch {
            clipboard.setClipEntry(
                ClipEntry(
                    ClipData.newPlainText(resources.getString(R.string.app_name), text)
                )
            )
            context.showFilionToast(resources.getString(R.string.copied_to_clipboard))
        }
    }

    FilionScreenScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.about_title),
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
            // Centered App Hero
            item(key = "about_hero") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_filion_logo_color),
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier.size(88.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.about_tagline),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Project Section
            item(key = "about_project") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FilionSectionHeader(text = stringResource(R.string.section_project))
                    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                        SegmentedListItem(
                            onClick = {
                                haptics.tap()
                                uriHandler.openUri(resources.getString(R.string.developer_url))
                            },
                            shapes = expressiveSegmentedShapes(index = 0, count = 5),
                            content = { Text(stringResource(R.string.developer)) },
                            supportingContent = { Text(stringResource(R.string.developer_name)) },
                            leadingContent = { IconBadge(Icons.Default.Code, key = "developer") },
                            trailingContent = {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceBright)
                        )
                        SegmentedListItem(
                            onClick = {
                                haptics.tap()
                                uriHandler.openUri(resources.getString(R.string.website_url))
                            },
                            shapes = expressiveSegmentedShapes(index = 1, count = 5),
                            content = { Text(stringResource(R.string.website)) },
                            supportingContent = { Text(stringResource(R.string.website_display)) },
                            leadingContent = { IconBadge(Icons.Default.Language, key = "website") },
                            trailingContent = {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceBright)
                        )
                        SegmentedListItem(
                            onClick = {
                                haptics.tap()
                                uriHandler.openUri(resources.getString(R.string.repository_full_url))
                            },
                            shapes = expressiveSegmentedShapes(index = 2, count = 5),
                            content = { Text(stringResource(R.string.repository)) },
                            supportingContent = { Text(stringResource(R.string.repository_url)) },
                            leadingContent = { IconBadge(Icons.Default.Source, key = "repository") },
                            trailingContent = {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceBright)
                        )
                        SegmentedListItem(
                            onClick = {
                                haptics.tap()
                                uriHandler.openUri(resources.getString(R.string.view_releases_url))
                            },
                            shapes = expressiveSegmentedShapes(index = 3, count = 5),
                            content = { Text(stringResource(R.string.view_releases)) },
                            supportingContent = { Text(stringResource(R.string.view_releases_description)) },
                            leadingContent = { IconBadge(Icons.Default.History, key = "releases") },
                            trailingContent = {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceBright)
                        )
                        SegmentedListItem(
                            onClick = {
                                haptics.tap()
                                uriHandler.openUri(resources.getString(R.string.report_issue_url))
                            },
                            shapes = expressiveSegmentedShapes(index = 4, count = 5),
                            content = { Text(stringResource(R.string.report_issue)) },
                            supportingContent = { Text(stringResource(R.string.report_issue_description)) },
                            leadingContent = { IconBadge(Icons.Default.BugReport, key = "issues") },
                            trailingContent = {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceBright)
                        )
                    }
                }
            }

            // Legal Section
            item(key = "about_legal") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FilionSectionHeader(text = stringResource(R.string.section_privacy))
                    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                        SegmentedListItem(
                            onClick = {
                                haptics.tap()
                                onOpenPrivacy()
                            },
                            shapes = expressiveSegmentedShapes(index = 0, count = 3),
                            content = { Text(stringResource(R.string.privacy_policy)) },
                            supportingContent = { Text(stringResource(R.string.privacy_summary)) },
                            leadingContent = { IconBadge(Icons.Default.Lock, key = "privacy") },
                            trailingContent = {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                            },
                            colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceBright)
                        )
                        SegmentedListItem(
                            onClick = {
                                haptics.tap()
                                uriHandler.openUri(resources.getString(R.string.project_license_url))
                            },
                            shapes = expressiveSegmentedShapes(index = 1, count = 3),
                            content = { Text(stringResource(R.string.project_license)) },
                            supportingContent = { Text(stringResource(R.string.mit_license)) },
                            leadingContent = { IconBadge(Icons.Default.Description, key = "license") },
                            trailingContent = {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceBright)
                        )
                        SegmentedListItem(
                            onClick = {
                                haptics.tap()
                                onOpenLicenses()
                            },
                            shapes = expressiveSegmentedShapes(index = 2, count = 3),
                            content = { Text(stringResource(R.string.open_source_licenses)) },
                            supportingContent = { Text(stringResource(R.string.open_source_licenses_description)) },
                            leadingContent = { IconBadge(Icons.AutoMirrored.Filled.Assignment, key = "oss_licenses") },
                            trailingContent = {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                            },
                            colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceBright)
                        )
                    }
                }
            }

            // This Device Section
            item(key = "about_device") {
                val deviceTitle = remember {
                    val manufacturer = Build.MANUFACTURER.orEmpty().trim()
                    val model = Build.MODEL.orEmpty().trim()
                    when {
                        manufacturer.isBlank() -> model
                        model.startsWith(manufacturer, ignoreCase = true) ->
                            model.replaceFirstChar { it.uppercaseChar() }
                        else -> "${manufacturer.replaceFirstChar { it.uppercaseChar() }} $model"
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FilionSectionHeader(text = stringResource(R.string.device))
                    SegmentedListItem(
                        onClick = {
                            copyToClipboard(
                                "Filion v${BuildConfig.VERSION_NAME} | $deviceTitle | Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
                            )
                        },
                        shapes = expressiveSegmentedShapes(index = 0, count = 1),
                        content = { Text(deviceTitle) },
                        supportingContent = {
                            Text(
                                stringResource(
                                    R.string.device_android_version,
                                    Build.VERSION.RELEASE,
                                    Build.VERSION.SDK_INT
                                )
                            )
                        },
                        leadingContent = { IconBadge(Icons.Default.PhoneAndroid, key = "device") },
                        trailingContent = {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = stringResource(R.string.copy_device_info),
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceBright)
                    )
                }
            }
        }
    }
}
