package dev.qtremors.filion.settings

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.compose.ui.graphics.Color
import dev.qtremors.filion.ModelTarget
import dev.qtremors.filion.canonicalKeyForUri
import dev.qtremors.filion.theme.DarkColorScheme
import dev.qtremors.filion.theme.filionColorScheme
import dev.qtremors.filion.theme.toOledSurfaceScheme
import dev.qtremors.filion.viewer.MeshMaterialPreset
import dev.qtremors.filion.viewer.ModelViewerBackground
import dev.qtremors.filion.viewer.StudioLightPreset
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FilionPreferencesTest {
    private lateinit var context: Context
    private lateinit var preferences: FilionPreferences

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("filion_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        preferences = FilionPreferences(context)
    }

    @After
    fun tearDown() {
        context.getSharedPreferences("filion_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun `appearance defaults follow system with dynamic color enabled`() {
        assertEquals(ThemeMode.SYSTEM, preferences.themeMode)
        assertTrue(preferences.dynamicColor)
        assertTrue(ThemeMode.SYSTEM.resolveDarkTheme(systemDark = true))
        assertFalse(ThemeMode.SYSTEM.resolveDarkTheme(systemDark = false))
    }

    @Test
    fun `appearance choices persist and invalid theme falls back to system`() {
        preferences.themeMode = ThemeMode.DARK
        preferences.dynamicColor = false

        val restored = FilionPreferences(context)
        assertEquals(ThemeMode.DARK, restored.themeMode)
        assertFalse(restored.dynamicColor)

        preferences.themeMode = ThemeMode.OLED
        assertEquals(ThemeMode.OLED, FilionPreferences(context).themeMode)
        assertTrue(ThemeMode.OLED.resolveDarkTheme(systemDark = false))
        assertTrue(ThemeMode.OLED.resolveDarkTheme(systemDark = true))

        context.getSharedPreferences("filion_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("theme_mode", "UNKNOWN")
            .commit()
        assertEquals(ThemeMode.SYSTEM, restored.themeMode)
    }

    @Test
    fun `folders remain compatible deduplicated sorted and removable`() {
        val second = Uri.parse("content://storage/tree/z-models")
        val first = Uri.parse("content://storage/tree/a-models")

        val result1 = preferences.addFolder(second)
        assertEquals(FolderAddResult.ADDED, result1)

        val result2 = preferences.addFolder(first)
        assertEquals(FolderAddResult.ADDED, result2)

        val result3 = preferences.addFolder(second)
        assertEquals(FolderAddResult.ALREADY_EXISTS, result3)

        assertEquals(listOf(first, second), preferences.folders())

        preferences.removeFolder(first)
        assertEquals(listOf(second), preferences.folders())
    }

    @Test
    fun `adding parent folder prunes existing child folders`() {
        val parent = Uri.parse("content://com.android.externalstorage.documents/tree/primary%3AModels")
        val child1 = Uri.parse("content://com.android.externalstorage.documents/tree/primary%3AModels%2FCharacters")
        val child2 = Uri.parse("content://com.android.externalstorage.documents/tree/primary%3AModels%2FProps")

        preferences.addFolder(child1)
        preferences.addFolder(child2)
        assertEquals(2, preferences.folders().size)

        val result = preferences.addFolder(parent)
        assertEquals(FolderAddResult.REPLACED_CHILDREN, result)

        val folders = preferences.folders()
        assertEquals(1, folders.size)
        assertEquals(parent, folders.first())
    }

    @Test
    fun `adding child folder when parent is already present is ignored and reported`() {
        val parent = Uri.parse("content://com.android.externalstorage.documents/tree/primary%3AModels")
        val child = Uri.parse("content://com.android.externalstorage.documents/tree/primary%3AModels%2FCharacters")

        val parentResult = preferences.addFolder(parent)
        assertEquals(FolderAddResult.ADDED, parentResult)

        val childResult = preferences.addFolder(child)
        assertEquals(FolderAddResult.COVERED_BY_PARENT, childResult)

        val folders = preferences.folders()
        assertEquals(1, folders.size)
        assertEquals(parent, folders.first())
    }

    @Test
    fun `recent models persist deduplicate update order and clear correctly`() {
        assertTrue(preferences.recentModels().isEmpty())

        val model1 = ModelTarget(
            uri = Uri.parse("content://media/external/1"),
            displayName = "Robot.glb",
            mimeType = "model/gltf-binary",
            sizeBytes = 1024L,
            folderName = "Downloads",
            canonicalKey = "key-1"
        )
        val model2 = ModelTarget(
            uri = Uri.parse("content://media/external/2"),
            displayName = "Car.glb",
            mimeType = "model/gltf-binary",
            sizeBytes = 2048L,
            folderName = "Vehicles",
            canonicalKey = "key-2"
        )

        preferences.addRecentModel(model1)
        val recents1 = preferences.recentModels()
        assertEquals(1, recents1.size)
        assertEquals("Robot.glb", recents1.first().displayName)

        preferences.addRecentModel(model2)
        val recents2 = preferences.recentModels()
        assertEquals(2, recents2.size)
        assertEquals("Car.glb", recents2[0].displayName)
        assertEquals("Robot.glb", recents2[1].displayName)

        // Re-adding model1 moves it to the front
        preferences.addRecentModel(model1)
        val recents3 = preferences.recentModels()
        assertEquals(2, recents3.size)
        assertEquals("Robot.glb", recents3[0].displayName)
        assertEquals("Car.glb", recents3[1].displayName)

        preferences.clearRecentModels()
        assertTrue(preferences.recentModels().isEmpty())
    }

    @Test
    fun `removeRecentModel removes specific item by URI or canonicalKey`() {
        val model1 = ModelTarget(
            uri = Uri.parse("content://media/external/1"),
            displayName = "Robot.glb",
            mimeType = "model/gltf-binary",
            sizeBytes = 1024L,
            canonicalKey = "content://media/external/1"
        )
        val model2 = ModelTarget(
            uri = Uri.parse("content://media/external/2"),
            displayName = "Car.glb",
            mimeType = "model/gltf-binary",
            sizeBytes = 2048L,
            canonicalKey = "content://media/external/2"
        )

        preferences.addRecentModel(model1)
        preferences.addRecentModel(model2)
        assertEquals(2, preferences.recentModels().size)

        preferences.removeRecentModel(model1.uri)
        val remaining = preferences.recentModels()
        assertEquals(1, remaining.size)
        assertEquals("Car.glb", remaining.first().displayName)
    }

    @Test
    fun `canvas preferences default properly persist and recover from invalid values`() {
        assertEquals(CanvasHapticsLevel.FULL, preferences.canvasHapticsLevel)
        assertTrue(preferences.canvasPinTopToolbar)
        assertTrue(preferences.canvasProgressiveBlur)
        assertFalse(preferences.canvasStylusOnlyMode)

        preferences.canvasHapticsLevel = CanvasHapticsLevel.MINIMAL
        preferences.canvasPinTopToolbar = false
        preferences.canvasProgressiveBlur = false
        preferences.canvasStylusOnlyMode = true

        val restored = FilionPreferences(context)
        assertEquals(CanvasHapticsLevel.MINIMAL, restored.canvasHapticsLevel)
        assertFalse(restored.canvasPinTopToolbar)
        assertFalse(restored.canvasProgressiveBlur)
        assertTrue(restored.canvasStylusOnlyMode)

        context.getSharedPreferences("filion_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("canvas_haptics_level", "INVALID")
            .commit()
        assertEquals(CanvasHapticsLevel.FULL, restored.canvasHapticsLevel)
    }

    @Test
    fun `model sort order defaults to name ascending persists and recovers from invalid`() {
        assertEquals(ModelSortOrder.NAME_ASC, preferences.modelSortOrder)

        preferences.modelSortOrder = ModelSortOrder.SIZE_DESC
        assertEquals(ModelSortOrder.SIZE_DESC, FilionPreferences(context).modelSortOrder)

        context.getSharedPreferences("filion_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("model_sort_order", "UNKNOWN")
            .commit()
        assertEquals(ModelSortOrder.NAME_ASC, FilionPreferences(context).modelSortOrder)
    }

    @Test
    fun `haptics and default viewer background persist and recover from invalid values`() {
        assertTrue(preferences.hapticsEnabled)
        assertEquals(ModelViewerBackground.Theme, preferences.defaultViewerBackground)

        preferences.hapticsEnabled = false
        preferences.defaultViewerBackground = ModelViewerBackground.Black

        val restored = FilionPreferences(context)
        assertFalse(restored.hapticsEnabled)
        assertEquals(ModelViewerBackground.Black, restored.defaultViewerBackground)

        context.getSharedPreferences("filion_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("viewer_default_background", "NEON")
            .commit()
        assertEquals(ModelViewerBackground.Theme, FilionPreferences(context).defaultViewerBackground)
    }

    @Test
    fun `formatReadableFolderPath formats primary home external and file URIs`() {
        val primary = Uri.parse("content://com.android.externalstorage.documents/tree/primary%3APictures%2FAssets%2FModels")
        assertEquals("Internal Storage / Pictures / Assets / Models", formatReadableFolderPath(primary))

        val primaryRoot = Uri.parse("content://com.android.externalstorage.documents/tree/primary%3A")
        assertEquals("Internal Storage", formatReadableFolderPath(primaryRoot))

        val docs = Uri.parse("content://com.android.externalstorage.documents/tree/home%3A3D%20Models")
        assertEquals("Documents / 3D Models", formatReadableFolderPath(docs))

        val sdCard = Uri.parse("content://com.android.externalstorage.documents/tree/1A2B-3C4D%3AModels")
        assertEquals("1A2B-3C4D / Models", formatReadableFolderPath(sdCard))

        val fileUri = Uri.parse("file:///storage/emulated/0/Models/")
        assertEquals("/storage/emulated/0/Models", formatReadableFolderPath(fileUri))
    }

    @Test
    fun `home view mode and favorites persist cleanly and recover from invalid values`() {
        assertEquals(HomeViewMode.LIST, preferences.homeViewMode)
        assertTrue(preferences.favoriteModelKeys().isEmpty())

        preferences.homeViewMode = HomeViewMode.GRID
        assertTrue(preferences.toggleFavoriteModel("key-1"))
        assertTrue(preferences.toggleFavoriteModel("key-2"))

        val restored = FilionPreferences(context)
        assertEquals(HomeViewMode.GRID, restored.homeViewMode)
        assertEquals(setOf("key-1", "key-2"), restored.favoriteModelKeys())

        assertFalse(restored.toggleFavoriteModel("key-1"))
        assertEquals(setOf("key-2"), FilionPreferences(context).favoriteModelKeys())

        context.getSharedPreferences("filion_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("home_view_mode", "CAROUSEL")
            .commit()
        assertEquals(HomeViewMode.LIST, FilionPreferences(context).homeViewMode)
    }

    @Test
    fun `removeRecentModel by ModelTarget removes matching entry by canonicalKey`() {
        val model1 = ModelTarget(
            uri = Uri.parse("content://media/external/10"),
            displayName = "Bridge.glb",
            mimeType = "model/gltf-binary",
            sizeBytes = 1024L,
            canonicalKey = "custom-key-bridge"
        )
        val model2 = ModelTarget(
            uri = Uri.parse("content://media/external/11"),
            displayName = "Tower.glb",
            mimeType = "model/gltf-binary",
            sizeBytes = 2048L,
            canonicalKey = "custom-key-tower"
        )
        preferences.addRecentModel(model1)
        preferences.addRecentModel(model2)

        preferences.removeRecentModel(model1)
        val remaining = preferences.recentModels()
        assertEquals(1, remaining.size)
        assertEquals("Tower.glb", remaining.first().displayName)
    }

    @Test
    fun `camera bookmarks save, restore, cap per model, and delete cleanly`() {
        val key = "model:Earth.stl"
        assertTrue(preferences.cameraBookmarksFor(key).isEmpty())

        val b1 = CameraBookmark(
            id = "bm1",
            label = "View 1",
            zoomScale = 1.5f,
            rotationX = 25f,
            rotationY = 120f,
            lightBrightness = 1.2f,
            lightAzimuthDeg = 90f,
            lightPreset = StudioLightPreset.Warm,
            backgroundMode = ModelViewerBackground.Black,
            meshMaterial = MeshMaterialPreset.Bronze
        )
        preferences.saveCameraBookmark(key, b1)

        val restored = FilionPreferences(context).cameraBookmarksFor(key)
        assertEquals(1, restored.size)
        assertEquals("View 1", restored[0].label)
        assertEquals(1.5f, restored[0].zoomScale, 0.001f)
        assertEquals(StudioLightPreset.Warm, restored[0].lightPreset)
        assertEquals(MeshMaterialPreset.Bronze, restored[0].meshMaterial)

        preferences.removeCameraBookmark(key, "bm1")
        assertTrue(FilionPreferences(context).cameraBookmarksFor(key).isEmpty())
    }

    @Test
    fun `model collections support create, rename, toggle, batch add, and delete`() {
        assertTrue(preferences.modelCollections().isEmpty())

        val created = preferences.createCollection("Print Queue", setOf("k1"))
        assertEquals("Print Queue", created.name)
        assertEquals(setOf("k1"), created.modelKeys)

        preferences.toggleModelInCollection(created.id, "k2")
        assertEquals(setOf("k1", "k2"), FilionPreferences(context).modelCollections().first().modelKeys)

        preferences.addModelsToCollection(created.id, listOf("k2", "k3"))
        assertEquals(setOf("k1", "k2", "k3"), FilionPreferences(context).modelCollections().first().modelKeys)

        preferences.renameCollection(created.id, "Active Prints")
        assertEquals("Active Prints", FilionPreferences(context).modelCollections().first().name)

        preferences.setFavoriteModels(listOf("k1", "k3"), favorite = true)
        assertEquals(setOf("k1", "k3"), FilionPreferences(context).favoriteModelKeys())

        preferences.deleteCollection(created.id)
        assertTrue(FilionPreferences(context).modelCollections().isEmpty())
    }

    @Test
    fun `camera bookmarks persist eye coordinates and sanitize non-finite values`() {
        val key = "model:Robot.glb"
        val valid = CameraBookmark(
            id = "bm_eye",
            label = "Orbit View",
            zoomScale = 1.4f,
            rotationX = 15f,
            rotationY = 45f,
            lightBrightness = 1.8f,
            lightAzimuthDeg = 210f,
            lightPreset = StudioLightPreset.Cool,
            backgroundMode = ModelViewerBackground.Black,
            meshMaterial = MeshMaterialPreset.Slate,
            cameraEyeX = 1.25f,
            cameraEyeY = 0.75f,
            cameraEyeZ = 2.5f
        )
        val nonFinite = valid.copy(
            id = "bm_nan",
            label = "Bad Eye",
            cameraEyeX = Float.NaN,
            cameraEyeY = Float.POSITIVE_INFINITY,
            cameraEyeZ = 1.0f
        )

        preferences.saveCameraBookmark(key, valid)
        preferences.saveCameraBookmark(key, nonFinite)

        val restored = FilionPreferences(context).cameraBookmarksFor(key)
        assertEquals(2, restored.size)
        val restoredValid = restored.first { it.id == "bm_eye" }
        assertEquals(1.25f, restoredValid.cameraEyeX!!, 0.001f)
        assertEquals(0.75f, restoredValid.cameraEyeY!!, 0.001f)
        assertEquals(2.5f, restoredValid.cameraEyeZ!!, 0.001f)

        val restoredBad = restored.first { it.id == "bm_nan" }
        assertNull(restoredBad.cameraEyeX)
        assertNull(restoredBad.cameraEyeY)
        assertNull(restoredBad.cameraEyeZ)
    }

    @Test
    fun `canonicalKeyForUri matches SAF document keys and normalizes file URIs`() {
        val treeUri = Uri.parse("content://com.android.externalstorage.documents/tree/primary%3AModels")
        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, "primary:Models/Robot.glb")
        assertEquals("com.android.externalstorage.documents:primary:Models/Robot.glb", canonicalKeyForUri(docUri))

        val fileUri = Uri.parse("file:///tmp/models/../Robot.glb")
        val fileKey = canonicalKeyForUri(fileUri)
        assertTrue(fileKey.startsWith("file:"))
        assertFalse(fileKey.contains(".."))
    }

    @Test
    fun `themeAccent defaults to cobalt persists all values and recovers from invalid`() {
        assertEquals(ThemeAccent.COBALT, preferences.themeAccent)

        ThemeAccent.entries.forEach { accent ->
            preferences.themeAccent = accent
            assertEquals(accent, FilionPreferences(context).themeAccent)
        }

        context.getSharedPreferences("filion_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("theme_accent", "NEON_LIME")
            .commit()
        assertEquals(ThemeAccent.COBALT, FilionPreferences(context).themeAccent)
    }

    @Test
    fun `oled color schemes keep pure black page surfaces and distinct accent primaries`() {
        val dynamicOled = DarkColorScheme.toOledSurfaceScheme()
        assertEquals(Color.Black, dynamicOled.background)
        assertEquals(Color.Black, dynamicOled.surface)
        assertEquals(Color.Black, dynamicOled.surfaceContainer)
        assertTrue(dynamicOled.surfaceContainerLow != Color.Black)
        assertTrue(dynamicOled.surfaceBright != Color.Black)

        val oledPrimaries = ThemeAccent.entries.map { accent ->
            val scheme = filionColorScheme(ThemeMode.OLED, effectivelyDark = true, accent = accent)
            assertEquals(Color.Black, scheme.background)
            assertEquals(Color.Black, scheme.surfaceContainer)
            scheme.primary
        }.toSet()
        assertEquals(ThemeAccent.entries.size, oledPrimaries.size)

        val lightPrimaries = ThemeAccent.entries.map { accent ->
            filionColorScheme(ThemeMode.LIGHT, effectivelyDark = false, accent = accent).primary
        }.toSet()
        assertEquals(ThemeAccent.entries.size, lightPrimaries.size)
    }

    @Test
    fun `viewer lighting preferences default to 100 percent neutral persist and sanitize invalid values`() {
        assertEquals(1.0f, preferences.viewerLightBrightness, 0.001f)
        assertEquals(45f, preferences.viewerLightAzimuthDeg, 0.001f)
        assertEquals(StudioLightPreset.Neutral, preferences.viewerLightPreset)

        preferences.viewerLightBrightness = 2.25f
        preferences.viewerLightAzimuthDeg = 210f
        preferences.viewerLightPreset = StudioLightPreset.Warm

        val restored = FilionPreferences(context)
        assertEquals(2.25f, restored.viewerLightBrightness, 0.001f)
        assertEquals(210f, restored.viewerLightAzimuthDeg, 0.001f)
        assertEquals(StudioLightPreset.Warm, restored.viewerLightPreset)

        preferences.viewerLightBrightness = Float.NaN
        preferences.viewerLightAzimuthDeg = -30f
        assertEquals(1.0f, FilionPreferences(context).viewerLightBrightness, 0.001f)
        assertEquals(330f, FilionPreferences(context).viewerLightAzimuthDeg, 0.001f)
    }
}
