// Reminder editor state: a draft of one prayer's rule, today's window for the bar and picker
// (FR-ADH-03), and the draft resolved against that window with the clamp flag (FR-ADH-04).
// Nothing is saved until "Save reminder"; saving triggers rescheduling.

package com.aimers.waqt.feature.reminder.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.aimers.waqt.core.domain.model.AdhanSound
import com.aimers.waqt.core.domain.model.DailyPrayerTimes
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.PrayerVirtue
import com.aimers.waqt.core.domain.model.PrayerWindow
import com.aimers.waqt.core.domain.model.ReminderRule
import com.aimers.waqt.core.domain.model.ReminderTrigger
import com.aimers.waqt.core.domain.model.ResolvedReminder
import com.aimers.waqt.core.domain.usecase.ObserveReminderRulesUseCase
import com.aimers.waqt.core.domain.usecase.ObserveTodayTimesUseCase
import com.aimers.waqt.core.domain.usecase.ResolveReminderTimeUseCase
import com.aimers.waqt.core.domain.usecase.SaveReminderRuleUseCase
import com.aimers.waqt.feature.reminder.navigation.ReminderEditorDestination
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalTime
import javax.inject.Inject

/** The four trigger modes in the segmented control (FR-ADH-02). */
enum class TriggerMode { AT_START, AFTER_START, EXACT_TIME, BEFORE_END }

data class ReminderEditorUiState(
    val prayer: Prayer,
    val rule: ReminderRule? = null,
    val window: PrayerWindow? = null,
    val times: DailyPrayerTimes? = null,
    val resolved: ResolvedReminder? = null,
    /** This prayer's preferred / makruh / excuse-only times by school (FR-PT-09). */
    val virtue: PrayerVirtue? = null,
    /** The draft differs from the saved rule; closing without saving asks first. */
    val hasUnsavedChanges: Boolean = false,
) {
    /** The resolved reminder falls in the makruh or excuse-only part of the window. */
    val remindsInDislikedTime: Boolean
        get() {
            val at = resolved?.triggerAt ?: return false
            val end = window?.end ?: return false
            return rule?.enabled == true && virtue?.isDislikedAt(at, end) == true
        }

    val mode: TriggerMode
        get() =
            when (rule?.trigger) {
                is ReminderTrigger.AfterStart -> TriggerMode.AFTER_START
                is ReminderTrigger.ExactTime -> TriggerMode.EXACT_TIME
                is ReminderTrigger.BeforeEnd -> TriggerMode.BEFORE_END
                else -> TriggerMode.AT_START
            }

    /** Largest N for after-start / before-end that keeps the reminder inside today's window (SRS §6). */
    val maxMinutes: Int
        get() =
            window?.let { (it.duration.toMinutes() - 1).toInt().coerceIn(0, ReminderRule.MINUTES_RANGE.last) }
                ?: ReminderRule.MINUTES_RANGE.last
}

