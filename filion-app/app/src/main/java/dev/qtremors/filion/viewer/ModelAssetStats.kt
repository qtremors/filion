package dev.qtremors.filion.viewer

import androidx.compose.runtime.Immutable
import io.github.sceneview.model.ModelInstance

/**
 * Runtime 3D geometry and animation metadata extracted from a loaded GLB or STL asset.
 */
@Immutable
data class ModelAssetStats(
    val formatBadge: String,
    val meshCount: Int = 0,
    val materialCount: Int = 0,
    val triangleCount: Int? = null,
    val animationNames: List<String> = emptyList()
)

fun extractGlbAssetStats(instance: ModelInstance): ModelAssetStats {
    val animator = instance.animator
    val animCount = animator.animationCount
    val animNames = (0 until animCount).map { index ->
        animator.getAnimationName(index).takeIf { it.isNotBlank() } ?: "Animation ${index + 1}"
    }
    return ModelAssetStats(
        formatBadge = "GLB",
        meshCount = instance.asset.renderableEntities.size,
        materialCount = instance.materialInstances.size,
        triangleCount = null,
        animationNames = animNames
    )
}

fun extractStlAssetStats(mesh: ParsedStlMesh): ModelAssetStats = ModelAssetStats(
    formatBadge = "STL",
    meshCount = 1,
    materialCount = 1,
    triangleCount = mesh.sourceTriangleCount,
    animationNames = emptyList()
)
