package com.example

import com.example.data.model.BASE_HOUSE_ROOF_ID
import com.example.data.model.GardenDecor
import com.example.data.model.HouseFloorOverride
import com.example.data.model.HouseWallSegment
import com.example.data.model.WallOpening
import com.example.data.model.WallOpeningGeometry
import com.example.data.model.withFloor
import com.example.ui.farm3d.Farm3DWorld
import com.example.ui.farm3d.FarmWallGeometry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class M1DynamicFloorHeightTest {

    @After
    fun tearDown() {
        Farm3DWorld.resetFloorHeightsToDefault()
        Farm3DWorld.activeHouseF2Cells = emptySet()
        Farm3DWorld.activeHouseOffsetX = 0f
        Farm3DWorld.activeHouseOffsetZ = 0f
    }

    @Test
    fun `default story heights preserve legacy 3_25m floor elevations`() {
        Farm3DWorld.resetFloorHeightsToDefault()
        assertEquals(Farm3DWorld.HOUSE_FLOOR_Y, Farm3DWorld.floorBaseY(1, true), 1e-4f)
        assertEquals(0f, Farm3DWorld.floorBaseY(1, false), 1e-4f)
        assertEquals(Farm3DWorld.HOUSE_FLOOR_Y + WallOpeningGeometry.WALL_HEIGHT, Farm3DWorld.floorBaseY(2, true), 1e-4f)
        assertEquals(WallOpeningGeometry.WALL_HEIGHT, Farm3DWorld.floorBaseY(2, false), 1e-4f)
    }

    @Test
    fun `raising and lowering house floor 1 shifts floor 2 stairs and roof without affecting detached building`() {
        val houseF1 = listOf(
            HouseWallSegment("hw_south", -6f, -1.6f, 4f, -1.6f, floor = 1, height = 3.75f),
            HouseWallSegment("hw_north", -6f, -10.6f, 4f, -10.6f, floor = 1, height = 3.75f)
        )
        val detachedWalls = listOf(
            HouseWallSegment("cw_annex_1", 6f, 3f, 10f, 3f, floor = 1, height = 3.25f),
            HouseWallSegment("cw_annex_2", 6f, 7f, 10f, 7f, floor = 1, height = 3.25f)
        )
        val floor2Overrides = listOf(
            HouseFloorOverride(gx = -2, gz = -5, styleId = "oak_plank", floor = 2),
            HouseFloorOverride(gx = 7, gz = 4, styleId = "oak_plank", floor = 2)
        )
        val wallsRaised = houseF1 + detachedWalls
        Farm3DWorld.syncFloorHeights(wallsRaised, floor2Overrides, hox = 0f, hoz = 0f)

        // House shifts up by +0.50 m
        assertEquals(3.75f, Farm3DWorld.activeHouseFloor1Height, 1e-4f)
        assertEquals(Farm3DWorld.HOUSE_FLOOR_Y + 3.75f, Farm3DWorld.floorBaseY(2, true), 1e-4f)
        val houseRoofY = Farm3DWorld.roofBaseYForRect(-6f, -10.6f, 4f, -1.6f, isBaseHouse = true, isFloor2 = true, walls = wallsRaised)
        assertEquals(Farm3DWorld.HOUSE_FLOOR_Y + 3.75f + 3.25f - 0.05f, houseRoofY, 1e-4f)

        // Detached building stays at 3.25 m
        assertEquals(3.25f, Farm3DWorld.floorBaseY(2, false, 7.5f, 4.5f), 1e-4f)
        val annexRoofY = Farm3DWorld.roofBaseYForRect(6f, 3f, 10f, 7f, isBaseHouse = false, isFloor2 = false, walls = wallsRaised)
        assertEquals(3.25f - 0.04f, annexRoofY, 1e-4f)

        // House stair endpoints and top step match 3.75 m
        val houseStair = GardenDecor(
            id = "st_house",
            accessoryId = "straight_stairs",
            posX = Farm3DWorld.worldToNormX(-1.0f),
            posY = Farm3DWorld.worldToNormY(-5.0f),
            zone = "house"
        ).withFloor(1)
        val ep = Farm3DWorld.stairEndpoints(houseStair, 0f, 0f)!!
        assertEquals(3.75f, ep.storyHeight, 1e-4f)
        val topY = Farm3DWorld.stairHeightAt(ep.stairEndX, ep.stairEndZ, listOf(ep))
        assertNotNull(topY)
        assertEquals(Farm3DWorld.HOUSE_FLOOR_Y + 3.75f, topY!!, 1e-3f)

        // Lower house floor 1 to 2.75 m and confirm Floor 2 + roof follow down
        val wallsLowered = houseF1.map { it.copy(height = 2.75f) } + detachedWalls
        Farm3DWorld.syncFloorHeights(wallsLowered, floor2Overrides, hox = 0f, hoz = 0f)
        assertEquals(Farm3DWorld.HOUSE_FLOOR_Y + 2.75f, Farm3DWorld.floorBaseY(2, true), 1e-4f)
        val loweredDecor = GardenDecor(
            id = "d_f2",
            accessoryId = "cozy_sofa",
            posX = Farm3DWorld.worldToNormX(-2.0f),
            posY = Farm3DWorld.worldToNormY(-5.0f),
            zone = "house"
        ).withFloor(2)
        assertEquals(Farm3DWorld.HOUSE_FLOOR_Y + 2.75f, Farm3DWorld.decorFloorY(loweredDecor, 0f, 0f), 1e-4f)
        // Detached annex still untouched
        assertEquals(3.25f, Farm3DWorld.floorBaseY(2, false, 7.5f, 4.5f), 1e-4f)
    }

    @Test
    fun `low decorative half wall does not lower story ceiling height`() {
        val houseWalls = listOf(
            HouseWallSegment("hw_north", -6f, -10.6f, 4f, -10.6f, floor = 1, height = 3.50f),
            HouseWallSegment("hw_mid_low", -2f, -6.2f, 2f, -6.2f, floor = 1, height = 1.45f)
        )
        assertTrue(FarmWallGeometry.isFullHeightWall(houseWalls[0]))
        assertFalse(FarmWallGeometry.isFullHeightWall(houseWalls[1]))

        Farm3DWorld.syncFloorHeights(houseWalls, emptyList())
        assertEquals(3.50f, Farm3DWorld.activeHouseFloor1Height, 1e-4f)
    }

    @Test
    fun `two separate detached buildings maintain independent floor heights`() {
        val walls = listOf(
            HouseWallSegment("cw_a1", -12f, 4f, -8f, 4f, floor = 1, height = 4.10f),
            HouseWallSegment("cw_a2", -12f, 7f, -8f, 7f, floor = 1, height = 4.10f),
            HouseWallSegment("cw_b1", 6f, 4f, 10f, 4f, floor = 1, height = 2.60f),
            HouseWallSegment("cw_b2", 6f, 7f, 10f, 7f, floor = 1, height = 2.60f)
        )
        val f2Cells = listOf(
            HouseFloorOverride(gx = -10, gz = 4, styleId = "oak_plank", floor = 2),
            HouseFloorOverride(gx = -10, gz = 5, styleId = "oak_plank", floor = 2),
            HouseFloorOverride(gx = -10, gz = 6, styleId = "oak_plank", floor = 2),
            HouseFloorOverride(gx = 8, gz = 4, styleId = "oak_plank", floor = 2),
            HouseFloorOverride(gx = 8, gz = 5, styleId = "oak_plank", floor = 2),
            HouseFloorOverride(gx = 8, gz = 6, styleId = "oak_plank", floor = 2)
        )
        Farm3DWorld.syncFloorHeights(walls, f2Cells)
        assertEquals(4.10f, Farm3DWorld.floorBaseY(2, false, -9.5f, 5.5f), 1e-4f)
        assertEquals(2.60f, Farm3DWorld.floorBaseY(2, false, 8.5f, 5.5f), 1e-4f)
        assertEquals(4.10f - 0.04f, Farm3DWorld.roofBaseYForRect(-12f, 4f, -8f, 7f, false, false, walls), 1e-4f)
        assertEquals(2.60f - 0.04f, Farm3DWorld.roofBaseYForRect(6f, 4f, 10f, 7f, false, false, walls), 1e-4f)
        // House roof stays on base house height
        assertEquals(Farm3DWorld.HOUSE_FLOOR_Y + 3.25f - 0.05f, Farm3DWorld.roofBaseYForRect(-6f, -10.6f, 4f, -1.6f, isBaseHouse = true, isFloor2 = false, walls = walls), 1e-4f)
    }

    @Test
    fun `fitOpeningsToWallHeight blocks too-low door wall and adjusts high window sill safely`() {
        val doorWall = HouseWallSegment(
            id = "hw_south_door",
            x0 = -6f, z0 = -1.6f, x1 = 4f, z1 = -1.6f,
            height = 3.25f
        ).withOpenings(listOf(WallOpening("door", 0.5f, 0f)))

        val blocked = FarmWallGeometry.fitOpeningsToWallHeight(doorWall, 1.65f)
        assertNotNull(blocked.blockedReason)
        assertEquals(3.25f, blocked.wall.height, 1e-4f)

        val allowed = FarmWallGeometry.fitOpeningsToWallHeight(doorWall, 2.75f)
        assertNull(allowed.blockedReason)
        assertEquals(2.75f, allowed.wall.height, 1e-4f)
        assertEquals(1, allowed.wall.effectiveOpenings.size)

        val windowWall = HouseWallSegment(
            id = "hw_east",
            x0 = 4f, z0 = -10.6f, x1 = 4f, z1 = -1.6f,
            height = 3.25f
        ).withOpenings(listOf(WallOpening("window", 0.5f, 1.50f)))

        val winFit = FarmWallGeometry.fitOpeningsToWallHeight(windowWall, 2.40f)
        assertNull(winFit.blockedReason)
        assertEquals(1, winFit.adjustedCount)
        assertTrue(winFit.wall.effectiveOpenings.first().sillHeight < 1.50f)
        assertTrue(
            winFit.wall.effectiveOpenings.first().sillHeight + WallOpeningGeometry.DEFAULT_WINDOW_HEIGHT_M <= 2.40f - WallOpeningGeometry.CEILING_CLEARANCE + 1e-3f
        )
    }
}
