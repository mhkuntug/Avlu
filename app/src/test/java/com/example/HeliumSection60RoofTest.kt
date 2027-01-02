package com.example

import com.example.data.model.CustomRoofSpec
import com.example.data.model.HouseWallSegment
import com.example.data.model.RoofRect
import com.example.ui.farm3d.Farm3DMeshBuilder
import com.example.ui.farm3d.FarmRoofPolygon
import com.example.ui.farm3d.FarmWallTopology
import com.example.ui.farm3d.Rgba
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HeliumSection60RoofTest {

    @Test
    fun decomposeCellsToRectsReturnsMinimalRectsForLAndTShapes() {
        // L-shape: vertical wing x=[0,2], z=[0,6] + bottom wing x=[0,6], z=[4,6]
        val lCells = LinkedHashSet<Pair<Int, Int>>()
        for (z in 0 until 6) for (x in 0 until 2) lCells.add(x to z)
        for (z in 4 until 6) for (x in 2 until 6) lCells.add(x to z)
        val lRects = FarmRoofPolygon.decomposeCellsToRects(lCells)
        assertEquals("L-shape must decompose into exactly 2 rectangles", 2, lRects.size)

        // T-shape: top bar x=[0,6], z=[0,2] + center stem x=[2,4], z=[2,5]
        val tCells = LinkedHashSet<Pair<Int, Int>>()
        for (z in 0 until 2) for (x in 0 until 6) tCells.add(x to z)
        for (z in 2 until 5) for (x in 2 until 4) tCells.add(x to z)
        val tRects = FarmRoofPolygon.decomposeCellsToRects(tCells)
        assertEquals("T-shape must decompose into exactly 2 rectangles", 2, tRects.size)

        // U-shape: bottom bar + 2 side wings
        val uCells = LinkedHashSet<Pair<Int, Int>>()
        for (z in 4 until 6) for (x in 0 until 6) uCells.add(x to z)
        for (z in 0 until 4) for (x in 0 until 2) uCells.add(x to z)
        for (z in 0 until 4) for (x in 4 until 6) uCells.add(x to z)
        val uRects = FarmRoofPolygon.decomposeCellsToRects(uCells)
        assertEquals("U-shape must decompose into exactly 3 rectangles", 3, uRects.size)
        assertFalse("Courtyard recess inside U-shape must stay open", FarmRoofPolygon.isPointCovered(3f, 2f, uRects))
    }

    @Test
    fun repeatedExtendRoofEdgeCoalescesIntoSingleExtensionAndSingleMergedRoof() {
        val base = CustomRoofSpec(
            id = "rf_ext",
            minX = 0f, maxX = 6f,
            minZ = 0f, maxZ = 4f,
            style = "hip", colorId = "brick", floor = 1,
            isAutoContour = true,
            footprintRects = listOf(RoofRect(0f, 6f, 0f, 4f))
        )
        val south1 = FarmRoofPolygon.computeContourEdges(base)
            .first { it.side == FarmRoofPolygon.EdgeSide.SOUTH }
        val step1 = FarmRoofPolygon.extendRoofEdge(base, south1, 1.0f)
        assertEquals(1, step1.manualExtensionRects.size)

        val south2 = FarmRoofPolygon.computeContourEdges(step1)
            .first { it.side == FarmRoofPolygon.EdgeSide.SOUTH }
        val step2 = FarmRoofPolygon.extendRoofEdge(step1, south2, 0.8f)
        assertEquals(
            "Repeated extensions along the same edge must expand 1 rect instead of stacking strips",
            1,
            step2.manualExtensionRects.size
        )
        assertEquals(5.8f, step2.maxZ, 0.02f)

        val merged = FarmRoofPolygon.mergeAdjacentRects(step2.effectiveRects)
        assertEquals("Base + full-edge extension must render as 1 unified roof rectangle", 1, merged.size)
        assertEquals(5.8f, merged.single().maxZ, 0.02f)

        // Contour edges must also report exactly 1 arrow per outer face
        val edges = FarmRoofPolygon.computeContourEdges(step2)
        assertEquals(4, edges.size)
    }

    @Test
    fun wallTopologyIgnoresOutdoorFencesAttachedToHouseWalls() {
        val houseWithFence = listOf(
            // Closed house [0..4, 0..4]
            HouseWallSegment("w_n", 0f, 0f, 4f, 0f, floor = 1, style = "wall"),
            HouseWallSegment("w_s", 0f, 4f, 4f, 4f, floor = 1, style = "wall"),
            HouseWallSegment("w_w", 0f, 0f, 0f, 4f, floor = 1, style = "wall"),
            HouseWallSegment("w_e", 4f, 0f, 4f, 4f, floor = 1, style = "wall"),
            // Attached fenced garden [4..8, 0..4] using outdoor barrier style
            HouseWallSegment("f_n", 4f, 0f, 8f, 0f, floor = 1, style = "fence_wood"),
            HouseWallSegment("f_s", 4f, 4f, 8f, 4f, floor = 1, style = "fence_wood"),
            HouseWallSegment("f_e", 8f, 0f, 8f, 4f, floor = 1, style = "fence_gate")
        )
        val topo = FarmWallTopology.classifyFloor(houseWithFence, floor = 1, includeBaseHouseSeed = false)
        assertTrue("House interior must be enclosed", topo.isPointEnclosed(2f, 2f))
        assertFalse("Outdoor fenced yard must NOT be enclosed as roofable building space", topo.isPointEnclosed(6f, 2f))

        val rects = FarmRoofPolygon.computeAutoRoofRectsAt(houseWithFence, floor = 1, seedX = 2f, seedZ = 2f)
        assertEquals(1, rects.size)
        assertTrue("Roof must stop at the house wall x=4 and not spill over the fence", rects.single().maxX <= 4.1f)
    }

    @Test
    fun compoundHipSurfaceEliminatesTrappedLowEavesAtWingJunctions() {
        // L-shape: main bottom wing [0..8, 4..8] + left wing [0..4, 0..4]
        val lRects = listOf(
            RoofRect(0f, 8f, 4f, 8f),
            RoofRect(0f, 4f, 0f, 4f)
        )
        val surface = FarmRoofPolygon.buildCompoundHipSurface(lRects, halfOverhang = 0.35f, maxRidgeCap = 2.6f)
        assertNotNull(surface)
        surface!!

        // Interior junction seam z=4, x=2 must NOT drop to eave height (0m); it must carry full ridge height!
        val seamHeight = surface.heightAt(2.0f, 4.0f)
        val maxH = surface.maxHeight
        assertTrue("Interior seam between wings must stay elevated (no trapped low eave), got $seamHeight / $maxH", seamHeight > maxH * 0.65f)

        // Outer boundary eave must sit cleanly at base height (~0m)
        val outerNorthEdgeZ = -0.35f
        assertEquals(0f, surface.heightAt(2.0f, outerNorthEdgeZ), 0.01f)

        // No boundary segment may pass through the interior junction seam (x in (0, 4), z == 4)
        val interiorBoundaryLeak = surface.boundarySegments.any { seg ->
            seg.isHorizontal && kotlin.math.abs(seg.coord - 4.0f) < 0.05f && seg.span0 < 3.5f
        }
        assertFalse("Interior junction seam must never appear as an exposed eave boundary", interiorBoundaryLeak)

        // Mesh builder emits substantial geometry with upward-facing triangles
        val mb = Farm3DMeshBuilder()
        mb.addCompoundHipRoof(lRects, baseY = 3.2f, halfOverhang = 0.35f, maxRidgeCap = 2.6f, roofColor = Rgba.fromHex(0xB8593E))
        assertTrue("Compound hip roof must generate non-trivial unified mesh", mb.vertexCount >= 180)
    }

    @Test
    fun unequalAttachedWingConnectsSmoothlyWithoutInteriorDip() {
        // Main house [0..6, 0..6] + narrower north-east stair wing [2..5, -3..0]
        val rects = listOf(
            RoofRect(0f, 6f, 0f, 6f),
            RoofRect(2f, 5f, -3f, 0f)
        )
        val surface = FarmRoofPolygon.buildCompoundHipSurface(rects, halfOverhang = 0.35f, maxRidgeCap = 2.8f)!!
        val junctionMid = surface.heightAt(3.5f, 0.0f)
        assertTrue("Junction between main house and narrower wing must stay well above eave level, got $junctionMid", junctionMid > 0.7f)
        // Height strictly increases as we walk from the wing apex toward the main ridge
        val wingMid = surface.heightAt(3.5f, -1.5f)
        val mainCenter = surface.heightAt(3.0f, 3.0f)
        assertTrue("Main ridge ($mainCenter) must be higher than narrower wing ($wingMid)", mainCenter > wingMid)
        assertTrue("Seam ($junctionMid) must not dip below the wing ridge ($wingMid)", junctionMid >= wingMid - 0.02f)
    }
}
