package com.example

import com.example.data.model.HouseWallSegment
import com.example.data.model.ModelCustomSpec
import com.example.data.model.ModelCustomizationCatalog
import com.example.data.model.ModularWindowGeometry
import com.example.data.model.WallOpening
import com.example.data.model.WindowSpec
import com.example.data.model.WindowStackMode
import com.example.data.model.WindowSwingDirection
import com.example.data.model.WindowType
import com.example.ui.farm3d.Farm3DWorld
import com.example.ui.farm3d.Ray3D
import com.example.ui.farm3d.Vec3
import com.example.ui.farm3d.worldRayToWindowLocal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

class ModularWindowGeometryTest {

    @Test
    fun legacyDefaultWindowSpecEncodesToEmptyStringAndRoundTrips() {
        val def = ModelCustomSpec.DEFAULT
        assertTrue(def.isDefault)
        assertEquals("", def.encode())
        assertEquals(WindowType.CASEMENT, ModelCustomSpec.decode("").windowSpec.type)

        val custom = ModelCustomSpec(
            widthScale = 2.4f,
            heightScale = 1.8f,
            windowSpec = WindowSpec(
                type = WindowType.FOLDING,
                manualPanelCount = 6,
                horizontalBars = 2,
                verticalBars = 1,
                frameThicknessScale = 1.25f,
                swingDirection = WindowSwingDirection.INWARD,
                stackMode = WindowStackMode.LEFT,
                panoramicOpenableSides = false,
                hasSill = false,
                hasCurtain = false,
                hasFlowerbox = false,
                hasFrenchBalcony = true,
                stableId = "win42a"
            )
        )
        val wire = custom.encode()
        assertFalse(wire.contains("|"))
        assertFalse(wire.contains(","))
        assertFalse(wire.contains(":"))

        val wall = HouseWallSegment("cw_mod", 0f, 0f, 8f, 0f)
            .withOpenings(listOf(WallOpening("window", 0.5f, 0f, wire)))
        val decodedWall = HouseWallSegment.decode(wall.encode())!!
        val decodedOp = decodedWall.effectiveOpenings.single()
        val decodedSpec = ModelCustomSpec.decode(decodedOp.customSpec)
        assertEquals(WindowType.FOLDING, decodedSpec.windowSpec.type)
        assertEquals(6, decodedSpec.windowSpec.manualPanelCount)
        assertEquals(2, decodedSpec.windowSpec.horizontalBars)
        assertEquals(1, decodedSpec.windowSpec.verticalBars)
        assertEquals(1.25f, decodedSpec.windowSpec.frameThicknessScale, 0.01f)
        assertEquals(WindowSwingDirection.INWARD, decodedSpec.windowSpec.swingDirection)
        assertEquals(WindowStackMode.LEFT, decodedSpec.windowSpec.stackMode)
        assertFalse(decodedSpec.windowSpec.panoramicOpenableSides)
        assertFalse(decodedSpec.windowSpec.hasSill)
        assertEquals(false, decodedSpec.windowSpec.hasCurtain)
        assertEquals(false, decodedSpec.windowSpec.hasFlowerbox)
        assertTrue(decodedSpec.windowSpec.hasFrenchBalcony)
        assertEquals("win42a", decodedSpec.windowSpec.stableId)
    }

    @Test
    fun casementScalesIntoIndependentTwoSashPairs() {
        val narrow = ModularWindowGeometry.computeLayout(
            outerWidth = 1.24f, outerHeight = 1.18f, sillHeight = 1.15f,
            spec = WindowSpec(type = WindowType.CASEMENT)
        )
        assertEquals(1, narrow.groupCount)
        assertEquals(2, narrow.panels.size)

        val wideSixSash = ModularWindowGeometry.computeLayout(
            outerWidth = 4.0f, outerHeight = 1.3f, sillHeight = 1.0f,
            spec = WindowSpec(type = WindowType.CASEMENT),
            groupProgress = { g -> if (g == 1) 1f else 0f }
        )
        assertEquals(3, wideSixSash.groupCount)
        assertEquals(6, wideSixSash.panels.size)
        assertEquals(2, wideSixSash.fixedMullionsX.size)
        // Only middle pair (group 1) is open; outer pairs (groups 0 and 2) remain closed at 0 deg
        assertEquals(0f, wideSixSash.panels[0].rotYDeg, 0.01f)
        assertEquals(0f, wideSixSash.panels[1].rotYDeg, 0.01f)
        assertTrue(abs(wideSixSash.panels[2].rotYDeg) > 60f)
        assertTrue(abs(wideSixSash.panels[3].rotYDeg) > 60f)
        assertEquals(0f, wideSixSash.panels[4].rotYDeg, 0.01f)
        assertEquals(0f, wideSixSash.panels[5].rotYDeg, 0.01f)
    }

