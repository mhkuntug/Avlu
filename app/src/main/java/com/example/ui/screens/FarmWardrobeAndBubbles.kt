package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.DoorFront
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Fence
import androidx.compose.material.icons.rounded.FormatPaint
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Roofing
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Window
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.ui.farm3d.FarmRoofPolygon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AnchoredBubbleTarget
import com.example.data.model.BuildCategory
import com.example.data.model.BuildToolMode
import com.example.data.model.FarmLifeCatalog
import com.example.data.model.GraphicsQuality
import com.example.data.model.OpeningStyleCatalog
import com.example.data.model.ReadyMeal
import com.example.data.model.ServeTargetOption
import com.example.data.model.ServedMeal
import com.example.data.model.WardrobeCatalog
import com.example.data.model.WardrobeSlot
import com.example.ui.farm3d.Farm3DRenderStats
import com.example.ui.theme.AvluSurfaceTokens
import com.example.ui.theme.SparkleGoldLight
import com.example.ui.theme.StatusOnlineLight
import com.example.ui.theme.WaterBlueLight
import kotlin.math.roundToInt

/**
 * Compact floating bubble anchored directly over the tapped 3D pet or object!
 * Shows small Su / Açlık / Temizlik icons + thin colored bars for pets, and closes
 * automatically when an action is picked or when empty ground is tapped.
 */
