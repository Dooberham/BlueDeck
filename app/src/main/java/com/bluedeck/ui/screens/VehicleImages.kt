package com.bluedeck.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.bluedeck.R
import com.bluedeck.data.models.Vehicle
import java.util.Locale

// Model detection from VIN / model text -> bundled vehicle picture. Extracted from the retired classic dashboard.

private enum class DashboardVehicleImageProfile(
    val drawableRes: Int,
    val label: String
) {
    IONIQ_9(R.drawable.vehicle_ioniq_9_blue, "IONIQ 9"),
    IONIQ_5(R.drawable.vehicle_ioniq_5_blue, "IONIQ 5"),
    IONIQ_6(R.drawable.vehicle_ioniq_6_black, "IONIQ 6"),
    KONA_ELECTRIC(R.drawable.vehicle_kona_orange, "Kona Electric"),
    ELANTRA(R.drawable.vehicle_elantra_blue, "Elantra"),
    SONATA(R.drawable.vehicle_sonata_white, "Sonata"),
    TUCSON(R.drawable.vehicle_tucson_red, "Tucson"),
    VENUE(R.drawable.vehicle_generic_blue, "Venue"),
    KIA_EV6(R.drawable.vehicle_ev_generic_blue, "Kia EV6"),
    KIA_EV9(R.drawable.vehicle_ev_generic_blue, "Kia EV9"),
    KIA_K4(R.drawable.vehicle_generic_blue, "Kia K4"),
    KIA_K5(R.drawable.vehicle_generic_blue, "Kia K5"),
    KIA_SELTOS(R.drawable.vehicle_generic_blue, "Kia Seltos"),
    KIA_TELLURIDE(R.drawable.vehicle_generic_blue, "Kia Telluride"),
    KIA_CARNIVAL(R.drawable.vehicle_generic_blue, "Kia Carnival"),
    KIA_SORENTO(R.drawable.vehicle_generic_blue, "Kia Sorento"),
    KIA_SPORTAGE(R.drawable.vehicle_generic_blue, "Kia Sportage"),
    SANTA_FE(R.drawable.vehicle_santa_fe_red, "Santa Fe"),
    PALISADE(R.drawable.vehicle_palisade_blue, "Palisade"),
    SANTA_CRUZ(R.drawable.vehicle_santa_cruz_blue, "Santa Cruz"),
    GENERIC_EV(R.drawable.vehicle_ev_generic_blue, "EV image"),
    GENERIC(R.drawable.vehicle_generic_blue, "Vehicle image")
}

private fun vehicleModelLookupText(vehicle: Vehicle?): String = listOf(
    vehicle?.modelCode.orEmpty(),
    vehicle?.modelName.orEmpty(),
    vehicle?.displayName.orEmpty(),
    vehicle?.hmaModel.orEmpty()
).joinToString(" ")

private fun normalizedVin(vehicle: Vehicle?): String = vehicle?.vin
    .orEmpty()
    .trim()
    .uppercase(Locale.US)

private fun vehicleVds(vin: String): String = vin.drop(3).take(5)

private fun String.containsAnyVehicleText(vararg values: String): Boolean =
    values.any { contains(it, ignoreCase = true) }

private fun vehicleVinMatches(vin: String, wmiPrefixes: Set<String>, vdsCodes: Set<String>): Boolean {
    if (vin.length < 8) return false
    return wmiPrefixes.any { vin.startsWith(it) } && vehicleVds(vin) in vdsCodes
}

