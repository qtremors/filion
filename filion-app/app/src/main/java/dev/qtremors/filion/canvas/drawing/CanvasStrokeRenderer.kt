package dev.qtremors.filion.canvas.drawing

import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import dev.qtremors.filion.canvas.input.CanvasStylusHelper
import dev.qtremors.filion.canvas.model.CanvasShapeType
import dev.qtremors.filion.canvas.model.CanvasStroke
import dev.qtremors.filion.canvas.model.CanvasStylusPoint
import dev.qtremors.filion.canvas.model.CanvasTextItem
import dev.qtremors.filion.canvas.model.CanvasTool
import dev.qtremors.filion.canvas.model.PenStyle
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/**
 * Caches prebuilt Compose Path and styled offset lists for committed strokes so
 * active drawing frames do not reallocate paths or recompute smoothing/jitter.
 */
class CanvasStrokePathCache {
    private val pathCache = HashMap<Long, Path>()
    private val stylusOffsetCache = HashMap<Long, List<Offset>>()

    fun getOrBuildPath(stroke: CanvasStroke, width: Float): Path {
        return pathCache.getOrPut(stroke.id) {
            CanvasStrokeRenderer.buildPenPath(stroke.points, stroke.penStyle, width)
        }
    }

    fun getOrBuildStylusOffsets(stroke: CanvasStroke, width: Float): List<Offset> {
        return stylusOffsetCache.getOrPut(stroke.id) {
            CanvasStrokeRenderer.styleOffsets(stroke.stylusPoints.map { it.offset }, stroke.penStyle, width)
        }
    }

    fun retainOnly(activeIds: Set<Long>) {
        if (pathCache.isNotEmpty()) {
            pathCache.keys.retainAll(activeIds)
        }
        if (stylusOffsetCache.isNotEmpty()) {
            stylusOffsetCache.keys.retainAll(activeIds)
        }
    }

    fun clear() {
        pathCache.clear()
        stylusOffsetCache.clear()
    }

    val size: Int get() = pathCache.size + stylusOffsetCache.size
}

/**
 * Renders vector strokes, pressure-sensitive stylus strokes, shapes, and arrows
 * on Compose DrawScope and Android Canvas.
 */
object CanvasStrokeRenderer {

    fun DrawScope.drawCommittedStroke(
        stroke: CanvasStroke,
        cache: CanvasStrokePathCache? = null
    ) {
        when (stroke.tool) {
            CanvasTool.PEN -> {
                if (stroke.isFromStylus && stroke.stylusPoints.size >= 2) {
                    val offsets = cache?.getOrBuildStylusOffsets(stroke, stroke.strokeWidth)
                        ?: styleOffsets(stroke.stylusPoints.map { it.offset }, stroke.penStyle, stroke.strokeWidth)
                    drawPressureSensitiveStroke(
                        stylusPoints = stroke.stylusPoints,
                        styledOffsets = offsets,
                        color = stroke.color,
                        baseWidth = stroke.strokeWidth,
                        baseAlpha = 1f
                    )
                } else if (stroke.points.size >= 2 && cache != null) {
                    drawCachedPenPath(
                        path = cache.getOrBuildPath(stroke, stroke.strokeWidth),
                        color = stroke.color,
                        width = stroke.strokeWidth,
                        alpha = 1f
                    )
                } else {
                    drawPenStroke(stroke.points, stroke.color, stroke.strokeWidth, stroke.penStyle, 1f)
                }
            }
            CanvasTool.HIGHLIGHTER -> {
                val width = stroke.strokeWidth * 2.5f
                if (stroke.isFromStylus && stroke.stylusPoints.size >= 2) {
                    val offsets = cache?.getOrBuildStylusOffsets(stroke, width)
                        ?: styleOffsets(stroke.stylusPoints.map { it.offset }, stroke.penStyle, width)
                    drawPressureSensitiveStroke(
                        stylusPoints = stroke.stylusPoints,
                        styledOffsets = offsets,
                        color = stroke.color,
                        baseWidth = width,
                        baseAlpha = 0.35f
                    )
                } else if (stroke.points.size >= 2 && cache != null) {
                    drawCachedPenPath(
                        path = cache.getOrBuildPath(stroke, width),
                        color = stroke.color,
                        width = width,
                        alpha = 0.35f
                    )
                } else {
                    drawPenStroke(stroke.points, stroke.color, width, stroke.penStyle, 0.35f)
                }
            }
            CanvasTool.ARROW -> {
                if (stroke.points.size >= 2) {
                    drawArrow(stroke.points.first(), stroke.points.last(), stroke.color, stroke.strokeWidth)
                }
            }
            CanvasTool.SHAPE -> {
                if (stroke.points.size >= 2) {
                    drawShape(
                        start = stroke.points.first(),
                        end = stroke.points.last(),
                        shapeType = stroke.shapeType,
                        color = stroke.color,
                        width = stroke.strokeWidth,
                        isFilled = stroke.isFilled
                    )
                }
            }
            CanvasTool.ERASER, CanvasTool.TEXT, CanvasTool.HAND, CanvasTool.EYEDROPPER -> Unit
        }
    }