@Composable
fun FloatingAnchoredBubbleOverlay(
    target: AnchoredBubbleTarget?,
    anchorXNorm: Float,
    anchorYNorm: Float,
    anchorVisible: Boolean,
    nowMs: Long,
    cornerFeedLevel: Double,
    cornerWaterLevel: Double,
    gardenWaterCharges: Long,
    kitchenWaterCharges: Long,
    kitchenBarrelWater: Long,
    gardenBarrelWater: Long = 0L,
    waterBucketCharges: Long = 0L,
    sofaBlanketCovered: Boolean = false,
    bedQuiltCovered: Boolean = false,
    woodshedLogs: Long,
    fireplaceWood: Long,
    coffeeTablePopcorn: Int,
    coffeeTableTea: Int,
    carriedLogsCount: Int = 0,
    isPushingWheelbarrow: Boolean = false,
    houseLightsOn: Boolean = true,
    tvOn: Boolean = false,
    activeCookingCount: Int = 0,
    readyMeals: List<ReadyMeal> = emptyList(),
    serveTargets: List<ServeTargetOption> = emptyList(),
    sprinklerOffIds: Set<String> = emptySet(),
    openCurtainIds: Set<String> = emptySet(),
    openPropIds: Set<String> = emptySet(),
    fridgeOpen: Boolean = false,
    servedMealsByTarget: Map<String, List<ServedMeal>> = emptyMap(),
    selfAction: String = "idle",
    onAction: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (target == null || !anchorVisible) return

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }
        val bubbleW = 216.dp
        val fallbackWPx = with(density) { bubbleW.toPx() }
        val fallbackHPx = with(density) { 140.dp.toPx() }
        var measuredWPx by remember(target) { mutableIntStateOf(0) }
        var measuredHPx by remember(target) { mutableIntStateOf(0) }
        val bubbleWPx = if (measuredWPx > 0) measuredWPx.toFloat() else fallbackWPx
        val bubbleHPx = if (measuredHPx > 0) measuredHPx.toFloat() else fallbackHPx

        val padPx = with(density) { 8.dp.toPx() }
        val rightDockReservePx = with(density) { 64.dp.toPx() }
        val bottomReservePx = with(density) { 18.dp.toPx() }
        val gapPx = with(density) { 12.dp.toPx() }
        val rawX = anchorXNorm * wPx - bubbleWPx * 0.5f
        val rawY = anchorYNorm * hPx - bubbleHPx - gapPx
        val clampedX = rawX.coerceIn(padPx, (wPx - bubbleWPx - rightDockReservePx).coerceAtLeast(padPx))
        val clampedY = rawY.coerceIn(padPx, (hPx - bubbleHPx - bottomReservePx).coerceAtLeast(padPx))

        Surface(
            color = AvluSurfaceTokens.floatingBubbleColor,
            shape = RoundedCornerShape(18.dp),
            tonalElevation = 6.dp,
            shadowElevation = 10.dp,
            modifier = Modifier
                .offset { IntOffset(clampedX.roundToInt(), clampedY.roundToInt()) }
                .width(bubbleW)
                .heightIn(max = (maxHeight - 28.dp).coerceAtLeast(140.dp))
                .onSizeChanged {
                    measuredWPx = it.width
                    measuredHPx = it.height
                }
                .border(1.dp, AvluSurfaceTokens.cardBorderColor, RoundedCornerShape(18.dp))
                .testTag("floating_anchored_bubble")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                when (target) {
                    is AnchoredBubbleTarget.Pet -> {
                        val (liveFood, liveWater, liveClean) = FarmLifeCatalog.computeLivePetLevels(target.pet, nowMs)
                        val sp = FarmLifeCatalog.petSpeciesById(target.pet.species)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${target.pet.name} · ${sp.label}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "24sa",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        // Compact 3-bar status row: Su, Açlık, Temizlik
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            MiniNeedBar(Icons.Rounded.Restaurant, liveFood / 100f, SparkleGoldLight, "Açlık")
                            MiniNeedBar(Icons.Rounded.WaterDrop, liveWater / 100f, WaterBlueLight, "Su")
                            MiniNeedBar(Icons.Rounded.CleaningServices, liveClean / 100f, StatusOnlineLight, "Temizlik")
                        }
                        Text(
                            text = "Mama ve su ihtiyacı kaplardan karşılanır.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                            BubbleActionPill("Sev", Icons.Rounded.Favorite, Modifier.weight(1f)) { onAction("pet_love") }
                            if (target.pet.needsClean || liveClean < 75L) {
                                BubbleActionPill("Temizle", Icons.Rounded.CleaningServices, Modifier.weight(1f)) { onAction("pet_clean") }
                            }
                            if (target.pet.species == "horse") {
                                BubbleActionPill("Ata Bin", Icons.AutoMirrored.Rounded.DirectionsRun, Modifier.weight(1f)) { onAction("pet_ride") }
                            }
                        }
                    }

                    is AnchoredBubbleTarget.Decor -> {
                        val prop = FarmLifeCatalog.propById(target.decor.accessoryId)
                        Text(prop.name, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                        when (target.decor.accessoryId) {
                            "wishing_well" -> {
                                Text(
                                    "Elindeki kova: $waterBucketCharges/5 · Bahçe: $gardenBarrelWater · Mutfak: $kitchenBarrelWater",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                BubbleActionPill("Su Kovası Al", Icons.Rounded.WaterDrop, Modifier.fillMaxWidth()) {
                                    onAction("well_take_bucket")
                                }
                            }
                            "cozy_sofa" -> {
                                val seated = selfAction in listOf("cozy_tv", "sit_sofa", "sip_tea", "eat_popcorn", "sip_eat_combo")
                                if (!seated) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                                        BubbleActionPill("TV İzle", Icons.Rounded.Tv, Modifier.weight(1f)) { onAction("sofa_tv") }
                                        BubbleActionPill("Otur", Icons.Rounded.Favorite, Modifier.weight(1f)) { onAction("sofa_sit") }
                                    }
                                } else {
                                    BubbleActionPill(
                                        label = if (sofaBlanketCovered) "Battaniyeyi Aç" else "Battaniyeyi Ört",
                                        icon = if (sofaBlanketCovered) Icons.Rounded.Close else Icons.Rounded.Favorite,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        onAction(if (sofaBlanketCovered) "sofa_blanket_uncover" else "sofa_blanket_cover")
                                    }
                                    BubbleActionPill(
                                        label = if (tvOn) "TV'yi Kapat" else "TV İzle",
                                        icon = Icons.Rounded.Tv,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        onAction(if (tvOn) "tv_off" else "sofa_tv")
                                    }
                                    if (coffeeTableTea > 0 || coffeeTablePopcorn > 0) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                                            if (coffeeTableTea > 0) {
                                                BubbleActionPill("Çay İç ($coffeeTableTea)", Icons.Rounded.LocalCafe, Modifier.weight(1f)) { onAction("sofa_tea") }
                                            }
                                            if (coffeeTablePopcorn > 0) {
                                                BubbleActionPill("Mısır Ye ($coffeeTablePopcorn)", Icons.Rounded.Restaurant, Modifier.weight(1f)) { onAction("sofa_popcorn") }
                                            }
                                        }
                                    }
                                }
                            }
                            "wardrobe" -> {
                                BubbleActionPill("Gardırobu Aç", Icons.Rounded.Checkroom, Modifier.fillMaxWidth()) { onAction("wardrobe_open") }
                            }
                            "fireplace" -> {
                                Text("Odun seviyesi: $fireplaceWood/5 · Odunluk: $woodshedLogs", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (selfAction == "warm_fire") {
                                    BubbleActionPill("Odun At", Icons.Rounded.Layers, Modifier.fillMaxWidth()) { onAction("fire_load") }
                                } else {
                                    BubbleActionPill("Isın", Icons.Rounded.Favorite, Modifier.fillMaxWidth()) { onAction("fire_warm") }
                                }
                            }
                            "kitchen_water_barrel" -> {
                                Text("Mutfak Fıçısı: $kitchenBarrelWater/20 · Kova: $waterBucketCharges/5", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (waterBucketCharges > 0L) {
                                    BubbleActionPill("Kovayla Doldur (+$waterBucketCharges)", Icons.Rounded.WaterDrop, Modifier.fillMaxWidth()) { onAction("barrel_pour_kitchen") }
                                } else {
                                    Text("Doldurmak için kuyudan su kovası al", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                                }
                            }
                            "garden_water_barrel" -> {
                                Text("Bahçe Fıçısı: $gardenBarrelWater/20 · İbrik: $gardenWaterCharges/10", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (waterBucketCharges > 0L) {
                                    BubbleActionPill("Kovayla Doldur (+$waterBucketCharges)", Icons.Rounded.WaterDrop, Modifier.fillMaxWidth()) { onAction("barrel_pour_garden") }
                                }
                                if (gardenBarrelWater > 0L && gardenWaterCharges < 10L) {
                                    BubbleActionPill("İbriği Doldur (10/10)", Icons.Rounded.WaterDrop, Modifier.fillMaxWidth()) { onAction("barrel_fill_can") }
                                }
                                if (gardenBarrelWater <= 0L && waterBucketCharges <= 0L) {
                                    Text("Doldurmak için kuyudan su kovası al", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                                }
                            }
                            "woodshed" -> {
                                Text("Ortak kütük: $woodshedLogs adet", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (carriedLogsCount > 0) {
                                    BubbleActionPill("Odunları Boşalt (+$carriedLogsCount)", Icons.Rounded.Layers, Modifier.fillMaxWidth()) { onAction("woodshed_unload") }
                                }
                                BubbleActionPill("Odun Al", Icons.Rounded.Layers, Modifier.fillMaxWidth()) { onAction("fire_load") }
                            }
                            "kitchen_counter" -> {
                                val firstReady = readyMeals.firstOrNull()
                                if (firstReady != null) {
                                    Text(
                                        text = "${firstReady.label} hazır! Servis et:",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    serveTargets.forEach { opt ->
                                        BubbleActionPill(opt.label, Icons.Rounded.Restaurant, Modifier.fillMaxWidth()) {
                                            onAction("serve_${opt.id}")
                                        }
                                    }
                                }
                                BubbleActionPill("Ocak & Tarifler", Icons.Rounded.Restaurant, Modifier.fillMaxWidth()) { onAction("kitchen_open") }
                                if (activeCookingCount > 0) {
                                    BubbleActionPill("Yemeği Karıştır", Icons.Rounded.Restaurant, Modifier.fillMaxWidth()) { onAction("kitchen_stir") }
                                }
                            }
                            "coffee_table" -> {
                                if (coffeeTableTea > 0 || coffeeTablePopcorn > 0) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                                        if (coffeeTableTea > 0) {
                                            BubbleActionPill("Çay İç ($coffeeTableTea)", Icons.Rounded.LocalCafe, Modifier.weight(1f)) { onAction("sofa_tea") }
                                        }
                                        if (coffeeTablePopcorn > 0) {
                                            BubbleActionPill("Mısır Ye ($coffeeTablePopcorn)", Icons.Rounded.Restaurant, Modifier.weight(1f)) { onAction("sofa_popcorn") }
                                        }
                                    }
                                } else {
                                    Text("Sehpada ikramlık yok (Mutfakta hazırla)", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            "corner_feed_bowl" -> {
                                MiniNeedBar(Icons.Rounded.Restaurant, cornerFeedLevel.toFloat(), Color(0xFFE08B3E), "Yem Kabı")
                                BubbleActionPill("Yem Doldur", Icons.Rounded.Restaurant, Modifier.fillMaxWidth()) { onAction("bowl_feed") }
                            }
                            "corner_water_bowl" -> {
                                MiniNeedBar(Icons.Rounded.WaterDrop, cornerWaterLevel.toFloat(), Color(0xFF4298D8), "Su Kabı")
                                Text("Elindeki kova: $waterBucketCharges/5", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (waterBucketCharges > 0L) {
                                    BubbleActionPill("Kovayla Doldur", Icons.Rounded.WaterDrop, Modifier.fillMaxWidth()) { onAction("bowl_water") }
                                } else {
                                    Text("Kuyudan su kovası al", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                                }
                            }
                            "water_trough" -> {
                                Text("Elindeki kova: $waterBucketCharges/5", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (waterBucketCharges > 0L) {
                                    BubbleActionPill("Kovayla Doldur", Icons.Rounded.WaterDrop, Modifier.fillMaxWidth()) { onAction("trough_fill") }
                                } else {
                                    Text("Kuyudan su kovası al", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                                }
                            }
                            "double_bed" -> {
                                if (selfAction == "sleep") {
                                    BubbleActionPill(
                                        label = if (bedQuiltCovered) "Yorganı Aç" else "Yorganı Ört",
                                        icon = if (bedQuiltCovered) Icons.Rounded.Close else Icons.Rounded.Favorite,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        onAction(if (bedQuiltCovered) "bed_quilt_uncover" else "bed_quilt_cover")
                                    }
                                } else {
                                    BubbleActionPill("Uyu", Icons.Rounded.Favorite, Modifier.fillMaxWidth()) { onAction("bed_sleep") }
                                }
                            }
                            "bathtub" -> {
                                BubbleActionPill("Banyo Yap", Icons.Rounded.WaterDrop, Modifier.fillMaxWidth()) { onAction("tub_bath") }
                            }
                            "tv_stand" -> {
                                BubbleActionPill(
                                    label = if (tvOn) "TV'yi Kapat" else "TV İzle",
                                    icon = Icons.Rounded.Tv,
                                    modifier = Modifier.fillMaxWidth()
                                ) { onAction(if (tvOn) "tv_off" else "tv_watch") }
                            }
                            "sprinkler" -> {
                                val isOff = target.decor.id in sprinklerOffIds
                                BubbleActionPill(
                                    label = if (isOff) "Fıskiyeyi Aç" else "Fıskiyeyi Kapat",
                                    icon = Icons.Rounded.WaterDrop,
                                    modifier = Modifier.fillMaxWidth()
                                ) { onAction("sprinkler_toggle") }
                            }
                            "curtain" -> {
                                val isOpen = target.decor.id in openCurtainIds
                                BubbleActionPill(
                                    label = if (isOpen) "Perdeyi Kapat" else "Perdeyi Aç",
                                    icon = Icons.Rounded.Window,
                                    modifier = Modifier.fillMaxWidth()
                                ) { onAction("curtain_toggle") }
                            }
                            "retro_fridge" -> {
                                BubbleActionPill(
                                    label = if (fridgeOpen) "Kapağı Kapat" else "Buzdolabını Aç",
                                    icon = Icons.Rounded.DoorFront,
                                    modifier = Modifier.fillMaxWidth()
                                ) { onAction("fridge_toggle") }
                                val stored = servedMealsByTarget["retro_fridge"].orEmpty()
                                val count = stored.sumOf { it.servings }
                                if (count > 0) {
                                    BubbleActionPill("Al / Ye ($count)", Icons.Rounded.Restaurant, Modifier.fillMaxWidth()) {
                                        onAction("eat_retro_fridge")
                                    }
                                    BubbleActionPill("Masaya Servis Et", Icons.Rounded.Restaurant, Modifier.fillMaxWidth()) {
                                        onAction("fridge_serve_table")
                                    }
                                }
                            }
                            "dining_table" -> {
                                val meals = servedMealsByTarget["dining_table"].orEmpty()
                                val count = meals.sumOf { it.servings }
                                if (count > 0) {
                                    BubbleActionPill("Ye ($count)", Icons.Rounded.Restaurant, Modifier.fillMaxWidth()) {
                                        onAction("eat_dining_table")
                                    }
                                } else {
                                    Text("Masada hazır yemek yok.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            "kitchen_bar" -> {
                                BubbleActionPill(
                                    "Otur",
                                    Icons.Rounded.Check,
                                    Modifier.fillMaxWidth().testTag("bubble_bar_sit")
                                ) {
                                    onAction("bar_sit")
                                }
                                val meals = servedMealsByTarget["kitchen_bar"].orEmpty()
                                val count = meals.sumOf { it.servings }
                                if (count > 0) {
                                    BubbleActionPill("Ye ($count)", Icons.Rounded.Restaurant, Modifier.fillMaxWidth()) {
                                        onAction("eat_kitchen_bar")
                                    }
                                }
                            }
                            "hay_bale" -> {
                                BubbleActionPill("Havalandır", Icons.Rounded.Layers, Modifier.fillMaxWidth()) { onAction("hay_restock") }
                            }
                            "wheelbarrow" -> {
                                if (isPushingWheelbarrow) {
                                    Text("Taşınan odun: $carriedLogsCount/8", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    BubbleActionPill("El Arabasını Bırak", Icons.Rounded.Check, Modifier.fillMaxWidth()) { onAction("wb_drop") }
                                } else {
                                    Text("Odun taşımak için gerekli", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    BubbleActionPill("El Arabasını Al", Icons.Rounded.Layers, Modifier.fillMaxWidth()) { onAction("wb_take") }
                                }
                            }
                            "kitchen_chair" -> {
                                BubbleActionPill("Otur", Icons.Rounded.Check, Modifier.fillMaxWidth()) { onAction("chair_sit") }
                            }
                            "light_switch" -> {
                                BubbleActionPill(
                                    label = if (houseLightsOn) "Işığı Kapat" else "Işığı Aç",
                                    icon = Icons.Rounded.Lightbulb,
                                    modifier = Modifier.fillMaxWidth()
                                ) { onAction("light_toggle") }
                            }
                            else -> {
                                // Yeni Paket Faz 3 — GLB-native oturma/yatma mobilyası pill'leri.
                                val seatFam = com.example.data.model.SeatingFurnitureCatalog.familyFor(target.decor.accessoryId)
                                when (seatFam) {
                                    com.example.data.model.SeatingFurnitureFamily.SEAT,
                                    com.example.data.model.SeatingFurnitureFamily.CHAIR -> {
                                        BubbleActionPill("Otur", Icons.Rounded.Check, Modifier.fillMaxWidth()) { onAction("chair_sit") }
                                    }
                                    com.example.data.model.SeatingFurnitureFamily.BED -> {
                                        if (selfAction == "sleep") {
                                            BubbleActionPill(
                                                label = if (bedQuiltCovered) "Yorganı Aç" else "Yorganı Ört",
                                                icon = if (bedQuiltCovered) Icons.Rounded.Close else Icons.Rounded.Favorite,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                onAction(if (bedQuiltCovered) "bed_quilt_uncover" else "bed_quilt_cover")
                                            }
                                        } else {
                                            BubbleActionPill("Uyu", Icons.Rounded.Favorite, Modifier.fillMaxWidth()) { onAction("bed_sleep") }
                                        }
                                    }
                                    // Yeni Paket Faz 2 — açılabilir cihaz/kapak/çekmece/lamba/perde GLB pill'leri.
                                    else -> {
                                        val phase2Spec = com.example.data.model.OpenPropCatalog.specFor(target.decor.accessoryId)
                                        if (phase2Spec != null) {
                                            val isOpen = if (phase2Spec.kind == com.example.data.model.OpenPropKind.CURTAIN) {
                                                target.decor.id in openCurtainIds
                                            } else {
                                                target.decor.id in openPropIds
                                            }
                                            BubbleActionPill(
                                                label = com.example.data.model.OpenPropCatalog.bubbleLabelFor(phase2Spec, isOpen),
                                                icon = if (phase2Spec.kind == com.example.data.model.OpenPropKind.LAMP) {
                                                    Icons.Rounded.Lightbulb
                                                } else {
                                                    Icons.Rounded.DoorFront
                                                },
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                onAction(
                                                    if (phase2Spec.kind == com.example.data.model.OpenPropKind.CURTAIN) "curtain_toggle"
                                                    else "prop_toggle"
                                                )
                                            }
                                        } else {
                                            BubbleActionPill("Kullan", Icons.Rounded.Check, Modifier.fillMaxWidth()) { onAction("decor_default") }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    is AnchoredBubbleTarget.ForestTree -> {
                        val yieldLogs = com.example.ui.farm3d.Farm3DWorld.forestLogYield(target.tree.scale)
                        Text(
                            when {
                                target.isStump -> "Büyüyen Ağaç"
                                target.isFallen -> "Yerdeki Ağaç"
                                else -> "Orman Ağacı"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (target.isStump) {
                            Text("Yeniden büyüyor", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else if (target.isFallen) {
                            BubbleActionPill("Oduna Kes ($yieldLogs Kütük)", Icons.Rounded.Layers, Modifier.fillMaxWidth()) { onAction("forest_chop") }
                        } else {
                            BubbleActionPill("Ağacı Devir", Icons.Rounded.Layers, Modifier.fillMaxWidth()) { onAction("forest_chop") }
                        }
                    }

                    is AnchoredBubbleTarget.ForestLogPile -> {
                        Text(
                            "Yerdeki Odunlar (${target.logCount})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (!isPushingWheelbarrow) {
                            Text("El arabası gerekli", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                        } else {
                            Text("El arabası: $carriedLogsCount/8 odun", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        BubbleActionPill("El Arabasına Yükle", Icons.Rounded.Layers, Modifier.fillMaxWidth()) { onAction("logs_load") }
                    }

                    is AnchoredBubbleTarget.YardPile -> {
                        val isSnow = target.pile.kind == "snow"
                        Text(
                            if (isSnow) "Kar Yığını" else "Yaprak Yığını",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        BubbleActionPill(
                            if (isSnow) "Kürek ile Temizle" else "Tırmıkla Süpür",
                            Icons.Rounded.CleaningServices,
                            Modifier.fillMaxWidth()
                        ) { onAction("pile_clear") }
                    }

                    is AnchoredBubbleTarget.CornerBowl -> {
                        val isFeed = target.kind == "feed"
                        Text(if (isFeed) "Köşe Yem Kabı" else "Köşe Su Kabı", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        MiniNeedBar(
                            if (isFeed) Icons.Rounded.Restaurant else Icons.Rounded.WaterDrop,
                            (if (isFeed) cornerFeedLevel else cornerWaterLevel).toFloat(),
                            if (isFeed) Color(0xFFE08B3E) else Color(0xFF4298D8),
                            if (isFeed) "Yem" else "Su"
                        )
                        if (isFeed) {
                            BubbleActionPill("Yem Doldur", Icons.Rounded.Restaurant, Modifier.fillMaxWidth()) {
                                onAction("bowl_feed")
                            }
                        } else if (waterBucketCharges > 0L) {
                            BubbleActionPill("Kovayla Doldur", Icons.Rounded.WaterDrop, Modifier.fillMaxWidth()) {
                                onAction("bowl_water")
                            }
                        } else {
                            Text("Kuyudan su kovası al", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                        }
                    }

                    is AnchoredBubbleTarget.Woodshed -> {
                        Text("Odunluk ($woodshedLogs adet)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        if (carriedLogsCount > 0) {
                            BubbleActionPill("Odunları Boşalt (+$carriedLogsCount)", Icons.Rounded.Layers, Modifier.fillMaxWidth()) { onAction("woodshed_unload") }
                        }
                        BubbleActionPill("Şömineye Odun Götür", Icons.Rounded.Layers, Modifier.fillMaxWidth()) { onAction("fire_load") }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniNeedBar(
    icon: ImageVector,
    progress: Float,
    color: Color,
    contentDesc: String
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Icon(icon, contentDescription = contentDesc, tint = color, modifier = Modifier.size(13.dp))
        Spacer(modifier = Modifier.width(5.dp))
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            color = if (progress < 0.25f) MaterialTheme.colorScheme.error else color,
            trackColor = color.copy(alpha = 0.18f),
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

@Composable
private fun BubbleActionPill(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .sizeIn(minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(3.dp))
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * Inside-the-wardrobe wooden frame window with hanging rail!
 * Personal outfits per user; unlock Sparkles pieces right from locked hangers OR Shop.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WardrobeHangerSheet(
    sparkles: Long,
    unlockedOutfits: Set<String>,
    equippedTop: String,
    equippedBottom: String,
    equippedHat: String,
    equippedShoes: String,
    onEquipItem: (String) -> Unit,
    onUnlockItem: (String) -> Unit,
    onDismiss: () -> Unit,
    isFemale: Boolean = true,
    hairOverride: String = "",
    beardEnabled: Boolean = false,
    bodySize: Float = 0f,
    onSelectHair: (String) -> Unit = {},
    onToggleBeard: (Boolean) -> Unit = {},
    onChangeBodySize: (Float) -> Unit = {}
) {
    var activeSlot by remember { mutableStateOf(WardrobeSlot.TOP) }
    val slotItems = remember(activeSlot) { WardrobeCatalog.itemsForSlot(activeSlot) }
    val hairOptions = remember(isFemale) { com.example.ui.farm3d.Farm3DActorCatalog.hairOptionsFor(isFemale) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Checkroom, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Kişisel Gardırop", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(10.dp)) {
                    Row(modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = "Parıltı", modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("$sparkles", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Wooden Closet Frame + Hanging Rail
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF6B472E), Color(0xFF8B6244), Color(0xFF5A3B26))
                        )
                    )
                    .border(2.dp, Color(0xFF472C1A), RoundedCornerShape(14.dp))
                    .padding(vertical = 8.dp, horizontal = 8.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    // Metal hanging rod
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFFCDB99C))
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(slotItems, key = { it.id }) { item ->
                            val isUnlocked = item.id in WardrobeCatalog.defaultUnlockedIds || item.id in unlockedOutfits
                            val isEquipped = item.id in setOf(equippedTop, equippedBottom, equippedHat, equippedShoes)
                            Surface(
                                color = Color(0xFFF6EFE5),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .width(92.dp)
                                    .border(
                                        width = if (isEquipped) 2.dp else 1.dp,
                                        color = if (isEquipped) Color(0xFF4F7A52) else Color(0xFFD1BFA7),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        if (isUnlocked) onEquipItem(item.id) else onUnlockItem(item.id)
                                    }
                                    .testTag("wardrobe_item_${item.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    // Hanger hook + garment swatch
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(item.primaryColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(item.accentColor)
                                        )
                                        if (!isUnlocked) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(Color(0x88201812)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Rounded.Lock, contentDescription = "Kilitli", tint = Color.White, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                    Text(
                                        item.name,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = Color(0xFF33261B)
                                    )
                                    Text(
                                        when {
                                            isEquipped -> "Giyili"
                                            isUnlocked -> item.setTag
                                            else -> "${item.cost} Parıltı"
                                        },
                                        fontSize = 11.sp,
                                        color = when {
                                            isEquipped -> Color(0xFF3B6E41)
                                            !isUnlocked -> Color(0xFFA05B24)
                                            else -> Color(0xFF6B5A4C)
                                        },
                                        fontWeight = if (isEquipped || !isUnlocked) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Slot tabs
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                WardrobeSlot.entries.forEach { slot ->
                    CompactOptionPill(
                        label = slot.label,
                        selected = activeSlot == slot,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f),
                        onClick = { activeSlot = slot }
                    )
                }
            }

            // G6 Modular Hair, Beard & Size Morph Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "Saç & Vücut",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(hairOptions, key = { it.modelId }) { opt ->
                        val selected = hairOverride == opt.modelId || (hairOverride.isBlank() && opt == hairOptions.first())
                        CompactOptionPill(
                            label = opt.label,
                            selected = selected,
                            fontSize = 12.sp,
                            testTag = "wardrobe_hair_${opt.modelId}",
                            onClick = { onSelectHair(opt.modelId) }
                        )
                    }
                    if (!isFemale) {
                        item(key = "beard_toggle") {
                            CompactOptionPill(
                                label = "Sakal",
                                selected = beardEnabled,
                                fontSize = 12.sp,
                                testTag = "wardrobe_beard_toggle",
                                onClick = { onToggleBeard(!beardEnabled) }
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Kıyafet Ölçüsü",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = bodySize.coerceIn(0f, 1f),
                        onValueChange = onChangeBodySize,
                        valueRange = 0f..1f,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("wardrobe_body_size_slider")
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

/**
 * Floating Build Mode bar for dragging walls (plain/door/window), painting floor tiles, or demolishing.
 */
@Composable
fun BuildToolsOverlayBar(
    activeMode: BuildToolMode,
    selectedFloorStyle: String,
    warningText: String?,
    onSelectMode: (BuildToolMode) -> Unit,
    onSelectFloorStyle: (String) -> Unit,
    onDemolishLast: () -> Unit = {},
    isWallAddEnabled: Boolean = false,
    onToggleWallAdd: (Boolean) -> Unit = {},
    onQuickAddSecondFloor: () -> Unit = {},
    selectedStairPropId: String = "straight_stairs",
    onSelectStairProp: (String) -> Unit = {},
    selectedOpeningStyle: String = "",
    onSelectOpeningStyle: (String) -> Unit = {},
    selectedRoofDetailLevel: Int = 3,
    onSelectRoofDetailLevel: (Int) -> Unit = {}
) {
    var activeCategory by remember {
        mutableStateOf(
            when {
                activeMode == BuildToolMode.STAIRS -> BuildCategory.STAIRS
                activeMode.isOpeningTool -> BuildCategory.OPENINGS
                activeMode in listOf(BuildToolMode.FLOOR, BuildToolMode.SECOND_FLOOR, BuildToolMode.REMOVE_FLOOR) -> BuildCategory.FLOOR
                activeMode in listOf(BuildToolMode.ROOF, BuildToolMode.HIP_ROOF, BuildToolMode.FLAT_ROOF, BuildToolMode.REMOVE_ROOF) -> BuildCategory.ROOF
                activeMode.isBuildingTool || activeMode == BuildToolMode.DEMOLISH -> BuildCategory.BUILDING
                else -> BuildCategory.STRUCTURE
            }
        )
    }
    androidx.compose.runtime.LaunchedEffect(activeMode) {
        when {
            activeMode.isWallTool -> activeCategory = BuildCategory.STRUCTURE
            activeMode in listOf(BuildToolMode.FLOOR, BuildToolMode.SECOND_FLOOR, BuildToolMode.REMOVE_FLOOR) -> activeCategory = BuildCategory.FLOOR
            activeMode == BuildToolMode.STAIRS -> activeCategory = BuildCategory.STAIRS
            activeMode.isOpeningTool -> activeCategory = BuildCategory.OPENINGS
            activeMode in listOf(BuildToolMode.ROOF, BuildToolMode.HIP_ROOF, BuildToolMode.FLAT_ROOF, BuildToolMode.REMOVE_ROOF) -> activeCategory = BuildCategory.ROOF
            activeMode.isBuildingTool || activeMode == BuildToolMode.DEMOLISH -> activeCategory = BuildCategory.BUILDING
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        tonalElevation = 6.dp,
        shadowElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .testTag("build_tools_overlay_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (!warningText.isNullOrBlank()) {
                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        warningText,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            // Category switcher: Duvar | Zemin | Kapı/Pencere | Çatı | Bina
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(BuildCategory.entries.toList(), key = { it.id }) { cat ->
                    val selected = activeCategory == cat
                    CompactOptionPill(
                        label = cat.label,
                        selected = selected,
                        fontSize = 12.sp,
                        horizontalPadding = 4.dp,
                        verticalPadding = 5.dp,
                        testTag = "build_tab_${cat.id}",
                        modifier = Modifier.sizeIn(minHeight = 40.dp),
                        onClick = {
                            if (activeCategory == cat && activeMode != BuildToolMode.NONE) return@CompactOptionPill
                            activeCategory = cat
                            val defaultTool = when (cat) {
                                BuildCategory.STRUCTURE -> BuildToolMode.WALL
                                BuildCategory.FLOOR -> BuildToolMode.FLOOR
                                BuildCategory.STAIRS -> BuildToolMode.STAIRS
                                BuildCategory.OPENINGS -> BuildToolMode.EDIT_OPENING
                                BuildCategory.ROOF -> BuildToolMode.ROOF
                                BuildCategory.BUILDING -> BuildToolMode.SELECT_BUILDING
                            }
                            onSelectMode(defaultTool)
                        }
                    )
                }
            }

            // Tab-specific tools row
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.testTag("build_tools_row")
            ) {
                when (activeCategory) {
                    BuildCategory.STRUCTURE -> {
                        item {
                            BuildChip(
                                label = if (isWallAddEnabled) "Ekle ✓" else "Ekle",
                                icon = Icons.Rounded.Add,
                                selected = isWallAddEnabled,
                                testTag = "build_wall_add_toggle",
                                onClick = {
                                    if (!activeMode.isWallTool) onSelectMode(BuildToolMode.WALL)
                                    onToggleWallAdd(!isWallAddEnabled)
                                }
                            )
                        }
                        item { BuildChip("Düz Duvar", Icons.Rounded.Wallpaper, activeMode == BuildToolMode.WALL, testTag = "build_wall_chip") { onSelectMode(BuildToolMode.WALL) } }
                        item { BuildChip("Kapılı", Icons.Rounded.DoorFront, activeMode == BuildToolMode.DOOR_WALL, testTag = "build_door_wall_chip") { onSelectMode(BuildToolMode.DOOR_WALL) } }
                        item { BuildChip("Pencereli", Icons.Rounded.Window, activeMode == BuildToolMode.WINDOW_WALL, testTag = "build_window_wall_chip") { onSelectMode(BuildToolMode.WINDOW_WALL) } }
                        item { BuildChip("Ahşap Çit", Icons.Rounded.Fence, activeMode == BuildToolMode.FENCE_WOOD, testTag = "build_fence_wood_chip") { onSelectMode(BuildToolMode.FENCE_WOOD) } }
                        item { BuildChip("Beyaz Çit", Icons.Rounded.Fence, activeMode == BuildToolMode.FENCE_WHITE, testTag = "build_fence_white_chip") { onSelectMode(BuildToolMode.FENCE_WHITE) } }
                        item { BuildChip("Ferforje Çit", Icons.Rounded.GridOn, activeMode == BuildToolMode.FENCE_IRON, testTag = "build_fence_iron_chip") { onSelectMode(BuildToolMode.FENCE_IRON) } }
                        item { BuildChip("Çit Kapısı", Icons.Rounded.MeetingRoom, activeMode == BuildToolMode.FENCE_GATE, testTag = "build_fence_gate_chip") { onSelectMode(BuildToolMode.FENCE_GATE) } }
                        item { BuildChip("Bahçe Duvarı", Icons.Rounded.Layers, activeMode == BuildToolMode.GARDEN_WALL, testTag = "build_garden_wall_chip") { onSelectMode(BuildToolMode.GARDEN_WALL) } }
                        item { BuildChip("Çalı Çit", Icons.Rounded.Park, activeMode == BuildToolMode.HEDGE_FENCE, testTag = "build_hedge_fence_chip") { onSelectMode(BuildToolMode.HEDGE_FENCE) } }
                        item { BuildChip("Çiçekli Çit", Icons.Rounded.LocalFlorist, activeMode == BuildToolMode.HEDGE_FLOWER, testTag = "build_hedge_flower_chip") { onSelectMode(BuildToolMode.HEDGE_FLOWER) } }
                        item { BuildChip("Boya / Döşeme", Icons.Rounded.FormatPaint, activeMode == BuildToolMode.PAINT_WALL, testTag = "build_paint_wall_chip") { onSelectMode(BuildToolMode.PAINT_WALL) } }
                    }
                    BuildCategory.FLOOR -> {
                        item {
                            BuildChip(
                                label = "Kat Ekle",
                                icon = Icons.Rounded.Layers,
                                selected = false,
                                testTag = "build_add_floor_btn",
                                onClick = onQuickAddSecondFloor
                            )
                        }
                        item { BuildChip("Zemin", Icons.Rounded.GridOn, activeMode == BuildToolMode.FLOOR) { onSelectMode(BuildToolMode.FLOOR) } }
                        item { BuildChip("2. Kat Zemini", Icons.Rounded.Layers, activeMode == BuildToolMode.SECOND_FLOOR, testTag = "build_second_floor_chip") { onSelectMode(BuildToolMode.SECOND_FLOOR) } }
                        item { BuildChip("Zemin Sil", Icons.Rounded.DeleteOutline, activeMode == BuildToolMode.REMOVE_FLOOR) { onSelectMode(BuildToolMode.REMOVE_FLOOR) } }
                    }
                    BuildCategory.STAIRS -> {
                        item {
                            BuildChip(
                                "Düz Merdiven", Icons.Rounded.ArrowUpward,
                                activeMode == BuildToolMode.STAIRS && selectedStairPropId == "straight_stairs",
                                testTag = "build_stair_straight_chip"
                            ) { onSelectStairProp("straight_stairs") }
                        }
                        item {
                            BuildChip(
                                "Dönüşlü Merdiven", Icons.Rounded.SwapHoriz,
                                activeMode == BuildToolMode.STAIRS && selectedStairPropId == "u_turn_stairs",
                                testTag = "build_stair_uturn_chip"
                            ) { onSelectStairProp("u_turn_stairs") }
                        }
                        item {
                            BuildChip(
                                "Tırmanma Merdiveni", Icons.Rounded.Layers,
                                activeMode == BuildToolMode.STAIRS && selectedStairPropId == "climb_ladder",
                                testTag = "build_stair_ladder_chip"
                            ) { onSelectStairProp("climb_ladder") }
                        }
                    }
                    BuildCategory.OPENINGS -> {
                        item { BuildChip("Düzenle", Icons.Rounded.OpenWith, activeMode == BuildToolMode.EDIT_OPENING) { onSelectMode(BuildToolMode.EDIT_OPENING) } }
                        item {
                            BuildChip("Kapı Ekle", Icons.Rounded.DoorFront, activeMode == BuildToolMode.ADD_DOOR) {
                                if (selectedOpeningStyle.isNotEmpty() &&
                                    OpeningStyleCatalog.styleFor(selectedOpeningStyle)?.kind != "door"
                                ) onSelectOpeningStyle("")
                                onSelectMode(BuildToolMode.ADD_DOOR)
                            }
                        }
                        item {
                            BuildChip("Pencere Ekle", Icons.Rounded.Window, activeMode == BuildToolMode.ADD_WINDOW) {
                                if (selectedOpeningStyle.isNotEmpty() &&
                                    OpeningStyleCatalog.styleFor(selectedOpeningStyle)?.kind != "window"
                                ) onSelectOpeningStyle("")
                                onSelectMode(BuildToolMode.ADD_WINDOW)
                            }
                        }
                    }
                    BuildCategory.ROOF -> {
                        item { BuildChip("Çatı Ekle", Icons.Rounded.Roofing, activeMode == BuildToolMode.ROOF, testTag = "build_gable_roof_chip") { onSelectMode(BuildToolMode.ROOF) } }
                        item { BuildChip("Kırma Çatı", Icons.Rounded.Roofing, activeMode == BuildToolMode.HIP_ROOF, testTag = "build_hip_roof_chip") { onSelectMode(BuildToolMode.HIP_ROOF) } }
                        item { BuildChip("Düz Dam", Icons.Rounded.Roofing, activeMode == BuildToolMode.FLAT_ROOF, testTag = "build_flat_roof_chip") { onSelectMode(BuildToolMode.FLAT_ROOF) } }
                        item { BuildChip("Çatı Sil", Icons.Rounded.DeleteOutline, activeMode == BuildToolMode.REMOVE_ROOF, testTag = "build_remove_roof_chip") { onSelectMode(BuildToolMode.REMOVE_ROOF) } }
                    }
                    BuildCategory.BUILDING -> {
                        item { BuildChip("Oda Seç", Icons.Rounded.GridOn, activeMode == BuildToolMode.SELECT_ROOM, testTag = "build_select_room_chip") { onSelectMode(BuildToolMode.SELECT_ROOM) } }
                        item { BuildChip("Bina Seç", Icons.Rounded.OpenWith, activeMode == BuildToolMode.SELECT_BUILDING || activeMode == BuildToolMode.MOVE_BUILDING, testTag = "build_select_building_chip") { onSelectMode(BuildToolMode.SELECT_BUILDING) } }
                        item { BuildChip("Kaldır", Icons.Rounded.DeleteOutline, activeMode == BuildToolMode.DEMOLISH, testTag = "build_demolish_chip") { onSelectMode(BuildToolMode.DEMOLISH) } }
                    }
                }
            }

            if (activeCategory == BuildCategory.FLOOR && activeMode in listOf(BuildToolMode.FLOOR, BuildToolMode.SECOND_FLOOR)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp), contentPadding = PaddingValues(bottom = 1.dp)) {
                    items(FarmLifeCatalog.floorStyles, key = { it.id }) { style ->
                        CompactOptionPill(
                            label = style.label,
                            selected = selectedFloorStyle == style.id,
                            fontSize = 12.sp,
                            onClick = { onSelectFloorStyle(style.id) }
                        )
                    }
                }
            }

            val openingStyleKind = when (activeMode) {
                BuildToolMode.ADD_DOOR -> "door"
                BuildToolMode.ADD_WINDOW -> "window"
                else -> null
            }
            if (openingStyleKind != null) {
                val activeStyleId = OpeningStyleCatalog.validStyleId(openingStyleKind, selectedOpeningStyle)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp), contentPadding = PaddingValues(bottom = 1.dp)) {
                    item {
                        CompactOptionPill(
                            label = "Klasik",
                            selected = activeStyleId.isEmpty(),
                            fontSize = 12.sp,
                            testTag = "build_opening_style_param",
                            onClick = { onSelectOpeningStyle("") }
                        )
                    }
                    items(OpeningStyleCatalog.stylesFor(openingStyleKind), key = { it.id }) { style ->
                        CompactOptionPill(
                            label = style.label,
                            selected = activeStyleId == style.id,
                            fontSize = 12.sp,
                            testTag = "build_opening_style_${style.id}",
                            onClick = { onSelectOpeningStyle(style.id) }
                        )
                    }
                }
            }

            if (activeCategory == BuildCategory.ROOF &&
                activeMode in listOf(BuildToolMode.ROOF, BuildToolMode.HIP_ROOF, BuildToolMode.FLAT_ROOF)
            ) {
                val detailLevels = listOf(
                    1 to "1 · Kaba",
                    2 to "2 · Dengeli",
                    3 to "3 · Detaylı"
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    contentPadding = PaddingValues(bottom = 1.dp),
                    modifier = Modifier.testTag("build_roof_detail_row")
                ) {
                    item {
                        Text(
                            text = "Detay:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 2.dp)
                        )
                    }
                    items(detailLevels, key = { it.first }) { (level, label) ->
                        CompactOptionPill(
                            label = label,
                            selected = selectedRoofDetailLevel == level,
                            fontSize = 12.sp,
                            testTag = "build_roof_detail_$level",
                            onClick = { onSelectRoofDetailLevel(level) }
                        )
                    }
                }
            }

            val hintText = when (activeMode) {
                BuildToolMode.FLOOR -> "Zemin desenini seçip döşemek istediğin hücreye dokun."
                BuildToolMode.SECOND_FLOOR -> "Ana eve veya kapalı bir binaya dokunarak boş 2. kat zemini ekle (${com.example.data.model.SECOND_FLOOR_SLAB_COST} Parıltı)."
                BuildToolMode.STAIRS -> "Merdiven türünü seçip yerleştirmek istediğin zemine dokun."
                BuildToolMode.ROOF, BuildToolMode.HIP_ROOF, BuildToolMode.FLAT_ROOF -> {
                    val detailLabel = when (selectedRoofDetailLevel) {
                        1 -> "1·Kaba (en uzak köşelerden genel şekil)"
                        2 -> "2·Dengeli (ufak girintileri düzler)"
                        else -> "3·Detaylı (tüm duvar konturu)"
                    }
                    "Detay: $detailLabel. Çatıya dokunarak tür/detay değiştir, basılı tutup veranda uzat veya boş alana ekle."
                }
                BuildToolMode.REMOVE_ROOF -> "Çatıyı seçmek için dokun, ardından üstteki çöp kutusuna bas."
                BuildToolMode.REMOVE_FLOOR -> "Zemini seçmek için dokun, ardından üstteki çöp kutusuna bas."
                BuildToolMode.ADD_DOOR -> {
                    val styleLabel = OpeningStyleCatalog.labelFor("door", selectedOpeningStyle)
                    "Kapı stili: $styleLabel. Eklemek istediğin duvarın tam noktasına dokun (aynı duvarda birden fazla olabilir)."
                }
                BuildToolMode.ADD_WINDOW -> {
                    val styleLabel = OpeningStyleCatalog.labelFor("window", selectedOpeningStyle)
                    "Pencere stili: $styleLabel. Eklemek istediğin duvarın tam noktasına dokun (aynı duvarda birden fazla olabilir)."
                }
                BuildToolMode.EDIT_OPENING -> "Yalnızca kapı/pencereyi seç; seçince üstteki çöp kutusuyla silebilirsin."
                BuildToolMode.SELECT_ROOM -> "Bir odanın duvarına dokun; odayı dekorlarıyla birlikte taşı veya sil."
                BuildToolMode.SELECT_BUILDING, BuildToolMode.MOVE_BUILDING -> "Bir binaya dokun; bütün olarak taşı, sil veya kat seçip duvar boyunu değiştir."
                BuildToolMode.PAINT_WALL -> "Renk veya Ahşap Döşeme seçip duvarlara dokun; Kaydet ile uygula."
                BuildToolMode.DEMOLISH -> if (activeCategory == BuildCategory.ROOF) {
                    "Kaldırmak istediğin çatıyı seç, sonra çöp kutusuna bas."
                } else {
                    "Kapı, pencere, duvar, zemin veya çatıyı seçmek için dokun; ardından çöp kutusuna bas."
                }
                else -> when {
                    activeMode == BuildToolMode.FENCE_GATE && isWallAddEnabled ->
                        "Ekle açık: Sürükleyerek Çit Kapısı yerleştir (3 Parıltı). Oynama modunda dokunarak açıp kapatabilirsin."
                    activeMode == BuildToolMode.FENCE_GATE ->
                        "Çit Kapısı seçili. Yerleştirmek için 'Ekle'yi aç veya mevcut kapıya basılı tut."
                    activeMode.isOutdoorBarrierTool && isWallAddEnabled ->
                        "Ekle açık: Sürükleyerek ${activeMode.label.lowercase()} çek (3 Parıltı). Köşeler otomatik kenetlenir."
                    activeMode.isOutdoorBarrierTool ->
                        "${activeMode.label} seçili. Çizmek için 'Ekle'yi aç veya düzenlemek için mevcut çite/duvara basılı tut."
                    isWallAddEnabled ->
                        "Ekle açık: Sürükleyerek duvar çiz. Kesişen duvarlar otomatik kenetlenir ve birleşir."
                    else ->
                        "Düzenlemek için bir duvara basılı tut (taşı, sil, oklarla uzat). Çizmek için 'Ekle'yi aç."
                }
            }
            Text(
                hintText,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Floating action bar for moving/deleting selected walls, roofs, floor tiles,
 * composite buildings (Main House / Barn / Custom cluster), or sliding/transferring doors & windows.
 */
@Composable
fun StructureEditTransformBar(
    title: String,
    subtitle: String,
    canSlideOpening: Boolean = false,
    canCycleOpening: Boolean = false,
    canNudge: Boolean = true,
    canDelete: Boolean = false,
    deleteLabel: String = "Kaldır",
    canPromoteWholeBuilding: Boolean = false,
    canExtendWall: Boolean = false,
    canAdjustWallHeight: Boolean = false,
    wallHeightLabel: String? = null,
    availableFloors: List<Int> = emptyList(),
    selectedHeightFloors: Set<Int> = emptySet(),
    onToggleHeightFloor: (Int) -> Unit = {},
    onExtendWall: (end: String, delta: Float) -> Unit = { _, _ -> },
    onWallHeightDelta: (Float) -> Unit = {},
    onCustomize: (() -> Unit)? = null,
    onSlideDelta: (Float) -> Unit = {},
    onCycleOpening: () -> Unit = {},
    onNudge: (dx: Float, dz: Float) -> Unit = { _, _ -> },
    onPromoteWholeBuilding: () -> Unit = {},
    roofStyleId: String? = null,
    roofColorId: String? = null,
    roofDetailLevel: Int = 3,
    canAdjustRoofDetail: Boolean = false,
    roofContourEdges: List<FarmRoofPolygon.RoofContourEdge> = emptyList(),
    onSelectRoofStyle: (String) -> Unit = {},
    onSelectRoofColor: (String) -> Unit = {},
    onSelectRoofDetailLevel: (Int) -> Unit = {},
    onExtendRoofEdge: (FarmRoofPolygon.RoofContourEdge) -> Unit = {},
    barrierStyleId: String? = null,
    onSelectBarrierStyle: (String) -> Unit = {},
    isFenceGate: Boolean = false,
    isFenceGateOpen: Boolean = false,
    onToggleFenceGate: (() -> Unit)? = null,
    onDelete: () -> Unit = {},
    onDone: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 6.dp,
        shadowElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .testTag("structure_edit_transform_bar")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(subtitle, fontSize = 11.sp, lineHeight = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (canDelete) {
                    IconButton(onClick = onDelete, modifier = Modifier.testTag("structure_delete_btn")) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = deleteLabel, tint = MaterialTheme.colorScheme.error)
                    }
                }
                IconButton(onClick = onDone, modifier = Modifier.testTag("structure_done_btn")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                }
            }
            if (availableFloors.isNotEmpty() || canAdjustWallHeight) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    items(availableFloors, key = { it }) { fl ->
                        val active = fl in selectedHeightFloors
                        BuildChip(
                            label = "$fl. Kat",
                            icon = Icons.Rounded.Layers,
                            selected = active,
                            testTag = "building_height_floor_$fl",
                            onClick = { onToggleHeightFloor(fl) }
                        )
                    }
                    if (canAdjustWallHeight) {
                        item {
                            BuildChip(
                                label = "Boy −",
                                icon = Icons.Rounded.ArrowDownward,
                                selected = false,
                                testTag = "wall_height_dec_btn",
                                onClick = { onWallHeightDelta(-0.3f) }
                            )
                        }
                        if (!wallHeightLabel.isNullOrBlank()) {
                            item {
                                Text(
                                    wallHeightLabel,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            }
                        }
                        item {
                            BuildChip(
                                label = "Boy +",
                                icon = Icons.Rounded.ArrowUpward,
                                selected = false,
                                testTag = "wall_height_inc_btn",
                                onClick = { onWallHeightDelta(0.3f) }
                            )
                        }
                    }
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                if (onCustomize != null) {
                    item {
                        BuildChip(
                            label = "Özelleştir",
                            icon = Icons.Rounded.AutoAwesome,
                            selected = true,
                            testTag = "structure_customize_btn",
                            onClick = onCustomize
                        )
                    }
                }
                if (isFenceGate && onToggleFenceGate != null) {
                    item {
                        BuildChip(
                            label = if (isFenceGateOpen) "Açık · Kapat" else "Kapalı · Aç",
                            icon = if (isFenceGateOpen) Icons.Rounded.MeetingRoom else Icons.Rounded.Lock,
                            selected = isFenceGateOpen,
                            testTag = "fence_gate_toggle_btn",
                            onClick = onToggleFenceGate
                        )
                    }
                }
                if (canExtendWall) {
                    item { BuildChip("◀ Baş Uzat", Icons.AutoMirrored.Rounded.ArrowBack, false, testTag = "wall_extend_start_btn") { onExtendWall("start", -0.5f) } }
                    item { BuildChip("Son Uzat ▶", Icons.AutoMirrored.Rounded.ArrowForward, false, testTag = "wall_extend_end_btn") { onExtendWall("end", 0.5f) } }
                }
                if (canSlideOpening) {
                    item {
                        BuildChip("◀ Kaydır", Icons.AutoMirrored.Rounded.ArrowBack, false) { onSlideDelta(-0.14f) }
                    }
                    item {
                        BuildChip("Kaydır ▶", Icons.AutoMirrored.Rounded.ArrowForward, false) { onSlideDelta(0.14f) }
                    }
                }
                if (canCycleOpening) {
                    item {
                        BuildChip("Türü Değiştir", Icons.Rounded.SwapHoriz, false, onClick = onCycleOpening)
                    }
                }
                if (canNudge) {
                    item { BuildChip("Sol", Icons.AutoMirrored.Rounded.ArrowBack, false) { onNudge(-1.0f, 0f) } }
                    item { BuildChip("İleri", Icons.Rounded.ArrowUpward, false) { onNudge(0f, -1.0f) } }
                    item { BuildChip("Geri", Icons.Rounded.ArrowDownward, false) { onNudge(0f, 1.0f) } }
                    item { BuildChip("Sağ", Icons.AutoMirrored.Rounded.ArrowForward, false) { onNudge(1.0f, 0f) } }
                }
                if (canPromoteWholeBuilding) {
                    item {
                        BuildChip("Tüm Bina", Icons.Rounded.OpenWith, false, onClick = onPromoteWholeBuilding)
                    }
                }
            }
            if (barrierStyleId != null) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    items(com.example.data.model.HouseWallSegment.OUTDOOR_BARRIER_PRESETS, key = { it.first }) { (styleId, label) ->
                        val styleIcon = when (styleId) {
                            "fence_iron" -> Icons.Rounded.GridOn
                            "fence_gate" -> Icons.Rounded.MeetingRoom
                            "garden_wall" -> Icons.Rounded.Layers
                            "hedge_fence" -> Icons.Rounded.Park
                            "hedge_flower" -> Icons.Rounded.LocalFlorist
                            else -> Icons.Rounded.Fence
                        }
                        CompactOptionPill(
                            label = label,
                            selected = barrierStyleId == styleId,
                            icon = styleIcon,
                            testTag = "barrier_style_$styleId",
                            onClick = { onSelectBarrierStyle(styleId) }
                        )
                    }
                }
            }
            if (roofStyleId != null) {
                val roofStyles = listOf(
                    "gable_x" to "Beşik X",
                    "gable_z" to "Beşik Z",
                    "hip" to "Kırma",
                    "flat" to "Düz Dam"
                )
                val roofColors = listOf(
                    Triple("brick", "Kiremit", MaterialTheme.colorScheme.error),
                    Triple("slate", "Arduvaz", MaterialTheme.colorScheme.outline),
                    Triple("wood", "Ahşap", MaterialTheme.colorScheme.tertiary),
                    Triple("moss", "Yosun", MaterialTheme.colorScheme.secondary)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    items(roofStyles, key = { it.first }) { (styleId, label) ->
                        CompactOptionPill(
                            label = label,
                            selected = roofStyleId == styleId,
                            icon = Icons.Rounded.Roofing,
                            testTag = "roof_style_$styleId",
                            onClick = { onSelectRoofStyle(styleId) }
                        )
                    }
                    items(roofColors, key = { it.first }) { (colId, label, dot) ->
                        CompactOptionPill(
                            label = label,
                            selected = roofColorId == colId,
                            leadingDotColor = dot,
                            testTag = "roof_color_$colId",
                            onClick = { onSelectRoofColor(colId) }
                        )
                    }
                }
                if (canAdjustRoofDetail) {
                    val detailLevels = listOf(
                        1 to "1 · Kaba",
                        2 to "2 · Dengeli",
                        3 to "3 · Detaylı"
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.testTag("roof_detail_row")
                    ) {
                        item {
                            Text(
                                text = "Detay:",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(end = 2.dp)
                            )
                        }
                        items(detailLevels, key = { it.first }) { (level, label) ->
                            CompactOptionPill(
                                label = label,
                                selected = roofDetailLevel == level,
                                fontSize = 12.sp,
                                testTag = "roof_detail_$level",
                                onClick = { onSelectRoofDetailLevel(level) }
                            )
                        }
                    }
                }
                if (roofContourEdges.isNotEmpty()) {
                    val sortedEdges = remember(roofContourEdges) {
                        roofContourEdges.sortedWith(
                            compareByDescending<FarmRoofPolygon.RoofContourEdge> { it.isConcave }
                                .thenByDescending { it.isManualExtension }
                                .thenByDescending { it.length }
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        items(sortedEdges.size, key = { i -> "${i}_${sortedEdges[i].side}_${sortedEdges[i].coord}_${sortedEdges[i].span0}" }) { idx ->
                            val edge = sortedEdges[idx]
                            val sideLabel = when (edge.side) {
                                FarmRoofPolygon.EdgeSide.NORTH -> "Kuzey"
                                FarmRoofPolygon.EdgeSide.SOUTH -> "Güney"
                                FarmRoofPolygon.EdgeSide.WEST -> "Batı"
                                FarmRoofPolygon.EdgeSide.EAST -> "Doğu"
                            }
                            val chipLabel = when {
                                edge.isConcave -> "İç Veranda $sideLabel +1m"
                                edge.isManualExtension -> "Veranda $sideLabel +1m"
                                else -> "$sideLabel Uzat +1m"
                            }
                            CompactOptionPill(
                                label = chipLabel,
                                selected = edge.isConcave,
                                icon = Icons.Rounded.Add,
                                testTag = "roof_extend_${edge.side.name.lowercase()}_$idx",
                                onClick = { onExtendRoofEdge(edge) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomizeModeOverlayBar(
    modeTitle: String,
    label: String,
    dimensionText: String = "",
    activeAxisLabel: String? = null,
    hasChanges: Boolean,
    canReset: Boolean = false,
    onReset: () -> Unit = {},
    onCancel: () -> Unit,
    onApply: () -> Unit,
    modifier: Modifier = Modifier,
    isCollapsed: Boolean = false,
    onToggleCollapsed: (() -> Unit)? = null,
    extraContent: (@Composable () -> Unit)? = null
) {
    val density = LocalDensity.current
    val panelStartPad = 8.dp
    val panelEndPad = if (onToggleCollapsed != null) 14.dp else 8.dp
    val handleVisualWidth = 22.dp
    val handleVisualHeight = 44.dp
    val handleTouchWidth = 34.dp
    val handleTouchHeight = 48.dp
    var expandedPanelHeightPx by remember { mutableIntStateOf(0) }
    val collapseProgress by animateFloatAsState(
        targetValue = if (isCollapsed && onToggleCollapsed != null) 1f else 0f,
        animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
        label = "customizePanelCollapse"
    )
    val lockedHeightModifier = if (isCollapsed && expandedPanelHeightPx > 0) {
        Modifier.height(with(density) { expandedPanelHeightPx.toDp() })
    } else {
        Modifier
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(top = 2.dp, bottom = 6.dp)
            .then(lockedHeightModifier)
    ) {
        val containerWidth = maxWidth
        if (collapseProgress < 0.995f) {
            val panelShape = RoundedCornerShape(18.dp)
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                shape = panelShape,
                tonalElevation = 6.dp,
                shadowElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = panelStartPad, end = panelEndPad)
                    .graphicsLayer {
                        val travelPx = size.width + with(density) { panelStartPad.toPx() }
                        translationX = -collapseProgress * travelPx
                    }
                    .onSizeChanged { size ->
                        if (!isCollapsed && size.height > 0) {
                            expandedPanelHeightPx = size.height
                        }
                    }
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.48f), panelShape)
                    .testTag("customize_mode_bar")
            ) {
                Column(
                    modifier = Modifier.padding(
                        start = 10.dp,
                        end = if (onToggleCollapsed != null) 18.dp else 10.dp,
                        top = 6.dp,
                        bottom = 6.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = modeTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (dimensionText.isNotBlank()) {
                            Surface(
                                color = if (activeAxisLabel != null) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.testTag("customize_dimension_badge")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    if (activeAxisLabel != null) {
                                        Text(
                                            text = activeAxisLabel,
                                            fontSize = 11.sp,
                                            lineHeight = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(
                                        text = dimensionText,
                                        fontSize = 12.sp,
                                        lineHeight = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                    extraContent?.invoke()
                    Text(
                        text = "3B tutamaçları sürükle · İki parmakla çevir ve yakınlaştır",
                        fontSize = 12.sp,
                        lineHeight = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onCancel)
                                .testTag("customize_cancel_btn")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "İptal",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                        if (canReset) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1.1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onReset)
                                    .testTag("customize_reset_btn")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "Varsayılan",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        Surface(
                            color = if (hasChanges) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onApply)
                                .testTag("customize_apply_btn")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Uygula",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (hasChanges) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        if (onToggleCollapsed != null) {
            val expandedCenterX = containerWidth - panelEndPad
            val expandedOffsetX = expandedCenterX - (handleTouchWidth / 2f)
            val currentOffsetX = expandedOffsetX * (1f - collapseProgress)
            val visualPillShiftX = -((handleTouchWidth - handleVisualWidth) / 2f) * collapseProgress
            val startCorner = 11.dp * (1f - collapseProgress)
            val handleShape = RoundedCornerShape(
                topStart = startCorner,
                bottomStart = startCorner,
                topEnd = 11.dp,
                bottomEnd = 11.dp
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = currentOffsetX)
                    .size(width = handleTouchWidth, height = handleTouchHeight)
                    .clickable(onClick = onToggleCollapsed)
                    .testTag("customize_collapse_handle")
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                    shape = handleShape,
                    tonalElevation = 6.dp,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .offset(x = visualPillShiftX)
                        .size(width = handleVisualWidth, height = handleVisualHeight)
                        .border(
                            width = 1.2.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
                            shape = handleShape
                        )
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = if (isCollapsed) Icons.Rounded.ChevronRight else Icons.Rounded.ChevronLeft,
                            contentDescription = if (isCollapsed) "Özelleştirme panelini aç" else "Özelleştirme panelini gizle",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun CompactOptionPill(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    leadingDotColor: Color? = null,
    fontSize: androidx.compose.ui.unit.TextUnit = 12.sp,
    fontWeight: FontWeight? = null,
    horizontalPadding: androidx.compose.ui.unit.Dp = 8.dp,
    verticalPadding: androidx.compose.ui.unit.Dp = 4.dp,
    testTag: String? = null,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(8.dp)
    val bgColor = when {
        !enabled -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f)
        selected -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val fgColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
        selected -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    Surface(
        color = bgColor,
        shape = shape,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(shape)
            .border(
                width = if (selected) 1.3.dp else 0.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = shape
            )
            .clickable(enabled = enabled, onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = horizontalPadding, vertical = verticalPadding)
        ) {
            if (leadingDotColor != null) {
                Box(
                    modifier = Modifier
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(leadingDotColor)
                        .border(0.8.dp, Color.Black.copy(alpha = 0.25f), CircleShape)
                )
                Spacer(modifier = Modifier.width(4.dp))
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = label,
                fontSize = fontSize,
                lineHeight = fontSize * 1.18f,
                fontWeight = fontWeight ?: if (selected) FontWeight.Bold else FontWeight.Medium,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BuildChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String? = null,
    onClick: () -> Unit
) {
    CompactOptionPill(
        label = label,
        selected = selected,
        icon = icon,
        fontSize = 12.sp,
        testTag = testTag,
        onClick = onClick
    )
}

@Composable
fun GraphicsQualityDialog(
    current: GraphicsQuality,
    currentFpsCap: Int = 0,
    renderStats: Farm3DRenderStats? = null,
    onSelect: (GraphicsQuality) -> Unit,
    onSelectFpsCap: (Int) -> Unit = {},
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Speed, contentDescription = null) },
        title = { Text("Grafik Kalitesi") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    GraphicsQuality.entries.forEach { q ->
                        val chosen = q == current
                        Surface(
                            color = if (chosen) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    width = if (chosen) 1.3.dp else 0.8.dp,
                                    color = if (chosen) MaterialTheme.colorScheme.primary else AvluSurfaceTokens.cardBorderColor,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { onSelect(q) }
                                .testTag("graphics_quality_${q.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(q.label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    Text(q.shortHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (chosen) {
                                    Icon(Icons.Rounded.Check, contentDescription = "Seçili", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "Kare Hızı (FPS)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0 to "Otomatik", 30 to "30 FPS", 60 to "60 FPS").forEach { (cap, label) ->
                        CompactOptionPill(
                            label = label,
                            selected = currentFpsCap == cap,
                            modifier = Modifier.weight(1f),
                            testTag = "graphics_fps_$cap",
                            onClick = { onSelectFpsCap(cap) }
                        )
                    }
                }

                if (renderStats != null) {
                    val cpuMb = renderStats.cachedCpuBytes / (1024f * 1024f)
                    val gpuMb = renderStats.gpuBytes / (1024f * 1024f)
                    val glKind = if (renderStats.isSoftwareGl) "Yazılım GL" else "Donanım GL"
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.8.dp, AvluSurfaceTokens.cardBorderColor, RoundedCornerShape(12.dp))
                            .testTag("graphics_diagnostics_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Canlı Tanılama · $glKind",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "FPS: ${if (renderStats.measuredFps > 0) renderStats.measuredFps else "--"} / hedef ${renderStats.targetFps} · Aktör: ${renderStats.activeSkinnedActors} çizildi, ${renderStats.culledActors} gizlendi",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "GLB: ${renderStats.cachedModelCount} CPU (${"%.1f".format(cpuMb)} MiB) · ${renderStats.gpuUploadedCount} GPU (${"%.1f".format(gpuMb)} MiB)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Kapat") } }
    )
}
