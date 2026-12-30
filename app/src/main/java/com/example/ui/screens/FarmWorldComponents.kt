package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AvatarEmote
import com.example.data.model.CropHealthState
import com.example.data.model.FarmLifeCatalog
import com.example.data.model.FarmSeason
import com.example.data.model.FarmTool
import com.example.data.model.FarmWeather
import com.example.data.model.GARDEN_GRID_COLS
import com.example.data.model.GARDEN_GRID_ROWS
import com.example.data.model.GardenAtmosphere
import com.example.data.model.GardenCatalog
import com.example.data.model.GardenClockEngine
import com.example.data.model.GardenDecor
import com.example.data.model.GardenPet
import com.example.data.model.GardenPlot
import com.example.data.model.OfflineRoutine
import com.example.data.model.PetColorVariant
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// Expansive isometric 2.5D shared living world dimensions
val FARM_WORLD_WIDTH: Dp = 960.dp
val FARM_WORLD_HEIGHT: Dp = 820.dp

// Cutaway House bounds (dp)
private const val HOUSE_LEFT = 128f
private const val HOUSE_TOP = 96f
private const val HOUSE_RIGHT = 610f
private const val HOUSE_BOTTOM = 368f

// Cutaway Barn / Hayloft bounds (dp)
private const val BARN_LEFT = 656f
private const val BARN_TOP = 160f
private const val BARN_RIGHT = 898f
private const val BARN_BOTTOM = 372f

// Isometric 6x6 Diamond Farm Field geometry (dp)
private const val ISO_ORIGIN_X = 480f
private const val ISO_ORIGIN_Y = 468f
private const val ISO_TILE_W = 68f
private const val ISO_TILE_H = 38f
private const val ISO_SOIL_DEPTH = 10f

data class FarmActionBurst(
    val id: Long,
    val slotIndex: Int,
    val tool: FarmTool,
    val label: String
)

data class RenderableAvatar(
    val userId: String,
    val displayName: String,
    val avatarId: String,
    val offlineRoutine: OfflineRoutine,
    val posX: Float,
    val posY: Float,
    val facingLeft: Boolean,
    val activeAction: String,
    val emote: String = "",
    val isOnline: Boolean,
    val isSelf: Boolean
)

private data class StaticFixture(
    val id: String,
    val propId: String,
    val centerXdp: Float,
    val baseYdp: Float,
    val widthDp: Float,
    val heightDp: Float,
    val isHouseInterior: Boolean = false,
    val isBarnInterior: Boolean = false,
    val isTreeOrFlora: Boolean = false,
    val emitsLight: Boolean = false,
    val tagLabel: String? = null,
    val onInteract: (() -> Unit)? = null
)

fun isoSlotCenterDp(slotIndex: Int): Pair<Float, Float> {
    val col = slotIndex % GARDEN_GRID_COLS
    val row = slotIndex / GARDEN_GRID_COLS
    val cx = ISO_ORIGIN_X + (col - row) * (ISO_TILE_W * 0.5f)
    val cy = ISO_ORIGIN_Y + (col + row) * (ISO_TILE_H * 0.5f)
    return Pair(cx, cy)
}

fun slotCenterNormalized(slotIndex: Int): Pair<Float, Float> {
    val (cx, cy) = isoSlotCenterDp(slotIndex)
    return Pair(
        (cx / FARM_WORLD_WIDTH.value).coerceIn(0.06f, 0.94f),
        (cy / FARM_WORLD_HEIGHT.value).coerceIn(0.14f, 0.94f)
    )
}

fun hitTestIsoSlot(worldXdp: Float, worldYdp: Float): Int? {
    var bestSlot: Int? = null
    var bestDist = Float.MAX_VALUE
    for (slot in 0 until GARDEN_GRID_COLS * GARDEN_GRID_ROWS) {
        val (cx, cy) = isoSlotCenterDp(slot)
        val dx = abs(worldXdp - cx) / (ISO_TILE_W * 0.52f)
        val dy = abs(worldYdp - cy) / (ISO_TILE_H * 0.56f)
        val metric = dx + dy
        if (metric <= 1.0f && metric < bestDist) {
            bestDist = metric
            bestSlot = slot
        }
    }
    return bestSlot
}

fun detectZoneForNormalized(normX: Float, normY: Float): String {
    val x = normX * FARM_WORLD_WIDTH.value
    val y = normY * FARM_WORLD_HEIGHT.value
    return when {
        x in HOUSE_LEFT..HOUSE_RIGHT && y in HOUSE_TOP..HOUSE_BOTTOM -> "house"
        x in BARN_LEFT..BARN_RIGHT && y in BARN_TOP..BARN_BOTTOM -> "barn"
        else -> "garden"
    }
}

fun isInsideHouseBounds(worldXdp: Float, worldYdp: Float): Boolean {
    return worldXdp in HOUSE_LEFT..HOUSE_RIGHT && worldYdp in (HOUSE_TOP - 40f)..HOUSE_BOTTOM
}

