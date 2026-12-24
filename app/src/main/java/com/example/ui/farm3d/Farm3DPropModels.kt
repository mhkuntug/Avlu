package com.example.ui.farm3d

import com.example.data.model.FarmSeason
import com.example.data.model.GardenDecor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Animal Crossing-style soft rounded 3D furniture & garden props (Sv.1 -> Sv.2 -> Sv.3),
 * dedicated glossy `bathroom_sink` vanity, rich foaming `bathtub`, outward-facing `toilet`,
 * plush rounded sofa/bed cushions, sunlit cloud foliage fruiting trees, and glowing move ring.
 */
object Farm3DPropModels {

    private val WOOD = Rgba.fromHex(0x9E6D46)
    private val WOOD_DARK = Rgba.fromHex(0x69462E)
    private val WOOD_LIGHT = Rgba.fromHex(0xCFA374)
    private val STONE = Rgba.fromHex(0x9C948A)
    private val STONE_LIGHT = Rgba.fromHex(0xC6BEB3)
    private val CREAM = Rgba.fromHex(0xFAF5EC)
    private val PORCELAIN = Rgba.fromHex(0xFCFAF6)
    private val METAL = Rgba.fromHex(0x6A747D)
    private val CHROME = Rgba.fromHex(0xCED8DF)
    private val GOLD = Rgba.fromHex(0xECC45E)
    private val TERRA = Rgba.fromHex(0xCC7052)
    private val LEAF = Rgba.fromHex(0x5DA052)

    fun buildDecorProp(
        b: Farm3DMeshBuilder,
        decor: GardenDecor,
        season: FarmSeason,
        animTime: Float,
        isNight: Boolean,
        isSelected: Boolean,
        isMoveMode: Boolean,
        isSofaOccupiedByTwo: Boolean,
        isBathtubOccupied: Boolean,
        treeStage: Int,
        treeHasFruit: Boolean,
        roofMode: String = "cutaway",
        includeDynamicFx: Boolean = true,
        waterB: Farm3DMeshBuilder? = null,
        waterTroughLevel: Float = 1.0f,
        woodshedLogCount: Int = 6,
        fireplaceWoodLevel: Int = 2,
        kitchenBarrelWater: Int = 0,
        cornerFeedBowlLevel: Float = 1.0f,
        cornerWaterBowlLevel: Float = 1.0f,
        coffeeTableItems: List<String> = emptyList(),
        wardrobeOpenAmount: Float = 0f,
        sofaBlanket: Boolean = false,
        bedQuiltClosed: Boolean = false,
        gardenBarrelWater: Int = 0,
        sofaBlanketProgress: Float = if (sofaBlanket) 1f else 0f,
        bedQuiltProgress: Float = if (bedQuiltClosed) 1f else 0f,
        coverOccupancy: Int = 0,
        parkedWheelbarrowLogs: Int = 0,
        treeGrowth01: Float? = null,
        houseLightsOn: Boolean = true,
        tvOn: Boolean = false,
        sprinklerOn: Boolean = true,
        readyMealsCount: Int = 0,
        servedMeals: List<com.example.data.model.ServedMeal> = emptyList(),
        onPickGeometryStart: (() -> Unit)? = null
    ) {
        val wx = Farm3DWorld.normToWorldX(decor.posX)
        val wz = Farm3DWorld.normToWorldZ(decor.posY)
        val fy = WallMount.decode(decor.wallMount)?.let { mount ->
            mountBounds(decor.accessoryId)?.let { wallBaseY(mount.wallId) + mount.bottom - it.low * decor.scale.toFloat() }
        } ?: Farm3DWorld.floorYAt(wx, wz)
        val lvl = decor.level.toInt().coerceIn(1, 3)

        b.push()
        b.translate(wx, fy, wz)
        b.rotateY(decor.rotationDeg.toFloat())
        val s = decor.scale.toFloat().coerceIn(0.45f, 2.0f)
        b.scale(if (decor.flipX) -s else s, s, s)

        waterB?.apply {
            push()
            translate(wx, fy, wz)
            rotateY(decor.rotationDeg.toFloat())
            scale(if (decor.flipX) -s else s, s, s)
        }

        b.setMaterial(Farm3DMaterial.PLAIN)

        // Selection ring + directional gizmo markers when moving
        if (isSelected && !isWallMountedDecor(decor.accessoryId)) {
            val ringC = if (isMoveMode) Rgba.fromHex(0x32D178) else Rgba.fromHex(0x60C280)
            b.addCylinder(0f, 0.02f, 0f, 1.12f, 1.06f, 0.055f, ringC, segments = 16, gloss = 0.3f)
            if (isMoveMode) {
                val arrowC = Rgba.fromHex(0xEFFBF3)
                listOf(0f to 1.28f, 0f to -1.28f, 1.28f to 0f, -1.28f to 0f).forEach { (ax, az) ->
                    b.addBoxFromBase(ax, 0.03f, az, 0.17f, 0.06f, 0.17f, arrowC)
                }
            }
        }

        onPickGeometryStart?.invoke()
        when (decor.accessoryId) {
            "fireplace" -> buildFireplace(b, lvl, animTime, roofMode, includeDynamicFx)
            "tv_stand" -> buildTvStand(b, lvl, isNight, animTime, tvOn, includeDynamicFx)
            "cozy_sofa" -> buildSofa(b, lvl, sofaBlanketProgress, coverOccupancy)
            "coffee_table" -> buildCoffeeTable(b, lvl, coffeeTableItems)
            "double_bed" -> buildDoubleBed(b, lvl, bedQuiltProgress, coverOccupancy)
            "wardrobe" -> buildWardrobe(b, wardrobeOpenAmount)
            "kitchen_counter" -> buildKitchenCounter(b, lvl, animTime, waterB ?: b)
            "kitchen_water_barrel" -> buildKitchenWaterBarrel(b, waterB ?: b, kitchenBarrelWater)
            "garden_water_barrel" -> buildKitchenWaterBarrel(b, waterB ?: b, gardenBarrelWater, isGardenBarrel = true)
            "bathroom_sink" -> buildBathroomSink(b, lvl, waterB ?: b)
            "toilet" -> buildToilet(b, lvl)
            "bathtub" -> buildBathtub(b, lvl, isBathtubOccupied, animTime, waterB ?: b)
            "sprinkler" -> buildSprinkler(b, lvl, if (sprinklerOn) animTime else 0f, includeDynamicFx && sprinklerOn)
            "lantern" -> buildLantern(b, lvl, isNight)
            "bench" -> buildBench(b, lvl)
            "birdbath" -> buildBirdbath(b, waterB ?: b)
            "fairy_lights" -> buildFairyLights(b, isNight)
            "ceramic_pot" -> buildCeramicPot(b)
            "fence" -> buildDecorFence(b)
            "blossom_bush" -> buildBlossomBush(b, season)
            "wishing_well" -> buildWishingWell(b, waterB ?: b, includeDynamicBucket = includeDynamicFx)
            "wheelbarrow" -> buildWheelbarrowStatic(b, carriedLogs = parkedWheelbarrowLogs)
            "woodshed" -> buildWoodshed(b, woodshedLogCount)
            "hay_bale" -> buildHayBale(b)
            "water_trough" -> buildWaterTrough(b, waterB ?: b, waterTroughLevel)
            "corner_feed_bowl" -> buildCornerBowl(b, waterB ?: b, isWater = false, fillLevel = cornerFeedBowlLevel)
            "corner_water_bowl" -> buildCornerBowl(b, waterB ?: b, isWater = true, fillLevel = cornerWaterBowlLevel)
            "gazebo" -> buildGazebo(b, lvl, isNight)
            "lamp_post" -> buildLampPost(b, lvl, isNight)
            "fence_lamp" -> buildFenceLamp(b, isNight)
            "lounge_set" -> buildLoungeSet(b, lvl)
            "patio_sofa_set" -> buildPatioSofaSet(b, lvl)
            "garden_planter" -> buildGardenPlanter(b, season)
            "tree_apple", "apple_tree" -> buildTree(b, "apple", season, treeStage, treeHasFruit, animTime, treeGrowth01)
            "tree_cherry" -> buildTree(b, "cherry", season, treeStage, treeHasFruit, animTime, treeGrowth01)
            "tree_lemon" -> buildTree(b, "lemon", season, treeStage, treeHasFruit, animTime, treeGrowth01)
            "tree_peach" -> buildTree(b, "peach", season, treeStage, treeHasFruit, animTime, treeGrowth01)
            "cypress_tree" -> buildCypressTree(b, treeStage, animTime, treeGrowth01)
            "rug_living" -> buildAreaRugProp(b, 3.65f, 2.40f, Rgba.fromHex(0xB86D56), Rgba.fromHex(0xE8D4B8), Rgba.fromHex(0x88A38E), withFringe = true)
            "rug_bedroom" -> buildAreaRugProp(b, 2.95f, 1.85f, Rgba.fromHex(0x7F9882), CREAM, Rgba.fromHex(0x5F7862), withFringe = true)
            "rug_bathroom" -> buildAreaRugProp(b, 1.42f, 0.78f, Rgba.fromHex(0x88B2C2), Rgba.fromHex(0xB4D2DE), Rgba.fromHex(0x88B2C2), withFringe = false)
            "nightstand" -> buildNightstandProp(b, isNight)
            "wall_art_botanical" -> buildWallArtProp(b, 0.92f, 0.72f, WOOD_DARK, Rgba.fromHex(0x88A992), isGoldFrame = false)
            "wall_art_landscape" -> buildWallArtProp(b, 1.08f, 0.82f, GOLD, Rgba.fromHex(0x6FA189), isGoldFrame = true)
            "bathroom_mirror" -> buildBathroomMirrorProp(b)
            "shower_head" -> buildShowerHeadProp(b)
            "towel_shelf" -> buildTowelShelfProp(b)
            "retro_fridge" -> buildRetroFridgeProp(b, servedMeals.filter { it.target == "retro_fridge" })
            "upper_cabinet" -> buildUpperCabinetProp(b)
            "range_hood" -> buildRangeHoodProp(b)
            "bookshelf" -> buildBookshelfProp(b)
            "kitchen_chair" -> buildKitchenChair(b)
            "light_switch" -> buildLightSwitch(b, houseLightsOn)
            "curtain" -> buildCurtainProp(b, decor.customSpec)
            "dining_table" -> buildDiningTableProp(b, servedMeals.filter { it.target == "dining_table" })
            "kitchen_bar" -> buildKitchenBarProp(b, servedMeals.filter { it.target == "kitchen_bar" })
            else -> buildTree(b, "oak", season, treeStage, false, animTime, treeGrowth01)
        }

        waterB?.pop()
        b.pop()
    }

    /**
     * Lightweight per-frame animated sub-parts (fireplace flame flicker & spinning sprinkler head)
     * drawn separately so static furniture/tree caches never rebuild every frame!
     */
    fun buildDynamicPropFx(
        b: Farm3DMeshBuilder,
        decor: GardenDecor,
        animTime: Float,
        fireplaceWoodLevel: Int = 2,
        wellAnimActive: Boolean = false,
        tvOn: Boolean = false,
        sprinklerOn: Boolean = true,
        fridgeOpenProgress: Float = 0f,
        curtainOpenProgress: Float = 0f,
        readyMealsCount: Int = 0
    ) {
        if (decor.accessoryId !in setOf(
                "fireplace", "sprinkler", "wishing_well", "tv_stand",
                "retro_fridge", "curtain", "kitchen_counter"
            )
        ) return
        val wx = Farm3DWorld.normToWorldX(decor.posX)
        val wz = Farm3DWorld.normToWorldZ(decor.posY)
        val fy = WallMount.decode(decor.wallMount)?.let { mount ->
            mountBounds(decor.accessoryId)?.let { wallBaseY(mount.wallId) + mount.bottom - it.low * decor.scale.toFloat() }
        } ?: Farm3DWorld.floorYAt(wx, wz)
        val lvl = decor.level.toInt().coerceIn(1, 3)
        val s = decor.scale.toFloat().coerceIn(0.45f, 2.0f)

        b.push()
        b.translate(wx, fy, wz)
        b.rotateY(decor.rotationDeg.toFloat())
        b.scale(if (decor.flipX) -s else s, s, s)
        when (decor.accessoryId) {
            "fireplace" -> if (fireplaceWoodLevel > 0) buildFireplaceFlames(b, animTime)
            "sprinkler" -> buildSprinklerHead(b, lvl, if (sprinklerOn) animTime else 0f)
            "wishing_well" -> buildAnimatedWellBucketAndCrank(b, animTime, wellAnimActive)
            "tv_stand" -> buildTvScreenDynamic(b, lvl, tvOn, animTime)
            "retro_fridge" -> buildRetroFridgeDoorDynamic(b, fridgeOpenProgress)
            "curtain" -> buildCurtainDrapesDynamic(b, curtainOpenProgress, decor.customSpec)
            "kitchen_counter" -> if (readyMealsCount > 0) buildReadyMealBadge(b, animTime)
        }
        b.pop()
    }

    private fun buildAnimatedWellBucketAndCrank(b: Farm3DMeshBuilder, t: Float, active: Boolean) {
        val phase = if (active) (sin(t * 2.6f) * 0.5f + 0.5f) else 0f // 0 = up, 1 = lowered into water
        val bucketY = 0.88f - phase * 0.56f
        val ropeLen = (1.56f - (bucketY + 0.28f)).coerceAtLeast(0.14f)
        val crankAngle = if (active) t * 240f else 0f

        b.push()
        b.translate(0.90f, 1.56f, 0f)
        b.rotateX(crankAngle)
        b.addRoundedBoxFromBase(0f, 0f, 0.12f, 0.055f, 0.055f, 0.26f, METAL, bevel = 0.01f, gloss = 0.6f, snowMask = 0f, matId = Farm3DMaterial.METAL)
        b.addCylinder(0.08f, -0.02f, 0.24f, 0.036f, 0.036f, 0.18f, WOOD_LIGHT, 8, matId = Farm3DMaterial.WOOD)
        b.pop()

        b.addCylinder(0f, bucketY + 0.26f, 0f, 0.024f, 0.024f, ropeLen, Rgba.fromHex(0xC6B284), 8, matId = Farm3DMaterial.FABRIC)
        // Iron arched wire bail handle
        b.addRoundedBoxFromBase(-0.155f, bucketY + 0.20f, 0f, 0.022f, 0.11f, 0.022f, METAL, bevel = 0.005f, gloss = 0.65f, matId = Farm3DMaterial.METAL)
        b.addRoundedBoxFromBase(0.155f, bucketY + 0.20f, 0f, 0.022f, 0.11f, 0.022f, METAL, bevel = 0.005f, gloss = 0.65f, matId = Farm3DMaterial.METAL)
        b.addRoundedBoxFromBase(0f, bucketY + 0.295f, 0f, 0.33f, 0.024f, 0.024f, METAL, bevel = 0.006f, gloss = 0.65f, matId = Farm3DMaterial.METAL)
        // Tapered wooden-stave bucket with dual iron hoops & recessed bottom
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addHollowCylinder(0f, bucketY, 0f, outerRBot = 0.135f, outerRTop = 0.168f, innerR = 0.128f, height = 0.25f, color = WOOD, segments = 14, innerColor = WOOD_DARK.shade(0.65f))
        b.addInnerDisk(0f, bucketY + 0.03f, 0f, 0.124f, WOOD_DARK.shade(0.75f), 12, matId = Farm3DMaterial.WOOD)
        // Subtle vertical stave ribs
        for (i in 0 until 8) {
            val a = i * (2f * PI.toFloat() / 8f)
            b.addBoxFromBase(cos(a) * 0.150f, bucketY + 0.01f, sin(a) * 0.150f, 0.024f, 0.23f, 0.024f, WOOD_DARK.shade(0.92f + (i % 2) * 0.10f), snowMask = 0f, matId = Farm3DMaterial.WOOD)
        }
        b.addCylinder(0f, bucketY + 0.055f, 0f, 0.146f, 0.146f, 0.026f, METAL, 14, gloss = 0.65f, matId = Farm3DMaterial.METAL)
        b.addCylinder(0f, bucketY + 0.19f, 0f, 0.166f, 0.166f, 0.028f, METAL, 14, gloss = 0.65f, matId = Farm3DMaterial.METAL)
        if (active) {
            b.addInnerDisk(0f, bucketY + 0.195f, 0f, 0.132f, Rgba(0.22f, 0.62f, 0.80f), 12, matId = Farm3DMaterial.PLAIN)
        }
    }

    private fun buildFireplaceFlames(b: Farm3DMeshBuilder, t: Float) {
        b.setMaterial(Farm3DMaterial.PLAIN)
        val f1 = 0.85f + 0.26f * sin(t * 11.2f)
        val f2 = 0.80f + 0.28f * cos(t * 14.5f + 1.2f)
        b.addCone(0f, 0.32f, 0.17f, 0.22f, 0.54f * f1, Rgba.fromHex(0xFF7724), 8)
        b.addCone(-0.09f, 0.32f, 0.19f, 0.14f, 0.42f * f2, Rgba.fromHex(0xFFBC38), 6)
        b.addCone(0.09f, 0.32f, 0.19f, 0.13f, 0.40f * f1, Rgba.fromHex(0xFFE678), 6)
    }

    private fun buildSprinklerHead(b: Farm3DMeshBuilder, lvl: Int, t: Float) {
        b.push()
        b.translate(0f, 0.70f + (lvl - 1) * 0.08f, 0f)
        b.rotateY(t * (95f + lvl * 25f))
        b.addBox(0f, 0f, 0f, 0.66f, 0.06f, 0.08f, GOLD, gloss = 0.75f, matId = Farm3DMaterial.METAL)
        b.addBox(0f, 0f, 0f, 0.08f, 0.06f, 0.66f, GOLD, gloss = 0.75f, matId = Farm3DMaterial.METAL)
        b.addCylinder(0f, -0.02f, 0f, 0.08f, 0.08f, 0.11f, CHROME, 8, gloss = 0.85f, matId = Farm3DMaterial.METAL)
        b.pop()
    }

