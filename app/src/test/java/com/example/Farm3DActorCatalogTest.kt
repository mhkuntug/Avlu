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
        assertTrue("Total registered specs should be 142 (72 nature/crops + 70 actors)", Farm3DModelCatalog.allSpecs().size == 142)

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
}
