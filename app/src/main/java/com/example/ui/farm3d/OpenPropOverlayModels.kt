package com.example.ui.farm3d

import com.example.data.model.OpenPropKind
import com.example.data.model.OpenPropSpec

/**
 * Yeni Paket Faz 2 — açılabilir cihaz/kapak dinamiklerinin per-frame bindirme çizimi.
 *
 * Hazırlık hatındaki GLB'ler gövde+kapak olarak ayrilmadığı için (plan §9: "önce
 * runtime çözümü"), bu builder statik GLB gövdesinin ÜSTÜNDE açılma anında çizilir:
 *  - koyu "iç mekân" paneli propun ön yüzinin hemen önünde GLB'nin kendi kapalı
 *    kapak yüzeyini örter,
 *  - menteşeli kanat(lar) / fırın kapağı / kutu kapağı / kayan çekmece yüzeyi
 *    [OpenPropSpec] parametreleriyle döner veya kayar,
 *  - lambalarda sıcak ışık küresi çizilir.
 *
 * Local space: origen prop tabanının ortası, +Y yukarı, +Z ön yüz
 * (hazırlık paketlerinin tümünde kapaklar +Z yüzündedir — GLB primitive sınır
 * analizıyla doğrulandı). Boyutlar instance ölçeği ÖNCESİ local birimlerle verilir;
 * çağıran renderer push/translate/rotateY/scale zincirini kurar (buildDynamicPropFx
 * deseni). Kapalı durumda (progress <= 0.004) hiçbir geometri çizilmez — GLB'nin
 * kendi kapalı kapak yüzeyi görünür kalır.
 */
object OpenPropOverlayModels {

    private val INTERIOR = Rgba(0.145f, 0.125f, 0.115f)
    private val HANDLE = Rgba.fromHex(0xC9CDD2)
    private val NEUTRAL_LEAF = Rgba.fromHex(0xD9C7B2)
    private val GLOW_NIGHT = Rgba.fromHex(0xFFE184)
    private val GLOW_DAY = Rgba.fromHex(0xF6E8BE)

    /**
     * [widthM]/[heightM]/[depthM] prop gövdesinin local boyutları (instance ölçeği
     * uygulanmamış). [leafTintHex] katalog tonu (yoksa nötr ahşap tonu).
     */
    fun buildOverlay(
        b: Farm3DMeshBuilder,
        spec: OpenPropSpec,
        openProgress: Float,
        widthM: Float,
        heightM: Float,
        depthM: Float,
        leafTintHex: Long? = null,
        isNight: Boolean = false
    ) {
        val p = openProgress.coerceIn(0f, 1f)
        if (p <= 0.004f) return
        val leaf = leafTintHex?.let { Rgba.fromHex(it) } ?: NEUTRAL_LEAF
        when (spec.kind) {
            OpenPropKind.DOOR -> buildDoorOverlay(b, spec, p, widthM, heightM, depthM, leaf)
            OpenPropKind.OVEN_DOOR -> buildOvenDoorOverlay(b, spec, p, widthM, heightM, depthM, leaf)
            OpenPropKind.LID -> buildLidOverlay(b, spec, p, widthM, heightM, depthM, leaf)
            OpenPropKind.DRAWER -> buildDrawerOverlay(b, spec, p, widthM, heightM, depthM, leaf)
            OpenPropKind.LAMP -> buildLampGlow(b, spec, p, heightM, isNight)
            OpenPropKind.CURTAIN -> Unit // perdeler renderer'da per-frame GLB yeniden çizimiyle
        }
    }

    private fun addInteriorPanel(
        b: Farm3DMeshBuilder,
        areaW: Float,
        areaH: Float,
        baseY: Float,
        frontZ: Float
    ) {
        b.setMaterial(Farm3DMaterial.PLAIN)
        b.addBoxFromBase(0f, baseY, frontZ + 0.012f, areaW, areaH, 0.024f, INTERIOR, snowMask = 0f, gloss = 0.02f)
    }

