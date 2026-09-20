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

@Composable
fun CanvasViewport(
    state: CanvasState,
    surfaceColor: Color,
    patternColor: Color,
    onTapEmptyForText: (Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var textDragOffset by remember { mutableStateOf<Offset?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    when (state.activeTool) {
                        CanvasTool.HAND -> {
                            Modifier.pointerInput(Unit) {
                                detectTransformGestures { centroid, pan, zoom, _ ->
                                    val newZoom = (state.zoomScale * zoom).coerceIn(0.5f, 5f)
                                    state.panOffset += pan
                                    state.zoomScale = newZoom
                                }
                            }
                        }
                        CanvasTool.ERASER -> {
                            Modifier.pointerInput(state.zoomScale, state.panOffset) {
                                detectDragGestures(
                                    onDragStart = { screenOffset ->
                                        val world = (screenOffset - state.panOffset) / state.zoomScale
                                        if (state.eraseStrokesAt(world)) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val world = (change.position - state.panOffset) / state.zoomScale
                                        if (state.eraseStrokesAt(world)) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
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
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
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
            // Draw background
            with(CanvasBackgroundRenderer) {
                drawCanvasBackground(
                    backgroundMode = state.backgroundMode,
                    backgroundColor = surfaceColor,
                    patternColor = patternColor,
                    panOffset = state.panOffset,
                    zoomScale = state.zoomScale
                )
            }

            // Draw strokes with pan & zoom transform
            withTransform({
                translate(state.panOffset.x, state.panOffset.y)
                scale(state.zoomScale, state.zoomScale, Offset.Zero)
            }) {
                for (stroke in state.strokes) {
                    with(CanvasStrokeRenderer) {
                        drawCommittedStroke(stroke)
                    }
                }

                with(CanvasStrokeRenderer) {
                    drawActivePreview(
                        points = state.activeStrokePoints,
                        tool = state.activeTool,
                        color = state.activeColor,
                        width = state.strokeWidth,
                        penStyle = state.penStyle,
                        shapeType = state.shapeType,
                        isFilled = state.shapeFilled
                    )
                }
            }
        }

        // Render interactive text items
        for (textItem in state.textItems) {
            val isSelected = state.selectedTextId == textItem.id
            val screenX = (textItem.position.x * state.zoomScale + state.panOffset.x).roundToInt()
            val screenY = (textItem.position.y * state.zoomScale + state.panOffset.y).roundToInt()

            Box(
                modifier = Modifier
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
                    fontSize = (textItem.fontSizeSp * state.zoomScale).coerceIn(8f, 120f).sp
                )
            }
        }
    }
}
