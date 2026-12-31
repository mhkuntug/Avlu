package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.AvatarEmote
import com.example.data.model.ChatRoom
import com.example.data.model.FarmCityOption
import com.example.data.model.FarmLifeCatalog
import com.example.data.model.GardenCatalog
import com.example.data.model.GardenDecor
import com.example.data.model.GardenPet
import com.example.data.model.KitchenRecipe
import com.example.data.model.REMOVED_FLOOR_STYLE
import com.example.data.model.RoomFloorOption
import com.example.data.model.SocialActivity

/**
 * True 3D Sims-style floating Transform Gizmo bar:
 * - Smooth 360° Y-axis rotation slider + -45°/+45° quick buttons
 * - Move toggle (tap floor/yard to reposition!)
 * - Scale -/+
 * - Sv.1 -> Sv.2 -> Sv.3 visual 3D upgrade button
 * - Fruit harvest button for fruiting trees
 */
@Composable
fun SimsDecorTransformBar(
    decor: GardenDecor,
    sparkles: Long,
    onSetRotationDeg: (Double) -> Unit,
    onScaleDelta: (Double) -> Unit,
    onNudge: (Float,Float) -> Unit = { _,_ -> },
    onUpgrade: () -> Unit,
    onHarvestTree: () -> Unit,
    onDelete: () -> Unit,
    onDone: () -> Unit,
    onCustomize: (() -> Unit)? = null,
    stairMaxFloor: Int = 0,
    onSelectStairTargetFloor: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val prop = FarmLifeCatalog.propById(decor.accessoryId)
    val upgradeCost = FarmLifeCatalog.upgradeCostForLevel(decor.level)
    val canUpgrade = prop.upgradeable && decor.level < 3L
    val canRotate = !com.example.ui.farm3d.isWallMountedDecor(decor.accessoryId)
    var showFineControls by remember(decor.id) { mutableStateOf(false) }
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 6.dp,
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = prop.name,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDelete, modifier = Modifier.testTag("decor_delete_btn")) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Kaldır", tint = MaterialTheme.colorScheme.error)
                }
                IconButton(onClick = onDone, modifier = Modifier.testTag("decor_done_btn")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                }
            }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onCustomize != null) {
                    item {
                        GizmoChip(
                            label = "Özelleştir",
                            icon = Icons.Rounded.AutoAwesome,
                            highlighted = true,
                            testTag = "decor_customize_btn",
                            onClick = onCustomize
                        )
                    }
                }
                if (canRotate) {
                    item {
                        GizmoChip("Döndür", Icons.AutoMirrored.Rounded.RotateRight) {
                            val next = ((decor.rotationDeg + 45.0 + 180.0) % 360.0 + 360.0) % 360.0 - 180.0
                            onSetRotationDeg(next)
                        }
                    }
                }
                item {
                    GizmoChip("Hassas", Icons.Rounded.MyLocation, highlighted = showFineControls,
                        testTag = "decor_fine_controls") { showFineControls = !showFineControls }
                }
                if (canUpgrade) {
                    item {
                        GizmoChip(
                            label = "Sv.${decor.level + 1} ($upgradeCost)",
                            icon = Icons.Rounded.AutoAwesome,
                            highlighted = sparkles >= upgradeCost,
                            onClick = onUpgrade
                        )
                    }
                }
                if (prop.fruitId != null) {
                    item {
                        GizmoChip("Meyve Topla", Icons.Rounded.Favorite, highlighted = true, onClick = onHarvestTree)
                    }
                }
                if (com.example.data.model.isStairProp(decor.accessoryId) && onSelectStairTargetFloor != null && stairMaxFloor >= 2) {
                    val baseFloor = com.example.data.model.ModelCustomSpec.decode(decor.customSpec).floor
                    val curTarget = com.example.data.model.ModelCustomSpec.decode(decor.customSpec).stairTargetFloor ?: (baseFloor + 1)
                    for (fl in (baseFloor + 1)..stairMaxFloor.coerceAtMost(com.example.data.model.MAX_HOUSE_FLOORS)) {
                        item(key = "stair_target_$fl") {
                            GizmoChip(
                                label = "Hedef: $fl. Kat",
                                icon = Icons.Rounded.ArrowUpward,
                                highlighted = curTarget == fl,
                                testTag = "stair_target_floor_$fl",
                                onClick = { onSelectStairTargetFloor(fl) }
                            )
                        }
                    }
                }
            }
            if (showFineControls) {
                if (canRotate) {
                    androidx.compose.material3.Slider(
                        value = decor.rotationDeg.toFloat().coerceIn(-180f, 180f),
                        onValueChange = { onSetRotationDeg(it.toDouble()) },
                        valueRange = -180f..180f,
                        modifier = Modifier.fillMaxWidth().height(32.dp).testTag("decor_rotation_slider")
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (canRotate) {
                        item {
                            GizmoChip("−45°", Icons.AutoMirrored.Rounded.RotateLeft) {
                                val next = ((decor.rotationDeg - 45.0 + 180.0) % 360.0 + 360.0) % 360.0 - 180.0
                                onSetRotationDeg(next)
                            }
                        }
                    }
                    item { GizmoChip("Sol", Icons.AutoMirrored.Rounded.ArrowBack) { onNudge(-1f, 0f) } }
                    item { GizmoChip(if (canRotate) "İleri" else "Yukarı", Icons.Rounded.ArrowUpward) { onNudge(0f, -1f) } }
                    item { GizmoChip(if (canRotate) "Geri" else "Aşağı", Icons.Rounded.ArrowDownward) { onNudge(0f, 1f) } }
                    item { GizmoChip("Sağ", Icons.AutoMirrored.Rounded.ArrowForward) { onNudge(1f, 0f) } }
                    item { GizmoChip("Küçült", Icons.Rounded.Remove) { onScaleDelta(-0.15) } }
                    item { GizmoChip("Büyüt", Icons.Rounded.Add) { onScaleDelta(0.15) } }
                }
            }
        }
    }
}

