// Monthly timetable state (FR-HOME-06): every prayer start for the month holding the requested
// date (or today), in the location's zone, with the method and madhab shown in the header.

package com.aimers.waqt.feature.home.monthly

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.DailyPrayerTimes
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.usecase.GetMonthPrayerTimesUseCase
import com.aimers.waqt.core.domain.usecase.ObserveCalculationSettingsUseCase
import com.aimers.waqt.core.domain.usecase.ObserveLocationUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

data class MonthlyTableUiState(
    val month: YearMonth,
    val today: LocalDate,
    /** The day the user came from, when it isn't today. */
    val focused: LocalDate?,
    val location: GeoLocation,
    val settings: CalculationSettings,
    val days: List<DailyPrayerTimes>,
)

@HiltViewModel
class MonthlyTableViewModel
    @Inject
    constructor(
        observeLocation: ObserveLocationUseCase,
        observeSettings: ObserveCalculationSettingsUseCase,
        getMonthPrayerTimes: GetMonthPrayerTimesUseCase,
        clock: Clock,
        savedState: SavedStateHandle,
    ) : ViewModel() {
        private val requested: LocalDate? =
            savedState.get<Long>(KEY_EPOCH_DAY)?.takeIf { it != NO_DATE }?.let(LocalDate::ofEpochDay)

        val uiState: StateFlow<MonthlyTableUiState?> =
            combine(observeLocation.location.filterNotNull(), observeSettings()) { location, settings ->
                val today = clock.instant().atZone(location.zoneId).toLocalDate()
                val month = YearMonth.from(requested ?: today)
                MonthlyTableUiState(
                    month = month,
                    today = today,
                    focused = requested?.takeIf { it != today },
                    location = location,
                    settings = settings,
                    days = getMonthPrayerTimes(month, location, settings),
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

        companion object {
            /** Must match the property name in MonthlyTableDestination. */
            const val KEY_EPOCH_DAY = "epochDay"
            const val NO_DATE = Long.MIN_VALUE
            private const val STOP_TIMEOUT_MS = 5_000L
        }
    }
