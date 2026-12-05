package dev.qtremors.filion.viewer

import android.content.Context
import android.net.Uri
import io.github.sceneview.loaders.ModelLoader
import io.github.sceneview.model.ModelInstance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import kotlin.math.sqrt

private const val BINARY_STL_HEADER_BYTES = 84
private const val BINARY_STL_TRIANGLE_BYTES = 50
private const val MAX_RENDER_TRIANGLES = 150_000
private const val STREAM_BUFFER_TRIANGLES = 1024
private const val GLB_MAGIC = 0x46546C67 // "glTF"
private const val GLB_VERSION = 2
private const val GLB_CHUNK_JSON = 0x4E4F534A // "JSON"
private const val GLB_CHUNK_BIN = 0x004E4942 // "BIN\0"

/**
 * Parsed, auto-centered and unit-normalized STL triangle mesh ready for glTF/GLB packaging.
 */
data class ParsedStlMesh(
    val positions: FloatArray,
    val normals: FloatArray,
    val triangleCount: Int,
    val sourceTriangleCount: Int = triangleCount,
    val minBounds: FloatArray = floatArrayOf(-0.5f, -0.5f, -0.5f),
    val maxBounds: FloatArray = floatArrayOf(0.5f, 0.5f, 0.5f)
)

fun isStlModel(displayName: String, mimeType: String? = null): Boolean {
    if (displayName.endsWith(".stl", ignoreCase = true)) return true
    val lower = mimeType?.lowercase().orEmpty()
    return lower == "model/stl" || lower == "application/sla" || lower == "application/vnd.ms-pki.stl"
}

fun isGlbModel(displayName: String, mimeType: String? = null): Boolean {
    if (displayName.endsWith(".glb", ignoreCase = true)) return true
    val lower = mimeType?.lowercase().orEmpty()
    return lower == "model/gltf-binary"
}

fun isSupportedModelFile(displayName: String, mimeType: String? = null): Boolean =
    isGlbModel(displayName, mimeType) || isStlModel(displayName, mimeType)

fun modelFormatBadge(displayName: String, mimeType: String? = null): String =
    if (isStlModel(displayName, mimeType)) "STL" else "GLB"

/**
 * Parses binary or ASCII STL bytes into centered, unit-scaled vertex positions and unit normals.
 */
fun parseStlBytes(bytes: ByteArray, targetUnits: Float = 1.0f): ParsedStlMesh {
    require(bytes.isNotEmpty()) { "STL file is empty" }
    return parseStlStream(
        inputStream = ByteArrayInputStream(bytes),
        knownByteSize = bytes.size.toLong(),
        targetUnits = targetUnits
    )
}

/**
 * Streams a binary or ASCII STL without loading the entire file into Java heap memory.
 * Very large binary STLs (> 150k triangles) are uniformly subsampled on the fly to prevent OOM.
 */
fun parseStlStream(
    inputStream: InputStream,
    knownByteSize: Long? = null,
    targetUnits: Float = 1.0f
): ParsedStlMesh {
    val buffered = BufferedInputStream(inputStream, 64 * 1024)
    buffered.mark(BINARY_STL_HEADER_BYTES + 16)
    val header = ByteArray(BINARY_STL_HEADER_BYTES)
    val headerRead = readFully(buffered, header, 0, BINARY_STL_HEADER_BYTES)

    val isBinary = if (headerRead == BINARY_STL_HEADER_BYTES) {
        val triCount = ByteBuffer.wrap(header, 80, 4).order(ByteOrder.LITTLE_ENDIAN).int
        val headerPrefix = String(header, 0, 5, Charsets.US_ASCII)
        val matchesKnownSize = knownByteSize != null &&
            triCount > 0 &&
            BINARY_STL_HEADER_BYTES.toLong() + triCount.toLong() * BINARY_STL_TRIANGLE_BYTES.toLong() == knownByteSize
        val looksAscii = headerPrefix.equals("solid", ignoreCase = true) && !matchesKnownSize && looksLikeAsciiHeader(header)
        triCount > 0 && (matchesKnownSize || !looksAscii)
    } else {
        false
    }

    val raw = if (isBinary) {
        val triCount = ByteBuffer.wrap(header, 80, 4).order(ByteOrder.LITTLE_ENDIAN).int
        parseBinaryStlStream(buffered, triCount)
    } else {
        buffered.reset()
        parseAsciiStlStream(buffered)
    }

    require(raw.triangleCount > 0) { "STL file contains no triangles" }
    return normalizeStlMesh(raw, targetUnits)
}

