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
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * In-memory and disk cache for real 3D model render thumbnails captured from Filament's TextureView.
 */
object ModelThumbnailCache {
    private const val CACHE_DIR_NAME = "model_thumbnails"
    private const val THUMB_SIZE_PX = 256
    private const val MAX_DISK_FILES = 200
    private const val MAX_DISK_BYTES = 25L * 1024 * 1024

    private val memoryCache = object : LruCache<String, Bitmap>(48) {}
    private val missingKeys = ConcurrentHashMap.newKeySet<String>()
    private val ioMutex = Mutex()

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

    fun isKnownMissing(canonicalKey: String): Boolean = canonicalKey in missingKeys

    fun hasThumbnail(context: Context, canonicalKey: String): Boolean {
        if (memoryCache.get(canonicalKey) != null) return true
        if (canonicalKey in missingKeys) return false
        val file = File(File(context.cacheDir, CACHE_DIR_NAME), "${keyHash(canonicalKey)}.png")
        val exists = file.exists() && file.length() > 0L
        if (!exists) missingKeys.add(canonicalKey)
        return exists
    }

    fun cacheSizeBytes(context: Context): Long {
        val dir = File(context.cacheDir, CACHE_DIR_NAME)
        if (!dir.exists()) return 0L
        return dir.listFiles()?.sumOf { if (it.isFile) it.length() else 0L } ?: 0L
    }

    suspend fun clear(context: Context) = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            memoryCache.evictAll()
            missingKeys.clear()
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
    }

    suspend fun load(context: Context, canonicalKey: String): Bitmap? {
        memoryCache.get(canonicalKey)?.let { return it }
        if (canonicalKey in missingKeys) return null
        return withContext(Dispatchers.IO) {
            val file = cacheFile(context, canonicalKey)
            if (!file.exists()) {
                missingKeys.add(canonicalKey)
                return@withContext null
            }
            runCatching {
                BitmapFactory.decodeFile(file.absolutePath)?.also { bmp ->
                    if (hasVisibleModelPixels(bmp)) {
                        missingKeys.remove(canonicalKey)
                        memoryCache.put(canonicalKey, bmp)
                    } else {
                        bmp.recycle()
                        file.delete()
                        missingKeys.add(canonicalKey)
                        return@runCatching null
                    }
                }
            }.getOrNull()
        }
    }

    /**
     * Checks a 16x16 sampled grid to reject blank/all-transparent captures before caching.
     */
    internal fun hasVisibleModelPixels(bitmap: Bitmap): Boolean {
        if (bitmap.width <= 0 || bitmap.height <= 0) return false
        val stepX = (bitmap.width / 16).coerceAtLeast(1)
        val stepY = (bitmap.height / 16).coerceAtLeast(1)
        var opaqueCount = 0
        var minLum = 255
        var maxLum = 0
        var y = stepY / 2
        while (y < bitmap.height) {
            var x = stepX / 2
            while (x < bitmap.width) {
                val px = bitmap.getPixel(x, y)
                val alpha = (px ushr 24) and 0xFF
                if (alpha > 16) {
                    opaqueCount++
                    val r = (px ushr 16) and 0xFF
                    val g = (px ushr 8) and 0xFF
                    val b = px and 0xFF
                    val lum = (r * 30 + g * 59 + b * 11) / 100
                    if (lum < minLum) minLum = lum
                    if (lum > maxLum) maxLum = lum
                }
                x += stepX
            }
            y += stepY
        }
        // Must have non-transparent pixels AND either partial silhouette or visible luminance contrast
        return opaqueCount >= 4 && (opaqueCount < 240 || (maxLum - minLum) >= 8)
    }

    suspend fun saveFromTextureBitmap(
        context: Context,
        canonicalKey: String,
        source: Bitmap,
        backdropColorArgb: Int? = null
    ): Boolean = withContext(Dispatchers.IO) {
        if (!hasVisibleModelPixels(source)) return@withContext false
        ioMutex.withLock {
            runCatching {
                val squared = cropCenterSquare(source, THUMB_SIZE_PX, backdropColorArgb)
                val file = cacheFile(context, canonicalKey)
                val tmp = File(file.parentFile, "${file.name}.tmp")
                FileOutputStream(tmp).use { out ->
                    squared.compress(Bitmap.CompressFormat.PNG, 95, out)
                }
                if (!tmp.renameTo(file)) {
                    tmp.copyTo(file, overwrite = true)
                    tmp.delete()
                }
                pruneDiskCacheLocked(file.parentFile)
                missingKeys.remove(canonicalKey)
                memoryCache.put(canonicalKey, squared)
                Handler(Looper.getMainLooper()).post {
                    revision += 1
                }
                true
            }.getOrDefault(false)
        }
    }

    private fun pruneDiskCacheLocked(dir: File?) {
        if (dir == null || !dir.exists()) return
        val files = dir.listFiles()?.filter { it.isFile && it.name.endsWith(".png") } ?: return
        var totalBytes = files.sumOf { it.length() }
        if (files.size <= MAX_DISK_FILES && totalBytes <= MAX_DISK_BYTES) return
        val sortedOldest = files.sortedBy { it.lastModified() }
        var remainingCount = files.size
        for (f in sortedOldest) {
            if (remainingCount <= MAX_DISK_FILES && totalBytes <= MAX_DISK_BYTES) break
            val len = f.length()
            if (f.delete()) {
                totalBytes -= len
                remainingCount--
            }
        }
    }

    /**
     * Always allocates a fresh [targetSize] x [targetSize] ARGB_8888 bitmap (never returns [source])
     * so callers can safely recycle [source], optionally compositing over [backdropColorArgb].
     */
    internal fun cropCenterSquare(
        source: Bitmap,
        targetSize: Int,
        backdropColorArgb: Int? = null
    ): Bitmap {
        val safeTarget = targetSize.coerceAtLeast(1)
        val minDim = minOf(source.width, source.height).coerceAtLeast(1)
        val x = ((source.width - minDim) / 2).coerceAtLeast(0)
        val y = ((source.height - minDim) / 2).coerceAtLeast(0)
        val out = Bitmap.createBitmap(safeTarget, safeTarget, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(out)
        if (backdropColorArgb != null) {
            canvas.drawColor(backdropColorArgb)
        }
        val srcRect = android.graphics.Rect(x, y, x + minDim, y + minDim)
        val dstRect = android.graphics.Rect(0, 0, safeTarget, safeTarget)
        val paint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG or android.graphics.Paint.ANTI_ALIAS_FLAG)
        canvas.drawBitmap(source, srcRect, dstRect, paint)
        return out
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

    if (bitmap == null && !ModelThumbnailCache.isKnownMissing(canonicalKey)) {
        LaunchedEffect(canonicalKey, cacheRevision) {
            bitmap = ModelThumbnailCache.load(context, canonicalKey)
        }
    }

    val loaded = bitmap
    if (loaded != null) {
        val imageBitmap = remember(loaded) { loaded.asImageBitmap() }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(
                width = if (highlighted) 2.dp else 1.dp,
                color = if (highlighted) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                }
            ),
            modifier = modifier.size(size)
        ) {
            Image(
                bitmap = imageBitmap,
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
