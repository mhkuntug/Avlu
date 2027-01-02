package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.CustomizeAxis
import com.example.data.model.FarmLifeCatalog
import com.example.data.model.FarmSeason
import com.example.data.model.GardenCatalog
import com.example.data.model.GardenDecor
import com.example.data.model.ModelCustomizationCatalog
import com.example.data.model.PendingPackCatalog
import com.example.data.model.SeatingFurnitureCatalog
import com.example.ui.farm3d.Farm3DGltfManifest
import com.example.ui.farm3d.Farm3DGltfParser
import com.example.ui.farm3d.Farm3DMeshBuilder
import com.example.ui.farm3d.Farm3DModelCatalog
import com.example.ui.farm3d.Farm3DPropModels
import com.example.ui.farm3d.Farm3DWorld
import com.example.ui.farm3d.ModelPivotMode
import com.example.ui.farm3d.PendingPackModelSpecs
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

/**
 * Pending-license prepared pack regression suite (cooking_assets, furniture,
 * outdoor_decorations, survival_pack, survival_kit — 280 models).
 *
 * The packs ship inside the APK while their licenses stay unconfirmed
 * (`license="unverified"` / `pendingLicenses` in model_sources/prepared_packs_2026_12/manifest.json).
 * These tests lock the integration contract: every model is registered, audited within budget,
 * surfaced in the decor catalogs with explicit capabilities, and keeps the pending-license
 * metadata intact. The furniture `coffee_table` stays spec-only under the `fur_coffee_table`
 * alias because the gameplay prop id `coffee_table` is already procedural.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Farm3DNewPacksTest {

    private val expectedPacks = setOf(
        "cooking_assets", "furniture", "outdoor_decorations", "survival_pack", "survival_kit"
    )

    @Test
    fun allPendingPackAssetsAreBundledAndEveryRecordKeepsPendingLicenseProvenance() {
        assertEquals("Prepared packs must contain exactly 280 records", 280, PendingPackCatalog.records.size)
        assertEquals("279 records are full gameplay props", 279, PendingPackCatalog.gameRecords.size)
        val packs = PendingPackCatalog.records.map { it.pack }.toSet()
        assertEquals("Unknown pending pack in catalog: ${packs - expectedPacks}", expectedPacks, packs)
        assertTrue(
            "Spec-only coffee_table alias must stay out of gameplay catalogs",
            PendingPackCatalog.byId["coffee_table"]?.inGameCatalog == false
        )

        val context = ApplicationProvider.getApplicationContext<Context>()
        val bundled = context.assets.list("avlu_models").orEmpty().toSet()
        val missing = PendingPackCatalog.records.map { it.id }.filter { "$it.glb" !in bundled }
        assertTrue("Missing bundled pending GLB assets: $missing", missing.isEmpty())

        for (rec in PendingPackCatalog.records) {
            assertTrue(
                "Pending model spec missing from catalog: ${rec.modelId}",
                Farm3DModelCatalog.hasExternalModel(rec.modelId)
            )
        }
        assertTrue("Catalog validation issues: ${Farm3DModelCatalog.validate()}", Farm3DModelCatalog.validate().isEmpty())
    }

    @Test
    fun pendingSpecsFollowPendingPackPolicyAndStayWithinCategoryBudgets() {
        val pendingIds = PendingPackCatalog.records.map { it.modelId }.toSet()
        val staticIds = Farm3DModelCatalog.staticSceneSpecs().map { it.modelId }.toSet()
        assertEquals(
            "Every pending model must be a static scene spec",
            pendingIds,
            staticIds.filter { it in pendingIds }.toSet()
        )

        val context = ApplicationProvider.getApplicationContext<Context>()
        for (spec in PendingPackModelSpecs.specs) {
            assertEquals("${spec.modelId} pivot policy", ModelPivotMode.BOTTOM_CENTER, spec.pivotMode)
            assertNull("${spec.modelId} must keep prepared meter scale", spec.targetHeightMeters)
            assertFalse("${spec.modelId} must not allow material tinting", spec.allowMaterialTint)
            assertTrue("${spec.modelId} must allow procedural fallback", spec.allowProceduralFallback)
            assertTrue("${spec.modelId} footprint width must be positive", spec.footprintWidth > 0f)
            assertTrue("${spec.modelId} footprint depth must be positive", spec.footprintDepth > 0f)

            val asset = Farm3DGltfParser.parseFromAssets(context.assets, spec)
            assertEquals(spec.modelId, asset.modelId)
            assertTrue("${spec.modelId} must contain geometry", asset.totalTriangles > 0)
            val limits = Farm3DGltfManifest.budgetForCategory(spec.category)
            val report = Farm3DGltfManifest.inspectPreparedAsset(asset, spec)
            assertFalse("${spec.modelId} audit errors: ${report.issues}", report.hasErrors)
            assertTrue("${spec.modelId} triangle budget", asset.totalTriangles <= limits.maxTriangles)
            assertTrue("${spec.modelId} CPU budget", asset.cpuMemoryBytes <= limits.maxCpuBytes)
            for (tex in asset.textures) {
                assertTrue(
                    "${spec.modelId} texture within ${limits.maxTexturePx}px",
                    tex.width <= limits.maxTexturePx && tex.height <= limits.maxTexturePx
                )
            }
            assertEquals("${spec.modelId} grounded pivot", 0f, asset.normalizedBounds.minY, 0.02f)
        }
    }

    @Test
    fun gameplayCatalogsIncludeEveryPendingPropExactlyOnceWithoutSheetCollisions() {
        val accessoryIds = GardenCatalog.accessories.map { it.id }
        val propIds = FarmLifeCatalog.placeableProps.map { it.id }
        for (rec in PendingPackCatalog.gameRecords) {
            assertEquals(
                "${rec.id} must appear exactly once in GardenCatalog.accessories",
                1,
                accessoryIds.count { it == rec.id }
            )
            assertEquals(
                "${rec.id} must appear exactly once in FarmLifeCatalog.placeableProps",
                1,
                propIds.count { it == rec.id }
            )
        }
        // Pending icons must never hit the unguarded "nature"/"furniture" sheet slices.
        for (prop in FarmLifeCatalog.placeableProps.filter { PendingPackCatalog.isPendingProp(it.id) }) {
            assertEquals("${prop.id} must use custom sheet", "custom", prop.sheet)
            assertTrue("${prop.id} col must stay negative", prop.col < 0)
            assertTrue("${prop.id} row must stay negative", prop.row < 0)
        }
        for (acc in GardenCatalog.accessories.filter { PendingPackCatalog.isPendingProp(it.id) }) {
            assertTrue("${acc.id} spriteCol must stay negative", acc.spriteCol < 0)
            assertTrue("${acc.id} spriteRow must stay negative", acc.spriteRow < 0)
        }
        // The pre-existing procedural coffee_table prop stays untouched and unique.
        assertEquals(1, propIds.count { it == "coffee_table" })
        assertFalse("fur_coffee_table alias must stay out of gameplay catalogs", "fur_coffee_table" in propIds)
    }

    @Test
    fun decorMenusRoutePendingPropsIntoTheirPlannedCategories() {
        for (rec in PendingPackCatalog.gameRecords) {
            assertEquals(
                "${rec.id} decor category",
                rec.gameCategory,
                FarmLifeCatalog.decorCategoryForProp(rec.id)
            )
            assertEquals(
                "${rec.id} decor sub-category",
                rec.gameSubCategory,
                FarmLifeCatalog.decorSubCategoryForProp(rec.id)
            )
        }
    }

    @Test
    fun pendingCapabilitiesAreExplicitTurkishLabelsWithValidDimensions() {
        for (rec in PendingPackCatalog.gameRecords) {
            val cap = ModelCustomizationCatalog.capabilityForDecor(rec.id)
            assertFalse("${rec.id} must not use the generic 'Dekor' label", cap.label == "Dekor")
            assertFalse("${rec.id} must not use the generic 'Ağaç' label", cap.label == "Ağaç")
            assertEquals("${rec.id} capability label", rec.name, cap.label)
            assertTrue("${rec.id} refWidth must be > 0", cap.refWidth > 0f)
            assertTrue("${rec.id} refHeight must be > 0", cap.refHeight > 0f)
            assertTrue("${rec.id} refDepth must be > 0", cap.refDepth > 0f)
            assertTrue("${rec.id} centerYOffset must be > 0", cap.centerYOffset > 0f)
            assertTrue("${rec.id} must expose material regions", cap.materialRegions.isNotEmpty())
            // Yeni Paket Faz 3 — oturma/yatma/masa aileleri gerçek eksenlere açıldı;
            // aile dışı kayıtlar UNIFORM_ONLY'yi korur.
            val expectedAxes = SeatingFurnitureCatalog.axesFor(rec.id) ?: setOf(CustomizeAxis.UNIFORM_ONLY)
            assertEquals("${rec.id} axes", expectedAxes, cap.allowedAxes)
        }
    }

    @Test
    fun pendingHousePropsStayIndoorsAndEverythingElseOutdoors() {
        for (rec in PendingPackCatalog.gameRecords) {
            val expected = if (rec.gameCategory == "house") setOf("house") else setOf("garden")
            assertEquals(
                "${rec.id} allowed zones",
                expected,
                Farm3DWorld.allowedZonesForProp(rec.id)
            )
        }
    }

    @Test
    fun pendingCollisionBoxesRespectPreparedWalkability() {
        for (rec in PendingPackCatalog.gameRecords) {
            val decor = GardenDecor(
                id = "collision_${rec.id}",
                accessoryId = rec.id,
                posX = 0.5,
                posY = 0.5,
                zone = if (rec.gameCategory == "house") "house" else "garden"
            )
            val box = Farm3DWorld.decorCollisionBox(decor)
            if (rec.walkable) {
                assertNull("${rec.id} walkable pending prop must not block movement", box)
            } else {
                assertNotNull("${rec.id} solid pending prop needs a collision box", box)
                val box2 = box!!
                assertTrue("${rec.id} collision width must be positive", box2.maxX > box2.minX)
                assertTrue("${rec.id} collision depth must be positive", box2.maxZ > box2.minZ)
            }
        }
    }

    @Test
    fun proceduralFallbacksBuildGeometryForEveryPendingProp() {
        for (rec in PendingPackCatalog.gameRecords) {
            val decor = GardenDecor(
                id = "fallback_${rec.id}",
                accessoryId = rec.id,
                posX = 0.5,
                posY = 0.7,
                zone = if (rec.gameCategory == "house") "house" else "garden"
            )
            val b = Farm3DMeshBuilder(512)
            Farm3DPropModels.buildDecorProp(
                b = b,
                decor = decor,
                season = FarmSeason.SPRING,
                animTime = 0f,
                isNight = false,
                isSelected = false,
                isMoveMode = false,
                isSofaOccupiedByTwo = false,
                isBathtubOccupied = false,
                treeStage = 3,
                treeHasFruit = false
            )
            assertTrue("${rec.id} fallback produced no geometry", b.vertexCount >= 30)
        }
    }
}