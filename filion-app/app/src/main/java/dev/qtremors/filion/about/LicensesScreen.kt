@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.qtremors.filion.about

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.filion.R
import dev.qtremors.filion.theme.expressiveSegmentedShapes
import dev.qtremors.filion.theme.spacing
import dev.qtremors.filion.ui.FilionScreenScaffold
import dev.qtremors.filion.ui.FilionSectionHeader
import dev.qtremors.filion.ui.FilionStaticSegmentedItem
import dev.qtremors.filion.ui.FilionTonalIconButton
import dev.qtremors.filion.ui.IconBadge
import dev.qtremors.filion.ui.filionSegmentedColors
import dev.qtremors.filion.ui.filionTopAppBarColors
import dev.qtremors.filion.ui.rememberFilionHaptics
import dev.qtremors.filion.ui.showFilionToast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Immutable
private data class LibraryInfo(
    val name: String,
    val role: String,
    val license: String,
    val url: String
)

private val libraries = listOf(
    LibraryInfo("Google Filament", "Physically based 3D rendering engine", "Apache 2.0", "https://github.com/google/filament"),
    LibraryInfo("SceneView", "Compose 3D scene and camera controls", "Apache 2.0", "https://github.com/SceneView/sceneview"),
    LibraryInfo("Jetpack Compose UI", "Declarative UI toolkit", "Apache 2.0", "https://developer.android.com/jetpack/compose"),
    LibraryInfo("Jetpack Compose Material 3", "Material 3 Expressive components", "Apache 2.0", "https://developer.android.com/jetpack/compose"),
    LibraryInfo("Material Icons Extended", "Vector icon set", "Apache 2.0", "https://developer.android.com/jetpack/compose"),
    LibraryInfo("Kotlin Standard Library", "Core Kotlin language runtime", "Apache 2.0", "https://kotlinlang.org/"),
    LibraryInfo("Kotlin Coroutines", "Asynchronous work and state flows", "Apache 2.0", "https://github.com/Kotlin/kotlinx.coroutines"),
    LibraryInfo("AndroidX Core KTX", "Kotlin extensions for Android APIs", "Apache 2.0", "https://developer.android.com/jetpack/androidx/releases/core"),
    LibraryInfo("AndroidX Activity Compose", "Compose activity and picker bindings", "Apache 2.0", "https://developer.android.com/jetpack/androidx/releases/activity"),
    LibraryInfo("AndroidX Lifecycle Runtime KTX", "Lifecycle-aware coroutines", "Apache 2.0", "https://developer.android.com/jetpack/androidx/releases/lifecycle"),
    LibraryInfo("AndroidX Core Splashscreen", "Startup splash screen handoff", "Apache 2.0", "https://developer.android.com/jetpack/androidx/releases/core")
)

/**
 * Reflows hard-wrapped 80-column license prose into natural paragraphs while
 * keeping blank lines, list items, and indented blocks intact.
 */
internal fun reflowLicenseText(raw: String): String {
    val lines = raw.replace("\r\n", "\n").split("\n")
    val out = StringBuilder()
    val paragraph = StringBuilder()

    fun flushParagraph() {
        if (paragraph.isNotEmpty()) {
            if (out.isNotEmpty()) out.append("\n\n")
            out.append(paragraph)
            paragraph.clear()
        }
    }

    val listPrefix = Regex("""^(\d+\.|[a-zA-Z]\)|[-*])\s+""")

    for (rawLine in lines) {
        val trimmed = rawLine.trim()
        if (trimmed.isEmpty()) {
            flushParagraph()
        } else if (rawLine.startsWith("   ") || listPrefix.containsMatchIn(trimmed)) {
            flushParagraph()
            if (out.isNotEmpty()) out.append("\n")
            out.append(trimmed)
        } else {
            if (paragraph.isNotEmpty()) paragraph.append(' ')
            paragraph.append(trimmed)
        }
    }
    flushParagraph()
    return out.toString()
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LicensesScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val uriHandler = LocalUriHandler.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val haptics = rememberFilionHaptics()
    var showApacheText by rememberSaveable { mutableStateOf(false) }
    var apacheText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(showApacheText, resources) {
        if (showApacheText && apacheText == null) {
            apacheText = withContext(Dispatchers.IO) {
                runCatching {
                    val raw = resources.openRawResource(R.raw.apache_2_0)
                        .bufferedReader()
                        .use { it.readText() }
                    reflowLicenseText(raw)
                }.getOrDefault("Apache License 2.0")
            }
        }
    }

    FilionScreenScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.open_source_licenses),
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
            item(key = "licenses_notice") {
                FilionStaticSegmentedItem(
                    index = 0,
                    count = 1,
                    headlineContent = {
                        Text(
                            text = stringResource(R.string.licenses_notice),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                )
            }

            item(key = "licenses_list") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FilionSectionHeader(text = stringResource(R.string.licenses_section_libraries))
                    Column(
                        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
                    ) {
                        libraries.forEachIndexed { index, lib ->
                            SegmentedListItem(
                                onClick = {
                                    haptics.tap()
                                    runCatching {
                                        uriHandler.openUri(lib.url)
                                    }.onFailure {
                                        context.showFilionToast(resources.getString(R.string.no_app_found))
                                    }
                                },
                                shapes = expressiveSegmentedShapes(index = index, count = libraries.size),
                                content = { Text(lib.name) },
                                supportingContent = { Text("${lib.role} • ${lib.license}") },
                                leadingContent = {
                                    IconBadge(icon = Icons.Default.Description, key = lib.name)
                                },
                                trailingContent = {
                                    Icon(
                                        Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = filionSegmentedColors()
                            )
                        }
                    }
                }
            }

            item(key = "apache_toggle") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = {
                            haptics.tap()
                            showApacheText = !showApacheText
                        },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            stringResource(
                                if (showApacheText) R.string.hide_apache_license else R.string.show_apache_license
                            )
                        )
                    }

                    AnimatedVisibility(visible = showApacheText) {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceBright,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val loadedText = apacheText
                            if (loadedText == null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    LoadingIndicator(modifier = Modifier.size(36.dp))
                                }
                            } else {
                                SelectionContainer {
                                    Text(
                                        text = loadedText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