@Composable
private fun GizmoChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    highlighted: Boolean = false,
    testTag: String? = null,
    onClick: () -> Unit
) {
    Surface(
        color = if (highlighted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .border(
                width = if (highlighted) 1.2.dp else 0.dp,
                color = if (highlighted) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(15.dp))
            Text(label, fontSize = 11.sp, lineHeight = 13.sp, maxLines = 1)
        }
    }
}

/**
 * Room Wall Paint & Flooring Picker Strip synced to Firestore!
 */
@Composable
fun RoomStylePickerBar(
    activeRoomId: String,
    currentWallId: String,
    currentFloorId: String,
    onSelectRoom: (String) -> Unit,
    onPickWallColor: (String) -> Unit,
    onPickFloorStyle: (String) -> Unit,
    onClose: () -> Unit
) {
    val houseRooms = remember {
        FarmLifeCatalog.rooms.filter { it.id in listOf("living", "bedroom", "kitchen", "bathroom") }
    }
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Oda Boya & Zemin", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, contentDescription = "Kapat") }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                items(houseRooms, key = { it.id }) { room ->
                    CompactOptionPill(
                        label = room.label,
                        selected = activeRoomId == room.id,
                        fontSize = 13.sp,
                        onClick = { onSelectRoom(room.id) }
                    )
                }
            }
            Text("Duvar Rengi", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                items(FarmLifeCatalog.wallColors, key = { it.id }) { wc ->
                    val chosen = wc.id == currentWallId
                    Surface(
                        color = wc.color,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .border(if (chosen) 2.dp else 1.dp, if (chosen) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                            .clickable { onPickWallColor(wc.id) }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)) {
                            Text(wc.label, fontSize = 11.sp, lineHeight = 13.sp, color = Color(0xFF231F1B), maxLines = 1)
                        }
                    }
                }
            }
            Text("Zemin Parke / Karo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                items(FarmLifeCatalog.floorStyles, key = { it.id }) { fl ->
                    val chosen = fl.id == currentFloorId
                    Surface(
                        color = fl.baseColor,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .border(if (chosen) 2.dp else 1.dp, if (chosen) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                            .clickable { onPickFloorStyle(fl.id) }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)) {
                            Text(fl.label, fontSize = 11.sp, lineHeight = 13.sp, color = Color(0xFF1F1A16), maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Preview-first wall painting & wood-paneling bar inside Build mode.
 * Changes are free previews until "Değişiklikleri Kaydet" is pressed.
 */
@Composable
fun WallPaintPreviewBar(
    selectedPaintId: String,
    changedWallCount: Int,
    sparkleCost: Long,
    currentSparkles: Long,
    isApplyingCinematic: Boolean,
    onSelectPaint: (String) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        tonalElevation = 6.dp,
        shadowElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .testTag("wall_paint_preview_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isApplyingCinematic) "Duvarlar uygulanıyor..." else "Boya & Ahşap Döşeme (Önizleme)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "$changedWallCount duvar · $sparkleCost Parıltı",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (sparkleCost > currentSparkles) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                text = "Rengi veya Ahşap Döşeme'yi seçip boyamak istediğin duvarlara dokun. Kaydet'e basmadan Parıltı harcanmaz.",
                fontSize = 11.sp,
                lineHeight = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                items(FarmLifeCatalog.wallColors, key = { it.id }) { wc ->
                    val chosen = wc.id == selectedPaintId
                    Surface(
                        color = wc.color,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .border(
                                width = if (chosen) 2.dp else 1.dp,
                                color = if (chosen) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable(enabled = !isApplyingCinematic) { onSelectPaint(wc.id) }
                            .testTag("paint_swatch_${wc.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)) {
                            Text(
                                text = wc.label,
                                fontSize = 11.sp,
                                lineHeight = 13.sp,
                                fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium,
                                color = if (wc.id == "wood_panel") Color(0xFFFFF4E6) else Color(0xFF231F1B),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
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
                        .clickable(enabled = !isApplyingCinematic, onClick = onCancel)
                        .testTag("paint_preview_cancel_btn")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                        Text("İptal", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Surface(
                    color = if (changedWallCount > 0 && sparkleCost <= currentSparkles && !isApplyingCinematic) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1.6f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = changedWallCount > 0 && sparkleCost <= currentSparkles && !isApplyingCinematic, onClick = onSave)
                        .testTag("paint_preview_save_btn")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                        Text(
                            text = if (changedWallCount > 0) "Değişiklikleri Kaydet (-$sparkleCost)" else "Değişiklikleri Kaydet",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (changedWallCount > 0 && sparkleCost <= currentSparkles && !isApplyingCinematic) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Rich categorized free-placement Decor/Furniture/Nature catalog with level lock indicators.
 */
@Composable
fun IsometricDecorCatalogStrip(
    atlas: FarmSpriteAtlas?,
    farmLevel: Long,
    selectedPropId: String,
    onSelect: (String) -> Unit,
    unlockedOutfits: Set<String> = emptySet(),
    onOpenWardrobe: (() -> Unit)? = null,
    onUnlockOutfitFromShop: ((String) -> Unit)? = null,
    selectedNatureTextureId: String? = null,
    onSelectNatureTexture: ((String?) -> Unit)? = null
) {
    val cats = remember(onSelectNatureTexture != null, onUnlockOutfitFromShop != null) {
        FarmLifeCatalog.decorCategories(
            includeNatureTextures = onSelectNatureTexture != null,
            includeOutfits = onUnlockOutfitFromShop != null
        )
    }
    var activeCat by remember { mutableStateOf("nature") }
    val subCatByCat = remember { mutableStateMapOf<String, String>() }
    var lastNatureId by remember { mutableStateOf(FarmLifeCatalog.natureTextureStyles.first().id) }

    val activeCategoryDef = cats.firstOrNull { it.id == activeCat } ?: cats.first()
    val activeSubCat = if (activeCategoryDef.subCategories.isEmpty()) {
        "all"
    } else {
        subCatByCat[activeCategoryDef.id]?.takeIf { sid ->
            activeCategoryDef.subCategories.any { it.id == sid }
        } ?: "all"
    }
    val filtered = remember(activeCategoryDef.id, activeSubCat) {
        FarmLifeCatalog.propsForDecorCategory(activeCategoryDef.id, activeSubCat)
    }

    Column {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(cats, key = { it.id }) { cat ->
                CompactOptionPill(
                    label = cat.label,
                    selected = activeCategoryDef.id == cat.id,
                    fontSize = 13.sp,
                    testTag = "decor_cat_${cat.id}",
                    modifier = Modifier.sizeIn(minHeight = 48.dp),
                    onClick = {
                        activeCat = cat.id
                        if (cat.id == "nature_textures") {
                            val nextId = selectedNatureTextureId ?: lastNatureId
                            lastNatureId = nextId
                            onSelectNatureTexture?.invoke(nextId)
                        } else {
                            onSelectNatureTexture?.invoke(null)
                        }
                    }
                )
            }
        }

        if (activeCategoryDef.subCategories.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(activeCategoryDef.subCategories, key = { "${activeCategoryDef.id}_${it.id}" }) { sub ->
                    val isSubSelected = activeSubCat == sub.id
                    Surface(
                        color = if (isSubSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                                width = if (isSubSelected) 1.2.dp else 0.dp,
                                color = if (isSubSelected) MaterialTheme.colorScheme.secondary else Color.Transparent,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { subCatByCat[activeCategoryDef.id] = sub.id }
                            .testTag("decor_subcat_${activeCategoryDef.id}_${sub.id}")
                    ) {
                        Text(
                            text = sub.label,
                            fontSize = 12.sp,
                            fontWeight = if (isSubSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSubSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        if (activeCategoryDef.id == "nature_textures" && onSelectNatureTexture != null) {
            val activeTexId = selectedNatureTextureId ?: lastNatureId
            LazyRow(
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(FarmLifeCatalog.natureTextureStyles, key = { it.id }) { style ->
                    val selected = activeTexId == style.id
                    NatureTextureCatalogCard(
                        style = style,
                        selected = selected,
                        onClick = {
                            lastNatureId = style.id
                            onSelectNatureTexture(style.id)
                        }
                    )
                }
                item(key = REMOVED_FLOOR_STYLE) {
                    val selected = activeTexId == REMOVED_FLOOR_STYLE
                    Surface(
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .width(84.dp)
                            .sizeIn(minHeight = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                width = if (selected) 1.6.dp else 0.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                lastNatureId = REMOVED_FLOOR_STYLE
                                onSelectNatureTexture(REMOVED_FLOOR_STYLE)
                            }
                            .testTag("nature_tex_clear")
                    ) {
                        Column(
                            modifier = Modifier.padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Boyalı dokuyu temizle",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text("Temizle", style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Doğal Çim", fontSize = 11.sp, lineHeight = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        } else if (activeCategoryDef.id == "outfit" && onUnlockOutfitFromShop != null) {
            val shopItems = remember { com.example.data.model.WardrobeCatalog.items.filter { it.cost > 0 } }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                items(shopItems, key = { it.id }) { item ->
                    val owned = item.id in unlockedOutfits || item.id in com.example.data.model.WardrobeCatalog.defaultUnlockedIds
                    Surface(
                        color = if (owned) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .width(88.dp)
                            .sizeIn(minHeight = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                if (owned) onOpenWardrobe?.invoke() else onUnlockOutfitFromShop(item.id)
                            }
                    ) {
                        Column(modifier = Modifier.padding(5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(item.primaryColor),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!owned) {
                                    Icon(Icons.Rounded.Lock, contentDescription = "Kilitli", tint = Color.White, modifier = Modifier.size(14.dp))
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(item.name, fontSize = 11.sp, lineHeight = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                if (owned) "Gardıropta" else "${item.cost} Parıltı",
                                fontSize = 11.sp,
                                lineHeight = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (owned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                items(filtered, key = { it.id }) { prop ->
                    val locked = farmLevel < prop.unlockLevel
                    val selected = selectedPropId == prop.id
                    val bmp = atlas?.resolveProp(prop.id)
                    Surface(
                        color = when {
                            selected -> MaterialTheme.colorScheme.primaryContainer
                            locked -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f)
                            else -> MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .width(82.dp)
                            .sizeIn(minHeight = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                width = if (selected) 1.6.dp else 0.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelect(prop.id) }
                            .testTag("decor_prop_${prop.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                                if (bmp != null) {
                                    Image(bitmap = bmp, contentDescription = prop.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                                }
                                if (locked) {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xCC241F1A))
                                            .align(Alignment.TopEnd),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Lock, contentDescription = "Kilitli", tint = Color.White, modifier = Modifier.size(10.dp))
                                    }
                                }
                            }
                            Text(prop.name, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = if (locked) "Sv. ${prop.unlockLevel}" else if (prop.cost == 0) "Ücretsiz" else "${prop.cost} parıltı",
                                fontSize = 11.sp,
                                lineHeight = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NatureTextureCatalogCard(
    style: RoomFloorOption,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .width(92.dp)
            .sizeIn(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(
                width = if (selected) 1.6.dp else 0.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .testTag("nature_tex_${style.id}")
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Canvas(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
            ) {
                drawRect(color = style.baseColor)
                when (style.id) {
                    "birch_bark_mulch" -> {
                        drawRect(color = style.altColor, topLeft = Offset(size.width * 0.12f, size.height * 0.25f), size = Size(size.width * 0.42f, 3.dp.toPx()))
                        drawRect(color = style.altColor.copy(alpha = 0.85f), topLeft = Offset(size.width * 0.45f, size.height * 0.65f), size = Size(size.width * 0.38f, 3.dp.toPx()))
                    }
                    "pine_bark_mulch", "maple_bark_mulch" -> {
                        for (i in 0..3) {
                            val x = size.width * (0.14f + i * 0.22f)
                            drawRect(color = style.altColor, topLeft = Offset(x, 0f), size = Size(3.dp.toPx(), size.height))
                        }
                    }
                    "palm_trunk_fiber" -> {
                        for (i in 0..3) {
                            val y = size.height * (0.14f + i * 0.22f)
                            drawRect(color = style.altColor, topLeft = Offset(0f, y), size = Size(size.width, 3.dp.toPx()))
                        }
                    }
                    "rock_ground", "flagstone_path", "stone" -> {
                        drawRoundRect(color = style.altColor, topLeft = Offset(4f, 4f), size = Size(size.width * 0.42f, size.height * 0.40f))
                        drawRoundRect(color = style.altColor, topLeft = Offset(size.width * 0.48f, size.height * 0.46f), size = Size(size.width * 0.42f, size.height * 0.42f))
                    }
                    else -> {
                        drawCircle(color = style.altColor, radius = size.minDimension * 0.22f, center = Offset(size.width * 0.34f, size.height * 0.36f))
                        drawCircle(color = style.altColor, radius = size.minDimension * 0.16f, center = Offset(size.width * 0.70f, size.height * 0.68f))
                    }
                }
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(style.label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("Ücretsiz", fontSize = 11.sp, lineHeight = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * Social Activities & Emotes Sheet (Dans, Battaniye TV, Uyu, Çay, Yemek, Yaprak Süpür + El Salla/Öpücük/Küs/Kız).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SocialEmotesSheet(
    onSelectActivity: (SocialActivity) -> Unit,
    onSelectEmote: (AvatarEmote) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Eylemler & Tepkiler", style = MaterialTheme.typography.titleLarge)
            Text("Ortak Aktiviteler (İş Bölümü)", style = MaterialTheme.typography.titleSmall)
            SocialActivity.entries.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    pair.forEach { act ->
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectActivity(act); onDismiss() }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)) {
                                Text(act.label, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
            Text("Anlık Tepkiler", style = MaterialTheme.typography.titleSmall)
            AvatarEmote.entries.chunked(3).forEach { triple ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    triple.forEach { em ->
                        Surface(
                            color = em.badgeColor.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectEmote(em); onDismiss() }
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 5.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(em.symbol, fontSize = 18.sp)
                                Text(em.label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Pets Adoption & Care Sheet (Horse, Dog, Cat with Color Variants & Custom Names).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PetsManagerSheet(
    atlas: FarmSpriteAtlas?,
    pets: List<GardenPet>,
    onAdoptPet: (species: String, colorVariant: String, name: String) -> Unit,
    onPetAnimal: (GardenPet) -> Unit,
    onRemovePet: (GardenPet) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedSpeciesId by remember { mutableStateOf("horse") }
    val speciesDef = FarmLifeCatalog.petSpeciesById(selectedSpeciesId)
    var selectedColorId by remember(selectedSpeciesId) { mutableStateOf(speciesDef.variants.first().id) }
    var petName by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp)
                .padding(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Evcil Hayvanlar", style = MaterialTheme.typography.titleLarge)

            if (pets.isNotEmpty()) {
                Text("Çiftlikteki Dostların", style = MaterialTheme.typography.titleSmall)
                pets.forEach { pet ->
                    val color = FarmLifeCatalog.petColorById(pet.species, pet.colorVariant)
                    val bmp = atlas?.pets?.get(pet.species)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.size(40.dp)) {
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = pet.name,
                                        contentScale = ContentScale.Fit,
                                        colorFilter = ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
                                            color.rMul, 0f, 0f, 0f, color.brightness,
                                            0f, color.gMul, 0f, 0f, color.brightness,
                                            0f, 0f, color.bMul, 0f, color.brightness,
                                            0f, 0f, 0f, 1f, 0f
                                        ))),
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pet.name, style = MaterialTheme.typography.titleSmall)
                                val routineText = FarmLifeCatalog.petRoutineLabel(pet.routineState) +
                                    if (pet.needsClean) " · Temizlik gerek" else ""
                                Text("${color.label} ${FarmLifeCatalog.petSpeciesById(pet.species).label} · $routineText", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onPetAnimal(pet) }, modifier = Modifier.testTag("pet_sheet_love_${pet.id}")) {
                                Icon(Icons.Rounded.Favorite, contentDescription = "Sev", tint = Color(0xFFD65162))
                            }
                            IconButton(onClick = { onRemovePet(pet) }, modifier = Modifier.testTag("pet_sheet_delete_${pet.id}")) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Veda et", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            Text("Yeni Dost Sahiplen (5 Tür)", style = MaterialTheme.typography.titleSmall)
            LazyRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                items(FarmLifeCatalog.petSpecies, key = { it.id }) { sp ->
                    val active = selectedSpeciesId == sp.id
                    Surface(
                        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .width(74.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(if (active) 1.6.dp else 0.dp, if (active) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(12.dp))
                            .clickable { selectedSpeciesId = sp.id }
                    ) {
                        Column(modifier = Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            val bmp = atlas?.pets?.get(sp.id)
                            val c = FarmLifeCatalog.petColorById(sp.id, if (active) selectedColorId else sp.variants.first().id)
                            Box(modifier = Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = sp.label,
                                        contentScale = ContentScale.Fit,
                                        colorFilter = ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
                                            c.rMul, 0f, 0f, 0f, c.brightness,
                                            0f, c.gMul, 0f, 0f, c.brightness,
                                            0f, 0f, c.bMul, 0f, c.brightness,
                                            0f, 0f, 0f, 1f, 0f
                                        ))),
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    val iconText = when (sp.id) {
                                        "chicken" -> "🐔"
                                        "sheep" -> "🐑"
                                        else -> "🐾"
                                    }
                                    Text(iconText, fontSize = 24.sp)
                                }
                            }
                            Text(sp.label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }
                }
            }

            Text("Tüy Rengi", style = MaterialTheme.typography.labelLarge)
            LazyRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                items(speciesDef.variants, key = { it.id }) { variant ->
                    val chosen = selectedColorId == variant.id
                    CompactOptionPill(
                        label = variant.label,
                        selected = chosen,
                        leadingDotColor = variant.swatch,
                        fontSize = 12.sp,
                        onClick = { selectedColorId = variant.id }
                    )
                }
            }

            OutlinedTextField(
                value = petName,
                onValueChange = { if (it.length <= 24) petName = it },
                label = { Text("İsim ver (ör. Rüzgar, Pati, Mıncır)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    onAdoptPet(selectedSpeciesId, selectedColorId, petName.ifBlank { speciesDef.label })
                    petName = ""
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Çiftliğe Ekle (+10 parıltı)")
            }
        }
    }
}

/**
 * Kitchen Recipes, Pantry, Daily Co-op Quests, Level Progress & Badges Sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KitchenQuestsSheet(
    chat: ChatRoom,
    serveTargets: List<com.example.data.model.ServeTargetOption> = emptyList(),
    onServeReadyMeal: (String) -> Unit = {},
    onCook: (KitchenRecipe) -> Unit,
    onDismiss: () -> Unit
) {
    var tab by remember { mutableStateOf("kitchen") }
    val (lvl, progress) = FarmLifeCatalog.levelFromXp(chat.gardenXp)
    val todayKey = FarmLifeCatalog.todayQuestKey()
    val qProgress = if (chat.dailyQuestKey == todayKey) chat.dailyQuestProgress else emptyMap()

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp)
                .padding(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Mutfak, Görevler & Rozetler", style = MaterialTheme.typography.titleLarge)
                    Text("Çiftlik Sv. $lvl · ${chat.gardenXp} XP", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(6.dp)))

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                CompactOptionPill(label = "Mutfak", selected = tab == "kitchen", icon = Icons.Rounded.Restaurant, fontSize = 13.sp, onClick = { tab = "kitchen" })
                CompactOptionPill(label = "Görevler", selected = tab == "quests", icon = Icons.Rounded.AutoAwesome, fontSize = 13.sp, onClick = { tab = "quests" })
                CompactOptionPill(label = "Rozetler", selected = tab == "badges", icon = Icons.Rounded.WorkspacePremium, fontSize = 13.sp, onClick = { tab = "badges" })
            }

            when (tab) {
                "kitchen" -> {
                    val pantrySummary = if (chat.gardenPantry.isEmpty()) {
                        "Kiler boş — olgun ekin hasat ederek malzeme biriktir."
                    } else {
                        "Kiler: " + chat.gardenPantry.entries.joinToString(", ") { "${FarmLifeCatalog.ingredientLabel(it.key)}×${it.value}" }
                    }
                    val waterInfo = if (chat.kitchenBarrelWater > 0L) {
                        "Mutfak Su Fıçısı: ${chat.kitchenBarrelWater}/20"
                    } else {
                        "Su fıçısı boş — mutfak kovası kullanılır"
                    }
                    Text("$waterInfo · $pantrySummary", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    val readyMeals = chat.readyMealsData.mapNotNull { com.example.data.model.ReadyMeal.decode(it) }
                    if (readyMeals.isNotEmpty() && serveTargets.isNotEmpty()) {
                        val firstReady = readyMeals.first()
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "${firstReady.label} hazır! Servis et:",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                serveTargets.forEach { opt ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onServeReadyMeal(opt.id) }
                                    ) {
                                        Text(
                                            text = opt.label,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val activeJobs = chat.activeCookingData.mapNotNull { com.example.data.model.ActiveCookingJob.decode(it) }
                    if (activeJobs.isNotEmpty()) {
                        Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Ocakta Pişiyor", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                activeJobs.forEach { j ->
                                    val secLeft = ((j.finishAtMs - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
                                    Text("${j.label} · ~${secLeft} sn kaldı", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }

                    FarmLifeCatalog.recipes.forEach { recipe ->
                        val hasLevel = lvl >= recipe.unlockLevel
                        val hasIngredients = recipe.ingredients.all { (id, qty) -> (chat.gardenPantry[id] ?: 0L) >= qty }
                        val supportsFallback = recipe.id == "popcorn" || recipe.id == "lavender_tea"
                        val canCook = hasLevel && (hasIngredients || (supportsFallback && chat.gardenSparkles >= 10L))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(recipe.name, style = MaterialTheme.typography.titleSmall)
                                    val ingText = recipe.ingredients.entries.joinToString(" + ") { "${FarmLifeCatalog.ingredientLabel(it.key)}×${it.value}" }
                                    val fallbackHint = if (!hasIngredients && supportsFallback) " (veya 10 Parıltı)" else ""
                                    Text(
                                        text = if (hasLevel) "$ingText$fallbackHint · +${recipe.rewardSparkles} parıltı" else "Çiftlik Sv. ${recipe.unlockLevel} gerekli",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    color = if (canCook) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(enabled = canCook) { onCook(recipe) }
                                ) {
                                    Text(
                                        "Ocağa Koy",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (canCook) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                "quests" -> {
                    FarmLifeCatalog.todaysQuests().forEach { q ->
                        val cur = (qProgress[q.id] ?: 0L).coerceAtMost(q.target)
                        val done = cur >= q.target
                        Surface(
                            color = if (done) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(q.title, style = MaterialTheme.typography.titleSmall)
                                    Text("Ödül: +${q.rewardSparkles} parıltı · +${q.rewardXp} XP", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    LinearProgressIndicator(progress = { (cur.toFloat() / q.target.toFloat()).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(5.dp)))
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                if (done) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Tamamlandı", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                } else {
                                    Text("$cur/${q.target}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                else -> {
                    FarmLifeCatalog.badges.forEach { badge ->
                        val unlocked = chat.gardenBadges.contains(badge.id)
                        Surface(
                            color = if (unlocked) badge.accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (unlocked) Icons.Rounded.WorkspacePremium else Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = if (unlocked) badge.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(badge.title, style = MaterialTheme.typography.titleSmall)
                                    Text(badge.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Real Location Weather & City Fallback Sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherCitySheet(
    currentCity: String,
    weatherLabel: String,
    tempC: Double?,
    onUseLocation: () -> Unit,
    onPickCity: (FarmCityOption) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Canlı Hava Durumu", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Şu an: $currentCity · $weatherLabel${tempC?.let { " (${it.toInt()}°C)" } ?: ""}. Yağmur yağdığında canlı ekinler otomatik sulanır!",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onUseLocation(); onDismiss() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Konumumdan Hava Durumu Çek", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge)
                }
            }
            Text("Veya Şehir Seç", style = MaterialTheme.typography.titleSmall)
            FarmLifeCatalog.cities.chunked(3).forEach { triple ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    triple.forEach { city ->
                        CompactOptionPill(
                            label = city.name,
                            selected = city.name == currentCity,
                            fontSize = 12.sp,
                            verticalPadding = 6.dp,
                            modifier = Modifier.weight(1f),
                            onClick = { onPickCity(city); onDismiss() }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PetCareSheet(
    pet: GardenPet,
    waterTroughLevel: Double,
    onPet: () -> Unit,
    onFeed: () -> Unit,
    onWater: () -> Unit,
    onClean: () -> Unit,
    onDismiss: () -> Unit
) {
    val sp = FarmLifeCatalog.petSpeciesById(pet.species)
    val color = FarmLifeCatalog.petColorById(pet.species, pet.colorVariant)
    val routineLabel = FarmLifeCatalog.petRoutineLabel(pet.routineState)

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${pet.name} · ${color.label} ${sp.label}", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Rutin: $routineLabel · Suluk: %${(waterTroughLevel * 100).toInt()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("pet_care_close_btn")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                }
            }

            CareMeterRow(label = "Enerji", value = pet.energy.toInt(), color = Color(0xFF5D9A5C))
            CareMeterRow(label = "Susuzluk Tokluğu", value = pet.thirst.toInt(), color = Color(0xFF4292C6))
            CareMeterRow(label = "Temizlik", value = pet.hygiene.toInt(), color = if (pet.needsClean) Color(0xFFD6883A) else Color(0xFF7B8E9C))

            if (pet.needsClean) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${pet.name} bahçeye iz bıraktı! Yerden süpürebilir veya hemen buradan temizleyebilirsin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            Text(
                text = "Mama ve su ihtiyacı yemlik, suluk ve köşe kaplarını doldurduğunda karşılanır.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onPet)
                        .testTag("pet_care_pet_btn")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)) {
                        Text("Sev", fontSize = 14.sp, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (pet.needsClean) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onClean)
                            .testTag("pet_care_clean_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)) {
                            Text("Alanı Temizle (+8 parıltı)", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSecondaryContainer, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CareMeterRow(label: String, value: Int, color: Color) {
    val safeVal = value.coerceIn(0, 100)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text("%$safeVal", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
        LinearProgressIndicator(
            progress = { safeVal / 100f },
            color = color,
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp))
        )
    }
}

/**
 * Compact stove popup:
 * - "menu": shows primary "Pişir" and "Servis" buttons (plus optional active-cook stir & counter eat actions)
 * - "cook": 2-column recipe cards; tapping an unlocked card immediately starts cooking
 * - "serve": destination buttons for the ready meal (fridge, dining table, kitchen counter, bar, coffee table)
 */
@Composable
fun StoveActionDialog(
    chat: ChatRoom,
    initialStep: String,
    serveTargets: List<com.example.data.model.ServeTargetOption>,
    onCook: (KitchenRecipe) -> Unit,
    onServe: (String) -> Unit,
    onStir: () -> Unit,
    onEatCounter: () -> Unit,
    onDismiss: () -> Unit
) {
    var step by remember(initialStep) { mutableStateOf(initialStep) }
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    val (lvl, _) = FarmLifeCatalog.levelFromXp(chat.gardenXp)
    val readyMeals = chat.readyMealsData.mapNotNull { com.example.data.model.ReadyMeal.decode(it) }
    val activeJobs = chat.activeCookingData.mapNotNull { com.example.data.model.ActiveCookingJob.decode(it) }
    androidx.compose.runtime.LaunchedEffect(activeJobs.size) {
        if (activeJobs.isEmpty()) return@LaunchedEffect
        while (true) {
            nowMs = System.currentTimeMillis()
            kotlinx.coroutines.delay(1_000L)
        }
    }
    val counterServings = chat.servedMealsData
        .mapNotNull { com.example.data.model.ServedMeal.decode(it) }
        .filter { it.target == "kitchen_counter" }
        .sumOf { it.servings }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            tonalElevation = 6.dp,
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .sizeIn(maxWidth = 360.dp, maxHeight = 520.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(14.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (step != "menu") {
                        IconButton(
                            onClick = { step = "menu" },
                            modifier = Modifier.testTag("stove_back_btn")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Geri"
                            )
                        }
                    }
                    Text(
                        text = when (step) {
                            "cook" -> "Yemek Tarifleri"
                            "serve" -> "Servis Et"
                            else -> "Ocak"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("stove_close_btn")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                    }
                }

                when (step) {
                    "menu" -> {
                        if (readyMeals.isNotEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("stove_ready_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Hazır: ${readyMeals.joinToString(", ") { it.label }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { step = "serve" }
                                            .testTag("stove_ready_serve_btn")
                                    ) {
                                        Text(
                                            text = "Servis Et",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (activeJobs.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                activeJobs.forEachIndexed { idx, job ->
                                    val secLeft = ((job.finishAtMs - nowMs) / 1000L).coerceAtLeast(0L)
                                    val statusText = if (secLeft <= 0L) "Pişti!" else "~${secLeft} sn"
                                    Surface(
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${job.label} · $statusText",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (idx == 0) {
                                                Surface(
                                                    color = MaterialTheme.colorScheme.tertiary,
                                                    shape = RoundedCornerShape(8.dp),
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .clickable {
                                                            onDismiss()
                                                            onStir()
                                                        }
                                                        .testTag("stove_stir_btn")
                                                ) {
                                                    Text(
                                                        text = "Karıştır",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onTertiary,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { step = "cook" }
                                    .testTag("stove_cook_btn")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(vertical = 18.dp, horizontal = 10.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Restaurant,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Text(
                                        text = "Pişir",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }

                            Surface(
                                color = if (readyMeals.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { step = "serve" }
                                    .testTag("stove_serve_btn")
                            ) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    if (readyMeals.isNotEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(8.dp)
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.tertiary)
                                        )
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 18.dp, horizontal = 10.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = if (readyMeals.isNotEmpty()) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(26.dp)
                                        )
                                        Text(
                                            text = if (readyMeals.isNotEmpty()) "Servis (${readyMeals.size})" else "Servis",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (readyMeals.isNotEmpty()) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            }
                        }

                        if (counterServings > 0) {
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onEatCounter()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("stove_eat_counter_btn")
                            ) {
                                Text("Tezgahtaki Yemeği Ye ($counterServings)")
                            }
                        }
                    }

                    "cook" -> {
                        val waterInfo = if (chat.kitchenBarrelWater > 0L) {
                            "Su fıçısı: ${chat.kitchenBarrelWater}/20"
                        } else {
                            "Su fıçısı boş"
                        }
                        Text(
                            text = waterInfo,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val rows = FarmLifeCatalog.recipes.chunked(2)
                        rows.forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { recipe ->
                                    val hasLevel = lvl >= recipe.unlockLevel
                                    val hasIngredients = recipe.ingredients.all { (id, qty) -> (chat.gardenPantry[id] ?: 0L) >= qty }
                                    val supportsFallback = recipe.id == "popcorn" || recipe.id == "lavender_tea"
                                    val canCook = hasLevel && (hasIngredients || (supportsFallback && chat.gardenSparkles >= 10L))
                                    val ingText = recipe.ingredients.entries.joinToString(" · ") { "${FarmLifeCatalog.ingredientLabel(it.key)}×${it.value}" }
                                    Surface(
                                        color = if (canCook) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .border(
                                                width = 1.dp,
                                                color = if (canCook) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable(enabled = canCook) { onCook(recipe) }
                                            .testTag("stove_recipe_card_${recipe.id}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = recipe.name,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    color = if (canCook) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (!hasLevel) {
                                                    Icon(
                                                        Icons.Rounded.Lock,
                                                        contentDescription = "Kilitli",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = if (hasLevel) ingText else "Sv. ${recipe.unlockLevel}",
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (hasLevel && !hasIngredients && supportsFallback) {
                                                Text(
                                                    text = "10 Parıltı ile pişir",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Text(
                                                text = "+${recipe.rewardSparkles} parıltı",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (canCook) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    "serve" -> {
                        val firstReady = readyMeals.firstOrNull()
                        if (firstReady == null) {
                            Text(
                                text = "Servise hazır yemek yok.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { step = "cook" },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Pişir")
                            }
                        } else {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${firstReady.label} hazır",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                            if (serveTargets.isEmpty()) {
                                Text(
                                    text = "Servis edilecek mobilya bulunamadı.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                serveTargets.forEach { opt ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onServe(opt.id) }
                                            .testTag("stove_serve_target_${opt.id}")
                                    ) {
                                        Text(
                                            text = opt.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

