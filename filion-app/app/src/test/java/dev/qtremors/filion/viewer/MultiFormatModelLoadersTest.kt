package dev.qtremors.filion.viewer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MultiFormatModelLoadersTest {

    @Test
    fun `format detection recognizes GLB, GLTF, STL, OBJ, PLY, and 3MF`() {
        assertEquals(ModelFormat.GLB, detectModelFormat("Model.glb"))
        assertEquals(ModelFormat.GLTF, detectModelFormat("Scene.gltf"))
        assertEquals(ModelFormat.STL, detectModelFormat("Earth.stl"))
        assertEquals(ModelFormat.OBJ, detectModelFormat("Teapot.obj"))
        assertEquals(ModelFormat.PLY, detectModelFormat("Scan.ply"))
        assertEquals(ModelFormat.THREE_MF, detectModelFormat("Bracket.3mf"))
        assertEquals(ModelFormat.OFF, detectModelFormat("Polyhedron.off"))
        assertNull(detectModelFormat("notes.txt", "text/plain"))

        assertEquals("GLB", modelFormatBadge("Model.glb"))
        assertEquals("GLTF", modelFormatBadge("Scene.gltf"))
        assertEquals("STL", modelFormatBadge("Earth.stl"))
        assertEquals("OBJ", modelFormatBadge("Teapot.obj"))
        assertEquals("PLY", modelFormatBadge("Scan.ply"))
        assertEquals("3MF", modelFormatBadge("Bracket.3mf"))
        assertEquals("OFF", modelFormatBadge("Polyhedron.off"))

        assertTrue(isSupportedModelFile("bracket.3MF"))
        assertTrue(isSupportedModelFile("mesh.OBJ"))
        assertTrue(isSupportedModelFile("cloud.PLY"))
        assertTrue(isSupportedModelFile("scene.GLTF"))
        assertTrue(isSupportedModelFile("cube.OFF"))
        assertFalse(isSupportedModelFile("image.webp", "image/webp"))
    }

    @Test
    fun `parseObjBytes parses quads, negative indices, and optional vertex colors`() {
        val obj = """
            # Colored quad in Wavefront OBJ
            v 0 0 0 1.0 0.0 0.0
            v 2 0 0 0.0 1.0 0.0
            v 2 2 0 0.0 0.0 1.0
            v 0 2 0 1.0 1.0 1.0
            f -4 -3 -2 -1
        """.trimIndent().toByteArray(Charsets.UTF_8)

        val mesh = parseObjBytes(obj, targetUnits = 1.0f)
        assertEquals("OBJ", mesh.formatBadge)
        assertEquals(2, mesh.triangleCount) // 1 quad fan-triangulated into 2 triangles
        assertEquals(2, mesh.sourceTriangleCount)
        assertTrue(mesh.hasVertexColors)
        assertEquals(-0.5f, mesh.minBounds[0], 0.001f)
        assertEquals(0.5f, mesh.maxBounds[0], 0.001f)

        val glb = buildGlbBufferFromMesh(mesh)
        glb.order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(0x46546C67, glb.int)
        assertEquals(2, glb.int)
        glb.int // total length
        val jsonLen = glb.int
        glb.int // JSON chunk type
        val jsonBytes = ByteArray(jsonLen)
        glb.get(jsonBytes)
        val json = String(jsonBytes, Charsets.UTF_8)
        assertTrue(json.contains("\"COLOR_0\":2"))
    }

    @Test
    fun `parsePlyBytes parses ASCII PLY with uchar RGB vertex colors`() {
        val ply = """
            ply
            format ascii 1.0
            element vertex 3
            property float x
            property float y
            property float z
            property uchar red
            property uchar green
            property uchar blue
            element face 1
            property list uchar int vertex_indices
            end_header
            0 0 0 255 0 0
            4 0 0 0 255 0
            0 4 0 0 0 255
            3 0 1 2
        """.trimIndent().toByteArray(Charsets.UTF_8)

        val mesh = parsePlyBytes(ply, targetUnits = 1.0f)
        assertEquals("PLY", mesh.formatBadge)
        assertEquals(1, mesh.triangleCount)
        assertTrue(mesh.hasVertexColors)
        val colors = mesh.colors
        assertNotNull(colors)
        // First vertex is pure red -> linear R = 1.0, G = 0.0, B = 0.0
        assertEquals(1.0f, colors!![0], 0.001f)
        assertEquals(0.0f, colors[1], 0.001f)
        assertEquals(0.0f, colors[2], 0.001f)
    }

    @Test
    fun `parsePlyBytes parses binary little endian PLY accurately`() {
        val header = """
            ply
            format binary_little_endian 1.0
            element vertex 3
            property float x
            property float y
            property float z
            element face 1
            property list uchar int vertex_indices
            end_header
            
        """.trimIndent().toByteArray(Charsets.US_ASCII)

        val payload = ByteBuffer.allocate(3 * 12 + 1 + 3 * 4).order(ByteOrder.LITTLE_ENDIAN)
        payload.putFloat(0f); payload.putFloat(0f); payload.putFloat(0f)
        payload.putFloat(2f); payload.putFloat(0f); payload.putFloat(0f)
        payload.putFloat(0f); payload.putFloat(2f); payload.putFloat(0f)
        payload.put(3.toByte())
        payload.putInt(0); payload.putInt(1); payload.putInt(2)

        val full = header + payload.array()
        val mesh = parsePlyBytes(full, targetUnits = 1.0f)
        assertEquals(1, mesh.triangleCount)
        assertFalse(mesh.hasVertexColors)
        assertEquals(-0.5f, mesh.minBounds[0], 0.001f)
        assertEquals(0.5f, mesh.maxBounds[0], 0.001f)
    }

    @Test
    fun `parseThreeMfBytes parses ZIP archive with basematerials color and build transform`() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <model unit="millimeter" xmlns="http://schemas.microsoft.com/3dmanufacturing/core/2015/02">
              <resources>
                <basematerials id="1">
                  <base name="Coral" displaycolor="#FF6633" />
                </basematerials>
                <object id="2" type="model" pid="1" pindex="0">
                  <mesh>
                    <vertices>
                      <vertex x="0" y="0" z="0" />
                      <vertex x="10" y="0" z="0" />
                      <vertex x="0" y="10" z="0" />
                    </vertices>
                    <triangles>
                      <triangle v1="0" v2="1" v3="2" />
                    </triangles>
                  </mesh>
                </object>
              </resources>
              <build>
                <item objectid="2" transform="1 0 0 0 1 0 0 0 1 5 5 0" />
              </build>
            </model>
        """.trimIndent()

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zip ->
            zip.putNextEntry(ZipEntry("3D/3dmodel.model"))
            zip.write(xml.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }

        val mesh = parseThreeMfBytes(baos.toByteArray(), targetUnits = 1.0f)
        assertEquals("3MF", mesh.formatBadge)
        assertEquals(1, mesh.triangleCount)
        assertTrue(mesh.hasVertexColors)
        assertEquals(-0.5f, mesh.minBounds[0], 0.001f)
        assertEquals(0.5f, mesh.maxBounds[0], 0.001f)
    }

    @Test
    fun `VertexGridClusterer simplifies dense grids into solid deduplicated triangles`() {
        val clusterer = VertexGridClusterer(
            minX = 0f, minY = 0f, minZ = 0f,
            maxX = 10f, maxY = 10f, maxZ = 10f,
            gridResolution = 8,
            maxOutputTriangles = 500
        )

        // Sub-cell micro triangle should collapse and be discarded
        clusterer.addTriangle(
            0.01f, 0.01f, 0.01f,
            0.02f, 0.01f, 0.01f,
            0.01f, 0.02f, 0.01f
        )
        assertEquals(0, clusterer.keptTriangles)

        // Two distinct macro triangles crossing grid cells, plus one duplicate
        clusterer.addTriangle(0f, 0f, 0f, 10f, 0f, 0f, 0f, 10f, 0f)
        clusterer.addTriangle(0.05f, 0.05f, 0f, 9.95f, 0.05f, 0f, 0.05f, 9.95f, 0f) // same 3 cells -> deduped
        clusterer.addTriangle(10f, 0f, 0f, 10f, 10f, 0f, 0f, 10f, 0f)
        assertEquals(2, clusterer.keptTriangles)

        val mesh = clusterer.buildMesh(sourceTriangleCount = 4, formatBadge = "STL")
        assertEquals(2, mesh.triangleCount)
        assertEquals(4, mesh.sourceTriangleCount)
    }

    @Test
    fun `prepareGltfDirectBuffer accepts embedded data URI and rejects unresolvable external bin`() {
        val embedded = """{"asset":{"version":"2.0"},"buffers":[{"uri":"data:application/octet-stream;base64,AAAA","byteLength":3}]}"""
        val buf = prepareGltfDirectBuffer(embedded.toByteArray(Charsets.UTF_8), baseDir = null)
        assertTrue(buf.isDirect)
        assertEquals(embedded.length, buf.remaining())

        val external = """{"asset":{"version":"2.0"},"buffers":[{"uri":"model.bin","byteLength":12}]}"""
        assertThrows(ExternalGltfResourcesException::class.java) {
            prepareGltfDirectBuffer(external.toByteArray(Charsets.UTF_8), baseDir = null)
        }
    }

    @Test
    fun `buildGlbBufferFromMesh encodes custom material preset color and roughness`() {
        val obj = """
            v 0 0 0
            v 1 0 0
            v 0 1 0
            f 1 2 3
        """.trimIndent().toByteArray(Charsets.UTF_8)
        val mesh = parseObjBytes(obj)
        val glb = buildGlbBufferFromMesh(mesh, MeshMaterialPreset.Bronze)
        glb.order(ByteOrder.LITTLE_ENDIAN)
        glb.position(12)
        val jsonLen = glb.int
        glb.int
        val jsonBytes = ByteArray(jsonLen)
        glb.get(jsonBytes)
        val json = String(jsonBytes, Charsets.UTF_8)
        assertTrue(json.contains("\"metallicFactor\":0.720"))
        assertTrue(json.contains("\"roughnessFactor\":0.360"))
    }

    @Test
    fun `normalizeMesh computes raw bounding dimensions, surface area, and closed cube volume`() {
        // 10 x 20 x 30 mm closed box -> volume = 6000 mm^3 (6.0 cm^3), surface area = 2*(200+600+300) = 2200 mm^2
        val boxObj = """
            v 0 0 0
            v 10 0 0
            v 10 20 0
            v 0 20 0
            v 0 0 30
            v 10 0 30
            v 10 20 30
            v 0 20 30
            f 1 4 3 2
            f 5 6 7 8
            f 1 2 6 5
            f 3 4 8 7
            f 1 5 8 4
            f 2 3 7 6
        """.trimIndent().toByteArray(Charsets.UTF_8)

        val mesh = parseObjBytes(boxObj)
        assertEquals(10f, mesh.rawSizeX, 0.01f)
        assertEquals(20f, mesh.rawSizeY, 0.01f)
        assertEquals(30f, mesh.rawSizeZ, 0.01f)
        assertEquals(2200f, mesh.surfaceAreaSqUnits, 0.5f)
        assertEquals(6000f, mesh.volumeCubicUnits, 0.5f)

        val stats = extractMeshAssetStats(mesh)
        assertTrue(stats.hasDimensions)
        assertTrue(stats.hasPrintVolume)
        assertEquals("10.0 × 20.0 × 30.0 mm", formatMeshDimensions(mesh.rawSizeX, mesh.rawSizeY, mesh.rawSizeZ))
        val estimate = formatPrintEstimate(mesh.volumeCubicUnits, mesh.surfaceAreaSqUnits)
        assertTrue(estimate.contains("6.0 cm³"))
        assertTrue(estimate.contains("PLA"))
    }

    @Test
    fun `buildGlbBufferFromMesh supports Wireframe and SolidWire modes plus Ground Grid`() {
        val obj = """
            v 0 0 0
            v 2 0 0
            v 0 2 0
            f 1 2 3
        """.trimIndent().toByteArray(Charsets.UTF_8)
        val mesh = parseObjBytes(obj)

        val wireGlb = buildGlbBufferFromMesh(mesh, MeshMaterialPreset.Mint, MeshRenderMode.Wireframe)
        wireGlb.order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(0x46546C67, wireGlb.int)
        wireGlb.position(12)
        val wireJsonLen = wireGlb.int
        wireGlb.int
        val wireJson = String(ByteArray(wireJsonLen).also { wireGlb.get(it) }, Charsets.UTF_8)
        assertTrue(wireJson.contains("\"mode\":1"))
        assertTrue(wireJson.contains("\"count\":6"))

        val bothGlb = buildGlbBufferFromMesh(mesh, MeshMaterialPreset.Slate, MeshRenderMode.SolidWire)
        bothGlb.order(ByteOrder.LITTLE_ENDIAN)
        bothGlb.position(12)
        val bothJsonLen = bothGlb.int
        bothGlb.int
        val bothJson = String(ByteArray(bothJsonLen).also { bothGlb.get(it) }, Charsets.UTF_8)
        assertTrue(bothJson.contains("\"mode\":1"))
        assertTrue(bothJson.contains("\"doubleSided\":true"))

        val gridGlb = buildGroundGridGlbBuffer(extent = 1.2f, divisions = 8, isDarkBackdrop = true)
        gridGlb.order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(0x46546C67, gridGlb.int)
        assertEquals(2, gridGlb.int)
        gridGlb.position(12)
        val gridJsonLen = gridGlb.int
        gridGlb.int
        val gridJson = String(ByteArray(gridJsonLen).also { gridGlb.get(it) }, Charsets.UTF_8)
        assertTrue(gridJson.contains("\"COLOR_0\":1"))
        assertTrue(gridJson.contains("\"mode\":1"))
    }

    @Test
    fun `parseOffBytes parses COFF vertex colors and OFF quad face colors`() {
        val coff = """
            COFF
            # Colored quad in COFF
            4 1 0
            0 0 0 255 0 0
            2 0 0 0 255 0
            2 2 0 0 0 255
            0 2 0 255 255 255
            4 0 1 2 3
        """.trimIndent().toByteArray(Charsets.UTF_8)

        val coffMesh = parseOffBytes(coff, targetUnits = 1.0f)
        assertEquals("OFF", coffMesh.formatBadge)
        assertEquals(2, coffMesh.triangleCount)
        assertTrue(coffMesh.hasVertexColors)
        assertEquals(1.0f, coffMesh.colors!![0], 0.001f)
        assertEquals(0.0f, coffMesh.colors[1], 0.001f)

        val offFaceColor = """
            OFF
            3 1 0
            0 0 0
            1 0 0
            0 1 0
            3 0 1 2 0.0 1.0 0.0
        """.trimIndent().toByteArray(Charsets.UTF_8)

        val faceMesh = parseOffBytes(offFaceColor, targetUnits = 1.0f)
        assertEquals(1, faceMesh.triangleCount)
        assertTrue(faceMesh.hasVertexColors)
        assertEquals(0.0f, faceMesh.colors!![0], 0.001f)
        assertEquals(1.0f, faceMesh.colors[1], 0.001f)
    }

    @Test
    fun `parseMtlStream and parseObjBytes apply multi-material diffuse Kd colors`() {
        val mtl = """
            newmtl RedCoat
            Kd 1.0 0.0 0.0
            newmtl BlueTrim
            Kd 0.0 0.0 1.0
        """.trimIndent().byteInputStream(Charsets.UTF_8)

        val materials = parseMtlStream(mtl)
        assertEquals(2, materials.size)
        assertEquals(1.0f, materials["RedCoat"]!![0], 0.001f)
        assertEquals(1.0f, materials["BlueTrim"]!![2], 0.001f)

        val obj = """
            v 0 0 0
            v 1 0 0
            v 0 1 0
            v 1 1 0
            usemtl RedCoat
            f 1 2 3
            usemtl BlueTrim
            f 2 4 3
        """.trimIndent().toByteArray(Charsets.UTF_8)

        val mesh = parseObjBytes(obj, targetUnits = 1.0f, materialColors = materials)
        assertEquals(2, mesh.triangleCount)
        assertTrue(mesh.hasVertexColors)
        val colors = mesh.colors!!
        // First triangle -> RedCoat (R=1, G=0, B=0)
        assertEquals(1.0f, colors[0], 0.001f)
        assertEquals(0.0f, colors[2], 0.001f)
        // Second triangle -> BlueTrim (R=0, G=0, B=1)
        assertEquals(0.0f, colors[9], 0.001f)
        assertEquals(1.0f, colors[11], 0.001f)
    }

    @Test
    fun `resolveSafeSiblingFile blocks path traversal and absolute paths`() {
        val tempRoot = java.io.File(System.getProperty("java.io.tmpdir"), "filion_traversal_test_${System.nanoTime()}")
        val sub = java.io.File(tempRoot, "models").apply { mkdirs() }
        val secret = java.io.File(tempRoot, "secret.bin").apply { writeText("secret") }
        val legit = java.io.File(sub, "tex.png").apply { writeText("png") }
        try {
            assertEquals(legit.canonicalFile, resolveSafeSiblingFile(sub, "tex.png"))
            assertNull(resolveSafeSiblingFile(sub, "../secret.bin"))
            assertNull(resolveSafeSiblingFile(sub, "..%2Fsecret.bin"))
            assertNull(resolveSafeSiblingFile(sub, secret.absolutePath))
            assertTrue(isOffModel("poly.coff"))
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun `OFF and PLY parsers reject absurd vertex counts before allocating`() {
        val maliciousOff = "OFF\n500000000 1 0\n".toByteArray(Charsets.UTF_8)
        assertThrows(IllegalArgumentException::class.java) { parseOffBytes(maliciousOff) }

        val maliciousPly = """
            ply
            format ascii 1.0
            element vertex 500000000
            property float x
            property float y
            property float z
            end_header
        """.trimIndent().toByteArray(Charsets.UTF_8)
        assertThrows(IllegalArgumentException::class.java) { parsePlyBytes(maliciousPly) }
    }

    @Test
    fun `parseThreeMfBytes supports Production Extension p_path, centimeter units, and mirrored winding`() {
        val rootXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <model unit="centimeter" xmlns="http://schemas.microsoft.com/3dmanufacturing/core/2015/02"
                   xmlns:p="http://schemas.microsoft.com/3dmanufacturing/production/2015/06">
              <resources>
                <object id="10" type="model">
                  <components>
                    <component p:path="/3D/Objects/part1.model" objectid="1" transform="-1 0 0 0 1 0 0 0 1 0 0 0" />
                  </components>
                </object>
              </resources>
              <build>
                <item objectid="10" />
              </build>
            </model>
        """.trimIndent()

        val partXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <model unit="centimeter" xmlns="http://schemas.microsoft.com/3dmanufacturing/core/2015/02">
              <resources>
                <object id="1" type="model">
                  <mesh>
                    <vertices>
                      <vertex x="0" y="0" z="0" />
                      <vertex x="2" y="0" z="0" />
                      <vertex x="0" y="3" z="0" />
                    </vertices>
                    <triangles>
                      <triangle v1="0" v2="1" v3="2" />
                    </triangles>
                  </mesh>
                </object>
              </resources>
            </model>
        """.trimIndent()

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zip ->
            zip.putNextEntry(ZipEntry("3D/3dmodel.model"))
            zip.write(rootXml.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("3D/Objects/part1.model"))
            zip.write(partXml.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }

        val mesh = parseThreeMfBytes(baos.toByteArray(), targetUnits = 1.0f)
        assertEquals(1, mesh.triangleCount)
        // 2 cm x 3 cm scaled to mm -> 20 mm x 30 mm
        assertEquals(20f, mesh.rawSizeX, 0.01f)
        assertEquals(30f, mesh.rawSizeY, 0.01f)
        // Mirrored X transform flips winding so outward face normal remains +Z instead of inverted -Z
        assertEquals(1f, mesh.normals[2], 0.01f)
    }

    @Test
    fun `parseOffBytes preserves NOFF normals without mistaking them for RGB colors and rejects BINARY`() {
        val noff = """
            NOFF
            3 1 0
            0 0 0 0 0 1
            1 0 0 0 0 1
            0 1 0 0 0 1
            3 0 1 2
        """.trimIndent().toByteArray(Charsets.UTF_8)

        val mesh = parseOffBytes(noff)
        assertEquals(1, mesh.triangleCount)
        assertFalse(mesh.hasVertexColors)
        assertEquals(1f, mesh.normals[2], 0.001f)

        val binaryOff = "OFF BINARY\n3 1 0\n".toByteArray(Charsets.UTF_8)
        assertThrows(IllegalArgumentException::class.java) { parseOffBytes(binaryOff) }
    }

    @Test
    fun `normalizeMesh filters non-finite NaN triangles and buildGlb encodes linear material colors`() {
        val raw = ParsedMesh(
            positions = floatArrayOf(
                Float.NaN, 0f, 0f, 1f, 0f, 0f, 0f, 1f, 0f,
                0f, 0f, 0f, 2f, 0f, 0f, 0f, 2f, 0f
            ),
            normals = floatArrayOf(
                0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f,
                0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f
            ),
            triangleCount = 2
        )
        val normalized = normalizeMesh(raw)
        assertEquals(1, normalized.triangleCount)
        assertTrue(normalized.minBounds.all { it.isFinite() })
        assertTrue(normalized.maxBounds.all { it.isFinite() })

        val glb = buildGlbBufferFromMesh(normalized, MeshMaterialPreset.Clay, MeshRenderMode.Solid)
        glb.order(ByteOrder.LITTLE_ENDIAN)
        glb.position(12)
        val jsonLen = glb.int
        glb.int
        val json = String(ByteArray(jsonLen).also { glb.get(it) }, Charsets.UTF_8)
        // Clay sRGB R = 0.82 -> linear ~ 0.638 (not raw 0.820)
        assertTrue(json.contains("\"baseColorFactor\":[0.638"))
    }

    @Test
    fun `parsers handle UTF-8 BOM, tab separators, inline comments, and crossed PLY point clouds`() {
        val bomStl = "\uFEFFsolid test\nfacet\tnormal 0 0 1\nouter loop\nvertex 0 0 0\nvertex 1 0 0\nvertex 0 1 0\nendloop\nendfacet\nendsolid\n"
            .toByteArray(Charsets.UTF_8)
        assertEquals(1, parseStlBytes(bomStl).triangleCount)

        val bomObj = "\uFEFFv 0 0 0 # origin\nv 1 0 0\nv 0 1 0\nusemtl\tRed\nf 1 2 3 # tri\n".toByteArray(Charsets.UTF_8)
        val mtl = "\uFEFFnewmtl\tRed # paint\nKd 1.0 0.0 0.0\n".byteInputStream(Charsets.UTF_8)
        val objMesh = parseObjBytes(bomObj, materialColors = parseMtlStream(mtl))
        assertEquals(1, objMesh.triangleCount)
        assertTrue(objMesh.hasVertexColors)

        val cloudPly = """
            ply
            format ascii 1.0
            element vertex 2
            property float x
            property float y
            property float z
            property uchar diffuse_red
            property uchar diffuse_green
            property uchar diffuse_blue
            end_header
            0 0 0 255 0 0
            1 1 1 0 255 0
        """.trimIndent().toByteArray(Charsets.UTF_8)
        val cloudMesh = parsePlyBytes(cloudPly)
        assertTrue(cloudMesh.hasVertexColors)
        // Crossed dual-plane splats produce 2 triangles per point
        assertEquals(4, cloudMesh.triangleCount)
    }
}
