package com.example.ui.farm3d

import android.opengl.Matrix
import com.example.data.model.GARDEN_GRID_COLS
import com.example.data.model.GARDEN_GRID_ROWS
import com.example.data.model.floorLevel
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    fun length(): Float = sqrt(x * x + y * y + z * z)
    fun normalized(): Vec3 {
        val l = length()
        return if (l > 1e-6f) Vec3(x / l, y / l, z / l) else Vec3(0f, 1f, 0f)
    }
}

data class Ray3D(val origin: Vec3, val dir: Vec3)

/**
 * Shared world constants & coordinate conversion between Firestore normalized (0..1)
 * and the parallel 3/4 3D world (meters).
 * X: left-to-right (-13..+13), parallel to screen horizontal axis.
 * Z: back-to-front (-12..+12), negative is north (house), positive is south (farm/yard).
 * Y: up (0 = ground meadow).
 */
object Farm3DWorld {
    const val WORLD_HALF_W = 15.0f
    const val WORLD_HALF_D = 14.0f

    // Farmhouse bounds (4 distinct rooms with thick walls — slightly enlarged!)
    const val HOUSE_MIN_X = -10.4f
    const val HOUSE_MID_X = -3.2f
    const val HALL_MIN_X = -5.2f
    const val HALL_MAX_X = HOUSE_MID_X
    const val HALL_CENTER_X = (HALL_MIN_X + HALL_MAX_X) * 0.5f
    const val HOUSE_MAX_X = 4.0f
    const val HOUSE_MIN_Z = -10.6f // North (back) wall
    const val HOUSE_MID_Z = -6.2f  // Interior divider
    const val HOUSE_MAX_Z = -1.6f  // South (front) wall
    const val HOUSE_FLOOR_Y = 0.28f
    const val BARN_FLOOR_Y = 0.22f
    const val WALL_HEIGHT = com.example.data.model.WallOpeningGeometry.WALL_HEIGHT
    const val WALL_THICKNESS = com.example.data.model.WallOpeningGeometry.WALL_THICKNESS

    // Barn bounds (East of farmhouse — slightly enlarged!)
    const val BARN_MIN_X = 5.8f
    const val BARN_MAX_X = 12.2f
    const val BARN_MIN_Z = -9.8f
    const val BARN_MAX_Z = -3.2f

    // Live movable offsets (kept in sync with active ChatRoom on render & action frames)
    @Volatile var removedFloorCells: Set<String> = emptySet()
    @Volatile var activeConcreteCells: Set<Pair<Int, Int>> = emptySet()
    @Volatile var activeHouseF2Cells: Set<Pair<Int, Int>> = emptySet()
    @Volatile var activeHouseHasHall: Boolean = true
    @Volatile var activeHouseOffsetX: Float = 0f
    @Volatile var activeHouseOffsetZ: Float = 0f
    @Volatile var activeBarnOffsetX: Float = 0f
    @Volatile var activeBarnOffsetZ: Float = 0f

    // Live per-building story heights (derived from full-height walls; defaults to WALL_HEIGHT)
    const val MIN_FULL_STORY_HEIGHT = 2.0f
    @Volatile var activeHouseFloor1Height: Float = WALL_HEIGHT
    @Volatile var activeHouseFloor2Height: Float = WALL_HEIGHT
    @Volatile var activeCustomFloor1Height: Float = WALL_HEIGHT
    @Volatile var activeCustomFloor2Height: Float = WALL_HEIGHT
    @Volatile var activeCustomFloor1HeightsByCell: Map<Pair<Int, Int>, Float> = emptyMap()
    @Volatile var activeCustomFloor2HeightsByCell: Map<Pair<Int, Int>, Float> = emptyMap()
    @Volatile var activeFloorHeightsDigest: Int = 0
    @Volatile var activeWallsForHeightLookup: List<com.example.data.model.HouseWallSegment> = emptyList()

    // Full-yard farmable lawn grid (15x14 = 210 cells; house, barn, porch & stepping stones excluded)
    const val PLOT_SIZE = 1.84f
    const val FIELD_ORIGIN_X = -13.80f // spans -13.80 .. +13.80
    const val FIELD_ORIGIN_Z = -12.60f // spans -12.60 .. +13.16
    const val FIELD_TOTAL_W = GARDEN_GRID_COLS * PLOT_SIZE
    const val FIELD_TOTAL_D = GARDEN_GRID_ROWS * PLOT_SIZE

    // Shared stepping stone path coordinates aligned with relocated front door at X=-4.10
    val PORCH_STEPS: List<Pair<Float, Float>> = listOf(
        -4.10f to -0.8f, -3.55f to -0.1f, -2.5f to -0.2f,
        -1.0f to -0.2f, 0.7f to -0.2f, 2.5f to -0.3f,
        4.6f to -1.1f, 6.4f to -1.9f, 8.0f to -2.5f,
        -7.0f to 2.4f, -7.1f to 4.6f, -6.9f to 6.8f
    )

    // Fireplace world center (Living Room back/west corner)
    const val FIREPLACE_X = -7.6f
    const val FIREPLACE_Z = -5.55f
    const val CHIMNEY_TOP_X = -7.6f
    const val CHIMNEY_TOP_Y = 6.2f
    const val CHIMNEY_TOP_Z = -5.65f

    // Expanded open wild west woodland ("Büyük Batı Ormanı")
    const val FOREST_MIN_X = -26.2f
    const val FOREST_MAX_X = -14.8f
    const val FOREST_MIN_Z = -12.0f
    const val FOREST_MAX_Z = 12.0f

    // Wild & irregular organic woodland — varied spacing, heights, leans & species (clear central gate path around Z=-1.2..1.2)
    val FOREST_TREES: List<com.example.data.model.ForestTreeDef> = listOf(
        com.example.data.model.ForestTreeDef("ft_1", -15.6f, -10.4f, 1.18f, "pine", leanX = 2.4f, leanZ = -1.8f, yawDeg = 18f),
        com.example.data.model.ForestTreeDef("ft_2", -16.8f, -7.1f, 1.56f, "oak", leanX = -3.2f, leanZ = 2.1f, yawDeg = 72f),
        com.example.data.model.ForestTreeDef("ft_3", -15.4f, -3.5f, 1.06f, "pine", leanX = 1.6f, leanZ = 2.6f, yawDeg = 135f),
        com.example.data.model.ForestTreeDef("ft_4", -16.2f, 2.7f, 1.46f, "oak", leanX = -2.1f, leanZ = -3.4f, yawDeg = 210f),
        com.example.data.model.ForestTreeDef("ft_5", -15.5f, 6.2f, 1.66f, "pine", leanX = 3.5f, leanZ = 1.4f, yawDeg = 284f),
        com.example.data.model.ForestTreeDef("ft_6", -16.6f, 10.1f, 1.14f, "oak", leanX = -1.8f, leanZ = 2.9f, yawDeg = 44f),

        com.example.data.model.ForestTreeDef("ft_7", -18.7f, -10.8f, 1.62f, "oak", leanX = 2.9f, leanZ = -2.2f, yawDeg = 112f),
        com.example.data.model.ForestTreeDef("ft_8", -17.9f, -4.9f, 1.24f, "pine", leanX = -4.1f, leanZ = -1.2f, yawDeg = 165f),
        com.example.data.model.ForestTreeDef("ft_9", -19.2f, -1.5f, 1.72f, "oak", leanX = 1.4f, leanZ = 3.8f, yawDeg = 248f),
        com.example.data.model.ForestTreeDef("ft_10", -18.2f, 4.4f, 1.04f, "pine", leanX = -2.6f, leanZ = 2.4f, yawDeg = 319f),
        com.example.data.model.ForestTreeDef("ft_11", -19.5f, 8.7f, 1.50f, "pine", leanX = 3.2f, leanZ = -2.7f, yawDeg = 55f),

        com.example.data.model.ForestTreeDef("ft_12", -21.6f, -8.3f, 1.38f, "pine", leanX = -2.8f, leanZ = 3.1f, yawDeg = 192f),
        com.example.data.model.ForestTreeDef("ft_13", -20.8f, -3.1f, 1.68f, "oak", leanX = 4.2f, leanZ = -1.5f, yawDeg = 88f),
        com.example.data.model.ForestTreeDef("ft_14", -22.1f, 1.2f, 1.20f, "pine", leanX = -1.9f, leanZ = -3.6f, yawDeg = 267f),
        com.example.data.model.ForestTreeDef("ft_15", -21.1f, 6.4f, 1.54f, "oak", leanX = 2.2f, leanZ = 2.8f, yawDeg = 143f),
        com.example.data.model.ForestTreeDef("ft_16", -22.4f, 10.6f, 1.02f, "pine", leanX = -3.7f, leanZ = 1.1f, yawDeg = 301f),

        com.example.data.model.ForestTreeDef("ft_17", -24.6f, -9.9f, 1.60f, "oak", leanX = 2.1f, leanZ = 3.2f, yawDeg = 64f),
        com.example.data.model.ForestTreeDef("ft_18", -23.7f, -5.2f, 1.28f, "pine", leanX = -3.4f, leanZ = -2.5f, yawDeg = 178f),
        com.example.data.model.ForestTreeDef("ft_19", -25.1f, 0.4f, 1.74f, "pine", leanX = 3.8f, leanZ = 1.9f, yawDeg = 232f),
        com.example.data.model.ForestTreeDef("ft_20", -24.1f, 4.9f, 1.40f, "oak", leanX = -2.5f, leanZ = -3.1f, yawDeg = 340f),
        com.example.data.model.ForestTreeDef("ft_21", -25.3f, 8.9f, 1.16f, "oak", leanX = 1.9f, leanZ = 2.7f, yawDeg = 119f),
        com.example.data.model.ForestTreeDef("ft_22", -20.1f, -11.1f, 1.10f, "pine", leanX = -2.2f, leanZ = 1.6f, yawDeg = 25f),
        com.example.data.model.ForestTreeDef("ft_23", -23.3f, -1.7f, 1.00f, "oak", leanX = 4.5f, leanZ = 2.0f, yawDeg = 205f),
        com.example.data.model.ForestTreeDef("ft_24", -17.4f, 10.9f, 1.36f, "pine", leanX = -1.5f, leanZ = -2.4f, yawDeg = 290f)
    )

    val YARD_PILES: List<com.example.data.model.YardPileDef> = listOf(
        com.example.data.model.YardPileDef("pile_1", -6.4f, 1.2f, 0.78f),
        com.example.data.model.YardPileDef("pile_2", -1.4f, 1.5f, 0.72f),
        com.example.data.model.YardPileDef("pile_3", 4.9f, 1.0f, 0.82f),
        com.example.data.model.YardPileDef("pile_4", -9.4f, 5.2f, 0.76f),
        com.example.data.model.YardPileDef("pile_5", 9.2f, 3.0f, 0.80f),
        com.example.data.model.YardPileDef("pile_6", -3.2f, 9.5f, 0.75f)
    )

    // Exact area rug footprints in house local space (shifted by activeHouseOffsetX/Z on check)
    data class RugRect(val cx: Float, val cz: Float, val hw: Float, val hd: Float)
    val RUG_RECTS: List<RugRect> = listOf(
        RugRect(-6.8f, -3.7f, 1.85f, 1.20f), // Living room rug
        RugRect(-6.8f, -8.3f, 1.48f, 0.94f), // Bedroom rug
        RugRect(0.4f, -8.0f, 0.72f, 0.40f)   // Bathroom mat
    )

    private val HALL_RUG_RECTS = listOf(
        RugRect(-7.4f, -3.9f, 1.50f, 0.99f),
        RugRect(-7.8f, -7.65f, 1.20f, 0.75f),
        RugRect(1.25f, -8.45f, 0.71f, 0.39f)
    )

    const val RUG_TOP_OFFSET = 0.024f

    fun normToWorldX(nx: Double): Float = ((nx - 0.5) * 30.0).toFloat()
    fun normToWorldZ(ny: Double): Float = ((ny - 0.5) * 28.0).toFloat()
    fun worldToNormX(wx: Float): Double = (wx / 30.0f + 0.5f).toDouble().coerceIn(0.01, 0.99)
    fun worldToNormY(wz: Float): Double = (wz / 28.0f + 0.5f).toDouble().coerceIn(0.01, 0.99)

    const val WHEELBARROW_PUSH_OFFSET = 1.25f
    // Unlike ordinary decor, the wheelbarrow can enter the west forest beyond x=-15.
    fun wheelbarrowWorldToNormX(wx: Float): Double = (wx / 30.0 + 0.5).coerceIn(-0.36, 0.96)

    fun plotWorldCenter(slotIndex: Int): Vec3 {
        val col = slotIndex % GARDEN_GRID_COLS
        val row = slotIndex / GARDEN_GRID_COLS
        val x = FIELD_ORIGIN_X + (col + 0.5f) * PLOT_SIZE
        val z = FIELD_ORIGIN_Z + (row + 0.5f) * PLOT_SIZE
        return Vec3(x, 0.0f, z)
    }

    fun isInForestZone(wx: Float, wz: Float): Boolean =
        wx in FOREST_MIN_X..FOREST_MAX_X && wz in FOREST_MIN_Z..FOREST_MAX_Z

    fun isFarmableAt(
        wx: Float,
        wz: Float,
        hox: Float = activeHouseOffsetX,
        hoz: Float = activeHouseOffsetZ,
        box: Float = activeBarnOffsetX,
        boz: Float = activeBarnOffsetZ
    ): Boolean {
        if (wx < -13.9f || wx > 13.9f || wz < -12.6f || wz > 12.8f) return false
        if (isInForestZone(wx, wz)) return false
        // Exclude farmhouse + front porch apron & flowerbeds
        if (wx in (HOUSE_MIN_X + hox - 0.35f)..(HOUSE_MAX_X + hox + 0.35f) &&
            wz in (HOUSE_MIN_Z + hoz - 0.35f)..(HOUSE_MAX_Z + hoz + 1.65f)
        ) return false
        // Exclude barn footprint
        if (wx in (BARN_MIN_X + box - 0.30f)..(BARN_MAX_X + box + 0.30f) &&
            wz in (BARN_MIN_Z + boz - 0.30f)..(BARN_MAX_Z + boz + 0.35f)
        ) return false
        // Exclude stepping stone walkway
        for ((px, pz) in PORCH_STEPS) {
            val dx = wx - px
            val dz = wz - pz
            if (dx * dx + dz * dz < 0.80f * 0.80f) return false
        }
        return true
    }

    fun isFarmableSlot(
        slotIndex: Int,
        hox: Float = activeHouseOffsetX,
        hoz: Float = activeHouseOffsetZ,
        box: Float = activeBarnOffsetX,
        boz: Float = activeBarnOffsetZ
    ): Boolean {
        if (slotIndex < 0 || slotIndex >= GARDEN_GRID_COLS * GARDEN_GRID_ROWS) return false
        val c = plotWorldCenter(slotIndex)
        return isFarmableAt(c.x, c.z, hox, hoz, box, boz)
    }

    fun plotIndexAt(
        wx: Float,
        wz: Float,
        hox: Float = activeHouseOffsetX,
        hoz: Float = activeHouseOffsetZ,
        box: Float = activeBarnOffsetX,
        boz: Float = activeBarnOffsetZ
    ): Int? {
        val fx = wx - FIELD_ORIGIN_X
        val fz = wz - FIELD_ORIGIN_Z
        if (fx < 0f || fz < 0f || fx >= FIELD_TOTAL_W || fz >= FIELD_TOTAL_D) return null
        val col = (fx / PLOT_SIZE).toInt().coerceIn(0, GARDEN_GRID_COLS - 1)
        val row = (fz / PLOT_SIZE).toInt().coerceIn(0, GARDEN_GRID_ROWS - 1)
        val slot = row * GARDEN_GRID_COLS + col
        return if (isFarmableSlot(slot, hox, hoz, box, boz)) slot else null
    }

    fun isInsideHouse(
        wx: Float,
        wz: Float,
        hox: Float = activeHouseOffsetX,
        hoz: Float = activeHouseOffsetZ
    ): Boolean =
        (wx - hox) in HOUSE_MIN_X..HOUSE_MAX_X && (wz - hoz) in HOUSE_MIN_Z..HOUSE_MAX_Z

    fun isInsideBarn(
        wx: Float,
        wz: Float,
        box: Float = activeBarnOffsetX,
        boz: Float = activeBarnOffsetZ
    ): Boolean =
        (wx - box) in BARN_MIN_X..BARN_MAX_X && (wz - boz) in BARN_MIN_Z..BARN_MAX_Z

    fun zoneAt(
        wx: Float,
        wz: Float,
        hox: Float = activeHouseOffsetX,
        hoz: Float = activeHouseOffsetZ,
        box: Float = activeBarnOffsetX,
        boz: Float = activeBarnOffsetZ
    ): String = when {
        isInsideHouse(wx, wz, hox, hoz) -> "house"
        isInsideBarn(wx, wz, box, boz) -> "barn"
        else -> "garden"
    }

    fun zoneAtFloor(
        wx: Float,
        wz: Float,
        floor: Int = 1,
        hox: Float = activeHouseOffsetX,
        hoz: Float = activeHouseOffsetZ,
        box: Float = activeBarnOffsetX,
        boz: Float = activeBarnOffsetZ
    ): String {
        if (floor >= 2) {
            val gx = kotlin.math.floor(wx).toInt()
            val gz = kotlin.math.floor(wz).toInt()
            if (isInsideHouse(wx, wz, hox, hoz) ||
                (gx to gz) in activeHouseF2Cells ||
                (gx to gz) in activeConcreteCells
            ) {
                return "house"
            }
        }
        return zoneAt(wx, wz, hox, hoz, box, boz)
    }

    fun allowedZonesForProp(accessoryId: String): Set<String> = when (accessoryId) {
        "fireplace", "tv_stand", "cozy_sofa", "coffee_table",
        "double_bed", "wardrobe", "kitchen_counter", "kitchen_water_barrel",
        "bathroom_sink", "toilet", "bathtub",
        "rug_living", "rug_bedroom", "rug_bathroom",
        "nightstand", "wall_art_botanical", "wall_art_landscape",
        "bathroom_mirror", "shower_head", "towel_shelf",
        "retro_fridge", "upper_cabinet", "range_hood", "bookshelf",
        "kitchen_chair", "light_switch", "curtain", "dining_table", "kitchen_bar" -> setOf("house")
        "straight_stairs", "u_turn_stairs", "climb_ladder" -> setOf("house", "garden")
        "hay_bale", "water_trough", "corner_feed_bowl", "corner_water_bowl" -> setOf("barn", "garden")
        "woodshed", "garden_water_barrel" -> setOf("garden")
        // Pending-license prepared packs: house kitchen/furniture/bedroom props stay indoors.
        else -> com.example.data.model.PendingPackCatalog.zoneForProp(accessoryId)?.let { setOf(it) }
            ?: com.example.data.model.InteriorCc0PackCatalog.zoneForProp(accessoryId)?.let { setOf(it) }
            ?: setOf("garden")
    }

    fun isZoneAllowedForProp(accessoryId: String, targetZone: String): Boolean =
        targetZone in allowedZonesForProp(accessoryId)

    fun zoneRejectionMessage(propName: String, accessoryId: String, targetZone: String): String {
        val allowed = allowedZonesForProp(accessoryId)
        return when {
            allowed == setOf("house") -> "$propName yalnızca evin içine yerleştirilebilir."
            targetZone == "house" -> "$propName evin içine yerleştirilemez."
            targetZone == "barn" -> "$propName ahırın içine yerleştirilemez."
            else -> "$propName buraya yerleştirilemez."
        }
    }

    fun isOnRug(
        wx: Float,
        wz: Float,
        hox: Float = activeHouseOffsetX,
        hoz: Float = activeHouseOffsetZ
    ): Boolean =
        (if (activeHouseHasHall) HALL_RUG_RECTS else RUG_RECTS).any {
            kotlin.math.abs((wx - hox) - it.cx) <= it.hw && kotlin.math.abs((wz - hoz) - it.cz) <= it.hd
        }

    fun floorYAt(
        wx: Float,
        wz: Float,
        hasConcreteFloor: Boolean = false,
        hox: Float = activeHouseOffsetX,
        hoz: Float = activeHouseOffsetZ,
        box: Float = activeBarnOffsetX,
        boz: Float = activeBarnOffsetZ
    ): Float {
        val gx = kotlin.math.floor(wx).toInt()
        val gz = kotlin.math.floor(wz).toInt()
        return when {
            "${gx}_${gz}" in removedFloorCells -> 0f
            isInsideHouse(wx, wz, hox, hoz) -> HOUSE_FLOOR_Y + (if (isOnRug(wx, wz, hox, hoz)) RUG_TOP_OFFSET else 0.0f)
            hasConcreteFloor || (gx to gz) in activeConcreteCells -> HOUSE_FLOOR_Y
            isInsideBarn(wx, wz, box, boz) -> BARN_FLOOR_Y
            else -> 0.0f
        }
    }

    fun decorFloorY(
        decor: com.example.data.model.GardenDecor,
        hox: Float = activeHouseOffsetX,
        hoz: Float = activeHouseOffsetZ
    ): Float {
        val wx = normToWorldX(decor.posX)
        val wz = normToWorldZ(decor.posY)
        return if (decor.floorLevel >= 2) {
            floorBaseY(decor.floorLevel, isPointOnHouseFloor2(wx, wz, hox, hoz) || decor.zone == "house", wx, wz)
        } else {
            floorYAt(wx, wz, hox = hox, hoz = hoz)
        }
    }

    fun roomAt(
        wx: Float,
        wz: Float,
        hox: Float = activeHouseOffsetX,
        hoz: Float = activeHouseOffsetZ,
        hasHall: Boolean = activeHouseHasHall
    ): String? {
        if (!isInsideHouse(wx, wz, hox, hoz)) return null
        val lx = wx - hox
        val lz = wz - hoz
        return when {
            hasHall && lx >= HALL_MIN_X && lx < HALL_MAX_X -> "hallway"
            lx < HOUSE_MID_X && lz >= HOUSE_MID_Z -> "living"
            lx < HOUSE_MID_X && lz < HOUSE_MID_Z -> "bedroom"
            lx >= HOUSE_MID_X && lz >= HOUSE_MID_Z -> "kitchen"
            else -> "bathroom"
        }
    }

