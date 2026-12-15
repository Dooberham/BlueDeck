package com.bluedeck.ui.theme

import androidx.compose.ui.unit.dp
import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class ThemeMode(val storageKey: String, val label: String) {
    SYSTEM("system", "System default"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.storageKey == key } ?: SYSTEM
    }
}

// ── Meaning colors (DESIGN.md v2) ─────────────────────────────────────────────
// Hue is reserved for meaning. The accent (colorScheme.primary) is neutral.
// Dark values are also used directly for glows drawn over the car photo, which is always dark.
val HeatDark = Color(0xFFFF8A3D)
val VentDark = Color(0xFF5BB8FF)
val ChargingDark = Color(0xFF2FD27F)
// "Needs a look" is carried by emphasis (full-strength text, icon, wording), not by hue.
val AttentionDark = Color(0xFFF2F3F5)
val ErrorDark = Color(0xFFFF4D6D)

private val HeatLight = Color(0xFFA84E00)
private val VentLight = Color(0xFF0A6EA8)
private val ChargingLight = Color(0xFF0B7A4B)
private val AttentionLight = Color(0xFF15161A)
private val ErrorLight = Color(0xFFB3261E)

/** Theme-aware meaning colors. [success] and [warning] are aliases kept for older screens. */
data class BlueDeckDynamicColors(
    val heat: Color = HeatDark,
    val vent: Color = VentDark,
    val charging: Color = ChargingDark,
    val attention: Color = AttentionDark,
    val error: Color = ErrorDark,
    val success: Color = ChargingDark,
    val warning: Color = AttentionDark,
    val commandBanner: Color = Color(0xFF17181B),
    val dashboardCardBlend: Color = Color(0xFF17181B)
)

val LocalBlueDeckDynamicColors = staticCompositionLocalOf { BlueDeckDynamicColors() }

val HeatColor: Color @Composable @ReadOnlyComposable get() = LocalBlueDeckDynamicColors.current.heat
val VentColor: Color @Composable @ReadOnlyComposable get() = LocalBlueDeckDynamicColors.current.vent
val AttentionColor: Color @Composable @ReadOnlyComposable get() = LocalBlueDeckDynamicColors.current.attention
val ChargingGreen: Color @Composable @ReadOnlyComposable get() = LocalBlueDeckDynamicColors.current.charging
val SuccessGreen: Color @Composable @ReadOnlyComposable get() = LocalBlueDeckDynamicColors.current.success
val WarningAmber: Color @Composable @ReadOnlyComposable get() = LocalBlueDeckDynamicColors.current.warning
val ErrorRed: Color @Composable @ReadOnlyComposable get() = LocalBlueDeckDynamicColors.current.error

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF15161A),
    onPrimary = Color(0xFFF4F5F7),
    primaryContainer = Color(0xFFE3E4E8),
    onPrimaryContainer = Color(0xFF15161A),
    secondary = Color(0xFF5E6168),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE9EAED),
    onSecondaryContainer = Color(0xFF15161A),
    tertiary = Color(0xFF5E6168),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE9EAED),
    onTertiaryContainer = Color(0xFF15161A),
    error = ErrorLight,
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD9),
    onErrorContainer = Color(0xFF410006),
    background = Color(0xFFF4F5F7),
    onBackground = Color(0xFF15161A),
    surface = Color(0xFFF4F5F7),
    onSurface = Color(0xFF15161A),
    surfaceVariant = Color(0xFFE9EAED),
    onSurfaceVariant = Color(0xFF5E6168),
    outline = Color(0xFF767A82),
    outlineVariant = Color(0xFFD3D5DA),
    inverseSurface = Color(0xFF15161A),
    inverseOnSurface = Color(0xFFF4F5F7),
    inversePrimary = Color(0xFFF2F3F5),
    surfaceTint = Color.Transparent,
    scrim = Color(0xFF000000),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFBFBFC),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFFFFFFF)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFF2F3F5),
    onPrimary = Color(0xFF15161A),
    primaryContainer = Color(0xFF2A2C31),
    onPrimaryContainer = Color(0xFFF2F3F5),
    secondary = Color(0xFF9A9DA4),
    onSecondary = Color(0xFF15161A),
    secondaryContainer = Color(0xFF2A2C31),
    onSecondaryContainer = Color(0xFFF2F3F5),
    tertiary = Color(0xFF9A9DA4),
    onTertiary = Color(0xFF15161A),
    tertiaryContainer = Color(0xFF24252A),
    onTertiaryContainer = Color(0xFFF2F3F5),
    error = ErrorDark,
    onError = Color(0xFF2B0008),
    errorContainer = Color(0xFF5C1020),
    onErrorContainer = Color(0xFFFFD9DF),
    background = Color(0xFF0F1012),
    onBackground = Color(0xFFF2F3F5),
    surface = Color(0xFF0F1012),
    onSurface = Color(0xFFF2F3F5),
    surfaceVariant = Color(0xFF212226),
    onSurfaceVariant = Color(0xFF9A9DA4),
    outline = Color(0xFF72757D),
    outlineVariant = Color(0xFF34363B),
    inverseSurface = Color(0xFFF2F3F5),
    inverseOnSurface = Color(0xFF15161A),
    inversePrimary = Color(0xFF15161A),
    surfaceTint = Color.Transparent,
    scrim = Color(0xFF000000),
    surfaceContainerLowest = Color(0xFF0A0B0D),
    surfaceContainerLow = Color(0xFF131416),
    surfaceContainer = Color(0xFF17181B),
    surfaceContainerHigh = Color(0xFF1B1C1F),
    surfaceContainerHighest = Color(0xFF1F2023)
)

@Composable
fun BlueDeckTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    useDynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val context = LocalContext.current
    val colorScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val dynamicColors = if (darkTheme) BlueDeckDynamicColors() else BlueDeckDynamicColors(
        heat = HeatLight, vent = VentLight, charging = ChargingLight, attention = AttentionLight,
        error = ErrorLight, success = ChargingLight, warning = AttentionLight,
        commandBanner = Color(0xFFE9EAED), dashboardCardBlend = Color(0xFFFFFFFF)
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalBlueDeckDynamicColors provides dynamicColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BlueDeckTypography,
            // Dialogs and sheets use extraLarge; the default 28dp reads as stock Material. Match the 8-12dp used elsewhere.
            shapes = androidx.compose.material3.Shapes(extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)),
            content = content
        )
    }
}
