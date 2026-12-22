package com.example.data.model

import androidx.compose.ui.graphics.Color

enum class GraphicsQuality(val id: String, val label: String, val shortHint: String) {
    AUTO("auto", "Otomatik", "Cihaza göre en dengeli ayar"),
    LOW("low", "Düşük", "En yüksek pil ve akıcılık"),
    BALANCED("balanced", "Dengeli", "Net görsel ve kararlı FPS"),
    HIGH("high", "Yüksek", "Tüm gölge ve parçacık detayları");

    val particleScale: Float
        get() = when (this) {
            LOW -> 0.45f
            BALANCED -> 0.80f
            AUTO -> 0.90f
            HIGH -> 1.0f
        }

    companion object {
        fun byId(id: String?): GraphicsQuality = entries.firstOrNull { it.id == id } ?: AUTO
    }
}

enum class BuildCategory(val id: String, val label: String) {
    STRUCTURE("structure", "Duvar"),
    FLOOR("floor", "Zemin"),
    OPENINGS("openings", "Kapı/Pencere"),
    ROOF("roof", "Çatı"),
    MANAGE("manage", "Taşı/Sil")
}

enum class BuildToolMode(val id: String, val label: String) {
    NONE("none", "Kapalı"),
    WALL("wall", "Düz Duvar"),
    DOOR_WALL("door", "Kapılı Duvar"),
    WINDOW_WALL("window", "Pencereli Duvar"),
    FLOOR("floor", "Zemin Döşe"),
    ROOF("roof", "Çatı Ekle"),
    FLAT_ROOF("flat_roof", "Düz Dam"),
    REMOVE_ROOF("remove_roof", "Çatı Sil"),
    REMOVE_FLOOR("remove_floor", "Zemin Sil"),
    ADD_DOOR("add_door", "Kapı Ekle"),
    ADD_WINDOW("add_window", "Pencere Ekle"),
    EDIT_OPENING("edit_opening", "Düzenle"),
    MOVE_BUILDING("move_building", "Bina Taşı"),
    DEMOLISH("demolish", "Kaldır");

    val isWallTool: Boolean
        get() = this == WALL || this == DOOR_WALL || this == WINDOW_WALL

    val isOpeningTool: Boolean
        get() = this == ADD_DOOR || this == ADD_WINDOW || this == EDIT_OPENING
}

const val BASE_HOUSE_ROOF_ID = "base_house_roof"
const val REMOVED_FLOOR_STYLE = "ground"
const val BASE_WALLS_INIT_MARKER = "__base_v1__"
const val FOREST_LOG_KEY_PREFIX = "logs_"
const val WHEELBARROW_LOGS_KEY = "__wb_logs__"
private const val WB_X = "__wb_x__"
private const val WB_Z = "__wb_z__"
private const val WB_YAW = "__wb_yaw__"
private const val WB_SCALE = "__wb_scale__"

/** Signed coordinates retained even outside the fenced garden. */
fun wheelbarrowParkingData(cart: GardenDecor, logs: Int): Map<String, Long> = mapOf(
    WB_X to kotlin.math.round(cart.posX * 1000000).toLong(),
    WB_Z to kotlin.math.round(cart.posY * 1000000).toLong(),
    WB_YAW to kotlin.math.round(cart.rotationDeg * 1000).toLong(),
    WB_SCALE to kotlin.math.round(cart.scale * 1000).toLong(),
    WHEELBARROW_LOGS_KEY to logs.coerceIn(0, 8).toLong()
)

fun GardenDecor.withWheelbarrowParking(data: Map<String, Long>): GardenDecor {
    if (accessoryId != "wheelbarrow") return this
    val x = data[WB_X] ?: return this
    val z = data[WB_Z] ?: return this
    val yaw = data[WB_YAW] ?: return this
    return copy(posX = x / 1000000.0, posY = z / 1000000.0, rotationDeg = yaw / 1000.0, scale = data[WB_SCALE]?.let { it / 1000.0 } ?: scale, zone = "garden")
}


