package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ApplianceMutationResult
import com.example.data.model.BarStoolMutationResult
import com.example.data.model.BarStoolStyle
import com.example.data.model.KitchenApplianceKind
import com.example.data.model.ModelCustomSpec
import com.example.data.model.ModularKitchenRules
import java.util.Locale

/**
 * M5 Modular Kitchen & American Bar customization panel embedded inside Customize Mode.
 * Allows adding/moving/removing built-in appliances on `kitchen_counter` and adding/removing/
 * styling/repositioning individual stools on `kitchen_bar`.
 */
@Composable
fun ModularKitchenCustomizeControls(
    isCounter: Boolean,
    draftSpecRaw: String,
    decorLevel: Int = 1,
    occupiedStoolIds: Set<String> = emptySet(),
    sessionKey: String = "kitchen",
    onUpdateDraftSpec: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val parsed = remember(draftSpecRaw) { ModelCustomSpec.decode(draftSpecRaw) }
    var warningMsg by remember(sessionKey) { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val err = warningMsg
        if (err != null) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("kitchen_customize_warning")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = err,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 268.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (isCounter) {
                CounterApplianceControls(
                    parsed = parsed,
                    decorLevel = decorLevel,
                    sessionKey = sessionKey,
                    onUpdateDraftSpec = onUpdateDraftSpec,
                    onWarning = { warningMsg = it }
                )
            } else {
                BarStoolControls(
                    parsed = parsed,
                    occupiedStoolIds = occupiedStoolIds,
                    sessionKey = sessionKey,
                    onUpdateDraftSpec = onUpdateDraftSpec,
                    onWarning = { warningMsg = it }
                )
            }
        }
    }
}

@Composable
private fun CounterApplianceControls(
    parsed: ModelCustomSpec,
    decorLevel: Int,
    sessionKey: String,
    onUpdateDraftSpec: (String) -> Unit,
    onWarning: (String?) -> Unit
) {
    val counterWidth = ModularKitchenRules.counterWidthFor(decorLevel, parsed.widthScale)
    val slots = remember(parsed.kitchenSpec, decorLevel, parsed.widthScale) {
        ModularKitchenRules.resolveCounterAppliances(parsed.kitchenSpec, decorLevel, parsed.widthScale)
    }
    var selectedSlotId by remember(sessionKey) { mutableStateOf(slots.firstOrNull()?.id) }
    val selectedSlot = slots.firstOrNull { it.id == selectedSlotId } ?: slots.firstOrNull()

    fun nextApplianceId(kind: KitchenApplianceKind): String {
        val existingIds = slots.map { it.id }.toSet()
        var idx = slots.size + 1
        while ("ap_${kind.id}_$idx" in existingIds) idx++
        return "ap_${kind.id}_$idx"
    }

    KitchenSectionLabel("Cihaz Ekle (Genişlik: ${String.format(Locale.US, "%.2f", counterWidth)} m)")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        KitchenApplianceKind.entries.forEach { kind ->
            KitchenActionChip(
                label = "+ ${kind.label}",
                selected = false,
                icon = Icons.Rounded.Add,
                testTag = "kitchen_add_${kind.id}",
                onClick = {
                    val res = ModularKitchenRules.addAppliance(
                        current = slots,
                        kind = kind,
                        counterWidth = counterWidth,
                        newId = nextApplianceId(kind)
                    )
                    when (res) {
                        is ApplianceMutationResult.Ok -> {
                            selectedSlotId = res.slotId
                            onWarning(null)
                            val nextK = parsed.kitchenSpec.copy(
                                appliances = res.appliances,
                                appliancesConfigured = true
                            )
                            onUpdateDraftSpec(parsed.copy(kitchenSpec = nextK).encode())
                        }
                        is ApplianceMutationResult.Rejected -> onWarning(res.reason)
                    }
                }
            )
        }
    }

    KitchenSectionLabel("Yerleşik Cihazlar (${slots.size})")
    if (slots.isEmpty()) {
        Text(
            text = "Tezgâhta cihaz yok. Yukarıdan ocak, lavabo, fırın veya makine ekleyebilirsin.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            slots.forEach { slot ->
                val isSelected = selectedSlot?.id == slot.id
                KitchenActionChip(
                    label = "${slot.kind.label} (${formatOffsetM(slot.offsetX)})",
                    selected = isSelected,
                    testTag = "kitchen_slot_${slot.id}",
                    onClick = {
                        selectedSlotId = slot.id
                        onWarning(null)
                    }
                )
            }
        }
    }

    if (selectedSlot != null) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KitchenActionChip(
                label = "Sola",
                selected = false,
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                testTag = "kitchen_slot_move_left",
                onClick = {
                    val res = ModularKitchenRules.moveAppliance(
                        current = slots,
                        slotId = selectedSlot.id,
                        desiredOffsetX = selectedSlot.offsetX - 0.20f,
                        counterWidth = counterWidth
                    )
                    when (res) {
                        is ApplianceMutationResult.Ok -> {
                            onWarning(null)
                            onUpdateDraftSpec(
                                parsed.copy(
                                    kitchenSpec = parsed.kitchenSpec.copy(
                                        appliances = res.appliances,
                                        appliancesConfigured = true
                                    )
                                ).encode()
                            )
                        }
                        is ApplianceMutationResult.Rejected -> onWarning(res.reason)
                    }
                }
            )
            KitchenActionChip(
                label = "Sağa",
                selected = false,
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                testTag = "kitchen_slot_move_right",
                onClick = {
                    val res = ModularKitchenRules.moveAppliance(
                        current = slots,
                        slotId = selectedSlot.id,
                        desiredOffsetX = selectedSlot.offsetX + 0.20f,
                        counterWidth = counterWidth
                    )
                    when (res) {
                        is ApplianceMutationResult.Ok -> {
                            onWarning(null)
                            onUpdateDraftSpec(
                                parsed.copy(
                                    kitchenSpec = parsed.kitchenSpec.copy(
                                        appliances = res.appliances,
                                        appliancesConfigured = true
                                    )
                                ).encode()
                            )
                        }
                        is ApplianceMutationResult.Rejected -> onWarning(res.reason)
                    }
                }
            )
            KitchenActionChip(
                label = "Kaldır",
                selected = false,
                isDestructive = true,
                icon = Icons.Rounded.DeleteOutline,
                testTag = "kitchen_slot_remove",
                onClick = {
                    val remaining = ModularKitchenRules.removeAppliance(slots, selectedSlot.id)
                    selectedSlotId = remaining.firstOrNull()?.id
                    onWarning(null)
                    onUpdateDraftSpec(
                        parsed.copy(
                            kitchenSpec = parsed.kitchenSpec.copy(
                                appliances = remaining,
                                appliancesConfigured = true
                            )
                        ).encode()
                    )
                }
            )
        }
    }
}

