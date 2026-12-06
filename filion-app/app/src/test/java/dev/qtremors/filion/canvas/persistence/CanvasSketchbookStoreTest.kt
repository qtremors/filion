package dev.qtremors.filion.canvas.persistence

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import dev.qtremors.filion.canvas.drawing.CanvasExportHelper
import dev.qtremors.filion.canvas.model.CanvasBackgroundMode
import dev.qtremors.filion.canvas.model.CanvasStroke
import dev.qtremors.filion.canvas.model.CanvasTool
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CanvasSketchbookStoreTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        File(context.filesDir, "canvas_projects").deleteRecursively()
    }

    @Test
    fun `sketchbook supports save, load, rename, duplicate, and delete`() {
        runBlocking {
        val stroke = CanvasStroke(
            id = 1L,
            tool = CanvasTool.PEN,
            color = Color.Red,
            strokeWidth = 6f,
            points = listOf(Offset(10f, 10f), Offset(50f, 50f))
        )

        val id = CanvasSketchbookStore.newProjectId()
        val saved = CanvasSketchbookStore.saveProject(
            context = context,
            projectId = id,
            title = "Orbit Notes",
            strokes = listOf(stroke),
            textItems = emptyList(),
            backgroundMode = CanvasBackgroundMode.DOTS,
            customBackgroundColor = null,
            isToneInverted = false,
            underlayImage = null,
            isDarkTheme = true
        )
        assertEquals("Orbit Notes", saved.title)
        assertEquals(1, saved.strokeCount)

        val listed = CanvasSketchbookStore.listProjects(context)
        assertEquals(1, listed.size)

        val loaded = CanvasSketchbookStore.loadProject(context, id)
        assertNotNull(loaded)
        assertEquals(1, loaded!!.strokes.size)
        assertEquals(CanvasBackgroundMode.DOTS, loaded.backgroundMode)

        val renamed = CanvasSketchbookStore.renameProject(context, id, "Mech Concept")
        assertEquals("Mech Concept", renamed.first().title)

        val copy = CanvasSketchbookStore.duplicateProject(context, id)
        assertNotNull(copy)
        assertEquals("Mech Concept Copy", copy!!.title)
        assertEquals(2, CanvasSketchbookStore.listProjects(context).size)

        val remaining = CanvasSketchbookStore.deleteProject(context, copy.id)
        assertEquals(1, remaining.size)
        assertEquals(id, remaining.first().id)
        }
    }

    @Test
    fun `renderToBitmap respects cropRect dimensions and produces non-null bitmap`() {
        val stroke = CanvasStroke(
            id = 2L,
            tool = CanvasTool.PEN,
            color = Color.Blue,
            strokeWidth = 8f,
            points = listOf(Offset(20f, 20f), Offset(180f, 180f))
        )
        val cropped = runBlocking {
            CanvasExportHelper.renderToBitmap(
                strokes = listOf(stroke),
                textItems = emptyList(),
                backgroundMode = CanvasBackgroundMode.PLAIN,
                width = 400,
                height = 300,
                isDarkTheme = true,
                cropRect = android.graphics.Rect(50, 40, 250, 190)
            )
        }
        assertEquals(200, cropped.width)
        assertEquals(150, cropped.height)
        cropped.recycle()
    }
}
