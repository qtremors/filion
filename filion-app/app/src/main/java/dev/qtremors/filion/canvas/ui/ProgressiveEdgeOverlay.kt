package dev.qtremors.filion.canvas.ui

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Direction for progressive edge overlay.
 */
enum class EdgeDirection {
    TOP,
    BOTTOM
}

private const val DUAL_PROGRESSIVE_BLUR_AGSL = """
    uniform shader content;
    uniform float blurRadius;
    uniform float topHeight;
    uniform float bottomHeight;
    uniform float contentHeight;

    half4 main(float2 fragCoord) {
        float topProgress = 0.0;
        if (topHeight > 0.0) {
            topProgress = 1.0 - clamp(fragCoord.y / topHeight, 0.0, 1.0);
        }
        float bottomProgress = 0.0;
        if (bottomHeight > 0.0) {
            bottomProgress = 1.0 - clamp((contentHeight - fragCoord.y) / bottomHeight, 0.0, 1.0);
        }

        float progress = max(topProgress, bottomProgress);
        progress = pow(progress, 1.5);

        float radius = progress * blurRadius;
        if (radius <= 0.1) {
            return content.eval(fragCoord);
        }

        half4 accum = half4(0.0);
        float weightSum = 0.0;

        float dither = fract(sin(dot(fragCoord, float2(12.9898, 78.233))) * 43758.5453);
        float2 jitter = float2(dither - 0.5, fract(dither * 1.618) - 0.5);

        const int SAMPLES = 3;
        float offsetScale = radius / float(SAMPLES);

        for (int x = -SAMPLES; x <= SAMPLES; x++) {
            for (int y = -SAMPLES; y <= SAMPLES; y++) {
                float2 offset = (float2(float(x), float(y)) + jitter) * offsetScale;
                float distSq = dot(offset, offset);
                float radiusSq = radius * radius;
                if (distSq <= radiusSq) {
                    float weight = exp(-3.0 * distSq / radiusSq);
                    accum += content.eval(fragCoord + offset) * weight;
                    weightSum += weight;
                }
            }
        }

        return weightSum > 0.0 ? accum / weightSum : content.eval(fragCoord);
    }
"""

/**
 * Applies a hardware-accelerated AGSL progressive edge blur to the top and bottom
 * regions of a canvas layer on Android 13+ (API 33+).
 */
fun Modifier.progressiveEdgeBlur(
    enabled: Boolean,
    blurRadius: Dp = 14.dp,
    topHeight: Dp = 112.dp,
    bottomHeight: Dp = 120.dp
): Modifier = composed {
    if (!enabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        return@composed this
    }
    val density = LocalDensity.current
    val blurRadiusPx = with(density) { blurRadius.toPx() }
    val topHeightPx = with(density) { topHeight.toPx() }
    val bottomHeightPx = with(density) { bottomHeight.toPx() }
    val shader = remember { RuntimeShader(DUAL_PROGRESSIVE_BLUR_AGSL) }

    this.graphicsLayer {
        if (size.height > 0f && blurRadiusPx > 0f) {
            shader.setFloatUniform("blurRadius", blurRadiusPx)
            shader.setFloatUniform("topHeight", topHeightPx)
            shader.setFloatUniform("bottomHeight", bottomHeightPx)
            shader.setFloatUniform("contentHeight", size.height)
            renderEffect = RenderEffect
                .createRuntimeShaderEffect(shader, "content")
                .asComposeRenderEffect()
        }
    }
}

/**
 * Progressive soft gradient overlay for edges behind floating toolbars.
 */
@Composable
fun ProgressiveEdgeOverlay(
    direction: EdgeDirection,
    modifier: Modifier = Modifier,
    height: Dp = 100.dp,
    baseColor: Color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
) {
    val brush = when (direction) {
        EdgeDirection.TOP -> Brush.verticalGradient(
            colors = listOf(baseColor, Color.Transparent)
        )
        EdgeDirection.BOTTOM -> Brush.verticalGradient(
            colors = listOf(Color.Transparent, baseColor)
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(brush)
    )
}
