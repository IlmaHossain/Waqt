// Calendar tab layout (Calendar.png): month header, grid with Gregorian and Hijri dates, the
// selected-day strip with a link to its prayer times, and upcoming events (FR-CAL-01…06).

package com.aimers.waqt.feature.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aimers.waqt.core.designsystem.icon.WaqtIcons
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.core.domain.model.CalendarDay
import com.aimers.waqt.core.domain.model.IslamicEvent
import com.aimers.waqt.core.domain.model.MonthCalendar
import com.aimers.waqt.core.domain.model.UpcomingEvent
import com.aimers.waqt.core.ui.WaqtFormatter
import com.aimers.waqt.core.ui.rememberWaqtFormatter
import java.time.DayOfWeek
import java.time.LocalDate

@Composable
fun CalendarRoute(
    onOpenPrayerTimes: (LocalDate) -> Unit,
    viewModel: CalendarViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CalendarScreen(
        state = state,
        onPreviousMonth = viewModel::onPreviousMonth,
        onNextMonth = viewModel::onNextMonth,
        onSelect = viewModel::onSelect,
        onToggleHijriFirst = viewModel::onToggleHijriFirst,
        onOpenPrayerTimes = onOpenPrayerTimes,
    )
}

@Composable
fun CalendarScreen(
    state: CalendarUiState?,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelect: (LocalDate) -> Unit,
    onToggleHijriFirst: () -> Unit,
    onOpenPrayerTimes: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val formatter = rememberWaqtFormatter()
    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .verticalScroll(rememberScrollState()),
    ) {
        Header(state, formatter, onToggleHijriFirst)
        if (state == null) return@Column
        Row(
            Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onPreviousMonth, modifier = Modifier.size(48.dp)) {
                Icon(
                    WaqtIcons.Back,
                    stringResource(R.string.calendar_previous_month),
                    Modifier.size(20.dp),
                    MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                formatter.monthYear(state.calendar.month),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onNextMonth, modifier = Modifier.size(48.dp)) {
                Icon(
                    WaqtIcons.Chevron,
                    stringResource(R.string.calendar_next_month),
                    Modifier.size(20.dp),
                    MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        MonthGrid(state, formatter, onSelect)
        SelectedDay(state, formatter, onOpenPrayerTimes)
        Upcoming(state.upcoming, formatter)
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun Header(
    state: CalendarUiState?,
    formatter: WaqtFormatter,
    onToggleHijriFirst: () -> Unit,
) {
    FlowRow(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 24.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column {
            Text(
                stringResource(R.string.calendar_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            state?.calendar?.let { calendar ->
                Text(
                    hijriRange(calendar, formatter),
                    style = MaterialTheme.typography.bodyMedium,
                    color = WaqtTheme.colors.onAccentContainer,
                )
            }
        }
        if (state != null) {
            Box(
                Modifier
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onToggleHijriFirst),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(
                        if (state.hijriFirst) R.string.calendar_gregorian_first else R.string.calendar_hijri_first,
                    ),
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                    color = WaqtTheme.colors.primaryText,
                    modifier =
                        Modifier
                            .background(MaterialTheme.colorScheme.surface, CircleShape)
                            .border(BorderStroke(1.dp, WaqtTheme.colors.outline), CircleShape)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }
}

/** "Jumada al-Akhirah – Rajab 1448 AH", with both years when the month spans a new year. */
private fun hijriRange(
    calendar: MonthCalendar,
    formatter: WaqtFormatter,
): String {
    val first = calendar.firstHijri ?: return ""
    val last = calendar.lastHijri ?: return ""
    val firstYear = if (first.year == last.year) "" else " ${first.year}"
    val start = if (first.month == last.month) "" else "${formatter.hijriMonthName(first.month)}$firstYear – "
    return formatter.digits("$start${formatter.hijriMonthName(last.month)} ${last.year} ${formatter.hijriEra}")
}

@Composable
private fun MonthGrid(
    state: CalendarUiState,
    formatter: WaqtFormatter,
    onSelect: (LocalDate) -> Unit,
) {
    val calendar = state.calendar
    val weekdays = stringArrayResource(R.array.calendar_weekdays_short)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 4.dp)
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(24.dp))
            .padding(horizontal = 8.dp, vertical = 12.dp),
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = 28.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(DAYS_PER_WEEK) { column ->
                val day = calendar.weekStart.plus(column.toLong())
                val color =
                    if (day ==
                        DayOfWeek.FRIDAY
                    ) {
                        WaqtTheme.colors.primaryText
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                BasicText(
                    weekdays[day.value - 1],
                    style =
                        MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = color,
                            textAlign = TextAlign.Center,
                        ),
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 12.sp),
                    modifier = Modifier.weight(1f),
                )
            }
        }
        val cells: List<CalendarDay?> = List(calendar.leadingBlanks) { null } + calendar.days
        cells.chunked(DAYS_PER_WEEK).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { day ->
                    if (day ==
                        null
                    ) {
                        Spacer(Modifier.weight(1f))
                    } else {
                        DayCell(day, state, formatter, onSelect, Modifier.weight(1f))
                    }
                }
                repeat(DAYS_PER_WEEK - week.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun DayCell(
    day: CalendarDay,
    state: CalendarUiState,
    formatter: WaqtFormatter,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = WaqtTheme.colors
    val selected = day.date == state.selected
    val gregorian = formatter.number(day.date.dayOfMonth)
    val hijri = day.hijri?.let { formatter.number(it.day) }.orEmpty()
    val events =
        day.events.map { stringResource(it.nameRes()) } +
            day.tonight.map { stringResource(R.string.calendar_tonight, stringResource(it.nameRes())) }
    val description =
        (
            listOf(formatter.gregorianDate(day.date)) + listOfNotNull(day.hijri?.let(formatter::hijriDate)) +
                events
        ).joinToString(", ")
    Box(
        modifier
            .heightIn(min = 48.dp)
            .selectable(selected = selected, role = Role.Button) { onSelect(day.date) }
            .padding(2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .widthIn(min = 42.dp)
                .background(
                    if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    RoundedCornerShape(14.dp),
                ).then(
                    if (!selected && day.date == state.today) {
                        Modifier.border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
                    } else {
                        Modifier
                    },
                ).padding(vertical = 4.dp)
                .semantics(mergeDescendants = true) { contentDescription = description },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                if (state.hijriFirst) hijri else gregorian,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                color =
                    when {
                        selected -> MaterialTheme.colorScheme.onPrimary
                        day.isFriday -> colors.primaryText
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                maxLines = 1,
            )
            Text(
                if (state.hijriFirst) gregorian else hijri,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, letterSpacing = 0.sp),
                color = if (selected) colors.accentPaleText else colors.onAccentContainer,
                maxLines = 1,
            )
            Box(
                Modifier
                    .size(4.dp)
                    .graphicsLayer { alpha = if (day.events.isEmpty() && day.tonight.isEmpty()) 0f else 1f }
                    .background(colors.accent, CircleShape),
            )
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun SelectedDay(
    state: CalendarUiState,
    formatter: WaqtFormatter,
    onOpenPrayerTimes: (LocalDate) -> Unit,
) {
    val colors = WaqtTheme.colors
    FlowRow(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp)
            .background(colors.hero, RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(
                formatter.gregorianDate(state.selected),
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                color = Color.White,
            )
            state.selectedHijri?.let {
                Text(formatter.hijriDate(it), style = MaterialTheme.typography.bodyMedium, color = colors.accentOnDark)
            }
            // The day's events, and a night event that begins this evening (FR-CAL-05).
            state.selectedDay?.let { day ->
                (
                    day.events.map { stringResource(it.nameRes()) } +
                        day.tonight.map { stringResource(R.string.calendar_tonight, stringResource(it.nameRes())) }
                ).forEach { line ->
                    Text(line, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                }
            }
        }
        Box(
            Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Button) { onOpenPrayerTimes(state.selected) },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                stringResource(R.string.calendar_prayer_times),
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                color = Color.White,
                modifier =
                    Modifier
                        .background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun Upcoming(
    events: List<UpcomingEvent>,
    formatter: WaqtFormatter,
) {
    val months = stringArrayResource(R.array.calendar_months_short)
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 16.dp)) {
        Text(
            stringResource(R.string.calendar_upcoming),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        events.forEachIndexed { index, upcoming ->
            if (index > 0) Box(Modifier.fillMaxWidth().heightIn(min = 1.dp).background(WaqtTheme.colors.outlineVariant))
            Row(
                Modifier.fillMaxWidth().padding(vertical = 10.dp).semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.widthIn(min = 44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        formatter.number(upcoming.date.dayOfMonth),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        months[upcoming.date.monthValue - 1],
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val hijri = upcoming.hijri
                val hijriDay = formatter.digits("${hijri.day} ${formatter.hijriMonthName(hijri.month)} ${hijri.year}")
                val sacred = upcoming.event == IslamicEvent.SACRED_MONTH_RAJAB
                Column {
                    Text(
                        if (sacred) hijriDay else stringResource(upcoming.event.nameRes()),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        stringResource(
                            R.string.calendar_moon_sighting,
                            if (sacred) stringResource(upcoming.event.nameRes()) else hijriDay,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    upcoming.nightBegins?.let { evening ->
                        Text(
                            stringResource(R.string.calendar_night_begins, formatter.gregorianDate(evening)),
                            style = MaterialTheme.typography.bodySmall,
                            color = WaqtTheme.colors.onAccentContainer,
                        )
                    }
                }
            }
        }
    }
}

private fun IslamicEvent.nameRes(): Int =
    when (this) {
        IslamicEvent.ISLAMIC_NEW_YEAR -> R.string.event_new_year
        IslamicEvent.ASHURA -> R.string.event_ashura
        IslamicEvent.MAWLID -> R.string.event_mawlid
        IslamicEvent.SACRED_MONTH_RAJAB -> R.string.event_rajab
        IslamicEvent.SHAB_E_MIRAJ -> R.string.event_miraj
        IslamicEvent.SHAB_E_BARAT -> R.string.event_barat
        IslamicEvent.RAMADAN_BEGINS -> R.string.event_ramadan
        IslamicEvent.SHAB_E_QADR -> R.string.event_qadr
        IslamicEvent.EID_UL_FITR -> R.string.event_eid_fitr
        IslamicEvent.DAY_OF_ARAFAH -> R.string.event_arafah
        IslamicEvent.EID_UL_ADHA -> R.string.event_eid_adha
    }

private const val DAYS_PER_WEEK = 7
