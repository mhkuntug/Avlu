package com.example.data.model

/**
 * Yeni Paket Faz 2 — açılabilir cihaz/kapak dinamikleri kataloğu.
 *
 * Global `ChatRoom.fridgeOpen` bayrağının yerini öğe bazlı `ChatRoom.openPropIds`
 * (dekor örnek kimliği) listesi alırken `retro_fridge` eski akışıyla (global
 * `fridgeOpen` + `setFridgeOpen`) geriye dönük uyumlu kalır; bu katalog yalnızca
 * YENI akıllı cihaz/dolap/çekmece/kapak/lamba/perde öğelerini tanımlar.
 *
 * Saf mantık katmanıdır (Android/Robolectric gerektirmez): görsel kapak/kapakçık
 * çizimi `OpenPropOverlayModels` (renderer) içinde bu spec'lerden türetilir,
 * durum geçişi `GardenViewModel.togglePropOpen` + [toggleMembership] ile yapılır.
 *
 * Kapak geometrisi notu: hazırlık hatındaki GLB'ler (kitchen_fridge, closet2,
 * fur_closet, kitchen_cabinet* gibi) gövde+kapak olarak ayrilmamistir; bu yüzden
 * Faz 2 görseli runtime "kapak yüzeyi + menteşeli kanat" bindirme çözimidir
 * (plan §9: "önce runtime çözümü, sonra gerekirse GLB bölme"). Gerçek primitive
 * bölme (ufn_closet gibi temiz ayrilmis modellerde) ayrı bir takip işidir.
 */
enum class OpenPropKind {
    /** Yana menteşeli kapak/kanat (buzdolabı, dolap, gardırop, mutfak dolabı). */
    DOOR,

    /** Alt menteşeli fırın kapağı (aşağı doğru açılır). */
    OVEN_DOOR,

    /** Üst kapak (soğutucu kutusu kapağı, arka menteşe, geriye doğru yatar). */
    LID,

    /** Öne kayan çekmece yüzeyi. */
    DRAWER,

    /** Perde — durum `openCurtainIds` mekanizmasında yaşar (bkz. [isCurtainProp]). */
    CURTAIN,

    /** Lamba — öğe bazlı aç/kapa (gece ışığı bindirmesi). */
    LAMP
}

data class OpenPropSpec(
    val accessoryId: String,
    val kind: OpenPropKind,
    /** Durum mesajı adı ("Buzdolabı" -> "Buzdolabı açıldı."). */
    val noun: String,
    val openLabel: String,
    val closeLabel: String,
    /** Kapak kanadı sayısı (1 veya 2; çift kanatlarda her iki dış kenar menteşe). */
    val leaves: Int = 1,
    /** Maksimum açılma derecesi. */
    val swingDeg: Float = 96f,
    /** Tek kanatlı kapaklarda menteşe sağ kenarda mı (mikrodalga gibi). */
    val hingeRight: Boolean = false,
    /** Fırın kapağı alt menteşeli mi (OVEN_DOOR için true). */
    val hingeBottom: Boolean = false,
    /** Kapak bölgesi genişliği / prop genişliği. */
    val widthFrac: Float = 0.86f,
    /** Kapak bölgesi yüksekliği / prop yüksekliği. */
    val heightFrac: Float = 0.8f,
    /** Kapak bölgesi tabanı / prop yüksekliği. */
    val yBaseFrac: Float = 0.06f,
    /** LID/DRAWER: kapak veya çekmece derinliği / prop derinliği. */
    val depthFrac: Float = 0.96f,
    /** DRAWER: ileri kayma mesafesi / prop derinliği. */
    val slideFrac: Float = 0.55f,
    /** LAMP: ışık küresi yüksekliği / prop yüksekliği. */
    val glowHeightFrac: Float = 0f,
    /** LAMP: ışık küresi yarıçapı (metre). */
    val glowRadius: Float = 0.15f
)

object OpenPropCatalog {