@Composable
fun FarmWorldCanvas(
    atlas: FarmSpriteAtlas?,
    plots: List<GardenPlot>,
    decorItems: List<GardenDecor>,
    avatars: List<RenderableAvatar>,
    pets: List<GardenPet>,
    atmosphere: GardenAtmosphere,
    season: FarmSeason,
    weather: FarmWeather,
    roofOpen: Boolean,
    selectedTool: FarmTool,
    selectedDecorId: String?,
    activeBurst: FarmActionBurst?,
    nowMs: Long,
    onTileTap: (slotIndex: Int, plot: GardenPlot?) -> Unit,
    onGroundWalkTap: (normX: Float, normY: Float, zone: String) -> Unit,
    onToggleRoof: () -> Unit,
    onOpenKitchen: () -> Unit,
    onCozyTvTap: () -> Unit,
    onBedSleepTap: () -> Unit,
    onDecorPlaceTap: (normX: Double, normY: Double, zone: String) -> Unit,
    onDecorSelect: (GardenDecor) -> Unit,
    onDecorDragDelta: (GardenDecor, Float, Float) -> Unit,
    onDecorDragEnd: (GardenDecor) -> Unit,
    onPetTap: (GardenPet) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val worldWpx = with(density) { FARM_WORLD_WIDTH.toPx() }
    val worldHpx = with(density) { FARM_WORLD_HEIGHT.toPx() }

    val infinite = rememberInfiniteTransition(label = "worldAmbient")
    val swayPhase by infinite.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2800, easing = LinearEasing), RepeatMode.Reverse),
        label = "sway"
    )
    val smokeProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Restart),
        label = "smoke"
    )
    val particlePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "particles"
    )
    val critterPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "critters"
    )

    val roofAlpha by animateFloatAsState(
        targetValue = if (roofOpen) 0f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "roofAlpha"
    )
    val roofLiftDp by animateFloatAsState(
        targetValue = if (roofOpen) -46f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "roofLift"
    )

    val plotsBySlot = remember(plots) { plots.associateBy { it.slotIndex.toInt() } }

    // Standard Level-1 House Interior, Barn Fixtures & Perimeter Nature (upgrade-ready!)
    val fixtures = remember(onOpenKitchen, onCozyTvTap, onBedSleepTap) {
        listOf(
            // Perimeter seasonal trees & shrubs
            StaticFixture("t_oak_l", "oak_tree", 64f, 232f, 128f, 146f, isTreeOrFlora = true),
            StaticFixture("t_cyp_l", "cypress_tree", 80f, 396f, 68f, 128f, isTreeOrFlora = true),
            StaticFixture("t_apple_l", "apple_tree", 118f, 594f, 118f, 132f, isTreeOrFlora = true),
            StaticFixture("t_bush_1", "blossom_bush", 214f, 434f, 70f, 66f, isTreeOrFlora = true),
            StaticFixture("t_well", "wishing_well", 818f, 560f, 98f, 108f),
            StaticFixture("t_wheel", "wheelbarrow", 748f, 664f, 84f, 72f),
            StaticFixture("t_oak_r", "oak_tree", 904f, 520f, 124f, 142f, isTreeOrFlora = true),
            StaticFixture("t_cyp_r", "cypress_tree", 906f, 210f, 66f, 122f, isTreeOrFlora = true),
            StaticFixture("t_bush_2", "blossom_bush", 846f, 696f, 74f, 68f, isTreeOrFlora = true),
            StaticFixture("t_apple_b", "apple_tree", 184f, 746f, 112f, 126f, isTreeOrFlora = true),

            // Living Room (front-left) — Fireplace, TV, Sofa with blanket, Coffee table
            StaticFixture("h_fireplace", "fireplace", 190f, 224f, 84f, 92f, isHouseInterior = true, emitsLight = true, tagLabel = "Şömine Sv.1"),
            StaticFixture("h_tv", "tv_stand", 214f, 314f, 76f, 70f, isHouseInterior = true, emitsLight = true, tagLabel = "TV Sv.1", onInteract = onCozyTvTap),
            StaticFixture("h_sofa", "cozy_sofa", 306f, 276f, 96f, 78f, isHouseInterior = true, tagLabel = "Kanepe Sv.1", onInteract = onCozyTvTap),
            StaticFixture("h_coffee", "coffee_table", 276f, 318f, 62f, 50f, isHouseInterior = true),

            // Bedroom (back-center) — Double Bed
            StaticFixture("h_bed", "double_bed", 434f, 214f, 98f, 82f, isHouseInterior = true, tagLabel = "Yatak Sv.1", onInteract = onBedSleepTap),

            // Kitchen (back-right) — Counter / Stove / Sink -> opens Recipes!
            StaticFixture("h_kitchen", "kitchen_counter", 548f, 216f, 90f, 84f, isHouseInterior = true, tagLabel = "Mutfak Sv.1", onInteract = onOpenKitchen),

            // Bathroom / Toilet (front-right) — Bathtub + Toilet
            StaticFixture("h_bath", "bathtub", 520f, 326f, 84f, 68f, isHouseInterior = true, tagLabel = "Banyo Sv.1"),
            StaticFixture("h_wc", "toilet", 576f, 304f, 50f, 62f, isHouseInterior = true),

            // Barn / Hayloft fixtures (right paddock)
            StaticFixture("b_hay1", "hay_bale", 714f, 268f, 78f, 66f, isBarnInterior = true),
            StaticFixture("b_hay2", "hay_bale", 826f, 272f, 72f, 62f, isBarnInterior = true),
            StaticFixture("b_trough", "water_trough", 796f, 356f, 82f, 54f, isBarnInterior = true)
        )
    }

    val seasonFoliageFilter = remember(season) {
        when (season) {
            FarmSeason.AUTUMN -> ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
                1.18f, 0.22f, 0f, 0f, 14f,
                0.10f, 0.72f, 0f, 0f, -6f,
                0f, 0f, 0.42f, 0f, -10f,
                0f, 0f, 0f, 1f, 0f
            )))
            FarmSeason.WINTER -> ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
                0.86f, 0.08f, 0.14f, 0f, 20f,
                0.08f, 0.90f, 0.12f, 0f, 22f,
                0.08f, 0.12f, 1.05f, 0f, 32f,
                0f, 0f, 0f, 1f, 0f
            )))
            else -> null
        }
    }

    Box(
        modifier = modifier
            .size(FARM_WORLD_WIDTH, FARM_WORLD_HEIGHT)
            .pointerInput(selectedTool, roofOpen, plots) {
                detectTapGestures { offset ->
                    val wx = offset.x / density.density
                    val wy = offset.y / density.density
                    val nx = (offset.x / size.width).coerceIn(0.04f, 0.96f)
                    val ny = (offset.y / size.height).coerceIn(0.08f, 0.96f)
                    val zone = detectZoneForNormalized(nx, ny)

                    // Decor mode places freely anywhere (garden, house, or barn!)
                    if (selectedTool == FarmTool.DECOR) {
                        onDecorPlaceTap(nx.toDouble(), ny.toDouble(), zone)
                        return@detectTapGestures
                    }

                    // Tapping closed house roof opens cutaway interior immediately
                    if (!roofOpen && isInsideHouseBounds(wx, wy)) {
                        onToggleRoof()
                        return@detectTapGestures
                    }

                    // Exact diamond hit test for the 6x6 raised isometric farm field
                    val hitSlot = hitTestIsoSlot(wx, wy)
                    if (hitSlot != null) {
                        onTileTap(hitSlot, plotsBySlot[hitSlot])
                        return@detectTapGestures
                    }

                    // Empty ground / room floor -> walk avatar smoothly right there!
                    onGroundWalkTap(nx, ny, zone)
                }
            }
    ) {
        // 1. Seasonal Meadow Ground, Stepping Stones, Cutaway House Floorplan & Barn Straw Floor
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Seasonal lush meadow gradient
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(season.meadowTop, season.meadowMid, season.meadowBottom)
                )
            )

            // Soft diagonal grass texture strips for isometric flow
            val stripeW = 54.dp.toPx()
            for (i in -8..20) {
                val x0 = i * stripeW * 1.4f
                drawLine(
                    color = Color(0x0DFFFFFF),
                    start = Offset(x0, 0f),
                    end = Offset(x0 - size.height * 0.5f, size.height),
                    strokeWidth = stripeW * 0.45f
                )
            }

            // Soft dirt courtyard & stepping stones connecting cottage door, barn & farm field
            drawOval(
                color = if (season == FarmSeason.WINTER) Color(0xFFDCE5EA) else Color(0xFFDCC9A5).copy(alpha = 0.72f),
                topLeft = Offset(300.dp.toPx(), 352.dp.toPx()),
                size = Size(220.dp.toPx(), 96.dp.toPx())
            )
            val stones = listOf(
                Offset(396f, 386f), Offset(418f, 408f), Offset(442f, 428f),
                Offset(540f, 378f), Offset(590f, 366f), Offset(640f, 356f)
            )
            stones.forEach { st ->
                drawOval(
                    color = Color(0xFFAFA28E),
                    topLeft = Offset((st.x - 16f).dp.toPx(), (st.y - 7f).dp.toPx()),
                    size = Size(32.dp.toPx(), 14.dp.toPx())
                )
                drawOval(
                    color = Color(0xFFEDE4D2),
                    topLeft = Offset((st.x - 13f).dp.toPx(), (st.y - 6f).dp.toPx()),
                    size = Size(26.dp.toPx(), 10.dp.toPx())
                )
            }

            // --- Cutaway Farmhouse Interior Floors & Walls ---
            val hL = HOUSE_LEFT.dp.toPx()
            val hT = HOUSE_TOP.dp.toPx()
            val hW = (HOUSE_RIGHT - HOUSE_LEFT).dp.toPx()
            val hH = (HOUSE_BOTTOM - HOUSE_TOP).dp.toPx()

            // Outer stone foundation drop shadow
            drawRoundRect(
                color = Color(0x452A1E14),
                topLeft = Offset(hL - 8.dp.toPx(), hT + 14.dp.toPx()),
                size = Size(hW + 16.dp.toPx(), hH + 6.dp.toPx()),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
            )
            // Base warm oak wood plank floor (Living + Bedroom + Kitchen)
            drawRoundRect(
                color = Color(0xFFC8A072),
                topLeft = Offset(hL, hT),
                size = Size(hW, hH),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
            )
            // Wood plank grain lines
            var plankY = hT + 16.dp.toPx()
            while (plankY < hT + hH) {
                drawLine(
                    color = Color(0x386B4624),
                    start = Offset(hL + 4.dp.toPx(), plankY),
                    end = Offset(hL + hW - 4.dp.toPx(), plankY),
                    strokeWidth = 1.4.dp.toPx()
                )
                plankY += 16.dp.toPx()
            }

            // Kitchen stone tile floor (back-right quadrant)
            val kLeft = 486.dp.toPx()
            val kTop = hT + 20.dp.toPx()
            val kW = (HOUSE_RIGHT - 486f).dp.toPx()
            val kH = 128.dp.toPx()
            drawRect(color = Color(0xFFE5DAC8), topLeft = Offset(kLeft, kTop), size = Size(kW, kH))

            // Bathroom checkered ceramic floor (front-right quadrant)
            val bLeft = 468.dp.toPx()
            val bTop = 250.dp.toPx()
            val tileSz = 20.dp.toPx()
            for (r in 0..5) {
                for (c in 0..6) {
                    val tx = bLeft + c * tileSz
                    val ty = bTop + r * tileSz
                    if (tx + tileSz <= hL + hW && ty + tileSz <= hT + hH) {
                        drawRect(
                            color = if ((r + c) % 2 == 0) Color(0xFFEAF1F0) else Color(0xFFB7CFD0),
                            topLeft = Offset(tx, ty),
                            size = Size(tileSz, tileSz)
                        )
                    }
                }
            }

            // Cozy woven rug in living room
            drawRoundRect(
                color = Color(0xFFB86E58).copy(alpha = 0.72f),
                topLeft = Offset(208.dp.toPx(), 238.dp.toPx()),
                size = Size(148.dp.toPx(), 96.dp.toPx()),
                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
            )
            drawRoundRect(
                color = Color(0xFFF4E4CA).copy(alpha = 0.65f),
                topLeft = Offset(218.dp.toPx(), 248.dp.toPx()),
                size = Size(128.dp.toPx(), 76.dp.toPx()),
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                style = Stroke(width = 2.dp.toPx())
            )

            // Back cutaway plaster walls (Sims-style elevated back wall)
            val wallH = 38.dp.toPx()
            drawRect(
                color = Color(0xFFF1E6D2),
                topLeft = Offset(hL, hT - wallH * 0.45f),
                size = Size(hW, wallH)
            )
            drawRect(
                color = Color(0xFF7B573C),
                topLeft = Offset(hL, hT - wallH * 0.45f),
                size = Size(hW, 6.dp.toPx())
            )
            // Back windows
            listOf(212f, 344f, 524f).forEach { wx ->
                drawRoundRect(
                    color = if (atmosphere.isNightVisual) Color(0xFF283E5C) else Color(0xFF9ACBE0),
                    topLeft = Offset(wx.dp.toPx(), hT - 6.dp.toPx()),
                    size = Size(44.dp.toPx(), 24.dp.toPx()),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
                drawRoundRect(
                    color = Color(0xFF6B4E35),
                    topLeft = Offset(wx.dp.toPx(), hT - 6.dp.toPx()),
                    size = Size(44.dp.toPx(), 24.dp.toPx()),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            // Room partition cutaway walls with open doorways
            val wallStroke = 6.dp.toPx()
            val wallCol = Color(0xFF74563D)
            // Divider between Living & Bedroom
            drawLine(wallCol, Offset(368.dp.toPx(), hT), Offset(368.dp.toPx(), 218.dp.toPx()), strokeWidth = wallStroke)
            // Divider between Bedroom & Kitchen
            drawLine(wallCol, Offset(486.dp.toPx(), hT), Offset(486.dp.toPx(), 212.dp.toPx()), strokeWidth = wallStroke)
            // Divider above Bathroom
            drawLine(wallCol, Offset(468.dp.toPx(), 248.dp.toPx()), Offset(536.dp.toPx(), 248.dp.toPx()), strokeWidth = wallStroke)
            // Outer cutaway wall rim
            drawRoundRect(
                color = wallCol,
                topLeft = Offset(hL, hT),
                size = Size(hW, hH),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                style = Stroke(width = 7.dp.toPx())
            )
            // Front porch entrance step gap indicator
            drawRect(
                color = Color(0xFFD5BE96),
                topLeft = Offset(374.dp.toPx(), hT + hH - 6.dp.toPx()),
                size = Size(58.dp.toPx(), 12.dp.toPx())
            )

            // --- Barn / Hayloft Floor & Timber Stalls ---
            val bL = BARN_LEFT.dp.toPx()
            val bT = BARN_TOP.dp.toPx()
            val bW = (BARN_RIGHT - BARN_LEFT).dp.toPx()
            val bH = (BARN_BOTTOM - BARN_TOP).dp.toPx()
            drawRoundRect(
                color = Color(0x402C1E14),
                topLeft = Offset(bL - 5.dp.toPx(), bT + 12.dp.toPx()),
                size = Size(bW + 10.dp.toPx(), bH + 6.dp.toPx()),
                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
            )
            drawRoundRect(
                color = Color(0xFFA9834C),
                topLeft = Offset(bL, bT),
                size = Size(bW, bH),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
            )
            // Straw flecks inside barn
            for (i in 0..24) {
                val sx = bL + ((i * 53) % 210 + 16).dp.toPx()
                val sy = bT + ((i * 37) % 180 + 18).dp.toPx()
                drawLine(
                    color = Color(0x88F0D176),
                    start = Offset(sx, sy),
                    end = Offset(sx + 10.dp.toPx(), sy + 3.dp.toPx()),
                    strokeWidth = 2.dp.toPx()
                )
            }
            // Barn outer red-brown timber frame
            drawRoundRect(
                color = Color(0xFF8C4131),
                topLeft = Offset(bL, bT),
                size = Size(bW, bH),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                style = Stroke(width = 7.dp.toPx())
            )
            // Barn open door facing courtyard
            drawRect(
                color = Color(0xFFD5BE96),
                topLeft = Offset(bL - 4.dp.toPx(), bT + bH * 0.45f),
                size = Size(12.dp.toPx(), 56.dp.toPx())
            )

            // Seasonal autumn fallen leaves scattered on meadow
            if (season == FarmSeason.AUTUMN) {
                val leafCoords = listOf(
                    Offset(318f, 442f), Offset(352f, 476f), Offset(286f, 512f),
                    Offset(620f, 434f), Offset(680f, 466f), Offset(390f, 690f),
                    Offset(560f, 680f), Offset(240f, 640f), Offset(720f, 590f)
                )
                leafCoords.forEachIndexed { i, lp ->
                    drawOval(
                        color = if (i % 2 == 0) Color(0xFFD16D28) else Color(0xFFE0A938),
                        topLeft = Offset(lp.x.dp.toPx(), lp.y.dp.toPx()),
                        size = Size(11.dp.toPx(), 6.dp.toPx())
                    )
                }
            }

            // Wooden raised perimeter border around the 6x6 angled diamond field
            val topPt = isoSlotCenterDp(0)
            val rightPt = isoSlotCenterDp(GARDEN_GRID_COLS - 1)
            val bottomPt = isoSlotCenterDp(GARDEN_GRID_COLS * GARDEN_GRID_ROWS - 1)
            val leftPt = isoSlotCenterDp((GARDEN_GRID_ROWS - 1) * GARDEN_GRID_COLS)
            val padX = 46f
            val padY = 26f
            val bedPath = Path().apply {
                moveTo(topPt.first.dp.toPx(), (topPt.second - padY).dp.toPx())
                lineTo((rightPt.first + padX).dp.toPx(), rightPt.second.dp.toPx())
                lineTo(bottomPt.first.dp.toPx(), (bottomPt.second + padY).dp.toPx())
                lineTo((leftPt.first - padX).dp.toPx(), leftPt.second.dp.toPx())
                close()
            }
            drawPath(path = bedPath, color = Color(0x553C2A18), style = Stroke(width = 16.dp.toPx()))
            drawPath(path = bedPath, color = Color(0xFF7B5C3B).copy(alpha = 0.72f), style = Stroke(width = 9.dp.toPx()))
        }

        // Room Labels (only visible when roof is opened)
        if (roofOpen) {
            RoomLabelTag("Oturma Odası", 242.dp, 114.dp)
            RoomLabelTag("Yatak Odası", 422.dp, 114.dp)
            RoomLabelTag("Mutfak", 538.dp, 114.dp)
            RoomLabelTag("Banyo & WC", 532.dp, 350.dp)
            RoomLabelTag("Ahır & Samanlık", 760.dp, 174.dp)
        }

        // 2. Angled Diamond Isometric 6x6 Farm Plot Grid (Beveled 3D Soil + Realistic Crops!)
        for (row in 0 until GARDEN_GRID_ROWS) {
            for (col in 0 until GARDEN_GRID_COLS) {
                val slotIndex = row * GARDEN_GRID_COLS + col
                val plot = plotsBySlot[slotIndex]
                val (cx, cy) = isoSlotCenterDp(slotIndex)
                IsoFarmTile(
                    plot = plot,
                    atlas = atlas,
                    season = season,
                    isRaining = weather.isRainy,
                    selectedTool = selectedTool,
                    swayDeg = swayPhase * 2.1f,
                    nowMs = nowMs,
                    burst = activeBurst?.takeIf { it.slotIndex == slotIndex },
                    modifier = Modifier
                        .offset(
                            x = (cx - ISO_TILE_W * 0.5f).dp,
                            y = (cy - ISO_TILE_H * 0.5f - 44f).dp
                        )
                        .size(width = ISO_TILE_W.dp, height = (ISO_TILE_H + 56f).dp)
                )
            }
        }

        // 3. Y-Sorted Living Entities Layer (Trees, House Furniture, Barn Props, Sims Decor, Pets, Avatars!)
        val sortables = mutableListOf<Pair<Float, @Composable () -> Unit>>()

        // 3a. Static fixtures (trees always shown; interior furniture visible when roofOpen!)
        fixtures.forEach { fx ->
            if (fx.isHouseInterior && !roofOpen) return@forEach
            val sortKey = fx.baseYdp
            sortables.add(sortKey to {
                val bmp = atlas?.resolveProp(fx.propId)
                val filter = if (fx.isTreeOrFlora) seasonFoliageFilter else null
                Box(
                    modifier = Modifier
                        .offset(
                            x = (fx.centerXdp - fx.widthDp * 0.5f).dp,
                            y = (fx.baseYdp - fx.heightDp).dp
                        )
                        .size(width = fx.widthDp.dp, height = fx.heightDp.dp)
                        .then(
                            if (fx.onInteract != null && selectedTool != FarmTool.DECOR) {
                                Modifier.clickable(onClick = fx.onInteract)
                            } else Modifier
                        ),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    // Warm glow halos for fireplace / TV at night or dusk
                    if (fx.emitsLight && (atmosphere.lightGlowStrength > 0.08f || fx.propId == "fireplace")) {
                        val glowColor = if (fx.propId == "tv_stand") Color(0xFF72B6FF) else Color(0xFFFFBC52)
                        val glowAlpha = if (fx.propId == "fireplace") (0.35f + atmosphere.lightGlowStrength * 0.35f) else atmosphere.lightGlowStrength * 0.52f
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(glowColor.copy(alpha = glowAlpha), Color.Transparent)
                                ),
                                radius = size.width * 0.85f,
                                center = Offset(size.width * 0.5f, size.height * 0.62f)
                            )
                        }
                    }
                    // Contact shadow
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawOval(
                            color = Color.Black.copy(alpha = 0.22f),
                            topLeft = Offset(size.width * 0.16f, size.height * 0.84f),
                            size = Size(size.width * 0.68f, size.height * 0.16f)
                        )
                    }
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = fx.tagLabel ?: fx.propId,
                            contentScale = ContentScale.Fit,
                            colorFilter = filter,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    if (fx.tagLabel != null && fx.onInteract != null && selectedTool != FarmTool.DECOR) {
                        Surface(
                            color = Color(0xB8211B15),
                            shape = RoundedCornerShape(50.dp),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .offset(y = (-6).dp)
                        ) {
                            Text(
                                text = fx.tagLabel,
                                color = Color(0xFFFDF8EE),
                                fontSize = 9.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            })
        }

        // 3b. User-Placed Free Sims Decor (draggable, rotatable, scalable, flipX, layerOrder!)
        decorItems.forEach { decor ->
            if (decor.zone == "house" && !roofOpen) return@forEach
            val prop = FarmLifeCatalog.propById(decor.accessoryId)
            val isSelected = selectedDecorId == decor.id
            val baseYdp = (decor.posY * FARM_WORLD_HEIGHT.value).toFloat()
            val sortKey = baseYdp + (decor.layerOrder * 45f)
            sortables.add(sortKey to {
                val bmp = atlas?.resolveProp(decor.accessoryId)
                val sizeDp = (prop.baseSizeDp * decor.scale.toFloat().coerceIn(0.5f, 2.0f)).dp
                val px = (decor.posX * worldWpx).roundToInt()
                val py = (decor.posY * worldHpx).roundToInt()
                val sizePx = with(density) { sizeDp.roundToPx() }
                val filter = if (prop.category == "nature") seasonFoliageFilter else null

                Box(
                    modifier = Modifier
                        .offset { IntOffset(px - sizePx / 2, py - sizePx + 10) }
                        .size(sizeDp)
                        .graphicsLayer {
                            rotationZ = decor.rotationDeg.toFloat()
                            scaleX = if (decor.flipX) -1f else 1f
                        }
                        .then(
                            if (isSelected) {
                                Modifier
                                    .border(2.5.dp, Color(0xFFFFD86B), RoundedCornerShape(14.dp))
                                    .background(Color(0x22FFD86B), RoundedCornerShape(14.dp))
                            } else Modifier
                        )
                        .pointerInput(decor.id, selectedTool) {
                            detectTapGestures { onDecorSelect(decor) }
                        }
                        .pointerInput(decor.id, isSelected) {
                            if (isSelected) {
                                detectDragGestures(
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        onDecorDragDelta(decor, dragAmount.x / worldWpx, dragAmount.y / worldHpx)
                                    },
                                    onDragEnd = { onDecorDragEnd(decor) }
                                )
                            }
                        },
                    contentAlignment = Alignment.BottomCenter
                ) {
                    if (prop.emitsLightAtNight && atmosphere.lightGlowStrength > 0.08f) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(
                                        Color(0xFFFFD56E).copy(alpha = 0.58f * atmosphere.lightGlowStrength),
                                        Color.Transparent
                                    )
                                ),
                                radius = size.width * 0.78f,
                                center = Offset(size.width * 0.5f, size.height * 0.42f)
                            )
                        }
                    }
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = prop.name,
                            contentScale = ContentScale.Fit,
                            colorFilter = filter,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            })
        }

        // 3c. Shared Pets (Horse, Dog, Cat with coat color variants & gentle roam!)
        pets.forEachIndexed { idx, pet ->
            if (pet.zone == "house" && !roofOpen) return@forEachIndexed
            val roamOffset = sin(critterPhase * PI * 2 + idx * 1.7).toFloat() * 0.018f
            val pxNorm = (pet.posX.toFloat() + roamOffset).coerceIn(0.08f, 0.92f)
            val pyNorm = pet.posY.toFloat().coerceIn(0.18f, 0.94f)
            val sortKey = pyNorm * FARM_WORLD_HEIGHT.value
            sortables.add(sortKey to {
                FarmPetSprite(
                    pet = pet,
                    bitmap = atlas?.pets?.get(pet.species),
                    posXNorm = pxNorm,
                    posYNorm = pyNorm,
                    facingLeft = roamOffset < 0f,
                    worldWpx = worldWpx,
                    worldHpx = worldHpx,
                    bobPhase = swayPhase,
                    onClick = { onPetTap(pet) }
                )
            })
        }

        // 3d. Live Sanalika-Style Avatars (Self + Friend!)
        avatars.forEach { avatar ->
            if (detectZoneForNormalized(avatar.posX, avatar.posY) == "house" && !roofOpen) return@forEach
            val sortKey = avatar.posY * FARM_WORLD_HEIGHT.value + 6f
            sortables.add(sortKey to {
                FarmAvatarSprite(
                    avatar = avatar,
                    avatarBitmap = atlas?.avatars?.get(avatar.avatarId),
                    worldWpx = worldWpx,
                    worldHpx = worldHpx,
                    bobPhase = swayPhase
                )
            })
        }

        // Render everything in true back-to-front Y depth order!
        sortables.sortedBy { it.first }.forEach { (_, drawItem) -> drawItem() }

        // 4. Cutaway Terracotta Roof Layer (glides up & fades smoothly when opened!)
        if (roofAlpha > 0.02f) {
            Box(
                modifier = Modifier
                    .offset(x = (HOUSE_LEFT - 14f).dp, y = (HOUSE_TOP - 54f + roofLiftDp).dp)
                    .size(width = (HOUSE_RIGHT - HOUSE_LEFT + 28f).dp, height = (HOUSE_BOTTOM - HOUSE_TOP + 62f).dp)
                    .alpha(roofAlpha)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Warm pitched terracotta roof
                    val roofPath = Path().apply {
                        moveTo(size.width * 0.04f, size.height * 0.50f)
                        lineTo(size.width * 0.50f, size.height * 0.06f)
                        lineTo(size.width * 0.96f, size.height * 0.50f)
                        lineTo(size.width * 0.92f, size.height * 0.88f)
                        lineTo(size.width * 0.08f, size.height * 0.88f)
                        close()
                    }
                    drawPath(
                        path = roofPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFFC26444), Color(0xFF9F4B30))
                        )
                    )
                    drawPath(path = roofPath, color = Color(0xFF6B2E1B), style = Stroke(width = 4.dp.toPx()))

                    // Roof tile shingle ridges
                    for (i in 1..6) {
                        val y = size.height * (0.20f + i * 0.095f)
                        drawLine(
                            color = Color(0x453B190D),
                            start = Offset(size.width * 0.14f, y),
                            end = Offset(size.width * 0.86f, y),
                            strokeWidth = 2.dp.toPx()
                        )
                    }
                    // Ridge beam
                    drawLine(
                        color = Color(0xFF6E3522),
                        start = Offset(size.width * 0.18f, size.height * 0.44f),
                        end = Offset(size.width * 0.82f, size.height * 0.44f),
                        strokeWidth = 7.dp.toPx()
                    )
                    // Stone chimney
                    drawRect(
                        color = Color(0xFF8C7B6B),
                        topLeft = Offset(size.width * 0.18f, size.height * 0.12f),
                        size = Size(32.dp.toPx(), 42.dp.toPx())
                    )
                    // Cozy chimney smoke wisps
                    repeat(3) { i ->
                        val t = (smokeProgress + i * 0.33f) % 1f
                        drawCircle(
                            color = Color.White.copy(alpha = (1f - t) * 0.45f),
                            radius = (6f + t * 14f).dp.toPx(),
                            center = Offset(
                                size.width * 0.21f + sin(t * PI * 2).toFloat() * 8.dp.toPx() + t * 12.dp.toPx(),
                                size.height * 0.12f - t * 44.dp.toPx()
                            )
                        )
                    }
                    // Glowing front doorway arch hint
                    drawRoundRect(
                        color = Color(0xFFFFD87A).copy(alpha = 0.35f + atmosphere.lightGlowStrength * 0.45f),
                        topLeft = Offset(size.width * 0.48f, size.height * 0.62f),
                        size = Size(48.dp.toPx(), 54.dp.toPx()),
                        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                    )
                }

                // Clear tap prompt pill over the closed cottage roof
                Surface(
                    color = Color(0xDD272018),
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset(y = 26.dp)
                ) {
                    Text(
                        text = "Çatıyı Aç & Eve Gir",
                        color = Color(0xFFFFF4DC),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // 5. Real-Time Weather, Seasonal Particles, Butterflies, Birds & 6-Hour Atmosphere Overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Seasonal ambient tint + weather tint + 6-hour day/night overlay
            drawRect(color = season.ambientTint)
            drawRect(color = weather.overlayTint)
            drawRect(color = atmosphere.overlayColor)

            // Rain streaks (auto-waters crops!)
            if (weather.isRainy) {
                val dropCount = if (weather == FarmWeather.STORM || weather == FarmWeather.HEAVY_RAIN) 58 else 36
                for (i in 0 until dropCount) {
                    val rx = ((i * 67 + particlePhase * 240f) % size.width)
                    val ry = ((i * 89 + particlePhase * size.height) % size.height)
                    drawLine(
                        color = Color(0x88CBE6FF),
                        start = Offset(rx, ry),
                        end = Offset(rx - 8.dp.toPx(), ry + 18.dp.toPx()),
                        strokeWidth = 1.7.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            // Snowflakes (winter or snowy weather)
            if (weather == FarmWeather.SNOW || season == FarmSeason.WINTER) {
                for (i in 0 until 40) {
                    val sx = ((i * 79 + sin(particlePhase * PI * 2 + i).toFloat() * 24f) % size.width + size.width) % size.width
                    val sy = ((i * 53 + particlePhase * size.height) % size.height)
                    drawCircle(
                        color = Color.White.copy(alpha = 0.72f),
                        radius = (2.2f + (i % 3) * 0.9f).dp.toPx(),
                        center = Offset(sx, sy)
                    )
                }
            }

            // Drifting fluttering butterflies (Spring/Summer daytime)
            if (!atmosphere.isNightVisual && season != FarmSeason.WINTER && !weather.isRainy) {
                listOf(
                    Triple(0.28f, 0.56f, Color(0xFFFFD86B)),
                    Triple(0.68f, 0.58f, Color(0xFFFFAEC9)),
                    Triple(0.54f, 0.74f, Color(0xFFADE5FF))
                ).forEachIndexed { idx, (bx, by, c) ->
                    val cx = size.width * bx + sin(critterPhase * PI * 2 + idx).toFloat() * 44.dp.toPx()
                    val cy = size.height * by + cos(critterPhase * PI * 4 + idx).toFloat() * 18.dp.toPx()
                    val wing = 4.dp.toPx() + abs(sin(particlePhase * PI * 6 + idx)).toFloat() * 3.dp.toPx()
                    drawOval(color = c, topLeft = Offset(cx - wing, cy - 3.dp.toPx()), size = Size(wing, 6.dp.toPx()))
                    drawOval(color = c, topLeft = Offset(cx, cy - 3.dp.toPx()), size = Size(wing, 6.dp.toPx()))
                }
            }

            // Tiny gliding silhouette birds
            if (!atmosphere.isNightVisual) {
                repeat(3) { i ->
                    val bx = ((critterPhase * size.width + i * 280.dp.toPx()) % (size.width + 60.dp.toPx())) - 30.dp.toPx()
                    val by = (58 + i * 36).dp.toPx() + sin(critterPhase * PI * 4 + i).toFloat() * 10.dp.toPx()
                    val flap = sin(particlePhase * PI * 8 + i).toFloat() * 5.dp.toPx()
                    drawLine(Color(0x88322C24), Offset(bx - 8.dp.toPx(), by - flap), Offset(bx, by), strokeWidth = 1.6.dp.toPx())
                    drawLine(Color(0x88322C24), Offset(bx, by), Offset(bx + 8.dp.toPx(), by - flap), strokeWidth = 1.6.dp.toPx())
                }
            }

            // Fireflies at dusk/night
            if (atmosphere.lightGlowStrength > 0.35f) {
                listOf(
                    Offset(size.width * 0.24f, size.height * 0.56f),
                    Offset(size.width * 0.72f, size.height * 0.58f),
                    Offset(size.width * 0.42f, size.height * 0.80f),
                    Offset(size.width * 0.62f, size.height * 0.46f),
                    Offset(size.width * 0.86f, size.height * 0.44f)
                ).forEachIndexed { idx, base ->
                    val dx = sin(swayPhase * PI + idx).toFloat() * 14.dp.toPx()
                    val dy = cos(swayPhase * PI * 0.8 + idx).toFloat() * 10.dp.toPx()
                    val a = (0.35f + abs(sin(particlePhase * PI * 2 + idx)).toFloat() * 0.55f) * atmosphere.lightGlowStrength
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color(0xFFFFEA8A).copy(alpha = a), Color.Transparent)),
                        radius = 10.dp.toPx(),
                        center = base + Offset(dx, dy)
                    )
                }
            }
        }
    }
}

