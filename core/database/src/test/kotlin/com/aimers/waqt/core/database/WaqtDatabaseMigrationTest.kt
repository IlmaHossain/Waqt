// Checks the real waqt.db migration path (never destructive): a v1 database with a saved
// reminder rule migrates to v2, the rule survives, and the new per-prayer silent override
// (FR-ADH-17) is null so it follows the global setting. Runs on Robolectric (JUnit 4).

package com.aimers.waqt.core.database

import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WaqtDatabaseMigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), WaqtDatabase::class.java)

    @Test
    fun migrate1To2KeepsRulesAndAddsNullOverride() {
        helper.createDatabase(DB, 1).use { db ->
            db.execSQL(
                "INSERT INTO reminder_rule (prayer, enabled, trigger_type, trigger_value, sound, pre_reminder_min) " +
                    "VALUES ('ASR', 1, 'EXACT_TIME', 990, 'MADINAH', 10)",
            )
        }

        helper.runMigrationsAndValidate(DB, 2, true, WaqtDatabase.MIGRATION_1_2).use { db ->
            db
                .query(
                    "SELECT trigger_value, sound, pre_reminder_min, play_on_silent FROM reminder_rule WHERE prayer = 'ASR'",
                ).use { c ->
                    assertTrue(c.moveToFirst())
                    assertEquals(990, c.getInt(0))
                    assertEquals("MADINAH", c.getString(1))
                    assertEquals(10, c.getInt(2))
                    assertTrue(c.isNull(3))
                }
        }
    }

    private companion object {
        const val DB = "migration-test.db"
    }
}
