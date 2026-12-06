package dev.qtremors.filion.settings

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.core.content.edit
import dev.qtremors.filion.ModelTarget
import dev.qtremors.filion.viewer.MeshMaterialPreset
import dev.qtremors.filion.viewer.ModelViewerBackground
import dev.qtremors.filion.viewer.StudioLightPreset
import org.json.JSONArray
import org.json.JSONObject

private const val PREFS_NAME = "filion_prefs"
private const val KEY_FOLDERS = "scanned_folders"
private const val KEY_THEME_MODE = "theme_mode"
private const val KEY_THEME_ACCENT = "theme_accent"
private const val KEY_DYNAMIC_COLOR = "dynamic_color"
private const val KEY_HAPTICS_ENABLED = "haptics_enabled"
private const val KEY_VIEWER_BACKGROUND = "viewer_default_background"
private const val KEY_VIEWER_LIGHT_BRIGHTNESS = "viewer_light_brightness"
private const val KEY_VIEWER_LIGHT_AZIMUTH = "viewer_light_azimuth"
private const val KEY_VIEWER_LIGHT_PRESET = "viewer_light_preset"
private const val KEY_RECENT_MODELS = "recent_models"
private const val KEY_CANVAS_HAPTICS = "canvas_haptics_level"
private const val KEY_CANVAS_PIN_TOP_BAR = "canvas_pin_top_toolbar"
private const val KEY_CANVAS_PROGRESSIVE_BLUR = "canvas_progressive_blur"
private const val KEY_CANVAS_STYLUS_ONLY = "canvas_stylus_only"
private const val KEY_MODEL_SORT_ORDER = "model_sort_order"
private const val KEY_HOME_VIEW_MODE = "home_view_mode"
private const val KEY_FAVORITE_MODELS = "favorite_models"
private const val KEY_CAMERA_BOOKMARKS = "camera_bookmarks"
private const val KEY_MODEL_COLLECTIONS = "model_collections"
private const val MAX_RECENT_MODELS = 15
private const val MAX_BOOKMARKS_PER_MODEL = 6
private const val MAX_BOOKMARKED_MODELS = 40

@Immutable
data class ModelCollection(
    val id: String,
    val name: String,
    val modelKeys: Set<String> = emptySet()
)

@Immutable
data class CameraBookmark(
    val id: String,
    val label: String,
    val zoomScale: Float,
    val rotationX: Float,
    val rotationY: Float,
    val lightBrightness: Float = 1f,
    val lightAzimuthDeg: Float = 45f,
    val lightPreset: StudioLightPreset = StudioLightPreset.Neutral,
    val backgroundMode: ModelViewerBackground = ModelViewerBackground.Theme,
    val meshMaterial: MeshMaterialPreset = MeshMaterialPreset.Slate,
    val cameraEyeX: Float? = null,
    val cameraEyeY: Float? = null,
    val cameraEyeZ: Float? = null
)

enum class HomeViewMode {
    LIST,
    GRID;

    companion object {
        fun fromStoredValue(value: String?): HomeViewMode =
            entries.firstOrNull { it.name == value } ?: LIST
    }
}

enum class ModelSortOrder {
    NAME_ASC,
    NAME_DESC,
    SIZE_DESC,
    SIZE_ASC;

    companion object {
        fun fromStoredValue(value: String?): ModelSortOrder =
            entries.firstOrNull { it.name == value } ?: NAME_ASC
    }
}

enum class CanvasHapticsLevel {
    OFF,
    MINIMAL,
    FULL;

    companion object {
        fun fromStoredValue(value: String?): CanvasHapticsLevel =
            entries.firstOrNull { it.name == value } ?: FULL
    }
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    OLED;

    companion object {
        fun fromStoredValue(value: String?): ThemeMode =
            entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}

enum class ThemeAccent {
    COBALT,
    SLATE,
    EMERALD,
    AMBER,
    ROSE,
    VIOLET;

