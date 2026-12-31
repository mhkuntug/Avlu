package com.example.ui.farm3d

import kotlin.math.abs

/**
 * Pre-flight asset auditor for G3/G4/G6/G8 external `.glb` / `.gltf` models.
 * Flags oversized meshes, missing UVs on textured primitives, broken pivots, and incomplete
 * skeletal rigs before models reach live devices.
 */
object Farm3DGltfManifest {

    enum class AssetIssueSeverity {
        WARNING,
        ERROR
    }

    data class AssetIssue(
        val severity: AssetIssueSeverity,
        val code: String,
        val message: String
    )

    data class GltfBudgetLimits(
        val maxTriangles: Int = 6_000,
        val maxTexturePx: Int = 512,
        val maxCpuBytes: Int = 4 * 1024 * 1024,
        val requireGroundedPivotForFloorProps: Boolean = true
    )

    data class AssetAuditReport(
        val modelId: String,
        val triangleCount: Int,
        val textureCount: Int,
        val cpuMemoryBytes: Int,
        val issues: List<AssetIssue>
    ) {
        val hasErrors: Boolean get() = issues.any { it.severity == AssetIssueSeverity.ERROR }
        val hasWarnings: Boolean get() = issues.any { it.severity == AssetIssueSeverity.WARNING }
        val isClean: Boolean get() = issues.isEmpty()
    }

    fun budgetForCategory(category: ModelCategory): GltfBudgetLimits = when (category) {
        // Pending-license packs (prepared_packs_2026_12) push foliage clumps (flowers ~1.6k tris)
        // slightly above the old G4 nature budget.
        ModelCategory.FOLIAGE -> GltfBudgetLimits(maxTriangles = 2_000, maxTexturePx = 256, maxCpuBytes = 1024 * 1024)
        ModelCategory.ROCK -> GltfBudgetLimits(maxTriangles = 2_000, maxTexturePx = 512, maxCpuBytes = 2 * 1024 * 1024)
        ModelCategory.TREE -> GltfBudgetLimits(maxTriangles = 6_500, maxTexturePx = 512, maxCpuBytes = 4 * 1024 * 1024)
        ModelCategory.CHARACTER, ModelCategory.ANIMAL -> GltfBudgetLimits(maxTriangles = 12_000, maxTexturePx = 512, maxCpuBytes = 6 * 1024 * 1024)
        // Pending-license kitchen/furniture/survival props reach ~10.5k tris (grater, box grater),
        // so the shared PROP/FURNITURE ceiling rises from 5k to 12k triangles.
        ModelCategory.FURNITURE, ModelCategory.PROP -> GltfBudgetLimits(maxTriangles = 12_000, maxTexturePx = 512, maxCpuBytes = 3 * 1024 * 1024)
    }

    fun inspectPreparedAsset(
        asset: PreparedGltfAsset,
        spec: ExternalModelSpec,
        limits: GltfBudgetLimits = budgetForCategory(spec.category)
    ): AssetAuditReport {
        val issues = ArrayList<AssetIssue>()

        if (asset.totalTriangles <= 0) {
            issues.add(AssetIssue(AssetIssueSeverity.ERROR, "EMPTY_MESH", "Model '${spec.modelId}' has 0 triangles."))
        } else if (asset.totalTriangles > limits.maxTriangles) {
            issues.add(
                AssetIssue(
                    AssetIssueSeverity.WARNING,
                    "TRIANGLE_BUDGET",
                    "Model '${spec.modelId}' has ${asset.totalTriangles} triangles (budget ${limits.maxTriangles})."
                )
            )
        }

        if (asset.cpuMemoryBytes > limits.maxCpuBytes) {
            issues.add(
                AssetIssue(
                    AssetIssueSeverity.WARNING,
                    "MEMORY_BUDGET",
                    "Model '${spec.modelId}' uses ${asset.cpuMemoryBytes / 1024} KiB CPU memory (budget ${limits.maxCpuBytes / 1024} KiB)."
                )
            )
        }

        for ((idx, tex) in asset.textures.withIndex()) {
            if (tex.width > limits.maxTexturePx || tex.height > limits.maxTexturePx) {
                issues.add(
                    AssetIssue(
                        AssetIssueSeverity.WARNING,
                        "TEXTURE_SIZE",
                        "Texture #$idx in '${spec.modelId}' is ${tex.width}x${tex.height} (budget ${limits.maxTexturePx}px)."
                    )
                )
            }
        }

        if (limits.requireGroundedPivotForFloorProps && spec.pivotMode == ModelPivotMode.BOTTOM_CENTER) {
            if (abs(asset.normalizedBounds.minY) > 0.02f) {
                issues.add(
                    AssetIssue(
                        AssetIssueSeverity.ERROR,
                        "UNGROUNDED_PIVOT",
                        "BOTTOM_CENTER model '${spec.modelId}' has minY=${asset.normalizedBounds.minY} (expected ~0)."
                    )
                )
            }
        }

        val hasDegenerateBounds = asset.normalizedBounds.height < 0.005f &&
            asset.normalizedBounds.width < 0.005f &&
            asset.normalizedBounds.depth < 0.005f
        if (hasDegenerateBounds) {
            issues.add(
                AssetIssue(
                    AssetIssueSeverity.ERROR,
                    "DEGENERATE_BOUNDS",
                    "Model '${spec.modelId}' bounds collapsed below 5mm."
                )
            )
        }

        for ((pIdx, prim) in asset.primitives.withIndex()) {
            if (prim.material.textureIndex >= 0) {
                var anyNonZeroUv = false
                val verts = prim.vertices15
                var i = 0
                while (i + 14 < verts.size) {
                    if (abs(verts[i + 13]) > 1e-5f || abs(verts[i + 14]) > 1e-5f) {
                        anyNonZeroUv = true
                        break
                    }
                    i += PreparedGltfPrimitive.FLOATS_PER_VERTEX
                }
                if (!anyNonZeroUv) {
                    issues.add(
                        AssetIssue(
                            AssetIssueSeverity.WARNING,
                            "MISSING_UV",
                            "Textured primitive #$pIdx in '${spec.modelId}' has all-zero UVs."
                        )
                    )
                }
            }
        }

        if (asset.rigMetadata.hasSkinning && !asset.rigMetadata.hasJointsAndWeights) {
            issues.add(
                AssetIssue(
                    AssetIssueSeverity.WARNING,
                    "INCOMPLETE_SKIN",
                    "Model '${spec.modelId}' defines skins but lacks JOINTS_0/WEIGHTS_0 attributes."
                )
            )
        }

        return AssetAuditReport(
            modelId = spec.modelId,
            triangleCount = asset.totalTriangles,
            textureCount = asset.textures.size,
            cpuMemoryBytes = asset.cpuMemoryBytes,
            issues = issues
        )
    }

    /** Returns catalog specs whose referenced asset filename is absent from [availableAssetPaths]. */
    fun findMissingAssets(
        availableAssetPaths: Set<String>,
        specs: Collection<ExternalModelSpec> = Farm3DModelCatalog.allSpecs()
    ): List<ExternalModelSpec> = specs.filter { it.assetPath !in availableAssetPaths }
}
