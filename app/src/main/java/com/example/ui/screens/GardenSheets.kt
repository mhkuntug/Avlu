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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.Grass
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.automirrored.rounded.MenuBook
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
import androidx.compose.ui.text.font.FontWeight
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
                .padding(horizontal = 12.dp)
                .padding(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Avatar & Çevrimdışı Rutin", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Sanalika tarzı karakterini seç; arkadaşın bahçeye girdiğinde seçtiğin avatarı ve çevrimdışı aktiviteni canlı görür.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // 6 avatars in 2 neat rows of 3
            GardenCatalog.avatars.chunked(3).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    row.forEach { preset ->
                        val isSelected = avatarId == preset.id
                        val bmp = atlas?.avatars?.get(preset.id)
                        Surface(
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    width = if (isSelected) 1.6.dp else 0.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { avatarId = preset.id }
                                .testTag("avatar_preset_${preset.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(modifier = Modifier.size(50.dp), contentAlignment = Alignment.Center) {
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
                                                .size(16.dp)
                                                .align(Alignment.TopEnd)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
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

            Text("Çevrimdışıyken Ne Yapsın?", style = MaterialTheme.typography.titleSmall)

            OfflineRoutine.entries.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    pair.forEach { item ->
                        val icon = when (item) {
                            OfflineRoutine.SLEEP -> Icons.Rounded.Bedtime
                            OfflineRoutine.STUDY -> Icons.AutoMirrored.Rounded.MenuBook
                            OfflineRoutine.TEA -> Icons.Rounded.LocalCafe
                            OfflineRoutine.WANDER -> Icons.Rounded.NaturePeople
                        }
                        CompactOptionPill(
                            label = item.label,
                            selected = routine == item,
                            icon = icon,
                            fontSize = 13.sp,
                            verticalPadding = 6.dp,
                            modifier = Modifier.weight(1f),
                            onClick = { routine = item }
                        )
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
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

            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        onApply(avatarId, routine, preview)
                        onDismiss()
                    }
                    .testTag("apply_avatar_button")
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                    Text(
                        "Kaydet ve Bahçeye Dön",
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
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
                .padding(horizontal = 12.dp)
                .padding(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Tohum Seç", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Bahçe Parıltısı: $availableSparkles · Verimli toprakta +15 hasat bonusu kazanırsın.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GardenCatalog.plants.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        pair.forEach { sp ->
                            val affordable = availableSparkles >= sp.seedCost
                            val bmp = atlas?.crops?.get(sp.id)
                            Surface(
                                color = if (affordable) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = affordable) { onPick(sp.id) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp,
                                                contentDescription = sp.name,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Text(text = sp.emoji, fontSize = 22.sp)
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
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
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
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
                .padding(horizontal = 12.dp)
                .padding(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val rowNum = (slotIndex / 6) + 1
            val colNum = (slotIndex % 6) + 1
            if (plot == null) {
                Text("Çimen Karesi ($rowNum,$colNum)", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Bu kare henüz işlenmemiş. Önce kazmayla toprağı aç, dilersen tırmıkla verimli hale getirip tohum ek.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(onClick = { onTillOrClear(); onDismiss() }, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Construction, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Kazmayla Toprağı Aç")
                }
            } else if (plot.species.isBlank()) {
                val isFertile = plot.soilState == "fertile"
                Text(
                    text = if (isFertile) "Verimli Toprak ($rowNum,$colNum)" else "Kazılmış Toprak ($rowNum,$colNum)",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = if (isFertile) "Zenginleştirilmiş toprak! Burada ekinler daha hızlı büyür ve hasatta +15 bonus verir."
                    else "Doğrudan tohum ekebilir veya tırmıkla toprağı verimli hale getirebilirsin.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    if (!isFertile) {
                        Button(onClick = { onRake(); onDismiss() }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Grass, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Tırmıkla")
                        }
                    }
                    Button(onClick = { onDismiss(); onPlantClick() }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) {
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
                    Box(modifier = Modifier.size(50.dp), contentAlignment = Alignment.Center) {
                        if (bmp != null) {
                            Image(bitmap = bmp, contentDescription = species.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(species.name, style = MaterialTheme.typography.titleLarge)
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
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Durum: ${health.state.label}", style = MaterialTheme.typography.labelLarge)
                            Text("Son su: ${hrs} sa önce", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        LinearProgressIndicator(
                            progress = { (1f - (health.hoursSinceWater / 96.0).toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(6.dp))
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

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    when {
                        health.state == CropHealthState.WITHERED -> {
                            Button(onClick = { onTillOrClear(); onDismiss() }, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Rounded.Construction, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Kazmayla Temizle")
                            }
                        }
                        plot.stage >= 3L -> {
                            val totalReward = species.harvestReward +
                                (if (plot.soilState == "fertile") 15 else 0) +
                                (if (plot.isFertilized(nowMs)) 10 else 0)
                            Button(onClick = { onHarvest(); onDismiss() }, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Hasat Et (+$totalReward)")
                            }
                        }
                        else -> {
                            Button(onClick = { onWater(); onDismiss() }, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Rounded.WaterDrop, contentDescription = null, modifier = Modifier.size(16.dp))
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
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        items(GardenCatalog.accessories, key = { it.id }) { acc ->
            val selected = selectedAccessoryId == acc.id
            val bmp = atlas?.decor?.get(acc.id)
            Surface(
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .width(82.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(
                        width = if (selected) 1.6.dp else 0.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelect(acc.id) }
            ) {
                Column(
                    modifier = Modifier.padding(5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(modifier = Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                        if (bmp != null) {
                            Image(bitmap = bmp, contentDescription = acc.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                        } else {
                            Text(text = acc.emoji, fontSize = 20.sp)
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
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
