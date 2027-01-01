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
import com.example.ui.farm3d.Farm3DPropModels
import com.example.ui.farm3d.Farm3DWorld
import com.example.ui.farm3d.Farm3DWorldModels
import com.example.ui.farm3d.InteriorCc0ModelSpecs
import com.example.ui.farm3d.NatureVarietyCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NatureVarietyCatalogTest {

    @Test
    fun forestOakTreesUseDiversifiedBroadleafGlbsWithVariedScalesAndSeasons() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val assets = context.assets

        val oaks = Farm3DWorld.FOREST_TREES.filter { it.species == "oak" }
        assertEquals(11, oaks.size)

        val modelsUsed = HashSet<String>()
        val foliageTones = HashSet<Triple<Int, Int, Int>>()
        val flips = HashSet<Boolean>()
        val heightMultipliers = HashSet<Int>()

        for (tree in oaks) {
            val visual = NatureVarietyCatalog.forestOakVisual(tree, FarmSeason.SUMMER)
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
            assertTrue("${tree.id} scaleXZ out of range: ${visual.scaleXZ}", visual.scaleXZ in 0.85f..2.25f)
            assertTrue("${tree.id} scaleY out of range: ${visual.scaleY}", visual.scaleY in 0.85f..2.35f)

            val spec = Farm3DModelCatalog.specFor(visual.modelId)
            assertNotNull("Missing model spec ${visual.modelId}", spec)
            assets.open(spec!!.assetPath).use { stream ->
                assertTrue("GLB empty for ${visual.modelId}", stream.available() > 0)
            }

            val autumn = NatureVarietyCatalog.forestOakVisual(tree, FarmSeason.AUTUMN)
            assertTrue(
                "Autumn oak foliage (${autumn.foliageTint.r}) should be warmer than summer (${visual.foliageTint.r})",
                autumn.foliageTint.r >= visual.foliageTint.r
            )
        }

        assertEquals(
            "Forest oaks must distribute across all 5 broadleaf GLBs",
            NatureVarietyCatalog.FOREST_OAK_MODEL_IDS.toSet(),
            modelsUsed
        )
        assertEquals("Forest oaks should vary flipX", setOf(false, true), flips)
        assertTrue("Expected varied oak foliage tones", foliageTones.size >= 4)
        assertTrue("Expected varied oak heights", heightMultipliers.size >= 6)
    }

    @Test
    fun forestUndergrowthBushesReplaceProceduralShrubsAndStayOffTrail() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bushes = NatureVarietyCatalog.forestUndergrowthBushes(FarmSeason.SUMMER)
        assertEquals(9, bushes.size)

        val modelsUsed = HashSet<String>()
        var floweringCount = 0
        for (bush in bushes) {
            modelsUsed.add(bush.modelId)
            assertTrue("Bush ${bush.id} wx=${bush.wx} outside Western Forest", bush.wx in -26f..-15f)
            assertTrue("Bush ${bush.id} wz=${bush.wz} outside forest span", bush.wz in -12f..12f)
            assertTrue("Bush ${bush.id} wz=${bush.wz} encroaches on forest path", abs(bush.wz) > 1.0f)

            val spec = Farm3DModelCatalog.specFor(bush.modelId)!!
            val parsed = Farm3DGltfParser.parseFromAssets(context.assets, spec)
            assertTrue("${bush.modelId} parsed empty", parsed.primitives.isNotEmpty())
            if (bush.modelId == "bush_common_flowers" || bush.modelId == "flowering_bush") {
                assertNotNull("${bush.id} flowering bush needs accent flower tint", bush.accentTint)
                floweringCount++
            }
        }

        assertEquals(NatureVarietyCatalog.FOREST_BUSH_MODEL_IDS.toSet(), modelsUsed)
        assertTrue("Expected multiple flowering bushes in forest undergrowth", floweringCount >= 3)

        // With all external forest trees active, buildForestGrove only builds terrain rocks & nurse logs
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
        assertTrue("Standing forest trees skip stumps when GLBs active", bWithGlb.vertexCount < bWithoutGlb.vertexCount)
    }

    @Test
    fun legacyTreesAndBushesBindToGlbsWithDistinctTransformsTintsAndStandIns() {
        val legacyBindings = mapOf(
            "oak_tree" to "common_tree_5",
            "cypress_tree" to "pine_tree_5",
            "tree_cherry" to "apple_4",
            "tree_lemon" to "orange_4",
            "tree_peach" to "orange_4",
            "blossom_bush" to "bush_common_flowers"
        )
        for ((accessoryId, expectedGlb) in legacyBindings) {
            val resolved = Farm3DModelCatalog.decorSpecForState(accessoryId, treeStage = 3, treeHasFruit = true)
            assertNotNull("$accessoryId must resolve to GLB", resolved)
            assertEquals(expectedGlb, resolved!!.modelId)

            val tx = InteriorCc0ModelSpecs.visualTransformFor(accessoryId, treeStage = 3, treeGrowth01 = 1f)
            assertNotNull("$accessoryId needs VisualReplacementTransform", tx)
            assertNotNull("$accessoryId needs foliage tint", NatureVarietyCatalog.placedFoliageTint("t_$accessoryId", accessoryId, FarmSeason.SPRING))

            // Stand-in fallback stays valid in all seasons while GLBs stream in
            for (season in FarmSeason.entries) {
                val b = Farm3DMeshBuilder(512)
                Farm3DPropModels.buildDecorProp(
                    b = b,
                    decor = GardenDecor(id = "standin_$accessoryId", accessoryId = accessoryId, posX = 0.5, posY = 0.7, zone = "garden"),
                    season = season,
                    animTime = 0f,
                    isNight = false,
                    isSelected = false,
                    isMoveMode = false,
                    isSofaOccupiedByTwo = false,
                    isBathtubOccupied = false,
                    treeStage = 3,
                    treeHasFruit = true
                )
                assertTrue("$accessoryId stand-in empty in $season (verts=${b.vertexCount})", b.vertexCount >= 50)
            }
        }

        // Growth progression scales oak_tree and cypress_tree continuously
        val oakYoung = InteriorCc0ModelSpecs.visualTransformFor("oak_tree", treeStage = 0, treeGrowth01 = 0f)!!
        val oakMature = InteriorCc0ModelSpecs.visualTransformFor("oak_tree", treeStage = 3, treeGrowth01 = 1f)!!
        assertTrue(oakMature.scaleY > oakYoung.scaleY * 2f)

        val cypressMature = InteriorCc0ModelSpecs.visualTransformFor("cypress_tree", treeStage = 3, treeGrowth01 = 1f)!!
        assertTrue("Cypress silhouette should remain slender relative to height", cypressMature.scaleX < cypressMature.scaleY * 0.5f)

        // Cherry, lemon, and peach retain distinct fruit/flower accent tints
        val cherryAccent = NatureVarietyCatalog.placedAccentTint("c", "tree_cherry", FarmSeason.SUMMER)!!
        val lemonAccent = NatureVarietyCatalog.placedAccentTint("l", "tree_lemon", FarmSeason.SUMMER)!!
        val peachAccent = NatureVarietyCatalog.placedAccentTint("p", "tree_peach", FarmSeason.SUMMER)!!
        assertNotEquals(cherryAccent, lemonAccent)
        assertNotEquals(lemonAccent, peachAccent)
        assertNotEquals(cherryAccent, peachAccent)
    }

    @Test
    fun diversifiedCatalogNatureVariantsPassValidationZonesCollisionsAndCustomization() {
        val issues = Farm3DModelCatalog.validate()
        assertTrue("Catalog validation failed: $issues", issues.isEmpty())

        assertEquals(6, NatureVarietyCatalog.catalogVariants.size)
        val tints = HashSet<Triple<Float, Float, Float>>()

        for (v in NatureVarietyCatalog.catalogVariants) {
            tints.add(Triple(v.foliageTint.r, v.foliageTint.g, v.foliageTint.b))

            val resolved = Farm3DModelCatalog.decorSpecForState(v.accessoryId)
            assertNotNull("Variant ${v.accessoryId} must resolve", resolved)
            assertEquals(v.baseModelId, resolved!!.modelId)
            assertNotNull("Variant ${v.accessoryId} transform must resolve", InteriorCc0ModelSpecs.visualTransformFor(v.accessoryId))

            assertEquals(v.label, FarmLifeCatalog.propById(v.accessoryId).name)
            assertEquals(v.label, GardenCatalog.accessoryById(v.accessoryId).name)
            assertEquals(v.subCategory, FarmLifeCatalog.decorSubCategoryForProp(v.accessoryId))
            assertEquals(setOf("garden"), Farm3DWorld.allowedZonesForProp(v.accessoryId))

            val cap = ModelCustomizationCatalog.capabilityForDecor(v.accessoryId)
            assertFalse("Generic fallback label used for ${v.accessoryId}", cap.label == "Dekor" || cap.label == "Ağaç")
            assertEquals(v.label, cap.label)

            val box = Farm3DWorld.decorCollisionBox(
                GardenDecor(id = "c_${v.accessoryId}", accessoryId = v.accessoryId, posX = 0.5, posY = 0.7, zone = "garden")
            )
            assertNotNull("Collision required for ${v.accessoryId}", box)
            assertNotEquals(0f, box!!.maxX - box.minX)
        }

        assertEquals(6, tints.size)
    }
}
