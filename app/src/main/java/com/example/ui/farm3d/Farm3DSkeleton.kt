package com.example.ui.farm3d

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure Kotlin G5/G6/G7 skeletal animation, pose blending, matrix palette computation,
 * height-aware attachment socket resolution, and analytical 2-bone limb IK helpers.
 *
 * Zero Android native Matrix stubs so every solver is deterministic and JVM-testable.
 */
object Farm3DSkeleton {

    data class Quat(val x: Float, val y: Float, val z: Float, val w: Float) {
        fun normalized(): Quat {
            val len = sqrt(x * x + y * y + z * z + w * w)
            return if (len.isFinite() && len > 1e-6f) Quat(x / len, y / len, z / len, w / len) else IDENTITY
        }

        companion object {
            val IDENTITY = Quat(0f, 0f, 0f, 1f)

            fun fromAxisAngle(ax: Float, ay: Float, az: Float, angleRad: Float): Quat {
                val len = sqrt(ax * ax + ay * ay + az * az)
                if (len < 1e-6f) return IDENTITY
                val half = angleRad * 0.5f
                val s = sin(half) / len
                return Quat(ax * s, ay * s, az * s, cos(half)).normalized()
            }
        }
    }

    data class LocalBonePose(
        val translation: Vec3 = Vec3(0f, 0f, 0f),
        val rotation: Quat = Quat.IDENTITY,
        val scale: Vec3 = Vec3(1f, 1f, 1f)
    )

    class SkeletonJoint(
        val name: String,
        val parentIndex: Int,
        val restPose: LocalBonePose = LocalBonePose(),
        val inverseBindMatrix: FloatArray = identityMat4()
    )

    class BoneKeyframes(
        val jointIndex: Int,
        val times: FloatArray,
        val translations: Array<Vec3>? = null,
        val rotations: Array<Quat>? = null,
        val scales: Array<Vec3>? = null
    )

    class AnimationClip(
        val name: String,
        val durationSec: Float,
        val channels: List<BoneKeyframes>
    )

    data class TwoBoneIkResult(
        val jointPos: Vec3,
        val endPos: Vec3,
        val clamped: Boolean
    )

    /** Shortest-path spherical linear interpolation between two unit quaternions. */
    fun slerp(aRaw: Quat, bRaw: Quat, tRaw: Float): Quat {
        val t = tRaw.coerceIn(0f, 1f)
        val a = aRaw.normalized()
        var bx = bRaw.x; var by = bRaw.y; var bz = bRaw.z; var bw = bRaw.w
        val bLen = sqrt(bx * bx + by * by + bz * bz + bw * bw)
        if (bLen > 1e-6f) { bx /= bLen; by /= bLen; bz /= bLen; bw /= bLen } else { return a }

        var dot = a.x * bx + a.y * by + a.z * bz + a.w * bw
        if (dot < 0f) {
            dot = -dot
            bx = -bx; by = -by; bz = -bz; bw = -bw
        }
        if (dot > 0.9995f) {
            return Quat(
                a.x + (bx - a.x) * t,
                a.y + (by - a.y) * t,
                a.z + (bz - a.z) * t,
                a.w + (bw - a.w) * t
            ).normalized()
        }
        val theta0 = acos(dot.coerceIn(-1f, 1f))
        val theta = theta0 * t
        val sinTheta = sin(theta)
        val sinTheta0 = sin(theta0)
        val s0 = cos(theta) - dot * sinTheta / sinTheta0
        val s1 = sinTheta / sinTheta0
        return Quat(
            a.x * s0 + bx * s1,
            a.y * s0 + by * s1,
            a.z * s0 + bz * s1,
            a.w * s0 + bw * s1
        ).normalized()
    }