data class WallOpening(
    val kind: String, // "door" | "window"
    val offset: Float // 0.08f..0.92f along wall length
)

data class HouseWallSegment(
    val id: String,
    val x0: Float,
    val z0: Float,
    val x1: Float,
    val z1: Float,
    val opening: String = "none", // legacy mirror of first opening: "none", "door", "window"
    val colorId: String = "cream",
    val isExterior: Boolean = false,
    val openingOffset: Float = 0.5f,
    val openings: List<WallOpening> = emptyList()
) {
    val effectiveOpenings: List<WallOpening>
        get() = when {
            openings.isNotEmpty() -> openings
            opening == "door" || opening == "window" -> listOf(WallOpening(opening, openingOffset.coerceIn(0.08f, 0.92f)))
            else -> emptyList()
        }

    val hasDoor: Boolean get() = effectiveOpenings.any { it.kind == "door" }
    val hasWindow: Boolean get() = effectiveOpenings.any { it.kind == "window" }

    fun withOpenings(next: List<WallOpening>): HouseWallSegment {
        val sorted = next.map {
            WallOpening(
                kind = if (it.kind == "door") "door" else "window",
                offset = it.offset.coerceIn(0.08f, 0.92f)
            )
        }.sortedBy { it.offset }
        val first = sorted.firstOrNull()
        return copy(
            opening = first?.kind ?: "none",
            openingOffset = first?.offset ?: 0.5f,
            openings = sorted
        )
    }

    fun encode(): String {
        val list = effectiveOpenings
        val first = list.firstOrNull()
        val legOp = first?.kind ?: "none"
        val legOff = first?.offset ?: 0.5f
        val base = "$id|$x0|$z0|$x1|$z1|$legOp|$colorId|${if (isExterior) 1 else 0}|$legOff"
        if (list.size <= 1) return base
        val extra = list.joinToString(",") { "${it.kind}:${String.format(java.util.Locale.US, "%.3f", it.offset)}" }
        return "$base|$extra"
    }

    companion object {
        fun decode(raw: String): HouseWallSegment? {
            val parts = raw.split("|")
            if (parts.size < 6) return null
            val x0 = parts[1].toFloatOrNull() ?: return null
            val z0 = parts[2].toFloatOrNull() ?: return null
            val x1 = parts[3].toFloatOrNull() ?: return null
            val z1 = parts[4].toFloatOrNull() ?: return null
            val legOpening = parts[5].takeIf { it in listOf("none", "door", "window") } ?: "none"
            val legOffset = parts.getOrNull(8)?.toFloatOrNull()?.coerceIn(0.08f, 0.92f) ?: 0.5f
            val parsedOpenings = parts.getOrNull(9)
                ?.takeIf { it.isNotBlank() }
                ?.split(",")
                ?.mapNotNull { entry ->
                    val kv = entry.split(":")
                    val kind = kv.getOrNull(0)?.takeIf { it == "door" || it == "window" } ?: return@mapNotNull null
                    val off = kv.getOrNull(1)?.toFloatOrNull()?.coerceIn(0.08f, 0.92f) ?: return@mapNotNull null
                    WallOpening(kind, off)
                }
                ?.sortedBy { it.offset }
                .orEmpty()
            val finalOpenings = when {
                parsedOpenings.isNotEmpty() -> parsedOpenings
                legOpening != "none" -> listOf(WallOpening(legOpening, legOffset))
                else -> emptyList()
            }
            val first = finalOpenings.firstOrNull()
            return HouseWallSegment(
                id = parts[0],
                x0 = x0, z0 = z0, x1 = x1, z1 = z1,
                opening = first?.kind ?: "none",
                colorId = parts.getOrNull(6)?.ifBlank { "cream" } ?: "cream",
                isExterior = parts.getOrNull(7) == "1",
                openingOffset = first?.offset ?: 0.5f,
                openings = finalOpenings
            )
        }
    }
}

