package com.example

import com.example.data.model.BASE_HOUSE_ROOF_ID
import com.example.data.model.EMPTY_SOIL_RESET_MS
import com.example.data.model.GardenPlot
import com.example.data.model.shouldResetSoil
import com.example.ui.farm3d.Farm3DWorld
import com.google.firebase.Timestamp
import org.junit.Assert.*
import org.junit.Test

class SoilAndRoofTest {
    @Test fun emptySoilExpiresAtSixHoursButPlantedSoilDoesNot() {
        val plot = GardenPlot(createdAt = Timestamp(1000L, 0))
        val expiry = 1_000_000L + EMPTY_SOIL_RESET_MS
        assertFalse(plot.shouldResetSoil(expiry - 1))
        assertTrue(plot.shouldResetSoil(expiry))
        assertFalse(plot.copy(species = "carrot").shouldResetSoil(expiry))
        assertFalse(plot.copy(updatedAt = Timestamp(1001L, 0)).shouldResetSoil(expiry))
        assertFalse(GardenPlot().shouldResetSoil(expiry))
    }

    @Test fun defaultRoofCanBeReplacedAndRemovedWithoutReappearing() {
        val roof = Farm3DWorld.effectiveRoofs(emptyList(), 0f, 0f).single()
        assertEquals(BASE_HOUSE_ROOF_ID, roof.id)
        assertEquals("flat", Farm3DWorld.effectiveRoofs(listOf(roof.copy(style = "flat").encode()), 0f, 0f).single().style)
        assertTrue(Farm3DWorld.effectiveRoofs(listOf(roof.copy(style = "none").encode()), 0f, 0f).isEmpty())
    }
}
