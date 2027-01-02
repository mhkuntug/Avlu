package com.example.data.model

// GitHub - AI Studio synchronization test (2026-12-22). No gameplay changes.

import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.sin

const val GARDEN_GRID_COLS = 15
const val GARDEN_GRID_ROWS = 14
const val GARDEN_TOTAL_SLOTS = GARDEN_GRID_COLS * GARDEN_GRID_ROWS

data class PlantSpecies(
    val id: String,
    val name: String,
    val emoji: String,
    val petalColor: Color,
    val leafColor: Color,
    val seedCost: Int,
    val harvestReward: Int,
    val spriteCol: Int,
    val spriteRow: Int,
    val description: String
)

data class GardenAccessory(
    val id: String,
    val name: String,
    val emoji: String,
    val tintColor: Color,
    val cost: Int,
    val spriteCol: Int,
    val spriteRow: Int,
    val emitsLightAtNight: Boolean = false,
    val description: String
)

data class AvatarPreset(
    val id: String,
    val name: String,
    val styleNote: String,
    val spriteCol: Int,
    val spriteRow: Int,
    val accentColor: Color
)

enum class FarmTool(val id: String, val label: String, val shortHint: String) {
    HAND("hand", "Gezin", "İncele veya olgun ekini hasat et"),
    PICKAXE("pickaxe", "Kazma", "Çimeni kaz veya kurumuş ekini temizle"),
    RAKE("rake", "Tırmık", "Toprağı havalandırıp verimli yap"),
    FERTILIZER("fertilizer", "Gübre", "Toprağı zenginleştirip büyümeyi hızlandır"),
    WATERING_CAN("watering_can", "İbrik", "Ekinleri sulayıp taze tut"),
    SEED("seed", "Tohum", "Boş toprağa yeni bitki ek"),
    DECOR("decor", "Dekor", "Bahçeye çizimli eşya yerleştir")
}

enum class OfflineRoutine(
    val id: String,
    val label: String,
    val actionKey: String,
    val targetX: Double,
    val targetY: Double,
    val description: String
) {
    SLEEP("sleep", "Köşede Uyu", "sleep", 0.14, 0.30, "Çevrimdışıyken minderinde Zzz ile uyur"),
    STUDY("study", "Masada Çalış", "study", 0.86, 0.31, "Köşe çalışma masasında lamba ışığında ders çalışır"),
    TEA("tea", "Bankta Dinlen", "tea", 0.24, 0.90, "Ahşap bankta sıcak çayını yudumlar"),
    WANDER("wander", "Bahçeyi İzle", "idle", 0.50, 0.34, "Çiftlik evinin önünde çiçekleri gözler");

    companion object {
        fun byId(id: String): OfflineRoutine = entries.firstOrNull { it.id == id } ?: SLEEP
    }
}

enum class CropHealthState(
    val label: String,
    val saturation: Float,
    val wiltDegrees: Float,
    val canGrow: Boolean,
    val canWater: Boolean,
    val tintColor: Color
) {
    FRESH("Canlı", 1f, 0f, true, true, Color.Transparent),
    PAUSED("Susuz · Durdu", 0.84f, -2f, false, true, Color(0x18B58A44)),
    FADING("Soluyor", 0.50f, -6f, false, true, Color(0x389D7A3C)),
    CRITICAL("Çok Solgun", 0.24f, -11f, false, true, Color(0x5A7C592C)),
    WITHERED("Kurudu", 0.08f, -16f, false, false, Color(0x885C4327))
}

data class PlotHealthReport(
    val state: CropHealthState,
    val hoursSinceWater: Double,
    val hoursUntilNextStage: Double
)

enum class DayPhase(val label: String) {
    DAWN("Şafak"),
    DAY("Gündüz"),
    DUSK("Gün Batımı"),
    NIGHT("Gece")
}

data class GardenAtmosphere(
    val phase: DayPhase,
    val cycleProgress: Float,
    val isNightVisual: Boolean,
    val lightGlowStrength: Float,
    val overlayColor: Color,
    val label: String,
    val remainingPhaseMinutes: Int
)

