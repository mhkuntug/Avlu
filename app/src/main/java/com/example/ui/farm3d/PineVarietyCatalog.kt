package com.example.ui.farm3d

import com.example.data.model.FarmSeason
import com.example.data.model.ForestTreeDef
import kotlin.math.abs

/**
 * Curated size, proportion, and color-tone diversification built on the bundled CC0
 * conifer GLBs (`pine_tree_1.glb` = Kızılçam and `pine_tree_5.glb` = İnce Orman Çamı).
 *
 * Keeps zero duplicate asset paths in [Farm3DModelCatalog] while delivering a lush,
 * non-repetitive pine woodland in the Western Forest and distinct pine varieties in the shop.
 */
object PineVarietyCatalog {

    val FOREST_PINE_MODEL_IDS: List<String> = listOf("pine_tree_1", "pine_tree_5")

    data class ForestPineVisual(
        val modelId: String,
        val scaleXZ: Float,
        val scaleY: Float,
        val yawOffsetDeg: Float,
        val flipX: Boolean,
        val barkTint: Rgba,
        val foliageTint: Rgba,
        val shadowRadiusX: Float,
        val shadowRadiusZ: Float
    )

    data class CatalogPineVariant(
        val accessoryId: String,
        val label: String,
        val description: String,
        val price: Int,
        val baseModelId: String,
        val scaleXZ: Float,
        val scaleY: Float,
        val yawOffsetDeg: Float,
        val foliageTint: Rgba,
        val barkTint: Rgba,
        val widthMeters: Float,
        val heightMeters: Float,
        val depthMeters: Float,
        val iconColorHex: Long
    )

    private val foliagePalette: List<Rgba> = listOf(
        Rgba(0.98f, 1.03f, 0.90f, 1f), // 0: Klasik Kızılçam yeşili
        Rgba(0.84f, 0.95f, 0.87f, 1f), // 1: Koyu zümrüt karaçam
        Rgba(0.85f, 0.99f, 1.11f, 1f), // 2: Gümüşi mavi ladin
        Rgba(1.06f, 1.04f, 0.85f, 1f), // 3: Güneşli yayla çamı
        Rgba(0.88f, 0.93f, 0.82f, 1f), // 4: Yosunlu derin orman çamı
        Rgba(0.87f, 1.01f, 0.97f, 1f)  // 5: Serin sedir-çam tonu
    )

    private val barkPalette: List<Rgba> = listOf(
        Rgba(1.00f, 0.98f, 0.95f, 1f),
        Rgba(1.05f, 0.95f, 0.89f, 1f), // Sıcak kızılçam kabuğu
        Rgba(0.92f, 0.92f, 0.94f, 1f), // Koyu orman kabuğu
        Rgba(0.96f, 0.94f, 0.90f, 1f)
    )

    val catalogVariants: List<CatalogPineVariant> = listOf(
        CatalogPineVariant(
            accessoryId = "pine_tree_silver",
            label = "Mavi Ladin Çamı",
            description = "Gümüşi mavi-yeşil iğneli, uzun boylu asil 3D ladin",
            price = 34,
            baseModelId = "pine_tree_5",
            scaleXZ = 1.05f,
            scaleY = 1.08f,
            yawOffsetDeg = 24f,
            foliageTint = Rgba(0.84f, 0.99f, 1.12f, 1f),
            barkTint = Rgba(0.93f, 0.93f, 0.96f, 1f),
            widthMeters = 3.32f,
            heightMeters = 4.64f,
            depthMeters = 3.22f,
            iconColorHex = 0xFF4F7D82L
        ),
        CatalogPineVariant(
            accessoryId = "pine_tree_emerald",
            label = "Karaçam Ağacı",
            description = "Derin zümrüt yapraklı, gür gölgeli iri 3D orman çamı",
            price = 32,
            baseModelId = "pine_tree_1",
            scaleXZ = 1.09f,
            scaleY = 1.12f,
            yawOffsetDeg = -18f,
            foliageTint = Rgba(0.82f, 0.94f, 0.85f, 1f),
            barkTint = Rgba(0.94f, 0.91f, 0.88f, 1f),
            widthMeters = 2.88f,
            heightMeters = 4.37f,
            depthMeters = 2.64f,
            iconColorHex = 0xFF2D5D3CL
        ),
        CatalogPineVariant(
            accessoryId = "pine_tree_alpine",
            label = "Dağ Çamı",
            description = "Zeytin-yeşil iğneli, kompakt formlu yüksek yayla çamı",
            price = 28,
            baseModelId = "pine_tree_5",
            scaleXZ = 0.89f,
            scaleY = 0.85f,
            yawOffsetDeg = 42f,
            foliageTint = Rgba(1.04f, 1.02f, 0.84f, 1f),
            barkTint = Rgba(1.04f, 0.96f, 0.90f, 1f),
            widthMeters = 2.81f,
            heightMeters = 3.66f,
            depthMeters = 2.73f,
            iconColorHex = 0xFF5D7E42L
        ),
        CatalogPineVariant(
            accessoryId = "pine_tree_dwarf",
            label = "Bodur Fıstık Çamı",
            description = "Sıcak Akdeniz yeşiliyle alçak ve dolgun taçlı bodur çam",
            price = 24,
            baseModelId = "pine_tree_1",
            scaleXZ = 0.94f,
            scaleY = 0.78f,
            yawOffsetDeg = -36f,
            foliageTint = Rgba(1.06f, 1.05f, 0.88f, 1f),
            barkTint = Rgba(1.06f, 0.96f, 0.89f, 1f),
            widthMeters = 2.48f,
            heightMeters = 3.04f,
            depthMeters = 2.30f,
            iconColorHex = 0xFF5A8A4AL
        )
    )

