package dev.qtremors.filion.viewer

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import kotlin.math.pow
import kotlin.math.sqrt

internal const val MAX_RENDER_TRIANGLES = 150_000
private const val GLB_MAGIC = 0x46546C67 // "glTF"
private const val GLB_VERSION = 2
private const val GLB_CHUNK_JSON = 0x4E4F534A // "JSON"
private const val GLB_CHUNK_BIN = 0x004E4942 // "BIN\0"

enum class ModelFormat(val badge: String, val defaultMimeType: String) {
    GLB("GLB", "model/gltf-binary"),
    GLTF("GLTF", "model/gltf+json"),
    STL("STL", "model/stl"),
    OBJ("OBJ", "model/obj"),
    PLY("PLY", "application/octet-stream"),
    THREE_MF("3MF", "model/3mf")
}

enum class MeshMaterialPreset(
    val r: Float,
    val g: Float,
    val b: Float,
    val metallic: Float,
    val roughness: Float,
    val swatchArgb: Long
) {
    Slate(0.74f, 0.78f, 0.84f, 0.12f, 0.50f, 0xFFBAC6D6),
    Clay(0.82f, 0.56f, 0.44f, 0.02f, 0.78f, 0xFFD18F70),
    Bronze(0.78f, 0.58f, 0.36f, 0.72f, 0.36f, 0xFFC7945C),
    Mint(0.48f, 0.78f, 0.68f, 0.08f, 0.48f, 0xFF7AC7AD),
    Chalk(0.92f, 0.92f, 0.90f, 0.00f, 0.85f, 0xFFEBEBE6)
}

/**
 * Parsed, auto-centered, unit-normalized triangle mesh ready for glTF 2.0 GLB packaging.
 */
data class ParsedMesh(
    val positions: FloatArray,
    val normals: FloatArray,
    val colors: FloatArray? = null,
    val triangleCount: Int,
    val sourceTriangleCount: Int = triangleCount,
    val minBounds: FloatArray = floatArrayOf(-0.5f, -0.5f, -0.5f),
    val maxBounds: FloatArray = floatArrayOf(0.5f, 0.5f, 0.5f),
    val formatBadge: String = "STL"
) {
    val hasVertexColors: Boolean get() = colors != null && colors.size >= triangleCount * 9
}

typealias ParsedStlMesh = ParsedMesh

fun isGlbModel(displayName: String, mimeType: String? = null): Boolean {
    if (displayName.endsWith(".glb", ignoreCase = true)) return true
    val lower = mimeType?.lowercase(Locale.US).orEmpty()
    return lower == "model/gltf-binary"
}

fun isGltfModel(displayName: String, mimeType: String? = null): Boolean {
    if (displayName.endsWith(".gltf", ignoreCase = true)) return true
    val lower = mimeType?.lowercase(Locale.US).orEmpty()
    return lower == "model/gltf+json"
}

fun isStlModel(displayName: String, mimeType: String? = null): Boolean {
    if (displayName.endsWith(".stl", ignoreCase = true)) return true
    val lower = mimeType?.lowercase(Locale.US).orEmpty()
    return lower == "model/stl" || lower == "application/sla" || lower == "application/vnd.ms-pki.stl"
}

fun isObjModel(displayName: String, mimeType: String? = null): Boolean {
    if (displayName.endsWith(".obj", ignoreCase = true)) return true
    val lower = mimeType?.lowercase(Locale.US).orEmpty()
    return lower == "model/obj" || lower == "text/plain+obj" || lower == "application/x-tgif"
}

fun isPlyModel(displayName: String, mimeType: String? = null): Boolean {
    if (displayName.endsWith(".ply", ignoreCase = true)) return true
    val lower = mimeType?.lowercase(Locale.US).orEmpty()
    return lower == "model/ply" || lower == "application/ply"
}

fun isThreeMfModel(displayName: String, mimeType: String? = null): Boolean {
    if (displayName.endsWith(".3mf", ignoreCase = true)) return true
    val lower = mimeType?.lowercase(Locale.US).orEmpty()
    return lower == "model/3mf" || lower == "application/vnd.ms-package.3dmanufacturing-3dmodel+xml"
}

