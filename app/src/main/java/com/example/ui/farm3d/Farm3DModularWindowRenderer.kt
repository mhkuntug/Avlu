package com.example.ui.farm3d

import com.example.data.model.ModularWindowGeometry
import com.example.data.model.ModularWindowLayout
import com.example.data.model.WindowPanelPose
import com.example.data.model.WindowSpec
import com.example.data.model.WindowType
import kotlin.math.abs

/**
 * Shared 3D renderer for modular windows across all four window types
 * (Casement, Panoramic, Sliding, Folding). Reads every dimension, mullion,
 * rail, hinge pivot, and animated panel pose directly from [ModularWindowGeometry].
 */
object Farm3DModularWindowRenderer {

    private val WOOD_DARK = Rgba.fromHex(0x5E402B)
    private val WOOD_WARM = Rgba.fromHex(0x9A6A42)
    private val CREAM = Rgba.fromHex(0xF5EFE3)
    private val METAL_DARK = Rgba.fromHex(0x3D434A)
    private val METAL_BRASS = Rgba.fromHex(0xD2A94C)

    fun outwardSignForOpening(
        cx: Float,
        cz: Float,
        isHorizontal: Boolean,
        houseOffsetX: Float = Farm3DWorld.activeHouseOffsetX,
        houseOffsetZ: Float = Farm3DWorld.activeHouseOffsetZ
    ): Float {
        val houseMidX = Farm3DWorld.HOUSE_MID_X + houseOffsetX
        val houseMidZ = Farm3DWorld.HOUSE_MID_Z + houseOffsetZ
        return if (isHorizontal) {
            if (cz >= houseMidZ) 1f else -1f
        } else {
            // Remember horizontal=false calls rotateY(-90f), mapping local +Z to world -X.
            if (cx <= houseMidX) 1f else -1f
        }
    }

