// Use cases that drive the alarm engine: book the next alarms (FR-ADH-13, FR-ADH-14), detect
// missed adhans, snooze (FR-ADH-09), test adhan in 1 minute (FR-REL-04), record outcomes and
// decide playback (FR-ADH-11/17). All time comes from the injected Clock.

package com.aimers.waqt.core.domain.usecase

import com.aimers.waqt.core.domain.model.AdhanLogEntry
import com.aimers.waqt.core.domain.model.AdhanOutcome
import com.aimers.waqt.core.domain.model.AdhanSound
import com.aimers.waqt.core.domain.model.AlarmKind
import com.aimers.waqt.core.domain.model.PlaybackMode
import com.aimers.waqt.core.domain.model.ScheduledAlarm
import com.aimers.waqt.core.domain.repository.AdhanLogRepository
import com.aimers.waqt.core.domain.repository.AlarmScheduler
import com.aimers.waqt.core.domain.repository.AppPreferencesRepository
import com.aimers.waqt.core.domain.repository.CalculationSettingsRepository
import com.aimers.waqt.core.domain.repository.DeviceStatusProvider
import com.aimers.waqt.core.domain.repository.LocationRepository
import com.aimers.waqt.core.domain.repository.ReminderRuleRepository
import com.aimers.waqt.core.domain.repository.ScheduledAlarmRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.Duration
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Books the next 1–2 prayer alarms. Safe to call from anywhere at any time: it is idempotent
 * and serialised, because a receiver and an in-app change can run it at the same moment.
 */
@Singleton
class ScheduleAllRemindersUseCase
    @Inject
    constructor(
        private val locationRepository: LocationRepository,
        private val calculationSettingsRepository: CalculationSettingsRepository,
        private val appPreferencesRepository: AppPreferencesRepository,
        private val reminderRuleRepository: ReminderRuleRepository,
        private val computeUpcomingAlarms: ComputeUpcomingAlarmsUseCase,
        private val alarmScheduler: AlarmScheduler,
        private val scheduledAlarmRepository: ScheduledAlarmRepository,
        private val adhanLogRepository: AdhanLogRepository,
        private val clock: Clock,
    ) {
        private val mutex = Mutex()

        /**
         * @param firingAlarmId the alarm being delivered right now, never booked again.
         * @return the alarms now booked.
         */
        suspend operator fun invoke(firingAlarmId: String? = null): List<ScheduledAlarm> =
            mutex.withLock {
                val now = clock.instant()
                recordMissed(now, firingAlarmId)

                val location = locationRepository.currentLocation.first()
                val onboarded = appPreferencesRepository.preferences.first().onboardingDone
                val upcoming =
                    if (location == null || !onboarded) {
                        emptyList()
                    } else {
                        computeUpcomingAlarms(
                            now = now,
                            location = location,
                            settings = calculationSettingsRepository.settings.first(),
                            rules = reminderRuleRepository.rules.first(),
                            exclude = setOfNotNull(firingAlarmId),
                        )
                    }
                alarmScheduler.replaceUpcoming(upcoming)
                scheduledAlarmRepository.replace(PRAYER_KINDS, upcoming)
                adhanLogRepository.pruneBefore(now.minus(LOG_RETENTION))
                upcoming
            }

        /** A booked alarm whose time passed long ago with no outcome logged was missed (FR-REL-05). */
        private suspend fun recordMissed(
            now: java.time.Instant,
            firingAlarmId: String?,
        ) {
            scheduledAlarmRepository
                .current()
                .filter { it.id != firingAlarmId && it.triggerAt.isBefore(now.minus(MISSED_GRACE)) }
                .forEach { alarm ->
                    if (!adhanLogRepository.hasOutcome(alarm.id)) {
                        adhanLogRepository.record(
                            AdhanLogEntry(
                                alarm.id,
                                alarm.kind,
                                alarm.prayer,
                                alarm.triggerAt,
                                AdhanOutcome.MISSED,
                                now,
                            ),
                        )
                    }
                    if (alarm.kind == AlarmKind.SNOOZE ||
                        alarm.kind == AlarmKind.TEST
                    ) {
                        scheduledAlarmRepository.remove(alarm.id)
                    }
                }
        }

        private companion object {
            val PRAYER_KINDS = setOf(AlarmKind.ADHAN, AlarmKind.PRE_REMINDER)
            val MISSED_GRACE: Duration = Duration.ofMinutes(10)
            val LOG_RETENTION: Duration = Duration.ofDays(30)
        }
    }

