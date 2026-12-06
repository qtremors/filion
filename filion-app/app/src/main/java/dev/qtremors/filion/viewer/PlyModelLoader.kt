package dev.qtremors.filion.viewer

import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

private enum class PlyFormat { ASCII, BINARY_LE, BINARY_BE }

private enum class PlyScalarType(val byteSize: Int) {
    CHAR(1), UCHAR(1), SHORT(2), USHORT(2), INT(4), UINT(4), FLOAT(4), DOUBLE(8);

    companion object {
        fun parse(token: String): PlyScalarType? = when (token.lowercase()) {
            "char", "int8" -> CHAR
            "uchar", "uint8" -> UCHAR
            "short", "int16" -> SHORT
            "ushort", "uint16" -> USHORT
            "int", "int32" -> INT
            "uint", "uint32" -> UINT
            "float", "float32" -> FLOAT
            "double", "float64" -> DOUBLE
            else -> null
        }
    }
}

private sealed interface PlyProperty {
    val name: String
    data class Scalar(override val name: String, val type: PlyScalarType) : PlyProperty
    data class ListProp(override val name: String, val countType: PlyScalarType, val itemType: PlyScalarType) : PlyProperty
}

private data class PlyElement(
    val name: String,
    val count: Int,
    val properties: MutableList<PlyProperty> = mutableListOf()
)

/**
 * Parses ASCII or binary (little/big endian) PLY bytes into a centered, unit-scaled [ParsedMesh].
 */
fun parsePlyBytes(bytes: ByteArray, targetUnits: Float = 1.0f): ParsedMesh {
    require(bytes.isNotEmpty()) { "PLY file is empty" }
    return parsePlyStream(ByteArrayInputStream(bytes), targetUnits)
}

/**
 * Streams an ASCII or binary PLY file with optional per-vertex normals and RGB vertex colors.
 * Supports triangular and n-gon faces as well as point clouds (rendered as micro-triangle splats).
 */
