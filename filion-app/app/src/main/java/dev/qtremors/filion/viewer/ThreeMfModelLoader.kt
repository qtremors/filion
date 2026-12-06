package dev.qtremors.filion.viewer

import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.zip.ZipInputStream

private data class ThreeMfMeshObject(
    val id: String,
    val vertices: FloatArray,
    val triIndices: IntArray,
    val triColorIds: IntArray?, // linear RGB packed or index into palette; null if uncolored
    val triColors: FloatArray?, // 3 linear RGB floats per triangle (if any colored)
    val defaultPid: String?,
    val defaultPindex: Int?
)

private data class ThreeMfComponentRef(
    val objectId: String,
    val path: String?, // optional Production Extension p:path
    val transform: FloatArray? // 12-float 3MF affine matrix [m00..m32]
)

private data class ThreeMfBuildItem(
    val objectId: String,
    val path: String?,
    val transform: FloatArray?
)

private data class ThreeMfDocument(
    val path: String,
    val unitScaleToMm: Float,
    val meshObjects: Map<String, ThreeMfMeshObject>,
    val componentObjects: Map<String, List<ThreeMfComponentRef>>,
    val buildItems: List<ThreeMfBuildItem>
)

private const val MAX_THREE_MF_UNCOMPRESSED_BYTES = 64L * 1024 * 1024

private fun normalizeArchivePath(path: String): String {
    val clean = path.trim().replace('\\', '/').lowercase()
    return if (clean.startsWith("/")) clean else "/$clean"
}

private fun parseUnitScaleToMm(unit: String?): Float = when (unit?.trim()?.lowercase()) {
    "micron" -> 0.001f
    "millimeter", null, "" -> 1.0f
    "centimeter" -> 10.0f
    "inch" -> 25.4f
    "foot" -> 304.8f
    "meter" -> 1000.0f
    else -> 1.0f
}

/**
 * Parses 3MF (3D Manufacturing Format ZIP + XML) bytes into a centered, unit-scaled [ParsedMesh].
 */
fun parseThreeMfBytes(bytes: ByteArray, targetUnits: Float = 1.0f): ParsedMesh {
    require(bytes.isNotEmpty()) { "3MF file is empty" }
    return parseThreeMfStream(ByteArrayInputStream(bytes), targetUnits)
}

/**
 * Streams a 3MF ZIP archive, parses all `.model` XML documents (supporting the 3MF Production
 * Extension `p:path` cross-file references), converts units to millimeters, handles mirrored
 * transforms, and extracts optional base materials / color groups.
 */
fun parseThreeMfStream(inputStream: InputStream, targetUnits: Float = 1.0f): ParsedMesh {
    val documents = LinkedHashMap<String, ThreeMfDocument>()
    var totalReadBytes = 0L

    ZipInputStream(BufferedInputStream(inputStream, 64 * 1024)).use { zip ->
        while (true) {
            val entry = zip.nextEntry ?: break
            val normPath = normalizeArchivePath(entry.name)
            if (!entry.isDirectory && normPath.endsWith(".model")) {
                val remaining = (MAX_THREE_MF_UNCOMPRESSED_BYTES - totalReadBytes).coerceAtLeast(1L)
                val xmlBytes = readStreamBounded(zip, remaining)
                totalReadBytes += xmlBytes.size
                documents[normPath] = parseThreeMfDocument(ByteArrayInputStream(xmlBytes), normPath)
            }
            zip.closeEntry()
        }
    }

    require(documents.isNotEmpty()) { "3MF archive does not contain a valid 3D model" }
    return assembleThreeMfDocuments(documents, targetUnits)
}

internal fun parseThreeMfModelXml(xmlStream: InputStream, targetUnits: Float = 1.0f): ParsedMesh {
    val doc = parseThreeMfDocument(xmlStream, "/3d/3dmodel.model")
    return assembleThreeMfDocuments(mapOf(doc.path to doc), targetUnits)
}

