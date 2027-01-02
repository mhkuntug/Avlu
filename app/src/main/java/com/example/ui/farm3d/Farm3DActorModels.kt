package com.example.ui.farm3d

import com.example.data.model.FarmLifeCatalog
import com.example.data.model.GardenPet
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Realistic, proportionally accurate articulated 3D human characters (~6.5 heads tall, ~1.74m)
 * and 5 anatomically proportioned farm animal species (horse, dog, cat, chicken, sheep).
 *
 * Human vertical proportions (hip = 0.86m, 49% legs / 32% torso+neck / 14.5% head):
 * - Ground -> Ankle (0.075) -> Knee (0.45) -> Hip (0.86)
 * - Hip (0.86) -> Waist (1.03) -> Chest/Shoulder (1.37) -> Neck top (1.46) -> Crown (1.72)
 * - Periodic eye blink, subtle chest breathing, smooth stand-up/exit transitions,
 *   and recalibrated furniture contact heights for bed, sofa, bathtub, toilet, bench, and horse.
 */
object Farm3DActorModels {

    private data class OutfitPalette(
        val skin: Rgba,
        val hair: Rgba,
        val shirt: Rgba,
        val pants: Rgba,
        val hat: Rgba?,
        val hatRibbon: Rgba,
        val hatStyle: String // "straw", "cowboy", "nightcap", "beanie", "none"
    )

    private fun paletteFor(avatarId: String): OutfitPalette = when (avatarId) {
        "cow_girl" -> OutfitPalette(
            skin = Rgba.fromHex(0xF1C8A8),
            hair = Rgba.fromHex(0x5E3624),
            shirt = Rgba.fromHex(0xCE6454),
            pants = Rgba.fromHex(0x47688D),
            hat = Rgba.fromHex(0x8D5E3B),
            hatRibbon = Rgba.fromHex(0x3E2519),
            hatStyle = "cowboy"
        )
        "messy_girl" -> OutfitPalette(
            skin = Rgba.fromHex(0xF3CEB0),
            hair = Rgba.fromHex(0x422F27),
            shirt = Rgba.fromHex(0xBE8F80),
            pants = Rgba.fromHex(0x55596B),
            hat = null,
            hatRibbon = Rgba.fromHex(0xD87D82),
            hatStyle = "none"
        )
        "cow_boy" -> OutfitPalette(
            skin = Rgba.fromHex(0xE8BA94),
            hair = Rgba.fromHex(0x4A2E20),
            shirt = Rgba.fromHex(0xA6513D),
            pants = Rgba.fromHex(0x3D5875),
            hat = Rgba.fromHex(0x6E472C),
            hatRibbon = Rgba.fromHex(0x301E13),
            hatStyle = "cowboy"
        )
        "messy_boy" -> OutfitPalette(
            skin = Rgba.fromHex(0xE8BF9C),
            hair = Rgba.fromHex(0x332A26),
            shirt = Rgba.fromHex(0x5D7B59),
            pants = Rgba.fromHex(0x464C5A),
            hat = null,
            hatRibbon = Rgba.fromHex(0x52735D),
            hatStyle = "none"
        )
        "farm_boy" -> OutfitPalette(
            skin = Rgba.fromHex(0xECC29E),
            hair = Rgba.fromHex(0x633F2A),
            shirt = Rgba.fromHex(0xEBE0C8),
            pants = Rgba.fromHex(0x4C795E),
            hat = Rgba.fromHex(0xDEC074),
            hatRibbon = Rgba.fromHex(0x984F3D),
            hatStyle = "straw"
        )
        else -> OutfitPalette( // farm_girl
            skin = Rgba.fromHex(0xF2CCAE),
            hair = Rgba.fromHex(0x73412B),
            shirt = Rgba.fromHex(0xF4EADA),
            pants = Rgba.fromHex(0x5B8C63),
            hat = Rgba.fromHex(0xE2C47C),
            hatRibbon = Rgba.fromHex(0xC96454),
            hatStyle = "straw"
        )
    }

