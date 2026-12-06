package dev.qtremors.filion.viewer

import java.io.BufferedReader
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.io.InputStreamReader
import kotlin.math.sqrt

/**
 * Parses Object File Format (.off / .coff) bytes into a centered, unit-scaled [ParsedMesh].
 */
fun parseOffBytes(bytes: ByteArray, targetUnits: Float = 1.0f): ParsedMesh {
    require(bytes.isNotEmpty()) { "OFF file is empty" }
    return parseOffStream(ByteArrayInputStream(bytes), targetUnits)
}

/**
 * Streams an ASCII OFF / COFF 3D mesh file with support for per-vertex RGB colors,
 * per-face RGB colors, and quad/n-gon fan triangulation.
 */
fun parseOffStream(inputStream: InputStream, targetUnits: Float = 1.0f): ParsedMesh {
    val reader = BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8), 32 * 1024)

    var firstRead = true
    fun nextDataLine(): String? {
        while (true) {
            val raw = reader.readLine() ?: return null
            val cleaned = if (firstRead) {
                firstRead = false
                raw.removePrefix("\uFEFF")
            } else {
                raw
            }
            val noComment = cleaned.substringBefore('#').trim()
            if (noComment.isNotEmpty()) return noComment
        }
    }

    val firstLine = nextDataLine() ?: error("OFF file is empty")
    val headerTokens = splitWhitespace(firstLine)
    require(headerTokens.none { it.equals("BINARY", ignoreCase = true) }) {
        "Binary OFF files are not supported"
    }
    val headerMagic = headerTokens[0].uppercase()
    val hasExplicitMagic = headerMagic.endsWith("OFF")
    val prefixFlags = if (hasExplicitMagic) headerMagic.removeSuffix("OFF") else ""
    val hasStFlag = prefixFlags.contains("ST")
    val flagsNoSt = prefixFlags.replace("ST", "")
    val hasColorFlag = flagsNoSt.contains('C')
    val hasNormalFlag = flagsNoSt.contains('N')
    val hasHomogFlag = flagsNoSt.contains('4')

    val countsTokens = if (hasExplicitMagic) {
        if (headerTokens.size >= 3) {
            headerTokens.drop(1)
        } else {
            splitWhitespace(nextDataLine() ?: error("Missing OFF header counts"))
        }
    } else {
        headerTokens
    }

    require(countsTokens.size >= 2) { "Invalid OFF header counts" }
    val vertexCount = countsTokens[0].toIntOrNull() ?: error("Invalid OFF vertex count")
    val faceCount = countsTokens[1].toIntOrNull() ?: error("Invalid OFF face count")
    require(vertexCount in 1..2_000_000) { "OFF vertex count out of supported range: $vertexCount" }
    require(faceCount in 0..4_000_000) { "OFF face count out of supported range: $faceCount" }

    val vPos = FloatArray(vertexCount * 3)
    val vNorm = if (hasNormalFlag) FloatArray(vertexCount * 3) else null
    val vCol = FloatArray(vertexCount * 3)
    var anyVertexColorParsed = false
    val coordOffset = if (hasHomogFlag) 4 else 3
    val colorOffset = coordOffset + if (hasNormalFlag) 3 else 0

    for (i in 0 until vertexCount) {
        val line = nextDataLine() ?: break
        val parts = splitWhitespace(line)
        if (parts.size < 3) continue
        vPos[i * 3] = parts[0].toFloatOrNull() ?: 0f
        vPos[i * 3 + 1] = parts[1].toFloatOrNull() ?: 0f
        vPos[i * 3 + 2] = parts[2].toFloatOrNull() ?: 0f

        if (vNorm != null && parts.size >= coordOffset + 3) {
            val nx = parts[coordOffset].toFloatOrNull() ?: 0f
            val ny = parts[coordOffset + 1].toFloatOrNull() ?: 1f
            val nz = parts[coordOffset + 2].toFloatOrNull() ?: 0f
            val len = sqrt(nx * nx + ny * ny + nz * nz)
            if (len > 1e-6f && len.isFinite()) {
                vNorm[i * 3] = nx / len
                vNorm[i * 3 + 1] = ny / len
                vNorm[i * 3 + 2] = nz / len
            } else {
                vNorm[i * 3] = 0f
                vNorm[i * 3 + 1] = 1f
                vNorm[i * 3 + 2] = 0f
            }
        }

        val allowVertexColors = hasColorFlag || (!hasNormalFlag && !hasStFlag)
        if (allowVertexColors && parts.size >= colorOffset + 3) {
            val r = parts[colorOffset].toFloatOrNull()
            val g = parts[colorOffset + 1].toFloatOrNull()
            val b = parts[colorOffset + 2].toFloatOrNull()
            if (r != null && g != null && b != null) {
                anyVertexColorParsed = true
                val scale = if (r > 1f || g > 1f || b > 1f) 1f / 255f else 1f
                vCol[i * 3] = srgbToLinear(r * scale)
                vCol[i * 3 + 1] = srgbToLinear(g * scale)
                vCol[i * 3 + 2] = srgbToLinear(b * scale)
            }
        }
    }
    val hasVertexColors = anyVertexColorParsed

    val outPositions = FloatList(2048)
    val outNormals = FloatList(2048)
    val outColors = FloatList(2048)
    var hasFaceColors = false
    var sourceTriangles = 0
    var keptTriangles = 0

    val stride = if (faceCount > MAX_RENDER_TRIANGLES) {
        (faceCount + MAX_RENDER_TRIANGLES - 1) / MAX_RENDER_TRIANGLES
    } else 1
    val indices = IntArray(64)

    for (f in 0 until faceCount) {
        val line = nextDataLine() ?: break
        val parts = splitWhitespace(line)
        if (parts.size < 4) continue
        val nVerts = parts[0].toIntOrNull() ?: continue
        if (nVerts < 3 || parts.size < nVerts + 1) continue
        val poly = minOf(nVerts, indices.size)
        sourceTriangles += (poly - 2)
        if (f % stride != 0 || keptTriangles >= MAX_RENDER_TRIANGLES) continue

        var valid = true
        for (k in 0 until poly) {
            val idx = parts[k + 1].toIntOrNull() ?: -1
            if (idx !in 0 until vertexCount) {
                valid = false
                break
            }
            indices[k] = idx
        }
        if (!valid) continue

        // Optional trailing per-face RGB color tokens after vertex indices
        var faceR = DEFAULT_MESH_COLOR_LINEAR_R
        var faceG = DEFAULT_MESH_COLOR_LINEAR_G
        var faceB = DEFAULT_MESH_COLOR_LINEAR_B
        var thisFaceHasColor = false
        val colorStart = nVerts + 1
        if (parts.size >= colorStart + 3) {
            val r = parts[colorStart].toFloatOrNull()
            val g = parts[colorStart + 1].toFloatOrNull()
            val b = parts[colorStart + 2].toFloatOrNull()
            if (r != null && g != null && b != null) {
                val scale = if (r > 1f || g > 1f || b > 1f) 1f / 255f else 1f
                faceR = srgbToLinear(r * scale)
                faceG = srgbToLinear(g * scale)
                faceB = srgbToLinear(b * scale)
                thisFaceHasColor = true
                hasFaceColors = true
            }
        }

        val i0 = indices[0]
        for (k in 1 until poly - 1) {
            if (keptTriangles >= MAX_RENDER_TRIANGLES) break
            val i1 = indices[k]
            val i2 = indices[k + 1]
            val v0x = vPos[i0 * 3]; val v0y = vPos[i0 * 3 + 1]; val v0z = vPos[i0 * 3 + 2]
            val v1x = vPos[i1 * 3]; val v1y = vPos[i1 * 3 + 1]; val v1z = vPos[i1 * 3 + 2]
            val v2x = vPos[i2 * 3]; val v2y = vPos[i2 * 3 + 1]; val v2z = vPos[i2 * 3 + 2]

            outPositions.add3(v0x, v0y, v0z)
            outPositions.add3(v1x, v1y, v1z)
            outPositions.add3(v2x, v2y, v2z)

            if (vNorm != null) {
                outNormals.add3(vNorm[i0 * 3], vNorm[i0 * 3 + 1], vNorm[i0 * 3 + 2])
                outNormals.add3(vNorm[i1 * 3], vNorm[i1 * 3 + 1], vNorm[i1 * 3 + 2])
                outNormals.add3(vNorm[i2 * 3], vNorm[i2 * 3 + 1], vNorm[i2 * 3 + 2])
            } else {
                val fn = computeFaceNormal(v0x, v0y, v0z, v1x, v1y, v1z, v2x, v2y, v2z)
                outNormals.add3(fn[0], fn[1], fn[2])
                outNormals.add3(fn[0], fn[1], fn[2])
                outNormals.add3(fn[0], fn[1], fn[2])
            }

            if (thisFaceHasColor) {
                outColors.add3(faceR, faceG, faceB)
                outColors.add3(faceR, faceG, faceB)
                outColors.add3(faceR, faceG, faceB)
            } else if (hasVertexColors) {
                outColors.add3(vCol[i0 * 3], vCol[i0 * 3 + 1], vCol[i0 * 3 + 2])
                outColors.add3(vCol[i1 * 3], vCol[i1 * 3 + 1], vCol[i1 * 3 + 2])
                outColors.add3(vCol[i2 * 3], vCol[i2 * 3 + 1], vCol[i2 * 3 + 2])
            } else {
                outColors.add3(DEFAULT_MESH_COLOR_LINEAR_R, DEFAULT_MESH_COLOR_LINEAR_G, DEFAULT_MESH_COLOR_LINEAR_B)
                outColors.add3(DEFAULT_MESH_COLOR_LINEAR_R, DEFAULT_MESH_COLOR_LINEAR_G, DEFAULT_MESH_COLOR_LINEAR_B)
                outColors.add3(DEFAULT_MESH_COLOR_LINEAR_R, DEFAULT_MESH_COLOR_LINEAR_G, DEFAULT_MESH_COLOR_LINEAR_B)
            }
            keptTriangles++
        }
    }

    require(keptTriangles > 0) { "OFF file contains no faces" }

    val useColors = hasVertexColors || hasFaceColors
    return normalizeMesh(
        ParsedMesh(
            positions = outPositions.toFloatArray(),
            normals = outNormals.toFloatArray(),
            colors = if (useColors && outColors.size == keptTriangles * 9) outColors.toFloatArray() else null,
            triangleCount = keptTriangles,
            sourceTriangleCount = sourceTriangles.coerceAtLeast(keptTriangles),
            formatBadge = "OFF"
        ),
        targetUnits
    )
}
