// "Make adhan reliable" (Reliability.png, FR-REL-01…03, UC-06): progress summary with the
// detected phone maker, the five checks with Fix / Open buttons that deep-link into system
// settings (maker-specific for autostart, FR-REL-02), "Test adhan in 1 minute" and "Done for now".

package com.aimers.waqt.feature.settings.reliability

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aimers.waqt.core.designsystem.component.PrimaryButton
import com.aimers.waqt.core.designsystem.component.RowDivider
import com.aimers.waqt.core.designsystem.component.WaqtCard
import com.aimers.waqt.core.designsystem.component.WaqtTopBar
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.core.domain.model.ReliabilityCheck
import com.aimers.waqt.core.ui.SystemSettingsIntents
import com.aimers.waqt.core.ui.rememberWaqtFormatter
import com.aimers.waqt.feature.settings.R
import java.util.Locale

@Composable
fun ReliabilityRoute(
    onBack: () -> Unit,
    onDone: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    viewModel: ReliabilityViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val formatter = rememberWaqtFormatter()
    val colors = WaqtTheme.colors
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        WaqtTopBar(stringResource(R.string.reliability_title), onBack, stringResource(R.string.settings_back))
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val total = state.checklist.size
            val left = total - state.passed
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(colors.hero, RoundedCornerShape(28.dp))
                    .padding(20.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(
                            R.string.reliability_progress,
                            formatter.number(state.passed),
                            formatter.number(total),
                        ),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.weight(1f),
                    )
                    if (left > 0) {
                        Text(
                            stringResource(R.string.reliability_left, formatter.number(left)),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.accentOnDark,
                        )
                    }
                }
                Box(
                    Modifier
                        .padding(
                            top = 12.dp,
                        ).fillMaxWidth()
                        .height(8.dp)
                        .background(Color.White.copy(alpha = 0.15f), CircleShape),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(
                                if (total ==
                                    0
                                ) {
                                    0f
                                } else {
                                    state.passed.toFloat() / total
                                },
                            ).height(8.dp)
                            .background(colors.accentOnDark, CircleShape),
                    )
                }
                val maker = state.status?.manufacturer?.replaceFirstChar { it.titlecase(Locale.ROOT) }
                Text(
                    when {
                        left == 0 -> stringResource(R.string.reliability_all_good)
                        state.status?.hasAutostartSetting == true && maker != null ->
                            stringResource(
                                R.string.reliability_maker_note,
                                maker,
                            )
                        else -> stringResource(R.string.reliability_generic_note)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.75f),
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
            WaqtCard {
                state.checklist.forEachIndexed { index, item ->
                    val (title, okText, fixText, button) = labels(item.check)
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 68.dp).padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        CheckMark(item.passed)
                        Column(Modifier.weight(1f)) {
                            Text(
                                stringResource(title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                stringResource(if (item.passed) okText else fixText),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (!item.passed) {
                            TextButton(
                                onClick = {
                                    when (item.check) {
                                        ReliabilityCheck.NOTIFICATIONS ->
                                            SystemSettingsIntents
                                                .openNotificationSettings(
                                                    context,
                                                )
                                        ReliabilityCheck.EXACT_ALARMS ->
                                            SystemSettingsIntents.openExactAlarmSettings(
                                                context,
                                            )
                                        ReliabilityCheck.FULL_SCREEN ->
                                            SystemSettingsIntents.openFullScreenSettings(
                                                context,
                                            )
                                        ReliabilityCheck.BATTERY -> SystemSettingsIntents.openBatterySettings(context)
                                        ReliabilityCheck.AUTOSTART -> {
                                            SystemSettingsIntents.openAutostartSettings(context)
                                            viewModel.onAutostartOpened()
                                        }
                                    }
                                },
                                modifier =
                                    Modifier
                                        .heightIn(
                                            min = 48.dp,
                                        ).background(colors.accentContainer, RoundedCornerShape(14.dp)),
                            ) {
                                Text(
                                    stringResource(button),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.onAccentContainer,
                                )
                            }
                        }
                    }
                    if (index != state.checklist.lastIndex) RowDivider()
                }
            }
            TextButton(onClick = onOpenDiagnostics, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(
                    stringResource(R.string.reliability_open_diagnostics),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.primaryText,
                )
            }
        }
        Column(
            Modifier.padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PrimaryButton(
                stringResource(R.string.reliability_test),
                onClick = {
                    viewModel.scheduleTest()
                    onOpenDiagnostics()
                },
                icon = PlayOutline,
            )
            TextButton(onClick = onDone, modifier = Modifier.padding(top = 8.dp).heightIn(min = 48.dp)) {
                Text(
                    stringResource(R.string.reliability_done),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private data class CheckLabels(
    val title: Int,
    val ok: Int,
    val fix: Int,
    val button: Int,
)

private fun labels(check: ReliabilityCheck): CheckLabels =
    when (check) {
        ReliabilityCheck.NOTIFICATIONS ->
            CheckLabels(
                R.string.check_notifications,
                R.string.check_notifications_ok,
                R.string.check_notifications_fix,
                R.string.check_fix,
            )
        ReliabilityCheck.EXACT_ALARMS ->
            CheckLabels(
                R.string.check_exact,
                R.string.check_exact_ok,
                R.string.check_exact_fix,
                R.string.check_fix,
            )
        ReliabilityCheck.FULL_SCREEN ->
            CheckLabels(
                R.string.check_full_screen,
                R.string.check_full_screen_ok,
                R.string.check_full_screen_fix,
                R.string.check_fix,
            )
        ReliabilityCheck.BATTERY ->
            CheckLabels(
                R.string.check_battery,
                R.string.check_battery_ok,
                R.string.check_battery_fix,
                R.string.check_fix,
            )
        ReliabilityCheck.AUTOSTART ->
            CheckLabels(
                R.string.check_autostart,
                R.string.check_autostart_ok,
                R.string.check_autostart_fix,
                R.string.check_open,
            )
    }

/** Filled tick when passed, gold ring when not (Reliability.png). */
@Composable
private fun CheckMark(passed: Boolean) {
    val colors = WaqtTheme.colors
    if (passed) {
        Box(
            Modifier.size(28.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Tick,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(16.dp),
            )
        }
    } else {
        Box(Modifier.size(28.dp).border(2.dp, colors.accent, CircleShape))
    }
    Spacer(Modifier.size(0.dp))
}

private val Tick: ImageVector by lazy { strokeIcon("tick", "M5 12.5l4.5 4.5L19 7.5") }
private val PlayOutline: ImageVector by lazy { strokeIcon("play_outline", "M7 4.5v15l12-7.5z") }

private fun strokeIcon(
    name: String,
    d: String,
) = ImageVector
    .Builder(name, 24.dp, 24.dp, 24f, 24f)
    .apply {
        addPath(
            PathParser().parsePathString(d).toNodes(),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2.4f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
    }.build()