object GardenClockEngine {
    // 6-hour deterministic full cycle (0..0.125 Dawn, 0.125..0.50 Day, 0.50..0.625 Dusk, 0.625..1.0 Night)
    const val CYCLE_MS: Long = 6L * 60L * 60L * 1000L
    const val HOUR_MS: Long = 60L * 60L * 1000L
    const val OFFLINE_THRESHOLD_MS: Long = 2L * 60L * 1000L

    fun computeAtmosphere(gardenMood: String, nowMs: Long = System.currentTimeMillis()): GardenAtmosphere {
        return when (gardenMood) {
            "day" -> GardenAtmosphere(
                phase = DayPhase.DAY,
                cycleProgress = 0.30f,
                isNightVisual = false,
                lightGlowStrength = 0f,
                overlayColor = Color(0x0AFFD580),
                label = "Gündüz (Önizleme)",
                remainingPhaseMinutes = 0
            )
            "night" -> GardenAtmosphere(
                phase = DayPhase.NIGHT,
                cycleProgress = 0.80f,
                isNightVisual = true,
                lightGlowStrength = 1f,
                overlayColor = Color(0x6E131D33),
                label = "Gece (Önizleme)",
                remainingPhaseMinutes = 0
            )
            else -> {
                val p = ((nowMs % CYCLE_MS).toFloat() / CYCLE_MS.toFloat()).coerceIn(0f, 1f)
                when {
                    p < 0.125f -> {
                        val t = p / 0.125f
                        val rem = (((0.125f - p) * CYCLE_MS) / 60_000f).toInt().coerceAtLeast(1)
                        GardenAtmosphere(
                            phase = DayPhase.DAWN,
                            cycleProgress = p,
                            isNightVisual = t < 0.45f,
                            lightGlowStrength = (1f - t) * 0.7f,
                            overlayColor = lerpColor(Color(0x5A232445), Color(0x2EFFB478), t),
                            label = "Şafak",
                            remainingPhaseMinutes = rem
                        )
                    }
                    p < 0.50f -> {
                        val t = (p - 0.125f) / 0.375f
                        val rem = (((0.50f - p) * CYCLE_MS) / 60_000f).toInt().coerceAtLeast(1)
                        val sunWarmth = sin(t * PI).toFloat() * 0.08f
                        GardenAtmosphere(
                            phase = DayPhase.DAY,
                            cycleProgress = p,
                            isNightVisual = false,
                            lightGlowStrength = 0f,
                            overlayColor = Color(0xFFFFE59E).copy(alpha = sunWarmth),
                            label = "Gündüz",
                            remainingPhaseMinutes = rem
                        )
                    }
                    p < 0.625f -> {
                        val t = (p - 0.50f) / 0.125f
                        val rem = (((0.625f - p) * CYCLE_MS) / 60_000f).toInt().coerceAtLeast(1)
                        GardenAtmosphere(
                            phase = DayPhase.DUSK,
                            cycleProgress = p,
                            isNightVisual = t > 0.55f,
                            lightGlowStrength = t * 0.9f,
                            overlayColor = lerpColor(Color(0x36E88C4B), Color(0x5E1F203D), t),
                            label = "Gün Batımı",
                            remainingPhaseMinutes = rem
                        )
                    }
                    else -> {
                        val rem = (((1.0f - p) * CYCLE_MS) / 60_000f).toInt().coerceAtLeast(1)
                        GardenAtmosphere(
                            phase = DayPhase.NIGHT,
                            cycleProgress = p,
                            isNightVisual = true,
                            lightGlowStrength = 1f,
                            overlayColor = Color(0x6C121B31),
                            label = "Gece",
                            remainingPhaseMinutes = rem
                        )
                    }
                }
            }
        }
    }

