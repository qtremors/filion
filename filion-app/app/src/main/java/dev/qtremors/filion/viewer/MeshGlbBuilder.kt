package dev.qtremors.filion.viewer

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

internal const val MAX_RENDER_TRIANGLES = 150_000
private const val MAX_WIREFRAME_TRIANGLES = 45_000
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
    THREE_MF("3MF", "model/3mf"),
    OFF("OFF", "application/octet-stream")
}

enum class MeshRenderMode {
    Solid,
    Wireframe,
    SolidWire
}

enum class StudioLightPreset(
    val mainR: Float,
    val mainG: Float,
    val mainB: Float,
    val fillR: Float,
    val fillG: Float,
    val fillB: Float,
    val fillRatio: Float,
    val iblRatio: Float
) {
    Neutral(1.00f, 1.00f, 1.00f, 0.94f, 0.96f, 1.00f, 0.48f, 1.00f),
    Warm(1.00f, 0.92f, 0.80f, 0.86f, 0.90f, 1.00f, 0.45f, 0.95f),
    Cool(0.86f, 0.94f, 1.00f, 0.96f, 0.93f, 0.90f, 0.48f, 1.00f),
    Dramatic(1.00f, 0.98f, 0.94f, 0.68f, 0.76f, 0.90f, 0.16f, 0.55f)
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
 * Parsed, auto-centered, unit-normalized triangle mesh ready for glTF 2.0 GLB packaging,
 * alongside raw source bounding-box dimensions, surface area, and signed mesh volume.
 */
data class ParsedMesh(
    val positions: FloatArray,
    val normals: FloatArray,
    val colors: FloatArray? = null,
    val triangleCount: Int,
    val sourceTriangleCount: Int = triangleCount,
    val minBounds: FloatArray = floatArrayOf(-0.5f, -0.5f, -0.5f),
    val maxBounds: FloatArray = floatArrayOf(0.5f, 0.5f, 0.5f),
    val formatBadge: String = "STL",
    val rawSizeX: Float = 0f,
    val rawSizeY: Float = 0f,
    val rawSizeZ: Float = 0f,
    val surfaceAreaSqUnits: Float = 0f,
    val volumeCubicUnits: Float = 0f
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

fun isOffModel(displayName: String, mimeType: String? = null): Boolean {
    if (displayName.endsWith(".off", ignoreCase = true) ||
        displayName.endsWith(".coff", ignoreCase = true)
    ) return true
    val lower = mimeType?.lowercase(Locale.US).orEmpty()
    return lower == "model/off" || lower == "application/off"
}

fun detectModelFormat(displayName: String, mimeType: String? = null): ModelFormat? = when {
    isGlbModel(displayName, mimeType) -> ModelFormat.GLB
    isGltfModel(displayName, mimeType) -> ModelFormat.GLTF
    isStlModel(displayName, mimeType) -> ModelFormat.STL
    isObjModel(displayName, mimeType) -> ModelFormat.OBJ
    isPlyModel(displayName, mimeType) -> ModelFormat.PLY
    isThreeMfModel(displayName, mimeType) -> ModelFormat.THREE_MF
    isOffModel(displayName, mimeType) -> ModelFormat.OFF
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

/**
 * Lightweight primitive int list to avoid boxed ArrayList<Int> overhead on large meshes.
 */
internal class IntList(initialCapacity: Int = 256) {
    private var data = IntArray(initialCapacity.coerceAtLeast(16))
    var size: Int = 0
        private set

    fun add(value: Int) {
        if (size >= data.size) {
            data = data.copyOf(data.size * 2)
        }
        data[size++] = value
    }

    fun add3(a: Int, b: Int, c: Int) {
        if (size + 3 > data.size) {
            val next = maxOf(data.size * 2, size + 3)
            data = data.copyOf(next)
        }
        data[size++] = a
        data[size++] = b
        data[size++] = c
    }

    fun isNotEmpty(): Boolean = size > 0

    operator fun get(index: Int): Int = data[index]

    fun toIntArray(): IntArray = if (size == data.size) data else data.copyOf(size)
}

internal fun splitWhitespace(line: String): List<String> {
    val result = ArrayList<String>(8)
    var start = -1
    for (i in line.indices) {
        val ws = line[i] <= ' '
        if (!ws && start == -1) {
            start = i
        } else if (ws && start != -1) {
            result.add(line.substring(start, i))
            start = -1
        }
    }
    if (start != -1) {
        result.add(line.substring(start))
    }
    return result
}

internal val DEFAULT_MESH_COLOR_LINEAR_R: Float = srgbToLinear(0.74f)
internal val DEFAULT_MESH_COLOR_LINEAR_G: Float = srgbToLinear(0.78f)
internal val DEFAULT_MESH_COLOR_LINEAR_B: Float = srgbToLinear(0.84f)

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
    // Strip any triangles with non-finite (NaN / Infinity) coordinates so bounds & glTF accessors stay valid
    var cleanPositions = raw.positions
    var cleanNormals = raw.normals
    var cleanColors = raw.colors
    var cleanTriCount = raw.triangleCount
    var hasNonFinite = false
    for (k in 0 until minOf(cleanPositions.size, cleanTriCount * 9)) {
        if (!cleanPositions[k].isFinite()) {
            hasNonFinite = true
            break
        }
    }
    if (hasNonFinite) {
        val keptPos = FloatArray(cleanTriCount * 9)
        val keptNorm = FloatArray(cleanTriCount * 9)
        val hasCol = raw.hasVertexColors
        val keptCol = if (hasCol) FloatArray(cleanTriCount * 9) else null
        var dstTri = 0
        for (tri in 0 until cleanTriCount) {
            val base = tri * 9
            if (base + 8 >= cleanPositions.size) break
            var finite = true
            for (o in 0 until 9) {
                if (!cleanPositions[base + o].isFinite()) {
                    finite = false
                    break
                }
            }
            if (!finite) continue
            val dst = dstTri * 9
            System.arraycopy(cleanPositions, base, keptPos, dst, 9)
            if (base + 8 < cleanNormals.size) {
                System.arraycopy(cleanNormals, base, keptNorm, dst, 9)
            }
            if (keptCol != null && cleanColors != null && base + 8 < cleanColors.size) {
                System.arraycopy(cleanColors, base, keptCol, dst, 9)
            }
            dstTri++
        }
        require(dstTri > 0) { "Model contains no finite triangle vertices" }
        cleanPositions = keptPos.copyOf(dstTri * 9)
        cleanNormals = keptNorm.copyOf(dstTri * 9)
        cleanColors = keptCol?.copyOf(dstTri * 9)
        cleanTriCount = dstTri
    }

    // Sanitize any non-finite normals to unit +Y
    var nIdx = 0
    while (nIdx + 2 < cleanNormals.size) {
        if (!cleanNormals[nIdx].isFinite() || !cleanNormals[nIdx + 1].isFinite() || !cleanNormals[nIdx + 2].isFinite()) {
            cleanNormals[nIdx] = 0f
            cleanNormals[nIdx + 1] = 1f
            cleanNormals[nIdx + 2] = 0f
        }
        nIdx += 3
    }

    var minX = Float.POSITIVE_INFINITY
    var minY = Float.POSITIVE_INFINITY
    var minZ = Float.POSITIVE_INFINITY
    var maxX = Float.NEGATIVE_INFINITY
    var maxY = Float.NEGATIVE_INFINITY
    var maxZ = Float.NEGATIVE_INFINITY

    val pos = cleanPositions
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

    val rawSizeX = (maxX - minX).coerceAtLeast(0f)
    val rawSizeY = (maxY - minY).coerceAtLeast(0f)
    val rawSizeZ = (maxZ - minZ).coerceAtLeast(0f)
    val cx = (minX + maxX) * 0.5f
    val cy = (minY + maxY) * 0.5f
    val cz = (minZ + maxZ) * 0.5f

    // Compute raw surface area and signed tetrahedral volume relative to bounding-box center
    var totalArea = 0.0
    var signedVolume6 = 0.0
    var t = 0
    while (t + 8 < pos.size) {
        val x0 = (pos[t] - cx).toDouble()
        val y0 = (pos[t + 1] - cy).toDouble()
        val z0 = (pos[t + 2] - cz).toDouble()
        val x1 = (pos[t + 3] - cx).toDouble()
        val y1 = (pos[t + 4] - cy).toDouble()
        val z1 = (pos[t + 5] - cz).toDouble()
        val x2 = (pos[t + 6] - cx).toDouble()
        val y2 = (pos[t + 7] - cy).toDouble()
        val z2 = (pos[t + 8] - cz).toDouble()

        val ex1 = x1 - x0; val ey1 = y1 - y0; val ez1 = z1 - z0
        val ex2 = x2 - x0; val ey2 = y2 - y0; val ez2 = z2 - z0
        val crX = ey1 * ez2 - ez1 * ey2
        val crY = ez1 * ex2 - ex1 * ez2
        val crZ = ex1 * ey2 - ey1 * ex2
        totalArea += 0.5 * sqrt(crX * crX + crY * crY + crZ * crZ)

        val v12X = y1 * z2 - z1 * y2
        val v12Y = z1 * x2 - x1 * z2
        val v12Z = x1 * y2 - y1 * x2
        signedVolume6 += x0 * v12X + y0 * v12Y + z0 * v12Z
        t += 9
    }
    val volume = abs(signedVolume6 / 6.0).toFloat()

    val maxExtent = maxOf(rawSizeX, rawSizeY, rawSizeZ).coerceAtLeast(1e-6f)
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
        positions = cleanPositions,
        normals = cleanNormals,
        colors = cleanColors,
        triangleCount = cleanTriCount,
        minBounds = floatArrayOf(normMinX, normMinY, normMinZ),
        maxBounds = floatArrayOf(normMaxX, normMaxY, normMaxZ),
        rawSizeX = rawSizeX,
        rawSizeY = rawSizeY,
        rawSizeZ = rawSizeZ,
        surfaceAreaSqUnits = totalArea.toFloat().takeIf { it.isFinite() } ?: 0f,
        volumeCubicUnits = volume.takeIf { it.isFinite() } ?: 0f
    )
}

/**
 * Packages any [ParsedMesh] into a valid glTF 2.0 binary (.glb) direct [ByteBuffer] so Filament's
 * native version-matched gltfio Ubershader renders Solid, Wireframe, or Solid+Wireframe modes
 * with double-sided PBR lighting and optional per-vertex RGB COLOR_0 attributes.
 */
fun buildGlbBufferFromMesh(
    mesh: ParsedMesh,
    material: MeshMaterialPreset = MeshMaterialPreset.Slate,
    renderMode: MeshRenderMode = MeshRenderMode.Solid
): ByteBuffer = when (renderMode) {
    MeshRenderMode.Solid -> buildSolidGlbBuffer(mesh, material)
    MeshRenderMode.Wireframe -> buildWireframeGlbBuffer(mesh, material)
    MeshRenderMode.SolidWire -> buildSolidWithWireGlbBuffer(mesh, material)
}

private fun buildSolidGlbBuffer(mesh: ParsedMesh, material: MeshMaterialPreset): ByteBuffer {
    val vertexCount = mesh.triangleCount * 3
    val hasColors = mesh.hasVertexColors
    val posBytes = vertexCount * 3 * 4
    val normBytes = vertexCount * 3 * 4
    val colorBytes = if (hasColors) vertexCount * 3 * 4 else 0
    val binLength = posBytes + normBytes + colorBytes

    val minB = mesh.minBounds
    val maxB = mesh.maxBounds

    val baseR = if (hasColors) 1.0f else srgbToLinear(material.r)
    val baseG = if (hasColors) 1.0f else srgbToLinear(material.g)
    val baseB = if (hasColors) 1.0f else srgbToLinear(material.b)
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

    return packGlbChunks(json, binLength) { floatSlice ->
        floatSlice.put(mesh.positions, 0, vertexCount * 3)
        floatSlice.put(mesh.normals, 0, vertexCount * 3)
        if (hasColors && mesh.colors != null) {
            floatSlice.put(mesh.colors, 0, vertexCount * 3)
        }
    }
}

private fun extractWireEdgePositions(mesh: ParsedMesh, normalOffset: Float = 0f): FloatArray {
    val triCount = mesh.triangleCount
    val stride = if (triCount > MAX_WIREFRAME_TRIANGLES) {
        (triCount + MAX_WIREFRAME_TRIANGLES - 1) / MAX_WIREFRAME_TRIANGLES
    } else 1
    val keptTris = (triCount + stride - 1) / stride
    // 3 edges per triangle * 2 vertices per edge * 3 floats = 18 floats per triangle
    val lines = FloatArray(keptTris * 18)
    val pos = mesh.positions
    val norm = mesh.normals
    val useOffset = normalOffset != 0f && norm.size >= pos.size
    var dst = 0
    var t = 0
    while (t < triCount && dst + 18 <= lines.size) {
        val b = t * 9
        val x0 = if (useOffset) pos[b] + norm[b] * normalOffset else pos[b]
        val y0 = if (useOffset) pos[b + 1] + norm[b + 1] * normalOffset else pos[b + 1]
        val z0 = if (useOffset) pos[b + 2] + norm[b + 2] * normalOffset else pos[b + 2]
        val x1 = if (useOffset) pos[b + 3] + norm[b + 3] * normalOffset else pos[b + 3]
        val y1 = if (useOffset) pos[b + 4] + norm[b + 4] * normalOffset else pos[b + 4]
        val z1 = if (useOffset) pos[b + 5] + norm[b + 5] * normalOffset else pos[b + 5]
        val x2 = if (useOffset) pos[b + 6] + norm[b + 6] * normalOffset else pos[b + 6]
        val y2 = if (useOffset) pos[b + 7] + norm[b + 7] * normalOffset else pos[b + 7]
        val z2 = if (useOffset) pos[b + 8] + norm[b + 8] * normalOffset else pos[b + 8]
        // Edge 0-1
        lines[dst++] = x0; lines[dst++] = y0; lines[dst++] = z0
        lines[dst++] = x1; lines[dst++] = y1; lines[dst++] = z1
        // Edge 1-2
        lines[dst++] = x1; lines[dst++] = y1; lines[dst++] = z1
        lines[dst++] = x2; lines[dst++] = y2; lines[dst++] = z2
        // Edge 2-0
        lines[dst++] = x2; lines[dst++] = y2; lines[dst++] = z2
        lines[dst++] = x0; lines[dst++] = y0; lines[dst++] = z0
        t += stride
    }
    return if (dst == lines.size) lines else lines.copyOf(dst)
}

private fun computeBounds(positions: FloatArray): Pair<FloatArray, FloatArray> {
    var minX = Float.POSITIVE_INFINITY
    var minY = Float.POSITIVE_INFINITY
    var minZ = Float.POSITIVE_INFINITY
    var maxX = Float.NEGATIVE_INFINITY
    var maxY = Float.NEGATIVE_INFINITY
    var maxZ = Float.NEGATIVE_INFINITY
    var i = 0
    while (i + 2 < positions.size) {
        val x = positions[i]
        val y = positions[i + 1]
        val z = positions[i + 2]
        if (x < minX) minX = x
        if (y < minY) minY = y
        if (z < minZ) minZ = z
        if (x > maxX) maxX = x
        if (y > maxY) maxY = y
        if (z > maxZ) maxZ = z
        i += 3
    }
    if (!minX.isFinite()) {
        return floatArrayOf(0f, 0f, 0f) to floatArrayOf(0f, 0f, 0f)
    }
    return floatArrayOf(minX, minY, minZ) to floatArrayOf(maxX, maxY, maxZ)
}

private fun buildWireframeGlbBuffer(mesh: ParsedMesh, material: MeshMaterialPreset): ByteBuffer {
    val linePos = extractWireEdgePositions(mesh, normalOffset = 0f)
    val lineVertCount = linePos.size / 3
    val posBytes = linePos.size * 4
    val (minB, maxB) = computeBounds(linePos)
    val linR = srgbToLinear(material.r)
    val linG = srgbToLinear(material.g)
    val linB = srgbToLinear(material.b)

    val json = String.format(
        Locale.US,
        """{"asset":{"version":"2.0"},"scene":0,"scenes":[{"nodes":[0]}],"nodes":[{"mesh":0}],"materials":[{"pbrMetallicRoughness":{"baseColorFactor":[%.3f,%.3f,%.3f,1.0],"metallicFactor":0.0,"roughnessFactor":1.0},"emissiveFactor":[%.3f,%.3f,%.3f]}],"meshes":[{"primitives":[{"attributes":{"POSITION":0},"mode":1,"material":0}]}],"buffers":[{"byteLength":%d}],"bufferViews":[{"buffer":0,"byteOffset":0,"byteLength":%d,"target":34962}],"accessors":[{"bufferView":0,"componentType":5126,"count":%d,"type":"VEC3","min":[%.6f,%.6f,%.6f],"max":[%.6f,%.6f,%.6f]}]}""",
        linR, linG, linB,
        linR * 0.65f, linG * 0.65f, linB * 0.65f,
        posBytes,
        posBytes,
        lineVertCount,
        minB[0], minB[1], minB[2],
        maxB[0], maxB[1], maxB[2]
    )

    return packGlbChunks(json, posBytes) { floatSlice ->
        floatSlice.put(linePos)
    }
}

private fun buildSolidWithWireGlbBuffer(mesh: ParsedMesh, material: MeshMaterialPreset): ByteBuffer {
    val vertexCount = mesh.triangleCount * 3
    val hasColors = mesh.hasVertexColors
    val linePos = extractWireEdgePositions(mesh, normalOffset = 0.0015f)
    val lineVertCount = linePos.size / 3

    val posBytes = vertexCount * 3 * 4
    val normBytes = vertexCount * 3 * 4
    val colorBytes = if (hasColors) vertexCount * 3 * 4 else 0
    val wireBytes = linePos.size * 4
    val binLength = posBytes + normBytes + colorBytes + wireBytes

    val minB = mesh.minBounds
    val maxB = mesh.maxBounds
    val baseR = if (hasColors) 1.0f else srgbToLinear(material.r)
    val baseG = if (hasColors) 1.0f else srgbToLinear(material.g)
    val baseB = if (hasColors) 1.0f else srgbToLinear(material.b)
    val metallic = if (hasColors) 0.06f else material.metallic
    val roughness = if (hasColors) 0.58f else material.roughness

    val wireOffset = posBytes + normBytes + colorBytes
    val (wireMin, wireMax) = computeBounds(linePos)
    val wireMinX = wireMin[0]; val wireMinY = wireMin[1]; val wireMinZ = wireMin[2]
    val wireMaxX = wireMax[0]; val wireMaxY = wireMax[1]; val wireMaxZ = wireMax[2]

    val json = if (hasColors) {
        String.format(
            Locale.US,
            """{"asset":{"version":"2.0"},"scene":0,"scenes":[{"nodes":[0]}],"nodes":[{"mesh":0}],"materials":[{"pbrMetallicRoughness":{"baseColorFactor":[%.3f,%.3f,%.3f,1.0],"metallicFactor":%.3f,"roughnessFactor":%.3f},"doubleSided":true},{"pbrMetallicRoughness":{"baseColorFactor":[0.12,0.14,0.18,1.0],"metallicFactor":0.0,"roughnessFactor":1.0},"emissiveFactor":[0.08,0.10,0.14]}],"meshes":[{"primitives":[{"attributes":{"POSITION":0,"NORMAL":1,"COLOR_0":2},"material":0},{"attributes":{"POSITION":3},"mode":1,"material":1}]}],"buffers":[{"byteLength":%d}],"bufferViews":[{"buffer":0,"byteOffset":0,"byteLength":%d,"target":34962},{"buffer":0,"byteOffset":%d,"byteLength":%d,"target":34962},{"buffer":0,"byteOffset":%d,"byteLength":%d,"target":34962},{"buffer":0,"byteOffset":%d,"byteLength":%d,"target":34962}],"accessors":[{"bufferView":0,"componentType":5126,"count":%d,"type":"VEC3","min":[%.6f,%.6f,%.6f],"max":[%.6f,%.6f,%.6f]},{"bufferView":1,"componentType":5126,"count":%d,"type":"VEC3"},{"bufferView":2,"componentType":5126,"count":%d,"type":"VEC3"},{"bufferView":3,"componentType":5126,"count":%d,"type":"VEC3","min":[%.6f,%.6f,%.6f],"max":[%.6f,%.6f,%.6f]}]}""",
            baseR, baseG, baseB, metallic, roughness,
            binLength,
            posBytes,
            posBytes, normBytes,
            posBytes + normBytes, colorBytes,
            wireOffset, wireBytes,
            vertexCount, minB[0], minB[1], minB[2], maxB[0], maxB[1], maxB[2],
            vertexCount,
            vertexCount,
            lineVertCount, wireMinX, wireMinY, wireMinZ, wireMaxX, wireMaxY, wireMaxZ
        )
    } else {
        String.format(
            Locale.US,
            """{"asset":{"version":"2.0"},"scene":0,"scenes":[{"nodes":[0]}],"nodes":[{"mesh":0}],"materials":[{"pbrMetallicRoughness":{"baseColorFactor":[%.3f,%.3f,%.3f,1.0],"metallicFactor":%.3f,"roughnessFactor":%.3f},"doubleSided":true},{"pbrMetallicRoughness":{"baseColorFactor":[0.12,0.14,0.18,1.0],"metallicFactor":0.0,"roughnessFactor":1.0},"emissiveFactor":[0.08,0.10,0.14]}],"meshes":[{"primitives":[{"attributes":{"POSITION":0,"NORMAL":1},"material":0},{"attributes":{"POSITION":2},"mode":1,"material":1}]}],"buffers":[{"byteLength":%d}],"bufferViews":[{"buffer":0,"byteOffset":0,"byteLength":%d,"target":34962},{"buffer":0,"byteOffset":%d,"byteLength":%d,"target":34962},{"buffer":0,"byteOffset":%d,"byteLength":%d,"target":34962}],"accessors":[{"bufferView":0,"componentType":5126,"count":%d,"type":"VEC3","min":[%.6f,%.6f,%.6f],"max":[%.6f,%.6f,%.6f]},{"bufferView":1,"componentType":5126,"count":%d,"type":"VEC3"},{"bufferView":2,"componentType":5126,"count":%d,"type":"VEC3","min":[%.6f,%.6f,%.6f],"max":[%.6f,%.6f,%.6f]}]}""",
            baseR, baseG, baseB, metallic, roughness,
            binLength,
            posBytes,
            posBytes, normBytes,
            wireOffset, wireBytes,
            vertexCount, minB[0], minB[1], minB[2], maxB[0], maxB[1], maxB[2],
            vertexCount,
            lineVertCount, wireMinX, wireMinY, wireMinZ, wireMaxX, wireMaxY, wireMaxZ
        )
    }

    return packGlbChunks(json, binLength) { floatSlice ->
        floatSlice.put(mesh.positions, 0, vertexCount * 3)
        floatSlice.put(mesh.normals, 0, vertexCount * 3)
        if (hasColors && mesh.colors != null) {
            floatSlice.put(mesh.colors, 0, vertexCount * 3)
        }
        floatSlice.put(linePos)
    }
}

/**
 * Generates a lightweight glTF 2.0 `LINES` reference ground grid with red X and blue Z center axes.
 */
fun buildGroundGridGlbBuffer(
    extent: Float = 1.2f,
    divisions: Int = 12,
    yOffset: Float = -0.52f,
    isDarkBackdrop: Boolean = true
): ByteBuffer {
    val half = extent
    val step = (extent * 2f) / divisions.coerceAtLeast(2)
    val positions = FloatList((divisions + 1) * 12)
    val colors = FloatList((divisions + 1) * 12)

    val gridTint = srgbToLinear(if (isDarkBackdrop) 0.38f else 0.52f)
    val xAxisR = srgbToLinear(0.86f); val xAxisG = srgbToLinear(0.24f); val xAxisB = srgbToLinear(0.24f)
    val zAxisR = srgbToLinear(0.24f); val zAxisG = srgbToLinear(0.52f); val zAxisB = srgbToLinear(0.92f)
    val halfDiv = divisions / 2

    for (i in 0..divisions) {
        val coord = -half + i * step
        val isCenter = i == halfDiv

        // Line parallel to X (constant Z = coord)
        positions.add3(-half, yOffset, coord)
        positions.add3(half, yOffset, coord)
        if (isCenter) {
            // X-axis highlight (coral red, linear RGB)
            colors.add3(xAxisR, xAxisG, xAxisB)
            colors.add3(xAxisR, xAxisG, xAxisB)
        } else {
            colors.add3(gridTint, gridTint, gridTint)
            colors.add3(gridTint, gridTint, gridTint)
        }

        // Line parallel to Z (constant X = coord)
        positions.add3(coord, yOffset, -half)
        positions.add3(coord, yOffset, half)
        if (isCenter) {
            // Z-axis highlight (cobalt blue, linear RGB)
            colors.add3(zAxisR, zAxisG, zAxisB)
            colors.add3(zAxisR, zAxisG, zAxisB)
        } else {
            colors.add3(gridTint, gridTint, gridTint)
            colors.add3(gridTint, gridTint, gridTint)
        }
    }

    val posArr = positions.toFloatArray()
    val colArr = colors.toFloatArray()
    val vertCount = posArr.size / 3
    val posBytes = posArr.size * 4
    val colBytes = colArr.size * 4
    val binLength = posBytes + colBytes

    val json = String.format(
        Locale.US,
        """{"asset":{"version":"2.0"},"scene":0,"scenes":[{"nodes":[0]}],"nodes":[{"mesh":0}],"materials":[{"pbrMetallicRoughness":{"baseColorFactor":[1.0,1.0,1.0,1.0],"metallicFactor":0.0,"roughnessFactor":1.0},"emissiveFactor":[0.35,0.35,0.35]}],"meshes":[{"primitives":[{"attributes":{"POSITION":0,"COLOR_0":1},"mode":1,"material":0}]}],"buffers":[{"byteLength":%d}],"bufferViews":[{"buffer":0,"byteOffset":0,"byteLength":%d,"target":34962},{"buffer":0,"byteOffset":%d,"byteLength":%d,"target":34962}],"accessors":[{"bufferView":0,"componentType":5126,"count":%d,"type":"VEC3","min":[%.4f,%.4f,%.4f],"max":[%.4f,%.4f,%.4f]},{"bufferView":1,"componentType":5126,"count":%d,"type":"VEC3"}]}""",
        binLength,
        posBytes,
        posBytes, colBytes,
        vertCount,
        -half, yOffset, -half,
        half, yOffset, half,
        vertCount
    )

    return packGlbChunks(json, binLength) { floatSlice ->
        floatSlice.put(posArr)
        floatSlice.put(colArr)
    }
}

private inline fun packGlbChunks(
    json: String,
    binLength: Int,
    writeFloats: (java.nio.FloatBuffer) -> Unit
): ByteBuffer {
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
    writeFloats(floatSlice)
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

    private var cellCapacity = 16_384
    private var cellMask = cellCapacity - 1
    private var cellKeys = IntArray(cellCapacity) { -1 }
    private var cellValues = IntArray(cellCapacity)
    private var cellCount = 0

    private var vertCap = 16_384
    private var sumX = DoubleArray(vertCap)
    private var sumY = DoubleArray(vertCap)
    private var sumZ = DoubleArray(vertCap)
    private var vCounts = IntArray(vertCap)
    private var normX = FloatArray(vertCap)
    private var normY = FloatArray(vertCap)
    private var normZ = FloatArray(vertCap)

    private var triSetCap = 32_768
    private var triSetMask = triSetCap - 1
    private var triSetKeys = LongArray(triSetCap) { -1L }
    private var triSetSize = 0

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
                sumX[idx] += (x - minX).toDouble()
                sumY[idx] += (y - minY).toDouble()
                sumZ[idx] += (z - minZ).toDouble()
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
                sumX[idx] = (x - minX).toDouble()
                sumY[idx] = (y - minY).toDouble()
                sumZ[idx] = (z - minZ).toDouble()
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
        if (keptTriangles >= maxOutputTriangles) return
        if (!v0x.isFinite() || !v0y.isFinite() || !v0z.isFinite() ||
            !v1x.isFinite() || !v1y.isFinite() || !v1z.isFinite() ||
            !v2x.isFinite() || !v2y.isFinite() || !v2z.isFinite()
        ) return
        val k0 = cellKey(v0x, v0y, v0z)
        val k1 = cellKey(v1x, v1y, v1z)
        val k2 = cellKey(v2x, v2y, v2z)
        val i0 = getOrCreateCluster(k0, v0x, v0y, v0z)
        val i1 = getOrCreateCluster(k1, v1x, v1y, v1z)
        val i2 = getOrCreateCluster(k2, v2x, v2y, v2z)
        if (i0 == i1 || i1 == i2 || i0 == i2) return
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
        val avgX = FloatArray(cellCount)
        val avgY = FloatArray(cellCount)
        val avgZ = FloatArray(cellCount)
        for (i in 0 until cellCount) {
            val inv = 1.0 / vCounts[i].coerceAtLeast(1)
            avgX[i] = (minX.toDouble() + sumX[i] * inv).toFloat()
            avgY[i] = (minY.toDouble() + sumY[i] * inv).toFloat()
            avgZ[i] = (minZ.toDouble() + sumZ[i] * inv).toFloat()
        }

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
