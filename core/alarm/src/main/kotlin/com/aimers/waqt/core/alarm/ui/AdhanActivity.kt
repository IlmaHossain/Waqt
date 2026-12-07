// The full-screen adhan alert (Adhan.png, FR-ADH-09): shows over the lock screen and turns the
// screen on. Stop and Snooze go to the playback service; a volume key also stops the adhan
// while this screen is in front (FR-ADH-10). Closes itself when playback ends.

package com.aimers.waqt.core.alarm.ui

import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aimers.waqt.core.alarm.AdhanPlaybackService
import com.aimers.waqt.core.alarm.AlarmIntents.alarmOrNull
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.core.domain.model.AppLanguage
import com.aimers.waqt.core.ui.currentAppLanguage
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class AdhanActivity : ComponentActivity() {

    private val viewModel: AdhanViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge()
        val launchedFor = intent.alarmOrNull()
        setContent {
            WaqtTheme(darkTheme = true, bangla = currentAppLanguage() == AppLanguage.BANGLA) {
                val playback by viewModel.playback.collectAsStateWithLifecycle()
                val today by viewModel.today.collectAsStateWithLifecycle()
                var seenPlaying by remember { mutableStateOf(false) }
                LaunchedEffect(playback) {
                    if (playback != null) seenPlaying = true else if (seenPlaying) finish()
                }
                AdhanScreen(
                    alarm = playback?.alarm ?: launchedFor,
                    playback = playback,
                    today = today,
                    onStop = { stopAdhan() },
                    onSnooze = {
                        AdhanPlaybackService.snooze(this)
                        finish()
                    },
                )
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            stopAdhan()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun stopAdhan() {
        AdhanPlaybackService.stop(this)
        finish()
    }
}
