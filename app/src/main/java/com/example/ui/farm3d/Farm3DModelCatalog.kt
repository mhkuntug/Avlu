package com.example.ui.farm3d

/**
 * Central G3 catalog mapping Avlu prop/model IDs to glTF/GLB assets with target scale,
 * pivot normalization, material defaults, and safe procedural fallback behavior.
 *
 * Adding G4/G6/G8 external assets requires only placing the `.glb`/`.gltf` file under
 * `assets/avlu_models/` and registering its [ExternalModelSpec] here.
 */
object Farm3DModelCatalog {

    val entries: Map<String, ExternalModelSpec> = (listOf(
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
        ),
        // --- G4 Part 2: Stylized Nature MegaKit (CC0) ---
        ExternalModelSpec(
            modelId = "common_tree_3",
            assetPath = "avlu_models/common_tree_3.glb",
            category = ModelCategory.TREE,
            pivotMode = ModelPivotMode.ORIGIN,
            targetHeightMeters = 4.10f,
            snowMask = 0.62f,
            defaultMatId = Farm3DMaterial.WOOD,
            footprintWidth = 1.77f,
            footprintDepth = 1.84f,
            symmetricFootprint = false,
            windSwayStrength = 0.052f,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "common_tree_5",
            assetPath = "avlu_models/common_tree_5.glb",
            category = ModelCategory.TREE,
            pivotMode = ModelPivotMode.ORIGIN,
            targetHeightMeters = 4.20f,
            snowMask = 0.62f,
            defaultMatId = Farm3DMaterial.WOOD,
            footprintWidth = 2.20f,
            footprintDepth = 2.53f,
            symmetricFootprint = false,
            windSwayStrength = 0.050f,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "dead_tree_1",
            assetPath = "avlu_models/dead_tree_1.glb",
            category = ModelCategory.TREE,
            pivotMode = ModelPivotMode.ORIGIN,
            targetHeightMeters = 3.20f,
            snowMask = 0.55f,
            defaultMatId = Farm3DMaterial.WOOD,
            footprintWidth = 2.07f,
            footprintDepth = 1.94f,
            symmetricFootprint = false,
            windSwayStrength = 0f,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "pine_tree_1",
            assetPath = "avlu_models/pine_tree_1.glb",
            category = ModelCategory.TREE,
            pivotMode = ModelPivotMode.ORIGIN,
            targetHeightMeters = 3.90f,
            snowMask = 0.66f,
            defaultMatId = Farm3DMaterial.WOOD,
            footprintWidth = 2.64f,
            footprintDepth = 2.42f,
            symmetricFootprint = false,
            windSwayStrength = 0.045f,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "pine_tree_5",
            assetPath = "avlu_models/pine_tree_5.glb",
            category = ModelCategory.TREE,
            pivotMode = ModelPivotMode.ORIGIN,
            targetHeightMeters = 4.30f,
            snowMask = 0.66f,
            defaultMatId = Farm3DMaterial.WOOD,
            footprintWidth = 3.16f,
            footprintDepth = 3.07f,
            symmetricFootprint = false,
            windSwayStrength = 0.048f,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "twisted_tree_3",
            assetPath = "avlu_models/twisted_tree_3.glb",
            category = ModelCategory.TREE,
            pivotMode = ModelPivotMode.ORIGIN,
            targetHeightMeters = 4.40f,
            snowMask = 0.60f,
            defaultMatId = Farm3DMaterial.WOOD,
            footprintWidth = 3.10f,
            footprintDepth = 3.14f,
            symmetricFootprint = false,
            windSwayStrength = 0.040f,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "bush_common",
            assetPath = "avlu_models/bush_common.glb",
            category = ModelCategory.FOLIAGE,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 1.00f,
            snowMask = 0.66f,
            defaultMatId = Farm3DMaterial.FOLIAGE,
            footprintWidth = 1.21f,
            footprintDepth = 1.24f,
            symmetricFootprint = true,
            windSwayStrength = 0.038f,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "bush_common_flowers",
            assetPath = "avlu_models/bush_common_flowers.glb",
            category = ModelCategory.FOLIAGE,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 1.04f,
            snowMask = 0.66f,
            defaultMatId = Farm3DMaterial.FOLIAGE,
            footprintWidth = 1.26f,
            footprintDepth = 1.29f,
            symmetricFootprint = true,
            windSwayStrength = 0.038f,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "flower_3_group",
            assetPath = "avlu_models/flower_3_group.glb",
            category = ModelCategory.FOLIAGE,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 0.56f,
            snowMask = 0.34f,
            defaultMatId = Farm3DMaterial.FOLIAGE,
            footprintWidth = 0.41f,
            footprintDepth = 0.43f,
            symmetricFootprint = true,
            windSwayStrength = 0.068f,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "flower_4_group",
            assetPath = "avlu_models/flower_4_group.glb",
            category = ModelCategory.FOLIAGE,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 0.62f,
            snowMask = 0.34f,
            defaultMatId = Farm3DMaterial.FOLIAGE,
            footprintWidth = 0.44f,
            footprintDepth = 0.34f,
            symmetricFootprint = false,
            windSwayStrength = 0.065f,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "clover_1",
            assetPath = "avlu_models/clover_1.glb",
            category = ModelCategory.FOLIAGE,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 0.46f,
            snowMask = 0.36f,
            defaultMatId = Farm3DMaterial.FOLIAGE,
            footprintWidth = 0.32f,
            footprintDepth = 0.31f,
            symmetricFootprint = true,
            windSwayStrength = 0.060f,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "fern_1",
            assetPath = "avlu_models/fern_1.glb",
            category = ModelCategory.FOLIAGE,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 0.38f,
            snowMask = 0.48f,
            defaultMatId = Farm3DMaterial.FOLIAGE,
            footprintWidth = 1.28f,
            footprintDepth = 1.20f,
            symmetricFootprint = true,
            windSwayStrength = 0.055f,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "grass_wispy_tall",
            assetPath = "avlu_models/grass_wispy_tall.glb",
            category = ModelCategory.FOLIAGE,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 0.54f,
            snowMask = 0.40f,
            defaultMatId = Farm3DMaterial.FOLIAGE,
            footprintWidth = 0.50f,
            footprintDepth = 0.51f,
            symmetricFootprint = true,
            windSwayStrength = 0.085f,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "grass_common_tall",
            assetPath = "avlu_models/grass_common_tall.glb",
            category = ModelCategory.FOLIAGE,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 0.58f,
            snowMask = 0.40f,
            defaultMatId = Farm3DMaterial.FOLIAGE,
            footprintWidth = 0.28f,
            footprintDepth = 0.31f,
            symmetricFootprint = true,
            windSwayStrength = 0.085f,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "plant_1",
            assetPath = "avlu_models/plant_1.glb",
            category = ModelCategory.FOLIAGE,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 0.52f,
            snowMask = 0.45f,
            defaultMatId = Farm3DMaterial.FOLIAGE,
            footprintWidth = 0.65f,
            footprintDepth = 0.71f,
            symmetricFootprint = true,
            windSwayStrength = 0.055f,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "rock_medium_1",
            assetPath = "avlu_models/rock_medium_1.glb",
            category = ModelCategory.ROCK,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 1.05f,
            snowMask = 0.64f,
            defaultMatId = Farm3DMaterial.STONE,
            footprintWidth = 1.50f,
            footprintDepth = 1.39f,
            symmetricFootprint = false,
            windSwayStrength = 0f,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "rock_medium_2",
            assetPath = "avlu_models/rock_medium_2.glb",
            category = ModelCategory.ROCK,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 0.90f,
            snowMask = 0.64f,
            defaultMatId = Farm3DMaterial.STONE,
            footprintWidth = 1.44f,
            footprintDepth = 1.17f,
            symmetricFootprint = false,
            windSwayStrength = 0f,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "rock_medium_3",
            assetPath = "avlu_models/rock_medium_3.glb",
            category = ModelCategory.ROCK,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 1.15f,
            snowMask = 0.64f,
            defaultMatId = Farm3DMaterial.STONE,
            footprintWidth = 1.70f,
            footprintDepth = 1.73f,
            symmetricFootprint = true,
            windSwayStrength = 0f,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "pebble_round_1",
            assetPath = "avlu_models/pebble_round_1.glb",
            category = ModelCategory.ROCK,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 0.12f,
            snowMask = 0.50f,
            defaultMatId = Farm3DMaterial.STONE,
            footprintWidth = 0.63f,
            footprintDepth = 0.46f,
            symmetricFootprint = false,
            windSwayStrength = 0f,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "pebble_round_4",
            assetPath = "avlu_models/pebble_round_4.glb",
            category = ModelCategory.ROCK,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 0.11f,
            snowMask = 0.50f,
            defaultMatId = Farm3DMaterial.STONE,
            footprintWidth = 0.45f,
            footprintDepth = 0.50f,
            symmetricFootprint = true,
            windSwayStrength = 0f,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "pebble_square_1",
            assetPath = "avlu_models/pebble_square_1.glb",
            category = ModelCategory.ROCK,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 0.14f,
            snowMask = 0.50f,
            defaultMatId = Farm3DMaterial.STONE,
            footprintWidth = 0.47f,
            footprintDepth = 0.47f,
            symmetricFootprint = true,
            windSwayStrength = 0f,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "rock_path_round_small_1",
            assetPath = "avlu_models/rock_path_round_small_1.glb",
            category = ModelCategory.PROP,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 0.11f,
            snowMask = 0.52f,
            defaultMatId = Farm3DMaterial.STONE,
            footprintWidth = 1.03f,
            footprintDepth = 1.44f,
            symmetricFootprint = false,
            windSwayStrength = 0f,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "rock_path_square_small_2",
            assetPath = "avlu_models/rock_path_square_small_2.glb",
            category = ModelCategory.PROP,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 0.14f,
            snowMask = 0.52f,
            defaultMatId = Farm3DMaterial.STONE,
            footprintWidth = 0.93f,
            footprintDepth = 0.91f,
            symmetricFootprint = true,
            windSwayStrength = 0f,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "rock_path_square_wide",
            assetPath = "avlu_models/rock_path_square_wide.glb",
            category = ModelCategory.PROP,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 0.16f,
            snowMask = 0.52f,
            defaultMatId = Farm3DMaterial.STONE,
            footprintWidth = 1.86f,
            footprintDepth = 1.80f,
            symmetricFootprint = true,
            windSwayStrength = 0f,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "mushroom_common",
            assetPath = "avlu_models/mushroom_common.glb",
            category = ModelCategory.PROP,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 0.36f,
            snowMask = 0.35f,
            defaultMatId = Farm3DMaterial.PLAIN,
            footprintWidth = 0.44f,
            footprintDepth = 0.61f,
            symmetricFootprint = false,
            windSwayStrength = 0f,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "mushroom_laetiporus",
            assetPath = "avlu_models/mushroom_laetiporus.glb",
            category = ModelCategory.PROP,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 0.48f,
            snowMask = 0.38f,
            defaultMatId = Farm3DMaterial.PLAIN,
            footprintWidth = 0.85f,
            footprintDepth = 0.69f,
            symmetricFootprint = false,
            windSwayStrength = 0f,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        // --- G4 Part 2b: Ultimate Crops (CC0) — plot growth stages (1..4) & fruit trees (1..4 + harvested) ---
        // Corn (Mısır) stages 0..3
        cropSpec("corn_1", 0.34f, 0.15f, 0.05f, sway = 0.032f, snow = 0.28f),
        cropSpec("corn_2", 0.64f, 0.28f, 0.30f, sway = 0.042f, snow = 0.36f),
        cropSpec("corn_3", 1.05f, 0.57f, 0.48f, sway = 0.050f, snow = 0.42f),
        cropSpec("corn_4", 1.48f, 0.67f, 0.49f, sway = 0.058f, snow = 0.48f),
        // Wheat (Buğday) stages 0..3
        cropSpec("wheat_1", 0.24f, 0.13f, 0.05f, sway = 0.040f, snow = 0.25f),
        cropSpec("wheat_2", 0.52f, 0.07f, 0.12f, sway = 0.055f, snow = 0.32f),
        cropSpec("wheat_3", 0.72f, 0.17f, 0.25f, sway = 0.068f, snow = 0.36f),
        cropSpec("wheat_4", 0.96f, 0.10f, 0.06f, sway = 0.078f, snow = 0.40f),
        // Rice (Pirinç) stages 0..3
        cropSpec("rice_1", 0.28f, 0.12f, 0.05f, sway = 0.036f, snow = 0.25f),
        cropSpec("rice_2", 0.52f, 0.23f, 0.12f, sway = 0.050f, snow = 0.32f),
        cropSpec("rice_3", 0.74f, 0.60f, 0.23f, sway = 0.060f, snow = 0.38f),
        cropSpec("rice_4", 0.94f, 0.77f, 0.87f, sway = 0.070f, snow = 0.42f),
        // Tomato (Domates) stages 0..3
        cropSpec("tomato_1", 0.22f, 0.12f, 0.08f, sway = 0.025f, snow = 0.24f),
        cropSpec("tomato_2", 0.62f, 0.30f, 0.15f, sway = 0.032f, snow = 0.34f),
        cropSpec("tomato_3", 1.02f, 0.46f, 0.42f, sway = 0.036f, snow = 0.40f),
        cropSpec("tomato_4", 1.24f, 0.57f, 0.58f, sway = 0.040f, snow = 0.45f),
        // Pumpkin (Bal Kabağı) stages 0..3
        cropSpec("pumpkin_1", 0.24f, 0.13f, 0.06f, sway = 0.024f, snow = 0.24f),
        cropSpec("pumpkin_2", 0.30f, 0.55f, 0.52f, sway = 0.022f, snow = 0.34f),
        cropSpec("pumpkin_3", 0.44f, 0.98f, 0.84f, sway = 0.020f, snow = 0.42f),
        cropSpec("pumpkin_4", 0.62f, 1.36f, 1.13f, sway = 0.016f, snow = 0.52f),
        // Lettuce (Marul) stages 0..3
        cropSpec("lettuce_1", 0.22f, 0.21f, 0.08f, sway = 0.022f, snow = 0.26f),
        cropSpec("lettuce_2", 0.32f, 0.33f, 0.33f, sway = 0.024f, snow = 0.34f),
        cropSpec("lettuce_3", 0.40f, 0.65f, 0.71f, sway = 0.022f, snow = 0.42f),
        cropSpec("lettuce_4", 0.50f, 1.10f, 1.10f, sway = 0.018f, snow = 0.48f),
        // Watermelon (Karpuz) stages 0..3
        cropSpec("watermelon_1", 0.24f, 0.13f, 0.06f, sway = 0.024f, snow = 0.24f),
        cropSpec("watermelon_2", 0.30f, 0.55f, 0.52f, sway = 0.022f, snow = 0.34f),
        cropSpec("watermelon_3", 0.44f, 0.98f, 0.84f, sway = 0.020f, snow = 0.42f),
        cropSpec("watermelon_4", 0.60f, 1.31f, 1.09f, sway = 0.015f, snow = 0.52f),
        // Bush Berries (Böğürtlen) stages 0..3
        cropSpec("bush_berries_1", 0.28f, 0.21f, 0.05f, sway = 0.028f, snow = 0.28f),
        cropSpec("bush_berries_2", 0.48f, 0.56f, 0.49f, sway = 0.032f, snow = 0.38f),
        cropSpec("bush_berries_3", 0.74f, 1.27f, 1.10f, sway = 0.036f, snow = 0.48f),
        cropSpec("bush_berries_4", 1.00f, 1.35f, 1.09f, sway = 0.038f, snow = 0.56f),
        // Apple fruit tree stages 0..3 + harvested (binds to tree_apple / apple_tree)
        fruitTreeSpec("apple_1", 0.65f, 0.62f, 0.28f, sway = 0.025f, snow = 0.42f),
        fruitTreeSpec("apple_2", 1.45f, 0.80f, 0.68f, sway = 0.035f, snow = 0.52f),
        fruitTreeSpec("apple_3", 2.45f, 1.37f, 1.14f, sway = 0.044f, snow = 0.58f),
        fruitTreeSpec("apple_4", 3.25f, 2.19f, 1.86f, sway = 0.050f, snow = 0.62f),
        fruitTreeSpec("apple_harvested", 3.25f, 2.12f, 1.86f, sway = 0.050f, snow = 0.62f),
        // Orange fruit tree stages 0..3 + harvested (binds to tree_orange)
        fruitTreeSpec("orange_1", 0.65f, 0.62f, 0.28f, sway = 0.025f, snow = 0.42f),
        fruitTreeSpec("orange_2", 1.45f, 0.68f, 0.81f, sway = 0.035f, snow = 0.52f),
        fruitTreeSpec("orange_3", 2.45f, 1.06f, 1.29f, sway = 0.044f, snow = 0.58f),
        fruitTreeSpec("orange_4", 3.25f, 2.19f, 1.86f, sway = 0.050f, snow = 0.62f),
        fruitTreeSpec("orange_harvested", 3.25f, 2.12f, 1.86f, sway = 0.050f, snow = 0.62f)
    ) + Farm3DActorCatalog.allSpecs + PendingPackModelSpecs.specs + InteriorCc0ModelSpecs.specs).associateBy { it.modelId }

