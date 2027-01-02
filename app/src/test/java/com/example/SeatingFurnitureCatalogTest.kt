package com.example

import com.example.data.model.AnchoredBubbleTarget
import com.example.data.model.CustomizeAxis
import com.example.data.model.GardenDecor
import com.example.data.model.InteriorCc0PackCatalog
import com.example.data.model.ModelCustomizationCatalog
import com.example.data.model.ModelCustomSpec
import com.example.data.model.PendingPackCatalog
import com.example.data.model.SeatingFurnitureCatalog
import com.example.data.model.SeatingFurnitureFamily
import com.example.data.model.resolveSingleBubbleActionKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Yeni Paket Faz 3 — oturma/yatma/masa mobilyası aileleri saf mantık testleri
 * (düz JUnit; Android/GL bağımlılığı yok — ModelCustomizationCatalog deseni).
 */
class SeatingFurnitureCatalogTest {

    private fun decor(accessoryId: String) = GardenDecor(id = "d_$accessoryId", accessoryId = accessoryId)

    @Test
    fun familiesClassifyKnownSeatingBedsAndTables() {
        assertEquals(SeatingFurnitureFamily.SEAT, SeatingFurnitureCatalog.familyFor("ufn_sofa"))
        assertEquals(SeatingFurnitureFamily.SEAT, SeatingFurnitureCatalog.familyFor("couch_large1"))
        assertEquals(SeatingFurnitureFamily.SEAT, SeatingFurnitureCatalog.familyFor("sofa_long"))
        assertEquals(SeatingFurnitureFamily.CHAIR, SeatingFurnitureCatalog.familyFor("ufn_chair"))
        assertEquals(SeatingFurnitureFamily.CHAIR, SeatingFurnitureCatalog.familyFor("office_chair"))
        assertEquals(SeatingFurnitureFamily.CHAIR, SeatingFurnitureCatalog.familyFor("od_bench"))
        assertEquals(SeatingFurnitureFamily.BED, SeatingFurnitureCatalog.familyFor("bed_double"))
        assertEquals(SeatingFurnitureFamily.BED, SeatingFurnitureCatalog.familyFor("uhi_bed_king"))
        assertEquals(SeatingFurnitureFamily.BED, SeatingFurnitureCatalog.familyFor("bedroll"))
        assertEquals(SeatingFurnitureFamily.TABLE, SeatingFurnitureCatalog.familyFor("ufn_table"))
        assertEquals(SeatingFurnitureFamily.TABLE, SeatingFurnitureCatalog.familyFor("desk"))
        assertTrue(SeatingFurnitureCatalog.isSeatOrChair("fur_sofa"))
        assertTrue(SeatingFurnitureCatalog.isSeatOrChair("fur_stool"))
        assertTrue(!SeatingFurnitureCatalog.isSeatOrChair("bed_double"))
    }

    @Test
    fun parametricAndExcludedIdsStayFamilyless() {
        // Parametric karşılıklar kendi ayarlanmış dallarını korur.
        assertNull(SeatingFurnitureCatalog.familyFor("double_bed"))
        assertNull(SeatingFurnitureCatalog.familyFor("sleep_mat"))
        assertNull(SeatingFurnitureCatalog.familyFor("kitchen_chair"))
        assertNull(SeatingFurnitureCatalog.familyFor("bench"))
        assertNull(SeatingFurnitureCatalog.familyFor("cozy_sofa"))
        assertNull(SeatingFurnitureCatalog.familyFor("lounge_set"))
        // Bilinçli kapsam dışı kimlikler.
        assertNull(SeatingFurnitureCatalog.familyFor("coffee_table")) // inGameCatalog=false alias
        assertNull(SeatingFurnitureCatalog.familyFor("sleepbed")) // dış mekân PROP'u
        assertNull(SeatingFurnitureCatalog.familyFor("od_gazebo")) // yapı
        assertNull(SeatingFurnitureCatalog.familyFor("wardrobe"))
        assertNull(SeatingFurnitureCatalog.familyFor("window_large1"))
        assertNull(SeatingFurnitureCatalog.familyFor("kitchen_fridge"))
    }

