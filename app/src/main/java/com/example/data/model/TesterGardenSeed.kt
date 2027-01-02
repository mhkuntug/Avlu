package com.example.data.model

import com.google.firebase.Timestamp
import java.util.Date

/**
 * Fully local, in-memory seed data for the temporary offline "Test Bahçesi" sandbox.
 * Zero Firebase Auth bypass and zero Firestore reads/writes.
 */
object TesterGardenSeed {
    const val TESTER_CHAT_ID = "tester_sandbox_chat"
    const val TESTER_UID = "tester_local_user"
    const val TESTER_DISPLAY_NAME = "Tester"

    fun createChat(nowMs: Long = System.currentTimeMillis()): ChatRoom {
        val now = Timestamp(Date(nowMs))
        val xp = 1200L
        val level = FarmLifeCatalog.levelFromXp(xp).first
        val minX = -10.4f
        val hallMinX = -5.2f
        val midX = -3.2f
        val maxX = 4.0f
        val minZ = -10.6f
        val midZ = -6.2f
        val maxZ = -1.6f
        val seedWalls = listOf(
            BASE_WALLS_INIT_MARKER,
            HouseWallSegment("hw_north_bed", minX, minZ, hallMinX, minZ, opening = "window", colorId = "sage", isExterior = true).encode(),
            HouseWallSegment("hw_north_bath", midX, minZ, maxX, minZ, opening = "window", colorId = "sky", isExterior = true).encode(),
            HouseWallSegment("hw_west_bed", minX, minZ, minX, midZ, opening = "window", colorId = "sage", isExterior = true).encode(),
            HouseWallSegment("hw_west_living", minX, midZ, minX, maxZ, opening = "window", colorId = "cream", isExterior = true).encode(),
            HouseWallSegment("hw_east_bath", maxX, minZ, maxX, midZ, opening = "none", colorId = "sky", isExterior = true).encode(),
            HouseWallSegment("hw_east_kitchen", maxX, midZ, maxX, maxZ, opening = "window", colorId = "warm_white", isExterior = true).encode(),
            HouseWallSegment("hw_south_left", minX, maxZ, -4.85f, maxZ, opening = "window", colorId = "cream", isExterior = true).encode(),
            HouseWallSegment("hw_south_door", -4.85f, maxZ, -3.35f, maxZ, opening = "door", colorId = "cream", isExterior = true).encode(),
            HouseWallSegment("hw_south_right", -3.35f, maxZ, maxX, maxZ, opening = "window", colorId = "warm_white", isExterior = true).encode(),
            HouseWallSegment("hw_mid_v_hall_bed", hallMinX, minZ, hallMinX, midZ, opening = "door", colorId = "cream", isExterior = false).encode(),
            HouseWallSegment("hw_mid_v_hall_living", hallMinX, midZ, hallMinX, maxZ, opening = "door", colorId = "cream", isExterior = false).encode(),
            HouseWallSegment("hw_mid_v_hall_bath", midX, minZ, midX, midZ, opening = "door", colorId = "cream", isExterior = false).encode(),
            HouseWallSegment("hw_mid_v_hall_kitchen", midX, midZ, midX, maxZ, opening = "door", colorId = "cream", isExterior = false).encode(),
            HouseWallSegment("hw_mid_h1", minX, midZ, hallMinX, midZ, opening = "none", colorId = "sage", isExterior = false).encode(),
            HouseWallSegment("hw_mid_h3", midX, midZ, maxX, midZ, opening = "none", colorId = "warm_white", isExterior = false).encode(),
            // Attached North Hallway Stair Wing (X[-5.2..-3.2], Z[-12.6..-10.6]) clear of interior doorways
            HouseWallSegment("w_test_stair_west", hallMinX, -12.6f, hallMinX, minZ, opening = "none", colorId = "cream", isExterior = true).encode(),
            HouseWallSegment("w_test_stair_north", hallMinX, -12.6f, midX, -12.6f, opening = "window", colorId = "cream", isExterior = true).encode(),
            HouseWallSegment("w_test_stair_east", midX, -12.6f, midX, minZ, opening = "none", colorId = "cream", isExterior = true).encode(),
            // Bottom-right fenced sheep pasture (X[8.2..13.6], Z[6.0..11.8]) with interactive west-facing gate
            HouseWallSegment("pen_sheep_north", 8.2f, 6.0f, 13.6f, 6.0f, colorId = "cream", isExterior = true, height = 1.05f, style = "fence_wood").encode(),
            HouseWallSegment("pen_sheep_east", 13.6f, 6.0f, 13.6f, 11.8f, colorId = "cream", isExterior = true, height = 1.05f, style = "fence_wood").encode(),
            HouseWallSegment("pen_sheep_south", 8.2f, 11.8f, 13.6f, 11.8f, colorId = "cream", isExterior = true, height = 1.05f, style = "fence_wood").encode(),
            HouseWallSegment("pen_sheep_west_n", 8.2f, 6.0f, 8.2f, 8.1f, colorId = "cream", isExterior = true, height = 1.05f, style = "fence_wood").encode(),
            HouseWallSegment("pen_sheep_gate", 8.2f, 8.1f, 8.2f, 9.7f, colorId = "cream", isExterior = true, height = 1.05f, style = "fence_gate").encode(),
            HouseWallSegment("pen_sheep_west_s", 8.2f, 9.7f, 8.2f, 11.8f, colorId = "cream", isExterior = true, height = 1.05f, style = "fence_wood").encode()
        )
        val seedFloors = linkedMapOf<String, String>().apply {
            for (gx in -5..-4) {
                for (gz in -13..-11) {
                    put(floorTileKey(gx, gz, 1), "oak")
                }
            }
            for (gx in -11..3) {
                for (gz in -11..-2) {
                    put(floorTileKey(gx, gz, 2), "oak")
                }
            }
            for (gx in -5..-4) {
                for (gz in -13..-12) {
                    put(floorTileKey(gx, gz, 2), "oak")
                }
            }
        }
        val seedRoofs = listOf(
            CustomRoofSpec(
                id = BASE_HOUSE_ROOF_ID,
                minX = minX, maxX = maxX, minZ = minZ, maxZ = maxZ,
                style = "gable_x", colorId = "brick", floor = 2
            ).encode(),
            CustomRoofSpec(
                id = "rf_test_stair_wing",
                minX = hallMinX, maxX = midX, minZ = -12.6f, maxZ = minZ,
                style = "gable_z", colorId = "brick", floor = 2
            ).encode()
        )
        return ChatRoom(
            id = TESTER_CHAT_ID,
            memberUids = listOf(TESTER_UID),
            title = "Test Bahçesi",
            kind = "direct",
            createdBy = TESTER_UID,
            gardenSparkles = 2500L,
            gardenMood = "auto",
            gardenLastAction = "Çevrimdışı test modu aktif",
            gardenXp = xp,
            gardenLevel = level,
            gardenPantry = mapOf(
                "apple" to 4L,
                "orange" to 4L,
                "cherry" to 3L,
                "lemon" to 3L,
                "peach" to 3L,
                "lavender" to 4L,
                "daisy" to 4L,
                "strawberry" to 4L,
                "rosemary" to 3L,
                "corn" to 4L,
                "tomato" to 4L,
                "pumpkin" to 3L,
                "wheat" to 4L,
                "lettuce" to 4L,
                "watermelon" to 3L,
                "rice" to 4L
            ),
            gardenBadges = listOf("first_harvest", "pet_friend"),
            gardenWeather = "sunny",
            gardenCity = "Test",
            dailyQuestKey = FarmLifeCatalog.todayQuestKey(nowMs),
            dailyQuestProgress = emptyMap(),
            gardenRoofOpen = true,
            roofMode = "cutaway",
            roomWallColors = FarmLifeCatalog.defaultRoomWalls,
            roomFloorStyles = FarmLifeCatalog.defaultRoomFloors,
            houseFloorLevel = 0L,
            houseWallsData = seedWalls,
            houseFloorsData = seedFloors,
            houseRoofsData = seedRoofs,
            waterTroughLevel = 0.65,
            cornerFeedBowlLevel = 0.85,
            cornerWaterBowlLevel = 0.85,
            kitchenBarrelWater = 4L,
            gardenBarrelWater = 10L,
            woodshedLogCount = 6L,
            fireplaceWoodLevel = 2L,
            createdAt = now,
            updatedAt = now
        )
    }

