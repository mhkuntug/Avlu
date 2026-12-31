package com.example.ui.farm3d

import com.example.data.model.InteriorCc0PackCatalog

/**
 * Placement transform for a GLB handheld tool attached to a character hand socket.
 * GLB assets are normalized BOTTOM_CENTER (Y up, base at Y=0).
 */
data class HeldToolGlbSpec(
    val modelId: String,
    val scale: Float = 1.0f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val offsetZ: Float = 0f,
    val rotXDeg: Float = 0f,
    val rotYDeg: Float = 0f,
    val rotZDeg: Float = 0f
)

/**
 * External model specs for the 142 verified CC0-1.0 furniture, bathroom, and interior GLBs
 * (`ultimate_furniture` + `ultimate_house_interior`), plus the render-layer maps for:
 *  - Hybrid visual replacement of matching existing procedural furniture (preserving gameplay
 *    interactions, collision boxes, dynamic water/fire/quilt/light FX, and customization).
 *  - Real GLB handheld tool rendering attached to character hand sockets (with procedural fallback).
 */
object InteriorCc0ModelSpecs {

    val specs: List<ExternalModelSpec> = InteriorCc0PackCatalog.records.map { rec ->
        val category = when (rec.modelCategory) {
            "FOLIAGE" -> ModelCategory.FOLIAGE
            "FURNITURE" -> ModelCategory.FURNITURE
            else -> ModelCategory.PROP
        }
        val defaultMatId = when (category) {
            ModelCategory.FOLIAGE -> Farm3DMaterial.FOLIAGE
            ModelCategory.FURNITURE -> Farm3DMaterial.WOOD
            else -> Farm3DMaterial.PLAIN
        }
        ExternalModelSpec(
            modelId = rec.modelId,
            assetPath = "avlu_models/${rec.id}.glb",
            category = category,
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = null,
            snowMask = if (category == ModelCategory.FOLIAGE) 0.55f else 0.45f,
            defaultMatId = defaultMatId,
            footprintWidth = rec.widthMeters.coerceIn(0.04f, 10f),
            footprintDepth = rec.depthMeters.coerceIn(0.04f, 10f),
            symmetricFootprint = kotlin.math.abs(rec.widthMeters - rec.depthMeters) < 0.05f,
            windSwayStrength = if (category == ModelCategory.FOLIAGE) 0.03f else 0f,
            allowMaterialTint = true,
            allowProceduralFallback = true
        )
    }

    /**
     * Render-only replacement mapping from existing procedural furniture IDs to bundled GLB
     * model IDs. Data-layer `accessoryId` values and Firestore documents stay unchanged.
     * Modular `kitchen_counter`, `kitchen_bar`, and window-bound `curtain` remain parametric.
     */
    val visualReplacementMap: Map<String, String> = mapOf(
        "double_bed" to "bed_double",
        "cozy_sofa" to "sofa2",
        "patio_sofa_set" to "couch_medium1",
        "lounge_set" to "sofa3",
        "bathtub" to "bathroom_bathtub",
        "toilet" to "bathroom_toilet",
        "bathroom_sink" to "bathroom_sink",
        "bathroom_mirror" to "bathroom_mirror1",
        "wardrobe" to "ufn_closet",
        "study_desk" to "desk",
        "dining_table" to "table2",
        "kitchen_chair" to "ufn_chair",
        "fireplace" to "fireplace",
        "bookshelf" to "bookshelf",
        "retro_fridge" to "kitchen_fridge",
        "nightstand" to "night_stand",
        "floor_lamp" to "light_stand1",
        "lamp_post" to "light_stand2",
        "bench" to "od_bench",
        "sleep_mat" to "bedroll",
        "gazebo" to "od_gazebo",
        "rug_living" to "carpet_1",
        "rug_bedroom" to "carpet_2",
        "rug_bathroom" to "carpet_round"
    )

    /** Optional yaw/scale adjustments so swapped GLBs align with existing furniture footprints. */
    data class VisualReplacementTransform(
        val yawOffsetDeg: Float = 0f,
        val scaleX: Float = 1f,
        val scaleY: Float = 1f,
        val scaleZ: Float = 1f
    )

