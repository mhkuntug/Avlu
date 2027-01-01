package com.example.data.model

/**
 * Build-mode wall-opening styles backed by the 21 verified CC0 door/window GLB models
 * (`ultimate_furniture` + `ultimate_house_interior`).
 *
 * An empty style id ("") always means the existing parametric procedural door/window
 * (backward compatible with every legacy opening record).
 */
data class OpeningStyle(
    val id: String,
    val kind: String,
    val label: String,
    val modelId: String,
    val widthMeters: Float,
    val heightMeters: Float,
    val depthMeters: Float,
    val leafCount: Int = 1
)

object OpeningStyleCatalog {

    private val definitions: List<Triple<String, String, String>> = listOf(
        // 13 CC0 doors
        Triple("door1", "door", "Klasik Kapı (1)"),
        Triple("door2", "door", "Klasik Kapı (2)"),
        Triple("door3", "door", "Klasik Kapı (3)"),
        Triple("door_1", "door", "Panel Kapı 1"),
        Triple("door_2", "door", "Panel Kapı 2"),
        Triple("door_3", "door", "Panel Kapı 3"),
        Triple("door_4", "door", "Panel Kapı 4"),
        Triple("door_5", "door", "Panel Kapı 5"),
        Triple("door_6", "door", "Panel Kapı 6"),
        Triple("door_7", "door", "Panel Kapı 7"),
        Triple("door_8", "door", "Panel Kapı 8"),
        Triple("door_9", "door", "Panel Kapı 9"),
        Triple("door_double", "door", "Çift Kanatlı Kapı"),
        // 8 CC0 windows
        Triple("window_large1", "window", "Geniş Pencere (1)"),
        Triple("window_large2", "window", "Geniş Pencere (2)"),
        Triple("window_round1", "window", "Yuvarlak Pencere (1)"),
        Triple("window_round2", "window", "Yuvarlak Pencere (2)"),
        Triple("window_round3", "window", "Yuvarlak Pencere (3)"),
        Triple("window_small1", "window", "Küçük Pencere (1)"),
        Triple("window_small2", "window", "Küçük Pencere (2)"),
        Triple("window_small3", "window", "Küçük Pencere (3)")
    )

    val styles: List<OpeningStyle> = definitions.map { (id, kind, label) ->
        val rec = InteriorCc0PackCatalog.byId[id]
            ?: error("OpeningStyleCatalog references missing InteriorCc0Record: $id")
        OpeningStyle(
            id = id,
            kind = kind,
            label = label,
            modelId = rec.modelId,
            widthMeters = rec.widthMeters,
            heightMeters = rec.heightMeters,
            depthMeters = rec.depthMeters,
            leafCount = if (id == "door_double") 2 else 1
        )
    }

    val byId: Map<String, OpeningStyle> = styles.associateBy { it.id }
    val allIds: Set<String> = byId.keys

    fun styleFor(id: String?): OpeningStyle? = if (id.isNullOrBlank()) null else byId[id]

    fun stylesFor(kind: String): List<OpeningStyle> = styles.filter { it.kind == kind }

    /** Returns [id] only when it is a safe, known style matching [kind]; otherwise "". */
    fun validStyleId(kind: String, id: String?): String {
        if (id.isNullOrBlank()) return ""
        return byId[id]?.takeIf { it.kind == kind }?.id ?: ""
    }

    fun labelFor(kind: String, id: String?): String {
        val valid = validStyleId(kind, id)
        return if (valid.isEmpty()) "Klasik" else byId.getValue(valid).label
    }
}
