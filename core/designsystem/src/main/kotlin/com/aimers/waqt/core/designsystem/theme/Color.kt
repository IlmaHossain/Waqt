// All colour tokens from docs/design/tokens.md, as one light and one dark WaqtColors
// set. This is the only place brand hex values should appear.

package com.aimers.waqt.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Every colour token from docs/design/tokens.md. Read them in UI code through
 * `WaqtTheme.colors`; the standard Material roles are also mapped into
 * `MaterialTheme.colorScheme` (see [toColorScheme]).
 *
 * Dark mode has two primaries: [primary] is the fill (buttons, switches, today in the
 * calendar) and [primaryText] is for primary-coloured text and icons (links, active nav
 * icon, radio dot). In light mode they are the same colour.
 */
@Immutable
data class WaqtColors(
    val background: Color,
    val surface: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val primary: Color,
    val primaryText: Color,
    val onPrimary: Color,
    val primaryStrongText: Color,
    val primaryContainer: Color,
    val navIndicator: Color,
    val selectedContainer: Color,
    val hero: Color,
    val heroDeep: Color,
    val accent: Color,
    val accentOnDark: Color,
    val accentPaleText: Color,
    val accentContainer: Color,
    val onAccentContainer: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val surfaceVariant: Color,
    val outline: Color,
    val outlineVariant: Color,
    val disabled: Color,
    val iconMuted: Color,
    val qiblaNorth: Color,
    val kaaba: Color,
    val kaabaOutline: Color,
    val isDark: Boolean,
)

// Shared across both themes.
private val Gold = Color(0xFFC8A24A)
private val GoldOnDark = Color(0xFFE3C26F)
private val GoldPaleText = Color(0xFFF1DCA2)
private val HeroDeep = Color(0xFF082F27)
private val Disabled = Color(0xFFA3ADA9)

val LightWaqtColors =
    WaqtColors(
        background = Color(0xFFF4F5F1),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF15201C),
        onSurfaceVariant = Color(0xFF5A6662),
        primary = Color(0xFF0F5C4A),
        primaryText = Color(0xFF0F5C4A),
        onPrimary = Color(0xFFFFFFFF),
        primaryStrongText = Color(0xFF0B3D33),
        primaryContainer = Color(0xFFE3F2EC),
        navIndicator = Color(0xFFD7EEE6),
        selectedContainer = Color(0xFFF1F8F5),
        hero = Color(0xFF0D4337),
        heroDeep = HeroDeep,
        accent = Gold,
        accentOnDark = GoldOnDark,
        accentPaleText = GoldPaleText,
        accentContainer = Color(0xFFF6EBCB),
        // tokens.md lists #7A5C12 / #8A6A1C; the darker one is used for text contrast on the tint.
        onAccentContainer = Color(0xFF7A5C12),
        warningContainer = Color(0xFFFFF8E6),
        onWarningContainer = Color(0xFF5C4A1A),
        surfaceVariant = Color(0xFFEEF2EF),
        outline = Color(0xFFD3D9D6),
        outlineVariant = Color(0xFFE4E8E5),
        disabled = Disabled,
        iconMuted = Color(0xFF8A9590),
        qiblaNorth = Color(0xFFC0392B),
        kaaba = Color(0xFF15201C),
        kaabaOutline = Color.Transparent,
        isDark = false,
    )

val DarkWaqtColors =
    WaqtColors(
        background = Color(0xFF0E1412),
        surface = Color(0xFF18201D),
        onSurface = Color(0xFFE6ECE9),
        onSurfaceVariant = Color(0xFFA9B5B0),
        primary = Color(0xFF1E7A62),
        primaryText = Color(0xFF6FD3B4),
        onPrimary = Color(0xFFFFFFFF),
        primaryStrongText = Color(0xFFBDEBDD),
        primaryContainer = Color(0xFF16362D),
        navIndicator = Color(0xFF1D4238),
        selectedContainer = Color(0xFF16302A),
        hero = Color(0xFF0A2721),
        heroDeep = HeroDeep,
        accent = Gold,
        accentOnDark = GoldOnDark,
        accentPaleText = GoldPaleText,
        accentContainer = Color(0xFF3A311A),
        onAccentContainer = Color(0xFFE3C26F),
        warningContainer = Color(0xFF2B2617),
        onWarningContainer = Color(0xFFEBD9A8),
        surfaceVariant = Color(0xFF222B28),
        outline = Color(0xFF33403B),
        outlineVariant = Color(0xFF2A3430),
        disabled = Disabled,
        iconMuted = Color(0xFF7D8A85),
        qiblaNorth = Color(0xFFFF8A7A),
        kaaba = Color(0xFF050807),
        kaabaOutline = Color(0xFFE3C26F),
        isDark = true,
    )
