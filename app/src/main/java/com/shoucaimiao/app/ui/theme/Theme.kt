package com.shoucaimiao.app.ui.theme

import android.content.res.Configuration
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import com.shoucaimiao.app.data.preferences.ThemeMode
import com.shoucaimiao.app.data.preferences.ThemePalette
import com.shoucaimiao.app.domain.model.AppLanguage
import com.shoucaimiao.app.ui.i18n.LocalAppStrings
import com.shoucaimiao.app.ui.i18n.appStringsFor
import java.util.Locale

const val TABULAR_NUMS = "tnum"

private fun buildLightScheme(palette: ThemePalette): ColorScheme {
    val (primary, onPrimary, primaryContainer, onPrimaryContainer) = when (palette) {
        ThemePalette.SLATE_INDIGO -> listOf(
            SlatePrimaryLight, SlateOnPrimaryLight, SlatePrimaryContainerLight, SlateOnPrimaryContainerLight
        )
        ThemePalette.LUCKY_AMBER -> listOf(
            AmberPrimaryLight, AmberOnPrimaryLight, AmberPrimaryContainerLight, AmberOnPrimaryContainerLight
        )
        ThemePalette.MINT_SAGE -> listOf(
            MintPrimaryLight, MintOnPrimaryLight, MintPrimaryContainerLight, MintOnPrimaryContainerLight
        )
    }
    val (secondary, secondaryContainer, onSecondaryContainer) = when (palette) {
        ThemePalette.SLATE_INDIGO -> listOf(
            SlateSecondaryLight, SlateSecondaryContainerLight, SlateOnSecondaryContainerLight
        )
        ThemePalette.LUCKY_AMBER -> listOf(
            AmberSecondaryLight, AmberSecondaryContainerLight, AmberOnSecondaryContainerLight
        )
        ThemePalette.MINT_SAGE -> listOf(
            MintSecondaryLight, MintSecondaryContainerLight, MintOnSecondaryContainerLight
        )
    }
    return lightColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = Color.White,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        background = CanvasLight,
        onBackground = TextPrimaryLight,
        surface = CardLight,
        onSurface = TextPrimaryLight,
        surfaceVariant = ContainerSecondaryLight,
        onSurfaceVariant = TextSecondaryLight,
        outline = HairlineLight,
        outlineVariant = HairlineLight
    )
}

private fun buildDarkScheme(palette: ThemePalette): ColorScheme {
    val (primary, onPrimary, primaryContainer, onPrimaryContainer) = when (palette) {
        ThemePalette.SLATE_INDIGO -> listOf(
            SlatePrimaryDark, SlateOnPrimaryDark, SlatePrimaryContainerDark, SlateOnPrimaryContainerDark
        )
        ThemePalette.LUCKY_AMBER -> listOf(
            AmberPrimaryDark, AmberOnPrimaryDark, AmberPrimaryContainerDark, AmberOnPrimaryContainerDark
        )
        ThemePalette.MINT_SAGE -> listOf(
            MintPrimaryDark, MintOnPrimaryDark, MintPrimaryContainerDark, MintOnPrimaryContainerDark
        )
    }
    val (secondary, secondaryContainer, onSecondaryContainer) = when (palette) {
        ThemePalette.SLATE_INDIGO -> listOf(
            SlateSecondaryDark, SlateSecondaryContainerDark, SlateOnSecondaryContainerDark
        )
        ThemePalette.LUCKY_AMBER -> listOf(
            AmberSecondaryDark, AmberSecondaryContainerDark, AmberOnSecondaryContainerDark
        )
        ThemePalette.MINT_SAGE -> listOf(
            MintSecondaryDark, MintSecondaryContainerDark, MintOnSecondaryContainerDark
        )
    }
    return darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = CanvasDark,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        background = CanvasDark,
        onBackground = TextPrimaryDark,
        surface = CardDark,
        onSurface = TextPrimaryDark,
        surfaceVariant = ContainerSecondaryDark,
        onSurfaceVariant = TextSecondaryDark,
        outline = HairlineDark,
        outlineVariant = HairlineDark
    )
}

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
    themePalette: ThemePalette = ThemePalette.SLATE_INDIGO,
    appLanguage: AppLanguage = AppLanguage.SYSTEM,
    onDarkThemeChanged: ((Boolean) -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val baseConfiguration = LocalConfiguration.current
    val systemLanguageTag = remember(baseConfiguration) {
        baseConfiguration.locales[0]?.toLanguageTag() ?: Locale.getDefault().toLanguageTag()
    }
    val resolvedLanguage = remember(appLanguage, systemLanguageTag) {
        appLanguage.resolveEffective(systemLanguageTag)
    }
    val targetLocale = remember(appLanguage, systemLanguageTag) {
        appLanguage.toJavaLocale(systemLanguageTag)
    }
    val localizedConfiguration = remember(baseConfiguration, targetLocale) {
        Configuration(baseConfiguration).apply {
            setLocale(targetLocale)
        }
    }
    val strings = remember(resolvedLanguage) {
        appStringsFor(resolvedLanguage)
    }

    SideEffect {
        onDarkThemeChanged?.invoke(darkTheme)
    }

    val colorScheme = remember(themePalette, darkTheme) {
        if (darkTheme) buildDarkScheme(themePalette) else buildLightScheme(themePalette)
    }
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

    CompositionLocalProvider(
        LocalConfiguration provides localizedConfiguration,
        LocalAppStrings provides strings,
        LocalAlertColors provides alertColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
