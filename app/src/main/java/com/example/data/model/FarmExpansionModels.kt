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
    STAIRS("stairs", "Merdiven"),
    OPENINGS("openings", "Kapı/Pencere"),
    ROOF("roof", "Çatı"),
    BUILDING("building", "Bina")
}

enum class BuildToolMode(val id: String, val label: String) {
    NONE("none", "Kapalı"),
    WALL("wall", "Düz Duvar"),
    DOOR_WALL("door", "Kapılı Duvar"),
    WINDOW_WALL("window", "Pencereli Duvar"),
    FENCE_WOOD("fence_wood", "Ahşap Çit"),
    FENCE_WHITE("fence_white", "Beyaz Çit"),
    FENCE_IRON("fence_iron", "Ferforje Çit"),
    FENCE_GATE("fence_gate", "Çit Kapısı"),
    GARDEN_WALL("garden_wall", "Bahçe Duvarı"),
    HEDGE_FENCE("hedge_fence", "Çalı Çit"),
    HEDGE_FLOWER("hedge_flower", "Çiçekli Çit"),
    FLOOR("floor", "Zemin Döşe"),
    SECOND_FLOOR("second_floor", "2. Kat Zemini"),
    STAIRS("stairs", "Merdiven"),
    ROOF("roof", "Çatı Ekle"),
    HIP_ROOF("hip_roof", "Kırma Çatı"),
    FLAT_ROOF("flat_roof", "Düz Dam"),
    REMOVE_ROOF("remove_roof", "Çatı Sil"),
    REMOVE_FLOOR("remove_floor", "Zemin Sil"),
    ADD_DOOR("add_door", "Kapı Ekle"),
    ADD_WINDOW("add_window", "Pencere Ekle"),
    EDIT_OPENING("edit_opening", "Düzenle"),
    PAINT_WALL("paint_wall", "Boya / Döşeme"),
    SELECT_ROOM("select_room", "Oda Seç"),
    SELECT_BUILDING("select_building", "Bina Seç"),
    MOVE_BUILDING("move_building", "Bina Taşı"),
    DEMOLISH("demolish", "Kaldır");

    val barrierStyleId: String
        get() = when (this) {
            FENCE_WOOD -> "fence_wood"
            FENCE_WHITE -> "fence_white"
            FENCE_IRON -> "fence_iron"
            FENCE_GATE -> "fence_gate"
            GARDEN_WALL -> "garden_wall"
            HEDGE_FENCE -> "hedge_fence"
            HEDGE_FLOWER -> "hedge_flower"
            else -> "wall"
        }

    val isWallTool: Boolean
        get() = this == WALL || this == DOOR_WALL || this == WINDOW_WALL || isOutdoorBarrierTool

    val isOutdoorBarrierTool: Boolean
        get() = this == FENCE_WOOD || this == FENCE_WHITE || this == FENCE_IRON ||
            this == FENCE_GATE || this == GARDEN_WALL || this == HEDGE_FENCE || this == HEDGE_FLOWER

    val isOpeningTool: Boolean
        get() = this == ADD_DOOR || this == ADD_WINDOW || this == EDIT_OPENING

    val isBuildingTool: Boolean
        get() = this == SELECT_ROOM || this == SELECT_BUILDING || this == MOVE_BUILDING || this == DEMOLISH
}

const val DEFAULT_COOKING_DURATION_SEC = 60L
const val WALL_FINISH_WOOD_PANEL = "wood_panel"
const val PAINT_COST_PER_WALL = 4L
const val SECOND_FLOOR_SLAB_COST = 60L
const val MAX_HOUSE_FLOORS = 5
const val FLOOR_2_KEY_PREFIX = "f2_"

fun floorKeyPrefix(floor: Int): String {
    val safe = floor.coerceIn(1, MAX_HOUSE_FLOORS)
    return if (safe >= 2) "f${safe}_" else ""
}

fun floorTileKey(gx: Int, gz: Int, floor: Int = 1): String =
    "${floorKeyPrefix(floor)}${gx}_${gz}"

data class ParsedFloorTileKey(val gx: Int, val gz: Int, val floor: Int)

fun parseFloorTileKey(rawKey: String): ParsedFloorTileKey? {
    val match = Regex("^f([2-5])_(-?\\d+)[_,](-?\\d+)$").matchEntire(rawKey)
    if (match != null) {
        val fl = match.groupValues[1].toIntOrNull() ?: return null
        val gx = match.groupValues[2].toIntOrNull() ?: return null
        val gz = match.groupValues[3].toIntOrNull() ?: return null
        return ParsedFloorTileKey(gx, gz, fl.coerceIn(2, MAX_HOUSE_FLOORS))
    }
    val parts = rawKey.split('_', ',')
    if (parts.size != 2) return null
    val gx = parts[0].toIntOrNull() ?: return null
    val gz = parts[1].toIntOrNull() ?: return null
    return ParsedFloorTileKey(gx, gz, 1)
}

