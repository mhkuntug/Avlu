package com.example.data.model

/**
 * Pure Kotlin material & finish catalog for Paket 12.
 * Decoupled from Android/GL so JVM unit tests verify palette integrity, cross-family switching
 * policies, legacy ID compatibility, and Firestore length safety directly.
 */
enum class MaterialFamily(val id: String, val label: String) {
    WOOD("wood", "Ahşap"),
    METAL("metal", "Metal"),
    PLASTIC("plastic", "Plastik"),
    FABRIC("fabric", "Kumaş"),
    STONE("stone", "Taş"),
    CERAMIC("ceramic", "Seramik"),
    GLASS("glass", "Cam")
}

/**
 * Procedural shader surface profiles mapped to Farm3DMaterial IDs inside the renderer layer.
 */
enum class MaterialSurfaceKind {
    WOOD_NATURAL,
    WOOD_CATHEDRAL,
    WOOD_PINE,
    PAINTED_WOOD,
    METAL_MATTE,
    METAL_BRUSHED,
    METAL_POLISHED,
    PLASTIC_MATTE,
    PLASTIC_SATIN,
    PLASTIC_GLOSS,
    FABRIC_WOVEN,
    FABRIC_VELVET,
    STONE_MARBLE,
    STONE_ASHLAR,
    CERAMIC_GLAZED,
    GLASS_CLEAR,
    GLASS_FROSTED,
    GLASS_TINTED
}

/**
 * Rich ready-made finish swatch. Compact [id] values keep encoded [ModelCustomSpec] strings
 * well below Firestore's 240-character limit even when several regions are customized together.
 */
data class MaterialFinish(
    val id: String,
    val family: MaterialFamily,
    val label: String,
    val hexColor: Long,
    val gloss: Float,
    val surfaceKind: MaterialSurfaceKind,
    val alpha: Float = 1f,
    val accentHex: Long? = null
)

object MaterialFinishCatalog {

