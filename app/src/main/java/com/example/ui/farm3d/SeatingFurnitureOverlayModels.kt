package com.example.ui.farm3d

/**
 * Yeni Paket Faz 3 — GLB yataklar için yorgan örtü bindirmesi.
 *
 * Parametric `double_bed` yorganı `buildDecorProp` içinde çiziliyordu; dekor GLB ile
 * değişince (visualReplacementMap: double_bed→bed_double, sleep_mat→bedroll) renderer
 * GLB dalında parametric mesh'i atlıyor ve yorgan kayboluyordu. Bu builder, Faz 2 kapak
 * bindirmeleriyle aynı desende (push/translate/rotateY/scale zinciri + per-frame
 * `dynamicActorsBatch`) runtime drape kumaş çizer.
 *
 * Local space: origen yatak tabanının ortası, +Y yukarı, +Z ön (ayak) yüz —
 * `interactionAnchor` konvan­siyonu (-Z = başlık/yastık tarafı). Yorgan ayak kenarına
 * sabittir; [quiltProgress] arttıkça üst kenar -Z yönünde (yastığa) kayar — parametric
 * `buildDoubleBed` örtü kenarı konvansiyonuyla (0.37 → -0.43) aynı yön.
 *
 * Kapalı/partial durumda progress <= 0.004 iken hiçbir geometri çizilmez.
 */
object SeatingFurnitureOverlayModels {

    private val COVER = Rgba.fromHex(0xB0574F) //Terracotta yorgan
    private val CUFF = Rgba.fromHex(0xE9DDC9) //Krem geri kıvrım
    private val SKIRT = Rgba.fromHex(0x9C4A44) //Koyu sarkma kenarı

    /**
     * [widthM]/[heightM]/[depthM] yatak GLB'sinin local boyutları (instance ölçeği
     * uygulanmamış — çağıran renderer scale zincirini kurar). Mattress üstü
     * [com.example.data.model.SeatingFurnitureCatalog.bedSurfaceMeters] ile aynı
     * yükseklik oranından (×0.82, clamp [0.28, 0.72]) türetilir.
     */
    fun buildQuilt(
        b: Farm3DMeshBuilder,
        widthM: Float,
        heightM: Float,
        depthM: Float,
        quiltProgress: Float
    ) {
        val p = quiltProgress.coerceIn(0f, 1f)
        if (p <= 0.004f) return
        val w = (widthM * 0.98f).coerceAtLeast(0.2f)
        val d = depthM.coerceAtLeast(0.3f)
        val mattressY = (heightM * 0.82f).coerceIn(0.28f, 0.72f)
        val footZ = d * 0.5f
        // Üst kenar: p=0 → +0.16D (ayakta katlanmış), p=1 → -0.28D (yastığa çekilmiş).
        val edgeZ = d * (0.16f - 0.44f * p)
        val coverLen = (footZ + 0.02f) - edgeZ
        if (coverLen <= 0.05f) return
        b.setMaterial(Farm3DMaterial.PLAIN)
        // Ana örtü plakası (mattress üstünde ince katman).
        b.addBoxFromBase(
            0f, mattressY - 0.015f, edgeZ + coverLen * 0.5f,
            w, 0.075f, coverLen, COVER, snowMask = 0f, gloss = 0.03f
        )
        // Üst kenarda geri kıvrım (krem manşet).
        b.addBoxFromBase(
            0f, mattressY + 0.03f, edgeZ + 0.055f,
            w * 0.99f, 0.05f, 0.11f, CUFF, snowMask = 0f, gloss = 0.05f
        )
        // Ayak tarafı sarkma.
        b.addBoxFromBase(
            0f, (mattressY - 0.13f).coerceAtLeast(0.02f), footZ + 0.015f,
            w, 0.145f, 0.03f, SKIRT, snowMask = 0f, gloss = 0.02f
        )
        // Yan sarkmalar (örtü boyu boyunca).
        val sideBottomY = (mattressY - 0.11f).coerceAtLeast(0.02f)
        b.addBoxFromBase(
            -w * 0.5f + 0.015f, sideBottomY, edgeZ + coverLen * 0.5f,
            0.03f, 0.125f, coverLen, SKIRT, snowMask = 0f, gloss = 0.02f
        )
        b.addBoxFromBase(
            w * 0.5f - 0.015f, sideBottomY, edgeZ + coverLen * 0.5f,
            0.03f, 0.125f, coverLen, SKIRT, snowMask = 0f, gloss = 0.02f
        )
    }
}