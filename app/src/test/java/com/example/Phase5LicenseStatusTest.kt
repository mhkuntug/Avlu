package com.example

import com.example.data.model.PendingPackCatalog
import com.example.ui.farm3d.PendingPackModelSpecs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Yeni Paket Faz 5 — lisans durumu kilidi (plan §9 Faz 5: "280 modelin
 * `unverified` durumunun korunduğunun doğrulanması").
 *
 * Lisans metni bekleyen 5 paketin (cooking_assets 130, furniture 23,
 * outdoor_decorations 52, survival_kit 43, survival_pack 32 = **280 model**)
 * durumu varlık kaydında (`model_sources/prepared_packs_2026_12/manifest.json`
 * → `pendingLicenses`, README "Lisans metni bekleyen paketler" tablosu,
 * `RAW_FILES.md`) `unverified` olarak işaretlidir. Kod tarafındaki iki koruma
 * burada kilitlenir:
 *  1. `PendingPackCatalog` paket dağılımı (280 kayıt; oyunda 279 — `coffee_table`
 *     yalnız `fur_coffee_table` spec takma adı, `inGameCatalog=false`),
 *  2. `PendingPackModelSpecs` — tüm 280 spec `allowMaterialTint = false`
 *     (lisans gelene kadar dokular yeniden renklendirilmez) + prosedürel
 *     fallback açık.
 *
 * Düz JUnit (Android/GL bağımlılığı yok — OpenPropCatalogLogicTest deseni).
 * Lisans metni sağlandığında bu test bilinçli güncellenir (bayraklar ayrı iş).
 */
class Phase5LicenseStatusTest {

    @Test
    fun pendingPacksKeepDocumentedUnverifiedCounts() {
        val counts = PendingPackCatalog.records.groupingBy { it.pack }.eachCount()
        assertEquals(
            "Bekleyen lisans paket dağılımı değişti — manifest.pendingLicenses/belge senkronu gerekir",
            mapOf(
                "cooking_assets" to 130,
                "furniture" to 23,
                "outdoor_decorations" to 52,
                "survival_kit" to 43,
                "survival_pack" to 32
            ),
            counts
        )
        assertEquals("Bekleyen lisans toplamı 280 model olmalı", 280, counts.values.sum())
        // Oyunda 279 kayıt (coffee_table alias'ı spec-only, inGameCatalog=false).
        assertEquals(279, PendingPackCatalog.gameRecords.size)
        val specOnly = PendingPackCatalog.records.filter { !it.inGameCatalog }
        assertEquals(1, specOnly.size)
        assertEquals("coffee_table", specOnly.single().id)
        assertEquals("fur_coffee_table", specOnly.single().modelId)
    }

    @Test
    fun pendingModelsKeepUnverifiedNoTintPolicyAndFallback() {
        assertEquals(280, PendingPackModelSpecs.specs.size)
        for (spec in PendingPackModelSpecs.specs) {
            assertFalse(
                "${spec.modelId}: unverified dokusu lisans gelene kadar boyanamaz (allowMaterialTint=false kalmalı)",
                spec.allowMaterialTint
            )
            assertTrue(
                "${spec.modelId}: prosedürel fallback korunmalı",
                spec.allowProceduralFallback
            )
        }
    }
}