    val allFinishes: List<MaterialFinish> = listOf(
        // --- WOOD (10) ---
        MaterialFinish("w_birch", MaterialFamily.WOOD, "Açık Huş", 0xE2CCA7, 0.14f, MaterialSurfaceKind.WOOD_PINE, accentHex = 0xCBB187),
        MaterialFinish("w_pine", MaterialFamily.WOOD, "Çam", 0xCFA16B, 0.12f, MaterialSurfaceKind.WOOD_PINE, accentHex = 0xA87A45),
        MaterialFinish("w_oak", MaterialFamily.WOOD, "Doğal Meşe", 0xB28252, 0.18f, MaterialSurfaceKind.WOOD_NATURAL, accentHex = 0x8A5F37),
        MaterialFinish("w_honey", MaterialFamily.WOOD, "Bal Meşe", 0xC68C48, 0.24f, MaterialSurfaceKind.WOOD_CATHEDRAL, accentHex = 0x99652A),
        MaterialFinish("w_ash", MaterialFamily.WOOD, "Dişbudak", 0xBCA98E, 0.16f, MaterialSurfaceKind.WOOD_PINE, accentHex = 0x927F65),
        MaterialFinish("w_walnut", MaterialFamily.WOOD, "Ceviz", 0x6F4A31, 0.22f, MaterialSurfaceKind.WOOD_CATHEDRAL, accentHex = 0x4A2F1D),
        MaterialFinish("w_mahog", MaterialFamily.WOOD, "Maun", 0x6E352A, 0.28f, MaterialSurfaceKind.WOOD_CATHEDRAL, accentHex = 0x471F17),
        MaterialFinish("w_white", MaterialFamily.WOOD, "Beyaz Ahşap", 0xEAE4D8, 0.24f, MaterialSurfaceKind.PAINTED_WOOD, accentHex = 0xCBC2B1),
        MaterialFinish("w_espr", MaterialFamily.WOOD, "Espresso", 0x443025, 0.20f, MaterialSurfaceKind.WOOD_NATURAL, accentHex = 0x2B1E17),
        MaterialFinish("w_ebony", MaterialFamily.WOOD, "Abanoz", 0x2F2927, 0.26f, MaterialSurfaceKind.WOOD_CATHEDRAL, accentHex = 0x1D1918),

        // --- METAL (9) ---
        MaterialFinish("m_iron", MaterialFamily.METAL, "Mat Demir", 0x35393E, 0.28f, MaterialSurfaceKind.METAL_MATTE, accentHex = 0x525860),
        MaterialFinish("m_steel", MaterialFamily.METAL, "Fırç. Çelik", 0x9AA4AD, 0.68f, MaterialSurfaceKind.METAL_BRUSHED, accentHex = 0xCFD7DE),
        MaterialFinish("m_chrome", MaterialFamily.METAL, "Krom", 0xD2DBE2, 0.94f, MaterialSurfaceKind.METAL_POLISHED, accentHex = 0xF5FAFE),
        MaterialFinish("m_brass", MaterialFamily.METAL, "Saten Pirinç", 0xC9A24B, 0.80f, MaterialSurfaceKind.METAL_POLISHED, accentHex = 0xF0D285),
        MaterialFinish("m_bronze", MaterialFamily.METAL, "Esk. Bronz", 0x7A5C3D, 0.56f, MaterialSurfaceKind.METAL_BRUSHED, accentHex = 0xA8845E),
        MaterialFinish("m_copper", MaterialFamily.METAL, "Bakır", 0xBD6E4C, 0.84f, MaterialSurfaceKind.METAL_POLISHED, accentHex = 0xE6A182),
        MaterialFinish("m_gold", MaterialFamily.METAL, "Şampanya", 0xDFC47B, 0.88f, MaterialSurfaceKind.METAL_POLISHED, accentHex = 0xF8E8B7),
        MaterialFinish("m_sage", MaterialFamily.METAL, "Toz Adaçayı", 0x6F8773, 0.36f, MaterialSurfaceKind.METAL_MATTE, accentHex = 0x95AD99),
        MaterialFinish("m_terra", MaterialFamily.METAL, "Toz Terakota", 0xA85E47, 0.34f, MaterialSurfaceKind.METAL_MATTE, accentHex = 0xCE8770),

        // --- PLASTIC (10) ---
        MaterialFinish("p_white", MaterialFamily.PLASTIC, "Mat Beyaz", 0xF1F2F0, 0.18f, MaterialSurfaceKind.PLASTIC_MATTE, accentHex = 0xDADCD9),
        MaterialFinish("p_cream", MaterialFamily.PLASTIC, "Saten Krem", 0xEFE6D5, 0.42f, MaterialSurfaceKind.PLASTIC_SATIN, accentHex = 0xFFF9EE),
        MaterialFinish("p_sage", MaterialFamily.PLASTIC, "Adaçayı", 0x8EAE95, 0.45f, MaterialSurfaceKind.PLASTIC_SATIN, accentHex = 0xB8D4BE),
        MaterialFinish("p_sky", MaterialFamily.PLASTIC, "Gök Mavisi", 0x82B2D4, 0.62f, MaterialSurfaceKind.PLASTIC_GLOSS, accentHex = 0xB8DAEF),
        MaterialFinish("p_terra", MaterialFamily.PLASTIC, "Terakota", 0xC96F53, 0.38f, MaterialSurfaceKind.PLASTIC_MATTE, accentHex = 0xE6977E),
        MaterialFinish("p_must", MaterialFamily.PLASTIC, "Hardal", 0xD8AB4E, 0.58f, MaterialSurfaceKind.PLASTIC_SATIN, accentHex = 0xF2CE7C),
        MaterialFinish("p_blush", MaterialFamily.PLASTIC, "Pudra", 0xDFACB1, 0.60f, MaterialSurfaceKind.PLASTIC_GLOSS, accentHex = 0xF5D2D6),
        MaterialFinish("p_coral", MaterialFamily.PLASTIC, "Mercan", 0xE07A68, 0.66f, MaterialSurfaceKind.PLASTIC_GLOSS, accentHex = 0xF7AAA0),
        MaterialFinish("p_slate", MaterialFamily.PLASTIC, "Arduvaz", 0x5E6C7A, 0.40f, MaterialSurfaceKind.PLASTIC_SATIN, accentHex = 0x8493A1),
        MaterialFinish("p_charc", MaterialFamily.PLASTIC, "Antrasit", 0x3B4046, 0.28f, MaterialSurfaceKind.PLASTIC_MATTE, accentHex = 0x596069),

        // --- FABRIC (11) ---
        MaterialFinish("f_linen", MaterialFamily.FABRIC, "Keten", 0xDDD0BC, 0.04f, MaterialSurfaceKind.FABRIC_WOVEN, accentHex = 0xC2B29A),
        MaterialFinish("f_cream", MaterialFamily.FABRIC, "Krem", 0xEFE7D8, 0.04f, MaterialSurfaceKind.FABRIC_WOVEN, accentHex = 0xD6CBB8),
        MaterialFinish("f_sage", MaterialFamily.FABRIC, "Adaçayı", 0x8FA98D, 0.05f, MaterialSurfaceKind.FABRIC_WOVEN, accentHex = 0x70896E),
        MaterialFinish("f_terra", MaterialFamily.FABRIC, "Terakota", 0xC67456, 0.05f, MaterialSurfaceKind.FABRIC_WOVEN, accentHex = 0x9C5338),
        MaterialFinish("f_navy", MaterialFamily.FABRIC, "Lacivert", 0x455C78, 0.06f, MaterialSurfaceKind.FABRIC_WOVEN, accentHex = 0x2F4158),
        MaterialFinish("f_blush", MaterialFamily.FABRIC, "Pudra", 0xDFB1B4, 0.05f, MaterialSurfaceKind.FABRIC_WOVEN, accentHex = 0xC18E92),
        MaterialFinish("f_must", MaterialFamily.FABRIC, "Hardal", 0xD5AC56, 0.05f, MaterialSurfaceKind.FABRIC_WOVEN, accentHex = 0xB08734),
        MaterialFinish("f_charc", MaterialFamily.FABRIC, "Antrasit", 0x52565C, 0.05f, MaterialSurfaceKind.FABRIC_WOVEN, accentHex = 0x3A3D42),
        MaterialFinish("f_vel_em", MaterialFamily.FABRIC, "Kadife Zümrüt", 0x2F6B57, 0.22f, MaterialSurfaceKind.FABRIC_VELVET, accentHex = 0x539A80),
        MaterialFinish("f_vel_bg", MaterialFamily.FABRIC, "Kadife Bordo", 0x7A3242, 0.22f, MaterialSurfaceKind.FABRIC_VELVET, accentHex = 0xAD5266),
        MaterialFinish("f_vel_sl", MaterialFamily.FABRIC, "Kadife Mavi", 0x3F5C7C, 0.22f, MaterialSurfaceKind.FABRIC_VELVET, accentHex = 0x6A8BB0),

        // --- STONE (6) ---
        MaterialFinish("s_marble", MaterialFamily.STONE, "Beyaz Mermer", 0xEAE8E3, 0.54f, MaterialSurfaceKind.STONE_MARBLE, accentHex = 0xB7B4AD),
        MaterialFinish("s_trav", MaterialFamily.STONE, "Traverten", 0xD8C9B2, 0.26f, MaterialSurfaceKind.STONE_MARBLE, accentHex = 0xAF9E84),
        MaterialFinish("s_sand", MaterialFamily.STONE, "Kumtaşı", 0xC4AD8E, 0.14f, MaterialSurfaceKind.STONE_ASHLAR, accentHex = 0x9C866A),
        MaterialFinish("s_slate", MaterialFamily.STONE, "Arduvaz", 0x5A626B, 0.20f, MaterialSurfaceKind.STONE_ASHLAR, accentHex = 0x3E454C),
        MaterialFinish("s_gran", MaterialFamily.STONE, "Granit", 0x474A4E, 0.44f, MaterialSurfaceKind.STONE_MARBLE, accentHex = 0x797D82),
        MaterialFinish("s_terra", MaterialFamily.STONE, "Terakota Taş", 0xB56D52, 0.18f, MaterialSurfaceKind.STONE_ASHLAR, accentHex = 0x8D4E37),

        // --- CERAMIC (6) ---
        MaterialFinish("c_porc", MaterialFamily.CERAMIC, "Porselen", 0xF7F5F0, 0.80f, MaterialSurfaceKind.CERAMIC_GLAZED, accentHex = 0xFFFFFF),
        MaterialFinish("c_cream", MaterialFamily.CERAMIC, "Krem Sır", 0xEDE2CD, 0.76f, MaterialSurfaceKind.CERAMIC_GLAZED, accentHex = 0xFFF7E8),
        MaterialFinish("c_sage", MaterialFamily.CERAMIC, "Adaçayı Sır", 0x8DA894, 0.78f, MaterialSurfaceKind.CERAMIC_GLAZED, accentHex = 0xBDD6C3),
        MaterialFinish("c_cobalt", MaterialFamily.CERAMIC, "Kobalt", 0x385E94, 0.82f, MaterialSurfaceKind.CERAMIC_GLAZED, accentHex = 0x678EC4),
        MaterialFinish("c_terra", MaterialFamily.CERAMIC, "Terakota", 0xC46E4E, 0.42f, MaterialSurfaceKind.CERAMIC_GLAZED, accentHex = 0xE19679),
        MaterialFinish("c_black", MaterialFamily.CERAMIC, "Mat Siyah", 0x33363A, 0.34f, MaterialSurfaceKind.CERAMIC_GLAZED, accentHex = 0x565A60),

        // --- GLASS (5) ---
        MaterialFinish("g_clear", MaterialFamily.GLASS, "Şeffaf", 0xC2E6F9, 0.90f, MaterialSurfaceKind.GLASS_CLEAR, alpha = 0.24f, accentHex = 0xEFF9FF),
        MaterialFinish("g_frost", MaterialFamily.GLASS, "Buzlu", 0xDCE8EE, 0.48f, MaterialSurfaceKind.GLASS_FROSTED, alpha = 0.56f, accentHex = 0xF5FAFC),
        MaterialFinish("g_amber", MaterialFamily.GLASS, "Kehribar", 0xE5B574, 0.86f, MaterialSurfaceKind.GLASS_TINTED, alpha = 0.38f, accentHex = 0xFBE0B4),
        MaterialFinish("g_smoke", MaterialFamily.GLASS, "Füme", 0x5C6872, 0.88f, MaterialSurfaceKind.GLASS_TINTED, alpha = 0.46f, accentHex = 0x8A98A4),
        MaterialFinish("g_sea", MaterialFamily.GLASS, "Deniz Yeşili", 0x85C7BE, 0.86f, MaterialSurfaceKind.GLASS_TINTED, alpha = 0.36f, accentHex = 0xBDEBE5)
    )