    fun cutawayWallHeight(id: String, mode: String, yaw: Float): Float {
        if (mode == "full_cutaway") return 0.18f
        if (mode == "open") return 0.42f
        if (mode != "cutaway") return WALL_HEIGHT
        val rad = Math.toRadians(yaw.toDouble())
        val x = kotlin.math.sin(rad); val z = kotlin.math.cos(rad)
        return when {
            id.startsWith("hw_south") && z > 0.25 -> 0.18f
            id.startsWith("hw_north") && z < -0.25 -> 0.18f
            id.startsWith("hw_east") && x > 0.25 -> 0.18f
            id.startsWith("hw_west") && x < -0.25 -> 0.18f
            id.startsWith("hw_mid_h") -> 0.52f
            id.startsWith("hw_mid_v") -> 0.85f
            else -> WALL_HEIGHT
        }
    }

    /** Compute front-facing custom walls from each connected structure per floor, honoring each wall's custom height. */
    fun customCutawayHeights(walls: List<com.example.data.model.HouseWallSegment>, mode: String, yaw: Float): Map<String, Float> {
        val structural = walls.filterNot { it.isOutdoorBarrier }
        val heights = mutableMapOf<String, Float>()
        for (barrier in walls.filter { it.isOutdoorBarrier }) {
            heights[barrier.id] = com.example.data.model.HouseWallSegment.naturalHeightForStyle(barrier.style)
        }
        if (mode != "cutaway") {
            for (w in structural) {
                val baseH = if (mode == "closed") w.height.coerceIn(1.2f, 4.6f) else cutawayWallHeight(w.id, mode, yaw)
                heights[w.id] = baseH
            }
            return heights
        }
        for (wall in structural.filter { it.id.startsWith("hw_") }) {
            val base = cutawayWallHeight(wall.id, mode, yaw)
            heights[wall.id] = if (base >= WALL_HEIGHT - 0.05f) wall.height.coerceIn(1.2f, 4.6f) else base
        }
        for (floorLevel in 1..com.example.data.model.MAX_HOUSE_FLOORS) {
            val allOnFloor = structural.filter { it.floor.coerceIn(1, com.example.data.model.MAX_HOUSE_FLOORS) == floorLevel }
            if (allOnFloor.none { !it.id.startsWith("hw_") }) continue
            val includeSeed = floorLevel == 1 && allOnFloor.none { it.id.startsWith("hw_") }
            val topoHeights = FarmWallTopology.cutawayHeightsForFloor(
                walls = allOnFloor,
                floor = floorLevel,
                yaw = yaw,
                includeBaseHouseSeed = includeSeed,
                hox = activeHouseOffsetX,
                hoz = activeHouseOffsetZ
            )
            for (wall in allOnFloor) {
                if (!wall.id.startsWith("hw_")) {
                    topoHeights[wall.id]?.let { heights[wall.id] = it }
                }
            }
        }
        return heights
    }

    /**
     * Returns true if `(wx, wz)` sits cleanly on a walkable Floor-2 slab cell
     * (main house footprint or any placed Floor-2 override tile).
     */
    fun isWalkableOnFloor2(
        wx: Float,
        wz: Float,
        floorOverrides: List<com.example.data.model.HouseFloorOverride>,
        hox: Float = activeHouseOffsetX,
        hoz: Float = activeHouseOffsetZ
    ): Boolean {
        val gx = kotlin.math.floor(wx).toInt()
        val gz = kotlin.math.floor(wz).toInt()
        if (floorOverrides.any {
                it.floor >= 2 && it.gx == gx && it.gz == gz && it.styleId != com.example.data.model.REMOVED_FLOOR_STYLE
            }
        ) {
            return true
        }
        // Treat base house interior as walkable only if any Floor-2 slab exists over the house
        val hasHouseSlab = floorOverrides.any {
            it.floor >= 2 && it.styleId != com.example.data.model.REMOVED_FLOOR_STYLE &&
                isInsideHouse(it.gx + 0.5f, it.gz + 0.5f, hox, hoz)
        }
        return hasHouseSlab && isInsideHouse(wx, wz, hox, hoz)
    }

    /**
     * Clamps a Floor-2 avatar step to the nearest walkable Floor-2 slab edge so characters
     * can never walk off the building into mid-air.
     */
    fun clampToFloor2Walkable(
        wx: Float,
        wz: Float,
        radius: Float,
        floorOverrides: List<com.example.data.model.HouseFloorOverride>,
        hox: Float = activeHouseOffsetX,
        hoz: Float = activeHouseOffsetZ
    ): Point2D {
        val activeCells = HashSet<Pair<Int, Int>>()
        var hasHouseSlab = false
        for (ov in floorOverrides) {
            if (ov.floor >= 2 && ov.styleId != com.example.data.model.REMOVED_FLOOR_STYLE) {
                activeCells.add(ov.gx to ov.gz)
                if (isInsideHouse(ov.gx + 0.5f, ov.gz + 0.5f, hox, hoz)) hasHouseSlab = true
            }
        }
        if (activeCells.isEmpty()) return Point2D(wx, wz)
        fun isValid(x: Float, z: Float): Boolean {
            val gx = kotlin.math.floor(x).toInt()
            val gz = kotlin.math.floor(z).toInt()
            if ((gx to gz) in activeCells) return true
            return hasHouseSlab && isInsideHouse(x, z, hox, hoz)
        }
        if (isValid(wx, wz)) return Point2D(wx, wz)
        val margin = radius.coerceIn(0.08f, 0.35f)
        var bestX = wx
        var bestZ = wz
        var bestD2 = Float.MAX_VALUE
        for ((gx, gz) in activeCells) {
            val cx = wx.coerceIn(gx + margin, gx + 1f - margin)
            val cz = wz.coerceIn(gz + margin, gz + 1f - margin)
            val d2 = (cx - wx) * (cx - wx) + (cz - wz) * (cz - wz)
            if (d2 < bestD2) {
                bestD2 = d2
                bestX = cx
                bestZ = cz
            }
        }
        if (hasHouseSlab) {
            val cx = wx.coerceIn(HOUSE_MIN_X + hox + margin, HOUSE_MAX_X + hox - margin)
            val cz = wz.coerceIn(HOUSE_MIN_Z + hoz + margin, HOUSE_MAX_Z + hoz - margin)
            val d2 = (cx - wx) * (cx - wx) + (cz - wz) * (cz - wz)
            if (d2 < bestD2) {
                bestX = cx
                bestZ = cz
            }
        }
        return Point2D(bestX, bestZ)
    }

    /**
     * Picks the closest cushion X-offset on a sofa (`cozy_sofa`) or side X-offset on a bed (`double_bed`)
     * from a world-space tap point, falling back to partner-aware default when hit coords are NaN.
     */
    fun pickClosestSeatOffsetX(
        decor: com.example.data.model.GardenDecor,
        hitWorldX: Float,
        hitWorldZ: Float,
        fallbackOffset: Float
    ): Float {
        if (!hitWorldX.isFinite() || !hitWorldZ.isFinite()) return fallbackOffset
        val dcx = normToWorldX(decor.posX)
        val dcz = normToWorldZ(decor.posY)
        val rad = Math.toRadians(decor.rotationDeg)
        val cosR = kotlin.math.cos(rad).toFloat()
        val sinR = kotlin.math.sin(rad).toFloat()
        val dx = hitWorldX - dcx
        val dz = hitWorldZ - dcz
        val rawLocalX = dx * cosR - dz * sinR
        val localX = if (decor.flipX) -rawLocalX else rawLocalX
        val (leftX, rightX) = when (decor.accessoryId) {
            "cozy_sofa" -> cozySofaSeatOffsetsX(decor)
            "double_bed" -> -0.46f to 0.46f
            else -> return fallbackOffset
        }
        return if (abs(localX - leftX) <= abs(localX - rightX)) leftX else rightX
    }

    fun defaultHouseRoof(hox: Float, hoz: Float) = com.example.data.model.CustomRoofSpec(
        id = com.example.data.model.BASE_HOUSE_ROOF_ID,
        minX = HOUSE_MIN_X + hox, maxX = HOUSE_MAX_X + hox,
        minZ = HOUSE_MIN_Z + hoz, maxZ = HOUSE_MAX_Z + hoz
    )

    fun effectiveRoofs(raw: List<String>, hox: Float, hoz: Float): List<com.example.data.model.CustomRoofSpec> {
        val stored = raw.mapNotNull { com.example.data.model.CustomRoofSpec.decode(it) }
        return (if (stored.any { it.id == com.example.data.model.BASE_HOUSE_ROOF_ID }) stored
            else listOf(defaultHouseRoof(hox, hoz)) + stored).filter { it.style != "none" }
    }

    fun defaultFloorStyle(gx: Int, gz: Int, hox: Float, hoz: Float,
        floorStyles: Map<String, String>, hasHall: Boolean = activeHouseHasHall): String? {
        val x0 = maxOf(gx.toFloat(), HOUSE_MIN_X + hox)
        val x1 = minOf(gx + 1f, HOUSE_MAX_X + hox)
        val z0 = maxOf(gz.toFloat(), HOUSE_MIN_Z + hoz)
        val z1 = minOf(gz + 1f, HOUSE_MAX_Z + hoz)
        if (x1 <= x0 || z1 <= z0) return null
        val room = roomAt((x0 + x1) / 2f, (z0 + z1) / 2f, hox, hoz, hasHall) ?: return null
        return floorStyles[room] ?: com.example.data.model.FarmLifeCatalog.defaultRoomFloors[room]
    }

    fun screenToRay(
        sx: Float,
        sy: Float,
        viewportW: Int,
        viewportH: Int,
        invVPMatrix: FloatArray
    ): Ray3D? {
        if (viewportW <= 0 || viewportH <= 0) return null
        val ndcX = (2f * sx / viewportW.toFloat()) - 1f
        val ndcY = 1f - (2f * sy / viewportH.toFloat())
        val near = floatArrayOf(ndcX, ndcY, -1f, 1f)
        val far = floatArrayOf(ndcX, ndcY, 1f, 1f)
        val nearW = FloatArray(4)
        val farW = FloatArray(4)
        Matrix.multiplyMV(nearW, 0, invVPMatrix, 0, near, 0)
        Matrix.multiplyMV(farW, 0, invVPMatrix, 0, far, 0)
        if (abs(nearW[3]) < 1e-6f || abs(farW[3]) < 1e-6f) return null
        val o = Vec3(nearW[0] / nearW[3], nearW[1] / nearW[3], nearW[2] / nearW[3])
        val f = Vec3(farW[0] / farW[3], farW[1] / farW[3], farW[2] / farW[3])
        return Ray3D(o, (f - o).normalized())
    }

    fun intersectRayPlaneY(ray: Ray3D, planeY: Float): Vec3? {
        if (abs(ray.dir.y) < 1e-5f) return null
        val t = (planeY - ray.origin.y) / ray.dir.y
        if (t < 0f) return null
        return ray.origin + ray.dir * t
    }

    fun intersectRayAABB(
        ray: Ray3D,
        minX: Float, minY: Float, minZ: Float,
        maxX: Float, maxY: Float, maxZ: Float
    ): Float? {
        var tMin = 0f
        var tMax = 1000f
        fun slab(o: Float, d: Float, mn: Float, mx: Float): Boolean {
            if (abs(d) < 1e-6f) return o in mn..mx
            var t1 = (mn - o) / d
            var t2 = (mx - o) / d
            if (t1 > t2) {
                val tmp = t1; t1 = t2; t2 = tmp
            }
            tMin = max(tMin, t1)
            tMax = min(tMax, t2)
            return tMin <= tMax
        }
        if (!slab(ray.origin.x, ray.dir.x, minX, maxX)) return null
        if (!slab(ray.origin.y, ray.dir.y, minY, maxY)) return null
        if (!slab(ray.origin.z, ray.dir.z, minZ, maxZ)) return null
        return tMin
    }

    /**
     * Normalizes an angle in degrees to [-180, 180].
     */
    fun normalizeYawDeg(deg: Float): Float {
        var a = deg % 360f
        if (a > 180f) a -= 360f
        if (a < -180f) a += 360f
        return a
    }

    /**
     * Shortest signed angular delta from current yaw to target yaw in [-180, 180].
     */
    fun shortestYawDelta(fromDeg: Float, toDeg: Float): Float =
        normalizeYawDeg(toDeg - fromDeg)

    /**
     * Computes exact world position & facing yaw for an interaction slot defined in the
     * furniture's local space (+Z = front face, -Z = back/headboard/cistern/wall side).
     * Uses the exact same right-handed Y-axis rotation as Matrix.rotateM(..., deg, 0, 1, 0).
     */
    fun interactionAnchor(
        decor: com.example.data.model.GardenDecor,
        localX: Float,
        localZ: Float,
        yawOffsetDeg: Float = 0f
    ): InteractionAnchor {
        val baseWx = normToWorldX(decor.posX)
        val baseWz = normToWorldZ(decor.posY)
        val rad = Math.toRadians(decor.rotationDeg)
        val cosR = kotlin.math.cos(rad).toFloat()
        val sinR = kotlin.math.sin(rad).toFloat()
        val s = decor.scale.toFloat().coerceIn(0.45f, 2.0f)
        val spec = com.example.data.model.ModelCustomSpec.decode(decor.customSpec).clampedTo(com.example.data.model.ModelCustomizationCatalog.capabilityForDecor(decor.accessoryId))
        val lx = (if (decor.flipX) -localX else localX) * s * spec.widthScale
        val lz = localZ * s * spec.depthScale
        val wx = baseWx + lx * cosR + lz * sinR
        val wz = baseWz - lx * sinR + lz * cosR
        val yawDeg = normalizeYawDeg(decor.rotationDeg.toFloat() + yawOffsetDeg)
        return InteractionAnchor(wx, wz, yawDeg)
    }

    /**
     * Local X coordinate of the stove burner center on `kitchen_counter`, shared by mesh rendering,
     * the ready-meal orb projection, and avatar interaction anchors.
     */
    fun kitchenCounterStoveOffsetX(lvl: Int, ws: Float = 1f): Float {
        val safeLvl = lvl.coerceIn(1, 3)
        val w = (2.48f + (safeLvl - 1) * 0.24f) * ws
        val sinkX = (w * 0.28f).coerceIn(-w * 0.2f, w * 0.5f - 0.48f)
        val sinkW = 0.70f.coerceAtMost(w * 0.38f)
        return (-w * 0.25f).coerceIn(-w * 0.5f + 0.46f, sinkX - sinkW * 0.5f - 0.48f)
    }

    /**
     * Standing anchor that scales the furniture's own footprint (`halfDepth * depthScale`) while
     * keeping human standing `clearance` constant so narrowed/deepened furniture stays reachable.
     */
    fun standingInteractionAnchor(
        decor: com.example.data.model.GardenDecor,
        localX: Float,
        halfDepth: Float,
        clearance: Float,
        yawOffsetDeg: Float = 180f,
        scaleLocalX: Boolean = false
    ): InteractionAnchor {
        val baseWx = normToWorldX(decor.posX)
        val baseWz = normToWorldZ(decor.posY)
        val rad = Math.toRadians(decor.rotationDeg)
        val cosR = kotlin.math.cos(rad).toFloat()
        val sinR = kotlin.math.sin(rad).toFloat()
        val s = decor.scale.toFloat().coerceIn(0.45f, 2.0f)
        val cap = com.example.data.model.ModelCustomizationCatalog.capabilityForDecor(decor.accessoryId)
        val spec = com.example.data.model.ModelCustomSpec.decode(decor.customSpec).clampedTo(cap)
        val effLocalX = if (scaleLocalX) localX * spec.widthScale else localX
        val lx = (if (decor.flipX) -effLocalX else effLocalX) * s
        val lz = (halfDepth * spec.depthScale + clearance) * s
        val wx = baseWx + lx * cosR + lz * sinR
        val wz = baseWz - lx * sinR + lz * cosR
        val yawDeg = normalizeYawDeg(decor.rotationDeg.toFloat() + yawOffsetDeg)
        return InteractionAnchor(wx, wz, yawDeg)
    }

    /**
     * Returns the correct avatar yaw for an ongoing action near a piece of furniture.
     */
    fun facingYawForDecorAction(decor: com.example.data.model.GardenDecor, action: String): Float =
        when (action) {
            "sit_bench" -> if (decor.accessoryId == "kitchen_bar") {
                normalizeYawDeg(decor.rotationDeg.toFloat() + 180f)
            } else {
                normalizeYawDeg(decor.rotationDeg.toFloat())
            }
            "cozy_tv", "sit_sofa", "sit_gazebo", "sit_patio", "sit_toilet", "sleep" -> normalizeYawDeg(decor.rotationDeg.toFloat())
            "bath" -> normalizeYawDeg(decor.rotationDeg.toFloat() + 90f)
            "warm_fire", "cook", "wash", "tea", "harvest_tree", "watch_tv",
            "draw_water", "tend_prop", "watch_birds", "inspect_prop",
            "restock_hay", "fill_trough", "open_wardrobe", "fill_barrel",
            "take_wood", "fill_corner_bowl", "chop_tree" -> normalizeYawDeg(decor.rotationDeg.toFloat() + 180f)
            else -> normalizeYawDeg(decor.rotationDeg.toFloat() + 180f)
        }

    /**
     * Resolves local-to-world placement adjustment for interactive furniture poses.
     * Skinned `LayToIdle` (t=0) rests on local Y≈-0.091m with skull crown at Z≈-1.086m,
     * so sleeping on a `double_bed` or `sleep_mat` lifts onto top of the mattress and
     * shifts along local `+Z` toward the pillow center instead of clipping into the headboard.
     */
    fun computeFurniturePoseOffset(
        items: List<com.example.data.model.GardenDecor>,
        x: Float,
        z: Float,
        action: String,
        forSkinnedAvatar: Boolean = true
    ): Vec3 {
        val types = when (action) {
            "sit_sofa", "cozy_tv", "pull_blanket" -> setOf("cozy_sofa")
            // Yeni Paket Faz 3 — GLB-native sandalye/tabure/bank ailesi sit_bench akışına bağlanır.
            "sit_bench" -> setOf("bench", "kitchen_chair", "kitchen_bar") +
                com.example.data.model.SeatingFurnitureCatalog.idsIn(com.example.data.model.SeatingFurnitureFamily.CHAIR)
            "sit_patio" -> setOf("patio_sofa_set", "lounge_set")
            "sit_gazebo" -> setOf("gazebo")
            "sit_toilet" -> setOf("toilet")
            // Yeni Paket Faz 3 — GLB-native yatak ailesi sleep/bed_sleep/pull_quilt akışına bağlanır.
            "sleep", "bed_sleep", "pull_quilt" -> setOf("double_bed", "sleep_mat") +
                com.example.data.model.SeatingFurnitureCatalog.idsIn(com.example.data.model.SeatingFurnitureFamily.BED)
            "bath" -> setOf("bathtub")
            else -> return Vec3(0f, 0f, 0f)
        }
        val item = items.filter { it.accessoryId in types }.minByOrNull {
            val dx = normToWorldX(it.posX) - x
            val dz = normToWorldZ(it.posY) - z
            dx * dx + dz * dz
        } ?: return Vec3(0f, 0f, 0f)
        val cap = com.example.data.model.ModelCustomizationCatalog.capabilityForDecor(item.accessoryId)
        val spec = com.example.data.model.ModelCustomSpec.decode(item.customSpec).clampedTo(cap)
        val scale = item.scale.toFloat().coerceIn(0.45f, 2f)
        val ls = spec.legHeightScale
        val ds = spec.depthScale
        val distance = kotlin.math.hypot(normToWorldX(item.posX) - x, normToWorldZ(item.posY) - z)
        val colBox = decorCollisionBox(item)
        val maxReach = if (colBox != null) {
            kotlin.math.hypot(colBox.maxX - colBox.minX, colBox.maxZ - colBox.minZ) * 0.55f + 0.55f
        } else {
            maxOf(cap.refWidth * spec.widthScale, cap.refDepth * ds) * scale * 0.65f + 0.5f
        }
        if (distance > maxReach) return Vec3(0f, 0f, 0f)

        if (forSkinnedAvatar && action in setOf("sleep", "bed_sleep", "pull_quilt")) {
            val mattressSurface: Float
            val localShiftZ: Float
            when (item.accessoryId) {
                "double_bed" -> {
                    mattressSurface = (0.62f + 0.28f * (ls - 1f)) * scale + 0.045f
                    localShiftZ = 0.20f * ds * scale
                }
                "sleep_mat" -> {
                    mattressSurface = 0.113f * scale + 0.09f
                    localShiftZ = 0.22f * ds * scale
                }
                else -> {
                    // Yeni Paket Faz 3 — GLB-native yataklar (bed_double, uhi_bed_king,
                    // bed, bedroll...): mattress üstü = katalog yüksekliği × 0.82
                    // (clamp'li); yastığa kayma parametrik double_bed'ininkinden hafif.
                    if (com.example.data.model.SeatingFurnitureCatalog.familyFor(item.accessoryId) !=
                        com.example.data.model.SeatingFurnitureFamily.BED
                    ) {
                        return Vec3(0f, 0f, 0f)
                    }
                    mattressSurface = com.example.data.model.SeatingFurnitureCatalog
                        .bedSurfaceMeters(item.accessoryId, cap.refHeight) * scale + 0.045f
                    localShiftZ = 0.15f * ds * scale
                }
            }
            val rad = Math.toRadians(item.rotationDeg)
            val sn = kotlin.math.sin(rad).toFloat()
            val cs = kotlin.math.cos(rad).toFloat()
            return Vec3(localShiftZ * sn, mattressSurface, localShiftZ * cs)
        }

        val (surface, originalHip, fwdOffset) = when (item.accessoryId) {
            "cozy_sofa" -> Triple(0.59f + 0.18f * (ls - 1f) + 0.085f, 0.57f, 0.16f * ds)
            "kitchen_chair" -> Triple(0.46f * ls + 0.10f + 0.080f, 0.54f, 0.09f * ds)
            "kitchen_bar" -> {
                val baseH = 0.94f * spec.heightScale
                val stoolH = (baseH - 0.28f).coerceAtLeast(0.34f)
                Triple(stoolH + 0.085f, 0.54f, 0.08f * ds)
            }
            "bench" -> Triple(0.46f * ls + 0.07f + 0.080f, 0.54f, 0.10f * ds)
            "patio_sofa_set" -> Triple(0.51f + 0.06f * (ls - 1f) + 0.085f, 0.54f, 0.14f * ds)
            "lounge_set" -> Triple((0.32f + 0.34f * (ls - 1f)).coerceAtLeast(0.18f) + 0.20f + 0.080f, 0.54f, 0.14f * ds)
            "gazebo" -> Triple(0.52f + 0.10f * (ls - 1f) + 0.080f, 0.54f, 0.10f * ds)
            "toilet" -> Triple(0.46f + 0.06f * (ls - 1f) + 0.085f, 0.54f, 0.12f * ds)
            "double_bed" -> Triple(0.62f + 0.28f * (ls - 1f), 0.62f, 0f)
            "bathtub" -> Triple(0.28f + 0.12f * (ls - 1f), if (forSkinnedAvatar) 0.56f else 0.28f, 0f)
            else -> {
                // Yeni Paket Faz 3 — GLB-native kanepe/sandalye/tabure: oturma yüzeyi
                // aile sabiti (SEAT 0.42 / CHAIR 0.45 m) + parametric konvansiyon ofseti;
                // net kalça yükseltmesi parametric bench/kitchen_chair ile aynı bantta.
                val fam = com.example.data.model.SeatingFurnitureCatalog.familyFor(item.accessoryId)
                if (fam == com.example.data.model.SeatingFurnitureFamily.SEAT ||
                    fam == com.example.data.model.SeatingFurnitureFamily.CHAIR
                ) {
                    Triple(
                        com.example.data.model.SeatingFurnitureCatalog.seatSurfaceMeters(fam) + 0.20f,
                        0.54f,
                        0.10f * ds
                    )
                } else {
                    return Vec3(0f, 0f, 0f)
                }
            }
        }
        val forward = if (forSkinnedAvatar && fwdOffset != 0f) {
            val rad = Math.toRadians(item.rotationDeg)
            val sn = kotlin.math.sin(rad).toFloat()
            val cs = kotlin.math.cos(rad).toFloat()
            Vec3(fwdOffset * scale * sn, 0f, fwdOffset * scale * cs)
        } else Vec3(0f, 0f, 0f)
        return Vec3(forward.x, surface * scale - originalHip, forward.z)
    }