private fun parseThreeMfDocument(xmlStream: InputStream, docPath: String): ThreeMfDocument {
    val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }
    val parser = factory.newPullParser()
    parser.setInput(xmlStream, null)

    var unitScaleToMm = 1.0f
    // Palette map: groupId -> list of linear RGB float triples
    val palettes = mutableMapOf<String, MutableList<FloatArray>>()
    val meshObjects = LinkedHashMap<String, ThreeMfMeshObject>()
    val componentObjects = mutableMapOf<String, MutableList<ThreeMfComponentRef>>()
    val buildItems = mutableListOf<ThreeMfBuildItem>()

    var activePaletteId: String? = null
    var currentObjectId: String? = null
    var currentObjectPid: String? = null
    var currentObjectPindex: Int? = null
    var currentVerts: FloatList? = null
    var currentTris: IntList? = null
    var currentTriColors: FloatList? = null
    var currentHasColor = false

    fun getAttrAnyNamespace(localName: String): String? {
        for (i in 0 until parser.attributeCount) {
            if (parser.getAttributeName(i).equals(localName, ignoreCase = true)) {
                return parser.getAttributeValue(i)
            }
        }
        return null
    }

    var event = parser.eventType
    while (event != XmlPullParser.END_DOCUMENT) {
        when (event) {
            XmlPullParser.START_TAG -> {
                val tag = parser.name.lowercase()
                when (tag) {
                    "model" -> {
                        unitScaleToMm = parseUnitScaleToMm(parser.getAttributeValue(null, "unit"))
                    }
                    "basematerials", "colorgroup" -> {
                        val id = parser.getAttributeValue(null, "id")
                        if (id != null) {
                            activePaletteId = id
                            palettes.getOrPut(id) { mutableListOf() }
                        }
                    }
                    "base" -> {
                        val id = activePaletteId
                        val hex = parser.getAttributeValue(null, "displaycolor")
                        if (id != null && hex != null) {
                            palettes[id]?.add(parseHexColorToLinear(hex))
                        }
                    }
                    "color" -> {
                        val id = activePaletteId
                        val hex = parser.getAttributeValue(null, "color")
                        if (id != null && hex != null) {
                            palettes[id]?.add(parseHexColorToLinear(hex))
                        }
                    }
                    "object" -> {
                        currentObjectId = parser.getAttributeValue(null, "id")
                        currentObjectPid = parser.getAttributeValue(null, "pid")
                        currentObjectPindex = parser.getAttributeValue(null, "pindex")?.toIntOrNull()
                        currentVerts = null
                        currentTris = null
                        currentTriColors = null
                        currentHasColor = false
                    }
                    "mesh" -> {
                        currentVerts = FloatList(512)
                        currentTris = IntList(512)
                        currentTriColors = FloatList(512)
                    }
                    "vertex" -> {
                        val v = currentVerts
                        if (v != null) {
                            val x = parser.getAttributeValue(null, "x")?.toFloatOrNull() ?: 0f
                            val y = parser.getAttributeValue(null, "y")?.toFloatOrNull() ?: 0f
                            val z = parser.getAttributeValue(null, "z")?.toFloatOrNull() ?: 0f
                            v.add3(x, y, z)
                        }
                    }
                    "triangle" -> {
                        val tris = currentTris
                        val tColors = currentTriColors
                        if (tris != null && tColors != null) {
                            val v1 = parser.getAttributeValue(null, "v1")?.toIntOrNull()
                            val v2 = parser.getAttributeValue(null, "v2")?.toIntOrNull()
                            val v3 = parser.getAttributeValue(null, "v3")?.toIntOrNull()
                            if (v1 != null && v2 != null && v3 != null) {
                                tris.add3(v1, v2, v3)
                                val pid = parser.getAttributeValue(null, "pid") ?: currentObjectPid
                                val p1 = parser.getAttributeValue(null, "p1")?.toIntOrNull() ?: currentObjectPindex
                                val color = if (pid != null && p1 != null) palettes[pid]?.getOrNull(p1) else null
                                if (color != null) {
                                    currentHasColor = true
                                    tColors.add3(color[0], color[1], color[2])
                                } else {
                                    tColors.add3(
                                        DEFAULT_MESH_COLOR_LINEAR_R,
                                        DEFAULT_MESH_COLOR_LINEAR_G,
                                        DEFAULT_MESH_COLOR_LINEAR_B
                                    )
                                }
                            }
                        }
                    }
                    "component" -> {
                        val objId = currentObjectId
                        val targetId = parser.getAttributeValue(null, "objectid")
                        if (objId != null && targetId != null) {
                            val refPath = getAttrAnyNamespace("path")?.let { normalizeArchivePath(it) }
                            val xform = parseTransform(parser.getAttributeValue(null, "transform"))
                            componentObjects.getOrPut(objId) { mutableListOf() }
                                .add(ThreeMfComponentRef(targetId, refPath, xform))
                        }
                    }
                    "item" -> {
                        val targetId = parser.getAttributeValue(null, "objectid")
                        if (targetId != null) {
                            val refPath = getAttrAnyNamespace("path")?.let { normalizeArchivePath(it) }
                            buildItems.add(
                                ThreeMfBuildItem(
                                    objectId = targetId,
                                    path = refPath,
                                    transform = parseTransform(parser.getAttributeValue(null, "transform"))
                                )
                            )
                        }
                    }
                }
            }
            XmlPullParser.END_TAG -> {
                val tag = parser.name.lowercase()
                when (tag) {
                    "basematerials", "colorgroup" -> activePaletteId = null
                    "object" -> {
                        val id = currentObjectId
                        val verts = currentVerts
                        val tris = currentTris
                        if (id != null && verts != null && tris != null && tris.isNotEmpty()) {
                            meshObjects[id] = ThreeMfMeshObject(
                                id = id,
                                vertices = verts.toFloatArray(),
                                triIndices = tris.toIntArray(),
                                triColorIds = null,
                                triColors = if (currentHasColor) currentTriColors?.toFloatArray() else null,
                                defaultPid = currentObjectPid,
                                defaultPindex = currentObjectPindex
                            )
                        }
                        currentObjectId = null
                        currentVerts = null
                        currentTris = null
                        currentTriColors = null
                    }
                }
            }
        }
        event = parser.next()
    }

    return ThreeMfDocument(
        path = docPath,
        unitScaleToMm = unitScaleToMm,
        meshObjects = meshObjects,
        componentObjects = componentObjects,
        buildItems = buildItems
    )
}

