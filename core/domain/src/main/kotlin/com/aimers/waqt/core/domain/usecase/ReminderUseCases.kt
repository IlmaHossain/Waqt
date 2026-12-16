// Use cases for the reminder editor and the reminders list: read and save one prayer's rule
// (FR-ADH-01…05, FR-ADH-17), today's window for the picker and window bar (FR-ADH-03), and the
// global silent/DND switches, and sound previews (FR-ADH-08). Saving triggers rescheduling through the scheduling observer.

package com.aimers.waqt.core.domain.usecase

import com.aimers.waqt.core.domain.model.AdhanSound
import com.aimers.waqt.core.domain.model.DailyPrayerTimes
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.PrayerVirtue
import com.aimers.waqt.core.domain.model.ReminderRule
import com.aimers.waqt.core.domain.repository.CalculationSettingsRepository
import com.aimers.waqt.core.domain.repository.LocationRepository
import com.aimers.waqt.core.domain.repository.ReminderRuleRepository
import com.aimers.waqt.core.domain.repository.SoundPreviewPlayer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

class ObserveReminderRulesUseCase
    @Inject
    constructor(
        private val reminderRuleRepository: ReminderRuleRepository,
    ) {
        operator fun invoke(): Flow<List<ReminderRule>> = reminderRuleRepository.rules
    }

class SaveReminderRuleUseCase
    @Inject
    constructor(
        private val reminderRuleRepository: ReminderRuleRepository,
    ) {
        suspend operator fun invoke(rule: ReminderRule) = reminderRuleRepository.save(rule)
    }

/** Today's windows at the current location, or `null` before a location is set. */
class ObserveTodayTimesUseCase
    @Inject
    constructor(
        private val locationRepository: LocationRepository,
        private val calculationSettingsRepository: CalculationSettingsRepository,
        private val getTodayPrayerTimes: GetTodayPrayerTimesUseCase,
        private val getPrayerVirtues: GetPrayerVirtuesUseCase,
    ) {
        operator fun invoke(): Flow<DailyPrayerTimes?> =
            combine(locationRepository.currentLocation, calculationSettingsRepository.settings) { location, settings ->
                location?.let { getTodayPrayerTimes(it, settings) }
            }

        /** Today's windows plus each prayer's makruh times by school (FR-PT-09), for the editor. */
        fun withVirtues(): Flow<Pair<DailyPrayerTimes, Map<Prayer, PrayerVirtue>>?> =
            combine(locationRepository.currentLocation, calculationSettingsRepository.settings) { location, settings ->
                location?.let {
                    val times = getTodayPrayerTimes(it, settings)
                    times to getPrayerVirtues(times, it, settings).associateBy { virtue -> virtue.prayer }
                }
            }
    }

/** Sound previews in the sound picker (FR-ADH-08). */
class PreviewSoundUseCase
    @Inject
    constructor(
        private val player: SoundPreviewPlayer,
    ) {
        val playing: StateFlow<AdhanSound?> get() = player.playing

        /** "Vibrate only" previews by vibrating once in the alarm's pattern, if the phone can. */
        val canVibrate: Boolean get() = player.canVibrate

        fun play(
            sound: AdhanSound,
            fajrVersion: Boolean,
        ) = player.play(sound, fajrVersion)

        fun stop() = player.stop()
    }