private fun dashboardVehicleImageProfile(vehicle: Vehicle?): DashboardVehicleImageProfile {
    val vin = normalizedVin(vehicle)
    val modelText = vehicleModelLookupText(vehicle)

    return when {
        isIoniq9(vin, modelText) -> DashboardVehicleImageProfile.IONIQ_9
        isIoniq5(vin, modelText) -> DashboardVehicleImageProfile.IONIQ_5
        isIoniq6(vin, modelText) -> DashboardVehicleImageProfile.IONIQ_6
        isKonaElectric(vin, modelText) -> DashboardVehicleImageProfile.KONA_ELECTRIC
        isSantaCruz(vin, modelText) -> DashboardVehicleImageProfile.SANTA_CRUZ
        isPalisade(vin, modelText) -> DashboardVehicleImageProfile.PALISADE
        isSantaFe(vin, modelText) -> DashboardVehicleImageProfile.SANTA_FE
        isTucson(vin, modelText) -> DashboardVehicleImageProfile.TUCSON
        isVenue(vin, modelText) -> DashboardVehicleImageProfile.VENUE
        isKiaEv9(vin, modelText) -> DashboardVehicleImageProfile.KIA_EV9
        isKiaEv6(vin, modelText) -> DashboardVehicleImageProfile.KIA_EV6
        isKiaK4(vin, modelText) -> DashboardVehicleImageProfile.KIA_K4
        isKiaK5(vin, modelText) -> DashboardVehicleImageProfile.KIA_K5
        isKiaTelluride(vin, modelText) -> DashboardVehicleImageProfile.KIA_TELLURIDE
        isKiaCarnival(vin, modelText) -> DashboardVehicleImageProfile.KIA_CARNIVAL
        isKiaSorento(vin, modelText) -> DashboardVehicleImageProfile.KIA_SORENTO
        isKiaSportage(vin, modelText) -> DashboardVehicleImageProfile.KIA_SPORTAGE
        isKiaSeltos(vin, modelText) -> DashboardVehicleImageProfile.KIA_SELTOS
        isElantra(vin, modelText) -> DashboardVehicleImageProfile.ELANTRA
        isSonata(vin, modelText) -> DashboardVehicleImageProfile.SONATA
        modelText.contains("IONIQ", ignoreCase = true) || vehicle?.isEV == true -> DashboardVehicleImageProfile.GENERIC_EV
        else -> DashboardVehicleImageProfile.GENERIC
    }
}

private fun isIoniq9(vin: String, modelText: String): Boolean =
    vin.startsWith("7YAMU") || modelText.contains("IONIQ 9", ignoreCase = true)

private fun isIoniq5(vin: String, modelText: String): Boolean =
    vin.startsWith("KM8KM") ||
            vin.startsWith("KM8KN") ||
            vin.startsWith("KM8KR") ||
            modelText.contains("IONIQ 5", ignoreCase = true)

private fun isIoniq6(vin: String, modelText: String): Boolean =
    vin.startsWith("KMHM") || modelText.contains("IONIQ 6", ignoreCase = true)

private fun isKonaElectric(vin: String, modelText: String): Boolean =
    vehicleVinMatches(vin, setOf("KM8"), KONA_ELECTRIC_VDS_CODES) ||
            (modelText.contains("KONA", ignoreCase = true) &&
                    modelText.containsAnyVehicleText("EV", "ELECTRIC"))

private fun isElantra(vin: String, modelText: String): Boolean =
    vehicleVinMatches(vin, setOf("KMH", "5NP"), ELANTRA_VDS_CODES) ||
            modelText.contains("ELANTRA", ignoreCase = true)

private fun isSonata(vin: String, modelText: String): Boolean =
    vehicleVinMatches(vin, setOf("KMH", "5NP"), SONATA_VDS_CODES) ||
            modelText.contains("SONATA", ignoreCase = true)

private fun isTucson(vin: String, modelText: String): Boolean =
    vehicleVinMatches(vin, setOf("KM8", "5NM"), TUCSON_VDS_CODES) ||
            modelText.contains("TUCSON", ignoreCase = true)

private fun isSantaFe(vin: String, modelText: String): Boolean =
    vehicleVinMatches(vin, setOf("KM8", "KMH", "5NM", "5XY", "TMA"), SANTA_FE_VDS_CODES) ||
            modelText.contains("SANTA FE", ignoreCase = true) ||
            modelText.contains("SANTAFE", ignoreCase = true)

private fun isVenue(vin: String, modelText: String): Boolean =
    vehicleVinMatches(vin, setOf("KMH"), VENUE_VDS_CODES) ||
            modelText.contains("VENUE", ignoreCase = true)

private fun isKiaEv6(vin: String, modelText: String): Boolean =
    vehicleVinMatches(vin, KIA_WMI_PREFIXES, KIA_EV6_VDS_CODES) ||
            modelText.containsAnyVehicleText("EV6", "EV 6")

private fun isKiaEv9(vin: String, modelText: String): Boolean =
    vehicleVinMatches(vin, KIA_WMI_PREFIXES, KIA_EV9_VDS_CODES) ||
            modelText.containsAnyVehicleText("EV9", "EV 9")

private fun isKiaK4(vin: String, modelText: String): Boolean =
    vehicleVinMatches(vin, KIA_WMI_PREFIXES, KIA_K4_VDS_CODES) ||
            modelText.contains("K4", ignoreCase = true)