    /**
     * Renders fixed window outer casing, mullions, tracks, sill, drapes, exterior flowerbox,
     * and optional French balcony railing in a unified local frame on both horizontal and vertical walls.
     */
    fun buildWindowStaticStructure(
        b: Farm3DMeshBuilder,
        cx: Float,
        cz: Float,
        wallBaseY: Float,
        isHorizontal: Boolean,
        wallThickness: Float,
        layout: ModularWindowLayout,
        outwardSign: Float,
        curtainColor: Rgba,
        isSelected: Boolean = false,
        customSpecRaw: String = ""
    ) {
        val cSpec = com.example.data.model.ModelCustomSpec.decode(customSpecRaw)
        val staticOverrides = Farm3DMaterialOverrides.overridesForWindowStatic(cSpec)
        val resolvedCurtain = Farm3DMaterialOverrides.windowCurtainColor(cSpec, curtainColor)
        val frameC = if (isSelected && Farm3DMaterial.WOOD !in staticOverrides) METAL_BRASS else WOOD_DARK
        val sillC = if (isSelected && Farm3DMaterial.WOOD !in staticOverrides) METAL_BRASS else WOOD_WARM
        val winW = layout.outerWidth
        val winH = layout.outerHeight
        val innerW = layout.innerWidth
        val innerH = layout.innerHeight
        val cBar = layout.casingBar
        val casingD = wallThickness + 0.10f
        val interiorSign = -outwardSign

        b.push()
        if (staticOverrides.isNotEmpty()) b.setMaterialOverrides(staticOverrides)
        b.translate(cx, wallBaseY + layout.sillHeight, cz)
        if (!isHorizontal) b.rotateY(-90f)

        // Outer perimeter casing (hollow center)
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addBoxFromBase(0f, 0f, 0f, winW, cBar, casingD, frameC, snowMask = 0f)
        b.addBoxFromBase(0f, winH - cBar, 0f, winW, cBar, casingD, frameC, snowMask = 0f)
        b.addBoxFromBase(-winW * 0.5f + cBar * 0.5f, cBar, 0f, cBar, innerH, casingD, frameC, snowMask = 0f)
        b.addBoxFromBase(winW * 0.5f - cBar * 0.5f, cBar, 0f, cBar, innerH, casingD, frameC, snowMask = 0f)

        // Fixed intermediate vertical mullions between casement pairs or panoramic panes
        val mullionW = (cBar * 0.72f).coerceIn(0.032f, 0.068f)
        val mullionD = (wallThickness * 0.62f).coerceAtLeast(layout.sashDepth + 0.04f)
        for (mx in layout.fixedMullionsX) {
            b.addBoxFromBase(mx, cBar, 0f, mullionW, innerH, mullionD, frameC, snowMask = 0f)
        }

        // Sliding / folding runner tracks inside top & bottom casing
        if (layout.spec.type == WindowType.SLIDING) {
            val trackSpanD = (layout.trackCount - 1) * layout.railPitch + layout.sashDepth + 0.02f
            b.setMaterial(Farm3DMaterial.METAL)
            b.addBoxFromBase(0f, cBar - 0.01f, 0f, innerW, 0.018f, trackSpanD, METAL_DARK, snowMask = 0f, gloss = 0.45f)
            b.addBoxFromBase(0f, winH - cBar - 0.01f, 0f, innerW, 0.018f, trackSpanD, METAL_DARK, snowMask = 0f, gloss = 0.45f)
            for (t in 0 until layout.trackCount) {
                val tz = when (layout.trackCount) {
                    2 -> if (t == 0) -layout.railPitch * 0.5f else layout.railPitch * 0.5f
                    else -> (t - 1) * layout.railPitch
                }
                b.addBoxFromBase(0f, cBar + 0.008f, tz, innerW, 0.012f, 0.014f, METAL_DARK.shade(1.25f), snowMask = 0f, gloss = 0.6f)
            }
        } else if (layout.spec.type == WindowType.FOLDING) {
            b.setMaterial(Farm3DMaterial.METAL)
            b.addBoxFromBase(0f, cBar - 0.005f, 0f, innerW, 0.014f, 0.042f, METAL_DARK, snowMask = 0f, gloss = 0.45f)
            b.addBoxFromBase(0f, winH - cBar - 0.008f, 0f, innerW, 0.014f, 0.042f, METAL_DARK, snowMask = 0f, gloss = 0.45f)
        }

        // Window sill (always keeps realistic wood depth; becomes flush low threshold at floor level)
        if (layout.effectiveSill) {
            if (layout.sillHeight <= 0.08f) {
                b.setMaterial(Farm3DMaterial.METAL)
                b.addBoxFromBase(0f, -0.004f, 0f, winW + 0.06f, 0.020f, wallThickness + 0.06f, METAL_DARK.shade(1.1f), snowMask = 0f, gloss = 0.45f)
            } else {
                b.setMaterial(Farm3DMaterial.WOOD)
                val sillY = maxOf(-0.06f, -layout.sillHeight)
                b.addBoxFromBase(0f, sillY, 0f, winW + 0.17f, 0.08f, wallThickness + 0.24f, sillC, snowMask = 0f)
            }
        }

        // Built-in side curtains on the INTERIOR side of the wall, flanking jambs cleanly above floor
        if (layout.effectiveCurtain) {
            val sideDrapeX = maxOf(winW * 0.52f, winW * 0.5f + 0.12f)
            val interiorZ = interiorSign * (wallThickness * 0.5f + 0.04f)
            val drapeMinY = maxOf(-0.10f, -layout.sillHeight + 0.02f)
            val drapeH = (winH + 0.06f - drapeMinY).coerceAtLeast(0.24f)
            b.setMaterial(Farm3DMaterial.WOOD)
            b.addBoxFromBase(0f, winH + 0.06f, interiorZ, winW + 0.44f, 0.05f, 0.05f, WOOD_DARK, snowMask = 0f)
            b.setMaterial(Farm3DMaterial.FABRIC)
            b.addBoxFromBase(-sideDrapeX, drapeMinY, interiorZ + interiorSign * 0.02f, 0.22f, drapeH, 0.09f, resolvedCurtain, snowMask = 0f)
            b.addBoxFromBase(sideDrapeX, drapeMinY, interiorZ + interiorSign * 0.02f, 0.22f, drapeH, 0.09f, resolvedCurtain, snowMask = 0f)
        }

        // Exterior wooden flowerbox & blooms (clamped above ground, avoids French balcony z-clash)
        if (layout.effectiveFlowerbox) {
            val boxW = (winW - 0.06f).coerceIn(0.32f, 3.6f)
            val boxY = maxOf(-0.26f, -layout.sillHeight + 0.02f)
            val extZ = outwardSign * (wallThickness * 0.5f + if (layout.effectiveFrenchBalcony) 0.24f else 0.16f)
            b.setMaterial(Farm3DMaterial.WOOD)
            b.addBoxFromBase(0f, boxY, extZ, boxW, 0.22f, 0.26f, WOOD_WARM, snowMask = 0.3f)
            val bloomY = boxY + 0.23f
            val clusterCount = kotlin.math.round((boxW / 0.48f).toDouble()).toInt().coerceIn(3, 9)
            val span = (boxW - 0.24f).coerceAtLeast(0.16f)
            for (ci in 0 until clusterCount) {
                val frac = if (clusterCount <= 1) 0.5f else ci.toFloat() / (clusterCount - 1)
                val fx = -span * 0.5f + span * frac
                val (col, mat) = when (ci % 3) {
                    0 -> Rgba.fromHex(0x4E8E46) to Farm3DMaterial.FOLIAGE
                    1 -> Rgba.fromHex(0xE87A88) to Farm3DMaterial.PLAIN
                    else -> Rgba.fromHex(0xF6D356) to Farm3DMaterial.PLAIN
                }
                b.setMaterial(mat)
                b.addStylizedCluster(fx, bloomY + if (ci % 2 == 1) 0.03f else 0f, extZ, 0.18f, 0.12f, 0.14f, col, segments = 6, snowMask = 0f, matId = mat)
            }
        }

        // Optional French balcony wrought-iron guard railing on low-sill exterior openings
        if (layout.effectiveFrenchBalcony) {
            val railH = minOf(0.96f, winH - 0.12f).coerceAtLeast(0.60f)
            val extZ = outwardSign * (wallThickness * 0.5f + 0.12f)
            b.setMaterial(Farm3DMaterial.METAL)
            b.addBoxFromBase(0f, railH, extZ, winW + 0.06f, 0.045f, 0.055f, METAL_DARK, snowMask = 0.2f, gloss = 0.6f)
            b.addBoxFromBase(0f, 0.08f, extZ, winW + 0.06f, 0.035f, 0.04f, METAL_DARK, snowMask = 0f, gloss = 0.5f)
            // Side bracket ties to wall
            b.addBoxFromBase(-winW * 0.5f, railH, outwardSign * (wallThickness * 0.5f + 0.05f), 0.04f, 0.04f, 0.14f, METAL_DARK, snowMask = 0f, gloss = 0.5f)
            b.addBoxFromBase(winW * 0.5f, railH, outwardSign * (wallThickness * 0.5f + 0.05f), 0.04f, 0.04f, 0.14f, METAL_DARK, snowMask = 0f, gloss = 0.5f)
            val barCount = (winW / 0.16f).toInt().coerceIn(3, 24)
            for (bi in 0 until barCount) {
                val frac = if (barCount <= 1) 0.5f else bi.toFloat() / (barCount - 1)
                val bx = -winW * 0.46f + winW * 0.92f * frac
                b.addBoxFromBase(bx, 0.08f, extZ, 0.024f, railH - 0.08f, 0.024f, METAL_DARK, snowMask = 0f, gloss = 0.55f)
            }
        }

        b.pop()
    }

