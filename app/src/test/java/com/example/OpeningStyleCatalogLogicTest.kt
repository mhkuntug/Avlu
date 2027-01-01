package com.example

import com.example.data.model.InteriorCc0PackCatalog
import com.example.data.model.ModelCustomizationCatalog
import com.example.data.model.ModelCustomSpec
import com.example.data.model.OpeningStyleCatalog
import com.example.data.model.WallOpening
import com.example.data.model.WindowSpec
import com.example.ui.farm3d.Farm3DModelCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Yeni Paket Faz 1 — kapı/pencere açılış stilleri için saf mantık testleri.
 *
 * Bu doğrulamalar yalnızca veri modeli, serialization (`os=` token) ve ölçü
 * çözümlemesini kapsadığı için düz JUnit olarak tutulur (Robolectric/Android
 * runtime gerektirmez); böylece Robolectric/Conscrypt native kütüphane
 * ortamından bağımsız çalışır. [OpeningStyleCatalog] + ModelCustomSpec
 * `openingStyle` token'ının kanonik doğrulamasıdır.
 */
class OpeningStyleCatalogLogicTest {

    @Test
    fun openingStyleCatalogCovers21Cc0DoorsAndWindowsWithValidModelsAndSizes() {
        val styles = OpeningStyleCatalog.styles
        assertEquals(21, styles.size)
        assertEquals(13, OpeningStyleCatalog.stylesFor("door").size)
        assertEquals(8, OpeningStyleCatalog.stylesFor("window").size)
        assertEquals(21, styles.map { it.id }.toSet().size)
        for (style in styles) {
            val rec = InteriorCc0PackCatalog.byId[style.id]
            assertNotNull("Missing CC0 record for opening style ${style.id}", rec)
            assertEquals(rec!!.modelId, style.modelId)
            assertEquals(rec.widthMeters, style.widthMeters)
            assertEquals(rec.heightMeters, style.heightMeters)
            assertNotNull("Missing GLB spec for opening style ${style.id}", Farm3DModelCatalog.specFor(style.modelId))
            assertEquals(style.id, OpeningStyleCatalog.validStyleId(style.kind, style.id))
            val otherKind = if (style.kind == "door") "window" else "door"
            assertEquals("", OpeningStyleCatalog.validStyleId(otherKind, style.id))
        }
        val doubleDoor = OpeningStyleCatalog.byId.getValue("door_double")
        assertEquals(2, doubleDoor.leafCount)
        assertTrue(doubleDoor.widthMeters > 1.5f)
        assertTrue(OpeningStyleCatalog.allIds.none { it in InteriorCc0PackCatalog.decorCatalogRecords().map { r -> r.id } })
    }

    @Test
    fun openingStyleTokenRoundTripsAndRejectsForeignKindStyles() {
        val raw = ModelCustomizationCatalog.withOpeningStyle("", "door", "door_double")
        assertTrue(raw.contains("os=door_double"))
        val decoded = ModelCustomSpec.decode(raw)
        assertEquals("door_double", decoded.openingStyle)
        assertFalse(decoded.isDefault)

        assertEquals("", ModelCustomizationCatalog.withOpeningStyle(raw, "door", ""))

        val widRaw = ModelCustomSpec(
            windowSpec = WindowSpec(stableId = "w1234567"),
            openingStyle = "window_large1"
        ).encode()
        val switched = ModelCustomSpec.decode(
            ModelCustomizationCatalog.withOpeningStyle(widRaw, "window", "window_small1")
        )
        assertEquals("window_small1", switched.openingStyle)
        assertEquals("w1234567", switched.windowSpec.stableId)

        val crossKind = ModelCustomSpec(openingStyle = "window_large1")
            .clampedTo(ModelCustomizationCatalog.capabilityForOpening("door"))
        assertEquals("", crossKind.openingStyle)

        val doorCap = ModelCustomizationCatalog.capabilityForOpening("door", "door_double")
        assertEquals(
            OpeningStyleCatalog.byId.getValue("door_double").widthMeters,
            doorCap.refWidth,
            0.0001f
        )
        val windowCap = ModelCustomizationCatalog.capabilityForOpening("window", "window_round1")
        assertEquals(
            OpeningStyleCatalog.byId.getValue("window_round1").widthMeters,
            windowCap.refWidth,
            0.0001f
        )
        assertEquals(1.04f, ModelCustomizationCatalog.capabilityForOpening("door").refWidth, 0.0001f)
    }

    @Test
    fun styledOpeningDraftResolvesNaturalSizeAndResetsCleanly() {
        val style = OpeningStyleCatalog.byId.getValue("door_double")
        val opening = WallOpening(
            "door",
            0.5f,
            customSpec = ModelCustomizationCatalog.withOpeningStyle("", "door", "door_double")
        )
        val applied = ModelCustomizationCatalog.applyOpeningDraft(opening, opening.customSpec)
        val dims = ModelCustomizationCatalog.resolvedOpeningDimensions(applied, wallLength = 6f)
        assertEquals(style.widthMeters, dims.width, 0.001f)
        assertEquals(style.heightMeters, dims.height, 0.001f)
        assertEquals(style.id, ModelCustomizationCatalog.openingStyleIdFor(applied))
        assertEquals("", ModelCustomizationCatalog.withOpeningStyle(applied.customSpec, "door", ""))
    }
}