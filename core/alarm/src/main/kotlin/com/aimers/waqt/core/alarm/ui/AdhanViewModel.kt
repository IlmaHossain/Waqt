// State for the full-screen adhan alert: what is playing (and how far), plus the live clock,
// Gregorian and Hijri date at the user's location.

package com.aimers.waqt.core.alarm.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aimers.waqt.core.alarm.AdhanPlayback
import com.aimers.waqt.core.alarm.AdhanPlaybackState
import com.aimers.waqt.core.alarm.DirectBootStore
import com.aimers.waqt.core.domain.model.TodayState
import com.aimers.waqt.core.domain.usecase.ObserveTodayUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class AdhanViewModel
    @Inject
    constructor(
        @ApplicationContext context: Context,
        playbackState: AdhanPlaybackState,
        observeToday: ObserveTodayUseCase,
    ) : ViewModel() {
        val playback: StateFlow<AdhanPlayback?> = playbackState.current

        // Before the first unlock after a reboot the settings are encrypted: don't read them at all
        // (a failed read would cache defaults for this process); show the alert without dates.
        val today: StateFlow<TodayState?> =
            (if (DirectBootStore.isUserUnlocked(context)) observeToday() else flowOf(null))
                .catch { emit(null) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
