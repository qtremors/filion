package dev.qtremors.filion.viewer

import androidx.compose.runtime.Immutable
import io.github.sceneview.model.ModelInstance
import java.util.Locale

private const val PLA_DENSITY_G_PER_CM3 = 1.24f

/**
 * Runtime 3D geometry, print-prep measurements, and animation metadata extracted from a loaded 3D asset.
 */
@Immutable
data class ModelAssetStats(
    val formatBadge: String,
    val meshCount: Int = 0,
    val materialCount: Int = 0,
    val triangleCount: Int? = null,
    val animationNames: List<String> = emptyList(),
    val rawWidth: Float? = null,
    val rawHeight: Float? = null,
    val rawDepth: Float? = null,
    val surfaceAreaSqUnits: Float? = null,
    val volumeCubicUnits: Float? = null
) {
    val hasDimensions: Boolean
        get() = rawWidth != null && rawHeight != null && rawDepth != null &&
            (rawWidth > 0f || rawHeight > 0f || rawDepth > 0f)

    val hasPrintVolume: Boolean
        get() = volumeCubicUnits != null && volumeCubicUnits > 1e-3f
}

fun extractGlbAssetStats(
    instance: ModelInstance,
    formatBadge: String = "GLB"
): ModelAssetStats {
    val animator = instance.animator
    val animCount = animator.animationCount
    val animNames = (0 until animCount).map { index ->
        animator.getAnimationName(index).takeIf { it.isNotBlank() } ?: "Animation ${index + 1}"
    }
    return ModelAssetStats(
        formatBadge = formatBadge,
        meshCount = instance.asset.renderableEntities.size,
        materialCount = instance.materialInstances.size,
        triangleCount = null,
        animationNames = animNames
    )
}

fun extractMeshAssetStats(mesh: ParsedMesh): ModelAssetStats = ModelAssetStats(
    formatBadge = mesh.formatBadge,
    meshCount = 1,
    materialCount = 1,
    triangleCount = mesh.sourceTriangleCount,
    animationNames = emptyList(),
    rawWidth = mesh.rawSizeX.takeIf { it > 0f },
    rawHeight = mesh.rawSizeY.takeIf { it > 0f },
    rawDepth = mesh.rawSizeZ.takeIf { it > 0f },
    surfaceAreaSqUnits = mesh.surfaceAreaSqUnits.takeIf { it > 0f },
    volumeCubicUnits = mesh.volumeCubicUnits.takeIf { it > 0f }
)

fun extractStlAssetStats(mesh: ParsedStlMesh): ModelAssetStats = extractMeshAssetStats(mesh)

fun formatMeshDimensions(width: Float, height: Float, depth: Float): String {
    val maxDim = maxOf(width, height, depth)
    val fmt = if (maxDim < 10f) "%.2f" else "%.1f"
    val w = String.format(Locale.US, fmt, width)
    val h = String.format(Locale.US, fmt, height)
    val d = String.format(Locale.US, fmt, depth)
    return "$w × $h × $d mm"
}

fun formatPrintEstimate(volumeMm3: Float, surfaceAreaMm2: Float? = null): String {
    val volumeCm3 = volumeMm3 / 1000f
    val plaGrams = volumeCm3 * PLA_DENSITY_G_PER_CM3
    val volText = if (volumeCm3 < 1f) {
        String.format(Locale.US, "%.2f cm³", volumeCm3)
    } else {
        String.format(Locale.US, "%.1f cm³", volumeCm3)
    }
    val gramsText = if (plaGrams < 10f) {
        String.format(Locale.US, "~%.1f g PLA", plaGrams)
    } else {
        String.format(Locale.US, "~%.0f g PLA", plaGrams)
    }
    val areaPart = if (surfaceAreaMm2 != null && surfaceAreaMm2 > 0f) {
        val areaCm2 = surfaceAreaMm2 / 100f
        String.format(Locale.US, " • %.1f cm²", areaCm2)
    } else {
        ""
    }
    return "$volText • $gramsText$areaPart"
}
