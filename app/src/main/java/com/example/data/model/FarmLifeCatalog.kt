package com.example.data.model

import androidx.compose.ui.graphics.Color
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class FarmSeason(
    val id: String,
    val label: String,
    val meadowTop: Color,
    val meadowMid: Color,
    val meadowBottom: Color,
    val foliageTint: Color,
    val ambientTint: Color
) {
    SPRING(
        id = "spring",
        label = "İlkbahar",
        meadowTop = Color(0xFF91C26E),
        meadowMid = Color(0xFF7CB25B),
        meadowBottom = Color(0xFF66994A),
        foliageTint = Color(0x16B8F29C),
        ambientTint = Color(0x0AFFD8E4)
    ),
    SUMMER(
        id = "summer",
        label = "Yaz",
        meadowTop = Color(0xFF8EB85C),
        meadowMid = Color(0xFF78A44B),
        meadowBottom = Color(0xFF5F8A3A),
        foliageTint = Color(0x14FFE07D),
        ambientTint = Color(0x0CFFE38E)
    ),
    AUTUMN(
        id = "autumn",
        label = "Sonbahar",
        meadowTop = Color(0xFFA8A05B),
        meadowMid = Color(0xFF95884D),
        meadowBottom = Color(0xFF7A6D3C),
        foliageTint = Color(0x52D97828),
        ambientTint = Color(0x1AD98A3F)
    ),
    WINTER(
        id = "winter",
        label = "Kış",
        meadowTop = Color(0xFFCBD8DC),
        meadowMid = Color(0xFFBAC8CE),
        meadowBottom = Color(0xFFA5B5BE),
        foliageTint = Color(0x45DDEEFF),
        ambientTint = Color(0x22C8E0F4)
    );

    companion object {
        fun current(nowMs: Long = System.currentTimeMillis()): FarmSeason {
            val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
            return when (cal.get(Calendar.MONTH)) {
                Calendar.MARCH, Calendar.APRIL, Calendar.MAY -> SPRING
                Calendar.JUNE, Calendar.JULY, Calendar.AUGUST -> SUMMER
                Calendar.SEPTEMBER, Calendar.OCTOBER, Calendar.NOVEMBER -> AUTUMN
                else -> WINTER
            }
        }
    }
}

enum class FarmWeather(
    val id: String,
    val label: String,
    val isRainy: Boolean,
    val overlayTint: Color
) {
    SUNNY("sunny", "Güneşli", false, Color(0x08FFE28A)),
    CLOUDY("cloudy", "Bulutlu", false, Color(0x2455626E)),
    WINDY("windy", "Rüzgârlı", false, Color(0x187E90A0)),
    RAIN("rain", "Yağmurlu", true, Color(0x3A2E4459)),
    HEAVY_RAIN("heavy_rain", "Sağanak", true, Color(0x4C223244)),
    STORM("storm", "Fırtına", true, Color(0x5A1C2636)),
    SNOW("snow", "Karlı", false, Color(0x2CCFDCE8));

    companion object {
        const val STRONG_WIND_KMH = 28.0
        fun byId(id: String): FarmWeather = entries.firstOrNull { it.id == id } ?: SUNNY
        fun isStrongWind(windSpeedKmh: Double): Boolean = windSpeedKmh >= STRONG_WIND_KMH
        fun displayLabel(weather: FarmWeather, windSpeedKmh: Double): String =
            if (weather != WINDY && isStrongWind(windSpeedKmh)) "${weather.label} · Rüzgârlı"
            else weather.label
    }
}

data class FarmCityOption(
    val name: String,
    val lat: Double,
    val lon: Double
)

data class PetColorVariant(
    val id: String,
    val label: String,
    val swatch: Color,
    val rMul: Float,
    val gMul: Float,
    val bMul: Float,
    val brightness: Float = 0f
)

data class PetSpeciesDef(
    val id: String,
    val label: String,
    val defaultZone: String,
    val homeX: Double,
    val homeY: Double,
    val variants: List<PetColorVariant>
)

enum class SocialActivity(
    val id: String,
    val label: String,
    val bubbleText: String,
    val zone: String,
    val targetX: Double,
    val targetY: Double,
    val questKey: String? = null,
    val isContinuous: Boolean = true
) {
    DANCE("dance", "Dans Et", "Dans ediyor", "garden", 0.49, 0.50, isContinuous = true),
    COZY_TV("cozy_tv", "Battaniye TV", "Battaniye altında TV", "house", 0.25, 0.34, "cozy_tv_1", isContinuous = true),
    SIT_SOFA("sit_sofa", "Kanepede Otur", "Kanepede oturuyor", "house", 0.25, 0.34, isContinuous = true),
    SLEEP("sleep", "Uyu", "Uyuyor Zzz", "house", 0.25, 0.17, isContinuous = true),
    WARM_FIRE("warm_fire", "Şöminede Isın", "Ellerini ısıtıyor", "house", 0.19, 0.33, isContinuous = true),
    TEA("tea", "Çay Demle", "Çay içiyor", "house", 0.46, 0.33, isContinuous = true),
    COOK("cook", "Yemek Pişir", "Yemek pişiriyor", "house", 0.52, 0.32, "cook_1", isContinuous = true),
    WASH("wash", "El Yıka", "Ellerini yıkıyor", "house", 0.540, 0.145, isContinuous = false),
    BATH("bath", "Küvet Keyfi", "Köpüklü banyoda", "house", 0.456, 0.131, isContinuous = true),
    SIT_TOILET("sit_toilet", "Klozet", "Klozette oturuyor", "house", 0.598, 0.123, isContinuous = true),
    SWEEP("sweep", "Yaprak Süpür", "Yaprakları süpürüyor", "garden", 0.34, 0.50, "sweep_2", isContinuous = true);

    companion object {
        fun byId(id: String): SocialActivity? = entries.firstOrNull { it.id == id }
    }
}

enum class AvatarEmote(
    val id: String,
    val label: String,
    val symbol: String,
    val badgeColor: Color,
    val isContinuous: Boolean = false
) {
    WAVE("wave", "El Salla", "👋", Color(0xFF4F7D59), false),
    KISS("kiss", "Öpücük", "😘", Color(0xFFC75E7B), false),
    POUT("pout", "Küs", "😤", Color(0xFF6A668A), true),
    ANGRY("angry", "Kız", "😠", Color(0xFFB8493A), true),
    HEART("heart", "Kalp", "❤️", Color(0xFFD65162), false),
    SPARKLE("sparkle", "Neşe", "✨", Color(0xFFD99E2B), false);

    companion object {
        fun byId(id: String): AvatarEmote? = entries.firstOrNull { it.id == id }
    }
}

data class KitchenRecipe(
    val id: String,
    val name: String,
    val ingredients: Map<String, Int>,
    val rewardSparkles: Long,
    val rewardXp: Long,
    val unlockLevel: Int = 1,
    val description: String
)

data class DailyQuestDef(
    val id: String,
    val title: String,
    val target: Long,
    val rewardSparkles: Long,
    val rewardXp: Long
)

data class FarmBadgeDef(
    val id: String,
    val title: String,
    val description: String,
    val accent: Color
)

data class RoomPaintOption(
    val id: String,
    val label: String,
    val color: Color
)

data class RoomFloorOption(
    val id: String,
    val label: String,
    val baseColor: Color,
    val altColor: Color
)

data class RoomFocusDef(
    val id: String,
    val label: String,
    val camX: Float,
    val camZ: Float,
    val zoom: Float
)

data class IsometricPropDef(
    val id: String,
    val name: String,
    val sheet: String, // "decor", "furniture", "nature"
    val col: Int,
    val row: Int,
    val category: String, // "garden", "house", "barn", "nature", "tree"
    val cost: Int,
    val unlockLevel: Int = 1,
    val emitsLightAtNight: Boolean = false,
    val baseSizeDp: Float = 72f,
    val description: String,
    val isTree: Boolean = false,
    val fruitId: String? = null,
    val upgradeable: Boolean = false
)

