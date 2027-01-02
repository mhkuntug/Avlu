package com.example

import com.example.data.model.CustomRoofSpec
import com.example.data.model.HouseWallSegment
import com.example.data.model.RoofRect
import com.example.ui.farm3d.Farm3DMaterial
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
class HeliumSection61RoofPolishTest {

    @Test
    fun detailLevelRoundTripsAndDefaultsToThreeForLegacyStrings() {
        val spec1 = CustomRoofSpec(
            id = "rf_d1", minX = 0f, maxX = 6f, minZ = 0f, maxZ = 4f,
            style = "hip", colorId = "slate", floor = 1,
            isAutoContour = true, footprintRects = listOf(RoofRect(0f, 6f, 0f, 4f)),
            detailLevel = 1
        )
        val dec1 = CustomRoofSpec.decode(spec1.encode())!!
        assertEquals(1, dec1.detailLevel)

        val spec2 = spec1.copy(id = "rf_d2", detailLevel = 2)
        assertEquals(2, CustomRoofSpec.decode(spec2.encode())!!.detailLevel)

        val legacy = CustomRoofSpec.decode("rf_leg|0|6|0|4|gable_x|brick|1|1|0,6,0,4|")!!
        assertEquals(3, legacy.detailLevel)
    }

    @Test
    fun threeDetailLevelsProduceCoarseBalancedAndExactContours() {
        // 8x6 house with a narrow 1m x 1m notch at (3,0) and (4,0) — shallow 2x1 recess on north facade.
        val notchedCells = LinkedHashSet<Pair<Int, Int>>()
        for (z in 0 until 6) {
            for (x in 0 until 8) {
                if (z == 0 && (x == 3 || x == 4)) continue
                notchedCells.add(x to z)
            }
        }
        val l1 = FarmRoofPolygon.simplifyCellsForDetailLevel(notchedCells, detailLevel = 1)
        assertEquals("Level 1 must produce 1 coarse bounding rectangle", 1, l1.size)
        assertTrue(FarmRoofPolygon.isPointCovered(3.5f, 0.5f, l1))

        val l2 = FarmRoofPolygon.simplifyCellsForDetailLevel(notchedCells, detailLevel = 2)
        assertEquals("Level 2 must smooth shallow 2x1 recess into 1 rectangle", 1, l2.size)
        assertTrue(FarmRoofPolygon.isPointCovered(3.5f, 0.5f, l2))

        val l3 = FarmRoofPolygon.simplifyCellsForDetailLevel(notchedCells, detailLevel = 3)
        assertTrue("Level 3 must preserve exact notch contour with multiple rects", l3.size >= 2)
        assertFalse("Level 3 must leave the notch open", FarmRoofPolygon.isPointCovered(3.5f, 0.5f, l3))

        // Large L-shape courtyard must stay open in Level 2, but close to 1 rect in Level 1.
        val lShape = LinkedHashSet<Pair<Int, Int>>()
        for (z in 0 until 8) for (x in 0 until 4) lShape.add(x to z)
        for (z in 4 until 8) for (x in 4 until 8) lShape.add(x to z)
        assertEquals(1, FarmRoofPolygon.simplifyCellsForDetailLevel(lShape, 1).size)
        val lShapeMid = FarmRoofPolygon.simplifyCellsForDetailLevel(lShape, 2)
        assertEquals("Level 2 must preserve major L-shape wing", 2, lShapeMid.size)
        assertFalse(FarmRoofPolygon.isPointCovered(6f, 2f, lShapeMid))
    }

    @Test
    fun magneticSnappingAlignsWingEdgeAndMergesIntoSingleRoof() {
        // L-shape: bottom wing [0..8, 4..8] + top wing [0..4, 0..4]
        val roof = CustomRoofSpec(
            id = "rf_snap", minX = 0f, maxX = 8f, minZ = 0f, maxZ = 8f,
            style = "hip", colorId = "brick", floor = 1,
            isAutoContour = true,
            footprintRects = listOf(RoofRect(0f, 8f, 4f, 8f), RoofRect(0f, 4f, 0f, 4f))
        )
        val wingEast = FarmRoofPolygon.computeContourEdges(roof).first {
            it.side == FarmRoofPolygon.EdgeSide.EAST && kotlin.math.abs(it.coord - 4f) < 0.1f
        }
        // Drag near x=8 (delta = 3.72 -> raw x=7.72, within 0.45m snap tolerance of x=8.0)
        val res = FarmRoofPolygon.computeAdjustedRoofEdge(roof, wingEast, rawDeltaM = 3.72f)
        assertNotNull("Expected magnetic snap to align with x=8.0", res.snappedToCoord)
        assertEquals(8.0f, res.snappedToCoord!!, 0.01f)
        assertEquals(4.0f, res.appliedDeltaM, 0.01f)

        val merged = FarmRoofPolygon.mergeAdjacentRects(res.updatedRoof.effectiveRects)
        assertEquals("Snapped wing must merge into 1 unified rectangle", 1, merged.size)
        assertEquals(RoofRect(0f, 8f, 0f, 8f), merged.single())
    }