fun isStairProp(accessoryId: String): Boolean =
    accessoryId == "straight_stairs" || accessoryId == "u_turn_stairs" || accessoryId == "climb_ladder"

val GardenDecor.floorLevel: Int
    get() = ModelCustomSpec.decode(customSpec).floor.coerceIn(1, MAX_HOUSE_FLOORS)

fun GardenDecor.withFloor(floor: Int): GardenDecor {
    val safe = floor.coerceIn(1, MAX_HOUSE_FLOORS)
    val cur = ModelCustomSpec.decode(customSpec)
    val nextStairTarget = if (isStairProp(accessoryId)) {
        cur.stairTargetFloor?.coerceIn((safe + 1).coerceAtMost(MAX_HOUSE_FLOORS), MAX_HOUSE_FLOORS)
    } else null
    val nextSpec = cur.copy(floor = safe, stairTargetFloor = nextStairTarget).encode()
    return copy(customSpec = nextSpec)
}

val GardenDecor.stairTargetFloor: Int
    get() {
        val base = floorLevel
        if (base >= MAX_HOUSE_FLOORS) return MAX_HOUSE_FLOORS
        val raw = ModelCustomSpec.decode(customSpec).stairTargetFloor
        return (raw ?: (base + 1)).coerceIn(base + 1, MAX_HOUSE_FLOORS)
    }

fun GardenDecor.withStairTargetFloor(targetFloor: Int): GardenDecor {
    val base = floorLevel
    if (base >= MAX_HOUSE_FLOORS) return this
    val safeTarget = targetFloor.coerceIn(base + 1, MAX_HOUSE_FLOORS)
    val cur = ModelCustomSpec.decode(customSpec)
    val encoded = cur.copy(stairTargetFloor = safeTarget.takeIf { it > base + 1 }).encode()
    return copy(customSpec = encoded)
}

data class ReadyMeal(
    val id: String,
    val recipeId: String,
    val label: String
) {
    fun encode(): String = listOf(id, recipeId, label.replace("|", " ")).joinToString("|")

    companion object {
        fun decode(raw: String): ReadyMeal? {
            val p = raw.split("|")
            if (p.size < 3 || p[0].isBlank()) return null
            return ReadyMeal(id = p[0], recipeId = p[1], label = p[2])
        }
    }
}

data class ServedMeal(
    val id: String,
    val recipeId: String,
    val label: String,
    val target: String, // "dining_table" | "kitchen_counter" | "kitchen_bar" | "coffee_table" | "retro_fridge"
    val servings: Int = 3
) {
    fun encode(): String = listOf(
        id,
        recipeId,
        label.replace("|", " "),
        target,
        servings.coerceIn(1, 9).toString()
    ).joinToString("|")

    companion object {
        val VALID_TARGETS = setOf("dining_table", "kitchen_counter", "kitchen_bar", "coffee_table", "retro_fridge")

        fun decode(raw: String): ServedMeal? {
            val p = raw.split("|")
            if (p.size < 5 || p[0].isBlank()) return null
            val t = p[3].takeIf { it in VALID_TARGETS } ?: return null
            return ServedMeal(
                id = p[0],
                recipeId = p[1],
                label = p[2],
                target = t,
                servings = p[4].toIntOrNull()?.coerceIn(1, 9) ?: 1
            )
        }
    }
}

data class ServeTargetOption(
    val id: String,
    val label: String
)

fun availableServeTargets(decorItems: List<GardenDecor>): List<ServeTargetOption> {
    val ids = decorItems.mapTo(HashSet()) { it.accessoryId }
    return buildList {
        if ("dining_table" in ids) add(ServeTargetOption("dining_table", "Yemek Masasına Servis Et"))
        if ("kitchen_counter" in ids) add(ServeTargetOption("kitchen_counter", "Amerikan Mutfak Tezgahına Servis Et"))
        if ("kitchen_bar" in ids) add(ServeTargetOption("kitchen_bar", "Amerikan Bara Servis Et"))
        if ("coffee_table" in ids) add(ServeTargetOption("coffee_table", "Sehpaya Servis Et"))
        if ("retro_fridge" in ids) add(ServeTargetOption("retro_fridge", "Buzdolabına Kaldır"))
    }
}