    companion object {
        fun fromStoredValue(value: String?): ThemeAccent =
            entries.firstOrNull { it.name == value } ?: COBALT
    }
}

fun ThemeMode.resolveDarkTheme(systemDark: Boolean): Boolean = when (this) {
    ThemeMode.SYSTEM -> systemDark
    ThemeMode.LIGHT -> false
    ThemeMode.DARK,
    ThemeMode.OLED -> true
}

enum class FolderAddResult {
    ADDED,
    ALREADY_EXISTS,
    COVERED_BY_PARENT,
    REPLACED_CHILDREN
}

fun extractFolderDocId(uri: Uri): String {
    return runCatching {
        android.provider.DocumentsContract.getTreeDocumentId(uri)
    }.getOrNull() ?: uri.path.orEmpty()
}

/**
 * Formats an Android SAF tree or file URI into a clean, human-readable storage path.
 */
fun formatReadableFolderPath(uri: Uri): String {
    if (uri.scheme == "file") {
        return uri.path?.trimEnd('/').orEmpty().ifBlank { uri.toString() }
    }
    val rawDocId = extractFolderDocId(uri).ifBlank { uri.lastPathSegment.orEmpty() }
    if (rawDocId.isBlank()) return uri.toString()

    val decoded = Uri.decode(rawDocId)
    val colonIndex = decoded.indexOf(':')
    if (colonIndex < 0) return decoded

    val volume = decoded.substring(0, colonIndex)
    val relativePath = decoded.substring(colonIndex + 1).trim('/')
    val volumeLabel = when {
        volume.equals("primary", ignoreCase = true) -> "Internal Storage"
        volume.equals("home", ignoreCase = true) -> "Documents"
        else -> volume
    }
    return if (relativePath.isBlank()) {
        volumeLabel
    } else {
        "$volumeLabel / ${relativePath.replace("/", " / ")}"
    }
}

fun isSameFolder(uri1: Uri, uri2: Uri): Boolean {
    if (uri1 == uri2) return true
    if (uri1.scheme != uri2.scheme || uri1.authority != uri2.authority) return false
    val doc1 = extractFolderDocId(uri1).trimEnd('/')
    val doc2 = extractFolderDocId(uri2).trimEnd('/')
    return doc1.isNotEmpty() && doc1 == doc2
}

fun isSubfolder(childUri: Uri, parentUri: Uri): Boolean {
    if (childUri == parentUri) return false
    if (childUri.scheme != parentUri.scheme) return false
    if (childUri.authority != parentUri.authority) return false

    if (childUri.scheme == "file") {
        val childPath = childUri.path?.trimEnd('/') ?: return false
        val parentPath = parentUri.path?.trimEnd('/') ?: return false
        return childPath.startsWith("$parentPath/")
    }

    val childDocId = extractFolderDocId(childUri).trimEnd('/')
    val parentDocId = extractFolderDocId(parentUri).trimEnd('/')

    if (childDocId.isEmpty() || parentDocId.isEmpty()) return false
    if (childDocId == parentDocId) return false

    if (parentDocId.endsWith(":")) {
        return childDocId.startsWith(parentDocId)
    }
    return childDocId.startsWith("$parentDocId/") || childDocId.startsWith("$parentDocId:")
}

fun pruneRedundantFolders(folders: List<Uri>): List<Uri> {
    val result = mutableListOf<Uri>()
    for (folder in folders) {
        val hasAncestor = folders.any { other ->
            other != folder && isSubfolder(childUri = folder, parentUri = other)
        }
        if (!hasAncestor && result.none { isSameFolder(it, folder) }) {
            result.add(folder)
        }
    }
    return result
}

class FilionPreferences(context: Context) {
    private val preferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var themeMode: ThemeMode
        get() = ThemeMode.fromStoredValue(preferences.getString(KEY_THEME_MODE, null))
        set(value) {
            preferences.edit { putString(KEY_THEME_MODE, value.name) }
        }

    var themeAccent: ThemeAccent
        get() = ThemeAccent.fromStoredValue(preferences.getString(KEY_THEME_ACCENT, null))
        set(value) {
            preferences.edit { putString(KEY_THEME_ACCENT, value.name) }
        }

    var dynamicColor: Boolean
        get() = preferences.getBoolean(KEY_DYNAMIC_COLOR, true)
        set(value) {
            preferences.edit { putBoolean(KEY_DYNAMIC_COLOR, value) }
        }

    var hapticsEnabled: Boolean
        get() = preferences.getBoolean(KEY_HAPTICS_ENABLED, true)
        set(value) {
            preferences.edit { putBoolean(KEY_HAPTICS_ENABLED, value) }
        }

