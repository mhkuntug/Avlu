package com.example.ui.farm3d

/**
 * Central G3 catalog mapping Avlu prop/model IDs to glTF/GLB assets with target scale,
 * pivot normalization, material defaults, and safe procedural fallback behavior.
 *
 * Adding G4/G6/G8 external assets requires only placing the `.glb`/`.gltf` file under
 * `assets/avlu_models/` and registering its [ExternalModelSpec] here.
 */
object Farm3DModelCatalog {

    val entries: Map<String, ExternalModelSpec> = listOf(
        ExternalModelSpec(
            modelId = "anadolu_amphora",
            assetPath = "avlu_models/anadolu_amphora.glb",
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 0.84f,
            uniformScale = 1.0f,
            rotationOffsetDeg = 0f,
            snowMask = 0.45f,
            defaultMatId = Farm3DMaterial.CERAMIC,
            footprintWidth = 0.56f,
            footprintDepth = 0.56f,
            symmetricFootprint = true,
            allowMaterialTint = true,
            allowProceduralFallback = true
        ),
        // --- G4 Nature Pack (Quaternius Ultimate Stylized Nature, CC0) ---
        // Authored pivots keep the trunk at local origin; ORIGIN lets rotation and collision
        // stay centered on the trunk instead of the asymmetric canopy bounds.
        ExternalModelSpec(
            modelId = "maple_tree",
            assetPath = "avlu_models/maple_tree.glb",
            category = ModelCategory.TREE,
            pivotMode = ModelPivotMode.ORIGIN,
            targetHeightMeters = 3.8f,
            snowMask = 0.62f,
            defaultMatId = Farm3DMaterial.WOOD,
            footprintWidth = 3.56f,
            footprintDepth = 2.80f,
            symmetricFootprint = false,
            windSwayStrength = 0.055f,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "birch_tree",
            assetPath = "avlu_models/birch_tree.glb",
            category = ModelCategory.TREE,
            pivotMode = ModelPivotMode.ORIGIN,
            targetHeightMeters = 3.8f,
            snowMask = 0.62f,
            defaultMatId = Farm3DMaterial.WOOD,
            footprintWidth = 1.89f,
            footprintDepth = 1.35f,
            symmetricFootprint = false,
            windSwayStrength = 0.060f,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "dead_tree",
            assetPath = "avlu_models/dead_tree.glb",
            category = ModelCategory.TREE,
            pivotMode = ModelPivotMode.ORIGIN,
            targetHeightMeters = 2.3f,
            snowMask = 0.55f,
            defaultMatId = Farm3DMaterial.WOOD,
            footprintWidth = 1.27f,
            footprintDepth = 1.35f,
            symmetricFootprint = false,
            windSwayStrength = 0f,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "flowering_bush",
            assetPath = "avlu_models/flowering_bush.glb",
            category = ModelCategory.FOLIAGE,
            // Foliage hangs slightly below the authored root; BOTTOM_CENTER seats it on the ground.
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 0.95f,
            snowMask = 0.68f,
            defaultMatId = Farm3DMaterial.FOLIAGE,
            footprintWidth = 1.36f,
            footprintDepth = 1.39f,
            symmetricFootprint = true,
            windSwayStrength = 0.040f,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "leafy_bush",
            assetPath = "avlu_models/leafy_bush.glb",
            category = ModelCategory.FOLIAGE,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 1.05f,
            snowMask = 0.68f,
            defaultMatId = Farm3DMaterial.FOLIAGE,
            footprintWidth = 1.63f,
            footprintDepth = 0.62f,
            symmetricFootprint = false,
            windSwayStrength = 0.035f,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "wildflower_clump",
            assetPath = "avlu_models/wildflower_clump.glb",
            category = ModelCategory.FOLIAGE,
            pivotMode = ModelPivotMode.ORIGIN,
            targetHeightMeters = 0.55f,
            snowMask = 0.32f,
            defaultMatId = Farm3DMaterial.FOLIAGE,
            footprintWidth = 0.39f,
            footprintDepth = 0.36f,
            symmetricFootprint = true,
            windSwayStrength = 0.070f,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "grass_tuft",
            assetPath = "avlu_models/grass_tuft.glb",
            category = ModelCategory.FOLIAGE,
            pivotMode = ModelPivotMode.ORIGIN,
            targetHeightMeters = 0.45f,
            snowMask = 0.40f,
            defaultMatId = Farm3DMaterial.FOLIAGE,
            footprintWidth = 0.67f,
            footprintDepth = 0.47f,
            symmetricFootprint = false,
            windSwayStrength = 0.085f,
            allowMaterialTint = false,
            allowProceduralFallback = true
        )
    ).associateBy { it.modelId }

    fun specFor(modelId: String): ExternalModelSpec? = entries[modelId]

    fun hasExternalModel(modelId: String): Boolean = modelId in entries

    fun isSymmetric(modelId: String): Boolean = entries[modelId]?.symmetricFootprint == true

    fun allSpecs(): List<ExternalModelSpec> = entries.values.toList()

    /**
     * Sanity-checks catalog entries for duplicate paths, invalid dimensions/scales, or traversal
     * segments before shipping new G4/G8 model batches.
     */
    fun validate(specs: Collection<ExternalModelSpec> = entries.values): List<String> {
        val issues = ArrayList<String>()
        val seenIds = HashSet<String>(specs.size)
        val seenPaths = HashMap<String, String>(specs.size)
        for (spec in specs) {
            if (spec.modelId.isBlank()) issues.add("Empty modelId detected")
            if (!seenIds.add(spec.modelId)) issues.add("Duplicate modelId '${spec.modelId}'")
            if (spec.assetPath.isBlank() || spec.assetPath.contains("..") || spec.assetPath.startsWith('/')) {
                issues.add("Unsafe or empty assetPath '${spec.assetPath}' for '${spec.modelId}'")
            }
            if (spec.targetHeightMeters != null && (!spec.targetHeightMeters.isFinite() || spec.targetHeightMeters <= 0f)) {
                issues.add("Invalid targetHeightMeters=${spec.targetHeightMeters} for '${spec.modelId}'")
            }
            if (!spec.uniformScale.isFinite() || spec.uniformScale <= 0f) {
                issues.add("Invalid uniformScale=${spec.uniformScale} for '${spec.modelId}'")
            }
            if (spec.footprintWidth <= 0f || spec.footprintDepth <= 0f) {
                issues.add("Invalid footprint (${spec.footprintWidth}x${spec.footprintDepth}) for '${spec.modelId}'")
            }
            val prevOwner = seenPaths.putIfAbsent(spec.assetPath, spec.modelId)
            if (prevOwner != null && prevOwner != spec.modelId) {
                issues.add("Shared assetPath '${spec.assetPath}' used by both '$prevOwner' and '${spec.modelId}'")
            }
        }
        return issues
    }
}
