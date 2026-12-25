package com.example.ui.farm3d

import com.example.data.model.MaterialFamily
import com.example.data.model.MaterialFinish
import com.example.data.model.MaterialFinishCatalog
import com.example.data.model.MaterialRegion
import com.example.data.model.ModelCapability
import com.example.data.model.ModelCustomSpec

/**
 * Shared mapper converting Paket 12 [MaterialFinish] catalog entries into scoped
 * [MaterialOverride] maps consumed by [Farm3DMeshBuilder] across props, doors, and windows.
 */
object Farm3DMaterialOverrides {

    fun finishToOverride(
        finish: MaterialFinish,
        preserveAlpha: Boolean = finish.family != MaterialFamily.GLASS
    ): MaterialOverride = MaterialOverride(
        color = Rgba.fromHex(finish.hexColor, finish.alpha),
        matId = Farm3DMaterial.fromSurfaceKind(finish.surfaceKind),
        gloss = finish.gloss,
        preserveAlpha = preserveAlpha
    )

    private fun resolveAllowedFinish(
        capabilityId: String,
        region: MaterialRegion,
        spec: ModelCustomSpec
    ): MaterialFinish? {
        val rawId = spec.materials[region.id] ?: return null
        if (!MaterialFinishCatalog.isAllowedFinish(capabilityId, region, rawId)) return null
        return MaterialFinishCatalog.resolve(rawId)
    }

    /**
     * Source shader material IDs targeted by a given [region] on a decor model.
     * Deliberately excludes emissive/display/mirror/foliage/water materials so screens,
     * LEDs, bathroom mirrors, plants, and water remain authentic.
     */
    private fun sourceMaterialsForDecorRegion(
        capabilityId: String,
        region: MaterialRegion
    ): List<Float> = when (region) {
        MaterialRegion.WOOD -> listOf(Farm3DMaterial.WOOD, Farm3DMaterial.PAINTED_WOOD, Farm3DMaterial.BARK)
        MaterialRegion.FRAME -> when {
            capabilityId == "wall_art_landscape" -> listOf(Farm3DMaterial.METAL)
            capabilityId == "wall_art_botanical" -> listOf(Farm3DMaterial.WOOD)
            capabilityId == "bathroom_mirror" -> listOf(Farm3DMaterial.WOOD)
            capabilityId == "light_switch" -> listOf(Farm3DMaterial.PLASTIC)
            capabilityId == "curtain" -> listOf(Farm3DMaterial.WOOD)
            else -> listOf(Farm3DMaterial.WOOD, Farm3DMaterial.PAINTED_WOOD)
        }
        MaterialRegion.METAL -> listOf(Farm3DMaterial.METAL)
        MaterialRegion.PLASTIC -> listOf(Farm3DMaterial.PLASTIC)
        MaterialRegion.FABRIC -> listOf(Farm3DMaterial.FABRIC, Farm3DMaterial.VELVET)
        MaterialRegion.STONE -> listOf(Farm3DMaterial.STONE, Farm3DMaterial.FLAGSTONE, Farm3DMaterial.BRICK)
        MaterialRegion.CERAMIC -> listOf(Farm3DMaterial.CERAMIC)
        MaterialRegion.GLASS -> if (capabilityId == "bathroom_mirror") emptyList() else listOf(Farm3DMaterial.GLASS)
        MaterialRegion.SURFACE -> when {
            capabilityId == "hay_bale" -> emptyList()
            capabilityId.startsWith("wall_art_") -> listOf(Farm3DMaterial.PLASTER)
            else -> listOf(Farm3DMaterial.WOOD, Farm3DMaterial.PLASTER, Farm3DMaterial.PLASTIC)
        }
    }

    fun overridesForDecor(cap: ModelCapability, spec: ModelCustomSpec): Map<Float, MaterialOverride> {
        if (spec.materials.isEmpty()) return emptyMap()
        val result = HashMap<Float, MaterialOverride>(4)
        for (region in MaterialFinishCatalog.editableRegionsFor(cap)) {
            val finish = resolveAllowedFinish(cap.id, region, spec) ?: continue
            val ov = finishToOverride(finish)
            for (srcMat in sourceMaterialsForDecorRegion(cap.id, region)) {
                result[srcMat] = ov
            }
        }
        return result
    }

    fun overridesForDoor(spec: ModelCustomSpec): Map<Float, MaterialOverride> {
        if (spec.materials.isEmpty()) return emptyMap()
        val result = HashMap<Float, MaterialOverride>(2)
        resolveAllowedFinish("opening_door", MaterialRegion.WOOD, spec)?.let {
            result[Farm3DMaterial.WOOD] = finishToOverride(it)
        }
        resolveAllowedFinish("opening_door", MaterialRegion.METAL, spec)?.let {
            result[Farm3DMaterial.METAL] = finishToOverride(it)
        }
        return result
    }

    fun doorFrameOverride(spec: ModelCustomSpec): MaterialOverride? =
        resolveAllowedFinish("opening_door", MaterialRegion.FRAME, spec)?.let { finishToOverride(it) }

    fun overridesForWindowStatic(spec: ModelCustomSpec): Map<Float, MaterialOverride> {
        if (spec.materials.isEmpty()) return emptyMap()
        val result = HashMap<Float, MaterialOverride>(3)
        resolveAllowedFinish("opening_window", MaterialRegion.FRAME, spec)?.let {
            val ov = finishToOverride(it)
            result[Farm3DMaterial.WOOD] = ov
            result[Farm3DMaterial.PAINTED_WOOD] = ov
        }
        resolveAllowedFinish("opening_window", MaterialRegion.METAL, spec)?.let {
            result[Farm3DMaterial.METAL] = finishToOverride(it)
        }
        resolveAllowedFinish("opening_window", MaterialRegion.FABRIC, spec)?.let {
            result[Farm3DMaterial.FABRIC] = finishToOverride(it)
        }
        return result
    }

    fun overridesForWindowPanels(spec: ModelCustomSpec): Map<Float, MaterialOverride> {
        if (spec.materials.isEmpty()) return emptyMap()
        val result = HashMap<Float, MaterialOverride>(2)
        resolveAllowedFinish("opening_window", MaterialRegion.FRAME, spec)?.let {
            result[Farm3DMaterial.PAINTED_WOOD] = finishToOverride(it)
        }
        resolveAllowedFinish("opening_window", MaterialRegion.METAL, spec)?.let {
            result[Farm3DMaterial.METAL] = finishToOverride(it)
        }
        return result
    }

    fun windowGlassOverride(spec: ModelCustomSpec): MaterialOverride? =
        resolveAllowedFinish("opening_window", MaterialRegion.GLASS, spec)?.let {
            finishToOverride(it, preserveAlpha = false)
        }

    fun windowCurtainColor(spec: ModelCustomSpec, fallback: Rgba): Rgba =
        resolveAllowedFinish("opening_window", MaterialRegion.FABRIC, spec)
            ?.let { Rgba.fromHex(it.hexColor) }
            ?: fallback
}