    /**
     * Aligns avatar standing anchor so the working tip of each hand tool (`pickaxe`, `rake`,
     * `watering_can`, `broom`, `shovel`, `axe`) lands directly over the target center!
     */
    fun toolActionStandAnchor(
        targetX: Float,
        targetZ: Float,
        tool: String,
        avatarX: Float,
        avatarZ: Float
    ): InteractionAnchor {
        val reachDist = when (tool) {
            "dig", "pickaxe" -> 0.88f
            "rake" -> 0.92f
            "water", "watering_can" -> 0.82f
            "sweep", "clean_mess", "broom" -> 0.78f
            "shovel" -> 0.86f
            "chop", "axe" -> 1.02f
            "draw_water" -> 1.08f
            else -> 0.82f
        }
        val dx = avatarX - targetX
        val dz = avatarZ - targetZ
        val len = sqrt(dx * dx + dz * dz)
        val nx = if (len > 0.05f) dx / len else 0f
        val nz = if (len > 0.05f) dz / len else 1f
        val standX = (targetX + nx * reachDist).coerceIn(-25.6f, 13.8f)
        val standZ = (targetZ + nz * reachDist).coerceIn(-12.4f, 12.6f)
        val faceTargetYaw = (kotlin.math.atan2((targetX - standX).toDouble(), (targetZ - standZ).toDouble()) * 180.0 / kotlin.math.PI).toFloat()
        return InteractionAnchor(standX, standZ, normalizeYawDeg(faceTargetYaw))
    }

    data class ModularSofaLayout(
        val totalWidth: Float,
        val innerWidth: Float,
        val armWidth: Float,
        val cushionCount: Int,
        val cushionStep: Float,
        val cushionWidth: Float,
        val cushionCentersX: List<Float>,
        val pillowCentersX: List<Float>,
        val supportLegXs: List<Float>
    )

    fun modularSofaLayout(
        baseWidth: Float,
        armWidth: Float,
        widthScale: Float = 1f,
        idealCushionWidth: Float = 0.72f,
        minCushions: Int = 2,
        maxCushions: Int = 12
    ): ModularSofaLayout {
        val w = (baseWidth * widthScale.coerceAtLeast(0.45f)).coerceAtLeast(armWidth * 2f + 0.56f)
        val innerW = (w - 2f * armWidth).coerceAtLeast(0.56f)
        val cushionCount = (innerW / idealCushionWidth).roundToInt().coerceIn(minCushions, maxCushions)
        val step = innerW / cushionCount
        val cW = (step - 0.025f).coerceAtLeast(0.28f)
        val centers = List(cushionCount) { i -> -innerW * 0.5f + step * (i + 0.5f) }

        val pillowCount = (innerW / 0.85f).roundToInt().coerceIn(2, 6)
        val pMargin = 0.18f.coerceAtMost(innerW * 0.35f)
        val pSpan = (innerW - 2f * pMargin).coerceAtLeast(0f)
        val pillows = if (pillowCount <= 1 || pSpan <= 0.02f) {
            listOf(0f)
        } else {
            List(pillowCount) { i -> -pSpan * 0.5f + pSpan * (i.toFloat() / (pillowCount - 1)) }
        }

        val edgeLegX = (w * 0.5f - 0.11f).coerceAtLeast(0.2f)
        val midLegs = if (w < 2.85f) 0 else ((w - 1.4f) / 1.55f).toInt().coerceIn(1, 4)
        val legXs = ArrayList<Float>(2 + midLegs)
        legXs.add(-edgeLegX)
        if (midLegs > 0) {
            val legSpan = 2f * edgeLegX
            for (k in 1..midLegs) {
                legXs.add(-edgeLegX + legSpan * (k.toFloat() / (midLegs + 1)))
            }
        }
        legXs.add(edgeLegX)

        return ModularSofaLayout(
            totalWidth = w,
            innerWidth = innerW,
            armWidth = armWidth,
            cushionCount = cushionCount,
            cushionStep = step,
            cushionWidth = cW,
            cushionCentersX = centers,
            pillowCentersX = pillows,
            supportLegXs = legXs
        )
    }

    fun cozySofaLayout(lvl: Int, widthScale: Float): ModularSofaLayout {
        val baseW = 2.08f + (lvl.coerceIn(1, 3) - 1) * 0.22f
        return modularSofaLayout(
            baseWidth = baseW,
            armWidth = 0.22f,
            widthScale = widthScale,
            idealCushionWidth = 0.72f,
            minCushions = 2,
            maxCushions = 12
        )
    }

    /** Two primary cushion centers in pre-scale local meters (matching buildSofa coordinates). */
    fun cozySofaSeatLocalCenters(decor: com.example.data.model.GardenDecor): Pair<Float, Float> {
        val lvl = decor.level.toInt().coerceIn(1, 3)
        val cap = com.example.data.model.ModelCustomizationCatalog.capabilityForDecor(decor.accessoryId)
        val spec = com.example.data.model.ModelCustomSpec.decode(decor.customSpec).clampedTo(cap)
        val layout = cozySofaLayout(lvl, spec.widthScale)
        val n = layout.cushionCount
        val leftIdx = ((n - 1) / 3).coerceIn(0, (n - 1).coerceAtLeast(0))
        val rightIdx = (n - 1 - leftIdx).coerceIn(leftIdx, n - 1)
        return layout.cushionCentersX[leftIdx] to layout.cushionCentersX[rightIdx]
    }

    /** Normalized local-X offsets ready to pass directly into interactionAnchor(decor, offX, ...). */
    fun cozySofaSeatOffsetsX(decor: com.example.data.model.GardenDecor): Pair<Float, Float> {
        val cap = com.example.data.model.ModelCustomizationCatalog.capabilityForDecor(decor.accessoryId)
        val spec = com.example.data.model.ModelCustomSpec.decode(decor.customSpec).clampedTo(cap)
        val (lx, rx) = cozySofaSeatLocalCenters(decor)
        val ws = spec.widthScale.coerceAtLeast(0.45f)
        return (lx / ws) to (rx / ws)
    }

    fun patioSofaLayout(widthScale: Float): ModularSofaLayout = modularSofaLayout(
        baseWidth = 1.78f,
        armWidth = 0.18f,
        widthScale = widthScale,
        idealCushionWidth = 0.72f,
        minCushions = 2,
        maxCushions = 12
    )

    fun patioSofaSeatOffsetX(decor: com.example.data.model.GardenDecor): Float {
        val cap = com.example.data.model.ModelCustomizationCatalog.capabilityForDecor(decor.accessoryId)
        val spec = com.example.data.model.ModelCustomSpec.decode(decor.customSpec).clampedTo(cap)
        val ws = spec.widthScale.coerceAtLeast(0.45f)
        val layout = patioSofaLayout(ws)
        val sofaCenterX = -0.18f * ws
        val cX = sofaCenterX + layout.cushionCentersX.first()
        return cX / ws
    }

    fun benchSupportPositionsX(width: Float): List<Float> {
        val endX = (width * 0.5f - 0.14f).coerceAtLeast(0.25f)
        val count = (width / 1.25f).roundToInt().coerceIn(2, 6)
        return List(count) { i -> -endX + (2f * endX) * (i.toFloat() / (count - 1)) }
    }

    fun benchPicketPositionsX(width: Float): List<Float> {
        val span = (width - 0.42f).coerceAtLeast(0.4f)
        val count = (span / 0.44f).roundToInt().coerceIn(2, 16)
        return List(count) { i -> -span * 0.5f + span * (i.toFloat() / (count - 1)) }
    }

    fun benchSeatOffsetX(decor: com.example.data.model.GardenDecor): Float {
        val cap = com.example.data.model.ModelCustomizationCatalog.capabilityForDecor(decor.accessoryId)
        val spec = com.example.data.model.ModelCustomSpec.decode(decor.customSpec).clampedTo(cap)
        val lvl = decor.level.toInt().coerceIn(1, 3)
        val w = (1.72f + (lvl - 1) * 0.20f) * spec.widthScale
        return (-w * 0.22f) / spec.widthScale.coerceAtLeast(0.45f)
    }

    /** World offset from door center (cx, cz) to the free/handle tip of an animated door blade. */
    fun doorLeafTipWorldOffset(
        width: Float,
        progress: Float,
        rightHinged: Boolean,
        horizontal: Boolean
    ): Pair<Float, Float> {
        val p = progress.coerceIn(0f, 1f)
        val angleDeg = if (rightHinged) -p * 100f else p * 100f
        val rad = Math.toRadians(angleDeg.toDouble())
        val c = kotlin.math.cos(rad).toFloat()
        val s = kotlin.math.sin(rad).toFloat()
        val hingeSign = if (rightHinged) 1f else -1f
        // Local hinge at (hingeSign * w/2, 0); free tip at localX = -hingeSign * w relative to hinge.
        val lx = hingeSign * width * 0.5f + (-hingeSign * width) * c
        val lz = -(-hingeSign * width) * s
        // When !horizontal, buildAnimatedDoor applies rotateY(-90): (lx, lz) -> (-lz, lx)
        return if (horizontal) (lx to lz) else (-lz to lx)
    }

    // --- Real Wall Collision & Doorway Pathfinding (Single Source of Truth!) ---
    data class WallBox(val minX: Float, val maxX: Float, val minZ: Float, val maxZ: Float)
    data class Point2D(val x: Float, val z: Float)
    data class WallValidationResult(val valid: Boolean, val reason: String = "")

    // Canonical editable main farmhouse walls (seeded into houseWallsData on first edit/delete!)
    private val LEGACY_HOUSE_WALLS: List<com.example.data.model.HouseWallSegment> = listOf(
        // North (back) wall
        com.example.data.model.HouseWallSegment("hw_north_bed", HOUSE_MIN_X, HOUSE_MIN_Z, HOUSE_MID_X, HOUSE_MIN_Z, opening = "window", colorId = "sage", isExterior = true),
        com.example.data.model.HouseWallSegment("hw_north_bath", HOUSE_MID_X, HOUSE_MIN_Z, HOUSE_MAX_X, HOUSE_MIN_Z, opening = "window", colorId = "sky", isExterior = true),
        // West wall
        com.example.data.model.HouseWallSegment("hw_west_bed", HOUSE_MIN_X, HOUSE_MIN_Z, HOUSE_MIN_X, HOUSE_MID_Z, opening = "window", colorId = "sage", isExterior = true),
        com.example.data.model.HouseWallSegment("hw_west_living", HOUSE_MIN_X, HOUSE_MID_Z, HOUSE_MIN_X, HOUSE_MAX_Z, opening = "window", colorId = "cream", isExterior = true),
        // East wall
        com.example.data.model.HouseWallSegment("hw_east_bath", HOUSE_MAX_X, HOUSE_MIN_Z, HOUSE_MAX_X, HOUSE_MID_Z, opening = "none", colorId = "sky", isExterior = true),
        com.example.data.model.HouseWallSegment("hw_east_kitchen", HOUSE_MAX_X, HOUSE_MID_Z, HOUSE_MAX_X, HOUSE_MAX_Z, opening = "window", colorId = "warm_white", isExterior = true),
        // South (front) wall with front doorway placed in rightmost living-room corner beside hw_mid_v3
        com.example.data.model.HouseWallSegment("hw_south_left", HOUSE_MIN_X, HOUSE_MAX_Z, -4.85f, HOUSE_MAX_Z, opening = "window", colorId = "cream", isExterior = true),
        com.example.data.model.HouseWallSegment("hw_south_door", -4.85f, HOUSE_MAX_Z, -3.35f, HOUSE_MAX_Z, opening = "door", colorId = "cream", isExterior = true),
        com.example.data.model.HouseWallSegment("hw_south_right", -3.35f, HOUSE_MAX_Z, HOUSE_MAX_X, HOUSE_MAX_Z, opening = "window", colorId = "warm_white", isExterior = true),
        // Interior vertical divider (X = HOUSE_MID_X) with 2 open doorway gaps
        com.example.data.model.HouseWallSegment("hw_mid_v1", HOUSE_MID_X, HOUSE_MIN_Z, HOUSE_MID_X, -9.0f, opening = "none", colorId = "sage", isExterior = false),
        com.example.data.model.HouseWallSegment("hw_mid_v2", HOUSE_MID_X, -7.6f, HOUSE_MID_X, -4.6f, opening = "none", colorId = "cream", isExterior = false),
        com.example.data.model.HouseWallSegment("hw_mid_v3", HOUSE_MID_X, -3.2f, HOUSE_MID_X, HOUSE_MAX_Z, opening = "none", colorId = "cream", isExterior = false),
        // Interior horizontal divider (Z = HOUSE_MID_Z) with 2 open doorway gaps
        com.example.data.model.HouseWallSegment("hw_mid_h1", HOUSE_MIN_X, HOUSE_MID_Z, -7.5f, HOUSE_MID_Z, opening = "none", colorId = "sage", isExterior = false),
        com.example.data.model.HouseWallSegment("hw_mid_h2", -5.9f, HOUSE_MID_Z, -1.1f, HOUSE_MID_Z, opening = "none", colorId = "sky", isExterior = false),
        com.example.data.model.HouseWallSegment("hw_mid_h3", 0.6f, HOUSE_MID_Z, HOUSE_MAX_X, HOUSE_MID_Z, opening = "none", colorId = "warm_white", isExterior = false)
    )

    // The exterior footprint and entrance stay unchanged. Four internal doorways face a
    // 2 m hallway; no garden, roof or saved foundation coordinates need to be rescaled.
    val DEFAULT_HOUSE_WALLS: List<com.example.data.model.HouseWallSegment> =
        LEGACY_HOUSE_WALLS.filterNot { it.id.startsWith("hw_mid_") }.map {
            if (it.id == "hw_north_bed") it.copy(x1 = HALL_MIN_X) else it
        } + listOf(
            com.example.data.model.HouseWallSegment("hw_north_hall", HALL_MIN_X, HOUSE_MIN_Z, HALL_MAX_X, HOUSE_MIN_Z, opening = "none", colorId = "cream", isExterior = true),
            com.example.data.model.HouseWallSegment("hw_mid_v_hall_bed", HALL_MIN_X, HOUSE_MIN_Z, HALL_MIN_X, HOUSE_MID_Z, opening = "door", colorId = "cream", isExterior = false),
            com.example.data.model.HouseWallSegment("hw_mid_v_hall_living", HALL_MIN_X, HOUSE_MID_Z, HALL_MIN_X, HOUSE_MAX_Z, opening = "door", colorId = "cream", isExterior = false),
            com.example.data.model.HouseWallSegment("hw_mid_v_hall_bath", HALL_MAX_X, HOUSE_MIN_Z, HALL_MAX_X, HOUSE_MID_Z, opening = "door", colorId = "cream", isExterior = false),
            com.example.data.model.HouseWallSegment("hw_mid_v_hall_kitchen", HALL_MAX_X, HOUSE_MID_Z, HALL_MAX_X, HOUSE_MAX_Z, opening = "door", colorId = "cream", isExterior = false),
            com.example.data.model.HouseWallSegment("hw_mid_h1", HOUSE_MIN_X, HOUSE_MID_Z, HALL_MIN_X, HOUSE_MID_Z, opening = "none", colorId = "sage", isExterior = false),
            com.example.data.model.HouseWallSegment("hw_mid_h3", HALL_MAX_X, HOUSE_MID_Z, HOUSE_MAX_X, HOUSE_MID_Z, opening = "none", colorId = "warm_white", isExterior = false)
        )

    // Existing edited houses keep their own walls and their original floor regions.
    fun houseUsesHallLayout(rawWalls: List<String>): Boolean =
        com.example.data.model.BASE_WALLS_INIT_MARKER !in rawWalls ||
            rawWalls.any { raw ->
                raw.startsWith("hw_north_hall|") || raw.startsWith("hw_mid_v_hall_")
            }

    fun defaultRoomIdForHouseWall(wallId: String): String? = when (wallId) {
        "hw_north_bed", "hw_west_bed", "hw_mid_v1", "hw_mid_h1" -> "bedroom"
        "hw_north_bath", "hw_east_bath", "hw_mid_h2" -> "bathroom"
        "hw_west_living", "hw_south_left", "hw_south_door", "hw_mid_v2", "hw_mid_v3" -> "living"
        "hw_east_kitchen", "hw_south_right", "hw_mid_h3" -> "kitchen"
        "hw_north_hall", "hw_mid_v_hall_bed", "hw_mid_v_hall_living", "hw_mid_v_hall_bath", "hw_mid_v_hall_kitchen" -> "hallway"
        else -> null
    }

    /** Migrate only the unchanged default front segments (v1 or v2); preserve player-customized layouts. */
    fun relocateLegacyFrontDoor(walls: List<com.example.data.model.HouseWallSegment>): List<com.example.data.model.HouseWallSegment> {
        val left = walls.firstOrNull { it.id == "hw_south_left" } ?: return walls
        val door = walls.firstOrNull { it.id == "hw_south_door" } ?: return walls
        val right = walls.firstOrNull { it.id == "hw_south_right" } ?: return walls
        val ox = left.x0 - HOUSE_MIN_X
        fun close(a: Float, b: Float) = kotlin.math.abs(a - b) < 0.01f
        fun untouched(w: com.example.data.model.HouseWallSegment, kind: String) =
            w.effectiveOpenings.singleOrNull()?.let { it.kind == kind && close(it.offset, 0.5f) && it.customSpec.isBlank() && (kind == "door" || close(it.sillHeight, 1.15f)) } == true
        val isLegacyV1 = close(left.x1, -4.15f + ox) && close(door.x0, left.x1) && close(door.x1, -2.25f + ox) && close(right.x0, door.x1)
        val isLegacyV2 = close(left.x1, -6.75f + ox) && close(door.x0, left.x1) && close(door.x1, -4.85f + ox) && close(right.x0, door.x1)
        if ((!isLegacyV1 && !isLegacyV2) ||
            !close(right.x1, HOUSE_MAX_X + ox) ||
            !close(left.z0, left.z1) || !close(door.z0, left.z0) || !close(door.z1, left.z0) || !close(right.z0, left.z0) || !close(right.z1, left.z0) ||
            !untouched(left, "window") || !untouched(door, "door") || !untouched(right, "window")
        ) return walls
        return walls.map {
            when (it.id) {
                left.id -> it.copy(x1 = -4.85f + ox)
                door.id -> it.copy(x0 = -4.85f + ox, x1 = -3.35f + ox)
                right.id -> it.copy(x0 = -3.35f + ox)
                else -> it
            }
        }
    }

    fun shiftedDefaultHouseWalls(
        hox: Float = activeHouseOffsetX,
        hoz: Float = activeHouseOffsetZ,
        roomWallColors: Map<String, String> = emptyMap()
    ): List<com.example.data.model.HouseWallSegment> =
        DEFAULT_HOUSE_WALLS.map { seg ->
            val roomId = defaultRoomIdForHouseWall(seg.id)
            val resolvedColor = if (roomId != null) {
                roomWallColors[roomId]
                    ?: com.example.data.model.FarmLifeCatalog.defaultRoomWalls[roomId]
                    ?: seg.colorId
            } else seg.colorId
            seg.copy(
                x0 = seg.x0 + hox,
                z0 = seg.z0 + hoz,
                x1 = seg.x1 + hox,
                z1 = seg.z1 + hoz,
                colorId = resolvedColor
            )
        }

    const val BARN_WALL_HALF_THICKNESS = 0.13f

    /** Fixed structural barn walls (north/west/east; south face is open) exposed strictly for wall-decor anchoring. */
    val DEFAULT_BARN_WALLS: List<com.example.data.model.HouseWallSegment> = listOf(
        com.example.data.model.HouseWallSegment("bw_north", BARN_MIN_X, BARN_MIN_Z, BARN_MAX_X, BARN_MIN_Z, opening = "none", colorId = "barn_red", isExterior = true),
        com.example.data.model.HouseWallSegment("bw_west", BARN_MIN_X, BARN_MIN_Z, BARN_MIN_X, BARN_MAX_Z, opening = "none", colorId = "barn_red", isExterior = true),
        com.example.data.model.HouseWallSegment("bw_east", BARN_MAX_X, BARN_MIN_Z, BARN_MAX_X, BARN_MAX_Z, opening = "none", colorId = "barn_red", isExterior = true)
    )

