package dev.qtremors.filion.canvas.persistence

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import dev.qtremors.filion.R
import dev.qtremors.filion.canvas.drawing.CanvasBackgroundRenderer
import dev.qtremors.filion.canvas.drawing.CanvasProjectHelper
import dev.qtremors.filion.canvas.drawing.CanvasProjectSnapshot
import dev.qtremors.filion.canvas.drawing.CanvasStrokeRenderer
import dev.qtremors.filion.canvas.model.CanvasBackgroundMode
import dev.qtremors.filion.canvas.model.CanvasStroke
import dev.qtremors.filion.canvas.model.CanvasTextItem
import dev.qtremors.filion.canvas.model.CanvasUnderlayImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

@Immutable
data class SketchProjectSummary(
    val id: String,
    val title: String,
    val updatedAtMs: Long,
    val strokeCount: Int,
    val thumbnailPath: String? = null
)

/**
 * Multi-page local sketchbook storage backed by app-private storage (`filesDir/canvas_projects`).
 * All disk mutations are serialized by [storeMutex] and written atomically via temp-file swap.
 */
object CanvasSketchbookStore {

    private const val PROJECTS_DIR = "canvas_projects"
    private const val INDEX_FILE = "index.json"
    private const val SNAPSHOT_NAME = "snapshot.json"
    private const val UNDERLAY_NAME = "underlay.png"
    private const val THUMB_NAME = "thumb.png"
    private const val THUMB_WIDTH = 240
    private const val THUMB_HEIGHT = 320
    private const val THUMB_SOURCE_WIDTH = 960f
    private const val THUMB_SOURCE_HEIGHT = 1280f

    private val storeMutex = Mutex()
    private val lastSavedUnderlayIds = ConcurrentHashMap<String, Int>()

    private fun rootDir(context: Context): File {
        val dir = File(context.filesDir, PROJECTS_DIR)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun projectDir(context: Context, id: String): File {
        val dir = File(rootDir(context), id)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun indexFile(context: Context): File = File(rootDir(context), INDEX_FILE)

    private fun writeTextAtomically(target: File, text: String) {
        val tmp = File(target.parentFile, "${target.name}.tmp")
        tmp.writeText(text, Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            tmp.copyTo(target, overwrite = true)
            tmp.delete()
        }
    }

    private fun writeBitmapAtomically(target: File, bitmap: Bitmap, quality: Int) {
        val tmp = File(target.parentFile, "${target.name}.tmp")
        FileOutputStream(tmp).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, quality, out)
        }
        if (!tmp.renameTo(target)) {
            tmp.copyTo(target, overwrite = true)
            tmp.delete()
        }
    }

    suspend fun listProjects(context: Context): List<SketchProjectSummary> = withContext(Dispatchers.IO) {
        storeMutex.withLock {
            readIndexSync(context).sortedByDescending { it.updatedAtMs }
        }
    }

    private fun readIndexSync(context: Context): MutableList<SketchProjectSummary> {
        val file = indexFile(context)
        if (file.exists()) {
            val parsed = runCatching {
                val arr = JSONArray(file.readText(Charsets.UTF_8))
                val out = mutableListOf<SketchProjectSummary>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    if (id.isBlank()) continue
                    val thumbFile = File(File(rootDir(context), id), THUMB_NAME)
                    out.add(
                        SketchProjectSummary(
                            id = id,
                            title = obj.optString("title").ifBlank {
                                context.getString(R.string.canvas_sketch_default_name, i + 1)
                            },
                            updatedAtMs = obj.optLong("updatedAtMs", System.currentTimeMillis()),
                            strokeCount = obj.optInt("strokeCount", 0),
                            thumbnailPath = if (thumbFile.exists()) thumbFile.absolutePath else null
                        )
                    )
                }
                out
            }.getOrNull()
            if (parsed != null) return parsed
        }