data class DecorSubCategoryDef(
    val id: String,
    val label: String
)

data class DecorCategoryDef(
    val id: String,
    val label: String,
    val subCategories: List<DecorSubCategoryDef> = emptyList()
)

object FarmLifeCatalog {
    val rooms: List<RoomFocusDef> = listOf(
        RoomFocusDef("garden", "Bahçe", 0.0f, 4.2f, 1.0f),
        RoomFocusDef("hallway", "Koridor", -4.2f, -6.1f, 1.60f),
        RoomFocusDef("living", "Oturma", -7.8f, -3.9f, 1.60f),
        RoomFocusDef("bedroom", "Yatak", -7.8f, -8.4f, 1.60f),
        RoomFocusDef("kitchen", "Mutfak", 0.4f, -3.9f, 1.60f),
        RoomFocusDef("bathroom", "Banyo", 0.4f, -8.4f, 1.60f),
        RoomFocusDef("barn", "Ahır", 9.0f, -6.5f, 1.40f)
    )

    val wallColors: List<RoomPaintOption> = listOf(
        RoomPaintOption("cream", "Krem", Color(0xFFF0E6D2)),
        RoomPaintOption("sage", "Adaçayı", Color(0xFFB7C9B0)),
        RoomPaintOption("terracotta", "Terracotta", Color(0xFFD99A7E)),
        RoomPaintOption("dusty_blue", "Toz Mavi", Color(0xFFAAC0D1)),
        RoomPaintOption("blush", "Pudra", Color(0xFFE6C3C5)),
        RoomPaintOption("walnut", "Ceviz", Color(0xFF9C7B63)),
        RoomPaintOption(WALL_FINISH_WOOD_PANEL, "Ahşap Döşeme", Color(0xFFB5895A))
    )

    val floorStyles: List<RoomFloorOption> = listOf(
        RoomFloorOption("concrete", "Düz Beton", Color(0xFFB5B7B8), Color(0xFFAAADAE)),
        RoomFloorOption("oak", "Açık Meşe", Color(0xFFC8A074), Color(0xFFB58C60)),
        RoomFloorOption("walnut_floor", "Koyu Ceviz", Color(0xFF7D583B), Color(0xFF6B4A31)),
        RoomFloorOption("stone", "Bej Taş", Color(0xFFCABFA8), Color(0xFFB5A891)),
        RoomFloorOption("bath_tile", "Banyo Karo", Color(0xFFDCE6E6), Color(0xFFBACCCF)),
        RoomFloorOption("brick", "Sıcak Tuğla", Color(0xFFA96953), Color(0xFF925541)),
        RoomFloorOption("terrace", "Teras Ahşabı", Color(0xFFA87E56), Color(0xFF966E49))
    )

    val natureTextureStyles: List<RoomFloorOption> = listOf(
        RoomFloorOption("rock_ground", "Doğal Kaya", Color(0xFF9B958C), Color(0xFF8A847B)),
        RoomFloorOption("flagstone_path", "Kayrak Taşı", Color(0xFFC2B7A4), Color(0xFFAEA38F)),
        RoomFloorOption("meadow_grass", "Çayır Çimi", Color(0xFF75AD58), Color(0xFF679D4D)),
        RoomFloorOption("garden_soil", "Doğal Toprak", Color(0xFF7C583E), Color(0xFF6B4A34)),
        RoomFloorOption("birch_bark_mulch", "Huş Kabuğu", Color(0xFFDDD8CE), Color(0xFFCCC5B9)),
        RoomFloorOption("pine_bark_mulch", "Çam Kabuğu", Color(0xFF75523B), Color(0xFF63432F)),
        RoomFloorOption("maple_bark_mulch", "Akçaağaç Kabuk", Color(0xFF876146), Color(0xFF73523B)),
        RoomFloorOption("palm_trunk_fiber", "Palmiye Lifi", Color(0xFFA67D56), Color(0xFF936D4A)),
        RoomFloorOption("straw_mulch", "Doğal Saman", Color(0xFFD4B36A), Color(0xFFC2A058)),
        RoomFloorOption("stone", "Kırma Taş", Color(0xFFCABFA8), Color(0xFFB5A891))
    )

    fun isNatureTextureStyle(id: String?): Boolean =
        id != null && natureTextureStyles.any { it.id == id }

    fun wallColorById(id: String?): Color =
        wallColors.firstOrNull { it.id == id }?.color ?: wallColors.first().color

    fun floorStyleById(id: String?): RoomFloorOption =
        floorStyles.firstOrNull { it.id == id }
            ?: natureTextureStyles.firstOrNull { it.id == id }
            ?: floorStyles.first()

    val defaultRoomWalls = mapOf(
        "living" to "cream",
        "bedroom" to "sage",
        "kitchen" to "terracotta",
        "bathroom" to "dusty_blue",
        "hallway" to "cream"
    )

    val defaultRoomFloors = mapOf(
        "living" to "oak",
        "bedroom" to "walnut_floor",
        "kitchen" to "stone",
        "bathroom" to "bath_tile",
        "hallway" to "oak"
    )

    val cities: List<FarmCityOption> = listOf(
        FarmCityOption("İstanbul", 41.0082, 28.9784),
        FarmCityOption("Ankara", 39.9334, 32.8597),
        FarmCityOption("İzmir", 38.4237, 27.1428),
        FarmCityOption("Bursa", 40.1885, 29.0610),
        FarmCityOption("Antalya", 36.8969, 30.7133),
        FarmCityOption("Trabzon", 41.0027, 39.7168),
        FarmCityOption("Londra", 51.5072, -0.1276),
        FarmCityOption("Berlin", 52.5200, 13.4050),
        FarmCityOption("Paris", 48.8566, 2.3522)
    )

    val petSpecies: List<PetSpeciesDef> = listOf(
        PetSpeciesDef(
            id = "horse",
            label = "At",
            defaultZone = "barn",
            homeX = 0.80,
            homeY = 0.36,
            variants = listOf(
                PetColorVariant("bay", "Doru", Color(0xFF8C5332), 0.72f, 0.48f, 0.32f, -8f),
                PetColorVariant("white", "Kır", Color(0xFFEBE6DC), 1.0f, 0.99f, 0.97f, 6f),
                PetColorVariant("chestnut", "Kestane", Color(0xFFA8522E), 0.86f, 0.50f, 0.30f, -6f),
                PetColorVariant("black", "Yağız", Color(0xFF3E3A36), 0.34f, 0.32f, 0.30f, -14f)
            )
        ),
        PetSpeciesDef(
            id = "dog",
            label = "Köpek",
            defaultZone = "garden",
            homeX = 0.46,
            homeY = 0.52,
            variants = listOf(
                PetColorVariant("golden", "Bal", Color(0xFFD9A660), 0.98f, 0.80f, 0.56f, 0f),
                PetColorVariant("caramel", "Karamel", Color(0xFF9F6339), 0.78f, 0.54f, 0.36f, -6f),
                PetColorVariant("cream", "Krem", Color(0xFFEFE6D4), 1.0f, 0.98f, 0.92f, 6f),
                PetColorVariant("charcoal", "Siyah", Color(0xFF3C3C40), 0.34f, 0.34f, 0.36f, -12f)
            )
        ),
        PetSpeciesDef(
            id = "cat",
            label = "Kedi",
            defaultZone = "house",
            homeX = 0.28,
            homeY = 0.35,
            variants = listOf(
                PetColorVariant("white", "Beyaz", Color(0xFFF2ECE2), 1.0f, 0.99f, 0.97f, 6f),
                PetColorVariant("ginger", "Sarman", Color(0xFFDB8A42), 1.0f, 0.68f, 0.38f, -2f),
                PetColorVariant("tabby", "Tekir", Color(0xFF8C7B6B), 0.68f, 0.60f, 0.53f, -8f),
                PetColorVariant("tuxedo", "Smokin", Color(0xFF3A3B42), 0.35f, 0.36f, 0.40f, -12f)
            )
        ),
        PetSpeciesDef(
            id = "chicken",
            label = "Tavuk",
            defaultZone = "garden",
            homeX = 0.74,
            homeY = 0.60,
            variants = listOf(
                PetColorVariant("white", "Beyaz", Color(0xFFF4EFE4), 1.0f, 0.99f, 0.95f, 4f),
                PetColorVariant("brown", "Kızıl", Color(0xFFA95C34), 0.85f, 0.55f, 0.35f, -4f),
                PetColorVariant("golden", "Sarı", Color(0xFFDBB256), 0.95f, 0.80f, 0.42f, 0f),
                PetColorVariant("black", "Kara", Color(0xFF434043), 0.38f, 0.36f, 0.38f, -10f)
            )
        ),
        PetSpeciesDef(
            id = "sheep",
            label = "Koyun",
            defaultZone = "garden",
            homeX = 0.82,
            homeY = 0.54,
            variants = listOf(
                PetColorVariant("cream", "Krem", Color(0xFFECE6D8), 1.0f, 0.98f, 0.92f, 5f),
                PetColorVariant("caramel", "Bej", Color(0xFFCDB08A), 0.90f, 0.78f, 0.62f, 0f),
                PetColorVariant("charcoal", "Kömür", Color(0xFF535052), 0.45f, 0.43f, 0.45f, -10f),
                PetColorVariant("blush", "Pembe", Color(0xFFE7C5C8), 0.98f, 0.84f, 0.86f, 2f)
            )
        )
    )