    fun DrawScope.drawActivePreview(
        points: List<Offset>,
        tool: CanvasTool,
        color: Color,
        width: Float,
        penStyle: PenStyle,
        shapeType: CanvasShapeType,
        isFilled: Boolean,
        stylusPoints: List<CanvasStylusPoint> = emptyList(),
        isFromStylus: Boolean = false
    ) {
        if (points.isEmpty()) return
        when (tool) {
            CanvasTool.PEN -> {
                if (isFromStylus && stylusPoints.size >= 2) {
                    val offsets = styleOffsets(stylusPoints.map { it.offset }, penStyle, width)
                    drawPressureSensitiveStroke(stylusPoints, offsets, color, width, 1f)
                } else {
                    drawPenStroke(points, color, width, penStyle, 1f)
                }
            }
            CanvasTool.HIGHLIGHTER -> {
                val effectiveWidth = width * 2.5f
                if (isFromStylus && stylusPoints.size >= 2) {
                    val offsets = styleOffsets(stylusPoints.map { it.offset }, penStyle, effectiveWidth)
                    drawPressureSensitiveStroke(stylusPoints, offsets, color, effectiveWidth, 0.35f)
                } else {
                    drawPenStroke(points, color, effectiveWidth, penStyle, 0.35f)
                }
            }
            CanvasTool.ARROW -> {
                if (points.size >= 2) {
                    drawArrow(points.first(), points.last(), color, width)
                }
            }
            CanvasTool.SHAPE -> {
                if (points.size >= 2) {
                    drawShape(points.first(), points.last(), shapeType, color, width, isFilled)
                }
            }
            CanvasTool.ERASER -> {
                val last = points.last()
                drawCircle(
                    color = Color.Gray.copy(alpha = 0.5f),
                    radius = 20f,
                    center = last,
                    style = Stroke(width = 2f)
                )
            }
            CanvasTool.TEXT, CanvasTool.HAND, CanvasTool.EYEDROPPER -> Unit
        }
    }

    internal fun buildPenPath(
        points: List<Offset>,
        penStyle: PenStyle,
        width: Float
    ): Path {
        val path = Path()
        if (points.isEmpty()) return path
        val renderPoints = styleOffsets(points, penStyle, width)
        path.moveTo(renderPoints[0].x, renderPoints[0].y)
        for (i in 1 until renderPoints.size) {
            val prev = renderPoints[i - 1]
            val curr = renderPoints[i]
            val midX = (prev.x + curr.x) / 2f
            val midY = (prev.y + curr.y) / 2f
            path.quadraticTo(prev.x, prev.y, midX, midY)
        }
        path.lineTo(renderPoints.last().x, renderPoints.last().y)
        return path
    }

    internal fun styleOffsets(
        points: List<Offset>,
        penStyle: PenStyle,
        strokeWidth: Float
    ): List<Offset> = when (penStyle) {
        PenStyle.SMOOTH -> smoothPoints(points)
        PenStyle.ROUGH -> roughenPoints(points, strokeWidth)
        PenStyle.NORMAL -> points
    }

