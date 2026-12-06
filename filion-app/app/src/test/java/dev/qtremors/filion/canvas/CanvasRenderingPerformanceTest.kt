package dev.qtremors.filion.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import dev.qtremors.filion.canvas.drawing.CanvasBackgroundRenderer
import dev.qtremors.filion.canvas.drawing.CanvasStrokePathCache
import dev.qtremors.filion.canvas.model.CanvasStroke
import dev.qtremors.filion.canvas.model.CanvasStylusPoint
import dev.qtremors.filion.canvas.model.PenStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CanvasRenderingPerformanceTest {

    @Test
    fun `stroke path cache reuses compiled path and evicts removed strokes`() {
        val cache = CanvasStrokePathCache()
        val stroke1 = CanvasStroke(
            id = 1L,
            points = listOf(Offset(0f, 0f), Offset(10f, 10f), Offset(20f, 5f)),
            color = Color.Black,
            strokeWidth = 6f,
            penStyle = PenStyle.SMOOTH
        )
        val stroke2 = CanvasStroke(
            id = 2L,
            points = listOf(Offset(5f, 5f), Offset(15f, 15f), Offset(25f, 10f)),
            color = Color.Blue,
            strokeWidth = 6f,
            stylusPoints = listOf(
                CanvasStylusPoint(Offset(5f, 5f), 0.5f),
                CanvasStylusPoint(Offset(15f, 15f), 0.8f)
            ),
            isFromStylus = true
        )

        val firstPath = cache.getOrBuildPath(stroke1, stroke1.strokeWidth)
        val cachedPath = cache.getOrBuildPath(stroke1, stroke1.strokeWidth)
        assertSame(firstPath, cachedPath)

        val firstOffsets = cache.getOrBuildStylusOffsets(stroke2, stroke2.strokeWidth)
        val cachedOffsets = cache.getOrBuildStylusOffsets(stroke2, stroke2.strokeWidth)
        assertSame(firstOffsets, cachedOffsets)
        assertEquals(2, cache.size)

        cache.retainOnly(setOf(1L))
        assertEquals(1, cache.size)

        cache.clear()
        assertEquals(0, cache.size)
    }

    @Test
    fun `background pattern spacing doubles adaptively when zoomed far out`() {
        val normal = CanvasBackgroundRenderer.effectivePatternSpacing(1f)
        assertEquals(48f, normal, 0.01f)

        val zoomedOut = CanvasBackgroundRenderer.effectivePatternSpacing(0.25f)
        assertTrue(zoomedOut >= 20f)
        assertEquals(24f, zoomedOut, 0.01f)

        val zoomedIn = CanvasBackgroundRenderer.effectivePatternSpacing(2f)
        assertEquals(96f, zoomedIn, 0.01f)
    }
}
