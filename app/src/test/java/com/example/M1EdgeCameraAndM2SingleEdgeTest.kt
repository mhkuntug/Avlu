package com.example

import com.example.data.model.CameraPoseSnapshot
import com.example.data.model.GardenDecor
import com.example.data.model.HouseWallSegment
import com.example.data.model.ModelCustomSpec
import com.example.data.model.ModelCustomizationCatalog
import com.example.data.model.WallOpening
import com.example.data.model.CustomizeSession
import com.example.ui.farm3d.CustomizeHandleKind
import com.example.ui.farm3d.EdgeAutoPanMath
import com.example.ui.farm3d.Farm3DWorld
import com.example.ui.farm3d.FarmCustomizeHandles
import com.example.ui.farm3d.WallMount
import com.example.ui.farm3d.attachDecor
import com.example.ui.farm3d.validOpeningOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class M1EdgeCameraAndM2SingleEdgeTest {

    private val dummyPose = CameraPoseSnapshot(0f, 0.7f, 1.6f, 1f, 0f, 34f)

    private fun decorSession(decor: GardenDecor): CustomizeSession.Decor {
        val cap = ModelCustomizationCatalog.capabilityForDecor(decor.accessoryId)
        val dims = ModelCustomizationCatalog.resolvedDecorDimensions(decor)
        val wx = Farm3DWorld.normToWorldX(decor.posX)
        val wz = Farm3DWorld.normToWorldZ(decor.posY)
        return CustomizeSession.Decor(
            original = decor,
            label = cap.label,
            initialSpecRaw = decor.customSpec,
            draftSpecRaw = decor.customSpec,
            initialScale = decor.scale,
            draftScale = decor.scale,
            savedCamera = dummyPose,
            framing = ModelCustomizationCatalog.computeCustomizeFraming(
                wx, 0f, wz, dims, cap, decor.rotationDeg.toFloat(), false
            )
        )
    }

    private fun openingSession(
        wall: HouseWallSegment,
        op: WallOpening,
        draftOffset: Float = op.offset,
        draftSpecRaw: String = op.customSpec
    ): CustomizeSession.Opening {
        val cap = ModelCustomizationCatalog.capabilityForOpening(op.kind)
        val dims = ModelCustomizationCatalog.resolvedOpeningDimensions(op, wallLength = wall.wallLength)
        return CustomizeSession.Opening(
            wallId = wall.id,
            openingOffset = op.offset,
            openingKind = op.kind,
            label = if (op.kind == "door") "Kapı" else "Pencere",
            initialSpecRaw = op.customSpec,
            draftSpecRaw = draftSpecRaw,
            savedCamera = dummyPose,
            framing = ModelCustomizationCatalog.computeCustomizeFraming(0f, op.sillHeight, 0f, dims, cap, 0f, true, wall.id),
            initialSillHeight = op.sillHeight,
            draftOffset = draftOffset
        )
    }

    @Test
    fun edgeAutoPanMathStaysZeroInCenterAndScalesNearEdges() {
        val centered = EdgeAutoPanMath.computeStep(540f, 960f, 1080, 1920, edgeMarginPx = 120f, maxPanPx = 18f)
        assertFalse(centered.isActive)
        assertEquals(0f, centered.panDx, 1e-5f)
        assertEquals(0f, centered.panDy, 1e-5f)

        val leftHalf = EdgeAutoPanMath.computeStep(60f, 960f, 1080, 1920, edgeMarginPx = 120f, maxPanPx = 18f)
        assertTrue(leftHalf.isActive)
        assertEquals(9f, leftHalf.panDx, 1e-4f)
        assertEquals(0f, leftHalf.panDy, 1e-5f)

        val bottomRightClamp = EdgeAutoPanMath.computeStep(1120f, 1950f, 1080, 1920, edgeMarginPx = 120f, maxPanPx = 18f)
        assertEquals(-18f, bottomRightClamp.panDx, 1e-4f)
        assertEquals(-18f, bottomRightClamp.panDy, 1e-4f)

        val invalidViewport = EdgeAutoPanMath.computeStep(10f, 10f, 0, 1920, edgeMarginPx = 120f, maxPanPx = 18f)
        assertFalse(invalidViewport.isActive)
    }

    @Test
    fun rotatedAndFlippedFloorPropResizesKeepOppositeEdgeFixedInWorld() {
        val table = GardenDecor(
            id = "dt_rot",
            accessoryId = "dining_table",
            posX = 0.55,
            posY = 0.45,
            rotationDeg = 37.0,
            flipX = true
        )
        val startFrame = FarmCustomizeHandles.buildFrameForSession(decorSession(table), emptyList())!!
        val handles = FarmCustomizeHandles.buildHandles(startFrame)

        // Drag WIDTH_POS outward -> local -X edge world corner must remain anchored
        val negCornerBefore = startFrame.localToWorld(-startFrame.dims.width * 0.5f, 0f, 0f)
        val posEdgeBefore = startFrame.localToWorld(startFrame.dims.width * 0.5f, 0f, 0f)
        val wPos = handles.first { it.kind == CustomizeHandleKind.WIDTH_POS }
        val deltaW = FarmCustomizeHandles.applyDragDelta(
            wPos, 0f, 0.72f, null, null, ModelCustomSpec.DEFAULT, 1.0, startFrame
        )
        val widenedTable = table.copy(
            customSpec = deltaW.nextSpec.encode(),
            posX = Farm3DWorld.worldToNormX(startFrame.centerX + deltaW.centerShiftX),
            posY = Farm3DWorld.worldToNormY(startFrame.centerZ + deltaW.centerShiftZ)
        )
        val widenedFrame = FarmCustomizeHandles.buildFrameForSession(decorSession(widenedTable), emptyList())!!
        val negCornerAfter = widenedFrame.localToWorld(-widenedFrame.dims.width * 0.5f, 0f, 0f)
        val posEdgeAfter = widenedFrame.localToWorld(widenedFrame.dims.width * 0.5f, 0f, 0f)

        assertEquals(negCornerBefore.x, negCornerAfter.x, 1e-2f)
        assertEquals(negCornerBefore.z, negCornerAfter.z, 1e-2f)
        val movedPos = kotlin.math.hypot(posEdgeAfter.x - posEdgeBefore.x, posEdgeAfter.z - posEdgeBefore.z)
        assertEquals(0.72f, movedPos, 0.03f)

        // Drag DEPTH_NEG outward -> local +Z edge world corner must remain anchored
        val posZBefore = startFrame.localToWorld(0f, 0f, startFrame.dims.depth * 0.5f)
        val dNeg = handles.first { it.kind == CustomizeHandleKind.DEPTH_NEG }
        val deltaD = FarmCustomizeHandles.applyDragDelta(
            dNeg, 0f, 0.48f, null, null, ModelCustomSpec.DEFAULT, 1.0, startFrame
        )
        val deepenedTable = table.copy(
            customSpec = deltaD.nextSpec.encode(),
            posX = Farm3DWorld.worldToNormX(startFrame.centerX + deltaD.centerShiftX),
            posY = Farm3DWorld.worldToNormY(startFrame.centerZ + deltaD.centerShiftZ)
        )
        val deepenedFrame = FarmCustomizeHandles.buildFrameForSession(decorSession(deepenedTable), emptyList())!!
        val posZAfter = deepenedFrame.localToWorld(0f, 0f, deepenedFrame.dims.depth * 0.5f)
        assertEquals(posZBefore.x, posZAfter.x, 1e-2f)
        assertEquals(posZBefore.z, posZAfter.z, 1e-2f)
    }

    @Test
    fun rugCornerDragKeepsOppositeCornerStationary() {
        val rug = GardenDecor(id = "rug_rot", accessoryId = "rug_living", posX = 0.5, posY = 0.5, rotationDeg = 25.0)
        val frame0 = FarmCustomizeHandles.buildFrameForSession(decorSession(rug), emptyList())!!
        val corner00 = frame0.localToWorld(-frame0.dims.width * 0.5f, 0f, -frame0.dims.depth * 0.5f)
        val cornerWD = FarmCustomizeHandles.buildHandles(frame0).first { it.kind == CustomizeHandleKind.CORNER_WD }
        val delta = FarmCustomizeHandles.applyDragDelta(
            cornerWD, 0f, 0.85f, 0f, 0.55f, ModelCustomSpec.DEFAULT, 1.0, frame0
        )
        val resized = rug.copy(
            customSpec = delta.nextSpec.encode(),
            posX = Farm3DWorld.worldToNormX(frame0.centerX + delta.centerShiftX),
            posY = Farm3DWorld.worldToNormY(frame0.centerZ + delta.centerShiftZ)
        )
        val frame1 = FarmCustomizeHandles.buildFrameForSession(decorSession(resized), emptyList())!!
        val corner00After = frame1.localToWorld(-frame1.dims.width * 0.5f, 0f, -frame1.dims.depth * 0.5f)
        assertEquals(corner00.x, corner00After.x, 0.03f)
        assertEquals(corner00.z, corner00After.z, 0.03f)
    }

    @Test
    fun wallArtSingleEdgeResizeShiftsOffsetAndPassesFinalAttachCheck() {
        val wall = HouseWallSegment(
            id = "cw_art_single", x0 = 0f, z0 = 0f, x1 = 8f, z1 = 0f,
            openings = listOf(WallOpening("window", 0.20f, sillHeight = 1.15f))
        )
        val art = GardenDecor(id = "art_s", accessoryId = "wall_art_botanical")
        // Attach right of window in wide open span; test side = -1 (local +X points opposite wall direction)
        val attached = attachDecor(art, wall, 0.55f, side = -1, bottom = 1.62f)!!
        val startFrame = FarmCustomizeHandles.buildFrameForSession(decorSession(attached), listOf(wall))!!
        val leftWorldBefore = startFrame.localToWorld(startFrame.dims.width * 0.5f, 0f, 0f)
        val rightEdgeHandle = FarmCustomizeHandles.buildHandles(startFrame).first { it.kind == CustomizeHandleKind.WIDTH_NEG }
        val delta = FarmCustomizeHandles.applyDragDelta(
            rightEdgeHandle, 0f, 1.40f, null, null, ModelCustomSpec.DEFAULT, 1.0, startFrame
        )
        assertNotNull(delta.nextWallMountOffset)
        val nextWallOffset = delta.nextWallMountOffset!!
        val startMount = WallMount.decode(attached.wallMount)!!
        val updatedMount = startMount.copy(offset = nextWallOffset).encode()
        val finalCandidate = attached.copy(
            customSpec = delta.nextSpec.encode(),
            wallMount = updatedMount
        )
        // Must survive commit-time checkOpenings = true attachDecor!
        val committed = attachDecor(finalCandidate, wall, nextWallOffset, startMount.side, startMount.bottom, checkOpenings = true)
        assertNotNull("Single-edge widened wall art must remain inside clear wall span", committed)

        val afterFrame = FarmCustomizeHandles.buildFrameForSession(decorSession(committed!!), listOf(wall))!!
        val leftWorldAfter = afterFrame.localToWorld(afterFrame.dims.width * 0.5f, 0f, 0f)
        assertEquals(leftWorldBefore.x, leftWorldAfter.x, 0.03f)
    }

    @Test
    fun verticalAndReversedWallOpeningsSingleEdgeResizeUpdatesDraftOffsetAndStaysValid() {
        // Reversed vertical wall: z0 = 9 -> z1 = 1 (wallLength = 8m)
        val wall = HouseWallSegment(
            id = "cw_vert_rev", x0 = 2f, z0 = 9f, x1 = 2f, z1 = 1f,
            openings = listOf(
                WallOpening("window", 0.50f, sillHeight = 1.15f),
                WallOpening("door", 0.82f, sillHeight = 0f)
            )
        )
        val win = wall.effectiveOpenings.first()
        val session = openingSession(wall, win)
        val frame0 = FarmCustomizeHandles.buildFrameForSession(session, listOf(wall))!!
        val oppositeEdgeBefore = frame0.localToWorld(-frame0.dims.width * 0.5f, 0f, 0f)
        val wPos = FarmCustomizeHandles.buildHandles(frame0).first { it.kind == CustomizeHandleKind.WIDTH_POS }

        // Expand WIDTH_POS edge; opposite -X edge must stay stationary and draftOffset must remain valid vs door
        val delta = FarmCustomizeHandles.applyDragDelta(
            wPos, 0f, 0.80f, null, null, ModelCustomSpec.DEFAULT, 1.0, frame0
        )
        assertNotNull(delta.nextOpeningOffset)
        val nextOpenOff = delta.nextOpeningOffset!!
        assertTrue(abs(nextOpenOff - win.offset) > 0.01f)

        val nextSession = session.copy(
            draftSpecRaw = delta.nextSpec.encode(),
            draftOffset = nextOpenOff
        )
        assertTrue(nextSession.hasChanges)

        // Simulate GardenScreen live baseWallsForOpening (wall already holds draftOffset & draftSpecRaw)
        val liveWall = wall.withOpenings(
            listOf(
                ModelCustomizationCatalog.applyOpeningDraft(win.copy(offset = nextSession.draftOffset), nextSession.draftSpecRaw),
                wall.effectiveOpenings[1]
            )
        )
        val frame1 = FarmCustomizeHandles.buildFrameForSession(nextSession, listOf(liveWall))!!
        val oppositeEdgeAfter = frame1.localToWorld(-frame1.dims.width * 0.5f, 0f, 0f)
        assertEquals(oppositeEdgeBefore.z, oppositeEdgeAfter.z, 0.03f)

        val validated = validOpeningOffset(
            wallLength = wall.wallLength,
            requested = nextSession.draftOffset,
            others = listOf(wall.effectiveOpenings[1]),
            moving = ModelCustomizationCatalog.applyOpeningDraft(win, delta.nextSpec.encode())
        )
        assertNotNull("Single-edge widened opening offset must pass validOpeningOffset", validated)
    }

    @Test
    fun collisionBoxesCoverStudyDeskAndSleepMat() {
        val desk = GardenDecor(id = "sd1", accessoryId = "study_desk", posX = 0.5, posY = 0.5)
        val deskBox = Farm3DWorld.decorCollisionBox(desk)!!
        assertEquals(1.48f, deskBox.maxX - deskBox.minX, 0.02f)
        assertEquals(0.78f, deskBox.maxZ - deskBox.minZ, 0.02f)

        val wideDesk = desk.copy(customSpec = "v1;w=1.50")
        val wideDeskBox = Farm3DWorld.decorCollisionBox(wideDesk)!!
        assertEquals(1.48f * 1.50f, wideDeskBox.maxX - wideDeskBox.minX, 0.03f)

        val mat = GardenDecor(id = "sm1", accessoryId = "sleep_mat", posX = 0.5, posY = 0.5)
        val matBox = Farm3DWorld.decorCollisionBox(mat)!!
        assertEquals(1.05f, matBox.maxX - matBox.minX, 0.02f)
        assertEquals(1.98f, matBox.maxZ - matBox.minZ, 0.02f)
    }
}
