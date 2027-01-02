package com.example.data.model

/**
 * Yeni Paket Faz 3 — oturma/yatma/masa mobilyası aileleri (plan §9 Faz 3).
 *
 * Hazırlık hattındaki GLB-native mobilya kimliklerini (InteriorCc0 + PendingPack
 * katalog kayıtları) dört aileye ayırır:
 *  - [SEAT]: kanepeler/kouchlar (oturma yüzeyi ~0.42 m),
 *  - [CHAIR]: sandalye/tabure/bank (oturma yüzeyi ~0.45 m),
 *  - [BED]: yataklar (mattress üstü = katalog yüksekliği × 0.82, clamp [0.28, 0.72] m),
 *  - [TABLE]: masalar/sehpalar (oturma yok; özelleştirme eksenleri W/H/D).
 *
 * Kullanım alanları:
 *  1. [InteriorCc0PackCatalog.capabilityFor] / [PendingPackCatalog.capabilityFor] —
 *     sabit `UNIFORM_ONLY` yerine aileye gerçek özelleştirme eksenleri verilir
 *     (oturma/yatak W+D, masa W+H+D); renderer'ın non-uniform GLB ölçek zinciri
 *     (`Farm3DRenderer` sx/sy/sz) bunları zaten uyguluyor.
 *  2. `Farm3DMath.computeFurniturePoseOffset` — GLB-native sandalye/kanepe/yatak
 *     için oturma/yatlama yüzey yüksekliği ve kayma ofsetleri.
 *  3. Balon çözümleri (`resolveSingleBubbleActionKey` + FarmWardrobeAndBubbles) —
 *     GLB mobilyaya "Otur"/"Uyu"/yorgan pill'leri.
 *  4. Renderer yorgan bindirmesi — GLB yataklarda runtime örtü çizimi.
 *
 * Bilinçli kapsam dışı (parametric karşılıkları kendi ayarlanmış dallarını korur):
 *  - `double_bed` / `sleep_mat` (parametric yatak dalı + görsel GLB değişimi
 *    `visualReplacementMap` üzerinden zaten çözümlü),
 *  - `coffee_table` (PendingPack'te `inGameCatalog=false` spec-only alias),
 *  - `sleepbed` (dış mekân PROP'u, 5.6 m dev yatak-sleepbag; mobilya ailesi değil),
 *  - `od_gazebo` (yapı, oturma ailesi değil),
 *  - `kitchen_chair` / `bench` / `cozy_sofa` / `lounge_set` / `patio_sofa_set`
 *    (parametric; GLB gövdeleri `visualReplacementMap` ile bağlanmış durumda).
 *
 * Çoklu oturma noktası (parametric `cozy_sofa`'daki sol/sağ yatak ofsetleri gibi)
 * bu fazda kapsam dışıdır — GLB mobilyalarda tek merkez ön oturma noktası kullanılır.
 */
enum class SeatingFurnitureFamily { SEAT, CHAIR, BED, TABLE }

object SeatingFurnitureCatalog {

    private val seatIds: Set<String> = setOf(
        // InteriorCc0 (CC0)
        "couch_l", "couch_large1", "couch_large2", "couch_large3",
        "couch_medium1", "couch_medium2", "couch_small1", "couch_small2",
        "sofa2", "sofa3", "sofa_individual", "ufn_sofa",
        // PendingPack (unverified — lisans metni bekliyor)
        "fur_sofa", "sofa_double", "sofa_long"
    )

    private val chairIds: Set<String> = setOf(
        // InteriorCc0 (CC0)
        "chair_2", "chair_3", "chair_4", "office_chair",
        "ufn_chair", "ufn_stool", "uhi_chair_1", "uhi_stool",
        // PendingPack (unverified)
        "chair_cushioned", "chair_handle", "fur_chair", "fur_stool",
        "od_bench", "od_chair"
    )

    private val bedIds: Set<String> = setOf(
        // InteriorCc0 (CC0)
        "bed_bunk", "bed_double", "bed_single", "bed_twin", "uhi_bed_king",
        // PendingPack (unverified)
        "bed", "fur_bed_king", "bedroll", "bedroll_2", "bedroll_frame"
    )

    private val tableIds: Set<String> = setOf(
        // InteriorCc0 (CC0)
        "desk", "table2", "table_round_large", "table_round_small",
        "table_round_small2", "ufn_table",
        // PendingPack (unverified)
        "coffee_table_2", "fur_table", "od_table", "table_2", "table_3"
    )

    private val familyById: Map<String, SeatingFurnitureFamily> = buildMap {
        seatIds.forEach { put(it, SeatingFurnitureFamily.SEAT) }
        chairIds.forEach { put(it, SeatingFurnitureFamily.CHAIR) }
        bedIds.forEach { put(it, SeatingFurnitureFamily.BED) }
        tableIds.forEach { put(it, SeatingFurnitureFamily.TABLE) }
    }

    fun familyFor(id: String): SeatingFurnitureFamily? = familyById[id]

    fun isSeatOrChair(id: String): Boolean = when (familyFor(id)) {
        SeatingFurnitureFamily.SEAT, SeatingFurnitureFamily.CHAIR -> true
        else -> false
    }

    fun idsIn(family: SeatingFurnitureFamily): Set<String> = when (family) {
        SeatingFurnitureFamily.SEAT -> seatIds
        SeatingFurnitureFamily.CHAIR -> chairIds
        SeatingFurnitureFamily.BED -> bedIds
        SeatingFurnitureFamily.TABLE -> tableIds
    }

    /**
     * Aileye göre gerçek özelleştirme eksenleri: oturma/yatak genişlik+derinlik,
     * masa/masa-tepdeler genişlik+yükseklik+bacak yüksekliği (GLB'de bacaklar
     * ayrılamadığından [CustomizeAxis.HEIGHT] tüm gövdeyi ölçekler — dokümanlı
     * trade-off). Bilinmeyen/başka aidiyetli kimlikler için `null` (çağıran
     * `UNIFORM_ONLY`'e düşer).
     */
    fun axesFor(id: String): Set<CustomizeAxis>? = when (familyFor(id)) {
        SeatingFurnitureFamily.SEAT,
        SeatingFurnitureFamily.CHAIR,
        SeatingFurnitureFamily.BED -> setOf(CustomizeAxis.WIDTH, CustomizeAxis.DEPTH)
        SeatingFurnitureFamily.TABLE -> setOf(
            CustomizeAxis.WIDTH, CustomizeAxis.HEIGHT, CustomizeAxis.DEPTH
        )
        null -> null
    }

    /** Otel/aile başına sabit oturma yüzey yüksekliği (metre; GLB'ler metre ölçekli). */
    const val SEAT_SURFACE_M = 0.42f
    const val CHAIR_SURFACE_M = 0.45f

    fun seatSurfaceMeters(family: SeatingFurnitureFamily): Float = when (family) {
        SeatingFurnitureFamily.SEAT -> SEAT_SURFACE_M
        SeatingFurnitureFamily.CHAIR -> CHAIR_SURFACE_M
        else -> 0f
    }

    /**
     * Yatak yüzey (mattress top) yüksekliği: katalog yüksekliği × 0.82,
     * [0.28, 0.72] m aralığına clamp (parametric `double_bed` 0.62 m konvan­sionuyla
     * uyumlu). Yatak dışı aileler için 0.
     */
    fun bedSurfaceMeters(id: String, heightMeters: Float): Float {
        if (familyFor(id) != SeatingFurnitureFamily.BED) return 0f
        return (heightMeters * 0.82f).coerceIn(0.28f, 0.72f)
    }
}