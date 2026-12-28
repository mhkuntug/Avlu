package com.example.ui.farm3d

import com.example.data.model.FarmSeason
import com.example.data.model.DayPhase
import com.example.data.model.REMOVED_FLOOR_STYLE
import kotlin.math.*

internal enum class FarmSoundSurface(val clip: String) {
    DIRT("step_dirt"), GRASS("step_grass"), LEAVES("step_leaves"),
    WET("step_wet"), SNOW("step_snow"), WOOD("step_wood"),
    STONE("step_stone"), CARPET("step_carpet")
}

internal fun soundSurface(
    floor: String?,
    rug: Boolean,
    stonePath: Boolean,
    snow: Float,
    wet: Boolean,
    isLawn: Boolean = false,
    season: FarmSeason = FarmSeason.SPRING
): FarmSoundSurface = when {
    rug -> FarmSoundSurface.CARPET
    floor in setOf("oak", "walnut_floor", "terrace") -> FarmSoundSurface.WOOD
    floor in setOf("concrete", "stone", "bath_tile", "brick", "rock_ground", "flagstone_path") -> FarmSoundSurface.STONE
    floor in setOf("birch_bark_mulch", "pine_bark_mulch", "maple_bark_mulch", "palm_trunk_fiber", "straw_mulch") -> FarmSoundSurface.LEAVES
    floor == "meadow_grass" -> if (snow >= 0.30f) FarmSoundSurface.SNOW else FarmSoundSurface.GRASS
    floor == "garden_soil" -> if (wet) FarmSoundSurface.WET else FarmSoundSurface.DIRT
    snow >= 0.30f && !stonePath || snow >= 0.75f -> FarmSoundSurface.SNOW
    stonePath -> FarmSoundSurface.STONE
    wet -> FarmSoundSurface.WET
    isLawn && season == FarmSeason.AUTUMN -> FarmSoundSurface.LEAVES
    isLawn -> FarmSoundSurface.GRASS
    else -> FarmSoundSurface.DIRT
}

internal fun ambientClip(weather: String, night: Boolean, sheltered: Boolean, forest: Boolean, wind: Float, winter: Boolean): String = when {
    weather == "storm" -> if (sheltered) "amb_indoor_storm" else "amb_storm"
    weather == "heavy_rain" -> if (sheltered) "amb_indoor_rain" else "amb_rain"
    weather == "rain" -> if (sheltered) "amb_indoor_rain" else if (forest) "amb_rain" else "amb_light_rain"
    weather == "windy" || wind >= 28f -> if (sheltered) "amb_indoor_wind" else "amb_wind"
    weather == "snow" || winter -> "amb_breeze"
    night -> "amb_night"
    forest -> "amb_forest"
    wind >= 15f -> "amb_breeze"
    weather == "sunny" -> "amb_sun"
    else -> "amb_day"
}

internal fun windOverlayBed(weather: String, sheltered: Boolean, windSpeedKmh: Float): Pair<String, Float> {
    if (windSpeedKmh < 28f || weather !in setOf("rain", "heavy_rain", "storm", "snow")) return "" to 0f
    val key = if (sheltered) "amb_indoor_wind" else "amb_wind"
    val intensity = ((windSpeedKmh - 24f) / 26f).coerceIn(0.20f, 1f)
    val base = if (sheltered) 0.14f else 0.22f
    return key to (base * intensity)
}

internal fun ambientClipVolume(key: String, sheltered: Boolean): Float = when {
    !sheltered -> 0.34f
    key.contains("indoor") || key == "amb_roof_rain" -> 0.32f
    else -> 0.10f
}

internal fun thunderClipCandidates(weather: String): List<String> = when (weather) {
    "storm" -> listOf("thunder_near", "thunder", "thunder_far")
    else -> emptyList()
}

internal fun footstepVolume(wheelbarrow: Boolean): Float = if (wheelbarrow) 0.36f else 0.43f

internal fun shouldPlayActivityBoil(action: String, stoveAudible: Boolean): Boolean =
    action in setOf("prep_pot", "cook") && !stoveAudible

internal fun shouldPlayDistantDogs(weather: String, sheltered: Boolean, forest: Boolean, wind: Float): Boolean =
    !sheltered && !forest && weather !in setOf("rain", "heavy_rain", "storm", "windy") && wind < 28f