private fun isKiaK5(vin: String, modelText: String): Boolean =
    vehicleVinMatches(vin, KIA_WMI_PREFIXES, KIA_K5_VDS_CODES) ||
            modelText.contains("K5", ignoreCase = true)

private fun isKiaSeltos(vin: String, modelText: String): Boolean =
    vehicleVinMatches(vin, KIA_WMI_PREFIXES, KIA_SELTOS_VDS_CODES) ||
            modelText.contains("SELTOS", ignoreCase = true)

private fun isKiaTelluride(vin: String, modelText: String): Boolean =
    vehicleVinMatches(vin, KIA_WMI_PREFIXES, KIA_TELLURIDE_VDS_CODES) ||
            modelText.contains("TELLURIDE", ignoreCase = true)

private fun isKiaCarnival(vin: String, modelText: String): Boolean =
    vehicleVinMatches(vin, KIA_WMI_PREFIXES, KIA_CARNIVAL_VDS_CODES) ||
            modelText.contains("CARNIVAL", ignoreCase = true)

private fun isKiaSorento(vin: String, modelText: String): Boolean =
    vehicleVinMatches(vin, KIA_WMI_PREFIXES, KIA_SORENTO_VDS_CODES) ||
            modelText.contains("SORENTO", ignoreCase = true)

private fun isKiaSportage(vin: String, modelText: String): Boolean =
    vehicleVinMatches(vin, KIA_WMI_PREFIXES, KIA_SPORTAGE_VDS_CODES) ||
            modelText.contains("SPORTAGE", ignoreCase = true)

private fun isPalisade(vin: String, modelText: String): Boolean =
    vehicleVinMatches(vin, setOf("KM8"), PALISADE_VDS_CODES) ||
            modelText.contains("PALISADE", ignoreCase = true)

private fun isSantaCruz(vin: String, modelText: String): Boolean =
    vehicleVinMatches(vin, setOf("5NT"), SANTA_CRUZ_VDS_CODES) ||
            modelText.contains("SANTA CRUZ", ignoreCase = true)

internal fun vehicleImageResource(vehicle: Vehicle?): Int =
    dashboardVehicleImageProfile(vehicle).drawableRes

private fun vehicleImageLabel(vehicle: Vehicle?): String =
    dashboardVehicleImageProfile(vehicle).label

private val KONA_ELECTRIC_VDS_CODES = setOf(
    "K53AG", "K33AG", "K23AG", "HC3AB", "HE3A3", "HC3A6", "HB3AB", "HB3A7", "HE3A6"
)

private val ELANTRA_VDS_CODES = setOf(
    "JF24M", "JF34M", "JW24M", "JF25F", "JF35F", "JW35F", "DN45D", "DN55D", "DM55D", "DN46D",
    "DN56D", "DM46D", "DM56D", "DT46D", "DU46D", "DU45D", "DC86E", "DU4AD", "DU4BD", "DC8AE",
    "DB8BE", "DH4AE", "DB8AE", "D25LE", "DH6AE", "D35LE", "DH6AH", "DH4AH", "D35LH", "D25LH",
    "D84CF", "D84LF", "D74LF", "D94LA", "D04LB", "D04CB", "D74CF", "LM4AJ", "LM4AG", "LP4AG",
    "LN4AG", "LN4AJ", "LS4AG", "LL4AG", "LR4AF", "LM4DJ", "LM4DG", "LS4DG", "LL4DG", "LP4DG",
    "LN4DJ", "LR4DF"
)

private val SONATA_VDS_CODES = setOf(
    "BF22S", "CF24T", "CF24F", "WF25V", "WF35V", "WF25S", "WF35H", "WF25H", "ET46F", "EU46C",
    "ET46C", "EU46F", "ET4AC", "EU4AC", "EU4AF", "EC4AC", "EC4A4", "EB4AC", "EC4AB", "E34AF",
    "E34AB", "E24AF", "E24AA", "E34L1", "E14L2", "E24L1", "E54L2", "E24L3", "E34L3", "L54JJ",
    "EJ4A2", "EJ4J2", "EL4JA", "EG4JA", "EH4J2", "L24JJ", "EF4JA", "L34JJ", "L64JA", "EK4JC",
    "L14JA", "L34J2", "EL4J2", "L24JA", "L44J2", "L14JC", "L44JA", "L24AJ", "L54JC"
)

