package dev.qtremors.filion.canvas.ui

import android.view.MotionEvent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.qtremors.filion.canvas.drawing.CanvasBackgroundRenderer
import dev.qtremors.filion.canvas.drawing.CanvasStrokePathCache
import dev.qtremors.filion.canvas.drawing.CanvasStrokeRenderer
import dev.qtremors.filion.canvas.input.CanvasStylusHelper
import dev.qtremors.filion.canvas.model.CanvasFontStyle
import dev.qtremors.filion.canvas.model.CanvasStylusPoint
import dev.qtremors.filion.canvas.model.CanvasTextItem
import dev.qtremors.filion.canvas.model.CanvasTool
import dev.qtremors.filion.canvas.state.CanvasState
import dev.qtremors.filion.settings.CanvasHapticsLevel
import kotlin.math.roundToInt

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun CanvasViewport(
    state: CanvasState,
    surfaceColor: Color,
    patternColor: Color,
    hapticsLevel: CanvasHapticsLevel,
    stylusOnlyMode: Boolean,
    onTapEmptyForText: (Offset) -> Unit,
    onEyedropperPickColor: (Color) -> Unit = {},
    onStylusButtonPressed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var eraserTouchPoint by remember { mutableStateOf<Offset?>(null) }
    var stylusHoverPoint by remember { mutableStateOf<Offset?>(null) }
    var lastHapticPos by remember { mutableStateOf(Offset.Zero) }
    var accumulatedDistance by remember { mutableFloatStateOf(0f) }
    var stylusButtonHeld by remember { mutableStateOf(false) }
    var lastStylusTilt by remember { mutableFloatStateOf(0f) }
    var lastStylusOrientation by remember { mutableFloatStateOf(0f) }
    var isStylusEraserTipActive by remember { mutableStateOf(false) }
    val strokePathCache = remember(state) { CanvasStrokePathCache() }

    androidx.compose.runtime.LaunchedEffect(state.strokes) {
        if (state.strokes.isEmpty()) {
            strokePathCache.clear()
        } else {
            strokePathCache.retainOnly(state.strokes.mapTo(HashSet(state.strokes.size)) { it.id })
        }
    }

    val effectiveBgColor = state.customBackgroundColor ?: surfaceColor

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                // Raw MotionEvent inspection for hardware stylus buttons, tilt, eraser tip, and hover cursor
                .pointerInteropFilter { event ->
                    val isStylus = CanvasStylusHelper.isStylus(event)
                    if (isStylus) {
                        lastStylusTilt = event.getAxisValue(MotionEvent.AXIS_TILT, 0).coerceIn(0f, 1.57f)
                        lastStylusOrientation = event.getAxisValue(MotionEvent.AXIS_ORIENTATION, 0)

                        val isButtonDown = CanvasStylusHelper.isStylusButtonPressed(event)
                        if (isButtonDown && !stylusButtonHeld) {
                            stylusButtonHeld = true
                            CanvasHaptics.performTap(haptic, hapticsLevel)
                            onStylusButtonPressed()
                        } else if (!isButtonDown) {
                            stylusButtonHeld = false
                        }

                        isStylusEraserTipActive = CanvasStylusHelper.isEraserTip(event)

                        when (event.actionMasked) {
                            MotionEvent.ACTION_HOVER_ENTER,
                            MotionEvent.ACTION_HOVER_MOVE -> {
                                stylusHoverPoint = Offset(event.x, event.y)
                            }
                            MotionEvent.ACTION_HOVER_EXIT,
                            MotionEvent.ACTION_DOWN,
                            MotionEvent.ACTION_CANCEL -> {
                                stylusHoverPoint = null
                            }
                        }
                    } else if (event.actionMasked == MotionEvent.ACTION_HOVER_EXIT) {
                        stylusHoverPoint = null
                    }
                    false
                }
                // Centroid-anchored multi-touch pinch-to-zoom and pan
                .pointerInput(state.activeTool, stylusOnlyMode) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        val allowPanWithoutZoom = state.activeTool == CanvasTool.HAND || stylusOnlyMode
                        if (zoom != 1f || allowPanWithoutZoom) {
                            state.applyViewportTransform(
                                centroid = centroid,
                                pan = pan,
                                zoom = zoom
                            )
                        }
                    }
                }
                .then(
                    when (state.activeTool) {
                        CanvasTool.HAND -> Modifier
                        CanvasTool.ERASER -> {
                            Modifier.pointerInput(
                                state.zoomScale,
                                state.panOffset,
                                state.eraserRadius,
                                hapticsLevel,
                                stylusOnlyMode
                            ) {
                                detectDragGestures(
                                    onDragStart = { screenOffset ->
                                        state.closePanels()
                                        state.isActivelyDrawing = true
                                        eraserTouchPoint = screenOffset
                                        lastHapticPos = screenOffset
                                        accumulatedDistance = 0f
                                        val world = (screenOffset - state.panOffset) / state.zoomScale
                                        val worldRadius = state.eraserRadius.dp.toPx() / state.zoomScale
                                        if (state.eraseStrokesAt(world, radius = worldRadius)) {
                                            CanvasHaptics.performEraseHit(haptic, hapticsLevel)
                                        }
                                    },
                                    onDrag = { change, _ ->
                                        val isStylusPointer = change.type == PointerType.Stylus ||
                                            change.type == PointerType.Eraser
                                        if (stylusOnlyMode && !isStylusPointer) return@detectDragGestures
                                        change.consume()
                                        eraserTouchPoint = change.position
                                        val dist = (change.position - lastHapticPos).getDistance()
                                        accumulatedDistance += dist
                                        lastHapticPos = change.position
                                        val world = (change.position - state.panOffset) / state.zoomScale
                                        val worldRadius = state.eraserRadius.dp.toPx() / state.zoomScale
                                        if (state.eraseStrokesAt(world, radius = worldRadius)) {
                                            CanvasHaptics.performEraseHit(haptic, hapticsLevel)
                                            accumulatedDistance = 0f
                                        } else if (accumulatedDistance >= 40f) {
                                            CanvasHaptics.performStrokeTick(haptic, hapticsLevel)
                                            accumulatedDistance = 0f
                                        }
                                    },
                                    onDragEnd = {
                                        state.isActivelyDrawing = false
                                        eraserTouchPoint = null
                                    },
                                    onDragCancel = {
                                        state.isActivelyDrawing = false
                                        eraserTouchPoint = null
                                    }
                                )
                            }
                        }
                        CanvasTool.TEXT -> {
                            Modifier.pointerInput(state.zoomScale, state.panOffset, hapticsLevel) {
                                detectTapGestures { screenOffset ->
                                    val world = (screenOffset - state.panOffset) / state.zoomScale
                                    state.selectedTextId = null
                                    CanvasHaptics.performTap(haptic, hapticsLevel)
                                    onTapEmptyForText(world)
                                }
                            }
                        }
                        CanvasTool.EYEDROPPER -> {
                            Modifier.pointerInput(
                                state.zoomScale,
                                state.panOffset,
                                state.strokes,
                                state.underlayImage,
                                effectiveBgColor,
                                hapticsLevel
                            ) {
                                detectTapGestures { screenOffset ->
                                    val world = (screenOffset - state.panOffset) / state.zoomScale
                                    val hitRadius = 24.dp.toPx() / state.zoomScale
                                    val hitRadiusSq = hitRadius * hitRadius
                                    val strokeHit = state.strokes.lastOrNull { stroke ->
                                        stroke.points.any { pt ->
                                            val dx = pt.x - world.x
                                            val dy = pt.y - world.y
                                            dx * dx + dy * dy <= hitRadiusSq
                                        }
                                    }
                                    val sampled = when {
                                        strokeHit != null -> strokeHit.color
                                        state.underlayImage != null && size.width > 0 && size.height > 0 -> {
                                            val bmp = state.underlayImage!!.bitmap
                                            val bx = ((screenOffset.x / size.width.toFloat()) * bmp.width)
                                                .roundToInt().coerceIn(0, bmp.width - 1)
                                            val by = ((screenOffset.y / size.height.toFloat()) * bmp.height)
                                                .roundToInt().coerceIn(0, bmp.height - 1)
                                            Color(bmp.getPixel(bx, by))
                                        }
                                        else -> effectiveBgColor
                                    }
                                    CanvasHaptics.performTap(haptic, hapticsLevel)
                                    onEyedropperPickColor(sampled)
                                }
                            }
                        }
                        CanvasTool.PEN, CanvasTool.HIGHLIGHTER, CanvasTool.ARROW, CanvasTool.SHAPE -> {
                            Modifier.pointerInput(
                                state.activeTool,
                                state.zoomScale,
                                state.panOffset,
                                hapticsLevel,
                                stylusOnlyMode
                            ) {
                                detectDragGestures(
                                    onDragStart = { screenOffset ->
                                        if (stylusOnlyMode && !isStylusEraserTipActive && stylusHoverPoint == null) {
                                            // Defer stroke start until pointer type is confirmed on first drag event
                                            state.cancelCurrentStroke()
                                        }
                                        val world = (screenOffset - state.panOffset) / state.zoomScale
                                        state.closePanels()
                                        lastHapticPos = screenOffset
                                        accumulatedDistance = 0f
                                        if (!stylusOnlyMode) {
                                            state.isActivelyDrawing = true
                                            state.activeStrokePoints = listOf(world)
                                            state.activeStylusPoints = emptyList()
                                            state.isCurrentStrokeStylus = false
                                            CanvasHaptics.performTap(haptic, hapticsLevel)
                                        }
                                    },
                                    onDrag = { change, _ ->
                                        val isStylusPointer = change.type == PointerType.Stylus ||
                                            change.type == PointerType.Eraser
                                        if (stylusOnlyMode && !isStylusPointer) {
                                            return@detectDragGestures
                                        }
                                        change.consume()

                                        val world = (change.position - state.panOffset) / state.zoomScale

                                        // Hardware stylus eraser tip erases directly without switching active tool
                                        if (change.type == PointerType.Eraser || isStylusEraserTipActive) {
                                            state.isActivelyDrawing = true
                                            eraserTouchPoint = change.position
                                            val worldRadius = state.eraserRadius.dp.toPx() / state.zoomScale
                                            if (state.eraseStrokesAt(world, radius = worldRadius)) {
                                                CanvasHaptics.performEraseHit(haptic, hapticsLevel)
                                            }
                                            return@detectDragGestures
                                        }

                                        if (!state.isActivelyDrawing) {
                                            state.isActivelyDrawing = true
                                            CanvasHaptics.performTap(haptic, hapticsLevel)
                                        }

                                        val dist = (change.position - lastHapticPos).getDistance()
                                        accumulatedDistance += dist
                                        lastHapticPos = change.position
                                        if (accumulatedDistance >= 36f) {
                                            accumulatedDistance = 0f
                                            CanvasHaptics.performStrokeTick(haptic, hapticsLevel)
                                        }

                                        if (state.activeTool == CanvasTool.ARROW || state.activeTool == CanvasTool.SHAPE) {
                                            val start = state.activeStrokePoints.firstOrNull() ?: world
                                            state.activeStrokePoints = listOf(start, world)
                                        } else {
                                            state.activeStrokePoints = state.activeStrokePoints + world
                                            if (isStylusPointer) {
                                                state.isCurrentStrokeStylus = true
                                                val sample = CanvasStylusPoint(
                                                    offset = world,
                                                    pressure = change.pressure.coerceIn(0f, 1f),
                                                    tilt = lastStylusTilt,
                                                    orientation = lastStylusOrientation
                                                )
                                                state.activeStylusPoints = state.activeStylusPoints + sample
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        eraserTouchPoint = null
                                        if (state.activeStrokePoints.isNotEmpty()) {
                                            state.commitCurrentStroke()
                                            CanvasHaptics.performTap(haptic, hapticsLevel)
                                        } else {
                                            state.cancelCurrentStroke()
                                        }
                                    },
                                    onDragCancel = {
                                        eraserTouchPoint = null
                                        state.cancelCurrentStroke()
                                    }
                                )
                            }
                        }
                    }
                )
        ) {
            // Draw background (pattern + custom/theme color)
            with(CanvasBackgroundRenderer) {
                drawCanvasBackground(
                    backgroundMode = state.backgroundMode,
                    backgroundColor = effectiveBgColor,
                    patternColor = patternColor,
                    panOffset = state.panOffset,
                    zoomScale = state.zoomScale
                )
            }

            // Draw underlay image and strokes with pan & zoom transform
            withTransform({
                translate(state.panOffset.x, state.panOffset.y)
                scale(state.zoomScale, state.zoomScale, Offset.Zero)
            }) {
                state.underlayImage?.let { underlay ->
                    drawImage(
                        image = underlay.bitmap.asImageBitmap(),
                        topLeft = underlay.position,
                        alpha = underlay.alpha
                    )
                }

                for (stroke in state.strokes) {
                    with(CanvasStrokeRenderer) {
                        drawCommittedStroke(stroke, cache = strokePathCache)
                    }
                }

                val effectiveWidth = when (state.activeTool) {
                    CanvasTool.ARROW -> state.arrowWidth
                    CanvasTool.SHAPE -> state.shapeStrokeWidth
                    else -> state.strokeWidth
                }
                with(CanvasStrokeRenderer) {
                    drawActivePreview(
                        points = state.activeStrokePoints,
                        tool = state.activeTool,
                        color = state.activeColor,
                        width = effectiveWidth,
                        penStyle = state.penStyle,
                        shapeType = state.shapeType,
                        isFilled = state.shapeFilled,
                        stylusPoints = state.activeStylusPoints,
                        isFromStylus = state.isCurrentStrokeStylus
                    )
                }
            }

            // Translucent eraser footprint ring
            if ((state.activeTool == CanvasTool.ERASER || isStylusEraserTipActive) && eraserTouchPoint != null) {
                val pt = eraserTouchPoint!!
                val eraserRadiusPx = state.eraserRadius.dp.toPx()
                drawCircle(
                    color = Color.Gray.copy(alpha = 0.2f),
                    radius = eraserRadiusPx,
                    center = pt
                )
                drawCircle(
                    color = Color.Gray.copy(alpha = 0.6f),
                    radius = eraserRadiusPx,
                    center = pt,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }

            // Stylus hover cursor ring
            val hoverPos = stylusHoverPoint
            if (hoverPos != null && eraserTouchPoint == null) {
                val previewRadius = when (state.activeTool) {
                    CanvasTool.ERASER -> state.eraserRadius.dp.toPx()
                    CanvasTool.HIGHLIGHTER -> (state.strokeWidth * 1.25f * state.zoomScale).coerceIn(6f, 64f)
                    CanvasTool.ARROW -> (state.arrowWidth * 0.5f * state.zoomScale).coerceIn(4f, 48f)
                    CanvasTool.SHAPE -> (state.shapeStrokeWidth * 0.5f * state.zoomScale).coerceIn(4f, 48f)
                    else -> (state.strokeWidth * 0.5f * state.zoomScale).coerceIn(4f, 48f)
                }
                val hoverColor = if (state.activeTool == CanvasTool.ERASER) {
                    Color.Gray.copy(alpha = 0.6f)
                } else {
                    state.activeColor.copy(alpha = 0.55f)
                }
                drawCircle(
                    color = hoverColor,
                    radius = previewRadius,
                    center = hoverPos,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
        }

        // Render interactive text items with unconstrained width and single-undo drag
        for (textItem in state.textItems) {
            val isSelected = state.selectedTextId == textItem.id
            val screenX = (textItem.position.x * state.zoomScale + state.panOffset.x).roundToInt()
            val screenY = (textItem.position.y * state.zoomScale + state.panOffset.y).roundToInt()

            var dragOrigin by remember(textItem.id) { mutableStateOf<CanvasTextItem?>(null) }

            Box(
                modifier = Modifier
                    .wrapContentSize(unbounded = true)
                    .offset { IntOffset(screenX, screenY) }
                    .then(
                        if (isSelected) {
                            Modifier
                                .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                                .padding(4.dp)
                        } else {
                            Modifier.padding(4.dp)
                        }
                    )
                    .pointerInput(textItem.id, state.zoomScale, state.panOffset) {
                        detectTapGestures {
                            state.selectedTextId = textItem.id
                            state.activeTool = CanvasTool.TEXT
                        }
                    }
                    .pointerInput(textItem.id, state.zoomScale, state.panOffset) {
                        detectDragGestures(
                            onDragStart = {
                                dragOrigin = state.textItems.find { it.id == textItem.id }
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val current = state.textItems.find { it.id == textItem.id } ?: return@detectDragGestures
                                val worldDelta = dragAmount / state.zoomScale
                                state.moveTextPreview(textItem.id, current.position + worldDelta)
                            },
                            onDragEnd = {
                                val origin = dragOrigin
                                if (origin != null) {
                                    state.commitTextMove(textItem.id, origin)
                                }
                                dragOrigin = null
                            },
                            onDragCancel = {
                                val origin = dragOrigin
                                if (origin != null) {
                                    state.moveTextPreview(textItem.id, origin.position)
                                }
                                dragOrigin = null
                            }
                        )
                    }
            ) {
                Text(
                    text = textItem.text,
                    color = textItem.color,
                    fontSize = (textItem.fontSizeSp * state.zoomScale).coerceIn(8f, 120f).sp,
                    fontFamily = when (textItem.fontStyle) {
                        CanvasFontStyle.SANS -> FontFamily.SansSerif
                        CanvasFontStyle.CURSIVE -> FontFamily.Cursive
                        CanvasFontStyle.SERIF -> FontFamily.Serif
                        CanvasFontStyle.MONOSPACE -> FontFamily.Monospace
                    },
                    softWrap = false
                )
            }
        }
    }
}
