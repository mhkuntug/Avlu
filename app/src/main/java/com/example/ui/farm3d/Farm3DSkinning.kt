package com.example.ui.farm3d

import kotlin.math.sqrt

/**
 * Pure Kotlin G5 linear-blend vertex skinning (GLES 2.0 safe — no GPU bone uniform limit),
 * smooth crossfade animation playback, and height/body-width-scaled socket lookup.
 */
object Farm3DSkinning {

    /**
     * Per-vertex bind-pose skinning buffers (up to 4 joint influences per vertex).
     * Weights are automatically normalized to sum to 1.0 when built via [create].
     */
    class SkinnedVertexData private constructor(
        val vertexCount: Int,
        val restPositions: FloatArray,
        val restNormals: FloatArray,
        val joints4: IntArray,
        val weights4: FloatArray,
        val morphSizeDeltas: FloatArray? = null
    ) {
        val hasSizeMorph: Boolean get() = morphSizeDeltas != null

        companion object {
            fun create(
                restPositions: FloatArray,
                restNormals: FloatArray,
                joints4: IntArray,
                weights4: FloatArray,
                jointCount: Int,
                morphSizeDeltas: FloatArray? = null
            ): SkinnedVertexData {
                val vCount = restPositions.size / 3
                require(restNormals.size >= vCount * 3) { "restNormals shorter than vertexCount * 3" }
                require(joints4.size >= vCount * 4) { "joints4 shorter than vertexCount * 4" }
                require(weights4.size >= vCount * 4) { "weights4 shorter than vertexCount * 4" }
                val cleanMorph = morphSizeDeltas?.takeIf { it.size >= vCount * 3 }?.copyOf(vCount * 3)
                val safeMaxJoint = (jointCount - 1).coerceAtLeast(0)
                val cleanJoints = IntArray(vCount * 4)
                val cleanWeights = FloatArray(vCount * 4)
                for (v in 0 until vCount) {
                    val base = v * 4
                    var sum = 0f
                    for (k in 0 until 4) {
                        val j = joints4[base + k].coerceIn(0, safeMaxJoint)
                        val w = weights4[base + k].let { if (it.isFinite() && it > 0f) it else 0f }
                        cleanJoints[base + k] = j
                        cleanWeights[base + k] = w
                        sum += w
                    }
                    if (sum > 1e-6f) {
                        val inv = 1f / sum
                        for (k in 0 until 4) cleanWeights[base + k] *= inv
                    } else {
                        cleanJoints[base] = 0
                        cleanWeights[base] = 1f
                    }
                }
                return SkinnedVertexData(
                    vertexCount = vCount,
                    restPositions = restPositions.copyOf(vCount * 3),
                    restNormals = restNormals.copyOf(vCount * 3),
                    joints4 = cleanJoints,
                    weights4 = cleanWeights,
                    morphSizeDeltas = cleanMorph
                )
            }
        }
    }

    /**
     * Applies optional `Size` morph delta + 4-bone linear blend skinning (LBS) using column-major
     * [skinMatrices] (`world * inverseBind`). Writes transformed positions and re-normalized normals
     * into caller-owned [outPositions] and [outNormals] (zero allocations per frame).
     */
    fun skinVertices(
        data: SkinnedVertexData,
        skinMatrices: Array<FloatArray>,
        outPositions: FloatArray,
        outNormals: FloatArray,
        sizeMorphWeight: Float = 0f
    ) {
        val count = data.vertexCount
        val maxMat = skinMatrices.size - 1
        if (maxMat < 0) return
        val morph = data.morphSizeDeltas
        val wMorph = if (morph != null && sizeMorphWeight.isFinite()) sizeMorphWeight.coerceIn(0f, 1f) else 0f

        for (v in 0 until count) {
            val pBase = v * 3
            val jBase = v * 4
            val px = if (morph != null && wMorph > 0f) data.restPositions[pBase] + morph[pBase] * wMorph else data.restPositions[pBase]
            val py = if (morph != null && wMorph > 0f) data.restPositions[pBase + 1] + morph[pBase + 1] * wMorph else data.restPositions[pBase + 1]
            val pz = if (morph != null && wMorph > 0f) data.restPositions[pBase + 2] + morph[pBase + 2] * wMorph else data.restPositions[pBase + 2]
            val nx = data.restNormals[pBase]
            val ny = data.restNormals[pBase + 1]
            val nz = data.restNormals[pBase + 2]

            var ox = 0f; var oy = 0f; var oz = 0f
            var onx = 0f; var ony = 0f; var onz = 0f

            for (k in 0 until 4) {
                val w = data.weights4[jBase + k]
                if (w <= 0f) continue
                val m = skinMatrices[data.joints4[jBase + k].coerceIn(0, maxMat)]
                ox += (m[0] * px + m[4] * py + m[8] * pz + m[12]) * w
                oy += (m[1] * px + m[5] * py + m[9] * pz + m[13]) * w
                oz += (m[2] * px + m[6] * py + m[10] * pz + m[14]) * w

                onx += (m[0] * nx + m[4] * ny + m[8] * nz) * w
                ony += (m[1] * nx + m[5] * ny + m[9] * nz) * w
                onz += (m[2] * nx + m[6] * ny + m[10] * nz) * w
            }

            outPositions[pBase] = ox
            outPositions[pBase + 1] = oy
            outPositions[pBase + 2] = oz

            val nLen = sqrt(onx * onx + ony * ony + onz * onz)
            if (nLen > 1e-6f) {
                outNormals[pBase] = onx / nLen
                outNormals[pBase + 1] = ony / nLen
                outNormals[pBase + 2] = onz / nLen
            } else {
                outNormals[pBase] = 0f
                outNormals[pBase + 1] = 1f
                outNormals[pBase + 2] = 0f
            }
        }
    }