fun detectModelFormat(displayName: String, mimeType: String? = null): ModelFormat? = when {
    isGlbModel(displayName, mimeType) -> ModelFormat.GLB
    isGltfModel(displayName, mimeType) -> ModelFormat.GLTF
    isStlModel(displayName, mimeType) -> ModelFormat.STL
    isObjModel(displayName, mimeType) -> ModelFormat.OBJ
    isPlyModel(displayName, mimeType) -> ModelFormat.PLY
    isThreeMfModel(displayName, mimeType) -> ModelFormat.THREE_MF
    else -> null
}

fun isSupportedModelFile(displayName: String, mimeType: String? = null): Boolean =
    detectModelFormat(displayName, mimeType) != null

fun modelFormatBadge(displayName: String, mimeType: String? = null): String =
    detectModelFormat(displayName, mimeType)?.badge ?: "GLB"

fun resolveModelMimeType(displayName: String, existingMimeType: String? = null): String {
    if (!existingMimeType.isNullOrBlank() &&
        !existingMimeType.equals("application/octet-stream", ignoreCase = true)
    ) {
        return existingMimeType
    }
    return detectModelFormat(displayName, existingMimeType)?.defaultMimeType ?: "model/gltf-binary"
}

/**
 * Lightweight primitive float list to avoid boxed ArrayList<Float> overhead on large meshes.
 */
internal class FloatList(initialCapacity: Int = 256) {
    private var data = FloatArray(initialCapacity.coerceAtLeast(16))
    var size: Int = 0
        private set

    fun add(value: Float) {
        if (size >= data.size) {
            data = data.copyOf(data.size * 2)
        }
        data[size++] = value
    }

    fun add3(a: Float, b: Float, c: Float) {
        if (size + 3 > data.size) {
            val next = maxOf(data.size * 2, size + 3)
            data = data.copyOf(next)
        }
        data[size++] = a
        data[size++] = b
        data[size++] = c
    }

    operator fun get(index: Int): Float = data[index]

    fun toFloatArray(): FloatArray = if (size == data.size) data else data.copyOf(size)
}

internal fun computeFaceNormal(
    v0x: Float, v0y: Float, v0z: Float,
    v1x: Float, v1y: Float, v1z: Float,
    v2x: Float, v2y: Float, v2z: Float
): FloatArray {
    val ax = v1x - v0x
    val ay = v1y - v0y
    val az = v1z - v0z
    val bx = v2x - v0x
    val by = v2y - v0y
    val bz = v2z - v0z
    val nx = ay * bz - az * by
    val ny = az * bx - ax * bz
    val nz = ax * by - ay * bx
    val len = sqrt(nx * nx + ny * ny + nz * nz)
    return if (len > 1e-6f && len.isFinite()) {
        floatArrayOf(nx / len, ny / len, nz / len)
    } else {
        floatArrayOf(0f, 1f, 0f)
    }
}

internal fun srgbToLinear(c: Float): Float {
    val clamped = c.coerceIn(0f, 1f)
    return if (clamped <= 0.04045f) {
        clamped / 12.92f
    } else {
        ((clamped + 0.055f) / 1.055f).toDouble().pow(2.4).toFloat()
    }
}

internal fun normalizeMesh(raw: ParsedMesh, targetUnits: Float = 1.0f): ParsedMesh {
    var minX = Float.POSITIVE_INFINITY
    var minY = Float.POSITIVE_INFINITY
    var minZ = Float.POSITIVE_INFINITY
    var maxX = Float.NEGATIVE_INFINITY
    var maxY = Float.NEGATIVE_INFINITY
    var maxZ = Float.NEGATIVE_INFINITY

    val pos = raw.positions
    var i = 0
    while (i + 2 < pos.size) {
        val x = pos[i]
        val y = pos[i + 1]
        val z = pos[i + 2]
        if (x < minX) minX = x
        if (y < minY) minY = y
        if (z < minZ) minZ = z
        if (x > maxX) maxX = x
        if (y > maxY) maxY = y
        if (z > maxZ) maxZ = z
        i += 3
    }

    val cx = (minX + maxX) * 0.5f
    val cy = (minY + maxY) * 0.5f
    val cz = (minZ + maxZ) * 0.5f
    val maxExtent = maxOf(maxX - minX, maxY - minY, maxZ - minZ).coerceAtLeast(1e-6f)
    val scale = targetUnits / maxExtent

    var normMinX = Float.POSITIVE_INFINITY
    var normMinY = Float.POSITIVE_INFINITY
    var normMinZ = Float.POSITIVE_INFINITY
    var normMaxX = Float.NEGATIVE_INFINITY
    var normMaxY = Float.NEGATIVE_INFINITY
    var normMaxZ = Float.NEGATIVE_INFINITY

    i = 0
    while (i + 2 < pos.size) {
        val nx = (pos[i] - cx) * scale
        val ny = (pos[i + 1] - cy) * scale
        val nz = (pos[i + 2] - cz) * scale
        pos[i] = nx
        pos[i + 1] = ny
        pos[i + 2] = nz
        if (nx < normMinX) normMinX = nx
        if (ny < normMinY) normMinY = ny
        if (nz < normMinZ) normMinZ = nz
        if (nx > normMaxX) normMaxX = nx
        if (ny > normMaxY) normMaxY = ny
        if (nz > normMaxZ) normMaxZ = nz
        i += 3
    }

    return raw.copy(
        minBounds = floatArrayOf(normMinX, normMinY, normMinZ),
        maxBounds = floatArrayOf(normMaxX, normMaxY, normMaxZ)
    )
}