@HiltViewModel
class ReminderEditorViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        observeRules: ObserveReminderRulesUseCase,
        private val observeTodayTimes: ObserveTodayTimesUseCase,
        private val resolveReminderTime: ResolveReminderTimeUseCase,
        private val saveReminderRule: SaveReminderRuleUseCase,
    ) : ViewModel() {
        private val prayer = savedStateHandle.toRoute<ReminderEditorDestination>().prayer
        private val draft = MutableStateFlow<ReminderRule?>(null)

        /** The rule as saved, to tell whether the draft has unsaved changes. */
        private val original = MutableStateFlow<ReminderRule?>(null)
        private val saved = Channel<Unit>(Channel.BUFFERED)

        /** Emits once the rule is saved; the screen then closes. */
        val savedEvents: Flow<Unit> = saved.receiveAsFlow()

        val uiState: StateFlow<ReminderEditorUiState> =
            combine(draft, original, observeTodayTimes.withVirtues()) { rule, saved, today ->
                val times = today?.first
                val window = times?.get(prayer)
                ReminderEditorUiState(
                    prayer = prayer,
                    rule = rule,
                    window = window,
                    times = times,
                    virtue = today?.second?.get(prayer),
                    hasUnsavedChanges = rule != null && saved != null && rule != saved,
                    resolved =
                        if (rule != null &&
                            window != null
                        ) {
                            resolveReminderTime(window, rule, times.zoneId)
                        } else {
                            null
                        },
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ReminderEditorUiState(prayer))

        init {
            viewModelScope.launch {
                val rule = observeRules().first().first { it.prayer == prayer }
                original.value = rule
                draft.compareAndSet(null, rule)
            }
            // A sound chosen in the sound picker comes back through the saved state.
            viewModelScope.launch {
                savedStateHandle.getStateFlow<String?>(KEY_PICKED_SOUND, null).filterNotNull().collect { name ->
                    AdhanSound.entries.firstOrNull { it.name == name }?.let { sound ->
                        draft.update { it?.copy(sound = sound) }
                    }
                }
            }
        }

        /** Applies a sound chosen in the picker (FR-ADH-06); ignores unknown names. */
        fun onSoundPicked(name: String) {
            AdhanSound.entries.firstOrNull { it.name == name }?.let { sound ->
                draft.update { it?.copy(sound = sound) }
            }
        }

        fun setEnabled(enabled: Boolean) = draft.update { it?.copy(enabled = enabled) }

        fun setMode(mode: TriggerMode) {
            val state = uiState.value
            val window = state.window
            val defaultMinutes = DEFAULT_MINUTES.coerceAtMost(state.maxMinutes)
            val trigger =
                when (mode) {
                    TriggerMode.AT_START -> ReminderTrigger.AtStart
                    TriggerMode.AFTER_START -> ReminderTrigger.AfterStart(defaultMinutes)
                    TriggerMode.BEFORE_END -> ReminderTrigger.BeforeEnd(defaultMinutes)
                    TriggerMode.EXACT_TIME ->
                        ReminderTrigger.ExactTime(
                            // Start from the current resolved time, so switching mode doesn't jump.
                            state.resolved
                                ?.triggerAt
                                ?.atZone(state.times?.zoneId)
                                ?.toLocalTime()
                                ?.withSecond(0)
                                ?.withNano(0)
                                ?: window?.start?.atZone(state.times?.zoneId)?.toLocalTime() ?: LocalTime.NOON,
                        )
                }
            draft.update { it?.copy(trigger = trigger) }
        }

        fun setMinutes(minutes: Int) {
            val n = minutes.coerceIn(ReminderRule.MINUTES_RANGE.first, uiState.value.maxMinutes)
            draft.update { rule ->
                when (rule?.trigger) {
                    is ReminderTrigger.AfterStart -> rule.copy(trigger = ReminderTrigger.AfterStart(n))
                    is ReminderTrigger.BeforeEnd -> rule.copy(trigger = ReminderTrigger.BeforeEnd(n))
                    else -> rule
                }
            }
        }

        fun setExactTime(time: LocalTime) = draft.update { it?.copy(trigger = ReminderTrigger.ExactTime(time)) }

        fun setHeadsUp(enabled: Boolean) =
            draft.update {
                it?.copy(preReminderMinutes = if (enabled) DEFAULT_HEADS_UP else null)
            }

        fun changeHeadsUpMinutes(delta: Int) =
            draft.update { rule ->
                rule?.preReminderMinutes?.let {
                    rule.copy(
                        preReminderMinutes = (it + delta).coerceIn(ReminderRule.PRE_REMINDER_RANGE),
                    )
                }
                    ?: rule
            }

        private val discard = MutableStateFlow(false)

        /** True while "Discard changes?" is showing. */
        val askDiscard: StateFlow<Boolean> = discard

        fun requestDiscard() {
            discard.value = true
        }

        fun keepEditing() {
            discard.value = false
        }

        fun save() {
            val rule = draft.value ?: return
            viewModelScope.launch {
                saveReminderRule(rule)
                saved.send(Unit)
            }
        }

        companion object {
            const val KEY_PICKED_SOUND = "picked_sound"
            private const val STOP_TIMEOUT_MS = 5_000L
            private const val DEFAULT_MINUTES = 15
            private const val DEFAULT_HEADS_UP = 10

            /** Minutes in the window, for the time wheel's 1-minute steps. */
            fun minuteSteps(window: PrayerWindow): Long = Duration.between(window.start, window.end).toMinutes()
        }
    }