private val TUCSON_VDS_CODES = setOf(
    "JM12B", "JM12D", "JM72B", "JN12D", "JN72D", "JM72D", "JN12B", "JT3AC", "JU3AC", "JUCAC",
    "JT3AB", "JU3AG", "JT3AF", "JTCAF", "JUCAG", "J33A2", "J23A4", "J33A4", "J3CA2", "J3CA4",
    "J33AL", "J3CAL", "J2CA4", "JACAE", "JE3AE", "JFCA1", "JC3AE", "JFDA2", "JBCAE", "JFCAE",
    "JBDA2", "JBCA1", "JECAE", "JA3AE", "JB3AE", "JECA1", "JF3AE", "JCCAE", "JBCDE", "JF3DE",
    "JB3DE", "JFCDE", "JA3DE", "JBCD1", "JBDD2", "JE3DE", "JCCDE", "JECD1", "JACDE", "JECDE",
    "JFCD1", "JCCD1"
)

private val VENUE_VDS_CODES = setOf(
    "RB8A3", "RC8A3"
)

private val KIA_WMI_PREFIXES = setOf(
    "KNA", "KNC", "KND", "KNE", "KNG", "KNM", "KNN", "5XY", "5XX", "U5Y", "XWE"
)

private val KIA_EV6_VDS_CODES = setOf(
    "C44LA", "C34LB", "C34LA", "C3DLC", "C4DLC", "C5DLE"
)

private val KIA_EV9_VDS_CODES = setOf(
    "AEFS5", "ADFS5", "AFFS5", "AB5S1", "AA5S2"
)

private val KIA_K4_VDS_CODES = setOf(
    "F34AD", "F54AD", "F24AD", "F44AC"
)

private val KIA_K5_VDS_CODES = setOf(
    "G44J8", "G14J2", "G34J2", "G24J2", "G64J2", "G64A2"
)

private val KIA_SELTOS_VDS_CODES = setOf(
    "ERCAA", "ETCA2", "EUCA2", "EUCAA", "EU2AA", "EPCAA", "EP2AA", "ER2AA", "EUCA7", "ETCA7"
)

private val KIA_TELLURIDE_VDS_CODES = setOf(
    "P64HC", "P54HC", "P24HC", "P2DHC", "P5DHC", "P34HC", "P3DHC", "P6DHC", "P54GC", "P2DGC",
    "P64GC", "P6DGC", "P3DGC", "P5DGC", "P24GC", "P34GC"
)

private val KIA_CARNIVAL_VDS_CODES = setOf(
    "NB5H3", "NB4H3", "NC5H3", "NE5H3"
)

private val KIA_SORENTO_VDS_CODES = setOf(
    "JC733", "JD733", "JD736", "JC736", "JD735", "JC735", "KUDA2", "KU4A1", "KUDA1", "KU4A2",
    "KTDA1", "KU3A1", "KWDA2", "KT4A1", "KT3A1", "KT4A2", "KTCA1", "KTDA2", "KUCA1", "KW4A2",
    "KT3A2", "KTCA6", "KTDA6", "KUCA6", "KT4A6", "KUDA6", "KU3A6", "KT3A6", "KU4A6", "KU3A2",
    "KUDA7", "KU4A7", "KW4A7", "KT4A7", "KWDA7", "KTDA7", "PG4A3", "PK4A1", "PK4A5", "PGDA3",
    "PH4A5", "PG4A5", "PHDA1", "PH4A1", "PKDA1", "PGDA1", "PKDA5", "PGDA5", "PHDA5", "PHDA3",
    "RG4LC", "RK4LF", "RKDLF", "RL4LC", "RGDLF", "RGDLC", "RH4LG", "RG4LG", "RH4LF", "RLDLC",
    "RHDLF", "RGDCG", "RJDLH", "RHDCF", "RGDLG", "RKDCF", "RMDLH", "RHDLG", "RMDLG", "RKDLG"
)

