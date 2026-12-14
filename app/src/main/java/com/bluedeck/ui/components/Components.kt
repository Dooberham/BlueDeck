package com.bluedeck.ui.components

import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import com.bluedeck.ui.theme.HeatColor
import com.bluedeck.ui.theme.VentColor
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp


// ── Section card wrapper ──────────────────────────────────────────────────────

@Composable
fun ControlSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(16.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(12.dp))
        content()
    }
}

// ── On/off toggle row ─────────────────────────────────────────────────────────

@Composable
fun ToggleControlRow(
    label: String,
    icon: ImageVector,
    checked: Boolean,
    onChecked: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChecked),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(14.dp))
            Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = null)
    }
}

// ── Seat heat / vent level selector ─────────────────────────────────────────

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun SeatHeatSelector(
    label: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    ventCapable: Boolean = true
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
            Text(
                seatClimateLabel(value),
                style = MaterialTheme.typography.labelMedium,
                color = when (value) {
                    6, 7, 8 -> HeatColor
                    3, 4, 5 -> VentColor
                    else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                },
                fontWeight = FontWeight.SemiBold
            )
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            val options = buildList {
                add(2 to "Off")
                add(6 to "Heat L")
                add(7 to "Heat M")
                add(8 to "Heat H")
                if (ventCapable) {
                    add(3 to "Vent L")
                    add(4 to "Vent M")
                    add(5 to "Vent H")
                }
            }
            options.forEach { (level, lbl) ->
                val selected = value == level || (value == 0 && level == 2)
                FilterChip(
                    selected = selected,
                    onClick = { onValueChange(level) },
                    label = { Text(lbl, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = when (level) {
                            6, 7, 8 -> HeatColor.copy(alpha = 0.25f)
                            3, 4, 5 -> VentColor.copy(alpha = 0.25f)
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        },
                        selectedLabelColor = when (level) {
                            6, 7, 8 -> HeatColor
                            3, 4, 5 -> VentColor
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                    )
                )
            }
        }
    }
}

fun seatClimateLabel(value: Int): String = when (value) {
    6 -> "Heat Low"
    7 -> "Heat Medium"
    8 -> "Heat High"
    3 -> "Vent Low"
    4 -> "Vent Medium"
    5 -> "Vent High"
    0, 2 -> "Off"
    else -> "Level $value"
}


/** Flat settings group: a heading, then rows separated by hairlines. No card; the rows are the controls. */
@Composable
fun SettingsSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (title.isNotEmpty()) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .padding(top = 28.dp, bottom = 4.dp)
                    .semantics { heading() }
            )
        }
        content()
    }
}
