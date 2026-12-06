package dev.qtremors.filion.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.qtremors.filion.theme.FilionMotion
import dev.qtremors.filion.theme.LocalReducedMotionEnabled
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlin.math.abs

interface FilionScrollbarState {
    val firstVisibleItemIndex: Int
    val totalItemsCount: Int
    val firstVisibleItemScrollOffset: Int
    val isScrollInProgress: Boolean
    val canScroll: Boolean get() = totalItemsCount > 1
    fun scrollFraction(): Float
    fun indexForFraction(fraction: Float): Int
    suspend fun scrollToItem(index: Int)
    suspend fun scrollBy(value: Float): Float
}

data class LazyListScrollbarState(val state: LazyListState) : FilionScrollbarState {
    override val firstVisibleItemIndex: Int get() = state.firstVisibleItemIndex
    override val totalItemsCount: Int get() = state.layoutInfo.totalItemsCount
    override val firstVisibleItemScrollOffset: Int get() = state.firstVisibleItemScrollOffset
    override val isScrollInProgress: Boolean get() = state.isScrollInProgress
    override val canScroll: Boolean get() = state.canScrollForward || state.canScrollBackward

    override fun scrollFraction(): Float {
        val info = state.layoutInfo
        val visible = info.visibleItemsInfo
        if (visible.isEmpty() || info.totalItemsCount <= 1) return 0f
        val stride = representativeStride(
            offsets = visible.map { it.offset },
            sizes = visible.map { it.size },
            spacing = info.mainAxisItemSpacing
        )
        val viewportSize = (info.viewportEndOffset - info.viewportStartOffset).coerceAtLeast(1)
        val estimatedVisibleItems = viewportSize / stride
        return continuousScrollFraction(
            firstVisibleIndex = state.firstVisibleItemIndex.toFloat(),
            firstVisibleOffset = state.firstVisibleItemScrollOffset.toFloat(),
            stride = stride,
            totalItems = info.totalItemsCount,
            estimatedVisibleItems = estimatedVisibleItems,
            canScrollBackward = state.canScrollBackward,
            canScrollForward = state.canScrollForward
        )
    }

    override fun indexForFraction(fraction: Float): Int =
        fractionToIndex(fraction, totalItemsCount)

    override suspend fun scrollToItem(index: Int) = state.scrollToItem(index)
    override suspend fun scrollBy(value: Float): Float = state.scrollBy(value)
}