    val visualReplacementTransforms: Map<String, VisualReplacementTransform> = mapOf(
        "bathtub" to VisualReplacementTransform(yawOffsetDeg = 90f, scaleX = 1.0f, scaleY = 1.0f, scaleZ = 1.0f),
        "dining_table" to VisualReplacementTransform(yawOffsetDeg = 90f, scaleX = 0.72f, scaleY = 0.96f, scaleZ = 0.72f),
        "double_bed" to VisualReplacementTransform(yawOffsetDeg = 0f, scaleX = 1.32f, scaleY = 1.0f, scaleZ = 1.08f),
        "study_desk" to VisualReplacementTransform(yawOffsetDeg = 0f, scaleX = 0.82f, scaleY = 0.88f, scaleZ = 0.88f),
        "wardrobe" to VisualReplacementTransform(yawOffsetDeg = 0f, scaleX = 1.45f, scaleY = 1.25f, scaleZ = 1.25f),
        "bathroom_mirror" to VisualReplacementTransform(yawOffsetDeg = 0f, scaleX = 1.65f, scaleY = 1.45f, scaleZ = 1.0f),
        "gazebo" to VisualReplacementTransform(yawOffsetDeg = 0f, scaleX = 0.46f, scaleY = 0.44f, scaleZ = 0.46f),
        "sleep_mat" to VisualReplacementTransform(yawOffsetDeg = 0f, scaleX = 1.25f, scaleY = 0.85f, scaleZ = 1.25f),
        "rug_living" to VisualReplacementTransform(yawOffsetDeg = 90f, scaleX = 1.65f, scaleY = 1.0f, scaleZ = 1.65f),
        "rug_bedroom" to VisualReplacementTransform(yawOffsetDeg = 0f, scaleX = 1.35f, scaleY = 1.0f, scaleZ = 1.35f),
        "rug_bathroom" to VisualReplacementTransform(yawOffsetDeg = 0f, scaleX = 0.92f, scaleY = 1.0f, scaleZ = 0.92f)
    )

    /**
     * Props that replace their base static body with a GLB while still keeping dynamic
     * gameplay FX overlays (water fill, quilt/blanket, flames, night light glow).
     */
    val dynamicOverlayProps: Set<String> = setOf(
        "double_bed",
        "cozy_sofa",
        "patio_sofa_set",
        "lounge_set",
        "bathtub",
        "bathroom_sink",
        "fireplace",
        "floor_lamp",
        "lamp_post",
        "retro_fridge"
    )

    /** Real GLB handheld props attached to right/left character hand sockets during actions. */
    val heldToolModelMap: Map<String, HeldToolGlbSpec> = mapOf(
        "axe" to HeldToolGlbSpec("axe", scale = 1.0f, offsetY = -0.10f, rotXDeg = -90f),
        "pickaxe" to HeldToolGlbSpec("pickaxe", scale = 0.95f, offsetY = -0.08f, rotXDeg = -90f),
        "shovel" to HeldToolGlbSpec("sk_shovel", scale = 0.85f, offsetY = -0.05f, rotXDeg = -90f),
        "chef_knife" to HeldToolGlbSpec("chef_knife", scale = 0.85f, offsetY = -0.04f, rotXDeg = -90f),
        "ladle" to HeldToolGlbSpec("laddle", scale = 0.90f, offsetY = -0.05f, rotXDeg = -90f),
        "cup" to HeldToolGlbSpec("od_cup_tea", scale = 0.95f, offsetY = -0.02f),
        "meal_plate" to HeldToolGlbSpec("plate_oval", scale = 1.15f, offsetY = 0.01f)
    )

    fun resolveVisualModelId(accessoryId: String): String =
        PineVarietyCatalog.resolveBaseModelId(accessoryId)
            ?: NatureVarietyCatalog.resolveBaseModelId(accessoryId)
            ?: visualReplacementMap[accessoryId]
            ?: accessoryId

    fun visualTransformFor(
        accessoryId: String,
        treeStage: Int = 3,
        treeGrowth01: Float? = null
    ): VisualReplacementTransform? =
        PineVarietyCatalog.variantForAccessory(accessoryId)?.let { v ->
            VisualReplacementTransform(
                yawOffsetDeg = v.yawOffsetDeg,
                scaleX = v.scaleXZ,
                scaleY = v.scaleY,
                scaleZ = v.scaleXZ
            )
        } ?: NatureVarietyCatalog.visualTransformFor(accessoryId, treeStage, treeGrowth01)
            ?: visualReplacementTransforms[accessoryId]
}
