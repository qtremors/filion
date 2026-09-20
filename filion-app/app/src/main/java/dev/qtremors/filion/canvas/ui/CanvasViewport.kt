package dev.qtremors.filion.canvas.ui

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.qtremors.filion.canvas.drawing.CanvasBackgroundRenderer
import dev.qtremors.filion.canvas.drawing.CanvasStrokeRenderer
import dev.qtremors.filion.canvas.model.CanvasTool
import dev.qtremors.filion.canvas.state.CanvasState
import dev.qtremors.filion.theme.bounceClickable
import kotlin.math.roundToInt

import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontFamily
import dev.qtremors.filion.canvas.model.CanvasFontStyle
import kotlin.math.hypot

@Composable
fun CanvasViewport(
    state: CanvasState,
    surfaceColor: Color,
    patternColor: Color,
    onTapEmptyForText: (Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var eraserTouchPoint by remember { mutableStateOf<Offset?>(null) }
    var lastHapticPos by remember { mutableStateOf(Offset.Zero) }
    var accumulatedDistance by remember { mutableFloatStateOf(0f) }

    val effectiveBgColor = state.customBackgroundColor ?: surfaceColor

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                // Continuous two-finger pinch-to-zoom and pan anytime
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        if (zoom != 1f || state.activeTool == CanvasTool.HAND) {
                            val newZoom = (state.zoomScale * zoom).coerceIn(0.25f, 6f)
                            state.panOffset += pan
                            state.zoomScale = newZoom
                        }
                    }
                }
                .then(
                    when (state.activeTool) {
                        CanvasTool.HAND -> Modifier
                        CanvasTool.ERASER -> {
                            Modifier.pointerInput(state.zoomScale, state.panOffset) {
                                detectDragGestures(
                                    onDragStart = { screenOffset ->
                                        eraserTouchPoint = screenOffset
                                        lastHapticPos = screenOffset
                                        accumulatedDistance = 0f
                                        val world = (screenOffset - state.panOffset) / state.zoomScale
                                        if (state.eraseStrokesAt(world)) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        eraserTouchPoint = change.position
                                        val dist = (change.position - lastHapticPos).getDistance()
                                        accumulatedDistance += dist
                                        lastHapticPos = change.position
                                        val world = (change.position - state.panOffset) / state.zoomScale
                                        if (state.eraseStrokesAt(world) || accumulatedDistance >= 40f) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            if (accumulatedDistance >= 40f) accumulatedDistance = 0f
                                        }
                                    },
                                    onDragEnd = {
                                        eraserTouchPoint = null
                                    },
                                    onDragCancel = {
                                        eraserTouchPoint = null
                                    }
                                )
                            }
                        }
                        CanvasTool.TEXT -> {
                            Modifier.pointerInput(state.zoomScale, state.panOffset) {
                                detectTapGestures { screenOffset ->
                                    val world = (screenOffset - state.panOffset) / state.zoomScale
                                    state.selectedTextId = null
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onTapEmptyForText(world)
                                }
                            }
                        }
                        CanvasTool.PEN, CanvasTool.HIGHLIGHTER, CanvasTool.ARROW, CanvasTool.SHAPE -> {
                            Modifier.pointerInput(state.activeTool, state.zoomScale, state.panOffset) {
                                detectDragGestures(
                                    onDragStart = { screenOffset ->
                                        val world = (screenOffset - state.panOffset) / state.zoomScale
                                        state.activeStrokePoints = listOf(world)
                                        state.closePanels()
                                        lastHapticPos = screenOffset
                                        accumulatedDistance = 0f
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val dist = (change.position - lastHapticPos).getDistance()
                                        accumulatedDistance += dist
                                        lastHapticPos = change.position
                                        if (accumulatedDistance >= 36f) {
                                            accumulatedDistance = 0f
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }

                                        val world = (change.position - state.panOffset) / state.zoomScale
                                        if (state.activeTool == CanvasTool.ARROW || state.activeTool == CanvasTool.SHAPE) {
                                            val start = state.activeStrokePoints.firstOrNull() ?: world
                                            state.activeStrokePoints = listOf(start, world)
                                        } else {
                                            state.activeStrokePoints = state.activeStrokePoints + world
                                        }
                                    },
                                    onDragEnd = {
                                        state.commitCurrentStroke()
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    },
                                    onDragCancel = {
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
                // Draw underlay photo if present
                state.underlayImage?.let { underlay ->
                    drawImage(
                        image = underlay.bitmap.asImageBitmap(),
                        topLeft = underlay.position,
                        alpha = underlay.alpha
                    )
                }

                for (stroke in state.strokes) {
                    with(CanvasStrokeRenderer) {
                        drawCommittedStroke(stroke)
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
                        isFilled = state.shapeFilled
                    )
                }
            }

            // Translucent eraser footprint ring
            if (state.activeTool == CanvasTool.ERASER && eraserTouchPoint != null) {
                val pt = eraserTouchPoint!!
                val eraserRadiusPx = 24.dp.toPx()
                drawCircle(
                    color = Color.Gray.copy(alpha = 0.2f),
                    radius = eraserRadiusPx,
                    center = pt
                )
                drawCircle(
                    color = Color.Gray.copy(alpha = 0.6f),
                    radius = eraserRadiusPx,
                    center = pt,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
                )
            }
        }

        // Render interactive text items with unconstrained width & no letter-by-letter wrapping
        for (textItem in state.textItems) {
            val isSelected = state.selectedTextId == textItem.id
            val screenX = (textItem.position.x * state.zoomScale + state.panOffset.x).roundToInt()
            val screenY = (textItem.position.y * state.zoomScale + state.panOffset.y).roundToInt()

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
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val worldDelta = dragAmount / state.zoomScale
                                val updated = textItem.copy(position = textItem.position + worldDelta)
                                state.updateText(updated)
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
