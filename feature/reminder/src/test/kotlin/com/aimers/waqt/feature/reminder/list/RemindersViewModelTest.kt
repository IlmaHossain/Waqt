// RemindersViewModel (the "Adhan & reminders" list) with in-memory ports: the five rules and
// the global switches, with silent ON and Do Not Disturb OFF by default (FR-ADH-11, FR-ADH-17).

package com.aimers.waqt.feature.reminder.list

import app.cash.turbine.test
import com.aimers.waqt.core.domain.model.AppPreferences
import com.aimers.waqt.core.domain.model.DefaultReminderRules
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.ReminderRule
import com.aimers.waqt.core.domain.model.ReminderTrigger
import com.aimers.waqt.core.domain.repository.AppPreferencesRepository
import com.aimers.waqt.core.domain.repository.ReminderRuleRepository
import com.aimers.waqt.core.domain.usecase.ObserveAppPreferencesUseCase
import com.aimers.waqt.core.domain.usecase.ObserveReminderRulesUseCase
import com.aimers.waqt.core.domain.usecase.UpdateAppPreferencesUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RemindersViewModelTest {
    private val rules = MutableStateFlow(DefaultReminderRules.all)
    private val preferences = MutableStateFlow(AppPreferences())

    @BeforeEach fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(): RemindersViewModel {
        val preferencesRepository =
            object : AppPreferencesRepository {
                override val preferences = this@RemindersViewModelTest.preferences

                override suspend fun update(transform: (AppPreferences) -> AppPreferences) {
                    preferences.value = transform(preferences.value)
                }
            }
        return RemindersViewModel(
            ObserveReminderRulesUseCase(
                object : ReminderRuleRepository {
                    override val rules = this@RemindersViewModelTest.rules

                    override suspend fun save(rule: ReminderRule) = Unit

                    override suspend fun setEnabled(
                        prayer: Prayer,
                        enabled: Boolean,
                    ) = Unit
                },
            ),
            ObserveAppPreferencesUseCase(preferencesRepository),
            UpdateAppPreferencesUseCase(preferencesRepository),
        )
    }

    @Test
    fun `the list shows every prayer's rule in order`() =
        runTest {
            viewModel().uiState.test {
                assertEquals(Prayer.entries, expectMostRecentItem().rules.map { it.prayer })
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-ADH-17 and FR-ADH-11 defaults are silent ON and Do Not Disturb OFF`() =
        runTest {
            viewModel().uiState.test {
                val prefs = expectMostRecentItem().preferences
                assertTrue(prefs.playOnSilent)
                assertFalse(prefs.playDuringDnd)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `an edited rule shows up in the list`() =
        runTest {
            viewModel().uiState.test {
                expectMostRecentItem()
                val edited = DefaultReminderRules.forPrayer(Prayer.ASR).copy(trigger = ReminderTrigger.AfterStart(10))
                rules.value = rules.value.map { if (it.prayer == Prayer.ASR) edited else it }
                assertEquals(edited, expectMostRecentItem().rules.first { it.prayer == Prayer.ASR })
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-ADH-17 the silent switch is stored and leaves the other switch alone`() =
        runTest {
            val viewModel = viewModel()
            viewModel.uiState.test {
                expectMostRecentItem()
                viewModel.setPlayOnSilent(false)
                val prefs = expectMostRecentItem().preferences
                assertFalse(prefs.playOnSilent)
                assertFalse(prefs.playDuringDnd)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-ADH-11 the Do Not Disturb switch is stored and leaves the other switch alone`() =
        runTest {
            val viewModel = viewModel()
            viewModel.uiState.test {
                expectMostRecentItem()
                viewModel.setPlayDuringDnd(true)
                val prefs = expectMostRecentItem().preferences
                assertTrue(prefs.playDuringDnd)
                assertTrue(prefs.playOnSilent)

                viewModel.setPlayDuringDnd(false)
                assertFalse(expectMostRecentItem().preferences.playDuringDnd)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