    fun petSpeciesById(id: String): PetSpeciesDef = petSpecies.firstOrNull { it.id == id } ?: petSpecies[1]
    fun petColorById(speciesId: String, variantId: String): PetColorVariant {
        val sp = petSpeciesById(speciesId)
        return sp.variants.firstOrNull { it.id == variantId } ?: sp.variants.first()
    }

    fun ingredientLabel(id: String): String = when (id) {
        "apple" -> "Elma"
        "orange" -> "Portakal"
        "cherry" -> "Kiraz"
        "lemon" -> "Limon"
        "peach" -> "Şeftali"
        "corn" -> "Mısır"
        else -> GardenCatalog.plantById(id).name
    }

    /**
     * Determines kitchen counter preparation animation sequence for each recipe:
     * - "pot_only": pour/shake directly in pot/kettle (popcorn)
     * - "kettle_prep": quick herb chop then steep in pot/kettle (tea, lemonade)
     * - "chop_and_pot": chop fresh ingredients on cutting board then transfer to pot
     */
    fun recipePrepStyle(recipeId: String): String = when (recipeId) {
        "popcorn" -> "pot_only"
        "lavender_tea", "lemonade", "orange_juice" -> "kettle_prep"
        else -> "chop_and_pot"
    }

    val recipes: List<KitchenRecipe> = listOf(
        KitchenRecipe(
            id = "popcorn",
            name = "Patlamış Mısır",
            ingredients = mapOf("corn" to 1),
            rewardSparkles = 26L,
            rewardXp = 32L,
            unlockLevel = 1,
            description = "Koltukta TV izlerken yemeklik sıcak patlamış mısır"
        ),
        KitchenRecipe(
            id = "lavender_tea",
            name = "Lavanta Çayı",
            ingredients = mapOf("lavender" to 1),
            rewardSparkles = 28L,
            rewardXp = 35L,
            unlockLevel = 1,
            description = "Şömine başında içmelik sakinleştirici sıcak çay"
        ),
        KitchenRecipe(
            id = "daisy_cookie",
            name = "Papatya Kurabiyesi",
            ingredients = mapOf("daisy" to 1),
            rewardSparkles = 24L,
            rewardXp = 30L,
            unlockLevel = 1,
            description = "Çıtır tereyağlı hafif çiçekli ikramlık"
        ),
        KitchenRecipe(
            id = "apple_pie",
            name = "Tarçınlı Elmalı Turta",
            ingredients = mapOf("apple" to 2),
            rewardSparkles = 68L,
            rewardXp = 72L,
            unlockLevel = 1,
            description = "Bahçeden toplanan taze elmalarla sıcak ev turtası"
        ),
        KitchenRecipe(
            id = "lemonade",
            name = "Naneli Limonata",
            ingredients = mapOf("lemon" to 1),
            rewardSparkles = 38L,
            rewardXp = 42L,
            unlockLevel = 1,
            description = "Yaz akşamlarına ferahlatıcı ev yapımı içecek"
        ),
        KitchenRecipe(
            id = "strawberry_jam",
            name = "Çilekli Köy Reçeli",
            ingredients = mapOf("strawberry" to 2),
            rewardSparkles = 62L,
            rewardXp = 65L,
            unlockLevel = 1,
            description = "Kahvaltı sofrası için taze kaynatılmış reçel"
        ),
        KitchenRecipe(
            id = "peach_jam",
            name = "Şeftali Marmelatı",
            ingredients = mapOf("peach" to 2),
            rewardSparkles = 75L,
            rewardXp = 80L,
            unlockLevel = 2,
            description = "Güneş gören bahçe şeftalilerinden reçel"
        ),
        KitchenRecipe(
            id = "rosemary_bread",
            name = "Biberiyeli Ekmek",
            ingredients = mapOf("rosemary" to 1, "daisy" to 1),
            rewardSparkles = 58L,
            rewardXp = 60L,
            unlockLevel = 2,
            description = "Fırından yeni çıkmış mis kokulu köy ekmeği"
        ),
        KitchenRecipe(
            id = "cherry_syrup",
            name = "Kiraz Şerbeti",
            ingredients = mapOf("cherry" to 1, "lavender" to 1),
            rewardSparkles = 92L,
            rewardXp = 100L,
            unlockLevel = 2,
            description = "Bahar esintili özel Avlu içeceği"
        ),
        KitchenRecipe(
            id = "tomato_soup",
            name = "Domates Çorbası",
            ingredients = mapOf("tomato" to 1, "rosemary" to 1),
            rewardSparkles = 52L,
            rewardXp = 55L,
            unlockLevel = 1,
            description = "Biberiye kokulu sıcak ev yapımı domates çorbası"
        ),
        KitchenRecipe(
            id = "village_salad",
            name = "Bahçe Salatası",
            ingredients = mapOf("tomato" to 1, "lettuce" to 1),
            rewardSparkles = 48L,
            rewardXp = 50L,
            unlockLevel = 1,
            description = "Taze marul ve sulu domatesli hafif akşam salatası"
        ),
        KitchenRecipe(
            id = "orange_juice",
            name = "Taze Portakal Suyu",
            ingredients = mapOf("orange" to 2),
            rewardSparkles = 64L,
            rewardXp = 68L,
            unlockLevel = 1,
            description = "Bahçe portakallarından soğuk sıkılmış C vitamini deposu"
        ),
        KitchenRecipe(
            id = "pumpkin_dessert",
            name = "Fırın Balkabağı",
            ingredients = mapOf("pumpkin" to 1, "wheat" to 1),
            rewardSparkles = 74L,
            rewardXp = 78L,
            unlockLevel = 2,
            description = "Altın buğday kıtırlı geleneksel fırın balkabağı tatlısı"
        )
    )

    val allDailyQuests: List<DailyQuestDef> = listOf(
        DailyQuestDef("water_3", "3 Ekin Sula", 3L, 35L, 45L),
        DailyQuestDef("sweep_2", "2 Kez Yaprak Süpür", 2L, 30L, 40L),
        DailyQuestDef("cook_1", "Mutfakta 1 Tarif Pişir", 1L, 45L, 55L),
        DailyQuestDef("pet_2", "Hayvanlarını 2 Kez Sev", 2L, 28L, 35L),
        DailyQuestDef("cozy_tv_1", "Kanepede TV İzle", 1L, 22L, 28L),
        DailyQuestDef("harvest_2", "2 Ekin/Meyve Topla", 2L, 40L, 50L)
    )

