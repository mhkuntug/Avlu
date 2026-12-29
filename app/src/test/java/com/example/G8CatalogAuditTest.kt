package com.example

import com.example.data.model.GardenCatalog
import com.example.data.model.ModelCustomizationCatalog
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * G8 catalog integrity test ensuring every placeable GardenCatalog accessory has
 * an explicit customization capability (no generic "Dekor"/"Ağaç" fallback) and valid dimensions.
 */
class G8CatalogAuditTest {

    @Test
    fun allGardenAccessoriesHaveExplicitNonGenericCapabilities() {
        assertTrue("GardenCatalog should contain accessories", GardenCatalog.accessories.isNotEmpty())
        val missing = mutableListOf<String>()
        for (item in GardenCatalog.accessories) {
            val cap = ModelCustomizationCatalog.capabilityForDecor(item.id)
            if (cap.label == "Dekor" || cap.label == "Ağaç") {
                missing.add(item.id)
            }
            assertTrue("refWidth must be > 0 for ${item.id}", cap.refWidth > 0f)
            assertTrue("refHeight must be > 0 for ${item.id}", cap.refHeight > 0f)
            assertTrue("refDepth must be > 0 for ${item.id}", cap.refDepth > 0f)
            assertFalse("Accessory label must not be blank for ${item.id}", item.name.isBlank())
        }
        assertTrue(
            "All GardenCatalog accessories need explicit ModelCustomizationCatalog capabilities; missing: $missing",
            missing.isEmpty()
        )
    }

    @Test
    fun studyDeskAndSleepMatHaveAccurateFurnitureCapabilities() {
        val desk = ModelCustomizationCatalog.capabilityForDecor("study_desk")
        assertFalse(desk.isPlanar)
        assertTrue(desk.refWidth > 1.2f && desk.refHeight > 1.0f)
        assertTrue(ModelCustomizationCatalog.legHeightFraction("study_desk") > 0.4f)

        val mat = ModelCustomizationCatalog.capabilityForDecor("sleep_mat")
        assertTrue("sleep_mat should be planar floor item", mat.isPlanar)
        assertTrue(mat.refHeight < 0.35f && mat.refDepth > 1.6f)
    }

    @Test
    fun natureAndPetUtilityPropsHaveExplicitTurkishLabels() {
        val ids = listOf(
            "blossom_bush", "sprinkler", "corner_feed_bowl", "corner_water_bowl",
            "tree_cherry", "tree_lemon", "tree_peach"
        )
        for (id in ids) {
            val cap = ModelCustomizationCatalog.capabilityForDecor(id)
            assertFalse("$id should not use generic fallback label", cap.label == "Dekor" || cap.label == "Ağaç")
            assertTrue("$id dimensions must be positive", cap.refWidth > 0f && cap.refHeight > 0f && cap.refDepth > 0f)
        }
    }
}
