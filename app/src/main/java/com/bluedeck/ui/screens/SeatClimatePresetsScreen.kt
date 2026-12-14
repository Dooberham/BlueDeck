package com.bluedeck.ui.screens

import com.bluedeck.ui.components.DialogButton
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import com.bluedeck.data.models.Vehicle
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.filled.AirlineSeatReclineNormal
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Straight
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bluedeck.data.models.ClimatePreset
import com.bluedeck.data.models.ClimatePresetsStore
import com.bluedeck.data.models.MAX_CLIMATE_DURATION_MINUTES
import com.bluedeck.data.models.MIN_CLIMATE_DURATION_MINUTES
import com.bluedeck.data.models.coerceClimateDurationMinutes
import com.bluedeck.data.models.VehicleFeatureCapabilities
import com.bluedeck.data.models.resolveCapabilities
import com.bluedeck.ui.theme.HeatColor
import com.bluedeck.ui.theme.SteeringWheelIcon
import com.bluedeck.ui.theme.VentColor
import com.bluedeck.ui.theme.climateDisplayValueFromF
import com.bluedeck.ui.theme.climateFahrenheitFromDisplay
import com.bluedeck.ui.theme.climateSliderRange
import com.bluedeck.ui.theme.climateSliderSteps
import com.bluedeck.ui.theme.climateTemperatureLabelFromF
import com.bluedeck.viewmodel.VehicleViewModel


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClimatePresetsScreen(
    vehicleViewModel: VehicleViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val vehicle by vehicleViewModel.selectedVehicle.collectAsStateWithLifecycle()
    val region by vehicleViewModel.region.collectAsStateWithLifecycle()
    val temperatureUnit by vehicleViewModel.temperatureUnit.collectAsStateWithLifecycle()
    val featureCaps = remember(vehicle, region) { vehicle?.resolveCapabilities(region) }
    var presets by remember(temperatureUnit) {
        mutableStateOf(ClimatePresetsStore.load(context, temperatureUnit))
    }
    var resetDialog by remember { mutableStateOf(false) }

    fun updatePreset(index: Int, preset: ClimatePreset) {
        val updated = presets.toMutableList()
        updated[index] = preset
        presets = updated
        ClimatePresetsStore.save(context, updated)
    }

    if (resetDialog) {
        AlertDialog(
            onDismissRequest = { resetDialog = false },
            title = { Text("Reset climate presets?") },
            text = { Text("This will restore the default Warm and Cool climate presets. All Off always stops climate.") },
            confirmButton = {
                DialogButton(
                    onClick = {
                        presets = ClimatePresetsStore.defaults(temperatureUnit)
                        ClimatePresetsStore.save(context, presets)
                        resetDialog = false
                    }
                ) { Text("Reset") }
            },
            dismissButton = {
                TextButton(onClick = { resetDialog = false }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = { Text("Climate presets") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { resetDialog = true }) {
                        Icon(Icons.Filled.RestartAlt, contentDescription = "Reset presets")
                    }
                }
            )
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).imePadding(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "A preset is a one-tap start: temperature, run time, defrost, wheel and seats.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            presets.filterNot { it.stopsClimate }.forEach { preset ->
                val index = presets.indexOf(preset)
                ClimatePresetEditorCard(
                    index = index,
                    preset = preset,
                    featureCaps = featureCaps,
                    vehicle = vehicle,
                    temperatureUnit = temperatureUnit,
                    onPresetChange = { updatePreset(index, it) }
                )
            }

            ClimateOffPresetInfoCard()
        }
        }
    }
}

/** Kept for navigation call sites that still reference the old name. */
@Composable
fun SeatClimatePresetsScreen(
    vehicleViewModel: VehicleViewModel,
    onNavigateBack: () -> Unit
) = ClimatePresetsScreen(vehicleViewModel, onNavigateBack)

@Composable
private fun ClimateOffPresetInfoCard() {
    Text(
        "All Off always stops cabin climate. It can't be edited.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
    )
}

