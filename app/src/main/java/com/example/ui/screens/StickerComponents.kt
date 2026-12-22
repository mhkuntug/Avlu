package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.MediaHelper
import com.example.data.local.SavedStickerEntity
import com.example.data.model.BuiltInSticker
import com.example.data.model.BuiltInStickers

@Composable
fun BuiltInStickerVisual(
    sticker: BuiltInSticker,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(if (compact) 18.dp else 24.dp),
        color = sticker.bgColor,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(if (compact) 8.dp else 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = sticker.emoji,
                fontSize = if (compact) 28.sp else 46.sp
            )
            Spacer(modifier = Modifier.height(if (compact) 2.dp else 4.dp))
            Text(
                text = sticker.label,
                style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.titleSmall,
                color = sticker.accentColor,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
fun StickerTrayPanel(
    savedStickers: List<SavedStickerEntity>,
    onSendBuiltIn: (BuiltInSticker) -> Unit,
    onSendSaved: (SavedStickerEntity) -> Unit,
    onImportWhatsAppSticker: () -> Unit,
    onDeleteSaved: (SavedStickerEntity) -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(260.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TabRow(
                    selectedTabIndex = tab,
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                    modifier = Modifier.weight(1f)
                ) {
                    Tab(
                        selected = tab == 0,
                        onClick = { tab = 0 },
                        text = { Text("Avlu Paketi") }
                    )
                    Tab(
                        selected = tab == 1,
                        onClick = { tab = 1 },
                        text = { Text("Kayıtlı (${savedStickers.size})") }
                    )
                }
                IconButton(
                    onClick = onImportWhatsAppSticker,
                    modifier = Modifier.testTag("import_whatsapp_sticker_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = "WhatsApp veya galeriden çıkartma içe aktar",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (tab == 0) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(BuiltInStickers.pack, key = { it.id }) { stk ->
                        BuiltInStickerVisual(
                            sticker = stk,
                            compact = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(82.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onSendBuiltIn(stk) }
                        )
                    }
                }
            } else {
                if (savedStickers.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Henüz kayıtlı çıkartma yok",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Sohbetteki çıkartmaya dokunup kaydedebilir ya da WhatsApp'tan .webp/.png paylaşabilirsin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(onClick = onImportWhatsAppSticker) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Çıkartma Ekle")
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        contentPadding = PaddingValues(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(savedStickers, key = { it.id }) { saved ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(82.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                    .clickable { onSendSaved(saved) }
                            ) {
                                val builtIn = BuiltInStickers.byId(saved.builtInKey)
                                if (builtIn != null) {
                                    BuiltInStickerVisual(
                                        sticker = builtIn,
                                        compact = true,
                                        modifier = Modifier.matchParentSize()
                                    )
                                } else {
                                    val bmp = remember(saved.base64Preview) {
                                        if (saved.base64Preview.length > 40) {
                                            MediaHelper.decodeBitmapFromBase64(saved.base64Preview)
                                        } else null
                                    }
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = saved.label,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .matchParentSize()
                                                .padding(6.dp)
                                        )
                                    } else {
                                        Text(
                                            text = "🌟",
                                            fontSize = 28.sp,
                                            modifier = Modifier.align(Alignment.Center)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onDeleteSaved(saved) },
                                    modifier = Modifier.align(Alignment.TopEnd)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Çıkartmayı sil",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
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
fun StickerSaveSheet(
    label: String,
    stickerId: String,
    base64Data: String,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val builtIn = BuiltInStickers.byId(stickerId)
            if (builtIn != null) {
                BuiltInStickerVisual(
                    sticker = builtIn,
                    modifier = Modifier.size(150.dp)
                )
            } else {
                val bmp = remember(base64Data) {
                    if (base64Data.length > 40) MediaHelper.decodeBitmapFromBase64(base64Data) else null
                }
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = label,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(150.dp)
                    )
                } else {
                    Text(text = "🌟", fontSize = 64.sp)
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = label.ifBlank { "WhatsApp Çıkartması" },
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Bu çıkartmayı kişisel çıkartma tepsine kaydederek tüm sohbetlerde kullanabilirsin.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = {
                    onSave()
                    onDismiss()
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("confirm_save_sticker_button")
            ) {
                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Çıkartmayı Kaydet")
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