    private val doorLabels = mapOf(
        "Buzdolabı" to ("Buzdolabını Aç" to "Buzdolabını Kapat"),
        "Dolap" to ("Dolabı Aç" to "Dolabı Kapat"),
        "Gardırop" to ("Gardırobu Aç" to "Gardırobu Kapat"),
        "Mutfak Dolabı" to ("Mutfak Dolabını Aç" to "Mutfak Dolabını Kapat"),
        "Mikrodalga" to ("Mikrodalgayı Aç" to "Mikrodalgayı Kapat"),
        "Fırın" to ("Fırını Aç" to "Fırını Kapat"),
        "Mini Fırın" to ("Mini Fırını Aç" to "Mini Fırını Kapat"),
        "Çekmece" to ("Çekmeceyi Aç" to "Çekmeceyi Kapat"),
        "Soğutucu Kutusu" to ("Soğutucu Kutusunun Kapağını Aç" to "Soğutucu Kutusunun Kapağını Kapat"),
        // Yeni Paket Faz 4 — survival kit konteynerleri (LID ailesi)
        "Sandık" to ("Sandığı Aç" to "Sandığı Kapat"),
        "Hazine Sandığı" to ("Hazine Sandığını Aç" to "Hazine Sandığını Kapat"),
        "Fıçı" to ("Fıçıyı Aç" to "Fıçıyı Kapat"),
        "Perde" to ("Perdeyi Aç" to "Perdeyi Kapat"),
        "Lamba" to ("Lambayı Yak" to "Lambayı Söndür")
    )

    private fun doorSpec(
        accessoryId: String,
        noun: String,
        leaves: Int = 1,
        swingDeg: Float = 96f,
        hingeRight: Boolean = false,
        widthFrac: Float = 0.86f,
        heightFrac: Float = 0.8f,
        yBaseFrac: Float = 0.06f
    ): OpenPropSpec {
        val (open, close) = doorLabels.getValue(noun)
        return OpenPropSpec(
            accessoryId = accessoryId,
            kind = OpenPropKind.DOOR,
            noun = noun,
            openLabel = open,
            closeLabel = close,
            leaves = leaves,
            swingDeg = swingDeg,
            hingeRight = hingeRight,
            widthFrac = widthFrac,
            heightFrac = heightFrac,
            yBaseFrac = yBaseFrac
        )
    }

    private fun ovenSpec(
        accessoryId: String,
        noun: String,
        swingDeg: Float = 82f,
        widthFrac: Float = 0.85f,
        heightFrac: Float = 0.75f,
        yBaseFrac: Float = 0.07f
    ): OpenPropSpec {
        val (open, close) = doorLabels.getValue(noun)
        return OpenPropSpec(
            accessoryId = accessoryId,
            kind = OpenPropKind.OVEN_DOOR,
            noun = noun,
            openLabel = open,
            closeLabel = close,
            hingeBottom = true,
            swingDeg = swingDeg,
            widthFrac = widthFrac,
            heightFrac = heightFrac,
            yBaseFrac = yBaseFrac
        )
    }

    private fun drawerSpec(
        accessoryId: String,
        widthFrac: Float = 0.88f,
        heightFrac: Float = 0.26f,
        yBaseFrac: Float = 0.66f,
        slideFrac: Float = 0.55f
    ): OpenPropSpec {
        val (open, close) = doorLabels.getValue("Çekmece")
        return OpenPropSpec(
            accessoryId = accessoryId,
            kind = OpenPropKind.DRAWER,
            noun = "Çekmece",
            openLabel = open,
            closeLabel = close,
            widthFrac = widthFrac,
            heightFrac = heightFrac,
            yBaseFrac = yBaseFrac,
            slideFrac = slideFrac
        )
    }

    private fun lampSpec(
        accessoryId: String,
        glowHeightFrac: Float,
        glowRadius: Float
    ): OpenPropSpec {
        val (open, close) = doorLabels.getValue("Lamba")
        return OpenPropSpec(
            accessoryId = accessoryId,
            kind = OpenPropKind.LAMP,
            noun = "Lamba",
            openLabel = open,
            closeLabel = close,
            glowHeightFrac = glowHeightFrac,
            glowRadius = glowRadius
        )
    }

