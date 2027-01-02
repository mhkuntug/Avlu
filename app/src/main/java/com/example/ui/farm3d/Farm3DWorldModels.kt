package com.example.ui.farm3d

import com.example.data.model.CropHealthState
import com.example.data.model.FarmLifeCatalog
import com.example.data.model.FarmSeason
import com.example.data.model.GARDEN_GRID_COLS
import com.example.data.model.GARDEN_GRID_ROWS
import com.example.data.model.GardenClockEngine
import com.example.data.model.GardenPlot
import com.example.data.model.isFertilized
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Procedural low-poly 3D builders for the meadow terrain, paths, flowerbed borders,
 * perimeter fences, detailed 4-room thick-walled farmhouse (cutaway lowers FRONT & MIDDLE
 * horizontal walls so Bedroom & Bathroom are completely visible!), red timber barn,
 * and enlarged 6x6 raised 3D farm field with animated crops.
 */
object Farm3DWorldModels {

    private val STONE_BASE = Rgba.fromHex(0x8D867B)
    private val STONE_TRIM = Rgba.fromHex(0xB8AFA0)
    private val EXTERIOR_PLASTER = Rgba.fromHex(0xE8DCC7)
    private val WOOD_DARK = Rgba.fromHex(0x5E402B)
    private val WOOD_WARM = Rgba.fromHex(0x9A6A42)
    private val WOOD_LIGHT = Rgba.fromHex(0xC89F70)
    private val WOOD_FENCE = Rgba.fromHex(0x8F6746)
    private val ROOF_TERRA = Rgba.fromHex(0xB8593E)
    private val BARN_RED = Rgba.fromHex(0xA64234)
    private val WINDOW_DAY = Rgba.fromHex(0xA9CFE0)
    private val WINDOW_NIGHT = Rgba.fromHex(0xFFD27D)
    private val PATH_STONE = Rgba.fromHex(0xC9BDAA)
    private val CREAM = Rgba.fromHex(0xF5EFE3)
    private val METAL = Rgba.fromHex(0x9FA9B0)
    private val GOLD = Rgba.fromHex(0xDFB452)
    private val CURTAIN_CREAM = Rgba.fromHex(0xEFE4D2)
    private val CURTAIN_SAGE = Rgba.fromHex(0x8EA894)
    private val RETRO_MINT = Rgba.fromHex(0xA9C8BA)

    fun buildGroundAndPaths(
        b: Farm3DMeshBuilder,
        season: FarmSeason,
        snowCover: Float,
        isNight: Boolean = false
    ) {
        val mTop = Rgba.fromCompose(season.meadowTop)
        val mMid = Rgba.fromCompose(season.meadowMid)
        val mBot = Rgba.fromCompose(season.meadowBottom)

        // Wide surrounding horizon ground covering expanded wild west forest (prevents empty edge voids)
        b.setMaterial(Farm3DMaterial.GRASS)
        b.addBox(-6f, -0.35f, 0f, 92f, 0.7f, 70f, mBot.shade(0.92f), snowMask = 1f, shadeSides = false)
        // Main playable enlarged courtyard lawn (31m x 29m)
        b.addBox(0f, -0.04f, 0.1f, 31f, 0.08f, 29f, mMid, snowMask = 1f, shadeSides = false)
        // Subtle sunlit upper lawn strips
        b.addBox(0f, -0.025f, -5.8f, 30f, 0.05f, 12.2f, mTop, snowMask = 1f, shadeSides = false)

        // Rolling background hills framing the farm
        b.addEllipsoid(-20f, -1.2f, -23f, 13f, 5.4f, 7.5f, mBot.shade(0.84f), stacks = 5, slices = 10, snowMask = 1f)
        b.addEllipsoid(0f, -1.8f, -26f, 18f, 6.4f, 8.0f, mMid.shade(0.82f), stacks = 5, slices = 10, snowMask = 1f)
        b.addEllipsoid(21f, -1.0f, -22f, 14f, 5.8f, 7.5f, mBot.shade(0.80f), stacks = 5, slices = 10, snowMask = 1f)

        // Natural organic flagstone stepping path across the enlarged courtyard
        b.setMaterial(Farm3DMaterial.FLAGSTONE)
        val porchSteps = Farm3DWorld.PORCH_STEPS
        for ((idx, pt) in porchSteps.withIndex()) {
            val (px, pz) = pt
            val rVar = 0.50f + (idx % 3) * 0.04f
            b.addCylinder(px, 0.0f, pz, rVar + 0.04f, rVar, 0.055f, PATH_STONE.shade(0.95f + (idx % 2) * 0.07f), segments = 9, snowMask = 0.75f)
        }

        // Rustic wooden perimeter fence (north, west with forest gap, east, partial south with gate archway)
        val postPositions = mutableListOf<Pair<Float, Float>>()
        for (x in -14..14 step 2) {
            postPositions.add(x.toFloat() to -13.0f)
            if (x < -2 || x > 2) postPositions.add(x.toFloat() to 13.0f)
        }
        for (z in -11..12 step 2) {
            if (z != -1 && z != 1) postPositions.add(-14.25f to z.toFloat())
            postPositions.add(14.25f to z.toFloat())
        }
        for ((fx, fz) in postPositions) {
            b.addBoxFromBase(fx, 0f, fz, 0.19f, 1.06f, 0.19f, WOOD_FENCE, snowMask = 0.9f)
            b.addBoxFromBase(fx, 1.06f, fz, 0.24f, 0.06f, 0.24f, WOOD_DARK.shade(1.1f), snowMask = 1.0f)
        }
        // Horizontal fence rails (west edge split around Z=-1.2..1.2 opening into the big west forest!)
        b.addBoxFromBase(0f, 0.36f, -13.0f, 28.5f, 0.10f, 0.09f, WOOD_FENCE.shade(1.08f), snowMask = 0.6f)
        b.addBoxFromBase(0f, 0.76f, -13.0f, 28.5f, 0.10f, 0.09f, WOOD_FENCE.shade(1.08f), snowMask = 0.95f)
        b.addBoxFromBase(-14.25f, 0.36f, -7.1f, 0.09f, 0.10f, 11.8f, WOOD_FENCE.shade(1.08f), snowMask = 0.6f)
        b.addBoxFromBase(-14.25f, 0.76f, -7.1f, 0.09f, 0.10f, 11.8f, WOOD_FENCE.shade(1.08f), snowMask = 0.95f)
        b.addBoxFromBase(-14.25f, 0.36f, 7.1f, 0.09f, 0.10f, 11.8f, WOOD_FENCE.shade(1.08f), snowMask = 0.6f)
        b.addBoxFromBase(-14.25f, 0.76f, 7.1f, 0.09f, 0.10f, 11.8f, WOOD_FENCE.shade(1.08f), snowMask = 0.95f)
        b.addBoxFromBase(14.25f, 0.36f, 0f, 0.09f, 0.10f, 26.0f, WOOD_FENCE.shade(1.08f), snowMask = 0.6f)
        b.addBoxFromBase(14.25f, 0.76f, 0f, 0.09f, 0.10f, 26.0f, WOOD_FENCE.shade(1.08f), snowMask = 0.95f)
        b.addBoxFromBase(-8.2f, 0.76f, 13.0f, 12.1f, 0.10f, 0.09f, WOOD_FENCE.shade(1.08f), snowMask = 0.95f)
        b.addBoxFromBase(8.2f, 0.76f, 13.0f, 12.1f, 0.10f, 0.09f, WOOD_FENCE.shade(1.08f), snowMask = 0.95f)

        // Welcoming timber courtyard entrance archway gate framing the south opening
        buildEntranceGateArch(b, isNight, season)

        // Little decorative snow drifts along yard edge when snowing
        if (snowCover > 0.25f) {
            val sH = 0.18f + snowCover * 0.26f
            val sC = Rgba(0.93f, 0.96f, 1.0f)
            b.addEllipsoid(-12.2f, sH * 0.3f, 9.2f, 1.7f, sH, 1.2f, sC, stacks = 3, slices = 7)
            b.addEllipsoid(11.6f, sH * 0.3f, 10.0f, 1.9f, sH, 1.3f, sC, stacks = 3, slices = 7)
        }
    }

    private fun buildEntranceGateArch(b: Farm3DMeshBuilder, isNight: Boolean, season: FarmSeason) {
        val gz = 13.0f
        b.setMaterial(Farm3DMaterial.STONE)
        b.addRoundedBoxFromBase(-2.05f, 0f, gz, 0.56f, 0.42f, 0.56f, STONE_BASE, bevel = 0.04f, snowMask = 0.5f)
        b.addRoundedBoxFromBase(2.05f, 0f, gz, 0.56f, 0.42f, 0.56f, STONE_BASE, bevel = 0.04f, snowMask = 0.5f)
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addBoxFromBase(-2.05f, 0.42f, gz, 0.28f, 2.55f, 0.28f, WOOD_DARK, snowMask = 0.4f)
        b.addBoxFromBase(2.05f, 0.42f, gz, 0.28f, 2.55f, 0.28f, WOOD_DARK, snowMask = 0.4f)
        b.addBoxFromBase(0f, 2.66f, gz, 4.70f, 0.22f, 0.34f, WOOD_WARM, snowMask = 0.6f)
        b.addGabledRoof(0f, 2.86f, gz, 5.10f, 0.92f, 0.62f, ROOF_TERRA.shade(0.96f), WOOD_DARK, snowMask = 1.0f)
        b.addBoxFromBase(-0.78f, 2.40f, gz, 0.05f, 0.26f, 0.05f, METAL, snowMask = 0f, matId = Farm3DMaterial.METAL)
        b.addBoxFromBase(0.78f, 2.40f, gz, 0.05f, 0.26f, 0.05f, METAL, snowMask = 0f, matId = Farm3DMaterial.METAL)
        b.addRoundedBoxFromBase(0f, 2.12f, gz, 1.92f, 0.34f, 0.09f, CREAM, bevel = 0.02f, snowMask = 0f)
        val lampC = if (isNight) Rgba.fromHex(0xFFE996) else Rgba.fromHex(0xF1E4B6)
        listOf(-1.68f, 1.68f).forEach { lx ->
            b.addBoxFromBase(lx, 2.38f, gz, 0.04f, 0.28f, 0.04f, METAL, snowMask = 0f, matId = Farm3DMaterial.METAL)
            b.addBoxFromBase(lx, 2.10f, gz, 0.20f, 0.24f, 0.20f, lampC, snowMask = 0f, matId = Farm3DMaterial.PLAIN)
            b.addCone(lx, 2.34f, gz, 0.18f, 0.12f, WOOD_DARK, 6, snowMask = 0.8f)
        }
        if (season != FarmSeason.WINTER) {
            val leafC = if (season == FarmSeason.AUTUMN) Rgba.fromHex(0xBA723A) else Rgba.fromHex(0x4F8E44)
            b.addStylizedCluster(-2.05f, 1.52f, gz + 0.14f, 0.24f, 0.22f, 0.20f, leafC, segments = 6, snowMask = 0.4f)
            b.addStylizedCluster(2.05f, 1.72f, gz + 0.14f, 0.24f, 0.22f, 0.20f, leafC, segments = 6, snowMask = 0.4f)
        }
    }

    fun buildGroundAndPathsWithPlots(
        b: Farm3DMeshBuilder,
        season: FarmSeason,
        snowCover: Float,
        plots: List<GardenPlot>,
        isNight: Boolean = false,
        lodReduced: Boolean = false,
        hox: Float = Farm3DWorld.activeHouseOffsetX,
        hoz: Float = Farm3DWorld.activeHouseOffsetZ,
        box: Float = Farm3DWorld.activeBarnOffsetX,
        boz: Float = Farm3DWorld.activeBarnOffsetZ
    ) {
        buildGroundAndPaths(b, season, snowCover, isNight)
        val occupied = plots.filter { it.soilState != "grass" || it.species.isNotBlank() }
            .map { it.slotIndex.toInt() }.toSet()
        buildGroundMicroDetails(b, season, Farm3DWorld.PORCH_STEPS, occupied, lodReduced, hox, hoz, box, boz)
    }

    private fun hashDet(i: Int, salt: Int): Float {
        var x = (i * 374761393 + salt * 668265263) xor (i shl 13)
        x = (x xor (x shr 17)) * 1274126177
        x = x xor (x shr 16)
        return ((x and 0x7FFFFFFF).toFloat() / 2147483647f)
    }

    private fun isClearMeadowSpot(
        wx: Float,
        wz: Float,
        porchSteps: List<Pair<Float, Float>>,
        occupiedSlots: Set<Int> = emptySet(),
        hox: Float = Farm3DWorld.activeHouseOffsetX,
        hoz: Float = Farm3DWorld.activeHouseOffsetZ,
        box: Float = Farm3DWorld.activeBarnOffsetX,
        boz: Float = Farm3DWorld.activeBarnOffsetZ
    ): Boolean {
        if (wx in (Farm3DWorld.HOUSE_MIN_X + hox - 0.7f)..(Farm3DWorld.HOUSE_MAX_X + hox + 0.7f) &&
            wz in (Farm3DWorld.HOUSE_MIN_Z + hoz - 0.6f)..(Farm3DWorld.HOUSE_MAX_Z + hoz + 1.9f)
        ) return false
        if (wx in (Farm3DWorld.BARN_MIN_X + box - 0.7f)..(Farm3DWorld.BARN_MAX_X + box + 0.7f) &&
            wz in (Farm3DWorld.BARN_MIN_Z + boz - 0.6f)..(Farm3DWorld.BARN_MAX_Z + boz + 0.7f)
        ) return false
        val slot = Farm3DWorld.plotIndexAt(wx, wz, hox, hoz, box, boz)
        if (slot != null && slot in occupiedSlots) return false
        for ((px, pz) in porchSteps) {
            val dx = wx - px; val dz = wz - pz
            if (dx * dx + dz * dz < 0.85f * 0.85f) return false
        }
        return true
    }

    private fun buildGroundMicroDetails(
        b: Farm3DMeshBuilder,
        season: FarmSeason,
        porchSteps: List<Pair<Float, Float>>,
        occupiedSlots: Set<Int> = emptySet(),
        lodReduced: Boolean = false,
        hox: Float = Farm3DWorld.activeHouseOffsetX,
        hoz: Float = Farm3DWorld.activeHouseOffsetZ,
        box: Float = Farm3DWorld.activeBarnOffsetX,
        boz: Float = Farm3DWorld.activeBarnOffsetZ
    ) {
        val grassBase = when (season) {
            FarmSeason.AUTUMN -> Rgba.fromHex(0x6E783A)
            FarmSeason.WINTER -> Rgba.fromHex(0x738A7C)
            else -> Rgba.fromHex(0x3F7A33)
        }
        val grassTip = when (season) {
            FarmSeason.AUTUMN -> Rgba.fromHex(0xB89844)
            FarmSeason.WINTER -> Rgba.fromHex(0xCBDAD8)
            else -> Rgba.fromHex(0x76B84D)
        }

        val tuftCount = if (lodReduced) 36 else 80
        for (i in 0 until tuftCount) {
            val rx = hashDet(i, 11)
            val rz = hashDet(i, 29)
            val wx = -13.4f + rx * 26.8f
            val wz = -11.8f + rz * 23.6f
            if (!isClearMeadowSpot(wx, wz, porchSteps, occupiedSlots, hox, hoz, box, boz)) continue
            val h = 0.16f + hashDet(i, 47) * 0.16f
            val w = 0.08f + hashDet(i, 59) * 0.05f
            val yaw = hashDet(i, 71) * 360f
            b.addGrassTuft(wx, -0.01f, wz, h, w, grassBase, grassTip, yawDeg = yaw, snowMask = 0.55f)
        }

        for (x in -13..13 step 4) {
            b.addGrassTuft(x.toFloat(), -0.01f, -12.35f, 0.24f, 0.12f, grassBase, grassTip, yawDeg = x * 31f, snowMask = 0.6f)
            if (x < -2 || x > 2) {
                b.addGrassTuft(x.toFloat(), -0.01f, 12.35f, 0.24f, 0.12f, grassBase, grassTip, yawDeg = x * 53f, snowMask = 0.6f)
            }
        }

        b.setMaterial(Farm3DMaterial.ROCK)
        val rockTones = listOf(Rgba.fromHex(0x8D8880), Rgba.fromHex(0xA69E92), Rgba.fromHex(0x76726D), Rgba.fromHex(0xBBB2A4))
        val pebbleCount = if (lodReduced) 10 else 26
        for (i in 0 until pebbleCount) {
            val wx = -13.2f + hashDet(i, 211) * 26.4f
            val wz = -11.4f + hashDet(i, 223) * 22.8f
            if (!isClearMeadowSpot(wx, wz, porchSteps, occupiedSlots, hox, hoz, box, boz)) continue
            val r = 0.09f + hashDet(i, 233) * 0.11f
            b.addStylizedCluster(wx, r * 0.30f, wz, r * 1.25f, r * 0.50f, r * 0.96f, rockTones[i % rockTones.size], segments = 6, snowMask = 0.55f, matId = Farm3DMaterial.ROCK)
        }

        if (season != FarmSeason.WINTER) {
            b.setMaterial(Farm3DMaterial.FOLIAGE)
            val palette = if (season == FarmSeason.AUTUMN) {
                listOf(Rgba.fromHex(0xD9A84E), Rgba.fromHex(0xC97D42), Rgba.fromHex(0xE8CFA0))
            } else {
                listOf(Rgba.fromHex(0xFAF6EE), Rgba.fromHex(0xF6D356), Rgba.fromHex(0xF29DB0), Rgba.fromHex(0xA995DE))
            }
            val flowerCount = if (lodReduced) 10 else 26
            for (i in 0 until flowerCount) {
                val wx = -13.0f + hashDet(i, 401) * 26.0f
                val wz = -11.0f + hashDet(i, 409) * 22.0f
                if (!isClearMeadowSpot(wx, wz, porchSteps, occupiedSlots, hox, hoz, box, boz)) continue
                val stemH = 0.15f + hashDet(i, 419) * 0.09f
                val petalC = palette[i % palette.size]
                b.addCylinder(wx, 0f, wz, 0.016f, 0.012f, stemH, grassBase.shade(1.08f), segments = 6)
                b.addStylizedCluster(wx, stemH + 0.02f, wz, 0.075f, 0.036f, 0.075f, petalC, segments = 6, snowMask = 0f, matId = Farm3DMaterial.FOLIAGE)
            }
        }
    }

    private fun buildFlowerBed(
        b: Farm3DMeshBuilder,
        cx: Float,
        cz: Float,
        w: Float,
        d: Float,
        season: FarmSeason
    ) {
        // Timber border frame + textured soil
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addBoxFromBase(cx, 0f, cz, w, 0.20f, d, WOOD_DARK.shade(1.1f), snowMask = 0.5f)
        b.addBoxFromBase(cx, 0.16f, cz, w - 0.18f, 0.06f, d - 0.18f, Rgba.fromHex(0x63412B), snowMask = 0.3f, matId = Farm3DMaterial.SOIL)
        if (season != FarmSeason.WINTER) {
            b.setMaterial(Farm3DMaterial.FOLIAGE)
            val leaf = Rgba.fromHex(0x4E8B46)
            val blossomColors = listOf(Rgba.fromHex(0xE86F7A), Rgba.fromHex(0xF6D356), Rgba.fromHex(0xF8F2EA))
            for (i in -2..2) {
                val fx = cx + i * 0.36f
                val fz = cz + (if (i % 2 == 0) 0.10f else -0.10f)
                b.addEllipsoid(fx, 0.28f, fz, 0.14f, 0.10f, 0.14f, leaf, 5, 8)
                b.addEllipsoid(fx, 0.39f, fz, 0.08f, 0.07f, 0.08f, blossomColors[(i + 2) % blossomColors.size], 4, 8)
            }
        }
    }

