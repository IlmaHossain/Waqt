// Robolectric tests: an adhan that plays before the first unlock after a reboot keeps its outcome
// in device-protected storage, so Diagnostics doesn't later call it "missed" (NFR-04, FR-REL-05).

package com.aimers.waqt.core.alarm

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.aimers.waqt.core.domain.model.AdhanOutcome
import com.aimers.waqt.core.domain.model.AdhanSound
import com.aimers.waqt.core.domain.model.AlarmKind
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.ScheduledAlarm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
class PendingOutcomesTest {
    private val store = DirectBootStore(ApplicationProvider.getApplicationContext<Context>())
    private val asr =
        Instant.parse("2026-12-16T09:38:00Z").let {
            ScheduledAlarm(
                ScheduledAlarm.idFor(AlarmKind.ADHAN, Prayer.ASR, it),
                AlarmKind.ADHAN,
                Prayer.ASR,
                it,
                AdhanSound.MAKKAH,
                false,
                null,
            )
        }

    @Test
    fun `NFR-04 outcomes saved while locked come back once, with their alarm and time`() {
        val at = Instant.parse("2026-12-16T09:40:34Z")
        store.savePendingOutcome(asr, AdhanOutcome.PLAYED_FULLY, at)
        val pending = store.takePendingOutcomes()
        assertEquals(listOf(PendingOutcome(asr, AdhanOutcome.PLAYED_FULLY, at)), pending)
        assertTrue("taken outcomes are cleared", store.takePendingOutcomes().isEmpty())
    }

    @Test
    fun `NFR-04 several outcomes are all kept`() {
        val later = asr.copy(id = asr.id + "-2", triggerAt = asr.triggerAt.plusSeconds(60))
        store.savePendingOutcome(asr, AdhanOutcome.PLAYED_FULLY, asr.triggerAt.plusSeconds(150))
        store.savePendingOutcome(later, AdhanOutcome.STOPPED, later.triggerAt.plusSeconds(10))
        assertEquals(2, store.takePendingOutcomes().size)
    }
}
