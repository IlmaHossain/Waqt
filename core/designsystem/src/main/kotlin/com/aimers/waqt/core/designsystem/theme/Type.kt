// Fonts (Inter, Hind Siliguri, Amiri from res/font) and the type scale from tokens.md,
// mapped to Material 3 text styles, plus extra styles (countdown, Arabic).

package com.aimers.waqt.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.aimers.waqt.core.designsystem.R

private fun interWeight(weight: FontWeight) =
    Font(
        resId = R.font.inter_variable,
        weight = weight,
        variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
    )

/** Latin text (English UI). */
val InterFontFamily =
    FontFamily(
        interWeight(FontWeight.Light),
        interWeight(FontWeight.Normal),
        interWeight(FontWeight.Medium),
        interWeight(FontWeight.SemiBold),
        interWeight(FontWeight.Bold),
    )

/**
 * Bangla mode uses Hind Siliguri for everything. The bundled files are "Hind Siliguri Waqt": Hind
 * Siliguri with its Bangla digits (০–৯) taken from Noto Sans Bengali at the same weight (owner
 * change request, 16 Dec 2026). Rebuild them with docs/branding/make_bangla_font.py.
 */
val HindSiliguriFontFamily =
    FontFamily(
        Font(R.font.hind_siliguri_light, FontWeight.Light),
        Font(R.font.hind_siliguri_regular, FontWeight.Normal),
        Font(R.font.hind_siliguri_medium, FontWeight.Medium),
        Font(R.font.hind_siliguri_semibold, FontWeight.SemiBold),
        Font(R.font.hind_siliguri_bold, FontWeight.Bold),
    )

/** Arabic text (adhan alert, welcome line). */
val AmiriFontFamily =
    FontFamily(
        Font(R.font.amiri_regular, FontWeight.Normal),
        Font(R.font.amiri_bold, FontWeight.Bold),
    )

/**
 * Type roles from tokens.md mapped onto Material 3 slots:
 *
 * | M3 slot        | Token role                         | Size / weight |
 * | -------------- | ---------------------------------- | ------------- |
 * | displayLarge   | Clock (adhan alert)                | 56 Light      |
 * | displayMedium  | Display ("Asr" on adhan alert)     | 52 Bold       |
 * | displaySmall   | Display (Qibla degrees)            | 44 Bold       |
 * | headlineLarge  | Countdown (see [WaqtTextStyles])   | 30 Bold       |
 * | headlineMedium | Headline / hero prayer name        | 26 Bold       |
 * | headlineSmall  | Sheet / sub-screen title           | 22 Bold       |
 * | titleLarge     | Sheet / sub-screen title (small)   | 20 Bold       |
 * | titleMedium    | Title: card titles, row names      | 17 SemiBold   |
 * | titleSmall     | Title: list rows                   | 15 SemiBold   |
 * | bodyLarge      | Body                               | 15/22 Regular |
 * | bodyMedium     | Secondary                          | 13 Regular    |
 * | bodySmall      | Secondary (medium)                 | 13 Medium     |
 * | labelLarge     | Button                             | 16 SemiBold   |
 * | labelMedium    | Label (UPPERCASE section labels)   | 12 SemiBold   |
 * | labelSmall     | Caption                            | 11 Medium     |
 */
fun waqtTypography(fontFamily: FontFamily): Typography {
    fun style(
        size: Int,
        weight: FontWeight,
        lineHeight: Int? = null,
        letterSpacing: Double = 0.0,
    ) = TextStyle(
        fontFamily = fontFamily,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = (lineHeight ?: (size * 1.3).toInt()).sp,
        letterSpacing = letterSpacing.sp,
    )
    return Typography(
        displayLarge = style(56, FontWeight.Light, 64),
        displayMedium = style(52, FontWeight.Bold, 60),
        displaySmall = style(44, FontWeight.Bold, 52),
        headlineLarge = style(30, FontWeight.Bold, 36),
        headlineMedium = style(26, FontWeight.Bold, 32),
        headlineSmall = style(22, FontWeight.Bold, 28),
        titleLarge = style(20, FontWeight.Bold, 26),
        titleMedium = style(17, FontWeight.SemiBold, 22),
        titleSmall = style(15, FontWeight.SemiBold, 20),
        bodyLarge = style(15, FontWeight.Normal, 22),
        bodyMedium = style(13, FontWeight.Normal, 18),
        bodySmall = style(13, FontWeight.Medium, 18),
        labelLarge = style(16, FontWeight.SemiBold, 20),
        labelMedium = style(12, FontWeight.SemiBold, 16, letterSpacing = 1.0),
        labelSmall = style(11, FontWeight.Medium, 14),
    )
}

/** Styles with no M3 slot. Read through `WaqtTheme.textStyles`. */
@Immutable
data class WaqtTextStyles(
    /** Countdown inside the Home ring: 30 Bold, tabular figures so digits don't jump. */
    val countdown: TextStyle,
    /** Arabic line (Amiri 26–28). */
    val arabic: TextStyle,
)

fun waqtTextStyles(typography: Typography) =
    WaqtTextStyles(
        countdown = typography.headlineLarge.copy(fontFeatureSettings = "tnum", letterSpacing = 0.em),
        arabic =
            TextStyle(
                fontFamily = AmiriFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 26.sp,
                lineHeight = 40.sp,
            ),
    )