    private fun buildFireplace(b: Farm3DMeshBuilder, lvl: Int, t: Float, roofMode: String, includeDynamicFx: Boolean = true) {
        val w = 1.65f + (lvl - 1) * 0.24f
        val h = 1.65f + (lvl - 1) * 0.22f
        val bodyC = if (lvl == 3) Rgba.fromHex(0xD8C9B8) else STONE

        // Hearth slab & stone masonry body
        b.setMaterial(Farm3DMaterial.STONE)
        b.addRoundedBoxFromBase(0f, 0f, 0.05f, w + 0.16f, 0.12f, 1.02f, STONE.shade(0.92f), bevel = 0.03f)
        b.addRoundedBoxFromBase(0f, 0.12f, 0.0f, w, 0.10f, 0.92f, STONE_LIGHT, bevel = 0.03f)
        b.addRoundedBoxFromBase(0f, 0.22f, -0.18f, w * 0.94f, h, 0.45f, bodyC, bevel = 0.05f)
        for (row in 0..3) {
            val by = 0.22f + row * (h * 0.18f)
            val blockShade = if (row % 2 == 0) 0.95f else 1.05f
            b.addRoundedBoxFromBase(-w * 0.34f, by, 0.12f, 0.38f, h * 0.17f, 0.48f, bodyC.shade(blockShade), bevel = 0.03f)
            b.addRoundedBoxFromBase(w * 0.34f, by, 0.12f, 0.38f, h * 0.17f, 0.48f, bodyC.shade(blockShade), bevel = 0.03f)
        }
        b.addRoundedBoxFromBase(0f, 0.22f + h * 0.58f, 0.12f, w * 0.56f, 0.22f, 0.46f, STONE_LIGHT.shade(0.96f), bevel = 0.04f)

        // Tapered stone masonry chimney shaft attached directly to fireplace so moving it moves chimney & smoke!
        val chBaseY = 0.22f + h * 0.72f
        val chTopY = when (roofMode) {
            "closed" -> 5.95f
            "cutaway" -> 3.75f
            else -> 2.35f
        }
        val chH = (chTopY - chBaseY).coerceAtLeast(0.45f)
        b.addRoundedBoxFromBase(0f, chBaseY, -0.22f, w * 0.60f, chH * 0.55f, 0.72f, bodyC.shade(1.02f), bevel = 0.04f, snowMask = 0.1f)
        b.addRoundedBoxFromBase(0f, chBaseY + chH * 0.50f, -0.22f, w * 0.52f, chH * 0.50f, 0.64f, bodyC.shade(0.98f), bevel = 0.04f, snowMask = 0.2f)
        // Corbelled stone cap & terracotta flue pot
        b.addRoundedBoxFromBase(0f, chTopY - 0.10f, -0.22f, w * 0.68f, 0.18f, 0.80f, STONE_LIGHT, bevel = 0.035f, snowMask = 1.0f)
        b.addCylinder(0f, chTopY + 0.06f, -0.22f, 0.21f, 0.17f, 0.34f, TERRA, segments = 12, snowMask = 0.2f, matId = Farm3DMaterial.ROOF)
        b.addCylinder(0f, chTopY + 0.38f, -0.22f, 0.22f, 0.22f, 0.06f, TERRA.shade(1.08f), segments = 12, snowMask = 0.4f, matId = Farm3DMaterial.ROOF)

        // Firebox interior brick backing & glowing embers
        b.setMaterial(Farm3DMaterial.BRICK)
        b.addBoxFromBase(0f, 0.22f, 0.04f, w * 0.48f, h * 0.52f, 0.28f, Rgba.fromHex(0x6C382A))
        b.setMaterial(Farm3DMaterial.PLAIN)
        b.addRoundedBoxFromBase(0f, 0.23f, 0.18f, w * 0.42f, 0.06f, 0.32f, Rgba.fromHex(0xDA4C1E), bevel = 0.02f)

        // Wooden mantelpiece & stacked firewood logs
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addRoundedBoxFromBase(0f, 0.22f + h * 0.72f, 0.06f, w + 0.10f, 0.08f, 0.64f, WOOD_DARK, bevel = 0.025f)
        b.addRoundedBoxFromBase(0f, 0.30f + h * 0.72f, 0.08f, w + 0.24f, 0.14f, 0.76f, if (lvl >= 2) WOOD_DARK else WOOD, bevel = 0.04f)
        b.push()
        b.translate(0f, 0.28f, 0.16f)
        b.rotateY(18f)
        b.addCylinder(-0.22f, 0f, 0f, 0.07f, 0.06f, 0.44f, WOOD_DARK, 10)
        b.pop()
        b.addRoundedBoxFromBase(0f, 0.27f, 0.16f, 0.54f, 0.11f, 0.12f, WOOD_DARK, bevel = 0.03f)

        // Brass poker stand
        b.setMaterial(Farm3DMaterial.METAL)
        b.addCylinder(w * 0.52f, 0f, 0.32f, 0.09f, 0.09f, 0.04f, METAL, 12, gloss = 0.55f)
        b.addCylinder(w * 0.52f, 0.04f, 0.32f, 0.02f, 0.02f, 0.62f, METAL, 8, gloss = 0.55f)
        b.addEllipsoid(w * 0.52f, 0.68f, 0.32f, 0.045f, 0.045f, 0.045f, GOLD, 5, 10, gloss = 0.78f)

        // Animated flames (drawn in dynamic FX pass when cached!)
        if (includeDynamicFx) {
            buildFireplaceFlames(b, t)
        }

        // Mantel clock, candles & framed artwork (explicit materials so METAL never leaks!)
        b.addRoundedBoxFromBase(0f, 0.44f + h * 0.72f, 0.10f, 0.30f, 0.22f, 0.14f, WOOD_DARK, bevel = 0.04f, matId = Farm3DMaterial.WOOD)
        b.setMaterial(Farm3DMaterial.PLAIN)
        b.addEllipsoid(0f, 0.55f + h * 0.72f, 0.18f, 0.075f, 0.075f, 0.022f, CREAM, 5, 10, gloss = 0.5f)
        if (lvl >= 2) {
            b.addCylinder(-0.52f, 0.44f + h * 0.72f, 0.14f, 0.055f, 0.055f, 0.24f, CREAM, 10, gloss = 0.3f)
            b.addEllipsoid(-0.52f, 0.73f + h * 0.72f, 0.14f, 0.04f, 0.07f, 0.04f, Rgba.fromHex(0xFFD85C), 4, 8)
            b.addCylinder(0.52f, 0.44f + h * 0.72f, 0.14f, 0.055f, 0.055f, 0.18f, CREAM, 10, gloss = 0.3f)
            b.addEllipsoid(0.52f, 0.67f + h * 0.72f, 0.14f, 0.04f, 0.06f, 0.04f, Rgba.fromHex(0xFFD85C), 4, 8)
        }
        if (lvl >= 3) {
            b.addRoundedBoxFromBase(0f, 0.72f + h * 0.72f, 0.12f, 0.98f, 0.64f, 0.08f, GOLD, bevel = 0.02f, gloss = 0.68f, matId = Farm3DMaterial.METAL)
            b.addRoundedBoxFromBase(0f, 0.78f + h * 0.72f, 0.15f, 0.82f, 0.52f, 0.05f, Rgba.fromHex(0x7DA890), bevel = 0.015f, matId = Farm3DMaterial.PLASTER)
        }
    }

    private fun buildTvStand(
        b: Farm3DMeshBuilder,
        lvl: Int,
        isNight: Boolean,
        t: Float,
        tvOn: Boolean = false,
        includeDynamicScreen: Boolean = false
    ) {
        val w = 1.62f + (lvl - 1) * 0.34f
        val bodyC = if (lvl == 3) WOOD_DARK else WOOD
        b.setMaterial(Farm3DMaterial.WOOD)
        for (sx in listOf(-w * 0.44f, w * 0.44f)) {
            for (sz in listOf(-0.20f, 0.20f)) {
                b.addCylinder(sx, 0f, sz, 0.045f, 0.055f, 0.13f, WOOD_DARK, 8)
            }
        }
        b.addRoundedBoxFromBase(0f, 0.12f, 0f, w, 0.46f, 0.52f, bodyC, bevel = 0.05f)
        b.addRoundedBoxFromBase(-w * 0.25f, 0.18f, 0.265f, w * 0.43f, 0.34f, 0.03f, bodyC.shade(0.93f), bevel = 0.015f)
        b.addRoundedBoxFromBase(w * 0.25f, 0.18f, 0.265f, w * 0.43f, 0.34f, 0.03f, bodyC.shade(0.93f), bevel = 0.015f)
        // Brushed brass cabinet handles
        b.setMaterial(Farm3DMaterial.METAL)
        b.addEllipsoid(-0.10f, 0.35f, 0.30f, 0.032f, 0.032f, 0.032f, GOLD, 5, 8, gloss = 0.78f)
        b.addEllipsoid(0.10f, 0.35f, 0.30f, 0.032f, 0.032f, 0.032f, GOLD, 5, 8, gloss = 0.78f)

        // Sleek brushed metal soundbar & grille strip
        b.addRoundedBoxFromBase(0f, 0.58f, 0.18f, w * 0.56f, 0.085f, 0.12f, Rgba.fromHex(0x2B3037), bevel = 0.025f, gloss = 0.45f)
        b.addBoxFromBase(0f, 0.605f, 0.242f, w * 0.50f, 0.038f, 0.012f, Rgba.fromHex(0x47505A), snowMask = 0f, gloss = 0.6f)
        // Flat pedestal stand, neck & ultra-thin dark metallic TV bezel
        val sw = 1.28f + (lvl - 1) * 0.34f
        val sh = 0.80f + (lvl - 1) * 0.16f
        b.addRoundedBoxFromBase(0f, 0.58f, -0.02f, 0.46f, 0.045f, 0.24f, METAL.shade(0.88f), bevel = 0.018f, gloss = 0.62f)
        b.addRoundedBoxFromBase(0f, 0.625f, -0.03f, 0.15f, 0.14f, 0.09f, METAL.shade(0.80f), bevel = 0.018f, gloss = 0.60f)
        b.addRoundedBoxFromBase(0f, 0.72f, -0.02f, sw, sh, 0.08f, Rgba.fromHex(0x1E2329), bevel = 0.025f, gloss = 0.58f)

        if (includeDynamicScreen) {
            buildTvScreenDynamic(b, lvl, tvOn, t)
        }

        // Small glazed terracotta houseplant sitting neatly beside TV
        b.addCylinder(-w * 0.42f, 0.58f, 0.02f, 0.08f, 0.10f, 0.15f, TERRA, 12, gloss = 0.55f, matId = Farm3DMaterial.CERAMIC)
        b.addStylizedCluster(-w * 0.42f, 0.79f, 0.02f, 0.135f, 0.105f, 0.135f, LEAF, segments = 6, snowMask = 0f, matId = Farm3DMaterial.FOLIAGE)
        if (lvl >= 2) {
            b.setMaterial(Farm3DMaterial.METAL)
            b.addRoundedBoxFromBase(-w * 0.56f, 0f, 0.04f, 0.22f, 0.84f, 0.24f, Rgba.fromHex(0x2D3239), bevel = 0.035f, gloss = 0.45f)
            b.addRoundedBoxFromBase(w * 0.56f, 0f, 0.04f, 0.22f, 0.84f, 0.24f, Rgba.fromHex(0x2D3239), bevel = 0.035f, gloss = 0.45f)
            b.addCylinder(-w * 0.56f, 0.52f, 0.16f, 0.068f, 0.068f, 0.02f, Rgba.fromHex(0x47505A), 10, gloss = 0.6f)
            b.addCylinder(w * 0.56f, 0.52f, 0.16f, 0.068f, 0.068f, 0.02f, Rgba.fromHex(0x47505A), 10, gloss = 0.6f)
        }
    }

    private fun buildSofa(b: Farm3DMeshBuilder, lvl: Int, blanketProgress: Float, occupancy: Int) {
        val w = 2.08f + (lvl - 1) * 0.22f
        val fabric = when (lvl) {
            2 -> Rgba.fromHex(0x6D947E)
            3 -> Rgba.fromHex(0xBA6B5E)
            else -> Rgba.fromHex(0xD9AB82)
        }
        for (sx in listOf(-w * 0.44f, w * 0.44f)) {
            for (sz in listOf(-0.34f, 0.34f)) {
                b.addCylinder(sx, 0f, sz, 0.055f, 0.068f, 0.18f, WOOD_DARK, 10, matId = Farm3DMaterial.WOOD)
            }
        }
        // Plush rounded sofa frame & puffed backrest
        b.setMaterial(Farm3DMaterial.FABRIC)
        b.addRoundedBoxFromBase(0f, 0.16f, 0f, w, 0.30f, 0.92f, fabric.shade(0.94f), bevel = 0.08f)
        b.addRoundedBoxFromBase(0f, 0.42f, -0.34f, w, 0.66f, 0.24f, fabric.shade(0.90f), bevel = 0.09f)
        b.addEllipsoid(-w * 0.22f, 0.78f, -0.18f, w * 0.21f, 0.26f, 0.14f, fabric.shade(1.06f), 6, 12)
        b.addEllipsoid(w * 0.22f, 0.78f, -0.18f, w * 0.21f, 0.26f, 0.14f, fabric.shade(1.06f), 6, 12)
        // Puffed rounded armrests
        b.addRoundedBoxFromBase(-w * 0.46f, 0.40f, 0.04f, 0.24f, 0.34f, 0.88f, fabric.shade(0.89f), bevel = 0.08f)
        b.addRoundedBoxFromBase(w * 0.46f, 0.40f, 0.04f, 0.24f, 0.34f, 0.88f, fabric.shade(0.89f), bevel = 0.08f)
        b.addEllipsoid(-w * 0.46f, 0.74f, 0.04f, 0.14f, 0.075f, 0.44f, fabric.shade(0.96f), 5, 10)
        b.addEllipsoid(w * 0.46f, 0.74f, 0.04f, 0.14f, 0.075f, 0.44f, fabric.shade(0.96f), 5, 10)
        // Plump dual seat cushions!
        b.addRoundedBoxFromBase(-w * 0.21f, 0.43f, 0.10f, w * 0.39f, 0.16f, 0.68f, fabric.shade(1.08f), bevel = 0.065f)
        b.addRoundedBoxFromBase(w * 0.21f, 0.43f, 0.10f, w * 0.39f, 0.16f, 0.68f, fabric.shade(1.08f), bevel = 0.065f)
        // Soft round accent throw pillows
        b.addEllipsoid(-w * 0.33f, 0.70f, -0.08f, 0.17f, 0.16f, 0.09f, CREAM, 6, 10)
        b.addEllipsoid(w * 0.33f, 0.70f, -0.08f, 0.17f, 0.16f, 0.09f, Rgba.fromHex(0xF5D07A), 6, 10)
        // A thin cloth surface with curved lap contours and a hanging front hem.
        val p = blanketProgress.coerceIn(0f, 1f)
        val e = p * p * (3f - 2f * p)
        val bx = -w * 0.44f * (1f - e)
        val bw = 0.26f + (w * 0.84f - 0.26f) * e
        val bz = 0.04f + 0.06f * e
        val bd = 0.48f + 0.42f * e
        val throwC = Rgba.fromHex(0xE89B8B)
        buildDrapedCloth(b, bx, bw, bz, bz+bd, throwC) { x, v ->
            val bulge = coverBodyLift(x, 0.44f, 0.09f, occupancy)
            val hang = ((v-0.53f)/0.47f).coerceIn(0f,1f)
            val folded = 0.74f + 0.025f * sin(v*PI.toFloat()*3f)
            val draped = 0.615f + 0.245f*bulge - (0.25f + 0.17f*bulge)*hang*hang + 0.022f*sin(x*21f+v*5f)
            folded*(1f-e) + draped*e
        }
    }

    /** A lightweight double-sided sheet; tessellated folds rather than a solid box. */
    private fun buildDrapedCloth(b: Farm3DMeshBuilder, cx: Float, width: Float,
        z0: Float, z1: Float, color: Rgba, height: (Float, Float) -> Float) {
        val cols = 24; val rows = 16
        b.setMaterial(Farm3DMaterial.FABRIC)
        for (i in 0 until cols) for (j in 0 until rows) {
            val x0 = cx + width*(i.toFloat()/cols-0.5f)
            val x1 = cx + width*((i+1f)/cols-0.5f)
            val v0 = j.toFloat()/rows; val v1 = (j+1f)/rows
            val za = z0+(z1-z0)*v0; val zb = z0+(z1-z0)*v1
            val y00=height(x0,v0); val y01=height(x0,v1)
            val y10=height(x1,v0); val y11=height(x1,v1)
            val c = if (j==0) color.shade(1.13f) else color
            b.addQuad(x0,y00,za,x0,y01,zb,x1,y11,zb,x1,y10,za,c)
            b.addQuad(x1,y10-0.028f,za,x1,y11-0.028f,zb,x0,y01-0.028f,zb,x0,y00-0.028f,za,c.shade(0.90f))
            if (i==0) b.addQuad(x0,y00-0.028f,za,x0,y01-0.028f,zb,x0,y01,zb,x0,y00,za,c)
            if (i==cols-1) b.addQuad(x1,y10,za,x1,y11,zb,x1,y11-0.028f,zb,x1,y10-0.028f,za,c)
            if (j==0) b.addQuad(x0,y00,za,x1,y10,za,x1,y10-0.028f,za,x0,y00-0.028f,za,c)
            if (j==rows-1) b.addQuad(x0,y01-0.028f,zb,x1,y11-0.028f,zb,x1,y11,zb,x0,y01,zb,c)
        }
    }

    private fun buildCoffeeTable(b: Farm3DMeshBuilder, lvl: Int, coffeeTableItems: List<String> = emptyList()) {
        val w = 1.24f + (lvl - 1) * 0.18f
        val d = 0.76f + (lvl - 1) * 0.08f
        b.setMaterial(Farm3DMaterial.WOOD)
        for (sx in listOf(-w * 0.42f, w * 0.42f)) {
            for (sz in listOf(-d * 0.36f, d * 0.36f)) {
                b.addCylinder(sx, 0f, sz, 0.042f, 0.055f, 0.42f, WOOD_DARK, 10)
            }
        }
        b.addRoundedBoxFromBase(0f, 0.14f, 0f, w - 0.12f, 0.045f, d - 0.12f, WOOD_DARK.shade(1.12f), bevel = 0.02f)
        b.addRoundedBoxFromBase(0f, 0.40f, 0f, w, 0.09f, d, if (lvl == 3) WOOD_LIGHT else WOOD, bevel = 0.04f, gloss = 0.14f)
        // Books with crisp page blocks on lower shelf
        b.setMaterial(Farm3DMaterial.PLAIN)
        b.addRoundedBoxFromBase(-0.18f, 0.185f, 0f, 0.30f, 0.06f, 0.22f, Rgba.fromHex(0x63947A), bevel = 0.012f)
        b.addBoxFromBase(-0.18f, 0.195f, 0.105f, 0.27f, 0.040f, 0.014f, CREAM, snowMask = 0f)
        b.addRoundedBoxFromBase(-0.15f, 0.245f, 0.02f, 0.26f, 0.05f, 0.20f, Rgba.fromHex(0xD4705C), bevel = 0.012f)

        // Freshly prepared treats placed on coffee table from the stove!
        val hasPopcorn = coffeeTableItems.any { it.contains("popcorn") }
        val hasTea = coffeeTableItems.any { it.contains("tea") }
        b.setMaterial(Farm3DMaterial.CERAMIC)
        if (hasTea) {
            b.addCylinder(-0.26f, 0.49f, 0.08f, 0.062f, 0.070f, 0.12f, PORCELAIN, 12, gloss = 0.72f)
            b.addCylinder(0.24f, 0.49f, -0.06f, 0.062f, 0.070f, 0.12f, TERRA, 12, gloss = 0.64f)
            b.addEllipsoid(0.02f, 0.56f, 0.02f, 0.115f, 0.092f, 0.115f, PORCELAIN.shade(0.96f), 6, 12, gloss = 0.76f)
            b.addCylinder(0.11f, 0.56f, 0.02f, 0.022f, 0.018f, 0.075f, PORCELAIN.shade(0.94f), 8, gloss = 0.68f)
            b.addEllipsoid(0.02f, 0.66f, 0.02f, 0.040f, 0.030f, 0.040f, GOLD, 4, 8, gloss = 0.82f, matId = Farm3DMaterial.METAL)
        }
        if (hasPopcorn) {
            // Striped red/cream bowl overflowing with golden buttered popcorn
            b.addCylinder(-0.02f, 0.49f, -0.14f, 0.11f, 0.15f, 0.14f, Rgba.fromHex(0xC9473E), 12, gloss = 0.35f)
            b.setMaterial(Farm3DMaterial.PLAIN)
            listOf(0f to 0f, -0.06f to 0.04f, 0.06f to -0.03f, 0.04f to 0.05f, -0.05f to -0.04f).forEach { (px, pz) ->
                b.addEllipsoid(-0.02f + px, 0.64f + (if (px == 0f) 0.03f else 0f), -0.14f + pz, 0.055f, 0.05f, 0.055f, Rgba.fromHex(0xFBE8A6), 4, 7)
            }
        }
    }

