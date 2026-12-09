// State for "Make adhan reliable" and Diagnostics (FR-REL-01…06): the checklist (re-read on
// every resume, since the fixes happen in system settings), the phone status, what is booked,
// the last adhan's outcome, and the "test adhan in 1 minute" countdown.

package com.aimers.waqt.feature.settings.reliability

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aimers.waqt.core.domain.model.AdhanLogEntry
import com.aimers.waqt.core.domain.model.AlarmKind
import com.aimers.waqt.core.domain.model.DeviceStatus
import com.aimers.waqt.core.domain.model.ReliabilityItem
import com.aimers.waqt.core.domain.model.ScheduledAlarm
import com.aimers.waqt.core.domain.usecase.ConfirmAutostartUseCase
import com.aimers.waqt.core.domain.usecase.GetDeviceStatusUseCase
import com.aimers.waqt.core.domain.usecase.GetReliabilityChecklistUseCase
import com.aimers.waqt.core.domain.usecase.ObserveClockUseCase
import com.aimers.waqt.core.domain.usecase.ObserveScheduledAlarmsUseCase
import com.aimers.waqt.core.domain.usecase.TestAdhanUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

data class ReliabilityUiState(
    val checklist: List<ReliabilityItem> = emptyList(),
    val status: DeviceStatus? = null,
    val booked: List<ScheduledAlarm> = emptyList(),
    val lastOutcome: AdhanLogEntry? = null,
    val now: Instant? = null,
) {
    val passed: Int get() = checklist.count { it.passed }

    val testAlarm: ScheduledAlarm? get() = booked.firstOrNull { it.kind == AlarmKind.TEST }

    /** Time left on the test adhan, or `null` when none is booked or it is due. */
    val testRemaining: Duration?
        get() {
            val at = testAlarm?.triggerAt ?: return null
            val current = now ?: return null
            return Duration.between(current, at).takeIf { !it.isNegative }
        }

    val prayerAlarms: List<ScheduledAlarm> get() =
        booked.filter {
            it.kind == AlarmKind.ADHAN ||
                it.kind == AlarmKind.PRE_REMINDER ||
                it.kind == AlarmKind.SNOOZE
        }
}

@HiltViewModel
class ReliabilityViewModel
    @Inject
    constructor(
        private val getChecklist: GetReliabilityChecklistUseCase,
        private val getDeviceStatus: GetDeviceStatusUseCase,
        private val confirmAutostart: ConfirmAutostartUseCase,
        private val testAdhan: TestAdhanUseCase,
        observeScheduled: ObserveScheduledAlarmsUseCase,
        observeClock: ObserveClockUseCase,
    ) : ViewModel() {
        private val checks =
            MutableStateFlow<Pair<List<ReliabilityItem>, DeviceStatus?>>(
                emptyList<ReliabilityItem>() to null,
            )

        val uiState: StateFlow<ReliabilityUiState> =
            combine(
                checks,
                observeScheduled.booked,
                observeScheduled.lastOutcome,
                observeClock(),
            ) { c, booked, last, now ->
                ReliabilityUiState(c.first, c.second, booked, last, now)
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReliabilityUiState())

        fun refresh() {
            viewModelScope.launch { checks.value = getChecklist() to getDeviceStatus() }
        }

        /** Autostart can't be detected; opening its screen counts as done (FR-REL-01). */
        fun onAutostartOpened() {
            viewModelScope.launch {
                confirmAutostart()
                refresh()
            }
        }

        fun scheduleTest() {
            viewModelScope.launch { testAdhan.schedule() }
        }

        fun cancelTest() {
            viewModelScope.launch { testAdhan.cancel() }
        }
    }
