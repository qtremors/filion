package dev.qtremors.filion.canvas

import androidx.compose.ui.graphics.Color
import dev.qtremors.filion.canvas.ui.colorToHsl
import dev.qtremors.filion.canvas.ui.hslToColor
import org.junit.Assert.assertEquals
import org.junit.Test

class CanvasColorPickerTest {
    @Test
    fun `hslToColor and colorToHsl round-trip primary and neutral colors`() {
        val samples = listOf(
            Color(0xFFE53935),
            Color(0xFF43A047),
            Color(0xFF1E88E5),
            Color(0xFFFDD835),
            Color(0xFF808080)
        )
        for (original in samples) {
            val (h, s, l) = colorToHsl(original)
            val roundTrip = hslToColor(h, s, l)
            assertEquals(original.red, roundTrip.red, 0.02f)
            assertEquals(original.green, roundTrip.green, 0.02f)
            assertEquals(original.blue, roundTrip.blue, 0.02f)
        }
    }

    @Test
    fun `hslToColor handles negative and wrap-around hue angles`() {
        val redZero = hslToColor(0f, 1f, 0.5f)
        val redWrapped = hslToColor(360f, 1f, 0.5f)
        val redNegative = hslToColor(-360f, 1f, 0.5f)
        assertEquals(redZero.red, redWrapped.red, 0.001f)
        assertEquals(redZero.green, redWrapped.green, 0.001f)
        assertEquals(redZero.blue, redNegative.blue, 0.001f)
    }
}