    @Test
    fun offsetWallCornersAreNotDroppedByEnclosedUnitCells() {
        // Room walls slightly offset inward from integer coordinates (0.28f) so corner sub-cells intersect barriers
        val offsetRoom = listOf(
            HouseWallSegment("w_n", 0.28f, 0.28f, 4.72f, 0.28f, floor = 1),
            HouseWallSegment("w_s", 0.28f, 4.72f, 4.72f, 4.72f, floor = 1),
            HouseWallSegment("w_w", 0.28f, 0.28f, 0.28f, 4.72f, floor = 1),
            HouseWallSegment("w_e", 4.72f, 0.28f, 4.72f, 4.72f, floor = 1)
        )
        val topo = FarmWallTopology.classifyFloor(offsetRoom, floor = 1, includeBaseHouseSeed = false)
        val cells = topo.enclosedUnitCells()
        assertTrue("Offset top-left corner cell (0,0) must be recovered", (0 to 0) in cells)
        assertTrue("Offset top-right corner cell (4,0) must be recovered", (4 to 0) in cells)
        assertTrue("Offset bottom-left corner cell (0,4) must be recovered", (0 to 4) in cells)
        assertTrue("Offset bottom-right corner cell (4,4) must be recovered", (4 to 4) in cells)
    }

    @Test
    fun gabledRoofPlasterWallsStayFlushWithUnderlyingWallBounds() {
        val mb = Farm3DMeshBuilder()
        val overhang = 0.525f
        // Underlying walls sit at X[0..6], Z[0..4]; roof slopes overhang out to X[-0.525..6.525], Z[-0.525..4.525].
        mb.addGabledRoof(
            cx = 3f, baseY = 3.2f, cz = 2f,
            widthX = 6f + overhang * 2f,
            depthZ = 4f + overhang * 2f,
            ridgeH = 2.0f,
            roofColor = Rgba.fromHex(0xB8593E),
            gableColor = Rgba.fromHex(0xF5EFE2),
            gableMinX = 0f,
            gableMaxX = 6f,
            gableMinZ = 0f,
            gableMaxZ = 4f
        )
        val verts = mb.copyVertexData()
        var minPlasterX = Float.POSITIVE_INFINITY
        var maxPlasterX = Float.NEGATIVE_INFINITY
        var minPlasterZ = Float.POSITIVE_INFINITY
        var maxPlasterZ = Float.NEGATIVE_INFINITY
        var minRoofX = Float.POSITIVE_INFINITY
        var maxRoofX = Float.NEGATIVE_INFINITY
        val stride = Farm3DMeshBuilder.FLOATS_PER_VERTEX
        var plasterCount = 0
        var i = 0
        while (i + stride <= verts.size) {
            val x = verts[i]
            val z = verts[i + 2]
            val mat = verts[i + 12]
            if (mat == Farm3DMaterial.PLASTER) {
                plasterCount++
                if (x < minPlasterX) minPlasterX = x
                if (x > maxPlasterX) maxPlasterX = x
                if (z < minPlasterZ) minPlasterZ = z
                if (z > maxPlasterZ) maxPlasterZ = z
            } else if (mat == Farm3DMaterial.ROOF) {
                if (x < minRoofX) minRoofX = x
                if (x > maxRoofX) maxRoofX = x
            }
            i += stride
        }
        assertTrue("Expected plaster gable wall vertices", plasterCount >= 12)
        assertEquals("West gable must sit flush at x=0", 0f, minPlasterX, 0.01f)
        assertEquals("East gable must sit flush at x=6", 6f, maxPlasterX, 0.01f)
        assertTrue("Gable wall depth must not protrude past z=0", minPlasterZ >= -0.01f)
        assertTrue("Gable wall depth must not protrude past z=4", maxPlasterZ <= 4.01f)
        assertTrue("Roof slope must still overhang past x=0", minRoofX < -0.45f)
        assertTrue("Roof slope must still overhang past x=6", maxRoofX > 6.45f)

        // Verify interior gable suppression produces zero plaster triangles
        val interiorOnly = Farm3DMeshBuilder()
        interiorOnly.addGabledRoof(
            cx = 3f, baseY = 3.2f, cz = 2f,
            widthX = 7f, depthZ = 5f, ridgeH = 2.0f,
            roofColor = Rgba.fromHex(0xB8593E),
            gableColor = Rgba.fromHex(0xF5EFE2),
            showWestGable = false,
            showEastGable = false
        )
        val iverts = interiorOnly.copyVertexData()
        var hiddenPlaster = 0
        var j = 0
        while (j + stride <= iverts.size) {
            if (iverts[j + 12] == Farm3DMaterial.PLASTER) hiddenPlaster++
            j += stride
        }
        assertEquals("Disabled gable ends must emit zero plaster vertices", 0, hiddenPlaster)
    }
}
