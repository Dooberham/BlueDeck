package com.bluedeck.ui.screens

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bluedeck.data.models.AdditionalVehicleDetails
import com.bluedeck.ui.components.ActionButton
import com.bluedeck.ui.theme.AttentionColor
import com.bluedeck.viewmodel.VehicleViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DigitalKeyScreen(
    vehicleViewModel: VehicleViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val selectedVehicle by vehicleViewModel.selectedVehicle.collectAsStateWithLifecycle()
    val details = selectedVehicle?.additionalDetails
    val caps = rememberDigitalKeyDeviceCapabilities(context)
    val apps = rememberDigitalKeyAppInstallState(context)
    val vehicleName = selectedVehicle?.displayName ?: "Selected vehicle"
    val setupText = buildDigitalKeySetupText(
        vehicleName = vehicleName, details = details, capabilities = caps, appInstallState = apps
    )
    val capable = details.digitalKeyCapableFlag()
    val enrolled = details.digitalKeyEnrolledFlag()
    val phoneReady = caps.hasNfc && caps.hasBle && caps.hasSecureLockScreen
    val digitalKeyType = details?.digitalKeyType?.trim().orEmpty()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Digital Key") },
                navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp).fillMaxWidth().fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Spacer(Modifier.height(20.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Key, null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(Modifier.width(14.dp))
                    Text(
                        when {
                            enrolled -> "Key is set up"
                            capable && phoneReady -> "Ready to set up"
                            capable -> "Phone needs attention"
                            else -> "Digital Key setup assistant"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.semantics { heading() }
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    if (capable) "$vehicleName reports Digital Key support" else vehicleName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "BlueDeck is a Digital Key launchpad: it checks phone readiness, shows the vehicle-reported enrollment flags, opens the official Hyundai and Wallet apps, and gives you a copyable setup checklist.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                KeySectionTitle("Your car")
                KeyRow(Icons.Filled.DirectionsCar, "Digital Key capable", details.digitalKeyCapableLabel(), if (capable) 1 else 0)
                KeyRow(Icons.Filled.VerifiedUser, "Digital Key enrolled", details.digitalKeyEnrolledLabel(), if (enrolled) 1 else 0)
                KeyRow(Icons.Filled.Key, "Digital Key type", details?.digitalKeyType?.takeIf { it.isNotBlank() } ?: "Unknown", 0)

                KeySectionTitle("This phone")
                KeyRow(Icons.Filled.Nfc, "NFC", if (caps.hasNfc) "Ready" else "Missing", if (caps.hasNfc) 1 else 2,
                    "Required for tap-to-unlock and in-car pairing on many Hyundai Digital Key flows")
                KeyRow(Icons.Filled.Bluetooth, "Bluetooth LE", if (caps.hasBle) "Ready" else "Missing", if (caps.hasBle) 1 else 2,
                    "Used by Hyundai Digital Key 1 and some proximity and pairing flows")
                KeyRow(Icons.Filled.Sensors, "UWB", if (caps.hasUwb) "Ready" else "Missing", if (caps.hasUwb) 1 else 2,
                    "Required for passive Digital Key 2 Premium proximity unlock on supported phones")
                KeyRow(Icons.Filled.Lock, "Screen lock", if (caps.hasSecureLockScreen) "Ready" else "Missing", if (caps.hasSecureLockScreen) 1 else 2,
                    "Wallet car keys require a secure device lock on most Android phones")

                KeySectionTitle("Official apps")
                KeyRow(Icons.Filled.Apps, "MyHyundai with Bluelink", if (apps.myHyundaiInstalled) "Installed" else "Missing", if (apps.myHyundaiInstalled) 1 else 2)
                KeyRow(Icons.Filled.Key, "Hyundai Digital Key", if (apps.hyundaiDigitalKeyInstalled) "Installed" else "Missing", if (apps.hyundaiDigitalKeyInstalled) 1 else 2)
                KeyRow(Icons.Filled.Wallet, "Google Wallet", if (apps.googleWalletInstalled) "Installed" else "Missing", if (apps.googleWalletInstalled) 1 else 2)
                Spacer(Modifier.height(8.dp))
                Text(
                    "For newer Hyundai Digital Key 2 vehicles, start in MyHyundai or the vehicle head unit. For older Digital Key 1 vehicles, the standalone Hyundai Digital Key app may be required.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                KeySectionTitle(if (digitalKeyType.isNotBlank()) "Set up $digitalKeyType" else "Set up your phone as a key")
                SetupStep("1", "Make sure the physical key fob is inside the vehicle and the vehicle is on or in accessory mode.")
                SetupStep("2", "On the vehicle screen, open Setup → Vehicle → Digital Key → Smartphone Key, then choose Save, Pair, or Start Pairing.")
                SetupStep("3", "Start the matching Hyundai flow from MyHyundai, Hyundai Digital Key, or the setup prompt shown on the vehicle screen.")
                SetupStep("4", "Place the phone on the wireless charging pad or NFC reader when prompted, then finish the Wallet or Hyundai confirmation flow.")

                Spacer(Modifier.height(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionButton("Open MyHyundai", Icons.AutoMirrored.Filled.OpenInNew, primary = true) { context.openPackageOrStore(MY_HYUNDAI_PACKAGE) }
                    ActionButton("Open Hyundai Digital Key", Icons.Filled.Key, primary = false) { context.openPackageOrStore(HYUNDAI_DIGITAL_KEY_PACKAGE) }
                    ActionButton("Open Google Wallet", Icons.Filled.Wallet, primary = false) { context.openPackageOrStore(GOOGLE_WALLET_PACKAGE) }
                    ActionButton("Google Wallet car key help", Icons.AutoMirrored.Filled.HelpOutline, primary = false) { context.openUrl(GOOGLE_WALLET_CAR_KEY_HELP_URL) }
                    ActionButton("Open NFC settings", Icons.Filled.Nfc, primary = false) { context.openNfcSettings() }
                    ActionButton("Open Bluetooth settings", Icons.Filled.Bluetooth, primary = false) { context.openBluetoothSettings() }
                    ActionButton("Copy setup checklist", Icons.Filled.ContentCopy, primary = false) { context.copyToClipboard("Digital Key setup notes", setupText) }
                }

                Spacer(Modifier.height(28.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(Modifier.padding(vertical = 16.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Filled.Shield, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("Security note", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "BlueDeck cannot provision, emulate, clone, intercept, export, or store a vehicle key. Hyundai and Wallet own the actual cryptographic key enrollment and secure-element storage.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun KeySectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 28.dp, bottom = 4.dp).semantics { heading() }
    )
}

/** tone: 0 neutral, 1 good, 2 needs attention. */
@Composable
private fun KeyRow(icon: ImageVector, label: String, value: String, tone: Int, detail: String? = null) {
    val signal = when (tone) { 2 -> AttentionColor; else -> MaterialTheme.colorScheme.onSurfaceVariant }
    Column {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = signal, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(14.dp))
            val badge: @Composable () -> Unit = {
                if (tone == 2) { Icon(Icons.Filled.Warning, null, tint = signal, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)) }
                Text(value, style = MaterialTheme.typography.bodyLarge, color = if (tone == 2) signal else MaterialTheme.colorScheme.onSurface)
            }
            if (detail != null) {
                // Rows with a description keep the status next to the label, so the description keeps the full width.
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(12.dp))
                        badge()
                    }
                    Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                Column(Modifier.weight(1f)) { Text(label, style = MaterialTheme.typography.bodyLarge) }
                Spacer(Modifier.width(12.dp))
                badge()
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun SetupStep(number: String, text: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.Top) {
        Text(
            number,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(36.dp)
        )
        Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
    }
}

private data class DigitalKeyDeviceCapabilities(
    val hasNfc: Boolean,
    val hasBle: Boolean,
    val hasUwb: Boolean,
    val hasSecureLockScreen: Boolean
)

private data class DigitalKeyAppInstallState(
    val myHyundaiInstalled: Boolean,
    val hyundaiDigitalKeyInstalled: Boolean,
    val googleWalletInstalled: Boolean
)

@Composable
private fun rememberDigitalKeyDeviceCapabilities(context: Context): DigitalKeyDeviceCapabilities {
    val pm = context.packageManager
    val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as android.app.KeyguardManager
    return DigitalKeyDeviceCapabilities(
        hasNfc = pm.hasSystemFeature(PackageManager.FEATURE_NFC),
        hasBle = pm.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE),
        hasUwb = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && pm.hasSystemFeature(PackageManager.FEATURE_UWB),
        hasSecureLockScreen = keyguardManager.isDeviceSecure
    )
}

@Composable
private fun rememberDigitalKeyAppInstallState(context: Context): DigitalKeyAppInstallState {
    return DigitalKeyAppInstallState(
        myHyundaiInstalled = context.canLaunchPackage(MY_HYUNDAI_PACKAGE),
        hyundaiDigitalKeyInstalled = context.canLaunchPackage(HYUNDAI_DIGITAL_KEY_PACKAGE),
        googleWalletInstalled = context.canLaunchPackage(GOOGLE_WALLET_PACKAGE)
    )
}

private fun buildDigitalKeySetupText(
    vehicleName: String,
    details: AdditionalVehicleDetails?,
    capabilities: DigitalKeyDeviceCapabilities,
    appInstallState: DigitalKeyAppInstallState
): String = buildString {
    appendLine("Digital Key setup notes for $vehicleName")
    appendLine()
    appendLine("Vehicle-reported Digital Key capable: ${details.digitalKeyCapableLabel()}")
    appendLine("Vehicle-reported Digital Key enrolled: ${details.digitalKeyEnrolledLabel()}")
    appendLine("Vehicle-reported Digital Key type: ${details?.digitalKeyType?.takeIf { it.isNotBlank() } ?: "Unknown"}")
    appendLine()
    appendLine("Phone readiness:")
    appendLine("- NFC: ${if (capabilities.hasNfc) "Ready" else "Missing"}")
    appendLine("- Bluetooth LE: ${if (capabilities.hasBle) "Ready" else "Missing"}")
    appendLine("- UWB: ${if (capabilities.hasUwb) "Ready" else "Missing"}")
    appendLine("- Secure lock screen: ${if (capabilities.hasSecureLockScreen) "Ready" else "Missing"}")
    appendLine()
    appendLine("Installed official apps:")
    appendLine("- MyHyundai with Bluelink: ${if (appInstallState.myHyundaiInstalled) "Installed" else "Missing"}")
    appendLine("- Hyundai Digital Key: ${if (appInstallState.hyundaiDigitalKeyInstalled) "Installed" else "Missing"}")
    appendLine("- Google Wallet: ${if (appInstallState.googleWalletInstalled) "Installed" else "Missing"}")
    appendLine()
    appendLine("Setup path:")
    appendLine("1. Put the physical key fob inside the vehicle and turn the vehicle on or into accessory mode.")
    appendLine("2. On the vehicle screen, open Setup > Vehicle > Digital Key > Smartphone Key.")
    appendLine("3. Choose Save, Pair, or Start Pairing.")
    appendLine("4. Start the matching setup flow in MyHyundai, Hyundai Digital Key, or Google Wallet.")
    appendLine("5. Place the phone on the wireless charging pad/NFC reader when prompted.")
}

private fun AdditionalVehicleDetails?.digitalKeyCapableFlag(): Boolean = this?.digitalKeyCapable.isTruthyFlag()
private fun AdditionalVehicleDetails?.digitalKeyEnrolledFlag(): Boolean = this?.digitalKeyEnrolled.isTruthyFlag()
private fun AdditionalVehicleDetails?.digitalKeyCapableLabel(): String = this?.digitalKeyCapable.toStatusLabel()
private fun AdditionalVehicleDetails?.digitalKeyEnrolledLabel(): String = this?.digitalKeyEnrolled.toStatusLabel()

private fun String?.isTruthyFlag(): Boolean {
    val normalized = this?.trim()?.lowercase().orEmpty()
    return normalized in setOf("y", "yes", "true", "1", "capable", "enabled", "enrolled")
}

private fun String?.toStatusLabel(): String {
    val value = this?.trim().orEmpty()
    if (value.isBlank()) return "Unknown"
    return when (value.lowercase()) {
        "y", "yes", "true", "1" -> "Yes"
        "n", "no", "false", "0" -> "No"
        else -> value
    }
}

private fun Context.canLaunchPackage(packageName: String): Boolean {
    return packageManager.getLaunchIntentForPackage(packageName) != null
}

private fun Context.openPackageOrStore(packageName: String) {
    val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
    if (launchIntent != null) {
        startActivity(launchIntent)
        return
    }
    try {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")))
    } catch (_: ActivityNotFoundException) {
        openUrl("https://play.google.com/store/apps/details?id=$packageName")
    }
}

private fun Context.openUrl(url: String) {
    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
}

private fun Context.openNfcSettings() {
    try {
        startActivity(Intent(Settings.ACTION_NFC_SETTINGS))
    } catch (_: ActivityNotFoundException) {
        startActivity(Intent(Settings.ACTION_SETTINGS))
    }
}

private fun Context.openBluetoothSettings() {
    try {
        startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
    } catch (_: ActivityNotFoundException) {
        startActivity(Intent(Settings.ACTION_SETTINGS))
    }
}

private fun Context.copyToClipboard(label: String, text: String) {
    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(this, "Digital Key setup notes copied", Toast.LENGTH_SHORT).show()
}

private const val MY_HYUNDAI_PACKAGE = "com.stationdm.bluelink"
private const val HYUNDAI_DIGITAL_KEY_PACKAGE = "com.hyundaiusa.hyundai.digitalcarkey"
private const val GOOGLE_WALLET_PACKAGE = "com.google.android.apps.walletnfcrel"
private const val GOOGLE_WALLET_CAR_KEY_HELP_URL = "https://support.google.com/wallet/answer/12060041"
