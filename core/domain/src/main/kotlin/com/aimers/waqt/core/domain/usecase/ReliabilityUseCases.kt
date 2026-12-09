// Use cases for the "Make adhan reliable" checklist and diagnostics (FR-REL-01…05): which
// checks pass, what is booked next, the last adhan's outcome, and a ticking clock for the
// test-adhan countdown.

package com.aimers.waqt.core.domain.usecase

import com.aimers.waqt.core.domain.model.AdhanLogEntry
import com.aimers.waqt.core.domain.model.DeviceStatus
import com.aimers.waqt.core.domain.model.ReliabilityCheck
import com.aimers.waqt.core.domain.model.ReliabilityItem
import com.aimers.waqt.core.domain.model.ScheduledAlarm
import com.aimers.waqt.core.domain.repository.AdhanLogRepository
import com.aimers.waqt.core.domain.repository.AppPreferencesRepository
import com.aimers.waqt.core.domain.repository.DeviceStatusProvider
import com.aimers.waqt.core.domain.repository.ScheduledAlarmRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import java.time.Clock
import java.time.Instant
import javax.inject.Inject

class GetDeviceStatusUseCase
    @Inject
    constructor(
        private val deviceStatusProvider: DeviceStatusProvider,
    ) {
        operator fun invoke(): DeviceStatus = deviceStatusProvider.current()
    }

class GetReliabilityChecklistUseCase
    @Inject
    constructor(
        private val deviceStatusProvider: DeviceStatusProvider,
        private val appPreferencesRepository: AppPreferencesRepository,
    ) {
        /** Autostart is listed only on phones that have such a setting; it passes once the user opened it. */
        suspend operator fun invoke(): List<ReliabilityItem> =
            checklist(deviceStatusProvider.current(), appPreferencesRepository.preferences.first().autostartConfirmed)

        companion object {
            fun checklist(
                status: DeviceStatus,
                autostartConfirmed: Boolean,
            ): List<ReliabilityItem> =
                buildList {
                    add(ReliabilityItem(ReliabilityCheck.NOTIFICATIONS, status.notificationsAllowed))
                    add(ReliabilityItem(ReliabilityCheck.EXACT_ALARMS, status.exactAlarmsAllowed))
                    add(ReliabilityItem(ReliabilityCheck.FULL_SCREEN, status.fullScreenAllowed))
                    add(ReliabilityItem(ReliabilityCheck.BATTERY, status.batteryUnrestricted))
                    if (status.hasAutostartSetting) add(ReliabilityItem(ReliabilityCheck.AUTOSTART, autostartConfirmed))
                }
        }
    }

class ConfirmAutostartUseCase
    @Inject
    constructor(
        private val appPreferencesRepository: AppPreferencesRepository,
    ) {
        suspend operator fun invoke() = appPreferencesRepository.update { it.copy(autostartConfirmed = true) }
    }

class ObserveScheduledAlarmsUseCase
    @Inject
    constructor(
        private val scheduledAlarmRepository: ScheduledAlarmRepository,
        private val adhanLogRepository: AdhanLogRepository,
    ) {
        val booked: Flow<List<ScheduledAlarm>> get() = scheduledAlarmRepository.booked
        val lastOutcome: Flow<AdhanLogEntry?> get() = adhanLogRepository.latest
    }

/** The injected Clock's time, every second on the second (diagnostics countdown). */
class ObserveClockUseCase
    @Inject
    constructor(
        private val clock: Clock,
    ) {
        operator fun invoke(): Flow<Instant> =
            flow {
                while (true) {
                    val now = clock.instant()
                    emit(now)
                    delay(1_000 - now.toEpochMilli() % 1_000)
                }
            }
    }