    private fun cropSpec(
        id: String,
        targetHeight: Float,
        footprintW: Float,
        footprintD: Float,
        sway: Float,
        snow: Float
    ): ExternalModelSpec = ExternalModelSpec(
        modelId = id,
        assetPath = "avlu_models/$id.glb",
        category = ModelCategory.PROP,
        pivotMode = ModelPivotMode.BOTTOM_CENTER,
        targetHeightMeters = targetHeight,
        snowMask = snow,
        defaultMatId = Farm3DMaterial.PLAIN,
        footprintWidth = footprintW,
        footprintDepth = footprintD,
        symmetricFootprint = false,
        windSwayStrength = sway,
        allowMaterialTint = false,
        allowProceduralFallback = true
    )

    private fun fruitTreeSpec(
        id: String,
        targetHeight: Float,
        footprintW: Float,
        footprintD: Float,
        sway: Float,
        snow: Float
    ): ExternalModelSpec = ExternalModelSpec(
        modelId = id,
        assetPath = "avlu_models/$id.glb",
        category = ModelCategory.TREE,
        pivotMode = ModelPivotMode.ORIGIN,
        targetHeightMeters = targetHeight,
        snowMask = snow,
        defaultMatId = Farm3DMaterial.PLAIN,
        footprintWidth = footprintW,
        footprintDepth = footprintD,
        symmetricFootprint = false,
        windSwayStrength = sway,
        allowMaterialTint = false,
        allowProceduralFallback = true
    )