    @Test
    fun panoramicKeepsCenterGlassFixedAndSupportsFullyFixedMode() {
        val fixedOnly = ModularWindowGeometry.computeLayout(
            outerWidth = 3.2f, outerHeight = 1.6f, sillHeight = 0.5f,
            spec = WindowSpec(type = WindowType.PANORAMIC, panoramicOpenableSides = false),
            groupProgress = { 1f }
        )
        assertEquals(0, fixedOnly.groupCount)
        assertTrue(fixedOnly.panels.all { it.spec.isFixed && it.rotYDeg == 0f })

        val winged = ModularWindowGeometry.computeLayout(
            outerWidth = 3.2f, outerHeight = 1.6f, sillHeight = 0.5f,
            spec = WindowSpec(type = WindowType.PANORAMIC, panoramicOpenableSides = true),
            groupProgress = { g -> if (g == 0) 1f else 0f }
        )
        assertEquals(2, winged.groupCount)
        assertEquals(3, winged.panels.size)
        assertFalse(winged.panels[0].spec.isFixed)
        assertTrue(winged.panels[1].spec.isFixed)
        assertFalse(winged.panels[2].spec.isFixed)
        assertTrue(winged.panels[1].spec.width > winged.panels[0].spec.width * 1.4f)
        assertEquals(0f, winged.panels[1].rotYDeg, 0.001f)
        assertTrue(abs(winged.panels[0].rotYDeg) > 60f)
        assertEquals(0f, winged.panels[2].rotYDeg, 0.001f)
    }

    @Test
    fun slidingPanelsMoveOnDistinctZTracksWithoutCoplanarCollision() {
        for (panelCount in listOf(2, 3, 4, 6)) {
            val layout = ModularWindowGeometry.computeLayout(
                outerWidth = 3.6f, outerHeight = 2.2f, sillHeight = 0f,
                spec = WindowSpec(type = WindowType.SLIDING, manualPanelCount = panelCount),
                groupProgress = { 1f }
            )
            assertEquals(panelCount, layout.panels.size)
            // Any two panels whose X ranges overlap when open MUST be separated along Z!
            for (i in layout.panels.indices) {
                for (j in i + 1 until layout.panels.size) {
                    val a = layout.panels[i]
                    val b = layout.panels[j]
                    val xOverlap = minOf(a.maxLocalX, b.maxLocalX) - maxOf(a.minLocalX, b.minLocalX)
                    if (xOverlap > 0.03f) {
                        val zGap = abs(a.pivotZ - b.pivotZ)
                        assertTrue(
                            "Panels $i & $j overlap in X ($xOverlap) at panelCount=$panelCount with insufficient Z separation ($zGap)",
                            zGap >= layout.sashDepth + 0.005f
                        )
                    }
                }
            }
        }
    }

