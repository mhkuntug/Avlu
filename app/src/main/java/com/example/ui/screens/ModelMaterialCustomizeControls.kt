package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MaterialFamily
import com.example.data.model.MaterialFinish
import com.example.data.model.MaterialFinishCatalog
import com.example.data.model.MaterialRegion
import com.example.data.model.MaterialSurfaceKind
import com.example.data.model.ModelCapability
import com.example.data.model.ModelCustomSpec

/**
 * Compact, region-tabbed material and color swatch picker for Customize Mode (Paket 12).
 * Supports cross-family switching (Wood / Metal / Plastic) on structural regions while keeping
 * physically sensitive surfaces inside their natural family.
 */
@Composable
fun ModelMaterialCustomizeControls(
    capability: ModelCapability,
    draftSpecRaw: String,
    sessionKey: String,
    onUpdateDraftSpec: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val editableRegions = remember(capability.id, capability.materialRegions) {
        MaterialFinishCatalog.editableRegionsFor(capability)
    }
    if (editableRegions.isEmpty()) return

    val parsed = remember(draftSpecRaw) { ModelCustomSpec.decode(draftSpecRaw) }
    var selectedRegion by remember(sessionKey) { mutableStateOf(editableRegions.first()) }
    if (selectedRegion !in editableRegions) {
        selectedRegion = editableRegions.first()
    }

    val allowedFamilies = remember(capability.id, selectedRegion) {
        MaterialFinishCatalog.allowedFamiliesFor(capability.id, selectedRegion)
    }
    val activeRawFinishId = parsed.materials[selectedRegion.id]
    val activeFinish = remember(activeRawFinishId) {
        MaterialFinishCatalog.resolve(activeRawFinishId)
    }
    val defaultFamily = remember(capability.id, selectedRegion) {
        MaterialFinishCatalog.defaultFamilyFor(capability.id, selectedRegion) ?: allowedFamilies.first()
    }
    var selectedFamily by remember(sessionKey, selectedRegion) {
        mutableStateOf(
            activeFinish?.family?.takeIf { it in allowedFamilies } ?: defaultFamily
        )
    }
    LaunchedEffect(activeFinish?.id, allowedFamilies) {
        val f = activeFinish?.family
        if (f != null && f in allowedFamilies) {
            selectedFamily = f
        } else if (selectedFamily !in allowedFamilies) {
            selectedFamily = defaultFamily
        }
    }

    val swatches = remember(selectedFamily) {
        MaterialFinishCatalog.finishesInFamily(selectedFamily)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Region tabs + optional compact per-region reset button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                editableRegions.forEach { region ->
                    val isCustomized = parsed.materials.containsKey(region.id)
                    RegionTabChip(
                        region = region,
                        selected = region == selectedRegion,
                        customized = isCustomized,
                        onClick = { selectedRegion = region }
                    )
                }
            }
            if (activeRawFinishId != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .testTag("material_reset_region")
                        .clickable {
                            onUpdateDraftSpec(parsed.withoutRegionMaterial(selectedRegion).encode())
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = "Bölgeyi sıfırla",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Sıfırla",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Cross-family switch pills (only shown when region supports multiple material families)
        if (allowedFamilies.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                allowedFamilies.forEach { family ->
                    val isSel = family == selectedFamily
                    val hasActiveInFamily = activeFinish?.family == family
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = if (isSel) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .border(
                                width = if (isSel) 1.2.dp else 0.7.dp,
                                color = if (isSel) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                },
                                shape = RoundedCornerShape(7.dp)
                            )
                            .testTag("material_family_${family.id}")
                            .clickable { selectedFamily = family }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = family.label,
                                fontSize = 12.sp,
                                lineHeight = 14.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSel) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1
                            )
                            if (hasActiveInFamily) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Tactile swatch cards row
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 1.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            items(swatches, key = { it.id }) { finish ->
                val isSelected = activeFinish?.id == finish.id
                MaterialSwatchCard(
                    finish = finish,
                    selected = isSelected,
                    onClick = {
                        val nextSpec = if (isSelected) {
                            parsed.withoutRegionMaterial(selectedRegion)
                        } else {
                            parsed.withMaterial(selectedRegion, finish.id)
                        }
                        onUpdateDraftSpec(nextSpec.encode())
                    }
                )
            }
        }
    }
}