internal fun shouldPlayBeeBuzz(
    season: FarmSeason,
    weather: String,
    sheltered: Boolean,
    isNight: Boolean,
    wind: Float
): Boolean =
    season in setOf(FarmSeason.SPRING, FarmSeason.SUMMER) &&
        !sheltered &&
        !isNight &&
        weather !in setOf("rain", "heavy_rain", "storm", "windy", "snow") &&
        wind < 28f

internal fun petVoiceClip(species: String): String = when (species.lowercase()) {
    "cat" -> "pet_cat"
    "dog" -> "pet_dog"
    "horse" -> "pet_horse"
    "sheep" -> "pet_sheep"
    "chicken", "rooster" -> "pet_chicken"
    else -> "pet_cat"
}

internal fun petSoftLoopClip(species: String): String = when (species.lowercase()) {
    "cat" -> "pet_cat_purr"
    "dog" -> "pet_dog_pant"
    "horse" -> "pet_horse_breath"
    else -> ""
}

internal fun proximityGain(distance: Float, maxDist: Float, maxVol: Float): Float {
    if (!distance.isFinite() || maxDist <= 0f || distance >= maxDist) return 0f
    val t = (1f - distance / maxDist).coerceIn(0f, 1f)
    return maxVol * t.pow(1.6f)
}

private val TV_WATCH_ACTIONS = setOf("cozy_tv", "watch_tv")
private val TV_TREAT_ACTIONS = setOf("sip_tea", "eat_popcorn", "sip_eat_combo", "pull_blanket")

internal fun hasActiveTvAudio(action: String, userId: String, remoteHolder: String): Boolean =
    action in TV_WATCH_ACTIONS ||
        (action in TV_TREAT_ACTIONS && userId.isNotBlank() && userId == remoteHolder)

internal fun roosterIntervalMs(isDawn: Boolean): LongRange =
    if (isDawn) 45_000L..100_000L else 180_000L..360_000L

internal fun beeIntervalMs(nearFlowers: Boolean): LongRange =
    if (nearFlowers) 45_000L..90_000L else 180_000L..360_000L

private val BEE_FLOWER_SPECIES = setOf("lavender", "daisy", "cherry_blossom", "sunflower", "rosemary", "strawberry")

internal fun hasNearbyFlowers(s: Farm3DSceneState, x: Float, z: Float): Boolean =
    s.decorItems.any { it.accessoryId == "blossom_bush" &&
        hypot(x - Farm3DWorld.normToWorldX(it.posX), z - Farm3DWorld.normToWorldZ(it.posY)) <= 4f } ||
    s.plots.any { plot ->
        if (plot.species !in BEE_FLOWER_SPECIES || plot.stage < 2L) return@any false
        val center = Farm3DWorld.plotWorldCenter(plot.slotIndex.toInt())
        hypot(x - center.x, z - center.z) <= 4f
    }

internal fun audiblePetRoutine(routine: String, atTarget: Boolean, interacting: Boolean): String =
    if (interacting || (routine in setOf("eat", "drink") && !atTarget)) "wander" else routine

internal fun loopVolumeStep(current: Float, target: Float): Float {
    val delta = target - current
    return if (abs(delta) <= 0.008f) target else current + delta * 0.22f
}