    /**
     * Renders every panel's frame stiles, configurable muntins, realistic fixed-size hinges & handles,
     * and translucent Fresnel [Farm3DMaterial.GLASS] quad inside [glassB].
     */
    fun buildModularWindowPanels(
        b: Farm3DMeshBuilder,
        glassB: Farm3DMeshBuilder,
        cx: Float,
        cz: Float,
        isHorizontal: Boolean,
        layout: ModularWindowLayout,
        isNight: Boolean,
        customSpecRaw: String = ""
    ) {
        val cSpec = com.example.data.model.ModelCustomSpec.decode(customSpecRaw)
        val panelOverrides = Farm3DMaterialOverrides.overridesForWindowPanels(cSpec)
        val glassOverride = Farm3DMaterialOverrides.windowGlassOverride(cSpec)
        val glassC = if (isNight) Rgba(0.68f, 0.80f, 0.94f, 0.28f) else Rgba(0.76f, 0.90f, 0.98f, 0.22f)
        val frameC = CREAM.shade(0.96f)
        val innerH = layout.innerHeight
        val stile = layout.sashStile
        val sashD = layout.sashDepth

        for (pose in layout.panels) {
            renderSinglePanel(
                b = b,
                glassB = glassB,
                cx = cx,
                cz = cz,
                innerBaseY = layout.innerBaseY,
                innerH = innerH,
                isHorizontal = isHorizontal,
                pose = pose,
                stile = stile,
                sashD = sashD,
                horizontalBars = layout.horizontalBars,
                verticalBars = layout.verticalBars,
                windowType = layout.spec.type,
                frameC = frameC,
                glassC = glassC,
                panelOverrides = panelOverrides,
                glassOverride = glassOverride
            )
        }
    }

