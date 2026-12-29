package com.example

import com.example.data.model.ApplianceMutationResult
import com.example.data.model.BarStoolMutationResult
import com.example.data.model.BarStoolStyle
import com.example.data.model.CounterResizeValidation
import com.example.data.model.CustomRoofSpec
import com.example.data.model.GardenDecor
import com.example.data.model.HouseWallSegment
import com.example.data.model.KitchenApplianceKind
import com.example.data.model.KitchenCustomSpec
import com.example.data.model.ModelCustomSpec
import com.example.data.model.ModularKitchenRules
import com.example.ui.farm3d.Farm3DKitchenGeometry
import com.example.ui.farm3d.Farm3DMeshBuilder
import com.example.ui.farm3d.Farm3DWorld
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
class M3M4M5ArchitectureCoreTest {

    private fun lShapedWalls(floor: Int = 1): List<HouseWallSegment> = listOf(
        // Main bottom wing: x in [0, 8], z in [4, 8]
        HouseWallSegment("w_south", 0f, 8f, 8f, 8f, floor = floor),
        HouseWallSegment("w_east_low", 8f, 4f, 8f, 8f, floor = floor),
        // Concave horizontal edge facing open top-right courtyard (x in [4, 8], z = 4)
        HouseWallSegment("w_concave_h", 4f, 4f, 8f, 4f, floor = floor),
        // Left vertical wing: x in [0, 4], z in [0, 4]
        HouseWallSegment("w_north_left", 0f, 0f, 4f, 0f, floor = floor),
        HouseWallSegment("w_west", 0f, 0f, 0f, 8f, floor = floor),
        // Concave vertical edge facing open top-right courtyard (x = 4, z in [0, 4])
        HouseWallSegment("w_concave_v", 4f, 0f, 4f, 4f, floor = floor),
        // Interior divider splitting bottom wing at x = 4 (z in [4, 8])
        HouseWallSegment("w_interior", 4f, 4f, 4f, 8f, floor = floor)
    )

    @Test
    fun lShapeClassifiesConcaveWallsAsExteriorWithTrueOutwardNormals() {
        val walls = lShapedWalls(floor = 1)
        val topo = FarmWallTopology.classifyFloor(walls, floor = 1, includeBaseHouseSeed = false)

        val concaveH = topo.classificationFor("w_concave_h")!!
        assertTrue(concaveH.isExterior)
        assertTrue("Concave horizontal wall must face -Z (north courtyard)", concaveH.outwardZ < -0.5f)

        val concaveV = topo.classificationFor("w_concave_v")!!
        assertTrue(concaveV.isExterior)
        assertTrue("Concave vertical wall must face +X (east courtyard)", concaveV.outwardX > 0.5f)

        val interior = topo.classificationFor("w_interior")!!
        assertTrue("Shared wall inside bottom wing must be INTERIOR", interior.isInterior)
        assertFalse(interior.isExterior)
    }

    @Test
    fun mixedWallSplitsInteriorAndExteriorSpansAccurately() {
        // Combine concave vertical edge (exterior) + interior divider into a single wall x=4, z=0..8
        val walls = lShapedWalls(floor = 1).filterNot { it.id == "w_concave_v" || it.id == "w_interior" } +
            HouseWallSegment("w_mixed", 4f, 0f, 4f, 8f, floor = 1)
        val topo = FarmWallTopology.classifyFloor(walls, floor = 1, includeBaseHouseSeed = false)
        val mixed = topo.classificationFor("w_mixed")!!
        assertTrue("Wall from z=0..8 must be mixed", mixed.isMixed)
        assertTrue("Upper half (t=0.25) faces open courtyard -> exterior", mixed.isExteriorAtOffset(0.25f))
        assertFalse("Lower half (t=0.75) lies between two rooms -> interior", mixed.isExteriorAtOffset(0.75f))
    }

