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
import kotlin.math.sqrt

private const val BINARY_STL_HEADER_BYTES = 84
private const val BINARY_STL_TRIANGLE_BYTES = 50
private const val STREAM_BUFFER_TRIANGLES = 1024

/**
 * Parses binary or ASCII STL bytes into centered, unit-scaled vertex positions and unit normals.
 */
fun parseStlBytes(bytes: ByteArray, targetUnits: Float = 1.0f): ParsedMesh {
    require(bytes.isNotEmpty()) { "STL file is empty" }
    return parseStlFromProvider(
        openStream = { ByteArrayInputStream(bytes) },
        knownByteSize = bytes.size.toLong(),
        targetUnits = targetUnits
    )
}

/**
 * Streams a binary or ASCII STL from a single [InputStream].
 */
fun parseStlStream(
    inputStream: InputStream,
    knownByteSize: Long? = null,
    targetUnits: Float = 1.0f
): ParsedMesh = parseStlInternal(
    primaryStream = inputStream,
    reopenStream = null,
    knownByteSize = knownByteSize,
    targetUnits = targetUnits
)

/**
 * Streams a binary or ASCII STL with a re-openable stream provider so multi-million-triangle
 * binary STLs can use 2-pass 3D vertex-grid clustering for a solid, crack-free decimated mesh.
 */
fun parseStlFromProvider(
    openStream: () -> InputStream,
    knownByteSize: Long? = null,
    targetUnits: Float = 1.0f
): ParsedMesh = openStream().use { primary ->
    parseStlInternal(
        primaryStream = primary,
        reopenStream = openStream,
        knownByteSize = knownByteSize,
        targetUnits = targetUnits
    )
}

private fun parseStlInternal(
    primaryStream: InputStream,
    reopenStream: (() -> InputStream)?,
    knownByteSize: Long?,
    targetUnits: Float
): ParsedMesh {
    val buffered = BufferedInputStream(primaryStream, 64 * 1024)
    buffered.mark(BINARY_STL_HEADER_BYTES + 16)
    val header = ByteArray(BINARY_STL_HEADER_BYTES)
    val headerRead = readFully(buffered, header, 0, BINARY_STL_HEADER_BYTES)

    val isBinary = if (headerRead == BINARY_STL_HEADER_BYTES) {
        val triCount = ByteBuffer.wrap(header, 80, 4).order(ByteOrder.LITTLE_ENDIAN).int
        val matchesKnownSize = knownByteSize != null &&
            triCount > 0 &&
            BINARY_STL_HEADER_BYTES.toLong() + triCount.toLong() * BINARY_STL_TRIANGLE_BYTES.toLong() == knownByteSize
        val headerText = String(header, 0, BINARY_STL_HEADER_BYTES, Charsets.UTF_8)
            .removePrefix("\uFEFF")
            .trimStart()
        val looksAscii = headerText.startsWith("solid", ignoreCase = true) &&
            !matchesKnownSize &&
            looksLikeAsciiHeader(header)
        triCount > 0 && (matchesKnownSize || !looksAscii)
    } else {
        false
    }

    val raw = if (isBinary) {
        val triCount = ByteBuffer.wrap(header, 80, 4).order(ByteOrder.LITTLE_ENDIAN).int
        if (triCount > MAX_RENDER_TRIANGLES && reopenStream != null) {
            parseDenseBinaryStlClustered(buffered, reopenStream, triCount)
        } else {
            parseBinaryStlStream(buffered, triCount)
        }
    } else {
        buffered.reset()
        parseAsciiStlStream(buffered)
    }

    require(raw.triangleCount > 0) { "STL file contains no triangles" }
    return normalizeMesh(raw, targetUnits)
}

private fun looksLikeAsciiHeader(header: ByteArray): Boolean {
    var printable = 0
    for (b in header) {
        val c = b.toInt() and 0xFF
        if (c == 9 || c == 10 || c == 13 || (c in 32..126)) printable++
    }
    return printable >= header.size - 4
}

/**
 * Two-pass streaming 3D vertex-grid clustering for huge binary STLs (> [MAX_RENDER_TRIANGLES]).
 * Pass 1 scans exact bounding box in 64 KB chunks; Pass 2 clusters vertices onto a 3D grid with
 * smooth averaged positions and normals, keeping a solid watertight surface within memory limits.
 */