data class CustomRoofSpec(
    val id: String,
    val minX: Float,
    val maxX: Float,
    val minZ: Float,
    val maxZ: Float,
    val style: String = "gable_x", // "gable_x", "gable_z", "flat"
    val colorId: String = "brick"
) {
    fun encode(): String = "$id|$minX|$maxX|$minZ|$maxZ|$style|$colorId"

    companion object {
        fun decode(raw: String): CustomRoofSpec? {
            val p = raw.split("|")
            if (p.size < 5) return null
            val x0 = p[1].toFloatOrNull() ?: return null
            val x1 = p[2].toFloatOrNull() ?: return null
            val z0 = p[3].toFloatOrNull() ?: return null
            val z1 = p[4].toFloatOrNull() ?: return null
            return CustomRoofSpec(
                id = p[0],
                minX = minOf(x0, x1),
                maxX = maxOf(x0, x1),
                minZ = minOf(z0, z1),
                maxZ = maxOf(z0, z1),
                style = p.getOrNull(5)?.takeIf { it in listOf("gable_x", "gable_z", "flat", "none") } ?: "gable_x",
                colorId = p.getOrNull(6)?.ifBlank { "brick" } ?: "brick"
            )
        }
    }
}

data class HouseFloorOverride(
    val gx: Int,
    val gz: Int,
    val styleId: String
) {
    val cellX: Float get() = gx.toFloat()
    val cellZ: Float get() = gz.toFloat()
    fun key(): String = "${gx}_$gz"
}

data class ForestTreeDef(
    val id: String,
    val wx: Float,
    val wz: Float,
    val scale: Float = 1.0f,
    val species: String = "pine",
    val leanX: Float = 0f,
    val leanZ: Float = 0f,
    val yawDeg: Float = 0f
)

data class YardPileDef(
    val id: String,
    val wx: Float,
    val wz: Float,
    val radius: Float = 0.78f,
    val kind: String = "auto" // "snow", "leaf", or "auto" (seasonal)
)

data class ActiveCookingJob(
    val id: String,
    val recipeId: String,
    val label: String,
    val finishAtMs: Long,
    val servesOnTable: Boolean = false
) {
    fun encode(): String = "$id|$recipeId|$label|$finishAtMs|${if (servesOnTable) 1 else 0}"

    companion object {
        fun decode(raw: String): ActiveCookingJob? {
            val p = raw.split("|")
            if (p.size < 4) return null
            val finish = p[3].toLongOrNull() ?: return null
            return ActiveCookingJob(
                id = p[0],
                recipeId = p[1],
                label = p[2],
                finishAtMs = finish,
                servesOnTable = p.getOrNull(4) == "1"
            )
        }
    }
}

data class CoffeeTableTreat(
    val id: String,
    val kind: String, // "tea" or "popcorn"
    val servings: Int
) {
    fun encode(): String = "$id|$kind|$servings"

    companion object {
        fun decode(raw: String): CoffeeTableTreat? {
            val p = raw.split("|")
            if (p.size < 3) return null
            return CoffeeTableTreat(p[0], p[1], (p[2].toIntOrNull() ?: 1).coerceIn(0, 10))
        }
    }
}

enum class WardrobeSlot(val id: String, val label: String) {
    TOP("top", "Üst"),
    BOTTOM("bottom", "Alt"),
    HAT("hat", "Başlık"),
    SHOES("shoes", "Ayakkabı")
}

data class WardrobeItem(
    val id: String,
    val name: String,
    val slot: WardrobeSlot,
    val setTag: String, // "Gündelik", "İş", "Pijama", "Özel"
    val cost: Int,
    val primaryColor: Color,
    val accentColor: Color,
    val styleKey: String
) {
    val colorHex: Long
        get() = ((primaryColor.red * 255f).toLong().coerceIn(0, 255) shl 16) or
            ((primaryColor.green * 255f).toLong().coerceIn(0, 255) shl 8) or
            (primaryColor.blue * 255f).toLong().coerceIn(0, 255) or
            0xFF000000L
}