/**
 * Packages any [ParsedMesh] into a valid glTF 2.0 binary (.glb) direct [ByteBuffer] so Filament's
 * native version-matched gltfio Ubershader renders it with double-sided PBR lighting and optional
 * per-vertex RGB COLOR_0 attributes.
 */
fun buildGlbBufferFromMesh(
    mesh: ParsedMesh,
    material: MeshMaterialPreset = MeshMaterialPreset.Slate
): ByteBuffer {
    val vertexCount = mesh.triangleCount * 3
    val hasColors = mesh.hasVertexColors
    val posBytes = vertexCount * 3 * 4
    val normBytes = vertexCount * 3 * 4
    val colorBytes = if (hasColors) vertexCount * 3 * 4 else 0
    val binLength = posBytes + normBytes + colorBytes

    val minB = mesh.minBounds
    val maxB = mesh.maxBounds

    val baseR = if (hasColors) 1.0f else material.r
    val baseG = if (hasColors) 1.0f else material.g
    val baseB = if (hasColors) 1.0f else material.b
    val metallic = if (hasColors) 0.06f else material.metallic
    val roughness = if (hasColors) 0.58f else material.roughness

    val json = if (hasColors) {
        String.format(
            Locale.US,
            """{"asset":{"version":"2.0"},"scene":0,"scenes":[{"nodes":[0]}],"nodes":[{"mesh":0}],"materials":[{"pbrMetallicRoughness":{"baseColorFactor":[%.3f,%.3f,%.3f,1.0],"metallicFactor":%.3f,"roughnessFactor":%.3f},"doubleSided":true}],"meshes":[{"primitives":[{"attributes":{"POSITION":0,"NORMAL":1,"COLOR_0":2},"material":0}]}],"buffers":[{"byteLength":%d}],"bufferViews":[{"buffer":0,"byteOffset":0,"byteLength":%d,"target":34962},{"buffer":0,"byteOffset":%d,"byteLength":%d,"target":34962},{"buffer":0,"byteOffset":%d,"byteLength":%d,"target":34962}],"accessors":[{"bufferView":0,"componentType":5126,"count":%d,"type":"VEC3","min":[%.6f,%.6f,%.6f],"max":[%.6f,%.6f,%.6f]},{"bufferView":1,"componentType":5126,"count":%d,"type":"VEC3"},{"bufferView":2,"componentType":5126,"count":%d,"type":"VEC3"}]}""",
            baseR, baseG, baseB, metallic, roughness,
            binLength,
            posBytes,
            posBytes, normBytes,
            posBytes + normBytes, colorBytes,
            vertexCount,
            minB[0], minB[1], minB[2],
            maxB[0], maxB[1], maxB[2],
            vertexCount,
            vertexCount
        )
    } else {
        String.format(
            Locale.US,
            """{"asset":{"version":"2.0"},"scene":0,"scenes":[{"nodes":[0]}],"nodes":[{"mesh":0}],"materials":[{"pbrMetallicRoughness":{"baseColorFactor":[%.3f,%.3f,%.3f,1.0],"metallicFactor":%.3f,"roughnessFactor":%.3f},"doubleSided":true}],"meshes":[{"primitives":[{"attributes":{"POSITION":0,"NORMAL":1},"material":0}]}],"buffers":[{"byteLength":%d}],"bufferViews":[{"buffer":0,"byteOffset":0,"byteLength":%d,"target":34962},{"buffer":0,"byteOffset":%d,"byteLength":%d,"target":34962}],"accessors":[{"bufferView":0,"componentType":5126,"count":%d,"type":"VEC3","min":[%.6f,%.6f,%.6f],"max":[%.6f,%.6f,%.6f]},{"bufferView":1,"componentType":5126,"count":%d,"type":"VEC3"}]}""",
            baseR, baseG, baseB, metallic, roughness,
            binLength,
            posBytes,
            posBytes, normBytes,
            vertexCount,
            minB[0], minB[1], minB[2],
            maxB[0], maxB[1], maxB[2],
            vertexCount
        )
    }

    val jsonBytes = json.toByteArray(Charsets.UTF_8)
    val jsonPaddedLen = (jsonBytes.size + 3) and 3.inv()
    val totalLength = 12 + 8 + jsonPaddedLen + 8 + binLength

    val glb = ByteBuffer.allocateDirect(totalLength).order(ByteOrder.LITTLE_ENDIAN)
    glb.putInt(GLB_MAGIC)
    glb.putInt(GLB_VERSION)
    glb.putInt(totalLength)

    glb.putInt(jsonPaddedLen)
    glb.putInt(GLB_CHUNK_JSON)
    glb.put(jsonBytes)
    for (p in jsonBytes.size until jsonPaddedLen) {
        glb.put(0x20.toByte())
    }

    glb.putInt(binLength)
    glb.putInt(GLB_CHUNK_BIN)
    val floatSlice = glb.slice().order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
    floatSlice.put(mesh.positions, 0, vertexCount * 3)
    floatSlice.put(mesh.normals, 0, vertexCount * 3)
    if (hasColors && mesh.colors != null) {
        floatSlice.put(mesh.colors, 0, vertexCount * 3)
    }
    glb.position(0)
    glb.limit(totalLength)
    return glb
}