internal fun computeLoopTargets(
    s: Farm3DSceneState,
    x: Float,
    z: Float,
    moving: Boolean,
    inHouse: Boolean
): Map<String, Float> {
    val out = HashMap<String, Float>(4)
    if (s.fireplaceWoodLevel > 0) {
        val fp = s.decorItems.firstOrNull { it.accessoryId == "fireplace" }
        if (fp != null) {
            val d = hypot(x - Farm3DWorld.normToWorldX(fp.posX), z - Farm3DWorld.normToWorldZ(fp.posY))
            val vol = proximityGain(d, maxDist = if (inHouse) 8.2f else 3.2f, maxVol = if (inHouse) 0.28f else 0.08f)
            if (vol > 0.015f) out["loop_fireplace"] = vol
        }
    }
    val tvOn = s.tvOn
    if (tvOn && inHouse) {
        val tv = s.decorItems.firstOrNull { it.accessoryId == "tv_stand" }
        if (tv != null) {
            val d = hypot(x - Farm3DWorld.normToWorldX(tv.posX), z - Farm3DWorld.normToWorldZ(tv.posY))
            val vol = proximityGain(d, maxDist = 9.0f, maxVol = 0.24f)
            if (vol > 0.015f) out["loop_tv"] = vol
        }
    }
    var nearestSprinklerDist = Float.MAX_VALUE
    for (decor in s.decorItems) {
        if (decor.accessoryId == "sprinkler" && decor.id !in s.sprinklerOffIds) {
            val d = hypot(x - Farm3DWorld.normToWorldX(decor.posX), z - Farm3DWorld.normToWorldZ(decor.posY))
            if (d < nearestSprinklerDist) nearestSprinklerDist = d
        }
    }
    if (nearestSprinklerDist < 8.0f) {
        val vol = proximityGain(nearestSprinklerDist, maxDist = 8.0f, maxVol = if (inHouse) 0.06f else 0.24f)
        if (vol > 0.015f) out["loop_sprinkler"] = vol
    }
    val bathActive = s.selfAction == "bath" || s.avatars.any { it.userId != s.selfUid && it.activeAction == "bath" }
    if (bathActive && inHouse) {
        val tub = s.decorItems.firstOrNull { it.accessoryId == "bathtub" }
        if (tub != null) {
            val d = hypot(x - Farm3DWorld.normToWorldX(tub.posX), z - Farm3DWorld.normToWorldZ(tub.posY))
            val vol = proximityGain(d, maxDist = 6.0f, maxVol = 0.28f)
            if (vol > 0.015f) out["loop_bath_water"] = vol
        }
    }
    if (s.isPushingWheelbarrow && moving) {
        if (s.carriedLogsCount > 0) out["loop_cart_heavy"] = 0.34f
        else out["loop_cart_empty"] = 0.28f
    }
    if (s.hasWaterBucket && moving) {
        out["loop_water_slosh"] = 0.24f
    }
    if (s.ridingHorsePetId != null && moving) {
        out["loop_horse_walk"] = 0.34f
    }
    return out
}

data class FarmAudioFrame(
    val surface: String,
    val ambience: String,
    val sheltered: Boolean,
    val moving: Boolean,
    val step: Boolean,
    val action: String,
    val actionTick: Long,
    val riding: Boolean,
    val wheelbarrow: Boolean,
    val stoveAudible: Boolean,
    val windOverlayKey: String = "",
    val windOverlayVolume: Float = 0f,
    val loopTargets: Map<String, Float> = emptyMap(),
    val nearPetSpecies: String = "",
    val nearPetRoutine: String = "",
    val nearPetDistance: Float = 999f,
    val hasChickenCoop: Boolean = false,
    val isNight: Boolean = false,
    val beeEligible: Boolean = false,
    val isDawn: Boolean = false,
    val nearFlowers: Boolean = false,
    val nearPetId: String = ""
)