object WardrobeCatalog {
    val defaultUnlockedIds: Set<String> = setOf(
        // Gündelik set (free)
        "top_casual_sage", "bot_casual_jeans", "hat_none", "shoe_casual_sneaker",
        // Çiftlik iş seti (free)
        "top_work_plaid", "bot_work_overalls", "hat_work_straw", "shoe_work_boots",
        // Temel pijama seti (free)
        "top_pajama_cloud", "bot_pajama_cloud", "hat_pajama_cap", "shoe_pajama_slipper"
    )

    val items: List<WardrobeItem> = listOf(
        // --- TOPS ---
        WardrobeItem("top_casual_sage", "Adaçayı Kazak", WardrobeSlot.TOP, "Gündelik", 0, Color(0xFF7B9B7E), Color(0xFFEFE6D4), "sweater"),
        WardrobeItem("top_work_plaid", "Ekose Gömlek", WardrobeSlot.TOP, "İş", 0, Color(0xFFC2644F), Color(0xFFF3E2C5), "plaid"),
        WardrobeItem("top_pajama_cloud", "Bulut Pijama Üst", WardrobeSlot.TOP, "Pijama", 0, Color(0xFF9AB4D6), Color(0xFFF4F7FC), "pajama"),
        WardrobeItem("top_cozy_terracotta", "Kiremit Hırka", WardrobeSlot.TOP, "Özel", 35, Color(0xFFCF7657), Color(0xFFEDDDC2), "sweater"),
        WardrobeItem("top_lavender_blouse", "Lavanta Gömlek", WardrobeSlot.TOP, "Özel", 40, Color(0xFFA28BC4), Color(0xFFF8F1FF), "blouse"),
        WardrobeItem("top_pajama_mint", "Nane Yıldız Pijama", WardrobeSlot.TOP, "Pijama", 30, Color(0xFF83B8A8), Color(0xFFFFF4D2), "pajama"),

        // --- BOTTOMS ---
        WardrobeItem("bot_casual_jeans", "Rahat Kot", WardrobeSlot.BOTTOM, "Gündelik", 0, Color(0xFF4F6C8D), Color(0xFF3A4E66), "jeans"),
        WardrobeItem("bot_work_overalls", "Bahçe Tulumu", WardrobeSlot.BOTTOM, "İş", 0, Color(0xFF557D5D), Color(0xFFC5935A), "overalls"),
        WardrobeItem("bot_pajama_cloud", "Bulut Pijama Alt", WardrobeSlot.BOTTOM, "Pijama", 0, Color(0xFF8DA9CE), Color(0xFFF4F7FC), "pajama"),
        WardrobeItem("bot_corduroy_brown", "Kadife Pantolon", WardrobeSlot.BOTTOM, "Özel", 30, Color(0xFF7D5A44), Color(0xFFB58C63), "jeans"),
        WardrobeItem("bot_pajama_mint", "Nane Yıldız Alt", WardrobeSlot.BOTTOM, "Pijama", 25, Color(0xFF72A797), Color(0xFFFFF4D2), "pajama"),

        // --- HATS ---
        WardrobeItem("hat_none", "Şapkasız", WardrobeSlot.HAT, "Gündelik", 0, Color(0xFF8B6244), Color(0xFFCBA07A), "none"),
        WardrobeItem("hat_work_straw", "Hasır Şapka", WardrobeSlot.HAT, "İş", 0, Color(0xFFE2C47C), Color(0xFFC25B48), "straw"),
        WardrobeItem("hat_pajama_cap", "Uyku Beresi", WardrobeSlot.HAT, "Pijama", 0, Color(0xFF89A4C7), Color(0xFFF7F9FC), "nightcap"),
        WardrobeItem("hat_cowboy_brown", "Kovboy Şapkası", WardrobeSlot.HAT, "Özel", 45, Color(0xFF7B4E30), Color(0xFF3B2416), "cowboy"),
        WardrobeItem("hat_knit_beret", "Örgü Bere", WardrobeSlot.HAT, "Özel", 35, Color(0xFFD67378), Color(0xFFF5E6D3), "beanie"),

        // --- SHOES ---
        WardrobeItem("shoe_casual_sneaker", "Bez Ayakkabı", WardrobeSlot.SHOES, "Gündelik", 0, Color(0xFFEAE2D3), Color(0xFF708B75), "sneaker"),
        WardrobeItem("shoe_work_boots", "Çiftlik Çizmesi", WardrobeSlot.SHOES, "İş", 0, Color(0xFF6B4226), Color(0xFF3E2616), "boot"),
        WardrobeItem("shoe_pajama_slipper", "Peluş Terlik", WardrobeSlot.SHOES, "Pijama", 0, Color(0xFFB5C7DD), Color(0xFFF6F8FC), "slipper"),
        WardrobeItem("shoe_rain_yellow", "Sarı Yağmur Çizmesi", WardrobeSlot.SHOES, "Özel", 30, Color(0xFFE6BA43), Color(0xFF3A342E), "boot")
    )