    /**
     * Builds the 4-room thick-walled Sims-style farmhouse.
     * - "closed": full pitched terracotta roof + stone chimney + porch overhang.
     * - "cutaway": roof off, FRONT (south) wall open curb (0.16m), MIDDLE horizontal interior wall
     *   lowered (0.52m) and vertical divider trimmed (0.85m) so ALL 4 ROOMS (Bedroom, Bathroom,
     *   Living Room, Kitchen) are completely unobstructed while north back & outer side walls stay full!
     * - "open": roof off & all walls low rim (0.42m) for top-down decorating.
     */
    fun buildFarmhouse(
        b: Farm3DMeshBuilder,
        roofMode: String,
        wallColors: Map<String, String>,
        floorStyles: Map<String, String>,
        isNight: Boolean,
        useDynamicBaseWalls: Boolean = false,
        season: FarmSeason = FarmSeason.SPRING,
        offsetX: Float = 0f,
        offsetZ: Float = 0f,
        isSelected: Boolean = false,
        floorOverrides: List<com.example.data.model.HouseFloorOverride> = emptyList(),
        renderBaseRoof: Boolean = true,
        cameraYaw: Float = 0f,
        focusWallId: String? = null,
        hideRoofs: Boolean = false,
        hasHall: Boolean = Farm3DWorld.activeHouseHasHall,
        hasFloor2: Boolean = false
    ) {
        val minX = Farm3DWorld.HOUSE_MIN_X
        val midX = Farm3DWorld.HOUSE_MID_X
        val maxX = Farm3DWorld.HOUSE_MAX_X
        val minZ = Farm3DWorld.HOUSE_MIN_Z
        val midZ = Farm3DWorld.HOUSE_MID_Z
        val maxZ = Farm3DWorld.HOUSE_MAX_Z
        val fy = Farm3DWorld.HOUSE_FLOOR_Y
        val wt = Farm3DWorld.WALL_THICKNESS
        val whFull = Farm3DWorld.WALL_HEIGHT

        val isTopDown = roofMode == "open" || roofMode == "full_cutaway"
        val fullWallH = when (roofMode) {
            "full_cutaway" -> 0.18f
            "open" -> 0.42f
            else -> whFull
        }
        val frontWallH = if (focusWallId != null) {
            if (focusWallId.startsWith("hw_south")) whFull else 0.18f
        } else Farm3DWorld.cutawayWallHeight("hw_south", roofMode, cameraYaw)
        val northWallH = if (focusWallId != null) {
            if (focusWallId.startsWith("hw_north")) whFull else 0.18f
        } else Farm3DWorld.cutawayWallHeight("hw_north", roofMode, cameraYaw)
        val eastWallH = if (focusWallId != null) {
            if (focusWallId.startsWith("hw_east")) whFull else 0.18f
        } else Farm3DWorld.cutawayWallHeight("hw_east", roofMode, cameraYaw)
        val westWallH = if (focusWallId != null) {
            if (focusWallId.startsWith("hw_west")) whFull else 0.18f
        } else Farm3DWorld.cutawayWallHeight("hw_west", roofMode, cameraYaw)
        val midHorizontalH = if (focusWallId != null) {
            if (focusWallId.startsWith("hw_mid_h")) whFull else 0.18f
        } else when (roofMode) {
            "full_cutaway" -> 0.18f
            "open" -> 0.40f
            "cutaway" -> 0.52f
            else -> whFull
        }
        val midVerticalH = if (focusWallId != null) {
            if (focusWallId.startsWith("hw_mid_v")) whFull else 0.18f
        } else when (roofMode) {
            "full_cutaway" -> 0.18f
            "open" -> 0.40f
            "cutaway" -> 0.85f
            else -> whFull
        }

        val winColor = if (isNight) WINDOW_NIGHT else WINDOW_DAY

        b.push()
        b.translate(offsetX, 0f, offsetZ)

        // Timber porch deck attached to house so moving the whole house moves porch, steps, mailbox & flowerbeds!
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addBoxFromBase(midX, 0.0f, maxZ + 0.65f, 12.6f, 0.16f, 1.35f, WOOD_WARM, snowMask = 0.45f)
        b.addBoxFromBase(midX, 0.0f, maxZ + 1.42f, 12.8f, 0.09f, 0.35f, WOOD_DARK.shade(1.1f), snowMask = 0.45f)
        b.addBoxFromBase(midX, 0.0f, maxZ + 1.66f, 2.40f, 0.09f, 0.46f, STONE_TRIM, snowMask = 0.5f, matId = Farm3DMaterial.STONE)
        for (px in -8..2) {
            b.addBoxFromBase(px + 0.0f, 0.162f, maxZ + 0.65f, 0.04f, 0.01f, 1.28f, WOOD_DARK, snowMask = 0f)
        }
        val railPosts = listOf(-9.25f, -7.05f, -4.85f, -1.55f, 0.75f, 2.95f)
        for (rx in railPosts) {
            b.addBoxFromBase(rx, 0.16f, maxZ + 1.26f, 0.14f, 0.88f, 0.14f, CREAM, snowMask = 0.5f, matId = Farm3DMaterial.PAINTED_WOOD)
            b.addBoxFromBase(rx, 1.04f, maxZ + 1.26f, 0.19f, 0.06f, 0.19f, WOOD_DARK, snowMask = 0.8f)
        }
        b.addBoxFromBase(-7.05f, 0.90f, maxZ + 1.26f, 4.55f, 0.08f, 0.10f, CREAM, snowMask = 0.7f, matId = Farm3DMaterial.PAINTED_WOOD)
        b.addBoxFromBase(-7.05f, 0.42f, maxZ + 1.26f, 4.55f, 0.06f, 0.08f, CREAM.shade(0.95f), snowMask = 0.3f, matId = Farm3DMaterial.PAINTED_WOOD)
        b.addBoxFromBase(0.70f, 0.90f, maxZ + 1.26f, 4.65f, 0.08f, 0.10f, CREAM, snowMask = 0.7f, matId = Farm3DMaterial.PAINTED_WOOD)
        b.addBoxFromBase(0.70f, 0.42f, maxZ + 1.26f, 4.65f, 0.06f, 0.08f, CREAM.shade(0.95f), snowMask = 0.3f, matId = Farm3DMaterial.PAINTED_WOOD)
        val porchLampGlow = if (isNight) Rgba.fromHex(0xFFE78E) else Rgba.fromHex(0xEFE2B4)
        b.addBoxFromBase(-1.55f, 1.10f, maxZ + 1.26f, 0.18f, 0.22f, 0.18f, porchLampGlow, snowMask = 0f, matId = Farm3DMaterial.PLAIN)
        b.addCone(-1.55f, 1.32f, maxZ + 1.26f, 0.17f, 0.14f, WOOD_DARK, 6, snowMask = 0.8f)
        // Country mailbox
        b.addBoxFromBase(-1.05f, 0.0f, maxZ + 1.82f, 0.10f, 0.88f, 0.10f, WOOD_DARK, snowMask = 0.4f)
        b.addRoundedBoxFromBase(-1.05f, 0.86f, maxZ + 1.82f, 0.34f, 0.24f, 0.48f, Rgba.fromHex(0x4E7C6A), bevel = 0.04f, snowMask = 0.8f, matId = Farm3DMaterial.METAL)
        b.addBoxFromBase(-0.85f, 0.94f, maxZ + 1.82f, 0.03f, 0.20f, 0.05f, Rgba.fromHex(0xD85040), snowMask = 0f, matId = Farm3DMaterial.METAL)
        // Welcome doormat
        b.addBoxFromBase(midX, 0.165f, maxZ + 0.48f, 1.25f, 0.025f, 0.62f, Rgba.fromHex(0xB8895A), snowMask = 0f)
        b.addBoxFromBase(midX, 0.17f, maxZ + 0.48f, 1.05f, 0.025f, 0.44f, Rgba.fromHex(0x8E603A), snowMask = 0f)
        // Front porch flowerbeds
        buildFlowerBed(b, -8.3f, maxZ + 0.85f, 2.3f, 0.85f, season)
        buildFlowerBed(b, 2.0f, maxZ + 0.85f, 2.3f, 0.85f, season)

        // Floor cells and their foundation are individually editable; a removed cell exposes soil.
        val overrides = floorOverrides.associateBy { it.key() }
        val hasHouseEdits = floorOverrides.any {
            Farm3DWorld.defaultFloorStyle(it.gx, it.gz, offsetX, offsetZ, floorStyles, hasHall) != null
        }
        b.setMaterial(Farm3DMaterial.STONE)
        val slabColor = if (isSelected) Rgba.fromHex(0xE9C46A) else STONE_BASE
        if (!hasHouseEdits) {
            b.addBoxFromBase((minX + maxX) * 0.5f, 0f, (minZ + maxZ) * 0.5f, (maxX - minX) + 0.38f, fy, (maxZ - minZ) + 0.38f, slabColor, snowMask = 0f)
            val leftRoomEnd = if (hasHall) Farm3DWorld.HALL_MIN_X else midX
            buildRoomFloor(b, minX, leftRoomEnd, midZ, maxZ, fy, floorStyles["living"] ?: FarmLifeCatalog.defaultRoomFloors["living"]!!)
            buildRoomFloor(b, minX, leftRoomEnd, minZ, midZ, fy, floorStyles["bedroom"] ?: FarmLifeCatalog.defaultRoomFloors["bedroom"]!!)
            if (hasHall) buildRoomFloor(b, Farm3DWorld.HALL_MIN_X, Farm3DWorld.HALL_MAX_X, minZ, maxZ, fy,
                floorStyles["hallway"] ?: FarmLifeCatalog.defaultRoomFloors["hallway"]!!)
            buildRoomFloor(b, midX, maxX, midZ, maxZ, fy, floorStyles["kitchen"] ?: FarmLifeCatalog.defaultRoomFloors["kitchen"]!!)
            buildRoomFloor(b, midX, maxX, minZ, midZ, fy, floorStyles["bathroom"] ?: FarmLifeCatalog.defaultRoomFloors["bathroom"]!!)
        } else {
            for (gx in kotlin.math.floor(minX + offsetX).toInt() until kotlin.math.ceil(maxX + offsetX).toInt()) {
                for (gz in kotlin.math.floor(minZ + offsetZ).toInt() until kotlin.math.ceil(maxZ + offsetZ).toInt()) {
                    val styleId = overrides["${gx}_$gz"]?.styleId
                        ?: Farm3DWorld.defaultFloorStyle(gx, gz, offsetX, offsetZ, floorStyles, hasHall) ?: continue
                    if (styleId == com.example.data.model.REMOVED_FLOOR_STYLE) continue
                    val x0 = maxOf(minX, gx - offsetX); val x1 = minOf(maxX, gx + 1f - offsetX)
                    val z0 = maxOf(minZ, gz - offsetZ); val z1 = minOf(maxZ, gz + 1f - offsetZ)
                    if (x1 <= x0 || z1 <= z0) continue
                    b.addBoxFromBase((x0+x1)/2f, 0f, (z0+z1)/2f, x1-x0, fy, z1-z0,
                        slabColor, snowMask = 0f, matId = Farm3DMaterial.STONE)
                    val style = FarmLifeCatalog.floorStyleById(styleId)
                    val mat = floorMaterialForStyle(style.id)
                    val color = Rgba.fromCompose(if ((gx+gz)%2 == 0) style.baseColor else style.altColor)
                    b.addBoxFromBase((x0+x1)/2f, fy-0.02f, (z0+z1)/2f, x1-x0, 0.04f, z1-z0,
                        color, snowMask = 0f, matId = mat)
                }
            }
        }

        // Area rugs are now independent movable GardenDecor items (rug_living, rug_bedroom, rug_bathroom).

        val livingWall = Rgba.fromCompose(FarmLifeCatalog.wallColorById(wallColors["living"] ?: FarmLifeCatalog.defaultRoomWalls["living"]))
        val bedWall = Rgba.fromCompose(FarmLifeCatalog.wallColorById(wallColors["bedroom"] ?: FarmLifeCatalog.defaultRoomWalls["bedroom"]))
        val kitchenWall = Rgba.fromCompose(FarmLifeCatalog.wallColorById(wallColors["kitchen"] ?: FarmLifeCatalog.defaultRoomWalls["kitchen"]))
        val bathWall = Rgba.fromCompose(FarmLifeCatalog.wallColorById(wallColors["bathroom"] ?: FarmLifeCatalog.defaultRoomWalls["bathroom"]))

        if (!useDynamicBaseWalls) {
            buildThickWall(b, minX, minZ, midX, minZ, northWallH, wt, bedWall, EXTERIOR_PLASTER, fy, hasWindow = roofMode != "open", winColor = winColor, curtainColor = CURTAIN_CREAM, upperMatId = Farm3DMaterial.WALLPAPER, hasWainscot = true, isSelected = isSelected)
            buildThickWall(b, midX, minZ, maxX, minZ, northWallH, wt, bathWall, EXTERIOR_PLASTER, fy, hasWindow = roofMode != "open", winColor = winColor, curtainColor = CURTAIN_SAGE, upperMatId = Farm3DMaterial.PLASTER, hasTileWainscot = true, isSelected = isSelected)

            buildThickWall(b, minX, minZ, minX, midZ, westWallH, wt, bedWall, EXTERIOR_PLASTER, fy, hasWindow = roofMode != "open", winColor = winColor, curtainColor = CURTAIN_CREAM, upperMatId = Farm3DMaterial.WALLPAPER, hasWainscot = true, isSelected = isSelected)
            buildThickWall(b, minX, midZ, minX, maxZ, westWallH, wt, livingWall, EXTERIOR_PLASTER, fy, hasWindow = roofMode != "open", winColor = winColor, curtainColor = CURTAIN_SAGE, upperMatId = Farm3DMaterial.WALLPAPER, hasWainscot = true, isSelected = isSelected)

            buildThickWall(b, maxX, minZ, maxX, midZ, eastWallH, wt, bathWall, EXTERIOR_PLASTER, fy, hasWindow = false, winColor = winColor, hasTileWainscot = true, isSelected = isSelected)
            buildThickWall(b, maxX, midZ, maxX, maxZ, eastWallH, wt, kitchenWall, EXTERIOR_PLASTER, fy, hasWindow = roofMode != "open", winColor = winColor, curtainColor = CURTAIN_CREAM, upperMatId = Farm3DMaterial.PLASTER, hasWainscot = true, isSelected = isSelected)

            buildThickWall(b, midX, minZ, midX, -9.0f, midVerticalH, 0.22f, bedWall, bathWall, fy, hasWindow = false, winColor = winColor, addCap = roofMode != "closed", isSelected = isSelected)
            buildThickWall(b, midX, -7.6f, midX, -4.6f, midVerticalH, 0.22f, livingWall, kitchenWall, fy, hasWindow = false, winColor = winColor, addCap = roofMode != "closed", isSelected = isSelected)
            buildThickWall(b, midX, -3.2f, midX, maxZ, midVerticalH, 0.22f, livingWall, kitchenWall, fy, hasWindow = false, winColor = winColor, addCap = roofMode != "closed", isSelected = isSelected)

            buildThickWall(b, minX, midZ, -7.5f, midZ, midHorizontalH, 0.22f, bedWall, livingWall, fy, hasWindow = false, winColor = winColor, addCap = roofMode != "closed", isSelected = isSelected)
            buildThickWall(b, -5.9f, midZ, -1.1f, midZ, midHorizontalH, 0.22f, bathWall, livingWall, fy, hasWindow = false, winColor = winColor, addCap = roofMode != "closed", isSelected = isSelected)
            buildThickWall(b, 0.6f, midZ, maxX, midZ, midHorizontalH, 0.22f, bathWall, kitchenWall, fy, hasWindow = false, winColor = winColor, addCap = roofMode != "closed", isSelected = isSelected)
        }

        if (roofMode != "full_cutaway") {
            buildInteriorWallFixtures(b, fy, isNight, eastWallH, westWallH)
        }

        if (!useDynamicBaseWalls) {
            if (frontWallH > 2.2f) {
                buildThickWall(b, minX, maxZ, -4.85f, maxZ, frontWallH, wt, livingWall, EXTERIOR_PLASTER, fy, hasWindow = true, winColor = winColor, isSelected = isSelected)
                buildThickWall(b, -3.35f, maxZ, maxX, maxZ, frontWallH, wt, kitchenWall, EXTERIOR_PLASTER, fy, hasWindow = true, winColor = winColor, isSelected = isSelected)
                b.addBoxFromBase(-4.10f, fy, maxZ, 1.60f, 0.24f, wt + 0.08f, WOOD_DARK, snowMask = 0f)
                b.addBoxFromBase(-4.10f, fy + 2.25f, maxZ, 1.50f, (frontWallH - 2.25f).coerceAtLeast(0.01f), wt, EXTERIOR_PLASTER, snowMask = 0f)
                b.addBoxFromBase(-4.10f, fy + 2.55f, maxZ + 0.85f, 3.6f, 0.14f, 1.5f, ROOF_TERRA.shade(0.95f), snowMask = 1.0f)
                b.addBoxFromBase(-5.65f, 0.16f, maxZ + 1.38f, 0.14f, 2.65f, 0.14f, WOOD_DARK, snowMask = 0f)
                b.addBoxFromBase(-2.55f, 0.16f, maxZ + 1.38f, 0.14f, 2.65f, 0.14f, WOOD_DARK, snowMask = 0f)
            } else {
                b.addBoxFromBase((minX + maxX) * 0.5f, fy, maxZ, maxX - minX, frontWallH, wt, STONE_TRIM, snowMask = 0f, matId = Farm3DMaterial.STONE)
                val doorX = -4.10f
                val doorHalf = 0.72f
                val jambH = if (roofMode == "cutaway") 0.36f else 0.30f
                b.addRoundedBoxFromBase(doorX, fy + 0.01f, maxZ, 1.64f, 0.17f, wt + 0.12f, WOOD_WARM, bevel = 0.025f, snowMask = 0f, matId = Farm3DMaterial.WOOD)
                b.addBoxFromBase(doorX, fy + 0.16f, maxZ, 1.32f, 0.03f, wt + 0.16f, STONE_TRIM.shade(1.04f), snowMask = 0f, matId = Farm3DMaterial.FLAGSTONE)
                for (side in listOf(-1f, 1f)) {
                    val jx = doorX + side * doorHalf
                    b.addRoundedBoxFromBase(jx, fy + 0.16f, maxZ, 0.15f, jambH, wt + 0.08f, CREAM.shade(0.96f), bevel = 0.02f, snowMask = 0f, matId = Farm3DMaterial.PAINTED_WOOD)
                    b.addRoundedBoxFromBase(jx + side * 0.08f, fy + 0.16f, maxZ, 0.09f, jambH + 0.03f, wt + 0.14f, WOOD_DARK, bevel = 0.015f, snowMask = 0f, matId = Farm3DMaterial.WOOD)
                    b.addBoxFromBase(jx, fy + 0.16f + jambH, maxZ, 0.23f, 0.055f, wt + 0.16f, WOOD_WARM, snowMask = 0f, matId = Farm3DMaterial.WOOD)
                }
                if (jambH >= 1.15f) {
                    b.addEllipsoid(doorX - doorHalf + 0.10f, fy + 1.00f, maxZ + 0.04f, 0.042f, 0.042f, 0.05f, GOLD, 4, 8, gloss = 0.80f, matId = Farm3DMaterial.METAL)
                }
            }
        }

        if (!isTopDown) {
            b.setMaterial(Farm3DMaterial.STONE)
            listOf(minX to minZ, maxX to minZ, minX to maxZ, maxX to maxZ).forEach { (qx, qz) ->
                for (row in 0..4) {
                    val qy = fy + 0.12f + row * 0.54f
                    val qs = if (row % 2 == 0) 0.44f else 0.34f
                    b.addBoxFromBase(qx, qy, qz, qs, 0.38f, qs, STONE_TRIM.shade(if (row % 2 == 0) 1.0f else 0.92f), snowMask = 0.25f)
                }
            }
        }

        if (roofMode == "closed" && renderBaseRoof && !hideRoofs) {
            val houseCX = (minX + maxX) * 0.5f
            val houseCZ = (minZ + maxZ) * 0.5f
            b.addGabledRoof(
                cx = houseCX,
                baseY = fy + whFull * (if (hasFloor2) 2f else 1f) - 0.05f,
                cz = houseCZ,
                widthX = (maxX - minX) + 1.05f,
                depthZ = (maxZ - minZ) + 1.05f,
                ridgeH = 2.65f,
                roofColor = ROOF_TERRA,
                gableColor = EXTERIOR_PLASTER,
                snowMask = 1.0f,
                gableMinX = minX,
                gableMaxX = maxX,
                gableMinZ = minZ,
                gableMaxZ = maxZ
            )
        } else if (roofMode != "closed" && !useDynamicBaseWalls) {
            val capColor = if (isSelected) GOLD else WOOD_DARK
            if (northWallH > 2.0f) {
                b.addBoxFromBase((minX + maxX) * 0.5f, fy + northWallH, minZ, maxX - minX + wt, 0.14f, wt + 0.05f, capColor, snowMask = 0.5f)
            }
            if (westWallH > 2.0f) {
                b.addBoxFromBase(minX, fy + westWallH, (minZ + maxZ) * 0.5f, wt + 0.05f, 0.14f, maxZ - minZ + wt, capColor, snowMask = 0.5f)
            }
            if (eastWallH > 2.0f) {
                b.addBoxFromBase(maxX, fy + eastWallH, (minZ + maxZ) * 0.5f, wt + 0.05f, 0.14f, maxZ - minZ + wt, capColor, snowMask = 0.5f)
            }
            if (frontWallH > 2.2f) {
                b.addBoxFromBase((minX + maxX) * 0.5f, fy + frontWallH, maxZ, maxX - minX + wt, 0.14f, wt + 0.05f, capColor, snowMask = 0.5f)
            }
        }

        if (isSelected) {
            b.setMaterial(Farm3DMaterial.PLAIN)
            val outlineY = fy + 0.08f
            b.addBoxFromBase((minX + maxX) * 0.5f, outlineY, minZ - 0.25f, maxX - minX + 0.7f, 0.09f, 0.12f, GOLD, snowMask = 0f)
            b.addBoxFromBase((minX + maxX) * 0.5f, outlineY, maxZ + 1.88f, maxX - minX + 0.7f, 0.09f, 0.12f, GOLD, snowMask = 0f)
            b.addBoxFromBase(minX - 0.25f, outlineY, (minZ + maxZ + 1.6f) * 0.5f, 0.12f, 0.09f, (maxZ - minZ) + 2.3f, GOLD, snowMask = 0f)
            b.addBoxFromBase(maxX + 0.25f, outlineY, (minZ + maxZ + 1.6f) * 0.5f, 0.12f, 0.09f, (maxZ - minZ) + 2.3f, GOLD, snowMask = 0f)
        }
        b.pop()
    }

    /**
     * Cozy built-in wall decorations inside the 4 rooms:
     * - Bedroom: twin wooden nightstands with glowing bedside lamps + framed botanical print
     * - Bathroom: silver-framed mirror + wall shower pipe & chrome showerhead + stacked towels
     * - Kitchen: mounted upper wooden cabinets + range hood + retro mint fridge
     * - Living Room: framed landscape artwork on west wall + tall corner bookshelf
     */
    private fun buildDetailedRug(
        b: Farm3DMeshBuilder,
        cx: Float, floorY: Float, cz: Float,
        w: Float, d: Float,
        outerC: Rgba,
        midC: Rgba,
        centerC: Rgba,
        withFringe: Boolean = true
    ) {
        // Single non-overlapping flat-top layer strictly flush at floorY + RUG_TOP_OFFSET
        // so NO coplanar surfaces ever Z-fight with shadows, cat paws, or avatar boots!
        val h = Farm3DWorld.RUG_TOP_OFFSET
        val outerBorder = if (withFringe) 0.28f else 0.12f
        val innerBorder = if (withFringe) 0.34f else 0.0f
        b.setMaterial(Farm3DMaterial.FABRIC)

        // Outer border strips (4 non-overlapping rectangles)
        val innerW = (w - outerBorder * 2f).coerceAtLeast(0.1f)
        val innerD = (d - outerBorder * 2f).coerceAtLeast(0.1f)
        b.addBoxFromBase(cx, floorY, cz - (d - outerBorder) * 0.5f, w, h, outerBorder, outerC, snowMask = 0f)
        b.addBoxFromBase(cx, floorY, cz + (d - outerBorder) * 0.5f, w, h, outerBorder, outerC, snowMask = 0f)
        b.addBoxFromBase(cx - (w - outerBorder) * 0.5f, floorY, cz, outerBorder, h, innerD, outerC, snowMask = 0f)
        b.addBoxFromBase(cx + (w - outerBorder) * 0.5f, floorY, cz, outerBorder, h, innerD, outerC, snowMask = 0f)

        if (innerBorder > 0.05f && innerW > innerBorder * 2.2f && innerD > innerBorder * 2.2f) {
            val coreW = innerW - innerBorder * 2f
            val coreD = innerD - innerBorder * 2f
            b.addBoxFromBase(cx, floorY, cz - (innerD - innerBorder) * 0.5f, innerW, h, innerBorder, midC, snowMask = 0f)
            b.addBoxFromBase(cx, floorY, cz + (innerD - innerBorder) * 0.5f, innerW, h, innerBorder, midC, snowMask = 0f)
            b.addBoxFromBase(cx - (innerW - innerBorder) * 0.5f, floorY, cz, innerBorder, h, coreD, midC, snowMask = 0f)
            b.addBoxFromBase(cx + (innerW - innerBorder) * 0.5f, floorY, cz, innerBorder, h, coreD, midC, snowMask = 0f)
            b.addBoxFromBase(cx, floorY, cz, coreW, h, coreD, centerC, snowMask = 0f)
        } else {
            b.addBoxFromBase(cx, floorY, cz, innerW, h, innerD, midC, snowMask = 0f)
        }

        if (withFringe) {
            val fringeCount = 8
            for (i in 0 until fringeCount) {
                val zOff = -d * 0.44f + (d * 0.88f) * (i.toFloat() / (fringeCount - 1))
                b.addBoxFromBase(cx - w * 0.5f - 0.06f, floorY, cz + zOff, 0.12f, h * 0.72f, 0.055f, CREAM, snowMask = 0f)
                b.addBoxFromBase(cx + w * 0.5f + 0.06f, floorY, cz + zOff, 0.12f, h * 0.72f, 0.055f, CREAM, snowMask = 0f)
            }
        }
    }