    /** Crop species rendered via bundled G4 Ultimate_Crops stage GLBs (stage 0..3 -> _1.._4). */
    val glbCropSpeciesIds: Set<String> = setOf(
        "corn", "wheat", "rice", "tomato", "pumpkin", "lettuce", "watermelon", "bush_berries"
    )

    fun specFor(modelId: String): ExternalModelSpec? = entries[modelId]

    /** Resolves an external model spec for a planted farm plot [speciesId] and growth [stage] (`0..3`). */
    fun cropSpecForPlot(speciesId: String, stage: Int): ExternalModelSpec? {
        if (speciesId !in glbCropSpeciesIds) return null
        val s = stage.coerceIn(0, 3) + 1
        return entries["${speciesId}_$s"]
    }

    /**
     * Local plot offsets `(dx, dz, yawDeg)` inside a 1.70m furrow bed so slender stalk crops form
     * natural clusters while broad vine/bush crops stay centered cleanly.
     */
    fun cropClusterOffsets(speciesId: String, slotSeed: Int = 0): List<Triple<Float, Float, Float>> {
        val baseYaw = ((slotSeed * 53) % 360).toFloat()
        return when (speciesId) {
            "wheat" -> listOf(
                Triple(-0.34f, -0.28f, (baseYaw + 12f) % 360f),
                Triple(0.32f, -0.24f, (baseYaw + 84f) % 360f),
                Triple(0.0f, 0.02f, (baseYaw + 156f) % 360f),
                Triple(-0.30f, 0.30f, (baseYaw + 228f) % 360f),
                Triple(0.30f, 0.28f, (baseYaw + 300f) % 360f)
            )
            "corn" -> listOf(
                Triple(-0.28f, -0.16f, (baseYaw + 18f) % 360f),
                Triple(0.28f, 0.18f, (baseYaw + 148f) % 360f)
            )
            "rice" -> listOf(
                Triple(-0.25f, -0.12f, (baseYaw + 24f) % 360f),
                Triple(0.25f, 0.14f, (baseYaw + 198f) % 360f)
            )
            "tomato" -> listOf(
                Triple(-0.28f, -0.10f, (baseYaw + 15f) % 360f),
                Triple(0.28f, 0.12f, (baseYaw + 165f) % 360f)
            )
            else -> listOf(Triple(0f, 0f, baseYaw))
        }
    }

