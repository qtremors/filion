package dev.qtremors.filion.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import dev.qtremors.filion.ui.rememberFilionHaptics

val LocalReducedMotionEnabled = staticCompositionLocalOf { false }
val LocalHapticsEnabled = staticCompositionLocalOf { true }

object FilionMotion {
    @Volatile
    var reducedMotion: Boolean = false

    const val PRESS_DAMPING = 0.7f
    const val PRESS_STIFFNESS = 1000f
    const val SPATIAL_DAMPING = 0.9f
    const val SPATIAL_STIFFNESS = 500f

    val Emphasized: Easing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
    val EmphasizedDecelerate: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val EmphasizedAccelerate: Easing = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
    val Standard: Easing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
    val StandardDecelerate: Easing = CubicBezierEasing(0.0f, 0.0f, 0.2f, 1.0f)
    val StandardAccelerate: Easing = CubicBezierEasing(0.3f, 0.0f, 1.0f, 1.0f)

    fun <T> pressSpring(visibilityThreshold: T? = null): SpringSpec<T> =
        springSpec(
            dampingRatio = PRESS_DAMPING,
            stiffness = PRESS_STIFFNESS,
            visibilityThreshold = visibilityThreshold
        )

    fun <T> spatialSpring(visibilityThreshold: T? = null): SpringSpec<T> =
        springSpec(
            dampingRatio = SPATIAL_DAMPING,
            stiffness = SPATIAL_STIFFNESS,
            visibilityThreshold = visibilityThreshold
        )

    fun <T> springSpec(
        dampingRatio: Float = SPATIAL_DAMPING,
        stiffness: Float = SPATIAL_STIFFNESS,
        visibilityThreshold: T? = null
    ): SpringSpec<T> = if (reducedMotion) {
        spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 100_000f,
            visibilityThreshold = visibilityThreshold
        )
    } else {
        spring(
            dampingRatio = dampingRatio,
            stiffness = stiffness,
            visibilityThreshold = visibilityThreshold
        )
    }

    fun <T> tweenSpec(
        durationMillis: Int,
        delayMillis: Int = 0,
        easing: Easing = Standard
    ): TweenSpec<T> = if (reducedMotion) {
        tween(durationMillis = 0, delayMillis = 0, easing = easing)
    } else {
        tween(durationMillis = durationMillis, delayMillis = delayMillis, easing = easing)
    }

    @Composable
    fun <T> rememberTween(
        durationMillis: Int,
        easing: Easing = Standard
    ): TweenSpec<T> {
        val isReduced = LocalReducedMotionEnabled.current
        return remember(durationMillis, easing, isReduced) {
            if (isReduced) {
                tween(durationMillis = 0, easing = easing)
            } else {
                tween(durationMillis = durationMillis, easing = easing)
            }
        }
    }

    @Composable
    fun <T> rememberSpring(
        dampingRatio: Float = SPATIAL_DAMPING,
        stiffness: Float = SPATIAL_STIFFNESS
    ): FiniteAnimationSpec<T> {
        val isReduced = LocalReducedMotionEnabled.current
        return remember(dampingRatio, stiffness, isReduced) {
            if (isReduced) {
                tween(durationMillis = 0)
            } else {
                spring(dampingRatio = dampingRatio, stiffness = stiffness)
            }
        }
    }
}

fun Modifier.bounceClickable(
    enabled: Boolean = true,
    role: Role? = Role.Button,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reducedMotion = LocalReducedMotionEnabled.current
    val haptics = rememberFilionHaptics()

    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) 0.96f else 1f,
        animationSpec = FilionMotion.pressSpring(),
        label = "bounceClickScale"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            role = role,
            onClick = {
                haptics.tap()
                onClick()
            }
        )
}

fun Modifier.pressScale(
    interactionSource: InteractionSource,
    scaleOnPress: Float = 0.96f
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val reducedMotion = LocalReducedMotionEnabled.current
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) scaleOnPress else 1f,
        animationSpec = FilionMotion.pressSpring(),
        label = "pressScale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
