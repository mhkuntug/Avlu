package com.example.ui.farm3d

import kotlin.math.abs

/** Broad-phase bounds followed by exact visible-model triangle intersections. */
class FarmPickMesh(private val points: FloatArray) {
    private val bounds = FloatArray(6) { if (it < 3) Float.POSITIVE_INFINITY else Float.NEGATIVE_INFINITY }
    init {
        for (i in points.indices step 3) for (a in 0..2) {
            bounds[a] = minOf(bounds[a], points[i+a])
            bounds[a+3] = maxOf(bounds[a+3], points[i+a])
        }
    }

    fun hit(ray: Ray3D, limit: Float = Float.MAX_VALUE): Float? {
        val box = Farm3DWorld.intersectRayAABB(ray, bounds[0]-0.001f, bounds[1]-0.001f,
            bounds[2]-0.001f, bounds[3]+0.001f, bounds[4]+0.001f, bounds[5]+0.001f) ?: return null
        if (box > limit) return null
        var best = limit
        val o = ray.origin; val d = ray.dir
        for (i in 0..points.size-9 step 9) {
            val ax = points[i]; val ay = points[i+1]; val az = points[i+2]
            val ux = points[i+3]-ax; val uy = points[i+4]-ay; val uz = points[i+5]-az
            val vx = points[i+6]-ax; val vy = points[i+7]-ay; val vz = points[i+8]-az
            val px = d.y*vz-d.z*vy; val py = d.z*vx-d.x*vz; val pz = d.x*vy-d.y*vx
            val det = ux*px+uy*py+uz*pz
            if (abs(det)<1e-7f) continue
            val inv=1f/det
            val tx=o.x-ax; val ty=o.y-ay; val tz=o.z-az
            val u=(tx*px+ty*py+tz*pz)*inv
            if (u<0f || u>1f) continue
            val qx=ty*uz-tz*uy; val qy=tz*ux-tx*uz; val qz=tx*uy-ty*ux
            val v=(d.x*qx+d.y*qy+d.z*qz)*inv
            if (v<0f || u+v>1f) continue
            val t=(vx*qx+vy*qy+vz*qz)*inv
            if (t>=0f && t<best) best=t
        }
        return best.takeIf { it<limit }
    }
}