    var defaultViewerBackground: ModelViewerBackground
        get() {
            val stored = preferences.getString(KEY_VIEWER_BACKGROUND, null)
            return ModelViewerBackground.entries.firstOrNull { it.name == stored }
                ?: ModelViewerBackground.Theme
        }
        set(value) {
            preferences.edit { putString(KEY_VIEWER_BACKGROUND, value.name) }
        }

    var viewerLightBrightness: Float
        get() = preferences.getFloat(KEY_VIEWER_LIGHT_BRIGHTNESS, 1f)
            .takeIf { it.isFinite() }
            ?.coerceIn(0.10f, 3.0f)
            ?: 1f
        set(value) {
            val safe = value.takeIf { it.isFinite() }?.coerceIn(0.10f, 3.0f) ?: 1f
            preferences.edit { putFloat(KEY_VIEWER_LIGHT_BRIGHTNESS, safe) }
        }

    var viewerLightAzimuthDeg: Float
        get() {
            val raw = preferences.getFloat(KEY_VIEWER_LIGHT_AZIMUTH, 45f)
            if (!raw.isFinite()) return 45f
            return ((raw % 360f) + 360f) % 360f
        }
        set(value) {
            val safe = if (value.isFinite()) ((value % 360f) + 360f) % 360f else 45f
            preferences.edit { putFloat(KEY_VIEWER_LIGHT_AZIMUTH, safe) }
        }

    var viewerLightPreset: StudioLightPreset
        get() {
            val stored = preferences.getString(KEY_VIEWER_LIGHT_PRESET, null)
            return StudioLightPreset.entries.firstOrNull { it.name == stored }
                ?: StudioLightPreset.Neutral
        }
        set(value) {
            preferences.edit { putString(KEY_VIEWER_LIGHT_PRESET, value.name) }
        }

    var canvasHapticsLevel: CanvasHapticsLevel
        get() = CanvasHapticsLevel.fromStoredValue(preferences.getString(KEY_CANVAS_HAPTICS, null))
        set(value) {
            preferences.edit { putString(KEY_CANVAS_HAPTICS, value.name) }
        }

    var canvasPinTopToolbar: Boolean
        get() = preferences.getBoolean(KEY_CANVAS_PIN_TOP_BAR, true)
        set(value) {
            preferences.edit { putBoolean(KEY_CANVAS_PIN_TOP_BAR, value) }
        }

    var canvasProgressiveBlur: Boolean
        get() = preferences.getBoolean(KEY_CANVAS_PROGRESSIVE_BLUR, true)
        set(value) {
            preferences.edit { putBoolean(KEY_CANVAS_PROGRESSIVE_BLUR, value) }
        }

    var canvasStylusOnlyMode: Boolean
        get() = preferences.getBoolean(KEY_CANVAS_STYLUS_ONLY, false)
        set(value) {
            preferences.edit { putBoolean(KEY_CANVAS_STYLUS_ONLY, value) }
        }

    var modelSortOrder: ModelSortOrder
        get() = ModelSortOrder.fromStoredValue(preferences.getString(KEY_MODEL_SORT_ORDER, null))
        set(value) {
            preferences.edit { putString(KEY_MODEL_SORT_ORDER, value.name) }
        }

    var homeViewMode: HomeViewMode
        get() = HomeViewMode.fromStoredValue(preferences.getString(KEY_HOME_VIEW_MODE, null))
        set(value) {
            preferences.edit { putString(KEY_HOME_VIEW_MODE, value.name) }
        }

    fun favoriteModelKeys(): Set<String> = preferences
        .getStringSet(KEY_FAVORITE_MODELS, emptySet())
        .orEmpty()
        .toSet()

    @Synchronized
    fun toggleFavoriteModel(canonicalKey: String): Boolean {
        val updated = favoriteModelKeys().toMutableSet()
        val added = if (canonicalKey in updated) {
            updated.remove(canonicalKey)
            false
        } else {
            updated.add(canonicalKey)
            true
        }
        preferences.edit { putStringSet(KEY_FAVORITE_MODELS, updated) }
        return added
    }

    @Synchronized
    fun setFavoriteModels(canonicalKeys: Collection<String>, favorite: Boolean) {
        val updated = favoriteModelKeys().toMutableSet()
        if (favorite) {
            updated.addAll(canonicalKeys)
        } else {
            updated.removeAll(canonicalKeys.toSet())
        }
        preferences.edit { putStringSet(KEY_FAVORITE_MODELS, updated) }
    }

