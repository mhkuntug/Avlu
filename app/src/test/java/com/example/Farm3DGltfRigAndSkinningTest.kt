package com.example

import com.example.ui.farm3d.Farm3DGltfRigParser
import com.example.ui.farm3d.Farm3DSkinning
import com.example.ui.farm3d.Vec3
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

@RunWith(RobolectricTestRunner::class)
class Farm3DGltfRigAndSkinningTest {

    @Test
    fun parseRigFromSyntheticGlbExtractsJointsHierarchyAndClips() {
        val glb = buildTwoBoneRiggedGlb()
        val rig = Farm3DGltfRigParser.parseRigFromBytes(glb)
        assertNotNull("Rig parser should parse valid 2-bone GLB", rig)
        rig!!

        assertEquals(2, rig.joints.size)
        assertEquals("Root", rig.joints[0].name)
        assertEquals(-1, rig.joints[0].parentIndex)
        assertEquals("RightHand", rig.joints[1].name)
        assertEquals(0, rig.joints[1].parentIndex)
        assertEquals(1.0f, rig.joints[1].restPose.translation.y, 1e-4f)

        assertEquals(2, rig.clips.size)
        assertNotNull(rig.resolveClipByRole("idle"))
        assertNotNull(rig.resolveClipByRole("walk"))
        assertEquals("Character_Walk", rig.resolveClipByRole("walk")?.name)
        assertEquals(1, rig.findJointIndex("Hand_R", "RightHand"))
    }

    @Test
    fun parseRigFromBundledCharacterAndAnimationGlbsExtracts65JointCanonicalRigs() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        
        // 1. Base female body: 65 joints, 0 clips
        val bodyBytes = context.assets.open("avlu_models/characters/body/body_female.glb").use { it.readBytes() }
        val bodyRig = Farm3DGltfRigParser.parseRigFromBytes(bodyBytes)
        assertNotNull("body_female.glb must parse rig", bodyRig)
        assertEquals(65, bodyRig!!.joints.size)
        assertEquals("root", bodyRig.joints[0].name.lowercase())
        assertEquals(-1, bodyRig.joints[0].parentIndex)
        assertTrue(bodyRig.findJointIndex("head") >= 0)
        assertTrue(bodyRig.findJointIndex("hand_r", "righthand") >= 0)

        // 2. UAL1 animation library: 65 joints, 43 clips
        val ual1Bytes = context.assets.open("avlu_models/animations/ual1_standard.glb").use { it.readBytes() }
        val ual1Rig = Farm3DGltfRigParser.parseRigFromBytes(ual1Bytes)
        assertNotNull("ual1_standard.glb must parse rig", ual1Rig)
        assertEquals(65, ual1Rig!!.joints.size)
        assertEquals(43, ual1Rig.clips.size)
        assertNotNull("UAL1 must contain Idle_Loop", ual1Rig.findClip("Idle_Loop"))
        assertNotNull("UAL1 must contain Walk_Loop", ual1Rig.findClip("Walk_Loop"))
        assertNotNull("UAL1 must resolve idle role", ual1Rig.resolveClipByRole("idle"))
        assertNotNull("UAL1 must resolve walk role", ual1Rig.resolveClipByRole("walk"))

        // 3. UAL2 animation library: 65 joints, 43 clips (farming/actions)
        val ual2Bytes = context.assets.open("avlu_models/animations/ual2_standard.glb").use { it.readBytes() }
        val ual2Rig = Farm3DGltfRigParser.parseRigFromBytes(ual2Bytes)
        assertNotNull("ual2_standard.glb must parse rig", ual2Rig)
        assertEquals(65, ual2Rig!!.joints.size)
        assertEquals(43, ual2Rig.clips.size)
        assertNotNull("UAL2 must contain Farm_Harvest", ual2Rig.findClip("Farm_Harvest"))
        assertNotNull("UAL2 must contain Farm_PlantSeed", ual2Rig.findClip("Farm_PlantSeed"))
        assertNotNull("UAL2 must contain Farm_Watering", ual2Rig.findClip("Farm_Watering"))

        // 4. Animated animal (Alpaca): 46 joints, 13 clips
        val alpacaBytes = context.assets.open("avlu_models/animals/animated/alpaca.glb").use { it.readBytes() }
        val alpacaRig = Farm3DGltfRigParser.parseRigFromBytes(alpacaBytes)
        assertNotNull("alpaca.glb must parse rig", alpacaRig)
        assertEquals(46, alpacaRig!!.joints.size)
        assertEquals(13, alpacaRig.clips.size)
        assertNotNull("Alpaca must contain Idle", alpacaRig.findClip("Idle"))
        assertNotNull("Alpaca must contain Walk", alpacaRig.findClip("Walk"))
        assertNotNull("Alpaca must contain Gallop", alpacaRig.findClip("Gallop"))

