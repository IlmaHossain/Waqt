// The user-data database (`waqt.db`): reminder rules now; saved cities, scheduled alarms
// and the adhan log are added in later phases with migrations.

package com.aimers.waqt.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.aimers.waqt.core.database.reminder.ReminderRuleDao
import com.aimers.waqt.core.database.reminder.ReminderRuleEntity

@Database(entities = [ReminderRuleEntity::class], version = 1, exportSchema = true)
abstract class WaqtDatabase : RoomDatabase() {
    abstract fun reminderRuleDao(): ReminderRuleDao

    companion object {
        const val NAME = "waqt.db"
    }
}