private fun looksLikeAsciiHeader(header: ByteArray): Boolean {
    var printable = 0
    for (b in header) {
        val c = b.toInt() and 0xFF
        if (c == 9 || c == 10 || c == 13 || (c in 32..126)) printable++
    }
    return printable >= header.size - 4
}

private fun parseBinaryStlStream(stream: InputStream, sourceTriangleCount: Int): ParsedStlMesh {
    require(sourceTriangleCount > 0) { "STL contains no triangles" }
    val stride = if (sourceTriangleCount > MAX_RENDER_TRIANGLES) {
        (sourceTriangleCount + MAX_RENDER_TRIANGLES - 1) / MAX_RENDER_TRIANGLES
    } else {
        1
    }
    val keptCapacity = (sourceTriangleCount + stride - 1) / stride

    val positions = FloatArray(keptCapacity * 9)
    val normals = FloatArray(keptCapacity * 9)

    val chunkBytes = ByteArray(STREAM_BUFFER_TRIANGLES * BINARY_STL_TRIANGLE_BYTES)
    val chunkBuf = ByteBuffer.wrap(chunkBytes).order(ByteOrder.LITTLE_ENDIAN)

    var readTriangles = 0
    var keptTriangles = 0

    while (readTriangles < sourceTriangleCount) {
        val batchCount = minOf(STREAM_BUFFER_TRIANGLES, sourceTriangleCount - readTriangles)
        val bytesToRead = batchCount * BINARY_STL_TRIANGLE_BYTES
        val actualRead = readFully(stream, chunkBytes, 0, bytesToRead)
        val fullTrianglesInBatch = actualRead / BINARY_STL_TRIANGLE_BYTES
        if (fullTrianglesInBatch == 0) break

        for (i in 0 until fullTrianglesInBatch) {
            val globalIdx = readTriangles + i
            if (globalIdx % stride != 0 || keptTriangles >= keptCapacity) continue

            val offset = i * BINARY_STL_TRIANGLE_BYTES
            chunkBuf.position(offset)

            var nx = chunkBuf.float
            var ny = chunkBuf.float
            var nz = chunkBuf.float

            val v0x = chunkBuf.float
            val v0y = chunkBuf.float
            val v0z = chunkBuf.float
            val v1x = chunkBuf.float
            val v1y = chunkBuf.float
            val v1z = chunkBuf.float
            val v2x = chunkBuf.float
            val v2y = chunkBuf.float
            val v2z = chunkBuf.float

            val nLen = sqrt(nx * nx + ny * ny + nz * nz)
            if (nLen < 1e-6f || !nLen.isFinite()) {
                val computed = computeFaceNormal(v0x, v0y, v0z, v1x, v1y, v1z, v2x, v2y, v2z)
                nx = computed[0]
                ny = computed[1]
                nz = computed[2]
            } else {
                nx /= nLen
                ny /= nLen
                nz /= nLen
            }

            val base = keptTriangles * 9
            positions[base] = v0x
            positions[base + 1] = v0y
            positions[base + 2] = v0z
            positions[base + 3] = v1x
            positions[base + 4] = v1y
            positions[base + 5] = v1z
            positions[base + 6] = v2x
            positions[base + 7] = v2y
            positions[base + 8] = v2z

            for (v in 0 until 3) {
                normals[base + v * 3] = nx
                normals[base + v * 3 + 1] = ny
                normals[base + v * 3 + 2] = nz
            }
            keptTriangles++
        }
        readTriangles += fullTrianglesInBatch
        if (actualRead < bytesToRead) break
    }

    val finalPositions = if (keptTriangles * 9 == positions.size) positions else positions.copyOf(keptTriangles * 9)
    val finalNormals = if (keptTriangles * 9 == normals.size) normals else normals.copyOf(keptTriangles * 9)

    return ParsedStlMesh(
        positions = finalPositions,
        normals = finalNormals,
        triangleCount = keptTriangles,
        sourceTriangleCount = sourceTriangleCount
    )
}

