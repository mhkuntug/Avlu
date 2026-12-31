package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.R
import com.example.data.model.FarmLifeCatalog
import com.example.data.model.GardenCatalog
import com.example.data.model.InteriorCc0PackCatalog
import com.example.data.model.PendingPackCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.ArrayDeque

data class FarmSpriteAtlas(
    val cottage: ImageBitmap?,
    val avatars: Map<String, ImageBitmap>,
    val crops: Map<String, ImageBitmap>,
    val decor: Map<String, ImageBitmap>,
    val furniture: Map<String, ImageBitmap>,
    val nature: Map<String, ImageBitmap>,
    val pets: Map<String, ImageBitmap>
) {
    fun resolveProp(id: String): ImageBitmap? {
        return furniture[id] ?: nature[id] ?: decor[id]
    }
}

enum class SpriteCategory {
    AVATARS,
    CROPS,
    DECOR,
    FURNITURE,
    NATURE,
    PETS
}

/**
 * Slices warm illustrated & isometric sprite sheets and removes exterior pure-white backgrounds
 * via border-connected BFS flood fill so interior whites (daisy petals, cream sweaters,
 * porcelain tubs, white coats, eye highlights) remain completely opaque.
 * Supports lazy per-category sheet decoding so startup stays lightweight.
 */
object FarmSpriteCache {
    @Volatile
    private var cached: FarmSpriteAtlas? = null
    private val loadedCategories = mutableSetOf<SpriteCategory>()
    private val mutex = Mutex()

    suspend fun loadCore(context: Context): FarmSpriteAtlas {
        cached?.let { return it }
        return mutex.withLock {
            cached?.let { return it }
            val loaded = withContext(Dispatchers.Default) {
                loadCoreInternal(context.applicationContext)
            }
            cached = loaded
            loaded
        }
    }

    suspend fun ensureCategoryLoaded(context: Context, category: SpriteCategory): FarmSpriteAtlas {
        val cur = loadCore(context)
        if (synchronized(loadedCategories) { category in loadedCategories }) return cur
        return mutex.withLock {
            val base = cached ?: loadCoreInternal(context.applicationContext).also { cached = it }
            if (category in loadedCategories) return@withLock base
            val updated = withContext(Dispatchers.Default) {
                loadCategoryInto(context.applicationContext, base, category)
            }
            loadedCategories.add(category)
            cached = updated
            updated
        }
    }

    suspend fun getOrLoad(context: Context): FarmSpriteAtlas {
        var atlas = loadCore(context)
        for (cat in SpriteCategory.entries) {
            atlas = ensureCategoryLoaded(context, cat)
        }
        return atlas
    }

    private fun loadCoreInternal(context: Context): FarmSpriteAtlas {
        val cottage = decodeAndCutout(context, R.drawable.img_farm_cottage, targetMaxDim = 512)
        val decor = mutableMapOf<String, ImageBitmap>()
        val nature = mutableMapOf<String, ImageBitmap>()

        // Distinct procedural icons for outdoor decor, new props & every tree species
        val customIds = listOf(
            "gazebo", "lamp_post", "fence_lamp", "lounge_set", "patio_sofa_set", "garden_planter",
            "wardrobe", "kitchen_water_barrel", "woodshed", "corner_feed_bowl", "corner_water_bowl",
            "corn", "tomato", "pumpkin", "wheat", "lettuce", "watermelon", "rice", "bush_berries",
            "straight_stairs", "u_turn_stairs", "climb_ladder"
        ) + PendingPackCatalog.gamePropIdList + InteriorCc0PackCatalog.gamePropIdList
        customIds.forEach { cid ->
            decor[cid] = createCustomPropIcon(cid).asImageBitmap()
        }
        listOf(
            "tree_apple", "tree_cherry", "tree_lemon", "tree_peach", "tree_orange",
            "oak_tree", "cypress_tree"
        ).forEach { tid ->
            val icon = createTreeSpeciesIcon(tid).asImageBitmap()
            nature[tid] = icon
            decor[tid] = icon
        }

        val initialCrops = listOf(
            "corn", "tomato", "pumpkin", "wheat", "lettuce", "watermelon", "rice", "bush_berries"
        ).associateWith { cid -> decor[cid] ?: createCustomPropIcon(cid).asImageBitmap() }

        return FarmSpriteAtlas(
            cottage = cottage?.asImageBitmap(),
            avatars = emptyMap(),
            crops = initialCrops,
            decor = decor,
            furniture = emptyMap(),
            nature = nature,
            pets = emptyMap()
        )
    }