    /**
     * Real-world clock drought calculation:
     * Day 0 (<24h): Fresh, grows normally
     * Day 1 (24-48h): Growth pauses
     * Day 2 (48-72h): Color begins fading
     * Day 3 (72-96h): Severely faded & drooping
     * Day 4 (>=96h): Completely dried out — must clear with Pickaxe
     */
    fun evaluatePlotHealth(plot: GardenPlot, nowMs: Long = System.currentTimeMillis()): PlotHealthReport {
        val lastMs = plot.lastWateredAt?.toDate()?.time
            ?: plot.updatedAt?.toDate()?.time
            ?: plot.createdAt?.toDate()?.time
            ?: nowMs
        val rawElapsedHours = ((nowMs - lastMs).coerceAtLeast(0L)).toDouble() / HOUR_MS.toDouble()
        val elapsedHours = if (plot.isFertilized(nowMs)) rawElapsedHours / 1.5 else rawElapsedHours
        val state = when {
            elapsedHours >= 96.0 -> CropHealthState.WITHERED
            elapsedHours >= 72.0 -> CropHealthState.CRITICAL
            elapsedHours >= 48.0 -> CropHealthState.FADING
            elapsedHours >= 24.0 -> CropHealthState.PAUSED
            else -> CropHealthState.FRESH
        }
        val nextThreshold = when {
            elapsedHours < 24.0 -> 24.0
            elapsedHours < 48.0 -> 48.0
            elapsedHours < 72.0 -> 72.0
            elapsedHours < 96.0 -> 96.0
            else -> elapsedHours
        }
        return PlotHealthReport(
            state = state,
            hoursSinceWater = elapsedHours,
            hoursUntilNextStage = (nextThreshold - elapsedHours).coerceAtLeast(0.0)
        )
    }

    private fun lerpColor(start: Color, end: Color, t: Float): Color {
        val c = t.coerceIn(0f, 1f)
        return Color(
            red = start.red + (end.red - start.red) * c,
            green = start.green + (end.green - start.green) * c,
            blue = start.blue + (end.blue - start.blue) * c,
            alpha = start.alpha + (end.alpha - start.alpha) * c
        )
    }
}

object GardenCatalog {
    val stageNames = listOf("Tohum", "Filiz", "Tomurcuk", "Olgun")

    fun plotDisplayName(speciesId: String, bitten: Boolean = false): String {
        val sp = plantById(speciesId)
        return if (bitten) "Yenmiş ${sp.name}" else sp.name
    }

    fun plotDisplayTitleWithEmoji(speciesId: String, bitten: Boolean = false): String {
        val sp = plantById(speciesId)
        return if (bitten) "Yenmiş ${sp.emoji} ${sp.name}" else "${sp.emoji} ${sp.name}"
    }

    val plants: List<PlantSpecies> = listOf(
        PlantSpecies("lavender", "Lavanta", "🪻", Color(0xFF9A7EC2), Color(0xFF6B8A6E), 0, 25, 0, 0, "Sakinleştirici mor kokulu avlu bitkisi"),
        PlantSpecies("daisy", "Papatya", "🌼", Color(0xFFF3D56E), Color(0xFF5D8A5E), 0, 20, 1, 0, "Güneşi seven neşeli beyaz çiçekler"),
        PlantSpecies("strawberry", "Çilek", "🍓", Color(0xFFD65E5E), Color(0xFF4D7F4F), 10, 35, 2, 0, "Birlikte paylaşmalık tatlı bahçe meyvesi"),
        PlantSpecies("succulent", "Sukulent", "🪴", Color(0xFF7CA79A), Color(0xFF5F8D80), 10, 30, 3, 0, "Az suyla bile zarifçe büyüyen rozet"),
        PlantSpecies("cherry_blossom", "Kiraz Çiçeği", "🌸", Color(0xFFE7A2B1), Color(0xFF6E8B6B), 20, 45, 0, 1, "Bahar esintili pembe yapraklar"),
        PlantSpecies("rosemary", "Biberiye", "🌿", Color(0xFF6A9471), Color(0xFF4A6E50), 15, 35, 1, 1, "Taze aromalı Akdeniz dalı"),
        PlantSpecies("sunflower", "Ayçiçeği", "🌻", Color(0xFFE6A732), Color(0xFF587F4D), 20, 50, 2, 1, "Avluyu aydınlatan sıcak dev çiçek"),
        PlantSpecies("bonsai", "Bonsai", "🌳", Color(0xFF4F6D5A), Color(0xFF3E5A48), 35, 70, 3, 1, "Sabırla birlikte şekillenen minyatür ağaç"),
        PlantSpecies("corn", "Mısır", "🌽", Color(0xFFEBC548), Color(0xFF548A45), 12, 32, 2, 1, "Taze hasat edilince mutfakta patlatılır"),
        // G4 Part 2b: Ultimate Crops (CC0 3D growth-stage models)
        PlantSpecies("tomato", "Domates", "🍅", Color(0xFFD94A38), Color(0xFF4F8A45), 10, 34, -1, -1, "Güneşte kızarmış sulu bahçe domatesi"),
        PlantSpecies("pumpkin", "Bal Kabağı", "🎃", Color(0xFFE07D2B), Color(0xFF4E8242), 18, 48, -1, -1, "Sonbahar tariflerinin tatlı turuncu kabağı"),
        PlantSpecies("wheat", "Buğday", "🌾", Color(0xFFE2BE56), Color(0xFF6B8E44), 6, 24, -1, -1, "Altın başaklı taze çiftlik buğdayı"),
        PlantSpecies("lettuce", "Marul", "🥬", Color(0xFF7BB858), Color(0xFF4F8D48), 8, 28, -1, -1, "Çıtır yapraklı taze salata yeşilliği"),
        PlantSpecies("watermelon", "Karpuz", "🍉", Color(0xFFE0575E), Color(0xFF427D44), 22, 56, -1, -1, "Yaz sıcağını ferahlatan tatlı karpuz"),
        PlantSpecies("rice", "Pirinç", "🍚", Color(0xFFEAE4C8), Color(0xFF64964B), 10, 32, -1, -1, "Bereketli beyaz çiftlik pirinci"),
        PlantSpecies("bush_berries", "Böğürtlen", "🫐", Color(0xFF6955A6), Color(0xFF4D804C), 16, 44, -1, -1, "Tatlı orman meyveleri veren çalı ekini")
    )