    private fun buildInteriorWallFixtures(
        b: Farm3DMeshBuilder,
        fy: Float,
        @Suppress("UNUSED_PARAMETER") isNight: Boolean,
        eastWallH: Float = Farm3DWorld.WALL_HEIGHT,
        westWallH: Float = Farm3DWorld.WALL_HEIGHT
    ) {
        // Architectural wall finish strips only — all rugs, nightstands, art, mirrors, shelves,
        // fridge, upper cabinets, range hood, shower head & bookshelf are now movable GardenDecor items.
        if (eastWallH >= 1.9f) {
            b.addBoxFromBase(3.86f, fy + 0.86f, -4.35f, 0.08f, 1.02f, 3.60f, Rgba.fromHex(0xB86A50), snowMask = 0f, matId = Farm3DMaterial.BRICK)
        }
        if (westWallH >= 2.0f) {
            b.addBoxFromBase(-10.18f, fy + 0.16f, -5.25f, 0.08f, 2.85f, 1.65f, STONE_TRIM.shade(0.92f), snowMask = 0f, matId = Farm3DMaterial.STONE)
        }
    }

    fun floorMaterialForStyle(styleId: String): Float = when (styleId) {
        "concrete" -> Farm3DMaterial.CONCRETE
        "oak", "walnut_floor", "oak_plank", "terrace" -> Farm3DMaterial.WOOD
        "stone" -> Farm3DMaterial.STONE
        "brick" -> Farm3DMaterial.BRICK
        "rock_ground" -> Farm3DMaterial.ROCK
        "flagstone_path" -> Farm3DMaterial.FLAGSTONE
        "meadow_grass" -> Farm3DMaterial.GRASS
        "garden_soil" -> Farm3DMaterial.SOIL
        "birch_bark_mulch" -> Farm3DMaterial.BIRCH_BARK
        "pine_bark_mulch" -> Farm3DMaterial.PINE_BARK
        "maple_bark_mulch" -> Farm3DMaterial.MAPLE_BARK
        "palm_trunk_fiber" -> Farm3DMaterial.PALM_BARK
        "straw_mulch" -> Farm3DMaterial.WICKER_STRAW
        else -> Farm3DMaterial.TILE
    }

    private fun isFlushNatureSurface(styleId: String): Boolean = styleId in setOf(
        "rock_ground",
        "flagstone_path",
        "meadow_grass",
        "garden_soil",
        "birch_bark_mulch",
        "pine_bark_mulch",
        "maple_bark_mulch",
        "palm_trunk_fiber",
        "straw_mulch"
    )

