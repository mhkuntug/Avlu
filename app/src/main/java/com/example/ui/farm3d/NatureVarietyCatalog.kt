package com.example.ui.farm3d

import com.example.data.model.FarmSeason
import com.example.data.model.ForestTreeDef
import kotlin.math.abs

/**
 * Curated size, silhouette, seasonal palette, and color-tone diversification for all deciduous
 * trees, fruit trees, cypresses, and garden/forest bushes built on bundled CC0 GLBs.
 *
 * Mirrors [PineVarietyCatalog] with zero duplicate `assetPath` entries in [Farm3DModelCatalog]
 * while ensuring neither the Western Forest nor placed yard/shop trees and bushes fall back to
 * legacy procedural sphere clusters.
 */
object NatureVarietyCatalog {

    val FOREST_OAK_MODEL_IDS: List<String> = listOf(
        "common_tree_3",
        "common_tree_5",
        "maple_tree",
        "birch_tree",
        "twisted_tree_3"
    )

    val FOREST_BUSH_MODEL_IDS: List<String> = listOf(
        "bush_common",
        "bush_common_flowers",
        "flowering_bush",
        "leafy_bush",
        "fern_1"
    )

    data class ForestTreeVisual(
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

    data class ForestBushVisual(
        val id: String,
        val modelId: String,
        val wx: Float,
        val wz: Float,
        val scaleXZ: Float,
        val scaleY: Float,
        val yawDeg: Float,
        val flipX: Boolean,
        val foliageTint: Rgba,
        val accentTint: Rgba?,
        val shadowRadiusX: Float,
        val shadowRadiusZ: Float
    )

    data class CatalogNatureVariant(
        val accessoryId: String,
        val label: String,
        val description: String,
        val price: Int,
        val subCategory: String, // "trees" | "plants"
        val baseModelId: String,
        val scaleXZ: Float,
        val scaleY: Float,
        val yawOffsetDeg: Float,
        val foliageTint: Rgba,
        val barkTint: Rgba,
        val accentTint: Rgba? = null,
        val widthMeters: Float,
        val heightMeters: Float,
        val depthMeters: Float,
        val iconColorHex: Long,
        val isWalkable: Boolean = false
    )

    private val deciduousSummerFoliagePalette: List<Rgba> = listOf(
        Rgba(0.96f, 1.04f, 0.89f, 1f), // 0: Canlı meşe yeşili
        Rgba(0.85f, 0.98f, 0.84f, 1f), // 1: Derin orman zümrütü
        Rgba(1.06f, 1.06f, 0.82f, 1f), // 2: Güneşli zeytin-yeşil
        Rgba(0.90f, 1.02f, 0.93f, 1f), // 3: Serin çınar yeşili
        Rgba(1.04f, 0.98f, 0.84f, 1f), // 4: Sıcak bal-yeşil ton
        Rgba(0.88f, 0.95f, 0.82f, 1f)  // 5: Yosunlu kadife yeşil
    )

    private val mapleSummerFoliagePalette: List<Rgba> = listOf(
        Rgba(0.94f, 1.04f, 0.88f, 1f), // Canlı yaz akçaağaç yeşili
        Rgba(0.88f, 1.01f, 0.85f, 1f), // Derin akçaağaç yeşili
        Rgba(0.98f, 1.05f, 0.86f, 1f)  // Parlak bahar-yaz yeşili
    )

    private val deciduousAutumnFoliagePalette: List<Rgba> = listOf(
        Rgba(1.26f, 0.86f, 0.48f, 1f), // Altın kehribar
        Rgba(1.30f, 0.72f, 0.44f, 1f), // Kızıl-turuncu meşe
        Rgba(1.20f, 0.96f, 0.50f, 1f), // Parlak huş sarısı
        Rgba(1.16f, 0.64f, 0.48f, 1f)  // Bordo-bakır akçaağaç
    )

    private val deciduousBarkPalette: List<Rgba> = listOf(
        Rgba(1.00f, 0.98f, 0.95f, 1f),
        Rgba(1.04f, 0.95f, 0.88f, 1f),
        Rgba(0.92f, 0.90f, 0.89f, 1f),
        Rgba(0.97f, 0.94f, 0.90f, 1f)
    )

    private val bushFoliagePalette: List<Rgba> = listOf(
        Rgba(0.95f, 1.05f, 0.90f, 1f), // Gür orman çalısı
        Rgba(0.86f, 0.97f, 0.85f, 1f), // Koyu eğrelti yeşili
        Rgba(1.04f, 1.04f, 0.84f, 1f), // Güneşli çayır yeşili
        Rgba(0.88f, 1.01f, 0.95f, 1f)  // Serin yosun çalı
    )

    private val bushFlowerPalette: List<Rgba> = listOf(
        Rgba(1.18f, 1.14f, 1.12f, 1f), // Kır beyazı çiçek
        Rgba(1.18f, 0.82f, 0.94f, 1f), // Yabani gül pembesi
        Rgba(1.20f, 1.10f, 0.66f, 1f), // Düğünçiçeği sarısı
        Rgba(0.92f, 0.90f, 1.24f, 1f)  // Orman moru / çan çiçeği
    )

    /**
     * Curated diversified tree & bush shop variants built on bundled CC0 GLBs with unique
     * silhouettes, proportions, and leaf/flower tints.
     */
    val catalogVariants: List<CatalogNatureVariant> = listOf(
        CatalogNatureVariant(
            accessoryId = "oak_tree_ancient",
            label = "Anıt Meşe Ağacı",
            description = "Geniş gölgeli, kalın gövdeli ve derin zümrüt taçlı asırlık 3D meşe",
            price = 44,
            subCategory = "trees",
            baseModelId = "common_tree_5",
            scaleXZ = 1.18f,
            scaleY = 1.12f,
            yawOffsetDeg = 28f,
            foliageTint = Rgba(0.85f, 0.98f, 0.84f, 1f),
            barkTint = Rgba(0.92f, 0.89f, 0.86f, 1f),
            widthMeters = 2.60f,
            heightMeters = 4.70f,
            depthMeters = 2.98f,
            iconColorHex = 0xFF36693AL
        ),
        CatalogNatureVariant(
            accessoryId = "maple_tree_golden",
            label = "Altın Akçaağaç",
            description = "Kehribar ve altın sarısı yapraklarıyla ışıldayan zarif 3D akçaağaç",
            price = 36,
            subCategory = "trees",
            baseModelId = "maple_tree",
            scaleXZ = 0.96f,
            scaleY = 1.07f,
            yawOffsetDeg = -24f,
            foliageTint = Rgba(1.26f, 0.92f, 0.54f, 1f),
            barkTint = Rgba(1.03f, 0.96f, 0.90f, 1f),
            widthMeters = 3.42f,
            heightMeters = 4.07f,
            depthMeters = 2.69f,
            iconColorHex = 0xFFD28E36L
        ),
        CatalogNatureVariant(
            accessoryId = "birch_tree_silver",
            label = "Gümüş Yapraklı Huş",
            description = "Yüksek ince gövdeli ve açık zeytin-gümüş yapraklı 3D huş ağacı",
            price = 32,
            subCategory = "trees",
            baseModelId = "birch_tree",
            scaleXZ = 0.92f,
            scaleY = 1.14f,
            yawOffsetDeg = 40f,
            foliageTint = Rgba(0.94f, 1.06f, 0.96f, 1f),
            barkTint = Rgba(1.03f, 1.03f, 1.05f, 1f),
            widthMeters = 1.74f,
            heightMeters = 4.33f,
            depthMeters = 1.24f,
            iconColorHex = 0xFF8FB47DL
        ),
        CatalogNatureVariant(
            accessoryId = "bush_rose",
            label = "Gül Çalısı",
            description = "Koyu yeşil yapraklar arasında pembe-kırmızı güller açan 3D çalı",
            price = 18,
            subCategory = "plants",
            baseModelId = "bush_common_flowers",
            scaleXZ = 1.04f,
            scaleY = 0.96f,
            yawOffsetDeg = 18f,
            foliageTint = Rgba(0.86f, 0.98f, 0.84f, 1f),
            barkTint = Rgba(1f, 1f, 1f, 1f),
            accentTint = Rgba(1.25f, 0.62f, 0.76f, 1f),
            widthMeters = 1.31f,
            heightMeters = 1.00f,
            depthMeters = 1.34f,
            iconColorHex = 0xFFD45E79L
        ),
        CatalogNatureVariant(
            accessoryId = "bush_lavender",
            label = "Mor Çiçekli Çalı",
            description = "Adaçayı yapraklı ve mor kır çiçekleriyle süslü kokulu 3D çalı",
            price = 18,
            subCategory = "plants",
            baseModelId = "flowering_bush",
            scaleXZ = 1.08f,
            scaleY = 1.06f,
            yawOffsetDeg = -32f,
            foliageTint = Rgba(0.88f, 1.00f, 0.93f, 1f),
            barkTint = Rgba(1f, 1f, 1f, 1f),
            accentTint = Rgba(0.95f, 0.78f, 1.28f, 1f),
            widthMeters = 1.47f,
            heightMeters = 1.01f,
            depthMeters = 1.50f,
            iconColorHex = 0xFF8C6EC4L
        ),
        CatalogNatureVariant(
            accessoryId = "bush_boxwood",
            label = "Şimşir Çalısı",
            description = "Yol kenarları ve peyzaj sınırları için sıkı budanmış koyu 3D şimşir",
            price = 14,
            subCategory = "plants",
            baseModelId = "leafy_bush",
            scaleXZ = 0.88f,
            scaleY = 1.12f,
            yawOffsetDeg = 12f,
            foliageTint = Rgba(0.76f, 0.92f, 0.78f, 1f),
            barkTint = Rgba(1f, 1f, 1f, 1f),
            widthMeters = 1.43f,
            heightMeters = 1.18f,
            depthMeters = 0.55f,
            iconColorHex = 0xFF3A7344L
        )
    )

    private val variantById: Map<String, CatalogNatureVariant> =
        catalogVariants.associateBy { it.accessoryId }

    private val legacyTreeAndBushAccessories: Set<String> = setOf(
        "oak_tree", "cypress_tree", "tree_cherry", "tree_lemon", "tree_peach", "blossom_bush"
    )

    private val baseNatureTreeAndBushIds: Set<String> = setOf(
        "maple_tree", "birch_tree", "common_tree_3", "common_tree_5", "twisted_tree_3",
        "bush_common", "bush_common_flowers", "flowering_bush", "leafy_bush",
        "tree_apple", "apple_tree", "tree_orange"
    )

    fun allCatalogIds(): Set<String> = variantById.keys
    fun treeCatalogIds(): Set<String> = variantById.values.filter { it.subCategory == "trees" }.map { it.accessoryId }.toSet()
    fun plantCatalogIds(): Set<String> = variantById.values.filter { it.subCategory == "plants" }.map { it.accessoryId }.toSet()
    fun variantForAccessory(accessoryId: String): CatalogNatureVariant? = variantById[accessoryId]

    fun isDiversifiedNatureAccessory(accessoryId: String): Boolean =
        accessoryId in variantById || accessoryId in legacyTreeAndBushAccessories || accessoryId in baseNatureTreeAndBushIds

    fun isTreeAccessory(accessoryId: String): Boolean =
        accessoryId in setOf("oak_tree", "cypress_tree", "tree_cherry", "tree_lemon", "tree_peach", "tree_apple", "apple_tree", "tree_orange",
            "maple_tree", "birch_tree", "common_tree_3", "common_tree_5", "twisted_tree_3", "dead_tree", "dead_tree_1") ||
            variantById[accessoryId]?.subCategory == "trees"

    fun isEvergreenAccessory(accessoryId: String): Boolean =
        accessoryId.startsWith("pine_tree") ||
            accessoryId == "cypress_tree" ||
            accessoryId == "bush_boxwood" ||
            accessoryId == "fern_1"

    fun isFoliageBushOrTree(accessoryId: String): Boolean =
        isTreeAccessory(accessoryId) ||
            isDiversifiedNatureAccessory(accessoryId) ||
            accessoryId.startsWith("pine_tree") ||
            accessoryId == "fern_1"

    /**
     * Seasonal leaf density multiplier (`0f` = bare winter branches, `0.48f` = thinning autumn,
     * `0.68..0.78f` = regrowing spring canopy, `1f` = lush full summer canopy).
     * Evergreens (`pine_*`, `cypress_tree`, `bush_boxwood`) stay at `1.0f` year-round.
     */
    fun seasonalLeafDensity(accessoryId: String, season: FarmSeason): Float {
        if (isEvergreenAccessory(accessoryId)) return 1.0f
        if (!isFoliageBushOrTree(accessoryId)) return 1.0f
        return when (season) {
            FarmSeason.SUMMER -> 1.0f
            FarmSeason.SPRING -> if (accessoryId in setOf("tree_cherry", "tree_peach", "blossom_bush")) 0.78f else 0.68f
            FarmSeason.AUTUMN -> 0.48f
            FarmSeason.WINTER -> 0.0f
        }
    }

    /** Leaf density for forest undergrowth bushes & ferns (deciduous bushes shed in autumn/winter). */
    fun forestBushLeafDensity(modelId: String, season: FarmSeason): Float {
        if (modelId == "fern_1") return 1.0f
        return when (season) {
            FarmSeason.SUMMER -> 1.0f
            FarmSeason.SPRING -> 0.66f
            FarmSeason.AUTUMN -> 0.46f
            FarmSeason.WINTER -> 0.0f
        }
    }

    fun resolveBaseModelId(accessoryId: String): String? = when (accessoryId) {
        "oak_tree" -> "common_tree_5"
        "cypress_tree" -> "pine_tree_5"
        "blossom_bush" -> "bush_common_flowers"
        else -> variantById[accessoryId]?.baseModelId
    }

    /**
     * Resolves proportional/yaw transform for legacy procedural trees/bushes (`oak_tree`, `cypress_tree`,
     * fruit trees, `blossom_bush`) and diversified catalog variants.
     */
    fun visualTransformFor(
        accessoryId: String,
        treeStage: Int = 3,
        treeGrowth01: Float? = null
    ): InteriorCc0ModelSpecs.VisualReplacementTransform? {
        variantById[accessoryId]?.let { v ->
            return InteriorCc0ModelSpecs.VisualReplacementTransform(
                yawOffsetDeg = v.yawOffsetDeg,
                scaleX = v.scaleXZ,
                scaleY = v.scaleY,
                scaleZ = v.scaleXZ
            )
        }
        val growMul = when (accessoryId) {
            "oak_tree", "cypress_tree" -> {
                val g = treeGrowth01?.coerceIn(0f, 1f) ?: (treeStage.coerceIn(0, 3) / 3f)
                0.38f + g * 0.68f
            }
            else -> 1f
        }
        return when (accessoryId) {
            "oak_tree" -> InteriorCc0ModelSpecs.VisualReplacementTransform(
                yawOffsetDeg = 14f,
                scaleX = 1.04f * growMul,
                scaleY = 1.00f * growMul,
                scaleZ = 1.04f * growMul
            )
            "cypress_tree" -> InteriorCc0ModelSpecs.VisualReplacementTransform(
                yawOffsetDeg = 0f,
                scaleX = 0.44f * growMul,
                scaleY = 1.09f * growMul,
                scaleZ = 0.44f * growMul
            )
            "tree_cherry" -> InteriorCc0ModelSpecs.VisualReplacementTransform(
                yawOffsetDeg = 18f,
                scaleX = 1.03f,
                scaleY = 1.06f,
                scaleZ = 1.03f
            )
            "tree_lemon" -> InteriorCc0ModelSpecs.VisualReplacementTransform(
                yawOffsetDeg = -20f,
                scaleX = 0.94f,
                scaleY = 0.94f,
                scaleZ = 0.94f
            )
            "tree_peach" -> InteriorCc0ModelSpecs.VisualReplacementTransform(
                yawOffsetDeg = 32f,
                scaleX = 1.05f,
                scaleY = 0.99f,
                scaleZ = 1.05f
            )
            "blossom_bush" -> InteriorCc0ModelSpecs.VisualReplacementTransform(
                yawOffsetDeg = 8f,
                scaleX = 1.06f,
                scaleY = 1.02f,
                scaleZ = 1.06f
            )
            else -> null
        }
    }

    /**
     * Computes deterministic model selection, asymmetric height/width, yaw, flip, and seasonal
     * foliage/bark colors for every deciduous `"oak"` tree in [Farm3DWorld.FOREST_TREES].
     */
    fun forestOakVisual(tree: ForestTreeDef, season: FarmSeason): ForestTreeVisual {
        val h0 = stableHash(tree.id)
        val numIdx = tree.id.removePrefix("ft_").toIntOrNull() ?: abs(h0)
        // Spread all 11 forest deciduous trees across the 5 CC0 broadleaf species
        val modelId = FOREST_OAK_MODEL_IDS[abs(numIdx + (h0 ushr 2)) % FOREST_OAK_MODEL_IDS.size]

        val uHeight = fracFromBits(h0, 0)
        val uWidth = fracFromBits(h0, 5)
        val uYaw = fracFromBits(h0, 10)
        val flipX = ((h0 ushr 3) and 1) == 1

        val (baseScaleXZ, baseScaleY, shadowBase) = when (modelId) {
            "twisted_tree_3" -> Triple(0.92f, 0.94f, 1.48f)
            "maple_tree" -> Triple(0.98f, 1.02f, 1.56f)
            "birch_tree" -> Triple(1.04f, 1.08f, 1.08f)
            "common_tree_3" -> Triple(1.02f, 1.04f, 1.24f)
            else -> Triple(0.98f, 0.98f, 1.36f) // common_tree_5
        }
        val scaleY = tree.scale * baseScaleY * (0.90f + uHeight * 0.22f)
        val scaleXZ = tree.scale * baseScaleXZ * (0.88f + uWidth * 0.23f)
        val yawOffsetDeg = (uYaw - 0.5f) * 46f

        val foliageTint = when (season) {
            FarmSeason.AUTUMN -> deciduousAutumnFoliagePalette[abs(numIdx + (h0 ushr 4)) % deciduousAutumnFoliagePalette.size]
            FarmSeason.WINTER -> Rgba.lerp(
                deciduousSummerFoliagePalette[abs(numIdx) % deciduousSummerFoliagePalette.size],
                Rgba(0.78f, 0.86f, 0.94f, 1f),
                0.48f
            )
            FarmSeason.SPRING -> {
                val base = if (modelId == "maple_tree") {
                    mapleSummerFoliagePalette[abs(numIdx) % mapleSummerFoliagePalette.size]
                } else {
                    deciduousSummerFoliagePalette[abs(numIdx + (h0 ushr 4)) % deciduousSummerFoliagePalette.size]
                }
                Rgba.lerp(base, Rgba(1.04f, 1.12f, 0.88f, 1f), 0.28f)
            }
            FarmSeason.SUMMER -> {
                if (modelId == "maple_tree") {
                    mapleSummerFoliagePalette[abs(numIdx + (h0 ushr 4)) % mapleSummerFoliagePalette.size]
                } else {
                    deciduousSummerFoliagePalette[abs(numIdx + (h0 ushr 4)) % deciduousSummerFoliagePalette.size]
                }
            }
        }
        val barkTint = deciduousBarkPalette[abs(numIdx + (h0 ushr 7)) % deciduousBarkPalette.size]

        return ForestTreeVisual(
            modelId = modelId,
            scaleXZ = scaleXZ,
            scaleY = scaleY,
            yawOffsetDeg = yawOffsetDeg,
            flipX = flipX,
            barkTint = barkTint,
            foliageTint = foliageTint,
            shadowRadiusX = shadowBase * scaleXZ,
            shadowRadiusZ = shadowBase * scaleXZ * 0.94f
        )
    }

    /**
     * Generates deterministic GLB bush & fern undergrowth across the Western Forest, replacing the
     * 12 legacy procedural shrub clusters emitted in [Farm3DWorldModels.buildForestGrove].
     */
    fun forestUndergrowthBushes(season: FarmSeason): List<ForestBushVisual> {
        val out = ArrayList<ForestBushVisual>(12)
        for (i in 0 until 18) {
            if (i % 3 == 0) continue // Mossy rocks stay in staticWorldBatch
            val rx = -25.4f + hashDet(i, 701) * 10.2f
            val rz = -11.4f + hashDet(i, 719) * 22.8f
            if (rz in -1.1f..1.1f) continue // Keep forest trail clear

            val h0 = stableHash("forest_bush_$i")
            val modelId = FOREST_BUSH_MODEL_IDS[out.size % FOREST_BUSH_MODEL_IDS.size]
            val uW = hashDet(i, 743)
            val uH = fracFromBits(h0, 5)
            val uYaw = fracFromBits(h0, 10)
            val scaleBase = 0.78f + uW * 0.44f
            val scaleXZ = if (modelId == "fern_1") scaleBase * 0.92f else scaleBase
            val scaleY = (scaleBase * (0.88f + uH * 0.24f)).coerceIn(0.68f, 1.38f)

            val summerLeaf = bushFoliagePalette[abs(i + (h0 ushr 3)) % bushFoliagePalette.size]
            val foliageTint = applySeasonalDeciduousLeafTone(summerLeaf, season)
            val accentTint = when (modelId) {
                "bush_common_flowers", "flowering_bush" -> when (season) {
                    FarmSeason.WINTER -> Rgba(0.76f, 0.84f, 0.88f, 1f)
                    FarmSeason.AUTUMN -> Rgba(1.12f, 0.92f, 0.62f, 1f)
                    else -> bushFlowerPalette[abs(i + (h0 ushr 6)) % bushFlowerPalette.size]
                }
                else -> null
            }
            val shadowBase = if (modelId == "fern_1") 0.56f else 0.66f
            out.add(
                ForestBushVisual(
                    id = "forest_bush_$i",
                    modelId = modelId,
                    wx = rx,
                    wz = rz,
                    scaleXZ = scaleXZ,
                    scaleY = scaleY,
                    yawDeg = uYaw * 360f,
                    flipX = (i % 2 == 1),
                    foliageTint = foliageTint,
                    accentTint = accentTint,
                    shadowRadiusX = shadowBase * scaleXZ,
                    shadowRadiusZ = shadowBase * scaleXZ * 0.94f
                )
            )
        }
        return out
    }

    /**
     * Foliage tint for placed yard trees & bushes (`oak_tree`, `cypress_tree`, fruit trees,
     * `blossom_bush`, diversified shop variants, and base G4 trees/bushes).
     */
    fun placedFoliageTint(decorId: String, accessoryId: String, season: FarmSeason): Rgba? {
        variantById[accessoryId]?.let { v ->
            return when (accessoryId) {
                "bush_boxwood" -> applySeasonalConiferTone(v.foliageTint, season)
                "maple_tree_golden" -> when (season) {
                    FarmSeason.AUTUMN -> v.foliageTint // Altın-kehribar sadece sonbaharda
                    FarmSeason.WINTER -> Rgba(0.82f, 0.86f, 0.92f, 1f)
                    FarmSeason.SPRING -> Rgba(0.96f, 1.08f, 0.88f, 1f)
                    FarmSeason.SUMMER -> Rgba(0.92f, 1.03f, 0.86f, 1f)
                }
                else -> applySeasonalDeciduousLeafTone(v.foliageTint, season)
            }
        }
        val h = stableHash(decorId)
        val jitterIdx = abs(h)
        return when (accessoryId) {
            "oak_tree" -> applySeasonalDeciduousLeafTone(
                deciduousSummerFoliagePalette[jitterIdx % deciduousSummerFoliagePalette.size],
                season
            )
            "cypress_tree" -> applySeasonalConiferTone(Rgba(0.74f, 0.94f, 0.80f, 1f), season)
            "tree_cherry" -> when (season) {
                FarmSeason.SPRING -> Rgba(1.88f, 0.92f, 1.24f, 1f) // Baharda kiraz çiçeği pembesi
                FarmSeason.AUTUMN -> Rgba(1.26f, 0.86f, 0.52f, 1f)
                FarmSeason.WINTER -> Rgba(0.86f, 0.94f, 0.96f, 1f)
                FarmSeason.SUMMER -> Rgba(0.95f, 1.06f, 0.92f, 1f)
            }
            "tree_lemon" -> when (season) {
                FarmSeason.WINTER -> Rgba(0.88f, 1.02f, 0.86f, 1f)
                FarmSeason.AUTUMN -> Rgba(1.04f, 1.12f, 0.78f, 1f)
                else -> Rgba(0.96f, 1.16f, 0.84f, 1f)
            }
            "tree_peach" -> when (season) {
                FarmSeason.SPRING -> Rgba(1.52f, 0.96f, 1.10f, 1f) // İlkbahar şeftali çiçeği tonu
                FarmSeason.AUTUMN -> Rgba(1.22f, 0.92f, 0.58f, 1f)
                FarmSeason.WINTER -> Rgba(0.86f, 0.94f, 0.94f, 1f)
                FarmSeason.SUMMER -> Rgba(1.02f, 1.06f, 0.90f, 1f)
            }
            "tree_apple", "apple_tree", "tree_orange" -> when (season) {
                FarmSeason.AUTUMN -> Rgba(1.16f, 0.96f, 0.70f, 1f)
                FarmSeason.WINTER -> Rgba(0.88f, 0.96f, 0.98f, 1f)
                else -> deciduousSummerFoliagePalette[jitterIdx % 3]
            }
            "blossom_bush" -> applySeasonalDeciduousLeafTone(Rgba(0.94f, 1.06f, 0.92f, 1f), season)
            "maple_tree" -> when (season) {
                FarmSeason.AUTUMN -> Rgba(1.24f, 0.78f, 0.56f, 1f)
                FarmSeason.WINTER -> Rgba(0.82f, 0.86f, 0.92f, 1f)
                else -> mapleSummerFoliagePalette[jitterIdx % mapleSummerFoliagePalette.size]
            }
            "birch_tree", "common_tree_3", "common_tree_5", "twisted_tree_3" ->
                applySeasonalDeciduousLeafTone(
                    deciduousSummerFoliagePalette[jitterIdx % deciduousSummerFoliagePalette.size],
                    season
                )
            "bush_common", "bush_common_flowers", "flowering_bush", "leafy_bush" ->
                applySeasonalDeciduousLeafTone(
                    bushFoliagePalette[jitterIdx % bushFoliagePalette.size],
                    season
                )
            else -> null
        }
    }

    fun placedBarkTint(accessoryId: String): Rgba? = variantById[accessoryId]?.barkTint ?: when (accessoryId) {
        "tree_cherry" -> Rgba(0.92f, 0.84f, 0.80f, 1f)
        "cypress_tree" -> Rgba(0.92f, 0.88f, 0.86f, 1f)
        else -> null
    }

    /**
     * Separate flower/fruit material multiplier so cherry, lemon, peach, and blossom-bush variants
     * retain vibrant flowers/fruits distinct from their leaf canopy.
     */
    fun placedAccentTint(decorId: String, accessoryId: String, season: FarmSeason): Rgba? {
        variantById[accessoryId]?.accentTint?.let { explicit ->
            return if (season == FarmSeason.WINTER) Rgba.lerp(explicit, Rgba(0.82f, 0.88f, 0.92f, 1f), 0.35f) else explicit
        }
        return when (accessoryId) {
            "tree_cherry" -> Rgba(1.42f, 0.52f, 0.66f, 1f) // Parlak kiraz kırmızısı
            "tree_lemon" -> Rgba(1.18f, 1.80f, 0.28f, 1f)  // Parlak limon sarısı
            "tree_peach" -> Rgba(1.20f, 0.84f, 0.72f, 1f)  // Yumuşak şeftali tonu
            "blossom_bush" -> if (season == FarmSeason.WINTER) {
                Rgba(0.86f, 0.92f, 0.96f, 1f)
            } else {
                Rgba(1.20f, 1.15f, 1.14f, 1f) // Beyaz çiçekli dolgun çalı
            }
            "bush_common_flowers", "flowering_bush" -> {
                val h = stableHash(decorId)
                val base = bushFlowerPalette[abs(h) % bushFlowerPalette.size]
                if (season == FarmSeason.WINTER) Rgba(0.84f, 0.90f, 0.94f, 1f) else base
            }
            else -> null
        }
    }

    fun applySeasonalDeciduousLeafTone(base: Rgba, season: FarmSeason): Rgba = when (season) {
        FarmSeason.AUTUMN -> Rgba.lerp(base, Rgba(1.26f, 0.82f, 0.46f, 1f), 0.62f)
        FarmSeason.WINTER -> Rgba.lerp(base, Rgba(0.78f, 0.88f, 0.96f, 1f), 0.46f)
        FarmSeason.SPRING -> Rgba.lerp(base, Rgba(1.02f, 1.12f, 0.90f, 1f), 0.24f)
        FarmSeason.SUMMER -> base
    }

    private fun applySeasonalConiferTone(base: Rgba, season: FarmSeason): Rgba = when (season) {
        FarmSeason.AUTUMN -> Rgba.lerp(base, Rgba(0.95f, 0.88f, 0.68f, 1f), 0.14f)
        FarmSeason.WINTER -> Rgba.lerp(base, Rgba(0.82f, 0.95f, 1.10f, 1f), 0.24f)
        FarmSeason.SPRING -> Rgba.lerp(base, Rgba(0.96f, 1.05f, 0.92f, 1f), 0.10f)
        FarmSeason.SUMMER -> base
    }

    private fun hashDet(i: Int, seed: Int): Float {
        var h = (i * 374761393 + seed * 668265263)
        h = (h xor (h ushr 13)) * 1274126177
        return ((h xor (h ushr 16)) and 0xFFFF) / 65535f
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