    fun byId(id: String): WardrobeItem? = items.firstOrNull { it.id == id }
    fun itemsForSlot(slot: WardrobeSlot): List<WardrobeItem> = items.filter { it.slot == slot }
}

sealed interface AnchoredBubbleTarget {
    val worldX: Float
    val worldY: Float
    val worldZ: Float

    data class Pet(
        val pet: GardenPet,
        override val worldX: Float,
        override val worldY: Float,
        override val worldZ: Float
    ) : AnchoredBubbleTarget

    data class Decor(
        val decor: GardenDecor,
        override val worldX: Float,
        override val worldY: Float,
        override val worldZ: Float
    ) : AnchoredBubbleTarget

    data class ForestTree(
        val tree: ForestTreeDef,
        val isStump: Boolean,
        val regrowthMinLeft: Int,
        override val worldX: Float,
        override val worldY: Float,
        override val worldZ: Float
    ) : AnchoredBubbleTarget

    data class YardPile(
        val pile: YardPileDef,
        override val worldX: Float,
        override val worldY: Float,
        override val worldZ: Float
    ) : AnchoredBubbleTarget

    data class CornerBowl(
        val kind: String, // "feed" or "water"
        override val worldX: Float,
        override val worldY: Float,
        override val worldZ: Float
    ) : AnchoredBubbleTarget

    data class Woodshed(
        override val worldX: Float,
        override val worldY: Float,
        override val worldZ: Float
    ) : AnchoredBubbleTarget

    data class ForestLogPile(
        val tree: ForestTreeDef,
        val logCount: Int,
        override val worldX: Float,
        override val worldY: Float,
        override val worldZ: Float
    ) : AnchoredBubbleTarget
}

/** One signed-position/cargo value per player, using the existing room map schema. */
data class ParkedWaterBucket(val x: Float, val z: Float, val charges: Long) {
    fun encode(): Long {
        val px = kotlin.math.round((x.coerceIn(-30f,30f)+30f)*100f).toLong()
        val pz = kotlin.math.round((z.coerceIn(-15f,15f)+15f)*100f).toLong()
        return (px*10000L+pz)*16L+charges.coerceIn(1L,10L)
    }
    companion object {
        fun decode(value: Long?): ParkedWaterBucket? {
            val v = value ?: return null
            val c = v%16L
            val coords = v/16L
            val px = coords/10000L; val pz = coords%10000L
            if (c !in 1L..10L || px !in 0L..6000L || pz !in 0L..3000L) return null
            return ParkedWaterBucket(px/100f-30f,pz/100f-15f,c)
        }
    }
}
const val PARKED_BUCKET_PREFIX = "__bucket__"
fun parkedBucketKey(uid: String): String = PARKED_BUCKET_PREFIX + uid.encodeToByteArray().joinToString("") { "%02x".format(it.toInt() and 255) }