/** Evaluate the current rendered location, not the destination or room label. */
internal fun audioFrameAt(
    s: Farm3DSceneState,
    x: Float,
    z: Float,
    snow: Float,
    moving: Boolean,
    step: Boolean,
    enclosedFloor: Boolean,
    petPositions: Map<String, Pair<Float, Float>> = emptyMap(),
    petAtTarget: Map<String, Boolean> = emptyMap()
): FarmAudioFrame {
    val gx = floor(x).toInt()
    val gz = floor(z).toInt()
    val override = s.floorOverrides.firstOrNull { it.gx == gx && it.gz == gz }?.styleId
    val inHouse = Farm3DWorld.isInsideHouse(x,z,s.houseOffsetX,s.houseOffsetZ)
    val inBarn = Farm3DWorld.isInsideBarn(x,z,s.barnOffsetX,s.barnOffsetZ)
    val roof = s.houseRoofs.any { it.style != "none" && x in it.minX..it.maxX && z in it.minZ..it.maxZ }
    val sheltered = inBarn || roof
    val floorStyle = when {
        override == REMOVED_FLOOR_STYLE -> null
        override != null -> override
        inHouse -> Farm3DWorld.defaultFloorStyle(gx,gz,s.houseOffsetX,s.houseOffsetZ,s.floorStyles)
        inBarn -> "oak"
        enclosedFloor -> "concrete"
        else -> null
    }
    val rug = s.decorItems.any { d ->
        val dims = when(d.accessoryId) {
            "rug_living" -> 3.65f to 2.40f
            "rug_bedroom" -> 2.95f to 1.85f
            "rug_bathroom" -> 1.42f to 0.78f
            else -> null
        } ?: return@any false
        val dx = x - Farm3DWorld.normToWorldX(d.posX)
        val dz = z - Farm3DWorld.normToWorldZ(d.posY)
        val yaw = d.rotationDeg * PI / 180.0
        val lx = dx*cos(yaw)-dz*sin(yaw)
        val lz = dx*sin(yaw)+dz*cos(yaw)
        val scale = d.scale.coerceIn(.45,2.0)
        abs(lx) <= dims.first*scale/2 && abs(lz) <= dims.second*scale/2
    }
    val stone = Farm3DWorld.PORCH_STEPS.withIndex().any { (i,p) ->
        hypot(x-p.first,z-p.second) <= .50f+(i%3)*.04f
    }
    val plotSlot = Farm3DWorld.plotIndexAt(x,z,s.houseOffsetX,s.houseOffsetZ,s.barnOffsetX,s.barnOffsetZ)
    val plot = if (plotSlot != null) s.plots.firstOrNull { it.slotIndex == plotSlot.toLong() } else null
    val isTilledSoil = plot != null && plot.soilState != "grass"
    val irrigated = plot?.lastWateredAt?.toDate()?.time?.let { s.nowMs - it in 0L..900_000L } == true
    val wet = (!sheltered && s.weatherId in setOf("rain","heavy_rain","storm")) || irrigated
    val isLawn = !inHouse && !inBarn && floorStyle == null && !stone && !isTilledSoil
    val surface = soundSurface(floorStyle, rug, stone, if (sheltered) 0f else snow, wet, isLawn = isLawn, season = s.season)
    val forest = Farm3DWorld.isInForestZone(x,z)
    val isNight = s.atmosphere?.isNightVisual == true
    val amb = if(inBarn && s.weatherId in setOf("rain","heavy_rain")) "amb_roof_rain"
        else ambientClip(s.weatherId, isNight, sheltered, forest, s.windSpeedKmh, s.season == FarmSeason.WINTER)
    val (windKey, windVol) = windOverlayBed(s.weatherId, sheltered, s.windSpeedKmh)
    val loops = computeLoopTargets(s, x, z, moving, inHouse)

    var nearestSpecies = ""
    var nearestId = ""
    var nearestRoutine = ""
    var nearestDist = 999f
    var hasChicken = false
    for (pet in s.pets) {
        if (pet.species.equals("chicken", ignoreCase = true)) hasChicken = true
        val pos = petPositions[pet.id]
        val px = pos?.first ?: Farm3DWorld.normToWorldX(pet.posX)
        val pz = pos?.second ?: Farm3DWorld.normToWorldZ(pet.posY)
        val d = hypot(x - px, z - pz)
        if (d < nearestDist) {
            nearestDist = d
            nearestSpecies = pet.species
            nearestId = pet.id
            nearestRoutine = audiblePetRoutine(pet.routineState, petAtTarget[pet.id] == true,
                s.activePetId == pet.id || s.ridingHorsePetId == pet.id)
        }
    }
    val beeEligible = shouldPlayBeeBuzz(s.season, s.weatherId, sheltered, isNight, s.windSpeedKmh)
    return FarmAudioFrame(
        surface = surface.clip,
        ambience = amb,
        sheltered = sheltered,
        moving = moving,
        step = step,
        action = s.selfAction,
        actionTick = s.selfActionTick,
        riding = s.ridingHorsePetId != null,
        wheelbarrow = s.isPushingWheelbarrow,
        stoveAudible = s.stoveActive && inHouse && Farm3DWorld.roomAt(x,z,s.houseOffsetX,s.houseOffsetZ) == "kitchen",
        windOverlayKey = windKey,
        windOverlayVolume = windVol,
        loopTargets = loops,
        nearPetSpecies = nearestSpecies,
        nearPetRoutine = nearestRoutine,
        nearPetDistance = nearestDist,
        hasChickenCoop = hasChicken,
        isNight = isNight,
        beeEligible = beeEligible,
        isDawn = s.atmosphere?.phase == DayPhase.DAWN,
        nearFlowers = beeEligible && hasNearbyFlowers(s, x, z),
        nearPetId = nearestId
    )
}
