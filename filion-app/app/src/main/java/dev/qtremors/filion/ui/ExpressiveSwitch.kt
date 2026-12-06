package dev.qtremors.filion.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.qtremors.filion.theme.FilionMotion

@Composable
fun ExpressiveSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val haptics = rememberFilionHaptics()
    var hasComposedOnce by remember { mutableStateOf(false) }

    LaunchedEffect(checked) {
        if (hasComposedOnce) {
            haptics.toggle(checked)
        } else {
            hasComposedOnce = true
        }
    }

    val colorSpec = FilionMotion.rememberTween<Color>(durationMillis = 180)
    val thumbDpSpec = FilionMotion.rememberSpring<Dp>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium
    )
    val fractionSpec = FilionMotion.rememberSpring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium
    )

    val trackColor by animateColorAsState(
        targetValue = if (checked) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        },
        animationSpec = colorSpec,
        label = "switchTrackColor"
    )

    val borderColor by animateColorAsState(
        targetValue = if (checked) {
            Color.Transparent
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
        },
        animationSpec = colorSpec,
        label = "switchBorderColor"
    )

    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 4.dp,
        animationSpec = thumbDpSpec,
        label = "switchThumbOffset"
    )

    val checkedFraction by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = fractionSpec,
        label = "switchCheckedFraction"
    )

    val thumbColor by animateColorAsState(
        targetValue = if (checked) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = colorSpec,
        label = "switchThumbColor"
    )

    val clickableModifier = if (onCheckedChange != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            role = Role.Switch
        ) {
            onCheckedChange(!checked)
        }
    } else Modifier

    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.38f)
            .size(52.dp, 32.dp)
            .clip(RoundedCornerShape(50))
            .background(trackColor)
            .border(
                width = if (checked) 0.dp else 2.dp,
                color = borderColor,
                shape = RoundedCornerShape(50)
            )
            .semantics {
                toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
            }
            .then(clickableModifier),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(thumbOffset.roundToPx(), 0) }
                .size(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(24.dp)) {
                drawCircle(
                    color = thumbColor,
                    radius = size.minDimension / 2f
                )
            }

            Box(
                modifier = Modifier.size(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(12.dp)
                        .graphicsLayer {
                            alpha = checkedFraction.coerceIn(0f, 1f)
                            scaleX = checkedFraction.coerceAtLeast(0f)
                            scaleY = checkedFraction.coerceAtLeast(0f)
                        }
                )
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier
                        .size(12.dp)
                        .graphicsLayer {
                            alpha = (1f - checkedFraction).coerceIn(0f, 1f)
                            scaleX = (1f - checkedFraction).coerceAtLeast(0f)
                            scaleY = (1f - checkedFraction).coerceAtLeast(0f)
                        }
                )
            }
        }
    }
}