    private fun buildDoubleBed(b: Farm3DMeshBuilder, lvl: Int, quiltProgress: Float = 0f, occupancy: Int = 0) {
        val w = 2.08f + (lvl - 1) * 0.12f
        val d = 2.34f
        val blanket = when (lvl) {
            2 -> Rgba.fromHex(0x82A68F)
            3 -> Rgba.fromHex(0xC97979)
            else -> Rgba.fromHex(0x8EADCC)
        }
        for (sx in listOf(-w * 0.45f, w * 0.45f)) {
            for (sz in listOf(-d * 0.45f, d * 0.45f)) {
                b.addCylinder(sx, 0f, sz, 0.065f, 0.075f, 0.28f, WOOD_DARK, 10, matId = Farm3DMaterial.WOOD)
            }
        }
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addRoundedBoxFromBase(0f, 0.12f, 0f, w, 0.24f, d, WOOD_DARK.shade(1.08f), bevel = 0.05f)
        b.addRoundedBoxFromBase(0f, 0.30f, -d * 0.46f, w + 0.08f, 0.96f, 0.16f, if (lvl >= 2) WOOD_DARK else WOOD, bevel = 0.06f)
        b.setMaterial(Farm3DMaterial.FABRIC)
        b.addRoundedBoxFromBase(0f, 0.46f, -d * 0.38f, w - 0.14f, 0.66f, 0.09f, blanket.shade(1.08f), bevel = 0.04f)
        b.addRoundedBoxFromBase(0f, 0.34f, 0.04f, w - 0.14f, 0.28f, d - 0.22f, CREAM, bevel = 0.07f)
        // Stop the moving cuff cleanly at shoulder level (-0.38f), well below the pillow/face (-0.72f).
        val p = quiltProgress.coerceIn(0f, 1f)
        val e = p*p*(3f-2f*p)
        val front = 0.37f - 0.75f*e
        buildDrapedCloth(b, 0f, w-0.02f, front, 1.10f, blanket) { x, v ->
            val body = coverBodyLift(x, 0.46f, 0.095f, occupancy)
            val lift = 0.16f*body*(1f-0.48f*v)
            val edge = (kotlin.math.abs(x)/(w/2f)).coerceIn(0f,1f)
            0.635f + 0.085f*(1f-e) + e*lift - 0.19f*edge*edge*edge*edge +
                0.016f*sin(x*23f+v*9f)
        }
        b.addEllipsoid(-0.48f, 0.68f, -0.72f, 0.37f, 0.12f, 0.24f, PORCELAIN, 6, 12)
        b.addEllipsoid(0.48f, 0.68f, -0.72f, 0.37f, 0.12f, 0.24f, PORCELAIN, 6, 12)
        if (lvl == 3) {
            b.setMaterial(Farm3DMaterial.WOOD)
            for (sx in listOf(-w * 0.48f, w * 0.48f)) {
                for (sz in listOf(-d * 0.48f, d * 0.48f)) {
                    b.addCylinder(sx, 0f, sz, 0.055f, 0.055f, 2.28f, WOOD_DARK, 10)
                    b.addRoundedBoxFromBase(sx, 0.45f, sz, 0.18f, 1.75f, 0.18f, CREAM.shade(0.98f), bevel = 0.05f)
                }
            }
            b.addRoundedBoxFromBase(0f, 2.20f, -d * 0.48f, w, 0.09f, 0.09f, WOOD_DARK, bevel = 0.03f)
            b.addRoundedBoxFromBase(0f, 2.20f, d * 0.48f, w, 0.09f, 0.09f, WOOD_DARK, bevel = 0.03f)
            b.addRoundedBoxFromBase(-w * 0.48f, 2.20f, 0f, 0.09f, 0.09f, d, WOOD_DARK, bevel = 0.03f)
            b.addRoundedBoxFromBase(w * 0.48f, 2.20f, 0f, 0.09f, 0.09f, d, WOOD_DARK, bevel = 0.03f)
        }
    }

    private fun buildKitchenCounter(b: Farm3DMeshBuilder, lvl: Int, t: Float, waterB: Farm3DMeshBuilder) {
        val w = 2.48f + (lvl - 1) * 0.24f
        val cab = if (lvl >= 2) Rgba.fromHex(0x7DA086) else WOOD_LIGHT
        b.setMaterial(if (lvl >= 2) Farm3DMaterial.PAINTED_WOOD else Farm3DMaterial.WOOD)
        b.addRoundedBoxFromBase(0f, 0f, 0f, w, 0.88f, 0.80f, cab, bevel = 0.04f)
        for (i in -1..1) {
            b.addRoundedBoxFromBase(i * (w * 0.31f), 0.12f, 0.405f, w * 0.26f, 0.64f, 0.03f, cab.shade(0.93f), bevel = 0.015f)
            b.addRoundedBoxFromBase(i * (w * 0.31f), 0.62f, 0.43f, 0.16f, 0.04f, 0.04f, GOLD, bevel = 0.015f, gloss = 0.72f, matId = Farm3DMaterial.METAL)
        }
        // Countertop split cleanly around the right-side recessed sink basin!
        val sinkX = 0.72f
        val sinkW = 0.70f
        val sinkD = 0.52f
        val cDepth = 0.86f
        val leftSpan = (sinkX - sinkW * 0.5f) - (-w * 0.5f - 0.05f)
        val leftCx = (-w * 0.5f - 0.05f) + leftSpan * 0.5f
        b.addRoundedBoxFromBase(leftCx, 0.88f, 0f, leftSpan, 0.09f, cDepth, PORCELAIN, bevel = 0.03f, gloss = 0.65f, matId = Farm3DMaterial.CERAMIC)
        val rightEdge = w * 0.5f + 0.05f
        val rightSpan = (rightEdge - (sinkX + sinkW * 0.5f)).coerceAtLeast(0.08f)
        b.addRoundedBoxFromBase(sinkX + sinkW * 0.5f + rightSpan * 0.5f, 0.88f, 0f, rightSpan, 0.09f, cDepth, PORCELAIN, bevel = 0.03f, gloss = 0.65f, matId = Farm3DMaterial.CERAMIC)
        b.addRoundedBoxFromBase(sinkX, 0.88f, -cDepth * 0.5f + 0.085f, sinkW, 0.09f, 0.17f, PORCELAIN, bevel = 0.02f, gloss = 0.65f, matId = Farm3DMaterial.CERAMIC)
        b.addRoundedBoxFromBase(sinkX, 0.88f, cDepth * 0.5f - 0.085f, sinkW, 0.09f, 0.17f, PORCELAIN, bevel = 0.02f, gloss = 0.65f, matId = Farm3DMaterial.CERAMIC)

        // True recessed hollow sink basin + chrome drain + deep translucent water
        b.addHollowRectBasin(
            cx = sinkX, bottomY = 0.78f, cz = 0f,
            outerX = sinkW, height = 0.19f, outerZ = sinkD,
            wallThickness = 0.045f, floorThickness = 0.04f,
            outerColor = Rgba.fromHex(0xDCE5EA), rimColor = Rgba.fromHex(0xE8EEF2),
            innerColor = Rgba.fromHex(0xA8B8C2), bevel = 0.015f, gloss = 0.74f, matId = Farm3DMaterial.CERAMIC
        )
        b.addCylinder(sinkX, 0.822f, 0f, 0.045f, 0.045f, 0.008f, CHROME, 10, gloss = 0.86f, matId = Farm3DMaterial.METAL)
        waterB.addWaterRect(
            cx = sinkX, y = 0.905f, cz = 0f,
            sx = sinkW - 0.10f, sz = sinkD - 0.10f,
            centerColor = Rgba(0.28f, 0.66f, 0.80f, 0.70f),
            edgeColor = Rgba(0.48f, 0.82f, 0.92f, 0.50f)
        )

        // Sleek black glass cooktop + 4 burner rings with raised cast-iron grates
        b.setMaterial(Farm3DMaterial.METAL)
        b.addRoundedBoxFromBase(-0.62f, 0.97f, 0f, 0.84f, 0.036f, 0.64f, Rgba.fromHex(0x23272C), bevel = 0.012f, gloss = 0.78f)
        listOf(-0.80f to 0.10f, -0.42f to 0.10f, -0.80f to -0.14f, -0.42f to -0.14f).forEach { (bx, bz) ->
            b.addCylinder(bx, 1.006f, bz, 0.115f, 0.115f, 0.008f, Rgba.fromHex(0x454B52), 12, gloss = 0.5f)
            b.addBoxFromBase(bx, 1.012f, bz, 0.24f, 0.014f, 0.022f, Rgba.fromHex(0x202428), snowMask = 0f, gloss = 0.4f)
            b.addBoxFromBase(bx, 1.012f, bz, 0.022f, 0.014f, 0.24f, Rgba.fromHex(0x202428), snowMask = 0f, gloss = 0.4f)
        }
        // Subtle ceramic backsplash tile strip along rear edge of counter
        b.addRoundedBoxFromBase(0f, 0.97f, -0.395f, w + 0.08f, 0.36f, 0.055f, Rgba.fromHex(0xEFF3F2), bevel = 0.01f, gloss = 0.58f, snowMask = 0f, matId = Farm3DMaterial.TILE)
        // Glazed ceramic pot with brass lid & steel skillet with wooden handle
        b.addCylinder(-0.80f, 1.026f, 0.10f, 0.18f, 0.16f, 0.20f, TERRA, 14, gloss = 0.62f, matId = Farm3DMaterial.CERAMIC)
        b.addCylinder(-0.80f, 1.226f + 0.01f * sin(t * 7f), 0.10f, 0.19f, 0.17f, 0.04f, GOLD, 14, gloss = 0.75f, matId = Farm3DMaterial.METAL)
        b.addEllipsoid(-0.80f, 1.28f, 0.10f, 0.036f, 0.030f, 0.036f, GOLD, 4, 8, gloss = 0.80f, matId = Farm3DMaterial.METAL)
        b.addCylinder(-0.42f, 1.026f, -0.14f, 0.14f, 0.16f, 0.05f, METAL, 12, gloss = 0.68f, matId = Farm3DMaterial.METAL)
        b.addRoundedBoxFromBase(-0.24f, 1.046f, -0.14f, 0.22f, 0.03f, 0.05f, WOOD_DARK, bevel = 0.01f, matId = Farm3DMaterial.WOOD)
        // Wooden cutting board + fresh chopped greens, tomato & resting chef knife
        b.addRoundedBoxFromBase(0.08f, 0.97f, 0.06f, 0.44f, 0.035f, 0.36f, WOOD, bevel = 0.012f, matId = Farm3DMaterial.WOOD)
        b.addEllipsoid(0.01f, 1.04f, 0.04f, 0.09f, 0.055f, 0.09f, LEAF, 5, 10, matId = Farm3DMaterial.FOLIAGE)
        b.addEllipsoid(0.15f, 1.035f, 0.09f, 0.055f, 0.046f, 0.055f, Rgba.fromHex(0xE04C42), 5, 8, gloss = 0.45f, matId = Farm3DMaterial.PLAIN)
        b.addRoundedBoxFromBase(0.08f, 1.012f, -0.04f, 0.20f, 0.014f, 0.042f, CHROME, bevel = 0.004f, gloss = 0.86f, matId = Farm3DMaterial.METAL)
        b.addRoundedBoxFromBase(-0.07f, 1.014f, -0.04f, 0.11f, 0.022f, 0.030f, WOOD_DARK, bevel = 0.006f, matId = Farm3DMaterial.WOOD)
        // Mini glass spice jars nestled beside the backsplash
        listOf(-0.08f to Rgba.fromHex(0xC9473E), 0.04f to Rgba.fromHex(0xE2AE46), 0.16f to Rgba.fromHex(0x5E8B4A)).forEach { (sx, col) ->
            b.addCylinder(sx, 0.97f, -0.29f, 0.034f, 0.034f, 0.11f, col, 8, gloss = 0.65f, matId = Farm3DMaterial.CERAMIC)
            b.addCylinder(sx, 1.08f, -0.29f, 0.032f, 0.032f, 0.022f, WOOD_LIGHT, 8, matId = Farm3DMaterial.WOOD)
        }
        // Chrome goose-neck faucet behind recessed sink
        b.addCylinder(sinkX, 0.97f, -0.32f, 0.032f, 0.032f, 0.34f, CHROME, 10, gloss = 0.85f, matId = Farm3DMaterial.METAL)
        b.addRoundedBoxFromBase(sinkX, 1.29f, -0.20f, 0.055f, 0.05f, 0.26f, CHROME, bevel = 0.02f, gloss = 0.85f, matId = Farm3DMaterial.METAL)
        if (lvl >= 2) {
            b.addRoundedBoxFromBase(0f, 1.72f, -0.28f, w * 0.82f, 0.08f, 0.28f, WOOD_DARK, bevel = 0.025f, matId = Farm3DMaterial.WOOD)
            b.addCylinder(-0.38f, 1.80f, -0.28f, 0.07f, 0.07f, 0.18f, TERRA, 10, gloss = 0.62f, matId = Farm3DMaterial.CERAMIC)
            b.addCylinder(0.0f, 1.80f, -0.28f, 0.07f, 0.07f, 0.16f, GOLD, 10, gloss = 0.72f, matId = Farm3DMaterial.METAL)
            b.addCylinder(0.38f, 1.80f, -0.28f, 0.07f, 0.07f, 0.18f, PORCELAIN, 10, gloss = 0.75f, matId = Farm3DMaterial.CERAMIC)
        }
    }

    /**
     * Dedicated Bathroom Sink Vanity (`bathroom_sink`) with true hollow porcelain basin & recessed clear water.
     */
    private fun buildBathroomSink(b: Farm3DMeshBuilder, lvl: Int, waterB: Farm3DMeshBuilder) {
        val w = 1.06f + (lvl - 1) * 0.10f
        val cabC = when (lvl) {
            2 -> Rgba.fromHex(0x88AE9C) // pastel sage painted vanity
            3 -> PORCELAIN.shade(0.97f)
            else -> WOOD_LIGHT
        }
        val cabMat = when (lvl) {
            2 -> Farm3DMaterial.PAINTED_WOOD
            3 -> Farm3DMaterial.CERAMIC
            else -> Farm3DMaterial.WOOD
        }
        val trimC = if (lvl >= 2) GOLD else CHROME
        // Little rounded feet + vanity cabinet
        b.setMaterial(Farm3DMaterial.WOOD)
        for (sx in listOf(-w * 0.40f, w * 0.40f)) {
            for (sz in listOf(-0.22f, 0.22f)) {
                b.addCylinder(sx, 0f, sz, 0.04f, 0.045f, 0.09f, WOOD_DARK, 8)
            }
        }
        b.setMaterial(cabMat)
        b.addRoundedBoxFromBase(0f, 0.08f, 0f, w, 0.68f, 0.62f, cabC, bevel = 0.045f, gloss = if (lvl == 3) 0.55f else 0.14f)
        // Dual recessed vanity doors + shiny knobs
        b.addRoundedBoxFromBase(-w * 0.23f, 0.18f, 0.315f, w * 0.40f, 0.48f, 0.03f, cabC.shade(0.93f), bevel = 0.015f)
        b.addRoundedBoxFromBase(w * 0.23f, 0.18f, 0.315f, w * 0.40f, 0.48f, 0.03f, cabC.shade(0.93f), bevel = 0.015f)
        b.setMaterial(Farm3DMaterial.METAL)
        b.addEllipsoid(-0.08f, 0.44f, 0.34f, 0.028f, 0.028f, 0.028f, trimC, 4, 8, gloss = 0.80f)
        b.addEllipsoid(0.08f, 0.44f, 0.34f, 0.028f, 0.028f, 0.028f, trimC, 4, 8, gloss = 0.80f)

        // Hollow framed glazed porcelain sink basin (smooth zero-grout CERAMIC!)
        b.addHollowRectBasin(
            cx = 0f, bottomY = 0.72f, cz = 0f,
            outerX = w + 0.08f, height = 0.18f, outerZ = 0.68f,
            wallThickness = 0.14f, floorThickness = 0.04f,
            outerColor = PORCELAIN, rimColor = PORCELAIN.shade(1.02f),
            innerColor = Rgba.fromHex(0xE2EEF2), bevel = 0.026f, gloss = 0.76f, matId = Farm3DMaterial.CERAMIC
        )
        // Chrome drain at bottom of hollow basin + recessed translucent water below rim
        b.addCylinder(0f, 0.762f, 0.03f, 0.042f, 0.042f, 0.008f, trimC, 10, gloss = 0.88f, matId = Farm3DMaterial.METAL)
        waterB.addWaterRect(
            cx = 0f, y = 0.825f, cz = 0f,
            sx = (w + 0.08f) - 0.30f, sz = 0.38f,
            centerColor = Rgba(0.28f, 0.68f, 0.82f, 0.72f),
            edgeColor = Rgba(0.50f, 0.84f, 0.94f, 0.52f)
        )

        // Curved swan-neck faucet + dual handles mounted cleanly on back deck rim
        b.setMaterial(Farm3DMaterial.METAL)
        b.addCylinder(0f, 0.90f, -0.25f, 0.032f, 0.030f, 0.24f, trimC, 10, gloss = 0.85f)
        b.addRoundedBoxFromBase(0f, 1.11f, -0.14f, 0.048f, 0.045f, 0.24f, trimC, bevel = 0.02f, gloss = 0.85f)
        b.addCylinder(-0.14f, 0.90f, -0.25f, 0.024f, 0.020f, 0.08f, trimC, 8, gloss = 0.85f)
        b.addCylinder(0.14f, 0.90f, -0.25f, 0.024f, 0.020f, 0.08f, trimC, 8, gloss = 0.85f)
        // Pastel glazed ceramic soap pump & toothbrush cup
        b.addCylinder(-w * 0.42f, 0.90f, -0.22f, 0.050f, 0.046f, 0.14f, Rgba.fromHex(0xF5B8B4), 10, gloss = 0.68f, matId = Farm3DMaterial.CERAMIC)
        b.addCylinder(-w * 0.42f, 1.04f, -0.22f, 0.018f, 0.018f, 0.04f, CHROME, 6, gloss = 0.80f, matId = Farm3DMaterial.METAL)
        b.addCylinder(w * 0.42f, 0.90f, -0.22f, 0.045f, 0.050f, 0.11f, Rgba.fromHex(0xA4D4D9), 10, gloss = 0.68f, matId = Farm3DMaterial.CERAMIC)
        b.addCylinder(w * 0.42f - 0.015f, 1.00f, -0.22f, 0.008f, 0.008f, 0.08f, Rgba.fromHex(0xFFFFFF), 6, matId = Farm3DMaterial.PLAIN)
        b.addCylinder(w * 0.42f + 0.015f, 1.00f, -0.22f, 0.008f, 0.008f, 0.085f, Rgba.fromHex(0x70C6AE), 6, matId = Farm3DMaterial.PLAIN)
        // Mini towel rail + soft sky-blue woven hand towel hanging on right side
        b.addRoundedBoxFromBase(w * 0.54f, 0.56f, 0.0f, 0.06f, 0.04f, 0.38f, trimC, bevel = 0.015f, gloss = 0.78f, matId = Farm3DMaterial.METAL)
        b.addRoundedBoxFromBase(w * 0.57f, 0.34f, 0.0f, 0.055f, 0.24f, 0.26f, Rgba.fromHex(0x9ECAD9), bevel = 0.025f, matId = Farm3DMaterial.FABRIC)
    }

    private fun buildToilet(b: Farm3DMeshBuilder, lvl: Int) {
        val trim = if (lvl >= 2) GOLD else CHROME
        // Smooth glazed porcelain cistern tank & pedestal (CERAMIC — no floor-tile grout!)
        b.setMaterial(Farm3DMaterial.CERAMIC)
        b.addRoundedBoxFromBase(0f, 0.34f, -0.22f, 0.54f, 0.58f, 0.26f, PORCELAIN, bevel = 0.05f, gloss = 0.75f)
        b.addRoundedBoxFromBase(0f, 0.92f, -0.22f, 0.58f, 0.065f, 0.30f, PORCELAIN.shade(1.02f), bevel = 0.025f, gloss = 0.78f)
        b.addCylinder(0f, 0.98f, -0.22f, 0.055f, 0.055f, 0.032f, trim, 12, gloss = 0.85f, matId = Farm3DMaterial.METAL)
        b.addCylinder(0f, 0f, 0.12f, 0.19f, 0.23f, 0.36f, PORCELAIN.shade(0.96f), 14, gloss = 0.72f)
        b.addEllipsoid(0f, 0.40f, 0.16f, 0.27f, 0.135f, 0.31f, PORCELAIN, 6, 14, gloss = 0.78f)
        b.addEllipsoid(
            0f, 0.49f, 0.14f, 0.255f, 0.040f, 0.29f,
            if (lvl >= 3) WOOD_LIGHT else PORCELAIN.shade(1.02f),
            5, 14, gloss = 0.65f,
            matId = if (lvl >= 3) Farm3DMaterial.WOOD else Farm3DMaterial.CERAMIC
        )
        // Cute toilet paper roll holder on side
        b.addCylinder(0.40f, 0.48f, -0.06f, 0.075f, 0.075f, 0.13f, Rgba(0.98f, 0.98f, 0.99f), 12, matId = Farm3DMaterial.PLAIN)
        b.addCylinder(0.40f, 0.47f, -0.06f, 0.026f, 0.026f, 0.15f, WOOD_LIGHT, 8, matId = Farm3DMaterial.WOOD)
    }

