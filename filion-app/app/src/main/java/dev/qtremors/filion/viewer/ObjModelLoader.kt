package dev.qtremors.filion.viewer

import java.io.BufferedReader
import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream
import java.io.InputStreamReader
import kotlin.math.sqrt

/**
 * Parses a Wavefront `.mtl` material library into a map of material name -> linear RGB [FloatArray].
 */
fun parseMtlStream(inputStream: InputStream): Map<String, FloatArray> {
    val reader = BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8), 16 * 1024)
    val materials = mutableMapOf<String, FloatArray>()
    var activeName: String? = null

    var firstMtlLine = true
    while (true) {
        val raw = reader.readLine() ?: break
        val cleaned = if (firstMtlLine) {
            firstMtlLine = false
            raw.removePrefix("\uFEFF")
        } else {
            raw
        }
        val line = cleaned.substringBefore('#').trim()
        if (line.isEmpty()) continue
        when {
            line.startsWith("newmtl ", ignoreCase = true) || line.startsWith("newmtl\t", ignoreCase = true) -> {
                activeName = line.substring(7).trim().ifBlank { null }
            }
            line.startsWith("Kd ", ignoreCase = true) || line.startsWith("Kd\t", ignoreCase = true) -> {
                val name = activeName ?: continue
                val parts = splitWhitespace(line)
                if (parts.size >= 4) {
                    val r = parts[1].toFloatOrNull() ?: continue
                    val g = parts[2].toFloatOrNull() ?: continue
                    val b = parts[3].toFloatOrNull() ?: continue
                    materials[name] = floatArrayOf(
                        srgbToLinear(r),
                        srgbToLinear(g),
                        srgbToLinear(b)
                    )
                }
            }
        }
    }
    return materials
}

/**
 * Parses Wavefront OBJ bytes into a centered, unit-scaled [ParsedMesh].
 */
fun parseObjBytes(
    bytes: ByteArray,
    targetUnits: Float = 1.0f,
    materialColors: Map<String, FloatArray> = emptyMap()
): ParsedMesh {
    require(bytes.isNotEmpty()) { "OBJ file is empty" }
    return parseObjStream(
        inputStream = ByteArrayInputStream(bytes),
        targetUnits = targetUnits,
        baseDir = null,
        initialMaterials = materialColors
    )
}

/**
 * Streams a Wavefront OBJ file without loading the entire file into memory at once.
 * Supports vertex positions (including optional per-vertex RGB colors), sibling `.mtl` diffuse
 * material colors (`mtllib` + `usemtl`), vertex normals, negative indices, and n-gon triangulation.
 */
fun parseObjStream(
    inputStream: InputStream,
    targetUnits: Float = 1.0f,
    baseDir: File? = null,
    initialMaterials: Map<String, FloatArray> = emptyMap()
): ParsedMesh {
    val reader = BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8), 32 * 1024)
    val verts = FloatList(1024)
    val vertColors = FloatList(1024)
    var hasVertexColors = false
    val vNormals = FloatList(1024)

    val materials = initialMaterials.toMutableMap()
    var activeMaterialColor: FloatArray? = null
    var hasMaterialColors = false

    val outPositions = FloatList(2048)
    val outNormals = FloatList(2048)
    val outColors = FloatList(2048)

    var keptTriangles = 0
    var sourceTriangles = 0

    val faceVertIdx = IntArray(64)
    val faceNormIdx = IntArray(64)

    var firstObjLine = true
    while (true) {
        val rawLine = reader.readLine() ?: break
        val cleaned = if (firstObjLine) {
            firstObjLine = false
            rawLine.removePrefix("\uFEFF")
        } else {
            rawLine
        }
        val line = cleaned.substringBefore('#').trim()
        if (line.isEmpty()) continue

        when {
            (line.startsWith("mtllib ", ignoreCase = true) || line.startsWith("mtllib\t", ignoreCase = true)) && baseDir != null -> {
                val mtlRel = line.substring(7).trim()
                val mtlFile = resolveSafeSiblingFile(baseDir, mtlRel)
                if (mtlFile != null && mtlFile.length() <= 4L * 1024 * 1024) {
                    runCatching {
                        mtlFile.inputStream().use { materials.putAll(parseMtlStream(it)) }
                    }
                }
            }
            line.startsWith("usemtl ", ignoreCase = true) || line.startsWith("usemtl\t", ignoreCase = true) -> {
                val matName = line.substring(7).trim()
                activeMaterialColor = materials[matName]
                if (activeMaterialColor != null) hasMaterialColors = true
            }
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
                            vertColors.add3(DEFAULT_MESH_COLOR_LINEAR_R, DEFAULT_MESH_COLOR_LINEAR_G, DEFAULT_MESH_COLOR_LINEAR_B)
                        }
                    } else {
                        vertColors.add3(DEFAULT_MESH_COLOR_LINEAR_R, DEFAULT_MESH_COLOR_LINEAR_G, DEFAULT_MESH_COLOR_LINEAR_B)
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

                val matCol = activeMaterialColor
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

                    if (matCol != null) {
                        outColors.add3(matCol[0], matCol[1], matCol[2])
                        outColors.add3(matCol[0], matCol[1], matCol[2])
                        outColors.add3(matCol[0], matCol[1], matCol[2])
                    } else if (hasVertexColors) {
                        outColors.add3(vertColors[i0 * 3], vertColors[i0 * 3 + 1], vertColors[i0 * 3 + 2])
                        outColors.add3(vertColors[i1 * 3], vertColors[i1 * 3 + 1], vertColors[i1 * 3 + 2])
                        outColors.add3(vertColors[i2 * 3], vertColors[i2 * 3 + 1], vertColors[i2 * 3 + 2])
                    } else {
                        outColors.add3(DEFAULT_MESH_COLOR_LINEAR_R, DEFAULT_MESH_COLOR_LINEAR_G, DEFAULT_MESH_COLOR_LINEAR_B)
                        outColors.add3(DEFAULT_MESH_COLOR_LINEAR_R, DEFAULT_MESH_COLOR_LINEAR_G, DEFAULT_MESH_COLOR_LINEAR_B)
                        outColors.add3(DEFAULT_MESH_COLOR_LINEAR_R, DEFAULT_MESH_COLOR_LINEAR_G, DEFAULT_MESH_COLOR_LINEAR_B)
                    }
                    keptTriangles++
                }
            }
        }
    }

    require(keptTriangles > 0) { "OBJ file contains no triangles" }

    val anyColors = hasVertexColors || hasMaterialColors
    val colorsArray = if (anyColors && outColors.size == keptTriangles * 9) {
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
