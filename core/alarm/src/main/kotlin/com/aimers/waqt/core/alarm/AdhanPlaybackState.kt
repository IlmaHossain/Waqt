// Shared, observable state of the adhan now playing: which alarm, position and length. The
// playback service writes it; the full-screen adhan screen reads it (Adhan.png progress bar).

package com.aimers.waqt.core.alarm

import com.aimers.waqt.core.domain.model.ScheduledAlarm
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class AdhanPlayback(
    val alarm: ScheduledAlarm,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
)

@Singleton
class AdhanPlaybackState
    @Inject
    constructor() {
        private val state = MutableStateFlow<AdhanPlayback?>(null)

        /** The adhan now playing, or `null` when nothing is. */
        val current: StateFlow<AdhanPlayback?> = state.asStateFlow()

        internal fun set(value: AdhanPlayback?) {
            state.value = value
        }
    }
