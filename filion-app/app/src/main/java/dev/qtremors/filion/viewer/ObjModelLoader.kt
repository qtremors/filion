package dev.qtremors.filion.viewer

import java.io.BufferedReader
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.io.InputStreamReader
import kotlin.math.sqrt

/**
 * Parses Wavefront OBJ bytes into a centered, unit-scaled [ParsedMesh].
 */
fun parseObjBytes(bytes: ByteArray, targetUnits: Float = 1.0f): ParsedMesh {
    require(bytes.isNotEmpty()) { "OBJ file is empty" }
    return parseObjStream(ByteArrayInputStream(bytes), targetUnits)
}

/**
 * Streams a Wavefront OBJ file without loading the entire file into memory at once.
 * Supports vertex positions (including optional per-vertex RGB colors), vertex normals,
 * negative relative indices, and quad/n-gon fan triangulation.
 */
fun parseObjStream(inputStream: InputStream, targetUnits: Float = 1.0f): ParsedMesh {
    val reader = BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8), 32 * 1024)
    val verts = FloatList(1024)
    val vertColors = FloatList(1024)
    var hasVertexColors = false
    val vNormals = FloatList(1024)

    val outPositions = FloatList(2048)
    val outNormals = FloatList(2048)
    val outColors = FloatList(2048)

    var keptTriangles = 0
    var sourceTriangles = 0

    val faceVertIdx = IntArray(64)
    val faceNormIdx = IntArray(64)

    while (true) {
        val rawLine = reader.readLine() ?: break
        val line = rawLine.trim()
        if (line.isEmpty() || line[0] == '#') continue

        when {
            line.startsWith("v ") || line.startsWith("v\t") -> {
                val tokens = splitWhitespace(line)
                if (tokens.size >= 4) {
                    val x = tokens[1].toFloatOrNull() ?: continue
                    val y = tokens[2].toFloatOrNull() ?: continue
                    val z = tokens[3].toFloatOrNull() ?: continue
                    verts.add3(x, y, z)
                    if (tokens.size >= 7) {
                        val r = tokens[4].toFloatOrNull()
                        val g = tokens[5].toFloatOrNull()
                        val b = tokens[6].toFloatOrNull()
                        if (r != null && g != null && b != null) {
                            hasVertexColors = true
                            val scale = if (r > 1f || g > 1f || b > 1f) 1f / 255f else 1f
                            vertColors.add3(
                                srgbToLinear(r * scale),
                                srgbToLinear(g * scale),
                                srgbToLinear(b * scale)
                            )
                        } else {
                            vertColors.add3(0.75f, 0.78f, 0.84f)
                        }
                    } else {
                        vertColors.add3(0.75f, 0.78f, 0.84f)
                    }
                }
            }
            line.startsWith("vn ") || line.startsWith("vn\t") -> {
                val tokens = splitWhitespace(line)
                if (tokens.size >= 4) {
                    val nx = tokens[1].toFloatOrNull() ?: continue
                    val ny = tokens[2].toFloatOrNull() ?: continue
                    val nz = tokens[3].toFloatOrNull() ?: continue
                    val len = sqrt(nx * nx + ny * ny + nz * nz)
                    if (len > 1e-6f && len.isFinite()) {
                        vNormals.add3(nx / len, ny / len, nz / len)
                    } else {
                        vNormals.add3(0f, 1f, 0f)
                    }
                }
            }
            line.startsWith("f ") || line.startsWith("f\t") -> {
                val tokens = splitWhitespace(line)
                val polyCount = minOf(tokens.size - 1, faceVertIdx.size)
                if (polyCount < 3) continue
                val totalVerts = verts.size / 3
                val totalNormals = vNormals.size / 3

                var validCount = 0
                for (i in 0 until polyCount) {
                    val token = tokens[i + 1]
                    val slash1 = token.indexOf('/')
                    val vPart = if (slash1 == -1) token else token.substring(0, slash1)
                    val rawV = vPart.toIntOrNull() ?: continue
                    val resolvedV = if (rawV > 0) rawV - 1 else totalVerts + rawV
                    if (resolvedV !in 0 until totalVerts) continue

                    var resolvedN = -1
                    if (slash1 != -1) {
                        val slash2 = token.indexOf('/', slash1 + 1)
                        if (slash2 != -1 && slash2 + 1 < token.length) {
                            val rawN = token.substring(slash2 + 1).toIntOrNull()
                            if (rawN != null) {
                                val nIdx = if (rawN > 0) rawN - 1 else totalNormals + rawN
                                if (nIdx in 0 until totalNormals) resolvedN = nIdx
                            }
                        }
                    }

                    faceVertIdx[validCount] = resolvedV
                    faceNormIdx[validCount] = resolvedN
                    validCount++
                }
                if (validCount < 3) continue

                for (i in 1 until validCount - 1) {
                    sourceTriangles++
                    if (keptTriangles >= MAX_RENDER_TRIANGLES) continue

                    val i0 = faceVertIdx[0]
                    val i1 = faceVertIdx[i]
                    val i2 = faceVertIdx[i + 1]

                    val v0x = verts[i0 * 3]; val v0y = verts[i0 * 3 + 1]; val v0z = verts[i0 * 3 + 2]
                    val v1x = verts[i1 * 3]; val v1y = verts[i1 * 3 + 1]; val v1z = verts[i1 * 3 + 2]
                    val v2x = verts[i2 * 3]; val v2y = verts[i2 * 3 + 1]; val v2z = verts[i2 * 3 + 2]

                    outPositions.add3(v0x, v0y, v0z)
                    outPositions.add3(v1x, v1y, v1z)
                    outPositions.add3(v2x, v2y, v2z)

                    val n0 = faceNormIdx[0]
                    val n1 = faceNormIdx[i]
                    val n2 = faceNormIdx[i + 1]
                    if (n0 >= 0 && n1 >= 0 && n2 >= 0) {
                        outNormals.add3(vNormals[n0 * 3], vNormals[n0 * 3 + 1], vNormals[n0 * 3 + 2])
                        outNormals.add3(vNormals[n1 * 3], vNormals[n1 * 3 + 1], vNormals[n1 * 3 + 2])
                        outNormals.add3(vNormals[n2 * 3], vNormals[n2 * 3 + 1], vNormals[n2 * 3 + 2])
                    } else {
                        val fn = computeFaceNormal(v0x, v0y, v0z, v1x, v1y, v1z, v2x, v2y, v2z)
                        outNormals.add3(fn[0], fn[1], fn[2])
                        outNormals.add3(fn[0], fn[1], fn[2])
                        outNormals.add3(fn[0], fn[1], fn[2])
                    }

                    if (hasVertexColors) {
                        outColors.add3(vertColors[i0 * 3], vertColors[i0 * 3 + 1], vertColors[i0 * 3 + 2])
                        outColors.add3(vertColors[i1 * 3], vertColors[i1 * 3 + 1], vertColors[i1 * 3 + 2])
                        outColors.add3(vertColors[i2 * 3], vertColors[i2 * 3 + 1], vertColors[i2 * 3 + 2])
                    }
                    keptTriangles++
                }
            }
        }
    }

    require(keptTriangles > 0) { "OBJ file contains no triangles" }

    val colorsArray = if (hasVertexColors && outColors.size == keptTriangles * 9) {
        outColors.toFloatArray()
    } else {
        null
    }

    return normalizeMesh(
        ParsedMesh(
            positions = outPositions.toFloatArray(),
            normals = outNormals.toFloatArray(),
            colors = colorsArray,
            triangleCount = keptTriangles,
            sourceTriangleCount = sourceTriangles,
            formatBadge = "OBJ"
        ),
        targetUnits
    )
}

private fun splitWhitespace(line: String): List<String> {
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
