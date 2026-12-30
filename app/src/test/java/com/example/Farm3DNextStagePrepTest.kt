package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.GraphicsQuality
import com.example.ui.farm3d.ExternalModelSpec
import com.example.ui.farm3d.Farm3DFoliagePrep
import com.example.ui.farm3d.Farm3DGltfManifest
import com.example.ui.farm3d.Farm3DGltfParser
import com.example.ui.farm3d.Farm3DModelCatalog
import com.example.ui.farm3d.Farm3DQualityProfile
import com.example.ui.farm3d.Farm3DRenderer
import com.example.ui.farm3d.Farm3DSkeleton
import com.example.ui.farm3d.Farm3DWorld
import com.example.ui.farm3d.GltfBounds
import com.example.ui.farm3d.GltfPbrMaterial
import com.example.ui.farm3d.GltfRigMetadata
import com.example.ui.farm3d.GltfSamplerSpec
import com.example.ui.farm3d.ModelCategory
import com.example.ui.farm3d.ModelPivotMode
import com.example.ui.farm3d.PreparedGltfAsset
import com.example.ui.farm3d.PreparedGltfPrimitive
import com.example.ui.farm3d.PreparedGltfTexture
import com.example.ui.farm3d.Vec3
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sqrt

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Farm3DNextStagePrepTest {

    @Test
    fun qualityProfileScalesMonotonicallyAndHandlesSoftwareGlAutoFallback() {
        val low = Farm3DQualityProfile.forQuality(GraphicsQuality.LOW)
        val balanced = Farm3DQualityProfile.forQuality(GraphicsQuality.BALANCED)
        val high = Farm3DQualityProfile.forQuality(GraphicsQuality.HIGH)
        val autoHw = Farm3DQualityProfile.forQuality(GraphicsQuality.AUTO, isSoftwareGl = false)
        val autoSw = Farm3DQualityProfile.forQuality(GraphicsQuality.AUTO, isSoftwareGl = true)

        assertTrue(low.useFastShader)
        assertFalse(balanced.useFastShader)
        assertFalse(high.useFastShader)
        assertFalse(autoHw.useFastShader)
        assertTrue(autoSw.useFastShader)
        assertEquals(GraphicsQuality.AUTO, autoSw.quality)
        assertEquals(low.gltfGpuBudgetBytes, autoSw.gltfGpuBudgetBytes)
        assertEquals(low.targetActiveFps, autoSw.targetActiveFps)
        assertEquals(low.targetIdleFps, autoSw.targetIdleFps)

        assertTrue(low.gltfCpuBudgetBytes < balanced.gltfCpuBudgetBytes)
        assertTrue(balanced.gltfCpuBudgetBytes <= high.gltfCpuBudgetBytes)
        assertTrue(low.gltfGpuBudgetBytes < balanced.gltfGpuBudgetBytes)
        assertTrue(balanced.gltfGpuBudgetBytes < high.gltfGpuBudgetBytes)
        assertTrue(low.foliageDensityScale < balanced.foliageDensityScale)
        assertTrue(balanced.foliageDensityScale < high.foliageDensityScale)
        assertTrue(low.fogEnd < balanced.fogEnd)
        assertTrue(balanced.fogEnd < high.fogEnd)
        assertTrue(low.actorCullDistanceMeters < balanced.actorCullDistanceMeters)
        assertTrue(balanced.actorCullDistanceMeters < high.actorCullDistanceMeters)
        assertEquals(low.actorCullDistanceMeters, autoSw.actorCullDistanceMeters, 1e-4f)

        assertEquals(low.targetFps(true), Farm3DRenderer.targetFpsFor(GraphicsQuality.LOW, true))
        assertEquals(low.targetFps(false), Farm3DRenderer.targetFpsFor(GraphicsQuality.LOW, false))
        assertEquals(high.targetFps(false), Farm3DRenderer.targetFpsFor(GraphicsQuality.HIGH, false))
    }

    @Test
    fun actorCullingAndFpsCapBehavePredictably() {
        val balanced = Farm3DQualityProfile.forQuality(GraphicsQuality.BALANCED)
        assertFalse(Farm3DQualityProfile.shouldCullActor(10f, 0f, 0f, 0f, 20f))
        assertFalse(Farm3DQualityProfile.shouldCullActor(20f, 0f, 0f, 0f, 20f))
        assertTrue(Farm3DQualityProfile.shouldCullActor(20.1f, 0f, 0f, 0f, 20f))
        assertFalse(Farm3DQualityProfile.shouldCullActor(100f, 100f, 0f, 0f, 0f))

        assertEquals(0, Farm3DQualityProfile.normalizeFpsCap(-1))
        assertEquals(0, Farm3DQualityProfile.normalizeFpsCap(45))
        assertEquals(30, Farm3DQualityProfile.normalizeFpsCap(30))
        assertEquals(60, Farm3DQualityProfile.normalizeFpsCap(60))

        assertEquals(60, balanced.effectiveTargetFps(isActive = true, userFpsCap = 0))
        assertEquals(30, balanced.effectiveTargetFps(isActive = false, userFpsCap = 0))
        assertEquals(30, balanced.effectiveTargetFps(isActive = true, userFpsCap = 30))
        assertEquals(30, balanced.effectiveTargetFps(isActive = false, userFpsCap = 30))
        assertEquals(60, balanced.effectiveTargetFps(isActive = true, userFpsCap = 60))
        assertEquals(30, balanced.effectiveTargetFps(isActive = false, userFpsCap = 60))
    }

    @Test
    fun foliageScatterIsDeterministicRespectsExclusionsDensityAndMaxCount() {
        val exclusion = Farm3DWorld.WallBox(minX = -1f, maxX = 1f, minZ = -1f, maxZ = 1f)
        val padding = 0.35f

        val runA = Farm3DFoliagePrep.scatterSparseFoliage(
            minX = -6f, maxX = 6f, minZ = -6f, maxZ = 6f,
            baseSpacingMeters = 1.5f,
            densityScale = 0.8f,
            variantCount = 3,
            exclusions = listOf(exclusion),
            exclusionPadding = padding,
            maxCount = 200,
            seed = 77
        )
        val runB = Farm3DFoliagePrep.scatterSparseFoliage(
            minX = -6f, maxX = 6f, minZ = -6f, maxZ = 6f,
            baseSpacingMeters = 1.5f,
            densityScale = 0.8f,
            variantCount = 3,
            exclusions = listOf(exclusion),
            exclusionPadding = padding,
            maxCount = 200,
            seed = 77
        )
        assertEquals(runA, runB)
        assertTrue("Expected non-empty foliage scatter", runA.isNotEmpty())
        for (inst in runA) {
            val inside = inst.x >= exclusion.minX - padding && inst.x <= exclusion.maxX + padding &&
                inst.z >= exclusion.minZ - padding && inst.z <= exclusion.maxZ + padding
            assertFalse("Foliage instance must stay outside padded exclusion box", inside)
            assertTrue(inst.variantIndex in 0 until 3)
        }

        val lowDensity = Farm3DFoliagePrep.scatterSparseFoliage(
            minX = -6f, maxX = 6f, minZ = -6f, maxZ = 6f,
            baseSpacingMeters = 1.5f, densityScale = 0.35f, variantCount = 2, maxCount = 200, seed = 77
        )
        assertTrue(lowDensity.size < runA.size)

        val capped = Farm3DFoliagePrep.scatterSparseFoliage(
            minX = -6f, maxX = 6f, minZ = -6f, maxZ = 6f,
            baseSpacingMeters = 1.0f, densityScale = 1.0f, variantCount = 2, maxCount = 12, seed = 77
        )
        assertEquals(12, capped.size)
    }

    @Test
    fun grassBendPushesAwayFromActorDropsHeightAndHandlesZeroDistance() {
        val disp = Farm3DFoliagePrep.computeGrassBendAndSway(
            grassX = 0.3f,
            grassZ = 0f,
            phaseOffset = 0.4f,
            animTimeSec = 1.0f,
            windStrength = 0f,
            windDirX = 1f,
            windDirZ = 0f,
            actorPositions = listOf(Farm3DWorld.Point2D(0f, 0f)),
            bendRadiusMeters = 0.8f,
            maxBendMeters = 0.24f
        )
        assertTrue("Grass on +X side of actor should bend outward along +X", disp.offsetX > 0.05f)
        assertTrue("Bent grass should drop slightly in height", disp.heightDrop > 0f)

        val overlapping = Farm3DFoliagePrep.computeGrassBendAndSway(
            grassX = 2f,
            grassZ = 2f,
            phaseOffset = 1.1f,
            animTimeSec = 2.0f,
            windStrength = 1.5f,
            windDirX = 0f,
            windDirZ = 0f,
            actorPositions = listOf(Farm3DWorld.Point2D(2f, 2f), Farm3DWorld.Point2D(2f, 2f)),
            bendRadiusMeters = 0.8f,
            maxBendMeters = 0.24f
        )
        assertTrue(overlapping.offsetX.isFinite() && overlapping.offsetZ.isFinite() && overlapping.heightDrop.isFinite())
        assertTrue(hypot(overlapping.offsetX, overlapping.offsetZ) <= 0.24f * 1.25f + 1e-3f)
    }

    @Test
    fun skeletonSlerpTakesShortestPathAndClipBlendingAndMatricesWorkOutOfOrder() {
        val a = Farm3DSkeleton.Quat.IDENTITY
        val bNeg = Farm3DSkeleton.Quat(0f, 0f, 0f, -1f) // Antipodal equivalent of identity
        val mid = Farm3DSkeleton.slerp(a, bNeg, 0.5f)
        assertTrue("Antipodal slerp must stay near identity w≈1", abs(mid.w) > 0.99f)

        // Child listed BEFORE parent to exercise topological resolve
        val childInvBind = Farm3DSkeleton.identityMat4().also { it[13] = -2f }
        val joints = listOf(
            Farm3DSkeleton.SkeletonJoint(
                name = "hand",
                parentIndex = 1,
                restPose = Farm3DSkeleton.LocalBonePose(translation = Vec3(0f, 1f, 0f)),
                inverseBindMatrix = childInvBind
            ),
            Farm3DSkeleton.SkeletonJoint(
                name = "shoulder",
                parentIndex = -1,
                restPose = Farm3DSkeleton.LocalBonePose(translation = Vec3(0f, 1f, 0f)),
                inverseBindMatrix = Farm3DSkeleton.identityMat4()
            )
        )
        val clip = Farm3DSkeleton.AnimationClip(
            name = "raise",
            durationSec = 2f,
            channels = listOf(
                Farm3DSkeleton.BoneKeyframes(
                    jointIndex = 1,
                    times = floatArrayOf(0f, 2f),
                    translations = arrayOf(Vec3(0f, 1f, 0f), Vec3(0f, 3f, 0f))
                )
            )
        )
        val poseLoop = Farm3DSkeleton.evaluateClipPose(joints, clip, timeSec = 3f, loop = true)
        assertEquals(2f, poseLoop[1].translation.y, 1e-4f)
        val poseClamped = Farm3DSkeleton.evaluateClipPose(joints, clip, timeSec = 5f, loop = false)
        assertEquals(3f, poseClamped[1].translation.y, 1e-4f)

        val blended = Farm3DSkeleton.blendPoses(poseLoop, poseClamped, 0.5f)
        assertEquals(2.5f, blended[1].translation.y, 1e-4f)

        val world = Array(2) { Farm3DSkeleton.identityMat4() }
        val skin = Array(2) { Farm3DSkeleton.identityMat4() }
        Farm3DSkeleton.computeSkinMatrices(joints, poseLoop, world, skin)
        assertEquals(3f, world[0][13], 1e-4f) // shoulder 2 + hand local 1 = 3
        assertEquals(1f, skin[0][13], 1e-4f)  // world 3 + invBind -2 = 1

        val socket = Farm3DSkeleton.resolveScaledSocket(
            boneWorldMat = world[0],
            localOffset = Vec3(0.5f, 1.0f, 0f),
            avatarHeightScale = 1.2f,
            avatarBodyWidthScale = 0.8f
        )
        assertEquals(0.4f, socket.x, 1e-4f)
        assertEquals(4.2f, socket.y, 1e-4f)
    }

    @Test
    fun twoBoneIkClampsOutOfReachBendsAlongPoleAndAvoidsNaN() {
        val root = Vec3(0f, 0f, 0f)
        val reachable = Farm3DSkeleton.solveTwoBoneIk(
            root = root,
            target = Vec3(0f, 1.2f, 0f),
            upperLen = 1f,
            lowerLen = 1f,
            poleDir = Vec3(0f, 0f, 1f)
        )
        assertFalse(reachable.clamped)
        assertEquals(1.2f, reachable.endPos.y, 1e-3f)
        assertTrue("Elbow/knee must bend toward +Z pole", reachable.jointPos.z > 0.5f)
        val upperDist = sqrt(
            reachable.jointPos.x * reachable.jointPos.x +
                reachable.jointPos.y * reachable.jointPos.y +
                reachable.jointPos.z * reachable.jointPos.z
        )
        assertEquals(1f, upperDist, 1e-3f)

        val far = Farm3DSkeleton.solveTwoBoneIk(
            root = root,
            target = Vec3(10f, 0f, 0f),
            upperLen = 1f,
            lowerLen = 1f,
            poleDir = Vec3(0f, 1f, 0f)
        )
        assertTrue(far.clamped)
        assertEquals(1.999f, far.endPos.x, 2e-3f)

        val collapsed = Farm3DSkeleton.solveTwoBoneIk(
            root = root,
            target = root,
            upperLen = 1f,
            lowerLen = 1f,
            poleDir = Vec3(0f, 0f, 0f)
        )
        assertTrue(collapsed.clamped)
        assertTrue(collapsed.jointPos.x.isFinite() && collapsed.jointPos.y.isFinite() && collapsed.jointPos.z.isFinite())
    }

    @Test
    fun gltfManifestPassesBundledAmphoraAndFlagsBudgetPivotUvAndSkinIssues() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val spec = Farm3DModelCatalog.specFor("anadolu_amphora")!!
        val amphora = Farm3DGltfParser.parseFromAssets(context.assets, spec)

        val okReport = Farm3DGltfManifest.inspectPreparedAsset(amphora, spec)
        assertTrue("Bundled anadolu_amphora.glb should audit cleanly: ${okReport.issues}", okReport.isClean)

        val badPrim = PreparedGltfPrimitive(
            vertices15 = FloatArray(3 * PreparedGltfPrimitive.FLOATS_PER_VERTEX), // all zeros incl. UVs
            pickPoints = FloatArray(9),
            vertexCount = 3,
            material = GltfPbrMaterial(name = "mat", textureIndex = 0)
        )
        val bigTex = PreparedGltfTexture(1024, 1024, ByteArray(16), GltfSamplerSpec())
        val badAsset = PreparedGltfAsset(
            modelId = "bad_rig",
            assetPath = "avlu_models/bad_rig.glb",
            primitives = listOf(badPrim),
            textures = listOf(bigTex),
            normalizedBounds = GltfBounds(0f, 0.2f, 0f, 0.5f, 1.0f, 0.5f),
            appliedScale = 1f,
            rigMetadata = GltfRigMetadata(hasSkinning = true, jointCount = 8, hasJointsAndWeights = false)
        )
        val badSpec = ExternalModelSpec(
            modelId = "bad_rig",
            assetPath = "avlu_models/bad_rig.glb",
            category = ModelCategory.FOLIAGE,
            pivotMode = ModelPivotMode.BOTTOM_CENTER
        )
        val badReport = Farm3DGltfManifest.inspectPreparedAsset(badAsset, badSpec)
        val codes = badReport.issues.map { it.code }.toSet()
        assertTrue(badReport.hasErrors)
        assertTrue("UNGROUNDED_PIVOT" in codes)
        assertTrue("TEXTURE_SIZE" in codes)
        assertTrue("MISSING_UV" in codes)
        assertTrue("INCOMPLETE_SKIN" in codes)

        val missing = Farm3DGltfManifest.findMissingAssets(
            availableAssetPaths = setOf(spec.assetPath),
            specs = listOf(spec, badSpec)
        )
        assertEquals(listOf(badSpec), missing)
    }
}
