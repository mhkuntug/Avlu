package com.example

import com.example.ui.farm3d.WellDrawPhase
import com.example.ui.farm3d.WellDrawRun
import com.example.ui.farm3d.WellDrawTimeline
import com.example.ui.farm3d.resolveHeldPropName
import org.junit.Assert.*
import org.junit.Test

class WellDrawTimelineTest {
    @Test fun bucketLowersEmptyThenFillsAndRisesBeforePickup() {
        val t = WellDrawTimeline
        val start = t.frameAt(0)
        assertEquals(WellDrawPhase.LOWERING, start.phase)
        assertFalse(start.filled)
        assertEquals(0f, start.lowered01, 0.001f)
        assertTrue(t.frameAt(t.LOWER_MS / 2).handleY < start.handleY)
        val filled = t.frameAt(t.LOWER_MS)
        assertEquals(WellDrawPhase.FILLING, filled.phase)
        assertTrue(filled.filled)
        assertEquals(1f, filled.lowered01, 0.001f)
        val rising = t.frameAt(t.LOWER_MS + t.FILL_MS + t.RAISE_MS / 2)
        assertEquals(WellDrawPhase.RAISING, rising.phase)
        assertTrue(rising.filled)
        assertTrue(rising.handleY > filled.handleY)
        val reach = t.frameAt(t.REACH_START_MS)
        assertEquals(WellDrawPhase.REACHING, reach.phase)
        assertEquals(start.handleY, reach.handleY, 0.001f)
        assertFalse(reach.isHandoff)
    }

    @Test fun handoffStartsRaisedThenGraspsBeforeRetracting() {
        val t = WellDrawTimeline
        val start = t.frameAt(t.HANDOFF_START_MS)
        assertTrue(start.isHandoff)
        assertEquals(0f, start.handoff01, 0.001f)
        assertEquals(1f, start.reach01, 0.001f)
        val grasp = t.frameAt(t.HANDOFF_START_MS + t.GRASP_MS)
        assertEquals(1f, grasp.handoff01, 0.001f)
        assertEquals(1f, grasp.reach01, 0.001f)
        val end = t.frameAt(t.TOTAL_MS)
        assertTrue(end.filled)
        assertEquals(1f, end.handoff01, 0.001f)
        assertEquals(0f, end.reach01, 0.001f)
    }

    @Test fun elapsedTimeIsRelativeToEachRunAndClamped() {
        val run = WellDrawRun("well_a", 4f, -2f, 12345L)
        assertEquals(0f, run.frameAt(12000L).lowered01, 0.001f)
        assertEquals(WellDrawPhase.FILLING, run.frameAt(12345L + WellDrawTimeline.LOWER_MS).phase)
        assertEquals(1f, run.frameAt(Long.MAX_VALUE).handoff01, 0.001f)
    }

    @Test fun bucketIsNotAttachedToHandDuringCrankOrReach() {
        for (action in listOf("well_crank", "well_pickup")) {
            assertNull(resolveHeldPropName(false, false, false, false, false, action))
        }
        assertEquals("water_bucket", resolveHeldPropName(false, false, true, false, false, "carry_water"))
        assertEquals("water_bucket", resolveHeldPropName(false, false, true, false, true, "walk"))
    }

    @Test fun renewalRequiresActualDistanceFromOwnWell() {
        assertFalse(WellDrawTimeline.canRenew(1.18f, 0f, 0f, 0f))
        assertFalse(WellDrawTimeline.canRenew(2.59f, 0f, 0f, 0f))
        assertTrue(WellDrawTimeline.canRenew(2.6f, 0f, 0f, 0f))
        assertFalse(WellDrawTimeline.canRenew(2.6f, 0f, 3f, 0f))
        assertFalse(WellDrawTimeline.canRenew(Float.NaN, 0f, 0f, 0f))
    }
}
