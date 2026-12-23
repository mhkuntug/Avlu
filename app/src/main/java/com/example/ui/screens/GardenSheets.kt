package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.Grass
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NaturePeople
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CropHealthState
import com.example.data.model.GardenCatalog
import com.example.data.model.GardenClockEngine
import com.example.data.model.GardenPlot
import com.example.data.model.isFertilized
import com.example.data.model.OfflineRoutine
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarmAvatarPickerSheet(
    atlas: FarmSpriteAtlas?,
    selectedAvatarId: String,
    selectedRoutine: OfflineRoutine,
    previewOffline: Boolean,
    onApply: (avatarId: String, routine: OfflineRoutine, previewOffline: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var avatarId by remember { mutableStateOf(selectedAvatarId) }
    var routine by remember { mutableStateOf(selectedRoutine) }
    var preview by remember { mutableStateOf(previewOffline) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Avatar & Çevrimdışı Rutin", style = MaterialTheme.typography.headlineMedium)
            Text(
                text = "Sanalika tarzı karakterini seç; arkadaşın bahçeye girdiğinde seçtiğin avatarı ve çevrimdışı aktiviteni canlı görür.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // 6 avatars in 2 neat rows of 3
            GardenCatalog.avatars.chunked(3).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    row.forEach { preset ->
                        val isSelected = avatarId == preset.id
                        val bmp = atlas?.avatars?.get(preset.id)
                        Surface(
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(20.dp))
                                .border(
                                    width = if (isSelected) 2.dp else 0.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    shape = RoundedCornerShape(20.dp)
                                )
                                .clickable { avatarId = preset.id }
                                .testTag("avatar_preset_${preset.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(modifier = Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = preset.name,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Seçili",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .size(18.dp)
                                                .align(Alignment.TopEnd)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = preset.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
            Text("Çevrimdışıyken Ne Yapsın?", style = MaterialTheme.typography.titleSmall)

            OfflineRoutine.entries.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { item ->
                        val icon = when (item) {
                            OfflineRoutine.SLEEP -> Icons.Rounded.Bedtime
                            OfflineRoutine.STUDY -> Icons.Rounded.MenuBook
                            OfflineRoutine.TEA -> Icons.Rounded.LocalCafe
                            OfflineRoutine.WANDER -> Icons.Rounded.NaturePeople
                        }
                        FilterChip(
                            selected = routine == item,
                            onClick = { routine = item },
                            leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Çevrimdışı Önizle", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = "Şimdi seçtiğin köşeye gidip dinlenme moduna geçsin",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = preview, onCheckedChange = { preview = it })
                }
            }

            Button(
                onClick = {
                    onApply(avatarId, routine, preview)
                    onDismiss()
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("apply_avatar_button")
            ) {
                Text("Kaydet ve Bahçeye Dön")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarmSeedPickerSheet(
    atlas: FarmSpriteAtlas?,
    availableSparkles: Long,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Tohum Seç", style = MaterialTheme.typography.headlineMedium)
            Text(
                text = "Bahçe Parıltısı: $availableSparkles · Verimli toprakta +15 hasat bonusu kazanırsın.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            GardenCatalog.plants.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { sp ->
                        val affordable = availableSparkles >= sp.seedCost
                        val bmp = atlas?.crops?.get(sp.id)
                        Surface(
                            color = if (affordable) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(enabled = affordable) { onPick(sp.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.size(46.dp), contentAlignment = Alignment.Center) {
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = sp.name,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Text(text = sp.emoji, fontSize = 26.sp)
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(sp.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                    Text(
                                        text = if (sp.seedCost == 0) "Ücretsiz · +${sp.harvestReward}" else "${sp.seedCost} parıltı · +${sp.harvestReward}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarmPlotInspectorSheet(
    atlas: FarmSpriteAtlas?,
    slotIndex: Int,
    plot: GardenPlot?,
    nowMs: Long,
    onWater: () -> Unit,
    onHarvest: () -> Unit,
    onRake: () -> Unit,
    onTillOrClear: () -> Unit,
    onPlantClick: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val rowNum = (slotIndex / 6) + 1
            val colNum = (slotIndex % 6) + 1
            if (plot == null) {
                Text("Çimen Karesi ($rowNum,$colNum)", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "Bu kare henüz işlenmemiş. Önce kazmayla toprağı aç, dilersen tırmıkla verimli hale getirip tohum ek.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(onClick = { onTillOrClear(); onDismiss() }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Construction, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Kazmayla Toprağı Aç")
                }
            } else if (plot.species.isBlank()) {
                val isFertile = plot.soilState == "fertile"
                Text(
                    text = if (isFertile) "Verimli Toprak ($rowNum,$colNum)" else "Kazılmış Toprak ($rowNum,$colNum)",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = if (isFertile) "Zenginleştirilmiş toprak! Burada ekinler daha hızlı büyür ve hasatta +15 bonus verir."
                    else "Doğrudan tohum ekebilir veya tırmıkla toprağı verimli hale getirebilirsin.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    if (!isFertile) {
                        Button(onClick = { onRake(); onDismiss() }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Grass, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tırmıkla")
                        }
                    }
                    Button(onClick = { onDismiss(); onPlantClick() }, modifier = Modifier.weight(1f)) {
                        Text("Tohum Ek")
                    }
                }
            } else {
                val species = GardenCatalog.plantById(plot.species)
                val health = GardenClockEngine.evaluatePlotHealth(plot, nowMs)
                val stageName = GardenCatalog.stageNames.getOrElse(plot.stage.toInt()) { "Büyüyor" }
                val bmp = atlas?.crops?.get(plot.species)
                val hrs = health.hoursSinceWater.roundToInt()

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                        if (bmp != null) {
                            Image(bitmap = bmp, contentDescription = species.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(species.name, style = MaterialTheme.typography.headlineMedium)
                        val fertileSuffix = buildString {
                            append(if (plot.soilState == "fertile") "Verimli toprak" else "Normal toprak")
                            if (plot.isFertilized(nowMs)) append(" · Gübreli")
                        }
                        Text(
                            text = "$stageName · $fertileSuffix",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Durum: ${health.state.label}", style = MaterialTheme.typography.labelLarge)
                            Text("Son su: ${hrs} sa önce", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        LinearProgressIndicator(
                            progress = { (1f - (health.hoursSinceWater / 96.0).toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp))
                        )
                        Text(
                            text = when (health.state) {
                                CropHealthState.FRESH -> "Gelişim sürüyor. ${health.hoursUntilNextStage.roundToInt()} sa içinde sulamazsan gelişim durur."
                                CropHealthState.PAUSED -> "1 gün sulanmadı: gelişim durdu. ${health.hoursUntilNextStage.roundToInt()} sa sonra rengi solmaya başlar."
                                CropHealthState.FADING -> "2. gün susuz: renkler soluyor! Şimdi sularsan canlanır."
                                CropHealthState.CRITICAL -> "3. gün susuz: kurumak üzere! 4. gün tamamen kurur."
                                CropHealthState.WITHERED -> "4. gün doldu ve ekin tamamen kurudu. Kazmayla temizleyip yeniden ekebilirsin."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    when {
                        health.state == CropHealthState.WITHERED -> {
                            Button(onClick = { onTillOrClear(); onDismiss() }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Rounded.Construction, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Kazmayla Temizle")
                            }
                        }
                        plot.stage >= 3L -> {
                            val totalReward = species.harvestReward +
                                (if (plot.soilState == "fertile") 15 else 0) +
                                (if (plot.isFertilized(nowMs)) 10 else 0)
                            Button(onClick = { onHarvest(); onDismiss() }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Hasat Et (+$totalReward)")
                            }
                        }
                        else -> {
                            Button(onClick = { onWater(); onDismiss() }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Rounded.WaterDrop, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("İbrikle Sula (+5 parıltı)")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DecorTrayStrip(
    atlas: FarmSpriteAtlas?,
    selectedAccessoryId: String,
    onSelect: (String) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(GardenCatalog.accessories, key = { it.id }) { acc ->
            val selected = selectedAccessoryId == acc.id
            val bmp = atlas?.decor?.get(acc.id)
            Surface(
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .width(96.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(
                        width = if (selected) 2.dp else 0.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable { onSelect(acc.id) }
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                        if (bmp != null) {
                            Image(bitmap = bmp, contentDescription = acc.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                        } else {
                            Text(text = acc.emoji, fontSize = 24.sp)
                        }
                    }
                    Text(
                        text = acc.name,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (acc.cost == 0) "Ücretsiz" else "${acc.cost} parıltı",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