    /**
     * Genuine hollow open-topped glazed porcelain clawfoot bathtub (`CERAMIC`, zero stone grout!)
     * with inner basin floor, sloped backrest, chrome drain, rolled rim, and recessed clear water deep inside.
     */
    private fun buildBathtub(b: Farm3DMeshBuilder, lvl: Int, occupied: Boolean, t: Float, waterB: Farm3DMeshBuilder) {
        val w = 1.94f + (lvl - 1) * 0.14f
        val accent = if (lvl >= 2) GOLD else CHROME
        // Sculpted ball-toe brass/chrome clawfoot legs + paneled outer apron trim
        b.setMaterial(Farm3DMaterial.METAL)
        for (sx in listOf(-w * 0.38f, w * 0.38f)) {
            for (sz in listOf(-0.34f, 0.34f)) {
                b.addEllipsoid(sx, 0.045f, sz, 0.082f, 0.055f, 0.082f, accent, 5, 10, gloss = 0.86f)
                b.addCylinder(sx, 0.05f, sz, 0.068f, 0.054f, 0.12f, accent, 10, gloss = 0.84f)
            }
        }
        // Hollow porcelain tub shell (inner basin open all the way down to y = 0.21f!)
        b.addHollowRectBasin(
            cx = 0f, bottomY = 0.12f, cz = 0f,
            outerX = w, height = 0.54f, outerZ = 0.98f,
            wallThickness = 0.12f, floorThickness = 0.09f,
            outerColor = PORCELAIN, rimColor = PORCELAIN.shade(1.02f),
            innerColor = Rgba.fromHex(0xE0EDF2), bevel = 0.045f, gloss = 0.76f, matId = Farm3DMaterial.CERAMIC
        )
        // Subtle wainscot outer side molding strips for realistic cast-iron tub silhouette
        b.setMaterial(Farm3DMaterial.CERAMIC)
        b.addRoundedBoxFromBase(0f, 0.22f, 0.495f, w - 0.16f, 0.06f, 0.03f, PORCELAIN.shade(0.92f), bevel = 0.01f, gloss = 0.76f)
        b.addRoundedBoxFromBase(0f, 0.22f, -0.495f, w - 0.16f, 0.06f, 0.03f, PORCELAIN.shade(0.92f), bevel = 0.01f, gloss = 0.76f)
        // Wide smooth rolled top rim collar framing the hollow interior (4 rim edges, open center!)
        val rimY = 0.63f
        val rimW = 0.15f
        b.addRoundedBoxFromBase(0f, rimY, 0.44f, w + 0.08f, 0.065f, rimW, PORCELAIN.shade(1.03f), bevel = 0.03f, gloss = 0.80f)
        b.addRoundedBoxFromBase(0f, rimY, -0.44f, w + 0.08f, 0.065f, rimW, PORCELAIN.shade(1.03f), bevel = 0.03f, gloss = 0.80f)
        b.addRoundedBoxFromBase(-w * 0.5f + 0.04f, rimY, 0f, rimW, 0.065f, 0.88f, PORCELAIN.shade(1.03f), bevel = 0.03f, gloss = 0.80f)
        b.addRoundedBoxFromBase(w * 0.5f - 0.04f, rimY, 0f, rimW, 0.065f, 0.88f, PORCELAIN.shade(1.03f), bevel = 0.03f, gloss = 0.80f)

        // Small wooden bath caddy resting neatly near faucet end (+X), clear of bather's torso
        b.addRoundedBoxFromBase(0.48f, rimY + 0.055f, 0f, 0.24f, 0.032f, 1.02f, WOOD_LIGHT, bevel = 0.01f, snowMask = 0f, matId = Farm3DMaterial.WOOD)
        b.addRoundedBoxFromBase(0.48f, rimY + 0.088f, -0.22f, 0.17f, 0.055f, 0.22f, Rgba.fromHex(0xB8DCE6), bevel = 0.018f, matId = Farm3DMaterial.FABRIC)
        b.addCylinder(0.48f, rimY + 0.088f, 0.18f, 0.042f, 0.038f, 0.11f, Rgba.fromHex(0xF5B8B4), 8, gloss = 0.65f, matId = Farm3DMaterial.CERAMIC)

        // Ergonomic sloped porcelain backrest on -X end + chrome drain plug inside tub floor
        b.push()
        b.translate(-w * 0.34f, 0.40f, 0f)
        b.rotateZ(-20f)
        b.addRoundedBox(0f, 0f, 0f, 0.10f, 0.40f, 0.70f, PORCELAIN.shade(0.95f), bevel = 0.03f, gloss = 0.75f, matId = Farm3DMaterial.CERAMIC)
        b.pop()
        b.addCylinder(w * 0.25f, 0.214f, 0f, 0.055f, 0.055f, 0.01f, accent, 12, gloss = 0.88f, matId = Farm3DMaterial.METAL)

        // Recessed translucent clear turquoise water sitting deep inside the tub so seated legs show clearly underneath!
        waterB.addWaterRect(
            cx = 0f, y = 0.47f, cz = 0f,
            sx = w - 0.26f, sz = 0.72f,
            centerColor = Rgba(0.24f, 0.68f, 0.84f, 0.44f),
            edgeColor = Rgba(0.50f, 0.85f, 0.95f, 0.30f)
        )

        // Curved standing faucet & cross handles
        b.setMaterial(Farm3DMaterial.METAL)
        b.addCylinder(w * 0.44f, 0.66f, 0f, 0.042f, 0.042f, 0.44f, accent, 10, gloss = 0.88f)
        b.addRoundedBoxFromBase(w * 0.34f, 1.06f, 0f, 0.24f, 0.055f, 0.065f, accent, bevel = 0.02f, gloss = 0.88f)
        b.addCylinder(w * 0.44f, 0.74f, -0.11f, 0.025f, 0.025f, 0.06f, accent, 8, gloss = 0.86f)
        b.addCylinder(w * 0.44f, 0.74f, 0.11f, 0.025f, 0.025f, 0.06f, accent, 8, gloss = 0.86f)

        // Bobbing yellow rubber duck & light perimeter foam bubbles (clear center window so legs are visible!)
        b.setMaterial(Farm3DMaterial.PLAIN)
        val waterSurfY = 0.47f
        val duckY = waterSurfY + 0.03f + 0.012f * sin(t * 2.2f)
        val duckX = if (occupied) w * 0.26f else -w * 0.12f
        b.addEllipsoid(duckX, duckY, 0.20f, 0.09f, 0.065f, 0.105f, Rgba.fromHex(0xFFDC45), 6, 12, gloss = 0.65f)
        b.addEllipsoid(duckX, duckY + 0.075f, 0.245f, 0.062f, 0.058f, 0.062f, Rgba.fromHex(0xFFDC45), 5, 10, gloss = 0.65f)
        b.addCone(duckX, duckY + 0.068f, 0.305f, 0.023f, 0.050f, Rgba.fromHex(0xF58A34), 8)

        val foamCount = if (occupied) 12 else 6
        val foamWhite = Rgba(0.99f, 0.995f, 1f)
        val foamPearl = Rgba(0.91f, 0.97f, 1f)
        for (i in 0 until foamCount) {
            val frac = i / foamCount.toFloat()
            val fx = -w * 0.34f + frac * (w * 0.68f)
            val edgeSide = if (i % 2 == 0) 0.27f else -0.27f
            val fz = edgeSide + 0.035f * sin(i * 2.1f)
            val bob = 0.010f * sin(t * 2.4f + i * 0.8f)
            val r = if (occupied) 0.088f + (i % 3) * 0.016f else 0.078f
            b.addEllipsoid(fx, waterSurfY + 0.025f + bob, fz.coerceIn(-0.31f, 0.31f), r, r * 0.44f, r, if (i % 2 == 0) foamWhite else foamPearl, 5, 10, gloss = 0.70f)
        }
    }

    private fun buildSprinkler(b: Farm3DMeshBuilder, lvl: Int, t: Float, includeDynamicFx: Boolean = true) {
        b.setMaterial(Farm3DMaterial.METAL)
        // Three angled tripod ground legs + base ring
        for (i in 0..2) {
            b.push()
            b.rotateY(i * 120f)
            b.translate(0.16f, 0f, 0f)
            b.rotateZ(26f)
            b.addCylinder(0f, 0f, 0f, 0.032f, 0.024f, 0.32f, METAL.shade(0.85f), 6, gloss = 0.6f)
            b.pop()
        }
        b.addCylinder(0f, 0.06f, 0f, 0.16f, 0.12f, 0.22f, METAL, 10, gloss = 0.55f)
        b.addCylinder(0f, 0.28f, 0f, 0.072f, 0.056f, 0.42f + (lvl - 1) * 0.08f, Rgba.fromHex(0x467996), 10, gloss = 0.62f)
        b.addCylinder(0f, 0.42f, 0f, 0.092f, 0.092f, 0.05f, GOLD, 10, gloss = 0.78f)
        // Tiny side pressure gauge dial
        b.addCylinder(0.085f, 0.44f, 0f, 0.042f, 0.042f, 0.03f, CREAM, 8, matId = Farm3DMaterial.PLAIN)
        if (includeDynamicFx) {
            buildSprinklerHead(b, lvl, t)
        }
    }

    private fun buildLantern(b: Farm3DMeshBuilder, lvl: Int, isNight: Boolean) {
        val topH = 0.98f + (lvl - 1) * 0.15f
        b.setMaterial(Farm3DMaterial.STONE)
        b.addCylinder(0f, 0f, 0f, 0.28f, 0.21f, 0.16f, STONE, 8, snowMask = 0.5f)
        b.addCylinder(0f, 0.16f, 0f, 0.19f, 0.14f, 0.16f, STONE_LIGHT, 8, snowMask = 0.4f)
        b.addCylinder(0f, 0.32f, 0f, 0.085f, 0.085f, topH - 0.32f, STONE_LIGHT, 8)
        val glow = if (isNight) Rgba.fromHex(0xFFE994) else Rgba.fromHex(0xEFE0AE)
        b.addRoundedBoxFromBase(0f, topH, 0f, 0.28f, 0.34f, 0.28f, glow, bevel = 0.04f, gloss = 0.4f, matId = Farm3DMaterial.PLAIN)
        // Thin decorative corner cage bars
        listOf(-0.15f to -0.15f, 0.15f to -0.15f, -0.15f to 0.15f, 0.15f to 0.15f).forEach { (cx, cz) ->
            b.addBoxFromBase(cx, topH, cz, 0.032f, 0.34f, 0.032f, WOOD_DARK, snowMask = 0f, matId = Farm3DMaterial.METAL)
        }
        b.addRoundedBoxFromBase(0f, topH, 0f, 0.35f, 0.045f, 0.35f, WOOD_DARK, bevel = 0.015f, matId = Farm3DMaterial.METAL)
        b.addRoundedBoxFromBase(0f, topH + 0.30f, 0f, 0.35f, 0.045f, 0.35f, WOOD_DARK, bevel = 0.015f, matId = Farm3DMaterial.METAL)
        b.addCone(0f, topH + 0.34f, 0f, 0.38f, 0.28f, STONE.shade(0.88f), 6, snowMask = 1.0f, matId = Farm3DMaterial.STONE)
        b.addEllipsoid(0f, topH + 0.63f, 0f, 0.06f, 0.06f, 0.06f, GOLD, 4, 6, gloss = 0.7f, matId = Farm3DMaterial.METAL)
    }

    private fun buildBench(b: Farm3DMeshBuilder, lvl: Int) {
        val w = 1.72f + (lvl - 1) * 0.20f
        // Cast-iron legs & curved-feel side supports + armrests
        for (sx in listOf(-w * 0.40f, w * 0.40f)) {
            b.addRoundedBoxFromBase(sx, 0f, -0.22f, 0.09f, 0.96f, 0.09f, METAL, bevel = 0.02f, gloss = 0.45f, matId = Farm3DMaterial.METAL)
            b.addRoundedBoxFromBase(sx, 0f, 0.22f, 0.09f, 0.64f, 0.09f, METAL, bevel = 0.02f, gloss = 0.45f, matId = Farm3DMaterial.METAL)
            b.addRoundedBoxFromBase(sx, 0.40f, 0f, 0.08f, 0.07f, 0.50f, METAL, bevel = 0.02f, gloss = 0.45f, matId = Farm3DMaterial.METAL)
            // Wooden armrest caps
            b.addRoundedBoxFromBase(sx, 0.66f, 0.02f, 0.13f, 0.055f, 0.52f, WOOD_DARK, bevel = 0.02f, snowMask = 0.5f, matId = Farm3DMaterial.WOOD)
        }
        // Spaced slatted wooden seat & backrest
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addRoundedBoxFromBase(0f, 0.46f, -0.11f, w, 0.07f, 0.15f, WOOD, bevel = 0.02f, snowMask = 0.9f)
        b.addRoundedBoxFromBase(0f, 0.46f, 0.06f, w, 0.07f, 0.15f, WOOD.shade(1.06f), bevel = 0.02f, snowMask = 0.9f)
        b.addRoundedBoxFromBase(0f, 0.46f, 0.22f, w, 0.07f, 0.14f, WOOD.shade(0.95f), bevel = 0.02f, snowMask = 0.9f)
        b.addRoundedBoxFromBase(0f, 0.64f, -0.22f, w, 0.13f, 0.07f, WOOD.shade(0.92f), bevel = 0.02f, snowMask = 0.3f)
        b.addRoundedBoxFromBase(0f, 0.82f, -0.22f, w, 0.13f, 0.07f, WOOD.shade(1.04f), bevel = 0.02f, snowMask = 0.4f)
    }

    private fun buildBirdbath(b: Farm3DMeshBuilder, waterB: Farm3DMeshBuilder) {
        b.setMaterial(Farm3DMaterial.STONE)
        b.addCylinder(0f, 0f, 0f, 0.34f, 0.26f, 0.12f, STONE, 10)
        b.addCylinder(0f, 0.12f, 0f, 0.22f, 0.15f, 0.10f, STONE_LIGHT, 10)
        b.addCylinder(0f, 0.22f, 0f, 0.13f, 0.11f, 0.48f, STONE_LIGHT, 8)
        b.addCylinder(0f, 0.66f, 0f, 0.15f, 0.22f, 0.07f, STONE, 10)
        // Genuine hollow open stone bowl with recessed floor & translucent water below rim
        b.addHollowCylinder(
            cx = 0f, baseY = 0.70f, cz = 0f,
            outerRBot = 0.25f, outerRTop = 0.52f, innerR = 0.41f, height = 0.20f,
            color = STONE_LIGHT.shade(1.06f), segments = 14, snowMask = 0.35f, matId = Farm3DMaterial.STONE,
            innerColor = STONE.shade(0.84f)
        )
        b.addInnerDisk(0f, 0.76f, 0f, 0.41f, STONE.shade(0.84f), segments = 14, matId = Farm3DMaterial.STONE)
        waterB.addWaterDisc(
            cx = 0f, y = 0.84f, cz = 0f, rx = 0.405f,
            centerColor = Rgba(0.26f, 0.66f, 0.82f, 0.74f),
            edgeColor = Rgba(0.50f, 0.84f, 0.94f, 0.52f),
            segments = 14
        )
        // Tiny charming low-poly perched bluebird on the basin rim (static, zero frame cost!)
        b.push()
        b.translate(0.42f, 0.90f, 0.12f)
        b.rotateY(-120f)
        b.addEllipsoid(0f, 0.07f, 0f, 0.065f, 0.055f, 0.09f, Rgba.fromHex(0x4F8FD6), 4, 7, matId = Farm3DMaterial.PLAIN)
        b.addEllipsoid(0f, 0.125f, 0.06f, 0.048f, 0.045f, 0.048f, Rgba.fromHex(0x5CA0E6), 4, 6, matId = Farm3DMaterial.PLAIN)
        b.addCone(0f, 0.12f, 0.11f, 0.018f, 0.045f, Rgba.fromHex(0xF5B542), 5, matId = Farm3DMaterial.PLAIN)
        b.addBoxFromBase(0f, 0.06f, -0.10f, 0.035f, 0.02f, 0.08f, Rgba.fromHex(0x366BA6), snowMask = 0f, matId = Farm3DMaterial.PLAIN)
        b.pop()
    }

    private fun buildFairyLights(b: Farm3DMeshBuilder, isNight: Boolean) {
        // Stone anchor footings + tapered timber posts with cap finials
        b.setMaterial(Farm3DMaterial.STONE)
        b.addCylinder(-0.68f, 0f, 0f, 0.11f, 0.09f, 0.14f, STONE, 8, snowMask = 0.5f)
        b.addCylinder(0.68f, 0f, 0f, 0.11f, 0.09f, 0.14f, STONE, 8, snowMask = 0.5f)
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addCylinder(-0.68f, 0.12f, 0f, 0.058f, 0.044f, 2.24f, WOOD_DARK, 10)
        b.addCylinder(0.68f, 0.12f, 0f, 0.058f, 0.044f, 2.24f, WOOD_DARK, 10)
        b.addEllipsoid(-0.68f, 2.40f, 0f, 0.065f, 0.065f, 0.065f, GOLD, 4, 8, gloss = 0.72f, matId = Farm3DMaterial.METAL)
        b.addEllipsoid(0.68f, 2.40f, 0f, 0.065f, 0.065f, 0.065f, GOLD, 4, 8, gloss = 0.72f, matId = Farm3DMaterial.METAL)
        // Natural sagging catenary cable segments
        b.setMaterial(Farm3DMaterial.METAL)
        val sag = listOf(0.0f, 0.08f, 0.12f, 0.08f, 0.0f)
        for (i in 0..4) {
            val x = -0.56f + i * 0.28f
            b.addRoundedBoxFromBase(x, 2.28f - sag[i], 0f, 0.30f, 0.025f, 0.025f, Rgba.fromHex(0x2F3238), bevel = 0.008f)
        }
        val bulbC = if (isNight) Rgba.fromHex(0xFFEE8E) else Rgba.fromHex(0xFAF0CE)
        for (i in -2..2) {
            val by = 2.24f - sag[i + 2]
            b.addCylinder(i * 0.28f, by - 0.02f, 0f, 0.025f, 0.025f, 0.045f, GOLD, 6, gloss = 0.7f, matId = Farm3DMaterial.METAL)
            b.addEllipsoid(i * 0.28f, by - 0.085f, 0f, 0.068f, 0.082f, 0.068f, bulbC, 5, 10, gloss = 0.45f, matId = Farm3DMaterial.PLAIN)
        }
    }

    private fun buildCeramicPot(b: Farm3DMeshBuilder) {
        b.setMaterial(Farm3DMaterial.CERAMIC)
        b.addHollowCylinder(0f, 0f, 0f, outerRBot = 0.22f, outerRTop = 0.30f, innerR = 0.24f, height = 0.42f, color = TERRA, segments = 14, gloss = 0.52f)
        b.addHollowCylinder(0f, 0.38f, 0f, outerRBot = 0.33f, outerRTop = 0.33f, innerR = 0.25f, height = 0.075f, color = TERRA.shade(1.08f), segments = 14, gloss = 0.58f)
        b.addCylinder(0f, 0.36f, 0f, 0.245f, 0.245f, 0.04f, Rgba.fromHex(0x523622), 12, matId = Farm3DMaterial.SOIL)
        b.addStylizedCluster(0f, 0.56f, 0f, 0.30f, 0.22f, 0.30f, LEAF, segments = 7, snowMask = 0.4f, matId = Farm3DMaterial.FOLIAGE)
        b.addStylizedCluster(0.10f, 0.72f, 0.07f, 0.10f, 0.07f, 0.10f, Rgba.fromHex(0xF0787E), segments = 6, snowMask = 0f, matId = Farm3DMaterial.PLAIN)
        b.addStylizedCluster(-0.11f, 0.68f, -0.06f, 0.085f, 0.06f, 0.085f, Rgba.fromHex(0xFFD85E), segments = 6, snowMask = 0f, matId = Farm3DMaterial.PLAIN)
    }

