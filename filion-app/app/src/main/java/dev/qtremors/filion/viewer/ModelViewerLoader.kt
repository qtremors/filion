package dev.qtremors.filion.viewer

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.core.net.toUri
import io.github.sceneview.loaders.ModelLoader
import io.github.sceneview.model.ModelInstance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.nio.ByteBuffer

class ExternalGltfResourcesException : IllegalStateException(
    "This .gltf file references external .bin or texture files."
)

data class LoadedModelResult(
    val instance: ModelInstance,
    val stats: ModelAssetStats,
    val parsedMesh: ParsedMesh? = null
)

private const val MAX_DIRECT_MODEL_BYTES = 128L * 1024 * 1024
private const val MAX_GLTF_EXTERNAL_TOTAL_BYTES = 64L * 1024 * 1024

internal fun resolveSafeSiblingFile(baseDir: File?, relativePath: String): File? {
    if (baseDir == null || relativePath.isBlank()) return null
    val decoded = runCatching { Uri.decode(relativePath) }.getOrDefault(relativePath).trim()
    if (decoded.isEmpty() || decoded.startsWith("/") || decoded.startsWith("\\") || decoded.contains(':')) {
        return null
    }
    return runCatching {
        val canonBase = baseDir.canonicalFile
        val candidate = File(canonBase, decoded).canonicalFile
        val basePrefix = canonBase.path.let { if (it.endsWith(File.separator)) it else "$it${File.separator}" }
        if (candidate.path.startsWith(basePrefix) && candidate.exists() && candidate.isFile) {
            candidate
        } else {
            null
        }
    }.getOrNull()
}

internal fun readStreamBounded(inputStream: InputStream, maxBytes: Long): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buf = ByteArray(16 * 1024)
    var total = 0L
    while (true) {
        val n = inputStream.read(buf)
        if (n <= 0) break
        total += n
        if (total > maxBytes) {
            throw IllegalArgumentException("File exceeds maximum supported size (${maxBytes / (1024 * 1024)} MB)")
        }
        out.write(buf, 0, n)
    }
    return out.toByteArray()
}

internal fun ByteArray.toDirectByteBuffer(): ByteBuffer {
    return ByteBuffer.allocateDirect(size).apply {
        put(this@toDirectByteBuffer)
        flip()
    }
}

internal fun InputStream.readToDirectByteBuffer(maxBytes: Long = MAX_DIRECT_MODEL_BYTES): ByteBuffer {
    val bytes = readStreamBounded(this, maxBytes)
    require(bytes.isNotEmpty()) { "Model file is empty" }
    return bytes.toDirectByteBuffer()
}

/**
 * Inspects a `.gltf` JSON document and inlines relative sibling `.bin`/image files when [baseDir]
 * is available. Rejects path traversal outside [baseDir] and throws [ExternalGltfResourcesException]
 * if external URIs cannot be resolved.
 */
internal fun prepareGltfDirectBuffer(rawBytes: ByteArray, baseDir: File? = null): ByteBuffer {
    require(rawBytes.isNotEmpty()) { "GLTF file is empty" }
    val jsonText = rawBytes.toString(Charsets.UTF_8).removePrefix("\uFEFF")
    val root = runCatching { JSONObject(jsonText) }.getOrNull() ?: return rawBytes.toDirectByteBuffer()

    var modified = false
    var totalExternalBytes = 0L

    fun resolveUriArray(arrayKey: String, defaultMime: String) {
        val arr = root.optJSONArray(arrayKey) ?: return
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val uriStr = item.optString("uri", "")
            if (uriStr.isEmpty() || uriStr.startsWith("data:", ignoreCase = true)) continue
            if (uriStr.startsWith("http://", ignoreCase = true) || uriStr.startsWith("https://", ignoreCase = true)) {
                throw ExternalGltfResourcesException()
            }
            val sibling = resolveSafeSiblingFile(baseDir, uriStr)
            if (sibling != null && sibling.length() <= 32L * 1024 * 1024 &&
                totalExternalBytes + sibling.length() <= MAX_GLTF_EXTERNAL_TOTAL_BYTES
            ) {
                val data = sibling.readBytes()
                totalExternalBytes += data.size
                val mime = item.optString("mimeType").ifBlank { guessMimeForGltfAsset(uriStr, defaultMime) }
                val encoded = Base64.encodeToString(data, Base64.NO_WRAP)
                item.put("uri", "data:$mime;base64,$encoded")
                modified = true
            } else {
                throw ExternalGltfResourcesException()
            }
        }
    }

    resolveUriArray("buffers", "application/octet-stream")
    resolveUriArray("images", "image/png")

    val finalBytes = if (modified) root.toString().toByteArray(Charsets.UTF_8) else rawBytes
    return finalBytes.toDirectByteBuffer()
}

private fun guessMimeForGltfAsset(uri: String, fallback: String): String = when {
    uri.endsWith(".png", ignoreCase = true) -> "image/png"
    uri.endsWith(".jpg", ignoreCase = true) || uri.endsWith(".jpeg", ignoreCase = true) -> "image/jpeg"
    uri.endsWith(".webp", ignoreCase = true) -> "image/webp"
    else -> fallback
}