    @Test
    fun foldingAccordionJointsStayConnectedAtEveryProgress() {
        for (stackMode in listOf(WindowStackMode.LEFT, WindowStackMode.RIGHT, WindowStackMode.BOTH)) {
            for (progress in listOf(0f, 0.25f, 0.5f, 0.75f, 1f)) {
                val layout = ModularWindowGeometry.computeLayout(
                    outerWidth = 3.2f, outerHeight = 2.3f, sillHeight = 0f,
                    spec = WindowSpec(type = WindowType.FOLDING, manualPanelCount = 4, stackMode = stackMode),
                    groupProgress = { progress }
                )
                assertEquals(4, layout.panels.size)
                for (pose in layout.panels) {
                    val parentIdx = pose.spec.foldChainParentIndex
                    if (parentIdx >= 0) {
                        val parent = layout.panels[parentIdx]
                        val rad = Math.toRadians(parent.rotYDeg.toDouble()).toFloat()
                        val vec = if (parent.spec.isRightAnchored) -parent.spec.width else parent.spec.width
                        val expectedX = parent.pivotX + vec * cos(rad)
                        val expectedZ = parent.pivotZ - vec * sin(rad)
                        val dist = hypot(pose.pivotX - expectedX, pose.pivotZ - expectedZ)
                        assertEquals("Broken hinge joint at stackMode=$stackMode p=$progress", 0f, dist, 1e-4f)
                    }
                }
            }
        }
    }

    @Test
    fun raycastIgnoresOpenAirVoidAndHitsMovedPanelsOrFrame() {
        val closedLayout = ModularWindowGeometry.computeLayout(
            outerWidth = 1.6f, outerHeight = 1.4f, sillHeight = 1.0f,
            spec = WindowSpec(type = WindowType.CASEMENT),
            groupProgress = { 0f }
        )
        val openLayout = ModularWindowGeometry.computeLayout(
            outerWidth = 1.6f, outerHeight = 1.4f, sillHeight = 1.0f,
            spec = WindowSpec(type = WindowType.CASEMENT),
            groupProgress = { 1f }
        )
        // Center air ray from +Z pointing straight into center (0, innerH/2, 0)
        val centerHitClosed = ModularWindowGeometry.rayIntersectPanelsLocal(
            0f, closedLayout.innerHeight * 0.5f, 3f,
            0f, 0f, -1f,
            closedLayout
        )
        assertNotNull(centerHitClosed)
        assertEquals(0, centerHitClosed!!.groupIndex)

        val centerHitOpen = ModularWindowGeometry.rayIntersectPanelsLocal(
            0f, openLayout.innerHeight * 0.5f, 3f,
            0f, 0f, -1f,
            openLayout
        )
        assertNull("Open window center void must NOT intercept rays", centerHitOpen)

        // Tapping outer left jamb casing still hits and returns group 0 to allow closing
        val jambHitOpen = ModularWindowGeometry.rayIntersectPanelsLocal(
            -openLayout.outerWidth * 0.5f + 0.02f, openLayout.innerHeight * 0.5f, 3f,
            0f, 0f, -1f,
            openLayout
        )
        assertNotNull(jambHitOpen)
        assertEquals(0, jambHitOpen!!.groupIndex)
        assertTrue(jambHitOpen.hitFrameOrHardware)
    }

