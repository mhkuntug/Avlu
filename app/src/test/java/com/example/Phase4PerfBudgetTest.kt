package com.example

import com.example.data.model.GraphicsQuality
import com.example.ui.farm3d.Farm3DGltfManifest
import com.example.ui.farm3d.Farm3DQualityProfile
import com.example.ui.farm3d.InteriorCc0ModelSpecs
import com.example.ui.farm3d.ModelCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Yeni Paket Faz 4 — optimizasyon/bütçe denetim testleri (plan §9 Faz 4:
 * "bütçe/pivot denetimi"). Saf veri/katalog katmanı — düz JUnit.
 *
 * Kilitlenen sabitler:
 *  - Kalite profilleri CPU LRU bütçeleri (HIGH = 48 MiB plân kısıtı) sıralı ve
 *    GPU bütçeleri CPU'nun altında kalamaz;
 *  - Mesafe culling parametreleri pozitif ve tutarlı (actor cull ≤ çizim mesafesi);
 *  - FPS tavanı daraltması (30/60) beklenen şekilde çalışır;
 *  - Manifest kategori bütçeleri plân sınırlarında (≤12k üçgen, ≤512 px doku);
 *  - CC0 GLB spec'lerinin culling mesafeleri pozitif.
 *
 * GLB örnekleme paylaşımı (aynı modelId tek VBO/doku — Farm3DGltfCache/GpuStore)
 * ve CPU LRU 48 MiB sabiti mevcut testlerde kilitli: InteriorCc0AndToolsTest
 * (cache sabiti), Farm3DGltfLoaderTest (dar bütçe tahliyesi).
 */
class Phase4PerfBudgetTest {

    @Test
    fun qualityProfilesKeepOrderedBudgetsAndSaneCulling() {
        val mib = 1024 * 1024
        val low = Farm3DQualityProfile.forQuality(GraphicsQuality.LOW)
        val balanced = Farm3DQualityProfile.forQuality(GraphicsQuality.BALANCED)
        val high = Farm3DQualityProfile.forQuality(GraphicsQuality.HIGH)
        val auto = Farm3DQualityProfile.forQuality(GraphicsQuality.AUTO)

        // Plân kısıtı: CPU glTF LRU bütçesi HIGH profilinde 48 MiB.
        assertEquals(48 * mib, high.gltfCpuBudgetBytes)
        assertTrue("CPU bütçeleri LOW < BALANCED < HIGH sıralı olmalı",
            low.gltfCpuBudgetBytes < balanced.gltfCpuBudgetBytes &&
                balanced.gltfCpuBudgetBytes < high.gltfCpuBudgetBytes)
        assertTrue("AUTO bütçesi LOW ile HIGH arasında kalmalı",
            auto.gltfCpuBudgetBytes >= low.gltfCpuBudgetBytes &&
                auto.gltfCpuBudgetBytes <= high.gltfCpuBudgetBytes)

        for (profile in listOf(low, balanced, high, auto)) {
            // GPU upload bütçesi CPU cache bütçesinin altında kalamaz.
            assertTrue("${profile.quality} GPU bütçesi CPU'dan küçük olamaz",
                profile.gltfGpuBudgetBytes >= profile.gltfCpuBudgetBytes)
            assertTrue("${profile.quality} çizim mesafesi pozitif olmalı",
                profile.maxDrawDistanceMeters > 0f)
            assertTrue("${profile.quality} actor cull mesafesi (0, çizim] aralığında olmalı",
                profile.actorCullDistanceMeters > 0f &&
                    profile.actorCullDistanceMeters <= profile.maxDrawDistanceMeters)
            assertTrue("${profile.quality} sis başlangıç bitişten küçük olmalı",
                profile.fogStart < profile.fogEnd)
            assertTrue("${profile.quality} nokta ışık sayısı 1..4 olmalı",
                profile.maxPointLights in 1..4)
            assertTrue("${profile.quality} bekleme FPS'i aktif FPS'i geçmemeli",
                profile.targetIdleFps in 1..profile.targetActiveFps)
        }
    }

    @Test
    fun fpsCapNarrowingOnlyAcceptsSupportedValues() {
        val high = Farm3DQualityProfile.forQuality(GraphicsQuality.HIGH)
        assertEquals(30, high.effectiveTargetFps(isActive = true, userFpsCap = 30))
        assertEquals(60, high.effectiveTargetFps(isActive = true, userFpsCap = 60))
        assertEquals(60, high.effectiveTargetFps(isActive = true, userFpsCap = 0))
        // Desteklenmeyen değer (45) profil varsayılanına düşer.
        assertEquals(60, high.effectiveTargetFps(isActive = true, userFpsCap = 45))
        assertEquals(listOf(0, 30, 60), Farm3DQualityProfile.SUPPORTED_FPS_CAPS)
        assertEquals(0, Farm3DQualityProfile.normalizeFpsCap(45))
    }

    @Test
    fun actorCullingDistanceTestRespectsZeroAndSquaredRange() {
        assertTrue(Farm3DQualityProfile.shouldCullActor(100f, 0f, 0f, 0f, maxDistanceMeters = 10f))
        assertFalse(Farm3DQualityProfile.shouldCullActor(5f, 0f, 0f, 0f, maxDistanceMeters = 10f))
        // Sınır mesafe tam 10 m'de culling yok (kare > kare karşılaştırması).
        assertFalse(Farm3DQualityProfile.shouldCullActor(10f, 0f, 0f, 0f, maxDistanceMeters = 10f))
        // Kapalı culling (0/minus) her şeyi çizer.
        assertFalse(Farm3DQualityProfile.shouldCullActor(1000f, 0f, 0f, 0f, maxDistanceMeters = 0f))
    }

    @Test
    fun manifestCategoryBudgetsStayWithinPlanLimits() {
        val mib = 1024 * 1024
        for (category in ModelCategory.entries) {
            val limits = Farm3DGltfManifest.budgetForCategory(category)
            assertTrue("$category üçgen bütçesi plân sınırını (12k) aşamaz",
                limits.maxTriangles in 1..12_000)
            assertTrue("$category doku bütçesi plân sınırını (512 px) aşamaz",
                limits.maxTexturePx in 64..512)
            assertTrue("$category CPU bütçesi 6 MiB'ı aşamaz",
                limits.maxCpuBytes in 1..(6 * mib))
        }
    }

    @Test
    fun cc0GlbSpecsHavePositiveCullDistances() {
        assertTrue("CC0 GLB spec listesi boş olamaz", InteriorCc0ModelSpecs.specs.isNotEmpty())
        for (spec in InteriorCc0ModelSpecs.specs) {
            assertTrue("${spec.modelId} culling mesafesi pozitif olmalı",
                spec.cullDistanceMeters > 0f)
            assertTrue("${spec.modelId} culling mesafesi 120 m'ı aşamaz",
                spec.cullDistanceMeters <= 120f)
        }
    }
}