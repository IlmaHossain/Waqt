// Diagnostics (Diagnostics.png, FR-REL-04…06): the "test adhan in 1 minute" countdown with
// Cancel, the phone status (notifications, exact alarms, full-screen, battery, DND, alarm
// volume), the next booked alarms, the last adhan's outcome, and a shareable plain-text report
// that never includes location coordinates.

package com.aimers.waqt.feature.settings.reliability

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aimers.waqt.core.designsystem.component.RowDivider
import com.aimers.waqt.core.designsystem.component.SectionLabel
import com.aimers.waqt.core.designsystem.component.WaqtCard
import com.aimers.waqt.core.designsystem.component.WaqtTopBar
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.core.domain.model.AdhanOutcome
import com.aimers.waqt.core.domain.model.AlarmKind
import com.aimers.waqt.core.domain.model.ReliabilityCheck
import com.aimers.waqt.core.domain.model.ScheduledAlarm
import com.aimers.waqt.core.ui.SystemSettingsIntents
import com.aimers.waqt.core.ui.WaqtFormatter
import com.aimers.waqt.core.ui.label
import com.aimers.waqt.core.ui.rememberWaqtFormatter
import com.aimers.waqt.core.ui.titleRes
import com.aimers.waqt.feature.settings.R
import java.time.ZoneId

@Composable
fun DiagnosticsRoute(
    onBack: () -> Unit,
    viewModel: ReliabilityViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val formatter = rememberWaqtFormatter()
    val zone = ZoneId.systemDefault()
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    DiagnosticsScreen(
        state = state,
        onBack = onBack,
        onTest = viewModel::scheduleTest,
        onCancelTest = viewModel::cancelTest,
        onFix = { check ->
            when (check) {
                ReliabilityCheck.NOTIFICATIONS -> SystemSettingsIntents.openNotificationSettings(context)
                ReliabilityCheck.EXACT_ALARMS -> SystemSettingsIntents.openExactAlarmSettings(context)
                ReliabilityCheck.FULL_SCREEN -> SystemSettingsIntents.openFullScreenSettings(context)
                ReliabilityCheck.BATTERY -> SystemSettingsIntents.openBatterySettings(context)
                ReliabilityCheck.AUTOSTART -> SystemSettingsIntents.openAutostartSettings(context)
            }
        },
        onShare = { shareReport(context, state, formatter, zone) },
        zone = zone,
    )
}

