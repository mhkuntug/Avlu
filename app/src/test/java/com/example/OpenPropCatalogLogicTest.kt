package com.example

import com.example.data.model.ChatRoom
import com.example.data.model.InteriorCc0PackCatalog
import com.example.data.model.OpenPropCatalog
import com.example.data.model.OpenPropKind
import com.example.data.model.PendingPackCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Yeni Paket Faz 2 — açılabilir cihaz/kapak dinamikleri için saf mantık testleri.
 *
 * Bu doğrulamalar yalnızca veri modeli + katalog + durum listesi mantığını
 * kapsadığı için düz JUnit olarak tutulur (Robolectric/Android runtime
 * gerektirmez); Böylece Conscrypt/Robolectric ortamından bağımsız çalışır.
 * [OpenPropCatalog] spec'lerinin kanonik doğrulaması + `openPropIds` öğe bazlı
 * durum geçişinin (toggleMembership) referansıdır.
 */
class OpenPropCatalogLogicTest {

    private val parametricKnownIds = setOf(
        "upper_cabinet", "floor_lamp", "lamp_post"
    )

    @Test
    fun openPropCatalogSpecsAreValidAndReferenceKnownProps() {
        val specs = OpenPropCatalog.specs
        assertTrue(specs.isNotEmpty())
        assertEquals(specs.size, specs.map { it.accessoryId }.toSet().size)
        val knownCatalogIds = InteriorCc0PackCatalog.gamePropIds + PendingPackCatalog.gamePropIds
        for (spec in specs) {
            assertTrue("Blank accessoryId in spec", spec.accessoryId.isNotBlank())
            assertTrue(
                "Unknown accessoryId ${spec.accessoryId} — catalog/parametric kaydı eksik",
                spec.accessoryId in knownCatalogIds || spec.accessoryId in parametricKnownIds
            )
            assertTrue("Blank noun for ${spec.accessoryId}", spec.noun.isNotBlank())
            assertTrue("Blank openLabel for ${spec.accessoryId}", spec.openLabel.isNotBlank())
            assertTrue("Blank closeLabel for ${spec.accessoryId}", spec.closeLabel.isNotBlank())
            assertNotEqualsOpenClose(spec.openLabel, spec.closeLabel)
            assertTrue("leaves must be 1..2 for ${spec.accessoryId}", spec.leaves in 1..2)
            assertTrue("swingDeg out of (30,120] for ${spec.accessoryId}", spec.swingDeg in 30f..120f)
            assertTrue("widthFrac out of (0,1] for ${spec.accessoryId}", spec.widthFrac in 0.05f..1f)
            assertTrue("heightFrac out of (0,1] for ${spec.accessoryId}", spec.heightFrac in 0.05f..1f)
            assertTrue("yBaseFrac out of [0,1) for ${spec.accessoryId}", spec.yBaseFrac in 0f..0.95f)
            assertTrue("depthFrac out of (0,1] for ${spec.accessoryId}", spec.depthFrac in 0.05f..1f)
            assertTrue("slideFrac out of (0,1] for ${spec.accessoryId}", spec.slideFrac in 0.05f..1f)
            if (spec.kind == OpenPropKind.LAMP) {
                assertTrue("glowHeightFrac out of (0,1] for ${spec.accessoryId}", spec.glowHeightFrac in 0.05f..1f)
                assertTrue("glowRadius out of (0,1] for ${spec.accessoryId}", spec.glowRadius in 0.02f..1f)
            }
            if (spec.kind == OpenPropKind.OVEN_DOOR) {
                assertTrue("OVEN_DOOR must hinge bottom for ${spec.accessoryId}", spec.hingeBottom)
            }
        }
    }

    private fun assertNotEqualsOpenClose(open: String, close: String) {
        assertFalse("open/close labels must differ: $open", open == close)
    }