private fun parseDenseBinaryStlClustered(
    pass1BodyStream: InputStream,
    reopenStream: () -> InputStream,
    sourceTriangleCount: Int
): ParsedMesh {
    val chunkBytes = ByteArray(STREAM_BUFFER_TRIANGLES * BINARY_STL_TRIANGLE_BYTES)
    val chunkBuf = ByteBuffer.wrap(chunkBytes).order(ByteOrder.LITTLE_ENDIAN)

    var minX = Float.POSITIVE_INFINITY
    var minY = Float.POSITIVE_INFINITY
    var minZ = Float.POSITIVE_INFINITY
    var maxX = Float.NEGATIVE_INFINITY
    var maxY = Float.NEGATIVE_INFINITY
    var maxZ = Float.NEGATIVE_INFINITY

    var readTriangles = 0
    while (readTriangles < sourceTriangleCount) {
        val batchCount = minOf(STREAM_BUFFER_TRIANGLES, sourceTriangleCount - readTriangles)
        val bytesToRead = batchCount * BINARY_STL_TRIANGLE_BYTES
        val actualRead = readFully(pass1BodyStream, chunkBytes, 0, bytesToRead)
        val fullTrianglesInBatch = actualRead / BINARY_STL_TRIANGLE_BYTES
        if (fullTrianglesInBatch == 0) break

        for (i in 0 until fullTrianglesInBatch) {
            chunkBuf.position(i * BINARY_STL_TRIANGLE_BYTES + 12) // skip normal
            for (v in 0 until 3) {
                val x = chunkBuf.float
                val y = chunkBuf.float
                val z = chunkBuf.float
                if (x < minX) minX = x
                if (y < minY) minY = y
                if (z < minZ) minZ = z
                if (x > maxX) maxX = x
                if (y > maxY) maxY = y
                if (z > maxZ) maxZ = z
            }
        }
        readTriangles += fullTrianglesInBatch
        if (actualRead < bytesToRead) break
    }

    val gridRes = when {
        sourceTriangleCount > 2_000_000 -> 104
        sourceTriangleCount > 500_000 -> 120
        else -> 136
    }
    val clusterer = VertexGridClusterer(
        minX = minX,
        minY = minY,
        minZ = minZ,
        maxX = maxX,
        maxY = maxY,
        maxZ = maxZ,
        gridResolution = gridRes,
        maxOutputTriangles = MAX_RENDER_TRIANGLES
    )

    reopenStream().use { secondRaw ->
        val second = BufferedInputStream(secondRaw, 64 * 1024)
        val skipHeader = ByteArray(BINARY_STL_HEADER_BYTES)
        readFully(second, skipHeader, 0, BINARY_STL_HEADER_BYTES)

        var pass2Read = 0
        while (pass2Read < sourceTriangleCount) {
            val batchCount = minOf(STREAM_BUFFER_TRIANGLES, sourceTriangleCount - pass2Read)
            val bytesToRead = batchCount * BINARY_STL_TRIANGLE_BYTES
            val actualRead = readFully(second, chunkBytes, 0, bytesToRead)
            val fullTrianglesInBatch = actualRead / BINARY_STL_TRIANGLE_BYTES
            if (fullTrianglesInBatch == 0) break

            for (i in 0 until fullTrianglesInBatch) {
                chunkBuf.position(i * BINARY_STL_TRIANGLE_BYTES + 12)
                val v0x = chunkBuf.float; val v0y = chunkBuf.float; val v0z = chunkBuf.float
                val v1x = chunkBuf.float; val v1y = chunkBuf.float; val v1z = chunkBuf.float
                val v2x = chunkBuf.float; val v2y = chunkBuf.float; val v2z = chunkBuf.float
                clusterer.addTriangle(v0x, v0y, v0z, v1x, v1y, v1z, v2x, v2y, v2z)
            }
            pass2Read += fullTrianglesInBatch
            if (actualRead < bytesToRead) break
        }
    }

    if (clusterer.keptTriangles > 0) {
        return clusterer.buildMesh(sourceTriangleCount = sourceTriangleCount, formatBadge = "STL")
    }
    // Fallback if geometry collapsed completely into 1 cell
    return reopenStream().use { fallbackRaw ->
        val fallback = BufferedInputStream(fallbackRaw, 64 * 1024)
        readFully(fallback, ByteArray(BINARY_STL_HEADER_BYTES), 0, BINARY_STL_HEADER_BYTES)
        parseBinaryStlStream(fallback, sourceTriangleCount)
    }
}