private val KIA_SPORTAGE_VDS_CODES = setOf(
    "JA721", "JB723", "JA723", "JB623", "JA623", "JF724", "JF723", "JE724", "JE723", "JF722",
    "KH3A3", "KG3A3", "KGCA3", "KGCA4", "KG3A4", "KHCA3", "PCCA6", "PC3A6", "PC3A2", "PCCA2",
    "PBCA2", "PB3A2", "PC3AC", "PCCAC", "PBCAC", "PB3AC", "PMCAC", "PR3A6", "PRCA6", "PM3AC",
    "PR3NC", "PNCAC", "PN3AC", "P63AC", "P6CAC", "K43AF", "PXCAG", "K4CAF", "PVCAF", "K33AF",
    "PU3AG", "K7CAF", "K3CAF", "PUCAG", "K2CAF", "PVCAG", "PV3AF", "PYDAH", "PU3AF", "K5CAF",
    "K53AF", "K23AF", "PZDAH", "K6CAF", "PUCAF", "PV3DF", "K3CDF", "PXCDG", "PU3DF", "PVCDG",
    "K33DF", "K53DF", "K5CDF", "K43DF", "PVCDF", "PYDDH", "K6CDF", "PUCDF", "K7CDF", "PUCDG",
    "PU3DG", "PZDDH"
)

private val SANTA_FE_VDS_CODES = setOf(
    "SB82B", "SC83D", "SC73D", "SB73D", "SC13D", "SB12B", "SC13E", "SC73E", "SB73E", "SB13D",
    "SG13D", "SG73D", "SH13E", "SG13E", "SG73E", "SH73E", "SG3AB", "SK4AG", "SKDAG", "SHDAG",
    "SK3AB", "SH4AG", "SG4AG", "SGDAB", "ZKDAG", "ZK4AG", "ZGDAG", "ZHDAG", "ZGDAB", "ZG3AB",
    "ZK3AB", "ZH4AG", "ZG4AG", "ZTDLB", "SN4HF", "ZWDLA", "ZT3CB", "ZUDLB", "SRDHF", "SNDHF",
    "ZU3LA", "ZU3LB", "SM4HF", "ZUDLA", "SMDHF", "SR4HF", "ZT3LB", "ZW3LA", "ZW3CA", "ZU3CB",
    "ZW4LA", "ZUDCB", "ZU4LA", "S5CAD", "S3CAA", "S3CAD", "S53AA", "S53AD", "S33AD", "S5CAA",
    "S2CAD", "S23AD", "S23JD", "S33AA", "S24AJ", "S44AL", "S2DA1", "S3DAJ", "S34AJ", "S64AJ",
    "S5DA1", "S2DAJ", "S3DA1", "S6DAJ", "S1DAJ", "S54AL", "S14AJ", "S4DAL", "S5DAL", "S7DA2",
    "S3DAL", "S6DA2"
)

private val PALISADE_VDS_CODES = setOf(
    "R34HE", "R4DHE", "R14HE", "R3DHE", "R24HE", "R54HE", "R5DHE", "R1DHE", "R44HE", "R2DHE",
    "R74HE", "R7DHE", "R1DGE", "R5DGE", "R14GE", "R54GE", "R3DGE", "R24GE", "R74GE", "R2DGE",
    "R34GE", "R44GE", "R4DGE", "R7DGE"
)

private val SANTA_CRUZ_VDS_CODES = setOf(
    "JEDAF", "JDDAF", "JADAE", "JCDAE", "JBDAE", "JA4AE", "JB4AE", "JC4AE", "JCDAF", "JA4DE",
    "JCDDE", "JCDDF", "JB4DE", "JEDDF", "JADDE", "JBDDE", "JC4DE", "JDDDF"
)




@Composable
fun VehiclePickerDialog(
    vehicles: List<Vehicle>,
    selectedVin: String?,
    onSelect: (Vehicle) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select vehicle") },
        text = {
            Column {
                vehicles.forEach { v ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable(role = Role.RadioButton) { onSelect(v) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = v.vin == selectedVin, onClick = null)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(v.displayName, style = MaterialTheme.typography.bodyLarge)
                            Text(v.vin, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (v != vehicles.last()) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

internal fun nextSeatClimateLevel(current: Int, ventCapable: Boolean): Int {
    val options = if (ventCapable) listOf(2, 6, 7, 8, 3, 4, 5) else listOf(2, 6, 7, 8)
    val index = options.indexOf(current).takeIf { it >= 0 } ?: 0
    return options[(index + 1) % options.size]
}

internal fun dashboardSeatClimateLabel(value: Int): String = when (value) {
    6 -> "Heat Low"
    7 -> "Heat Medium"
    8 -> "Heat High"
    3 -> "Vent Low"
    4 -> "Vent Medium"
    5 -> "Vent High"
    0, 2 -> "Off"
    else -> "Level $value"
}