    @Test
    fun walkableGapOnlyOpensForTallFloorLevelSlidingOrFoldingPortals() {
        val raisedOpen = ModularWindowGeometry.computeLayout(
            outerWidth = 2.4f, outerHeight = 1.4f, sillHeight = 1.0f,
            spec = WindowSpec(type = WindowType.SLIDING),
            groupProgress = { 1f }
        )
        assertTrue(ModularWindowGeometry.passableOpeningSpans(raisedOpen).isEmpty())

        val floorSlidingClosed = ModularWindowGeometry.computeLayout(
            outerWidth = 2.6f, outerHeight = 2.3f, sillHeight = 0f,
            spec = WindowSpec(type = WindowType.SLIDING),
            groupProgress = { 0f }
        )
        assertTrue(ModularWindowGeometry.passableOpeningSpans(floorSlidingClosed).isEmpty())

        val floorSlidingOpenOneSide = ModularWindowGeometry.computeLayout(
            outerWidth = 2.6f, outerHeight = 2.3f, sillHeight = 0f,
            spec = WindowSpec(type = WindowType.SLIDING),
            groupProgress = { g -> if (g == 0) 1f else 0f }
        )
        val slidingSpans = ModularWindowGeometry.passableOpeningSpans(floorSlidingOpenOneSide)
        assertEquals(1, slidingSpans.size)
        assertTrue(slidingSpans[0].width >= 0.75f)

        val twoPanelSliding = ModularWindowGeometry.computeLayout(
            outerWidth = 2.2f, outerHeight = 2.3f, sillHeight = 0f,
            spec = WindowSpec(type = WindowType.SLIDING),
            groupProgress = { g -> if (g == 0) 1f else 0f }
        )
        val twoSpans = ModularWindowGeometry.passableOpeningSpans(twoPanelSliding)
        assertEquals(1, twoSpans.size)
        assertTrue(twoSpans[0].width >= 0.95f)

        val floorFoldingOpen = ModularWindowGeometry.computeLayout(
            outerWidth = 2.8f, outerHeight = 2.3f, sillHeight = 0f,
            spec = WindowSpec(type = WindowType.FOLDING, stackMode = WindowStackMode.BOTH),
            groupProgress = { 1f }
        )
        val foldingSpans = ModularWindowGeometry.passableOpeningSpans(floorFoldingOpen)
        assertEquals(1, foldingSpans.size)
        assertTrue(foldingSpans[0].width >= 1.8f)

        val floorPanoramicFixed = ModularWindowGeometry.computeLayout(
            outerWidth = 3.0f, outerHeight = 2.3f, sillHeight = 0f,
            spec = WindowSpec(type = WindowType.PANORAMIC, panoramicOpenableSides = false),
            groupProgress = { 1f }
        )
        assertTrue(ModularWindowGeometry.passableOpeningSpans(floorPanoramicFixed).isEmpty())
    }

    @Test
    fun swingFactorClampsAgainstCloseObstacle() {
        val factorClear = ModularWindowGeometry.computeSafeSwingFactorFromAABBs(
            cx = 0f, cz = 0f, baseY = 0f, sillHeight = 1.0f, isHorizontal = true, outwardSign = 1f,
            spec = WindowSpec(type = WindowType.CASEMENT, swingDirection = WindowSwingDirection.INWARD),
            maxPanelSpan = 0.8f,
            obstacleAABBs = listOf(floatArrayOf(-0.4f, 0f, -2.5f, 0.4f, 2f, -1.5f))
        )
        assertEquals(1f, factorClear, 0.01f)

        val factorBlockedInside = ModularWindowGeometry.computeSafeSwingFactorFromAABBs(
            cx = 0f, cz = 0f, baseY = 0f, sillHeight = 1.0f, isHorizontal = true, outwardSign = 1f,
            spec = WindowSpec(type = WindowType.CASEMENT, swingDirection = WindowSwingDirection.INWARD),
            maxPanelSpan = 0.8f,
            obstacleAABBs = listOf(floatArrayOf(-0.5f, 0f, -0.55f, 0.5f, 2f, -0.45f)) // 0.31m from inner wall face!
        )
        assertTrue("Expected swing angle clamped below 0.5, got $factorBlockedInside", factorBlockedInside < 0.5f)
    }

    @Test
    fun stableIdsMigrateLegacyKeysAndPruneStaleGroups() {
        val wall = HouseWallSegment("cw_test", 0f, 0f, 8f, 0f)
            .withOpenings(
                listOf(
                    WallOpening("window", 0.3f, 1.15f),
                    WallOpening("window", 0.7f, 1.15f)
                )
            )
        val legacyKeys = setOf("cw_test:w:0", "cw_test:w:1#g:1")
        val (migratedWall, migratedKeys) = ModularWindowGeometry.migrateWallWindowsToStableIds(wall, legacyKeys)
        val ops = migratedWall.effectiveOpenings
        val wid0 = ModelCustomSpec.decode(ops[0].customSpec).windowSpec.stableId
        val wid1 = ModelCustomSpec.decode(ops[1].customSpec).windowSpec.stableId
        assertTrue(wid0.isNotBlank() && wid1.isNotBlank() && wid0 != wid1)
        assertTrue("wid:$wid0" in migratedKeys)
        assertTrue("wid:$wid1#g:1" in migratedKeys)
        assertFalse("cw_test:w:0" in migratedKeys)

        val pruned = ModularWindowGeometry.pruneStaleGroupKeys(
            setOf("wid:$wid1", "wid:$wid1#g:1", "wid:$wid1#g:2"),
            baseKey = "wid:$wid1",
            validGroupCount = 1
        )
        assertEquals(setOf("wid:$wid1"), pruned)
    }

