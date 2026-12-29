package com.example.ui.farm3d

/**
 * G5/G6/G7 catalog registering all 70 prepared CC0 character, outfit, hair, animation,
 * and animal GLB models.
 *
 * All 43 humanoid models share the canonical 65-joint skeletal hierarchy rooted at 'root'.
 * All 19 animal models come pre-normalized to their target height (scaleApplied baked).
 *
 * Source documentation: docs/AVLU-G5-G7-MODELLER.md
 * Source manifest: model_sources/prepared_g5_g7/manifest.json
 */
object Farm3DActorCatalog {

    val bodySpecs: List<ExternalModelSpec> = listOf(
        ExternalModelSpec(
            modelId = "body_female",
            assetPath = "avlu_models/characters/body/body_female.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "body_male",
            assetPath = "avlu_models/characters/body/body_male.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        )
    )

    val animationLibrarySpecs: List<ExternalModelSpec> = listOf(
        ExternalModelSpec(
            modelId = "ual1_standard",
            assetPath = "avlu_models/animations/ual1_standard.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "ual2_standard",
            assetPath = "avlu_models/animations/ual2_standard.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "mannequin_f",
            assetPath = "avlu_models/animations/mannequin_f.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        )
    )

    val hairSpecs: List<ExternalModelSpec> = listOf(
        ExternalModelSpec(
            modelId = "eyebrows_female",
            assetPath = "avlu_models/characters/hair/eyebrows_female.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "eyebrows_female_origin0",
            assetPath = "avlu_models/characters/hair/eyebrows_female_origin0.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "eyebrows_regular",
            assetPath = "avlu_models/characters/hair/eyebrows_regular.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "eyebrows_regular_origin0",
            assetPath = "avlu_models/characters/hair/eyebrows_regular_origin0.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "hair_beard",
            assetPath = "avlu_models/characters/hair/hair_beard.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "hair_beard_origin0",
            assetPath = "avlu_models/characters/hair/hair_beard_origin0.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "hair_buns",
            assetPath = "avlu_models/characters/hair/hair_buns.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "hair_buns_origin0",
            assetPath = "avlu_models/characters/hair/hair_buns_origin0.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "hair_buzzed",
            assetPath = "avlu_models/characters/hair/hair_buzzed.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "hair_buzzed_origin0",
            assetPath = "avlu_models/characters/hair/hair_buzzed_origin0.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "hair_buzzed_female",
            assetPath = "avlu_models/characters/hair/hair_buzzed_female.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "hair_buzzed_female_origin0",
            assetPath = "avlu_models/characters/hair/hair_buzzed_female_origin0.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "hair_long",
            assetPath = "avlu_models/characters/hair/hair_long.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "hair_long_origin0",
            assetPath = "avlu_models/characters/hair/hair_long_origin0.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "hair_simple_parted",
            assetPath = "avlu_models/characters/hair/hair_simple_parted.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "hair_simple_parted_origin0",
            assetPath = "avlu_models/characters/hair/hair_simple_parted_origin0.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        )
    )

    val outfitSpecs: List<ExternalModelSpec> = listOf(
        ExternalModelSpec(
            modelId = "female_peasant",
            assetPath = "avlu_models/outfits/female_peasant.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "female_ranger",
            assetPath = "avlu_models/outfits/female_ranger.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "male_peasant",
            assetPath = "avlu_models/outfits/male_peasant.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "male_ranger",
            assetPath = "avlu_models/outfits/male_ranger.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "female_peasant_arms",
            assetPath = "avlu_models/outfits/modular/female_peasant_arms.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "female_peasant_body",
            assetPath = "avlu_models/outfits/modular/female_peasant_body.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "female_peasant_feet",
            assetPath = "avlu_models/outfits/modular/female_peasant_feet.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "female_peasant_legs",
            assetPath = "avlu_models/outfits/modular/female_peasant_legs.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "female_ranger_acc_pauldrons",
            assetPath = "avlu_models/outfits/modular/female_ranger_acc_pauldrons.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "female_ranger_arms",
            assetPath = "avlu_models/outfits/modular/female_ranger_arms.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "female_ranger_arms_bracer",
            assetPath = "avlu_models/outfits/modular/female_ranger_arms_bracer.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "female_ranger_body",
            assetPath = "avlu_models/outfits/modular/female_ranger_body.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "female_ranger_body_belts",
            assetPath = "avlu_models/outfits/modular/female_ranger_body_belts.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "female_ranger_feet_boots",
            assetPath = "avlu_models/outfits/modular/female_ranger_feet_boots.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "female_ranger_feet_kneepads",
            assetPath = "avlu_models/outfits/modular/female_ranger_feet_kneepads.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "female_ranger_head_hood",
            assetPath = "avlu_models/outfits/modular/female_ranger_head_hood.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "female_ranger_legs",
            assetPath = "avlu_models/outfits/modular/female_ranger_legs.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "male_peasant_arms",
            assetPath = "avlu_models/outfits/modular/male_peasant_arms.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "male_peasant_body",
            assetPath = "avlu_models/outfits/modular/male_peasant_body.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "male_peasant_feet",
            assetPath = "avlu_models/outfits/modular/male_peasant_feet.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "male_peasant_legs",
            assetPath = "avlu_models/outfits/modular/male_peasant_legs.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "male_ranger_acc_pauldron",
            assetPath = "avlu_models/outfits/modular/male_ranger_acc_pauldron.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "male_ranger_arms",
            assetPath = "avlu_models/outfits/modular/male_ranger_arms.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "male_ranger_arms_bracer",
            assetPath = "avlu_models/outfits/modular/male_ranger_arms_bracer.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "male_ranger_body",
            assetPath = "avlu_models/outfits/modular/male_ranger_body.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "male_ranger_body_belts",
            assetPath = "avlu_models/outfits/modular/male_ranger_body_belts.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "male_ranger_feet_boots",
            assetPath = "avlu_models/outfits/modular/male_ranger_feet_boots.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "male_ranger_feet_kneepads",
            assetPath = "avlu_models/outfits/modular/male_ranger_feet_kneepads.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "male_ranger_head_hood",
            assetPath = "avlu_models/outfits/modular/male_ranger_head_hood.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "male_ranger_legs",
            assetPath = "avlu_models/outfits/modular/male_ranger_legs.glb",
            category = ModelCategory.CHARACTER,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            footprintWidth = 0.6f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        )
    )

    val animalSpecs: List<ExternalModelSpec> = listOf(
        ExternalModelSpec(
            modelId = "animated_alpaca",
            assetPath = "avlu_models/animals/animated/alpaca.glb",
            category = ModelCategory.ANIMAL,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 1.15f,
            footprintWidth = 1.2f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "animated_bull",
            assetPath = "avlu_models/animals/animated/bull.glb",
            category = ModelCategory.ANIMAL,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 1.6f,
            footprintWidth = 1.8f,
            footprintDepth = 0.8f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "animated_cow",
            assetPath = "avlu_models/animals/animated/cow.glb",
            category = ModelCategory.ANIMAL,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 1.45f,
            footprintWidth = 1.8f,
            footprintDepth = 0.8f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "animated_deer",
            assetPath = "avlu_models/animals/animated/deer.glb",
            category = ModelCategory.ANIMAL,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 1.25f,
            footprintWidth = 1.2f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "animated_donkey",
            assetPath = "avlu_models/animals/animated/donkey.glb",
            category = ModelCategory.ANIMAL,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 1.35f,
            footprintWidth = 1.2f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "animated_fox",
            assetPath = "avlu_models/animals/animated/fox.glb",
            category = ModelCategory.ANIMAL,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 0.45f,
            footprintWidth = 0.65f,
            footprintDepth = 0.4f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "animated_horse",
            assetPath = "avlu_models/animals/animated/horse.glb",
            category = ModelCategory.ANIMAL,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 1.65f,
            footprintWidth = 1.8f,
            footprintDepth = 0.8f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "animated_horse_white",
            assetPath = "avlu_models/animals/animated/horse_white.glb",
            category = ModelCategory.ANIMAL,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 1.65f,
            footprintWidth = 1.8f,
            footprintDepth = 0.8f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "animated_husky",
            assetPath = "avlu_models/animals/animated/husky.glb",
            category = ModelCategory.ANIMAL,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 0.62f,
            footprintWidth = 0.65f,
            footprintDepth = 0.4f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "animated_shiba_inu",
            assetPath = "avlu_models/animals/animated/shiba_inu.glb",
            category = ModelCategory.ANIMAL,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 0.42f,
            footprintWidth = 0.65f,
            footprintDepth = 0.4f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "animated_stag",
            assetPath = "avlu_models/animals/animated/stag.glb",
            category = ModelCategory.ANIMAL,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 1.55f,
            footprintWidth = 1.8f,
            footprintDepth = 0.8f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "animated_wolf",
            assetPath = "avlu_models/animals/animated/wolf.glb",
            category = ModelCategory.ANIMAL,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 0.85f,
            footprintWidth = 1.2f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "farm_cow",
            assetPath = "avlu_models/animals/farm/cow.glb",
            category = ModelCategory.ANIMAL,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 1.45f,
            footprintWidth = 1.8f,
            footprintDepth = 0.8f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "farm_horse",
            assetPath = "avlu_models/animals/farm/horse.glb",
            category = ModelCategory.ANIMAL,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 1.65f,
            footprintWidth = 1.8f,
            footprintDepth = 0.8f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "farm_llama",
            assetPath = "avlu_models/animals/farm/llama.glb",
            category = ModelCategory.ANIMAL,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 1.75f,
            footprintWidth = 1.8f,
            footprintDepth = 0.8f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "farm_pig",
            assetPath = "avlu_models/animals/farm/pig.glb",
            category = ModelCategory.ANIMAL,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 0.85f,
            footprintWidth = 1.2f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "farm_pug",
            assetPath = "avlu_models/animals/farm/pug.glb",
            category = ModelCategory.ANIMAL,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 0.32f,
            footprintWidth = 0.65f,
            footprintDepth = 0.4f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "farm_sheep",
            assetPath = "avlu_models/animals/farm/sheep.glb",
            category = ModelCategory.ANIMAL,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 0.85f,
            footprintWidth = 1.2f,
            footprintDepth = 0.6f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        ),
        ExternalModelSpec(
            modelId = "farm_zebra",
            assetPath = "avlu_models/animals/farm/zebra.glb",
            category = ModelCategory.ANIMAL,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 1.55f,
            footprintWidth = 1.8f,
            footprintDepth = 0.8f,
            symmetricFootprint = true,
            allowMaterialTint = false,
            allowProceduralFallback = true
        )
    )

    val allSpecs: List<ExternalModelSpec> = bodySpecs + animationLibrarySpecs + hairSpecs + outfitSpecs + animalSpecs

    val entries: Map<String, ExternalModelSpec> = allSpecs.associateBy { it.modelId }

    fun specFor(id: String): ExternalModelSpec? = entries[id]

    fun hasActor(id: String): Boolean = id in entries

    fun isAnimal(id: String): Boolean = entries[id]?.category == ModelCategory.ANIMAL

    fun isCharacter(id: String): Boolean = entries[id]?.category == ModelCategory.CHARACTER

    /**
     * Core G5-G7 models preloaded eagerly on startup (bodies, standard animation libraries,
     * and common active farm pet species). Remaining outfits/hair/wild animals load on demand
     * via [Farm3DGltfCache.getOrRequestAsync] to stay well within the 48 MiB CPU budget.
     */
    val corePreloadSpecs: List<ExternalModelSpec> = listOfNotNull(
        entries["body_female"],
        entries["body_male"],
        entries["ual1_standard"],
        entries["ual2_standard"],
        entries["animated_horse"],
        entries["animated_husky"],
        entries["farm_sheep"]
    )

    /**
     * Maps gameplay pet species string to the best matching G5/G7 rigged animal asset ID,
     * or `null` when no matching GLB exists (e.g. `cat`, `chicken`) so procedural fallback runs.
     */
    fun resolvePetModelId(species: String, preferAnimated: Boolean = true): String? {
        val s = species.lowercase().trim()
        return when {
            s.contains("horse") -> if (preferAnimated) "animated_horse" else "farm_horse"
            s.contains("cow") || s.contains("bull") -> if (preferAnimated) "animated_cow" else "farm_cow"
            s.contains("dog") || s.contains("husky") -> "animated_husky"
            s.contains("shiba") || s.contains("pug") -> if (preferAnimated) "animated_shiba_inu" else "farm_pug"
            s.contains("sheep") -> "farm_sheep"
            s.contains("pig") -> "farm_pig"
            s.contains("llama") || s.contains("alpaca") -> if (preferAnimated) "animated_alpaca" else "farm_llama"
            s.contains("deer") || s.contains("stag") -> "animated_deer"
            s.contains("wolf") || s.contains("fox") -> "animated_fox"
            s.contains("donkey") -> "animated_donkey"
            s.contains("zebra") -> "farm_zebra"
            else -> null
        }
    }

    /**
     * Canonical 65 joint names in exact skin order from index 0 to 64 (verified against body_female.glb).
     */
    val CANONICAL_65_JOINTS: List<String> = listOf(
        "root", "pelvis", "spine_01", "spine_02", "spine_03", "neck_01", "Head",
        "clavicle_l", "upperarm_l", "lowerarm_l", "hand_l",
        "index_01_l", "index_02_l", "index_03_l", "index_04_leaf_l",
        "middle_01_l", "middle_02_l", "middle_03_l", "middle_04_leaf_l",
        "pinky_01_l", "pinky_02_l", "pinky_03_l", "pinky_04_leaf_l",
        "ring_01_l", "ring_02_l", "ring_03_l", "ring_04_leaf_l",
        "thumb_01_l", "thumb_02_l", "thumb_03_l", "thumb_04_leaf_l",
        "clavicle_r", "upperarm_r", "lowerarm_r", "hand_r",
        "index_01_r", "index_02_r", "index_03_r", "index_04_leaf_r",
        "middle_01_r", "middle_02_r", "middle_03_r", "middle_04_leaf_r",
        "pinky_01_r", "pinky_02_r", "pinky_03_r", "pinky_04_leaf_r",
        "ring_01_r", "ring_02_r", "ring_03_r", "ring_04_leaf_r",
        "thumb_01_r", "thumb_02_r", "thumb_03_r", "thumb_04_leaf_r",
        "thigh_l", "calf_l", "foot_l", "ball_l", "ball_leaf_l",
        "thigh_r", "calf_r", "foot_r", "ball_r", "ball_leaf_r"
    )
}
