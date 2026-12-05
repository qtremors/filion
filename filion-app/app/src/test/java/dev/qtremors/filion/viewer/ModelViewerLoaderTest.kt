package dev.qtremors.filion.viewer

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

class ModelViewerLoaderTest {

    @Test
    fun `toDirectByteBuffer creates ready direct buffer with exact payload`() {
        val payload = byteArrayOf(0x67, 0x6C, 0x54, 0x46, 0x02, 0x00)
        val buffer = payload.toDirectByteBuffer()

        assertTrue(buffer.isDirect)
        assertEquals(0, buffer.position())
        assertEquals(payload.size, buffer.remaining())

        val readBack = ByteArray(buffer.remaining())
        buffer.get(readBack)
        assertArrayEquals(payload, readBack)
    }

    @Test
    fun `readToDirectByteBuffer reads stream into direct buffer`() {
        val payload = byteArrayOf(1, 2, 3, 4, 5)
        val buffer = ByteArrayInputStream(payload).readToDirectByteBuffer()

        assertTrue(buffer.isDirect)
        assertEquals(payload.size, buffer.remaining())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `readToDirectByteBuffer rejects empty stream`() {
        ByteArrayInputStream(ByteArray(0)).readToDirectByteBuffer()
    }
}
