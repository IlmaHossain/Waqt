// "Today's prayers" card: one row per time with start, end or status line, and an adhan
// bell toggle (FR-HOME-03). The current prayer gets a tinted pill and the next prayer a gold
// tile (FR-HOME-04). Dhuhr reads "Jumu'ah" on Fridays (FR-HOME-05). Each prayer also shows
// its school's preferred / makruh / excuse-only times, with an info sheet (FR-PT-09).

package com.aimers.waqt.feature.home.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aimers.waqt.core.designsystem.icon.WaqtIcons
import com.aimers.waqt.core.designsystem.theme.WaqtExtraShapes
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.TodayState
import com.aimers.waqt.core.domain.model.VirtueKind
import com.aimers.waqt.core.ui.PrayerVirtueSheet
import com.aimers.waqt.core.ui.WaqtFormatter
import com.aimers.waqt.core.ui.initialRes
import com.aimers.waqt.core.ui.label
import com.aimers.waqt.core.ui.rememberWaqtFormatter
import com.aimers.waqt.core.ui.summary
import com.aimers.waqt.feature.home.R

@Composable
fun TodayPrayersCard(
    today: TodayState,
    onBellToggle: (Prayer, Boolean) -> Unit,
    onEditReminder: (Prayer) -> Unit,
    onOpenMonthlyTable: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val formatter = rememberWaqtFormatter()
    var explained by rememberSaveable { mutableStateOf<Prayer?>(null) }
    explained?.let { prayer ->
        today.virtues[prayer]?.let { virtue ->
            PrayerVirtueSheet(
                title = stringResource(R.string.home_virtue_sheet_title, prayer.label()),
                virtue = virtue,
                zone = today.location.zoneId,
                onDismiss = { explained = null },
            )
        }
    }
    Column(
        modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(24.dp))
            .padding(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.home_todays_prayers),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier =
                    Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                        .semantics { heading() },
            )
            Box(
                Modifier
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClick = onOpenMonthlyTable)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(R.string.home_monthly_table),
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                    color = WaqtTheme.colors.primaryText,
                )
            }
        }
        Prayer.entries.forEach { prayer ->
            PrayerRow(prayer, today, formatter, onBellToggle, onEditReminder, onExplain = { explained = it })
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PrayerRow(
    prayer: Prayer,
    today: TodayState,
    formatter: WaqtFormatter,
    onBellToggle: (Prayer, Boolean) -> Unit,
    onEditReminder: (Prayer) -> Unit,
    onExplain: (Prayer) -> Unit,
) {
    val colors = WaqtTheme.colors
    val zone = today.location.zoneId
    val virtue = today.virtues[prayer]?.takeIf { it.markers.isNotEmpty() }
    val window = today.times[prayer]
    val isCurrent = today.moment.current?.prayer == prayer
    val isNext = today.moment.next.prayer == prayer && today.moment.next.start == window.start
    val reminder = today.reminders.getValue(prayer)
    val name = prayer.label(isJumuah = prayer == Prayer.DHUHR && today.isJumuah)
    val editLabel = stringResource(R.string.home_edit_reminder, name)

    val customTime = reminder.resolved?.takeIf { reminder.isCustom }?.let { formatter.time(it.triggerAt, zone) }
    val ends = formatter.time(window.end, zone)
    val subtitle =
        when {
            prayer == Prayer.SUNRISE -> stringResource(R.string.home_sunrise_note)
            isCurrent && virtue?.isDislikedAt(today.now, window.end) == true ->
                stringResource(
                    if (virtue.dislikedFrom?.kind == VirtueKind.EXCUSE_ONLY_FROM) {
                        R.string.home_row_now_excuse
                    } else {
                        R.string.home_row_now_makruh
                    },
                    ends,
                )
            isCurrent -> stringResource(R.string.home_row_now, ends)
            isNext && customTime != null -> stringResource(R.string.home_row_next_reminder, customTime)
            isNext -> stringResource(R.string.home_row_next, ends)
            customTime != null -> stringResource(R.string.home_row_ends_reminder, ends, customTime)
            else -> stringResource(R.string.home_row_ends, ends)
        }

    val (tileBackground, tileText) =
        when {
            isCurrent -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.onPrimary
            isNext -> colors.accentContainer to colors.onAccentContainer
            else -> colors.surfaceVariant to colors.primaryText
        }
    val nameColor = if (isCurrent) colors.primaryStrongText else MaterialTheme.colorScheme.onSurface

    Column(
        Modifier
            .fillMaxWidth()
            .background(if (isCurrent) colors.primaryContainer else Color.Transparent, RoundedCornerShape(16.dp)),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = if (virtue != null) 44.dp else 56.dp)
                // Tap or long-press opens the reminder editor (UC-02); TalkBack gets the same as an action.
                .combinedClickable(
                    onClick = { onEditReminder(prayer) },
                    onClickLabel = editLabel,
                    onLongClick = { onEditReminder(prayer) },
                    onLongClickLabel = editLabel,
                ).semantics {
                    customActions =
                        listOf(
                            CustomAccessibilityAction(editLabel) {
                                onEditReminder(prayer)
                                true
                            },
                        )
                }.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier
                    .sizeIn(minWidth = 32.dp, minHeight = 32.dp)
                    .background(tileBackground, RoundedCornerShape(10.dp))
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(prayer.initialRes()),
                    style =
                        MaterialTheme.typography.titleSmall.copy(
                            fontSize =
                                MaterialTheme.typography.bodyLarge.fontSize * 0.93f,
                        ),
                    color = tileText,
                )
            }
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleSmall, color = nameColor)
                Text(
                    subtitle,
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontSize = MaterialTheme.typography.labelMedium.fontSize,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = MaterialTheme.typography.labelSmall.letterSpacing,
                        ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                formatter.time(window.start, zone),
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                color = nameColor,
            )
            BellToggle(prayer = prayer, name = name, enabled = reminder.rule.enabled, onToggle = onBellToggle)
        }
        // Preferred / makruh / excuse-only times on their own full-width line; tap for the explanation.
        virtue?.summary(formatter, zone)?.let { line ->
            val explain = stringResource(R.string.home_virtue_info, name)
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClickLabel = explain) { onExplain(prayer) }
                    .semantics { contentDescription = "$line. $explain" }
                    // Text sits right under the subtitle; the rest of the 48 dp target is below it.
                    .padding(start = 56.dp, end = 16.dp, bottom = 14.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    line,
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontSize = MaterialTheme.typography.labelMedium.fontSize,
                            fontWeight = FontWeight.Normal,
                        ),
                    color = colors.onAccentContainer,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Icon(
                    WaqtIcons.Info,
                    contentDescription = null,
                    tint = colors.onAccentContainer,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun BellToggle(
    prayer: Prayer,
    name: String,
    enabled: Boolean,
    onToggle: (Prayer, Boolean) -> Unit,
) {
    val description = stringResource(if (enabled) R.string.home_bell_turn_off else R.string.home_bell_turn_on, name)
    val state = stringResource(if (enabled) R.string.home_bell_state_on else R.string.home_bell_state_off)
    Box(
        Modifier
            .size(48.dp)
            .background(Color.Transparent, WaqtExtraShapes.segment)
            .toggleable(value = enabled, role = Role.Switch, onValueChange = { onToggle(prayer, it) })
            .semantics {
                contentDescription = description
                stateDescription = state
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (enabled) WaqtIcons.BellRinging else WaqtIcons.BellOff,
            contentDescription = null,
            tint = if (enabled) WaqtTheme.colors.primaryText else WaqtTheme.colors.iconMuted,
            modifier = Modifier.size(20.dp),
        )
    }
}
