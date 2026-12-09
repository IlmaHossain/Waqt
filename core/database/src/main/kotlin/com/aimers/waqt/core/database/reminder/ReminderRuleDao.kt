// Reads and writes reminder rules. `insertMissing` seeds defaults without overwriting the
// user's existing rules.

package com.aimers.waqt.core.database.reminder

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderRuleDao {
    @Query("SELECT * FROM reminder_rule")
    fun observeAll(): Flow<List<ReminderRuleEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissing(rules: List<ReminderRuleEntity>)

    @Upsert
    suspend fun upsert(rule: ReminderRuleEntity)

    @Query("UPDATE reminder_rule SET enabled = :enabled WHERE prayer = :prayer")
    suspend fun setEnabled(
        prayer: String,
        enabled: Boolean,
    )
}