/** Snooze: the same adhan again in 5 minutes (FR-ADH-09). */
class SnoozeAdhanUseCase
    @Inject
    constructor(
        private val alarmScheduler: AlarmScheduler,
        private val scheduledAlarmRepository: ScheduledAlarmRepository,
        private val clock: Clock,
    ) {
        suspend operator fun invoke(alarm: ScheduledAlarm): ScheduledAlarm {
            val at = clock.instant().plus(SNOOZE)
            val snooze =
                alarm.copy(
                    id = ScheduledAlarm.idFor(AlarmKind.SNOOZE, alarm.prayer, at),
                    kind = AlarmKind.SNOOZE,
                    triggerAt = at,
                )
            alarmScheduler.scheduleOneOff(snooze)
            scheduledAlarmRepository.replace(setOf(AlarmKind.SNOOZE), listOf(snooze))
            return snooze
        }

        companion object {
            val SNOOZE: Duration = Duration.ofMinutes(5)
        }
    }

/** "Test adhan in 1 minute" with the Makkah adhan (FR-REL-04, AT-10). */
class TestAdhanUseCase
    @Inject
    constructor(
        private val alarmScheduler: AlarmScheduler,
        private val scheduledAlarmRepository: ScheduledAlarmRepository,
        private val clock: Clock,
    ) {
        suspend fun schedule(): ScheduledAlarm {
            val at = clock.instant().plus(DELAY)
            val test =
                ScheduledAlarm(
                    id = ScheduledAlarm.idFor(AlarmKind.TEST, null, at),
                    kind = AlarmKind.TEST,
                    prayer = null,
                    triggerAt = at,
                    sound = AdhanSound.MAKKAH,
                    fajrVersion = false,
                    playOnSilent = null,
                )
            alarmScheduler.scheduleOneOff(test)
            scheduledAlarmRepository.replace(setOf(AlarmKind.TEST), listOf(test))
            return test
        }

        suspend fun cancel() {
            alarmScheduler.cancelOneOff(AlarmKind.TEST)
            scheduledAlarmRepository.replace(setOf(AlarmKind.TEST), emptyList())
        }

        companion object {
            val DELAY: Duration = Duration.ofSeconds(60)
        }
    }

class RecordAdhanOutcomeUseCase
    @Inject
    constructor(
        private val adhanLogRepository: AdhanLogRepository,
        private val scheduledAlarmRepository: ScheduledAlarmRepository,
        private val clock: Clock,
    ) {
        /** @param at when it happened; an outcome kept from before the first unlock passes its own time. */
        suspend operator fun invoke(
            alarm: ScheduledAlarm,
            outcome: AdhanOutcome,
            at: java.time.Instant = clock.instant(),
        ) {
            adhanLogRepository.record(
                AdhanLogEntry(alarm.id, alarm.kind, alarm.prayer, alarm.triggerAt, outcome, at),
            )
            if (alarm.kind == AlarmKind.SNOOZE ||
                alarm.kind == AlarmKind.TEST
            ) {
                scheduledAlarmRepository.remove(alarm.id)
            }
        }
    }

/** Decides how an alarm is delivered right now, from the phone's state and the user's settings. */
class DecidePlaybackUseCase
    @Inject
    constructor(
        private val deviceStatusProvider: DeviceStatusProvider,
        private val appPreferencesRepository: AppPreferencesRepository,
    ) {
        suspend operator fun invoke(alarm: ScheduledAlarm): PlaybackMode {
            val status = deviceStatusProvider.current()
            val preferences = appPreferencesRepository.preferences.first()
            return AudioPolicy.decide(
                sound = alarm.sound,
                ringerMode = status.ringerMode,
                dndActive = status.dndActive,
                playOnSilent = alarm.playOnSilent ?: preferences.playOnSilent,
                playDuringDnd = preferences.playDuringDnd,
                notificationsAllowed = status.notificationsAllowed,
            )
        }
    }