fun parsePlyStream(inputStream: InputStream, targetUnits: Float = 1.0f): ParsedMesh {
    val buffered = BufferedInputStream(inputStream, 64 * 1024)
    val magicLine = readAsciiLine(buffered)?.removePrefix("\uFEFF")?.trim()
    require(magicLine == "ply") { "Invalid PLY header" }

    var format: PlyFormat? = null
    val elements = mutableListOf<PlyElement>()
    var currentElement: PlyElement? = null

    while (true) {
        val raw = readAsciiLine(buffered) ?: error("Unexpected end of PLY header")
        val line = raw.trim()
        if (line.isEmpty() || line.startsWith("comment") || line.startsWith("obj_info")) continue
        if (line == "end_header") break

        val parts = splitWhitespace(line)
        when (parts[0]) {
            "format" -> if (parts.size >= 2) {
                format = when (parts[1]) {
                    "ascii" -> PlyFormat.ASCII
                    "binary_little_endian" -> PlyFormat.BINARY_LE
                    "binary_big_endian" -> PlyFormat.BINARY_BE
                    else -> null
                }
            }
            "element" -> if (parts.size >= 3) {
                val count = parts[2].toIntOrNull() ?: 0
                currentElement = PlyElement(parts[1], count)
                elements.add(currentElement)
            }
            "property" -> {
                val elem = currentElement ?: continue
                if (parts.size >= 5 && parts[1] == "list") {
                    val countType = PlyScalarType.parse(parts[2]) ?: continue
                    val itemType = PlyScalarType.parse(parts[3]) ?: continue
                    elem.properties.add(PlyProperty.ListProp(parts[4], countType, itemType))
                } else if (parts.size >= 3) {
                    val scalarType = PlyScalarType.parse(parts[1]) ?: continue
                    elem.properties.add(PlyProperty.Scalar(parts[2], scalarType))
                }
            }
        }
    }

    val plyFormat = format ?: error("Unsupported or missing PLY format")
    val vertexElement = elements.firstOrNull { it.name == "vertex" }
        ?: error("PLY file contains no vertex element")
    require(vertexElement.count in 1..2_000_000) {
        "PLY vertex count out of supported range: ${vertexElement.count}"
    }

    val vertexCount = vertexElement.count
    val vPos = FloatArray(vertexCount * 3)
    var vNorm: FloatArray? = null
    var vCol: FloatArray? = null

    val hasNx = vertexElement.properties.any { it.name == "nx" }
    val hasNy = vertexElement.properties.any { it.name == "ny" }
    val hasNz = vertexElement.properties.any { it.name == "nz" }
    val hasNormals = hasNx && hasNy && hasNz
    if (hasNormals) vNorm = FloatArray(vertexCount * 3)

    val hasColors = vertexElement.properties.any { it.name == "red" || it.name == "r" || it.name == "diffuse_red" } &&
        vertexElement.properties.any { it.name == "green" || it.name == "g" || it.name == "diffuse_green" } &&
        vertexElement.properties.any { it.name == "blue" || it.name == "b" || it.name == "diffuse_blue" }
    if (hasColors) vCol = FloatArray(vertexCount * 3)

    val outPositions = FloatList(2048)
    val outNormals = FloatList(2048)
    val outColors = FloatList(2048)
    var keptTriangles = 0
    var sourceTriangles = 0

    val byteOrder = if (plyFormat == PlyFormat.BINARY_BE) ByteOrder.BIG_ENDIAN else ByteOrder.LITTLE_ENDIAN
    val scratch = ByteArray(16)
    val scratchBuf = ByteBuffer.wrap(scratch).order(byteOrder)

    for (elem in elements) {
        when (elem.name) {
            "vertex" -> {
                if (plyFormat == PlyFormat.ASCII) {
                    val props = elem.properties.filterIsInstance<PlyProperty.Scalar>()
                    for (v in 0 until elem.count) {
                        val line = readNextNonEmptyLine(buffered) ?: break
                        val tokens = splitWhitespace(line)
                        var x = 0f; var y = 0f; var z = 0f
                        var nx = 0f; var ny = 1f; var nz = 0f
                        var r = 1f; var g = 1f; var b = 1f
                        props.forEachIndexed { idx, prop ->
                            if (idx >= tokens.size) return@forEachIndexed
                            val value = tokens[idx].toFloatOrNull() ?: 0f
                            when (prop.name) {
                                "x" -> x = value
                                "y" -> y = value
                                "z" -> z = value
                                "nx" -> nx = value
                                "ny" -> ny = value
                                "nz" -> nz = value
                                "red", "r", "diffuse_red" -> r = normalizeColorComponent(value, prop.type)
                                "green", "g", "diffuse_green" -> g = normalizeColorComponent(value, prop.type)
                                "blue", "b", "diffuse_blue" -> b = normalizeColorComponent(value, prop.type)
                            }
                        }
                        vPos[v * 3] = x; vPos[v * 3 + 1] = y; vPos[v * 3 + 2] = z
                        if (vNorm != null) {
                            val len = sqrt(nx * nx + ny * ny + nz * nz)
                            if (len > 1e-6f && len.isFinite()) {
                                vNorm[v * 3] = nx / len; vNorm[v * 3 + 1] = ny / len; vNorm[v * 3 + 2] = nz / len
                            } else {
                                vNorm[v * 3] = 0f; vNorm[v * 3 + 1] = 1f; vNorm[v * 3 + 2] = 0f
                            }
                        }
                        if (vCol != null) {
                            vCol[v * 3] = srgbToLinear(r)
                            vCol[v * 3 + 1] = srgbToLinear(g)
                            vCol[v * 3 + 2] = srgbToLinear(b)
                        }
                    }
                } else {
                    for (v in 0 until elem.count) {
                        var x = 0f; var y = 0f; var z = 0f
                        var nx = 0f; var ny = 1f; var nz = 0f
                        var r = 1f; var g = 1f; var b = 1f
                        for (prop in elem.properties) {
                            when (prop) {
                                is PlyProperty.Scalar -> {
                                    val value = readBinaryScalarAsFloat(buffered, prop.type, scratch, scratchBuf)
                                    when (prop.name) {
                                        "x" -> x = value
                                        "y" -> y = value
                                        "z" -> z = value
                                        "nx" -> nx = value
                                        "ny" -> ny = value
                                        "nz" -> nz = value
                                        "red", "r", "diffuse_red" -> r = normalizeColorComponent(value, prop.type)
                                        "green", "g", "diffuse_green" -> g = normalizeColorComponent(value, prop.type)
                                        "blue", "b", "diffuse_blue" -> b = normalizeColorComponent(value, prop.type)
                                    }
                                }
                                is PlyProperty.ListProp -> {
                                    val n = readBinaryScalarAsInt(buffered, prop.countType, scratch, scratchBuf)
                                    skipBytesExact(buffered, n.toLong() * prop.itemType.byteSize)
                                }
                            }
                        }
                        vPos[v * 3] = x; vPos[v * 3 + 1] = y; vPos[v * 3 + 2] = z
                        if (vNorm != null) {
                            val len = sqrt(nx * nx + ny * ny + nz * nz)
                            if (len > 1e-6f && len.isFinite()) {
                                vNorm[v * 3] = nx / len; vNorm[v * 3 + 1] = ny / len; vNorm[v * 3 + 2] = nz / len
                            } else {
                                vNorm[v * 3] = 0f; vNorm[v * 3 + 1] = 1f; vNorm[v * 3 + 2] = 0f
                            }
                        }
                        if (vCol != null) {
                            vCol[v * 3] = srgbToLinear(r)
                            vCol[v * 3 + 1] = srgbToLinear(g)
                            vCol[v * 3 + 2] = srgbToLinear(b)
                        }
                    }
                }
            }

            "face" -> {
                val stride = if (elem.count > MAX_RENDER_TRIANGLES) {
                    (elem.count + MAX_RENDER_TRIANGLES - 1) / MAX_RENDER_TRIANGLES
                } else {
                    1
                }
                val faceIndices = IntArray(64)

                if (plyFormat == PlyFormat.ASCII) {
                    for (f in 0 until elem.count) {
                        val line = readNextNonEmptyLine(buffered) ?: break
                        val tokens = splitWhitespace(line)
                        if (tokens.isEmpty()) continue
                        val count = tokens[0].toIntOrNull() ?: continue
                        val poly = minOf(count, faceIndices.size, tokens.size - 1)
                        if (poly < 3) continue
                        val triInFace = poly - 2
                        sourceTriangles += triInFace
                        if (f % stride != 0 || keptTriangles >= MAX_RENDER_TRIANGLES) continue

                        for (k in 0 until poly) {
                            faceIndices[k] = tokens[k + 1].toIntOrNull() ?: -1
                        }
                        keptTriangles += emitFaceTriangles(
                            faceIndices, poly, vertexCount, vPos, vNorm, vCol,
                            outPositions, outNormals, outColors, MAX_RENDER_TRIANGLES - keptTriangles
                        )
                    }
                } else {
                    for (f in 0 until elem.count) {
                        var polyCount = 0
                        for (prop in elem.properties) {
                            when (prop) {
                                is PlyProperty.ListProp -> {
                                    val count = readBinaryScalarAsInt(buffered, prop.countType, scratch, scratchBuf)
                                    val isIndexList = prop.name == "vertex_indices" || prop.name == "vertex_index"
                                    if (isIndexList) {
                                        polyCount = minOf(count, faceIndices.size)
                                        for (k in 0 until count) {
                                            val idx = readBinaryScalarAsInt(buffered, prop.itemType, scratch, scratchBuf)
                                            if (k < faceIndices.size) faceIndices[k] = idx
                                        }
                                    } else {
                                        skipBytesExact(buffered, count.toLong() * prop.itemType.byteSize)
                                    }
                                }
                                is PlyProperty.Scalar -> {
                                    skipBytesExact(buffered, prop.type.byteSize.toLong())
                                }
                            }
                        }
                        if (polyCount >= 3) {
                            sourceTriangles += (polyCount - 2)
                            if (f % stride == 0 && keptTriangles < MAX_RENDER_TRIANGLES) {
                                keptTriangles += emitFaceTriangles(
                                    faceIndices, polyCount, vertexCount, vPos, vNorm, vCol,
                                    outPositions, outNormals, outColors, MAX_RENDER_TRIANGLES - keptTriangles
                                )
                            }
                        }
                    }
                }
            }

            else -> {
                // Skip unrecognized elements so subsequent vertex/face blocks align cleanly
                if (plyFormat == PlyFormat.ASCII) {
                    repeat(elem.count) { readNextNonEmptyLine(buffered) }
                } else {
                    for (item in 0 until elem.count) {
                        for (prop in elem.properties) {
                            when (prop) {
                                is PlyProperty.Scalar -> skipBytesExact(buffered, prop.type.byteSize.toLong())
                                is PlyProperty.ListProp -> {
                                    val n = readBinaryScalarAsInt(buffered, prop.countType, scratch, scratchBuf)
                                    skipBytesExact(buffered, n.toLong() * prop.itemType.byteSize)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // If PLY is a point cloud (vertices without faces), generate crossed dual-plane micro-triangle splats
    // so points stay visible from every orbit angle instead of vanishing edge-on
    if (keptTriangles == 0 && vertexCount > 0) {
        var minX = Float.POSITIVE_INFINITY; var minY = Float.POSITIVE_INFINITY; var minZ = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY; var maxY = Float.NEGATIVE_INFINITY; var maxZ = Float.NEGATIVE_INFINITY
        for (i in 0 until vertexCount) {
            val x = vPos[i * 3]; val y = vPos[i * 3 + 1]; val z = vPos[i * 3 + 2]
            if (!x.isFinite() || !y.isFinite() || !z.isFinite()) continue
            if (x < minX) minX = x; if (y < minY) minY = y; if (z < minZ) minZ = z
            if (x > maxX) maxX = x; if (y > maxY) maxY = y; if (z > maxZ) maxZ = z
        }
        val radius = maxOf(maxX - minX, maxY - minY, maxZ - minZ).coerceAtLeast(1e-4f) * 0.004f
        val maxPoints = MAX_RENDER_TRIANGLES / 2
        val stride = if (vertexCount > maxPoints) {
            (vertexCount + maxPoints - 1) / maxPoints
        } else 1
        sourceTriangles = vertexCount * 2
        var i = 0
        while (i < vertexCount && keptTriangles + 1 < MAX_RENDER_TRIANGLES) {
            val x = vPos[i * 3]; val y = vPos[i * 3 + 1]; val z = vPos[i * 3 + 2]
            if (x.isFinite() && y.isFinite() && z.isFinite()) {
                val nx = vNorm?.get(i * 3) ?: 0f
                val ny = vNorm?.get(i * 3 + 1) ?: 0f
                val nz = vNorm?.get(i * 3 + 2) ?: 1f
                // Plane 1 (XY)
                outPositions.add3(x, y + radius, z)
                outPositions.add3(x - radius * 0.866f, y - radius * 0.5f, z)
                outPositions.add3(x + radius * 0.866f, y - radius * 0.5f, z)
                outNormals.add3(nx, ny, nz); outNormals.add3(nx, ny, nz); outNormals.add3(nx, ny, nz)
                // Plane 2 (YZ, orthogonal so point remains visible edge-on)
                outPositions.add3(x, y + radius, z)
                outPositions.add3(x, y - radius * 0.5f, z - radius * 0.866f)
                outPositions.add3(x, y - radius * 0.5f, z + radius * 0.866f)
                val nx2 = if (vNorm != null) nx else 1f
                val ny2 = if (vNorm != null) ny else 0f
                val nz2 = if (vNorm != null) nz else 0f
                outNormals.add3(nx2, ny2, nz2); outNormals.add3(nx2, ny2, nz2); outNormals.add3(nx2, ny2, nz2)
                if (vCol != null) {
                    val r = vCol[i * 3]; val g = vCol[i * 3 + 1]; val b = vCol[i * 3 + 2]
                    outColors.add3(r, g, b); outColors.add3(r, g, b); outColors.add3(r, g, b)
                    outColors.add3(r, g, b); outColors.add3(r, g, b); outColors.add3(r, g, b)
                }
                keptTriangles += 2
            }
            i += stride
        }
    }

    require(keptTriangles > 0) { "PLY file contains no geometry" }

    return normalizeMesh(
        ParsedMesh(
            positions = outPositions.toFloatArray(),
            normals = outNormals.toFloatArray(),
            colors = if (vCol != null && outColors.size == keptTriangles * 9) outColors.toFloatArray() else null,
            triangleCount = keptTriangles,
            sourceTriangleCount = sourceTriangles.coerceAtLeast(keptTriangles),
            formatBadge = "PLY"
        ),
        targetUnits
    )
}

private fun emitFaceTriangles(
    faceIndices: IntArray,
    polyCount: Int,
    vertexCount: Int,
    vPos: FloatArray,
    vNorm: FloatArray?,
    vCol: FloatArray?,
    outPositions: FloatList,
    outNormals: FloatList,
    outColors: FloatList,
    remainingBudget: Int
): Int {
    var added = 0
    val i0 = faceIndices[0]
    if (i0 !in 0 until vertexCount) return 0
    for (k in 1 until polyCount - 1) {
        if (added >= remainingBudget) break
        val i1 = faceIndices[k]
        val i2 = faceIndices[k + 1]
        if (i1 !in 0 until vertexCount || i2 !in 0 until vertexCount) continue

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

        if (vCol != null) {
            outColors.add3(vCol[i0 * 3], vCol[i0 * 3 + 1], vCol[i0 * 3 + 2])
            outColors.add3(vCol[i1 * 3], vCol[i1 * 3 + 1], vCol[i1 * 3 + 2])
            outColors.add3(vCol[i2 * 3], vCol[i2 * 3 + 1], vCol[i2 * 3 + 2])
        }
        added++
    }
    return added
}

private fun normalizeColorComponent(value: Float, type: PlyScalarType): Float = when (type) {
    PlyScalarType.UCHAR, PlyScalarType.CHAR -> (value / 255f).coerceIn(0f, 1f)
    PlyScalarType.USHORT, PlyScalarType.SHORT -> (value / 65535f).coerceIn(0f, 1f)
    else -> if (value > 1f) (value / 255f).coerceIn(0f, 1f) else value.coerceIn(0f, 1f)
}

private const val MAX_PLY_ASCII_LINE_CHARS = 8192

private fun readAsciiLine(stream: InputStream): String? {
    val sb = StringBuilder(64)
    var readAny = false
    while (true) {
        val b = stream.read()
        if (b == -1) return if (readAny) sb.toString() else null
        readAny = true
        if (b == '\n'.code) break
        if (b != '\r'.code) {
            if (sb.length >= MAX_PLY_ASCII_LINE_CHARS) {
                throw IllegalArgumentException("PLY line exceeds maximum supported length")
            }
            sb.append(b.toChar())
        }
    }
    return sb.toString()
}

private fun readNextNonEmptyLine(stream: InputStream): String? {
    while (true) {
        val line = readAsciiLine(stream) ?: return null
        val trimmed = line.trim()
        if (trimmed.isNotEmpty()) return trimmed
    }
}

private fun readBinaryScalarAsFloat(
    stream: InputStream,
    type: PlyScalarType,
    scratch: ByteArray,
    buf: ByteBuffer
): Float {
    val got = readFully(stream, scratch, 0, type.byteSize)
    if (got < type.byteSize) throw java.io.EOFException("Unexpected EOF in binary PLY")
    buf.position(0)
    return when (type) {
        PlyScalarType.CHAR -> buf.get().toFloat()
        PlyScalarType.UCHAR -> (buf.get().toInt() and 0xFF).toFloat()
        PlyScalarType.SHORT -> buf.short.toFloat()
        PlyScalarType.USHORT -> (buf.short.toInt() and 0xFFFF).toFloat()
        PlyScalarType.INT -> buf.int.toFloat()
        PlyScalarType.UINT -> (buf.int.toLong() and 0xFFFFFFFFL).toFloat()
        PlyScalarType.FLOAT -> buf.float
        PlyScalarType.DOUBLE -> buf.double.toFloat()
    }
}

private fun readBinaryScalarAsInt(
    stream: InputStream,
    type: PlyScalarType,
    scratch: ByteArray,
    buf: ByteBuffer
): Int {
    val got = readFully(stream, scratch, 0, type.byteSize)
    if (got < type.byteSize) throw java.io.EOFException("Unexpected EOF in binary PLY")
    buf.position(0)
    return when (type) {
        PlyScalarType.CHAR -> buf.get().toInt()
        PlyScalarType.UCHAR -> buf.get().toInt() and 0xFF
        PlyScalarType.SHORT -> buf.short.toInt()
        PlyScalarType.USHORT -> buf.short.toInt() and 0xFFFF
        PlyScalarType.INT -> buf.int
        PlyScalarType.UINT -> buf.int
        PlyScalarType.FLOAT -> buf.float.toInt()
        PlyScalarType.DOUBLE -> buf.double.toInt()
    }
}

private fun skipBytesExact(stream: InputStream, count: Long) {
    var remaining = count
    while (remaining > 0L) {
        val skipped = stream.skip(remaining)
        if (skipped <= 0L) {
            if (stream.read() == -1) break
            remaining--
        } else {
            remaining -= skipped
        }
    }
}
