package com.example.ui.farm3d

import com.example.data.model.FarmSeason
import com.example.data.model.GardenDecor
import com.example.data.model.PendingPackCatalog
import com.example.data.model.floorLevel
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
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
        counterJoin: Farm3DKitchenGeometry.CounterJoinInfo? = null,
        onPickGeometryStart: (() -> Unit)? = null
    ) {
        val wx = Farm3DWorld.normToWorldX(decor.posX)
        val wz = Farm3DWorld.normToWorldZ(decor.posY)
        val fy = WallMount.decode(decor.wallMount)?.let { mount ->
            mountBounds(decor.accessoryId)?.let { wallBaseY(mount.wallId, decor.floorLevel, wx, wz) + mount.bottom - it.low * decor.scale.toFloat() }
        } ?: if (decor.floorLevel >= 2) {
            Farm3DWorld.floorBaseY(2, Farm3DWorld.isPointOnHouseFloor2(wx, wz) || decor.zone == "house", wx, wz)
        } else {
            Farm3DWorld.floorYAt(wx, wz)
        }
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
            appendSelectionRingLocal(b, decor, s, isMoveMode)
        }

        val cap = com.example.data.model.ModelCustomizationCatalog.capabilityForDecor(decor.accessoryId)
        val cSpec = com.example.data.model.ModelCustomSpec.decode(decor.customSpec).clampedTo(cap)
        val ws = cSpec.widthScale
        val hs = cSpec.heightScale
        val ds = cSpec.depthScale
        val ls = cSpec.legHeightScale
        val matOverrides = Farm3DMaterialOverrides.overridesForDecor(cap, cSpec)
        if (matOverrides.isNotEmpty()) {
            b.setMaterialOverrides(matOverrides)
            waterB?.setMaterialOverrides(matOverrides)
        }

        onPickGeometryStart?.invoke()
        when (decor.accessoryId) {
            "fireplace" -> buildFireplace(b, lvl, animTime, roofMode, includeDynamicFx)
            "tv_stand" -> buildTvStand(b, lvl, isNight, animTime, tvOn, includeDynamicFx, ws, hs, ds)
            "cozy_sofa" -> buildSofa(b, lvl, sofaBlanketProgress, coverOccupancy, ws, ds, ls)
            "coffee_table" -> buildCoffeeTable(b, lvl, coffeeTableItems, ws, ds, ls)
            "double_bed" -> buildDoubleBed(b, lvl, bedQuiltProgress, coverOccupancy, ws, ds, ls)
            "wardrobe" -> buildWardrobe(b, wardrobeOpenAmount, ws, hs, ds)
            "kitchen_counter" -> buildKitchenCounter(b, lvl, animTime, waterB ?: b, servedMeals.filter { it.target == "kitchen_counter" }, ws, hs, ds, cSpec.kitchenSpec, counterJoin)
            "kitchen_water_barrel" -> buildKitchenWaterBarrel(b, waterB ?: b, kitchenBarrelWater)
            "garden_water_barrel" -> buildKitchenWaterBarrel(b, waterB ?: b, gardenBarrelWater, isGardenBarrel = true)
            "bathroom_sink" -> buildBathroomSink(b, lvl, waterB ?: b)
            "toilet" -> buildToilet(b, lvl)
            "bathtub" -> buildBathtub(b, lvl, isBathtubOccupied, animTime, waterB ?: b, ws, ds, ls)
            "sprinkler" -> buildSprinkler(b, lvl, if (sprinklerOn) animTime else 0f, includeDynamicFx && sprinklerOn)
            "lantern" -> buildLantern(b, lvl, isNight, hs)
            "bench" -> buildBench(b, lvl, ws, ds, ls)
            "birdbath" -> buildBirdbath(b, waterB ?: b)
            "fairy_lights" -> buildFairyLights(b, isNight)
            "ceramic_pot" -> buildCeramicPot(b, ws, hs)
            "anadolu_amphora" -> buildAnadoluAmphora(b, ws, hs)
            "fence" -> buildDecorFence(b, ws, hs)
            "blossom_bush" -> buildBlossomBush(b, season)
            // G4 nature pack procedural fallbacks (only used when the GLB fails to load)
            "maple_tree" -> buildTree(b, "oak", season, 3, false, animTime, growth01 = 1f)
            "birch_tree" -> buildTree(b, "lemon", season, 3, false, animTime, growth01 = 1f)
            "dead_tree" -> buildDeadTreeFallback(b)
            "flowering_bush" -> buildFloweringBushFallback(b, season)
            "leafy_bush" -> buildLeafyBushFallback(b, season)
            "wildflower_clump" -> buildWildflowerClumpFallback(b, season)
            "grass_tuft" -> buildGrassTuftFallback(b, season)
            // G4 Part 2: Stylized Nature MegaKit procedural fallbacks (only used when GLB fails to load)
            "common_tree_3", "common_tree_5" -> buildCommonTreeFallback(b, season)
            "dead_tree_1" -> buildDeadTreeFallback(b)
            "pine_tree_1" -> buildPineTreeFallback(b, season, tiers = 4, heightScale = 1.0f)
            "pine_tree_5" -> buildPineTreeFallback(b, season, tiers = 5, heightScale = 1.12f)
            "twisted_tree_3" -> buildTwistedTreeFallback(b, season)
            "bush_common" -> buildBushCommonFallback(b, season, withFlowers = false)
            "bush_common_flowers" -> buildBushCommonFallback(b, season, withFlowers = true)
            "flower_3_group" -> buildFlowerGroupFallback(b, season, warmPalette = false)
            "flower_4_group" -> buildFlowerGroupFallback(b, season, warmPalette = true)
            "clover_1" -> buildCloverFallback(b, season)
            "fern_1" -> buildFernFallback(b, season)
            "grass_wispy_tall", "grass_common_tall" -> buildGrassTuftFallback(b, season)
            "plant_1" -> buildPlantFallback(b, season)
            "rock_medium_1" -> buildBoulderFallback(b, season, rx = 0.72f, ry = 0.56f, rz = 0.68f, seed = 1)
            "rock_medium_2" -> buildBoulderFallback(b, season, rx = 0.68f, ry = 0.48f, rz = 0.56f, seed = 2)
            "rock_medium_3" -> buildBoulderFallback(b, season, rx = 0.82f, ry = 0.62f, rz = 0.82f, seed = 3)
            "pebble_round_1", "pebble_round_4" -> buildPebbleFallback(b, season, rounded = true)
            "pebble_square_1" -> buildPebbleFallback(b, season, rounded = false)
            "rock_path_round_small_1" -> buildRockPathFallback(b, season, rounded = true, wide = false)
            "rock_path_square_small_2" -> buildRockPathFallback(b, season, rounded = false, wide = false)
            "rock_path_square_wide" -> buildRockPathFallback(b, season, rounded = false, wide = true)
            "mushroom_common" -> buildMushroomFallback(b, shelfVariant = false)
            "mushroom_laetiporus" -> buildMushroomFallback(b, shelfVariant = true)
            "wishing_well" -> buildWishingWell(b, waterB ?: b, includeDynamicBucket = includeDynamicFx, hs = hs)
            "wheelbarrow" -> buildWheelbarrowStatic(b, carriedLogs = parkedWheelbarrowLogs)
            "woodshed" -> buildWoodshed(b, woodshedLogCount)
            "hay_bale" -> buildHayBale(b)
            "water_trough" -> buildWaterTrough(b, waterB ?: b, waterTroughLevel)
            "corner_feed_bowl" -> buildCornerBowl(b, waterB ?: b, isWater = false, fillLevel = cornerFeedBowlLevel)
            "corner_water_bowl" -> buildCornerBowl(b, waterB ?: b, isWater = true, fillLevel = cornerWaterBowlLevel)
            "gazebo" -> buildGazebo(b, lvl, isNight)
            "lamp_post" -> buildLampPost(b, lvl, isNight, hs)
            "fence_lamp" -> buildFenceLamp(b, isNight, hs)
            "lounge_set" -> buildLoungeSet(b, lvl, ws, ds, ls)
            "patio_sofa_set" -> buildPatioSofaSet(b, lvl, ws, ds, ls)
            "garden_planter" -> buildGardenPlanter(b, season, ws, hs, ds)
            "tree_apple", "apple_tree" -> buildTree(b, "apple", season, treeStage, treeHasFruit, animTime, treeGrowth01)
            "tree_cherry" -> buildTree(b, "cherry", season, treeStage, treeHasFruit, animTime, treeGrowth01)
            "tree_lemon" -> buildTree(b, "lemon", season, treeStage, treeHasFruit, animTime, treeGrowth01)
            "tree_peach" -> buildTree(b, "peach", season, treeStage, treeHasFruit, animTime, treeGrowth01)
            "tree_orange" -> buildTree(b, "orange", season, treeStage, treeHasFruit, animTime, treeGrowth01)
            "cypress_tree" -> buildCypressTree(b, treeStage, animTime, treeGrowth01)
            "rug_living" -> buildAreaRugProp(b, 3.65f * ws, 2.40f * ds, Rgba.fromHex(0xB86D56), Rgba.fromHex(0xE8D4B8), Rgba.fromHex(0x88A38E), withFringe = true)
            "rug_bedroom" -> buildAreaRugProp(b, 2.95f * ws, 1.85f * ds, Rgba.fromHex(0x7F9882), CREAM, Rgba.fromHex(0x5F7862), withFringe = true)
            "rug_bathroom" -> buildAreaRugProp(b, 1.42f * ws, 0.78f * ds, Rgba.fromHex(0x88B2C2), Rgba.fromHex(0xB4D2DE), Rgba.fromHex(0x88B2C2), withFringe = false)
            "nightstand" -> buildNightstandProp(b, isNight, hs)
            "wall_art_botanical" -> buildWallArtProp(b, 0.92f * ws, 0.72f * hs, WOOD_DARK, Rgba.fromHex(0x88A992), isGoldFrame = false)
            "wall_art_landscape" -> buildWallArtProp(b, 1.08f * ws, 0.82f * hs, GOLD, Rgba.fromHex(0x6FA189), isGoldFrame = true)
            "bathroom_mirror" -> buildBathroomMirrorProp(b, ws, hs)
            "shower_head" -> buildShowerHeadProp(b, hs)
            "towel_shelf" -> buildTowelShelfProp(b, ws, hs)
            "retro_fridge" -> buildRetroFridgeProp(b, servedMeals.filter { it.target == "retro_fridge" }, ws, hs, ds)
            "upper_cabinet" -> buildUpperCabinetProp(b, ws, hs, ds)
            "range_hood" -> buildRangeHoodProp(b, ws, hs, ds)
            "bookshelf" -> buildBookshelfProp(b, ws, hs, ds)
            "kitchen_chair" -> buildKitchenChair(b, ws, ds, ls)
            "light_switch" -> buildLightSwitch(b, houseLightsOn)
            "curtain" -> buildCurtainProp(b, decor.customSpec, ws, hs)
            "dining_table" -> buildDiningTableProp(b, servedMeals.filter { it.target == "dining_table" }, ws, ds, ls)
            "kitchen_bar" -> buildKitchenBarProp(b, servedMeals.filter { it.target == "kitchen_bar" }, ws, hs, ds, cSpec.kitchenSpec)
            "straight_stairs" -> buildStraightStairs(b, ws, ds, Farm3DWorld.stairEndpoints(decor)?.storyHeight ?: Farm3DWorld.storyHeight(decor.floorLevel, Farm3DWorld.isPointOnHouseFloor2(wx, wz) || decor.zone == "house", wx, wz))
            "u_turn_stairs" -> buildUTurnStairs(b, ws, ds, Farm3DWorld.stairEndpoints(decor)?.storyHeight ?: Farm3DWorld.storyHeight(decor.floorLevel, Farm3DWorld.isPointOnHouseFloor2(wx, wz) || decor.zone == "house", wx, wz))
            "climb_ladder" -> buildClimbLadder(b, ws, Farm3DWorld.stairEndpoints(decor)?.storyHeight ?: Farm3DWorld.storyHeight(decor.floorLevel, Farm3DWorld.isPointOnHouseFloor2(wx, wz) || decor.zone == "house", wx, wz))
            "study_desk" -> buildStudyDesk(b, isNight, ws, ds, ls)
            "sleep_mat" -> buildSleepMat(b, ws, ds)
            // Pending-license prepared packs: generic procedural stand-in built from the real
            // prepared bounds (only used when the pack GLB fails to load).
            in PendingPackCatalog.gamePropIds ->
                buildPendingPackFallback(b, decor.accessoryId, ws, hs, ds)
            else -> buildTree(b, "oak", season, treeStage, false, animTime, treeGrowth01)
        }

        waterB?.pop()
        b.pop()
    }

    /** Simple category-shaped stand-in for a pending-license pack prop (box / cylinder / ellipsoid). */
    private fun buildPendingPackFallback(
        b: Farm3DMeshBuilder,
        id: String,
        ws: Float,
        hs: Float,
        ds: Float
    ) {
        val rec = PendingPackCatalog.gameRecordFor(id) ?: return
        val w = (rec.widthMeters * ws).coerceAtLeast(0.02f)
        val h = (rec.heightMeters * hs).coerceAtLeast(0.02f)
        val d = (rec.depthMeters * ds).coerceAtLeast(0.02f)
        when (rec.modelCategory) {
            "TREE" -> {
                val trunkR = (minOf(w, d) * 0.16f).coerceIn(0.05f, 0.30f)
                b.addCylinder(0f, 0f, 0f, trunkR, trunkR * 0.8f, h * 0.52f, WOOD_DARK, segments = 8)
                b.addEllipsoid(0f, h * 0.68f, 0f, w * 0.5f, h * 0.36f, d * 0.5f, LEAF, snowMask = 0.5f)
            }
            "FOLIAGE" -> {
                b.addEllipsoid(0f, h * 0.45f, 0f, w * 0.5f, h * 0.45f, d * 0.5f, LEAF)
            }
            "ROCK" -> {
                b.addEllipsoid(0f, h * 0.42f, 0f, w * 0.5f, h * 0.46f, d * 0.5f, STONE, gloss = 0.02f)
            }
            "FURNITURE" -> {
                b.addBox(0f, h * 0.5f, 0f, w, h, d, WOOD)
            }
            else -> {
                val mat = if (rec.pack == "cooking_assets") METAL else WOOD
                b.addBox(0f, h * 0.5f, 0f, w, h, d, mat, gloss = 0.08f)
            }
        }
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
        readyMealsCount: Int = 0,
        hideWellBucket: Boolean = false,
        potLidOpenProgress: Float = 0f
    ) {
        if (decor.accessoryId !in setOf(
                "fireplace", "sprinkler", "wishing_well", "tv_stand",
                "retro_fridge", "curtain", "kitchen_counter"
            )
        ) return
        val wx = Farm3DWorld.normToWorldX(decor.posX)
        val wz = Farm3DWorld.normToWorldZ(decor.posY)
        val fy = WallMount.decode(decor.wallMount)?.let { mount ->
            mountBounds(decor.accessoryId)?.let { wallBaseY(mount.wallId, decor.floorLevel, wx, wz) + mount.bottom - it.low * decor.scale.toFloat() }
        } ?: Farm3DWorld.decorFloorY(decor)
        val lvl = decor.level.toInt().coerceIn(1, 3)
        val s = decor.scale.toFloat().coerceIn(0.45f, 2.0f)

        b.push()
        b.translate(wx, fy, wz)
        b.rotateY(decor.rotationDeg.toFloat())
        b.scale(if (decor.flipX) -s else s, s, s)
        val cap = com.example.data.model.ModelCustomizationCatalog.capabilityForDecor(decor.accessoryId)
        val cSpec = com.example.data.model.ModelCustomSpec.decode(decor.customSpec).clampedTo(cap)
        val matOverrides = Farm3DMaterialOverrides.overridesForDecor(cap, cSpec)
        if (matOverrides.isNotEmpty()) b.setMaterialOverrides(matOverrides)
        when (decor.accessoryId) {
            "fireplace" -> if (fireplaceWoodLevel > 0) buildFireplaceFlames(b, animTime)
            "sprinkler" -> buildSprinklerHead(b, lvl, if (sprinklerOn) animTime else 0f)
            "wishing_well" -> buildAnimatedWellBucketAndCrank(b, animTime, wellAnimActive, hideWellBucket)
            "tv_stand" -> buildTvScreenDynamic(b, lvl, tvOn, animTime, cSpec.widthScale, cSpec.heightScale, cSpec.depthScale)
            "retro_fridge" -> buildRetroFridgeDoorDynamic(b, fridgeOpenProgress, cSpec.widthScale, cSpec.heightScale, cSpec.depthScale)
            "curtain" -> buildCurtainDrapesDynamic(b, curtainOpenProgress, decor.customSpec, cSpec.widthScale, cSpec.heightScale)
            "kitchen_counter" -> {
                buildStovePotLidDynamic(b, lvl, animTime, potLidOpenProgress, cSpec.widthScale, cSpec.heightScale, cSpec.depthScale, cSpec.kitchenSpec)
                if (readyMealsCount > 0) buildReadyMealBadge(b, lvl, animTime, cSpec.widthScale, cSpec.heightScale, cSpec.kitchenSpec)
            }
        }
        b.pop()
    }

    private fun buildStovePotLidDynamic(
        b: Farm3DMeshBuilder,
        lvl: Int,
        t: Float,
        lidOpen01: Float,
        ws: Float,
        hs: Float,
        ds: Float,
        kitchenSpec: com.example.data.model.KitchenCustomSpec
    ) {
        val w = (2.48f + (lvl - 1) * 0.24f) * ws
        val baseH = 0.88f * hs
        val topY = baseH + 0.09f
        val appliances = com.example.data.model.ModularKitchenRules.resolveCounterAppliances(kitchenSpec, lvl, ws)
        val stoveSlot = appliances.firstOrNull { it.kind == com.example.data.model.KitchenApplianceKind.STOVE } ?: return
        val stoveX = stoveSlot.offsetX.coerceIn(-w * 0.5f + 0.44f, w * 0.5f - 0.44f)
        val open = lidOpen01.coerceIn(0f, 1f)
        val liftY = open * 0.24f + (1f - open) * (0.01f * sin(t * 7f))
        val shiftX = -open * 0.24f
        val shiftZ = -open * 0.14f
        val tiltZ = open * 28f
        b.push()
        b.translate(stoveX - 0.18f + shiftX, topY + 0.256f + liftY, 0.10f + shiftZ)
        b.rotateZ(tiltZ)
        b.addCylinder(0f, 0f, 0f, 0.19f, 0.17f, 0.04f, GOLD, 14, gloss = 0.75f, matId = Farm3DMaterial.METAL)
        b.addEllipsoid(0f, 0.054f, 0f, 0.036f, 0.030f, 0.036f, GOLD, 4, 8, gloss = 0.80f, matId = Farm3DMaterial.METAL)
        b.pop()
    }

    private fun buildAnimatedWellBucketAndCrank(b: Farm3DMeshBuilder, t: Float, active: Boolean, hideBucket: Boolean = false) {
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
        if (hideBucket) return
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
        includeDynamicScreen: Boolean = false,
        ws: Float = 1f,
        hs: Float = 1f,
        ds: Float = 1f
    ) {
        val w = (1.62f + (lvl - 1) * 0.34f) * ws
        val d = 0.52f * ds
        val standH = 0.46f * hs
        val bodyC = if (lvl == 3) WOOD_DARK else WOOD
        b.setMaterial(Farm3DMaterial.WOOD)
        for (sx in listOf(-w * 0.44f, w * 0.44f)) {
            for (sz in listOf(-d * 0.38f, d * 0.38f)) {
                b.addCylinder(sx, 0f, sz, 0.045f, 0.055f, 0.13f, WOOD_DARK, 8)
            }
        }
        val cabTopY = 0.12f + standH
        b.addRoundedBoxFromBase(0f, 0.12f, 0f, w, standH, d, bodyC, bevel = 0.05f)
        b.addRoundedBoxFromBase(-w * 0.25f, 0.18f, d * 0.5f + 0.005f, w * 0.43f, (standH - 0.12f).coerceAtLeast(0.18f), 0.03f, bodyC.shade(0.93f), bevel = 0.015f)
        b.addRoundedBoxFromBase(w * 0.25f, 0.18f, d * 0.5f + 0.005f, w * 0.43f, (standH - 0.12f).coerceAtLeast(0.18f), 0.03f, bodyC.shade(0.93f), bevel = 0.015f)
        // Brushed brass cabinet handles (fixed size!)
        b.setMaterial(Farm3DMaterial.METAL)
        val handleY = 0.12f + standH * 0.5f
        b.addEllipsoid(-0.10f, handleY, d * 0.5f + 0.04f, 0.032f, 0.032f, 0.032f, GOLD, 5, 8, gloss = 0.78f)
        b.addEllipsoid(0.10f, handleY, d * 0.5f + 0.04f, 0.032f, 0.032f, 0.032f, GOLD, 5, 8, gloss = 0.78f)

        // Sleek soundbar & grille strip
        val barZ = (d * 0.34f).coerceAtLeast(0.12f)
        val barW = (w * 0.56f).coerceAtLeast(0.55f)
        b.setMaterial(Farm3DMaterial.PLASTIC)
        b.addRoundedBoxFromBase(0f, cabTopY, barZ, barW, 0.085f, 0.12f, Rgba.fromHex(0x2B3037), bevel = 0.025f, gloss = 0.40f)
        b.addBoxFromBase(0f, cabTopY + 0.025f, barZ + 0.062f, (w * 0.50f).coerceAtLeast(0.48f), 0.038f, 0.012f, Rgba.fromHex(0x47505A), snowMask = 0f, gloss = 0.50f, matId = Farm3DMaterial.METAL)
        // Flat metallic pedestal stand, neck & thin dark TV bezel
        val sw = (1.28f + (lvl - 1) * 0.34f) * ws
        val sh = (0.80f + (lvl - 1) * 0.16f) * hs
        b.setMaterial(Farm3DMaterial.METAL)
        b.addRoundedBoxFromBase(0f, cabTopY, -0.02f, 0.46f.coerceAtMost(w * 0.45f), 0.045f, 0.24f.coerceAtMost(d * 0.65f), METAL.shade(0.88f), bevel = 0.018f, gloss = 0.62f)
        b.addRoundedBoxFromBase(0f, cabTopY + 0.045f, -0.03f, 0.15f, 0.14f, 0.09f, METAL.shade(0.80f), bevel = 0.018f, gloss = 0.60f)
        b.addRoundedBoxFromBase(0f, cabTopY + 0.14f, -0.02f, sw, sh, 0.08f, Rgba.fromHex(0x1E2329), bevel = 0.025f, gloss = 0.48f, matId = Farm3DMaterial.PLASTIC)

        if (includeDynamicScreen) {
            buildTvScreenDynamic(b, lvl, tvOn, t, ws, hs, ds)
        }

        // Small glazed terracotta houseplant sitting neatly beside TV
        b.addCylinder(-w * 0.42f, cabTopY, 0.02f, 0.08f, 0.10f, 0.15f, TERRA, 12, gloss = 0.55f, matId = Farm3DMaterial.CERAMIC)
        b.addStylizedCluster(-w * 0.42f, cabTopY + 0.21f, 0.02f, 0.135f, 0.105f, 0.135f, LEAF, segments = 6, snowMask = 0f, matId = Farm3DMaterial.FOLIAGE)
        if (lvl >= 2) {
            val spkX = w * 0.5f + 0.14f
            b.setMaterial(Farm3DMaterial.METAL)
            b.addRoundedBoxFromBase(-spkX, 0f, 0.04f, 0.22f, 0.84f * hs, 0.24f, Rgba.fromHex(0x2D3239), bevel = 0.035f, gloss = 0.45f)
            b.addRoundedBoxFromBase(spkX, 0f, 0.04f, 0.22f, 0.84f * hs, 0.24f, Rgba.fromHex(0x2D3239), bevel = 0.035f, gloss = 0.45f)
            b.addCylinder(-spkX, 0.52f * hs, 0.16f, 0.068f, 0.068f, 0.02f, Rgba.fromHex(0x47505A), 10, gloss = 0.6f)
            b.addCylinder(spkX, 0.52f * hs, 0.16f, 0.068f, 0.068f, 0.02f, Rgba.fromHex(0x47505A), 10, gloss = 0.6f)
        }
    }

    private fun buildSofa(
        b: Farm3DMeshBuilder,
        lvl: Int,
        blanketProgress: Float,
        occupancy: Int,
        ws: Float = 1f,
        ds: Float = 1f,
        ls: Float = 1f
    ) {
        val layout = Farm3DWorld.cozySofaLayout(lvl, ws)
        val w = layout.totalWidth
        val innerW = layout.innerWidth
        val armW = layout.armWidth
        val d = 0.92f * ds
        val legH = 0.18f * ls
        val lift = legH - 0.18f
        val fabric = when (lvl) {
            2 -> Rgba.fromHex(0x6D947E)
            3 -> Rgba.fromHex(0xBA6B5E)
            else -> Rgba.fromHex(0xD9AB82)
        }
        // Corner legs & intermediate support legs for wide sofas
        for (sx in layout.supportLegXs) {
            for (sz in listOf(-d * 0.37f, d * 0.37f)) {
                b.addCylinder(sx, 0f, sz, 0.055f, 0.068f, legH, WOOD_DARK, 10, matId = Farm3DMaterial.WOOD)
            }
        }
        b.setMaterial(Farm3DMaterial.FABRIC)
        // Main lower deck & tall backrest
        b.addRoundedBoxFromBase(0f, 0.16f + lift, 0f, w, 0.30f, d, fabric.shade(0.94f), bevel = 0.08f)
        b.addRoundedBoxFromBase(0f, 0.42f + lift, -d * 0.37f, w, 0.66f, 0.24f, fabric.shade(0.90f), bevel = 0.09f)
        // Outer armrests & rolled arm pads kept flush at the two outer ends with fixed thickness
        val armCenterX = w * 0.5f - armW * 0.5f
        for (side in listOf(-1f, 1f)) {
            val ax = side * armCenterX
            b.addRoundedBoxFromBase(ax, 0.40f + lift, d * 0.04f, armW, 0.34f, d * 0.96f, fabric.shade(0.89f), bevel = 0.075f)
            b.addEllipsoid(ax, 0.74f + lift, d * 0.04f, armW * 0.58f, 0.075f, d * 0.48f, fabric.shade(0.96f), 5, 10)
        }
        // Modular seat cushions & backrest cushions repeated cleanly across innerWidth
        for ((idx, cx) in layout.cushionCentersX.withIndex()) {
            val tone = if (idx % 2 == 0) 1.08f else 1.05f
            b.addRoundedBoxFromBase(cx, 0.43f + lift, d * 0.11f, layout.cushionWidth, 0.16f, d * 0.74f, fabric.shade(tone), bevel = 0.065f)
            b.addEllipsoid(cx, 0.78f + lift, -d * 0.20f, layout.cushionWidth * 0.49f, 0.26f, 0.14f, fabric.shade(1.06f), 6, 12)
        }
        // Un-stretched decorative throw pillows spaced evenly along corners and seams
        val pillowPalette = listOf(CREAM, Rgba.fromHex(0xF5D07A), Rgba.fromHex(0x88A992))
        for ((idx, px) in layout.pillowCentersX.withIndex()) {
            val pColor = pillowPalette[idx % pillowPalette.size]
            b.addEllipsoid(px, 0.70f + lift, -d * 0.09f, 0.165f, 0.16f, 0.09f, pColor, 6, 10)
        }
        // Throw blanket synced with active modular seat cushion positions
        val p = blanketProgress.coerceIn(0f, 1f)
        val e = p * p * (3f - 2f * p)
        val seatN = layout.cushionCount
        val leftIdx = ((seatN - 1) / 3).coerceIn(0, (seatN - 1).coerceAtLeast(0))
        val rightIdx = (seatN - 1 - leftIdx).coerceIn(leftIdx, seatN - 1)
        val activeSeatAbsX = kotlin.math.abs(layout.cushionCentersX[rightIdx]).coerceAtLeast(0.32f)
        val spread = (layout.cushionStep * 0.42f).let { it * it }.coerceAtLeast(0.06f)
        val bx = -innerW * 0.42f * (1f - e)
        val bw = 0.28f + (innerW * 0.96f - 0.28f) * e
        val bz = (0.04f + 0.06f * e) * ds
        val bd = (0.48f + 0.42f * e) * ds
        val throwC = Rgba.fromHex(0xE89B8B)
        buildDrapedCloth(b, bx, bw, bz, bz + bd, throwC) { x, v ->
            val bulge = coverBodyLift(x, activeSeatAbsX, spread, occupancy)
            val hang = ((v - 0.53f) / 0.47f).coerceIn(0f, 1f)
            val folded = 0.74f + lift + 0.025f * sin(v * PI.toFloat() * 3f)
            val draped = 0.615f + lift + 0.245f * bulge - (0.25f + 0.17f * bulge) * hang * hang + 0.022f * sin(x * 21f + v * 5f)
            folded * (1f - e) + draped * e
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

    private fun buildCoffeeTable(
        b: Farm3DMeshBuilder,
        lvl: Int,
        coffeeTableItems: List<String> = emptyList(),
        ws: Float = 1f,
        ds: Float = 1f,
        ls: Float = 1f
    ) {
        val w = (1.24f + (lvl - 1) * 0.18f) * ws
        val d = (0.76f + (lvl - 1) * 0.08f) * ds
        val legH = 0.42f * ls
        val topY = legH - 0.02f
        val shelfY = (legH * 0.34f).coerceAtLeast(0.08f)
        b.setMaterial(Farm3DMaterial.WOOD)
        for (sx in listOf(-w * 0.42f, w * 0.42f)) {
            for (sz in listOf(-d * 0.36f, d * 0.36f)) {
                b.addCylinder(sx, 0f, sz, 0.042f, 0.055f, legH, WOOD_DARK, 10)
            }
        }
        b.addRoundedBoxFromBase(0f, shelfY, 0f, (w - 0.12f).coerceAtLeast(0.32f), 0.045f, (d - 0.12f).coerceAtLeast(0.24f), WOOD_DARK.shade(1.12f), bevel = 0.02f)
        b.addRoundedBoxFromBase(0f, topY, 0f, w, 0.09f, d, if (lvl == 3) WOOD_LIGHT else WOOD, bevel = 0.04f, gloss = 0.14f)
        b.setMaterial(Farm3DMaterial.PLAIN)
        b.addRoundedBoxFromBase(-0.18f, shelfY + 0.045f, 0f, 0.30f, 0.06f, 0.22f, Rgba.fromHex(0x63947A), bevel = 0.012f)
        b.addBoxFromBase(-0.18f, shelfY + 0.055f, 0.105f, 0.27f, 0.040f, 0.014f, CREAM, snowMask = 0f)
        b.addRoundedBoxFromBase(-0.15f, shelfY + 0.105f, 0.02f, 0.26f, 0.05f, 0.20f, Rgba.fromHex(0xD4705C), bevel = 0.012f)

        val itemY = topY + 0.09f
        val hasPopcorn = coffeeTableItems.any { it.contains("popcorn") }
        val hasTea = coffeeTableItems.any { it.contains("tea") }
        b.setMaterial(Farm3DMaterial.CERAMIC)
        if (hasTea) {
            b.addCylinder(-0.26f, itemY, 0.08f, 0.062f, 0.070f, 0.12f, PORCELAIN, 12, gloss = 0.72f)
            b.addCylinder(0.24f, itemY, -0.06f, 0.062f, 0.070f, 0.12f, TERRA, 12, gloss = 0.64f)
            b.addEllipsoid(0.02f, itemY + 0.07f, 0.02f, 0.115f, 0.092f, 0.115f, PORCELAIN.shade(0.96f), 6, 12, gloss = 0.76f)
            b.addCylinder(0.11f, itemY + 0.07f, 0.02f, 0.022f, 0.018f, 0.075f, PORCELAIN.shade(0.94f), 8, gloss = 0.68f)
            b.addEllipsoid(0.02f, itemY + 0.17f, 0.02f, 0.040f, 0.030f, 0.040f, GOLD, 4, 8, gloss = 0.82f, matId = Farm3DMaterial.METAL)
        }
        if (hasPopcorn) {
            b.addCylinder(-0.02f, itemY, -0.14f, 0.11f, 0.15f, 0.14f, Rgba.fromHex(0xC9473E), 12, gloss = 0.35f)
            b.setMaterial(Farm3DMaterial.PLAIN)
            listOf(0f to 0f, -0.06f to 0.04f, 0.06f to -0.03f, 0.04f to 0.05f, -0.05f to -0.04f).forEach { (px, pz) ->
                b.addEllipsoid(-0.02f + px, itemY + 0.15f + (if (px == 0f) 0.03f else 0f), -0.14f + pz, 0.055f, 0.05f, 0.055f, Rgba.fromHex(0xFBE8A6), 4, 7)
            }
        }
    }

    private fun buildDoubleBed(
        b: Farm3DMeshBuilder,
        lvl: Int,
        quiltProgress: Float = 0f,
        occupancy: Int = 0,
        ws: Float = 1f,
        ds: Float = 1f,
        ls: Float = 1f
    ) {
        val w = (2.08f + (lvl - 1) * 0.12f) * ws
        val d = 2.34f * ds
        val legH = 0.28f * ls
        val lift = legH - 0.28f
        val blanket = when (lvl) {
            2 -> Rgba.fromHex(0x82A68F)
            3 -> Rgba.fromHex(0xC97979)
            else -> Rgba.fromHex(0x8EADCC)
        }
        for (sx in listOf(-w * 0.45f, w * 0.45f)) {
            for (sz in listOf(-d * 0.45f, d * 0.45f)) {
                b.addCylinder(sx, 0f, sz, 0.065f, 0.075f, legH, WOOD_DARK, 10, matId = Farm3DMaterial.WOOD)
            }
        }
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addRoundedBoxFromBase(0f, 0.12f + lift, 0f, w, 0.24f, d, WOOD_DARK.shade(1.08f), bevel = 0.05f)
        b.addRoundedBoxFromBase(0f, 0.30f + lift, -d * 0.46f, w + 0.08f, 0.96f, 0.16f, if (lvl >= 2) WOOD_DARK else WOOD, bevel = 0.06f)
        b.setMaterial(Farm3DMaterial.FABRIC)
        b.addRoundedBoxFromBase(0f, 0.46f + lift, -d * 0.38f, w - 0.14f, 0.66f, 0.09f, blanket.shade(1.08f), bevel = 0.04f)
        b.addRoundedBoxFromBase(0f, 0.34f + lift, 0.04f * ds, w - 0.14f, 0.28f, d - 0.22f, CREAM, bevel = 0.07f)
        val p = quiltProgress.coerceIn(0f, 1f)
        val e = p * p * (3f - 2f * p)
        val front = (0.37f - 0.80f * e) * ds
        buildDrapedCloth(b, 0f, w - 0.02f, front, 1.15f * ds, blanket) { x, v ->
            val body = coverBodyLift(x, 0.46f * ws, 0.16f * ws * ws, occupancy)
            val liftCloth = 0.045f + 0.25f * body * (1f - 0.22f * v)
            val edge = (kotlin.math.abs(x) / (w / 2f)).coerceIn(0f, 1f)
            0.64f + lift + 0.085f * (1f - e) + e * liftCloth - 0.19f * edge * edge * edge * edge +
                0.014f * sin(x * 23f + v * 9f)
        }
        val pillowCount = (w / 0.96f).roundToInt().coerceIn(1, 8)
        val pillowStep = (w - 0.18f) / pillowCount
        for (i in 0 until pillowCount) {
            val px = (i + 0.5f - pillowCount * 0.5f) * pillowStep
            b.addEllipsoid(px, 0.68f + lift, -0.72f * ds, minOf(0.40f, pillowStep * 0.43f), 0.12f, 0.24f, PORCELAIN, 6, 12)
        }
        if (lvl == 3) {
            b.setMaterial(Farm3DMaterial.WOOD)
            for (sx in listOf(-w * 0.48f, w * 0.48f)) {
                for (sz in listOf(-d * 0.48f, d * 0.48f)) {
                    b.addCylinder(sx, 0f, sz, 0.055f, 0.055f, 2.28f + lift, WOOD_DARK, 10)
                    b.addRoundedBoxFromBase(sx, 0.45f + lift, sz, 0.18f, 1.75f, 0.18f, CREAM.shade(0.98f), bevel = 0.05f)
                }
            }
            b.addRoundedBoxFromBase(0f, 2.20f + lift, -d * 0.48f, w, 0.09f, 0.09f, WOOD_DARK, bevel = 0.03f)
            b.addRoundedBoxFromBase(0f, 2.20f + lift, d * 0.48f, w, 0.09f, 0.09f, WOOD_DARK, bevel = 0.03f)
            b.addRoundedBoxFromBase(-w * 0.48f, 2.20f + lift, 0f, 0.09f, 0.09f, d, WOOD_DARK, bevel = 0.03f)
            b.addRoundedBoxFromBase(w * 0.48f, 2.20f + lift, 0f, 0.09f, 0.09f, d, WOOD_DARK, bevel = 0.03f)
        }
    }

    private fun buildKitchenCounter(
        b: Farm3DMeshBuilder,
        lvl: Int,
        t: Float,
        waterB: Farm3DMeshBuilder,
        servedMeals: List<com.example.data.model.ServedMeal> = emptyList(),
        ws: Float = 1f,
        hs: Float = 1f,
        ds: Float = 1f,
        kitchenSpec: com.example.data.model.KitchenCustomSpec = com.example.data.model.KitchenCustomSpec.EMPTY,
        counterJoin: Farm3DKitchenGeometry.CounterJoinInfo? = null
    ) {
        val w = (2.48f + (lvl - 1) * 0.24f) * ws
        val baseH = 0.88f * hs
        val baseD = 0.80f * ds
        val cDepth = 0.86f * ds
        val leftTrim = (counterJoin?.leftTrimM ?: 0f).coerceIn(0f, w * 0.28f)
        val rightTrim = (counterJoin?.rightTrimM ?: 0f).coerceIn(0f, w * 0.28f)
        val leftCabEdge = -w * 0.5f + leftTrim
        val rightCabEdge = w * 0.5f - rightTrim
        val effCabW = (rightCabEdge - leftCabEdge).coerceAtLeast(0.60f)
        val cabCx = (leftCabEdge + rightCabEdge) * 0.5f
        val appliances = com.example.data.model.ModularKitchenRules.resolveCounterAppliances(kitchenSpec, lvl, ws)
        val sinkSlot = appliances.firstOrNull { it.kind == com.example.data.model.KitchenApplianceKind.SINK }
        val stoveSlot = appliances.firstOrNull { it.kind == com.example.data.model.KitchenApplianceKind.STOVE }
        val underSlots = appliances.filter {
            it.kind == com.example.data.model.KitchenApplianceKind.OVEN ||
                it.kind == com.example.data.model.KitchenApplianceKind.DISHWASHER ||
                it.kind == com.example.data.model.KitchenApplianceKind.WASHER
        }
        val doorCount = (w / 0.82f).roundToInt().coerceIn(2, 6)
        val doorStep = w / doorCount
        val doorW = (doorStep - 0.12f).coerceAtLeast(0.28f)
        val cab = if (lvl >= 2) Rgba.fromHex(0x7DA086) else WOOD_LIGHT
        b.setMaterial(if (lvl >= 2) Farm3DMaterial.PAINTED_WOOD else Farm3DMaterial.WOOD)
        b.addRoundedBoxFromBase(cabCx, 0f, 0f, effCabW, baseH, baseD, cab, bevel = 0.04f)
        if (counterJoin?.cornerCapLeft == true) {
            b.addBoxFromBase(-w * 0.5f - 0.03f, 0f, 0f, 0.08f, baseH, baseD, cab.shade(0.97f), snowMask = 0f)
        }
        if (counterJoin?.cornerCapRight == true) {
            b.addBoxFromBase(w * 0.5f + 0.03f, 0f, 0f, 0.08f, baseH, baseD, cab.shade(0.97f), snowMask = 0f)
        }
        // Render cabinet doors only where no under-counter appliance occupies the front bay
        for (i in 0 until doorCount) {
            val dx = -w * 0.5f + doorStep * (i + 0.5f)
            if (dx - doorW * 0.45f < leftCabEdge + 0.04f || dx + doorW * 0.45f > rightCabEdge - 0.04f) continue
            val blockedByAppliance = underSlots.any { kotlin.math.abs(it.offsetX - dx) < (it.kind.widthM + doorW) * 0.42f }
            if (blockedByAppliance) continue
            b.addRoundedBoxFromBase(dx, 0.12f, baseD * 0.5f + 0.005f, doorW, (baseH - 0.24f).coerceAtLeast(0.25f), 0.03f, cab.shade(0.93f), bevel = 0.015f)
            b.addRoundedBoxFromBase(dx, (baseH - 0.26f).coerceAtLeast(0.24f), baseD * 0.5f + 0.03f, 0.16f.coerceAtMost(doorW * 0.65f), 0.04f, 0.04f, GOLD, bevel = 0.015f, gloss = 0.72f, matId = Farm3DMaterial.METAL)
        }
        // Built-in under-counter appliances (Oven, Dishwasher, Washer)
        for (slot in underSlots) {
            val ax = slot.offsetX.coerceIn(-w * 0.5f + 0.34f, w * 0.5f - 0.34f)
            val aw = slot.kind.widthM.coerceAtMost(w * 0.45f)
            val frontZ = baseD * 0.5f + 0.012f
            val bodyH = (baseH - 0.12f).coerceAtLeast(0.36f)
            when (slot.kind) {
                com.example.data.model.KitchenApplianceKind.OVEN -> {
                    b.setMaterial(Farm3DMaterial.METAL)
                    b.addRoundedBoxFromBase(ax, 0.08f, frontZ, aw, bodyH, 0.04f, Rgba.fromHex(0x2F343A), bevel = 0.012f, gloss = 0.65f)
                    b.addBoxFromBase(ax, 0.20f, frontZ + 0.022f, aw * 0.76f, (bodyH - 0.30f).coerceAtLeast(0.18f), 0.018f, Rgba.fromHex(0x161B20), gloss = 0.85f)
                    b.addBoxFromBase(ax, bodyH - 0.06f, frontZ + 0.040f, aw * 0.72f, 0.03f, 0.03f, CHROME, gloss = 0.86f)
                    for (ki in -1..1) {
                        b.addCylinder(ax + ki * 0.14f, bodyH + 0.01f, frontZ + 0.028f, 0.026f, 0.026f, 0.028f, GOLD, 8, gloss = 0.75f)
                    }
                }
                com.example.data.model.KitchenApplianceKind.DISHWASHER -> {
                    b.setMaterial(Farm3DMaterial.METAL)
                    b.addRoundedBoxFromBase(ax, 0.08f, frontZ, aw, bodyH, 0.04f, Rgba.fromHex(0xC5CDD3), bevel = 0.012f, gloss = 0.72f)
                    b.addBoxFromBase(ax, bodyH - 0.08f, frontZ + 0.024f, aw * 0.90f, 0.10f, 0.02f, Rgba.fromHex(0x3D444C), gloss = 0.60f)
                    b.addBoxFromBase(ax, bodyH - 0.14f, frontZ + 0.034f, aw * 0.60f, 0.028f, 0.026f, CHROME, gloss = 0.86f)
                }
                com.example.data.model.KitchenApplianceKind.WASHER -> {
                    b.setMaterial(Farm3DMaterial.CERAMIC)
                    b.addRoundedBoxFromBase(ax, 0.08f, frontZ, aw, bodyH, 0.04f, PORCELAIN, bevel = 0.012f, gloss = 0.72f)
                    b.addCylinder(ax, 0.24f, frontZ + 0.025f, aw * 0.28f, aw * 0.28f, 0.035f, Rgba.fromHex(0x4E5861), 12, gloss = 0.75f, matId = Farm3DMaterial.METAL)
                    b.addCylinder(ax, 0.24f, frontZ + 0.038f, aw * 0.21f, aw * 0.21f, 0.022f, Rgba.fromHex(0x284759), 12, gloss = 0.88f, matId = Farm3DMaterial.METAL)
                    b.addBoxFromBase(ax, bodyH - 0.08f, frontZ + 0.024f, aw * 0.84f, 0.10f, 0.022f, Rgba.fromHex(0xDCE4E8), matId = Farm3DMaterial.METAL)
                    b.addCylinder(ax + aw * 0.22f, bodyH - 0.03f, frontZ + 0.040f, 0.030f, 0.030f, 0.025f, CHROME, 8, gloss = 0.85f, matId = Farm3DMaterial.METAL)
                }
                else -> {}
            }
        }
        val leftEdge = -w * 0.5f - (if (leftTrim > 0f) 0f else 0.05f) + leftTrim
        val rightEdge = w * 0.5f + (if (rightTrim > 0f) 0f else 0.05f) - rightTrim
        val sinkX = sinkSlot?.offsetX?.coerceIn(-w * 0.5f + 0.44f, w * 0.5f - 0.44f) ?: 0f
        val sinkW = 0.70f.coerceAtMost(w * 0.38f)
        val sinkD = 0.52f.coerceAtMost(cDepth - 0.22f)
        if (sinkSlot != null) {
            // Countertop split cleanly around the recessed sink basin!
            val leftSpan = ((sinkX - sinkW * 0.5f) - leftEdge).coerceAtLeast(0.08f)
            val leftCx = leftEdge + leftSpan * 0.5f
            b.addRoundedBoxFromBase(leftCx, baseH, 0f, leftSpan, 0.09f, cDepth, PORCELAIN, bevel = 0.03f, gloss = 0.65f, matId = Farm3DMaterial.CERAMIC)
            val rightSpan = (rightEdge - (sinkX + sinkW * 0.5f)).coerceAtLeast(0.08f)
            b.addRoundedBoxFromBase(sinkX + sinkW * 0.5f + rightSpan * 0.5f, baseH, 0f, rightSpan, 0.09f, cDepth, PORCELAIN, bevel = 0.03f, gloss = 0.65f, matId = Farm3DMaterial.CERAMIC)
            val railD = ((cDepth - sinkD) * 0.5f).coerceAtLeast(0.09f)
            b.addRoundedBoxFromBase(sinkX, baseH, -cDepth * 0.5f + railD * 0.5f, sinkW, 0.09f, railD, PORCELAIN, bevel = 0.02f, gloss = 0.65f, matId = Farm3DMaterial.CERAMIC)
            b.addRoundedBoxFromBase(sinkX, baseH, cDepth * 0.5f - railD * 0.5f, sinkW, 0.09f, railD, PORCELAIN, bevel = 0.02f, gloss = 0.65f, matId = Farm3DMaterial.CERAMIC)
            // True recessed hollow sink basin + chrome drain + deep translucent water
            b.addHollowRectBasin(
                cx = sinkX, bottomY = baseH - 0.10f, cz = 0f,
                outerX = sinkW, height = 0.19f, outerZ = sinkD,
                wallThickness = 0.045f, floorThickness = 0.04f,
                outerColor = Rgba.fromHex(0xDCE5EA), rimColor = Rgba.fromHex(0xE8EEF2),
                innerColor = Rgba.fromHex(0xA8B8C2), bevel = 0.015f, gloss = 0.74f, matId = Farm3DMaterial.CERAMIC
            )
            b.addCylinder(sinkX, baseH - 0.058f, 0f, 0.045f, 0.045f, 0.008f, CHROME, 10, gloss = 0.86f, matId = Farm3DMaterial.METAL)
            waterB.addWaterRect(
                cx = sinkX, y = baseH + 0.025f, cz = 0f,
                sx = sinkW - 0.10f, sz = sinkD - 0.10f,
                centerColor = Rgba(0.28f, 0.66f, 0.80f, 0.70f),
                edgeColor = Rgba(0.48f, 0.82f, 0.92f, 0.50f)
            )
        } else {
            val topSpan = (rightEdge - leftEdge).coerceAtLeast(0.60f)
            val topCx = (leftEdge + rightEdge) * 0.5f
            b.addRoundedBoxFromBase(topCx, baseH, 0f, topSpan, 0.09f, cDepth, PORCELAIN, bevel = 0.03f, gloss = 0.65f, matId = Farm3DMaterial.CERAMIC)
        }

        val topY = baseH + 0.09f
        val stoveX = stoveSlot?.offsetX?.coerceIn(-w * 0.5f + 0.44f, w * 0.5f - 0.44f) ?: Farm3DWorld.kitchenCounterStoveOffsetX(lvl, ws)
        if (stoveSlot != null) {
            // Sleek black glass cooktop + 4 burner rings with raised cast-iron grates
            b.setMaterial(Farm3DMaterial.METAL)
            b.addRoundedBoxFromBase(stoveX, topY, 0f, 0.84f.coerceAtMost(w * 0.48f), 0.036f, 0.64f.coerceAtMost(cDepth - 0.14f), Rgba.fromHex(0x23272C), bevel = 0.012f, gloss = 0.78f)
            listOf(-0.18f to 0.10f, 0.20f to 0.10f, -0.18f to -0.14f, 0.20f to -0.14f).forEach { (ox, bz) ->
                val bx = stoveX + ox
                b.addCylinder(bx, topY + 0.036f, bz, 0.115f, 0.115f, 0.008f, Rgba.fromHex(0x454B52), 12, gloss = 0.5f)
                b.addBoxFromBase(bx, topY + 0.042f, bz, 0.24f, 0.014f, 0.022f, Rgba.fromHex(0x202428), snowMask = 0f, gloss = 0.4f)
                b.addBoxFromBase(bx, topY + 0.042f, bz, 0.022f, 0.014f, 0.24f, Rgba.fromHex(0x202428), snowMask = 0f, gloss = 0.4f)
            }
            // Glazed ceramic pot (lid rendered dynamically so it lifts during stirring!) & steel skillet with wooden handle
            b.addCylinder(stoveX - 0.18f, topY + 0.056f, 0.10f, 0.18f, 0.16f, 0.20f, TERRA, 14, gloss = 0.62f, matId = Farm3DMaterial.CERAMIC)
            b.addCylinder(stoveX + 0.20f, topY + 0.056f, -0.14f, 0.14f, 0.16f, 0.05f, METAL, 12, gloss = 0.68f, matId = Farm3DMaterial.METAL)
            b.addRoundedBoxFromBase(stoveX + 0.38f, topY + 0.076f, -0.14f, 0.22f, 0.03f, 0.05f, WOOD_DARK, bevel = 0.01f, matId = Farm3DMaterial.WOOD)
        }
        // Subtle ceramic backsplash tile strip along rear edge of counter (respecting L/U join trims)
        val backStart = -w * 0.5f - (if (leftTrim > 0f) 0f else 0.04f) + leftTrim
        val backEnd = w * 0.5f + (if (rightTrim > 0f) 0f else 0.04f) - rightTrim
        b.addRoundedBoxFromBase((backStart + backEnd) * 0.5f, topY, -baseD * 0.5f + 0.005f, (backEnd - backStart).coerceAtLeast(0.60f), 0.36f, 0.055f, Rgba.fromHex(0xEFF3F2), bevel = 0.01f, gloss = 0.58f, snowMask = 0f, matId = Farm3DMaterial.TILE)
        // Wooden cutting board + fresh chopped greens, tomato & resting chef knife
        val prepX = if (sinkSlot != null && stoveSlot != null) ((stoveX + sinkX) * 0.5f + 0.04f) else 0f
        b.addRoundedBoxFromBase(prepX, topY, 0.06f, 0.44f.coerceAtMost(w * 0.28f).coerceAtLeast(0.26f), 0.035f, 0.36f, WOOD, bevel = 0.012f, matId = Farm3DMaterial.WOOD)
        b.addEllipsoid(prepX - 0.07f, topY + 0.07f, 0.04f, 0.09f, 0.055f, 0.09f, LEAF, 5, 10, matId = Farm3DMaterial.FOLIAGE)
        b.addEllipsoid(prepX + 0.07f, topY + 0.065f, 0.09f, 0.055f, 0.046f, 0.055f, Rgba.fromHex(0xE04C42), 5, 8, gloss = 0.45f, matId = Farm3DMaterial.PLAIN)
        b.addRoundedBoxFromBase(prepX, topY + 0.042f, -0.04f, 0.20f, 0.014f, 0.042f, CHROME, bevel = 0.004f, gloss = 0.86f, matId = Farm3DMaterial.METAL)
        b.addRoundedBoxFromBase(prepX - 0.15f, topY + 0.044f, -0.04f, 0.11f, 0.022f, 0.030f, WOOD_DARK, bevel = 0.006f, matId = Farm3DMaterial.WOOD)
        // Mini glass spice jars nestled beside the backsplash
        val backZ = -baseD * 0.5f + 0.11f
        listOf(-0.12f to Rgba.fromHex(0xC9473E), 0f to Rgba.fromHex(0xE2AE46), 0.12f to Rgba.fromHex(0x5E8B4A)).forEach { (ox, col) ->
            b.addCylinder(prepX + ox, topY, backZ, 0.034f, 0.034f, 0.11f, col, 8, gloss = 0.65f, matId = Farm3DMaterial.CERAMIC)
            b.addCylinder(prepX + ox, topY + 0.11f, backZ, 0.032f, 0.032f, 0.022f, WOOD_LIGHT, 8, matId = Farm3DMaterial.WOOD)
        }
        if (sinkSlot != null) {
            // Chrome goose-neck faucet behind recessed sink
            val faucetZ = -sinkD * 0.5f - 0.06f
            b.addCylinder(sinkX, topY, faucetZ, 0.032f, 0.032f, 0.34f, CHROME, 10, gloss = 0.85f, matId = Farm3DMaterial.METAL)
            b.addRoundedBoxFromBase(sinkX, topY + 0.32f, faucetZ + 0.12f, 0.055f, 0.05f, 0.26f, CHROME, bevel = 0.02f, gloss = 0.85f, matId = Farm3DMaterial.METAL)
        }
        if (lvl >= 2) {
            val shelfY = topY + 0.75f
            b.addRoundedBoxFromBase(0f, shelfY, -baseD * 0.5f + 0.12f, w * 0.82f, 0.08f, 0.28f, WOOD_DARK, bevel = 0.025f, matId = Farm3DMaterial.WOOD)
            b.addCylinder(-0.38f, shelfY + 0.08f, -baseD * 0.5f + 0.12f, 0.07f, 0.07f, 0.18f, TERRA, 10, gloss = 0.62f, matId = Farm3DMaterial.CERAMIC)
            b.addCylinder(0.0f, shelfY + 0.08f, -baseD * 0.5f + 0.12f, 0.07f, 0.07f, 0.16f, GOLD, 10, gloss = 0.72f, matId = Farm3DMaterial.METAL)
            b.addCylinder(0.38f, shelfY + 0.08f, -baseD * 0.5f + 0.12f, 0.07f, 0.07f, 0.18f, PORCELAIN, 10, gloss = 0.75f, matId = Farm3DMaterial.CERAMIC)
        }
        // Plated meals served onto the amerikan mutfak tezgahı (positioned clear of sink & stove)
        val shownMeals = servedMeals.take(2)
        shownMeals.forEachIndexed { idx, _ ->
            val mx = if (idx == 0) {
                prepX.coerceIn(-w * 0.5f + 0.22f, w * 0.5f - 0.22f)
            } else {
                (if (sinkSlot != null) sinkX + sinkW * 0.5f + 0.20f else w * 0.28f).coerceAtMost(rightEdge - 0.18f)
            }
            val mz = if (idx == 0) 0.20f else 0.14f
            buildServedDish(b, mx, topY, mz)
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
    private fun buildBathtub(
        b: Farm3DMeshBuilder,
        lvl: Int,
        occupied: Boolean,
        t: Float,
        waterB: Farm3DMeshBuilder,
        ws: Float = 1f,
        ds: Float = 1f,
        ls: Float = 1f
    ) {
        val w = (1.94f + (lvl - 1) * 0.14f) * ws
        val d = 0.98f * ds
        val legH = 0.12f * ls
        val lift = legH - 0.12f
        val accent = if (lvl >= 2) GOLD else CHROME
        // Sculpted ball-toe brass/chrome clawfoot legs + paneled outer apron trim
        b.setMaterial(Farm3DMaterial.METAL)
        for (sx in listOf(-w * 0.38f, w * 0.38f)) {
            for (sz in listOf(-d * 0.35f, d * 0.35f)) {
                b.addEllipsoid(sx, 0.045f, sz, 0.082f, 0.055f, 0.082f, accent, 5, 10, gloss = 0.86f)
                b.addCylinder(sx, 0.05f, sz, 0.068f, 0.054f, (legH).coerceAtLeast(0.05f), accent, 10, gloss = 0.84f)
            }
        }
        // Hollow porcelain tub shell (inner basin open all the way down to y = 0.21f + lift!)
        b.addHollowRectBasin(
            cx = 0f, bottomY = legH, cz = 0f,
            outerX = w, height = 0.54f, outerZ = d,
            wallThickness = 0.12f, floorThickness = 0.09f,
            outerColor = PORCELAIN, rimColor = PORCELAIN.shade(1.02f),
            innerColor = Rgba.fromHex(0xE0EDF2), bevel = 0.045f, gloss = 0.76f, matId = Farm3DMaterial.CERAMIC
        )
        // Subtle wainscot outer side molding strips for realistic cast-iron tub silhouette
        b.setMaterial(Farm3DMaterial.CERAMIC)
        b.addRoundedBoxFromBase(0f, 0.22f + lift, d * 0.5f + 0.005f, w - 0.16f, 0.06f, 0.03f, PORCELAIN.shade(0.92f), bevel = 0.01f, gloss = 0.76f)
        b.addRoundedBoxFromBase(0f, 0.22f + lift, -d * 0.5f - 0.005f, w - 0.16f, 0.06f, 0.03f, PORCELAIN.shade(0.92f), bevel = 0.01f, gloss = 0.76f)
        // Wide smooth rolled top rim collar framing the hollow interior (4 rim edges, open center!)
        val rimY = 0.63f + lift
        val rimW = 0.15f
        b.addRoundedBoxFromBase(0f, rimY, d * 0.45f, w + 0.08f, 0.065f, rimW, PORCELAIN.shade(1.03f), bevel = 0.03f, gloss = 0.80f)
        b.addRoundedBoxFromBase(0f, rimY, -d * 0.45f, w + 0.08f, 0.065f, rimW, PORCELAIN.shade(1.03f), bevel = 0.03f, gloss = 0.80f)
        b.addRoundedBoxFromBase(-w * 0.5f + 0.04f, rimY, 0f, rimW, 0.065f, d - 0.10f, PORCELAIN.shade(1.03f), bevel = 0.03f, gloss = 0.80f)
        b.addRoundedBoxFromBase(w * 0.5f - 0.04f, rimY, 0f, rimW, 0.065f, d - 0.10f, PORCELAIN.shade(1.03f), bevel = 0.03f, gloss = 0.80f)

        // Small wooden bath caddy resting neatly near faucet end (+X), clear of bather's torso
        val caddyX = w * 0.24f
        b.addRoundedBoxFromBase(caddyX, rimY + 0.055f, 0f, 0.24f, 0.032f, d + 0.04f, WOOD_LIGHT, bevel = 0.01f, snowMask = 0f, matId = Farm3DMaterial.WOOD)
        b.addRoundedBoxFromBase(caddyX, rimY + 0.088f, -d * 0.22f, 0.17f, 0.055f, 0.22f, Rgba.fromHex(0xB8DCE6), bevel = 0.018f, matId = Farm3DMaterial.FABRIC)
        b.addCylinder(caddyX, rimY + 0.088f, d * 0.18f, 0.042f, 0.038f, 0.11f, Rgba.fromHex(0xF5B8B4), 8, gloss = 0.65f, matId = Farm3DMaterial.CERAMIC)

        // Ergonomic sloped porcelain backrest on -X end + chrome drain plug inside tub floor
        b.push()
        b.translate(-w * 0.34f, 0.40f + lift, 0f)
        b.rotateZ(-20f)
        b.addRoundedBox(0f, 0f, 0f, 0.10f, 0.40f, (d - 0.28f).coerceAtLeast(0.42f), PORCELAIN.shade(0.95f), bevel = 0.03f, gloss = 0.75f, matId = Farm3DMaterial.CERAMIC)
        b.pop()
        b.addCylinder(w * 0.25f, 0.214f + lift, 0f, 0.055f, 0.055f, 0.01f, accent, 12, gloss = 0.88f, matId = Farm3DMaterial.METAL)

        // Recessed translucent clear turquoise water sitting deep inside the tub so seated legs show clearly underneath!
        val waterSurfY = 0.47f + lift
        waterB.addWaterRect(
            cx = 0f, y = waterSurfY, cz = 0f,
            sx = (w - 0.26f).coerceAtLeast(0.50f), sz = (d - 0.26f).coerceAtLeast(0.40f),
            centerColor = Rgba(0.24f, 0.68f, 0.84f, 0.44f),
            edgeColor = Rgba(0.50f, 0.85f, 0.95f, 0.30f)
        )

        // Curved standing faucet & cross handles
        b.setMaterial(Farm3DMaterial.METAL)
        b.addCylinder(w * 0.44f, 0.66f + lift, 0f, 0.042f, 0.042f, 0.44f, accent, 10, gloss = 0.88f)
        b.addRoundedBoxFromBase(w * 0.34f, 1.06f + lift, 0f, 0.24f, 0.055f, 0.065f, accent, bevel = 0.02f, gloss = 0.88f)
        b.addCylinder(w * 0.44f, 0.74f + lift, -0.11f, 0.025f, 0.025f, 0.06f, accent, 8, gloss = 0.86f)
        b.addCylinder(w * 0.44f, 0.74f + lift, 0.11f, 0.025f, 0.025f, 0.06f, accent, 8, gloss = 0.86f)

        // Bobbing yellow rubber duck & light perimeter foam bubbles (clear center window so legs are visible!)
        b.setMaterial(Farm3DMaterial.PLAIN)
        val duckY = waterSurfY + 0.03f + 0.012f * sin(t * 2.2f)
        val duckX = if (occupied) w * 0.26f else -w * 0.12f
        val duckZ = (d * 0.20f).coerceAtMost(d * 0.5f - 0.18f)
        b.addEllipsoid(duckX, duckY, duckZ, 0.09f, 0.065f, 0.105f, Rgba.fromHex(0xFFDC45), 6, 12, gloss = 0.65f)
        b.addEllipsoid(duckX, duckY + 0.075f, duckZ + 0.045f, 0.062f, 0.058f, 0.062f, Rgba.fromHex(0xFFDC45), 5, 10, gloss = 0.65f)
        b.addCone(duckX, duckY + 0.068f, duckZ + 0.105f, 0.023f, 0.050f, Rgba.fromHex(0xF58A34), 8)

        val foamCount = if (occupied) 12 else 6
        val foamWhite = Rgba(0.99f, 0.995f, 1f)
        val foamPearl = Rgba(0.91f, 0.97f, 1f)
        val zLim = (d * 0.5f - 0.18f).coerceAtLeast(0.12f)
        for (i in 0 until foamCount) {
            val frac = i / foamCount.toFloat()
            val fx = -w * 0.34f + frac * (w * 0.68f)
            val edgeSide = if (i % 2 == 0) zLim * 0.85f else -zLim * 0.85f
            val fz = edgeSide + 0.035f * sin(i * 2.1f)
            val bob = 0.010f * sin(t * 2.4f + i * 0.8f)
            val r = if (occupied) 0.088f + (i % 3) * 0.016f else 0.078f
            b.addEllipsoid(fx, waterSurfY + 0.025f + bob, fz.coerceIn(-zLim, zLim), r, r * 0.44f, r, if (i % 2 == 0) foamWhite else foamPearl, 5, 10, gloss = 0.70f)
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

    private fun buildLantern(b: Farm3DMeshBuilder, lvl: Int, isNight: Boolean, hs: Float = 1f) {
        val topH = (0.98f + (lvl - 1) * 0.15f) * hs
        b.setMaterial(Farm3DMaterial.STONE)
        b.addCylinder(0f, 0f, 0f, 0.28f, 0.21f, 0.16f, STONE, 8, snowMask = 0.5f)
        b.addCylinder(0f, 0.16f, 0f, 0.19f, 0.14f, 0.16f, STONE_LIGHT, 8, snowMask = 0.4f)
        b.addCylinder(0f, 0.32f, 0f, 0.085f, 0.085f, (topH - 0.32f).coerceAtLeast(0.18f), STONE_LIGHT, 8)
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

    private fun buildBench(b: Farm3DMeshBuilder, lvl: Int, ws: Float = 1f, ds: Float = 1f, ls: Float = 1f) {
        val w = (1.72f + (lvl - 1) * 0.20f) * ws
        val d = 0.50f * ds
        val seatY = 0.46f * ls
        val lift = seatY - 0.46f
        val zHalf = d * 0.44f
        val supports = Farm3DWorld.benchSupportPositionsX(w)
        // Outer cast-iron end frames & armrests anchored at ends + repeated intermediate supports when widened
        for ((idx, sx) in supports.withIndex()) {
            val isEnd = idx == 0 || idx == supports.lastIndex
            b.addRoundedBoxFromBase(sx, 0f, -zHalf, 0.09f, (0.96f + lift).coerceAtLeast(0.65f), 0.09f, METAL, bevel = 0.02f, gloss = 0.45f, matId = Farm3DMaterial.METAL)
            b.addRoundedBoxFromBase(sx, 0f, zHalf, 0.09f, (0.64f + lift).coerceAtLeast(0.45f), 0.09f, METAL, bevel = 0.02f, gloss = 0.45f, matId = Farm3DMaterial.METAL)
            b.addRoundedBoxFromBase(sx, (seatY - 0.06f).coerceAtLeast(0.18f), 0f, 0.08f, 0.07f, d, METAL, bevel = 0.02f, gloss = 0.45f, matId = Farm3DMaterial.METAL)
            if (isEnd) {
                b.addRoundedBoxFromBase(sx, seatY + 0.20f, 0.02f, 0.13f, 0.055f, d + 0.02f, WOOD_DARK, bevel = 0.02f, snowMask = 0.5f, matId = Farm3DMaterial.WOOD)
            }
        }
        // Spaced slatted wooden seat & modular backrest pickets
        b.setMaterial(Farm3DMaterial.WOOD)
        val slatCount = (d / 0.165f).roundToInt().coerceIn(2, 6)
        val slatStep = d / slatCount
        val slatD = (slatStep - 0.018f).coerceAtLeast(0.08f)
        for (i in 0 until slatCount) {
            val sz = -d * 0.5f + slatStep * (i + 0.5f)
            val tint = if (i % 3 == 1) WOOD.shade(1.06f) else if (i % 3 == 2) WOOD.shade(0.95f) else WOOD
            b.addRoundedBoxFromBase(0f, seatY, sz, w, 0.07f, slatD, tint, bevel = 0.02f, snowMask = 0.9f)
        }
        b.addRoundedBoxFromBase(0f, seatY + 0.18f, -zHalf, w, 0.13f, 0.07f, WOOD.shade(0.92f), bevel = 0.02f, snowMask = 0.3f)
        b.addRoundedBoxFromBase(0f, seatY + 0.36f, -zHalf, w, 0.13f, 0.07f, WOOD.shade(1.04f), bevel = 0.02f, snowMask = 0.4f)
        for (px in Farm3DWorld.benchPicketPositionsX(w)) {
            b.addRoundedBoxFromBase(px, seatY + 0.12f, -zHalf + 0.025f, 0.06f, 0.36f, 0.04f, WOOD_DARK.shade(1.12f), bevel = 0.015f, snowMask = 0.2f)
        }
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

    /**
     * Emits only the floor selection ring & move-direction arrows in [b] for props rendered
     * externally (such as G3 `.glb` models) so selection feedback matches procedural props.
     */
    fun buildSelectionRingOnly(
        b: Farm3DMeshBuilder,
        decor: GardenDecor,
        isMoveMode: Boolean,
        houseOffsetX: Float = Farm3DWorld.activeHouseOffsetX,
        houseOffsetZ: Float = Farm3DWorld.activeHouseOffsetZ
    ) {
        if (isWallMountedDecor(decor.accessoryId)) return
        val wx = Farm3DWorld.normToWorldX(decor.posX)
        val wz = Farm3DWorld.normToWorldZ(decor.posY)
        val fy = Farm3DWorld.decorFloorY(decor, houseOffsetX, houseOffsetZ)
        val s = decor.scale.toFloat().coerceIn(0.45f, 2.0f)
        b.push()
        b.translate(wx, fy, wz)
        b.rotateY(decor.rotationDeg.toFloat())
        b.scale(if (decor.flipX) -s else s, s, s)
        b.setMaterial(Farm3DMaterial.PLAIN)
        appendSelectionRingLocal(b, decor, s, isMoveMode)
        b.pop()
    }

    private fun appendSelectionRingLocal(
        b: Farm3DMeshBuilder,
        decor: GardenDecor,
        s: Float,
        isMoveMode: Boolean
    ) {
        val dims = com.example.data.model.ModelCustomizationCatalog.resolvedDecorDimensions(decor)
        val ringR = (maxOf(dims.width, dims.depth) * 0.56f / s).coerceAtLeast(0.75f)
        val ringC = if (isMoveMode) Rgba.fromHex(0x32D178) else Rgba.fromHex(0x60C280)
        b.addCylinder(0f, 0.02f, 0f, ringR, (ringR - 0.06f).coerceAtLeast(0.65f), 0.055f, ringC, segments = 16, gloss = 0.3f)
        if (isMoveMode) {
            val arrowC = Rgba.fromHex(0xEFFBF3)
            val off = ringR + 0.16f
            listOf(0f to off, 0f to -off, off to 0f, -off to 0f).forEach { (ax, az) ->
                b.addBoxFromBase(ax, 0.03f, az, 0.17f, 0.06f, 0.17f, arrowC)
            }
        }
    }

    private fun buildCeramicPot(b: Farm3DMeshBuilder, ws: Float = 1f, hs: Float = 1f) {
        val rBot = 0.22f * ws
        val rTop = 0.30f * ws
        val wall = 0.06f
        val bodyH = 0.42f * hs
        b.setMaterial(Farm3DMaterial.CERAMIC)
        b.addHollowCylinder(0f, 0f, 0f, outerRBot = rBot, outerRTop = rTop, innerR = (rTop - wall).coerceAtLeast(0.10f), height = bodyH, color = TERRA, segments = 14, gloss = 0.52f)
        b.addHollowCylinder(0f, (bodyH - 0.04f).coerceAtLeast(0.08f), 0f, outerRBot = rTop + 0.03f, outerRTop = rTop + 0.03f, innerR = (rTop - 0.05f).coerceAtLeast(0.10f), height = 0.075f, color = TERRA.shade(1.08f), segments = 14, gloss = 0.58f)
        b.addCylinder(0f, (bodyH - 0.06f).coerceAtLeast(0.06f), 0f, (rTop - 0.055f).coerceAtLeast(0.09f), (rTop - 0.055f).coerceAtLeast(0.09f), 0.04f, Rgba.fromHex(0x523622), 12, matId = Farm3DMaterial.SOIL)
        b.addStylizedCluster(0f, bodyH + 0.14f, 0f, rTop, 0.22f * hs.coerceIn(0.8f, 1.35f), rTop, LEAF, segments = 7, snowMask = 0.4f, matId = Farm3DMaterial.FOLIAGE)
        b.addStylizedCluster(rTop * 0.33f, bodyH + 0.30f, rTop * 0.23f, 0.10f, 0.07f, 0.10f, Rgba.fromHex(0xF0787E), segments = 6, snowMask = 0f, matId = Farm3DMaterial.PLAIN)
        b.addStylizedCluster(-rTop * 0.36f, bodyH + 0.26f, -rTop * 0.20f, 0.085f, 0.06f, 0.085f, Rgba.fromHex(0xFFD85E), segments = 6, snowMask = 0f, matId = Farm3DMaterial.PLAIN)
    }

    /** Procedural fallback for G3 `anadolu_amphora` if the `.glb` asset is missing/unloaded. */
    private fun buildAnadoluAmphora(b: Farm3DMeshBuilder, ws: Float = 1f, hs: Float = 1f) {
        val band = Rgba.fromHex(0x6D8C72)
        b.setMaterial(Farm3DMaterial.CERAMIC)
        b.addCylinder(0f, 0f, 0f, 0.14f * ws, 0.11f * ws, 0.07f * hs, TERRA.shade(0.88f), 12, gloss = 0.45f)
        b.addCylinder(0f, 0.07f * hs, 0f, 0.11f * ws, 0.24f * ws, 0.28f * hs, TERRA, 14, gloss = 0.50f)
        b.addCylinder(0f, 0.35f * hs, 0f, 0.24f * ws, 0.23f * ws, 0.14f * hs, band, 14, gloss = 0.54f)
        b.addCylinder(0f, 0.49f * hs, 0f, 0.23f * ws, 0.10f * ws, 0.15f * hs, TERRA, 14, gloss = 0.52f)
        b.addCylinder(0f, 0.64f * hs, 0f, 0.10f * ws, 0.11f * ws, 0.14f * hs, TERRA.shade(1.06f), 12, gloss = 0.54f)
        b.addHollowCylinder(0f, 0.77f * hs, 0f, 0.135f * ws, 0.145f * ws, 0.085f * ws, 0.07f * hs, CREAM, 12, gloss = 0.60f)
        for (sign in listOf(-1f, 1f)) {
            b.addRoundedBoxFromBase(sign * 0.20f * ws, 0.44f * hs, 0f, 0.045f * ws, 0.26f * hs, 0.045f, TERRA.shade(0.92f), bevel = 0.01f, gloss = 0.46f)
            b.addRoundedBoxFromBase(sign * 0.15f * ws, 0.67f * hs, 0f, 0.12f * ws, 0.045f * hs, 0.045f, TERRA.shade(0.92f), bevel = 0.01f, gloss = 0.46f)
        }
    }

    private fun buildDecorFence(b: Farm3DMeshBuilder, ws: Float = 1f, hs: Float = 1f) {
        val totalW = 1.48f * ws
        val postX = (totalW * 0.46f).coerceAtLeast(0.32f)
        val postH = 0.88f * hs
        // Stone post footings (fixed thickness!)
        b.setMaterial(Farm3DMaterial.STONE)
        b.addRoundedBoxFromBase(-postX, 0f, 0f, 0.20f, 0.14f, 0.20f, STONE, bevel = 0.025f, snowMask = 0.4f)
        b.addRoundedBoxFromBase(postX, 0f, 0f, 0.20f, 0.14f, 0.20f, STONE, bevel = 0.025f, snowMask = 0.4f)
        // Posts with beveled pyramid finials, horizontal rails & repeated pointed pickets
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addRoundedBoxFromBase(-postX, 0.12f, 0f, 0.14f, postH, 0.14f, WOOD_DARK, bevel = 0.025f, snowMask = 0.6f)
        b.addRoundedBoxFromBase(postX, 0.12f, 0f, 0.14f, postH, 0.14f, WOOD_DARK, bevel = 0.025f, snowMask = 0.6f)
        b.addCone(-postX, 0.12f + postH, 0f, 0.115f, 0.11f, WOOD_DARK.shade(1.08f), 4, snowMask = 0.9f)
        b.addCone(postX, 0.12f + postH, 0f, 0.115f, 0.11f, WOOD_DARK.shade(1.08f), 4, snowMask = 0.9f)
        b.addRoundedBoxFromBase(0f, 0.12f + postH * 0.22f, 0f, totalW, 0.085f, 0.075f, WOOD, bevel = 0.02f, snowMask = 0.4f)
        b.addRoundedBoxFromBase(0f, 0.12f + postH * 0.70f, 0f, totalW, 0.085f, 0.075f, WOOD, bevel = 0.02f, snowMask = 0.8f)
        val innerSpan = (postX * 2f - 0.28f).coerceAtLeast(0.24f)
        val picketCount = (innerSpan / 0.26f).roundToInt().coerceIn(2, 14)
        val pStep = innerSpan / picketCount
        val picketH = (postH * 0.80f).coerceAtLeast(0.30f)
        for (i in 0 until picketCount) {
            val px = -innerSpan * 0.5f + pStep * (i + 0.5f)
            b.addRoundedBoxFromBase(px, 0.16f, 0.045f, 0.11f, picketH, 0.036f, WOOD_LIGHT, bevel = 0.012f, snowMask = 0.4f)
            b.addCone(px, 0.16f + picketH, 0.045f, 0.068f, 0.095f, WOOD_LIGHT.shade(1.04f), 4, snowMask = 0.85f)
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

    // --- G4 nature pack procedural fallbacks (shown only if the GLB asset cannot be loaded) ---

    private fun buildDeadTreeFallback(b: Farm3DMeshBuilder) {
        val bark = Rgba.fromHex(0x7C6654)
        val barkDark = Rgba.fromHex(0x5E4B3C)
        b.setMaterial(Farm3DMaterial.WOOD)
        for (i in 0 until 3) {
            b.push()
            b.rotateY(i * 120f + 18f)
            b.rotateX(58f)
            b.addCylinder(0f, 0f, 0f, 0.10f, 0.04f, 0.36f, barkDark, 6)
            b.pop()
        }
        b.addCylinder(0f, 0f, 0f, 0.22f, 0.12f, 1.15f, bark, 8)
        val branches = listOf(
            Triple(22f, 52f, 0.88f),
            Triple(128f, 48f, 0.78f),
            Triple(224f, 56f, 0.92f),
            Triple(310f, 44f, 0.70f)
        )
        branches.forEachIndexed { idx, (yaw, tilt, len) ->
            b.push()
            b.translate(0f, 1.05f + (idx % 2) * 0.10f, 0f)
            b.rotateY(yaw)
            b.rotateZ(tilt)
            b.addCylinder(0f, 0f, 0f, 0.075f, 0.035f, len, bark.shade(0.96f), 6)
            b.translate(0f, len * 0.62f, 0f)
            b.rotateX(if (idx % 2 == 0) 30f else -28f)
            b.addCylinder(0f, 0f, 0f, 0.04f, 0.018f, len * 0.48f, barkDark, 5)
            b.pop()
        }
    }

    private fun buildFloweringBushFallback(b: Farm3DMeshBuilder, season: FarmSeason) {
        b.setMaterial(Farm3DMaterial.FOLIAGE)
        val base = when (season) {
            FarmSeason.AUTUMN -> Rgba.fromHex(0xB9863E)
            FarmSeason.WINTER -> Rgba.fromHex(0x6E8E80)
            else -> Rgba.fromHex(0x4E8F48)
        }
        b.addStylizedCluster(0f, 0.36f, 0f, 0.52f, 0.34f, 0.50f, base, segments = 8, snowMask = 0.85f)
        b.addStylizedCluster(-0.30f, 0.30f, 0.14f, 0.30f, 0.24f, 0.28f, base.shade(0.92f), segments = 7, snowMask = 0.8f)
        b.addStylizedCluster(0.32f, 0.30f, 0.10f, 0.28f, 0.22f, 0.27f, base.shade(1.06f), segments = 7, snowMask = 0.8f)
        b.addStylizedCluster(-0.06f, 0.54f, -0.06f, 0.30f, 0.24f, 0.29f, base.shade(1.12f), segments = 7, snowMask = 0.95f)
        if (season != FarmSeason.WINTER) {
            val blossoms = listOf(
                Triple(-0.30f, 0.48f, 0.24f) to Rgba.fromHex(0xF07C9C),
                Triple(0.28f, 0.46f, 0.20f) to Rgba.fromHex(0x8FC4F0),
                Triple(0.02f, 0.76f, 0.08f) to Rgba.fromHex(0xB88CE0),
                Triple(-0.22f, 0.64f, -0.16f) to Rgba.fromHex(0xF8D658),
                Triple(0.24f, 0.60f, -0.18f) to Rgba.fromHex(0xF07C9C),
                Triple(0.04f, 0.42f, 0.44f) to Rgba.fromHex(0xF8D658)
            )
            blossoms.forEach { (pos, c) ->
                b.addStylizedCluster(pos.first, pos.second, pos.third, 0.09f, 0.06f, 0.09f, c, segments = 6, snowMask = 0f, matId = Farm3DMaterial.PLAIN)
            }
        }
    }

    private fun buildLeafyBushFallback(b: Farm3DMeshBuilder, season: FarmSeason) {
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addCylinder(0f, 0f, 0.04f, 0.035f, 0.02f, 0.20f, WOOD_DARK, 6)
        b.setMaterial(Farm3DMaterial.FOLIAGE)
        val base = when (season) {
            FarmSeason.AUTUMN -> Rgba.fromHex(0xC67D3E)
            FarmSeason.WINTER -> Rgba.fromHex(0x6E8E80)
            else -> Rgba.fromHex(0x3F8340)
        }
        b.addStylizedCluster(0f, 0.40f, 0f, 0.62f, 0.34f, 0.42f, base, segments = 8, snowMask = 0.85f)
        b.addStylizedCluster(-0.46f, 0.32f, 0.04f, 0.36f, 0.26f, 0.32f, base.shade(0.90f), segments = 7, snowMask = 0.8f)
        b.addStylizedCluster(0.46f, 0.34f, -0.02f, 0.36f, 0.27f, 0.32f, base.shade(1.07f), segments = 7, snowMask = 0.8f)
        b.addStylizedCluster(0.04f, 0.60f, -0.04f, 0.34f, 0.26f, 0.30f, base.shade(1.14f), segments = 7, snowMask = 0.95f)
    }

    private fun buildWildflowerClumpFallback(b: Farm3DMeshBuilder, season: FarmSeason) {
        val leaf = when (season) {
            FarmSeason.AUTUMN -> Rgba.fromHex(0xA98B45)
            FarmSeason.WINTER -> Rgba.fromHex(0x7C9488)
            else -> Rgba.fromHex(0x5C9A4C)
        }
        b.setMaterial(Farm3DMaterial.FOLIAGE)
        b.addStylizedCluster(0f, 0.10f, 0f, 0.17f, 0.115f, 0.16f, leaf.shade(0.95f), segments = 6, snowMask = 0.45f)
        b.addStylizedCluster(-0.10f, 0.09f, 0.07f, 0.11f, 0.085f, 0.11f, leaf.shade(0.86f), segments = 6, snowMask = 0.40f)
        b.addStylizedCluster(0.11f, 0.09f, -0.06f, 0.11f, 0.085f, 0.11f, leaf.shade(1.05f), segments = 6, snowMask = 0.40f)
        if (season == FarmSeason.WINTER) return
        val blooms = listOf(
            Triple(-0.10f, 0.34f, 0.07f) to Rgba.fromHex(0xF07C9C),
            Triple(0.11f, 0.32f, -0.05f) to Rgba.fromHex(0xF8D658),
            Triple(0.01f, 0.40f, 0.03f) to Rgba.fromHex(0xB88CE0),
            Triple(-0.05f, 0.28f, -0.10f) to Rgba.fromHex(0xFFF8F5)
        )
        blooms.forEach { (pos, c) ->
            b.addCylinder(pos.first, 0.10f, pos.third, 0.012f, 0.009f, pos.second - 0.10f, leaf.shade(0.85f), 5, matId = Farm3DMaterial.FOLIAGE)
            b.addStylizedCluster(pos.first, pos.second, pos.third, 0.055f, 0.045f, 0.055f, c, segments = 6, snowMask = 0f, matId = Farm3DMaterial.PLAIN)
        }
    }

    private fun buildGrassTuftFallback(b: Farm3DMeshBuilder, season: FarmSeason) {
        val base = when (season) {
            FarmSeason.AUTUMN -> Rgba.fromHex(0xB89A4A)
            FarmSeason.WINTER -> Rgba.fromHex(0x8FA394)
            else -> Rgba.fromHex(0x5E9A3E)
        }
        val tip = when (season) {
            FarmSeason.AUTUMN -> Rgba.fromHex(0xD9B65E)
            FarmSeason.WINTER -> Rgba.fromHex(0xC6D2CA)
            else -> Rgba.fromHex(0x9BCB5C)
        }
        b.setMaterial(Farm3DMaterial.GRASS)
        b.addGrassTuft(0f, 0f, 0f, 0.42f, 0.34f, base, tip, yawDeg = 0f, snowMask = 0.40f)
        b.addGrassTuft(-0.16f, 0f, 0.08f, 0.32f, 0.26f, base.shade(0.92f), tip.shade(0.95f), yawDeg = 35f, snowMask = 0.35f)
        b.addGrassTuft(0.15f, 0f, -0.07f, 0.36f, 0.28f, base.shade(1.06f), tip, yawDeg = 70f, snowMask = 0.38f)
    }

    // --- G4 Part 2 MegaKit procedural fallbacks ---

    private fun buildCommonTreeFallback(b: Farm3DMeshBuilder, season: FarmSeason) {
        val bark = Rgba.fromHex(0x6E503B)
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addCylinder(0f, 0f, 0f, 0.24f, 0.14f, 1.55f, bark, 8)
        val leaf = when (season) {
            FarmSeason.AUTUMN -> Rgba.fromHex(0xCD7A38)
            FarmSeason.WINTER -> Rgba.fromHex(0x739182)
            FarmSeason.SPRING -> Rgba.fromHex(0x52A44B)
            FarmSeason.SUMMER -> Rgba.fromHex(0x3F8B42)
        }
        b.setMaterial(Farm3DMaterial.FOLIAGE)
        b.addStylizedCluster(0f, 2.35f, 0f, 0.92f, 0.78f, 0.92f, leaf, segments = 8, snowMask = 0.90f)
        b.addStylizedCluster(-0.46f, 2.00f, 0.28f, 0.56f, 0.48f, 0.54f, leaf.shade(0.92f), segments = 7, snowMask = 0.85f)
        b.addStylizedCluster(0.48f, 2.08f, -0.24f, 0.54f, 0.46f, 0.54f, leaf.shade(1.06f), segments = 7, snowMask = 0.85f)
        b.addStylizedCluster(0f, 3.05f, 0f, 0.62f, 0.55f, 0.62f, leaf.shade(1.12f), segments = 7, snowMask = 0.95f)
    }

    private fun buildPineTreeFallback(
        b: Farm3DMeshBuilder,
        season: FarmSeason,
        tiers: Int,
        heightScale: Float
    ) {
        val bark = Rgba.fromHex(0x5E4130)
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addCylinder(0f, 0f, 0f, 0.22f, 0.10f, 1.35f * heightScale, bark, 8)
        val needle = when (season) {
            FarmSeason.AUTUMN -> Rgba.fromHex(0x396844)
            FarmSeason.WINTER -> Rgba.fromHex(0x476C5D)
            else -> Rgba.fromHex(0x2E6E46)
        }
        b.setMaterial(Farm3DMaterial.FOLIAGE)
        for (i in 0 until tiers) {
            val t = i.toFloat() / tiers.toFloat()
            val y = (0.95f + i * 0.64f) * heightScale
            val r = (1.28f - t * 0.68f) * heightScale
            val h = (1.05f - t * 0.22f) * heightScale
            b.addCone(0f, y, 0f, r, h, needle.shade(0.90f + t * 0.22f), segments = 8, snowMask = 0.92f)
        }
    }

    private fun buildTwistedTreeFallback(b: Farm3DMeshBuilder, season: FarmSeason) {
        val bark = Rgba.fromHex(0x5B4739)
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addCylinder(0f, 0f, 0f, 0.28f, 0.18f, 1.05f, bark, 8)
        b.push()
        b.translate(0f, 0.95f, 0f)
        b.rotateZ(14f)
        b.addCylinder(0f, 0f, 0f, 0.18f, 0.11f, 1.05f, bark.shade(0.96f), 8)
        b.pop()
        val leaf = when (season) {
            FarmSeason.AUTUMN -> Rgba.fromHex(0xC26836)
            FarmSeason.WINTER -> Rgba.fromHex(0x6D8C7D)
            else -> Rgba.fromHex(0x4B8B46)
        }
        b.setMaterial(Farm3DMaterial.FOLIAGE)
        b.addStylizedCluster(-0.35f, 2.35f, 0.15f, 0.88f, 0.66f, 0.85f, leaf, segments = 8, snowMask = 0.88f)
        b.addStylizedCluster(0.58f, 2.70f, -0.20f, 0.72f, 0.56f, 0.70f, leaf.shade(1.08f), segments = 7, snowMask = 0.92f)
        b.addStylizedCluster(-0.08f, 3.25f, 0f, 0.66f, 0.52f, 0.66f, leaf.shade(1.14f), segments = 7, snowMask = 0.96f)
    }

    private fun buildBushCommonFallback(
        b: Farm3DMeshBuilder,
        season: FarmSeason,
        withFlowers: Boolean
    ) {
        val base = when (season) {
            FarmSeason.AUTUMN -> Rgba.fromHex(0xB87E3C)
            FarmSeason.WINTER -> Rgba.fromHex(0x6F8C7E)
            else -> Rgba.fromHex(0x458A42)
        }
        b.setMaterial(Farm3DMaterial.FOLIAGE)
        b.addStylizedCluster(0f, 0.36f, 0f, 0.52f, 0.34f, 0.50f, base, segments = 8, snowMask = 0.86f)
        b.addStylizedCluster(-0.30f, 0.30f, 0.16f, 0.30f, 0.24f, 0.28f, base.shade(0.92f), segments = 7, snowMask = 0.80f)
        b.addStylizedCluster(0.32f, 0.32f, -0.10f, 0.28f, 0.22f, 0.28f, base.shade(1.06f), segments = 7, snowMask = 0.80f)
        b.addStylizedCluster(0f, 0.58f, 0f, 0.32f, 0.24f, 0.32f, base.shade(1.14f), segments = 7, snowMask = 0.92f)
        if (withFlowers && season != FarmSeason.WINTER) {
            val blossoms = listOf(
                Triple(-0.28f, 0.48f, 0.22f) to Rgba.fromHex(0xFFF3B8),
                Triple(0.28f, 0.48f, 0.18f) to Rgba.fromHex(0xF696AF),
                Triple(0.02f, 0.78f, 0.06f) to Rgba.fromHex(0xFFF8F0),
                Triple(-0.18f, 0.62f, -0.18f) to Rgba.fromHex(0xA4CCF6)
            )
            blossoms.forEach { (pos, c) ->
                b.addStylizedCluster(pos.first, pos.second, pos.third, 0.08f, 0.055f, 0.08f, c, segments = 6, snowMask = 0f, matId = Farm3DMaterial.PLAIN)
            }
        }
    }

    private fun buildFlowerGroupFallback(
        b: Farm3DMeshBuilder,
        season: FarmSeason,
        warmPalette: Boolean
    ) {
        val leaf = when (season) {
            FarmSeason.AUTUMN -> Rgba.fromHex(0xA48540)
            FarmSeason.WINTER -> Rgba.fromHex(0x7C9488)
            else -> Rgba.fromHex(0x529248)
        }
        b.setMaterial(Farm3DMaterial.FOLIAGE)
        b.addStylizedCluster(0f, 0.11f, 0f, 0.16f, 0.11f, 0.15f, leaf, segments = 6, snowMask = 0.42f)
        if (season == FarmSeason.WINTER) return
        val palette = if (warmPalette) {
            listOf(Rgba.fromHex(0xF68E5F), Rgba.fromHex(0xF9D55C), Rgba.fromHex(0xEC6C82), Rgba.fromHex(0xFFF5DE))
        } else {
            listOf(Rgba.fromHex(0xB48CE2), Rgba.fromHex(0x88BCEE), Rgba.fromHex(0xF48CA8), Rgba.fromHex(0xFFF7E8))
        }
        val offsets = listOf(
            Triple(-0.11f, 0.40f, 0.08f),
            Triple(0.11f, 0.36f, -0.06f),
            Triple(0f, 0.46f, 0.02f),
            Triple(-0.04f, 0.32f, -0.10f)
        )
        offsets.forEachIndexed { idx, (x, y, z) ->
            b.addCylinder(x, 0.10f, z, 0.013f, 0.009f, y - 0.10f, leaf.shade(0.86f), 6, matId = Farm3DMaterial.FOLIAGE)
            b.addStylizedCluster(x, y, z, 0.06f, 0.045f, 0.06f, palette[idx % palette.size], segments = 6, snowMask = 0f, matId = Farm3DMaterial.PLAIN)
        }
    }

    private fun buildCloverFallback(b: Farm3DMeshBuilder, season: FarmSeason) {
        val c = when (season) {
            FarmSeason.AUTUMN -> Rgba.fromHex(0x7E9448)
            FarmSeason.WINTER -> Rgba.fromHex(0x84988A)
            else -> Rgba.fromHex(0x4E994B)
        }
        b.setMaterial(Farm3DMaterial.FOLIAGE)
        val stems = listOf(0f to 0.06f, 95f to 0.05f, 200f to -0.05f, 300f to 0.04f)
        for ((yaw, offZ) in stems) {
            b.push()
            b.rotateY(yaw)
            b.addCylinder(0f, 0f, offZ, 0.012f, 0.009f, 0.24f, c.shade(0.85f), 6)
            for (leafIdx in 0 until 3) {
                b.push()
                b.translate(0f, 0.24f, offZ)
                b.rotateY(leafIdx * 120f)
                b.addLeafBlade(0.09f, 0.055f, 0.025f, c.shade(0.95f + leafIdx * 0.06f), snowMask = 0.35f)
                b.pop()
            }
            b.pop()
        }
    }

    private fun buildFernFallback(b: Farm3DMeshBuilder, season: FarmSeason) {
        val c = when (season) {
            FarmSeason.AUTUMN -> Rgba.fromHex(0x9C893D)
            FarmSeason.WINTER -> Rgba.fromHex(0x6D8C7D)
            else -> Rgba.fromHex(0x408844)
        }
        b.setMaterial(Farm3DMaterial.FOLIAGE)
        for (i in 0 until 7) {
            b.push()
            b.rotateY(i * (360f / 7f) + (i % 2) * 14f)
            b.rotateX(if (i % 2 == 0) 20f else 32f)
            b.addLeafBlade(0.56f, 0.13f, 0.14f, c.shade(0.92f + (i % 3) * 0.08f), snowMask = 0.45f)
            b.pop()
        }
    }

    private fun buildPlantFallback(b: Farm3DMeshBuilder, season: FarmSeason) {
        val c = when (season) {
            FarmSeason.AUTUMN -> Rgba.fromHex(0x998744)
            FarmSeason.WINTER -> Rgba.fromHex(0x6F8C7F)
            else -> Rgba.fromHex(0x49964D)
        }
        b.setMaterial(Farm3DMaterial.FOLIAGE)
        for (i in 0 until 6) {
            b.push()
            b.rotateY(i * 60f)
            b.rotateX(24f)
            b.addLeafBlade(0.38f, 0.14f, 0.11f, c.shade(0.90f + (i % 2) * 0.12f), snowMask = 0.45f)
            b.pop()
        }
    }

    private fun buildBoulderFallback(
        b: Farm3DMeshBuilder,
        season: FarmSeason,
        rx: Float,
        ry: Float,
        rz: Float,
        seed: Int
    ) {
        val stone = Rgba.fromHex(0x88847E)
        val snow = if (season == FarmSeason.WINTER) 0.85f else 0.55f
        b.setMaterial(Farm3DMaterial.ROCK)
        b.addEllipsoid(0f, ry * 0.65f, 0f, rx, ry, rz, stone, stacks = 5, slices = 8, snowMask = snow)
        b.addEllipsoid(-rx * 0.42f, ry * 0.42f, rz * 0.25f, rx * 0.52f, ry * 0.55f, rz * 0.48f, stone.shade(0.90f), stacks = 5, slices = 8, snowMask = snow)
        if (seed % 2 == 1) {
            b.addEllipsoid(rx * 0.36f, ry * 0.48f, -rz * 0.24f, rx * 0.45f, ry * 0.62f, rz * 0.42f, stone.shade(1.08f), stacks = 5, slices = 8, snowMask = snow)
        }
    }

    private fun buildPebbleFallback(b: Farm3DMeshBuilder, season: FarmSeason, rounded: Boolean) {
        val stone = Rgba.fromHex(0x9A958D)
        val snow = if (season == FarmSeason.WINTER) 0.7f else 0.35f
        b.setMaterial(Farm3DMaterial.STONE)
        val offsets = listOf(Triple(-0.14f, 0.045f, 0.08f), Triple(0.12f, 0.040f, -0.06f), Triple(0.02f, 0.035f, 0.14f))
        offsets.forEachIndexed { idx, (x, y, z) ->
            val c = stone.shade(0.92f + idx * 0.07f)
            if (rounded) {
                b.addEllipsoid(x, y, z, 0.11f, 0.055f, 0.09f, c, stacks = 5, slices = 8, snowMask = snow)
            } else {
                b.addRoundedBoxFromBase(x, 0f, z, 0.20f, 0.10f, 0.18f, c, bevel = 0.02f, snowMask = snow)
            }
        }
    }

    private fun buildRockPathFallback(
        b: Farm3DMeshBuilder,
        season: FarmSeason,
        rounded: Boolean,
        wide: Boolean
    ) {
        val stone = Rgba.fromHex(0x918B82)
        val snow = if (season == FarmSeason.WINTER) 0.7f else 0.40f
        b.setMaterial(Farm3DMaterial.FLAGSTONE)
        val spanX = if (wide) 0.65f else 0.32f
        val spanZ = if (wide) 0.62f else 0.36f
        val stones = listOf(
            Triple(-spanX, 0f, -spanZ),
            Triple(spanX, 0f, -spanZ * 0.5f),
            Triple(-spanX * 0.4f, 0f, spanZ * 0.7f),
            Triple(spanX * 0.75f, 0f, spanZ)
        )
        stones.forEachIndexed { idx, (x, _, z) ->
            val c = stone.shade(0.90f + idx * 0.06f)
            if (rounded) {
                b.addEllipsoid(x, 0.04f, z, 0.26f, 0.055f, 0.22f, c, stacks = 5, slices = 8, snowMask = snow)
            } else {
                b.addRoundedBoxFromBase(x, 0f, z, 0.52f, 0.11f, 0.46f, c, bevel = 0.02f, snowMask = snow)
            }
        }
    }

    private fun buildMushroomFallback(b: Farm3DMeshBuilder, shelfVariant: Boolean) {
        val stem = Rgba.fromHex(0xEDE4D0)
        val cap = if (shelfVariant) Rgba.fromHex(0xE89238) else Rgba.fromHex(0xD45A48)
        b.setMaterial(Farm3DMaterial.PLAIN)
        val specs = listOf(
            Triple(0f, 0.24f, 0f),
            Triple(-0.14f, 0.18f, 0.10f),
            Triple(0.15f, 0.16f, -0.09f)
        )
        specs.forEachIndexed { idx, (x, h, z) ->
            b.addCylinder(x, 0f, z, 0.036f, 0.028f, h, stem, 8)
            b.addCone(x, h - 0.02f, z, if (idx == 0) 0.14f else 0.10f, 0.10f, cap.shade(0.95f + idx * 0.06f), segments = 8, snowMask = 0.35f)
        }
    }

    private fun buildWishingWell(
        b: Farm3DMeshBuilder,
        waterB: Farm3DMeshBuilder,
        includeDynamicBucket: Boolean = true,
        hs: Float = 1f
    ) {
        val postH = 1.36f * hs
        val roofY = 0.82f + postH - 0.10f
        val topLift = postH - 1.36f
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
        b.addBoxFromBase(-0.76f, 0.82f, 0f, 0.15f, postH, 0.15f, WOOD_DARK)
        b.addBoxFromBase(0.76f, 0.82f, 0f, 0.15f, postH, 0.15f, WOOD_DARK)
        b.addBoxFromBase(-0.76f, 0.84f, 0f, 0.19f, 0.11f, 0.19f, METAL, snowMask = 0f, matId = Farm3DMaterial.METAL)
        b.addBoxFromBase(0.76f, 0.84f, 0f, 0.19f, 0.11f, 0.19f, METAL, snowMask = 0f, matId = Farm3DMaterial.METAL)
        b.addBoxFromBase(-0.76f, 1.48f, 0f, 0.19f, 0.15f, 0.19f, METAL, snowMask = 0f, matId = Farm3DMaterial.METAL)
        b.addBoxFromBase(0.76f, 1.48f, 0f, 0.19f, 0.15f, 0.19f, METAL, snowMask = 0f, matId = Farm3DMaterial.METAL)
        for (side in listOf(-1f, 1f)) {
            b.push()
            b.translate(side * 0.56f, 1.94f + topLift, 0f)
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
        b.addGabledRoof(0f, roofY, 0f, 2.10f, 1.62f, 0.74f, Rgba.fromHex(0xB56046), WOOD_DARK, snowMask = 1.0f)
        // Timber ridge beam & copper cap finial
        b.addRoundedBoxFromBase(0f, roofY + 0.72f, 0f, 2.16f, 0.09f, 0.12f, WOOD_DARK, bevel = 0.02f, snowMask = 0.9f, matId = Farm3DMaterial.WOOD)
    }

    private fun buildWardrobe(
        b: Farm3DMeshBuilder,
        openAmount: Float,
        ws: Float = 1f,
        hs: Float = 1f,
        ds: Float = 1f
    ) {
        val w = 1.55f * ws
        val d = 0.72f * ds
        val h = 2.05f * hs
        val panelT = 0.10f
        b.setMaterial(Farm3DMaterial.WOOD)
        // Outer carcass & interior hanging rail + soft colored clothes visible when doors swing open!
        b.addBoxFromBase(0f, 0f, -d * 0.5f + panelT * 0.5f, w, h, panelT, WOOD_DARK, snowMask = 0f)
        b.addBoxFromBase(-w * 0.5f + panelT * 0.5f, 0f, 0f, panelT, h, d, WOOD_DARK, snowMask = 0f)
        b.addBoxFromBase(w * 0.5f - panelT * 0.5f, 0f, 0f, panelT, h, d, WOOD_DARK, snowMask = 0f)
        b.addBoxFromBase(0f, 0f, 0f, w, 0.14f, d, WOOD_DARK, snowMask = 0f)
        b.addBoxFromBase(0f, h - 0.10f, 0f, w + 0.08f, 0.12f, d + 0.08f, WOOD, snowMask = 0f)
        // Chrome hanging rail inside + cozy hanging shirts (repeated to fill width!)
        val railY = (h - 0.43f).coerceAtLeast(0.85f)
        val innerW = (w - panelT * 2f - 0.04f).coerceAtLeast(0.32f)
        b.push(); b.translate(0f, railY, -0.04f); b.rotateZ(90f)
        b.addCylinder(0f, -innerW * 0.5f, 0f, 0.025f, 0.025f, innerW, CHROME, 8, matId = Farm3DMaterial.METAL)
        b.pop()
        b.setMaterial(Farm3DMaterial.FABRIC)
        val hangColors = listOf(Rgba.fromHex(0xE07A5F), Rgba.fromHex(0x81B29A), Rgba.fromHex(0x6D8DB5), Rgba.fromHex(0xE9C46A))
        val shirtCount = (innerW / 0.28f).roundToInt().coerceIn(2, 10)
        val shirtStep = innerW / shirtCount
        val shirtH = (railY - 0.80f).coerceIn(0.38f, 0.90f)
        for (idx in 0 until shirtCount) {
            val sx = -innerW * 0.5f + shirtStep * (idx + 0.5f)
            b.addBoxFromBase(sx, railY - shirtH - 0.06f, -0.04f, 0.16f.coerceAtMost(shirtStep * 0.82f), shirtH, (d * 0.48f).coerceAtLeast(0.20f), hangColors[idx % hangColors.size], snowMask = 0f)
        }
        // Proportional articulated doors swinging outward based on openAmount (0..1)
        val angle = openAmount.coerceIn(0f, 1f) * 85f
        val totalDoorSpan = (w - 0.14f).coerceAtLeast(0.40f)
        val doorCount = if (w < 2.20f) 2 else (w / 0.78f).roundToInt().coerceIn(3, 6)
        val doorW = totalDoorSpan / doorCount
        val doorH = (h - 0.24f).coerceAtLeast(0.55f)
        val doorZ = d * 0.5f - 0.04f
        val startX = -totalDoorSpan * 0.5f
        b.setMaterial(Farm3DMaterial.WOOD)
        for (i in 0 until doorCount) {
            val hingeLeft = (i % 2 == 0)
            val hingeX = if (hingeLeft) startX + i * doorW else startX + (i + 1) * doorW
            val swingSign = if (hingeLeft) -1f else 1f
            val offsetCenterX = if (hingeLeft) doorW * 0.5f else -doorW * 0.5f
            val handleX = if (hingeLeft) (doorW - 0.12f).coerceAtLeast(0.06f) else -(doorW - 0.12f).coerceAtLeast(0.06f)
            val panelShade = if (i % 2 == 0) WOOD_LIGHT else WOOD_LIGHT.shade(0.97f)
            b.push()
            b.translate(hingeX, 0.14f, doorZ)
            b.rotateY(swingSign * angle)
            b.addBoxFromBase(offsetCenterX, 0f, 0f, (doorW - 0.02f).coerceAtLeast(0.14f), doorH, 0.07f, panelShade, snowMask = 0f)
            b.addEllipsoid(handleX, doorH * 0.48f, 0.07f, 0.04f, 0.04f, 0.04f, GOLD, 4, 6, matId = Farm3DMaterial.METAL)
            b.pop()
        }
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

    private fun buildLampPost(b: Farm3DMeshBuilder, lvl: Int, isNight: Boolean, hs: Float = 1f) {
        val h = (2.45f + (lvl - 1) * 0.20f) * hs
        b.setMaterial(Farm3DMaterial.METAL)
        b.addCylinder(0f, 0f, 0f, 0.24f, 0.16f, 0.18f, Rgba.fromHex(0x2F363D), 10, snowMask = 0.4f, gloss = 0.5f)
        b.addCylinder(0f, 0.18f, 0f, 0.11f, 0.08f, 0.34f, Rgba.fromHex(0x2F363D), 10, gloss = 0.5f)
        b.addCylinder(0f, 0.52f, 0f, 0.055f, 0.044f, (h - 0.52f).coerceAtLeast(0.45f), Rgba.fromHex(0x363D45), 10, gloss = 0.58f)
        // Curved arm & hanging Victorian lantern
        b.addRoundedBoxFromBase(0.16f, h - 0.04f, 0f, 0.38f, 0.055f, 0.055f, Rgba.fromHex(0x363D45), bevel = 0.015f, gloss = 0.6f)
        b.addCylinder(0.32f, h - 0.16f, 0f, 0.022f, 0.022f, 0.14f, GOLD, 6, gloss = 0.78f)
        val glow = if (isNight) Rgba.fromHex(0xFFEA8A) else Rgba.fromHex(0xEFE3B4)
        b.addCylinder(0.32f, h - 0.44f, 0f, 0.11f, 0.14f, 0.28f, glow, 6, gloss = 0.45f, matId = Farm3DMaterial.PLAIN)
        b.addCone(0.32f, h - 0.16f, 0f, 0.18f, 0.13f, Rgba.fromHex(0x2B3036), 6, snowMask = 0.8f, gloss = 0.6f)
        b.addCylinder(0.32f, h - 0.46f, 0f, 0.12f, 0.09f, 0.04f, Rgba.fromHex(0x2B3036), 6, gloss = 0.6f)
    }

    private fun buildFenceLamp(b: Farm3DMeshBuilder, isNight: Boolean, hs: Float = 1f) {
        val postH = 0.94f * hs
        b.setMaterial(Farm3DMaterial.STONE)
        b.addRoundedBoxFromBase(0f, 0f, 0f, 0.24f, 0.12f, 0.24f, STONE, bevel = 0.025f, snowMask = 0.4f)
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addRoundedBoxFromBase(0f, 0.12f, 0f, 0.15f, postH, 0.15f, WOOD_DARK, bevel = 0.02f, snowMask = 0.3f)
        val topY = 0.12f + postH
        val glow = if (isNight) Rgba.fromHex(0xFFEA8E) else Rgba.fromHex(0xF3E6BA)
        b.addRoundedBoxFromBase(0f, topY, 0f, 0.22f, 0.26f, 0.22f, glow, bevel = 0.03f, gloss = 0.45f, matId = Farm3DMaterial.PLAIN)
        b.setMaterial(Farm3DMaterial.METAL)
        b.addRoundedBoxFromBase(0f, topY - 0.02f, 0f, 0.27f, 0.04f, 0.27f, Rgba.fromHex(0x363C42), bevel = 0.01f, gloss = 0.6f)
        b.addCone(0f, topY + 0.26f, 0f, 0.21f, 0.16f, Rgba.fromHex(0x363C42), 4, snowMask = 0.9f, gloss = 0.6f)
    }

    private fun buildLoungeSet(b: Farm3DMeshBuilder, lvl: Int, ws: Float = 1f, ds: Float = 1f, ls: Float = 1f) {
        val cushionC = if (lvl >= 2) Rgba.fromHex(0x7FA68C) else Rgba.fromHex(0xE2BA8A)
        val legLift = 0.34f * ls - 0.34f
        val tableH = (0.42f + legLift).coerceAtLeast(0.24f)
        val chairOffsetX = 0.92f * ws
        val chairD = 0.66f * ds
        val chairSeatY = (0.32f + legLift).coerceAtLeast(0.18f)
        val tableXs = if (ws >= 1.65f) listOf(-chairOffsetX * 0.42f, chairOffsetX * 0.42f) else listOf(0f)
        for ((idx, tx) in tableXs.withIndex()) {
            b.setMaterial(Farm3DMaterial.WOOD)
            b.addCylinder(tx, 0f, 0f, 0.07f, 0.09f, tableH, WOOD_DARK, 10)
            b.addCylinder(tx, tableH - 0.02f, 0f, 0.48f * ds.coerceIn(0.8f, 1.35f), 0.48f * ds.coerceIn(0.8f, 1.35f), 0.06f, WOOD_LIGHT, 14)
            b.addCylinder(tx - 0.10f, tableH + 0.04f, 0.04f, 0.055f, 0.065f, 0.10f, if (idx % 2 == 0) PORCELAIN else CREAM, 10, gloss = 0.72f, matId = Farm3DMaterial.CERAMIC)
            b.addCylinder(tx + 0.12f, tableH + 0.04f, -0.04f, 0.055f, 0.065f, 0.10f, TERRA, 10, gloss = 0.68f, matId = Farm3DMaterial.CERAMIC)
        }
        // Left & right angled wooden lounge armchairs with plush cushions
        for (side in listOf(-1f, 1f)) {
            b.push()
            b.translate(side * chairOffsetX, 0f, 0.06f)
            b.rotateY(side * -72f)
            b.setMaterial(Farm3DMaterial.WOOD)
            for (sx in listOf(-0.30f, 0.30f)) {
                for (sz in listOf(-chairD * 0.40f, chairD * 0.40f)) {
                    b.addCylinder(sx, 0f, sz, 0.04f, 0.045f, (chairSeatY + 0.02f).coerceAtLeast(0.18f), WOOD_DARK, 8)
                }
                b.addRoundedBoxFromBase(sx, chairSeatY + 0.24f, 0f, 0.08f, 0.05f, chairD - 0.04f, WOOD, bevel = 0.02f)
            }
            b.addRoundedBoxFromBase(0f, chairSeatY, 0f, 0.68f, 0.08f, chairD, WOOD, bevel = 0.02f)
            b.addRoundedBoxFromBase(0f, chairSeatY + 0.08f, 0.03f, 0.58f, 0.12f, (chairD - 0.10f).coerceAtLeast(0.36f), cushionC, bevel = 0.05f, matId = Farm3DMaterial.FABRIC)
            b.addRoundedBoxFromBase(0f, chairSeatY + 0.08f, -chairD * 0.42f, 0.66f, 0.54f, 0.10f, WOOD, bevel = 0.03f)
            b.addRoundedBoxFromBase(0f, chairSeatY + 0.16f, -chairD * 0.30f, 0.56f, 0.42f, 0.11f, cushionC.shade(1.06f), bevel = 0.05f, matId = Farm3DMaterial.FABRIC)
            b.pop()
        }
    }

    private fun buildPatioSofaSet(b: Farm3DMeshBuilder, lvl: Int, ws: Float = 1f, ds: Float = 1f, ls: Float = 1f) {
        val wickerC = Rgba.fromHex(0xB88B56)
        val padC = if (lvl >= 2) Rgba.fromHex(0x749CA6) else CREAM.shade(0.96f)
        val layout = Farm3DWorld.patioSofaLayout(ws)
        val sofaW = layout.totalWidth
        val armW = layout.armWidth
        val sofaD = 0.82f * ds
        val baseY = (0.06f * ls).coerceAtLeast(0.02f)
        val lift = baseY - 0.06f
        val seatTopY = 0.38f + lift
        val sofaCenterX = -0.18f * ws
        val sofaCenterZ = -0.18f * ds
        // Woven wicker patio sofa + outer fixed-thickness armrests at the two ends
        b.setMaterial(Farm3DMaterial.WICKER_STRAW)
        b.addRoundedBoxFromBase(sofaCenterX, baseY, sofaCenterZ, sofaW, 0.34f, sofaD, wickerC, bevel = 0.06f, snowMask = 0.2f)
        b.addRoundedBoxFromBase(sofaCenterX, seatTopY, sofaCenterZ - sofaD * 0.39f, sofaW, 0.52f, 0.18f, wickerC.shade(0.92f), bevel = 0.05f)
        val armOffset = sofaW * 0.5f - armW * 0.5f
        b.addRoundedBoxFromBase(sofaCenterX - armOffset, seatTopY - 0.04f, sofaCenterZ + 0.04f, armW, 0.34f, (sofaD - 0.04f).coerceAtLeast(0.42f), wickerC.shade(0.90f), bevel = 0.05f)
        b.addRoundedBoxFromBase(sofaCenterX + armOffset, seatTopY - 0.04f, sofaCenterZ + 0.04f, armW, 0.34f, (sofaD - 0.04f).coerceAtLeast(0.42f), wickerC.shade(0.90f), bevel = 0.05f)
        // Modular seat & backrest cushions + decorative throw pillows
        b.setMaterial(Farm3DMaterial.FABRIC)
        for ((idx, localCx) in layout.cushionCentersX.withIndex()) {
            val cx = sofaCenterX + localCx
            val shade = if (idx % 2 == 0) 1.0f else 0.96f
            b.addRoundedBoxFromBase(cx, seatTopY, sofaCenterZ + 0.06f, layout.cushionWidth, 0.13f, (sofaD - 0.18f).coerceAtLeast(0.38f), padC.shade(shade), bevel = 0.05f)
            b.addEllipsoid(cx, seatTopY + 0.28f, sofaCenterZ - sofaD * 0.20f, layout.cushionWidth * 0.48f, 0.20f, 0.10f, padC.shade(1.04f), 5, 10)
        }
        val throwPalette = listOf(Rgba.fromHex(0xE89B8B), Rgba.fromHex(0xF5D07A), Rgba.fromHex(0x7DA894))
        for ((idx, px) in layout.pillowCentersX.withIndex()) {
            b.addEllipsoid(sofaCenterX + px, seatTopY + 0.22f, sofaCenterZ - sofaD * 0.10f, 0.15f, 0.145f, 0.085f, throwPalette[idx % throwPalette.size], 5, 10)
        }
        // Matching wicker side coffee table with ceramic planter succulent
        val tableX = sofaCenterX + sofaW * 0.5f + 0.37f
        val tableZ = 0.18f * ds
        val tableH = (0.38f + lift).coerceAtLeast(0.24f)
        b.setMaterial(Farm3DMaterial.WICKER_STRAW)
        b.addRoundedBoxFromBase(tableX, 0f, tableZ, 0.58f, tableH, 0.58f.coerceAtMost(sofaD), wickerC.shade(0.96f), bevel = 0.04f, snowMask = 0.3f)
        b.addCylinder(tableX, tableH, tableZ, 0.09f, 0.11f, 0.14f, TERRA, 10, gloss = 0.62f, matId = Farm3DMaterial.CERAMIC)
        b.addStylizedCluster(tableX, tableH + 0.17f, tableZ, 0.13f, 0.09f, 0.13f, Rgba.fromHex(0x699E76), segments = 6, snowMask = 0f, matId = Farm3DMaterial.FOLIAGE)
    }

    private fun buildGardenPlanter(
        b: Farm3DMeshBuilder,
        season: FarmSeason,
        ws: Float = 1f,
        hs: Float = 1f,
        ds: Float = 1f
    ) {
        val w = 1.46f * ws
        val h = 0.48f * hs
        val d = 0.72f * ds
        // Raised slatted wooden planter box with rich soil and seasonal blooms
        b.addHollowRectBasin(
            cx = 0f, bottomY = 0f, cz = 0f,
            outerX = w, height = h, outerZ = d,
            wallThickness = 0.08f, floorThickness = 0.08f,
            outerColor = WOOD, rimColor = WOOD_LIGHT,
            innerColor = WOOD_DARK, bevel = 0.025f, snowMask = 0.4f, matId = Farm3DMaterial.WOOD
        )
        b.setMaterial(Farm3DMaterial.METAL)
        b.addBoxFromBase(0f, h * 0.25f, d * 0.5f + 0.005f, w + 0.02f, 0.04f, 0.02f, METAL, snowMask = 0f, gloss = 0.5f)
        b.addBoxFromBase(0f, h * 0.70f, d * 0.5f + 0.005f, w + 0.02f, 0.04f, 0.02f, METAL, snowMask = 0f, gloss = 0.5f)
        val innerW = (w - 0.18f).coerceAtLeast(0.28f)
        val innerD = (d - 0.18f).coerceAtLeast(0.22f)
        val soilY = (h - 0.12f).coerceAtLeast(0.08f)
        b.addBoxFromBase(0f, soilY, 0f, innerW, 0.08f, innerD, Rgba.fromHex(0x4F3321), snowMask = 0.2f, matId = Farm3DMaterial.SOIL)
        val leafC = when (season) {
            FarmSeason.AUTUMN -> Rgba.fromHex(0xB8783A)
            FarmSeason.WINTER -> Rgba.fromHex(0x6E8E80)
            else -> LEAF
        }
        val plantCols = (innerW / 0.26f).roundToInt().coerceIn(2, 12)
        val pStep = innerW / plantCols
        val zOffset = (innerD * 0.22f).coerceAtMost(0.16f)
        for (i in 0 until plantCols) {
            val fx = -innerW * 0.5f + pStep * (i + 0.5f)
            val fz = if (i % 2 == 0) zOffset else -zOffset
            b.addStylizedCluster(fx, soilY + 0.16f, fz, 0.16f, 0.12f, 0.15f, leafC, segments = 6, snowMask = 0.4f, matId = Farm3DMaterial.FOLIAGE)
            if (season != FarmSeason.WINTER) {
                val bloomC = when (i.mod(3)) {
                    0 -> Rgba.fromHex(0xF07884)
                    1 -> Rgba.fromHex(0xF8D658)
                    else -> Rgba.fromHex(0xC69CE6)
                }
                b.addStylizedCluster(fx, soilY + 0.28f, fz, 0.075f, 0.055f, 0.075f, bloomC, segments = 6, snowMask = 0f, matId = Farm3DMaterial.PLAIN)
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
        val trunkMat = if (kind == "oak") Farm3DMaterial.MAPLE_BARK else Farm3DMaterial.BARK
        b.setMaterial(trunkMat)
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
        if (hasFruit && stage >= 2 && kind in listOf("apple", "cherry", "lemon", "peach", "orange")) {
            val fruitC = when (kind) {
                "apple" -> Rgba.fromHex(0xE83E3E)
                "cherry" -> Rgba.fromHex(0xD42246)
                "lemon" -> Rgba.fromHex(0xFFDF3E)
                "orange" -> Rgba.fromHex(0xF57C1F)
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
        b.addCylinder(0f, 0f, 0f, 0.18f, 0.11f, 0.90f, WOOD_DARK, 8, matId = Farm3DMaterial.PINE_BARK)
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
            val fringeCount = (d / 0.24f).roundToInt().coerceIn(4, 18)
            for (i in 0 until fringeCount) {
                val zOff = -d * 0.44f + (d * 0.88f) * (i.toFloat() / (fringeCount - 1))
                b.addBoxFromBase(-w * 0.5f - 0.06f, 0f, zOff, 0.12f, h * 0.72f, 0.055f, CREAM, snowMask = 0f)
                b.addBoxFromBase(w * 0.5f + 0.06f, 0f, zOff, 0.12f, h * 0.72f, 0.055f, CREAM, snowMask = 0f)
            }
        }
    }

    private fun buildNightstandProp(b: Farm3DMeshBuilder, isNight: Boolean, hs: Float = 1f) {
        val h = 0.56f * hs
        val lampGlow = if (isNight) Rgba.fromHex(0xFFE184) else Rgba.fromHex(0xF6E8BE)
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addRoundedBoxFromBase(0f, 0f, 0f, 0.58f, h, 0.48f, WOOD, bevel = 0.02f, snowMask = 0f)
        b.addBoxFromBase(0f, h * 0.5f, 0.25f, 0.42f, 0.04f, 0.04f, GOLD, snowMask = 0f, matId = Farm3DMaterial.METAL)
        b.addCylinder(0f, h, 0f, 0.08f, 0.06f, 0.18f, CREAM, 8, gloss = 0.72f, matId = Farm3DMaterial.CERAMIC)
        b.addCone(0f, h + 0.16f, 0f, 0.18f, 0.24f, lampGlow, 10, matId = Farm3DMaterial.FABRIC)
    }

    private fun buildWallArtProp(
        b: Farm3DMeshBuilder,
        width: Float,
        height: Float,
        frameColor: Rgba,
        canvasColor: Rgba,
        isGoldFrame: Boolean
    ) {
        val baseY = 1.62f
        val innerMatW = (width - 0.14f).coerceAtLeast(0.14f)
        val innerMatH = (height - 0.14f).coerceAtLeast(0.14f)
        val artW = (width - 0.26f).coerceAtLeast(0.10f)
        val artH = (height - 0.26f).coerceAtLeast(0.10f)
        b.setMaterial(if (isGoldFrame) Farm3DMaterial.METAL else Farm3DMaterial.WOOD)
        b.addBoxFromBase(0f, baseY, 0f, width, height, 0.07f, frameColor, snowMask = 0f)
        b.addBoxFromBase(0f, baseY + 0.07f, 0.036f, innerMatW, innerMatH, 0.018f, CREAM.shade(0.98f), snowMask = 0f, matId = Farm3DMaterial.PLASTER)
        val artBottom = baseY + 0.13f
        b.addBoxFromBase(0f, artBottom, 0.046f, artW, artH, 0.018f, canvasColor, snowMask = 0f, matId = Farm3DMaterial.PLASTER)
        val motifCount = (artW / 0.56f).roundToInt().coerceIn(1, 8)
        val motifStep = artW / motifCount
        for (i in 0 until motifCount) {
            val mx = -artW * 0.5f + motifStep * (i + 0.5f)
            if (isGoldFrame) {
                b.addBoxFromBase(mx, artBottom + artH * 0.18f, 0.056f, motifStep * 0.72f, artH * 0.24f, 0.012f, Rgba.fromHex(0x6D9668), snowMask = 0f, matId = Farm3DMaterial.PLASTER)
                if (i == motifCount / 2) {
                    b.addEllipsoid(mx, artBottom + artH * 0.68f, 0.058f, 0.075f.coerceAtMost(artH * 0.16f), 0.075f.coerceAtMost(artH * 0.16f), 0.01f, Rgba.fromHex(0xE8B954), 4, 8, snowMask = 0f, matId = Farm3DMaterial.PLASTER)
                }
            } else {
                b.addBoxFromBase(mx, artBottom + artH * 0.16f, 0.056f, 0.018f, artH * 0.58f, 0.01f, Rgba.fromHex(0x4E754A), snowMask = 0f, matId = Farm3DMaterial.FOLIAGE)
                b.addEllipsoid(mx + 0.04f, artBottom + artH * 0.52f, 0.058f, 0.045f, 0.025f, 0.01f, Rgba.fromHex(0x6C9A63), 3, 6, snowMask = 0f, matId = Farm3DMaterial.FOLIAGE)
                b.addEllipsoid(mx - 0.04f, artBottom + artH * 0.68f, 0.058f, 0.042f, 0.022f, 0.01f, Rgba.fromHex(0x7DA873), 3, 6, snowMask = 0f, matId = Farm3DMaterial.FOLIAGE)
            }
        }
    }

    private fun buildBathroomMirrorProp(b: Farm3DMeshBuilder, ws: Float = 1f, hs: Float = 1f) {
        val w = 0.98f * ws
        val h = 1.04f * hs
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addRoundedBoxFromBase(0f, 1.46f, 0f, w, h, 0.08f, WOOD_LIGHT, bevel = 0.025f, snowMask = 0f)
        b.addRoundedBoxFromBase(0f, 1.54f, 0.04f, (w - 0.16f).coerceAtLeast(0.24f), (h - 0.16f).coerceAtLeast(0.24f), 0.04f, Rgba.fromHex(0xCBE6F0), bevel = 0.02f, snowMask = 0f, gloss = 0.92f, matId = Farm3DMaterial.PLAIN)
    }

    private fun buildShowerHeadProp(b: Farm3DMeshBuilder, hs: Float = 1f) {
        val pipeH = 1.62f * hs
        val armY = 0.72f + pipeH - 0.04f
        b.setMaterial(Farm3DMaterial.METAL)
        b.addCylinder(0f, 0.72f, 0f, 0.036f, 0.036f, pipeH, METAL, 10, gloss = 0.85f)
        b.addRoundedBoxFromBase(0f, armY, 0.18f, 0.06f, 0.06f, 0.36f, METAL, bevel = 0.02f, snowMask = 0f, gloss = 0.85f)
        b.addCone(0f, armY - 0.12f, 0.36f, 0.16f, 0.12f, METAL.shade(1.1f), 12, gloss = 0.85f)
    }

    private fun buildTowelShelfProp(b: Farm3DMeshBuilder, ws: Float = 1f, hs: Float = 1f) {
        val w = 0.95f * ws
        val shelfY = 1.38f
        val hasUpperTier = hs >= 1.28f
        val towelCount = (w / 0.42f).roundToInt().coerceIn(2, 8)
        val step = w / towelCount
        val towelH = if (hasUpperTier) 0.22f else 0.28f * hs.coerceIn(0.75f, 1.35f)
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addRoundedBoxFromBase(0f, shelfY, 0f, w, 0.06f, 0.34f, WOOD_LIGHT, bevel = 0.02f, snowMask = 0f)
        for (i in 0 until towelCount) {
            val tx = -w * 0.5f + step * (i + 0.5f)
            val col = if (i % 2 == 0) CREAM else Rgba.fromHex(0x88B8C8)
            b.addCylinder(tx, shelfY + 0.06f, 0.02f, 0.10f, 0.10f, towelH, col, 10, matId = Farm3DMaterial.FABRIC)
        }
        if (hasUpperTier) {
            val upperY = shelfY + 0.30f
            b.setMaterial(Farm3DMaterial.WOOD)
            b.addRoundedBoxFromBase(0f, upperY, 0f, w, 0.05f, 0.32f, WOOD_LIGHT, bevel = 0.02f, snowMask = 0f)
            for (i in 0 until towelCount) {
                val tx = -w * 0.5f + step * (i + 0.5f)
                val col = if (i % 2 == 0) Rgba.fromHex(0x88B8C8) else CREAM
                b.addCylinder(tx, upperY + 0.05f, 0.02f, 0.095f, 0.095f, 0.20f, col, 10, matId = Farm3DMaterial.FABRIC)
            }
        }
    }

    private fun buildTvScreenDynamic(
        b: Farm3DMeshBuilder,
        lvl: Int,
        tvOn: Boolean,
        t: Float,
        ws: Float = 1f,
        hs: Float = 1f,
        @Suppress("UNUSED_PARAMETER") ds: Float = 1f
    ) {
        val sw = (1.28f + (lvl - 1) * 0.34f) * ws
        val sh = (0.80f + (lvl - 1) * 0.16f) * hs
        val cabTopY = 0.12f + 0.46f * hs
        val scrW = (sw - 0.10f).coerceAtLeast(0.45f)
        val scrH = (sh - 0.10f).coerceAtLeast(0.30f)
        val baseY = cabTopY + 0.19f
        val ledY = cabTopY + 0.162f
        b.setMaterial(Farm3DMaterial.PLAIN)
        if (!tvOn) {
            // Pure glossy black screen when TV is off + subtle red standby LED
            b.addBoxFromBase(0f, baseY, 0.026f, scrW, scrH, 0.016f, Rgba.fromHex(0x0B0E12), snowMask = 0f, gloss = 0.82f)
            b.addEllipsoid(sw * 0.42f, ledY, 0.024f, 0.014f, 0.014f, 0.012f, Rgba.fromHex(0x8C2B2B), 4, 6)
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
        b.addEllipsoid(sw * 0.42f, ledY, 0.024f, 0.014f, 0.014f, 0.012f, Rgba.fromHex(0x5CE38C), 4, 6)
    }

    private fun buildRetroFridgeProp(
        b: Farm3DMeshBuilder,
        storedMeals: List<com.example.data.model.ServedMeal> = emptyList(),
        ws: Float = 1f,
        hs: Float = 1f,
        ds: Float = 1f
    ) {
        val retroMint = Rgba.fromHex(0x8ECAB6)
        val w = 0.86f * ws
        val h = 1.98f * hs
        val d = 0.68f * ds
        val backZ = -0.10f * ds
        val cheekZ = backZ + d * 0.5f - 0.06f
        val innerW = (w - 0.14f).coerceAtLeast(0.32f)
        val innerH = (h - 0.22f).coerceAtLeast(0.70f)
        val wallT = 0.06f
        b.setMaterial(Farm3DMaterial.METAL)
        // Outer shell with recessed lit interior visible when hinged door opens
        b.addRoundedBoxFromBase(0f, 0f, backZ, w, h, d, retroMint, bevel = 0.04f, snowMask = 0f, gloss = 0.42f)
        // Side cheeks
        b.addBoxFromBase(-w * 0.5f + wallT * 0.5f, 0.06f, cheekZ, wallT, h - 0.12f, 0.26f, retroMint.shade(0.95f), snowMask = 0f)
        b.addBoxFromBase(w * 0.5f - wallT * 0.5f, 0.06f, cheekZ, wallT, h - 0.12f, 0.26f, retroMint.shade(0.95f), snowMask = 0f)
        b.addBoxFromBase(0f, 0.06f, cheekZ, w - 0.04f, 0.06f, 0.26f, retroMint.shade(0.95f), snowMask = 0f)
        b.addBoxFromBase(0f, h - 0.10f, cheekZ, w - 0.04f, 0.06f, 0.26f, retroMint.shade(0.95f), snowMask = 0f)
        // Warm illuminated interior back wall + repeated shelves
        b.setMaterial(Farm3DMaterial.PLAIN)
        val innerZ = cheekZ + 0.05f
        val shelfZ = cheekZ + 0.12f
        b.addBoxFromBase(0f, 0.12f, innerZ, innerW, innerH, 0.04f, Rgba.fromHex(0xFFF9EC), snowMask = 0f)
        val shelfCount = (innerH / 0.52f).roundToInt().coerceIn(2, 6)
        val shelfStep = innerH / (shelfCount + 1)
        for (i in 1..shelfCount) {
            val sy = 0.12f + shelfStep * i
            b.addBoxFromBase(0f, sy, shelfZ, innerW, 0.03f, 0.22f, Rgba.fromHex(0xD8EEF2), snowMask = 0f, gloss = 0.7f)
        }
        // Default milk carton & berry jar inside
        val midShelfY = 0.12f + shelfStep * (shelfCount / 2 + 1) + 0.03f
        b.addBoxFromBase(-innerW * 0.28f, midShelfY, shelfZ + 0.01f, 0.12f, 0.26f, 0.10f, Rgba.fromHex(0xFAF8F2), snowMask = 0f)
        b.addCylinder(innerW * 0.25f, midShelfY, shelfZ + 0.01f, 0.07f, 0.07f, 0.16f, Rgba.fromHex(0xD65858), 8, gloss = 0.65f)
        // Any stored served meals appear as covered plates inside the fridge!
        storedMeals.take(3).forEachIndexed { idx, _ ->
            val slotShelf = (idx.coerceAtMost(shelfCount - 1)) + 1
            val my = 0.12f + shelfStep * slotShelf + 0.03f
            val mx = if (idx == 2) innerW * 0.22f else if (idx == 0) -innerW * 0.18f else 0f
            b.addCylinder(mx, my, shelfZ + 0.01f, 0.14f, 0.15f, 0.04f, PORCELAIN, 10)
            b.addEllipsoid(mx, my + 0.06f, shelfZ + 0.01f, 0.11f, 0.055f, 0.11f, Rgba.fromHex(0xE89B4E), 4, 8)
        }
    }

    private fun buildRetroFridgeDoorDynamic(
        b: Farm3DMeshBuilder,
        openProgress: Float,
        ws: Float = 1f,
        hs: Float = 1f,
        ds: Float = 1f
    ) {
        val retroMint = Rgba.fromHex(0x8ECAB6)
        val w = 0.86f * ws
        val h = 1.98f * hs
        val backZ = -0.10f * ds
        val doorZ = backZ + 0.68f * ds * 0.5f + 0.15f
        val doorW = (w - 0.02f).coerceAtLeast(0.42f)
        val doorH = (h - 0.08f).coerceAtLeast(0.85f)
        val openDeg = openProgress.coerceIn(0f, 1f) * 98f
        b.setMaterial(Farm3DMaterial.METAL)
        b.push()
        b.translate(-doorW * 0.5f, 0f, doorZ)
        b.rotateY(-openDeg)
        b.addRoundedBoxFromBase(doorW * 0.5f, 0.04f, 0.05f, doorW, doorH, 0.09f, retroMint.shade(1.02f), bevel = 0.03f, snowMask = 0f, gloss = 0.45f)
        b.addBoxFromBase(doorW * 0.5f, doorH * 0.64f, 0.10f, doorW - 0.04f, 0.04f, 0.03f, METAL, snowMask = 0f, gloss = 0.78f, matId = Farm3DMaterial.METAL_POLISHED)
        b.addBoxFromBase(doorW - 0.14f, doorH * 0.73f, 0.11f, 0.05f, 0.28f, 0.07f, METAL, snowMask = 0f, gloss = 0.78f, matId = Farm3DMaterial.METAL_POLISHED)
        b.addBoxFromBase(doorW - 0.14f, doorH * 0.42f, 0.11f, 0.05f, 0.36f, 0.07f, METAL, snowMask = 0f, gloss = 0.78f, matId = Farm3DMaterial.METAL_POLISHED)
        b.pop()
    }

    private fun buildCurtainProp(b: Farm3DMeshBuilder, customSpec: String, ws: Float = 1f, hs: Float = 1f) {
        val rodLen = 1.72f * ws
        val rodY = 0.98f + 1.44f * hs
        // Wooden curtain rod + decorative brass finials mounted across window top
        b.setMaterial(Farm3DMaterial.WOOD)
        b.push()
        b.translate(0f, rodY, 0.06f)
        b.rotateZ(90f)
        b.addCylinder(0f, -rodLen * 0.5f, 0f, 0.028f, 0.028f, rodLen, WOOD_DARK, 8)
        b.pop()
        b.setMaterial(Farm3DMaterial.METAL)
        b.addEllipsoid(-rodLen * 0.5f - 0.02f, rodY, 0.06f, 0.05f, 0.05f, 0.05f, GOLD, 5, 8)
        b.addEllipsoid(rodLen * 0.5f + 0.02f, rodY, 0.06f, 0.05f, 0.05f, 0.05f, GOLD, 5, 8)
    }

    private fun buildCurtainDrapesDynamic(
        b: Farm3DMeshBuilder,
        openProgress: Float,
        customSpec: String,
        ws: Float = 1f,
        hs: Float = 1f
    ) {
        val open = openProgress.coerceIn(0f, 1f)
        val totalSpan = 1.60f * ws
        val drapeH = 1.44f * hs
        val panelW = ((totalSpan * 0.50f) * (1f - open * 0.62f)).coerceAtLeast(0.18f)
        val leftX = -totalSpan * 0.5f + panelW * 0.5f
        val rightX = totalSpan * 0.5f - panelW * 0.5f
        val rawMatId = com.example.data.model.ModelCustomSpec.decode(customSpec)
            .materials[com.example.data.model.MaterialRegion.FABRIC.id]
        val resolvedFinish = com.example.data.model.MaterialFinishCatalog.resolve(rawMatId)
            ?.takeIf { it.family == com.example.data.model.MaterialFamily.FABRIC }
        val fabricC = resolvedFinish?.let { Rgba.fromHex(it.hexColor) } ?: Rgba.fromHex(0xE8D8C3L)
        val fabricMat = resolvedFinish?.let { Farm3DMaterial.fromSurfaceKind(it.surfaceKind) } ?: Farm3DMaterial.FABRIC
        val fabricGloss = resolvedFinish?.gloss ?: 0.04f
        val pleatCount = (panelW / 0.14f).roundToInt().coerceIn(2, 14)
        val pleatStep = panelW / pleatCount
        b.setMaterial(fabricMat)
        for (side in intArrayOf(-1, 1)) {
            val panelCenter = if (side < 0) leftX else rightX
            val panelStart = panelCenter - panelW * 0.5f
            for (i in 0 until pleatCount) {
                val px = panelStart + pleatStep * (i + 0.5f)
                val pz = 0.08f + if (i % 2 == 0) 0.014f else -0.012f
                val pCol = if (i % 2 == 0) fabricC.shade(1.03f) else fabricC.shade(0.92f)
                b.addRoundedBoxFromBase(px, 0.98f, pz, (pleatStep * 0.95f).coerceAtLeast(0.06f), drapeH, 0.055f, pCol, bevel = 0.014f, snowMask = 0f, gloss = fabricGloss)
            }
        }
        // Tie-back ribbons when drawn open
        if (open > 0.4f) {
            val tieY = 0.98f + drapeH * 0.30f
            b.addBoxFromBase(leftX, tieY, 0.115f, panelW + 0.02f, 0.06f, 0.03f, GOLD, snowMask = 0f, matId = Farm3DMaterial.METAL, gloss = 0.65f)
            b.addBoxFromBase(rightX, tieY, 0.115f, panelW + 0.02f, 0.06f, 0.03f, GOLD, snowMask = 0f, matId = Farm3DMaterial.METAL, gloss = 0.65f)
        }
    }

    private fun buildDiningTableProp(
        b: Farm3DMeshBuilder,
        meals: List<com.example.data.model.ServedMeal>,
        ws: Float = 1f,
        ds: Float = 1f,
        ls: Float = 1f
    ) {
        val w = 1.88f * ws
        val d = 1.04f * ds
        val legH = 0.74f * ls
        val topY = legH - 0.02f
        val lxOff = (w * 0.5f - 0.16f).coerceAtLeast(0.24f)
        val lzOff = (d * 0.5f - 0.14f).coerceAtLeast(0.20f)
        b.setMaterial(Farm3DMaterial.WOOD)
        val legXs = if (w >= 2.65f) listOf(-lxOff, 0f, lxOff) else listOf(-lxOff, lxOff)
        for (lx in legXs) {
            for (lz in listOf(-lzOff, lzOff)) {
                b.addBoxFromBase(lx, 0f, lz, 0.09f, legH, 0.09f, WOOD_DARK, snowMask = 0f)
            }
        }
        b.addRoundedBoxFromBase(0f, topY, 0f, w, 0.09f, d, WOOD_LIGHT, bevel = 0.025f, snowMask = 0f)
        // Soft linen table runner & small vase
        b.setMaterial(Farm3DMaterial.FABRIC)
        b.addBoxFromBase(0f, topY + 0.092f, 0f, (w - 0.16f).coerceAtLeast(0.30f), 0.012f, 0.34f.coerceAtMost(d * 0.55f), CREAM, snowMask = 0f)
        b.addCylinder(0f, topY + 0.10f, 0f, 0.055f, 0.075f, 0.16f, TERRA, 8, matId = Farm3DMaterial.CERAMIC)
        b.addStylizedCluster(0f, topY + 0.30f, 0f, 0.095f, 0.07f, 0.095f, LEAF, segments = 6, snowMask = 0f, matId = Farm3DMaterial.FOLIAGE)
        meals.take(4).forEachIndexed { i, _ ->
            val mx = if (i % 2 == 0) -w * 0.25f else w * 0.25f
            val mz = if (i < 2) -d * 0.22f else d * 0.22f
            buildServedDish(b, mx, topY + 0.105f, mz)
        }
    }

    private fun buildKitchenBarProp(
        b: Farm3DMeshBuilder,
        meals: List<com.example.data.model.ServedMeal>,
        ws: Float = 1f,
        hs: Float = 1f,
        ds: Float = 1f,
        kitchenSpec: com.example.data.model.KitchenCustomSpec = com.example.data.model.KitchenCustomSpec.EMPTY
    ) {
        val w = 2.12f * ws
        val baseH = 0.94f * hs
        val topD = 0.78f * ds
        val baseD = (topD - 0.22f).coerceAtLeast(0.34f)
        // American kitchen island bar with stone top & individually customizable bar stools
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addRoundedBoxFromBase(0f, 0f, -0.08f * ds, (w - 0.08f).coerceAtLeast(0.65f), baseH, baseD, Rgba.fromHex(0xF0E6D6), bevel = 0.025f, snowMask = 0f)
        b.setMaterial(Farm3DMaterial.STONE)
        b.addRoundedBoxFromBase(0f, baseH, 0f, w, 0.09f, topD, Rgba.fromHex(0xDDD7CC), bevel = 0.025f, snowMask = 0f, gloss = 0.58f)
        val stools = com.example.data.model.ModularKitchenRules.resolveBarStools(kitchenSpec, w)
        val stoolH = (baseH - 0.28f).coerceAtLeast(0.34f)
        val stoolZ = topD * 0.49f
        val halfSpan = (w * 0.5f - 0.24f).coerceAtLeast(0.30f)
        for (st in stools) {
            val sx = st.offsetX.coerceIn(-halfSpan, halfSpan)
            when (st.style) {
                com.example.data.model.BarStoolStyle.INDUSTRIAL_METAL -> {
                    b.setMaterial(Farm3DMaterial.METAL)
                    b.addCylinder(sx, 0f, stoolZ, 0.14f, 0.16f, stoolH, Rgba.fromHex(0x40464D), 8, gloss = 0.65f)
                    b.addCylinder(sx, stoolH, stoolZ, 0.19f, 0.19f, 0.055f, Rgba.fromHex(0x2F343A), 12, gloss = 0.62f)
                }
                com.example.data.model.BarStoolStyle.PADDED_BACK -> {
                    b.setMaterial(Farm3DMaterial.WOOD)
                    b.addCylinder(sx, 0f, stoolZ, 0.15f, 0.18f, stoolH, WOOD_DARK, 8)
                    b.setMaterial(Farm3DMaterial.FABRIC)
                    b.addCylinder(sx, stoolH, stoolZ, 0.21f, 0.21f, 0.07f, Rgba.fromHex(0xC8B6A1), 12)
                    b.addRoundedBoxFromBase(sx, stoolH + 0.06f, stoolZ + 0.18f, 0.36f, 0.28f, 0.06f, Rgba.fromHex(0xBFA992), bevel = 0.02f)
                }
                com.example.data.model.BarStoolStyle.SAGE_CUSHION -> {
                    b.setMaterial(Farm3DMaterial.WOOD)
                    b.addCylinder(sx, 0f, stoolZ, 0.16f, 0.18f, stoolH, WOOD_DARK, 8)
                    b.setMaterial(Farm3DMaterial.FABRIC)
                    b.addCylinder(sx, stoolH, stoolZ, 0.21f, 0.21f, 0.075f, Rgba.fromHex(0x7DA086), 12)
                }
                com.example.data.model.BarStoolStyle.WOOD_ROUND -> {
                    b.setMaterial(Farm3DMaterial.WOOD)
                    b.addCylinder(sx, 0f, stoolZ, 0.16f, 0.18f, stoolH, WOOD_DARK, 8)
                    b.addCylinder(sx, stoolH, stoolZ, 0.20f, 0.20f, 0.06f, WOOD_LIGHT, 12)
                }
            }
        }
        meals.take(3).forEachIndexed { i, _ ->
            val mx = (i - 1) * (w * 0.26f)
            buildServedDish(b, mx, baseH + 0.095f, -0.04f * ds)
        }
    }

    private fun buildServedDish(b: Farm3DMeshBuilder, x: Float, y: Float, z: Float) {
        b.setMaterial(Farm3DMaterial.CERAMIC)
        b.addCylinder(x, y, z, 0.14f, 0.16f, 0.035f, PORCELAIN, 12, gloss = 0.7f)
        b.setMaterial(Farm3DMaterial.PLAIN)
        b.addEllipsoid(x, y + 0.065f, z, 0.11f, 0.055f, 0.11f, Rgba.fromHex(0xDF8E42), 5, 8)
        b.addEllipsoid(x - 0.03f, y + 0.09f, z + 0.02f, 0.03f, 0.025f, 0.03f, Rgba.fromHex(0x63A658), 4, 6)
    }

    private fun buildReadyMealBadge(
        b: Farm3DMeshBuilder,
        lvl: Int,
        t: Float,
        ws: Float = 1f,
        hs: Float = 1f,
        kitchenSpec: com.example.data.model.KitchenCustomSpec = com.example.data.model.KitchenCustomSpec.EMPTY
    ) {
        val bob = sin(t * 4.0f) * 0.05f
        val y = 0.88f * hs + 0.78f + bob
        val appliances = com.example.data.model.ModularKitchenRules.resolveCounterAppliances(kitchenSpec, lvl, ws)
        val stoveX = appliances.firstOrNull { it.kind == com.example.data.model.KitchenApplianceKind.STOVE }?.offsetX ?: 0f
        b.setMaterial(Farm3DMaterial.PLAIN)
        // Single glowing round orb directly above the stove burners (aligned with the interactive Compose orb)
        b.addEllipsoid(stoveX, y, 0.06f, 0.13f, 0.13f, 0.13f, Rgba.fromHex(0xFFD55A), 8, 14, gloss = 0.85f)
    }

    private fun buildUpperCabinetProp(b: Farm3DMeshBuilder, ws: Float = 1f, hs: Float = 1f, ds: Float = 1f) {
        val w = 1.32f * ws
        val h = 0.78f * hs
        val d = 0.42f * ds
        val doorCount = (w / 0.66f).roundToInt().coerceIn(2, 5)
        val doorStep = w / doorCount
        val frontZ = d * 0.5f + 0.01f
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addRoundedBoxFromBase(0f, 1.78f, 0f, w, h, d, WOOD_LIGHT, bevel = 0.02f, snowMask = 0f)
        for (i in 1 until doorCount) {
            val sx = -w * 0.5f + doorStep * i
            b.addBoxFromBase(sx, 1.80f, frontZ, 0.04f, (h - 0.04f).coerceAtLeast(0.20f), 0.03f, WOOD_DARK, snowMask = 0f)
        }
        for (i in 0 until doorCount) {
            val hx = -w * 0.5f + doorStep * (i + 0.5f)
            b.addBoxFromBase(hx, 1.92f, frontZ + 0.01f, 0.04f, 0.14f.coerceAtMost(h * 0.35f), 0.03f, GOLD, snowMask = 0f, matId = Farm3DMaterial.METAL)
        }
    }

    private fun buildRangeHoodProp(b: Farm3DMeshBuilder, ws: Float = 1f, hs: Float = 1f, ds: Float = 1f) {
        val w = 0.78f * ws
        val d = 0.56f * ds
        val flueH = 0.65f * hs
        b.setMaterial(Farm3DMaterial.METAL)
        b.addRoundedBoxFromBase(0f, 1.88f, 0f, w, 0.28f, d, METAL, bevel = 0.02f, snowMask = 0f, gloss = 0.70f)
        b.addBoxFromBase(0f, 2.16f, -d * 0.16f, (w * 0.46f).coerceAtLeast(0.26f), flueH, (d * 0.60f).coerceAtLeast(0.24f), METAL.shade(0.92f), snowMask = 0f, gloss = 0.70f)
    }

    private fun buildBookshelfProp(b: Farm3DMeshBuilder, ws: Float = 1f, hs: Float = 1f, ds: Float = 1f) {
        val w = 0.92f * ws
        val h = 1.85f * hs
        val d = 0.46f * ds
        val innerW = (w - 0.08f).coerceAtLeast(0.32f)
        val shelfCount = (h / 0.46f).roundToInt().coerceIn(2, 7)
        val stepY = h / (shelfCount + 1)
        val bookColors = listOf(Rgba.fromHex(0xC25E4A), Rgba.fromHex(0x527B65), Rgba.fromHex(0xDFB452), Rgba.fromHex(0x5D7CA6))
        val bookCols = (innerW / 0.20f).roundToInt().coerceIn(2, 10)
        val bStep = innerW / bookCols
        b.setMaterial(Farm3DMaterial.WOOD)
        b.addRoundedBoxFromBase(0f, 0f, 0f, w, h, d, WOOD_DARK, bevel = 0.02f, snowMask = 0f)
        for (sIdx in 1..shelfCount) {
            val sy = stepY * sIdx
            b.addBoxFromBase(0f, sy, d * 0.15f, innerW, 0.05f, (d - 0.08f).coerceAtLeast(0.18f), WOOD_LIGHT, snowMask = 0f)
            for (bi in 0 until bookCols) {
                val bx = -innerW * 0.5f + bStep * (bi + 0.5f)
                val bh = (stepY - 0.14f).coerceIn(0.16f, 0.30f) - (if ((bi + sIdx) % 3 == 1) 0.04f else 0f)
                b.addBoxFromBase(bx, sy + 0.05f, d * 0.19f, 0.12f.coerceAtMost(bStep * 0.80f), bh, (d * 0.48f).coerceAtLeast(0.16f), bookColors[(bi + sIdx) % bookColors.size], snowMask = 0f, matId = Farm3DMaterial.PLAIN)
            }
        }
    }

    private fun buildKitchenChair(b: Farm3DMeshBuilder, ws: Float = 1f, ds: Float = 1f, ls: Float = 1f) {
        val seatW = 0.50f * ws
        val seatD = 0.50f * ds
        val legH = 0.46f * ls
        val lxOff = (seatW * 0.5f - 0.05f).coerceAtLeast(0.12f)
        val lzOff = (seatD * 0.5f - 0.05f).coerceAtLeast(0.12f)
        b.setMaterial(Farm3DMaterial.WOOD)
        // Four sturdy wooden legs (fixed cross section!)
        for (lx in listOf(-lxOff, lxOff)) {
            for (lz in listOf(-lzOff, lzOff)) {
                b.addBoxFromBase(lx, 0f, lz, 0.07f, legH, 0.07f, WOOD_DARK, snowMask = 0f)
            }
        }
        // Cross stretchers
        val strY = legH * 0.35f
        b.addBoxFromBase(0f, strY, -lzOff, lxOff * 1.85f, 0.04f, 0.04f, WOOD_DARK, snowMask = 0f)
        b.addBoxFromBase(0f, strY, lzOff, lxOff * 1.85f, 0.04f, 0.04f, WOOD_DARK, snowMask = 0f)
        b.addBoxFromBase(-lxOff, strY, 0f, 0.04f, 0.04f, lzOff * 1.85f, WOOD_DARK, snowMask = 0f)
        b.addBoxFromBase(lxOff, strY, 0f, 0.04f, 0.04f, lzOff * 1.85f, WOOD_DARK, snowMask = 0f)
        // Seat plank + soft cream cushion
        b.addRoundedBoxFromBase(0f, legH, 0f, seatW, 0.06f, seatD, WOOD_LIGHT, bevel = 0.02f, snowMask = 0f)
        b.addRoundedBoxFromBase(0f, legH + 0.06f, 0.02f, (seatW - 0.08f).coerceAtLeast(0.24f), 0.04f, (seatD - 0.08f).coerceAtLeast(0.24f), Rgba.fromHex(0xE8DEC8), bevel = 0.015f, snowMask = 0f, matId = Farm3DMaterial.FABRIC)
        // Backrest posts + horizontal slats (at -Z so avatar faces +Z when seated)
        b.addBoxFromBase(-lxOff, legH + 0.06f, -lzOff - 0.01f, 0.065f, 0.56f, 0.065f, WOOD_DARK, snowMask = 0f)
        b.addBoxFromBase(lxOff, legH + 0.06f, -lzOff - 0.01f, 0.065f, 0.56f, 0.065f, WOOD_DARK, snowMask = 0f)
        b.addRoundedBoxFromBase(0f, legH + 0.50f, -lzOff - 0.01f, (seatW - 0.02f).coerceAtLeast(0.28f), 0.12f, 0.055f, WOOD_LIGHT, bevel = 0.015f, snowMask = 0f)
        b.addBoxFromBase(0f, legH + 0.26f, -lzOff - 0.01f, (seatW - 0.12f).coerceAtLeast(0.22f), 0.07f, 0.045f, WOOD_LIGHT, snowMask = 0f)
    }

    private fun buildLightSwitch(b: Farm3DMeshBuilder, lightsOn: Boolean) {
        // Wall-mounted ivory faceplate (easy to spot & tap at chest height)
        b.setMaterial(Farm3DMaterial.PLASTIC)
        b.addRoundedBoxFromBase(0f, 1.18f, 0.04f, 0.32f, 0.44f, 0.08f, CREAM, bevel = 0.02f, snowMask = 0f, gloss = 0.45f)
        b.addRoundedBoxFromBase(0f, 1.24f, 0.09f, 0.24f, 0.32f, 0.04f, Rgba.fromHex(0xD8D0BE), bevel = 0.01f, snowMask = 0f, gloss = 0.30f)
        // Rocker paddle tilted up (ON) or down (OFF)
        val paddleY = if (lightsOn) 1.38f else 1.26f
        val paddleColor = if (lightsOn) Rgba.fromHex(0xFFF6D6) else Rgba.fromHex(0xB8B0A0)
        b.addRoundedBoxFromBase(0f, paddleY, 0.115f, 0.14f, 0.14f, 0.06f, paddleColor, bevel = 0.015f, snowMask = 0f, gloss = 0.55f)
        // Subtle indicator LED dot (warm amber when ON, dark slate when OFF)
        val ledColor = if (lightsOn) Rgba.fromHex(0xFFD14E) else Rgba.fromHex(0x5B5E63)
        b.addBoxFromBase(0f, 1.54f, 0.095f, 0.05f, 0.05f, 0.03f, ledColor, snowMask = 0f, gloss = if (lightsOn) 0.9f else 0.1f, matId = Farm3DMaterial.PLAIN)
    }

    /** Straight wooden staircase ascending from +Z (floor 1) toward -Z (floor 2 landing). */
    private fun buildStraightStairs(b: Farm3DMeshBuilder, ws: Float = 1f, ds: Float = 1f, totalH: Float = Farm3DWorld.WALL_HEIGHT) {
        val totalW = 1.08f * ws
        val totalRun = 3.10f * ds
        val stepCount = (kotlin.math.round(totalH / 0.27f)).toInt().coerceIn(8, 18)
        val stepH = totalH / stepCount
        val stepD = totalRun / stepCount
        val zFront = totalRun * 0.5f

        b.setMaterial(Farm3DMaterial.WOOD)
        // Stepped treads + closed wooden risers
        for (i in 0 until stepCount) {
            val zCenter = zFront - (i + 0.5f) * stepD
            val treadBaseY = i * stepH
            val riserTopY = (i + 1) * stepH
            // Riser / solid underside step block (every step supported cleanly)
            b.addBoxFromBase(0f, 0f, zCenter, totalW - 0.10f, treadBaseY + stepH * 0.72f, stepD * 0.96f, WOOD_DARK.shade(0.95f), snowMask = 0f)
            // Rounded warm oak tread overhang
            b.addRoundedBoxFromBase(0f, riserTopY - 0.075f, zCenter + 0.02f, totalW, 0.075f, stepD + 0.05f, WOOD_LIGHT, bevel = 0.015f, snowMask = 0f)
        }
        // Left & right angled timber stringers built with stepped beams
        val sideX = totalW * 0.5f - 0.045f
        for (side in floatArrayOf(-sideX, sideX)) {
            val railHeight = 0.90f
            // Bottom and top newel posts
            b.addRoundedBoxFromBase(side, 0f, zFront - 0.05f, 0.11f, railHeight + 0.18f, 0.11f, WOOD_DARK, bevel = 0.02f, snowMask = 0f)
            b.addRoundedBoxFromBase(side, 0f, -zFront + 0.05f, 0.11f, totalH + railHeight + 0.10f, 0.11f, WOOD_DARK, bevel = 0.02f, snowMask = 0f)
            // Cap finials
            b.addEllipsoid(side, railHeight + 0.21f, zFront - 0.05f, 0.075f, 0.06f, 0.075f, GOLD, 4, 8, gloss = 0.5f, matId = Farm3DMaterial.METAL)
            b.addEllipsoid(side, totalH + railHeight + 0.13f, -zFront + 0.05f, 0.075f, 0.06f, 0.075f, GOLD, 4, 8, gloss = 0.5f, matId = Farm3DMaterial.METAL)
            // Vertical balusters + sloped handrail segments
            for (i in 0 until stepCount) {
                val zMid = zFront - (i + 0.5f) * stepD
                val yMid = (i + 1) * stepH
                if (i % 2 == 1) {
                    b.addBoxFromBase(side, yMid, zMid, 0.045f, railHeight, 0.045f, CREAM.shade(0.92f), snowMask = 0f, matId = Farm3DMaterial.PAINTED_WOOD)
                }
                b.addRoundedBoxFromBase(side, yMid + railHeight - 0.05f, zMid, 0.085f, 0.08f, stepD + 0.06f, WOOD_DARK, bevel = 0.015f, snowMask = 0f)
            }
        }
        // Subtle brass nose trim on bottom and top steps for instant visual readability
        b.addBoxFromBase(0f, stepH - 0.01f, zFront - 0.01f, totalW - 0.06f, 0.02f, 0.04f, GOLD, snowMask = 0f, matId = Farm3DMaterial.METAL)
        b.addBoxFromBase(0f, totalH - 0.01f, -zFront + 0.02f, totalW - 0.06f, 0.02f, 0.04f, GOLD, snowMask = 0f, matId = Farm3DMaterial.METAL)
    }

    /** U-turn switchback wooden stairs: ascends half floor toward back landing, turns 180 degrees, and returns forward to Floor 2. */
    private fun buildUTurnStairs(b: Farm3DMeshBuilder, ws: Float = 1f, ds: Float = 1f, totalH: Float = Farm3DWorld.WALL_HEIGHT) {
        val totalW = 1.54f * ws
        val totalRun = 2.30f * ds
        val halfH = totalH * 0.5f
        val landingD = (totalRun * 0.33f).coerceIn(0.62f, 0.90f)
        val slopedRun = totalRun - landingD
        val flightGap = 0.08f * ws
        val flightW = (totalW - flightGap) * 0.5f
        val leftX = -(flightW + flightGap) * 0.5f
        val rightX = +(flightW + flightGap) * 0.5f
        val zFront = totalRun * 0.5f
        val zLandingFront = -zFront + landingD
        val zLandingMid = -zFront + landingD * 0.5f
        val stepsPerFlight = 6
        val stepH = halfH / stepsPerFlight
        val stepD = slopedRun / stepsPerFlight
        val railHeight = 0.88f

        b.setMaterial(Farm3DMaterial.WOOD)
        // Lower Flight 1 (left side, rising from front +Z toward back -Z landing: 0 -> 0.5H)
        for (i in 0 until stepsPerFlight) {
            val zCenter = zFront - (i + 0.5f) * stepD
            val riserTopY = (i + 1) * stepH
            b.addBoxFromBase(leftX, 0f, zCenter, flightW - 0.08f, riserTopY - 0.04f, stepD * 0.95f, WOOD_DARK.shade(0.95f), snowMask = 0f)
            b.addRoundedBoxFromBase(leftX, riserTopY - 0.075f, zCenter + 0.015f, flightW, 0.075f, stepD + 0.04f, WOOD_LIGHT, bevel = 0.015f, snowMask = 0f)
        }
        // Back Half-Landing Platform at y = 0.5H (full width, supports turn)
        b.addRoundedBoxFromBase(0f, halfH - 0.14f, zLandingMid, totalW + 0.02f, 0.14f, landingD + 0.02f, WOOD_LIGHT.shade(0.96f), bevel = 0.018f, snowMask = 0f)
        b.addBoxFromBase(0f, halfH - 0.22f, zLandingMid, totalW - 0.06f, 0.08f, landingD - 0.04f, WOOD_DARK, snowMask = 0f)
        for (px in floatArrayOf(-totalW * 0.5f + 0.06f, totalW * 0.5f - 0.06f)) {
            b.addRoundedBoxFromBase(px, 0f, -zFront + 0.06f, 0.11f, halfH + railHeight + 0.06f, 0.11f, WOOD_DARK, bevel = 0.02f, snowMask = 0f)
            b.addEllipsoid(px, halfH + railHeight + 0.09f, -zFront + 0.06f, 0.065f, 0.055f, 0.065f, GOLD, 4, 8, gloss = 0.5f, matId = Farm3DMaterial.METAL)
        }
        // Back guard rail along the landing
        b.addBoxFromBase(0f, halfH + railHeight - 0.05f, -zFront + 0.05f, totalW - 0.06f, 0.08f, 0.08f, WOOD_DARK, snowMask = 0f)
        for (bx in floatArrayOf(-0.48f * ws, -0.16f * ws, 0.16f * ws, 0.48f * ws)) {
            b.addBoxFromBase(bx, halfH, -zFront + 0.05f, 0.045f, railHeight - 0.04f, 0.045f, CREAM.shade(0.92f), snowMask = 0f, matId = Farm3DMaterial.PAINTED_WOOD)
        }

        // Upper Flight 2 (right side, rising from back -Z landing toward front +Z exit: 0.5H -> H)
        for (i in 0 until stepsPerFlight) {
            val zCenter = zLandingFront + (i + 0.5f) * stepD
            val riserTopY = halfH + (i + 1) * stepH
            b.addBoxFromBase(rightX, halfH * 0.5f, zCenter, flightW - 0.08f, riserTopY - halfH * 0.5f - 0.04f, stepD * 0.95f, WOOD_DARK.shade(0.92f), snowMask = 0f)
            b.addRoundedBoxFromBase(rightX, riserTopY - 0.075f, zCenter - 0.015f, flightW, 0.075f, stepD + 0.04f, WOOD_LIGHT, bevel = 0.015f, snowMask = 0f)
        }

        // Outer newel posts & angled handrails + central dividing newel & rail
        val leftOuterX = -totalW * 0.5f + 0.045f
        val rightOuterX = totalW * 0.5f - 0.045f
        b.addRoundedBoxFromBase(leftOuterX, 0f, zFront - 0.05f, 0.10f, railHeight + 0.16f, 0.10f, WOOD_DARK, bevel = 0.02f, snowMask = 0f)
        b.addEllipsoid(leftOuterX, railHeight + 0.19f, zFront - 0.05f, 0.065f, 0.055f, 0.065f, GOLD, 4, 8, gloss = 0.5f, matId = Farm3DMaterial.METAL)
        b.addRoundedBoxFromBase(rightOuterX, 0f, zFront - 0.05f, 0.10f, totalH + railHeight + 0.10f, 0.10f, WOOD_DARK, bevel = 0.02f, snowMask = 0f)
        b.addEllipsoid(rightOuterX, totalH + railHeight + 0.13f, zFront - 0.05f, 0.065f, 0.055f, 0.065f, GOLD, 4, 8, gloss = 0.5f, matId = Farm3DMaterial.METAL)
        b.addRoundedBoxFromBase(0f, 0f, zFront - 0.05f, 0.09f, totalH + railHeight + 0.06f, 0.09f, WOOD_DARK, bevel = 0.018f, snowMask = 0f)
        b.addRoundedBoxFromBase(0f, 0f, zLandingFront, 0.09f, halfH + railHeight + 0.08f, 0.09f, WOOD_DARK, bevel = 0.018f, snowMask = 0f)

        for (i in 0 until stepsPerFlight) {
            // Left outer balustrade
            val z1 = zFront - (i + 0.5f) * stepD
            val y1 = (i + 1) * stepH
            if (i % 2 == 1) {
                b.addBoxFromBase(leftOuterX, y1, z1, 0.04f, railHeight, 0.04f, CREAM.shade(0.92f), snowMask = 0f, matId = Farm3DMaterial.PAINTED_WOOD)
            }
            b.addRoundedBoxFromBase(leftOuterX, y1 + railHeight - 0.05f, z1, 0.075f, 0.07f, stepD + 0.05f, WOOD_DARK, bevel = 0.014f, snowMask = 0f)

            // Right outer balustrade + inner divider rail
            val z2 = zLandingFront + (i + 0.5f) * stepD
            val y2 = halfH + (i + 1) * stepH
            if (i % 2 == 1) {
                b.addBoxFromBase(rightOuterX, y2, z2, 0.04f, railHeight, 0.04f, CREAM.shade(0.92f), snowMask = 0f, matId = Farm3DMaterial.PAINTED_WOOD)
                b.addBoxFromBase(0f, y2, z2, 0.04f, railHeight, 0.04f, CREAM.shade(0.92f), snowMask = 0f, matId = Farm3DMaterial.PAINTED_WOOD)
            }
            b.addRoundedBoxFromBase(rightOuterX, y2 + railHeight - 0.05f, z2, 0.075f, 0.07f, stepD + 0.05f, WOOD_DARK, bevel = 0.014f, snowMask = 0f)
            b.addRoundedBoxFromBase(0f, y2 + railHeight - 0.05f, z2, 0.07f, 0.065f, stepD + 0.05f, WOOD_DARK, bevel = 0.012f, snowMask = 0f)
        }
        // Subtle brass accents at bottom entry and top Floor-2 exit
        b.addBoxFromBase(leftX, stepH - 0.01f, zFront - 0.01f, flightW - 0.06f, 0.02f, 0.04f, GOLD, snowMask = 0f, matId = Farm3DMaterial.METAL)
        b.addBoxFromBase(rightX, totalH - 0.01f, zFront - 0.01f, flightW - 0.06f, 0.02f, 0.04f, GOLD, snowMask = 0f, matId = Farm3DMaterial.METAL)
    }

    /** Vertical wooden climbable ladder reaching from floor 1 up through a 1x1 floor-2 opening. */
    private fun buildClimbLadder(b: Farm3DMeshBuilder, ws: Float = 1f, storyH: Float = Farm3DWorld.WALL_HEIGHT) {
        val ladderW = 0.68f * ws
        val halfW = ladderW * 0.5f - 0.045f
        val totalH = storyH + 0.62f // Grab rails extend comfortably above floor 2
        val rungCount = (kotlin.math.round(storyH / 0.31f)).toInt().coerceIn(6, 16)
        val rungStep = (storyH - 0.16f) / rungCount

        b.setMaterial(Farm3DMaterial.WOOD)
        // Side rails with subtle rubber/metal floor shoes
        for (side in floatArrayOf(-halfW, halfW)) {
            b.addBoxFromBase(side, 0f, 0f, 0.095f, 0.08f, 0.12f, METAL, snowMask = 0f, matId = Farm3DMaterial.METAL)
            b.addRoundedBoxFromBase(side, 0.06f, 0f, 0.08f, totalH, 0.09f, WOOD_DARK, bevel = 0.018f, snowMask = 0f)
            // Upper steel mounting hook brackets near floor-2 lip
            b.addBoxFromBase(side, storyH - 0.08f, -0.10f, 0.06f, 0.08f, 0.18f, METAL, snowMask = 0f, matId = Farm3DMaterial.METAL)
        }
        // Sturdy rounded wooden rungs
        for (i in 0..rungCount) {
            val ry = 0.30f + i * rungStep
            if (ry > storyH + 0.10f) break
            b.addRoundedBoxFromBase(0f, ry, 0.02f, ladderW - 0.08f, 0.055f, 0.065f, WOOD_LIGHT, bevel = 0.014f, snowMask = 0f)
        }
    }

    /** Cottagecore wooden study desk with drawer, stacked books, notebook, pencil cup, and warm night lamp. */
    private fun buildStudyDesk(
        b: Farm3DMeshBuilder,
        isNight: Boolean,
        ws: Float = 1f,
        ds: Float = 1f,
        ls: Float = 1f
    ) {
        val w = 1.48f * ws
        val d = 0.78f * ds
        val legH = (0.72f * ls).coerceIn(0.45f, 1.05f)
        val topY = legH
        val legOffX = w * 0.5f - 0.11f
        val legOffZ = d * 0.5f - 0.10f

        b.setMaterial(Farm3DMaterial.WOOD)
        for (sx in floatArrayOf(-legOffX, legOffX)) {
            for (sz in floatArrayOf(-legOffZ, legOffZ)) {
                b.addRoundedBoxFromBase(sx, 0f, sz, 0.08f, legH, 0.08f, WOOD_DARK, bevel = 0.014f, snowMask = 0f)
            }
        }
        // Modesty back rail & side drawer box
        b.addBoxFromBase(0f, legH - 0.22f, -legOffZ + 0.02f, w - 0.22f, 0.18f, 0.04f, WOOD_DARK.shade(0.95f), snowMask = 0f)
        b.addRoundedBoxFromBase(0f, legH - 0.16f, 0.02f, w - 0.24f, 0.14f, d - 0.16f, WOOD_LIGHT.shade(0.90f), bevel = 0.012f, snowMask = 0f)
        // Brass drawer pulls
        b.addRoundedBoxFromBase(-w * 0.22f, legH - 0.10f, d * 0.5f - 0.07f, 0.12f, 0.03f, 0.04f, GOLD, bevel = 0.008f, snowMask = 0f, matId = Farm3DMaterial.METAL_POLISHED)
        b.addRoundedBoxFromBase(w * 0.22f, legH - 0.10f, d * 0.5f - 0.07f, 0.12f, 0.03f, 0.04f, GOLD, bevel = 0.008f, snowMask = 0f, matId = Farm3DMaterial.METAL_POLISHED)

        // Beveled tabletop
        b.addRoundedBoxFromBase(0f, topY, 0f, w, 0.06f, d, WOOD_LIGHT, bevel = 0.016f, snowMask = 0f)
        val surfaceY = topY + 0.06f

        // Open cream notebook
        b.addBoxFromBase(-0.08f, surfaceY, 0.08f, 0.38f, 0.018f, 0.28f, CREAM, snowMask = 0f, matId = Farm3DMaterial.FABRIC)
        b.addBoxFromBase(-0.08f, surfaceY + 0.018f, 0.08f, 0.015f, 0.006f, 0.28f, WOOD_DARK.shade(0.85f), snowMask = 0f)

        // Stacked books on right corner
        b.addRoundedBoxFromBase(w * 0.30f, surfaceY, -0.06f, 0.28f, 0.05f, 0.20f, Rgba.fromHex(0x6D8C75), bevel = 0.008f, snowMask = 0f, matId = Farm3DMaterial.FABRIC)
        b.addRoundedBoxFromBase(w * 0.29f, surfaceY + 0.05f, -0.05f, 0.25f, 0.045f, 0.18f, Rgba.fromHex(0xB86D56), bevel = 0.008f, snowMask = 0f, matId = Farm3DMaterial.FABRIC)

        // Ceramic pencil cup
        b.addCylinder(w * 0.20f, surfaceY, -0.22f, 0.052f, 0.048f, 0.11f, CREAM.shade(0.95f), segments = 10, snowMask = 0f, matId = Farm3DMaterial.CERAMIC)

        // Desk lamp on left corner (warm cream/gold shade glows softly at night)
        val lampX = -w * 0.33f
        val lampZ = -0.14f
        b.addCylinder(lampX, surfaceY, lampZ, 0.095f, 0.08f, 0.03f, GOLD, segments = 10, snowMask = 0f, matId = Farm3DMaterial.METAL_MATTE)
        b.addCylinder(lampX, surfaceY + 0.03f, lampZ, 0.018f, 0.015f, 0.34f, GOLD, segments = 8, snowMask = 0f, matId = Farm3DMaterial.METAL_POLISHED)
        val shadeColor = if (isNight) Rgba.fromHex(0xFFE7A3) else CREAM.shade(0.96f)
        b.addCylinder(lampX, surfaceY + 0.31f, lampZ, 0.14f, 0.065f, 0.16f, shadeColor, segments = 12, snowMask = 0f, matId = Farm3DMaterial.FABRIC)
    }

    /** Low quilted sage-green sleep mat with cream top pad, plump pillow, and rolled blanket. */
    private fun buildSleepMat(
        b: Farm3DMeshBuilder,
        ws: Float = 1f,
        ds: Float = 1f
    ) {
        val w = 1.05f * ws
        val d = 1.98f * ds
        val sage = Rgba.fromHex(0x8AA184)
        val sageTrim = Rgba.fromHex(0x6D8368)
        val blanket = Rgba.fromHex(0xC98D72)

        // Outer stitched sage mat base
        b.addRoundedBoxFromBase(0f, 0f, 0f, w, 0.085f, d, sageTrim, bevel = 0.025f, snowMask = 0f, matId = Farm3DMaterial.FABRIC)
        // Quilted softer top cushion
        b.addRoundedBoxFromBase(0f, 0.068f, 0f, w - 0.10f, 0.045f, d - 0.10f, sage, bevel = 0.02f, snowMask = 0f, matId = Farm3DMaterial.FABRIC)
        // Cream plump pillow at head end
        b.addRoundedBoxFromBase(0f, 0.105f, -d * 0.34f, w * 0.68f, 0.115f, 0.38f, CREAM, bevel = 0.04f, snowMask = 0f, matId = Farm3DMaterial.FABRIC)
        // Folded warm terracotta blanket at foot end
        b.addRoundedBoxFromBase(0f, 0.105f, d * 0.25f, w * 0.90f, 0.06f, d * 0.38f, blanket, bevel = 0.022f, snowMask = 0f, matId = Farm3DMaterial.VELVET)
    }
}
