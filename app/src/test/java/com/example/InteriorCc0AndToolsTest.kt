package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.FarmLifeCatalog
import com.example.data.model.GardenCatalog
import com.example.data.model.GardenDecor
import com.example.data.model.InteriorCc0PackCatalog
import com.example.data.model.ModelCustomizationCatalog
import com.example.ui.farm3d.Farm3DModelCatalog
import com.example.ui.farm3d.Farm3DWorld
import com.example.ui.farm3d.InteriorCc0ModelSpecs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class InteriorCc0AndToolsTest {

    @Test
    fun allOneHundredFortyTwoCc0RecordsHaveValidBundledGlbsAndUniqueCatalogPaths() {
        assertEquals(142, InteriorCc0PackCatalog.records.size)
        assertEquals(139, InteriorCc0PackCatalog.gameRecords.size)
        assertEquals(142, InteriorCc0ModelSpecs.specs.size)

        val issues = Farm3DModelCatalog.validate()
        assertTrue("Catalog validation issues: $issues", issues.isEmpty())

        val context = ApplicationProvider.getApplicationContext<Context>()
        val assets = context.assets
        for (rec in InteriorCc0PackCatalog.records) {
            assertTrue("Turkish label must be non-blank for ${rec.id}", rec.name.isNotBlank())
            val spec = Farm3DModelCatalog.specFor(rec.modelId)
            assertNotNull("Missing ExternalModelSpec for ${rec.modelId}", spec)
            assets.open(spec!!.assetPath).use { stream ->
                assertTrue("GLB must be non-empty for ${rec.id}", stream.available() > 0)
            }
        }
    }

    @Test
    fun allTwentyOneVisualReplacementsAndSevenHeldToolGlbsResolveCleanly() {
        assertEquals(21, InteriorCc0ModelSpecs.visualReplacementMap.size)
        assertEquals(7, InteriorCc0ModelSpecs.heldToolModelMap.size)
        assertEquals(setOf("retro_fridge", "bathroom_sink", "bathtub"), InteriorCc0ModelSpecs.proceduralDefaultIds)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val assets = context.assets

        for (proceduralId in InteriorCc0ModelSpecs.proceduralDefaultIds) {
            assertFalse(
                "Procedural default $proceduralId must not be in visualReplacementMap",
                proceduralId in InteriorCc0ModelSpecs.visualReplacementMap
            )
            assertEquals(
                "Procedural default $proceduralId must resolve to null GLB spec so old procedural model renders",
                null,
                Farm3DModelCatalog.decorSpecForState(proceduralId)
            )
        }

        // Modern GLB alternatives remain available in the catalog
        assertNotNull(Farm3DModelCatalog.decorSpecForState("kitchen_fridge"))
        assertNotNull(Farm3DModelCatalog.decorSpecForState("bathroom_bathtub"))
        assertEquals("Modern Buzdolabı", ModelCustomizationCatalog.capabilityForDecor("kitchen_fridge").label)
        assertEquals("Modern Küvet", ModelCustomizationCatalog.capabilityForDecor("bathroom_bathtub").label)

        for ((accessoryId, targetModelId) in InteriorCc0ModelSpecs.visualReplacementMap) {
            val resolved = Farm3DModelCatalog.decorSpecForState(accessoryId)
            assertNotNull("Visual replacement for $accessoryId -> $targetModelId must resolve", resolved)
            assertEquals("Wrong resolved modelId for $accessoryId", targetModelId, resolved!!.modelId)
            assets.open(resolved.assetPath).use { stream ->
                assertTrue("Replacement GLB must be non-empty for $accessoryId", stream.available() > 0)
            }
        }

        for ((toolId, toolSpec) in InteriorCc0ModelSpecs.heldToolModelMap) {
            val modelSpec = Farm3DModelCatalog.specFor(toolSpec.modelId)
            assertNotNull("Held tool $toolId -> ${toolSpec.modelId} must be in Farm3DModelCatalog", modelSpec)
            assertTrue("Held tool scale must be positive for $toolId", toolSpec.scale > 0f)
            assets.open(modelSpec!!.assetPath).use { stream ->
                assertTrue("Held tool GLB must be non-empty for $toolId", stream.available() > 0)
            }
        }
    }

    @Test
    fun allNewGamePropsAreUniqueInCatalogsWithZonesCollisionsAndLabels() {
        val placeableIds = FarmLifeCatalog.placeableProps.map { it.id }
        assertEquals("Duplicate IDs in FarmLifeCatalog.placeableProps", placeableIds.size, placeableIds.toSet().size)

        val accessoryIds = GardenCatalog.accessories.map { it.id }
        assertEquals("Duplicate IDs in GardenCatalog.accessories", accessoryIds.size, accessoryIds.toSet().size)

        val placeableSet = placeableIds.toSet()
        val accessorySet = accessoryIds.toSet()
        val openingStyleIds = com.example.data.model.OpeningStyleCatalog.allIds
        assertEquals(21, openingStyleIds.size)
        for (rec in InteriorCc0PackCatalog.gameRecords) {
            if (rec.id in openingStyleIds) {
                assertFalse("Opening style must not remain static decor: ${rec.id}", rec.id in placeableSet)
                assertFalse("Opening style must not remain static decor: ${rec.id}", rec.id in accessorySet)
            } else {
                assertTrue("Missing from FarmLifeCatalog: ${rec.id}", rec.id in placeableSet)
                assertTrue("Missing from GardenCatalog: ${rec.id}", rec.id in accessorySet)
            }

            val cap = ModelCustomizationCatalog.capabilityForDecor(rec.id)
            assertFalse("Must not fall back to generic Dekor label for ${rec.id}", cap.label == "Dekor")
            assertEquals(rec.name, cap.label)

            val zones = Farm3DWorld.allowedZonesForProp(rec.id)
            assertTrue("Allowed zones must be non-empty for ${rec.id}", zones.isNotEmpty())
            assertTrue("House props must stay indoors: ${rec.id}", zones == setOf("house"))

            val decor = GardenDecor(id = "t_${rec.id}", accessoryId = rec.id, posX = 0.5, posY = 0.5, zone = "house")
            val box = Farm3DWorld.decorCollisionBox(decor)
            if (rec.walkable) {
                assertTrue("Walkable prop ${rec.id} must have null collision", box == null)
            } else {
                assertNotNull("Solid prop ${rec.id} must have collision box", box)
            }
        }
    }

    @Test
    fun defaultCpuCacheBudgetStaysMobileSafeWithin48MiB() {
        assertEquals(
            "Default runtime CPU glTF cache must stay capped at 48 MiB to prevent OOM on mobile heaps",
            48 * 1024 * 1024,
            com.example.ui.farm3d.Farm3DGltfCache.DEFAULT_MAX_MEMORY_BYTES
        )
    }
}
