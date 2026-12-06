package dev.qtremors.filion.canvas.persistence

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.Color
import dev.qtremors.filion.canvas.drawing.CanvasProjectHelper
import dev.qtremors.filion.canvas.drawing.CanvasProjectSnapshot
import dev.qtremors.filion.canvas.model.CanvasBackgroundMode
import dev.qtremors.filion.canvas.model.CanvasStroke
import dev.qtremors.filion.canvas.model.CanvasTextItem
import dev.qtremors.filion.canvas.model.CanvasUnderlayImage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Handles automatic debounced persistence of canvas drawings to app-private storage.
 */
object CanvasPersistence {

    private const val SNAPSHOT_FILE_NAME = "canvas_snapshot_v1.json"
    private const val UNDERLAY_FILE_NAME = "canvas_underlay.png"

    private var debounceJob: Job? = null

    fun saveDebounced(
        context: Context,
        scope: CoroutineScope,
        strokes: List<CanvasStroke>,
        textItems: List<CanvasTextItem>,
        backgroundMode: CanvasBackgroundMode,
        customBackgroundColor: Color?,
        isToneInverted: Boolean,
        underlayImage: CanvasUnderlayImage?,
        delayMs: Long = 500L
    ) {
        debounceJob?.cancel()
        debounceJob = scope.launch(Dispatchers.IO) {
            delay(delayMs)
            saveSync(
                context = context,
                strokes = strokes,
                textItems = textItems,
                backgroundMode = backgroundMode,
                customBackgroundColor = customBackgroundColor,
                isToneInverted = isToneInverted,
                underlayImage = underlayImage
            )
        }
    }

    suspend fun save(
        context: Context,
        strokes: List<CanvasStroke>,
        textItems: List<CanvasTextItem>,
        backgroundMode: CanvasBackgroundMode,
        customBackgroundColor: Color?,
        isToneInverted: Boolean,
        underlayImage: CanvasUnderlayImage?
    ) = withContext(Dispatchers.IO) {
        saveSync(
            context,
            strokes,
            textItems,
            backgroundMode,
            customBackgroundColor,
            isToneInverted,
            underlayImage
        )
    }

    private fun saveSync(
        context: Context,
        strokes: List<CanvasStroke>,
        textItems: List<CanvasTextItem>,
        backgroundMode: CanvasBackgroundMode,
        customBackgroundColor: Color?,
        isToneInverted: Boolean,
        underlayImage: CanvasUnderlayImage?
    ) {
        runCatching {
            val json = CanvasProjectHelper.serializeToJson(
                strokes = strokes,
                textItems = textItems,
                backgroundMode = backgroundMode,
                customBackgroundColor = customBackgroundColor,
                isToneInverted = isToneInverted,
                hasUnderlay = underlayImage != null
            )

            val jsonFile = File(context.filesDir, SNAPSHOT_FILE_NAME)
            jsonFile.writeText(json, Charsets.UTF_8)

            val underlayFile = File(context.filesDir, UNDERLAY_FILE_NAME)
            if (underlayImage != null) {
                FileOutputStream(underlayFile).use { out ->
                    underlayImage.bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
            } else if (underlayFile.exists()) {
                underlayFile.delete()
            }
        }
    }

    suspend fun load(context: Context): CanvasProjectSnapshot? = withContext(Dispatchers.IO) {
        runCatching {
            val jsonFile = File(context.filesDir, SNAPSHOT_FILE_NAME)
            if (!jsonFile.exists()) return@withContext null

            val json = jsonFile.readText(Charsets.UTF_8)
            val underlayFile = File(context.filesDir, UNDERLAY_FILE_NAME)
            val underlayBitmap = if (underlayFile.exists()) {
                BitmapFactory.decodeFile(underlayFile.absolutePath)
            } else null

            CanvasProjectHelper.deserializeFromJson(json, underlayBitmap)
        }.getOrNull()
    }

    suspend fun clear(context: Context) = withContext(Dispatchers.IO) {
        debounceJob?.cancel()
        runCatching {
            val jsonFile = File(context.filesDir, SNAPSHOT_FILE_NAME)
            if (jsonFile.exists()) jsonFile.delete()
            val underlayFile = File(context.filesDir, UNDERLAY_FILE_NAME)
            if (underlayFile.exists()) underlayFile.delete()
        }
    }
}