@Composable
private fun BarStoolControls(
    parsed: ModelCustomSpec,
    occupiedStoolIds: Set<String>,
    sessionKey: String,
    onUpdateDraftSpec: (String) -> Unit,
    onWarning: (String?) -> Unit
) {
    val barWidth = ModularKitchenRules.barWidthFor(parsed.widthScale)
    val stools = remember(parsed.kitchenSpec, barWidth) {
        ModularKitchenRules.resolveBarStools(parsed.kitchenSpec, barWidth)
    }
    var selectedStoolId by remember(sessionKey) { mutableStateOf(stools.firstOrNull()?.id) }
    val selectedStool = stools.firstOrNull { it.id == selectedStoolId } ?: stools.firstOrNull()

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        KitchenSectionLabel("Tabureler (${stools.size}/${ModularKitchenRules.MAX_BAR_STOOLS})")
        KitchenActionChip(
            label = "+ Tabure",
            selected = false,
            icon = Icons.Rounded.Add,
            testTag = "bar_add_stool_btn",
            onClick = {
                val res = ModularKitchenRules.addBarStool(parsed.kitchenSpec, barWidth)
                when (res) {
                    is BarStoolMutationResult.Ok -> {
                        val added = res.stools.firstOrNull { candidate -> stools.none { it.id == candidate.id } }
                        if (added != null) selectedStoolId = added.id
                        onWarning(null)
                        onUpdateDraftSpec(
                            parsed.copy(
                                kitchenSpec = parsed.kitchenSpec.copy(stools = res.stools)
                            ).encode()
                        )
                    }
                    is BarStoolMutationResult.Rejected -> onWarning(res.reason)
                }
            }
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        stools.forEachIndexed { idx, st ->
            val isSelected = selectedStool?.id == st.id
            val isOccupied = st.id in occupiedStoolIds
            KitchenActionChip(
                label = "#${idx + 1} (${formatOffsetM(st.offsetX)})",
                selected = isSelected,
                showOccupiedDot = isOccupied,
                testTag = "bar_stool_${st.id}",
                onClick = {
                    selectedStoolId = st.id
                    onWarning(null)
                }
            )
        }
    }

    if (selectedStool != null) {
        KitchenSectionLabel("Tabure Stili")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            BarStoolStyle.entries.forEach { style ->
                KitchenActionChip(
                    label = style.label,
                    selected = selectedStool.style == style,
                    testTag = "bar_stool_style_${style.id}",
                    onClick = {
                        val res = ModularKitchenRules.updateBarStoolStyle(
                            spec = parsed.kitchenSpec,
                            stoolId = selectedStool.id,
                            barWidth = barWidth,
                            newStyle = style
                        )
                        when (res) {
                            is BarStoolMutationResult.Ok -> {
                                onWarning(null)
                                onUpdateDraftSpec(
                                    parsed.copy(
                                        kitchenSpec = parsed.kitchenSpec.copy(stools = res.stools)
                                    ).encode()
                                )
                            }
                            is BarStoolMutationResult.Rejected -> onWarning(res.reason)
                        }
                    }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KitchenActionChip(
                label = "Sola",
                selected = false,
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                testTag = "bar_stool_move_left",
                onClick = {
                    val res = ModularKitchenRules.moveBarStool(
                        spec = parsed.kitchenSpec,
                        stoolId = selectedStool.id,
                        barWidth = barWidth,
                        desiredOffsetX = selectedStool.offsetX - 0.18f
                    )
                    when (res) {
                        is BarStoolMutationResult.Ok -> {
                            onWarning(null)
                            onUpdateDraftSpec(
                                parsed.copy(
                                    kitchenSpec = parsed.kitchenSpec.copy(stools = res.stools)
                                ).encode()
                            )
                        }
                        is BarStoolMutationResult.Rejected -> onWarning(res.reason)
                    }
                }
            )
            KitchenActionChip(
                label = "Sağa",
                selected = false,
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                testTag = "bar_stool_move_right",
                onClick = {
                    val res = ModularKitchenRules.moveBarStool(
                        spec = parsed.kitchenSpec,
                        stoolId = selectedStool.id,
                        barWidth = barWidth,
                        desiredOffsetX = selectedStool.offsetX + 0.18f
                    )
                    when (res) {
                        is BarStoolMutationResult.Ok -> {
                            onWarning(null)
                            onUpdateDraftSpec(
                                parsed.copy(
                                    kitchenSpec = parsed.kitchenSpec.copy(stools = res.stools)
                                ).encode()
                            )
                        }
                        is BarStoolMutationResult.Rejected -> onWarning(res.reason)
                    }
                }
            )
            KitchenActionChip(
                label = "Kaldır",
                selected = false,
                isDestructive = true,
                icon = Icons.Rounded.DeleteOutline,
                testTag = "bar_stool_remove",
                onClick = {
                    val res = ModularKitchenRules.removeBarStool(
                        spec = parsed.kitchenSpec,
                        stoolId = selectedStool.id,
                        barWidth = barWidth,
                        occupiedStoolIds = occupiedStoolIds
                    )
                    when (res) {
                        is BarStoolMutationResult.Ok -> {
                            selectedStoolId = res.stools.firstOrNull()?.id
                            onWarning(null)
                            onUpdateDraftSpec(
                                parsed.copy(
                                    kitchenSpec = parsed.kitchenSpec.copy(stools = res.stools)
                                ).encode()
                            )
                        }
                        is BarStoolMutationResult.Rejected -> onWarning(res.reason)
                    }
                }
            )
        }
    }
}

@Composable
private fun KitchenSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun KitchenActionChip(
    label: String,
    selected: Boolean,
    testTag: String,
    icon: ImageVector? = null,
    isDestructive: Boolean = false,
    showOccupiedDot: Boolean = false,
    onClick: () -> Unit
) {
    val bgColor = when {
        selected -> MaterialTheme.colorScheme.primaryContainer
        isDestructive -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = when {
        selected -> MaterialTheme.colorScheme.onPrimaryContainer
        isDestructive -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .border(
                width = if (selected) 1.3.dp else 0.7.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (showOccupiedDot) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(MaterialTheme.colorScheme.tertiary, CircleShape)
                )
            }
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                fontSize = 12.sp,
                lineHeight = 14.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun formatOffsetM(offsetX: Float): String =
    String.format(Locale.US, "%+.2fm", offsetX)
