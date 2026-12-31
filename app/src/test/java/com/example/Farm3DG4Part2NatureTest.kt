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
import com.example.ui.farm3d.GltfAlphaMode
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
 * G4 Part 2a regression suite (Stylized Nature MegaKit, CC0).
 * Verifies all 22 bundled MegaKit GLBs, catalog validation, alphaCutoff preservation,
 * grounded BOTTOM_CENTER pivots, customization bounds, nature/rocks categorization,
 * trunk/boulder vs walkable collisions, procedural fallbacks, and full 30-model cache budget.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Farm3DG4Part2NatureTest {

    private val megaKitModels: Map<String, MegaKitExpectation> = linkedMapOf(
        // Trees (6)
        "common_tree_3" to MegaKitExpectation(ModelCategory.TREE, ModelPivotMode.ORIGIN, 4.10f, "trees", uniformOnly = true),
        "common_tree_5" to MegaKitExpectation(ModelCategory.TREE, ModelPivotMode.ORIGIN, 4.20f, "trees", uniformOnly = true),
        "dead_tree_1" to MegaKitExpectation(ModelCategory.TREE, ModelPivotMode.ORIGIN, 3.20f, "trees", uniformOnly = true),
        "pine_tree_1" to MegaKitExpectation(ModelCategory.TREE, ModelPivotMode.ORIGIN, 3.90f, "trees", uniformOnly = true),
        "pine_tree_5" to MegaKitExpectation(ModelCategory.TREE, ModelPivotMode.ORIGIN, 4.30f, "trees", uniformOnly = true),
        "twisted_tree_3" to MegaKitExpectation(ModelCategory.TREE, ModelPivotMode.ORIGIN, 4.40f, "trees", uniformOnly = true),
        // Bushes & foliage (9)
        "bush_common" to MegaKitExpectation(ModelCategory.FOLIAGE, ModelPivotMode.BOTTOM_CENTER, 1.00f, "plants", uniformOnly = true),
        "bush_common_flowers" to MegaKitExpectation(ModelCategory.FOLIAGE, ModelPivotMode.BOTTOM_CENTER, 1.04f, "plants", uniformOnly = true),
        "flower_3_group" to MegaKitExpectation(ModelCategory.FOLIAGE, ModelPivotMode.BOTTOM_CENTER, 0.56f, "plants", uniformOnly = true),
        "flower_4_group" to MegaKitExpectation(ModelCategory.FOLIAGE, ModelPivotMode.BOTTOM_CENTER, 0.62f, "plants", uniformOnly = true),
        "clover_1" to MegaKitExpectation(ModelCategory.FOLIAGE, ModelPivotMode.BOTTOM_CENTER, 0.46f, "plants", uniformOnly = true),
        "fern_1" to MegaKitExpectation(ModelCategory.FOLIAGE, ModelPivotMode.BOTTOM_CENTER, 0.38f, "plants", uniformOnly = true),
        "grass_wispy_tall" to MegaKitExpectation(ModelCategory.FOLIAGE, ModelPivotMode.BOTTOM_CENTER, 0.54f, "plants", uniformOnly = true),
        "grass_common_tall" to MegaKitExpectation(ModelCategory.FOLIAGE, ModelPivotMode.BOTTOM_CENTER, 0.58f, "plants", uniformOnly = true),
        "plant_1" to MegaKitExpectation(ModelCategory.FOLIAGE, ModelPivotMode.BOTTOM_CENTER, 0.52f, "plants", uniformOnly = true),
        // Rocks & pebbles (6)
        "rock_medium_1" to MegaKitExpectation(ModelCategory.ROCK, ModelPivotMode.BOTTOM_CENTER, 1.05f, "rocks", uniformOnly = true),
        "rock_medium_2" to MegaKitExpectation(ModelCategory.ROCK, ModelPivotMode.BOTTOM_CENTER, 0.90f, "rocks", uniformOnly = true),
        "rock_medium_3" to MegaKitExpectation(ModelCategory.ROCK, ModelPivotMode.BOTTOM_CENTER, 1.15f, "rocks", uniformOnly = true),
        "pebble_round_1" to MegaKitExpectation(ModelCategory.ROCK, ModelPivotMode.BOTTOM_CENTER, 0.12f, "rocks", uniformOnly = true),
        "pebble_round_4" to MegaKitExpectation(ModelCategory.ROCK, ModelPivotMode.BOTTOM_CENTER, 0.11f, "rocks", uniformOnly = true),
        "pebble_square_1" to MegaKitExpectation(ModelCategory.ROCK, ModelPivotMode.BOTTOM_CENTER, 0.14f, "rocks", uniformOnly = true),
        // Rock paths & mushrooms (5)
        "rock_path_round_small_1" to MegaKitExpectation(ModelCategory.PROP, ModelPivotMode.BOTTOM_CENTER, 0.11f, "rocks", uniformOnly = true),
        "rock_path_square_small_2" to MegaKitExpectation(ModelCategory.PROP, ModelPivotMode.BOTTOM_CENTER, 0.14f, "rocks", uniformOnly = true),
        "rock_path_square_wide" to MegaKitExpectation(ModelCategory.PROP, ModelPivotMode.BOTTOM_CENTER, 0.16f, "rocks", uniformOnly = true),
        "mushroom_common" to MegaKitExpectation(ModelCategory.PROP, ModelPivotMode.BOTTOM_CENTER, 0.36f, "plants", uniformOnly = true),
        "mushroom_laetiporus" to MegaKitExpectation(ModelCategory.PROP, ModelPivotMode.BOTTOM_CENTER, 0.48f, "plants", uniformOnly = true)
    )

    private data class MegaKitExpectation(
        val category: ModelCategory,
        val pivotMode: ModelPivotMode,
        val targetHeight: Float,
        val natureSubCategory: String,
        val uniformOnly: Boolean
    )

    @Test
    fun catalogRegistersAllMegaKitModelsAndBundledGlbAssetsExist() {
        assertEquals(26, megaKitModels.size)
        assertTrue(
            "Production catalog must validate cleanly: ${Farm3DModelCatalog.validate()}",
            Farm3DModelCatalog.validate().isEmpty()
        )
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bundled = context.assets.list("avlu_models").orEmpty().filter { it.endsWith(".glb") }.map { "avlu_models/$it" }.toSet()
        assertTrue("Expected at least 76 models, found ${bundled.size}", bundled.size >= 76)
        assertTrue(Farm3DGltfManifest.findMissingAssets(bundled).isEmpty())
        for (id in megaKitModels.keys) {
            assertTrue("$id must be registered in Farm3DModelCatalog", Farm3DModelCatalog.hasExternalModel(id))
        }
    }

    @Test
    fun megaKitGlbModelsAuditCleanPreserveAlphaCutoffAndMatchCapabilities() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        for ((id, expect) in megaKitModels) {
            val spec = Farm3DModelCatalog.specFor(id)!!
            assertEquals("$id category", expect.category, spec.category)
            assertEquals("$id pivotMode", expect.pivotMode, spec.pivotMode)
            assertEquals("$id targetHeight", expect.targetHeight, spec.targetHeightMeters!!, 1e-4f)
            assertFalse("$id natural textures must not be tinted", spec.allowMaterialTint)
            assertTrue("$id procedural fallback must be enabled", spec.allowProceduralFallback)

            val raw = context.assets.open(spec.assetPath).use { it.readBytes() }
            val rawText = String(raw, Charsets.ISO_8859_1)
            assertFalse("$id GLB must not contain unused normalTexture", rawText.contains("normalTexture"))

            val asset = Farm3DGltfParser.parseFromAssets(context.assets, spec)
            val report = Farm3DGltfManifest.inspectPreparedAsset(asset, spec)
            assertTrue("$id audit issues: ${report.issues}", report.isClean)
            assertEquals("$id height", expect.targetHeight, asset.normalizedBounds.height, 0.02f)

            if (expect.pivotMode == ModelPivotMode.BOTTOM_CENTER) {
                assertEquals("$id grounded minY", 0f, asset.normalizedBounds.minY, 0.02f)
            }

            for (prim in asset.primitives) {
                assertEquals(prim.vertexCount * PreparedGltfPrimitive.FLOATS_PER_VERTEX, prim.vertices15.size)
                if (prim.material.alphaMode == GltfAlphaMode.MASK) {
                    assertEquals("$id MASK cutoff should match MegaKit 0.2", 0.2f, prim.material.alphaCutoff, 0.02f)
                }
                if (prim.material.textureIndex >= 0) {
                    val tex = asset.textures[prim.material.textureIndex]
                    assertTrue("${spec.modelId} empty texture", tex.rgbaBytes.isNotEmpty())
                }
            }

            val cap = ModelCustomizationCatalog.capabilityForDecor(id)
            assertEquals("$id capability height", expect.targetHeight, cap.refHeight, 0.02f)
            assertEquals("$id capability width", asset.normalizedBounds.width, cap.refWidth, 0.03f)
            assertEquals("$id capability depth", asset.normalizedBounds.depth, cap.refDepth, 0.03f)
            assertEquals("$id spec footprintW", spec.footprintWidth, cap.refWidth, 0.03f)
            assertEquals("$id spec footprintD", spec.footprintDepth, cap.refDepth, 0.03f)
            if (expect.uniformOnly) {
                assertEquals("$id uniform-only axis", setOf(CustomizeAxis.UNIFORM_ONLY), cap.allowedAxes)
            } else {
                assertTrue("$id should allow width/depth/height", CustomizeAxis.WIDTH in cap.allowedAxes)
            }
            assertTrue("$id label missing", cap.label != "Dekor" && cap.label != "Ağaç")
        }
    }

    @Test
    fun megaKitIdsAreWiredAcrossGardenFarmLifeCategoriesAndTesterSeed() {
        val seed = TesterGardenSeed.createDecor(1_700_000_000_000L)
        for ((id, expect) in megaKitModels) {
            val acc = GardenCatalog.accessories.filter { it.id == id }
            assertEquals("$id once in GardenCatalog", 1, acc.size)
            assertEquals(-1, acc[0].spriteCol)
            assertEquals(-1, acc[0].spriteRow)

            val props = FarmLifeCatalog.placeableProps.filter { it.id == id }
            assertEquals("$id once in FarmLifeCatalog", 1, props.size)
            assertEquals("garden", props[0].category)
            assertFalse(props[0].isTree)
            assertNull(props[0].fruitId)

            assertEquals("nature", FarmLifeCatalog.decorCategoryForProp(id))
            assertEquals(expect.natureSubCategory, FarmLifeCatalog.decorSubCategoryForProp(id))
            assertEquals(setOf("garden"), Farm3DWorld.allowedZonesForProp(id))

            val seeded = seed.filter { it.accessoryId == id }
            assertEquals("$id seeded once", 1, seeded.size)
            assertEquals("garden", seeded[0].zone)
        }
    }

    @Test
    fun collisionBoxesBlockTreesBushesAndBouldersWhileGroundcoverPebblesAndPathsStayWalkable() {
        fun boxFor(id: String, rot: Double = 0.0) = Farm3DWorld.decorCollisionBox(
            GardenDecor(id = "col_$id", accessoryId = id, posX = 0.5, posY = 0.7, zone = "garden", rotationDeg = rot)
        )
        fun halfW(b: Farm3DWorld.WallBox) = (b.maxX - b.minX) * 0.5f
        fun halfD(b: Farm3DWorld.WallBox) = (b.maxZ - b.minZ) * 0.5f

        for (treeId in listOf("common_tree_3", "common_tree_5", "dead_tree_1", "pine_tree_1", "pine_tree_5", "twisted_tree_3")) {
            val box = boxFor(treeId)!!
            assertTrue("$treeId trunk collision width", halfW(box) in 0.32f..0.44f)
            assertTrue("$treeId trunk collision depth", halfD(box) in 0.32f..0.44f)
        }
        for (bushId in listOf("bush_common", "bush_common_flowers")) {
            val box = boxFor(bushId)!!
            assertEquals(0.58f, halfW(box), 0.01f)
            assertEquals(0.58f, halfD(box), 0.01f)
        }

        val rock1 = boxFor("rock_medium_1")!!
        val rock1Rot = boxFor("rock_medium_1", 90.0)!!
        assertEquals(0.72f, halfW(rock1), 0.01f)
        assertEquals(0.66f, halfD(rock1), 0.01f)
        assertEquals(0.66f, halfW(rock1Rot), 0.01f)
        assertEquals(0.72f, halfD(rock1Rot), 0.01f)

        val rock2 = boxFor("rock_medium_2")!!
        val rock2Rot = boxFor("rock_medium_2", 90.0)!!
        assertEquals(0.68f, halfW(rock2), 0.01f)
        assertEquals(0.56f, halfD(rock2), 0.01f)
        assertEquals(0.56f, halfW(rock2Rot), 0.01f)
        assertEquals(0.68f, halfD(rock2Rot), 0.01f)

        val rock3 = boxFor("rock_medium_3")!!
        assertEquals(0.80f, halfW(rock3), 0.01f)
        assertEquals(0.82f, halfD(rock3), 0.01f)

        for (walkableId in listOf(
            "flower_3_group", "flower_4_group", "clover_1", "fern_1", "grass_wispy_tall", "grass_common_tall", "plant_1",
            "pebble_round_1", "pebble_round_4", "pebble_square_1",
            "rock_path_round_small_1", "rock_path_square_small_2", "rock_path_square_wide",
            "mushroom_common", "mushroom_laetiporus"
        )) {
            assertNull("$walkableId must remain walkable", boxFor(walkableId))
        }
    }

    @Test
    fun proceduralFallbacksRenderAcrossAllSeasonsWithoutMissingGeometry() {
        for (id in megaKitModels.keys) {
            val decor = GardenDecor(id = "fb_$id", accessoryId = id, posX = 0.5, posY = 0.7, zone = "garden")
            for (season in FarmSeason.entries) {
                val b = Farm3DMeshBuilder(512)
                Farm3DPropModels.buildDecorProp(
                    b = b,
                    decor = decor,
                    season = season,
                    animTime = 0f,
                    isNight = false,
                    isSelected = false,
                    isMoveMode = false,
                    isSofaOccupiedByTwo = false,
                    isBathtubOccupied = false,
                    treeStage = 3,
                    treeHasFruit = false
                )
                assertTrue("$id fallback empty in $season (verts=${b.vertexCount})", b.vertexCount >= 30)
            }
            val bSel = Farm3DMeshBuilder(512)
            Farm3DPropModels.buildDecorProp(
                b = bSel,
                decor = decor,
                season = FarmSeason.AUTUMN,
                animTime = 0.4f,
                isNight = true,
                isSelected = true,
                isMoveMode = true,
                isSofaOccupiedByTwo = false,
                isBathtubOccupied = false,
                treeStage = 3,
                treeHasFruit = false
            )
            assertTrue("$id selected fallback empty", bSel.vertexCount >= 30)
        }
    }

    @Test
    fun allStaticCatalogModelsLoadIntoDefaultCpuCacheWithZeroEvictions() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cache = Farm3DGltfCache(
            maxMemoryBytes = 128 * 1024 * 1024,
            externalExecutor = Executors.newSingleThreadExecutor()
        )
        try {
            val sceneSpecs = Farm3DModelCatalog.staticSceneSpecs()
            for (spec in sceneSpecs) {
                val prepared = cache.getOrLoadSync(spec) {
                    Farm3DGltfParser.parseFromAssets(context.assets, spec)
                }
                assertNotNull("${spec.modelId} failed loading", prepared)
                val diag = cache.diagnosticFor(spec.modelId)!!
                assertEquals(GltfLoadStatus.LOADED, diag.status)
                assertFalse(diag.fallbackActive)
            }
            assertEquals(sceneSpecs.size, cache.cachedModelCount())
            assertEquals(0, cache.evictions)
            assertTrue(
                "Total CPU bytes ${cache.totalCachedBytes()} exceeded budget ${cache.maxMemoryBytes}",
                cache.totalCachedBytes() <= cache.maxMemoryBytes
            )
        } finally {
            cache.shutdown()
        }
    }

    @Test
    fun testerSeedMegaKitPositionsStayWithinWorldAndClearOfBuildings() {
        val seed = TesterGardenSeed.createDecor(1_700_000_000_000L)
        val seeded = seed.filter { it.accessoryId in megaKitModels.keys }
        assertEquals(megaKitModels.size, seeded.size)
        for (decor in seeded) {
            val wx = Farm3DWorld.normToWorldX(decor.posX)
            val wz = Farm3DWorld.normToWorldZ(decor.posY)
            assertTrue("${decor.accessoryId} wx=$wx out of bounds", wx in -14.5f..14.5f)
            assertTrue("${decor.accessoryId} wz=$wz out of bounds", wz in -13.5f..13.5f)
            assertFalse("${decor.accessoryId} inside house", Farm3DWorld.isInsideHouse(wx, wz))
            assertFalse("${decor.accessoryId} inside barn", Farm3DWorld.isInsideBarn(wx, wz))
            val box = Farm3DWorld.decorCollisionBox(decor)
            if (box != null) {
                assertTrue(abs(box.maxX - box.minX) > 0.4f)
            }
        }
    }
}