    /** Evaluates [clip] at [timeSec] over [joints]' rest poses. */
    fun evaluateClipPose(
        joints: List<SkeletonJoint>,
        clip: AnimationClip,
        timeSec: Float,
        loop: Boolean = true
    ): Array<LocalBonePose> {
        val out = Array(joints.size) { i -> joints[i].restPose }
        val dur = clip.durationSec.coerceAtLeast(1e-4f)
        val t = if (loop) {
            val m = timeSec % dur
            if (m < 0f) m + dur else m
        } else {
            timeSec.coerceIn(0f, dur)
        }
        for (ch in clip.channels) {
            val jIdx = ch.jointIndex
            if (jIdx !in out.indices || ch.times.isEmpty()) continue
            val (k0, k1, alpha) = findKeyframeSegment(ch.times, t)
            val base = out[jIdx]
            val tr = ch.translations?.let { arr ->
                val a = arr[k0.coerceIn(0, arr.lastIndex)]
                val b = arr[k1.coerceIn(0, arr.lastIndex)]
                Vec3(
                    a.x + (b.x - a.x) * alpha,
                    a.y + (b.y - a.y) * alpha,
                    a.z + (b.z - a.z) * alpha
                )
            } ?: base.translation
            val rot = ch.rotations?.let { arr ->
                slerp(arr[k0.coerceIn(0, arr.lastIndex)], arr[k1.coerceIn(0, arr.lastIndex)], alpha)
            } ?: base.rotation
            val sc = ch.scales?.let { arr ->
                val a = arr[k0.coerceIn(0, arr.lastIndex)]
                val b = arr[k1.coerceIn(0, arr.lastIndex)]
                Vec3(
                    a.x + (b.x - a.x) * alpha,
                    a.y + (b.y - a.y) * alpha,
                    a.z + (b.z - a.z) * alpha
                )
            } ?: base.scale
            out[jIdx] = LocalBonePose(tr, rot, sc)
        }
        return out
    }

    /** Linearly/spherically blends two poses for smooth idle <-> walk <-> sit <-> sleep transitions. */
    fun blendPoses(
        poseA: Array<LocalBonePose>,
        poseB: Array<LocalBonePose>,
        alphaRaw: Float
    ): Array<LocalBonePose> {
        val alpha = alphaRaw.coerceIn(0f, 1f)
        val count = minOf(poseA.size, poseB.size)
        return Array(count) { i ->
            val a = poseA[i]
            val b = poseB[i]
            LocalBonePose(
                translation = Vec3(
                    a.translation.x + (b.translation.x - a.translation.x) * alpha,
                    a.translation.y + (b.translation.y - a.translation.y) * alpha,
                    a.translation.z + (b.translation.z - a.translation.z) * alpha
                ),
                rotation = slerp(a.rotation, b.rotation, alpha),
                scale = Vec3(
                    a.scale.x + (b.scale.x - a.scale.x) * alpha,
                    a.scale.y + (b.scale.y - a.scale.y) * alpha,
                    a.scale.z + (b.scale.z - a.scale.z) * alpha
                )
            )
        }
    }

    /**
     * Computes flattened world matrices and ready-to-upload skinning matrices (`world * inverseBind`).
     * Supports arbitrary parent ordering (topological fallback) with zero allocations beyond inputs.
     */
    fun computeSkinMatrices(
        joints: List<SkeletonJoint>,
        localPose: Array<LocalBonePose>,
        outWorld: Array<FloatArray>,
        outSkin: Array<FloatArray>
    ) {
        val computed = BooleanArray(joints.size)
        val localMat = FloatArray(16)
        fun resolve(idx: Int) {
            if (computed[idx]) return
            val j = joints[idx]
            val p = localPose[idx]
            if (j.parentIndex in joints.indices && j.parentIndex != idx) {
                resolve(j.parentIndex)
                composeTrs(p, localMat)
                mulMat4(outWorld[j.parentIndex], localMat, outWorld[idx])
            } else {
                composeTrs(p, localMat)
                System.arraycopy(localMat, 0, outWorld[idx], 0, 16)
            }
            mulMat4(outWorld[idx], j.inverseBindMatrix, outSkin[idx])
            computed[idx] = true
        }
        for (i in joints.indices) resolve(i)
    }

