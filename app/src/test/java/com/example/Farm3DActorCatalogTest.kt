package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.GardenPet
import com.example.ui.farm3d.Farm3DActorCatalog
import com.example.ui.farm3d.Farm3DGltfCache
import com.example.ui.farm3d.Farm3DGltfParser
import com.example.ui.farm3d.Farm3DMeshBuilder
import com.example.ui.farm3d.Farm3DModelCatalog
import com.example.ui.farm3d.Farm3DSkinnedActorRenderer
import com.example.ui.farm3d.Vec3
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class Farm3DActorCatalogTest {

    @Test
    fun actorCatalogRegistersAll70ModelsAndPassesValidation() {
        assertEquals(2, Farm3DActorCatalog.bodySpecs.size)
        assertEquals(3, Farm3DActorCatalog.animationLibrarySpecs.size)
        assertEquals(16, Farm3DActorCatalog.hairSpecs.size)
        assertEquals(30, Farm3DActorCatalog.outfitSpecs.size)
        assertEquals(19, Farm3DActorCatalog.animalSpecs.size)
        assertEquals(70, Farm3DActorCatalog.allSpecs.size)
        assertEquals(65, Farm3DActorCatalog.CANONICAL_65_JOINTS.size)
        assertEquals(7, Farm3DActorCatalog.corePreloadSpecs.size)

        val issues = Farm3DModelCatalog.validate()
        assertTrue("Catalog validation issues: $issues", issues.isEmpty())
        assertTrue("Total registered specs should be 568 (76 nature/crops + 70 actors + 280 pending packs + 142 CC0 furniture/interior)", Farm3DModelCatalog.allSpecs().size == 568)

        val context = ApplicationProvider.getApplicationContext<Context>()
        for (spec in Farm3DActorCatalog.allSpecs) {
            assertTrue("Missing from Farm3DModelCatalog: ${spec.modelId}", Farm3DModelCatalog.hasExternalModel(spec.modelId))
            context.assets.open(spec.assetPath).use { stream ->
                assertTrue("Empty asset: ${spec.assetPath}", stream.available() > 0)
            }
        }
    }

    @Test
    fun resolvePetModelIdMapsSupportedSpeciesAndReturnsNullForProceduralOnlySpecies() {
        assertEquals("animated_horse", Farm3DActorCatalog.resolvePetModelId("horse", preferAnimated = true))
        assertEquals("farm_horse", Farm3DActorCatalog.resolvePetModelId("horse", preferAnimated = false))
        assertEquals("animated_husky", Farm3DActorCatalog.resolvePetModelId("dog"))
        assertEquals("farm_sheep", Farm3DActorCatalog.resolvePetModelId("sheep"))
        assertEquals("animated_cow", Farm3DActorCatalog.resolvePetModelId("cow"))
        assertEquals("farm_pig", Farm3DActorCatalog.resolvePetModelId("pig"))
        assertEquals("animated_alpaca", Farm3DActorCatalog.resolvePetModelId("alpaca"))
        assertEquals("animated_deer", Farm3DActorCatalog.resolvePetModelId("deer"))
        assertEquals("animated_fox", Farm3DActorCatalog.resolvePetModelId("fox"))
        assertEquals("animated_donkey", Farm3DActorCatalog.resolvePetModelId("donkey"))
        assertEquals("farm_zebra", Farm3DActorCatalog.resolvePetModelId("zebra"))

        // Species without GLB assets must return null so procedural fallback renders them
        assertNull("cat must fall back to procedural model", Farm3DActorCatalog.resolvePetModelId("cat"))
        assertNull("chicken must fall back to procedural model", Farm3DActorCatalog.resolvePetModelId("chicken"))
    }

    @Test
    fun parseFromAssetsExtractsSkinnedDataAndCanonicalRigs() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bodySpec = Farm3DActorCatalog.specFor("body_female")!!
        val bodyAsset = Farm3DGltfParser.parseFromAssets(context.assets, bodySpec)
        val bodyRig = bodyAsset.rig
        assertNotNull("body_female must parse rig", bodyRig)
        assertEquals(65, bodyRig!!.joints.size)
        assertEquals(
            "CANONICAL_65_JOINTS must match body_female.glb joint names in exact order",
            Farm3DActorCatalog.CANONICAL_65_JOINTS,
            bodyRig.joints.map { it.name }
        )
        assertTrue(
            "body_female must have skinned primitives",
            bodyAsset.primitives.any { (it.skinnedData?.vertexCount ?: 0) > 0 }
        )

        val alpacaSpec = Farm3DActorCatalog.specFor("animated_alpaca")!!
        val alpacaAsset = Farm3DGltfParser.parseFromAssets(context.assets, alpacaSpec)
        val alpacaRig = alpacaAsset.rig
        assertNotNull("animated_alpaca must parse rig", alpacaRig)
        assertEquals(46, alpacaRig!!.joints.size)
        assertEquals(13, alpacaRig.clips.size)
        assertTrue(
            "animated_alpaca must have skinned primitives",
            alpacaAsset.primitives.any { (it.skinnedData?.vertexCount ?: 0) > 0 }
        )
    }

    @Test
    fun skinnedActorRendererEmitsVerticesForAvatarsAndPetsAndFallsBackCleanly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cache = Farm3DGltfCache(maxMemoryBytes = 64 * 1024 * 1024)
        val renderer = Farm3DSkinnedActorRenderer(cache)
        val batch = Farm3DMeshBuilder(initialCapacityVertices = 4096)

        // Uncached avatar must return false (procedural fallback)
        assertFalse(
            renderer.renderSkinnedAvatar(
                b = batch,
                actorId = "self",
                wx = 0f, wy = 0f, wz = 0f,
                yawDeg = 0f,
                gender = "female",
                action = "idle",
                dtSec = 0.016f
            )
        )
        assertEquals(0, batch.vertexCount)

        // Load body + UAL1 + hair + outfit into cache
        val bodySpec = Farm3DActorCatalog.specFor("body_female")!!
        val ual1Spec = Farm3DActorCatalog.specFor("ual1_standard")!!
        val hairSpec = Farm3DActorCatalog.specFor("hair_buns")!!
        val outfitSpec = Farm3DActorCatalog.specFor("female_peasant")!!
        val alpacaSpec = Farm3DActorCatalog.specFor("animated_alpaca")!!

        cache.getOrLoadSync(bodySpec) { Farm3DGltfParser.parseFromAssets(context.assets, bodySpec) }
        cache.getOrLoadSync(ual1Spec) { Farm3DGltfParser.parseFromAssets(context.assets, ual1Spec) }
        cache.getOrLoadSync(hairSpec) { Farm3DGltfParser.parseFromAssets(context.assets, hairSpec) }
        cache.getOrLoadSync(outfitSpec) { Farm3DGltfParser.parseFromAssets(context.assets, outfitSpec) }
        cache.getOrLoadSync(alpacaSpec) { Farm3DGltfParser.parseFromAssets(context.assets, alpacaSpec) }

        var handSocket: Vec3? = null
        val renderedAvatar = renderer.renderSkinnedAvatar(
            b = batch,
            actorId = "self",
            wx = 1f, wy = 0f, wz = -2f,
            yawDeg = 45f,
            gender = "female",
            action = "walk",
            dtSec = 0.033f,
            hairStyle = "hair_buns",
            outfitId = "female_peasant",
            onHandSocketResolved = { handSocket = it }
        )
        assertTrue("Skinned avatar should render once loaded", renderedAvatar)
        assertTrue("Skinned avatar should emit vertices", batch.vertexCount > 0)
        assertNotNull("Right hand socket should resolve", handSocket)

        // Supported rigged pet renders and emits vertices
        batch.reset()
        val alpacaPet = GardenPet(id = "pet_alpaca", species = "alpaca", name = "Pofi")
        val renderedPet = renderer.renderSkinnedPet(
            b = batch,
            pet = alpacaPet,
            px = 2f, py = 0f, pz = 1f,
            yawDeg = 0f,
            isMoving = true,
            isPaused = false,
            dtSec = 0.033f
        )
        assertTrue("Supported rigged pet should render", renderedPet)
        assertTrue("Skinned pet should emit vertices", batch.vertexCount > 0)

        // Unmapped species (cat / chicken) must return false for procedural fallback
        batch.reset()
        val catPet = GardenPet(id = "pet_cat", species = "cat", name = "Pamuk")
        assertFalse(
            "cat should return false for procedural fallback",
            renderer.renderSkinnedPet(
                b = batch,
                pet = catPet,
                px = 0f, py = 0f, pz = 0f,
                yawDeg = 0f,
                isMoving = false,
                isPaused = true,
                dtSec = 0.033f
            )
        )
        assertEquals(0, batch.vertexCount)

        renderer.clear()
        cache.clear()
    }

    @Test
    fun retargetingPreservesBodyFemaleHandProportionsAndRestPose() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bodySpec = Farm3DActorCatalog.specFor("body_female")!!
        val ual1Spec = Farm3DActorCatalog.specFor("ual1_standard")!!
        val hairSpec = Farm3DActorCatalog.specFor("hair_buns")!!
        val outfitSpec = Farm3DActorCatalog.specFor("female_peasant")!!

        val bodyAsset = Farm3DGltfParser.parseFromAssets(context.assets, bodySpec)
        val ual1Asset = Farm3DGltfParser.parseFromAssets(context.assets, ual1Spec)
        val hairAsset = Farm3DGltfParser.parseFromAssets(context.assets, hairSpec)
        val outfitAsset = Farm3DGltfParser.parseFromAssets(context.assets, outfitSpec)

        val bodyRig = bodyAsset.rig!!
        val ual1Rig = ual1Asset.rig!!
        val srcRest = com.example.ui.farm3d.Farm3DSkeleton.RigRestCache(ual1Rig.joints)
        val srcPose = Array(ual1Rig.joints.size) { i -> ual1Rig.joints[i].restPose }

        for (targetAsset in listOf(bodyAsset, hairAsset, outfitAsset)) {
            val targetRig = targetAsset.rig!!
            val tgtRest = com.example.ui.farm3d.Farm3DSkeleton.RigRestCache(targetRig.joints)
            val retargeted = Array(targetRig.joints.size) { com.example.ui.farm3d.Farm3DSkeleton.LocalBonePose() }
            com.example.ui.farm3d.Farm3DSkeleton.retargetPose(srcRest, srcPose, tgtRest, retargeted)

            val worldMats = Array(targetRig.joints.size) { FloatArray(16) }
            val skinMats = Array(targetRig.joints.size) { FloatArray(16) }
            com.example.ui.farm3d.Farm3DSkeleton.computeSkinMatrices(targetRig.joints, retargeted, worldMats, skinMats)

            // Verify hand -> middle fingertip distance matches body/target's own rest proportions (NOT UAL1's ~40% longer fingers!)
            val handIdx = targetRig.findJointIndex("hand_l")
            val tipIdx = targetRig.findJointIndex("middle_04_leaf_l")
            assertTrue("Missing hand_l/middle_04_leaf_l in ${targetAsset.modelId}", handIdx >= 0 && tipIdx >= 0)

            val restWorld = Array(targetRig.joints.size) { FloatArray(16) }
            val restSkin = Array(targetRig.joints.size) { FloatArray(16) }
            val restPose = Array(targetRig.joints.size) { i -> targetRig.joints[i].restPose }
            com.example.ui.farm3d.Farm3DSkeleton.computeSkinMatrices(targetRig.joints, restPose, restWorld, restSkin)

            val restDist = boneDistance(restWorld[handIdx], restWorld[tipIdx])
            val retargetDist = boneDistance(worldMats[handIdx], worldMats[tipIdx])
            assertEquals(
                "Retargeted finger span must match ${targetAsset.modelId} rest span (no giant hands!)",
                restDist,
                retargetDist,
                0.005f
            )

            // Verify skin matrices at neutral retargeted pose stay near identity (rest * IBM == I)
            for (prim in targetAsset.primitives) {
                val skinned = prim.skinnedData ?: continue
                val outPos = FloatArray(skinned.vertexCount * 3)
                val outNorm = FloatArray(skinned.vertexCount * 3)
                com.example.ui.farm3d.Farm3DSkinning.skinVertices(skinned, skinMats, outPos, outNorm)
                var maxErr = 0f
                for (i in outPos.indices) {
                    val err = kotlin.math.abs(outPos[i] - skinned.restPositions[i])
                    if (err > maxErr) maxErr = err
                }
                assertTrue(
                    "${targetAsset.modelId} neutral retargeted vertex drift too large: $maxErr",
                    maxErr < 0.005f
                )
            }
        }
    }

    @Test
    fun texturedAvatarDrawsUseDualLibrariesEmbeddedTexturesAndNeutralTintsAndAnimateVisibly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cache = Farm3DGltfCache(maxMemoryBytes = 64 * 1024 * 1024)
        val renderer = Farm3DSkinnedActorRenderer(cache)

        for (id in listOf("body_female", "ual1_standard", "ual2_standard", "hair_buns", "female_peasant", "animated_horse")) {
            val spec = Farm3DActorCatalog.specFor(id)!!
            cache.getOrLoadSync(spec) { Farm3DGltfParser.parseFromAssets(context.assets, spec) }
        }
        assertTrue("Both UAL1 and UAL2 animation libraries must load", renderer.hasDualAnimLibrariesLoaded())

        val appearance = Farm3DActorCatalog.resolveAppearance("farm_girl")
        assertEquals("body_female", appearance.bodyModelId)
        assertEquals("hair_buns", appearance.hairModelId)
        assertEquals("female_peasant", appearance.outfitModelId)

        val drawsT0 = ArrayList<com.example.ui.farm3d.SkinnedDrawPrimitive>()
        assertTrue(
            renderer.buildTexturedAvatarDraws(
                actorId = "hero",
                wx = 0f, wy = 0f, wz = 0f,
                yawDeg = 0f,
                appearance = appearance,
                action = "walk",
                dtSec = 0.0f,
                outDraws = drawsT0
            )
        )
        assertTrue("Expected body + hair + outfit draws", drawsT0.size >= 3)
        for (d in drawsT0) {
            assertTrue("Missing texture on ${d.sourceAsset.modelId}", d.sourceAsset.textures.isNotEmpty())
            assertTrue("Expected textured material on ${d.sourceAsset.modelId}", d.material.textureIndex >= 0)
            // Must use neutral white tint (no hardcoded green 0x5B8C63!)
            assertEquals(1f, d.tint.r, 0.001f)
            assertEquals(1f, d.tint.g, 0.001f)
            assertEquals(1f, d.tint.b, 0.001f)
        }
        assertEquals("Walk_Loop", renderer.activeClipNameFor("hero"))

        // Snapshot t=0 largest animated avatar limb/garment primitive and step realistic frames (~0.40s total)
        val limbIdx = drawsT0.indices.filter { drawsT0[it].sourceAsset.modelId in setOf("female_peasant", "body_female") }
            .maxByOrNull { drawsT0[it].vertexCount }!!
        val limbVertCount = drawsT0[limbIdx].vertexCount
        val t0Copy = drawsT0[limbIdx].vertices15.copyOf(limbVertCount * 15)
        val drawsT1 = ArrayList<com.example.ui.farm3d.SkinnedDrawPrimitive>()
        repeat(12) {
            drawsT1.clear()
            renderer.buildTexturedAvatarDraws(
                actorId = "hero",
                wx = 0f, wy = 0f, wz = 0f,
                yawDeg = 0f,
                appearance = appearance,
                action = "walk",
                dtSec = 0.033f,
                playbackRate = 2.667f,
                outDraws = drawsT1
            )
        }
        var maxDisp = 0f
        var v = 0
        while (v < limbVertCount) {
            val base = v * 15
            val dx = drawsT1[limbIdx].vertices15[base] - t0Copy[base]
            val dy = drawsT1[limbIdx].vertices15[base + 1] - t0Copy[base + 1]
            val dz = drawsT1[limbIdx].vertices15[base + 2] - t0Copy[base + 2]
            val dist = kotlin.math.sqrt(dx * dx + dy * dy + dz * dz)
            if (dist > maxDisp) maxDisp = dist
            v++
        }
        assertTrue("Walk_Loop animation should visibly displace vertices (>0.15m), got $maxDisp", maxDisp > 0.15f)

        // Verify both UAL1 and UAL2 clips resolve accurately across gameplay actions
        val expectedClips = mapOf(
            "idle" to "Idle_Loop",
            "push_wheelbarrow" to "Walk_Loop",
            "ride_horse" to "Sitting_Idle_Loop",
            "water_crop" to "Farm_Watering",
            "plant_seed" to "Farm_PlantSeed",
            "harvest" to "Farm_Harvest",
            "harvest_tree" to "Farm_Watering",
            "chop_wood" to "TreeChopping_Loop",
            "dig" to "TreeChopping_Loop",
            "walk_carry" to "Walk_Carry_Loop",
            "climb_stair" to "Walk_Loop",
            "climb_ladder" to "ClimbUp_1m",
            "wash" to "Farm_Watering",
            "rake" to "PickUp_Table",
            "sweep" to "PickUp_Table",
            "load_logs" to "Farm_Harvest",
            "woodshed_unload" to "PickUp_Table",
            "flush_toilet" to "Farm_Watering",
            "bed_sleep" to "LayToIdle"
        )
        for ((action, expectedClip) in expectedClips) {
            val tmp = ArrayList<com.example.ui.farm3d.SkinnedDrawPrimitive>()
            assertTrue(
                renderer.buildTexturedAvatarDraws(
                    actorId = "hero_$action",
                    wx = 0f, wy = 0f, wz = 0f,
                    yawDeg = 0f,
                    appearance = appearance,
                    action = action,
                    dtSec = 0.05f,
                    outDraws = tmp
                )
            )
            assertEquals("Action '$action' mapped to wrong clip", expectedClip, renderer.activeClipNameFor("hero_$action"))
        }

        // Verify textured horse draw uses scale 1.0f (no double appliedScale shrinkage!) and cat returns false
        val petDraws = ArrayList<com.example.ui.farm3d.SkinnedDrawPrimitive>()
        val horsePet = GardenPet(id = "pet_horse", species = "horse", name = "Ruzgar")
        assertTrue(
            renderer.buildTexturedPetDraws(
                pet = horsePet,
                px = 0f, py = 0f, pz = 0f,
                yawDeg = 0f,
                isMoving = true,
                dtSec = 0.05f,
                outDraws = petDraws
            )
        )
        assertTrue(petDraws.isNotEmpty())
        assertEquals(1.0f, petDraws[0].scale, 0.0001f)
        var minHorseY = Float.POSITIVE_INFINITY
        var maxHorseY = Float.NEGATIVE_INFINITY
        for (d in petDraws) {
            for (vi in 0 until d.vertexCount) {
                val vy = d.vertices15[vi * 15 + 1] * d.scale
                if (vy < minHorseY) minHorseY = vy
                if (vy > maxHorseY) maxHorseY = vy
            }
        }
        val horseHeight = maxHorseY - minHorseY
        assertTrue("Skinned horse height must match normalized catalog height (~1.6m), got $horseHeight", horseHeight > 1.35f)

        val catDraws = ArrayList<com.example.ui.farm3d.SkinnedDrawPrimitive>()
        assertFalse(
            renderer.buildTexturedPetDraws(
                pet = GardenPet(id = "pet_cat", species = "cat", name = "Pamuk"),
                px = 0f, py = 0f, pz = 0f,
                yawDeg = 0f,
                isMoving = false,
                dtSec = 0.05f,
                outDraws = catDraws
            )
        )
        assertTrue(catDraws.isEmpty())

        renderer.clear()
        cache.clear()
    }

    @Test
    fun resolveAppearanceMapsAvluPresetsAndWardrobeSlots() {
        val cowGirl = Farm3DActorCatalog.resolveAppearance("cow_girl")
        assertEquals("body_female", cowGirl.bodyModelId)
        assertEquals("hair_long", cowGirl.hairModelId)
        assertEquals("female_ranger", cowGirl.outfitModelId)
        assertTrue(cowGirl.outfitPartModelIds.contains("female_ranger_acc_pauldrons"))
        assertTrue(cowGirl.accessoryModelIds.contains("eyebrows_female"))

        val farmBoyJacket = Farm3DActorCatalog.resolveAppearance(
            avatarId = "farm_boy",
            outfitTop = "top_work_plaid",
            outfitBottom = "bot_work_overalls",
            outfitHat = "hat_knit_beret",
            outfitShoes = "shoe_work_boots",
            hairOverride = "hair_buzzed",
            beardEnabled = true,
            sizeMorphWeight = 0.75f
        )
        assertEquals("body_male", farmBoyJacket.bodyModelId)
        assertEquals("hair_buzzed", farmBoyJacket.hairModelId)
        assertEquals("male_ranger", farmBoyJacket.outfitModelId)
        assertTrue(farmBoyJacket.outfitPartModelIds.contains("male_ranger_head_hood"))
        assertTrue(farmBoyJacket.outfitPartModelIds.contains("male_ranger_feet_boots"))
        assertTrue(farmBoyJacket.outfitPartModelIds.contains("male_ranger_feet_kneepads"))
        assertTrue(farmBoyJacket.accessoryModelIds.contains("eyebrows_regular"))
        assertTrue(farmBoyJacket.accessoryModelIds.contains("hair_beard"))
        assertEquals(0.75f, farmBoyJacket.sizeMorphWeight, 0.001f)

        // Verify all modular outfit parts resolve to real registered catalog specs
        for (partId in (cowGirl.outfitPartModelIds + cowGirl.accessoryModelIds + farmBoyJacket.outfitPartModelIds + farmBoyJacket.accessoryModelIds)) {
            assertNotNull("Missing modular catalog spec: $partId", Farm3DActorCatalog.specFor(partId))
        }
    }

    @Test
    fun sizeMorphTargetParsesFromOutfitGlbAndShiftsVerticesAndG7SocketsResolve() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cache = Farm3DGltfCache(maxMemoryBytes = 64 * 1024 * 1024)
        val renderer = Farm3DSkinnedActorRenderer(cache)

        val ids = listOf(
            "body_female", "ual1_standard", "ual2_standard", "hair_buns", "eyebrows_female",
            "female_peasant", "female_peasant_body", "female_peasant_arms", "female_peasant_legs", "female_peasant_feet"
        )
        for (id in ids) {
            val spec = Farm3DActorCatalog.specFor(id)!!
            cache.getOrLoadSync(spec) { Farm3DGltfParser.parseFromAssets(context.assets, spec) }
        }

        val peasantAsset = cache.get("female_peasant")!!
        val hasMorph = peasantAsset.primitives.any { it.skinnedData?.hasSizeMorph == true }
        assertTrue("female_peasant.glb must expose parsed Size morph target deltas", hasMorph)

        val baseAppearance = Farm3DActorCatalog.resolveAppearance("farm_girl", sizeMorphWeight = 0.0f)
        val sizedAppearance = Farm3DActorCatalog.resolveAppearance("farm_girl", sizeMorphWeight = 1.0f)

        var sockets: com.example.ui.farm3d.ResolvedActorSockets? = null
        val draws0 = ArrayList<com.example.ui.farm3d.SkinnedDrawPrimitive>()
        val draws1 = ArrayList<com.example.ui.farm3d.SkinnedDrawPrimitive>()
        assertTrue(
            renderer.buildTexturedAvatarDraws(
                actorId = "g6_morph",
                wx = 0f, wy = 0f, wz = 0f,
                yawDeg = 0f,
                appearance = baseAppearance,
                action = "idle",
                dtSec = 0.016f,
                onSocketsResolved = { sockets = it },
                outDraws = draws0
            )
        )
        val resolvedSockets = requireNotNull(sockets)
        assertNotNull("Right hand socket required", resolvedSockets.rightHand)
        assertNotNull("Left hand socket required", resolvedSockets.leftHand)
        assertNotNull("Head socket required", resolvedSockets.head)
        assertNotNull("Pelvis socket required", resolvedSockets.pelvis)
        assertNotNull("Right shoulder socket required for IK", resolvedSockets.rightShoulder)

        // Must emit modular outfit pieces + eyebrows + hair + body
        val drawnIds = draws0.map { it.sourceAsset.modelId }.toSet()
        assertTrue("Expected eyebrows_female in draws: $drawnIds", "eyebrows_female" in drawnIds)
        assertTrue("Expected modular female_peasant_body in draws: $drawnIds", "female_peasant_body" in drawnIds)

        val bodyPart0Idx = draws0.indexOfFirst { it.sourceAsset.modelId == "female_peasant_body" }
        val vCount = draws0[bodyPart0Idx].vertexCount
        val snap0 = draws0[bodyPart0Idx].vertices15.copyOf(vCount * 15)

        assertTrue(
            renderer.buildTexturedAvatarDraws(
                actorId = "g6_morph",
                wx = 0f, wy = 0f, wz = 0f,
                yawDeg = 0f,
                appearance = sizedAppearance,
                action = "idle",
                dtSec = 0.0f,
                outDraws = draws1
            )
        )
        val bodyPart1Idx = draws1.indexOfFirst { it.sourceAsset.modelId == "female_peasant_body" }
        var maxMorphDisp = 0f
        for (v in 0 until vCount) {
            val base = v * 15
            val dx = draws1[bodyPart1Idx].vertices15[base] - snap0[base]
            val dy = draws1[bodyPart1Idx].vertices15[base + 1] - snap0[base + 1]
            val dz = draws1[bodyPart1Idx].vertices15[base + 2] - snap0[base + 2]
            val dist = kotlin.math.sqrt(dx * dx + dy * dy + dz * dz)
            if (dist > maxMorphDisp) maxMorphDisp = dist
        }
        assertTrue("Size morph weight 1.0 must visibly reshape garment vertices, got $maxMorphDisp", maxMorphDisp > 0.01f)

        renderer.clear()
        cache.clear()
    }

    @Test
    fun allGameplayActionsMapToNonIdleClipsSleepHoldsLyingPoseAndAssetsSurviveEviction() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cache = Farm3DGltfCache()
        val preloadIds = listOf(
            "body_female", "ual1_standard", "ual2_standard",
            "hair_buns", "eyebrows_female", "female_peasant_body", "animated_husky"
        )
        for (id in preloadIds) {
            val spec = requireNotNull(Farm3DActorCatalog.specFor(id)) { "Missing spec for $id" }
            cache.getOrLoadSync(spec) { Farm3DGltfParser.parseFromAssets(context.assets, spec) }
        }

        val renderer = Farm3DSkinnedActorRenderer(cache)
        val appearance = Farm3DActorCatalog.resolveAppearance("farm_girl")
        val draws = ArrayList<com.example.ui.farm3d.SkinnedDrawPrimitive>(12)

        assertTrue(
            renderer.buildTexturedAvatarDraws(
                actorId = "hero",
                wx = 0f, wy = 0f, wz = 0f,
                yawDeg = 0f,
                appearance = appearance,
                action = "idle",
                dtSec = 0.016f,
                outDraws = draws
            )
        )
        assertTrue("Dual animation libraries must be loaded", renderer.hasDualAnimLibrariesLoaded())

        val gameplayActions = listOf(
            "walk", "run", "walk_carry", "carry_meal", "carry_water", "idle_carry",
            "push_wheelbarrow", "ride_horse",
            "climb_stair", "climb_ladder", "stair_climb_up", "stair_climb_down", "ladder_climb",
            "sit_sofa", "sit", "watch_tv", "cozy_tv", "sit_bench", "sit_gazebo", "sit_patio", "sit_toilet",
            "sleep", "bed_sleep", "get_up_bed", "stand_up_seat", "step_out_tub", "flush_toilet", "pull_quilt", "pull_blanket", "bath",
            "cook", "stir_pot", "prep_pot", "prep_chop", "wash", "tea", "sip_tea", "eat_popcorn", "sip_eat_combo",
            "warm_fire", "open_door", "wardrobe_open", "tv_remote",
            "water_crop", "water", "pour_water", "fill_corner_bowl", "draw_water",
            "plant_seed", "plant", "plant_tree", "harvest", "harvest_tree", "gather",
            "chop_wood", "chop_tree", "axe", "pickaxe", "dig", "rake", "sweep", "clean_mess",
            "load_logs", "woodshed_unload",
            "pet_animal", "feed_animal", "milk_cow", "shear_sheep",
            "study", "tend_prop", "inspect_prop", "interact",
            "shiver", "wave", "greet", "kiss", "heart", "angry", "dance"
        )
        for (act in gameplayActions) {
            val clip = renderer.resolvedClipNameFor(act)
            assertNotNull("Action '$act' must resolve to a clip", clip)
            assertTrue("Action '$act' must not fall back to Idle_Loop (got $clip)", clip != "Idle_Loop")
        }

        // Verify sleep holds LayToIdle at t=0 (lying flat) rather than standing upright
        var sleepPelvis: com.example.ui.farm3d.Vec3? = null
        draws.clear()
        renderer.buildTexturedAvatarDraws(
            actorId = "hero",
            wx = 0f, wy = 0f, wz = 0f,
            yawDeg = 0f,
            appearance = appearance,
            action = "sleep",
            dtSec = 0.25f,
            onSocketsResolved = { sleepPelvis = it.pelvis },
            outDraws = draws
        )
        assertEquals("LayToIdle", renderer.activeClipNameFor("hero"))
        assertTrue("sleep must hold LayToIdle at t=0", renderer.isHoldingStartFor("hero"))
        repeat(15) {
            draws.clear()
            renderer.buildTexturedAvatarDraws(
                actorId = "hero",
                wx = 0f, wy = 0f, wz = 0f,
                yawDeg = 0f,
                appearance = appearance,
                action = "sleep",
                dtSec = 0.20f,
                onSocketsResolved = { sleepPelvis = it.pelvis },
                outDraws = draws
            )
        }
        val sleepingPelvisY = requireNotNull(sleepPelvis).y
        assertTrue("Sleeping pelvis must stay low/lying (got $sleepingPelvisY)", sleepingPelvisY < 0.45f)

        // Switching to get_up_bed on the same LayToIdle clip must release holdAtStart
        draws.clear()
        renderer.buildTexturedAvatarDraws(
            actorId = "hero",
            wx = 0f, wy = 0f, wz = 0f,
            yawDeg = 0f,
            appearance = appearance,
            action = "get_up_bed",
            dtSec = 0.05f,
            outDraws = draws
        )
        assertEquals("LayToIdle", renderer.activeClipNameFor("hero"))
        assertFalse("get_up_bed must play LayToIdle forward", renderer.isHoldingStartFor("hero"))

        // Render pet once so it is retained
        val husky = GardenPet(id = "pet_husky", species = "husky", name = "Buz")
        draws.clear()
        assertTrue(renderer.buildTexturedPetDraws(husky, 1f, 0f, 1f, 0f, true, 0.016f, outDraws = draws))

        // Invalidate ALL cached entries and confirm zero reversion to procedural / T-pose
        for (id in preloadIds) {
            cache.invalidate(id)
        }
        draws.clear()
        assertTrue(
            "Avatar must stay rendered from retained assets after cache invalidation",
            renderer.buildTexturedAvatarDraws(
                actorId = "hero",
                wx = 0f, wy = 0f, wz = 0f,
                yawDeg = 0f,
                appearance = appearance,
                action = "walk",
                dtSec = 0.05f,
                outDraws = draws
            )
        )
        val retainedIds = draws.map { it.sourceAsset.modelId }.toSet()
        assertTrue("Retained body_female expected: $retainedIds", "body_female" in retainedIds)
        assertTrue("Retained hair_buns expected: $retainedIds", "hair_buns" in retainedIds)
        assertTrue("Retained eyebrows_female expected: $retainedIds", "eyebrows_female" in retainedIds)
        assertEquals("Walk_Loop", renderer.activeClipNameFor("hero"))
        assertTrue("Dual animation libs must remain available", renderer.hasDualAnimLibrariesLoaded())

        draws.clear()
        assertTrue(
            "Pet must stay rendered from retained asset after cache invalidation",
            renderer.buildTexturedPetDraws(husky, 1f, 0f, 1f, 0f, true, 0.05f, outDraws = draws)
        )

        renderer.clear()
        cache.clear()
    }

    @Test
    fun outfitOcclusionProgressivePartsAnimalGaitsAndToolBedFixesHold() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cache = Farm3DGltfCache()
        val renderer = Farm3DSkinnedActorRenderer(cache)

        for (id in listOf(
            "body_female", "body_male", "ual1_standard", "ual2_standard",
            "female_peasant_body", "female_peasant_legs",
            "male_peasant_body", "male_peasant_arms", "male_peasant_legs", "male_peasant_feet",
            "animated_horse", "animated_husky", "farm_sheep"
        )) {
            val spec = Farm3DActorCatalog.specFor(id)!!
            cache.getOrLoadSync(spec) { Farm3DGltfParser.parseFromAssets(context.assets, spec) }
        }

        // 1. Partial modular outfit parts (only body + legs loaded) must still render immediately without waiting for arms/feet
        val femaleAppearance = Farm3DActorCatalog.resolveAppearance("farm_girl")
        val partialDraws = ArrayList<com.example.ui.farm3d.SkinnedDrawPrimitive>()
        assertTrue(
            renderer.buildTexturedAvatarDraws(
                actorId = "partial_fem",
                wx = 0f, wy = 0f, wz = 0f,
                yawDeg = 0f,
                appearance = femaleAppearance,
                action = "idle",
                dtSec = 0.016f,
                outDraws = partialDraws
            )
        )
        val partialIds = partialDraws.map { it.sourceAsset.modelId }.toSet()
        assertTrue("Loaded modular body must render immediately: $partialIds", "female_peasant_body" in partialIds)
        assertTrue("Loaded modular legs must render immediately: $partialIds", "female_peasant_legs" in partialIds)
        val rawBodyTorsoVerts = cache.get("body_female")!!.primitives[2].vertexCount
        val occludedFemBodyVerts = partialDraws.filter {
            it.sourceAsset.modelId == "body_female" && !it.material.name.lowercase().contains("eye") && !it.material.name.lowercase().contains("hair")
        }.sumOf { it.vertexCount }
        assertTrue(
            "Covered torso/leg triangles on superhero suit must be culled ($occludedFemBodyVerts < $rawBodyTorsoVerts)",
            occludedFemBodyVerts < rawBodyTorsoVerts
        )

        // 2. Male peasant leaves hands uncovered while occluding torso/sleeves/legs/feet
        val maleAppearance = Farm3DActorCatalog.resolveAppearance("farm_boy")
        val maleDraws = ArrayList<com.example.ui.farm3d.SkinnedDrawPrimitive>()
        assertTrue(
            renderer.buildTexturedAvatarDraws(
                actorId = "peasant_male",
                wx = 0f, wy = 0f, wz = 0f,
                yawDeg = 0f,
                appearance = maleAppearance,
                action = "idle",
                dtSec = 0.016f,
                outDraws = maleDraws
            )
        )
        val maleBodyRemaining = maleDraws.filter {
            it.sourceAsset.modelId == "body_male" && !it.material.name.lowercase().contains("eye") && !it.material.name.lowercase().contains("hair")
        }.sumOf { it.vertexCount }
        assertTrue("Male peasant must keep bare hands/head triangles ($maleBodyRemaining > 1500)", maleBodyRemaining > 1500)

        // 3. Animal normalized heights (horse ~1.65m, sheep ~0.85m, husky ~0.62m) and Walk vs Gallop selection
        fun measurePetHeight(species: String, isFast: Boolean): Float {
            val pd = ArrayList<com.example.ui.farm3d.SkinnedDrawPrimitive>()
            assertTrue(
                renderer.buildTexturedPetDraws(
                    pet = GardenPet(id = "p_$species", species = species, name = species),
                    px = 0f, py = 0f, pz = 0f, yawDeg = 0f,
                    isMoving = true, dtSec = 0.05f, isFast = isFast, outDraws = pd
                )
            )
            assertEquals(1.0f, pd[0].scale, 0.0001f)
            var minY = Float.POSITIVE_INFINITY
            var maxY = Float.NEGATIVE_INFINITY
            for (d in pd) {
                for (vi in 0 until d.vertexCount) {
                    val y = d.vertices15[vi * 15 + 1]
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
            return maxY - minY
        }
        assertTrue("Horse height should be > 1.35m", measurePetHeight("horse", isFast = false) > 1.35f)
        assertTrue("Sheep height should be > 0.65m", measurePetHeight("sheep", isFast = false) > 0.65f)
        assertTrue("Husky height should be > 0.48m", measurePetHeight("dog", isFast = false) > 0.48f)

        // Verify horse walking renders via Walk clip (not Gallop) and galloping selects Gallop
        val horseWalkBuilder = Farm3DMeshBuilder(8192)
        val horsePet = GardenPet(id = "horse_gait", species = "horse", name = "Doru")
        assertTrue(renderer.renderSkinnedPet(horseWalkBuilder, horsePet, 0f, 0f, 0f, 0f, isMoving = true, isPaused = false, dtSec = 0.05f, isFast = false))
        assertEquals("Walk", renderer.activeClipNameFor("horse_gait"))
        val horseWalkDraws = ArrayList<com.example.ui.farm3d.SkinnedDrawPrimitive>()
        assertTrue(renderer.buildTexturedPetDraws(horsePet, 0f, 0f, 0f, 0f, isMoving = true, dtSec = 0.05f, isFast = false, outDraws = horseWalkDraws))
        assertEquals("Walk", renderer.activeClipNameFor("horse_gait"))
        horseWalkDraws.clear()
        assertTrue(renderer.buildTexturedPetDraws(horsePet, 0f, 0f, 0f, 0f, isMoving = true, dtSec = 0.05f, isFast = true, outDraws = horseWalkDraws))
        assertEquals("Gallop", renderer.activeClipNameFor("horse_gait"))

        // 4. prep_chop resolves PickUp_Table (never TreeChopping_Loop) & chop_wood rightHandMatrix points blade upward/forward
        assertEquals("PickUp_Table", renderer.resolvedClipNameFor("prep_chop"))
        var chopSockets: com.example.ui.farm3d.ResolvedActorSockets? = null
        val chopDraws = ArrayList<com.example.ui.farm3d.SkinnedDrawPrimitive>()
        assertTrue(
            renderer.buildTexturedAvatarDraws(
                actorId = "chopper",
                wx = 0f, wy = 0f, wz = 0f, yawDeg = 0f,
                appearance = femaleAppearance,
                action = "chop_wood",
                dtSec = 0.24f,
                onSocketsResolved = { chopSockets = it },
                outDraws = chopDraws
            )
        )
        val handMat = requireNotNull(chopSockets?.rightHandMatrix)
        // Tool orientation: rotateY(180) * rotateX(135) maps -Y_prop (handle->head) to +0.707*Y_hand + 0.707*Z_hand
        val s = 0.70710677f
        val headDirY = (handMat[5] + handMat[9]) * s
        val headDirZ = (handMat[6] + handMat[10]) * s
        assertTrue("Chop axe head must point upward/forward, not straight down (y=$headDirY, z=$headDirZ)", headDirY > 0.2f || headDirZ > 0.2f)

        // 5. Sleeping offset lifts skinned character onto double_bed & sleep_mat mattress and shifts toward pillow
        val bed = com.example.data.model.GardenDecor(id = "bed1", accessoryId = "double_bed", posX = 0.5, posY = 0.5, rotationDeg = 0.0)
        val bedPos = com.example.ui.farm3d.Farm3DWorld.normToWorldX(bed.posX) to com.example.ui.farm3d.Farm3DWorld.normToWorldZ(bed.posY)
        val bedOffset = com.example.ui.farm3d.Farm3DWorld.computeFurniturePoseOffset(listOf(bed), bedPos.first, bedPos.second, "sleep", forSkinnedAvatar = true)
        assertTrue("Skinned double_bed sleep lift must exceed mattress top 0.62m (got ${bedOffset.y})", bedOffset.y > 0.65f)
        assertTrue("Skinned double_bed sleep must shift +Z toward pillow (got ${bedOffset.z})", bedOffset.z > 0.15f)

        val mat = com.example.data.model.GardenDecor(id = "mat1", accessoryId = "sleep_mat", posX = 0.5, posY = 0.5, rotationDeg = 90.0)
        val matOffset = com.example.ui.farm3d.Farm3DWorld.computeFurniturePoseOffset(listOf(mat), bedPos.first, bedPos.second, "sleep", forSkinnedAvatar = true)
        assertTrue("Skinned sleep_mat sleep lift must exceed mat pad 0.11m (got ${matOffset.y})", matOffset.y > 0.15f)
        assertTrue("Skinned sleep_mat rotated 90 deg must shift +X toward pillow (got ${matOffset.x})", matOffset.x > 0.15f)

        renderer.clear()
        cache.clear()
    }

    @Test
    fun deviceActionOverlaysBathPajamasBedQuiltAndUpstairsStairPickHold() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cache = Farm3DGltfCache()
        for (id in listOf("body_female", "ual1_standard", "ual2_standard")) {
            val spec = Farm3DActorCatalog.specFor(id)!!
            cache.getOrLoadSync(spec) { Farm3DGltfParser.parseFromAssets(context.assets, spec) }
        }
        val renderer = Farm3DSkinnedActorRenderer(cache)
        val appearance = Farm3DActorCatalog.resolveAppearance("farm_girl")
        val draws = ArrayList<com.example.ui.farm3d.SkinnedDrawPrimitive>(4)

        fun evalSockets(actorId: String, action: String, dt: Float = 0.08f, steps: Int = 1, doorReach: Float = 0f): com.example.ui.farm3d.ResolvedActorSockets {
            var latest: com.example.ui.farm3d.ResolvedActorSockets? = null
            repeat(steps) {
                draws.clear()
                assertTrue(
                    renderer.buildTexturedAvatarDraws(
                        actorId = actorId,
                        wx = 0f, wy = 0f, wz = 0f,
                        yawDeg = 0f,
                        appearance = appearance,
                        action = action,
                        dtSec = dt,
                        overlayDoorReach01 = doorReach,
                        onSocketsResolved = { latest = it },
                        outDraws = draws
                    )
                )
            }
            return requireNotNull(latest)
        }

        // 1. Wheelbarrow push stays upright and holds handles forward near pelvis height
        val wb = evalSockets("wb", "push_wheelbarrow", dt = 0.05f, steps = 4)
        assertTrue("push_wheelbarrow must keep upright pelvis > 0.78m (got ${wb.pelvis!!.y})", wb.pelvis!!.y > 0.78f)
        assertTrue("push_wheelbarrow right hand must reach forward (got z=${wb.rightHand!!.z})", wb.rightHand!!.z > 0.25f)
        assertTrue("push_wheelbarrow left hand must reach forward (got z=${wb.leftHand!!.z})", wb.leftHand!!.z > 0.25f)

        // 2. Tree shaking raises both hands high overhead/canopy level while standing upright
        val shake = evalSockets("shake", "harvest_tree", dt = 0.05f, steps = 3)
        assertTrue("harvest_tree must stand upright pelvis > 0.78m (got ${shake.pelvis!!.y})", shake.pelvis!!.y > 0.78f)
        assertTrue("harvest_tree must raise right hand above torso (got ${shake.rightHand!!.y})", shake.rightHand!!.y > shake.pelvis!!.y + 0.35f)
        assertTrue("harvest_tree must raise left hand above torso (got ${shake.leftHand!!.y})", shake.leftHand!!.y > shake.pelvis!!.y + 0.35f)

        // 3. Chopping axe keeps peak rightHand below excessive overhead behind-head extremes across cycle
        var maxChopY = Float.NEGATIVE_INFINITY
        for (i in 0 until 12) {
            val ch = evalSockets("chop_check", "chop_wood", dt = 0.08f, steps = 1)
            if (ch.rightHand!!.y > maxChopY) maxChopY = ch.rightHand!!.y
        }
        assertTrue("chop_wood peak hand_r Y must stay controlled < 1.54m (got $maxChopY)", maxChopY < 1.54f)

        // 4. Washing hands brings both hands forward & close together near sink basin
        val wash = evalSockets("wash", "wash", dt = 0.06f, steps = 4)
        assertTrue("wash right hand must extend forward (z=${wash.rightHand!!.z})", wash.rightHand!!.z > 0.22f)
        assertTrue("wash left hand must extend forward (z=${wash.leftHand!!.z})", wash.leftHand!!.z > 0.22f)
        assertTrue("wash hands should meet near midline (dx=${kotlin.math.abs(wash.rightHand!!.x - wash.leftHand!!.x)})",
            kotlin.math.abs(wash.rightHand!!.x - wash.leftHand!!.x) < 0.38f)

        // 5. Toilet flush and door reach overlay extend right hand cleanly forward
        val flush = evalSockets("flush", "flush_toilet", dt = 0.08f, steps = 4)
        assertTrue("flush_toilet right hand must reach forward to cistern (z=${flush.rightHand!!.z})", flush.rightHand!!.z > 0.25f)
        val doorWalk = evalSockets("doorwalk", "walk", dt = 0.05f, steps = 2, doorReach = 0.5f)
        assertTrue("Walking with doorReach must still use Walk_Loop", renderer.activeClipNameFor("doorwalk") == "Walk_Loop")
        assertTrue("Walking with doorReach must extend right hand forward (z=${doorWalk.rightHand!!.z})", doorWalk.rightHand!!.z > 0.25f)

        // 6. Bath undressing strips outfits & seats pelvis down inside tub basin
        val bathApp = Farm3DActorCatalog.resolveAppearance("cow_girl", isBathing = true)
        assertEquals("", bathApp.outfitModelId)
        assertTrue(bathApp.outfitPartModelIds.isEmpty())
        val clothedAgain = Farm3DActorCatalog.resolveAppearance("cow_girl", isBathing = false)
        assertEquals("female_ranger", clothedAgain.outfitModelId)
        assertTrue(clothedAgain.outfitPartModelIds.isNotEmpty())
        val tub = com.example.data.model.GardenDecor(id = "tub1", accessoryId = "bathtub", posX = 0.5, posY = 0.5)
        val tubPos = com.example.ui.farm3d.Farm3DWorld.normToWorldX(tub.posX) to com.example.ui.farm3d.Farm3DWorld.normToWorldZ(tub.posY)
        val bathOff = com.example.ui.farm3d.Farm3DWorld.computeFurniturePoseOffset(listOf(tub), tubPos.first, tubPos.second, "bath", forSkinnedAvatar = true)
        assertTrue("Skinned bath offset must lower sitting pelvis into tub basin (< -0.20f, got ${bathOff.y})", bathOff.y < -0.20f)

        // 7. Cowgirl/cowboy pajamas override ranger armor/boots with soft cozy pajamas
        val pjCowGirl = Farm3DActorCatalog.resolveAppearance(
            avatarId = "cow_girl",
            outfitTop = "top_pajama_cloud",
            outfitBottom = "bot_pajama_cloud",
            outfitHat = "hat_pajama_cap",
            outfitShoes = "shoe_pajama_slipper"
        )
        assertEquals("female_peasant", pjCowGirl.outfitModelId)
        assertTrue("Pajamas must remove ranger armor parts", pjCowGirl.outfitPartModelIds.none { it.contains("ranger") })
        assertTrue("Pajamas must apply cool sleep tint", pjCowGirl.outfitTint.b > pjCowGirl.outfitTint.r)

        // 8. Double bed draped quilt covers lying sleeper height completely
        val bedBuilder = Farm3DMeshBuilder(16384)
        val bedDecor = com.example.data.model.GardenDecor(id = "b_q", accessoryId = "double_bed", posX = 0.5, posY = 0.5, rotationDeg = 0.0)
        val bedX = com.example.ui.farm3d.Farm3DWorld.normToWorldX(bedDecor.posX)
        val bedZ = com.example.ui.farm3d.Farm3DWorld.normToWorldZ(bedDecor.posY)
        com.example.ui.farm3d.Farm3DPropModels.buildDecorProp(
            b = bedBuilder, decor = bedDecor, season = com.example.data.model.FarmSeason.SPRING,
            animTime = 0f, isNight = true, isSelected = false, isMoveMode = false,
            isSofaOccupiedByTwo = false, isBathtubOccupied = false, treeStage = 3, treeHasFruit = false,
            roofMode = "cutaway", includeDynamicFx = false, bedQuiltClosed = true, bedQuiltProgress = 1f, coverOccupancy = 1
        )
        val bedMesh = bedBuilder.pickMesh(0)!!
        val quiltHitDist = bedMesh.hit(
            com.example.ui.farm3d.Ray3D(
                com.example.ui.farm3d.Vec3(bedX - 0.46f, 2.0f, bedZ + 0.08f),
                com.example.ui.farm3d.Vec3(0f, -1f, 0f)
            )
        )!!
        val quiltPeakY = 2.0f - quiltHitDist
        assertTrue("Covered bed must generate quilt peak above lying body >= 0.87m (got $quiltPeakY)", quiltPeakY >= 0.87f)

        // 9. Carried cart allows woodshed_unload & load_logs
        assertTrue(com.example.ui.farm3d.carriedActionAllowed(cart = true, bucket = false, action = "load_logs", zone = "garden"))
        assertTrue(com.example.ui.farm3d.carriedActionAllowed(cart = true, bucket = false, action = "woodshed_unload", zone = "garden"))

        // 10. Upstairs Floor-2 pick filter keeps Floor-1 stairs clickable AND descends to Floor 1
        val stair = com.example.data.model.GardenDecor(
            id = "st1", accessoryId = "straight_stairs", posX = 0.5, posY = 0.5,
            zone = "house", customSpec = com.example.data.model.ModelCustomSpec(floor = 1).encode()
        )
        val bedF2 = com.example.data.model.GardenDecor(
            id = "b2", accessoryId = "double_bed", posX = 0.52, posY = 0.52,
            zone = "house", customSpec = com.example.data.model.ModelCustomSpec(floor = 2).encode()
        )
        val f1Table = com.example.data.model.GardenDecor(
            id = "t1", accessoryId = "dining_table", posX = 0.48, posY = 0.48,
            zone = "house", customSpec = com.example.data.model.ModelCustomSpec(floor = 1).encode()
        )
        val pickF2 = com.example.ui.farm3d.Farm3DRenderer.visibleDecorItemsForFloorPick(
            decorItems = listOf(stair, bedF2, f1Table),
            selectedFloor = 2,
            showingRoof = false
        ).map { it.id }.toSet()
        assertTrue("Upstairs picking must include stairs", "st1" in pickF2)
        assertTrue("Upstairs picking must include Floor 2 furniture", "b2" in pickF2)
        assertTrue("Upstairs picking must keep Floor 1 decor clickable for auto-descent", "t1" in pickF2)

        val ep = com.example.ui.farm3d.Farm3DWorld.stairEndpoints(stair, 0f, 0f)!!
        val downPath = com.example.ui.farm3d.Farm3DWorld.findPathTwoFloors(
            startX = ep.topX, startZ = ep.topZ, startFloor = 2,
            endX = ep.bottomX, endZ = ep.bottomZ, endFloor = 1,
            floor1ExtraWalls = emptyList(), floor2Walls = emptyList(), decorItems = listOf(stair)
        )
        assertNotNull("Stair click from Floor 2 must compute descending path to Floor 1", downPath)
        assertEquals(1, downPath!!.last().floor)

        // 11. Compliant spa bath towel wrap + shoulder/chest sockets + active shower_head spray
        val bathSockets = evalSockets("bath_sockets", "bath", dt = 0.06f, steps = 4)
        assertNotNull("Bathing sockets must resolve chest socket", bathSockets.chest)
        assertNotNull("Bathing sockets must resolve upperChest socket", bathSockets.upperChest)
        assertNotNull("Bathing sockets must resolve leftShoulder socket", bathSockets.leftShoulder)
        val towelBuilderFemale = Farm3DMeshBuilder(4096)
        com.example.ui.farm3d.Farm3DActorModels.buildSkinnedBathTowelAndSuds(
            b = towelBuilderFemale,
            sockets = bathSockets,
            yawDeg = 0f,
            isFemale = true,
            isInWater = true,
            animTime = 0.5f
        )
        assertTrue("Female minimal chest+pelvis soap foam must emit geometry", towelBuilderFemale.vertexCount > 120)
        val towelBuilderMale = Farm3DMeshBuilder(4096)
        com.example.ui.farm3d.Farm3DActorModels.buildSkinnedBathTowelAndSuds(
            b = towelBuilderMale,
            sockets = bathSockets,
            yawDeg = 0f,
            isFemale = false,
            isInWater = false,
            animTime = 0.5f
        )
        assertTrue("Male minimal pelvis soap foam must emit geometry", towelBuilderMale.vertexCount > 60)
        assertTrue("Female chest+pelvis foam must exceed male pelvis-only foam", towelBuilderFemale.vertexCount > towelBuilderMale.vertexCount)

        val showerDecor = com.example.data.model.GardenDecor(id = "sh1", accessoryId = "shower_head", posX = 0.5, posY = 0.5, zone = "house")
        val showerIdle = Farm3DMeshBuilder(1024)
        com.example.ui.farm3d.Farm3DPropModels.buildDynamicPropFx(showerIdle, showerDecor, animTime = 1.0f, showerActive = false)
        assertEquals("Inactive shower_head must emit zero dynamic spray", 0, showerIdle.vertexCount)
        val showerOn = Farm3DMeshBuilder(1024)
        com.example.ui.farm3d.Farm3DPropModels.buildDynamicPropFx(showerOn, showerDecor, animTime = 1.0f, showerActive = true)
        assertTrue("Active shower_head must emit falling water droplets", showerOn.vertexCount > 30)

        // 12. Bathing skin texture sanitizer strips dark superhero straps/trunks outside face box
        assertTrue(bathApp.isBathing)
        assertFalse(clothedAgain.isBathing)
        val bathDraws = ArrayList<com.example.ui.farm3d.SkinnedDrawPrimitive>(4)
        assertTrue(
            renderer.buildTexturedAvatarDraws(
                actorId = "bath_tex_check",
                wx = 0f, wy = 0f, wz = 0f, yawDeg = 0f,
                appearance = bathApp,
                action = "bath",
                dtSec = 0.05f,
                outDraws = bathDraws
            )
        )
        val sanitizedDraws = bathDraws.filter { it.sanitizeBathSkin }
        assertTrue("Bathing avatar must flag superhero body primitive with sanitizeBathSkin", sanitizedDraws.isNotEmpty())
        assertTrue(
            "Only superhero body primitives may set sanitizeBathSkin",
            sanitizedDraws.all { it.material.name.contains("Superhero", ignoreCase = true) }
        )

        val clothedDraws = ArrayList<com.example.ui.farm3d.SkinnedDrawPrimitive>(4)
        assertTrue(
            renderer.buildTexturedAvatarDraws(
                actorId = "clothed_tex_check",
                wx = 0f, wy = 0f, wz = 0f, yawDeg = 0f,
                appearance = clothedAgain,
                action = "idle",
                dtSec = 0.05f,
                outDraws = clothedDraws
            )
        )
        assertTrue("Clothed avatar must not set sanitizeBathSkin", clothedDraws.none { it.sanitizeBathSkin })

        for (bodyId in listOf("body_female", "body_male")) {
            val bSpec = Farm3DActorCatalog.specFor(bodyId)!!
            val bAsset = cache.getOrLoadSync(bSpec) { Farm3DGltfParser.parseFromAssets(context.assets, bSpec) }!!
            val bodyPrim = bAsset.primitives.first { it.material.name.contains("Superhero", ignoreCase = true) }
            val tex = bAsset.textures[bodyPrim.material.textureIndex]
            val clean = com.example.ui.farm3d.Farm3DGltfGpuStore.sanitizeBathSkinRgba(tex.rgbaBytes, tex.width, tex.height)
            val faceY = (tex.height * 0.31f).toInt()
            val faceX = (tex.width * 0.35f).toInt()
            var remainingDark = 0
            for (py in 0 until tex.height) {
                for (px in 0 until tex.width) {
                    val p = (py * tex.width + px) * 4
                    if (py < faceY && px < faceX) {
                        assertEquals("Face R must stay untouched for $bodyId", tex.rgbaBytes[p], clean[p])
                        assertEquals("Face G must stay untouched for $bodyId", tex.rgbaBytes[p + 1], clean[p + 1])
                        assertEquals("Face B must stay untouched for $bodyId", tex.rgbaBytes[p + 2], clean[p + 2])
                    } else {
                        val r = clean[p].toInt() and 0xFF
                        val g = clean[p + 1].toInt() and 0xFF
                        val b = clean[p + 2].toInt() and 0xFF
                        if (com.example.ui.farm3d.Farm3DGltfGpuStore.isDarkSwimsuitPixel(r, g, b)) remainingDark++
                    }
                }
            }
            assertEquals("Zero dark swimsuit pixels must remain outside face box on $bodyId", 0, remainingDark)
        }

        renderer.clear()
        cache.clear()
    }

    private fun boneDistance(a: FloatArray, b: FloatArray): Float {
        val dx = a[12] - b[12]
        val dy = a[13] - b[13]
        val dz = a[14] - b[14]
        return kotlin.math.sqrt(dx * dx + dy * dy + dz * dz)
    }
}