    @Test
    fun verticalWallRayTransformTargetsCorrectCasementPairAndPanels() {
        val layout = ModularWindowGeometry.computeLayout(
            outerWidth = 3.2f, outerHeight = 1.4f, sillHeight = 0.9f,
            spec = WindowSpec(type = WindowType.CASEMENT, manualPanelCount = 4),
            outwardSign = 1f, baseY = 0.16f
        )
        assertEquals(2, layout.groupCount)
        val cx = -10.12f
        val cz = -2.0f
        // On vertical wall (isHorizontal = false), local +X maps to world +Z, local +Z maps to world -X.
        // Shoot ray from outward (+local Z => world cx - 3.0) hitting south half (+local X => cz + 0.85)
        val worldRay = Ray3D(
            origin = Vec3(cx - 3.0f, layout.innerBaseY + 0.5f, cz + 0.85f),
            dir = Vec3(1f, 0f, 0f)
        )
        val localRay = worldRayToWindowLocal(worldRay, cx, layout.innerBaseY, cz, isHorizontal = false)
        val hit = ModularWindowGeometry.rayIntersectPanelsLocal(
            localRay.origin.x, localRay.origin.y, localRay.origin.z,
            localRay.dir.x, localRay.dir.y, localRay.dir.z,
            layout
        )
        assertNotNull(hit)
        assertEquals(1, hit!!.groupIndex)
    }

    @Test
    fun swingClampingIgnoresHostWallAndLowFurnitureUnderSillButClampsPerpendicularWall() {
        val hostWallAndLowSofa = listOf(
            floatArrayOf(-2.0f, 0f, -0.12f, 2.0f, 3.05f, 0.12f), // host wall itself
            floatArrayOf(-0.8f, 0f, -0.85f, 0.8f, 0.70f, -0.25f) // low sofa strictly below sillHeight=0.95
        )
        val clear = ModularWindowGeometry.computeSafeSwingFactorFromAABBs(
            cx = 0f, cz = 0f, baseY = 0f, sillHeight = 0.95f, isHorizontal = true, outwardSign = 1f,
            spec = WindowSpec(type = WindowType.CASEMENT, swingDirection = WindowSwingDirection.INWARD),
            maxPanelSpan = 0.75f,
            obstacleAABBs = hostWallAndLowSofa
        )
        assertEquals(1f, clear, 0.01f)

        val perpendicularPartition = listOf(
            floatArrayOf(0.42f, 0f, -2.5f, 0.66f, 3.05f, 0.10f)
        )
        val clamped = ModularWindowGeometry.computeSafeSwingFactorFromAABBs(
            cx = 0f, cz = 0f, baseY = 0f, sillHeight = 0.95f, isHorizontal = true, outwardSign = 1f,
            spec = WindowSpec(type = WindowType.CASEMENT, swingDirection = WindowSwingDirection.INWARD),
            maxPanelSpan = 0.75f,
            obstacleAABBs = perpendicularPartition
        )
        assertTrue("Expected perpendicular wall in swing path to clamp factor, got $clamped", clamped < 0.65f)
    }

