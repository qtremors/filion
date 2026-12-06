package dev.qtremors.filion.canvas

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import dev.qtremors.filion.canvas.drawing.CanvasProjectHelper
import dev.qtremors.filion.canvas.model.CanvasBackgroundMode
import dev.qtremors.filion.canvas.model.CanvasFontStyle
import dev.qtremors.filion.canvas.model.CanvasShapeType
import dev.qtremors.filion.canvas.model.CanvasStroke
import dev.qtremors.filion.canvas.model.CanvasStylusPoint
import dev.qtremors.filion.canvas.model.CanvasTextItem
import dev.qtremors.filion.canvas.model.CanvasTool
import dev.qtremors.filion.canvas.model.CanvasUnderlayImage
import dev.qtremors.filion.canvas.model.PenStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CanvasProjectHelperTest {

    @Test
    fun `serialize and deserialize json preserves all canvas properties`() {
        val stroke1 = CanvasStroke(
            id = 101L,
            points = listOf(Offset(10f, 20f), Offset(30f, 40f)),
            color = Color(0xFF123456),
            strokeWidth = 5.5f,
            tool = CanvasTool.PEN,
            penStyle = PenStyle.ROUGH,
            shapeType = CanvasShapeType.RECTANGLE,
            isFilled = false,
            alpha = 0.85f
        )
        val stroke2 = CanvasStroke(
            id = 102L,
            points = listOf(Offset(50f, 60f), Offset(70f, 80f)),
            color = Color.Red,
            strokeWidth = 8f,
            tool = CanvasTool.SHAPE,
            penStyle = PenStyle.NORMAL,
            shapeType = CanvasShapeType.CIRCLE,
            isFilled = true,
            alpha = 1f
        )

        val text1 = CanvasTextItem(
            id = 201L,
            text = "Title Text",
            position = Offset(100f, 200f),
            color = Color.Blue,
            fontSizeSp = 24f,
            fontStyle = CanvasFontStyle.SERIF
        )
        val text2 = CanvasTextItem(
            id = 202L,
            text = "Subtitle Note",
            position = Offset(120f, 250f),
            color = Color.DarkGray,
            fontSizeSp = 16f,
            fontStyle = CanvasFontStyle.CURSIVE
        )

        val customBg = Color(0xFFFAF9F6)

        val json = CanvasProjectHelper.serializeToJson(
            strokes = listOf(stroke1, stroke2),
            textItems = listOf(text1, text2),
            backgroundMode = CanvasBackgroundMode.GRID,
            customBackgroundColor = customBg,
            isToneInverted = true,
            hasUnderlay = false
        )

        val snapshot = CanvasProjectHelper.deserializeFromJson(json, underlayBitmap = null)

        assertEquals(CanvasBackgroundMode.GRID, snapshot.backgroundMode)
        assertEquals(customBg.toArgb(), snapshot.customBackgroundColor?.toArgb())
        assertTrue(snapshot.isToneInverted)
        assertNull(snapshot.underlayImage)

        assertEquals(2, snapshot.strokes.size)
        val s1 = snapshot.strokes[0]
        assertEquals(101L, s1.id)
        assertEquals(stroke1.color.toArgb(), s1.color.toArgb())
        assertEquals(5.5f, s1.strokeWidth, 0.01f)
        assertEquals(CanvasTool.PEN, s1.tool)
        assertEquals(PenStyle.ROUGH, s1.penStyle)
        assertEquals(2, s1.points.size)
        assertEquals(10f, s1.points[0].x, 0.01f)
        assertEquals(20f, s1.points[0].y, 0.01f)

        val s2 = snapshot.strokes[1]
        assertEquals(102L, s2.id)
        assertEquals(CanvasShapeType.CIRCLE, s2.shapeType)
        assertTrue(s2.isFilled)

        assertEquals(2, snapshot.textItems.size)
        val t1 = snapshot.textItems[0]
        assertEquals("Title Text", t1.text)
        assertEquals(CanvasFontStyle.SERIF, t1.fontStyle)
        assertEquals(24f, t1.fontSizeSp, 0.01f)

        val t2 = snapshot.textItems[1]
        assertEquals("Subtitle Note", t2.text)
        assertEquals(CanvasFontStyle.CURSIVE, t2.fontStyle)
        assertEquals(16f, t2.fontSizeSp, 0.01f)
    }

    @Test
    fun `zip roundtrip preserves project data and underlay bitmap`() {
        val stroke = CanvasStroke(
            id = 1L,
            points = listOf(Offset(0f, 0f), Offset(10f, 10f)),
            color = Color.Black,
            strokeWidth = 4f
        )
        val text = CanvasTextItem(
            id = 2L,
            text = "Zip Test",
            position = Offset(15f, 15f),
            color = Color.Black,
            fontSizeSp = 18f,
            fontStyle = CanvasFontStyle.MONOSPACE
        )

        val underlayBitmap = Bitmap.createBitmap(50, 50, Bitmap.Config.ARGB_8888)
        val json = CanvasProjectHelper.serializeToJson(
            strokes = listOf(stroke),
            textItems = listOf(text),
            backgroundMode = CanvasBackgroundMode.DOTS,
            customBackgroundColor = null,
            isToneInverted = false,
            hasUnderlay = true
        )

        val baos = ByteArrayOutputStream()
        CanvasProjectHelper.writeZipToStream(baos, json, underlayBitmap)

        val bytes = baos.toByteArray()
        assertTrue(bytes.isNotEmpty())

        val snapshot = CanvasProjectHelper.readZipFromStream(ByteArrayInputStream(bytes))

        assertEquals(1, snapshot.strokes.size)
        assertEquals(1, snapshot.textItems.size)
        assertEquals(CanvasBackgroundMode.DOTS, snapshot.backgroundMode)
        assertNull(snapshot.customBackgroundColor)
        assertNotNull(snapshot.underlayImage)
        assertEquals(50, snapshot.underlayImage?.bitmap?.width)
        assertEquals(50, snapshot.underlayImage?.bitmap?.height)
    }

    @Test
    fun `serialize and deserialize json preserves stylus pressure and tilt points`() {
        val stylusStroke = CanvasStroke(
            id = 505L,
            points = listOf(Offset(5f, 10f), Offset(25f, 30f)),
            color = Color.Black,
            strokeWidth = 8f,
            tool = CanvasTool.PEN,
            stylusPoints = listOf(
                CanvasStylusPoint(Offset(5f, 10f), pressure = 0.35f, tilt = 0.25f, orientation = 0.1f),
                CanvasStylusPoint(Offset(25f, 30f), pressure = 0.9f, tilt = 0.6f, orientation = 0.2f)
            ),
            isFromStylus = true
        )

        val json = CanvasProjectHelper.serializeToJson(
            strokes = listOf(stylusStroke),
            textItems = emptyList(),
            backgroundMode = CanvasBackgroundMode.PLAIN,
            customBackgroundColor = null,
            isToneInverted = false,
            hasUnderlay = false
        )

        val restored = CanvasProjectHelper.deserializeFromJson(json, underlayBitmap = null)
        assertEquals(1, restored.strokes.size)
        val s = restored.strokes.first()
        assertTrue(s.isFromStylus)
        assertEquals(2, s.stylusPoints.size)
        assertEquals(0.35f, s.stylusPoints[0].pressure, 0.01f)
        assertEquals(0.25f, s.stylusPoints[0].tilt, 0.01f)
        assertEquals(0.9f, s.stylusPoints[1].pressure, 0.01f)
    }

    @Test
    fun `serialize and deserialize json preserves underlay opacity and world position`() {
        val bmp = Bitmap.createBitmap(20, 20, Bitmap.Config.ARGB_8888)
        val underlay = CanvasUnderlayImage(
            bitmap = bmp,
            position = Offset(42.5f, 88.25f),
            alpha = 0.72f
        )
        val json = CanvasProjectHelper.serializeToJson(
            strokes = emptyList(),
            textItems = emptyList(),
            backgroundMode = CanvasBackgroundMode.PLAIN,
            customBackgroundColor = null,
            isToneInverted = false,
            hasUnderlay = true,
            underlayImage = underlay
        )

        val restored = CanvasProjectHelper.deserializeFromJson(json, underlayBitmap = bmp)
        val restoredUnderlay = restored.underlayImage
        assertNotNull(restoredUnderlay)
        assertEquals(0.72f, restoredUnderlay!!.alpha, 0.001f)
        assertEquals(42.5f, restoredUnderlay.position.x, 0.01f)
        assertEquals(88.25f, restoredUnderlay.position.y, 0.01f)
    }
}