/**
 * Returns the action key when [target] currently has strictly one action button
 * in its floating bubble (so tapping executes that action directly without popping a menu).
 * Returns null when 0 actions (info-only), 2+ actions, or when the target is a pet status card.
 */
fun resolveSingleBubbleActionKey(
    target: AnchoredBubbleTarget,
    waterBucketCharges: Long = 0L,
    gardenWaterCharges: Long = 0L,
    gardenBarrelWater: Long = 0L,
    carriedLogsCount: Int = 0,
    isPushingWheelbarrow: Boolean = false,
    selfAction: String = "idle",
    sofaBlanketCovered: Boolean = false,
    bedQuiltCovered: Boolean = false,
    coffeeTablePopcorn: Int = 0,
    coffeeTableTea: Int = 0,
    tvOn: Boolean = false,
    activeCookingCount: Int = 0,
    readyMealsCount: Int = 0,
    serveTargetsCount: Int = 0,
    servedMealsByTarget: Map<String, List<ServedMeal>> = emptyMap()
): String? {
    val actions: List<String> = when (target) {
        is AnchoredBubbleTarget.Pet -> return null
        is AnchoredBubbleTarget.ForestTree -> {
            if (target.isStump) emptyList() else listOf("forest_chop")
        }
        is AnchoredBubbleTarget.ForestLogPile -> listOf("logs_load")
        is AnchoredBubbleTarget.YardPile -> listOf("pile_clear")
        is AnchoredBubbleTarget.CornerBowl -> when {
            target.kind == "feed" -> listOf("bowl_feed")
            waterBucketCharges > 0L -> listOf("bowl_water")
            else -> emptyList()
        }
        is AnchoredBubbleTarget.Woodshed -> buildList {
            if (carriedLogsCount > 0) add("woodshed_unload")
            add("fire_load")
        }
        is AnchoredBubbleTarget.Decor -> when (target.decor.accessoryId) {
            "wishing_well" -> listOf("well_take_bucket")
            "cozy_sofa" -> {
                val seated = selfAction in listOf("cozy_tv", "sit_sofa", "sip_tea", "eat_popcorn", "sip_eat_combo")
                if (!seated) listOf("sofa_tv", "sofa_sit")
                else buildList {
                    add(if (sofaBlanketCovered) "sofa_blanket_uncover" else "sofa_blanket_cover")
                    add(if (tvOn) "tv_off" else "sofa_tv")
                    if (coffeeTableTea > 0) add("sofa_tea")
                    if (coffeeTablePopcorn > 0) add("sofa_popcorn")
                }
            }
            "wardrobe" -> listOf("wardrobe_open")
            "fireplace" -> listOf(if (selfAction == "warm_fire") "fire_load" else "fire_warm")
            "kitchen_water_barrel" -> if (waterBucketCharges > 0L) listOf("barrel_pour_kitchen") else emptyList()
            "garden_water_barrel" -> buildList {
                if (waterBucketCharges > 0L) add("barrel_pour_garden")
                if (gardenBarrelWater > 0L && gardenWaterCharges < 10L) add("barrel_fill_can")
            }
            "woodshed" -> buildList {
                if (carriedLogsCount > 0) add("woodshed_unload")
                add("fire_load")
            }
            "kitchen_counter" -> buildList {
                add("kitchen_open")
                if (activeCookingCount > 0) add("kitchen_stir")
                if (readyMealsCount > 0 && serveTargetsCount > 0) {
                    repeat(serveTargetsCount) { add("serve_target_$it") }
                }
            }
            "coffee_table" -> buildList {
                if (coffeeTableTea > 0) add("sofa_tea")
                if (coffeeTablePopcorn > 0) add("sofa_popcorn")
            }
            "corner_feed_bowl" -> listOf("bowl_feed")
            "corner_water_bowl" -> if (waterBucketCharges > 0L) listOf("bowl_water") else emptyList()
            "water_trough" -> if (waterBucketCharges > 0L) listOf("trough_fill") else emptyList()
            "double_bed" -> listOf(
                when {
                    selfAction != "sleep" -> "bed_sleep"
                    bedQuiltCovered -> "bed_quilt_uncover"
                    else -> "bed_quilt_cover"
                }
            )
            "bathtub" -> listOf("tub_bath")
            "tv_stand" -> listOf(if (tvOn) "tv_off" else "tv_watch")
            "sprinkler" -> listOf("sprinkler_toggle")
            "curtain" -> listOf("curtain_toggle")
            "retro_fridge" -> buildList {
                add("fridge_toggle")
                val count = servedMealsByTarget["retro_fridge"].orEmpty().sumOf { it.servings }
                if (count > 0) {
                    add("eat_retro_fridge")
                    add("fridge_serve_table")
                }
            }
            "dining_table" -> {
                val count = servedMealsByTarget["dining_table"].orEmpty().sumOf { it.servings }
                if (count > 0) listOf("eat_dining_table") else emptyList()
            }
            "kitchen_bar" -> buildList {
                add("bar_sit")
                val count = servedMealsByTarget["kitchen_bar"].orEmpty().sumOf { it.servings }
                if (count > 0) add("eat_kitchen_bar")
            }
            "hay_bale" -> listOf("hay_restock")
            "wheelbarrow" -> listOf(if (isPushingWheelbarrow) "wb_drop" else "wb_take")
            "kitchen_chair" -> listOf("chair_sit")
            "light_switch" -> listOf("light_toggle")
            else -> {
                // Yeni Paket Faz 3 — GLB-native oturma/yatma mobilyaları: kanepe/sandalye
                // "Otur" (chair_sit), yatak "Uyu"/yorgan pill'leri (double_bed parametrik
                // dalı kendi ayarlanmış akışını korur).
                when (SeatingFurnitureCatalog.familyFor(target.decor.accessoryId)) {
                    SeatingFurnitureFamily.SEAT, SeatingFurnitureFamily.CHAIR -> listOf("chair_sit")
                    SeatingFurnitureFamily.BED -> listOf(
                        when {
                            selfAction != "sleep" -> "bed_sleep"
                            bedQuiltCovered -> "bed_quilt_uncover"
                            else -> "bed_quilt_cover"
                        }
                    )
                    // Yeni Paket Faz 2 — açılabilir cihaz/kapak/çekmece/lamba (prop_toggle)
                    // ve GLB perdeler (curtain_toggle) tek aksiyonlu hedef olarak çözümlenir.
                    else -> {
                        val phase2Spec = OpenPropCatalog.specFor(target.decor.accessoryId)
                        when (phase2Spec?.kind) {
                            OpenPropKind.CURTAIN -> listOf("curtain_toggle")
                            null -> listOf("decor_default")
                            else -> listOf("prop_toggle")
                        }
                    }
                }
            }
        }
    }
    return actions.singleOrNull()
}