    @Test
    fun panoramicCenterGlassDoesNotProduceToggleGroupWhileSideWingsToggle() {
        val layout = ModularWindowGeometry.computeLayout(
            outerWidth = 3.6f, outerHeight = 2.0f, sillHeight = 0.25f,
            spec = WindowSpec(type = WindowType.PANORAMIC, panoramicOpenableSides = true, horizontalBars = 0),
            groupProgress = { 0f }
        )
        assertEquals(2, layout.groupCount)
        assertEquals(0, layout.horizontalBars)
        // Shoot ray straight at center fixed glass (x=0)
        val centerHit = ModularWindowGeometry.rayIntersectPanelsLocal(
            0f, layout.innerHeight * 0.5f, 3f, 0f, 0f, -1f, layout
        )
        assertNotNull(centerHit)
        assertEquals(-1, centerHit!!.groupIndex)

        // Shoot ray at left side wing and right side wing
        val leftHit = ModularWindowGeometry.rayIntersectPanelsLocal(
            -layout.innerWidth * 0.45f, layout.innerHeight * 0.5f, 3f, 0f, 0f, -1f, layout
        )
        val rightHit = ModularWindowGeometry.rayIntersectPanelsLocal(
            layout.innerWidth * 0.45f, layout.innerHeight * 0.5f, 3f, 0f, 0f, -1f, layout
        )
        assertEquals(0, leftHit?.groupIndex)
        assertEquals(1, rightHit?.groupIndex)
    }

    @Test
    fun slidingRaycastFollowsSlidPanelAndLeavesOpenVoidClear() {
        val layoutOpen = ModularWindowGeometry.computeLayout(
            outerWidth = 2.2f, outerHeight = 2.25f, sillHeight = 0f,
            spec = WindowSpec(type = WindowType.SLIDING, manualPanelCount = 2),
            groupProgress = { g -> if (g == 0) 1f else 0f }
        )
        // Left half now has an open doorway gap because panel 0 slid onto panel 1!
        val leftAirHit = ModularWindowGeometry.rayIntersectPanelsLocal(
            -layoutOpen.innerWidth * 0.30f, layoutOpen.innerHeight * 0.5f, 3f,
            0f, 0f, -1f, layoutOpen
        )
        assertNull("Slid-open left side should not have ghost glass hitbox", leftAirHit)

        // Panel 0 (group 0, front/back rail) is now stacked at +X behind panel 1; ray at top track casing over left side still maps to group 0 so user can close!
        val trackCloseHit = ModularWindowGeometry.rayIntersectPanelsLocal(
            -layoutOpen.innerWidth * 0.30f, layoutOpen.innerHeight + layoutOpen.casingBar * 0.5f, 3f,
            0f, 0f, -1f, layoutOpen
        )
        assertNotNull(trackCloseHit)
        assertEquals(0, trackCloseHit!!.groupIndex)
    }

    @Test
    fun frameThicknessAndSashStileStayBoundedOnWideWindows() {
        val compact = ModularWindowGeometry.computeLayout(
            outerWidth = 1.0f, outerHeight = 1.1f, sillHeight = 1.0f,
            spec = WindowSpec(type = WindowType.CASEMENT)
        )
        val huge = ModularWindowGeometry.computeLayout(
            outerWidth = 6.2f, outerHeight = 2.4f, sillHeight = 0f,
            spec = WindowSpec(type = WindowType.CASEMENT)
        )
        assertTrue("Casing bar must stay realistic (< 0.13m) on huge windows: ${huge.casingBar}", huge.casingBar <= 0.13f)
        assertTrue("Sash stile must stay realistic (< 0.08m) on huge windows: ${huge.sashStile}", huge.sashStile <= 0.08f)
        assertTrue("Sash stile shouldn't blow up linearly with 6x width", huge.sashStile < compact.sashStile * 2.2f)
    }