    private fun buildDecorFence(b: Farm3DMeshBuilder) {
        // Stone post footings
        b.setMaterial(Farm3DMaterial.STONE)
        b.addRoundedBoxFromBase(-0.68f, 0f, 0f, 0.20f, 0.14f, 0.20f, STONE, bevel = 0.025f, snowMask = 0.4f)
        b.addRoundedBoxFromBase(0.68f, 0f, 0f, 0.20f, 0.14f, 0.20f, STONE, bevel = 0.025f, snowMask = 0.4f)
        // Posts with beveled pyramid finials, horizontal rails & pointed pickets
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addRoundedBoxFromBase(-0.68f, 0.12f, 0f, 0.14f, 0.88f, 0.14f, WOOD_DARK, bevel = 0.025f, snowMask = 0.6f)
        b.addRoundedBoxFromBase(0.68f, 0.12f, 0f, 0.14f, 0.88f, 0.14f, WOOD_DARK, bevel = 0.025f, snowMask = 0.6f)
        b.addCone(-0.68f, 1.0f, 0f, 0.115f, 0.11f, WOOD_DARK.shade(1.08f), 4, snowMask = 0.9f)
        b.addCone(0.68f, 1.0f, 0f, 0.115f, 0.11f, WOOD_DARK.shade(1.08f), 4, snowMask = 0.9f)
        b.addRoundedBoxFromBase(0f, 0.30f, 0f, 1.48f, 0.085f, 0.075f, WOOD, bevel = 0.02f, snowMask = 0.4f)
        b.addRoundedBoxFromBase(0f, 0.72f, 0f, 1.48f, 0.085f, 0.075f, WOOD, bevel = 0.02f, snowMask = 0.8f)
        for (px in listOf(-0.42f, -0.14f, 0.14f, 0.42f)) {
            b.addRoundedBoxFromBase(px, 0.16f, 0.045f, 0.11f, 0.70f, 0.036f, WOOD_LIGHT, bevel = 0.012f, snowMask = 0.4f)
            b.addCone(px, 0.86f, 0.045f, 0.068f, 0.095f, WOOD_LIGHT.shade(1.04f), 4, snowMask = 0.85f)
        }
    }

    private fun buildBlossomBush(b: Farm3DMeshBuilder, season: FarmSeason) {
        // Woody base stems beneath crisp trimmed foliage mounds
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addCylinder(-0.14f, 0f, 0.06f, 0.04f, 0.025f, 0.24f, WOOD_DARK, 6)
        b.addCylinder(0.16f, 0f, -0.05f, 0.04f, 0.025f, 0.22f, WOOD_DARK, 6)

        b.setMaterial(Farm3DMaterial.FOLIAGE)
        val base = when (season) {
            FarmSeason.AUTUMN -> Rgba.fromHex(0xC67D3E)
            FarmSeason.WINTER -> Rgba.fromHex(0x6E8E80)
            else -> Rgba.fromHex(0x468940)
        }
        // Crisp trimmed stylized leaf puffs (fast, clean faceted silhouette!)
        b.addStylizedCluster(0f, 0.42f, 0f, 0.56f, 0.36f, 0.52f, base.shade(0.95f), segments = 8, snowMask = 0.9f)
        b.addStylizedCluster(-0.34f, 0.34f, 0.18f, 0.34f, 0.26f, 0.32f, base.shade(0.90f), segments = 7, snowMask = 0.85f)
        b.addStylizedCluster(0.36f, 0.36f, 0.14f, 0.32f, 0.25f, 0.30f, base.shade(1.04f), segments = 7, snowMask = 0.85f)
        b.addStylizedCluster(-0.08f, 0.62f, -0.06f, 0.34f, 0.26f, 0.32f, base.shade(1.12f), segments = 7, snowMask = 1.0f)

        // Bright crisp blossoms popping cleanly against the trimmed leaves
        if (season != FarmSeason.WINTER) {
            val blossoms = listOf(
                Triple(-0.32f, 0.54f, 0.28f) to Rgba.fromHex(0xFFF8F5),
                Triple(0.30f, 0.52f, 0.24f) to Rgba.fromHex(0xFFC5CF),
                Triple(0.02f, 0.84f, 0.08f) to Rgba.fromHex(0xFFF8F5),
                Triple(-0.24f, 0.72f, -0.18f) to Rgba.fromHex(0xFFD6DF),
                Triple(0.26f, 0.66f, -0.20f) to Rgba.fromHex(0xFFF8F5),
                Triple(0.04f, 0.46f, 0.48f) to Rgba.fromHex(0xFFC5CF)
            )
            blossoms.forEach { (pos, c) ->
                b.addStylizedCluster(pos.first, pos.second, pos.third, 0.095f, 0.065f, 0.095f, c, segments = 6, snowMask = 0f, matId = Farm3DMaterial.PLAIN)
            }
        }
    }

    private fun buildWishingWell(
        b: Farm3DMeshBuilder,
        waterB: Farm3DMeshBuilder,
        includeDynamicBucket: Boolean = true
    ) {
        // Genuine hollow stone masonry well shaft + stone course banding + wide annular rim + deep water!
        b.setMaterial(Farm3DMaterial.STONE)
        b.addHollowCylinder(
            cx = 0f, baseY = 0f, cz = 0f,
            outerRBot = 0.92f, outerRTop = 0.84f, innerR = 0.60f, height = 0.78f,
            color = STONE, segments = 16, snowMask = 0.2f,
            innerColor = Rgba.fromHex(0x363432)
        )
        // Dressed cobblestone relief blocks around exterior shaft for realistic masonry depth
        for (row in 0..2) {
            val yRow = 0.10f + row * 0.24f
            val rRing = 0.88f - row * 0.022f
            val stones = 10
            for (i in 0 until stones) {
                val a = (i + row * 0.5f) * (2f * PI.toFloat() / stones)
                b.addRoundedBoxFromBase(
                    cos(a) * rRing, yRow, sin(a) * rRing,
                    0.22f, 0.18f, 0.16f,
                    STONE_LIGHT.shade(0.86f + ((i + row) % 3) * 0.07f),
                    bevel = 0.025f, snowMask = 0.15f, matId = Farm3DMaterial.STONE
                )
            }
        }
        b.addHollowCylinder(
            cx = 0f, baseY = 0.74f, cz = 0f,
            outerRBot = 0.98f, outerRTop = 0.98f, innerR = 0.58f, height = 0.13f,
            color = STONE_LIGHT, segments = 16, snowMask = 0.65f,
            innerColor = Rgba.fromHex(0x474441)
        )
        b.addInnerDisk(0f, 0.18f, 0f, 0.59f, Rgba.fromHex(0x232426), 14, matId = Farm3DMaterial.STONE)
        waterB.addWaterDisc(
            cx = 0f, y = 0.34f, cz = 0f, rx = 0.585f,
            centerColor = Rgba(0.14f, 0.42f, 0.56f, 0.82f),
            edgeColor = Rgba(0.28f, 0.58f, 0.72f, 0.62f),
            segments = 14
        )
        // Heavy timber posts with iron mounting brackets & knee braces
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addBoxFromBase(-0.76f, 0.82f, 0f, 0.15f, 1.36f, 0.15f, WOOD_DARK)
        b.addBoxFromBase(0.76f, 0.82f, 0f, 0.15f, 1.36f, 0.15f, WOOD_DARK)
        b.addBoxFromBase(-0.76f, 0.84f, 0f, 0.19f, 0.11f, 0.19f, METAL, snowMask = 0f, matId = Farm3DMaterial.METAL)
        b.addBoxFromBase(0.76f, 0.84f, 0f, 0.19f, 0.11f, 0.19f, METAL, snowMask = 0f, matId = Farm3DMaterial.METAL)
        b.addBoxFromBase(-0.76f, 1.48f, 0f, 0.19f, 0.15f, 0.19f, METAL, snowMask = 0f, matId = Farm3DMaterial.METAL)
        b.addBoxFromBase(0.76f, 1.48f, 0f, 0.19f, 0.15f, 0.19f, METAL, snowMask = 0f, matId = Farm3DMaterial.METAL)
        for (side in listOf(-1f, 1f)) {
            b.push()
            b.translate(side * 0.56f, 1.94f, 0f)
            b.rotateZ(side * 42f)
            b.addBox(0f, 0f, 0f, 0.085f, 0.44f, 0.085f, WOOD_DARK)
            b.pop()
        }
        // Horizontal pulley drum & wound rope coil
        b.push()
        b.translate(0f, 1.56f, 0f)
        b.rotateZ(90f)
        b.addCylinder(0f, -0.78f, 0f, 0.052f, 0.052f, 1.68f, METAL, 10, gloss = 0.6f, matId = Farm3DMaterial.METAL)
        b.addCylinder(0f, -0.22f, 0f, 0.118f, 0.118f, 0.44f, Rgba.fromHex(0xC6B284), 12, matId = Farm3DMaterial.FABRIC)
        b.pop()
        if (includeDynamicBucket) {
            buildAnimatedWellBucketAndCrank(b, 0f, active = false)
        }
        b.addGabledRoof(0f, 2.08f, 0f, 2.10f, 1.62f, 0.74f, Rgba.fromHex(0xB56046), WOOD_DARK, snowMask = 1.0f)
        // Timber ridge beam & copper cap finial
        b.addRoundedBoxFromBase(0f, 2.80f, 0f, 2.16f, 0.09f, 0.12f, WOOD_DARK, bevel = 0.02f, snowMask = 0.9f, matId = Farm3DMaterial.WOOD)
    }

    private fun buildWardrobe(b: Farm3DMeshBuilder, openAmount: Float) {
        val w = 1.55f
        val d = 0.72f
        val h = 2.05f
        b.setMaterial(Farm3DMaterial.WOOD)
        // Outer carcass & interior hanging rail + soft colored clothes visible when doors swing open!
        b.addBoxFromBase(0f, 0f, -d * 0.44f, w, h, 0.10f, WOOD_DARK, snowMask = 0f)
        b.addBoxFromBase(-w * 0.46f, 0f, 0f, 0.10f, h, d, WOOD_DARK, snowMask = 0f)
        b.addBoxFromBase(w * 0.46f, 0f, 0f, 0.10f, h, d, WOOD_DARK, snowMask = 0f)
        b.addBoxFromBase(0f, 0f, 0f, w, 0.14f, d, WOOD_DARK, snowMask = 0f)
        b.addBoxFromBase(0f, h - 0.10f, 0f, w + 0.08f, 0.12f, d + 0.08f, WOOD, snowMask = 0f)
        // Chrome hanging rail inside + cozy hanging shirts
        b.addCylinder(0f, 1.62f, -0.04f, 0.03f, 0.03f, w - 0.24f, CHROME, 8, matId = Farm3DMaterial.METAL)
        b.push(); b.translate(0f, 1.62f, -0.04f); b.rotateZ(90f)
        b.addCylinder(0f, -(w - 0.24f) * 0.5f, 0f, 0.025f, 0.025f, w - 0.24f, CHROME, 8, matId = Farm3DMaterial.METAL)
        b.pop()
        b.setMaterial(Farm3DMaterial.FABRIC)
        val hangColors = listOf(Rgba.fromHex(0xE07A5F), Rgba.fromHex(0x81B29A), Rgba.fromHex(0x6D8DB5), Rgba.fromHex(0xE9C46A))
        hangColors.forEachIndexed { idx, col ->
            b.addBoxFromBase(-0.42f + idx * 0.28f, 0.88f, -0.04f, 0.16f, 0.68f, 0.34f, col, snowMask = 0f)
        }
        // Double hinged doors swinging outward based on openAmount (0..1)
        val angle = openAmount.coerceIn(0f, 1f) * 85f
        val doorW = (w - 0.14f) * 0.5f
        b.setMaterial(Farm3DMaterial.WOOD)
        // Left door hinged at (-w/2 + 0.07, d/2)
        b.push()
        b.translate(-w * 0.5f + 0.07f, 0.14f, d * 0.44f)
        b.rotateY(-angle)
        b.addBoxFromBase(doorW * 0.5f, 0f, 0f, doorW - 0.02f, h - 0.24f, 0.07f, WOOD_LIGHT, snowMask = 0f)
        b.addEllipsoid(doorW - 0.12f, 0.88f, 0.07f, 0.04f, 0.04f, 0.04f, GOLD, 4, 6, matId = Farm3DMaterial.METAL)
        b.pop()
        // Right door hinged at (+w/2 - 0.07, d/2)
        b.push()
        b.translate(w * 0.5f - 0.07f, 0.14f, d * 0.44f)
        b.rotateY(angle)
        b.addBoxFromBase(-doorW * 0.5f, 0f, 0f, doorW - 0.02f, h - 0.24f, 0.07f, WOOD_LIGHT, snowMask = 0f)
        b.addEllipsoid(-(doorW - 0.12f), 0.88f, 0.07f, 0.04f, 0.04f, 0.04f, GOLD, 4, 6, matId = Farm3DMaterial.METAL)
        b.pop()
    }

    private fun buildKitchenWaterBarrel(
        b: Farm3DMeshBuilder,
        waterB: Farm3DMeshBuilder,
        waterCharges: Int,
        isGardenBarrel: Boolean = false
    ) {
        val staveColor = if (isGardenBarrel) WOOD.shade(0.86f) else WOOD
        val hoopColor = if (isGardenBarrel) Rgba.fromHex(0x464C52) else METAL
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addHollowCylinder(0f, 0f, 0f, outerRBot = 0.36f, outerRTop = 0.34f, innerR = 0.27f, height = 0.90f, color = staveColor, segments = 14, innerColor = WOOD_DARK.shade(0.72f))
        b.addInnerDisk(0f, 0.12f, 0f, 0.27f, WOOD_DARK.shade(0.7f), segments = 12)
        b.addCylinder(0f, 0.22f, 0f, 0.37f, 0.37f, 0.055f, hoopColor, 14, gloss = 0.55f, matId = Farm3DMaterial.METAL)
        b.addCylinder(0f, 0.66f, 0f, 0.355f, 0.355f, 0.055f, hoopColor, 14, gloss = 0.55f, matId = Farm3DMaterial.METAL)
        // 4 distinct discrete fill tiers: 0 = completely hidden/empty, 1..5 = 25%, 6..10 = 50%, 11..15 = 75%, 16..20 = 100%
        val tier = when {
            waterCharges <= 0 -> 0
            waterCharges <= 5 -> 1
            waterCharges <= 10 -> 2
            waterCharges <= 15 -> 3
            else -> 4
        }
        if (tier > 0) {
            val levelY = when (tier) {
                1 -> 0.28f
                2 -> 0.46f
                3 -> 0.64f
                else -> 0.82f
            }
            val depthFrac = tier / 4f
            waterB.addWaterDisc(
                cx = 0f, y = levelY, cz = 0f, rx = 0.265f,
                centerColor = Rgba(0.18f, 0.58f + depthFrac * 0.04f, 0.78f + depthFrac * 0.05f, 0.82f),
                edgeColor = Rgba(0.45f, 0.80f, 0.92f, 0.66f),
                segments = 12
            )
        }
    }

    private fun buildWoodshed(b: Farm3DMeshBuilder, logCount: Int) {
        val w = 2.06f; val d = 1.22f; val h = 1.68f
        // Stone foundation piers keeping firewood off damp soil
        b.setMaterial(Farm3DMaterial.STONE)
        for (sx in listOf(-w * 0.44f, w * 0.44f)) {
            for (sz in listOf(-d * 0.40f, d * 0.40f)) {
                b.addRoundedBoxFromBase(sx, 0f, sz, 0.24f, 0.14f, 0.24f, STONE, bevel = 0.025f, snowMask = 0.4f)
            }
        }
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addBoxFromBase(0f, 0.10f, 0f, w, 0.09f, d, WOOD_DARK, snowMask = 0.2f)
        // Rear slatted back wall & corner posts with rafters
        for (sx in listOf(-w * 0.45f, w * 0.45f)) {
            for (sz in listOf(-d * 0.42f, d * 0.42f)) {
                b.addBoxFromBase(sx, 0.18f, sz, 0.13f, h - 0.10f, 0.13f, WOOD_DARK, snowMask = 0.2f)
            }
        }
        for (r in 0..3) {
            b.addBoxFromBase(0f, 0.34f + r * 0.32f, -d * 0.46f, w - 0.12f, 0.18f, 0.045f, WOOD.shade(0.90f + (r % 2) * 0.08f), snowMask = 0.1f)
        }
        // Sloped rustic roof + exposed ridge beam
        b.addGabledRoof(0f, h + 0.06f, 0f, w + 0.38f, d + 0.42f, 0.50f, Rgba.fromHex(0x8C4332), WOOD_DARK, snowMask = 1.0f)
        b.addRoundedBoxFromBase(0f, h + 0.54f, 0f, w + 0.42f, 0.08f, 0.11f, WOOD_DARK, bevel = 0.02f, snowMask = 0.9f)
        // Individual 3D stacked logs visibly matching woodshedLogCount 1-by-1!
        val visibleLogs = logCount.coerceIn(0, 18)
        for (i in 0 until visibleLogs) {
            val row = i / 6
            val col = i % 6
            val stagger = if (row % 2 == 1) 0.04f else 0f
            val lx = -0.68f + col * 0.27f + stagger
            val ly = 0.28f + row * 0.22f
            b.push()
            b.translate(lx, ly, -0.40f)
            b.rotateX(90f)
            b.addCylinder(0f, 0f, 0f, 0.112f, 0.108f, 0.80f, WOOD_DARK.shade(0.92f + (i % 3) * 0.07f), 8)
            b.addCylinder(0f, 0.785f, 0f, 0.095f, 0.095f, 0.026f, Rgba.fromHex(if (i % 2 == 0) 0xD2A972 else 0xC69A64), 8)
            b.pop()
        }
    }

    private fun buildCornerBowl(b: Farm3DMeshBuilder, waterB: Farm3DMeshBuilder, isWater: Boolean, fillLevel: Float) {
        val rimC = if (isWater) Rgba.fromHex(0x5E859E) else Rgba.fromHex(0xC26D48)
        b.setMaterial(Farm3DMaterial.CERAMIC)
        b.addHollowCylinder(0f, 0f, 0f, outerRBot = 0.34f, outerRTop = 0.40f, innerR = 0.30f, height = 0.24f, color = rimC, segments = 12, innerColor = rimC.shade(0.7f))
        b.addInnerDisk(0f, 0.05f, 0f, 0.30f, rimC.shade(0.55f), 10)
        val frac = fillLevel.coerceIn(0f, 1f)
        if (frac > 0.04f) {
            if (isWater) {
                waterB.addWaterDisc(
                    cx = 0f, y = 0.06f + frac * 0.15f, cz = 0f, rx = 0.29f,
                    centerColor = Rgba(0.20f, 0.60f, 0.80f, 0.82f),
                    edgeColor = Rgba(0.45f, 0.82f, 0.94f, 0.65f),
                    segments = 10
                )
            } else {
                b.setMaterial(Farm3DMaterial.WICKER_STRAW)
                b.addEllipsoid(0f, 0.08f + frac * 0.10f, 0f, 0.27f, 0.06f + frac * 0.05f, 0.27f, Rgba.fromHex(0xE0BE64), 4, 8)
            }
        }
    }