private fun parseAsciiStlStream(stream: InputStream): ParsedStlMesh {
    val reader = BufferedReader(InputStreamReader(stream, Charsets.UTF_8), 32 * 1024)
    var capacity = 1024
    var positions = FloatArray(capacity * 9)
    var normals = FloatArray(capacity * 9)

    var currentNormalX = 0f
    var currentNormalY = 1f
    var currentNormalZ = 0f
    val triVerts = FloatArray(9)
    var vertIdx = 0
    var triangleCount = 0

    val wsRegex = Regex("\\s+")
    while (true) {
        val rawLine = reader.readLine() ?: break
        val line = rawLine.trim()
        if (line.startsWith("facet normal", ignoreCase = true)) {
            val parts = line.split(wsRegex)
            if (parts.size >= 5) {
                currentNormalX = parts[2].toFloatOrNull() ?: 0f
                currentNormalY = parts[3].toFloatOrNull() ?: 0f
                currentNormalZ = parts[4].toFloatOrNull() ?: 0f
            }
            vertIdx = 0
        } else if (line.startsWith("vertex", ignoreCase = true)) {
            val parts = line.split(wsRegex)
            if (parts.size >= 4 && vertIdx < 3) {
                triVerts[vertIdx * 3] = parts[1].toFloatOrNull() ?: 0f
                triVerts[vertIdx * 3 + 1] = parts[2].toFloatOrNull() ?: 0f
                triVerts[vertIdx * 3 + 2] = parts[3].toFloatOrNull() ?: 0f
                vertIdx++
                if (vertIdx == 3) {
                    if (triangleCount >= MAX_RENDER_TRIANGLES) break
                    if (triangleCount >= capacity) {
                        val nextCap = minOf(capacity * 2, MAX_RENDER_TRIANGLES)
                        positions = positions.copyOf(nextCap * 9)
                        normals = normals.copyOf(nextCap * 9)
                        capacity = nextCap
                    }
                    var nx = currentNormalX
                    var ny = currentNormalY
                    var nz = currentNormalZ
                    val len = sqrt(nx * nx + ny * ny + nz * nz)
                    if (len < 1e-6f || !len.isFinite()) {
                        val c = computeFaceNormal(
                            triVerts[0], triVerts[1], triVerts[2],
                            triVerts[3], triVerts[4], triVerts[5],
                            triVerts[6], triVerts[7], triVerts[8]
                        )
                        nx = c[0]
                        ny = c[1]
                        nz = c[2]
                    } else {
                        nx /= len
                        ny /= len
                        nz /= len
                    }
                    val base = triangleCount * 9
                    System.arraycopy(triVerts, 0, positions, base, 9)
                    for (v in 0 until 3) {
                        normals[base + v * 3] = nx
                        normals[base + v * 3 + 1] = ny
                        normals[base + v * 3 + 2] = nz
                    }
                    triangleCount++
                }
            }
        }
    }

    return ParsedStlMesh(
        positions = positions.copyOf(triangleCount * 9),
        normals = normals.copyOf(triangleCount * 9),
        triangleCount = triangleCount,
        sourceTriangleCount = triangleCount
    )
}

private fun readFully(stream: InputStream, dst: ByteArray, offset: Int, length: Int): Int {
    var total = 0
    while (total < length) {
        val n = stream.read(dst, offset + total, length - total)
        if (n <= 0) break
        total += n
    }
    return total
}