@Composable
fun FilionFastScrollbar(
    scrollbarState: FilionScrollbarState,
    labelForIndex: (Int) -> String,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    enabled: Boolean = true
) {
    if (!enabled || scrollbarState.totalItemsCount <= 1 || !scrollbarState.canScroll) return

    var isDragging by remember { mutableStateOf(false) }
    var isPressed by remember { mutableStateOf(false) }
    var dragPositionFraction by remember { mutableFloatStateOf(0f) }
    val pendingTarget = remember {
        MutableSharedFlow<Int>(
            extraBufferCapacity = 1,
            onBufferOverflow = BufferOverflow.DROP_OLDEST
        )
    }
    val totalItems by remember(scrollbarState) {
        derivedStateOf { scrollbarState.totalItemsCount }
    }
    val scrollFraction by remember(scrollbarState) {
        derivedStateOf { scrollbarState.scrollFraction() }
    }
    val isScrollInProgress by remember(scrollbarState) {
        derivedStateOf { scrollbarState.isScrollInProgress }
    }
    val isDirectInteraction = isDragging || isPressed
    val activeFraction = if (isDragging) dragPositionFraction else scrollFraction
    val targetIndex = scrollbarState.indexForFraction(activeFraction)
    val tooltipText = remember(targetIndex, labelForIndex) { labelForIndex(targetIndex) }
    val reducedMotion = LocalReducedMotionEnabled.current
    val haptics = rememberFilionHaptics()
    val motionStretch = remember { Animatable(1f) }
    var previousFraction by remember { mutableFloatStateOf(activeFraction) }
    var motionDirection by remember { mutableIntStateOf(1) }
    var lastHapticLabel by remember { mutableStateOf("") }

    LaunchedEffect(tooltipText, isDragging) {
        if (isDragging && tooltipText.isNotBlank() && tooltipText != lastHapticLabel) {
            if (lastHapticLabel.isNotEmpty()) {
                haptics.tick()
            }
            lastHapticLabel = tooltipText
        } else if (!isDragging) {
            lastHapticLabel = ""
        }
    }

    LaunchedEffect(scrollFraction, isDragging) {
        if (!isDragging) {
            dragPositionFraction = scrollFraction
        }
    }

    LaunchedEffect(scrollbarState) {
        pendingTarget.collect { index ->
            scrollbarState.scrollToItem(index)
        }
    }

    LaunchedEffect(activeFraction, reducedMotion) {
        val delta = activeFraction - previousFraction
        previousFraction = activeFraction
        if (reducedMotion) {
            motionStretch.snapTo(1f)
            return@LaunchedEffect
        }
        val stretch = scrollbarStretchForDelta(delta)
        if (stretch == 1f) return@LaunchedEffect
        motionDirection = if (delta > 0f) 1 else -1
        motionStretch.snapTo(stretch)
        motionStretch.animateTo(
            targetValue = 1f,
            animationSpec = FilionMotion.spatialSpring()
        )
    }

    var keepVisible by remember { mutableStateOf(false) }
    LaunchedEffect(isScrollInProgress, isDirectInteraction) {
        if (isScrollInProgress || isDirectInteraction) {
            keepVisible = true
        } else {
            delay(1200)
            keepVisible = false
        }
    }

    val thumbColor by animateColorAsState(
        targetValue = if (isDirectInteraction) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
        },
        animationSpec = FilionMotion.rememberTween(160),
        label = "filionScrollbarThumbColor"
    )
    val scrollbarAlphaState = animateFloatAsState(
        targetValue = if (keepVisible || isDirectInteraction || isScrollInProgress) 1f else 0f,
        animationSpec = FilionMotion.rememberTween(180),
        label = "filionScrollbarAlpha"
    )
    val fastScrollAlphaState = animateFloatAsState(
        targetValue = if (isDirectInteraction && tooltipText.isNotBlank()) 1f else 0f,
        animationSpec = FilionMotion.rememberTween(150),
        label = "filionFastScrollAlpha"
    )

    val isInteractive by remember {
        derivedStateOf { scrollbarAlphaState.value > 0f }
    }
    val showTooltip by remember {
        derivedStateOf { fastScrollAlphaState.value > 0f }
    }
    val latestScrollbarState by rememberUpdatedState(scrollbarState)
    val latestActiveFraction by rememberUpdatedState(activeFraction)
    val layoutDirection = LocalLayoutDirection.current

    DisposableEffect(isInteractive) {
        onDispose {
            if (!isInteractive) {
                isDragging = false
                isPressed = false
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .width(28.dp)
            .padding(contentPadding)
            .graphicsLayer { alpha = scrollbarAlphaState.value }
            .testTag("filion_fast_scrollbar")
    ) {
        val thumbHeight = 28.dp
        val containerMaxHeight = maxHeight
        val maxOffset = (containerMaxHeight - thumbHeight).coerceAtLeast(0.dp)
        val thumbOffset = maxOffset * activeFraction
        val stretchX = 1f - ((motionStretch.value - 1f) * 0.25f)
        val stretchOrigin = TransformOrigin(
            pivotFractionX = 0.5f,
            pivotFractionY = if (motionDirection > 0) 0f else 1f
        )
        var grabOffsetPx by remember { mutableFloatStateOf(0f) }

        fun updateFromTouch(touchY: Float, heightPx: Float, thumbHeightPx: Float) {
            val available = (heightPx - thumbHeightPx).coerceAtLeast(1f)
            val fraction = ((touchY - grabOffsetPx) / available).coerceIn(0f, 1f)
            dragPositionFraction = fraction
            pendingTarget.tryEmit(latestScrollbarState.indexForFraction(fraction))
        }

        // Attach pointer handlers ONLY while visible so resting right-edge buttons (Sort, More)
        // never have their taps intercepted by an invisible scrollbar overlay.
        val dragModifier = if (isInteractive) {
            Modifier
                .pointerInput(totalItems) {
                    try {
                        detectDragGestures(
                            onDragStart = { offset ->
                                isDragging = true
                                isPressed = true
                                haptics.dragStart()
                                val thumbHeightPx = thumbHeight.toPx()
                                val handleTop = latestActiveFraction * (size.height - thumbHeightPx).coerceAtLeast(1f)
                                grabOffsetPx = if (offset.y in handleTop..(handleTop + thumbHeightPx)) {
                                    offset.y - handleTop
                                } else {
                                    thumbHeightPx / 2f
                                }
                                updateFromTouch(offset.y, size.height.toFloat(), thumbHeightPx)
                            },
                            onDragEnd = {
                                isDragging = false
                                isPressed = false
                            },
                            onDragCancel = {
                                isDragging = false
                                isPressed = false
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                updateFromTouch(change.position.y, size.height.toFloat(), thumbHeight.toPx())
                            }
                        )
                    } finally {
                        isDragging = false
                        isPressed = false
                    }
                }
                .pointerInput(totalItems) {
                    detectTapGestures(
                        onPress = {
                            isPressed = true
                            try {
                                awaitRelease()
                            } finally {
                                isPressed = false
                            }
                        },
                        onTap = { offset ->
                            grabOffsetPx = thumbHeight.toPx() / 2f
                            updateFromTouch(offset.y, size.height.toFloat(), thumbHeight.toPx())
                        }
                    )
                }
        } else {
            Modifier
        }

        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(28.dp)
                .align(Alignment.CenterEnd)
                .then(dragModifier)
        ) {
            if (isDirectInteraction) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(4.dp)
                        .align(Alignment.CenterEnd)
                        .background(
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f),
                            CircleShape
                        )
                )
            }

            val currentThumbWidth = if (isDirectInteraction) 8.dp else 6.dp

            Box(
                modifier = Modifier
                    .offset { IntOffset(0, thumbOffset.roundToPx()) }
                    .size(width = currentThumbWidth, height = thumbHeight)
                    .align(Alignment.TopEnd)
                    .background(thumbColor, RoundedCornerShape(50))
                    .graphicsLayer {
                        scaleX = stretchX
                        scaleY = motionStretch.value
                        transformOrigin = stretchOrigin
                    }
                    .testTag("filion_fast_scrollbar_thumb")
            )

            if (showTooltip) {
                val tooltipHorizontalDp = if (layoutDirection == LayoutDirection.Rtl) 120.dp else (-120).dp
                val maxTooltipTop = (containerMaxHeight - 44.dp).coerceAtLeast(0.dp)
                val clampedTooltipTop = (thumbOffset + (thumbHeight / 2) - 20.dp).coerceIn(0.dp, maxTooltipTop)
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    shape = MaterialTheme.shapes.extraLarge,
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                tooltipHorizontalDp.roundToPx(),
                                clampedTooltipTop.roundToPx()
                            )
                        }
                        .requiredWidthIn(min = 96.dp, max = 150.dp)
                        .graphicsLayer { alpha = fastScrollAlphaState.value }
                        .align(Alignment.TopEnd)
                        .testTag("filion_fast_scrollbar_label")
                ) {
                    Text(
                        text = tooltipText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

internal fun continuousScrollFraction(
    firstVisibleIndex: Float,
    firstVisibleOffset: Float,
    stride: Float,
    totalItems: Int,
    estimatedVisibleItems: Float,
    canScrollBackward: Boolean,
    canScrollForward: Boolean
): Float {
    if (totalItems <= 1 || !canScrollBackward) return 0f
    if (!canScrollForward) return 1f
    val safeStride = stride.coerceAtLeast(1f)
    val current = firstVisibleIndex + firstVisibleOffset / safeStride
    val maximum = (totalItems - estimatedVisibleItems).coerceAtLeast(1f)
    return (current / maximum).coerceIn(0f, 1f)
}

internal fun fractionToIndex(fraction: Float, totalItems: Int): Int {
    if (totalItems <= 1) return 0
    return (fraction.coerceIn(0f, 1f) * (totalItems - 1)).toInt()
        .coerceIn(0, totalItems - 1)
}

internal fun scrollbarStretchForDelta(delta: Float): Float {
    if (abs(delta) < 0.0001f) return 1f
    return (1.06f + abs(delta) * 5f).coerceAtMost(1.18f)
}

private fun representativeStride(
    offsets: List<Int>,
    sizes: List<Int>,
    spacing: Int
): Float {
    val offsetSamples = offsets.zipWithNext()
        .map { (first, second) -> (second - first).toFloat() }
        .filter { it > 0f }
    return median(offsetSamples)
        ?: median(sizes.map { it.toFloat() + spacing })
        ?: 1f
}

private fun median(values: List<Float>): Float? {
    val sorted = values.filter { it.isFinite() && it > 0f }.sorted()
    if (sorted.isEmpty()) return null
    val middle = sorted.size / 2
    return if (sorted.size % 2 == 0) {
        (sorted[middle - 1] + sorted[middle]) / 2f
    } else {
        sorted[middle]
    }
}
