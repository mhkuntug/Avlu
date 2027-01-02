package com.example

import com.example.data.model.BASE_WALLS_INIT_MARKER
import com.example.data.model.CustomRoofSpec
import com.example.data.model.FLOOR_2_KEY_PREFIX
import com.example.data.model.FarmLifeCatalog
import com.example.data.model.GardenDecor
import com.example.data.model.HouseFloorOverride
import com.example.data.model.HouseWallSegment
import com.example.data.model.ModelCustomSpec
import com.example.data.model.TesterGardenSeed
import com.example.data.model.WallOpening
import com.example.data.model.cycleHouseFloor
import com.example.data.model.floorLevel
import com.example.data.model.floorTileKey
import com.example.data.model.isStairProp
import com.example.data.model.parseFloorTileKey
import com.example.data.model.withFloor
import com.example.ui.farm3d.Farm3DWorld
import com.example.ui.farm3d.WallMount
import com.example.ui.farm3d.attachDecor
import com.example.ui.farm3d.isWallMountedDecorVisible
import com.example.ui.farm3d.wallBaseY
import com.example.viewmodel.validateFloor2WallPlacement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MultiFloorTest {

    @Test
    fun backwardCompatibleEncodingPreservesFloor1AndRoundTripsFloor2() {
        val f1Wall = HouseWallSegment("w_f1", 0f, 0f, 4f, 0f, opening = "door", isExterior = true)
        val encodedF1 = f1Wall.encode()
        assertFalse(encodedF1.endsWith("|1"))
        assertEquals(1, HouseWallSegment.decode(encodedF1)!!.floor)

        val f2Wall = HouseWallSegment("w_f2", -4f, -3f, 2f, -3f, opening = "window", isExterior = true, floor = 2)
        val decodedF2Wall = HouseWallSegment.decode(f2Wall.encode())!!
        assertEquals(2, decodedF2Wall.floor)
        assertEquals("window", decodedF2Wall.effectiveOpenings.single().kind)

        val f2MultiWall = HouseWallSegment(
            id = "w_f2m", x0 = 0f, z0 = 0f, x1 = 6f, z1 = 0f,
            opening = "door", isExterior = true,
            openings = listOf(WallOpening("door", 0.3f), WallOpening("window", 0.7f, 1.4f)),
            floor = 2
        )
        val decMulti = HouseWallSegment.decode(f2MultiWall.encode())!!
        assertEquals(2, decMulti.floor)
        assertEquals(2, decMulti.effectiveOpenings.size)

        val f1Roof = CustomRoofSpec("rf1", -2f, 2f, -2f, 2f, "gable_x", "brick")
        assertFalse(f1Roof.encode().endsWith("|1"))
        val f2Roof = f1Roof.copy(floor = 2)
        assertEquals(2, CustomRoofSpec.decode(f2Roof.encode())!!.floor)

        val specF2 = ModelCustomSpec(widthScale = 1.25f, floor = 2)
        val decSpec = ModelCustomSpec.decode(specF2.encode())
        assertEquals(2, decSpec.floor)
        assertEquals(1.25f, decSpec.widthScale, 0.001f)
        assertEquals(1, ModelCustomSpec.decode("").floor)

        assertEquals("3_-4", floorTileKey(3, -4, 1))
        assertEquals("${FLOOR_2_KEY_PREFIX}3_-4", floorTileKey(3, -4, 2))
        assertEquals(1, parseFloorTileKey("3_-4")!!.floor)
        val parsedF2 = parseFloorTileKey("${FLOOR_2_KEY_PREFIX}3_-4")!!
        assertEquals(2, parsedF2.floor)
        assertEquals(3, parsedF2.gx)
        assertEquals(-4, parsedF2.gz)
    }

    @Test
    fun builtFloorCountDetectsFloor1VsFloor2SlabsWallsAndDecor() {
        assertEquals(1, Farm3DWorld.builtFloorCount(mapOf("0_0" to "oak"), emptyList(), emptyList()))
        assertEquals(
            2,
            Farm3DWorld.builtFloorCount(mapOf(floorTileKey(0, 0, 2) to "oak"), emptyList(), emptyList())
        )
        val f2Wall = HouseWallSegment("w_up", 0f, 0f, 3f, 0f, floor = 2).encode()
        assertEquals(2, Farm3DWorld.builtFloorCount(emptyMap(), listOf(f2Wall), emptyList()))
        val f2Decor = GardenDecor(id = "d_up", accessoryId = "cozy_sofa").withFloor(2)
        assertEquals(2, f2Decor.floorLevel)
        assertEquals(2, Farm3DWorld.builtFloorCount(emptyMap(), emptyList(), listOf(f2Decor)))
    }

    @Test
    fun stairOpeningCellsAndHeightInterpolationWorkForStairsAndLadders() {
        val stairs = GardenDecor(
            id = "st1",
            accessoryId = "straight_stairs",
            posX = Farm3DWorld.worldToNormX(0f),
            posY = Farm3DWorld.worldToNormY(0f),
            zone = "house"
        )
        val ladder = GardenDecor(
            id = "ld1",
            accessoryId = "climb_ladder",
            posX = Farm3DWorld.worldToNormX(4.5f),
            posY = Farm3DWorld.worldToNormY(2.5f),
            zone = "garden"
        )
        assertTrue(isStairProp("straight_stairs"))
        assertTrue(isStairProp("climb_ladder"))

        val cutouts = Farm3DWorld.stairOpeningCells(listOf(stairs, ladder), hox = 0f, hoz = 0f)
        assertTrue("Ladder cutout cell (4, 2) should be carved", (4 to 2) in cutouts)
        assertTrue("Straight stairs should carve floor-2 opening cells", cutouts.size >= 2)

        val ep = Farm3DWorld.stairEndpoints(stairs, hox = 0f, hoz = 0f)!!
        val yLow = Farm3DWorld.stairHeightAt(ep.stairStartX, ep.stairStartZ, listOf(ep))!!
        val yMid = Farm3DWorld.stairHeightAt((ep.stairStartX + ep.stairEndX) * 0.5f, (ep.stairStartZ + ep.stairEndZ) * 0.5f, listOf(ep))!!
        val yHigh = Farm3DWorld.stairHeightAt(ep.stairEndX, ep.stairEndZ, listOf(ep))!!
        assertEquals(Farm3DWorld.HOUSE_FLOOR_Y, yLow, 0.05f)
        assertEquals(Farm3DWorld.HOUSE_FLOOR_Y + Farm3DWorld.WALL_HEIGHT * 0.5f, yMid, 0.05f)
        assertEquals(Farm3DWorld.HOUSE_FLOOR_Y + Farm3DWorld.WALL_HEIGHT, yHigh, 0.05f)
    }

    @Test
    fun twoFloorPathfindingRequiresStairOrLadderAndConnectsFloors() {
        val noStairPath = Farm3DWorld.findPathTwoFloors(
            startX = -2f, startZ = 2f, startFloor = 1,
            endX = -2f, endZ = 0f, endFloor = 2,
            floor1ExtraWalls = emptyList(),
            floor2Walls = emptyList(),
            decorItems = emptyList()
        )
        assertNull("Path to floor 2 must be null without stairs or ladder", noStairPath)

        val stair = GardenDecor(
            id = "st_main",
            accessoryId = "straight_stairs",
            posX = Farm3DWorld.worldToNormX(-1.5f),
            posY = Farm3DWorld.worldToNormY(1.0f),
            zone = "house"
        )
        val upPath = Farm3DWorld.findPathTwoFloors(
            startX = -2.5f, startZ = 3.0f, startFloor = 1,
            endX = -1.5f, endZ = -1.0f, endFloor = 2,
            floor1ExtraWalls = emptyList(),
            floor2Walls = emptyList(),
            decorItems = listOf(stair)
        )
        assertNotNull(upPath)
        assertTrue(upPath!!.any { it.stairKind == "straight_stairs" && it.isClimbingUp && it.floor == 2 })

        val ladder = GardenDecor(
            id = "ld_custom",
            accessoryId = "climb_ladder",
            posX = Farm3DWorld.worldToNormX(6.5f),
            posY = Farm3DWorld.worldToNormY(4.5f),
            zone = "garden"
        )
        val downPath = Farm3DWorld.findPathTwoFloors(
            startX = 7.0f, startZ = 3.5f, startFloor = 2,
            endX = 6.5f, endZ = 6.0f, endFloor = 1,
            floor1ExtraWalls = emptyList(),
            floor2Walls = emptyList(),
            decorItems = listOf(ladder)
        )
        assertNotNull(downPath)
        assertTrue(downPath!!.any { it.stairKind == "climb_ladder" && !it.isClimbingUp && it.floor == 1 })
    }

    @Test
    fun floor2WallValidationAndMountedDecorHeightAndCutawayWork() {
        val floors = mapOf(
            floorTileKey(4, 2, 2) to "oak",
            floorTileKey(5, 2, 2) to "oak",
            floorTileKey(4, 3, 2) to "oak",
            floorTileKey(5, 3, 2) to "oak"
        )
        assertTrue(validateFloor2WallPlacement(4f, 2f, 6f, 2f, floors).valid)
        assertFalse(validateFloor2WallPlacement(10f, 10f, 12f, 10f, floors).valid)

        val f2Wall = HouseWallSegment("w_f2_wall", 4f, 2f, 6f, 2f, isExterior = true, floor = 2)
        assertEquals(Farm3DWorld.WALL_HEIGHT, wallBaseY(f2Wall.id, f2Wall.floor), 0.001f)
        val mounted = attachDecor(GardenDecor(accessoryId = "wall_art_landscape"), f2Wall, 0.5f, 1, 1.5f)
        assertNotNull(mounted)
        assertEquals(2, mounted!!.floorLevel)
        assertNotNull(WallMount.decode(mounted.wallMount))

        val heightsOpen = Farm3DWorld.customCutawayHeights(listOf(f2Wall), "open", 0f)
        assertFalse(
            isWallMountedDecorVisible(
                accessoryId = mounted.accessoryId,
                wx = Farm3DWorld.normToWorldX(mounted.posX),
                wz = Farm3DWorld.normToWorldZ(mounted.posY),
                wallsWithHeight = listOf(f2Wall to (heightsOpen[f2Wall.id] ?: 0.18f)),
                roofMode = "open",
                wallMountRaw = mounted.wallMount
            )
        )
    }

    @Test
    fun floorCycleWrapsWithWarningOnFloor1AndFloor2() {
        val oneFloorRoof = cycleHouseFloor(currentFloor = 1, builtFloors = 1)
        assertEquals(2, oneFloorRoof.nextFloor)
        assertTrue(oneFloorRoof.showRoof)

        val wrap = cycleHouseFloor(currentFloor = 2, builtFloors = 2)
        assertEquals(1, wrap.nextFloor)
        assertFalse(wrap.showRoof)
        assertEquals("3. kat yok.", wrap.warning)
    }

    @Test
    fun testerGardenHasExpandedStairWingAndReachableSecondFloor() {
        val chat = TesterGardenSeed.createChat()
        val decor = TesterGardenSeed.createDecor()

        assertEquals(2, Farm3DWorld.builtFloorCount(chat.houseFloorsData, chat.houseWallsData, decor))

        val decodedWalls = chat.houseWallsData
            .filter { it != BASE_WALLS_INIT_MARKER }
            .mapNotNull { HouseWallSegment.decode(it) }
        val connectedF1Ids = Farm3DWorld.houseConnectedFloor1WallIds(decodedWalls, hox = 0f, hoz = 0f)
        assertTrue("w_test_stair_north" in connectedF1Ids)
        assertTrue("w_test_stair_west" in connectedF1Ids)
        assertTrue("w_test_stair_east" in connectedF1Ids)

        val floorOverrides = chat.houseFloorsData.mapNotNull { (k, style) ->
            parseFloorTileKey(k)?.let { parsed ->
                HouseFloorOverride(parsed.gx, parsed.gz, style, parsed.floor)
            }
        }
        val houseF2Cells = Farm3DWorld.houseElevatedFloor2Cells(floorOverrides, hox = 0f, hoz = 0f)
        assertTrue("Wing F2 cell (-5, -13) should align to house height", (-5 to -13) in houseF2Cells)
        assertTrue("Main house F2 cell (0, -5) should be in house F2 set", (0 to -5) in houseF2Cells)

        val cutouts = Farm3DWorld.stairOpeningCells(decor, hox = 0f, hoz = 0f)
        assertTrue((-5 to -12) in cutouts && (-4 to -12) in cutouts)
        assertFalse("Top hallway landing (-4, -10) must remain solid on Floor 2", (-4 to -10) in cutouts)
        assertFalse("Hallway cell (-5, -10) must remain solid on Floor 2", (-5 to -10) in cutouts)

        val stairDecor = decor.firstOrNull { it.id == "test_u_turn_stairs" }
        assertNotNull(stairDecor)
        assertEquals("u_turn_stairs", stairDecor!!.accessoryId)

        val f1WallBoxes = Farm3DWorld.customWallsToBoxes(decodedWalls.filter { it.floor == 1 })
        val upPath = Farm3DWorld.findPathTwoFloors(
            startX = -6.5f,
            startZ = -3.7f,
            startFloor = 1,
            endX = -4.5f,
            endZ = -5.5f,
            endFloor = 2,
            floor1ExtraWalls = f1WallBoxes,
            floor2Walls = emptyList(),
            floor1BaseWallsOverride = Farm3DWorld.staticNonHouseWalls,
            decorItems = decor,
            hox = 0f,
            hoz = 0f
        )
        assertNotNull("Avatar in living room should reach Floor 2 via back hallway test_u_turn_stairs", upPath)
        assertTrue(upPath!!.any { it.stairDecorId == "test_u_turn_stairs" && it.stairKind == "u_turn_stairs" && it.isClimbingUp && it.floor == 2 })
        assertTrue(upPath.count { it.stairKind == "u_turn_stairs" } == 3)
    }

    @Test
    fun uTurnStairsCatalogHalfLandingHeightAndClosedRoofFullWallsWork() {
        assertTrue(isStairProp("u_turn_stairs"))
        assertTrue(FarmLifeCatalog.placeableProps.any { it.id == "u_turn_stairs" && it.category == "house" })

        val uStair = GardenDecor(
            id = "u_cat_1",
            accessoryId = "u_turn_stairs",
            posX = Farm3DWorld.worldToNormX(-4.20f),
            posY = Farm3DWorld.worldToNormY(-11.35f),
            zone = "house"
        )
        val ep = Farm3DWorld.stairEndpoints(uStair, hox = 0f, hoz = 0f)!!
        assertEquals(ep.bottomZ, ep.topZ, 0.01f)
        assertTrue("Bottom & top entry must sit north of Z=-9.15 bedroom doorframes", ep.bottomZ < -9.4f)

        val yBottom = Farm3DWorld.stairHeightAt(ep.stairStartX, ep.stairStartZ, listOf(ep))!!
        val yLanding = Farm3DWorld.stairHeightAt(ep.landingStartX, ep.landingStartZ, listOf(ep))!!
        val yLandingTurn = Farm3DWorld.stairHeightAt(ep.landingEndX, ep.landingEndZ, listOf(ep))!!
        val yTop = Farm3DWorld.stairHeightAt(ep.stairEndX, ep.stairEndZ, listOf(ep))!!
        assertEquals(Farm3DWorld.HOUSE_FLOOR_Y, yBottom, 0.05f)
        assertEquals(Farm3DWorld.HOUSE_FLOOR_Y + Farm3DWorld.WALL_HEIGHT * 0.5f, yLanding, 0.05f)
        assertEquals(Farm3DWorld.HOUSE_FLOOR_Y + Farm3DWorld.WALL_HEIGHT * 0.5f, yLandingTurn, 0.05f)
        assertEquals(Farm3DWorld.HOUSE_FLOOR_Y + Farm3DWorld.WALL_HEIGHT, yTop, 0.05f)

        val decodedWalls = TesterGardenSeed.createChat().houseWallsData
            .filter { it != BASE_WALLS_INIT_MARKER }
            .mapNotNull { HouseWallSegment.decode(it) }
        val structuralWalls = decodedWalls.filterNot { it.isOutdoorBarrier }
        for (yaw in floatArrayOf(0f, 45f, 135f, 225f, 315f)) {
            val closedHeights = Farm3DWorld.customCutawayHeights(structuralWalls, "closed", yaw)
            for (wall in structuralWalls) {
                assertEquals(
                    "Closed roof mode must keep full height for wall ${wall.id} at yaw $yaw",
                    Farm3DWorld.WALL_HEIGHT,
                    closedHeights[wall.id] ?: 0f,
                    0.001f
                )
            }
        }
    }

    @Test
    fun floor2CustomWallElevationDecorZonesAndWalkingWork() {
        val chat = TesterGardenSeed.createChat()
        val floorOverrides = chat.houseFloorsData.mapNotNull { (k, style) ->
            parseFloorTileKey(k)?.let { parsed ->
                HouseFloorOverride(parsed.gx, parsed.gz, style, parsed.floor)
            }
        }
        val prevActiveF2 = Farm3DWorld.activeHouseF2Cells
        val prevConcrete = Farm3DWorld.activeConcreteCells
        try {
            val houseF2Cells = Farm3DWorld.houseElevatedFloor2Cells(floorOverrides, hox = 0f, hoz = 0f)
            Farm3DWorld.activeHouseF2Cells = houseF2Cells
            Farm3DWorld.activeConcreteCells = setOf(8 to 4, 8 to 5, 9 to 4, 9 to 5)

            // House-elevated custom Floor-2 wall on the north wing uses HOUSE_FLOOR_Y + WALL_HEIGHT
            val wingF2Wall = HouseWallSegment("cw_f2_wing", -5.2f, -12.6f, -3.2f, -12.6f, isExterior = true, floor = 2)
            assertEquals(Farm3DWorld.HOUSE_FLOOR_Y + Farm3DWorld.WALL_HEIGHT, wallBaseY(wingF2Wall), 0.001f)

            val mountedF2Art = attachDecor(GardenDecor(accessoryId = "wall_art_landscape"), wingF2Wall, 0.5f, 1, 1.5f)!!
            assertEquals(2, mountedF2Art.floorLevel)
            assertEquals("house", mountedF2Art.zone)

            // Detached Floor-2 concrete building resolves zone="house" at Floor 2 while detached terrace resolves "garden"
            assertEquals("house", Farm3DWorld.zoneAtFloor(8.5f, 4.5f, floor = 2, hox = 0f, hoz = 0f))
            assertEquals("garden", Farm3DWorld.zoneAtFloor(-1.5f, 6.5f, floor = 2, hox = 0f, hoz = 0f))

            // Floor-2 sofa uses elevated Floor 2 surface height and walks seamlessly across Floor 2
            val f2Sofa = GardenDecor(
                id = "d_f2_sofa",
                accessoryId = "cozy_sofa",
                posX = Farm3DWorld.worldToNormX(-6.0f),
                posY = Farm3DWorld.worldToNormY(-5.5f),
                zone = "house"
            ).withFloor(2)
            assertEquals(Farm3DWorld.HOUSE_FLOOR_Y + Farm3DWorld.WALL_HEIGHT, Farm3DWorld.decorFloorY(f2Sofa, 0f, 0f), 0.001f)

            val f2Walk = Farm3DWorld.findPathTwoFloors(
                startX = -3.8f,
                startZ = -9.8f,
                startFloor = 2,
                endX = -6.0f,
                endZ = -5.5f,
                endFloor = 2,
                floor1ExtraWalls = emptyList(),
                floor2Walls = emptyList(),
                decorItems = TesterGardenSeed.createDecor()
            )
            assertNotNull(f2Walk)
            assertEquals(2, f2Walk!!.last().floor)
            assertEquals(-6.0f, f2Walk.last().x, 0.05f)
            assertEquals(-5.5f, f2Walk.last().z, 0.05f)
        } finally {
            Farm3DWorld.activeHouseF2Cells = prevActiveF2
            Farm3DWorld.activeConcreteCells = prevConcrete
        }
    }

    @Test
    fun climbLadderCutoutRectAlignsWithTrueLadderCenterAndRotation() {
        val boundaryLadder = GardenDecor(
            id = "ld_edge",
            accessoryId = "climb_ladder",
            posX = Farm3DWorld.worldToNormX(-4.02f),
            posY = Farm3DWorld.worldToNormY(-10.05f),
            rotationDeg = 0.0,
            zone = "house"
        )
        val rects = Farm3DWorld.stairLadderOpeningRects(listOf(boundaryLadder), hox = 0f, hoz = 0f)
        assertEquals(1, rects.size)
        val r = rects[0]
        // Opening must be centered horizontally on the ladder (-4.02), spanning into both cell -5 and cell -4
        assertEquals(-4.02f, (r.minX + r.maxX) * 0.5f, 0.02f)
        assertTrue("Opening must extend left of x=-4.02", r.minX < -4.35f)
        assertTrue("Opening must extend right of x=-4.02 into cell -4", r.maxX > -3.70f)
        // Rear edge stops near mounting hooks while front edge clears climber body
        assertTrue(r.minZ < -10.10f && r.minZ > -10.30f)
        assertTrue(r.maxZ > -9.60f)

        val piecesLeft = Farm3DWorld.subtractRectsFromCell(-5f, -4f, -11f, -10f, rects)
        val piecesRight = Farm3DWorld.subtractRectsFromCell(-4f, -3f, -11f, -10f, rects)
        assertTrue("Cell (-5,-11) must be split cleanly around ladder hatch", piecesLeft.isNotEmpty())
        assertTrue("Cell (-4,-11) must also be trimmed where ladder overlaps", piecesRight.isNotEmpty())
        for (p in piecesLeft + piecesRight) {
            val ox = minOf(p[1], r.maxX) - maxOf(p[0], r.minX)
            val oz = minOf(p[3], r.maxZ) - maxOf(p[2], r.minZ)
            assertTrue("Remaining slab piece must not overlap ladder cutout", ox <= 0.002f || oz <= 0.002f)
        }

        val rotatedLadder = boundaryLadder.copy(id = "ld_rot", rotationDeg = 90.0)
        val rr = Farm3DWorld.stairLadderOpeningRects(listOf(rotatedLadder), hox = 0f, hoz = 0f).single()
        assertEquals(-10.05f, (rr.minZ + rr.maxZ) * 0.5f, 0.02f)
        assertTrue("Rotated ladder should extend along +X", rr.maxX > -3.60f)
    }

    @Test
    fun stairsBelongToBuildModeAndFloor2ToFloor1GardenRoutesThroughStairs() {
        assertTrue(com.example.data.model.BuildCategory.entries.any { it == com.example.data.model.BuildCategory.STAIRS })
        assertTrue(com.example.data.model.BuildToolMode.entries.any { it == com.example.data.model.BuildToolMode.STAIRS })
        val allDecorHouseIds = FarmLifeCatalog.propsForDecorCategory("house", "all").map { it.id }.toSet()
        assertTrue("straight_stairs" !in allDecorHouseIds)
        assertTrue("u_turn_stairs" !in allDecorHouseIds)
        assertTrue("climb_ladder" !in allDecorHouseIds)

        val decor = TesterGardenSeed.createDecor()
        val downToYard = Farm3DWorld.findPathTwoFloors(
            startX = -5.5f, startZ = -6.0f, startFloor = 2,
            endX = 3.0f, endZ = 4.0f, endFloor = 1,
            floor1ExtraWalls = emptyList(),
            floor2Walls = emptyList(),
            decorItems = decor,
            hox = 0f, hoz = 0f
        )
        assertNotNull("Floor 2 -> Floor 1 garden path must use stairs", downToYard)
        val firstStairIdx = downToYard!!.indexOfFirst { it.stairKind != null }
        assertTrue("Cross-floor path must traverse stair before walking on Floor 1", firstStairIdx >= 0)
        assertTrue(downToYard.any { it.stairKind != null && !it.isClimbingUp && it.floor == 1 })
        assertEquals(1, downToYard.last().floor)
        assertEquals(3.0f, downToYard.last().x, 0.05f)
        assertEquals(4.0f, downToYard.last().z, 0.05f)
    }
}