    @Test
    fun floor2TopologyIsIndependentFromFloor1AndCutsAwayFacingConcaveEdge() {
        // Large Floor 1 rectangle [0..8, 0..8] + smaller Floor 2 L-shape
        val f1 = listOf(
            HouseWallSegment("f1_n", 0f, 0f, 8f, 0f, floor = 1),
            HouseWallSegment("f1_s", 0f, 8f, 8f, 8f, floor = 1),
            HouseWallSegment("f1_w", 0f, 0f, 0f, 8f, floor = 1),
            HouseWallSegment("f1_e", 8f, 0f, 8f, 8f, floor = 1)
        )
        val f2 = lShapedWalls(floor = 2)
        val all = f1 + f2
        val topo2 = FarmWallTopology.classifyFloor(all, floor = 2, includeBaseHouseSeed = false)
        assertTrue(topo2.classificationFor("w_concave_v")!!.isExterior)
        assertTrue(topo2.classificationFor("w_interior")!!.isInterior)

        // Camera at yaw=90 looks from +X toward -X: concave vertical wall facing +X should drop to 0.18m
        val cutHeights = Farm3DWorld.customCutawayHeights(all, "cutaway", yaw = 90f)
        assertEquals(0.18f, cutHeights.getValue("w_concave_v"), 0.001f)
        // Interior wall stays visible on Floor 2 (never drops to 0.18m)
        assertTrue(cutHeights.getValue("w_interior") >= 1.5f)
    }

    @Test
    fun lShapeAutoRoofLeavesConcaveCourtyardOpenAndRoundTrips() {
        val walls = lShapedWalls(floor = 1)
        val rects = FarmRoofPolygon.computeAutoRoofRectsAt(walls, floor = 1, seedX = 2f, seedZ = 6f)
        assertTrue("Expected multi-rect decomposition for L-shape", rects.size >= 2)
        // Courtyard point (6, 2) must NOT be covered by auto-contour roof!
        assertFalse("Concave courtyard must remain open", FarmRoofPolygon.isPointCovered(6f, 2f, rects))
        assertTrue("Left wing must be covered", FarmRoofPolygon.isPointCovered(2f, 2f, rects))
        assertTrue("Bottom wing must be covered", FarmRoofPolygon.isPointCovered(6f, 6f, rects))

        val bounds = FarmRoofPolygon.boundingRectOf(rects)!!
        val roof = CustomRoofSpec(
            id = "rf_l",
            minX = bounds.minX,
            maxX = bounds.maxX,
            minZ = bounds.minZ,
            maxZ = bounds.maxZ,
            style = "hip",
            colorId = "slate",
            floor = 1,
            isAutoContour = true,
            footprintRects = rects
        )
        val decoded = CustomRoofSpec.decode(roof.encode())!!
        assertEquals("hip", decoded.style)
        assertTrue(decoded.isAutoContour)
        assertEquals(rects.size, decoded.footprintRects.size)

        // Legacy encoded string remains 100% compatible
        val legacy = CustomRoofSpec.decode("rf_old|-4|4|-4|4|gable_x|brick")!!
        assertFalse(legacy.isAutoContour)
        assertTrue(legacy.footprintRects.isEmpty())
        assertTrue(legacy.manualExtensionRects.isEmpty())
    }

    @Test
    fun manualVerandaExtensionPreservedWhenWallsChange() {
        val walls = lShapedWalls(floor = 1)
        val autoRects = FarmRoofPolygon.computeAutoRoofRectsAt(walls, floor = 1, seedX = 2f, seedZ = 6f)
        val bounds = FarmRoofPolygon.boundingRectOf(autoRects)!!
        val baseRoof = CustomRoofSpec(
            id = "rf_ver",
            minX = bounds.minX, maxX = bounds.maxX,
            minZ = bounds.minZ, maxZ = bounds.maxZ,
            style = "hip", colorId = "brick", floor = 1,
            isAutoContour = true, footprintRects = autoRects
        )
        val concaveEdge = FarmRoofPolygon.computeContourEdges(baseRoof)
            .firstOrNull { it.isConcave }
        assertNotNull("Expected a concave veranda edge on L-shape roof", concaveEdge)

        val extended = FarmRoofPolygon.extendRoofEdge(baseRoof, concaveEdge!!, 2.0f)
        assertEquals(1, extended.manualExtensionRects.size)
        val extRect = extended.manualExtensionRects.single()
        val extCenterX = extRect.centerX
        val extCenterZ = extRect.centerZ

        // Now modify the walls (remove w_east_low / shorten wing slightly by rebuilding smaller bottom room)
        val updatedWalls = listOf(
            HouseWallSegment("w_south", 0f, 8f, 4f, 8f, floor = 1),
            HouseWallSegment("w_north", 0f, 0f, 4f, 0f, floor = 1),
            HouseWallSegment("w_west", 0f, 0f, 0f, 8f, floor = 1),
            HouseWallSegment("w_east", 4f, 0f, 4f, 8f, floor = 1)
        )
        val reconciled = FarmRoofPolygon.reconcileRoofWithWalls(extended, updatedWalls)
        assertEquals(1, reconciled.manualExtensionRects.size)
        assertTrue(
            "User's manual veranda extension must survive wall changes",
            FarmRoofPolygon.isPointCovered(extCenterX, extCenterZ, reconciled.effectiveRects)
        )
        // New auto footprint tracks the shrunk wall box [0..4, 0..8]
        assertTrue(reconciled.footprintRects.all { it.maxX <= 4.1f })
    }