    private fun smoothStep(edge0: Float, edge1: Float, x: Float): Float {
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    fun buildAvatar(
        b: Farm3DMeshBuilder,
        wx: Float,
        wy: Float,
        wz: Float,
        yawDeg: Float,
        avatarId: String,
        action: String,
        animTime: Float,
        isMoving: Boolean,
        outfitTop: String = "",
        outfitBottom: String = "",
        outfitHat: String = "",
        outfitShoes: String = "",
        isShivering: Boolean = false,
        isRidingHorse: Boolean = false,
        hasTvRemote: Boolean = false,
        isPushingWheelbarrow: Boolean = false,
        carriedLogsCount: Int = 0,
        hasWaterBucket: Boolean = false,
        actionPhase01: Float = 0.5f,
        onRightHandResolved: ((Vec3) -> Unit)? = null
    ) {
        val base = paletteFor(avatarId)
        val topItem = if (outfitTop.isNotBlank()) com.example.data.model.WardrobeCatalog.byId(outfitTop) else null
        val botItem = if (outfitBottom.isNotBlank()) com.example.data.model.WardrobeCatalog.byId(outfitBottom) else null
        val hatItem = if (outfitHat.isNotBlank()) com.example.data.model.WardrobeCatalog.byId(outfitHat) else null
        val shoeItem = if (outfitShoes.isNotBlank()) com.example.data.model.WardrobeCatalog.byId(outfitShoes) else null
        val p = base.copy(
            shirt = topItem?.let { Rgba.fromHex(it.colorHex) } ?: base.shirt,
            pants = botItem?.let { Rgba.fromHex(it.colorHex) } ?: base.pants,
            hat = when {
                outfitHat == "hat_none" -> null
                hatItem != null -> Rgba.fromHex(hatItem.colorHex)
                else -> base.hat
            },
            hatStyle = when {
                outfitHat == "hat_none" -> "none"
                hatItem != null -> hatItem.styleKey
                else -> base.hatStyle
            }
        )
        val bootBaseColor = shoeItem?.let { Rgba.fromHex(it.colorHex) } ?: Rgba.fromHex(0x4E3324)

        val effectiveAction = when {
            isRidingHorse -> "ride_horse"
            isPushingWheelbarrow && !isMoving && action == "idle" -> "push_wheelbarrow"
            isMoving && action !in listOf("get_up_bed", "step_out_tub", "stand_up_seat", "pull_quilt", "pull_blanket", "stair_climb_up", "stair_climb_down", "ladder_climb") -> "walk"
            else -> action
        }
        val isBathing = effectiveAction == "bath" || effectiveAction == "step_out_tub"
        val isFemale = avatarId.endsWith("_girl")
        val shiverShake = if (isShivering && !isMoving && !isBathing) sin(animTime * 34f) * 3.0f else 0f
        val breath = sin(animTime * 2.15f)
        val blinkPhase = animTime % 4.3f
        val isBlinking = effectiveAction == "sleep" || effectiveAction == "bath" ||
            (blinkPhase > 4.10f && blinkPhase < 4.26f)

        var bodyBob = 0f
        var bodyPitch = 0f
        var bodyTwist = 0f
        var hipOffsetY = 0f

        var lThighPitch = 0f; var lKneeBend = 0f
        var rThighPitch = 0f; var rKneeBend = 0f
        var lArmPitch = 0f; var lElbowBend = -10f
        var rArmPitch = 0f; var rElbowBend = -10f
        var lArmRoll = 0f; var rArmRoll = 0f
        var rArmYaw = 0f; var lArmYaw = 0f

        var headYaw = 0f; var headPitch = 0f
        var heldProp = "none"
        var leftHeldProp = "none"
        var lieDown = false
        var liePitchDeg = -90f
        var lieZOffset = 0.04f
        var lieYOffset = 0.72f

        when (effectiveAction) {
            "walk" -> {
                val ph = animTime * 8.4f
                val s = sin(ph)
                val c = cos(ph)
                bodyBob = abs(s) * 0.042f
                bodyPitch = 3.5f
                bodyTwist = s * 6.5f
                lThighPitch = s * 28f
                rThighPitch = -s * 28f
                lKneeBend = maxOf(0f, -c) * 42f + 4f
                rKneeBend = maxOf(0f, c) * 42f + 4f
                if (isPushingWheelbarrow) {
                    lArmPitch = -56f + s * 4f; rArmPitch = -56f - s * 4f
                    lElbowBend = -24f; rElbowBend = -24f
                    bodyPitch = 9f
                } else {
                    lArmPitch = -s * 24f; rArmPitch = s * 24f
                    lElbowBend = -14f - maxOf(0f, s) * 18f
                    rElbowBend = -14f - maxOf(0f, -s) * 18f
                }
                headYaw = -bodyTwist * 0.5f
            }
            "stair_climb_up" -> {
                val ph = animTime * 7.6f
                val s = sin(ph)
                val c = cos(ph)
                bodyBob = abs(s) * 0.048f
                bodyPitch = 14f
                bodyTwist = s * 5f
                lThighPitch = -22f - maxOf(0f, s) * 38f + maxOf(0f, -s) * 14f
                rThighPitch = -22f - maxOf(0f, -s) * 38f + maxOf(0f, s) * 14f
                lKneeBend = 28f + maxOf(0f, s) * 44f
                rKneeBend = 28f + maxOf(0f, -s) * 44f
                lArmPitch = -32f + s * 24f; rArmPitch = -32f - s * 24f
                lElbowBend = -28f - maxOf(0f, -c) * 16f
                rElbowBend = -28f - maxOf(0f, c) * 16f
                headPitch = -10f
            }
            "stair_climb_down" -> {
                val ph = animTime * 7.2f
                val s = sin(ph)
                bodyBob = abs(s) * 0.036f
                bodyPitch = -4f
                bodyTwist = s * 4.5f
                lThighPitch = s * 20f - 8f
                rThighPitch = -s * 20f - 8f
                lKneeBend = 22f + maxOf(0f, s) * 28f
                rKneeBend = 22f + maxOf(0f, -s) * 28f
                lArmPitch = -18f - s * 18f; rArmPitch = -18f + s * 18f
                lElbowBend = -22f; rElbowBend = -22f
                headPitch = 16f
            }
            "ladder_climb" -> {
                val ph = animTime * 6.8f
                val s = sin(ph)
                bodyBob = abs(s) * 0.03f
                bodyPitch = 8f
                bodyTwist = s * 4f
                // Alternating high knee step matching rung spacing
                lThighPitch = -34f - maxOf(0f, s) * 42f
                rThighPitch = -34f - maxOf(0f, -s) * 42f
                lKneeBend = 48f + maxOf(0f, s) * 42f
                rKneeBend = 48f + maxOf(0f, -s) * 42f
                // Alternating overhead hand reach gripping ladder rungs
                lArmPitch = -120f - s * 34f
                rArmPitch = -120f + s * 34f
                lElbowBend = -42f + s * 20f
                rElbowBend = -42f - s * 20f
                lArmRoll = 8f; rArmRoll = -8f
                headPitch = -22f
            }
            "get_up_bed" -> {
                // Smoothly sit up from pillow -> swing torso upright -> rise off mattress edge
                val u = smoothStep(0f, 1f, actionPhase01)
                lieDown = true
                liePitchDeg = -90f + u * 86f
                lieZOffset = 0.04f + u * 0.36f
                lieYOffset = 0.72f - u * 0.42f
                hipOffsetY = 0f
                lThighPitch = -u * 55f; rThighPitch = -u * 55f
                lKneeBend = u * 68f; rKneeBend = u * 68f
                bodyPitch = 14f * sin(u * PI.toFloat())
                lArmPitch = -35f * (1f - u) - 18f * u; lElbowBend = -38f
                rArmPitch = -35f * (1f - u) - 18f * u; rElbowBend = -38f
                headPitch = 12f * (1f - u)
            }
            "stand_up_seat" -> {
                // Forward momentum push-off from sofa/bench/toilet/gazebo into full standing posture
                val u = smoothStep(0f, 1f, actionPhase01)
                val lean = sin(u * PI.toFloat())
                hipOffsetY = -0.26f * (1f - u)
                bodyPitch = lean * 24f
                lThighPitch = -86f * (1f - u); lKneeBend = 90f * (1f - u)
                rThighPitch = -86f * (1f - u); rKneeBend = 90f * (1f - u)
                lArmPitch = -24f - lean * 20f; lElbowBend = -36f * (1f - u) - 14f * u
                rArmPitch = -24f - lean * 20f; rElbowBend = -36f * (1f - u) - 14f * u
                headPitch = 6f * lean
            }
            "step_out_tub" -> {
                // Lift out of tub water onto rim & step smoothly onto bathroom floor
                val u = smoothStep(0f, 1f, actionPhase01)
                val stepArc = sin(u * PI.toFloat())
                hipOffsetY = -0.58f * (1f - u) + stepArc * 0.14f
                bodyPitch = 16f * stepArc
                lThighPitch = -84f * (1f - u) - 34f * stepArc
                lKneeBend = 26f * (1f - u) + 38f * stepArc
                rThighPitch = -84f * (1f - u)
                rKneeBend = 26f * (1f - u)
                lArmPitch = -34f - 18f * stepArc; lElbowBend = -28f
                rArmPitch = -34f - 18f * stepArc; rElbowBend = -28f
            }
            "pull_quilt" -> {
                // Reach toward the foot of the bed, grip quilt cuff, lean & pull cleanly up to chest
                val u = smoothStep(0f, 1f, actionPhase01)
                val reach = sin(u * PI.toFloat())
                lieDown = true
                liePitchDeg = -86f + reach * 16f
                lieZOffset = 0.04f + reach * 0.08f
                lieYOffset = 0.62f + reach * 0.06f
                bodyPitch = reach * 14f
                lArmPitch = -30f - reach * 68f; lElbowBend = -34f + reach * 22f
                rArmPitch = -30f - reach * 68f; rElbowBend = -34f + reach * 22f
                lArmRoll = 8f * reach; rArmRoll = -8f * reach
                headPitch = 16f * reach
            }
            "pull_blanket" -> {
                // Lean forward on sofa, grab throw blanket edge, pull smoothly across lap
                val u = smoothStep(0f, 1f, actionPhase01)
                val reach = sin(u * PI.toFloat())
                hipOffsetY = -0.29f
                bodyPitch = 28f * reach
                lThighPitch = -88f; lKneeBend = 90f; rThighPitch = -88f; rKneeBend = 90f
                lArmPitch = -26f - reach * 58f; lElbowBend = -40f + reach * 26f
                rArmPitch = -26f - reach * 58f; rElbowBend = -40f + reach * 26f
                lArmRoll = 12f * reach; rArmRoll = -6f * reach
                headPitch = 12f * reach
            }
            "dig" -> {
                val cyc = (animTime * 0.92f) % 1.0f
                when {
                    cyc < 0.48f -> {
                        val u = smoothStep(0f, 0.48f, cyc)
                        bodyPitch = 12f - u * 24f; bodyTwist = u * 16f
                        hipOffsetY = -0.02f * (1f - u)
                        lThighPitch = -14f; lKneeBend = 18f
                        rThighPitch = 12f; rKneeBend = 12f
                        rArmPitch = -66f - u * 96f; rElbowBend = -36f - u * 22f
                        lArmPitch = -62f - u * 86f; lElbowBend = -30f - u * 18f
                        rArmRoll = -9f; lArmRoll = 14f; headPitch = -8f * u
                    }
                    cyc < 0.64f -> {
                        val u = ((cyc - 0.48f) / 0.16f).coerceIn(0f, 1f)
                        val strike = u * u * u
                        bodyPitch = -12f + strike * 44f; bodyTwist = 16f - strike * 26f
                        hipOffsetY = -strike * 0.11f
                        lThighPitch = -14f - strike * 20f; lKneeBend = 18f + strike * 26f
                        rThighPitch = 12f + strike * 6f; rKneeBend = 12f + strike * 18f
                        rArmPitch = -162f + strike * 110f; rElbowBend = -58f + strike * 44f
                        lArmPitch = -148f + strike * 94f; lElbowBend = -48f + strike * 32f
                        rArmRoll = -9f + strike * 5f; lArmRoll = 14f - strike * 5f
                        headPitch = -8f + strike * 20f
                    }
                    else -> {
                        val u = smoothStep(0.64f, 1.0f, cyc)
                        val recoil = sin(u * PI.toFloat()) * 0.035f
                        bodyPitch = 32f - u * 20f; bodyTwist = -10f + u * 10f
                        hipOffsetY = -0.11f + u * 0.09f - recoil
                        lThighPitch = -34f + u * 20f; lKneeBend = 44f - u * 26f
                        rThighPitch = 18f - u * 6f; rKneeBend = 30f - u * 18f
                        rArmPitch = -52f - u * 14f; rElbowBend = -14f - u * 22f
                        lArmPitch = -54f - u * 8f; lElbowBend = -16f - u * 14f
                        rArmRoll = -4f - u * 5f; lArmRoll = 9f + u * 5f
                        headPitch = 12f - u * 12f
                    }
                }
                heldProp = "pickaxe"
            }
            "rake" -> {
                val cyc = (animTime * 0.88f) % 1.0f
                val reach: Float; val drop: Float
                when {
                    cyc < 0.25f -> { val u = smoothStep(0f, 0.25f, cyc); reach = -1f + u * 2f; drop = 0.0f }
                    cyc < 0.40f -> { val u = smoothStep(0.25f, 0.40f, cyc); reach = 1f; drop = u }
                    cyc < 0.82f -> { val u = smoothStep(0.40f, 0.82f, cyc); reach = 1f - u * 2f; drop = 1f }
                    else -> { val u = smoothStep(0.82f, 1.0f, cyc); reach = -1f; drop = 1f - u }
                }
                bodyPitch = 18f + reach * 8f - drop * 3f; bodyTwist = -reach * 9f
                hipOffsetY = -0.05f - drop * 0.03f
                lThighPitch = -14f; lKneeBend = 18f; rThighPitch = 10f; rKneeBend = 14f
                rArmPitch = -80f - reach * 16f + drop * 14f; rElbowBend = -22f - (1f - reach) * 18f
                lArmPitch = -72f - reach * 14f + drop * 12f; lElbowBend = -26f - (1f - reach) * 16f
                lArmRoll = 16f; rArmRoll = -8f; headPitch = 10f + drop * 4f
                heldProp = "rake"
            }
            "chop_tree" -> {
                val cyc = (animTime * 1.12f) % 1.0f
                val swing = treeChopSweep(cyc)
                val strike = when {
                    cyc < 0.45f -> 0f
                    cyc < 0.65f -> ((cyc - 0.45f) / 0.20f).coerceIn(0f, 1f)
                    else -> (1f - (cyc - 0.65f) / 0.35f).coerceIn(0f, 1f)
                }
                bodyPitch = 6f + strike * 16f - (1f - strike) * 4f
                bodyTwist = swing * 0.65f
                rArmYaw = swing * 0.72f
                lArmYaw = swing * 0.48f
                rArmPitch = -114f + strike * 56f
                rElbowBend = -36f + strike * 20f
                lArmPitch = -102f + strike * 46f
                lElbowBend = -32f + strike * 16f
                rArmRoll = -10f; lArmRoll = 18f
                hipOffsetY = -strike * 0.05f
                lThighPitch = -12f; lKneeBend = 15f; rKneeBend = 12f
                headYaw = -bodyTwist * 0.60f
                headPitch = 4f + strike * 8f
                heldProp = "axe"
            }
            "chop_fallen_tree" -> {
                val cyc = (animTime * 1.15f) % 1.0f
                val (lift, strike) = when {
                    cyc < 0.42f -> (cyc / 0.42f) to 0f
                    cyc < 0.60f -> {
                        val u = ((cyc - 0.42f) / 0.18f).coerceIn(0f, 1f)
                        (1f - u) to (u * u)
                    }
                    else -> {
                        val u = ((cyc - 0.60f) / 0.40f).coerceIn(0f, 1f)
                        0f to (1f - u)
                    }
                }
                bodyPitch = 14f - lift * 12f + strike * 26f
                bodyTwist = 0f
                rArmYaw = 0f
                lArmYaw = 0f
                rArmPitch = -92f - lift * 76f + strike * 98f
                rElbowBend = -22f - lift * 18f + strike * 18f
                lArmPitch = -88f - lift * 72f + strike * 94f
                lElbowBend = -20f - lift * 16f + strike * 16f
                rArmRoll = -4f; lArmRoll = 4f
                hipOffsetY = -strike * 0.08f
                lThighPitch = -18f; lKneeBend = 24f; rThighPitch = 8f; rKneeBend = 18f
                headYaw = 0f
                headPitch = 16f + strike * 14f
                heldProp = "axe"
            }
            "chop" -> {
                // 3-phase weighted axe chop (wind-up -> explosive strike -> recoil)
                val cyc = (animTime * 1.12f) % 1.0f
                when {
                    cyc < 0.45f -> {
                        val u = smoothStep(0f, 0.45f, cyc)
                        bodyPitch = 6f - u * 16f; bodyTwist = -12f + u * 34f
                        rArmPitch = -74f - u * 84f; rElbowBend = -28f - u * 20f
                        lArmPitch = -66f - u * 72f; lElbowBend = -24f - u * 18f
                        rArmRoll = -12f; lArmRoll = 18f; headPitch = -6f * u
                    }
                    cyc < 0.62f -> {
                        val u = ((cyc - 0.45f) / 0.17f).coerceIn(0f, 1f)
                        val strike = u * u * u
                        bodyPitch = -10f + strike * 36f; bodyTwist = 22f - strike * 40f
                        hipOffsetY = -strike * 0.08f
                        lThighPitch = -12f; lKneeBend = 14f + strike * 16f
                        rArmPitch = -158f + strike * 108f; rElbowBend = -48f + strike * 34f
                        lArmPitch = -138f + strike * 88f; lElbowBend = -42f + strike * 26f
                        headPitch = -6f + strike * 16f
                    }
                    else -> {
                        val u = smoothStep(0.62f, 1.0f, cyc)
                        bodyPitch = 26f - u * 20f; bodyTwist = -18f + u * 6f
                        hipOffsetY = -0.08f * (1f - u)
                        rArmPitch = -50f - u * 24f; rElbowBend = -14f - u * 14f
                        lArmPitch = -50f - u * 16f; lElbowBend = -16f - u * 8f
                        headPitch = 10f - u * 10f
                    }
                }
                heldProp = "axe"
            }
            "water" -> {
                val pour = sin(animTime * 4.2f)
                bodyPitch = 12f + pour * 3f
                lThighPitch = -8f; lKneeBend = 10f
                rArmPitch = -62f + pour * 6f; rElbowBend = -24f
                lArmPitch = -22f; lElbowBend = -20f; headPitch = 10f
                heldProp = "watering_can"
            }
            "plant", "plant_tree" -> {
                val bob = sin(animTime * 5.0f)
                hipOffsetY = -0.36f
                lThighPitch = -66f; lKneeBend = 86f; rThighPitch = -58f; rKneeBend = 78f
                bodyPitch = 26f
                rArmPitch = -52f + bob * 14f; rElbowBend = -26f
                lArmPitch = -42f; lElbowBend = -22f; headPitch = 14f
                heldProp = "seed_pouch"
            }
            "harvest", "harvest_tree" -> {
                val reach = sin(animTime * 5.4f)
                val high = effectiveAction == "harvest_tree"
                rArmPitch = if (high) -140f + reach * 16f else -60f + reach * 20f
                rElbowBend = if (high) -16f - abs(reach) * 14f else -28f
                lArmPitch = if (high) -122f - reach * 14f else -44f; lElbowBend = -24f
                bodyPitch = if (high) -6f else 18f
                bodyBob = abs(reach) * 0.032f
                headPitch = if (high) -12f else 10f
            }
            "sweep", "clean_mess" -> {
                val sw = sin(animTime * 5.8f)
                bodyTwist = sw * 18f; bodyPitch = 14f; hipOffsetY = -0.04f
                lThighPitch = -10f; lKneeBend = 12f; rThighPitch = 8f; rKneeBend = 10f
                rArmPitch = -50f + abs(sw) * 8f; rElbowBend = -22f
                lArmPitch = -54f; lElbowBend = -28f
                rArmRoll = sw * 15f - 6f; lArmRoll = sw * 15f + 12f; headPitch = 12f
                heldProp = "broom"
            }
            // Recalibrated realistic seat heights (hipOffsetY relative to 0.86m standing hip)
            "sit_sofa", "cozy_tv" -> {
                hipOffsetY = -0.29f
                lThighPitch = -88f; lKneeBend = 90f; rThighPitch = -88f; rKneeBend = 90f
                lArmPitch = -22f; lElbowBend = -42f; rArmPitch = -22f; rElbowBend = -42f
                headPitch = 3f * sin(animTime * 1.4f)
            }
            "sit_bench" -> {
                hipOffsetY = -0.32f
                lThighPitch = -88f; lKneeBend = 90f; rThighPitch = -88f; rKneeBend = 90f
                lArmPitch = -24f; lElbowBend = -38f; rArmPitch = -24f; rElbowBend = -38f
                headPitch = 2f * sin(animTime * 1.3f)
            }
            "sit_gazebo" -> {
                hipOffsetY = -0.30f
                lThighPitch = -88f; lKneeBend = 90f; rThighPitch = -88f; rKneeBend = 90f
                lArmPitch = -22f; lElbowBend = -38f; rArmPitch = -22f; rElbowBend = -38f
                headPitch = 2f * sin(animTime * 1.3f)
            }
            "sit_patio" -> {
                hipOffsetY = -0.32f
                lThighPitch = -88f; lKneeBend = 90f; rThighPitch = -88f; rKneeBend = 90f
                lArmPitch = -24f; lElbowBend = -38f; rArmPitch = -24f; rElbowBend = -38f
                headPitch = 2f * sin(animTime * 1.3f)
            }
            "sit_toilet" -> {
                hipOffsetY = -0.34f
                lThighPitch = -88f; lKneeBend = 90f; rThighPitch = -88f; rKneeBend = 90f
                lArmPitch = -36f; lElbowBend = -38f; rArmPitch = -36f; rElbowBend = -38f
                lArmRoll = 10f; rArmRoll = -10f; headPitch = 7f + 2f * sin(animTime * 1.1f)
            }
            "sleep" -> {
                lieDown = true
                liePitchDeg = -90f
                lieZOffset = 0.04f // Head lands right on pillow (-0.72), feet inside mattress (+0.90)
                lieYOffset = 0.62f // Tucked firmly inside mattress underneath raised quilt
                bodyBob = 0.010f * breath
            }
            "bath" -> {
                // Pelvis seated cleanly inside porcelain tub floor (y ≈ 0.28m); head/shoulders clear water (y = 0.47m)
                // while relaxed thighs/calves/feet extend forward visibly underneath translucent water!
                hipOffsetY = -0.58f
                lThighPitch = -86f; lKneeBend = 24f; rThighPitch = -86f; rKneeBend = 28f
                lArmPitch = -30f; lElbowBend = -28f; rArmPitch = -32f; rElbowBend = -32f
                lArmRoll = -8f; rArmRoll = 8f
                bodyPitch = -6f
                bodyBob = 0.008f * sin(animTime * 1.6f)
                headPitch = -2f + 2.5f * sin(animTime * 1.2f)
            }
            "ride_horse" -> {
                hipOffsetY = 0.44f + (if (isMoving) abs(sin(animTime * 8.6f)) * 0.055f else 0f)
                lThighPitch = -42f; lKneeBend = 56f; rThighPitch = -42f; rKneeBend = 56f
                lArmRoll = 12f; rArmRoll = -12f
                lArmPitch = -40f; lElbowBend = -28f; rArmPitch = -40f; rElbowBend = -28f
            }
            "well_crank", "draw_water", "fill_trough", "fill_corner_bowl" -> {
                val crank = sin(animTime * 5.8f)
                bodyPitch = 14f + crank * 3f
                rArmPitch = -68f + crank * 18f; rElbowBend = -32f
                lArmPitch = -54f - crank * 12f; lElbowBend = -26f; headPitch = 10f
            }
            "well_pickup" -> {
                // Reach forward across the rim, then settle the arm into the carrying pose.
                val reach = actionPhase01.coerceIn(0f, 1f)
                bodyPitch = 16f * reach
                rArmPitch = -22f - 68f * reach
                rElbowBend = -18f - 12f * reach
                lArmPitch = -14f; lElbowBend = -18f; headPitch = 12f * reach
            }
            "carry_water" -> {
                bodyBob = 0.010f * breath
                rArmPitch = -22f; rElbowBend = -18f; lArmPitch = -12f; lElbowBend = -16f
                heldProp = "water_bucket"
            }
            "carry_meal" -> {
                bodyBob = 0.012f * (if (isMoving) abs(sin(animTime * 7.2f)) else breath)
                rArmPitch = -48f; rElbowBend = -38f; rArmRoll = 8f
                lArmPitch = -48f; lElbowBend = -38f; lArmRoll = -8f
                headPitch = 6f
                heldProp = "meal_plate"
            }
            "pour_water" -> {
                val tilt = sin(animTime * 4.2f)
                bodyPitch = 14f + tilt * 3f
                rArmPitch = -62f + tilt * 8f; rElbowBend = -22f
                lArmPitch = -26f; lElbowBend = -22f; headPitch = 12f
                heldProp = "water_bucket"
            }
            "load_logs" -> {
                val lift = sin(animTime * 5.4f)
                hipOffsetY = -0.28f
                lThighPitch = -58f; lKneeBend = 76f; rThighPitch = -54f; rKneeBend = 72f
                bodyPitch = 26f - lift * 7f
                lArmPitch = -62f + lift * 18f; lElbowBend = -32f
                rArmPitch = -62f + lift * 18f; rElbowBend = -32f
                lArmRoll = 9f; rArmRoll = -9f; headPitch = 12f
            }
            "tend_prop", "restock_hay" -> {
                val work = sin(animTime * 5.2f)
                bodyPitch = 15f + abs(work) * 6f
                lArmPitch = -52f + work * 14f; lElbowBend = -30f
                rArmPitch = -56f - work * 14f; rElbowBend = -30f; headPitch = 12f
            }
            "fertilize" -> {
                val toss = sin(animTime * 5.8f)
                val sweep = cos(animTime * 2.9f)
                bodyPitch = 20f + abs(toss) * 6f
                bodyTwist = sweep * 12f
                hipOffsetY = -0.10f - abs(toss) * 0.04f
                lThighPitch = -16f; lKneeBend = 20f; rThighPitch = 8f; rKneeBend = 14f
                rArmPitch = -58f + toss * 26f; rArmYaw = sweep * 24f; rElbowBend = -22f
                lArmPitch = -48f; lElbowBend = -42f; lArmRoll = 16f
                headPitch = 16f
                heldProp = "seed_pouch"
            }
            "open_door", "press_switch" -> {
                val reach = sin((actionPhase01.coerceIn(0f, 1f)) * PI.toFloat())
                bodyPitch = (if (effectiveAction == "press_switch") 4f else 6f) * reach
                bodyTwist = -10f * reach
                rArmPitch = (if (effectiveAction == "press_switch") -94f else -82f) * reach - 12f
                rElbowBend = -24f + 16f * reach
                rArmRoll = -6f
                lArmPitch = -10f; lElbowBend = -18f
                headPitch = if (effectiveAction == "press_switch") -4f else 2f
            }
            "paint_roller" -> {
                val stroke = sin(animTime * 9.5f)
                val side = sin(animTime * 3.1f)
                bodyPitch = 5f + abs(stroke) * 4f
                bodyTwist = side * 14f
                rArmPitch = -92f + stroke * 36f
                rArmYaw = side * 22f
                rElbowBend = -20f - abs(stroke) * 18f
                lArmPitch = -32f; lElbowBend = -36f; lArmRoll = 12f
                headPitch = -6f - stroke * 8f
                heldProp = "paint_roller"
            }
            "hammer_wall" -> {
                val cyc = (animTime * 5.2f) % 1.0f
                val tap = if (cyc < 0.45f) -(cyc / 0.45f) else 1f - ((cyc - 0.45f) / 0.55f)
                bodyPitch = 8f + maxOf(0f, tap) * 6f
                bodyTwist = sin(animTime * 2.4f) * 10f
                rArmPitch = -96f + tap * 38f
                rElbowBend = -38f + maxOf(0f, tap) * 26f
                lArmPitch = -62f; lElbowBend = -42f; lArmRoll = 14f
                headPitch = -4f
                heldProp = "hammer"
            }
            "stir_pot" -> {
                val a = animTime * 5.4f
                bodyPitch = 14f + sin(a) * 3f
                bodyTwist = cos(a) * 8f
                rArmPitch = -74f + sin(a) * 10f
                rArmYaw = cos(a) * 18f
                rElbowBend = -34f + sin(a) * 8f
                lArmPitch = -42f; lElbowBend = -36f
                headPitch = 14f
                heldProp = "ladle"
            }
            "watch_birds", "inspect_prop", "watch_tv" -> {
                val sway = sin(animTime * 1.9f)
                headYaw = sway * 9f
                headPitch = if (effectiveAction == "watch_birds") -8f else 2f
                lArmPitch = -14f; lElbowBend = -20f
                rArmPitch = -30f + sway * 5f; rElbowBend = -36f
                if (effectiveAction == "watch_tv" && hasTvRemote) heldProp = "tv_remote"
            }
            "shovel" -> {
                val dig = sin(animTime * 5.6f)
                bodyPitch = 18f + dig * 10f
                hipOffsetY = -0.04f - maxOf(0f, dig) * 0.04f
                lThighPitch = -10f; lKneeBend = 14f
                rArmPitch = -60f + dig * 26f; rElbowBend = -30f
                lArmPitch = -46f + dig * 18f; lElbowBend = -24f
                heldProp = "shovel"
            }
            "eat_popcorn" -> {
                val chew = sin(animTime * 4.4f)
                hipOffsetY = -0.29f
                lThighPitch = -88f; lKneeBend = 90f; rThighPitch = -88f; rKneeBend = 90f
                rArmPitch = -56f + chew * 16f; rElbowBend = -64f
                lArmPitch = -34f; lElbowBend = -40f
                heldProp = "popcorn_bowl"
            }
            "sip_tea" -> {
                val sip = sin(animTime * 2.4f)
                hipOffsetY = -0.29f
                lThighPitch = -88f; lKneeBend = 90f; rThighPitch = -88f; rKneeBend = 90f
                rArmPitch = -62f + sip * 14f; rElbowBend = -68f
                lArmPitch = -30f; lElbowBend = -30f
                heldProp = "cup"
            }
            "sip_eat_combo" -> {
                val sip = sin(animTime * 2.3f); val chew = sin(animTime * 4.2f)
                hipOffsetY = -0.29f
                lThighPitch = -88f; lKneeBend = 90f; rThighPitch = -88f; rKneeBend = 90f
                rArmPitch = -62f + sip * 14f; rElbowBend = -68f
                lArmPitch = -52f + chew * 15f; lElbowBend = -62f
                heldProp = "cup"; leftHeldProp = "popcorn_bowl"
            }
            "warm_fire" -> {
                bodyPitch = 10f
                val rub = sin(animTime * 7.2f) * 8f
                lArmPitch = -64f + rub; lElbowBend = -40f
                rArmPitch = -64f - rub; rElbowBend = -40f
                lArmRoll = 16f; rArmRoll = -16f; headPitch = 6f
            }
            "cook", "prep_pot" -> {
                val stir = sin(animTime * 6.0f); val stirC = cos(animTime * 6.0f)
                bodyPitch = 10f
                rArmPitch = -64f + stir * 14f; rElbowBend = -32f + stirC * 12f; rArmRoll = stirC * 12f
                lArmPitch = -40f + stir * 4f; lElbowBend = -36f; headPitch = 10f
                heldProp = "ladle"
            }
            "prep_chop" -> {
                val chop = abs(sin(animTime * 11.0f))
                bodyPitch = 12f
                rArmPitch = -58f - chop * 16f; rElbowBend = -19f - chop * 8f
                lArmPitch = -50f; lElbowBend = -40f; headPitch = 14f
                heldProp = "chef_knife"
            }
            "push_wheelbarrow" -> {
                bodyPitch = 8f
                lArmPitch = -54f; lElbowBend = -22f; rArmPitch = -54f; rElbowBend = -22f; headPitch = 6f
            }
            "tea" -> {
                val sip = (sin(animTime * 2.1f) + 1f) * 0.5f
                rArmPitch = -42f - sip * 44f; rElbowBend = -45f - sip * 30f
                lArmPitch = -20f; lElbowBend = -26f; headPitch = -sip * 10f
                heldProp = "cup"
            }
            "wash" -> {
                val rub = sin(animTime * 8.8f) * 12f
                bodyPitch = 15f
                lArmPitch = -62f + rub; lElbowBend = -44f
                rArmPitch = -62f - rub; rElbowBend = -44f
                lArmRoll = 12f; rArmRoll = -12f; headPitch = 12f
            }
            "dance" -> {
                val beat = sin(animTime * 7.8f); val beat2 = cos(animTime * 3.9f)
                bodyBob = abs(beat) * 0.08f; bodyTwist = beat2 * 20f
                lArmPitch = -112f + beat * 36f; lElbowBend = -26f + beat * 16f
                rArmPitch = -112f - beat * 36f; rElbowBend = -26f - beat * 16f
                lThighPitch = beat * 22f; lKneeBend = maxOf(0f, -beat) * 30f
                rThighPitch = -beat * 22f; rKneeBend = maxOf(0f, beat) * 30f
            }
            "wave" -> {
                rArmPitch = -142f; rElbowBend = -24f + sin(animTime * 9.5f) * 14f
                rArmRoll = -18f + sin(animTime * 9.5f) * 20f
                lArmPitch = -10f; lElbowBend = -16f; headYaw = 8f
            }
            "kiss" -> {
                val k = (sin(animTime * 4.5f) + 1f) * 0.5f
                rArmPitch = -88f - k * 12f; rElbowBend = -42f
                headPitch = -6f; bodyPitch = 7f * k
            }
            "pout" -> {
                bodyTwist = -18f
                lArmPitch = -56f; lElbowBend = -66f; lArmRoll = 30f
                rArmPitch = -56f; rElbowBend = -66f; rArmRoll = -30f
                headYaw = -20f; headPitch = 12f
            }
            "angry" -> {
                val stomp = sin(animTime * 11.5f)
                bodyPitch = 14f; bodyBob = abs(stomp) * 0.04f
                lArmPitch = -74f + stomp * 18f; lElbowBend = -38f
                rArmPitch = -74f - stomp * 18f; rElbowBend = -38f
                rThighPitch = abs(stomp) * 24f; rKneeBend = abs(stomp) * 30f; headPitch = 8f
            }
            "pet_animal" -> {
                val stroke = sin(animTime * 5.8f)
                hipOffsetY = -0.30f
                lThighPitch = -54f; lKneeBend = 72f; rThighPitch = -48f; rKneeBend = 66f
                bodyPitch = 26f
                rArmPitch = -64f + stroke * 16f; rElbowBend = -22f - stroke * 10f
                lArmPitch = -42f; lElbowBend = -26f; headPitch = 12f
            }
            "feed_animal" -> {
                val toss = sin(animTime * 5.4f)
                bodyPitch = 9f
                rArmPitch = -58f + toss * 22f; rElbowBend = -24f
                lArmPitch = -34f; lElbowBend = -30f; heldProp = "seed_pouch"
            }
            else -> {
                bodyBob = 0.008f * breath
                bodyTwist = 2.2f * sin(animTime * 0.65f)
                lElbowBend = -12f; rElbowBend = -12f
                headYaw = 6f * sin(animTime * 0.72f)
                headPitch = 2f * sin(animTime * 0.5f)
            }
        }

        if (isShivering && !isMoving && !isBathing && effectiveAction != "warm_fire" && effectiveAction != "sleep") {
            bodyTwist += shiverShake
            lArmPitch = -46f; lElbowBend = -60f; lArmRoll = -16f
            rArmPitch = -46f; rElbowBend = -60f; rArmRoll = 16f
        }
        if (hasWaterBucket && !isBathing && !lieDown) {
            if (heldProp == "none") {
                heldProp = "water_bucket"
                if (effectiveAction == "idle" || (effectiveAction == "walk" && !isPushingWheelbarrow)) {
                    rArmPitch = -22f; rElbowBend = -16f
                }
            } else if (heldProp != "water_bucket" && leftHeldProp == "none") {
                leftHeldProp = "water_bucket"
                if (effectiveAction == "walk" && !isPushingWheelbarrow) {
                    lArmPitch = -20f; lElbowBend = -16f
                }
            }
        }

        if (isPushingWheelbarrow) {
            // Fixed symmetric grip; walking animation affects the legs, not the cart handles.
            bodyBob = 0f; bodyTwist = 0f; bodyPitch = 8f
            lArmPitch = -54f; rArmPitch = -54f
            lElbowBend = -22f; rElbowBend = -22f
            lArmRoll = 0f; rArmRoll = 0f
        }
        val hipY = 0.86f
        val hipSpacing = if (isFemale) 0.112f else 0.106f
        val shoulderX = if (isFemale) 0.205f else 0.228f

        b.push()
        b.translate(wx, wy, wz)
        b.rotateY(yawDeg)

        if (lieDown) {
            b.translate(0f, lieYOffset + bodyBob, lieZOffset)
            b.rotateX(liePitchDeg)
            b.translate(0f, -hipY, 0f)
        } else {
            b.translate(0f, hipOffsetY + bodyBob, 0f)
        }

        // --- Realistic 2-segment articulated legs (always drawn so full body is visible inside tub!) ---
        val legBaseColor = if (isBathing) p.skin.shade(0.98f) else p.pants
        val lowerLegColor = if (isBathing) p.skin.shade(0.95f) else p.pants.shade(0.96f)
        val legMat = if (isBathing) Farm3DMaterial.SKIN else Farm3DMaterial.FABRIC
        val legGloss = if (isBathing) 0.16f else 0.04f
        val soleC = Rgba.fromHex(0x2B1D15)
        val cuffC = p.pants.shade(0.90f)
        val legs = listOf(Triple(-hipSpacing, lThighPitch, lKneeBend), Triple(hipSpacing, rThighPitch, rKneeBend))
        for ((lx, thighP, kneeB) in legs) {
            b.push()
            b.translate(lx, hipY, 0f)
            b.rotateX(thighP)
            // Contoured thigh (0.42m)
            b.addCapsuleLimb(if (isFemale) 0.086f else 0.084f, 0.064f, 0.42f, legBaseColor, segments = 12, gloss = legGloss, matId = legMat)
            // Knee contour cap
            b.addEllipsoid(0f, -0.415f, 0.012f, 0.062f, 0.056f, 0.060f, legBaseColor.shade(1.02f), 5, 10, gloss = legGloss, matId = legMat)
            // Lower leg / Calf (0.37m)
            b.push()
            b.translate(0f, -0.41f, 0f)
            b.rotateX(kneeB)
            b.addCapsuleLimb(0.064f, 0.046f, 0.37f, lowerLegColor, segments = 12, gloss = legGloss, matId = legMat)
            if (isBathing) {
                // Bare anatomical foot clearly visible beneath translucent bath water
                b.addEllipsoid(0f, -0.390f, 0.042f, 0.050f, 0.036f, 0.115f, p.skin.shade(0.96f), stacks = 5, slices = 10, gloss = 0.16f, matId = Farm3DMaterial.SKIN)
                b.addEllipsoid(0f, -0.394f, 0.118f, 0.042f, 0.028f, 0.040f, p.skin.shade(0.99f), stacks = 4, slices = 8, gloss = 0.16f, matId = Farm3DMaterial.SKIN)
            } else {
                b.addCylinder(0f, -0.355f, 0f, 0.052f, 0.056f, 0.055f, cuffC, segments = 12, matId = Farm3DMaterial.FABRIC)
                // Anatomical shoe/boot with rounded vamp, heel counter & sole
                b.addEllipsoid(0f, -0.395f, 0.045f, 0.062f, 0.050f, 0.132f, bootBaseColor, stacks = 6, slices = 12, gloss = 0.24f, matId = Farm3DMaterial.LEATHER)
                b.addEllipsoid(0f, -0.402f, 0.125f, 0.050f, 0.036f, 0.058f, bootBaseColor.shade(1.08f), stacks = 5, slices = 10, gloss = 0.30f, matId = Farm3DMaterial.LEATHER)
                b.addRoundedBoxFromBase(0f, -0.448f, 0.045f, 0.114f, 0.026f, 0.235f, soleC, bevel = 0.009f, gloss = 0.08f, matId = Farm3DMaterial.PLAIN)
                b.addRoundedBoxFromBase(0f, -0.450f, -0.048f, 0.104f, 0.018f, 0.072f, soleC.shade(0.84f), bevel = 0.005f, matId = Farm3DMaterial.PLAIN)
            }
            b.pop()
            b.pop()
        }

        // --- Upper Body Pivot (hip/pelvis at Y = 0.86m) ---
        b.push()
        b.translate(0f, hipY, 0f)
        b.rotateY(bodyTwist)
        b.rotateX(bodyPitch)

        val breathScale = 1f + breath * 0.018f
        if (isBathing) {
            val hipW = if (isFemale) 0.32f else 0.30f
            val waistW = if (isFemale) 0.255f else 0.275f
            val chestW = if (isFemale) 0.325f else 0.365f
            val inWaterBath = effectiveAction == "bath"
            // Bare natural torso/shoulders/neck skin silhouette inside tub/shower
            b.setMaterial(Farm3DMaterial.SKIN)
            b.addRoundedBoxFromBase(0f, -0.06f, 0f, hipW, 0.15f, 0.19f, p.skin.shade(0.95f), bevel = 0.055f, gloss = 0.14f)
            b.addRoundedBoxFromBase(0f, 0.07f, 0f, waistW, 0.19f, 0.17f, p.skin.shade(0.98f), bevel = 0.058f, gloss = 0.14f)
            b.addRoundedBoxFromBase(0f, 0.22f, 0f, chestW * breathScale, 0.28f, 0.20f * breathScale, p.skin, bevel = 0.072f, gloss = 0.14f)
            // Soft trapezius & deltoid caps + neck (natural bare skin)
            b.addEllipsoid(0f, 0.49f, -0.005f, chestW * 0.40f, 0.052f, 0.088f, p.skin.shade(1.02f), 5, 10, gloss = 0.14f)
            b.addEllipsoid(-0.185f, 0.45f, 0f, 0.072f, 0.068f, 0.076f, p.skin.shade(1.02f), 6, 12, gloss = 0.14f)
            b.addEllipsoid(0.185f, 0.45f, 0f, 0.072f, 0.068f, 0.076f, p.skin.shade(1.02f), 6, 12, gloss = 0.14f)
            b.addCylinder(0f, 0.50f, 0f, 0.056f, 0.050f, 0.115f, p.skin.shade(0.96f), segments = 12, gloss = 0.12f)
            for ((sx, roll, pitch, elbow, hasFoam) in listOf(
                ArmDef(-0.205f, lArmRoll, lArmPitch, lElbowBend, false),
                ArmDef(0.205f, rArmRoll, rArmPitch, rElbowBend, true)
            )) {
                b.push()
                b.translate(sx, 0.44f, 0f)
                b.rotateZ(roll); b.rotateX(pitch)
                b.addCapsuleLimb(0.052f, 0.044f, 0.27f, p.skin, 12, gloss = 0.14f, matId = Farm3DMaterial.SKIN)
                b.translate(0f, -0.27f, 0f)
                b.rotateX(elbow)
                b.addCapsuleLimb(0.042f, 0.034f, 0.24f, p.skin.shade(0.98f), 12, gloss = 0.14f, matId = Farm3DMaterial.SKIN)
                b.addEllipsoid(0f, -0.265f, 0f, 0.044f, 0.056f, 0.034f, p.skin.shade(1.02f), 6, 10, gloss = 0.14f, matId = Farm3DMaterial.SKIN)
                if (hasFoam && inWaterBath) {
                    b.addEllipsoid(0f, -0.20f, 0.05f, 0.055f, 0.038f, 0.055f, Rgba(0.99f, 0.995f, 1f), 4, 8, gloss = 0.72f, matId = Farm3DMaterial.PLAIN)
                }
                b.pop()
            }
            // Minimal PG-13 soap foam clusters (female: chest + pelvis, male: pelvis only; shoulders/waist/arms/legs stay bare skin)
            b.setMaterial(Farm3DMaterial.PLAIN)
            val foamWhite = Rgba(0.99f, 0.995f, 1.0f)
            val foamPearl = Rgba(0.91f, 0.96f, 1.0f)
            addFrontFoamCluster(
                b,
                cy = 0.015f,
                halfWidth = hipW * 0.42f,
                frontZ = 0.115f,
                puffHeight = 0.15f,
                columns = 5,
                animTime = animTime,
                white = foamWhite,
                pearl = foamPearl,
                isPelvis = true
            )
            if (isFemale) {
                addFrontFoamCluster(
                    b,
                    cy = 0.34f,
                    halfWidth = chestW * 0.38f * breathScale,
                    frontZ = 0.115f * breathScale,
                    puffHeight = 0.13f,
                    columns = 5,
                    animTime = animTime + 1.1f,
                    white = foamWhite,
                    pearl = foamPearl,
                    isPelvis = false
                )
            }
        } else {
            val leatherC = Rgba.fromHex(0x4E3324)
            val hipW = if (isFemale) 0.33f else 0.31f
            val waistW = if (isFemale) 0.265f else 0.285f
            val chestW = if (isFemale) 0.335f else 0.375f

            // Anatomical pelvis -> tapered waist -> sculpted ribcage/chest -> trapezius slope
            b.setMaterial(Farm3DMaterial.FABRIC)
            b.addRoundedBoxFromBase(0f, -0.06f, 0f, hipW, 0.15f, 0.195f, p.pants.shade(0.96f), bevel = 0.052f, gloss = 0.03f)
            b.addRoundedBoxFromBase(0f, 0.07f, 0f, waistW, 0.19f, 0.175f, p.shirt.shade(0.95f), bevel = 0.058f, gloss = 0.03f)
            b.addRoundedBoxFromBase(0f, 0.22f, 0f, chestW * breathScale, 0.28f, 0.21f * breathScale, p.shirt, bevel = 0.072f, gloss = 0.04f)
            // Soft trapezius neck-to-shoulder bridge & deltoid caps
            b.addEllipsoid(0f, 0.49f, -0.005f, chestW * 0.40f, 0.055f, 0.092f, p.shirt.shade(1.03f), 5, 10, gloss = 0.04f)
            b.addEllipsoid(-shoulderX + 0.02f, 0.445f, 0f, 0.072f, 0.068f, 0.080f, p.shirt.shade(1.03f), 6, 10, gloss = 0.04f)
            b.addEllipsoid(shoulderX - 0.02f, 0.445f, 0f, 0.072f, 0.068f, 0.080f, p.shirt.shade(1.03f), 6, 10, gloss = 0.04f)
            // Belt & brass buckle
            b.addRoundedBoxFromBase(0f, 0.068f, 0f, waistW + 0.04f, 0.048f, 0.192f, leatherC, bevel = 0.015f, matId = Farm3DMaterial.LEATHER)
            b.addRoundedBoxFromBase(0f, 0.071f, 0.098f, 0.062f, 0.042f, 0.020f, Rgba.fromHex(0xE8C258), bevel = 0.008f, gloss = 0.78f, matId = Farm3DMaterial.METAL)

            if (avatarId.startsWith("farm_")) {
                b.setMaterial(Farm3DMaterial.FABRIC)
                b.addRoundedBoxFromBase(0f, 0.04f, 0.02f, waistW * 0.88f, 0.32f, 0.19f, p.pants.shade(1.05f), bevel = 0.036f, gloss = 0.03f)
                b.addRoundedBoxFromBase(-0.082f, 0.33f, 0.02f, 0.048f, 0.165f, 0.19f, p.pants.shade(1.02f), bevel = 0.014f)
                b.addRoundedBoxFromBase(0.082f, 0.33f, 0.02f, 0.048f, 0.165f, 0.19f, p.pants.shade(1.02f), bevel = 0.014f)
                b.addRoundedBoxFromBase(0f, 0.21f, 0.122f, 0.115f, 0.082f, 0.022f, p.pants.shade(0.88f), bevel = 0.012f)
                b.addEllipsoid(-0.082f, 0.32f, 0.118f, 0.015f, 0.015f, 0.010f, Rgba.fromHex(0xE8C258), 4, 8, gloss = 0.78f, matId = Farm3DMaterial.METAL)
                b.addEllipsoid(0.082f, 0.32f, 0.118f, 0.015f, 0.015f, 0.010f, Rgba.fromHex(0xE8C258), 4, 8, gloss = 0.78f, matId = Farm3DMaterial.METAL)
            } else if (avatarId.startsWith("cow_")) {
                b.setMaterial(Farm3DMaterial.LEATHER)
                b.addRoundedBoxFromBase(-0.105f, 0.13f, 0.016f, 0.115f, 0.33f, 0.205f, leatherC.shade(1.12f), bevel = 0.024f)
                b.addRoundedBoxFromBase(0.105f, 0.13f, 0.016f, 0.115f, 0.33f, 0.205f, leatherC.shade(1.12f), bevel = 0.024f)
                b.addEllipsoid(0f, 0.34f, 0.112f, 0.012f, 0.012f, 0.008f, Rgba.fromHex(0xE8C258), 4, 6, gloss = 0.72f, matId = Farm3DMaterial.METAL)
                b.addEllipsoid(0f, 0.23f, 0.112f, 0.012f, 0.012f, 0.008f, Rgba.fromHex(0xE8C258), 4, 6, gloss = 0.72f, matId = Farm3DMaterial.METAL)
            } else {
                b.setMaterial(Farm3DMaterial.FABRIC)
                b.addRoundedBoxFromBase(0.088f, 0.29f, 0.105f, 0.074f, 0.072f, 0.018f, p.shirt.shade(0.88f), bevel = 0.008f)
                b.addEllipsoid(0f, 0.36f, 0.112f, 0.010f, 0.010f, 0.008f, Rgba.fromHex(0xFAF4EA), 4, 6, matId = Farm3DMaterial.PLAIN)
                b.addEllipsoid(0f, 0.25f, 0.112f, 0.010f, 0.010f, 0.008f, Rgba.fromHex(0xFAF4EA), 4, 6, matId = Farm3DMaterial.PLAIN)
            }

            // Collar & Neck (realistic slim cylindrical neck)
            b.setMaterial(Farm3DMaterial.FABRIC)
            b.addCylinder(0f, 0.485f, 0f, 0.080f, 0.072f, 0.044f, p.shirt.shade(1.04f), segments = 12)
            b.addRoundedBoxFromBase(-0.052f, 0.488f, 0.068f, 0.056f, 0.028f, 0.032f, p.shirt.shade(1.10f), bevel = 0.010f)
            b.addRoundedBoxFromBase(0.052f, 0.488f, 0.068f, 0.056f, 0.028f, 0.032f, p.shirt.shade(1.10f), bevel = 0.010f)
            b.addCylinder(0f, 0.505f, 0f, 0.054f, 0.048f, 0.115f, p.skin.shade(0.96f), segments = 12, gloss = 0.12f, matId = Farm3DMaterial.SKIN)

            // Left realistic 2-segment arm (humerus 0.285 + forearm 0.255 + hand 0.08)
            b.push()
            b.translate(-shoulderX, 0.445f, 0f)
            b.rotateY(lArmYaw); b.rotateZ(lArmRoll); b.rotateX(lArmPitch)
            b.addCapsuleLimb(0.055f, 0.046f, 0.285f, p.shirt.shade(1.02f), 12, gloss = 0.04f, matId = Farm3DMaterial.FABRIC)
            b.translate(0f, -0.285f, 0f)
            b.rotateX(lElbowBend)
            b.addCapsuleLimb(0.044f, 0.035f, 0.250f, p.skin.shade(0.98f), 12, gloss = 0.12f, matId = Farm3DMaterial.SKIN)
            b.addEllipsoid(0f, -0.278f, 0f, 0.042f, 0.058f, 0.032f, p.skin, 6, 10, gloss = 0.12f, matId = Farm3DMaterial.SKIN)
            b.addEllipsoid(0.032f, -0.262f, 0.020f, 0.016f, 0.028f, 0.014f, p.skin.shade(0.96f), 4, 8, gloss = 0.12f, matId = Farm3DMaterial.SKIN)
            if (leftHeldProp != "none") {
                b.push()
                b.translate(0f, -0.275f, 0.012f)
                buildHeldProp(b, leftHeldProp, lArmPitch + lElbowBend, animTime, effectiveAction)
                b.pop()
            }
            b.pop()

            // Right realistic 2-segment arm + held tool
            b.push()
            b.translate(shoulderX, 0.445f, 0f)
            b.rotateY(rArmYaw); b.rotateZ(rArmRoll); b.rotateX(rArmPitch)
            b.addCapsuleLimb(0.055f, 0.046f, 0.285f, p.shirt.shade(1.02f), 12, gloss = 0.04f, matId = Farm3DMaterial.FABRIC)
            b.translate(0f, -0.285f, 0f)
            b.rotateX(rElbowBend)
            b.addCapsuleLimb(0.044f, 0.035f, 0.250f, p.skin.shade(0.98f), 12, gloss = 0.12f, matId = Farm3DMaterial.SKIN)
            b.addEllipsoid(0f, -0.278f, 0f, 0.042f, 0.058f, 0.032f, p.skin, 6, 10, gloss = 0.12f, matId = Farm3DMaterial.SKIN)
            b.addEllipsoid(-0.032f, -0.262f, 0.020f, 0.016f, 0.028f, 0.014f, p.skin.shade(0.96f), 4, 8, gloss = 0.12f, matId = Farm3DMaterial.SKIN)
            onRightHandResolved?.invoke(b.worldPoint(0f, -0.275f, 0.012f))
            if (heldProp != "none") {
                b.push()
                b.translate(0f, -0.275f, 0.012f)
                buildHeldProp(b, heldProp, rArmPitch + rElbowBend, animTime, effectiveAction)
                b.pop()
            }
            b.pop()
        }

        // --- Realistic proportionally sized adult head (~0.245m tall, ~14.5% of total height!) ---
        b.push()
        b.translate(0f, 0.605f, 0f)
        b.rotateY(headYaw)
        b.rotateX(headPitch)

        b.setMaterial(Farm3DMaterial.SKIN)
        // Cranium
        b.addEllipsoid(0f, 0.145f, -0.008f, 0.102f, 0.125f, 0.112f, p.skin, stacks = 9, slices = 16, gloss = 0.12f)
        // Sculpted jawline & chin
        b.addEllipsoid(0f, 0.068f, 0.016f, 0.078f, 0.068f, 0.088f, p.skin.shade(0.99f), stacks = 6, slices = 12, gloss = 0.12f)
        // Subtle cheekbones
        b.addEllipsoid(-0.058f, 0.108f, 0.072f, 0.032f, 0.024f, 0.028f, p.skin.shade(1.01f), 4, 8, gloss = 0.12f)
        b.addEllipsoid(0.058f, 0.108f, 0.072f, 0.032f, 0.024f, 0.028f, p.skin.shade(1.01f), 4, 8, gloss = 0.12f)
        // Ears
        b.addEllipsoid(-0.104f, 0.125f, -0.008f, 0.018f, 0.034f, 0.020f, p.skin.shade(0.94f), 5, 10, gloss = 0.10f)
        b.addEllipsoid(0.104f, 0.125f, -0.008f, 0.018f, 0.034f, 0.020f, p.skin.shade(0.94f), 5, 10, gloss = 0.10f)
        // Sculpted nose bridge & tip
        b.addEllipsoid(0f, 0.128f, 0.104f, 0.013f, 0.024f, 0.016f, p.skin.shade(0.95f), 4, 8, gloss = 0.14f)
        b.addEllipsoid(0f, 0.108f, 0.114f, 0.016f, 0.013f, 0.017f, p.skin.shade(0.93f), 5, 8, gloss = 0.16f)

        // Realistic eyes with periodic blink!
        val eyeDark = Rgba.fromHex(0x1E1816)
        val irisC = if (avatarId.startsWith("farm_")) Rgba.fromHex(0x4F7356) else Rgba.fromHex(0x5B4132)
        if (isBlinking) {
            b.addRoundedBoxFromBase(-0.038f, 0.132f, 0.098f, 0.028f, 0.007f, 0.009f, eyeDark, bevel = 0.003f, gloss = 0.2f, matId = Farm3DMaterial.PLAIN)
            b.addRoundedBoxFromBase(0.038f, 0.132f, 0.098f, 0.028f, 0.007f, 0.009f, eyeDark, bevel = 0.003f, gloss = 0.2f, matId = Farm3DMaterial.PLAIN)
        } else {
            b.setMaterial(Farm3DMaterial.PLAIN)
            for (sx in listOf(-0.038f, 0.038f)) {
                b.addEllipsoid(sx, 0.138f, 0.093f, 0.019f, 0.014f, 0.012f, Rgba(0.97f, 0.96f, 0.95f), 5, 10, gloss = 0.65f)
                b.addEllipsoid(sx, 0.138f, 0.101f, 0.011f, 0.011f, 0.008f, irisC, 5, 8, gloss = 0.85f)
                b.addEllipsoid(sx, 0.138f, 0.105f, 0.006f, 0.006f, 0.005f, eyeDark, 4, 8, gloss = 0.95f)
                b.addEllipsoid(sx + 0.004f, 0.142f, 0.108f, 0.0035f, 0.0035f, 0.003f, Rgba(1f, 1f, 1f), 4, 6, gloss = 0.98f)
                if (isFemale) {
                    b.addRoundedBoxFromBase(sx, 0.149f, 0.098f, 0.036f, 0.005f, 0.007f, eyeDark, bevel = 0.002f)
                }
            }
        }
        // Eyebrows
        val browY = if (effectiveAction == "angry") 0.158f else 0.165f
        b.setMaterial(Farm3DMaterial.HAIR)
        b.addRoundedBoxFromBase(-0.038f, browY, 0.096f, 0.032f, 0.007f, 0.009f, p.hair.shade(0.84f), bevel = 0.003f)
        b.addRoundedBoxFromBase(0.038f, browY, 0.096f, 0.032f, 0.007f, 0.009f, p.hair.shade(0.84f), bevel = 0.003f)
        // Natural lips & subtle warm cheeks
        val mouthC = if (effectiveAction == "angry" || effectiveAction == "pout") Rgba.fromHex(0x8E554F) else Rgba.fromHex(0xC6736C)
        b.addRoundedBoxFromBase(0f, 0.072f, 0.096f, 0.032f, 0.009f, 0.011f, mouthC, bevel = 0.004f, matId = Farm3DMaterial.SKIN)
        b.addEllipsoid(-0.062f, 0.104f, 0.082f, 0.020f, 0.010f, 0.009f, Rgba.fromHex(0xE89B92), 4, 8, matId = Farm3DMaterial.SKIN)
        b.addEllipsoid(0.062f, 0.104f, 0.082f, 0.020f, 0.010f, 0.009f, Rgba.fromHex(0xE89B92), 4, 8, matId = Farm3DMaterial.SKIN)

        // Layered sculpted hair scaled proportionally to skull
        b.setMaterial(Farm3DMaterial.HAIR)
        b.addEllipsoid(0f, 0.184f, -0.016f, 0.112f, 0.100f, 0.120f, p.hair, stacks = 8, slices = 16, gloss = 0.26f)
        b.addEllipsoid(-0.044f, 0.214f, 0.068f, 0.064f, 0.038f, 0.058f, p.hair.shade(1.06f), 5, 10, gloss = 0.26f)
        b.addEllipsoid(0.044f, 0.214f, 0.068f, 0.064f, 0.038f, 0.058f, p.hair.shade(1.06f), 5, 10, gloss = 0.26f)
        b.addEllipsoid(-0.096f, 0.135f, 0.032f, 0.024f, 0.068f, 0.038f, p.hair.shade(0.95f), 5, 8, gloss = 0.24f)
        b.addEllipsoid(0.096f, 0.135f, 0.032f, 0.024f, 0.068f, 0.038f, p.hair.shade(0.95f), 5, 8, gloss = 0.24f)
        if (isFemale) {
            val bunY = if (isBathing) 0.268f else 0.118f
            val bunZ = if (isBathing) -0.052f else -0.116f
            b.addEllipsoid(0f, bunY, bunZ, 0.072f, 0.068f, 0.065f, p.hair.shade(0.96f), 7, 12, gloss = 0.26f)
            if (!isBathing) {
                b.addRoundedBoxFromBase(0f, 0.005f, -0.088f, 0.168f, 0.145f, 0.056f, p.hair.shade(0.92f), bevel = 0.024f, gloss = 0.24f)
            }
            b.addCylinder(0f, bunY + (if (isBathing) -0.04f else 0.032f), bunZ + 0.01f, 0.034f, 0.034f, 0.020f, p.hatRibbon, 12, matId = Farm3DMaterial.FABRIC)
        } else {
            b.addEllipsoid(0f, 0.110f, -0.084f, 0.088f, 0.064f, 0.054f, p.hair.shade(0.92f), 6, 10, gloss = 0.24f)
            b.addEllipsoid(-0.012f, 0.252f, 0.044f, 0.052f, 0.028f, 0.048f, p.hair.shade(1.08f), 4, 8, gloss = 0.28f)
        }

        // Proportionally scaled headwear
        if (!isBathing && p.hat != null && p.hatStyle != "none") {
            when (p.hatStyle) {
                "nightcap" -> {
                    val cuffCream = Rgba.fromHex(0xF6F2E8)
                    val capBody = p.hat
                    b.setMaterial(Farm3DMaterial.FABRIC)
                    b.push()
                    b.translate(0f, 0.205f, -0.012f)
                    b.rotateX(-12f)
                    b.addCylinder(0f, 0f, 0f, 0.126f, 0.120f, 0.052f, cuffCream, segments = 18, gloss = 0.02f)
                    b.addEllipsoid(0f, 0.010f, 0f, 0.130f, 0.034f, 0.126f, cuffCream.shade(0.98f), 6, 16, gloss = 0.02f)
                    b.push()
                    b.translate(0f, 0.040f, -0.012f)
                    b.rotateX(-22f); b.rotateZ(8f)
                    b.addCylinder(0f, 0f, 0f, 0.114f, 0.092f, 0.085f, capBody, segments = 16, gloss = 0.02f)
                    b.translate(0f, 0.075f, -0.008f)
                    b.rotateX(-34f); b.rotateZ(12f)
                    b.addCylinder(0f, 0f, 0f, 0.090f, 0.062f, 0.090f, capBody.shade(0.97f), segments = 14, gloss = 0.02f)
                    b.translate(0f, 0.078f, -0.005f)
                    b.rotateX(-46f); b.rotateZ(10f)
                    b.addCylinder(0f, 0f, 0f, 0.060f, 0.030f, 0.092f, capBody.shade(0.93f), segments = 12, gloss = 0.02f)
                    b.translate(0f, 0.088f, 0f)
                    b.rotateX(-20f)
                    b.addCone(0f, 0f, 0f, 0.030f, 0.052f, capBody.shade(0.90f), segments = 10, gloss = 0.02f)
                    b.addEllipsoid(0f, 0.056f, 0f, 0.042f, 0.042f, 0.042f, cuffCream, 6, 12, gloss = 0.03f)
                    b.pop()
                    b.pop()
                }
                "beanie" -> {
                    val cuffC = p.hat.shade(0.88f)
                    b.setMaterial(Farm3DMaterial.FABRIC)
                    b.push()
                    b.translate(0f, 0.205f, -0.008f)
                    b.rotateX(-10f)
                    b.addCylinder(0f, 0f, 0f, 0.124f, 0.120f, 0.048f, cuffC, segments = 18, gloss = 0.02f)
                    b.addEllipsoid(0.01f, 0.062f, -0.012f, 0.130f, 0.080f, 0.128f, p.hat, 7, 16, gloss = 0.03f)
                    b.addEllipsoid(0.01f, 0.142f, -0.012f, 0.018f, 0.020f, 0.018f, cuffC, 4, 8)
                    b.pop()
                }
                "cowboy" -> {
                    b.setMaterial(Farm3DMaterial.LEATHER)
                    b.addCylinder(0f, 0.225f, 0f, 0.22f, 0.20f, 0.028f, p.hat, segments = 18)
                    b.addRoundedBoxFromBase(0f, 0.248f, 0f, 0.17f, 0.12f, 0.19f, p.hat.shade(0.92f), bevel = 0.038f)
                    b.addRoundedBoxFromBase(0f, 0.252f, 0f, 0.18f, 0.032f, 0.20f, p.hatRibbon, bevel = 0.012f, matId = Farm3DMaterial.FABRIC)
                }
                else -> {
                    b.setMaterial(Farm3DMaterial.WICKER_STRAW)
                    b.addCylinder(0f, 0.225f, 0f, 0.23f, 0.21f, 0.028f, p.hat, segments = 18)
                    b.addCylinder(0f, 0.248f, 0f, 0.125f, 0.105f, 0.098f, p.hat.shade(1.03f), segments = 16)
                    b.addCylinder(0f, 0.254f, 0f, 0.132f, 0.128f, 0.030f, p.hatRibbon, segments = 16, matId = Farm3DMaterial.FABRIC)
                }
            }
        }
        if (isBathing) {
            b.setMaterial(Farm3DMaterial.PLAIN)
            b.addEllipsoid(-0.058f, 0.258f, 0.022f, 0.048f, 0.040f, 0.048f, Rgba(1f, 1f, 1f), 5, 10, gloss = 0.72f)
            b.addEllipsoid(-0.010f, 0.278f, 0.035f, 0.036f, 0.032f, 0.036f, Rgba(0.94f, 0.98f, 1f), 4, 8, gloss = 0.72f)
        }

        b.pop() // head
        b.pop() // upper body
        if (isPushingWheelbarrow) {
            b.push()
            b.translate(0f, 0f, Farm3DWorld.WHEELBARROW_PUSH_OFFSET)
            b.rotateY(-90f)
            Farm3DPropModels.buildWheelbarrowStatic(b, carriedLogsCount, pushing = true)
            b.pop()
        }
        b.pop() // root
    }

    private data class ArmDef(
        val sx: Float,
        val roll: Float,
        val pitch: Float,
        val elbow: Float,
        val hasFoam: Boolean
    )

    internal fun buildHeldProp(
        b: Farm3DMeshBuilder,
        prop: String,
        totalArmPitchDeg: Float,
        animTime: Float,
        action: String = "",
        isSkinnedSocket: Boolean = false,
        waterBucketFilled: Boolean = true
    ) {
        val hickory = Rgba.fromHex(0x8C5E39)
        val darkSteel = Rgba.fromHex(0x4E5760)
        val brightSteel = Rgba.fromHex(0x9BA6B0)
        when (prop) {
            "pickaxe" -> {
                b.setMaterial(Farm3DMaterial.WOOD)
                b.addCylinder(0f, -0.92f, 0f, 0.026f, 0.030f, 1.12f, hickory, segments = 10, gloss = 0.14f)
                b.addCylinder(0f, -0.08f, 0f, 0.033f, 0.033f, 0.16f, Rgba.fromHex(0x4B3222), segments = 10)
                b.setMaterial(Farm3DMaterial.METAL)
                b.addRoundedBox(0f, -0.84f, 0f, 0.092f, 0.102f, 0.138f, darkSteel, bevel = 0.02f, gloss = 0.58f)
                b.push()
                b.translate(0f, -0.84f, -0.06f); b.rotateX(-106f)
                b.addCylinder(0f, 0f, 0f, 0.042f, 0.024f, 0.24f, darkSteel, 8, gloss = 0.62f)
                b.push(); b.translate(0f, 0.24f, 0f); b.rotateX(-18f)
                b.addCone(0f, 0f, 0f, 0.026f, 0.20f, brightSteel, 8, gloss = 0.78f)
                b.pop(); b.pop()
                b.push()
                b.translate(0f, -0.84f, 0.06f); b.rotateX(98f)
                b.addRoundedBoxFromBase(0f, 0f, 0f, 0.070f, 0.24f, 0.026f, darkSteel.shade(1.06f), bevel = 0.008f, gloss = 0.62f)
                b.addRoundedBoxFromBase(0f, 0.22f, 0f, 0.086f, 0.07f, 0.014f, brightSteel, bevel = 0.004f, gloss = 0.80f)
                b.pop()
            }
            "rake" -> {
                b.setMaterial(Farm3DMaterial.WOOD)
                b.addCylinder(0f, -1.08f, 0f, 0.022f, 0.024f, 1.36f, Rgba.fromHex(0xA47348), segments = 10, gloss = 0.14f)
                b.addCylinder(0f, -0.08f, 0f, 0.028f, 0.028f, 0.16f, Rgba.fromHex(0x4B3222), segments = 10)
                b.setMaterial(Farm3DMaterial.METAL)
                b.addCylinder(0f, -1.08f, 0f, 0.028f, 0.028f, 0.11f, brightSteel, 10, gloss = 0.70f)
                b.push(); b.translate(-0.08f, -0.98f, 0f); b.rotateZ(42f); b.addCylinder(0f, -0.14f, 0f, 0.012f, 0.012f, 0.16f, darkSteel, 6, gloss = 0.65f); b.pop()
                b.push(); b.translate(0.08f, -0.98f, 0f); b.rotateZ(-42f); b.addCylinder(0f, -0.14f, 0f, 0.012f, 0.012f, 0.16f, darkSteel, 6, gloss = 0.65f); b.pop()
                b.addRoundedBox(0f, -1.08f, -0.01f, 0.56f, 0.040f, 0.048f, darkSteel, bevel = 0.01f, gloss = 0.66f)
                for (i in 0..5) {
                    b.push(); b.translate(-0.25f + i * 0.10f, -1.08f, -0.02f); b.rotateX(-90f)
                    b.addCone(0f, 0f, 0f, 0.015f, 0.21f, brightSteel, 6, gloss = 0.78f); b.pop()
                }
            }
            "watering_can" -> {
                // Top grip handle passes directly through palm (0, 0, 0); body hangs naturally underneath!
                val isPouring = action in listOf("water", "water_crop", "fill_corner_bowl")
                val pourTilt = if (isPouring) 28f + sin(animTime * 4.6f) * 7f else 10f
                b.push()
                b.rotateX(-totalArmPitchDeg + pourTilt)
                b.setMaterial(Farm3DMaterial.METAL)
                val tinC = Rgba.fromHex(0x3D8BB8)
                val brassRose = Rgba.fromHex(0xD8B45B)
                // Handle crossbar right inside closed palm
                b.addRoundedBoxFromBase(0f, -0.022f, 0f, 0.036f, 0.044f, 0.24f, darkSteel, bevel = 0.010f, gloss = 0.65f)
                // Front & rear handle posts dropping down to can rim
                b.addBoxFromBase(0f, -0.12f, -0.108f, 0.028f, 0.12f, 0.028f, darkSteel, snowMask = 0f, gloss = 0.6f)
                b.addBoxFromBase(0f, -0.12f, 0.108f, 0.028f, 0.12f, 0.028f, darkSteel, snowMask = 0f, gloss = 0.6f)
                // Galvanized tin can cylinder hanging cleanly below handle
                b.addCylinder(0f, -0.37f, 0.0f, 0.155f, 0.140f, 0.26f, tinC, 14, gloss = 0.55f)
                b.addCylinder(0f, -0.13f, 0.0f, 0.143f, 0.146f, 0.028f, brightSteel, 14, gloss = 0.72f)
                // Forward angled pouring spout & brass rose nozzle
                b.push(); b.translate(0f, -0.28f, 0.12f); b.rotateX(58f)
                b.addCylinder(0f, 0f, 0f, 0.032f, 0.022f, 0.34f, tinC.shade(1.12f), 10, gloss = 0.6f)
                b.addCylinder(0f, 0.31f, 0f, 0.026f, 0.068f, 0.068f, brassRose, 12, gloss = 0.78f)
                if (isPouring) {
                    b.setMaterial(Farm3DMaterial.PLAIN)
                    val waterC = Rgba(0.42f, 0.80f, 0.98f, 0.86f)
                    for (drop in 0..3) {
                        val frac = ((animTime * 2.8f + drop * 0.25f) % 1f)
                        val dist = 0.38f + frac * 0.42f
                        val ox = sin(drop * 2.3f + animTime * 5f) * (0.028f + frac * 0.045f)
                        val oy = -frac * frac * 0.16f
                        b.addEllipsoid(ox, dist, oy, 0.024f, 0.046f, 0.024f, waterC, 4, 6, gloss = 0.82f)
                    }
                }
                b.pop(); b.pop()
            }
            "water_bucket" -> {
                val pourTilt = if (action == "pour_water") 56f + sin(animTime * 4.4f) * 8f else 0f
                b.push()
                b.rotateX(-totalArmPitchDeg + pourTilt)
                b.setMaterial(Farm3DMaterial.METAL)
                // Wire bail handle top rests directly inside palm (0, 0, 0) so bucket hangs straight down by gravity
                b.addRoundedBoxFromBase(0f, -0.011f, 0f, 0.28f, 0.022f, 0.022f, darkSteel, bevel = 0.005f, gloss = 0.65f)
                b.addBoxFromBase(-0.135f, -0.11f, 0f, 0.020f, 0.11f, 0.020f, darkSteel, snowMask = 0f)
                b.addBoxFromBase(0.135f, -0.11f, 0f, 0.020f, 0.11f, 0.020f, darkSteel, snowMask = 0f)
                b.setMaterial(Farm3DMaterial.WOOD)
                b.addHollowCylinder(0f, -0.34f, 0f, outerRBot = 0.120f, outerRTop = 0.148f, innerR = 0.112f, height = 0.24f, color = Rgba.fromHex(0x9E6D46), segments = 12, innerColor = Rgba.fromHex(0x523622))
                b.addInnerDisk(0f, -0.31f, 0f, 0.110f, Rgba.fromHex(0x523622), 10)
                b.setMaterial(Farm3DMaterial.METAL)
                // Hollow bands, not capped cylinders: keep the empty interior and water surface visible.
                b.addHollowCylinder(0f, -0.29f, 0f, 0.133f, 0.135f, 0.116f, 0.022f, darkSteel, 12, gloss = 0.65f)
                b.addHollowCylinder(0f, -0.16f, 0f, 0.147f, 0.150f, 0.116f, 0.024f, darkSteel, 12, gloss = 0.65f)
                if (waterBucketFilled) b.addInnerDisk(0f, -0.145f, 0f, 0.115f, Rgba(0.24f, 0.65f, 0.84f), 12, gloss = 0.80f, matId = Farm3DMaterial.PLAIN)
                if (action == "pour_water") {
                    // Visible water arc pouring directly from the bucket rim into the target barrel/bowl
                    b.setMaterial(Farm3DMaterial.PLAIN)
                    b.addCylinder(0f, -0.22f, 0.16f, 0.024f, 0.042f, 0.34f, Rgba(0.30f, 0.72f, 0.94f, 0.85f), 8, gloss = 0.9f)
                }
                b.pop()
            }
            "meal_plate" -> {
                b.push()
                b.rotateX(-totalArmPitchDeg)
                b.setMaterial(Farm3DMaterial.CERAMIC)
                // Wide ceramic plate carried level in front of palms
                b.addCylinder(0f, -0.02f, 0.06f, 0.145f, 0.175f, 0.032f, Rgba.fromHex(0xFAF4E8), 14, gloss = 0.78f)
                b.addInnerDisk(0f, 0.014f, 0.06f, 0.138f, Rgba.fromHex(0xEDE2CF), 12, gloss = 0.5f)
                // Warm served meal mound & savory garnish
                b.setMaterial(Farm3DMaterial.PLAIN)
                b.addEllipsoid(0f, 0.048f, 0.06f, 0.110f, 0.048f, 0.098f, Rgba.fromHex(0xC96F38), 6, 12, gloss = 0.35f)
                b.addEllipsoid(-0.04f, 0.072f, 0.08f, 0.036f, 0.024f, 0.036f, Rgba.fromHex(0x5F9E4A), 5, 8)
                b.addEllipsoid(0.04f, 0.070f, 0.04f, 0.034f, 0.022f, 0.034f, Rgba.fromHex(0xE8B94A), 5, 8)
                b.pop()
            }
            "broom" -> {
                b.setMaterial(Farm3DMaterial.WOOD)
                b.addCylinder(0f, -0.96f, 0f, 0.022f, 0.024f, 1.18f, Rgba.fromHex(0x9E6F46), 10, gloss = 0.12f)
                b.addCylinder(0f, -0.08f, 0f, 0.028f, 0.028f, 0.16f, Rgba.fromHex(0x4B3222), segments = 10)
                b.setMaterial(Farm3DMaterial.FABRIC)
                b.addCylinder(0f, -0.94f, 0f, 0.062f, 0.048f, 0.08f, Rgba.fromHex(0xB85942), 12)
                b.addCone(0f, -1.24f, 0f, 0.18f, 0.34f, Rgba.fromHex(0xD8AE5A), 14, matId = Farm3DMaterial.WICKER_STRAW)
            }
            "ladle" -> {
                b.push()
                if (!isSkinnedSocket) b.rotateX(-totalArmPitchDeg + 38f)
                b.setMaterial(Farm3DMaterial.WOOD)
                b.addCylinder(0f, -0.44f, 0f, 0.017f, 0.019f, 0.56f, Rgba.fromHex(0xBA8B55), 8, gloss = 0.20f)
                b.addEllipsoid(0f, -0.46f, 0.02f, 0.074f, 0.040f, 0.074f, Rgba.fromHex(0xC99862), 6, 10, gloss = 0.25f)
                b.pop()
            }
            "cup" -> {
                b.push()
                b.rotateX(-totalArmPitchDeg - 4f)
                b.setMaterial(Farm3DMaterial.CERAMIC)
                // Handle sits directly inside closed palm (0, 0, 0) with mug body forward along +Z
                b.addRoundedBoxFromBase(0f, -0.032f, 0.010f, 0.020f, 0.064f, 0.038f, Rgba.fromHex(0xFAF5EC), bevel = 0.008f, gloss = 0.72f)
                b.addCylinder(0f, -0.06f, 0.076f, 0.050f, 0.060f, 0.120f, Rgba.fromHex(0xFAF5EC), 12, gloss = 0.72f)
                b.addInnerDisk(0f, 0.052f, 0.076f, 0.048f, Rgba.fromHex(0x9C441E), 10, gloss = 0.85f, matId = Farm3DMaterial.PLAIN)
                b.pop()
            }
            "seed_pouch" -> {
                b.setMaterial(Farm3DMaterial.FABRIC)
                b.addEllipsoid(0f, -0.02f, 0.00f, 0.092f, 0.112f, 0.078f, Rgba.fromHex(0xC8A068), 6, 12)
            }
            "axe" -> {
                b.setMaterial(Farm3DMaterial.WOOD)
                b.addCylinder(0f, -0.82f, 0f, 0.024f, 0.030f, 1.02f, hickory, 8)
                b.addCylinder(0f, -0.08f, 0f, 0.032f, 0.032f, 0.16f, Rgba.fromHex(0x4B3222), 8)
                b.setMaterial(Farm3DMaterial.METAL)
                b.addRoundedBox(0f, -0.78f, -0.09f, 0.052f, 0.17f, 0.23f, brightSteel, bevel = 0.015f, gloss = 0.76f)
            }
            "shovel" -> {
                b.setMaterial(Farm3DMaterial.WOOD)
                b.addCylinder(0f, -0.92f, 0f, 0.024f, 0.028f, 1.08f, hickory, 8)
                b.addCylinder(0f, -0.08f, 0f, 0.031f, 0.031f, 0.16f, Rgba.fromHex(0x4B3222), 8)
                b.push(); b.translate(0f, -0.96f, 0f); b.rotateX(-18f)
                b.setMaterial(Farm3DMaterial.METAL)
                b.addRoundedBox(0f, -0.04f, -0.02f, 0.24f, 0.26f, 0.032f, brightSteel, bevel = 0.01f, gloss = 0.65f)
                b.pop()
            }
            "tv_remote" -> {
                b.setMaterial(Farm3DMaterial.PLAIN)
                b.addRoundedBox(0f, -0.05f, 0f, 0.060f, 0.15f, 0.024f, Rgba.fromHex(0x282C34), bevel = 0.008f)
                b.addBox(0f, -0.09f, 0.016f, 0.018f, 0.018f, 0.008f, Rgba.fromHex(0xE04F4F))
            }
            "popcorn_bowl" -> {
                b.push()
                b.rotateX(-totalArmPitchDeg - 4f)
                b.setMaterial(Farm3DMaterial.CERAMIC)
                b.addCylinder(0f, -0.03f, 0.04f, 0.078f, 0.108f, 0.140f, Rgba.fromHex(0xC9473E), 12)
                b.addCylinder(0f, 0.03f, 0.04f, 0.094f, 0.102f, 0.032f, Rgba.fromHex(0xFAF4E8), 12, matId = Farm3DMaterial.PLAIN)
                b.setMaterial(Farm3DMaterial.PLAIN)
                b.addEllipsoid(0f, 0.122f, 0.04f, 0.088f, 0.046f, 0.088f, Rgba.fromHex(0xFBE8A6), 5, 8)
                b.addEllipsoid(-0.04f, 0.152f, 0.02f, 0.042f, 0.036f, 0.042f, Rgba.fromHex(0xFFF3BF), 4, 6)
                b.addEllipsoid(0.04f, 0.148f, 0.06f, 0.040f, 0.034f, 0.040f, Rgba.fromHex(0xF7D774), 4, 6)
                b.pop()
            }
            "chef_knife" -> {
                b.push()
                if (!isSkinnedSocket) b.rotateX(-totalArmPitchDeg - 65f)
                b.setMaterial(Farm3DMaterial.WOOD)
                b.addRoundedBox(0f, -0.025f, 0f, 0.042f, 0.15f, 0.045f, hickory, bevel = 0.008f)
                b.setMaterial(Farm3DMaterial.METAL)
                b.addRoundedBox(0f, -0.10f, 0f, 0.055f, 0.035f, 0.070f, darkSteel, bevel = 0.004f)
                b.addRoundedBox(0f, -0.25f, 0.025f, 0.025f, 0.27f, 0.090f, brightSteel, bevel = 0.004f, gloss = 0.75f)
                b.addRoundedBox(0f, -0.25f, -0.018f, 0.018f, 0.26f, 0.012f, Rgba.fromHex(0xDEE7EC), bevel = 0.003f)
                b.pop()
            }
            "paint_roller" -> {
                b.setMaterial(Farm3DMaterial.WOOD)
                b.addCylinder(0f, -0.24f, 0f, 0.022f, 0.024f, 0.34f, Rgba.fromHex(0xC98D46), 8)
                b.setMaterial(Farm3DMaterial.METAL)
                b.addCylinder(0f, -0.52f, 0f, 0.012f, 0.012f, 0.30f, brightSteel, 6)
                b.addBoxFromBase(0.08f, -0.54f, 0f, 0.16f, 0.018f, 0.018f, brightSteel, snowMask = 0f)
                b.setMaterial(Farm3DMaterial.FABRIC)
                b.push()
                b.translate(0.10f, -0.54f, 0f)
                b.rotateZ(90f)
                b.addCylinder(0f, -0.14f, 0f, 0.068f, 0.068f, 0.28f, Rgba.fromHex(0xF6F2E8), 12)
                b.pop()
            }
            "hammer" -> {
                b.setMaterial(Farm3DMaterial.WOOD)
                b.addCylinder(0f, -0.34f, 0f, 0.020f, 0.024f, 0.42f, hickory, 8)
                b.setMaterial(Farm3DMaterial.METAL)
                b.addRoundedBox(0f, -0.34f, 0.02f, 0.065f, 0.072f, 0.20f, darkSteel, bevel = 0.01f, gloss = 0.72f)
            }
            "meal_plate" -> {
                b.push()
                b.rotateX(-totalArmPitchDeg)
                b.translate(0.11f, -0.02f, 0.08f)
                b.setMaterial(Farm3DMaterial.CERAMIC)
                b.addCylinder(0f, -0.01f, 0f, 0.165f, 0.19f, 0.032f, Rgba.fromHex(0xF6F2E8), segments = 16, gloss = 0.62f)
                b.setMaterial(Farm3DMaterial.PLAIN)
                b.addEllipsoid(0f, 0.032f, 0f, 0.12f, 0.048f, 0.12f, Rgba.fromHex(0xD98B3E), stacks = 5, slices = 12, gloss = 0.24f)
                b.addEllipsoid(-0.04f, 0.056f, 0.02f, 0.035f, 0.024f, 0.032f, Rgba.fromHex(0x5E9A46), stacks = 4, slices = 8)
                b.addEllipsoid(0.045f, 0.054f, -0.025f, 0.032f, 0.022f, 0.030f, Rgba.fromHex(0xD6533D), stacks = 4, slices = 8)
                b.pop()
            }
        }
    }

    /**
     * Anatomically proportioned 3D farm animals with articulated 2-segment legs,
     * diagonal 4-beat walk/trot gaits, breathing rib expansion, and expressive ears/tails.
     */
    fun buildPet(
        b: Farm3DMeshBuilder,
        pet: GardenPet,
        wx: Float,
        wy: Float,
        wz: Float,
        yawDeg: Float,
        isMoving: Boolean,
        animTime: Float,
        isBeingPetted: Boolean = false,
        showHorseSaddle: Boolean = false
    ) {
        val colorDef = FarmLifeCatalog.petColorById(pet.species, pet.colorVariant)
        val coat = Rgba.fromCompose(colorDef.swatch)
        val dark = Rgba.fromHex(0x26201D)
        val gold = Rgba.fromHex(0xECC45E)
        val blush = Rgba.fromHex(0xE89B96)
        val isSleeping = !isMoving && !isBeingPetted && pet.routineState == "sleep"
        val isDrinking = !isMoving && !isBeingPetted && (pet.routineState == "drink" || pet.routineState == "eat")
        val isPotty = !isMoving && !isBeingPetted && pet.routineState == "potty"
        val breath = sin(animTime * 2.1f)
        val gaitPh = animTime * (if (pet.species == "horse") 7.8f else 9.4f)
        val s0 = sin(gaitPh); val c0 = cos(gaitPh)
        val sleepDrop = if (isSleeping) when (pet.species) {
            "horse" -> -0.60f
            "sheep" -> -0.26f
            "dog" -> -0.22f
            "cat" -> -0.14f
            else -> -0.14f
        } else 0f
        val pottyDrop = if (isPotty) -0.07f else 0f
        val happyHop = when {
            isBeingPetted -> abs(sin(animTime * 8.5f)) * 0.06f
            pet.mood == "playful" && isMoving -> abs(sin(animTime * 6.5f)) * 0.05f
            else -> 0f
        }
        val drinkBob = if (isDrinking) abs(sin(animTime * 5.0f)) * 7f else 0f

        b.push()
        b.translate(wx, wy + happyHop + sleepDrop + pottyDrop, wz)
        b.rotateY(yawDeg)

        when (pet.species) {
            "horse" -> {
                // Realistic equine proportions (~1.48m withers; legs ~54% of height = 0.84m!)
                val legC = coat.shade(0.88f)
                val breathS = 1f + breath * 0.02f
                b.setMaterial(Farm3DMaterial.FABRIC)
                // Barrel ribcage + chest + croup/quarters
                b.addEllipsoid(0f, 1.12f, 0.02f, 0.28f * breathS, 0.29f * breathS, 0.62f, coat, 8, 14, gloss = 0.14f)
                b.addEllipsoid(0f, 1.15f, 0.44f, 0.26f, 0.28f, 0.27f, coat.shade(1.03f), 7, 12, gloss = 0.14f)
                b.addEllipsoid(0f, 1.18f, -0.44f, 0.27f, 0.27f, 0.30f, coat.shade(0.96f), 7, 12, gloss = 0.14f)
                // Withers ridge
                b.addEllipsoid(0f, 1.38f, 0.34f, 0.16f, 0.10f, 0.22f, coat.shade(1.02f), 5, 10)
                if (showHorseSaddle) {
                    b.addRoundedBoxFromBase(0f, 1.24f, -0.02f, 0.56f, 0.22f, 0.52f, Rgba.fromHex(0x8C4331), bevel = 0.06f, gloss = 0.24f, matId = Farm3DMaterial.LEATHER)
                    b.addRoundedBoxFromBase(0f, 1.20f, -0.02f, 0.58f, 0.05f, 0.54f, gold, bevel = 0.014f, gloss = 0.78f, matId = Farm3DMaterial.METAL)
                }
                // Muscular arched neck & anatomically tapered equine skull
                b.push()
                b.translate(0f, 1.26f, 0.56f)
                val neckTilt = when {
                    isDrinking -> 56f + drinkBob
                    isSleeping -> 30f + breath * 2f
                    !isMoving -> 18f + 6f * sin(animTime * 1.2f)
                    else -> 22f + s0 * 4f
                }
                b.rotateX(neckTilt)
                b.addCapsuleLimb(0.16f, 0.11f, -0.68f, coat.shade(0.97f), 12)
                b.push()
                b.translate(0f, 0.68f, 0.06f)
                b.rotateX(34f)
                // Skull + long tapered muzzle + cheek/jaw + nostrils + alert ears
                b.addEllipsoid(0f, 0f, 0.06f, 0.118f, 0.135f, 0.185f, coat, 7, 12)
                b.addEllipsoid(0f, -0.03f, 0.29f, 0.072f, 0.072f, 0.145f, coat.shade(0.90f), 6, 10)
                b.addEllipsoid(-0.042f, -0.025f, 0.415f, 0.016f, 0.018f, 0.014f, dark, 4, 6)
                b.addEllipsoid(0.042f, -0.025f, 0.415f, 0.016f, 0.018f, 0.014f, dark, 4, 6)
                b.addEllipsoid(-0.105f, 0.048f, 0.10f, 0.020f, 0.024f, 0.018f, dark, 5, 8, gloss = 0.90f, matId = Farm3DMaterial.PLAIN)
                b.addEllipsoid(0.105f, 0.048f, 0.10f, 0.020f, 0.024f, 0.018f, dark, 5, 8, gloss = 0.90f, matId = Farm3DMaterial.PLAIN)
                val earTwitch = sin(animTime * 2.7f) * 5f
                b.push(); b.translate(-0.065f, 0.115f, -0.02f); b.rotateZ(12f + earTwitch); b.addCone(0f, 0f, 0f, 0.032f, 0.14f, coat, 8); b.pop()
                b.push(); b.translate(0.065f, 0.115f, -0.02f); b.rotateZ(-12f - earTwitch); b.addCone(0f, 0f, 0f, 0.032f, 0.14f, coat, 8); b.pop()
                b.pop()
                // Flowing layered mane crest
                b.addRoundedBoxFromBase(0f, 0.06f, -0.14f, 0.068f, 0.62f, 0.11f, dark, bevel = 0.028f, matId = Farm3DMaterial.HAIR)
                b.pop()
                // Multi-segment curved flowing equine tail
                b.push()
                b.translate(0f, 1.24f, -0.72f)
                val tailSway = sin(animTime * (if (isMoving) 7f else 2.2f)) * 12f
                b.rotateZ(tailSway); b.rotateX(-18f)
                b.addCapsuleLimb(0.072f, 0.056f, 0.36f, dark, 10, matId = Farm3DMaterial.HAIR)
                b.translate(0f, -0.34f, 0f); b.rotateX(12f)
                b.addCone(0f, -0.32f, 0f, 0.095f, 0.38f, dark.shade(1.08f), 10, matId = Farm3DMaterial.HAIR)
                b.pop()
                // 4 articulated 2-segment equine legs (upper leg -> knee/hock -> cannon -> hoof)
                listOf(-0.18f to 0.44f, 0.18f to 0.44f, -0.18f to -0.44f, 0.18f to -0.44f).forEachIndexed { i, (lx, lz) ->
                    val diagSign = if (i == 0 || i == 3) 1f else -1f
                    val upperP = if (isSleeping) 78f else if (isMoving) diagSign * s0 * 26f else 0f
                    val lowerP = if (isSleeping) 0f else if (isMoving) maxOf(0f, -diagSign * c0) * 34f else 0f
                    b.push()
                    b.translate(lx, 0.88f, lz)
                    b.rotateX(upperP)
                    b.addCapsuleLimb(0.072f, 0.048f, 0.42f, legC, 10, gloss = 0.08f, matId = Farm3DMaterial.FABRIC)
                    b.translate(0f, -0.41f, 0f)
                    b.rotateX(if (i >= 2) -lowerP * 0.65f else lowerP)
                    b.addCapsuleLimb(0.044f, 0.036f, 0.38f, legC.shade(0.94f), 10, gloss = 0.08f, matId = Farm3DMaterial.FABRIC)
                    b.addCylinder(0f, -0.46f, 0.01f, 0.056f, 0.046f, 0.10f, dark, 10, gloss = 0.35f, matId = Farm3DMaterial.WOOD)
                    b.pop()
                }
            }
            "dog" -> {
                // Proportional athletic canine (~0.56m shoulder)
                val breathS = 1f + breath * 0.02f
                b.setMaterial(Farm3DMaterial.FABRIC)
                b.addEllipsoid(0f, 0.48f, 0.06f, 0.165f * breathS, 0.165f * breathS, 0.25f, coat, 8, 14, gloss = 0.10f)
                b.addEllipsoid(0f, 0.47f, -0.18f, 0.145f, 0.135f, 0.20f, coat.shade(0.96f), 7, 12, gloss = 0.10f)
                b.addCylinder(0f, 0.53f, 0.26f, 0.108f, 0.108f, 0.045f, Rgba.fromHex(0xC65246), 12)
                b.addEllipsoid(0f, 0.49f, 0.37f, 0.026f, 0.026f, 0.018f, gold, 5, 8, gloss = 0.78f, matId = Farm3DMaterial.METAL)
                // Neck + proportional canine head & tapered snout
                b.push()
                b.translate(0f, 0.54f, 0.28f)
                b.rotateX(if (isDrinking) 34f + drinkBob else if (isSleeping) 22f else 0f)
                b.addCapsuleLimb(0.10f, 0.088f, -0.15f, coat.shade(0.98f), 10)
                b.translate(0f, 0.14f, 0.09f)
                b.addEllipsoid(0f, 0f, 0f, 0.118f, 0.112f, 0.135f, coat.shade(1.04f), 8, 14, gloss = 0.10f)
                b.addEllipsoid(-0.118f, -0.03f, -0.02f, 0.038f, 0.095f, 0.056f, coat.shade(0.84f), 6, 10)
                b.addEllipsoid(0.118f, -0.03f, -0.02f, 0.038f, 0.095f, 0.056f, coat.shade(0.84f), 6, 10)
                b.addEllipsoid(0f, -0.034f, 0.138f, 0.056f, 0.046f, 0.092f, coat.shade(0.95f), 6, 10)
                b.addEllipsoid(0f, -0.014f, 0.222f, 0.028f, 0.022f, 0.020f, dark, 5, 8, gloss = 0.88f, matId = Farm3DMaterial.PLAIN)
                b.addEllipsoid(-0.052f, 0.030f, 0.112f, 0.018f, 0.020f, 0.015f, dark, 5, 8, gloss = 0.92f, matId = Farm3DMaterial.PLAIN)
                b.addEllipsoid(0.052f, 0.030f, 0.112f, 0.018f, 0.020f, 0.015f, dark, 5, 8, gloss = 0.92f, matId = Farm3DMaterial.PLAIN)
                b.addEllipsoid(-0.048f, 0.038f, 0.123f, 0.006f, 0.006f, 0.005f, Rgba(1f, 1f, 1f), 4, 6, matId = Farm3DMaterial.PLAIN)
                b.addEllipsoid(0.056f, 0.038f, 0.123f, 0.006f, 0.006f, 0.005f, Rgba(1f, 1f, 1f), 4, 6, matId = Farm3DMaterial.PLAIN)
                b.pop()
                // Curved wagging tail
                b.push()
                b.translate(0f, 0.54f, -0.35f)
                b.rotateZ(if (isSleeping) 12f else sin(animTime * (if (isBeingPetted) 15f else 9f)) * 30f)
                b.rotateX(-38f)
                b.addCapsuleLimb(0.032f, 0.022f, -0.26f, coat.shade(0.92f), 8)
                b.pop()
                // 4 articulated 2-segment legs & paws
                listOf(-0.115f to 0.22f, 0.115f to 0.22f, -0.11f to -0.22f, 0.11f to -0.22f).forEachIndexed { i, (lx, lz) ->
                    val diagSign = if (i == 0 || i == 3) 1f else -1f
                    b.push()
                    b.translate(lx, 0.36f, lz)
                    if (isSleeping) {
                        b.rotateX(75f)
                    } else if (isPotty && i == 3) {
                        b.rotateZ(-52f)
                    } else {
                        b.rotateX(if (isMoving) diagSign * s0 * 28f else 0f)
                    }
                    b.addCapsuleLimb(0.044f, 0.034f, 0.18f, coat.shade(0.92f), 10)
                    b.translate(0f, -0.17f, 0f)
                    b.rotateX(if (!isSleeping && isMoving) maxOf(0f, -diagSign * c0) * 32f else 0f)
                    b.addCapsuleLimb(0.034f, 0.028f, 0.17f, coat.shade(0.88f), 10)
                    b.addEllipsoid(0f, -0.18f, 0.026f, 0.040f, 0.028f, 0.050f, coat.shade(0.97f), 5, 8)
                    b.pop()
                }
            }
            "cat" -> {
                // Sleek lithe feline proportions
                val breathS = 1f + breath * 0.02f
                b.setMaterial(Farm3DMaterial.FABRIC)
                b.addEllipsoid(0f, 0.32f, 0f, 0.125f * breathS, 0.118f * breathS, 0.245f, coat, 7, 14, gloss = 0.10f)
                b.addCylinder(0f, 0.36f, 0.20f, 0.078f, 0.078f, 0.030f, Rgba.fromHex(0x6C9A7A), 12)
                b.addEllipsoid(0f, 0.33f, 0.28f, 0.024f, 0.024f, 0.024f, gold, 5, 8, gloss = 0.80f, matId = Farm3DMaterial.METAL)
                b.push()
                b.translate(0f, 0.43f, 0.22f)
                b.rotateX(if (isDrinking) 28f + drinkBob else if (isSleeping) 20f else 0f)
                b.addEllipsoid(0f, 0f, 0f, 0.108f, 0.096f, 0.108f, coat.shade(1.04f), 8, 14, gloss = 0.10f)
                b.addCone(-0.068f, 0.072f, -0.01f, 0.038f, 0.098f, coat, 8)
                b.addCone(0.068f, 0.072f, -0.01f, 0.038f, 0.098f, coat, 8)
                b.addCone(-0.066f, 0.078f, 0.014f, 0.020f, 0.066f, blush, 6)
                b.addCone(0.066f, 0.078f, 0.014f, 0.020f, 0.066f, blush, 6)
                b.addEllipsoid(-0.044f, 0.014f, 0.096f, 0.016f, 0.018f, 0.012f, dark, 5, 8, gloss = 0.92f, matId = Farm3DMaterial.PLAIN)
                b.addEllipsoid(0.044f, 0.014f, 0.096f, 0.016f, 0.018f, 0.012f, dark, 5, 8, gloss = 0.92f, matId = Farm3DMaterial.PLAIN)
                b.addEllipsoid(-0.040f, 0.020f, 0.106f, 0.005f, 0.005f, 0.004f, Rgba(1f, 1f, 1f), 4, 6, matId = Farm3DMaterial.PLAIN)
                b.addEllipsoid(0.048f, 0.020f, 0.106f, 0.005f, 0.005f, 0.004f, Rgba(1f, 1f, 1f), 4, 6, matId = Farm3DMaterial.PLAIN)
                b.addEllipsoid(0f, -0.022f, 0.102f, 0.036f, 0.026f, 0.032f, coat.shade(0.96f), 5, 8)
                b.addEllipsoid(0f, -0.015f, 0.128f, 0.015f, 0.011f, 0.010f, Rgba.fromHex(0xE89898), 4, 6, gloss = 0.45f, matId = Farm3DMaterial.SKIN)
                b.pop()
                // S-curved graceful feline tail
                b.push()
                b.translate(0f, 0.36f, -0.22f)
                val catTail = if (isSleeping) 18f else sin(animTime * (if (isBeingPetted) 8f else 4.2f)) * 20f
                b.rotateZ(catTail); b.rotateX(-28f)
                b.addCapsuleLimb(0.026f, 0.022f, -0.19f, coat, 8)
                b.translate(0f, 0.18f, 0f); b.rotateX(36f)
                b.addCapsuleLimb(0.022f, 0.018f, -0.19f, coat.shade(1.04f), 8)
                b.pop()
                listOf(-0.082f to 0.16f, 0.082f to 0.16f, -0.082f to -0.16f, 0.082f to -0.16f).forEachIndexed { i, (lx, lz) ->
                    val diagSign = if (i == 0 || i == 3) 1f else -1f
                    b.push()
                    b.translate(lx, 0.24f, lz)
                    b.rotateX(if (isSleeping) 74f else if (isMoving) diagSign * s0 * 28f else 0f)
                    b.addCapsuleLimb(0.030f, 0.025f, 0.115f, coat.shade(0.92f), 10)
                    b.translate(0f, -0.11f, 0f)
                    b.rotateX(if (!isSleeping && isMoving) maxOf(0f, -diagSign * c0) * 30f else 0f)
                    b.addCapsuleLimb(0.024f, 0.022f, 0.115f, coat.shade(0.88f), 10)
                    b.addEllipsoid(0f, -0.12f, 0.015f, 0.030f, 0.020f, 0.038f, Rgba.fromHex(0xF8F3EE), 5, 8)
                    b.pop()
                }
            }
            "chicken" -> {
                val peck = when {
                    isDrinking -> 28f + drinkBob
                    isSleeping -> 12f
                    !isMoving && !isBeingPetted -> maxOf(0f, sin(animTime * 3.8f)) * 28f
                    else -> 0f
                }
                val walkBob = if (isMoving) abs(sin(animTime * 11f)) * 0.028f else 0f
                b.setMaterial(Farm3DMaterial.FABRIC)
                b.push()
                b.translate(0f, 0.26f + walkBob, 0f)
                b.rotateX(peck)
                // Contoured avian keel/breast + folded layered wings + tail fan
                b.addEllipsoid(0f, 0.08f, 0.01f, 0.165f, 0.155f, 0.215f, coat, 7, 14)
                b.addEllipsoid(-0.158f, 0.10f, -0.02f, 0.048f, 0.082f, 0.135f, coat.shade(0.92f), 6, 10)
                b.addEllipsoid(0.158f, 0.10f, -0.02f, 0.048f, 0.082f, 0.135f, coat.shade(0.92f), 6, 10)
                // Layered elevated tail plume
                b.push(); b.translate(0f, 0.16f, -0.20f); b.rotateX(-36f)
                b.addEllipsoid(0f, 0.08f, 0f, 0.055f, 0.12f, 0.042f, coat.shade(0.94f), 5, 8)
                b.addEllipsoid(-0.04f, 0.06f, -0.02f, 0.040f, 0.10f, 0.032f, coat.shade(0.88f), 4, 8)
                b.addEllipsoid(0.04f, 0.06f, -0.02f, 0.040f, 0.10f, 0.032f, coat.shade(0.88f), 4, 8)
                b.pop()
                // Slender neck & proportional small head
                b.addCapsuleLimb(0.088f, 0.058f, -0.14f, coat.shade(1.02f), 10)
                b.addEllipsoid(0f, 0.27f, 0.145f, 0.082f, 0.084f, 0.092f, coat.shade(1.05f), 7, 12)
                b.addEllipsoid(-0.044f, 0.285f, 0.215f, 0.012f, 0.014f, 0.010f, dark, 4, 6, gloss = 0.90f, matId = Farm3DMaterial.PLAIN)
                b.addEllipsoid(0.044f, 0.285f, 0.215f, 0.012f, 0.014f, 0.010f, dark, 4, 6, gloss = 0.90f, matId = Farm3DMaterial.PLAIN)
                b.addEllipsoid(0f, 0.355f, 0.150f, 0.022f, 0.042f, 0.050f, Rgba.fromHex(0xDC4646), 5, 8, matId = Farm3DMaterial.SKIN)
                b.addEllipsoid(0f, 0.218f, 0.206f, 0.022f, 0.030f, 0.022f, Rgba.fromHex(0xDC4646), 4, 6, matId = Farm3DMaterial.SKIN)
                b.addCone(0f, 0.256f, 0.218f, 0.030f, 0.085f, Rgba.fromHex(0xEBB33C), 8, gloss = 0.30f, matId = Farm3DMaterial.WOOD)
                b.pop()
                if (!isSleeping) {
                    val legC = Rgba.fromHex(0xE5AB3C)
                    for ((i, lx) in listOf(-0.058f, 0.058f).withIndex()) {
                        b.push()
                        b.translate(lx, 0.24f, 0f)
                        b.rotateX(if (isMoving) (if (i == 0) s0 else -s0) * 28f else 0f)
                        b.addCylinder(0f, -0.24f, 0f, 0.016f, 0.018f, 0.24f, legC, 8, matId = Farm3DMaterial.SKIN)
                        b.addRoundedBoxFromBase(0f, -0.24f, 0.035f, 0.055f, 0.018f, 0.095f, legC.shade(0.92f), bevel = 0.006f, matId = Farm3DMaterial.SKIN)
                        b.pop()
                    }
                }
            }
            else -> { // sheep — realistic ovine body with fuller fleece & articulated dark legs
                val woolDark = coat.shade(0.94f)
                val darkSkin = Rgba.fromHex(0x423D3B)
                val breathS = 1f + breath * 0.018f
                b.setMaterial(Farm3DMaterial.FABRIC)
                b.addEllipsoid(0f, 0.64f, 0f, 0.34f * breathS, 0.30f * breathS, 0.48f, coat, 8, 14)
                b.addEllipsoid(-0.22f, 0.68f, 0.16f, 0.22f, 0.21f, 0.25f, woolDark, 6, 12)
                b.addEllipsoid(0.22f, 0.68f, -0.10f, 0.22f, 0.21f, 0.25f, woolDark, 6, 12)
                b.addEllipsoid(0f, 0.86f, 0.06f, 0.24f, 0.16f, 0.29f, coat.shade(1.03f), 6, 12)
                b.addEllipsoid(0f, 0.62f, -0.49f, 0.088f, 0.105f, 0.072f, coat.shade(0.96f), 5, 8)
                // Neck + proportional dark ovine head & drooping ears
                b.push()
                b.translate(0f, 0.72f, 0.44f)
                b.rotateX(if (isDrinking) 36f + drinkBob else if (isSleeping) 22f else 0f)
                b.addCapsuleLimb(0.135f, 0.105f, -0.18f, coat.shade(0.98f), 10)
                b.translate(0f, 0.10f, 0.14f)
                b.addEllipsoid(0f, 0f, 0f, 0.135f, 0.132f, 0.195f, darkSkin, 7, 12, matId = Farm3DMaterial.SKIN)
                b.addEllipsoid(0f, -0.02f, 0.165f, 0.085f, 0.074f, 0.095f, darkSkin.shade(1.08f), 6, 10, matId = Farm3DMaterial.SKIN)
                b.addEllipsoid(0f, 0.11f, -0.04f, 0.118f, 0.078f, 0.110f, coat, 6, 10)
                b.addEllipsoid(-0.068f, 0.032f, 0.145f, 0.020f, 0.022f, 0.015f, Rgba(1f, 1f, 1f), 4, 8, gloss = 0.85f, matId = Farm3DMaterial.PLAIN)
                b.addEllipsoid(0.068f, 0.032f, 0.145f, 0.020f, 0.022f, 0.015f, Rgba(1f, 1f, 1f), 4, 8, gloss = 0.85f, matId = Farm3DMaterial.PLAIN)
                b.addEllipsoid(-0.068f, 0.032f, 0.157f, 0.011f, 0.012f, 0.009f, dark, 4, 6, gloss = 0.90f, matId = Farm3DMaterial.PLAIN)
                b.addEllipsoid(0.068f, 0.032f, 0.157f, 0.011f, 0.012f, 0.009f, dark, 4, 6, gloss = 0.90f, matId = Farm3DMaterial.PLAIN)
                b.addEllipsoid(-0.16f, 0.03f, -0.04f, 0.075f, 0.032f, 0.045f, darkSkin, 4, 8, matId = Farm3DMaterial.SKIN)
                b.addEllipsoid(0.16f, 0.03f, -0.04f, 0.075f, 0.032f, 0.045f, darkSkin, 4, 8, matId = Farm3DMaterial.SKIN)
                b.pop()
                listOf(-0.16f to 0.27f, 0.16f to 0.27f, -0.16f to -0.27f, 0.16f to -0.27f).forEachIndexed { i, (lx, lz) ->
                    val diagSign = if (i == 0 || i == 3) 1f else -1f
                    b.push()
                    b.translate(lx, 0.42f, lz)
                    b.rotateX(if (isSleeping) 74f else if (isMoving) diagSign * s0 * 24f else 0f)
                    b.addCapsuleLimb(0.048f, 0.038f, 0.21f, darkSkin, 10, matId = Farm3DMaterial.SKIN)
                    b.translate(0f, -0.20f, 0f)
                    b.rotateX(if (!isSleeping && isMoving) maxOf(0f, -diagSign * c0) * 26f else 0f)
                    b.addCapsuleLimb(0.038f, 0.032f, 0.19f, darkSkin.shade(0.92f), 10, matId = Farm3DMaterial.SKIN)
                    b.addCylinder(0f, -0.22f, 0.01f, 0.044f, 0.038f, 0.048f, dark, 8, matId = Farm3DMaterial.WOOD)
                    b.pop()
                }
            }
        }

        b.pop()
    }

    fun buildPetMess(
        b: Farm3DMeshBuilder,
        waterB: Farm3DMeshBuilder,
        pet: GardenPet,
        animTime: Float
    ) {
        if (!pet.needsClean) return
        val mx = Farm3DWorld.normToWorldX(pet.messPosX)
        val mz = Farm3DWorld.normToWorldZ(pet.messPosY)
        val my = Farm3DWorld.floorYAt(mx, mz)
        val pulse = 0.94f + 0.08f * sin(animTime * 4.5f)
        if (pet.species == "dog" || pet.species == "cat") {
            val r = (if (pet.species == "dog") 0.30f else 0.22f) * pulse
            b.addDisc(mx, my + 0.014f, mz, r * 1.12f, Rgba.fromHex(0x6D8C48), segments = 14, gloss = 0.08f, matId = Farm3DMaterial.GRASS)
            waterB.addWaterDisc(
                cx = mx, y = my + 0.026f, cz = mz, rx = r, rz = r * 0.88f,
                centerColor = Rgba(0.95f, 0.80f, 0.20f, 0.82f),
                edgeColor = Rgba(0.99f, 0.88f, 0.42f, 0.45f),
                segments = 16, gloss = 0.86f
            )
        } else {
            val s = when (pet.species) {
                "horse" -> 1.18f
                "sheep" -> 0.86f
                else -> 0.62f
            }
            val darkDung = Rgba.fromHex(0x5E4229)
            val strawBit = Rgba.fromHex(0xD2A958)
            b.setMaterial(Farm3DMaterial.SOIL)
            b.addEllipsoid(mx, my + 0.04f * s, mz, 0.14f * s, 0.07f * s, 0.12f * s, darkDung, 5, 10, gloss = 0.12f)
            b.addEllipsoid(mx + 0.10f * s, my + 0.03f * s, mz + 0.07f * s, 0.10f * s, 0.055f * s, 0.09f * s, darkDung.shade(1.10f), 4, 8, gloss = 0.12f)
            b.addEllipsoid(mx - 0.09f * s, my + 0.03f * s, mz - 0.05f * s, 0.09f * s, 0.05f * s, 0.08f * s, darkDung.shade(0.90f), 4, 8, gloss = 0.12f)
            b.addRoundedBoxFromBase(mx + 0.04f * s, my + 0.02f, mz - 0.08f * s, 0.16f * s, 0.025f, 0.035f, strawBit, bevel = 0.008f, matId = Farm3DMaterial.WICKER_STRAW)
            b.addDisc(mx, my + 0.014f, mz, 0.34f * s * pulse, Rgba.fromHex(0xC9A858), segments = 14, matId = Farm3DMaterial.WICKER_STRAW)
        }
    }

    /**
     * Front-only PG-13 soap-foam clusters over the required modest zone so nothing wraps awkwardly
     * around the character's back or waist.
     */
    private fun addFrontFoamCluster(
        b: Farm3DMeshBuilder,
        cy: Float,
        halfWidth: Float,
        frontZ: Float,
        puffHeight: Float,
        columns: Int,
        animTime: Float,
        white: Rgba,
        pearl: Rgba,
        isPelvis: Boolean
    ) {
        for (i in 0 until columns) {
            val t = if (columns <= 1) 0f else (i.toFloat() / (columns - 1)) * 2f - 1f
            val px = t * halfWidth
            val curveZ = frontZ * (1f - 0.28f * t * t)
            val bob = 0.004f * sin(animTime * 2.4f + i * 0.9f)
            val archScale = 1f - 0.22f * t * t
            val puffR = (if (isPelvis) 0.068f else 0.060f) * archScale + (i % 2) * 0.008f
            val puffH = puffHeight * (0.48f + (i % 2) * 0.08f) * archScale
            b.addEllipsoid(
                px, cy + bob, curveZ,
                puffR, puffH, 0.056f,
                if (i % 2 == 0) white else pearl,
                4, 8, gloss = 0.74f
            )
            // Soft lower tuck puff on the central front pelvis area for clean modest coverage
            if (isPelvis && kotlin.math.abs(t) <= 0.62f) {
                b.addEllipsoid(
                    px * 0.82f, cy - puffHeight * 0.34f + bob, curveZ * 0.86f,
                    puffR * 0.88f, puffH * 0.66f, 0.058f,
                    pearl,
                    4, 8, gloss = 0.72f
                )
            }
        }
    }

    /**
     * Minimal PG-13 soap-foam coverage aligned to animated skeletal torso sockets (`pelvis`,
     * `chest`, `upperChest`) during `bath` and `step_out_tub`:
     * - Front-only fluffy pearlescent soap-foam clusters (no back/waist wrap ring or solid cylinder).
     * - Female: covers front chest + front pelvis zones (shoulders, back, midriff, arms, legs bare).
     * - Male: covers front pelvis zone (chest, back, shoulders, abs, arms, legs bare).
     */
    fun buildSkinnedBathTowelAndSuds(
        b: Farm3DMeshBuilder,
        sockets: ResolvedActorSockets,
        yawDeg: Float,
        isFemale: Boolean,
        isInWater: Boolean,
        animTime: Float,
        sizeMorphWeight: Float = 0f
    ) {
        val pelvis = sockets.pelvis ?: return
        val chest = sockets.chest ?: Vec3(pelvis.x, pelvis.y + 0.23f, pelvis.z)
        val upperChest = sockets.upperChest ?: Vec3(chest.x, chest.y + 0.15f, chest.z)
        val upX = upperChest.x - pelvis.x
        val upY = (upperChest.y - pelvis.y).coerceAtLeast(0.18f)
        val upZ = upperChest.z - pelvis.z
        val yawRad = yawDeg * (PI.toFloat() / 180f)
        val fwdX = sin(yawRad)
        val fwdZ = cos(yawRad)
        val fwdDot = upX * fwdX + upZ * fwdZ
        val torsoLeanDeg = Math.toDegrees(atan2(fwdDot.toDouble(), upY.toDouble())).toFloat().coerceIn(-38f, 38f)
        val spineLen = sqrt(upX * upX + upY * upY + upZ * upZ).coerceIn(0.32f, 0.56f)
        val morphExpand = 1f + sizeMorphWeight.coerceIn(0f, 1f) * 0.14f

        val foamWhite = Rgba(0.99f, 0.995f, 1f)
        val foamPearl = Rgba(0.91f, 0.96f, 1f)

        b.push()
        b.translate(pelvis.x, pelvis.y, pelvis.z)
        b.rotateY(yawDeg)
        b.rotateX(torsoLeanDeg)
        b.setMaterial(Farm3DMaterial.PLAIN)

        // Front-only modest pelvis soap-foam patch for both female and male
        val pelvisCy = if (isInWater) 0.018f else 0.002f
        val pelvisHeight = if (isInWater) 0.19f else 0.21f
        addFrontFoamCluster(
            b = b,
            cy = pelvisCy,
            halfWidth = (if (isFemale) 0.118f else 0.116f) * morphExpand,
            frontZ = (if (isFemale) 0.122f else 0.120f) * morphExpand,
            puffHeight = pelvisHeight,
            columns = 5,
            animTime = animTime,
            white = foamWhite,
            pearl = foamPearl,
            isPelvis = true
        )

        if (isFemale) {
            // Front-only modest chest/bust soap-foam patch leaving back, shoulders, and midriff bare
            val chestCy = (spineLen * 0.88f).coerceIn(0.30f, 0.37f)
            addFrontFoamCluster(
                b = b,
                cy = chestCy,
                halfWidth = 0.114f * morphExpand,
                frontZ = 0.132f * morphExpand,
                puffHeight = 0.145f,
                columns = 5,
                animTime = animTime + 1.2f,
                white = foamWhite,
                pearl = foamPearl,
                isPelvis = false
            )
        }
        b.pop()

        if (isInWater) {
            b.setMaterial(Farm3DMaterial.PLAIN)
            sockets.rightHand?.let { rh ->
                val bob = 0.007f * sin(animTime * 3.1f)
                b.addEllipsoid(rh.x, rh.y + 0.02f + bob, rh.z, 0.052f, 0.034f, 0.052f, foamWhite, 4, 8, gloss = 0.72f)
            }
        }
    }
}