    private fun buildRoomFloor(
        b: Farm3DMeshBuilder,
        x0: Float, x1: Float, z0: Float, z1: Float,
        floorY: Float,
        styleId: String
    ) {
        val style = FarmLifeCatalog.floorStyleById(styleId)
        val c1 = Rgba.fromCompose(style.baseColor)
        val c2 = Rgba.fromCompose(style.altColor)
        val isConcrete = styleId == "concrete"
        val isWood = styleId.contains("wood") || styleId.contains("oak") || styleId.contains("plank") ||
            styleId.contains("walnut") || styleId.contains("parquet") || styleId.contains("pine") || styleId == "terrace"
        val floorMat = floorMaterialForStyle(styleId)
        val floorGloss = when {
            isConcrete -> 0.05f
            isWood -> 0.16f
            floorMat == Farm3DMaterial.TILE -> 0.38f
            else -> 0.08f
        }
        val cols = if (isWood) 6 else 5
        val rows = if (isWood) 5 else 4
        val cw = (x1 - x0) / cols
        val rd = (z1 - z0) / rows
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val tileColor = if ((r + c) % 2 == 0) c1 else c2
                b.addBoxFromBase(
                    x0 + (c + 0.5f) * cw,
                    floorY - 0.02f,
                    z0 + (r + 0.5f) * rd,
                    cw - 0.01f,
                    0.04f,
                    rd - 0.01f,
                    tileColor,
                    snowMask = 0f,
                    gloss = floorGloss,
                    matId = floorMat
                )
            }
        }
    }

    fun buildAnimatedDoor(
        b: Farm3DMeshBuilder,
        cx: Float,
        cz: Float,
        base: Float,
        horizontal: Boolean,
        width: Float,
        height: Float,
        progress: Float,
        rightHinged: Boolean = false,
        customSpecRaw: String = ""
    ) {
        val hingeX = if (rightHinged) width * 0.5f else -width * 0.5f
        val sweep = if (rightHinged) -progress * 100f else progress * 100f
        val bodyOffsetX = if (rightHinged) -width * 0.5f else width * 0.5f
        val handleX = if (rightHinged) -width * 0.83f else width * 0.83f
        val cSpec = com.example.data.model.ModelCustomSpec.decode(customSpecRaw)
        val doorOverrides = Farm3DMaterialOverrides.overridesForDoor(cSpec)
        b.push()
        if (doorOverrides.isNotEmpty()) b.setMaterialOverrides(doorOverrides)
        b.translate(cx, base, cz)
        if (!horizontal) b.rotateY(-90f)
        b.translate(hingeX, 0f, 0f)
        b.rotateY(sweep)
        b.addBoxFromBase(bodyOffsetX, 0.04f, 0f, width, height - 0.07f, 0.12f, WOOD_WARM.shade(0.88f), snowMask = 0f, matId = Farm3DMaterial.WOOD)
        for (side in listOf(-1f, 1f)) {
            b.addBoxFromBase(bodyOffsetX, 1.45f, side * 0.067f, width * 0.58f, 0.47f, 0.018f, Rgba.fromHex(0xB8D5DF), snowMask = 0f, matId = Farm3DMaterial.PLAIN)
            b.addEllipsoid(handleX, 1.02f, side * 0.10f, 0.045f, 0.045f, 0.045f, GOLD, 4, 8, gloss = 0.80f, matId = Farm3DMaterial.METAL)
        }
        b.pop()
    }

    fun buildAnimatedWindow(
        b: Farm3DMeshBuilder,
        glassB: Farm3DMeshBuilder,
        cx: Float,
        cz: Float,
        baseY: Float,
        horizontal: Boolean,
        width: Float,
        height: Float,
        progress: Float,
        isNight: Boolean,
        outwardSign: Float = 1f,
        spec: com.example.data.model.WindowSpec = com.example.data.model.WindowSpec.DEFAULT
    ) {
        val layout = com.example.data.model.ModularWindowGeometry.computeLayout(
            outerWidth = width,
            outerHeight = height,
            sillHeight = 0f,
            spec = spec,
            outwardSign = outwardSign,
            baseY = baseY,
            groupProgress = { progress }
        )
        Farm3DModularWindowRenderer.buildModularWindowPanels(b, glassB, cx, cz, horizontal, layout, isNight)
    }

    /** Dynamic sweeping paint or wood-panel plank overlay used during the ~2s/wall save animation. */
    fun buildWallFinishSweepOverlay(
        b: Farm3DMeshBuilder,
        w: com.example.data.model.HouseWallSegment,
        colorId: String,
        isWoodPanel: Boolean,
        progress01: Float
    ) {
        val p = progress01.coerceIn(0f, 1f)
        if (p <= 0.01f) return
        val baseY = if (w.floor >= 2) {
            val cx = (w.x0 + w.x1) * 0.5f; val cz = (w.z0 + w.z1) * 0.5f
            Farm3DWorld.floorBaseY(2, w.id.startsWith("hw_") || Farm3DWorld.isPointOnHouseFloor2(cx, cz), cx, cz)
        } else if (w.id.startsWith("hw_")) Farm3DWorld.HOUSE_FLOOR_Y else 0f
        val wallH = FarmWallGeometry.clampWallHeight(w.height) - 0.12f
        val len = kotlin.math.hypot(w.x1 - w.x0, w.z1 - w.z0).coerceAtLeast(0.4f)
        val horiz = kotlin.math.abs(w.x1 - w.x0) >= kotlin.math.abs(w.z1 - w.z0)
        val thickness = if (w.id.startsWith("hw_mid_")) 0.25f else Farm3DWorld.WALL_THICKNESS + 0.04f
        val drawC = if (isWoodPanel) Rgba.fromHex(0xB5895A) else Rgba.fromCompose(FarmLifeCatalog.wallColorById(colorId))
        val mat = if (isWoodPanel) Farm3DMaterial.WOOD else Farm3DMaterial.PLASTER
        val cx = (w.x0 + w.x1) * 0.5f
        val cz = (w.z0 + w.z1) * 0.5f
        b.push()
        b.translate(cx, baseY + 0.06f, cz)
        if (!horiz) b.rotateY(-90f)
        if (isWoodPanel) {
            val plankCount = 7
            val plankH = wallH / plankCount
            val visiblePlanks = (p * plankCount).toInt().coerceAtLeast(1)
            for (i in 0 until visiblePlanks.coerceAtMost(plankCount)) {
                val py = i * plankH
                val plankTint = drawC.shade(if (i % 2 == 0) 0.96f else 1.05f)
                b.addBoxFromBase(0f, py, 0f, len, plankH - 0.025f, thickness, plankTint, snowMask = 0f, matId = mat)
            }
        } else {
            val coveredLen = (len * p).coerceAtLeast(0.12f)
            val startX = -len * 0.5f + coveredLen * 0.5f
            b.addBoxFromBase(startX, 0f, 0f, coveredLen, wallH, thickness, drawC, snowMask = 0f, matId = mat)
        }
        b.pop()
    }

    private fun buildThickWall(
        b: Farm3DMeshBuilder,
        x0: Float, z0: Float, x1: Float, z1: Float,
        height: Float,
        thickness: Float,
        innerColor: Rgba,
        outerColor: Rgba,
        baseY: Float,
        hasWindow: Boolean,
        winColor: Rgba,
        curtainColor: Rgba = CURTAIN_CREAM,
        addCap: Boolean = false,
        upperMatId: Float = Farm3DMaterial.PLASTER,
        hasWainscot: Boolean = false,
        hasTileWainscot: Boolean = false,
        openingOffset: Float = 0.5f,
        isSelected: Boolean = false,
        windowOffsets: List<Float> = if (hasWindow) listOf(openingOffset) else emptyList(),
        windowSills: List<Float> = windowOffsets.map { 1.15f },
        windowWidths: List<Float> = emptyList(),
        windowHeights: List<Float> = emptyList(),
        windowSpecs: List<com.example.data.model.WindowSpec> = emptyList(),
        windowCustomSpecs: List<String> = emptyList(),
        isExteriorWall: Boolean = true,
        windowExteriorFlags: List<Boolean> = emptyList(),
        windowOutwardSigns: List<Float> = emptyList()
    ) {
        val dx = x1 - x0
        val dz = z1 - z0
        val isHorizontal = kotlin.math.abs(dx) >= kotlin.math.abs(dz)
        val len = if (isHorizontal) kotlin.math.abs(dx) else kotlin.math.abs(dz)
        if (len < 0.05f || height < 0.05f) return
        val cx = (x0 + x1) * 0.5f
        val cz = (z0 + z1) * 0.5f
        val sx = if (isHorizontal) len + thickness else thickness
        val sz = if (isHorizontal) thickness else len + thickness
        val wallTint = if (isSelected) Rgba.lerp(innerColor, GOLD, 0.35f) else innerColor.shade(0.98f)

        // Base wall slab (textured wallpaper or stucco plaster!)
        val cutWindows = windowOffsets.isNotEmpty() && height > 2.35f && len >= 1.25f
        val defaultOpeningWidth = when {
            windowOffsets.size >= 3 || len < 1.9f -> 1.02f
            len < 2.6f -> 1.18f
            else -> 1.48f
        }
        fun resolvedWinW(idx: Int): Float =
            (windowWidths.getOrNull(idx) ?: defaultOpeningWidth).coerceIn(
                0.45f,
                (len - 2f * com.example.data.model.WallOpeningGeometry.EDGE_MARGIN_M).coerceAtLeast(0.45f)
            )
        fun resolvedWinH(idx: Int, sill: Float): Float =
            (windowHeights.getOrNull(idx) ?: com.example.data.model.WallOpeningGeometry.DEFAULT_WINDOW_HEIGHT_M).coerceIn(
                0.45f,
                (height - sill - com.example.data.model.WallOpeningGeometry.CEILING_CLEARANCE).coerceAtLeast(0.45f)
            )
        if (!cutWindows) {
            b.addBoxFromBase(cx, baseY, cz, sx, height, sz, wallTint, snowMask = 0f, matId = upperMatId)
        } else {
            val lo = if (isHorizontal) minOf(x0,x1) else minOf(z0,z1)
            val hi = lo + len
            fun slab(a: Float, end: Float, y: Float, h: Float) {
                if (end-a <= 0.001f || h <= 0.001f) return
                b.addBoxFromBase(if(isHorizontal) (a+end)/2f else cx,baseY+y,
                    if(isHorizontal) cz else (a+end)/2f,if(isHorizontal) end-a else thickness,h,
                    if(isHorizontal) thickness else end-a,wallTint,snowMask=0f,matId=upperMatId)
            }
            var cursor = lo-thickness/2f
            for (i in windowOffsets.indices.sortedBy { windowOffsets[it] }) {
                val opW = resolvedWinW(i)
                val maxSill = (height - com.example.data.model.WallOpeningGeometry.CEILING_CLEARANCE - 0.45f).coerceAtLeast(0f)
                val sill = windowSills.getOrElse(i) { com.example.data.model.WallOpeningGeometry.DEFAULT_WINDOW_SILL }.coerceIn(0f, maxSill)
                val opH = resolvedWinH(i, sill)
                val c = com.example.data.model.WallOpeningGeometry.clampedCenterAlong(lo, hi, windowOffsets[i], opW * 0.5f)
                val left = maxOf(cursor,c-opW/2f)
                val right = c+opW/2f
                slab(cursor,left,0f,height)
                slab(left,right,0f,sill)
                slab(left,right,sill+opH,height-sill-opH)
                cursor = maxOf(cursor,right)
            }
            slab(cursor,hi+thickness/2f,0f,height)
        }
        // Clip each trim band against the actual window rectangle, rather than removing the whole band.
        fun trimBand(y: Float, h: Float, extra: Float, color: Rgba, mat: Float, gloss: Float = 0f) {
            val lo = if (isHorizontal) minOf(x0,x1) else minOf(z0,z1)
            val hi = lo + len
            var pieces = listOf(floatArrayOf(lo - thickness/2f, hi + thickness/2f, y, y+h))
            if (cutWindows) for (i in windowOffsets.indices) {
                val w = resolvedWinW(i)
                val maxSill = (height - com.example.data.model.WallOpeningGeometry.CEILING_CLEARANCE - 0.45f).coerceAtLeast(0f)
                val sill = windowSills.getOrElse(i) { com.example.data.model.WallOpeningGeometry.DEFAULT_WINDOW_SILL }.coerceIn(0f, maxSill)
                val top = sill + resolvedWinH(i, sill)
                val center = com.example.data.model.WallOpeningGeometry.clampedCenterAlong(lo, hi, windowOffsets[i], w * 0.5f)
                pieces = pieces.flatMap { p ->
                    val l = maxOf(p[0], center-w/2f); val rr = minOf(p[1], center+w/2f)
                    val bot = maxOf(p[2], sill); val t = minOf(p[3], top)
                    if (l >= rr || bot >= t) listOf(p) else listOf(
                        floatArrayOf(p[0],l,p[2],p[3]), floatArrayOf(rr,p[1],p[2],p[3]),
                        floatArrayOf(l,rr,p[2],bot), floatArrayOf(l,rr,t,p[3])
                    ).filter { it[1]-it[0] > 0.001f && it[3]-it[2] > 0.001f }
                }
            }
            for (p in pieces) b.addBoxFromBase(
                if (isHorizontal) (p[0]+p[1])/2f else cx, baseY+p[2],
                if (isHorizontal) cz else (p[0]+p[1])/2f,
                if (isHorizontal) p[1]-p[0] else thickness+extra, p[3]-p[2],
                if (isHorizontal) thickness+extra else p[1]-p[0], color, snowMask=0f, gloss=gloss, matId=mat)
        }
        if (height > 1.8f && hasWainscot) {
            trimBand(0.14f, 0.78f, 0.03f, innerColor.shade(0.84f), Farm3DMaterial.WOOD)
            trimBand(0.91f, 0.07f, 0.06f, CREAM.shade(0.96f), Farm3DMaterial.WOOD)
        } else if (height > 1.8f && hasTileWainscot) {
            trimBand(0.14f, 1.18f, 0.035f, Rgba.fromHex(0xE8F1F4), Farm3DMaterial.TILE, 0.45f)
            trimBand(1.32f, 0.06f, 0.055f, STONE_TRIM, Farm3DMaterial.TILE, 0.35f)
        }
        if (height > 0.45f) trimBand(0f, 0.18f, 0.065f, WOOD_DARK.shade(1.06f), Farm3DMaterial.WOOD)
        // Clean wooden cutaway top cap on lowered interior divider walls (or bright gold highlight if selected!)
        if (isSelected) {
            b.addBoxFromBase(cx, baseY + height, cz, sx + 0.06f, 0.10f, sz + 0.06f, GOLD, snowMask = 0f, matId = Farm3DMaterial.PLAIN)
        } else if (addCap) {
            b.addBoxFromBase(cx, baseY + height, cz, sx + 0.03f, 0.07f, sz + 0.03f, WOOD_WARM.shade(0.95f), snowMask = 0f, matId = Farm3DMaterial.WOOD)
        }
        // Subtle exterior cornice / crown molding beam on full height walls
        if (height > 2.0f) {
            b.addBoxFromBase(cx, baseY + height - 0.16f, cz, sx + 0.05f, 0.13f, sz + 0.05f, outerColor.shade(0.90f), snowMask = 0f, matId = Farm3DMaterial.WOOD)
        }
        if (cutWindows) {
            for ((index, rawT) in windowOffsets.withIndex()) {
                val maxSill = (height - com.example.data.model.WallOpeningGeometry.CEILING_CLEARANCE - 0.45f).coerceAtLeast(0f)
                val sill = windowSills.getOrElse(index) { com.example.data.model.WallOpeningGeometry.DEFAULT_WINDOW_SILL }.coerceIn(0f, maxSill)
                val winW = resolvedWinW(index)
                val winH = resolvedWinH(index, sill)
                val lo = if (isHorizontal) kotlin.math.min(x0, x1) else kotlin.math.min(z0, z1)
                val hi = lo + len
                val alongC = com.example.data.model.WallOpeningGeometry.clampedCenterAlong(lo, hi, rawT, winW * 0.5f)
                val wx = if (isHorizontal) alongC else cx
                val wz = if (isHorizontal) cz else alongC
                val wSpec = windowSpecs.getOrElse(index) { com.example.data.model.WindowSpec.DEFAULT }
                val fallbackOut = Farm3DModularWindowRenderer.outwardSignForOpening(wx, wz, isHorizontal)
                val outward = windowOutwardSigns.getOrElse(index) { fallbackOut }
                val winExt = windowExteriorFlags.getOrElse(index) { isExteriorWall }
                val layout = com.example.data.model.ModularWindowGeometry.computeLayout(
                    outerWidth = winW,
                    outerHeight = winH,
                    sillHeight = sill,
                    spec = wSpec,
                    outwardSign = outward,
                    baseY = baseY,
                    isExteriorWall = winExt
                )
                Farm3DModularWindowRenderer.buildWindowStaticStructure(
                    b = b,
                    cx = wx,
                    cz = wz,
                    wallBaseY = baseY,
                    isHorizontal = isHorizontal,
                    wallThickness = thickness,
                    layout = layout,
                    outwardSign = outward,
                    curtainColor = curtainColor,
                    isSelected = isSelected,
                    customSpecRaw = windowCustomSpecs.getOrElse(index) { "" }
                )
            }
        }
    }

    /**
     * Warm timber & red barn on the east side for horse, sheep & hay storage.
     */
    fun buildBarn(
        b: Farm3DMeshBuilder,
        roofMode: String,
        isNight: Boolean = false,
        waterB: Farm3DMeshBuilder? = null,
        offsetX: Float = 0f,
        offsetZ: Float = 0f,
        isSelected: Boolean = false,
        cameraYaw: Float = 0f,
        focusWallId: String? = null
    ) {
        val minX = Farm3DWorld.BARN_MIN_X
        val maxX = Farm3DWorld.BARN_MAX_X
        val minZ = Farm3DWorld.BARN_MIN_Z
        val maxZ = Farm3DWorld.BARN_MAX_Z
        val cx = (minX + maxX) * 0.5f
        val cz = (minZ + maxZ) * 0.5f
        val w = maxX - minX
        val d = maxZ - minZ
        val wh = when (roofMode) {
            "full_cutaway" -> 0.24f
            "open" -> 0.55f
            else -> 3.15f
        }

        b.push()
        b.translate(offsetX, 0f, offsetZ)
        if (waterB != null && waterB !== b) {
            waterB.push()
            waterB.translate(offsetX, 0f, offsetZ)
        }

        // Stone foundation skirt + plank floor + golden straw bed
        b.setMaterial(Farm3DMaterial.STONE)
        b.addBoxFromBase(cx, 0f, cz, w + 0.24f, 0.16f, d + 0.24f, if (isSelected) GOLD else STONE_BASE, snowMask = 0.2f)
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addBoxFromBase(cx, 0.14f, cz, w, 0.08f, d, WOOD_WARM.shade(0.84f), snowMask = 0f)
        b.addBoxFromBase(cx + 0.8f, 0.22f, cz - 0.8f, 2.3f, 0.05f, 1.9f, Rgba.fromHex(0xDFBD68), snowMask = 0f, matId = Farm3DMaterial.WICKER_STRAW)

        // The barn has an open south face. Lower only existing camera-facing walls unless focused for customization.
        val backH = Farm3DWorld.barnFixedWallHeight("bw_north", roofMode, cameraYaw, focusWallId)
        val leftH = Farm3DWorld.barnFixedWallHeight("bw_west", roofMode, cameraYaw, focusWallId)
        val rightH = Farm3DWorld.barnFixedWallHeight("bw_east", roofMode, cameraYaw, focusWallId)
        b.addBoxFromBase(cx, 0.16f, minZ, w, backH, 0.26f, BARN_RED, snowMask = 0f)
        b.addBoxFromBase(minX, 0.16f, cz, 0.26f, leftH, d, BARN_RED.shade(0.92f), snowMask = 0f)
        b.addBoxFromBase(maxX, 0.16f, cz, 0.26f, rightH, d, BARN_RED.shade(0.92f), snowMask = 0f)
        for ((px,pz) in listOf(minX to minZ,maxX to minZ,minX to maxZ,maxX to maxZ)) {
            val sideH = if(px==minX) leftH else rightH
            val cornerH = if(pz==minZ) minOf(sideH,backH) else sideH
            b.addBoxFromBase(px,0.16f,pz,0.34f,cornerH,0.34f,CREAM,snowMask=0f)
        }

        if (backH > 1.5f) {
            b.addBoxFromBase(cx, 0.16f + wh - 0.14f, minZ + 0.05f, w, 0.16f, 0.32f, CREAM, snowMask = 0f)
            b.addBoxFromBase(cx - 0.75f, 0.20f, minZ + 0.18f, 1.38f, 2.05f, 0.09f, BARN_RED.shade(0.76f), snowMask = 0f)
            b.addBoxFromBase(cx + 0.75f, 0.20f, minZ + 0.18f, 1.38f, 2.05f, 0.09f, BARN_RED.shade(0.76f), snowMask = 0f)
            b.addBoxFromBase(cx, 2.26f, minZ + 0.20f, 3.05f, 0.12f, 0.12f, CREAM, snowMask = 0f)
            b.addBoxFromBase(cx, 1.24f, minZ + 0.22f, 2.95f, 0.10f, 0.08f, CREAM, snowMask = 0f)
            b.addBoxFromBase(cx - 0.04f, 0.20f, minZ + 0.22f, 0.10f, 2.05f, 0.08f, CREAM, snowMask = 0f)
            b.addBoxFromBase(cx + 0.04f, 0.20f, minZ + 0.22f, 0.10f, 2.05f, 0.08f, CREAM, snowMask = 0f)
            for (side in listOf(-0.75f, 0.75f)) {
                b.push(); b.translate(cx + side, 1.22f, minZ + 0.23f); b.rotateZ(42f); b.addBox(0f, 0f, 0f, 0.09f, 1.68f, 0.05f, CREAM); b.pop()
                b.push(); b.translate(cx + side, 1.22f, minZ + 0.23f); b.rotateZ(-42f); b.addBox(0f, 0f, 0f, 0.09f, 1.68f, 0.05f, CREAM); b.pop()
            }
        }
        if (leftH > 1.5f) {
            val winGlow = if (isNight) WINDOW_NIGHT else WINDOW_DAY
            b.addBoxFromBase(minX + 0.16f, 1.48f, cz + 0.85f, 0.10f, 0.92f, 1.12f, CREAM, snowMask = 0f)
            b.addBoxFromBase(minX + 0.18f, 1.56f, cz + 0.85f, 0.08f, 0.76f, 0.96f, winGlow, snowMask = 0f, matId = Farm3DMaterial.PLAIN)
            b.addBoxFromBase(minX + 0.20f, 1.91f, cz + 0.85f, 0.08f, 0.06f, 0.98f, CREAM, snowMask = 0f)
            val lampC = if (isNight) Rgba.fromHex(0xFFE78E) else Rgba.fromHex(0xEDE0B0)
            b.addBoxFromBase(minX - 0.18f, 2.38f, maxZ - 0.08f, 0.26f, 0.06f, 0.06f, METAL, snowMask = 0f, matId = Farm3DMaterial.METAL)
            b.addBoxFromBase(minX - 0.26f, 2.08f, maxZ - 0.08f, 0.20f, 0.26f, 0.20f, lampC, snowMask = 0f, matId = Farm3DMaterial.PLAIN)
            b.addCone(minX - 0.26f, 2.34f, maxZ - 0.08f, 0.18f, 0.12f, WOOD_DARK, 6, snowMask = 0.6f)
        }

        val bx = minX - 0.44f
        val bz = maxZ - 0.62f
        b.addHollowCylinder(bx, 0f, bz, outerRBot = 0.30f, outerRTop = 0.28f, innerR = 0.22f, height = 0.74f, color = WOOD_WARM, segments = 12, snowMask = 0.35f, matId = Farm3DMaterial.WOOD, innerColor = WOOD_DARK.shade(0.70f))
        b.addInnerDisk(bx, 0.16f, bz, 0.22f, WOOD_DARK.shade(0.75f), segments = 12, matId = Farm3DMaterial.WOOD)
        b.addCylinder(bx, 0.20f, bz, 0.31f, 0.31f, 0.05f, METAL, 12, gloss = 0.5f, matId = Farm3DMaterial.METAL)
        b.addCylinder(bx, 0.56f, bz, 0.295f, 0.295f, 0.05f, METAL, 12, gloss = 0.5f, matId = Farm3DMaterial.METAL)
        val wTarget = waterB ?: b
        wTarget.addWaterDisc(
            cx = bx, y = 0.56f, cz = bz, rx = 0.215f,
            centerColor = Rgba(0.20f, 0.54f, 0.70f, 0.76f),
            edgeColor = Rgba(0.42f, 0.76f, 0.88f, 0.58f),
            segments = 12
        )

        if (roofMode == "closed") {
            val roofBaseY = 0.16f + wh - 0.05f
            b.addGabledRoof(
                cx = cx,
                baseY = roofBaseY,
                cz = cz,
                widthX = w + 0.9f,
                depthZ = d + 0.9f,
                ridgeH = 2.15f,
                roofColor = Rgba.fromHex(0x7A4935),
                gableColor = BARN_RED,
                snowMask = 1.0f
            )
            b.addBoxFromBase(cx, roofBaseY + 1.85f, cz, 1.05f, 0.72f, 1.05f, BARN_RED.shade(0.95f), snowMask = 0.3f)
            b.addBoxFromBase(cx, roofBaseY + 2.02f, cz, 1.12f, 0.36f, 0.52f, WOOD_DARK, snowMask = 0f)
            b.addGabledRoof(cx, roofBaseY + 2.55f, cz, 1.32f, 1.32f, 0.55f, Rgba.fromHex(0x643B2B), CREAM, snowMask = 1.0f)
            b.addBoxFromBase(cx, roofBaseY + 0.25f, maxZ + 0.48f, 1.05f, 0.92f, 0.08f, WOOD_DARK, snowMask = 0f)
            b.addBoxFromBase(cx, roofBaseY + 0.25f, maxZ + 0.52f, 1.18f, 0.08f, 0.08f, CREAM, snowMask = 0f)
            b.addBoxFromBase(cx, roofBaseY + 1.35f, maxZ + 0.72f, 0.16f, 0.16f, 0.72f, CREAM, snowMask = 0.5f)
        }

        if (isSelected) {
            b.setMaterial(Farm3DMaterial.PLAIN)
            b.addBoxFromBase(cx, 0.18f, minZ - 0.22f, w + 0.6f, 0.08f, 0.12f, GOLD, snowMask = 0f)
            b.addBoxFromBase(cx, 0.18f, maxZ + 0.22f, w + 0.6f, 0.08f, 0.12f, GOLD, snowMask = 0f)
            b.addBoxFromBase(minX - 0.22f, 0.18f, cz, 0.12f, 0.08f, d + 0.6f, GOLD, snowMask = 0f)
            b.addBoxFromBase(maxX + 0.22f, 0.18f, cz, 0.12f, 0.08f, d + 0.6f, GOLD, snowMask = 0f)
        }

        if (waterB != null && waterB !== b) {
            waterB.pop()
        }
        b.pop()
    }

    /**
     * Full-yard farmable grid: undug grass cells remain seamless natural green meadow;
     * ONLY dug (`tilled` / `fertile`) or planted plots render raised timber-framed 3D beds!
     */
    fun buildFarmFieldAndCrops(
        b: Farm3DMeshBuilder,
        plots: List<GardenPlot>,
        nowMs: Long,
        @Suppress("UNUSED_PARAMETER") animTime: Float,
        hasExternalCropModel: (slotIndex: Int, speciesId: String, stage: Int) -> Boolean = { _, _, _ -> false }
    ) {
        val ps = Farm3DWorld.PLOT_SIZE
        for (plot in plots) {
            val slot = plot.slotIndex.toInt()
            if (!Farm3DWorld.isFarmableSlot(slot)) continue
            val isGrass = plot.soilState == "grass" && plot.species.isBlank()
            if (isGrass) continue

            val center = Farm3DWorld.plotWorldCenter(slot)
            val cx = center.x
            val cz = center.z
            val health = if (plot.species.isNotBlank()) GardenClockEngine.evaluatePlotHealth(plot, nowMs) else null
            val isWet = plot.hydration >= 60L && health?.state == CropHealthState.FRESH
            val isFertilized = plot.isFertilized(nowMs)
            val soilColor = when {
                isFertilized -> if (isWet) Rgba.fromHex(0x2B1A0F) else Rgba.fromHex(0x4A2E1B)
                plot.soilState == "fertile" -> if (isWet) Rgba.fromHex(0x362114) else Rgba.fromHex(0x5B3B24)
                else -> if (isWet) Rgba.fromHex(0x4D301E) else Rgba.fromHex(0x7E5739)
            }
            val bedGloss = if (isWet) 0.24f else 0.02f

            // Subtle individual timber frame border per dug plot
            b.setMaterial(Farm3DMaterial.WOOD)
            b.addBoxFromBase(cx, 0.0f, cz - (ps * 0.48f), ps - 0.04f, 0.14f, 0.08f, WOOD_DARK.shade(1.08f), snowMask = 0.5f)
            b.addBoxFromBase(cx, 0.0f, cz + (ps * 0.48f), ps - 0.04f, 0.14f, 0.08f, WOOD_DARK.shade(1.08f), snowMask = 0.5f)
            b.addBoxFromBase(cx - (ps * 0.48f), 0.0f, cz, 0.08f, 0.14f, ps - 0.04f, WOOD_DARK.shade(1.08f), snowMask = 0.5f)
            b.addBoxFromBase(cx + (ps * 0.48f), 0.0f, cz, 0.08f, 0.14f, ps - 0.04f, WOOD_DARK.shade(1.08f), snowMask = 0.5f)

            // Raised 3D soil bed with rich furrow ridges
            b.addBoxFromBase(cx, 0.0f, cz, ps - 0.14f, 0.17f, ps - 0.14f, soilColor, snowMask = if (plot.species.isBlank()) 0.65f else 0.15f, gloss = bedGloss, matId = Farm3DMaterial.SOIL)
            for (f in -1..1) {
                val rz = cz + f * 0.44f
                b.addBoxFromBase(cx, 0.15f, rz, ps - 0.26f, 0.085f, 0.29f, soilColor.shade(1.10f), snowMask = 0.1f, gloss = bedGloss, matId = Farm3DMaterial.SOIL)
                if (isFertilized) {
                    val fleckColor = Rgba.fromHex(0x8C6239)
                    val altFleck = Rgba.fromHex(0xA67B48)
                    val fxBase = cx + f * 0.18f
                    b.addBoxFromBase(fxBase - 0.28f, 0.23f, rz + 0.04f, 0.06f, 0.025f, 0.05f, fleckColor, snowMask = 0f, matId = Farm3DMaterial.SOIL)
                    b.addBoxFromBase(fxBase + 0.24f, 0.23f, rz - 0.05f, 0.05f, 0.025f, 0.05f, altFleck, snowMask = 0f, matId = Farm3DMaterial.SOIL)
                }
            }

            // Render procedural 3D crop model only when no external GLB stage asset is active
            if (plot.species.isNotBlank()) {
                val stage = plot.stage.toInt().coerceIn(0, 3)
                if (!hasExternalCropModel(slot, plot.species, stage)) {
                    val sat = health?.state?.saturation ?: 1f
                    val wiltDeg = health?.state?.wiltDegrees ?: 0f
                    build3DCrop(
                        b = b,
                        cx = cx,
                        baseY = 0.23f,
                        cz = cz,
                        speciesId = plot.species,
                        stage = stage,
                        saturation = sat,
                        wiltDeg = wiltDeg,
                        sway = 0f,
                        bitten = plot.bitten
                    )
                }
            }
        }
    }

    /**
     * Renders bite-mark notches and chewed leaf/fruit crumbs on top of a bitten GLB crop bed
     * so eaten crops are immediately recognizable even when using external GLB models.
     */
    fun buildBittenCropOverlay(
        b: Farm3DMeshBuilder,
        cx: Float,
        baseY: Float,
        cz: Float,
        speciesId: String
    ) {
        val biteDark = Rgba.fromHex(0x3B2618)
        val chewedLeaf = Rgba.fromHex(0x7A7342)
        val crumbC = when (speciesId) {
            "pumpkin" -> Rgba.fromHex(0xC96F28)
            "tomato", "strawberry" -> Rgba.fromHex(0xA93E36)
            "corn", "sunflower", "wheat" -> Rgba.fromHex(0xC8A543)
            "watermelon" -> Rgba.fromHex(0x798D49)
            "lavender" -> Rgba.fromHex(0x7A669C)
            else -> Rgba.fromHex(0x9A8B56)
        }
        b.push()
        b.translate(cx, baseY, cz)
        b.setMaterial(Farm3DMaterial.FOLIAGE)
        // Chew mark wedge on front-right edge
        b.addBoxFromBase(0.18f, 0.04f, 0.22f, 0.19f, 0.13f, 0.14f, biteDark, snowMask = 0f)
        b.addEllipsoid(0.20f, 0.14f, 0.24f, 0.08f, 0.06f, 0.07f, biteDark.shade(0.85f), 4, 6, snowMask = 0f)
        // Scattered chewed crumbs and bent leaves around the bed
        listOf(
            Triple(0.32f, 0.03f, 0.34f),
            Triple(-0.26f, 0.025f, 0.30f),
            Triple(0.38f, 0.02f, -0.08f),
            Triple(-0.18f, 0.025f, -0.32f)
        ).forEachIndexed { idx, (ox, oy, oz) ->
            b.addBoxFromBase(ox, oy, oz, 0.07f + (idx % 2) * 0.03f, 0.035f, 0.06f, if (idx % 2 == 0) crumbC else chewedLeaf, snowMask = 0f)
        }
        b.push()
        b.translate(-0.24f, 0.03f, 0.22f)
        b.rotateY(35f)
        b.addLeafBlade(0.24f, 0.075f, 0.03f, chewedLeaf)
        b.pop()
        b.pop()
    }

    private fun addLeafRosette(b: Farm3DMeshBuilder, count: Int, len: Float, hw: Float, archY: Float, color: Rgba) {
        for (i in 0 until count) {
            b.push()
            b.rotateY(i * (360f / count) + (i % 2) * 14f)
            b.addLeafBlade(len, hw, archY, if (i % 2 == 0) color else color.shade(1.08f))
            b.pop()
        }
    }

    private fun build3DCrop(
        b: Farm3DMeshBuilder,
        cx: Float, baseY: Float, cz: Float,
        speciesId: String,
        stage: Int,
        saturation: Float,
        wiltDeg: Float,
        sway: Float,
        bitten: Boolean = false
    ) {
        val dry = Rgba.fromHex(0x7B6443)
        val effSat = if (bitten) (saturation * 0.60f).coerceIn(0.25f, 0.65f) else saturation
        fun tint(c: Rgba): Rgba = Rgba.lerp(dry, c, effSat)

        val leaf = tint(Rgba.fromHex(0x4F8D48))
        val growthScale = when (stage) {
            0 -> 0.42f
            1 -> 0.65f
            2 -> 0.88f
            else -> 1.12f
        } * (if (bitten) 0.68f else 1f)

        b.push()
        b.setMaterial(Farm3DMaterial.FOLIAGE)
        b.translate(cx, baseY, cz)
        b.rotateZ(wiltDeg * 0.6f + sway * 0.5f + if (bitten) 16f else 0f)
        b.scale(growthScale)

        if (stage == 0) {
            for (i in 0..2) {
                val ox = (i - 1) * 0.26f
                b.push()
                b.translate(ox, 0.02f, if (i == 1) 0.14f else -0.10f)
                addLeafRosette(b, 3, 0.18f, 0.065f, 0.06f, leaf.shade(1.1f))
                b.pop()
            }
        } else {
            when (speciesId) {
                "lavender" -> {
                    addLeafRosette(b, 6, 0.36f, 0.065f, 0.14f, leaf.shade(0.95f))
                    for (i in -1..1) {
                        val ox = i * 0.22f
                        b.addCylinder(ox, 0f, 0f, 0.04f, 0.025f, 0.65f, leaf, 6)
                        if (stage >= 2) b.addCone(ox, 0.45f, 0f, 0.12f, 0.36f, tint(Rgba.fromHex(0x9572C9)), 8)
                    }
                    b.addEllipsoid(0f, 0.18f, 0f, 0.28f, 0.15f, 0.24f, leaf, 5, 8)
                }
                "daisy" -> {
                    addLeafRosette(b, 6, 0.42f, 0.10f, 0.12f, leaf)
                    if (stage >= 2) {
                        val petals = tint(Rgba.fromHex(0xFAF8EE))
                        val center = tint(Rgba.fromHex(0xF1BE3E))
                        listOf(-0.2f to 0.1f, 0.22f to -0.1f, 0f to 0.2f).forEach { (ox, oz) ->
                            b.addCylinder(ox, 0f, oz, 0.03f, 0.03f, 0.42f, leaf, 6)
                            b.addEllipsoid(ox, 0.44f, oz, 0.15f, 0.05f, 0.15f, petals, 5, 8)
                            b.addEllipsoid(ox, 0.47f, oz, 0.07f, 0.05f, 0.07f, center, 5, 8)
                        }
                    }
                }
                "strawberry" -> {
                    addLeafRosette(b, 7, 0.48f, 0.13f, 0.16f, leaf.shade(0.95f))
                    b.addEllipsoid(0f, 0.20f, 0f, 0.32f, 0.18f, 0.30f, leaf.shade(0.88f), 5, 8)
                    if (stage >= 2) {
                        val berry = tint(Rgba.fromHex(0xDC4848))
                        listOf(-0.22f to 0.24f, 0.20f to 0.22f, 0.02f to -0.24f, 0.28f to -0.06f).forEach { (ox, oz) ->
                            b.addEllipsoid(ox, 0.22f, oz, 0.095f, 0.115f, 0.095f, berry, 5, 8, gloss = 0.55f)
                        }
                    }
                }
                "sunflower" -> {
                    addLeafRosette(b, 5, 0.38f, 0.11f, 0.11f, leaf.shade(0.9f))
                    b.addCylinder(0f, 0f, 0f, 0.06f, 0.045f, 0.95f, leaf.shade(0.9f), 6)
                    b.push(); b.translate(-0.04f, 0.42f, 0f); b.rotateY(-90f); b.addLeafBlade(0.42f, 0.13f, 0.08f, leaf); b.pop()
                    b.push(); b.translate(0.04f, 0.56f, 0f); b.rotateY(90f); b.addLeafBlade(0.42f, 0.13f, 0.08f, leaf); b.pop()
                    if (stage >= 2) {
                        b.addEllipsoid(0f, 1.02f, 0.06f, 0.30f, 0.30f, 0.08f, tint(Rgba.fromHex(0xF2BA2E)), 5, 10)
                        b.addEllipsoid(0f, 1.02f, 0.12f, 0.16f, 0.16f, 0.07f, tint(Rgba.fromHex(0x52341F)), 5, 8)
                    }
                }
                "cherry_blossom" -> {
                    b.addCylinder(0f, 0f, 0f, 0.08f, 0.05f, 0.55f, WOOD_WARM, 6)
                    b.addEllipsoid(0f, 0.68f, 0f, 0.40f, 0.30f, 0.38f, tint(Rgba.fromHex(0xEEB1C0)), 4, 7)
                }
                "bonsai" -> {
                    b.addCylinder(0f, 0f, 0f, 0.10f, 0.06f, 0.48f, WOOD_DARK.shade(1.2f), 6)
                    b.addEllipsoid(-0.20f, 0.54f, 0f, 0.24f, 0.14f, 0.22f, leaf.shade(0.82f), 3, 6)
                    b.addEllipsoid(0.22f, 0.64f, 0.08f, 0.22f, 0.14f, 0.22f, leaf.shade(0.95f), 3, 6)
                    b.addEllipsoid(0f, 0.78f, -0.04f, 0.25f, 0.15f, 0.24f, leaf, 3, 6)
                }
                "corn" -> {
                    addLeafRosette(b, 5, 0.44f, 0.09f, 0.18f, leaf.shade(0.95f))
                    val stalkH = when (stage) { 1 -> 0.55f; 2 -> 0.92f; else -> 1.24f }
                    listOf(-0.22f to -0.10f, 0.22f to 0.06f, 0.02f to 0.20f).forEach { (ox, oz) ->
                        b.addCylinder(ox, 0f, oz, 0.045f, 0.03f, stalkH, leaf.shade(0.92f), 6)
                        if (stage >= 2) {
                            b.addEllipsoid(ox + 0.07f, stalkH * 0.56f, oz + 0.05f, 0.075f, 0.16f, 0.075f, tint(Rgba.fromHex(0xF5C83E)), 5, 7)
                        }
                        if (stage >= 3) {
                            b.addCone(ox, stalkH, oz, 0.08f, 0.18f, tint(Rgba.fromHex(0xDFC88A)), 6)
                        }
                    }
                }
                "tomato" -> {
                    addLeafRosette(b, 5, 0.34f, 0.09f, 0.14f, leaf)
                    b.addCylinder(0f, 0f, 0f, 0.04f, 0.025f, 0.72f, leaf.shade(0.9f), 6)
                    if (stage >= 2) {
                        val fruitC = tint(Rgba.fromHex(0xDC3E32))
                        listOf(-0.16f to 0.38f, 0.16f to 0.52f).forEach { (ox, oy) ->
                            b.addEllipsoid(ox, oy, 0.06f, 0.08f, 0.08f, 0.08f, fruitC, 4, 6)
                        }
                    }
                }
                "pumpkin", "watermelon" -> {
                    addLeafRosette(b, 6, 0.44f, 0.12f, 0.10f, leaf.shade(0.9f))
                    val fruitC = if (speciesId == "pumpkin") tint(Rgba.fromHex(0xE07D2B)) else tint(Rgba.fromHex(0x3B7D3E))
                    if (stage >= 2) {
                        b.addEllipsoid(0f, 0.20f, 0f, 0.26f, 0.20f, 0.26f, fruitC, 5, 8)
                    }
                }
                "wheat", "rice" -> {
                    val stalkC = if (speciesId == "wheat" && stage >= 3) tint(Rgba.fromHex(0xE2BE56)) else leaf
                    for (ox in listOf(-0.22f, 0f, 0.22f)) {
                        b.addCylinder(ox, 0f, -0.08f, 0.025f, 0.018f, 0.62f, stalkC, 5)
                        b.addCylinder(ox + 0.06f, 0f, 0.12f, 0.025f, 0.018f, 0.58f, stalkC, 5)
                    }
                }
                "lettuce", "bush_berries" -> {
                    val foliageC = if (speciesId == "lettuce") tint(Rgba.fromHex(0x7EC262)) else leaf
                    b.addEllipsoid(0f, 0.20f, 0f, 0.34f, 0.22f, 0.34f, foliageC, 4, 7)
                    if (speciesId == "bush_berries" && stage >= 2) {
                        val berryC = tint(Rgba.fromHex(0x5B489E))
                        listOf(-0.18f to 0.18f, 0.18f to -0.16f, 0.04f to 0.24f).forEach { (ox, oz) ->
                            b.addEllipsoid(ox, 0.32f, oz, 0.06f, 0.06f, 0.06f, berryC, 3, 5)
                        }
                    }
                }
                else -> {
                    val c = if (speciesId == "succulent") tint(Rgba.fromHex(0x6FA798)) else leaf
                    b.addEllipsoid(0f, 0.20f, 0f, 0.34f, 0.22f, 0.34f, c, 4, 7)
                    b.addEllipsoid(0f, 0.34f, 0f, 0.20f, 0.16f, 0.20f, c.shade(1.12f), 3, 6)
                }
            }
        }
        if (stage == 3 && saturation > 0.35f) {
            val pulse = 0.04f * sin(PI.toFloat() * sway * 0.2f + cos(sway))
            b.addEllipsoid(0f, 1.18f + pulse, 0f, 0.09f, 0.09f, 0.09f, Rgba.fromHex(0xFFE066), 3, 5)
        }
        b.pop()
        if (bitten) {
            buildBittenCropOverlay(b, cx, baseY, cz, speciesId)
        }
    }

    /**
     * Open west side forest grove ("Büyük Batı Ormanı") without perimeter fencing,
     * with detailed rooted trees, cut stumps awaiting regrowth, and visible ground log piles.
     */
    fun buildForestGrove(
        b: Farm3DMeshBuilder,
        season: FarmSeason,
        forestCutData: Map<String, Long>,
        nowMs: Long,
        fallingTrees: Map<String, Float> = emptyMap(),
        @Suppress("UNUSED_PARAMETER") lodReduced: Boolean = false,
        hasExternalForestTree: (String) -> Boolean = { false },
        onPickMesh: ((Farm3DHitResult, FarmPickMesh) -> Unit)? = null
    ) {
        val minX = Farm3DWorld.FOREST_MIN_X
        val maxX = Farm3DWorld.FOREST_MAX_X
        val minZ = Farm3DWorld.FOREST_MIN_Z
        val maxZ = Farm3DWorld.FOREST_MAX_Z
        val cx = (minX + maxX) * 0.5f
        val cz = (minZ + maxZ) * 0.5f
        b.setMaterial(Farm3DMaterial.GRASS)
        val floorC = when (season) {
            FarmSeason.AUTUMN -> Rgba.fromHex(0x5F4E2E)
            FarmSeason.WINTER -> Rgba.fromHex(0x9BAAB0)
            else -> Rgba.fromHex(0x315429)
        }
        b.addBoxFromBase(cx, -0.02f, cz, maxX - minX + 2.4f, 0.05f, maxZ - minZ + 2.8f, floorC, snowMask = 0.9f)

        // Wild forest undergrowth boulders & mossy caps (GLB bushes & ferns render via activeForestGltfInstances)
        val rockC = Rgba.fromHex(0x787670)
        val mossC = Rgba.fromHex(0x476D39)
        for (i in 0 until 18) {
            if (i % 3 != 0) continue
            val rx = -25.4f + hashDet(i, 701) * 10.2f
            val rz = -11.4f + hashDet(i, 719) * 22.8f
            if (rz in -1.1f..1.1f) continue
            b.setMaterial(Farm3DMaterial.FLAGSTONE)
            val r = 0.28f + hashDet(i, 733) * 0.34f
            b.addStylizedCluster(rx, r * 0.32f, rz, r * 1.4f, r * 0.72f, r * 1.1f, rockC.shade(0.88f + (i % 2) * 0.14f), segments = 7, snowMask = 0.6f)
            b.addStylizedCluster(rx + r * 0.2f, r * 0.56f, rz - r * 0.1f, r * 0.75f, r * 0.22f, r * 0.65f, mossC, segments = 6, snowMask = 0.4f, matId = Farm3DMaterial.FOLIAGE)
        }
        // Decaying fallen forest nurse logs scattered organically
        listOf(
            Triple(-16.5f, -5.8f, 24f),
            Triple(-20.4f, 3.8f, -38f),
            Triple(-23.8f, -7.2f, 62f)
        ).forEach { (lx, lz, yaw) ->
            b.push()
            b.translate(lx, 0.14f, lz)
            b.rotateY(yaw)
            b.rotateX(90f)
            b.setMaterial(Farm3DMaterial.WOOD)
            b.addCylinder(0f, -0.8f, 0f, 0.18f, 0.15f, 1.65f, WOOD_DARK.shade(0.82f), 8, snowMask = 0.5f)
            b.pop()
            b.setMaterial(Farm3DMaterial.FOLIAGE)
            b.addStylizedCluster(lx + 0.1f, 0.24f, lz + 0.12f, 0.34f, 0.14f, 0.24f, mossC, 6, snowMask = 0.3f)
        }

        for (tree in Farm3DWorld.FOREST_TREES) {
            val regrowAt = forestCutData[tree.id] ?: 0L
            val fallProgress = fallingTrees[tree.id]
            val isFalling = fallProgress != null && fallProgress < 1f
            val isFallen = !isFalling && Farm3DWorld.isForestTreeFallen(regrowAt)
            val isRegrowing = !isFalling && !isFallen && regrowAt > nowMs
            val regrowthMs = com.example.viewmodel.FOREST_REGROWTH_MS.toFloat().coerceAtLeast(1f)
            val growth01 = if (isRegrowing) {
                (1f - ((regrowAt - nowMs).toFloat() / regrowthMs)).coerceIn(0f, 1f)
            } else 1f
            val isStumpOnly = isRegrowing && growth01 < 0.16f
            val livePos = Farm3DWorld.forestTreeLivePos(tree, forestCutData)
            val stumpPos = Farm3DWorld.forestTreeStumpPos(tree, forestCutData)
            val hasStump = isFalling || isFallen || isRegrowing
            val useExternalGlb = hasExternalForestTree(tree.id)
            val (barkColor, heartwoodColor, isBirchBark) = forestTreeBarkAndHeartwood(tree, season)

            fun drawStumpBase() {
                b.setMaterial(Farm3DMaterial.WOOD)
                for (r in 0 until 4) {
                    val a = r * (PI.toFloat() * 0.5f) + 0.3f
                    b.addRoundedBoxFromBase(cos(a) * 0.14f, 0f, sin(a) * 0.14f, 0.10f, 0.09f, 0.10f, barkColor.shade(0.90f), bevel = 0.025f, snowMask = 0.35f)
                }
                b.addCylinder(0f, 0f, 0f, 0.17f, 0.14f, 0.30f, barkColor.shade(1.04f), segments = 10, snowMask = 0.5f)
                if (isBirchBark) {
                    val bandC = Rgba.fromHex(0x3D3A34)
                    b.addBoxFromBase(0.11f, 0.11f, 0.05f, 0.09f, 0.028f, 0.06f, bandC, snowMask = 0f)
                    b.addBoxFromBase(-0.10f, 0.20f, -0.04f, 0.10f, 0.025f, 0.06f, bandC, snowMask = 0f)
                }
                b.addCylinder(0f, 0.295f, 0f, 0.135f, 0.135f, 0.024f, heartwoodColor, segments = 10, snowMask = 0.7f)
            }

            if (hasStump) {
                val stumpPickStart = b.vertexCount
                b.push()
                b.translate(stumpPos.x, 0f, stumpPos.z)
                b.rotateY(tree.yawDeg)
                b.scale(tree.scale)
                drawStumpBase()
                b.pop()
                if (onPickMesh != null) {
                    val hitTree = tree.copy(wx = stumpPos.x, wz = stumpPos.z)
                    b.pickMesh(stumpPickStart)?.let { onPickMesh(Farm3DHitResult.ForestTreeHit(hitTree), it) }
                }
            }

            if (!isFalling && !isStumpOnly && !useExternalGlb) {
                // Grounded stump loading stand-in only before external GLB finishes loading
                val treePickStart = b.vertexCount
                b.push()
                b.translate(livePos.x, 0f, livePos.z)
                b.rotateY(tree.yawDeg + if (isRegrowing) 38f else 0f)
                b.scale(tree.scale)
                drawStumpBase()
                b.pop()
                if (onPickMesh != null) {
                    val hitTree = tree.copy(wx = livePos.x, wz = livePos.z)
                    b.pickMesh(treePickStart)?.let { onPickMesh(Farm3DHitResult.ForestTreeHit(hitTree), it) }
                }
            }

            val pileCount = (forestCutData["${com.example.data.model.FOREST_LOG_KEY_PREFIX}${tree.id}"] ?: 0L).toInt().coerceIn(0, 8)
            if (pileCount > 0) {
                val pilePickStart = b.vertexCount
                val pPos = Farm3DWorld.forestLogPileWorldPos(tree, forestCutData)
                b.push()
                b.translate(pPos.x, 0.02f, pPos.z)
                b.rotateY(22f)
                b.setMaterial(Farm3DMaterial.WOOD)
                for (i in 0 until pileCount) {
                    val row = i / 2
                    val col = i % 2
                    val ox = (col - 0.5f) * 0.24f + (if (row > 0) 0.04f else 0f)
                    val oy = 0.11f + row * 0.19f
                    b.push()
                    b.translate(ox, oy, -0.44f)
                    b.rotateX(90f)
                    b.addCylinder(0f, 0f, 0f, 0.105f, 0.098f, 0.88f, barkColor.shade(0.95f + (i % 2) * 0.08f), 8, snowMask = 0.35f)
                    b.addCylinder(0f, 0.865f, 0f, 0.088f, 0.088f, 0.024f, heartwoodColor.shade(1.06f), 8)
                    b.pop()
                }
                b.pop()
                if (onPickMesh != null) b.pickMesh(pilePickStart)?.let { onPickMesh(Farm3DHitResult.ForestLogPileHit(tree, pileCount), it) }
            }
        }
    }

    /** Returns `(barkColor, heartwoodColor, isBirch)` matching the cut forest tree's visual species. */
    fun forestTreeBarkAndHeartwood(
        tree: com.example.data.model.ForestTreeDef,
        season: FarmSeason
    ): Triple<Rgba, Rgba, Boolean> {
        return if (tree.species == "pine") {
            val pv = PineVarietyCatalog.forestPineVisual(tree, season)
            val bark = Rgba.lerp(Rgba.fromHex(0x6D4830), pv.barkTint, 0.55f)
            Triple(bark, Rgba.fromHex(0xD8B07B), false)
        } else {
            val ov = NatureVarietyCatalog.forestOakVisual(tree, season)
            when (ov.modelId) {
                "birch_tree" -> Triple(Rgba.fromHex(0xDEDAD0), Rgba.fromHex(0xDFC59A), true)
                "maple_tree" -> Triple(Rgba.fromHex(0x6C5B4D), Rgba.fromHex(0xCCA473), false)
                "twisted_tree_3" -> Triple(Rgba.fromHex(0x523E2E), Rgba.fromHex(0xB88E5F), false)
                "common_tree_3" -> Triple(Rgba.fromHex(0x684E37), Rgba.fromHex(0xCDA36D), false)
                else -> Triple(Rgba.lerp(Rgba.fromHex(0x5C432D), ov.barkTint, 0.45f), Rgba.fromHex(0xC9A06B), false)
            }
        }
    }

    /**
     * Renders user-extended exterior/interior walls (plain, door opening, or window with openingOffset),
     * automatic flood-filled düz beton floor slabs inside enclosed 4-sided areas,
     * and custom floor tile overrides.
     */
    fun buildCustomWallsAndFloors(
        b: Farm3DMeshBuilder,
        customWalls: List<com.example.data.model.HouseWallSegment>,
        floorOverrides: List<com.example.data.model.HouseFloorOverride>,
        roofMode: String,
        isNight: Boolean,
        hox: Float = Farm3DWorld.activeHouseOffsetX,
        hoz: Float = Farm3DWorld.activeHouseOffsetZ,
        box: Float = Farm3DWorld.activeBarnOffsetX,
        boz: Float = Farm3DWorld.activeBarnOffsetZ,
        selectedWallIds: Set<String> = emptySet(),
        cameraYaw: Float = 0f,
        wallColors: Map<String, String> = emptyMap(),
        focusWallId: String? = null,
        wallStyles: Map<String, String> = emptyMap(),
        floorFilter: Int = 1,
        stairCutoutCells: Set<Pair<Int, Int>> = emptySet(),
        ladderCutoutRects: List<Farm3DWorld.StairOpeningRect> = emptyList(),
        onFloorSlabPickMesh: ((FarmPickMesh) -> Unit)? = null,
        season: FarmSeason = FarmSeason.SPRING,
        openGateIds: Set<String> = emptySet(),
        renderDynamicGates: Boolean = false
    ) {
        val fy = Farm3DWorld.HOUSE_FLOOR_Y
        val showDoors = isDoorVisibleInRoofMode(roofMode)
        val wallH = when (roofMode) {
            "full_cutaway" -> 0.18f
            "open" -> 0.55f
            else -> Farm3DWorld.WALL_HEIGHT
        }
        val winColor = if (isNight) WINDOW_NIGHT else WINDOW_DAY

        fun snapCellOuterEdgesToWalls(
            gx: Int,
            gz: Int,
            activeCells: Set<Pair<Int, Int>>,
            walls: List<com.example.data.model.HouseWallSegment>,
            initTx0: Float,
            initTx1: Float,
            initTz0: Float,
            initTz1: Float
        ): FloatArray {
            var tx0 = initTx0
            var tx1 = initTx1
            var tz0 = initTz0
            var tz1 = initTz1
            val hasWest = ((gx - 1) to gz) in activeCells
            val hasEast = ((gx + 1) to gz) in activeCells
            val hasNorth = (gx to (gz - 1)) in activeCells
            val hasSouth = (gx to (gz + 1)) in activeCells
            for (w in walls) {
                val isHoriz = kotlin.math.abs(w.x1 - w.x0) >= kotlin.math.abs(w.z1 - w.z0)
                if (isHoriz) {
                    val wMinX = minOf(w.x0, w.x1)
                    val wMaxX = maxOf(w.x0, w.x1)
                    if (minOf(tx1, wMaxX) - maxOf(tx0, wMinX) < 0.15f) continue
                    val wz = (w.z0 + w.z1) * 0.5f
                    if (!hasNorth && kotlin.math.abs(wz - tz0) <= 0.48f && wz < tz1 - 0.15f) tz0 = wz
                    else if (!hasSouth && kotlin.math.abs(wz - tz1) <= 0.48f && wz > tz0 + 0.15f) tz1 = wz
                } else {
                    val wMinZ = minOf(w.z0, w.z1)
                    val wMaxZ = maxOf(w.z0, w.z1)
                    if (minOf(tz1, wMaxZ) - maxOf(tz0, wMinZ) < 0.15f) continue
                    val wx = (w.x0 + w.x1) * 0.5f
                    if (!hasWest && kotlin.math.abs(wx - tx0) <= 0.48f && wx < tx1 - 0.15f) tx0 = wx
                    else if (!hasEast && kotlin.math.abs(wx - tx1) <= 0.48f && wx > tx0 + 0.15f) tx1 = wx
                }
            }
            return floatArrayOf(tx0, tx1, tz0, tz1)
        }

        val hx0 = Farm3DWorld.HOUSE_MIN_X + hox
        val hx1 = Farm3DWorld.HOUSE_MAX_X + hox
        val hz0 = Farm3DWorld.HOUSE_MIN_Z + hoz
        val hz1 = Farm3DWorld.HOUSE_MAX_Z + hoz

        if (floorFilter <= 1) {
            val f1Overrides = floorOverrides.filter { it.floor <= 1 }
            val f1WallsForFlood = customWalls.filter { it.floor <= 1 }
            val enclosed = Farm3DWorld.computeEnclosedConcreteCells(f1WallsForFlood, hox, hoz, box, boz)
            val enclosedSet = HashSet<Pair<Int, Int>>(enclosed.size)
            for ((ex, ez) in enclosed) {
                enclosedSet.add(kotlin.math.floor(ex).toInt() to kotlin.math.floor(ez).toInt())
            }
            val overrideMap = f1Overrides.associateBy { it.key() }
            val drawnKeys = HashSet<String>(enclosed.size + f1Overrides.size)
            for ((ex, ez) in enclosed) {
                val gx = kotlin.math.floor(ex).toInt()
                val gz = kotlin.math.floor(ez).toInt()
                val key = "${gx}_${gz}"
                drawnKeys.add(key)
                val ov = overrideMap[key]
                if (ov?.styleId == com.example.data.model.REMOVED_FLOOR_STYLE) continue
                val clipped = snapCellOuterEdgesToWalls(
                    gx, gz, enclosedSet, f1WallsForFlood,
                    gx.toFloat(), gx + 1f, gz.toFloat(), gz + 1f
                )
                var tx0 = clipped[0]
                var tx1 = clipped[1]
                var tz0 = clipped[2]
                var tz1 = clipped[3]
                // Bridge any < 0.5m wing seam up to the main house footprint edges cleanly
                if ((gx - 1 to gz) !in enclosedSet && Farm3DWorld.isInsideHouse(gx - 0.5f, gz + 0.5f, hox, hoz) && kotlin.math.abs(tx0 - hx1) <= 0.48f) tx0 = hx1
                if ((gx + 1 to gz) !in enclosedSet && Farm3DWorld.isInsideHouse(gx + 1.5f, gz + 0.5f, hox, hoz) && kotlin.math.abs(tx1 - hx0) <= 0.48f) tx1 = hx0
                if ((gx to gz - 1) !in enclosedSet && Farm3DWorld.isInsideHouse(gx + 0.5f, gz - 0.5f, hox, hoz) && kotlin.math.abs(tz0 - hz1) <= 0.48f) tz0 = hz1
                if ((gx to gz + 1) !in enclosedSet && Farm3DWorld.isInsideHouse(gx + 0.5f, gz + 1.5f, hox, hoz) && kotlin.math.abs(tz1 - hz0) <= 0.48f) tz1 = hz0
                if (tx1 <= tx0 + 0.02f || tz1 <= tz0 + 0.02f) continue
                val wx = (tx0 + tx1) * 0.5f
                val wz = (tz0 + tz1) * 0.5f
                val tw = (tx1 - tx0) + 0.015f
                val td = (tz1 - tz0) + 0.015f
                val style = FarmLifeCatalog.floorStyleById(ov?.styleId ?: "concrete")
                val c1 = Rgba.fromCompose(if ((gx + gz) % 2 == 0) style.baseColor else style.altColor)
                val mat = floorMaterialForStyle(style.id)
                if (style.id == "concrete") {
                    b.addBoxFromBase(wx, 0f, wz, tw, fy, td, c1, snowMask = 0f, matId = mat)
                } else {
                    b.addBoxFromBase(wx, 0f, wz, tw, fy, td, STONE_BASE, snowMask = 0f, matId = Farm3DMaterial.STONE)
                    b.addBoxFromBase(wx, fy - 0.02f, wz, tw, 0.04f, td, c1, snowMask = 0f, matId = mat)
                }
            }

            for (ov in f1Overrides) {
                if (ov.key() in drawnKeys || ov.styleId == com.example.data.model.REMOVED_FLOOR_STYLE ||
                    Farm3DWorld.defaultFloorStyle(ov.gx, ov.gz, hox, hoz, emptyMap()) != null) continue
                val wx = ov.gx + 0.5f
                val wz = ov.gz + 0.5f
                val style = FarmLifeCatalog.floorStyleById(ov.styleId)
                val mat = floorMaterialForStyle(style.id)
                val inHouse = Farm3DWorld.isInsideHouse(wx, wz, hox, hoz)
                val isNature = isFlushNatureSurface(style.id)
                val tileColor = Rgba.fromCompose(
                    if (isNature) {
                        val blend = hashDet(ov.gx * 73856093 xor ov.gz * 19349663, 17)
                        if (blend < 0.5f) style.baseColor else style.altColor
                    } else {
                        if ((ov.gx + ov.gz) % 2 == 0) style.baseColor else style.altColor
                    }
                )
                val snow = if (!inHouse && isNature) 0.65f else if (!inHouse) 0.15f else 0f
                if (inHouse) {
                    b.addBoxFromBase(wx, fy + 0.004f - 0.04f, wz, 1.0f, 0.04f, 1.0f, tileColor, snowMask = 0f, matId = mat)
                } else if (isNature) {
                    b.addBox(wx, 0.013f, wz, 1.01f, 0.026f, 1.01f, tileColor, snowMask = snow, shadeSides = false, matId = mat)
                } else {
                    b.addBoxFromBase(wx, 0.02f, wz, 1.0f, 0.04f, 1.0f, tileColor, snowMask = snow, matId = mat)
                }
            }
        } else {
            // 2nd floor structural slab with stairwell cutouts so stairs/ladders open cleanly upward.
            val slabT = Farm3DWorld.FLOOR_2_SLAB_THICKNESS
            val f2Overrides = floorOverrides.filter { it.floor == floorFilter }
            val houseF2Cells = Farm3DWorld.houseElevatedFloor2Cells(f2Overrides, hox, hoz)
            val f2BoundaryWalls = customWalls.filter {
                it.floor == floorFilter || (floorFilter == 2 && it.floor <= 1 && it.isExterior && !it.id.startsWith("hw_"))
            }
            val activeF2All = HashSet<Pair<Int, Int>>(f2Overrides.size)
            val cellMap = HashSet<Pair<Int, Int>>(f2Overrides.size)
            for (ov in f2Overrides) {
                if (ov.styleId != com.example.data.model.REMOVED_FLOOR_STYLE) {
                    activeF2All.add(ov.gx to ov.gz)
                    if ((ov.gx to ov.gz) !in stairCutoutCells) {
                        cellMap.add(ov.gx to ov.gz)
                    }
                }
            }
            val f2SlabStart = b.vertexCount
            for (ov in f2Overrides) {
                if (ov.styleId == com.example.data.model.REMOVED_FLOOR_STYLE) continue
                if ((ov.gx to ov.gz) in stairCutoutCells) continue
                val isHouseElev = (ov.gx to ov.gz) in houseF2Cells
                var tx0 = ov.gx.toFloat()
                var tx1 = ov.gx + 1f
                var tz0 = ov.gz.toFloat()
                var tz1 = ov.gz + 1f
                if (isHouseElev) {
                    if (tx0 < hx0 && tx1 > hx0 && ((ov.gx - 1) to ov.gz) !in activeF2All) tx0 = hx0
                    if (tx0 < hx1 && tx1 > hx1 && ((ov.gx + 1) to ov.gz) !in activeF2All) tx1 = hx1
                    if (tz0 < hz0 && tz1 > hz0 && (ov.gx to (ov.gz - 1)) !in activeF2All) tz0 = hz0
                    if (tz0 < hz1 && tz1 > hz1 && (ov.gx to (ov.gz + 1)) !in activeF2All) tz1 = hz1
                }
                val clippedF2 = snapCellOuterEdgesToWalls(ov.gx, ov.gz, activeF2All, f2BoundaryWalls, tx0, tx1, tz0, tz1)
                tx0 = clippedF2[0]
                tx1 = clippedF2[1]
                tz0 = clippedF2[2]
                tz1 = clippedF2[3]
                if (tx1 <= tx0 + 0.02f || tz1 <= tz0 + 0.02f) continue
                val topY = Farm3DWorld.floorBaseY(floorFilter, isHouseElev, (tx0 + tx1) * 0.5f, (tz0 + tz1) * 0.5f)
                val slabBaseY = topY - slabT
                val style = FarmLifeCatalog.floorStyleById(ov.styleId)
                val mat = floorMaterialForStyle(style.id)
                val topColor = Rgba.fromCompose(if ((ov.gx + ov.gz) % 2 == 0) style.baseColor else style.altColor)
                val cellHoles = if (ladderCutoutRects.isEmpty()) emptyList() else {
                    ladderCutoutRects.filter { h ->
                        h.maxX > tx0 + 0.001f && h.minX < tx1 - 0.001f &&
                            h.maxZ > tz0 + 0.001f && h.minZ < tz1 - 0.001f
                    }
                }
                if (cellHoles.isEmpty()) {
                    val wx = (tx0 + tx1) * 0.5f
                    val wz = (tz0 + tz1) * 0.5f
                    val tw = (tx1 - tx0) + 0.01f
                    val td = (tz1 - tz0) + 0.01f
                    // Structural underside beam slab
                    b.addBoxFromBase(wx, slabBaseY, wz, tw, slabT - 0.04f, td, WOOD_DARK.shade(1.08f), snowMask = 0f, matId = Farm3DMaterial.WOOD)
                    // Finished walkable top surface flush at topY
                    b.addBoxFromBase(wx, topY - 0.04f, wz, tw, 0.04f, td, topColor, snowMask = 0f, matId = mat)
                } else {
                    val pieces = Farm3DWorld.subtractRectsFromCell(tx0, tx1, tz0, tz1, cellHoles)
                    for (p in pieces) {
                        val px0 = p[0]; val px1 = p[1]; val pz0 = p[2]; val pz1 = p[3]
                        val pwx = (px0 + px1) * 0.5f
                        val pwz = (pz0 + pz1) * 0.5f
                        val ptw = (px1 - px0) + 0.004f
                        val ptd = (pz1 - pz0) + 0.004f
                        b.addBoxFromBase(pwx, slabBaseY, pwz, ptw, slabT - 0.04f, ptd, WOOD_DARK.shade(1.08f), snowMask = 0f, matId = Farm3DMaterial.WOOD)
                        b.addBoxFromBase(pwx, topY - 0.04f, pwz, ptw, 0.04f, ptd, topColor, snowMask = 0f, matId = mat)
                    }
                    // Trim strictly along the clipped ladder hatch edges inside this cell
                    for (h in cellHoles) {
                        val ix0 = maxOf(tx0, h.minX); val ix1 = minOf(tx1, h.maxX)
                        val iz0 = maxOf(tz0, h.minZ); val iz1 = minOf(tz1, h.maxZ)
                        val ihw = ix1 - ix0; val ihd = iz1 - iz0
                        val icx = (ix0 + ix1) * 0.5f; val icz = (iz0 + iz1) * 0.5f
                        if (h.minX > tx0 + 0.02f && ihd > 0.02f) {
                            b.addBoxFromBase(h.minX - 0.025f, slabBaseY - 0.01f, icz, 0.05f, slabT + 0.02f, ihd + 0.05f, WOOD_WARM, snowMask = 0f, matId = Farm3DMaterial.WOOD)
                        }
                        if (h.maxX < tx1 - 0.02f && ihd > 0.02f) {
                            b.addBoxFromBase(h.maxX + 0.025f, slabBaseY - 0.01f, icz, 0.05f, slabT + 0.02f, ihd + 0.05f, WOOD_WARM, snowMask = 0f, matId = Farm3DMaterial.WOOD)
                        }
                        if (h.minZ > tz0 + 0.02f && ihw > 0.02f) {
                            b.addBoxFromBase(icx, slabBaseY - 0.01f, h.minZ - 0.025f, ihw + 0.05f, slabT + 0.02f, 0.05f, WOOD_WARM, snowMask = 0f, matId = Farm3DMaterial.WOOD)
                        }
                        if (h.maxZ < tz1 - 0.02f && ihw > 0.02f) {
                            b.addBoxFromBase(icx, slabBaseY - 0.01f, h.maxZ + 0.025f, ihw + 0.05f, slabT + 0.02f, 0.05f, WOOD_WARM, snowMask = 0f, matId = Farm3DMaterial.WOOD)
                        }
                    }
                }
                val wx = (tx0 + tx1) * 0.5f
                val wz = (tz0 + tz1) * 0.5f
                val tw = (tx1 - tx0) + 0.01f
                val td = (tz1 - tz0) + 0.01f
                // Perimeter edge trim along open edges (including stairwell openings!)
                if (((ov.gx - 1) to ov.gz) !in cellMap) {
                    b.addBoxFromBase(tx0 + 0.03f, slabBaseY - 0.01f, wz, 0.06f, slabT + 0.02f, td + 0.01f, WOOD_WARM, snowMask = 0f, matId = Farm3DMaterial.WOOD)
                }
                if (((ov.gx + 1) to ov.gz) !in cellMap) {
                    b.addBoxFromBase(tx1 - 0.03f, slabBaseY - 0.01f, wz, 0.06f, slabT + 0.02f, td + 0.01f, WOOD_WARM, snowMask = 0f, matId = Farm3DMaterial.WOOD)
                }
                if ((ov.gx to (ov.gz - 1)) !in cellMap) {
                    b.addBoxFromBase(wx, slabBaseY - 0.01f, tz0 + 0.03f, tw + 0.01f, slabT + 0.02f, 0.06f, WOOD_WARM, snowMask = 0f, matId = Farm3DMaterial.WOOD)
                }
                if ((ov.gx to (ov.gz + 1)) !in cellMap) {
                    b.addBoxFromBase(wx, slabBaseY - 0.01f, tz1 - 0.03f, tw + 0.01f, slabT + 0.02f, 0.06f, WOOD_WARM, snowMask = 0f, matId = Farm3DMaterial.WOOD)
                }
            }
            if (onFloorSlabPickMesh != null) {
                b.pickMesh(f2SlabStart)?.let(onFloorSlabPickMesh)
            }
        }

        val activeWalls = customWalls.filter {
            if (floorFilter <= 1) it.floor <= 1 else it.floor == floorFilter
        }
        val structuralWalls = activeWalls.filterNot { it.isOutdoorBarrier }
        val houseConnectedF1Ids = if (floorFilter <= 1) {
            Farm3DWorld.houseConnectedFloor1WallIds(structuralWalls, hox, hoz)
        } else emptySet()
        val sectionHeights = Farm3DWorld.customCutawayHeights(activeWalls, roofMode, cameraYaw)
        val topologyFloor = if (floorFilter <= 1) 1 else floorFilter
        val wallTopology = FarmWallTopology.classifyFloor(
            walls = activeWalls,
            floor = topologyFloor,
            includeBaseHouseSeed = topologyFloor == 1 && activeWalls.none { it.id.startsWith("hw_") },
            hox = hox,
            hoz = hoz
        ).classifications
        val outdoorWalls = activeWalls.filter { it.isOutdoorBarrier }
        if (outdoorWalls.isNotEmpty()) {
            buildInterlockingOutdoorBarriers(
                b = b,
                outdoorWalls = outdoorWalls,
                selectedWallIds = selectedWallIds,
                hox = hox,
                hoz = hoz,
                season = season,
                openGateIds = openGateIds,
                renderDynamicGates = renderDynamicGates
            )
        }
        for (w in structuralWalls) {
            val isHoriz = kotlin.math.abs(w.x1 - w.x0) >= kotlin.math.abs(w.z1 - w.z0)
            val len = kotlin.math.hypot(w.x1 - w.x0, w.z1 - w.z0)
            if (len < 0.35f) continue
            val isBaseHouse = w.id.startsWith("hw_")
            val isInteriorMid = w.id.startsWith("hw_mid_")
            val isSel = w.id in selectedWallIds
            val cx = (w.x0 + w.x1) * 0.5f
            val cz = (w.z0 + w.z1) * 0.5f
            val isHouseWingWall = w.floor <= 1 && w.id in houseConnectedF1Ids
            val baseY = if (w.floor >= 2) {
                Farm3DWorld.floorBaseY(w.floor, isBaseHouse || Farm3DWorld.isPointOnHouseFloor2(cx, cz, hox, hoz), cx, cz)
            } else if (isBaseHouse || isHouseWingWall) fy else 0f
            val thickness = if (isInteriorMid) 0.22f else Farm3DWorld.WALL_THICKNESS
            if (isHouseWingWall) {
                val pSx = if (isHoriz) len + thickness + 0.14f else thickness + 0.14f
                val pSz = if (isHoriz) thickness + 0.14f else len + thickness + 0.14f
                b.addBoxFromBase(cx, 0f, cz, pSx, fy, pSz, STONE_BASE, snowMask = 0.15f, matId = Farm3DMaterial.STONE)
            }
            val wallTargetH = w.height.coerceIn(1.2f, 4.6f)
            val effectiveH = if (focusWallId != null) {
                if (w.id == focusWallId) wallTargetH else 0.18f
            } else {
                sectionHeights[w.id] ?: run {
                    val baseCut = Farm3DWorld.cutawayWallHeight(w.id, roofMode, cameraYaw)
                    if (baseCut >= Farm3DWorld.WALL_HEIGHT - 0.05f) wallTargetH else baseCut
                }
            }
            val wallRoomId = Farm3DWorld.defaultRoomIdForHouseWall(w.id)
            val perWallStyle = wallStyles[w.id]
            val isWoodPanel = perWallStyle == com.example.data.model.WALL_FINISH_WOOD_PANEL ||
                wallColors[w.id] == com.example.data.model.WALL_FINISH_WOOD_PANEL
            val resolvedColorId = wallColors[w.id] ?: if (wallRoomId != null) {
                wallColors[wallRoomId] ?: FarmLifeCatalog.defaultRoomWalls[wallRoomId] ?: w.colorId
            } else w.colorId
            val wallC = if (isWoodPanel) Rgba.fromHex(0xB5895A) else Rgba.fromCompose(FarmLifeCatalog.wallColorById(resolvedColorId))
            val hasWainscot = isBaseHouse && !isInteriorMid && !w.id.contains("bath") && !isWoodPanel
            val hasTileWainscot = isBaseHouse && w.id.contains("bath") && !isWoodPanel

            val reversed = if (isHoriz) w.x0 > w.x1 else w.z0 > w.z1
            val allOpenings = w.effectiveOpenings.map { if (reversed) it.copy(offset=1f-it.offset) else it }
            val doorOpenings = allOpenings.filter { it.kind == "door" }.sortedBy { it.offset }
            val windowOpenings = allOpenings.filter { it.kind == "window" }.sortedBy { it.offset }

            val wallTint = if (isSel) Rgba.lerp(wallC, GOLD, 0.35f) else wallC.shade(0.98f)
            val upperMatId = when {
                isWoodPanel -> Farm3DMaterial.WOOD
                hasWainscot -> Farm3DMaterial.WALLPAPER
                else -> Farm3DMaterial.PLASTER
            }

            if (doorOpenings.isNotEmpty() && len < 1.95f) {
                if (showDoors) {
                    val dFrameOv = if (!isSel) {
                        Farm3DMaterialOverrides.doorFrameOverride(
                            com.example.data.model.ModelCustomSpec.decode(doorOpenings.firstOrNull()?.customSpec)
                        )
                    } else null
                    val jambColor = if (isSel) GOLD else (dFrameOv?.color ?: CREAM.shade(0.96f))
                    val jambMat = if (isSel) Farm3DMaterial.PAINTED_WOOD else (dFrameOv?.matId ?: Farm3DMaterial.PAINTED_WOOD)
                    val jambGloss = dFrameOv?.gloss ?: 0f
                    val headerColor = if (isSel) GOLD else (dFrameOv?.color ?: WOOD_DARK)
                    val headerMat = if (isSel) Farm3DMaterial.WOOD else (dFrameOv?.matId ?: Farm3DMaterial.WOOD)
                    val jambH = if (effectiveH >= 2.1f) (effectiveH - 0.16f).coerceAtMost(2.09f) else 2.09f
                    b.addRoundedBoxFromBase(cx, baseY + 0.01f, cz, if (isHoriz) len else thickness + 0.10f, 0.17f, if (isHoriz) thickness + 0.10f else len, if (isSel) GOLD else WOOD_WARM, bevel = 0.02f, snowMask = 0f, matId = Farm3DMaterial.WOOD)
                    val dx = if (isHoriz) len * 0.45f else 0f
                    val dz = if (isHoriz) 0f else len * 0.45f
                    for (side in listOf(-1f, 1f)) {
                        b.addRoundedBoxFromBase(cx + side * dx, baseY + 0.16f, cz + side * dz, 0.15f, jambH, thickness + 0.08f, jambColor, bevel = 0.02f, snowMask = 0f, gloss = jambGloss, matId = jambMat)
                    }
                    if (effectiveH >= 2.1f) {
                        val headerBase = baseY + 2.25f
                        b.addBoxFromBase(cx, headerBase - 0.09f, cz, if (isHoriz) len + 0.08f else thickness + 0.10f, 0.09f, if (isHoriz) thickness + 0.10f else len + 0.08f, headerColor, snowMask = 0f, gloss = jambGloss, matId = headerMat)
                        val lintelH = (effectiveH - 2.25f).coerceAtLeast(0f)
                        if (lintelH > 0.02f) {
                            b.addBoxFromBase(cx, headerBase, cz, if (isHoriz) len + thickness else thickness, lintelH, if (isHoriz) thickness else len + thickness, wallTint, snowMask = 0f, matId = upperMatId)
                        }
                        b.addBoxFromBase(cx, baseY + effectiveH - 0.16f, cz, if (isHoriz) len + 0.05f else thickness + 0.05f, 0.13f, if (isHoriz) thickness + 0.05f else len + 0.05f, EXTERIOR_PLASTER.shade(0.90f), snowMask = 0f, matId = Farm3DMaterial.WOOD)
                        if (isSel) {
                            b.addBoxFromBase(cx, baseY + effectiveH, cz, if (isHoriz) len + 0.06f else thickness + 0.06f, 0.10f, if (isHoriz) thickness + 0.06f else len + 0.06f, GOLD, snowMask = 0f, matId = Farm3DMaterial.PLAIN)
                        } else if (roofMode != "closed") {
                            b.addBoxFromBase(cx, baseY + effectiveH, cz, if (isHoriz) len + 0.03f else thickness + 0.03f, 0.07f, if (isHoriz) thickness + 0.03f else len + 0.03f, WOOD_WARM.shade(0.95f), snowMask = 0f, matId = Farm3DMaterial.WOOD)
                        }
                        if (w.id == "hw_south_door") {
                            b.addBoxFromBase(cx, baseY + 2.55f, cz + 0.85f, 3.6f, 0.14f, 1.5f, ROOF_TERRA.shade(0.95f), snowMask = 1.0f)
                            b.addBoxFromBase(cx - 1.55f, 0.16f, cz + 1.38f, 0.14f, 2.65f, 0.14f, WOOD_DARK, snowMask = 0f)
                            b.addBoxFromBase(cx + 1.55f, 0.16f, cz + 1.38f, 0.14f, 2.65f, 0.14f, WOOD_DARK, snowMask = 0f)
                        }
                    }
                }
            } else if (doorOpenings.isNotEmpty() && len >= com.example.data.model.WallOpeningGeometry.SHORT_DOOR_WALL_THRESHOLD_M) {
                val curtainC = if (w.id.contains("living") || w.id.contains("west_bed") || w.id.contains("north_bath")) CURTAIN_SAGE else CURTAIN_CREAM
                data class WinSpanInfo(
                    val alongWorld: Float,
                    val sill: Float,
                    val width: Float,
                    val height: Float,
                    val spec: com.example.data.model.WindowSpec,
                    val customSpec: String
                )
                val loAxis = if (isHoriz) kotlin.math.min(w.x0, w.x1) else kotlin.math.min(w.z0, w.z1)
                val hiAxis = if (isHoriz) kotlin.math.max(w.x0, w.x1) else kotlin.math.max(w.z0, w.z1)
                val totalAxis = (hiAxis - loAxis).coerceAtLeast(0.01f)
                val winInfos = windowOpenings.map { op ->
                    val wd = com.example.data.model.ModelCustomizationCatalog.resolvedOpeningDimensions(op, wallLength = len, maxWallHeight = effectiveH)
                    val rawOff = com.example.data.model.WallOpeningGeometry.clampRawOffset(op.offset)
                    val wSpec = com.example.data.model.ModelCustomSpec.decode(op.customSpec).windowSpec
                    WinSpanInfo(loAxis + totalAxis * rawOff, op.sillHeight, wd.width, wd.height, wSpec, op.customSpec)
                }
                if (isHoriz) {
                    val xMin = loAxis
                    val xMax = hiAxis
                    var cursor = xMin
                    for (dOp in doorOpenings) {
                        val dDims = com.example.data.model.ModelCustomizationCatalog.resolvedOpeningDimensions(dOp, wallLength = totalAxis, maxWallHeight = effectiveH)
                        val doorHalf = (dDims.width * 0.5f).coerceAtLeast(0.225f)
                        val doorH = dDims.height.coerceIn(1.50f, (effectiveH - com.example.data.model.WallOpeningGeometry.CEILING_CLEARANCE).coerceAtLeast(1.50f))
                        val doorCx = com.example.data.model.WallOpeningGeometry.clampedCenterAlong(xMin, xMax, dOp.offset, doorHalf)
                        val g0 = (doorCx - doorHalf).coerceAtLeast(cursor)
                        val g1 = (doorCx + doorHalf).coerceAtMost(xMax)
                        if (g0 - cursor > 0.12f) {
                            val spanWins = winInfos.filter { it.alongWorld in (cursor + 0.25f)..(g0 - 0.25f) }
                            buildThickWall(b, cursor, cz, g0, cz, effectiveH, thickness, wallC, EXTERIOR_PLASTER, baseY, spanWins.isNotEmpty() && showDoors, winColor, curtainColor = curtainC, addCap = roofMode != "closed", hasWainscot = hasWainscot, hasTileWainscot = hasTileWainscot, isSelected = isSel,
                                windowOffsets = if (showDoors) spanWins.map { (it.alongWorld - cursor) / (g0 - cursor) } else emptyList(),
                                windowSills = spanWins.map { it.sill },
                                windowWidths = spanWins.map { it.width },
                                windowHeights = spanWins.map { it.height },
                                windowSpecs = spanWins.map { it.spec },
                                windowCustomSpecs = spanWins.map { it.customSpec },
                                isExteriorWall = FarmWallTopology.isOpeningExterior(w, spanWins.firstOrNull()?.alongWorld?.let { (it - loAxis) / totalAxis } ?: 0.5f, wallTopology[w.id]),
                                windowExteriorFlags = spanWins.map { FarmWallTopology.isOpeningExterior(w, (it.alongWorld - loAxis) / totalAxis, wallTopology[w.id]) },
                                windowOutwardSigns = spanWins.map {
                                    val t = (it.alongWorld - loAxis) / totalAxis
                                    val fb = Farm3DModularWindowRenderer.outwardSignForOpening(it.alongWorld, cz, true)
                                    wallTopology[w.id]?.outwardSignAtOffset(t, true, fb) ?: fb
                                })
                        }
                        val dFrameOv = if (!isSel) {
                            Farm3DMaterialOverrides.doorFrameOverride(com.example.data.model.ModelCustomSpec.decode(dOp.customSpec))
                        } else null
                        val frameC = if (isSel) GOLD else (dFrameOv?.color ?: WOOD_DARK)
                        val frameMat = if (isSel) Farm3DMaterial.WOOD else (dFrameOv?.matId ?: Farm3DMaterial.WOOD)
                        val frameGloss = dFrameOv?.gloss ?: 0f
                        if (showDoors) {
                            b.addBoxFromBase(g0, baseY, cz, 0.12f, doorH, thickness + 0.08f, frameC, snowMask = 0f, gloss = frameGloss, matId = frameMat)
                            b.addBoxFromBase(g1, baseY, cz, 0.12f, doorH, thickness + 0.08f, frameC, snowMask = 0f, gloss = frameGloss, matId = frameMat)
                        }
                        if (effectiveH >= doorH) {
                            val spanW = (g1 - g0).coerceAtLeast(0.2f)
                            b.addBoxFromBase(doorCx, baseY + doorH - 0.08f, cz, spanW + 0.12f, 0.09f, thickness + 0.10f, frameC, snowMask = 0f, gloss = frameGloss, matId = frameMat)
                            val lintelH = (effectiveH - doorH).coerceAtLeast(0f)
                            if (lintelH > 0.02f) {
                                b.addBoxFromBase(doorCx, baseY + doorH, cz, spanW + 0.12f, lintelH, thickness, wallTint, snowMask = 0f, matId = upperMatId)
                            }
                            b.addBoxFromBase(doorCx, baseY + effectiveH - 0.16f, cz, spanW + 0.14f, 0.13f, thickness + 0.05f, EXTERIOR_PLASTER.shade(0.90f), snowMask = 0f, matId = Farm3DMaterial.WOOD)
                            if (isSel) {
                                b.addBoxFromBase(doorCx, baseY + effectiveH, cz, spanW + 0.14f, 0.10f, thickness + 0.06f, GOLD, snowMask = 0f, matId = Farm3DMaterial.PLAIN)
                            } else if (roofMode != "closed") {
                                b.addBoxFromBase(doorCx, baseY + effectiveH, cz, spanW + 0.12f, 0.07f, thickness + 0.03f, WOOD_WARM.shade(0.95f), snowMask = 0f, matId = Farm3DMaterial.WOOD)
                            }
                        }
                        cursor = kotlin.math.max(cursor, g1)
                    }
                    if (xMax - cursor > 0.12f) {
                        val spanWins = winInfos.filter { it.alongWorld in (cursor + 0.25f)..(xMax - 0.25f) }
                        buildThickWall(b, cursor, cz, xMax, cz, effectiveH, thickness, wallC, EXTERIOR_PLASTER, baseY, spanWins.isNotEmpty() && showDoors, winColor, curtainColor = curtainC, addCap = roofMode != "closed", hasWainscot = hasWainscot, hasTileWainscot = hasTileWainscot, isSelected = isSel,
                            windowOffsets = if (showDoors) spanWins.map { (it.alongWorld - cursor) / (xMax - cursor) } else emptyList(),
                            windowSills = spanWins.map { it.sill },
                            windowWidths = spanWins.map { it.width },
                            windowHeights = spanWins.map { it.height },
                            windowSpecs = spanWins.map { it.spec },
                            windowCustomSpecs = spanWins.map { it.customSpec },
                            isExteriorWall = FarmWallTopology.isOpeningExterior(w, spanWins.firstOrNull()?.alongWorld?.let { (it - loAxis) / totalAxis } ?: 0.5f, wallTopology[w.id]),
                            windowExteriorFlags = spanWins.map { FarmWallTopology.isOpeningExterior(w, (it.alongWorld - loAxis) / totalAxis, wallTopology[w.id]) },
                            windowOutwardSigns = spanWins.map {
                                val t = (it.alongWorld - loAxis) / totalAxis
                                val fb = Farm3DModularWindowRenderer.outwardSignForOpening(it.alongWorld, cz, true)
                                wallTopology[w.id]?.outwardSignAtOffset(t, true, fb) ?: fb
                            })
                    }
                } else {
                    val zMin = loAxis
                    val zMax = hiAxis
                    var cursor = zMin
                    for (dOp in doorOpenings) {
                        val dDims = com.example.data.model.ModelCustomizationCatalog.resolvedOpeningDimensions(dOp, wallLength = totalAxis, maxWallHeight = effectiveH)
                        val doorHalf = (dDims.width * 0.5f).coerceAtLeast(0.225f)
                        val doorH = dDims.height.coerceIn(1.50f, (effectiveH - com.example.data.model.WallOpeningGeometry.CEILING_CLEARANCE).coerceAtLeast(1.50f))
                        val doorCz = com.example.data.model.WallOpeningGeometry.clampedCenterAlong(zMin, zMax, dOp.offset, doorHalf)
                        val g0 = (doorCz - doorHalf).coerceAtLeast(cursor)
                        val g1 = (doorCz + doorHalf).coerceAtMost(zMax)
                        if (g0 - cursor > 0.12f) {
                            val spanWins = winInfos.filter { it.alongWorld in (cursor + 0.25f)..(g0 - 0.25f) }
                            buildThickWall(b, cx, cursor, cx, g0, effectiveH, thickness, wallC, EXTERIOR_PLASTER, baseY, spanWins.isNotEmpty() && showDoors, winColor, curtainColor = curtainC, addCap = roofMode != "closed", hasWainscot = hasWainscot, hasTileWainscot = hasTileWainscot, isSelected = isSel,
                                windowOffsets = if (showDoors) spanWins.map { (it.alongWorld - cursor) / (g0 - cursor) } else emptyList(),
                                windowSills = spanWins.map { it.sill },
                                windowWidths = spanWins.map { it.width },
                                windowHeights = spanWins.map { it.height },
                                windowSpecs = spanWins.map { it.spec },
                                windowCustomSpecs = spanWins.map { it.customSpec },
                                isExteriorWall = FarmWallTopology.isOpeningExterior(w, spanWins.firstOrNull()?.alongWorld?.let { (it - loAxis) / totalAxis } ?: 0.5f, wallTopology[w.id]),
                                windowExteriorFlags = spanWins.map { FarmWallTopology.isOpeningExterior(w, (it.alongWorld - loAxis) / totalAxis, wallTopology[w.id]) },
                                windowOutwardSigns = spanWins.map {
                                    val t = (it.alongWorld - loAxis) / totalAxis
                                    val fb = Farm3DModularWindowRenderer.outwardSignForOpening(cx, it.alongWorld, false)
                                    wallTopology[w.id]?.outwardSignAtOffset(t, false, fb) ?: fb
                                })
                        }
                        val dFrameOv = if (!isSel) {
                            Farm3DMaterialOverrides.doorFrameOverride(com.example.data.model.ModelCustomSpec.decode(dOp.customSpec))
                        } else null
                        val frameC = if (isSel) GOLD else (dFrameOv?.color ?: WOOD_DARK)
                        val frameMat = if (isSel) Farm3DMaterial.WOOD else (dFrameOv?.matId ?: Farm3DMaterial.WOOD)
                        val frameGloss = dFrameOv?.gloss ?: 0f
                        if (showDoors) {
                            b.addBoxFromBase(cx, baseY, g0, thickness + 0.08f, doorH, 0.12f, frameC, snowMask = 0f, gloss = frameGloss, matId = frameMat)
                            b.addBoxFromBase(cx, baseY, g1, thickness + 0.08f, doorH, 0.12f, frameC, snowMask = 0f, gloss = frameGloss, matId = frameMat)
                        }
                        if (effectiveH >= doorH) {
                            val spanD = (g1 - g0).coerceAtLeast(0.2f)
                            b.addBoxFromBase(cx, baseY + doorH - 0.08f, doorCz, thickness + 0.10f, 0.09f, spanD + 0.12f, frameC, snowMask = 0f, gloss = frameGloss, matId = frameMat)
                            val lintelH = (effectiveH - doorH).coerceAtLeast(0f)
                            if (lintelH > 0.02f) {
                                b.addBoxFromBase(cx, baseY + doorH, doorCz, thickness, lintelH, spanD + 0.12f, wallTint, snowMask = 0f, matId = upperMatId)
                            }
                            b.addBoxFromBase(cx, baseY + effectiveH - 0.16f, doorCz, thickness + 0.05f, 0.13f, spanD + 0.14f, EXTERIOR_PLASTER.shade(0.90f), snowMask = 0f, matId = Farm3DMaterial.WOOD)
                            if (isSel) {
                                b.addBoxFromBase(cx, baseY + effectiveH, doorCz, thickness + 0.06f, 0.10f, spanD + 0.14f, GOLD, snowMask = 0f, matId = Farm3DMaterial.PLAIN)
                            } else if (roofMode != "closed") {
                                b.addBoxFromBase(cx, baseY + effectiveH, doorCz, thickness + 0.03f, 0.07f, spanD + 0.12f, WOOD_WARM.shade(0.95f), snowMask = 0f, matId = Farm3DMaterial.WOOD)
                            }
                        }
                        cursor = kotlin.math.max(cursor, g1)
                    }
                    if (zMax - cursor > 0.12f) {
                        val spanWins = winInfos.filter { it.alongWorld in (cursor + 0.25f)..(zMax - 0.25f) }
                        buildThickWall(b, cx, cursor, cx, zMax, effectiveH, thickness, wallC, EXTERIOR_PLASTER, baseY, spanWins.isNotEmpty() && showDoors, winColor, curtainColor = curtainC, addCap = roofMode != "closed", hasWainscot = hasWainscot, hasTileWainscot = hasTileWainscot, isSelected = isSel,
                            windowOffsets = if (showDoors) spanWins.map { (it.alongWorld - cursor) / (zMax - cursor) } else emptyList(),
                            windowSills = spanWins.map { it.sill },
                            windowWidths = spanWins.map { it.width },
                            windowHeights = spanWins.map { it.height },
                            windowSpecs = spanWins.map { it.spec },
                            windowCustomSpecs = spanWins.map { it.customSpec },
                            isExteriorWall = FarmWallTopology.isOpeningExterior(w, spanWins.firstOrNull()?.alongWorld?.let { (it - loAxis) / totalAxis } ?: 0.5f, wallTopology[w.id]),
                            windowExteriorFlags = spanWins.map { FarmWallTopology.isOpeningExterior(w, (it.alongWorld - loAxis) / totalAxis, wallTopology[w.id]) },
                            windowOutwardSigns = spanWins.map {
                                val t = (it.alongWorld - loAxis) / totalAxis
                                val fb = Farm3DModularWindowRenderer.outwardSignForOpening(cx, it.alongWorld, false)
                                wallTopology[w.id]?.outwardSignAtOffset(t, false, fb) ?: fb
                            })
                    }
                }
            } else {
                val curtainC = if (w.id.contains("living") || w.id.contains("west_bed") || w.id.contains("north_bath")) CURTAIN_SAGE else CURTAIN_CREAM
                val winDims = windowOpenings.map { com.example.data.model.ModelCustomizationCatalog.resolvedOpeningDimensions(it, wallLength = len, maxWallHeight = effectiveH) }
                buildThickWall(
                    b, w.x0, w.z0, w.x1, w.z1, effectiveH, thickness,
                    wallC, EXTERIOR_PLASTER, baseY,
                    hasWindow = windowOpenings.isNotEmpty() && showDoors,
                    winColor = winColor,
                    curtainColor = curtainC,
                    addCap = roofMode != "closed",
                    hasWainscot = hasWainscot,
                    hasTileWainscot = hasTileWainscot,
                    openingOffset = w.openingOffset,
                    isSelected = isSel,
                    windowOffsets = if (showDoors) windowOpenings.map { it.offset } else emptyList(),
                    windowSills = windowOpenings.map { it.sillHeight },
                    windowWidths = winDims.map { it.width },
                    windowHeights = winDims.map { it.height },
                    windowSpecs = windowOpenings.map { com.example.data.model.ModelCustomSpec.decode(it.customSpec).windowSpec },
                    windowCustomSpecs = windowOpenings.map { it.customSpec },
                    isExteriorWall = FarmWallTopology.isOpeningExterior(w, windowOpenings.firstOrNull()?.offset ?: 0.5f, wallTopology[w.id]),
                    windowExteriorFlags = windowOpenings.map { FarmWallTopology.isOpeningExterior(w, it.offset, wallTopology[w.id]) },
                    windowOutwardSigns = windowOpenings.map {
                        val wx = if (isHoriz) w.x0 + (w.x1 - w.x0) * it.offset else cx
                        val wz = if (isHoriz) cz else w.z0 + (w.z1 - w.z0) * it.offset
                        val fb = Farm3DModularWindowRenderer.outwardSignForOpening(wx, wz, isHoriz)
                        wallTopology[w.id]?.outwardSignAtOffset(it.offset, isHoriz, fb) ?: fb
                    }
                )
            }
        }
        // Clean square corner connector posts where perpendicular walls snap together (prepares corners for future trim).
        if (roofMode != "open" && roofMode != "full_cutaway") {
            val corners = FarmWallGeometry.computeCornerJoints(structuralWalls, if (floorFilter <= 1) 1 else floorFilter)
            for ((jx, jz, maxH) in corners) {
                val postBaseY = if (floorFilter >= 2) {
                    Farm3DWorld.floorBaseY(floorFilter, Farm3DWorld.isPointOnHouseFloor2(jx, jz, hox, hoz), jx, jz)
                } else if (Farm3DWorld.isInsideHouse(jx, jz, hox, hoz)) fy else 0f
                val nearbyIds = structuralWalls.filter { w ->
                    val minX = minOf(w.x0, w.x1) - 0.30f; val maxX = maxOf(w.x0, w.x1) + 0.30f
                    val minZ = minOf(w.z0, w.z1) - 0.30f; val maxZ = maxOf(w.z0, w.z1) + 0.30f
                    jx in minX..maxX && jz in minZ..maxZ
                }
                val visibleCornerH = nearbyIds.minOfOrNull { w ->
                    sectionHeights[w.id] ?: w.height
                } ?: maxH
                if (visibleCornerH > 0.6f) {
                    val isCornerSel = nearbyIds.any { it.id in selectedWallIds }
                    val postC = if (isCornerSel) Rgba.lerp(EXTERIOR_PLASTER, GOLD, 0.35f) else EXTERIOR_PLASTER.shade(0.95f)
                    b.addBoxFromBase(jx, postBaseY, jz, Farm3DWorld.WALL_THICKNESS + 0.04f, visibleCornerH, Farm3DWorld.WALL_THICKNESS + 0.04f, postC, snowMask = 0f, matId = Farm3DMaterial.PLASTER)
                }
            }
        }
    }

    /**
     * Renders outdoor fences, garden walls, hedges, and fence gates using shared [FarmWallGeometry.BarrierTopology]
     * junction nodes so `L`/`T`/`+` intersections interlock cleanly with zero double-posting or broken patterns.
     */
    private fun buildInterlockingOutdoorBarriers(
        b: Farm3DMeshBuilder,
        outdoorWalls: List<com.example.data.model.HouseWallSegment>,
        selectedWallIds: Set<String>,
        hox: Float,
        hoz: Float,
        season: FarmSeason,
        openGateIds: Set<String>,
        renderDynamicGates: Boolean
    ) {
        val topo = FarmWallGeometry.computeBarrierTopology(outdoorWalls, selectedWallIds)
        val floorY = { x: Float, z: Float, f: Int ->
            if (f >= 2) Farm3DWorld.floorBaseY(f, Farm3DWorld.isPointOnHouseFloor2(x, z, hox, hoz), x, z) else 0f
        }

        // 1. Render every junction/end node post once using the dominant connected style
        for (node in topo.nodes) {
            val bY = 0f
            val bH = node.height.coerceIn(0.6f, 2.2f)
            val isSel = node.isSelected
            when (node.style) {
                "garden_wall" -> {
                    val stoneC = if (isSel) GOLD else STONE_BASE.shade(1.06f)
                    val capC = if (isSel) GOLD else STONE_BASE.shade(1.24f)
                    b.setMaterial(Farm3DMaterial.STONE)
                    b.addBoxFromBase(node.x, bY, node.z, 0.30f, bH + 0.02f, 0.30f, stoneC, snowMask = 0.28f)
                    b.addBoxFromBase(node.x, bY + bH + 0.02f, node.z, 0.36f, 0.09f, 0.36f, capC, snowMask = 0.75f)
                }
                "fence_iron" -> {
                    val stoneC = if (isSel) GOLD else STONE_BASE.shade(1.02f)
                    b.setMaterial(Farm3DMaterial.STONE)
                    b.addBoxFromBase(node.x, bY, node.z, 0.25f, bH * 0.96f, 0.25f, stoneC, snowMask = 0.30f)
                    b.addBoxFromBase(node.x, bY + bH * 0.96f, node.z, 0.31f, 0.075f, 0.31f, stoneC.shade(1.16f), snowMask = 0.72f)
                }
                "fence_white" -> {
                    val paintC = if (isSel) GOLD else CREAM.shade(1.01f)
                    b.setMaterial(Farm3DMaterial.PAINTED_WOOD)
                    b.addRoundedBoxFromBase(node.x, bY, node.z, 0.15f, bH + 0.07f, 0.15f, paintC, bevel = 0.02f, snowMask = 0.45f)
                    b.addCone(node.x, bY + bH + 0.07f, node.z, 0.10f, 0.085f, paintC.shade(0.95f), 4, snowMask = 0.75f)
                }
                "hedge_fence", "hedge_flower" -> {
                    val hedgeC = when {
                        isSel -> GOLD
                        season == FarmSeason.AUTUMN -> Rgba.fromHex(0x6E6C36)
                        season == FarmSeason.WINTER -> Rgba.fromHex(0x526B56)
                        else -> Rgba.fromHex(0x3D6E39)
                    }
                    b.setMaterial(Farm3DMaterial.FOLIAGE)
                    b.addRoundedBoxFromBase(node.x, bY, node.z, 0.48f, bH, 0.48f, hedgeC, bevel = 0.10f, snowMask = 0.65f)
                    val topC = when {
                        isSel -> GOLD
                        season == FarmSeason.AUTUMN -> Rgba.fromHex(0x9A823C)
                        season == FarmSeason.WINTER -> Rgba.fromHex(0x7D9782)
                        else -> Rgba.fromHex(0x4E8547)
                    }
                    b.addRoundedBoxFromBase(node.x, bY + bH * 0.54f, node.z, 0.46f, bH * 0.48f, 0.46f, topC, bevel = 0.09f, snowMask = 0.75f)
                }
                "fence_gate", "fence_wood" -> {
                    val woodPost = if (isSel) GOLD else WOOD_DARK.shade(1.06f)
                    b.setMaterial(Farm3DMaterial.WOOD)
                    val pw = if (node.style == "fence_gate") 0.16f else 0.14f
                    b.addRoundedBoxFromBase(node.x, bY, node.z, pw, bH + 0.06f, pw, woodPost, bevel = 0.02f, snowMask = 0.4f)
                    b.addBoxFromBase(node.x, bY + bH + 0.06f, node.z, pw + 0.04f, 0.045f, pw + 0.04f, woodPost.shade(1.12f), snowMask = 0.7f)
                }
            }
        }

        // 2. Render clean interior spans between junction nodes with uniform symmetric spacing
        for (w in outdoorWalls) {
            val spans = topo.spansByWallId[w.id] ?: continue
            val isSel = w.id in selectedWallIds
            val bH = w.height.coerceIn(0.6f, 2.2f)
            if (w.isFenceGate) {
                val isHoriz = kotlin.math.abs(w.x1 - w.x0) >= kotlin.math.abs(w.z1 - w.z0)
                val cx = (w.x0 + w.x1) * 0.5f
                val cz = (w.z0 + w.z1) * 0.5f
                val bY = floorY(cx, cz, w.floor)
                val metalC = if (isSel) GOLD else Rgba.fromHex(0x2E343B)
                // Hinge brackets on both gate posts
                b.setMaterial(Farm3DMaterial.METAL)
                for (p in listOf(w.x0 to w.z0, w.x1 to w.z1)) {
                    b.addBoxFromBase(p.first, bY + bH * 0.28f, p.second, 0.19f, 0.055f, 0.19f, metalC, gloss = 0.45f)
                    b.addBoxFromBase(p.first, bY + bH * 0.72f, p.second, 0.19f, 0.055f, 0.19f, metalC, gloss = 0.45f)
                }
                if (!renderDynamicGates) {
                    val open01 = if (w.id in openGateIds) 1f else 0f
                    buildFenceGateLeaf(b, w, open01, isSel, bY)
                }
                continue
            }

            for (sp in spans) {
                val spanLen = sp.hi - sp.lo
                if (spanLen < 0.08f) continue
                val innerLo = sp.lo + sp.startPostHalf
                val innerHi = sp.hi - sp.endPostHalf
                val innerLen = (innerHi - innerLo).coerceAtLeast(0.02f)
                val mid = (sp.lo + sp.hi) * 0.5f
                val cx = if (sp.isHoriz) mid else sp.lineCoord
                val cz = if (sp.isHoriz) sp.lineCoord else mid
                val bY = floorY(cx, cz, w.floor)

                when (w.style) {
                    "fence_wood" -> {
                        val woodPost = if (isSel) GOLD else WOOD_DARK.shade(1.06f)
                        val woodRail = if (isSel) GOLD else WOOD_WARM.shade(0.98f)
                        b.setMaterial(Farm3DMaterial.WOOD)
                        val railLen = (innerLen + 0.06f).coerceAtLeast(0.08f)
                        val railW = if (sp.isHoriz) railLen else 0.07f
                        val railD = if (sp.isHoriz) 0.07f else railLen
                        val rMid = (innerLo + innerHi) * 0.5f
                        val rx = if (sp.isHoriz) rMid else sp.lineCoord
                        val rz = if (sp.isHoriz) sp.lineCoord else rMid
                        b.addBoxFromBase(rx, bY + bH * 0.34f, rz, railW, 0.10f, railD, woodRail, snowMask = 0.3f)
                        b.addBoxFromBase(rx, bY + bH * 0.72f, rz, railW, 0.10f, railD, woodRail, snowMask = 0.45f)
                        val subPosts = (spanLen / 1.35f).toInt()
                        for (i in 1..subPosts) {
                            val t = i.toFloat() / (subPosts + 1).toFloat()
                            val pCoord = innerLo + innerLen * t
                            val px = if (sp.isHoriz) pCoord else sp.lineCoord
                            val pz = if (sp.isHoriz) sp.lineCoord else pCoord
                            b.addRoundedBoxFromBase(px, bY, pz, 0.13f, bH, 0.13f, woodPost, bevel = 0.02f, snowMask = 0.4f)
                            b.addBoxFromBase(px, bY + bH, pz, 0.16f, 0.04f, 0.16f, woodPost.shade(1.1f), snowMask = 0.7f)
                        }
                    }
                    "fence_white" -> {
                        val paintC = if (isSel) GOLD else CREAM.shade(1.01f)
                        val railC = if (isSel) GOLD else CREAM.shade(0.94f)
                        b.setMaterial(Farm3DMaterial.PAINTED_WOOD)
                        val railLen = (innerLen + 0.06f).coerceAtLeast(0.08f)
                        val railW = if (sp.isHoriz) railLen else 0.06f
                        val railD = if (sp.isHoriz) 0.06f else railLen
                        val rMid = (innerLo + innerHi) * 0.5f
                        val rx = if (sp.isHoriz) rMid else sp.lineCoord
                        val rz = if (sp.isHoriz) sp.lineCoord else rMid
                        b.addBoxFromBase(rx, bY + bH * 0.28f, rz, railW, 0.08f, railD, railC, snowMask = 0.25f)
                        b.addBoxFromBase(rx, bY + bH * 0.68f, rz, railW, 0.08f, railD, railC, snowMask = 0.35f)
                        val picketCount = kotlin.math.max(1, kotlin.math.floor(innerLen / 0.28f).toInt())
                        for (p in 1..picketCount) {
                            val pCoord = innerLo + innerLen * (p.toFloat() / (picketCount + 1).toFloat())
                            val px = if (sp.isHoriz) pCoord else sp.lineCoord
                            val pz = if (sp.isHoriz) sp.lineCoord else pCoord
                            val pW = if (sp.isHoriz) 0.09f else 0.045f
                            val pD = if (sp.isHoriz) 0.045f else 0.09f
                            b.addBoxFromBase(px, bY + 0.06f, pz, pW, bH * 0.88f, pD, paintC, snowMask = 0.35f)
                            b.addCone(px, bY + 0.06f + bH * 0.88f, pz, 0.055f, 0.09f, paintC, 4, snowMask = 0.65f)
                        }
                    }
                    "fence_iron" -> {
                        val stoneC = if (isSel) GOLD else STONE_BASE.shade(1.02f)
                        val ironC = if (isSel) GOLD else Rgba.fromHex(0x2F363D)
                        val spearC = if (isSel) GOLD else Rgba.fromHex(0x46505A)
                        b.setMaterial(Farm3DMaterial.STONE)
                        val curbW = if (sp.isHoriz) spanLen + 0.08f else 0.22f
                        val curbD = if (sp.isHoriz) 0.22f else spanLen + 0.08f
                        b.addBoxFromBase(cx, bY, cz, curbW, 0.22f, curbD, stoneC, snowMask = 0.35f)
                        val rMid = (innerLo + innerHi) * 0.5f
                        val rx = if (sp.isHoriz) rMid else sp.lineCoord
                        val rz = if (sp.isHoriz) sp.lineCoord else rMid
                        b.setMaterial(Farm3DMaterial.METAL)
                        val railLen = (innerLen + 0.06f).coerceAtLeast(0.08f)
                        val railW = if (sp.isHoriz) railLen else 0.06f
                        val railD = if (sp.isHoriz) 0.06f else railLen
                        b.addBoxFromBase(rx, bY + 0.32f, rz, railW, 0.045f, railD, ironC, gloss = 0.48f, snowMask = 0.2f)
                        b.addBoxFromBase(rx, bY + bH * 0.80f, rz, railW, 0.045f, railD, ironC, gloss = 0.48f, snowMask = 0.3f)
                        val barCount = kotlin.math.max(1, kotlin.math.floor(innerLen / 0.22f).toInt())
                        for (i in 1..barCount) {
                            val bCoord = innerLo + innerLen * (i.toFloat() / (barCount + 1).toFloat())
                            val bx = if (sp.isHoriz) bCoord else sp.lineCoord
                            val bz = if (sp.isHoriz) sp.lineCoord else bCoord
                            b.addCylinder(bx, bY + 0.22f, bz, 0.018f, 0.018f, (bH - 0.22f).coerceAtLeast(0.32f), ironC, 6, gloss = 0.52f)
                            b.addCone(bx, bY + bH, bz, 0.032f, 0.09f, spearC, 4, gloss = 0.65f)
                        }
                    }
                    "garden_wall" -> {
                        val stoneC = if (isSel) GOLD else STONE_BASE.shade(1.06f)
                        val capC = if (isSel) GOLD else STONE_BASE.shade(1.22f)
                        b.setMaterial(Farm3DMaterial.STONE)
                        val wallW = if (sp.isHoriz) spanLen + 0.04f else 0.26f
                        val wallD = if (sp.isHoriz) 0.26f else spanLen + 0.04f
                        b.addBoxFromBase(cx, bY, cz, wallW, bH, wallD, stoneC, snowMask = 0.25f)
                        val capW = if (sp.isHoriz) spanLen + 0.06f else 0.34f
                        val capD = if (sp.isHoriz) 0.34f else spanLen + 0.06f
                        b.addBoxFromBase(cx, bY + bH, cz, capW, 0.09f, capD, capC, snowMask = 0.75f)
                    }
                    "hedge_fence", "hedge_flower" -> {
                        val hedgeC = when {
                            isSel -> GOLD
                            season == FarmSeason.AUTUMN -> Rgba.fromHex(0x6E6C36)
                            season == FarmSeason.WINTER -> Rgba.fromHex(0x526B56)
                            else -> Rgba.fromHex(0x3D6E39)
                        }
                        val hedgeTop = when {
                            isSel -> GOLD
                            season == FarmSeason.AUTUMN -> Rgba.fromHex(0x9A823C)
                            season == FarmSeason.WINTER -> Rgba.fromHex(0x7D9782)
                            else -> Rgba.fromHex(0x4E8547)
                        }
                        b.setMaterial(Farm3DMaterial.FOLIAGE)
                        val hW = if (sp.isHoriz) spanLen + 0.14f else 0.48f
                        val hD = if (sp.isHoriz) 0.48f else spanLen + 0.14f
                        b.addRoundedBoxFromBase(cx, bY, cz, hW, bH, hD, hedgeC, bevel = 0.08f, snowMask = 0.65f)
                        b.addRoundedBoxFromBase(cx, bY + bH * 0.55f, cz, hW * 0.96f, bH * 0.48f, hD * 0.96f, hedgeTop, bevel = 0.07f, snowMask = 0.75f)
                        if (w.style == "hedge_flower" && season != FarmSeason.WINTER) {
                            val blooms = when (season) {
                                FarmSeason.AUTUMN -> listOf(Rgba.fromHex(0xE09242), Rgba.fromHex(0xD85E45), Rgba.fromHex(0xF0C45C))
                                else -> listOf(Rgba.fromHex(0xF29DB0), Rgba.fromHex(0xFAF4E4), Rgba.fromHex(0xB89CE4), Rgba.fromHex(0xF6D356))
                            }
                            val bloomCount = kotlin.math.max(2, kotlin.math.floor(innerLen / 0.44f).toInt())
                            for (i in 1..bloomCount) {
                                val pCoord = innerLo + innerLen * (i.toFloat() / (bloomCount + 1).toFloat())
                                val sideSign = if (i % 2 == 0) 1f else -1f
                                val bx = if (sp.isHoriz) pCoord else sp.lineCoord + sideSign * 0.16f
                                val bz = if (sp.isHoriz) sp.lineCoord + sideSign * 0.16f else pCoord
                                val by = bY + bH * (0.64f + (i % 3) * 0.12f)
                                val col = if (isSel) GOLD else blooms[i % blooms.size]
                                b.addEllipsoid(bx, by, bz, 0.075f, 0.065f, 0.075f, col, 4, 7, snowMask = 0.25f)
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * Builds the swinging leaf (or double leaves when `len >= 1.50f`) of a `fence_gate`.
     * Shared by both static world rendering and per-frame animated gate pass in `Farm3DRenderer`.
     */
    fun buildFenceGateLeaf(
        b: Farm3DMeshBuilder,
        w: com.example.data.model.HouseWallSegment,
        open01: Float,
        isSel: Boolean,
        baseY: Float = 0f
    ) {
        val isHoriz = kotlin.math.abs(w.x1 - w.x0) >= kotlin.math.abs(w.z1 - w.z0)
        val len = kotlin.math.hypot(w.x1 - w.x0, w.z1 - w.z0).coerceAtLeast(0.55f)
        val bH = w.height.coerceIn(0.75f, 1.8f)
        val woodLeaf = if (isSel) GOLD else WOOD_WARM.shade(1.06f)
        val woodBrace = if (isSel) GOLD else WOOD_DARK.shade(1.08f)
        val latchC = if (isSel) GOLD else Rgba.fromHex(0x2F363D)
        val swingDeg = (open01.coerceIn(0f, 1f)) * 92f
        val innerLen = (len - 0.18f).coerceAtLeast(0.40f)
        val isDouble = len >= 1.50f
        val lo = if (isHoriz) minOf(w.x0, w.x1) else minOf(w.z0, w.z1)
        val hi = if (isHoriz) maxOf(w.x0, w.x1) else maxOf(w.z0, w.z1)
        val fixed = if (isHoriz) (w.z0 + w.z1) * 0.5f else (w.x0 + w.x1) * 0.5f

        fun drawLeaf(hx: Float, hz: Float, baseYawDeg: Float, leafW: Float, swingAngle: Float) {
            b.push()
            b.translate(hx, baseY + 0.10f, hz)
            b.rotateY(baseYawDeg + swingAngle)
            b.setMaterial(Farm3DMaterial.WOOD)
            val lH = bH * 0.78f
            val midX = leafW * 0.5f
            // Frame rails & stiles
            b.addBoxFromBase(midX, 0.08f, 0f, leafW, 0.09f, 0.06f, woodLeaf, snowMask = 0.25f)
            b.addBoxFromBase(midX, lH - 0.14f, 0f, leafW, 0.09f, 0.06f, woodLeaf, snowMask = 0.35f)
            b.addBoxFromBase(0.05f, 0f, 0f, 0.08f, lH, 0.065f, woodBrace, snowMask = 0.25f)
            b.addBoxFromBase(leafW - 0.05f, 0f, 0f, 0.08f, lH, 0.065f, woodBrace, snowMask = 0.25f)
            // Vertical slats
            val slatCount = kotlin.math.max(2, kotlin.math.round(leafW / 0.20f).toInt())
            for (i in 1 until slatCount) {
                val sx = leafW * (i.toFloat() / slatCount.toFloat())
                b.addBoxFromBase(sx, 0.06f, 0f, 0.07f, lH * 0.90f, 0.042f, woodLeaf.shade(0.95f + (i % 2) * 0.06f), snowMask = 0.25f)
            }
            // Diagonal wooden brace
            b.push()
            b.translate(midX, lH * 0.46f, 0.025f)
            b.rotateZ(kotlin.math.atan2(lH * 0.62f, leafW * 0.80f) * (180f / PI.toFloat()))
            b.addBoxFromBase(0f, -0.035f, 0f, kotlin.math.hypot(leafW * 0.80f, lH * 0.62f), 0.07f, 0.04f, woodBrace, snowMask = 0.1f)
            b.pop()
            // Metal latch handle near free edge
            b.setMaterial(Farm3DMaterial.METAL)
            b.addBoxFromBase(leafW - 0.11f, lH * 0.64f, 0f, 0.11f, 0.045f, 0.095f, latchC, gloss = 0.55f)
            b.pop()
        }

        if (isDouble) {
            val leafW = innerLen * 0.5f - 0.015f
            if (isHoriz) {
                drawLeaf(lo + 0.09f, fixed, 0f, leafW, swingDeg)
                drawLeaf(hi - 0.09f, fixed, 180f, leafW, -swingDeg)
            } else {
                drawLeaf(fixed, lo + 0.09f, -90f, leafW, -swingDeg)
                drawLeaf(fixed, hi - 0.09f, 90f, leafW, swingDeg)
            }
        } else {
            if (isHoriz) {
                drawLeaf(lo + 0.09f, fixed, 0f, innerLen, swingDeg)
            } else {
                drawLeaf(fixed, lo + 0.09f, -90f, innerLen, -swingDeg)
            }
        }
    }

    /**
     * Renders user-built custom roofs snapped onto enclosed areas or walls!
     * Hidden in "open" top-down mode, semi-raised/trimmed or full in "closed"/"cutaway" depending on choice.
     */
    fun buildCustomRoofs(
        b: Farm3DMeshBuilder,
        customRoofs: List<com.example.data.model.CustomRoofSpec>,
        roofMode: String,
        selectedRoofId: String? = null,
        hideRoofs: Boolean = false,
        elevatedRoofCheck: ((com.example.data.model.CustomRoofSpec) -> Boolean)? = null,
        onPickMesh: ((com.example.data.model.CustomRoofSpec, FarmPickMesh) -> Unit)? = null
    ) {
        if (hideRoofs || customRoofs.isEmpty() || roofMode == "open" || roofMode == "full_cutaway") return
        for (roof in customRoofs) {
            if (roof.style == "none") continue
            val isBase = roof.id == com.example.data.model.BASE_HOUSE_ROOF_ID
            val isFloor2 = roof.floor >= 2 || (elevatedRoofCheck?.invoke(roof) == true)
            val cx = (roof.minX + roof.maxX) * 0.5f
            val cz = (roof.minZ + roof.maxZ) * 0.5f
            val y = Farm3DWorld.roofBaseYForRect(
                minX = roof.minX,
                minZ = roof.minZ,
                maxX = roof.maxX,
                maxZ = roof.maxZ,
                isBaseHouse = isBase,
                isFloor2 = isFloor2
            )
            val overhang = if (isBase) 1.05f else 0.7f
            val ridge = if (isBase) 2.65f else 1.75f
            val isSel = roof.id == selectedRoofId
            if (roofMode == "cutaway" && !isSel) continue
            val roofPickStart = b.vertexCount
            val rects = FarmRoofPolygon.mergeAdjacentRects(roof.effectiveRects)
            val isMultiRect = rects.size > 1
            val roofColor = when (roof.colorId) {
                "slate" -> Rgba.fromHex(0x4F5964)
                "wood" -> WOOD_WARM
                "moss" -> Rgba.fromHex(0x55754A)
                else -> ROOF_TERRA
            }
            val finalColor = if (isSel) Rgba.lerp(roofColor, GOLD, 0.42f) else roofColor
            val halfOver = overhang * 0.5f
            if (roof.style == "hip" && isMultiRect) {
                b.addCompoundHipRoof(
                    rects = rects,
                    baseY = y,
                    halfOverhang = halfOver,
                    maxRidgeCap = if (isBase) 2.85f else 2.25f,
                    roofColor = finalColor,
                    snowMask = 1.0f
                )
            } else {
                for (rect in rects) {
                    val westExposed = !isMultiRect || FarmRoofPolygon.edgeIsExposed(rect, FarmRoofPolygon.EdgeSide.WEST, rects)
                    val eastExposed = !isMultiRect || FarmRoofPolygon.edgeIsExposed(rect, FarmRoofPolygon.EdgeSide.EAST, rects)
                    val northExposed = !isMultiRect || FarmRoofPolygon.edgeIsExposed(rect, FarmRoofPolygon.EdgeSide.NORTH, rects)
                    val southExposed = !isMultiRect || FarmRoofPolygon.edgeIsExposed(rect, FarmRoofPolygon.EdgeSide.SOUTH, rects)
                    val eWest = if (westExposed) halfOver else 0.08f
                    val eEast = if (eastExposed) halfOver else 0.08f
                    val eNorth = if (northExposed) halfOver else 0.08f
                    val eSouth = if (southExposed) halfOver else 0.08f
                    val rMinX = rect.minX - eWest
                    val rMaxX = rect.maxX + eEast
                    val rMinZ = rect.minZ - eNorth
                    val rMaxZ = rect.maxZ + eSouth
                    val rCx = (rMinX + rMaxX) * 0.5f
                    val rCz = (rMinZ + rMaxZ) * 0.5f
                    val rW = (rMaxX - rMinX).coerceAtLeast(1.2f)
                    val rD = (rMaxZ - rMinZ).coerceAtLeast(1.2f)
                    val rRidge = if (isMultiRect) FarmRoofPolygon.adaptiveRidgeHeight(rect, isBase) else ridge
                    when (roof.style) {
                        "flat" -> {
                            b.setMaterial(Farm3DMaterial.STONE)
                            b.addBoxFromBase(rCx, y, rCz, if (isMultiRect) rW else (rect.width.coerceAtLeast(1.2f) + 0.5f), 0.24f, if (isMultiRect) rD else (rect.depth.coerceAtLeast(1.2f) + 0.5f), finalColor, snowMask = 1.0f)
                        }
                        "hip" -> {
                            b.addHipRoof(rCx, y, rCz, rW, rD, ridgeH = rRidge, roofColor = finalColor, snowMask = 1.0f)
                        }
                        "gable_z" -> {
                            b.push()
                            b.translate(rCx, y, rCz)
                            b.rotateY(90f)
                            b.addGabledRoof(
                                0f, 0f, 0f, rD, rW,
                                ridgeH = rRidge,
                                roofColor = finalColor,
                                gableColor = EXTERIOR_PLASTER,
                                snowMask = 1.0f,
                                gableMinX = rCz - rect.maxZ,
                                gableMaxX = rCz - rect.minZ,
                                gableMinZ = rect.minX - rCx,
                                gableMaxZ = rect.maxX - rCx,
                                showWestGable = southExposed,
                                showEastGable = northExposed
                            )
                            b.pop()
                        }
                        else -> {
                            b.addGabledRoof(
                                rCx, y, rCz, rW, rD,
                                ridgeH = rRidge,
                                roofColor = finalColor,
                                gableColor = EXTERIOR_PLASTER,
                                snowMask = 1.0f,
                                gableMinX = rect.minX,
                                gableMaxX = rect.maxX,
                                gableMinZ = rect.minZ,
                                gableMaxZ = rect.maxZ,
                                showWestGable = westExposed,
                                showEastGable = eastExposed
                            )
                        }
                    }
                }
            }
            if (onPickMesh != null) b.pickMesh(roofPickStart)?.let { onPickMesh(roof, it) }
        }
    }

    /**
     * Live translucent green/red preview bar while user drags to build a wall!
     */
    fun buildWallDragPreview(
        b: Farm3DMeshBuilder,
        x0: Float, z0: Float, x1: Float, z1: Float,
        isValid: Boolean,
        baseY: Float = 0.05f,
        style: String = "wall"
    ) {
        val color = if (isValid) Rgba(0.24f, 0.85f, 0.45f, 0.58f) else Rgba(0.95f, 0.24f, 0.22f, 0.68f)
        val cx = (x0 + x1) * 0.5f
        val cz = (z0 + z1) * 0.5f
        val isHoriz = kotlin.math.abs(x1 - x0) >= kotlin.math.abs(z1 - z0)
        val len = kotlin.math.hypot(x1 - x0, z1 - z0).coerceAtLeast(0.35f)
        val thick = if (style == "hedge_fence" || style == "hedge_flower") 0.48f else 0.30f
        val h = com.example.data.model.HouseWallSegment.naturalHeightForStyle(style).coerceAtMost(2.2f)
        val sx = if (isHoriz) len + 0.28f else thick
        val sz = if (isHoriz) thick else len + 0.28f
        b.setMaterial(Farm3DMaterial.PLAIN)
        b.addBoxFromBase(cx, baseY, cz, sx, h, sz, color, snowMask = 0f)
    }

    /**
     * Seasonal snow piles (winter) and autumn leaf piles (autumn) that players can shovel/rake.
     */
    fun buildYardPiles(
        b: Farm3DMeshBuilder,
        season: FarmSeason,
        clearedPileIds: Set<String>
    ) {
        if (season != FarmSeason.WINTER && season != FarmSeason.AUTUMN) return
        val isSnow = season == FarmSeason.WINTER
        val mainC = if (isSnow) Rgba(0.94f, 0.97f, 1.0f) else Rgba.fromHex(0xC96E2C)
        val altC = if (isSnow) Rgba(0.84f, 0.90f, 0.96f) else Rgba.fromHex(0xE0A038)
        b.setMaterial(if (isSnow) Farm3DMaterial.PLAIN else Farm3DMaterial.FOLIAGE)
        for (pile in Farm3DWorld.YARD_PILES) {
            if (pile.id in clearedPileIds) continue
            val r = pile.radius
            b.addEllipsoid(pile.wx, 0.14f, pile.wz, r, 0.28f, r * 0.85f, mainC, stacks = 4, slices = 8)
            b.addEllipsoid(pile.wx + r * 0.26f, 0.12f, pile.wz - r * 0.18f, r * 0.56f, 0.22f, r * 0.48f, altC, stacks = 3, slices = 7)
            b.addEllipsoid(pile.wx - r * 0.28f, 0.10f, pile.wz + r * 0.20f, r * 0.48f, 0.18f, r * 0.42f, altC.shade(0.92f), stacks = 3, slices = 7)
        }
    }
}
