package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ModelCustomSpec
import com.example.data.model.ModelCustomizationCatalog
import com.example.data.model.OpeningStyleCatalog

/**
 * Door/window opening appearance selector: "Klasik" (legacy parametric model) plus every
 * verified CC0 GLB style for the opening kind. Selecting a style swaps the opening look
 * while keeping window stableId/materials; the renderer draws the GLB at natural dimensions.
 */
@Composable
fun OpeningStyleCustomizeControls(
    kind: String,
    draftSpecRaw: String,
    onUpdateDraftSpec: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val parsed = ModelCustomSpec.decode(draftSpecRaw)
    val activeId = OpeningStyleCatalog.validStyleId(kind, parsed.openingStyle)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            "Görünüm",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CompactOptionPill(
                label = "Klasik",
                selected = activeId.isEmpty(),
                fontSize = 12.sp,
                testTag = "opening_style_param",
                onClick = {
                    if (activeId.isNotEmpty()) {
                        onUpdateDraftSpec(ModelCustomizationCatalog.withOpeningStyle(draftSpecRaw, kind, ""))
                    }
                }
            )
            OpeningStyleCatalog.stylesFor(kind).forEach { style ->
                CompactOptionPill(
                    label = style.label,
                    selected = activeId == style.id,
                    fontSize = 12.sp,
                    testTag = "opening_style_${style.id}",
                    onClick = {
                        if (activeId != style.id) {
                            onUpdateDraftSpec(ModelCustomizationCatalog.withOpeningStyle(draftSpecRaw, kind, style.id))
                        }
                    }
                )
            }
        }
    }
}