    @Test
    fun interiorCatalogGrantsFamilyAxesAndKeepsUniformElsewhere() {
        assertEquals(
            setOf(CustomizeAxis.WIDTH, CustomizeAxis.DEPTH),
            InteriorCc0PackCatalog.capabilityFor("ufn_sofa")?.allowedAxes
        )
        assertEquals(
            setOf(CustomizeAxis.WIDTH, CustomizeAxis.DEPTH),
            InteriorCc0PackCatalog.capabilityFor("bed_double")?.allowedAxes
        )
        assertEquals(
            setOf(CustomizeAxis.WIDTH, CustomizeAxis.HEIGHT, CustomizeAxis.DEPTH),
            InteriorCc0PackCatalog.capabilityFor("ufn_table")?.allowedAxes
        )
        // Mobilya dışı CC0 kaydı UNIFORM_ONLY'yi korur.
        assertEquals(
            setOf(CustomizeAxis.UNIFORM_ONLY),
            InteriorCc0PackCatalog.capabilityFor("trashcan_small1")?.allowedAxes
        )
    }

    @Test
    fun pendingCatalogGrantsFamilyAxesAndKeepsUniformElsewhere() {
        assertEquals(
            setOf(CustomizeAxis.WIDTH, CustomizeAxis.DEPTH),
            PendingPackCatalog.capabilityFor("fur_sofa")?.allowedAxes
        )
        assertEquals(
            setOf(CustomizeAxis.WIDTH, CustomizeAxis.HEIGHT, CustomizeAxis.DEPTH),
            PendingPackCatalog.capabilityFor("od_table")?.allowedAxes
        )
        assertEquals(
            setOf(CustomizeAxis.WIDTH, CustomizeAxis.DEPTH),
            PendingPackCatalog.capabilityFor("bedroll")?.allowedAxes
        )
        // Aile dışı pending kaydı UNIFORM_ONLY'yi korur (lisans bayrağı değişmez).
        val nonFurniture = PendingPackCatalog.gameRecords.firstOrNull {
            SeatingFurnitureCatalog.familyFor(it.id) == null && !it.walkable
        }
        assertNotNull(nonFurniture)
        assertEquals(
            setOf(CustomizeAxis.UNIFORM_ONLY),
            PendingPackCatalog.capabilityFor(nonFurniture!!.id)?.allowedAxes
        )
    }

    @Test
    fun clampedToKeepsAllowedFamilyAxesAndDropsOthers() {
        val cap = ModelCustomizationCatalog.capabilityForDecor("ufn_sofa")
        assertNotNull(cap)
        val clamped = ModelCustomSpec(
            widthScale = 1.3f,
            heightScale = 1.2f, // SEAT ailesinde izinli değil → 1f'e sabitlenir
            depthScale = 0.8f,
            legHeightScale = 1.5f, // izinli değil → 1f
            materials = emptyMap()
        ).clampedTo(cap!!)
        assertEquals(1.3f, clamped.widthScale, 0.001f)
        assertEquals(1.0f, clamped.heightScale, 0.001f)
        assertEquals(0.8f, clamped.depthScale, 0.001f)
        assertEquals(1.0f, clamped.legHeightScale, 0.001f)

        // Mobilya dışı GLB kayıt tüm eksenleri 1f'te tutar (regresyon koruması).
        val trashCanCap = ModelCustomizationCatalog.capabilityForDecor("trashcan_small1")
        assertNotNull(trashCanCap)
        val trashCanClamped = ModelCustomSpec(
            widthScale = 1.4f, heightScale = 1.4f, depthScale = 1.4f,
            legHeightScale = 1.4f, materials = emptyMap()
        ).clampedTo(trashCanCap!!)
        assertEquals(1.0f, trashCanClamped.widthScale, 0.001f)
        assertEquals(1.0f, trashCanClamped.heightScale, 0.001f)
        assertEquals(1.0f, trashCanClamped.depthScale, 0.001f)
    }

