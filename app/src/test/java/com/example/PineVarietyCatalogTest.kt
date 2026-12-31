package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.FarmLifeCatalog
import com.example.data.model.FarmSeason
import com.example.data.model.GardenCatalog
import com.example.data.model.GardenDecor
import com.example.data.model.ModelCustomizationCatalog
import com.example.ui.farm3d.Farm3DGltfParser
import com.example.ui.farm3d.Farm3DMeshBuilder
import com.example.ui.farm3d.Farm3DModelCatalog
import com.example.ui.farm3d.Farm3DWorld
import com.example.ui.farm3d.Farm3DWorldModels
import com.example.ui.farm3d.InteriorCc0ModelSpecs
import com.example.ui.farm3d.PineVarietyCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PineVarietyCatalogTest {

    @Test
    fun forestPineTreesUseDiversifiedBundledGlbModelsWithVariedScalesAndTones() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val assets = context.assets

        val pines = Farm3DWorld.FOREST_TREES.filter { it.species == "pine" }
        assertEquals(13, pines.size)

        val modelsUsed = HashSet<String>()
        val foliageTones = HashSet<Triple<Int, Int, Int>>()
        val flips = HashSet<Boolean>()
        val heightMultipliers = HashSet<Int>()

        for (tree in pines) {
            val visual = PineVarietyCatalog.forestPineVisual(tree, FarmSeason.SUMMER)
            modelsUsed.add(visual.modelId)
            flips.add(visual.flipX)
            heightMultipliers.add((visual.scaleY * 100f).toInt())
            foliageTones.add(
                Triple(
                    (visual.foliageTint.r * 100f).toInt(),
                    (visual.foliageTint.g * 100f).toInt(),
                    (visual.foliageTint.b * 100f).toInt()
                )
            )
            assertTrue("${tree.id} scaleXZ out of range: ${visual.scaleXZ}", visual.scaleXZ in 0.55f..1.65f)
            assertTrue("${tree.id} scaleY out of range: ${visual.scaleY}", visual.scaleY in 0.55f..1.70f)

            val spec = Farm3DModelCatalog.specFor(visual.modelId)
            assertNotNull("Missing model spec ${visual.modelId}", spec)
            assets.open(spec!!.assetPath).use { stream ->
                assertTrue("GLB empty for ${visual.modelId}", stream.available() > 0)
            }

            // Seasonal foliage tint responds subtly to autumn/winter
            val winter = PineVarietyCatalog.forestPineVisual(tree, FarmSeason.WINTER)
            assertTrue("Winter pine foliage should be slightly cooler than summer", winter.foliageTint.b >= visual.foliageTint.b)
        }

        assertEquals("Forest pines should alternate across both pine GLBs", setOf("pine_tree_1", "pine_tree_5"), modelsUsed)
        assertEquals("Forest pines should vary flipX", setOf(false, true), flips)
        assertTrue("Expected at least 4 distinct pine foliage tones", foliageTones.size >= 4)
        assertTrue("Expected varied pine heights", heightMultipliers.size >= 6)
    }

    @Test
    fun buildForestGroveSkipsOldProceduralPineGeometryWhenExternalGlbsAreActive() {
        val bWithGlb = Farm3DMeshBuilder(4096)
        Farm3DWorldModels.buildForestGrove(
            b = bWithGlb,
            season = FarmSeason.SUMMER,
            forestCutData = emptyMap(),
            nowMs = 1_000_000L,
            fallingTrees = emptyMap(),
            lodReduced = false,
            hasExternalForestTree = { true }
        )

        val bWithoutGlb = Farm3DMeshBuilder(4096)
        Farm3DWorldModels.buildForestGrove(
            b = bWithoutGlb,
            season = FarmSeason.SUMMER,
            forestCutData = emptyMap(),
            nowMs = 1_000_000L,
            fallingTrees = emptyMap(),
            lodReduced = false,
            hasExternalForestTree = { false }
        )

        // Old stacked-cone pine geometry is gone either way; with external GLBs standing pines don't even emit stump bases.
        assertTrue(bWithGlb.vertexCount < bWithoutGlb.vertexCount)

        // Ensure bundled pine_tree_1 & pine_tree_5 parse cleanly with valid pick geometry and Bark/Leaves primitives
        val context = ApplicationProvider.getApplicationContext<Context>()
        for (pid in PineVarietyCatalog.FOREST_PINE_MODEL_IDS) {
            val spec = Farm3DModelCatalog.specFor(pid)!!
            val asset = Farm3DGltfParser.parseFromAssets(context.assets, spec)
            assertTrue("$pid must have >= 2 primitives (bark + needles)", asset.primitives.size >= 2)
            assertTrue("$pid must have non-zero height", asset.normalizedBounds.height > 2.5f)
        }
    }

    @Test
    fun diversifiedCatalogPineVariantsPassValidationZonesCollisionsAndCustomization() {
        val issues = Farm3DModelCatalog.validate()
        assertTrue("Catalog validation failed: $issues", issues.isEmpty())

        assertEquals(4, PineVarietyCatalog.catalogVariants.size)
        val heights = HashSet<Float>()
        val tints = HashSet<Triple<Float, Float, Float>>()

        for (v in PineVarietyCatalog.catalogVariants) {
            heights.add(v.heightMeters)
            tints.add(Triple(v.foliageTint.r, v.foliageTint.g, v.foliageTint.b))

            val resolved = Farm3DModelCatalog.decorSpecForState(v.accessoryId)
            assertNotNull("Variant ${v.accessoryId} must resolve", resolved)
            assertEquals(v.baseModelId, resolved!!.modelId)
            assertNotNull("Variant ${v.accessoryId} transform must resolve", InteriorCc0ModelSpecs.visualTransformFor(v.accessoryId))

            assertEquals(v.label, FarmLifeCatalog.propById(v.accessoryId).name)
            assertEquals(v.label, GardenCatalog.accessoryById(v.accessoryId).name)
            assertEquals("trees", FarmLifeCatalog.decorSubCategoryForProp(v.accessoryId))
            assertEquals(setOf("garden"), Farm3DWorld.allowedZonesForProp(v.accessoryId))

            val cap = ModelCustomizationCatalog.capabilityForDecor(v.accessoryId)
            assertFalse("Generic fallback label used for ${v.accessoryId}", cap.label == "Dekor")
            assertEquals(v.label, cap.label)

            val box = Farm3DWorld.decorCollisionBox(
                GardenDecor(id = "c_${v.accessoryId}", accessoryId = v.accessoryId, posX = 0.5, posY = 0.7, zone = "garden")
            )
            assertNotNull("Trunk collision required for ${v.accessoryId}", box)
            assertNotEquals(0f, box!!.maxX - box.minX)
        }

        assertEquals(4, heights.size)
        assertEquals(4, tints.size)
    }
}