    private fun loadCategoryInto(
        context: Context,
        base: FarmSpriteAtlas,
        category: SpriteCategory
    ): FarmSpriteAtlas {
        return when (category) {
            SpriteCategory.AVATARS -> {
                val sheet = decodeSheetSampled(context, R.drawable.img_farm_avatars_sheet, 1) ?: return base
                val avatars = base.avatars.toMutableMap()
                GardenCatalog.avatars.forEach { preset ->
                    val cell = sliceGridCell(sheet, cols = 3, rows = 2, col = preset.spriteCol, row = preset.spriteRow, padFrac = 0.02f)
                    avatars[preset.id] = stripExteriorWhiteAndTrim(cell, maxDim = 256).asImageBitmap()
                }
                sheet.recycle()
                base.copy(avatars = avatars)
            }
            SpriteCategory.CROPS -> {
                val sheet = decodeSheetSampled(context, R.drawable.img_iso_crops_sheet, 1)
                val crops = base.crops.toMutableMap()
                GardenCatalog.plants.forEach { plant ->
                    if (plant.spriteCol < 0 || plant.spriteRow < 0 || plant.id == "corn") {
                        crops[plant.id] = createCustomPropIcon(plant.id).asImageBitmap()
                    } else if (sheet != null) {
                        val cell = sliceGridCell(sheet, cols = 4, rows = 2, col = plant.spriteCol, row = plant.spriteRow, padFrac = 0.015f)
                        crops[plant.id] = stripExteriorWhiteAndTrim(cell, maxDim = 240).asImageBitmap()
                    }
                }
                sheet?.recycle()
                base.copy(crops = crops)
            }
            SpriteCategory.DECOR -> {
                val sheet = decodeSheetSampled(context, R.drawable.img_farm_decor_sheet, 1) ?: return base
                val decor = base.decor.toMutableMap()
                GardenCatalog.accessories.forEach { acc ->
                    if (acc.spriteCol < 0 || acc.spriteRow < 0) return@forEach
                    val cell = sliceGridCell(sheet, cols = 4, rows = 2, col = acc.spriteCol, row = acc.spriteRow, padFrac = 0.02f)
                    decor[acc.id] = stripExteriorWhiteAndTrim(cell, maxDim = 240).asImageBitmap()
                }
                sheet.recycle()
                base.copy(decor = decor)
            }
            SpriteCategory.FURNITURE -> {
                val sheet = decodeSheetSampled(context, R.drawable.img_iso_furniture_sheet, 1) ?: return base
                val furniture = base.furniture.toMutableMap()
                val skipCustomFurniture = setOf("straight_stairs", "u_turn_stairs", "climb_ladder")
                FarmLifeCatalog.placeableProps.filter { it.sheet == "furniture" && it.id !in skipCustomFurniture }.forEach { prop ->
                    val cell = sliceGridCell(sheet, cols = 4, rows = 2, col = prop.col, row = prop.row, padFrac = 0.032f)
                    furniture[prop.id] = stripExteriorWhiteAndTrim(cell, maxDim = 260).asImageBitmap()
                }
                skipCustomFurniture.forEach { sid ->
                    base.decor[sid]?.let { furniture[sid] = it }
                }
                sheet.recycle()
                base.copy(furniture = furniture)
            }
            SpriteCategory.NATURE -> {
                val sheet = decodeSheetSampled(context, R.drawable.img_iso_nature_sheet, 1) ?: return base
                val nature = base.nature.toMutableMap()
                FarmLifeCatalog.placeableProps.filter { it.sheet == "nature" }.forEach { prop ->
                    val cell = sliceGridCell(sheet, cols = 4, rows = 2, col = prop.col, row = prop.row, padFrac = 0.015f)
                    nature[prop.id] = stripExteriorWhiteAndTrim(cell, maxDim = 280).asImageBitmap()
                }
                sheet.recycle()
                base.copy(nature = nature)
            }
            SpriteCategory.PETS -> {
                val sheet = decodeSheetSampled(context, R.drawable.img_iso_pets_sheet, 1) ?: return base
                val pets = base.pets.toMutableMap()
                listOf("horse" to 0, "dog" to 1, "cat" to 2).forEach { (species, col) ->
                    val cell = sliceGridCell(sheet, cols = 3, rows = 1, col = col, row = 0, padFrac = 0.015f)
                    pets[species] = stripExteriorWhiteAndTrim(cell, maxDim = 260).asImageBitmap()
                }
                sheet.recycle()
                base.copy(pets = pets)
            }
        }
    }

