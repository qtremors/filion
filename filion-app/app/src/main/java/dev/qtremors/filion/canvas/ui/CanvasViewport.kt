package dev.qtremors.filion.canvas.ui

import android.view.MotionEvent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.compositeOver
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
import dev.qtremors.filion.canvas.state.strokeHitsPoint
import dev.qtremors.filion.settings.CanvasHapticsLevel
import kotlin.math.roundToInt

private enum class CanvasGestureMode {
    NONE,
    PAN_ZOOM,
    DRAW,
    ERASE,
    TAP_TEXT,
    TAP_EYEDROPPER
}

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
    var stylusButtonHeld by remember { mutableStateOf(false) }
    var lastStylusTilt by remember { mutableFloatStateOf(0f) }
    var lastStylusOrientation by remember { mutableFloatStateOf(0f) }
    var isStylusEraserTipActive by remember { mutableStateOf(false) }
    val strokePathCache = remember(state) { CanvasStrokePathCache() }

    LaunchedEffect(state.strokes) {
        if (state.strokes.isEmpty()) {
            strokePathCache.clear()
        } else {
            strokePathCache.retainOnly(state.strokes.mapTo(HashSet(state.strokes.size)) { it.id })
        }
    }

    val effectiveBgColor = state.customBackgroundColor ?: surfaceColor

    val latestStylusOnly by rememberUpdatedState(stylusOnlyMode)
    val latestHapticsLevel by rememberUpdatedState(hapticsLevel)
    val latestBgColor by rememberUpdatedState(effectiveBgColor)
    val latestOnTapEmptyForText by rememberUpdatedState(onTapEmptyForText)
    val latestOnEyedropperPickColor by rememberUpdatedState(onEyedropperPickColor)
    val latestOnStylusButtonPressed by rememberUpdatedState(onStylusButtonPressed)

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
                            CanvasHaptics.performTap(haptic, latestHapticsLevel)
                            latestOnStylusButtonPressed()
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
                // Single unified gesture recognizer: handles 2-finger pinch/zoom, Stylus-Only finger pan,
                // hardware eraser tip without stray dots, batched undo erasing, and world-accurate eyedropper
                .pointerInput(state) {
                    val touchSlop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val firstDown = awaitFirstDown(requireUnconsumed = false)
                        val downPos = firstDown.position
                        val isStylusPtr = firstDown.type == PointerType.Stylus || firstDown.type == PointerType.Eraser
                        val isHardwareEraser = firstDown.type == PointerType.Eraser || isStylusEraserTipActive
                        val tool = state.activeTool

                        var mode = when {
                            tool == CanvasTool.HAND -> CanvasGestureMode.PAN_ZOOM
                            latestStylusOnly && !isStylusPtr -> CanvasGestureMode.PAN_ZOOM
                            isHardwareEraser || tool == CanvasTool.ERASER -> CanvasGestureMode.ERASE
                            tool == CanvasTool.TEXT -> CanvasGestureMode.TAP_TEXT
                            tool == CanvasTool.EYEDROPPER -> CanvasGestureMode.TAP_EYEDROPPER
                            else -> CanvasGestureMode.DRAW
                        }

                        var movedBeyondSlop = false
                        var lastHapticPos = downPos
                        var accumulatedDistance = 0f
                        var activeDrawStarted = false

                        fun screenToWorld(pos: Offset): Offset = (pos - state.panOffset) / state.zoomScale

                        if (mode == CanvasGestureMode.ERASE) {
                            state.closePanels()
                            state.isActivelyDrawing = true
                            state.beginEraseSession()
                            eraserTouchPoint = downPos
                            val world = screenToWorld(downPos)
                            val worldRadius = state.eraserRadius.dp.toPx() / state.zoomScale
                            if (state.eraseStrokesAt(world, radius = worldRadius)) {
                                CanvasHaptics.performEraseHit(haptic, latestHapticsLevel)
                            }
                            firstDown.consume()
                        } else if (mode == CanvasGestureMode.DRAW) {
                            state.closePanels()
                            firstDown.consume()
                        }

                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val pressed = event.changes.filter { it.pressed }
                                if (pressed.isEmpty()) break

                                // Multi-touch always switches cleanly to pinch-to-zoom / pan
                                if (pressed.size >= 2) {
                                    if (mode == CanvasGestureMode.DRAW) {
                                        state.cancelCurrentStroke()
                                        activeDrawStarted = false
                                    } else if (mode == CanvasGestureMode.ERASE) {
                                        state.endEraseSession()
                                        state.isActivelyDrawing = false
                                        eraserTouchPoint = null
                                    }
                                    mode = CanvasGestureMode.PAN_ZOOM
                                    val centroid = event.calculateCentroid(useCurrent = true)
                                    val pan = event.calculatePan()
                                    val zoom = event.calculateZoom()
                                    if (centroid != Offset.Unspecified && (pan != Offset.Zero || zoom != 1f)) {
                                        state.applyViewportTransform(centroid = centroid, pan = pan, zoom = zoom)
                                    }
                                    event.changes.forEach { it.consume() }
                                    continue
                                }

                                val change = pressed.first()
                                val pos = change.position
                                if (!movedBeyondSlop && (pos - downPos).getDistance() > touchSlop) {
                                    movedBeyondSlop = true
                                }

                                when (mode) {
                                    CanvasGestureMode.PAN_ZOOM -> {
                                        val pan = event.calculatePan()
                                        if (pan != Offset.Zero) {
                                            state.applyViewportTransform(centroid = pos, pan = pan, zoom = 1f)
                                        }
                                        change.consume()
                                    }

                                    CanvasGestureMode.ERASE -> {
                                        change.consume()
                                        eraserTouchPoint = pos
                                        val dist = (pos - lastHapticPos).getDistance()
                                        accumulatedDistance += dist
                                        lastHapticPos = pos
                                        val world = screenToWorld(pos)
                                        val worldRadius = state.eraserRadius.dp.toPx() / state.zoomScale
                                        if (state.eraseStrokesAt(world, radius = worldRadius)) {
                                            CanvasHaptics.performEraseHit(haptic, latestHapticsLevel)
                                            accumulatedDistance = 0f
                                        } else if (accumulatedDistance >= 40f) {
                                            CanvasHaptics.performStrokeTick(haptic, latestHapticsLevel)
                                            accumulatedDistance = 0f
                                        }
                                    }

                                    CanvasGestureMode.DRAW -> {
                                        change.consume()
                                        val ptrIsStylus = change.type == PointerType.Stylus || change.type == PointerType.Eraser
                                        if (latestStylusOnly && !ptrIsStylus) continue

                                        if (!activeDrawStarted) {
                                            activeDrawStarted = true
                                            state.isActivelyDrawing = true
                                            val startWorld = screenToWorld(downPos)
                                            state.activeStrokePoints = listOf(startWorld)
                                            state.isCurrentStrokeStylus = ptrIsStylus
                                            state.activeStylusPoints = if (ptrIsStylus) {
                                                listOf(
                                                    CanvasStylusPoint(
                                                        offset = startWorld,
                                                        pressure = firstDown.pressure.coerceIn(0f, 1f),
                                                        tilt = lastStylusTilt,
                                                        orientation = lastStylusOrientation
                                                    )
                                                )
                                            } else {
                                                emptyList()
                                            }
                                            CanvasHaptics.performTap(haptic, latestHapticsLevel)
                                        }

                                        val world = screenToWorld(pos)
                                        val dist = (pos - lastHapticPos).getDistance()
                                        accumulatedDistance += dist
                                        lastHapticPos = pos
                                        if (accumulatedDistance >= 36f) {
                                            accumulatedDistance = 0f
                                            CanvasHaptics.performStrokeTick(haptic, latestHapticsLevel)
                                        }

                                        if (state.activeTool == CanvasTool.ARROW || state.activeTool == CanvasTool.SHAPE) {
                                            val start = state.activeStrokePoints.firstOrNull() ?: world
                                            state.activeStrokePoints = listOf(start, world)
                                        } else {
                                            state.activeStrokePoints = state.activeStrokePoints + world
                                            if (ptrIsStylus) {
                                                state.isCurrentStrokeStylus = true
                                                state.activeStylusPoints = state.activeStylusPoints + CanvasStylusPoint(
                                                    offset = world,
                                                    pressure = change.pressure.coerceIn(0f, 1f),
                                                    tilt = lastStylusTilt,
                                                    orientation = lastStylusOrientation
                                                )
                                            }
                                        }
                                    }

                                    CanvasGestureMode.TAP_TEXT,
                                    CanvasGestureMode.TAP_EYEDROPPER,
                                    CanvasGestureMode.NONE -> Unit
                                }
                            }

                            when (mode) {
                                CanvasGestureMode.DRAW -> {
                                    if (!activeDrawStarted && !movedBeyondSlop &&
                                        state.activeTool != CanvasTool.ARROW &&
                                        state.activeTool != CanvasTool.SHAPE
                                    ) {
                                        // Single tap with Pen/Highlighter drops a crisp dot
                                        val world = screenToWorld(downPos)
                                        state.activeStrokePoints = listOf(world)
                                        state.isCurrentStrokeStylus = isStylusPtr
                                        if (isStylusPtr) {
                                            state.activeStylusPoints = listOf(
                                                CanvasStylusPoint(
                                                    offset = world,
                                                    pressure = firstDown.pressure.coerceIn(0f, 1f),
                                                    tilt = lastStylusTilt,
                                                    orientation = lastStylusOrientation
                                                )
                                            )
                                        }
                                    }
                                    if (state.activeStrokePoints.isNotEmpty()) {
                                        state.commitCurrentStroke()
                                        CanvasHaptics.performTap(haptic, latestHapticsLevel)
                                    } else {
                                        state.cancelCurrentStroke()
                                    }
                                }

                                CanvasGestureMode.ERASE -> {
                                    state.endEraseSession()
                                    state.isActivelyDrawing = false
                                    eraserTouchPoint = null
                                }

                                CanvasGestureMode.TAP_TEXT -> {
                                    if (!movedBeyondSlop) {
                                        val world = screenToWorld(downPos)
                                        state.selectedTextId = null
                                        CanvasHaptics.performTap(haptic, latestHapticsLevel)
                                        latestOnTapEmptyForText(world)
                                    }
                                }

                                CanvasGestureMode.TAP_EYEDROPPER -> {
                                    if (!movedBeyondSlop) {
                                        val world = screenToWorld(downPos)
                                        val sampled = sampleColorAtWorldPoint(
                                            state = state,
                                            world = world,
                                            hitRadiusWorld = 24.dp.toPx() / state.zoomScale,
                                            effectiveBgColor = latestBgColor
                                        )
                                        CanvasHaptics.performTap(haptic, latestHapticsLevel)
                                        latestOnEyedropperPickColor(sampled)
                                    }
                                }

                                CanvasGestureMode.PAN_ZOOM,
                                CanvasGestureMode.NONE -> Unit
                            }
                        } finally {
                            if (mode == CanvasGestureMode.ERASE) {
                                state.endEraseSession()
                                state.isActivelyDrawing = false
                                eraserTouchPoint = null
                            } else if (mode == CanvasGestureMode.DRAW && state.isActivelyDrawing) {
                                state.cancelCurrentStroke()
                            }
                        }
                    }
                }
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
                    if (!underlay.bitmap.isRecycled) {
                        drawImage(
                            image = underlay.bitmap.asImageBitmap(),
                            topLeft = underlay.position,
                            alpha = underlay.alpha
                        )
                    }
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
        val allowTextInteraction = state.activeTool != CanvasTool.EYEDROPPER &&
            state.activeTool != CanvasTool.ERASER &&
            state.activeTool != CanvasTool.HAND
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
                    .then(
                        if (allowTextInteraction) {
                            Modifier
                                .pointerInput(textItem.id) {
                                    detectTapGestures {
                                        state.selectedTextId = textItem.id
                                        state.activeTool = CanvasTool.TEXT
                                    }
                                }
                                .pointerInput(textItem.id) {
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
                        } else {
                            Modifier
                        }
                    )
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

/**
 * Samples the visible color at a world-space point, checking text items, committed strokes
 * (including shapes & arrows in top-to-bottom Z-order), alpha-blended underlay pixels in world
 * coordinates, and finally the active canvas background.
 */
internal fun sampleColorAtWorldPoint(
    state: CanvasState,
    world: Offset,
    hitRadiusWorld: Float,
    effectiveBgColor: Color
): Color {
    // 1. Check text items in reverse Z-order
    val textHit = state.textItems.lastOrNull { item ->
        val approxWidth = (item.text.length.coerceAtLeast(1) * item.fontSizeSp * 1.4f).coerceAtLeast(48f)
        val approxHeight = (item.fontSizeSp * 2.4f).coerceAtLeast(36f)
        world.x in (item.position.x - 8f)..(item.position.x + approxWidth) &&
            world.y in (item.position.y - 8f)..(item.position.y + approxHeight)
    }
    if (textHit != null) return textHit.color

    // 2. Check strokes (freehand, highlighter, arrows, rectangles, circles, triangles) in reverse Z-order
    val strokeHit = state.strokes.lastOrNull { stroke ->
        strokeHitsPoint(stroke, world, hitRadiusWorld)
    }
    if (strokeHit != null) return strokeHit.color

    // 3. Check underlay image in world coordinates and composite pixel alpha over background
    val underlay = state.underlayImage
    if (underlay != null && !underlay.bitmap.isRecycled) {
        val bmp = underlay.bitmap
        val bx = (world.x - underlay.position.x).roundToInt()
        val by = (world.y - underlay.position.y).roundToInt()
        if (bx in 0 until bmp.width && by in 0 until bmp.height) {
            val rawColor = Color(bmp.getPixel(bx, by))
            val effectiveAlpha = (rawColor.alpha * underlay.alpha).coerceIn(0f, 1f)
            if (effectiveAlpha > 0.02f) {
                return rawColor.copy(alpha = effectiveAlpha).compositeOver(effectiveBgColor)
            }
        }
    }

    return effectiveBgColor
}