    private val variantById: Map<String, CatalogPineVariant> =
        catalogVariants.associateBy { it.accessoryId }

    fun isPineAccessory(accessoryId: String): Boolean =
        accessoryId == "pine_tree_1" || accessoryId == "pine_tree_5" || accessoryId in variantById

    fun variantForAccessory(accessoryId: String): CatalogPineVariant? = variantById[accessoryId]

    fun resolveBaseModelId(accessoryId: String): String? =
        variantById[accessoryId]?.baseModelId ?: accessoryId.takeIf { it == "pine_tree_1" || it == "pine_tree_5" }

    fun allCatalogIds(): Set<String> = variantById.keys

    /**
     * Computes deterministic scale, silhouette, and needle/bark color tone for a pine in the
     * Western Forest so every tree feels organically grown rather than cloned.
     */
    fun forestPineVisual(tree: ForestTreeDef, season: FarmSeason): ForestPineVisual {
        val h0 = stableHash(tree.id)
        val numIdx = tree.id.removePrefix("ft_").toIntOrNull() ?: abs(h0)
        // Alternate intentionally across the two bundled pine species while jittering proportions
        val useSlenderPine = ((numIdx + (h0 ushr 2) % 2) % 2) == 1
        val modelId = if (useSlenderPine) "pine_tree_5" else "pine_tree_1"

        val uHeight = fracFromBits(h0, 0)
        val uWidth = fracFromBits(h0, 5)
        val uYaw = fracFromBits(h0, 10)
        val flipX = ((h0 ushr 3) and 1) == 1

        // Slight independent width & height variation so silhouettes vary naturally
        val baseMul = if (useSlenderPine) 0.96f else 1.00f
        val scaleY = tree.scale * baseMul * (0.91f + uHeight * 0.22f)   // 0.91x .. 1.13x
        val scaleXZ = tree.scale * baseMul * (0.87f + uWidth * 0.23f)   // 0.87x .. 1.10x
        val yawOffsetDeg = (uYaw - 0.5f) * 34f

        val baseFoliage = foliagePalette[abs(numIdx + (h0 ushr 4)) % foliagePalette.size]
        val foliageTint = applySeasonalNeedleTone(baseFoliage, season)
        val barkTint = barkPalette[abs(numIdx + (h0 ushr 7)) % barkPalette.size]

        val shadowBase = if (useSlenderPine) 1.38f else 1.22f
        return ForestPineVisual(
            modelId = modelId,
            scaleXZ = scaleXZ,
            scaleY = scaleY,
            yawOffsetDeg = yawOffsetDeg,
            flipX = flipX,
            barkTint = barkTint,
            foliageTint = foliageTint,
            shadowRadiusX = shadowBase * scaleXZ,
            shadowRadiusZ = shadowBase * scaleXZ * 0.96f
        )
    }

    /**
     * Subtle tone & seasonal needle shading for placed yard pine trees (`pine_tree_1`, `pine_tree_5`,
     * and the 4 diversified catalog variants).
     */
    fun placedPineFoliageTint(decorId: String, accessoryId: String, season: FarmSeason): Rgba? {
        if (!isPineAccessory(accessoryId)) return null
        val explicit = variantById[accessoryId]?.foliageTint
        val base = if (explicit != null) {
            explicit
        } else {
            val h = stableHash(decorId)
            val idx = abs(h) % foliagePalette.size
            foliagePalette[idx]
        }
        return applySeasonalNeedleTone(base, season)
    }

    fun placedPineBarkTint(accessoryId: String): Rgba? = variantById[accessoryId]?.barkTint

    fun applySeasonalNeedleTone(base: Rgba, season: FarmSeason): Rgba = when (season) {
        FarmSeason.AUTUMN -> Rgba.lerp(base, Rgba(0.95f, 0.88f, 0.68f, 1f), 0.16f)
        FarmSeason.WINTER -> Rgba.lerp(base, Rgba(0.84f, 0.96f, 1.12f, 1f), 0.22f)
        FarmSeason.SPRING -> Rgba.lerp(base, Rgba(0.96f, 1.04f, 0.94f, 1f), 0.10f)
        FarmSeason.SUMMER -> base
    }

    private fun stableHash(key: String): Int {
        var h = 0x811C9DC5.toInt()
        for (i in 0 until key.length) {
            h = h xor key[i].code
            h *= 0x01000193
        }
        return h
    }

    private fun fracFromBits(hash: Int, shift: Int): Float =
        ((hash ushr shift) and 0x1F) / 31f
}
