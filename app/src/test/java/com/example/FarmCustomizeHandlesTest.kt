package com.example

import com.example.data.model.CameraPoseSnapshot
import com.example.data.model.CustomizeAxis
import com.example.data.model.CustomizeSession
import com.example.data.model.GardenDecor
import com.example.data.model.HouseWallSegment
import com.example.data.model.ModelCustomSpec
import com.example.data.model.ModelCustomizationCatalog
import com.example.data.model.WallOpening
import com.example.ui.farm3d.CustomizeHandleKind
import com.example.ui.farm3d.Farm3DWorld
import com.example.ui.farm3d.FarmCustomizeHandles
import com.example.ui.farm3d.Ray3D
import com.example.ui.farm3d.Vec3
import com.example.ui.farm3d.clampMount
import com.example.ui.farm3d.mountBounds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FarmCustomizeHandlesTest {

    private val dummyPose = CameraPoseSnapshot(0f, 0.7f, 1.6f, 1f, 0f, 34f)

    private fun decorSession(decor: GardenDecor): CustomizeSession.Decor {
        val cap = ModelCustomizationCatalog.capabilityForDecor(decor.accessoryId)
        val dims = ModelCustomizationCatalog.resolvedDecorDimensions(decor)
        val framing = ModelCustomizationCatalog.computeCustomizeFraming(
            0f, 0f, 0f, dims, cap, 0f, isIndoor = true
        )
        return CustomizeSession.Decor(
            original = decor,
            label = cap.label,
            initialSpecRaw = decor.customSpec,
            draftSpecRaw = decor.customSpec,
            initialScale = decor.scale,
            draftScale = decor.scale,
            savedCamera = dummyPose,
            framing = framing
        )
    }

    @Test
    fun customizeFramingFitsHandlesInPortraitAndGrowsDynamically() {
        for (id in listOf("ceramic_pot", "dining_table", "rug_living", "wall_art_botanical", "cozy_sofa")) {
            val baseDecor = GardenDecor(accessoryId = id)
            val wideDecor = baseDecor.copy(customSpec = "v1;w=2.00;d=1.50;h=1.60")
            val cap = ModelCustomizationCatalog.capabilityForDecor(id)
            val baseDims = ModelCustomizationCatalog.resolvedDecorDimensions(baseDecor)
            val wideDims = ModelCustomizationCatalog.resolvedDecorDimensions(wideDecor)

            val baseFraming = ModelCustomizationCatalog.computeCustomizeFraming(
                0f, 0f, 0f, baseDims, cap, 0f, isIndoor = true, aspectRatio = 0.56f
            )
            val wideFraming = ModelCustomizationCatalog.computeCustomizeFraming(
                0f, 0f, 0f, wideDims, cap, 0f, isIndoor = true, aspectRatio = 0.56f
            )
            assertTrue(baseFraming.distance in baseFraming.minDistance..baseFraming.maxDistance)
            assertTrue(wideFraming.distance in wideFraming.minDistance..wideFraming.maxDistance)
            assertTrue(
                "Expected wider object framing (${wideFraming.distance}) > base (${baseFraming.distance}) for $id",
                wideFraming.distance > baseFraming.distance
            )
            assertTrue(wideFraming.maxDistance > baseFraming.maxDistance)
            // Portrait horizontal frustum half-width at framing.distance must comfortably contain half object width + gizmo pad
            val halfHorizSpanAtDist = baseFraming.distance * (0.383864f * 0.56f)
            assertTrue(halfHorizSpanAtDist >= baseDims.width * 0.5f)
        }
    }

    @Test
    fun potsAndDiningTableCapabilitiesAndDimensions() {
        val potCap = ModelCustomizationCatalog.capabilityForDecor("ceramic_pot")
        assertEquals(setOf(CustomizeAxis.WIDTH, CustomizeAxis.HEIGHT), potCap.allowedAxes)
        val pot = GardenDecor(id = "p1", accessoryId = "ceramic_pot", customSpec = "v1;w=1.40;h=1.20")
        val potDims = ModelCustomizationCatalog.resolvedDecorDimensions(pot)
        assertEquals(potCap.refWidth * 1.40f, potDims.width, 1e-4f)
        assertEquals(potCap.refDepth * 1.40f, potDims.depth, 1e-4f)
        assertEquals(potCap.refHeight * 1.20f, potDims.height, 1e-4f)

        val planterCap = ModelCustomizationCatalog.capabilityForDecor("garden_planter")
        assertEquals(setOf(CustomizeAxis.WIDTH, CustomizeAxis.HEIGHT, CustomizeAxis.DEPTH), planterCap.allowedAxes)

        val tableCap = ModelCustomizationCatalog.capabilityForDecor("dining_table")
        assertEquals(setOf(CustomizeAxis.WIDTH, CustomizeAxis.DEPTH, CustomizeAxis.LEG_HEIGHT), tableCap.allowedAxes)
        val baseTableDims = ModelCustomizationCatalog.resolvedDecorDimensions(
            GardenDecor(id = "dt0", accessoryId = "dining_table")
        )
        val tallLegTableDims = ModelCustomizationCatalog.resolvedDecorDimensions(
            GardenDecor(id = "dt1", accessoryId = "dining_table", customSpec = "v1;l=1.50")
        )
        assertTrue(tallLegTableDims.height > baseTableDims.height + 0.30f)
        assertTrue(tallLegTableDims.centerYOffset > baseTableDims.centerYOffset + 0.15f)
        assertEquals(1.50f, tallLegTableDims.legHeightScale, 1e-4f)
    }

    @Test
    fun customizeSessionDetectsDraftScaleChanges() {
        val session = decorSession(GardenDecor(id = "fp1", accessoryId = "fireplace", scale = 1.0))
        assertFalse(session.hasChanges)

        val scaled = session.copy(draftScale = 1.25)
        assertTrue(scaled.hasChanges)

        val resetBack = scaled.copy(draftScale = 1.0)
        assertFalse(resetBack.hasChanges)
    }

    @Test
    fun formatDimensionSummaryMatchesAllCategories() {
        val fpCap = ModelCustomizationCatalog.capabilityForDecor("fireplace")
        val fpDims = ModelCustomizationCatalog.resolvedDecorDimensions(GardenDecor(accessoryId = "fireplace", scale = 1.25))
        assertEquals(
            "Ölçek %125",
            ModelCustomizationCatalog.formatDimensionSummary(fpDims, fpCap, ModelCustomSpec.DEFAULT, 1.25f)
        )

        val potSpec = ModelCustomSpec(widthScale = 1.2f, heightScale = 1.1f)
        val potCap = ModelCustomizationCatalog.capabilityForDecor("ceramic_pot")
        val potDims = ModelCustomizationCatalog.resolvedDecorDimensions(
            GardenDecor(accessoryId = "ceramic_pot", customSpec = potSpec.encode())
        )
        val potText = ModelCustomizationCatalog.formatDimensionSummary(potDims, potCap, potSpec)
        assertTrue(potText.startsWith("Çap ") && potText.contains(" · Y "))

        val tableSpec = ModelCustomSpec(widthScale = 1.1f, depthScale = 1.0f, legHeightScale = 1.3f)
        val tableCap = ModelCustomizationCatalog.capabilityForDecor("dining_table")
        val tableDims = ModelCustomizationCatalog.resolvedDecorDimensions(
            GardenDecor(accessoryId = "dining_table", customSpec = tableSpec.encode())
        )
        val tableText = ModelCustomizationCatalog.formatDimensionSummary(tableDims, tableCap, tableSpec)
        assertTrue(tableText.contains("Bacak %130"))

        val rugCap = ModelCustomizationCatalog.capabilityForDecor("rug_living")
        val rugDims = ModelCustomizationCatalog.resolvedDecorDimensions(GardenDecor(accessoryId = "rug_living"))
        val rugText = ModelCustomizationCatalog.formatDimensionSummary(rugDims, rugCap, ModelCustomSpec.DEFAULT)
        assertTrue(rugText.startsWith("G ") && rugText.contains("× D ") && !rugText.contains("Y "))

        val curtainCap = ModelCustomizationCatalog.capabilityForDecor("curtain")
        val curtainDims = ModelCustomizationCatalog.resolvedDecorDimensions(GardenDecor(accessoryId = "curtain"))
        val curtainText = ModelCustomizationCatalog.formatDimensionSummary(curtainDims, curtainCap, ModelCustomSpec.DEFAULT)
        assertTrue(curtainText.startsWith("G ") && curtainText.contains("× Y "))

        val lampCap = ModelCustomizationCatalog.capabilityForDecor("lamp_post")
        val lampDims = ModelCustomizationCatalog.resolvedDecorDimensions(GardenDecor(accessoryId = "lamp_post"))
        assertTrue(
            ModelCustomizationCatalog.formatDimensionSummary(lampDims, lampCap, ModelCustomSpec.DEFAULT).startsWith("Y ")
        )

        val wardCap = ModelCustomizationCatalog.capabilityForDecor("wardrobe")
        val wardDims = ModelCustomizationCatalog.resolvedDecorDimensions(GardenDecor(accessoryId = "wardrobe"))
        val wardText = ModelCustomizationCatalog.formatDimensionSummary(wardDims, wardCap, ModelCustomSpec.DEFAULT)
        assertTrue(wardText.contains("G ") && wardText.contains("× Y ") && wardText.contains("× D "))
    }

    @Test
    fun buildHandlesMatchesEachCategory() {
        val cabinetFrame = FarmCustomizeHandles.buildFrameForSession(
            decorSession(GardenDecor(id = "w1", accessoryId = "wardrobe")),
            emptyList()
        )!!
        assertEquals(
            setOf(
                CustomizeHandleKind.WIDTH_POS,
                CustomizeHandleKind.WIDTH_NEG,
                CustomizeHandleKind.DEPTH_POS,
                CustomizeHandleKind.DEPTH_NEG,
                CustomizeHandleKind.HEIGHT_POS
            ),
            FarmCustomizeHandles.buildHandles(cabinetFrame).map { it.kind }.toSet()
        )

        val tableFrame = FarmCustomizeHandles.buildFrameForSession(
            decorSession(GardenDecor(id = "t1", accessoryId = "dining_table")),
            emptyList()
        )!!
        assertEquals(
            setOf(
                CustomizeHandleKind.WIDTH_POS,
                CustomizeHandleKind.WIDTH_NEG,
                CustomizeHandleKind.DEPTH_POS,
                CustomizeHandleKind.DEPTH_NEG,
                CustomizeHandleKind.LEG_HEIGHT
            ),
            FarmCustomizeHandles.buildHandles(tableFrame).map { it.kind }.toSet()
        )

        val curtainFrame = FarmCustomizeHandles.buildFrameForSession(
            decorSession(GardenDecor(id = "c1", accessoryId = "curtain")),
            emptyList()
        )!!
        assertEquals(
            setOf(
                CustomizeHandleKind.WIDTH_POS,
                CustomizeHandleKind.WIDTH_NEG,
                CustomizeHandleKind.HEIGHT_POS,
                CustomizeHandleKind.CORNER_WH
            ),
            FarmCustomizeHandles.buildHandles(curtainFrame).map { it.kind }.toSet()
        )

        val rugFrame = FarmCustomizeHandles.buildFrameForSession(
            decorSession(GardenDecor(id = "r1", accessoryId = "rug_living")),
            emptyList()
        )!!
        assertEquals(
            setOf(
                CustomizeHandleKind.WIDTH_POS,
                CustomizeHandleKind.WIDTH_NEG,
                CustomizeHandleKind.DEPTH_POS,
                CustomizeHandleKind.DEPTH_NEG,
                CustomizeHandleKind.CORNER_WD
            ),
            FarmCustomizeHandles.buildHandles(rugFrame).map { it.kind }.toSet()
        )

        val uniformFrame = FarmCustomizeHandles.buildFrameForSession(
            decorSession(GardenDecor(id = "u1", accessoryId = "fireplace")),
            emptyList()
        )!!
        assertEquals(
            listOf(CustomizeHandleKind.UNIFORM),
            FarmCustomizeHandles.buildHandles(uniformFrame).map { it.kind }
        )

        val wall = HouseWallSegment(
            id = "cw_1", x0 = 0f, z0 = 0f, x1 = 4f, z1 = 0f,
            openings = listOf(WallOpening(kind = "window", offset = 0.5f, sillHeight = 1.15f))
        )
        val opCap = ModelCustomizationCatalog.capabilityForOpening("window")
        val opDims = ModelCustomizationCatalog.resolvedOpeningDimensions(wall.effectiveOpenings.single())
        val opSession = CustomizeSession.Opening(
            wallId = wall.id,
            openingOffset = 0.5f,
            openingKind = "window",
            label = "Pencere",
            initialSpecRaw = "",
            draftSpecRaw = "",
            savedCamera = dummyPose,
            framing = ModelCustomizationCatalog.computeCustomizeFraming(2f, 1.15f, 0f, opDims, opCap, 0f, true, wall.id)
        )
        val opFrame = FarmCustomizeHandles.buildFrameForSession(opSession, listOf(wall))!!
        assertEquals(
            setOf(
                CustomizeHandleKind.WIDTH_POS,
                CustomizeHandleKind.WIDTH_NEG,
                CustomizeHandleKind.HEIGHT_POS,
                CustomizeHandleKind.HEIGHT_NEG,
                CustomizeHandleKind.CORNER_WH
            ),
            FarmCustomizeHandles.buildHandles(opFrame).map { it.kind }.toSet()
        )
    }

    @Test
    fun windowBottomDragReachesFloorAndKeepsTop() {
        val op = WallOpening("window", 0.5f, 1.15f)
        val wall = HouseWallSegment(id = "cw_test", x0 = 0f, z0 = 0f, x1 = 8f, z1 = 0f, openings = listOf(op))
        val cap = ModelCustomizationCatalog.capabilityForOpening("window")
        val dims = ModelCustomizationCatalog.resolvedOpeningDimensions(op)
        val session = CustomizeSession.Opening(wall.id, op.offset, op.kind, "Pencere", "", "", dummyPose,
            ModelCustomizationCatalog.computeCustomizeFraming(4f, 1.15f, 0f, dims, cap, 0f, true, wall.id))
        val frame = FarmCustomizeHandles.buildFrameForSession(session, listOf(wall))!!
        val bottom = FarmCustomizeHandles.buildHandles(frame).first { it.kind == CustomizeHandleKind.HEIGHT_NEG }
        val delta = FarmCustomizeHandles.applyDragDelta(bottom, 0f, 2f, null, null, ModelCustomSpec.DEFAULT, 1.0, frame)
        val changed = ModelCustomizationCatalog.applyOpeningDraft(op, delta.nextSpec.encode())
        val roundTrip = HouseWallSegment.decode(wall.withOpenings(listOf(changed)).encode())!!.effectiveOpenings.single()
        assertEquals(0f, roundTrip.sillHeight, 0.001f)
        assertEquals(op.sillHeight + dims.height, ModelCustomizationCatalog.resolvedOpeningDimensions(roundTrip).height, 0.02f)
        val wide = FarmCustomizeHandles.buildHandles(frame).first { it.kind == CustomizeHandleKind.WIDTH_POS }
        val stretched = FarmCustomizeHandles.applyDragDelta(wide, 0f, 10f, null, null, ModelCustomSpec.DEFAULT, 1.0, frame)
        assertTrue(ModelCustomSpec.decode(stretched.nextSpec.encode()).widthScale > 3.5f)
        assertTrue((stretched.nextOpeningOffset ?: op.offset) > op.offset)
        val widenedWall = wall.withOpenings(
            listOf(ModelCustomizationCatalog.applyOpeningDraft(op.copy(offset = stretched.nextOpeningOffset ?: op.offset), stretched.nextSpec.encode()))
        )
        val frameAfterPos = FarmCustomizeHandles.buildFrameForSession(
            session.copy(draftSpecRaw = stretched.nextSpec.encode(), draftOffset = stretched.nextOpeningOffset ?: op.offset),
            listOf(widenedWall)
        )!!
        val wideNeg = FarmCustomizeHandles.buildHandles(frameAfterPos).first { it.kind == CustomizeHandleKind.WIDTH_NEG }
        val stretchedFull = FarmCustomizeHandles.applyDragDelta(
            wideNeg, 0f, 10f, null, null, stretched.nextSpec, 1.0, frameAfterPos
        )
        assertTrue(ModelCustomSpec.decode(stretchedFull.nextSpec.encode()).widthScale > 6f)
    }

    @Test
    fun closestAxisParamProjectsAccuratelyAndRejectsParallelRay() {
        val rayPerp = Ray3D(origin = Vec3(3.5f, 2f, 5f), dir = Vec3(0f, 0f, -1f))
        val t = FarmCustomizeHandles.closestAxisParam(rayPerp, Vec3(1f, 2f, 0f), Vec3(1f, 0f, 0f))
        assertNotNull(t)
        assertEquals(2.5f, t!!, 1e-4f)

        val rayParallel = Ray3D(origin = Vec3(0f, 2f, 5f), dir = Vec3(1f, 0f, 0f))
        assertNull(FarmCustomizeHandles.closestAxisParam(rayParallel, Vec3(1f, 2f, 0f), Vec3(1f, 0f, 0f)))
    }

    @Test
    fun applyDragDeltaUpdatesAndClampsAllHandleKinds() {
        // Cabinet width + wall max override clamp
        val wardFrame = FarmCustomizeHandles.buildFrameForSession(
            decorSession(GardenDecor(id = "w1", accessoryId = "wardrobe")),
            emptyList()
        )!!.copy(maxWidthOverride = 2.0f)
        val wHandle = FarmCustomizeHandles.buildHandles(wardFrame).first { it.kind == CustomizeHandleKind.WIDTH_POS }
        val draggedW = FarmCustomizeHandles.applyDragDelta(
            handle = wHandle, startParam = 0f, currentParam = 3.0f,
            startSecondaryParam = null, currentSecondaryParam = null,
            startSpec = ModelCustomSpec.DEFAULT, startScale = 1.0, frame = wardFrame
        )
        val expectedMaxW = 2.0f / wardFrame.cap.refWidth
        assertEquals(expectedMaxW, draggedW.nextSpec.widthScale, 1e-3f)

        // Table leg height handle
        val tableFrame = FarmCustomizeHandles.buildFrameForSession(
            decorSession(GardenDecor(id = "t1", accessoryId = "dining_table")),
            emptyList()
        )!!
        val legHandle = FarmCustomizeHandles.buildHandles(tableFrame).first { it.kind == CustomizeHandleKind.LEG_HEIGHT }
        val draggedLeg = FarmCustomizeHandles.applyDragDelta(
            handle = legHandle, startParam = 0f, currentParam = 0.25f,
            startSecondaryParam = null, currentSecondaryParam = null,
            startSpec = ModelCustomSpec.DEFAULT, startScale = 1.0, frame = tableFrame
        )
        assertTrue(draggedLeg.nextSpec.legHeightScale > 1.25f)
        assertTrue(draggedLeg.nextSpec.legHeightScale <= tableFrame.cap.maxScale)

        // Rug dual-axis corner handle
        val rugFrame = FarmCustomizeHandles.buildFrameForSession(
            decorSession(GardenDecor(id = "r1", accessoryId = "rug_living")),
            emptyList()
        )!!
        val cornerWD = FarmCustomizeHandles.buildHandles(rugFrame).first { it.kind == CustomizeHandleKind.CORNER_WD }
        val draggedRug = FarmCustomizeHandles.applyDragDelta(
            handle = cornerWD, startParam = 0f, currentParam = 0.8f,
            startSecondaryParam = 0f, currentSecondaryParam = -0.5f,
            startSpec = ModelCustomSpec.DEFAULT, startScale = 1.0, frame = rugFrame
        )
        assertTrue(draggedRug.nextSpec.widthScale > 1.15f)
        assertTrue(draggedRug.nextSpec.depthScale < 0.85f)

        // Uniform-only handle updates nextScale within [0.45, 2.0] and keeps spec default
        val uniformFrame = FarmCustomizeHandles.buildFrameForSession(
            decorSession(GardenDecor(id = "fp", accessoryId = "fireplace")),
            emptyList()
        )!!
        val uniformHandle = FarmCustomizeHandles.buildHandles(uniformFrame).single()
        val grown = FarmCustomizeHandles.applyDragDelta(
            handle = uniformHandle, startParam = 0f, currentParam = 10f,
            startSecondaryParam = null, currentSecondaryParam = null,
            startSpec = ModelCustomSpec.DEFAULT, startScale = 1.0, frame = uniformFrame
        )
        assertEquals(2.0, grown.nextScale, 1e-6)
        assertTrue(grown.nextSpec.isDefault)
        val shrunk = FarmCustomizeHandles.applyDragDelta(
            handle = uniformHandle, startParam = 0f, currentParam = -10f,
            startSecondaryParam = null, currentSecondaryParam = null,
            startSpec = ModelCustomSpec.DEFAULT, startScale = 1.0, frame = uniformFrame
        )
        assertEquals(0.45, shrunk.nextScale, 1e-6)
    }

    @Test
    fun collisionBoxesAndDoorGapsSyncWithCustomSpec() {
        val baseTable = GardenDecor(id = "dt0", accessoryId = "dining_table", posX = 0.5, posY = 0.5, rotationDeg = 0.0)
        val wideTable = baseTable.copy(customSpec = "v1;w=1.50;d=1.40")
        val box0 = Farm3DWorld.decorCollisionBox(baseTable)!!
        val box1 = Farm3DWorld.decorCollisionBox(wideTable)!!
        assertEquals((box0.maxX - box0.minX) * 1.50f, box1.maxX - box1.minX, 1e-3f)
        assertEquals((box0.maxZ - box0.minZ) * 1.40f, box1.maxZ - box1.minZ, 1e-3f)

        val basePot = GardenDecor(id = "p0", accessoryId = "ceramic_pot", posX = 0.5, posY = 0.5)
        val widePot = basePot.copy(customSpec = "v1;w=1.40")
        val pBox0 = Farm3DWorld.decorCollisionBox(basePot)!!
        val pBox1 = Farm3DWorld.decorCollisionBox(widePot)!!
        assertEquals((pBox0.maxX - pBox0.minX) * 1.40f, pBox1.maxX - pBox1.minX, 1e-3f)
        assertEquals((pBox0.maxZ - pBox0.minZ) * 1.40f, pBox1.maxZ - pBox1.minZ, 1e-3f)

        val defaultWall = HouseWallSegment(
            id = "cw_door", x0 = 0f, z0 = 0f, x1 = 6f, z1 = 0f,
            openings = listOf(WallOpening("door", 0.5f, 0f, ""))
        )
        val wideDoorWall = defaultWall.withOpenings(
            listOf(WallOpening("door", 0.5f, 0f, "v1;w=1.35"))
        )
        val defaultBoxes = Farm3DWorld.customWallsToBoxes(listOf(defaultWall))
        val wideBoxes = Farm3DWorld.customWallsToBoxes(listOf(wideDoorWall))
        assertEquals(2, defaultBoxes.size)
        assertEquals(2, wideBoxes.size)
        val defaultGap = defaultBoxes[1].minX - defaultBoxes[0].maxX
        val wideGap = wideBoxes[1].minX - wideBoxes[0].maxX
        assertTrue("Expected wide door gap ($wideGap) > default gap ($defaultGap)", wideGap > defaultGap + 0.30f)
    }

    @Test
    fun clampMountRespectsParametricItemAndOpeningDimensions() {
        val mirrorBounds = mountBounds("bathroom_mirror")!!
        val wallDefaultWin = HouseWallSegment(
            id = "cw_win", x0 = 0f, z0 = 0f, x1 = 6f, z1 = 0f,
            openings = listOf(WallOpening("window", 0.50f, 1.15f, ""))
        )
        // Offset 0.72 -> 4.32m; window center at 3.0m -> distance 1.32m.
        // Default half-width: 0.49 + (0.62 + 0.16) = 1.27m -> clears window!
        assertNotNull(
            clampMount(wallDefaultWin, mirrorBounds, scale = 1f, offset = 0.72f, side = 1, bottom = 1.46f)
        )
        // Enlarging the mirror widthScale to 1.40 widens half-width to 0.686 + 0.78 = 1.466m -> overlaps window!
        assertNull(
            clampMount(
                wallDefaultWin, mirrorBounds, scale = 1f, offset = 0.72f, side = 1, bottom = 1.46f,
                widthScale = 1.40f
            )
        )
        // Enlarging the window widthScale to 1.50 widens opHalfW to 0.93 + 0.16 = 1.09m -> overlaps default mirror!
        val wallWideWin = wallDefaultWin.withOpenings(
            listOf(WallOpening("window", 0.50f, 1.15f, "v1;w=1.50"))
        )
        assertNull(
            clampMount(wallWideWin, mirrorBounds, scale = 1f, offset = 0.72f, side = 1, bottom = 1.46f)
        )
    }

    @Test
    fun applyOpeningDraftPreservesSillWhenHeightExceedsCeiling() {
        val win = WallOpening("window", 0.5f, sillHeight = 1.15f, customSpec = "")
        val applied = ModelCustomizationCatalog.applyOpeningDraft(win, "v1;h=3.00")
        assertEquals(1.15f, applied.sillHeight, 0.001f)
        val dims = ModelCustomizationCatalog.resolvedOpeningDimensions(applied)
        assertEquals(com.example.data.model.WallOpeningGeometry.MAX_OPENING_TOP_Y, applied.sillHeight + dims.height, 0.02f)
    }

    @Test
    fun openingSessionHasNoChangesWhenReturnedToInitialSill() {
        val wall = HouseWallSegment("cw_sill", 0f, 0f, 8f, 0f, openings = listOf(WallOpening("window", 0.5f, 1.15f)))
        val op = wall.effectiveOpenings.single()
        val cap = ModelCustomizationCatalog.capabilityForOpening("window")
        val dims = ModelCustomizationCatalog.resolvedOpeningDimensions(op, wallLength = wall.wallLength)
        val session = CustomizeSession.Opening(
            wallId = wall.id,
            openingOffset = op.offset,
            openingKind = op.kind,
            label = "Pencere",
            initialSpecRaw = "",
            draftSpecRaw = "",
            savedCamera = dummyPose,
            framing = ModelCustomizationCatalog.computeCustomizeFraming(4f, 1.15f, 0f, dims, cap, 0f, true, wall.id),
            initialSillHeight = op.sillHeight
        )
        assertFalse(session.hasChanges)
        val draggedDown = session.copy(draftSpecRaw = "v1;h=1.40;s=0.680")
        assertTrue(draggedDown.hasChanges)
        val returnedToStart = session.copy(draftSpecRaw = "v1;h=1.00;s=1.150")
        assertFalse(returnedToStart.hasChanges)
    }

    @Test
    fun longWallDoorPlacementMatchesCollisionAndFrame() {
        val door = WallOpening("door", 0.04f, 0f, "v1;w=1.20")
        val wall = HouseWallSegment("cw_door_long", 0f, 0f, 20f, 0f).withOpenings(listOf(door))
        val placement = ModelCustomizationCatalog.resolvedOpeningPlacement(wall, wall.effectiveOpenings.single())
        assertEquals(0.80f, placement.cx, 0.01f)
        val boxes = Farm3DWorld.customWallsToBoxes(listOf(wall))
        assertEquals(2, boxes.size)
        val gapCenter = (boxes[0].maxX + boxes[1].minX) * 0.5f
        val gapWidth = boxes[1].minX - boxes[0].maxX
        assertEquals(placement.cx, gapCenter, 0.01f)
        assertEquals(placement.width, gapWidth, 0.01f)
    }

    @Test
    fun duplicateEqualOpeningsStillClampAgainstEachOtherByIndex() {
        val op = WallOpening("window", 0.5f, 1.15f)
        val wall = HouseWallSegment("cw_dup", 0f, 0f, 8f, 0f, openings = listOf(op, op.copy(offset = 0.7f)))
        val cap = ModelCustomizationCatalog.capabilityForOpening("window")
        val dims = ModelCustomizationCatalog.resolvedOpeningDimensions(op, wallLength = wall.wallLength)
        val session = CustomizeSession.Opening(
            wallId = wall.id, openingOffset = 0.5f, openingKind = "window", label = "Pencere",
            initialSpecRaw = "", draftSpecRaw = "", savedCamera = dummyPose,
            framing = ModelCustomizationCatalog.computeCustomizeFraming(4f, 1.15f, 0f, dims, cap, 0f, true, wall.id),
            initialSillHeight = 1.15f
        )
        val frame = FarmCustomizeHandles.buildFrameForSession(session, listOf(wall))!!
        // Right neighbor at 0.7 (5.6m, edge at 4.90m); left fixed edge at 3.38m -> max right-edge expansion width = 4.90 - 3.38 = 1.52m
        assertEquals(1.52f, frame.maxWidthPosOverride!!, 0.02f)
        // Left end of wall is free to EDGE_MARGIN_M = 0.06m; right fixed edge at 4.62m -> max left-edge expansion width = 4.62 - 0.06 - 0.006 = 4.554m
        assertEquals(4.55f, frame.maxWidthNegOverride!!, 0.02f)
    }

    @Test
    fun wallArtExpandsAcrossFullFreeSpanAndShiftsIntoOpenSpace() {
        val wall = HouseWallSegment(
            id = "cw_art", x0 = 0f, z0 = 0f, x1 = 8f, z1 = 0f,
            openings = listOf(WallOpening("window", 0.15f, sillHeight = 1.15f))
        )
        val art = GardenDecor(id = "art1", accessoryId = "wall_art_botanical")
        // Initial placement directly onto the window must still fail
        assertNull(com.example.ui.farm3d.attachDecor(art, wall, 0.15f, 1, 1.50f))

        // Placed in the wide right free zone (offset = 0.35 -> 2.80m; window right edge ~1.86m -> free right span ~6.1m)
        val attached = com.example.ui.farm3d.attachDecor(art, wall, 0.35f, 1, 1.50f)!!
        val attachedWide = attached.copy(customSpec = "v1;w=5.00;h=1.20")
        val frame = FarmCustomizeHandles.buildFrameForSession(decorSession(attached), listOf(wall))!!
        assertNotNull(frame.maxWidthOverride)
        assertTrue("Expected art maxWidthOverride > 5.0m (was ${frame.maxWidthOverride})", frame.maxWidthOverride!! > 5.0f)

        // Applying wide spec + clamping shifts the painting rightward into the open wall span without losing wall fit
        val resolvedWide = com.example.ui.farm3d.resolveWallDecor(attachedWide, listOf(wall))!!
        val widenedMount = com.example.ui.farm3d.WallMount.decode(resolvedWide.wallMount)!!
        assertTrue("Expected wide painting to shift rightward toward open span", widenedMount.offset > 0.35f)
        val dims = ModelCustomizationCatalog.resolvedDecorDimensions(resolvedWide)
        assertTrue(dims.width > 3.5f)
    }
}
