package dev.qtremors.filion.viewer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.qtremors.filion.ui.IconBadge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

/**
 * In-memory and disk cache for real 3D model render thumbnails captured from Filament's TextureView.
 */
object ModelThumbnailCache {
    private const val CACHE_DIR_NAME = "model_thumbnails"
    private const val THUMB_SIZE_PX = 256

    private val memoryCache = object : LruCache<String, Bitmap>(48) {}

    /** Increments whenever a new thumbnail is persisted so Compose views refresh automatically. */
    var revision by mutableIntStateOf(0)
        private set

    fun keyHash(canonicalKey: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(canonicalKey.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(32)
    }

    private fun cacheFile(context: Context, canonicalKey: String): File {
        val dir = File(context.cacheDir, CACHE_DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "${keyHash(canonicalKey)}.png")
    }

    fun getFromMemory(canonicalKey: String): Bitmap? = memoryCache.get(canonicalKey)

    fun cacheSizeBytes(context: Context): Long {
        val dir = File(context.cacheDir, CACHE_DIR_NAME)
        if (!dir.exists()) return 0L
        return dir.listFiles()?.sumOf { if (it.isFile) it.length() else 0L } ?: 0L
    }

    suspend fun clear(context: Context) = withContext(Dispatchers.IO) {
        memoryCache.evictAll()
        val dir = File(context.cacheDir, CACHE_DIR_NAME)
        if (dir.exists()) {
            dir.listFiles()?.forEach { file ->
                runCatching { file.delete() }
            }
        }
        Handler(Looper.getMainLooper()).post {
            revision += 1
        }
    }

    suspend fun load(context: Context, canonicalKey: String): Bitmap? {
        memoryCache.get(canonicalKey)?.let { return it }
        return withContext(Dispatchers.IO) {
            val file = cacheFile(context, canonicalKey)
            if (!file.exists()) return@withContext null
            runCatching {
                BitmapFactory.decodeFile(file.absolutePath)?.also { bmp ->
                    memoryCache.put(canonicalKey, bmp)
                }
            }.getOrNull()
        }
    }

    suspend fun saveFromTextureBitmap(
        context: Context,
        canonicalKey: String,
        source: Bitmap
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val squared = cropCenterSquare(source, THUMB_SIZE_PX)
            val file = cacheFile(context, canonicalKey)
            FileOutputStream(file).use { out ->
                squared.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            memoryCache.put(canonicalKey, squared)
            Handler(Looper.getMainLooper()).post {
                revision += 1
            }
            true
        }.getOrDefault(false)
    }

    internal fun cropCenterSquare(source: Bitmap, targetSize: Int): Bitmap {
        val minDim = minOf(source.width, source.height).coerceAtLeast(1)
        val x = ((source.width - minDim) / 2).coerceAtLeast(0)
        val y = ((source.height - minDim) / 2).coerceAtLeast(0)
        val square = Bitmap.createBitmap(source, x, y, minDim, minDim)
        return if (minDim == targetSize) {
            square
        } else {
            val scaled = Bitmap.createScaledBitmap(square, targetSize, targetSize, true)
            if (scaled !== square) square.recycle()
            scaled
        }
    }
}

/**
 * Recursively locates the Filament [TextureView] inside a view hierarchy for thumbnail & render capture.
 */
internal fun findTextureView(view: View): TextureView? {
    if (view is TextureView && view.isAvailable && view.width > 0 && view.height > 0) {
        return view
    }
    if (view is ViewGroup) {
        for (i in 0 until view.childCount) {
            val found = findTextureView(view.getChildAt(i))
            if (found != null) return found
        }
    }
    return null
}

/**
 * Displays a cached 3D render thumbnail when available, falling back smoothly to a circular [IconBadge].
 */
@Composable
fun ModelThumbnail(
    canonicalKey: String,
    displayName: String,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    iconSize: Dp = 22.dp,
    highlighted: Boolean = false
) {
    val context = LocalContext.current
    val cacheRevision = ModelThumbnailCache.revision
    var bitmap by remember(canonicalKey, cacheRevision) {
        mutableStateOf(ModelThumbnailCache.getFromMemory(canonicalKey))
    }

    LaunchedEffect(canonicalKey, cacheRevision) {
        if (bitmap == null) {
            bitmap = ModelThumbnailCache.load(context, canonicalKey)
        }
    }

    val loaded = bitmap
    if (loaded != null) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
            modifier = modifier.size(size)
        ) {
            Image(
                bitmap = loaded.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    } else if (highlighted) {
        Surface(
            shape = androidx.compose.foundation.shape.CircleShape,
            color = MaterialTheme.colorScheme.primary,
            modifier = modifier.size(size)
        ) {
            Box(contentAlignment = Alignment.Center) {
                androidx.compose.material3.Icon(
                    imageVector = Icons.Default.ViewInAr,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    } else {
        IconBadge(
            icon = Icons.Default.ViewInAr,
            key = displayName,
            size = size,
            iconSize = iconSize,
            modifier = modifier
        )
    }
}
