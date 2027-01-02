package com.example

import com.example.data.model.InteriorCc0PackCatalog
import com.example.data.model.OpenPropCatalog
import com.example.data.model.PendingPackCatalog
import com.example.data.model.SeatingFurnitureCatalog
import com.example.ui.farm3d.InteriorCc0ModelSpecs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Yeni Paket Faz 4 — kapsam envanteri kilidi (plan §9 Faz 4: "142+280 modelin
 * her biri en az bir dinamiğe veya bilinçli 'dekor' sınıfına bağlı").
 *
 * Bir GLB kaydı şu dinamik bağlamalarından en az birini taşımalı; taşımayan
 * kalıntı bilinçli statik dekor sınıfıdır ve bu dosyada açıkça listelenir —
 * kataloglara yeni model ekleyen değişiklik testi kırar ve yeni kaydın
 * dinamiğe bağlanmasını veya envanterde bilinçli sınıflandırılmasını zorunlu kılar.
 *
 * Düz JUnit (Android/GL bağımlılığı yok — OpenPropCatalogLogicTest deseni);
 * [InteriorCc0ModelSpecs] yalnız saf veri haritaları (visualReplacementMap,
 * heldToolModelMap) için kullanılır — const material kimlikleri derleme
 * anında inlined olduğu için GL sınıfı yüklenmez.
 */
class Phase4CoverageInventoryTest {

    private val heldToolModelIds: Set<String> =
        InteriorCc0ModelSpecs.heldToolModelMap.values.mapTo(HashSet()) { it.modelId }

    private val visualReplacementTargets: Set<String> =
        InteriorCc0ModelSpecs.visualReplacementMap.values.toSet()

    /** Bir kaydın dinamik bağlamaları (boş liste = statik dekor adayı). */
    private fun bindingsFor(id: String, emitsLight: Boolean, walkable: Boolean): List<String> = buildList {
        if (OpenPropCatalog.specFor(id) != null) add("openProp")
        if (emitsLight) add("nightLight")
        if (walkable) add("walkableSurface")
        if (SeatingFurnitureCatalog.familyFor(id) != null) add("seatingFamily")
        if (id in visualReplacementTargets) add("visualReplacement")
        if (id in heldToolModelIds) add("heldTool")
    }

    private fun residualIds(
        records: List<Pair<String, Pair<Boolean, Boolean>>>
    ): List<String> = records
        .filter { bindingsFor(it.first, it.second.first, it.second.second).isEmpty() }
        .map { it.first }

    private val cc0Residual: List<String> = residualIds(
        InteriorCc0PackCatalog.gameRecords.map { it.id to (it.emitsLightAtNight to it.walkable) }
    )

    private val pendingResidual: List<String> = residualIds(
        PendingPackCatalog.gameRecords.map { it.id to (it.emitsLightAtNight to it.walkable) }
    )

    @Test
    fun everyGameModelHasDynamicBindingOrConsciousDecorClass() {
        // Envanter kilidi: dinamik bağı olmayan kalıntı, aşağıdaki bilinçli statik
        // dekor listelerine birebir eşit olmalı — kataloglara yeni model ekleyen
        // değişiklik testi kırar ve kaydın dinamiğe bağlanmasını veya bu listelere
        // bilinçli eklenmesini zorunlu kılar.
        assertEquals(
            "CC0 statik dekor envanteri değişti — yeni kaydı dinamiğe bağlayın veya " +
                "STATIC_DECOR_CC0 listesine bilinçli ekleyin",
            STATIC_DECOR_CC0,
            cc0Residual.toSet()
        )
        assertEquals(
            "Pending statik dekor envanteri değişti — yeni kaydı dinamiğe bağlayın veya " +
                "STATIC_DECOR_PENDING listesine bilinçli ekleyin",
            STATIC_DECOR_PENDING,
            pendingResidual.toSet()
        )
        // Envanter büyüklüğü kilitleri (toplam dinamik+dekor = 139 CC0 + 279 pending).
        assertEquals(59, STATIC_DECOR_CC0.size)
        assertEquals(209, STATIC_DECOR_PENDING.size)
    }

    @Test
    fun phase4InteractionsBindSurvivalContainersLightsAndSeating() {
        // Faz 4 yeni etkileşimleri: survival konteynerleri LID toggle akışında.
        assertNotNull(OpenPropCatalog.specFor("chest"))
        assertNotNull(OpenPropCatalog.specFor("box"))
        assertNotNull(OpenPropCatalog.specFor("sk_barrel"))
        // Gece ışığı dinamikleri (kamplar/meşaleler) envanterde dinamik sayılır.
        for (id in listOf("campfire", "sp_bonfire", "torch", "wooden_torch")) {
            assertTrue("$id gece ışığı dinamiği bekleniyor", id in pendingPropIdsWithLight())
        }
        // Faz 3 oturma/yatma aileleri + görsel değişim hedefleri dinamik sayılır.
        assertTrue("ufn_sofa seatingFamily dinamiği bekleniyor", SeatingFurnitureCatalog.familyFor("ufn_sofa") != null)
        assertTrue("bed_double visualReplacement dinamiği bekleniyor", "bed_double" in visualReplacementTargets)
        assertTrue("od_cup_tea heldTool dinamiği bekleniyor", "od_cup_tea" in heldToolModelIds)
        // Yürünebilir yüzeyler (halı/plate/mutfak takımları) dinamik sınıf.
        assertTrue("carpet_1 walkable yüzey bekleniyor", InteriorCc0PackCatalog.gameRecordFor("carpet_1")?.walkable == true)
        assertTrue("ca_cutting_board walkable yüzey bekleniyor", PendingPackCatalog.gameRecordFor("ca_cutting_board")?.walkable == true)
    }

    private fun pendingPropIdsWithLight(): Set<String> = PendingPackCatalog.gameRecords
        .filter { it.emitsLightAtNight }
        .mapTo(HashSet()) { it.id }

    // --- Bilinçli statik dekor envanteri (dinamik bağı olmayan GLB kayıtları) ---
    // Bu listeler Faz 4 kapsam denetiminin "bilinçli dekor sınıfı" tarafıdır:
    // yapı/duvar elemanları, raf/bitki/çöp kutusu gibi süs öğeleri ve açık varyant
    // GLB'leri. Yeni bir kayıt buraya gelmeden önce dinamiğe bağlanması tercih edilir;
    // bağlanamıyorsa bilinçli olarak buraya eklenir (envanter kilidi gereği).

    /** CC0 (ultimate_house_interior/furniture): 59 kimlik — banyo aksesuarları,
     *  kapı/pencere/sütun GLB varyantları, raf/bookcase, houseplant, çöp kutusu,
     *  geceambar. (Faz 1 kapı/pencere dinamikleri parametric kimliklerde yaşar;
     *  bu GLB gövdeleri dekor değişim/models varyantı olarak statik kalır.) */
    private val STATIC_DECOR_CC0: Set<String> = setOf(
        // Banyo aksesuarları (lavabo/ayna/toilet dinamikleri parametric eski
        // kimliklerde; bu GLB'leri visualReplacementMap bağlar veya dekor kalır)
        "bathroom_bathtub", "bathroom_mirror2", "bathroom_shower1",
        "bathroom_toilet2", "bathroom_toilet_paper", "bathroom_toilet_paper_pile",
        "bathroom_towel", "bathroom_washing_machine", "kitchen_sink",
        // Kitaplık/geceambar/raf
        "bookcase", "bookcase_books",
        "night_stand_1", "night_stand_2", "night_stand_3",
        "shelf_1", "shelf_2", "shelf_large", "shelf_small1", "shelf_small2", "shelf_small3",
        // Yapı elemanları (sütun/kapı/pencere GLB gövdeleri)
        "column_round1", "column_round2", "column_round3",
        "column_square_big", "column_square_small",
        "door1", "door2", "door3",
        "door_1", "door_2", "door_3", "door_4", "door_5", "door_6",
        "door_7", "door_8", "door_9", "door_double",
        "window_large1", "window_large2", "window_round1", "window_round2",
        "window_round3", "window_small1", "window_small2", "window_small3",
        // Bitkiler + çöp kutuları
        "houseplant_1", "houseplant_2", "houseplant_3", "houseplant_4",
        "houseplant_5", "houseplant_6", "houseplant_7", "houseplant_8",
        "trashcan_cylindric", "trashcan_green", "trashcan_large",
        "trashcan_small1", "trashcan_small2"
    )

    /** Pending paketler (lisans metni bekliyor — bayrak değişmedi): 209 kimlik.
     *  cooking_assets küçük mutfak takımları (~107), furniture/outdoor süs öğeleri
     *  (~74) ve survival pack ekipmanları (~28). */
    private val STATIC_DECOR_PENDING: Set<String> = setOf(
        // --- cooking_assets: bıçaklar/kaşıklar/ölçü takımları/camlar/tencere-fırın ---
        "beer_mug", "big_spoon", "big_spoon_2", "blender", "boning_knife",
        "bottle_opener", "box_grater", "bread_knife", "brush", "bullet_blender",
        "butter_knife", "butter_knife_2", "ca_chopsticks", "ca_fork", "ca_frying_pan",
        "ca_glass", "ca_mug", "ca_pan", "ca_pizza_cutter", "ca_spoon", "ca_whisk",
        "can_opener", "casserole_pot", "ceramic_pot_large", "champagne_flute",
        "cleaver", "cloche", "cocktail_glass", "cognac_glass", "cutensils_asian_turn",
        "dutch_oven", "filleting_knife", "food_processor", "food_thermometer",
        "footed_pilsner", "funnel", "goblet", "grater", "hurricane_glass",
        "ice_cream_scooper", "immersion_blender", "induction_stove",
        "irish_coffee_glass", "juicer_2", "kettle", "laddle_2", "loaf_pan",
        "margarita_glass", "measuring_cup", "measuring_cup_2", "measuring_spoon",
        "measuring_spoon_2", "measuring_spoon_3", "measuring_spoon_4",
        "measuring_spoons", "measuring_spoons_2", "measuring_spoons_3",
        "measuring_spoons_4", "meat_mallet", "melon_baller", "mesh_strainer",
        "misc_hanger", "mixing_bowl", "mortar_and_pestle", "mug_2", "naikiri_knife",
        "oven_mitts", "pan_saute_pan", "pan_skillet", "pan_wok", "paring_knife",
        "pasta_spoon", "peeler", "peeling_knife", "peeling_knife_2", "peeling_knife_3",
        "pepper_grinder", "rice_cooker", "rice_paddle", "rubber_spatula",
        "salmon_knife", "salt_shaker", "santoku_knife", "sauce_pan", "sauce_pan_2",
        "serving_bowl", "serving_bowl_2", "serving_bowl_3", "shot_glass", "skimmer",
        "spatula", "spatula_2", "steak_knife", "stock_pot",
        // Ocak üstleri kapaksız pişirme istasyonları (Faz 2 kararı: toggle yok)
        "stove", "stovetop",
        "strainer", "teacup", "toaster", "tomato_knife", "tongs", "tongs_2",
        "utility_knife", "vodka_glass", "weizen_glass", "wine_glass", "wooden_pad",
        // --- furniture/outdoor_decorations: kitaplık, vazo/saksı, bahçe süsleri ---
        "book_case", "book_case_books", "book_case_large", "book_case_large_books",
        "plant", "vase", "vase2", "bamboo", "bird_house", "bonsai", "bottle",
        "bridge", "fan", "flower_bed", "flower_bed_2", "flower_bed_3", "flower_bed_4",
        "flower_bed_5", "flower_pot", "flower_pot_2", "flower_pot_3", "flower_pot_4",
        "flower_pot_5", "flower_pot_6", "flower_pot_7", "grill", "hanging_flower_pot",
        "od_cup", "od_rock", "od_rock_2", "od_rock_3", "od_tree", "parasol",
        "pillar", "rock_4", "rock_5",
        // sleepbed: dış mekân dev yatak-sleepbag PROP'u (Faz 3'te bilinçli kapsam dışı)
        "sleepbed",
        "statue", "statue_2", "statue_3", "statue_4", "statue_5", "statue_6",
        "statue_7", "statue_8", "water_fountain",
        // Açık varyant GLB'leri (zaten açık görünüyorlar — toggle LID bindirmesi
        // kapalı gövdelerde: chest/box/sk_barrel Faz 4'te açıldı)
        "barrel_open", "box_open",
        // Çit/iskele/tent/structuring gövdeleri + doğa varyantları
        "fence_fortified", "fence_frame", "fish", "fishing_stand", "signpost",
        "signpost_single", "sk_rock", "sk_rock_2", "sk_rock_3", "sk_tent",
        "sk_tree", "sk_workbench", "structure", "structure_base", "structure_cloth",
        "structure_roof", "tent_frame", "tent_half", "tool_axe", "tool_hoe",
        "tree_fall", "tree_fall_large", "tree_large", "twig", "workbench_anvil",
        "workbench_grind",
        // --- survival_pack/survival_kit: ekipman/sarf malzemeleri ---
        "backpack", "battery", "battery_2", "bear_trap", "can_broken", "can_red",
        "compass", "first_aid_kit", "first_aid_kit_2", "flare_gun", "gas_can",
        "match", "match_burnt", "matchbox", "phone", "pot_2", "propane_tank",
        "radio", "raft", "raft_paddle", "sp_can", "sp_knife", "sp_pan", "sp_pot",
        "sp_shovel", "sp_tent", "water_bottle", "wood_log"
    )
}