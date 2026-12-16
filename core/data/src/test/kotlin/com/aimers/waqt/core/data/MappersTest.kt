// Tests the storage ↔ domain mappers: settings and reminder rules round-trip, damaged
// values fall back to defaults, and user search input becomes a safe FTS prefix query.

package com.aimers.waqt.core.data

import com.aimers.waqt.core.data.repository.toAppPreferences
import com.aimers.waqt.core.data.repository.toCalculationSettings
import com.aimers.waqt.core.data.repository.toDomain
import com.aimers.waqt.core.data.repository.toEntity
import com.aimers.waqt.core.data.repository.toFtsPrefixQuery
import com.aimers.waqt.core.data.repository.toGeoLocation
import com.aimers.waqt.core.data.repository.toStored
import com.aimers.waqt.core.data.repository.withAppPreferences
import com.aimers.waqt.core.data.repository.withCalculationSettings
import com.aimers.waqt.core.datastore.StoredLocation
import com.aimers.waqt.core.datastore.UserSettings
import com.aimers.waqt.core.domain.model.AdhanSound
import com.aimers.waqt.core.domain.model.AlarmKind
import com.aimers.waqt.core.domain.model.AppPreferences
import com.aimers.waqt.core.domain.model.CalculationMethod
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.HighLatitudeRule
import com.aimers.waqt.core.domain.model.LocalizedName
import com.aimers.waqt.core.domain.model.Madhab
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.ReminderRule
import com.aimers.waqt.core.domain.model.ReminderTrigger
import com.aimers.waqt.core.domain.model.ScheduledAlarm
import com.aimers.waqt.core.domain.model.ThemeMode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

class MappersTest {
    @Test
    fun `calculation settings round trip`() {
        val settings =
            CalculationSettings(
                method = CalculationMethod.MUSLIM_WORLD_LEAGUE,
                madhab = Madhab.SHAFI,
                highLatitudeRule = HighLatitudeRule.TWILIGHT_ANGLE,
                adjustmentsMinutes = mapOf(Prayer.ISHA to 2),
            )
        assertEquals(settings, UserSettings().withCalculationSettings(settings).toCalculationSettings())
    }

    @Test
    fun `unknown method name and out-of-range adjustment fall back to defaults`() {
        val stored = UserSettings(calculationMethod = "TEHRAN", adjustmentsMinutes = mapOf("ASR" to 99, "BOGUS" to 1))
        val result = stored.toCalculationSettings()
        assertEquals(CalculationMethod.KARACHI, result.method)
        assertEquals(emptyMap<Prayer, Int>(), result.adjustmentsMinutes)
    }

    @Test
    fun `app preferences round trip and Hijri offset is clamped`() {
        val prefs =
            AppPreferences(
                ThemeMode.DARK,
                useDynamicColor = true,
                hijriOffsetDays = -1,
                hijriOffsetUserSet = true,
                onboardingDone = true,
            )
        assertEquals(prefs, UserSettings().withAppPreferences(prefs).toAppPreferences())
        assertEquals(2, UserSettings(hijriOffsetDays = 9).toAppPreferences().hijriOffsetDays)
    }

    @Test
    fun `location round trip keeps both names, country and zone`() {
        val location = GeoLocation(23.81, 90.41, ZoneId.of("Asia/Dhaka"), LocalizedName("Dhaka", "ঢাকা"), "BD")
        assertEquals(location, location.toStored().toGeoLocation())
    }

    @Test
    fun `stored location with an invalid zone is dropped`() {
        assertNull(StoredLocation(1.0, 1.0, "Not/AZone").toGeoLocation())
    }

    @Test
    fun `reminder rules round trip for every trigger`() {
        listOf(
            ReminderTrigger.AtStart,
            ReminderTrigger.AfterStart(15),
            ReminderTrigger.BeforeEnd(10),
            ReminderTrigger.ExactTime(LocalTime.of(16, 30)),
        ).forEach { trigger ->
            val rule =
                ReminderRule(
                    Prayer.ASR,
                    true,
                    trigger,
                    AdhanSound.SHORT_TAKBIR,
                    preReminderMinutes = 10,
                )
            assertEquals(rule, rule.toEntity().toDomain())
        }
    }

    @Test
    fun `FR-ADH-06 a stored voice without its own recording reads as Makkah`() {
        AdhanSound.fullAdhans.filter { it !in AdhanSound.recordedAdhans }.forEach { voice ->
            val rule = ReminderRule(Prayer.ASR, true, ReminderTrigger.AtStart, voice)
            assertEquals(AdhanSound.MAKKAH, rule.toEntity().toDomain()?.sound, "$voice")
        }
    }

    @Test
    fun `FR-ADH-17 a stored per-prayer silent override is ignored in v1_0`() {
        val entity = ReminderRule(Prayer.ASR, true, ReminderTrigger.AtStart, AdhanSound.MAKKAH).toEntity()
        assertEquals(null, entity.playOnSilent)
        assertEquals(
            ReminderRule(Prayer.ASR, true, ReminderTrigger.AtStart, AdhanSound.MAKKAH),
            entity.copy(playOnSilent = false).toDomain(),
        )
    }

    @Test
    fun `scheduled alarms round trip, including a test alarm with no prayer`() {
        listOf(
            ScheduledAlarm(
                "ADHAN:ASR:1",
                AlarmKind.ADHAN,
                Prayer.ASR,
                Instant.ofEpochSecond(1_800_000_000),
                AdhanSound.MAKKAH,
                false,
                false,
                clamped = true,
            ),
            ScheduledAlarm(
                "TEST:-:2",
                AlarmKind.TEST,
                null,
                Instant.ofEpochSecond(1_800_000_060),
                AdhanSound.MAKKAH,
                false,
                null,
            ),
        ).forEach { assertEquals(it, it.toEntity().toDomain()) }
    }

    @Test
    fun `FTS query makes every word a prefix and strips syntax`() {
        assertEquals("chatt*", toFtsPrefixQuery("Chatt"))
        assertEquals("new* yor*", toFtsPrefixQuery("  New   Yor "))
        assertEquals("a* b*", toFtsPrefixQuery("a\" OR b*"))
        assertEquals("চট্ট*", toFtsPrefixQuery("চট্ট"))
        assertNull(toFtsPrefixQuery(" \"* "))
    }

    @Test
    fun `FR-CAL-03 pre-v1_2 settings - a stored 0 uses the default, a non-zero offset stays the user's`() {
        assertEquals(false, UserSettings(hijriOffsetDays = 0).toAppPreferences().hijriOffsetUserSet)
        val old = UserSettings(hijriOffsetDays = -2).toAppPreferences()
        assertEquals(true, old.hijriOffsetUserSet)
        assertEquals(-2, old.hijriOffsetDays)
    }

    @Test
    fun `FR-CAL-03 an explicit 0 chosen by the user round trips`() {
        val prefs =
            com.aimers.waqt.core.domain.model
                .AppPreferences(hijriOffsetDays = 0, hijriOffsetUserSet = true)
        assertEquals(prefs, UserSettings().withAppPreferences(prefs).toAppPreferences())
    }
}
