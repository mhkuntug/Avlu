package com.example.data.model

import androidx.compose.ui.graphics.Color

/**
 * Single source of truth for the 142 verified CC0-1.0 furniture, bathroom, and interior
 * GLB models from `ultimate_furniture` (20) and `ultimate_house_interior` (122).
 *
 * Colliding existing gameplay prop IDs (`bathroom_sink`, `bookshelf`, `fireplace`) stay
 * spec-only (`inGameCatalog = false`) so existing interactive props keep unique catalog IDs
 * while swapping their visuals to these GLB models.
 */
data class InteriorCc0Record(
    val id: String,
    val modelId: String,
    val name: String,
    val pack: String,
    val packSubcategory: String,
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

object InteriorCc0PackCatalog {

    val records: List<InteriorCc0Record> = listOf(
        InteriorCc0Record("bathroom_bathtub", "bathroom_bathtub", "Modern Küvet", "ultimate_house_interior", "bathroom", "bathroom", "FURNITURE", 0.8038f, 0.6301f, 1.9499f, 248, false, 0.4019f, 0.9749f, "🛁", 0xFFD9C7B2L, 6, false, true, "Modern dikdörtgen banyo küveti — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("bathroom_mirror1", "bathroom_mirror1", "Banyo Ayna (1)", "ultimate_house_interior", "bathroom", "bathroom", "FURNITURE", 0.324f, 0.4648f, 0.051f, 76, false, 0.162f, 0.08f, "🛁", 0xFFD9C7B2L, 6, false, true, "Banyo Ayna (1) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("bathroom_mirror2", "bathroom_mirror2", "Banyo Ayna (2)", "ultimate_house_interior", "bathroom", "bathroom", "FURNITURE", 0.2686f, 0.3872f, 0.0189f, 92, false, 0.1343f, 0.08f, "🛁", 0xFFD9C7B2L, 6, false, true, "Banyo Ayna (2) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("bathroom_shower1", "bathroom_shower1", "Banyo Duş Kabini (1)", "ultimate_house_interior", "bathroom", "bathroom", "FURNITURE", 0.9479f, 1.7741f, 0.9464f, 652, false, 0.4739f, 0.4732f, "🛁", 0xFFD9C7B2L, 8, false, true, "Banyo Duş Kabini (1) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("bathroom_sink", "bathroom_sink", "Banyo Lavabo", "ultimate_house_interior", "bathroom", "bathroom", "FURNITURE", 0.6947f, 0.7234f, 0.4076f, 350, false, 0.3473f, 0.2038f, "🛁", 0xFFD9C7B2L, 7, false, false, "Banyo Lavabo — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("bathroom_toilet", "bathroom_toilet", "Banyo Klozet", "ultimate_house_interior", "bathroom", "bathroom", "FURNITURE", 0.5983f, 0.9503f, 0.8457f, 402, false, 0.2992f, 0.4229f, "🛁", 0xFFD9C7B2L, 7, false, true, "Banyo Klozet — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("bathroom_toilet2", "bathroom_toilet2", "Banyo Klozet (2)", "ultimate_house_interior", "bathroom", "bathroom", "FURNITURE", 0.5556f, 0.5039f, 0.7699f, 334, false, 0.2778f, 0.385f, "🛁", 0xFFD9C7B2L, 7, false, true, "Banyo Klozet (2) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("bathroom_toilet_paper", "bathroom_toilet_paper", "Banyo Klozet Tuvalet Kağıdı", "ultimate_house_interior", "bathroom", "bathroom", "FURNITURE", 0.15f, 0.1722f, 0.0874f, 276, false, 0.08f, 0.08f, "🛁", 0xFFD9C7B2L, 7, false, true, "Banyo Klozet Tuvalet Kağıdı — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("bathroom_toilet_paper_pile", "bathroom_toilet_paper_pile", "Banyo Klozet Tuvalet Kağıdı Yığını", "ultimate_house_interior", "bathroom", "bathroom", "FURNITURE", 0.1672f, 0.1874f, 0.1749f, 384, false, 0.0836f, 0.0874f, "🛁", 0xFFD9C7B2L, 7, false, true, "Banyo Klozet Tuvalet Kağıdı Yığını — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("bathroom_towel", "bathroom_towel", "Banyo Havlu", "ultimate_house_interior", "bathroom", "bathroom", "FURNITURE", 0.5923f, 0.3269f, 0.0806f, 192, false, 0.2962f, 0.08f, "🛁", 0xFFD9C7B2L, 6, false, true, "Banyo Havlu — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("bathroom_washing_machine", "bathroom_washing_machine", "Banyo Çamaşır Makinesi", "ultimate_house_interior", "bathroom", "bathroom", "FURNITURE", 0.646f, 0.7351f, 0.6619f, 304, false, 0.323f, 0.331f, "🛁", 0xFFD9C7B2L, 7, false, true, "Banyo Çamaşır Makinesi — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("bed_bunk", "bed_bunk", "Yatak Ranza", "ultimate_house_interior", "interior", "bedroom", "FURNITURE", 1.0844f, 1.5154f, 1.9987f, 960, false, 0.5422f, 0.9993f, "🛏", 0xFFD9C7B2L, 9, false, true, "Yatak Ranza — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("bed_double", "bed_double", "Yatak Çift Kişilik", "ultimate_furniture", "furniture", "bedroom", "FURNITURE", 1.4129f, 0.7788f, 2.1293f, 4712, false, 0.7065f, 1.0647f, "🛏", 0xFFD9C7B2L, 24, false, true, "Yatak Çift Kişilik — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("bed_single", "bed_single", "Yatak Tek Kişilik", "ultimate_house_interior", "interior", "bedroom", "FURNITURE", 0.9896f, 0.6773f, 1.97f, 536, false, 0.4948f, 0.985f, "🛏", 0xFFD9C7B2L, 8, false, true, "Yatak Tek Kişilik — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("bed_twin", "bed_twin", "Yatak İkili", "ultimate_furniture", "furniture", "bedroom", "FURNITURE", 1.0304f, 0.7788f, 2.1293f, 3684, false, 0.5152f, 1.0647f, "🛏", 0xFFD9C7B2L, 20, false, true, "Yatak İkili — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("bookcase", "bookcase", "Kitaplık", "ultimate_furniture", "furniture", "living", "FURNITURE", 0.921f, 1.6857f, 0.3322f, 2928, false, 0.4605f, 0.1661f, "📚", 0xFFD9C7B2L, 17, false, true, "Kitaplık — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("bookcase_books", "bookcase_books", "Kitaplık Kitaplı", "ultimate_furniture", "furniture", "living", "FURNITURE", 0.921f, 1.6857f, 0.3322f, 10948, false, 0.4605f, 0.1661f, "📚", 0xFFD9C7B2L, 49, false, true, "Kitaplık Kitaplı — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("bookshelf", "bookshelf", "Kitaplık", "ultimate_house_interior", "interior", "living", "FURNITURE", 1.1592f, 2.219f, 0.378f, 120, false, 0.5796f, 0.189f, "📚", 0xFFD9C7B2L, 6, false, false, "Kitaplık — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("carpet_1", "carpet_1", "Halı (1)", "ultimate_house_interior", "interior", "living", "FURNITURE", 1.0656f, 0.0183f, 1.5466f, 108, true, 0.0f, 0.0f, "🟫", 0xFFD9C7B2L, 6, false, true, "Halı (1) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("carpet_2", "carpet_2", "Halı (2)", "ultimate_house_interior", "interior", "living", "FURNITURE", 1.5466f, 0.0183f, 1.5907f, 98, true, 0.0f, 0.0f, "🟫", 0xFFD9C7B2L, 6, false, true, "Halı (2) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("carpet_round", "carpet_round", "Halı Yuvarlak", "ultimate_house_interior", "interior", "living", "FURNITURE", 1.2464f, 0.0079f, 1.2656f, 128, true, 0.0f, 0.0f, "🟫", 0xFFD9C7B2L, 6, false, true, "Halı Yuvarlak — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("chair_2", "chair_2", "Sandalye (2)", "ultimate_house_interior", "interior", "living", "FURNITURE", 0.3809f, 0.8447f, 0.4127f, 352, false, 0.1905f, 0.2064f, "🪑", 0xFFD9C7B2L, 7, false, true, "Sandalye (2) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("chair_3", "chair_3", "Sandalye (3)", "ultimate_house_interior", "interior", "living", "FURNITURE", 0.3809f, 0.847f, 0.4188f, 428, false, 0.1905f, 0.2094f, "🪑", 0xFFD9C7B2L, 7, false, true, "Sandalye (3) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("chair_4", "chair_4", "Sandalye (4)", "ultimate_house_interior", "interior", "living", "FURNITURE", 0.3809f, 0.8839f, 0.4127f, 264, false, 0.1905f, 0.2064f, "🪑", 0xFFD9C7B2L, 7, false, true, "Sandalye (4) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("column_round1", "column_round1", "Sütun Yuvarlak (1)", "ultimate_house_interior", "interior", "structure", "PROP", 0.7f, 0.8864f, 0.736f, 332, false, 0.35f, 0.368f, "🪑", 0xFFCBD2D9L, 7, false, true, "Sütun Yuvarlak (1) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("column_round2", "column_round2", "Sütun Yuvarlak (2)", "ultimate_house_interior", "interior", "structure", "PROP", 0.7f, 2.0003f, 0.736f, 556, false, 0.35f, 0.368f, "🪑", 0xFFCBD2D9L, 8, false, true, "Sütun Yuvarlak (2) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("column_round3", "column_round3", "Sütun Yuvarlak (3)", "ultimate_house_interior", "interior", "structure", "PROP", 0.7f, 2.7145f, 0.736f, 556, false, 0.35f, 0.368f, "🪑", 0xFFCBD2D9L, 8, false, true, "Sütun Yuvarlak (3) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("column_square_big", "column_square_big", "Sütun Kare Büyük", "ultimate_house_interior", "interior", "structure", "PROP", 0.4536f, 2.0793f, 0.4536f, 180, false, 0.2268f, 0.2268f, "🪑", 0xFFCBD2D9L, 6, false, true, "Sütun Kare Büyük — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("column_square_small", "column_square_small", "Sütun Kare Küçük", "ultimate_house_interior", "interior", "structure", "PROP", 0.4536f, 1.2235f, 0.4536f, 148, false, 0.2268f, 0.2268f, "🪑", 0xFFCBD2D9L, 6, false, true, "Sütun Kare Küçük — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("couch_l", "couch_l", "Kanepe L-Tipi", "ultimate_house_interior", "interior", "living", "FURNITURE", 2.8072f, 1.1307f, 2.1635f, 1428, false, 1.4036f, 1.0817f, "🛋", 0xFFD9C7B2L, 11, false, true, "Kanepe L-Tipi — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("couch_large1", "couch_large1", "Kanepe Büyük (1)", "ultimate_house_interior", "interior", "living", "FURNITURE", 2.7377f, 1.0532f, 0.9961f, 1460, false, 1.3688f, 0.498f, "🛋", 0xFFD9C7B2L, 11, false, true, "Kanepe Büyük (1) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("couch_large2", "couch_large2", "Kanepe Büyük (2)", "ultimate_house_interior", "interior", "living", "FURNITURE", 2.5955f, 1.054f, 0.9961f, 1332, false, 1.2977f, 0.498f, "🛋", 0xFFD9C7B2L, 11, false, true, "Kanepe Büyük (2) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("couch_large3", "couch_large3", "Kanepe Büyük (3)", "ultimate_house_interior", "interior", "living", "FURNITURE", 3.5426f, 0.5442f, 1.5108f, 1300, false, 1.7713f, 0.7554f, "🛋", 0xFFD9C7B2L, 11, false, true, "Kanepe Büyük (3) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("couch_medium1", "couch_medium1", "Kanepe Orta (1)", "ultimate_house_interior", "interior", "living", "FURNITURE", 2.3441f, 0.955f, 1.1017f, 1012, false, 1.1721f, 0.5508f, "🛋", 0xFFD9C7B2L, 10, false, true, "Kanepe Orta (1) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("couch_medium2", "couch_medium2", "Kanepe Orta (2)", "ultimate_house_interior", "interior", "living", "FURNITURE", 2.2593f, 0.9797f, 0.9997f, 924, false, 1.1297f, 0.4999f, "🛋", 0xFFD9C7B2L, 9, false, true, "Kanepe Orta (2) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("couch_small1", "couch_small1", "Kanepe Küçük (1)", "ultimate_house_interior", "interior", "living", "FURNITURE", 1.4427f, 0.955f, 1.1017f, 852, false, 0.7214f, 0.5508f, "🛋", 0xFFD9C7B2L, 9, false, true, "Kanepe Küçük (1) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("couch_small2", "couch_small2", "Kanepe Küçük (2)", "ultimate_house_interior", "interior", "living", "FURNITURE", 1.0568f, 0.6346f, 0.9961f, 468, false, 0.5284f, 0.498f, "🛋", 0xFFD9C7B2L, 7, false, true, "Kanepe Küçük (2) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("curtains_double", "curtains_double", "Perde Çift Kişilik", "ultimate_house_interior", "interior", "structure", "PROP", 1.7344f, 2.1722f, 0.2382f, 320, false, 0.8672f, 0.1191f, "🪟", 0xFFCBD2D9L, 7, false, true, "Perde Çift Kişilik — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("curtains_single", "curtains_single", "Perde Tek Kişilik", "ultimate_house_interior", "interior", "structure", "PROP", 0.816f, 2.1722f, 0.2382f, 208, false, 0.408f, 0.1191f, "🪟", 0xFFCBD2D9L, 6, false, true, "Perde Tek Kişilik — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("desk", "desk", "Çalışma Masası", "ultimate_furniture", "furniture", "living", "FURNITURE", 1.8223f, 0.9225f, 0.8466f, 2640, false, 0.9112f, 0.4233f, "🪵", 0xFFD9C7B2L, 16, false, true, "Çalışma Masası — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("door1", "door1", "Kapı (1)", "ultimate_furniture", "furniture", "structure", "FURNITURE", 0.7972f, 1.5407f, 0.16f, 2216, false, 0.3986f, 0.08f, "🚪", 0xFFD9C7B2L, 14, false, true, "Kapı (1) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("door2", "door2", "Kapı (2)", "ultimate_furniture", "furniture", "structure", "FURNITURE", 0.8743f, 1.5699f, 0.16f, 1028, false, 0.4371f, 0.08f, "🚪", 0xFFD9C7B2L, 10, false, true, "Kapı (2) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("door3", "door3", "Kapı (3)", "ultimate_furniture", "furniture", "structure", "FURNITURE", 0.8743f, 1.5699f, 0.1636f, 848, false, 0.4371f, 0.0818f, "🚪", 0xFFD9C7B2L, 9, false, true, "Kapı (3) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("door_1", "door_1", "Kapı (1)", "ultimate_house_interior", "interior", "structure", "PROP", 0.8679f, 2.0939f, 0.2101f, 456, false, 0.434f, 0.1051f, "🚪", 0xFFCBD2D9L, 7, false, true, "Kapı (1) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("door_2", "door_2", "Kapı (2)", "ultimate_house_interior", "interior", "structure", "PROP", 0.8699f, 2.0988f, 0.2106f, 456, false, 0.435f, 0.1053f, "🚪", 0xFFCBD2D9L, 7, false, true, "Kapı (2) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("door_3", "door_3", "Kapı (3)", "ultimate_house_interior", "interior", "structure", "PROP", 0.8679f, 2.0939f, 0.2079f, 856, false, 0.434f, 0.104f, "🚪", 0xFFCBD2D9L, 9, false, true, "Kapı (3) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("door_4", "door_4", "Kapı (4)", "ultimate_house_interior", "interior", "structure", "PROP", 0.8699f, 2.0988f, 0.2106f, 920, false, 0.435f, 0.1053f, "🚪", 0xFFCBD2D9L, 9, false, true, "Kapı (4) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("door_5", "door_5", "Kapı (5)", "ultimate_house_interior", "interior", "structure", "PROP", 0.8699f, 2.0988f, 0.2106f, 1224, false, 0.435f, 0.1053f, "🚪", 0xFFCBD2D9L, 10, false, true, "Kapı (5) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("door_6", "door_6", "Kapı (6)", "ultimate_house_interior", "interior", "structure", "PROP", 0.8699f, 2.0988f, 0.2106f, 832, false, 0.435f, 0.1053f, "🚪", 0xFFCBD2D9L, 9, false, true, "Kapı (6) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("door_7", "door_7", "Kapı (7)", "ultimate_house_interior", "interior", "structure", "PROP", 0.8699f, 2.0988f, 0.2106f, 172, false, 0.435f, 0.1053f, "🚪", 0xFFCBD2D9L, 6, false, true, "Kapı (7) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("door_8", "door_8", "Kapı (8)", "ultimate_house_interior", "interior", "structure", "PROP", 0.8699f, 2.0988f, 0.2212f, 2568, false, 0.435f, 0.1106f, "🚪", 0xFFCBD2D9L, 16, false, true, "Kapı (8) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("door_9", "door_9", "Kapı (9)", "ultimate_house_interior", "interior", "structure", "PROP", 0.8699f, 2.0988f, 0.2106f, 920, false, 0.435f, 0.1053f, "🚪", 0xFFCBD2D9L, 9, false, true, "Kapı (9) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("door_double", "door_double", "Kapı Çift Kişilik", "ultimate_house_interior", "interior", "structure", "PROP", 1.7413f, 2.0939f, 0.2149f, 1720, false, 0.8707f, 0.1075f, "🚪", 0xFFCBD2D9L, 12, false, true, "Kapı Çift Kişilik — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("drawer_1", "drawer_1", "Şifonyer (1)", "ultimate_house_interior", "interior", "bedroom", "FURNITURE", 1.397f, 0.6765f, 0.5593f, 404, false, 0.6985f, 0.2797f, "🪑", 0xFFD9C7B2L, 7, false, true, "Şifonyer (1) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("drawer_2", "drawer_2", "Şifonyer (2)", "ultimate_house_interior", "interior", "bedroom", "FURNITURE", 2.0176f, 0.6525f, 0.5593f, 436, false, 1.0088f, 0.2797f, "🪑", 0xFFD9C7B2L, 7, false, true, "Şifonyer (2) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("drawer_3", "drawer_3", "Şifonyer (3)", "ultimate_house_interior", "interior", "bedroom", "FURNITURE", 2.0765f, 0.7886f, 0.6682f, 604, false, 1.0382f, 0.3341f, "🪑", 0xFFD9C7B2L, 8, false, true, "Şifonyer (3) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("drawer_5", "drawer_5", "Şifonyer (5)", "ultimate_house_interior", "interior", "bedroom", "FURNITURE", 1.397f, 0.6661f, 0.5764f, 352, false, 0.6985f, 0.2882f, "🪑", 0xFFD9C7B2L, 7, false, true, "Şifonyer (5) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("fireplace", "fireplace", "Şömine", "ultimate_house_interior", "interior", "living", "FURNITURE", 1.6249f, 1.2806f, 0.5789f, 360, false, 0.8125f, 0.2894f, "🔥", 0xFFD9C7B2L, 7, true, false, "Şömine — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("houseplant_1", "houseplant_1", "Ev Bitkisi (1)", "ultimate_house_interior", "interior", "living", "FOLIAGE", 0.3845f, 0.3587f, 0.3471f, 245, false, 0.1923f, 0.1736f, "🪴", 0xFF8FB573L, 6, false, true, "Ev Bitkisi (1) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("houseplant_2", "houseplant_2", "Ev Bitkisi (2)", "ultimate_house_interior", "interior", "living", "FOLIAGE", 0.1253f, 0.1924f, 0.1253f, 324, false, 0.08f, 0.08f, "🪴", 0xFF8FB573L, 7, false, true, "Ev Bitkisi (2) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("houseplant_3", "houseplant_3", "Ev Bitkisi (3)", "ultimate_house_interior", "interior", "living", "FOLIAGE", 0.1713f, 0.4225f, 0.1691f, 412, false, 0.0857f, 0.0846f, "🪴", 0xFF8FB573L, 7, false, true, "Ev Bitkisi (3) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("houseplant_4", "houseplant_4", "Ev Bitkisi (4)", "ultimate_house_interior", "interior", "living", "FOLIAGE", 0.1691f, 0.4642f, 0.1691f, 316, false, 0.0846f, 0.0846f, "🪴", 0xFF8FB573L, 7, false, true, "Ev Bitkisi (4) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("houseplant_5", "houseplant_5", "Ev Bitkisi (5)", "ultimate_house_interior", "interior", "living", "FOLIAGE", 0.2559f, 0.2118f, 0.2642f, 492, false, 0.128f, 0.1321f, "🪴", 0xFF8FB573L, 7, false, true, "Ev Bitkisi (5) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("houseplant_6", "houseplant_6", "Ev Bitkisi (6)", "ultimate_house_interior", "interior", "living", "FOLIAGE", 0.5199f, 0.4793f, 0.5251f, 652, false, 0.26f, 0.2626f, "🪴", 0xFF8FB573L, 8, false, true, "Ev Bitkisi (6) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("houseplant_7", "houseplant_7", "Ev Bitkisi (7)", "ultimate_house_interior", "interior", "living", "FOLIAGE", 0.5831f, 0.4409f, 0.61f, 449, false, 0.2915f, 0.305f, "🪴", 0xFF8FB573L, 7, false, true, "Ev Bitkisi (7) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("houseplant_8", "houseplant_8", "Ev Bitkisi (8)", "ultimate_house_interior", "interior", "living", "FOLIAGE", 0.2586f, 0.7783f, 0.2586f, 310, false, 0.1293f, 0.1293f, "🪴", 0xFF8FB573L, 7, false, true, "Ev Bitkisi (8) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("kitchen_1_drawers", "kitchen_1_drawers", "Mutfak 1 Çekmeceli", "ultimate_house_interior", "interior", "kitchen", "FURNITURE", 0.5054f, 0.8068f, 0.5602f, 84, false, 0.2527f, 0.2801f, "🍳", 0xFFD9C7B2L, 6, false, true, "Mutfak 1 Çekmeceli — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("kitchen_2_drawers", "kitchen_2_drawers", "Mutfak 2 Çekmeceli", "ultimate_house_interior", "interior", "kitchen", "FURNITURE", 0.5054f, 0.8123f, 0.5602f, 148, false, 0.2527f, 0.2801f, "🍳", 0xFFD9C7B2L, 6, false, true, "Mutfak 2 Çekmeceli — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("kitchen_3_drawers", "kitchen_3_drawers", "Mutfak 3 Çekmeceli", "ultimate_house_interior", "interior", "kitchen", "FURNITURE", 0.5054f, 0.8123f, 0.5602f, 212, false, 0.2527f, 0.2801f, "🍳", 0xFFD9C7B2L, 6, false, true, "Mutfak 3 Çekmeceli — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("kitchen_cabinet1", "kitchen_cabinet1", "Mutfak Dolabı (1)", "ultimate_house_interior", "interior", "kitchen", "FURNITURE", 0.5054f, 0.7836f, 0.5357f, 68, false, 0.2527f, 0.2678f, "🍳", 0xFFD9C7B2L, 6, false, true, "Mutfak Dolabı (1) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("kitchen_cabinet2", "kitchen_cabinet2", "Mutfak Dolabı (2)", "ultimate_house_interior", "interior", "kitchen", "FURNITURE", 0.5054f, 0.7836f, 0.5357f, 68, false, 0.2527f, 0.2678f, "🍳", 0xFFD9C7B2L, 6, false, true, "Mutfak Dolabı (2) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("kitchen_cabinet_small", "kitchen_cabinet_small", "Mutfak Dolabı Küçük", "ultimate_house_interior", "interior", "kitchen", "FURNITURE", 0.4306f, 0.4737f, 0.5357f, 68, false, 0.2153f, 0.2678f, "🍳", 0xFFD9C7B2L, 6, false, true, "Mutfak Dolabı Küçük — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("kitchen_fridge", "kitchen_fridge", "Modern Buzdolabı", "ultimate_house_interior", "interior", "kitchen", "FURNITURE", 0.6488f, 1.6542f, 0.6509f, 404, false, 0.3244f, 0.3255f, "🧊", 0xFFD9C7B2L, 7, false, true, "Modern çift kapaklı mutfak buzdolabı — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("kitchen_oven", "kitchen_oven", "Mutfak Fırın", "ultimate_house_interior", "interior", "kitchen", "FURNITURE", 0.5054f, 0.8086f, 0.5602f, 524, false, 0.2527f, 0.2801f, "🍳", 0xFFD9C7B2L, 8, false, true, "Mutfak Fırın — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("kitchen_oven_large", "kitchen_oven_large", "Mutfak Fırın Büyük", "ultimate_house_interior", "interior", "kitchen", "FURNITURE", 0.5856f, 0.7963f, 0.5352f, 528, false, 0.2928f, 0.2676f, "🍳", 0xFFD9C7B2L, 8, false, true, "Mutfak Fırın Büyük — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("kitchen_sink", "kitchen_sink", "Mutfak Lavabo", "ultimate_house_interior", "interior", "kitchen", "FURNITURE", 0.5054f, 0.9622f, 0.5602f, 444, false, 0.2527f, 0.2801f, "🍳", 0xFFD9C7B2L, 7, false, true, "Mutfak Lavabo — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("light_ceiling1", "light_ceiling1", "Lamba Tavan (1)", "ultimate_house_interior", "interior", "living", "FURNITURE", 0.2203f, 0.411f, 0.218f, 269, false, 0.1101f, 0.109f, "💡", 0xFFD9C7B2L, 7, true, true, "Lamba Tavan (1) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("light_ceiling2", "light_ceiling2", "Lamba Tavan (2)", "ultimate_house_interior", "interior", "living", "FURNITURE", 0.1804f, 0.5061f, 0.1786f, 196, false, 0.0902f, 0.0893f, "💡", 0xFFD9C7B2L, 6, true, true, "Lamba Tavan (2) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("light_ceiling3", "light_ceiling3", "Lamba Tavan (3)", "ultimate_house_interior", "interior", "living", "FURNITURE", 0.2685f, 0.3389f, 0.2685f, 820, false, 0.1343f, 0.1343f, "💡", 0xFFD9C7B2L, 9, true, true, "Lamba Tavan (3) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("light_ceiling4", "light_ceiling4", "Lamba Tavan (4)", "ultimate_house_interior", "interior", "living", "FURNITURE", 0.3879f, 0.6483f, 0.3879f, 820, false, 0.194f, 0.194f, "💡", 0xFFD9C7B2L, 9, true, true, "Lamba Tavan (4) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("light_ceiling5", "light_ceiling5", "Lamba Tavan (5)", "ultimate_house_interior", "interior", "living", "FURNITURE", 0.2655f, 0.0681f, 0.2792f, 116, false, 0.1328f, 0.1396f, "💡", 0xFFD9C7B2L, 6, true, true, "Lamba Tavan (5) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("light_ceiling6", "light_ceiling6", "Lamba Tavan (6)", "ultimate_house_interior", "interior", "living", "FURNITURE", 0.2655f, 0.0644f, 0.2792f, 112, false, 0.1328f, 0.1396f, "💡", 0xFFD9C7B2L, 6, true, true, "Lamba Tavan (6) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("light_ceiling_single", "light_ceiling_single", "Lamba Tavan Tek Kişilik", "ultimate_house_interior", "interior", "living", "FURNITURE", 0.1321f, 0.2392f, 0.1389f, 232, false, 0.08f, 0.08f, "💡", 0xFFD9C7B2L, 6, true, true, "Lamba Tavan Tek Kişilik — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("light_chandelier", "light_chandelier", "Lamba Avize", "ultimate_house_interior", "interior", "living", "FURNITURE", 0.4066f, 0.2594f, 0.4066f, 972, false, 0.2033f, 0.2033f, "💡", 0xFFD9C7B2L, 9, true, true, "Lamba Avize — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("light_cube", "light_cube", "Lamba Küp", "ultimate_house_interior", "interior", "living", "FURNITURE", 0.2819f, 0.5176f, 0.2819f, 368, false, 0.1409f, 0.1409f, "💡", 0xFFD9C7B2L, 7, true, true, "Lamba Küp — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("light_cube2", "light_cube2", "Lamba Küp (2)", "ultimate_house_interior", "interior", "living", "FURNITURE", 0.2771f, 0.4611f, 0.3204f, 444, false, 0.1386f, 0.1602f, "💡", 0xFFD9C7B2L, 7, true, true, "Lamba Küp (2) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("light_desk", "light_desk", "Lamba Çalışma Masası", "ultimate_house_interior", "interior", "living", "FURNITURE", 0.1258f, 0.2866f, 0.2266f, 356, false, 0.08f, 0.1133f, "💡", 0xFFD9C7B2L, 7, true, true, "Lamba Çalışma Masası — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("light_floor1", "light_floor1", "Lamba Zemin (1)", "ultimate_house_interior", "interior", "living", "FURNITURE", 0.1404f, 0.8016f, 0.1477f, 226, false, 0.08f, 0.08f, "💡", 0xFFD9C7B2L, 6, true, true, "Lamba Zemin (1) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("light_floor2", "light_floor2", "Lamba Zemin (2)", "ultimate_house_interior", "interior", "living", "FURNITURE", 0.1566f, 0.3783f, 0.1647f, 276, false, 0.08f, 0.0824f, "💡", 0xFFD9C7B2L, 7, true, true, "Lamba Zemin (2) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("light_floor3", "light_floor3", "Lamba Zemin (3)", "ultimate_house_interior", "interior", "living", "FURNITURE", 0.2001f, 0.4471f, 0.2104f, 244, false, 0.1001f, 0.1052f, "💡", 0xFFD9C7B2L, 6, true, true, "Lamba Zemin (3) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("light_floor4", "light_floor4", "Lamba Zemin (4)", "ultimate_house_interior", "interior", "living", "FURNITURE", 0.1754f, 0.3816f, 0.1754f, 244, false, 0.0877f, 0.0877f, "💡", 0xFFD9C7B2L, 6, true, true, "Lamba Zemin (4) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("light_icosahedron", "light_icosahedron", "Lamba Geometrik", "ultimate_house_interior", "interior", "living", "FURNITURE", 0.2511f, 0.4399f, 0.2396f, 1220, false, 0.1255f, 0.1198f, "💡", 0xFFD9C7B2L, 10, true, true, "Lamba Geometrik — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("light_icosahedron2", "light_icosahedron2", "Lamba Geometrik (2)", "ultimate_house_interior", "interior", "living", "FURNITURE", 0.8131f, 0.4399f, 0.2511f, 3596, false, 0.4066f, 0.1255f, "💡", 0xFFD9C7B2L, 20, true, true, "Lamba Geometrik (2) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("light_small", "light_small", "Lamba Küçük", "ultimate_house_interior", "interior", "living", "FURNITURE", 0.0776f, 0.0532f, 0.0816f, 116, false, 0.08f, 0.08f, "💡", 0xFFD9C7B2L, 6, true, true, "Lamba Küçük — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("light_stand1", "light_stand1", "Lamba Ayaklı (1)", "ultimate_house_interior", "interior", "living", "FURNITURE", 0.3867f, 1.4969f, 0.4066f, 244, false, 0.1933f, 0.2033f, "💡", 0xFFD9C7B2L, 6, true, true, "Lamba Ayaklı (1) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("light_stand2", "light_stand2", "Lamba Ayaklı (2)", "ultimate_house_interior", "interior", "living", "FURNITURE", 0.3388f, 1.4725f, 0.3388f, 244, false, 0.1694f, 0.1694f, "💡", 0xFFD9C7B2L, 6, true, true, "Lamba Ayaklı (2) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("night_stand", "night_stand", "Komodin Ayaklı", "ultimate_furniture", "furniture", "bedroom", "FURNITURE", 0.5877f, 0.5117f, 0.5067f, 2016, false, 0.2939f, 0.2534f, "🪑", 0xFFD9C7B2L, 14, false, true, "Komodin Ayaklı — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("night_stand_1", "night_stand_1", "Komodin Ayaklı (1)", "ultimate_house_interior", "interior", "bedroom", "FURNITURE", 0.4761f, 0.4125f, 0.4761f, 172, false, 0.2381f, 0.2381f, "🪑", 0xFFD9C7B2L, 6, false, true, "Komodin Ayaklı (1) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("night_stand_2", "night_stand_2", "Komodin Ayaklı (2)", "ultimate_house_interior", "interior", "bedroom", "FURNITURE", 0.4761f, 0.4726f, 0.4761f, 184, false, 0.2381f, 0.2381f, "🪑", 0xFFD9C7B2L, 6, false, true, "Komodin Ayaklı (2) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("night_stand_3", "night_stand_3", "Komodin Ayaklı (3)", "ultimate_house_interior", "interior", "bedroom", "FURNITURE", 0.4761f, 0.4135f, 0.4761f, 272, false, 0.2381f, 0.2381f, "🪑", 0xFFD9C7B2L, 7, false, true, "Komodin Ayaklı (3) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("office_chair", "office_chair", "Ofis Sandalye", "ultimate_furniture", "furniture", "living", "FURNITURE", 0.7217f, 1.1276f, 0.8072f, 2116, false, 0.3609f, 0.4036f, "🪑", 0xFFD9C7B2L, 14, false, true, "Ofis Sandalye — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("plate_1", "plate_1", "Tabak (1)", "ultimate_house_interior", "interior", "kitchen", "FURNITURE", 0.1868f, 0.0162f, 0.1964f, 136, true, 0.0f, 0.0f, "🪑", 0xFFD9C7B2L, 6, false, true, "Tabak (1) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("plate_2", "plate_2", "Tabak (2)", "ultimate_house_interior", "interior", "kitchen", "FURNITURE", 0.176f, 0.0125f, 0.176f, 204, true, 0.0f, 0.0f, "🪑", 0xFFD9C7B2L, 6, false, true, "Tabak (2) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("plate_3", "plate_3", "Tabak (3)", "ultimate_house_interior", "interior", "kitchen", "FURNITURE", 0.1868f, 0.0173f, 0.1964f, 136, true, 0.0f, 0.0f, "🪑", 0xFFD9C7B2L, 6, false, true, "Tabak (3) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("shelf_1", "shelf_1", "Raf (1)", "ultimate_house_interior", "interior", "living", "FURNITURE", 0.3537f, 1.5833f, 0.3261f, 96, false, 0.1769f, 0.1631f, "📚", 0xFFD9C7B2L, 6, false, true, "Raf (1) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("shelf_2", "shelf_2", "Raf (2)", "ultimate_house_interior", "interior", "living", "FURNITURE", 0.5596f, 2.219f, 0.378f, 120, false, 0.2798f, 0.189f, "📚", 0xFFD9C7B2L, 6, false, true, "Raf (2) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("shelf_large", "shelf_large", "Raf Büyük", "ultimate_house_interior", "interior", "living", "FURNITURE", 1.6904f, 2.219f, 0.378f, 220, false, 0.8452f, 0.189f, "📚", 0xFFD9C7B2L, 6, false, true, "Raf Büyük — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("shelf_small1", "shelf_small1", "Raf Küçük (1)", "ultimate_house_interior", "interior", "living", "FURNITURE", 0.9722f, 0.2887f, 0.2752f, 132, false, 0.4861f, 0.1376f, "📚", 0xFFD9C7B2L, 6, false, true, "Raf Küçük (1) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("shelf_small2", "shelf_small2", "Raf Küçük (2)", "ultimate_house_interior", "interior", "living", "FURNITURE", 0.5198f, 0.1949f, 0.2752f, 92, false, 0.2599f, 0.1376f, "📚", 0xFFD9C7B2L, 6, false, true, "Raf Küçük (2) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("shelf_small3", "shelf_small3", "Raf Küçük (3)", "ultimate_house_interior", "interior", "living", "FURNITURE", 0.5198f, 0.1949f, 0.2752f, 48, false, 0.2599f, 0.1376f, "📚", 0xFFD9C7B2L, 6, false, true, "Raf Küçük (3) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("short_closet", "short_closet", "Alçak Dolap", "ultimate_furniture", "furniture", "bedroom", "FURNITURE", 0.7763f, 1.1333f, 0.4534f, 4040, false, 0.3881f, 0.2267f, "🪑", 0xFFD9C7B2L, 22, false, true, "Alçak Dolap — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("sofa2", "sofa2", "Koltuk (2)", "ultimate_furniture", "furniture", "living", "FURNITURE", 2.0013f, 0.7262f, 0.7704f, 3688, false, 1.0007f, 0.3852f, "🛋", 0xFFD9C7B2L, 20, false, true, "Koltuk (2) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("sofa3", "sofa3", "Koltuk (3)", "ultimate_furniture", "furniture", "living", "FURNITURE", 2.0013f, 0.7262f, 1.4006f, 3886, false, 1.0007f, 0.7003f, "🛋", 0xFFD9C7B2L, 21, false, true, "Koltuk (3) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("sofa_individual", "sofa_individual", "Koltuk Tekli", "ultimate_furniture", "furniture", "living", "FURNITURE", 0.819f, 0.6801f, 0.7192f, 2596, false, 0.4095f, 0.3596f, "🛋", 0xFFD9C7B2L, 16, false, true, "Koltuk Tekli — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("table2", "table2", "Masa (2)", "ultimate_furniture", "furniture", "living", "FURNITURE", 1.4183f, 0.8244f, 2.7802f, 1500, false, 0.7091f, 1.3901f, "🪵", 0xFFD9C7B2L, 12, false, true, "Masa (2) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("table_round_large", "table_round_large", "Masa Yuvarlak Büyük", "ultimate_house_interior", "interior", "living", "FURNITURE", 1.8567f, 0.5606f, 0.9705f, 592, false, 0.9284f, 0.4853f, "🪵", 0xFFD9C7B2L, 8, false, true, "Masa Yuvarlak Büyük — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("table_round_small", "table_round_small", "Masa Yuvarlak Küçük", "ultimate_house_interior", "interior", "living", "FURNITURE", 0.9705f, 0.5737f, 0.9705f, 592, false, 0.4853f, 0.4853f, "🪵", 0xFFD9C7B2L, 8, false, true, "Masa Yuvarlak Küçük — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("table_round_small2", "table_round_small2", "Masa Yuvarlak Küçük (2)", "ultimate_house_interior", "interior", "living", "FURNITURE", 0.9705f, 0.6039f, 0.9705f, 744, false, 0.4853f, 0.4853f, "🪵", 0xFFD9C7B2L, 8, false, true, "Masa Yuvarlak Küçük (2) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("trashcan_cylindric", "trashcan_cylindric", "Çöp Kutusu Silindir", "ultimate_house_interior", "interior", "kitchen", "FURNITURE", 0.3774f, 0.537f, 0.3774f, 380, false, 0.1887f, 0.1887f, "🪑", 0xFFD9C7B2L, 7, false, true, "Çöp Kutusu Silindir — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("trashcan_green", "trashcan_green", "Çöp Kutusu Yeşil", "ultimate_house_interior", "interior", "kitchen", "FURNITURE", 0.6086f, 1.1056f, 0.7957f, 739, false, 0.3043f, 0.3978f, "🪑", 0xFFD9C7B2L, 8, false, true, "Çöp Kutusu Yeşil — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("trashcan_large", "trashcan_large", "Çöp Kutusu Büyük", "ultimate_house_interior", "interior", "kitchen", "FURNITURE", 0.6116f, 0.9231f, 0.6116f, 646, false, 0.3058f, 0.3058f, "🪑", 0xFFD9C7B2L, 8, false, true, "Çöp Kutusu Büyük — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("trashcan_small1", "trashcan_small1", "Çöp Kutusu Küçük (1)", "ultimate_house_interior", "interior", "kitchen", "FURNITURE", 0.2515f, 0.3562f, 0.1531f, 260, false, 0.1258f, 0.08f, "🪑", 0xFFD9C7B2L, 7, false, true, "Çöp Kutusu Küçük (1) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("trashcan_small2", "trashcan_small2", "Çöp Kutusu Küçük (2)", "ultimate_house_interior", "interior", "kitchen", "FURNITURE", 0.2324f, 0.2801f, 0.2142f, 432, false, 0.1162f, 0.1071f, "🪑", 0xFFD9C7B2L, 7, false, true, "Çöp Kutusu Küçük (2) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("ufn_chair", "ufn_chair", "Mobilya Sandalye", "ultimate_furniture", "furniture", "living", "FURNITURE", 0.5072f, 1.0663f, 0.6321f, 736, false, 0.2536f, 0.316f, "🪑", 0xFFD9C7B2L, 8, false, true, "Mobilya Sandalye — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("ufn_closet", "ufn_closet", "Mobilya Dolap", "ultimate_furniture", "furniture", "bedroom", "FURNITURE", 0.7763f, 1.4888f, 0.435f, 2988, false, 0.3881f, 0.2175f, "🪑", 0xFFD9C7B2L, 17, false, true, "Mobilya Dolap — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("ufn_sofa", "ufn_sofa", "Mobilya Koltuk", "ultimate_furniture", "furniture", "living", "FURNITURE", 2.1205f, 0.7539f, 0.8918f, 2392, false, 1.0602f, 0.4459f, "🛋", 0xFFD9C7B2L, 15, false, true, "Mobilya Koltuk — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("ufn_stool", "ufn_stool", "Mobilya Tabure", "ultimate_furniture", "furniture", "living", "FURNITURE", 0.5072f, 0.5768f, 0.5334f, 524, false, 0.2536f, 0.2667f, "🪑", 0xFFD9C7B2L, 8, false, true, "Mobilya Tabure — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("ufn_table", "ufn_table", "Mobilya Masa", "ultimate_furniture", "furniture", "living", "FURNITURE", 1.4183f, 0.8244f, 2.7802f, 1108, false, 0.7091f, 1.3901f, "🪵", 0xFFD9C7B2L, 10, false, true, "Mobilya Masa — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("uhi_bed_king", "uhi_bed_king", "Ev Yatak Büyük", "ultimate_house_interior", "interior", "bedroom", "FURNITURE", 1.5321f, 0.6073f, 1.9764f, 676, false, 0.7661f, 0.9882f, "🛏", 0xFFD9C7B2L, 8, false, true, "Ev Yatak Büyük — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("uhi_chair_1", "uhi_chair_1", "Ev Sandalye (1)", "ultimate_house_interior", "interior", "living", "FURNITURE", 0.3809f, 0.8839f, 0.4127f, 216, false, 0.1905f, 0.2064f, "🪑", 0xFFD9C7B2L, 6, false, true, "Ev Sandalye (1) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("uhi_fork", "uhi_fork", "Ev Çatal", "ultimate_house_interior", "interior", "kitchen", "FURNITURE", 0.0224f, 0.0051f, 0.2016f, 188, true, 0.0f, 0.0f, "🪑", 0xFFD9C7B2L, 6, false, true, "Ev Çatal — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("uhi_knife", "uhi_knife", "Ev Bıçak", "ultimate_house_interior", "interior", "kitchen", "FURNITURE", 0.0174f, 0.0036f, 0.2096f, 112, true, 0.0f, 0.0f, "🪑", 0xFFD9C7B2L, 6, false, true, "Ev Bıçak — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("uhi_spoon", "uhi_spoon", "Ev Kaşık", "ultimate_house_interior", "interior", "kitchen", "FURNITURE", 0.0422f, 0.009f, 0.2027f, 128, true, 0.0f, 0.0f, "🪑", 0xFFD9C7B2L, 6, false, true, "Ev Kaşık — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("uhi_stool", "uhi_stool", "Ev Tabure", "ultimate_house_interior", "interior", "living", "FURNITURE", 0.3377f, 0.6862f, 0.355f, 500, false, 0.1689f, 0.1775f, "🪑", 0xFFD9C7B2L, 8, false, true, "Ev Tabure — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("window_large1", "window_large1", "Pencere Büyük (1)", "ultimate_house_interior", "interior", "structure", "PROP", 0.9162f, 0.8492f, 0.0706f, 252, false, 0.4581f, 0.08f, "🪟", 0xFFCBD2D9L, 7, false, true, "Pencere Büyük (1) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("window_large2", "window_large2", "Pencere Büyük (2)", "ultimate_house_interior", "interior", "structure", "PROP", 0.9162f, 0.8492f, 0.0706f, 372, false, 0.4581f, 0.08f, "🪟", 0xFFCBD2D9L, 7, false, true, "Pencere Büyük (2) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("window_round1", "window_round1", "Pencere Yuvarlak (1)", "ultimate_house_interior", "interior", "structure", "PROP", 0.4532f, 0.7749f, 0.0563f, 122, false, 0.2266f, 0.08f, "🪟", 0xFFCBD2D9L, 6, false, true, "Pencere Yuvarlak (1) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("window_round2", "window_round2", "Pencere Yuvarlak (2)", "ultimate_house_interior", "interior", "structure", "PROP", 0.4532f, 0.7749f, 0.0563f, 134, false, 0.2266f, 0.08f, "🪟", 0xFFCBD2D9L, 6, false, true, "Pencere Yuvarlak (2) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("window_round3", "window_round3", "Pencere Yuvarlak (3)", "ultimate_house_interior", "interior", "structure", "PROP", 0.4532f, 0.7749f, 0.0563f, 158, false, 0.2266f, 0.08f, "🪟", 0xFFCBD2D9L, 6, false, true, "Pencere Yuvarlak (3) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("window_small1", "window_small1", "Pencere Küçük (1)", "ultimate_house_interior", "interior", "structure", "PROP", 0.4641f, 0.619f, 0.0706f, 112, false, 0.2321f, 0.08f, "🪟", 0xFFCBD2D9L, 6, false, true, "Pencere Küçük (1) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("window_small2", "window_small2", "Pencere Küçük (2)", "ultimate_house_interior", "interior", "structure", "PROP", 0.4641f, 0.619f, 0.0706f, 132, false, 0.2321f, 0.08f, "🪟", 0xFFCBD2D9L, 6, false, true, "Pencere Küçük (2) — CC0 iç mekân 3D modeli"),
        InteriorCc0Record("window_small3", "window_small3", "Pencere Küçük (3)", "ultimate_house_interior", "interior", "structure", "PROP", 0.4641f, 0.619f, 0.0706f, 92, false, 0.2321f, 0.08f, "🪟", 0xFFCBD2D9L, 6, false, true, "Pencere Küçük (3) — CC0 iç mekân 3D modeli"),
    )

    val byId: Map<String, InteriorCc0Record> = records.associateBy { it.id }
    val gameRecords: List<InteriorCc0Record> = records.filter { it.inGameCatalog }
    val gamePropIdList: List<String> = gameRecords.map { it.id }
    val gamePropIds: Set<String> = gamePropIdList.toSet()

    fun gameRecordFor(id: String): InteriorCc0Record? = byId[id]?.takeIf { it.inGameCatalog }
    fun isInteriorCc0Prop(id: String): Boolean = gamePropIds.contains(id)
    fun zoneForProp(id: String): String? = if (isInteriorCc0Prop(id)) "house" else null
    fun isWalkableProp(id: String): Boolean = gameRecordFor(id)?.walkable == true
    fun halfExtentsFor(id: String): Pair<Float, Float>? {
        val rec = gameRecordFor(id) ?: return null
        return if (rec.walkable) null else rec.collisionHalfX to rec.collisionHalfZ
    }
    fun topHeightFor(id: String): Float? = gameRecordFor(id)?.heightMeters
    fun idsIn(gameSubCategory: String): List<String> =
        gameRecords.filter { it.gameSubCategory == gameSubCategory }.map { it.id }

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
            materialRegions = when (rec.modelCategory) {
                "FOLIAGE" -> listOf(MaterialRegion.SURFACE)
                "FURNITURE" -> listOf(MaterialRegion.WOOD, MaterialRegion.FABRIC, MaterialRegion.METAL)
                else -> listOf(MaterialRegion.WOOD, MaterialRegion.METAL, MaterialRegion.CERAMIC)
            },
            minScale = 0.65f,
            maxScale = 1.65f
        )
    }

    /**
     * Door/window GLB models are rendered as build-mode wall-opening styles ([OpeningStyleCatalog]),
     * not as static placeable yard/house decor. Records stay in [gameRecords] so zone, collision,
     * capability and legacy resolution paths remain intact.
     */
    fun decorCatalogRecords(): List<InteriorCc0Record> =
        gameRecords.filter { it.id !in OpeningStyleCatalog.allIds }

    fun gardenAccessories(): List<GardenAccessory> = decorCatalogRecords().map { rec ->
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

    fun placeablePropDefs(): List<IsometricPropDef> = decorCatalogRecords().map { rec ->
        IsometricPropDef(
            id = rec.id,
            name = rec.name,
            sheet = "custom",
            col = -1,
            row = -1,
            category = "house",
            cost = rec.cost,
            unlockLevel = 1,
            emitsLightAtNight = rec.emitsLightAtNight,
            baseSizeDp = (46f + (rec.widthMeters + rec.heightMeters + rec.depthMeters) * 14f).coerceIn(44f, 96f),
            description = rec.description
        )
    }
}