    private fun renderSinglePanel(
        b: Farm3DMeshBuilder,
        glassB: Farm3DMeshBuilder,
        cx: Float,
        cz: Float,
        innerBaseY: Float,
        innerH: Float,
        isHorizontal: Boolean,
        pose: WindowPanelPose,
        stile: Float,
        sashD: Float,
        horizontalBars: Int,
        verticalBars: Int,
        windowType: WindowType,
        frameC: Rgba,
        glassC: Rgba,
        panelOverrides: Map<Float, MaterialOverride> = emptyMap(),
        glassOverride: MaterialOverride? = null
    ) {
        val pw = pose.spec.width
        val effectiveStile = if (windowType == WindowType.PANORAMIC && pose.spec.isFixed) {
            (stile * 0.65f).coerceAtLeast(0.018f)
        } else {
            stile
        }
        val paneW = (pw - 2f * effectiveStile).coerceAtLeast(0.05f)
        val paneH = (innerH - 2f * effectiveStile).coerceAtLeast(0.05f)
        val dirX = if (pose.spec.isRightAnchored) -1f else 1f
        val xStart = if (pose.spec.isRightAnchored) -pw else 0f
        val xEnd = if (pose.spec.isRightAnchored) 0f else pw
        val midX = (xStart + xEnd) * 0.5f

        fun pushPose(target: Farm3DMeshBuilder) {
            target.push()
            target.translate(cx, innerBaseY, cz)
            if (!isHorizontal) target.rotateY(-90f)
            target.translate(pose.pivotX, 0f, pose.pivotZ)
            if (abs(pose.rotYDeg) > 0.01f) target.rotateY(pose.rotYDeg)
        }

        // Solid frame + muntins + realistic hardware
        pushPose(b)
        if (panelOverrides.isNotEmpty()) b.setMaterialOverrides(panelOverrides)
        b.setMaterial(Farm3DMaterial.PAINTED_WOOD)
        // Bottom & top rails
        b.addBoxFromBase(midX, 0f, 0f, pw, effectiveStile, sashD, frameC, snowMask = 0f)
        b.addBoxFromBase(midX, innerH - effectiveStile, 0f, pw, effectiveStile, sashD, frameC, snowMask = 0f)
        // Left & right vertical stiles
        b.addBoxFromBase(xStart + effectiveStile * 0.5f, effectiveStile, 0f, effectiveStile, paneH, sashD, frameC, snowMask = 0f)
        b.addBoxFromBase(xEnd - effectiveStile * 0.5f, effectiveStile, 0f, effectiveStile, paneH, sashD, frameC, snowMask = 0f)

        // Configurable horizontal & vertical muntin bars (capped at realistic 2.4cm thickness)
        val barThick = (effectiveStile * 0.52f).coerceIn(0.016f, 0.026f)
        val barDepth = (sashD * 0.72f).coerceAtLeast(0.020f)
        if (horizontalBars > 0 && paneH >= 0.36f) {
            for (hi in 1..horizontalBars) {
                val frac = hi.toFloat() / (horizontalBars + 1)
                val by = effectiveStile + paneH * frac - barThick * 0.5f
                b.addBoxFromBase(midX, by, 0f, paneW, barThick, barDepth, frameC, snowMask = 0f)
            }
        }
        if (verticalBars > 0 && paneW >= 0.30f) {
            for (vi in 1..verticalBars) {
                val frac = vi.toFloat() / (verticalBars + 1)
                val bx = xStart + effectiveStile + paneW * frac
                b.addBoxFromBase(bx, effectiveStile, 0f, barThick, paneH, barDepth, frameC, snowMask = 0f)
            }
        }

        // Fixed-proportion hinges (never stretched with window size!)
        if (pose.spec.hasHinges && innerH >= 0.45f) {
            b.setMaterial(Farm3DMaterial.METAL)
            val hingeX = if (pose.spec.isRightAnchored) -0.008f else 0.008f
            val hingeH = 0.075f
            val hingeR = 0.012f
            val lowY = (innerH * 0.18f).coerceIn(0.08f, 0.32f)
            val highY = (innerH * 0.82f - hingeH).coerceAtLeast(lowY + 0.18f)
            b.addCylinder(hingeX, lowY, 0f, hingeR, hingeR, hingeH, METAL_DARK, segments = 6, gloss = 0.7f)
            b.addCylinder(hingeX, highY, 0f, hingeR, hingeR, hingeH, METAL_DARK, segments = 6, gloss = 0.7f)
        }

        // Fixed-proportion handle on movable panel edge (never stretched!)
        if (pose.spec.hasHandle && innerH >= 0.45f) {
            b.setMaterial(Farm3DMaterial.METAL)
            val handleY = if (innerH >= 1.75f) 0.96f else (innerH * 0.46f).coerceIn(0.20f, 1.05f)
            val handleX = when (windowType) {
                WindowType.SLIDING -> {
                    val onRightSide = pose.spec.slideDeltaX < 0f
                    if (onRightSide) pw - effectiveStile * 0.5f else effectiveStile * 0.5f
                }
                else -> {
                    // Casement / panoramic wing / folding leading edge
                    dirX * (pw - effectiveStile * 0.5f)
                }
            }
            val handleLen = if (windowType == WindowType.SLIDING) 0.16f else 0.11f
            val handleColor = if (windowType == WindowType.SLIDING) METAL_DARK else METAL_BRASS
            val handleDepth = if (windowType == WindowType.SLIDING) 0.008f else 0.016f
            val handleClearOff = if (windowType == WindowType.SLIDING) 0.005f else 0.011f
            for (sideZ in listOf(-1f, 1f)) {
                val zOff = sideZ * (sashD * 0.5f + handleClearOff)
                b.addBoxFromBase(handleX, handleY, zOff, 0.020f, handleLen, handleDepth, handleColor, snowMask = 0f, gloss = 0.78f)
            }
        }
        b.pop()

        // Translucent Fresnel GLASS pane in dynamicWaterBatch
        pushPose(glassB)
        if (glassOverride != null) {
            glassB.setMaterialOverrides(mapOf(Farm3DMaterial.GLASS to glassOverride))
        }
        val gx0 = xStart + effectiveStile
        val gx1 = xEnd - effectiveStile
        glassB.addQuad(
            gx0, effectiveStile, 0f,
            gx1, effectiveStile, 0f,
            gx1, innerH - effectiveStile, 0f,
            gx0, innerH - effectiveStile, 0f,
            glassC,
            snowMask = 0f,
            gloss = 0.90f,
            matId = Farm3DMaterial.GLASS
        )
        glassB.pop()
    }
}