    fun buildWheelbarrowStatic(b: Farm3DMeshBuilder, carriedLogs: Int = 0, pushing: Boolean = false) {
        // Wooden angled tray + corner iron brackets + top rim slats
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addRoundedBoxFromBase(0f, 0.32f, 0f, 1.00f, 0.14f, 0.64f, WOOD, bevel = 0.03f, snowMask = 0.4f)
        b.addRoundedBoxFromBase(0f, 0.44f, -0.31f, 1.08f, 0.27f, 0.07f, WOOD_LIGHT, bevel = 0.02f, snowMask = 0.5f)
        b.addRoundedBoxFromBase(0f, 0.44f, 0.31f, 1.08f, 0.27f, 0.07f, WOOD_LIGHT, bevel = 0.02f, snowMask = 0.5f)
        b.addRoundedBoxFromBase(-0.50f, 0.44f, 0f, 0.07f, 0.27f, 0.68f, WOOD, bevel = 0.02f, snowMask = 0.4f)
        b.addRoundedBoxFromBase(0.50f, 0.44f, 0f, 0.07f, 0.29f, 0.68f, WOOD, bevel = 0.02f, snowMask = 0.4f)
        // Forged iron corner straps reinforcing the wooden cart
        for (sx in listOf(-0.50f, 0.50f)) {
            for (sz in listOf(-0.31f, 0.31f)) {
                b.addBoxFromBase(sx, 0.44f, sz, 0.09f, 0.27f, 0.09f, METAL, snowMask = 0f, matId = Farm3DMaterial.METAL)
            }
        }
        // Stacked cut firewood logs inside tray when hauling forest logs; otherwise neat empty tray interior
        val logsToShow = carriedLogs.coerceIn(0, 8)
        if (logsToShow > 0) {
            for (i in 0 until logsToShow) {
                val row = i / 4
                val col = i % 4
                val lz = -0.19f + col * 0.13f
                val ly = 0.53f + row * 0.16f
                b.push()
                b.translate(-0.36f, ly, lz)
                b.rotateZ(-90f)
                b.addCylinder(0f, 0f, 0f, 0.088f, 0.084f, 0.72f, WOOD_DARK.shade(0.92f + (i % 3) * 0.08f), 7)
                b.addCylinder(0f, 0.705f, 0f, 0.075f, 0.075f, 0.022f, Rgba.fromHex(0xD2A972), 7)
                b.pop()
            }
        } else {
            b.addBoxFromBase(0f, 0.46f, 0f, 0.88f, 0.04f, 0.52f, WOOD_DARK.shade(0.75f), snowMask = 0f)
        }
        // Twin angled shaft arms + leather handle grips raised cleanly to avatar grip height (~0.56m)!
        b.push()
        b.translate(0.55f, 0.30f, 0f)
        b.rotateZ(if (pushing) -29f else -11f)
        b.addRoundedBoxFromBase(-0.72f, 0f, -0.24f, 1.56f, 0.07f, 0.07f, WOOD_DARK, bevel = 0.02f)
        b.addRoundedBoxFromBase(-0.72f, 0f, 0.24f, 1.56f, 0.07f, 0.07f, WOOD_DARK, bevel = 0.02f)
        b.addRoundedBoxFromBase(-1.46f, 0f, -0.24f, 0.20f, 0.09f, 0.09f, Rgba.fromHex(0x70422C), bevel = 0.02f, matId = Farm3DMaterial.LEATHER)
        b.addRoundedBoxFromBase(-1.46f, 0f, 0.24f, 0.20f, 0.09f, 0.09f, Rgba.fromHex(0x70422C), bevel = 0.02f, matId = Farm3DMaterial.LEATHER)
        b.pop()
        // Rear support legs with cross brace
        b.addBoxFromBase(-0.38f, 0f, -0.22f, 0.07f, 0.32f, 0.07f, WOOD_DARK)
        b.addBoxFromBase(-0.38f, 0f, 0.22f, 0.07f, 0.32f, 0.07f, WOOD_DARK)
        b.addBoxFromBase(-0.38f, 0.14f, 0f, 0.05f, 0.05f, 0.46f, METAL, snowMask = 0f, matId = Farm3DMaterial.METAL)
        // Upright spoked steel-rimmed wheel oriented perpendicular to ground on X axle!
        b.push()
        b.translate(0.66f, 0.26f, 0f)
        b.rotateX(90f)
        b.addCylinder(0f, -0.055f, 0f, 0.26f, 0.26f, 0.11f, METAL, 14, gloss = 0.55f, matId = Farm3DMaterial.METAL)
        b.addCylinder(0f, -0.062f, 0f, 0.19f, 0.19f, 0.125f, WOOD_DARK, 12, matId = Farm3DMaterial.WOOD)
        for (i in 0 until 4) {
            b.push()
            b.rotateY(i * 45f)
            b.addBox(0f, 0f, 0f, 0.38f, 0.08f, 0.032f, WOOD_LIGHT, snowMask = 0f, matId = Farm3DMaterial.WOOD)
            b.pop()
        }
        b.addCylinder(0f, -0.08f, 0f, 0.065f, 0.065f, 0.16f, GOLD, 8, gloss = 0.72f, matId = Farm3DMaterial.METAL)
        b.pop()
    }

    private fun buildHayBale(b: Farm3DMeshBuilder) {
        b.setMaterial(Farm3DMaterial.WICKER_STRAW)
        b.addRoundedBoxFromBase(0f, 0f, 0f, 1.10f, 0.56f, 0.72f, Rgba.fromHex(0xE8C262), bevel = 0.08f, snowMask = 0.4f)
        b.addRoundedBoxFromBase(-0.28f, 0f, 0f, 0.05f, 0.58f, 0.74f, Rgba.fromHex(0x9C7235), bevel = 0.015f, matId = Farm3DMaterial.FABRIC)
        b.addRoundedBoxFromBase(0.28f, 0f, 0f, 0.05f, 0.58f, 0.74f, Rgba.fromHex(0x9C7235), bevel = 0.015f, matId = Farm3DMaterial.FABRIC)
        // Slightly rotated top bale for cozy organic stacked silhouette
        b.push()
        b.translate(0.14f, 0.55f, 0.02f)
        b.rotateY(14f)
        b.addRoundedBoxFromBase(0f, 0f, 0f, 0.94f, 0.48f, 0.62f, Rgba.fromHex(0xDFB654), bevel = 0.07f, snowMask = 0.6f)
        b.addRoundedBoxFromBase(-0.24f, 0f, 0f, 0.045f, 0.50f, 0.64f, Rgba.fromHex(0x9C7235), bevel = 0.015f, matId = Farm3DMaterial.FABRIC)
        b.addRoundedBoxFromBase(0.24f, 0f, 0f, 0.045f, 0.50f, 0.64f, Rgba.fromHex(0x9C7235), bevel = 0.015f, matId = Farm3DMaterial.FABRIC)
        b.pop()
    }

    /**
     * Genuine hollow wooden drinking trough with recessed plank interior and fill-level-scaled translucent water.
     */
    private fun buildWaterTrough(b: Farm3DMeshBuilder, waterB: Farm3DMeshBuilder, fillLevel: Float) {
        val lvlClamped = fillLevel.coerceIn(0f, 1f)
        b.addHollowRectBasin(
            cx = 0f, bottomY = 0f, cz = 0f,
            outerX = 1.70f, height = 0.56f, outerZ = 0.78f,
            wallThickness = 0.10f, floorThickness = 0.09f,
            outerColor = WOOD_DARK, rimColor = WOOD,
            innerColor = WOOD_DARK.shade(0.70f), bevel = 0.03f, snowMask = 0.35f, matId = Farm3DMaterial.WOOD
        )
        // Exterior iron hoops around outer sides only (leaving open top completely clear!)
        b.setMaterial(Farm3DMaterial.METAL)
        b.addRoundedBoxFromBase(0f, 0.14f, 0.39f, 1.72f, 0.05f, 0.03f, METAL, bevel = 0.01f, gloss = 0.45f)
        b.addRoundedBoxFromBase(0f, 0.14f, -0.39f, 1.72f, 0.05f, 0.03f, METAL, bevel = 0.01f, gloss = 0.45f)
        b.addRoundedBoxFromBase(0f, 0.38f, 0.39f, 1.72f, 0.05f, 0.03f, METAL, bevel = 0.01f, gloss = 0.45f)
        b.addRoundedBoxFromBase(0f, 0.38f, -0.39f, 1.72f, 0.05f, 0.03f, METAL, bevel = 0.01f, gloss = 0.45f)
        // Brass fill spigot pipe on left end
        b.addCylinder(-0.92f, 0f, 0f, 0.045f, 0.045f, 0.82f, METAL, 8, gloss = 0.6f)
        b.addBoxFromBase(-0.80f, 0.76f, 0f, 0.24f, 0.055f, 0.055f, GOLD, snowMask = 0f, gloss = 0.75f)
        // Recessed translucent water sitting deep inside trough walls (drops visibly as animals drink!)
        if (lvlClamped > 0.04f) {
            val waterY = 0.12f + 0.31f * lvlClamped
            waterB.addWaterRect(
                cx = 0f, y = waterY, cz = 0f,
                sx = 1.46f, sz = 0.54f,
                centerColor = Rgba(0.24f, 0.64f, 0.80f, 0.74f),
                edgeColor = Rgba(0.48f, 0.84f, 0.94f, 0.52f)
            )
        }
    }

    // --- 6 Balanced Shop Bundle Props ---

    private fun buildGazebo(b: Farm3DMeshBuilder, lvl: Int, isNight: Boolean) {
        val w = 3.05f + (lvl - 1) * 0.20f
        val d = 2.85f + (lvl - 1) * 0.20f
        val hw = w * 0.46f
        val hd = d * 0.46f
        val roofY = 2.48f

        // Raised timber pavilion deck + corner stone plinths
        b.setMaterial(Farm3DMaterial.STONE)
        b.addRoundedBoxFromBase(0f, 0f, 0f, w + 0.16f, 0.10f, d + 0.16f, STONE, bevel = 0.03f, snowMask = 0.25f)
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addRoundedBoxFromBase(0f, 0.10f, 0f, w, 0.08f, d, WOOD_LIGHT, bevel = 0.025f, snowMask = 0.2f)
        listOf(-hw to -hd, hw to -hd, -hw to hd, hw to hd).forEach { (px, pz) ->
            b.addRoundedBoxFromBase(px, 0.14f, pz, 0.28f, 0.24f, 0.28f, STONE_LIGHT, bevel = 0.03f, matId = Farm3DMaterial.STONE)
            b.addCylinder(px, 0.36f, pz, 0.10f, 0.09f, roofY - 0.36f, WOOD_DARK, 10)
        }
        // Decorative wooden railings along back, left, and right (front wide open for entry!)
        b.addRoundedBoxFromBase(0f, 0.88f, -hd, w * 0.92f, 0.08f, 0.10f, CREAM, bevel = 0.02f, matId = Farm3DMaterial.PAINTED_WOOD)
        b.addRoundedBoxFromBase(-hw, 0.88f, 0f, 0.10f, 0.08f, d * 0.92f, CREAM, bevel = 0.02f, matId = Farm3DMaterial.PAINTED_WOOD)
        b.addRoundedBoxFromBase(hw, 0.88f, 0f, 0.10f, 0.08f, d * 0.92f, CREAM, bevel = 0.02f, matId = Farm3DMaterial.PAINTED_WOOD)
        for (i in -3..3) {
            if (i != 0) b.addBoxFromBase(i * 0.34f, 0.18f, -hd, 0.06f, 0.70f, 0.05f, CREAM.shade(0.95f), snowMask = 0f, matId = Farm3DMaterial.PAINTED_WOOD)
        }
        for (i in -2..2) {
            b.addBoxFromBase(-hw, 0.18f, i * 0.38f, 0.05f, 0.70f, 0.06f, CREAM.shade(0.95f), snowMask = 0f, matId = Farm3DMaterial.PAINTED_WOOD)
            b.addBoxFromBase(hw, 0.18f, i * 0.38f, 0.05f, 0.70f, 0.06f, CREAM.shade(0.95f), snowMask = 0f, matId = Farm3DMaterial.PAINTED_WOOD)
        }
        // Built-in cushioned perimeter bench + small center tea table
        b.addRoundedBoxFromBase(0f, 0.18f, -hd + 0.34f, w * 0.76f, 0.28f, 0.56f, WOOD, bevel = 0.03f)
        b.addRoundedBoxFromBase(0f, 0.46f, -hd + 0.34f, w * 0.72f, 0.10f, 0.50f, Rgba.fromHex(0x88AA94), bevel = 0.04f, matId = Farm3DMaterial.FABRIC)
        b.addCylinder(0f, 0.18f, 0.16f, 0.06f, 0.08f, 0.42f, WOOD_DARK, 10)
        b.addCylinder(0f, 0.58f, 0.16f, 0.46f, 0.46f, 0.06f, WOOD_LIGHT, 12)
        b.addEllipsoid(0f, 0.68f, 0.16f, 0.11f, 0.075f, 0.11f, PORCELAIN, 5, 10, gloss = 0.74f, matId = Farm3DMaterial.CERAMIC)

        // Pitched terracotta pergola roof + warm hanging brass lantern
        b.addGabledRoof(0f, roofY - 0.06f, 0f, w + 0.60f, d + 0.60f, 0.96f, Rgba.fromHex(0xB8593E), CREAM, snowMask = 1.0f)
        val lampGlow = if (isNight) Rgba.fromHex(0xFFEA8E) else Rgba.fromHex(0xF6EAC4)
        b.addCylinder(0f, roofY - 0.32f, 0f, 0.025f, 0.025f, 0.34f, METAL, 6, matId = Farm3DMaterial.METAL)
        b.addEllipsoid(0f, roofY - 0.36f, 0f, 0.16f, 0.18f, 0.16f, lampGlow, 5, 10, gloss = 0.5f, matId = Farm3DMaterial.PLAIN)
    }

    private fun buildLampPost(b: Farm3DMeshBuilder, lvl: Int, isNight: Boolean) {
        val h = 2.45f + (lvl - 1) * 0.20f
        b.setMaterial(Farm3DMaterial.METAL)
        b.addCylinder(0f, 0f, 0f, 0.24f, 0.16f, 0.18f, Rgba.fromHex(0x2F363D), 10, snowMask = 0.4f, gloss = 0.5f)
        b.addCylinder(0f, 0.18f, 0f, 0.11f, 0.08f, 0.34f, Rgba.fromHex(0x2F363D), 10, gloss = 0.5f)
        b.addCylinder(0f, 0.52f, 0f, 0.055f, 0.044f, h - 0.52f, Rgba.fromHex(0x363D45), 10, gloss = 0.58f)
        // Curved arm & hanging Victorian lantern
        b.addRoundedBoxFromBase(0.16f, h - 0.04f, 0f, 0.38f, 0.055f, 0.055f, Rgba.fromHex(0x363D45), bevel = 0.015f, gloss = 0.6f)
        b.addCylinder(0.32f, h - 0.16f, 0f, 0.022f, 0.022f, 0.14f, GOLD, 6, gloss = 0.78f)
        val glow = if (isNight) Rgba.fromHex(0xFFEA8A) else Rgba.fromHex(0xEFE3B4)
        b.addCylinder(0.32f, h - 0.44f, 0f, 0.11f, 0.14f, 0.28f, glow, 6, gloss = 0.45f, matId = Farm3DMaterial.PLAIN)
        b.addCone(0.32f, h - 0.16f, 0f, 0.18f, 0.13f, Rgba.fromHex(0x2B3036), 6, snowMask = 0.8f, gloss = 0.6f)
        b.addCylinder(0.32f, h - 0.46f, 0f, 0.12f, 0.09f, 0.04f, Rgba.fromHex(0x2B3036), 6, gloss = 0.6f)
    }

    private fun buildFenceLamp(b: Farm3DMeshBuilder, isNight: Boolean) {
        b.setMaterial(Farm3DMaterial.STONE)
        b.addRoundedBoxFromBase(0f, 0f, 0f, 0.24f, 0.12f, 0.24f, STONE, bevel = 0.025f, snowMask = 0.4f)
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addRoundedBoxFromBase(0f, 0.12f, 0f, 0.15f, 0.94f, 0.15f, WOOD_DARK, bevel = 0.02f, snowMask = 0.3f)
        val glow = if (isNight) Rgba.fromHex(0xFFEA8E) else Rgba.fromHex(0xF3E6BA)
        b.addRoundedBoxFromBase(0f, 1.06f, 0f, 0.22f, 0.26f, 0.22f, glow, bevel = 0.03f, gloss = 0.45f, matId = Farm3DMaterial.PLAIN)
        b.setMaterial(Farm3DMaterial.METAL)
        b.addRoundedBoxFromBase(0f, 1.04f, 0f, 0.27f, 0.04f, 0.27f, Rgba.fromHex(0x363C42), bevel = 0.01f, gloss = 0.6f)
        b.addCone(0f, 1.32f, 0f, 0.21f, 0.16f, Rgba.fromHex(0x363C42), 4, snowMask = 0.9f, gloss = 0.6f)
    }

    private fun buildLoungeSet(b: Farm3DMeshBuilder, lvl: Int) {
        val cushionC = if (lvl >= 2) Rgba.fromHex(0x7FA68C) else Rgba.fromHex(0xE2BA8A)
        // Center low round wooden coffee table + tea mug
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addCylinder(0f, 0f, 0f, 0.07f, 0.09f, 0.42f, WOOD_DARK, 10)
        b.addCylinder(0f, 0.40f, 0f, 0.48f, 0.48f, 0.06f, WOOD_LIGHT, 14)
        b.addCylinder(-0.10f, 0.46f, 0.04f, 0.055f, 0.065f, 0.10f, PORCELAIN, 10, gloss = 0.72f, matId = Farm3DMaterial.CERAMIC)
        b.addCylinder(0.12f, 0.46f, -0.04f, 0.055f, 0.065f, 0.10f, TERRA, 10, gloss = 0.68f, matId = Farm3DMaterial.CERAMIC)
        // Left & right angled wooden lounge armchairs with plush cushions
        for (side in listOf(-1f, 1f)) {
            b.push()
            b.translate(side * 0.92f, 0f, 0.06f)
            b.rotateY(side * -72f)
            b.setMaterial(Farm3DMaterial.WOOD)
            for (sx in listOf(-0.30f, 0.30f)) {
                for (sz in listOf(-0.26f, 0.26f)) {
                    b.addCylinder(sx, 0f, sz, 0.04f, 0.045f, 0.34f, WOOD_DARK, 8)
                }
                b.addRoundedBoxFromBase(sx, 0.56f, 0f, 0.08f, 0.05f, 0.62f, WOOD, bevel = 0.02f)
            }
            b.addRoundedBoxFromBase(0f, 0.32f, 0f, 0.68f, 0.08f, 0.66f, WOOD, bevel = 0.02f)
            b.addRoundedBoxFromBase(0f, 0.40f, 0.03f, 0.58f, 0.12f, 0.56f, cushionC, bevel = 0.05f, matId = Farm3DMaterial.FABRIC)
            b.addRoundedBoxFromBase(0f, 0.40f, -0.28f, 0.66f, 0.54f, 0.10f, WOOD, bevel = 0.03f)
            b.addRoundedBoxFromBase(0f, 0.48f, -0.20f, 0.56f, 0.42f, 0.11f, cushionC.shade(1.06f), bevel = 0.05f, matId = Farm3DMaterial.FABRIC)
            b.pop()
        }
    }

    private fun buildPatioSofaSet(b: Farm3DMeshBuilder, lvl: Int) {
        val wickerC = Rgba.fromHex(0xB88B56)
        val padC = if (lvl >= 2) Rgba.fromHex(0x749CA6) else CREAM.shade(0.96f)
        // Woven wicker 2-seater patio sofa + side table
        b.setMaterial(Farm3DMaterial.WICKER_STRAW)
        b.addRoundedBoxFromBase(-0.18f, 0.06f, -0.18f, 1.78f, 0.34f, 0.82f, wickerC, bevel = 0.06f, snowMask = 0.2f)
        b.addRoundedBoxFromBase(-0.18f, 0.38f, -0.50f, 1.78f, 0.52f, 0.18f, wickerC.shade(0.92f), bevel = 0.05f)
        b.addRoundedBoxFromBase(-1.00f, 0.34f, -0.14f, 0.18f, 0.34f, 0.78f, wickerC.shade(0.90f), bevel = 0.05f)
        b.addRoundedBoxFromBase(0.64f, 0.34f, -0.14f, 0.18f, 0.34f, 0.78f, wickerC.shade(0.90f), bevel = 0.05f)
        // Soft linen seat & backrest cushions
        b.setMaterial(Farm3DMaterial.FABRIC)
        b.addRoundedBoxFromBase(-0.56f, 0.38f, -0.12f, 0.72f, 0.13f, 0.64f, padC, bevel = 0.05f)
        b.addRoundedBoxFromBase(0.20f, 0.38f, -0.12f, 0.72f, 0.13f, 0.64f, padC, bevel = 0.05f)
        b.addEllipsoid(-0.56f, 0.66f, -0.34f, 0.32f, 0.20f, 0.10f, padC.shade(1.04f), 5, 10)
        b.addEllipsoid(0.20f, 0.66f, -0.34f, 0.32f, 0.20f, 0.10f, padC.shade(1.04f), 5, 10)
        // Matching wicker side coffee table with ceramic planter succulent
        b.setMaterial(Farm3DMaterial.WICKER_STRAW)
        b.addRoundedBoxFromBase(1.08f, 0f, 0.18f, 0.58f, 0.38f, 0.58f, wickerC.shade(0.96f), bevel = 0.04f, snowMask = 0.3f)
        b.addCylinder(1.08f, 0.38f, 0.18f, 0.09f, 0.11f, 0.14f, TERRA, 10, gloss = 0.62f, matId = Farm3DMaterial.CERAMIC)
        b.addStylizedCluster(1.08f, 0.55f, 0.18f, 0.13f, 0.09f, 0.13f, Rgba.fromHex(0x699E76), segments = 6, snowMask = 0f, matId = Farm3DMaterial.FOLIAGE)
    }

