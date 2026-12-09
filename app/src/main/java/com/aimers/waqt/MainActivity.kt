// The app's single activity. An AppCompatActivity so per-app language changes (FR-LANG-01)
// apply without a restart. Waits for saved preferences, then draws WaqtApp in the chosen
// theme; Bangla mode switches the whole UI to Hind Siliguri.

package com.aimers.waqt

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.core.domain.model.AppLanguage
import com.aimers.waqt.core.domain.model.ThemeMode
import com.aimers.waqt.core.ui.currentAppLanguage
import com.aimers.waqt.ui.WaqtApp
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val preferences = (state as? MainUiState.Ready)?.preferences
            val darkTheme =
                when (preferences?.themeMode) {
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                    else -> isSystemInDarkTheme()
                }
            WaqtTheme(
                darkTheme = darkTheme,
                dynamicColor = preferences?.useDynamicColor == true,
                bangla = currentAppLanguage() == AppLanguage.BANGLA,
            ) {
                if (preferences == null) {
                    // Preferences load from disk in a few milliseconds; show the plain background.
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
                } else {
                    WaqtApp(onboardingDone = preferences.onboardingDone, darkTheme = darkTheme)
                }
            }
        }
    }
}