    @Test
    fun openPropCatalogCoversPhase2ScopeFamilies() {
        // Faz 2 kapsam aileleri (plan §9): buzdolabı, fırın/ocak kapakları, dolaplar,
        // çekmeceler, kutu kapağı, perdeler, lambalar.
        val byKind = OpenPropCatalog.specs.groupBy { it.kind }
        assertTrue(byKind[OpenPropKind.DOOR].orEmpty().size >= 10)
        assertTrue(byKind[OpenPropKind.OVEN_DOOR].orEmpty().size >= 4)
        assertTrue(byKind[OpenPropKind.LID].orEmpty().size >= 1)
        assertTrue(byKind[OpenPropKind.DRAWER].orEmpty().size >= 6)
        assertTrue(byKind[OpenPropKind.CURTAIN].orEmpty().size >= 2)
        assertTrue(byKind[OpenPropKind.LAMP].orEmpty().size >= 4)
        // Kapsamdaki anahtar kimlikler mevcut olmalı
        for (id in listOf(
            "kitchen_fridge", "refrigerator", "electric_oven", "microwave", "toaster_oven",
            "cooler_box", "ufn_closet", "fur_closet", "closet2", "drawer_1", "upper_cabinet",
            "light_stand1", "curtains_single", "curtains_double"
        )) {
            assertNotNull("Missing Phase 2 scope spec: $id", OpenPropCatalog.specFor(id))
        }
        // retro_fridge eski global fridgeOpen akışında kalır — yeni katalogda YOKTUR
        assertNull("retro_fridge must stay on the legacy fridgeOpen flow", OpenPropCatalog.specFor("retro_fridge"))
        // Ocak üstleri (stove/stovetop) kapaksız pişirme istasyonları — açılabilir değil
        assertNull(OpenPropCatalog.specFor("stove"))
        assertNull(OpenPropCatalog.specFor("stovetop"))
    }

    @Test
    fun curtainPropsRouteToOpenCurtainIdsMechanism() {
        assertTrue(OpenPropCatalog.isCurtainProp("curtains_single"))
        assertTrue(OpenPropCatalog.isCurtainProp("curtains_double"))
        assertFalse(OpenPropCatalog.isToggleProp("curtains_single"))
        assertFalse(OpenPropCatalog.isToggleProp("curtains_double"))
        assertEquals(setOf("curtains_single", "curtains_double"), OpenPropCatalog.curtainGlbPropIds)
        // Perdeler openPropIds toggle akışında değil, openCurtainIds akışında
        assertTrue(OpenPropCatalog.isToggleProp("kitchen_fridge"))
        assertTrue(OpenPropCatalog.isToggleProp("electric_oven"))
        assertTrue(OpenPropCatalog.isLampProp("light_stand1"))
        assertFalse(OpenPropCatalog.isLampProp("kitchen_fridge"))
    }

    @Test
    fun toggleMembershipAddsRemovesAndCapsPerItemIdList() {
        // Ekleme
        val one = OpenPropCatalog.toggleMembership(emptyList(), "decor_a")
        assertEquals(listOf("decor_a"), one)
        // Aynı kimlik tekrar -> kaldırma (toggle)
        val two = OpenPropCatalog.toggleMembership(one, "decor_b")
        assertTrue(two.contains("decor_a") && two.contains("decor_b"))
        val toggledOff = OpenPropCatalog.toggleMembership(two, "decor_a")
        assertFalse(toggledOff.contains("decor_a"))
        assertTrue(toggledOff.contains("decor_b"))
        // Kap (cap): en yeni 48 kimlik korunur
        val many = (1..60).map { "decor_$it" }
        val capped = OpenPropCatalog.toggleMembership(many, "decor_new")
        assertEquals(48, capped.size)
        assertTrue(capped.contains("decor_new"))
        assertFalse(capped.contains("decor_1"))
        assertFalse(capped.contains("decor_12"))
        // Custom cap
        assertEquals(3, OpenPropCatalog.toggleMembership(many, "x", cap = 3).size)
    }