    private fun buildGardenPlanter(b: Farm3DMeshBuilder, season: FarmSeason) {
        // Raised slatted wooden planter box with rich soil and seasonal blooms
        b.addHollowRectBasin(
            cx = 0f, bottomY = 0f, cz = 0f,
            outerX = 1.46f, height = 0.48f, outerZ = 0.72f,
            wallThickness = 0.08f, floorThickness = 0.08f,
            outerColor = WOOD, rimColor = WOOD_LIGHT,
            innerColor = WOOD_DARK, bevel = 0.025f, snowMask = 0.4f, matId = Farm3DMaterial.WOOD
        )
        b.setMaterial(Farm3DMaterial.METAL)
        b.addBoxFromBase(0f, 0.12f, 0.365f, 1.48f, 0.04f, 0.02f, METAL, snowMask = 0f, gloss = 0.5f)
        b.addBoxFromBase(0f, 0.34f, 0.365f, 1.48f, 0.04f, 0.02f, METAL, snowMask = 0f, gloss = 0.5f)
        b.addBoxFromBase(0f, 0.36f, 0f, 1.28f, 0.08f, 0.54f, Rgba.fromHex(0x4F3321), snowMask = 0.2f, matId = Farm3DMaterial.SOIL)
        val leafC = when (season) {
            FarmSeason.AUTUMN -> Rgba.fromHex(0xB8783A)
            FarmSeason.WINTER -> Rgba.fromHex(0x6E8E80)
            else -> LEAF
        }
        for (i in -2..2) {
            val fx = i * 0.24f
            val fz = if (i % 2 == 0) 0.10f else -0.10f
            b.addStylizedCluster(fx, 0.52f, fz, 0.16f, 0.12f, 0.15f, leafC, segments = 6, snowMask = 0.4f, matId = Farm3DMaterial.FOLIAGE)
            if (season != FarmSeason.WINTER) {
                val bloomC = when (i.mod(3)) {
                    0 -> Rgba.fromHex(0xF07884)
                    1 -> Rgba.fromHex(0xF8D658)
                    else -> Rgba.fromHex(0xC69CE6)
                }
                b.addStylizedCluster(fx, 0.64f, fz, 0.075f, 0.055f, 0.075f, bloomC, segments = 6, snowMask = 0f, matId = Farm3DMaterial.PLAIN)
            }
        }
    }

    private fun buildTree(
        b: Farm3DMeshBuilder,
        kind: String,
        season: FarmSeason,
        stage: Int,
        hasFruit: Boolean,
        @Suppress("UNUSED_PARAMETER") t: Float,
        growth01: Float? = null
    ) {
        val g = if (growth01 != null) {
            0.34f + growth01.coerceIn(0f, 1f) * 0.78f
        } else {
            when (stage.coerceIn(0, 3)) {
                0 -> 0.46f
                1 -> 0.72f
                2 -> 0.94f
                else -> 1.12f
            }
        }
        b.push()
        b.scale(g)

        val trunkH = 1.72f
        b.setMaterial(Farm3DMaterial.BARK)
        // Tapered grounded trunk with 4 flared root buttresses & natural slight crook
        for (i in 0 until 4) {
            b.push()
            b.rotateY(i * 90f + 22f)
            b.rotateX(62f)
            b.addCylinder(0f, 0f, 0f, 0.14f, 0.055f, 0.48f, WOOD_DARK.shade(0.92f), 6)
            b.pop()
        }
        b.addCylinder(0f, 0f, 0f, 0.28f, 0.18f, trunkH * 0.62f, WOOD_DARK.shade(1.04f), 9)
        b.push()
        b.translate(0f, trunkH * 0.58f, 0f)
        b.rotateZ(3.5f)
        b.addCylinder(0f, 0f, 0f, 0.185f, 0.14f, trunkH * 0.44f, WOOD_DARK.shade(1.08f), 8)
        b.pop()

        // 4 spreading primary boughs with secondary forked twigs reaching into foliage
        val boughSpecs = listOf(
            Triple(20f, 40f, 0.86f),
            Triple(115f, 36f, 0.78f),
            Triple(208f, 42f, 0.88f),
            Triple(295f, 34f, 0.74f)
        )
        boughSpecs.forEachIndexed { idx, (yaw, tilt, len) ->
            b.push()
            b.translate(0f, trunkH - 0.34f + (idx % 2) * 0.10f, 0f)
            b.rotateY(yaw)
            b.rotateZ(tilt)
            b.addCylinder(0f, 0f, 0f, 0.09f, 0.048f, len, WOOD_DARK.shade(0.98f), 6)
            b.translate(0f, len * 0.58f, 0f)
            b.rotateX(if (idx % 2 == 0) 26f else -24f)
            b.addCylinder(0f, 0f, 0f, 0.05f, 0.025f, len * 0.46f, WOOD_DARK.shade(0.90f), 5)
            b.pop()
        }

        val canopy = when {
            kind == "cherry" && season == FarmSeason.SPRING -> Rgba.fromHex(0xF6AFC1)
            season == FarmSeason.AUTUMN && kind == "oak" -> Rgba.fromHex(0xD87B3A)
            season == FarmSeason.AUTUMN && kind == "apple" -> Rgba.fromHex(0x7DA149)
            season == FarmSeason.WINTER && kind == "oak" -> Rgba.fromHex(0x7D9A8E)
            kind == "lemon" -> Rgba.fromHex(0x4E9E43)
            kind == "peach" -> Rgba.fromHex(0x5FA84B)
            else -> Rgba.fromHex(0x48933D)
        }
        // Multi-layered organic leaf-frond canopy (deep shaded core + asymmetric bough puffs + tilted leaf fans)
        b.setMaterial(Farm3DMaterial.FOLIAGE)
        b.addStylizedCluster(0f, trunkH + 0.52f, 0f, 0.88f, 0.52f, 0.84f, canopy.shade(0.76f), segments = 8, snowMask = 0.45f)

        // Asymmetric mid bough clusters aligned with primary limbs
        val midClusters = listOf(
            Triple(-0.66f, trunkH + 0.68f, 0.30f) to Triple(0.58f, 0.38f, 0.52f),
            Triple(0.68f, trunkH + 0.66f, 0.24f) to Triple(0.56f, 0.36f, 0.50f),
            Triple(-0.10f, trunkH + 0.72f, -0.60f) to Triple(0.60f, 0.40f, 0.52f),
            Triple(0.18f, trunkH + 0.62f, 0.60f) to Triple(0.54f, 0.35f, 0.48f)
        )
        midClusters.forEachIndexed { idx, (pos, rad) ->
            val shade = if (idx == 2) 0.86f else 0.94f + idx * 0.04f
            b.addStylizedCluster(pos.first, pos.second, pos.third, rad.first, rad.second, rad.third, canopy.shade(shade), segments = 7, snowMask = 0.80f)
        }

        // Overlapping tilted outer leaf-frond fans for lush multi-leaf scalloped silhouette
        val fanCount = 10
        for (i in 0 until fanCount) {
            val a = i * (360f / fanCount) + 12f
            val radA = a * (PI.toFloat() / 180f)
            val dist = 0.80f + (i % 3) * 0.16f
            val fy = trunkH + 0.44f + (i % 3) * 0.25f
            b.push()
            b.translate(cos(radA) * dist, fy, sin(radA) * dist)
            b.rotateY(-a + 90f)
            b.rotateX(20f + (i % 2) * 16f)
            b.addStylizedCluster(0f, 0f, 0f, 0.46f, 0.20f, 0.40f, canopy.shade(if (i % 2 == 0) 1.05f else 0.91f), segments = 6, snowMask = 0.88f)
            b.pop()
        }

        // Upper crown layered leaf tufts for rich depth
        val upperLeafCount = 5
        for (i in 0 until upperLeafCount) {
            val a = i * (360f / upperLeafCount) + 28f
            val radA = a * (PI.toFloat() / 180f)
            b.addStylizedCluster(
                cos(radA) * 0.42f, trunkH + 1.14f + (i % 2) * 0.10f, sin(radA) * 0.40f,
                0.42f, 0.26f, 0.38f, canopy.shade(if (i % 2 == 0) 1.14f else 1.06f), segments = 6, snowMask = 0.95f
            )
        }
        // Sunlit layered upper crown tufts
        b.addStylizedCluster(-0.18f, trunkH + 1.18f, 0.12f, 0.62f, 0.42f, 0.56f, canopy.shade(1.12f), segments = 7, snowMask = 0.95f)
        b.addStylizedCluster(0.28f, trunkH + 1.12f, -0.14f, 0.50f, 0.36f, 0.48f, canopy.shade(1.18f), segments = 7, snowMask = 1.0f)
        b.addStylizedCluster(0.02f, trunkH + 1.44f, 0.04f, 0.42f, 0.26f, 0.38f, canopy.shade(1.22f), segments = 6, snowMask = 1.0f)

        // Bright distinct ripe fruits nestled beneath outer sunlit leaf fans
        if (hasFruit && stage >= 2 && kind in listOf("apple", "cherry", "lemon", "peach")) {
            val fruitC = when (kind) {
                "apple" -> Rgba.fromHex(0xE83E3E)
                "cherry" -> Rgba.fromHex(0xD42246)
                "lemon" -> Rgba.fromHex(0xFFDF3E)
                else -> Rgba.fromHex(0xFF9F66)
            }
            val pts = listOf(
                Triple(-0.92f, trunkH + 0.58f, 0.62f),
                Triple(0.84f, trunkH + 0.64f, 0.58f),
                Triple(-0.22f, trunkH + 1.16f, 0.68f),
                Triple(0.92f, trunkH + 0.50f, -0.16f),
                Triple(-0.84f, trunkH + 0.72f, -0.40f),
                Triple(0.32f, trunkH + 1.24f, -0.44f)
            )
            pts.forEach { (fx, fy, fz) ->
                b.addStylizedCluster(fx, fy, fz, 0.135f, 0.135f, 0.135f, fruitC, segments = 6, snowMask = 0f, matId = Farm3DMaterial.PLAIN)
                b.addCylinder(fx, fy + 0.12f, fz, 0.015f, 0.012f, 0.08f, WOOD_DARK, 4, snowMask = 0f, matId = Farm3DMaterial.WOOD)
            }
        }
        b.pop()
    }

    private fun buildCypressTree(
        b: Farm3DMeshBuilder,
        stage: Int,
        @Suppress("UNUSED_PARAMETER") t: Float,
        growth01: Float? = null
    ) {
        val g = if (growth01 != null) {
            0.38f + growth01.coerceIn(0f, 1f) * 0.76f
        } else {
            0.54f + stage.coerceIn(0, 3) * 0.20f
        }
        b.push()
        b.scale(g)
        b.addCylinder(0f, 0f, 0f, 0.18f, 0.11f, 0.90f, WOOD_DARK, 8, matId = Farm3DMaterial.BARK)
        b.setMaterial(Farm3DMaterial.FOLIAGE)
        val cDark = Rgba.fromHex(0x376F3C)
        val cMid = Rgba.fromHex(0x4A8C4E)
        val cLight = Rgba.fromHex(0x63AB64)
        // 4 crisp trimmed stylized cypress tiers — ultra-fast, unmistakable silhouette!
        b.addStylizedCluster(0f, 1.25f, 0f, 0.66f, 0.68f, 0.64f, cDark, segments = 7, snowMask = 0.6f)
        b.addStylizedCluster(0f, 2.08f, 0f, 0.56f, 0.62f, 0.54f, cMid, segments = 7, snowMask = 0.8f)
        b.addStylizedCluster(0f, 2.86f, 0f, 0.44f, 0.54f, 0.42f, cMid.shade(1.08f), segments = 7, snowMask = 0.9f)
        b.addStylizedCluster(0f, 3.55f, 0f, 0.30f, 0.48f, 0.30f, cLight, segments = 6, snowMask = 1.0f)
        b.addCone(0f, 3.92f, 0f, 0.18f, 0.52f, cLight.shade(1.06f), 6, snowMask = 1.0f)
        b.pop()
    }

    private fun buildAreaRugProp(
        b: Farm3DMeshBuilder,
        w: Float,
        d: Float,
        outerC: Rgba,
        midC: Rgba,
        centerC: Rgba,
        withFringe: Boolean
    ) {
        val h = Farm3DWorld.RUG_TOP_OFFSET
        val outerBorder = if (withFringe) 0.28f else 0.12f
        val innerBorder = if (withFringe) 0.34f else 0.0f
        b.setMaterial(Farm3DMaterial.FABRIC)
        val innerW = (w - outerBorder * 2f).coerceAtLeast(0.1f)
        val innerD = (d - outerBorder * 2f).coerceAtLeast(0.1f)
        b.addBoxFromBase(0f, 0f, -(d - outerBorder) * 0.5f, w, h, outerBorder, outerC, snowMask = 0f)
        b.addBoxFromBase(0f, 0f, (d - outerBorder) * 0.5f, w, h, outerBorder, outerC, snowMask = 0f)
        b.addBoxFromBase(-(w - outerBorder) * 0.5f, 0f, 0f, outerBorder, h, innerD, outerC, snowMask = 0f)
        b.addBoxFromBase((w - outerBorder) * 0.5f, 0f, 0f, outerBorder, h, innerD, outerC, snowMask = 0f)
        if (innerBorder > 0.05f && innerW > innerBorder * 2.2f && innerD > innerBorder * 2.2f) {
            val coreW = innerW - innerBorder * 2f
            val coreD = innerD - innerBorder * 2f
            b.addBoxFromBase(0f, 0f, -(innerD - innerBorder) * 0.5f, innerW, h, innerBorder, midC, snowMask = 0f)
            b.addBoxFromBase(0f, 0f, (innerD - innerBorder) * 0.5f, innerW, h, innerBorder, midC, snowMask = 0f)
            b.addBoxFromBase(-(innerW - innerBorder) * 0.5f, 0f, 0f, innerBorder, h, coreD, midC, snowMask = 0f)
            b.addBoxFromBase((innerW - innerBorder) * 0.5f, 0f, 0f, innerBorder, h, coreD, midC, snowMask = 0f)
            b.addBoxFromBase(0f, 0f, 0f, coreW, h, coreD, centerC, snowMask = 0f)
        } else {
            b.addBoxFromBase(0f, 0f, 0f, innerW, h, innerD, midC, snowMask = 0f)
        }
        if (withFringe) {
            val fringeCount = 8
            for (i in 0 until fringeCount) {
                val zOff = -d * 0.44f + (d * 0.88f) * (i.toFloat() / (fringeCount - 1))
                b.addBoxFromBase(-w * 0.5f - 0.06f, 0f, zOff, 0.12f, h * 0.72f, 0.055f, CREAM, snowMask = 0f)
                b.addBoxFromBase(w * 0.5f + 0.06f, 0f, zOff, 0.12f, h * 0.72f, 0.055f, CREAM, snowMask = 0f)
            }
        }
    }

    private fun buildNightstandProp(b: Farm3DMeshBuilder, isNight: Boolean) {
        val lampGlow = if (isNight) Rgba.fromHex(0xFFE184) else Rgba.fromHex(0xF6E8BE)
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addRoundedBoxFromBase(0f, 0f, 0f, 0.58f, 0.56f, 0.48f, WOOD, bevel = 0.02f, snowMask = 0f)
        b.addBoxFromBase(0f, 0.28f, 0.25f, 0.42f, 0.04f, 0.04f, GOLD, snowMask = 0f, matId = Farm3DMaterial.METAL)
        b.addCylinder(0f, 0.56f, 0f, 0.08f, 0.06f, 0.18f, CREAM, 8, gloss = 0.72f, matId = Farm3DMaterial.CERAMIC)
        b.addCone(0f, 0.72f, 0f, 0.18f, 0.24f, lampGlow, 10, matId = Farm3DMaterial.FABRIC)
    }

    private fun buildWallArtProp(
        b: Farm3DMeshBuilder,
        width: Float,
        height: Float,
        frameColor: Rgba,
        canvasColor: Rgba,
        isGoldFrame: Boolean
    ) {
        b.setMaterial(if (isGoldFrame) Farm3DMaterial.METAL else Farm3DMaterial.WOOD)
        b.addBoxFromBase(0f, 1.62f, 0f, width, height, 0.07f, frameColor, snowMask = 0f)
        b.addBoxFromBase(0f, 1.70f, 0.04f, width - 0.16f, height - 0.16f, 0.03f, canvasColor, snowMask = 0f, matId = Farm3DMaterial.PLASTER)
    }

    private fun buildBathroomMirrorProp(b: Farm3DMeshBuilder) {
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addRoundedBoxFromBase(0f, 1.46f, 0f, 0.98f, 1.04f, 0.08f, WOOD_LIGHT, bevel = 0.025f, snowMask = 0f)
        b.addRoundedBoxFromBase(0f, 1.54f, 0.04f, 0.82f, 0.88f, 0.04f, Rgba.fromHex(0xCBE6F0), bevel = 0.02f, snowMask = 0f, gloss = 0.92f, matId = Farm3DMaterial.PLAIN)
    }

    private fun buildShowerHeadProp(b: Farm3DMeshBuilder) {
        b.setMaterial(Farm3DMaterial.METAL)
        b.addCylinder(0f, 0.72f, 0f, 0.036f, 0.036f, 1.62f, METAL, 10, gloss = 0.85f)
        b.addRoundedBoxFromBase(0f, 2.30f, 0.18f, 0.06f, 0.06f, 0.36f, METAL, bevel = 0.02f, snowMask = 0f, gloss = 0.85f)
        b.addCone(0f, 2.18f, 0.36f, 0.16f, 0.12f, METAL.shade(1.1f), 12, gloss = 0.85f)
    }

    private fun buildTowelShelfProp(b: Farm3DMeshBuilder) {
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addRoundedBoxFromBase(0f, 1.38f, 0f, 0.95f, 0.06f, 0.34f, WOOD_LIGHT, bevel = 0.02f, snowMask = 0f)
        b.addCylinder(-0.20f, 1.44f, 0.02f, 0.10f, 0.10f, 0.28f, CREAM, 10, matId = Farm3DMaterial.FABRIC)
        b.addCylinder(0.18f, 1.44f, 0.02f, 0.10f, 0.10f, 0.28f, Rgba.fromHex(0x88B8C8), 10, matId = Farm3DMaterial.FABRIC)
    }