    /**
     * Resolves a height- and weight-scaled world socket position (hand grip, hip seat, head anchor)
     * from a local offset attached to a bone world matrix.
     */
    fun resolveScaledSocket(
        boneWorldMat: FloatArray,
        localOffset: Vec3,
        avatarHeightScale: Float = 1f,
        avatarBodyWidthScale: Float = 1f
    ): Vec3 {
        val h = avatarHeightScale.coerceIn(0.75f, 1.30f)
        val w = avatarBodyWidthScale.coerceIn(0.75f, 1.40f)
        val lx = localOffset.x * w
        val ly = localOffset.y * h
        val lz = localOffset.z * w
        return Vec3(
            boneWorldMat[0] * lx + boneWorldMat[4] * ly + boneWorldMat[8] * lz + boneWorldMat[12],
            boneWorldMat[1] * lx + boneWorldMat[5] * ly + boneWorldMat[9] * lz + boneWorldMat[13],
            boneWorldMat[2] * lx + boneWorldMat[6] * ly + boneWorldMat[10] * lz + boneWorldMat[14]
        )
    }

    /**
     * Analytical 2-bone limb IK solver (arm or leg) clamping smoothly when [target] exceeds reach
     * and bending cleanly along [poleDir] (e.g. elbow back/out, knee forward).
     */
    fun solveTwoBoneIk(
        root: Vec3,
        target: Vec3,
        upperLen: Float,
        lowerLen: Float,
        poleDir: Vec3
    ): TwoBoneIkResult {
        val l1 = upperLen.coerceAtLeast(1e-3f)
        val l2 = lowerLen.coerceAtLeast(1e-3f)
        val dx = target.x - root.x
        val dy = target.y - root.y
        val dz = target.z - root.z
        val rawDist = sqrt(dx * dx + dy * dy + dz * dz)
        val minReach = abs(l1 - l2) + 1e-3f
        val maxReach = (l1 + l2) - 1e-3f
        val clamped = rawDist > maxReach || rawDist < minReach
        val dist = rawDist.coerceIn(minReach, maxReach)

        val dirX: Float; val dirY: Float; val dirZ: Float
        if (rawDist > 1e-5f) {
            dirX = dx / rawDist; dirY = dy / rawDist; dirZ = dz / rawDist
        } else {
            dirX = 0f; dirY = -1f; dirZ = 0f
        }

        // Law of cosines for upper-limb projection along root -> target axis
        val along = ((l1 * l1 - l2 * l2 + dist * dist) / (2f * dist)).coerceIn(-l1, l1)
        val bendSq = (l1 * l1 - along * along).coerceAtLeast(0f)
        val bend = sqrt(bendSq)

        // Gram-Schmidt orthogonalize poleDir against root->target axis
        val pDot = poleDir.x * dirX + poleDir.y * dirY + poleDir.z * dirZ
        var px = poleDir.x - dirX * pDot
        var py = poleDir.y - dirY * pDot
        var pz = poleDir.z - dirZ * pDot
        val pLen = sqrt(px * px + py * py + pz * pz)
        if (pLen > 1e-5f) {
            px /= pLen; py /= pLen; pz /= pLen
        } else {
            // Deterministic fallback perpendicular axis
            val ax = if (abs(dirY) < 0.9f) 0f else 1f
            val ay = if (abs(dirY) < 0.9f) 1f else 0f
            val az = 0f
            px = dirY * az - dirZ * ay
            py = dirZ * ax - dirX * az
            pz = dirX * ay - dirY * ax
            val fLen = sqrt(px * px + py * py + pz * pz).coerceAtLeast(1e-5f)
            px /= fLen; py /= fLen; pz /= fLen
        }

        val joint = Vec3(
            root.x + dirX * along + px * bend,
            root.y + dirY * along + py * bend,
            root.z + dirZ * along + pz * bend
        )
        val end = Vec3(
            root.x + dirX * dist,
            root.y + dirY * dist,
            root.z + dirZ * dist
        )
        return TwoBoneIkResult(jointPos = joint, endPos = end, clamped = clamped)
    }

    fun identityMat4(): FloatArray = floatArrayOf(
        1f, 0f, 0f, 0f,
        0f, 1f, 0f, 0f,
        0f, 0f, 1f, 0f,
        0f, 0f, 0f, 1f
    )

