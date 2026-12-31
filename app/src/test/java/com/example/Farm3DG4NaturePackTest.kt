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
 * G4 Nature Pack regression suite (Quaternius Ultimate Stylized Nature, CC0).
 * Verifies the bundled GLBs, catalog wiring, decoration catalogs, customization capabilities,
 * collision boxes, procedural fallbacks, and whole-pack cache behavior.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Farm3DG4NaturePackTest {

    private val natureModels: Map<String, NatureExpectation> = linkedMapOf(
        "maple_tree" to NatureExpectation(ModelCategory.TREE, ModelPivotMode.ORIGIN, 3.8f, 3848, 2, 1),
        "birch_tree" to NatureExpectation(ModelCategory.TREE, ModelPivotMode.ORIGIN, 3.8f, 4596, 2, 1),
        "dead_tree" to NatureExpectation(ModelCategory.TREE, ModelPivotMode.ORIGIN, 2.3f, 1360, 1, 0),
        "flowering_bush" to NatureExpectation(ModelCategory.FOLIAGE, ModelPivotMode.BOTTOM_CENTER, 0.95f, 478, 2, 2),
        "leafy_bush" to NatureExpectation(ModelCategory.FOLIAGE, ModelPivotMode.BOTTOM_CENTER, 1.05f, 276, 1, 1),
        "wildflower_clump" to NatureExpectation(ModelCategory.FOLIAGE, ModelPivotMode.ORIGIN, 0.55f, 620, 1, 1),
        "grass_tuft" to NatureExpectation(ModelCategory.FOLIAGE, ModelPivotMode.ORIGIN, 0.45f, 108, 1, 0)
    )

    private data class NatureExpectation(
        val category: ModelCategory,
        val pivotMode: ModelPivotMode,
        val targetHeight: Float,
        val triangles: Int,
        val textureCount: Int,
        val maskMaterialCount: Int
    )

    @Test
    fun catalogRegistersAllNatureModelsValidAndBundledAssetsExist() {
        assertTrue(
            "Production catalog must validate cleanly: ${Farm3DModelCatalog.validate()}",
            Farm3DModelCatalog.validate().isEmpty()
        )
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bundled = context.assets.list("avlu_models").orEmpty().map { "avlu_models/$it" }.toSet()
        val missing = Farm3DGltfManifest.findMissingAssets(bundled)
        assertTrue("Missing bundled model assets: ${missing.map { it.assetPath }}", missing.isEmpty())
        assertTrue("G4 nature pack must stay registered", natureModels.keys.all { Farm3DModelCatalog.hasExternalModel(it) })
    }

    @Test
    fun allCatalogModelsParseAuditCleanAndFitCategoryBudgets() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        for (spec in Farm3DModelCatalog.allSpecs()) {
            val asset = Farm3DGltfParser.parseFromAssets(context.assets, spec)
            assertEquals(spec.modelId, asset.modelId)
            assertTrue("${spec.modelId} must contain geometry", asset.totalTriangles > 0)

            val report = Farm3DGltfManifest.inspectPreparedAsset(asset, spec)
            assertTrue("${spec.modelId} must audit cleanly: ${report.issues}", report.isClean)

            val targetH = spec.targetHeightMeters
            if (targetH != null) {
                assertEquals("${spec.modelId} normalized height", targetH, asset.normalizedBounds.height, 0.02f)
            }
            val limits = Farm3DGltfManifest.budgetForCategory(spec.category)
            assertTrue("${spec.modelId} triangle budget", asset.totalTriangles <= limits.maxTriangles)
            assertTrue("${spec.modelId} CPU budget", asset.cpuMemoryBytes <= limits.maxCpuBytes)
            for (tex in asset.textures) {
                assertTrue("${spec.modelId} texture within ${limits.maxTexturePx}px", tex.width <= limits.maxTexturePx && tex.height <= limits.maxTexturePx)
                assertEquals("${spec.modelId} RGBA byte size", tex.width * tex.height * 4, tex.rgbaBytes.size)
            }
            if (spec.pivotMode == ModelPivotMode.BOTTOM_CENTER) {
                assertEquals("${spec.modelId} grounded pivot", 0f, asset.normalizedBounds.minY, 0.02f)
            }
            for (prim in asset.primitives) {
                assertEquals(prim.vertexCount * PreparedGltfPrimitive.FLOATS_PER_VERTEX, prim.vertices15.size)
                assertEquals(prim.vertexCount * 3, prim.pickPoints.size)
            }
        }
    }

    @Test
    fun natureModelsHaveExpectedGeometryMaterialsBoundsAndNoNormalMaps() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        for ((id, expect) in natureModels) {
            val spec = Farm3DModelCatalog.specFor(id)
            assertNotNull("$id must be registered", spec)
            spec!!
            assertEquals("$id category", expect.category, spec.category)
            assertEquals("$id pivot", expect.pivotMode, spec.pivotMode)
            assertEquals("$id target height", expect.targetHeight, spec.targetHeightMeters!!, 1e-4f)
            assertFalse("$id natural texture must not be recolored", spec.allowMaterialTint)
            assertTrue("$id fallback must remain enabled", spec.allowProceduralFallback)

            // GLB binary should stay lean and must not embed unused normal maps.
            val raw = context.assets.open(spec.assetPath).use { it.readBytes() }
            val rawText = String(raw, Charsets.ISO_8859_1)
            assertFalse("$id GLB still references normalTexture", rawText.contains("normalTexture"))
            assertTrue("$id GLB grew unexpectedly (${raw.size} bytes)", raw.size < 300_000)

            val asset = Farm3DGltfParser.parseFromAssets(context.assets, spec)
            assertEquals("$id triangles", expect.triangles, asset.totalTriangles)
            assertEquals("$id baseColor texture count", expect.textureCount, asset.textures.size)

            val maskMats = asset.primitives.map { it.material }.filter { it.alphaMode == GltfAlphaMode.MASK }
            assertEquals("$id alpha-tested material count", expect.maskMaterialCount, maskMats.size)
            for (prim in asset.primitives) {
                if (prim.material.textureIndex < 0) continue
                val tex = asset.textures[prim.material.textureIndex]
                // Texture must carry real color detail (guards against blank resizes).
                var minLum = 255
                var maxLum = 0
                var i = 0
                while (i < tex.rgbaBytes.size) {
                    val r = tex.rgbaBytes[i].toInt() and 0xFF
                    val g = tex.rgbaBytes[i + 1].toInt() and 0xFF
                    val b = tex.rgbaBytes[i + 2].toInt() and 0xFF
                    val lum = (r * 30 + g * 59 + b * 11) / 100
                    if (lum < minLum) minLum = lum
                    if (lum > maxLum) maxLum = lum
                    i += 16
                }
                assertTrue("$id texture '${prim.material.name}' looks blank", maxLum - minLum > 12)

                if (prim.material.alphaMode == GltfAlphaMode.MASK) {
                    var transparent = 0
                    var opaque = 0
                    var a = 3
                    while (a < tex.rgbaBytes.size) {
                        if ((tex.rgbaBytes[a].toInt() and 0xFF) < 128) transparent++ else opaque++
                        a += 4
                    }
                    assertTrue("$id cutout texture must have transparent pixels", transparent > 0)
                    assertTrue("$id cutout texture must have opaque pixels", opaque > 0)
                }
            }

            // Reference dimensions exposed to customization must match the normalized asset bounds.
            val cap = ModelCustomizationCatalog.capabilityForDecor(id)
            assertEquals("$id capability height", expect.targetHeight, cap.refHeight, 0.02f)
            assertEquals("$id capability width", asset.normalizedBounds.width, cap.refWidth, 0.03f)
            assertEquals("$id capability depth", asset.normalizedBounds.depth, cap.refDepth, 0.03f)
            assertEquals("$id capability footprint width", spec.footprintWidth, cap.refWidth, 0.03f)
            assertEquals("$id capability footprint depth", spec.footprintDepth, cap.refDepth, 0.03f)
            assertEquals("$id capability centerYOffset", cap.refHeight * 0.5f, cap.centerYOffset, 0.02f)
            assertEquals("$id uniform-only scaling", setOf(CustomizeAxis.UNIFORM_ONLY), cap.allowedAxes)
            assertTrue("$id must not fall back to generic 'Dekor' label", cap.label != "Dekor" && cap.label != "Ağaç")
        }
    }

    @Test
    fun natureDecorIdsAreWiredIntoGardenLifeCustomizationAndTesterSeed() {
        val seed = TesterGardenSeed.createDecor(1_700_000_000_000L)
        for (id in natureModels.keys) {
            val accessory = GardenCatalog.accessories.filter { it.id == id }
            assertEquals("$id must appear exactly once in GardenCatalog.accessories", 1, accessory.size)
            assertTrue("$id accessory needs a name and emoji", accessory[0].name.isNotBlank() && accessory[0].emoji.isNotBlank())
            assertEquals("G4 accessories should not slice 2D sheets", -1, accessory[0].spriteCol)
            assertEquals(-1, accessory[0].spriteRow)

            val props = FarmLifeCatalog.placeableProps.filter { it.id == id }
            assertEquals("$id must appear exactly once in FarmLifeCatalog.placeableProps", 1, props.size)
            val prop = props[0]
            assertEquals("$id lives in garden", "garden", prop.category)
            assertFalse("$id is decor, never a plantable/growing tree", prop.isTree)
            assertNull("$id must not define fruit", prop.fruitId)
            assertTrue("$id must have a description", prop.description.isNotBlank())

            val seeded = seed.filter { it.accessoryId == id }
            assertEquals("$id must be seeded once for tester mode", 1, seeded.size)
            assertEquals("garden", seeded[0].zone)

            assertEquals("$id only placeable in garden", setOf("garden"), Farm3DWorld.allowedZonesForProp(id))

            val dims = ModelCustomizationCatalog.resolvedDecorDimensions(seeded[0])
            val cap = ModelCustomizationCatalog.capabilityForDecor(id)
            assertEquals(cap.refWidth, dims.width, 0.01f)
            assertEquals(cap.refHeight, dims.height, 0.01f)
            assertEquals(cap.refDepth, dims.depth, 0.01f)
        }
    }

    @Test
    fun collisionBoxesProtectTreeTrunksAndBushesWhileGroundCoverStaysWalkable() {
        fun boxFor(id: String, rotationDeg: Double = 0.0) = Farm3DWorld.decorCollisionBox(
            GardenDecor(id = "c_$id", accessoryId = id, posX = 0.5, posY = 0.7, zone = "garden", rotationDeg = rotationDeg)
        )

        val maple = boxFor("maple_tree")!!
        val birch = boxFor("birch_tree")!!
        val dead = boxFor("dead_tree")!!
        val flowering = boxFor("flowering_bush")!!
        val leafy = boxFor("leafy_bush")!!

        fun halfW(b: com.example.ui.farm3d.Farm3DWorld.WallBox) = (b.maxX - b.minX) * 0.5f
        fun halfD(b: com.example.ui.farm3d.Farm3DWorld.WallBox) = (b.maxZ - b.minZ) * 0.5f

        // Trunk-width collision (not full canopy) centered on the authored tree pivot.
        assertEquals(0.34f, halfW(maple), 0.01f)
        assertEquals(0.34f, halfD(maple), 0.01f)
        assertEquals(0.34f, halfW(birch), 0.01f)
        assertEquals(0.34f, halfD(birch), 0.01f)
        assertEquals(0.30f, halfW(dead), 0.01f)
        assertEquals(0.30f, halfD(dead), 0.01f)
        assertEquals(0.64f, halfW(flowering), 0.01f)
        assertEquals(0.64f, halfD(flowering), 0.01f)
        assertEquals(0.80f, halfW(leafy), 0.01f)
        assertEquals(0.34f, halfD(leafy), 0.01f)

        // Bushes are symmetric in XZ; rotating by 90 degrees swaps the leafy hedge extents.
        val leafyRot = boxFor("leafy_bush", 90.0)!!
        assertEquals(0.34f, halfW(leafyRot), 0.01f)
        assertEquals(0.80f, halfD(leafyRot), 0.01f)

        // Flowers and grass are walkable ground cover.
        assertNull("wildflower_clump must be walkable", boxFor("wildflower_clump"))
        assertNull("grass_tuft must be walkable", boxFor("grass_tuft"))

        // Sanity: every box is finite and centered on the decoration position.
        val wx = Farm3DWorld.normToWorldX(0.5)
        val wz = Farm3DWorld.normToWorldZ(0.7)
        for (box in listOf(maple, birch, dead, flowering, leafy)) {
            assertEquals(wx, (box.minX + box.maxX) * 0.5f, 0.01f)
            assertEquals(wz, (box.minZ + box.maxZ) * 0.5f, 0.01f)
            assertTrue(box.maxX > box.minX && box.maxZ > box.minZ)
        }
    }

    @Test
    fun proceduralFallbacksBuildGeometryForEveryNatureDecorInAllSeasons() {
        for (id in natureModels.keys) {
            val decor = GardenDecor(
                id = "fallback_$id",
                accessoryId = id,
                posX = 0.5,
                posY = 0.7,
                zone = "garden"
            )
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
                assertTrue("$id fallback produced no geometry in $season", b.vertexCount >= 30)
            }
            // Selected fallback path must not crash with the selection ring enabled either.
            val bSel = Farm3DMeshBuilder(512)
            Farm3DPropModels.buildDecorProp(
                b = bSel,
                decor = decor,
                season = FarmSeason.SPRING,
                animTime = 0.5f,
                isNight = true,
                isSelected = true,
                isMoveMode = true,
                isSofaOccupiedByTwo = false,
                isBathtubOccupied = false,
                treeStage = 3,
                treeHasFruit = false
            )
            assertTrue("$id selected fallback produced no geometry", bSel.vertexCount >= 30)
        }
    }

    @Test
    fun wholeCatalogPreloadsThroughCacheWithinCpuBudgetAndLoadsWithoutFallback() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cache = Farm3DGltfCache(
            maxMemoryBytes = 128 * 1024 * 1024,
            externalExecutor = Executors.newSingleThreadExecutor()
        )
        try {
            var totalNatureBytes = 0
            val sceneSpecs = Farm3DModelCatalog.staticSceneSpecs()
            for (spec in sceneSpecs) {
                val prepared = cache.getOrLoadSync(spec) {
                    Farm3DGltfParser.parseFromAssets(context.assets, spec)
                }
                assertNotNull("${spec.modelId} must load from bundled assets", prepared)
                val diag = cache.diagnosticFor(spec.modelId)
                assertNotNull("${spec.modelId} should record diagnostics", diag)
                assertEquals("${spec.modelId} should load, not fall back", GltfLoadStatus.LOADED, diag!!.status)
                assertFalse("${spec.modelId} fallback must stay inactive", diag.fallbackActive)
                assertEquals("${spec.modelId} triangle count", prepared!!.totalTriangles, diag.triangleCount)
                if (spec.modelId in natureModels.keys) totalNatureBytes += prepared.cpuMemoryBytes
            }
            assertEquals(sceneSpecs.size, cache.cachedModelCount())
            assertTrue(cache.totalCachedBytes() <= cache.maxMemoryBytes)
            assertTrue(
                "G4 nature pack CPU footprint too large: ${totalNatureBytes / 1024} KiB",
                totalNatureBytes <= 8 * 1024 * 1024
            )
            assertTrue(cache.cacheMisses == sceneSpecs.size)
            assertTrue(cache.cacheHits == 0)
        } finally {
            cache.shutdown()
        }
    }

    @Test
    fun testerSeedNaturePositionsStayInsideBoundsAndClearOfTheHouse() {
        val seed = TesterGardenSeed.createDecor(1_700_000_000_000L)
        val natureDecor = seed.filter { it.accessoryId in natureModels.keys }
        assertEquals(natureModels.size, natureDecor.size)
        for (decor in natureDecor) {
            val wx = Farm3DWorld.normToWorldX(decor.posX)
            val wz = Farm3DWorld.normToWorldZ(decor.posY)
            assertTrue("${decor.accessoryId} X outside world: $wx", wx in -14.5f..14.5f)
            assertTrue("${decor.accessoryId} Z outside world: $wz", wz in -13.5f..13.5f)
            val box = Farm3DWorld.decorCollisionBox(decor)
            if (box != null) {
                assertFalse("${decor.accessoryId} seed overlaps house interior", Farm3DWorld.isInsideHouse(wx, wz))
                assertTrue(abs(box.maxX - box.minX) > 0.4f)
            }
        }
    }
}