    private val byId: Map<String, MaterialFinish> = allFinishes.associateBy { it.id }

    private val byFamily: Map<MaterialFamily, List<MaterialFinish>> =
        allFinishes.groupBy { it.family }

    /** Preserves legacy curtain material tokens written by earlier app versions. */
    private val legacyAliases: Map<String, String> = mapOf(
        "sage" to "f_sage",
        "terracotta" to "f_terra",
        "navy" to "f_navy",
        "blush" to "f_blush",
        "mustard" to "f_must",
        "charcoal" to "f_charc"
    )

    private val structuralFamilies = listOf(MaterialFamily.WOOD, MaterialFamily.METAL, MaterialFamily.PLASTIC)

    fun canonicalId(rawId: String?): String? {
        if (rawId.isNullOrBlank()) return null
        if (rawId in byId) return rawId
        return legacyAliases[rawId]
    }

    fun resolve(rawId: String?): MaterialFinish? = canonicalId(rawId)?.let { byId[it] }

    fun finishesInFamily(family: MaterialFamily): List<MaterialFinish> = byFamily[family].orEmpty()

    /**
     * Defines which material families a region on a specific model may switch across.
     * Structural regions allow Wood / Metal / Plastic switching; physically sensitive surfaces
     * (fabric, glass, ceramic, stone, reflective mirror glass) retain their natural identity.
     */
    fun allowedFamiliesFor(capabilityId: String, region: MaterialRegion): List<MaterialFamily> = when (region) {
        MaterialRegion.FABRIC -> listOf(MaterialFamily.FABRIC)
        MaterialRegion.GLASS -> if (capabilityId == "bathroom_mirror") emptyList() else listOf(MaterialFamily.GLASS)
        MaterialRegion.CERAMIC -> listOf(MaterialFamily.CERAMIC)
        MaterialRegion.STONE -> listOf(MaterialFamily.STONE)
        MaterialRegion.WOOD,
        MaterialRegion.FRAME,
        MaterialRegion.METAL,
        MaterialRegion.PLASTIC -> structuralFamilies
        MaterialRegion.SURFACE -> when {
            capabilityId == "hay_bale" -> emptyList()
            capabilityId.startsWith("wall_art_") -> listOf(MaterialFamily.FABRIC, MaterialFamily.PLASTIC, MaterialFamily.WOOD)
            else -> structuralFamilies
        }
    }

