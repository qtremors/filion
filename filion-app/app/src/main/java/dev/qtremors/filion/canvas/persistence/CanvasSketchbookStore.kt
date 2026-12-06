package dev.qtremors.filion.canvas.persistence

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import dev.qtremors.filion.R
import dev.qtremors.filion.canvas.drawing.CanvasExportHelper
import dev.qtremors.filion.canvas.drawing.CanvasProjectHelper
import dev.qtremors.filion.canvas.drawing.CanvasProjectSnapshot
import dev.qtremors.filion.canvas.model.CanvasBackgroundMode
import dev.qtremors.filion.canvas.model.CanvasStroke
import dev.qtremors.filion.canvas.model.CanvasTextItem
import dev.qtremors.filion.canvas.model.CanvasUnderlayImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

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
 */
object CanvasSketchbookStore {

    private const val PROJECTS_DIR = "canvas_projects"
    private const val INDEX_FILE = "index.json"
    private const val SNAPSHOT_NAME = "snapshot.json"
    private const val UNDERLAY_NAME = "underlay.png"
    private const val THUMB_NAME = "thumb.png"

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

    suspend fun listProjects(context: Context): List<SketchProjectSummary> = withContext(Dispatchers.IO) {
        readIndexSync(context).sortedByDescending { it.updatedAtMs }
    }

    private fun readIndexSync(context: Context): MutableList<SketchProjectSummary> {
        val file = indexFile(context)
        if (!file.exists()) return mutableListOf()
        return runCatching {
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
                        title = obj.optString("title", "Sketch ${i + 1}"),
                        updatedAtMs = obj.optLong("updatedAtMs", System.currentTimeMillis()),
                        strokeCount = obj.optInt("strokeCount", 0),
                        thumbnailPath = if (thumbFile.exists()) thumbFile.absolutePath else null
                    )
                )
            }
            out
        }.getOrDefault(mutableListOf())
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
        indexFile(context).writeText(arr.toString(), Charsets.UTF_8)
    }

    fun newProjectId(): String = "sk_${System.currentTimeMillis()}_${(100..999).random()}"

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
        val dir = projectDir(context, projectId)
        val json = CanvasProjectHelper.serializeToJson(
            strokes = strokes,
            textItems = textItems,
            backgroundMode = backgroundMode,
            customBackgroundColor = customBackgroundColor,
            isToneInverted = isToneInverted,
            hasUnderlay = underlayImage != null
        )
        File(dir, SNAPSHOT_NAME).writeText(json, Charsets.UTF_8)

        val underlayFile = File(dir, UNDERLAY_NAME)
        if (underlayImage != null) {
            FileOutputStream(underlayFile).use { out ->
                underlayImage.bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
        } else if (underlayFile.exists()) {
            underlayFile.delete()
        }

        // Render full canvas scene and downscale cleanly into a compact preview thumbnail
        val thumbFile = File(dir, THUMB_NAME)
        runCatching {
            val fullPreview = CanvasExportHelper.renderToBitmap(
                strokes = strokes,
                textItems = textItems,
                backgroundMode = backgroundMode,
                width = 960,
                height = 1280,
                isDarkTheme = isDarkTheme,
                customBackgroundColor = customBackgroundColor,
                underlayImage = underlayImage
            )
            val scaled = Bitmap.createScaledBitmap(fullPreview, 240, 320, true)
            if (scaled !== fullPreview) fullPreview.recycle()
            FileOutputStream(thumbFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.PNG, 90, out)
            }
            scaled.recycle()
        }

        val summary = SketchProjectSummary(
            id = projectId,
            title = title.trim().ifBlank { "Sketch" },
            updatedAtMs = System.currentTimeMillis(),
            strokeCount = strokes.size + textItems.size,
            thumbnailPath = if (thumbFile.exists()) thumbFile.absolutePath else null
        )
        val current = readIndexSync(context).filterNot { it.id == projectId }.toMutableList()
        current.add(0, summary)
        writeIndexSync(context, current)
        summary
    }

    suspend fun loadProject(context: Context, projectId: String): CanvasProjectSnapshot? =
        withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(rootDir(context), projectId)
                val snapFile = File(dir, SNAPSHOT_NAME)
                if (!snapFile.exists()) return@withContext null
                val json = snapFile.readText(Charsets.UTF_8)
                val underlayFile = File(dir, UNDERLAY_NAME)
                val underlayBmp = if (underlayFile.exists()) {
                    BitmapFactory.decodeFile(underlayFile.absolutePath)
                } else null
                CanvasProjectHelper.deserializeFromJson(json, underlayBmp)
            }.getOrNull()
        }

    suspend fun renameProject(context: Context, projectId: String, newTitle: String): List<SketchProjectSummary> =
        withContext(Dispatchers.IO) {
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

    suspend fun duplicateProject(context: Context, projectId: String): SketchProjectSummary? =
        withContext(Dispatchers.IO) {
            val list = readIndexSync(context)
            val source = list.firstOrNull { it.id == projectId } ?: return@withContext null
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

    suspend fun deleteProject(context: Context, projectId: String): List<SketchProjectSummary> =
        withContext(Dispatchers.IO) {
            val updated = readIndexSync(context).filterNot { it.id == projectId }
            writeIndexSync(context, updated)
            File(rootDir(context), projectId).deleteRecursively()
            updated.sortedByDescending { it.updatedAtMs }
        }
}