    private fun findKeyframeSegment(times: FloatArray, t: Float): Triple<Int, Int, Float> {
        if (times.size == 1 || t <= times.first()) return Triple(0, 0, 0f)
        if (t >= times.last()) return Triple(times.lastIndex, times.lastIndex, 0f)
        for (i in 0 until times.lastIndex) {
            val t0 = times[i]
            val t1 = times[i + 1]
            if (t <= t1) {
                val span = (t1 - t0).coerceAtLeast(1e-5f)
                return Triple(i, i + 1, ((t - t0) / span).coerceIn(0f, 1f))
            }
        }
        return Triple(times.lastIndex, times.lastIndex, 0f)
    }

    private fun composeTrs(p: LocalBonePose, out: FloatArray) {
        val q = p.rotation.normalized()
        val x2 = q.x + q.x; val y2 = q.y + q.y; val z2 = q.z + q.z
        val xx = q.x * x2; val xy = q.x * y2; val xz = q.x * z2
        val yy = q.y * y2; val yz = q.y * z2; val zz = q.z * z2
        val wx = q.w * x2; val wy = q.w * y2; val wz = q.w * z2
        val sx = p.scale.x; val sy = p.scale.y; val sz = p.scale.z
        out[0] = (1f - (yy + zz)) * sx; out[1] = (xy + wz) * sx; out[2] = (xz - wy) * sx; out[3] = 0f
        out[4] = (xy - wz) * sy; out[5] = (1f - (xx + zz)) * sy; out[6] = (yz + wx) * sy; out[7] = 0f
        out[8] = (xz + wy) * sz; out[9] = (yz - wx) * sz; out[10] = (1f - (xx + yy)) * sz; out[11] = 0f
        out[12] = p.translation.x; out[13] = p.translation.y; out[14] = p.translation.z; out[15] = 1f
    }

    private fun mulMat4(a: FloatArray, b: FloatArray, out: FloatArray) {
        for (col in 0..3) {
            val c = col * 4
            val b0 = b[c]; val b1 = b[c + 1]; val b2 = b[c + 2]; val b3 = b[c + 3]
            for (row in 0..3) {
                out[c + row] = a[row] * b0 + a[4 + row] * b1 + a[8 + row] * b2 + a[12 + row] * b3
            }
        }
    }

    /** Hamilton product a * b. */
    fun quatMul(a: Quat, b: Quat): Quat = Quat(
        x = a.w * b.x + a.x * b.w + a.y * b.z - a.z * b.y,
        y = a.w * b.y - a.x * b.z + a.y * b.w + a.z * b.x,
        z = a.w * b.z + a.x * b.y - a.y * b.x + a.z * b.w,
        w = a.w * b.w - a.x * b.x - a.y * b.y - a.z * b.z
    )

    /** Inverse (conjugate) of a unit quaternion. */
    fun quatInv(q: Quat): Quat {
        val n = q.normalized()
        return Quat(-n.x, -n.y, -n.z, n.w)
    }

    /**
     * Precomputed rest-pose world rotations for a skeleton rig so cross-rig retargeting
     * runs in O(jointCount) without repeating topological rest traversals each frame.
     */
    class RigRestCache(val joints: List<SkeletonJoint>) {
        val restWorldRotations: Array<Quat> = Array(joints.size) { Quat.IDENTITY }
        val restWorldRotationsInv: Array<Quat> = Array(joints.size) { Quat.IDENTITY }
        val nameToIndex: Map<String, Int> = joints.mapIndexed { idx, j -> j.name.lowercase() to idx }.toMap()
        val topologicalOrder: IntArray = IntArray(joints.size)

        init {
            val visited = BooleanArray(joints.size)
            var cursor = 0
            fun visit(idx: Int) {
                if (visited[idx]) return
                visited[idx] = true
                val parent = joints[idx].parentIndex
                if (parent in joints.indices && parent != idx) {
                    visit(parent)
                }
                topologicalOrder[cursor++] = idx
            }
            for (i in joints.indices) visit(i)

            for (idx in topologicalOrder) {
                val j = joints[idx]
                val lq = j.restPose.rotation.normalized()
                val parent = j.parentIndex
                val wq = if (parent in joints.indices && parent != idx) {
                    quatMul(restWorldRotations[parent], lq).normalized()
                } else {
                    lq
                }
                restWorldRotations[idx] = wq
                restWorldRotationsInv[idx] = quatInv(wq)
            }
        }
    }

