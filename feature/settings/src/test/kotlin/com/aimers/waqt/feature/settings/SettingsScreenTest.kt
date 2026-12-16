// Compose UI tests for the stateless Settings screen (Robolectric, JVM): the four sections and
// their navigation rows, madhab with the Asr time (FR-SET-01), the Hijri offset stepper with its
// ±2 limits (FR-CAL-03), language, theme and dynamic colour (FR-SET-02, FR-SET-03), and the
// reminders and reliability summaries (FR-REL-03).

package com.aimers.waqt.feature.settings

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.core.domain.calculation.AdhanPrayerTimeCalculator
import com.aimers.waqt.core.domain.model.AppLanguage
import com.aimers.waqt.core.domain.model.AppPreferences
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.DefaultReminderRules
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.LocalizedName
import com.aimers.waqt.core.domain.model.LocationMode
import com.aimers.waqt.core.domain.model.Madhab
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.ReliabilityCheck
import com.aimers.waqt.core.domain.model.ReminderTrigger
import com.aimers.waqt.core.domain.model.ThemeMode
import com.aimers.waqt.core.domain.usecase.GetPrayerTimesForDateUseCase
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

// Espresso (used by Compose test sync) still calls InputManager.getInstance(), gone on newer SDKs.
@Config(sdk = [33])
@RunWith(RobolectricTestRunner::class)
class SettingsScreenTest {
    @get:Rule val compose = createComposeRule()

    private val dhaka =
        GeoLocation(
            23.8103,
            90.4125,
            ZoneId.of("Asia/Dhaka"),
            name = LocalizedName("Dhaka", "ঢাকা"),
            countryCode = "BD",
        )

    private val navigated = mutableListOf<String>()
    private val madhabs = mutableListOf<Madhab>()
    private val languages = mutableListOf<AppLanguage>()
    private var resets = 0
    private val offsets = mutableListOf<Int>()
    private val themes = mutableListOf<ThemeMode>()
    private val dynamic = mutableListOf<Boolean>()

    private fun state(
        location: GeoLocation? = dhaka,
        mode: LocationMode = LocationMode.GPS,
        settings: CalculationSettings = CalculationSettings(),
        preferences: AppPreferences = AppPreferences(),
        rules: List<com.aimers.waqt.core.domain.model.ReminderRule> = DefaultReminderRules.all,
        failing: List<ReliabilityCheck> = emptyList(),
    ) = SettingsUiState(
        location = location,
        locationMode = mode,
        settings = settings,
        preferences = preferences,
        today =
            location?.let {
                GetPrayerTimesForDateUseCase(AdhanPrayerTimeCalculator())(LocalDate.of(2026, 12, 3), it, settings)
            },
        rules = rules,
        failingChecks = failing,
    )

    private fun show(state: SettingsUiState) {
        compose.setContent {
            WaqtTheme(darkTheme = false) {
                SettingsScreen(
                    state = state,
                    onOpenCitySearch = { navigated += "location" },
                    onOpenMethodPicker = { navigated += "method" },
                    onOpenAdjustments = { navigated += "adjustments" },
                    onOpenReminders = { navigated += "reminders" },
                    onOpenReliability = { navigated += "reliability" },
                    onMadhab = { madhabs += it },
                    onLanguage = { languages += it },
                    onHijriOffset = { offsets += it },
                    onResetHijriOffset = { resets++ },
                    onThemeMode = { themes += it },
                    onDynamicColor = { dynamic += it },
                )
            }
        }
    }

    private fun click(text: String) {
        compose.onNodeWithText(text).performScrollTo().performClick()
    }

    private fun expectText(
        text: String,
        substring: Boolean = false,
    ) {
        compose.onNode(hasText(text, substring = substring)).performScrollTo().assertExists()
    }

    @Test
    fun showsTheFourSections() {
        show(state())
        // Section labels are drawn in capitals, so match them ignoring case.
        listOf("Prayer calculation", "Language & calendar", "Appearance", "Notifications").forEach {
            compose.onNode(hasText(it, ignoreCase = true)).performScrollTo().assertExists()
        }
    }

    @Test
    fun locationRow_saysWhereAndHow() {
        show(state(mode = LocationMode.GPS))
        expectText("Dhaka · auto (GPS)")
    }

    @Test
    fun locationRow_manual() {
        show(state(mode = LocationMode.MANUAL))
        expectText("Dhaka · chosen manually")
    }

    @Test
    fun locationRow_notSet() {
        show(state(location = null))
        expectText("Not set", substring = true)
    }

    @Test
    fun theNavigationRowsOpenTheirScreens() {
        show(state())
        click("Location")
        click("Calculation method")
        click("Manual adjustments")
        click("Adhan & reminders")
        click("Make adhan reliable")
        assertEquals(listOf("location", "method", "adjustments", "reminders", "reliability"), navigated)
    }

    @Test
    fun FR_SET_01_madhab_showsTheSelectionAndTheAsrTime() {
        show(state(settings = CalculationSettings(madhab = Madhab.HANAFI)))
        compose.onNodeWithText("Hanafi").performScrollTo().assertIsSelected()
        expectText("Asr at 2× shadow", substring = true)
    }

    @Test
    fun FR_SET_01_madhab_shafiShowsOneTimesShadow() {
        show(state(settings = CalculationSettings(madhab = Madhab.SHAFI)))
        compose.onNodeWithText("Shafi'i").performScrollTo().assertIsSelected()
        expectText("Asr at 1× shadow", substring = true)
    }