    @Test
    fun customWallsToBoxesCarvesWalkableGapOnlyForOpenFloorLevelPortals() {
        val patioSpec = ModelCustomSpec(
            widthScale = 2.0f, // 1.24 * 2.0 = 2.48m
            heightScale = 1.9f, // 1.18 * 1.9 = 2.24m
            windowSpec = WindowSpec(type = WindowType.SLIDING, manualPanelCount = 2, stableId = "patio1")
        ).encode()
        val floorWall = HouseWallSegment("cw_patio", 0f, 0f, 6f, 0f)
            .withOpenings(listOf(WallOpening("window", 0.5f, 0f, patioSpec)))

        // Closed -> single solid wall box spanning 0..6
        val closedBoxes = Farm3DWorld.customWallsToBoxes(listOf(floorWall), emptySet())
        assertEquals(1, closedBoxes.size)
        assertTrue(closedBoxes[0].maxX - closedBoxes[0].minX >= 6.0f)

        // Open group 0 -> left half opens wide enough to carve a walkable doorway gap!
        val openBoxes = Farm3DWorld.customWallsToBoxes(listOf(floorWall), setOf("wid:patio1"))
        assertTrue("Expected open sliding patio portal to split wall into >=2 boxes with walkable gap", openBoxes.size >= 2)
        val gap = openBoxes[1].minX - openBoxes[0].maxX
        assertTrue("Expected passable doorway gap >= 0.56m, got $gap", gap >= 0.56f)

        // Reversed wall direction (x0 > x1) still respects local +X alignment
        val reversedWall = HouseWallSegment("cw_patio_rev", 6f, 0f, 0f, 0f)
            .withOpenings(listOf(WallOpening("window", 0.5f, 0f, patioSpec)))
        val revBoxes = Farm3DWorld.customWallsToBoxes(listOf(reversedWall), setOf("wid:patio1"))
        assertEquals(openBoxes.size, revBoxes.size)
        assertEquals(openBoxes[0].maxX, revBoxes[0].maxX, 0.02f)
        assertEquals(openBoxes[1].minX, revBoxes[1].minX, 0.02f)

        // Elevated window (sill = 1.0m) NEVER allows walking through even when open
        val raisedWall = HouseWallSegment("cw_raised", 0f, 0f, 6f, 0f)
            .withOpenings(listOf(WallOpening("window", 0.5f, 1.0f, patioSpec)))
        val raisedOpenBoxes = Farm3DWorld.customWallsToBoxes(listOf(raisedWall), setOf("wid:patio1"))
        assertEquals(1, raisedOpenBoxes.size)
    }

    @Test
    fun hasDefaultAppearanceIgnoresStableIdWhilePreservingVisualDefaults() {
        val withWidOnly = WindowSpec(stableId = "wabc123")
        assertTrue(withWidOnly.hasDefaultAppearance)
        assertFalse(withWidOnly.isDefault)
        val withTypeChanged = withWidOnly.copy(type = WindowType.PANORAMIC)
        assertFalse(withTypeChanged.hasDefaultAppearance)
    }

    @Test
    fun twoPanelSlidingCoordinatesSingleOpenPanelAndClosesSlidPanel() {
        val twoSliderSpec = ModelCustomSpec(
            widthScale = 2.0f,
            heightScale = 1.9f,
            windowSpec = WindowSpec(type = WindowType.SLIDING, manualPanelCount = 2, stableId = "s2p1")
        ).encode()
        val wall = HouseWallSegment("cw_s2", 0f, 0f, 6f, 0f)
            .withOpenings(listOf(WallOpening("window", 0.5f, 0f, twoSliderSpec)))

        // Open group 0 -> panel 0 opens over panel 1
        val r0 = ModularWindowGeometry.computeAtomicWindowToggle(listOf(wall), emptyList(), "cw_s2", 0, 0)!!
        assertTrue(r0.nowOpen)
        assertEquals(listOf("wid:s2p1"), r0.nextKeys)

        // Tap group 1 while group 0 is open -> excludes group 0 so BOTH panels never swap closed!
        val r1 = ModularWindowGeometry.computeAtomicWindowToggle(listOf(wall), r0.nextKeys, "cw_s2", 0, 1)!!
        assertTrue(r1.nowOpen)
        assertEquals(listOf("wid:s2p1#g:1"), r1.nextKeys)

        // Layout with group 1 slid onto panel 0 creates an open walkable gap on right side, NEVER 0 gap
        val layoutRightOpen = ModularWindowGeometry.computeLayoutForOpenKeys(
            outerWidth = 2.48f,
            outerHeight = 2.24f,
            sillHeight = 0f,
            spec = WindowSpec(type = WindowType.SLIDING, manualPanelCount = 2, stableId = "s2p1"),
            openWindowKeys = r1.nextKeys.toSet(),
            baseKey = "wid:s2p1"
        )
        val spans = ModularWindowGeometry.passableOpeningSpans(layoutRightOpen)
        assertEquals(1, spans.size)
        assertTrue(spans[0].width >= 0.95f)

        // Clicking on stacked group 1 panel on the left MUST hit group 1 to toggle it closed
        val hitStacked = ModularWindowGeometry.rayIntersectPanelsLocal(
            -layoutRightOpen.innerWidth * 0.25f, layoutRightOpen.innerHeight * 0.5f, 3f,
            0f, 0f, -1f, layoutRightOpen
        )
        assertNotNull(hitStacked)
        assertEquals(1, hitStacked!!.groupIndex)

        // Guard in computeLayout prevents dual progress from closing 100% of 2-panel slider
        val legacyDual = ModularWindowGeometry.computeLayout(
            outerWidth = 2.48f, outerHeight = 2.24f, sillHeight = 0f,
            spec = WindowSpec(type = WindowType.SLIDING, manualPanelCount = 2),
            groupProgress = { 1f }
        )
        assertFalse(ModularWindowGeometry.passableOpeningSpans(legacyDual).isEmpty())
    }

