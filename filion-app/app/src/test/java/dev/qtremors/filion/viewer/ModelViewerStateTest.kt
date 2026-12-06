package dev.qtremors.filion.viewer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelViewerStateTest {

    @Test
    fun `viewer state starts with visible loading chrome and neutral controls`() {
        val state = ModelViewerState()

        assertTrue(state.uiVisible)
        assertTrue(state.loading)
        assertFalse(state.infoVisible)
        assertEquals(ModelViewerControl.None, state.activeControl)
        assertEquals(ModelViewerBackground.Theme, state.backgroundMode)
        assertNull(state.errorMessage)
    }

    @Test
    fun `selecting active control toggles it off while another control replaces it`() {
        assertEquals(
            ModelViewerControl.None,
            ModelViewerControl.Zoom.toggled(ModelViewerControl.Zoom)
        )
        assertEquals(
            ModelViewerControl.Brightness,
            ModelViewerControl.Zoom.toggled(ModelViewerControl.Brightness)
        )
        assertEquals(
            ModelViewerControl.Background,
            ModelViewerControl.None.toggled(ModelViewerControl.Background)
        )
    }

    @Test
    fun `computeStudioLightingParams is continuous at original 100 percent dims below and boosts above`() {
        val dim = computeStudioLightingParams(0.5f, StudioLightPreset.Neutral)
        val belowEps = computeStudioLightingParams(0.9999f, StudioLightPreset.Neutral)
        val original = computeStudioLightingParams(1.0f, StudioLightPreset.Neutral)
        val aboveEps = computeStudioLightingParams(1.0001f, StudioLightPreset.Neutral)
        val boosted = computeStudioLightingParams(2.5f, StudioLightPreset.Neutral)

        // Continuous across 100% original threshold
        assertEquals(original.mainIntensity, belowEps.mainIntensity, 100f)
        assertEquals(original.mainIntensity, aboveEps.mainIntensity, 100f)
        assertEquals(original.cameraAperture, belowEps.cameraAperture, 0.05f)
        assertEquals(original.cameraAperture, aboveEps.cameraAperture, 0.05f)
        assertEquals(original.cameraIso, belowEps.cameraIso, 1f)
        assertEquals(original.cameraIso, aboveEps.cameraIso, 1f)

        // Below 100% dims below original
        assertTrue(dim.mainIntensity < original.mainIntensity)
        assertTrue(dim.iblIntensity < original.iblIntensity)
        assertTrue(dim.cameraIso < original.cameraIso)

        // Above 100% boosts light intensity, opens aperture, and increases ISO
        assertTrue(boosted.mainIntensity > original.mainIntensity * 4f)
        assertTrue(boosted.iblIntensity > original.iblIntensity * 4f)
        assertTrue(boosted.cameraAperture < original.cameraAperture)
        assertTrue(boosted.cameraIso > original.cameraIso * 3f)
    }

    @Test
    fun `brightness dial centers 100 percent at 12 oclock and round-trips 10 to 300 percent`() {
        assertEquals(0f, brightnessToDialFraction(BRIGHTNESS_MIN), 0.001f)
        assertEquals(0.5f, brightnessToDialFraction(BRIGHTNESS_ORIGINAL), 0.001f)
        assertEquals(1f, brightnessToDialFraction(BRIGHTNESS_MAX), 0.001f)

        assertEquals(BRIGHTNESS_MIN, dialFractionToBrightness(0f), 0.001f)
        assertEquals(BRIGHTNESS_ORIGINAL, dialFractionToBrightness(0.5f), 0.001f)
        assertEquals(BRIGHTNESS_ORIGINAL, dialFractionToBrightness(0.51f, snapToOriginal = true), 0.001f)
        assertEquals(BRIGHTNESS_MAX, dialFractionToBrightness(1f), 0.001f)

        for (sample in listOf(0.10f, 0.25f, 0.55f, 1.0f, 1.5f, 2.25f, 3.0f)) {
            val f = brightnessToDialFraction(sample)
            val roundTrip = dialFractionToBrightness(f, snapToOriginal = false)
            assertEquals(sample, roundTrip, 0.002f)
        }
    }

    @Test
    fun `stepDialSweepDeg blocks wrap-around jumps across the bottom gap`() {
        // Initial tap inside bottom dead gap is ignored
        assertNull(stepDialSweepDeg(screenDeg = 90f, previousSweepDeg = 135f, isInitialDown = true))

        // Dragging counter-clockwise past min (135° -> 110° -> 85° -> 40°) stays pinned at 0° (10%), never jumps to 270° (300%)
        var sweep = 10f
        sweep = stepDialSweepDeg(screenDeg = 135f, previousSweepDeg = sweep, isInitialDown = false)!!
        assertEquals(0f, sweep, 0.001f)
        sweep = stepDialSweepDeg(screenDeg = 110f, previousSweepDeg = sweep, isInitialDown = false)!!
        assertEquals(0f, sweep, 0.001f)
        sweep = stepDialSweepDeg(screenDeg = 85f, previousSweepDeg = sweep, isInitialDown = false)!!
        assertEquals(0f, sweep, 0.001f)
        sweep = stepDialSweepDeg(screenDeg = 40f, previousSweepDeg = sweep, isInitialDown = false)!!
        assertEquals(0f, sweep, 0.001f)

        // Dragging clockwise past max (45° -> 70° -> 95° -> 140°) stays pinned at 270° (300%), never jumps to 0° (10%)
        sweep = 260f
        sweep = stepDialSweepDeg(screenDeg = 45f, previousSweepDeg = sweep, isInitialDown = false)!!
        assertEquals(270f, sweep, 0.001f)
        sweep = stepDialSweepDeg(screenDeg = 70f, previousSweepDeg = sweep, isInitialDown = false)!!
        assertEquals(270f, sweep, 0.001f)
        sweep = stepDialSweepDeg(screenDeg = 95f, previousSweepDeg = sweep, isInitialDown = false)!!
        assertEquals(270f, sweep, 0.001f)
        sweep = stepDialSweepDeg(screenDeg = 140f, previousSweepDeg = sweep, isInitialDown = false)!!
        assertEquals(270f, sweep, 0.001f)
    }
}