    @Test
    fun FR_SET_01_madhab_choosingReportsIt() {
        show(state())
        click("Shafi'i")
        click("Maliki")
        click("Hanbali")
        assertEquals(listOf(Madhab.SHAFI, Madhab.MALIKI, Madhab.HANBALI), madhabs)
    }

    @Test
    fun FR_PT_03_madhab_offersAllFourSchools() {
        show(state(settings = CalculationSettings(madhab = Madhab.HANBALI)))
        listOf(
            "Hanafi",
            "Shafi'i",
            "Maliki",
        ).forEach { compose.onNodeWithText(it).performScrollTo().assertIsNotSelected() }
        compose.onNodeWithText("Hanbali").performScrollTo().assertIsSelected()
        expectText("Asr at 1× shadow", substring = true)
    }

    @Test
    fun adjustmentsRow_countsAdjustedTimes() {
        show(state(settings = CalculationSettings()))
        expectText("None · times as calculated")
    }

    @Test
    fun adjustmentsRow_withTwoAdjusted() {
        show(state(settings = CalculationSettings(adjustmentsMinutes = mapOf(Prayer.FAJR to 2, Prayer.ISHA to -1))))
        expectText("2 times adjusted")
    }

    @Test
    fun FR_CAL_03_hijriStepper_showsTheOffsetAndReportsSteps() {
        show(state(preferences = AppPreferences(hijriOffsetDays = 0, hijriOffsetUserSet = true)))
        expectText("0 days")
        compose.onNodeWithContentDescription("Increase Hijri adjustment").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Decrease Hijri adjustment").performScrollTo().performClick()
        assertEquals(listOf(1, -1), offsets)
    }

    @Test
    fun FR_CAL_03_hijriStepper_stopsAtMinusTwo() {
        show(state(preferences = AppPreferences(hijriOffsetDays = -2, hijriOffsetUserSet = true)))
        compose.onNodeWithContentDescription("Decrease Hijri adjustment").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithContentDescription("Increase Hijri adjustment").performScrollTo().assertIsEnabled()
    }

    @Test
    fun FR_CAL_03_hijriStepper_stopsAtPlusTwo() {
        show(state(preferences = AppPreferences(hijriOffsetDays = 2, hijriOffsetUserSet = true)))
        compose.onNodeWithContentDescription("Increase Hijri adjustment").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithContentDescription("Decrease Hijri adjustment").performScrollTo().assertIsEnabled()
    }

    @Test
    fun language_marksEnglishAndReportsBangla() {
        show(state())
        compose.onNodeWithText("English").performScrollTo().assertIsSelected()
        click("বাংলা")
        assertEquals(listOf(AppLanguage.BANGLA), languages)
    }

    @Test
    fun FR_SET_02_theme_marksTheChoiceAndReportsAnother() {
        show(state(preferences = AppPreferences(themeMode = ThemeMode.LIGHT)))
        compose.onNodeWithText("Light").performScrollTo().assertIsSelected()
        click("Dark")
        click("System")
        assertEquals(listOf(ThemeMode.DARK, ThemeMode.SYSTEM), themes)
    }

    @Test
    fun FR_SET_03_dynamicColour_isOffByDefault_andTurnsOn() {
        show(state())
        click("Dynamic colour")
        assertEquals(listOf(true), dynamic)
    }

    @Test
    fun FR_SET_03_dynamicColour_turnsOffWhenOn() {
        show(state(preferences = AppPreferences(useDynamicColor = true)))
        click("Dynamic colour")
        assertEquals(listOf(false), dynamic)
    }

    @Test
    fun remindersRow_countsTheFiveObligatoryPrayers() {
        show(state())
        expectText("5 prayers on", substring = true)
    }

    @Test
    fun remindersRow_mentionsAnExactTimeReminder() {
        val rules =
            DefaultReminderRules.all.map {
                if (it.prayer == Prayer.ASR) it.copy(trigger = ReminderTrigger.ExactTime(LocalTime.of(16, 15))) else it
            }
        show(state(rules = rules))
        expectText("Asr at 4:15", substring = true)
    }

    @Test
    fun FR_REL_03_reliabilityRow_saysAllClear() {
        show(state(failing = emptyList()))
        expectText("All checks passed")
    }

    @Test
    fun FR_REL_03_reliabilityRow_namesTheFirstProblemAndHowManyAreLeft() {
        show(state(failing = listOf(ReliabilityCheck.NOTIFICATIONS, ReliabilityCheck.BATTERY)))
        expectText("Notifications are off · 2 left to fix")
        compose.onNodeWithText("All checks passed").assertDoesNotExist()
    }

    @Test
    fun FR_CAL_03_hijri_showsTheBangladeshDefault_andResetWhenUserSet() {
        show(state(preferences = AppPreferences()))
        expectText("Bangladesh default", substring = true)
        compose.onNodeWithText("Reset to default").assertDoesNotExist()
    }

    @Test
    fun FR_CAL_03_hijri_resetIsOfferedOnceTheUserChoseAnOffset() {
        show(state(preferences = AppPreferences(hijriOffsetDays = 1, hijriOffsetUserSet = true)))
        click("Reset to default")
        assertEquals(1, resets)
    }
}