    /**
     * Stateful character animation player supporting looping, one-shot clips, and smooth
     * SLERP crossfade blending between locomotion/action states (idle <-> walk <-> sit <-> sleep).
     */
    class AnimationPlayer(val rig: PreparedGltfRig) {
        var currentClip: Farm3DSkeleton.AnimationClip? = rig.resolveClipByRole("idle") ?: rig.clips.firstOrNull()
            private set
        var playbackTimeSec: Float = 0f
            private set
        var looping: Boolean = true
            private set
        var holdAtStart: Boolean = false
            private set

        private var fadeFromPose: Array<Farm3DSkeleton.LocalBonePose>? = null
        private var fadeElapsedSec: Float = 0f
        private var fadeDurationSec: Float = 0f

        val isCrossfading: Boolean
            get() = fadeFromPose != null && fadeDurationSec > 0f && fadeElapsedSec < fadeDurationSec

        fun crossfadeTo(
            clip: Farm3DSkeleton.AnimationClip?,
            fadeSec: Float = 0.18f,
            loop: Boolean = true,
            holdAtStart: Boolean = false
        ) {
            if (clip == null) {
                looping = loop
                this.holdAtStart = holdAtStart
                return
            }
            if (clip === currentClip) {
                val changedHold = this.holdAtStart != holdAtStart
                looping = loop
                this.holdAtStart = holdAtStart
                if (changedHold) {
                    playbackTimeSec = 0f
                }
                return
            }
            if (fadeSec > 0.001f) {
                fadeFromPose = evaluateLocalPose()
                fadeDurationSec = fadeSec
                fadeElapsedSec = 0f
            } else {
                fadeFromPose = null
                fadeDurationSec = 0f
                fadeElapsedSec = 0f
            }
            currentClip = clip
            playbackTimeSec = 0f
            looping = loop
            this.holdAtStart = holdAtStart
        }

        fun crossfadeToRole(role: String, fadeSec: Float = 0.18f, loop: Boolean = true): Boolean {
            val clip = rig.resolveClipByRole(role) ?: return false
            crossfadeTo(clip, fadeSec, loop)
            return true
        }

        fun step(dtSec: Float) {
            val dt = dtSec.coerceIn(0f, 0.25f)
            if (holdAtStart) {
                playbackTimeSec = 0f
            } else {
                playbackTimeSec += dt
            }
            if (fadeFromPose != null) {
                fadeElapsedSec += dt
                if (fadeElapsedSec >= fadeDurationSec) {
                    fadeFromPose = null
                    fadeDurationSec = 0f
                    fadeElapsedSec = 0f
                }
            }
        }

        fun evaluateLocalPose(): Array<Farm3DSkeleton.LocalBonePose> {
            val clip = currentClip
            val targetPose = if (clip != null) {
                val sampleTime = if (holdAtStart) 0f else playbackTimeSec
                Farm3DSkeleton.evaluateClipPose(
                    rig.joints,
                    clip,
                    sampleTime,
                    loop = if (holdAtStart) false else looping
                )
            } else {
                Array(rig.joints.size) { i -> rig.joints[i].restPose }
            }
            val from = fadeFromPose
            return if (from != null && fadeDurationSec > 0f) {
                val alpha = (fadeElapsedSec / fadeDurationSec).coerceIn(0f, 1f)
                Farm3DSkeleton.blendPoses(from, targetPose, alpha)
            } else {
                targetPose
            }
        }

        fun computeCurrentSkinMatrices(
            outWorld: Array<FloatArray>,
            outSkin: Array<FloatArray>
        ) {
            val pose = evaluateLocalPose()
            Farm3DSkeleton.computeSkinMatrices(rig.joints, pose, outWorld, outSkin)
        }

        /**
         * Resolves a world-space attachment socket (e.g. hand grip for axe/watering can/coffee cup
         * or head anchor for hats) scaled to the avatar's height and body width.
         */
        fun resolveSocketByJointHints(
            outWorld: Array<FloatArray>,
            localOffset: Vec3,
            avatarHeightScale: Float = 1f,
            avatarBodyWidthScale: Float = 1f,
            vararg nameHints: String
        ): Vec3? {
            val idx = rig.findJointIndex(*nameHints)
            if (idx !in outWorld.indices) return null
            return Farm3DSkeleton.resolveScaledSocket(
                boneWorldMat = outWorld[idx],
                localOffset = localOffset,
                avatarHeightScale = avatarHeightScale,
                avatarBodyWidthScale = avatarBodyWidthScale
            )
        }
    }
}