    fun shiftedDefaultBarnWalls(
        box: Float = activeBarnOffsetX,
        boz: Float = activeBarnOffsetZ
    ): List<com.example.data.model.HouseWallSegment> =
        DEFAULT_BARN_WALLS.map { seg ->
            seg.copy(
                x0 = seg.x0 + box,
                z0 = seg.z0 + boz,
                x1 = seg.x1 + box,
                z1 = seg.z1 + boz
            )
        }

    /** Matches Farm3DWorldModels.buildBarn wall heights across roof modes, cutaway yaw, and customize focus. */
    fun barnFixedWallHeight(
        wallId: String,
        roofMode: String,
        cameraYaw: Float,
        focusWallId: String? = null
    ): Float {
        if (focusWallId != null && focusWallId.startsWith("bw_")) {
            return if (focusWallId == wallId) 3.15f else 0.18f
        }
        val wh = when (roofMode) {
            "full_cutaway" -> 0.24f
            "open" -> 0.55f
            else -> 3.15f
        }
        if (roofMode != "cutaway") return wh
        val normal = when (wallId) {
            "bw_north" -> 0f to -1f
            "bw_west" -> -1f to 0f
            "bw_east" -> 1f to 0f
            else -> return wh
        }
        return if (sectionFacing(normal.first, normal.second, cameraYaw)) 0.18f else wh
    }

    /** Deterministic nearby spot (gen 0..3) so a cut tree regrows beside its stump and shifts on each cut. */
    fun forestTreeSpotPos(tree: com.example.data.model.ForestTreeDef, gen: Int): Point2D {
        val g = gen and 3
        if (g == 0) return Point2D(tree.wx, tree.wz)
        val idx = tree.id.removePrefix("ft_").toIntOrNull() ?: 1
        val baseAngle = ((idx * 137.5f) + (g - 1) * 120f) * (Math.PI.toFloat() / 180f)
        val radius = 1.15f + (g % 2) * 0.14f
        var sx = (tree.wx + kotlin.math.cos(baseAngle) * radius).coerceIn(FOREST_MIN_X + 0.5f, FOREST_MAX_X - 0.5f)
        var sz = (tree.wz + kotlin.math.sin(baseAngle) * radius).coerceIn(FOREST_MIN_Z + 0.5f, FOREST_MAX_Z - 0.5f)
        // Keep the central gate path around Z=-1.2..1.2 clear
        if (sz in -1.25f..1.25f) {
            sz = if (tree.wz < 0f) -1.35f else 1.35f
        }
        return Point2D(sx, sz)
    }

    fun forestTreeLivePos(
        tree: com.example.data.model.ForestTreeDef,
        forestCutData: Map<String, Long>
    ): Point2D = forestTreeSpotPos(tree, com.example.data.model.forestTreeGeneration(forestCutData, tree.id))

    fun forestTreeStumpPos(
        tree: com.example.data.model.ForestTreeDef,
        forestCutData: Map<String, Long>
    ): Point2D {
        val raw = forestCutData[tree.id] ?: 0L
        if (isForestTreeFallen(raw)) {
            return forestTreeLivePos(tree, forestCutData)
        }
        val gen = com.example.data.model.forestTreeGeneration(forestCutData, tree.id)
        return forestTreeSpotPos(tree, (gen + 3) and 3)
    }

    fun forestLogPileWorldPos(
        tree: com.example.data.model.ForestTreeDef,
        forestCutData: Map<String, Long> = emptyMap()
    ): Point2D {
        val stump = forestTreeStumpPos(tree, forestCutData)
        return Point2D(stump.x + 0.68f, stump.z + 0.42f)
    }

    val yardFenceWalls: List<WallBox> = listOf(
        // Perimeter fence north, east, and west segments (gap around Z=-1.2..1.2 opens to open west forest!)
        WallBox(-14.4f, 14.4f, -13.2f, -12.85f),
        WallBox(14.1f, 14.45f, -13.0f, 13.25f),
        WallBox(-14.45f, -14.1f, -13.0f, -1.2f),
        WallBox(-14.45f, -14.1f, 1.2f, 13.25f)
    )

    fun barnWallsWithOffset(
        box: Float = activeBarnOffsetX,
        boz: Float = activeBarnOffsetZ
    ): List<WallBox> = listOf(
        WallBox(BARN_MIN_X + box - 0.14f, BARN_MAX_X + box + 0.14f, BARN_MIN_Z + boz - 0.14f, BARN_MIN_Z + boz + 0.14f),
        WallBox(BARN_MIN_X + box - 0.14f, BARN_MIN_X + box + 0.14f, BARN_MIN_Z + boz - 0.14f, BARN_MAX_Z + boz + 0.14f),
        WallBox(BARN_MAX_X + box - 0.14f, BARN_MAX_X + box + 0.14f, BARN_MIN_Z + boz - 0.14f, BARN_MAX_Z + boz + 0.14f)
    )

    fun houseWallsWithOffset(
        hox: Float = activeHouseOffsetX,
        hoz: Float = activeHouseOffsetZ
    ): List<WallBox> = if (activeHouseHasHall) customWallsToBoxes(shiftedDefaultHouseWalls(hox, hoz)) else listOf(
        // House North (back) wall
        WallBox(HOUSE_MIN_X + hox - 0.16f, HOUSE_MAX_X + hox + 0.16f, HOUSE_MIN_Z + hoz - 0.16f, HOUSE_MIN_Z + hoz + 0.16f),
        // House West wall
        WallBox(HOUSE_MIN_X + hox - 0.16f, HOUSE_MIN_X + hox + 0.16f, HOUSE_MIN_Z + hoz - 0.16f, HOUSE_MAX_Z + hoz + 0.16f),
        // House East wall
        WallBox(HOUSE_MAX_X + hox - 0.16f, HOUSE_MAX_X + hox + 0.16f, HOUSE_MIN_Z + hoz - 0.16f, HOUSE_MAX_Z + hoz + 0.16f),
        // House South (front) wall with rightmost living-room corner doorway X=-4.85..-3.35
        WallBox(HOUSE_MIN_X + hox - 0.16f, -4.85f + hox, HOUSE_MAX_Z + hoz - 0.16f, HOUSE_MAX_Z + hoz + 0.16f),
        WallBox(-3.35f + hox, HOUSE_MAX_X + hox + 0.16f, HOUSE_MAX_Z + hoz - 0.16f, HOUSE_MAX_Z + hoz + 0.16f),
        // Interior vertical divider (X = HOUSE_MID_X) with 2 doorways
        WallBox(HOUSE_MID_X + hox - 0.13f, HOUSE_MID_X + hox + 0.13f, HOUSE_MIN_Z + hoz, -9.0f + hoz),
        WallBox(HOUSE_MID_X + hox - 0.13f, HOUSE_MID_X + hox + 0.13f, -7.6f + hoz, -4.6f + hoz),
        WallBox(HOUSE_MID_X + hox - 0.13f, HOUSE_MID_X + hox + 0.13f, -3.2f + hoz, HOUSE_MAX_Z + hoz),
        // Interior horizontal divider (Z = HOUSE_MID_Z) with 2 doorways
        WallBox(HOUSE_MIN_X + hox, -7.5f + hox, HOUSE_MID_Z + hoz - 0.13f, HOUSE_MID_Z + hoz + 0.13f),
        WallBox(-5.9f + hox, -1.1f + hox, HOUSE_MID_Z + hoz - 0.13f, HOUSE_MID_Z + hoz + 0.13f),
        WallBox(0.6f + hox, HOUSE_MAX_X + hox, HOUSE_MID_Z + hoz - 0.13f, HOUSE_MID_Z + hoz + 0.13f)
    )

    // Barn & yard fence walls (NO forest perimeter fence — open woodland!)
    val staticNonHouseWalls: List<WallBox>
        get() = barnWallsWithOffset(activeBarnOffsetX, activeBarnOffsetZ) + yardFenceWalls

    // Matches Farm3DWorldModels.buildFarmhouse() & buildBarn() doorway openings EXACTLY:
    val solidWalls: List<WallBox>
        get() = houseWallsWithOffset(activeHouseOffsetX, activeHouseOffsetZ) + staticNonHouseWalls

    fun baseWallsWithOffsets(
        hox: Float = activeHouseOffsetX,
        hoz: Float = activeHouseOffsetZ,
        box: Float = activeBarnOffsetX,
        boz: Float = activeBarnOffsetZ
    ): List<WallBox> = houseWallsWithOffset(hox, hoz) + barnWallsWithOffset(box, boz) + yardFenceWalls

    fun customWallsToBoxes(
        customWalls: List<com.example.data.model.HouseWallSegment>,
        openWindowKeys: Set<String> = emptySet(),
        openGateIds: Set<String> = emptySet()
    ): List<WallBox> {
        val out = ArrayList<WallBox>(customWalls.size * 2)
        val halfT = WALL_THICKNESS * 0.5f
        val topoByFloor = HashMap<Int, FarmWallTopology.FloorTopologyResult>(2)
        val includeSeedF1 = customWalls.none { it.id.startsWith("hw_") }
        for (w in customWalls) {
            if (w.isFenceGate && w.id in openGateIds) continue
            val isHoriz = kotlin.math.abs(w.x1 - w.x0) >= kotlin.math.abs(w.z1 - w.z0)
            val reversed = if (isHoriz) w.x0 > w.x1 else w.z0 > w.z1
            val doors = w.effectiveOpenings.filter { it.kind == "door" }
                .map { if (reversed) it.copy(offset = 1f - it.offset) else it }
                .sortedBy { it.offset }
            val windows = w.effectiveOpenings.filter { it.kind == "window" }.sortedBy { it.offset }
            val len = kotlin.math.hypot(w.x1 - w.x0, w.z1 - w.z0)
            if (doors.isNotEmpty() && len < com.example.data.model.WallOpeningGeometry.SHORT_DOOR_WALL_THRESHOLD_M) {
                continue // Short doorway segment stays walkable
            }
            val lo = if (isHoriz) min(w.x0, w.x1) else min(w.z0, w.z1)
            val hi = if (isHoriz) max(w.x0, w.x1) else max(w.z0, w.z1)
            val total = (hi - lo).coerceAtLeast(0.01f)
            val passableGaps = ArrayList<Pair<Float, Float>>(doors.size + windows.size)
            if (len >= com.example.data.model.WallOpeningGeometry.SHORT_DOOR_WALL_THRESHOLD_M) {
                for (d in doors) {
                    val doorHalf = (com.example.data.model.ModelCustomizationCatalog.resolvedOpeningDimensions(d, wallLength = total).width * 0.5f)
                        .coerceAtLeast(0.225f)
                    val cx = com.example.data.model.WallOpeningGeometry.clampedCenterAlong(lo, hi, d.offset, doorHalf)
                    passableGaps.add((cx - doorHalf) to (cx + doorHalf))
                }
            }
            if (openWindowKeys.isNotEmpty() && len >= 1.25f) {
                val fl = w.floor.coerceIn(1, com.example.data.model.MAX_HOUSE_FLOORS)
                val topo = topoByFloor.getOrPut(fl) {
                    FarmWallTopology.classifyFloor(
                        walls = customWalls,
                        floor = fl,
                        includeBaseHouseSeed = fl == 1 && includeSeedF1
                    )
                }
                val wallCls = topo.classificationFor(w.id)
                for ((wIdx, op) in windows.withIndex()) {
                    val dims = com.example.data.model.ModelCustomizationCatalog.resolvedOpeningDimensions(op, wallLength = total)
                    if (op.sillHeight > com.example.data.model.ModularWindowGeometry.MAX_WALKABLE_SILL_M ||
                        dims.height < com.example.data.model.ModularWindowGeometry.MIN_WALKABLE_HEIGHT_M
                    ) continue
                    val winSpec = com.example.data.model.ModelCustomSpec.decode(op.customSpec).windowSpec
                    val baseKey = com.example.data.model.ModularWindowGeometry.windowBaseKey(w.id, op, wIdx)
                    val wallIsExt = FarmWallTopology.isOpeningExterior(w, op.offset, wallCls)
                    val layout = com.example.data.model.ModularWindowGeometry.computeLayoutForOpenKeys(
                        outerWidth = dims.width,
                        outerHeight = dims.height,
                        sillHeight = op.sillHeight,
                        spec = winSpec,
                        openWindowKeys = openWindowKeys,
                        baseKey = baseKey,
                        isExteriorWall = wallIsExt
                    )
                    val spans = com.example.data.model.ModularWindowGeometry.passableOpeningSpans(layout)
                    if (spans.isNotEmpty()) {
                        val alongOffset = if (reversed) 1f - op.offset else op.offset
                        val centerAlong = com.example.data.model.WallOpeningGeometry.clampedCenterAlong(
                            lo, hi, alongOffset, dims.width * 0.5f
                        )
                        for (sp in spans) {
                            passableGaps.add((centerAlong + sp.startLocalX) to (centerAlong + sp.endLocalX))
                        }
                    }
                }
            }
            if (passableGaps.isNotEmpty()) {
                val sortedGaps = passableGaps
                    .map { (a, b) -> min(a, b).coerceIn(lo, hi) to max(a, b).coerceIn(lo, hi) }
                    .filter { (a, b) -> b > a + 0.05f }
                    .sortedBy { it.first }
                val mergedGaps = ArrayList<Pair<Float, Float>>(sortedGaps.size)
                for (g in sortedGaps) {
                    if (mergedGaps.isEmpty() || g.first > mergedGaps.last().second + 0.02f) {
                        mergedGaps.add(g)
                    } else {
                        val prev = mergedGaps.removeAt(mergedGaps.lastIndex)
                        mergedGaps.add(prev.first to max(prev.second, g.second))
                    }
                }
                val fixedAxis = if (isHoriz) (w.z0 + w.z1) * 0.5f else (w.x0 + w.x1) * 0.5f
                var cursor = lo
                for ((gapStart, gapEnd) in mergedGaps) {
                    if (gapStart > cursor + 0.08f) {
                        if (isHoriz) {
                            out.add(WallBox(cursor - halfT, gapStart, fixedAxis - halfT, fixedAxis + halfT))
                        } else {
                            out.add(WallBox(fixedAxis - halfT, fixedAxis + halfT, cursor - halfT, gapStart))
                        }
                    }
                    cursor = max(cursor, gapEnd)
                }
                if (hi > cursor + 0.08f) {
                    if (isHoriz) {
                        out.add(WallBox(cursor, hi + halfT, fixedAxis - halfT, fixedAxis + halfT))
                    } else {
                        out.add(WallBox(fixedAxis - halfT, fixedAxis + halfT, cursor, hi + halfT))
                    }
                }
            } else {
                out.add(
                    WallBox(
                        min(w.x0, w.x1) - halfT,
                        max(w.x0, w.x1) + halfT,
                        min(w.z0, w.z1) - halfT,
                        max(w.z0, w.z1) + halfT
                    )
                )
            }
        }
        return out
    }

    data class PenEnclosure(
        val minX: Float,
        val maxX: Float,
        val minZ: Float,
        val maxZ: Float,
        val gate: com.example.data.model.HouseWallSegment,
        val gateMidX: Float,
        val gateMidZ: Float,
        val outX: Float,
        val outZ: Float
    )

    /**
     * Detects closed rectangular outdoor-barrier enclosures that include at least one `fence_gate`
     * (works for both the seeded bottom-right sheep pasture and player-built pens).
     */
    fun findGatedEnclosures(
        customWalls: List<com.example.data.model.HouseWallSegment>
    ): List<PenEnclosure> {
        val barriers = customWalls.filter { it.isOutdoorBarrier && it.floor <= 1 }
        val gates = barriers.filter { it.isFenceGate }
        if (gates.isEmpty() || barriers.size < 4) return emptyList()
        val results = ArrayList<PenEnclosure>(gates.size)
        val cellSize = 0.5f
        val gridMinX = -14.0f
        val gridMaxX = 14.0f
        val gridMinZ = -13.0f
        val gridMaxZ = 13.0f
        val cols = kotlin.math.ceil((gridMaxX - gridMinX) / cellSize).toInt()
        val rows = kotlin.math.ceil((gridMaxZ - gridMinZ) / cellSize).toInt()

        fun segHitsCell(w: com.example.data.model.HouseWallSegment, cx: Float, cz: Float, pad: Float): Boolean {
            val x0 = min(w.x0, w.x1) - pad
            val x1 = max(w.x0, w.x1) + pad
            val z0 = min(w.z0, w.z1) - pad
            val z1 = max(w.z0, w.z1) + pad
            return cx in x0..x1 && cz in z0..z1
        }

        // Rasterize closed barrier outline (including gates as closed walls for enclosure detection)
        val blocked = BooleanArray(cols * rows)
        for (r in 0 until rows) {
            val cz = gridMinZ + (r + 0.5f) * cellSize
            for (c in 0 until cols) {
                val cx = gridMinX + (c + 0.5f) * cellSize
                for (w in barriers) {
                    if (segHitsCell(w, cx, cz, 0.28f)) {
                        blocked[r * cols + c] = true
                        break
                    }
                }
            }
        }

        val visited = BooleanArray(cols * rows)
        val seenKeys = HashSet<String>()
        val dirs = arrayOf(intArrayOf(1, 0), intArrayOf(-1, 0), intArrayOf(0, 1), intArrayOf(0, -1))
        for (gate in gates) {
            val isHoriz = kotlin.math.abs(gate.x1 - gate.x0) >= kotlin.math.abs(gate.z1 - gate.z0)
            val gx = (gate.x0 + gate.x1) * 0.5f
            val gz = (gate.z0 + gate.z1) * 0.5f
            val nx = if (isHoriz) 0f else 1f
            val nz = if (isHoriz) 1f else 0f
            // Try both sides of the gate; the enclosed finite region (doesn't touch outer map border) is the pen!
            for (sign in listOf(-1f, 1f)) {
                val sx = gx + nx * sign * 0.72f
                val sz = gz + nz * sign * 0.72f
                val sc = ((sx - gridMinX) / cellSize).toInt()
                val sr = ((sz - gridMinZ) / cellSize).toInt()
                if (sc !in 0 until cols || sr !in 0 until rows) continue
                val startIdx = sr * cols + sc
                if (blocked[startIdx]) continue
                java.util.Arrays.fill(visited, false)
                val queue = ArrayDeque<Int>()
                visited[startIdx] = true
                queue.add(startIdx)
                var escaped = false
                var minC = sc; var maxC = sc; var minR = sr; var maxR = sr
                var cellCount = 0
                while (queue.isNotEmpty() && cellCount < 1400) {
                    val cur = queue.removeFirst()
                    val cr = cur / cols
                    val cc = cur % cols
                    cellCount++
                    if (cr == 0 || cr == rows - 1 || cc == 0 || cc == cols - 1) {
                        escaped = true
                        break
                    }
                    if (cc < minC) minC = cc; if (cc > maxC) maxC = cc
                    if (cr < minR) minR = cr; if (cr > maxR) maxR = cr
                    for (d in dirs) {
                        val nc = cc + d[0]; val nr = cr + d[1]
                        if (nc !in 0 until cols || nr !in 0 until rows) { escaped = true; break }
                        val nIdx = nr * cols + nc
                        if (!blocked[nIdx] && !visited[nIdx]) {
                            visited[nIdx] = true
                            queue.add(nIdx)
                        }
                    }
                    if (escaped) break
                }
                if (!escaped && cellCount in 6..1200) {
                    val eMinX = gridMinX + minC * cellSize - 0.15f
                    val eMaxX = gridMinX + (maxC + 1) * cellSize + 0.15f
                    val eMinZ = gridMinZ + minR * cellSize - 0.15f
                    val eMaxZ = gridMinZ + (maxR + 1) * cellSize + 0.15f
                    val key = "${gate.id}_${minC}_${minR}_${maxC}_${maxR}"
                    if (seenKeys.add(key)) {
                        val outSign = -sign
                        results.add(
                            PenEnclosure(
                                minX = eMinX,
                                maxX = eMaxX,
                                minZ = eMinZ,
                                maxZ = eMaxZ,
                                gate = gate,
                                gateMidX = gx,
                                gateMidZ = gz,
                                outX = gx + nx * outSign * 1.15f,
                                outZ = gz + nz * outSign * 1.15f
                            )
                        )
                    }
                    break
                }
            }
        }
        return results
    }

