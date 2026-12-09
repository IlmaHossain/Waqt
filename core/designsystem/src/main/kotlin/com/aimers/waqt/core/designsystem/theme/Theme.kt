// WaqtTheme: the composable every screen is wrapped in. Chooses light/dark colours,
// optional dynamic colour and English/Bangla fonts, and exposes Waqt-only tokens through
// WaqtTheme.colors and WaqtTheme.textStyles.

package com.aimers.waqt.core.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

private val LocalWaqtColors = staticCompositionLocalOf { LightWaqtColors }
private val LocalWaqtTextStyles = staticCompositionLocalOf { waqtTextStyles(waqtTypography(InterFontFamily)) }

/**
 * Waqt theme: brand light/dark colours from tokens.md, Inter or Hind Siliguri type, and
 * the token shapes.
 *
 * @param darkTheme resolve the user's Light / Dark / System choice before calling.
 * @param dynamicColor Material You colours; opt-in only, and only on Android 12+. Waqt-only
 *   tokens (hero, gold accent, …) keep their brand values either way.
 * @param bangla use Hind Siliguri for all text (Bangla mode).
 */
@Composable
fun WaqtTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    bangla: Boolean = false,
    content: @Composable () -> Unit,
) {
    val waqtColors = if (darkTheme) DarkWaqtColors else LightWaqtColors
    val colorScheme =
        if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            waqtColors.toColorScheme()
        }
    val typography = remember(bangla) { waqtTypography(if (bangla) HindSiliguriFontFamily else InterFontFamily) }
    val textStyles = remember(typography) { waqtTextStyles(typography) }

    CompositionLocalProvider(
        LocalWaqtColors provides waqtColors,
        LocalWaqtTextStyles provides textStyles,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = WaqtShapes,
            content = content,
        )
    }
}

/** Access to Waqt tokens that Material 3 has no slot for. */
object WaqtTheme {
    val colors: WaqtColors
        @Composable @ReadOnlyComposable
        get() = LocalWaqtColors.current

    val textStyles: WaqtTextStyles
        @Composable @ReadOnlyComposable
        get() = LocalWaqtTextStyles.current
}
