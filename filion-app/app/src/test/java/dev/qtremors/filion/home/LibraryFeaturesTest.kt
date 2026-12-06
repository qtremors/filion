package dev.qtremors.filion.home

import android.net.Uri
import dev.qtremors.filion.ModelTarget
import dev.qtremors.filion.settings.ModelCollection
import dev.qtremors.filion.settings.ModelSortOrder
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LibraryFeaturesTest {

    private fun sampleModels(): List<ModelTarget> = listOf(
        ModelTarget(
            uri = Uri.parse("content://docs/1"),
            displayName = "AlienX.glb",
            mimeType = "model/gltf-binary",
            sizeBytes = 1_500_000L,
            folderName = "Models",
            canonicalKey = "k1"
        ),
        ModelTarget(
            uri = Uri.parse("content://docs/2"),
            displayName = "Earth.stl",
            mimeType = "model/stl",
            sizeBytes = 194_000_000L,
            folderName = "Models",
            canonicalKey = "k2"
        ),
        ModelTarget(
            uri = Uri.parse("content://docs/3"),
            displayName = "Bracket.3mf",
            mimeType = "model/3mf",
            sizeBytes = 420_000L,
            folderName = "Prints",
            canonicalKey = "k3"
        ),
        ModelTarget(
            uri = Uri.parse("content://docs/4"),
            displayName = "Scan.ply",
            mimeType = "application/octet-stream",
            sizeBytes = 8_200_000L,
            folderName = "Scans",
            canonicalKey = "k4"
        )
    )

    @Test
    fun `filterAndSortModels filters by collection, format badge, and format-aware search`() {
        val models = sampleModels()
        val printQueue = ModelCollection(id = "c1", name = "Print Queue", modelKeys = setOf("k2", "k3"))

        val inCol = filterAndSortModels(
            localModels = models,
            selectedFolder = null,
            searchQuery = "",
            sortOrder = ModelSortOrder.NAME_ASC,
            selectedCollection = printQueue
        )
        assertEquals(listOf("Bracket.3mf", "Earth.stl"), inCol.map { it.displayName })

        val stlOnly = filterAndSortModels(
            localModels = models,
            selectedFolder = null,
            searchQuery = "",
            sortOrder = ModelSortOrder.NAME_ASC,
            selectedCollection = printQueue,
            selectedFormatBadge = "STL"
        )
        assertEquals(listOf("Earth.stl"), stlOnly.map { it.displayName })

        val plySearch = filterAndSortModels(
            localModels = models,
            selectedFolder = null,
            searchQuery = "ply",
            sortOrder = ModelSortOrder.NAME_ASC
        )
        assertEquals(listOf("Scan.ply"), plySearch.map { it.displayName })
    }

    @Test
    fun `computeLibraryOverview aggregates totals, format breakdown, and top largest models`() {
        val models = sampleModels()
        val collections = listOf(ModelCollection("c1", "Print Queue", setOf("k2")))
        val overview = computeLibraryOverview(
            models = models,
            favoriteKeys = setOf("k1", "k2"),
            collections = collections
        )

        assertEquals(4, overview.totalModels)
        assertEquals(204_120_000L, overview.totalBytes)
        assertEquals(2, overview.favoriteCount)
        assertEquals(1, overview.collectionCount)
        assertEquals(4, overview.formatBreakdown.size)
        assertEquals(3, overview.largestModels.size)
        assertEquals("Earth.stl", overview.largestModels[0].displayName)
        assertEquals("Scan.ply", overview.largestModels[1].displayName)
        assertEquals("AlienX.glb", overview.largestModels[2].displayName)
    }
}
