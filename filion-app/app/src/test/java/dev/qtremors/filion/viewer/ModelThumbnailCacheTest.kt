package dev.qtremors.filion.viewer

import android.graphics.Bitmap
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
    }

    @Test
    fun `saveFromTextureBitmap persists thumbnail and reloads from disk`() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val key = "test:Earth.stl"
        val source = Bitmap.createBitmap(128, 200, Bitmap.Config.ARGB_8888)

        val saved = ModelThumbnailCache.saveFromTextureBitmap(context, key, source)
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
