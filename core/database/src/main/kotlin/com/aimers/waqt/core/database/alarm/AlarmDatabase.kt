// The alarm bookkeeping database (`alarm.db`): scheduled alarms and the adhan log. Excluded
// from cloud backup (NFR-15). Its contents are rebuilt by scheduling, so a schema change may
// simply recreate it.

package com.aimers.waqt.core.database.alarm

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [ScheduledAlarmEntity::class, AdhanLogEntity::class], version = 1, exportSchema = true)
abstract class AlarmDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao

    companion object {
        const val NAME = "alarm.db"
    }
}
