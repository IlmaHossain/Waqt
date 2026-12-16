// Compose UI tests for the stateless Calendar screen (Robolectric, JVM): the month grid with
// Gregorian and Hijri days (FR-CAL-01), day selection, month paging, Hijri-first toggle, the
// selected day's banner with its prayer-times link (FR-CAL-02), event markers and the upcoming
// list (FR-CAL-05).

package com.aimers.waqt.feature.calendar

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onParent
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.core.domain.usecase.GetMonthCalendarUseCase
import com.aimers.waqt.core.domain.usecase.GetUpcomingEventsUseCase
import com.aimers.waqt.core.domain.usecase.hijriFor
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.YearMonth

// Espresso (used by Compose test sync) still calls InputManager.getInstance(), gone on newer SDKs.
@Config(sdk = [33])
@RunWith(RobolectricTestRunner::class)
class CalendarScreenTest {
    @get:Rule val compose = createComposeRule()

    private val today = LocalDate.of(2026, 12, 3)

    private val selected = mutableListOf<LocalDate>()
    private val prayerTimes = mutableListOf<LocalDate>()
    private var previous = 0
    private var next = 0
    private var toggles = 0

    private fun state(
        selected: LocalDate = today,
        hijriFirst: Boolean = false,
    ) = CalendarUiState(
        calendar = GetMonthCalendarUseCase()(YearMonth.of(2026, 12), 0),
        today = today,
        selected = selected,
        selectedHijri = hijriFor(selected, 0),
        hijriFirst = hijriFirst,
        upcoming = GetUpcomingEventsUseCase()(today, 0),
    )

    private fun show(state: CalendarUiState?) {
        compose.setContent {
            WaqtTheme(darkTheme = false) {
                CalendarScreen(
                    state = state,
                    onPreviousMonth = { previous++ },
                    onNextMonth = { next++ },
                    onSelect = { selected += it },
                    onToggleHijriFirst = { toggles++ },
                    onOpenPrayerTimes = { prayerTimes += it },
                )
            }
        }
    }

    /** A day cell is described as "Thursday, 3 December 2026, 23 Jumada al-Akhirah 1448 AH". */
    private fun dayCell(text: String) = compose.onNode(hasContentDescription(text, substring = true))

    /** The date as it follows the weekday, so "1 December" never also matches the 11th, 21st or 31st. */
    private fun dayCell(day: Int) = dayCell(", $day December 2026")

    /** The two numbers drawn in a cell, big one first. */
    private fun cellNumbers(day: Int): List<String> =
        dayCell(day).fetchSemanticsNode().config[SemanticsProperties.Text].map { it.text }

    @Test
    fun showsTheTitleMonthAndHijriRange() {
        show(state())
        compose.onNodeWithText("Calendar").assertExists()
        compose.onNodeWithText("December 2026").assertExists()
        compose.onNodeWithText("Jumada al-Akhirah – Rajab 1448 AH").assertExists()
    }

    @Test
    fun withoutALocation_showsOnlyTheTitle() {
        show(null)
        compose.onNodeWithText("Calendar").assertExists()
        compose.onNodeWithText("Hijri first").assertDoesNotExist()
        compose.onNodeWithText("Upcoming").assertDoesNotExist()
    }

    @Test
    fun FR_CAL_01_gridHasAllSevenWeekdays_andEveryDayOfTheMonth() {
        show(state())
        listOf("Sat", "Sun", "Mon", "Tue", "Wed", "Thu", "Fri").forEach {
            compose.onNodeWithText(it).assertExists()
        }
        (1..31).forEach { day -> dayCell(day).assertExists() }
        dayCell(32).assertDoesNotExist()
    }

    @Test
    fun FR_CAL_01_eachDayCarriesItsHijriDate() {
        show(state())
        dayCell("Thursday, 3 December 2026, 23 Jumada al-Akhirah 1448 AH").assertExists()
    }

    @Test
    fun FR_CAL_01_theSelectedDayIsMarked() {
        show(state(selected = today))
        // The selectable button wraps the cell that carries the description.
        dayCell(3).performScrollTo().onParent().assertIsSelected()
        dayCell(4).performScrollTo().onParent().assertIsNotSelected()
    }

    @Test
    fun FR_CAL_01_tappingADayReportsIt() {
        show(state())
        dayCell(10).performScrollTo().performClick()
        assertEquals(listOf(LocalDate.of(2026, 12, 10)), selected)
    }

    @Test
    fun FR_CAL_01_monthPagingButtonsReportTaps() {
        show(state())
        compose.onNodeWithContentDescription("Previous month").performClick()
        compose.onNodeWithContentDescription("Next month").performClick()
        compose.onNodeWithContentDescription("Next month").performClick()
        assertEquals(1, previous)
        assertEquals(2, next)
    }

    @Test
    fun hijriFirstToggle_reportsAndRelabels() {
        show(state(hijriFirst = false))
        compose.onNodeWithText("Hijri first").performClick()
        assertEquals(1, toggles)
        compose.onNodeWithText("Gregorian first").assertDoesNotExist()
    }

    @Test
    fun hijriFirst_putsTheHijriNumberFirstInEachCell() {
        show(state(hijriFirst = true))
        compose.onNodeWithText("Gregorian first").assertExists()
        assertEquals(listOf("23", "3"), cellNumbers(3))
    }

    @Test
    fun gregorianFirst_putsTheGregorianNumberFirstInEachCell() {
        show(state(hijriFirst = false))
        assertEquals(listOf("3", "23"), cellNumbers(3))
    }

    @Test
    fun FR_CAL_02_selectedDayBannerShowsBothDates() {
        show(state(selected = today))
        compose.onNodeWithText("Thursday, 3 December 2026").performScrollTo().assertExists()
        compose.onNodeWithText("23 Jumada al-Akhirah 1448 AH").performScrollTo().assertExists()
    }

    @Test
    fun FR_CAL_02_prayerTimesLinkOpensTheSelectedDay() {
        show(state(selected = LocalDate.of(2026, 12, 10)))
        compose.onNodeWithText("Prayer times").performScrollTo().performClick()
        assertEquals(listOf(LocalDate.of(2026, 12, 10)), prayerTimes)
    }

    @Test
    fun FR_CAL_05_eventDaysAreDescribedByTheirEvent() {
        show(state())
        compose.onNode(hasContentDescription("Start of the sacred month", substring = true)).assertExists()
    }

    @Test
    fun FR_CAL_05_upcomingListsThreeEventsEachSubjectToMoonSighting() {
        show(state())
        compose.onNodeWithText("Upcoming").performScrollTo().assertExists()
        compose.onAllNodesWithText("subject to moon sighting", substring = true).assertCountEquals(3)
    }

    @Test
    fun FR_CAL_05_theEveningBeforeShabEBarat_saysItBeginsTonight() {
        // IFB lists Shab-e-Barat 1448 on 24 Jan 2027; with the Bangladesh offset its night starts on the 23rd.
        val eve = LocalDate.of(2027, 1, 23)
        show(
            CalendarUiState(
                calendar = GetMonthCalendarUseCase()(YearMonth.of(2027, 1), -1),
                today = today,
                selected = eve,
                selectedHijri = hijriFor(eve, -1),
                hijriFirst = false,
                upcoming = GetUpcomingEventsUseCase()(LocalDate.of(2027, 1, 1), -1),
            ),
        )
        compose.onNodeWithText("Shab-e-Barat begins tonight after Maghrib").assertExists()
        val evening = "The night begins on the evening of Saturday, 23 January 2027"
        compose.onNode(hasText(evening, substring = true)).assertExists()
    }
}
