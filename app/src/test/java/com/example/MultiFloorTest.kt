package com.example

import com.example.data.model.BASE_WALLS_INIT_MARKER
import com.example.data.model.CustomRoofSpec
import com.example.data.model.FLOOR_2_KEY_PREFIX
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
        assertTrue("w_test_stair_south" in connectedF1Ids)

        val floorOverrides = chat.houseFloorsData.mapNotNull { (k, style) ->
            parseFloorTileKey(k)?.let { parsed ->
                HouseFloorOverride(parsed.gx, parsed.gz, style, parsed.floor)
            }
        }
        val houseF2Cells = Farm3DWorld.houseElevatedFloor2Cells(floorOverrides, hox = 0f, hoz = 0f)
        assertTrue("Wing F2 cell (-13, -7) should align to house height", (-13 to -7) in houseF2Cells)
        assertTrue("Main house F2 cell (0, -5) should be in house F2 set", (0 to -5) in houseF2Cells)

        val cutouts = Farm3DWorld.stairOpeningCells(decor, hox = 0f, hoz = 0f)
        assertTrue((-13 to -5) in cutouts || (-12 to -5) in cutouts)
        assertFalse("Top landing (-12, -7) must remain solid on Floor 2", (-12 to -7) in cutouts)
        assertFalse("Wing corridor (-11, -5) must remain solid on Floor 2", (-11 to -5) in cutouts)

        val stairDecor = decor.firstOrNull { it.id == "test_straight_stairs" }
        assertNotNull(stairDecor)
        assertEquals("straight_stairs", stairDecor!!.accessoryId)

        val f1WallBoxes = Farm3DWorld.customWallsToBoxes(decodedWalls.filter { it.floor == 1 })
        val upPath = Farm3DWorld.findPathTwoFloors(
            startX = -6.5f,
            startZ = -3.7f,
            startFloor = 1,
            endX = -5.0f,
            endZ = -5.0f,
            endFloor = 2,
            floor1ExtraWalls = f1WallBoxes,
            floor2Walls = emptyList(),
            floor1BaseWallsOverride = Farm3DWorld.staticNonHouseWalls,
            decorItems = decor,
            hox = 0f,
            hoz = 0f
        )
        assertNotNull("Avatar in living room should reach Floor 2 via test_straight_stairs", upPath)
        assertTrue(upPath!!.any { it.stairDecorId == "test_straight_stairs" && it.stairKind == "straight_stairs" && it.isClimbingUp && it.floor == 2 })
    }
}
