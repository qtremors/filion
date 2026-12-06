package dev.qtremors.filion

import android.net.Uri
import dev.qtremors.filion.home.filterAndSortModels
import dev.qtremors.filion.settings.ModelSortOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ModelSortingTest {

    @Test
    fun `natural name sorting orders numeric suffixes by value`() {
        val models = listOf(
            sampleModel("Drone10.glb", 100L),
            sampleModel("Drone2.glb", 200L),
            sampleModel("Drone1.glb", 300L),
            sampleModel("Asteroid 101955 Bennu.glb", 400L),
            sampleModel("Asteroid 4 Vesta (A).glb", 500L)
        )

        val sorted = models.sortedByOrder(ModelSortOrder.NAME_ASC).map { it.displayName }
        assertEquals(
            listOf(
                "Asteroid 4 Vesta (A).glb",
                "Asteroid 101955 Bennu.glb",
                "Drone1.glb",
                "Drone2.glb",
                "Drone10.glb"
            ),
            sorted
        )

        val desc = models.sortedByOrder(ModelSortOrder.NAME_DESC).map { it.displayName }
        assertEquals(sorted.reversed(), desc)
    }

    @Test
    fun `size sorting orders by bytes with natural name tie breaker`() {
        val models = listOf(
            sampleModel("Small.glb", 100L),
            sampleModel("LargeB.glb", 5000L),
            sampleModel("LargeA.glb", 5000L)
        )

        val largestFirst = models.sortedByOrder(ModelSortOrder.SIZE_DESC).map { it.displayName }
        assertEquals(listOf("LargeA.glb", "LargeB.glb", "Small.glb"), largestFirst)

        val smallestFirst = models.sortedByOrder(ModelSortOrder.SIZE_ASC).map { it.displayName }
        assertEquals(listOf("Small.glb", "LargeA.glb", "LargeB.glb"), smallestFirst)
    }

    @Test
    fun `belongsToFolder matches nested subfolder models by rootFolderUri`() {
        val assetsRoot = FolderItem(
            uri = Uri.parse("content://com.android.externalstorage.documents/tree/primary%3APictures%2Fassets"),
            displayName = "assets"
        )
        val otherRoot = FolderItem(
            uri = Uri.parse("content://com.android.externalstorage.documents/tree/primary%3ADownloads"),
            displayName = "Downloads"
        )
        val nestedModel = ModelTarget(
            uri = Uri.parse("content://com.android.externalstorage.documents/tree/primary%3APictures%2Fassets/document/primary%3APictures%2Fassets%2Fmodels%2FDrone.glb"),
            displayName = "Drone.glb",
            mimeType = "model/gltf-binary",
            sizeBytes = 2048L,
            folderName = "models",
            rootFolderUri = assetsRoot.uri.toString()
        )

        assertTrue(nestedModel.belongsToFolder(assetsRoot))
        assertFalse(nestedModel.belongsToFolder(otherRoot))

        val filtered = filterAndSortModels(
            localModels = listOf(nestedModel),
            selectedFolder = assetsRoot,
            searchQuery = "drone",
            sortOrder = ModelSortOrder.NAME_ASC
        )
        assertEquals(1, filtered.size)
    }

    @Test
    fun `favoritesOnly filter keeps only pinned models while respecting search and sort`() {
        val a = sampleModel("Bridge.glb", 2000L)
        val b = sampleModel("Block.glb", 4000L)
        val c = sampleModel("Alien.glb", 1000L)

        val favorites = filterAndSortModels(
            localModels = listOf(a, b, c),
            selectedFolder = null,
            searchQuery = "",
            sortOrder = ModelSortOrder.SIZE_DESC,
            favoritesOnly = true,
            favoriteKeys = setOf(a.canonicalKey, b.canonicalKey)
        )
        assertEquals(listOf("Block.glb", "Bridge.glb"), favorites.map { it.displayName })

        val searchedFavorites = filterAndSortModels(
            localModels = listOf(a, b, c),
            selectedFolder = null,
            searchQuery = "bridge",
            sortOrder = ModelSortOrder.NAME_ASC,
            favoritesOnly = true,
            favoriteKeys = setOf(a.canonicalKey, b.canonicalKey)
        )
        assertEquals(listOf("Bridge.glb"), searchedFavorites.map { it.displayName })
    }

    @Test
    fun `compareNaturalIgnoreCase is strictly transitive across leading-zero numeric chunks`() {
        val a = "01_mesh"
        val b = "1_mesh0"
        val c = "1_mesh1"
        assertTrue(compareNaturalIgnoreCase(a, b) < 0)
        assertTrue(compareNaturalIgnoreCase(b, c) < 0)
        assertTrue(compareNaturalIgnoreCase(a, c) < 0)

        // Sort 48 models with mixed leading zeros to exercise TimSort contract check
        val names = (0 until 48).map { i ->
            when (i % 4) {
                0 -> "01_mesh"
                1 -> "1_mesh0"
                2 -> "1_mesh1"
                else -> "001_mesh"
            }
        }
        val sorted = names.sortedWith(::compareNaturalIgnoreCase)
        assertEquals(48, sorted.size)
    }

    private fun sampleModel(name: String, sizeBytes: Long) = ModelTarget(
        uri = Uri.parse("content://example/$name"),
        displayName = name,
        mimeType = "model/gltf-binary",
        sizeBytes = sizeBytes,
        folderName = "models"
    )
}
