// The user-data database (`waqt.db`): reminder rules (saved cities later). Schema changes
// ship as migrations, never destructive. Alarm bookkeeping lives in AlarmDatabase instead.

package com.aimers.waqt.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.aimers.waqt.core.database.reminder.ReminderRuleDao
import com.aimers.waqt.core.database.reminder.ReminderRuleEntity

@Database(entities = [ReminderRuleEntity::class], version = 2, exportSchema = true)
abstract class WaqtDatabase : RoomDatabase() {
    abstract fun reminderRuleDao(): ReminderRuleDao

    companion object {
        const val NAME = "waqt.db"

        /** v2 adds the per-prayer "play on silent" override (FR-ADH-17). Existing rules keep following the global setting. */
        val MIGRATION_1_2 =
            object : Migration(1, 2) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL("ALTER TABLE `reminder_rule` ADD COLUMN `play_on_silent` INTEGER DEFAULT NULL")
                }
            }

        val ALL_MIGRATIONS = arrayOf(MIGRATION_1_2)
    }
}