private fun parseBinaryStlStream(stream: InputStream, sourceTriangleCount: Int): ParsedMesh {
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

            val v0x = chunkBuf.float; val v0y = chunkBuf.float; val v0z = chunkBuf.float
            val v1x = chunkBuf.float; val v1y = chunkBuf.float; val v1z = chunkBuf.float
            val v2x = chunkBuf.float; val v2y = chunkBuf.float; val v2z = chunkBuf.float

            val nLen = sqrt(nx * nx + ny * ny + nz * nz)
            if (nLen < 1e-6f || !nLen.isFinite()) {
                val computed = computeFaceNormal(v0x, v0y, v0z, v1x, v1y, v1z, v2x, v2y, v2z)
                nx = computed[0]; ny = computed[1]; nz = computed[2]
            } else {
                nx /= nLen; ny /= nLen; nz /= nLen
            }

            val base = keptTriangles * 9
            positions[base] = v0x; positions[base + 1] = v0y; positions[base + 2] = v0z
            positions[base + 3] = v1x; positions[base + 4] = v1y; positions[base + 5] = v1z
            positions[base + 6] = v2x; positions[base + 7] = v2y; positions[base + 8] = v2z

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

    return ParsedMesh(
        positions = finalPositions,
        normals = finalNormals,
        triangleCount = keptTriangles,
        sourceTriangleCount = sourceTriangleCount,
        formatBadge = "STL"
    )
}

private fun parseAsciiStlStream(stream: InputStream): ParsedMesh {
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

    var firstLine = true
    while (true) {
        val rawLine = reader.readLine() ?: break
        val line = (if (firstLine) {
            firstLine = false
            rawLine.removePrefix("\uFEFF")
        } else {
            rawLine
        }).trim()
        if (line.isEmpty()) continue
        val parts = splitWhitespace(line)
        if (parts.isEmpty()) continue
        val kw = parts[0]
        if (kw.equals("facet", ignoreCase = true) && parts.size >= 5 && parts[1].equals("normal", ignoreCase = true)) {
            currentNormalX = parts[2].toFloatOrNull() ?: 0f
            currentNormalY = parts[3].toFloatOrNull() ?: 0f
            currentNormalZ = parts[4].toFloatOrNull() ?: 0f
            vertIdx = 0
        } else if (kw.equals("endloop", ignoreCase = true) || kw.equals("endfacet", ignoreCase = true)) {
            vertIdx = 0
        } else if (kw.equals("vertex", ignoreCase = true)) {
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
                        nx = c[0]; ny = c[1]; nz = c[2]
                    } else {
                        nx /= len; ny /= len; nz /= len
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

    return ParsedMesh(
        positions = positions.copyOf(triangleCount * 9),
        normals = normals.copyOf(triangleCount * 9),
        triangleCount = triangleCount,
        sourceTriangleCount = triangleCount,
        formatBadge = "STL"
    )
}

internal fun readFully(stream: InputStream, dst: ByteArray, offset: Int, length: Int): Int {
    var total = 0
    while (total < length) {
        val n = stream.read(dst, offset + total, length - total)
        if (n <= 0) break
        total += n
    }
    return total
}

fun buildGlbBufferFromStl(
    mesh: ParsedMesh,
    material: MeshMaterialPreset = MeshMaterialPreset.Slate
): ByteBuffer = buildGlbBufferFromMesh(mesh, material)

suspend fun loadStlModelInstance(
    context: Context,
    modelLoader: ModelLoader,
    reference: String,
    material: MeshMaterialPreset = MeshMaterialPreset.Slate
): Pair<ModelInstance, ParsedMesh> {
    val parsed = withContext(Dispatchers.IO) {
        if (reference.startsWith("content://") || reference.startsWith("file://")) {
            val uri = Uri.parse(reference)
            val knownSize = runCatching {
                context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length }
            }.getOrNull()?.takeIf { it > 0L }
            parseStlFromProvider(
                openStream = {
                    context.contentResolver.openInputStream(uri)
                        ?: error("Unable to open STL stream: $reference")
                },
                knownByteSize = knownSize,
                targetUnits = 1.0f
            )
        } else {
            val file = File(reference)
            parseStlFromProvider(
                openStream = { FileInputStream(file) },
                knownByteSize = file.length(),
                targetUnits = 1.0f
            )
        }
    }
    val glbBuffer = withContext(Dispatchers.Default) {
        buildGlbBufferFromMesh(parsed, material)
    }
    val instance = withContext(Dispatchers.Main) {
        modelLoader.createModelInstance(glbBuffer)
    }
    return instance to parsed
}