    @Test
    fun bedSurfaceFollowsCatalogHeightWithClamp() {
        // bed_double 0.78 m → 0.78 × 0.82 ≈ 0.64 m (parametric double_bed 0.62 bantında).
        assertEquals(0.6396f, SeatingFurnitureCatalog.bedSurfaceMeters("bed_double", 0.78f), 0.001f)
        // Alçak yatak (0.49 m) → 0.40 m.
        assertEquals(0.4018f, SeatingFurnitureCatalog.bedSurfaceMeters("bed", 0.49f), 0.001f)
        // Very low bedroll (0.27 m) alt clamp 0.28 m.
        assertEquals(0.28f, SeatingFurnitureCatalog.bedSurfaceMeters("bedroll", 0.27f), 0.001f)
        // Yatak dışı aile → 0.
        assertEquals(0f, SeatingFurnitureCatalog.bedSurfaceMeters("sofa2", 0.73f), 0.001f)
        assertEquals(
            SeatingFurnitureCatalog.SEAT_SURFACE_M,
            SeatingFurnitureCatalog.seatSurfaceMeters(SeatingFurnitureFamily.SEAT), 0.001f
        )
        assertEquals(
            SeatingFurnitureCatalog.CHAIR_SURFACE_M,
            SeatingFurnitureCatalog.seatSurfaceMeters(SeatingFurnitureFamily.CHAIR), 0.001f
        )
    }

    @Test
    fun allFamilyIdsExistInGameCatalogs() {
        val interiorIds = InteriorCc0PackCatalog.gamePropIds
        val pendingIds = PendingPackCatalog.gameRecords.map { it.id }.toSet()
        var total = 0
        for (family in SeatingFurnitureFamily.entries) {
            for (id in SeatingFurnitureCatalog.idsIn(family)) {
                assertTrue(
                    "Faz 3 kimliği oyun kataloglarında yok: $id",
                    id in interiorIds || id in pendingIds
                )
                total += 1
            }
        }
        // Envanter kilidi: 15 SEAT + 14 CHAIR + 10 BED + 11 TABLE = 50.
        assertEquals(50, total)
    }

    @Test
    fun bubbleResolverRoutesGlBFurnitureToSitSleepActions() {
        assertEquals(
            "chair_sit",
            resolveSingleBubbleActionKey(AnchoredBubbleTarget.Decor(decor("ufn_sofa"), 0f, 1f, 0f))
        )
        assertEquals(
            "chair_sit",
            resolveSingleBubbleActionKey(AnchoredBubbleTarget.Decor(decor("od_chair"), 0f, 1f, 0f))
        )
        assertEquals(
            "bed_sleep",
            resolveSingleBubbleActionKey(AnchoredBubbleTarget.Decor(decor("bed_double"), 0f, 1f, 0f))
        )
        // Uyurken yorgan pill'i (global bedQuiltCovered konvansiyonu, double_bed ile aynı).
        assertEquals(
            "bed_quilt_cover",
            resolveSingleBubbleActionKey(
                AnchoredBubbleTarget.Decor(decor("uhi_bed_king"), 0f, 1f, 0f),
                selfAction = "sleep",
                bedQuiltCovered = false
            )
        )
        assertEquals(
            "bed_quilt_uncover",
            resolveSingleBubbleActionKey(
                AnchoredBubbleTarget.Decor(decor("fur_bed_king"), 0f, 1f, 0f),
                selfAction = "sleep",
                bedQuiltCovered = true
            )
        )
        // Masa ailesi oturma eylemi üretmez (Faz 2/decor_default akışına düşer).
        val tableAction = resolveSingleBubbleActionKey(
            AnchoredBubbleTarget.Decor(decor("od_table"), 0f, 1f, 0f)
        )
        assertTrue(tableAction == null || tableAction == "decor_default")
    }
}