private fun assembleThreeMfDocuments(
    documents: Map<String, ThreeMfDocument>,
    targetUnits: Float
): ParsedMesh {
    val rootDoc = documents["/3d/3dmodel.model"]
        ?: documents.values.firstOrNull { it.buildItems.isNotEmpty() }
        ?: documents.values.first()

    val outPositions = FloatList(2048)
    val outNormals = FloatList(2048)
    val outColors = FloatList(2048)
    var anyColors = false
    var sourceTriangles = 0
    var keptTriangles = 0

    fun emitObject(doc: ThreeMfDocument, objectId: String, transform: FloatArray?, depth: Int) {
        if (depth > 8) return
        val mesh = doc.meshObjects[objectId]
        if (mesh != null) {
            val vertCount = mesh.vertices.size / 3
            val triCount = mesh.triIndices.size / 3
            val hasObjColor = mesh.triColors != null
            if (hasObjColor) anyColors = true
            val unitScale = doc.unitScaleToMm
            val flipWinding = transform != null && matrix3x3Determinant(transform) < 0f

            for (t in 0 until triCount) {
                sourceTriangles++
                if (keptTriangles >= MAX_RENDER_TRIANGLES) continue
                val i0 = mesh.triIndices[t * 3]
                val i1 = mesh.triIndices[t * 3 + 1]
                val i2 = mesh.triIndices[t * 3 + 2]
                if (i0 !in 0 until vertCount || i1 !in 0 until vertCount || i2 !in 0 until vertCount) continue

                val p0 = applyTransform(mesh.vertices, i0 * 3, transform, unitScale)
                val pA = applyTransform(mesh.vertices, (if (flipWinding) i2 else i1) * 3, transform, unitScale)
                val pB = applyTransform(mesh.vertices, (if (flipWinding) i1 else i2) * 3, transform, unitScale)

                outPositions.add3(p0[0], p0[1], p0[2])
                outPositions.add3(pA[0], pA[1], pA[2])
                outPositions.add3(pB[0], pB[1], pB[2])

                val fn = computeFaceNormal(p0[0], p0[1], p0[2], pA[0], pA[1], pA[2], pB[0], pB[1], pB[2])
                outNormals.add3(fn[0], fn[1], fn[2])
                outNormals.add3(fn[0], fn[1], fn[2])
                outNormals.add3(fn[0], fn[1], fn[2])

                val cr = mesh.triColors?.getOrNull(t * 3) ?: DEFAULT_MESH_COLOR_LINEAR_R
                val cg = mesh.triColors?.getOrNull(t * 3 + 1) ?: DEFAULT_MESH_COLOR_LINEAR_G
                val cb = mesh.triColors?.getOrNull(t * 3 + 2) ?: DEFAULT_MESH_COLOR_LINEAR_B
                outColors.add3(cr, cg, cb)
                outColors.add3(cr, cg, cb)
                outColors.add3(cr, cg, cb)
                keptTriangles++
            }
        }
        val components = doc.componentObjects[objectId]
        if (components != null) {
            for (comp in components) {
                val targetDoc = if (comp.path != null) documents[comp.path] ?: doc else doc
                val combined = combineTransforms(comp.transform, transform)
                emitObject(targetDoc, comp.objectId, combined, depth + 1)
            }
        }
    }

    if (rootDoc.buildItems.isNotEmpty()) {
        for (item in rootDoc.buildItems) {
            val targetDoc = if (item.path != null) documents[item.path] ?: rootDoc else rootDoc
            emitObject(targetDoc, item.objectId, item.transform, 0)
        }
    } else {
        for (doc in documents.values) {
            for (id in doc.meshObjects.keys) {
                emitObject(doc, id, null, 0)
            }
        }
    }

    require(keptTriangles > 0) { "3MF model contains no triangles" }

    return normalizeMesh(
        ParsedMesh(
            positions = outPositions.toFloatArray(),
            normals = outNormals.toFloatArray(),
            colors = if (anyColors) outColors.toFloatArray() else null,
            triangleCount = keptTriangles,
            sourceTriangleCount = sourceTriangles,
            formatBadge = "3MF"
        ),
        targetUnits
    )
}