    /**
     * Finds all wall IDs connected to [seedWallId] by touching endpoints or T-junctions
     * so standalone multi-wall custom buildings can be selected and moved as a whole unit!
     */
    fun findConnectedWallClusterIds(
        walls: List<com.example.data.model.HouseWallSegment>,
        seedWallId: String,
        snapRadius: Float = 0.55f
    ): Set<String> {
        val byId = walls.associateBy { it.id }
        if (seedWallId !in byId) return emptySet()
        fun ptToSegDist(px: Float, pz: Float, w: com.example.data.model.HouseWallSegment): Float {
            val dx = w.x1 - w.x0; val dz = w.z1 - w.z0
            val lenSq = dx * dx + dz * dz
            val t = if (lenSq > 1e-4f) (((px - w.x0) * dx + (pz - w.z0) * dz) / lenSq).coerceIn(0f, 1f) else 0f
            val projX = w.x0 + dx * t; val projZ = w.z0 + dz * t
            return kotlin.math.hypot(px - projX, pz - projZ)
        }
        fun cross(ax: Float, az: Float, bx: Float, bz: Float, cx: Float, cz: Float): Float =
            (bx - ax) * (cz - az) - (bz - az) * (cx - ax)
        fun onSeg(ax: Float, az: Float, bx: Float, bz: Float, px: Float, pz: Float): Boolean =
            px >= minOf(ax, bx) - snapRadius && px <= maxOf(ax, bx) + snapRadius &&
                pz >= minOf(az, bz) - snapRadius && pz <= maxOf(az, bz) + snapRadius
        fun segmentsIntersect(a: com.example.data.model.HouseWallSegment, b: com.example.data.model.HouseWallSegment): Boolean {
            val d1 = cross(b.x0, b.z0, b.x1, b.z1, a.x0, a.z0)
            val d2 = cross(b.x0, b.z0, b.x1, b.z1, a.x1, a.z1)
            val d3 = cross(a.x0, a.z0, a.x1, a.z1, b.x0, b.z0)
            val d4 = cross(a.x0, a.z0, a.x1, a.z1, b.x1, b.z1)
            if (((d1 > 0f && d2 < 0f) || (d1 < 0f && d2 > 0f)) &&
                ((d3 > 0f && d4 < 0f) || (d3 < 0f && d4 > 0f))
            ) return true
            if (kotlin.math.abs(d1) < 1e-4f && onSeg(b.x0, b.z0, b.x1, b.z1, a.x0, a.z0)) return true
            if (kotlin.math.abs(d2) < 1e-4f && onSeg(b.x0, b.z0, b.x1, b.z1, a.x1, a.z1)) return true
            if (kotlin.math.abs(d3) < 1e-4f && onSeg(a.x0, a.z0, a.x1, a.z1, b.x0, b.z0)) return true
            if (kotlin.math.abs(d4) < 1e-4f && onSeg(a.x0, a.z0, a.x1, a.z1, b.x1, b.z1)) return true
            return false
        }
        fun areConnected(a: com.example.data.model.HouseWallSegment, b: com.example.data.model.HouseWallSegment): Boolean {
            if (a.id.startsWith("hw_") && b.id.startsWith("hw_")) return true
            return ptToSegDist(a.x0, a.z0, b) <= snapRadius ||
                ptToSegDist(a.x1, a.z1, b) <= snapRadius ||
                ptToSegDist(b.x0, b.z0, a) <= snapRadius ||
                ptToSegDist(b.x1, b.z1, a) <= snapRadius ||
                segmentsIntersect(a, b)
        }
        val visited = HashSet<String>()
        val queue = ArrayDeque<String>()
        visited.add(seedWallId)
        queue.add(seedWallId)
        while (queue.isNotEmpty()) {
            val cur = byId[queue.removeFirst()] ?: continue
            for (cand in walls) {
                if (cand.id !in visited && areConnected(cur, cand)) {
                    visited.add(cand.id)
                    queue.add(cand.id)
                }
            }
        }
        return visited
    }

    fun connectedComponentBounds(
        walls: List<com.example.data.model.HouseWallSegment>,
        clusterIds: Set<String>
    ): WallBox? {
        val subset = walls.filter { it.id in clusterIds }
        if (subset.isEmpty()) return null
        var minX = Float.MAX_VALUE; var maxX = -Float.MAX_VALUE
        var minZ = Float.MAX_VALUE; var maxZ = -Float.MAX_VALUE
        for (w in subset) {
            minX = min(minX, min(w.x0, w.x1))
            maxX = max(maxX, max(w.x0, w.x1))
            minZ = min(minZ, min(w.z0, w.z1))
            maxZ = max(maxZ, max(w.z0, w.z1))
        }
        return WallBox(minX, maxX, minZ, maxZ)
    }

    /**
     * Rotation- and scale-aware solid collision box for placed furniture, structures & tree trunks.
     * Overhead fairy lights return null so players walk freely beneath them.
     */
    fun decorCollisionBox(decor: com.example.data.model.GardenDecor): WallBox? {
        if (decor.accessoryId in setOf(
                "fairy_lights", "rug_living", "rug_bedroom", "rug_bathroom",
                "wall_art_botanical", "wall_art_landscape", "bathroom_mirror",
                "shower_head", "towel_shelf", "upper_cabinet", "range_hood", "light_switch", "curtain",
                "straight_stairs", "u_turn_stairs", "climb_ladder",
                // G4 nature ground cover, paths, pebbles, mushrooms: walkable, no solid collision box
                "wildflower_clump", "grass_tuft",
                "flower_3_group", "flower_4_group", "clover_1", "fern_1", "grass_wispy_tall", "grass_common_tall", "plant_1",
                "pebble_round_1", "pebble_round_4", "pebble_square_1",
                "rock_path_round_small_1", "rock_path_square_small_2", "rock_path_square_wide",
                "mushroom_common", "mushroom_laetiporus"
            )
        ) return null
        // Pending-license prepared packs: flat/tiny items (foliage, low rocks, thin cookware)
        // are walkable per PendingPackCatalog and get no solid collision box.
        if (com.example.data.model.PendingPackCatalog.isWalkableProp(decor.accessoryId) ||
            com.example.data.model.InteriorCc0PackCatalog.isWalkableProp(decor.accessoryId)
        ) return null
        val lvl = decor.level.toInt().coerceIn(1, 3)
        val s = decor.scale.toFloat().coerceIn(0.45f, 2.0f)
        val cap = com.example.data.model.ModelCustomizationCatalog.capabilityForDecor(decor.accessoryId)
        val spec = com.example.data.model.ModelCustomSpec.decode(decor.customSpec).clampedTo(cap)
        val ws = spec.widthScale
        val ds = if (decor.accessoryId == "ceramic_pot" || Farm3DModelCatalog.isSymmetric(decor.accessoryId)) spec.widthScale else spec.depthScale
        val (hw, hd) = when (decor.accessoryId) {
            "double_bed" -> ((2.08f + (lvl - 1) * 0.12f) * 0.5f * ws * s) to (1.17f * ds * s)
            "cozy_sofa" -> (cozySofaLayout(lvl, ws).totalWidth * 0.5f * s) to (0.46f * ds * s)
            "patio_sofa_set" -> ((patioSofaLayout(ws).totalWidth * 0.5f + 0.36f) * s) to (0.78f * ds * s)
            "lounge_set" -> ((0.92f * ws + 0.34f) * s) to (0.72f * ds * s)
            "kitchen_counter" -> ((2.48f + (lvl - 1) * 0.24f) * 0.5f * ws * s) to (0.43f * ds * s)
            "kitchen_bar" -> (1.06f * ws * s) to (0.39f * ds * s)
            "bathtub" -> ((1.94f + (lvl - 1) * 0.14f) * 0.5f * ws * s) to (0.49f * ds * s)
            "bench" -> ((1.72f + (lvl - 1) * 0.20f) * 0.5f * ws * s) to (0.28f * ds * s)
            else -> {
                val (baseHW, baseHD) = when (decor.accessoryId) {
                    "gazebo" -> 1.32f to 1.32f
                    "retro_fridge" -> 0.46f to 0.46f
                    "bookshelf" -> 0.48f to 0.25f
                    "dining_table" -> 0.96f to 0.54f
                    "study_desk" -> 0.74f to 0.39f
                    "sleep_mat" -> 0.525f to 0.99f
                    "nightstand" -> 0.30f to 0.26f
                    "fireplace" -> 0.84f to 0.46f
                    "tv_stand" -> 0.78f to 0.30f
                    "coffee_table" -> 0.62f to 0.40f
                    "wardrobe" -> 0.66f to 0.36f
                    "bathroom_sink" -> 0.50f to 0.34f
                    "toilet" -> 0.32f to 0.40f
                    "wishing_well" -> 0.76f to 0.76f
                    "woodshed" -> 0.92f to 0.58f
                    "water_trough" -> 0.74f to 0.42f
                    "hay_bale" -> 0.60f to 0.46f
                    "kitchen_chair" -> 0.28f to 0.28f
                    "wheelbarrow" -> 0.58f to 0.38f
                    "kitchen_water_barrel", "garden_water_barrel" -> 0.38f to 0.38f
                    "corner_feed_bowl", "corner_water_bowl" -> 0.34f to 0.34f
                    "birdbath" -> 0.40f to 0.40f
                    "sprinkler" -> 0.26f to 0.26f
                    "lantern", "lamp_post", "fence_lamp", "ceramic_pot", "anadolu_amphora" -> 0.28f to 0.28f
                    "fence" -> 0.88f to 0.20f
                    "blossom_bush", "garden_planter" -> 0.56f to 0.42f
                    "tree_apple", "tree_orange", "tree_cherry", "tree_lemon", "tree_peach",
                    "oak_tree", "apple_tree", "cypress_tree" -> 0.34f to 0.34f
                    "maple_tree", "birch_tree" -> 0.34f to 0.34f
                    "dead_tree" -> 0.30f to 0.30f
                    "dead_tree_1" -> 0.34f to 0.34f
                    "common_tree_3", "common_tree_5", "pine_tree_1", "pine_tree_5",
                    "pine_tree_silver", "pine_tree_emerald", "pine_tree_alpine", "pine_tree_dwarf",
                    "oak_tree_ancient", "maple_tree_golden", "birch_tree_silver" -> 0.36f to 0.36f
                    "twisted_tree_3" -> 0.42f to 0.42f
                    "flowering_bush", "bush_lavender" -> 0.64f to 0.64f
                    "leafy_bush" -> 0.80f to 0.34f
                    "bush_boxwood" -> 0.70f to 0.32f
                    "bush_common", "bush_common_flowers", "bush_rose" -> 0.58f to 0.58f
                    "rock_medium_1" -> 0.72f to 0.66f
                    "rock_medium_2" -> 0.68f to 0.56f
                    "rock_medium_3" -> 0.80f to 0.82f
                    // Pending-license prepared packs carry real prepared collision half extents.
                    else -> com.example.data.model.PendingPackCatalog.halfExtentsFor(decor.accessoryId)
                        ?.let { (hx, hz) -> hx to hz }
                        ?: com.example.data.model.InteriorCc0PackCatalog.halfExtentsFor(decor.accessoryId)
                            ?.let { (hx, hz) -> hx to hz }
                        ?: (0.44f to 0.44f)
                }
                (baseHW * s * ws) to (baseHD * s * ds)
            }
        }
        val rad = Math.toRadians(decor.rotationDeg)
        val cosA = abs(kotlin.math.cos(rad).toFloat())
        val sinA = abs(kotlin.math.sin(rad).toFloat())
        val rotHW = hw * cosA + hd * sinA
        val rotHD = hw * sinA + hd * cosA
        val wx = normToWorldX(decor.posX)
        val wz = normToWorldZ(decor.posY)
        return WallBox(wx - rotHW, wx + rotHW, wz - rotHD, wz + rotHD)
    }

    /**
     * Computes a guaranteed unobstructed floor exit point around [decor] when standing up from
     * a bed, sofa, bathtub, toilet, bench, gazebo, or patio seat.
     * Prefers the original entry side [preferredX]/[preferredZ] if still clear; otherwise checks
     * canonical open sides and 8-direction radial rings against ALL walls, other props, and trees.
     */
    fun findSafeExitAnchor(
        decor: com.example.data.model.GardenDecor,
        preferredX: Float?,
        preferredZ: Float?,
        otherWalls: List<WallBox>,
        baseWallsOverride: List<WallBox>? = null
    ): Point2D {
        val box = decorCollisionBox(decor)
        val wx = normToWorldX(decor.posX)
        val wz = normToWorldZ(decor.posY)
        val pad = 0.28f

        fun isClearOutsideSelf(px: Float, pz: Float): Boolean {
            val minBoundX = if (pz in (FOREST_MIN_Z + 0.35f)..(FOREST_MAX_Z - 0.35f)) FOREST_MIN_X + 0.6f else -13.7f
            if (px < minBoundX || px > 13.7f || pz < -12.4f || pz > 12.6f) return false
            if (box != null) {
                val insideSelf = px > box.minX - pad && px < box.maxX + pad &&
                    pz > box.minZ - pad && pz < box.maxZ + pad
                if (insideSelf) return false
            }
            if (isBlockedByWall(px, pz, pad, otherWalls, baseWallsOverride)) return false
            return true
        }

        // 1. Original clear entry point if still unobstructed & within furniture reach
        val maxPrefDist = if (box != null) {
            kotlin.math.hypot(box.maxX - box.minX, box.maxZ - box.minZ) * 0.65f + 1.2f
        } else 2.6f
        if (preferredX != null && preferredZ != null) {
            val dist = kotlin.math.hypot(preferredX - wx, preferredZ - wz)
            if (dist <= maxPrefDist && isClearOutsideSelf(preferredX, preferredZ)) {
                return Point2D(preferredX, preferredZ)
            }
        }

        // 2. Canonical local open sides of the furniture (rotation- and custom-dimension-aware)
        val s = decor.scale.toFloat().coerceIn(0.45f, 2.0f)
        val cap = com.example.data.model.ModelCustomizationCatalog.capabilityForDecor(decor.accessoryId)
        val spec = com.example.data.model.ModelCustomSpec.decode(decor.customSpec).clampedTo(cap)
        val sx = s * spec.widthScale
        val sz = s * (if (decor.accessoryId == "ceramic_pot" || Farm3DModelCatalog.isSymmetric(decor.accessoryId)) spec.widthScale else spec.depthScale)
        val localOffsets: List<Pair<Float, Float>> = when (decor.accessoryId) {
            "double_bed" -> listOf(
                -1.36f * sx to 0.0f, 1.36f * sx to 0.0f,
                -1.36f * sx to 0.55f * sz, 1.36f * sx to 0.55f * sz,
                0.0f to 1.48f * sz, -0.60f * sx to 1.48f * sz, 0.60f * sx to 1.48f * sz
            )
            "bathtub" -> listOf(
                0.0f to 0.88f * sz, -0.45f * sx to 0.88f * sz, 0.45f * sx to 0.88f * sz,
                0.0f to -0.88f * sz, -1.24f * sx to 0.0f, 1.24f * sx to 0.0f
            )
            "cozy_sofa", "bench", "lounge_set", "patio_sofa_set" -> listOf(
                -0.46f * sx to 0.96f * sz, 0.46f * sx to 0.96f * sz, 0.0f to 0.96f * sz,
                -1.42f * sx to 0.35f * sz, 1.42f * sx to 0.35f * sz
            )
            "toilet" -> listOf(
                0.0f to 0.82f * sz, -0.72f * sx to 0.40f * sz, 0.72f * sx to 0.40f * sz
            )
            else -> listOf(
                0.0f to 1.2f * sz, -1.2f * sx to 0.0f, 1.2f * sx to 0.0f, 0.0f to -1.2f * sz
            )
        }
        val rad = Math.toRadians(decor.rotationDeg)
        val c = kotlin.math.cos(rad).toFloat()
        val sn = kotlin.math.sin(rad).toFloat()
        val fx = if (decor.flipX) -1f else 1f
        val validCanonical = ArrayList<Point2D>()
        for ((lx, lz) in localOffsets) {
            val slx = lx * fx
            val candX = wx + slx * c + lz * sn
            val candZ = wz - slx * sn + lz * c
            if (isClearOutsideSelf(candX, candZ)) {
                validCanonical.add(Point2D(candX, candZ))
            }
        }
        if (validCanonical.isNotEmpty()) {
            return if (preferredX != null && preferredZ != null) {
                validCanonical.minByOrNull { kotlin.math.hypot(it.x - preferredX, it.z - preferredZ) }!!
            } else {
                validCanonical.first()
            }
        }

        // 3. 8-direction radial fallback rings if all canonical sides are blocked by moved walls/props
        val hw = if (box != null) (box.maxX - box.minX) * 0.5f else 0.7f
        val hd = if (box != null) (box.maxZ - box.minZ) * 0.5f else 0.7f
        val refX = preferredX ?: wx
        val refZ = preferredZ ?: (wz + 1f)
        for (extraR in listOf(0.45f, 0.80f, 1.20f, 1.70f)) {
            val cands = ArrayList<Point2D>()
            for (k in 0 until 12) {
                val ang = k * (Math.PI.toFloat() * 2f / 12f)
                val candX = wx + kotlin.math.cos(ang) * (hw + extraR)
                val candZ = wz + kotlin.math.sin(ang) * (hd + extraR)
                if (isClearOutsideSelf(candX, candZ)) {
                    cands.add(Point2D(candX, candZ))
                }
            }
            if (cands.isNotEmpty()) {
                return cands.minByOrNull { kotlin.math.hypot(it.x - refX, it.z - refZ) }!!
            }
        }

        // Last resort: clamp outside everything
        return clampOutsideWalls(wx, wz + hd + 0.65f, pad, otherWalls, baseWallsOverride)
    }

    /**
     * Living tree trunk collision boxes for the expanded west forest.
     * Cut stumps remain walkable until they regrow!
     */
    fun isForestTreeFallen(cutValue: Long): Boolean = cutValue < 0L

    fun isForestTreeStump(cutValue: Long, nowMs: Long): Boolean = cutValue > nowMs

    /** Chop time scales with forest tree size (~2.7s small up to ~6.3s giant). */
    fun forestChopDurationMs(scale: Float): Long {
        val t = ((scale - 0.90f) / 0.90f).coerceIn(0f, 1f)
        return (2700L + (t * 3600f).toLong()).coerceIn(2700L, 6300L)
    }

    /** Log yield scales with forest tree size (3 logs small, up to 7 logs giant). */
    fun forestLogYield(scale: Float): Long = when {
        scale >= 1.60f -> 7L
        scale >= 1.46f -> 6L
        scale >= 1.32f -> 5L
        scale >= 1.15f -> 4L
        else -> 3L
    }

    fun forestTreeCollisionBoxes(
        forestCutData: Map<String, Long>,
        nowMs: Long
    ): List<WallBox> {
        val out = ArrayList<WallBox>(FOREST_TREES.size)
        for (tree in FOREST_TREES) {
            val regrowAt = forestCutData[tree.id] ?: 0L
            if (isForestTreeStump(regrowAt, nowMs) || isForestTreeFallen(regrowAt)) continue
            val pos = forestTreeLivePos(tree, forestCutData)
            val r = 0.34f * tree.scale
            out.add(WallBox(pos.x - r, pos.x + r, pos.z - r, pos.z + r))
        }
        return out
    }

    /**
     * Checks if line-of-sight between actor `(ax, az)` and target `(tx, tz)` on [floor] is blocked
     * by a full-height solid wall (honoring open doors and walkable windows; ignoring low fences/hedges).
     */
    fun isLineBlockedByWall(
        ax: Float,
        az: Float,
        tx: Float,
        tz: Float,
        floor: Int,
        customWalls: List<com.example.data.model.HouseWallSegment>,
        openWindowKeys: Set<String> = emptySet(),
        baseWallsOverride: List<WallBox>? = null
    ): Boolean {
        val dist = kotlin.math.hypot(tx - ax, tz - az)
        if (dist <= 0.14f) return false
        val structural = customWalls.filter {
            !it.isOutdoorBarrier && if (floor <= 1) it.floor <= 1 else it.floor == floor
        }
        val boxes = ArrayList<WallBox>()
        if (floor <= 1) {
            val effectiveBase = baseWallsOverride ?: if (structural.any { it.id.startsWith("hw_") }) {
                staticNonHouseWalls
            } else {
                houseWallsWithOffset(activeHouseOffsetX, activeHouseOffsetZ)
            }
            boxes.addAll(effectiveBase)
        }
        boxes.addAll(customWallsToBoxes(structural, openWindowKeys))

        fun segIntersectsBox(box: WallBox): Boolean {
            // Liang-Barsky clip along t in [0.05, 0.88] so flush/wall-mounted props don't self-block
            val dx = tx - ax
            val dz = tz - az
            var t0 = 0.05f
            var t1 = 0.88f
            fun clip(p: Float, q: Float): Boolean {
                if (kotlin.math.abs(p) < 1e-6f) return q >= 0f
                val r = q / p
                if (p < 0f) {
                    if (r > t1) return false
                    if (r > t0) t0 = r
                } else {
                    if (r < t0) return false
                    if (r < t1) t1 = r
                }
                return true
            }
            if (!clip(-dx, ax - box.minX)) return false
            if (!clip(dx, box.maxX - ax)) return false
            if (!clip(-dz, az - box.minZ)) return false
            if (!clip(dz, box.maxZ - az)) return false
            return t0 <= t1
        }
        return boxes.any { segIntersectsBox(it) }
    }

    data class ReachableAnchorResult(
        val anchor: InteractionAnchor,
        val landX: Float,
        val landZ: Float,
        val reachedFloor: Int
    )