    private fun DrawScope.drawCachedPenPath(
        path: Path,
        color: Color,
        width: Float,
        alpha: Float
    ) {
        val drawColor = color.copy(alpha = color.alpha * alpha)
        val strokeStyle = Stroke(
            width = width.coerceAtLeast(1f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        drawPath(path, color = drawColor, style = strokeStyle)
    }

    private fun DrawScope.drawPressureSensitiveStroke(
        stylusPoints: List<CanvasStylusPoint>,
        styledOffsets: List<Offset>,
        color: Color,
        baseWidth: Float,
        baseAlpha: Float
    ) {
        if (stylusPoints.isEmpty()) return
        if (stylusPoints.size == 1) {
            val pt = stylusPoints.first()
            val radius = CanvasStylusHelper.calculatePressureWidth(baseWidth, pt.pressure) / 2f
            val alpha = CanvasStylusHelper.calculateTiltAlpha(pt.tilt, color.alpha * baseAlpha)
            drawCircle(color = color.copy(alpha = alpha), radius = radius, center = pt.offset)
            return
        }

        for (i in 0 until stylusPoints.size - 1) {
            val s0 = stylusPoints[i]
            val s1 = stylusPoints[i + 1]
            val p0 = styledOffsets[i]
            val p1 = styledOffsets[i + 1]
            val avgPressure = (s0.pressure + s1.pressure) / 2f
            val avgTilt = (s0.tilt + s1.tilt) / 2f
            val segWidth = CanvasStylusHelper.calculatePressureWidth(baseWidth, avgPressure)
            val segAlpha = CanvasStylusHelper.calculateTiltAlpha(avgTilt, color.alpha * baseAlpha)
            drawLine(
                color = color.copy(alpha = segAlpha),
                start = p0,
                end = p1,
                strokeWidth = segWidth,
                cap = StrokeCap.Round
            )
        }
    }

    private fun DrawScope.drawPenStroke(
        points: List<Offset>,
        color: Color,
        width: Float,
        penStyle: PenStyle,
        alpha: Float
    ) {
        if (points.isEmpty()) return
        val drawColor = color.copy(alpha = color.alpha * alpha)
        if (points.size == 1) {
            drawCircle(color = drawColor, radius = width / 2f, center = points[0])
            return
        }
        val path = buildPenPath(points, penStyle, width)
        drawCachedPenPath(path, color, width, alpha)
    }

    private fun smoothPoints(points: List<Offset>): List<Offset> {
        if (points.size < 3) return points
        val result = ArrayList<Offset>(points.size)
        result.add(points.first())
        for (i in 1 until points.size - 1) {
            val p0 = points[i - 1]
            val p1 = points[i]
            val p2 = points[i + 1]
            val sx = 0.25f * p0.x + 0.5f * p1.x + 0.25f * p2.x
            val sy = 0.25f * p0.y + 0.5f * p1.y + 0.25f * p2.y
            result.add(Offset(sx, sy))
        }
        result.add(points.last())
        return result
    }

    private fun roughenPoints(points: List<Offset>, strokeWidth: Float): List<Offset> {
        if (points.size < 3) return points
        val maxJitter = (strokeWidth * 0.2f).coerceIn(0.5f, 3.5f)
        val result = ArrayList<Offset>(points.size)
        result.add(points.first())
        for (i in 1 until points.size - 1) {
            val pt = points[i]
            val jx = (sin(i * 12.9898) * maxJitter).toFloat()
            val jy = (cos(i * 78.233) * maxJitter).toFloat()
            result.add(Offset(pt.x + jx, pt.y + jy))
        }
        result.add(points.last())
        return result
    }

    fun DrawScope.drawArrow(start: Offset, end: Offset, color: Color, width: Float) {
        val dx = (end.x - start.x).toDouble()
        val dy = (end.y - start.y).toDouble()
        val angle = atan2(dy, dx)
        val arrowLength = (width * 3.5f).coerceIn(16f, 48f)
        val wingAngle = Math.PI / 6.0

        val wing1 = Offset(
            (end.x - arrowLength * cos(angle - wingAngle)).toFloat(),
            (end.y - arrowLength * sin(angle - wingAngle)).toFloat()
        )
        val wing2 = Offset(
            (end.x - arrowLength * cos(angle + wingAngle)).toFloat(),
            (end.y - arrowLength * sin(angle + wingAngle)).toFloat()
        )
        val arrowBase = Offset(
            (end.x - arrowLength * 0.75f * cos(angle)).toFloat(),
            (end.y - arrowLength * 0.75f * sin(angle)).toFloat()
        )

        drawLine(
            color = color,
            start = start,
            end = arrowBase,
            strokeWidth = width,
            cap = StrokeCap.Round
        )

        val headPath = Path().apply {
            moveTo(end.x, end.y)
            lineTo(wing1.x, wing1.y)
            lineTo(arrowBase.x, arrowBase.y)
            lineTo(wing2.x, wing2.y)
            close()
        }
        drawPath(headPath, color = color, style = Fill)
    }

    fun DrawScope.drawShape(
        start: Offset,
        end: Offset,
        shapeType: CanvasShapeType,
        color: Color,
        width: Float,
        isFilled: Boolean
    ) {
        when (shapeType) {
            CanvasShapeType.LINE -> {
                drawLine(
                    color = color,
                    start = start,
                    end = end,
                    strokeWidth = width,
                    cap = StrokeCap.Round
                )
            }
            CanvasShapeType.RECTANGLE -> {
                val left = min(start.x, end.x)
                val top = min(start.y, end.y)
                val rectWidth = abs(end.x - start.x)
                val rectHeight = abs(end.y - start.y)

                if (isFilled) {
                    drawRect(
                        color = color,
                        topLeft = Offset(left, top),
                        size = Size(rectWidth, rectHeight)
                    )
                } else {
                    drawRect(
                        color = color,
                        topLeft = Offset(left, top),
                        size = Size(rectWidth, rectHeight),
                        style = Stroke(width = width, join = StrokeJoin.Round)
                    )
                }
            }
            CanvasShapeType.CIRCLE -> {
                val radius = hypot(end.x - start.x, end.y - start.y)
                if (isFilled) {
                    drawCircle(color = color, radius = radius, center = start)
                } else {
                    drawCircle(
                        color = color,
                        radius = radius,
                        center = start,
                        style = Stroke(width = width)
                    )
                }
            }
            CanvasShapeType.TRIANGLE -> {
                val left = min(start.x, end.x)
                val right = kotlin.math.max(start.x, end.x)
                val top = min(start.y, end.y)
                val bottom = kotlin.math.max(start.y, end.y)
                val topX = (left + right) / 2f

                val trianglePath = Path().apply {
                    moveTo(topX, top)
                    lineTo(right, bottom)
                    lineTo(left, bottom)
                    close()
                }
                if (isFilled) {
                    drawPath(trianglePath, color = color, style = Fill)
                } else {
                    drawPath(trianglePath, color = color, style = Stroke(width = width, join = StrokeJoin.Round))
                }
            }
        }
    }

    /**
     * Render strokes onto an Android software Canvas (for bitmap export).
     */
    fun renderStrokesToAndroidCanvas(
        canvas: android.graphics.Canvas,
        strokes: List<CanvasStroke>,
        textItems: List<CanvasTextItem>
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        for (stroke in strokes) {
            if (stroke.points.isEmpty()) continue
            paint.color = stroke.color.toArgb()
            val effectiveAlpha = (stroke.alpha * 255).toInt().coerceIn(0, 255)
            paint.alpha = effectiveAlpha

            when (stroke.tool) {
                CanvasTool.PEN, CanvasTool.HIGHLIGHTER -> {
                    val baseWidth = if (stroke.tool == CanvasTool.HIGHLIGHTER) {
                        stroke.strokeWidth * 2.5f
                    } else {
                        stroke.strokeWidth
                    }
                    if (stroke.isFromStylus && stroke.stylusPoints.size >= 2) {
                        paint.style = Paint.Style.STROKE
                        val styledOffsets = styleOffsets(
                            stroke.stylusPoints.map { it.offset },
                            stroke.penStyle,
                            baseWidth
                        )
                        for (i in 0 until stroke.stylusPoints.size - 1) {
                            val s0 = stroke.stylusPoints[i]
                            val s1 = stroke.stylusPoints[i + 1]
                            val p0 = styledOffsets[i]
                            val p1 = styledOffsets[i + 1]
                            val avgPressure = (s0.pressure + s1.pressure) / 2f
                            val avgTilt = (s0.tilt + s1.tilt) / 2f
                            paint.strokeWidth = CanvasStylusHelper.calculatePressureWidth(baseWidth, avgPressure)
                            val segAlpha = CanvasStylusHelper.calculateTiltAlpha(avgTilt, stroke.alpha)
                            paint.alpha = (segAlpha * 255).toInt().coerceIn(0, 255)
                            canvas.drawLine(p0.x, p0.y, p1.x, p1.y, paint)
                        }
                    } else if (stroke.points.size == 1) {
                        paint.style = Paint.Style.FILL
                        canvas.drawCircle(stroke.points[0].x, stroke.points[0].y, baseWidth / 2f, paint)
                    } else {
                        paint.style = Paint.Style.STROKE
                        paint.strokeWidth = baseWidth
                        val pts = styleOffsets(stroke.points, stroke.penStyle, baseWidth)
                        val path = android.graphics.Path()
                        path.moveTo(pts[0].x, pts[0].y)
                        for (i in 1 until pts.size) {
                            val prev = pts[i - 1]
                            val curr = pts[i]
                            val midX = (prev.x + curr.x) / 2f
                            val midY = (prev.y + curr.y) / 2f
                            path.quadTo(prev.x, prev.y, midX, midY)
                        }
                        path.lineTo(pts.last().x, pts.last().y)
                        canvas.drawPath(path, paint)
                    }
                }
                CanvasTool.ARROW -> {
                    if (stroke.points.size >= 2) {
                        val start = stroke.points.first()
                        val end = stroke.points.last()
                        paint.style = Paint.Style.STROKE
                        paint.strokeWidth = stroke.strokeWidth
                        val dx = (end.x - start.x).toDouble()
                        val dy = (end.y - start.y).toDouble()
                        val angle = atan2(dy, dx)
                        val arrowLength = (stroke.strokeWidth * 3.5f).coerceIn(16f, 48f)
                        val wingAngle = Math.PI / 6.0

                        val wing1X = (end.x - arrowLength * cos(angle - wingAngle)).toFloat()
                        val wing1Y = (end.y - arrowLength * sin(angle - wingAngle)).toFloat()
                        val wing2X = (end.x - arrowLength * cos(angle + wingAngle)).toFloat()
                        val wing2Y = (end.y - arrowLength * sin(angle + wingAngle)).toFloat()
                        val basePointX = (end.x - arrowLength * 0.75f * cos(angle)).toFloat()
                        val basePointY = (end.y - arrowLength * 0.75f * sin(angle)).toFloat()

                        canvas.drawLine(start.x, start.y, basePointX, basePointY, paint)

                        val headPath = android.graphics.Path().apply {
                            moveTo(end.x, end.y)
                            lineTo(wing1X, wing1Y)
                            lineTo(basePointX, basePointY)
                            lineTo(wing2X, wing2Y)
                            close()
                        }
                        paint.style = Paint.Style.FILL
                        canvas.drawPath(headPath, paint)
                    }
                }
                CanvasTool.SHAPE -> {
                    if (stroke.points.size >= 2) {
                        val start = stroke.points.first()
                        val end = stroke.points.last()
                        paint.style = if (stroke.isFilled) Paint.Style.FILL else Paint.Style.STROKE
                        paint.strokeWidth = stroke.strokeWidth

                        when (stroke.shapeType) {
                            CanvasShapeType.LINE -> {
                                paint.style = Paint.Style.STROKE
                                canvas.drawLine(start.x, start.y, end.x, end.y, paint)
                            }
                            CanvasShapeType.RECTANGLE -> {
                                val left = min(start.x, end.x)
                                val top = min(start.y, end.y)
                                val right = kotlin.math.max(start.x, end.x)
                                val bottom = kotlin.math.max(start.y, end.y)
                                canvas.drawRect(left, top, right, bottom, paint)
                            }
                            CanvasShapeType.CIRCLE -> {
                                val radius = hypot(end.x - start.x, end.y - start.y)
                                canvas.drawCircle(start.x, start.y, radius, paint)
                            }
                            CanvasShapeType.TRIANGLE -> {
                                val left = min(start.x, end.x)
                                val right = kotlin.math.max(start.x, end.x)
                                val top = min(start.y, end.y)
                                val bottom = kotlin.math.max(start.y, end.y)
                                val topX = (left + right) / 2f

                                val trianglePath = android.graphics.Path().apply {
                                    moveTo(topX, top)
                                    lineTo(right, bottom)
                                    lineTo(left, bottom)
                                    close()
                                }
                                canvas.drawPath(trianglePath, paint)
                            }
                        }
                    }
                }
                CanvasTool.ERASER, CanvasTool.TEXT, CanvasTool.HAND, CanvasTool.EYEDROPPER -> Unit
            }
        }

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        for (item in textItems) {
            textPaint.color = item.color.toArgb()
            textPaint.textSize = item.fontSizeSp * 2.5f
            textPaint.typeface = when (item.fontStyle) {
                dev.qtremors.filion.canvas.model.CanvasFontStyle.SANS -> android.graphics.Typeface.SANS_SERIF
                dev.qtremors.filion.canvas.model.CanvasFontStyle.CURSIVE -> android.graphics.Typeface.create("cursive", android.graphics.Typeface.NORMAL)
                dev.qtremors.filion.canvas.model.CanvasFontStyle.SERIF -> android.graphics.Typeface.SERIF
                dev.qtremors.filion.canvas.model.CanvasFontStyle.MONOSPACE -> android.graphics.Typeface.MONOSPACE
            }
            val lines = item.text.split("\n")
            val lineHeight = textPaint.fontSpacing
            lines.forEachIndexed { lineIdx, line ->
                canvas.drawText(line, item.position.x, item.position.y + textPaint.textSize + lineIdx * lineHeight, textPaint)
            }
        }
    }
}
