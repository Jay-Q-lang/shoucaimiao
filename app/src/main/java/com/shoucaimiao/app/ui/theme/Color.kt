package com.shoucaimiao.app.ui.theme

import androidx.compose.ui.graphics.Color
import com.shoucaimiao.app.data.preferences.ThemePalette

// Style B: Neutral Airy Light Canvas & Containers
val CanvasLight = Color(0xFFF4F5F7)
val CardLight = Color(0xFFFFFFFF)
val ContainerSecondaryLight = Color(0xFFECEEF2)
val HairlineLight = Color(0xFFE2E5EC)
val TextPrimaryLight = Color(0xFF111318)
val TextSecondaryLight = Color(0xFF5E6472)

// Style B: Neutral OLED Dark Canvas & Containers
val CanvasDark = Color(0xFF0E0F12)
val CardDark = Color(0xFF1A1C21)
val ContainerSecondaryDark = Color(0xFF24272F)
val HairlineDark = Color(0xFF2C303A)
val TextPrimaryDark = Color(0xFFF2F4F8)
val TextSecondaryDark = Color(0xFF9BA2B0)

// Palette 1: SLATE_INDIGO (极简黛蓝 / Slate Indigo — Default)
val SlatePrimaryLight = Color(0xFF2C4A7C)
val SlateOnPrimaryLight = Color(0xFFFFFFFF)
val SlatePrimaryContainerLight = Color(0xFFE4ECF8)
val SlateOnPrimaryContainerLight = Color(0xFF122444)
val SlateSecondaryLight = Color(0xFF4D5E78)
val SlateSecondaryContainerLight = Color(0xFFE8EEF7)
val SlateOnSecondaryContainerLight = Color(0xFF1E2D42)

val SlatePrimaryDark = Color(0xFF99B8ED)
val SlateOnPrimaryDark = Color(0xFF0F2342)
val SlatePrimaryContainerDark = Color(0xFF1F304D)
val SlateOnPrimaryContainerDark = Color(0xFFDCE8FC)
val SlateSecondaryDark = Color(0xFFB2C3DC)
val SlateSecondaryContainerDark = Color(0xFF273449)
val SlateOnSecondaryContainerDark = Color(0xFFDCE6F5)

// Palette 2: LUCKY_AMBER (招财暖橘 / Lucky Amber)
val AmberPrimaryLight = Color(0xFFB85A17)
val AmberOnPrimaryLight = Color(0xFFFFFFFF)
val AmberPrimaryContainerLight = Color(0xFFFCECE0)
val AmberOnPrimaryContainerLight = Color(0xFF3B1A03)
val AmberSecondaryLight = Color(0xFF7A5A43)
val AmberSecondaryContainerLight = Color(0xFFF5E9DF)
val AmberOnSecondaryContainerLight = Color(0xFF2E1D11)

val AmberPrimaryDark = Color(0xFFF0A970)
val AmberOnPrimaryDark = Color(0xFF471F03)
val AmberPrimaryContainerDark = Color(0xFF462A14)
val AmberOnPrimaryContainerDark = Color(0xFFFDE5D2)
val AmberSecondaryDark = Color(0xFFDCC0AB)
val AmberSecondaryContainerDark = Color(0xFF3A2C22)
val AmberOnSecondaryContainerDark = Color(0xFFF5E4D7)

// Palette 3: MINT_SAGE (薄荷青 / Mint Sage)
val MintPrimaryLight = Color(0xFF1E6F63)
val MintOnPrimaryLight = Color(0xFFFFFFFF)
val MintPrimaryContainerLight = Color(0xFFDFF2EE)
val MintOnPrimaryContainerLight = Color(0xFF082E28)
val MintSecondaryLight = Color(0xFF466660)
val MintSecondaryContainerLight = Color(0xFFE4F0ED)
val MintOnSecondaryContainerLight = Color(0xFF19332E)

val MintPrimaryDark = Color(0xFF7CCDBB)
val MintOnPrimaryDark = Color(0xFF063830)
val MintPrimaryContainerDark = Color(0xFF193D37)
val MintOnPrimaryContainerDark = Color(0xFFCFF3EB)
val MintSecondaryDark = Color(0xFFAACAC3)
val MintSecondaryContainerDark = Color(0xFF233834)
val MintOnSecondaryContainerDark = Color(0xFFD6ECE7)

// Semantic 3-day Due Window & Overdue Alert Colors (Palette-Independent)
val UrgentRedLight = Color(0xFFC92A2A)
val UrgentRedBgLight = Color(0xFFFFF5F5)
val UrgentRedBorderLight = Color(0xFFF5B7B7)

val UrgentRedDark = Color(0xFFFF8787)
val UrgentRedBgDark = Color(0xFF261518)
val UrgentRedBorderDark = Color(0xFF7A3238)

val WarningAmberLight = Color(0xFFB75412)
val WarningAmberBgLight = Color(0xFFFFFAF2)
val WarningAmberBorderLight = Color(0xFFF2CB9C)

val WarningAmberDark = Color(0xFFF6AD55)
val WarningAmberBgDark = Color(0xFF261E14)
val WarningAmberBorderDark = Color(0xFF755024)

val SafeGreenLight = Color(0xFF1E7E48)
val SafeGreenDark = Color(0xFF6EE7B7)

// Harmonious Low-Saturation 10-Category Chart Colors
val ChartColors = listOf(
    Color(0xFF3B66A6), // Slate Blue
    Color(0xFF2A8C7E), // Mint Teal
    Color(0xFFD47735), // Warm Amber
    Color(0xFF6E5DC6), // Soft Iris
    Color(0xFFC94D6D), // Rose Berry
    Color(0xFF3C8DBC), // Sky Cerulean
    Color(0xFF8C6D46), // Sand Bronze
    Color(0xFF52946B), // Forest Sage
    Color(0xFF9C59A1), // Muted Plum
    Color(0xFF687385)  // Cool Neutral
)

fun paletteSwatchColors(palette: ThemePalette, darkTheme: Boolean): Pair<Color, Color> =
    when (palette) {
        ThemePalette.SLATE_INDIGO -> if (darkTheme) {
            SlatePrimaryDark to SlatePrimaryContainerDark
        } else {
            SlatePrimaryLight to SlatePrimaryContainerLight
        }
        ThemePalette.LUCKY_AMBER -> if (darkTheme) {
            AmberPrimaryDark to AmberPrimaryContainerDark
        } else {
            AmberPrimaryLight to AmberPrimaryContainerLight
        }
        ThemePalette.MINT_SAGE -> if (darkTheme) {
            MintPrimaryDark to MintPrimaryContainerDark
        } else {
            MintPrimaryLight to MintPrimaryContainerLight
        }
    }