@Composable
private fun RegionTabChip(
    region: MaterialRegion,
    selected: Boolean,
    customized: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (selected) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    }
    val textColor = if (selected) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bgColor,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .border(
                width = if (selected) 1.3.dp else 0.75.dp,
                color = borderColor,
                shape = RoundedCornerShape(8.dp)
            )
            .testTag("region_tab_${region.id}")
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = region.label,
                fontSize = 13.sp,
                lineHeight = 15.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (customized) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                )
            }
        }
    }
}

@Composable
private fun MaterialSwatchCard(
    finish: MaterialFinish,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(9.dp)
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    }
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(56.dp)
            .clip(shape)
            .background(containerColor)
            .border(if (selected) 1.6.dp else 0.75.dp, borderColor, shape)
            .testTag("material_swatch_${finish.id}")
            .clickable(onClick = onClick)
            .padding(horizontal = 3.dp, vertical = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 48.dp, height = 26.dp)
                .clip(RoundedCornerShape(6.dp))
                .border(0.6.dp, Color.Black.copy(alpha = 0.14f), RoundedCornerShape(6.dp))
        ) {
            MaterialSwatchPreviewCanvas(finish = finish, modifier = Modifier.fillMaxSize())
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp)
                        .size(14.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Seçili",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(10.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = finish.label,
            fontSize = 11.sp,
            lineHeight = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun MaterialSwatchPreviewCanvas(
    finish: MaterialFinish,
    modifier: Modifier = Modifier
) {
    val base = remember(finish.hexColor, finish.alpha) {
        Color(finish.hexColor.toInt() or (0xFF shl 24))
    }
    val accent = remember(finish.accentHex, base) {
        val hex = finish.accentHex
        if (hex != null) Color(hex.toInt() or (0xFF shl 24)) else base.copy(alpha = 0.85f)
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        when (finish.surfaceKind) {
            MaterialSurfaceKind.WOOD_NATURAL,
            MaterialSurfaceKind.WOOD_CATHEDRAL,
            MaterialSurfaceKind.WOOD_PINE -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(base.copy(alpha = 1f), accent.copy(alpha = 0.92f), base)
                    )
                )
                val lines = if (finish.surfaceKind == MaterialSurfaceKind.WOOD_PINE) 5 else 4
                for (i in 1..lines) {
                    val y = h * (i / (lines + 1f))
                    val path = Path().apply {
                        moveTo(0f, y)
                        if (finish.surfaceKind == MaterialSurfaceKind.WOOD_CATHEDRAL) {
                            cubicTo(w * 0.30f, y - 3.5f, w * 0.65f, y + 3.5f, w, y - 1f)
                        } else {
                            lineTo(w, y + (if (i % 2 == 0) 1f else -1f))
                        }
                    }
                    drawPath(path, color = accent.copy(alpha = 0.42f), style = Stroke(width = 1.6f, cap = StrokeCap.Round))
                }
            }
            MaterialSurfaceKind.PAINTED_WOOD -> {
                drawRect(color = base)
                for (i in 1..2) {
                    val y = h * (i / 3f)
                    drawLine(accent.copy(alpha = 0.45f), Offset(0f, y), Offset(w, y), strokeWidth = 1.2f)
                }
            }
            MaterialSurfaceKind.METAL_POLISHED,
            MaterialSurfaceKind.METAL_BRUSHED,
            MaterialSurfaceKind.METAL_MATTE -> {
                val sheenAlpha = when (finish.surfaceKind) {
                    MaterialSurfaceKind.METAL_POLISHED -> 0.82f
                    MaterialSurfaceKind.METAL_BRUSHED -> 0.46f
                    else -> 0.22f
                }
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(base, accent.copy(alpha = sheenAlpha), base, accent.copy(alpha = sheenAlpha * 0.55f)),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    )
                )
                if (finish.surfaceKind == MaterialSurfaceKind.METAL_BRUSHED) {
                    for (i in 1..6) {
                        val y = h * (i / 7f)
                        drawLine(Color.White.copy(alpha = 0.16f), Offset(0f, y), Offset(w, y), strokeWidth = 0.9f)
                    }
                }
            }
            MaterialSurfaceKind.PLASTIC_GLOSS,
            MaterialSurfaceKind.PLASTIC_SATIN,
            MaterialSurfaceKind.PLASTIC_MATTE -> {
                drawRect(brush = Brush.verticalGradient(listOf(base, base.copy(red = (base.red * 0.92f), green = (base.green * 0.92f), blue = (base.blue * 0.92f)))))
                val hiAlpha = when (finish.surfaceKind) {
                    MaterialSurfaceKind.PLASTIC_GLOSS -> 0.65f
                    MaterialSurfaceKind.PLASTIC_SATIN -> 0.34f
                    else -> 0.14f
                }
                drawRoundRect(
                    color = Color.White.copy(alpha = hiAlpha),
                    topLeft = Offset(w * 0.12f, h * 0.14f),
                    size = Size(w * 0.42f, h * 0.18f),
                    cornerRadius = CornerRadius(h * 0.1f, h * 0.1f)
                )
            }
            MaterialSurfaceKind.FABRIC_WOVEN -> {
                drawRect(color = base)
                val step = 7f
                var x = step
                while (x < w) {
                    drawLine(accent.copy(alpha = 0.28f), Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                    x += step
                }
                var y = step
                while (y < h) {
                    drawLine(accent.copy(alpha = 0.24f), Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                    y += step
                }
            }
            MaterialSurfaceKind.FABRIC_VELVET -> {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(accent, base),
                        center = Offset(w * 0.35f, h * 0.32f),
                        radius = w * 0.85f
                    )
                )
            }
            MaterialSurfaceKind.STONE_MARBLE -> {
                drawRect(color = base)
                val vein1 = Path().apply {
                    moveTo(0f, h * 0.72f)
                    cubicTo(w * 0.28f, h * 0.40f, w * 0.62f, h * 0.65f, w, h * 0.20f)
                }
                val vein2 = Path().apply {
                    moveTo(w * 0.18f, 0f)
                    cubicTo(w * 0.45f, h * 0.35f, w * 0.70f, h * 0.78f, w * 0.92f, h)
                }
                drawPath(vein1, color = accent.copy(alpha = 0.58f), style = Stroke(width = 1.6f))
                drawPath(vein2, color = accent.copy(alpha = 0.36f), style = Stroke(width = 1.0f))
            }
            MaterialSurfaceKind.STONE_ASHLAR -> {
                drawRect(color = base)
                drawLine(accent.copy(alpha = 0.48f), Offset(0f, h * 0.5f), Offset(w, h * 0.5f), strokeWidth = 1.2f)
                drawLine(accent.copy(alpha = 0.42f), Offset(w * 0.42f, 0f), Offset(w * 0.42f, h * 0.5f), strokeWidth = 1.2f)
                drawLine(accent.copy(alpha = 0.42f), Offset(w * 0.70f, h * 0.5f), Offset(w * 0.70f, h), strokeWidth = 1.2f)
            }
            MaterialSurfaceKind.CERAMIC_GLAZED -> {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(base, accent.copy(alpha = 0.45f), base),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    )
                )
                drawLine(
                    color = Color.White.copy(alpha = (finish.gloss * 0.75f).coerceIn(0.18f, 0.72f)),
                    start = Offset(w * 0.14f, h * 0.18f),
                    end = Offset(w * 0.42f, h * 0.18f),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )
            }
            MaterialSurfaceKind.GLASS_CLEAR,
            MaterialSurfaceKind.GLASS_FROSTED,
            MaterialSurfaceKind.GLASS_TINTED -> {
                val tile = 8f
                val lightBg = Color(0xFFF2F4F7)
                val darkBg = Color(0xFFD6DCE2)
                var row = 0
                var y = 0f
                while (y < h) {
                    var col = 0
                    var x = 0f
                    while (x < w) {
                        drawRect(if ((row + col) % 2 == 0) lightBg else darkBg, Offset(x, y), Size(tile, tile))
                        x += tile
                        col++
                    }
                    y += tile
                    row++
                }
                drawRect(color = base.copy(alpha = finish.alpha.coerceIn(0.24f, 0.72f)))
                drawLine(
                    color = Color.White.copy(alpha = if (finish.surfaceKind == MaterialSurfaceKind.GLASS_FROSTED) 0.40f else 0.72f),
                    start = Offset(w * 0.16f, h * 0.85f),
                    end = Offset(w * 0.56f, h * 0.12f),
                    strokeWidth = 3.2f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

/**
 * Compact 2-tab switch shown above window controls so players flip cleanly between
 * modular geometry settings (Model) and material/color finishes (Malzeme).
 */
@Composable
fun CustomizeSectionTabs(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
    firstTabLabel: String = "Model"
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        val labels = listOf(firstTabLabel to "customize_tab_model", "Malzeme" to "customize_tab_material")
        labels.forEachIndexed { idx, (label, tag) ->
            val selected = selectedTab == idx
            Surface(
                shape = RoundedCornerShape(7.dp),
                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(7.dp))
                    .testTag(tag)
                    .clickable { onSelectTab(idx) }
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = label,
                        fontSize = 13.sp,
                        lineHeight = 15.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1
                    )
                }
            }
        }
    }
}