/**
 * Compact open-addressing 3D vertex-grid clusterer (Rossignac-Borrel simplification).
 * Collapses vertices inside each 3D grid cell to their averaged position, discards degenerate
 * sub-cell triangles, and deduplicates identical cell triangles so multi-million-triangle meshes
 * simplify into a solid, crack-free surface within [MAX_RENDER_TRIANGLES].
 */
internal class VertexGridClusterer(
    private val minX: Float,
    private val minY: Float,
    private val minZ: Float,
    maxX: Float,
    maxY: Float,
    maxZ: Float,
    private val gridResolution: Int = 112,
    private val maxOutputTriangles: Int = MAX_RENDER_TRIANGLES
) {
    private val invScaleX: Float
    private val invScaleY: Float
    private val invScaleZ: Float

    // Cell hash table: maps packed 3D cell key (non-negative) -> compact vertex index
    private var cellCapacity = 16_384
    private var cellMask = cellCapacity - 1
    private var cellKeys = IntArray(cellCapacity) { -1 }
    private var cellValues = IntArray(cellCapacity)
    private var cellCount = 0

    // Per-cluster vertex accumulators
    private var vertCap = 16_384
    private var sumX = FloatArray(vertCap)
    private var sumY = FloatArray(vertCap)
    private var sumZ = FloatArray(vertCap)
    private var vCounts = IntArray(vertCap)
    private var normX = FloatArray(vertCap)
    private var normY = FloatArray(vertCap)
    private var normZ = FloatArray(vertCap)

    // Deduplicated cell-triangle hash set (stores packed sorted 21-bit vertex indices)
    private var triSetCap = 32_768
    private var triSetMask = triSetCap - 1
    private var triSetKeys = LongArray(triSetCap) { -1L }
    private var triSetSize = 0

    // Output indexed triangles (3 vertex indices per triangle)
    private var triCap = 16_384
    private var triIndices = IntArray(triCap * 3)
    var keptTriangles: Int = 0
        private set

    init {
        val maxSpan = maxOf(maxX - minX, maxY - minY, maxZ - minZ).coerceAtLeast(1e-6f)
        val scale = gridResolution.toFloat() / maxSpan
        invScaleX = scale
        invScaleY = scale
        invScaleZ = scale
    }

    private fun cellKey(x: Float, y: Float, z: Float): Int {
        val gx = ((x - minX) * invScaleX).toInt().coerceIn(0, gridResolution - 1)
        val gy = ((y - minY) * invScaleY).toInt().coerceIn(0, gridResolution - 1)
        val gz = ((z - minZ) * invScaleZ).toInt().coerceIn(0, gridResolution - 1)
        return (gx shl 16) or (gy shl 8) or gz
    }

    private fun getOrCreateCluster(key: Int, x: Float, y: Float, z: Float): Int {
        if ((cellCount + 1) * 10 >= cellCapacity * 7) {
            rehashCells()
        }
        var slot = mixInt(key) and cellMask
        while (true) {
            val existing = cellKeys[slot]
            if (existing == key) {
                val idx = cellValues[slot]
                sumX[idx] += x
                sumY[idx] += y
                sumZ[idx] += z
                vCounts[idx]++
                return idx
            }
            if (existing == -1) {
                val idx = cellCount++
                if (idx >= vertCap) {
                    val nextCap = vertCap * 2
                    sumX = sumX.copyOf(nextCap)
                    sumY = sumY.copyOf(nextCap)
                    sumZ = sumZ.copyOf(nextCap)
                    vCounts = vCounts.copyOf(nextCap)
                    normX = normX.copyOf(nextCap)
                    normY = normY.copyOf(nextCap)
                    normZ = normZ.copyOf(nextCap)
                    vertCap = nextCap
                }
                cellKeys[slot] = key
                cellValues[slot] = idx
                sumX[idx] = x
                sumY[idx] = y
                sumZ[idx] = z
                vCounts[idx] = 1
                return idx
            }
            slot = (slot + 1) and cellMask
        }
    }

    private fun rehashCells() {
        val newCap = cellCapacity * 2
        val newMask = newCap - 1
        val newKeys = IntArray(newCap) { -1 }
        val newVals = IntArray(newCap)
        for (i in 0 until cellCapacity) {
            val k = cellKeys[i]
            if (k != -1) {
                var slot = mixInt(k) and newMask
                while (newKeys[slot] != -1) {
                    slot = (slot + 1) and newMask
                }
                newKeys[slot] = k
                newVals[slot] = cellValues[i]
            }
        }
        cellCapacity = newCap
        cellMask = newMask
        cellKeys = newKeys
        cellValues = newVals
    }

    private fun addUniqueTriKey(i0: Int, i1: Int, i2: Int): Boolean {
        var a = i0
        var b = i1
        var c = i2
        if (a > b) { val t = a; a = b; b = t }
        if (b > c) { val t = b; b = c; c = t }
        if (a > b) { val t = a; a = b; b = t }
        val packed = (a.toLong() shl 42) or (b.toLong() shl 21) or c.toLong()

        if ((triSetSize + 1) * 10 >= triSetCap * 7) {
            rehashTriSet()
        }
        var slot = mixLong(packed) and triSetMask
        while (true) {
            val existing = triSetKeys[slot]
            if (existing == packed) return false
            if (existing == -1L) {
                triSetKeys[slot] = packed
                triSetSize++
                return true
            }
            slot = (slot + 1) and triSetMask
        }
    }

    private fun rehashTriSet() {
        val newCap = triSetCap * 2
        val newMask = newCap - 1
        val newKeys = LongArray(newCap) { -1L }
        for (i in 0 until triSetCap) {
            val k = triSetKeys[i]
            if (k != -1L) {
                var slot = mixLong(k) and newMask
                while (newKeys[slot] != -1L) {
                    slot = (slot + 1) and newMask
                }
                newKeys[slot] = k
            }
        }
        triSetCap = newCap
        triSetMask = newMask
        triSetKeys = newKeys
    }

    fun addTriangle(
        v0x: Float, v0y: Float, v0z: Float,
        v1x: Float, v1y: Float, v1z: Float,
        v2x: Float, v2y: Float, v2z: Float
    ) {
        val k0 = cellKey(v0x, v0y, v0z)
        val k1 = cellKey(v1x, v1y, v1z)
        val k2 = cellKey(v2x, v2y, v2z)
        val i0 = getOrCreateCluster(k0, v0x, v0y, v0z)
        val i1 = getOrCreateCluster(k1, v1x, v1y, v1z)
        val i2 = getOrCreateCluster(k2, v2x, v2y, v2z)
        if (i0 == i1 || i1 == i2 || i0 == i2) return
        if (keptTriangles >= maxOutputTriangles) return
        if (!addUniqueTriKey(i0, i1, i2)) return

        if (keptTriangles >= triCap) {
            val nextCap = minOf(triCap * 2, maxOutputTriangles)
            triIndices = triIndices.copyOf(nextCap * 3)
            triCap = nextCap
        }
        val base = keptTriangles * 3
        triIndices[base] = i0
        triIndices[base + 1] = i1
        triIndices[base + 2] = i2
        keptTriangles++
    }

    fun buildMesh(sourceTriangleCount: Int, formatBadge: String): ParsedMesh {
        // Compute representative averaged coordinates per cell
        val avgX = FloatArray(cellCount)
        val avgY = FloatArray(cellCount)
        val avgZ = FloatArray(cellCount)
        for (i in 0 until cellCount) {
            val inv = 1f / vCounts[i].coerceAtLeast(1)
            avgX[i] = sumX[i] * inv
            avgY[i] = sumY[i] * inv
            avgZ[i] = sumZ[i] * inv
        }

        // Accumulate area-weighted smooth normals per cell vertex
        for (t in 0 until keptTriangles) {
            val b = t * 3
            val i0 = triIndices[b]
            val i1 = triIndices[b + 1]
            val i2 = triIndices[b + 2]
            val ax = avgX[i1] - avgX[i0]
            val ay = avgY[i1] - avgY[i0]
            val az = avgZ[i1] - avgZ[i0]
            val bx = avgX[i2] - avgX[i0]
            val by = avgY[i2] - avgY[i0]
            val bz = avgZ[i2] - avgZ[i0]
            val nx = ay * bz - az * by
            val ny = az * bx - ax * bz
            val nz = ax * by - ay * bx
            normX[i0] += nx; normY[i0] += ny; normZ[i0] += nz
            normX[i1] += nx; normY[i1] += ny; normZ[i1] += nz
            normX[i2] += nx; normY[i2] += ny; normZ[i2] += nz
        }
        for (i in 0 until cellCount) {
            val len = sqrt(normX[i] * normX[i] + normY[i] * normY[i] + normZ[i] * normZ[i])
            if (len > 1e-6f && len.isFinite()) {
                normX[i] /= len
                normY[i] /= len
                normZ[i] /= len
            } else {
                normX[i] = 0f; normY[i] = 1f; normZ[i] = 0f
            }
        }

        val positions = FloatArray(keptTriangles * 9)
        val normals = FloatArray(keptTriangles * 9)
        for (t in 0 until keptTriangles) {
            val tb = t * 3
            val i0 = triIndices[tb]
            val i1 = triIndices[tb + 1]
            val i2 = triIndices[tb + 2]
            val pb = t * 9
            positions[pb] = avgX[i0]; positions[pb + 1] = avgY[i0]; positions[pb + 2] = avgZ[i0]
            positions[pb + 3] = avgX[i1]; positions[pb + 4] = avgY[i1]; positions[pb + 5] = avgZ[i1]
            positions[pb + 6] = avgX[i2]; positions[pb + 7] = avgY[i2]; positions[pb + 8] = avgZ[i2]
            normals[pb] = normX[i0]; normals[pb + 1] = normY[i0]; normals[pb + 2] = normZ[i0]
            normals[pb + 3] = normX[i1]; normals[pb + 4] = normY[i1]; normals[pb + 5] = normZ[i1]
            normals[pb + 6] = normX[i2]; normals[pb + 7] = normY[i2]; normals[pb + 8] = normZ[i2]
        }

        return ParsedMesh(
            positions = positions,
            normals = normals,
            triangleCount = keptTriangles,
            sourceTriangleCount = sourceTriangleCount,
            formatBadge = formatBadge
        )
    }

    private fun mixInt(x: Int): Int {
        var h = x
        h = h xor (h ushr 16)
        h *= 0x7feb352d
        h = h xor (h ushr 15)
        h *= -0x7b952a35
        return h xor (h ushr 16)
    }

    private fun mixLong(x: Long): Int {
        var h = x
        h = h xor (h ushr 33)
        h *= -0xae502812aa7333L
        h = h xor (h ushr 33)
        return h.toInt()
    }
}
