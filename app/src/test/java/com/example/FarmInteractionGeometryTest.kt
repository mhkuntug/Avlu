package com.example

import com.example.ui.farm3d.*
import com.example.data.model.*
import org.junit.Assert.*
import org.junit.Test

class FarmInteractionGeometryTest {
    @Test fun singleOccupantDoesNotLiftEmptyHalf() {
        assertEquals(1, coverSeatMask(-0.46f,0f,0.0,1.0,false))
        assertEquals(2, coverSeatMask(0f,-0.46f,90.0,1.0,false))
        assertEquals(2, coverSeatMask(-0.46f,0f,0.0,1.0,true))
        assertEquals(0, coverSeatMask(3f,3f,0.0,1.0,false))
        assertEquals(1f,coverBodyLift(-0.46f,0.46f,0.095f,1),0.001f)
        assertTrue(coverBodyLift(0.46f,0.46f,0.095f,1)<0.001f)
        assertEquals(1f,coverBodyLift(0.46f,0.46f,0.095f,3),0.001f)
    }
    @Test fun doorOpensAndClosesGradually() {
        val mid = advanceDoorProgress(0f,true,0.1f)
        assertTrue(mid in 0.1f..0.9f)
        assertEquals(1f,advanceDoorProgress(mid,true,1f),0f)
        assertEquals(0f,advanceDoorProgress(mid,false,1f),0f)
    }
    @Test fun cartParkingRetainsSignedPositionAndCargo() {
        val cart = GardenDecor(accessoryId="wheelbarrow",posX=-0.243125,posY=0.412345,rotationDeg=-120.25)
        val data = wheelbarrowParkingData(cart,6)
        val restored = GardenDecor(accessoryId="wheelbarrow").withWheelbarrowParking(data)
        assertEquals(cart.posX,restored.posX,0.000001)
        assertEquals(cart.posY,restored.posY,0.000001)
        assertEquals(cart.rotationDeg,restored.rotationDeg,0.001)
        assertEquals(6L,data[WHEELBARROW_LOGS_KEY] ?: -1L)
    }
}