@Composable
private fun RoomLabelTag(label: String, x: Dp, y: Dp) {
    Surface(
        color = Color(0x9A211C16),
        shape = RoundedCornerShape(50.dp),
        modifier = Modifier.offset(x = x, y = y)
    ) {
        Text(
            text = label,
            color = Color(0xFFFFF6E4),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun IsoFarmTile(
    plot: GardenPlot?,
    atlas: FarmSpriteAtlas?,
    season: FarmSeason,
    isRaining: Boolean,
    selectedTool: FarmTool,
    swayDeg: Float,
    nowMs: Long,
    burst: FarmActionBurst?,
    modifier: Modifier = Modifier
) {
    val hasPlant = plot != null && plot.species.isNotBlank()
    val health = if (hasPlant && plot != null) GardenClockEngine.evaluatePlotHealth(plot, nowMs) else null
    val isWet = isRaining || (plot?.hydration ?: 0L) >= 55L

    val topColor = when (plot?.soilState) {
        "fertile" -> if (isWet) Color(0xFF422A19) else Color(0xFF563923)
        "tilled" -> if (isWet) Color(0xFF5E412A) else Color(0xFF7D583B)
        else -> when (season) {
            FarmSeason.WINTER -> Color(0xFFB9C9CE).copy(alpha = 0.72f)
            FarmSeason.AUTUMN -> Color(0xFF9C9154).copy(alpha = 0.70f)
            else -> Color(0xFF81B05D).copy(alpha = 0.65f)
        }
    }
    val edgeColor = when {
        hasPlant && health?.state == CropHealthState.WITHERED -> Color(0xFF9E4229)
        hasPlant && health?.state == CropHealthState.CRITICAL -> Color(0xFFD6723B)
        hasPlant && (plot?.stage ?: 0L) >= 3L -> Color(0xFFFFD86B)
        plot?.soilState == "fertile" -> Color(0xFFC59B52)
        selectedTool == FarmTool.PICKAXE -> Color.White.copy(alpha = 0.75f)
        else -> Color(0x553B2D1F)
    }
    val pulse by animateFloatAsState(
        targetValue = if (burst != null) 1.08f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "isoBurst"
    )

    Box(modifier = modifier.scale(pulse), contentAlignment = Alignment.BottomCenter) {
        // Beveled 3D isometric diamond soil tile
        Canvas(
            modifier = Modifier
                .size(width = ISO_TILE_W.dp, height = (ISO_TILE_H + ISO_SOIL_DEPTH).dp)
        ) {
            val w = size.width
            val h = ISO_TILE_H.dp.toPx()
            val d = if (plot != null) ISO_SOIL_DEPTH.dp.toPx() else 3.dp.toPx()
            val top = Offset(w * 0.5f, 0f)
            val right = Offset(w, h * 0.5f)
            val bottom = Offset(w * 0.5f, h)
            val left = Offset(0f, h * 0.5f)

            val diamond = Path().apply {
                moveTo(top.x, top.y); lineTo(right.x, right.y)
                lineTo(bottom.x, bottom.y); lineTo(left.x, left.y); close()
            }
            if (plot != null) {
                val leftFace = Path().apply {
                    moveTo(left.x, left.y); lineTo(bottom.x, bottom.y)
                    lineTo(bottom.x, bottom.y + d); lineTo(left.x, left.y + d); close()
                }
                val rightFace = Path().apply {
                    moveTo(bottom.x, bottom.y); lineTo(right.x, right.y)
                    lineTo(right.x, right.y + d); lineTo(bottom.x, bottom.y + d); close()
                }
                drawPath(leftFace, Color(0xFF472F1E))
                drawPath(rightFace, Color(0xFF332013))
            }
            drawPath(diamond, topColor)
            drawPath(diamond, edgeColor, style = Stroke(width = if (hasPlant && (plot?.stage ?: 0L) >= 3L) 2.2.dp.toPx() else 1.2.dp.toPx()))

            // Realistic diagonal soil furrow lines
            if (plot?.soilState == "tilled" || plot?.soilState == "fertile") {
                listOf(0.28f, 0.50f, 0.72f).forEach { f ->
                    drawLine(
                        color = Color.Black.copy(alpha = if (plot.soilState == "fertile") 0.30f else 0.20f),
                        start = Offset(w * (0.18f + f * 0.30f), h * (0.50f - f * 0.28f + 0.14f)),
                        end = Offset(w * (0.50f + f * 0.30f), h * (0.86f - f * 0.28f)),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }
        }

        // Lush upright isometric crop growing right out of the diamond soil!
        if (hasPlant && plot != null && health != null) {
            val cropBmp = atlas?.crops?.get(plot.species)
            val stageScale = when (plot.stage.toInt()) {
                0 -> 0.40f
                1 -> 0.62f
                2 -> 0.84f
                else -> 1.06f
            }
            val filter = rememberSaturationFilter(health.state.saturation)
            Box(
                modifier = Modifier
                    .padding(bottom = (ISO_TILE_H * 0.42f).dp)
                    .size(64.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                if (plot.stage == 0L) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawOval(
                            color = Color(0xFF422C1C),
                            topLeft = Offset(size.width * 0.28f, size.height * 0.72f),
                            size = Size(size.width * 0.44f, size.height * 0.22f)
                        )
                        listOf(0.40f, 0.50f, 0.60f).forEach { x ->
                            drawCircle(
                                color = if (health.state == CropHealthState.WITHERED) Color(0xFF6B5B4A) else Color(0xFFE0C88B),
                                radius = 2.6.dp.toPx(),
                                center = Offset(size.width * x, size.height * 0.80f)
                            )
                        }
                    }
                } else if (cropBmp != null) {
                    Image(
                        bitmap = cropBmp,
                        contentDescription = GardenCatalog.plantById(plot.species).name,
                        contentScale = ContentScale.Fit,
                        colorFilter = filter,
                        modifier = Modifier
                            .fillMaxSize()
                            .scale(stageScale)
                            .graphicsLayer {
                                rotationZ = if (health.state == CropHealthState.FRESH) swayDeg else health.state.wiltDegrees
                                transformOrigin = TransformOrigin(0.5f, 0.94f)
                            }
                    )
                }

                // Compact status badge
                when {
                    health.state == CropHealthState.WITHERED -> {
                        TileBadge(Color(0xFF8C3B28), Modifier.align(Alignment.TopEnd)) {
                            Icon(Icons.Rounded.WarningAmber, "Kurudu", tint = Color.White, modifier = Modifier.size(11.dp))
                        }
                    }
                    health.state == CropHealthState.CRITICAL || health.state == CropHealthState.FADING -> {
                        TileBadge(Color(0xFFC9802B), Modifier.align(Alignment.TopEnd)) {
                            Icon(Icons.Rounded.WaterDrop, "Sulama gerekli", tint = Color.White, modifier = Modifier.size(11.dp))
                        }
                    }
                    plot.stage >= 3L -> {
                        TileBadge(Color(0xFFE5B53B), Modifier.align(Alignment.TopEnd)) {
                            Icon(Icons.Rounded.AutoAwesome, "Hasata hazır", tint = Color(0xFF2D2109), modifier = Modifier.size(11.dp))
                        }
                    }
                }
            }
        }

        burst?.let { b ->
            Surface(
                color = Color(0xDD1F2620),
                shape = RoundedCornerShape(50.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-6).dp)
            ) {
                Text(b.label, color = Color.White, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
            }
        }
    }
}

@Composable
private fun FarmPetSprite(
    pet: GardenPet,
    bitmap: ImageBitmap?,
    posXNorm: Float,
    posYNorm: Float,
    facingLeft: Boolean,
    worldWpx: Float,
    worldHpx: Float,
    bobPhase: Float,
    onClick: () -> Unit
) {
    val color = FarmLifeCatalog.petColorById(pet.species, pet.colorVariant)
    val tintFilter = rememberPetColorFilter(color)
    val density = LocalDensity.current
    val sizeDp = when (pet.species) {
        "horse" -> 86.dp
        "dog" -> 58.dp
        else -> 48.dp
    }
    val sizePx = with(density) { sizeDp.roundToPx() }
    val px = (posXNorm * worldWpx).roundToInt()
    val py = (posYNorm * worldHpx).roundToInt()

    Column(
        modifier = Modifier
            .offset { IntOffset(px - sizePx / 2, py - sizePx + 8) }
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(sizeDp)
                .offset(y = (sin(bobPhase * PI).toFloat() * 2f).dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawOval(
                    color = Color.Black.copy(alpha = 0.25f),
                    topLeft = Offset(size.width * 0.14f, size.height * 0.84f),
                    size = Size(size.width * 0.72f, size.height * 0.16f)
                )
            }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = pet.name,
                    contentScale = ContentScale.Fit,
                    colorFilter = tintFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { scaleX = if (facingLeft) -1f else 1f }
                )
            }
        }
        Surface(color = Color(0xCC2D241C), shape = RoundedCornerShape(50.dp)) {
            Row(
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Favorite, contentDescription = null, tint = Color(0xFFF29C9C), modifier = Modifier.size(9.dp))
                Spacer(modifier = Modifier.width(2.dp))
                Text(pet.name.take(10), color = Color.White, fontSize = 9.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun TileBadge(color: Color, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .size(18.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.dp, Color.White.copy(alpha = 0.85f), CircleShape),
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
private fun FarmAvatarSprite(
    avatar: RenderableAvatar,
    avatarBitmap: ImageBitmap?,
    worldWpx: Float,
    worldHpx: Float,
    bobPhase: Float
) {
    val animX by animateFloatAsState(
        targetValue = avatar.posX,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
        label = "avX"
    )
    val animY by animateFloatAsState(
        targetValue = avatar.posY,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
        label = "avY"
    )

    val isActing = avatar.activeAction in listOf("dig", "rake", "water", "plant", "harvest", "dance", "cozy_tv", "cook", "sweep")
    val isDancing = avatar.activeAction == "dance"
    val isSleeping = avatar.activeAction == "sleep" || (!avatar.isOnline && avatar.offlineRoutine == OfflineRoutine.SLEEP)
    val density = LocalDensity.current
    val avatarWpx = with(density) { 64.dp.roundToPx() }
    val avatarHpx = with(density) { 80.dp.roundToPx() }
    val bobDp = when {
        isDancing -> (abs(sin(bobPhase * PI * 3)).toFloat() * -10f).dp
        isActing -> (sin(bobPhase * PI * 3).toFloat() * 4f).dp
        else -> (sin(bobPhase * PI).toFloat() * 2f).dp
    }

    val emoteDef = AvatarEmote.byId(avatar.emote)

    Column(
        modifier = Modifier
            .offset {
                IntOffset(
                    (animX * worldWpx).roundToInt() - avatarWpx / 2,
                    (animY * worldHpx).roundToInt() - avatarHpx + 12
                )
            }
            .width(92.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Floating Emote Bubble (highest priority!)
        if (emoteDef != null) {
            Surface(color = emoteDef.badgeColor, shape = RoundedCornerShape(50.dp), shadowElevation = 3.dp) {
                Text(
                    text = "${emoteDef.symbol} ${emoteDef.label}",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        } else {
            val bubblePair = when {
                isSleeping -> Pair(Icons.Rounded.Bedtime, "Zzz")
                avatar.activeAction == "cozy_tv" -> Pair(Icons.Rounded.Tv, "Battaniye TV")
                avatar.activeAction == "cook" -> Pair(Icons.Rounded.Restaurant, "Pişiriyor")
                avatar.activeAction == "dance" -> Pair(Icons.Rounded.MusicNote, "Dans!")
                avatar.activeAction == "sweep" -> Pair(Icons.Rounded.AutoAwesome, "Süpürüyor")
                avatar.activeAction == "tea" -> Pair(Icons.Rounded.LocalCafe, "Çay")
                avatar.activeAction == "study" -> Pair(Icons.AutoMirrored.Rounded.MenuBook, "Çalışıyor")
                !avatar.isOnline && avatar.offlineRoutine == OfflineRoutine.STUDY -> Pair(Icons.AutoMirrored.Rounded.MenuBook, "Çalışıyor")
                !avatar.isOnline && avatar.offlineRoutine == OfflineRoutine.TEA -> Pair(Icons.Rounded.LocalCafe, "Çay")
                else -> null
            }
            bubblePair?.let { (icon, text) ->
                Surface(color = Color(0xDD2A2E38), shape = RoundedCornerShape(50.dp)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(icon, contentDescription = null, tint = Color(0xFFFFE590), modifier = Modifier.size(11.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(text, color = Color.White, fontSize = 10.sp, maxLines = 1)
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .size(width = 62.dp, height = 74.dp)
                .offset(y = bobDp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawOval(
                    color = Color.Black.copy(alpha = 0.28f),
                    topLeft = Offset(size.width * 0.18f, size.height * 0.85f),
                    size = Size(size.width * 0.64f, size.height * 0.14f)
                )
            }
            if (avatarBitmap != null) {
                Image(
                    bitmap = avatarBitmap,
                    contentDescription = avatar.displayName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .rotate(if (isSleeping) -10f else if (isDancing) bobPhase * 12f else 0f)
                        .graphicsLayer { scaleX = if (avatar.facingLeft) -1f else 1f }
                        .alpha(if (avatar.isOnline) 1f else 0.94f)
                )
            }
        }

        Surface(
            color = if (avatar.isSelf) Color(0xDD3F5D4A) else Color(0xDD2A2420),
            shape = RoundedCornerShape(50.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (avatar.isOnline) Color(0xFF7BE688) else Color(0xFFD9C07F))
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = avatar.displayName.take(12),
                    color = Color.White,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun rememberSaturationFilter(saturation: Float): ColorFilter? {
    if (saturation >= 0.99f) return null
    val matrix = ColorMatrix().apply { setToSaturation(saturation.coerceIn(0f, 1f)) }
    return ColorFilter.colorMatrix(matrix)
}

private fun rememberPetColorFilter(v: PetColorVariant): ColorFilter {
    return ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                v.rMul, 0f, 0f, 0f, v.brightness,
                0f, v.gMul, 0f, 0f, v.brightness,
                0f, 0f, v.bMul, 0f, v.brightness,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
}