    fun modelCollections(): List<ModelCollection> {
        val raw = preferences.getString(KEY_MODEL_COLLECTIONS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val result = mutableListOf<ModelCollection>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id")
                val name = obj.optString("name").trim()
                if (id.isBlank() || name.isBlank()) continue
                val keysArr = obj.optJSONArray("keys")
                val keys = mutableSetOf<String>()
                if (keysArr != null) {
                    for (k in 0 until keysArr.length()) {
                        val key = keysArr.optString(k)
                        if (key.isNotBlank()) keys.add(key)
                    }
                }
                result.add(ModelCollection(id = id, name = name, modelKeys = keys))
            }
            result
        }.getOrDefault(emptyList())
    }

    @Synchronized
    fun createCollection(name: String, initialKeys: Set<String> = emptySet()): ModelCollection {
        val trimmed = name.trim().ifBlank { "Collection" }
        val created = ModelCollection(
            id = "col_${System.currentTimeMillis()}_${(0..999).random()}",
            name = trimmed,
            modelKeys = initialKeys
        )
        val updated = modelCollections().toMutableList()
        updated.add(created)
        saveCollections(updated)
        return created
    }

    @Synchronized
    fun renameCollection(id: String, newName: String): List<ModelCollection> {
        val trimmed = newName.trim()
        if (trimmed.isBlank()) return modelCollections()
        val updated = modelCollections().map { col ->
            if (col.id == id) col.copy(name = trimmed) else col
        }
        saveCollections(updated)
        return updated
    }

    @Synchronized
    fun deleteCollection(id: String): List<ModelCollection> {
        val updated = modelCollections().filterNot { it.id == id }
        saveCollections(updated)
        return updated
    }

    @Synchronized
    fun toggleModelInCollection(collectionId: String, canonicalKey: String): List<ModelCollection> {
        val updated = modelCollections().map { col ->
            if (col.id == collectionId) {
                val nextKeys = if (canonicalKey in col.modelKeys) {
                    col.modelKeys - canonicalKey
                } else {
                    col.modelKeys + canonicalKey
                }
                col.copy(modelKeys = nextKeys)
            } else {
                col
            }
        }
        saveCollections(updated)
        return updated
    }

    @Synchronized
    fun addModelsToCollection(collectionId: String, canonicalKeys: Collection<String>): List<ModelCollection> {
        val updated = modelCollections().map { col ->
            if (col.id == collectionId) {
                col.copy(modelKeys = col.modelKeys + canonicalKeys)
            } else {
                col
            }
        }
        saveCollections(updated)
        return updated
    }

    private fun saveCollections(collections: List<ModelCollection>) {
        val arr = JSONArray()
        for (col in collections) {
            val keysArr = JSONArray()
            col.modelKeys.forEach { keysArr.put(it) }
            arr.put(
                JSONObject().apply {
                    put("id", col.id)
                    put("name", col.name)
                    put("keys", keysArr)
                }
            )
        }
        preferences.edit { putString(KEY_MODEL_COLLECTIONS, arr.toString()) }
    }

    fun folders(): List<Uri> = preferences
        .getStringSet(KEY_FOLDERS, emptySet())
        .orEmpty()
        .map(Uri::parse)
        .let(::pruneRedundantFolders)
        .sortedBy(Uri::toString)

    @Synchronized
    fun addFolder(uri: Uri): FolderAddResult {
        val current = folders()
        if (current.any { isSameFolder(it, uri) }) {
            return FolderAddResult.ALREADY_EXISTS
        }
        if (current.any { isSubfolder(childUri = uri, parentUri = it) }) {
            return FolderAddResult.COVERED_BY_PARENT
        }

        val subfolders = current.filter { isSubfolder(childUri = it, parentUri = uri) }
        updateFolders { set ->
            subfolders.forEach { sub -> set.remove(sub.toString()) }
            set.add(uri.toString())
        }

        return if (subfolders.isNotEmpty()) {
            FolderAddResult.REPLACED_CHILDREN
        } else {
            FolderAddResult.ADDED
        }
    }

    @Synchronized
    fun removeFolder(uri: Uri) {
        updateFolders { set ->
            set.removeAll { stored -> isSameFolder(Uri.parse(stored), uri) }
        }
    }

    private fun updateFolders(change: (MutableSet<String>) -> Unit) {
        val folders = preferences
            .getStringSet(KEY_FOLDERS, emptySet())
            .orEmpty()
            .toMutableSet()
        change(folders)
        preferences.edit { putStringSet(KEY_FOLDERS, folders) }
    }

