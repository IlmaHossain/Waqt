// Use case: a live stream of everything the Home screen shows (FR-HOME-01…05). Recomputes
// prayer windows when inputs change or the local date rolls over, and emits a fresh
// countdown every second, using the injected Clock (never the system time directly).

package com.aimers.waqt.core.domain.usecase

import com.aimers.waqt.core.domain.model.AppPreferences
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.DailyPrayerTimes
import com.aimers.waqt.core.domain.model.DefaultReminderRules
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.HijriDate
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.PrayerReminder
import com.aimers.waqt.core.domain.model.PrayerVirtue
import com.aimers.waqt.core.domain.model.PrayerWindow
import com.aimers.waqt.core.domain.model.RamadanTimes
import com.aimers.waqt.core.domain.model.ReminderRule
import com.aimers.waqt.core.domain.model.TodayState
import com.aimers.waqt.core.domain.repository.AppPreferencesRepository
import com.aimers.waqt.core.domain.repository.CalculationSettingsRepository
import com.aimers.waqt.core.domain.repository.LocationRepository
import com.aimers.waqt.core.domain.repository.ReminderRuleRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

class ObserveTodayUseCase
    @Inject
    constructor(
        private val locationRepository: LocationRepository,
        private val calculationSettingsRepository: CalculationSettingsRepository,
        private val appPreferencesRepository: AppPreferencesRepository,
        private val reminderRuleRepository: ReminderRuleRepository,
        private val getPrayerTimesForDate: GetPrayerTimesForDateUseCase,
        private val getHijriDate: GetHijriDateUseCase,
        private val resolveReminderTime: ResolveReminderTimeUseCase,
        private val getPrayerVirtues: GetPrayerVirtuesUseCase,
        private val clock: Clock,
    ) {
        private data class Inputs(
            val location: GeoLocation?,
            val settings: CalculationSettings,
            val preferences: AppPreferences,
            val rules: List<ReminderRule>,
        )

        /** Emits `null` while no location is set (before onboarding). */
        @OptIn(ExperimentalCoroutinesApi::class)
        operator fun invoke(): Flow<TodayState?> =
            combine(
                locationRepository.currentLocation,
                calculationSettingsRepository.settings,
                appPreferencesRepository.preferences
                    .map {
                        AppPreferences(
                            hijriOffsetDays = it.hijriOffsetDays,
                            hijriOffsetUserSet = it.hijriOffsetUserSet,
                        )
                    }.distinctUntilChanged(),
                reminderRuleRepository.rules,
                ::Inputs,
            ).flatMapLatest { inputs ->
                val location = inputs.location ?: return@flatMapLatest flowOf(null)
                ticking(location, inputs)
            }

        private fun ticking(
            location: GeoLocation,
            inputs: Inputs,
        ): Flow<TodayState> =
            flow {
                var cachedDate: LocalDate? = null
                lateinit var day: DayCache
                while (true) {
                    val now = clock.instant()
                    val today = now.atZone(location.zoneId).toLocalDate()
                    if (today != cachedDate) {
                        day = buildDay(today, location, inputs)
                        cachedDate = today
                    }
                    val hijri = getHijriDate(now, day.times, inputs.preferences.effectiveHijriOffset(location.zoneId))
                    emit(
                        TodayState(
                            now = now,
                            location = location,
                            times = day.times,
                            moment = prayerMomentAt(now, day.windows),
                            hijriDate = hijri,
                            reminders = day.reminders,
                            virtues = day.virtues,
                            previousIsha = day.previousIsha,
                            ramadan = ramadanTimes(now, hijri, day.windows),
                        ),
                    )
                    // Wake on the next whole second so the countdown changes in step with the clock.
                    delay(MILLIS_PER_SECOND - now.toEpochMilli() % MILLIS_PER_SECOND)
                }
            }

        private class DayCache(
            val times: DailyPrayerTimes,
            val windows: List<PrayerWindow>,
            val reminders: Map<Prayer, PrayerReminder>,
            val virtues: Map<Prayer, PrayerVirtue>,
            val previousIsha: PrayerVirtue,
        )

        private fun buildDay(
            today: LocalDate,
            location: GeoLocation,
            inputs: Inputs,
        ): DayCache {
            val times = getPrayerTimesForDate(today, location, inputs.settings)
            val yesterday = getPrayerTimesForDate(today.minusDays(1), location, inputs.settings)
            val windows =
                yesterday.windows +
                    times.windows +
                    getPrayerTimesForDate(today.plusDays(1), location, inputs.settings).windows
            val rulesByPrayer = inputs.rules.associateBy { it.prayer }
            val reminders =
                Prayer.entries.associateWith { prayer ->
                    val rule = rulesByPrayer[prayer] ?: DefaultReminderRules.forPrayer(prayer)
                    PrayerReminder(
                        rule = rule,
                        resolved =
                            if (rule.enabled) {
                                resolveReminderTime(
                                    times[prayer],
                                    rule,
                                    location.zoneId,
                                )
                            } else {
                                null
                            },
                    )
                }
            val virtues = getPrayerVirtues(times, location, inputs.settings).associateBy { it.prayer }
            val previousIsha = getPrayerVirtues(yesterday, location, inputs.settings).first { it.prayer == Prayer.ISHA }
            return DayCache(times, windows, reminders, virtues, previousIsha)
        }

        private companion object {
            const val MILLIS_PER_SECOND = 1_000L
            const val RAMADAN = 9
        }

        /**
         * During Ramadan (by the Maghrib-aware Hijri date, so it starts the evening before 1 Ramadan
         * and ends at Maghrib on the last day): Sehri ends at the next Fajr, Iftar is the next Maghrib.
         */
        private fun ramadanTimes(
            now: Instant,
            hijri: HijriDate,
            windows: List<PrayerWindow>,
        ): RamadanTimes? {
            if (hijri.month != RAMADAN) return null
            val fajr = windows.firstOrNull { it.prayer == Prayer.FAJR && it.start.isAfter(now) }?.start ?: return null
            val maghrib =
                windows.firstOrNull { it.prayer == Prayer.MAGHRIB && it.start.isAfter(now) }?.start ?: return null
            return RamadanTimes(sehriEnds = fajr, iftar = maghrib)
        }
    }
