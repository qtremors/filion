package dev.qtremors.filion.canvas.drawing

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import dev.qtremors.filion.canvas.model.CanvasBackgroundMode
import dev.qtremors.filion.canvas.model.CanvasFontStyle
import dev.qtremors.filion.canvas.model.CanvasShapeType
import dev.qtremors.filion.canvas.model.CanvasStroke
import dev.qtremors.filion.canvas.model.CanvasStylusPoint
import dev.qtremors.filion.canvas.model.CanvasTextItem
import dev.qtremors.filion.canvas.model.CanvasTool
import dev.qtremors.filion.canvas.model.CanvasUnderlayImage
import dev.qtremors.filion.canvas.model.PenStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Result data holder representing an imported canvas project.
 */
data class CanvasProjectSnapshot(
    val strokes: List<CanvasStroke>,
    val textItems: List<CanvasTextItem>,
    val backgroundMode: CanvasBackgroundMode,
    val customBackgroundColor: Color?,
    val isToneInverted: Boolean,
    val underlayImage: CanvasUnderlayImage?
)

/**
 * Handles ZIP-based export and import of Filion Canvas project files (.filioncanvas).
 */
object CanvasProjectHelper {

    private const val METADATA_ENTRY = "metadata.json"
    private const val UNDERLAY_ENTRY = "underlay.png"

