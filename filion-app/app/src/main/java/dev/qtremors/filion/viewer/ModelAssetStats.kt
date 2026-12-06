package dev.qtremors.filion.viewer

import androidx.compose.runtime.Immutable
import io.github.sceneview.model.ModelInstance

/**
 * Runtime 3D geometry and animation metadata extracted from any loaded 3D asset.
 */
@Immutable
data class ModelAssetStats(
    val formatBadge: String,
    val meshCount: Int = 0,
    val materialCount: Int = 0,
    val triangleCount: Int? = null,
    val animationNames: List<String> = emptyList()
)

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
    animationNames = emptyList()
)

fun extractStlAssetStats(mesh: ParsedStlMesh): ModelAssetStats = extractMeshAssetStats(mesh)
