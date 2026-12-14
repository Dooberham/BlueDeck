package com.bluedeck.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.shape.RoundedCornerShape
import com.bluedeck.data.obd.Aux12vState
import com.bluedeck.ui.components.ActionButton
import com.bluedeck.ui.theme.AttentionColor
import com.bluedeck.ui.theme.ChargingGreen
import com.bluedeck.ui.theme.ErrorRed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bluedeck.data.obd.ObdConnectionState
import com.bluedeck.data.obd.ObdTransportType
import com.bluedeck.data.obd.db.ObdSessionEntity
import com.bluedeck.viewmodel.ObdViewModel
import com.bluedeck.viewmodel.VehicleViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ObdDiagnosticsScreen(
    onNavigateBack: () -> Unit,
    vehicleViewModel: VehicleViewModel = hiltViewModel(),
    obdViewModel: ObdViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val connectionState by obdViewModel.connectionState.collectAsStateWithLifecycle()
    val snapshot by obdViewModel.latestSnapshot.collectAsStateWithLifecycle()
    val sessions by obdViewModel.sessions.collectAsStateWithLifecycle()
    val config by obdViewModel.adapterConfig.collectAsStateWithLifecycle()
    val statusMessage by obdViewModel.statusMessage.collectAsStateWithLifecycle()
    val selectedVehicle by vehicleViewModel.selectedVehicle.collectAsStateWithLifecycle()

    var pendingBluetoothAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            grants[Manifest.permission.BLUETOOTH_CONNECT] == true
        val action = pendingBluetoothAction
        pendingBluetoothAction = null
        if (granted) {
            action?.invoke()
        } else {
            obdViewModel.reportStatus(
                "Bluetooth permission is required to connect to the OBD adapter"
            )
        }
    }

    fun withBluetoothPermission(action: () -> Unit) {
        if (config.transportType != ObdTransportType.BLUETOOTH) {
            action()
            return
        }
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) !=
            PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            pendingBluetoothAction = action
            btPermissionLauncher.launch(arrayOf(Manifest.permission.BLUETOOTH_CONNECT))
        } else {
            action()
        }
    }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { kotlinx.coroutines.delay(4000); obdViewModel.clearStatusMessage() }
    }

    val live = connectionState == ObdConnectionState.LOGGING || connectionState == ObdConnectionState.CONNECTED
    val adapterLabel = when (config.transportType) {
        ObdTransportType.BLUETOOTH -> config.bluetoothName ?: config.bluetoothAddress ?: "No adapter selected"
        ObdTransportType.WIFI -> "${config.wifiHost}:${config.wifiPort}"
    }
    val statusTone = when (connectionState) {
        ObdConnectionState.LOGGING -> MaterialTheme.colorScheme.onSurface
        ObdConnectionState.CONNECTED -> MaterialTheme.colorScheme.onSurface
        ObdConnectionState.ERROR -> ErrorRed
        ObdConnectionState.CONNECTING -> MaterialTheme.colorScheme.onSurfaceVariant
        ObdConnectionState.DISCONNECTED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val statusTitle = when (connectionState) {
        ObdConnectionState.LOGGING -> "Logging"
        ObdConnectionState.CONNECTED -> "Connected"
        ObdConnectionState.CONNECTING -> "Connecting"
        ObdConnectionState.ERROR -> "Connection error"
        ObdConnectionState.DISCONNECTED -> "Not connected"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("OBD diagnostics") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            statusMessage?.let { msg ->
                Snackbar { Text(msg) }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth().fillMaxHeight(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)
        ) {
            item {
                Spacer(Modifier.height(20.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        when (connectionState) {
                            ObdConnectionState.LOGGING -> Icons.Filled.FiberManualRecord
                            ObdConnectionState.ERROR -> Icons.Filled.ErrorOutline
                            ObdConnectionState.DISCONNECTED -> Icons.Filled.PowerOff
                            else -> Icons.Filled.Power
                        },
                        null, tint = statusTone, modifier = Modifier.size(32.dp)
                    )
                    Spacer(Modifier.width(14.dp))
                    Text(
                        statusTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.semantics { heading(); liveRegion = LiveRegionMode.Polite }
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    adapterLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(20.dp))
                val canConnect = connectionState == ObdConnectionState.DISCONNECTED || connectionState == ObdConnectionState.ERROR
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (canConnect || connectionState == ObdConnectionState.CONNECTING) {
                        ActionButton(
                            "Connect", Icons.Filled.Bluetooth, primary = true,
                            enabled = canConnect, loading = connectionState == ObdConnectionState.CONNECTING
                        ) { withBluetoothPermission { obdViewModel.connect() } }
                    } else {
                        if (connectionState == ObdConnectionState.LOGGING) {
                            ActionButton("Stop logging", Icons.Filled.Stop, primary = true) { obdViewModel.stopLogging() }
                        } else {
                            ActionButton("Start logging", Icons.Filled.FiberManualRecord, primary = true) {
                                withBluetoothPermission { obdViewModel.startLogging(selectedVehicle?.vin) }
                            }
                        }
                        ActionButton("Disconnect", Icons.Filled.PowerOff, primary = false) { obdViewModel.disconnect() }
                    }
                }
            }

            if (live) {
                item { ObdSection("Battery") }
                item {
                    val aux = snapshot.aux12vState
                    MetricRow(Icons.Filled.BatteryStd, "12V aux", snapshot.auxVoltageV?.let { String.format(Locale.US, "%.1f V", it) } ?: "—")
                    MetricRow(Icons.Filled.Sync, "12V state", aux.name.lowercase().replaceFirstChar { it.titlecase() },
                        tone = if (aux == Aux12vState.DISCHARGING) 1 else 0)
                    MetricRow(Icons.Filled.BatteryChargingFull, "Traction SOC", snapshot.tractionSocPercent?.let { "${it.toInt()}%" } ?: "—")
                    MetricRow(Icons.Filled.MonitorHeart, "Traction SOH", snapshot.tractionSohPercent?.let { String.format(Locale.US, "%.1f%%", it) } ?: "—",
                        tone = if ((snapshot.tractionSohPercent ?: 100.0) < 85.0) 1 else 0)
                    MetricRow(Icons.Filled.Bolt, "Charging", snapshot.isCharging?.let { if (it) "Yes" else "No" } ?: "—",
                        tone = if (snapshot.isCharging == true) 3 else 0)
                    MetricRow(Icons.Filled.Thermostat, "Temp min/max/avg", listOfNotNull(
                        snapshot.batteryTempMinC?.let { String.format(Locale.US, "%.0f", it) },
                        snapshot.batteryTempMaxC?.let { String.format(Locale.US, "%.0f", it) },
                        snapshot.batteryTempAvgC?.let { String.format(Locale.US, "%.0f", it) }
                    ).joinToString(" / ").ifBlank { "—" })
                    MetricRow(Icons.Filled.LocalFireDepartment, "Heater", snapshot.batteryHeaterState.name.lowercase().replaceFirstChar { it.titlecase() })
                }

                item { ObdSection("Cells") }
                item {
                    MetricRow(Icons.Filled.Tune, "Min / max / avg", listOfNotNull(
                        snapshot.cellVoltageMinV?.let { String.format(Locale.US, "%.3f V", it) },
                        snapshot.cellVoltageMaxV?.let { String.format(Locale.US, "%.3f V", it) },
                        snapshot.cellVoltageAvgV?.let { String.format(Locale.US, "%.3f V", it) }
                    ).joinToString(" / ").ifBlank { "—" })
                    MetricRow(Icons.Filled.SwapVert, "Deviation", snapshot.cellVoltageDeviationV?.let { String.format(Locale.US, "%.3f V", it) } ?: "—",
                        tone = if ((snapshot.cellVoltageDeviationV ?: 0.0) > 0.1) 1 else 0)
                }

                item { ObdSection("Drivetrain") }
                item {
                    MetricRow(Icons.Filled.Settings, "Front motor RPM", snapshot.frontMotorRpm?.toString() ?: "—")
                    MetricRow(Icons.Filled.Settings, "Rear motor RPM", snapshot.rearMotorRpm?.toString() ?: "—")
                }

                item { ObdSection("Lighting") }
                item {
                    if (snapshot.lightingSupported) {
                        MetricRow(Icons.Filled.StopCircle, "Brake lights", snapshot.brakeLightOn?.let { if (it) "On" else "Off" } ?: "—")
                        MetricRow(Icons.Filled.Highlight, "Headlights", snapshot.headlightOn?.let { if (it) "On" else "Off" } ?: "—")
                    } else {
                        Text(
                            "Lighting status not available on this vehicle via OBD.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            }

            item { ObdSection("Session history") }

            if (sessions.isEmpty()) {
                item {
                    Text(
                        "No OBD sessions yet. Connect an adapter and start logging while driving.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            } else {
                items(sessions, key = { it.id }) { session ->
                    SessionRow(
                        session = session,
                        label = obdViewModel.sessionLabel(session),
                        onExport = {
                            obdViewModel.exportSession(session.id) { main, cells ->
                                shareCsv(context, main)
                                cells?.let { shareCsv(context, it) }
                            }
                        },
                        onSyncDrive = { obdViewModel.syncSessionToDrive(session.id) }
                    )
                }
            }

            item { Spacer(Modifier.height(32.dp)) }
        }
        }
    }
}

@Composable
private fun ObdSection(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 28.dp, bottom = 4.dp).semantics { heading() }
    )
}

/** tone: 0 neutral, 1 needs attention, 3 active (green). */
@Composable
private fun MetricRow(icon: ImageVector, label: String, value: String, tone: Int = 0) {
    val signal = when (tone) { 1 -> AttentionColor; 3 -> ChargingGreen; else -> MaterialTheme.colorScheme.onSurfaceVariant }
    Column {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = signal, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(14.dp))
            Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(
                value,
                style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                color = if (tone == 0) MaterialTheme.colorScheme.onSurface else signal
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun SessionRow(
    session: ObdSessionEntity,
    label: String,
    onExport: () -> Unit,
    onSyncDrive: () -> Unit
) {
    Column {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Route, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.bodyLarge)
                session.vin?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (!session.driveFileId.isNullOrBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CloudDone, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Synced to Drive", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            IconButton(onClick = onExport) { Icon(Icons.Filled.FileDownload, "Export CSV") }
            IconButton(onClick = onSyncDrive) { Icon(Icons.Filled.CloudUpload, "Sync to Drive") }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

private fun shareCsv(context: android.content.Context, file: java.io.File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Export OBD log"))
}
