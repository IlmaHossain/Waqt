// Calendar tab state (FR-CAL-01…06): the shown month, the selected day, which calendar leads,
// and upcoming events. "Today" and its Maghrib-aware Hijri date come from ObserveTodayUseCase.

package com.aimers.waqt.feature.calendar

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aimers.waqt.core.domain.model.CalendarDay
import com.aimers.waqt.core.domain.model.HijriDate
import com.aimers.waqt.core.domain.model.MonthCalendar
import com.aimers.waqt.core.domain.model.UpcomingEvent
import com.aimers.waqt.core.domain.usecase.GetMonthCalendarUseCase
import com.aimers.waqt.core.domain.usecase.GetUpcomingEventsUseCase
import com.aimers.waqt.core.domain.usecase.ObserveAppPreferencesUseCase
import com.aimers.waqt.core.domain.usecase.ObserveTodayUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

data class CalendarUiState(
    val calendar: MonthCalendar,
    val today: LocalDate,
    val selected: LocalDate,
    /** For today this advances at Maghrib (FR-CAL-04). */
    val selectedHijri: HijriDate?,
    val hijriFirst: Boolean,
    val upcoming: List<UpcomingEvent>,
) {
    /** The selected day's cell (events and "tonight"), when it is in the shown month. */
    val selectedDay: CalendarDay?
        get() = calendar.days.firstOrNull { it.date == selected }
}

@HiltViewModel
class CalendarViewModel
    @Inject
    constructor(
        observeToday: ObserveTodayUseCase,
        observePreferences: ObserveAppPreferencesUseCase,
        private val getMonthCalendar: GetMonthCalendarUseCase,
        private val getUpcomingEvents: GetUpcomingEventsUseCase,
        private val savedState: SavedStateHandle,
    ) : ViewModel() {
        private data class Choice(
            val month: String?,
            val selected: Long?,
            val hijriFirst: Boolean,
        )

        private val choice =
            combine(
                savedState.getStateFlow<String?>(KEY_MONTH, null),
                savedState.getStateFlow<Long?>(KEY_SELECTED, null),
                savedState.getStateFlow(KEY_HIJRI_FIRST, false),
                ::Choice,
            )

        /** `null` until a location is known. */
        val uiState: StateFlow<CalendarUiState?> =
            combine(
                observeToday()
                    .filterNotNull()
                    .map { Triple(it.times.date, it.hijriDate, it.location.zoneId) }
                    .distinctUntilChanged(),
                observePreferences(),
                choice,
            ) { (today, todayHijri, zone), preferences, choice ->
                // The user's offset, else the location's default (−1 in Bangladesh, FR-CAL-03).
                val offset = preferences.effectiveHijriOffset(zone)
                val month = choice.month?.let(YearMonth::parse) ?: YearMonth.from(today)
                val selected = choice.selected?.let(LocalDate::ofEpochDay) ?: today
                CalendarUiState(
                    calendar = getMonthCalendar(month, offset),
                    today = today,
                    selected = selected,
                    selectedHijri =
                        if (selected == today) {
                            todayHijri
                        } else {
                            getMonthCalendar(YearMonth.from(selected), offset).days[selected.dayOfMonth - 1].hijri
                        },
                    hijriFirst = choice.hijriFirst,
                    upcoming = getUpcomingEvents(today, offset),
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

        fun onPreviousMonth() = shiftMonth(-1)

        fun onNextMonth() = shiftMonth(1)

        fun onSelect(date: LocalDate) {
            savedState[KEY_SELECTED] = date.toEpochDay()
        }

        fun onToggleHijriFirst() {
            savedState[KEY_HIJRI_FIRST] = !(savedState.get<Boolean>(KEY_HIJRI_FIRST) ?: false)
        }

        private fun shiftMonth(by: Long) {
            val shown = uiState.value?.calendar?.month ?: return
            savedState[KEY_MONTH] = shown.plusMonths(by).toString()
        }

        private companion object {
            const val KEY_MONTH = "month"
            const val KEY_SELECTED = "selected"
            const val KEY_HIJRI_FIRST = "hijriFirst"
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
