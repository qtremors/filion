package dev.qtremors.filion.canvas.drawing

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import dev.qtremors.filion.R
import dev.qtremors.filion.canvas.model.CanvasBackgroundMode
import dev.qtremors.filion.canvas.model.CanvasStroke
import dev.qtremors.filion.canvas.model.CanvasTextItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Handles bitmap rendering, MediaStore storage, and FileProvider sharing for canvas exports.
 */
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.Color
import dev.qtremors.filion.canvas.model.CanvasUnderlayImage

object CanvasExportHelper {

    suspend fun renderToBitmap(
        strokes: List<CanvasStroke>,
        textItems: List<CanvasTextItem>,
        backgroundMode: CanvasBackgroundMode,
        width: Int,
        height: Int,
        isDarkTheme: Boolean,
        cropRect: Rect? = null,
        customBackgroundColor: Color? = null,
        isTransparent: Boolean = false,
        underlayImage: CanvasUnderlayImage? = null
    ): Bitmap = withContext(Dispatchers.Default) {
        val safeWidth = width.coerceAtLeast(100)
        val safeHeight = height.coerceAtLeast(100)

        val fullBitmap = Bitmap.createBitmap(safeWidth, safeHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(fullBitmap)

        CanvasBackgroundRenderer.renderBackgroundToAndroidCanvas(
            canvas = canvas,
            backgroundMode = backgroundMode,
            width = safeWidth,
            height = safeHeight,
            isDarkTheme = isDarkTheme,
            customBackgroundColor = customBackgroundColor?.toArgb(),
            isTransparent = isTransparent
        )

        // Draw underlay image at its world position to align 1:1 with committed strokes
        underlayImage?.let { underlay ->
            val bmp = underlay.bitmap
            if (!bmp.isRecycled) {
                val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG).apply {
                    alpha = (underlay.alpha * 255).toInt().coerceIn(0, 255)
                }
                canvas.drawBitmap(bmp, underlay.position.x, underlay.position.y, paint)
            }
        }

        CanvasStrokeRenderer.renderStrokesToAndroidCanvas(
            canvas = canvas,
            strokes = strokes,
            textItems = textItems
        )

        if (cropRect != null) {
            val validLeft = cropRect.left.coerceIn(0, safeWidth - 1)
            val validTop = cropRect.top.coerceIn(0, safeHeight - 1)
            val validWidth = cropRect.width().coerceIn(1, safeWidth - validLeft)
            val validHeight = cropRect.height().coerceIn(1, safeHeight - validTop)

            val cropped = Bitmap.createBitmap(fullBitmap, validLeft, validTop, validWidth, validHeight)
            if (cropped != fullBitmap) {
                fullBitmap.recycle()
            }
            cropped
        } else {
            fullBitmap
        }
    }

    suspend fun saveToGallery(
        context: Context,
        bitmap: Bitmap,
        baseName: String = "Canvas"
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val filename = "${baseName}_$timestamp.png"

            val contentValues = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_PICTURES}/Filion"
                )
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }

            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                ?: throw IllegalStateException("Could not create MediaStore entry")

            try {
                resolver.openOutputStream(uri)?.use { outputStream ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)) {
                        throw IllegalStateException("Failed to compress bitmap")
                    }
                } ?: throw IllegalStateException("Could not open output stream")

                contentValues.clear()
                contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, contentValues, null, null)
            } catch (e: Throwable) {
                runCatching { resolver.delete(uri, null, null) }
                throw e
            }

            uri
        }
    }

    suspend fun shareBitmap(
        context: Context,
        bitmap: Bitmap,
        baseName: String = "Canvas"
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val exportDir = File(context.cacheDir, "canvas_exports")
            if (!exportDir.exists()) {
                exportDir.mkdirs()
            } else {
                // Prune older share cache files so cacheDir does not grow unboundedly
                val existing = exportDir.listFiles()?.filter { it.isFile }?.sortedByDescending { it.lastModified() }.orEmpty()
                existing.drop(5).forEach { old -> runCatching { old.delete() } }
            }
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val file = File(exportDir, "${baseName}_$timestamp.png")

            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }

            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                clipData = ClipData.newUri(context.contentResolver, file.name, contentUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            val chooser = Intent.createChooser(shareIntent, context.getString(R.string.share)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    /**
     * Computes single-page A4 print dimensions in points (fitting within 842 x 595 pt landscape
     * or 595 x 842 pt portrait without upscaling small bitmaps).
     */
    internal fun computePdfPageSize(bitmapWidth: Int, bitmapHeight: Int): Pair<Int, Int> {
        val bmpW = bitmapWidth.coerceAtLeast(1).toFloat()
        val bmpH = bitmapHeight.coerceAtLeast(1).toFloat()
        val maxPageW = if (bmpW >= bmpH) 842f else 595f
        val maxPageH = if (bmpW >= bmpH) 595f else 842f
        val scale = minOf(maxPageW / bmpW, maxPageH / bmpH, 1f)
        val pageW = (bmpW * scale).toInt().coerceAtLeast(1)
        val pageH = (bmpH * scale).toInt().coerceAtLeast(1)
        return pageW to pageH
    }

    /**
     * Writes a rendered canvas [bitmap] into a single-page PDF document scaled to standard
     * print page dimensions (fitting within A4 595 x 842 pt portrait or 842 x 595 pt landscape).
     */
    fun writeBitmapToPdfStream(bitmap: Bitmap, outputStream: java.io.OutputStream) {
        val document = PdfDocument()
        try {
            val (pageW, pageH) = computePdfPageSize(bitmap.width, bitmap.height)
            val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, 1).create()
            val page = document.startPage(pageInfo)
            val dst = android.graphics.RectF(0f, 0f, pageW.toFloat(), pageH.toFloat())
            val paint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG or android.graphics.Paint.ANTI_ALIAS_FLAG)
            page.canvas.drawBitmap(bitmap, null, dst, paint)
            document.finishPage(page)
            document.writeTo(outputStream)
        } finally {
            document.close()
        }
    }

    /**
     * Exports a rendered canvas [bitmap] into a single-page vector-scaled PDF document at [outputUri].
     */
    suspend fun exportBitmapToPdf(
        context: Context,
        bitmap: Bitmap,
        outputUri: Uri
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(outputUri)?.use { out ->
                writeBitmapToPdfStream(bitmap, out)
            } ?: throw IllegalStateException("Could not open PDF output stream")
        }
    }
}
