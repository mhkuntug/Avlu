package com.example.data.model

import androidx.compose.ui.graphics.Color

data class BuiltInSticker(
    val id: String,
    val label: String,
    val caption: String,
    val emoji: String,
    val bgColor: Color,
    val accentColor: Color
)

object BuiltInStickers {
    val pack: List<BuiltInSticker> = listOf(
        BuiltInSticker("avlu_morning", "Günaydın", "Güneşli bir gün!", "☀️", Color(0xFFF6E8CE), Color(0xFFC48A2D)),
        BuiltInSticker("avlu_tea", "Çay Zamanı", "Sıcacık bir mola", "🍵", Color(0xFFDCE8DF), Color(0xFF4F6D5A)),
        BuiltInSticker("avlu_water", "Su Verdim", "Bahçeyi suladım", "💧", Color(0xFFD6E9F2), Color(0xFF427F9E)),
        BuiltInSticker("avlu_hug", "Sarılalım", "Yanındayım", "🤍", Color(0xFFF4E1DC), Color(0xFFC4714F)),
        BuiltInSticker("avlu_bloom", "Çiçek Açtı", "Harika büyüyor!", "🌸", Color(0xFFF6E1E8), Color(0xFFB86681)),
        BuiltInSticker("avlu_night", "İyi Geceler", "Huzurlu uykular", "🌙", Color(0xFFDFE3EE), Color(0xFF3E4D6E)),
        BuiltInSticker("avlu_coffee", "Kahve?", "Kısa bir sohbet", "☕", Color(0xFFEDE2D6), Color(0xFF7B563A)),
        BuiltInSticker("avlu_thanks", "Teşekkürler", "Çok tatlısın", "🌿", Color(0xFFE0EBDD), Color(0xFF4F6D5A))
    )

    fun byId(id: String): BuiltInSticker? = pack.firstOrNull { it.id == id }
}