data class FloorCycleResult(
    val nextFloor: Int,
    val showRoof: Boolean,
    val warning: String? = null
)

/**
 * Cycles through viewable house floors.
 * When only one floor is built, selecting the 2nd floor displays the roof.
 * Attempting to advance past the highest viewable floor warns (e.g. "3. kat yok.") and wraps to 1.
 */
fun cycleHouseFloor(currentFloor: Int, builtFloors: Int = 1): FloorCycleResult {
    val safeBuilt = builtFloors.coerceAtLeast(1)
    val maxViewableFloor = maxOf(safeBuilt, 2)
    val target = currentFloor.coerceAtLeast(1) + 1
    return if (target <= maxViewableFloor) {
        FloorCycleResult(
            nextFloor = target,
            showRoof = target == 2 && safeBuilt < 2,
            warning = null
        )
    } else {
        FloorCycleResult(
            nextFloor = 1,
            showRoof = false,
            warning = "$target. kat yok."
        )
    }
}

data class PendingWallFinish(
    val wallId: String,
    val oldColorId: String,
    val newColorId: String,
    val oldStyle: String,
    val newStyle: String
) {
    val isWoodPanel: Boolean get() = newStyle == WALL_FINISH_WOOD_PANEL
}

fun diffWallFinishes(
    baseColors: Map<String, String>,
    draftColors: Map<String, String>,
    baseStyles: Map<String, String>,
    draftStyles: Map<String, String>
): List<PendingWallFinish> {
    val keys = (draftColors.keys + draftStyles.keys).distinct()
    return keys.mapNotNull { wallId ->
        val oldC = baseColors[wallId] ?: "cream"
        val newC = draftColors[wallId] ?: oldC
        val oldS = baseStyles[wallId] ?: "paint"
        val newS = draftStyles[wallId] ?: oldS
        if (oldC == newC && oldS == newS) null
        else PendingWallFinish(wallId, oldC, newC, oldS, newS)
    }
}

fun wallPaintCost(changes: List<PendingWallFinish>, perWallCost: Long = PAINT_COST_PER_WALL): Long =
    changes.size.toLong() * perWallCost.coerceAtLeast(0L)

