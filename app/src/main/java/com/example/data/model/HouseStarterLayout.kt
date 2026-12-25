package com.example.data.model

/**
 * Shared starting layout in world metres; live and offline starter homes use the same geometry.
 * Only seed/fallback items are passed here, never a player's persisted custom transforms.
 */
object HouseStarterLayout {
    data class Placement(val x: Float, val z: Float, val yaw: Double = 0.0, val scale: Double = 1.0)

    val placements: Map<String, Placement> = linkedMapOf(
        // Living room: sofa faces the TV, table on the rug, clear route from the hall.
        "fireplace" to Placement(-9.3f, -5.54f),
        "tv" to Placement(-7.1f, -5.58f),
        "sofa" to Placement(-7.1f, -2.48f, 180.0),
        "table" to Placement(-7.1f, -4.2f),
        "rug_living" to Placement(-7.4f, -3.9f, scale = 0.82),
        "bookshelf" to Placement(-9.75f, -2.55f, 90.0),
        "art_landscape" to Placement(-7.1f, -6.05f),
        // Bedroom: headboard and nightstands at the north wall; wardrobe at the west wall.
        "bed" to Placement(-7.8f, -9.02f),
        "wardrobe" to Placement(-9.72f, -7.15f, 90.0),
        "nightstand_l" to Placement(-9.32f, -9.87f),
        "nightstand_r" to Placement(-6.28f, -9.87f),
        "rug_bedroom" to Placement(-7.8f, -7.65f, scale = 0.82),
        "art_botanical" to Placement(-6.65f, -6.34f, 180.0),
        // Kitchen: cooktop/hood and sink/cupboard share the north wall; east window unobstructed.
        "kitchen" to Placement(1.05f, -5.57f),
        "kitchen_barrel" to Placement(3.25f, -5.48f),
        "retro_fridge" to Placement(3.27f, -2.48f, -90.0),
        "upper_cabinet" to Placement(1.72f, -6.05f),
        "range_hood" to Placement(0.43f, -6.05f),
        "kitchen_chair" to Placement(1.05f, -3.0f, 180.0),
        // Bathroom fixtures stay at the back & east, with a clear central circulation space.
        "bath" to Placement(-1.65f, -9.85f),
        "sink" to Placement(1.65f, -9.92f),
        "toilet" to Placement(3.0f, -9.82f),
        "rug_bathroom" to Placement(1.25f, -8.45f),
        "bath_mirror" to Placement(1.65f, -10.45f),
        "shower_head" to Placement(-1.65f, -10.45f),
        "towel_shelf" to Placement(3.85f, -7.35f, -90.0),
        // Entrance switch faces into the hall, away from the door swing.
        "light_switch" to Placement(-5.05f, -2.35f, 90.0)
    )

    fun applyToSeed(decor: GardenDecor, houseOffsetX: Float = 0f, houseOffsetZ: Float = 0f): GardenDecor {
        if (decor.zone != "house") return decor
        val key = decor.id.removePrefix("std_").removePrefix("test_")
        val place = placements[key] ?: return decor
        return decor.copy(
            posX = ((place.x + houseOffsetX) / 30.0 + 0.5).coerceIn(0.01, 0.99),
            posY = ((place.z + houseOffsetZ) / 28.0 + 0.5).coerceIn(0.01, 0.99),
            rotationDeg = place.yaw,
            scale = place.scale,
            wallMount = "",
            customSpec = ""
        )
    }
}