    /**
     * Resolves the first candidate interaction anchor that:
     * 1) stays on the **same side of all structural walls** as `(targetX, targetZ)` after clamping, and
     * 2) has an actual walkable multi-floor doorway/stair route from `(startX, startZ, startFloor)`
     *    whose final arrival point also lies on the target's side of walls (never routing outside a house
     *    wall to reach an indoor item from behind the exterior wall).
     * Returns `null` when every candidate is sealed off or blocked by a wall.
     */
    fun resolveReachableTargetAnchor(
        startX: Float,
        startZ: Float,
        startFloor: Int,
        targetX: Float,
        targetZ: Float,
        targetFloor: Int,
        candidates: List<InteractionAnchor>,
        customWalls: List<com.example.data.model.HouseWallSegment>,
        openWindowKeys: Set<String> = emptySet(),
        decorItems: List<com.example.data.model.GardenDecor> = emptyList(),
        floorOverrides: List<com.example.data.model.HouseFloorOverride> = emptyList(),
        hox: Float = activeHouseOffsetX,
        hoz: Float = activeHouseOffsetZ,
        floor1BaseWallsOverride: List<WallBox>? = null,
        radialFallbackRadius: Float? = null,
        exemptAnchorWallPadding: Boolean = false
    ): ReachableAnchorResult? {
        val sf = startFloor.coerceIn(1, com.example.data.model.MAX_HOUSE_FLOORS)
        val ef = targetFloor.coerceIn(1, com.example.data.model.MAX_HOUSE_FLOORS)
        val allF1 = customWalls.filter { it.floor <= 1 }
        val allF2 = customWalls.filter { it.floor >= 2 }
        val structuralTarget = customWalls.filter {
            !it.isOutdoorBarrier && if (ef <= 1) it.floor <= 1 else it.floor == ef
        }
        val effectiveBaseF1 = floor1BaseWallsOverride ?: if (allF1.any { it.id.startsWith("hw_") }) {
            staticNonHouseWalls
        } else {
            houseWallsWithOffset(hox, hoz)
        }
        val goalStructuralBase = if (ef <= 1) effectiveBaseF1 else emptyList()
        val extraF1Boxes = customWallsToBoxes(allF1, openWindowKeys)
        val extraF2Boxes = customWallsToBoxes(allF2, openWindowKeys)
        val goalExtraBoxes = if (ef <= 1) extraF1Boxes else extraF2Boxes

        val expandedCandidates = ArrayList<InteractionAnchor>(candidates.size + 8)
        expandedCandidates.addAll(candidates)
        if (radialFallbackRadius != null && radialFallbackRadius > 0.1f) {
            val baseAngle = kotlin.math.atan2((startZ - targetZ).toDouble(), (startX - targetX).toDouble())
            val offsetsDeg = intArrayOf(0, 45, -45, 90, -90, 135, -135, 180)
            for (deg in offsetsDeg) {
                val ang = baseAngle + Math.toRadians(deg.toDouble())
                val cx = (targetX + kotlin.math.cos(ang).toFloat() * radialFallbackRadius).coerceIn(-25.6f, 13.8f)
                val cz = (targetZ + kotlin.math.sin(ang).toFloat() * radialFallbackRadius).coerceIn(-12.4f, 12.6f)
                val yaw = normalizeYawDeg(
                    Math.toDegrees(kotlin.math.atan2((targetX - cx).toDouble(), (targetZ - cz).toDouble())).toFloat()
                )
                expandedCandidates.add(InteractionAnchor(cx, cz, yaw))
            }
        }

        val pad = 0.24f
        for (cand in expandedCandidates) {
            val clampedWall = if (exemptAnchorWallPadding) {
                Point2D(cand.wx, cand.wz)
            } else {
                clampOutsideWalls(cand.wx, cand.wz, pad, goalExtraBoxes, goalStructuralBase)
            }
            val clamped = if (ef >= 2 && floorOverrides.isNotEmpty() && !exemptAnchorWallPadding) {
                clampToFloor2Walkable(clampedWall.x, clampedWall.z, pad, floorOverrides, hox, hoz)
            } else clampedWall

            if (isLineBlockedByWall(
                    ax = clamped.x,
                    az = clamped.z,
                    tx = targetX,
                    tz = targetZ,
                    floor = ef,
                    customWalls = structuralTarget,
                    openWindowKeys = openWindowKeys,
                    baseWallsOverride = goalStructuralBase
                )
            ) {
                continue
            }

            val navPts = findPathTwoFloors(
                startX = startX,
                startZ = startZ,
                startFloor = sf,
                endX = clamped.x,
                endZ = clamped.z,
                endFloor = ef,
                floor1ExtraWalls = extraF1Boxes,
                floor2Walls = extraF2Boxes,
                floor1BaseWallsOverride = effectiveBaseF1,
                decorItems = decorItems,
                hox = hox,
                hoz = hoz
            ) ?: continue
            if (navPts.isEmpty()) continue
            val last = navPts.last()
            if (last.floor != ef) continue
            val arrivalDrift = kotlin.math.hypot(last.x - clamped.x, last.z - clamped.z)
            if (arrivalDrift > 0.65f) continue
            if (isLineBlockedByWall(
                    ax = last.x,
                    az = last.z,
                    tx = targetX,
                    tz = targetZ,
                    floor = ef,
                    customWalls = structuralTarget,
                    openWindowKeys = openWindowKeys,
                    baseWallsOverride = goalStructuralBase
                )
            ) {
                continue
            }
            return ReachableAnchorResult(
                anchor = InteractionAnchor(clamped.x, clamped.z, cand.yawDeg),
                landX = last.x,
                landZ = last.z,
                reachedFloor = last.floor
            )
        }
        return null
    }

    /**
     * Picks a safe parking position **beside** the woodshed (never inside it or clipping walls/fences)
     * when unloading logs from the wheelbarrow.
     */
    fun findWoodshedUnloadSpot(
        woodshedDecor: com.example.data.model.GardenDecor,
        otherWalls: List<WallBox>,
        baseWallsOverride: List<WallBox>? = null
    ): Point2D {
        val wx = normToWorldX(woodshedDecor.posX)
        val wz = normToWorldZ(woodshedDecor.posY)
        val s = woodshedDecor.scale.toFloat().coerceIn(0.45f, 2.0f)
        val shedBox = decorCollisionBox(woodshedDecor)
        val rad = Math.toRadians(woodshedDecor.rotationDeg)
        val cosA = kotlin.math.cos(rad).toFloat()
        val sinA = kotlin.math.sin(rad).toFloat()
        val candidates = listOf(
            // Preferred left & right sides beside the woodshed
            (1.68f * s) to (0.15f * s),
            (-1.68f * s) to (0.15f * s),
            (1.95f * s) to (0.65f * s),
            (-1.95f * s) to (0.65f * s),
            // Fallback in front of the woodshed outside collision
            0f to (1.55f * s)
        ).map { (lx, lz) ->
            Point2D(
                (wx + lx * cosA - lz * sinA).coerceIn(-13.2f, 13.2f),
                (wz + lx * sinA + lz * cosA).coerceIn(-12.0f, 12.2f)
            )
        }
        val pad = 0.56f
        for (pt in candidates) {
            val hitsShed = shedBox != null &&
                pt.x > shedBox.minX - pad && pt.x < shedBox.maxX + pad &&
                pt.z > shedBox.minZ - pad && pt.z < shedBox.maxZ + pad
            if (!hitsShed && !isBlockedByWall(pt.x, pt.z, pad, otherWalls, baseWallsOverride)) {
                return pt
            }
        }
        return clampOutsideWalls(
            (wx + 1.85f * s).coerceIn(-13.2f, 13.2f),
            wz.coerceIn(-12.0f, 12.2f),
            pad,
            otherWalls,
            baseWallsOverride
        )
    }

    /**
     * Determines whether a mounted horse may navigate to `(wx, wz)`:
     * - Anywhere outside the farmhouse is allowed.
     * - Inside the farmhouse footprint, allowed ONLY when the destination lies inside an open-sky
     *   enclosed interior courtyard (no roof covering the cell), allowing pass-through from the house.
     */
    fun canHorseEnterDestination(
        wx: Float,
        wz: Float,
        customWalls: List<com.example.data.model.HouseWallSegment>,
        customRoofs: List<com.example.data.model.CustomRoofSpec> = emptyList(),
        hox: Float = activeHouseOffsetX,
        hoz: Float = activeHouseOffsetZ
    ): Boolean {
        if (!isInsideHouse(wx, wz, hox, hoz)) return true
        // If there are custom interior walls creating a courtyard pocket with no roof covering `(wx, wz)`:
        val roofCovers = customRoofs.any { roof ->
            roof.style != "none" && roof.floor <= 1 &&
                roof.effectiveRects.any { r -> wx in r.minX..r.maxX && wz in r.minZ..r.maxZ }
        }
        val hasInteriorWalls = customWalls.any {
            !it.isOutdoorBarrier && !it.id.startsWith("hw_") && it.floor <= 1 &&
                isInsideHouse((it.x0 + it.x1) * 0.5f, (it.z0 + it.z1) * 0.5f, hox, hoz)
        }
        return hasInteriorWalls && !roofCovers
    }

    /**
     * Validates drag-built wall segment against protected obstacles:
     * wishing well, side forest grove, woodshed, barn, and planted plots!
     */
    fun validateWallPlacement(
        x0: Float,
        z0: Float,
        x1: Float,
        z1: Float,
        decorItems: List<com.example.data.model.GardenDecor>,
        plots: List<com.example.data.model.GardenPlot>
    ): WallValidationResult {
        val len = kotlin.math.hypot(x1 - x0, z1 - z0)
        if (len < 0.48f) return WallValidationResult(false, "Duvar en az 0.5 m olmalı.")
        val steps = (len / 0.25f).toInt().coerceAtLeast(3)
        for (i in 0..steps) {
            val t = i.toFloat() / steps.toFloat()
            val px = x0 + (x1 - x0) * t
            val pz = z0 + (z1 - z0) * t
            if (px < -13.9f || px > 13.9f || pz < -12.7f || pz > 12.7f) {
                return WallValidationResult(false, "Bahçe çitinin dışına duvar çekilemez.")
            }
            if (isInForestZone(px, pz)) {
                return WallValidationResult(false, "Orman alanına duvar çekilemez.")
            }
            if (isInsideBarn(px, pz)) {
                return WallValidationResult(false, "Ahırın içine duvar çekilemez.")
            }
            // Block wishing well & woodshed
            for (d in decorItems) {
                if (d.accessoryId == "wishing_well" || d.accessoryId == "woodshed") {
                    val wx = normToWorldX(d.posX)
                    val wz = normToWorldZ(d.posY)
                    val rad = if (d.accessoryId == "woodshed") 1.15f else 0.95f
                    if (kotlin.math.hypot(px - wx, pz - wz) < rad) {
                        val name = if (d.accessoryId == "wishing_well") "Kuyu" else "Odunluk"
                        return WallValidationResult(false, "$name üzerine duvar çekilemez.")
                    }
                }
            }
            // Block planted/dug plots
            val slot = plotIndexAt(px, pz)
            if (slot != null) {
                val p = plots.firstOrNull { it.slotIndex.toInt() == slot }
                if (p != null && (p.species.isNotBlank() || p.soilState != "grass")) {
                    return WallValidationResult(false, "Ekili tarla karesine duvar çekilemez.")
                }
            }
        }
        return WallValidationResult(true)
    }