    fun recentModels(): List<ModelTarget> {
        val raw = preferences.getString(KEY_RECENT_MODELS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            val list = mutableListOf<ModelTarget>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val uriStr = obj.optString("uri")
                if (uriStr.isNotBlank()) {
                    list.add(
                        ModelTarget(
                            uri = Uri.parse(uriStr),
                            displayName = obj.optString("displayName", "Model.glb"),
                            mimeType = obj.optString("mimeType", "model/gltf-binary"),
                            sizeBytes = obj.optLong("sizeBytes", 0L),
                            folderName = obj.optString("folderName", ""),
                            canonicalKey = obj.optString("canonicalKey", uriStr),
                            lastOpenedTimestamp = obj.optLong("lastOpenedTimestamp", 0L),
                            rootFolderUri = obj.optString("rootFolderUri", "")
                        )
                    )
                }
            }
            list.distinctBy { it.canonicalKey }
        }.getOrDefault(emptyList())
    }

    @Synchronized
    fun addRecentModel(target: ModelTarget) {
        val current = recentModels().toMutableList()
        current.removeAll { it.canonicalKey == target.canonicalKey || it.uri.toString() == target.uri.toString() }
        val updated = target.copy(lastOpenedTimestamp = System.currentTimeMillis())
        current.add(0, updated)
        val trimmed = current.take(MAX_RECENT_MODELS)
        val array = JSONArray()
        for (item in trimmed) {
            val obj = JSONObject().apply {
                put("uri", item.uri.toString())
                put("displayName", item.displayName)
                put("mimeType", item.mimeType)
                put("sizeBytes", item.sizeBytes)
                put("folderName", item.folderName)
                put("canonicalKey", item.canonicalKey)
                put("lastOpenedTimestamp", item.lastOpenedTimestamp)
                put("rootFolderUri", item.rootFolderUri)
            }
            array.put(obj)
        }
        preferences.edit { putString(KEY_RECENT_MODELS, array.toString()) }
    }

    fun removeRecentModel(uri: Uri) {
        removeRecentModelWhere { it.uri.toString() == uri.toString() || it.canonicalKey == uri.toString() }
    }

    fun removeRecentModel(target: ModelTarget) {
        removeRecentModelWhere {
            it.canonicalKey == target.canonicalKey || it.uri.toString() == target.uri.toString()
        }
    }

    @Synchronized
    private fun removeRecentModelWhere(predicate: (ModelTarget) -> Boolean) {
        val current = recentModels().toMutableList()
        current.removeAll(predicate)
        val array = JSONArray()
        for (item in current) {
            val obj = JSONObject().apply {
                put("uri", item.uri.toString())
                put("displayName", item.displayName)
                put("mimeType", item.mimeType)
                put("sizeBytes", item.sizeBytes)
                put("folderName", item.folderName)
                put("canonicalKey", item.canonicalKey)
                put("lastOpenedTimestamp", item.lastOpenedTimestamp)
                put("rootFolderUri", item.rootFolderUri)
            }
            array.put(obj)
        }
        preferences.edit { putString(KEY_RECENT_MODELS, array.toString()) }
    }

    fun clearRecentModels() {
        preferences.edit { remove(KEY_RECENT_MODELS) }
    }

    fun cameraBookmarksFor(canonicalKey: String): List<CameraBookmark> {
        val root = loadAllBookmarksRoot()
        val arr = root.optJSONArray(canonicalKey) ?: return emptyList()
        val list = mutableListOf<CameraBookmark>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("id")
            if (id.isBlank()) continue
            val eyeX = if (obj.has("cameraEyeX")) obj.optDouble("cameraEyeX", Double.NaN).toFloat().takeIf { it.isFinite() } else null
            val eyeY = if (obj.has("cameraEyeY")) obj.optDouble("cameraEyeY", Double.NaN).toFloat().takeIf { it.isFinite() } else null
            val eyeZ = if (obj.has("cameraEyeZ")) obj.optDouble("cameraEyeZ", Double.NaN).toFloat().takeIf { it.isFinite() } else null
            list.add(
                CameraBookmark(
                    id = id,
                    label = obj.optString("label", "View ${i + 1}"),
                    zoomScale = obj.optDouble("zoomScale", 1.0).toFloat().takeIf { it.isFinite() }?.coerceIn(0.3f, 4f) ?: 1f,
                    rotationX = obj.optDouble("rotationX", 0.0).toFloat().takeIf { it.isFinite() } ?: 0f,
                    rotationY = obj.optDouble("rotationY", 0.0).toFloat().takeIf { it.isFinite() } ?: 0f,
                    lightBrightness = obj.optDouble("lightBrightness", 1.0).toFloat().takeIf { it.isFinite() }?.coerceIn(0.35f, 3f) ?: 1f,
                    lightAzimuthDeg = obj.optDouble("lightAzimuthDeg", 45.0).toFloat().takeIf { it.isFinite() } ?: 45f,
                    lightPreset = StudioLightPreset.entries.firstOrNull {
                        it.name == obj.optString("lightPreset")
                    } ?: StudioLightPreset.Neutral,
                    backgroundMode = ModelViewerBackground.entries.firstOrNull {
                        it.name == obj.optString("backgroundMode")
                    } ?: ModelViewerBackground.Theme,
                    meshMaterial = MeshMaterialPreset.entries.firstOrNull {
                        it.name == obj.optString("meshMaterial")
                    } ?: MeshMaterialPreset.Slate,
                    cameraEyeX = eyeX,
                    cameraEyeY = eyeY,
                    cameraEyeZ = eyeZ
                )
            )
        }
        return list
    }

    @Synchronized
    fun saveCameraBookmark(canonicalKey: String, bookmark: CameraBookmark): List<CameraBookmark> {
        val current = cameraBookmarksFor(canonicalKey)
            .filterNot { it.id == bookmark.id }
            .toMutableList()
        current.add(bookmark)
        val trimmed = current.takeLast(MAX_BOOKMARKS_PER_MODEL)
        writeBookmarksFor(canonicalKey, trimmed)
        return trimmed
    }

    @Synchronized
    fun removeCameraBookmark(canonicalKey: String, bookmarkId: String): List<CameraBookmark> {
        val updated = cameraBookmarksFor(canonicalKey).filterNot { it.id == bookmarkId }
        writeBookmarksFor(canonicalKey, updated)
        return updated
    }

    private fun loadAllBookmarksRoot(): JSONObject {
        val raw = preferences.getString(KEY_CAMERA_BOOKMARKS, null) ?: return JSONObject()
        return runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
    }

    private fun writeBookmarksFor(canonicalKey: String, bookmarks: List<CameraBookmark>) {
        val root = loadAllBookmarksRoot()
        if (bookmarks.isEmpty()) {
            root.remove(canonicalKey)
        } else {
            val arr = JSONArray()
            for (b in bookmarks) {
                arr.put(
                    JSONObject().apply {
                        put("id", b.id)
                        put("label", b.label)
                        put("zoomScale", b.zoomScale.takeIf { it.isFinite() }?.toDouble() ?: 1.0)
                        put("rotationX", b.rotationX.takeIf { it.isFinite() }?.toDouble() ?: 0.0)
                        put("rotationY", b.rotationY.takeIf { it.isFinite() }?.toDouble() ?: 0.0)
                        put("lightBrightness", b.lightBrightness.takeIf { it.isFinite() }?.toDouble() ?: 1.0)
                        put("lightAzimuthDeg", b.lightAzimuthDeg.takeIf { it.isFinite() }?.toDouble() ?: 45.0)
                        put("lightPreset", b.lightPreset.name)
                        put("backgroundMode", b.backgroundMode.name)
                        put("meshMaterial", b.meshMaterial.name)
                        val ex = b.cameraEyeX
                        val ey = b.cameraEyeY
                        val ez = b.cameraEyeZ
                        if (ex != null && ey != null && ez != null && ex.isFinite() && ey.isFinite() && ez.isFinite()) {
                            put("cameraEyeX", ex.toDouble())
                            put("cameraEyeY", ey.toDouble())
                            put("cameraEyeZ", ez.toDouble())
                        }
                    }
                )
            }
            root.put(canonicalKey, arr)
            while (root.length() > MAX_BOOKMARKED_MODELS) {
                val oldestKey = root.keys().next()
                if (oldestKey == canonicalKey) break
                root.remove(oldestKey)
            }
        }
        preferences.edit { putString(KEY_CAMERA_BOOKMARKS, root.toString()) }
    }
}
