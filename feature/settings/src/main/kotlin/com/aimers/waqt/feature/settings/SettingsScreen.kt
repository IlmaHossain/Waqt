// Settings tab (Settings.png): prayer calculation (location, method, madhab, adjustments),
// language and Hijri offset, appearance (theme + opt-in dynamic colour, FR-SET-02/03), and
// notifications with the reliability warning (FR-REL-03).

package com.aimers.waqt.feature.settings

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aimers.waqt.core.designsystem.component.NavRow
import com.aimers.waqt.core.designsystem.component.RowDivider
import com.aimers.waqt.core.designsystem.component.SectionLabel
import com.aimers.waqt.core.designsystem.component.WaqtCard
import com.aimers.waqt.core.designsystem.component.WaqtSegmentedControl
import com.aimers.waqt.core.designsystem.icon.WaqtIcons
import com.aimers.waqt.core.designsystem.theme.HindSiliguriFontFamily
import com.aimers.waqt.core.designsystem.theme.InterFontFamily
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.core.domain.model.AppLanguage
import com.aimers.waqt.core.domain.model.AppPreferences
import com.aimers.waqt.core.domain.model.LocationMode
import com.aimers.waqt.core.domain.model.Madhab
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.ReliabilityCheck
import com.aimers.waqt.core.domain.model.ReminderTrigger
import com.aimers.waqt.core.domain.model.ThemeMode
import com.aimers.waqt.core.ui.anglesDescription
import com.aimers.waqt.core.ui.currentAppLanguage
import com.aimers.waqt.core.ui.label
import com.aimers.waqt.core.ui.rememberWaqtFormatter
import com.aimers.waqt.core.ui.shortTitleRes
import com.aimers.waqt.core.ui.titleRes
import com.aimers.waqt.feature.settings.components.Stepper