    /** Returns the subset of [cap.materialRegions] that offer at least one selectable family. */
    fun editableRegionsFor(cap: ModelCapability): List<MaterialRegion> =
        cap.materialRegions.filter { allowedFamiliesFor(cap.id, it).isNotEmpty() }

    /** Validates whether a finish token (including legacy aliases) is permitted for the given capability and region. */
    fun isAllowedFinish(capabilityId: String, region: MaterialRegion, rawFinishId: String): Boolean {
        val finish = resolve(rawFinishId) ?: return false
        return finish.family in allowedFamiliesFor(capabilityId, region)
    }

    /** Returns the default active family tab when a user opens a region without an existing override. */
    fun defaultFamilyFor(capabilityId: String, region: MaterialRegion): MaterialFamily? {
        val allowed = allowedFamiliesFor(capabilityId, region)
        if (allowed.isEmpty()) return null
        val preferred = when (region) {
            MaterialRegion.WOOD -> MaterialFamily.WOOD
            MaterialRegion.METAL -> MaterialFamily.METAL
            MaterialRegion.PLASTIC -> MaterialFamily.PLASTIC
            MaterialRegion.FABRIC -> MaterialFamily.FABRIC
            MaterialRegion.STONE -> MaterialFamily.STONE
            MaterialRegion.CERAMIC -> MaterialFamily.CERAMIC
            MaterialRegion.GLASS -> MaterialFamily.GLASS
            MaterialRegion.FRAME -> when {
                capabilityId == "retro_fridge" || capabilityId == "wall_art_landscape" -> MaterialFamily.METAL
                capabilityId == "light_switch" -> MaterialFamily.PLASTIC
                else -> MaterialFamily.WOOD
            }
            MaterialRegion.SURFACE -> if (capabilityId.startsWith("wall_art_")) MaterialFamily.FABRIC else MaterialFamily.WOOD
        }
        return if (preferred in allowed) preferred else allowed.first()
    }
}
