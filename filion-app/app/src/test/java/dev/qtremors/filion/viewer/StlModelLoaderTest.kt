package dev.qtremors.filion.viewer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class StlModelLoaderTest {
    @Test
    fun `parseStlBytes parses ASCII STL and centers and normalizes to unit extent`() {
        val ascii = """
            solid cube_face
              facet normal 0 0 0
                outer loop
                  vertex 10 20 30
                  vertex 20 20 30
                  vertex 10 30 30
                endloop
              endfacet
            endsolid cube_face
        """.trimIndent().toByteArray(Charsets.UTF_8)

        val mesh = parseStlBytes(ascii, targetUnits = 1.0f)
        assertEquals(1, mesh.triangleCount)
        assertEquals(9, mesh.positions.size)
        assertEquals(9, mesh.normals.size)

        // Centered around origin with max extent = 1.0f (x/y span = 10 -> scale = 0.1)
        assertEquals(-0.5f, mesh.positions[0], 0.001f)
        assertEquals(-0.5f, mesh.positions[1], 0.001f)
        assertEquals(0.0f, mesh.positions[2], 0.001f)
        assertEquals(0.5f, mesh.positions[3], 0.001f)
        assertEquals(0.5f, mesh.positions[7], 0.001f)

        // Missing normal (0,0,0) computed via cross product -> +Z unit normal
        assertEquals(0f, mesh.normals[0], 0.001f)
        assertEquals(0f, mesh.normals[1], 0.001f)
        assertEquals(1f, mesh.normals[2], 0.001f)
    }

    @Test
    fun `parseStlBytes parses binary STL accurately`() {
        val buf = ByteBuffer.allocate(84 + 50).order(ByteOrder.LITTLE_ENDIAN)
        buf.position(80)
        buf.putInt(1)
        // Normal (0, 1, 0)
        buf.putFloat(0f); buf.putFloat(2f); buf.putFloat(0f)
        // Triangle vertices
        buf.putFloat(0f); buf.putFloat(0f); buf.putFloat(0f)
        buf.putFloat(4f); buf.putFloat(0f); buf.putFloat(0f)
        buf.putFloat(0f); buf.putFloat(0f); buf.putFloat(4f)
        buf.putShort(0)

        val mesh = parseStlBytes(buf.array(), targetUnits = 1.0f)
        assertEquals(1, mesh.triangleCount)
        assertEquals(1f, mesh.normals[1], 0.001f)
        assertEquals(-0.5f, mesh.positions[0], 0.001f)
        assertEquals(0.5f, mesh.positions[3], 0.001f)
    }

    @Test
    fun `model format detection supports GLB and STL`() {
        assertTrue(isSupportedModelFile("Earth.stl"))
        assertTrue(isSupportedModelFile("Bridge.glb"))
        assertTrue(isSupportedModelFile("unnamed", "model/stl"))
        assertFalse(isSupportedModelFile("photo.png", "image/png"))
        assertEquals("STL", modelFormatBadge("Earth.stl"))
        assertEquals("GLB", modelFormatBadge("Bridge.glb"))
    }

    @Test
    fun `buildGlbBufferFromStl writes valid 4-byte aligned GLB 2 header and JSON BIN chunks`() {
        val ascii = """
            solid tri
              facet normal 0 0 1
                outer loop
                  vertex 0 0 0
                  vertex 1 0 0
                  vertex 0 1 0
                endloop
              endfacet
            endsolid tri
        """.trimIndent().toByteArray(Charsets.UTF_8)

        val mesh = parseStlBytes(ascii, targetUnits = 1.0f)
        val glb = buildGlbBufferFromStl(mesh)
        glb.order(ByteOrder.LITTLE_ENDIAN)

        assertEquals(0x46546C67, glb.int) // "glTF"
        assertEquals(2, glb.int) // version 2
        val declaredTotal = glb.int
        assertEquals(glb.remaining() + 12, declaredTotal)
        assertEquals(0, declaredTotal % 4)

        val jsonLen = glb.int
        assertEquals(0x4E4F534A, glb.int) // "JSON"
        assertEquals(0, jsonLen % 4)
        val jsonBytes = ByteArray(jsonLen)
        glb.get(jsonBytes)
        val jsonStr = String(jsonBytes, Charsets.UTF_8)
        assertTrue(jsonStr.contains("\"doubleSided\":true"))
        assertTrue(jsonStr.contains("\"count\":3"))

        val binLen = glb.int
        assertEquals(0x004E4942, glb.int) // "BIN\0"
        assertEquals(3 * 3 * 4 * 2, binLen) // 3 verts * (pos + norm)
    }
}
