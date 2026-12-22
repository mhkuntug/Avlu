package com.example.ui.theme

import androidx.compose.ui.graphics.Color

data class ChatThemePalette(
    val id: String,
    val displayName: String,
    val lightBgTop: Color,
    val lightBgBottom: Color,
    val darkBgTop: Color,
    val darkBgBottom: Color,
    val lightOutgoing: Color,
    val lightOutgoingText: Color,
    val lightIncoming: Color,
    val lightIncomingText: Color,
    val darkOutgoing: Color,
    val darkOutgoingText: Color,
    val darkIncoming: Color,
    val darkIncomingText: Color,
    val lightAccent: Color,
    val darkAccent: Color
)

object SharedChatThemes {
    val WarmEarth = ChatThemePalette(
        id = "warm_earth",
        displayName = "Sıcak Toprak",
        lightBgTop = Color(0xFFF8F3EC),
        lightBgBottom = Color(0xFFEDE2D4),
        darkBgTop = Color(0xFF1C1713),
        darkBgBottom = Color(0xFF28201A),
        lightOutgoing = Color(0xFFC4714F),
        lightOutgoingText = Color(0xFFFFF8F4),
        lightIncoming = Color(0xFFFFFFFF),
        lightIncomingText = Color(0xFF2A211B),
        darkOutgoing = Color(0xFF9C5438),
        darkOutgoingText = Color(0xFFFFF5EF),
        darkIncoming = Color(0xFF2B241E),
        darkIncomingText = Color(0xFFF3EAE0),
        lightAccent = Color(0xFFC4714F),
        darkAccent = Color(0xFFE09775)
    )

    val Sage = ChatThemePalette(
        id = "sage",
        displayName = "Adaçayı",
        lightBgTop = Color(0xFFF3F6F2),
        lightBgBottom = Color(0xFFE2EBE2),
        darkBgTop = Color(0xFF141916),
        darkBgBottom = Color(0xFF1C2620),
        lightOutgoing = Color(0xFF4F6D5A),
        lightOutgoingText = Color(0xFFF7FAF7),
        lightIncoming = Color(0xFFFFFFFF),
        lightIncomingText = Color(0xFF1E2922),
        darkOutgoing = Color(0xFF3E5B49),
        darkOutgoingText = Color(0xFFEFF6F1),
        darkIncoming = Color(0xFF222B25),
        darkIncomingText = Color(0xFFE8F0EA),
        lightAccent = Color(0xFF4F6D5A),
        darkAccent = Color(0xFF8BB099)
    )

    val NightInk = ChatThemePalette(
        id = "night_ink",
        displayName = "Gece Mürekkebi",
        lightBgTop = Color(0xFFEEF1F5),
        lightBgBottom = Color(0xFFDBE2EC),
        darkBgTop = Color(0xFF11151D),
        darkBgBottom = Color(0xFF192231),
        lightOutgoing = Color(0xFF364964),
        lightOutgoingText = Color(0xFFF4F7FB),
        lightIncoming = Color(0xFFFFFFFF),
        lightIncomingText = Color(0xFF1B2432),
        darkOutgoing = Color(0xFF314969),
        darkOutgoingText = Color(0xFFEEF3FA),
        darkIncoming = Color(0xFF1E2836),
        darkIncomingText = Color(0xFFE4ECF6),
        lightAccent = Color(0xFF364964),
        darkAccent = Color(0xFF88A8D6)
    )

    val DustyRose = ChatThemePalette(
        id = "dusty_rose",
        displayName = "Gül Kurusu",
        lightBgTop = Color(0xFFF9F2F1),
        lightBgBottom = Color(0xFFEEE0DD),
        darkBgTop = Color(0xFF1D1516),
        darkBgBottom = Color(0xFF2A1E20),
        lightOutgoing = Color(0xFF9F5B5D),
        lightOutgoingText = Color(0xFFFFF8F7),
        lightIncoming = Color(0xFFFFFFFF),
        lightIncomingText = Color(0xFF2C1D1E),
        darkOutgoing = Color(0xFF7D4547),
        darkOutgoingText = Color(0xFFFDF2F1),
        darkIncoming = Color(0xFF2C2224),
        darkIncomingText = Color(0xFFF3E6E5),
        lightAccent = Color(0xFF9F5B5D),
        darkAccent = Color(0xFFD99A9B)
    )

    val AmberGlow = ChatThemePalette(
        id = "amber_glow",
        displayName = "Amber Işığı",
        lightBgTop = Color(0xFFFBF7EE),
        lightBgBottom = Color(0xFFF1E5CD),
        darkBgTop = Color(0xFF1A1610),
        darkBgBottom = Color(0xFF262015),
        lightOutgoing = Color(0xFFB37B2A),
        lightOutgoingText = Color(0xFFFFFBF2),
        lightIncoming = Color(0xFFFFFFFF),
        lightIncomingText = Color(0xFF2B2214),
        darkOutgoing = Color(0xFF8E6020),
        darkOutgoingText = Color(0xFFFFF8EA),
        darkIncoming = Color(0xFF2A241A),
        darkIncomingText = Color(0xFFF5ECE0),
        lightAccent = Color(0xFFB37B2A),
        darkAccent = Color(0xFFE3B160)
    )

    val OceanMist = ChatThemePalette(
        id = "ocean_mist",
        displayName = "Okyanus Sisi",
        lightBgTop = Color(0xFFF0F6F7),
        lightBgBottom = Color(0xFFDCE9EC),
        darkBgTop = Color(0xFF11181A),
        darkBgBottom = Color(0xFF182528),
        lightOutgoing = Color(0xFF3E6F7A),
        lightOutgoingText = Color(0xFFF3FAFB),
        lightIncoming = Color(0xFFFFFFFF),
        lightIncomingText = Color(0xFF18282C),
        darkOutgoing = Color(0xFF2F5862),
        darkOutgoingText = Color(0xFFEDF6F8),
        darkIncoming = Color(0xFF1D2B2F),
        darkIncomingText = Color(0xFFE2EEF0),
        lightAccent = Color(0xFF3E6F7A),
        darkAccent = Color(0xFF7CB7C4)
    )

    val all: List<ChatThemePalette> = listOf(
        Sage, WarmEarth, AmberGlow, DustyRose, OceanMist, NightInk
    )

    fun byId(id: String): ChatThemePalette = all.firstOrNull { it.id == id } ?: Sage
}

enum class BubbleStyle(val id: String, val label: String) {
    SOFT("soft", "Yumuşak"),
    OUTLINED("outlined", "Çizgili"),
    PILL("pill", "Yuvarlak")
}

enum class ChatPattern(val id: String, val label: String) {
    NONE("none", "Düz"),
    DOTS("dots", "Noktalı"),
    ARCHES("arches", "Kemer"),
    LEAVES("leaves", "Yaprak")
}
