package com.example.data.model

import androidx.compose.ui.graphics.Color

/**
 * Single source of truth for the 280 prepared pending-license model pack records
 * (cooking_assets, furniture, outdoor_decorations, survival_pack, survival_kit) that ship
 * inside the APK while their licenses stay unconfirmed.
 *
 * Every record keeps the `license="unverified"` semantics of
 * `model_sources/prepared_packs_2026_12/manifest.json` (`pendingLicenses`): the models are
 * fully integrated into the game (3D specs, decor catalogs, customization capabilities,
 * procedural fallbacks, icons) but the packs must remain flagged as awaiting license
 * confirmation in AVLU_ASSETS.md / RAW_FILES.md / AVLU_PROGRESS.md until authors are verified.
 *
 * The furniture pack `coffee_table` id collides with the existing procedural `coffee_table`
 * gameplay prop, so that single record is registered spec-only under the alias model id
 * `fur_coffee_table` and stays out of the gameplay catalogs (`inGameCatalog = false`).
 */
data class PendingPackRecord(
    val id: String,
    val modelId: String,
    val name: String,
    val pack: String,
    val packLabel: String,
    val packSubcategory: String,
    val gameCategory: String,
    val gameSubCategory: String,
    val modelCategory: String,
    val widthMeters: Float,
    val heightMeters: Float,
    val depthMeters: Float,
    val triangles: Int,
    val walkable: Boolean,
    val collisionHalfX: Float,
    val collisionHalfZ: Float,
    val emoji: String,
    val tintColor: Long,
    val cost: Int,
    val emitsLightAtNight: Boolean,
    val inGameCatalog: Boolean,
    val description: String
)

object PendingPackCatalog {