    private fun lidSpec(
        accessoryId: String,
        noun: String,
        swingDeg: Float = 72f,
        widthFrac: Float = 0.96f,
        heightFrac: Float = 0.06f,
        yBaseFrac: Float = 0.94f,
        depthFrac: Float = 0.96f
    ): OpenPropSpec {
        val (open, close) = doorLabels.getValue(noun)
        return OpenPropSpec(
            accessoryId = accessoryId,
            kind = OpenPropKind.LID,
            noun = noun,
            openLabel = open,
            closeLabel = close,
            swingDeg = swingDeg,
            widthFrac = widthFrac,
            heightFrac = heightFrac,
            yBaseFrac = yBaseFrac,
            depthFrac = depthFrac
        )
    }

    private fun curtainSpec(accessoryId: String): OpenPropSpec {
        val (open, close) = doorLabels.getValue("Perde")
        return OpenPropSpec(
            accessoryId = accessoryId,
            kind = OpenPropKind.CURTAIN,
            noun = "Perde",
            openLabel = open,
            closeLabel = close
        )
    }

    val specs: List<OpenPropSpec> = listOf(
        // --- Buzdolabı kapakları ---
        doorSpec("kitchen_fridge", "Buzdolabı", leaves = 2, widthFrac = 0.88f, heightFrac = 0.92f, yBaseFrac = 0.03f),
        doorSpec("refrigerator", "Buzdolabı", widthFrac = 0.90f, heightFrac = 0.95f, yBaseFrac = 0.03f),
        // --- Dolap / gardırop kapakları ---
        doorSpec("ufn_closet", "Dolap", leaves = 2, widthFrac = 0.86f, heightFrac = 0.78f, yBaseFrac = 0.13f),
        doorSpec("short_closet", "Dolap", leaves = 2, widthFrac = 0.88f, heightFrac = 0.85f, yBaseFrac = 0.10f),
        doorSpec("closet2", "Gardırop", leaves = 2, widthFrac = 0.92f, heightFrac = 0.88f, yBaseFrac = 0.10f),
        doorSpec("fur_closet", "Gardırop", leaves = 2, widthFrac = 0.90f, heightFrac = 0.90f, yBaseFrac = 0.06f),
        doorSpec("upper_cabinet", "Dolap", leaves = 2, widthFrac = 0.86f, heightFrac = 0.82f, yBaseFrac = 0.09f),
        doorSpec("kitchen_cabinet1", "Mutfak Dolabı", widthFrac = 0.84f, heightFrac = 0.86f, yBaseFrac = 0.07f),
        doorSpec("kitchen_cabinet2", "Mutfak Dolabı", widthFrac = 0.84f, heightFrac = 0.86f, yBaseFrac = 0.07f),
        doorSpec("kitchen_cabinet_small", "Mutfak Dolabı", widthFrac = 0.84f, heightFrac = 0.86f, yBaseFrac = 0.07f),
        doorSpec("microwave", "Mikrodalga", swingDeg = 88f, hingeRight = true, widthFrac = 0.78f, heightFrac = 0.90f, yBaseFrac = 0.04f),
        // --- Fırın kapakları (alt menteşe) ---
        ovenSpec("electric_oven", "Fırın", widthFrac = 0.86f, heightFrac = 0.78f, yBaseFrac = 0.06f),
        ovenSpec("kitchen_oven", "Fırın", widthFrac = 0.84f, heightFrac = 0.75f, yBaseFrac = 0.08f),
        ovenSpec("kitchen_oven_large", "Fırın", widthFrac = 0.84f, heightFrac = 0.75f, yBaseFrac = 0.08f),
        ovenSpec("stove_oven", "Fırın", widthFrac = 0.84f, heightFrac = 0.72f, yBaseFrac = 0.10f),
        ovenSpec("toaster_oven", "Mini Fırın", swingDeg = 80f, widthFrac = 0.80f, heightFrac = 0.52f, yBaseFrac = 0.37f),
        // --- Soğutucu kutusu kapağı (arka menteşe) ---
        lidSpec("cooler_box", "Soğutucu Kutusu"),
        // --- Yeni Paket Faz 4 — survival kit konteynerleri (arka menteşeli LID) ---
        // box_open / barrel_open açık varyant GLB'leri bilinçli olarak statik dekor
        // kalır (zaten açık görünüyorlar); toggle yalnız kapalı gövdelerde.
        lidSpec("chest", "Hazine Sandığı"),
        lidSpec("box", "Sandık"),
        lidSpec("sk_barrel", "Fıçı"),
        // --- Çekmeceler (öne kayar) ---
        drawerSpec("drawer_1"),
        drawerSpec("drawer_2", heightFrac = 0.24f, yBaseFrac = 0.70f),
        drawerSpec("drawer_3", heightFrac = 0.24f, yBaseFrac = 0.70f),
        drawerSpec("drawer_5", heightFrac = 0.24f, yBaseFrac = 0.70f),
        drawerSpec("kitchen_1_drawers", widthFrac = 0.84f, heightFrac = 0.30f, yBaseFrac = 0.55f),
        drawerSpec("kitchen_2_drawers", widthFrac = 0.84f, heightFrac = 0.30f, yBaseFrac = 0.55f),
        drawerSpec("kitchen_3_drawers", widthFrac = 0.84f, heightFrac = 0.30f, yBaseFrac = 0.55f),
        // --- Perdeler (durum openCurtainIds mekanizmasında) ---
        curtainSpec("curtains_single"),
        curtainSpec("curtains_double"),
        // --- Lambalar (öğe bazlı gece ışığı) ---
        lampSpec("light_stand1", glowHeightFrac = 0.86f, glowRadius = 0.16f),
        lampSpec("light_stand2", glowHeightFrac = 0.88f, glowRadius = 0.15f),
        lampSpec("lamp2", glowHeightFrac = 0.90f, glowRadius = 0.13f),
        lampSpec("floor_lamp", glowHeightFrac = 0.90f, glowRadius = 0.17f),
        lampSpec("lamp_post", glowHeightFrac = 0.94f, glowRadius = 0.18f)
    )