    @Test
    fun messagesAndBubbleLabelsFollowSpecKind() {
        val fridge = OpenPropCatalog.specFor("kitchen_fridge")!!
        assertEquals("Buzdolabı açıldı.", OpenPropCatalog.messageFor(fridge, true))
        assertEquals("Buzdolabı kapatıldı.", OpenPropCatalog.messageFor(fridge, false))
        assertEquals("Buzdolabını Aç", OpenPropCatalog.bubbleLabelFor(fridge, false))
        assertEquals("Buzdolabını Kapat", OpenPropCatalog.bubbleLabelFor(fridge, true))

        val lamp = OpenPropCatalog.specFor("light_stand1")!!
        assertEquals("Lamba yakıldı.", OpenPropCatalog.messageFor(lamp, true))
        assertEquals("Lamba söndürüldü.", OpenPropCatalog.messageFor(lamp, false))
        assertEquals("Lambayı Yak", OpenPropCatalog.bubbleLabelFor(lamp, false))
        assertEquals("Lambayı Söndür", OpenPropCatalog.bubbleLabelFor(lamp, true))

        val curtain = OpenPropCatalog.specFor("curtains_double")!!
        assertEquals("Perde açıldı.", OpenPropCatalog.messageFor(curtain, true))
        assertEquals("Perde kapatıldı.", OpenPropCatalog.messageFor(curtain, false))
    }

    @Test
    fun tintLookupResolvesCatalogRecordsAndStaysNullForParametrics() {
        val fridgeTint = OpenPropCatalog.tintHexFor("kitchen_fridge")
        assertNotNull("CC0 kitchen_fridge tintColor missing", fridgeTint)
        val pendingTint = OpenPropCatalog.tintHexFor("refrigerator")
        assertNotNull("Pending refrigerator tintColor missing", pendingTint)
        assertNull(OpenPropCatalog.tintHexFor("upper_cabinet"))
        assertNull(OpenPropCatalog.tintHexFor("not_a_prop"))
    }

    @Test
    fun phase4SurvivalContainersRouteToLidToggleFlow() {
        // Yeni Paket Faz 4 — survival kit konteynerleri LID akışına bağlandı
        // (plan §9 Faz 4: chest/box/barrel ailesi; cooler_box deseniyle aynı runtime kapak).
        for (id in listOf("chest", "box", "sk_barrel")) {
            val spec = OpenPropCatalog.specFor(id)
            assertNotNull("Missing Phase 4 container spec: $id", spec)
            assertEquals("Phase 4 container $id must be LID", OpenPropKind.LID, spec!!.kind)
            assertTrue("Phase 4 container $id must toggle via openPropIds", OpenPropCatalog.isToggleProp(id))
        }
        val chest = OpenPropCatalog.specFor("chest")!!
        assertEquals("Hazine Sandığı açıldı.", OpenPropCatalog.messageFor(chest, true))
        assertEquals("Hazine Sandığı kapatıldı.", OpenPropCatalog.messageFor(chest, false))
        assertEquals("Hazine Sandığını Aç", OpenPropCatalog.bubbleLabelFor(chest, false))
        // Açık varyant GLB'leri bilinçli olarak statik dekor kalır (toggle yok).
        assertNull("box_open is an already-open variant — stays decor", OpenPropCatalog.specFor("box_open"))
        assertNull("barrel_open is an already-open variant — stays decor", OpenPropCatalog.specFor("barrel_open"))
    }

    @Test
    fun chatRoomDefaultsKeepOpenPropIdsEmptyAndFridgeOpenBackwardCompatible() {
        val chat = ChatRoom(id = "legacy_room")
        assertTrue(chat.openPropIds.isEmpty())
        assertFalse(chat.fridgeOpen)
        // Eski kayıt (yalnızca fridgeOpen=true) openPropIds'i etkilemez — geriye dönük uyum
        val legacy = chat.copy(fridgeOpen = true)
        assertTrue(legacy.openPropIds.isEmpty())
        assertTrue(legacy.fridgeOpen)
    }
}