private fun computeFaceNormal(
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

private fun normalizeStlMesh(raw: ParsedStlMesh, targetUnits: Float): ParsedStlMesh {
    var minX = Float.POSITIVE_INFINITY
    var minY = Float.POSITIVE_INFINITY
    var minZ = Float.POSITIVE_INFINITY
    var maxX = Float.NEGATIVE_INFINITY
    var maxY = Float.NEGATIVE_INFINITY
    var maxZ = Float.NEGATIVE_INFINITY

    val pos = raw.positions
    var i = 0
    while (i < pos.size) {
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
    while (i < pos.size) {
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
 * Packages a parsed STL mesh into a valid glTF 2.0 binary (.glb) direct [ByteBuffer] so Filament's
 * native version-matched gltfio Ubershader renders it with double-sided PBR lighting.
 */
fun buildGlbBufferFromStl(mesh: ParsedStlMesh): ByteBuffer {
    val vertexCount = mesh.triangleCount * 3
    val posBytes = vertexCount * 3 * 4
    val normBytes = vertexCount * 3 * 4
    val binLength = posBytes + normBytes

    val minB = mesh.minBounds
    val maxB = mesh.maxBounds
    val json = String.format(
        Locale.US,
        """{"asset":{"version":"2.0"},"scene":0,"scenes":[{"nodes":[0]}],"nodes":[{"mesh":0}],"materials":[{"pbrMetallicRoughness":{"baseColorFactor":[0.74,0.78,0.84,1.0],"metallicFactor":0.12,"roughnessFactor":0.5},"doubleSided":true}],"meshes":[{"primitives":[{"attributes":{"POSITION":0,"NORMAL":1},"material":0}]}],"buffers":[{"byteLength":%d}],"bufferViews":[{"buffer":0,"byteOffset":0,"byteLength":%d,"target":34962},{"buffer":0,"byteOffset":%d,"byteLength":%d,"target":34962}],"accessors":[{"bufferView":0,"componentType":5126,"count":%d,"type":"VEC3","min":[%.6f,%.6f,%.6f],"max":[%.6f,%.6f,%.6f]},{"bufferView":1,"componentType":5126,"count":%d,"type":"VEC3"}]}""",
        binLength,
        posBytes,
        posBytes,
        normBytes,
        vertexCount,
        minB[0], minB[1], minB[2],
        maxB[0], maxB[1], maxB[2],
        vertexCount
    )

    val jsonBytes = json.toByteArray(Charsets.UTF_8)
    val jsonPaddedLen = (jsonBytes.size + 3) and 3.inv()
    val totalLength = 12 + 8 + jsonPaddedLen + 8 + binLength

    val glb = ByteBuffer.allocateDirect(totalLength).order(ByteOrder.LITTLE_ENDIAN)
    // Header
    glb.putInt(GLB_MAGIC)
    glb.putInt(GLB_VERSION)
    glb.putInt(totalLength)

    // JSON chunk
    glb.putInt(jsonPaddedLen)
    glb.putInt(GLB_CHUNK_JSON)
    glb.put(jsonBytes)
    for (p in jsonBytes.size until jsonPaddedLen) {
        glb.put(0x20.toByte())
    }

    // BIN chunk
    glb.putInt(binLength)
    glb.putInt(GLB_CHUNK_BIN)
    val floatSlice = glb.slice().order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
    floatSlice.put(mesh.positions, 0, vertexCount * 3)
    floatSlice.put(mesh.normals, 0, vertexCount * 3)
    glb.position(0)
    glb.limit(totalLength)
    return glb
}

suspend fun loadStlModelInstance(
    context: Context,
    modelLoader: ModelLoader,
    reference: String
): Pair<ModelInstance, ParsedStlMesh> {
    val parsed = withContext(Dispatchers.IO) {
        if (reference.startsWith("content://") || reference.startsWith("file://")) {
            val uri = Uri.parse(reference)
            val knownSize = runCatching {
                context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length }
            }.getOrNull()?.takeIf { it > 0L }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                parseStlStream(stream, knownByteSize = knownSize, targetUnits = 1.0f)
            } ?: error("Unable to open STL stream: $reference")
        } else {
            val file = File(reference)
            FileInputStream(file).use { stream ->
                parseStlStream(stream, knownByteSize = file.length(), targetUnits = 1.0f)
            }
        }
    }
    val glbBuffer = withContext(Dispatchers.Default) {
        buildGlbBufferFromStl(parsed)
    }
    val instance = modelLoader.createModelInstance(glbBuffer)
    return instance to parsed
}