    /**
     * Flood-fills outside the default house footprint to detect newly enclosed 4-sided wall areas
     * and returns 1m x 1m world grid cells that automatically receive basic düz beton flooring!
     */
    fun computeEnclosedConcreteCells(
        customWalls: List<com.example.data.model.HouseWallSegment>,
        hox: Float = activeHouseOffsetX,
        hoz: Float = activeHouseOffsetZ,
        box: Float = activeBarnOffsetX,
        boz: Float = activeBarnOffsetZ
    ): List<Pair<Float, Float>> {
        val structural = customWalls.filterNot { it.isOutdoorBarrier }
        if (structural.isEmpty()) return emptyList()
        val cellSize = 1.0f
        val minX = -14; val maxX = 14
        val minZ = -13; val maxZ = 13
        val cols = maxX - minX + 1
        val rows = maxZ - minZ + 1
        val baseHouseWallBoxes = houseWallsWithOffset(hox, hoz)
        val wallBoxes = ArrayList<WallBox>(baseHouseWallBoxes.size + structural.size)
        if (structural.none { it.id.startsWith("hw_") }) {
            wallBoxes.addAll(baseHouseWallBoxes)
        }
        wallBoxes.addAll(customWallsToBoxes(structural))

        fun isEdgeBlocked(x0: Float, z0: Float, x1: Float, z1: Float): Boolean {
            val loX = minOf(x0, x1)
            val hiX = maxOf(x0, x1)
            val loZ = minOf(z0, z1)
            val hiZ = maxOf(z0, z1)
            for (w in wallBoxes) {
                val overlapX = hiX >= w.minX && loX <= w.maxX
                val overlapZ = hiZ >= w.minZ && loZ <= w.maxZ
                if (overlapX && overlapZ) return true
            }
            return false
        }

        // BFS from outer courtyard perimeter to mark exterior open air using edge-crossing tests
        val exterior = BooleanArray(cols * rows)
        val queue = IntArray(cols * rows)
        var head = 0; var tail = 0
        fun cellX(c: Int): Float = minX + c + 0.5f
        fun cellZ(r: Int): Float = minZ + r + 0.5f

        fun enqueueBoundary(c: Int, r: Int) {
            if (c !in 0 until cols || r !in 0 until rows) return
            val idx = r * cols + c
            if (exterior[idx] || isInsideHouse(cellX(c), cellZ(r), hox, hoz)) return
            exterior[idx] = true
            queue[tail++] = idx
        }
        for (c in 0 until cols) { enqueueBoundary(c, 0); enqueueBoundary(c, rows - 1) }
        for (r in 0 until rows) { enqueueBoundary(0, r); enqueueBoundary(cols - 1, r) }

        val dxs = intArrayOf(1, -1, 0, 0)
        val dzs = intArrayOf(0, 0, 1, -1)
        while (head < tail) {
            val cur = queue[head++]
            val cc = cur % cols
            val cr = cur / cols
            val cx = cellX(cc)
            val cz = cellZ(cr)
            for (i in 0 until 4) {
                val nc = cc + dxs[i]
                val nr = cr + dzs[i]
                if (nc !in 0 until cols || nr !in 0 until rows) continue
                val nIdx = nr * cols + nc
                if (exterior[nIdx]) continue
                val nx = cellX(nc)
                val nz = cellZ(nr)
                if (isInsideHouse(nx, nz, hox, hoz)) continue
                if (isEdgeBlocked(cx, cz, nx, nz)) continue
                exterior[nIdx] = true
                queue[tail++] = nIdx
            }
        }
        val enclosed = ArrayList<Pair<Float, Float>>()
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val idx = r * cols + c
                val cx = cellX(c)
                val cz = cellZ(r)
                if (!exterior[idx] && !isInsideHouse(cx, cz, hox, hoz) && !isInsideBarn(cx, cz, box, boz)) {
                    enclosed.add(cx * cellSize to cz * cellSize)
                }
            }
        }
        return enclosed
    }

    /**
     * Computes exact bounding rectangle of the contiguous enclosed room/building at `(wx, wz)`
     * so users can snap a roof onto any enclosed custom room or wall enclosure!
     */
    fun findEnclosedRoomBoundsAt(
        wx: Float,
        wz: Float,
        customWalls: List<com.example.data.model.HouseWallSegment>,
        hox: Float = activeHouseOffsetX,
        hoz: Float = activeHouseOffsetZ,
        box: Float = activeBarnOffsetX,
        boz: Float = activeBarnOffsetZ
    ): WallBox? {
        val cells = computeEnclosedConcreteCells(customWalls, hox, hoz, box, boz)
        if (cells.isEmpty()) return null
        val cellSet = HashSet<Pair<Int, Int>>(cells.size)
        for ((cx, cz) in cells) {
            cellSet.add(kotlin.math.floor(cx).toInt() to kotlin.math.floor(cz).toInt())
        }
        val startGx = kotlin.math.floor(wx).toInt()
        val startGz = kotlin.math.floor(wz).toInt()
        val seed = if ((startGx to startGz) in cellSet) (startGx to startGz)
        else cellSet.minByOrNull { (gx, gz) ->
            val dx = gx + 0.5f - wx; val dz = gz + 0.5f - wz
            dx * dx + dz * dz
        } ?: return null
        val dxSeed = seed.first + 0.5f - wx; val dzSeed = seed.second + 0.5f - wz
        if (dxSeed * dxSeed + dzSeed * dzSeed > 9.0f) return null

        val visited = HashSet<Pair<Int, Int>>()
        val q = ArrayDeque<Pair<Int, Int>>()
        visited.add(seed); q.add(seed)
        var minGx = seed.first; var maxGx = seed.first
        var minGz = seed.second; var maxGz = seed.second
        val dirs = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
        while (q.isNotEmpty()) {
            val cur = q.removeFirst()
            minGx = min(minGx, cur.first); maxGx = max(maxGx, cur.first)
            minGz = min(minGz, cur.second); maxGz = max(maxGz, cur.second)
            for ((dx, dz) in dirs) {
                val nxt = (cur.first + dx) to (cur.second + dz)
                if (nxt in cellSet && nxt !in visited) {
                    visited.add(nxt); q.add(nxt)
                }
            }
        }
        return WallBox(minGx.toFloat(), (maxGx + 1).toFloat(), minGz.toFloat(), (maxGz + 1).toFloat())
    }

    /**
     * Shapes a roof automatically along the building's walls:
     * 1) Enclosed custom room bounds if available,
     * 2) Connected custom wall cluster footprint if tapped inside/near open-sided or L-shaped walls,
     * 3) Main house footprint if tapped over the farmhouse,
     * 4) Grid-snapped 4m x 4m free roof if tapped in open space away from walls.
     */
    fun findRoofBoundsAlongWallsAt(
        wx: Float,
        wz: Float,
        customWalls: List<com.example.data.model.HouseWallSegment>,
        hox: Float = activeHouseOffsetX,
        hoz: Float = activeHouseOffsetZ,
        box: Float = activeBarnOffsetX,
        boz: Float = activeBarnOffsetZ
    ): WallBox {
        findEnclosedRoomBoundsAt(wx, wz, customWalls, hox, hoz, box, boz)?.let { return it }

        // Check nearest connected custom wall cluster (non-base house walls first so extensions snap tightly!)
        fun distToWall(w: com.example.data.model.HouseWallSegment): Float {
            val dx = w.x1 - w.x0; val dz = w.z1 - w.z0
            val lenSq = dx * dx + dz * dz
            val t = if (lenSq > 1e-4f) (((wx - w.x0) * dx + (wz - w.z0) * dz) / lenSq).coerceIn(0f, 1f) else 0f
            return kotlin.math.hypot(wx - (w.x0 + dx * t), wz - (w.z0 + dz * t))
        }
        val customOnly = customWalls.filter { !it.id.startsWith("hw_") && !it.isOutdoorBarrier }
        val nearestCustom = customOnly.minByOrNull { distToWall(it) }
        if (nearestCustom != null && distToWall(nearestCustom) <= 3.5f) {
            val clusterIds = findConnectedWallClusterIds(customOnly, nearestCustom.id)
            connectedComponentBounds(customOnly, clusterIds)?.let { b ->
                val minW = max(b.maxX - b.minX, 2.2f)
                val minD = max(b.maxZ - b.minZ, 2.2f)
                val cx = (b.minX + b.maxX) * 0.5f
                val cz = (b.minZ + b.maxZ) * 0.5f
                return WallBox(cx - minW * 0.5f, cx + minW * 0.5f, cz - minD * 0.5f, cz + minD * 0.5f)
            }
        }

        // Main farmhouse bounds if tapped over/along the house
        val hx0 = HOUSE_MIN_X + hox; val hx1 = HOUSE_MAX_X + hox
        val hz0 = HOUSE_MIN_Z + hoz; val hz1 = HOUSE_MAX_Z + hoz
        if (wx in (hx0 - 1.5f)..(hx1 + 1.5f) && wz in (hz0 - 1.5f)..(hz1 + 1.5f)) {
            return WallBox(hx0, hx1, hz0, hz1)
        }

        // Free grid-snapped 4m x 4m roof fallback
        val gx = kotlin.math.floor(wx).toFloat()
        val gz = kotlin.math.floor(wz).toFloat()
        return WallBox(
            (gx - 1.5f).coerceAtLeast(-13.8f),
            (gx + 2.5f).coerceAtMost(13.8f),
            (gz - 1.5f).coerceAtLeast(-12.8f),
            (gz + 2.5f).coerceAtMost(12.8f)
        )
    }

    fun isBlockedByWall(
        wx: Float,
        wz: Float,
        pad: Float = 0.28f,
        extraWalls: List<WallBox> = emptyList(),
        baseWallsOverride: List<WallBox>? = null
    ): Boolean {
        val base = baseWallsOverride ?: solidWalls
        for (w in base) {
            if (wx >= w.minX - pad && wx <= w.maxX + pad && wz >= w.minZ - pad && wz <= w.maxZ + pad) {
                return true
            }
        }
        for (w in extraWalls) {
            if (wx >= w.minX - pad && wx <= w.maxX + pad && wz >= w.minZ - pad && wz <= w.maxZ + pad) {
                return true
            }
        }
        return false
    }

    /**
     * Pushes a circle of radius `pad` cleanly outside any intersecting wall so avatars
     * slide along walls smoothly and NEVER clip through them!
     */
    fun clampOutsideWalls(
        wx: Float,
        wz: Float,
        pad: Float = 0.28f,
        extraWalls: List<WallBox> = emptyList(),
        baseWallsOverride: List<WallBox>? = null
    ): Point2D {
        val minBoundX = if (wz in (FOREST_MIN_Z + 0.3f)..(FOREST_MAX_Z - 0.3f)) FOREST_MIN_X + 0.45f else -13.9f
        var x = wx.coerceIn(minBoundX, 13.9f)
        var z = wz.coerceIn(-12.6f, 12.8f)
        val base = baseWallsOverride ?: solidWalls
        val allLists = if (extraWalls.isEmpty()) listOf(base) else listOf(base, extraWalls)
        repeat(2) {
            for (list in allLists) {
                for (w in list) {
                    val ex0 = w.minX - pad; val ex1 = w.maxX + pad
                    val ez0 = w.minZ - pad; val ez1 = w.maxZ + pad
                    if (x > ex0 && x < ex1 && z > ez0 && z < ez1) {
                        val pushLeft = x - ex0
                        val pushRight = ex1 - x
                        val pushBack = z - ez0
                        val pushFront = ez1 - z
                        val minPush = min(min(pushLeft, pushRight), min(pushBack, pushFront))
                        when (minPush) {
                            pushLeft -> x = ex0
                            pushRight -> x = ex1
                            pushBack -> z = ez0
                            else -> z = ez1
                        }
                    }
                }
            }
        }
        return Point2D(x, z)
    }

    private fun segmentClear(
        ax: Float,
        az: Float,
        bx: Float,
        bz: Float,
        pad: Float,
        extraWalls: List<WallBox> = emptyList(),
        baseWallsOverride: List<WallBox>? = null
    ): Boolean {
        val dist = sqrt((bx - ax) * (bx - ax) + (bz - az) * (bz - az))
        val steps = (dist / 0.22f).toInt().coerceAtLeast(2)
        for (i in 1 until steps) {
            val t = i.toFloat() / steps.toFloat()
            val px = ax + (bx - ax) * t
            val pz = az + (bz - az) * t
            if (isBlockedByWall(px, pz, pad, extraWalls, baseWallsOverride)) return false
        }
        return true
    }

    // Navigation grid constants (0.5m resolution -> 84 x 54 = 4,536 cells, < 0.7ms BFS!)
    private const val NAV_MIN_X = -26.8f
    private const val NAV_MIN_Z = -13.0f
    private const val NAV_STEP = 0.5f
    private const val NAV_COLS = 84
    private const val NAV_ROWS = 54

    /**
     * Finds a smooth, wall-free walking path through real doorways using BFS + line-of-sight pruning.
     */
    fun findPathAroundWalls(
        startX: Float,
        startZ: Float,
        endX: Float,
        endZ: Float,
        extraWalls: List<WallBox> = emptyList(),
        baseWallsOverride: List<WallBox>? = null
    ): List<Point2D> {
        val pad = 0.26f
        val sPt = clampOutsideWalls(startX, startZ, pad, extraWalls, baseWallsOverride)
        val ePt = clampOutsideWalls(endX, endZ, pad, extraWalls, baseWallsOverride)
        if (segmentClear(sPt.x, sPt.z, ePt.x, ePt.z, pad, extraWalls, baseWallsOverride)) {
            return listOf(ePt)
        }
        fun toCol(x: Float) = ((x - NAV_MIN_X) / NAV_STEP).toInt().coerceIn(0, NAV_COLS - 1)
        fun toRow(z: Float) = ((z - NAV_MIN_Z) / NAV_STEP).toInt().coerceIn(0, NAV_ROWS - 1)
        fun toWorldX(c: Int) = NAV_MIN_X + (c + 0.5f) * NAV_STEP
        fun toWorldZ(r: Int) = NAV_MIN_Z + (r + 0.5f) * NAV_STEP

        val sc = toCol(sPt.x); val sr = toRow(sPt.z)
        val ec = toCol(ePt.x); val er = toRow(ePt.z)
        val total = NAV_COLS * NAV_ROWS
        val parent = IntArray(total) { -1 }
        val visited = BooleanArray(total)
        val queue = IntArray(total)
        var head = 0; var tail = 0

        val startIdx = sr * NAV_COLS + sc
        val endIdx = er * NAV_COLS + ec
        visited[startIdx] = true
        queue[tail++] = startIdx

        val dcs = intArrayOf(1, -1, 0, 0, 1, 1, -1, -1)
        val drs = intArrayOf(0, 0, 1, -1, 1, -1, 1, -1)
        var found = false

        while (head < tail) {
            val cur = queue[head++]
            if (cur == endIdx) {
                found = true
                break
            }
            val cc = cur % NAV_COLS
            val cr = cur / NAV_COLS
            for (k in 0 until 8) {
                val nc = cc + dcs[k]
                val nr = cr + drs[k]
                if (nc !in 0 until NAV_COLS || nr !in 0 until NAV_ROWS) continue
                val nIdx = nr * NAV_COLS + nc
                if (visited[nIdx]) continue
                val wx = toWorldX(nc); val wz = toWorldZ(nr)
                if (nIdx != endIdx && isBlockedByWall(wx, wz, pad, extraWalls, baseWallsOverride)) continue
                // Prevent cutting diagonally across wall corners
                if (k >= 4) {
                    if (isBlockedByWall(toWorldX(cc + dcs[k]), toWorldZ(cr), pad, extraWalls, baseWallsOverride) ||
                        isBlockedByWall(toWorldX(cc), toWorldZ(cr + drs[k]), pad, extraWalls, baseWallsOverride)
                    ) continue
                }
                visited[nIdx] = true
                parent[nIdx] = cur
                queue[tail++] = nIdx
            }
        }

        if (!found) {
            // Pick the visited cell closest to the requested goal so tapping behind/inside an obstacle
            // smoothly routes around it and stops right at the nearest reachable edge!
            var bestIdx = startIdx
            var bestDistSq = Float.MAX_VALUE
            for (idx in 0 until total) {
                if (!visited[idx] || idx == startIdx) continue
                val vx = toWorldX(idx % NAV_COLS)
                val vz = toWorldZ(idx / NAV_COLS)
                val dx = vx - ePt.x
                val dz = vz - ePt.z
                val d2 = dx * dx + dz * dz
                if (d2 < bestDistSq) {
                    bestDistSq = d2
                    bestIdx = idx
                }
            }
            if (bestIdx == startIdx) return listOf(sPt)
            val fallback = ArrayList<Point2D>()
            var trace = bestIdx
            while (trace != -1 && trace != startIdx) {
                fallback.add(Point2D(toWorldX(trace % NAV_COLS), toWorldZ(trace / NAV_COLS)))
                trace = parent[trace]
            }
            fallback.reverse()
            return fallback
        }
        val raw = ArrayList<Point2D>()
        var trace = endIdx
        while (trace != -1 && trace != startIdx) {
            raw.add(Point2D(toWorldX(trace % NAV_COLS), toWorldZ(trace / NAV_COLS)))
            trace = parent[trace]
        }
        raw.reverse()
        if (raw.isNotEmpty()) raw[raw.lastIndex] = ePt else raw.add(ePt)

        // Greedy line-of-sight smoothing for natural straight doorway strides!
        val smooth = ArrayList<Point2D>()
        var anchorX = sPt.x
        var anchorZ = sPt.z
        var i = 0
        while (i < raw.size) {
            var farthest = i
            var j = raw.size - 1
            while (j > i) {
                if (segmentClear(anchorX, anchorZ, raw[j].x, raw[j].z, pad, extraWalls, baseWallsOverride)) {
                    farthest = j
                    break
                }
                j--
            }
            val next = raw[farthest]
            smooth.add(next)
            anchorX = next.x
            anchorZ = next.z
            i = farthest + 1
        }
        return smooth
    }

    // --- Multi-Floor & Vertical Circulation (Stairs / Ladders) ---

    const val FLOOR_2_SLAB_THICKNESS = 0.18f

    /** Clamp a story height within the supported wall height bounds, falling back safely for NaN/Inf. */
    fun clampStoryHeight(h: Float): Float =
        if (!h.isFinite()) WALL_HEIGHT else h.coerceIn(FarmWallGeometry.MIN_WALL_HEIGHT, FarmWallGeometry.MAX_WALL_HEIGHT)

    /**
     * Derives a building floor's story height from its wall segments.
     * Full-height walls (`>= MIN_FULL_STORY_HEIGHT`) dominate so standalone half/decorative walls
     * never pull the ceiling down; if every wall on the floor is low, their max height is honored.
     */
    fun storyHeightFromWalls(
        walls: List<com.example.data.model.HouseWallSegment>,
        fallback: Float = WALL_HEIGHT
    ): Float {
        val structural = walls.filterNot { it.isOutdoorBarrier }
        if (structural.isEmpty()) return fallback
        val valid = structural.filter { it.height.isFinite() }
        if (valid.isEmpty()) return fallback
        val full = valid.filter { it.height >= MIN_FULL_STORY_HEIGHT }
        val pool = if (full.isNotEmpty()) full else valid
        return pool.maxOf { clampStoryHeight(it.height) }
    }

    /**
     * Recomputes dynamic story heights for the main house and every detached Floor-2 building
     * component from current wall data. Call whenever walls, floor overrides, or building offsets change.
     */
    fun syncFloorHeights(
        walls: List<com.example.data.model.HouseWallSegment>,
        floorOverrides: List<com.example.data.model.HouseFloorOverride>,
        hox: Float = activeHouseOffsetX,
        hoz: Float = activeHouseOffsetZ
    ) {
        val houseF2Cells = houseElevatedFloor2Cells(floorOverrides, hox, hoz)
        activeHouseF2Cells = houseF2Cells
        activeWallsForHeightLookup = walls

        val houseConnectedF1Ids = houseConnectedFloor1WallIds(walls, hox, hoz)
        val houseF1Walls = walls.filter {
            it.floor <= 1 && (it.id.startsWith("hw_") || it.id in houseConnectedF1Ids)
        }
        val h1 = storyHeightFromWalls(houseF1Walls, WALL_HEIGHT)

        val hx0 = HOUSE_MIN_X + hox - 0.35f
        val hx1 = HOUSE_MAX_X + hox + 0.35f
        val hz0 = HOUSE_MIN_Z + hoz - 0.35f
        val hz1 = HOUSE_MAX_Z + hoz + 0.35f
        fun isHouseF2Wall(w: com.example.data.model.HouseWallSegment): Boolean {
            if (w.id.startsWith("hw_")) return true
            val cx = (w.x0 + w.x1) * 0.5f
            val cz = (w.z0 + w.z1) * 0.5f
            if (cx in hx0..hx1 && cz in hz0..hz1) return true
            val cell = kotlin.math.floor(cx).toInt() to kotlin.math.floor(cz).toInt()
            return cell in houseF2Cells
        }
        val houseF2Walls = walls.filter { it.floor >= 2 && isHouseF2Wall(it) }
        val h2 = storyHeightFromWalls(houseF2Walls, WALL_HEIGHT)

        val detachedF1Walls = walls.filter {
            it.floor <= 1 && !it.id.startsWith("hw_") && !it.id.startsWith("bw_") && it.id !in houseConnectedF1Ids
        }
        val detachedF2Walls = walls.filter { it.floor >= 2 && !isHouseF2Wall(it) }

        val detachedF2Cells = HashSet<Pair<Int, Int>>()
        for (ov in floorOverrides) {
            if (ov.floor >= 2 && ov.styleId != com.example.data.model.REMOVED_FLOOR_STYLE) {
                val cell = ov.gx to ov.gz
                if (cell !in houseF2Cells) detachedF2Cells.add(cell)
            }
        }

        val cellH1 = HashMap<Pair<Int, Int>, Float>()
        val cellH2 = HashMap<Pair<Int, Int>, Float>()
        val visited = HashSet<Pair<Int, Int>>()
        val dirs = arrayOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
        for (start in detachedF2Cells) {
            if (!visited.add(start)) continue
            val comp = ArrayList<Pair<Int, Int>>()
            val q = ArrayDeque<Pair<Int, Int>>()
            q.add(start)
            var minX = start.first.toFloat()
            var maxX = start.first + 1f
            var minZ = start.second.toFloat()
            var maxZ = start.second + 1f
            while (q.isNotEmpty()) {
                val cur = q.removeFirst()
                comp.add(cur)
                if (cur.first < minX) minX = cur.first.toFloat()
                if (cur.first + 1f > maxX) maxX = cur.first + 1f
                if (cur.second < minZ) minZ = cur.second.toFloat()
                if (cur.second + 1f > maxZ) maxZ = cur.second + 1f
                for ((dx, dz) in dirs) {
                    val nxt = (cur.first + dx) to (cur.second + dz)
                    if (nxt in detachedF2Cells && visited.add(nxt)) q.add(nxt)
                }
            }
            val supportF1 = detachedF1Walls.filter { w ->
                maxOf(w.x0, w.x1) >= minX - 0.35f && minOf(w.x0, w.x1) <= maxX + 0.35f &&
                    maxOf(w.z0, w.z1) >= minZ - 0.35f && minOf(w.z0, w.z1) <= maxZ + 0.35f
            }
            val supportF2 = detachedF2Walls.filter { w ->
                maxOf(w.x0, w.x1) >= minX - 0.35f && minOf(w.x0, w.x1) <= maxX + 0.35f &&
                    maxOf(w.z0, w.z1) >= minZ - 0.35f && minOf(w.z0, w.z1) <= maxZ + 0.35f
            }
            val ch1 = storyHeightFromWalls(supportF1, WALL_HEIGHT)
            val ch2 = storyHeightFromWalls(supportF2, WALL_HEIGHT)
            for (c in comp) {
                cellH1[c] = ch1
                cellH2[c] = ch2
            }
        }

        val c1Default = if (cellH1.isNotEmpty()) {
            cellH1.values.first()
        } else {
            storyHeightFromWalls(detachedF1Walls, WALL_HEIGHT)
        }
        val c2Default = if (cellH2.isNotEmpty()) {
            cellH2.values.first()
        } else {
            storyHeightFromWalls(detachedF2Walls, WALL_HEIGHT)
        }

        activeHouseFloor1Height = h1
        activeHouseFloor2Height = h2
        activeCustomFloor1Height = c1Default
        activeCustomFloor2Height = c2Default
        activeCustomFloor1HeightsByCell = cellH1
        activeCustomFloor2HeightsByCell = cellH2

        var digest = 17
        digest = 31 * digest + (h1 * 100f).toInt()
        digest = 31 * digest + (h2 * 100f).toInt()
        digest = 31 * digest + (c1Default * 100f).toInt()
        digest = 31 * digest + (c2Default * 100f).toInt()
        for ((cell, hv) in cellH1.entries.sortedWith(compareBy({ it.key.first }, { it.key.second }))) {
            digest = 31 * digest + cell.first
            digest = 31 * digest + cell.second
            digest = 31 * digest + (hv * 100f).toInt()
        }
        activeFloorHeightsDigest = digest
    }

    /** Resets dynamic story heights back to default WALL_HEIGHT (useful for tests or clean resets). */
    fun resetFloorHeightsToDefault() {
        activeHouseFloor1Height = WALL_HEIGHT
        activeHouseFloor2Height = WALL_HEIGHT
        activeCustomFloor1Height = WALL_HEIGHT
        activeCustomFloor2Height = WALL_HEIGHT
        activeCustomFloor1HeightsByCell = emptyMap()
        activeCustomFloor2HeightsByCell = emptyMap()
        activeWallsForHeightLookup = emptyList()
        activeFloorHeightsDigest = 0
    }

    /** Returns the active story height for `floor` (1 or 2) at an optional world position. */
    fun storyHeight(
        floor: Int,
        isHouse: Boolean = true,
        wx: Float? = null,
        wz: Float? = null
    ): Float {
        if (isHouse) {
            return if (floor <= 1) activeHouseFloor1Height else activeHouseFloor2Height
        }
        if (wx != null && wz != null) {
            val map = if (floor <= 1) activeCustomFloor1HeightsByCell else activeCustomFloor2HeightsByCell
            val cell = kotlin.math.floor(wx).toInt() to kotlin.math.floor(wz).toInt()
            map[cell]?.let { return it }
            // Check immediate neighbors for walls sitting directly on slab edges
            for ((dx, dz) in arrayOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)) {
                map[(cell.first + dx) to (cell.second + dz)]?.let { return it }
            }
            // Fallback for detached single-story buildings or rects not yet in Floor-2 cell map
            val walls = activeWallsForHeightLookup
            if (walls.isNotEmpty()) {
                val targetFloor = floor.coerceIn(1, com.example.data.model.MAX_HOUSE_FLOORS)
                val matching = walls.filter { w ->
                    w.floor.coerceIn(1, com.example.data.model.MAX_HOUSE_FLOORS) == targetFloor &&
                        !w.id.startsWith("hw_") && !w.id.startsWith("bw_") &&
                        wx in (minOf(w.x0, w.x1) - 0.55f)..(maxOf(w.x0, w.x1) + 0.55f) &&
                        wz in (minOf(w.z0, w.z1) - 0.55f)..(maxOf(w.z0, w.z1) + 0.55f)
                }
                if (matching.isNotEmpty()) return storyHeightFromWalls(matching, WALL_HEIGHT)
            }
        }
        return if (floor <= 1) activeCustomFloor1Height else activeCustomFloor2Height
    }

    /** Single source of truth for the walkable top elevation of floor 1..5. */
    fun floorBaseY(
        floor: Int,
        isHouse: Boolean = true,
        wx: Float? = null,
        wz: Float? = null
    ): Float {
        var y = if (isHouse) HOUSE_FLOOR_Y else 0f
        val safeFloor = floor.coerceIn(1, com.example.data.model.MAX_HOUSE_FLOORS)
        for (f in 1 until safeFloor) {
            y += storyHeight(f, isHouse, wx, wz)
        }
        return y
    }

    /** Computes exact roof seating elevation matching the supporting building's floor 1 (+ floor 2) wall height. */
    fun roofBaseYForRect(
        minX: Float,
        minZ: Float,
        maxX: Float,
        maxZ: Float,
        isBaseHouse: Boolean,
        isFloor2: Boolean,
        walls: List<com.example.data.model.HouseWallSegment> = activeWallsForHeightLookup,
        hox: Float = activeHouseOffsetX,
        hoz: Float = activeHouseOffsetZ
    ): Float {
        val cx = (minX + maxX) * 0.5f
        val cz = (minZ + maxZ) * 0.5f
        val onHouseLevel = isBaseHouse || isPointOnHouseFloor2(cx, cz, hox, hoz)
        if (onHouseLevel) {
            val h1 = activeHouseFloor1Height
            val h2 = if (isFloor2) activeHouseFloor2Height else 0f
            return HOUSE_FLOOR_Y + h1 + h2 - 0.05f
        }
        val overlappingF1 = walls.filter { w ->
            w.floor <= 1 && !w.id.startsWith("hw_") && !w.id.startsWith("bw_") &&
                maxOf(w.x0, w.x1) >= minX - 0.40f && minOf(w.x0, w.x1) <= maxX + 0.40f &&
                maxOf(w.z0, w.z1) >= minZ - 0.40f && minOf(w.z0, w.z1) <= maxZ + 0.40f
        }
        val h1 = if (overlappingF1.isNotEmpty()) {
            storyHeightFromWalls(overlappingF1, WALL_HEIGHT)
        } else {
            storyHeight(1, false, cx, cz)
        }
        val h2 = if (isFloor2) {
            val overlappingF2 = walls.filter { w ->
                w.floor >= 2 && !w.id.startsWith("hw_") && !w.id.startsWith("bw_") &&
                    maxOf(w.x0, w.x1) >= minX - 0.40f && minOf(w.x0, w.x1) <= maxX + 0.40f &&
                    maxOf(w.z0, w.z1) >= minZ - 0.40f && minOf(w.z0, w.z1) <= maxZ + 0.40f
            }
            if (overlappingF2.isNotEmpty()) {
                storyHeightFromWalls(overlappingF2, WALL_HEIGHT)
            } else {
                storyHeight(2, false, cx, cz)
            }
        } else 0f
        return h1 + h2 - 0.04f
    }

    /**
     * Returns all active Floor-2 grid cells `(gx, gz)` that belong to the main house OR any
     * Floor-2 extension directly connected to it so the whole upper floor stays perfectly level.
     */
    fun houseElevatedFloor2Cells(
        floorOverrides: List<com.example.data.model.HouseFloorOverride>,
        hox: Float = activeHouseOffsetX,
        hoz: Float = activeHouseOffsetZ
    ): Set<Pair<Int, Int>> {
        val activeF2 = HashSet<Pair<Int, Int>>()
        for (ov in floorOverrides) {
            if (ov.floor >= 2 && ov.styleId != com.example.data.model.REMOVED_FLOOR_STYLE) {
                activeF2.add(ov.gx to ov.gz)
            }
        }
        if (activeF2.isEmpty()) return emptySet()
        val hx0 = HOUSE_MIN_X + hox + 0.05f
        val hx1 = HOUSE_MAX_X + hox - 0.05f
        val hz0 = HOUSE_MIN_Z + hoz + 0.05f
        val hz1 = HOUSE_MAX_Z + hoz - 0.05f
        val elevated = HashSet<Pair<Int, Int>>()
        val q = ArrayDeque<Pair<Int, Int>>()
        for (cell in activeF2) {
            val overlapsHouse = (cell.first + 1f) > hx0 && cell.first.toFloat() < hx1 &&
                (cell.second + 1f) > hz0 && cell.second.toFloat() < hz1
            if (overlapsHouse) {
                elevated.add(cell)
                q.add(cell)
            }
        }
        val dirs = arrayOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
        while (q.isNotEmpty()) {
            val cur = q.removeFirst()
            for ((dx, dz) in dirs) {
                val nxt = (cur.first + dx) to (cur.second + dz)
                if (nxt in activeF2 && elevated.add(nxt)) {
                    q.add(nxt)
                }
            }
        }
        return elevated
    }

    fun isPointOnHouseFloor2(
        wx: Float,
        wz: Float,
        hox: Float = activeHouseOffsetX,
        hoz: Float = activeHouseOffsetZ
    ): Boolean {
        if (isInsideHouse(wx, wz, hox, hoz)) return true
        val cell = kotlin.math.floor(wx).toInt() to kotlin.math.floor(wz).toInt()
        return cell in activeHouseF2Cells
    }

    /**
     * Identifies non-`hw_` Floor-1 custom walls that are attached to the main farmhouse footprint or
     * any `hw_` wall so house wings align flush at `HOUSE_FLOOR_Y`..`HOUSE_FLOOR_Y + WALL_HEIGHT`.
     */
    fun houseConnectedFloor1WallIds(
        walls: List<com.example.data.model.HouseWallSegment>,
        hox: Float = activeHouseOffsetX,
        hoz: Float = activeHouseOffsetZ
    ): Set<String> {
        val customF1 = walls.filter { !it.id.startsWith("hw_") && !it.isOutdoorBarrier && it.floor <= 1 }
        if (customF1.isEmpty()) return emptySet()
        val hx0 = HOUSE_MIN_X + hox - 0.35f
        val hx1 = HOUSE_MAX_X + hox + 0.35f
        val hz0 = HOUSE_MIN_Z + hoz - 0.35f
        val hz1 = HOUSE_MAX_Z + hoz + 0.35f
        fun touchesHouse(w: com.example.data.model.HouseWallSegment): Boolean =
            (w.x0 in hx0..hx1 && w.z0 in hz0..hz1) || (w.x1 in hx0..hx1 && w.z1 in hz0..hz1)
        val out = HashSet<String>()
        val remaining = customF1.map { it.id }.toMutableSet()
        while (remaining.isNotEmpty()) {
            val seedId = remaining.first()
            val cluster = findConnectedWallClusterIds(customF1, seedId)
            remaining.removeAll(cluster)
            if (customF1.any { it.id in cluster && touchesHouse(it) }) {
                out.addAll(cluster)
            }
        }
        return out
    }

    fun builtFloorCount(
        houseFloorsData: Map<String, String>,
        houseWallsData: List<String>,
        decorItems: List<com.example.data.model.GardenDecor>
    ): Int {
        var maxFloor = 1
        for (key in houseFloorsData.keys) {
            val fl = com.example.data.model.parseFloorTileKey(key)?.floor ?: continue
            if (houseFloorsData[key] == com.example.data.model.REMOVED_FLOOR_STYLE) continue
            if (fl > maxFloor) maxFloor = fl
        }
        for (raw in houseWallsData) {
            if (raw == com.example.data.model.BASE_WALLS_INIT_MARKER) continue
            val fl = com.example.data.model.HouseWallSegment.decode(raw)?.floor ?: continue
            if (fl > maxFloor) maxFloor = fl
        }
        for (d in decorItems) {
            val fl = d.floorLevel
            if (fl > maxFloor) maxFloor = fl
        }
        return maxFloor.coerceIn(1, com.example.data.model.MAX_HOUSE_FLOORS)
    }

    /** World coordinates for bottom approach and top exit of a stair or ladder across floors 1..5. */
    data class StairEndpoints(
        val decorId: String,
        val kind: String, // "straight_stairs", "u_turn_stairs", or "climb_ladder"
        val centerX: Float,
        val centerZ: Float,
        val bottomX: Float,
        val bottomZ: Float,
        val topX: Float,
        val topZ: Float,
        val stairStartX: Float,
        val stairStartZ: Float,
        val stairEndX: Float,
        val stairEndZ: Float,
        val width: Float,
        val runLength: Float,
        val rotationDeg: Float,
        val isHouse: Boolean,
        val flipX: Boolean = false,
        val landingStartX: Float = centerX,
        val landingStartZ: Float = centerZ,
        val landingEndX: Float = centerX,
        val landingEndZ: Float = centerZ,
        val storyHeight: Float = WALL_HEIGHT,
        val baseFloor: Int = 1,
        val targetFloor: Int = 2
    )

    fun stairEndpoints(
        decor: com.example.data.model.GardenDecor,
        hox: Float = activeHouseOffsetX,
        hoz: Float = activeHouseOffsetZ
    ): StairEndpoints? {
        if (!com.example.data.model.isStairProp(decor.accessoryId)) return null
        val cx = normToWorldX(decor.posX)
        val cz = normToWorldZ(decor.posY)
        val s = decor.scale.toFloat().coerceIn(0.45f, 2.0f)
        val cap = com.example.data.model.ModelCustomizationCatalog.capabilityForDecor(decor.accessoryId)
        val spec = com.example.data.model.ModelCustomSpec.decode(decor.customSpec).clampedTo(cap)
        val rad = Math.toRadians(decor.rotationDeg)
        val cosR = kotlin.math.cos(rad).toFloat()
        val sinR = kotlin.math.sin(rad).toFloat()
        fun toWorld(lx: Float, lz: Float): Pair<Float, Float> {
            val sx = if (decor.flipX) -lx else lx
            return (cx + sx * cosR + lz * sinR) to (cz - sx * sinR + lz * cosR)
        }
        val inHouse = isPointOnHouseFloor2(cx, cz, hox, hoz) || decor.zone == "house"
        val baseFloor = decor.floorLevel.coerceIn(1, com.example.data.model.MAX_HOUSE_FLOORS)
        val targetFloor = com.example.data.model.ModelCustomSpec.decode(decor.customSpec).stairTargetFloor
            ?.coerceIn((baseFloor + 1).coerceAtMost(com.example.data.model.MAX_HOUSE_FLOORS), com.example.data.model.MAX_HOUSE_FLOORS)
            ?: (baseFloor + 1).coerceAtMost(com.example.data.model.MAX_HOUSE_FLOORS)
        val riseH = if (targetFloor > baseFloor) {
            (floorBaseY(targetFloor, inHouse, cx, cz) - floorBaseY(baseFloor, inHouse, cx, cz)).coerceAtLeast(WALL_HEIGHT * 0.5f)
        } else storyHeight(baseFloor, inHouse, cx, cz)
        return when (decor.accessoryId) {
            "straight_stairs" -> {
                val w = 1.08f * spec.widthScale * s
                val run = 3.10f * spec.depthScale * s
                val halfRun = run * 0.5f
                val (s0x, s0z) = toWorld(0f, halfRun)
                val (s1x, s1z) = toWorld(0f, -halfRun)
                val (bx, bz) = toWorld(0f, halfRun + 0.36f)
                val (tx, tz) = toWorld(0f, -halfRun - 0.36f)
                StairEndpoints(
                    decorId = decor.id,
                    kind = decor.accessoryId,
                    centerX = cx, centerZ = cz,
                    bottomX = bx, bottomZ = bz,
                    topX = tx, topZ = tz,
                    stairStartX = s0x, stairStartZ = s0z,
                    stairEndX = s1x, stairEndZ = s1z,
                    width = w, runLength = run,
                    rotationDeg = decor.rotationDeg.toFloat(),
                    isHouse = inHouse,
                    flipX = decor.flipX,
                    storyHeight = riseH,
                    baseFloor = baseFloor,
                    targetFloor = targetFloor
                )
            }
            "u_turn_stairs" -> {
                val w = 1.54f * spec.widthScale * s
                val run = 2.30f * spec.depthScale * s
                val halfRun = run * 0.5f
                val landingD = (run * 0.33f).coerceIn(0.62f * s, 0.90f * s)
                val flightGap = 0.08f * spec.widthScale * s
                val flightW = (w - flightGap) * 0.5f
                val leftX = -(flightW + flightGap) * 0.5f
                val rightX = +(flightW + flightGap) * 0.5f
                val zLandingMid = -halfRun + landingD * 0.48f
                val (bx, bz) = toWorld(leftX, halfRun + 0.34f)
                val (tx, tz) = toWorld(rightX, halfRun + 0.34f)
                val (l0x, l0z) = toWorld(leftX, zLandingMid)
                val (l1x, l1z) = toWorld(rightX, zLandingMid)
                val (s0x, s0z) = toWorld(leftX, halfRun)
                val (s1x, s1z) = toWorld(rightX, halfRun)
                StairEndpoints(
                    decorId = decor.id,
                    kind = decor.accessoryId,
                    centerX = cx, centerZ = cz,
                    bottomX = bx, bottomZ = bz,
                    topX = tx, topZ = tz,
                    stairStartX = s0x, stairStartZ = s0z,
                    stairEndX = s1x, stairEndZ = s1z,
                    width = w, runLength = run,
                    rotationDeg = decor.rotationDeg.toFloat(),
                    isHouse = inHouse,
                    flipX = decor.flipX,
                    landingStartX = l0x, landingStartZ = l0z,
                    landingEndX = l1x, landingEndZ = l1z,
                    storyHeight = riseH,
                    baseFloor = baseFloor,
                    targetFloor = targetFloor
                )
            }
            else -> {
                val w = 0.68f * spec.widthScale * s
                val (bx, bz) = toWorld(0f, 0.52f * s)
                val (tx, tz) = toWorld(0f, -0.46f * s)
                StairEndpoints(
                    decorId = decor.id,
                    kind = decor.accessoryId,
                    centerX = cx, centerZ = cz,
                    bottomX = bx, bottomZ = bz,
                    topX = tx, topZ = tz,
                    stairStartX = cx, stairStartZ = cz,
                    stairEndX = cx, stairEndZ = cz,
                    width = w, runLength = 0.50f * s,
                    rotationDeg = decor.rotationDeg.toFloat(),
                    isHouse = inHouse,
                    flipX = decor.flipX,
                    storyHeight = riseH,
                    baseFloor = baseFloor,
                    targetFloor = targetFloor
                )
            }
        }
    }

    /** Returns floor-2 grid cells `(gx, gz)` left open above placed stairs or ladders. */
    fun stairOpeningCells(
        decorItems: List<com.example.data.model.GardenDecor>,
        hox: Float = activeHouseOffsetX,
        hoz: Float = activeHouseOffsetZ,
        targetFloor: Int = 2
    ): Set<Pair<Int, Int>> {
        val out = HashSet<Pair<Int, Int>>()
        for (d in decorItems) {
            if (!com.example.data.model.isStairProp(d.accessoryId)) continue
            val ep = stairEndpoints(d, hox, hoz) ?: continue
            if (targetFloor !in (ep.baseFloor + 1)..ep.targetFloor) continue
            when (ep.kind) {
                "climb_ladder" -> {
                    out.add(kotlin.math.floor(ep.centerX).toInt() to kotlin.math.floor(ep.centerZ).toInt())
                }
                "u_turn_stairs" -> {
                    val rad = Math.toRadians(ep.rotationDeg.toDouble())
                    val cosR = kotlin.math.cos(rad).toFloat()
                    val sinR = kotlin.math.sin(rad).toFloat()
                    val halfRun = ep.runLength * 0.5f
                    val halfW = (ep.width * 0.42f).coerceAtLeast(0.45f)
                    val zStart = -halfRun + 0.12f
                    val zEnd = halfRun - 0.16f
                    val steps = 8
                    for (i in 0..steps) {
                        val lz = zStart + (zEnd - zStart) * (i.toFloat() / steps.toFloat())
                        for (lx in floatArrayOf(-halfW, 0f, halfW)) {
                            val sx = if (ep.flipX) -lx else lx
                            val wx = ep.centerX + sx * cosR + lz * sinR
                            val wz = ep.centerZ - sx * sinR + lz * cosR
                            out.add(kotlin.math.floor(wx).toInt() to kotlin.math.floor(wz).toInt())
                        }
                    }
                }
                else -> {
                    // Leave the upper 70% of the straight stair run open so characters never clip the slab.
                    val dx = ep.stairEndX - ep.stairStartX
                    val dz = ep.stairEndZ - ep.stairStartZ
                    val len = kotlin.math.hypot(dx, dz).coerceAtLeast(0.01f)
                    val nx = -dz / len
                    val nz = dx / len
                    val halfW = (ep.width * 0.42f).coerceAtLeast(0.32f)
                    val steps = 8
                    for (i in 2..steps) {
                        val t = i.toFloat() / steps.toFloat()
                        val px = ep.stairStartX + dx * t
                        val pz = ep.stairStartZ + dz * t
                        for (side in floatArrayOf(-halfW, 0f, halfW)) {
                            out.add(kotlin.math.floor(px + nx * side).toInt() to kotlin.math.floor(pz + nz * side).toInt())
                        }
                    }
                }
            }
        }
        return out
    }

    data class StairOpeningRect(
        val minX: Float,
        val minZ: Float,
        val maxX: Float,
        val maxZ: Float
    )

    /**
     * Returns exact world-space hatch rectangles carved from the Floor-2 slab for each Floor-1
     * `climb_ladder`, matching the ladder's true position, width, hook depth, scale, and rotation
     * instead of rounding to an integer grid cell.
     */
    fun stairLadderOpeningRects(
        decorItems: List<com.example.data.model.GardenDecor>,
        hox: Float = activeHouseOffsetX,
        hoz: Float = activeHouseOffsetZ,
        targetFloor: Int = 2
    ): List<StairOpeningRect> {
        val out = ArrayList<StairOpeningRect>()
        for (d in decorItems) {
            if (d.accessoryId != "climb_ladder") continue
            val ep = stairEndpoints(d, hox, hoz) ?: continue
            if (targetFloor !in (ep.baseFloor + 1)..ep.targetFloor) continue
            val s = d.scale.toFloat().coerceIn(0.45f, 2.0f)
            val halfW = ep.width * 0.5f + 0.12f * s
            // Hooks sit at local z=-0.10 so the solid -Z rim supports them; +Z side clears the climber body.
            val lzMin = -0.14f * s
            val lzMax = 0.56f * s
            val rad = Math.toRadians(ep.rotationDeg.toDouble())
            val cosR = kotlin.math.cos(rad).toFloat()
            val sinR = kotlin.math.sin(rad).toFloat()
            var minX = Float.POSITIVE_INFINITY
            var maxX = Float.NEGATIVE_INFINITY
            var minZ = Float.POSITIVE_INFINITY
            var maxZ = Float.NEGATIVE_INFINITY
            for (lx in floatArrayOf(-halfW, halfW)) {
                val sx = if (ep.flipX) -lx else lx
                for (lz in floatArrayOf(lzMin, lzMax)) {
                    val wx = ep.centerX + sx * cosR + lz * sinR
                    val wz = ep.centerZ - sx * sinR + lz * cosR
                    if (wx < minX) minX = wx
                    if (wx > maxX) maxX = wx
                    if (wz < minZ) minZ = wz
                    if (wz > maxZ) maxZ = wz
                }
            }
            out.add(StairOpeningRect(minX, minZ, maxX, maxZ))
        }
        return out
    }

    /** Subtracts axis-aligned opening rects from a Floor-2 slab cell, returning flush sub-rectangles. */
    fun subtractRectsFromCell(
        tx0: Float,
        tx1: Float,
        tz0: Float,
        tz1: Float,
        holes: List<StairOpeningRect>,
        minPiece: Float = 0.03f
    ): List<FloatArray> {
        var pieces = listOf(floatArrayOf(tx0, tx1, tz0, tz1))
        for (h in holes) {
            if (pieces.isEmpty()) break
            val next = ArrayList<FloatArray>(pieces.size + 3)
            for (p in pieces) {
                val px0 = p[0]; val px1 = p[1]; val pz0 = p[2]; val pz1 = p[3]
                val ix0 = maxOf(px0, h.minX)
                val ix1 = minOf(px1, h.maxX)
                val iz0 = maxOf(pz0, h.minZ)
                val iz1 = minOf(pz1, h.maxZ)
                if (ix1 <= ix0 + 0.001f || iz1 <= iz0 + 0.001f) {
                    next.add(p)
                    continue
                }
                // Left strip
                if (ix0 - px0 > minPiece) next.add(floatArrayOf(px0, ix0, pz0, pz1))
                // Right strip
                if (px1 - ix1 > minPiece) next.add(floatArrayOf(ix1, px1, pz0, pz1))
                // Bottom/north strip between ix0..ix1
                if (iz0 - pz0 > minPiece) next.add(floatArrayOf(ix0, ix1, pz0, iz0))
                // Top/south strip between ix0..ix1
                if (pz1 - iz1 > minPiece) next.add(floatArrayOf(ix0, ix1, iz1, pz1))
            }
            pieces = next
        }
        return pieces
    }

    /** Returns exact world Y along a staircase if `(wx, wz)` lies inside its run or half-landing. */
    fun stairHeightAt(
        wx: Float,
        wz: Float,
        stairs: List<StairEndpoints>
    ): Float? {
        for (ep in stairs) {
            if (ep.kind == "straight_stairs") {
                val dx = ep.stairEndX - ep.stairStartX
                val dz = ep.stairEndZ - ep.stairStartZ
                val lenSq = dx * dx + dz * dz
                if (lenSq < 0.01f) continue
                val len = sqrt(lenSq)
                val vx = wx - ep.stairStartX
                val vz = wz - ep.stairStartZ
                val along = (vx * dx + vz * dz) / len
                if (along < -0.05f || along > len + 0.05f) continue
                val perp = abs((vx * (-dz) + vz * dx) / len)
                if (perp <= ep.width * 0.55f) {
                    val t = (along / len).coerceIn(0f, 1f)
                    val baseY = floorBaseY(ep.baseFloor, ep.isHouse, ep.centerX, ep.centerZ)
                    return baseY + ep.storyHeight * t
                }
            } else if (ep.kind == "u_turn_stairs") {
                val rad = Math.toRadians(ep.rotationDeg.toDouble())
                val cosR = kotlin.math.cos(rad).toFloat()
                val sinR = kotlin.math.sin(rad).toFloat()
                val dwx = wx - ep.centerX
                val dwz = wz - ep.centerZ
                val sx = dwx * cosR - dwz * sinR
                val lx = if (ep.flipX) -sx else sx
                val lz = dwx * sinR + dwz * cosR
                val halfRun = ep.runLength * 0.5f
                if (abs(lx) <= ep.width * 0.58f && lz in (-halfRun - 0.14f)..(halfRun + 0.14f)) {
                    val baseY = floorBaseY(ep.baseFloor, ep.isHouse, ep.centerX, ep.centerZ)
                    val landingD = (ep.runLength * 0.33f).coerceIn(0.62f, 0.90f)
                    val zLandingFront = -halfRun + landingD
                    if (lz <= zLandingFront) {
                        return baseY + ep.storyHeight * 0.5f
                    }
                    val t = ((halfRun - lz) / (halfRun - zLandingFront).coerceAtLeast(0.05f)).coerceIn(0f, 1f)
                    return if (lx < 0f) {
                        baseY + ep.storyHeight * 0.5f * t
                    } else {
                        baseY + ep.storyHeight * (1f - 0.5f * t)
                    }
                }
            }
        }
        return null
    }

    data class NavWaypoint(
        val x: Float,
        val z: Float,
        val floor: Int = 1,
        val stairKind: String? = null,
        val stairDecorId: String? = null,
        val stairYawDeg: Float? = null,
        val isClimbingUp: Boolean = true
    )

    /**
     * Multi-floor route builder. Same-floor walks delegate to [findPathAroundWalls] using that
     * floor's walls. Cross-floor routes select the closest stair or ladder and insert vertical
     * traversal waypoints, or return `null` when no stair/ladder exists.
     */
    fun findPathTwoFloors(
        startX: Float,
        startZ: Float,
        startFloor: Int,
        endX: Float,
        endZ: Float,
        endFloor: Int,
        floor1ExtraWalls: List<WallBox>,
        floor2Walls: List<WallBox>,
        floor1BaseWallsOverride: List<WallBox>? = null,
        decorItems: List<com.example.data.model.GardenDecor>,
        hox: Float = activeHouseOffsetX,
        hoz: Float = activeHouseOffsetZ
    ): List<NavWaypoint>? {
        val sf = startFloor.coerceIn(1, com.example.data.model.MAX_HOUSE_FLOORS)
        val ef = endFloor.coerceIn(1, com.example.data.model.MAX_HOUSE_FLOORS)
        if (sf == ef) {
            val pts = if (sf == 1) {
                findPathAroundWalls(startX, startZ, endX, endZ, floor1ExtraWalls, floor1BaseWallsOverride)
            } else {
                findPathAroundWalls(startX, startZ, endX, endZ, emptyList(), floor2Walls)
            }
            return pts.map { NavWaypoint(it.x, it.z, floor = sf) }
        }
        val allStairs = decorItems.filter { com.example.data.model.isStairProp(it.accessoryId) }
            .mapNotNull { stairEndpoints(it, hox, hoz) }
        if (allStairs.isEmpty()) return null

        // BFS across stair links (baseFloor <-> targetFloor) so multi-floor routes (e.g. 5->1 or 2->4) work cleanly.
        data class StairHop(val ep: StairEndpoints, val up: Boolean, val fromFloor: Int, val toFloor: Int)
        val queue = ArrayDeque<Pair<Int, List<StairHop>>>()
        val visited = HashSet<Int>()
        queue.add(sf to emptyList())
        visited.add(sf)
        var chain: List<StairHop>? = null
        while (queue.isNotEmpty()) {
            val (curFl, path) = queue.removeFirst()
            if (curFl == ef) { chain = path; break }
            for (ep in allStairs) {
                if (ep.baseFloor == curFl && ep.targetFloor !in visited) {
                    visited.add(ep.targetFloor)
                    queue.add(ep.targetFloor to (path + StairHop(ep, true, curFl, ep.targetFloor)))
                }
                if (ep.targetFloor == curFl && ep.baseFloor !in visited) {
                    visited.add(ep.baseFloor)
                    queue.add(ep.baseFloor to (path + StairHop(ep, false, curFl, ep.baseFloor)))
                }
            }
        }
        val hops = chain ?: return null

        val out = ArrayList<NavWaypoint>()
        var curX = startX
        var curZ = startZ
        for (hop in hops) {
            val chosen = hop.ep
            val climbingUp = hop.up
            val entryX = if (climbingUp) chosen.bottomX else chosen.topX
            val entryZ = if (climbingUp) chosen.bottomZ else chosen.topZ
            val exitX = if (climbingUp) chosen.topX else chosen.bottomX
            val exitZ = if (climbingUp) chosen.topZ else chosen.bottomZ
            val climbYaw = normalizeYawDeg(chosen.rotationDeg + 180f)
            val leg = if (hop.fromFloor == 1) {
                findPathAroundWalls(curX, curZ, entryX, entryZ, floor1ExtraWalls, floor1BaseWallsOverride)
            } else {
                findPathAroundWalls(curX, curZ, entryX, entryZ, emptyList(), floor2Walls)
            }
            for (p in leg) out.add(NavWaypoint(p.x, p.z, floor = hop.fromFloor))
            if (chosen.kind == "u_turn_stairs") {
                val lFirstX = if (climbingUp) chosen.landingStartX else chosen.landingEndX
                val lFirstZ = if (climbingUp) chosen.landingStartZ else chosen.landingEndZ
                val lSecondX = if (climbingUp) chosen.landingEndX else chosen.landingStartX
                val lSecondZ = if (climbingUp) chosen.landingEndZ else chosen.landingStartZ
                out.add(NavWaypoint(x = entryX, z = entryZ, floor = hop.fromFloor))
                out.add(NavWaypoint(x = lFirstX, z = lFirstZ, floor = hop.fromFloor, stairKind = chosen.kind, stairDecorId = chosen.decorId, stairYawDeg = climbYaw, isClimbingUp = climbingUp))
                out.add(NavWaypoint(x = lSecondX, z = lSecondZ, floor = hop.fromFloor, stairKind = chosen.kind, stairDecorId = chosen.decorId, stairYawDeg = normalizeYawDeg(chosen.rotationDeg), isClimbingUp = climbingUp))
                out.add(NavWaypoint(x = exitX, z = exitZ, floor = hop.toFloor, stairKind = chosen.kind, stairDecorId = chosen.decorId, stairYawDeg = normalizeYawDeg(chosen.rotationDeg), isClimbingUp = climbingUp))
            } else {
                out.add(
                    NavWaypoint(
                        x = if (chosen.kind == "climb_ladder") chosen.centerX else entryX,
                        z = if (chosen.kind == "climb_ladder") chosen.centerZ else entryZ,
                        floor = hop.fromFloor,
                        stairKind = chosen.kind,
                        stairDecorId = chosen.decorId,
                        stairYawDeg = if (chosen.kind == "climb_ladder" || climbingUp) climbYaw else normalizeYawDeg(chosen.rotationDeg),
                        isClimbingUp = climbingUp
                    )
                )
                out.add(
                    NavWaypoint(
                        x = exitX,
                        z = exitZ,
                        floor = hop.toFloor,
                        stairKind = chosen.kind,
                        stairDecorId = chosen.decorId,
                        stairYawDeg = if (chosen.kind == "climb_ladder" || climbingUp) climbYaw else normalizeYawDeg(chosen.rotationDeg),
                        isClimbingUp = climbingUp
                    )
                )
            }
            curX = exitX
            curZ = exitZ
        }
        val finalLeg = if (ef == 1) {
            findPathAroundWalls(curX, curZ, endX, endZ, floor1ExtraWalls, floor1BaseWallsOverride)
        } else {
            findPathAroundWalls(curX, curZ, endX, endZ, emptyList(), floor2Walls)
        }
        for (p in finalLeg) out.add(NavWaypoint(p.x, p.z, floor = ef))
        return out
    }
}

data class InteractionAnchor(val wx: Float, val wz: Float, val yawDeg: Float)
