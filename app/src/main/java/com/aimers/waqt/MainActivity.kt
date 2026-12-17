// The app's single activity. An AppCompatActivity so per-app language changes (FR-LANG-01)
// apply without a restart: the manifest lets it handle locale and uiMode changes itself, so a
// language or system dark-mode switch recomposes in place instead of recreating (no flash).
// Waits for saved preferences, then draws WaqtApp in the chosen theme; Bangla mode switches
// the whole UI to Hind Siliguri.

package com.aimers.waqt

import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aimers.waqt.core.designsystem.theme.DarkWaqtColors
import com.aimers.waqt.core.designsystem.theme.LightWaqtColors
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.core.domain.model.AppLanguage
import com.aimers.waqt.core.domain.model.ThemeMode
import com.aimers.waqt.core.ui.LocalDayPartSource
import com.aimers.waqt.core.ui.currentAppLanguage
import com.aimers.waqt.ui.WaqtApp
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onStart() {
        super.onStart()
        viewModel.onAppOpened()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val dayParts by viewModel.dayPartSource.collectAsStateWithLifecycle()
            val preferences = (state as? MainUiState.Ready)?.preferences
            val darkTheme =
                when (preferences?.themeMode) {
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                    else -> isSystemInDarkTheme()
                }
            val background = (if (darkTheme) DarkWaqtColors else LightWaqtColors).background
            // The window shows through for a frame on resize and recreation; keep it the app's
            // own background, not the system's light/dark one, so it never flashes the wrong colour.
            SideEffect { window.setBackgroundDrawable(ColorDrawable(background.toArgb())) }
            WaqtTheme(
                darkTheme = darkTheme,
                dynamicColor = preferences?.useDynamicColor == true,
                bangla = currentAppLanguage() == AppLanguage.BANGLA,
            ) {
                // The Surface sets LocalContentColor (onBackground) for the whole app. Without it, any
                // icon or text that takes the ambient content colour, such as the Settings stepper's
                // − and + icons, falls back to black and disappears in dark mode.
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    // Bangla times on every screen take their day part from the prayer times (FR-LANG-03).
                    CompositionLocalProvider(LocalDayPartSource provides dayParts) {
                        // Preferences load from disk in a few milliseconds; until then show only the background.
                        if (preferences != null) {
                            WaqtApp(onboardingDone = preferences.onboardingDone, darkTheme = darkTheme)
                        }
                    }
                }
            }
        }
    }
}
