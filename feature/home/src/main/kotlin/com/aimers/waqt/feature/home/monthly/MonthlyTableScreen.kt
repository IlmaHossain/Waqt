// Monthly timetable layout (MonthlyTable.png, FR-HOME-06): one row per day, today filled,
// Fridays tinted. Scrolls sideways when large text no longer fits the six time columns.
// TODO(SRS-question): the design's share button is FR-HOME-07 (Could) and is not built.

package com.aimers.waqt.feature.home.monthly

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aimers.waqt.core.designsystem.component.WaqtTopBar
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.core.domain.model.DailyPrayerTimes
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.VirtueKind
import com.aimers.waqt.core.ui.ScholarReviewNote
import com.aimers.waqt.core.ui.WaqtFormatter
import com.aimers.waqt.core.ui.label
import com.aimers.waqt.core.ui.rememberWaqtFormatter
import com.aimers.waqt.core.ui.shortTitleRes
import com.aimers.waqt.core.ui.titleRes
import com.aimers.waqt.feature.home.R

@Composable
fun MonthlyTableRoute(
    onBack: () -> Unit,
    viewModel: MonthlyTableViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    MonthlyTableScreen(state, onBack)
}

@Composable
fun MonthlyTableScreen(
    state: MonthlyTableUiState?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val formatter = rememberWaqtFormatter()
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        WaqtTopBar(
            title = state?.let { formatter.monthYear(it.month) }.orEmpty(),
            onBack = onBack,
            backContentDescription = stringResource(R.string.home_back),
        )
        if (state == null) return@Column
        Column(Modifier.verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.navigationBars)) {
            val madhab = stringResource(state.settings.madhab.titleRes())
            val subtitle =
                listOfNotNull(
                    state.location.name?.forLanguage(formatter.language),
                    stringResource(R.string.home_method, stringResource(state.settings.method.shortTitleRes())),
                    madhab,
                ).joinToString(" · ")
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 68.dp, end = 20.dp),
            )
            var showMakruh by rememberSaveable { mutableStateOf(false) }
            if (state.asrDisliked.isNotEmpty()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .toggleable(value = showMakruh, role = Role.Switch, onValueChange = { showMakruh = it })
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(state.toggleLabel()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(checked = showMakruh, onCheckedChange = null)
                }
            }
            Table(state, formatter, showMakruh)
            if (showMakruh && state.asrDisliked.values.any { it.needsScholarReview }) {
                ScholarReviewNote(Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp))
            }
            Text(
                stringResource(R.string.home_table_footnote),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun Table(
    state: MonthlyTableUiState,
    formatter: WaqtFormatter,
    showMakruh: Boolean,
) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 12.dp)
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
            .padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 8.dp),
    ) {
        // With the makruh column on, Sunrise (not a prayer; Home still shows it) makes room for it.
        val width = maxOf(maxWidth, MIN_TABLE_WIDTH * fontScale)
        Column(Modifier.horizontalScroll(rememberScrollState()).width(width)) {
            val weekdays = stringArrayResource(R.array.home_weekdays_short)
            val names = columns(showMakruh).map { it.label() }
            TableRow(
                date = stringResource(R.string.home_table_date),
                day = "",
                times = names,
                bold = true,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.heightIn(min = 34.dp),
                // Asr stands out in the design: its time depends on the madhab.
                asrColor = WaqtTheme.colors.onAccentContainer,
                extra = if (showMakruh) stringResource(state.columnLabel()) else null,
            )
            state.days.forEach { day ->
                DayRow(day, state, formatter, weekdays[day.date.dayOfWeek.value - 1], names, showMakruh)
            }
        }
    }
}

@Composable
private fun DayRow(
    day: DailyPrayerTimes,
    state: MonthlyTableUiState,
    formatter: WaqtFormatter,
    weekday: String,
    names: List<String>,
    showMakruh: Boolean,
) {
    val today = day.date == state.today
    val makruh =
        state.asrDisliked[day.date]
            ?.takeIf { showMakruh }
            ?.let { formatter.timeShort(it.at, state.location.zoneId) }
    val shape = RoundedCornerShape(6.dp)
    val times = columns(showMakruh).map { formatter.timeShort(day[it].start, state.location.zoneId) }
    val makruhLabel = stringResource(state.columnLabel())
    val spoken =
        formatter.gregorianDate(
            day.date,
        ) + ", " + names.zip(times).joinToString(", ") { (name, time) -> "$name $time" } +
            (makruh?.let { ", $makruhLabel $it" } ?: "")
    TableRow(
        date = formatter.number(day.date.dayOfMonth),
        day = weekday,
        times = times,
        extra = makruh ?: if (showMakruh) "–" else null,
        bold = today,
        color = if (today) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        dayColor =
            when {
                today -> WaqtTheme.colors.accentPaleText
                day.isFriday -> WaqtTheme.colors.primaryText
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
        modifier =
            Modifier
                .heightIn(min = 22.dp)
                .background(
                    when {
                        today -> MaterialTheme.colorScheme.primary
                        day.isFriday -> WaqtTheme.colors.primaryContainer.copy(alpha = 0.4f)
                        else -> Color.Transparent
                    },
                    shape,
                ).then(
                    if (day.date ==
                        state.focused
                    ) {
                        Modifier.border(1.dp, MaterialTheme.colorScheme.primary, shape)
                    } else {
                        Modifier
                    },
                ).semantics(mergeDescendants = true) { contentDescription = spoken },
    )
}

@Composable
private fun TableRow(
    date: String,
    day: String,
    times: List<String>,
    bold: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    dayColor: Color = color,
    asrColor: Color = color,
    extra: String? = null,
) {
    val asrIndex = if (extra != null) Prayer.ASR.ordinal - 1 else Prayer.ASR.ordinal
    val style =
        MaterialTheme.typography.bodySmall.copy(
            fontSize = if (day.isEmpty()) 11.sp else 12.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            fontFeatureSettings = "tnum",
        )
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(DATE_WEIGHT).padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(date, style = style, color = color, maxLines = 1)
            if (day.isNotEmpty()) Text(" $day", style = style.copy(fontSize = 10.sp), color = dayColor, maxLines = 1)
        }
        times.forEachIndexed { i, time ->
            Text(
                time,
                style = style,
                color =
                    if (i == asrIndex) {
                        asrColor
                    } else {
                        color
                    },
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.weight(1f),
            )
        }
        if (extra != null) {
            Text(
                extra,
                style = style,
                color = asrColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.weight(MAKRUH_WEIGHT),
            )
        }
    }
}

private val MIN_TABLE_WIDTH = 354.dp

/** The time columns: every time, or without Sunrise when the makruh column is shown. */
private fun columns(showMakruh: Boolean): List<Prayer> =
    if (showMakruh) Prayer.entries - Prayer.SUNRISE else Prayer.entries

private const val MAKRUH_WEIGHT = 1.2f
private const val DATE_WEIGHT = 1.2f

/** Maliki and Hanbali call this part excuse-only, not makruh; the labels say which (FR-PT-09). */
private fun MonthlyTableUiState.excuseOnly(): Boolean =
    asrDisliked.values.firstOrNull()?.kind == VirtueKind.EXCUSE_ONLY_FROM

private fun MonthlyTableUiState.columnLabel(): Int =
    if (excuseOnly()) R.string.home_table_asr_excuse else R.string.home_table_asr_makruh

private fun MonthlyTableUiState.toggleLabel(): Int =
    if (excuseOnly()) R.string.home_table_show_excuse else R.string.home_table_show_makruh
