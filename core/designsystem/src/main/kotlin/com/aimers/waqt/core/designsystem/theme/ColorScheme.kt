// Maps the Waqt colour tokens onto Material 3 colour roles, so stock M3 components
// (buttons, switches, nav bar, cards) pick up brand colours automatically.

package com.aimers.waqt.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme

/**
 * Maps Waqt tokens onto Material 3 roles so stock M3 components look right without
 * per-call colours. Notes:
 * - `primary` is the fill colour. For primary-coloured text/icons on dark surfaces use
 *   `WaqtTheme.colors.primaryText` (M3 has a single primary role).
 * - `secondaryContainer` is the nav-bar indicator (M3 NavigationBar reads it).
 * - `tertiary*` carries the gold accent.
 * - All surface containers are the plain surface so cards, sheets and the bottom bar stay
 *   white / #18201D as in the designs.
 */
internal fun WaqtColors.toColorScheme(): ColorScheme {
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = primaryStrongText,
        inversePrimary = primaryText,
        secondary = primaryText,
        // Dark text on the light mint / gold fills keeps contrast >= 4.5:1 in both themes.
        onSecondary = if (isDark) heroDeep else onPrimary,
        secondaryContainer = navIndicator,
        onSecondaryContainer = primaryStrongText,
        tertiary = accent,
        onTertiary = heroDeep,
        tertiaryContainer = accentContainer,
        onTertiaryContainer = onAccentContainer,
        background = background,
        onBackground = onSurface,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        surfaceTint = primary,
        surfaceBright = surface,
        surfaceDim = background,
        surfaceContainerLowest = surface,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = surface,
        surfaceContainerHighest = surfaceVariant,
        outline = outline,
        outlineVariant = outlineVariant,
    )
}