    /**
     * One of each non-tree prop/furniture item plus standard kitchen & garden water barrels and 1 ripe fruiting apple tree.
     */
    fun createDecor(nowMs: Long = System.currentTimeMillis()): List<GardenDecor> {
        val now = Timestamp(Date(nowMs))
        val matureTreeTime = Timestamp(Date(nowMs - 4L * 24L * 60L * 60L * 1000L))
        return listOf(
            // House — Living Room (expanded 30x28 world: X[-10.4..+4.0], Z[-10.6..-1.6])
            GardenDecor(id = "test_fireplace", memberUids = listOf(TESTER_UID), accessoryId = "fireplace", posX = 0.175, posY = 0.340, placedBy = TESTER_DISPLAY_NAME, zone = "house", rotationDeg = 90.0, level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_tv", memberUids = listOf(TESTER_UID), accessoryId = "tv_stand", posX = 0.310, posY = 0.310, placedBy = TESTER_DISPLAY_NAME, zone = "house", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_sofa", memberUids = listOf(TESTER_UID), accessoryId = "cozy_sofa", posX = 0.310, posY = 0.404, placedBy = TESTER_DISPLAY_NAME, zone = "house", rotationDeg = 180.0, level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_table", memberUids = listOf(TESTER_UID), accessoryId = "coffee_table", posX = 0.310, posY = 0.360, placedBy = TESTER_DISPLAY_NAME, zone = "house", level = 1L, createdAt = now, updatedAt = now),
            // House — Bedroom (bed + interactive Wardrobe!)
            GardenDecor(id = "test_bed", memberUids = listOf(TESTER_UID), accessoryId = "double_bed", posX = 0.255, posY = 0.168, placedBy = TESTER_DISPLAY_NAME, zone = "house", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_wardrobe", memberUids = listOf(TESTER_UID), accessoryId = "wardrobe", posX = 0.170, posY = 0.178, placedBy = TESTER_DISPLAY_NAME, zone = "house", rotationDeg = 90.0, level = 1L, createdAt = now, updatedAt = now),
            // House — Kitchen (counter + standard kitchen water barrel!)
            GardenDecor(id = "test_kitchen", memberUids = listOf(TESTER_UID), accessoryId = "kitchen_counter", posX = 0.545, posY = 0.345, placedBy = TESTER_DISPLAY_NAME, zone = "house", rotationDeg = -90.0, level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_kitchen_barrel", memberUids = listOf(TESTER_UID), accessoryId = "kitchen_water_barrel", posX = 0.608, posY = 0.320, placedBy = TESTER_DISPLAY_NAME, zone = "house", level = 1L, createdAt = now, updatedAt = now),
            // House — Bathroom
            GardenDecor(id = "test_bath", memberUids = listOf(TESTER_UID), accessoryId = "bathtub", posX = 0.455, posY = 0.155, placedBy = TESTER_DISPLAY_NAME, zone = "house", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_sink", memberUids = listOf(TESTER_UID), accessoryId = "bathroom_sink", posX = 0.540, posY = 0.145, placedBy = TESTER_DISPLAY_NAME, zone = "house", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_toilet", memberUids = listOf(TESTER_UID), accessoryId = "toilet", posX = 0.602, posY = 0.152, placedBy = TESTER_DISPLAY_NAME, zone = "house", level = 1L, createdAt = now, updatedAt = now),
            // Movable rugs, nightstands, art, mirror, shower, shelves, fridge, cabinets & bookshelf
            GardenDecor(id = "test_rug_living", memberUids = listOf(TESTER_UID), accessoryId = "rug_living", posX = 0.2733, posY = 0.3679, placedBy = TESTER_DISPLAY_NAME, zone = "house", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_rug_bedroom", memberUids = listOf(TESTER_UID), accessoryId = "rug_bedroom", posX = 0.2733, posY = 0.2036, placedBy = TESTER_DISPLAY_NAME, zone = "house", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_rug_bathroom", memberUids = listOf(TESTER_UID), accessoryId = "rug_bathroom", posX = 0.5133, posY = 0.2143, placedBy = TESTER_DISPLAY_NAME, zone = "house", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_nightstand_l", memberUids = listOf(TESTER_UID), accessoryId = "nightstand", posX = 0.2150, posY = 0.1482, placedBy = TESTER_DISPLAY_NAME, zone = "house", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_nightstand_r", memberUids = listOf(TESTER_UID), accessoryId = "nightstand", posX = 0.3317, posY = 0.1482, placedBy = TESTER_DISPLAY_NAME, zone = "house", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_art_botanical", memberUids = listOf(TESTER_UID), accessoryId = "wall_art_botanical", posX = 0.3600, posY = 0.1293, placedBy = TESTER_DISPLAY_NAME, zone = "house", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_art_landscape", memberUids = listOf(TESTER_UID), accessoryId = "wall_art_landscape", posX = 0.1617, posY = 0.3696, placedBy = TESTER_DISPLAY_NAME, zone = "house", rotationDeg = 90.0, level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_bath_mirror", memberUids = listOf(TESTER_UID), accessoryId = "bathroom_mirror", posX = 0.5483, posY = 0.1300, placedBy = TESTER_DISPLAY_NAME, zone = "house", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_shower_head", memberUids = listOf(TESTER_UID), accessoryId = "shower_head", posX = 0.4683, posY = 0.1336, placedBy = TESTER_DISPLAY_NAME, zone = "house", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_towel_shelf", memberUids = listOf(TESTER_UID), accessoryId = "towel_shelf", posX = 0.6247, posY = 0.2018, placedBy = TESTER_DISPLAY_NAME, zone = "house", rotationDeg = -90.0, level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_retro_fridge", memberUids = listOf(TESTER_UID), accessoryId = "retro_fridge", posX = 0.6140, posY = 0.3446, placedBy = TESTER_DISPLAY_NAME, zone = "house", rotationDeg = -90.0, level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_upper_cabinet", memberUids = listOf(TESTER_UID), accessoryId = "upper_cabinet", posX = 0.6233, posY = 0.3911, placedBy = TESTER_DISPLAY_NAME, zone = "house", rotationDeg = -90.0, level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_range_hood", memberUids = listOf(TESTER_UID), accessoryId = "range_hood", posX = 0.6220, posY = 0.3114, placedBy = TESTER_DISPLAY_NAME, zone = "house", rotationDeg = -90.0, level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_bookshelf", memberUids = listOf(TESTER_UID), accessoryId = "bookshelf", posX = 0.1700, posY = 0.4136, placedBy = TESTER_DISPLAY_NAME, zone = "house", rotationDeg = 90.0, level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_kitchen_chair", memberUids = listOf(TESTER_UID), accessoryId = "kitchen_chair", posX = 0.555, posY = 0.3875, placedBy = TESTER_DISPLAY_NAME, zone = "house", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_light_switch", memberUids = listOf(TESTER_UID), accessoryId = "light_switch", posX = 0.4267, posY = 0.2821, placedBy = TESTER_DISPLAY_NAME, zone = "house", level = 1L, createdAt = now, updatedAt = now),
            // North Hallway Stair Wing — U-turn switchback stairs ascending to Floor 2 without blocking doors
            GardenDecor(
                id = "test_u_turn_stairs",
                memberUids = listOf(TESTER_UID),
                accessoryId = "u_turn_stairs",
                posX = (-4.20 / 30.0) + 0.5,
                posY = (-11.35 / 28.0) + 0.5,
                placedBy = TESTER_DISPLAY_NAME,
                zone = "house",
                rotationDeg = 0.0,
                level = 1L,
                createdAt = now,
                updatedAt = now
            ),
            // Barn (X[5.8..12.2], Z[-9.8..-3.2]) + corner feed & water bowls for all pets
            GardenDecor(id = "test_hay", memberUids = listOf(TESTER_UID), accessoryId = "hay_bale", posX = 0.870, posY = 0.195, placedBy = TESTER_DISPLAY_NAME, zone = "barn", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_trough", memberUids = listOf(TESTER_UID), accessoryId = "water_trough", posX = 0.770, posY = 0.320, placedBy = TESTER_DISPLAY_NAME, zone = "barn", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_feed_bowl", memberUids = listOf(TESTER_UID), accessoryId = "corner_feed_bowl", posX = 0.855, posY = 0.345, placedBy = TESTER_DISPLAY_NAME, zone = "barn", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_water_bowl", memberUids = listOf(TESTER_UID), accessoryId = "corner_water_bowl", posX = 0.888, posY = 0.345, placedBy = TESTER_DISPLAY_NAME, zone = "barn", level = 1L, createdAt = now, updatedAt = now),
            // Standard Garden Water Barrel near cottage porch + Woodshed near side forest grove
            GardenDecor(id = "test_garden_barrel", memberUids = listOf(TESTER_UID), accessoryId = "garden_water_barrel", posX = 0.562, posY = 0.468, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_woodshed", memberUids = listOf(TESTER_UID), accessoryId = "woodshed", posX = 0.088, posY = 0.565, placedBy = TESTER_DISPLAY_NAME, zone = "garden", rotationDeg = 90.0, level = 1L, createdAt = now, updatedAt = now),
            // Garden — ripe fruiting apple & orange trees (G4 Part 2b GLB lifecycle)
            GardenDecor(
                id = "test_tree_apple",
                memberUids = listOf(TESTER_UID),
                accessoryId = "tree_apple",
                posX = 0.162,
                posY = 0.658,
                placedBy = TESTER_DISPLAY_NAME,
                zone = "garden",
                level = 1L,
                plantedAt = matureTreeTime,
                createdAt = matureTreeTime,
                updatedAt = now
            ),
            GardenDecor(
                id = "test_tree_orange",
                memberUids = listOf(TESTER_UID),
                accessoryId = "tree_orange",
                posX = 0.930,
                posY = 0.530,
                placedBy = TESTER_DISPLAY_NAME,
                zone = "garden",
                level = 1L,
                plantedAt = matureTreeTime,
                createdAt = matureTreeTime,
                updatedAt = now
            ),
            // Garden — 1 of each non-tree prop
            GardenDecor(id = "test_sprinkler", memberUids = listOf(TESTER_UID), accessoryId = "sprinkler", posX = 0.746, posY = 0.658, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_lantern", memberUids = listOf(TESTER_UID), accessoryId = "lantern", posX = 0.404, posY = 0.478, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_bench", memberUids = listOf(TESTER_UID), accessoryId = "bench", posX = 0.177, posY = 0.515, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_birdbath", memberUids = listOf(TESTER_UID), accessoryId = "birdbath", posX = 0.800, posY = 0.550, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_fairy_lights", memberUids = listOf(TESTER_UID), accessoryId = "fairy_lights", posX = 0.620, posY = 0.472, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_ceramic_pot", memberUids = listOf(TESTER_UID), accessoryId = "ceramic_pot", posX = 0.285, posY = 0.478, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_anadolu_amphora", memberUids = listOf(TESTER_UID), accessoryId = "anadolu_amphora", posX = 0.322, posY = 0.486, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_fence", memberUids = listOf(TESTER_UID), accessoryId = "fence", posX = 0.085, posY = 0.842, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_blossom_bush", memberUids = listOf(TESTER_UID), accessoryId = "blossom_bush", posX = 0.869, posY = 0.592, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_wishing_well", memberUids = listOf(TESTER_UID), accessoryId = "wishing_well", posX = 0.090, posY = 0.875, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_wheelbarrow", memberUids = listOf(TESTER_UID), accessoryId = "wheelbarrow", posX = 0.192, posY = 0.817, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            // G4 Nature Pack (CC0 3D models) — one of each along the garden edges and open lawn
            GardenDecor(id = "test_maple_tree", memberUids = listOf(TESTER_UID), accessoryId = "maple_tree", posX = 0.935, posY = 0.655, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_birch_tree", memberUids = listOf(TESTER_UID), accessoryId = "birch_tree", posX = 0.045, posY = 0.700, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_dead_tree", memberUids = listOf(TESTER_UID), accessoryId = "dead_tree", posX = 0.640, posY = 0.930, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_flowering_bush", memberUids = listOf(TESTER_UID), accessoryId = "flowering_bush", posX = 0.335, posY = 0.545, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_leafy_bush", memberUids = listOf(TESTER_UID), accessoryId = "leafy_bush", posX = 0.700, posY = 0.550, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_wildflower_clump", memberUids = listOf(TESTER_UID), accessoryId = "wildflower_clump", posX = 0.270, posY = 0.610, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_grass_tuft", memberUids = listOf(TESTER_UID), accessoryId = "grass_tuft", posX = 0.440, posY = 0.600, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            // G4 Part 2a: Stylized Nature MegaKit (CC0 3D models)
            GardenDecor(id = "test_common_tree_3", memberUids = listOf(TESTER_UID), accessoryId = "common_tree_3", posX = 0.285, posY = 0.895, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_pine_tree_1", memberUids = listOf(TESTER_UID), accessoryId = "pine_tree_1", posX = 0.725, posY = 0.935, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_pine_tree_5", memberUids = listOf(TESTER_UID), accessoryId = "pine_tree_5", posX = 0.060, posY = 0.935, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_twisted_tree_3", memberUids = listOf(TESTER_UID), accessoryId = "twisted_tree_3", posX = 0.520, posY = 0.905, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_bush_common", memberUids = listOf(TESTER_UID), accessoryId = "bush_common", posX = 0.230, posY = 0.680, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_bush_common_flowers", memberUids = listOf(TESTER_UID), accessoryId = "bush_common_flowers", posX = 0.785, posY = 0.680, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_flower_3_group", memberUids = listOf(TESTER_UID), accessoryId = "flower_3_group", posX = 0.380, posY = 0.630, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_flower_4_group", memberUids = listOf(TESTER_UID), accessoryId = "flower_4_group", posX = 0.415, posY = 0.665, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_clover_1", memberUids = listOf(TESTER_UID), accessoryId = "clover_1", posX = 0.475, posY = 0.640, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_fern_1", memberUids = listOf(TESTER_UID), accessoryId = "fern_1", posX = 0.745, posY = 0.715, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_grass_wispy_tall", memberUids = listOf(TESTER_UID), accessoryId = "grass_wispy_tall", posX = 0.585, posY = 0.675, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_plant_1", memberUids = listOf(TESTER_UID), accessoryId = "plant_1", posX = 0.635, posY = 0.650, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_rock_medium_1", memberUids = listOf(TESTER_UID), accessoryId = "rock_medium_1", posX = 0.725, posY = 0.800, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_rock_medium_2", memberUids = listOf(TESTER_UID), accessoryId = "rock_medium_2", posX = 0.710, posY = 0.855, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_rock_medium_3", memberUids = listOf(TESTER_UID), accessoryId = "rock_medium_3", posX = 0.615, posY = 0.835, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_pebble_round_1", memberUids = listOf(TESTER_UID), accessoryId = "pebble_round_1", posX = 0.555, posY = 0.765, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_pebble_square_1", memberUids = listOf(TESTER_UID), accessoryId = "pebble_square_1", posX = 0.585, posY = 0.785, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_rock_path_round_small_1", memberUids = listOf(TESTER_UID), accessoryId = "rock_path_round_small_1", posX = 0.495, posY = 0.720, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_rock_path_square_small_2", memberUids = listOf(TESTER_UID), accessoryId = "rock_path_square_small_2", posX = 0.525, posY = 0.755, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_rock_path_square_wide", memberUids = listOf(TESTER_UID), accessoryId = "rock_path_square_wide", posX = 0.440, posY = 0.770, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_mushroom_common", memberUids = listOf(TESTER_UID), accessoryId = "mushroom_common", posX = 0.340, posY = 0.855, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_mushroom_laetiporus", memberUids = listOf(TESTER_UID), accessoryId = "mushroom_laetiporus", posX = 0.895, posY = 0.665, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_common_tree_5", memberUids = listOf(TESTER_UID), accessoryId = "common_tree_5", posX = 0.165, posY = 0.925, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_dead_tree_1", memberUids = listOf(TESTER_UID), accessoryId = "dead_tree_1", posX = 0.590, posY = 0.935, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_grass_common_tall", memberUids = listOf(TESTER_UID), accessoryId = "grass_common_tall", posX = 0.610, posY = 0.710, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now),
            GardenDecor(id = "test_pebble_round_4", memberUids = listOf(TESTER_UID), accessoryId = "pebble_round_4", posX = 0.540, posY = 0.790, placedBy = TESTER_DISPLAY_NAME, zone = "garden", level = 1L, createdAt = now, updatedAt = now)
        ).map { HouseStarterLayout.applyToSeed(it) }
    }

    /**
     * Exactly 1 cat, 1 dog, and 1 horse.
     */
    fun createPets(nowMs: Long = System.currentTimeMillis()): List<GardenPet> {
        val now = Timestamp(Date(nowMs))
        return listOf(
            GardenPet(
                id = "test_pet_cat",
                memberUids = listOf(TESTER_UID),
                ownerUid = TESTER_UID,
                species = "cat",
                colorVariant = "ginger",
                name = "Tekir",
                zone = "house",
                posX = 0.25,
                posY = 0.35,
                mood = "happy",
                level = 1L,
                energy = 32L,
                thirst = 76L,
                hygiene = 88L,
                routineState = "sleep",
                createdAt = now,
                updatedAt = now
            ),
            GardenPet(
                id = "test_pet_dog",
                memberUids = listOf(TESTER_UID),
                ownerUid = TESTER_UID,
                species = "dog",
                colorVariant = "golden",
                name = "Pati",
                zone = "garden",
                posX = 0.69,
                posY = 0.56,
                mood = "happy",
                level = 1L,
                energy = 82L,
                thirst = 34L,
                hygiene = 54L,
                routineState = "drink",
                needsClean = true,
                messPosX = 0.72,
                messPosY = 0.63,
                createdAt = now,
                updatedAt = now
            ),
            GardenPet(
                id = "test_pet_horse",
                memberUids = listOf(TESTER_UID),
                ownerUid = TESTER_UID,
                species = "horse",
                colorVariant = "bay",
                name = "Rüzgar",
                zone = "barn",
                posX = 0.81,
                posY = 0.32,
                mood = "happy",
                level = 1L,
                energy = 88L,
                thirst = 82L,
                hygiene = 90L,
                routineState = "wander",
                lastFedAt = now,
                lastWateredAt = now,
                lastCleanedAt = now,
                nextPoopAt = Timestamp(Date(nowMs + 20L * 60L * 60L * 1000L)),
                createdAt = now,
                updatedAt = now
            ),
            GardenPet(
                id = "test_pet_chicken",
                memberUids = listOf(TESTER_UID),
                ownerUid = TESTER_UID,
                species = "chicken",
                colorVariant = "white",
                name = "Pamuk",
                zone = "garden",
                posX = 0.74,
                posY = 0.60,
                mood = "happy",
                level = 1L,
                energy = 86L,
                thirst = 80L,
                hygiene = 92L,
                routineState = "wander",
                lastFedAt = now,
                lastWateredAt = now,
                lastCleanedAt = now,
                nextPoopAt = Timestamp(Date(nowMs + 20L * 60L * 60L * 1000L)),
                createdAt = now,
                updatedAt = now
            ),
            GardenPet(
                id = "test_pet_sheep",
                memberUids = listOf(TESTER_UID),
                ownerUid = TESTER_UID,
                species = "sheep",
                colorVariant = "cream",
                name = "Bulut",
                zone = "garden",
                posX = 0.853,
                posY = 0.796,
                mood = "happy",
                level = 1L,
                energy = 84L,
                thirst = 78L,
                hygiene = 90L,
                routineState = "wander",
                lastFedAt = now,
                lastWateredAt = now,
                lastCleanedAt = now,
                nextPoopAt = Timestamp(Date(nowMs + 20L * 60L * 60L * 1000L)),
                createdAt = now,
                updatedAt = now
            ),
            GardenPet(
                id = "test_pet_sheep_2",
                memberUids = listOf(TESTER_UID),
                ownerUid = TESTER_UID,
                species = "sheep",
                colorVariant = "cream",
                name = "Yünlü",
                zone = "garden",
                posX = 0.897,
                posY = 0.850,
                mood = "happy",
                level = 1L,
                energy = 82L,
                thirst = 76L,
                hygiene = 92L,
                routineState = "wander",
                lastFedAt = now,
                lastWateredAt = now,
                lastCleanedAt = now,
                nextPoopAt = Timestamp(Date(nowMs + 20L * 60L * 60L * 1000L)),
                createdAt = now,
                updatedAt = now
            )
        )
    }

    /**
     * A few plots across soil and growth states (tilled, fertile, sprout, budding, ripe harvest).
     * Remaining slots stay grass so digging with the pickaxe is immediately testable.
     */
    fun createPlots(nowMs: Long = System.currentTimeMillis()): List<GardenPlot> {
        val now = Timestamp(Date(nowMs))
        val twoHoursAgo = Timestamp(Date(nowMs - 2L * 60L * 60L * 1000L))
        return listOf(
            GardenPlot(
                id = "slot_102",
                memberUids = listOf(TESTER_UID),
                slotIndex = 102L,
                soilState = "tilled",
                hydration = 30L,
                createdAt = now,
                updatedAt = now
            ),
            GardenPlot(
                id = "slot_103",
                memberUids = listOf(TESTER_UID),
                slotIndex = 103L,
                soilState = "fertile",
                hydration = 55L,
                createdAt = now,
                updatedAt = now
            ),
            GardenPlot(
                id = "slot_104",
                memberUids = listOf(TESTER_UID),
                slotIndex = 104L,
                soilState = "fertile",
                species = "lavender",
                stage = 1L,
                hydration = 85L,
                waterCount = 1L,
                plantedBy = TESTER_DISPLAY_NAME,
                lastWateredBy = TESTER_DISPLAY_NAME,
                lastWateredAt = twoHoursAgo,
                createdAt = twoHoursAgo,
                updatedAt = now
            ),
            GardenPlot(
                id = "slot_105",
                memberUids = listOf(TESTER_UID),
                slotIndex = 105L,
                soilState = "fertile",
                species = "strawberry",
                stage = 2L,
                hydration = 55L,
                waterCount = 2L,
                plantedBy = TESTER_DISPLAY_NAME,
                lastWateredBy = TESTER_DISPLAY_NAME,
                lastWateredAt = twoHoursAgo,
                createdAt = twoHoursAgo,
                updatedAt = now
            ),
            GardenPlot(
                id = "slot_106",
                memberUids = listOf(TESTER_UID),
                slotIndex = 106L,
                soilState = "fertile",
                species = "sunflower",
                stage = 3L,
                hydration = 90L,
                waterCount = 3L,
                plantedBy = TESTER_DISPLAY_NAME,
                lastWateredBy = TESTER_DISPLAY_NAME,
                lastWateredAt = now,
                createdAt = twoHoursAgo,
                updatedAt = now
            ),
            GardenPlot(
                id = "slot_107",
                memberUids = listOf(TESTER_UID),
                slotIndex = 107L,
                soilState = "fertile",
                species = "daisy",
                stage = 3L,
                hydration = 90L,
                waterCount = 3L,
                plantedBy = TESTER_DISPLAY_NAME,
                lastWateredBy = TESTER_DISPLAY_NAME,
                lastWateredAt = now,
                createdAt = twoHoursAgo,
                updatedAt = now
            ),
            // G4 Part 2b Ultimate_Crops stage showcase across farmable south lawn slots
            GardenPlot(
                id = "slot_152",
                memberUids = listOf(TESTER_UID),
                slotIndex = 152L,
                soilState = "fertile",
                species = "corn",
                stage = 3L,
                hydration = 90L,
                waterCount = 3L,
                plantedBy = TESTER_DISPLAY_NAME,
                lastWateredBy = TESTER_DISPLAY_NAME,
                lastWateredAt = now,
                createdAt = twoHoursAgo,
                updatedAt = now
            ),
            GardenPlot(
                id = "slot_154",
                memberUids = listOf(TESTER_UID),
                slotIndex = 154L,
                soilState = "fertile",
                species = "tomato",
                stage = 2L,
                hydration = 85L,
                waterCount = 2L,
                plantedBy = TESTER_DISPLAY_NAME,
                lastWateredBy = TESTER_DISPLAY_NAME,
                lastWateredAt = now,
                createdAt = twoHoursAgo,
                updatedAt = now
            ),
            GardenPlot(
                id = "slot_155",
                memberUids = listOf(TESTER_UID),
                slotIndex = 155L,
                soilState = "fertile",
                species = "pumpkin",
                stage = 3L,
                hydration = 92L,
                waterCount = 3L,
                plantedBy = TESTER_DISPLAY_NAME,
                lastWateredBy = TESTER_DISPLAY_NAME,
                lastWateredAt = now,
                createdAt = twoHoursAgo,
                updatedAt = now
            ),
            GardenPlot(
                id = "slot_161",
                memberUids = listOf(TESTER_UID),
                slotIndex = 161L,
                soilState = "tilled",
                species = "wheat",
                stage = 1L,
                hydration = 80L,
                waterCount = 1L,
                plantedBy = TESTER_DISPLAY_NAME,
                lastWateredBy = TESTER_DISPLAY_NAME,
                lastWateredAt = now,
                createdAt = twoHoursAgo,
                updatedAt = now
            )
        )
    }

    fun createAvatars(nowMs: Long = System.currentTimeMillis()): List<GardenAvatar> {
        val now = Timestamp(Date(nowMs))
        return listOf(
            GardenAvatar(
                id = TESTER_UID,
                memberUids = listOf(TESTER_UID),
                userId = TESTER_UID,
                displayName = TESTER_DISPLAY_NAME,
                avatarId = "farm_girl",
                offlineRoutine = "sleep",
                posX = 0.44,
                posY = 0.50,
                facingLeft = false,
                activeAction = "idle",
                zone = "garden",
                lastActiveAt = now,
                createdAt = now,
                updatedAt = now
            )
        )
    }
}