    val accessories: List<GardenAccessory> = listOf(
        GardenAccessory("lantern", "Taş Fener", "🏮", Color(0xFFE2A858), 0, 0, 0, emitsLightAtNight = true, description = "Akşamları avluyu yumuşakça aydınlatır"),
        GardenAccessory("bench", "Ahşap Bank", "🪑", Color(0xFFA27651), 15, 1, 0, description = "Birlikte çay içip dinlenme köşesi"),
        GardenAccessory("birdbath", "Kuş Banyosu", "⛲", Color(0xFF7CA7B8), 20, 2, 0, description = "Serçeler için serin taş havuz"),
        GardenAccessory("study_desk", "Çalışma Masası", "📚", Color(0xFFB3834E), 25, 3, 0, emitsLightAtNight = true, description = "Çevrimdışıyken ders çalışılan lambalı masa"),
        GardenAccessory("sleep_mat", "Uyku Minderi", "🛏️", Color(0xFF8AA184), 20, 0, 1, description = "Köşede dinlenip uyuma minderi"),
        GardenAccessory("fairy_lights", "Peri Işıkları", "✨", Color(0xFFF3D56E), 25, 1, 1, emitsLightAtNight = true, description = "Sıcak parıltılı ışık direği"),
        GardenAccessory("ceramic_pot", "Seramik Saksı", "🏺", Color(0xFFC4714F), 10, 2, 1, description = "El yapımı terracotta sardunya saksısı"),
        GardenAccessory("anadolu_amphora", "Anadolu Testisi", "🏺", Color(0xFFC96E4B), 18, 2, 1, description = "Zikzak motifli el yapımı Anadolu terracotta amforası"),
        GardenAccessory("fence", "Ahşap Çit", "🪵", Color(0xFF9C7E63), 10, 3, 1, description = "Parselleri çevreleyen ahşap sınır"),
        // G4 Nature Pack (CC0 3D models) — emoji icons in the decor tray, sheet sprites in the 2D preview
        GardenAccessory("maple_tree", "Kızıl Akçaağaç", "🍁", Color(0xFFC64A32), 32, -1, -1, description = "Kızıl yapraklarıyla avluya sıcaklık katan akçaağaç"),
        GardenAccessory("birch_tree", "Huş Ağacı", "🌳", Color(0xFFD9B93C), 28, -1, -1, description = "Altın sarısı yapraklı ince gövdeli huş ağacı"),
        GardenAccessory("dead_tree", "Kuru Ağaç", "🪵", Color(0xFF8A6F5A), 14, -1, -1, description = "Budanmış dallarıyla rustik kuru ağaç"),
        GardenAccessory("flowering_bush", "Renkli Çiçekli Çalı", "🌺", Color(0xFFD66C88), 16, -1, -1, description = "Pembe, mavi, mor ve sarı çiçekler açan dolgun çalı"),
        GardenAccessory("leafy_bush", "Yapraklı Çalı", "🌿", Color(0xFF5E9A57), 12, -1, -1, description = "Bahçe sınırları için sık yeşil yapraklı çalı"),
        GardenAccessory("wildflower_clump", "Kır Çiçeği Öbeği", "🌼", Color(0xFFE9C65A), 6, -1, -1, description = "Kır bahçelerine renk katan karışık çiçek öbeği"),
        GardenAccessory("grass_tuft", "Çim Öbeği", "🌾", Color(0xFF7FA65A), 4, -1, -1, description = "Doğal çayır dokusu için uzun çim tutamı"),
        // G4 Part 2: Stylized Nature MegaKit (CC0 3D models)
        GardenAccessory("common_tree_3", "Ulu Yeşil Ağaç", "🌳", Color(0xFF568D47), 34, -1, -1, description = "Geniş taçlı gölgelik 3D orman ağacı"),
        GardenAccessory("common_tree_5", "Geniş Taçlı Meşe", "🌳", Color(0xFF4F8743), 36, -1, -1, description = "Gür yapraklı geniş gölgelik 3D meşe ağacı"),
        GardenAccessory("dead_tree_1", "Büyük Kuru Ağaç", "🪵", Color(0xFF826752), 18, -1, -1, description = "Yüksek dallarıyla etkileyici 3D kuru ağaç"),
        GardenAccessory("pine_tree_1", "Kızılçam Ağacı", "🌲", Color(0xFF3E6F46), 30, -1, -1, description = "Klasik konik taçlı 3D kızılçam ağacı"),
        GardenAccessory("pine_tree_5", "İnce Orman Çamı", "🌲", Color(0xFF44774B), 26, -1, -1, description = "Uzun gövdeli narin 3D orman çamı"),
        *com.example.ui.farm3d.PineVarietyCatalog.catalogVariants.map { v ->
            GardenAccessory(v.accessoryId, v.label, "🌲", Color(v.iconColorHex), v.price, -1, -1, description = v.description)
        }.toTypedArray(),
        *com.example.ui.farm3d.NatureVarietyCatalog.catalogVariants.map { v ->
            val icon = when (v.accessoryId) {
                "maple_tree_golden" -> "🍁"
                "bush_rose" -> "🌹"
                "bush_lavender" -> "🪻"
                "bush_boxwood" -> "🌿"
                else -> "🌳"
            }
            GardenAccessory(v.accessoryId, v.label, icon, Color(v.iconColorHex), v.price, -1, -1, description = v.description)
        }.toTypedArray(),
        GardenAccessory("twisted_tree_3", "Bükümlü Masal Ağacı", "🌳", Color(0xFF587C4C), 42, -1, -1, description = "Masalsı kıvrımlı dallarıyla ihtişamlı 3D ağaç"),
        GardenAccessory("bush_common", "Orman Çalısı", "🌿", Color(0xFF589250), 12, -1, -1, description = "Doğal görünümlü gür yeşil çalı"),
        GardenAccessory("bush_common_flowers", "Mavi Çiçekli Çalı", "💠", Color(0xFF6B9FD6), 16, -1, -1, description = "Mavi kır çiçekleriyle süslü gür bahçe çalısı"),
        GardenAccessory("flower_3_group", "Sarı Kır Çiçeği", "🌼", Color(0xFFEBC953), 7, -1, -1, description = "Altın sarısı kır çiçeği kümesi"),
        GardenAccessory("flower_4_group", "Beyaz Papatya Kümesi", "🤍", Color(0xFFF3F0E4), 7, -1, -1, description = "Uzun saplı beyaz papatya demeti"),
        GardenAccessory("clover_1", "Yonca Öbeği", "🍀", Color(0xFF5FA14C), 5, -1, -1, description = "Taze yeşil bahçe yoncası öbeği"),
        GardenAccessory("fern_1", "Orman Eğrelti Otu", "🌿", Color(0xFF4E8C49), 9, -1, -1, description = "Gölgelik köşeler için geniş yapraklı eğrelti otu"),
        GardenAccessory("grass_wispy_tall", "Tüylü Çayır Otu", "🌾", Color(0xFF83AB58), 5, -1, -1, description = "Rüzgârda salınan ince uzun çayır otu"),
        GardenAccessory("grass_common_tall", "Yüksek Çayır Otu", "🌾", Color(0xFF7CA454), 5, -1, -1, description = "Sık demetli doğal uzun çayır otu"),
        GardenAccessory("plant_1", "Geniş Yapraklı Bitki", "🪴", Color(0xFF5E9655), 8, -1, -1, description = "Gür yeşil yapraklı bahçe taban bitkisi"),
        GardenAccessory("rock_medium_1", "Yosunlu Büyük Kaya", "🪨", Color(0xFF8E8980), 14, -1, -1, description = "Bahçe sınırları için doğal yosunlu büyük kaya"),
        GardenAccessory("rock_medium_2", "Yassı Bahçe Kayası", "🪨", Color(0xFF979187), 12, -1, -1, description = "Oturma ve gölet kenarı için geniş yassı kaya"),
        GardenAccessory("rock_medium_3", "Katmanlı Kaya", "🪨", Color(0xFF878178), 16, -1, -1, description = "Yüksek katmanlı doğal peyzaj kayası"),
        GardenAccessory("pebble_round_1", "Yuvarlak Çakıl", "🪨", Color(0xFFA7A095), 4, -1, -1, description = "Yol kenarları için yuvarlak dere çakılları"),
        GardenAccessory("pebble_round_4", "Dere Çakılı Kümesi", "🪨", Color(0xFFA39C91), 4, -1, -1, description = "Doğal yayılmış küçük yuvarlak çakıl kümesi"),
        GardenAccessory("pebble_square_1", "Köşeli Çakıl", "🪨", Color(0xFF9F998E), 4, -1, -1, description = "Doğal kırılmış küçük taş parçaları"),
        GardenAccessory("rock_path_round_small_1", "Yuvarlak Adım Taşı", "🧱", Color(0xFFA8A196), 8, -1, -1, description = "Bahçe patikaları için yuvarlak adım taşları"),
        GardenAccessory("rock_path_square_small_2", "Kare Adım Taşı", "🧱", Color(0xFFA49D91), 8, -1, -1, description = "Kare kesimli küçük bahçe yürüyüş taşı"),
        GardenAccessory("rock_path_square_wide", "Geniş Taş Yolu", "🧱", Color(0xFF9E978B), 14, -1, -1, description = "Avlu geçitleri için geniş taş döşeme yolu"),
        GardenAccessory("mushroom_common", "Orman Mantarı", "🍄", Color(0xFFD15447), 6, -1, -1, description = "Klasik kırmızı benekli masal mantarı"),
        GardenAccessory("mushroom_laetiporus", "Kükürt Mantarı Kümesi", "🍄", Color(0xFFE09A43), 9, -1, -1, description = "Katmanlı turuncu-sarı orman mantarı kümesi")
    ) + PendingPackCatalog.gardenAccessories() + InteriorCc0PackCatalog.gardenAccessories()