    private fun buildDoorOverlay(
        b: Farm3DMeshBuilder,
        spec: OpenPropSpec,
        p: Float,
        widthM: Float,
        heightM: Float,
        depthM: Float,
        leaf: Rgba
    ) {
        val areaW = (widthM * spec.widthFrac).coerceAtLeast(0.1f)
        val areaH = (heightM * spec.heightFrac).coerceAtLeast(0.1f)
        val baseY = heightM * spec.yBaseFrac
        val frontZ = depthM * 0.5f
        addInteriorPanel(b, areaW, areaH, baseY, frontZ)
        val deg = p * spec.swingDeg
        val leafT = 0.05f
        if (spec.leaves >= 2) {
            val halfW = (areaW * 0.5f - 0.014f).coerceAtLeast(0.06f)
            // Sol kanat: dış kenar menteşe, rotateY(-deg) +X'ten dışarı (+Z) süpürür
            b.setMaterial(Farm3DMaterial.METAL)
            b.push()
            b.translate(-areaW * 0.5f, baseY, frontZ + 0.02f)
            b.rotateY(-deg)
            b.addRoundedBoxFromBase(halfW * 0.5f, 0f, 0f, halfW, areaH, leafT, leaf.shade(1.0f), bevel = 0.018f, snowMask = 0f, gloss = 0.35f)
            b.addBoxFromBase(halfW - 0.05f, areaH * 0.52f, leafT * 0.5f + 0.02f, 0.035f, (areaH * 0.26f).coerceAtLeast(0.08f), 0.05f, HANDLE, snowMask = 0f, gloss = 0.78f, matId = Farm3DMaterial.METAL_POLISHED)
            b.pop()
            // Sağ kanat: dış kenar menteşe, rotateY(+deg) -X'ten dışarı süpürür
            b.push()
            b.translate(areaW * 0.5f, baseY, frontZ + 0.02f)
            b.rotateY(deg)
            b.addRoundedBoxFromBase(-halfW * 0.5f, 0f, 0f, halfW, areaH, leafT, leaf.shade(0.98f), bevel = 0.018f, snowMask = 0f, gloss = 0.35f)
            b.addBoxFromBase(-(halfW - 0.05f), areaH * 0.52f, leafT * 0.5f + 0.02f, 0.035f, (areaH * 0.26f).coerceAtLeast(0.08f), 0.05f, HANDLE, snowMask = 0f, gloss = 0.78f, matId = Farm3DMaterial.METAL_POLISHED)
            b.pop()
        } else if (spec.hingeRight) {
            // Sağ menteşe (mikrodalga): panel -X'ten uzanır, rotateY(+deg) dışarı süpürür
            b.setMaterial(Farm3DMaterial.METAL)
            b.push()
            b.translate(areaW * 0.5f, baseY, frontZ + 0.02f)
            b.rotateY(deg)
            val w = (areaW - 0.02f).coerceAtLeast(0.06f)
            b.addRoundedBoxFromBase(-w * 0.5f, 0f, 0f, w, areaH, leafT, leaf.shade(1.0f), bevel = 0.018f, snowMask = 0f, gloss = 0.35f)
            b.addBoxFromBase(-(w - 0.05f), areaH * 0.52f, leafT * 0.5f + 0.02f, 0.035f, (areaH * 0.26f).coerceAtLeast(0.08f), 0.05f, HANDLE, snowMask = 0f, gloss = 0.78f, matId = Farm3DMaterial.METAL_POLISHED)
            b.pop()
        } else {
            // Sol menteşe (retro_fridge deseni): panel +X'ten uzanır, rotateY(-deg) dışarı süpürür
            b.setMaterial(Farm3DMaterial.METAL)
            b.push()
            b.translate(-areaW * 0.5f, baseY, frontZ + 0.02f)
            b.rotateY(-deg)
            val w = (areaW - 0.02f).coerceAtLeast(0.06f)
            b.addRoundedBoxFromBase(w * 0.5f, 0f, 0f, w, areaH, leafT, leaf.shade(1.0f), bevel = 0.018f, snowMask = 0f, gloss = 0.35f)
            b.addBoxFromBase(w - 0.05f, areaH * 0.52f, leafT * 0.5f + 0.02f, 0.035f, (areaH * 0.26f).coerceAtLeast(0.08f), 0.05f, HANDLE, snowMask = 0f, gloss = 0.78f, matId = Farm3DMaterial.METAL_POLISHED)
            b.pop()
        }
    }

