package dev.qtremors.filion.viewer

import android.graphics.Bitmap
import android.graphics.Color
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ModelThumbnailCacheTest {
    @Test
    fun `cropCenterSquare produces exact square dimensions for portrait and landscape bitmaps`() {
        val portrait = Bitmap.createBitmap(108, 240, Bitmap.Config.ARGB_8888)
        val squaredPortrait = ModelThumbnailCache.cropCenterSquare(portrait, 64)
        assertEquals(64, squaredPortrait.width)
        assertEquals(64, squaredPortrait.height)

        val landscape = Bitmap.createBitmap(300, 120, Bitmap.Config.ARGB_8888)
        val squaredLandscape = ModelThumbnailCache.cropCenterSquare(landscape, 64)
        assertEquals(64, squaredLandscape.width)
        assertEquals(64, squaredLandscape.height)

        val exact = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val copied = ModelThumbnailCache.cropCenterSquare(exact, 64, backdropColorArgb = Color.DKGRAY)
        assertNotSame(exact, copied)
    }

    @Test
    fun `saveFromTextureBitmap rejects blank transparent captures and persists visible renders`() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val key = "test:Earth.stl"

        val blank = Bitmap.createBitmap(128, 200, Bitmap.Config.ARGB_8888)
        assertFalse(ModelThumbnailCache.hasVisibleModelPixels(blank))
        assertFalse(ModelThumbnailCache.saveFromTextureBitmap(context, key, blank))

        val source = Bitmap.createBitmap(128, 200, Bitmap.Config.ARGB_8888)
        val patch = IntArray(48 * 48) { Color.CYAN }
        source.setPixels(patch, 0, 48, 40, 76, 48, 48)
        assertTrue(ModelThumbnailCache.hasVisibleModelPixels(source))

        val saved = ModelThumbnailCache.saveFromTextureBitmap(
            context = context,
            canonicalKey = key,
            source = source,
            backdropColorArgb = Color.BLACK
        )
        assertEquals(true, saved)

        val loaded = ModelThumbnailCache.load(context, key)
        assertNotNull(loaded)
        assertEquals(256, loaded!!.width)
        assertEquals(256, loaded.height)
        assertTrue(ModelThumbnailCache.cacheSizeBytes(context) > 0L)

        ModelThumbnailCache.clear(context)
        assertEquals(0L, ModelThumbnailCache.cacheSizeBytes(context))
        assertNull(ModelThumbnailCache.getFromMemory(key))
    }
}