    val byId: Map<String, OpenPropSpec> = specs.associateBy { it.accessoryId }

    /** GLB perdeleri: görsel "toparlama" animasyonu renderer'da per-frame çizilir. */
    val curtainGlbPropIds: Set<String> = setOf("curtains_single", "curtains_double")

    fun specFor(accessoryId: String): OpenPropSpec? = byId[accessoryId]

    /** `openPropIds` ile açılıp kapanan öğeler (perde hariç — perdeler openCurtainIds'te). */
    fun isToggleProp(accessoryId: String): Boolean {
        val spec = byId[accessoryId] ?: return false
        return spec.kind != OpenPropKind.CURTAIN
    }

    fun isCurtainProp(accessoryId: String): Boolean = byId[accessoryId]?.kind == OpenPropKind.CURTAIN

    fun isLampProp(accessoryId: String): Boolean = byId[accessoryId]?.kind == OpenPropKind.LAMP

    /**
     * [openIds] listesine [propId] üyeliğini ekler/çıkarır (öğe bazlı açık/kapalı durumu).
     * [cap] ile en yeni [cap] kimlik korunur (openCurtainIds deseniyle aynı).
     */
    fun toggleMembership(openIds: List<String>, propId: String, cap: Int = 48): List<String> {
        val set = openIds.toMutableSet()
        if (!set.add(propId)) set.remove(propId)
        return set.toList().takeLast(cap)
    }

    fun messageFor(spec: OpenPropSpec, isOpen: Boolean): String = when (spec.kind) {
        OpenPropKind.LAMP -> if (isOpen) "Lamba yakıldı." else "Lamba söndürüldü."
        else -> if (isOpen) "${spec.noun} açıldı." else "${spec.noun} kapatıldı."
    }

    fun bubbleLabelFor(spec: OpenPropSpec, isOpen: Boolean): String =
        if (isOpen) spec.closeLabel else spec.openLabel

    /** Kapak kanadı rengi için katalog tonu (yoksa null — renderer nötr ton kullanır). */
    fun tintHexFor(accessoryId: String): Long? =
        InteriorCc0PackCatalog.byId[accessoryId]?.tintColor
            ?: PendingPackCatalog.gameRecordFor(accessoryId)?.tintColor
}