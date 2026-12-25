package com.example

import com.example.data.model.HouseWallSegment
import com.example.data.model.ModelCustomSpec
import com.example.data.model.ModularWindowGeometry
import com.example.data.model.WallOpening
import com.example.data.model.WindowSpec
import com.example.data.model.WindowStackMode
import com.example.data.model.WindowType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModularWindowPersistenceAndPerfTest {

    @Test
    fun legacyEncodedWallRemainsCasementAndHonorsLegacyOpenKey() {
        val raw = "cw_legacy|0.0|0.0|4.0|0.0|window|cream|1|0.50"
        val seg = HouseWallSegment.decode(raw)!!
        val op = seg.effectiveOpenings.single()
        assertEquals("", op.customSpec)

        val spec = ModelCustomSpec.decode(op.customSpec).windowSpec
        assertEquals(WindowType.CASEMENT, spec.type)

        val layout = ModularWindowGeometry.computeLayout(1.24f, 1.18f, op.sillHeight, spec)
        assertEquals(1, layout.groupCount)

        val baseKey = ModularWindowGeometry.windowBaseKey("cw_legacy", op, 0)
        assertEquals("cw_legacy:w:0", baseKey)
        assertTrue(ModularWindowGeometry.isGroupOpen(setOf("cw_legacy:w:0"), baseKey, 0, layout.groupCount))
    }

    @Test
    fun insertingOrRemovingNeighborWindowPreservesMovedOpenStatesViaStableIds() {
        val rightWin = WallOpening("window", 0.72f, 1.0f, ModelCustomSpec(widthScale = 2.5f).encode())
        val initialWall = HouseWallSegment("cw_pair", 0f, 0f, 8f, 0f).withOpenings(listOf(rightWin))
        val legacyKeys = setOf("cw_pair:w:0", "cw_pair:w:0#g:1")

        // Step 1: Migrate wall before adding a new left neighbor at offset 0.25
        val (migratedWall, migratedKeys) = ModularWindowGeometry.migrateWallWindowsToStableIds(initialWall, legacyKeys)
        val newLeftWid = ModularWindowGeometry.ensureStableWindowId("")
        val leftWin = WallOpening(
            kind = "window",
            offset = 0.25f,
            sillHeight = 1.0f,
            customSpec = ModelCustomSpec(windowSpec = WindowSpec(stableId = newLeftWid)).encode()
        )
        val wallWithBoth = migratedWall.withOpenings(migratedWall.effectiveOpenings + leftWin)
        val sortedOps = wallWithBoth.effectiveOpenings.filter { it.kind == "window" }.sortedBy { it.offset }
        assertEquals(2, sortedOps.size)

        // Newly inserted left window (now sorted index 0) MUST stay closed
        val leftKey = ModularWindowGeometry.windowBaseKey("cw_pair", sortedOps[0], 0)
        assertFalse(ModularWindowGeometry.isGroupOpen(migratedKeys, leftKey, 0, 1))

        // Original window (shifted from sorted index 0 -> 1) MUST keep both groups open
        val rightKey = ModularWindowGeometry.windowBaseKey("cw_pair", sortedOps[1], 1)
        assertTrue(ModularWindowGeometry.isGroupOpen(migratedKeys, rightKey, 0, 2))
        assertTrue(ModularWindowGeometry.isGroupOpen(migratedKeys, rightKey, 1, 2))

        // Step 2: Transfer original window to another wall — stableId keeps open states intact
        val targetWall = HouseWallSegment("cw_other", 0f, 4f, 6f, 4f).withOpenings(listOf(sortedOps[1].copy(offset = 0.5f)))
        val movedOp = targetWall.effectiveOpenings.single()
        val movedKey = ModularWindowGeometry.windowBaseKey("cw_other", movedOp, 0)
        assertEquals(rightKey, movedKey)
        assertTrue(ModularWindowGeometry.isGroupOpen(migratedKeys, movedKey, 0, 2))
        assertTrue(ModularWindowGeometry.isGroupOpen(migratedKeys, movedKey, 1, 2))
    }

    @Test
    fun shrinkingOrSwitchingToFixedWindowPrunesIncompatibleGroupKeysWithoutTouchingOthers() {
        val keys = setOf(
            "wid:wmain",
            "wid:wmain#g:1",
            "wid:wmain#g:2",
            "wid:other",
            "wid:other#g:1"
        )

        // Shrink 3-pair casement -> 1-pair casement (validGroupCount = 1)
        val afterShrink = ModularWindowGeometry.pruneStaleGroupKeys(keys, "wid:wmain", validGroupCount = 1)
        assertEquals(setOf("wid:wmain", "wid:other", "wid:other#g:1"), afterShrink)

        // Switch to 100% fixed panoramic (validGroupCount = 0)
        val afterFixed = ModularWindowGeometry.pruneStaleGroupKeys(afterShrink, "wid:wmain", validGroupCount = 0)
        assertEquals(setOf("wid:other", "wid:other#g:1"), afterFixed)
    }

    @Test
    fun layoutAndRaycastStayFastAndFiniteAcrossAllFourModularTypes() {
        val specs = listOf(
            WindowSpec(type = WindowType.CASEMENT, manualPanelCount = 6, horizontalBars = 2, verticalBars = 1),
            WindowSpec(type = WindowType.PANORAMIC, panoramicOpenableSides = true, horizontalBars = 0),
            WindowSpec(type = WindowType.SLIDING, manualPanelCount = 4, horizontalBars = 1),
            WindowSpec(type = WindowType.FOLDING, manualPanelCount = 4, stackMode = WindowStackMode.BOTH)
        )
        val startNs = System.nanoTime()
        var totalPanels = 0
        var totalHits = 0
        repeat(250) { step ->
            val p = (step % 10) / 9f
            for (spec in specs) {
                val layout = ModularWindowGeometry.computeLayout(
                    outerWidth = 3.2f,
                    outerHeight = 2.2f,
                    sillHeight = 0f,
                    spec = spec,
                    groupProgress = { g -> if (g % 2 == 0) p else 1f - p }
                )
                totalPanels += layout.panels.size
                for (pose in layout.panels) {
                    assertTrue(pose.pivotX.isFinite() && pose.pivotZ.isFinite() && pose.rotYDeg.isFinite())
                }
                val hit = ModularWindowGeometry.rayIntersectPanelsLocal(
                    originX = 0.25f, originY = 1.0f, originZ = 2.5f,
                    dirX = 0f, dirY = 0f, dirZ = -1f,
                    layout = layout
                )
                if (hit != null) {
                    assertTrue(hit.distance.isFinite())
                    totalHits++
                }
                ModularWindowGeometry.passableOpeningSpans(layout)
            }
        }
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
        assertTrue(totalPanels > 0 && totalHits > 0)
        assertTrue("Modular window batch took unexpectedly long: ${elapsedMs}ms", elapsedMs < 1500L)
    }

    @Test
    fun atomicTogglePreservesUnrelatedWindowsPrunesDeletedAndSupportsOver256Keys() {
        val walls = (0 until 270).map { idx ->
            val spec = ModelCustomSpec(
                widthScale = 2.0f,
                windowSpec = WindowSpec(type = WindowType.CASEMENT, manualPanelCount = 4, stableId = "w$idx")
            ).encode()
            HouseWallSegment("cw_$idx", 0f, idx.toFloat(), 6f, idx.toFloat())
                .withOpenings(listOf(WallOpening("window", 0.5f, 0.9f, spec)))
        }
        val initialKeys = (0 until 265).map { "wid:w$it" } + listOf("wid:deleted_win#g:0", "wid:w10#g:9")
        val afterToggle = ModularWindowGeometry.computeAtomicWindowToggle(
            walls = walls,
            currentOpenKeys = initialKeys,
            wallId = "cw_268",
            windowIndex = 0,
            groupIndex = 1
        )!!
        assertTrue(afterToggle.nowOpen)
        assertFalse("wid:deleted_win#g:0" in afterToggle.nextKeys)
        assertFalse("wid:w10#g:9" in afterToggle.nextKeys)
        assertTrue("wid:w268#g:1" in afterToggle.nextKeys)
        assertTrue(afterToggle.nextKeys.size == 266)
        assertTrue("wid:w0" in afterToggle.nextKeys)
        assertTrue("wid:w264" in afterToggle.nextKeys)

        // Independent toggle on another window preserves w268#g:1
        val afterSecondToggle = ModularWindowGeometry.computeAtomicWindowToggle(
            walls = walls,
            currentOpenKeys = afterToggle.nextKeys,
            wallId = "cw_0",
            windowIndex = 0,
            groupIndex = 0
        )!!
        assertFalse(afterSecondToggle.nowOpen)
        assertFalse("wid:w0" in afterSecondToggle.nextKeys)
        assertTrue("wid:w268#g:1" in afterSecondToggle.nextKeys)
    }
}