suspend fun loadAnyModelInstance(
    context: Context,
    modelLoader: ModelLoader,
    reference: String,
    displayName: String,
    mimeType: String? = null,
    material: MeshMaterialPreset = MeshMaterialPreset.Slate
): LoadedModelResult {
    val format = detectModelFormat(displayName, mimeType) ?: ModelFormat.GLB
    return when (format) {
        ModelFormat.GLB -> {
            val instance = loadSceneViewModelInstance(context, modelLoader, reference)
            LoadedModelResult(
                instance = instance,
                stats = extractGlbAssetStats(instance, formatBadge = "GLB"),
                parsedMesh = null
            )
        }
        ModelFormat.GLTF -> {
            val instance = loadGltfModelInstance(context, modelLoader, reference)
            LoadedModelResult(
                instance = instance,
                stats = extractGlbAssetStats(instance, formatBadge = "GLTF"),
                parsedMesh = null
            )
        }
        ModelFormat.STL -> {
            val (instance, parsed) = loadStlModelInstance(context, modelLoader, reference, material)
            LoadedModelResult(
                instance = instance,
                stats = extractMeshAssetStats(parsed),
                parsedMesh = parsed
            )
        }
        ModelFormat.OBJ, ModelFormat.PLY, ModelFormat.THREE_MF, ModelFormat.OFF -> {
            val objBaseDir = resolveLocalParentDir(reference)
            val parsed = withContext(Dispatchers.IO) {
                openReferenceStream(context, reference).use { stream ->
                    when (format) {
                        ModelFormat.OBJ -> parseObjStream(stream, targetUnits = 1.0f, baseDir = objBaseDir)
                        ModelFormat.PLY -> parsePlyStream(stream, targetUnits = 1.0f)
                        ModelFormat.THREE_MF -> parseThreeMfStream(stream, targetUnits = 1.0f)
                        ModelFormat.OFF -> parseOffStream(stream, targetUnits = 1.0f)
                    }
                }
            }
            val glbBuffer = withContext(Dispatchers.Default) {
                buildGlbBufferFromMesh(parsed, material)
            }
            val instance = withContext(Dispatchers.Main) {
                modelLoader.createModelInstance(glbBuffer)
            }
            LoadedModelResult(
                instance = instance,
                stats = extractMeshAssetStats(parsed),
                parsedMesh = parsed
            )
        }
    }
}

private fun resolveLocalParentDir(reference: String): File? {
    val uri = runCatching { reference.toUri() }.getOrNull()
    return when (uri?.scheme) {
        "file" -> File(uri.path ?: reference).parentFile
        null, "" -> File(reference).parentFile
        else -> null
    }
}

private fun openReferenceStream(context: Context, reference: String): InputStream {
    val uri = runCatching { reference.toUri() }.getOrNull()
    return when (uri?.scheme) {
        "content", "android.resource" -> {
            context.contentResolver.openInputStream(uri)
                ?: error("Unable to open stream for URI: $reference")
        }
        "file" -> FileInputStream(File(uri.path ?: reference))
        else -> FileInputStream(File(reference))
    }
}

private suspend fun loadGltfModelInstance(
    context: Context,
    modelLoader: ModelLoader,
    reference: String
): ModelInstance {
    val uri = runCatching { reference.toUri() }.getOrNull()
    val directBuffer = withContext(Dispatchers.IO) {
        when (uri?.scheme) {
            "content", "android.resource" -> {
                val bytes = context.contentResolver.openInputStream(uri)?.use {
                    readStreamBounded(it, MAX_DIRECT_MODEL_BYTES)
                } ?: error("Unable to open GLTF URI: $reference")
                prepareGltfDirectBuffer(bytes, baseDir = null)
            }
            "file" -> {
                val file = File(uri.path ?: reference)
                val bytes = file.inputStream().use { readStreamBounded(it, MAX_DIRECT_MODEL_BYTES) }
                prepareGltfDirectBuffer(bytes, baseDir = file.parentFile)
            }
            else -> {
                val file = File(reference)
                val bytes = file.inputStream().use { readStreamBounded(it, MAX_DIRECT_MODEL_BYTES) }
                prepareGltfDirectBuffer(bytes, baseDir = file.parentFile)
            }
        }
    }
    return withContext(Dispatchers.Main) {
        modelLoader.createModelInstance(directBuffer)
    }
}

suspend fun loadSceneViewModelInstance(
    context: Context,
    modelLoader: ModelLoader,
    reference: String
): ModelInstance {
    val uri = runCatching { reference.toUri() }.getOrNull()
    if (uri != null && (uri.scheme == "content" || uri.scheme == "android.resource")) {
        val directBuffer = withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(uri)?.use { it.readToDirectByteBuffer() }
        } ?: error("Unable to open input stream for URI: $reference")
        return withContext(Dispatchers.Main) {
            modelLoader.createModelInstance(directBuffer)
        }
    }

    if (uri?.scheme == "file") {
        val filePath = uri.path ?: reference
        val file = File(filePath)
        if (file.exists()) {
            val directBuffer = withContext(Dispatchers.IO) {
                file.inputStream().use { it.readToDirectByteBuffer() }
            }
            return withContext(Dispatchers.Main) {
                modelLoader.createModelInstance(directBuffer)
            }
        }
    }

    val modelInstance = when (uri?.scheme) {
        "http", "https" ->
            modelLoader.loadModelInstance(reference)
        null, "" -> {
            val file = File(reference)
            if (file.isAbsolute || file.exists()) {
                val directBuffer = withContext(Dispatchers.IO) {
                    file.inputStream().use { it.readToDirectByteBuffer() }
                }
                withContext(Dispatchers.Main) {
                    modelLoader.createModelInstance(directBuffer)
                }
            } else {
                modelLoader.loadModelInstance(reference)
            }
        }
        else -> modelLoader.loadModelInstance(reference)
    }
    return modelInstance ?: error("Unable to load GLB file")
}
