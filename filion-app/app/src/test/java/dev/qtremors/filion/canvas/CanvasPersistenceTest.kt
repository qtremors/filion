package dev.qtremors.filion.canvas

import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import dev.qtremors.filion.canvas.model.CanvasBackgroundMode
import dev.qtremors.filion.canvas.model.CanvasStroke
import dev.qtremors.filion.canvas.model.CanvasTextItem
import dev.qtremors.filion.canvas.persistence.CanvasPersistence
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CanvasPersistenceTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        runBlocking {
            CanvasPersistence.clear(context)
        }
    }

    @After
    fun tearDown() {
        runBlocking {
            CanvasPersistence.clear(context)
        }
    }

    @Test
    fun `save and load snapshot restores canvas drawing data`() = runBlocking {
        val initialLoad = CanvasPersistence.load(context)
        assertNull(initialLoad)

        val stroke = CanvasStroke(
            id = 501L,
            points = listOf(Offset(5f, 5f), Offset(15f, 15f)),
            color = Color.Green,
            strokeWidth = 3f
        )
        val text = CanvasTextItem(
            id = 502L,
            text = "Persisted Note",
            position = Offset(30f, 30f),
            color = Color.Black
        )

        CanvasPersistence.save(
            context = context,
            strokes = listOf(stroke),
            textItems = listOf(text),
            backgroundMode = CanvasBackgroundMode.PLAIN,
            customBackgroundColor = Color.White,
            isToneInverted = false,
            underlayImage = null
        )

        val loaded = CanvasPersistence.load(context)
        assertNotNull(loaded)
        assertEquals(1, loaded!!.strokes.size)
        assertEquals(501L, loaded.strokes.first().id)
        assertEquals(1, loaded.textItems.size)
        assertEquals("Persisted Note", loaded.textItems.first().text)
        assertEquals(CanvasBackgroundMode.PLAIN, loaded.backgroundMode)

        CanvasPersistence.clear(context)
        val afterClear = CanvasPersistence.load(context)
        assertNull(afterClear)
    }
}