@Composable
private fun ClimatePresetEditorCard(
    index: Int,
    preset: ClimatePreset,
    featureCaps: VehicleFeatureCapabilities?,
    vehicle: Vehicle?,
    temperatureUnit: String,
    onPresetChange: (ClimatePreset) -> Unit
) {
    val displayTemp = climateDisplayValueFromF(preset.tempF, temperatureUnit)
    val range = climateSliderRange(temperatureUnit)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            OutlinedTextField(
                value = preset.name,
                onValueChange = { onPresetChange(preset.copy(name = it.take(24))) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Preset ${index + 1} name") },
                textStyle = MaterialTheme.typography.titleLarge
            )

            // temperature: the same stepper as the Climate screen
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                IconButton(
                    onClick = { onPresetChange(preset.copy(tempF = climateFahrenheitFromDisplay((displayTemp - 1).coerceAtLeast(range.start.toInt()), temperatureUnit).toString())) },
                    modifier = Modifier.size(48.dp)
                ) { Icon(Icons.Filled.ChevronLeft, "Lower temperature") }
                Text(
                    climateTemperatureLabelFromF(preset.tempF, temperatureUnit),
                    style = MaterialTheme.typography.displayMedium,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
                IconButton(
                    onClick = { onPresetChange(preset.copy(tempF = climateFahrenheitFromDisplay((displayTemp + 1).coerceAtMost(range.endInclusive.toInt()), temperatureUnit).toString())) },
                    modifier = Modifier.size(48.dp)
                ) { Icon(Icons.Filled.ChevronRight, "Raise temperature") }
            }

            PresetOptionRow("Defrost", Icons.Filled.AcUnit, preset.defrost) { onPresetChange(preset.copy(defrost = it)) }
            if (featureCaps?.showHeatedSteering != false) {
                PresetOptionRow("Steering wheel heat", SteeringWheelIcon, preset.heatedSteering) { onPresetChange(preset.copy(heatedSteering = it)) }
            }

            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Timer, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(14.dp))
                Text("Run time", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                IconButton(
                    onClick = { onPresetChange(preset.copy(durationMinutes = coerceClimateDurationMinutes(preset.durationMinutes - 5))) },
                    enabled = preset.durationMinutes > MIN_CLIMATE_DURATION_MINUTES
                ) { Icon(Icons.Filled.Remove, "Shorter") }
                Text("${preset.durationMinutes} min", style = MaterialTheme.typography.bodyLarge)
                IconButton(
                    onClick = { onPresetChange(preset.copy(durationMinutes = coerceClimateDurationMinutes(preset.durationMinutes + 5))) },
                    enabled = preset.durationMinutes < MAX_CLIMATE_DURATION_MINUTES
                ) { Icon(Icons.Filled.Add, "Longer") }
            }

            if (featureCaps == null || featureCaps.showSeatClimateControls) {
                Text("Seats", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val seatCaps = listOf(featureCaps?.driver, featureCaps?.passenger, featureCaps?.rearLeft, featureCaps?.rearRight)
                if (isIoniq5Render(vehicle)) {
                    PresetCabin(vehicle, preset, featureCaps, onPresetChange)
                } else {
                    PresetSeatMap(
                        featureCaps = featureCaps,
                        driverSeat = preset.driverSeat,
                        passengerSeat = preset.passengerSeat,
                        rearLeftSeat = preset.rearLeftSeat,
                        rearRightSeat = preset.rearRightSeat,
                        onDriverSeat = { onPresetChange(preset.copy(driverSeat = it)) },
                        onPassengerSeat = { onPresetChange(preset.copy(passengerSeat = it)) },
                        onRearLeftSeat = { onPresetChange(preset.copy(rearLeftSeat = it)) },
                        onRearRightSeat = { onPresetChange(preset.copy(rearRightSeat = it)) }
                    )
                }
            }

            Text(
                preset.summary(temperatureUnit, featureCaps),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PresetOptionRow(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** The same cabin as the Climate screen, sized to sit inside a card; tap a seat to cycle its level. */
@Composable
private fun PresetCabin(vehicle: Vehicle?, preset: ClimatePreset, caps: VehicleFeatureCapabilities?, onChange: (ClimatePreset) -> Unit) {
    val seatCaps = listOf(caps?.driver, caps?.passenger, caps?.rearLeft, caps?.rearRight)
    val codes = listOf(preset.driverSeat, preset.passengerSeat, preset.rearLeftSeat, preset.rearRightSeat)
    BoxWithConstraints(Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(12.dp))) {
        val w = maxWidth.value
        val h = 300f
        val k = minOf(w * 1.0f / TOP_W, h / 520f)
        ClimateCar(
            vehicle = vehicle,
            codes = codes,
            wheelOn = preset.heatedSteering,
            seatSupported = seatCaps.map { c -> c?.let { it.showHeat || it.showVent } != false },
            wheelSupported = caps?.showHeatedSteering != false,
            editable = true,
            place = CarPlacement(k, (w - TOP_W * k) / 2f, (h - 520f * k) / 2f - 130f * k),
            onSeat = { i ->
                val vent = seatCaps[i]?.ventCapableForSelector == true
                val next = nextPresetSeatLevel(codes[i], vent)
                onChange(
                    when (i) {
                        0 -> preset.copy(driverSeat = next)
                        1 -> preset.copy(passengerSeat = next)
                        2 -> preset.copy(rearLeftSeat = next)
                        else -> preset.copy(rearRightSeat = next)
                    }
                )
            },
            onWheel = { onChange(preset.copy(heatedSteering = !preset.heatedSteering)) }
        )
    }
}

@Composable
private fun PresetSeatMap(
    featureCaps: VehicleFeatureCapabilities?,
    driverSeat: Int,
    passengerSeat: Int,
    rearLeftSeat: Int,
    rearRightSeat: Int,
    onDriverSeat: (Int) -> Unit,
    onPassengerSeat: (Int) -> Unit,
    onRearLeftSeat: (Int) -> Unit,
    onRearRightSeat: (Int) -> Unit
) {
    val showDriver = featureCaps?.driver?.let { it.showHeat || it.showVent } ?: true
    val showPassenger = featureCaps?.passenger?.let { it.showHeat || it.showVent } ?: true
    val showRearLeft = featureCaps?.rearLeft?.let { it.showHeat || it.showVent } ?: false
    val showRearRight = featureCaps?.rearRight?.let { it.showHeat || it.showVent } ?: false
    if (!showDriver && !showPassenger && !showRearLeft && !showRearRight) return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (showDriver || showPassenger) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (showDriver) {
                    val ventCapable = featureCaps?.driver?.ventCapableForSelector ?: false
                    PresetSeatTile(
                        label = "Driver",
                        value = driverSeat,
                        ventCapable = ventCapable,
                        onClick = { onDriverSeat(nextPresetSeatLevel(driverSeat, ventCapable = ventCapable)) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (showPassenger) {
                    val ventCapable = featureCaps?.passenger?.ventCapableForSelector ?: false
                    PresetSeatTile(
                        label = "Passenger",
                        value = passengerSeat,
                        ventCapable = ventCapable,
                        onClick = { onPassengerSeat(nextPresetSeatLevel(passengerSeat, ventCapable = ventCapable)) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        if (showRearLeft || showRearRight) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (showRearLeft) {
                    val ventCapable = featureCaps?.rearLeft?.ventCapableForSelector ?: false
                    PresetSeatTile(
                        label = "Rear Left",
                        value = rearLeftSeat,
                        ventCapable = ventCapable,
                        onClick = { onRearLeftSeat(nextPresetSeatLevel(rearLeftSeat, ventCapable = ventCapable)) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (showRearRight) {
                    val ventCapable = featureCaps?.rearRight?.ventCapableForSelector ?: false
                    PresetSeatTile(
                        label = "Rear Right",
                        value = rearRightSeat,
                        ventCapable = ventCapable,
                        onClick = { onRearRightSeat(nextPresetSeatLevel(rearRightSeat, ventCapable = ventCapable)) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PresetSeatTile(
    label: String,
    value: Int,
    ventCapable: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = presetSeatColor(value)
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(72.dp),
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = if (value == 0 || value == 2) 0.06f else 0.12f),
            contentColor = accent
        )
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = when (value) {
                    6, 7, 8 -> Icons.Filled.Whatshot
                    3, 4, 5 -> Icons.Filled.AcUnit
                    else -> Icons.Filled.AirlineSeatReclineNormal
                },
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurface)
            Text(presetSeatLabel(value), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = accent)
            if (!ventCapable && value in 3..5) {
                Text("Unsupported", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

private fun nextPresetSeatLevel(current: Int, ventCapable: Boolean): Int {
    val options = if (ventCapable) listOf(2, 6, 7, 8, 3, 4, 5) else listOf(2, 6, 7, 8)
    val index = options.indexOf(current).takeIf { it >= 0 } ?: 0
    return options[(index + 1) % options.size]
}

private fun presetSeatLabel(value: Int): String = when (value) {
    6 -> "Heat Low"
    7 -> "Heat Med"
    8 -> "Heat High"
    3 -> "Vent Low"
    4 -> "Vent Med"
    5 -> "Vent High"
    0, 2 -> "Off"
    else -> "Level $value"
}

@Composable
private fun presetSeatColor(value: Int): Color = when (value) {
    6, 7, 8 -> HeatColor
    3, 4, 5 -> VentColor
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

private fun ClimatePreset.summary(
    temperatureUnit: String,
    featureCaps: VehicleFeatureCapabilities?
): String {
    val parts = mutableListOf(
        climateTemperatureLabelFromF(tempF, temperatureUnit),
        "${durationMinutes} min"
    )
    if (defrost) parts += "Defrost"
    if (heatedSteering && featureCaps?.showHeatedSteering != false) parts += "Heated wheel"
    val seats = listOf(
        "Driver" to driverSeat,
        "Passenger" to passengerSeat,
        "Rear L" to rearLeftSeat,
        "Rear R" to rearRightSeat
    ).filter { (_, value) -> value != 0 && value != 2 }
    if (seats.isEmpty()) {
        parts += "Seats off"
    } else {
        parts += seats.joinToString { (seat, value) -> "$seat ${presetSeatLabel(value)}" }
    }
    return parts.joinToString(" · ")
}
