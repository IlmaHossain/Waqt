// Robolectric tests: Bangla adhan notifications use the same prayer-based day-part word as the
// app (FR-LANG-03, ticket 17), and fall back to clock hours when the location isn't known.

package com.aimers.waqt.core.alarm

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.aimers.waqt.core.domain.calculation.AdhanPrayerTimeCalculator
import com.aimers.waqt.core.domain.model.AdhanSound
import com.aimers.waqt.core.domain.model.AlarmKind
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.DayPart
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.LocationMode
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.ScheduledAlarm
import com.aimers.waqt.core.domain.repository.CalculationSettingsRepository
import com.aimers.waqt.core.domain.repository.LocationRepository
import com.aimers.waqt.core.domain.usecase.GetDayPartUseCase
import com.aimers.waqt.core.domain.usecase.GetPrayerTimesForDateUseCase
import com.aimers.waqt.core.domain.usecase.ObserveCalculationSettingsUseCase
import com.aimers.waqt.core.domain.usecase.ObserveLocationUseCase
import com.aimers.waqt.core.ui.DayPartSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
class NotificationDayWordsTest {
    private val dhaka = GeoLocation(23.8103, 90.4125, ZoneId.of("Asia/Dhaka"))
    private val original = TimeZone.getDefault()

    private val bangla: Context =
        ApplicationProvider.getApplicationContext<Context>().let { base ->
            val config = Configuration(base.resources.configuration).apply { setLocale(Locale.forLanguageTag("bn")) }
            base.createConfigurationContext(config)
        }

    /** Isha's adhan at 6:31 PM in Dhaka on 3 Dec 2026: রাত by prayer times, সন্ধ্যা by clock hours. */
    private val isha =
        LocalDateTime.of(2026, 12, 3, 18, 31).atZone(dhaka.zoneId).toInstant().let {
            ScheduledAlarm(
                ScheduledAlarm.idFor(AlarmKind.ADHAN, Prayer.ISHA, it),
                AlarmKind.ADHAN,
                Prayer.ISHA,
                it,
                AdhanSound.MAKKAH,
                fajrVersion = false,
                playOnSilent = null,
            )
        }

    @Before fun phoneInDhaka() = TimeZone.setDefault(TimeZone.getTimeZone("Asia/Dhaka"))

    @After fun restoreZone() = TimeZone.setDefault(original)

    @Test
    fun `FR-LANG-03 Bangla adhan title uses the prayer-based word`() {
        val title = AdhanNotifications.title(bangla, isha, DayPartSource { _, _ -> DayPart.NIGHT })
        assertEquals("ইশা শুরু হয়েছে · রাত ৬:৩১", title)
    }

    @Test
    fun `FR-LANG-03 without a source the title falls back to clock hours`() {
        assertEquals("ইশা শুরু হয়েছে · সন্ধ্যা ৬:৩১", AdhanNotifications.title(bangla, isha))
    }

    private fun loader(location: GeoLocation?) =
        NotificationDayParts(
            ApplicationProvider.getApplicationContext(),
            ObserveLocationUseCase(
                object : LocationRepository {
                    override val currentLocation = MutableStateFlow(location)
                    override val locationMode = MutableStateFlow(LocationMode.MANUAL)

                    override suspend fun setLocation(
                        location: GeoLocation,
                        mode: LocationMode,
                    ) = Unit
                },
            ),
            ObserveCalculationSettingsUseCase(
                object : CalculationSettingsRepository {
                    override val settings = MutableStateFlow(CalculationSettings())

                    override suspend fun update(transform: (CalculationSettings) -> CalculationSettings) = Unit
                },
            ),
            GetDayPartUseCase(GetPrayerTimesForDateUseCase(AdhanPrayerTimeCalculator())),
        )

    @Test
    fun `FR-LANG-03 the loader builds a source from the saved location and settings`() {
        val source = runBlocking { loader(dhaka).load() }
        assertNotNull(source)
        assertEquals(DayPart.NIGHT, source!!.dayPartAt(isha.triggerAt, dhaka.zoneId))
        assertEquals(
            "ইশা শুরু হয়েছে · রাত ৬:৩১",
            AdhanNotifications.title(bangla, isha, source),
        )
    }

    @Test
    fun `FR-LANG-03 no saved location means no source, so clock hours are used`() {
        assertNull(runBlocking { loader(null).load() })
    }
}
