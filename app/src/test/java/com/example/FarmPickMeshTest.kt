package com.example

import com.example.ui.farm3d.FarmPickMesh
import com.example.ui.farm3d.Farm3DWorld
import com.example.ui.farm3d.Ray3D
import com.example.ui.farm3d.Vec3
import org.junit.Assert.*
import org.junit.Test

class FarmPickMeshTest {
    @Test fun onlyActualTrianglesAreSelectable() {
        val mesh = FarmPickMesh(floatArrayOf(0f,0f,0f, 1f,0f,0f, 0f,0f,1f))
        val hit = mesh.hit(Ray3D(Vec3(0.2f,3f,0.2f),Vec3(0f,-1f,0f)))
        assertEquals(3f, hit!!, 0.001f)
        assertNull(mesh.hit(Ray3D(Vec3(0.9f,3f,0.9f),Vec3(0f,-1f,0f))))
        assertNull(mesh.hit(Ray3D(Vec3(0.2f,3f,0.2f),Vec3(0f,-1f,0f)),2f))
    }

    @Test fun diagonalCutawayLowersBothFacingWalls() {
        assertTrue(Farm3DWorld.cutawayWallHeight("hw_south_left","cutaway",45f)<1f)
        assertTrue(Farm3DWorld.cutawayWallHeight("hw_east_kitchen","cutaway",45f)<1f)
        assertEquals(Farm3DWorld.WALL_HEIGHT,Farm3DWorld.cutawayWallHeight("hw_north_bed","cutaway",45f),0f)
        assertEquals(Farm3DWorld.WALL_HEIGHT,Farm3DWorld.cutawayWallHeight("hw_east_kitchen","closed",45f),0f)
    }
}
