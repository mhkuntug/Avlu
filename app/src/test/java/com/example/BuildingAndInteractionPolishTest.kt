package com.example

import com.example.data.model.CustomRoofSpec
import com.example.data.model.GardenDecor
import com.example.data.model.HouseWallSegment
import com.example.data.model.MAX_HOUSE_FLOORS
import com.example.data.model.ModelCustomSpec
import com.example.data.model.RoofRect
import com.example.data.model.WallOpening
import com.example.data.model.floorLevel
import com.example.data.model.floorTileKey
import com.example.data.model.parseFloorTileKey
import com.example.data.model.stairTargetFloor
import com.example.data.model.withFloor
import com.example.data.model.withStairTargetFloor
import com.example.ui.farm3d.Farm3DRenderer
import com.example.ui.farm3d.Farm3DWorld
import com.example.ui.farm3d.FarmRoofPolygon
import com.example.ui.farm3d.FarmWallGeometry
import com.example.ui.farm3d.attachCurtainToWindow
import com.example.ui.farm3d.findCurtainWindowOpening
import com.example.ui.farm3d.partitionOrphanCurtains
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BuildingAndInteractionPolishTest {

    @Test
    fun multiFloorKeys_supportUpToFiveFloorsAndStayBackwardCompatible() {
        assertEquals(5, MAX_HOUSE_FLOORS)
        assertEquals("2_-3", floorTileKey(2, -3, 1))
        assertEquals("f2_2_-3", floorTileKey(2, -3, 2))
        assertEquals("f3_4_5", floorTileKey(4, 5, 3))
        assertEquals("f4_-1_0", floorTileKey(-1, 0, 4))
        assertEquals("f5_7_-8", floorTileKey(7, -8, 5))

        for (fl in 1..5) {
            val parsed = parseFloorTileKey(floorTileKey(3, -2, fl))
            assertNotNull(parsed)
            assertEquals(fl, parsed!!.floor)
            assertEquals(3, parsed.gx)
            assertEquals(-2, parsed.gz)
        }
        assertNull(parseFloorTileKey("f6_0_0"))
    }

    @Test
    fun stairTargetFloor_roundTripsAndBfsFindsMultiFloorChain() {
        val s12 = GardenDecor(id = "s12", accessoryId = "straight_stairs", posX = 0.5, posY = 0.5, zone = "house")
            .withFloor(1)
            .withStairTargetFloor(2)
        val s24 = GardenDecor(id = "s24", accessoryId = "straight_stairs", posX = 0.56, posY = 0.5, zone = "house")
            .withFloor(2)
            .withStairTargetFloor(4)

        assertEquals(2, s12.stairTargetFloor)
        assertEquals(2, s24.floorLevel)
        assertEquals(4, s24.stairTargetFloor)
        assertEquals(4, ModelCustomSpec.decode(s24.customSpec).stairTargetFloor)

        val ep24 = Farm3DWorld.stairEndpoints(s24, 0f, 0f)
        assertNotNull(ep24)
        assertEquals(2, ep24!!.baseFloor)
        assertEquals(4, ep24.targetFloor)
        assertTrue(ep24.storyHeight > Farm3DWorld.WALL_HEIGHT * 1.5f)

        val path = Farm3DWorld.findPathTwoFloors(
            startX = 0f, startZ = 0f, startFloor = 1,
            endX = 0f, endZ = 0f, endFloor = 4,
            floor1ExtraWalls = emptyList(),
            floor2Walls = emptyList(),
            decorItems = listOf(s12, s24)
        )
        assertNotNull(path)
        assertEquals(4, path!!.last().floor)
    }

    @Test
    fun curtains_strictlyBindToWindowOpeningsAndOrphansAreRemoved() {
        val winWall = HouseWallSegment(
            id = "w_win", x0 = -2f, z0 = 0f, x1 = 2f, z1 = 0f, floor = 1,
            openings = listOf(WallOpening(kind = "window", offset = 0.5f, sillHeight = 0.9f))
        )
        val blankWall = HouseWallSegment(id = "w_blank", x0 = -2f, z0 = 4f, x1 = 2f, z1 = 4f, floor = 1)

        assertNotNull(findCurtainWindowOpening(winWall, 0.5f))
        assertNull(findCurtainWindowOpening(winWall, 0.05f))
        assertNull(findCurtainWindowOpening(blankWall, 0.5f))

        val validCurtain = attachCurtainToWindow(
            GardenDecor(id = "c_ok", accessoryId = "curtain"),
            winWall,
            winWall.effectiveOpenings.first(),
            side = 1
        )
        assertNotNull(validCurtain)

        val orphanCurtain = GardenDecor(id = "c_orphan", accessoryId = "curtain", posX = 0.5, posY = 0.5)
        val lamp = GardenDecor(id = "l1", accessoryId = "wall_sconce", posX = 0.5, posY = 0.5)
        val (kept, removed) = partitionOrphanCurtains(listOf(validCurtain!!, orphanCurtain, lamp), listOf(winWall, blankWall))
        assertEquals(setOf("c_ok", "l1"), kept.map { it.id }.toSet())
        assertEquals(listOf("c_orphan"), removed.map { it.id })
    }

    @Test
    fun intersectingWalls_propagateConnectedHeight() {
        val w1 = HouseWallSegment(id = "w1", x0 = 0f, z0 = 0f, x1 = 4f, z1 = 0f, floor = 2, height = 2.8f)
        val w2 = HouseWallSegment(id = "w2", x0 = 2f, z0 = -2f, x1 = 2f, z1 = 2f, floor = 2, height = 2.8f)
        val detached = HouseWallSegment(id = "w3", x0 = 8f, z0 = 8f, x1 = 10f, z1 = 8f, floor = 2, height = 2.8f)

        val updated = FarmWallGeometry.propagateConnectedWallHeight(listOf(w1, w2, detached), "w1", 3.4f)
        assertEquals(3.4f, updated.first { it.id == "w1" }.height, 0.01f)
        assertEquals(3.4f, updated.first { it.id == "w2" }.height, 0.01f)
        assertEquals(2.8f, updated.first { it.id == "w3" }.height, 0.01f)
    }

    @Test
    fun roofEdgeArrows_extendAndShrinkBidirectionally() {
        val roof = CustomRoofSpec(
            id = "r1", minX = 0f, maxX = 4f, minZ = 0f, maxZ = 4f, floor = 2,
            footprintRects = listOf(RoofRect(0f, 4f, 0f, 4f))
        )
        val handles = FarmRoofPolygon.buildRoofEdgeArrowHandles(roof, roofBaseY = 6.0f)
        assertTrue(handles.isNotEmpty())
        val eastEdge = handles.first { it.edge.side == FarmRoofPolygon.EdgeSide.EAST }.edge

        val extended = FarmRoofPolygon.adjustRoofEdge(roof, eastEdge, 1.5f)
        assertTrue(extended.maxX > roof.maxX + 1.0f)
        assertFalse(extended.manualExtensionRects.isEmpty())

        val eastExtEdge = FarmRoofPolygon.computeContourEdges(extended)
            .first { it.side == FarmRoofPolygon.EdgeSide.EAST && it.coord > 5.0f }
        val shrunk = FarmRoofPolygon.adjustRoofEdge(extended, eastExtEdge, -1.5f)
        assertEquals(roof.maxX, shrunk.maxX, 0.05f)
    }

    @Test
    fun upperFloorPickVisibility_includesGardenBelowSoUsersCanWalkDown() {
        val f1 = GardenDecor(id = "f1_bench", accessoryId = "bench", posX = 0.2, posY = 0.8)
        val f2 = GardenDecor(id = "f2_bed", accessoryId = "double_bed", posX = 0.5, posY = 0.5).withFloor(2)
        val f3 = GardenDecor(id = "f3_lamp", accessoryId = "floor_lamp", posX = 0.5, posY = 0.5).withFloor(3)

        val visibleOnF2 = Farm3DRenderer.visibleDecorItemsForFloorPick(listOf(f1, f2, f3), selectedFloor = 2, showingRoof = false)
        assertEquals(setOf("f1_bench", "f2_bed"), visibleOnF2.map { it.id }.toSet())
    }
}