    @Test
    fun hipRoofMeshGeneratesGeometryForSquareAndRectangularRoofs() {
        val sq = Farm3DMeshBuilder()
        sq.addHipRoof(0f, 3.25f, 0f, 5f, 5f, 1.8f, Rgba.fromHex(0xB8593E))
        assertTrue("Square pyramid hip roof must emit triangles", sq.vertexCount >= 12)

        val rect = Farm3DMeshBuilder()
        rect.addHipRoof(0f, 3.25f, 0f, 8f, 4f, 1.8f, Rgba.fromHex(0xB8593E))
        assertTrue("Rectangular hip roof must emit sloped quads + hips", rect.vertexCount >= 18)
    }

    @Test
    fun counterAppliancesRoundTripStackOvenAndBlockUnsafeShorten() {
        val counterW = 2.48f
        // Legacy counter resolves to stove + sink automatically
        val legacy = ModularKitchenRules.resolveCounterAppliances(KitchenCustomSpec.EMPTY, level = 1, widthScale = 1f)
        assertTrue(legacy.any { it.kind == KitchenApplianceKind.STOVE })
        assertTrue(legacy.any { it.kind == KitchenApplianceKind.SINK })

        // Add oven -> stacks cleanly underneath stove!
        val withOven = ModularKitchenRules.addAppliance(legacy, KitchenApplianceKind.OVEN, counterW, preferredOffsetX = legacy.first().offsetX)
        assertTrue(withOven is ApplianceMutationResult.Ok)
        val listWithOven = (withOven as ApplianceMutationResult.Ok).appliances
        assertEquals(3, listWithOven.size)

        // Round-trip via ModelCustomSpec
        val spec = ModelCustomSpec(
            widthScale = 1.2f,
            kitchenSpec = KitchenCustomSpec(appliances = listWithOven, appliancesConfigured = true)
        )
        val decoded = ModelCustomSpec.decode(spec.encode())
        assertEquals(3, decoded.kitchenSpec.appliances.size)
        assertTrue(decoded.kitchenSpec.appliancesConfigured)

        // Add dishwasher to a wider counter (3.8m leaves >=0.80m free beside legacy stove/sink), then try shortening to 1.2m -> must BLOCK
        val withDw = ModularKitchenRules.addAppliance(listWithOven, KitchenApplianceKind.DISHWASHER, 3.8f, preferredOffsetX = 0f)
        assertTrue(withDw is ApplianceMutationResult.Ok)
        val allAppliances = (withDw as ApplianceMutationResult.Ok).appliances
        val blocked = ModularKitchenRules.validateCounterResize(allAppliances, 1.2f)
        assertTrue("Shortening counter below appliance width must block instead of deleting", blocked is CounterResizeValidation.Blocked)
    }