    /**
     * Retargets [sourceLocalPose] (authored on [sourceRest]) onto [targetRest] using world-space
     * rotation deltas while strictly preserving every target bone's authored rest translation
     * and scale (except root/pelvis displacement scaled proportionally by pelvis rest height).
     *
     * Eliminates bone stretching and oversized hands/fingers when driving body, hair, and outfit
     * meshes with UAL1 / UAL2 animation libraries whose rest proportions differ.
     */
    fun retargetPose(
        sourceRest: RigRestCache,
        sourceLocalPose: Array<LocalBonePose>,
        targetRest: RigRestCache,
        outTargetLocalPose: Array<LocalBonePose>
    ) {
        val srcCount = sourceRest.joints.size
        val srcWorldCurr = Array(srcCount) { Quat.IDENTITY }
        for (idx in sourceRest.topologicalOrder) {
            val parent = sourceRest.joints[idx].parentIndex
            val lq = sourceLocalPose[idx].rotation.normalized()
            srcWorldCurr[idx] = if (parent in sourceRest.joints.indices && parent != idx) {
                quatMul(srcWorldCurr[parent], lq).normalized()
            } else {
                lq
            }
        }

        val tgtCount = targetRest.joints.size
        val tgtWorldCurr = Array(tgtCount) { Quat.IDENTITY }
        for (tgtIdx in targetRest.topologicalOrder) {
            val tgtJoint = targetRest.joints[tgtIdx]
            val srcIdx = sourceRest.nameToIndex[tgtJoint.name.lowercase()]
            val parent = tgtJoint.parentIndex
            val parentWorldCurr = if (parent in targetRest.joints.indices && parent != tgtIdx) {
                tgtWorldCurr[parent]
            } else {
                Quat.IDENTITY
            }

            if (srcIdx != null && srcIdx in sourceRest.joints.indices) {
                val worldDelta = quatMul(srcWorldCurr[srcIdx], sourceRest.restWorldRotationsInv[srcIdx]).normalized()
                val desiredWorld = quatMul(worldDelta, targetRest.restWorldRotations[tgtIdx]).normalized()
                tgtWorldCurr[tgtIdx] = desiredWorld
                val localRot = if (parent in targetRest.joints.indices && parent != tgtIdx) {
                    quatMul(quatInv(parentWorldCurr), desiredWorld).normalized()
                } else {
                    desiredWorld
                }

                val boneName = tgtJoint.name.lowercase()
                val localTrans = if (boneName == "pelvis" || boneName == "root") {
                    val srcRestT = sourceRest.joints[srcIdx].restPose.translation
                    val srcCurrT = sourceLocalPose[srcIdx].translation
                    val tgtRestT = tgtJoint.restPose.translation
                    val ratio = if (boneName == "pelvis" && abs(srcRestT.z) > 0.2f) {
                        (tgtRestT.z / srcRestT.z).coerceIn(0.65f, 1.45f)
                    } else 1f
                    Vec3(
                        tgtRestT.x + (srcCurrT.x - srcRestT.x) * ratio,
                        tgtRestT.y + (srcCurrT.y - srcRestT.y) * ratio,
                        tgtRestT.z + (srcCurrT.z - srcRestT.z) * ratio
                    )
                } else {
                    tgtJoint.restPose.translation
                }

                outTargetLocalPose[tgtIdx] = LocalBonePose(
                    translation = localTrans,
                    rotation = localRot,
                    scale = tgtJoint.restPose.scale
                )
            } else {
                tgtWorldCurr[tgtIdx] = if (parent in targetRest.joints.indices && parent != tgtIdx) {
                    quatMul(parentWorldCurr, tgtJoint.restPose.rotation).normalized()
                } else {
                    tgtJoint.restPose.rotation.normalized()
                }
                outTargetLocalPose[tgtIdx] = tgtJoint.restPose
            }
        }
    }

    /** Convenience degree helper for quick rotation authoring/tests. */
    fun degToRad(deg: Float): Float = deg * (PI.toFloat() / 180f)
}