        // 5. Farm animal (Cow): 28 joints, 6 clips
        val cowBytes = context.assets.open("avlu_models/animals/farm/cow.glb").use { it.readBytes() }
        val cowRig = Farm3DGltfRigParser.parseRigFromBytes(cowBytes)
        assertNotNull("farm cow.glb must parse rig", cowRig)
        assertEquals(28, cowRig!!.joints.size)
        assertEquals(6, cowRig.clips.size)
        assertNotNull("Farm cow must contain Idle", cowRig.findClip("Idle"))
        assertNotNull("Farm cow must contain Run", cowRig.findClip("Run"))
    }

    @Test
    fun animationPlayerCrossfadesAndSkinsVerticesAccurately() {
        val rig = Farm3DGltfRigParser.parseRigFromBytes(buildTwoBoneRiggedGlb())!!
        val player = Farm3DSkinning.AnimationPlayer(rig)
        val outWorld = Array(rig.joints.size) { FloatArray(16) }
        val outSkin = Array(rig.joints.size) { FloatArray(16) }

        // Start in idle -> bind pose tip at (0, 2, 0).
        player.computeCurrentSkinMatrices(outWorld, outSkin)
        val restPos = floatArrayOf(0f, 2f, 0f)
        val restNorm = floatArrayOf(0f, 1f, 0f)
        val skinnedData = Farm3DSkinning.SkinnedVertexData.create(
            restPositions = restPos,
            restNormals = restNorm,
            joints4 = intArrayOf(1, 0, 0, 0),
            weights4 = floatArrayOf(1f, 0f, 0f, 0f),
            jointCount = rig.joints.size
        )
        val outPos = FloatArray(3)
        val outNorm = FloatArray(3)
        Farm3DSkinning.skinVertices(skinnedData, outSkin, outPos, outNorm)
        assertEquals(0f, outPos[0], 1e-3f)
        assertEquals(2f, outPos[1], 1e-3f)
        assertEquals(0f, outPos[2], 1e-3f)

        // Crossfade to walk (rotates RightHand joint +90 deg around Z at t=0.5s).
        assertTrue(player.crossfadeToRole("walk", fadeSec = 0.2f, loop = true))
        assertTrue(player.isCrossfading)
        player.step(0.1f) // halfway through crossfade
        player.computeCurrentSkinMatrices(outWorld, outSkin)
        Farm3DSkinning.skinVertices(skinnedData, outSkin, outPos, outNorm)
        assertTrue("Crossfade should stay finite and start moving tip toward -X", outPos[0] < -0.05f && outPos[0].isFinite())

        // Finish crossfade and reach peak walk frame (t=0.5s).
        player.step(0.2f)
        assertFalse(player.isCrossfading)
        player.step(0.2f)
        player.computeCurrentSkinMatrices(outWorld, outSkin)
        Farm3DSkinning.skinVertices(skinnedData, outSkin, outPos, outNorm)
        assertTrue("At +90 deg Z rotation around (0,1,0), tip should swing well into -X", outPos[0] < -0.8f)
        assertTrue("Tip Y should lower toward pivot height 1.0", outPos[1] < 1.3f)

        val nLen = sqrt(outNorm[0] * outNorm[0] + outNorm[1] * outNorm[1] + outNorm[2] * outNorm[2])
        assertEquals(1f, nLen, 1e-3f)

        // Verify height-scaled hand socket resolves near the rotated RightHand.
        val socket = player.resolveSocketByJointHints(
            outWorld = outWorld,
            localOffset = Vec3(0f, 0.2f, 0f),
            avatarHeightScale = 1.2f,
            avatarBodyWidthScale = 1.0f,
            "RightHand"
        )
        assertNotNull(socket)
        assertTrue(socket!!.x < -0.15f && socket.y.isFinite())
    }

    @Test
    fun skinVerticesNormalizesUnbalancedWeightsAndClampsInvalidJoints() {
        val identity = floatArrayOf(
            1f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f,
            0f, 0f, 1f, 0f,
            0f, 0f, 0f, 1f
        )
        val shifted = floatArrayOf(
            1f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f,
            0f, 0f, 1f, 0f,
            4f, 0f, 0f, 1f
        )
        val data = Farm3DSkinning.SkinnedVertexData.create(
            restPositions = floatArrayOf(0f, 0f, 0f, 1f, 0f, 0f),
            restNormals = floatArrayOf(0f, 1f, 0f, 0f, 1f, 0f),
            // v0: unbalanced 2:2 weights across joints 0 & 1; v1: zero weights + out-of-range joint.
            joints4 = intArrayOf(0, 1, 99, -3, 77, 0, 0, 0),
            weights4 = intArrayOf(2, 2, 0, 0, 0, 0, 0, 0).map { it.toFloat() }.toFloatArray(),
            jointCount = 2
        )
        val outPos = FloatArray(6)
        val outNorm = FloatArray(6)
        Farm3DSkinning.skinVertices(data, arrayOf(identity, shifted), outPos, outNorm)
        assertEquals(2f, outPos[0], 1e-4f)
        assertEquals(1f, outPos[3], 1e-4f)
    }

    @Test
    fun staticOrCorruptBytesReturnNullSafely() {
        assertNull(Farm3DGltfRigParser.parseRigFromBytes(ByteArray(0)))
        assertNull(Farm3DGltfRigParser.parseRigFromBytes("not json".toByteArray()))
        val staticGltf = """{"asset":{"version":"2.0"},"nodes":[{"name":"Rock"}]}""".toByteArray()
        assertNull(Farm3DGltfRigParser.parseRigFromBytes(staticGltf))
    }

    private fun buildTwoBoneRiggedGlb(): ByteArray {
        val bin = ByteArrayOutputStream()
        fun writeFloats(vararg values: Float): Pair<Int, Int> {
            val offset = bin.size()
            val bb = ByteBuffer.allocate(values.size * 4).order(ByteOrder.LITTLE_ENDIAN)
            for (v in values) bb.putFloat(v)
            bin.write(bb.array())
            return offset to values.size * 4
        }

        // Joint 0 rest world Y=0 -> IBM identity; Joint 1 rest world Y=1 -> IBM translates Y by -1.
        val (ibmOff, ibmLen) = writeFloats(
            1f, 0f, 0f, 0f,  0f, 1f, 0f, 0f,  0f, 0f, 1f, 0f,  0f, 0f, 0f, 1f,
            1f, 0f, 0f, 0f,  0f, 1f, 0f, 0f,  0f, 0f, 1f, 0f,  0f, -1f, 0f, 1f
        )
        val (timesOff, timesLen) = writeFloats(0f, 0.5f, 1.0f)
        val half = (PI / 4.0).toFloat() // 90 deg rotation around Z
        val (idleRotOff, idleRotLen) = writeFloats(
            0f, 0f, 0f, 1f,
            0f, 0f, 0f, 1f,
            0f, 0f, 0f, 1f
        )
        val (walkRotOff, walkRotLen) = writeFloats(
            0f, 0f, 0f, 1f,
            0f, 0f, sin(half), cos(half),
            0f, 0f, 0f, 1f
        )
        while (bin.size() % 4 != 0) bin.write(0)
        val binBytes = bin.toByteArray()

        val json = """
            {
              "asset": { "version": "2.0" },
              "nodes": [
                { "name": "Root", "children": [1] },
                { "name": "RightHand", "translation": [0, 1, 0] }
              ],
              "skins": [
                { "joints": [0, 1], "inverseBindMatrices": 0 }
              ],
              "buffers": [ { "byteLength": ${binBytes.size} } ],
              "bufferViews": [
                { "buffer": 0, "byteOffset": $ibmOff, "byteLength": $ibmLen },
                { "buffer": 0, "byteOffset": $timesOff, "byteLength": $timesLen },
                { "buffer": 0, "byteOffset": $idleRotOff, "byteLength": $idleRotLen },
                { "buffer": 0, "byteOffset": $walkRotOff, "byteLength": $walkRotLen }
              ],
              "accessors": [
                { "bufferView": 0, "componentType": 5126, "count": 2, "type": "MAT4" },
                { "bufferView": 1, "componentType": 5126, "count": 3, "type": "SCALAR" },
                { "bufferView": 2, "componentType": 5126, "count": 3, "type": "VEC4" },
                { "bufferView": 3, "componentType": 5126, "count": 3, "type": "VEC4" }
              ],
              "animations": [
                {
                  "name": "Idle",
                  "samplers": [ { "input": 1, "output": 2, "interpolation": "LINEAR" } ],
                  "channels": [ { "sampler": 0, "target": { "node": 1, "path": "rotation" } } ]
                },
                {
                  "name": "Character_Walk",
                  "samplers": [ { "input": 1, "output": 3, "interpolation": "LINEAR" } ],
                  "channels": [ { "sampler": 0, "target": { "node": 1, "path": "rotation" } } ]
                }
              ]
            }
        """.trimIndent().toByteArray(Charsets.UTF_8)

        val paddedJsonLen = ((json.size + 3) / 4) * 4
        val paddedJson = ByteArray(paddedJsonLen) { ' '.code.toByte() }
        System.arraycopy(json, 0, paddedJson, 0, json.size)

        val totalLen = 12 + 8 + paddedJson.size + 8 + binBytes.size
        val out = ByteBuffer.allocate(totalLen).order(ByteOrder.LITTLE_ENDIAN)
        out.putInt(0x46546C67) // glTF
        out.putInt(2)          // version 2
        out.putInt(totalLen)
        out.putInt(paddedJson.size)
        out.putInt(0x4E4F534A) // JSON
        out.put(paddedJson)
        out.putInt(binBytes.size)
        out.putInt(0x004E4942) // BIN
        out.put(binBytes)
        return out.array()
    }
}