    @Test
    fun kitchenCounterCornerJoinSolverJoinsLAndUIgnoresSeparatedCounters() {
        // Counter A along X (centered at x=0, z=0, width=2.48m -> ends at -1.24, +1.24)
        val a = GardenDecor(id = "c_a", accessoryId = "kitchen_counter", posX = Farm3DWorld.worldToNormX(0f), posY = Farm3DWorld.worldToNormY(0f), rotationDeg = 0.0)
        // Counter B perpendicular along Z touching A's right endpoint (+1.24, 0)
        val b = GardenDecor(id = "c_b", accessoryId = "kitchen_counter", posX = Farm3DWorld.worldToNormX(1.24f), posY = Farm3DWorld.worldToNormY(1.24f), rotationDeg = 90.0)
        // Counter C perpendicular along Z touching A's left endpoint (-1.24, 0)
        val c = GardenDecor(id = "c_c", accessoryId = "kitchen_counter", posX = Farm3DWorld.worldToNormX(-1.24f), posY = Farm3DWorld.worldToNormY(1.24f), rotationDeg = 90.0)
        // Counter D separated far away
        val d = GardenDecor(id = "c_d", accessoryId = "kitchen_counter", posX = Farm3DWorld.worldToNormX(8f), posY = Farm3DWorld.worldToNormY(8f), rotationDeg = 90.0)
        // Counter E on Floor 2 at same XY as B -> must NOT join Floor 1 A!
        val e = GardenDecor(id = "c_e", accessoryId = "kitchen_counter", posX = b.posX, posY = b.posY, rotationDeg = 90.0, customSpec = "v1;fl=2")

        val joins = Farm3DKitchenGeometry.solveCounterJoins(listOf(a, b, c, d, e))
        assertEquals(Farm3DKitchenGeometry.CounterJoinKind.U_BOTH, joins.getValue("c_a").kind)
        assertTrue(joins.getValue("c_a").cornerCapRight) // c_a < c_b -> deterministic ownership
        assertTrue(joins.getValue("c_b").leftTrimM > 0f || joins.getValue("c_b").rightTrimM > 0f)
        assertEquals(Farm3DKitchenGeometry.CounterJoinKind.NONE, joins.getValue("c_d").kind)
        assertEquals(Farm3DKitchenGeometry.CounterJoinKind.NONE, joins.getValue("c_e").kind)
    }

    @Test
    fun americanBarEnforcesMinTwoStoolsExpandsAndCustomizesIndividualStools() {
        val baseWidth = ModularKitchenRules.barWidthFor(1.0f)
        val baseStools = ModularKitchenRules.defaultBarStools(baseWidth)
        assertTrue(baseStools.size >= 2)

        // Attempt to drop below minimum 2 stools -> rejected!
        val minSpec = KitchenCustomSpec(stools = baseStools.take(2))
        val removeFail = ModularKitchenRules.removeBarStool(minSpec, baseStools.first().id, baseWidth)
        assertTrue(removeFail is BarStoolMutationResult.Rejected)

        // Expand bar width -> stool count increases automatically!
        val wideWidth = ModularKitchenRules.barWidthFor(2.0f)
        val expanded = ModularKitchenRules.syncBarStoolsForWidth(minSpec, wideWidth)
        assertTrue(expanded is BarStoolMutationResult.Ok)
        val expandedStools = (expanded as BarStoolMutationResult.Ok).stools
        assertTrue("Expected expanded bar to add stools, got ${expandedStools.size}", expandedStools.size >= 4)

        // Customize individual stool style + position and verify round-trip + seat anchors
        val targetId = expandedStools.first().id
        val styled = (ModularKitchenRules.updateBarStoolStyle(
            KitchenCustomSpec(stools = expandedStools),
            targetId, wideWidth, BarStoolStyle.SAGE_CUSHION
        ) as BarStoolMutationResult.Ok).stools
        val moved = (ModularKitchenRules.moveBarStool(
            KitchenCustomSpec(stools = styled),
            targetId, wideWidth, styled.first().offsetX + 0.08f
        ) as BarStoolMutationResult.Ok).stools

        val encoded = ModelCustomSpec(widthScale = 2.0f, kitchenSpec = KitchenCustomSpec(stools = moved)).encode()
        val decoded = ModelCustomSpec.decode(encoded)
        assertEquals(BarStoolStyle.SAGE_CUSHION, decoded.kitchenSpec.stools.first { it.id == targetId }.style)

        val barDecor = GardenDecor(
            id = "bar_1",
            accessoryId = "kitchen_bar",
            posX = Farm3DWorld.worldToNormX(0f),
            posY = Farm3DWorld.worldToNormY(0f),
            rotationDeg = 90.0,
            customSpec = encoded
        )
        val anchors = Farm3DKitchenGeometry.barStoolSeatAnchors(barDecor)
        assertEquals(moved.size, anchors.size)
        assertTrue(anchors.any { it.styleId == BarStoolStyle.SAGE_CUSHION.id })
        // Since bar is rotated 90 deg, stools sit displaced along X from center (not Z=0.53!)
        assertTrue(anchors.all { kotlin.math.abs(it.worldX) > 0.35f })

        // Occupied stool blocks removal/shrinkage
        val shrinkOccupied = ModularKitchenRules.syncBarStoolsForWidth(
            KitchenCustomSpec(stools = moved),
            baseWidth,
            occupiedStoolIds = moved.map { it.id }.toSet()
        )
        assertTrue(shrinkOccupied is BarStoolMutationResult.Rejected)
    }
}
