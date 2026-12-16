// ReminderEditorViewModel against the real use cases with in-memory repositories: the draft
// resolved against today's window, the window clamp warning (FR-ADH-04), trigger modes
// (FR-ADH-02), heads-up (FR-ADH-05), per-prayer silent override (FR-ADH-17) and saving.

package com.aimers.waqt.feature.reminder.editor

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.aimers.waqt.core.domain.calculation.AdhanPrayerTimeCalculator
import com.aimers.waqt.core.domain.model.AdhanSound
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.DefaultReminderRules
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.LocationMode
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.ReminderRule
import com.aimers.waqt.core.domain.model.ReminderTrigger
import com.aimers.waqt.core.domain.repository.CalculationSettingsRepository
import com.aimers.waqt.core.domain.repository.LocationRepository
import com.aimers.waqt.core.domain.repository.ReminderRuleRepository
import com.aimers.waqt.core.domain.usecase.GetPrayerTimesForDateUseCase
import com.aimers.waqt.core.domain.usecase.GetPrayerVirtuesUseCase
import com.aimers.waqt.core.domain.usecase.GetTodayPrayerTimesUseCase
import com.aimers.waqt.core.domain.usecase.ObserveReminderRulesUseCase
import com.aimers.waqt.core.domain.usecase.ObserveTodayTimesUseCase
import com.aimers.waqt.core.domain.usecase.ResolveReminderTimeUseCase
import com.aimers.waqt.core.domain.usecase.SaveReminderRuleUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ReminderEditorViewModelTest {
    private val dhaka = GeoLocation(latitude = 23.8103, longitude = 90.4125, zoneId = ZoneId.of("Asia/Dhaka"))
    private val rules = MutableStateFlow(DefaultReminderRules.all)
    private val prayer = Prayer.ASR
    private val savedHandle = SavedStateHandle(mapOf("prayer" to prayer))

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(): ReminderEditorViewModel {
        val clock = Clock.fixed(Instant.parse("2026-12-03T10:00:00+06:00"), ZoneOffset.UTC)
        val ruleRepository =
            object : ReminderRuleRepository {
                override val rules = this@ReminderEditorViewModelTest.rules

                override suspend fun save(rule: ReminderRule) {
                    rules.value = rules.value.map { if (it.prayer == rule.prayer) rule else it }
                }

                override suspend fun setEnabled(
                    prayer: Prayer,
                    enabled: Boolean,
                ) = save(rules.value.first { it.prayer == prayer }.copy(enabled = enabled))
            }
        val times = GetPrayerTimesForDateUseCase(AdhanPrayerTimeCalculator())
        return ReminderEditorViewModel(
            savedHandle,
            ObserveReminderRulesUseCase(ruleRepository),
            ObserveTodayTimesUseCase(
                object : LocationRepository {
                    override val currentLocation = MutableStateFlow<GeoLocation?>(dhaka)
                    override val locationMode = MutableStateFlow(LocationMode.entries.first())

                    override suspend fun setLocation(
                        location: GeoLocation,
                        mode: LocationMode,
                    ) = Unit
                },
                object : CalculationSettingsRepository {
                    override val settings = MutableStateFlow(CalculationSettings())

                    override suspend fun update(transform: (CalculationSettings) -> CalculationSettings) = Unit
                },
                GetTodayPrayerTimesUseCase(times, clock),
                GetPrayerVirtuesUseCase(AdhanPrayerTimeCalculator()),
            ),
            ResolveReminderTimeUseCase(),
            SaveReminderRuleUseCase(ruleRepository),
        )
    }

    private suspend fun ReminderEditorViewModel.loaded(block: suspend (ReminderEditorViewModel) -> Unit) {
        uiState.test {
            expectMostRecentItem()
            block(this@loaded)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `loads the stored rule and resolves it to the window start`() =
        runTest {
            val viewModel = viewModel()
            viewModel.loaded {
                val state = it.uiState.value
                val window = state.window!!
                assertEquals(DefaultReminderRules.forPrayer(prayer), state.rule)
                assertEquals(TriggerMode.AT_START, state.mode)
                assertEquals(window.start, state.resolved!!.triggerAt)
                assertFalse(state.resolved.wasClamped)
            }
        }

    @Test
    fun `FR-ADH-04 an exact time outside the window is clamped and flagged`() =
        runTest {
            val viewModel = viewModel()
            viewModel.loaded {
                val window = it.uiState.value.window!!
                // 03:00 local is long before Asr starts.
                it.setExactTime(LocalTime.of(3, 0))
                val resolved = it.uiState.value.resolved!!
                assertTrue(resolved.wasClamped)
                assertEquals(window.start, resolved.triggerAt)

                // 23:30 local is past the end of Asr, so it lands on end - 1 min.
                it.setExactTime(LocalTime.of(23, 30))
                val late = it.uiState.value.resolved!!
                assertTrue(late.wasClamped)
                assertEquals(window.end.minus(Duration.ofMinutes(1)), late.triggerAt)
            }
        }

    @Test
    fun `FR-ADH-02 an exact time inside the window is kept without a warning`() =
        runTest {
            val viewModel = viewModel()
            viewModel.loaded {
                val window = it.uiState.value.window!!
                val inside =
                    window.start
                        .atZone(dhaka.zoneId)
                        .toLocalTime()
                        .plusMinutes(20)
                        .withSecond(0)
                        .withNano(0)
                it.setExactTime(inside)
                val state = it.uiState.value
                assertEquals(TriggerMode.EXACT_TIME, state.mode)
                assertFalse(state.resolved!!.wasClamped)
                assertEquals(
                    inside,
                    state.resolved
                        .triggerAt
                        .atZone(dhaka.zoneId)
                        .toLocalTime(),
                )
            }
        }

    @Test
    fun `FR-ADH-02 after-start and before-end are offset from the window edges`() =
        runTest {
            val viewModel = viewModel()
            viewModel.loaded {
                val window = it.uiState.value.window!!
                it.setMode(TriggerMode.AFTER_START)
                it.setMinutes(30)
                assertEquals(
                    window.start.plus(Duration.ofMinutes(30)),
                    it.uiState.value.resolved!!
                        .triggerAt,
                )

                it.setMode(TriggerMode.BEFORE_END)
                it.setMinutes(30)
                assertEquals(
                    window.end.minus(Duration.ofMinutes(30)),
                    it.uiState.value.resolved!!
                        .triggerAt,
                )
            }
        }

    @Test
    fun `minutes are limited so the reminder stays inside the window`() =
        runTest {
            val viewModel = viewModel()
            viewModel.loaded {
                val state = it.uiState.value
                it.setMode(TriggerMode.AFTER_START)
                it.setMinutes(ReminderRule.MINUTES_RANGE.last)
                val trigger =
                    it.uiState.value.rule!!
                        .trigger as ReminderTrigger.AfterStart
                assertEquals(state.maxMinutes, trigger.minutes)
                assertFalse(
                    it.uiState.value.resolved!!
                        .wasClamped,
                )
            }
        }

    @Test
    fun `switching to exact time starts from the current resolved time`() =
        runTest {
            val viewModel = viewModel()
            viewModel.loaded {
                it.setMode(TriggerMode.AFTER_START)
                it.setMinutes(15)
                val before =
                    it.uiState.value.resolved!!
                        .triggerAt
                it.setMode(TriggerMode.EXACT_TIME)
                val after = it.uiState.value.resolved!!
                assertEquals(before, after.triggerAt)
                assertFalse(after.wasClamped)
            }
        }

    @Test
    fun `FR-ADH-05 heads-up defaults on and is bounded`() =
        runTest {
            val viewModel = viewModel()
            viewModel.loaded {
                it.setHeadsUp(true)
                assertEquals(
                    10,
                    it.uiState.value.rule!!
                        .preReminderMinutes,
                )
                it.changeHeadsUpMinutes(-1000)
                assertEquals(
                    ReminderRule.PRE_REMINDER_RANGE.first,
                    it.uiState.value.rule!!
                        .preReminderMinutes,
                )
                it.changeHeadsUpMinutes(1000)
                assertEquals(
                    ReminderRule.PRE_REMINDER_RANGE.last,
                    it.uiState.value.rule!!
                        .preReminderMinutes,
                )
                it.setHeadsUp(false)
                assertNull(
                    it.uiState.value.rule!!
                        .preReminderMinutes,
                )
            }
        }

    @Test
    fun `UC-02 unsaved changes are tracked, and discard is asked then cancelled`() =
        runTest {
            val viewModel = viewModel()
            viewModel.loaded {
                assertFalse(it.uiState.value.hasUnsavedChanges)
                it.setEnabled(false)
                assertTrue(it.uiState.value.hasUnsavedChanges)
                it.setEnabled(true)
                assertFalse("back to the saved rule", it.uiState.value.hasUnsavedChanges)
                it.requestDiscard()
                assertTrue(it.askDiscard.value)
                it.keepEditing()
                assertFalse(it.askDiscard.value)
            }
        }

    @Test
    fun `a sound picked in the picker updates the draft`() =
        runTest {
            val viewModel = viewModel()
            viewModel.loaded {
                savedHandle[ReminderEditorViewModel.KEY_PICKED_SOUND] = AdhanSound.SOFT_CHIME.name
                assertEquals(
                    AdhanSound.SOFT_CHIME,
                    it.uiState.value.rule!!
                        .sound,
                )
            }
        }

    @Test
    fun `FR-ADH-06 onSoundPicked sets the draft sound and ignores unknown names`() =
        runTest {
            val viewModel = viewModel()
            viewModel.loaded {
                it.onSoundPicked(AdhanSound.SHORT_TAKBIR.name)
                assertEquals(
                    AdhanSound.SHORT_TAKBIR,
                    it.uiState.value.rule!!
                        .sound,
                )
                it.onSoundPicked("NOT_A_SOUND")
                assertEquals(
                    AdhanSound.SHORT_TAKBIR,
                    it.uiState.value.rule!!
                        .sound,
                )
            }
        }

    @Test
    fun `nothing is stored until save, then the rule is stored and savedEvents fires`() =
        runTest {
            val viewModel = viewModel()
            viewModel.loaded {
                it.setEnabled(false)
                it.setMode(TriggerMode.AFTER_START)
                assertEquals(DefaultReminderRules.all, rules.value)
                viewModel.savedEvents.test {
                    it.save()
                    awaitItem()
                    cancelAndIgnoreRemainingEvents()
                }
                val stored = rules.value.first { rule -> rule.prayer == prayer }
                assertFalse(stored.enabled)
                assertTrue(stored.trigger is ReminderTrigger.AfterStart)
            }
        }
}
