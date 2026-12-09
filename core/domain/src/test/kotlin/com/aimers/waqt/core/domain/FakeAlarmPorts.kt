// In-memory fakes of the alarm-engine ports (scheduler, bookings, adhan log, device status)
// for unit tests of the scheduling and playback use cases.

package com.aimers.waqt.core.domain

import com.aimers.waqt.core.domain.model.AdhanLogEntry
import com.aimers.waqt.core.domain.model.AlarmKind
import com.aimers.waqt.core.domain.model.DeviceStatus
import com.aimers.waqt.core.domain.model.RingerMode
import com.aimers.waqt.core.domain.model.ScheduledAlarm
import com.aimers.waqt.core.domain.repository.AdhanLogRepository
import com.aimers.waqt.core.domain.repository.AlarmScheduler
import com.aimers.waqt.core.domain.repository.DeviceStatusProvider
import com.aimers.waqt.core.domain.repository.ScheduledAlarmRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.time.Instant

class FakeAlarmScheduler(
    var exact: Boolean = true,
) : AlarmScheduler {
    var upcoming: List<ScheduledAlarm> = emptyList()
    val oneOffs = mutableMapOf<AlarmKind, ScheduledAlarm>()
    var replaceCalls = 0

    override fun replaceUpcoming(alarms: List<ScheduledAlarm>) {
        upcoming = alarms
        replaceCalls++
    }

    override fun scheduleOneOff(alarm: ScheduledAlarm) {
        oneOffs[alarm.kind] = alarm
    }

    override fun cancelOneOff(kind: AlarmKind) {
        oneOffs.remove(kind)
    }

    override fun canScheduleExact() = exact
}

class FakeScheduledAlarmRepository : ScheduledAlarmRepository {
    override val booked = MutableStateFlow<List<ScheduledAlarm>>(emptyList())

    override suspend fun current() = booked.value

    override suspend fun replace(
        kinds: Set<AlarmKind>,
        alarms: List<ScheduledAlarm>,
    ) {
        booked.value = booked.value.filterNot { it.kind in kinds } + alarms
    }

    override suspend fun remove(id: String) {
        booked.value = booked.value.filterNot { it.id == id }
    }
}

class FakeAdhanLogRepository : AdhanLogRepository {
    val entries = MutableStateFlow<List<AdhanLogEntry>>(emptyList())
    override val latest = entries.map { it.maxByOrNull { e -> e.recordedAt } }

    override suspend fun record(entry: AdhanLogEntry) {
        entries.value = entries.value + entry
    }

    override suspend fun hasOutcome(alarmId: String) = entries.value.any { it.alarmId == alarmId }

    override suspend fun pruneBefore(instant: Instant) {
        entries.value =
            entries.value.filter { !it.recordedAt.isBefore(instant) }
    }
}

class FakeDeviceStatusProvider(
    var status: DeviceStatus = allowedStatus(),
) : DeviceStatusProvider {
    override fun current() = status
}

fun allowedStatus(
    ringerMode: RingerMode = RingerMode.NORMAL,
    dndActive: Boolean = false,
    autostart: Boolean = false,
) = DeviceStatus(
    notificationsAllowed = true,
    exactAlarmsAllowed = true,
    fullScreenAllowed = true,
    batteryUnrestricted = true,
    dndActive = dndActive,
    ringerMode = ringerMode,
    alarmVolumePercent = 70,
    manufacturer = if (autostart) "xiaomi" else "google",
    hasAutostartSetting = autostart,
)