    suspend fun exportProject(
        context: Context,
        outputUri: Uri,
        strokes: List<CanvasStroke>,
        textItems: List<CanvasTextItem>,
        backgroundMode: CanvasBackgroundMode,
        customBackgroundColor: Color?,
        isToneInverted: Boolean,
        underlayImage: CanvasUnderlayImage?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val json = serializeToJson(
                strokes = strokes,
                textItems = textItems,
                backgroundMode = backgroundMode,
                customBackgroundColor = customBackgroundColor,
                isToneInverted = isToneInverted,
                hasUnderlay = underlayImage != null,
                underlayImage = underlayImage
            )

            context.contentResolver.openOutputStream(outputUri)?.use { outputStream ->
                writeZipToStream(outputStream, json, underlayImage?.bitmap)
            } ?: throw IllegalStateException("Unable to open output stream for export")
        }
    }

    suspend fun importProject(
        context: Context,
        inputUri: Uri
    ): Result<CanvasProjectSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openInputStream(inputUri)?.use { inputStream ->
                readZipFromStream(inputStream)
            } ?: throw IllegalStateException("Unable to open input stream for import")
        }
    }

    fun writeZipToStream(
        outputStream: OutputStream,
        jsonString: String,
        underlayBitmap: Bitmap?
    ) {
        ZipOutputStream(outputStream).use { zos ->
            // Write metadata JSON
            zos.putNextEntry(ZipEntry(METADATA_ENTRY))
            zos.write(jsonString.toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            // Write underlay bitmap if present
            if (underlayBitmap != null) {
                zos.putNextEntry(ZipEntry(UNDERLAY_ENTRY))
                underlayBitmap.compress(Bitmap.CompressFormat.PNG, 100, zos)
                zos.closeEntry()
            }
        }
    }

    private const val MAX_METADATA_BYTES = 8L * 1024 * 1024
    private const val MAX_UNDERLAY_BYTES = 32L * 1024 * 1024

    private fun readZipEntryBounded(zis: ZipInputStream, maxBytes: Long): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        var total = 0L
        while (true) {
            val n = zis.read(buf)
            if (n <= 0) break
            total += n
            if (total > maxBytes) {
                throw IllegalArgumentException("Canvas project entry exceeds maximum supported size")
            }
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    fun readZipFromStream(inputStream: InputStream): CanvasProjectSnapshot {
        var metadataJson: String? = null
        var underlayBitmap: Bitmap? = null

        ZipInputStream(inputStream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                when (entry.name) {
                    METADATA_ENTRY -> {
                        metadataJson = readZipEntryBounded(zis, MAX_METADATA_BYTES).toString(Charsets.UTF_8)
                    }
                    UNDERLAY_ENTRY -> {
                        val bytes = readZipEntryBounded(zis, MAX_UNDERLAY_BYTES)
                        underlayBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        if (metadataJson == null) {
            throw IllegalStateException("Invalid canvas project file: missing metadata")
        }

        return deserializeFromJson(metadataJson, underlayBitmap)
    }

    fun serializeToJson(
        strokes: List<CanvasStroke>,
        textItems: List<CanvasTextItem>,
        backgroundMode: CanvasBackgroundMode,
        customBackgroundColor: Color?,
        isToneInverted: Boolean,
        hasUnderlay: Boolean,
        underlayImage: CanvasUnderlayImage? = null
    ): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("backgroundMode", backgroundMode.name)
        root.put("customBackgroundColor", customBackgroundColor?.toArgb() ?: JSONObject.NULL)
        root.put("isToneInverted", isToneInverted)
        root.put("hasUnderlay", hasUnderlay || underlayImage != null)
        if (underlayImage != null) {
            root.put("underlayAlpha", underlayImage.alpha.toDouble())
            root.put("underlayPosX", underlayImage.position.x.toDouble())
            root.put("underlayPosY", underlayImage.position.y.toDouble())
        }

        val strokesArray = JSONArray()
        for (stroke in strokes) {
            val sObj = JSONObject()
            sObj.put("id", stroke.id)
            sObj.put("color", stroke.color.toArgb())
            sObj.put("strokeWidth", stroke.strokeWidth.toDouble())
            sObj.put("tool", stroke.tool.name)
            sObj.put("penStyle", stroke.penStyle.name)
            sObj.put("shapeType", stroke.shapeType.name)
            sObj.put("isFilled", stroke.isFilled)
            sObj.put("alpha", stroke.alpha.toDouble())
            sObj.put("isFromStylus", stroke.isFromStylus)

            val ptsArray = JSONArray()
            for (pt in stroke.points) {
                val ptArr = JSONArray()
                ptArr.put(pt.x.toDouble())
                ptArr.put(pt.y.toDouble())
                ptsArray.put(ptArr)
            }
            sObj.put("points", ptsArray)

            if (stroke.stylusPoints.isNotEmpty()) {
                val stylusArray = JSONArray()
                for (sp in stroke.stylusPoints) {
                    val spArr = JSONArray()
                    spArr.put(sp.offset.x.toDouble())
                    spArr.put(sp.offset.y.toDouble())
                    spArr.put(sp.pressure.toDouble())
                    spArr.put(sp.tilt.toDouble())
                    spArr.put(sp.orientation.toDouble())
                    stylusArray.put(spArr)
                }
                sObj.put("stylusPoints", stylusArray)
            }
            strokesArray.put(sObj)
        }
        root.put("strokes", strokesArray)

        val textsArray = JSONArray()
        for (item in textItems) {
            val tObj = JSONObject()
            tObj.put("id", item.id)
            tObj.put("text", item.text)
            tObj.put("x", item.position.x.toDouble())
            tObj.put("y", item.position.y.toDouble())
            tObj.put("color", item.color.toArgb())
            tObj.put("fontSizeSp", item.fontSizeSp.toDouble())
            tObj.put("fontStyle", item.fontStyle.name)
            textsArray.put(tObj)
        }
        root.put("texts", textsArray)

        return root.toString()
    }

    fun deserializeFromJson(jsonString: String, underlayBitmap: Bitmap?): CanvasProjectSnapshot {
        val root = JSONObject(jsonString)

        val bgModeStr = root.optString("backgroundMode", CanvasBackgroundMode.PLAIN.name)
        val bgMode = runCatching { CanvasBackgroundMode.valueOf(bgModeStr) }.getOrDefault(CanvasBackgroundMode.PLAIN)

        val customBgColorInt = if (root.has("customBackgroundColor") && !root.isNull("customBackgroundColor")) {
            root.optInt("customBackgroundColor")
        } else null
        val customBgColor = customBgColorInt?.let { Color(it) }

        val isToneInverted = root.optBoolean("isToneInverted", false)

        val strokes = mutableListOf<CanvasStroke>()
        val strokesArray = root.optJSONArray("strokes")
        if (strokesArray != null) {
            for (i in 0 until strokesArray.length()) {
                val sObj = strokesArray.optJSONObject(i) ?: continue
                val id = sObj.optLong("id", System.nanoTime())
                val colorInt = sObj.optInt("color", android.graphics.Color.BLACK)
                val strokeWidth = sObj.optDouble("strokeWidth", 6.0).toFloat()
                val toolStr = sObj.optString("tool", CanvasTool.PEN.name)
                val tool = runCatching { CanvasTool.valueOf(toolStr) }.getOrDefault(CanvasTool.PEN)
                val penStyleStr = sObj.optString("penStyle", PenStyle.NORMAL.name)
                val penStyle = runCatching { PenStyle.valueOf(penStyleStr) }.getOrDefault(PenStyle.NORMAL)
                val shapeStr = sObj.optString("shapeType", CanvasShapeType.RECTANGLE.name)
                val shapeType = runCatching { CanvasShapeType.valueOf(shapeStr) }.getOrDefault(CanvasShapeType.RECTANGLE)
                val isFilled = sObj.optBoolean("isFilled", false)
                val alpha = sObj.optDouble("alpha", 1.0).toFloat()
                val isFromStylus = sObj.optBoolean("isFromStylus", false)

                val pts = mutableListOf<Offset>()
                val ptsArray = sObj.optJSONArray("points")
                if (ptsArray != null) {
                    for (p in 0 until ptsArray.length()) {
                        val ptArr = ptsArray.optJSONArray(p)
                        if (ptArr != null && ptArr.length() >= 2) {
                            pts.add(Offset(ptArr.optDouble(0).toFloat(), ptArr.optDouble(1).toFloat()))
                        }
                    }
                }

                val stylusPts = mutableListOf<CanvasStylusPoint>()
                val stylusArray = sObj.optJSONArray("stylusPoints")
                if (stylusArray != null) {
                    for (p in 0 until stylusArray.length()) {
                        val spArr = stylusArray.optJSONArray(p)
                        if (spArr != null && spArr.length() >= 3) {
                            stylusPts.add(
                                CanvasStylusPoint(
                                    offset = Offset(spArr.optDouble(0).toFloat(), spArr.optDouble(1).toFloat()),
                                    pressure = spArr.optDouble(2, 1.0).toFloat(),
                                    tilt = spArr.optDouble(3, 0.0).toFloat(),
                                    orientation = spArr.optDouble(4, 0.0).toFloat()
                                )
                            )
                        }
                    }
                }

                strokes.add(
                    CanvasStroke(
                        id = id,
                        points = pts,
                        color = Color(colorInt),
                        strokeWidth = strokeWidth,
                        tool = tool,
                        penStyle = penStyle,
                        shapeType = shapeType,
                        isFilled = isFilled,
                        alpha = alpha,
                        stylusPoints = stylusPts,
                        isFromStylus = isFromStylus && stylusPts.isNotEmpty()
                    )
                )
            }
        }

        val texts = mutableListOf<CanvasTextItem>()
        val textsArray = root.optJSONArray("texts")
        if (textsArray != null) {
            for (i in 0 until textsArray.length()) {
                val tObj = textsArray.optJSONObject(i) ?: continue
                val id = tObj.optLong("id", System.nanoTime())
                val text = tObj.optString("text", "")
                val x = tObj.optDouble("x", 100.0).toFloat()
                val y = tObj.optDouble("y", 100.0).toFloat()
                val colorInt = tObj.optInt("color", android.graphics.Color.BLACK)
                val fontSizeSp = tObj.optDouble("fontSizeSp", 20.0).toFloat()
                val fontStyleStr = tObj.optString("fontStyle", CanvasFontStyle.SANS.name)
                val fontStyle = runCatching { CanvasFontStyle.valueOf(fontStyleStr) }.getOrDefault(CanvasFontStyle.SANS)

                texts.add(
                    CanvasTextItem(
                        id = id,
                        text = text,
                        position = Offset(x, y),
                        color = Color(colorInt),
                        fontSizeSp = fontSizeSp,
                        fontStyle = fontStyle
                    )
                )
            }
        }

        val underlayAlpha = root.optDouble("underlayAlpha", 0.6).toFloat().takeIf { it.isFinite() }?.coerceIn(0.1f, 1f) ?: 0.6f
        val underlayPosX = root.optDouble("underlayPosX", 0.0).toFloat().takeIf { it.isFinite() } ?: 0f
        val underlayPosY = root.optDouble("underlayPosY", 0.0).toFloat().takeIf { it.isFinite() } ?: 0f
        val underlay = underlayBitmap?.let {
            CanvasUnderlayImage(
                bitmap = it,
                position = Offset(underlayPosX, underlayPosY),
                alpha = underlayAlpha
            )
        }

        return CanvasProjectSnapshot(
            strokes = strokes,
            textItems = texts,
            backgroundMode = bgMode,
            customBackgroundColor = customBgColor,
            isToneInverted = isToneInverted,
            underlayImage = underlay
        )
    }
}
