package com.example

import com.example.data.model.GardenDecor
import com.example.data.model.HouseFloorOverride
import com.example.data.model.HouseWallSegment
import com.example.data.model.ModelCustomSpec
import com.example.data.model.WallOpening
import com.example.data.model.WallOpeningGeometry
import com.example.data.model.floorTileKey
import com.example.ui.farm3d.Farm3DWorld
import com.example.ui.farm3d.FarmWallGeometry
import com.example.ui.farm3d.WallMount
import com.example.ui.farm3d.inferWallMount
import com.example.ui.farm3d.wallBaseY
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WallAndFloor2RegressionTest {

    @Test
    fun houseWallSegment_heightEncodeDecode_isBackwardCompatible() {
        val standard = HouseWallSegment("w1", 0f, 0f, 4f, 0f, floor = 1)
        val decodedStd = HouseWallSegment.decode(standard.encode())
        assertNotNull(decodedStd)
        assertEquals(WallOpeningGeometry.WALL_HEIGHT, decodedStd!!.height, 0.01f)

        val tall = HouseWallSegment("w2", 0f, 0f, 4f, 0f, floor = 2, height = 3.8f)
        val decodedTall = HouseWallSegment.decode(tall.encode())
        assertNotNull(decodedTall)
        assertEquals(3.8f, decodedTall!!.height, 0.02f)
        assertEquals(2, decodedTall.floor)

        // Legacy 9-field payload without floor/height
        val legacy = "w_old|1.0|2.0|5.0|2.0|none|cream|1|"
        val decodedLegacy = HouseWallSegment.decode(legacy)
        assertNotNull(decodedLegacy)
        assertEquals(1, decodedLegacy!!.floor)
        assertEquals(WallOpeningGeometry.WALL_HEIGHT, decodedLegacy.height, 0.01f)
    }

    @Test
    fun snapWallEndpoints_snapsCornersAndInheritsConnectedHeight() {
        val existing = listOf(
            HouseWallSegment("w_base", 2f, 2f, 6f, 2f, floor = 1, height = 3.6f)
        )
        val snapped = FarmWallGeometry.snapWallEndpoints(
            x0 = 6.2f, z0 = 2.15f,
            x1 = 6.2f, z1 = 5.0f,
            existingWalls = existing,
            floor = 1
        )
        assertTrue(snapped.snappedStart)
        assertEquals(6f, snapped.x0, 0.01f)
        assertEquals(2f, snapped.z0, 0.01f)
        assertTrue("w_base" in snapped.connectedWallIds)

        val inherited = FarmWallGeometry.connectedWallHeightForNewWall(snapped, existing, floor = 1)
        assertEquals(3.6f, inherited, 0.01f)
    }

    @Test
    fun mergeCollinearWalls_mergesTouchingSegmentsAndRemapsOpenings() {
        val w1 = HouseWallSegment(
            id = "w1", x0 = 0f, z0 = 0f, x1 = 4f, z1 = 0f,
            openings = listOf(WallOpening("door", 0.5f)),
            floor = 1, height = 3.4f
        )
        val w2 = HouseWallSegment(
            id = "w2", x0 = 4f, z0 = 0f, x1 = 8f, z1 = 0f,
            openings = listOf(WallOpening("window", 0.5f)),
            floor = 1, height = WallOpeningGeometry.WALL_HEIGHT
        )
        val merged = FarmWallGeometry.mergeCollinearWalls(listOf(w1, w2), targetWallId = "w2")
        assertEquals(1, merged.size)
        val m = merged.first()
        assertEquals(0f, m.x0, 0.01f)
        assertEquals(8f, m.x1, 0.01f)
        assertEquals(3.4f, m.height, 0.01f)
        assertEquals(2, m.effectiveOpenings.size)
        val door = m.effectiveOpenings.first { it.kind == "door" }
        val win = m.effectiveOpenings.first { it.kind == "window" }
        assertEquals(0.25f, door.offset, 0.02f)
        assertEquals(0.75f, win.offset, 0.02f)
    }

    @Test
    fun extendWallEndpoint_andUpperFloorCheck_workAsExpected() {
        val wall = HouseWallSegment(
            id = "w_iso", x0 = 2f, z0 = 4f, x1 = 6f, z1 = 4f,
            openings = listOf(WallOpening("window", 0.5f)),
            floor = 1
        )
        val extended = FarmWallGeometry.extendWallEndpoint(wall, "end", 2.0f)
        assertEquals(2f, extended.x0, 0.01f)
        assertEquals(8f, extended.x1, 0.01f)
        // World center of window was at x=4.0, which is (4-2)/(8-2) = 0.333f
        assertEquals(1f / 3f, extended.effectiveOpenings.first().offset, 0.03f)

        assertFalse(FarmWallGeometry.hasUpperFloorAbove(wall, emptyMap(), listOf(wall)))
        val floorsWithUpper = mapOf(floorTileKey(3, 4, 2) to "oak")
        assertTrue(FarmWallGeometry.hasUpperFloorAbove(wall, floorsWithUpper, listOf(wall)))
    }

    @Test
    fun computeCornerJoints_findsPerpendicularIntersection() {
        val walls = listOf(
            HouseWallSegment("h", 0f, 0f, 4f, 0f, floor = 1, height = 3.2f),
            HouseWallSegment("v", 4f, 0f, 4f, 4f, floor = 1, height = 2.8f)
        )
        val joints = FarmWallGeometry.computeCornerJoints(walls, floor = 1)
        assertEquals(1, joints.size)
        assertEquals(4f, joints[0].first, 0.01f)
        assertEquals(0f, joints[0].second, 0.01f)
        assertEquals(3.2f, joints[0].third, 0.01f)
    }

    @Test
    fun floor2Cutaway_doesNotHideStandaloneInteriorWallFromEitherSide() {
        val w = HouseWallSegment("f2_int", -4f, -6f, -1f, -6f, floor = 2, height = 3.1f)
        val h0 = Farm3DWorld.customCutawayHeights(listOf(w), "cutaway", yaw = 0f)[w.id]
        val h180 = Farm3DWorld.customCutawayHeights(listOf(w), "cutaway", yaw = 180f)[w.id]
        assertNotNull(h0)
        assertNotNull(h180)
        assertTrue("Expected interior wall to stay visible at yaw=0, got $h0", h0!! >= 1.5f)
        assertTrue("Expected interior wall to stay visible at yaw=180, got $h180", h180!! >= 1.5f)
    }

    @Test
    fun clampToFloor2Walkable_keepsAvatarInsideSlabBounds() {
        val overrides = listOf(
            HouseFloorOverride(2, 2, "oak", floor = 2),
            HouseFloorOverride(3, 2, "oak", floor = 2)
        )
        assertTrue(Farm3DWorld.isWalkableOnFloor2(2.5f, 2.5f, overrides, hox = 0f, hoz = 0f))
        assertFalse(Farm3DWorld.isWalkableOnFloor2(10f, 10f, overrides, hox = 0f, hoz = 0f))
        val clamped = Farm3DWorld.clampToFloor2Walkable(10f, 10f, 0.2f, overrides, hox = 0f, hoz = 0f)
        assertTrue(Farm3DWorld.isWalkableOnFloor2(clamped.x, clamped.z, overrides, hox = 0f, hoz = 0f))
    }

    @Test
    fun inferWallMount_neverJumpsFloor1DecorToFloor2Wall() {
        val f1Wall = HouseWallSegment("w_f1", -5f, -5f, 0f, -5f, floor = 1)
        val f2Wall = HouseWallSegment("w_f2", -5f, -5f, 0f, -5f, floor = 2)
        val f1Decor = GardenDecor(
            id = "d_art",
            accessoryId = "wall_art_botanical",
            posX = Farm3DWorld.worldToNormX(-2.5f),
            posY = Farm3DWorld.worldToNormY(-4.9f),
            customSpec = ModelCustomSpec(floor = 1).encode()
        )
        val mounted = inferWallMount(f1Decor, listOf(f1Wall, f2Wall))
        assertNotNull(mounted)
        assertEquals("w_f1", WallMount.decode(mounted!!.wallMount)?.wallId)
    }

    @Test
    fun pickClosestSeatOffsetX_selectsTappedSofaCushionAndBedSide() {
        val sofa = GardenDecor(
            id = "s1",
            accessoryId = "cozy_sofa",
            posX = Farm3DWorld.worldToNormX(0f),
            posY = Farm3DWorld.worldToNormY(0f),
            rotationDeg = 0.0
        )
        val (leftX, rightX) = Farm3DWorld.cozySofaSeatOffsetsX(sofa)
        assertEquals(leftX, Farm3DWorld.pickClosestSeatOffsetX(sofa, -0.8f, 0f, rightX), 0.01f)
        assertEquals(rightX, Farm3DWorld.pickClosestSeatOffsetX(sofa, 0.8f, 0f, leftX), 0.01f)

        val bed = GardenDecor(
            id = "b1",
            accessoryId = "double_bed",
            posX = Farm3DWorld.worldToNormX(0f),
            posY = Farm3DWorld.worldToNormY(0f),
            rotationDeg = 0.0
        )
        assertEquals(-0.46f, Farm3DWorld.pickClosestSeatOffsetX(bed, -0.6f, 0f, 0.46f), 0.01f)
        assertEquals(0.46f, Farm3DWorld.pickClosestSeatOffsetX(bed, 0.6f, 0f, -0.46f), 0.01f)
    }

    @Test
    fun wallBaseY_matchesFloor2HouseElevation() {
        val f2HouseWall = HouseWallSegment("w_f2_house", -4f, -6f, -1f, -6f, floor = 2)
        val expected = Farm3DWorld.floorBaseY(2, Farm3DWorld.isPointOnHouseFloor2(-2.5f, -6f))
        assertEquals(expected, wallBaseY(f2HouseWall), 0.01f)
    }
}
