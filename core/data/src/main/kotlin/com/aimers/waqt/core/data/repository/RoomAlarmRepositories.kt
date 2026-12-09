// Alarm bookkeeping repositories over alarm.db: what is booked (missed-adhan detection,
// diagnostics) and the adhan outcome log (FR-REL-05). Unknown enum names are dropped, not crashed on.

package com.aimers.waqt.core.data.repository

import com.aimers.waqt.core.database.alarm.AdhanLogEntity
import com.aimers.waqt.core.database.alarm.AlarmDao
import com.aimers.waqt.core.database.alarm.ScheduledAlarmEntity
import com.aimers.waqt.core.domain.model.AdhanLogEntry
import com.aimers.waqt.core.domain.model.AdhanOutcome
import com.aimers.waqt.core.domain.model.AdhanSound
import com.aimers.waqt.core.domain.model.AlarmKind
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.ScheduledAlarm
import com.aimers.waqt.core.domain.repository.AdhanLogRepository
import com.aimers.waqt.core.domain.repository.ScheduledAlarmRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject

class RoomScheduledAlarmRepository
    @Inject
    constructor(
        private val dao: AlarmDao,
    ) : ScheduledAlarmRepository {
        override val booked: Flow<List<ScheduledAlarm>> =
            dao.observeBooked().map { list ->
                list.mapNotNull { it.toDomain() }
            }

        override suspend fun current(): List<ScheduledAlarm> = dao.booked().mapNotNull { it.toDomain() }

        override suspend fun replace(
            kinds: Set<AlarmKind>,
            alarms: List<ScheduledAlarm>,
        ) = dao.replace(kinds.map { it.name }, alarms.map { it.toEntity() })

        override suspend fun remove(id: String) = dao.deleteBooked(id)
    }

class RoomAdhanLogRepository
    @Inject
    constructor(
        private val dao: AlarmDao,
    ) : AdhanLogRepository {
        override val latest: Flow<AdhanLogEntry?> = dao.observeLatestLog().map { it?.toDomain() }

        override suspend fun record(entry: AdhanLogEntry) =
            dao.insertLog(
                AdhanLogEntity(
                    alarmId = entry.alarmId,
                    kind = entry.kind.name,
                    prayer = entry.prayer?.name,
                    scheduledAt = entry.scheduledAt.toEpochMilli(),
                    outcome = entry.outcome.name,
                    recordedAt = entry.recordedAt.toEpochMilli(),
                ),
            )

        override suspend fun hasOutcome(alarmId: String): Boolean = dao.hasLog(alarmId)

        override suspend fun pruneBefore(instant: Instant) = dao.pruneLog(instant.toEpochMilli())
    }

private inline fun <reified E : Enum<E>> enumOrNull(name: String?): E? = enumValues<E>().firstOrNull { it.name == name }

internal fun ScheduledAlarm.toEntity() =
    ScheduledAlarmEntity(
        id = id,
        kind = kind.name,
        prayer = prayer?.name,
        triggerAt = triggerAt.toEpochMilli(),
        sound = sound.name,
        fajrVersion = fajrVersion,
        playOnSilent = playOnSilent,
        clamped = clamped,
    )

internal fun ScheduledAlarmEntity.toDomain(): ScheduledAlarm? {
    val kind = enumOrNull<AlarmKind>(kind) ?: return null
    return ScheduledAlarm(
        id = id,
        kind = kind,
        prayer = enumOrNull<Prayer>(prayer),
        triggerAt = Instant.ofEpochMilli(triggerAt),
        sound = enumOrNull<AdhanSound>(sound) ?: AdhanSound.MAKKAH,
        fajrVersion = fajrVersion,
        playOnSilent = playOnSilent,
        clamped = clamped,
    )
}

internal fun AdhanLogEntity.toDomain(): AdhanLogEntry? {
    val kind = enumOrNull<AlarmKind>(kind) ?: return null
    val outcome = enumOrNull<AdhanOutcome>(outcome) ?: return null
    return AdhanLogEntry(
        alarmId,
        kind,
        enumOrNull<Prayer>(prayer),
        Instant.ofEpochMilli(scheduledAt),
        outcome,
        Instant.ofEpochMilli(recordedAt),
    )
}