        // Recover existing project directories if index.json is missing or corrupted
        val dirs = rootDir(context).listFiles()?.filter { it.isDirectory && File(it, SNAPSHOT_NAME).exists() }
            ?: return mutableListOf()
        return dirs.mapIndexed { idx, dir ->
            val snap = File(dir, SNAPSHOT_NAME)
            val thumb = File(dir, THUMB_NAME)
            SketchProjectSummary(
                id = dir.name,
                title = context.getString(R.string.canvas_sketch_default_name, idx + 1),
                updatedAtMs = snap.lastModified().takeIf { it > 0L } ?: System.currentTimeMillis(),
                strokeCount = 0,
                thumbnailPath = if (thumb.exists()) thumb.absolutePath else null
            )
        }.toMutableList()
    }

    private fun writeIndexSync(context: Context, list: List<SketchProjectSummary>) {
        val arr = JSONArray()
        for (item in list) {
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("updatedAtMs", item.updatedAtMs)
                    put("strokeCount", item.strokeCount)
                }
            )
        }
        writeTextAtomically(indexFile(context), arr.toString())
    }

    fun newProjectId(): String = "sk_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    private fun renderPreviewThumbnail(
        strokes: List<CanvasStroke>,
        textItems: List<CanvasTextItem>,
        backgroundMode: CanvasBackgroundMode,
        customBackgroundColor: Color?,
        underlayImage: CanvasUnderlayImage?,
        isDarkTheme: Boolean
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(THUMB_WIDTH, THUMB_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        val scaleX = THUMB_WIDTH / THUMB_SOURCE_WIDTH
        val scaleY = THUMB_HEIGHT / THUMB_SOURCE_HEIGHT
        canvas.save()
        canvas.scale(scaleX, scaleY)
        CanvasBackgroundRenderer.renderBackgroundToAndroidCanvas(
            canvas = canvas,
            width = THUMB_SOURCE_WIDTH.toInt(),
            height = THUMB_SOURCE_HEIGHT.toInt(),
            backgroundMode = backgroundMode,
            isDarkTheme = isDarkTheme,
            customBackgroundColor = customBackgroundColor?.toArgb(),
            isTransparent = false
        )
        if (underlayImage != null && !underlayImage.bitmap.isRecycled) {
            val paint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG).apply {
                alpha = (underlayImage.alpha * 255).toInt().coerceIn(0, 255)
            }
            val destRect = android.graphics.Rect(
                0,
                0,
                THUMB_SOURCE_WIDTH.toInt(),
                THUMB_SOURCE_HEIGHT.toInt()
            )
            canvas.drawBitmap(underlayImage.bitmap, null, destRect, paint)
        }
        CanvasStrokeRenderer.renderStrokesToAndroidCanvas(
            canvas = canvas,
            strokes = strokes,
            textItems = textItems
        )
        canvas.restore()
        return bitmap
    }

    suspend fun saveProject(
        context: Context,
        projectId: String,
        title: String,
        strokes: List<CanvasStroke>,
        textItems: List<CanvasTextItem>,
        backgroundMode: CanvasBackgroundMode,
        customBackgroundColor: Color?,
        isToneInverted: Boolean,
        underlayImage: CanvasUnderlayImage?,
        isDarkTheme: Boolean
    ): SketchProjectSummary = withContext(Dispatchers.IO) {
        storeMutex.withLock {
            val dir = projectDir(context, projectId)
            val json = CanvasProjectHelper.serializeToJson(
                strokes = strokes,
                textItems = textItems,
                backgroundMode = backgroundMode,
                customBackgroundColor = customBackgroundColor,
                isToneInverted = isToneInverted,
                hasUnderlay = underlayImage != null
            )
            writeTextAtomically(File(dir, SNAPSHOT_NAME), json)

            val underlayFile = File(dir, UNDERLAY_NAME)
            if (underlayImage != null && !underlayImage.bitmap.isRecycled) {
                val bmpId = System.identityHashCode(underlayImage.bitmap)
                if (!underlayFile.exists() || lastSavedUnderlayIds[projectId] != bmpId) {
                    writeBitmapAtomically(underlayFile, underlayImage.bitmap, 95)
                    lastSavedUnderlayIds[projectId] = bmpId
                }
            } else {
                lastSavedUnderlayIds.remove(projectId)
                if (underlayFile.exists()) {
                    underlayFile.delete()
                }
            }

            // Render directly at 240x320 (307 KB instead of 4.9 MB) to avoid heap spikes on auto-save
            val thumbFile = File(dir, THUMB_NAME)
            runCatching {
                val thumb = renderPreviewThumbnail(
                    strokes = strokes,
                    textItems = textItems,
                    backgroundMode = backgroundMode,
                    customBackgroundColor = customBackgroundColor,
                    underlayImage = underlayImage,
                    isDarkTheme = isDarkTheme
                )
                try {
                    writeBitmapAtomically(thumbFile, thumb, 90)
                } finally {
                    thumb.recycle()
                }
            }

            val summary = SketchProjectSummary(
                id = projectId,
                title = title.trim().ifBlank { context.getString(R.string.canvas_sketch_default_name, 1) },
                updatedAtMs = System.currentTimeMillis(),
                strokeCount = strokes.size + textItems.size,
                thumbnailPath = if (thumbFile.exists()) thumbFile.absolutePath else null
            )
            val current = readIndexSync(context).filterNot { it.id == projectId }.toMutableList()
            current.add(0, summary)
            writeIndexSync(context, current)
            summary
        }
    }

    suspend fun loadProject(context: Context, projectId: String): CanvasProjectSnapshot? =
        withContext(Dispatchers.IO) {
            storeMutex.withLock {
                runCatching {
                    val dir = File(rootDir(context), projectId)
                    val snapFile = File(dir, SNAPSHOT_NAME)
                    if (!snapFile.exists()) return@withLock null
                    val json = snapFile.readText(Charsets.UTF_8)
                    val underlayFile = File(dir, UNDERLAY_NAME)
                    val underlayBmp = if (underlayFile.exists()) {
                        BitmapFactory.decodeFile(underlayFile.absolutePath)?.also { bmp ->
                            lastSavedUnderlayIds[projectId] = System.identityHashCode(bmp)
                        }
                    } else null
                    CanvasProjectHelper.deserializeFromJson(json, underlayBmp)
                }.getOrNull()
            }
        }

    suspend fun renameProject(context: Context, projectId: String, newTitle: String): List<SketchProjectSummary> =
        withContext(Dispatchers.IO) {
            storeMutex.withLock {
                val trimmed = newTitle.trim()
                val list = readIndexSync(context)
                if (trimmed.isNotEmpty()) {
                    val updated = list.map {
                        if (it.id == projectId) it.copy(title = trimmed, updatedAtMs = System.currentTimeMillis()) else it
                    }
                    writeIndexSync(context, updated)
                    updated.sortedByDescending { it.updatedAtMs }
                } else {
                    list.sortedByDescending { it.updatedAtMs }
                }
            }
        }

    suspend fun duplicateProject(context: Context, projectId: String): SketchProjectSummary? =
        withContext(Dispatchers.IO) {
            storeMutex.withLock {
                val list = readIndexSync(context)
                val source = list.firstOrNull { it.id == projectId } ?: return@withLock null
                val srcDir = File(rootDir(context), projectId)
                val newId = newProjectId()
                val dstDir = projectDir(context, newId)
                listOf(SNAPSHOT_NAME, UNDERLAY_NAME, THUMB_NAME).forEach { name ->
                    val src = File(srcDir, name)
                    if (src.exists()) {
                        src.copyTo(File(dstDir, name), overwrite = true)
                    }
                }
                val thumbFile = File(dstDir, THUMB_NAME)
                val copySummary = SketchProjectSummary(
                    id = newId,
                    title = context.getString(R.string.canvas_sketch_copy_name, source.title),
                    updatedAtMs = System.currentTimeMillis(),
                    strokeCount = source.strokeCount,
                    thumbnailPath = if (thumbFile.exists()) thumbFile.absolutePath else null
                )
                list.add(0, copySummary)
                writeIndexSync(context, list)
                copySummary
            }
        }

    suspend fun deleteProject(context: Context, projectId: String): List<SketchProjectSummary> =
        withContext(Dispatchers.IO) {
            storeMutex.withLock {
                lastSavedUnderlayIds.remove(projectId)
                val updated = readIndexSync(context).filterNot { it.id == projectId }
                writeIndexSync(context, updated)
                File(rootDir(context), projectId).deleteRecursively()
                updated.sortedByDescending { it.updatedAtMs }
            }
        }
}