    @Test
    fun wideOrLowWindowsHideAccessoriesByDefaultAndPreserveUserOverrides() {
        val standardAuto = ModularWindowGeometry.computeLayout(
            outerWidth = 1.6f, outerHeight = 1.2f, sillHeight = 0.9f,
            spec = WindowSpec(), isExteriorWall = true
        )
        assertTrue(standardAuto.effectiveCurtain)
        assertTrue(standardAuto.effectiveFlowerbox)

        val wideAuto = ModularWindowGeometry.computeLayout(
            outerWidth = 3.4f, outerHeight = 1.4f, sillHeight = 0.9f,
            spec = WindowSpec(), isExteriorWall = true
        )
        assertFalse(wideAuto.effectiveCurtain)
        assertFalse(wideAuto.effectiveFlowerbox)

        val lowAuto = ModularWindowGeometry.computeLayout(
            outerWidth = 1.6f, outerHeight = 1.8f, sillHeight = 0.30f,
            spec = WindowSpec(), isExteriorWall = true
        )
        assertFalse(lowAuto.effectiveCurtain)
        assertFalse(lowAuto.effectiveFlowerbox)

        // User explicitly toggled curtain & flowerbox ON despite wide width -> must remain ON
        val explicitOn = WindowSpec(hasCurtain = true, hasFlowerbox = true)
        val roundTripped = ModelCustomSpec.decode(ModelCustomSpec(windowSpec = explicitOn).encode()).windowSpec
        val wideUserOverride = ModularWindowGeometry.computeLayout(
            outerWidth = 3.6f, outerHeight = 1.8f, sillHeight = 0.9f,
            spec = roundTripped, isExteriorWall = true
        )
        assertTrue(wideUserOverride.effectiveCurtain)
        assertTrue(wideUserOverride.effectiveFlowerbox)
        assertFalse(
            ModularWindowGeometry.computeLayout(
                outerWidth = 1.6f, outerHeight = 1.2f, sillHeight = 0.9f,
                spec = explicitOn, isExteriorWall = false
            ).effectiveFlowerbox
        )
    }

    @Test
    fun frenchBalconyBlocksWalkablePathOnOpenFloorWindow() {
        val floorFrenchSpec = ModelCustomSpec(
            widthScale = 2.0f,
            heightScale = 1.9f,
            windowSpec = WindowSpec(
                type = WindowType.SLIDING,
                manualPanelCount = 2,
                hasFrenchBalcony = true,
                stableId = "frbal1"
            )
        ).encode()
        val exteriorWall = HouseWallSegment("cw_fr", 0f, 0f, 6f, 0f, isExterior = true)
            .withOpenings(listOf(WallOpening("window", 0.5f, 0f, floorFrenchSpec)))
        val openBoxes = Farm3DWorld.customWallsToBoxes(listOf(exteriorWall), setOf("wid:frbal1"))
        assertEquals("French balcony railing must block walking out the floor opening", 1, openBoxes.size)
    }
}

