@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package dev.qtremors.filion.ui

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlin.math.abs

/**
 * Shared Material 3 Expressive slider backed by [SliderState] so value updates sync cleanly
 * without using deprecated M3 slider overloads.
 */
@Composable
fun FilionSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null
) {
    val clamped = value.coerceIn(valueRange.start, valueRange.endInclusive)
    val sliderState = remember(valueRange.start, valueRange.endInclusive) {
        SliderState(
            value = clamped,
            steps = 0,
            trackRange = valueRange
        )
    }
    val latestOnFinished by rememberUpdatedState(onValueChangeFinished)
    var wasDragging by remember { mutableStateOf(false) }

    LaunchedEffect(sliderState.isDragging) {
        if (wasDragging && !sliderState.isDragging) {
            latestOnFinished?.invoke()
        }
        wasDragging = sliderState.isDragging
    }

    LaunchedEffect(clamped) {
        if (!sliderState.isDragging && abs(sliderState.value - clamped) > 0.0005f) {
            sliderState.value = clamped
        }
    }

    Slider(
        state = sliderState,
        onValueChange = { updated ->
            sliderState.value = updated
            onValueChange(updated)
        },
        enabled = enabled,
        modifier = modifier
    )
}