@Composable
fun SettingsRoute(
    onOpenCitySearch: () -> Unit,
    onOpenMethodPicker: () -> Unit,
    onOpenAdjustments: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenReliability: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshChecks()
        onPauseOrDispose { }
    }
    SettingsScreen(
        state = state,
        onOpenCitySearch = onOpenCitySearch,
        onOpenMethodPicker = onOpenMethodPicker,
        onOpenAdjustments = onOpenAdjustments,
        onOpenReminders = onOpenReminders,
        onOpenReliability = onOpenReliability,
        onMadhab = viewModel::setMadhab,
        onLanguage = viewModel::setLanguage,
        onHijriOffset = viewModel::changeHijriOffset,
        onResetHijriOffset = viewModel::resetHijriOffset,
        onThemeMode = viewModel::setThemeMode,
        onDynamicColor = viewModel::setDynamicColor,
    )
}

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onOpenCitySearch: () -> Unit,
    onOpenMethodPicker: () -> Unit,
    onOpenAdjustments: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenReliability: () -> Unit,
    onMadhab: (Madhab) -> Unit,
    onLanguage: (AppLanguage) -> Unit,
    onHijriOffset: (Int) -> Unit,
    onResetHijriOffset: () -> Unit,
    onThemeMode: (ThemeMode) -> Unit,
    onDynamicColor: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val formatter = rememberWaqtFormatter()
    val language = currentAppLanguage()
    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            // Inset before scroll, so content never slides under the status bar.
            .windowInsetsPadding(WindowInsets.statusBars)
            .verticalScroll(rememberScrollState()),
    ) {
        Text(
            stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier =
                Modifier
                    .padding(start = 20.dp, end = 20.dp, top = 24.dp)
                    .semantics { heading() },
        )
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Prayer calculation
            SectionLabel(stringResource(R.string.settings_section_calculation))
            WaqtCard {
                val place =
                    state.location?.name?.forLanguage(language) ?: stringResource(R.string.settings_location_none)
                val modeLabel =
                    stringResource(
                        if (state.locationMode ==
                            LocationMode.GPS
                        ) {
                            R.string.settings_location_gps
                        } else {
                            R.string.settings_location_manual
                        },
                    )
                NavRow(stringResource(R.string.settings_location), onOpenCitySearch, subtitle = "$place · $modeLabel")
                RowDivider()
                NavRow(
                    stringResource(R.string.settings_method),
                    onOpenMethodPicker,
                    subtitle = "${stringResource(
                        state.settings.method.shortTitleRes(),
                    )} · ${anglesDescription(state.settings.method, state.settings, formatter)}",
                )
                RowDivider()
                Column(Modifier.padding(top = 12.dp, bottom = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.settings_madhab),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        val asr = state.today?.let { formatter.time(it[Prayer.ASR].start, it.zoneId) }
                        val shadow =
                            stringResource(
                                if (state.settings.madhab.asrShadowFactor == 2) {
                                    R.string.settings_asr_shadow_2x
                                } else {
                                    R.string.settings_asr_shadow_1x
                                },
                            )
                        Text(
                            listOfNotNull(shadow, asr).joinToString(" · "),
                            style =
                                MaterialTheme.typography.labelSmall.copy(
                                    fontSize = MaterialTheme.typography.labelMedium.fontSize,
                                ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    WaqtSegmentedControl(
                        options = Madhab.entries.map { stringResource(it.titleRes()) },
                        selectedIndex = state.settings.madhab.ordinal,
                        onSelect = { onMadhab(Madhab.entries[it]) },
                        groupLabel = stringResource(R.string.settings_madhab),
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
                RowDivider()
                val adjusted = state.settings.adjustmentsMinutes.count { it.value != 0 }
                NavRow(
                    stringResource(R.string.settings_adjustments),
                    onOpenAdjustments,
                    subtitle =
                        if (adjusted ==
                            0
                        ) {
                            stringResource(R.string.settings_adjustments_none)
                        } else {
                            stringResource(R.string.settings_adjustments_count, formatter.number(adjusted))
                        },
                )
            }

            // Language & calendar
            SectionLabel(stringResource(R.string.settings_section_language), Modifier.padding(top = 8.dp))
            WaqtCard {
                Column(Modifier.padding(top = 12.dp, bottom = 14.dp)) {
                    Text(
                        stringResource(R.string.settings_language),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    WaqtSegmentedControl(
                        options =
                            listOf(
                                stringResource(R.string.settings_language_english),
                                stringResource(R.string.settings_language_bangla),
                            ),
                        selectedIndex = if (language == AppLanguage.BANGLA) 1 else 0,
                        onSelect = { onLanguage(if (it == 1) AppLanguage.BANGLA else AppLanguage.ENGLISH) },
                        groupLabel = stringResource(R.string.settings_language),
                        optionStyles =
                            listOf(
                                MaterialTheme.typography.titleSmall.copy(fontFamily = InterFontFamily),
                                MaterialTheme.typography.titleSmall.copy(fontFamily = HindSiliguriFontFamily),
                            ),
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
                RowDivider()
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.settings_hijri),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        val zone = state.location?.zoneId
                        val default = zone?.let(AppPreferences::defaultHijriOffset) ?: 0
                        Text(
                            stringResource(
                                when {
                                    state.preferences.hijriOffsetUserSet -> R.string.settings_hijri_subtitle
                                    default != 0 -> R.string.settings_hijri_bangladesh_default
                                    else -> R.string.settings_hijri_subtitle
                                },
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (state.preferences.hijriOffsetUserSet) {
                            Text(
                                stringResource(R.string.settings_hijri_reset),
                                style = MaterialTheme.typography.labelLarge,
                                color = WaqtTheme.colors.primaryText,
                                modifier =
                                    Modifier
                                        .heightIn(min = 48.dp)
                                        .clickable(role = Role.Button, onClick = onResetHijriOffset)
                                        .wrapContentHeight(),
                            )
                        }
                    }
                    val offset =
                        state.preferences.effectiveHijriOffset(
                            state.location?.zoneId ?: java.time.ZoneOffset.UTC,
                        )
                    Stepper(
                        valueText =
                            if (offset ==
                                0
                            ) {
                                stringResource(R.string.settings_hijri_none)
                            } else {
                                stringResource(R.string.settings_hijri_days, formatter.signedNumber(offset))
                            },
                        canDecrease = offset > AppPreferences.HIJRI_OFFSET_RANGE.first,
                        canIncrease = offset < AppPreferences.HIJRI_OFFSET_RANGE.last,
                        onDecrease = { onHijriOffset(-1) },
                        onIncrease = { onHijriOffset(1) },
                        decreaseLabel = stringResource(R.string.settings_hijri_decrease),
                        increaseLabel = stringResource(R.string.settings_hijri_increase),
                    )
                }
            }

            // Appearance. TODO(SRS-question): FR-SET-02/03 have no design yet; this follows the
            // existing segmented-control and row styles.
            SectionLabel(stringResource(R.string.settings_section_appearance), Modifier.padding(top = 8.dp))
            WaqtCard {
                Column(Modifier.padding(top = 12.dp, bottom = 14.dp)) {
                    Text(
                        stringResource(R.string.settings_theme),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    WaqtSegmentedControl(
                        options =
                            listOf(
                                stringResource(R.string.settings_theme_system),
                                stringResource(R.string.settings_theme_light),
                                stringResource(R.string.settings_theme_dark),
                            ),
                        selectedIndex = state.preferences.themeMode.ordinal,
                        onSelect = { onThemeMode(ThemeMode.entries[it]) },
                        groupLabel = stringResource(R.string.settings_theme),
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    RowDivider()
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .toggleable(
                                state.preferences.useDynamicColor,
                                role = Role.Switch,
                                onValueChange = onDynamicColor,
                            ).padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                stringResource(R.string.settings_dynamic_color),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                stringResource(R.string.settings_dynamic_color_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = state.preferences.useDynamicColor,
                            onCheckedChange = null,
                            colors =
                                SwitchDefaults.colors(
                                    uncheckedTrackColor = WaqtTheme.colors.surfaceVariant,
                                    uncheckedBorderColor = WaqtTheme.colors.disabled,
                                    uncheckedThumbColor = WaqtTheme.colors.disabled,
                                ),
                        )
                    }
                }
            }
            // Notifications (Settings.png)
            SectionLabel(stringResource(R.string.settings_section_notifications), Modifier.padding(top = 8.dp))
            WaqtCard {
                val enabled = state.rules.count { it.enabled && it.prayer.isObligatory }
                val custom = state.rules.firstOrNull { it.enabled && it.trigger is ReminderTrigger.ExactTime }
                val customText =
                    (custom?.trigger as? ReminderTrigger.ExactTime)?.let {
                        stringResource(
                            R.string.settings_reminders_custom,
                            custom.prayer.label(),
                            formatter.time(it.time),
                        )
                    }
                NavRow(
                    stringResource(R.string.settings_reminders),
                    onOpenReminders,
                    subtitle =
                        listOfNotNull(
                            stringResource(R.string.settings_reminders_count, formatter.number(enabled)),
                            customText,
                        ).joinToString(" · "),
                )
                RowDivider()
                val failing = state.failingChecks
                val colors = WaqtTheme.colors
                NavRow(
                    title = stringResource(R.string.reliability_title),
                    onClick = onOpenReliability,
                    subtitle =
                        if (failing.isEmpty()) {
                            stringResource(
                                R.string.settings_reliable_ok,
                            )
                        } else {
                            stringResource(
                                R.string.settings_reliable_left,
                                stringResource(firstProblem(failing.first())),
                                formatter.number(failing.size),
                            )
                        },
                    subtitleColor =
                        if (failing.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else colors.onAccentContainer,
                    leading =
                        if (failing.isEmpty()) {
                            null
                        } else {
                            {
                                Box(
                                    Modifier.size(48.dp).background(colors.warningContainer, RoundedCornerShape(14.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        WaqtIcons.Warning,
                                        contentDescription = null,
                                        tint = colors.onAccentContainer,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        },
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun firstProblem(check: ReliabilityCheck): Int =
    when (check) {
        ReliabilityCheck.NOTIFICATIONS -> R.string.problem_notifications
        ReliabilityCheck.EXACT_ALARMS -> R.string.problem_exact
        ReliabilityCheck.FULL_SCREEN -> R.string.problem_full_screen
        ReliabilityCheck.BATTERY -> R.string.problem_battery
        ReliabilityCheck.AUTOSTART -> R.string.problem_autostart
    }
