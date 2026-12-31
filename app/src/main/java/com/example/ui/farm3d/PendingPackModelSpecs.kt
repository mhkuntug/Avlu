package com.example.ui.farm3d

import com.example.data.model.PendingPackCatalog

/**
 * External model specs for the 280 prepared pending-license pack models
 * (cooking_assets, furniture, outdoor_decorations, survival_pack, survival_kit).
 *
 * The GLB files ship inside the APK (flat under `avlu_models/`) while their licenses
 * stay unconfirmed (`license="unverified"` in model_sources/prepared_packs_2026_12/manifest.json,
 * tracked via `pendingLicenses`). PendingPackCatalog is the single source of truth for the
 * per-model game metadata; this file only derives renderer specs from it.
 *
 * Policy for every pending spec:
 * - BOTTOM_CENTER pivot with targetHeightMeters = null: the prepared packs already ship in
 *   meter scale, so no runtime rescaling happens (prepared bounds are authoritative).
 * - allowMaterialTint = false: unverified textures must not be recolored until licenses land.
 * - allowProceduralFallback = true: a generic procedural stand-in keeps the scene alive if a
 *   GLB ever fails to parse.
 */
object PendingPackModelSpecs {

    val specs: List<ExternalModelSpec> = PendingPackCatalog.records.map { rec ->
        val category = when (rec.modelCategory) {
            "TREE" -> ModelCategory.TREE
            "FOLIAGE" -> ModelCategory.FOLIAGE
            "ROCK" -> ModelCategory.ROCK
            "FURNITURE" -> ModelCategory.FURNITURE
            else -> ModelCategory.PROP
        }
        val snowMask = when (category) {
            ModelCategory.TREE -> 0.60f
            ModelCategory.FOLIAGE -> 0.55f
            ModelCategory.ROCK -> 0.50f
            else -> 0.45f
        }
        val defaultMatId = when (category) {
            ModelCategory.TREE -> Farm3DMaterial.WOOD
            ModelCategory.FOLIAGE -> Farm3DMaterial.FOLIAGE
            ModelCategory.ROCK -> Farm3DMaterial.STONE
            ModelCategory.FURNITURE -> Farm3DMaterial.WOOD
            else -> Farm3DMaterial.PLAIN
        }
        val windSway = when (category) {
            ModelCategory.TREE -> 0.05f
            ModelCategory.FOLIAGE -> 0.06f
            else -> 0f
        }
        val w = rec.widthMeters.coerceIn(0.04f, 10f)
        val d = rec.depthMeters.coerceIn(0.04f, 10f)
        ExternalModelSpec(
            modelId = rec.modelId,
            assetPath = "avlu_models/${rec.id}.glb",
            category = category,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            snowMask = snowMask,
            defaultMatId = defaultMatId,
            footprintWidth = w,
            footprintDepth = d,
            symmetricFootprint = kotlin.math.abs(rec.widthMeters - rec.depthMeters) < 0.05f,
            windSwayStrength = windSway,
            allowMaterialTint = false,
            allowProceduralFallback = true
        )
    }
}