    fun todayQuestKey(nowMs: Long = System.currentTimeMillis()): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMs))
    }

    fun todaysQuests(nowMs: Long = System.currentTimeMillis()): List<DailyQuestDef> {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val daySeed = cal.get(Calendar.DAY_OF_YEAR)
        val n = allDailyQuests.size
        return listOf(
            allDailyQuests[daySeed % n],
            allDailyQuests[(daySeed + 2) % n],
            allDailyQuests[(daySeed + 4) % n]
        ).distinctBy { it.id }
    }

    val badges: List<FarmBadgeDef> = listOf(
        FarmBadgeDef("first_harvest", "İlk Hasat", "Ortak bahçeden ilk ekinini veya meyveni topladın", Color(0xFF5D8A5E)),
        FarmBadgeDef("master_chef", "Usta Aşçı", "Mutfakta ilk tarifini pişirdin", Color(0xFFC4714F)),
        FarmBadgeDef("pet_friend", "Hayvan Dostu", "Çiftliğe ilk hayvan dostunu getirdin", Color(0xFF8C6342)),
        FarmBadgeDef("rain_blessing", "Yağmur Bereketi", "Gerçek yağmurla ekinler otomatik sulandı", Color(0xFF4F7EA0)),
        FarmBadgeDef("tidy_yard", "Temiz Avlu", "Bahçede dökülen yaprakları süpürdün", Color(0xFFC99137)),
        FarmBadgeDef("social_duo", "Sosyal İkili", "Arkadaşına tepki veya ortak aktivite gönderdin", Color(0xFFB55D7A))
    )

    val placeableProps: List<IsometricPropDef> = listOf(
        // Plantable trees (4 growth stages + ripe fruit harvest!)
        IsometricPropDef("tree_apple", "Elma Ağacı", "nature", 2, 0, "tree", 25, 1, baseSizeDp = 118f, description = "Sulandıkça büyür ve kırmızı elma verir", isTree = true, fruitId = "apple"),
        IsometricPropDef("tree_orange", "Portakal Ağacı", "nature", 2, 0, "tree", 32, 1, baseSizeDp = 118f, description = "Sulandıkça büyür ve parlak portakal verir", isTree = true, fruitId = "orange"),
        IsometricPropDef("tree_cherry", "Kiraz Ağacı", "nature", 0, 0, "tree", 30, 1, baseSizeDp = 118f, description = "Baharda çiçek, yazın kiraz açar", isTree = true, fruitId = "cherry"),
        IsometricPropDef("tree_lemon", "Limon Ağacı", "nature", 2, 0, "tree", 28, 1, baseSizeDp = 112f, description = "Parlak sarı limonlu Akdeniz ağacı", isTree = true, fruitId = "lemon"),
        IsometricPropDef("tree_peach", "Şeftali Ağacı", "nature", 2, 0, "tree", 35, 2, baseSizeDp = 118f, description = "Tatlı şeftaliler veren gölgeli ağaç", isTree = true, fruitId = "peach"),
        IsometricPropDef("oak_tree", "Meşe Ağacı", "nature", 0, 0, "tree", 20, 1, baseSizeDp = 128f, description = "Mevsime göre renk değiştiren ulu ağaç", isTree = true),
        IsometricPropDef("cypress_tree", "Selvi Ağacı", "nature", 1, 0, "tree", 16, 1, baseSizeDp = 114f, description = "Uzun Akdeniz selvisi", isTree = true),
        // Garden utility & decor
        IsometricPropDef("sprinkler", "Otomatik Fıskiye", "decor", 2, 0, "garden", 35, 1, baseSizeDp = 64f, description = "Dönerek çevresindeki ekinleri otomatik sular", upgradeable = true),
        IsometricPropDef("lantern", "Taş Fener", "decor", 0, 0, "garden", 0, 1, emitsLightAtNight = true, baseSizeDp = 64f, description = "Gece sıcak ışık yayan fener", upgradeable = true),
        IsometricPropDef("bench", "Ahşap Bank", "decor", 1, 0, "garden", 15, 1, baseSizeDp = 78f, description = "Birlikte çay içip dinlenme bankı", upgradeable = true),
        IsometricPropDef("birdbath", "Kuş Banyosu", "decor", 2, 0, "garden", 20, 2, baseSizeDp = 68f, description = "Kuşlar için serin taş havuz"),
        IsometricPropDef("fairy_lights", "Peri Işıkları", "decor", 1, 1, "garden", 25, 2, emitsLightAtNight = true, baseSizeDp = 74f, description = "Işıltılı bahçe direği"),
        IsometricPropDef("ceramic_pot", "Terracotta Saksı", "decor", 2, 1, "garden", 10, 1, baseSizeDp = 58f, description = "El yapımı toprak saksı"),
        IsometricPropDef("anadolu_amphora", "Anadolu Testisi", "decor", 2, 1, "garden", 18, 1, baseSizeDp = 62f, description = "Zikzak motifli el yapımı Anadolu terracotta amforası"),
        IsometricPropDef("fence", "Ahşap Çit", "decor", 3, 1, "garden", 8, 1, baseSizeDp = 66f, description = "Serbest konumlanabilen çit"),
        IsometricPropDef("blossom_bush", "Çiçekli Çalı", "nature", 3, 0, "garden", 12, 1, baseSizeDp = 74f, description = "Beyaz çiçekli dolgun çalı"),
        // G4 Nature Pack (CC0 Quaternius 3D models; sheet coords reuse matching nature sprites for 2D preview/tray)
        IsometricPropDef("maple_tree", "Kızıl Akçaağaç", "nature", 0, 0, "garden", 32, 1, baseSizeDp = 132f, description = "Kızıl yapraklarıyla avluya sıcaklık katan 3D akçaağaç"),
        IsometricPropDef("birch_tree", "Huş Ağacı", "nature", 1, 0, "garden", 28, 1, baseSizeDp = 124f, description = "Altın sarısı yapraklı ince gövdeli 3D huş ağacı"),
        IsometricPropDef("dead_tree", "Kuru Ağaç", "nature", 0, 0, "garden", 14, 1, baseSizeDp = 94f, description = "Budanmış dallarıyla rustik 3D kuru ağaç"),
        IsometricPropDef("flowering_bush", "Renkli Çiçekli Çalı", "nature", 3, 0, "garden", 16, 1, baseSizeDp = 76f, description = "Pembe, mavi, mor ve sarı çiçekler açan 3D dolgun çalı"),
        IsometricPropDef("leafy_bush", "Yapraklı Çalı", "nature", 3, 0, "garden", 12, 1, baseSizeDp = 74f, description = "Bahçe sınırları için sık yeşil yapraklı 3D çalı"),
        IsometricPropDef("wildflower_clump", "Kır Çiçeği Öbeği", "nature", 2, 1, "garden", 6, 1, baseSizeDp = 48f, description = "Kır bahçelerine renk katan karışık 3D çiçek öbeği"),
        IsometricPropDef("grass_tuft", "Çim Öbeği", "nature", 2, 1, "garden", 4, 1, baseSizeDp = 46f, description = "Doğal çayır dokusu için uzun 3D çim tutamı"),
        // G4 Part 2: Stylized Nature MegaKit (CC0 3D models)
        IsometricPropDef("common_tree_3", "Ulu Yeşil Ağaç", "nature", 0, 0, "garden", 34, 1, baseSizeDp = 132f, description = "Geniş taçlı gölgelik 3D orman ağacı"),
        IsometricPropDef("common_tree_5", "Geniş Taçlı Meşe", "nature", 0, 0, "garden", 36, 1, baseSizeDp = 134f, description = "Gür yapraklı geniş gölgelik 3D meşe ağacı"),
        IsometricPropDef("dead_tree_1", "Büyük Kuru Ağaç", "nature", 0, 0, "garden", 18, 1, baseSizeDp = 112f, description = "Yüksek dallarıyla etkileyici 3D kuru ağaç"),
        IsometricPropDef("pine_tree_1", "Kızılçam Ağacı", "nature", 1, 0, "garden", 30, 1, baseSizeDp = 128f, description = "Klasik konik taçlı 3D kızılçam ağacı"),
        IsometricPropDef("pine_tree_5", "İnce Orman Çamı", "nature", 1, 0, "garden", 26, 1, baseSizeDp = 132f, description = "Uzun gövdeli narin 3D orman çamı"),
        *com.example.ui.farm3d.PineVarietyCatalog.catalogVariants.map { v ->
            IsometricPropDef(v.accessoryId, v.label, "nature", 1, 0, "garden", v.price, 1, baseSizeDp = 128f, description = v.description)
        }.toTypedArray(),
        *com.example.ui.farm3d.NatureVarietyCatalog.catalogVariants.map { v ->
            val spriteCol = when {
                v.accessoryId == "birch_tree_silver" -> 1
                v.subCategory == "plants" -> 3
                else -> 0
            }
            val baseDp = if (v.subCategory == "trees") 128f else 76f
            IsometricPropDef(v.accessoryId, v.label, "nature", spriteCol, 0, "garden", v.price, 1, baseSizeDp = baseDp, description = v.description)
        }.toTypedArray(),
        IsometricPropDef("twisted_tree_3", "Bükümlü Masal Ağacı", "nature", 0, 0, "garden", 42, 2, baseSizeDp = 136f, description = "Masalsı kıvrımlı dallarıyla ihtişamlı 3D ağaç"),
        IsometricPropDef("bush_common", "Orman Çalısı", "nature", 3, 0, "garden", 12, 1, baseSizeDp = 74f, description = "Doğal görünümlü gür yeşil 3D çalı"),
        IsometricPropDef("bush_common_flowers", "Mavi Çiçekli Çalı", "nature", 3, 0, "garden", 16, 1, baseSizeDp = 76f, description = "Mavi kır çiçekleriyle süslü gür 3D çalı"),
        IsometricPropDef("flower_3_group", "Sarı Kır Çiçeği", "nature", 2, 1, "garden", 7, 1, baseSizeDp = 50f, description = "Altın sarısı kır çiçeği 3D kümesi"),
        IsometricPropDef("flower_4_group", "Beyaz Papatya Kümesi", "nature", 2, 1, "garden", 7, 1, baseSizeDp = 52f, description = "Uzun saplı beyaz papatya 3D demeti"),
        IsometricPropDef("clover_1", "Yonca Öbeği", "nature", 2, 1, "garden", 5, 1, baseSizeDp = 44f, description = "Taze yeşil 3D bahçe yoncası"),
        IsometricPropDef("fern_1", "Orman Eğrelti Otu", "nature", 3, 0, "garden", 9, 1, baseSizeDp = 64f, description = "Gölgelik köşeler için geniş yapraklı 3D eğrelti otu"),
        IsometricPropDef("grass_wispy_tall", "Tüylü Çayır Otu", "nature", 2, 1, "garden", 5, 1, baseSizeDp = 48f, description = "Rüzgârda salınan ince uzun 3D çayır otu"),
        IsometricPropDef("grass_common_tall", "Yüksek Çayır Otu", "nature", 2, 1, "garden", 5, 1, baseSizeDp = 50f, description = "Sık demetli doğal 3D uzun çayır otu"),
        IsometricPropDef("plant_1", "Geniş Yapraklı Bitki", "nature", 3, 0, "garden", 8, 1, baseSizeDp = 56f, description = "Gür yeşil yapraklı 3D bahçe bitkisi"),
        IsometricPropDef("rock_medium_1", "Yosunlu Büyük Kaya", "nature", 0, 1, "garden", 14, 1, baseSizeDp = 78f, description = "Bahçe sınırları için doğal yosunlu 3D kaya"),
        IsometricPropDef("rock_medium_2", "Yassı Bahçe Kayası", "nature", 0, 1, "garden", 12, 1, baseSizeDp = 74f, description = "Oturma ve gölet kenarı için geniş 3D yassı kaya"),
        IsometricPropDef("rock_medium_3", "Katmanlı Kaya", "nature", 0, 1, "garden", 16, 1, baseSizeDp = 82f, description = "Yüksek katmanlı doğal 3D peyzaj kayası"),
        IsometricPropDef("pebble_round_1", "Yuvarlak Çakıl", "nature", 0, 1, "garden", 4, 1, baseSizeDp = 46f, description = "Yol kenarları için yuvarlak 3D dere çakılları"),
        IsometricPropDef("pebble_round_4", "Dere Çakılı Kümesi", "nature", 0, 1, "garden", 4, 1, baseSizeDp = 46f, description = "Doğal yayılmış küçük 3D yuvarlak çakıl kümesi"),
        IsometricPropDef("pebble_square_1", "Köşeli Çakıl", "nature", 0, 1, "garden", 4, 1, baseSizeDp = 46f, description = "Doğal kırılmış küçük 3D taş parçaları"),
        IsometricPropDef("rock_path_round_small_1", "Yuvarlak Adım Taşı", "nature", 0, 1, "garden", 8, 1, baseSizeDp = 64f, description = "Bahçe patikaları için yuvarlak 3D adım taşları"),
        IsometricPropDef("rock_path_square_small_2", "Kare Adım Taşı", "nature", 0, 1, "garden", 8, 1, baseSizeDp = 62f, description = "Kare kesimli küçük 3D bahçe yürüyüş taşı"),
        IsometricPropDef("rock_path_square_wide", "Geniş Taş Yolu", "nature", 0, 1, "garden", 14, 1, baseSizeDp = 78f, description = "Avlu geçitleri için geniş 3D taş döşeme yolu"),
        IsometricPropDef("mushroom_common", "Orman Mantarı", "nature", 2, 1, "garden", 6, 1, baseSizeDp = 48f, description = "Klasik kırmızı benekli 3D orman mantarı"),
        IsometricPropDef("mushroom_laetiporus", "Kükürt Mantarı Kümesi", "nature", 2, 1, "garden", 9, 1, baseSizeDp = 56f, description = "Katmanlı turuncu-sarı 3D mantar kümesi"),
        IsometricPropDef("wishing_well", "Taş Kuyu", "nature", 2, 1, "garden", 45, 3, baseSizeDp = 98f, description = "Avluya nostalji katan çatılı kuyu"),
        IsometricPropDef("wheelbarrow", "El Arabası", "nature", 3, 1, "garden", 20, 2, baseSizeDp = 78f, description = "Bitki saksılarıyla dolu ahşap el arabası"),
        // New balanced shop bundle (Kamelya, lambalar, oturma setleri, çiçeklik)
        IsometricPropDef("gazebo", "Ahşap Kamelya", "custom", 0, 0, "garden", 120, 2, emitsLightAtNight = true, baseSizeDp = 96f, description = "Fenerli ve oturma sıralı gölgelik kamelya"),
        IsometricPropDef("lamp_post", "Lamba Direği", "custom", 0, 0, "garden", 45, 1, emitsLightAtNight = true, baseSizeDp = 70f, description = "Gece bahçeyi ısıtan klasik ferforje direk"),
        IsometricPropDef("fence_lamp", "Çit Lambası", "custom", 0, 0, "garden", 28, 1, emitsLightAtNight = true, baseSizeDp = 64f, description = "Çitlerin yanına yakışan sıcak cam lamba"),
        IsometricPropDef("lounge_set", "Koltuk Takımı", "custom", 0, 0, "garden", 85, 2, baseSizeDp = 88f, description = "Minderli 2'li bahçe koltuğu ve sehpa"),
        IsometricPropDef("patio_sofa_set", "Veranda Oturma Seti", "custom", 0, 0, "garden", 95, 2, baseSizeDp = 90f, description = "Örgü rattan L koltuk ve orta sehpa"),
        IsometricPropDef("garden_planter", "Çiçeklik Sandığı", "custom", 0, 0, "garden", 35, 1, baseSizeDp = 70f, description = "Kademeli ahşap saksılık ve rengarenk çiçekler"),
        // Barn props
        IsometricPropDef("hay_bale", "Saman Balyası", "nature", 0, 1, "barn", 10, 1, baseSizeDp = 74f, description = "Ahır için altın sarısı balyalar"),
        IsometricPropDef("water_trough", "Suluk", "nature", 1, 1, "barn", 15, 1, baseSizeDp = 76f, description = "At ve hayvanlar için su yalağı"),
        // House furniture (True 3D, 360° rotatable, Sv.1–Sv.3 upgradeable!)
        IsometricPropDef("fireplace", "Şömine", "furniture", 0, 0, "house", 40, 1, emitsLightAtNight = true, baseSizeDp = 82f, description = "Canlı alevli taş şömine (Sv.1–3)", upgradeable = true),
        IsometricPropDef("tv_stand", "Televizyon", "furniture", 1, 0, "house", 35, 1, emitsLightAtNight = true, baseSizeDp = 78f, description = "Battaniye altında film izleme (Sv.1–3)", upgradeable = true),
        IsometricPropDef("cozy_sofa", "Kanepe", "furniture", 2, 0, "house", 30, 1, baseSizeDp = 86f, description = "2 kişilik battaniyeli kanepe (Sv.1–3)", upgradeable = true),
        IsometricPropDef("coffee_table", "Sehpa", "furniture", 3, 0, "house", 15, 1, baseSizeDp = 64f, description = "Çay kupalı ahşap sehpa (Sv.1–3)", upgradeable = true),
        IsometricPropDef("double_bed", "Yatak", "furniture", 0, 1, "house", 45, 1, baseSizeDp = 92f, description = "2 kişilik rahat yatak (Sv.1–3)", upgradeable = true),
        IsometricPropDef("kitchen_counter", "Mutfak Tezgahı", "furniture", 1, 1, "house", 40, 1, baseSizeDp = 84f, description = "Ocaklı ve lavabolu mutfak (Sv.1–3)", upgradeable = true),
        IsometricPropDef("bathroom_sink", "Banyo Lavabosu", "furniture", 2, 1, "house", 25, 1, baseSizeDp = 66f, description = "Aynalı ve sabunluklu banyo lavabosu (Sv.1–3)", upgradeable = true),
        IsometricPropDef("toilet", "Klozet", "furniture", 2, 1, "house", 20, 1, baseSizeDp = 62f, description = "Standart seramik klozet (Sv.1–3)", upgradeable = true),
        IsometricPropDef("bathtub", "Banyo Küveti", "furniture", 3, 1, "house", 35, 1, baseSizeDp = 80f, description = "Duşlu porselen küvet (Sv.1–3)", upgradeable = true),
        IsometricPropDef("wardrobe", "Gardırop", "custom", 0, 0, "house", 40, 1, baseSizeDp = 82f, description = "Açılır kapaklı askılı yatak odası gardırobu"),
        IsometricPropDef("kitchen_water_barrel", "Mutfak Su Fıçısı", "custom", 0, 0, "house", 75, 1, baseSizeDp = 68f, description = "Mutfak yemek suyu deposu (kuyudan kovayla doldurulur)"),
        IsometricPropDef("garden_water_barrel", "Bahçe Su Fıçısı", "custom", 0, 0, "garden", 70, 1, baseSizeDp = 70f, description = "Bahçe sulama suyu deposu (kuyudan kovayla doldurulur)"),
        IsometricPropDef("woodshed", "Odunluk", "custom", 0, 0, "garden", 45, 1, baseSizeDp = 84f, description = "Ormandan kesilen kütüklerin tek tek biriktiği depo"),
        IsometricPropDef("corner_feed_bowl", "Yem Kabı", "custom", 0, 0, "barn", 20, 1, baseSizeDp = 58f, description = "Köşede hayvanların acıkınca kendi yiyebildiği ortak yem kabı"),
        IsometricPropDef("corner_water_bowl", "Su Kabı", "custom", 0, 0, "barn", 20, 1, baseSizeDp = 58f, description = "Köşede hayvanların susayınca kendi içebildiği ortak su kabı"),
        IsometricPropDef("rug_living", "Salon Halısı", "furniture", 0, 0, "house", 20, 1, baseSizeDp = 82f, description = "Dokuma desenli geniş salon halısı"),
        IsometricPropDef("rug_bedroom", "Yatak Odası Halısı", "furniture", 0, 0, "house", 18, 1, baseSizeDp = 76f, description = "Yumuşak adaçayı tonlu yatak odası halısı"),
        IsometricPropDef("rug_bathroom", "Banyo Paspası", "furniture", 0, 0, "house", 12, 1, baseSizeDp = 62f, description = "Su emici mavi banyo paspası"),
        IsometricPropDef("nightstand", "Komodin ve Lamba", "furniture", 0, 0, "house", 22, 1, emitsLightAtNight = true, baseSizeDp = 62f, description = "Çekmeceli komodin ve sıcak abajur lamba"),
        IsometricPropDef("wall_art_botanical", "Botanik Tablo", "furniture", 0, 0, "house", 16, 1, baseSizeDp = 58f, description = "Çerçeveli botanik duvar tablosu"),
        IsometricPropDef("wall_art_landscape", "Manzara Tablosu", "furniture", 0, 0, "house", 18, 1, baseSizeDp = 62f, description = "Altın çerçeveli manzara duvar tablosu"),
        IsometricPropDef("bathroom_mirror", "Banyo Aynası", "furniture", 0, 0, "house", 18, 1, baseSizeDp = 60f, description = "Ahşap çerçeveli parlak banyo aynası"),
        IsometricPropDef("shower_head", "Duş Başlığı", "furniture", 0, 0, "house", 20, 1, baseSizeDp = 62f, description = "Krom borulu duvar duş başlığı"),
        IsometricPropDef("towel_shelf", "Havlu Rafı", "furniture", 0, 0, "house", 15, 1, baseSizeDp = 58f, description = "Rulo havlulu ahşap banyo rafı"),
        IsometricPropDef("retro_fridge", "Retro Buzdolabı", "furniture", 0, 0, "house", 55, 1, baseSizeDp = 76f, description = "Nane yeşili retro mutfak buzdolabı"),
        IsometricPropDef("upper_cabinet", "Mutfak Üst Dolabı", "furniture", 0, 0, "house", 28, 1, baseSizeDp = 68f, description = "Duvara monte çift kapaklı mutfak dolabı"),
        IsometricPropDef("range_hood", "Davlumbaz", "furniture", 0, 0, "house", 30, 1, baseSizeDp = 66f, description = "Paslanmaz çelik mutfak davlumbazı"),
        IsometricPropDef("kitchen_chair", "Mutfak Sandalyesi", "furniture", 0, 0, "house", 22, 1, baseSizeDp = 60f, description = "Mutfakta oturulabilen ahşap sandalye"),
        IsometricPropDef("light_switch", "Işık Anahtarı", "furniture", 0, 0, "house", 10, 1, emitsLightAtNight = true, baseSizeDp = 42f, description = "Ev ışıklarını açıp kapatan duvar anahtarı"),
        IsometricPropDef("bookshelf", "Köşe Kitaplık", "furniture", 0, 0, "house", 32, 1, baseSizeDp = 74f, description = "Raflı ve kitaplı ahşap salon kitaplığı"),
        IsometricPropDef("curtain", "Perde", "furniture", 0, 0, "house", 18, 1, baseSizeDp = 64f, description = "Pencere üstüne yerleştirilen açılır kapanır kumaş perde"),
        IsometricPropDef("dining_table", "Yemek Masası", "furniture", 0, 0, "house", 48, 1, baseSizeDp = 78f, description = "Pişen yemekleri servis edebileceğin ahşap yemek masası"),
        IsometricPropDef("kitchen_bar", "Amerikan Bar", "furniture", 0, 0, "house", 54, 1, baseSizeDp = 78f, description = "Tabureli Amerikan mutfak barı ve servis tezgahı"),
        IsometricPropDef("straight_stairs", "Düz Merdiven", "structure", 0, 0, "house", 35, 1, baseSizeDp = 82f, description = "2. kata çıkan korkuluklu düz ahşap merdiven"),
        IsometricPropDef("u_turn_stairs", "Dönüşlü Merdiven", "structure", 0, 0, "house", 45, 1, baseSizeDp = 82f, description = "Yarım kat yükselip sahanlıktan dönerek 2. kata çıkan ahşap merdiven"),
        IsometricPropDef("climb_ladder", "Tırmanma Merdiveni", "structure", 0, 0, "house", 20, 1, baseSizeDp = 64f, description = "Dar alanlar ve özel yapılar için tırmanılabilir merdiven")
    ) + PendingPackCatalog.placeablePropDefs() + InteriorCc0PackCatalog.placeablePropDefs()

    fun upgradeCostForLevel(currentLevel: Long): Int = when (currentLevel) {
        1L -> 35
        2L -> 65
        else -> 999
    }

    // Pending-license packs (PendingPackCatalog) extend these decor category sets so the
    // 279 in-game pending props surface in the decorate menus automatically.
    private val natureTreePropIds = setOf(
        "tree_apple", "tree_orange", "tree_cherry", "tree_lemon", "tree_peach", "oak_tree", "cypress_tree",
        "maple_tree", "birch_tree", "dead_tree", "dead_tree_1",
        "common_tree_3", "common_tree_5", "pine_tree_1", "pine_tree_5", "twisted_tree_3"
    ) + com.example.ui.farm3d.PineVarietyCatalog.allCatalogIds() +
        com.example.ui.farm3d.NatureVarietyCatalog.treeCatalogIds() +
        PendingPackCatalog.idsIn("nature", "trees").toSet()
    private val naturePlantPropIds = setOf(
        "blossom_bush", "flowering_bush", "leafy_bush", "wildflower_clump", "grass_tuft",
        "bush_common", "bush_common_flowers", "flower_3_group", "flower_4_group",
        "clover_1", "fern_1", "grass_wispy_tall", "grass_common_tall", "plant_1",
        "mushroom_common", "mushroom_laetiporus"
    ) + com.example.ui.farm3d.NatureVarietyCatalog.plantCatalogIds() + PendingPackCatalog.idsIn("nature", "plants").toSet()
    private val natureRockPropIds = setOf(
        "rock_medium_1", "rock_medium_2", "rock_medium_3",
        "pebble_round_1", "pebble_round_4", "pebble_square_1",
        "rock_path_round_small_1", "rock_path_square_small_2", "rock_path_square_wide"
    ) + PendingPackCatalog.idsIn("nature", "rocks").toSet()
    private val gardenFurniturePropIds = setOf(
        "bench", "gazebo", "lounge_set", "patio_sofa_set", "fence"
    ) + PendingPackCatalog.idsIn("garden", "furniture").toSet()
    private val gardenPotsPropIds = setOf(
        "garden_planter", "ceramic_pot", "anadolu_amphora", "birdbath"
    ) + PendingPackCatalog.idsIn("garden", "pots").toSet()
    private val gardenLightingPropIds = setOf(
        "lantern", "fairy_lights", "lamp_post", "fence_lamp"
    ) + PendingPackCatalog.idsIn("garden", "lighting").toSet()
    private val gardenUtilityPropIds = setOf(
        "sprinkler", "wishing_well", "wheelbarrow", "garden_water_barrel", "woodshed"
    ) + PendingPackCatalog.idsIn("garden", "utility").toSet()
    private val houseLivingPropIds = setOf(
        "cozy_sofa", "fireplace", "tv_stand", "coffee_table", "bookshelf", "rug_living"
    ) + PendingPackCatalog.idsIn("house", "living").toSet() + InteriorCc0PackCatalog.idsIn("living").toSet()
    private val houseKitchenPropIds = setOf(
        "kitchen_counter", "retro_fridge", "upper_cabinet", "range_hood",
        "dining_table", "kitchen_bar", "kitchen_chair", "kitchen_water_barrel"
    ) + PendingPackCatalog.idsIn("house", "kitchen").toSet() + InteriorCc0PackCatalog.idsIn("kitchen").toSet()
    private val houseBedroomPropIds = setOf(
        "double_bed", "wardrobe", "nightstand", "rug_bedroom"
    ) + PendingPackCatalog.idsIn("house", "bedroom").toSet() + InteriorCc0PackCatalog.idsIn("bedroom").toSet()
    private val houseBathroomPropIds = setOf(
        "bathtub", "bathroom_sink", "toilet", "shower_head",
        "bathroom_mirror", "towel_shelf", "rug_bathroom"
    ) + InteriorCc0PackCatalog.idsIn("bathroom").toSet()
    private val houseStructurePropIds = setOf(
        "curtain", "wall_art_botanical", "wall_art_landscape", "light_switch"
    ) + InteriorCc0PackCatalog.idsIn("structure").toSet()

    private val subCategorySortOrder = mapOf(
        "trees" to 0,
        "plants" to 1,
        "rocks" to 2,
        "furniture" to 0,
        "pots" to 1,
        "lighting" to 2,
        "utility" to 3,
        "living" to 0,
        "kitchen" to 1,
        "bedroom" to 2,
        "bathroom" to 3,
        "structure" to 4
    )

    fun decorCategories(
        includeNatureTextures: Boolean,
        includeOutfits: Boolean
    ): List<DecorCategoryDef> = buildList {
        add(
            DecorCategoryDef(
                id = "nature",
                label = "Ağaç & Doğa",
                subCategories = listOf(
                    DecorSubCategoryDef("all", "Tümü"),
                    DecorSubCategoryDef("trees", "Ağaçlar"),
                    DecorSubCategoryDef("plants", "Çalı & Çiçek"),
                    DecorSubCategoryDef("rocks", "Kaya & Taş")
                )
            )
        )
        if (includeNatureTextures) {
            add(DecorCategoryDef(id = "nature_textures", label = "Doğa Dokuları"))
        }
        add(
            DecorCategoryDef(
                id = "garden",
                label = "Bahçe",
                subCategories = listOf(
                    DecorSubCategoryDef("all", "Tümü"),
                    DecorSubCategoryDef("furniture", "Oturma & Yapı"),
                    DecorSubCategoryDef("pots", "Saksı & Dekor"),
                    DecorSubCategoryDef("lighting", "Aydınlatma"),
                    DecorSubCategoryDef("utility", "Tarım & Su")
                )
            )
        )
        add(
            DecorCategoryDef(
                id = "house",
                label = "Ev İçi",
                subCategories = listOf(
                    DecorSubCategoryDef("all", "Tümü"),
                    DecorSubCategoryDef("living", "Salon"),
                    DecorSubCategoryDef("kitchen", "Mutfak"),
                    DecorSubCategoryDef("bedroom", "Yatak Odası"),
                    DecorSubCategoryDef("bathroom", "Banyo"),
                    DecorSubCategoryDef("structure", "Duvar Dekoru")
                )
            )
        )
        add(DecorCategoryDef(id = "barn", label = "Ahır"))
        if (includeOutfits) {
            add(DecorCategoryDef(id = "outfit", label = "Kıyafetler"))
        }
    }

    fun decorCategoryForProp(propId: String): String = when {
        propId in natureTreePropIds || propId in naturePlantPropIds || propId in natureRockPropIds -> "nature"
        propId in gardenFurniturePropIds || propId in gardenPotsPropIds ||
            propId in gardenLightingPropIds || propId in gardenUtilityPropIds -> "garden"
        propId in houseLivingPropIds || propId in houseKitchenPropIds ||
            propId in houseBedroomPropIds || propId in houseBathroomPropIds ||
            propId in houseStructurePropIds -> "house"
        else -> when (propById(propId).category) {
            "tree" -> "nature"
            "barn" -> "barn"
            "house" -> "house"
            else -> "garden"
        }
    }

    fun decorSubCategoryForProp(propId: String): String = when (propId) {
        in natureTreePropIds -> "trees"
        in naturePlantPropIds -> "plants"
        in natureRockPropIds -> "rocks"
        in gardenFurniturePropIds -> "furniture"
        in gardenPotsPropIds -> "pots"
        in gardenLightingPropIds -> "lighting"
        in gardenUtilityPropIds -> "utility"
        in houseLivingPropIds -> "living"
        in houseKitchenPropIds -> "kitchen"
        in houseBedroomPropIds -> "bedroom"
        in houseBathroomPropIds -> "bathroom"
        in houseStructurePropIds -> "structure"
        else -> "all"
    }

    fun propsForDecorCategory(categoryId: String, subCategoryId: String = "all"): List<IsometricPropDef> {
        val catProps = placeableProps.filter { !isStairProp(it.id) && decorCategoryForProp(it.id) == categoryId }
        val filtered = if (subCategoryId == "all") {
            catProps
        } else {
            catProps.filter { decorSubCategoryForProp(it.id) == subCategoryId }
        }
        return filtered.sortedBy { subCategorySortOrder[decorSubCategoryForProp(it.id)] ?: 99 }
    }

    fun propById(id: String): IsometricPropDef {
        return placeableProps.firstOrNull { it.id == id }
            ?: if (id == "apple_tree") placeableProps.first { it.id == "tree_apple" }
            else placeableProps.first { it.id == "lantern" }
    }

    fun xpRequiredForLevel(level: Long): Long = 100L + (level - 1L).coerceAtLeast(0L) * 80L

    fun levelFromXp(xp: Long): Pair<Long, Float> {
        var rem = xp.coerceAtLeast(0L)
        var lvl = 1L
        while (lvl < 50L) {
            val need = xpRequiredForLevel(lvl)
            if (rem < need) {
                return Pair(lvl, (rem.toFloat() / need.toFloat()).coerceIn(0f, 1f))
            }
            rem -= need
            lvl++
        }
        return Pair(50L, 1f)
    }

    fun petRoutineLabel(routineState: String): String = when (routineState) {
        "sleep" -> "Uyuyor 💤"
        "drink" -> "Su İçiyor 💧"
        "potty" -> "Tuvalet Zamanı 🌿"
        "eat" -> "Otluyor 🌾"
        "rest" -> "Dinleniyor ☀️"
        else -> "Geziyor 🐾"
    }

    fun defaultMessSpotForPet(pet: GardenPet): Pair<Double, Double> {
        return when (pet.species) {
            "horse" -> 0.84 to 0.37
            "cat" -> 0.33 to 0.25
            "dog" -> 0.72 to 0.63
            "chicken" -> 0.78 to 0.64
            else -> 0.85 to 0.58
        }
    }

    const val PET_DAY_MS: Long = 24L * 60L * 60L * 1000L

    /**
     * Computes live 24-hour pet hunger (energy), thirst, and hygiene levels from timestamps
     * so feeding/watering/cleaning lasts a full 24 hours instead of draining in minutes!
     */
    fun computeLivePetLevels(pet: GardenPet, nowMs: Long = System.currentTimeMillis()): Triple<Long, Long, Long> {
        val fedBase = pet.lastFedAt?.toDate()?.time ?: pet.lastCaredAt?.toDate()?.time ?: pet.updatedAt?.toDate()?.time ?: nowMs
        val waterBase = pet.lastWateredAt?.toDate()?.time ?: pet.lastCaredAt?.toDate()?.time ?: pet.updatedAt?.toDate()?.time ?: nowMs
        val cleanBase = pet.lastCleanedAt?.toDate()?.time ?: pet.lastCaredAt?.toDate()?.time ?: pet.updatedAt?.toDate()?.time ?: nowMs

        val fedFrac = ((nowMs - fedBase).coerceAtLeast(0L).toDouble() / PET_DAY_MS.toDouble()).coerceIn(0.0, 1.0)
        val waterFrac = ((nowMs - waterBase).coerceAtLeast(0L).toDouble() / PET_DAY_MS.toDouble()).coerceIn(0.0, 1.0)
        val cleanFrac = ((nowMs - cleanBase).coerceAtLeast(0L).toDouble() / PET_DAY_MS.toDouble()).coerceIn(0.0, 1.0)

        val liveEnergy = (pet.energy - (fedFrac * 92.0).toLong()).coerceIn(5L, 100L)
        val liveThirst = (pet.thirst - (waterFrac * 94.0).toLong()).coerceIn(5L, 100L)
        val liveHygiene = (pet.hygiene - (cleanFrac * 80.0).toLong()).coerceIn(10L, 100L)
        return Triple(liveEnergy, liveThirst, liveHygiene)
    }

    data class PetRoutineStep(
        val energy: Long,
        val thirst: Long,
        val hygiene: Long,
        val routineState: String,
        val needsClean: Boolean,
        val messPosX: Double,
        val messPosY: Double,
        val waterConsumed: Double,
        val cornerFeedConsumed: Double = 0.0,
        val cornerWaterConsumed: Double = 0.0
    )

    fun evaluatePetRoutineTick(
        pet: GardenPet,
        waterTroughLevel: Double,
        cornerFeedBowlLevel: Double = 1.0,
        cornerWaterBowlLevel: Double = 1.0,
        nowMs: Long = System.currentTimeMillis()
    ): PetRoutineStep {
        val (liveEnergy, liveThirst, liveHygiene) = computeLivePetLevels(pet, nowMs)
        var nextEnergy = liveEnergy
        var nextThirst = liveThirst
        var nextHygiene = liveHygiene
        var nextState = pet.routineState
        var nextNeedsClean = pet.needsClean
        var nextMessX = pet.messPosX
        var nextMessY = pet.messPosY
        var waterConsumed = 0.0
        var cornerFeedConsumed = 0.0
        var cornerWaterConsumed = 0.0

        val nextPoopMs = pet.nextPoopAt?.toDate()?.time ?: ((pet.lastCleanedAt?.toDate()?.time ?: nowMs) + PET_DAY_MS)
        val canPoop = !pet.needsClean && nowMs >= nextPoopMs

        val availWater = if (pet.species == "horse") waterTroughLevel else maxOf(cornerWaterBowlLevel, waterTroughLevel)
        when {
            nextThirst <= 22L && availWater > 0.06 -> {
                nextThirst = 96L
                nextState = "drink"
                if (pet.species == "horse" && waterTroughLevel > 0.06) {
                    waterConsumed = 0.14
                } else if (cornerWaterBowlLevel > 0.06) {
                    cornerWaterConsumed = 0.12
                } else {
                    waterConsumed = 0.14
                }
            }
            nextEnergy <= 22L && cornerFeedBowlLevel > 0.06 -> {
                nextEnergy = 96L
                nextState = "eat"
                cornerFeedConsumed = 0.14
            }
            canPoop -> {
                val spot = defaultMessSpotForPet(pet)
                nextNeedsClean = true
                nextMessX = spot.first
                nextMessY = spot.second
                nextHygiene = (nextHygiene - 22L).coerceAtLeast(15L)
                nextState = "potty"
            }
            nextEnergy <= 30L -> nextState = "sleep"
            else -> nextState = "wander"
        }

        return PetRoutineStep(
            energy = nextEnergy,
            thirst = nextThirst,
            hygiene = nextHygiene,
            routineState = nextState,
            needsClean = nextNeedsClean,
            messPosX = nextMessX,
            messPosY = nextMessY,
            waterConsumed = waterConsumed,
            cornerFeedConsumed = cornerFeedConsumed,
            cornerWaterConsumed = cornerWaterConsumed
        )
    }
}