const val BASE_HOUSE_ROOF_ID = "base_house_roof"
const val REMOVED_FLOOR_STYLE = "ground"
const val BASE_WALLS_INIT_MARKER = "__base_v1__"
const val FOREST_LOG_KEY_PREFIX = "logs_"
const val FOREST_TREE_GEN_KEY = "__ft_gen__"
const val WHEELBARROW_LOGS_KEY = "__wb_logs__"
private const val WB_X = "__wb_x__"
private const val WB_Z = "__wb_z__"

private fun forestTreeIndex(treeId: String): Int? =
    treeId.removePrefix("ft_").toIntOrNull()?.minus(1)?.takeIf { it in 0..23 }

/** 2-bit generation (0..3) packed into a single non-negative 48-bit Long to stay within Firestore map size limits. */
fun forestTreeGeneration(forestCutData: Map<String, Long>, treeId: String): Int {
    val idx = forestTreeIndex(treeId) ?: return 0
    val packed = forestCutData[FOREST_TREE_GEN_KEY] ?: 0L
    return ((packed ushr (idx * 2)) and 3L).toInt()
}

fun withIncrementedForestTreeGen(forestCutData: Map<String, Long>, treeId: String): Long {
    val idx = forestTreeIndex(treeId) ?: return forestCutData[FOREST_TREE_GEN_KEY] ?: 0L
    val shift = idx * 2
    val packed = forestCutData[FOREST_TREE_GEN_KEY] ?: 0L
    val cur = ((packed ushr shift) and 3L).toInt()
    val next = ((cur + 1) and 3).toLong()
    val mask = 3L shl shift
    return (packed and mask.inv()) or (next shl shift)
}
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


/**
 * Shared physical geometry constants for walls, doors, and windows.
 * Keeps persistence, collision, raycasting, gizmos, and rendering aligned on one contract.
 */
object WallOpeningGeometry {
    const val WALL_HEIGHT = 3.25f
    const val WALL_THICKNESS = 0.28f
    const val CEILING_CLEARANCE = 0.15f
    const val MAX_OPENING_TOP_Y = WALL_HEIGHT - CEILING_CLEARANCE // 3.10f (clears cornice beam)
    const val EDGE_MARGIN_M = 0.06f
    const val MIN_GAP_M = 0.08f
    const val MIN_WALL_LENGTH_M = 1.25f
    const val DEFAULT_WINDOW_SILL = 1.15f
    const val DEFAULT_OPENING_WIDTH_M = 1.24f
    const val DEFAULT_WINDOW_HEIGHT_M = 1.18f
    const val SHORT_DOOR_WALL_THRESHOLD_M = 1.95f
    const val SHORT_DOOR_HEIGHT_M = 2.25f
    const val MIN_RAW_OFFSET = 0.001f
    const val MAX_RAW_OFFSET = 0.999f

    fun clampRawOffset(offset: Float): Float =
        if (offset.isFinite()) offset.coerceIn(MIN_RAW_OFFSET, MAX_RAW_OFFSET) else 0.5f

    fun maxSillForHeight(kind: String, height: Float): Float =
        if (kind == "door") 0f else (MAX_OPENING_TOP_Y - height).coerceAtLeast(0f)

    fun clampedCenterAlong(
        lo: Float,
        hi: Float,
        rawOffset: Float,
        halfWidth: Float,
        edgeMargin: Float = EDGE_MARGIN_M
    ): Float {
        val total = (hi - lo).coerceAtLeast(0.01f)
        val safeHalf = halfWidth.coerceAtMost((total * 0.5f - edgeMargin).coerceAtLeast(0f))
        val minCenter = lo + safeHalf + edgeMargin
        val maxCenter = hi - safeHalf - edgeMargin
        val target = lo + total * clampRawOffset(rawOffset)
        return if (minCenter <= maxCenter) target.coerceIn(minCenter, maxCenter) else (lo + hi) * 0.5f
    }
}