private fun parseHexColorToLinear(hex: String): FloatArray {
    val clean = hex.trim().removePrefix("#")
    if (clean.length < 6) {
        return floatArrayOf(DEFAULT_MESH_COLOR_LINEAR_R, DEFAULT_MESH_COLOR_LINEAR_G, DEFAULT_MESH_COLOR_LINEAR_B)
    }
    val r = clean.substring(0, 2).toIntOrNull(16) ?: 188
    val g = clean.substring(2, 4).toIntOrNull(16) ?: 199
    val b = clean.substring(4, 6).toIntOrNull(16) ?: 214
    return floatArrayOf(
        srgbToLinear(r / 255f),
        srgbToLinear(g / 255f),
        srgbToLinear(b / 255f)
    )
}

private fun parseTransform(raw: String?): FloatArray? {
    if (raw.isNullOrBlank()) return null
    val nums = splitWhitespace(raw.trim()).mapNotNull { it.toFloatOrNull() }
    return if (nums.size == 12) nums.toFloatArray() else null
}

private fun matrix3x3Determinant(m: FloatArray): Float {
    return m[0] * (m[4] * m[8] - m[5] * m[7]) -
        m[1] * (m[3] * m[8] - m[5] * m[6]) +
        m[2] * (m[3] * m[7] - m[4] * m[6])
}

private fun applyTransform(verts: FloatArray, offset: Int, m: FloatArray?, unitScale: Float): FloatArray {
    val x = verts[offset]
    val y = verts[offset + 1]
    val z = verts[offset + 2]
    if (m == null) return floatArrayOf(x * unitScale, y * unitScale, z * unitScale)
    return floatArrayOf(
        (x * m[0] + y * m[3] + z * m[6] + m[9]) * unitScale,
        (x * m[1] + y * m[4] + z * m[7] + m[10]) * unitScale,
        (x * m[2] + y * m[5] + z * m[8] + m[11]) * unitScale
    )
}

private fun combineTransforms(local: FloatArray?, parent: FloatArray?): FloatArray? {
    if (local == null) return parent
    if (parent == null) return local
    val out = FloatArray(12)
    // Multiply row-vector 4x3 affine matrices: out = local * parent
    for (row in 0 until 3) {
        val a0 = local[row * 3]
        val a1 = local[row * 3 + 1]
        val a2 = local[row * 3 + 2]
        out[row * 3] = a0 * parent[0] + a1 * parent[3] + a2 * parent[6]
        out[row * 3 + 1] = a0 * parent[1] + a1 * parent[4] + a2 * parent[7]
        out[row * 3 + 2] = a0 * parent[2] + a1 * parent[5] + a2 * parent[8]
    }
    val tx = local[9]; val ty = local[10]; val tz = local[11]
    out[9] = tx * parent[0] + ty * parent[3] + tz * parent[6] + parent[9]
    out[10] = tx * parent[1] + ty * parent[4] + tz * parent[7] + parent[10]
    out[11] = tx * parent[2] + ty * parent[5] + tz * parent[8] + parent[11]
    return out
}