    private fun decodeSheetSampled(context: Context, resId: Int, fallbackSample: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resId, bounds)
            var sample = fallbackSample
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            while (maxDim / sample > 1600) sample *= 2
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeResource(context.resources, resId, opts)
        } catch (_: OutOfMemoryError) {
            null
        }
    }

    private fun createTreeSpeciesIcon(id: String): Bitmap {
        val bmp = Bitmap.createBitmap(160, 160, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Ground shadow
        p.color = 0x26000000
        c.drawOval(RectF(42f, 128f, 118f, 146f), p)
        // Trunk
        p.color = if (id == "tree_cherry") 0xFF6B4236.toInt() else 0xFF7D5436.toInt()
        c.drawRoundRect(RectF(70f, 84f, 90f, 138f), 6f, 6f, p)
        when (id) {
            "cypress_tree" -> {
                p.color = 0xFF2F6945.toInt()
                val path = Path().apply {
                    moveTo(80f, 16f); lineTo(112f, 114f); lineTo(48f, 114f); close()
                }
                c.drawPath(path, p)
                p.color = 0xFF42845A.toInt()
                val path2 = Path().apply {
                    moveTo(80f, 22f); lineTo(98f, 108f); lineTo(56f, 108f); close()
                }
                c.drawPath(path2, p)
            }
            "tree_cherry" -> {
                p.color = 0xFFE99FB8.toInt()
                c.drawCircle(56f, 68f, 28f, p); c.drawCircle(104f, 68f, 28f, p)
                p.color = 0xFFF7BFD1.toInt()
                c.drawCircle(80f, 48f, 34f, p)
                p.color = 0xFFFFE5EE.toInt()
                c.drawCircle(68f, 44f, 10f, p); c.drawCircle(94f, 58f, 9f, p)
            }
            "oak_tree" -> {
                p.color = 0xFF3E783A.toInt()
                c.drawCircle(52f, 70f, 30f, p); c.drawCircle(108f, 70f, 30f, p)
                p.color = 0xFF56984C.toInt()
                c.drawCircle(80f, 48f, 36f, p)
                p.color = 0xFF72B463.toInt()
                c.drawCircle(72f, 38f, 18f, p)
            }
            "tree_apple" -> {
                p.color = 0xFF448341.toInt()
                c.drawCircle(56f, 68f, 28f, p); c.drawCircle(104f, 68f, 28f, p)
                p.color = 0xFF5BA153.toInt()
                c.drawCircle(80f, 48f, 33f, p)
                p.color = 0xFFDC3F3F.toInt()
                listOf(58f to 58f, 96f to 50f, 78f to 74f, 72f to 36f).forEach { (ax, ay) -> c.drawCircle(ax, ay, 8f, p) }
            }
            "tree_lemon" -> {
                p.color = 0xFF4A8C42.toInt()
                c.drawCircle(56f, 68f, 27f, p); c.drawCircle(104f, 68f, 27f, p)
                p.color = 0xFF66AC56.toInt()
                c.drawCircle(80f, 48f, 32f, p)
                p.color = 0xFFF7D43A.toInt()
                listOf(58f to 58f, 98f to 54f, 80f to 72f, 74f to 38f).forEach { (lx, ly) ->
                    c.drawOval(RectF(lx - 8f, ly - 6f, lx + 8f, ly + 6f), p)
                }
            }
            "tree_orange" -> {
                p.color = 0xFF3E7F3E.toInt()
                c.drawCircle(56f, 68f, 28f, p); c.drawCircle(104f, 68f, 28f, p)
                p.color = 0xFF569D4F.toInt()
                c.drawCircle(80f, 48f, 33f, p)
                p.color = 0xFFEF7E1D.toInt()
                listOf(56f to 60f, 98f to 54f, 78f to 74f, 74f to 38f).forEach { (ox, oy) -> c.drawCircle(ox, oy, 8.5f, p) }
            }
            else -> { // tree_peach
                p.color = 0xFF498A48.toInt()
                c.drawCircle(56f, 68f, 28f, p); c.drawCircle(104f, 68f, 28f, p)
                p.color = 0xFF63A85A.toInt()
                c.drawCircle(80f, 48f, 33f, p)
                p.color = 0xFFF59A6C.toInt()
                listOf(56f to 62f, 98f to 56f, 78f to 74f, 74f to 38f).forEach { (px, py) -> c.drawCircle(px, py, 8.5f, p) }
            }
        }
        return bmp
    }

    private fun createCustomPropIcon(id: String): Bitmap {
        val bmp = Bitmap.createBitmap(160, 160, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        when (id) {
            "gazebo" -> {
                p.color = 0xFF7D5536.toInt()
                c.drawRoundRect(RectF(26f, 118f, 134f, 136f), 8f, 8f, p)
                c.drawRect(36f, 64f, 46f, 120f, p)
                c.drawRect(114f, 64f, 124f, 120f, p)
                p.color = 0xFFB85B45.toInt()
                val roof = Path().apply {
                    moveTo(18f, 68f); lineTo(80f, 22f); lineTo(142f, 68f); close()
                }
                c.drawPath(roof, p)
                p.color = 0xFFFFDC78.toInt()
                c.drawCircle(80f, 76f, 10f, p)
            }
            "lamp_post" -> {
                p.color = 0xFF393E46.toInt()
                c.drawRoundRect(RectF(62f, 128f, 98f, 142f), 6f, 6f, p)
                c.drawRect(75f, 54f, 85f, 132f, p)
                p.color = 0xFFFFE082.toInt()
                c.drawRoundRect(RectF(64f, 26f, 96f, 56f), 8f, 8f, p)
                p.color = 0xFF393E46.toInt()
                c.drawRoundRect(RectF(60f, 20f, 100f, 28f), 4f, 4f, p)
            }
            "fence_lamp" -> {
                p.color = 0xFF8C5B38.toInt()
                c.drawRoundRect(RectF(64f, 58f, 96f, 140f), 8f, 8f, p)
                c.drawRect(24f, 88f, 136f, 102f, p)
                p.color = 0xFFFFE082.toInt()
                c.drawRoundRect(RectF(66f, 26f, 94f, 56f), 8f, 8f, p)
                p.color = 0xFF3D3632.toInt()
                c.drawRoundRect(RectF(62f, 20f, 98f, 28f), 4f, 4f, p)
            }
            "lounge_set" -> {
                p.color = 0xFF6B8A7A.toInt()
                c.drawRoundRect(RectF(24f, 66f, 100f, 114f), 14f, 14f, p)
                p.color = 0xFFF2E6D2.toInt()
                c.drawRoundRect(RectF(32f, 76f, 92f, 108f), 10f, 10f, p)
                p.color = 0xFF9C6B43.toInt()
                c.drawRoundRect(RectF(108f, 96f, 142f, 122f), 8f, 8f, p)
                p.color = 0xFFB85B45.toInt()
                c.drawCircle(125f, 92f, 7f, p)
            }
            "patio_sofa_set" -> {
                p.color = 0xFFC5995D.toInt()
                c.drawRoundRect(RectF(22f, 54f, 132f, 104f), 14f, 14f, p)
                p.color = 0xFFEBE2D1.toInt()
                c.drawRoundRect(RectF(30f, 68f, 124f, 98f), 10f, 10f, p)
                p.color = 0xFF7D5536.toInt()
                c.drawRoundRect(RectF(48f, 108f, 112f, 132f), 8f, 8f, p)
            }
            "wardrobe" -> {
                p.color = 0xFF7D5336.toInt()
                c.drawRoundRect(RectF(32f, 22f, 128f, 138f), 8f, 8f, p)
                p.color = 0xFFB07F56.toInt()
                c.drawRoundRect(RectF(40f, 32f, 77f, 126f), 4f, 4f, p)
                c.drawRoundRect(RectF(83f, 32f, 120f, 126f), 4f, 4f, p)
                p.color = 0xFFDFB452.toInt()
                c.drawCircle(70f, 82f, 5f, p)
                c.drawCircle(90f, 82f, 5f, p)
            }
            "kitchen_water_barrel" -> {
                p.color = 0xFF8F5F3A.toInt()
                c.drawRoundRect(RectF(42f, 36f, 118f, 134f), 18f, 18f, p)
                p.color = 0xFF5D6A73.toInt()
                c.drawRect(42f, 56f, 118f, 65f, p)
                c.drawRect(42f, 106f, 118f, 115f, p)
                p.color = 0xFF4FB6E0.toInt()
                c.drawOval(RectF(46f, 30f, 114f, 50f), p)
            }
            "woodshed" -> {
                p.color = 0xFF784E32.toInt()
                c.drawRect(24f, 56f, 36f, 136f, p)
                c.drawRect(124f, 56f, 136f, 136f, p)
                p.color = 0xFF9C4736.toInt()
                val roof = Path().apply {
                    moveTo(14f, 60f); lineTo(80f, 24f); lineTo(146f, 60f); close()
                }
                c.drawPath(roof, p)
                p.color = 0xFFB88652.toInt()
                for (r in 0..2) {
                    for (col in 0..2) {
                        c.drawCircle(52f + col * 28f, 122f - r * 22f, 12f, p)
                    }
                }
            }
            "corner_feed_bowl" -> {
                p.color = 0xFFC26A48.toInt()
                c.drawRoundRect(RectF(24f, 78f, 136f, 126f), 16f, 16f, p)
                p.color = 0xFFE3C068.toInt()
                c.drawOval(RectF(32f, 64f, 128f, 94f), p)
            }
            "corner_water_bowl" -> {
                p.color = 0xFF6B8DA1.toInt()
                c.drawRoundRect(RectF(24f, 78f, 136f, 126f), 16f, 16f, p)
                p.color = 0xFF4FB6E0.toInt()
                c.drawOval(RectF(32f, 64f, 128f, 94f), p)
            }
            "corn" -> {
                p.color = 0xFF4F8E44.toInt()
                c.drawOval(RectF(42f, 62f, 80f, 134f), p)
                c.drawOval(RectF(80f, 62f, 118f, 134f), p)
                p.color = 0xFFF3C63B.toInt()
                c.drawOval(RectF(58f, 26f, 102f, 114f), p)
                p.color = 0xFFD99E20.toInt()
                for (row in 0..4) {
                    c.drawLine(64f, 44f + row * 12f, 96f, 44f + row * 12f, p)
                }
            }
            "tomato" -> {
                p.color = 0xFFD93E2F.toInt()
                c.drawOval(RectF(36f, 48f, 124f, 128f), p)
                p.color = 0xFFEF6757.toInt()
                c.drawOval(RectF(52f, 62f, 76f, 86f), p)
                p.color = 0xFF4A8C43.toInt()
                c.drawOval(RectF(56f, 34f, 104f, 56f), p)
                c.drawRoundRect(RectF(75f, 22f, 85f, 46f), 4f, 4f, p)
            }
            "pumpkin" -> {
                p.color = 0xFFD86B22.toInt()
                c.drawOval(RectF(28f, 52f, 86f, 128f), p)
                c.drawOval(RectF(74f, 52f, 132f, 128f), p)
                p.color = 0xFFEE8734.toInt()
                c.drawOval(RectF(52f, 48f, 108f, 130f), p)
                p.color = 0xFF4F7D3E.toInt()
                c.drawRoundRect(RectF(73f, 26f, 87f, 54f), 5f, 5f, p)
            }
            "wheat" -> {
                p.color = 0xFFE2BE56.toInt()
                for (offset in listOf(-24f, 0f, 24f)) {
                    c.drawRoundRect(RectF(76f + offset, 64f, 84f + offset, 132f), 3f, 3f, p)
                    c.drawOval(RectF(68f + offset, 26f, 92f + offset, 72f), p)
                }
                p.color = 0xFFC59B2E.toInt()
                for (row in 0..3) {
                    c.drawCircle(80f, 36f + row * 9f, 5f, p)
                }
            }
            "lettuce" -> {
                p.color = 0xFF4B8C45.toInt()
                c.drawCircle(56f, 84f, 30f, p)
                c.drawCircle(104f, 84f, 30f, p)
                c.drawCircle(80f, 64f, 32f, p)
                p.color = 0xFF7EC262.toInt()
                c.drawCircle(80f, 82f, 28f, p)
                p.color = 0xFFAEE089.toInt()
                c.drawCircle(80f, 86f, 16f, p)
            }
            "watermelon" -> {
                p.color = 0xFF2F6E39.toInt()
                c.drawOval(RectF(26f, 44f, 134f, 126f), p)
                p.color = 0xFF5FA652.toInt()
                c.drawOval(RectF(42f, 52f, 64f, 118f), p)
                c.drawOval(RectF(76f, 48f, 98f, 122f), p)
                p.color = 0xFFE34D59.toInt()
                c.drawCircle(112f, 108f, 22f, p)
            }
            "rice" -> {
                p.color = 0xFF5A8F44.toInt()
                c.drawRoundRect(RectF(64f, 68f, 74f, 132f), 4f, 4f, p)
                c.drawRoundRect(RectF(86f, 68f, 96f, 132f), 4f, 4f, p)
                p.color = 0xFFF2EAD0.toInt()
                for (i in 0..4) {
                    c.drawOval(RectF(44f + i * 14f, 36f + (i % 2) * 10f, 60f + i * 14f, 62f + (i % 2) * 10f), p)
                }
            }
            "bush_berries" -> {
                p.color = 0xFF3E7B42.toInt()
                c.drawCircle(54f, 84f, 30f, p)
                c.drawCircle(106f, 84f, 30f, p)
                c.drawCircle(80f, 66f, 34f, p)
                p.color = 0xFF5B489E.toInt()
                listOf(58f to 70f, 94f to 66f, 76f to 88f, 64f to 96f, 96f to 94f).forEach { (bx, by) ->
                    c.drawCircle(bx, by, 9f, p)
                }
            }
            "straight_stairs" -> {
                p.color = 0xFF6B472B.toInt()
                for (i in 0..5) {
                    val x = 24f + i * 18f
                    val y = 122f - i * 16f
                    c.drawRoundRect(RectF(x, y, x + 28f, 134f), 4f, 4f, p)
                    p.color = 0xFFC89B62.toInt()
                    c.drawRoundRect(RectF(x - 2f, y - 5f, x + 30f, y + 6f), 4f, 4f, p)
                    p.color = 0xFF6B472B.toInt()
                }
                p.strokeWidth = 6f
                p.color = 0xFF53361F.toInt()
                c.drawLine(32f, 92f, 130f, 18f, p)
                c.drawLine(34f, 92f, 34f, 132f, p)
                c.drawLine(128f, 18f, 128f, 134f, p)
                p.strokeWidth = 0f
            }
            "u_turn_stairs" -> {
                // Back half-landing platform
                p.color = 0xFF7D5436.toInt()
                c.drawRoundRect(RectF(26f, 52f, 134f, 78f), 6f, 6f, p)
                p.color = 0xFFC89B62.toInt()
                c.drawRoundRect(RectF(24f, 46f, 136f, 58f), 5f, 5f, p)
                // Lower left flight descending forward
                for (i in 0..3) {
                    val y = 66f + i * 16f
                    p.color = 0xFF6B472B.toInt()
                    c.drawRoundRect(RectF(28f, y, 76f, y + 14f), 4f, 4f, p)
                    p.color = 0xFFCFA36B.toInt()
                    c.drawRoundRect(RectF(26f, y - 3f, 78f, y + 6f), 4f, 4f, p)
                }
                // Upper right flight ascending forward from landing
                for (i in 0..3) {
                    val y = 44f - i * 8f
                    val topY = 74f + i * 14f
                    p.color = 0xFF5C3B22.toInt()
                    c.drawRoundRect(RectF(84f, topY - 12f, 132f, topY + 6f), 4f, 4f, p)
                    p.color = 0xFFDEB27A.toInt()
                    c.drawRoundRect(RectF(82f, topY - 16f, 134f, topY - 6f), 4f, 4f, p)
                }
                p.color = 0xFFD9B24C.toInt()
                c.drawCircle(108f, 114f, 6f, p)
                c.drawCircle(52f, 126f, 6f, p)
            }
            "climb_ladder" -> {
                p.color = 0xFF7D5436.toInt()
                c.drawRoundRect(RectF(48f, 20f, 60f, 140f), 4f, 4f, p)
                c.drawRoundRect(RectF(100f, 20f, 112f, 140f), 4f, 4f, p)
                p.color = 0xFFC89B62.toInt()
                for (i in 0..4) {
                    val y = 34f + i * 22f
                    c.drawRoundRect(RectF(46f, y, 114f, y + 9f), 4f, 4f, p)
                }
            }
            else -> { // garden_planter
                p.color = 0xFF8C5B38.toInt()
                c.drawRoundRect(RectF(28f, 88f, 132f, 136f), 10f, 10f, p)
                p.color = 0xFF5D9655.toInt()
                c.drawCircle(54f, 72f, 22f, p)
                c.drawCircle(84f, 64f, 26f, p)
                c.drawCircle(108f, 74f, 20f, p)
                p.color = 0xFFE96B84.toInt()
                c.drawCircle(52f, 66f, 8f, p)
                p.color = 0xFFFFD54F.toInt()
                c.drawCircle(84f, 56f, 9f, p)
                p.color = 0xFF9E7AE0.toInt()
                c.drawCircle(110f, 68f, 8f, p)
            }
        }
        return bmp
    }

    private fun decodeAndCutout(context: Context, resId: Int, targetMaxDim: Int): Bitmap? {
        val raw = BitmapFactory.decodeResource(context.resources, resId) ?: return null
        return stripExteriorWhiteAndTrim(raw, maxDim = targetMaxDim)
    }

    private fun sliceGridCell(
        sheet: Bitmap,
        cols: Int,
        rows: Int,
        col: Int,
        row: Int,
        padFrac: Float
    ): Bitmap {
        val cellW = sheet.width / cols
        val cellH = sheet.height / rows
        val padX = (cellW * padFrac).toInt()
        val padY = (cellH * padFrac).toInt()
        val startX = (col * cellW + padX).coerceIn(0, sheet.width - 1)
        val startY = (row * cellH + padY).coerceIn(0, sheet.height - 1)
        val width = (cellW - padX * 2).coerceIn(1, sheet.width - startX)
        val height = (cellH - padY * 2).coerceIn(1, sheet.height - startY)
        return Bitmap.createBitmap(sheet, startX, startY, width, height)
    }

    private fun stripExteriorWhiteAndTrim(src: Bitmap, maxDim: Int): Bitmap {
        val scaled = if (src.width > maxDim || src.height > maxDim) {
            val ratio = maxDim.toFloat() / maxOf(src.width, src.height)
            val nw = (src.width * ratio).toInt().coerceAtLeast(1)
            val nh = (src.height * ratio).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(src, nw, nh, true)
        } else {
            src
        }

        val w = scaled.width
        val h = scaled.height
        val pixels = IntArray(w * h)
        scaled.getPixels(pixels, 0, w, 0, 0, w, h)

        val visited = BooleanArray(w * h)
        val queue = ArrayDeque<Int>(w * 2 + h * 2)

        fun isNearWhite(pixel: Int): Boolean {
            val r = (pixel shr 16) and 0xFF
            val g = (pixel shr 8) and 0xFF
            val b = pixel and 0xFF
            val maxC = maxOf(r, g, b)
            val minC = minOf(r, g, b)
            return r >= 224 && g >= 220 && b >= 216 && (maxC - minC) <= 28
        }

        fun enqueue(x: Int, y: Int) {
            val idx = y * w + x
            if (!visited[idx] && isNearWhite(pixels[idx])) {
                visited[idx] = true
                queue.add(idx)
            }
        }

        for (x in 0 until w) {
            enqueue(x, 0)
            enqueue(x, h - 1)
        }
        for (y in 0 until h) {
            enqueue(0, y)
            enqueue(w - 1, y)
        }

        while (queue.isNotEmpty()) {
            val idx = queue.removeFirst()
            pixels[idx] = 0x00000000
            val x = idx % w
            val y = idx / w
            if (x > 0) enqueue(x - 1, y)
            if (x < w - 1) enqueue(x + 1, y)
            if (y > 0) enqueue(x, y - 1)
            if (y < h - 1) enqueue(x, y + 1)
        }

        var minX = w
        var minY = h
        var maxX = 0
        var maxY = 0
        var foundOpaque = false
        val feathered = pixels.clone()
        for (y in 0 until h) {
            for (x in 0 until w) {
                val idx = y * w + x
                val px = pixels[idx]
                if ((px ushr 24) == 0) continue
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                val touchesBg = (x > 0 && visited[idx - 1]) ||
                    (x < w - 1 && visited[idx + 1]) ||
                    (y > 0 && visited[idx - w]) ||
                    (y < h - 1 && visited[idx + w])
                if (touchesBg && r > 195 && g > 190 && b > 185 && (maxOf(r, g, b) - minOf(r, g, b)) <= 36) {
                    feathered[idx] = (0x55 shl 24) or (px and 0x00FFFFFF)
                } else {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                    foundOpaque = true
                }
            }
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(feathered, 0, w, 0, 0, w, h)
        if (!foundOpaque) return out

        val pad = 3
        val cropX = (minX - pad).coerceAtLeast(0)
        val cropY = (minY - pad).coerceAtLeast(0)
        val cropW = (maxX - minX + 1 + pad * 2).coerceAtMost(w - cropX)
        val cropH = (maxY - minY + 1 + pad * 2).coerceAtMost(h - cropY)
        return Bitmap.createBitmap(out, cropX, cropY, cropW, cropH)
    }
}
