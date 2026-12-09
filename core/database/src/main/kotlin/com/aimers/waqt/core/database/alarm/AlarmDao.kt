// Queries for alarm bookkeeping: replace bookings of some kinds atomically, list them, and
// read or prune the adhan log.

package com.aimers.waqt.core.database.alarm

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface AlarmDao {
    @Query("SELECT * FROM scheduled_alarm ORDER BY trigger_at")
    fun observeBooked(): Flow<List<ScheduledAlarmEntity>>

    @Query("SELECT * FROM scheduled_alarm ORDER BY trigger_at")
    suspend fun booked(): List<ScheduledAlarmEntity>

    @Query("DELETE FROM scheduled_alarm WHERE kind IN (:kinds)")
    suspend fun deleteKinds(kinds: List<String>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(alarms: List<ScheduledAlarmEntity>)

    @Transaction
    suspend fun replace(
        kinds: List<String>,
        alarms: List<ScheduledAlarmEntity>,
    ) {
        deleteKinds(kinds)
        insertAll(alarms)
    }

    @Query("DELETE FROM scheduled_alarm WHERE id = :id")
    suspend fun deleteBooked(id: String)

    @Insert
    suspend fun insertLog(entry: AdhanLogEntity)

    @Query("SELECT * FROM adhan_log ORDER BY recorded_at DESC LIMIT 1")
    fun observeLatestLog(): Flow<AdhanLogEntity?>

    @Query("SELECT EXISTS(SELECT 1 FROM adhan_log WHERE alarm_id = :alarmId)")
    suspend fun hasLog(alarmId: String): Boolean

    @Query("DELETE FROM adhan_log WHERE recorded_at < :before")
    suspend fun pruneLog(before: Long)
}