@Composable
fun DiagnosticsScreen(
    state: ReliabilityUiState,
    onBack: () -> Unit,
    onTest: () -> Unit,
    onCancelTest: () -> Unit,
    onFix: (ReliabilityCheck) -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
    zone: ZoneId = ZoneId.systemDefault(),
) {
    val formatter = rememberWaqtFormatter()
    val colors = WaqtTheme.colors
    Column(
        modifier
            .fillMaxSize()
            .background(
                MaterialTheme.colorScheme.background,
            ).windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        WaqtTopBar(stringResource(R.string.diagnostics_title), onBack, stringResource(R.string.settings_back))
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TestCard(state, formatter, onTest = onTest, onCancel = onCancelTest)

            SectionLabel(stringResource(R.string.diagnostics_status), Modifier.padding(top = 12.dp))
            val status = state.status
            WaqtCard {
                StatusRow(stringResource(R.string.check_notifications), status?.notificationsAllowed, onFix = {
                    onFix(ReliabilityCheck.NOTIFICATIONS)
                })
                RowDivider()
                StatusRow(stringResource(R.string.diagnostics_exact), status?.exactAlarmsAllowed, onFix = {
                    onFix(ReliabilityCheck.EXACT_ALARMS)
                })
                RowDivider()
                StatusRow(stringResource(R.string.diagnostics_full_screen), status?.fullScreenAllowed, onFix = {
                    onFix(ReliabilityCheck.FULL_SCREEN)
                })
                RowDivider()
                StatusRow(
                    stringResource(
                        R.string.check_battery,
                    ),
                    status?.batteryUnrestricted,
                    okText = R.string.diagnostics_unrestricted,
                    badText = R.string.diagnostics_restricted,
                    onFix = { onFix(ReliabilityCheck.BATTERY) },
                )
                RowDivider()
                ValueRow(
                    stringResource(R.string.diagnostics_dnd),
                    stringResource(
                        if (status?.dndActive ==
                            true
                        ) {
                            R.string.diagnostics_on
                        } else {
                            R.string.diagnostics_off
                        },
                    ),
                )
                RowDivider()
                ValueRow(
                    stringResource(R.string.diagnostics_alarm_volume),
                    status
                        ?.let {
                            formatter.digits("${it.alarmVolumePercent}%")
                        }.orEmpty(),
                )
            }

            SectionLabel(stringResource(R.string.diagnostics_scheduled), Modifier.padding(top = 12.dp))
            WaqtCard {
                if (state.prayerAlarms.isEmpty()) {
                    ValueRow(stringResource(R.string.diagnostics_none_booked), "")
                }
                state.prayerAlarms.forEachIndexed { index, alarm ->
                    BookedRow(alarm, formatter, zone)
                    if (index != state.prayerAlarms.lastIndex || state.lastOutcome != null) RowDivider()
                }
                state.lastOutcome?.let { last ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                stringResource(
                                    R.string.diagnostics_last,
                                    last.prayer?.label() ?: stringResource(R.string.diagnostics_test_name),
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                stringResource(outcomeText(last.outcome)),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            formatter.time(last.scheduledAt, zone),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
            OutlinedButton(
                onClick = onShare,
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp).heightIn(min = 52.dp),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, colors.outline),
            ) {
                Text(
                    stringResource(R.string.diagnostics_share),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun TestCard(
    state: ReliabilityUiState,
    formatter: WaqtFormatter,
    onTest: () -> Unit,
    onCancel: () -> Unit,
) {
    val colors = WaqtTheme.colors
    val remaining = state.testRemaining
    Column {
        Row(
            Modifier.fillMaxWidth().background(colors.hero, RoundedCornerShape(28.dp)).padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val seconds = remaining?.seconds ?: 0
            Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
                val gold = colors.accentOnDark
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 6.dp.toPx()
                    val arc = Size(size.width - stroke, size.height - stroke)
                    val topLeft = Offset(stroke / 2, stroke / 2)
                    drawArc(Color.White.copy(alpha = 0.15f), 0f, 360f, false, topLeft, arc, style = Stroke(stroke))
                    drawArc(
                        gold,
                        -90f,
                        360f * seconds / 60f,
                        false,
                        topLeft,
                        arc,
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                }
                Text(
                    formatter.digits("%d:%02d".format(seconds / 60, seconds % 60)),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
            }
            Column(Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }) {
                Text(
                    stringResource(
                        if (remaining !=
                            null
                        ) {
                            R.string.diagnostics_test_scheduled
                        } else {
                            R.string.diagnostics_test_title
                        },
                    ),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
                Text(
                    if (remaining !=
                        null
                    ) {
                        stringResource(R.string.diagnostics_test_detail, formatter.number(seconds.toInt()))
                    } else {
                        stringResource(R.string.diagnostics_test_hint)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.75f),
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(
                onClick =
                    if (remaining !=
                        null
                    ) {
                        onCancel
                    } else {
                        onTest
                    },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(
                    stringResource(
                        if (remaining !=
                            null
                        ) {
                            R.string.diagnostics_cancel_test
                        } else {
                            R.string.reliability_test
                        },
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.primaryText,
                )
            }
        }
    }
}

@Composable
private fun StatusRow(
    title: String,
    ok: Boolean?,
    onFix: () -> Unit,
    okText: Int = R.string.diagnostics_allowed,
    badText: Int = R.string.diagnostics_blocked,
) {
    val colors = WaqtTheme.colors
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        when (ok) {
            null -> Unit
            true ->
                Text(
                    stringResource(okText),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.primaryText,
                )
            false ->
                TextButton(
                    onClick = onFix,
                    modifier =
                        Modifier
                            .heightIn(
                                min = 48.dp,
                            ).background(colors.accentContainer, RoundedCornerShape(14.dp)),
                ) {
                    Text(
                        stringResource(R.string.diagnostics_fix, stringResource(badText)),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onAccentContainer,
                    )
                }
        }
    }
}

@Composable
private fun ValueRow(
    title: String,
    value: String,
) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Text(value, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun BookedRow(
    alarm: ScheduledAlarm,
    formatter: WaqtFormatter,
    zone: ZoneId,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            val name = alarm.prayer?.label() ?: stringResource(R.string.diagnostics_test_name)
            Text(
                stringResource(
                    when (alarm.kind) {
                        AlarmKind.PRE_REMINDER -> R.string.diagnostics_booked_heads_up
                        AlarmKind.SNOOZE -> R.string.diagnostics_booked_snooze
                        else -> R.string.diagnostics_booked_adhan
                    },
                    name,
                ),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                stringResource(alarm.sound.titleRes()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            formatter.time(alarm.triggerAt, zone),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

private fun outcomeText(outcome: AdhanOutcome): Int =
    when (outcome) {
        AdhanOutcome.PLAYED_FULLY -> R.string.outcome_played
        AdhanOutcome.STOPPED -> R.string.outcome_stopped
        AdhanOutcome.SNOOZED -> R.string.outcome_snoozed
        AdhanOutcome.NOTIFIED_ONLY -> R.string.outcome_notified
        AdhanOutcome.MISSED -> R.string.outcome_missed
    }

/** Plain-text report for support (FR-REL-06). No coordinates or place names are included. */
private fun shareReport(
    context: Context,
    state: ReliabilityUiState,
    formatter: WaqtFormatter,
    zone: ZoneId,
) {
    val status = state.status
    val report =
        buildString {
            appendLine("Waqt diagnostics")
            appendLine(
                "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) · ${Build.MANUFACTURER} ${Build.MODEL}",
            )
            if (status != null) {
                appendLine("Notifications: ${status.notificationsAllowed}")
                appendLine("Exact alarms: ${status.exactAlarmsAllowed}")
                appendLine("Full-screen: ${status.fullScreenAllowed}")
                appendLine("Battery unrestricted: ${status.batteryUnrestricted}")
                appendLine(
                    "Do Not Disturb: ${status.dndActive} · Ringer: ${status.ringerMode} · Alarm volume: ${status.alarmVolumePercent}%",
                )
            }
            state.checklist.forEach { appendLine("Check ${it.check}: ${if (it.passed) "ok" else "failing"}") }
            state.booked.forEach { appendLine("Booked ${it.kind} ${it.prayer ?: "-"} at ${it.triggerAt.atZone(zone)}") }
            state.lastOutcome?.let {
                appendLine(
                    "Last: ${it.kind} ${it.prayer ?: "-"} scheduled ${it.scheduledAt.atZone(zone)} → ${it.outcome}",
                )
            }
        }
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, report)
    context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
