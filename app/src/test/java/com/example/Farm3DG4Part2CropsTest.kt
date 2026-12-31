package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.CustomizeAxis
import com.example.data.model.FarmLifeCatalog
import com.example.data.model.FarmSeason
import com.example.data.model.GardenCatalog
import com.example.data.model.GardenDecor
import com.example.data.model.ModelCustomizationCatalog
import com.example.data.model.TesterGardenSeed
import com.example.ui.farm3d.Farm3DGltfCache
import com.example.ui.farm3d.Farm3DGltfManifest
import com.example.ui.farm3d.Farm3DGltfParser
import com.example.ui.farm3d.Farm3DMeshBuilder
import com.example.ui.farm3d.Farm3DModelCatalog
import com.example.ui.farm3d.Farm3DPropModels
import com.example.ui.farm3d.Farm3DWorld
import com.example.ui.farm3d.GltfLoadStatus
import com.example.ui.farm3d.ModelCategory
import com.example.ui.farm3d.ModelPivotMode
import com.example.ui.farm3d.PreparedGltfPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.concurrent.Executors
import kotlin.math.abs

/**
 * G4 Part 2b regression suite (Ultimate_Crops, CC0).
 * Verifies all 42 crop-stage & fruit-tree lifecycle GLBs, stage-aware plot & decor resolution,
 * backward-compatibility for legacy crops/saves, garden & kitchen catalog wiring,
 * customization capabilities, procedural fallbacks, and full 72-model cache budget.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Farm3DG4Part2CropsTest {

    private val glbCropSpecies = listOf(
        "corn", "wheat", "rice", "tomato", "pumpkin", "lettuce", "watermelon", "bush_berries"
    )

    private val legacyProceduralCrops = listOf(
        "lavender", "daisy", "strawberry", "succulent", "cherry_blossom", "rosemary", "sunflower", "bonsai"
    )

    @Test
    fun allFortyTwoCropAndFruitTreeGlbsRegisterValidateAndAuditClean() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bundled = context.assets.list("avlu_models").orEmpty().filter { it.endsWith(".glb") }.map { "avlu_models/$it" }.toSet()
        assertTrue("Expected at least 72 models, found ${bundled.size}", bundled.size >= 72)
        assertTrue(Farm3DModelCatalog.validate().isEmpty())
        assertTrue(Farm3DGltfManifest.findMissingAssets(bundled).isEmpty())

        val expectedIds = buildList {
            for (sp in glbCropSpecies) {
                for (s in 1..4) add("${sp}_$s")
            }
            for (prefix in listOf("apple", "orange")) {
                for (s in 1..4) add("${prefix}_$s")
                add("${prefix}_harvested")
            }
        }
        assertEquals(42, expectedIds.size)

        for (id in expectedIds) {
            val spec = Farm3DModelCatalog.specFor(id)
            assertNotNull("$id must be registered in Farm3DModelCatalog", spec)
            spec!!
            val isTree = id.startsWith("apple_") || id.startsWith("orange_")
            assertEquals("$id category", if (isTree) ModelCategory.TREE else ModelCategory.PROP, spec.category)
            assertEquals("$id pivotMode", if (isTree) ModelPivotMode.ORIGIN else ModelPivotMode.BOTTOM_CENTER, spec.pivotMode)
            assertFalse("$id must not replace vertex colors", spec.allowMaterialTint)
            assertTrue("$id must allow procedural fallback", spec.allowProceduralFallback)

            val asset = Farm3DGltfParser.parseFromAssets(context.assets, spec)
            val report = Farm3DGltfManifest.inspectPreparedAsset(asset, spec)
            assertTrue("$id audit issues: ${report.issues}", report.isClean)
            assertEquals("$id target height", spec.targetHeightMeters!!, asset.normalizedBounds.height, 0.02f)

            if (spec.pivotMode == ModelPivotMode.BOTTOM_CENTER) {
                assertEquals("$id minY grounded", 0f, asset.normalizedBounds.minY, 0.02f)
            }
            for (prim in asset.primitives) {
                assertEquals(prim.vertexCount * PreparedGltfPrimitive.FLOATS_PER_VERTEX, prim.vertices15.size)
                assertEquals(prim.vertexCount * 3, prim.pickPoints.size)
            }
        }
    }

    @Test
    fun plotStageAndFruitTreeLifecycleResolversPreserveLegacySaves() {
        for (sp in glbCropSpecies) {
            for (stage in 0..3) {
                val spec = Farm3DModelCatalog.cropSpecForPlot(sp, stage)
                assertNotNull("$sp stage $stage must resolve to GLB", spec)
                assertEquals("${sp}_${stage + 1}", spec!!.modelId)
            }
            assertEquals("${sp}_1", Farm3DModelCatalog.cropSpecForPlot(sp, -2)?.modelId)
            assertEquals("${sp}_4", Farm3DModelCatalog.cropSpecForPlot(sp, 9)?.modelId)

            val offsets = Farm3DModelCatalog.cropClusterOffsets(sp, slotSeed = 7)
            assertTrue("$sp must have at least 1 cluster offset", offsets.isNotEmpty())
            for ((dx, dz, _) in offsets) {
                assertTrue("$sp dx=$dx out of 1.70m bed", abs(dx) <= 0.50f)
                assertTrue("$sp dz=$dz out of 1.70m bed", abs(dz) <= 0.50f)
            }
        }

        // Legacy procedural crops stay null so Farm3DWorldModels.build3DCrop draws them identically
        for (legacy in legacyProceduralCrops) {
            for (stage in 0..3) {
                assertNull("$legacy must remain procedural", Farm3DModelCatalog.cropSpecForPlot(legacy, stage))
            }
        }

        // Fruit tree stages + harvested state (all 5 fruit tree species use stage-aware GLBs with distinct tints)
        for (
            (treeId, prefix) in listOf(
                "tree_apple" to "apple",
                "apple_tree" to "apple",
                "tree_cherry" to "apple",
                "tree_orange" to "orange",
                "tree_lemon" to "orange",
                "tree_peach" to "orange"
            )
        ) {
            assertEquals("${prefix}_1", Farm3DModelCatalog.decorSpecForState(treeId, treeStage = 0, treeHasFruit = false)?.modelId)
            assertEquals("${prefix}_2", Farm3DModelCatalog.decorSpecForState(treeId, treeStage = 1, treeHasFruit = false)?.modelId)
            assertEquals("${prefix}_3", Farm3DModelCatalog.decorSpecForState(treeId, treeStage = 2, treeHasFruit = true)?.modelId)
            assertEquals("${prefix}_4", Farm3DModelCatalog.decorSpecForState(treeId, treeStage = 3, treeHasFruit = true)?.modelId)
            assertEquals("${prefix}_harvested", Farm3DModelCatalog.decorSpecForState(treeId, treeStage = 3, treeHasFruit = false)?.modelId)
        }

        // Legacy yard trees & blossom bush now bind cleanly to diversified bundled GLBs
        assertEquals("common_tree_5", Farm3DModelCatalog.decorSpecForState("oak_tree", treeStage = 3, treeHasFruit = false)?.modelId)
        assertEquals("pine_tree_5", Farm3DModelCatalog.decorSpecForState("cypress_tree", treeStage = 3, treeHasFruit = false)?.modelId)
        assertEquals("bush_common_flowers", Farm3DModelCatalog.decorSpecForState("blossom_bush", treeStage = 3, treeHasFruit = false)?.modelId)
    }

    @Test
    fun newCropsOrangeTreeAndKitchenRecipesAreWiredInCatalogs() {
        val plantIds = GardenCatalog.plants.map { it.id }.toSet()
        for (sp in glbCropSpecies) {
            assertTrue("$sp missing from GardenCatalog.plants", sp in plantIds)
        }
        for (legacy in legacyProceduralCrops) {
            assertTrue("$legacy legacy plant missing", legacy in plantIds)
        }

        val orangeProp = FarmLifeCatalog.placeableProps.firstOrNull { it.id == "tree_orange" }
        assertNotNull("tree_orange missing from placeableProps", orangeProp)
        assertTrue(orangeProp!!.isTree)
        assertEquals("orange", orangeProp.fruitId)
        assertEquals("Portakal", FarmLifeCatalog.ingredientLabel("orange"))

        val recipeIds = FarmLifeCatalog.recipes.map { it.id }.toSet()
        for (expectedRecipe in listOf("tomato_soup", "village_salad", "orange_juice", "pumpkin_dessert")) {
            assertTrue("$expectedRecipe missing from recipes", expectedRecipe in recipeIds)
        }

        for (treeId in listOf("tree_apple", "apple_tree", "tree_orange")) {
            val cap = ModelCustomizationCatalog.capabilityForDecor(treeId)
            assertEquals("$treeId uniformOnly axis", setOf(CustomizeAxis.UNIFORM_ONLY), cap.allowedAxes)
            assertEquals(3.25f, cap.refHeight, 0.02f)
        }

        val orangeBox = Farm3DWorld.decorCollisionBox(
            GardenDecor(id = "col_orange", accessoryId = "tree_orange", posX = 0.5, posY = 0.7, zone = "garden")
        )
        assertNotNull("tree_orange must have trunk collision box", orangeBox)
        orangeBox!!
        assertEquals(0.68f, orangeBox.maxX - orangeBox.minX, 0.02f)

        val fallbackMesh = Farm3DMeshBuilder(512)
        Farm3DPropModels.buildDecorProp(
            b = fallbackMesh,
            decor = GardenDecor(id = "fb_orange", accessoryId = "tree_orange", posX = 0.5, posY = 0.7, zone = "garden"),
            season = FarmSeason.SUMMER,
            animTime = 0f,
            isNight = false,
            isSelected = false,
            isMoveMode = false,
            isSofaOccupiedByTwo = false,
            isBathtubOccupied = false,
            treeStage = 3,
            treeHasFruit = true
        )
        assertTrue("tree_orange procedural fallback must generate geometry", fallbackMesh.vertexCount >= 50)
    }

    @Test
    fun allFourHundredNinetyEightStaticModelsLoadIntoDefaultCpuCacheWithZeroEvictionsAndValidTesterSeed() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cache = Farm3DGltfCache(
            maxMemoryBytes = 128 * 1024 * 1024,
            externalExecutor = Executors.newSingleThreadExecutor()
        )
        try {
            val specs = Farm3DModelCatalog.staticSceneSpecs()
            assertEquals(498, specs.size)
            for (spec in specs) {
                val prepared = cache.getOrLoadSync(spec) {
                    Farm3DGltfParser.parseFromAssets(context.assets, spec)
                }
                assertNotNull("${spec.modelId} failed loading", prepared)
                val diag = cache.diagnosticFor(spec.modelId)!!
                assertEquals(GltfLoadStatus.LOADED, diag.status)
                assertFalse(diag.fallbackActive)
            }
            assertEquals(498, cache.cachedModelCount())
            assertEquals(0, cache.evictions)
            assertTrue(
                "Total CPU bytes ${cache.totalCachedBytes()} exceeded budget ${cache.maxMemoryBytes}",
                cache.totalCachedBytes() <= cache.maxMemoryBytes
            )
        } finally {
            cache.shutdown()
        }

        val seedDecor = TesterGardenSeed.createDecor(1_700_000_000_000L)
        val orangeTree = seedDecor.firstOrNull { it.accessoryId == "tree_orange" }
        assertNotNull("TesterGardenSeed must seed test_tree_orange", orangeTree)
        val ox = Farm3DWorld.normToWorldX(orangeTree!!.posX)
        val oz = Farm3DWorld.normToWorldZ(orangeTree.posY)
        assertTrue(ox in -14.5f..14.5f)
        assertTrue(oz in -13.5f..13.5f)
        assertFalse(Farm3DWorld.isInsideHouse(ox, oz))
        assertFalse(Farm3DWorld.isInsideBarn(ox, oz))

        val seedPlots = TesterGardenSeed.createPlots(1_700_000_000_000L)
        for (species in listOf("corn", "tomato", "pumpkin", "wheat")) {
            val plot = seedPlots.firstOrNull { it.species == species }
            assertNotNull("TesterGardenSeed must seed GLB crop '$species'", plot)
            assertTrue(
                "Slot ${plot!!.slotIndex} for '$species' must be farmable",
                Farm3DWorld.isFarmableSlot(plot.slotIndex.toInt())
            )
        }
    }
}
