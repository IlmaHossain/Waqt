// Tests that UserSettings survives a write/read round trip, that an empty file gives
// defaults, and that garbage bytes are reported as corruption (not a crash).

package com.aimers.waqt.core.datastore

import androidx.datastore.core.CorruptionException
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class UserSettingsSerializerTest {
    @Test
    fun `round trip keeps every field`() =
        runTest {
            val settings =
                UserSettings(
                    calculationMethod = "MUSLIM_WORLD_LEAGUE",
                    madhab = "SHAFI",
                    highLatitudeRule = "SEVENTH_OF_THE_NIGHT",
                    adjustmentsMinutes = mapOf("ISHA" to 2, "FAJR" to -3),
                    themeMode = "DARK",
                    useDynamicColor = true,
                    hijriOffsetDays = -1,
                    onboardingDone = true,
                    playOnSilent = false,
                    playDuringDnd = true,
                    autostartConfirmed = true,
                    location = StoredLocation(23.81, 90.41, "Asia/Dhaka", "Dhaka", "ঢাকা", "BD"),
                    locationMode = "MANUAL",
                )
            val out = ByteArrayOutputStream()
            UserSettingsSerializer.writeTo(settings, out)

            val read = UserSettingsSerializer.readFrom(ByteArrayInputStream(out.toByteArray()))

            assertEquals(settings, read)
        }

    @Test
    fun `FR-ADH-17 FR-ADH-11 silent and DND settings default to on and off`() =
        runTest {
            val read = UserSettingsSerializer.readFrom(ByteArrayInputStream(ByteArray(0)))
            assertEquals(true, read.playOnSilent)
            assertEquals(false, read.playDuringDnd)
        }

    @Test
    fun `empty file reads as defaults`() =
        runTest {
            assertEquals(UserSettings(), UserSettingsSerializer.readFrom(ByteArrayInputStream(ByteArray(0))))
        }

    @Test
    fun `garbage bytes are reported as corruption`() =
        runTest {
            assertThrows<CorruptionException> {
                UserSettingsSerializer.readFrom(ByteArrayInputStream(byteArrayOf(0x0A, 0x7F, 0x01)))
            }
        }
}
