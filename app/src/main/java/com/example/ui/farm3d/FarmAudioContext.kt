package com.example.ui.farm3d

import com.example.data.model.FarmSeason
import com.example.data.model.REMOVED_FLOOR_STYLE
import kotlin.math.*

internal enum class FarmSoundSurface(val clip: String) {
    DIRT("step_dirt"), WET("step_wet"), SNOW("step_snow"), WOOD("step_wood"),
    STONE("step_stone"), CARPET("step_carpet")
}

internal fun soundSurface(floor: String?, rug: Boolean, stonePath: Boolean, snow: Float, wet: Boolean): FarmSoundSurface = when {
    rug -> FarmSoundSurface.CARPET
    floor in setOf("oak", "walnut_floor", "terrace") -> FarmSoundSurface.WOOD
    floor in setOf("concrete", "stone", "bath_tile", "brick") -> FarmSoundSurface.STONE
    snow >= 0.30f && !stonePath || snow >= 0.75f -> FarmSoundSurface.SNOW
    stonePath -> FarmSoundSurface.STONE
    wet -> FarmSoundSurface.WET
    else -> FarmSoundSurface.DIRT
}

internal fun ambientClip(weather: String, night: Boolean, sheltered: Boolean, forest: Boolean, wind: Float, winter: Boolean): String = when {
    weather == "storm" -> if (sheltered) "amb_indoor_storm" else "amb_storm"
    weather == "rain" -> if (sheltered) "amb_indoor_rain" else if (forest) "amb_rain" else "amb_light_rain"
    wind >= 35f -> if (sheltered) "amb_indoor_wind" else "amb_wind"
    weather == "snow" || winter -> "amb_breeze"
    night -> "amb_night"
    forest -> "amb_forest"
    wind >= 15f -> "amb_breeze"
    weather == "sunny" -> "amb_sun"
    else -> "amb_day"
}

internal fun ambientClipVolume(key: String, sheltered: Boolean): Float = when {
    !sheltered -> 0.34f
    key.contains("indoor") || key == "amb_roof_rain" -> 0.32f
    else -> 0.10f
}

internal fun thunderClipCandidates(weather: String): List<String> = when (weather) {
    "storm" -> listOf("thunder_near", "thunder")
    "rain" -> listOf("thunder_far")
    else -> emptyList()
}

internal fun shouldPlayActivityBoil(action: String, stoveAudible: Boolean): Boolean =
    action in setOf("prep_pot", "cook") && !stoveAudible

internal fun shouldPlayDistantDogs(weather: String, sheltered: Boolean, forest: Boolean, wind: Float): Boolean =
    !sheltered && !forest && weather !in setOf("rain", "storm") && wind < 35f

data class FarmAudioFrame(val surface: String, val ambience: String, val sheltered: Boolean,
    val moving: Boolean, val step: Boolean, val action: String, val actionTick: Long,
    val riding: Boolean, val wheelbarrow: Boolean, val stoveAudible: Boolean)

/** Evaluate the current rendered location, not the destination or room label. */
internal fun audioFrameAt(s: Farm3DSceneState, x: Float, z: Float, snow: Float,
    moving: Boolean, step: Boolean, enclosedFloor: Boolean): FarmAudioFrame {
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
    val irrigated = plotSlot != null && s.plots.any { p -> p.slotIndex == plotSlot.toLong() &&
        p.lastWateredAt?.toDate()?.time?.let { s.nowMs - it in 0L..900_000L } == true }
    val wet = (!sheltered && s.weatherId in setOf("rain","storm")) || irrigated
    val surface = soundSurface(floorStyle,rug,stone,if(sheltered) 0f else snow,wet)
    val forest = Farm3DWorld.isInForestZone(x,z)
    val amb = if(inBarn && s.weatherId == "rain") "amb_roof_rain" else ambientClip(s.weatherId,s.atmosphere?.isNightVisual == true,sheltered,forest,s.windSpeedKmh,s.season == FarmSeason.WINTER)
    return FarmAudioFrame(surface.clip,amb,sheltered,moving,step,s.selfAction,s.selfActionTick,s.ridingHorsePetId != null,s.isPushingWheelbarrow,
        s.stoveActive && inHouse && Farm3DWorld.roomAt(x,z,s.houseOffsetX,s.houseOffsetZ) == "kitchen")
}