data class WallOpening(
    val kind: String, // "door" | "window"
    val offset: Float, // normalized 0..1 along wall length (physical margin enforced by wall length)
    val sillHeight: Float = if (kind == "door") 0f else WallOpeningGeometry.DEFAULT_WINDOW_SILL,
    val customSpec: String = ""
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
    val openings: List<WallOpening> = emptyList(),
    val floor: Int = 1,
    val height: Float = WallOpeningGeometry.WALL_HEIGHT,
    val style: String = "wall" // "wall" | "fence_wood" | "fence_white" | "fence_iron" | "garden_wall" | "hedge_fence" | "hedge_flower"
) {
    val wallLength: Float get() = kotlin.math.hypot(x1 - x0, z1 - z0)
    val isOutdoorBarrier: Boolean get() = style != "wall"
    val isFenceGate: Boolean get() = style == "fence_gate"
    val barrierLabel: String get() = barrierStyleLabel(style)

    val effectiveOpenings: List<WallOpening>
        get() = when {
            openings.isNotEmpty() -> openings
            opening == "door" || opening == "window" -> listOf(WallOpening(opening, WallOpeningGeometry.clampRawOffset(openingOffset)))
            else -> emptyList()
        }

    val hasDoor: Boolean get() = effectiveOpenings.any { it.kind == "door" }
    val hasWindow: Boolean get() = effectiveOpenings.any { it.kind == "window" }

    fun withOpenings(next: List<WallOpening>): HouseWallSegment {
        val sorted = next.map {
            WallOpening(
                kind = if (it.kind == "door") "door" else "window",
                offset = WallOpeningGeometry.clampRawOffset(it.offset),
                sillHeight = if (it.kind == "door") 0f else it.sillHeight.coerceIn(0f, WallOpeningGeometry.MAX_OPENING_TOP_Y),
                customSpec = it.customSpec.trim()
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
        val safeFloor = floor.coerceIn(1, MAX_HOUSE_FLOORS)
        val safeH = if (height.isFinite()) height.coerceIn(0.6f, 4.6f) else WallOpeningGeometry.WALL_HEIGHT
        val hasCustomHeight = kotlin.math.abs(safeH - WallOpeningGeometry.WALL_HEIGHT) > 0.02f
        val safeStyle = style.takeIf { it in SUPPORTED_STYLES } ?: "wall"
        val hasCustomStyle = safeStyle != "wall"
        val base = "$id|$x0|$z0|$x1|$z1|$legOp|$colorId|${if (isExterior) 1 else 0}|$legOff"
        val hasCustomSpec = list.any { it.customSpec.isNotBlank() }
        val needsExtra = list.isNotEmpty() && (hasCustomSpec || list.size > 1 || (first?.kind == "window" && first.sillHeight != WallOpeningGeometry.DEFAULT_WINDOW_SILL))
        if (!needsExtra && safeFloor == 1 && !hasCustomHeight && !hasCustomStyle) return base
        val extra = if (needsExtra) {
            list.joinToString(",") { op ->
                val head = "${op.kind}:${String.format(java.util.Locale.US, "%.3f", op.offset)}:${String.format(java.util.Locale.US, "%.3f", op.sillHeight)}"
                if (op.customSpec.isNotBlank()) "$head:${op.customSpec.trim()}" else head
            }
        } else ""
        return when {
            hasCustomStyle -> "$base|$extra|$safeFloor|${String.format(java.util.Locale.US, "%.2f", safeH)}|$safeStyle"
            hasCustomHeight -> "$base|$extra|$safeFloor|${String.format(java.util.Locale.US, "%.2f", safeH)}"
            safeFloor > 1 -> "$base|$extra|$safeFloor"
            else -> "$base|$extra"
        }
    }

    companion object {
        val SUPPORTED_STYLES: Set<String> = setOf(
            "wall",
            "fence_wood",
            "fence_white",
            "fence_iron",
            "fence_gate",
            "garden_wall",
            "hedge_fence",
            "hedge_flower"
        )

        val OUTDOOR_BARRIER_PRESETS: List<Pair<String, String>> = listOf(
            "fence_wood" to "Ahşap Çit",
            "fence_white" to "Beyaz Çit",
            "fence_iron" to "Ferforje Çit",
            "fence_gate" to "Çit Kapısı",
            "garden_wall" to "Bahçe Duvarı",
            "hedge_fence" to "Çalı Çit",
            "hedge_flower" to "Çiçekli Çit"
        )

        fun barrierStyleLabel(style: String): String = when (style) {
            "fence_wood" -> "Ahşap Çit"
            "fence_white" -> "Beyaz Çit"
            "fence_iron" -> "Ferforje Çit"
            "fence_gate" -> "Çit Kapısı"
            "garden_wall" -> "Bahçe Duvarı"
            "hedge_fence" -> "Çalı Çit"
            "hedge_flower" -> "Çiçekli Çit"
            else -> "Duvar"
        }

        fun naturalHeightForStyle(style: String): Float = when (style) {
            "fence_wood" -> 1.05f
            "fence_white" -> 0.98f
            "fence_iron" -> 1.18f
            "fence_gate" -> 1.05f
            "garden_wall" -> 1.15f
            "hedge_fence" -> 1.25f
            "hedge_flower" -> 1.25f
            else -> WallOpeningGeometry.WALL_HEIGHT
        }

        fun decode(raw: String): HouseWallSegment? {
            val parts = raw.split("|")
            if (parts.size < 6) return null
            val x0 = parts[1].toFloatOrNull() ?: return null
            val z0 = parts[2].toFloatOrNull() ?: return null
            val x1 = parts[3].toFloatOrNull() ?: return null
            val z1 = parts[4].toFloatOrNull() ?: return null
            val legOpening = parts[5].takeIf { it in listOf("none", "door", "window") } ?: "none"
            val legOffset = parts.getOrNull(8)?.toFloatOrNull()?.let(WallOpeningGeometry::clampRawOffset) ?: 0.5f
            val parsedOpenings = parts.getOrNull(9)
                ?.takeIf { it.isNotBlank() }
                ?.split(",")
                ?.mapNotNull { entry ->
                    val kv = entry.split(":", limit = 4)
                    val kind = kv.getOrNull(0)?.takeIf { it == "door" || it == "window" } ?: return@mapNotNull null
                    val off = kv.getOrNull(1)?.toFloatOrNull()?.let(WallOpeningGeometry::clampRawOffset) ?: return@mapNotNull null
                    val sill = if (kind == "door") 0f else kv.getOrNull(2)?.toFloatOrNull()?.takeIf { it.isFinite() }?.coerceIn(0f, WallOpeningGeometry.MAX_OPENING_TOP_Y) ?: WallOpeningGeometry.DEFAULT_WINDOW_SILL
                    val spec = kv.getOrNull(3)?.trim().orEmpty()
                    WallOpening(kind, off, sill, spec)
                }
                ?.sortedBy { it.offset }
                .orEmpty()
            val finalOpenings = when {
                parsedOpenings.isNotEmpty() -> parsedOpenings
                legOpening != "none" -> listOf(WallOpening(legOpening, legOffset))
                else -> emptyList()
            }
            val parsedFloor = parts.getOrNull(10)?.toIntOrNull()?.coerceIn(1, MAX_HOUSE_FLOORS) ?: 1
            val parsedStyle = parts.getOrNull(12)?.takeIf { it in SUPPORTED_STYLES } ?: "wall"
            val parsedHeight = parts.getOrNull(11)?.toFloatOrNull()?.takeIf { it.isFinite() }?.coerceIn(0.6f, 4.6f)
                ?: naturalHeightForStyle(parsedStyle)
            val first = finalOpenings.firstOrNull()
            return HouseWallSegment(
                id = parts[0],
                x0 = x0, z0 = z0, x1 = x1, z1 = z1,
                opening = first?.kind ?: "none",
                colorId = parts.getOrNull(6)?.ifBlank { "cream" } ?: "cream",
                isExterior = parts.getOrNull(7) == "1",
                openingOffset = first?.offset ?: 0.5f,
                openings = finalOpenings,
                floor = parsedFloor,
                height = parsedHeight,
                style = parsedStyle
            )
        }
    }
}

data class RoofRect(
    val minX: Float,
    val maxX: Float,
    val minZ: Float,
    val maxZ: Float
) {
    val width: Float get() = (maxX - minX).coerceAtLeast(0f)
    val depth: Float get() = (maxZ - minZ).coerceAtLeast(0f)
    val area: Float get() = width * depth
    val centerX: Float get() = (minX + maxX) * 0.5f
    val centerZ: Float get() = (minZ + maxZ) * 0.5f

    fun normalized(): RoofRect = RoofRect(
        minX = minOf(minX, maxX),
        maxX = maxOf(minX, maxX),
        minZ = minOf(minZ, maxZ),
        maxZ = maxOf(minZ, maxZ)
    )

    fun containsPoint(x: Float, z: Float, eps: Float = 0.01f): Boolean =
        x in (minX - eps)..(maxX + eps) && z in (minZ - eps)..(maxZ + eps)

    fun overlaps(other: RoofRect, eps: Float = 0.01f): Boolean =
        maxX > other.minX + eps && minX < other.maxX - eps &&
            maxZ > other.minZ + eps && minZ < other.maxZ - eps

    fun encode(): String = "$minX,$maxX,$minZ,$maxZ"

    companion object {
        fun decode(raw: String): RoofRect? {
            val c = raw.split(",")
            if (c.size != 4) return null
            val x0 = c[0].toFloatOrNull()?.takeIf { it.isFinite() } ?: return null
            val x1 = c[1].toFloatOrNull()?.takeIf { it.isFinite() } ?: return null
            val z0 = c[2].toFloatOrNull()?.takeIf { it.isFinite() } ?: return null
            val z1 = c[3].toFloatOrNull()?.takeIf { it.isFinite() } ?: return null
            return RoofRect(minOf(x0, x1), maxOf(x0, x1), minOf(z0, z1), maxOf(z0, z1))
        }
    }
}

data class CustomRoofSpec(
    val id: String,
    val minX: Float,
    val maxX: Float,
    val minZ: Float,
    val maxZ: Float,
    val style: String = "gable_x", // "gable_x", "gable_z", "hip", "flat", "none"
    val colorId: String = "brick",
    val floor: Int = 1,
    val isAutoContour: Boolean = false,
    val footprintRects: List<RoofRect> = emptyList(),
    val manualExtensionRects: List<RoofRect> = emptyList(),
    /** 1 = coarse bounding rectangle, 2 = balanced (small recesses smoothed), 3 = detailed wall contour. */
    val detailLevel: Int = 3
) {
    /** Returns all active rectangles covering this roof (auto contour + manual veranda extensions, or base rect). */
    val effectiveRects: List<RoofRect>
        get() = if (footprintRects.isNotEmpty() || manualExtensionRects.isNotEmpty()) {
            footprintRects + manualExtensionRects
        } else {
            listOf(RoofRect(minOf(minX, maxX), maxOf(minX, maxX), minOf(minZ, maxZ), maxOf(minZ, maxZ)))
        }

    fun translated(dx: Float, dz: Float): CustomRoofSpec = copy(
        minX = minX + dx,
        maxX = maxX + dx,
        minZ = minZ + dz,
        maxZ = maxZ + dz,
        footprintRects = footprintRects.map { RoofRect(it.minX + dx, it.maxX + dx, it.minZ + dz, it.maxZ + dz) },
        manualExtensionRects = manualExtensionRects.map { RoofRect(it.minX + dx, it.maxX + dx, it.minZ + dz, it.maxZ + dz) }
    )

    fun encode(): String {
        val safeFloor = floor.coerceIn(1, MAX_HOUSE_FLOORS)
        val safeDetail = detailLevel.coerceIn(1, 3)
        val hasExtended = isAutoContour || footprintRects.isNotEmpty() || manualExtensionRects.isNotEmpty() || safeDetail != 3
        val base = "$id|$minX|$maxX|$minZ|$maxZ|$style|$colorId"
        if (!hasExtended) {
            return if (safeFloor > 1) "$base|$safeFloor" else base
        }
        val fp = footprintRects.joinToString(";") { it.encode() }
        val ext = manualExtensionRects.joinToString(";") { it.encode() }
        val autoFlag = if (isAutoContour) "1" else "0"
        return "$base|$safeFloor|$autoFlag|$fp|$ext|$safeDetail"
    }

    companion object {
        val VALID_STYLES = setOf("gable_x", "gable_z", "hip", "flat", "none")

        fun decode(raw: String): CustomRoofSpec? {
            val p = raw.split("|")
            if (p.size < 5) return null
            val x0 = p[1].toFloatOrNull() ?: return null
            val x1 = p[2].toFloatOrNull() ?: return null
            val z0 = p[3].toFloatOrNull() ?: return null
            val z1 = p[4].toFloatOrNull() ?: return null
            val fp = p.getOrNull(9)?.takeIf { it.isNotBlank() }
                ?.split(";")?.mapNotNull { RoofRect.decode(it) } ?: emptyList()
            val ext = p.getOrNull(10)?.takeIf { it.isNotBlank() }
                ?.split(";")?.mapNotNull { RoofRect.decode(it) } ?: emptyList()
            val detail = p.getOrNull(11)?.toIntOrNull()?.coerceIn(1, 3) ?: 3
            return CustomRoofSpec(
                id = p[0],
                minX = minOf(x0, x1),
                maxX = maxOf(x0, x1),
                minZ = minOf(z0, z1),
                maxZ = maxOf(z0, z1),
                style = p.getOrNull(5)?.takeIf { it in VALID_STYLES } ?: "gable_x",
                colorId = p.getOrNull(6)?.ifBlank { "brick" } ?: "brick",
                floor = p.getOrNull(7)?.toIntOrNull()?.coerceIn(1, MAX_HOUSE_FLOORS) ?: 1,
                isAutoContour = p.getOrNull(8) == "1",
                footprintRects = fp,
                manualExtensionRects = ext,
                detailLevel = detail
            )
        }
    }
}

data class HouseFloorOverride(
    val gx: Int,
    val gz: Int,
    val styleId: String,
    val floor: Int = 1
) {
    val cellX: Float get() = gx.toFloat()
    val cellZ: Float get() = gz.toFloat()
    fun key(): String = floorTileKey(gx, gz, floor)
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
        override val worldZ: Float,
        val isFallen: Boolean = false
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
