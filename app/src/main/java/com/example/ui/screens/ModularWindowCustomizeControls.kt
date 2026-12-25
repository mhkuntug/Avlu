package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ModelCustomSpec
import com.example.data.model.ModularWindowGeometry
import com.example.data.model.WindowSpec
import com.example.data.model.WindowStackMode
import com.example.data.model.WindowSwingDirection
import com.example.data.model.WindowType
import kotlin.math.abs

/**
 * Type-conditional modular window customization controls embedded in Customize Mode.
 * Shows only options applicable to the active [WindowType] and opening geometry.
 */
@Composable
fun ModularWindowCustomizeControls(
    draftSpecRaw: String,
    sillHeight: Float,
    outerWidth: Float = 1.24f,
    isExteriorWall: Boolean = true,
    onUpdateDraftSpec: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val parsed = ModelCustomSpec.decode(draftSpecRaw)
    val wSpec = parsed.windowSpec.clamped()
    val effectiveCurtain = wSpec.hasCurtain ?: ModularWindowGeometry.resolveDefaultCurtain(outerWidth, sillHeight)
    val effectiveFlowerbox = isExteriorWall && (
        wSpec.hasFlowerbox ?: ModularWindowGeometry.resolveDefaultFlowerbox(outerWidth, sillHeight, isExteriorWall)
        )
    val effectiveFrenchBalcony = isExteriorWall &&
        sillHeight <= ModularWindowGeometry.ACCESSORY_AUTO_MIN_SILL_M &&
        wSpec.hasFrenchBalcony

    fun commitWindowSpec(transform: (WindowSpec) -> WindowSpec) {
        val nextW = transform(wSpec).clamped()
        val encoded = parsed.copy(windowSpec = nextW).encode()
        onUpdateDraftSpec(encoded)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 186.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // 1. Pencere Tipi
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            OptionLabel("Pencere Tipi")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                WindowType.entries.forEach { t ->
                    OptionChip(
                        label = t.label,
                        selected = wSpec.type == t,
                        testTag = "window_type_${t.id}",
                        onClick = {
                            commitWindowSpec { cur ->
                                val nextH = when {
                                    t == WindowType.PANORAMIC && cur.type != WindowType.PANORAMIC && cur.horizontalBars == 1 && cur.verticalBars == 0 -> 0
                                    t == WindowType.CASEMENT && cur.type == WindowType.PANORAMIC && cur.horizontalBars == 0 && cur.verticalBars == 0 -> 1
                                    else -> cur.horizontalBars
                                }
                                cur.copy(type = t, manualPanelCount = 0, horizontalBars = nextH)
                            }
                        }
                    )
                }
            }
        }

        // 2. Panel / Kanat Sayısı
        val panelChoices: List<Int> = when (wSpec.type) {
            WindowType.CASEMENT -> listOf(0, 2, 4, 6, 8)
            WindowType.PANORAMIC -> listOf(0, 1, 2, 3, 4)
            WindowType.SLIDING -> listOf(0, 2, 3, 4, 6)
            WindowType.FOLDING -> listOf(0, 2, 3, 4, 6)
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            OptionLabel(if (wSpec.type == WindowType.CASEMENT) "Kanat Sayısı" else "Panel Sayısı")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                panelChoices.forEach { count ->
                    val text = if (count == 0) "Otomatik" else "$count"
                    OptionChip(
                        label = text,
                        selected = wSpec.manualPanelCount == count,
                        testTag = "window_panel_count_$count",
                        onClick = { commitWindowSpec { it.copy(manualPanelCount = count) } }
                    )
                }
            }
        }

        // 3. Ara Çıta Sayısı (Yatay / Dikey) & Çerçeve Kalınlığı
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BarStepper(
                label = "Yatay Çıta",
                value = wSpec.horizontalBars,
                decTag = "window_hbar_dec",
                incTag = "window_hbar_inc",
                onDecrement = { commitWindowSpec { it.copy(horizontalBars = (it.horizontalBars - 1).coerceAtLeast(0)) } },
                onIncrement = { commitWindowSpec { it.copy(horizontalBars = (it.horizontalBars + 1).coerceAtMost(4)) } },
                modifier = Modifier.weight(1f)
            )
            BarStepper(
                label = "Dikey Çıta",
                value = wSpec.verticalBars,
                decTag = "window_vbar_dec",
                incTag = "window_vbar_inc",
                onDecrement = { commitWindowSpec { it.copy(verticalBars = (it.verticalBars - 1).coerceAtLeast(0)) } },
                onIncrement = { commitWindowSpec { it.copy(verticalBars = (it.verticalBars + 1).coerceAtMost(4)) } },
                modifier = Modifier.weight(1f)
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            OptionLabel("Çerçeve Kalınlığı")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val thicknesses = listOf(0.75f to "İnce", 1.0f to "Normal", 1.35f to "Kalın")
                thicknesses.forEachIndexed { idx, (scale, name) ->
                    OptionChip(
                        label = name,
                        selected = abs(wSpec.frameThicknessScale - scale) < 0.14f,
                        testTag = "window_frame_thickness_$idx",
                        onClick = { commitWindowSpec { it.copy(frameThicknessScale = scale) } }
                    )
                }
            }
        }

        // 4. Modele özel koşulsal seçenekler
        if (wSpec.type == WindowType.PANORAMIC) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                OptionLabel("Panoramik Kanatlar")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OptionChip(
                        label = "Açılır Yanlar",
                        selected = wSpec.panoramicOpenableSides,
                        testTag = "window_panoramic_sides_openable",
                        onClick = { commitWindowSpec { it.copy(panoramicOpenableSides = true) } }
                    )
                    OptionChip(
                        label = "Tam Sabit",
                        selected = !wSpec.panoramicOpenableSides,
                        testTag = "window_panoramic_sides_fixed",
                        onClick = { commitWindowSpec { it.copy(panoramicOpenableSides = false) } }
                    )
                }
            }
        }

        if (wSpec.type == WindowType.FOLDING) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                OptionLabel("Katlanma Yönü")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    WindowStackMode.entries.forEach { mode ->
                        OptionChip(
                            label = mode.label,
                            selected = wSpec.stackMode == mode,
                            testTag = "window_stack_${mode.id}",
                            onClick = { commitWindowSpec { it.copy(stackMode = mode) } }
                        )
                    }
                }
            }
        }

        val supportsSwingDirection = wSpec.type == WindowType.CASEMENT ||
            wSpec.type == WindowType.FOLDING ||
            (wSpec.type == WindowType.PANORAMIC && wSpec.panoramicOpenableSides)
        if (supportsSwingDirection) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                OptionLabel("Açılma Yönü")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    WindowSwingDirection.entries.forEach { dir ->
                        OptionChip(
                            label = "${dir.label} Açılır",
                            selected = wSpec.swingDirection == dir,
                            testTag = "window_swing_${dir.id}",
                            onClick = { commitWindowSpec { it.copy(swingDirection = dir) } }
                        )
                    }
                }
            }
        }

        // 5. Mimari eklentiler
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            OptionLabel("Mimari Eklentiler")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                OptionChip(
                    label = "Pervaz",
                    selected = wSpec.hasSill,
                    testTag = "window_addon_sill",
                    onClick = { commitWindowSpec { it.copy(hasSill = !it.hasSill) } }
                )
                OptionChip(
                    label = "Perde",
                    selected = effectiveCurtain,
                    testTag = "window_addon_curtain",
                    onClick = { commitWindowSpec { it.copy(hasCurtain = !effectiveCurtain) } }
                )
                if (isExteriorWall && sillHeight >= 0.20f) {
                    OptionChip(
                        label = "Çiçeklik",
                        selected = effectiveFlowerbox,
                        testTag = "window_addon_flowerbox",
                        onClick = { commitWindowSpec { it.copy(hasFlowerbox = !effectiveFlowerbox) } }
                    )
                }
                if (isExteriorWall && sillHeight <= ModularWindowGeometry.ACCESSORY_AUTO_MIN_SILL_M) {
                    OptionChip(
                        label = "Fransız Korkuluk",
                        selected = effectiveFrenchBalcony,
                        testTag = "window_addon_french_balcony",
                        onClick = { commitWindowSpec { it.copy(hasFrenchBalcony = !effectiveFrenchBalcony) } }
                    )
                }
            }
        }
    }
}

@Composable
private fun OptionLabel(text: String) {
    Text(
        text = text,
        fontSize = 11.sp,
        lineHeight = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun OptionChip(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .border(
                width = if (selected) 1.3.dp else 0.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                lineHeight = 14.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BarStepper(
    label: String,
    value: Int,
    decTag: String,
    incTag: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .sizeIn(minWidth = 26.dp, minHeight = 26.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onDecrement)
                    .testTag(decTag)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("-", fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 16.sp)
                }
            }
            Spacer(modifier = Modifier.width(3.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(label, fontSize = 10.sp, lineHeight = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                Text("$value", fontSize = 13.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.width(3.dp))
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .sizeIn(minWidth = 26.dp, minHeight = 26.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onIncrement)
                    .testTag(incTag)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("+", fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 16.sp)
                }
            }
        }
    }
}