    val avatars: List<AvatarPreset> = listOf(
        AvatarPreset("cow_girl", "Cowgirl", "Şapka & kırmızı bandana", 0, 0, Color(0xFFC4714F)),
        AvatarPreset("messy_girl", "Messy Girl", "Topuz & rahat kazak", 1, 0, Color(0xFF9F7A68)),
        AvatarPreset("farm_girl", "Farm Girl", "Hasır şapka & önlük", 2, 0, Color(0xFF5D8A5E)),
        AvatarPreset("cow_boy", "Cowboy", "Ekose gömlek & yelek", 0, 1, Color(0xFFA05B3B)),
        AvatarPreset("messy_boy", "Messy Boy", "Dağınık saç & kapüşonlu", 1, 1, Color(0xFF5F7054)),
        AvatarPreset("farm_boy", "Farm Boy", "Hasır şapka & tulum", 2, 1, Color(0xFF4F6D5A))
    )

    fun plantById(id: String): PlantSpecies = plants.firstOrNull { it.id == id } ?: plants.first()
    fun accessoryById(id: String): GardenAccessory = accessories.firstOrNull { it.id == id } ?: accessories.first()
    fun avatarById(id: String): AvatarPreset = avatars.firstOrNull { it.id == id } ?: avatars.first()
}