    private fun buildOvenDoorOverlay(
        b: Farm3DMeshBuilder,
        spec: OpenPropSpec,
        p: Float,
        widthM: Float,
        heightM: Float,
        depthM: Float,
        leaf: Rgba
    ) {
        val areaW = (widthM * spec.widthFrac).coerceAtLeast(0.1f)
        val areaH = (heightM * spec.heightFrac).coerceAtLeast(0.08f)
        val baseY = heightM * spec.yBaseFrac
        val frontZ = depthM * 0.5f
        addInteriorPanel(b, areaW, areaH, baseY, frontZ)
        val deg = p * spec.swingDeg
        // Alt menteşe: rotateX(+deg) panelin +Y uzantısını +Z'ye (dışarı/aşağı) yatırır
        b.setMaterial(Farm3DMaterial.METAL)
        b.push()
        b.translate(0f, baseY, frontZ + 0.02f)
        b.rotateX(deg)
        val w = (areaW - 0.02f).coerceAtLeast(0.06f)
        b.addRoundedBoxFromBase(0f, 0f, 0f, w, areaH, 0.05f, leaf.shade(0.96f), bevel = 0.016f, snowMask = 0f, gloss = 0.4f)
        // Fırın camı (koyu panel) + serbest kenar tutamağı
        b.setMaterial(Farm3DMaterial.PLAIN)
        b.addBoxFromBase(0f, areaH * 0.18f, 0.03f, w * 0.72f, areaH * 0.55f, 0.012f, INTERIOR.shade(1.6f), snowMask = 0f, gloss = 0.5f)
        b.setMaterial(Farm3DMaterial.METAL)
        b.addBoxFromBase(0f, areaH - 0.055f, 0.045f, w * 0.74f, 0.035f, 0.05f, HANDLE, snowMask = 0f, gloss = 0.78f, matId = Farm3DMaterial.METAL_POLISHED)
        b.pop()
    }

    private fun buildLidOverlay(
        b: Farm3DMeshBuilder,
        spec: OpenPropSpec,
        p: Float,
        widthM: Float,
        heightM: Float,
        depthM: Float,
        leaf: Rgba
    ) {
        val lidW = (widthM * spec.widthFrac).coerceAtLeast(0.1f)
        val lidD = (depthM * spec.depthFrac).coerceAtLeast(0.1f)
        val lidY = heightM * spec.yBaseFrac
        val lidT = (heightM * spec.heightFrac).coerceAtLeast(0.03f)
        // İç mekân koyu plakası GLB kapağını yukarıdan örter
        b.setMaterial(Farm3DMaterial.PLAIN)
        b.addBoxFromBase(0f, lidY - 0.01f, 0f, lidW, lidT + 0.02f, lidD, INTERIOR, snowMask = 0f, gloss = 0.02f)
        // Kapak: arka kenar menteşesi, rotateX(-deg) +Z uzantısını +Y'ye (yukarı-geriye) yatıtır
        b.setMaterial(Farm3DMaterial.METAL)
        b.push()
        b.translate(0f, lidY, -lidD * 0.5f)
        b.rotateX(-p * spec.swingDeg)
        b.addRoundedBoxFromBase(0f, 0f, lidD * 0.5f, lidW, lidT, lidD, leaf.shade(1.02f), bevel = 0.02f, snowMask = 0f, gloss = 0.4f)
        b.addBoxFromBase(0f, lidT, lidD - 0.07f, lidW * 0.42f, 0.03f, 0.045f, HANDLE, snowMask = 0f, gloss = 0.78f, matId = Farm3DMaterial.METAL_POLISHED)
        b.pop()
    }

    private fun buildDrawerOverlay(
        b: Farm3DMeshBuilder,
        spec: OpenPropSpec,
        p: Float,
        widthM: Float,
        heightM: Float,
        depthM: Float,
        leaf: Rgba
    ) {
        val areaW = (widthM * spec.widthFrac).coerceAtLeast(0.1f)
        val areaH = (heightM * spec.heightFrac).coerceAtLeast(0.06f)
        val baseY = heightM * spec.yBaseFrac
        val frontZ = depthM * 0.5f
        addInteriorPanel(b, areaW, areaH, baseY, frontZ)
        // Çekmece yüzeyi öne kayar (dönmez)
        val slide = p * depthM * spec.slideFrac
        val dz = frontZ + 0.035f + slide
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addRoundedBoxFromBase(0f, baseY, dz, (areaW - 0.02f).coerceAtLeast(0.06f), areaH, 0.055f, leaf.shade(1.0f), bevel = 0.015f, snowMask = 0f, gloss = 0.25f)
        b.setMaterial(Farm3DMaterial.METAL)
        b.addBoxFromBase(0f, baseY + areaH * 0.42f, dz + 0.05f, (areaW * 0.55f).coerceAtLeast(0.08f), 0.035f, 0.045f, HANDLE, snowMask = 0f, gloss = 0.78f, matId = Farm3DMaterial.METAL_POLISHED)
    }

    private fun buildLampGlow(
        b: Farm3DMeshBuilder,
        spec: OpenPropSpec,
        p: Float,
        heightM: Float,
        isNight: Boolean
    ) {
        val r = (spec.glowRadius * (0.45f + 0.55f * p)).coerceAtLeast(0.03f)
        val y = heightM * spec.glowHeightFrac
        val color = if (isNight) GLOW_NIGHT else GLOW_DAY
        b.setMaterial(Farm3DMaterial.PLAIN)
        b.addEllipsoid(0f, y, 0f, r, r * 1.15f, r, color, stacks = 5, slices = 8, gloss = 0.6f)
    }
}