package com.example

import com.example.data.model.MaterialFamily
import com.example.data.model.MaterialFinishCatalog
import com.example.data.model.MaterialRegion
import com.example.data.model.ModelCustomSpec
import com.example.data.model.ModelCustomizationCatalog
import com.example.data.model.WindowSpec
import com.example.data.model.WindowStackMode
import com.example.data.model.WindowSwingDirection
import com.example.data.model.WindowType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MaterialFinishCatalogTest {

    @Test
    fun allFinishesHaveUniqueCompactSafeIdsAndLabels() {
        val ids = mutableSetOf<String>()
        assertTrue(MaterialFinishCatalog.allFinishes.size >= 50)
        for (finish in MaterialFinishCatalog.allFinishes) {
            assertTrue("Duplicate ID: ${finish.id}", ids.add(finish.id))
            assertTrue("ID too long: ${finish.id}", finish.id.length <= 12)
            assertTrue(
                "Unsafe token chars in ${finish.id}",
                finish.id.all { it.isLetterOrDigit() || it == '_' || it == '-' }
            )
            assertTrue("Blank label for ${finish.id}", finish.label.isNotBlank())
            assertTrue("Invalid gloss for ${finish.id}", finish.gloss in 0f..1f)
            assertTrue("Invalid alpha for ${finish.id}", finish.alpha in 0.05f..1f)
        }
    }

    @Test
    fun everyFamilyContainsMultipleFinishes() {
        for (family in MaterialFamily.entries) {
            val items = MaterialFinishCatalog.finishesInFamily(family)
            assertTrue("Family ${family.id} should have at least 5 swatches", items.size >= 5)
        }
    }

    @Test
    fun crossFamilySwitchingRulesRespectMaterialPhysics() {
        // Structural regions allow Wood / Metal / Plastic switching
        val structural = listOf(MaterialFamily.WOOD, MaterialFamily.METAL, MaterialFamily.PLASTIC)
        assertEquals(structural, MaterialFinishCatalog.allowedFamiliesFor("cozy_sofa", MaterialRegion.WOOD))
        assertEquals(structural, MaterialFinishCatalog.allowedFamiliesFor("opening_door", MaterialRegion.FRAME))
        assertEquals(structural, MaterialFinishCatalog.allowedFamiliesFor("opening_window", MaterialRegion.FRAME))
        assertEquals(structural, MaterialFinishCatalog.allowedFamiliesFor("opening_window", MaterialRegion.METAL))
        assertEquals(structural, MaterialFinishCatalog.allowedFamiliesFor("light_switch", MaterialRegion.PLASTIC))

        assertTrue(MaterialFinishCatalog.isAllowedFinish("cozy_sofa", MaterialRegion.WOOD, "m_brass"))
        assertTrue(MaterialFinishCatalog.isAllowedFinish("cozy_sofa", MaterialRegion.WOOD, "p_sage"))
        assertFalse(MaterialFinishCatalog.isAllowedFinish("cozy_sofa", MaterialRegion.WOOD, "f_linen"))

        // Physically sensitive surfaces remain within their natural family
        assertEquals(listOf(MaterialFamily.FABRIC), MaterialFinishCatalog.allowedFamiliesFor("cozy_sofa", MaterialRegion.FABRIC))
        assertEquals(listOf(MaterialFamily.GLASS), MaterialFinishCatalog.allowedFamiliesFor("opening_window", MaterialRegion.GLASS))
        assertEquals(listOf(MaterialFamily.STONE), MaterialFinishCatalog.allowedFamiliesFor("wishing_well", MaterialRegion.STONE))
        assertEquals(listOf(MaterialFamily.CERAMIC), MaterialFinishCatalog.allowedFamiliesFor("ceramic_pot", MaterialRegion.CERAMIC))
        assertFalse(MaterialFinishCatalog.isAllowedFinish("opening_window", MaterialRegion.GLASS, "w_oak"))

        // Bathroom mirror glass & hay bale surface stay non-editable
        assertTrue(MaterialFinishCatalog.allowedFamiliesFor("bathroom_mirror", MaterialRegion.GLASS).isEmpty())
        assertTrue(MaterialFinishCatalog.allowedFamiliesFor("hay_bale", MaterialRegion.SURFACE).isEmpty())
        assertTrue(MaterialFinishCatalog.editableRegionsFor(ModelCustomizationCatalog.capabilityForDecor("hay_bale")).isEmpty())
        assertEquals(
            listOf(MaterialRegion.FRAME),
            MaterialFinishCatalog.editableRegionsFor(ModelCustomizationCatalog.capabilityForDecor("bathroom_mirror"))
        )
    }

    @Test
    fun legacyCurtainAliasesResolveToCanonicalFabricFinishes() {
        val aliases = mapOf(
            "sage" to "f_sage",
            "terracotta" to "f_terra",
            "navy" to "f_navy",
            "blush" to "f_blush",
            "mustard" to "f_must",
            "charcoal" to "f_charc"
        )
        for ((legacy, canonical) in aliases) {
            assertEquals(canonical, MaterialFinishCatalog.canonicalId(legacy))
            val resolved = MaterialFinishCatalog.resolve(legacy)
            assertNotNull(resolved)
            assertEquals(MaterialFamily.FABRIC, resolved!!.family)
            assertTrue(MaterialFinishCatalog.isAllowedFinish("curtain", MaterialRegion.FABRIC, legacy))
        }
    }

    @Test
    fun worstCaseEncodedSpecsStayWithinFirestoreLimitAndDelimiterFree() {
        val winSpec = WindowSpec(
            type = WindowType.SLIDING,
            manualPanelCount = 6,
            horizontalBars = 3,
            verticalBars = 3,
            frameThicknessScale = 1.45f,
            swingDirection = WindowSwingDirection.INWARD,
            stackMode = WindowStackMode.RIGHT,
            panoramicOpenableSides = false,
            hasSill = true,
            hasCurtain = true,
            hasFlowerbox = true,
            hasFrenchBalcony = true,
            stableId = "win_1234567890ab"
        )
        val fullWindow = ModelCustomSpec(
            widthScale = 3.25f,
            heightScale = 1.85f,
            windowSill = 0.45f,
            windowSpec = winSpec
        )
            .withMaterial(MaterialRegion.FRAME, "w_mahog")
            .withMaterial(MaterialRegion.METAL, "m_chrome")
            .withMaterial(MaterialRegion.GLASS, "g_smoke")
            .withMaterial(MaterialRegion.FABRIC, "f_vel_em")
            .encode()

        assertTrue("Window spec exceeded 240 chars (${fullWindow.length}): $fullWindow", fullWindow.length <= 240)
        assertFalse(fullWindow.contains('|'))
        assertFalse(fullWindow.contains(','))
        assertFalse(fullWindow.contains(':'))

        val fullDecor = ModelCustomSpec(
            widthScale = 1.85f,
            heightScale = 1.45f,
            depthScale = 1.35f,
            legHeightScale = 1.25f
        )
            .withMaterial(MaterialRegion.WOOD, "w_walnut")
            .withMaterial(MaterialRegion.METAL, "m_brass")
            .withMaterial(MaterialRegion.PLASTIC, "p_charc")
            .encode()

        assertTrue("Decor spec exceeded 240 chars (${fullDecor.length}): $fullDecor", fullDecor.length <= 240)
        assertFalse(fullDecor.contains('|'))
        assertFalse(fullDecor.contains(','))
        assertFalse(fullDecor.contains(':'))
    }

    @Test
    fun withMaterialAndResetPreserveDimensionsAndWindowSpec() {
        val base = ModelCustomSpec(
            widthScale = 1.50f,
            heightScale = 1.20f,
            windowSpec = WindowSpec(type = WindowType.FOLDING, manualPanelCount = 4, stableId = "w_abc123")
        )
        val painted = base
            .withMaterial(MaterialRegion.FRAME, "p_cream")
            .withMaterial(MaterialRegion.GLASS, "g_frost")

        val decoded = ModelCustomSpec.decode(painted.encode())
        assertEquals(1.50f, decoded.widthScale, 0.01f)
        assertEquals(1.20f, decoded.heightScale, 0.01f)
        assertEquals(WindowType.FOLDING, decoded.windowSpec.type)
        assertEquals(4, decoded.windowSpec.manualPanelCount)
        assertEquals("w_abc123", decoded.windowSpec.stableId)
        assertEquals("p_cream", decoded.materials[MaterialRegion.FRAME.id])
        assertEquals("g_frost", decoded.materials[MaterialRegion.GLASS.id])

        val resetFrame = decoded.withoutRegionMaterial(MaterialRegion.FRAME)
        assertNull(resetFrame.materials[MaterialRegion.FRAME.id])
        assertEquals("g_frost", resetFrame.materials[MaterialRegion.GLASS.id])
        assertEquals("w_abc123", resetFrame.windowSpec.stableId)
    }
}
