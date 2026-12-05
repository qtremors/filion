package dev.qtremors.filion.viewer

import android.content.Context
import androidx.core.net.toUri
import io.github.sceneview.loaders.ModelLoader
import io.github.sceneview.model.ModelInstance
import java.io.File
import java.io.InputStream
import java.nio.ByteBuffer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal fun ByteArray.toDirectByteBuffer(): ByteBuffer {
    return ByteBuffer.allocateDirect(size).apply {
        put(this@toDirectByteBuffer)
        flip()
    }
}

internal fun InputStream.readToDirectByteBuffer(): ByteBuffer {
    val bytes = readBytes()
    require(bytes.isNotEmpty()) { "GLB file is empty" }
    return bytes.toDirectByteBuffer()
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