    private fun buildTvScreenDynamic(b: Farm3DMeshBuilder, lvl: Int, tvOn: Boolean, t: Float) {
        val sw = 1.28f + (lvl - 1) * 0.34f
        val sh = 0.80f + (lvl - 1) * 0.16f
        val scrW = sw - 0.10f
        val scrH = sh - 0.10f
        val baseY = 0.77f
        b.setMaterial(Farm3DMaterial.PLAIN)
        if (!tvOn) {
            // Pure glossy black screen when TV is off + subtle red standby LED
            b.addBoxFromBase(0f, baseY, 0.026f, scrW, scrH, 0.016f, Rgba.fromHex(0x0B0E12), snowMask = 0f, gloss = 0.82f)
            b.addEllipsoid(sw * 0.42f, 0.742f, 0.024f, 0.014f, 0.014f, 0.012f, Rgba.fromHex(0x8C2B2B), 4, 6)
            return
        }
        val scene = ((t / 6f).toInt() % 3 + 3) % 3
        val localP = (t % 6f) / 6f
        when (scene) {
            0 -> {
                // Space shuttle / rocket launch scene
                b.addBoxFromBase(0f, baseY, 0.026f, scrW, scrH, 0.016f, Rgba.fromHex(0x101A34), snowMask = 0f, gloss = 0.62f)
                // Twinkling stars
                for (i in 0..5) {
                    val sx = ((i * 0.37f) % 0.82f - 0.41f) * scrW
                    val sy = baseY + (0.28f + ((i * 0.23f) % 0.62f)) * scrH
                    val twinkle = 0.012f + 0.008f * sin(t * 5f + i * 1.8f)
                    b.addEllipsoid(sx, sy, 0.036f, twinkle, twinkle, 0.006f, Rgba.fromHex(0xFFF6C4), 3, 6)
                }
                // Rocket rising smoothly across the screen
                val rY = baseY + (0.12f + localP * 0.56f) * scrH
                val rX = sin(t * 2.2f) * 0.04f
                // Exhaust plume flame
                val flameH = 0.14f + 0.05f * sin(t * 24f)
                b.addCone(rX, rY - flameH, 0.042f, 0.045f, flameH, Rgba.fromHex(0xFF8A2B), 6)
                b.addCone(rX, rY - flameH * 0.65f, 0.046f, 0.026f, flameH * 0.65f, Rgba.fromHex(0xFFE773), 6)
                // Shuttle body, nose cone, fins & porthole
                b.addBoxFromBase(rX, rY, 0.042f, 0.095f, 0.22f, 0.016f, Rgba.fromHex(0xF5F7FA), snowMask = 0f)
                b.addCone(rX, rY + 0.22f, 0.042f, 0.055f, 0.09f, Rgba.fromHex(0xE04A3F), 6)
                b.addBoxFromBase(rX - 0.065f, rY + 0.01f, 0.042f, 0.055f, 0.08f, 0.012f, Rgba.fromHex(0xE04A3F), snowMask = 0f)
                b.addBoxFromBase(rX + 0.065f, rY + 0.01f, 0.042f, 0.055f, 0.08f, 0.012f, Rgba.fromHex(0xE04A3F), snowMask = 0f)
                b.addEllipsoid(rX, rY + 0.14f, 0.052f, 0.022f, 0.022f, 0.008f, Rgba.fromHex(0x5CC8FF), 4, 6)
            }
            1 -> {
                // Bright sunlit hills & drifting cloud
                b.addBoxFromBase(0f, baseY, 0.026f, scrW, scrH, 0.016f, Rgba.fromHex(0x6EB4DC), snowMask = 0f, gloss = 0.65f)
                b.addBoxFromBase(0f, baseY, 0.036f, scrW - 0.02f, scrH * 0.36f, 0.008f, Rgba.fromHex(0x5DA060), snowMask = 0f)
                b.addEllipsoid(scrW * 0.24f, baseY + scrH * 0.72f, 0.040f, 0.075f, 0.075f, 0.008f, Rgba.fromHex(0xFFE680), 4, 8)
                val cloudX = -scrW * 0.40f + localP * scrW * 0.80f
                b.addEllipsoid(cloudX, baseY + scrH * 0.64f, 0.042f, 0.14f, 0.055f, 0.010f, Rgba.fromHex(0xFAFBFD), 4, 8)
            }
            else -> {
                // Aurora night mountains
                b.addBoxFromBase(0f, baseY, 0.026f, scrW, scrH, 0.016f, Rgba.fromHex(0x16263A), snowMask = 0f, gloss = 0.65f)
                val wave = sin(t * 2.1f) * 0.08f
                b.addBoxFromBase(wave, baseY + scrH * 0.56f, 0.036f, scrW * 0.72f, scrH * 0.20f, 0.008f, Rgba.fromHex(0x4EE8B0), snowMask = 0f)
                b.addBoxFromBase(-wave * 0.8f, baseY + scrH * 0.44f, 0.038f, scrW * 0.64f, scrH * 0.14f, 0.008f, Rgba.fromHex(0x63C2FF), snowMask = 0f)
                b.addCone(-scrW * 0.18f, baseY + 0.02f, 0.040f, scrW * 0.22f, scrH * 0.42f, Rgba.fromHex(0x233447), 4)
                b.addCone(scrW * 0.20f, baseY + 0.02f, 0.040f, scrW * 0.24f, scrH * 0.34f, Rgba.fromHex(0x2C3F52), 4)
            }
        }
        // Bright green power indicator LED when TV is on
        b.addEllipsoid(sw * 0.42f, 0.742f, 0.024f, 0.014f, 0.014f, 0.012f, Rgba.fromHex(0x5CE38C), 4, 6)
    }

    private fun buildRetroFridgeProp(
        b: Farm3DMeshBuilder,
        storedMeals: List<com.example.data.model.ServedMeal> = emptyList()
    ) {
        val retroMint = Rgba.fromHex(0x8ECAB6)
        b.setMaterial(Farm3DMaterial.METAL)
        // Outer shell with recessed lit interior visible when hinged door opens
        b.addRoundedBoxFromBase(0f, 0f, -0.10f, 0.86f, 1.98f, 0.68f, retroMint, bevel = 0.04f, snowMask = 0f, gloss = 0.42f)
        // Side cheeks
        b.addBoxFromBase(-0.40f, 0.06f, 0.18f, 0.06f, 1.86f, 0.26f, retroMint.shade(0.95f), snowMask = 0f)
        b.addBoxFromBase(0.40f, 0.06f, 0.18f, 0.06f, 1.86f, 0.26f, retroMint.shade(0.95f), snowMask = 0f)
        b.addBoxFromBase(0f, 0.06f, 0.18f, 0.82f, 0.06f, 0.26f, retroMint.shade(0.95f), snowMask = 0f)
        b.addBoxFromBase(0f, 1.88f, 0.18f, 0.82f, 0.06f, 0.26f, retroMint.shade(0.95f), snowMask = 0f)
        // Warm illuminated interior back wall + 3 shelves
        b.setMaterial(Farm3DMaterial.PLAIN)
        b.addBoxFromBase(0f, 0.12f, 0.23f, 0.72f, 1.76f, 0.04f, Rgba.fromHex(0xFFF9EC), snowMask = 0f)
        for (sy in listOf(0.55f, 1.02f, 1.46f)) {
            b.addBoxFromBase(0f, sy, 0.30f, 0.72f, 0.03f, 0.22f, Rgba.fromHex(0xD8EEF2), snowMask = 0f, gloss = 0.7f)
        }
        // Default milk carton & berry jar inside
        b.addBoxFromBase(-0.22f, 1.05f, 0.31f, 0.12f, 0.26f, 0.10f, Rgba.fromHex(0xFAF8F2), snowMask = 0f)
        b.addCylinder(0.18f, 1.05f, 0.31f, 0.07f, 0.07f, 0.16f, Rgba.fromHex(0xD65858), 8, gloss = 0.65f)
        // Any stored served meals appear as covered plates inside the fridge!
        storedMeals.take(3).forEachIndexed { idx, _ ->
            val my = if (idx == 0) 0.58f else if (idx == 1) 1.49f else 0.58f
            val mx = if (idx == 2) 0.18f else if (idx == 0) -0.14f else 0f
            b.addCylinder(mx, my, 0.31f, 0.14f, 0.15f, 0.04f, PORCELAIN, 10)
            b.addEllipsoid(mx, my + 0.06f, 0.31f, 0.11f, 0.055f, 0.11f, Rgba.fromHex(0xE89B4E), 4, 8)
        }
    }

    private fun buildRetroFridgeDoorDynamic(b: Farm3DMeshBuilder, openProgress: Float) {
        val retroMint = Rgba.fromHex(0x8ECAB6)
        val openDeg = openProgress.coerceIn(0f, 1f) * 98f
        b.setMaterial(Farm3DMaterial.METAL)
        b.push()
        b.translate(-0.42f, 0f, 0.39f)
        b.rotateY(-openDeg)
        b.addRoundedBoxFromBase(0.42f, 0.04f, 0.05f, 0.84f, 1.90f, 0.09f, retroMint.shade(1.02f), bevel = 0.03f, snowMask = 0f, gloss = 0.45f)
        b.addBoxFromBase(0.42f, 1.24f, 0.10f, 0.80f, 0.04f, 0.03f, METAL, snowMask = 0f, gloss = 0.78f)
        b.addBoxFromBase(0.70f, 1.42f, 0.11f, 0.05f, 0.28f, 0.07f, METAL, snowMask = 0f, gloss = 0.78f)
        b.addBoxFromBase(0.70f, 0.82f, 0.11f, 0.05f, 0.36f, 0.07f, METAL, snowMask = 0f, gloss = 0.78f)
        b.pop()
    }

    private fun buildCurtainProp(b: Farm3DMeshBuilder, customSpec: String) {
        // Wooden curtain rod + decorative brass finials mounted across window top
        b.setMaterial(Farm3DMaterial.WOOD)
        b.push()
        b.translate(0f, 2.42f, 0.06f)
        b.rotateZ(90f)
        b.addCylinder(0f, -0.86f, 0f, 0.028f, 0.028f, 1.72f, WOOD_DARK, 8)
        b.pop()
        b.setMaterial(Farm3DMaterial.METAL)
        b.addEllipsoid(-0.88f, 2.42f, 0.06f, 0.05f, 0.05f, 0.05f, GOLD, 5, 8)
        b.addEllipsoid(0.88f, 2.42f, 0.06f, 0.05f, 0.05f, 0.05f, GOLD, 5, 8)
    }

    private fun buildCurtainDrapesDynamic(b: Farm3DMeshBuilder, openProgress: Float, customSpec: String) {
        val open = openProgress.coerceIn(0f, 1f)
        val panelW = 0.72f - open * 0.42f
        val leftX = -0.80f + panelW * 0.5f
        val rightX = 0.80f - panelW * 0.5f
        val matId = com.example.data.model.ModelCustomSpec.decode(customSpec)
            .materials[com.example.data.model.MaterialRegion.FABRIC.id]
        val fabricHex = when (matId) {
            "sage" -> 0x9CB398L
            "terracotta" -> 0xCC7B5BL
            "navy" -> 0x4A607AL
            "blush" -> 0xE2B5B8L
            "mustard" -> 0xD8B05CL
            "charcoal" -> 0x56595EL
            else -> 0xE8D8C3L
        }
        val fabricC = Rgba.fromHex(fabricHex)
        b.setMaterial(Farm3DMaterial.FABRIC)
        b.addRoundedBoxFromBase(leftX, 0.98f, 0.08f, panelW, 1.44f, 0.07f, fabricC, bevel = 0.02f, snowMask = 0f)
        b.addRoundedBoxFromBase(rightX, 0.98f, 0.08f, panelW, 1.44f, 0.07f, fabricC.shade(0.97f), bevel = 0.02f, snowMask = 0f)
        // Tie-back ribbons when drawn open
        if (open > 0.4f) {
            b.addBoxFromBase(leftX, 1.42f, 0.11f, panelW + 0.02f, 0.06f, 0.03f, GOLD, snowMask = 0f)
            b.addBoxFromBase(rightX, 1.42f, 0.11f, panelW + 0.02f, 0.06f, 0.03f, GOLD, snowMask = 0f)
        }
    }

    private fun buildDiningTableProp(b: Farm3DMeshBuilder, meals: List<com.example.data.model.ServedMeal>) {
        b.setMaterial(Farm3DMaterial.WOOD)
        for (lx in listOf(-0.78f, 0.78f)) {
            for (lz in listOf(-0.38f, 0.38f)) {
                b.addBoxFromBase(lx, 0f, lz, 0.09f, 0.74f, 0.09f, WOOD_DARK, snowMask = 0f)
            }
        }
        b.addRoundedBoxFromBase(0f, 0.72f, 0f, 1.88f, 0.09f, 1.04f, WOOD_LIGHT, bevel = 0.025f, snowMask = 0f)
        // Soft linen table runner & small vase
        b.setMaterial(Farm3DMaterial.FABRIC)
        b.addBoxFromBase(0f, 0.812f, 0f, 1.72f, 0.012f, 0.34f, CREAM, snowMask = 0f)
        b.addCylinder(0f, 0.82f, 0f, 0.055f, 0.075f, 0.16f, TERRA, 8, matId = Farm3DMaterial.CERAMIC)
        b.addStylizedCluster(0f, 1.02f, 0f, 0.095f, 0.07f, 0.095f, LEAF, segments = 6, snowMask = 0f, matId = Farm3DMaterial.FOLIAGE)
        meals.take(4).forEachIndexed { i, _ ->
            val mx = if (i % 2 == 0) -0.46f else 0.46f
            val mz = if (i < 2) -0.22f else 0.22f
            buildServedDish(b, mx, 0.825f, mz)
        }
    }

    private fun buildKitchenBarProp(b: Farm3DMeshBuilder, meals: List<com.example.data.model.ServedMeal>) {
        // American kitchen island bar with stone top & 2 bar stools
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addRoundedBoxFromBase(0f, 0f, -0.08f, 2.04f, 0.94f, 0.56f, Rgba.fromHex(0xF0E6D6), bevel = 0.025f, snowMask = 0f)
        b.setMaterial(Farm3DMaterial.STONE)
        b.addRoundedBoxFromBase(0f, 0.94f, 0f, 2.12f, 0.09f, 0.78f, Rgba.fromHex(0xDDD7CC), bevel = 0.025f, snowMask = 0f, gloss = 0.58f)
        // Two bar stools tucked neatly under the overhang side (+Z)
        for (sx in listOf(-0.56f, 0.56f)) {
            b.setMaterial(Farm3DMaterial.WOOD)
            b.addCylinder(sx, 0f, 0.38f, 0.16f, 0.18f, 0.66f, WOOD_DARK, 8)
            b.addCylinder(sx, 0.66f, 0.38f, 0.20f, 0.20f, 0.06f, WOOD_LIGHT, 12)
        }
        meals.take(3).forEachIndexed { i, _ ->
            val mx = (i - 1) * 0.56f
            buildServedDish(b, mx, 1.035f, -0.04f)
        }
    }

    private fun buildServedDish(b: Farm3DMeshBuilder, x: Float, y: Float, z: Float) {
        b.setMaterial(Farm3DMaterial.CERAMIC)
        b.addCylinder(x, y, z, 0.14f, 0.16f, 0.035f, PORCELAIN, 12, gloss = 0.7f)
        b.setMaterial(Farm3DMaterial.PLAIN)
        b.addEllipsoid(x, y + 0.065f, z, 0.11f, 0.055f, 0.11f, Rgba.fromHex(0xDF8E42), 5, 8)
        b.addEllipsoid(x - 0.03f, y + 0.09f, z + 0.02f, 0.03f, 0.025f, 0.03f, Rgba.fromHex(0x63A658), 4, 6)
    }

    private fun buildReadyMealBadge(b: Farm3DMeshBuilder, t: Float) {
        val bob = sin(t * 4.2f) * 0.08f
        val y = 1.62f + bob
        b.setMaterial(Farm3DMaterial.PLAIN)
        // Glowing golden platter cloche above the stove when a meal finishes cooking
        b.addCylinder(0f, y, 0.10f, 0.24f, 0.26f, 0.05f, GOLD, 14, gloss = 0.72f)
        b.addEllipsoid(0f, y + 0.12f, 0.10f, 0.21f, 0.15f, 0.21f, Rgba.fromHex(0xFFF0B5), 6, 12, gloss = 0.75f)
        b.addEllipsoid(0f, y + 0.28f, 0.10f, 0.045f, 0.045f, 0.045f, GOLD, 4, 8)
    }

    private fun buildUpperCabinetProp(b: Farm3DMeshBuilder) {
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addRoundedBoxFromBase(0f, 1.78f, 0f, 1.32f, 0.78f, 0.42f, WOOD_LIGHT, bevel = 0.02f, snowMask = 0f)
        b.addBoxFromBase(0f, 1.80f, 0.22f, 0.04f, 0.74f, 0.03f, WOOD_DARK, snowMask = 0f)
        b.addBoxFromBase(-0.10f, 1.92f, 0.23f, 0.04f, 0.14f, 0.03f, GOLD, snowMask = 0f, matId = Farm3DMaterial.METAL)
        b.addBoxFromBase(0.10f, 1.92f, 0.23f, 0.04f, 0.14f, 0.03f, GOLD, snowMask = 0f, matId = Farm3DMaterial.METAL)
    }

    private fun buildRangeHoodProp(b: Farm3DMeshBuilder) {
        b.setMaterial(Farm3DMaterial.METAL)
        b.addRoundedBoxFromBase(0f, 1.88f, 0f, 0.78f, 0.28f, 0.56f, METAL, bevel = 0.02f, snowMask = 0f, gloss = 0.70f)
        b.addBoxFromBase(0f, 2.16f, -0.09f, 0.36f, 0.65f, 0.34f, METAL.shade(0.92f), snowMask = 0f, gloss = 0.70f)
    }

    private fun buildBookshelfProp(b: Farm3DMeshBuilder) {
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addRoundedBoxFromBase(0f, 0f, 0f, 0.92f, 1.85f, 0.46f, WOOD_DARK, bevel = 0.02f, snowMask = 0f)
        for (sy in listOf(0.45f, 0.92f, 1.38f)) {
            b.addBoxFromBase(0f, sy, 0.07f, 0.84f, 0.05f, 0.38f, WOOD_LIGHT, snowMask = 0f)
            b.addBoxFromBase(-0.17f, sy + 0.05f, 0.09f, 0.14f, 0.26f, 0.22f, Rgba.fromHex(0xC25E4A), snowMask = 0f, matId = Farm3DMaterial.PLAIN)
            b.addBoxFromBase(0.03f, sy + 0.05f, 0.09f, 0.12f, 0.22f, 0.22f, Rgba.fromHex(0x527B65), snowMask = 0f, matId = Farm3DMaterial.PLAIN)
            b.addBoxFromBase(0.20f, sy + 0.05f, 0.09f, 0.12f, 0.28f, 0.22f, Rgba.fromHex(0xDFB452), snowMask = 0f, matId = Farm3DMaterial.PLAIN)
        }
    }

    private fun buildKitchenChair(b: Farm3DMeshBuilder) {
        b.setMaterial(Farm3DMaterial.WOOD)
        // Four sturdy wooden legs
        for (lx in listOf(-0.20f, 0.20f)) {
            for (lz in listOf(-0.20f, 0.20f)) {
                b.addBoxFromBase(lx, 0f, lz, 0.07f, 0.46f, 0.07f, WOOD_DARK, snowMask = 0f)
            }
        }
        // Cross stretchers
        b.addBoxFromBase(0f, 0.16f, -0.20f, 0.36f, 0.04f, 0.04f, WOOD_DARK, snowMask = 0f)
        b.addBoxFromBase(0f, 0.16f, 0.20f, 0.36f, 0.04f, 0.04f, WOOD_DARK, snowMask = 0f)
        b.addBoxFromBase(-0.20f, 0.16f, 0f, 0.04f, 0.04f, 0.36f, WOOD_DARK, snowMask = 0f)
        b.addBoxFromBase(0.20f, 0.16f, 0f, 0.04f, 0.04f, 0.36f, WOOD_DARK, snowMask = 0f)
        // Seat plank + soft cream cushion
        b.addRoundedBoxFromBase(0f, 0.46f, 0f, 0.50f, 0.06f, 0.50f, WOOD_LIGHT, bevel = 0.02f, snowMask = 0f)
        b.addRoundedBoxFromBase(0f, 0.52f, 0.02f, 0.42f, 0.04f, 0.42f, Rgba.fromHex(0xE8DEC8), bevel = 0.015f, snowMask = 0f, matId = Farm3DMaterial.FABRIC)
        // Backrest posts + horizontal slats (at -Z so avatar faces +Z when seated)
        b.addBoxFromBase(-0.20f, 0.52f, -0.21f, 0.065f, 0.56f, 0.065f, WOOD_DARK, snowMask = 0f)
        b.addBoxFromBase(0.20f, 0.52f, -0.21f, 0.065f, 0.56f, 0.065f, WOOD_DARK, snowMask = 0f)
        b.addRoundedBoxFromBase(0f, 0.96f, -0.21f, 0.48f, 0.12f, 0.055f, WOOD_LIGHT, bevel = 0.015f, snowMask = 0f)
        b.addBoxFromBase(0f, 0.72f, -0.21f, 0.38f, 0.07f, 0.045f, WOOD_LIGHT, snowMask = 0f)
    }

    private fun buildLightSwitch(b: Farm3DMeshBuilder, lightsOn: Boolean) {
        // Wall-mounted ivory faceplate (easy to spot & tap at chest height)
        b.setMaterial(Farm3DMaterial.PLAIN)
        b.addRoundedBoxFromBase(0f, 1.18f, 0.04f, 0.32f, 0.44f, 0.08f, CREAM, bevel = 0.02f, snowMask = 0f, gloss = 0.45f)
        b.addRoundedBoxFromBase(0f, 1.24f, 0.09f, 0.24f, 0.32f, 0.04f, Rgba.fromHex(0xD8D0BE), bevel = 0.01f, snowMask = 0f, gloss = 0.30f)
        // Rocker paddle tilted up (ON) or down (OFF)
        val paddleY = if (lightsOn) 1.38f else 1.26f
        val paddleColor = if (lightsOn) Rgba.fromHex(0xFFF6D6) else Rgba.fromHex(0xB8B0A0)
        b.addRoundedBoxFromBase(0f, paddleY, 0.115f, 0.14f, 0.14f, 0.06f, paddleColor, bevel = 0.015f, snowMask = 0f, gloss = 0.55f)
        // Subtle indicator LED dot (warm amber when ON, dark slate when OFF)
        val ledColor = if (lightsOn) Rgba.fromHex(0xFFD14E) else Rgba.fromHex(0x5B5E63)
        b.addBoxFromBase(0f, 1.54f, 0.095f, 0.05f, 0.05f, 0.03f, ledColor, snowMask = 0f, gloss = if (lightsOn) 0.9f else 0.1f)
    }
}
