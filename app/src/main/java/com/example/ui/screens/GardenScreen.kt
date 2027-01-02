package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Architecture
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.FormatPaint
import androidx.compose.material.icons.rounded.Grass
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Roofing
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.withWheelbarrowParking
import com.example.data.model.AvatarEmote
import com.example.data.model.CameraPoseSnapshot
import com.example.data.model.ChatRoom
import com.example.data.model.CropHealthState
import com.example.data.model.CustomizeSession
import com.example.data.model.DayPhase
import com.example.data.model.FarmLifeCatalog
import com.example.data.model.FarmSeason
import com.example.data.model.FarmTool
import com.example.data.model.FarmWeather
import com.example.data.model.ModelCustomSpec
import com.example.data.model.ModelCustomizationCatalog
import com.example.viewmodel.updateWallOpeningCustomSpec
import com.example.data.model.GardenAtmosphere
import com.example.data.model.GardenCatalog
import com.example.data.model.GardenClockEngine
import com.example.data.model.GardenDecor
import com.example.data.model.floorLevel
import com.example.data.model.GardenPlot
import com.example.data.model.isFertilized
import com.example.data.model.shouldResetSoil
import com.example.data.model.OfflineRoutine
import com.example.data.model.SocialActivity
import com.example.data.model.UiState
import com.example.ui.farm3d.cameraRelativeStep
import com.example.ui.farm3d.WallMount
import com.example.ui.farm3d.mountBounds
import com.example.ui.farm3d.attachDecor
import com.example.ui.farm3d.resolveWallDecor
import com.example.ui.farm3d.inferWallMount
import com.example.ui.farm3d.isWallMountedDecor
import com.example.ui.farm3d.carriedActionAllowed
import com.example.ui.farm3d.Farm3DHitResult
import com.example.ui.farm3d.Farm3DSceneState
import com.example.ui.farm3d.Farm3DWorld
import com.example.ui.farm3d.Farm3DWorldView
import com.example.ui.farm3d.WellDrawRun
import com.example.ui.farm3d.WellDrawTimeline
import com.example.viewmodel.BUCKET_MAX_CHARGES
import com.example.ui.farm3d.FarmAudioManager
import com.example.ui.farm3d.FarmHaptic
import com.example.ui.farm3d.FarmSfx
import com.example.ui.theme.SparkleGoldDark
import com.example.ui.theme.SparkleGoldLight
import com.example.ui.theme.ThemeMode
import com.example.viewmodel.GardenViewModel
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import com.example.data.local.AvluPreferences
import com.example.data.model.AnchoredBubbleTarget
import com.example.data.model.BuildToolMode
import com.example.data.model.CoffeeTableTreat
import com.example.data.model.CustomRoofSpec
import com.example.data.model.GraphicsQuality
import com.example.data.model.HouseFloorOverride
import com.example.data.model.BASE_WALLS_INIT_MARKER
import com.example.data.model.HouseWallSegment
import com.example.data.model.ReadyMeal
import com.example.data.model.ServedMeal
import com.example.data.model.WALL_FINISH_WOOD_PANEL
import com.example.data.model.WHEELBARROW_LOGS_KEY
import com.example.data.model.WardrobeCatalog
import com.example.data.model.availableServeTargets
import com.example.data.model.diffWallFinishes
import com.example.data.model.cycleHouseFloor
import com.example.data.model.resolveSingleBubbleActionKey
import com.example.data.model.wallPaintCost
import com.example.ui.farm3d.AnchorWorldTarget
import com.example.ui.farm3d.WallDragPreview
import com.example.ui.farm3d.isParkedWheelbarrowNearLogPile
import com.example.viewmodel.addCustomRoofAt
import com.example.viewmodel.updateCustomRoofDetailLevel
import com.example.viewmodel.addOpeningToWall
import com.example.viewmodel.chopForestTree
import com.example.viewmodel.fellForestTree
import com.example.viewmodel.clearYardPile
import com.example.viewmodel.claimTvRemote
import com.example.viewmodel.commitCustomWall
import com.example.viewmodel.setOutdoorBarrierStyle
import com.example.viewmodel.consumeCoffeeTableTreat
import com.example.viewmodel.consumeGardenWaterCharge
import com.example.viewmodel.cycleWallOpeningById
import com.example.viewmodel.demolishCustomWallById
import com.example.viewmodel.removeWallOpeningAt
import com.example.viewmodel.depositLogsToWoodshed
import com.example.viewmodel.equipWardrobeItem
import com.example.viewmodel.loadFireplaceWood
import com.example.viewmodel.toggleHouseLights
import com.example.viewmodel.moveBarnBy
import com.example.viewmodel.moveCustomBuildingBy
import com.example.viewmodel.moveCustomRoofBy
import com.example.viewmodel.moveCustomWallBy
import com.example.viewmodel.moveFloorTileTo
import com.example.viewmodel.moveHouseBy
import com.example.viewmodel.moveRoomClusterBy
import com.example.viewmodel.deleteBuildingOrRoomCluster
import com.example.viewmodel.resizeCustomWallEndpoint
import com.example.viewmodel.setBuildingFloorWallsHeight
import com.example.viewmodel.setWallHeight
import com.example.viewmodel.paintFloorTile
import com.example.viewmodel.pickupForestLogs
import com.example.viewmodel.addHouseFloor
import com.example.viewmodel.cleanupOrphanCurtains
import com.example.viewmodel.deleteHouseFloor
import com.example.viewmodel.floorDeleteImpact
import com.example.viewmodel.setStairTargetFloor
import com.example.viewmodel.transferServedMealFromFridge
import com.example.viewmodel.placeSecondFloorSlab
import com.example.viewmodel.remainingBucketAfterBarrelPour
import com.example.viewmodel.KITCHEN_BARREL_CAPACITY
import com.example.viewmodel.GARDEN_BARREL_CAPACITY
import com.example.viewmodel.pourWaterBucketInto
import com.example.viewmodel.refillCornerBowl
import com.example.viewmodel.refillWateringCanFromBarrel
import com.example.viewmodel.WATERING_CAN_MAX_CHARGES
import com.example.viewmodel.extendCustomRoofEdge
import com.example.viewmodel.releaseTvRemote
import com.example.viewmodel.removeCustomRoofById
import com.example.viewmodel.removeFloorTile
import com.example.viewmodel.setCustomRoofStyleAndColor
import com.example.viewmodel.validateFloor2WallPlacement
import com.example.viewmodel.commitWallPaintDraft
import com.example.viewmodel.consumeServedMeal
import com.example.viewmodel.serveReadyMeal
import com.example.viewmodel.setFridgeOpen
import com.example.viewmodel.setParkedWheelbarrowLogs
import com.example.viewmodel.setRidingHorseState
import com.example.viewmodel.setTvOn
import com.example.viewmodel.slideWallOpening
import com.example.viewmodel.startCookingJob
import com.example.viewmodel.takeWaterBucketFromWell
import com.example.viewmodel.tickCookingJobs
import com.example.viewmodel.toggleCurtainOpen
import com.example.viewmodel.toggleFenceGate
import com.example.viewmodel.togglePropOpen
import com.example.viewmodel.toggleSprinkler
import com.example.viewmodel.toggleModularWindowGroup
import com.example.viewmodel.transferWallOpeningToWall
import com.example.viewmodel.unlockWardrobeItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Default furnished 3D starter items so every room (Living, Bedroom, Kitchen, Bath, Barn)
 * and yard immediately looks alive & interactive even for existing chats.
 */
private fun defaultRoomStarterDecor(hasHall: Boolean = true, hox: Float = 0f, hoz: Float = 0f): List<GardenDecor> = listOf(
    GardenDecor(id = "std_fireplace", accessoryId = "fireplace", posX = 0.230, posY = 0.304, zone = "house", level = 1L),
    GardenDecor(id = "std_tv", accessoryId = "tv_stand", posX = 0.340, posY = 0.306, zone = "house", level = 1L),
    GardenDecor(id = "std_sofa", accessoryId = "cozy_sofa", posX = 0.280, posY = 0.402, zone = "house", rotationDeg = 180.0, level = 1L),
    GardenDecor(id = "std_table", accessoryId = "coffee_table", posX = 0.280, posY = 0.358, zone = "house", level = 1L),
    GardenDecor(id = "std_bed", accessoryId = "double_bed", posX = 0.273, posY = 0.165, zone = "house", level = 1L),
    GardenDecor(id = "std_wardrobe", accessoryId = "wardrobe", posX = 0.180, posY = 0.145, zone = "house", level = 1L),
    GardenDecor(id = "std_kitchen", accessoryId = "kitchen_counter", posX = 0.505, posY = 0.308, zone = "house", level = 1L),
    GardenDecor(id = "std_kitchen_barrel", accessoryId = "kitchen_water_barrel", posX = 0.605, posY = 0.395, zone = "house", level = 1L),
    GardenDecor(id = "std_bath", accessoryId = "bathtub", posX = 0.455, posY = 0.152, zone = "house", level = 1L),
    GardenDecor(id = "std_sink", accessoryId = "bathroom_sink", posX = 0.538, posY = 0.142, zone = "house", level = 1L),
    GardenDecor(id = "std_toilet", accessoryId = "toilet", posX = 0.602, posY = 0.148, zone = "house", level = 1L),
    GardenDecor(id = "std_rug_living", accessoryId = "rug_living", posX = 0.2733, posY = 0.3679, zone = "house", level = 1L),
    GardenDecor(id = "std_rug_bedroom", accessoryId = "rug_bedroom", posX = 0.2733, posY = 0.2036, zone = "house", level = 1L),
    GardenDecor(id = "std_rug_bathroom", accessoryId = "rug_bathroom", posX = 0.5133, posY = 0.2143, zone = "house", level = 1L),
    GardenDecor(id = "std_nightstand_l", accessoryId = "nightstand", posX = 0.2150, posY = 0.1482, zone = "house", level = 1L),
    GardenDecor(id = "std_nightstand_r", accessoryId = "nightstand", posX = 0.3317, posY = 0.1482, zone = "house", level = 1L),
    GardenDecor(id = "std_art_botanical", accessoryId = "wall_art_botanical", posX = 0.3600, posY = 0.1293, zone = "house", level = 1L),
    GardenDecor(id = "std_art_landscape", accessoryId = "wall_art_landscape", posX = 0.1617, posY = 0.3696, zone = "house", rotationDeg = 90.0, level = 1L),
    GardenDecor(id = "std_bath_mirror", accessoryId = "bathroom_mirror", posX = 0.5483, posY = 0.1300, zone = "house", level = 1L),
    GardenDecor(id = "std_shower_head", accessoryId = "shower_head", posX = 0.4683, posY = 0.1336, zone = "house", level = 1L),
    GardenDecor(id = "std_towel_shelf", accessoryId = "towel_shelf", posX = 0.6247, posY = 0.2018, zone = "house", rotationDeg = -90.0, level = 1L),
    GardenDecor(id = "std_retro_fridge", accessoryId = "retro_fridge", posX = 0.6140, posY = 0.3446, zone = "house", rotationDeg = -90.0, level = 1L),
    GardenDecor(id = "std_upper_cabinet", accessoryId = "upper_cabinet", posX = 0.6233, posY = 0.3911, zone = "house", rotationDeg = -90.0, level = 1L),
    GardenDecor(id = "std_range_hood", accessoryId = "range_hood", posX = 0.6220, posY = 0.3114, zone = "house", rotationDeg = -90.0, level = 1L),
    GardenDecor(id = "std_bookshelf", accessoryId = "bookshelf", posX = 0.1700, posY = 0.4136, zone = "house", rotationDeg = 90.0, level = 1L),
    GardenDecor(id = "std_kitchen_chair", accessoryId = "kitchen_chair", posX = 0.555, posY = 0.3875, zone = "house", level = 1L),
    GardenDecor(id = "std_light_switch", accessoryId = "light_switch", posX = 0.4267, posY = 0.2821, zone = "house", level = 1L),
    GardenDecor(id = "std_hay", accessoryId = "hay_bale", posX = 0.870, posY = 0.210, zone = "barn", level = 1L),
    GardenDecor(id = "std_trough", accessoryId = "water_trough", posX = 0.765, posY = 0.335, zone = "barn", level = 1L),
    GardenDecor(id = "std_well", accessoryId = "wishing_well", posX = 0.090, posY = 0.875, zone = "garden", level = 1L),
    GardenDecor(id = "std_garden_barrel", accessoryId = "garden_water_barrel", posX = 0.212, posY = 0.560, zone = "garden", level = 1L),
    GardenDecor(id = "std_woodshed", accessoryId = "woodshed", posX = 0.088, posY = 0.460, zone = "garden", level = 1L),
    GardenDecor(id = "std_wheelbarrow", accessoryId = "wheelbarrow", posX = 0.126, posY = 0.506, zone = "garden", level = 1L),
    GardenDecor(id = "std_feed_bowl", accessoryId = "corner_feed_bowl", posX = 0.672, posY = 0.490, zone = "garden", level = 1L),
    GardenDecor(id = "std_water_bowl", accessoryId = "corner_water_bowl", posX = 0.708, posY = 0.490, zone = "garden", level = 1L),
    GardenDecor(id = "std_apple", accessoryId = "tree_apple", posX = 0.085, posY = 0.650, zone = "garden", level = 1L),
    GardenDecor(id = "std_cherry", accessoryId = "tree_cherry", posX = 0.830, posY = 0.717, zone = "garden", level = 1L)
).map { decor ->
    if (hasHall) com.example.data.model.HouseStarterLayout.applyToSeed(decor, hox, hoz)
    else if (decor.zone == "house") decor.copy(
        posX = (decor.posX + hox / 30.0).coerceIn(0.01, 0.99),
        posY = (decor.posY + hoz / 28.0).coerceIn(0.01, 0.99)
    ) else decor
}

@Composable
fun GardenScreen(
    viewModel: GardenViewModel,
    availableChats: List<ChatRoom>,
    onSelectChatId: (String) -> Unit,
    currentUserName: String,
    appThemeMode: ThemeMode,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onExitTesterMode: (() -> Unit)? = null,
    onEnterTesterMode: (() -> Unit)? = null
) {
    if (showBackButton) {
        BackHandler(onBack = onBack)
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val chatState by viewModel.chatState.collectAsStateWithLifecycle()
    val plots by viewModel.plotsState.collectAsStateWithLifecycle()
    val serverDecorItems by viewModel.decorState.collectAsStateWithLifecycle()
    val avatarsList by viewModel.avatarsState.collectAsStateWithLifecycle()
    val pets by viewModel.petsState.collectAsStateWithLifecycle()
    val gardenMessage by viewModel.gardenMessage.collectAsStateWithLifecycle()
    val weatherTempC by viewModel.weatherTempC.collectAsStateWithLifecycle()
    val windSpeedKmh by viewModel.windSpeedKmh.collectAsStateWithLifecycle()
    val readyMealNotification by viewModel.readyMealNotification.collectAsStateWithLifecycle()
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
    val canRedo by viewModel.canRedo.collectAsStateWithLifecycle()
    val testerSeasonOverride by viewModel.testerSeasonOverride.collectAsStateWithLifecycle()
    val testerWeatherOverride by viewModel.testerWeatherOverride.collectAsStateWithLifecycle()
    val testerPhaseOverride by viewModel.testerPhaseOverride.collectAsStateWithLifecycle()
    var showTesterControls by remember { mutableStateOf(false) }

    val preferences = remember(context) { AvluPreferences(context) }
    val userSettings by preferences.settings.collectAsStateWithLifecycle(initialValue = com.example.data.local.UserSettings())
    val graphicsQuality = userSettings.graphicsQuality

    val chat = (chatState as? UiState.Success)?.data ?: availableChats.firstOrNull()
    val currentUid = viewModel.currentUserId
    val systemDark = isSystemInDarkTheme()
    val isDarkApp = when (appThemeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
    }

    var atlas by remember { mutableStateOf<FarmSpriteAtlas?>(null) }
    LaunchedEffect(context) {
        atlas = FarmSpriteCache.loadCore(context)
    }

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    LaunchedEffect(chat?.id, plots, nowMs) {
        if (chat != null) viewModel.resetExpiredSoil(plots, nowMs)
    }

    LaunchedEffect(chat?.id, pets.size) {
        if (chat == null || pets.isEmpty()) return@LaunchedEffect
        while (true) {
            delay(22_000L)
            chat?.let { viewModel.advancePetRoutines(it) }
        }
    }

    // Background non-blocking stove timer tick (wakes right at earliest finishAtMs for immediate per-dish notification)
    LaunchedEffect(chat?.id, chat?.activeCookingData) {
        val activeChat = chat ?: return@LaunchedEffect
        if (activeChat.activeCookingData.isEmpty()) return@LaunchedEffect
        viewModel.tickCookingJobs(activeChat, System.currentTimeMillis())
        while (true) {
            val liveChat = (viewModel.chatState.value as? UiState.Success)?.data ?: activeChat
            if (liveChat.activeCookingData.isEmpty()) break
            val now = System.currentTimeMillis()
            val earliest = liveChat.activeCookingData
                .mapNotNull { com.example.data.model.ActiveCookingJob.decode(it)?.finishAtMs }
                .minOrNull() ?: (now + 1_000L)
            val waitMs = (earliest - now).coerceIn(100L, 1_000L)
            delay(waitMs)
            val afterChat = (viewModel.chatState.value as? UiState.Success)?.data ?: liveChat
            if (afterChat.activeCookingData.isEmpty()) break
            viewModel.tickCookingJobs(afterChat, System.currentTimeMillis())
        }
    }

    // Strict 6-hour sun/moon cycle, overridden instantly only inside offline Test Bahçesi mode
    val atmosphere = remember(nowMs, viewModel.isTesterMode, testerPhaseOverride) {
        val override = if (viewModel.isTesterMode) testerPhaseOverride else null
        when (override) {
            DayPhase.DAWN -> GardenAtmosphere(
                phase = DayPhase.DAWN,
                cycleProgress = 0.065f,
                isNightVisual = false,
                lightGlowStrength = 0.45f,
                overlayColor = Color(0x36FFB478),
                label = "Şafak (Test)",
                remainingPhaseMinutes = 0
            )
            DayPhase.DAY -> GardenAtmosphere(
                phase = DayPhase.DAY,
                cycleProgress = 0.30f,
                isNightVisual = false,
                lightGlowStrength = 0f,
                overlayColor = Color(0x0AFFD580),
                label = "Gündüz (Test)",
                remainingPhaseMinutes = 0
            )
            DayPhase.DUSK -> GardenAtmosphere(
                phase = DayPhase.DUSK,
                cycleProgress = 0.57f,
                isNightVisual = false,
                lightGlowStrength = 0.65f,
                overlayColor = Color(0x42E88C4B),
                label = "Gün Batımı (Test)",
                remainingPhaseMinutes = 0
            )
            DayPhase.NIGHT -> GardenAtmosphere(
                phase = DayPhase.NIGHT,
                cycleProgress = 0.80f,
                isNightVisual = true,
                lightGlowStrength = 1f,
                overlayColor = Color(0x6E131D33),
                label = "Gece (Test)",
                remainingPhaseMinutes = 0
            )
            null -> GardenClockEngine.computeAtmosphere("auto", nowMs)
        }
    }
    val season = remember(nowMs, viewModel.isTesterMode, testerSeasonOverride) {
        if (viewModel.isTesterMode) testerSeasonOverride ?: FarmSeason.current(nowMs) else FarmSeason.current(nowMs)
    }
    val weather = remember(chat?.gardenWeather, viewModel.isTesterMode, testerWeatherOverride) {
        val raw = if (viewModel.isTesterMode) testerWeatherOverride ?: chat?.gardenWeather ?: "sunny" else chat?.gardenWeather ?: "sunny"
        FarmWeather.byId(raw)
    }
    val (farmLevel, _) = remember(chat?.gardenXp) { FarmLifeCatalog.levelFromXp(chat?.gardenXp ?: 0L) }

    // Lightweight procedural audio + haptic feedback engine (zero external files or permissions)
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val audioManager = remember(context) { FarmAudioManager(context) }
    var soundEnabled by remember { mutableStateOf(audioManager.isSoundEnabled) }
    val lastStepPos = remember { floatArrayOf(Float.NaN, Float.NaN) } // live walking position

    LaunchedEffect(weather.id, atmosphere.isNightVisual) {
        audioManager.updateAtmosphere(weather.id, atmosphere.isNightVisual)
    }
    DisposableEffect(lifecycleOwner, audioManager) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> audioManager.onResume()
                Lifecycle.Event.ON_PAUSE -> audioManager.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            audioManager.onResume()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            audioManager.release()
        }
    }

    // 4-stage roof mode: "closed" | "cutaway" | "open" | "full_cutaway" (guard against stale Firestore echoes after local tap)
    var roofMode by remember(chat?.id) { mutableStateOf(chat?.roofMode?.ifBlank { "cutaway" } ?: "cutaway") }
    var isViewMenuOpen by remember { mutableStateOf(false) }
    var selectedFloor by remember(chat?.id) { mutableIntStateOf(1) }
    var showRoofPreview by remember(chat?.id) { mutableStateOf(false) }
    var selfFloor by remember(chat?.id) { mutableIntStateOf(1) }
    var selfTargetFloor by remember(chat?.id) { mutableIntStateOf(1) }
    var floor1RoofMode by remember(chat?.id) { mutableStateOf(chat?.roofMode?.ifBlank { "cutaway" } ?: "cutaway") }
    var lastLocalRoofChangeMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(chat?.roofMode) {
        val remote = chat?.roofMode?.takeIf { it in listOf("closed", "cutaway", "open", "full_cutaway") } ?: return@LaunchedEffect
        if (System.currentTimeMillis() - lastLocalRoofChangeMs > 2800L) {
            roofMode = remote
            if (selectedFloor == 1 && !showRoofPreview) {
                floor1RoofMode = remote
            } else if (remote != "closed" && showRoofPreview) {
                showRoofPreview = false
                floor1RoofMode = remote
            }
        }
    }

    fun cycleRoofMode() {
        val next = when (roofMode) {
            "closed" -> "cutaway"
            "cutaway" -> "open"
            "open" -> "full_cutaway"
            else -> "closed"
        }
        lastLocalRoofChangeMs = System.currentTimeMillis()
        roofMode = next
        if (selectedFloor == 1) floor1RoofMode = next
        if (showRoofPreview && next != "closed") {
            showRoofPreview = false
        }
        if (next == "closed" || next == "cutaway") {
            audioManager.playRecorded("curtain", 0.36f)
        }
        viewModel.setRoofMode(next)
    }

    fun cycleFloorMode(built: Int) {
        val safeBuilt = built.coerceIn(1, com.example.data.model.MAX_HOUSE_FLOORS)
        val prevFloor = selectedFloor
        val prevRoofPreview = showRoofPreview
        when {
            !prevRoofPreview && prevFloor < safeBuilt -> {
                if (prevFloor <= 1) floor1RoofMode = roofMode
                selectedFloor = prevFloor + 1
                showRoofPreview = false
                if (roofMode == "closed") {
                    lastLocalRoofChangeMs = System.currentTimeMillis()
                    roofMode = "cutaway"
                    viewModel.setRoofMode("cutaway")
                }
            }
            !prevRoofPreview -> {
                if (prevFloor <= 1) floor1RoofMode = roofMode
                selectedFloor = safeBuilt
                showRoofPreview = true
                lastLocalRoofChangeMs = System.currentTimeMillis()
                if (roofMode != "closed") {
                    roofMode = "closed"
                    audioManager.playRecorded("curtain", 0.36f)
                    viewModel.setRoofMode("closed")
                }
            }
            else -> {
                selectedFloor = 1
                showRoofPreview = false
                if (roofMode == "closed" && floor1RoofMode != "closed") {
                    lastLocalRoofChangeMs = System.currentTimeMillis()
                    roofMode = floor1RoofMode
                    audioManager.playRecorded("curtain", 0.36f)
                    viewModel.setRoofMode(floor1RoofMode)
                }
            }
        }
    }

    val houseHasHall = Farm3DWorld.houseUsesHallLayout(chat?.houseWallsData.orEmpty())
    // Room camera focus state
    var activeRoomId by remember { mutableStateOf("garden") }
    var cameraFocus by remember { mutableStateOf<Triple<Float, Float, Float>?>(Triple(0f, 3.2f, 1.0f)) }
    var cameraYaw by remember(chat?.id) { mutableFloatStateOf(0f) }
    var cameraFocusTick by remember { mutableIntStateOf(0) }

    fun focusRoom(roomId: String) {
        val room = FarmLifeCatalog.rooms.firstOrNull { it.id == roomId } ?: return
        activeRoomId = roomId
        val houseRoom = roomId in listOf("living", "bedroom", "bathroom", "kitchen", "hallway")
        val roomX = if (!houseHasHall && roomId in listOf("living", "bedroom")) -6.8f else room.camX
        cameraFocus = if (houseRoom) Triple(roomX + (chat?.houseOffsetX ?: 0.0).toFloat(),
            room.camZ + (chat?.houseOffsetZ ?: 0.0).toFloat(), room.zoom)
        else Triple(room.camX, room.camZ, room.zoom)
        cameraFocusTick++
        if (roomId != "garden" && roofMode == "closed") {
            roofMode = "cutaway"
            floor1RoofMode = "cutaway"
            selectedFloor = 1
            showRoofPreview = false
            viewModel.setRoofMode("cutaway")
        }
    }

    // Location permission launcher for real local weather
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val activeChat = chat ?: return@rememberLauncherForActivityResult
        if (granted) {
            viewModel.refreshWeatherFromLocation(context, activeChat, plots)
        } else {
            viewModel.showHint("Konum izni kapalı; şehir listesinden seçebilirsin.")
        }
    }

    // Tool & overlay states
    var isToolbarOpen by remember { mutableStateOf(false) }
    var isFarmToolsOpen by remember { mutableStateOf(false) }
    var savedToolbarOpenBeforeSubmenu by remember { mutableStateOf<Boolean?>(null) }
    var isEditMenuOpen by remember { mutableStateOf(false) }
    var isBuildMode by remember { mutableStateOf(false) }
    var isEditMode by remember { mutableStateOf(false) }
    var showBuildAddBar by remember { mutableStateOf(false) }
    var showEditAddCatalog by remember { mutableStateOf(false) }
    var activeNatureTextureId by remember { mutableStateOf<String?>(null) }

    var selectedTool by remember { mutableStateOf(FarmTool.HAND) }
    var selectedPropId by remember { mutableStateOf("tree_apple") }
    var selectedDecorId by remember { mutableStateOf<String?>(null) }
    var showPaintBar by remember { mutableStateOf(false) }
    var draggingDecorId by remember { mutableStateOf<String?>(null) }
    val localDecorEdits = remember { mutableStateMapOf<String, GardenDecor>() }
    val dragOriginalDecor = remember { mutableStateMapOf<String, GardenDecor>() }
    var decorToDelete by remember { mutableStateOf<GardenDecor?>(null) }

    var selectedBuildingKind by remember { mutableStateOf<String?>(null) }
    var selectedWallId by remember { mutableStateOf<String?>(null) }
    var selectedRoofSpec by remember { mutableStateOf<CustomRoofSpec?>(null) }
    var selectedFloorCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var selectedOpeningWallId by remember { mutableStateOf<String?>(null) }
    var selectedOpeningOffset by remember { mutableStateOf<Float?>(null) }
    var isWallAddEnabled by remember { mutableStateOf(false) }
    var selectedHeightFloors by remember { mutableStateOf(setOf(1)) }
    var customizeSession by remember { mutableStateOf<CustomizeSession?>(null) }
    var activeCustomizeAxisLabel by remember { mutableStateOf<String?>(null) }
    var captureCameraPose by remember { mutableStateOf<(() -> CameraPoseSnapshot)?>(null) }
    var captureRenderStats by remember { mutableStateOf<(() -> com.example.ui.farm3d.Farm3DRenderStats)?>(null) }
    var customizeTick by remember { mutableIntStateOf(0) }
    var customizeRestorePose by remember { mutableStateOf<CameraPoseSnapshot?>(null) }
    var customizeRestoreTick by remember { mutableIntStateOf(0) }
    var viewportAspect by remember { mutableFloatStateOf(0.56f) }
    var viewportHeightPx by remember { mutableIntStateOf(0) }
    var customizeBarHeightPx by remember { mutableIntStateOf(0) }
    val customizeBottomFrac by remember {
        androidx.compose.runtime.derivedStateOf {
            if (viewportHeightPx > 0 && customizeBarHeightPx > 0) {
                (customizeBarHeightPx.toFloat() / viewportHeightPx.toFloat()).coerceIn(0f, 0.55f)
            } else {
                0.24f
            }
        }
    }

    var showAvatarSheet by remember { mutableStateOf(false) }
    var showSocialSheet by remember { mutableStateOf(false) }
    var showPetsSheet by remember { mutableStateOf(false) }
    var showKitchenSheet by remember { mutableStateOf(false) }
    var showStoveSheet by remember { mutableStateOf(false) }
    var stoveSheetStep by remember { mutableStateOf("menu") }
    var showWeatherSheet by remember { mutableStateOf(false) }
    var showWardrobeSheet by remember { mutableStateOf(false) }
    var showGraphicsDialog by remember { mutableStateOf(false) }
    var selectedPetIdForCare by remember { mutableStateOf<String?>(null) }
    var seedPickerSlot by remember { mutableStateOf<Pair<Int, GardenPlot?>?>(null) }
    var inspectorSlot by remember { mutableStateOf<Pair<Int, GardenPlot?>?>(null) }

    // Expansion states: floating anchored bubble, build tools, well animation, outfit restore, arrival queue
    var activeBubble by remember { mutableStateOf<AnchoredBubbleTarget?>(null) }
    var anchorXNorm by remember { mutableFloatStateOf(0.5f) }
    var anchorYNorm by remember { mutableFloatStateOf(0.5f) }
    var anchorVisible by remember { mutableStateOf(false) }
    var stoveReadyXNorm by remember { mutableFloatStateOf(0.5f) }
    var stoveReadyYNorm by remember { mutableFloatStateOf(0.5f) }
    var stoveReadyVisible by remember { mutableStateOf(false) }
    var buildToolMode by remember { mutableStateOf(BuildToolMode.NONE) }
    var selectedFloorStyleId by remember { mutableStateOf("oak") }
    var wallDragPreview by remember { mutableStateOf<WallDragPreview?>(null) }
    var buildWarningText by remember { mutableStateOf<String?>(null) }
    var wellDrawRun by remember(chat?.id) { mutableStateOf<WellDrawRun?>(null) }
    var wellBucketTakenOrigins by remember(chat?.id) { mutableStateOf<Map<String, Pair<Float, Float>>>(emptyMap()) }
    var pendingFloorDelete by remember { mutableStateOf<Int?>(null) }
    var orphanCurtainsCleaned by remember { mutableStateOf(false) }
    var ridingHorsePetId by remember { mutableStateOf<String?>(null) }
    var pendingArrivalAction by remember { mutableStateOf<PendingArrivalAction?>(null) }
    var selectedStairPropId by remember { mutableStateOf("straight_stairs") }
    var selectedOpeningStyle by remember { mutableStateOf("") }
    var selectedRoofDetailLevel by remember { mutableIntStateOf(3) }
    var activeFurnitureDecor by remember { mutableStateOf<GardenDecor?>(null) }
    var activeBarSeatPair by remember { mutableStateOf<Pair<String, String>?>(null) }
    var activeFurnitureEntryPt by remember { mutableStateOf<Farm3DWorld.Point2D?>(null) }
    var selfActionPhase01 by remember { mutableFloatStateOf(0.5f) }
    var exitingJob by remember { mutableStateOf<Job?>(null) }
    var pendingExitCallback by remember { mutableStateOf<(() -> Unit)?>(null) }
    var isPushingWheelbarrow by remember { mutableStateOf(false) }
    var isHandlingCartCargo by remember { mutableStateOf(false) }
    var carriedLogsCount by remember { mutableIntStateOf(0) }
    var isParkingWheelbarrow by remember { mutableStateOf(false) }
    val liveWheelbarrowPose = remember { java.util.concurrent.atomic.AtomicReference<Triple<Float, Float, Float>?>(null) }
    var choppingJob by remember { mutableStateOf<Job?>(null) }
    var activePrepLabel by remember { mutableStateOf<String?>(null) }
    var prepJob by remember { mutableStateOf<Job?>(null) }

    // Cozy sofa & double bed blanket/quilt + independent ~40s tea & popcorn timers
    var sofaBlanketCovered by remember { mutableStateOf(false) }
    var bedQuiltCovered by remember { mutableStateOf(false) }
    var pullCoverJob by remember { mutableStateOf<Job?>(null) }
    var savedOutfitBeforeSleep by remember { mutableStateOf<List<String>?>(null) }
    var teaEndsAtMs by remember { mutableLongStateOf(0L) }
    var popcornEndsAtMs by remember { mutableLongStateOf(0L) }
    var targetDecorId by remember { mutableStateOf<String?>(null) }
    var localWaterBucketOverride by remember { mutableStateOf<Long?>(null) }
    var isTransferringBucket by remember { mutableStateOf(false) }
    var localWateringCanOverride by remember { mutableStateOf<Long?>(null) }
    var localFridgeOpenOverride by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(chat?.fridgeOpen) {
        localFridgeOpenOverride = null
    }
    val effectiveFridgeOpen = localFridgeOpenOverride ?: (chat?.fridgeOpen ?: false)
    val localFallTriggers = remember { mutableStateMapOf<String, Long>() }

    // Paket 11B: Build -> Wall Paint & Wood Panel preview draft + cinematic save sweep
    var selectedPaintId by remember { mutableStateOf("cream") }
    val draftWallColors = remember { mutableStateMapOf<String, String>() }
    val draftWallStyles = remember { mutableStateMapOf<String, String>() }
    var isApplyingPaintCinematic by remember { mutableStateOf(false) }
    var paintSweepWallId by remember { mutableStateOf<String?>(null) }
    var paintSweepColorId by remember { mutableStateOf("cream") }
    var paintSweepIsWood by remember { mutableStateOf(false) }
    var paintSweepProgress01 by remember { mutableFloatStateOf(0f) }
    var paintCinematicJob by remember { mutableStateOf<Job?>(null) }
    var preCinematicWallColors by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var preCinematicWallStyles by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    val finishedCinematicWalls = remember { mutableStateMapOf<String, Pair<String, String>>() }

    LaunchedEffect(selectedTool) {
        if (selectedTool == FarmTool.DECOR) {
            var next = FarmSpriteCache.ensureCategoryLoaded(context, SpriteCategory.DECOR)
            next = FarmSpriteCache.ensureCategoryLoaded(context, SpriteCategory.FURNITURE)
            next = FarmSpriteCache.ensureCategoryLoaded(context, SpriteCategory.NATURE)
            atlas = next
        }
    }
    LaunchedEffect(showPetsSheet) {
        if (showPetsSheet) atlas = FarmSpriteCache.ensureCategoryLoaded(context, SpriteCategory.PETS)
    }
    LaunchedEffect(showAvatarSheet) {
        if (showAvatarSheet) atlas = FarmSpriteCache.ensureCategoryLoaded(context, SpriteCategory.AVATARS)
    }
    LaunchedEffect(seedPickerSlot) {
        if (seedPickerSlot != null) atlas = FarmSpriteCache.ensureCategoryLoaded(context, SpriteCategory.CROPS)
    }

    // Combine persisted decor + missing starter furniture so rooms always look furnished.
    // In Test Bahçesi mode, render only the exact tester seed items (1 tree, 1 of each prop).
    val houseStarterItems = remember(houseHasHall, chat?.houseOffsetX, chat?.houseOffsetZ) {
        defaultRoomStarterDecor(houseHasHall, (chat?.houseOffsetX ?: 0.0).toFloat(), (chat?.houseOffsetZ ?: 0.0).toFloat())
    }
    val mergedDecorItems = remember(serverDecorItems, localDecorEdits.toMap(), viewModel.isTesterMode, chat?.forestCutData, houseStarterItems) {
        val serverMap = serverDecorItems.map { localDecorEdits[it.id] ?: it.withWheelbarrowParking(chat?.forestCutData.orEmpty()) }
        if (viewModel.isTesterMode) {
            serverMap
        } else {
            val existingTypes = serverMap.map { it.accessoryId }.toSet()
            val existingIds = serverMap.map { it.id }.toSet()
            val missingStarters = houseStarterItems.filter { starter ->
                starter.id !in existingIds && (starter.accessoryId == "nightstand" || starter.accessoryId !in existingTypes)
            }.map { localDecorEdits[it.id] ?: it.withWheelbarrowParking(chat?.forestCutData.orEmpty()) }
            serverMap + missingStarters
        }
    }
    LaunchedEffect(serverDecorItems, chat?.forestCutData, localDecorEdits.toMap(), draggingDecorId) {
        for (raw in (serverDecorItems + houseStarterItems.filter { it.accessoryId == "wheelbarrow" && serverDecorItems.none { d -> d.accessoryId == "wheelbarrow" } })) {
            val server = raw.withWheelbarrowParking(chat?.forestCutData.orEmpty())
            val local = localDecorEdits[server.id] ?: continue
            if (server.posX == local.posX && server.posY == local.posY &&
                server.rotationDeg == local.rotationDeg && server.scale == local.scale &&
                server.zone == local.zone && server.flipX == local.flipX && server.layerOrder == local.layerOrder &&
                server.level == local.level && server.wallMount == local.wallMount &&
                server.customSpec == local.customSpec && draggingDecorId != server.id) {
                localDecorEdits.remove(server.id)
            }
        }
    }
    val selectedDecor = mergedDecorItems.firstOrNull { it.id == selectedDecorId }
    val hasStructureSelection = selectedBuildingKind != null || selectedWallId != null ||
        selectedRoofSpec != null || selectedFloorCell != null || selectedOpeningWallId != null
    val hasObjectSubmenu = customizeSession != null || hasStructureSelection || selectedDecor != null

    LaunchedEffect(hasObjectSubmenu) {
        if (hasObjectSubmenu) {
            if (savedToolbarOpenBeforeSubmenu == null) {
                savedToolbarOpenBeforeSubmenu = isToolbarOpen
            }
            isToolbarOpen = false
        } else {
            savedToolbarOpenBeforeSubmenu?.let { previousOpen ->
                isToolbarOpen = previousOpen
                savedToolbarOpenBeforeSubmenu = null
            }
        }
    }

    // Avatar state (walks smoothly in 3D without teleporting!)
    val serverSelfAvatar = remember(avatarsList, currentUid) {
        avatarsList.firstOrNull { it.userId == currentUid }
    }
    var selectedAvatarId by remember { mutableStateOf("farm_girl") }
    var selectedRoutine by remember { mutableStateOf(OfflineRoutine.SLEEP) }
    var previewOffline by remember { mutableStateOf(false) }
    var selfTargetX by remember { mutableFloatStateOf(-1.6f) }
    var selfTargetZ by remember { mutableFloatStateOf(2.0f) }
    var selfFacingYawDeg by remember { mutableStateOf<Float?>(null) }
    var activePetId by remember { mutableStateOf<String?>(null) }
    var selfFacingLeft by remember { mutableStateOf(false) }
    var selfAction by remember { mutableStateOf("idle") }
    var selfActionTick by remember { mutableLongStateOf(0L) }
    var selfZone by remember { mutableStateOf("garden") }
    var selfEmote by remember { mutableStateOf("") }
    var avatarHydrated by remember(chat?.id) { mutableStateOf(false) }
    var initialSyncDone by remember(chat?.id) { mutableStateOf(false) }
    var oneShotJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(serverSelfAvatar, chat?.id) {
        if (serverSelfAvatar != null && !avatarHydrated) {
            selectedAvatarId = serverSelfAvatar.avatarId
            selectedRoutine = OfflineRoutine.byId(serverSelfAvatar.offlineRoutine)
            selfTargetX = Farm3DWorld.normToWorldX(serverSelfAvatar.posX)
            selfTargetZ = Farm3DWorld.normToWorldZ(serverSelfAvatar.posY)
            selfFacingLeft = serverSelfAvatar.facingLeft
            selfZone = serverSelfAvatar.zone.ifBlank { "garden" }
            selfAction = serverSelfAvatar.activeAction.takeUnless { it == "well_crank" || it == "well_pickup" }.orEmpty().ifBlank { "idle" }
            avatarHydrated = true
        }
        val activeChat = chat
        if (activeChat != null && !initialSyncDone && currentUid.isNotBlank()) {
            initialSyncDone = true
            viewModel.syncAvatar(
                chat = activeChat,
                displayName = currentUserName,
                avatarId = selectedAvatarId,
                offlineRoutine = selectedRoutine.id,
                posX = Farm3DWorld.worldToNormX(selfTargetX),
                posY = Farm3DWorld.worldToNormY(selfTargetZ),
                facingLeft = selfFacingLeft,
                activeAction = selfAction,
                zone = selfZone
            )
        }
    }

    // Auto-clear snackbar banner
    LaunchedEffect(gardenMessage) {
        if (gardenMessage != null) {
            delay(2800L)
            viewModel.clearMessage()
        }
    }

    val furnitureSeatedActions = remember {
        setOf(
            "sleep", "bath", "sit_toilet", "cozy_tv", "sit_sofa",
            "sit_bench", "sit_gazebo", "sit_patio", "sip_tea", "eat_popcorn", "sip_eat_combo"
        )
    }

    fun leaveActiveFurnitureIfNeeded(onReady: () -> Unit) {
        val decor = activeFurnitureDecor
        if (decor == null || selfAction !in furnitureSeatedActions) {
            onReady()
            return
        }
        if (exitingJob?.isActive == true) {
            pendingExitCallback = onReady
            return
        }
        pendingExitCallback = onReady
        val capturedEntry = activeFurnitureEntryPt
        val activeChat = chat
        val wallEntries = activeChat?.houseWallsData.orEmpty()
        val hasDynamicBaseWalls = BASE_WALLS_INIT_MARKER in wallEntries
        val decodedCustomWalls = wallEntries
            .filterNot { it == BASE_WALLS_INIT_MARKER }
            .mapNotNull { HouseWallSegment.decode(it) }
        val otherWalls = ArrayList<Farm3DWorld.WallBox>()
        otherWalls.addAll(Farm3DWorld.customWallsToBoxes(decodedCustomWalls, activeChat?.openWindowKeys.orEmpty().toSet()))
        for (d in mergedDecorItems) {
            if (d.id != decor.id) {
                Farm3DWorld.decorCollisionBox(d)?.let { otherWalls.add(it) }
            }
        }
        if (activeChat != null) {
            otherWalls.addAll(Farm3DWorld.forestTreeCollisionBoxes(activeChat.forestCutData, nowMs))
        }
        val baseWallsOverride = if (hasDynamicBaseWalls) Farm3DWorld.staticNonHouseWalls else null
        val exitPt = Farm3DWorld.findSafeExitAnchor(
            decor = decor,
            preferredX = capturedEntry?.x,
            preferredZ = capturedEntry?.z,
            otherWalls = otherWalls,
            baseWallsOverride = baseWallsOverride
        )
        val exitAnim = when (decor.accessoryId) {
            "double_bed" -> "get_up_bed"
            "bathtub" -> "step_out_tub"
            else -> "stand_up_seat"
        }
        if (decor.accessoryId == "kitchen_chair") {
            audioManager.playRecorded("idle_chair_pull", 0.52f)
        }
        val durationMs = if (exitAnim == "stand_up_seat") 500L else 640L
        oneShotJob?.cancel()
        if (activeChat != null && activeChat.tvRemoteHolderUid == currentUid && currentUid.isNotBlank()) {
            viewModel.releaseTvRemote(activeChat, currentUid)
        }
        sofaBlanketCovered = false
        bedQuiltCovered = false
        teaEndsAtMs = 0L
        popcornEndsAtMs = 0L
        targetDecorId = decor.id
        selfAction = exitAnim
        selfActionTick++
        selfActionPhase01 = 0f
        var movedToExit = false
        exitingJob = scope.launch {
            val startMs = System.currentTimeMillis()
            while (true) {
                val p = ((System.currentTimeMillis() - startMs).toFloat() / durationMs).coerceIn(0f, 1f)
                selfActionPhase01 = p
                if (!movedToExit && p >= 0.42f) {
                    movedToExit = true
                    selfTargetX = exitPt.x.coerceIn(-24.0f, 12.5f)
                    selfTargetZ = exitPt.z.coerceIn(-11.0f, 11.4f)
                }
                if (p >= 1f) break
                delay(16L)
            }
            if (decor.accessoryId == "toilet") {
                val tx = Farm3DWorld.normToWorldX(decor.posX)
                val tz = Farm3DWorld.normToWorldZ(decor.posY)
                val flushYaw = Farm3DWorld.normalizeYawDeg(
                    Math.toDegrees(kotlin.math.atan2((tx - selfTargetX).toDouble(), (tz - selfTargetZ).toDouble())).toFloat()
                )
                selfFacingYawDeg = flushYaw
                selfAction = "flush_toilet"
                selfActionTick++
                selfActionPhase01 = 0f
                val flushStartMs = System.currentTimeMillis()
                val flushDurationMs = 620L
                var flushed = false
                while (true) {
                    val fp = ((System.currentTimeMillis() - flushStartMs).toFloat() / flushDurationMs).coerceIn(0f, 1f)
                    selfActionPhase01 = fp
                    if (!flushed && fp >= 0.42f) {
                        flushed = true
                        audioManager.playRecorded("toilet_flush", 0.56f)
                        audioManager.performHaptic(view, FarmHaptic.TICK)
                    }
                    if (fp >= 1f) break
                    delay(16L)
                }
            }
            activeFurnitureDecor = null
            activeBarSeatPair = null
            activeFurnitureEntryPt = null
            targetDecorId = null
            selfActionPhase01 = 0.5f
            selfAction = "idle"
            selfFacingYawDeg = null
            exitingJob = null
            // Restore outfit saved before auto-pajama sleep swap
            val savedOutfit = savedOutfitBeforeSleep
            if (savedOutfit != null && activeChat != null) {
                savedOutfitBeforeSleep = null
                viewModel.syncAvatar(
                    chat = activeChat,
                    displayName = currentUserName,
                    avatarId = selectedAvatarId,
                    offlineRoutine = selectedRoutine.id,
                    posX = Farm3DWorld.worldToNormX(selfTargetX),
                    posY = Farm3DWorld.worldToNormY(selfTargetZ),
                    facingLeft = selfFacingLeft,
                    activeAction = "idle",
                    zone = selfZone,
                    outfitTop = savedOutfit[0],
                    outfitBottom = savedOutfit[1],
                    outfitHat = savedOutfit[2],
                    outfitShoes = savedOutfit[3]
                )
            }
            val next = pendingExitCallback
            pendingExitCallback = null
            next?.invoke()
        }
    }

    fun hasCarriedBucket() = (localWaterBucketOverride ?: serverSelfAvatar?.waterBucketCharges ?: 0L) > 0L
    fun handsFree(): Boolean {
        if (isParkingWheelbarrow || isTransferringBucket || wellDrawRun != null) return false
        if (isPushingWheelbarrow || hasCarriedBucket()) {
            viewModel.showHint(if (isPushingWheelbarrow) "Önce el arabasını bırak." else "Önce su kovasını bırak.")
            return false
        }
        return true
    }
    fun canPerformHeldAction(action: String, zone: String): Boolean {
        if (isParkingWheelbarrow || isTransferringBucket || wellDrawRun != null) return false
        if (!carriedActionAllowed(isPushingWheelbarrow,hasCarriedBucket(),action,zone)) {
            viewModel.showHint(if (isPushingWheelbarrow) "Önce el arabasını bırak." else "Önce su kovasını bırak.")
            return false
        }
        return true
    }

    fun sendAvatarAction(
        wx: Float,
        wz: Float,
        action: String,
        continuous: Boolean,
        zone: String = Farm3DWorld.zoneAt(wx, wz),
        emote: String? = null,
        facingYawDeg: Float? = null,
        targetPetId: String? = null,
        cancelTasks: Boolean = true,
        pendingDecorId: String? = null,
        targetFloor: Int? = null
    ) {
        if (!canPerformHeldAction(action,zone)) return
        val resolvedTargetFloor = (targetFloor
            ?: pendingDecorId?.let { id -> mergedDecorItems.firstOrNull { it.id == id }?.floorLevel?.coerceIn(1, 2) }
            ?: if (zone == "garden" || zone == "barn") 1 else selfTargetFloor
        ).coerceIn(1, 2)
        if (resolvedTargetFloor != selfFloor) {
            val hasStair = mergedDecorItems.any {
                com.example.data.model.ModelCustomSpec.decode(it.customSpec).floor <= 1 &&
                    com.example.data.model.isStairProp(it.accessoryId)
            }
            if (!hasStair) {
                viewModel.showHint(
                    if (resolvedTargetFloor >= 2) "Önce üst kata çıkan bir merdiven yerleştir."
                    else "Önce alt kata inen bir merdiven yerleştir."
                )
                return
            }
        }
        selfTargetFloor = resolvedTargetFloor
        pendingArrivalAction = null
        oneShotJob?.cancel()
        if (cancelTasks) {
            choppingJob?.cancel(); choppingJob = null
            prepJob?.cancel(); prepJob = null
            activePrepLabel = null
        }
        val liveRoom = (viewModel.chatState.value as? UiState.Success)?.data ?: chat
        if (liveRoom != null && currentUid.isNotBlank() && liveRoom.tvRemoteHolderUid == currentUid &&
            action !in setOf("cozy_tv", "watch_tv", "sip_tea", "eat_popcorn", "sip_eat_combo", "pull_blanket")) {
            viewModel.releaseTvRemote(liveRoom, currentUid)
        }
        val prevDecor = activeFurnitureDecor
        if (action in furnitureSeatedActions) {
            val resolvedId = pendingDecorId ?: targetDecorId
            val resolvedDecor = resolvedId?.let { id -> mergedDecorItems.firstOrNull { it.id == id } }
            if (resolvedDecor != null && resolvedDecor.id != prevDecor?.id) {
                activeFurnitureDecor = resolvedDecor
                if (resolvedDecor.accessoryId != "kitchen_bar") {
                    activeBarSeatPair = null
                }
                if (activeFurnitureEntryPt == null || prevDecor != null) {
                    activeFurnitureEntryPt = Farm3DWorld.Point2D(selfTargetX, selfTargetZ)
                }
            }
            targetDecorId = pendingDecorId ?: targetDecorId
        } else {
            if (action !in listOf("get_up_bed", "step_out_tub", "stand_up_seat", "pull_quilt", "pull_blanket")) {
                activeFurnitureDecor = null
                activeBarSeatPair = null
                activeFurnitureEntryPt = null
                selfActionPhase01 = 0.5f
            }
            targetDecorId = pendingDecorId
        }

        if (action !in listOf("cozy_tv", "sit_sofa", "sip_tea", "eat_popcorn", "sip_eat_combo")) {
            sofaBlanketCovered = false
            teaEndsAtMs = 0L
            popcornEndsAtMs = 0L
        }
        if (action != "sleep") {
            bedQuiltCovered = false
        }
        selfFacingLeft = wx < selfTargetX
        selfTargetX = wx.coerceIn(-24.0f, 12.5f)
        selfTargetZ = wz.coerceIn(-12.5f, 11.8f)
        selfFacingYawDeg = facingYawDeg
        activePetId = targetPetId
        selfZone = zone
        selfAction = action
        selfActionTick++
        if (emote != null) selfEmote = emote

        chat?.let { activeChat ->
            viewModel.syncAvatar(
                chat = activeChat,
                displayName = currentUserName,
                avatarId = selectedAvatarId,
                offlineRoutine = selectedRoutine.id,
                posX = Farm3DWorld.worldToNormX(selfTargetX),
                posY = Farm3DWorld.worldToNormY(selfTargetZ),
                facingLeft = selfFacingLeft,
                activeAction = action,
                zone = zone,
                emote = emote
            )
        }
        if (!continuous) {
            oneShotJob = scope.launch {
                delay(2600L)
                selfAction = "idle"
                selfFacingYawDeg = null
                activePetId = null
                chat?.let { activeChat ->
                    viewModel.syncAvatar(
                        chat = activeChat,
                        displayName = currentUserName,
                        avatarId = selectedAvatarId,
                        offlineRoutine = selectedRoutine.id,
                        posX = Farm3DWorld.worldToNormX(selfTargetX),
                        posY = Farm3DWorld.worldToNormY(selfTargetZ),
                        facingLeft = selfFacingLeft,
                        activeAction = "idle",
                        zone = selfZone
                    )
                }
            }
        }
    }

    LaunchedEffect(serverSelfAvatar?.waterBucketCharges, localWaterBucketOverride) {
        if (localWaterBucketOverride != null && serverSelfAvatar?.waterBucketCharges == localWaterBucketOverride) {
            localWaterBucketOverride = null
        }
    }
    LaunchedEffect(serverSelfAvatar?.gardenWaterCharges) {
        if (localWateringCanOverride != null && serverSelfAvatar?.gardenWaterCharges == localWateringCanOverride) {
            localWateringCanOverride = null
        }
    }
    val effectiveBucketCharges = localWaterBucketOverride ?: (serverSelfAvatar?.waterBucketCharges ?: 0L)
    val effectiveWateringCanCharges = (localWateringCanOverride ?: (serverSelfAvatar?.gardenWaterCharges ?: WATERING_CAN_MAX_CHARGES))
        .coerceIn(0L, WATERING_CAN_MAX_CHARGES)

    val baseSelfAvatar = (serverSelfAvatar ?: com.example.data.model.GardenAvatar(
        id = currentUid,
        userId = currentUid,
        displayName = currentUserName,
        avatarId = selectedAvatarId,
        offlineRoutine = selectedRoutine.id,
        posX = Farm3DWorld.worldToNormX(selfTargetX),
        posY = Farm3DWorld.worldToNormY(selfTargetZ),
        facingLeft = selfFacingLeft,
        activeAction = selfAction,
        zone = selfZone
    )).copy(
        waterBucketCharges = effectiveBucketCharges,
        gardenWaterCharges = effectiveWateringCanCharges
    )
    val effectiveSelfAvatar = if (selfAction == "sleep" || selfAction == "pull_quilt" || selfAction == "get_up_bed") {
        baseSelfAvatar.copy(
            outfitTop = "top_pajama_cloud",
            outfitBottom = "bot_pajama_cloud",
            outfitHat = "hat_pajama_cap",
            outfitShoes = "shoe_pajama_slipper"
        )
    } else {
        baseSelfAvatar
    }

    LaunchedEffect(wellDrawRun, chat?.id) {
        val run = wellDrawRun ?: return@LaunchedEffect
        delay((run.startedAtMs + WellDrawTimeline.TOTAL_MS - android.os.SystemClock.elapsedRealtime()).coerceAtLeast(0L))
        if (wellDrawRun != run) return@LaunchedEffect
        val room = (viewModel.chatState.value as? UiState.Success)?.data ?: chat
        if (room == null || room.id != chat?.id) {
            wellDrawRun = null
            selfAction = "idle"
            selfActionTick++
            return@LaunchedEffect
        }
        // The full bucket exists in the hand only after the visible handoff completes.
        wellBucketTakenOrigins = wellBucketTakenOrigins + (run.wellId to (run.originX to run.originZ))
        localWaterBucketOverride = BUCKET_MAX_CHARGES
        selfAction = "carry_water"
        selfActionTick++
        targetDecorId = null
        wellDrawRun = null
        viewModel.takeWaterBucketFromWell(room, effectiveSelfAvatar.copy(
            avatarId = selectedAvatarId,
            offlineRoutine = selectedRoutine.id,
            posX = Farm3DWorld.worldToNormX(selfTargetX),
            posY = Farm3DWorld.worldToNormY(selfTargetZ),
            facingLeft = selfFacingLeft,
            zone = selfZone
        ), currentUserName)
    }

    val isColdOutside = (weatherTempC ?: 20.0) <= 10.0 || season == FarmSeason.WINTER || weather == FarmWeather.SNOW
    val isShiveringNow = isColdOutside && (chat?.fireplaceWoodLevel ?: 0L) <= 0L && selfAction != "sleep"

    val coffeeTableTreats = remember(chat?.coffeeTableItems) {
        chat?.coffeeTableItems.orEmpty().mapNotNull { CoffeeTableTreat.decode(it) }
    }
    val coffeeTablePopcornCount = coffeeTableTreats.firstOrNull { it.kind == "popcorn" }?.servings ?: 0
    val coffeeTableTeaCount = coffeeTableTreats.firstOrNull { it.kind == "tea" }?.servings ?: 0

    val customWalls = remember(chat?.houseWallsData) {
        Farm3DWorld.relocateLegacyFrontDoor(chat?.houseWallsData.orEmpty()
            .filterNot { it == BASE_WALLS_INIT_MARKER }
            .mapNotNull { HouseWallSegment.decode(it) })
    }
    val useDynamicBaseWalls = BASE_WALLS_INIT_MARKER in chat?.houseWallsData.orEmpty()
    val allEditableWalls = remember(customWalls, useDynamicBaseWalls, chat?.houseOffsetX, chat?.houseOffsetZ) {
        if (useDynamicBaseWalls) customWalls
        else Farm3DWorld.shiftedDefaultHouseWalls(
            (chat?.houseOffsetX ?: 0.0).toFloat(),
            (chat?.houseOffsetZ ?: 0.0).toFloat()
        ) + customWalls
    }
    val allAnchorWalls = remember(allEditableWalls, chat?.barnOffsetX, chat?.barnOffsetZ) {
        allEditableWalls + Farm3DWorld.shiftedDefaultBarnWalls(
            (chat?.barnOffsetX ?: 0.0).toFloat(),
            (chat?.barnOffsetZ ?: 0.0).toFloat()
        )
    }

    var openingPreview by remember(chat?.id) { mutableStateOf<HouseWallSegment?>(null) }
    val houseRoofs = remember(chat?.houseRoofsData, chat?.houseOffsetX, chat?.houseOffsetZ) {
        Farm3DWorld.effectiveRoofs(chat?.houseRoofsData.orEmpty(), chat?.houseOffsetX?.toFloat() ?: 0f,
            chat?.houseOffsetZ?.toFloat() ?: 0f)
    }
    val floorOverrides = remember(chat?.houseFloorsData) {
        chat?.houseFloorsData.orEmpty().mapNotNull { (k, style) ->
            com.example.data.model.parseFloorTileKey(k)?.let { p ->
                HouseFloorOverride(p.gx, p.gz, style, floor = p.floor)
            }
        }
    }
    val hasFloor2Content = remember(floorOverrides, customWalls, mergedDecorItems) {
        val hasWallsOrDecor = customWalls.any { it.floor >= 2 } ||
            mergedDecorItems.any { com.example.data.model.ModelCustomSpec.decode(it.customSpec).floor >= 2 }
        hasWallsOrDecor
    }

    // Build hammer sounds are triggered directly by successful add/build actions,
    // never on undo, delete, repaint, or remote changes.

    // Only completed tea recipes whistle, not every kitchen interaction.
    var previousCookingJobs by remember(chat?.id) { mutableStateOf<List<com.example.data.model.ActiveCookingJob>>(emptyList()) }
    LaunchedEffect(chat?.activeCookingData) {
        val jobs = chat?.activeCookingData.orEmpty().mapNotNull { com.example.data.model.ActiveCookingJob.decode(it) }
        if (previousCookingJobs.any { old -> old.recipeId == "lavender_tea" && old.finishAtMs <= System.currentTimeMillis() && jobs.none { it.id == old.id } }
            && selfZone == "house") audioManager.playRecorded("kettle",.62f)
        previousCookingJobs = jobs
    }

    fun activeSofaActionForTimers(now: Long = System.currentTimeMillis()): String {
        val teaActive = teaEndsAtMs > now
        val popActive = popcornEndsAtMs > now
        return when {
            teaActive && popActive -> "sip_eat_combo"
            teaActive -> "sip_tea"
            popActive -> "eat_popcorn"
            else -> {
                val liveRoom = (viewModel.chatState.value as? UiState.Success)?.data ?: chat
                if (selfAction == "cozy_tv" || (currentUid.isNotBlank() && liveRoom?.tvRemoteHolderUid == currentUid)) "cozy_tv" else "sit_sofa"
            }
        }
    }

    LaunchedEffect(teaEndsAtMs, popcornEndsAtMs) {
        while (true) {
            val now = System.currentTimeMillis()
            val nextTea = teaEndsAtMs.takeIf { it > now }
            val nextPop = popcornEndsAtMs.takeIf { it > now }
            val soonest = listOfNotNull(nextTea, nextPop).minOrNull() ?: break
            delay((soonest - now + 40L).coerceAtLeast(50L))
            val curNow = System.currentTimeMillis()
            if (teaEndsAtMs in 1L..curNow) teaEndsAtMs = 0L
            if (popcornEndsAtMs in 1L..curNow) popcornEndsAtMs = 0L
            if (selfAction in listOf("sip_tea", "eat_popcorn", "sip_eat_combo")) {
                val nextAct = activeSofaActionForTimers(curNow)
                sendAvatarAction(selfTargetX, selfTargetZ, nextAct, continuous = true, zone = "house", facingYawDeg = selfFacingYawDeg)
            }
        }
    }

    fun walkAndRunAtArrival(
        tx: Float,
        tz: Float,
        action: String,
        continuous: Boolean,
        zone: String,
        facingYawDeg: Float? = null,
        targetPetId: String? = null,
        targetDecorIdOverride: String? = null,
        targetFloor: Int? = null,
        targetWorldX: Float? = null,
        targetWorldZ: Float? = null,
        onArrive: () -> Unit
    ) {
        if (!canPerformHeldAction(action,zone)) return
        val resolvedFloor = (targetFloor
            ?: targetDecorIdOverride?.let { id -> mergedDecorItems.firstOrNull { it.id == id }?.floorLevel?.coerceIn(1, 2) }
            ?: if (zone == "garden" || zone == "barn") 1 else selfTargetFloor
        ).coerceIn(1, 2)
        val runWalk: () -> Unit = {
            val missingStair = resolvedFloor != selfFloor && mergedDecorItems.none {
                com.example.data.model.ModelCustomSpec.decode(it.customSpec).floor <= 1 &&
                    com.example.data.model.isStairProp(it.accessoryId)
            }
            if (missingStair) {
                viewModel.showHint(
                    if (resolvedFloor >= 2) "Önce üst kata çıkan bir merdiven yerleştir."
                    else "Önce alt kata inen bir merdiven yerleştir."
                )
            } else {
                val liveX = lastStepPos[0].takeUnless { it.isNaN() } ?: selfTargetX
                val liveZ = lastStepPos[1].takeUnless { it.isNaN() } ?: selfTargetZ
                val blockedFromHere = targetWorldX != null && targetWorldZ != null &&
                    Farm3DWorld.isLineBlockedByWall(
                        ax = liveX,
                        az = liveZ,
                        tx = targetWorldX,
                        tz = targetWorldZ,
                        floor = selfFloor,
                        customWalls = allEditableWalls,
                        openWindowKeys = chat?.openWindowKeys.orEmpty().toSet(),
                        baseWallsOverride = if (selfFloor <= 1) Farm3DWorld.staticNonHouseWalls else emptyList()
                    )
                val alreadyNear = !blockedFromHere && kotlin.math.hypot(tx - liveX, tz - liveZ) < 0.42f && selfFloor == resolvedFloor
                if (alreadyNear) {
                    pendingArrivalAction = null
                    sendAvatarAction(
                        tx, tz, action, continuous, zone,
                        facingYawDeg = facingYawDeg, targetPetId = targetPetId,
                        pendingDecorId = targetDecorIdOverride,
                        targetFloor = resolvedFloor
                    )
                    onArrive()
                } else {
                    sendAvatarAction(
                        tx, tz, action, continuous, zone,
                        facingYawDeg = facingYawDeg, targetPetId = targetPetId,
                        pendingDecorId = targetDecorIdOverride,
                        targetFloor = resolvedFloor
                    )
                    pendingArrivalAction = PendingArrivalAction(tx, tz, resolvedFloor, onArrive, targetWorldX, targetWorldZ)
                }
            }
        }
        if (activeFurnitureDecor != null && targetDecorIdOverride != activeFurnitureDecor?.id && selfAction in furnitureSeatedActions) {
            leaveActiveFurnitureIfNeeded(runWalk)
        } else {
            runWalk()
        }
    }

    fun commitDecorTransform(updated: GardenDecor, showMovedHint: Boolean = false, beforeDrag: GardenDecor? = null) {
        val activeChat = chat ?: return
        val prop = FarmLifeCatalog.propById(updated.accessoryId)
        val mounted = isWallMountedDecor(updated.accessoryId)
        val candidate = if (mounted) {
            val mount = WallMount.decode(updated.wallMount)
            if (mount != null) {
                allAnchorWalls.firstOrNull { it.id == mount.wallId }?.let { wall ->
                    attachDecor(updated,wall,mount.offset,mount.side,mount.bottom)
                }
            } else inferWallMount(updated,allAnchorWalls)
        } else updated
        if (candidate == null) {
            viewModel.showHint("Dekor duvar yüzeyine sığmalı; kapı ve pencereyi kapatamaz.")
            if (beforeDrag != null) localDecorEdits[beforeDrag.id] = beforeDrag
            return
        }
        val wx = Farm3DWorld.normToWorldX(candidate.posX)
        val wz = Farm3DWorld.normToWorldZ(candidate.posY)
        val targetZone = Farm3DWorld.zoneAtFloor(wx, wz, candidate.floorLevel)
        if (!mounted && !Farm3DWorld.isZoneAllowedForProp(updated.accessoryId, targetZone)) {
            audioManager.play(FarmSfx.REJECT, view, FarmHaptic.REJECT)
            viewModel.showHint(Farm3DWorld.zoneRejectionMessage(prop.name, updated.accessoryId, targetZone))
            return
        }
        if (showMovedHint) {
            audioManager.play(FarmSfx.PLANT, view, FarmHaptic.CONFIRM)
        }
        val safeUpdated = candidate.copy(zone = targetZone)
        val oldId = safeUpdated.id
        val previous = beforeDrag ?: mergedDecorItems.firstOrNull { it.id == oldId }
            ?: houseStarterItems.firstOrNull { it.id == oldId }
        localDecorEdits[oldId] = safeUpdated
        val sequence = viewModel.beginTrackedEdit()
        if (safeUpdated.accessoryId == "wheelbarrow") {
            val logs = (activeChat.forestCutData[com.example.data.model.WHEELBARROW_LOGS_KEY] ?: 0L).toInt()
            viewModel.parkWheelbarrow(activeChat, safeUpdated, logs) { saved ->
                if (saved != null) {
                    localDecorEdits[oldId] = saved
                    if (previous != null) viewModel.rememberWheelbarrowUndo(activeChat, previous, saved, logs, sequence) { restored -> localDecorEdits[oldId] = restored }
                } else if (previous != null) localDecorEdits[oldId] = previous
                viewModel.finishTrackedEdit(sequence)
            }
            return
        }
        viewModel.saveOrPromoteDecorTransform(
            chat = activeChat,
            decor = safeUpdated,
            actorName = currentUserName,
            onPersisted = { saved ->
                if (previous != null) viewModel.rememberDecorUndo(previous,saved,sequence) { restored -> localDecorEdits[restored.id] = restored }
                if (saved.id != oldId) {
                    localDecorEdits.remove(oldId)
                    if (selectedDecorId == oldId) selectedDecorId = saved.id
                    if (draggingDecorId == oldId) draggingDecorId = saved.id
                }
                viewModel.finishTrackedEdit(sequence)
            },
            onFailed = {
                if (localDecorEdits[oldId] == safeUpdated) {
                    if (previous == null) localDecorEdits.remove(oldId) else localDecorEdits[oldId] = previous
                }
                viewModel.finishTrackedEdit(sequence)
            }
        )
        if (showMovedHint) {
            viewModel.showHint("${prop.name} taşındı ve kaydedildi")
        }
    }

    fun openDecorCustomize(decor: GardenDecor) {
        val resolvedDecor = if (isWallMountedDecor(decor.accessoryId)) {
            resolveWallDecor(decor, allAnchorWalls) ?: decor
        } else decor
        val wx = Farm3DWorld.normToWorldX(resolvedDecor.posX)
        val wz = Farm3DWorld.normToWorldZ(resolvedDecor.posY)
        val hox = (chat?.houseOffsetX ?: 0.0).toFloat()
        val hoz = (chat?.houseOffsetZ ?: 0.0).toFloat()
        val mount = if (isWallMountedDecor(decor.accessoryId)) WallMount.decode(resolvedDecor.wallMount) else null
        val mountWall = mount?.let { m -> allAnchorWalls.firstOrNull { it.id == m.wallId } }
        val floorY = when {
            mountWall != null && mount != null -> com.example.ui.farm3d.wallBaseY(mountWall) + mount.bottom
            mount != null -> com.example.ui.farm3d.wallBaseY(mount.wallId, resolvedDecor.floorLevel, wx, wz) + mount.bottom
            else -> Farm3DWorld.decorFloorY(resolvedDecor, hox, hoz)
        }
        val isIndoor = Farm3DWorld.isInsideHouse(wx, wz, hox, hoz) || mount != null
        val cap = ModelCustomizationCatalog.capabilityForDecor(decor.accessoryId)
        val dims = ModelCustomizationCatalog.resolvedDecorDimensions(resolvedDecor)
        val framing = ModelCustomizationCatalog.computeCustomizeFraming(
            worldX = wx,
            floorY = floorY,
            worldZ = wz,
            dims = dims,
            cap = cap,
            objectFrontYawDeg = resolvedDecor.rotationDeg.toFloat(),
            isIndoor = isIndoor,
            focusWallId = mount?.wallId,
            aspectRatio = viewportAspect,
            bottomOverlayFraction = customizeBottomFrac
        )
        val savedPose = captureCameraPose?.invoke() ?: CameraPoseSnapshot(
            targetX = cameraFocus?.first ?: 0f,
            targetY = 0.7f,
            targetZ = cameraFocus?.second ?: 1.6f,
            zoom = cameraFocus?.third ?: 1.0f,
            yawDeg = cameraYaw,
            pitchDeg = 34f
        )
        if (savedToolbarOpenBeforeSubmenu == null) {
            savedToolbarOpenBeforeSubmenu = isToolbarOpen
        }
        isToolbarOpen = false
        isEditMenuOpen = true
        isEditMode = true
        isBuildMode = false
        showEditAddCatalog = false
        showBuildAddBar = false
        showPaintBar = false
        activeBubble = null
        buildToolMode = BuildToolMode.NONE
        wallDragPreview = null
        val propName = FarmLifeCatalog.propById(decor.accessoryId).name
        val cleanSpec = ModelCustomSpec.decode(decor.customSpec).encode()
        customizeSession = CustomizeSession.Decor(
            original = decor,
            label = propName,
            initialSpecRaw = cleanSpec,
            draftSpecRaw = cleanSpec,
            initialScale = decor.scale,
            draftScale = decor.scale,
            savedCamera = savedPose,
            framing = framing
        )
        activeCustomizeAxisLabel = null
        cameraYaw = framing.yawDeg
        customizeTick++
        audioManager.play(FarmSfx.UI_TICK, view, FarmHaptic.TICK)
    }

    fun openOpeningCustomize(wallId: String, openingOffset: Float) {
        val wallSeg = allEditableWalls.firstOrNull { it.id == wallId } ?: return
        val op = wallSeg.effectiveOpenings.minByOrNull { kotlin.math.abs(it.offset - openingOffset) } ?: return
        val dx = wallSeg.x1 - wallSeg.x0
        val dz = wallSeg.z1 - wallSeg.z0
        val len = kotlin.math.hypot(dx, dz).coerceAtLeast(1e-4f)
        val cx = wallSeg.x0 + dx * op.offset
        val cz = wallSeg.z0 + dz * op.offset
        val camRad = Math.toRadians(cameraYaw.toDouble())
        val camDirX = kotlin.math.sin(camRad).toFloat()
        val camDirZ = kotlin.math.cos(camRad).toFloat()
        val n1x = -dz / len
        val n1z = dx / len
        val dot = n1x * camDirX + n1z * camDirZ
        val nx = if (dot >= 0f) n1x else -n1x
        val nz = if (dot >= 0f) n1z else -n1z
        val frontYawDeg = Math.toDegrees(kotlin.math.atan2(nx.toDouble(), nz.toDouble())).toFloat()
        val floorY = com.example.ui.farm3d.wallBaseY(wallSeg) + if (op.kind == "door") 0f else op.sillHeight
        val cap = ModelCustomizationCatalog.capabilityForOpening(op.kind, ModelCustomizationCatalog.openingStyleIdFor(op))
        val dims = ModelCustomizationCatalog.resolvedOpeningDimensions(op, wallLength = len)
        val framing = ModelCustomizationCatalog.computeCustomizeFraming(
            worldX = cx,
            floorY = floorY,
            worldZ = cz,
            dims = dims,
            cap = cap,
            objectFrontYawDeg = frontYawDeg,
            isIndoor = wallSeg.id.startsWith("hw_"),
            focusWallId = wallSeg.id,
            aspectRatio = viewportAspect,
            bottomOverlayFraction = customizeBottomFrac
        )
        val savedPose = captureCameraPose?.invoke() ?: CameraPoseSnapshot(
            targetX = cameraFocus?.first ?: 0f,
            targetY = 0.7f,
            targetZ = cameraFocus?.second ?: 1.6f,
            zoom = cameraFocus?.third ?: 1.0f,
            yawDeg = cameraYaw,
            pitchDeg = 34f
        )
        if (savedToolbarOpenBeforeSubmenu == null) {
            savedToolbarOpenBeforeSubmenu = isToolbarOpen
        }
        isToolbarOpen = false
        isEditMenuOpen = true
        isEditMode = false
        isBuildMode = true
        showEditAddCatalog = false
        showBuildAddBar = true
        showPaintBar = false
        activeBubble = null
        selectedDecorId = null
        buildToolMode = BuildToolMode.EDIT_OPENING
        wallDragPreview = null
        val cleanSpec = ModelCustomSpec.decode(op.customSpec).encode()
        customizeSession = CustomizeSession.Opening(
            wallId = wallSeg.id,
            openingOffset = op.offset,
            openingKind = op.kind,
            label = if (op.kind == "door") "Kapı" else "Pencere",
            initialSpecRaw = cleanSpec,
            draftSpecRaw = cleanSpec,
            savedCamera = savedPose,
            framing = framing,
            initialSillHeight = op.sillHeight
        )
        cameraYaw = framing.yawDeg
        customizeTick++
        audioManager.play(FarmSfx.UI_TICK, view, FarmHaptic.TICK)
    }

    fun recomputeCustomizeFraming(session: CustomizeSession): CustomizeSession {
        return when (session) {
            is CustomizeSession.Decor -> {
                val draftDecor = session.original.copy(
                    customSpec = session.draftSpecRaw,
                    scale = session.draftScale,
                    posX = session.draftPosX,
                    posY = session.draftPosY,
                    wallMount = session.draftWallMount
                )
                val resolved = if (isWallMountedDecor(draftDecor.accessoryId)) {
                    resolveWallDecor(draftDecor, allAnchorWalls) ?: draftDecor
                } else draftDecor
                val wx = Farm3DWorld.normToWorldX(resolved.posX)
                val wz = Farm3DWorld.normToWorldZ(resolved.posY)
                val hox = (chat?.houseOffsetX ?: 0.0).toFloat()
                val hoz = (chat?.houseOffsetZ ?: 0.0).toFloat()
                val mount = if (isWallMountedDecor(draftDecor.accessoryId)) WallMount.decode(resolved.wallMount) else null
                val mountWall = mount?.let { m -> allAnchorWalls.firstOrNull { it.id == m.wallId } }
                val floorY = when {
                    mountWall != null && mount != null -> com.example.ui.farm3d.wallBaseY(mountWall) + mount.bottom
                    mount != null -> com.example.ui.farm3d.wallBaseY(mount.wallId, resolved.floorLevel, wx, wz) + mount.bottom
                    else -> Farm3DWorld.decorFloorY(resolved, hox, hoz)
                }
                val isIndoor = Farm3DWorld.isInsideHouse(wx, wz, hox, hoz) || mount != null
                val cap = ModelCustomizationCatalog.capabilityForDecor(draftDecor.accessoryId)
                val dims = ModelCustomizationCatalog.resolvedDecorDimensions(resolved)
                val nextFraming = ModelCustomizationCatalog.computeCustomizeFraming(
                    worldX = wx,
                    floorY = floorY,
                    worldZ = wz,
                    dims = dims,
                    cap = cap,
                    objectFrontYawDeg = resolved.rotationDeg.toFloat(),
                    isIndoor = isIndoor,
                    focusWallId = mount?.wallId,
                    aspectRatio = viewportAspect,
                    bottomOverlayFraction = customizeBottomFrac,
                    currentCameraYawDeg = cameraYaw
                ).copy(yawDeg = session.framing.yawDeg)
                session.copy(framing = nextFraming)
            }
            is CustomizeSession.Opening -> {
                val wallSeg = allEditableWalls.firstOrNull { it.id == session.wallId } ?: return session
                val baseOp = wallSeg.effectiveOpenings.minByOrNull { kotlin.math.abs(it.offset - session.openingOffset) }
                    ?.copy(offset = session.draftOffset)
                    ?: return session
                val appliedOp = ModelCustomizationCatalog.applyOpeningDraft(baseOp, session.draftSpecRaw)
                val baseY = com.example.ui.farm3d.wallBaseY(wallSeg)
                val placement = ModelCustomizationCatalog.resolvedOpeningPlacement(
                    wallSeg, appliedOp, baseY, maxWallHeight = wallSeg.height
                )
                val dx = wallSeg.x1 - wallSeg.x0
                val dz = wallSeg.z1 - wallSeg.z0
                val len = kotlin.math.hypot(dx, dz).coerceAtLeast(1e-4f)
                val camRad = Math.toRadians(cameraYaw.toDouble())
                val camDirX = kotlin.math.sin(camRad).toFloat()
                val camDirZ = kotlin.math.cos(camRad).toFloat()
                val n1x = -dz / len
                val n1z = dx / len
                val dot = n1x * camDirX + n1z * camDirZ
                val nx = if (dot >= 0f) n1x else -n1x
                val nz = if (dot >= 0f) n1z else -n1z
                val wallFrontYawDeg = Math.toDegrees(kotlin.math.atan2(nx.toDouble(), nz.toDouble())).toFloat()
                val floorY = baseY + if (appliedOp.kind == "door") 0f else appliedOp.sillHeight
                val cap = ModelCustomizationCatalog.capabilityForOpening(appliedOp.kind, ModelCustomizationCatalog.openingStyleIdFor(appliedOp))
                val dims = ModelCustomizationCatalog.resolvedOpeningDimensions(appliedOp, wallLength = wallSeg.wallLength)
                val nextFraming = ModelCustomizationCatalog.computeCustomizeFraming(
                    worldX = placement.cx,
                    floorY = floorY,
                    worldZ = placement.cz,
                    dims = dims,
                    cap = cap,
                    objectFrontYawDeg = wallFrontYawDeg,
                    isIndoor = wallSeg.id.startsWith("hw_"),
                    focusWallId = wallSeg.id,
                    aspectRatio = viewportAspect,
                    bottomOverlayFraction = customizeBottomFrac,
                    currentCameraYawDeg = cameraYaw
                ).copy(yawDeg = session.framing.yawDeg)
                session.copy(framing = nextFraming)
            }
        }
    }

    fun resetCustomize() {
        val session = customizeSession ?: return
        val resetSession = when (session) {
            is CustomizeSession.Decor -> session.copy(
                draftSpecRaw = "",
                draftScale = 1.0,
                draftPosX = session.original.posX,
                draftPosY = session.original.posY,
                draftWallMount = session.original.wallMount
            )
            is CustomizeSession.Opening -> {
                val initWid = ModelCustomSpec.decode(session.initialSpecRaw).windowSpec.stableId
                val resetSpec = if (initWid.isNotBlank()) {
                    ModelCustomSpec(windowSpec = com.example.data.model.WindowSpec(stableId = initWid)).encode()
                } else ""
                session.copy(draftSpecRaw = resetSpec, draftOffset = session.openingOffset)
            }
        }
        customizeSession = recomputeCustomizeFraming(resetSession)
        audioManager.play(FarmSfx.UI_TICK, view, FarmHaptic.TICK)
    }

    fun cancelCustomize() {
        val session = customizeSession ?: return
        val saved = session.savedCamera
        cameraYaw = saved.yawDeg
        customizeRestorePose = saved
        customizeRestoreTick++
        activeCustomizeAxisLabel = null
        customizeSession = null
        audioManager.play(FarmSfx.UI_TICK, view, FarmHaptic.TICK)
    }

    fun applyCustomize() {
        val session = customizeSession ?: return
        val activeChat = chat
        if (session.hasChanges && activeChat != null) {
            val normalized = ModelCustomSpec.decode(session.draftSpecRaw).encode().take(240)
            when (session) {
                is CustomizeSession.Decor -> {
                    commitDecorTransform(
                        session.original.copy(
                            customSpec = normalized,
                            scale = session.draftScale.coerceIn(0.45, 2.0),
                            posX = session.draftPosX,
                            posY = session.draftPosY,
                            wallMount = session.draftWallMount
                        )
                    )
                }
                is CustomizeSession.Opening -> {
                    viewModel.updateWallOpeningCustomSpec(
                        chat = activeChat,
                        wallId = session.wallId,
                        selectedOffset = session.openingOffset,
                        customSpec = normalized,
                        newOffset = session.draftOffset
                    )
                }
            }
        }
        val saved = session.savedCamera
        cameraYaw = saved.yawDeg
        customizeRestorePose = saved
        customizeRestoreTick++
        activeCustomizeAxisLabel = null
        customizeSession = null
        audioManager.play(FarmSfx.UI_TICK, view, FarmHaptic.CONFIRM)
    }

    // Registered after top-level BackHandler so system Back always exits customize mode first.
    BackHandler(enabled = customizeSession != null) {
        cancelCustomize()
    }

    fun dropWaterBucket() {
        val activeChat = chat ?: return
        if (isTransferringBucket || !hasCarriedBucket()) return
        val x = lastStepPos[0].takeUnless { it.isNaN() } ?: selfTargetX
        val z = lastStepPos[1].takeUnless { it.isNaN() } ?: selfTargetZ
        pendingArrivalAction = null
        oneShotJob?.cancel()
        selfTargetX=x; selfTargetZ=z
        isTransferringBucket=true
        viewModel.discardWaterBucket(activeChat) { ok ->
            isTransferringBucket=false
            if(ok) {
                localWaterBucketOverride=0L
                selfAction="idle"; selfActionTick++
                viewModel.showHint("Su kovası bırakıldı. Kuyudan yeniden alabilirsin.")
            }
        }
    }

    fun dropWheelbarrowInFront(
        overridePose: Triple<Float, Float, Float>? = null,
        onDropped: (() -> Unit)? = null
    ): Boolean {
        val activeChat = chat ?: return false
        if (isParkingWheelbarrow || isHandlingCartCargo) {
            viewModel.showHint("El arabasının işlemi tamamlanıyor.")
            return false
        }
        val cart = mergedDecorItems.firstOrNull { it.accessoryId == "wheelbarrow" } ?: return false
        val pose = overridePose ?: liveWheelbarrowPose.get() ?: Triple(selfTargetX, selfTargetZ, selfFacingYawDeg ?: 0f)
        val yaw = pose.third
        val rad = Math.toRadians(yaw.toDouble())
        val wx = pose.first + kotlin.math.sin(rad).toFloat() * Farm3DWorld.WHEELBARROW_PUSH_OFFSET
        val wz = pose.second + kotlin.math.cos(rad).toFloat() * Farm3DWorld.WHEELBARROW_PUSH_OFFSET
        val zone = Farm3DWorld.zoneAt(wx, wz, activeChat.houseOffsetX.toFloat(), activeChat.houseOffsetZ.toFloat(),
            activeChat.barnOffsetX.toFloat(), activeChat.barnOffsetZ.toFloat())
        if (!Farm3DWorld.isZoneAllowedForProp("wheelbarrow", zone) || wx !in -25.6f..13.8f || wz !in -12.4f..12.6f) {
            viewModel.showHint("El arabası yalnızca avluda veya ormanda bırakılabilir.")
            return false
        }
        val logs = carriedLogsCount
        val parked = cart.copy(posX = Farm3DWorld.wheelbarrowWorldToNormX(wx),
            posY = Farm3DWorld.worldToNormY(wz), rotationDeg = Farm3DWorld.normalizeYawDeg(yaw - 90f).toDouble(), zone = zone)
        isParkingWheelbarrow = true
        pendingArrivalAction = null
        oneShotJob?.cancel()
        selfTargetX = pose.first; selfTargetZ = pose.second; selfFacingYawDeg = yaw
        viewModel.parkWheelbarrow(activeChat, parked, logs) { saved ->
            isParkingWheelbarrow = false
            if (saved != null) {
                localDecorEdits[cart.id] = saved
                isPushingWheelbarrow = false
                selfAction = "idle"; selfActionTick++
                carriedLogsCount = 0
                liveWheelbarrowPose.set(null)
                audioManager.playRecorded("cart_lower", 0.52f)
                val msg = if (logs > 0) "El arabası $logs odunla buraya bırakıldı." else "El arabası buraya bırakıldı."
                viewModel.showHint(msg)
                onDropped?.invoke()
            }
        }
        return true
    }

    fun playCoverPullAnimation(pullAction: String, settleAction: String, onCoverFlip: () -> Unit) {
        if (!handsFree()) return
        pullCoverJob?.cancel()
        pullCoverJob = scope.launch {
            selfAction = pullAction
            selfActionTick++
            selfActionPhase01 = 0f
            val startMs = System.currentTimeMillis()
            val durationMs = 560L
            var flipped = false
            while (true) {
                val p = ((System.currentTimeMillis() - startMs).toFloat() / durationMs).coerceIn(0f, 1f)
                selfActionPhase01 = p
                if (!flipped && p >= 0.35f) {
                    flipped = true
                    onCoverFlip()
                }
                if (p >= 1f) break
                delay(16L)
            }
            selfActionPhase01 = 0.5f
            if (selfAction == pullAction) {
                selfAction = settleAction
                selfActionTick++
            }
        }
    }

    fun rejectWallBlockedInteraction(isPet: Boolean = false) {
        audioManager.play(FarmSfx.REJECT, view, FarmHaptic.REJECT)
        viewModel.showHint(
            if (isPet) "Bu hayvana duvar arkasından ulaşılamıyor; kapıdan yol bırak."
            else "Bu eşyaya duvar arkasından ulaşılamıyor; kapı veya önünden yol bırak."
        )
    }

    fun resolveTargetAnchor(
        targetX: Float,
        targetZ: Float,
        targetFloor: Int,
        candidates: List<com.example.ui.farm3d.InteractionAnchor>,
        radialFallbackRadius: Float? = null,
        isPet: Boolean = false
    ): com.example.ui.farm3d.InteractionAnchor? {
        val activeChat = chat ?: return candidates.firstOrNull()
        val liveX = lastStepPos[0].takeUnless { it.isNaN() } ?: selfTargetX
        val liveZ = lastStepPos[1].takeUnless { it.isNaN() } ?: selfTargetZ
        val resolved = Farm3DWorld.resolveReachableTargetAnchor(
            startX = liveX,
            startZ = liveZ,
            startFloor = selfFloor,
            targetX = targetX,
            targetZ = targetZ,
            targetFloor = targetFloor,
            candidates = candidates,
            customWalls = allEditableWalls,
            openWindowKeys = activeChat.openWindowKeys.toSet(),
            decorItems = mergedDecorItems,
            floorOverrides = floorOverrides,
            hox = activeChat.houseOffsetX.toFloat(),
            hoz = activeChat.houseOffsetZ.toFloat(),
            floor1BaseWallsOverride = Farm3DWorld.staticNonHouseWalls,
            radialFallbackRadius = radialFallbackRadius
        )
        if (resolved == null) {
            rejectWallBlockedInteraction(isPet = isPet)
            return null
        }
        return resolved.anchor
    }

    fun resolveDecorAnchor(
        decor: GardenDecor,
        candidates: List<com.example.ui.farm3d.InteractionAnchor>,
        radialFallbackRadius: Float? = null
    ): com.example.ui.farm3d.InteractionAnchor? {
        val targetDecor = if (isWallMountedDecor(decor.accessoryId)) {
            resolveWallDecor(decor, allAnchorWalls) ?: decor
        } else decor
        val tx = Farm3DWorld.normToWorldX(targetDecor.posX)
        val tz = Farm3DWorld.normToWorldZ(targetDecor.posY)
        return resolveTargetAnchor(
            targetX = tx,
            targetZ = tz,
            targetFloor = targetDecor.floorLevel.coerceIn(1, 2),
            candidates = candidates,
            radialFallbackRadius = radialFallbackRadius,
            isPet = false
        )
    }

    fun decorMultiSideStandAnchors(
        decor: GardenDecor,
        halfDepth: Float,
        clearance: Float,
        halfWidth: Float = halfDepth
    ): List<com.example.ui.farm3d.InteractionAnchor> = listOf(
        Farm3DWorld.standingInteractionAnchor(decor, 0f, halfDepth, clearance, yawOffsetDeg = 180f),
        Farm3DWorld.standingInteractionAnchor(decor, (halfWidth + clearance).coerceAtLeast(0.75f), 0f, 0f, yawOffsetDeg = -90f, scaleLocalX = true),
        Farm3DWorld.standingInteractionAnchor(decor, -(halfWidth + clearance).coerceAtLeast(0.75f), 0f, 0f, yawOffsetDeg = 90f, scaleLocalX = true),
        Farm3DWorld.standingInteractionAnchor(decor, 0f, -halfDepth, -clearance, yawOffsetDeg = 0f)
    )

    fun enterBedWithPajamas(
        d: GardenDecor,
        activeChat: ChatRoom,
        coverAfterArrival: Boolean = false,
        hitWorldX: Float = Float.NaN,
        hitWorldZ: Float = Float.NaN
    ) {
        if (!handsFree()) return
        val partnerAction = avatarsList.firstOrNull { it.userId != currentUid }
        val defaultSideOffset = if (partnerAction?.activeAction == "sleep") 0.46f else -0.46f
        val sideOffset = Farm3DWorld.pickClosestSeatOffsetX(d, hitWorldX, hitWorldZ, defaultSideOffset)
        val primaryAnchor = Farm3DWorld.interactionAnchor(d, sideOffset, 0.0f, yawOffsetDeg = 0f)
        val altAnchor = Farm3DWorld.interactionAnchor(d, -sideOffset, 0.0f, yawOffsetDeg = 0f)
        val a = resolveDecorAnchor(d, listOf(primaryAnchor, altAnchor)) ?: return
        val bedWx = Farm3DWorld.normToWorldX(d.posX)
        val bedWz = Farm3DWorld.normToWorldZ(d.posY)
        // Walk to bed in current outfit FIRST; switch to pajamas only upon arrival right before sleeping!
        walkAndRunAtArrival(a.wx, a.wz, "idle", true, "house", a.yawDeg, targetDecorIdOverride = d.id, targetWorldX = bedWx, targetWorldZ = bedWz) {
            if (savedOutfitBeforeSleep == null) {
                savedOutfitBeforeSleep = listOf(
                    baseSelfAvatar.outfitTop,
                    baseSelfAvatar.outfitBottom,
                    baseSelfAvatar.outfitHat,
                    baseSelfAvatar.outfitShoes
                )
            }
            if (coverAfterArrival) {
                playCoverPullAnimation("pull_quilt", "sleep") { bedQuiltCovered = true }
            } else {
                sendAvatarAction(a.wx, a.wz, "sleep", continuous = true, zone = "house", facingYawDeg = a.yawDeg, pendingDecorId = d.id)
            }
            viewModel.syncAvatar(
                chat = activeChat,
                displayName = currentUserName,
                avatarId = selectedAvatarId,
                offlineRoutine = selectedRoutine.id,
                posX = Farm3DWorld.worldToNormX(a.wx),
                posY = Farm3DWorld.worldToNormY(a.wz),
                facingLeft = selfFacingLeft,
                activeAction = "sleep",
                zone = "house",
                outfitTop = "top_pajama_cloud",
                outfitBottom = "bot_pajama_cloud",
                outfitHat = "hat_pajama_cap",
                outfitShoes = "shoe_pajama_slipper"
            )
            viewModel.performSocialActivity(activeChat, SocialActivity.SLEEP, currentUserName)
        }
    }

    fun walkAndToggleLightSwitch(decor: GardenDecor, activeChat: ChatRoom) {
        if (!handsFree()) return
        val resolved = resolveWallDecor(decor, allAnchorWalls) ?: decor
        val candidate = Farm3DWorld.interactionAnchor(resolved, 0f, 0.58f, yawOffsetDeg = 180f)
        val anchor = resolveDecorAnchor(resolved, listOf(candidate)) ?: return
        val swWx = Farm3DWorld.normToWorldX(resolved.posX)
        val swWz = Farm3DWorld.normToWorldZ(resolved.posY)
        walkAndRunAtArrival(anchor.wx, anchor.wz, "idle", true, resolved.zone, anchor.yawDeg, targetFloor = resolved.floorLevel.coerceIn(1, 2), targetWorldX = swWx, targetWorldZ = swWz) {
            pullCoverJob?.cancel()
            pullCoverJob = scope.launch {
                selfAction = "press_switch"
                selfActionTick++
                selfActionPhase01 = 0f
                val startMs = System.currentTimeMillis()
                val durationMs = 420L
                var flipped = false
                while (true) {
                    val p = ((System.currentTimeMillis() - startMs).toFloat() / durationMs).coerceIn(0f, 1f)
                    selfActionPhase01 = p
                    if (!flipped && p >= 0.42f) {
                        flipped = true
                        val liveChat = (viewModel.chatState.value as? UiState.Success)?.data ?: activeChat
                        audioManager.playRecorded("idle_light_switch", 0.56f)
                        audioManager.performHaptic(view, FarmHaptic.TICK)
                        viewModel.toggleHouseLights(liveChat, !liveChat.houseLightsOn, currentUserName)
                    }
                    if (p >= 1f) break
                    delay(16L)
                }
                selfActionPhase01 = 0.5f
                if (selfAction == "press_switch") {
                    selfAction = "idle"
                    selfActionTick++
                }
            }
        }
    }

    fun resolvedCounterStoveOffsetX(counterDecor: GardenDecor, spec: ModelCustomSpec): Float {
        val slots = com.example.data.model.ModularKitchenRules.resolveCounterAppliances(
            spec.kitchenSpec,
            counterDecor.level.toInt(),
            spec.widthScale
        )
        return slots.firstOrNull { it.kind == com.example.data.model.KitchenApplianceKind.STOVE }?.offsetX
            ?: Farm3DWorld.kitchenCounterStoveOffsetX(counterDecor.level.toInt(), spec.widthScale)
    }

    fun preferredKitchenCounterDecor(items: List<GardenDecor>): GardenDecor? {
        val counters = items.filter { it.accessoryId == "kitchen_counter" }
        if (counters.isEmpty()) return null
        return counters.firstOrNull { d ->
            val spec = ModelCustomSpec.decode(d.customSpec)
            com.example.data.model.ModularKitchenRules.resolveCounterAppliances(
                spec.kitchenSpec,
                d.level.toInt(),
                spec.widthScale
            ).any { it.kind == com.example.data.model.KitchenApplianceKind.STOVE }
        } ?: counters.first()
    }

    fun occupiedBarStoolIdsFor(barDecor: GardenDecor): Set<String> {
        val anchors = com.example.ui.farm3d.Farm3DKitchenGeometry.barStoolSeatAnchors(barDecor)
        if (anchors.isEmpty()) return emptySet()
        val occupied = LinkedHashSet<String>()
        activeBarSeatPair?.takeIf { it.first == barDecor.id && selfAction == "sit_bench" }?.let {
            occupied.add(it.second)
        }
        for (av in avatarsList) {
            if (av.activeAction != "sit_bench") continue
            val awx = Farm3DWorld.normToWorldX(av.posX)
            val awz = Farm3DWorld.normToWorldZ(av.posY)
            val closest = anchors.minByOrNull { kotlin.math.hypot(it.worldX - awx, it.worldZ - awz) }
            if (closest != null && kotlin.math.hypot(closest.worldX - awx, closest.worldZ - awz) < 0.45f) {
                occupied.add(closest.stoolId)
            }
        }
        return occupied
    }

    fun sitAtKitchenBar(barDecor: GardenDecor, hitWx: Float = Float.NaN, hitWz: Float = Float.NaN) {
        val anchors = com.example.ui.farm3d.Farm3DKitchenGeometry.barStoolSeatAnchors(barDecor)
        if (anchors.isEmpty()) return
        val occupied = occupiedBarStoolIdsFor(barDecor)
        val available = anchors.filterNot { it.stoolId in occupied }.ifEmpty { anchors }
        val refX = if (hitWx.isFinite()) hitWx else (lastStepPos[0].takeUnless { it.isNaN() } ?: selfTargetX)
        val refZ = if (hitWz.isFinite()) hitWz else (lastStepPos[1].takeUnless { it.isNaN() } ?: selfTargetZ)
        val sortedStools = available.sortedBy { kotlin.math.hypot(it.worldX - refX, it.worldZ - refZ) }
        val barWx = Farm3DWorld.normToWorldX(barDecor.posX)
        val barWz = Farm3DWorld.normToWorldZ(barDecor.posY)
        val chosenAnchor = resolveDecorAnchor(
            barDecor,
            sortedStools.map { com.example.ui.farm3d.InteractionAnchor(it.worldX, it.worldZ, it.facingYawDeg) }
        ) ?: return
        val chosen = sortedStools.minByOrNull {
            kotlin.math.hypot(it.worldX - chosenAnchor.wx, it.worldZ - chosenAnchor.wz)
        } ?: sortedStools.first()
        val floor = barDecor.floorLevel.coerceIn(1, 2)
        walkAndRunAtArrival(
            chosenAnchor.wx,
            chosenAnchor.wz,
            "idle",
            true,
            barDecor.zone.ifBlank { "house" },
            chosenAnchor.yawDeg,
            targetDecorIdOverride = barDecor.id,
            targetFloor = floor,
            targetWorldX = barWx,
            targetWorldZ = barWz
        ) {
            activeBarSeatPair = barDecor.id to chosen.stoolId
            audioManager.play(FarmSfx.INTERACT, view, FarmHaptic.TICK)
            sendAvatarAction(
                chosenAnchor.wx,
                chosenAnchor.wz,
                "sit_bench",
                continuous = true,
                zone = barDecor.zone.ifBlank { "house" },
                facingYawDeg = chosenAnchor.yawDeg,
                pendingDecorId = barDecor.id,
                targetFloor = floor
            )
        }
    }

    fun walkAndServeReadyMeal(counterDecor: GardenDecor, targetId: String, activeChat: ChatRoom) {
        if (!handsFree()) return
        val meal = activeChat.readyMealsData.mapNotNull { ReadyMeal.decode(it) }.firstOrNull() ?: return
        val destDecor = mergedDecorItems.firstOrNull { it.accessoryId == targetId }
        if (destDecor == null) {
            val ok = viewModel.serveReadyMeal(activeChat, meal.id, targetId, currentUserName)
            if (ok) audioManager.play(FarmSfx.INTERACT, view, FarmHaptic.CONFIRM)
            return
        }
        val counterSpec = ModelCustomSpec.decode(counterDecor.customSpec)
            .clampedTo(ModelCustomizationCatalog.capabilityForDecor(counterDecor.accessoryId))
        val stoveX = resolvedCounterStoveOffsetX(counterDecor, counterSpec)
        val counterCandidate = Farm3DWorld.standingInteractionAnchor(counterDecor, stoveX, halfDepth = 0.43f, clearance = 0.45f, yawOffsetDeg = 180f)
        val counterAnchor = resolveDecorAnchor(counterDecor, listOf(counterCandidate)) ?: return
        val counterWx = Farm3DWorld.normToWorldX(counterDecor.posX)
        val counterWz = Farm3DWorld.normToWorldZ(counterDecor.posY)
        val (destHalfDepth, destClearance) = when (targetId) {
            "coffee_table" -> 0.40f to 0.42f
            "retro_fridge" -> 0.46f to 0.44f
            "dining_table" -> 0.54f to 0.36f
            "kitchen_bar" -> 0.36f to 0.52f
            else -> 0.43f to 0.45f
        }
        val destCandidates = if (targetId == "dining_table" || targetId == "coffee_table") {
            decorMultiSideStandAnchors(destDecor, destHalfDepth, destClearance)
        } else {
            listOf(Farm3DWorld.standingInteractionAnchor(destDecor, 0f, destHalfDepth, destClearance, yawOffsetDeg = 180f))
        }
        val destWx = Farm3DWorld.normToWorldX(destDecor.posX)
        val destWz = Farm3DWorld.normToWorldZ(destDecor.posY)
        val destFloor = destDecor.floorLevel.coerceIn(1, 2)
        val destResolved = Farm3DWorld.resolveReachableTargetAnchor(
            startX = counterAnchor.wx,
            startZ = counterAnchor.wz,
            startFloor = counterDecor.floorLevel.coerceIn(1, 2),
            targetX = destWx,
            targetZ = destWz,
            targetFloor = destFloor,
            candidates = destCandidates,
            customWalls = allEditableWalls,
            openWindowKeys = activeChat.openWindowKeys.toSet(),
            decorItems = mergedDecorItems,
            floorOverrides = floorOverrides,
            hox = activeChat.houseOffsetX.toFloat(),
            hoz = activeChat.houseOffsetZ.toFloat(),
            floor1BaseWallsOverride = Farm3DWorld.staticNonHouseWalls
        )
        if (destResolved == null) {
            rejectWallBlockedInteraction()
            return
        }
        val destAnchor = destResolved.anchor
        val whereLabel = when (targetId) {
            "dining_table" -> "yemek masasına"
            "kitchen_counter" -> "amerikan mutfak tezgahına"
            "kitchen_bar" -> "amerikan bara"
            "coffee_table" -> "sehpaya"
            else -> "buzdolabına"
        }
        walkAndRunAtArrival(counterAnchor.wx, counterAnchor.wz, "idle", true, counterDecor.zone, counterAnchor.yawDeg, targetWorldX = counterWx, targetWorldZ = counterWz) {
            val liveAtCounter = (viewModel.chatState.value as? UiState.Success)?.data ?: activeChat
            val stillReady = liveAtCounter.readyMealsData.mapNotNull { ReadyMeal.decode(it) }.firstOrNull { it.id == meal.id }
                ?: liveAtCounter.readyMealsData.mapNotNull { ReadyMeal.decode(it) }.firstOrNull()
                ?: return@walkAndRunAtArrival
            if (targetId == "kitchen_counter") {
                val ok = viewModel.serveReadyMeal(liveAtCounter, stillReady.id, targetId, currentUserName)
                if (ok) audioManager.play(FarmSfx.INTERACT, view, FarmHaptic.CONFIRM)
                sendAvatarAction(counterAnchor.wx, counterAnchor.wz, "idle", true, counterDecor.zone, facingYawDeg = counterAnchor.yawDeg, cancelTasks = false)
                return@walkAndRunAtArrival
            }
            viewModel.showHint("${stillReady.label} $whereLabel götürülüyor...")
            walkAndRunAtArrival(destAnchor.wx, destAnchor.wz, "carry_meal", true, destDecor.zone, destAnchor.yawDeg, targetFloor = destFloor, targetWorldX = destWx, targetWorldZ = destWz) {
                val liveAtDest = (viewModel.chatState.value as? UiState.Success)?.data ?: activeChat
                if (targetId == "retro_fridge") {
                    scope.launch {
                        val openedHere = !(localFridgeOpenOverride ?: liveAtDest.fridgeOpen)
                        if (openedHere) {
                            localFridgeOpenOverride = true
                            viewModel.setFridgeOpen(liveAtDest, true, currentUserName)
                            audioManager.playRecorded("cabinet", 0.56f)
                            delay(280L)
                        }
                        val latestChat = (viewModel.chatState.value as? UiState.Success)?.data ?: liveAtDest
                        val ok = viewModel.serveReadyMeal(latestChat, stillReady.id, targetId, currentUserName)
                        if (ok) audioManager.play(FarmSfx.INTERACT, view, FarmHaptic.CONFIRM)
                        selfAction = "press_switch"
                        selfActionTick++
                        selfActionPhase01 = 0.5f
                        delay(360L)
                        if (openedHere) {
                            val afterServeChat = (viewModel.chatState.value as? UiState.Success)?.data ?: latestChat
                            localFridgeOpenOverride = false
                            viewModel.setFridgeOpen(afterServeChat, false, currentUserName)
                            audioManager.playRecorded("cabinet", 0.52f)
                        }
                        sendAvatarAction(destAnchor.wx, destAnchor.wz, "idle", true, destDecor.zone, facingYawDeg = destAnchor.yawDeg, cancelTasks = false)
                    }
                } else {
                    val ok = viewModel.serveReadyMeal(liveAtDest, stillReady.id, targetId, currentUserName)
                    if (ok) audioManager.play(FarmSfx.INTERACT, view, FarmHaptic.CONFIRM)
                    sendAvatarAction(destAnchor.wx, destAnchor.wz, "idle", true, destDecor.zone, facingYawDeg = destAnchor.yawDeg, cancelTasks = false)
                }
            }
        }
    }

    fun startChopTree(target: AnchoredBubbleTarget.ForestTree, activeChat: ChatRoom) {
        val liveCutAt = activeChat.forestCutData[target.tree.id] ?: 0L
        val isCurrentlyFallen = target.isFallen || Farm3DWorld.isForestTreeFallen(liveCutAt)
        val chopAction = if (isCurrentlyFallen) "chop_fallen_tree" else "chop_tree"
        val stand = Farm3DWorld.toolActionStandAnchor(target.worldX, target.worldZ, "chop", selfTargetX, selfTargetZ)
        walkAndRunAtArrival(stand.wx, stand.wz, chopAction, true, "garden", stand.yawDeg) {
            choppingJob?.cancel()
            choppingJob = scope.launch {
                val totalMs = Farm3DWorld.forestChopDurationMs(target.tree.scale)
                val stepMs = 750L
                val swings = (totalMs / stepMs).toInt().coerceAtLeast(3)
                val liveNowChat = (viewModel.chatState.value as? UiState.Success)?.data ?: activeChat
                val liveNowFallen = isCurrentlyFallen || Farm3DWorld.isForestTreeFallen(liveNowChat.forestCutData[target.tree.id] ?: 0L)
                viewModel.showHint(if (liveNowFallen) "Devrilen ağaç oduna kesiliyor..." else "Ağaç kesiliyor...")
                repeat(swings) {
                    audioManager.performHaptic(view, FarmHaptic.TICK)
                    delay(stepMs)
                }
                val liveChat = (viewModel.chatState.value as? UiState.Success)?.data ?: activeChat
                if (!liveNowFallen) {
                    localFallTriggers[target.tree.id] = System.currentTimeMillis()
                    viewModel.fellForestTree(liveChat, target.tree.id, currentUserName) { ok ->
                        if (!ok) localFallTriggers.remove(target.tree.id)
                        else audioManager.playRecorded("tree_fall", 0.7f)
                    }
                } else {
                    // Clear any leftover fall trigger so the fallen trunk disappears cleanly into stump + log pile!
                    localFallTriggers.remove(target.tree.id)
                    viewModel.chopForestTree(liveChat, target.tree.id, currentUserName) { ok ->
                        if (ok) audioManager.playRecorded("wood_pick", 0.6f)
                    }
                }
                sendAvatarAction(stand.wx, stand.wz, "idle", true, "garden", facingYawDeg = stand.yawDeg, cancelTasks = false)
                choppingJob = null
            }
        }
    }

    // Both direct interaction and the action bubble use exactly the same arrival / pickup flow.
    fun startWellDraw(decor: GardenDecor) {
        if (!handsFree() || wellDrawRun != null) return
        if (ridingHorsePetId != null) {
            viewModel.showHint("Bunun için önce attan inmelisin.")
            return
        }
        if (decor.id in wellBucketTakenOrigins) {
            viewModel.showHint("Kovayı yenilemek için kuyudan biraz uzaklaş.")
            return
        }
        val x = Farm3DWorld.normToWorldX(decor.posX)
        val z = Farm3DWorld.normToWorldZ(decor.posY)
        val anchor = resolveDecorAnchor(decor, listOf(Farm3DWorld.interactionAnchor(decor, 0f, 1.18f, yawOffsetDeg = 180f)), radialFallbackRadius = 1.18f) ?: return
        walkAndRunAtArrival(anchor.wx, anchor.wz, "idle", true, decor.zone, anchor.yawDeg,
            targetDecorIdOverride = decor.id, targetWorldX = x, targetWorldZ = z) {
            if (wellDrawRun != null || !handsFree() || decor.id in wellBucketTakenOrigins ||
                ridingHorsePetId != null || kotlin.math.hypot(selfTargetX - anchor.wx, selfTargetZ - anchor.wz) > 0.1f) return@walkAndRunAtArrival
            sendAvatarAction(anchor.wx, anchor.wz, "well_crank", true, decor.zone,
                facingYawDeg = anchor.yawDeg, pendingDecorId = decor.id)
            wellDrawRun = WellDrawRun(decor.id, x, z, android.os.SystemClock.elapsedRealtime())
            audioManager.performHaptic(view, FarmHaptic.CONFIRM)
            audioManager.playRecorded("well", 0.60f)
        }
    }

    fun handleBubbleAction(actionKey: String, explicitTarget: AnchoredBubbleTarget? = null) {
        val target = explicitTarget ?: activeBubble ?: return
        val activeChat = chat ?: return
        activeBubble = null // Always close immediately on picking an action!
        if (isParkingWheelbarrow || isTransferringBucket || wellDrawRun != null) return
        val mountedBlockedAction = ridingHorsePetId != null && (
            actionKey in setOf(
                "forest_chop", "logs_load", "pile_clear", "wb_take", "wb_drop", "woodshed_unload",
                "well_take_bucket", "barrel_pour_kitchen", "barrel_pour_garden", "bowl_feed", "bowl_water",
                "trough_fill", "sofa_tv", "bed_sleep", "tub_bath", "prep_chop", "cook", "stir_pot",
                "fridge_toggle", "eat_retro_fridge", "fridge_serve_table", "toilet_use", "curtain_toggle"
            ) || target is AnchoredBubbleTarget.ForestTree || target is AnchoredBubbleTarget.YardPile ||
                target is AnchoredBubbleTarget.ForestLogPile
            )
        if (mountedBlockedAction) {
            viewModel.showHint("Bunun için önce attan inmelisin.")
            return
        }
        val cartCompatible = actionKey in setOf("wb_drop", "woodshed_unload", "forest_chop") || target is AnchoredBubbleTarget.ForestLogPile
        val bucketCompatible = actionKey in setOf("barrel_pour_kitchen","barrel_pour_garden","bowl_water","trough_fill","pet_water") ||
            target is AnchoredBubbleTarget.CornerBowl && actionKey != "bowl_feed"
        if ((isPushingWheelbarrow && !cartCompatible) || (hasCarriedBucket() && !bucketCompatible)) { handsFree(); return }

        when (target) {
            is AnchoredBubbleTarget.Pet -> {
                val p = target.pet
                val primaryStand = Farm3DWorld.toolActionStandAnchor(target.worldX, target.worldZ, "sweep", selfTargetX, selfTargetZ)
                val stand = resolveTargetAnchor(
                    targetX = target.worldX,
                    targetZ = target.worldZ,
                    targetFloor = 1,
                    candidates = listOf(primaryStand),
                    radialFallbackRadius = 0.80f,
                    isPet = true
                ) ?: return
                when (actionKey) {
                    "pet_feed" -> walkAndRunAtArrival(stand.wx, stand.wz, "feed_animal", false, p.zone, stand.yawDeg, p.id, targetWorldX = target.worldX, targetWorldZ = target.worldZ) {
                        audioManager.performHaptic(view, FarmHaptic.CONFIRM)
                        viewModel.feedPet(activeChat, p, currentUserName)
                    }
                    "pet_water" -> walkAndRunAtArrival(stand.wx, stand.wz, "fill_trough", false, p.zone, stand.yawDeg, p.id, targetWorldX = target.worldX, targetWorldZ = target.worldZ) {
                        audioManager.performHaptic(view, FarmHaptic.CONFIRM)
                        viewModel.waterPet(activeChat, p, currentUserName)
                        audioManager.playRecorded("pour", 0.44f)
                    }
                    "pet_love" -> walkAndRunAtArrival(stand.wx, stand.wz, "pet_animal", false, p.zone, stand.yawDeg, p.id, targetWorldX = target.worldX, targetWorldZ = target.worldZ) {
                        audioManager.playPetVoice(p.species, 0.48f)
                        audioManager.performHaptic(view, FarmHaptic.TICK)
                        viewModel.petAnimal(activeChat, p, currentUserName)
                    }
                    "pet_clean" -> walkAndRunAtArrival(stand.wx, stand.wz, "clean_mess", false, p.zone, stand.yawDeg, p.id, targetWorldX = target.worldX, targetWorldZ = target.worldZ) {
                        audioManager.performHaptic(view, FarmHaptic.CONFIRM)
                        viewModel.cleanPetMess(activeChat, p, currentUserName)
                    }
                    "pet_ride" -> walkAndRunAtArrival(stand.wx, stand.wz, "idle", true, p.zone, stand.yawDeg, p.id, targetWorldX = target.worldX, targetWorldZ = target.worldZ) {
                        ridingHorsePetId = p.id
                        viewModel.setRidingHorseState(activeChat, effectiveSelfAvatar, true, currentUserName)
                        viewModel.showHint("Ata bindin! Gitmek istediğin yere dokun.")
                    }
                }
            }
            is AnchoredBubbleTarget.Decor -> {
                val d = target.decor
                val dWx = Farm3DWorld.normToWorldX(d.posX)
                val dWz = Farm3DWorld.normToWorldZ(d.posY)
                when (actionKey) {
                    "well_take_bucket" -> startWellDraw(d)
                    "sofa_tv" -> {
                        val (seatLeftX, seatRightX) = Farm3DWorld.cozySofaSeatOffsetsX(d)
                        val partnerAction = avatarsList.firstOrNull { it.userId != currentUid }
                        val seatOffset = if (partnerAction?.activeAction in listOf("cozy_tv", "sit_sofa", "sip_tea", "eat_popcorn", "sip_eat_combo")) seatRightX else seatLeftX
                        val otherSeat = if (seatOffset == seatLeftX) seatRightX else seatLeftX
                        val a = resolveDecorAnchor(
                            d,
                            listOf(
                                Farm3DWorld.interactionAnchor(d, seatOffset, 0.16f, yawOffsetDeg = 0f),
                                Farm3DWorld.interactionAnchor(d, otherSeat, 0.16f, yawOffsetDeg = 0f)
                            )
                        ) ?: return
                        sofaBlanketCovered = false
                        viewModel.setTvOn(activeChat, true, currentUserName)
                        viewModel.claimTvRemote(activeChat, currentUid)
                        if (selfAction in listOf("cozy_tv", "sit_sofa", "sip_tea", "eat_popcorn", "sip_eat_combo")) {
                            sendAvatarAction(a.wx, a.wz, "cozy_tv", true, "house", facingYawDeg = a.yawDeg, pendingDecorId = d.id)
                        } else {
                            walkAndRunAtArrival(a.wx, a.wz, "idle", true, "house", a.yawDeg, targetDecorIdOverride = d.id, targetWorldX = dWx, targetWorldZ = dWz) {
                                sendAvatarAction(a.wx, a.wz, "cozy_tv", true, "house", facingYawDeg = a.yawDeg, pendingDecorId = d.id)
                            }
                        }
                    }
                    "tv_off" -> {
                        viewModel.setTvOn(activeChat, false, currentUserName)
                        if (activeChat.tvRemoteHolderUid == currentUid && currentUid.isNotBlank()) {
                            viewModel.releaseTvRemote(activeChat, currentUid)
                        }
                        if (selfAction == "cozy_tv") {
                            val (seatLeftX, seatRightX) = Farm3DWorld.cozySofaSeatOffsetsX(d)
                            val partnerAction = avatarsList.firstOrNull { it.userId != currentUid }
                            val seatOffset = if (partnerAction?.activeAction in listOf("cozy_tv", "sit_sofa", "sip_tea", "eat_popcorn", "sip_eat_combo")) seatRightX else seatLeftX
                            val a = Farm3DWorld.interactionAnchor(d, seatOffset, 0.16f, yawOffsetDeg = 0f)
                            sendAvatarAction(a.wx, a.wz, "sit_sofa", true, "house", facingYawDeg = a.yawDeg, pendingDecorId = d.id)
                        } else if (selfAction == "watch_tv") {
                            sendAvatarAction(selfTargetX, selfTargetZ, "idle", true, "house", facingYawDeg = selfFacingYawDeg)
                        }
                    }
                    "sofa_sit" -> {
                        val (seatLeftX, seatRightX) = Farm3DWorld.cozySofaSeatOffsetsX(d)
                        val partnerAction = avatarsList.firstOrNull { it.userId != currentUid }
                        val seatOffset = if (partnerAction?.activeAction in listOf("cozy_tv", "sit_sofa", "sip_tea", "eat_popcorn", "sip_eat_combo")) seatRightX else seatLeftX
                        val otherSeat = if (seatOffset == seatLeftX) seatRightX else seatLeftX
                        val a = resolveDecorAnchor(
                            d,
                            listOf(
                                Farm3DWorld.interactionAnchor(d, seatOffset, 0.16f, yawOffsetDeg = 0f),
                                Farm3DWorld.interactionAnchor(d, otherSeat, 0.16f, yawOffsetDeg = 0f)
                            )
                        ) ?: return
                        sofaBlanketCovered = false
                        walkAndRunAtArrival(a.wx, a.wz, "idle", true, "house", a.yawDeg, targetDecorIdOverride = d.id, targetWorldX = dWx, targetWorldZ = dWz) {
                            sendAvatarAction(a.wx, a.wz, "sit_sofa", true, "house", facingYawDeg = a.yawDeg, pendingDecorId = d.id)
                        }
                    }
                    "sofa_blanket_cover" -> {
                        val alreadySeated = selfAction in listOf("cozy_tv", "sit_sofa", "sip_tea", "eat_popcorn", "sip_eat_combo")
                        val settle = if (alreadySeated) selfAction else "sit_sofa"
                        if (!alreadySeated) {
                            val (seatLeftX, seatRightX) = Farm3DWorld.cozySofaSeatOffsetsX(d)
                            val a = resolveDecorAnchor(
                                d,
                                listOf(
                                    Farm3DWorld.interactionAnchor(d, seatRightX, 0.16f, yawOffsetDeg = 0f),
                                    Farm3DWorld.interactionAnchor(d, seatLeftX, 0.16f, yawOffsetDeg = 0f)
                                )
                            ) ?: return
                            walkAndRunAtArrival(a.wx, a.wz, "idle", true, "house", a.yawDeg, targetDecorIdOverride = d.id, targetWorldX = dWx, targetWorldZ = dWz) {
                                sendAvatarAction(a.wx, a.wz, "sit_sofa", true, "house", facingYawDeg = a.yawDeg, pendingDecorId = d.id)
                                playCoverPullAnimation("pull_blanket", settle) { sofaBlanketCovered = true }
                                viewModel.showHint("Battaniye örtüldü, sıcacık!")
                            }
                        } else {
                            playCoverPullAnimation("pull_blanket", settle) { sofaBlanketCovered = true }
                            viewModel.showHint("Battaniye örtüldü, sıcacık!")
                        }
                    }
                    "sofa_blanket_uncover" -> {
                        val settle = if (selfAction in listOf("cozy_tv", "sit_sofa", "sip_tea", "eat_popcorn", "sip_eat_combo")) selfAction else "sit_sofa"
                        playCoverPullAnimation("pull_blanket", settle) { sofaBlanketCovered = false }
                        viewModel.showHint("Battaniye açıldı.")
                    }
                    "sofa_tea" -> {
                        val sofa = if (d.accessoryId == "cozy_sofa") d else mergedDecorItems.firstOrNull { it.accessoryId == "cozy_sofa" } ?: d
                        val alreadySeatedOnSofa = selfAction in listOf("cozy_tv", "sit_sofa", "sip_tea", "eat_popcorn", "sip_eat_combo")
                        val candidates = if (sofa.accessoryId == "cozy_sofa") {
                            val (seatLeftX, seatRightX) = Farm3DWorld.cozySofaSeatOffsetsX(sofa)
                            val partnerAction = avatarsList.firstOrNull { it.userId != currentUid }
                            val seatOffset = if (partnerAction?.activeAction in listOf("cozy_tv", "sit_sofa", "sip_tea", "eat_popcorn", "sip_eat_combo")) seatRightX else seatLeftX
                            val otherSeat = if (seatOffset == seatLeftX) seatRightX else seatLeftX
                            listOf(
                                Farm3DWorld.interactionAnchor(sofa, seatOffset, 0.16f, yawOffsetDeg = 0f),
                                Farm3DWorld.interactionAnchor(sofa, otherSeat, 0.16f, yawOffsetDeg = 0f)
                            )
                        } else {
                            decorMultiSideStandAnchors(sofa, 0.40f, 0.42f)
                        }
                        val sofaWx = Farm3DWorld.normToWorldX(sofa.posX)
                        val sofaWz = Farm3DWorld.normToWorldZ(sofa.posY)
                        if (alreadySeatedOnSofa) {
                            if (viewModel.consumeCoffeeTableTreat(activeChat, "tea", currentUserName)) {
                                teaEndsAtMs = System.currentTimeMillis() + 40_000L
                                audioManager.playRecorded("pour", 0.50f)
                                val a = candidates.first()
                                sendAvatarAction(a.wx, a.wz, activeSofaActionForTimers(), true, "house", facingYawDeg = a.yawDeg)
                            } else {
                                audioManager.play(FarmSfx.REJECT, view, FarmHaptic.REJECT)
                            }
                        } else {
                            val a = resolveDecorAnchor(sofa, candidates) ?: return
                            walkAndRunAtArrival(a.wx, a.wz, "idle", true, "house", a.yawDeg, targetDecorIdOverride = sofa.id, targetWorldX = sofaWx, targetWorldZ = sofaWz) {
                                if (viewModel.consumeCoffeeTableTreat(activeChat, "tea", currentUserName)) {
                                    teaEndsAtMs = System.currentTimeMillis() + 40_000L
                                    audioManager.playRecorded("pour", 0.50f)
                                    val nextAct = activeSofaActionForTimers()
                                    sendAvatarAction(a.wx, a.wz, nextAct, true, "house", facingYawDeg = a.yawDeg)
                                } else {
                                    audioManager.play(FarmSfx.REJECT, view, FarmHaptic.REJECT)
                                }
                            }
                        }
                    }
                    "sofa_popcorn" -> {
                        val sofa = if (d.accessoryId == "cozy_sofa") d else mergedDecorItems.firstOrNull { it.accessoryId == "cozy_sofa" } ?: d
                        val alreadySeatedOnSofa = selfAction in listOf("cozy_tv", "sit_sofa", "sip_tea", "eat_popcorn", "sip_eat_combo")
                        val candidates = if (sofa.accessoryId == "cozy_sofa") {
                            val (seatLeftX, seatRightX) = Farm3DWorld.cozySofaSeatOffsetsX(sofa)
                            val partnerAction = avatarsList.firstOrNull { it.userId != currentUid }
                            val seatOffset = if (partnerAction?.activeAction in listOf("cozy_tv", "sit_sofa", "sip_tea", "eat_popcorn", "sip_eat_combo")) seatRightX else seatLeftX
                            val otherSeat = if (seatOffset == seatLeftX) seatRightX else seatLeftX
                            listOf(
                                Farm3DWorld.interactionAnchor(sofa, seatOffset, 0.16f, yawOffsetDeg = 0f),
                                Farm3DWorld.interactionAnchor(sofa, otherSeat, 0.16f, yawOffsetDeg = 0f)
                            )
                        } else {
                            decorMultiSideStandAnchors(sofa, 0.40f, 0.42f)
                        }
                        val sofaWx = Farm3DWorld.normToWorldX(sofa.posX)
                        val sofaWz = Farm3DWorld.normToWorldZ(sofa.posY)
                        if (alreadySeatedOnSofa) {
                            if (viewModel.consumeCoffeeTableTreat(activeChat, "popcorn", currentUserName)) {
                                popcornEndsAtMs = System.currentTimeMillis() + 40_000L
                                val a = candidates.first()
                                sendAvatarAction(a.wx, a.wz, activeSofaActionForTimers(), true, "house", facingYawDeg = a.yawDeg)
                            } else {
                                audioManager.play(FarmSfx.REJECT, view, FarmHaptic.REJECT)
                            }
                        } else {
                            val a = resolveDecorAnchor(sofa, candidates) ?: return
                            walkAndRunAtArrival(a.wx, a.wz, "idle", true, "house", a.yawDeg, targetDecorIdOverride = sofa.id, targetWorldX = sofaWx, targetWorldZ = sofaWz) {
                                if (viewModel.consumeCoffeeTableTreat(activeChat, "popcorn", currentUserName)) {
                                    popcornEndsAtMs = System.currentTimeMillis() + 40_000L
                                    val nextAct = activeSofaActionForTimers()
                                    sendAvatarAction(a.wx, a.wz, nextAct, true, "house", facingYawDeg = a.yawDeg)
                                } else {
                                    audioManager.play(FarmSfx.REJECT, view, FarmHaptic.REJECT)
                                }
                            }
                        }
                    }
                    "wardrobe_open" -> {
                        val a = resolveDecorAnchor(d, listOf(Farm3DWorld.interactionAnchor(d, 0f, 0.96f, yawOffsetDeg = 180f))) ?: return
                        walkAndRunAtArrival(a.wx, a.wz, "open_wardrobe", false, "house", a.yawDeg, targetFloor = d.floorLevel.coerceIn(1, 2), targetWorldX = dWx, targetWorldZ = dWz) {
                            showWardrobeSheet = true
                        }
                    }
                    "fire_warm" -> {
                        val a = resolveDecorAnchor(d, listOf(Farm3DWorld.interactionAnchor(d, 0f, 1.08f, yawOffsetDeg = 180f))) ?: return
                        walkAndRunAtArrival(a.wx, a.wz, "idle", true, "house", a.yawDeg, targetFloor = d.floorLevel.coerceIn(1, 2), targetWorldX = dWx, targetWorldZ = dWz) {
                            sendAvatarAction(a.wx, a.wz, "warm_fire", true, "house", facingYawDeg = a.yawDeg, targetFloor = d.floorLevel.coerceIn(1, 2))
                        }
                    }
                    "fire_load" -> {
                        val a = resolveDecorAnchor(d, listOf(Farm3DWorld.interactionAnchor(d, 0f, 1.08f, yawOffsetDeg = 180f))) ?: return
                        walkAndRunAtArrival(a.wx, a.wz, "take_wood", false, "house", a.yawDeg, targetFloor = d.floorLevel.coerceIn(1, 2), targetWorldX = dWx, targetWorldZ = dWz) {
                            audioManager.playRecorded("wood_fireplace", 0.54f)
                            viewModel.loadFireplaceWood(activeChat, currentUserName)
                        }
                    }
                    "barrel_pour_kitchen" -> {
                        val a = resolveDecorAnchor(d, listOf(Farm3DWorld.interactionAnchor(d, 0f, 0.88f, yawOffsetDeg = 180f)), radialFallbackRadius = 0.88f) ?: return
                        walkAndRunAtArrival(a.wx, a.wz, "idle", true, d.zone, a.yawDeg, targetFloor = d.floorLevel.coerceIn(1, 2), targetWorldX = dWx, targetWorldZ = dWz) {
                            if (viewModel.pourWaterBucketInto(activeChat, effectiveSelfAvatar, "kitchen_barrel", currentUserName)) {
                                localWaterBucketOverride = remainingBucketAfterBarrelPour(effectiveBucketCharges, activeChat.kitchenBarrelWater, KITCHEN_BARREL_CAPACITY)
                                sendAvatarAction(a.wx, a.wz, "pour_water", false, d.zone, facingYawDeg = a.yawDeg, targetFloor = d.floorLevel.coerceIn(1, 2))
                                audioManager.playRecorded("water_barrel", 0.52f)
                                audioManager.performHaptic(view, FarmHaptic.CONFIRM)
                            } else {
                                audioManager.play(FarmSfx.REJECT, view, FarmHaptic.REJECT)
                            }
                        }
                    }
                    "barrel_pour_garden" -> {
                        val a = resolveDecorAnchor(d, listOf(Farm3DWorld.interactionAnchor(d, 0f, 0.88f, yawOffsetDeg = 180f)), radialFallbackRadius = 0.88f) ?: return
                        walkAndRunAtArrival(a.wx, a.wz, "idle", true, d.zone, a.yawDeg, targetWorldX = dWx, targetWorldZ = dWz) {
                            if (viewModel.pourWaterBucketInto(activeChat, effectiveSelfAvatar, "garden_barrel", currentUserName)) {
                                localWaterBucketOverride = remainingBucketAfterBarrelPour(effectiveBucketCharges, activeChat.gardenBarrelWater, GARDEN_BARREL_CAPACITY)
                                sendAvatarAction(a.wx, a.wz, "pour_water", false, d.zone, facingYawDeg = a.yawDeg)
                                audioManager.playRecorded("water_barrel", 0.52f)
                                audioManager.performHaptic(view, FarmHaptic.CONFIRM)
                            } else {
                                audioManager.play(FarmSfx.REJECT, view, FarmHaptic.REJECT)
                            }
                        }
                    }
                    "barrel_fill_can" -> {
                        val a = resolveDecorAnchor(d, listOf(Farm3DWorld.interactionAnchor(d, 0f, 0.88f, yawOffsetDeg = 180f)), radialFallbackRadius = 0.88f) ?: return
                        walkAndRunAtArrival(a.wx, a.wz, "idle", true, d.zone, a.yawDeg, targetWorldX = dWx, targetWorldZ = dWz) {
                            val currentCan = effectiveWateringCanCharges
                            val needed = (WATERING_CAN_MAX_CHARGES - currentCan).coerceAtLeast(0L)
                            val drawn = minOf(needed, activeChat.gardenBarrelWater)
                            if (viewModel.refillWateringCanFromBarrel(activeChat, effectiveSelfAvatar, currentUserName)) {
                                localWateringCanOverride = (currentCan + drawn).coerceIn(0L, WATERING_CAN_MAX_CHARGES)
                                sendAvatarAction(a.wx, a.wz, "draw_water", false, d.zone, facingYawDeg = a.yawDeg)
                                audioManager.playRecorded("water_barrel", 0.46f)
                                audioManager.performHaptic(view, FarmHaptic.CONFIRM)
                            } else {
                                audioManager.play(FarmSfx.REJECT, view, FarmHaptic.REJECT)
                            }
                        }
                    }
                    "kitchen_open" -> showKitchenSheet = true
                    "kitchen_stir" -> {
                        val cSpec = ModelCustomSpec.decode(d.customSpec).clampedTo(ModelCustomizationCatalog.capabilityForDecor(d.accessoryId))
                        val stoveX = resolvedCounterStoveOffsetX(d, cSpec)
                        val candidate = Farm3DWorld.standingInteractionAnchor(d, stoveX, halfDepth = 0.43f, clearance = 0.45f, yawOffsetDeg = 180f)
                        val a = resolveDecorAnchor(d, listOf(candidate)) ?: return
                        walkAndRunAtArrival(a.wx, a.wz, "idle", true, "house", a.yawDeg, targetDecorIdOverride = d.id, targetWorldX = dWx, targetWorldZ = dWz) {
                            sendAvatarAction(a.wx, a.wz, "stir_pot", true, "house", facingYawDeg = a.yawDeg, pendingDecorId = d.id)
                            viewModel.showHint("Yemek karıştırılıyor...")
                            prepJob?.cancel()
                            prepJob = scope.launch {
                                delay(2600L)
                                if (selfAction == "stir_pot") {
                                    sendAvatarAction(a.wx, a.wz, "idle", true, "house", facingYawDeg = a.yawDeg, cancelTasks = false)
                                }
                                prepJob = null
                            }
                        }
                    }
                    "serve_dining_table", "serve_kitchen_counter", "serve_kitchen_bar", "serve_coffee_table", "serve_retro_fridge" -> {
                        val targetId = actionKey.removePrefix("serve_")
                        val liveChat = (viewModel.chatState.value as? UiState.Success)?.data ?: activeChat
                        walkAndServeReadyMeal(d, targetId, liveChat)
                    }
                    "eat_dining_table", "eat_kitchen_counter", "eat_kitchen_bar", "eat_retro_fridge" -> {
                        val targetId = actionKey.removePrefix("eat_")
                        val (hd, clr) = when (targetId) {
                            "dining_table" -> 0.54f to 0.36f
                            "kitchen_bar" -> 0.36f to 0.52f
                            "retro_fridge" -> 0.46f to 0.44f
                            else -> 0.43f to 0.45f
                        }
                        val candidates = if (targetId == "dining_table") {
                            decorMultiSideStandAnchors(d, hd, clr)
                        } else {
                            listOf(Farm3DWorld.standingInteractionAnchor(d, 0f, hd, clr, yawOffsetDeg = 180f))
                        }
                        val a = resolveDecorAnchor(d, candidates) ?: return
                        walkAndRunAtArrival(a.wx, a.wz, "idle", true, d.zone, a.yawDeg, targetDecorIdOverride = d.id, targetWorldX = dWx, targetWorldZ = dWz) {
                            if (viewModel.consumeServedMeal(activeChat, targetId, currentUserName)) {
                                audioManager.playRecorded("chew", 0.50f)
                                audioManager.performHaptic(view, FarmHaptic.CONFIRM)
                            }
                        }
                    }
                    "fridge_serve_table" -> {
                        val stored = activeChat.servedMealsData.mapNotNull { ServedMeal.decode(it) }
                            .firstOrNull { it.target == "retro_fridge" && it.servings > 0 }
                        val destDecor = mergedDecorItems.firstOrNull { it.accessoryId == "dining_table" }
                            ?: mergedDecorItems.firstOrNull { it.accessoryId == "kitchen_counter" }
                            ?: mergedDecorItems.firstOrNull { it.accessoryId == "kitchen_bar" }
                        if (stored == null || destDecor == null) {
                            viewModel.showHint("Taşınacak yemek veya masa bulunamadı.")
                            return
                        }
                        val fridgeCandidate = Farm3DWorld.standingInteractionAnchor(d, 0f, 0.46f, 0.44f, yawOffsetDeg = 180f)
                        val fridgeAnchor = resolveDecorAnchor(d, listOf(fridgeCandidate)) ?: return
                        val destTargetId = destDecor.accessoryId
                        val (destHd, destClr) = when (destTargetId) {
                            "dining_table" -> 0.54f to 0.36f
                            "kitchen_bar" -> 0.36f to 0.52f
                            else -> 0.43f to 0.45f
                        }
                        val destCandidates = if (destTargetId == "dining_table") {
                            decorMultiSideStandAnchors(destDecor, destHd, destClr)
                        } else {
                            listOf(Farm3DWorld.standingInteractionAnchor(destDecor, 0f, destHd, destClr, yawOffsetDeg = 180f))
                        }
                        val destWx = Farm3DWorld.normToWorldX(destDecor.posX)
                        val destWz = Farm3DWorld.normToWorldZ(destDecor.posY)
                        val destFloor = destDecor.floorLevel.coerceIn(1, 2)
                        val destResolved = Farm3DWorld.resolveReachableTargetAnchor(
                            startX = fridgeAnchor.wx,
                            startZ = fridgeAnchor.wz,
                            startFloor = d.floorLevel.coerceIn(1, 2),
                            targetX = destWx,
                            targetZ = destWz,
                            targetFloor = destFloor,
                            candidates = destCandidates,
                            customWalls = allEditableWalls,
                            openWindowKeys = activeChat.openWindowKeys.toSet(),
                            decorItems = mergedDecorItems,
                            floorOverrides = floorOverrides,
                            hox = activeChat.houseOffsetX.toFloat(),
                            hoz = activeChat.houseOffsetZ.toFloat(),
                            floor1BaseWallsOverride = Farm3DWorld.staticNonHouseWalls
                        )
                        if (destResolved == null) {
                            rejectWallBlockedInteraction()
                            return
                        }
                        val destAnchor = destResolved.anchor
                        walkAndRunAtArrival(fridgeAnchor.wx, fridgeAnchor.wz, "idle", true, d.zone, fridgeAnchor.yawDeg, targetDecorIdOverride = d.id, targetWorldX = dWx, targetWorldZ = dWz) {
                            scope.launch {
                                val liveAtFridge = (viewModel.chatState.value as? UiState.Success)?.data ?: activeChat
                                localFridgeOpenOverride = true
                                viewModel.setFridgeOpen(liveAtFridge, true, currentUserName)
                                audioManager.playRecorded("cabinet", 0.56f)
                                delay(280L)
                                localFridgeOpenOverride = false
                                viewModel.setFridgeOpen(liveAtFridge, false, currentUserName)
                                audioManager.playRecorded("cabinet", 0.52f)
                                walkAndRunAtArrival(destAnchor.wx, destAnchor.wz, "carry_meal", true, destDecor.zone, destAnchor.yawDeg, targetDecorIdOverride = destDecor.id, targetFloor = destFloor, targetWorldX = destWx, targetWorldZ = destWz) {
                                    val liveAtDest = (viewModel.chatState.value as? UiState.Success)?.data ?: liveAtFridge
                                    val ok = viewModel.transferServedMealFromFridge(liveAtDest, stored.id, destTargetId, currentUserName)
                                    if (ok) audioManager.play(FarmSfx.INTERACT, view, FarmHaptic.CONFIRM)
                                    sendAvatarAction(destAnchor.wx, destAnchor.wz, "idle", true, destDecor.zone, facingYawDeg = destAnchor.yawDeg, cancelTasks = false)
                                }
                            }
                        }
                    }
                    "sprinkler_toggle" -> {
                        val a = resolveDecorAnchor(d, listOf(Farm3DWorld.interactionAnchor(d, 0f, 0.85f, yawOffsetDeg = 180f)), radialFallbackRadius = 0.85f) ?: return
                        walkAndRunAtArrival(a.wx, a.wz, "idle", true, d.zone, a.yawDeg, targetWorldX = dWx, targetWorldZ = dWz) {
                            val on = viewModel.toggleSprinkler(activeChat, d.id, currentUserName)
                            audioManager.play(if (on) FarmSfx.WATER else FarmSfx.UI_TICK, view, FarmHaptic.TICK)
                        }
                    }
                    "curtain_toggle" -> {
                        val resolved = resolveWallDecor(d, allAnchorWalls) ?: d
                        val a = resolveDecorAnchor(resolved, listOf(Farm3DWorld.interactionAnchor(resolved, 0f, 0.65f, yawOffsetDeg = 180f))) ?: return
                        val cwWx = Farm3DWorld.normToWorldX(resolved.posX)
                        val cwWz = Farm3DWorld.normToWorldZ(resolved.posY)
                        walkAndRunAtArrival(a.wx, a.wz, "idle", true, resolved.zone, a.yawDeg, targetFloor = resolved.floorLevel.coerceIn(1, 2), targetWorldX = cwWx, targetWorldZ = cwWz) {
                            viewModel.toggleCurtainOpen(activeChat, d.id, currentUserName)
                            audioManager.playRecorded("curtain", 0.50f)
                            audioManager.performHaptic(view, FarmHaptic.TICK)
                        }
                    }
                    "fridge_toggle" -> {
                        val a = resolveDecorAnchor(d, listOf(Farm3DWorld.standingInteractionAnchor(d, 0f, 0.46f, 0.44f, yawOffsetDeg = 180f))) ?: return
                        walkAndRunAtArrival(a.wx, a.wz, "idle", true, d.zone, a.yawDeg, targetDecorIdOverride = d.id, targetWorldX = dWx, targetWorldZ = dWz) {
                            val liveChat = (viewModel.chatState.value as? UiState.Success)?.data ?: activeChat
                            val nextOpen = !(localFridgeOpenOverride ?: liveChat.fridgeOpen)
                            localFridgeOpenOverride = nextOpen
                            viewModel.setFridgeOpen(liveChat, nextOpen, currentUserName)
                            audioManager.playRecorded("cabinet", 0.56f)
                            audioManager.performHaptic(view, FarmHaptic.TICK)
                        }
                    }
                    "prop_toggle" -> {
                        // Yeni Paket Faz 2 — öğe bazlı cihaz/kapak/çekmece/lamba aç-kapa.
                        val a = resolveDecorAnchor(d, listOf(Farm3DWorld.interactionAnchor(d, 0f, 0.62f, yawOffsetDeg = 180f)), radialFallbackRadius = 0.72f) ?: return
                        walkAndRunAtArrival(a.wx, a.wz, "idle", true, d.zone, a.yawDeg, targetDecorIdOverride = d.id, targetFloor = d.floorLevel.coerceIn(1, 2), targetWorldX = dWx, targetWorldZ = dWz) {
                            val liveChat = (viewModel.chatState.value as? UiState.Success)?.data ?: activeChat
                            viewModel.togglePropOpen(liveChat, d.id, d.accessoryId, currentUserName)
                            if (com.example.data.model.OpenPropCatalog.isLampProp(d.accessoryId)) {
                                audioManager.play(FarmSfx.INTERACT, view, FarmHaptic.TICK)
                            } else {
                                audioManager.playRecorded("cabinet", 0.54f)
                                audioManager.performHaptic(view, FarmHaptic.TICK)
                            }
                        }
                    }
                    "bowl_feed" -> {
                        val a = resolveDecorAnchor(d, listOf(Farm3DWorld.interactionAnchor(d, 0f, 0.78f, yawOffsetDeg = 180f)), radialFallbackRadius = 0.78f) ?: return
                        walkAndRunAtArrival(a.wx, a.wz, "fill_corner_bowl", false, d.zone, a.yawDeg, targetWorldX = dWx, targetWorldZ = dWz) {
                            viewModel.refillCornerBowl(activeChat, "feed", currentUserName)
                        }
                    }
                    "bowl_water" -> {
                        val a = resolveDecorAnchor(d, listOf(Farm3DWorld.interactionAnchor(d, 0f, 0.78f, yawOffsetDeg = 180f)), radialFallbackRadius = 0.78f) ?: return
                        walkAndRunAtArrival(a.wx, a.wz, "idle", true, d.zone, a.yawDeg, targetWorldX = dWx, targetWorldZ = dWz) {
                            if (viewModel.pourWaterBucketInto(activeChat, effectiveSelfAvatar, "corner_water_bowl", currentUserName)) {
                                val nextBucket = (effectiveBucketCharges - 1L).coerceAtLeast(0L)
                                localWaterBucketOverride = nextBucket
                                sendAvatarAction(a.wx, a.wz, if (nextBucket > 0L) "carry_water" else "pour_water", nextBucket > 0L, d.zone, facingYawDeg = a.yawDeg)
                                audioManager.playRecorded("pour", 0.50f)
                                audioManager.performHaptic(view, FarmHaptic.CONFIRM)
                            } else {
                                audioManager.play(FarmSfx.REJECT, view, FarmHaptic.REJECT)
                            }
                        }
                    }
                    "trough_fill" -> {
                        val a = resolveDecorAnchor(d, listOf(Farm3DWorld.interactionAnchor(d, 0f, 0.90f, yawOffsetDeg = 180f)), radialFallbackRadius = 0.90f) ?: return
                        walkAndRunAtArrival(a.wx, a.wz, "idle", true, d.zone, a.yawDeg, targetWorldX = dWx, targetWorldZ = dWz) {
                            if (viewModel.pourWaterBucketInto(activeChat, effectiveSelfAvatar, "water_trough", currentUserName)) {
                                val nextBucket = (effectiveBucketCharges - 1L).coerceAtLeast(0L)
                                localWaterBucketOverride = nextBucket
                                sendAvatarAction(a.wx, a.wz, if (nextBucket > 0L) "carry_water" else "pour_water", nextBucket > 0L, d.zone, facingYawDeg = a.yawDeg)
                                audioManager.playRecorded("water_barrel", 0.52f)
                                audioManager.performHaptic(view, FarmHaptic.CONFIRM)
                            } else {
                                audioManager.play(FarmSfx.REJECT, view, FarmHaptic.REJECT)
                            }
                        }
                    }
                    "bed_sleep" -> {
                        bedQuiltCovered = false
                        enterBedWithPajamas(d, activeChat, coverAfterArrival = false)
                    }
                    "bed_quilt_cover" -> {
                        if (selfAction != "sleep") {
                            enterBedWithPajamas(d, activeChat, coverAfterArrival = true)
                        } else {
                            playCoverPullAnimation("pull_quilt", "sleep") { bedQuiltCovered = true }
                            viewModel.showHint("Yorgan örtüldü, iyi uykular!")
                        }
                    }
                    "bed_quilt_uncover" -> {
                        playCoverPullAnimation("pull_quilt", "sleep") { bedQuiltCovered = false }
                        viewModel.showHint("Yorgan açıldı.")
                    }
                    "tub_bath" -> {
                        val preEntryPt = Farm3DWorld.Point2D(selfTargetX, selfTargetZ)
                        val a = resolveDecorAnchor(d, listOf(Farm3DWorld.interactionAnchor(d, -0.28f, 0.0f, yawOffsetDeg = 90f))) ?: return
                        walkAndRunAtArrival(a.wx, a.wz, "idle", true, "house", a.yawDeg, targetDecorIdOverride = d.id, targetWorldX = dWx, targetWorldZ = dWz) {
                            activeFurnitureEntryPt = preEntryPt
                            audioManager.performHaptic(view, FarmHaptic.CONFIRM)
                            sendAvatarAction(a.wx, a.wz, "bath", continuous = true, zone = "house", facingYawDeg = a.yawDeg, pendingDecorId = d.id)
                            viewModel.performSocialActivity(activeChat, SocialActivity.BATH, currentUserName)
                        }
                    }
                    "tv_watch" -> {
                        viewModel.setTvOn(activeChat, true, currentUserName)
                        viewModel.claimTvRemote(activeChat, currentUid)
                        val sofa = mergedDecorItems.firstOrNull { it.accessoryId == "cozy_sofa" }
                        if (sofa != null) {
                            val (seatLeftX, seatRightX) = Farm3DWorld.cozySofaSeatOffsetsX(sofa)
                            val partnerAction = avatarsList.firstOrNull { it.userId != currentUid }
                            val seatOffset = if (partnerAction?.activeAction in listOf("cozy_tv", "sit_sofa", "sip_tea", "eat_popcorn", "sip_eat_combo")) seatRightX else seatLeftX
                            val otherSeat = if (seatOffset == seatLeftX) seatRightX else seatLeftX
                            val a = resolveDecorAnchor(
                                sofa,
                                listOf(
                                    Farm3DWorld.interactionAnchor(sofa, seatOffset, 0.16f, yawOffsetDeg = 0f),
                                    Farm3DWorld.interactionAnchor(sofa, otherSeat, 0.16f, yawOffsetDeg = 0f)
                                )
                            ) ?: return
                            val sofaWx = Farm3DWorld.normToWorldX(sofa.posX)
                            val sofaWz = Farm3DWorld.normToWorldZ(sofa.posY)
                            sofaBlanketCovered = false
                            walkAndRunAtArrival(a.wx, a.wz, "idle", true, "house", a.yawDeg, targetDecorIdOverride = sofa.id, targetWorldX = sofaWx, targetWorldZ = sofaWz) {
                                sendAvatarAction(a.wx, a.wz, "cozy_tv", true, "house", facingYawDeg = a.yawDeg, pendingDecorId = sofa.id)
                            }
                        } else {
                            val a = resolveDecorAnchor(d, listOf(Farm3DWorld.interactionAnchor(d, 0f, 1.15f, yawOffsetDeg = 180f))) ?: return
                            walkAndRunAtArrival(a.wx, a.wz, "idle", true, "house", a.yawDeg, targetDecorIdOverride = d.id, targetFloor = d.floorLevel.coerceIn(1, 2), targetWorldX = dWx, targetWorldZ = dWz) {
                                sendAvatarAction(a.wx, a.wz, "watch_tv", true, "house", facingYawDeg = a.yawDeg, targetFloor = d.floorLevel.coerceIn(1, 2))
                            }
                        }
                    }
                    "hay_restock" -> {
                        val a = resolveDecorAnchor(d, listOf(Farm3DWorld.interactionAnchor(d, 0f, 0.85f, yawOffsetDeg = 180f)), radialFallbackRadius = 0.85f) ?: return
                        walkAndRunAtArrival(a.wx, a.wz, "restock_hay", false, d.zone, a.yawDeg, targetWorldX = dWx, targetWorldZ = dWz) {
                            audioManager.performHaptic(view, FarmHaptic.CONFIRM)
                            viewModel.recordActivityHint(activeChat, currentUserName, "Samanlar tazelendi, ahır mis gibi oldu!")
                        }
                    }
                    "chair_sit" -> {
                        // Yeni Paket Faz 3 — GLB-native kanepe/sandalye/tabure: oturma
                        // anchor'ı katalog derinliğiyle orantılı (parametric sabit 0.08 m
                        // yalnız parametric/bilinmeyen kimliklerde kalır).
                        val glbSeat = com.example.data.model.SeatingFurnitureCatalog.isSeatOrChair(d.accessoryId)
                        val seatZ = if (glbSeat) {
                            val refD = com.example.data.model.ModelCustomizationCatalog
                                .capabilityForDecor(d.accessoryId)?.refDepth ?: 0.45f
                            (refD * 0.18f).coerceIn(0.05f, 0.30f)
                        } else {
                            0.08f
                        }
                        val a = resolveDecorAnchor(d, listOf(Farm3DWorld.interactionAnchor(d, 0f, seatZ, yawOffsetDeg = 0f))) ?: return
                        walkAndRunAtArrival(a.wx, a.wz, "idle", true, "house", a.yawDeg, targetDecorIdOverride = d.id, targetWorldX = dWx, targetWorldZ = dWz) {
                            audioManager.playRecorded("idle_chair_pull", 0.52f)
                            sendAvatarAction(a.wx, a.wz, "sit_bench", continuous = true, zone = "house", facingYawDeg = a.yawDeg, pendingDecorId = d.id)
                        }
                    }
                    "bar_sit" -> {
                        sitAtKitchenBar(d)
                    }
                    "light_toggle" -> {
                        walkAndToggleLightSwitch(d, activeChat)
                    }
                    "wb_take" -> {
                        val a = resolveDecorAnchor(d, listOf(Farm3DWorld.interactionAnchor(d, -0.82f, 0.0f, yawOffsetDeg = 90f)), radialFallbackRadius = 0.82f) ?: return
                        walkAndRunAtArrival(a.wx, a.wz, "idle", true, d.zone, a.yawDeg, targetWorldX = dWx, targetWorldZ = dWz) {
                            val liveChat = (viewModel.chatState.value as? UiState.Success)?.data ?: activeChat
                            liveWheelbarrowPose.set(null)
                            val parkedLogs = (liveChat.forestCutData[com.example.data.model.WHEELBARROW_LOGS_KEY] ?: 0L).toInt().coerceIn(0, 8)
                            carriedLogsCount = parkedLogs
                            isPushingWheelbarrow = true
                            audioManager.playRecorded("cart_lower", 0.52f)
                            audioManager.performHaptic(view, FarmHaptic.CONFIRM)
                            val msg = if (parkedLogs > 0) {
                                "El arabası alındı ($parkedLogs odun yüklü)!"
                            } else {
                                "El arabası alındı! Ormandaki odunları yükleyip odunluğa götür."
                            }
                            viewModel.showHint(msg)
                        }
                    }
                    "wb_drop" -> {
                        dropWheelbarrowInFront()
                    }
                    "woodshed_unload" -> {
                        if (isHandlingCartCargo) return
                        val otherBoxes = ArrayList<Farm3DWorld.WallBox>().apply {
                            addAll(Farm3DWorld.customWallsToBoxes(allEditableWalls.filter { it.floor <= 1 }))
                            mergedDecorItems.filter { it.floorLevel <= 1 && it.id != d.id && it.accessoryId != "wheelbarrow" }
                                .mapNotNullTo(this) { Farm3DWorld.decorCollisionBox(it) }
                        }
                        val parkPt = Farm3DWorld.findWoodshedUnloadSpot(d, otherBoxes, Farm3DWorld.solidWalls)
                        val shedWx = Farm3DWorld.normToWorldX(d.posX)
                        val shedWz = Farm3DWorld.normToWorldZ(d.posY)
                        val faceYaw = Farm3DWorld.normalizeYawDeg(
                            Math.toDegrees(kotlin.math.atan2((shedWx - parkPt.x).toDouble(), (shedWz - parkPt.z).toDouble())).toFloat()
                        )
                        walkAndRunAtArrival(parkPt.x, parkPt.z, "idle", true, d.zone, faceYaw) {
                            val liveChat = (viewModel.chatState.value as? UiState.Success)?.data ?: activeChat
                            if (isHandlingCartCargo || !isPushingWheelbarrow) return@walkAndRunAtArrival
                            isHandlingCartCargo = true
                            selfFacingYawDeg = faceYaw
                            selfAction = "woodshed_unload"
                            selfActionTick++
                            scope.launch {
                                delay(480L)
                                viewModel.depositLogsToWoodshed(liveChat, carriedLogsCount, currentUserName) { stored ->
                                    carriedLogsCount = (carriedLogsCount - stored).coerceAtLeast(0)
                                    if (stored > 0) audioManager.playRecorded("wood_unload", 0.54f)
                                    audioManager.performHaptic(view, FarmHaptic.CONFIRM)
                                }
                                delay(420L)
                                isHandlingCartCargo = false
                                if (selfAction == "woodshed_unload") {
                                    selfAction = "idle"
                                    selfActionTick++
                                }
                                dropWheelbarrowInFront(overridePose = Triple(parkPt.x, parkPt.z, faceYaw))
                            }
                        }
                    }
                    else -> {
                        val a = resolveDecorAnchor(d, decorMultiSideStandAnchors(d, 0.42f, 0.42f), radialFallbackRadius = 0.85f) ?: return
                        walkAndRunAtArrival(a.wx, a.wz, "inspect_prop", false, d.zone, a.yawDeg, targetFloor = d.floorLevel.coerceIn(1, 2), targetWorldX = dWx, targetWorldZ = dWz) {}
                    }
                }
            }
            is AnchoredBubbleTarget.ForestTree -> {
                if (!target.isStump) {
                    if (isPushingWheelbarrow) {
                        val dx = selfTargetX - target.worldX
                        val dz = selfTargetZ - target.worldZ
                        val len = kotlin.math.hypot(dx, dz)
                        val nx = if (len > 0.05f) dx / len else 0f
                        val nz = if (len > 0.05f) dz / len else 1f
                        val t1x = -nz; val t1z = nx
                        val c1x = target.worldX + nx * 1.10f + t1x * 1.45f
                        val c1z = target.worldZ + nz * 1.10f + t1z * 1.45f
                        val c2x = target.worldX + nx * 1.10f - t1x * 1.45f
                        val c2z = target.worldZ + nz * 1.10f - t1z * 1.45f
                        val c1Out = maxOf(0f, -24.5f - c1x, c1x - 12.8f, -11.5f - c1z, c1z - 11.6f)
                        val c2Out = maxOf(0f, -24.5f - c2x, c2x - 12.8f, -11.5f - c2z, c2z - 11.6f)
                        val (rawCartX, rawCartZ) = if (c1Out <= c2Out) c1x to c1z else c2x to c2z
                        val cartX = rawCartX.coerceIn(-24.8f, 13.0f)
                        val cartZ = rawCartZ.coerceIn(-11.6f, 11.8f)
                        val standX = (cartX + nx * Farm3DWorld.WHEELBARROW_PUSH_OFFSET).coerceIn(-24.0f, 12.5f)
                        val standZ = (cartZ + nz * Farm3DWorld.WHEELBARROW_PUSH_OFFSET).coerceIn(-11.0f, 11.4f)
                        val parkYaw = Farm3DWorld.normalizeYawDeg(
                            Math.toDegrees(kotlin.math.atan2((cartX - standX).toDouble(), (cartZ - standZ).toDouble())).toFloat()
                        )
                        walkAndRunAtArrival(standX, standZ, "idle", true, "garden", parkYaw) {
                            dropWheelbarrowInFront(overridePose = Triple(standX, standZ, parkYaw)) {
                                val liveChat = (viewModel.chatState.value as? UiState.Success)?.data ?: activeChat
                                startChopTree(target, liveChat)
                            }
                        }
                    } else {
                        startChopTree(target, activeChat)
                    }
                }
            }
            is AnchoredBubbleTarget.ForestLogPile -> {
                val parkedCart = if (!isPushingWheelbarrow) {
                    mergedDecorItems.firstOrNull { it.accessoryId == "wheelbarrow" }
                } else null
                val parkedCartNear = parkedCart != null && isParkedWheelbarrowNearLogPile(
                    cartWx = Farm3DWorld.normToWorldX(parkedCart.posX),
                    cartWz = Farm3DWorld.normToWorldZ(parkedCart.posY),
                    pileWx = target.worldX,
                    pileWz = target.worldZ
                )
                if (!isPushingWheelbarrow && !parkedCartNear) {
                    audioManager.play(FarmSfx.REJECT, view, FarmHaptic.REJECT)
                    viewModel.showHint("El arabasını odun yığınına yaklaştır (8 birim) veya eline al!")
                } else {
                    val stand = Farm3DWorld.toolActionStandAnchor(target.worldX, target.worldZ, "sweep", selfTargetX, selfTargetZ)
                    if (isHandlingCartCargo) return
                    walkAndRunAtArrival(stand.wx, stand.wz, "load_logs", false, "garden", stand.yawDeg) {
                        if (isHandlingCartCargo) return@walkAndRunAtArrival
                        val useHeldCart = isPushingWheelbarrow
                        if (!useHeldCart) {
                            val liveCart = mergedDecorItems.firstOrNull { it.accessoryId == "wheelbarrow" }
                            if (liveCart == null || !isParkedWheelbarrowNearLogPile(
                                    Farm3DWorld.normToWorldX(liveCart.posX),
                                    Farm3DWorld.normToWorldZ(liveCart.posY),
                                    target.worldX,
                                    target.worldZ
                                )
                            ) {
                                viewModel.showHint("El arabasını odun yığınına yaklaştır (8 birim) veya eline al!")
                                return@walkAndRunAtArrival
                            }
                        }
                        isHandlingCartCargo = true
                        scope.launch {
                            delay(260L)
                            audioManager.playRecorded("wood_pick", 0.50f)
                            delay(640L)
                            val liveChat = (viewModel.chatState.value as? UiState.Success)?.data ?: activeChat
                            val currentLogs = if (useHeldCart) {
                                carriedLogsCount
                            } else {
                                (liveChat.forestCutData[WHEELBARROW_LOGS_KEY] ?: 0L).toInt().coerceIn(0, 8)
                            }
                            viewModel.pickupForestLogs(liveChat, target.tree.id, 8 - currentLogs, currentUserName) { loaded ->
                                val nextLogs = (currentLogs + loaded).coerceAtMost(8)
                                if (useHeldCart) {
                                    carriedLogsCount = nextLogs
                                } else if (loaded > 0) {
                                    val latestChat = (viewModel.chatState.value as? UiState.Success)?.data ?: liveChat
                                    viewModel.setParkedWheelbarrowLogs(latestChat, nextLogs)
                                }
                                if (loaded > 0) {
                                    audioManager.playRecorded("wood_load_cart", 0.52f)
                                    audioManager.performHaptic(view, FarmHaptic.CONFIRM)
                                }
                            }
                            delay(280L)
                            isHandlingCartCargo = false
                            sendAvatarAction(stand.wx, stand.wz, "idle", true, "garden", facingYawDeg = stand.yawDeg, cancelTasks = false)
                        }
                    }
                }
            }
            is AnchoredBubbleTarget.YardPile -> {
                val isSnow = target.pile.kind == "snow"
                val stand = Farm3DWorld.toolActionStandAnchor(target.worldX, target.worldZ, if (isSnow) "shovel" else "rake", selfTargetX, selfTargetZ)
                walkAndRunAtArrival(stand.wx, stand.wz, if (isSnow) "shovel" else "rake", false, "garden", stand.yawDeg) {
                    audioManager.performHaptic(view, FarmHaptic.CONFIRM)
                    viewModel.clearYardPile(activeChat, target.pile.id, if (isSnow) "Kar" else "Yaprak", currentUserName)
                }
            }
            is AnchoredBubbleTarget.CornerBowl -> {
                val primaryStand = Farm3DWorld.toolActionStandAnchor(target.worldX, target.worldZ, "sweep", selfTargetX, selfTargetZ)
                val stand = resolveTargetAnchor(target.worldX, target.worldZ, 1, listOf(primaryStand), radialFallbackRadius = 0.75f) ?: return
                if (target.kind == "feed") {
                    walkAndRunAtArrival(stand.wx, stand.wz, "fill_corner_bowl", false, "garden", stand.yawDeg, targetWorldX = target.worldX, targetWorldZ = target.worldZ) {
                        viewModel.refillCornerBowl(activeChat, "feed", currentUserName)
                    }
                } else {
                    walkAndRunAtArrival(stand.wx, stand.wz, "idle", true, "garden", stand.yawDeg, targetWorldX = target.worldX, targetWorldZ = target.worldZ) {
                        if (viewModel.pourWaterBucketInto(activeChat, effectiveSelfAvatar, "corner_water_bowl", currentUserName)) {
                            val nextBucket = (effectiveBucketCharges - 1L).coerceAtLeast(0L)
                            localWaterBucketOverride = nextBucket
                            sendAvatarAction(stand.wx, stand.wz, if (nextBucket > 0L) "carry_water" else "pour_water", nextBucket > 0L, "garden", facingYawDeg = stand.yawDeg)
                            audioManager.playRecorded("pour", 0.50f)
                            audioManager.performHaptic(view, FarmHaptic.CONFIRM)
                        } else {
                            audioManager.play(FarmSfx.REJECT, view, FarmHaptic.REJECT)
                        }
                    }
                }
            }
            is AnchoredBubbleTarget.Woodshed -> {
                val primaryStand = Farm3DWorld.toolActionStandAnchor(target.worldX, target.worldZ, "sweep", selfTargetX, selfTargetZ)
                if (actionKey == "woodshed_unload") {
                    val shedDecor = mergedDecorItems.firstOrNull { it.accessoryId == "woodshed" }
                    val otherBoxes = ArrayList<Farm3DWorld.WallBox>().apply {
                        addAll(Farm3DWorld.customWallsToBoxes(allEditableWalls.filter { it.floor <= 1 }))
                        mergedDecorItems.filter { it.floorLevel <= 1 && it.id != shedDecor?.id && it.accessoryId != "wheelbarrow" }
                            .mapNotNullTo(this) { Farm3DWorld.decorCollisionBox(it) }
                    }
                    val parkPt = shedDecor?.let { Farm3DWorld.findWoodshedUnloadSpot(it, otherBoxes, Farm3DWorld.solidWalls) }
                        ?: Farm3DWorld.Point2D(primaryStand.wx, primaryStand.wz)
                    val faceYaw = Farm3DWorld.normalizeYawDeg(
                        Math.toDegrees(kotlin.math.atan2((target.worldX - parkPt.x).toDouble(), (target.worldZ - parkPt.z).toDouble())).toFloat()
                    )
                    val unloadAnchor = resolveTargetAnchor(
                        targetX = target.worldX,
                        targetZ = target.worldZ,
                        targetFloor = 1,
                        candidates = listOf(com.example.ui.farm3d.InteractionAnchor(parkPt.x, parkPt.z, faceYaw), primaryStand),
                        radialFallbackRadius = 1.65f
                    ) ?: return
                    walkAndRunAtArrival(unloadAnchor.wx, unloadAnchor.wz, "idle", true, "garden", unloadAnchor.yawDeg, targetWorldX = target.worldX, targetWorldZ = target.worldZ) {
                        val liveChat = (viewModel.chatState.value as? UiState.Success)?.data ?: activeChat
                        if (isHandlingCartCargo || !isPushingWheelbarrow) return@walkAndRunAtArrival
                        isHandlingCartCargo = true
                        selfFacingYawDeg = unloadAnchor.yawDeg
                        selfAction = "woodshed_unload"
                        selfActionTick++
                        scope.launch {
                            delay(480L)
                            viewModel.depositLogsToWoodshed(liveChat, carriedLogsCount, currentUserName) { stored ->
                                carriedLogsCount = (carriedLogsCount - stored).coerceAtLeast(0)
                                if (stored > 0) audioManager.playRecorded("wood_unload", 0.54f)
                                audioManager.performHaptic(view, FarmHaptic.CONFIRM)
                            }
                            delay(420L)
                            isHandlingCartCargo = false
                            if (selfAction == "woodshed_unload") {
                                selfAction = "idle"
                                selfActionTick++
                            }
                            dropWheelbarrowInFront(overridePose = Triple(unloadAnchor.wx, unloadAnchor.wz, unloadAnchor.yawDeg))
                        }
                    }
                } else {
                    val stand = resolveTargetAnchor(target.worldX, target.worldZ, 1, listOf(primaryStand), radialFallbackRadius = 0.85f) ?: return
                    walkAndRunAtArrival(stand.wx, stand.wz, "take_wood", false, "garden", stand.yawDeg, targetWorldX = target.worldX, targetWorldZ = target.worldZ) {
                        audioManager.playRecorded("wood_pick", 0.54f)
                        viewModel.loadFireplaceWood(activeChat, currentUserName)
                    }
                }
            }
        }
    }

    // Automatic sprinkler hydration sweep on load (waters neighboring plots!)
    LaunchedEffect(serverDecorItems.size, plots.size, chat?.sprinklerOffIds) {
        val activeChat = chat ?: return@LaunchedEffect
        val sprinklers = serverDecorItems.filter { it.accessoryId == "sprinkler" && it.id !in activeChat.sprinklerOffIds }
        if (sprinklers.isEmpty()) return@LaunchedEffect
        val dryNearby = plots.firstOrNull { plot ->
            if (plot.species.isBlank()) return@firstOrNull false
            val report = GardenClockEngine.evaluatePlotHealth(plot, nowMs)
            if (!report.state.canWater || plot.hydration >= 85L) return@firstOrNull false
            val pc = Farm3DWorld.plotWorldCenter(plot.slotIndex.toInt())
            sprinklers.any { sp ->
                val sx = Farm3DWorld.normToWorldX(sp.posX)
                val sz = Farm3DWorld.normToWorldZ(sp.posY)
                kotlin.math.hypot(pc.x - sx, pc.z - sz) <= (3.8f + sp.level * 0.9f)
            }
        }
        if (dryNearby != null) {
            viewModel.water(activeChat, dryNearby, "Fıskiye")
        }
    }

    fun handleFurnitureInteraction(
        decor: GardenDecor,
        hitWorldX: Float = Float.NaN,
        hitWorldZ: Float = Float.NaN
    ) {
        val activeChat = chat ?: return
        if (isParkingWheelbarrow || isTransferringBucket || wellDrawRun != null) return
        if ((isPushingWheelbarrow && decor.accessoryId !in setOf("wheelbarrow","woodshed")) ||
            (hasCarriedBucket() && decor.accessoryId !in setOf("kitchen_water_barrel","garden_water_barrel","water_trough","corner_water_bowl"))) { handsFree(); return }
        val prop = FarmLifeCatalog.propById(decor.accessoryId)

        if (prop.fruitId != null) {
            val dWx = Farm3DWorld.normToWorldX(decor.posX)
            val dWz = Farm3DWorld.normToWorldZ(decor.posY)
            val anchor = resolveDecorAnchor(
                decor,
                listOf(Farm3DWorld.interactionAnchor(decor, 0f, 1.05f, yawOffsetDeg = 180f)),
                radialFallbackRadius = 1.05f
            ) ?: return
            walkAndRunAtArrival(anchor.wx, anchor.wz, "harvest_tree", continuous = false, zone = "garden", facingYawDeg = anchor.yawDeg, targetWorldX = dWx, targetWorldZ = dWz) {
                audioManager.play(FarmSfx.HARVEST, view, FarmHaptic.CONFIRM)
                if (!decor.id.startsWith("std_")) {
                    viewModel.harvestTree(activeChat, decor, currentUserName)
                } else {
                    viewModel.recordActivityHint(activeChat, currentUserName, "${prop.name} sallandı, taze meyve toplandı!")
                }
            }
            return
        }

        if (!com.example.data.model.isStairProp(decor.accessoryId)) {
            val targetFl = decor.floorLevel.coerceIn(1, 2)
            if (targetFl >= 2 && selfFloor < 2) {
                val hasStair = mergedDecorItems.any {
                    com.example.data.model.ModelCustomSpec.decode(it.customSpec).floor <= 1 &&
                        com.example.data.model.isStairProp(it.accessoryId)
                }
                if (!hasStair) {
                    viewModel.showHint("Önce üst kata çıkan bir merdiven yerleştir.")
                    return
                }
            }
            selfTargetFloor = targetFl
        }

        val propSfx = when (decor.accessoryId) {
            "sprinkler" -> FarmSfx.WATER
            else -> FarmSfx.INTERACT
        }
        val dWx = Farm3DWorld.normToWorldX(decor.posX)
        val dWz = Farm3DWorld.normToWorldZ(decor.posY)
        val targetFl = decor.floorLevel.coerceIn(1, 2)

        // Rotation-aware dual seating & exact local-to-world furniture orientation!
        val partnerAction = avatarsList.firstOrNull { it.userId != currentUid }
        when (decor.accessoryId) {
            "cozy_sofa" -> {
                val (seatLeftX, seatRightX) = Farm3DWorld.cozySofaSeatOffsetsX(decor)
                val fallbackSeat = if (partnerAction?.activeAction in listOf("cozy_tv", "sit_sofa", "sip_tea", "eat_popcorn", "sip_eat_combo")) seatRightX else seatLeftX
                val seatOffset = Farm3DWorld.pickClosestSeatOffsetX(decor, hitWorldX, hitWorldZ, fallbackSeat)
                val otherSeat = if (seatOffset == seatLeftX) seatRightX else seatLeftX
                val anchor = resolveDecorAnchor(
                    decor,
                    listOf(
                        Farm3DWorld.interactionAnchor(decor, seatOffset, 0.16f, yawOffsetDeg = 0f),
                        Farm3DWorld.interactionAnchor(decor, otherSeat, 0.16f, yawOffsetDeg = 0f)
                    )
                ) ?: return
                sofaBlanketCovered = false
                walkAndRunAtArrival(anchor.wx, anchor.wz, "idle", true, "house", anchor.yawDeg, targetDecorIdOverride = decor.id, targetWorldX = dWx, targetWorldZ = dWz) {
                    sendAvatarAction(anchor.wx, anchor.wz, "sit_sofa", continuous = true, zone = "house", facingYawDeg = anchor.yawDeg, pendingDecorId = decor.id)
                }
            }
            "double_bed" -> {
                audioManager.play(propSfx, view, FarmHaptic.TICK)
                bedQuiltCovered = false
                enterBedWithPajamas(decor, activeChat, coverAfterArrival = false, hitWorldX = hitWorldX, hitWorldZ = hitWorldZ)
            }
            "fireplace" -> {
                val anchor = resolveDecorAnchor(decor, listOf(Farm3DWorld.interactionAnchor(decor, 0f, 1.08f, yawOffsetDeg = 180f))) ?: return
                audioManager.play(propSfx, view, FarmHaptic.TICK)
                walkAndRunAtArrival(anchor.wx, anchor.wz, "idle", true, "house", anchor.yawDeg, targetFloor = targetFl, targetWorldX = dWx, targetWorldZ = dWz) {
                    sendAvatarAction(anchor.wx, anchor.wz, "warm_fire", continuous = true, zone = "house", facingYawDeg = anchor.yawDeg, targetFloor = targetFl)
                    viewModel.performSocialActivity(activeChat, SocialActivity.WARM_FIRE, currentUserName)
                }
            }
            "kitchen_counter" -> {
                val cSpec = ModelCustomSpec.decode(decor.customSpec).clampedTo(ModelCustomizationCatalog.capabilityForDecor(decor.accessoryId))
                val stoveX = resolvedCounterStoveOffsetX(decor, cSpec)
                val anchor = resolveDecorAnchor(decor, listOf(Farm3DWorld.standingInteractionAnchor(decor, stoveX, halfDepth = 0.43f, clearance = 0.45f, yawOffsetDeg = 180f))) ?: return
                audioManager.play(propSfx, view, FarmHaptic.TICK)
                walkAndRunAtArrival(anchor.wx, anchor.wz, "idle", true, "house", anchor.yawDeg, targetDecorIdOverride = decor.id, targetFloor = targetFl, targetWorldX = dWx, targetWorldZ = dWz) {
                    sendAvatarAction(anchor.wx, anchor.wz, "cook", continuous = true, zone = "house", facingYawDeg = anchor.yawDeg, pendingDecorId = decor.id, targetFloor = targetFl)
                    viewModel.performSocialActivity(activeChat, SocialActivity.COOK, currentUserName)
                }
            }
            "kitchen_bar" -> {
                sitAtKitchenBar(decor, hitWorldX, hitWorldZ)
            }
            "kitchen_water_barrel" -> {
                val anchor = resolveDecorAnchor(decor, listOf(Farm3DWorld.interactionAnchor(decor, 0f, 0.88f, yawOffsetDeg = 180f)), radialFallbackRadius = 0.88f) ?: return
                audioManager.play(propSfx, view, FarmHaptic.TICK)
                walkAndRunAtArrival(anchor.wx, anchor.wz, "idle", true, decor.zone, anchor.yawDeg, targetFloor = targetFl, targetWorldX = dWx, targetWorldZ = dWz) {
                    if (viewModel.pourWaterBucketInto(activeChat, effectiveSelfAvatar, "kitchen_barrel", currentUserName)) {
                        localWaterBucketOverride = remainingBucketAfterBarrelPour(effectiveBucketCharges, activeChat.kitchenBarrelWater, KITCHEN_BARREL_CAPACITY)
                        sendAvatarAction(anchor.wx, anchor.wz, "pour_water", false, decor.zone, facingYawDeg = anchor.yawDeg, targetFloor = targetFl)
                        audioManager.playRecorded("water_barrel", 0.52f)
                        audioManager.performHaptic(view, FarmHaptic.CONFIRM)
                    } else {
                        audioManager.play(FarmSfx.REJECT, view, FarmHaptic.REJECT)
                    }
                }
            }
            "garden_water_barrel" -> {
                val anchor = resolveDecorAnchor(decor, listOf(Farm3DWorld.interactionAnchor(decor, 0f, 0.88f, yawOffsetDeg = 180f)), radialFallbackRadius = 0.88f) ?: return
                audioManager.play(propSfx, view, FarmHaptic.TICK)
                walkAndRunAtArrival(anchor.wx, anchor.wz, "idle", true, decor.zone, anchor.yawDeg, targetWorldX = dWx, targetWorldZ = dWz) {
                    if (effectiveBucketCharges > 0L) {
                        if (viewModel.pourWaterBucketInto(activeChat, effectiveSelfAvatar, "garden_barrel", currentUserName)) {
                            localWaterBucketOverride = remainingBucketAfterBarrelPour(effectiveBucketCharges, activeChat.gardenBarrelWater, GARDEN_BARREL_CAPACITY)
                            sendAvatarAction(anchor.wx, anchor.wz, "pour_water", false, decor.zone, facingYawDeg = anchor.yawDeg)
                            audioManager.playRecorded("water_barrel", 0.52f)
                            audioManager.performHaptic(view, FarmHaptic.CONFIRM)
                        } else {
                            audioManager.play(FarmSfx.REJECT, view, FarmHaptic.REJECT)
                        }
                    } else {
                        val currentCan = effectiveWateringCanCharges
                        val needed = (WATERING_CAN_MAX_CHARGES - currentCan).coerceAtLeast(0L)
                        val drawn = minOf(needed, activeChat.gardenBarrelWater)
                        if (viewModel.refillWateringCanFromBarrel(activeChat, effectiveSelfAvatar, currentUserName)) {
                            localWateringCanOverride = (currentCan + drawn).coerceIn(0L, WATERING_CAN_MAX_CHARGES)
                            sendAvatarAction(anchor.wx, anchor.wz, "draw_water", false, decor.zone, facingYawDeg = anchor.yawDeg)
                            audioManager.playRecorded("water_barrel", 0.52f)
                            audioManager.performHaptic(view, FarmHaptic.CONFIRM)
                        } else {
                            audioManager.play(FarmSfx.REJECT, view, FarmHaptic.REJECT)
                        }
                    }
                }
            }
            "bathroom_sink" -> {
                val anchor = resolveDecorAnchor(decor, listOf(Farm3DWorld.interactionAnchor(decor, 0f, 0.78f, yawOffsetDeg = 180f))) ?: return
                audioManager.play(propSfx, view, FarmHaptic.TICK)
                walkAndRunAtArrival(anchor.wx, anchor.wz, "idle", true, "house", anchor.yawDeg, targetDecorIdOverride = decor.id, targetFloor = targetFl, targetWorldX = dWx, targetWorldZ = dWz) {
                    sendAvatarAction(anchor.wx, anchor.wz, "wash", continuous = false, zone = "house", facingYawDeg = anchor.yawDeg, targetFloor = targetFl)
                    viewModel.performSocialActivity(activeChat, SocialActivity.WASH, currentUserName)
                }
            }
            "coffee_table" -> {
                val anchor = resolveDecorAnchor(decor, decorMultiSideStandAnchors(decor, 0.40f, 0.42f)) ?: return
                audioManager.play(propSfx, view, FarmHaptic.TICK)
                walkAndRunAtArrival(anchor.wx, anchor.wz, "idle", true, "house", anchor.yawDeg, targetDecorIdOverride = decor.id, targetFloor = targetFl, targetWorldX = dWx, targetWorldZ = dWz) {
                    sendAvatarAction(anchor.wx, anchor.wz, "tea", continuous = true, zone = "house", facingYawDeg = anchor.yawDeg, targetFloor = targetFl)
                    viewModel.performSocialActivity(activeChat, SocialActivity.TEA, currentUserName)
                }
            }
            "bathtub" -> {
                // Walk cleanly inside tub first so foam & particles only trigger once inside!
                val preEntryPt = Farm3DWorld.Point2D(selfTargetX, selfTargetZ)
                val anchor = resolveDecorAnchor(decor, listOf(Farm3DWorld.interactionAnchor(decor, -0.28f, 0.0f, yawOffsetDeg = 90f))) ?: return
                audioManager.play(propSfx, view, FarmHaptic.TICK)
                walkAndRunAtArrival(anchor.wx, anchor.wz, "idle", true, "house", anchor.yawDeg, targetDecorIdOverride = decor.id, targetFloor = targetFl, targetWorldX = dWx, targetWorldZ = dWz) {
                    activeFurnitureEntryPt = preEntryPt
                    audioManager.performHaptic(view, FarmHaptic.CONFIRM)
                    sendAvatarAction(anchor.wx, anchor.wz, "bath", continuous = true, zone = "house", facingYawDeg = anchor.yawDeg, pendingDecorId = decor.id, targetFloor = targetFl)
                    viewModel.performSocialActivity(activeChat, SocialActivity.BATH, currentUserName)
                }
            }
            "shower_head" -> {
                val sx = Farm3DWorld.normToWorldX(decor.posX)
                val sz = Farm3DWorld.normToWorldZ(decor.posY)
                val nearTub = mergedDecorItems
                    .filter { it.accessoryId == "bathtub" && it.floorLevel == decor.floorLevel }
                    .minByOrNull { d ->
                        kotlin.math.hypot(Farm3DWorld.normToWorldX(d.posX) - sx, Farm3DWorld.normToWorldZ(d.posY) - sz)
                    }?.takeIf { d ->
                        kotlin.math.hypot(Farm3DWorld.normToWorldX(d.posX) - sx, Farm3DWorld.normToWorldZ(d.posY) - sz) <= 2.4f
                    }
                val targetDecor = nearTub ?: decor
                val resolvedTarget = if (nearTub == null && isWallMountedDecor(targetDecor.accessoryId)) {
                    resolveWallDecor(targetDecor, allAnchorWalls) ?: targetDecor
                } else targetDecor
                val preEntryPt = Farm3DWorld.Point2D(selfTargetX, selfTargetZ)
                val candidate = if (nearTub != null) {
                    Farm3DWorld.interactionAnchor(nearTub, -0.28f, 0.0f, yawOffsetDeg = 90f)
                } else {
                    Farm3DWorld.interactionAnchor(resolvedTarget, 0f, 0.55f, yawOffsetDeg = 0f)
                }
                val anchor = resolveDecorAnchor(resolvedTarget, listOf(candidate)) ?: return
                val tdWx = Farm3DWorld.normToWorldX(resolvedTarget.posX)
                val tdWz = Farm3DWorld.normToWorldZ(resolvedTarget.posY)
                audioManager.play(propSfx, view, FarmHaptic.TICK)
                walkAndRunAtArrival(anchor.wx, anchor.wz, "idle", true, "house", anchor.yawDeg, targetDecorIdOverride = targetDecor.id, targetFloor = targetDecor.floorLevel.coerceIn(1, 2), targetWorldX = tdWx, targetWorldZ = tdWz) {
                    activeFurnitureEntryPt = preEntryPt
                    audioManager.performHaptic(view, FarmHaptic.CONFIRM)
                    sendAvatarAction(anchor.wx, anchor.wz, "bath", continuous = true, zone = "house", facingYawDeg = anchor.yawDeg, pendingDecorId = targetDecor.id, targetFloor = targetDecor.floorLevel.coerceIn(1, 2))
                    viewModel.performSocialActivity(activeChat, SocialActivity.BATH, currentUserName)
                }
            }
            "toilet" -> {
                // Sit directly on the porcelain bowl center facing outward away from cistern!
                val anchor = resolveDecorAnchor(decor, listOf(Farm3DWorld.interactionAnchor(decor, 0f, 0.14f, yawOffsetDeg = 0f))) ?: return
                audioManager.play(propSfx, view, FarmHaptic.TICK)
                walkAndRunAtArrival(anchor.wx, anchor.wz, "idle", true, "house", anchor.yawDeg, targetDecorIdOverride = decor.id, targetFloor = targetFl, targetWorldX = dWx, targetWorldZ = dWz) {
                    sendAvatarAction(anchor.wx, anchor.wz, "sit_toilet", continuous = true, zone = "house", facingYawDeg = anchor.yawDeg, pendingDecorId = decor.id, targetFloor = targetFl)
                    viewModel.performSocialActivity(activeChat, SocialActivity.SIT_TOILET, currentUserName)
                }
            }
            "bench" -> {
                val seatX = Farm3DWorld.benchSeatOffsetX(decor)
                val anchor = resolveDecorAnchor(decor, listOf(Farm3DWorld.interactionAnchor(decor, seatX, 0.14f, yawOffsetDeg = 0f))) ?: return
                walkAndRunAtArrival(anchor.wx, anchor.wz, "idle", true, decor.zone, anchor.yawDeg, targetDecorIdOverride = decor.id, targetFloor = targetFl, targetWorldX = dWx, targetWorldZ = dWz) {
                    // Intentionally silent until a dedicated wooden bench sound asset is provided.
                    sendAvatarAction(anchor.wx, anchor.wz, "sit_bench", continuous = true, zone = decor.zone, facingYawDeg = anchor.yawDeg, pendingDecorId = decor.id, targetFloor = targetFl)
                }
            }
            "kitchen_chair" -> {
                val anchor = resolveDecorAnchor(decor, listOf(Farm3DWorld.interactionAnchor(decor, 0f, 0.08f, yawOffsetDeg = 0f))) ?: return
                audioManager.performHaptic(view, FarmHaptic.TICK)
                walkAndRunAtArrival(anchor.wx, anchor.wz, "idle", true, "house", anchor.yawDeg, targetDecorIdOverride = decor.id, targetFloor = targetFl, targetWorldX = dWx, targetWorldZ = dWz) {
                    audioManager.playRecorded("idle_chair_pull", 0.52f)
                    sendAvatarAction(anchor.wx, anchor.wz, "sit_bench", continuous = true, zone = "house", facingYawDeg = anchor.yawDeg, pendingDecorId = decor.id, targetFloor = targetFl)
                }
            }
            "light_switch" -> {
                walkAndToggleLightSwitch(decor, activeChat)
            }
            "tv_stand" -> {
                val anchor = resolveDecorAnchor(decor, listOf(Farm3DWorld.interactionAnchor(decor, 0f, 1.05f, yawOffsetDeg = 180f))) ?: return
                audioManager.play(propSfx, view, FarmHaptic.TICK)
                viewModel.setTvOn(activeChat, true, currentUserName)
                viewModel.claimTvRemote(activeChat, currentUid)
                walkAndRunAtArrival(anchor.wx, anchor.wz, "idle", true, "house", anchor.yawDeg, targetDecorIdOverride = decor.id, targetFloor = targetFl, targetWorldX = dWx, targetWorldZ = dWz) {
                    sendAvatarAction(anchor.wx, anchor.wz, "watch_tv", continuous = true, zone = "house", facingYawDeg = anchor.yawDeg, targetFloor = targetFl)
                }
            }
            "wishing_well" -> startWellDraw(decor)
            "wheelbarrow" -> {
                if (isPushingWheelbarrow) {
                    audioManager.play(propSfx, view, FarmHaptic.TICK)
                    dropWheelbarrowInFront()
                } else {
                    val anchor = resolveDecorAnchor(decor, listOf(Farm3DWorld.interactionAnchor(decor, -0.82f, 0.0f, yawOffsetDeg = 90f)), radialFallbackRadius = 0.82f) ?: return
                    audioManager.play(propSfx, view, FarmHaptic.TICK)
                    walkAndRunAtArrival(anchor.wx, anchor.wz, "idle", true, decor.zone, anchor.yawDeg, targetWorldX = dWx, targetWorldZ = dWz) {
                        val liveChat = (viewModel.chatState.value as? UiState.Success)?.data ?: activeChat
                        carriedLogsCount = (liveChat.forestCutData[com.example.data.model.WHEELBARROW_LOGS_KEY] ?: 0L).toInt().coerceIn(0, 8)
                        liveWheelbarrowPose.set(null)
                        isPushingWheelbarrow = true
                        audioManager.playRecorded("cart_lower", 0.52f)
                        audioManager.performHaptic(view, FarmHaptic.CONFIRM)
                        viewModel.showHint("El arabası alındı! Ormandaki odunları yükleyip odunluğa götür.")
                    }
                }
            }
            "sprinkler" -> {
                val sx = Farm3DWorld.normToWorldX(decor.posX)
                val sz = Farm3DWorld.normToWorldZ(decor.posY)
                val dryNearby = plots.firstOrNull { plot ->
                    if (plot.species.isBlank()) return@firstOrNull false
                    val report = GardenClockEngine.evaluatePlotHealth(plot, nowMs)
                    if (!report.state.canWater || plot.hydration >= 95L) return@firstOrNull false
                    val pc = Farm3DWorld.plotWorldCenter(plot.slotIndex.toInt())
                    kotlin.math.hypot(pc.x - sx, pc.z - sz) <= (3.8f + decor.level * 0.9f)
                }
                if (dryNearby != null) {
                    val anchor = resolveDecorAnchor(decor, listOf(Farm3DWorld.interactionAnchor(decor, 0f, 0.88f, yawOffsetDeg = 180f)), radialFallbackRadius = 0.88f) ?: return
                    audioManager.play(propSfx, view, FarmHaptic.TICK)
                    walkAndRunAtArrival(anchor.wx, anchor.wz, "tend_prop", false, decor.zone, anchor.yawDeg, targetWorldX = dWx, targetWorldZ = dWz) {
                        viewModel.water(activeChat, dryNearby, "Fıskiye")
                    }
                }
            }
            "water_trough" -> {
                val anchor = resolveDecorAnchor(decor, listOf(Farm3DWorld.interactionAnchor(decor, 0f, 0.90f, yawOffsetDeg = 180f)), radialFallbackRadius = 0.90f) ?: return
                audioManager.play(propSfx, view, FarmHaptic.TICK)
                walkAndRunAtArrival(anchor.wx, anchor.wz, "idle", true, decor.zone, anchor.yawDeg, targetWorldX = dWx, targetWorldZ = dWz) {
                    if (viewModel.pourWaterBucketInto(activeChat, effectiveSelfAvatar, "water_trough", currentUserName)) {
                        localWaterBucketOverride = (effectiveBucketCharges - 1L).coerceAtLeast(0L)
                        sendAvatarAction(anchor.wx, anchor.wz, "pour_water", false, decor.zone, facingYawDeg = anchor.yawDeg)
                        audioManager.playRecorded("water_barrel", 0.52f)
                    }
                }
            }
            "gazebo" -> {
                val anchor = resolveDecorAnchor(
                    decor,
                    listOf(
                        Farm3DWorld.interactionAnchor(decor, -0.55f, 0.0f, yawOffsetDeg = 0f),
                        Farm3DWorld.interactionAnchor(decor, 0.55f, 0.0f, yawOffsetDeg = 0f),
                        Farm3DWorld.interactionAnchor(decor, 0f, 0.55f, yawOffsetDeg = 0f)
                    ),
                    radialFallbackRadius = 0.65f
                ) ?: return
                audioManager.play(propSfx, view, FarmHaptic.TICK)
                walkAndRunAtArrival(anchor.wx, anchor.wz, "idle", true, decor.zone, anchor.yawDeg, targetDecorIdOverride = decor.id, targetWorldX = dWx, targetWorldZ = dWz) {
                    sendAvatarAction(anchor.wx, anchor.wz, "sit_gazebo", continuous = true, zone = decor.zone, facingYawDeg = anchor.yawDeg, pendingDecorId = decor.id)
                }
            }
            "patio_sofa_set" -> {
                val seatX = Farm3DWorld.patioSofaSeatOffsetX(decor)
                val anchor = resolveDecorAnchor(decor, listOf(Farm3DWorld.interactionAnchor(decor, seatX, -0.10f, yawOffsetDeg = 0f))) ?: return
                walkAndRunAtArrival(anchor.wx, anchor.wz, "idle", true, decor.zone, anchor.yawDeg, targetDecorIdOverride = decor.id, targetWorldX = dWx, targetWorldZ = dWz) {
                    sendAvatarAction(anchor.wx, anchor.wz, "sit_patio", continuous = true, zone = decor.zone, facingYawDeg = anchor.yawDeg, pendingDecorId = decor.id)
                }
            }
            "lounge_set" -> {
                val anchor = resolveDecorAnchor(decor, listOf(Farm3DWorld.interactionAnchor(decor, -0.92f, 0.06f, yawOffsetDeg = 72f))) ?: return
                walkAndRunAtArrival(anchor.wx, anchor.wz, "idle", true, decor.zone, anchor.yawDeg, targetDecorIdOverride = decor.id, targetWorldX = dWx, targetWorldZ = dWz) {
                    audioManager.playRecorded("sofa_sit", 0.48f)
                    sendAvatarAction(anchor.wx, anchor.wz, "sit_bench", continuous = true, zone = decor.zone, facingYawDeg = anchor.yawDeg, pendingDecorId = decor.id)
                }
            }
            "upper_cabinet" -> {
                val resolved = resolveWallDecor(decor, allAnchorWalls) ?: decor
                val anchor = resolveDecorAnchor(resolved, listOf(Farm3DWorld.interactionAnchor(resolved, 0f, 0.72f, yawOffsetDeg = 180f))) ?: return
                val cwWx = Farm3DWorld.normToWorldX(resolved.posX)
                val cwWz = Farm3DWorld.normToWorldZ(resolved.posY)
                val rFl = resolved.floorLevel.coerceIn(1, 2)
                walkAndRunAtArrival(anchor.wx, anchor.wz, "idle", true, resolved.zone, anchor.yawDeg, targetFloor = rFl, targetWorldX = cwWx, targetWorldZ = cwWz) {
                    audioManager.playRecorded("cabinet", 0.56f)
                }
            }
            "retro_fridge" -> {
                val anchor = resolveDecorAnchor(decor, listOf(Farm3DWorld.standingInteractionAnchor(decor, 0f, 0.46f, 0.44f, yawOffsetDeg = 180f))) ?: return
                walkAndRunAtArrival(anchor.wx, anchor.wz, "idle", true, decor.zone, anchor.yawDeg, targetDecorIdOverride = decor.id, targetFloor = targetFl, targetWorldX = dWx, targetWorldZ = dWz) {
                    val liveChat = (viewModel.chatState.value as? UiState.Success)?.data ?: activeChat
                    val nextOpen = !(localFridgeOpenOverride ?: liveChat.fridgeOpen)
                    localFridgeOpenOverride = nextOpen
                    audioManager.playRecorded("cabinet", 0.56f)
                    audioManager.performHaptic(view, FarmHaptic.TICK)
                    viewModel.setFridgeOpen(liveChat, nextOpen, currentUserName)
                }
            }
            "curtain" -> {
                val resolved = resolveWallDecor(decor, allAnchorWalls) ?: decor
                val anchor = resolveDecorAnchor(resolved, listOf(Farm3DWorld.interactionAnchor(resolved, 0f, 0.65f, yawOffsetDeg = 180f))) ?: return
                val cwWx = Farm3DWorld.normToWorldX(resolved.posX)
                val cwWz = Farm3DWorld.normToWorldZ(resolved.posY)
                val rFl = resolved.floorLevel.coerceIn(1, 2)
                walkAndRunAtArrival(anchor.wx, anchor.wz, "idle", true, resolved.zone, anchor.yawDeg, targetFloor = rFl, targetWorldX = cwWx, targetWorldZ = cwWz) {
                    audioManager.playRecorded("curtain", 0.50f)
                    audioManager.performHaptic(view, FarmHaptic.TICK)
                    viewModel.toggleCurtainOpen(activeChat, decor.id, currentUserName)
                }
            }
            "nightstand" -> {
                val anchor = resolveDecorAnchor(decor, decorMultiSideStandAnchors(decor, 0.35f, 0.42f)) ?: return
                walkAndRunAtArrival(anchor.wx, anchor.wz, "idle", true, decor.zone, anchor.yawDeg, targetDecorIdOverride = decor.id, targetFloor = targetFl, targetWorldX = dWx, targetWorldZ = dWz) {
                    audioManager.playRecorded("drawer", 0.56f)
                }
            }
            "straight_stairs", "u_turn_stairs", "climb_ladder" -> {
                if (isPushingWheelbarrow) {
                    viewModel.showHint("El arabası merdivenden çıkarılamaz.")
                    return
                }
                val built = Farm3DWorld.builtFloorCount(
                    activeChat.houseFloorsData,
                    activeChat.houseWallsData,
                    mergedDecorItems
                )
                if (built < 2) {
                    viewModel.showHint("Önce 2. kat zemini ekle.")
                    return
                }
                val ep = Farm3DWorld.stairEndpoints(
                    decor,
                    activeChat.houseOffsetX.toFloat(),
                    activeChat.houseOffsetZ.toFloat()
                ) ?: return
                val destFloor = if (selfFloor >= ep.targetFloor || kotlin.math.abs(selfFloor - ep.targetFloor) < kotlin.math.abs(selfFloor - ep.baseFloor)) {
                    ep.baseFloor
                } else {
                    ep.targetFloor
                }
                val destX = if (destFloor == ep.targetFloor) ep.topX else ep.bottomX
                val destZ = if (destFloor == ep.targetFloor) ep.topZ else ep.bottomZ
                audioManager.play(FarmSfx.UI_TICK, view, FarmHaptic.TICK)
                if (destFloor != selectedFloor) {
                    if (selectedFloor == 1 && destFloor >= 2) floor1RoofMode = roofMode
                    selectedFloor = destFloor
                    showRoofPreview = false
                    if (destFloor >= 2 && roofMode == "closed") {
                        lastLocalRoofChangeMs = System.currentTimeMillis()
                        roofMode = "cutaway"
                        viewModel.setRoofMode("cutaway")
                    }
                }
                selfTargetFloor = destFloor
                sendAvatarAction(destX, destZ, "idle", continuous = true, zone = decor.zone, targetFloor = destFloor)
            }
            else -> Unit
        }
    }

    fun handlePlotTap(slotIndex: Int) {
        val activeChat = chat ?: return
        if (ridingHorsePetId != null) {
            val point = Farm3DWorld.plotWorldCenter(slotIndex)
            sendAvatarAction(point.x, point.z, "ride_horse", continuous = true, zone = "garden", targetFloor = 1)
            return
        }
        if (!handsFree()) {
            if (selectedTool == FarmTool.HAND) {
                val point = Farm3DWorld.plotWorldCenter(slotIndex)
                sendAvatarAction(point.x,point.z,"idle",true,"garden")
            }
            return
        }
        val existing = plots.firstOrNull { it.slotIndex.toInt() == slotIndex }
        val center = Farm3DWorld.plotWorldCenter(slotIndex)
        val health = existing?.let {
            if (it.species.isNotBlank()) GardenClockEngine.evaluatePlotHealth(it, nowMs) else null
        }

        when (selectedTool) {
            FarmTool.PICKAXE -> {
                val stand = Farm3DWorld.toolActionStandAnchor(center.x, center.z, "dig", selfTargetX, selfTargetZ)
                walkAndRunAtArrival(stand.wx, stand.wz, "dig", false, "garden", stand.yawDeg) {
                    audioManager.performHaptic(view, FarmHaptic.CONFIRM)
                    viewModel.till(activeChat, slotIndex, existing, currentUserName, clearedWithered = health?.state == CropHealthState.WITHERED || existing?.bitten == true)
                }
            }
            FarmTool.RAKE -> {
                if (existing != null && existing.soilState != "grass") {
                    val stand = Farm3DWorld.toolActionStandAnchor(center.x, center.z, "rake", selfTargetX, selfTargetZ)
                    walkAndRunAtArrival(stand.wx, stand.wz, "rake", false, "garden", stand.yawDeg) {
                        audioManager.performHaptic(view, FarmHaptic.TICK)
                        viewModel.rake(activeChat, existing, currentUserName)
                    }
                } else {
                    audioManager.play(FarmSfx.REJECT, view, FarmHaptic.REJECT)
                    viewModel.showHint("Önce Kazma ile toprağı aç!")
                }
            }
            FarmTool.FERTILIZER -> {
                when {
                    existing == null || existing.soilState == "grass" -> {
                        audioManager.play(FarmSfx.REJECT, view, FarmHaptic.REJECT)
                        viewModel.showHint("Önce Kazma ile toprağı aç!")
                    }
                    existing.bitten -> {
                        audioManager.play(FarmSfx.REJECT, view, FarmHaptic.REJECT)
                        viewModel.showHint("${GardenCatalog.plotDisplayName(existing.species, bitten = true)} — önce Kazma ile temizle!")
                    }
                    health?.state == CropHealthState.WITHERED -> {
                        audioManager.play(FarmSfx.REJECT, view, FarmHaptic.REJECT)
                        viewModel.showHint("Kurumuş ekini önce Kazma ile temizle!")
                    }
                    existing.isFertilized(nowMs) -> {
                        audioManager.play(FarmSfx.REJECT, view, FarmHaptic.REJECT)
                        viewModel.showHint("Bu kare zaten gübrelenmiş.")
                    }
                    else -> {
                        val stand = Farm3DWorld.toolActionStandAnchor(center.x, center.z, "fertilize", selfTargetX, selfTargetZ)
                        walkAndRunAtArrival(stand.wx, stand.wz, "fertilize", false, "garden", stand.yawDeg) {
                            audioManager.performHaptic(view, FarmHaptic.CONFIRM)
                            viewModel.fertilize(activeChat, existing, currentUserName)
                        }
                    }
                }
            }
            FarmTool.WATERING_CAN -> {
                if (existing != null && existing.bitten) {
                    audioManager.play(FarmSfx.REJECT, view, FarmHaptic.REJECT)
                    viewModel.showHint("${GardenCatalog.plotDisplayName(existing.species, bitten = true)} — yenmiş ekini Kazma ile temizle!")
                } else if (existing != null && existing.species.isNotBlank()) {
                    if (effectiveWateringCanCharges <= 0L) {
                        audioManager.play(FarmSfx.REJECT, view, FarmHaptic.REJECT)
                        viewModel.showHint(
                            if (activeChat.gardenBarrelWater > 0L) {
                                "İbrik boş (0/$WATERING_CAN_MAX_CHARGES)! Bahçe fıçısından doldur."
                            } else {
                                "İbrik ve bahçe fıçısı boş! Kuyudan su kovası alıp fıçıyı doldur."
                            }
                        )
                    } else {
                        val stand = Farm3DWorld.toolActionStandAnchor(center.x, center.z, "water", selfTargetX, selfTargetZ)
                        walkAndRunAtArrival(stand.wx, stand.wz, "water", false, "garden", stand.yawDeg) {
                            val beforeCan = effectiveWateringCanCharges
                            if (viewModel.consumeGardenWaterCharge(activeChat, effectiveSelfAvatar, currentUserName)) {
                                localWateringCanOverride = (beforeCan - 1L).coerceAtLeast(0L)
                                audioManager.performHaptic(view, FarmHaptic.TICK)
                                viewModel.water(activeChat, existing, currentUserName)
                            } else {
                                audioManager.play(FarmSfx.REJECT, view, FarmHaptic.REJECT)
                            }
                        }
                    }
                } else {
                    audioManager.play(FarmSfx.REJECT, view, FarmHaptic.REJECT)
                    viewModel.showHint("Bu karede sulanacak ekin yok.")
                }
            }
            FarmTool.SEED -> {
                if (existing == null || existing.soilState == "grass") {
                    audioManager.play(FarmSfx.REJECT, view, FarmHaptic.REJECT)
                    viewModel.showHint("Önce Kazma ile toprağı kaz.")
                } else if (existing.species.isBlank()) {
                    audioManager.play(FarmSfx.UI_TICK, view, FarmHaptic.TICK)
                    seedPickerSlot = Pair(slotIndex, existing)
                } else {
                    inspectorSlot = Pair(slotIndex, existing)
                }
            }
            FarmTool.DECOR -> {
                val prop = FarmLifeCatalog.propById(selectedPropId)
                val isUndugGrass = existing == null || existing.soilState == "grass"
                if (!Farm3DWorld.isZoneAllowedForProp(prop.id, "garden")) {
                    audioManager.play(FarmSfx.REJECT, view, FarmHaptic.REJECT)
                    viewModel.showHint(Farm3DWorld.zoneRejectionMessage(prop.name, prop.id, "garden"))
                } else if (prop.id == "sprinkler" || isUndugGrass) {
                    audioManager.play(FarmSfx.PLANT, view, FarmHaptic.CONFIRM)
                    if (prop.isTree) {
                        sendAvatarAction(center.x, center.z + 0.7f, "plant_tree", continuous = false, zone = "garden")
                    }
                    viewModel.placeDecor(activeChat, selectedPropId, Farm3DWorld.worldToNormX(center.x), Farm3DWorld.worldToNormY(center.z), currentUserName, "garden")
                } else {
                    audioManager.play(FarmSfx.REJECT, view, FarmHaptic.REJECT)
                    viewModel.showHint("Bu kare ekili tarla! Boş çimene yerleştir veya önce temizle.")
                }
            }
            FarmTool.HAND -> {
                when {
                    // 1) Mature crop → auto harvest on tap (unless bitten)
                    existing != null && existing.species.isNotBlank() && !existing.bitten && existing.stage >= 3L && health?.state != CropHealthState.WITHERED -> {
                        val stand = Farm3DWorld.toolActionStandAnchor(center.x, center.z, "harvest", selfTargetX, selfTargetZ)
                        walkAndRunAtArrival(stand.wx, stand.wz, "harvest", false, "garden", stand.yawDeg) {
                            audioManager.performHaptic(view, FarmHaptic.CONFIRM)
                            viewModel.harvest(activeChat, existing, currentUserName)
                        }
                    }
                    // 2) Growing crop → auto water on tap (unless bitten; strictly using watering can charges up to 10!)
                    existing != null && existing.species.isNotBlank() && !existing.bitten && health?.state != CropHealthState.WITHERED -> {
                        if (effectiveWateringCanCharges <= 0L) {
                            audioManager.play(FarmSfx.REJECT, view, FarmHaptic.REJECT)
                            viewModel.showHint(
                                if (activeChat.gardenBarrelWater > 0L) {
                                    "İbrik boş (0/$WATERING_CAN_MAX_CHARGES)! Sulamak için bahçe fıçısından doldur."
                                } else {
                                    "İbrik ve bahçe fıçısı boş! Kuyudan su kovası alıp fıçıyı doldur."
                                }
                            )
                        } else {
                            val stand = Farm3DWorld.toolActionStandAnchor(center.x, center.z, "water", selfTargetX, selfTargetZ)
                            walkAndRunAtArrival(stand.wx, stand.wz, "water", false, "garden", stand.yawDeg) {
                                val beforeCan = effectiveWateringCanCharges
                                if (viewModel.consumeGardenWaterCharge(activeChat, effectiveSelfAvatar, currentUserName)) {
                                    localWateringCanOverride = (beforeCan - 1L).coerceAtLeast(0L)
                                    audioManager.performHaptic(view, FarmHaptic.TICK)
                                    viewModel.water(activeChat, existing, currentUserName)
                                } else {
                                    audioManager.play(FarmSfx.REJECT, view, FarmHaptic.REJECT)
                                }
                            }
                        }
                    }
                    // 3) Empty tilled/fertile soil → auto open seed picker menu!
                    existing != null && existing.soilState != "grass" && existing.species.isBlank() -> {
                        audioManager.play(FarmSfx.UI_TICK, view, FarmHaptic.TICK)
                        seedPickerSlot = Pair(slotIndex, existing)
                    }
                    // 4) Withered crop → open inspector/clear prompt
                    existing != null && existing.species.isNotBlank() -> {
                        audioManager.play(FarmSfx.UI_TICK, view, FarmHaptic.TICK)
                        inspectorSlot = Pair(slotIndex, existing)
                    }
                    else -> {
                        sendAvatarAction(center.x, center.z + 0.65f, "idle", continuous = true, zone = "garden")
                    }
                }
            }
        }
    }

    fun clearStructureSelections() {
        selectedBuildingKind = null
        selectedWallId = null
        selectedRoofSpec = null
        selectedFloorCell = null
        selectedOpeningWallId = null
        selectedOpeningOffset = null
    }

    // One editing workspace; switching mode always clears the previous tool and selection.
    fun setEditingWorkspace(build: Boolean? = null, close: Boolean = false) {
        if (isApplyingPaintCinematic || customizeSession != null) return
        clearStructureSelections()
        selectedDecorId = null
        activeBubble = null
        showPaintBar = false
        wallDragPreview = null
        buildWarningText = null
        draftWallColors.clear()
        draftWallStyles.clear()
        selectedTool = FarmTool.HAND
        showEditAddCatalog = false
        activeNatureTextureId = null
        isEditMenuOpen = !close
        isBuildMode = !close && build == true
        isEditMode = !close && build == false
        showBuildAddBar = isBuildMode
        buildToolMode = if (isBuildMode) BuildToolMode.WALL else BuildToolMode.NONE
        isToolbarOpen = false
        isFarmToolsOpen = false
        isViewMenuOpen = false
        savedToolbarOpenBeforeSubmenu = null
    }

    BackHandler(enabled = customizeSession == null && (isEditMenuOpen || isBuildMode || isEditMode)) {
        when {
            isApplyingPaintCinematic -> Unit
            buildToolMode == BuildToolMode.PAINT_WALL -> viewModel.showHint("Kaplamayı kaydet veya iptal et.")
            hasStructureSelection -> clearStructureSelections()
            selectedDecorId != null -> selectedDecorId = null
            showEditAddCatalog -> { showEditAddCatalog = false; activeNatureTextureId = null; selectedTool = FarmTool.HAND }
            else -> setEditingWorkspace(close = true)
        }
    }

    fun selectBuildingByKey(buildingKey: String) {
        clearStructureSelections()
        selectedDecorId = null
        activeBubble = null
        when {
            buildingKey == "house" -> {
                selectedBuildingKind = "house"
                viewModel.showHint("Ana ev seçildi · Taşımak için yeni yere dokun veya yön oklarını kullan.")
            }
            buildingKey == "barn" -> {
                selectedBuildingKind = "barn"
                viewModel.showHint("Ahır seçildi · Taşımak için yeni yere dokun veya yön oklarını kullan.")
            }
            buildingKey.startsWith("room:") -> {
                val wid = buildingKey.removePrefix("room:")
                selectedBuildingKind = "room:$wid"
                viewModel.showHint("Oda seçildi · Dekorlarıyla birlikte taşıyabilir veya silebilirsin.")
            }
            buildingKey.startsWith("wall:") -> {
                val wid = buildingKey.removePrefix("wall:")
                selectedBuildingKind = "cluster:$wid"
                selectedHeightFloors = setOf(allEditableWalls.firstOrNull { it.id == wid }?.floor?.coerceIn(1, 2) ?: 1)
                viewModel.showHint("Bina seçildi · Taşıyabilir, silebilir veya kat seçip duvar boyunu değiştirebilirsin.")
            }
        }
    }

    fun moveSelectedBuilding(dx: Float, dz: Float) {
        val activeChat = chat ?: return
        val kind = selectedBuildingKind ?: return
        when {
            kind == "house" -> viewModel.moveHouseBy(activeChat, dx, dz, mergedDecorItems, plots, currentUserName)
            kind == "barn" -> viewModel.moveBarnBy(activeChat, dx, dz, mergedDecorItems, plots, currentUserName)
            kind.startsWith("room:") -> {
                val seedId = kind.removePrefix("room:")
                val roomIds = com.example.ui.farm3d.FarmWallGeometry.findRoomWallIds(allEditableWalls, seedId)
                viewModel.moveRoomClusterBy(activeChat, roomIds, dx, dz, mergedDecorItems, plots, currentUserName)
            }
            kind.startsWith("cluster:") -> {
                val seedId = kind.removePrefix("cluster:")
                val clusterIds = Farm3DWorld.findConnectedWallClusterIds(allEditableWalls, seedId)
                viewModel.moveCustomBuildingBy(activeChat, clusterIds, dx, dz, mergedDecorItems, plots, currentUserName)
            }
        }
    }

    fun handleSingleTap(hit: Farm3DHitResult) {
        if (isParkingWheelbarrow || isTransferringBucket || wellDrawRun != null) return
        val activeChat = chat ?: return
        if (isBuildMode && (hit is Farm3DHitResult.GroundHit || hit is Farm3DHitResult.PlotHit)) {
            val tx = when (hit) {
                is Farm3DHitResult.GroundHit -> hit.worldX
                is Farm3DHitResult.PlotHit -> Farm3DWorld.plotWorldCenter(hit.slotIndex).x
                else -> 0f
            }
            val tz = when (hit) {
                is Farm3DHitResult.GroundHit -> hit.worldZ
                is Farm3DHitResult.PlotHit -> Farm3DWorld.plotWorldCenter(hit.slotIndex).z
                else -> 0f
            }
            val kind = selectedBuildingKind
            if (kind != null) {
                val curCenter = when {
                    kind == "house" -> {
                        val hox = activeChat.houseOffsetX.toFloat(); val hoz = activeChat.houseOffsetZ.toFloat()
                        ((Farm3DWorld.HOUSE_MIN_X + Farm3DWorld.HOUSE_MAX_X) * 0.5f + hox) to
                            ((Farm3DWorld.HOUSE_MIN_Z + Farm3DWorld.HOUSE_MAX_Z) * 0.5f + hoz)
                    }
                    kind == "barn" -> {
                        val box = activeChat.barnOffsetX.toFloat(); val boz = activeChat.barnOffsetZ.toFloat()
                        ((Farm3DWorld.BARN_MIN_X + Farm3DWorld.BARN_MAX_X) * 0.5f + box) to
                            ((Farm3DWorld.BARN_MIN_Z + Farm3DWorld.BARN_MAX_Z) * 0.5f + boz)
                    }
                    kind.startsWith("cluster:") -> {
                        val seedId = kind.removePrefix("cluster:")
                        val clusterIds = Farm3DWorld.findConnectedWallClusterIds(allEditableWalls, seedId)
                        val b = Farm3DWorld.connectedComponentBounds(allEditableWalls, clusterIds)
                        if (b != null) ((b.minX + b.maxX) * 0.5f) to ((b.minZ + b.maxZ) * 0.5f) else tx to tz
                    }
                    else -> tx to tz
                }
                val dx = kotlin.math.round((tx - curCenter.first) * 2f) * 0.5f
                val dz = kotlin.math.round((tz - curCenter.second) * 2f) * 0.5f
                if (kotlin.math.abs(dx) >= 0.4f || kotlin.math.abs(dz) >= 0.4f) {
                    moveSelectedBuilding(dx, dz)
                }
                return
            }
            val selWall = selectedWallId?.let { wid -> allEditableWalls.firstOrNull { it.id == wid } }
            if (selWall != null) {
                val mx = (selWall.x0 + selWall.x1) * 0.5f
                val mz = (selWall.z0 + selWall.z1) * 0.5f
                val dx = kotlin.math.round((tx - mx) * 2f) * 0.5f
                val dz = kotlin.math.round((tz - mz) * 2f) * 0.5f
                viewModel.moveCustomWallBy(activeChat, selWall.id, dx, dz, mergedDecorItems, plots)
                return
            }
            val selRoof = selectedRoofSpec
            if (selRoof != null) {
                val rcx = (selRoof.minX + selRoof.maxX) * 0.5f
                val rcz = (selRoof.minZ + selRoof.maxZ) * 0.5f
                val dx = kotlin.math.round((tx - rcx) * 2f) * 0.5f
                val dz = kotlin.math.round((tz - rcz) * 2f) * 0.5f
                viewModel.moveCustomRoofBy(activeChat, selRoof.id, dx, dz)?.let { updatedRoof ->
                    selectedRoofSpec = updatedRoof
                }
                return
            }
            val selFloor = selectedFloorCell
            if (selFloor != null) {
                val toGx = kotlin.math.floor(tx).toInt()
                val toGz = kotlin.math.floor(tz).toInt()
                viewModel.moveFloorTileTo(activeChat, selFloor.first, selFloor.second, toGx, toGz, floor = selectedFloor)
                selectedFloorCell = toGx to toGz
                return
            }
            if (buildToolMode == BuildToolMode.STAIRS) {
                val prop = FarmLifeCatalog.propById(selectedStairPropId)
                val zone = when (hit) {
                    is Farm3DHitResult.GroundHit -> hit.zone
                    else -> "garden"
                }
                val placeFloor = if (hit is Farm3DHitResult.GroundHit && selectedFloor >= 2 && hit.floor >= 2) 2 else 1
                if (!Farm3DWorld.isZoneAllowedForProp(prop.id, zone)) {
                    audioManager.play(FarmSfx.REJECT, view, FarmHaptic.REJECT)
                    viewModel.showHint(Farm3DWorld.zoneRejectionMessage(prop.name, prop.id, zone))
                    return
                }
                val specForFloor = if (placeFloor >= 2) com.example.data.model.ModelCustomSpec(floor = 2).encode() else ""
                audioManager.playRecorded("hammer", 0.60f)
                audioManager.performHaptic(view, FarmHaptic.CONFIRM)
                viewModel.placeDecor(
                    chat = activeChat,
                    accessoryId = prop.id,
                    posX = Farm3DWorld.worldToNormX(tx),
                    posY = Farm3DWorld.worldToNormY(tz),
                    actorName = currentUserName,
                    zone = zone,
                    customSpec = specForFloor
                )
                return
            }
        }

        when (hit) {
            is Farm3DHitResult.PlotHit -> {
                activeBubble = null
                leaveActiveFurnitureIfNeeded { handlePlotTap(hit.slotIndex) }
            }
            is Farm3DHitResult.DecorHit -> {
                if (isEditMode || selectedTool == FarmTool.DECOR) {
                    activeBubble = null
                    clearStructureSelections()
                    selectedDecorId = hit.decor.id
                } else {
                    val openOrRunTarget: (AnchoredBubbleTarget) -> Unit = { candidate ->
                        val singleAction = resolveSingleBubbleActionKey(
                            target = candidate,
                            waterBucketCharges = effectiveBucketCharges,
                            gardenWaterCharges = effectiveSelfAvatar.gardenWaterCharges,
                            gardenBarrelWater = activeChat.gardenBarrelWater,
                            carriedLogsCount = carriedLogsCount,
                            isPushingWheelbarrow = isPushingWheelbarrow,
                            selfAction = selfAction,
                            sofaBlanketCovered = sofaBlanketCovered,
                            bedQuiltCovered = bedQuiltCovered,
                            coffeeTablePopcorn = coffeeTablePopcornCount,
                            coffeeTableTea = coffeeTableTeaCount,
                            tvOn = activeChat.tvOn,
                            activeCookingCount = activeChat.activeCookingData.size,
                            readyMealsCount = activeChat.readyMealsData.count { ReadyMeal.decode(it) != null },
                            serveTargetsCount = availableServeTargets(mergedDecorItems).size,
                            servedMealsByTarget = activeChat.servedMealsData.mapNotNull { ServedMeal.decode(it) }.groupBy { it.target }
                        )
                        if (singleAction != null) {
                            activeBubble = null
                            if (singleAction == "bar_sit" && candidate is AnchoredBubbleTarget.Decor) {
                                sitAtKitchenBar(candidate.decor, hit.hitWorldX, hit.hitWorldZ)
                            } else {
                                handleBubbleAction(singleAction, explicitTarget = candidate)
                            }
                        } else {
                            activeBubble = candidate
                        }
                    }
                    val directToggleProps = setOf("light_switch", "curtain")
                    val primaryDirectProps = setOf("double_bed", "cozy_sofa", "fireplace", "bathtub", "shower_head", "tv_stand", "kitchen_chair")
                    val isPrimaryActive = when (hit.decor.accessoryId) {
                        "double_bed" -> selfAction == "sleep"
                        "cozy_sofa" -> selfAction in listOf("cozy_tv", "sit_sofa", "sip_tea", "eat_popcorn", "sip_eat_combo")
                        "fireplace" -> selfAction == "warm_fire"
                        "bathtub", "shower_head" -> selfAction == "bath"
                        "tv_stand" -> selfAction == "watch_tv"
                        "kitchen_chair" -> selfAction == "sit_bench" && activeFurnitureDecor?.id == hit.decor.id
                        else -> false
                    }
                    val bubbleProps = setOf(
                        "wishing_well", "cozy_sofa", "wardrobe", "fireplace",
                        "kitchen_water_barrel", "garden_water_barrel", "woodshed", "kitchen_counter",
                        "coffee_table", "corner_feed_bowl", "corner_water_bowl",
                        "water_trough", "double_bed", "bathtub", "tv_stand", "hay_bale",
                        "wheelbarrow", "sprinkler", "retro_fridge",
                        "dining_table", "kitchen_bar"
                    )
                    if (hit.decor.accessoryId in directToggleProps) {
                        activeBubble = null
                        handleFurnitureInteraction(hit.decor, hit.hitWorldX, hit.hitWorldZ)
                    } else if (hit.decor.accessoryId in primaryDirectProps && !isPrimaryActive) {
                        activeBubble = null
                        if (activeFurnitureDecor != null && activeFurnitureDecor?.id != hit.decor.id) {
                            leaveActiveFurnitureIfNeeded { handleFurnitureInteraction(hit.decor, hit.hitWorldX, hit.hitWorldZ) }
                        } else {
                            handleFurnitureInteraction(hit.decor, hit.hitWorldX, hit.hitWorldZ)
                        }
                    } else if (hit.decor.accessoryId in bubbleProps) {
                        val wx = Farm3DWorld.normToWorldX(hit.decor.posX)
                        val wz = Farm3DWorld.normToWorldZ(hit.decor.posY)
                        val bubbleY = Farm3DWorld.decorFloorY(
                            hit.decor,
                            activeChat.houseOffsetX.toFloat(),
                            activeChat.houseOffsetZ.toFloat()
                        ) + 1.55f
                        val candidate = AnchoredBubbleTarget.Decor(hit.decor, wx, bubbleY, wz)
                        val liveChat = (viewModel.chatState.value as? UiState.Success)?.data ?: activeChat
                        val fridgeCurrentlyOpen = localFridgeOpenOverride ?: liveChat.fridgeOpen
                        val sameBubbleOpen = (activeBubble as? AnchoredBubbleTarget.Decor)?.decor?.id == hit.decor.id
                        if (hit.decor.accessoryId == "retro_fridge" && fridgeCurrentlyOpen && sameBubbleOpen) {
                            activeBubble = null
                            handleBubbleAction("fridge_toggle", explicitTarget = candidate)
                        } else if (hit.decor.accessoryId == "kitchen_counter") {
                            if (liveChat.activeCookingData.isNotEmpty()) {
                                viewModel.tickCookingJobs(liveChat, System.currentTimeMillis())
                            }
                            activeBubble = null
                            stoveSheetStep = "menu"
                            showStoveSheet = true
                        } else {
                            openOrRunTarget(candidate)
                        }
                    } else {
                        activeBubble = null
                        if (activeFurnitureDecor != null && activeFurnitureDecor?.id != hit.decor.id) {
                            leaveActiveFurnitureIfNeeded { handleFurnitureInteraction(hit.decor, hit.hitWorldX, hit.hitWorldZ) }
                        } else {
                            handleFurnitureInteraction(hit.decor, hit.hitWorldX, hit.hitWorldZ)
                        }
                    }
                }
            }
            is Farm3DHitResult.PetHit -> {
                activeBubble = AnchoredBubbleTarget.Pet(
                    pet = hit.pet,
                    worldX = hit.worldX,
                    worldY = Farm3DWorld.floorYAt(hit.worldX, hit.worldZ) + if (hit.pet.species == "horse") 1.85f else 1.05f,
                    worldZ = hit.worldZ
                )
            }
            is Farm3DHitResult.PetMessHit -> {
                activeBubble = null
                leaveActiveFurnitureIfNeeded {
                    val primaryStand = Farm3DWorld.toolActionStandAnchor(hit.worldX, hit.worldZ, "clean_mess", selfTargetX, selfTargetZ)
                    val stand = resolveTargetAnchor(hit.worldX, hit.worldZ, 1, listOf(primaryStand), radialFallbackRadius = 0.75f, isPet = true) ?: return@leaveActiveFurnitureIfNeeded
                    walkAndRunAtArrival(stand.wx, stand.wz, "clean_mess", false, hit.pet.zone, stand.yawDeg, hit.pet.id, targetWorldX = hit.worldX, targetWorldZ = hit.worldZ) {
                        audioManager.performHaptic(view, FarmHaptic.CONFIRM)
                        viewModel.cleanPetMess(activeChat, hit.pet, currentUserName)
                    }
                }
            }
            is Farm3DHitResult.ForestTreeHit -> {
                val cutAt = activeChat.forestCutData[hit.tree.id] ?: 0L
                val isFallen = Farm3DWorld.isForestTreeFallen(cutAt)
                val isStump = !isFallen && Farm3DWorld.isForestTreeStump(cutAt, nowMs)
                val minLeft = if (isStump) ((cutAt - nowMs) / 60_000L).toInt().coerceAtLeast(1) else 0
                val treeTarget = AnchoredBubbleTarget.ForestTree(hit.tree, isStump, minLeft, hit.tree.wx, if (isFallen) 1.0f else 2.2f, hit.tree.wz, isFallen = isFallen)
                if (isStump) {
                    activeBubble = treeTarget
                } else {
                    activeBubble = null
                    handleBubbleAction("forest_chop", explicitTarget = treeTarget)
                }
            }
            is Farm3DHitResult.ForestLogPileHit -> {
                val pPos = Farm3DWorld.forestLogPileWorldPos(hit.tree, activeChat.forestCutData)
                activeBubble = null
                handleBubbleAction("logs_load", explicitTarget = AnchoredBubbleTarget.ForestLogPile(hit.tree, hit.logCount, pPos.x, 0.72f, pPos.z))
            }
            is Farm3DHitResult.FenceGateHit -> {
                if (isBuildMode) {
                    selectedWallId = hit.wall.id
                    selectedRoofSpec = null
                    selectedBuildingKind = null
                    activeBubble = null
                    audioManager.performHaptic(view, FarmHaptic.TICK)
                } else {
                    activeBubble = null
                    viewModel.toggleFenceGate(activeChat, hit.wall.id, currentUserName)
                    audioManager.performHaptic(view, FarmHaptic.CONFIRM)
                    audioManager.playRecorded("cabinet", 0.52f)
                }
            }
            is Farm3DHitResult.YardPileHit -> {
                val isWinter = season == FarmSeason.WINTER || weather == FarmWeather.SNOW
                val kind = if (isWinter) "snow" else "leaf"
                activeBubble = null
                handleBubbleAction("pile_clear", explicitTarget = AnchoredBubbleTarget.YardPile(hit.pile.copy(kind = kind), hit.pile.wx, 0.85f, hit.pile.wz))
            }
            is Farm3DHitResult.GroundHit -> {
                // Tapping empty space always dismisses floating bubble!
                activeBubble = null
                selectedOpeningWallId = null
                if (isEditMode && showEditAddCatalog && activeNatureTextureId != null) {
                    val natureId = activeNatureTextureId!!
                    if (natureId == com.example.data.model.REMOVED_FLOOR_STYLE) {
                        audioManager.playRecorded("hammer", 0.50f)
                        viewModel.removeFloorTile(activeChat, hit.worldX, hit.worldZ, floor = selectedFloor)
                    } else {
                        viewModel.paintFloorTile(
                            activeChat, hit.worldX, hit.worldZ, natureId,
                            floor = selectedFloor,
                            onNewTilePlaced = { audioManager.playRecorded("hammer", 0.58f) }
                        )
                    }
                    return
                }
                if (selectedTool == FarmTool.DECOR) {
                    if (!handsFree()) return
                    val prop = FarmLifeCatalog.propById(selectedPropId)
                    if (isWallMountedDecor(prop.id)) {
                        viewModel.showHint("Bu dekoru bir duvar yüzeyine dokunarak yerleştir.")
                        return
                    }
                    val placeFloor = if (selectedFloor >= 2 && hit.floor >= 2) 2 else 1
                    if (!Farm3DWorld.isZoneAllowedForProp(prop.id, hit.zone)) {
                        audioManager.play(FarmSfx.REJECT, view, FarmHaptic.REJECT)
                        viewModel.showHint(Farm3DWorld.zoneRejectionMessage(prop.name, prop.id, hit.zone))
                        return
                    }
                    audioManager.play(FarmSfx.PLANT, view, FarmHaptic.CONFIRM)
                    if (prop.isTree) {
                        if (placeFloor == 1) selfTargetFloor = 1
                        sendAvatarAction(hit.worldX, hit.worldZ + 0.7f, "plant_tree", continuous = false, zone = hit.zone)
                    }
                    val specForFloor = if (placeFloor >= 2) {
                        com.example.data.model.ModelCustomSpec(floor = 2).encode()
                    } else ""
                    viewModel.placeDecor(
                        chat = activeChat,
                        accessoryId = selectedPropId,
                        posX = Farm3DWorld.worldToNormX(hit.worldX),
                        posY = Farm3DWorld.worldToNormY(hit.worldZ),
                        actorName = currentUserName,
                        zone = hit.zone,
                        customSpec = specForFloor
                    )
                } else {
                    selectedDecorId = null
                    clearStructureSelections()
                    if (hit.floor >= 2) {
                        if (isPushingWheelbarrow) {
                            viewModel.showHint("El arabası merdivenden çıkarılamaz.")
                            return
                        }
                        if (hit.floor != selfFloor) {
                            val hasStair = mergedDecorItems.any {
                                com.example.data.model.isStairProp(it.accessoryId)
                            }
                            if (!hasStair) {
                                viewModel.showHint("Önce üst kata çıkan bir merdiven yerleştir.")
                                return
                            }
                        }
                        selfTargetFloor = hit.floor
                        leaveActiveFurnitureIfNeeded {
                            sendAvatarAction(hit.worldX, hit.worldZ, "idle", continuous = true, zone = hit.zone, pendingDecorId = null, targetFloor = hit.floor)
                        }
                    } else {
                        if (ridingHorsePetId != null && !Farm3DWorld.canHorseEnterDestination(
                                wx = hit.worldX,
                                wz = hit.worldZ,
                                customWalls = allEditableWalls,
                                customRoofs = activeChat.houseRoofsData.mapNotNull { com.example.data.model.CustomRoofSpec.decode(it) }
                            )
                        ) {
                            audioManager.play(FarmSfx.REJECT, view, FarmHaptic.REJECT)
                            viewModel.showHint("Atla evin içine girilemez (yalnızca açık avluya geçilebilir).")
                            return
                        }
                        selfTargetFloor = 1
                        val targetAction = if (ridingHorsePetId != null) "ride_horse" else "idle"
                        leaveActiveFurnitureIfNeeded {
                            sendAvatarAction(hit.worldX, hit.worldZ, targetAction, continuous = true, zone = hit.zone, pendingDecorId = null, targetFloor = 1)
                        }
                    }
                }
            }
        }
    }

    fun handleLongPress(hit: Farm3DHitResult) {
        if (wellDrawRun != null) return
        if (hit is Farm3DHitResult.DecorHit) {
            clearStructureSelections()
            selectedDecorId = hit.decor.id
            showPaintBar = false
            activeBubble = null
            showEditAddCatalog = false
            selectedTool = FarmTool.HAND
        }
    }

    val selectedWallIdsForHighlight = remember(
        selectedWallId, selectedOpeningWallId, selectedBuildingKind, allEditableWalls
    ) {
        when {
            selectedWallId != null -> setOf(selectedWallId!!)
            selectedOpeningWallId != null -> emptySet()
            selectedBuildingKind == "house" -> allEditableWalls.filter { it.id.startsWith("hw_") }.map { it.id }.toSet()
            selectedBuildingKind?.startsWith("room:") == true -> {
                val seedId = selectedBuildingKind!!.removePrefix("room:")
                com.example.ui.farm3d.FarmWallGeometry.findRoomWallIds(allEditableWalls, seedId)
            }
            selectedBuildingKind?.startsWith("cluster:") == true -> {
                val seedId = selectedBuildingKind!!.removePrefix("cluster:")
                Farm3DWorld.findConnectedWallClusterIds(allEditableWalls, seedId)
            }
            else -> emptySet()
        }
    }

    val localFallTriggersSnapshot = localFallTriggers.toMap()
    val mergedWallColors = remember(
        chat?.roomWallColors, draftWallColors.toMap(), isApplyingPaintCinematic,
        preCinematicWallColors, finishedCinematicWalls.toMap()
    ) {
        if (isApplyingPaintCinematic) {
            val base = preCinematicWallColors.toMutableMap()
            finishedCinematicWalls.forEach { (id, pair) -> base[id] = pair.first }
            base
        } else {
            chat?.roomWallColors.orEmpty() + draftWallColors.toMap()
        }
    }
    val mergedWallStyles = remember(
        chat?.wallStylesData, draftWallStyles.toMap(), isApplyingPaintCinematic,
        preCinematicWallStyles, finishedCinematicWalls.toMap()
    ) {
        if (isApplyingPaintCinematic) {
            val base = preCinematicWallStyles.toMutableMap()
            finishedCinematicWalls.forEach { (id, pair) -> base[id] = pair.second }
            base
        } else {
            chat?.wallStylesData.orEmpty() + draftWallStyles.toMap()
        }
    }
    val sceneState = remember(
        plots, mergedDecorItems, avatarsList, pets, currentUid, selectedAvatarId,
        selfTargetX, selfTargetZ, selfFacingYawDeg, activePetId, ridingHorsePetId,
        selfAction, selfActionTick, roofMode, effectiveSelfAvatar.outfitTop,
        effectiveSelfAvatar.outfitBottom, effectiveSelfAvatar.outfitHat, effectiveSelfAvatar.outfitShoes,
        mergedWallColors, mergedWallStyles, chat?.roomFloorStyles, chat?.waterTroughLevel,
        chat?.woodshedLogCount, chat?.fireplaceWoodLevel, chat?.kitchenBarrelWater, chat?.gardenBarrelWater,
        chat?.houseLightsOn,
        effectiveBucketCharges, sofaBlanketCovered, bedQuiltCovered, selfActionPhase01,
        chat?.cornerFeedBowlLevel, chat?.cornerWaterBowlLevel, chat?.coffeeTableItems,
        chat?.tvRemoteHolderUid, chat?.forestCutData, chat?.clearedPileIds, localFallTriggersSnapshot,
        customWalls, useDynamicBaseWalls, houseHasHall, openingPreview, houseRoofs, chat?.houseOffsetX, chat?.houseOffsetZ,
        chat?.barnOffsetX, chat?.barnOffsetZ, selectedWallIdsForHighlight, selectedRoofSpec?.id, selectedBuildingKind,
        isPushingWheelbarrow, carriedLogsCount, floorOverrides, wallDragPreview, showWardrobeSheet, wellDrawRun, wellBucketTakenOrigins,
        isShiveringNow, graphicsQuality, userSettings.graphicsFpsCap, userSettings.avatarHairOverride, userSettings.avatarBeardEnabled, userSettings.avatarBodySize,
        activeBubble, season, weather.id, windSpeedKmh,
        atmosphere, selectedDecorId, targetDecorId, draggingDecorId, nowMs, chat?.activeCookingData,
        customizeSession, chat?.tvOn, chat?.sprinklerOffIds, chat?.openWindowKeys, chat?.openCurtainIds,
        chat?.openPropIds, chat?.openGateIds,
        effectiveFridgeOpen, chat?.readyMealsData, chat?.servedMealsData,
        paintSweepWallId, paintSweepColorId, paintSweepIsWood, paintSweepProgress01,
        selectedFloor, showRoofPreview, selfFloor, selfTargetFloor,
        buildToolMode, selectedWallId, chat?.houseFloorsData
    ) {
        val cSess = customizeSession
        val liveDecorItems = if (cSess is CustomizeSession.Decor) {
            mergedDecorItems.map { item ->
                if (item.id == cSess.original.id) {
                    item.copy(
                        customSpec = cSess.draftSpecRaw,
                        scale = cSess.draftScale,
                        posX = cSess.draftPosX,
                        posY = cSess.draftPosY,
                        wallMount = cSess.draftWallMount
                    )
                } else item
            }
        } else {
            mergedDecorItems
        }
        val baseWallsForOpening = openingPreview?.let { preview ->
            allEditableWalls.map { if (it.id == preview.id) preview else it }
        } ?: if (cSess is CustomizeSession.Opening) {
            allEditableWalls.map { seg ->
                if (seg.id != cSess.wallId) seg else {
                    val ops = seg.effectiveOpenings
                    val idx = ops.indices.minByOrNull { kotlin.math.abs(ops[it].offset - cSess.openingOffset) }
                    if (idx == null) seg else {
                        val updatedOps = ops.mapIndexed { i, op ->
                            if (i == idx) {
                                ModelCustomizationCatalog.applyOpeningDraft(
                                    op.copy(offset = cSess.draftOffset),
                                    cSess.draftSpecRaw
                                )
                            } else op
                        }
                        seg.copy(openings = updatedOps)
                    }
                }
            }
        } else {
            allEditableWalls
        }
        // Use the same editable wall geometry for every home, including the initial hallway.
        val effectiveUseDynamicWalls = true

        Farm3DSceneState(
            plots = plots,
            stoveActive = chat?.activeCookingData.orEmpty().isNotEmpty(),
            decorItems = liveDecorItems,
            avatars = avatarsList,
            pets = pets,
            selfUid = currentUid,
            selfAvatarId = selectedAvatarId,
            selfTargetX = selfTargetX,
            selfTargetZ = selfTargetZ,
            selfFacingYawDeg = selfFacingYawDeg,
            activePetId = activePetId,
            ridingHorsePetId = ridingHorsePetId,
            selfAction = selfAction,
            selfActionTick = selfActionTick,
            selfOutfitTop = effectiveSelfAvatar.outfitTop,
            selfOutfitBottom = effectiveSelfAvatar.outfitBottom,
            selfOutfitHat = effectiveSelfAvatar.outfitHat,
            selfOutfitShoes = effectiveSelfAvatar.outfitShoes,
            selfHairOverride = userSettings.avatarHairOverride,
            selfBeardEnabled = userSettings.avatarBeardEnabled,
            selfBodySize = userSettings.avatarBodySize,
            roofMode = roofMode,
            wallColors = mergedWallColors,
            wallStyles = mergedWallStyles,
            floorStyles = chat?.roomFloorStyles.orEmpty(),
            season = season,
            weatherId = weather.id,
            windSpeedKmh = windSpeedKmh,
            atmosphere = atmosphere,
            selectedDecorId = selectedDecorId,
            targetDecorId = targetDecorId,
            isMoveMode = draggingDecorId != null,
            waterTroughLevel = (chat?.waterTroughLevel ?: 1.0).toFloat(),
            woodshedLogCount = (chat?.woodshedLogCount ?: 6L).toInt(),
            fireplaceWoodLevel = (chat?.fireplaceWoodLevel ?: 2L).toInt(),
            houseLightsOn = chat?.houseLightsOn ?: true,
            customizeActive = customizeSession != null,
            customizeFocusWallId = customizeSession?.framing?.focusWallId,
            customizeHideRoofs = customizeSession?.framing?.hideRoofs ?: false,
            customizeSession = customizeSession,
            kitchenBarrelWater = (chat?.kitchenBarrelWater ?: 0L).toInt(),
            gardenBarrelWater = (chat?.gardenBarrelWater ?: 10L).toInt(),
            hasWaterBucket = effectiveBucketCharges > 0L,
            sofaBlanketCovered = sofaBlanketCovered,
            bedQuiltCovered = bedQuiltCovered,
            selfActionPhase01 = selfActionPhase01,
            cornerFeedBowlLevel = (chat?.cornerFeedBowlLevel ?: 1.0).toFloat(),
            cornerWaterBowlLevel = (chat?.cornerWaterBowlLevel ?: 1.0).toFloat(),
            coffeeTableItems = chat?.coffeeTableItems.orEmpty(),
            tvRemoteHolderUid = chat?.tvRemoteHolderUid.orEmpty(),
            wardrobeOpen = showWardrobeSheet,
            wellDrawRun = wellDrawRun,
            isShivering = isShiveringNow,
            customWalls = baseWallsForOpening,
            useDynamicBaseWalls = effectiveUseDynamicWalls,
            houseHasHall = houseHasHall,
            houseRoofs = houseRoofs,
            houseOffsetX = (chat?.houseOffsetX ?: 0.0).toFloat(),
            houseOffsetZ = (chat?.houseOffsetZ ?: 0.0).toFloat(),
            barnOffsetX = (chat?.barnOffsetX ?: 0.0).toFloat(),
            barnOffsetZ = (chat?.barnOffsetZ ?: 0.0).toFloat(),
            hiddenWellBucketIds = wellBucketTakenOrigins.keys.toSet(),
            activeCookingIsPan = chat?.activeCookingData.orEmpty().any { raw ->
                val l = raw.lowercase()
                l.contains("omlet") || l.contains("egg") || l.contains("pan") || l.contains("krep") || l.contains("tavuk")
            },
            activePetSpecies = pets.firstOrNull { it.id == activePetId }?.species.orEmpty(),
            selectedWallIds = selectedWallIdsForHighlight,
            selectedRoofId = selectedRoofSpec?.id,
            selectedBuildingKind = selectedBuildingKind,
            isPushingWheelbarrow = isPushingWheelbarrow,
            carriedLogsCount = carriedLogsCount,
            floorOverrides = floorOverrides,
            forestCutData = chat?.forestCutData.orEmpty(),
            localFallTriggers = localFallTriggersSnapshot,
            clearedPileIds = chat?.clearedPileIds.orEmpty().toSet(),
            wallDragPreview = wallDragPreview,
            graphicsQuality = graphicsQuality,
            graphicsFpsCap = userSettings.graphicsFpsCap,
            anchorTarget = activeBubble?.let { AnchorWorldTarget(it.worldX, it.worldY, it.worldZ) },
            showOpeningHighlights = buildToolMode == BuildToolMode.EDIT_OPENING,
            tvOn = chat?.tvOn ?: false,
            sprinklerOffIds = chat?.sprinklerOffIds.orEmpty().toSet(),
            openWindowKeys = chat?.openWindowKeys.orEmpty().toSet(),
            openCurtainIds = chat?.openCurtainIds.orEmpty().toSet(),
            openPropIds = chat?.openPropIds.orEmpty().toSet(),
            openGateIds = chat?.openGateIds.orEmpty().toSet(),
            fridgeOpen = effectiveFridgeOpen,
            readyMealsCount = chat?.readyMealsData.orEmpty().size,
            servedMeals = chat?.servedMealsData.orEmpty().mapNotNull { ServedMeal.decode(it) },
            paintSweepWallId = paintSweepWallId,
            paintSweepColorId = paintSweepColorId,
            paintSweepIsWood = paintSweepIsWood,
            paintSweepProgress01 = paintSweepProgress01,
            nowMs = nowMs,
            selectedFloor = selectedFloor,
            showRoofPreview = showRoofPreview,
            selfFloor = selfFloor,
            selfTargetFloor = selfTargetFloor,
            allowFloor1GroundPick = buildToolMode == BuildToolMode.SECOND_FLOOR,
            selectedWallForEdit = selectedWallId?.let { id -> allEditableWalls.firstOrNull { it.id == id } },
            selectedWallCanExtendUp = selectedWallId?.let { id ->
                val w = allEditableWalls.firstOrNull { it.id == id }
                w != null && !com.example.ui.farm3d.FarmWallGeometry.hasUpperFloorAbove(w, chat?.houseFloorsData.orEmpty(), allEditableWalls)
            } ?: false
        )
    }

    GardenScopedSection {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        GardenTopHeaderHost(
            chat = chat,
            showBackButton = showBackButton,
            onBack = onBack,
            farmLevel = farmLevel,
            season = season,
            weather = weather,
            windSpeedKmh = windSpeedKmh,
            weatherTempC = weatherTempC,
            atmosphere = atmosphere,
            isDarkApp = isDarkApp,
            isTesterMode = viewModel.isTesterMode,
            showTesterControls = showTesterControls,
            onToggleTesterControls = { showTesterControls = !showTesterControls },
            onEnterTesterMode = onEnterTesterMode,
            onExitTesterMode = onExitTesterMode,
            soundEnabled = soundEnabled,
            onToggleSound = {
                soundEnabled = audioManager.toggleSound()
                audioManager.performHaptic(view, FarmHaptic.TICK)
                if (soundEnabled) audioManager.play(FarmSfx.UI_TICK)
            },
            onOpenGraphics = { showGraphicsDialog = true },
            onOpenAvatarSheet = { showAvatarSheet = true },
            onOpenWeatherSheet = { showWeatherSheet = true }
        )

        // --- Full-Bleed Native OpenGL ES 3D Viewport ---
        LaunchedEffect(customizeSession != null, customizeBottomFrac, viewportAspect, cameraYaw) {
            val active = customizeSession ?: return@LaunchedEffect
            val updated = recomputeCustomizeFraming(active)
            if (updated.framing != active.framing) {
                customizeSession = updated
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .onSizeChanged { size ->
                    if (size.height > 0) {
                        viewportHeightPx = size.height
                        viewportAspect = size.width.toFloat() / size.height.toFloat()
                    }
                }
        ) {
            if (chat == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                Farm3DWorldView(
                    sceneState = sceneState,
                    cameraFocus = cameraFocus,
                    cameraFocusTick = cameraFocusTick,
                    cameraYaw = cameraYaw,
                    onCameraYawChanged = { cameraYaw = it },
                    isCustomizeMode = customizeSession != null,
                    customizeFraming = customizeSession?.framing,
                    customizeTick = customizeTick,
                    customizeRestorePose = customizeRestorePose,
                    customizeRestoreTick = customizeRestoreTick,
                    customizeDraftSpecRaw = customizeSession?.draftSpecRaw.orEmpty(),
                    customizeDraftScale = (customizeSession as? CustomizeSession.Decor)?.draftScale ?: 1.0,
                    onCustomizeDraftChanged = { nextRaw, nextScale, nextPosX, nextPosY, nextWallMountOffset, nextOpeningOffset ->
                        val cur = customizeSession
                        val updated = when (cur) {
                            is CustomizeSession.Decor -> {
                                var resolvedRaw = nextRaw
                                var resolvedScale = nextScale
                                var resolvedPosX = nextPosX
                                var resolvedPosY = nextPosY
                                val prevSpec = ModelCustomSpec.decode(cur.draftSpecRaw)
                                val nextSpec = ModelCustomSpec.decode(nextRaw)
                                if (cur.original.accessoryId == "kitchen_counter" &&
                                    kotlin.math.abs(nextSpec.widthScale - prevSpec.widthScale) > 0.005f
                                ) {
                                    val newWidth = com.example.data.model.ModularKitchenRules.counterWidthFor(
                                        cur.original.level.toInt(),
                                        nextSpec.widthScale
                                    )
                                    val existingApps = com.example.data.model.ModularKitchenRules.resolveCounterAppliances(
                                        nextSpec.kitchenSpec,
                                        cur.original.level.toInt(),
                                        prevSpec.widthScale
                                    )
                                    when (val validation = com.example.data.model.ModularKitchenRules.validateCounterResize(existingApps, newWidth)) {
                                        is com.example.data.model.CounterResizeValidation.Allowed -> {
                                            if (validation.shiftedCount > 0 || nextSpec.kitchenSpec.appliancesConfigured) {
                                                resolvedRaw = nextSpec.copy(
                                                    kitchenSpec = nextSpec.kitchenSpec.copy(
                                                        appliances = validation.appliances,
                                                        appliancesConfigured = true
                                                    )
                                                ).encode()
                                            }
                                        }
                                        is com.example.data.model.CounterResizeValidation.Blocked -> {
                                            resolvedRaw = nextSpec.copy(widthScale = prevSpec.widthScale).encode()
                                            resolvedScale = cur.draftScale
                                            resolvedPosX = cur.draftPosX
                                            resolvedPosY = cur.draftPosY
                                            activeCustomizeAxisLabel = validation.reason
                                        }
                                    }
                                } else if (cur.original.accessoryId == "kitchen_bar" &&
                                    kotlin.math.abs(nextSpec.widthScale - prevSpec.widthScale) > 0.005f
                                ) {
                                    val newBarWidth = com.example.data.model.ModularKitchenRules.barWidthFor(nextSpec.widthScale)
                                    val occupiedIds = occupiedBarStoolIdsFor(cur.original)
                                    when (val stoolSync = com.example.data.model.ModularKitchenRules.syncBarStoolsForWidth(
                                        prevSpec.kitchenSpec,
                                        newBarWidth,
                                        occupiedStoolIds = occupiedIds
                                    )) {
                                        is com.example.data.model.BarStoolMutationResult.Ok -> {
                                            resolvedRaw = nextSpec.copy(
                                                kitchenSpec = nextSpec.kitchenSpec.copy(stools = stoolSync.stools)
                                            ).encode()
                                        }
                                        is com.example.data.model.BarStoolMutationResult.Rejected -> {
                                            resolvedRaw = nextSpec.copy(widthScale = prevSpec.widthScale).encode()
                                            resolvedScale = cur.draftScale
                                            resolvedPosX = cur.draftPosX
                                            resolvedPosY = cur.draftPosY
                                            activeCustomizeAxisLabel = stoolSync.reason
                                        }
                                    }
                                }
                                val draftCandidate = cur.original.copy(
                                    customSpec = resolvedRaw,
                                    scale = resolvedScale,
                                    posX = resolvedPosX ?: cur.draftPosX,
                                    posY = resolvedPosY ?: cur.draftPosY,
                                    wallMount = cur.draftWallMount
                                )
                                val attachedWall = if (nextWallMountOffset != null) {
                                    val mount = WallMount.decode(cur.draftWallMount.ifBlank { cur.original.wallMount })
                                    val wall = mount?.let { m -> allAnchorWalls.firstOrNull { it.id == m.wallId } }
                                    if (mount != null && wall != null) {
                                        attachDecor(
                                            draftCandidate,
                                            wall,
                                            nextWallMountOffset,
                                            mount.side,
                                            mount.bottom,
                                            checkOpenings = false
                                        )
                                    } else null
                                } else null
                                cur.copy(
                                    draftSpecRaw = resolvedRaw,
                                    draftScale = resolvedScale,
                                    draftPosX = attachedWall?.posX ?: resolvedPosX ?: cur.draftPosX,
                                    draftPosY = attachedWall?.posY ?: resolvedPosY ?: cur.draftPosY,
                                    draftWallMount = attachedWall?.wallMount ?: cur.draftWallMount
                                )
                            }
                            is CustomizeSession.Opening -> cur.copy(
                                draftSpecRaw = nextRaw,
                                draftOffset = nextOpeningOffset ?: cur.draftOffset
                            )
                            null -> null
                        }
                        customizeSession = updated?.let { recomputeCustomizeFraming(it) }
                    },
                    onCustomizeActiveAxisChanged = { activeCustomizeAxisLabel = it },
                    onCapturePoseReady = { captureFn -> captureCameraPose = captureFn },
                    onRenderStatsReady = { statsFn -> captureRenderStats = statsFn },
                    onSingleTap = ::handleSingleTap,
                    onLongPress = ::handleLongPress,
                    onWheelbarrowPose = { x, z, yaw -> liveWheelbarrowPose.set(Triple(x, z, yaw)) },
                    onAudioFrame = { audioManager.updateWorldAudio(it) },
                    onAudioCue = { key, volume -> audioManager.playRecorded(key,volume) },
                    onThunderStrike = { weatherId -> audioManager.onThunderStrike(weatherId) },
                    onPetAteCrop = { _, petName, slotIndex ->
                        val activeChat = (viewModel.chatState.value as? UiState.Success)?.data
                        val targetPlot = plots.firstOrNull { it.slotIndex.toInt() == slotIndex }
                        if (activeChat != null && targetPlot != null) {
                            viewModel.markCropBitten(activeChat, targetPlot, petName)
                        }
                    },
                    onAvatarWalked = { wx, wz, _ ->
                        lastStepPos[0] = wx; lastStepPos[1] = wz
                        // Actual renderer position, not the destination selected by tapping.
                        if (wellBucketTakenOrigins.any { (_, origin) ->
                                WellDrawTimeline.canRenew(wx, wz, origin.first, origin.second)
                            }) {
                            view.post {
                                // Recheck the latest origin/position on the UI thread; do not apply a stale walk callback.
                                val px = lastStepPos[0]
                                val pz = lastStepPos[1]
                                wellBucketTakenOrigins = wellBucketTakenOrigins.filterValues { origin ->
                                    !WellDrawTimeline.canRenew(px, pz, origin.first, origin.second)
                                }
                            }
                        }

                        val arrival = pendingArrivalAction
                        if (arrival != null && selfFloor == arrival.floor && kotlin.math.hypot(wx - arrival.x, wz - arrival.z) < 0.42f) {
                            pendingArrivalAction = null
                            val blocked = arrival.targetWorldX != null && arrival.targetWorldZ != null &&
                                Farm3DWorld.isLineBlockedByWall(
                                    ax = wx,
                                    az = wz,
                                    tx = arrival.targetWorldX,
                                    tz = arrival.targetWorldZ,
                                    floor = selfFloor,
                                    customWalls = allEditableWalls,
                                    openWindowKeys = chat?.openWindowKeys.orEmpty().toSet(),
                                    baseWallsOverride = if (selfFloor <= 1) Farm3DWorld.staticNonHouseWalls else emptyList()
                                )
                            if (blocked) {
                                view.post { rejectWallBlockedInteraction() }
                            } else {
                                view.post { arrival.onArrive() }
                            }
                        }
                    },
                    isEditMode = isEditMode,
                    isBuildMode = isBuildMode,
                    selectedOpeningWallId = selectedOpeningWallId,
                    buildToolMode = buildToolMode,
                    isWallAddEnabled = isWallAddEnabled,
                    isNatureTexturePaint = isEditMode && showEditAddCatalog && activeNatureTextureId != null,
                    onWallHandleExtend = { wid, end, delta ->
                        val activeChat = chat ?: return@Farm3DWorldView
                        viewModel.resizeCustomWallEndpoint(activeChat, wid, end, delta, mergedDecorItems, plots)
                    },
                    onWallHandleHeight = { wid, deltaY ->
                        val activeChat = chat ?: return@Farm3DWorldView
                        val curH = allEditableWalls.firstOrNull { it.id == wid }?.height ?: com.example.data.model.WallOpeningGeometry.WALL_HEIGHT
                        viewModel.setWallHeight(activeChat, wid, curH + deltaY)
                    },
                    onRoofEdgeDragCommit = { edge, deltaM ->
                        val activeChat = chat ?: return@Farm3DWorldView
                        val selRoof = selectedRoofSpec ?: return@Farm3DWorldView
                        audioManager.playRecorded("hammer", 0.54f)
                        viewModel.extendCustomRoofEdge(activeChat, selRoof.id, edge, deltaM)?.let {
                            selectedRoofSpec = it
                        }
                    },
                    onSelectRoomTap = { wid ->
                        selectBuildingByKey("room:$wid")
                    },
                    onWallDragUpdate = { x0, z0, x1, z1, active ->
                        if (!active) {
                            wallDragPreview = null
                            buildWarningText = null
                        } else {
                            val check = if (selectedFloor >= 2) {
                                validateFloor2WallPlacement(x0, z0, x1, z1, chat?.houseFloorsData.orEmpty())
                            } else {
                                Farm3DWorld.validateWallPlacement(x0, z0, x1, z1, mergedDecorItems, plots)
                            }
                            val previewStyle = buildToolMode.barrierStyleId
                            wallDragPreview = WallDragPreview(x0, z0, x1, z1, check.valid, style = previewStyle)
                            buildWarningText = if (check.valid) null else check.reason
                        }
                    },
                    onWallDragCommit = { x0, z0, x1, z1 ->
                        val activeChat = chat ?: return@Farm3DWorldView
                        wallDragPreview = null
                        buildWarningText = null
                        viewModel.commitCustomWall(
                            activeChat, x0, z0, x1, z1, buildToolMode, mergedDecorItems, plots, currentUserName,
                            floor = selectedFloor,
                            onCommitted = { audioManager.playRecorded("hammer", 0.62f) }
                        )
                    },
                    onFloorPaintTap = { cellX, cellZ ->
                        val activeChat = chat ?: return@Farm3DWorldView
                        val natureId = activeNatureTextureId
                        if (isEditMode && showEditAddCatalog && natureId != null) {
                            if (natureId == com.example.data.model.REMOVED_FLOOR_STYLE) {
                                audioManager.playRecorded("hammer", 0.50f)
                                viewModel.removeFloorTile(activeChat, cellX, cellZ, floor = selectedFloor)
                            } else {
                                viewModel.paintFloorTile(
                                    activeChat, cellX, cellZ, natureId,
                                    floor = selectedFloor,
                                    onNewTilePlaced = { audioManager.playRecorded("hammer", 0.58f) }
                                )
                            }
                        } else {
                            viewModel.paintFloorTile(
                                activeChat, cellX, cellZ, selectedFloorStyleId,
                                floor = selectedFloor,
                                onNewTilePlaced = { audioManager.playRecorded("hammer", 0.58f) }
                            )
                        }
                    },
                    onSecondFloorTap = { wx, wz ->
                        val activeChat = chat ?: return@Farm3DWorldView
                        viewModel.placeSecondFloorSlab(
                            activeChat, wx, wz, selectedFloorStyleId, currentUserName,
                            onCommitted = {
                                audioManager.playRecorded("hammer", 0.68f)
                                selectedFloor = 2
                                showRoofPreview = false
                                lastLocalRoofChangeMs = System.currentTimeMillis()
                                roofMode = "cutaway"
                                viewModel.setRoofMode("cutaway")
                            }
                        )
                    },
                    onRoofTap = { wx, wz ->
                        val activeChat = chat ?: return@Farm3DWorldView
                        val existingActiveRoofIds = activeChat.houseRoofsData
                            .mapNotNull { CustomRoofSpec.decode(it) }
                            .filter { it.style != "none" }
                            .map { it.id }
                            .toSet()
                        val roofStyle = when (buildToolMode) {
                            BuildToolMode.FLAT_ROOF -> "flat"
                            BuildToolMode.HIP_ROOF -> "hip"
                            else -> "gable_x"
                        }
                        val created = viewModel.addCustomRoofAt(
                            activeChat, wx, wz,
                            style = roofStyle,
                            actorName = currentUserName,
                            floor = selectedFloor,
                            detailLevel = selectedRoofDetailLevel
                        )
                        if (created != null && created.id !in existingActiveRoofIds) {
                            audioManager.playRecorded("hammer", 0.62f)
                        }
                    },
                    onDemolishWallTap = { wallId ->
                        val activeChat = chat ?: return@Farm3DWorldView
                        if (mergedDecorItems.any { WallMount.decode(it.wallMount)?.wallId == wallId }) {
                            viewModel.showHint("Önce bu duvara bağlı dekorları taşı veya kaldır.")
                        } else viewModel.demolishCustomWallById(activeChat, wallId)
                    },
                    onDemolishFloorOrRoofTap = { floorCell, roofId ->
                        val activeChat = chat ?: return@Farm3DWorldView
                        if (roofId != null) {
                            viewModel.removeCustomRoofById(activeChat, roofId)
                        } else if (floorCell != null) {
                            viewModel.removeFloorTile(activeChat, floorCell.first + 0.5f, floorCell.second + 0.5f, floor = selectedFloor)
                        }
                    },
                    onSelfFloorChanged = { fl ->
                        selfFloor = fl
                        if (fl >= 2 && selectedFloor < 2) {
                            floor1RoofMode = roofMode
                            selectedFloor = 2
                            showRoofPreview = false
                            if (roofMode == "closed") {
                                lastLocalRoofChangeMs = System.currentTimeMillis()
                                roofMode = "cutaway"
                                viewModel.setRoofMode("cutaway")
                            }
                        } else if (fl == 1 && selectedFloor >= 2) {
                            selectedFloor = 1
                            showRoofPreview = false
                        }
                    },

                    onAddWallOpeningAtTap = { wallId, tNorm, kind ->
                        val activeChat = chat ?: return@Farm3DWorldView
                        val styleId = com.example.data.model.OpeningStyleCatalog.validStyleId(kind, selectedOpeningStyle)
                        viewModel.addOpeningToWall(
                            activeChat, wallId, kind, tNorm,
                            styleId = styleId,
                            onAdded = {
                                audioManager.playRecorded(if (kind == "window") "window" else "hammer", 0.60f)
                            }
                        )
                    },
                    onPaintWallTap = { wallId ->
                        if (!isApplyingPaintCinematic) {
                            draftWallColors[wallId] = selectedPaintId
                            draftWallStyles[wallId] = if (selectedPaintId == WALL_FINISH_WOOD_PANEL) WALL_FINISH_WOOD_PANEL else "paint"
                            audioManager.play(FarmSfx.UI_TICK, view, FarmHaptic.TICK)
                        }
                    },
                    onWindowOpeningTap = { wallId, windowIndex, groupIndex ->
                        val activeChat = chat ?: return@Farm3DWorldView
                        viewModel.toggleModularWindowGroup(activeChat, wallId, windowIndex, groupIndex, currentUserName)
                        audioManager.playRecorded("window", 0.56f)
                        audioManager.performHaptic(view, FarmHaptic.TICK)
                    },
                    onBuildingStructureTap = { bKey ->
                        selectBuildingByKey(bKey)
                    },
                    onLongPressStructure = { bKey, wallHit, roof, floorCell ->
                        if (isBuildMode) {
                            if (buildToolMode == BuildToolMode.MOVE_BUILDING && bKey != null) {
                                selectBuildingByKey(bKey)
                            } else {
                                clearStructureSelections()
                                selectedDecorId = null
                                activeBubble = null
                                when {
                                    roof != null -> {
                                        selectedRoofSpec = roof
                                        viewModel.showHint("Çatı seçildi · Yön oklarıyla veya haritaya dokunarak taşı ya da sil.")
                                    }
                                    wallHit != null -> {
                                        if (wallHit.isOpening) {
                                            selectedOpeningWallId = wallHit.wall.id
                                            selectedOpeningOffset = wallHit.hitTNorm
                                        } else {
                                        selectedWallId = wallHit.wall.id
                                        viewModel.showHint("Duvar seçildi · Taşı, kapı/pencere kaydır, sil veya 'Tüm Bina' seç.")
                                        }
                                    }
                                    floorCell != null -> {
                                        selectedFloorCell = floorCell
                                        viewModel.showHint("Zemin karosu seçildi · Taşımak istediğin yere dokun veya sil.")
                                    }
                                    bKey != null -> selectBuildingByKey(bKey)
                                }
                            }
                        } else if (isEditMode && wallHit != null && wallHit.wall.effectiveOpenings.isNotEmpty()) {
                            clearStructureSelections()
                            selectedDecorId = null
                            activeBubble = null
                            selectedOpeningWallId = wallHit.wall.id
                            selectedOpeningOffset = wallHit.hitTNorm
                            val lastOp = wallHit.wall.effectiveOpenings.minByOrNull { kotlin.math.abs(it.offset - wallHit.hitTNorm) } ?: wallHit.wall.effectiveOpenings.last()
                            val lbl = if (lastOp.kind == "door") "Kapı" else "Pencere"
                            viewModel.showHint("$lbl seçildi · Kaydır butonlarıyla duvar üstünde kaydır veya başka duvara dokun!")
                        }
                    },
                    onTransferOpeningToWallTap = { sourceWallId, targetWallId, targetOffset ->
                        val activeChat = chat ?: return@Farm3DWorldView
                        viewModel.transferWallOpeningToWall(activeChat, sourceWallId, targetWallId, targetOffset, selectedOpeningOffset) { saved ->
                            if (selectedOpeningWallId == sourceWallId) {
                                selectedOpeningWallId = targetWallId
                                selectedOpeningOffset = saved
                            }
                        }
                    },
                    onAnchorProjected = { xn, yn, vis ->
                        anchorXNorm = xn
                        anchorYNorm = yn
                        anchorVisible = vis
                    },
                    onStoveReadyProjected = { xn, yn, vis ->
                        stoveReadyXNorm = xn
                        stoveReadyYNorm = yn
                        stoveReadyVisible = vis
                    },
                    isWallDecorPlacement = selectedTool == FarmTool.DECOR && isWallMountedDecor(selectedPropId),
                    onWallDecorTap = { id, offset, side, height ->
                        val activeChat = chat ?: return@Farm3DWorldView
                        if (!handsFree()) return@Farm3DWorldView
                        val wall = allAnchorWalls.firstOrNull { it.id == id } ?: return@Farm3DWorldView
                        val source = GardenDecor(accessoryId=selectedPropId)
                        val bounds = mountBounds(source.accessoryId) ?: return@Farm3DWorldView
                        val attached = attachDecor(source,wall,offset,side,height-(bounds.high-bounds.low)*source.scale.toFloat()/2f)
                        if (attached == null) {
                            val msg = if (selectedPropId == "curtain") "Perde yalnızca pencerelerin üzerine yerleştirilebilir." else "Bu noktada dekor için yeterli duvar alanı yok."
                            viewModel.showHint(msg)
                        } else viewModel.placeDecor(
                            activeChat, selectedPropId, attached.posX, attached.posY, currentUserName,
                            attached.zone, attached.wallMount, attached.rotationDeg, customSpec = attached.customSpec
                        )
                    },
                    onDragOpeningPreview = { id, oldOffset, offset, sill ->
                        if (id == null) openingPreview = null
                        else {
                            val wall = allEditableWalls.firstOrNull { it.id == id }
                            val ops = wall?.effectiveOpenings.orEmpty()
                            val chosen = com.example.ui.farm3d.selectedOpeningIndex(ops,oldOffset)
                            if (wall != null && chosen != null) {
                                val others = ops.filterIndexed { index, _ -> index != chosen }
                                val len = kotlin.math.hypot(wall.x1-wall.x0,wall.z1-wall.z0)
                                val valid = com.example.ui.farm3d.validOpeningOffset(len,offset,others,ops[chosen])
                                if (valid != null) {
                                    val op = ops[chosen]
                                    val opH = ModelCustomizationCatalog.resolvedOpeningDimensions(op, wallLength = len).height
                                    openingPreview = wall.withOpenings(
                                        others + op.copy(
                                            offset = valid,
                                            sillHeight = if (op.kind == "door") 0f else sill.coerceIn(
                                                0f,
                                                com.example.data.model.WallOpeningGeometry.maxSillForHeight(op.kind, opH)
                                            )
                                        )
                                    )
                                }
                            }
                        }
                    },
                    onDragOpeningCommit = { id, oldOffset, offset, sill ->
                        val activeChat = chat ?: return@Farm3DWorldView
                        viewModel.transferWallOpeningToWall(activeChat,id,id,offset,oldOffset,targetSill=sill) { saved ->
                            selectedOpeningWallId=id
                            selectedOpeningOffset=saved
                        }
                    },
                    onDragMountedDecor = { wallId, offset, side, bottom ->
                        val id = draggingDecorId ?: return@Farm3DWorldView
                        val raw = dragOriginalDecor[id] ?: return@Farm3DWorldView
                        val wall = allAnchorWalls.firstOrNull { it.id == wallId } ?: return@Farm3DWorldView
                        attachDecor(raw,wall,offset,side,bottom)?.let { localDecorEdits[id] = it }
                    },
                    onDragDecorCancel = {
                        draggingDecorId?.let { id ->
                            dragOriginalDecor.remove(id)?.let { localDecorEdits[id] = it }
                        }
                        draggingDecorId = null
                    },
                    onDragDecorStart = { decor ->
                        selectedDecorId = decor.id
                        draggingDecorId = decor.id
                        dragOriginalDecor[decor.id] = decor
                        showPaintBar = false
                    },
                    onDragDecorMove = { wx, wz, zone ->
                        val activeId = draggingDecorId ?: selectedDecorId ?: return@Farm3DWorldView
                        val base = localDecorEdits[activeId]
                            ?: mergedDecorItems.firstOrNull { it.id == activeId }
                            ?: return@Farm3DWorldView
                        if (isWallMountedDecor(base.accessoryId)) return@Farm3DWorldView
                        val resolvedZone = if (base.floorLevel >= 2) {
                            Farm3DWorld.zoneAtFloor(wx, wz, base.floorLevel)
                        } else zone
                        localDecorEdits[activeId] = base.copy(
                            posX = Farm3DWorld.worldToNormX(wx),
                            posY = Farm3DWorld.worldToNormY(wz),
                            zone = resolvedZone
                        )
                    },
                    onDragDecorEnd = {
                        val activeId = draggingDecorId ?: selectedDecorId
                        draggingDecorId = null
                        if (activeId != null) {
                            val edited = localDecorEdits[activeId]
                            val orig = dragOriginalDecor.remove(activeId)
                            if (edited != null && orig != null && edited != orig) {
                                if (isWallMountedDecor(edited.accessoryId)) {
                                    commitDecorTransform(edited, showMovedHint = true, beforeDrag = orig)
                                    return@Farm3DWorldView
                                }
                                val wx = Farm3DWorld.normToWorldX(edited.posX)
                                val wz = Farm3DWorld.normToWorldZ(edited.posY)
                                val targetZone = Farm3DWorld.zoneAtFloor(wx, wz, edited.floorLevel)
                                val prop = FarmLifeCatalog.propById(edited.accessoryId)
                                val hitSlot = Farm3DWorld.plotIndexAt(wx, wz)
                                val hitPlot = hitSlot?.let { s -> plots.firstOrNull { it.slotIndex.toInt() == s } }
                                val onPlantedPlot = hitPlot != null && hitPlot.soilState != "grass" && edited.accessoryId != "sprinkler"
                                when {
                                    !Farm3DWorld.isZoneAllowedForProp(edited.accessoryId, targetZone) -> {
                                        if (orig != null) localDecorEdits[activeId] = orig else localDecorEdits.remove(activeId)
                                        audioManager.play(FarmSfx.REJECT, view, FarmHaptic.REJECT)
                                        viewModel.showHint(Farm3DWorld.zoneRejectionMessage(prop.name, edited.accessoryId, targetZone))
                                    }
                                    onPlantedPlot -> {
                                        if (orig != null) localDecorEdits[activeId] = orig else localDecorEdits.remove(activeId)
                                        audioManager.play(FarmSfx.REJECT, view, FarmHaptic.REJECT)
                                        viewModel.showHint("${prop.name} ekili tarla üzerine taşınamaz.")
                                    }
                                    else -> {
                                        commitDecorTransform(edited.copy(zone = targetZone), showMovedHint = true, beforeDrag = orig)
                                    }
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Compact floating bubble anchored directly over tapped 3D pet/object
                FloatingAnchoredBubbleOverlay(
                    target = activeBubble,
                    anchorXNorm = anchorXNorm,
                    anchorYNorm = anchorYNorm,
                    anchorVisible = anchorVisible,
                    nowMs = nowMs,
                    cornerFeedLevel = chat.cornerFeedBowlLevel,
                    cornerWaterLevel = chat.cornerWaterBowlLevel,
                    gardenWaterCharges = effectiveSelfAvatar.gardenWaterCharges,
                    kitchenWaterCharges = effectiveSelfAvatar.kitchenWaterCharges,
                    kitchenBarrelWater = chat.kitchenBarrelWater,
                    gardenBarrelWater = chat.gardenBarrelWater,
                    waterBucketCharges = effectiveBucketCharges,
                    selfAction = selfAction,
                    sofaBlanketCovered = sofaBlanketCovered,
                    bedQuiltCovered = bedQuiltCovered,
                    woodshedLogs = chat.woodshedLogCount,
                    fireplaceWood = chat.fireplaceWoodLevel,
                    coffeeTablePopcorn = coffeeTablePopcornCount,
                    coffeeTableTea = coffeeTableTeaCount,
                    carriedLogsCount = carriedLogsCount,
                    isPushingWheelbarrow = isPushingWheelbarrow,
                    houseLightsOn = chat.houseLightsOn,
                    tvOn = chat.tvOn,
                    activeCookingCount = chat.activeCookingData.size,
                    readyMeals = chat.readyMealsData.mapNotNull { ReadyMeal.decode(it) },
                    serveTargets = availableServeTargets(mergedDecorItems),
                    sprinklerOffIds = chat.sprinklerOffIds.toSet(),
                    openCurtainIds = chat.openCurtainIds.toSet(),
                    openPropIds = chat.openPropIds.toSet(),
                    fridgeOpen = effectiveFridgeOpen,
                    servedMealsByTarget = chat.servedMealsData.mapNotNull { ServedMeal.decode(it) }.groupBy { it.target },
                    onAction = ::handleBubbleAction,
                    onDismiss = { activeBubble = null }
                )

                // Pure circular round ball indicator floating directly over the stove when a meal is ready
                if (chat.readyMealsData.isNotEmpty() && stoveReadyVisible && !showStoveSheet && activeBubble == null) {
                    val pulseTransition = rememberInfiniteTransition(label = "stove_ready_pulse")
                    val pulseScale by pulseTransition.animateFloat(
                        initialValue = 0.94f,
                        targetValue = 1.08f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 850),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "stove_ready_scale"
                    )
                    val density = LocalDensity.current
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val wPx = with(density) { maxWidth.toPx() }
                        val hPx = with(density) { maxHeight.toPx() }
                        val targetPx = with(density) { 48.dp.toPx() }
                        val offX = (stoveReadyXNorm * wPx - targetPx * 0.5f).roundToInt()
                        val offY = (stoveReadyYNorm * hPx - targetPx * 0.5f).roundToInt()
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .offset { IntOffset(offX, offY) }
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    audioManager.play(FarmSfx.UI_TICK, view, FarmHaptic.TICK)
                                    stoveSheetStep = "serve"
                                    showStoveSheet = true
                                }
                                .testTag("stove_ready_ball_btn")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .graphicsLayer {
                                        scaleX = pulseScale
                                        scaleY = pulseScale
                                    }
                                    .background(Color(0xFFFFD55A), CircleShape)
                                    .border(2.5.dp, Color(0xFFFFF8DC), CircleShape)
                            )
                        }
                    }
                }
            }

            // Top overlay controls (view toggle + undo + tester controls) so toggling never resizes GLSurfaceView
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
            ) {
                if (customizeSession == null) {
                    val viewLabel = when (roofMode) {
                        "closed" -> "Kapalı"
                        "open" -> "Açık"
                        "full_cutaway" -> "Tam Kesit"
                        else -> "Kesit"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(24.dp),
                            tonalElevation = 4.dp,
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .padding(end = if (isBuildMode || isEditMode) 8.dp else 0.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        audioManager.play(FarmSfx.UI_TICK, view, FarmHaptic.TICK)
                                        isViewMenuOpen = !isViewMenuOpen
                                    },
                                    modifier = Modifier.testTag("view_menu_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (isViewMenuOpen) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                        contentDescription = if (isViewMenuOpen) "Görünüm menüsünü kapat" else "Görünüm menüsünü aç",
                                        tint = if (isViewMenuOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                AnimatedVisibility(
                                    visible = isViewMenuOpen,
                                    enter = expandHorizontally(expandFrom = Alignment.Start) + fadeIn(),
                                    exit = shrinkHorizontally(shrinkTowards = Alignment.Start) + fadeOut()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .horizontalScroll(rememberScrollState())
                                            .padding(end = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CompactOptionPill(
                                            label = viewLabel,
                                            selected = roofMode != "closed",
                                            icon = Icons.Rounded.Home,
                                            fontSize = 12.sp,
                                            testTag = "roof_mode_chip",
                                            onClick = {
                                                audioManager.play(FarmSfx.UI_TICK, view, FarmHaptic.TICK)
                                                cycleRoofMode()
                                            }
                                        )
                                        val builtFloorsNow = Farm3DWorld.builtFloorCount(
                                            chat?.houseFloorsData.orEmpty(),
                                            chat?.houseWallsData.orEmpty(),
                                            mergedDecorItems
                                        )
                                        CompactOptionPill(
                                            label = if (showRoofPreview) "Çatı" else "$selectedFloor. Kat",
                                            selected = selectedFloor > 1 || showRoofPreview,
                                            icon = Icons.Rounded.Layers,
                                            fontSize = 12.sp,
                                            testTag = "floor_cycle_chip",
                                            onClick = {
                                                audioManager.play(FarmSfx.UI_TICK, view, FarmHaptic.TICK)
                                                cycleFloorMode(builtFloorsNow)
                                            }
                                        )
                                        if (isBuildMode || isEditMode) {
                                            IconButton(
                                                onClick = {
                                                    val activeChat = chat ?: return@IconButton
                                                    audioManager.play(FarmSfx.UI_TICK, view, FarmHaptic.TICK)
                                                    val added = viewModel.addHouseFloor(activeChat, mergedDecorItems, currentUserName)
                                                    if (added != null) {
                                                        selectedFloor = added
                                                        showRoofPreview = false
                                                        if (roofMode == "closed") {
                                                            lastLocalRoofChangeMs = System.currentTimeMillis()
                                                            roofMode = "cutaway"
                                                            viewModel.setRoofMode("cutaway")
                                                        }
                                                    }
                                                },
                                                enabled = builtFloorsNow < com.example.data.model.MAX_HOUSE_FLOORS,
                                                modifier = Modifier.testTag("add_floor_btn")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Add,
                                                    contentDescription = "Kat Ekle"
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    val activeChat = chat ?: return@IconButton
                                                    val targetFloor = selectedFloor
                                                    if (targetFloor <= 1) {
                                                        viewModel.showHint("Zemin kat silinemez.")
                                                        return@IconButton
                                                    }
                                                    val impact = floorDeleteImpact(activeChat, mergedDecorItems, targetFloor)
                                                    if (impact.hasContent) {
                                                        pendingFloorDelete = targetFloor
                                                    } else {
                                                        viewModel.deleteHouseFloor(activeChat, targetFloor, mergedDecorItems, currentUserName)
                                                        selectedFloor = (targetFloor - 1).coerceAtLeast(1)
                                                    }
                                                },
                                                enabled = selectedFloor >= 2 && builtFloorsNow >= 2,
                                                modifier = Modifier.testTag("delete_floor_btn")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Remove,
                                                    contentDescription = "Kat Sil"
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        AnimatedVisibility(visible = isBuildMode || isEditMode) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                shape = RoundedCornerShape(10.dp),
                                tonalElevation = 4.dp,
                                shadowElevation = 4.dp
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            audioManager.play(FarmSfx.UI_TICK, view, FarmHaptic.TICK)
                                            viewModel.undoLastEdit()
                                            clearStructureSelections()
                                            selectedDecorId = null
                                        },
                                        enabled = canUndo,
                                        modifier = Modifier.testTag("top_undo_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                                            contentDescription = "Geri Al"
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            audioManager.play(FarmSfx.UI_TICK, view, FarmHaptic.TICK)
                                            viewModel.redoLastEdit()
                                            clearStructureSelections()
                                            selectedDecorId = null
                                        },
                                        enabled = canRedo,
                                        modifier = Modifier.testTag("top_redo_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Redo,
                                            contentDescription = "İleri Al"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                AnimatedVisibility(
                    visible = selectedFloor == 2 && !showRoofPreview && !hasFloor2Content && customizeSession == null,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 6.dp, start = 16.dp, end = 16.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(14.dp),
                        tonalElevation = 4.dp,
                        shadowElevation = 4.dp,
                        modifier = Modifier.testTag("empty_floor2_hint_banner")
                    ) {
                        Text(
                            text = "Boş 2. kat hazır · Duvar ör, dekor yerleştir veya 1. kattan merdiven ekle.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
                GardenTesterControlsHost(
                    visible = viewModel.isTesterMode && showTesterControls,
                    season = season,
                    weather = weather,
                    windSpeedKmh = windSpeedKmh,
                    testerPhaseOverride = testerPhaseOverride,
                    atmosphere = atmosphere,
                    onPickSeason = { viewModel.setTesterSeason(it) },
                    onPickWeather = { viewModel.setTesterWeather(it) },
                    onToggleStrongWind = { viewModel.setTesterStrongWind(it) },
                    onPickPhase = { viewModel.setTesterPhase(it) },
                    onExitTesterMode = onExitTesterMode,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Preserve the sliding dock; editing owns the bottom workspace instead of nesting tools here.
            val isFarmToolActive = selectedTool in listOf(
                FarmTool.PICKAXE, FarmTool.RAKE, FarmTool.FERTILIZER, FarmTool.WATERING_CAN
            )
            if (!hasObjectSubmenu && !isEditMenuOpen && !isBuildMode && !isEditMode && !showPaintBar && selectedTool != FarmTool.DECOR) Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 10.dp, bottom = 12.dp)
            ) {
                AnimatedVisibility(
                    visible = isToolbarOpen || isFarmToolActive,
                    enter = expandVertically(expandFrom = Alignment.Bottom) + fadeIn(),
                    exit = shrinkVertically(shrinkTowards = Alignment.Bottom) + fadeOut()
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(24.dp),
                        tonalElevation = 4.dp,
                        shadowElevation = 6.dp
                    ) {
                        Column(
                            modifier = Modifier.animateContentSize().heightIn(max = 380.dp)
                                .verticalScroll(rememberScrollState()).padding(vertical = 4.dp, horizontal = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (isToolbarOpen) {
                                DockToolBtn(Icons.Rounded.Edit, "Düzenle", false) {
                                    audioManager.play(FarmSfx.UI_TICK, view, FarmHaptic.TICK)
                                    setEditingWorkspace()
                                }
                                DockToolBtn(Icons.Rounded.Eco, "Tarım", isFarmToolsOpen) {
                                    audioManager.play(FarmSfx.UI_TICK, view, FarmHaptic.TICK)
                                    isFarmToolsOpen = !isFarmToolsOpen
                                }
                            }
                            val tools = listOf(
                                Triple(FarmTool.PICKAXE, Icons.Rounded.Construction, "Kazma"),
                                Triple(FarmTool.RAKE, Icons.Rounded.Grass, "Tırmık"),
                                Triple(FarmTool.FERTILIZER, Icons.Rounded.Spa, "Gübre"),
                                Triple(FarmTool.WATERING_CAN, Icons.Rounded.WaterDrop, "İbrik ${effectiveWateringCanCharges}/10")
                            )
                            tools.forEach { (tool, icon, label) ->
                                if ((isToolbarOpen && isFarmToolsOpen) || selectedTool == tool) {
                                    DockToolBtn(icon, label, selectedTool == tool) {
                                        audioManager.play(FarmSfx.UI_TICK, view, FarmHaptic.TICK)
                                        val next = if (selectedTool == tool) FarmTool.HAND else tool
                                        setEditingWorkspace(close = true)
                                        selectedTool = next
                                    }
                                }
                            }
                            if (isToolbarOpen) {
                                DockToolBtn(Icons.Rounded.EmojiEmotions, "Tepki", false) {
                                    audioManager.play(FarmSfx.UI_TICK, view, FarmHaptic.TICK)
                                    isToolbarOpen = false; isFarmToolsOpen = false; showSocialSheet = true
                                }
                                DockToolBtn(Icons.Rounded.Pets, "Hayvan", false) {
                                    audioManager.play(FarmSfx.UI_TICK, view, FarmHaptic.TICK)
                                    isToolbarOpen = false; isFarmToolsOpen = false; showPetsSheet = true
                                }
                                DockToolBtn(Icons.Rounded.Restaurant, "Mutfak", false) {
                                    audioManager.play(FarmSfx.UI_TICK, view, FarmHaptic.TICK)
                                    isToolbarOpen = false; isFarmToolsOpen = false; showKitchenSheet = true
                                }
                            }
                        }
                    }
                }
                Surface(
                    color = if (isToolbarOpen) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    shape = CircleShape,
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .clickable {
                            audioManager.play(FarmSfx.UI_TICK, view, FarmHaptic.TICK)
                            isToolbarOpen = !isToolbarOpen
                            if (!isToolbarOpen) isFarmToolsOpen = false
                        }
                        .testTag("right_toolbar_toggle")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = if (isToolbarOpen) Icons.Rounded.Close else Icons.Rounded.Tune,
                            contentDescription = if (isToolbarOpen) "Araç çubuğunu kapat" else "Araç çubuğunu aç",
                            tint = if (isToolbarOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Toast + Meal ready banners
            GardenTopBannersHost(
                gardenMessage = gardenMessage,
                readyMealNotification = readyMealNotification,
                onDismissReadyMeal = { viewModel.dismissReadyMealNotification() },
                modifier = Modifier.align(Alignment.TopCenter)
            )

            // Bottom contextual panels (Dismount Horse / Structure Editor / Build Tools / 3D Transform Gizmo / Room Paint / Decor Catalog)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                GardenScopedSection {
                GardenCarryStatusPillsHost(
                    activePrepLabel = activePrepLabel,
                    effectiveBucketCharges = effectiveBucketCharges,
                    isTransferringBucket = isTransferringBucket,
                    onDropBucket = { dropWaterBucket() },
                    isPushingWheelbarrow = isPushingWheelbarrow,
                    carriedLogsCount = carriedLogsCount,
                    canDropWheelbarrow = !isParkingWheelbarrow && !isHandlingCartCargo,
                    onDropWheelbarrow = { dropWheelbarrowInFront() },
                    isRidingHorse = ridingHorsePetId != null && chat != null,
                    onDismountHorse = {
                        val activeChat = chat ?: return@GardenCarryStatusPillsHost
                        ridingHorsePetId = null
                        viewModel.setRidingHorseState(activeChat, effectiveSelfAvatar, false, currentUserName)
                        viewModel.showHint("Attan indin.")
                    }
                )
                // The mode strip is the only entrance/switcher for construction and decor.
                if ((isEditMenuOpen || isBuildMode || isEditMode) && !hasObjectSubmenu &&
                    !isApplyingPaintCinematic && buildToolMode != BuildToolMode.PAINT_WALL) {
                    GardenEditingModeStrip(
                        isBuildMode = isBuildMode,
                        isDecorMode = isEditMode,
                        catalogOpen = showEditAddCatalog,
                        onBuild = { if (!isBuildMode) setEditingWorkspace(build = true) },
                        onDecor = { if (!isEditMode) setEditingWorkspace(build = false) },
                        onCatalog = {
                            showEditAddCatalog = !showEditAddCatalog
                            if (!showEditAddCatalog) activeNatureTextureId = null
                            selectedTool = if (showEditAddCatalog) FarmTool.DECOR else FarmTool.HAND
                            selectedDecorId = null
                        },
                        onClose = { setEditingWorkspace(close = true) }
                    )
                }
                if (customizeSession != null) {
                    val activeSess = customizeSession!!
                    val occupiedStools = (activeSess as? CustomizeSession.Decor)
                        ?.takeIf { it.original.accessoryId == "kitchen_bar" }
                        ?.let { occupiedBarStoolIdsFor(it.original) }
                        ?: emptySet()
                    GardenCustomizeBarHost(
                        activeSession = activeSess,
                        allEditableWalls = allEditableWalls,
                        activeAxisLabel = activeCustomizeAxisLabel,
                        occupiedBarStoolIds = occupiedStools,
                        onBarHeightMeasured = { customizeBarHeightPx = it },
                        onUpdateDraftSpec = { nextSpec ->
                            val cur = customizeSession
                            val nextCur = when (cur) {
                                is CustomizeSession.Opening -> cur.copy(draftSpecRaw = nextSpec)
                                is CustomizeSession.Decor -> cur.copy(draftSpecRaw = nextSpec)
                                null -> null
                            }
                            if (nextCur != null) {
                                customizeSession = recomputeCustomizeFraming(nextCur)
                            }
                        },
                        onReset = { resetCustomize() },
                        onCancel = { cancelCustomize() },
                        onApply = { applyCustomize() }
                    )
                } else if (hasStructureSelection && chat != null) {
                    GardenStructureTransformHost(
                        chat = chat,
                        viewModel = viewModel,
                        audioManager = audioManager,
                        currentUserName = currentUserName,
                        allEditableWalls = allEditableWalls,
                        mergedDecorItems = mergedDecorItems,
                        plots = plots,
                        cameraYaw = cameraYaw,
                        selectedOpeningWallId = selectedOpeningWallId,
                        selectedOpeningOffset = selectedOpeningOffset,
                        selectedBuildingKind = selectedBuildingKind,
                        selectedRoofSpec = selectedRoofSpec,
                        selectedWallId = selectedWallId,
                        selectedFloorCell = selectedFloorCell,
                        selectedFloor = selectedFloor,
                        onSetOpeningOffset = { selectedOpeningOffset = it },
                        onSetRoofSpec = { selectedRoofSpec = it },
                        onSetBuildingKind = { selectedBuildingKind = it },
                        onClearSelectedWall = { selectedWallId = null },
                        onSetFloorCell = { selectedFloorCell = it },
                        onOpenOpeningCustomize = { wid, off -> openOpeningCustomize(wid, off) },
                        onMoveSelectedBuilding = { x, z -> moveSelectedBuilding(x, z) },
                        onClearStructureSelections = { clearStructureSelections() },
                        selectedHeightFloors = selectedHeightFloors,
                        onToggleHeightFloor = { fl ->
                            selectedHeightFloors = if (fl in selectedHeightFloors) {
                                if (selectedHeightFloors.size > 1) selectedHeightFloors - fl else selectedHeightFloors
                            } else {
                                selectedHeightFloors + fl
                            }
                        }
                    )
                } else if (isBuildMode && buildToolMode == BuildToolMode.PAINT_WALL && chat != null) {
                    val pendingChanges = diffWallFinishes(
                        baseColors = chat.roomWallColors,
                        draftColors = draftWallColors.toMap(),
                        baseStyles = chat.wallStylesData,
                        draftStyles = draftWallStyles.toMap()
                    )
                    val totalCost = wallPaintCost(pendingChanges)
                    WallPaintPreviewBar(
                        selectedPaintId = selectedPaintId,
                        changedWallCount = pendingChanges.size,
                        sparkleCost = totalCost,
                        currentSparkles = chat.gardenSparkles,
                        isApplyingCinematic = isApplyingPaintCinematic,
                        onSelectPaint = { selectedPaintId = it },
                        onCancel = {
                            if (!isApplyingPaintCinematic) {
                                draftWallColors.clear()
                                draftWallStyles.clear()
                                buildToolMode = BuildToolMode.WALL
                            }
                        },
                        onSave = {
                            val changesSnapshot = pendingChanges
                            if (changesSnapshot.isEmpty() || isApplyingPaintCinematic) return@WallPaintPreviewBar
                            val baseColorsSnap = chat.roomWallColors.toMap()
                            val baseStylesSnap = chat.wallStylesData.toMap()
                            preCinematicWallColors = baseColorsSnap
                            preCinematicWallStyles = baseStylesSnap
                            finishedCinematicWalls.clear()
                            isApplyingPaintCinematic = true
                            val saved = viewModel.commitWallPaintDraft(
                                chat = chat,
                                draftColors = draftWallColors.toMap(),
                                draftStyles = draftWallStyles.toMap(),
                                changes = changesSnapshot,
                                actorName = currentUserName
                            )
                            if (!saved) {
                                isApplyingPaintCinematic = false
                                preCinematicWallColors = emptyMap()
                                preCinematicWallStyles = emptyMap()
                            } else {
                                paintCinematicJob?.cancel()
                                paintCinematicJob = scope.launch {
                                    val savedFocusX = selfTargetX
                                    val savedFocusZ = selfTargetZ
                                    val savedAction = selfAction
                                    val savedYaw = selfFacingYawDeg
                                    val savedCamYaw = cameraYaw
                                    val allWallsNow = allEditableWalls
                                    for (ch in changesSnapshot) {
                                        val w = allWallsNow.firstOrNull { it.id == ch.wallId }
                                        if (w != null) {
                                            val midX = (w.x0 + w.x1) * 0.5f
                                            val midZ = (w.z0 + w.z1) * 0.5f
                                            val dx = w.x1 - w.x0
                                            val dz = w.z1 - w.z0
                                            val len = kotlin.math.hypot(dx, dz).coerceAtLeast(0.01f)
                                            val nx = -dz / len
                                            val nz = dx / len
                                            val houseCenterX = Farm3DWorld.HOUSE_MIN_X + (Farm3DWorld.HOUSE_MAX_X - Farm3DWorld.HOUSE_MIN_X) * 0.5f + chat.houseOffsetX.toFloat()
                                            val houseCenterZ = Farm3DWorld.HOUSE_MIN_Z + (Farm3DWorld.HOUSE_MAX_Z - Farm3DWorld.HOUSE_MIN_Z) * 0.5f + chat.houseOffsetZ.toFloat()
                                            val dot = (houseCenterX - midX) * nx + (houseCenterZ - midZ) * nz
                                            val fnx = if (dot >= 0f) nx else -nx
                                            val fnz = if (dot >= 0f) nz else -nz
                                            selfTargetX = midX + fnx * 0.85f
                                            selfTargetZ = midZ + fnz * 0.85f
                                            selfFacingYawDeg = Math.toDegrees(kotlin.math.atan2(-fnx.toDouble(), -fnz.toDouble())).toFloat()
                                            selfAction = if (ch.isWoodPanel) "hammer_wall" else "paint_roller"
                                            selfActionTick++
                                            cameraFocus = Triple(midX, midZ, 1.55f)
                                            cameraFocusTick++
                                            cameraYaw = Math.toDegrees(kotlin.math.atan2(fnx.toDouble(), fnz.toDouble())).toFloat()
                                            paintSweepWallId = ch.wallId
                                            paintSweepColorId = ch.newColorId
                                            paintSweepIsWood = ch.isWoodPanel
                                            val wallStart = System.currentTimeMillis()
                                            var lastHitBucket = -1
                                            while (true) {
                                                val p = ((System.currentTimeMillis() - wallStart).toFloat() / 2000f).coerceIn(0f, 1f)
                                                paintSweepProgress01 = p
                                                if (ch.isWoodPanel) {
                                                    val bucket = (p * 4f).toInt()
                                                    if (bucket > lastHitBucket && bucket < 4) {
                                                        lastHitBucket = bucket
                                                        audioManager.playRecorded("hammer", 0.56f)
                                                    }
                                                }
                                                if (p >= 1f) break
                                                delay(32L)
                                            }
                                            finishedCinematicWalls[ch.wallId] = ch.newColorId to ch.newStyle
                                        }
                                    }
                                    paintSweepWallId = null
                                    paintSweepProgress01 = 0f
                                    selfTargetX = savedFocusX
                                    selfTargetZ = savedFocusZ
                                    selfFacingYawDeg = savedYaw
                                    selfAction = savedAction
                                    selfActionTick++
                                    cameraYaw = savedCamYaw
                                    draftWallColors.clear()
                                    draftWallStyles.clear()
                                    finishedCinematicWalls.clear()
                                    preCinematicWallColors = emptyMap()
                                    preCinematicWallStyles = emptyMap()
                                    isApplyingPaintCinematic = false
                                    buildToolMode = BuildToolMode.WALL
                                    paintCinematicJob = null
                                }
                            }
                        }
                    )
                } else if (isBuildMode && (showBuildAddBar || buildToolMode != BuildToolMode.NONE) && chat != null) {
                    BuildToolsOverlayBar(
                        activeMode = buildToolMode,
                        selectedFloorStyle = selectedFloorStyleId,
                        warningText = buildWarningText,
                        onSelectMode = {
                            clearStructureSelections()
                            if (buildToolMode == BuildToolMode.STAIRS && it != BuildToolMode.STAIRS) {
                                selectedTool = FarmTool.HAND
                            }
                            buildToolMode = it; buildWarningText = null
                            if (it in listOf(BuildToolMode.ROOF, BuildToolMode.HIP_ROOF, BuildToolMode.FLAT_ROOF, BuildToolMode.REMOVE_ROOF)) {
                                lastLocalRoofChangeMs = System.currentTimeMillis()
                                roofMode = "closed"
                                showRoofPreview = true
                            } else if (it in listOf(BuildToolMode.FLOOR, BuildToolMode.REMOVE_FLOOR, BuildToolMode.SECOND_FLOOR)) {
                                lastLocalRoofChangeMs = System.currentTimeMillis()
                                roofMode = "cutaway"
                                showRoofPreview = false
                                if (selectedFloor == 1) floor1RoofMode = "cutaway"
                            } else if (it == BuildToolMode.PAINT_WALL) {
                                lastLocalRoofChangeMs = System.currentTimeMillis()
                                roofMode = "cutaway"
                                showRoofPreview = false
                                if (selectedFloor == 1) floor1RoofMode = "cutaway"
                            }
                        },
                        onSelectFloorStyle = { selectedFloorStyleId = it },
                        onDemolishLast = { viewModel.undoLastEdit(); clearStructureSelections() },
                        isWallAddEnabled = isWallAddEnabled,
                        onToggleWallAdd = { isWallAddEnabled = it },
                        onQuickAddSecondFloor = {
                            val activeChat = chat ?: return@BuildToolsOverlayBar
                            val hox = activeChat.houseOffsetX.toFloat()
                            val hoz = activeChat.houseOffsetZ.toFloat()
                            val cx = (Farm3DWorld.HOUSE_MIN_X + Farm3DWorld.HOUSE_MAX_X) * 0.5f + hox
                            val cz = (Farm3DWorld.HOUSE_MIN_Z + Farm3DWorld.HOUSE_MAX_Z) * 0.5f + hoz
                            viewModel.placeSecondFloorSlab(
                                activeChat, cx, cz, selectedFloorStyleId, currentUserName,
                                onCommitted = {
                                    audioManager.playRecorded("hammer", 0.68f)
                                    selectedFloor = 2
                                    showRoofPreview = false
                                    lastLocalRoofChangeMs = System.currentTimeMillis()
                                    roofMode = "cutaway"
                                    viewModel.setRoofMode("cutaway")
                                }
                            )
                        },
                        selectedStairPropId = selectedStairPropId,
                        onSelectStairProp = { stairId ->
                            clearStructureSelections()
                            selectedStairPropId = stairId
                            selectedPropId = stairId
                            buildToolMode = BuildToolMode.STAIRS
                            buildWarningText = null
                            audioManager.play(FarmSfx.UI_TICK, view, FarmHaptic.TICK)
                        },
                        selectedOpeningStyle = selectedOpeningStyle,
                        onSelectOpeningStyle = { styleId ->
                            selectedOpeningStyle = com.example.data.model.OpeningStyleCatalog.validStyleId(
                                if (buildToolMode == BuildToolMode.ADD_WINDOW) "window" else "door",
                                styleId
                            )
                            audioManager.play(FarmSfx.UI_TICK, view, FarmHaptic.TICK)
                        },
                        selectedRoofDetailLevel = selectedRoofDetailLevel,
                        onSelectRoofDetailLevel = { level ->
                            selectedRoofDetailLevel = level.coerceIn(1, 3)
                            audioManager.play(FarmSfx.UI_TICK, view, FarmHaptic.TICK)
                        }
                    )
                } else if (selectedDecor != null && chat != null) {
                    SimsDecorTransformBar(
                        decor = selectedDecor,
                        sparkles = chat.gardenSparkles,
                        onSetRotationDeg = { deg ->
                            if (isWallMountedDecor(selectedDecor.accessoryId)) viewModel.showHint("Duvar dekorunun yönü duvar tarafından belirlenir.")
                            else commitDecorTransform(selectedDecor.copy(rotationDeg = deg))
                        },
                        onScaleDelta = { delta ->
                            commitDecorTransform(selectedDecor.copy(scale = (selectedDecor.scale + delta).coerceIn(0.5, 2.0)))
                        },
                        onNudge = { right, back ->
                            if (isWallMountedDecor(selectedDecor.accessoryId)) {
                                val mount = resolveWallDecor(selectedDecor,allAnchorWalls)?.let { WallMount.decode(it.wallMount) }
                                val wall = allAnchorWalls.firstOrNull { it.id == mount?.wallId }
                                if (mount != null && wall != null) {
                                    val dx = wall.x1-wall.x0; val dz = wall.z1-wall.z0
                                    val yaw = Math.toRadians(cameraYaw.toDouble())
                                    val direction = if (dx*kotlin.math.cos(yaw)-dz*kotlin.math.sin(yaw) >= 0) 1f else -1f
                                    attachDecor(selectedDecor,wall,mount.offset+right*.15f*direction/kotlin.math.hypot(dx,dz),mount.side,mount.bottom-back*.15f)?.let {
                                        commitDecorTransform(it,showMovedHint=true)
                                    }
                                }
                                return@SimsDecorTransformBar
                            }
                            val (dx,dz) = cameraRelativeStep(right,back,cameraYaw)
                            val wx = Farm3DWorld.normToWorldX(selectedDecor.posX)+dx*0.5f
                            val wz = Farm3DWorld.normToWorldZ(selectedDecor.posY)+dz*0.5f
                            val slot = Farm3DWorld.plotIndexAt(wx,wz)
                            if (selectedDecor.accessoryId != "sprinkler" && plots.any { it.slotIndex.toInt() == slot && it.soilState != "grass" }) {
                                viewModel.showHint("Ekili tarla üzerine taşınamaz.")
                                return@SimsDecorTransformBar
                            }
                            commitDecorTransform(selectedDecor.copy(posX = if(selectedDecor.accessoryId=="wheelbarrow") Farm3DWorld.wheelbarrowWorldToNormX(wx) else Farm3DWorld.worldToNormX(wx),
                                posY=Farm3DWorld.worldToNormY(wz)),showMovedHint=true)
                        },
                        onUpgrade = {
                            if (selectedDecor.id.startsWith("std_")) {
                                val nextLvl = (selectedDecor.level + 1L).coerceAtMost(3L)
                                commitDecorTransform(selectedDecor.copy(level = nextLvl))
                                viewModel.showHint("Sv.$nextLvl olarak kaydedildi!")
                            } else {
                                viewModel.upgradeDecor(chat, selectedDecor, currentUserName)
                            }
                        },
                        onHarvestTree = {
                            if (!selectedDecor.id.startsWith("std_")) {
                                viewModel.harvestTree(chat, selectedDecor, currentUserName)
                            } else {
                                viewModel.showHint("Taze meyveler toplandı!")
                            }
                        },
                        onDelete = { decorToDelete = selectedDecor },
                        onDone = { selectedDecorId = null },
                        onCustomize = { openDecorCustomize(selectedDecor) },
                        stairMaxFloor = Farm3DWorld.builtFloorCount(
                            chat.houseFloorsData,
                            chat.houseWallsData,
                            mergedDecorItems
                        ),
                        onSelectStairTargetFloor = { targetFl ->
                            viewModel.setStairTargetFloor(chat, selectedDecor, targetFl, currentUserName)
                        }
                    )
                } else if (showPaintBar && chat != null) {
                    val roomKey = if (activeRoomId in listOf("living", "bedroom", "kitchen", "bathroom", "hallway")) activeRoomId else "living"
                    val curWall = chat.roomWallColors[roomKey] ?: FarmLifeCatalog.defaultRoomWalls[roomKey] ?: "cream"
                    val curFloor = chat.roomFloorStyles[roomKey] ?: FarmLifeCatalog.defaultRoomFloors[roomKey] ?: "oak"
                    RoomStylePickerBar(
                        activeRoomId = roomKey,
                        currentWallId = curWall,
                        currentFloorId = curFloor,
                        onSelectRoom = { focusRoom(it) },
                        onPickWallColor = { wId -> viewModel.updateRoomStyle(chat, roomKey, wallColorId = wId) },
                        onPickFloorStyle = { fId -> viewModel.updateRoomStyle(chat, roomKey, floorStyleId = fId) },
                        onClose = { showPaintBar = false }
                    )
                } else if ((isEditMode && showEditAddCatalog) || selectedTool == FarmTool.DECOR) {
                    GardenDecorCatalogBarHost(
                        atlas = atlas,
                        farmLevel = farmLevel,
                        selectedPropId = selectedPropId,
                        unlockedOutfits = effectiveSelfAvatar.unlockedOutfits.toSet(),
                        onSelectProp = {
                            activeNatureTextureId = null
                            selectedPropId = it
                        },
                        onOpenWardrobe = { showWardrobeSheet = true },
                        onUnlockOutfit = { itemId ->
                            chat?.let { c -> viewModel.unlockWardrobeItem(c, effectiveSelfAvatar, itemId, currentUserName) }
                        },
                        selectedNatureTextureId = if (isEditMode) activeNatureTextureId else null,
                        onSelectNatureTexture = if (isEditMode) ({ activeNatureTextureId = it }) else null,
                        onClose = {
                            showEditAddCatalog = false
                            activeNatureTextureId = null
                            selectedTool = FarmTool.HAND
                        }
                    )
                }
                }
            }
        }
    }
    }

    // --- Dialogs & Sheets ---
    LaunchedEffect(chat?.id, serverDecorItems.size, allAnchorWalls.size) {
        val activeChat = chat ?: return@LaunchedEffect
        if (!orphanCurtainsCleaned && allAnchorWalls.isNotEmpty()) {
            orphanCurtainsCleaned = true
            viewModel.cleanupOrphanCurtains(activeChat, serverDecorItems, allAnchorWalls)
        }
    }
    val floorToConfirmDelete = pendingFloorDelete
    if (floorToConfirmDelete != null && chat != null) {
        val impact = remember(chat.houseFloorsData, chat.houseWallsData, chat.houseRoofsData, mergedDecorItems, floorToConfirmDelete) {
            floorDeleteImpact(chat, mergedDecorItems, floorToConfirmDelete)
        }
        AlertDialog(
            onDismissRequest = { pendingFloorDelete = null },
            title = { Text("$floorToConfirmDelete. Katı Sil") },
            text = {
                Text(
                    buildString {
                        append("$floorToConfirmDelete. kat ve üzerindeki tüm içerikler silinsin mi?\n")
                        if (impact.wallCount > 0) append("• ${impact.wallCount} duvar\n")
                        if (impact.decorCount > 0) append("• ${impact.decorCount} eşya\n")
                        if (impact.tileCount > 0) append("• ${impact.tileCount} zemin karosu")
                    }.trim()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingFloorDelete = null
                        viewModel.deleteHouseFloor(chat, floorToConfirmDelete, mergedDecorItems, currentUserName)
                        selectedFloor = (floorToConfirmDelete - 1).coerceAtLeast(1)
                        showRoofPreview = false
                        clearStructureSelections()
                        selectedDecorId = null
                    }
                ) {
                    Text("Sil", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingFloorDelete = null }) { Text("Vazgeç") }
            }
        )
    }

    GardenScopedSection {
    GardenDialogsHost(
        chat = chat,
        viewModel = viewModel,
        atlas = atlas,
        audioManager = audioManager,
        view = view,
        context = context,
        scope = scope,
        preferences = preferences,
        graphicsQuality = graphicsQuality,
        graphicsFpsCap = userSettings.graphicsFpsCap,
        renderStatsProvider = captureRenderStats,
        avatarHairOverride = userSettings.avatarHairOverride,
        avatarBeardEnabled = userSettings.avatarBeardEnabled,
        avatarBodySize = userSettings.avatarBodySize,
        nowMs = nowMs,
        currentUserName = currentUserName,
        currentUid = currentUid,
        plots = plots,
        pets = pets,
        avatarsList = avatarsList,
        mergedDecorItems = mergedDecorItems,
        effectiveSelfAvatar = effectiveSelfAvatar,
        weather = weather,
        weatherTempC = weatherTempC,
        windSpeedKmh = windSpeedKmh,
        selfTargetX = selfTargetX,
        selfTargetZ = selfTargetZ,
        selfFacingLeft = selfFacingLeft,
        selfZone = selfZone,
        roofMode = roofMode,
        selectedAvatarId = selectedAvatarId,
        selectedRoutine = selectedRoutine,
        previewOffline = previewOffline,
        decorToDelete = decorToDelete,
        seedPickerSlot = seedPickerSlot,
        inspectorSlot = inspectorSlot,
        showAvatarSheet = showAvatarSheet,
        showSocialSheet = showSocialSheet,
        showPetsSheet = showPetsSheet,
        showKitchenSheet = showKitchenSheet,
        showWeatherSheet = showWeatherSheet,
        selectedPetIdForCare = selectedPetIdForCare,
        showWardrobeSheet = showWardrobeSheet,
        showGraphicsDialog = showGraphicsDialog,
        handsFree = { handsFree() },
        onDismissDelete = { decorToDelete = null },
        onConfirmDelete = { d ->
            decorToDelete = null
            selectedDecorId = null
            if (!d.id.startsWith("std_")) {
                viewModel.removeDecor(d, chat?.memberUids.orEmpty())
            } else {
                localDecorEdits.remove(d.id)
            }
        },
        onDismissSeedPicker = { seedPickerSlot = null },
        onDismissInspector = { inspectorSlot = null },
        onPickAvatar = { selectedAvatarId = it },
        onPickRoutine = { selectedRoutine = it },
        onTogglePreview = { previewOffline = !previewOffline },
        onDismissAvatarSheet = { showAvatarSheet = false },
        onSetRoofMode = { next ->
            lastLocalRoofChangeMs = System.currentTimeMillis()
            roofMode = next
            if (selectedFloor == 1) floor1RoofMode = next
            if (next != "closed") showRoofPreview = false
            viewModel.setRoofMode(next)
        },
        onHandleFurnitureInteraction = { handleFurnitureInteraction(it) },
        onSendAvatarAction = { wx, wz, act, cont, zone, yaw, petId, em ->
            sendAvatarAction(
                wx, wz, act, continuous = cont, zone = zone,
                facingYawDeg = yaw, targetPetId = petId, emote = em
            )
        },
        onDismissSocialSheet = { showSocialSheet = false },
        onDismissPetsSheet = { showPetsSheet = false },
        onCookRecipe = { recipe ->
            val activeChat = chat ?: return@GardenDialogsHost
            if (!handsFree()) return@GardenDialogsHost
            val curLevel = FarmLifeCatalog.levelFromXp(activeChat.gardenXp).first
            if (curLevel < recipe.unlockLevel) {
                viewModel.showHint("Bu tarif için Çiftlik Sv. ${recipe.unlockLevel} gerekli.")
                return@GardenDialogsHost
            }
            if (activeChat.kitchenBarrelWater <= 0L) {
                viewModel.showHint("Mutfak su fıçısı boş! Kuyudan su kovası alıp fıçıyı doldur.")
                return@GardenDialogsHost
            }
            var sparkleFallbackCost = 0L
            val missingItems = mutableListOf<String>()
            for ((key, need) in recipe.ingredients) {
                val have = activeChat.gardenPantry[key] ?: 0L
                if (have < need) {
                    val deficit = need - have
                    if (recipe.id == "popcorn" || recipe.id == "lavender_tea") {
                        sparkleFallbackCost += deficit * 10L
                    } else {
                        missingItems.add(FarmLifeCatalog.ingredientLabel(key))
                    }
                }
            }
            if (missingItems.isNotEmpty()) {
                viewModel.showHint("Eksik malzeme: ${missingItems.joinToString(", ")}")
                return@GardenDialogsHost
            }
            if (sparkleFallbackCost > 0L && activeChat.gardenSparkles < sparkleFallbackCost) {
                viewModel.showHint("Tarladan malzeme yok; $sparkleFallbackCost Parıltı gerekli.")
                return@GardenDialogsHost
            }
            val counter = preferredKitchenCounterDecor(mergedDecorItems)
            val targetWx: Float
            val targetWz: Float
            val targetYaw: Float
            val counterWx: Float?
            val counterWz: Float?
            if (counter != null) {
                val cSpec = ModelCustomSpec.decode(counter.customSpec).clampedTo(ModelCustomizationCatalog.capabilityForDecor(counter.accessoryId))
                val stoveX = resolvedCounterStoveOffsetX(counter, cSpec)
                val candidate = Farm3DWorld.standingInteractionAnchor(counter, stoveX, halfDepth = 0.43f, clearance = 0.45f, yawOffsetDeg = 180f)
                val anchor = resolveDecorAnchor(counter, listOf(candidate)) ?: return@GardenDialogsHost
                targetWx = anchor.wx; targetWz = anchor.wz; targetYaw = anchor.yawDeg
                counterWx = Farm3DWorld.normToWorldX(counter.posX)
                counterWz = Farm3DWorld.normToWorldZ(counter.posY)
            } else {
                targetWx = 0.4f; targetWz = -4.4f; targetYaw = 180f
                counterWx = null; counterWz = null
            }
            showKitchenSheet = false
            focusRoom("kitchen")
            val prepStyle = FarmLifeCatalog.recipePrepStyle(recipe.id)
            val initialPrepAction = if (prepStyle == "pot_only") "prep_pot" else "prep_chop"
            walkAndRunAtArrival(targetWx, targetWz, initialPrepAction, true, "house", targetYaw, targetDecorIdOverride = counter?.id, targetWorldX = counterWx, targetWorldZ = counterWz) {
                prepJob?.cancel()
                activePrepLabel = recipe.name
                prepJob = scope.launch {
                    when (prepStyle) {
                        "pot_only" -> {
                            sendAvatarAction(targetWx, targetWz, "prep_pot", true, "house", facingYawDeg = targetYaw, cancelTasks = false, pendingDecorId = counter?.id)
                            delay(2500L)
                        }
                        "kettle_prep" -> {
                            sendAvatarAction(targetWx, targetWz, "prep_chop", true, "house", facingYawDeg = targetYaw, cancelTasks = false, pendingDecorId = counter?.id)
                            delay(1800L)
                            sendAvatarAction(targetWx, targetWz, "prep_pot", true, "house", facingYawDeg = targetYaw, cancelTasks = false, pendingDecorId = counter?.id)
                            delay(2200L)
                        }
                        else -> {
                            sendAvatarAction(targetWx, targetWz, "prep_chop", true, "house", facingYawDeg = targetYaw, cancelTasks = false, pendingDecorId = counter?.id)
                            delay(2600L)
                            sendAvatarAction(targetWx, targetWz, "prep_pot", true, "house", facingYawDeg = targetYaw, cancelTasks = false, pendingDecorId = counter?.id)
                            delay(2400L)
                        }
                    }
                    activePrepLabel = null
                    sendAvatarAction(targetWx, targetWz, "idle", true, "house", facingYawDeg = targetYaw, cancelTasks = false, pendingDecorId = counter?.id)
                    val liveChat = (viewModel.chatState.value as? UiState.Success)?.data ?: activeChat
                    val liveAv = avatarsList.firstOrNull { it.userId == currentUid } ?: effectiveSelfAvatar
                    viewModel.startCookingJob(liveChat, recipe, liveAv, currentUserName)
                    prepJob = null
                }
            }
        },
        onServeReadyMeal = { targetId ->
            val liveChat = (viewModel.chatState.value as? UiState.Success)?.data ?: chat ?: return@GardenDialogsHost
            val counter = preferredKitchenCounterDecor(mergedDecorItems) ?: return@GardenDialogsHost
            showKitchenSheet = false
            walkAndServeReadyMeal(counter, targetId, liveChat)
        },
        onDismissKitchenSheet = { showKitchenSheet = false },
        onRequestLocationPermission = { locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
        onDismissWeatherSheet = { showWeatherSheet = false },
        onDismissPetCare = { selectedPetIdForCare = null },
        onDismissWardrobe = { showWardrobeSheet = false },
        onDismissGraphicsDialog = { showGraphicsDialog = false }
    )

    if (showStoveSheet && chat != null) {
        val liveStoveChat = (viewModel.chatState.value as? UiState.Success)?.data ?: chat
        StoveActionDialog(
            chat = liveStoveChat,
            initialStep = stoveSheetStep,
            serveTargets = availableServeTargets(mergedDecorItems),
            onCook = { recipe ->
                val activeChat = (viewModel.chatState.value as? UiState.Success)?.data ?: liveStoveChat
                if (!handsFree()) return@StoveActionDialog
                val curLevel = FarmLifeCatalog.levelFromXp(activeChat.gardenXp).first
                if (curLevel < recipe.unlockLevel) {
                    viewModel.showHint("Bu tarif için Çiftlik Sv. ${recipe.unlockLevel} gerekli.")
                    return@StoveActionDialog
                }
                if (activeChat.kitchenBarrelWater <= 0L) {
                    viewModel.showHint("Mutfak su fıçısı boş! Kuyudan su kovası alıp fıçıyı doldur.")
                    return@StoveActionDialog
                }
                var sparkleFallbackCost = 0L
                val missingItems = mutableListOf<String>()
                for ((key, need) in recipe.ingredients) {
                    val have = activeChat.gardenPantry[key] ?: 0L
                    if (have < need) {
                        val deficit = need - have
                        if (recipe.id == "popcorn" || recipe.id == "lavender_tea") {
                            sparkleFallbackCost += deficit * 10L
                        } else {
                            missingItems.add(FarmLifeCatalog.ingredientLabel(key))
                        }
                    }
                }
                if (missingItems.isNotEmpty()) {
                    viewModel.showHint("Eksik malzeme: ${missingItems.joinToString(", ")}")
                    return@StoveActionDialog
                }
                if (sparkleFallbackCost > 0L && activeChat.gardenSparkles < sparkleFallbackCost) {
                    viewModel.showHint("Tarladan malzeme yok; $sparkleFallbackCost Parıltı gerekli.")
                    return@StoveActionDialog
                }
                val counter = preferredKitchenCounterDecor(mergedDecorItems)
                val targetWx: Float
                val targetWz: Float
                val targetYaw: Float
                val counterWx: Float?
                val counterWz: Float?
                if (counter != null) {
                    val cSpec = ModelCustomSpec.decode(counter.customSpec).clampedTo(ModelCustomizationCatalog.capabilityForDecor(counter.accessoryId))
                    val stoveX = resolvedCounterStoveOffsetX(counter, cSpec)
                    val candidate = Farm3DWorld.standingInteractionAnchor(counter, stoveX, halfDepth = 0.43f, clearance = 0.45f, yawOffsetDeg = 180f)
                    val anchor = resolveDecorAnchor(counter, listOf(candidate)) ?: return@StoveActionDialog
                    targetWx = anchor.wx; targetWz = anchor.wz; targetYaw = anchor.yawDeg
                    counterWx = Farm3DWorld.normToWorldX(counter.posX)
                    counterWz = Farm3DWorld.normToWorldZ(counter.posY)
                } else {
                    targetWx = 0.4f; targetWz = -4.4f; targetYaw = 180f
                    counterWx = null; counterWz = null
                }
                showStoveSheet = false
                focusRoom("kitchen")
                val prepStyle = FarmLifeCatalog.recipePrepStyle(recipe.id)
                val initialPrepAction = if (prepStyle == "pot_only") "prep_pot" else "prep_chop"
                walkAndRunAtArrival(targetWx, targetWz, initialPrepAction, true, "house", targetYaw, targetDecorIdOverride = counter?.id, targetWorldX = counterWx, targetWorldZ = counterWz) {
                    prepJob?.cancel()
                    activePrepLabel = recipe.name
                    prepJob = scope.launch {
                        when (prepStyle) {
                            "pot_only" -> {
                                sendAvatarAction(targetWx, targetWz, "prep_pot", true, "house", facingYawDeg = targetYaw, cancelTasks = false, pendingDecorId = counter?.id)
                                delay(2500L)
                            }
                            "kettle_prep" -> {
                                sendAvatarAction(targetWx, targetWz, "prep_chop", true, "house", facingYawDeg = targetYaw, cancelTasks = false, pendingDecorId = counter?.id)
                                delay(1800L)
                                sendAvatarAction(targetWx, targetWz, "prep_pot", true, "house", facingYawDeg = targetYaw, cancelTasks = false, pendingDecorId = counter?.id)
                                delay(2200L)
                            }
                            else -> {
                                sendAvatarAction(targetWx, targetWz, "prep_chop", true, "house", facingYawDeg = targetYaw, cancelTasks = false, pendingDecorId = counter?.id)
                                delay(2600L)
                                sendAvatarAction(targetWx, targetWz, "prep_pot", true, "house", facingYawDeg = targetYaw, cancelTasks = false, pendingDecorId = counter?.id)
                                delay(2400L)
                            }
                        }
                        activePrepLabel = null
                        sendAvatarAction(targetWx, targetWz, "idle", true, "house", facingYawDeg = targetYaw, cancelTasks = false, pendingDecorId = counter?.id)
                        val liveChat = (viewModel.chatState.value as? UiState.Success)?.data ?: activeChat
                        val liveAv = avatarsList.firstOrNull { it.userId == currentUid } ?: effectiveSelfAvatar
                        viewModel.startCookingJob(liveChat, recipe, liveAv, currentUserName)
                        prepJob = null
                    }
                }
            },
            onServe = { targetId ->
                val liveChat = (viewModel.chatState.value as? UiState.Success)?.data ?: liveStoveChat
                val counter = preferredKitchenCounterDecor(mergedDecorItems) ?: return@StoveActionDialog
                showStoveSheet = false
                walkAndServeReadyMeal(counter, targetId, liveChat)
            },
            onStir = {
                val counter = preferredKitchenCounterDecor(mergedDecorItems) ?: return@StoveActionDialog
                val wx = Farm3DWorld.normToWorldX(counter.posX)
                val wz = Farm3DWorld.normToWorldZ(counter.posY)
                handleBubbleAction("kitchen_stir", explicitTarget = AnchoredBubbleTarget.Decor(counter, wx, Farm3DWorld.floorYAt(wx, wz) + 1.55f, wz))
            },
            onEatCounter = {
                val counter = preferredKitchenCounterDecor(mergedDecorItems) ?: return@StoveActionDialog
                val wx = Farm3DWorld.normToWorldX(counter.posX)
                val wz = Farm3DWorld.normToWorldZ(counter.posY)
                handleBubbleAction("eat_kitchen_counter", explicitTarget = AnchoredBubbleTarget.Decor(counter, wx, Farm3DWorld.floorYAt(wx, wz) + 1.55f, wz))
            },
            onDismiss = { showStoveSheet = false }
        )
    }
    }
}

@Composable
private fun GardenScopedSection(content: @Composable () -> Unit) {
    content()
}

@Composable
private fun GardenTopHeaderHost(
    chat: ChatRoom?,
    showBackButton: Boolean,
    onBack: () -> Unit,
    farmLevel: Long,
    season: FarmSeason,
    weather: FarmWeather,
    windSpeedKmh: Float,
    weatherTempC: Double?,
    atmosphere: GardenAtmosphere,
    isDarkApp: Boolean,
    isTesterMode: Boolean,
    showTesterControls: Boolean,
    onToggleTesterControls: () -> Unit,
    onEnterTesterMode: (() -> Unit)?,
    onExitTesterMode: (() -> Unit)?,
    soundEnabled: Boolean,
    onToggleSound: () -> Unit,
    onOpenGraphics: () -> Unit,
    onOpenAvatarSheet: () -> Unit,
    onOpenWeatherSheet: () -> Unit
) {
    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showBackButton) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("garden_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                }
            }
            val weatherIcon = when (weather) {
                FarmWeather.STORM, FarmWeather.HEAVY_RAIN -> Icons.Rounded.Thunderstorm
                FarmWeather.RAIN -> Icons.Rounded.WaterDrop
                FarmWeather.WINDY -> Icons.Rounded.Air
                FarmWeather.CLOUDY -> Icons.Rounded.Cloud
                FarmWeather.SNOW -> Icons.Rounded.Spa
                else -> Icons.Rounded.WbSunny
            }
            val tempSuffix = weatherTempC?.let { " ${it.toInt()}°" } ?: ""
            Column(
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .sizeIn(minHeight = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenWeatherSheet)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                    .testTag("header_weather_btn")
            ) {
                Text(
                    text = chat?.title ?: "Ortak Yaşam Alanı 3D",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = weatherIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "Sv.$farmLevel · ${season.label} · ${FarmWeather.displayLabel(weather, windSpeedKmh.toDouble())}$tempSuffix · ${atmosphere.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Surface(
                color = (if (isDarkApp) SparkleGoldDark else SparkleGoldLight).copy(alpha = 0.2f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.padding(end = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = "Parıltı",
                        tint = if (isDarkApp) SparkleGoldDark else SparkleGoldLight,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "${chat?.gardenSparkles ?: 40}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            if (isTesterMode) {
                FilterChip(
                    selected = showTesterControls,
                    onClick = onToggleTesterControls,
                    label = { Text("TEST", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Science,
                            contentDescription = "Test kontrolleri",
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .testTag("tester_controls_toggle")
                )
                if (onExitTesterMode != null) {
                    IconButton(
                        onClick = onExitTesterMode,
                        modifier = Modifier.testTag("tester_exit_to_login_btn")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Login,
                            contentDescription = "Google ile giriş yap"
                        )
                    }
                }
            } else if (onEnterTesterMode != null) {
                FilterChip(
                    selected = false,
                    onClick = onEnterTesterMode,
                    label = { Text("Test Bahçesi", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Science,
                            contentDescription = "Test Bahçesi aç",
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .testTag("open_tester_garden_btn")
                )
            }
            var settingsOpen by remember { mutableStateOf(false) }
            Box {
                IconButton(onClick = { settingsOpen = true }, modifier = Modifier.testTag("garden_settings_btn")) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Ayarlar")
                }
                DropdownMenu(expanded = settingsOpen, onDismissRequest = { settingsOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(if (soundEnabled) "Sesi kapat" else "Sesi aç") },
                        leadingIcon = { Icon(if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff, contentDescription = null) },
                        onClick = { onToggleSound() },
                        modifier = Modifier.testTag("garden_sound_toggle")
                    )
                    DropdownMenuItem(
                        text = { Text("Grafik kalitesi") },
                        leadingIcon = { Icon(Icons.Rounded.Speed, contentDescription = null) },
                        onClick = { settingsOpen = false; onOpenGraphics() },
                        modifier = Modifier.testTag("garden_graphics_btn")
                    )
                }
            }
            IconButton(onClick = onOpenAvatarSheet, modifier = Modifier.testTag("avatar_picker_btn")) {
                Icon(Icons.Rounded.Person, contentDescription = "Avatar & Rutin")
            }
        }
    }
}

@Composable
private fun GardenTesterControlsHost(
    visible: Boolean,
    season: FarmSeason,
    weather: FarmWeather,
    windSpeedKmh: Float,
    testerPhaseOverride: DayPhase?,
    atmosphere: GardenAtmosphere,
    onPickSeason: (FarmSeason) -> Unit,
    onPickWeather: (String) -> Unit,
    onToggleStrongWind: (Boolean) -> Unit,
    onPickPhase: (DayPhase) -> Unit,
    onExitTesterMode: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    androidx.compose.animation.AnimatedVisibility(
        visible = visible,
        enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
        exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut(),
        modifier = modifier
    ) {
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.94f),
            tonalElevation = 3.dp,
            shadowElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        Text(
                            text = "Mevsim",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(end = 2.dp)
                        )
                    }
                    items(FarmSeason.entries, key = { "season_${it.id}" }) { s ->
                        CompactOptionPill(
                            label = s.label,
                            selected = season == s,
                            fontSize = 12.sp,
                            testTag = "tester_season_${s.id}",
                            onClick = { onPickSeason(s) }
                        )
                    }
                    item {
                        Text(
                            text = "Hava",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(start = 4.dp, end = 2.dp)
                        )
                    }
                    items(FarmWeather.entries, key = { "weather_${it.id}" }) { w ->
                        CompactOptionPill(
                            label = w.label,
                            selected = weather == w,
                            fontSize = 12.sp,
                            testTag = "tester_weather_${w.id}",
                            onClick = { onPickWeather(w.id) }
                        )
                    }
                    item {
                        val strongWindOn = FarmWeather.isStrongWind(windSpeedKmh.toDouble())
                        CompactOptionPill(
                            label = "+Rüzgâr",
                            selected = strongWindOn,
                            icon = Icons.Rounded.Air,
                            fontSize = 12.sp,
                            testTag = "tester_wind_toggle",
                            onClick = { onToggleStrongWind(!strongWindOn) }
                        )
                    }
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        Text(
                            text = "Zaman",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(end = 2.dp)
                        )
                    }
                    items(DayPhase.entries, key = { "phase_${it.name}" }) { phase ->
                        CompactOptionPill(
                            label = phase.label,
                            selected = testerPhaseOverride == phase || (testerPhaseOverride == null && atmosphere.phase == phase),
                            fontSize = 12.sp,
                            testTag = "tester_phase_${phase.name.lowercase()}",
                            onClick = { onPickPhase(phase) }
                        )
                    }
                    if (onExitTesterMode != null) {
                        item {
                            CompactOptionPill(
                                label = "Giriş Yap",
                                selected = false,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                testTag = "tester_strip_login_btn",
                                onClick = onExitTesterMode
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GardenTopBannersHost(
    gardenMessage: String?,
    readyMealNotification: String?,
    onDismissReadyMeal: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        androidx.compose.animation.AnimatedVisibility(
            visible = gardenMessage != null,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.padding(top = 10.dp, start = 16.dp, end = 64.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.92f),
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 6.dp
            ) {
                Text(
                    text = gardenMessage.orEmpty(),
                    color = MaterialTheme.colorScheme.inverseOnSurface,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                )
            }
        }
        androidx.compose.animation.AnimatedVisibility(
            visible = readyMealNotification != null,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.padding(top = 8.dp, start = 16.dp, end = 64.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 8.dp,
                modifier = Modifier.clickable { onDismissReadyMeal() }
            ) {
                Text(
                    text = "${readyMealNotification.orEmpty()} (Kapat)",
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                )
            }
        }
    }
}

@Composable
private fun GardenCarryStatusPillsHost(
    activePrepLabel: String?,
    effectiveBucketCharges: Long,
    isTransferringBucket: Boolean,
    onDropBucket: () -> Unit,
    isPushingWheelbarrow: Boolean,
    carriedLogsCount: Int,
    canDropWheelbarrow: Boolean,
    onDropWheelbarrow: () -> Unit,
    isRidingHorse: Boolean,
    onDismountHorse: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        if (activePrepLabel != null) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .testTag("kitchen_prep_pill")
            ) {
                Text(
                    "Hazırlanıyor: $activePrepLabel",
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }
        if (effectiveBucketCharges > 0L) {
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp)) {
                    Text("Su kovası: $effectiveBucketCharges/5")
                    TextButton(enabled = !isTransferringBucket, onClick = onDropBucket) { Text("Bırak") }
                }
            }
        }
        if (isPushingWheelbarrow) {
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 6.dp,
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 2.dp, bottom = 2.dp)
                ) {
                    Text(
                        "El Arabası: $carriedLogsCount/8 odun",
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(
                        onClick = onDropWheelbarrow,
                        enabled = canDropWheelbarrow,
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("drop_wheelbarrow_btn")
                    ) {
                        Text("Bırak", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        if (isRidingHorse) {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .padding(bottom = 10.dp)
                    .sizeIn(minHeight = 48.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onDismountHorse)
                    .testTag("dismount_horse_btn")
            ) {
                Text(
                    "Attan İn",
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun GardenCustomizeBarHost(
    activeSession: CustomizeSession,
    allEditableWalls: List<com.example.data.model.HouseWallSegment>,
    activeAxisLabel: String?,
    occupiedBarStoolIds: Set<String> = emptySet(),
    onBarHeightMeasured: (Int) -> Unit,
    onUpdateDraftSpec: (String) -> Unit,
    onReset: () -> Unit,
    onCancel: () -> Unit,
    onApply: () -> Unit
) {
    val specDecoded = ModelCustomSpec.decode(activeSession.draftSpecRaw)
    val openingWall = (activeSession as? CustomizeSession.Opening)?.let { opSess ->
        allEditableWalls.firstOrNull { it.id == opSess.wallId }
    }
    val openingApplied = (activeSession as? CustomizeSession.Opening)?.let { opSess ->
        val baseOpening = openingWall?.effectiveOpenings
            ?.minByOrNull { kotlin.math.abs(it.offset - opSess.openingOffset) }
            ?.copy(offset = opSess.draftOffset)
            ?: com.example.data.model.WallOpening(
                kind = opSess.openingKind,
                offset = opSess.draftOffset,
                sillHeight = opSess.initialSillHeight,
                customSpec = opSess.initialSpecRaw
            )
        ModelCustomizationCatalog.applyOpeningDraft(baseOpening, opSess.draftSpecRaw)
    }
    val openingPlacement = if (openingWall != null && openingApplied != null) {
        ModelCustomizationCatalog.resolvedOpeningPlacement(
            openingWall,
            openingApplied,
            com.example.ui.farm3d.wallBaseY(openingWall)
        )
    } else null
    val dimSummary = when (activeSession) {
        is CustomizeSession.Decor -> {
            val cap = ModelCustomizationCatalog.capabilityForDecor(activeSession.original.accessoryId)
            val dims = ModelCustomizationCatalog.resolvedDecorDimensions(
                activeSession.original.copy(customSpec = activeSession.draftSpecRaw, scale = activeSession.draftScale)
            )
            ModelCustomizationCatalog.formatDimensionSummary(dims, cap, specDecoded, activeSession.draftScale.toFloat())
        }
        is CustomizeSession.Opening -> {
            val appliedOpening = openingApplied!!
            val cap = ModelCustomizationCatalog.capabilityForOpening(
                activeSession.openingKind,
                ModelCustomizationCatalog.openingStyleIdFor(appliedOpening)
            )
            val appliedSpec = ModelCustomSpec.decode(appliedOpening.customSpec)
            val dims = ModelCustomizationCatalog.resolvedOpeningDimensions(appliedOpening, wallLength = openingWall?.wallLength)
            ModelCustomizationCatalog.formatDimensionSummary(dims, cap, appliedSpec)
        }
    }
    val canReset = when (activeSession) {
        is CustomizeSession.Decor -> !specDecoded.isDefault || kotlin.math.abs(activeSession.draftScale - 1.0) >= 0.01
        is CustomizeSession.Opening -> {
            val appliedSpec = ModelCustomSpec.decode(openingApplied!!.customSpec)
            val hasDefaultWindow = appliedSpec.windowSpec.hasDefaultAppearance
            val normalizedNoWid = appliedSpec.copy(windowSpec = appliedSpec.windowSpec.copy(stableId = ""))
            !normalizedNoWid.isDefault || !hasDefaultWindow
        }
    }
    val activeCap = when (activeSession) {
        is CustomizeSession.Decor -> ModelCustomizationCatalog.capabilityForDecor(activeSession.original.accessoryId)
        is CustomizeSession.Opening -> ModelCustomizationCatalog.capabilityForOpening(
            activeSession.openingKind,
            ModelCustomizationCatalog.openingStyleIdFor(openingApplied!!)
        )
    }
    val sessionKey = when (activeSession) {
        is CustomizeSession.Decor -> "d:${activeSession.original.id}"
        is CustomizeSession.Opening -> "o:${activeSession.wallId}:${activeSession.openingKind}:${activeSession.openingOffset}"
    }
    val hasEditableMaterials = com.example.data.model.MaterialFinishCatalog.editableRegionsFor(activeCap).isNotEmpty()
    val isWindowSession = activeSession is CustomizeSession.Opening && activeSession.openingKind == "window"
    val openingWallTopo = remember(allEditableWalls, openingWall?.id) {
        openingWall?.let { w ->
            com.example.ui.farm3d.FarmWallTopology.classifyFloor(
                walls = allEditableWalls,
                floor = w.floor,
                includeBaseHouseSeed = w.floor == 1 && allEditableWalls.none { it.id.startsWith("hw_") }
            )
        }
    }
    val isOpeningWallExterior = remember(openingWall, openingApplied?.offset, openingWallTopo) {
        if (openingWall == null) true
        else com.example.ui.farm3d.FarmWallTopology.isOpeningExterior(
            wall = openingWall,
            openingOffset = openingApplied?.offset ?: 0.5f,
            classification = openingWallTopo?.classificationFor(openingWall.id)
        )
    }
    var windowCustomizeTab by remember(sessionKey) { mutableStateOf(0) }
    var kitchenCustomizeTab by remember(sessionKey) { mutableStateOf(0) }
    var isPanelCollapsed by remember(sessionKey) { mutableStateOf(false) }
    var lastExpandedHeightPx by remember(sessionKey) { mutableIntStateOf(0) }
    val kitchenSessionKind = when ((activeSession as? CustomizeSession.Decor)?.original?.accessoryId) {
        "kitchen_counter" -> 1
        "kitchen_bar" -> 2
        else -> 0
    }
    val openingStyleActive = activeSession is CustomizeSession.Opening &&
        com.example.data.model.OpeningStyleCatalog.validStyleId(
            activeSession.openingKind,
            specDecoded.openingStyle
        ).isNotEmpty()
    val barExtraContent: (@Composable () -> Unit)? = when {
        activeSession is CustomizeSession.Opening -> {
            val winSess = activeSession
            {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OpeningStyleCustomizeControls(
                        kind = winSess.openingKind,
                        draftSpecRaw = winSess.draftSpecRaw,
                        onUpdateDraftSpec = onUpdateDraftSpec
                    )
                    if (openingStyleActive) {
                        Text(
                            if (winSess.openingKind == "window") {
                                "GLB pencere stili seçili. Panel ve malzeme ayarları için Klasik'e dön."
                            } else {
                                "GLB kapı stili seçili. Malzeme ayarları için Klasik'e dön."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (isWindowSession) {
                        if (hasEditableMaterials) {
                            CustomizeSectionTabs(
                                selectedTab = windowCustomizeTab,
                                onSelectTab = { windowCustomizeTab = it }
                            )
                        }
                        if (!hasEditableMaterials || windowCustomizeTab == 0) {
                            ModularWindowCustomizeControls(
                                draftSpecRaw = winSess.draftSpecRaw,
                                sillHeight = openingPlacement?.sillHeight ?: openingApplied?.sillHeight ?: winSess.initialSillHeight,
                                outerWidth = openingPlacement?.width ?: 1.24f,
                                isExteriorWall = isOpeningWallExterior,
                                onUpdateDraftSpec = onUpdateDraftSpec
                            )
                        } else {
                            ModelMaterialCustomizeControls(
                                capability = activeCap,
                                draftSpecRaw = winSess.draftSpecRaw,
                                sessionKey = sessionKey,
                                onUpdateDraftSpec = onUpdateDraftSpec
                            )
                        }
                    } else if (hasEditableMaterials) {
                        ModelMaterialCustomizeControls(
                            capability = activeCap,
                            draftSpecRaw = winSess.draftSpecRaw,
                            sessionKey = sessionKey,
                            onUpdateDraftSpec = onUpdateDraftSpec
                        )
                    }
                }
            }
        }
        kitchenSessionKind != 0 -> {
            val decSess = activeSession as CustomizeSession.Decor
            val isCounter = kitchenSessionKind == 1
            {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (hasEditableMaterials) {
                        CustomizeSectionTabs(
                            selectedTab = kitchenCustomizeTab,
                            onSelectTab = { kitchenCustomizeTab = it },
                            firstTabLabel = if (isCounter) "Cihazlar" else "Tabureler"
                        )
                    }
                    if (!hasEditableMaterials || kitchenCustomizeTab == 0) {
                        ModularKitchenCustomizeControls(
                            isCounter = isCounter,
                            draftSpecRaw = decSess.draftSpecRaw,
                            decorLevel = decSess.original.level.toInt(),
                            occupiedStoolIds = occupiedBarStoolIds,
                            sessionKey = sessionKey,
                            onUpdateDraftSpec = onUpdateDraftSpec
                        )
                    } else {
                        ModelMaterialCustomizeControls(
                            capability = activeCap,
                            draftSpecRaw = decSess.draftSpecRaw,
                            sessionKey = sessionKey,
                            onUpdateDraftSpec = onUpdateDraftSpec
                        )
                    }
                }
            }
        }
        hasEditableMaterials -> {
            {
                ModelMaterialCustomizeControls(
                    capability = activeCap,
                    draftSpecRaw = activeSession.draftSpecRaw,
                    sessionKey = sessionKey,
                    onUpdateDraftSpec = onUpdateDraftSpec
                )
            }
        }
        else -> null
    }
    LaunchedEffect(isPanelCollapsed, lastExpandedHeightPx) {
        onBarHeightMeasured(if (isPanelCollapsed) 0 else lastExpandedHeightPx)
    }
    CustomizeModeOverlayBar(
        modeTitle = activeSession.modeTitle,
        label = activeSession.label,
        dimensionText = dimSummary,
        activeAxisLabel = activeAxisLabel,
        hasChanges = activeSession.hasChanges,
        canReset = canReset,
        onReset = onReset,
        onCancel = onCancel,
        onApply = onApply,
        isCollapsed = isPanelCollapsed,
        onToggleCollapsed = { isPanelCollapsed = !isPanelCollapsed },
        modifier = Modifier.onSizeChanged {
            if (!isPanelCollapsed && it.height > 0) {
                lastExpandedHeightPx = it.height
                onBarHeightMeasured(it.height)
            }
        },
        extraContent = barExtraContent
    )
}

@Composable
private fun GardenStructureTransformHost(
    chat: ChatRoom,
    viewModel: GardenViewModel,
    audioManager: FarmAudioManager,
    currentUserName: String,
    allEditableWalls: List<com.example.data.model.HouseWallSegment>,
    mergedDecorItems: List<GardenDecor>,
    plots: List<GardenPlot>,
    cameraYaw: Float,
    selectedOpeningWallId: String?,
    selectedOpeningOffset: Float?,
    selectedBuildingKind: String?,
    selectedRoofSpec: com.example.data.model.CustomRoofSpec?,
    selectedWallId: String?,
    selectedFloorCell: Pair<Int, Int>?,
    selectedFloor: Int = 1,
    onSetOpeningOffset: (Float?) -> Unit,
    onSetRoofSpec: (com.example.data.model.CustomRoofSpec?) -> Unit,
    onSetBuildingKind: (String?) -> Unit,
    onClearSelectedWall: () -> Unit,
    onSetFloorCell: (Pair<Int, Int>?) -> Unit,
    onOpenOpeningCustomize: (String, Float) -> Unit,
    onMoveSelectedBuilding: (Float, Float) -> Unit,
    onClearStructureSelections: () -> Unit,
    selectedHeightFloors: Set<Int> = setOf(1),
    onToggleHeightFloor: (Int) -> Unit = {}
) {
    when {
        selectedOpeningWallId != null -> {
            val wid = selectedOpeningWallId
            val wallSeg = allEditableWalls.firstOrNull { it.id == wid }
            val selectedOp = wallSeg?.effectiveOpenings?.minByOrNull { kotlin.math.abs(it.offset - (selectedOpeningOffset ?: 0.5f)) }
            val openingName = if (selectedOp?.kind == "door") "Kapı" else "Pencere"
            StructureEditTransformBar(
                title = "$openingName Konumu",
                subtitle = "Basılı tutup duvar üzerinde sürükle. Pencereler yukarı/aşağı taşınabilir.",
                canSlideOpening = selectedOp != null,
                canCycleOpening = false,
                canNudge = selectedOp?.kind == "window",
                onCustomize = if (selectedOp != null) ({ onOpenOpeningCustomize(wid, selectedOp.offset) }) else null,
                onNudge = { right, back ->
                    val offset = selectedOpeningOffset
                    if (offset != null && selectedOp != null) {
                        viewModel.transferWallOpeningToWall(chat, wid, wid, offset + right * .06f, offset, targetSill = selectedOp.sillHeight - back * .15f) { saved ->
                            onSetOpeningOffset(saved)
                        }
                    }
                },
                canDelete = true,
                onDelete = { selectedOpeningOffset?.let { viewModel.removeWallOpeningAt(chat, wid, it) }; onClearStructureSelections() },
                onSlideDelta = { d ->
                    viewModel.slideWallOpening(chat, wid, d, selectedOpeningOffset) { saved ->
                        if (selectedOpeningWallId == wid) onSetOpeningOffset(saved)
                    }
                },
                onCycleOpening = {
                    viewModel.cycleWallOpeningById(chat, wid) { label ->
                        when (label) {
                            "pencere" -> audioManager.playRecorded("window", 0.58f)
                            "kapı" -> audioManager.playRecorded("door", 0.58f)
                        }
                    }
                },
                onDone = onClearStructureSelections
            )
        }
        selectedBuildingKind != null -> {
            val isRoom = selectedBuildingKind.startsWith("room:")
            val isBarn = selectedBuildingKind == "barn"
            val clusterIds = when {
                selectedBuildingKind == "house" -> allEditableWalls.filter { it.id.startsWith("hw_") }.map { it.id }.toSet()
                selectedBuildingKind.startsWith("room:") -> com.example.ui.farm3d.FarmWallGeometry.findRoomWallIds(allEditableWalls, selectedBuildingKind.removePrefix("room:"))
                selectedBuildingKind.startsWith("cluster:") -> Farm3DWorld.findConnectedWallClusterIds(allEditableWalls, selectedBuildingKind.removePrefix("cluster:"))
                else -> emptySet()
            }
            val availFloors = allEditableWalls.filter { it.id in clusterIds }.map { it.floor.coerceIn(1, 2) }.distinct().sorted()
            val activeFloorsForHeight = selectedHeightFloors.filter { it in availFloors }.toSet().ifEmpty { availFloors.take(1).toSet() }
            val refWalls = allEditableWalls.filter { it.id in clusterIds && it.floor.coerceIn(1, 2) in activeFloorsForHeight }
            val refHeight = Farm3DWorld.storyHeightFromWalls(refWalls, com.example.data.model.WallOpeningGeometry.WALL_HEIGHT)
            val bName = when {
                selectedBuildingKind == "house" -> "Ana Ev (Bütün Bina)"
                isBarn -> "Ahır (Bütün Yapı)"
                isRoom -> "Oda Seçili"
                else -> "Bina Seçili"
            }
            StructureEditTransformBar(
                title = bName,
                subtitle = if (isRoom) "Odayı dekorlarıyla birlikte taşı veya sil." else "Taşı, sil veya kat seçip duvar boyunu ayarla.",
                canNudge = true,
                canDelete = !isBarn && selectedBuildingKind != "house",
                deleteLabel = if (isRoom) "Odayı Sil" else "Binayı Sil",
                availableFloors = if (isBarn || isRoom) emptyList() else availFloors,
                selectedHeightFloors = activeFloorsForHeight,
                canAdjustWallHeight = !isBarn && !isRoom && availFloors.isNotEmpty(),
                wallHeightLabel = "${"%.1f".format(refHeight)} m",
                onToggleHeightFloor = onToggleHeightFloor,
                onWallHeightDelta = { delta ->
                    viewModel.setBuildingFloorWallsHeight(chat, clusterIds, activeFloorsForHeight, refHeight + delta)
                },
                onNudge = { dx, dz -> val (x, z) = cameraRelativeStep(dx, dz, cameraYaw); onMoveSelectedBuilding(x, z) },
                onDelete = {
                    viewModel.deleteBuildingOrRoomCluster(chat, clusterIds, mergedDecorItems, isRoom = isRoom)
                    onClearStructureSelections()
                },
                onDone = onClearStructureSelections
            )
        }
        selectedRoofSpec != null -> {
            val rf = selectedRoofSpec
            val roofEdges = remember(rf) {
                com.example.ui.farm3d.FarmRoofPolygon.computeContourEdges(rf)
            }
            StructureEditTransformBar(
                title = "Çatı Seçili",
                subtitle = "Tür/renk/detay seç, yeşil veranda kenarını uzat veya yön oklarıyla taşı.",
                canNudge = true,
                canDelete = true,
                roofStyleId = rf.style,
                roofColorId = rf.colorId,
                roofDetailLevel = rf.detailLevel,
                canAdjustRoofDetail = rf.isAutoContour,
                roofContourEdges = roofEdges,
                onSelectRoofStyle = { nextStyle ->
                    viewModel.setCustomRoofStyleAndColor(chat, rf.id, nextStyle, rf.colorId)?.let { onSetRoofSpec(it) }
                },
                onSelectRoofColor = { nextColor ->
                    viewModel.setCustomRoofStyleAndColor(chat, rf.id, rf.style, nextColor)?.let { onSetRoofSpec(it) }
                },
                onSelectRoofDetailLevel = { nextDetail ->
                    audioManager.playRecorded("hammer", 0.48f)
                    viewModel.updateCustomRoofDetailLevel(chat, rf.id, nextDetail)?.let { onSetRoofSpec(it) }
                },
                onExtendRoofEdge = { edge ->
                    audioManager.playRecorded("hammer", 0.56f)
                    viewModel.extendCustomRoofEdge(chat, rf.id, edge, 1.0f)?.let { onSetRoofSpec(it) }
                },
                onNudge = { right, back ->
                    val (dx, dz) = cameraRelativeStep(right, back, cameraYaw)
                    viewModel.moveCustomRoofBy(chat, rf.id, dx, dz)?.let { onSetRoofSpec(it) }
                },
                onDelete = {
                    viewModel.removeCustomRoofById(chat, rf.id)
                    onClearStructureSelections()
                },
                onDone = onClearStructureSelections
            )
        }
        selectedWallId != null -> {
            val wid = selectedWallId
            val seg = allEditableWalls.firstOrNull { it.id == wid }
            val isBarrier = seg?.isOutdoorBarrier == true
            val isGate = seg?.isFenceGate == true
            val isGateOpen = isGate && wid in chat.openGateIds
            val canStretchUp = seg != null && (isBarrier || !com.example.ui.farm3d.FarmWallGeometry.hasUpperFloorAbove(seg, chat.houseFloorsData, allEditableWalls))
            StructureEditTransformBar(
                title = when {
                    isGate -> "Çit Kapısı · ${if (isGateOpen) "Açık" else "Kapalı"}"
                    isBarrier && seg != null -> seg.barrierLabel
                    wid.startsWith("hw_") -> "Ev Duvarı"
                    else -> "Özel Duvar"
                },
                subtitle = when {
                    isGate && isGateOpen -> "Kapı açık: Hayvanlar dışarı çıkıp ekinlere ulaşabilir. Oklarla ayarla veya kapat."
                    isGate -> "Kapı kapalı: Hayvanlar çit içinde kalır. Oklarla uzat, taşı veya aç."
                    isBarrier -> "Tür seç, oklarla uzat/boyunu ayarla, taşı veya kaldır."
                    canStretchUp -> "Oklarla yatay/dikey uzat, taşı, sil veya 'Tüm Bina' seç."
                    else -> "Oklarla yatay uzat, taşı, sil veya 'Tüm Bina' seç."
                },
                canSlideOpening = !isBarrier && seg?.effectiveOpenings?.size == 1,
                canCycleOpening = !isBarrier,
                canNudge = true,
                canDelete = true,
                canExtendWall = seg != null,
                canAdjustWallHeight = canStretchUp,
                wallHeightLabel = seg?.let { "${"%.1f".format(it.height)} m" },
                onExtendWall = { end, delta ->
                    viewModel.resizeCustomWallEndpoint(chat, wid, end, delta, mergedDecorItems, plots)
                },
                onWallHeightDelta = { delta ->
                    if (seg != null) viewModel.setWallHeight(chat, wid, seg.height + delta)
                },
                canPromoteWholeBuilding = !isBarrier,
                barrierStyleId = if (isBarrier) seg?.style else null,
                onSelectBarrierStyle = { nextStyle ->
                    viewModel.setOutdoorBarrierStyle(chat, wid, nextStyle)
                },
                isFenceGate = isGate,
                isFenceGateOpen = isGateOpen,
                onToggleFenceGate = if (isGate) {
                    {
                        viewModel.toggleFenceGate(chat, wid, currentUserName)
                        audioManager.playRecorded("cabinet", 0.52f)
                    }
                } else null,
                onSlideDelta = { d -> viewModel.slideWallOpening(chat, wid, d) },
                onCycleOpening = {
                    viewModel.cycleWallOpeningById(chat, wid) { label ->
                        when (label) {
                            "pencere" -> audioManager.playRecorded("window", 0.58f)
                            "kapı" -> audioManager.playRecorded("door", 0.58f)
                        }
                    }
                },
                onNudge = { dx, dz -> val (x, z) = cameraRelativeStep(dx, dz, cameraYaw); viewModel.moveCustomWallBy(chat, wid, x, z, mergedDecorItems, plots) },
                onPromoteWholeBuilding = {
                    onSetBuildingKind(if (wid.startsWith("hw_")) "house" else "cluster:$wid")
                    onClearSelectedWall()
                },
                onDelete = {
                    if (mergedDecorItems.any { WallMount.decode(it.wallMount)?.wallId == wid }) {
                        viewModel.showHint("Önce bu duvara bağlı dekorları taşı veya kaldır.")
                    } else {
                        viewModel.demolishCustomWallById(chat, wid)
                        onClearStructureSelections()
                    }
                },
                onDone = onClearStructureSelections
            )
        }
        selectedFloorCell != null -> {
            val cell = selectedFloorCell
            StructureEditTransformBar(
                title = "Zemin Karosu (${cell.first}, ${cell.second})",
                subtitle = "Yön oklarıyla kaydır, hedef yere dokun veya kaldır.",
                canNudge = true,
                canDelete = true,
                onNudge = { right, back ->
                    val (dx, dz) = cameraRelativeStep(right, back, cameraYaw)
                    val toGx = cell.first + dx.toInt()
                    val toGz = cell.second + dz.toInt()
                    viewModel.moveFloorTileTo(chat, cell.first, cell.second, toGx, toGz, floor = selectedFloor)
                    onSetFloorCell(toGx to toGz)
                },
                onDelete = {
                    viewModel.removeFloorTile(chat, cell.first + 0.5f, cell.second + 0.5f, floor = selectedFloor)
                    onClearStructureSelections()
                },
                onDone = onClearStructureSelections
            )
        }
    }
}

@Composable
private fun GardenEditingModeStrip(
    isBuildMode: Boolean,
    isDecorMode: Boolean,
    catalogOpen: Boolean,
    onBuild: () -> Unit,
    onDecor: () -> Unit,
    onCatalog: () -> Unit,
    onClose: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        modifier = Modifier.fillMaxWidth().then(if (!isBuildMode && !catalogOpen) Modifier.navigationBarsPadding() else Modifier),
        tonalElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CompactOptionPill(label = "İnşa", selected = isBuildMode,
                icon = Icons.Rounded.Architecture, testTag = "dock_tool_inşa",
                modifier = Modifier.weight(1f).sizeIn(minHeight = 44.dp), onClick = onBuild)
            CompactOptionPill(label = "Dekor", selected = isDecorMode,
                icon = Icons.Rounded.Edit, testTag = "dock_tool_dekor",
                modifier = Modifier.weight(1f).sizeIn(minHeight = 44.dp), onClick = onDecor)
            if (isDecorMode) {
                CompactOptionPill(label = if (catalogOpen) "Katalog" else "Eşya Ekle",
                    selected = catalogOpen, icon = Icons.Rounded.Add,
                    testTag = "dock_tool_eşya ekle", modifier = Modifier.weight(1.3f).sizeIn(minHeight = 44.dp), onClick = onCatalog)
            }
            IconButton(onClick = onClose, modifier = Modifier.testTag(if (isBuildMode) "build_mode_close_btn" else "edit_workspace_close")) {
                Icon(Icons.Rounded.Close, contentDescription = "Düzenlemeyi kapat")
            }
        }
    }
}

@Composable
private fun GardenDecorCatalogBarHost(
    atlas: FarmSpriteAtlas?,
    farmLevel: Long,
    selectedPropId: String,
    unlockedOutfits: Set<String>,
    onSelectProp: (String) -> Unit,
    onOpenWardrobe: () -> Unit,
    onUnlockOutfit: (String) -> Unit,
    selectedNatureTextureId: String? = null,
    onSelectNatureTexture: ((String?) -> Unit)? = null,
    onClose: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        tonalElevation = 5.dp,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 1.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    if (selectedNatureTextureId != null) "Doğa Dokuları" else "Eşya & Dekor Ekle",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("edit_add_close_btn")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                }
            }
            if (selectedNatureTextureId != null) {
                val hintText = if (selectedNatureTextureId == com.example.data.model.REMOVED_FLOOR_STYLE) {
                    "Doğal çime döndürmek istediğin zemin karesine dokun."
                } else {
                    val label = FarmLifeCatalog.floorStyleById(selectedNatureTextureId).label
                    "$label seçili · Uygulamak için bahçe veya avlu zeminine dokun."
                }
                Text(
                    text = hintText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                )
            }
            IsometricDecorCatalogStrip(
                atlas = atlas,
                farmLevel = farmLevel,
                selectedPropId = selectedPropId,
                onSelect = onSelectProp,
                unlockedOutfits = unlockedOutfits,
                onOpenWardrobe = onOpenWardrobe,
                onUnlockOutfitFromShop = onUnlockOutfit,
                selectedNatureTextureId = selectedNatureTextureId,
                onSelectNatureTexture = onSelectNatureTexture
            )
        }
    }
}

@Composable
private fun GardenDialogsHost(
    chat: ChatRoom?,
    viewModel: GardenViewModel,
    atlas: FarmSpriteAtlas?,
    audioManager: FarmAudioManager,
    view: android.view.View,
    context: android.content.Context,
    scope: kotlinx.coroutines.CoroutineScope,
    preferences: com.example.data.local.AvluPreferences,
    graphicsQuality: com.example.data.model.GraphicsQuality,
    graphicsFpsCap: Int = 0,
    renderStatsProvider: (() -> com.example.ui.farm3d.Farm3DRenderStats)? = null,
    avatarHairOverride: String = "",
    avatarBeardEnabled: Boolean = false,
    avatarBodySize: Float = 0f,
    nowMs: Long,
    currentUserName: String,
    currentUid: String,
    plots: List<GardenPlot>,
    pets: List<com.example.data.model.GardenPet>,
    avatarsList: List<com.example.data.model.GardenAvatar>,
    mergedDecorItems: List<GardenDecor>,
    effectiveSelfAvatar: com.example.data.model.GardenAvatar,
    weather: FarmWeather,
    weatherTempC: Double?,
    windSpeedKmh: Float,
    selfTargetX: Float,
    selfTargetZ: Float,
    selfFacingLeft: Boolean,
    selfZone: String,
    roofMode: String,
    selectedAvatarId: String,
    selectedRoutine: OfflineRoutine,
    previewOffline: Boolean,
    decorToDelete: GardenDecor?,
    seedPickerSlot: Pair<Int, GardenPlot?>?,
    inspectorSlot: Pair<Int, GardenPlot?>?,
    showAvatarSheet: Boolean,
    showSocialSheet: Boolean,
    showPetsSheet: Boolean,
    showKitchenSheet: Boolean,
    showWeatherSheet: Boolean,
    selectedPetIdForCare: String?,
    showWardrobeSheet: Boolean,
    showGraphicsDialog: Boolean,
    handsFree: () -> Boolean,
    onDismissDelete: () -> Unit,
    onConfirmDelete: (GardenDecor) -> Unit,
    onDismissSeedPicker: () -> Unit,
    onDismissInspector: () -> Unit,
    onPickAvatar: (String) -> Unit,
    onPickRoutine: (OfflineRoutine) -> Unit,
    onTogglePreview: () -> Unit,
    onDismissAvatarSheet: () -> Unit,
    onSetRoofMode: (String) -> Unit,
    onHandleFurnitureInteraction: (GardenDecor) -> Unit,
    onSendAvatarAction: (Float, Float, String, Boolean, String, Float?, String?, String?) -> Unit,
    onDismissSocialSheet: () -> Unit,
    onDismissPetsSheet: () -> Unit,
    onCookRecipe: (com.example.data.model.KitchenRecipe) -> Unit,
    onServeReadyMeal: (String) -> Unit = {},
    onDismissKitchenSheet: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onDismissWeatherSheet: () -> Unit,
    onDismissPetCare: () -> Unit,
    onDismissWardrobe: () -> Unit,
    onDismissGraphicsDialog: () -> Unit
) {
    if (decorToDelete != null) {
        AlertDialog(
            onDismissRequest = onDismissDelete,
            title = { Text("Eşyayı Kaldır") },
            text = { Text("${FarmLifeCatalog.propById(decorToDelete.accessoryId).name} sahneden kaldırılsın mı?") },
            confirmButton = {
                TextButton(onClick = { onConfirmDelete(decorToDelete) }) {
                    Text("Kaldır", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = onDismissDelete) { Text("Vazgeç") } }
        )
    }

    if (seedPickerSlot != null && chat != null) {
        val (slotIdx, existing) = seedPickerSlot
        SeedPickerDialog(
            atlas = atlas,
            sparkles = chat.gardenSparkles,
            onPick = { speciesId ->
                if (!handsFree()) return@SeedPickerDialog
                onDismissSeedPicker()
                val c = Farm3DWorld.plotWorldCenter(slotIdx)
                audioManager.performHaptic(view, FarmHaptic.CONFIRM)
                onSendAvatarAction(c.x, c.z + 0.65f, "plant", false, "garden", null, null, null)
                viewModel.plant(chat, slotIdx, speciesId, currentUserName, existing)
            },
            onDismiss = onDismissSeedPicker
        )
    }

    if (inspectorSlot != null && chat != null) {
        val (_, plot) = inspectorSlot
        if (plot != null) {
            PlotInspectorDialog(
                plot = plot,
                nowMs = nowMs,
                onWater = {
                    if (!handsFree()) return@PlotInspectorDialog
                    onDismissInspector()
                    val c = Farm3DWorld.plotWorldCenter(plot.slotIndex.toInt())
                    onSendAvatarAction(c.x, c.z + 0.65f, "water", false, "garden", null, null, null)
                    viewModel.water(chat, plot, currentUserName)
                },
                onHarvest = {
                    if (!handsFree()) return@PlotInspectorDialog
                    onDismissInspector()
                    val c = Farm3DWorld.plotWorldCenter(plot.slotIndex.toInt())
                    onSendAvatarAction(c.x, c.z + 0.65f, "harvest", false, "garden", null, null, null)
                    viewModel.harvest(chat, plot, currentUserName)
                },
                onClearBitten = {
                    if (!handsFree()) return@PlotInspectorDialog
                    onDismissInspector()
                    val c = Farm3DWorld.plotWorldCenter(plot.slotIndex.toInt())
                    audioManager.performHaptic(view, FarmHaptic.CONFIRM)
                    onSendAvatarAction(c.x, c.z + 0.65f, "dig", false, "garden", null, null, null)
                    viewModel.till(chat, plot.slotIndex.toInt(), plot, currentUserName, clearedWithered = true)
                },
                onDismiss = onDismissInspector
            )
        }
    }

    if (showAvatarSheet && chat != null) {
        AvatarRoutineDialog(
            selectedAvatarId = selectedAvatarId,
            selectedRoutine = selectedRoutine,
            previewOffline = previewOffline,
            onPickAvatar = onPickAvatar,
            onPickRoutine = onPickRoutine,
            onTogglePreview = onTogglePreview,
            onSave = {
                onDismissAvatarSheet()
                viewModel.selectAvatarAndRoutine(
                    chat = chat,
                    displayName = currentUserName,
                    avatarId = selectedAvatarId,
                    routine = selectedRoutine,
                    previewOffline = previewOffline,
                    currentPosX = Farm3DWorld.worldToNormX(selfTargetX),
                    currentPosY = Farm3DWorld.worldToNormY(selfTargetZ)
                )
            },
            onDismiss = onDismissAvatarSheet
        )
    }

    if (showSocialSheet && chat != null) {
        SocialEmotesSheet(
            onSelectActivity = { act ->
                if (!handsFree()) return@SocialEmotesSheet
                val linkedPropId = when (act) {
                    SocialActivity.COZY_TV, SocialActivity.SIT_SOFA -> "cozy_sofa"
                    SocialActivity.SLEEP -> "double_bed"
                    SocialActivity.WARM_FIRE -> "fireplace"
                    SocialActivity.COOK -> "kitchen_counter"
                    SocialActivity.TEA -> "coffee_table"
                    SocialActivity.WASH -> "bathroom_sink"
                    SocialActivity.BATH -> "bathtub"
                    SocialActivity.SIT_TOILET -> "toilet"
                    else -> null
                }
                if (act.zone == "house" && roofMode == "closed") {
                    onSetRoofMode("cutaway")
                }
                val matchingDecor = linkedPropId?.let { id -> mergedDecorItems.firstOrNull { it.accessoryId == id } }
                if (matchingDecor != null) {
                    onHandleFurnitureInteraction(matchingDecor)
                } else {
                    val wx = Farm3DWorld.normToWorldX(act.targetX)
                    val wz = Farm3DWorld.normToWorldZ(act.targetY)
                    onSendAvatarAction(wx, wz, act.id, act.isContinuous, act.zone, null, null, null)
                    viewModel.performSocialActivity(chat, act, currentUserName)
                }
            },
            onSelectEmote = { em ->
                if (!handsFree()) return@SocialEmotesSheet
                onSendAvatarAction(selfTargetX, selfTargetZ, em.id, em.isContinuous, selfZone, null, null, em.id)
                viewModel.sendEmote(
                    chat = chat,
                    actorName = currentUserName,
                    emote = em,
                    avatarId = selectedAvatarId,
                    routine = selectedRoutine,
                    posX = Farm3DWorld.worldToNormX(selfTargetX),
                    posY = Farm3DWorld.worldToNormY(selfTargetZ),
                    facingLeft = selfFacingLeft,
                    zone = selfZone,
                    activeAction = em.id
                )
            },
            onDismiss = onDismissSocialSheet
        )
    }

    if (showPetsSheet && chat != null) {
        PetsManagerSheet(
            atlas = atlas,
            pets = pets,
            onAdoptPet = { sp, col, name -> viewModel.addPet(chat, sp, col, name) },
            onPetAnimal = { pet ->
                if (!handsFree()) return@PetsManagerSheet
                val px = Farm3DWorld.normToWorldX(pet.posX)
                val pz = Farm3DWorld.normToWorldZ(pet.posY)
                onSendAvatarAction(px, pz + 0.80f, "pet_animal", false, pet.zone, 180f, pet.id, null)
                viewModel.petAnimal(chat, pet, currentUserName)
            },
            onRemovePet = { pet -> viewModel.removePet(pet) },
            onDismiss = onDismissPetsSheet
        )
    }

    if (showKitchenSheet && chat != null) {
        KitchenQuestsSheet(
            chat = chat,
            serveTargets = availableServeTargets(mergedDecorItems),
            onServeReadyMeal = onServeReadyMeal,
            onCook = onCookRecipe,
            onDismiss = onDismissKitchenSheet
        )
    }

    if (showWeatherSheet && chat != null) {
        WeatherCitySheet(
            currentCity = chat.gardenCity.ifBlank { "İstanbul" },
            weatherLabel = FarmWeather.displayLabel(weather, windSpeedKmh.toDouble()),
            tempC = weatherTempC,
            onUseLocation = {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) {
                    viewModel.refreshWeatherFromLocation(context, chat, plots)
                } else {
                    onRequestLocationPermission()
                }
            },
            onPickCity = { city -> viewModel.refreshWeatherForCity(chat, city, plots) },
            onDismiss = onDismissWeatherSheet
        )
    }

    val activePetForCare = pets.firstOrNull { it.id == selectedPetIdForCare }
    if (activePetForCare != null && chat != null) {
        PetCareSheet(
            pet = activePetForCare,
            waterTroughLevel = chat.waterTroughLevel,
            onPet = {
                audioManager.playPetVoice(activePetForCare.species, 0.48f)
                audioManager.performHaptic(view, FarmHaptic.TICK)
                viewModel.petAnimal(chat, activePetForCare, currentUserName)
            },
            onFeed = {
                audioManager.playRecorded("feed_pour", 0.48f)
                audioManager.performHaptic(view, FarmHaptic.CONFIRM)
                viewModel.feedPet(chat, activePetForCare, currentUserName)
            },
            onWater = {
                audioManager.playRecorded("pour", 0.48f)
                audioManager.performHaptic(view, FarmHaptic.CONFIRM)
                viewModel.waterPet(chat, activePetForCare, currentUserName)
            },
            onClean = {
                audioManager.playRecorded("rake", 0.48f)
                audioManager.performHaptic(view, FarmHaptic.CONFIRM)
                viewModel.cleanPetMess(chat, activePetForCare, currentUserName)
            },
            onDismiss = onDismissPetCare
        )
    }

    if (showWardrobeSheet && chat != null) {
        WardrobeHangerSheet(
            sparkles = chat.gardenSparkles,
            unlockedOutfits = effectiveSelfAvatar.unlockedOutfits.toSet(),
            equippedTop = effectiveSelfAvatar.outfitTop,
            equippedBottom = effectiveSelfAvatar.outfitBottom,
            equippedHat = effectiveSelfAvatar.outfitHat,
            equippedShoes = effectiveSelfAvatar.outfitShoes,
            onEquipItem = { itemId ->
                audioManager.playRecorded("drawer", 0.46f)
                viewModel.equipWardrobeItem(chat, effectiveSelfAvatar, itemId, currentUserName)
            },
            onUnlockItem = { itemId ->
                viewModel.unlockWardrobeItem(chat, effectiveSelfAvatar, itemId, currentUserName)
            },
            onDismiss = onDismissWardrobe,
            isFemale = selectedAvatarId.endsWith("_girl"),
            hairOverride = avatarHairOverride,
            beardEnabled = avatarBeardEnabled,
            bodySize = avatarBodySize,
            onSelectHair = { modelId -> scope.launch { preferences.setAvatarHairOverride(modelId) } },
            onToggleBeard = { enabled -> scope.launch { preferences.setAvatarBeardEnabled(enabled) } },
            onChangeBodySize = { sz -> scope.launch { preferences.setAvatarBodySize(sz) } }
        )
    }

    if (showGraphicsDialog) {
        val liveStats = remember(showGraphicsDialog, renderStatsProvider, nowMs) {
            renderStatsProvider?.invoke()
        }
        GraphicsQualityDialog(
            current = graphicsQuality,
            currentFpsCap = graphicsFpsCap,
            renderStats = liveStats,
            onSelect = { q ->
                scope.launch { preferences.setGraphicsQuality(q) }
            },
            onSelectFpsCap = { cap ->
                scope.launch { preferences.setGraphicsFpsCap(cap) }
            },
            onDismiss = onDismissGraphicsDialog
        )
    }
}

@Composable
private fun DockToolBtn(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("dock_tool_${label.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = label,
                fontSize = 10.sp,
                maxLines = 1,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SeedPickerDialog(
    atlas: FarmSpriteAtlas?,
    sparkles: Long,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tohum Seç") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                GardenCatalog.plants.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { plant ->
                            val affordable = sparkles >= plant.seedCost
                            Surface(
                                color = if (affordable) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = affordable) { onPick(plant.id) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(plant.emoji, fontSize = 18.sp)
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Column {
                                        Text(plant.name, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                        Text(if (plant.seedCost == 0) "Ücretsiz" else "${plant.seedCost} parıltı", fontSize = 11.sp, lineHeight = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Kapat") } }
    )
}

@Composable
internal fun PlotInspectorDialog(
    plot: GardenPlot,
    nowMs: Long,
    onWater: () -> Unit,
    onHarvest: () -> Unit,
    onClearBitten: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val report = GardenClockEngine.evaluatePlotHealth(plot, nowMs)
    val stageName = GardenCatalog.stageNames.getOrElse(plot.stage.toInt()) { "Filiz" }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                GardenCatalog.plotDisplayTitleWithEmoji(plot.species, plot.bitten),
                modifier = Modifier.testTag("plot_inspector_title")
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Aşama: $stageName (${plot.stage}/3)")
                Text("Durum: ${if (plot.bitten) "Hayvan tarafından ısırıldı" else report.state.label} · Nem: %${plot.hydration}")
                Text("Sulama sayısı: ${plot.waterCount} kez")
                if (plot.bitten) {
                    Text(
                        "Çit kapısı açık kalınca hayvanlar bu ekini yedi. Kazmayla temizleyip yeniden ekebilirsin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else if (report.state != CropHealthState.WITHERED) {
                    Text("Kurumaya kalan: ${report.hoursUntilNextStage.toInt()} sa", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        confirmButton = {
            if (plot.bitten) {
                if (onClearBitten != null) {
                    TextButton(onClick = onClearBitten, modifier = Modifier.testTag("plot_clear_bitten_btn")) {
                        Text("Kazmayla Temizle", color = MaterialTheme.colorScheme.error)
                    }
                } else {
                    TextButton(onClick = onDismiss) { Text("Tamam") }
                }
            } else if (plot.stage >= 3L && report.state != CropHealthState.WITHERED) {
                TextButton(onClick = onHarvest) { Text("Hasat Et") }
            } else if (report.state.canWater) {
                TextButton(onClick = onWater) { Text("Sula") }
            }
        },
        dismissButton = {
            if (!plot.bitten || onClearBitten != null) {
                TextButton(onClick = onDismiss) { Text("Kapat") }
            }
        }
    )
}

@Composable
private fun AvatarRoutineDialog(
    selectedAvatarId: String,
    selectedRoutine: OfflineRoutine,
    previewOffline: Boolean,
    onPickAvatar: (String) -> Unit,
    onPickRoutine: (OfflineRoutine) -> Unit,
    onTogglePreview: () -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("3D Karakter & Çevrimdışı Rutin") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Görünüm Seç", style = MaterialTheme.typography.labelLarge)
                GardenCatalog.avatars.chunked(3).forEach { triple ->
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                        triple.forEach { av ->
                            val chosen = av.id == selectedAvatarId
                            Surface(
                                color = if (chosen) av.accentColor.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(if (chosen) 1.5.dp else 0.dp, if (chosen) av.accentColor else Color.Transparent, RoundedCornerShape(8.dp))
                                    .clickable { onPickAvatar(av.id) }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp)) {
                                    Text(av.name, fontSize = 12.sp, lineHeight = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
                Text("Çevrimdışıyken Ne Yapsın?", style = MaterialTheme.typography.labelLarge)
                OfflineRoutine.entries.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { rt ->
                            CompactOptionPill(
                                label = rt.label,
                                selected = selectedRoutine == rt,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f),
                                onClick = { onPickRoutine(rt) }
                            )
                        }
                    }
                }
                CompactOptionPill(
                    label = "Çevrimdışı rutinini önizle",
                    selected = previewOffline,
                    fontSize = 12.sp,
                    onClick = onTogglePreview
                )
            }
        },
        confirmButton = { TextButton(onClick = onSave) { Text("Kaydet") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Kapat") } }
    )
}

private data class PendingArrivalAction(
    val x: Float,
    val z: Float,
    val floor: Int,
    val onArrive: () -> Unit,
    val targetWorldX: Float? = null,
    val targetWorldZ: Float? = null
)
