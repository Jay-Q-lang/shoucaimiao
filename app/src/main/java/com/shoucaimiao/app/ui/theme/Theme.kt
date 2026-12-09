package com.shoucaimiao.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.shoucaimiao.app.data.preferences.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = CatOrangeLight,
    onPrimary = OnCatOrangeLight,
    primaryContainer = CatOrangeContainerLight,
    onPrimaryContainer = OnCatOrangeContainerLight,
    secondary = CatSecondaryLight,
    onSecondary = OnCatSecondaryLight,
    secondaryContainer = CatSecondaryContainerLight,
    onSecondaryContainer = OnCatSecondaryContainerLight,
    background = BackgroundLight,
    surface = SurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight
)

private val DarkColorScheme = darkColorScheme(
    primary = CatOrangeDark,
    onPrimary = OnCatOrangeDark,
    primaryContainer = CatOrangeContainerDark,
    onPrimaryContainer = OnCatOrangeContainerDark,
    secondary = CatSecondaryDark,
    onSecondary = OnCatSecondaryDark,
    secondaryContainer = CatSecondaryContainerDark,
    onSecondaryContainer = OnCatSecondaryContainerDark,
    background = BackgroundDark,
    surface = SurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark
)

@Immutable
data class AlertColors(
    val urgentText: Color,
    val urgentBg: Color,
    val urgentBorder: Color,
    val warningText: Color,
    val warningBg: Color,
    val warningBorder: Color,
    val safeGreen: Color
)

val LocalAlertColors = staticCompositionLocalOf {
    AlertColors(
        urgentText = UrgentRedLight,
        urgentBg = UrgentRedBgLight,
        urgentBorder = UrgentRedBorderLight,
        warningText = WarningAmberLight,
        warningBg = WarningAmberBgLight,
        warningBorder = WarningAmberBorderLight,
        safeGreen = SafeGreenLight
    )
}

@Composable
fun ShoucaimiaoTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val alertColors = if (darkTheme) {
        AlertColors(
            urgentText = UrgentRedDark,
            urgentBg = UrgentRedBgDark,
            urgentBorder = UrgentRedBorderDark,
            warningText = WarningAmberDark,
            warningBg = WarningAmberBgDark,
            warningBorder = WarningAmberBorderDark,
            safeGreen = SafeGreenDark
        )
    } else {
        AlertColors(
            urgentText = UrgentRedLight,
            urgentBg = UrgentRedBgLight,
            urgentBorder = UrgentRedBorderLight,
            warningText = WarningAmberLight,
            warningBg = WarningAmberBgLight,
            warningBorder = WarningAmberBorderLight,
            safeGreen = SafeGreenLight
        )
    }

    CompositionLocalProvider(LocalAlertColors provides alertColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