    /**
     * Resolves an external model spec for placed decor/trees, mapping growth/harvest fruit-tree
     * lifecycle states (`tree_apple`, `tree_orange`) to their corresponding stage/harvested GLBs.
     */
    fun decorSpecForState(
        accessoryId: String,
        treeStage: Int = 3,
        treeHasFruit: Boolean = true
    ): ExternalModelSpec? = when {
        accessoryId in InteriorCc0ModelSpecs.proceduralDefaultIds -> null
        accessoryId in setOf("tree_apple", "apple_tree", "tree_cherry") -> fruitTreeSpecForPrefix("apple", treeStage, treeHasFruit)
        accessoryId in setOf("tree_orange", "tree_lemon", "tree_peach") -> fruitTreeSpecForPrefix("orange", treeStage, treeHasFruit)
        else -> entries[InteriorCc0ModelSpecs.resolveVisualModelId(accessoryId)]
    }

    private fun fruitTreeSpecForPrefix(prefix: String, treeStage: Int, treeHasFruit: Boolean): ExternalModelSpec? {
        val stage = treeStage.coerceIn(0, 3)
        val id = when {
            stage < 3 -> "${prefix}_${stage + 1}"
            treeHasFruit -> "${prefix}_4"
            else -> "${prefix}_harvested"
        }
        return entries[id]
    }

    fun hasExternalModel(modelId: String): Boolean = modelId in entries

    fun isSymmetric(modelId: String): Boolean = entries[modelId]?.symmetricFootprint == true

    fun allSpecs(): List<ExternalModelSpec> = entries.values.toList()

    /** Static G3/G4 nature, crop, and prop specs (excluding on-demand G5-G7 skeletal actors). */
    fun staticSceneSpecs(): List<ExternalModelSpec> = entries.values.filter {
        it.category != ModelCategory.CHARACTER && it.category != ModelCategory.ANIMAL
    }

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
