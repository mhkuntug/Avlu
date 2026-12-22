package com.example

import com.example.ui.farm3d.*
import com.example.data.model.*
import org.junit.Assert.*
import org.junit.Test

class FarmCameraAndCarryTest {
    @Test fun arrowsFollowAllEightCameraDirections() {
        val expected = listOf(1f to 0f,1f to -1f,0f to -1f,-1f to -1f,-1f to 0f,-1f to 1f,0f to 1f,1f to 1f)
        for (i in 0..7) {
            val yaw=i*45f
            assertEquals(expected[i],cameraRelativeStep(1f,0f,yaw).let { (x,z) -> (if(x==0f) 0f else x) to (if(z==0f) 0f else z) })
            val (x,z)=cameraRelativeStep(0f,-1f,yaw)
            val (rx,rz)=expected[i]
            assertEquals(rz,x,0.001f)
            assertEquals(-rx,z,0.001f)
        }
    }
    @Test fun customBuildingHidesFacingPairAndKeepsOppositePair() {
        val walls=listOf(
            HouseWallSegment("north",0f,0f,4f,0f),
            HouseWallSegment("south",0f,4f,4f,4f),
            HouseWallSegment("west",0f,0f,0f,4f),
            HouseWallSegment("east",4f,0f,4f,4f))
        val h=Farm3DWorld.customCutawayHeights(walls,"cutaway",45f)
        assertEquals(0.18f,h.getValue("east"),0.001f)
        assertEquals(0.18f,h.getValue("south"),0.001f)
        assertEquals(Farm3DWorld.WALL_HEIGHT,h.getValue("north"),0.001f)
        assertEquals(Farm3DWorld.WALL_HEIGHT,h.getValue("west"),0.001f)
        val reversed=Farm3DWorld.customCutawayHeights(walls,"cutaway",225f)
        assertEquals(0.18f,reversed.getValue("north"),0.001f)
        assertEquals(0.18f,reversed.getValue("west"),0.001f)
        assertEquals(Farm3DWorld.WALL_HEIGHT,reversed.getValue("east"),0.001f)
    }
    @Test fun occupiedHandsBlockUnrelatedActionsNotTransport() {
        assertFalse(carriedActionAllowed(true,false,"chop_tree","garden"))
        assertTrue(carriedActionAllowed(true,false,"load_logs","garden"))
        assertTrue(carriedActionAllowed(true,false,"idle","garden"))
        assertFalse(carriedActionAllowed(false,true,"prep_chop","house"))
        assertTrue(carriedActionAllowed(false,true,"pour_water","house"))
        assertFalse(carriedActionAllowed(false,true,"water","garden"))
        assertTrue(carriedActionAllowed(false,false,"chop_tree","garden"))
    }
    @Test fun bucketPreservesWaterAndSignedCoordinates() {
        val b=ParkedWaterBucket(-23.25f,4.14f,3L)
        val decoded=ParkedWaterBucket.decode(b.encode())!!
        assertEquals(b.x,decoded.x,0.01f)
        assertEquals(b.z,decoded.z,0.01f)
        assertEquals(b.charges,decoded.charges)
        assertNull(ParkedWaterBucket.decode(null))
        assertEquals(b.encode(),decoded.encode())
    }
    @Test fun sideSwingReturnsSmoothly() {
        assertEquals(treeChopSweep(0f),treeChopSweep(1f),0.001f)
        assertTrue(treeChopSweep(0.45f)>45f)
        assertTrue(treeChopSweep(0.65f)<-40f)
    }
}