    /** All 280 prepared pending-license records (includes the spec-only coffee_table alias). */
    val records: List<PendingPackRecord> = listOf(
        PendingPackRecord("beer_mug", "beer_mug", "Bira Kupası", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.1027f, 0.1373f, 0.0734f, 220, false, 0.08f, 0.08f, "☕", 0xFFAEB6BFL, 5, false, true, "Bira Kupası — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("big_spoon", "big_spoon", "Büyük Kaşık", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0974f, 0.384f, 0.0562f, 310, false, 0.08f, 0.08f, "🥄", 0xFFAEB6BFL, 5, false, true, "Büyük Kaşık — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("big_spoon_2", "big_spoon_2", "Büyük Kaşık (2)", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0974f, 0.3853f, 0.0549f, 582, false, 0.08f, 0.08f, "🥄", 0xFFAEB6BFL, 5, false, true, "Büyük Kaşık (2) — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("blender", "blender", "Blender", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.2201f, 0.4717f, 0.2217f, 890, false, 0.1101f, 0.1109f, "🍳", 0xFFAEB6BFL, 6, false, true, "Blender — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("boning_knife", "boning_knife", "Kemik Bıçağı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0413f, 0.2788f, 0.0069f, 596, false, 0.08f, 0.08f, "🔪", 0xFFAEB6BFL, 5, false, true, "Kemik Bıçağı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("bottle_opener", "bottle_opener", "Şişe Açacağı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0657f, 0.2172f, 0.0146f, 256, false, 0.08f, 0.08f, "🍴", 0xFFAEB6BFL, 5, false, true, "Şişe Açacağı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("box_grater", "box_grater", "Kutu Rende", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.1294f, 0.2719f, 0.0977f, 9504, false, 0.08f, 0.08f, "🍴", 0xFFAEB6BFL, 28, false, true, "Kutu Rende — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("bread_knife", "bread_knife", "Ekmek Bıçağı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0418f, 0.3626f, 0.0089f, 1570, false, 0.08f, 0.08f, "🔪", 0xFFAEB6BFL, 8, false, true, "Ekmek Bıçağı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("brush", "brush", "Mutfak Fırçası", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0922f, 0.3437f, 0.0176f, 592, false, 0.08f, 0.08f, "🍴", 0xFFAEB6BFL, 5, false, true, "Mutfak Fırçası — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("bullet_blender", "bullet_blender", "Küçük Blender", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.1075f, 0.2815f, 0.1075f, 724, false, 0.08f, 0.08f, "🍳", 0xFFAEB6BFL, 6, false, true, "Küçük Blender — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("butter_knife", "butter_knife", "Tereyağı Bıçağı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0242f, 0.2358f, 0.0017f, 214, false, 0.08f, 0.08f, "🔪", 0xFFAEB6BFL, 5, false, true, "Tereyağı Bıçağı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("butter_knife_2", "butter_knife_2", "Tereyağı Bıçağı (2)", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0242f, 0.2358f, 0.0017f, 198, false, 0.08f, 0.08f, "🔪", 0xFFAEB6BFL, 4, false, true, "Tereyağı Bıçağı (2) — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("ca_chopsticks", "ca_chopsticks", "Yemek Çubukları", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0173f, 0.2757f, 0.0052f, 408, false, 0.08f, 0.08f, "🍴", 0xFFAEB6BFL, 5, false, true, "Yemek Çubukları — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("ca_cutting_board", "ca_cutting_board", "Kesme Tahtası", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.2465f, 0.0171f, 0.1533f, 144, true, 0f, 0f, "🍽", 0xFFAEB6BFL, 4, false, true, "Kesme Tahtası — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("ca_fork", "ca_fork", "Çatal", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0327f, 0.2433f, 0.0226f, 408, false, 0.08f, 0.08f, "🍴", 0xFFAEB6BFL, 5, false, true, "Çatal — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("ca_frying_pan", "ca_frying_pan", "Kızartma Tavası", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.1738f, 0.0697f, 0.3234f, 342, false, 0.0869f, 0.1617f, "🍳", 0xFFAEB6BFL, 5, false, true, "Kızartma Tavası — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("ca_glass", "ca_glass", "Su Bardağı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0868f, 0.1385f, 0.0868f, 76, false, 0.08f, 0.08f, "🥂", 0xFFAEB6BFL, 4, false, true, "Su Bardağı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("ca_mug", "ca_mug", "Kupa", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.1446f, 0.0837f, 0.1208f, 412, false, 0.08f, 0.08f, "☕", 0xFFAEB6BFL, 5, false, true, "Kupa — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("ca_pan", "ca_pan", "Tava", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.4866f, 0.1453f, 0.6285f, 196, false, 0.2433f, 0.3143f, "🍳", 0xFFAEB6BFL, 4, false, true, "Tava — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("ca_pizza_cutter", "ca_pizza_cutter", "Pizza Kesici", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.2263f, 0.3357f, 0.0314f, 426, false, 0.1132f, 0.08f, "🍴", 0xFFAEB6BFL, 5, false, true, "Pizza Kesici — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("ca_plate_rectangle", "ca_plate_rectangle", "Dikdörtgen Tabak", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.2109f, 0.0072f, 0.0959f, 52, true, 0f, 0f, "🍽", 0xFFAEB6BFL, 4, false, true, "Dikdörtgen Tabak — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("ca_rolling_pin", "ca_rolling_pin", "Merdane", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.05f, 0.05f, 0.3817f, 308, true, 0f, 0f, "🍴", 0xFFAEB6BFL, 5, false, true, "Merdane — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("ca_spoon", "ca_spoon", "Kaşık", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.05f, 0.2419f, 0.0289f, 324, false, 0.08f, 0.08f, "🥄", 0xFFAEB6BFL, 5, false, true, "Kaşık — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("ca_whisk", "ca_whisk", "Çırpıcı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.1148f, 0.3066f, 0.1109f, 1682, false, 0.08f, 0.08f, "🍴", 0xFFAEB6BFL, 8, false, true, "Çırpıcı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("can_opener", "can_opener", "Konserve Açacağı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0936f, 0.3228f, 0.0384f, 926, false, 0.08f, 0.08f, "🍴", 0xFFAEB6BFL, 6, false, true, "Konserve Açacağı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("casserole_pot", "casserole_pot", "Güveç Tenceresi", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.3673f, 0.1554f, 0.2329f, 372, false, 0.1837f, 0.1165f, "🍳", 0xFFAEB6BFL, 5, false, true, "Güveç Tenceresi — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("cast_iron_skillet", "cast_iron_skillet", "Döküm Tava", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.1823f, 0.0463f, 0.2902f, 174, true, 0f, 0f, "🍳", 0xFFAEB6BFL, 4, false, true, "Döküm Tava — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("ceramic_pot_large", "ceramic_pot_large", "Büyük Seramik Tencere", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.2668f, 0.1789f, 0.2537f, 440, false, 0.1334f, 0.1269f, "🍳", 0xFFAEB6BFL, 5, false, true, "Büyük Seramik Tencere — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("champagne_flute", "champagne_flute", "Şampanya Kadehi", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.066f, 0.2166f, 0.066f, 230, false, 0.08f, 0.08f, "🥂", 0xFFAEB6BFL, 5, false, true, "Şampanya Kadehi — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("charcuterie_board", "charcuterie_board", "Şarküteri Tahtası", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.3657f, 0.0256f, 0.1949f, 380, true, 0f, 0f, "🍽", 0xFFAEB6BFL, 5, false, true, "Şarküteri Tahtası — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("chef_knife", "chef_knife", "Şef Bıçağı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0516f, 0.3787f, 0.0088f, 372, false, 0.08f, 0.08f, "🔪", 0xFFAEB6BFL, 5, false, true, "Şef Bıçağı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("cleaver", "cleaver", "Satır", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0757f, 0.3347f, 0.0088f, 828, false, 0.08f, 0.08f, "🍴", 0xFFAEB6BFL, 6, false, true, "Satır — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("cloche", "cloche", "Yemek Kapağı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.463f, 0.3227f, 0.463f, 526, false, 0.2315f, 0.2315f, "🍴", 0xFFAEB6BFL, 5, false, true, "Yemek Kapağı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("cocktail_glass", "cocktail_glass", "Kokteyl Bardağı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.1337f, 0.1919f, 0.1337f, 230, false, 0.08f, 0.08f, "🥂", 0xFFAEB6BFL, 5, false, true, "Kokteyl Bardağı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("cognac_glass", "cognac_glass", "Konyak Bardağı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.1107f, 0.1401f, 0.1107f, 268, false, 0.08f, 0.08f, "🥂", 0xFFAEB6BFL, 5, false, true, "Konyak Bardağı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("cooler_box", "cooler_box", "Soğutucu Kutu", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 1.0616f, 0.823f, 0.6961f, 2282, false, 0.5308f, 0.3481f, "📦", 0xFFAEB6BFL, 10, false, true, "Soğutucu Kutu — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("cutensils_asian_turn", "cutensils_asian_turn", "Asya Yemek Takımı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.1323f, 0.4793f, 0.0449f, 306, false, 0.08f, 0.08f, "🍴", 0xFFAEB6BFL, 5, false, true, "Asya Yemek Takımı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("cutting_board_2", "cutting_board_2", "Kesme Tahtası (2)", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.2055f, 0.0047f, 0.124f, 132, true, 0f, 0f, "🍽", 0xFFAEB6BFL, 4, false, true, "Kesme Tahtası (2) — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("cutting_board_3", "cutting_board_3", "Kesme Tahtası (3)", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.2465f, 0.0171f, 0.1533f, 92, true, 0f, 0f, "🍽", 0xFFAEB6BFL, 4, false, true, "Kesme Tahtası (3) — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("dutch_oven", "dutch_oven", "Hollanda Fırını", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.472f, 0.1454f, 0.2141f, 372, false, 0.236f, 0.1071f, "🍳", 0xFFAEB6BFL, 5, false, true, "Hollanda Fırını — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("electric_oven", "electric_oven", "Elektrikli Fırın", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.6923f, 0.4382f, 0.4404f, 608, false, 0.3462f, 0.2202f, "🍳", 0xFFAEB6BFL, 6, false, true, "Elektrikli Fırın — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("filleting_knife", "filleting_knife", "Fileto Bıçağı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0396f, 0.2784f, 0.0069f, 636, false, 0.08f, 0.08f, "🔪", 0xFFAEB6BFL, 6, false, true, "Fileto Bıçağı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("food_processor", "food_processor", "Mutfak Robotu", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.1883f, 0.3158f, 0.2353f, 840, false, 0.0942f, 0.1177f, "🍳", 0xFFAEB6BFL, 6, false, true, "Mutfak Robotu — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("food_thermometer", "food_thermometer", "Yemek Termometresi", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.1629f, 0.1775f, 0.0219f, 330, false, 0.0815f, 0.08f, "🍴", 0xFFAEB6BFL, 5, false, true, "Yemek Termometresi — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("footed_pilsner", "footed_pilsner", "Ayaklı Pilsner Bardağı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0868f, 0.1488f, 0.0868f, 76, false, 0.08f, 0.08f, "🍴", 0xFFAEB6BFL, 4, false, true, "Ayaklı Pilsner Bardağı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("funnel", "funnel", "Huni", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0998f, 0.1211f, 0.1248f, 250, false, 0.08f, 0.08f, "🍴", 0xFFAEB6BFL, 5, false, true, "Huni — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("goblet", "goblet", "Kadeh", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.1126f, 0.1999f, 0.1126f, 172, false, 0.08f, 0.08f, "🥂", 0xFFAEB6BFL, 4, false, true, "Kadeh — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("grater", "grater", "Rende", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.08f, 0.335f, 0.0173f, 10512, false, 0.08f, 0.08f, "🍴", 0xFFAEB6BFL, 30, false, true, "Rende — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("hurricane_glass", "hurricane_glass", "Kasırga Bardağı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.089f, 0.2111f, 0.089f, 354, false, 0.08f, 0.08f, "🥂", 0xFFAEB6BFL, 5, false, true, "Kasırga Bardağı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("ice_cream_scooper", "ice_cream_scooper", "Dondurma Kaşığı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0909f, 0.2866f, 0.0608f, 296, false, 0.08f, 0.08f, "🍴", 0xFFAEB6BFL, 5, false, true, "Dondurma Kaşığı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("immersion_blender", "immersion_blender", "El Blenderı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.084f, 0.4635f, 0.084f, 448, false, 0.08f, 0.08f, "🍳", 0xFFAEB6BFL, 5, false, true, "El Blenderı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("induction_stove", "induction_stove", "İndüksiyon Ocak", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.3079f, 0.0555f, 0.4563f, 350, false, 0.154f, 0.2282f, "🍳", 0xFFAEB6BFL, 5, false, true, "İndüksiyon Ocak — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("irish_coffee_glass", "irish_coffee_glass", "İrlanda Kahvesi Bardağı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.1092f, 0.1641f, 0.101f, 580, false, 0.08f, 0.08f, "🥂", 0xFFAEB6BFL, 5, false, true, "İrlanda Kahvesi Bardağı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("juicer", "juicer", "Meyve Sıkacağı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0942f, 0.0355f, 0.1144f, 1076, true, 0f, 0f, "🍳", 0xFFAEB6BFL, 7, false, true, "Meyve Sıkacağı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("juicer_2", "juicer_2", "Meyve Sıkacağı (2)", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.3341f, 0.0743f, 0.106f, 1466, false, 0.1671f, 0.08f, "🍳", 0xFFAEB6BFL, 8, false, true, "Meyve Sıkacağı (2) — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("kettle", "kettle", "Çaydanlık", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.3008f, 0.317f, 0.2345f, 618, false, 0.1504f, 0.1173f, "🍳", 0xFFAEB6BFL, 6, false, true, "Çaydanlık — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("laddle", "laddle", "Kepçe", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.1022f, 0.3608f, 0.1749f, 224, false, 0.08f, 0.0875f, "🍴", 0xFFAEB6BFL, 5, false, true, "Kepçe — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("laddle_2", "laddle_2", "Kepçe (2)", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.1528f, 0.3691f, 0.0752f, 392, false, 0.08f, 0.08f, "🍴", 0xFFAEB6BFL, 5, false, true, "Kepçe (2) — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("loaf_pan", "loaf_pan", "Baton Kek Kalıbı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.4121f, 0.1076f, 0.2835f, 94, false, 0.2061f, 0.1418f, "🍳", 0xFFAEB6BFL, 4, false, true, "Baton Kek Kalıbı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("margarita_glass", "margarita_glass", "Margarita Bardağı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.1508f, 0.1925f, 0.1508f, 210, false, 0.08f, 0.08f, "🥂", 0xFFAEB6BFL, 5, false, true, "Margarita Bardağı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("measuring_cup", "measuring_cup", "Ölçü Kabı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.2915f, 0.1162f, 0.2116f, 282, false, 0.1458f, 0.1058f, "🥛", 0xFFAEB6BFL, 5, false, true, "Ölçü Kabı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("measuring_cup_2", "measuring_cup_2", "Ölçü Kabı (2)", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.2051f, 0.1162f, 0.127f, 282, false, 0.1026f, 0.08f, "🥛", 0xFFAEB6BFL, 5, false, true, "Ölçü Kabı (2) — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("measuring_spoon", "measuring_spoon", "Ölçü Kaşığı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.081f, 0.1759f, 0.0404f, 242, false, 0.08f, 0.08f, "🥄", 0xFFAEB6BFL, 5, false, true, "Ölçü Kaşığı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("measuring_spoon_2", "measuring_spoon_2", "Ölçü Kaşığı (2)", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0337f, 0.0895f, 0.0169f, 124, false, 0.08f, 0.08f, "🥄", 0xFFAEB6BFL, 4, false, true, "Ölçü Kaşığı (2) — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("measuring_spoon_3", "measuring_spoon_3", "Ölçü Kaşığı (3)", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.034f, 0.0844f, 0.0314f, 688, false, 0.08f, 0.08f, "🥄", 0xFFAEB6BFL, 6, false, true, "Ölçü Kaşığı (3) — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("measuring_spoon_4", "measuring_spoon_4", "Ölçü Kaşığı (4)", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0683f, 0.0963f, 0.0275f, 688, false, 0.08f, 0.08f, "🥄", 0xFFAEB6BFL, 6, false, true, "Ölçü Kaşığı (4) — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("measuring_spoons", "measuring_spoons", "Ölçü Kaşıkları", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.081f, 0.1759f, 0.0485f, 968, false, 0.08f, 0.08f, "🥄", 0xFFAEB6BFL, 6, false, true, "Ölçü Kaşıkları — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("measuring_spoons_2", "measuring_spoons_2", "Ölçü Kaşıkları (2)", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0683f, 0.101f, 0.0468f, 1184, false, 0.08f, 0.08f, "🥄", 0xFFAEB6BFL, 7, false, true, "Ölçü Kaşıkları (2) — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("measuring_spoons_3", "measuring_spoons_3", "Ölçü Kaşıkları (3)", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.1265f, 0.1835f, 0.0852f, 2152, false, 0.08f, 0.08f, "🥄", 0xFFAEB6BFL, 9, false, true, "Ölçü Kaşıkları (3) — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("measuring_spoons_4", "measuring_spoons_4", "Ölçü Kaşıkları (4)", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.1054f, 0.1867f, 0.0548f, 1164, false, 0.08f, 0.08f, "🥄", 0xFFAEB6BFL, 7, false, true, "Ölçü Kaşıkları (4) — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("meat_mallet", "meat_mallet", "Et Tokmağı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.1516f, 0.3138f, 0.0644f, 518, false, 0.08f, 0.08f, "🍴", 0xFFAEB6BFL, 5, false, true, "Et Tokmağı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("melon_baller", "melon_baller", "Kavun Kaşığı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0436f, 0.2527f, 0.0293f, 296, false, 0.08f, 0.08f, "🍴", 0xFFAEB6BFL, 5, false, true, "Kavun Kaşığı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("mesh_strainer", "mesh_strainer", "Tel Süzgeç", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.1764f, 0.3801f, 0.0767f, 11800, false, 0.0882f, 0.08f, "🍴", 0xFFAEB6BFL, 30, false, true, "Tel Süzgeç — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("microwave", "microwave", "Mikrodalga Fırın", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.4995f, 0.3015f, 0.3546f, 736, false, 0.2498f, 0.1773f, "🍳", 0xFFAEB6BFL, 6, false, true, "Mikrodalga Fırın — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("misc_hanger", "misc_hanger", "Mutfak Askısı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.5f, 0.1194f, 0.0736f, 934, false, 0.25f, 0.08f, "🍴", 0xFFAEB6BFL, 6, false, true, "Mutfak Askısı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("misc_ice_tray", "misc_ice_tray", "Buz Kalıbı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.25f, 0.0372f, 0.1f, 1214, true, 0f, 0f, "🍽", 0xFFAEB6BFL, 7, false, true, "Buz Kalıbı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("mixing_bowl", "mixing_bowl", "Karıştırma Kabı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.1148f, 0.0612f, 0.1148f, 320, false, 0.08f, 0.08f, "🍴", 0xFFAEB6BFL, 5, false, true, "Karıştırma Kabı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("mortar_and_pestle", "mortar_and_pestle", "Havan ve Tokmak", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.1021f, 0.1021f, 0.1021f, 248, false, 0.08f, 0.08f, "🍴", 0xFFAEB6BFL, 5, false, true, "Havan ve Tokmak — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("muffin_tray", "muffin_tray", "Muffin Kalıbı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.453f, 0.0407f, 0.3157f, 1402, true, 0f, 0f, "🍽", 0xFFAEB6BFL, 8, false, true, "Muffin Kalıbı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("mug_2", "mug_2", "Kupa (2)", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.1475f, 0.1368f, 0.1f, 232, false, 0.08f, 0.08f, "☕", 0xFFAEB6BFL, 5, false, true, "Kupa (2) — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("naikiri_knife", "naikiri_knife", "Nakiri Bıçağı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0694f, 0.3375f, 0.0088f, 430, false, 0.08f, 0.08f, "🔪", 0xFFAEB6BFL, 5, false, true, "Nakiri Bıçağı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("oven_mitts", "oven_mitts", "Fırın Eldiveni", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.2853f, 0.2303f, 0.0615f, 744, false, 0.1427f, 0.08f, "🍳", 0xFFAEB6BFL, 6, false, true, "Fırın Eldiveni — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("pan_saute_pan", "pan_saute_pan", "Sote Tavası", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.3429f, 0.1364f, 0.5777f, 452, false, 0.1715f, 0.2889f, "🍳", 0xFFAEB6BFL, 5, false, true, "Sote Tavası — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("pan_skillet", "pan_skillet", "Tava", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.3551f, 0.1366f, 0.5835f, 480, false, 0.1776f, 0.2918f, "🍳", 0xFFAEB6BFL, 5, false, true, "Tava — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("pan_wok", "pan_wok", "Wok Tava", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.4695f, 0.2326f, 0.6685f, 512, false, 0.2348f, 0.3343f, "🍳", 0xFFAEB6BFL, 5, false, true, "Wok Tava — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("paring_knife", "paring_knife", "Soyma Bıçağı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.043f, 0.3266f, 0.0092f, 388, false, 0.08f, 0.08f, "🔪", 0xFFAEB6BFL, 5, false, true, "Soyma Bıçağı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("pasta_spoon", "pasta_spoon", "Makarna Kaşığı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.1054f, 0.3853f, 0.0642f, 1088, false, 0.08f, 0.08f, "🥄", 0xFFAEB6BFL, 7, false, true, "Makarna Kaşığı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("peeler", "peeler", "Soyacak", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.099f, 0.2245f, 0.0195f, 392, false, 0.08f, 0.08f, "🍴", 0xFFAEB6BFL, 5, false, true, "Soyacak — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("peeling_knife", "peeling_knife", "Soyma Bıçağı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0321f, 0.1839f, 0.0069f, 436, false, 0.08f, 0.08f, "🔪", 0xFFAEB6BFL, 5, false, true, "Soyma Bıçağı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("peeling_knife_2", "peeling_knife_2", "Soyma Bıçağı (2)", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0321f, 0.2051f, 0.0069f, 436, false, 0.08f, 0.08f, "🔪", 0xFFAEB6BFL, 5, false, true, "Soyma Bıçağı (2) — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("peeling_knife_3", "peeling_knife_3", "Soyma Bıçağı (3)", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0321f, 0.2348f, 0.0069f, 474, false, 0.08f, 0.08f, "🔪", 0xFFAEB6BFL, 5, false, true, "Soyma Bıçağı (3) — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("pepper_grinder", "pepper_grinder", "Karabiber Değirmeni", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0991f, 0.3514f, 0.1035f, 1625, false, 0.08f, 0.08f, "🍴", 0xFFAEB6BFL, 8, false, true, "Karabiber Değirmeni — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("plate_oval", "plate_oval", "Oval Tabak", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.1651f, 0.0096f, 0.0825f, 252, true, 0f, 0f, "🍽", 0xFFAEB6BFL, 5, false, true, "Oval Tabak — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("plate_oval_2", "plate_oval_2", "Oval Tabak (2)", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.5373f, 0.0311f, 0.2687f, 252, true, 0f, 0f, "🍽", 0xFFAEB6BFL, 5, false, true, "Oval Tabak (2) — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("pot_holder", "pot_holder", "Tencere Tutacağı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.1541f, 0.0239f, 0.1555f, 1060, true, 0f, 0f, "🍽", 0xFFAEB6BFL, 7, false, true, "Tencere Tutacağı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("refrigerator", "refrigerator", "Buzdolabı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.6184f, 1.6638f, 0.5525f, 2082, false, 0.3092f, 0.2763f, "🧊", 0xFFAEB6BFL, 9, false, true, "Buzdolabı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("rice_cooker", "rice_cooker", "Pirinç Pişirici", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.5094f, 0.3931f, 0.4214f, 7312, false, 0.2547f, 0.2107f, "🍳", 0xFFAEB6BFL, 22, false, true, "Pirinç Pişirici — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("rice_paddle", "rice_paddle", "Pirinç Kaşığı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0913f, 0.2391f, 0.0337f, 324, false, 0.08f, 0.08f, "🍽", 0xFFAEB6BFL, 5, false, true, "Pirinç Kaşığı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("rubber_spatula", "rubber_spatula", "Silikon Spatula", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0941f, 0.3449f, 0.0116f, 318, false, 0.08f, 0.08f, "🍴", 0xFFAEB6BFL, 5, false, true, "Silikon Spatula — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("salmon_knife", "salmon_knife", "Somon Bıçağı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0445f, 0.451f, 0.0092f, 340, false, 0.08f, 0.08f, "🔪", 0xFFAEB6BFL, 5, false, true, "Somon Bıçağı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("salt_shaker", "salt_shaker", "Tuzluk", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.058f, 0.1391f, 0.058f, 418, false, 0.08f, 0.08f, "🍴", 0xFFAEB6BFL, 5, false, true, "Tuzluk — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("santoku_knife", "santoku_knife", "Santoku Bıçağı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0515f, 0.342f, 0.0088f, 448, false, 0.08f, 0.08f, "🔪", 0xFFAEB6BFL, 5, false, true, "Santoku Bıçağı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("sauce_pan", "sauce_pan", "Sos Tenceresi", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.2224f, 0.1303f, 0.3789f, 428, false, 0.1112f, 0.1895f, "🍳", 0xFFAEB6BFL, 5, false, true, "Sos Tenceresi — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("sauce_pan_2", "sauce_pan_2", "Sos Tenceresi (2)", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.1507f, 0.1262f, 0.3123f, 448, false, 0.08f, 0.1562f, "🍳", 0xFFAEB6BFL, 5, false, true, "Sos Tenceresi (2) — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("scissors", "scissors", "Makas", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0692f, 0.004f, 0.1738f, 596, true, 0f, 0f, "✂", 0xFFAEB6BFL, 5, false, true, "Makas — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("serving_bowl", "serving_bowl", "Servis Kasesi", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0947f, 0.0583f, 0.0947f, 296, false, 0.08f, 0.08f, "🍴", 0xFFAEB6BFL, 5, false, true, "Servis Kasesi — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("serving_bowl_2", "serving_bowl_2", "Servis Kasesi (2)", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.1149f, 0.0836f, 0.1149f, 296, false, 0.08f, 0.08f, "🍴", 0xFFAEB6BFL, 5, false, true, "Servis Kasesi (2) — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("serving_bowl_3", "serving_bowl_3", "Servis Kasesi (3)", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.2292f, 0.1153f, 0.2292f, 296, false, 0.1146f, 0.1146f, "🍴", 0xFFAEB6BFL, 5, false, true, "Servis Kasesi (3) — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("shot_glass", "shot_glass", "Shot Bardağı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.059f, 0.0717f, 0.0615f, 92, false, 0.08f, 0.08f, "🥂", 0xFFAEB6BFL, 4, false, true, "Shot Bardağı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("skimmer", "skimmer", "Köpük Süzgeci", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.1475f, 0.3758f, 0.0597f, 4068, false, 0.08f, 0.08f, "🍴", 0xFFAEB6BFL, 14, false, true, "Köpük Süzgeci — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("spatula", "spatula", "Spatula", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.1257f, 0.36f, 0.0548f, 290, false, 0.08f, 0.08f, "🍴", 0xFFAEB6BFL, 5, false, true, "Spatula — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("spatula_2", "spatula_2", "Spatula (2)", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.1257f, 0.36f, 0.0548f, 666, false, 0.08f, 0.08f, "🍴", 0xFFAEB6BFL, 6, false, true, "Spatula (2) — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("steak_knife", "steak_knife", "Biftek Bıçağı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.043f, 0.3319f, 0.0092f, 364, false, 0.08f, 0.08f, "🔪", 0xFFAEB6BFL, 5, false, true, "Biftek Bıçağı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("stock_pot", "stock_pot", "Et Suyu Tenceresi", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.3319f, 0.3899f, 0.4561f, 472, false, 0.166f, 0.2281f, "🍳", 0xFFAEB6BFL, 5, false, true, "Et Suyu Tenceresi — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("stove", "stove", "Ocak", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.6639f, 0.193f, 0.4597f, 672, false, 0.332f, 0.2299f, "🍳", 0xFFAEB6BFL, 6, false, true, "Ocak — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("stove_oven", "stove_oven", "Ocaklı Fırın", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.6064f, 0.8766f, 0.635f, 2462, false, 0.3032f, 0.3175f, "🍳", 0xFFAEB6BFL, 10, false, true, "Ocaklı Fırın — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("stovetop", "stovetop", "Tezgah Ocağı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.3339f, 0.1931f, 0.463f, 392, false, 0.167f, 0.2315f, "🍳", 0xFFAEB6BFL, 5, false, true, "Tezgah Ocağı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("strainer", "strainer", "Süzgeç", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.3804f, 0.1277f, 0.2996f, 11799, false, 0.1902f, 0.1498f, "🍴", 0xFFAEB6BFL, 30, false, true, "Süzgeç — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("teacup", "teacup", "Çay Bardağı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.1476f, 0.098f, 0.1196f, 450, false, 0.08f, 0.08f, "☕", 0xFFAEB6BFL, 5, false, true, "Çay Bardağı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("toaster", "toaster", "Tost Makinesi", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.203f, 0.2181f, 0.3658f, 660, false, 0.1015f, 0.1829f, "🍳", 0xFFAEB6BFL, 6, false, true, "Tost Makinesi — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("toaster_oven", "toaster_oven", "Mini Fırın", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.4596f, 0.3426f, 0.3099f, 668, false, 0.2298f, 0.155f, "🍳", 0xFFAEB6BFL, 6, false, true, "Mini Fırın — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("tomato_knife", "tomato_knife", "Domates Bıçağı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0321f, 0.2542f, 0.0069f, 553, false, 0.08f, 0.08f, "🔪", 0xFFAEB6BFL, 5, false, true, "Domates Bıçağı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("tongs", "tongs", "Maşa", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0914f, 0.3516f, 0.0459f, 402, false, 0.08f, 0.08f, "🍴", 0xFFAEB6BFL, 5, false, true, "Maşa — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("tongs_2", "tongs_2", "Maşa (2)", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0914f, 0.3516f, 0.0459f, 402, false, 0.08f, 0.08f, "🍴", 0xFFAEB6BFL, 5, false, true, "Maşa (2) — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("utility_knife", "utility_knife", "Çok Amaçlı Bıçak", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0321f, 0.2543f, 0.0069f, 556, false, 0.08f, 0.08f, "🔪", 0xFFAEB6BFL, 5, false, true, "Çok Amaçlı Bıçak — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("vodka_glass", "vodka_glass", "Votka Bardağı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.079f, 0.1031f, 0.079f, 76, false, 0.08f, 0.08f, "🥂", 0xFFAEB6BFL, 4, false, true, "Votka Bardağı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("weizen_glass", "weizen_glass", "Buğday Birası Bardağı", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0599f, 0.1373f, 0.0599f, 140, false, 0.08f, 0.08f, "🥂", 0xFFAEB6BFL, 4, false, true, "Buğday Birası Bardağı — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("wine_glass", "wine_glass", "Şarap Kadehi", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.1f, 0.1859f, 0.1f, 140, false, 0.08f, 0.08f, "🥂", 0xFFAEB6BFL, 4, false, true, "Şarap Kadehi — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("wooden_pad", "wooden_pad", "Ahşap Kesme Pedi", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0888f, 0.3512f, 0.0077f, 168, false, 0.08f, 0.08f, "🍽", 0xFFAEB6BFL, 4, false, true, "Ahşap Kesme Pedi — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("wooden_spoon", "wooden_spoon", "Ahşap Kaşık", "cooking_assets", "Mutfak Gereçleri", "kitchen", "house", "kitchen", "PROP", 0.0488f, 0.02f, 0.2953f, 152, true, 0f, 0f, "🥄", 0xFFAEB6BFL, 4, false, true, "Ahşap Kaşık — Mutfak Gereçleri 3D modeli"),
        PendingPackRecord("bed", "bed", "Yatak", "furniture", "Mobilya", "furniture", "house", "bedroom", "FURNITURE", 1.4303f, 0.4898f, 0.8898f, 528, false, 0.7152f, 0.4449f, "🛏", 0xFFA27651L, 15, false, true, "Yatak — Mobilya 3D modeli"),
        PendingPackRecord("book_case", "book_case", "Kitaplık", "furniture", "Mobilya", "furniture", "house", "living", "FURNITURE", 0.4519f, 1.5335f, 0.7577f, 280, false, 0.226f, 0.3789f, "📚", 0xFFA27651L, 15, false, true, "Kitaplık — Mobilya 3D modeli"),
        PendingPackRecord("book_case_books", "book_case_books", "Kitaplıklı Kitaplık", "furniture", "Mobilya", "furniture", "house", "living", "FURNITURE", 0.4519f, 1.5335f, 0.7577f, 1456, false, 0.226f, 0.3789f, "📚", 0xFFA27651L, 18, false, true, "Kitaplıklı Kitaplık — Mobilya 3D modeli"),
        PendingPackRecord("book_case_large", "book_case_large", "Büyük Kitaplık", "furniture", "Mobilya", "furniture", "house", "living", "FURNITURE", 0.4519f, 1.5335f, 1.5706f, 280, false, 0.226f, 0.7853f, "📚", 0xFFA27651L, 15, false, true, "Büyük Kitaplık — Mobilya 3D modeli"),
        PendingPackRecord("book_case_large_books", "book_case_large_books", "Büyük Kitaplıklı Kitaplık", "furniture", "Mobilya", "furniture", "house", "living", "FURNITURE", 0.4519f, 1.5335f, 1.5706f, 3500, false, 0.226f, 0.7853f, "📚", 0xFFA27651L, 23, false, true, "Büyük Kitaplıklı Kitaplık — Mobilya 3D modeli"),
        PendingPackRecord("chair_cushioned", "chair_cushioned", "Minderli Sandalye", "furniture", "Mobilya", "furniture", "house", "living", "FURNITURE", 0.4379f, 1.0538f, 0.4326f, 256, false, 0.219f, 0.2163f, "🪑", 0xFFA27651L, 15, false, true, "Minderli Sandalye — Mobilya 3D modeli"),
        PendingPackRecord("chair_handle", "chair_handle", "Kollu Sandalye", "furniture", "Mobilya", "furniture", "house", "living", "FURNITURE", 0.4379f, 0.6939f, 0.4326f, 260, false, 0.219f, 0.2163f, "🪑", 0xFFA27651L, 15, false, true, "Kollu Sandalye — Mobilya 3D modeli"),
        PendingPackRecord("closet2", "closet2", "Gardırop", "furniture", "Mobilya", "furniture", "house", "bedroom", "FURNITURE", 0.4755f, 0.9958f, 0.6895f, 516, false, 0.2378f, 0.3448f, "🗄", 0xFFA27651L, 15, false, true, "Gardırop — Mobilya 3D modeli"),
        PendingPackRecord("coffee_table", "fur_coffee_table", "Sehpa", "furniture", "Mobilya", "furniture", "house", "living", "FURNITURE", 0.5889f, 0.2802f, 1.0162f, 144, false, 0.2945f, 0.5081f, "🪑", 0xFFA27651L, 14, false, false, "Sehpa — Mobilya 3D modeli"),
        PendingPackRecord("coffee_table_2", "coffee_table_2", "Sehpa (2)", "furniture", "Mobilya", "furniture", "house", "living", "FURNITURE", 0.5889f, 0.3354f, 1.0162f, 192, false, 0.2945f, 0.5081f, "🪑", 0xFFA27651L, 14, false, true, "Sehpa (2) — Mobilya 3D modeli"),
        PendingPackRecord("fur_bed_king", "fur_bed_king", "King Yatak", "furniture", "Mobilya", "furniture", "house", "bedroom", "FURNITURE", 1.4303f, 0.4898f, 1.3545f, 700, false, 0.7152f, 0.6773f, "🛏", 0xFFA27651L, 16, false, true, "King Yatak — Mobilya 3D modeli"),
        PendingPackRecord("fur_chair", "fur_chair", "Rahat Sandalye", "furniture", "Mobilya", "furniture", "house", "living", "FURNITURE", 0.4379f, 0.9913f, 0.4326f, 216, false, 0.219f, 0.2163f, "🪑", 0xFFA27651L, 15, false, true, "Rahat Sandalye — Mobilya 3D modeli"),
        PendingPackRecord("fur_closet", "fur_closet", "Ahşap Gardırop", "furniture", "Mobilya", "furniture", "house", "bedroom", "FURNITURE", 0.3533f, 1.4821f, 0.6605f, 208, false, 0.1767f, 0.3303f, "🗄", 0xFFA27651L, 15, false, true, "Ahşap Gardırop — Mobilya 3D modeli"),
        PendingPackRecord("fur_lamp", "fur_lamp", "Abajur", "furniture", "Mobilya", "furniture", "house", "living", "FURNITURE", 0.2313f, 1.0385f, 0.2449f, 108, false, 0.1157f, 0.1225f, "💡", 0xFFA27651L, 14, true, true, "Abajur — Mobilya 3D modeli"),
        PendingPackRecord("fur_sofa", "fur_sofa", "Kanepe", "furniture", "Mobilya", "furniture", "house", "living", "FURNITURE", 0.7369f, 0.6276f, 0.8354f, 240, false, 0.3685f, 0.4177f, "🛋", 0xFFA27651L, 15, false, true, "Kanepe — Mobilya 3D modeli"),
        PendingPackRecord("fur_stool", "fur_stool", "Tabure", "furniture", "Mobilya", "furniture", "house", "living", "FURNITURE", 0.3663f, 0.5463f, 0.361f, 224, false, 0.1832f, 0.1805f, "🪑", 0xFFA27651L, 15, false, true, "Tabure — Mobilya 3D modeli"),
        PendingPackRecord("fur_table", "fur_table", "Sehpa", "furniture", "Mobilya", "furniture", "house", "living", "FURNITURE", 1.1059f, 0.6228f, 1.0162f, 144, false, 0.553f, 0.5081f, "🪑", 0xFFA27651L, 14, false, true, "Sehpa — Mobilya 3D modeli"),
        PendingPackRecord("lamp2", "lamp2", "Lamba", "furniture", "Mobilya", "furniture", "house", "living", "FURNITURE", 0.2313f, 1.1052f, 0.2449f, 108, false, 0.1157f, 0.1225f, "💡", 0xFFA27651L, 14, true, true, "Lamba — Mobilya 3D modeli"),
        PendingPackRecord("plant", "plant", "Saksı Bitkisi", "furniture", "Mobilya", "furniture", "house", "living", "FURNITURE", 0.1469f, 0.3028f, 0.3474f, 264, false, 0.08f, 0.1737f, "᪺", 0xFFA27651L, 15, false, true, "Saksı Bitkisi — Mobilya 3D modeli"),
        PendingPackRecord("sofa_double", "sofa_double", "İkili Koltuk", "furniture", "Mobilya", "furniture", "house", "living", "FURNITURE", 0.7369f, 0.6276f, 1.3638f, 344, false, 0.3685f, 0.6819f, "🛋", 0xFFA27651L, 15, false, true, "İkili Koltuk — Mobilya 3D modeli"),
        PendingPackRecord("sofa_long", "sofa_long", "Uzun Koltuk", "furniture", "Mobilya", "furniture", "house", "living", "FURNITURE", 1.3651f, 0.6276f, 1.3638f, 408, false, 0.6826f, 0.6819f, "🛋", 0xFFA27651L, 15, false, true, "Uzun Koltuk — Mobilya 3D modeli"),
        PendingPackRecord("vase", "vase", "Vazo", "furniture", "Mobilya", "furniture", "house", "living", "FURNITURE", 0.2286f, 0.3138f, 0.2286f, 204, false, 0.1143f, 0.1143f, "🏺", 0xFFA27651L, 15, false, true, "Vazo — Mobilya 3D modeli"),
        PendingPackRecord("vase2", "vase2", "Vazo (2)", "furniture", "Mobilya", "furniture", "house", "living", "FURNITURE", 0.1676f, 0.306f, 0.1676f, 204, false, 0.0838f, 0.0838f, "🏺", 0xFFA27651L, 15, false, true, "Vazo (2) — Mobilya 3D modeli"),
        PendingPackRecord("bamboo", "bamboo", "Bambu", "outdoor_decorations", "Dış Mekan Dekor", "decor", "nature", "trees", "TREE", 7.0641f, 10.8486f, 6.3663f, 960, false, 0.55f, 0.55f, "🌳", 0xFF4F8E44L, 12, false, true, "Bambu — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("bird_house", "bird_house", "Kuş Evi", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "pots", "PROP", 1.0168f, 2.6162f, 0.8806f, 388, false, 0.5084f, 0.4403f, "🐦", 0xFF9C7E63L, 11, false, true, "Kuş Evi — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("bonsai", "bonsai", "Bonsai Ağacı", "outdoor_decorations", "Dış Mekan Dekor", "decor", "nature", "trees", "TREE", 2.5762f, 2.2828f, 2.0892f, 1260, false, 0.3343f, 0.3343f, "🌳", 0xFF4F8E44L, 13, false, true, "Bonsai Ağacı — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("bottle", "bottle", "Bahçe Şişesi", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "pots", "PROP", 0.1578f, 0.5002f, 0.1578f, 172, false, 0.08f, 0.08f, "🍾", 0xFF9C7E63L, 10, false, true, "Bahçe Şişesi — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("bridge", "bridge", "Ahşap Köprü", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "furniture", "PROP", 3.103f, 2.7064f, 4.428f, 364, false, 1.3f, 1.3f, "🌉", 0xFF9C7E63L, 11, false, true, "Ahşap Köprü — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("chiminea", "chiminea", "Bahçe Şöminesi", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "lighting", "PROP", 1.1938f, 2.9604f, 1.1591f, 450, false, 0.5969f, 0.5796f, "🔥", 0xFF9C7E63L, 11, true, true, "Bahçe Şöminesi — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("fan", "fan", "Bahçe Fanı", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "utility", "PROP", 2.1445f, 0.917f, 2.1492f, 188, false, 1.0723f, 1.0746f, "🌀", 0xFF9C7E63L, 10, false, true, "Bahçe Fanı — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("fire_place", "fire_place", "Açık Şömine", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "lighting", "PROP", 4.3053f, 6.5003f, 1.8641f, 272, false, 1.3f, 0.9321f, "🔥", 0xFF9C7E63L, 11, true, true, "Açık Şömine — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("flower_bed", "flower_bed", "Çiçeklik", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "pots", "PROP", 4.6561f, 0.2107f, 1.184f, 28, false, 1.3f, 0.592f, "🌷", 0xFF9C7E63L, 10, false, true, "Çiçeklik — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("flower_bed_2", "flower_bed_2", "Çiçeklik (2)", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "pots", "PROP", 4.4239f, 0.2278f, 4.4239f, 140, false, 1.3f, 1.3f, "🌷", 0xFF9C7E63L, 10, false, true, "Çiçeklik (2) — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("flower_bed_3", "flower_bed_3", "Çiçeklik (3)", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "pots", "PROP", 3.403f, 0.5035f, 3.403f, 140, false, 1.3f, 1.3f, "🌷", 0xFF9C7E63L, 10, false, true, "Çiçeklik (3) — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("flower_bed_4", "flower_bed_4", "Çiçeklik (4)", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "pots", "PROP", 4f, 0.3456f, 4f, 92, false, 1.3f, 1.3f, "🌷", 0xFF9C7E63L, 10, false, true, "Çiçeklik (4) — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("flower_bed_5", "flower_bed_5", "Çiçeklik (5)", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "pots", "PROP", 5.1599f, 0.3121f, 3.4799f, 104, false, 1.3f, 1.3f, "🌷", 0xFF9C7E63L, 10, false, true, "Çiçeklik (5) — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("flower_pot", "flower_pot", "Çiçek Saksısı", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "pots", "PROP", 0.8847f, 1.8089f, 0.8544f, 256, false, 0.4424f, 0.4272f, "🌸", 0xFF9C7E63L, 11, false, true, "Çiçek Saksısı — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("flower_pot_2", "flower_pot_2", "Çiçek Saksısı (2)", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "pots", "PROP", 1.44f, 2.0165f, 0.7312f, 884, false, 0.72f, 0.3656f, "🌸", 0xFF9C7E63L, 12, false, true, "Çiçek Saksısı (2) — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("flower_pot_3", "flower_pot_3", "Çiçek Saksısı (3)", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "pots", "PROP", 0.5989f, 1.6694f, 0.5617f, 536, false, 0.2995f, 0.2809f, "🌸", 0xFF9C7E63L, 11, false, true, "Çiçek Saksısı (3) — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("flower_pot_4", "flower_pot_4", "Çiçek Saksısı (4)", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "pots", "PROP", 1.0318f, 1.8536f, 0.6182f, 780, false, 0.5159f, 0.3091f, "🌸", 0xFF9C7E63L, 12, false, true, "Çiçek Saksısı (4) — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("flower_pot_5", "flower_pot_5", "Çiçek Saksısı (5)", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "pots", "PROP", 0.5917f, 1.151f, 0.6832f, 833, false, 0.2959f, 0.3416f, "🌸", 0xFF9C7E63L, 12, false, true, "Çiçek Saksısı (5) — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("flower_pot_6", "flower_pot_6", "Çiçek Saksısı (6)", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "pots", "PROP", 0.8771f, 2.2569f, 0.9693f, 6892, false, 0.4386f, 0.4847f, "🌸", 0xFF9C7E63L, 27, false, true, "Çiçek Saksısı (6) — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("flower_pot_7", "flower_pot_7", "Çiçek Saksısı (7)", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "pots", "PROP", 0.9541f, 1.2101f, 1.017f, 3218, false, 0.4771f, 0.5085f, "🌸", 0xFF9C7E63L, 18, false, true, "Çiçek Saksısı (7) — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("flowers", "flowers", "Bahçe Çiçekleri", "outdoor_decorations", "Dış Mekan Dekor", "decor", "nature", "plants", "FOLIAGE", 2.1264f, 1.1218f, 2.0814f, 1600, true, 0f, 0f, "🌸", 0xFF7FA65AL, 14, false, true, "Bahçe Çiçekleri — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("garden_lamp", "garden_lamp", "Bahçe Lambası", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "lighting", "PROP", 0.2744f, 0.5343f, 0.2744f, 124, false, 0.1372f, 0.1372f, "💡", 0xFF9C7E63L, 10, true, true, "Bahçe Lambası — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("grill", "grill", "Mangal", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "furniture", "PROP", 0.9431f, 1.2718f, 0.9431f, 504, false, 0.4716f, 0.4716f, "🍖", 0xFF9C7E63L, 11, false, true, "Mangal — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("hanging_flower_pot", "hanging_flower_pot", "Asma Saksı", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "pots", "PROP", 0.9223f, 2.2569f, 0.9186f, 7612, false, 0.4612f, 0.4593f, "🌸", 0xFF9C7E63L, 29, false, true, "Asma Saksı — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("japanese_sedge", "japanese_sedge", "Japon Çimi", "outdoor_decorations", "Dış Mekan Dekor", "decor", "nature", "plants", "FOLIAGE", 2.6303f, 0.7277f, 2.6053f, 956, true, 0f, 0f, "📦", 0xFF7FA65AL, 12, false, true, "Japon Çimi — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("od_bench", "od_bench", "Bahçe Bankı", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "furniture", "PROP", 1.9796f, 0.5199f, 0.5927f, 92, false, 0.9898f, 0.2964f, "🪑", 0xFF9C7E63L, 10, false, true, "Bahçe Bankı — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("od_chair", "od_chair", "Bahçe Sandalyesi", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "furniture", "PROP", 0.8759f, 1.4543f, 1.1062f, 468, false, 0.438f, 0.5531f, "🪑", 0xFF9C7E63L, 11, false, true, "Bahçe Sandalyesi — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("od_cup", "od_cup", "Bahçe Fincanı", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "pots", "PROP", 0.1727f, 0.3189f, 0.1727f, 124, false, 0.0864f, 0.0864f, "☕", 0xFF9C7E63L, 10, false, true, "Bahçe Fincanı — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("od_cup_tea", "od_cup_tea", "Çay Fincanı", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "pots", "PROP", 0.2123f, 0.0965f, 0.2415f, 248, false, 0.1062f, 0.1208f, "☕", 0xFF9C7E63L, 11, false, true, "Çay Fincanı — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("od_gazebo", "od_gazebo", "Bahçe Kamelyası", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "furniture", "PROP", 5.8052f, 6.6508f, 5.8052f, 1584, false, 1.3f, 1.3f, "🛖", 0xFF9C7E63L, 14, false, true, "Bahçe Kamelyası — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("od_lamp", "od_lamp", "Bahçe Feneri", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "lighting", "PROP", 0.2829f, 0.8515f, 0.3136f, 1138, false, 0.1415f, 0.1568f, "💡", 0xFF9C7E63L, 13, true, true, "Bahçe Feneri — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("od_rock", "od_rock", "Bahçe Kayası", "outdoor_decorations", "Dış Mekan Dekor", "decor", "nature", "rocks", "ROCK", 2.6297f, 2.0398f, 3.6054f, 48, false, 1.3f, 1.3f, "🪨", 0xFF8E8980L, 10, false, true, "Bahçe Kayası — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("od_rock_2", "od_rock_2", "Bahçe Kayası (2)", "outdoor_decorations", "Dış Mekan Dekor", "decor", "nature", "rocks", "ROCK", 2.5618f, 1.01f, 2.7527f, 48, false, 1.2809f, 1.3f, "🪨", 0xFF8E8980L, 10, false, true, "Bahçe Kayası (2) — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("od_rock_3", "od_rock_3", "Bahçe Kayası (3)", "outdoor_decorations", "Dış Mekan Dekor", "decor", "nature", "rocks", "ROCK", 2.536f, 1.5575f, 2.6925f, 48, false, 1.268f, 1.3f, "🪨", 0xFF8E8980L, 10, false, true, "Bahçe Kayası (3) — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("od_table", "od_table", "Bahçe Masası", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "furniture", "PROP", 1.5848f, 0.6212f, 1.5848f, 220, false, 0.7924f, 0.7924f, "🪑", 0xFF9C7E63L, 11, false, true, "Bahçe Masası — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("od_tree", "od_tree", "Süs Ağacı", "outdoor_decorations", "Dış Mekan Dekor", "decor", "nature", "trees", "TREE", 9.4503f, 14.6434f, 9.57f, 4632, false, 0.55f, 0.55f, "🌳", 0xFF4F8E44L, 22, false, true, "Süs Ağacı — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("parasol", "parasol", "Güneş Şemsiyesi", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "furniture", "PROP", 4.8727f, 3.7751f, 4.8727f, 88, false, 1.3f, 1.3f, "⛱", 0xFF9C7E63L, 10, false, true, "Güneş Şemsiyesi — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("pillar", "pillar", "Taş Sütun", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "utility", "PROP", 0.881f, 4.333f, 0.881f, 260, false, 0.4405f, 0.4405f, "🏛", 0xFF9C7E63L, 11, false, true, "Taş Sütun — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("rock_4", "rock_4", "Doğal Kaya", "outdoor_decorations", "Dış Mekan Dekor", "decor", "nature", "rocks", "ROCK", 2.6797f, 2.0279f, 3.4985f, 48, false, 1.3f, 1.3f, "🪨", 0xFF8E8980L, 10, false, true, "Doğal Kaya — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("rock_5", "rock_5", "Doğal Kaya (2)", "outdoor_decorations", "Dış Mekan Dekor", "decor", "nature", "rocks", "ROCK", 3.0902f, 1.561f, 2.9168f, 48, false, 1.3f, 1.3f, "🪨", 0xFF8E8980L, 10, false, true, "Doğal Kaya (2) — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("sleepbed", "sleepbed", "Bahçe Yatağı", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "furniture", "PROP", 5.6179f, 4.7774f, 4.3615f, 476, false, 1.3f, 1.3f, "🛏", 0xFF9C7E63L, 11, false, true, "Bahçe Yatağı — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("statue", "statue", "Bahçe Heykeli", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "pots", "PROP", 1.7163f, 1.623f, 1.3541f, 720, false, 0.8582f, 0.6771f, "🗿", 0xFF9C7E63L, 12, false, true, "Bahçe Heykeli — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("statue_2", "statue_2", "Bahçe Heykeli (2)", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "pots", "PROP", 0.7701f, 2.0586f, 0.472f, 1289, false, 0.3851f, 0.236f, "🗿", 0xFF9C7E63L, 13, false, true, "Bahçe Heykeli (2) — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("statue_3", "statue_3", "Bahçe Heykeli (3)", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "pots", "PROP", 1.0684f, 1.8146f, 0.4954f, 1035, false, 0.5342f, 0.2477f, "🗿", 0xFF9C7E63L, 13, false, true, "Bahçe Heykeli (3) — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("statue_4", "statue_4", "Bahçe Heykeli (4)", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "pots", "PROP", 1.3057f, 2.625f, 0.8615f, 863, false, 0.6529f, 0.4308f, "🗿", 0xFF9C7E63L, 12, false, true, "Bahçe Heykeli (4) — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("statue_5", "statue_5", "Bahçe Heykeli (5)", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "pots", "PROP", 0.8313f, 2.0186f, 0.7311f, 1441, false, 0.4157f, 0.3656f, "🗿", 0xFF9C7E63L, 14, false, true, "Bahçe Heykeli (5) — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("statue_6", "statue_6", "Bahçe Heykeli (6)", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "pots", "PROP", 0.7357f, 1.3102f, 0.7606f, 420, false, 0.3679f, 0.3803f, "🗿", 0xFF9C7E63L, 11, false, true, "Bahçe Heykeli (6) — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("statue_7", "statue_7", "Bahçe Heykeli (7)", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "pots", "PROP", 1.0199f, 1.3545f, 0.6936f, 1367, false, 0.51f, 0.3468f, "🗿", 0xFF9C7E63L, 13, false, true, "Bahçe Heykeli (7) — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("statue_8", "statue_8", "Bahçe Heykeli (8)", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "pots", "PROP", 0.8504f, 1.59f, 1.3738f, 758, false, 0.4252f, 0.6869f, "🗿", 0xFF9C7E63L, 12, false, true, "Bahçe Heykeli (8) — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("table_2", "table_2", "Bahçe Masası (2)", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "furniture", "PROP", 0.8583f, 0.7642f, 0.8583f, 392, false, 0.4292f, 0.4292f, "🪑", 0xFF9C7E63L, 11, false, true, "Bahçe Masası (2) — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("table_3", "table_3", "Bahçe Masası (3)", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "furniture", "PROP", 2.1324f, 0.9411f, 1.1127f, 92, false, 1.0662f, 0.5564f, "🪑", 0xFF9C7E63L, 10, false, true, "Bahçe Masası (3) — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("water_fountain", "water_fountain", "Su Fıskiyeli Çeşme", "outdoor_decorations", "Dış Mekan Dekor", "decor", "garden", "pots", "PROP", 1.8224f, 2.4303f, 1.8224f, 620, false, 0.9112f, 0.9112f, "⛲", 0xFF9C7E63L, 12, false, true, "Su Fıskiyeli Çeşme — Dış Mekan Dekor 3D modeli"),
        PendingPackRecord("barrel_open", "barrel_open", "Açık Fıçı", "survival_kit", "Keşif Kiti", "props", "garden", "utility", "PROP", 0.7095f, 1.032f, 0.7095f, 380, false, 0.3548f, 0.3548f, "🛢", 0xFF8A7A5CL, 7, false, true, "Açık Fıçı — Keşif Kiti 3D modeli"),
        PendingPackRecord("bedroll", "bedroll", "Uyku Tulumu", "survival_kit", "Keşif Kiti", "props", "garden", "utility", "PROP", 0.7812f, 0.269f, 0.269f, 424, false, 0.3906f, 0.1345f, "🛌", 0xFF8A7A5CL, 7, false, true, "Uyku Tulumu — Keşif Kiti 3D modeli"),
        PendingPackRecord("bedroll_2", "bedroll_2", "Uyku Tulumu (2)", "survival_kit", "Keşif Kiti", "props", "garden", "utility", "PROP", 0.7812f, 0.2245f, 1.8227f, 344, false, 0.3906f, 0.9114f, "🛌", 0xFF8A7A5CL, 7, false, true, "Uyku Tulumu (2) — Keşif Kiti 3D modeli"),
        PendingPackRecord("bedroll_frame", "bedroll_frame", "Uyku Tulumu Çerçevesi", "survival_kit", "Keşif Kiti", "props", "garden", "utility", "PROP", 0.8167f, 0.4431f, 1.8188f, 140, false, 0.4084f, 0.9094f, "🛌", 0xFF8A7A5CL, 6, false, true, "Uyku Tulumu Çerçevesi — Keşif Kiti 3D modeli"),
        PendingPackRecord("box", "box", "Ahşap Sandık", "survival_kit", "Keşif Kiti", "props", "garden", "utility", "PROP", 0.75f, 0.75f, 0.75f, 124, false, 0.375f, 0.375f, "📦", 0xFF8A7A5CL, 6, false, true, "Ahşap Sandık — Keşif Kiti 3D modeli"),
        PendingPackRecord("box_open", "box_open", "Açık Sandık", "survival_kit", "Keşif Kiti", "props", "garden", "utility", "PROP", 0.75f, 0.9188f, 0.75f, 156, false, 0.375f, 0.375f, "📦", 0xFF8A7A5CL, 6, false, true, "Açık Sandık — Keşif Kiti 3D modeli"),
        PendingPackRecord("campfire", "campfire", "Kamp Ateşi", "survival_kit", "Keşif Kiti", "props", "garden", "lighting", "PROP", 1.29f, 0.8437f, 0.8077f, 641, false, 0.645f, 0.4039f, "🔥", 0xFF8A7A5CL, 8, true, true, "Kamp Ateşi — Keşif Kiti 3D modeli"),
        PendingPackRecord("chest", "chest", "Hazine Sandığı", "survival_kit", "Keşif Kiti", "props", "garden", "utility", "PROP", 0.7812f, 0.7884f, 0.7812f, 268, false, 0.3906f, 0.3906f, "📦", 0xFF8A7A5CL, 7, false, true, "Hazine Sandığı — Keşif Kiti 3D modeli"),
        PendingPackRecord("fence_fortified", "fence_fortified", "Güçlendirilmiş Çit", "survival_kit", "Keşif Kiti", "props", "garden", "utility", "PROP", 1.5f, 1.5524f, 0.159f, 276, false, 0.75f, 0.08f, "🚧", 0xFF8A7A5CL, 7, false, true, "Güçlendirilmiş Çit — Keşif Kiti 3D modeli"),
        PendingPackRecord("fence_frame", "fence_frame", "Çit Çerçevesi", "survival_kit", "Keşif Kiti", "props", "garden", "utility", "PROP", 1.5f, 1.5524f, 0.1283f, 64, false, 0.75f, 0.08f, "🚧", 0xFF8A7A5CL, 6, false, true, "Çit Çerçevesi — Keşif Kiti 3D modeli"),
        PendingPackRecord("fish", "fish", "Balık", "survival_kit", "Keşif Kiti", "props", "garden", "utility", "PROP", 0.6146f, 0.319f, 0.1959f, 233, false, 0.3073f, 0.098f, "🐟", 0xFF8A7A5CL, 7, false, true, "Balık — Keşif Kiti 3D modeli"),
        PendingPackRecord("fishing_stand", "fishing_stand", "Balıkçılık Standı", "survival_kit", "Keşif Kiti", "props", "garden", "utility", "PROP", 1.1835f, 0.828f, 0.7598f, 100, false, 0.5918f, 0.3799f, "🐟", 0xFF8A7A5CL, 6, false, true, "Balıkçılık Standı — Keşif Kiti 3D modeli"),
        PendingPackRecord("floor", "floor", "Kamp Zemini", "survival_kit", "Keşif Kiti", "props", "garden", "utility", "PROP", 1.4679f, 0.12f, 1.4679f, 224, true, 0f, 0f, "📦", 0xFF8A7A5CL, 7, false, true, "Kamp Zemini — Keşif Kiti 3D modeli"),
        PendingPackRecord("grass", "grass", "Yabani Ot", "survival_kit", "Keşif Kiti", "props", "nature", "plants", "FOLIAGE", 0.7035f, 0.4275f, 0.7719f, 36, true, 0f, 0f, "🌾", 0xFF7FA65AL, 6, false, true, "Yabani Ot — Keşif Kiti 3D modeli"),
        PendingPackRecord("grass_2", "grass_2", "Yabani Ot (2)", "survival_kit", "Keşif Kiti", "props", "nature", "plants", "FOLIAGE", 1.4277f, 0.4275f, 1.4619f, 144, true, 0f, 0f, "🌾", 0xFF7FA65AL, 6, false, true, "Yabani Ot (2) — Keşif Kiti 3D modeli"),
        PendingPackRecord("pickaxe", "pickaxe", "Kazma", "survival_kit", "Keşif Kiti", "props", "garden", "utility", "PROP", 0.5358f, 0.72f, 0.1161f, 100, false, 0.2679f, 0.08f, "🪓", 0xFF8A7A5CL, 6, false, true, "Kazma — Keşif Kiti 3D modeli"),
        PendingPackRecord("resource_stone", "resource_stone", "Kaynak Taşı", "survival_kit", "Keşif Kiti", "props", "nature", "rocks", "ROCK", 0.496f, 0.3204f, 0.4266f, 44, true, 0f, 0f, "🪨", 0xFF8E8980L, 6, false, true, "Kaynak Taşı — Keşif Kiti 3D modeli"),
        PendingPackRecord("rock_flat", "rock_flat", "Düz Kaya", "survival_kit", "Keşif Kiti", "props", "nature", "rocks", "ROCK", 5.3592f, 0.495f, 4.3435f, 214, true, 0f, 0f, "🪨", 0xFF8E8980L, 7, false, true, "Düz Kaya — Keşif Kiti 3D modeli"),
        PendingPackRecord("rock_flat_grass", "rock_flat_grass", "Otlu Düz Kaya", "survival_kit", "Keşif Kiti", "props", "nature", "rocks", "ROCK", 5.3592f, 0.495f, 4.3435f, 254, true, 0f, 0f, "🌾", 0xFF8E8980L, 7, false, true, "Otlu Düz Kaya — Keşif Kiti 3D modeli"),
        PendingPackRecord("signpost", "signpost", "Yön Tabelası", "survival_kit", "Keşif Kiti", "props", "garden", "utility", "PROP", 0.6424f, 1.3802f, 0.1289f, 84, false, 0.3212f, 0.08f, "🪧", 0xFF8A7A5CL, 6, false, true, "Yön Tabelası — Keşif Kiti 3D modeli"),
        PendingPackRecord("signpost_single", "signpost_single", "Tekli Yön Tabelası", "survival_kit", "Keşif Kiti", "props", "garden", "utility", "PROP", 0.6259f, 1.3802f, 0.1289f, 48, false, 0.313f, 0.08f, "🪧", 0xFF8A7A5CL, 6, false, true, "Tekli Yön Tabelası — Keşif Kiti 3D modeli"),
        PendingPackRecord("sk_barrel", "sk_barrel", "Fıçı", "survival_kit", "Keşif Kiti", "props", "garden", "utility", "PROP", 0.7095f, 1.032f, 0.7095f, 412, false, 0.3548f, 0.3548f, "🛢", 0xFF8A7A5CL, 7, false, true, "Fıçı — Keşif Kiti 3D modeli"),
        PendingPackRecord("sk_rock", "sk_rock", "Kamp Kayası", "survival_kit", "Keşif Kiti", "props", "nature", "rocks", "ROCK", 2.3511f, 1.53f, 1.6403f, 96, false, 1.1756f, 0.8202f, "🪨", 0xFF8E8980L, 6, false, true, "Kamp Kayası — Keşif Kiti 3D modeli"),
        PendingPackRecord("sk_rock_2", "sk_rock_2", "Kamp Kayası (2)", "survival_kit", "Keşif Kiti", "props", "nature", "rocks", "ROCK", 2.3972f, 1.2558f, 2.1741f, 120, false, 1.1986f, 1.0871f, "🪨", 0xFF8E8980L, 6, false, true, "Kamp Kayası (2) — Keşif Kiti 3D modeli"),
        PendingPackRecord("sk_rock_3", "sk_rock_3", "Kamp Kayası (3)", "survival_kit", "Keşif Kiti", "props", "nature", "rocks", "ROCK", 1.6655f, 1.1781f, 1.2972f, 68, false, 0.8328f, 0.6486f, "🪨", 0xFF8E8980L, 6, false, true, "Kamp Kayası (3) — Keşif Kiti 3D modeli"),
        PendingPackRecord("sk_shovel", "sk_shovel", "Kürek", "survival_kit", "Keşif Kiti", "props", "garden", "utility", "PROP", 0.2128f, 0.87f, 0.0928f, 124, false, 0.1064f, 0.08f, "⛏", 0xFF8A7A5CL, 6, false, true, "Kürek — Keşif Kiti 3D modeli"),
        PendingPackRecord("sk_tent", "sk_tent", "Kamp Çadırı", "survival_kit", "Keşif Kiti", "props", "garden", "utility", "PROP", 1.6177f, 1.3793f, 1.687f, 352, false, 0.8089f, 0.8435f, "⛺", 0xFF8A7A5CL, 7, false, true, "Kamp Çadırı — Keşif Kiti 3D modeli"),
        PendingPackRecord("sk_tree", "sk_tree", "Kamp Ağacı", "survival_kit", "Keşif Kiti", "props", "nature", "trees", "TREE", 1.6586f, 4.2329f, 1.5787f, 200, false, 0.3f, 0.3f, "🌳", 0xFF4F8E44L, 6, false, true, "Kamp Ağacı — Keşif Kiti 3D modeli"),
        PendingPackRecord("sk_workbench", "sk_workbench", "Ahşap Tezgah", "survival_kit", "Keşif Kiti", "props", "garden", "utility", "PROP", 0.8663f, 0.7659f, 0.8063f, 226, false, 0.4332f, 0.4032f, "🛠", 0xFF8A7A5CL, 7, false, true, "Ahşap Tezgah — Keşif Kiti 3D modeli"),
        PendingPackRecord("structure", "structure", "Ahşap Baraka", "survival_kit", "Keşif Kiti", "props", "garden", "utility", "PROP", 1.5f, 1.5524f, 1.5f, 128, false, 0.75f, 0.75f, "🛖", 0xFF8A7A5CL, 6, false, true, "Ahşap Baraka — Keşif Kiti 3D modeli"),
        PendingPackRecord("structure_base", "structure_base", "Baraka Tabanı", "survival_kit", "Keşif Kiti", "props", "garden", "utility", "PROP", 1.5f, 1.6124f, 1.5f, 360, false, 0.75f, 0.75f, "🛖", 0xFF8A7A5CL, 7, false, true, "Baraka Tabanı — Keşif Kiti 3D modeli"),
        PendingPackRecord("structure_cloth", "structure_cloth", "Kumaş Baraka", "survival_kit", "Keşif Kiti", "props", "garden", "utility", "PROP", 1.5f, 1.5524f, 1.5f, 168, false, 0.75f, 0.75f, "🛖", 0xFF8A7A5CL, 6, false, true, "Kumaş Baraka — Keşif Kiti 3D modeli"),
        PendingPackRecord("structure_roof", "structure_roof", "Baraka Çatısı", "survival_kit", "Keşif Kiti", "props", "garden", "utility", "PROP", 1.5983f, 2.0534f, 1.509f, 464, false, 0.7992f, 0.7545f, "🛖", 0xFF8A7A5CL, 7, false, true, "Baraka Çatısı — Keşif Kiti 3D modeli"),
        PendingPackRecord("tent_frame", "tent_frame", "Çadır Çerçevesi", "survival_kit", "Keşif Kiti", "props", "garden", "utility", "PROP", 1.6177f, 1.3793f, 1.687f, 180, false, 0.8089f, 0.8435f, "⛺", 0xFF8A7A5CL, 6, false, true, "Çadır Çerçevesi — Keşif Kiti 3D modeli"),
        PendingPackRecord("tent_half", "tent_half", "Yarım Çadır", "survival_kit", "Keşif Kiti", "props", "garden", "utility", "PROP", 1.6177f, 1.3793f, 1.687f, 252, false, 0.8089f, 0.8435f, "⛺", 0xFF8A7A5CL, 7, false, true, "Yarım Çadır — Keşif Kiti 3D modeli"),
        PendingPackRecord("tool_axe", "tool_axe", "Balta", "survival_kit", "Keşif Kiti", "props", "garden", "utility", "PROP", 0.3435f, 0.768f, 0.1161f, 144, false, 0.1718f, 0.08f, "🪓", 0xFF8A7A5CL, 6, false, true, "Balta — Keşif Kiti 3D modeli"),
        PendingPackRecord("tool_hoe", "tool_hoe", "Çapa", "survival_kit", "Keşif Kiti", "props", "garden", "utility", "PROP", 0.2543f, 0.72f, 0.2128f, 64, false, 0.1272f, 0.1064f, "⛏", 0xFF8A7A5CL, 6, false, true, "Çapa — Keşif Kiti 3D modeli"),
        PendingPackRecord("tree_fall", "tree_fall", "Devrilmiş Ağaç", "survival_kit", "Keşif Kiti", "props", "nature", "trees", "TREE", 1.6586f, 4.0467f, 1.5787f, 200, false, 0.3f, 0.3f, "🌳", 0xFF4F8E44L, 6, false, true, "Devrilmiş Ağaç — Keşif Kiti 3D modeli"),
        PendingPackRecord("tree_fall_large", "tree_fall_large", "Büyük Devrilmiş Ağaç", "survival_kit", "Keşif Kiti", "props", "nature", "trees", "TREE", 1.6586f, 5.1329f, 1.5787f, 208, false, 0.3f, 0.3f, "🌳", 0xFF4F8E44L, 7, false, true, "Büyük Devrilmiş Ağaç — Keşif Kiti 3D modeli"),
        PendingPackRecord("tree_large", "tree_large", "Büyük Ağaç", "survival_kit", "Keşif Kiti", "props", "nature", "trees", "TREE", 1.6586f, 5.1329f, 1.5787f, 208, false, 0.3f, 0.3f, "🌳", 0xFF4F8E44L, 7, false, true, "Büyük Ağaç — Keşif Kiti 3D modeli"),
        PendingPackRecord("twig", "twig", "Kuru Dal", "survival_kit", "Keşif Kiti", "props", "garden", "utility", "PROP", 0.5134f, 0.1873f, 0.5134f, 64, false, 0.2567f, 0.2567f, "📦", 0xFF8A7A5CL, 6, false, true, "Kuru Dal — Keşif Kiti 3D modeli"),
        PendingPackRecord("workbench_anvil", "workbench_anvil", "Örslü Tezgah", "survival_kit", "Keşif Kiti", "props", "garden", "utility", "PROP", 0.9277f, 0.8235f, 0.8063f, 258, false, 0.4639f, 0.4032f, "🛠", 0xFF8A7A5CL, 7, false, true, "Örslü Tezgah — Keşif Kiti 3D modeli"),
        PendingPackRecord("workbench_grind", "workbench_grind", "Bileme Tezgahı", "survival_kit", "Keşif Kiti", "props", "garden", "utility", "PROP", 0.7812f, 0.8401f, 0.9374f, 460, false, 0.3906f, 0.4687f, "🛠", 0xFF8A7A5CL, 7, false, true, "Bileme Tezgahı — Keşif Kiti 3D modeli"),
        PendingPackRecord("axe", "axe", "Balta", "survival_pack", "Hayatta Kalma Seti", "props", "garden", "utility", "PROP", 0.1893f, 0.4884f, 0.0285f, 236, false, 0.0947f, 0.08f, "🪓", 0xFF8A7A5CL, 7, false, true, "Balta — Hayatta Kalma Seti 3D modeli"),
        PendingPackRecord("backpack", "backpack", "Sırt Çantası", "survival_pack", "Hayatta Kalma Seti", "props", "garden", "utility", "PROP", 0.5014f, 0.4679f, 0.2619f, 1748, false, 0.2507f, 0.131f, "🎒", 0xFF8A7A5CL, 10, false, true, "Sırt Çantası — Hayatta Kalma Seti 3D modeli"),
        PendingPackRecord("battery", "battery", "Pil", "survival_pack", "Hayatta Kalma Seti", "props", "garden", "utility", "PROP", 0.045f, 0.069f, 0.045f, 100, false, 0.08f, 0.08f, "🔋", 0xFF8A7A5CL, 6, false, true, "Pil — Hayatta Kalma Seti 3D modeli"),
        PendingPackRecord("battery_2", "battery_2", "Pil (2)", "survival_pack", "Hayatta Kalma Seti", "props", "garden", "utility", "PROP", 0.0276f, 0.0685f, 0.0276f, 132, false, 0.08f, 0.08f, "🔋", 0xFF8A7A5CL, 6, false, true, "Pil (2) — Hayatta Kalma Seti 3D modeli"),
        PendingPackRecord("bear_trap", "bear_trap", "Ayı Kapanı", "survival_pack", "Hayatta Kalma Seti", "props", "garden", "utility", "PROP", 0.4487f, 0.1013f, 0.5316f, 608, false, 0.2244f, 0.2658f, "🪤", 0xFF8A7A5CL, 8, false, true, "Ayı Kapanı — Hayatta Kalma Seti 3D modeli"),
        PendingPackRecord("can_broken", "can_broken", "Ezik Teneke Kutu", "survival_pack", "Hayatta Kalma Seti", "props", "garden", "utility", "PROP", 0.071f, 0.0956f, 0.071f, 428, false, 0.08f, 0.08f, "🥫", 0xFF8A7A5CL, 7, false, true, "Ezik Teneke Kutu — Hayatta Kalma Seti 3D modeli"),
        PendingPackRecord("can_red", "can_red", "Kırmızı Teneke Kutu", "survival_pack", "Hayatta Kalma Seti", "props", "garden", "utility", "PROP", 0.071f, 0.0956f, 0.071f, 332, false, 0.08f, 0.08f, "🥫", 0xFF8A7A5CL, 7, false, true, "Kırmızı Teneke Kutu — Hayatta Kalma Seti 3D modeli"),
        PendingPackRecord("compass", "compass", "Pusula", "survival_pack", "Hayatta Kalma Seti", "props", "garden", "utility", "PROP", 0.1362f, 0.1208f, 0.1054f, 656, false, 0.08f, 0.08f, "🧭", 0xFF8A7A5CL, 8, false, true, "Pusula — Hayatta Kalma Seti 3D modeli"),
        PendingPackRecord("first_aid_kit", "first_aid_kit", "İlk Yardım Çantası", "survival_pack", "Hayatta Kalma Seti", "props", "garden", "utility", "PROP", 0.2826f, 0.1916f, 0.1015f, 268, false, 0.1413f, 0.08f, "🩹", 0xFF8A7A5CL, 7, false, true, "İlk Yardım Çantası — Hayatta Kalma Seti 3D modeli"),
        PendingPackRecord("first_aid_kit_2", "first_aid_kit_2", "İlk Yardım Çantası (2)", "survival_pack", "Hayatta Kalma Seti", "props", "garden", "utility", "PROP", 0.2345f, 0.2039f, 0.11f, 754, false, 0.1173f, 0.08f, "🩹", 0xFF8A7A5CL, 8, false, true, "İlk Yardım Çantası (2) — Hayatta Kalma Seti 3D modeli"),
        PendingPackRecord("flare_gun", "flare_gun", "İşaret Fişeği Tabancası", "survival_pack", "Hayatta Kalma Seti", "props", "garden", "utility", "PROP", 0.3758f, 0.2484f, 0.0905f, 540, false, 0.1879f, 0.08f, "🧨", 0xFF8A7A5CL, 7, false, true, "İşaret Fişeği Tabancası — Hayatta Kalma Seti 3D modeli"),
        PendingPackRecord("gas_can", "gas_can", "Benzin Bidonu", "survival_pack", "Hayatta Kalma Seti", "props", "garden", "utility", "PROP", 0.2816f, 0.3709f, 0.0923f, 788, false, 0.1408f, 0.08f, "⛽", 0xFF8A7A5CL, 8, false, true, "Benzin Bidonu — Hayatta Kalma Seti 3D modeli"),
        PendingPackRecord("match", "match", "Kibrit", "survival_pack", "Hayatta Kalma Seti", "props", "garden", "utility", "PROP", 0.0062f, 0.0899f, 0.0057f, 28, false, 0.08f, 0.08f, "🔥", 0xFF8A7A5CL, 6, false, true, "Kibrit — Hayatta Kalma Seti 3D modeli"),
        PendingPackRecord("match_burnt", "match_burnt", "Yanmış Kibrit", "survival_pack", "Hayatta Kalma Seti", "props", "garden", "utility", "PROP", 0.0085f, 0.0854f, 0.0123f, 76, false, 0.08f, 0.08f, "🔥", 0xFF8A7A5CL, 6, false, true, "Yanmış Kibrit — Hayatta Kalma Seti 3D modeli"),
        PendingPackRecord("matchbox", "matchbox", "Kibrit Kutusu", "survival_pack", "Hayatta Kalma Seti", "props", "garden", "utility", "PROP", 0.081f, 0.1634f, 0.0248f, 396, false, 0.08f, 0.08f, "🔥", 0xFF8A7A5CL, 7, false, true, "Kibrit Kutusu — Hayatta Kalma Seti 3D modeli"),
        PendingPackRecord("phone", "phone", "Telefon", "survival_pack", "Hayatta Kalma Seti", "props", "garden", "utility", "PROP", 0.0636f, 0.1363f, 0.0091f, 224, false, 0.08f, 0.08f, "📱", 0xFF8A7A5CL, 7, false, true, "Telefon — Hayatta Kalma Seti 3D modeli"),
        PendingPackRecord("pot_2", "pot_2", "Tencere (2)", "survival_pack", "Hayatta Kalma Seti", "props", "garden", "utility", "PROP", 0.1791f, 0.0627f, 0.2111f, 326, false, 0.0896f, 0.1056f, "🍳", 0xFF8A7A5CL, 7, false, true, "Tencere (2) — Hayatta Kalma Seti 3D modeli"),
        PendingPackRecord("propane_tank", "propane_tank", "Tüp", "survival_pack", "Hayatta Kalma Seti", "props", "garden", "utility", "PROP", 0.3233f, 0.4336f, 0.3075f, 516, false, 0.1617f, 0.1538f, "⛽", 0xFF8A7A5CL, 7, false, true, "Tüp — Hayatta Kalma Seti 3D modeli"),
        PendingPackRecord("radio", "radio", "Telsiz", "survival_pack", "Hayatta Kalma Seti", "props", "garden", "utility", "PROP", 0.2528f, 0.3153f, 0.0855f, 481, false, 0.1264f, 0.08f, "📻", 0xFF8A7A5CL, 7, false, true, "Telsiz — Hayatta Kalma Seti 3D modeli"),
        PendingPackRecord("raft", "raft", "Sal", "survival_pack", "Hayatta Kalma Seti", "props", "garden", "utility", "PROP", 1.7946f, 0.6453f, 3.5468f, 1036, false, 0.8973f, 1.3f, "🛶", 0xFF8A7A5CL, 9, false, true, "Sal — Hayatta Kalma Seti 3D modeli"),
        PendingPackRecord("raft_paddle", "raft_paddle", "Sal Küreği", "survival_pack", "Hayatta Kalma Seti", "props", "garden", "utility", "PROP", 0.2507f, 0.0456f, 2.2278f, 264, false, 0.1254f, 1.1139f, "🛶", 0xFF8A7A5CL, 7, false, true, "Sal Küreği — Hayatta Kalma Seti 3D modeli"),
        PendingPackRecord("sp_bonfire", "sp_bonfire", "Şenlik Ateşi", "survival_pack", "Hayatta Kalma Seti", "props", "garden", "lighting", "PROP", 0.3263f, 0.3467f, 0.2976f, 704, false, 0.1632f, 0.1488f, "🔥", 0xFF8A7A5CL, 8, true, true, "Şenlik Ateşi — Hayatta Kalma Seti 3D modeli"),
        PendingPackRecord("sp_can", "sp_can", "Konserve Kutusu", "survival_pack", "Hayatta Kalma Seti", "props", "garden", "utility", "PROP", 0.071f, 0.0956f, 0.071f, 428, false, 0.08f, 0.08f, "🥫", 0xFF8A7A5CL, 7, false, true, "Konserve Kutusu — Hayatta Kalma Seti 3D modeli"),
        PendingPackRecord("sp_knife", "sp_knife", "Kamp Bıçağı", "survival_pack", "Hayatta Kalma Seti", "props", "garden", "utility", "PROP", 0.0398f, 0.2344f, 0.0117f, 450, false, 0.08f, 0.08f, "🔪", 0xFF8A7A5CL, 7, false, true, "Kamp Bıçağı — Hayatta Kalma Seti 3D modeli"),
        PendingPackRecord("sp_pan", "sp_pan", "Kamp Tavası", "survival_pack", "Hayatta Kalma Seti", "props", "garden", "utility", "PROP", 0.2584f, 0.0513f, 0.4237f, 246, false, 0.1292f, 0.2119f, "🍳", 0xFF8A7A5CL, 7, false, true, "Kamp Tavası — Hayatta Kalma Seti 3D modeli"),
        PendingPackRecord("sp_pot", "sp_pot", "Kamp Tenceresi", "survival_pack", "Hayatta Kalma Seti", "props", "garden", "utility", "PROP", 0.2584f, 0.156f, 0.3046f, 326, false, 0.1292f, 0.1523f, "🍳", 0xFF8A7A5CL, 7, false, true, "Kamp Tenceresi — Hayatta Kalma Seti 3D modeli"),
        PendingPackRecord("sp_shovel", "sp_shovel", "Kamp Küreği", "survival_pack", "Hayatta Kalma Seti", "props", "garden", "utility", "PROP", 0.1207f, 0.581f, 0.0276f, 322, false, 0.08f, 0.08f, "⛏", 0xFF8A7A5CL, 7, false, true, "Kamp Küreği — Hayatta Kalma Seti 3D modeli"),
        PendingPackRecord("sp_tent", "sp_tent", "Seyahat Çadırı", "survival_pack", "Hayatta Kalma Seti", "props", "garden", "utility", "PROP", 2.1871f, 1.5487f, 3.7302f, 784, false, 1.0936f, 1.3f, "⛺", 0xFF8A7A5CL, 8, false, true, "Seyahat Çadırı — Hayatta Kalma Seti 3D modeli"),
        PendingPackRecord("torch", "torch", "Meşale", "survival_pack", "Hayatta Kalma Seti", "props", "garden", "lighting", "PROP", 0.1015f, 0.3768f, 0.0999f, 610, false, 0.08f, 0.08f, "🔦", 0xFF8A7A5CL, 8, true, true, "Meşale — Hayatta Kalma Seti 3D modeli"),
        PendingPackRecord("water_bottle", "water_bottle", "Su Şişesi", "survival_pack", "Hayatta Kalma Seti", "props", "garden", "utility", "PROP", 0.0749f, 0.2153f, 0.0749f, 288, false, 0.08f, 0.08f, "🍾", 0xFF8A7A5CL, 7, false, true, "Su Şişesi — Hayatta Kalma Seti 3D modeli"),
        PendingPackRecord("wood_log", "wood_log", "Odun Kütüğü", "survival_pack", "Hayatta Kalma Seti", "props", "garden", "utility", "PROP", 0.5653f, 0.164f, 0.1664f, 202, false, 0.2827f, 0.0832f, "᪺", 0xFF8A7A5CL, 7, false, true, "Odun Kütüğü — Hayatta Kalma Seti 3D modeli"),
        PendingPackRecord("wooden_torch", "wooden_torch", "Ahşap Meşale", "survival_pack", "Hayatta Kalma Seti", "props", "garden", "lighting", "PROP", 0.0686f, 0.4036f, 0.0628f, 448, false, 0.08f, 0.08f, "🔦", 0xFF8A7A5CL, 7, true, true, "Ahşap Meşale — Hayatta Kalma Seti 3D modeli"),

    )

    val byId: Map<String, PendingPackRecord> = records.associateBy { it.id }

    /** The 279 records that are full gameplay props (the coffee_table alias is excluded). */
    val gameRecords: List<PendingPackRecord> = records.filter { it.inGameCatalog }

    val gamePropIdList: List<String> = gameRecords.map { it.id }

    val gamePropIds: Set<String> = gamePropIdList.toSet()

    fun gameRecordFor(id: String): PendingPackRecord? = byId[id]?.takeIf { it.inGameCatalog }

    fun isPendingProp(id: String): Boolean = gamePropIds.contains(id)

    /** Placement zone for a pending prop: house props stay indoors, everything else outdoors. */
    fun zoneForProp(id: String): String? {
        val rec = gameRecordFor(id) ?: return null
        return if (rec.gameCategory == "house") "house" else "garden"
    }

    fun isWalkableProp(id: String): Boolean = gameRecordFor(id)?.walkable == true

    /** Rotation-free collision half extents for solid pending props (null when walkable/unknown). */
    fun halfExtentsFor(id: String): Pair<Float, Float>? {
        val rec = gameRecordFor(id) ?: return null
        if (rec.walkable) return null
        return rec.collisionHalfX to rec.collisionHalfZ
    }

    /** True world height in meters for renderer top-height estimates. */
    fun topHeightFor(id: String): Float? = gameRecordFor(id)?.heightMeters

    fun idsIn(gameCategory: String, gameSubCategory: String): List<String> =
        gameRecords
            .filter { it.gameCategory == gameCategory && it.gameSubCategory == gameSubCategory }
            .map { it.id }

    fun capabilityFor(id: String): ModelCapability? {
        val rec = gameRecordFor(id) ?: return null
        return ModelCapability(
            id = rec.id,
            label = rec.name,
            isPlanar = false,
            refWidth = rec.widthMeters,
            refHeight = rec.heightMeters,
            refDepth = rec.depthMeters,
            centerYOffset = rec.heightMeters * 0.5f,
            // Yeni Paket Faz 3 — oturma/yatma/masa aileleri gerçek eksenlere açılır;
            // diğer kayıtlar UNIFORM_ONLY'yi korur.
            allowedAxes = SeatingFurnitureCatalog.axesFor(rec.id) ?: setOf(CustomizeAxis.UNIFORM_ONLY),
            materialRegions = regionsFor(rec),
            minScale = 0.65f,
            maxScale = 1.65f
        )
    }

    private fun regionsFor(rec: PendingPackRecord): List<MaterialRegion> = when {
        rec.modelCategory == "TREE" -> listOf(MaterialRegion.WOOD)
        rec.modelCategory == "ROCK" -> listOf(MaterialRegion.STONE)
        rec.modelCategory == "FOLIAGE" -> listOf(MaterialRegion.SURFACE)
        rec.modelCategory == "FURNITURE" -> listOf(MaterialRegion.WOOD, MaterialRegion.FABRIC, MaterialRegion.METAL)
        rec.pack == "cooking_assets" -> listOf(MaterialRegion.METAL, MaterialRegion.PLASTIC, MaterialRegion.SURFACE)
        else -> listOf(MaterialRegion.WOOD, MaterialRegion.METAL, MaterialRegion.SURFACE)
    }

    fun gardenAccessories(): List<GardenAccessory> = gameRecords.map { rec ->
        GardenAccessory(
            id = rec.id,
            name = rec.name,
            emoji = rec.emoji,
            tintColor = Color(rec.tintColor),
            cost = rec.cost,
            spriteCol = -1,
            spriteRow = -1,
            emitsLightAtNight = rec.emitsLightAtNight,
            description = rec.description
        )
    }

    fun placeablePropDefs(): List<IsometricPropDef> = gameRecords.map { rec ->
        IsometricPropDef(
            id = rec.id,
            name = rec.name,
            sheet = "custom",
            col = -1,
            row = -1,
            category = if (rec.gameCategory == "house") "house" else "garden",
            cost = rec.cost,
            unlockLevel = 1,
            emitsLightAtNight = rec.emitsLightAtNight,
            baseSizeDp = previewSizeDp(rec),
            description = rec.description
        )
    }

    private fun previewSizeDp(rec: PendingPackRecord): Float = when {
        rec.modelCategory == "TREE" -> 124f
        rec.modelCategory == "FOLIAGE" -> 52f
        rec.modelCategory == "ROCK" -> 64f
        else -> (44f + (rec.widthMeters + rec.heightMeters + rec.depthMeters) * 14f).coerceIn(44f, 96f)
    }
}
