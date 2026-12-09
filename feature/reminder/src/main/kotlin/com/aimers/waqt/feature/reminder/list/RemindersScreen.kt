// "Adhan & reminders" (opened from Settings and the Home bell): one row per prayer with its
// status, and the global "Play adhan when phone is on silent" (FR-ADH-17, default on) and
// "Play adhan during Do Not Disturb" (FR-ADH-11, default off) switches.
// TODO(SRS-question): no design exists for this list or the two global switches.

package com.aimers.waqt.feature.reminder.list

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.aimers.waqt.core.designsystem.component.RowDivider
import com.aimers.waqt.core.designsystem.component.SectionLabel
import com.aimers.waqt.core.designsystem.component.WaqtCard
import com.aimers.waqt.core.designsystem.component.WaqtTopBar
import com.aimers.waqt.core.designsystem.icon.WaqtIcons
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.core.domain.model.AppPreferences
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.ReminderRule
import com.aimers.waqt.core.domain.usecase.ObserveAppPreferencesUseCase
import com.aimers.waqt.core.domain.usecase.ObserveReminderRulesUseCase
import com.aimers.waqt.core.domain.usecase.UpdateAppPreferencesUseCase
import com.aimers.waqt.core.ui.label
import com.aimers.waqt.core.ui.rememberWaqtFormatter
import com.aimers.waqt.core.ui.titleRes
import com.aimers.waqt.feature.reminder.R
import com.aimers.waqt.feature.reminder.triggerSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RemindersUiState(
    val rules: List<ReminderRule> = emptyList(),
    val preferences: AppPreferences = AppPreferences(),
)

@HiltViewModel
class RemindersViewModel
    @Inject
    constructor(
        observeRules: ObserveReminderRulesUseCase,
        observePreferences: ObserveAppPreferencesUseCase,
        private val updatePreferences: UpdateAppPreferencesUseCase,
    ) : ViewModel() {
        val uiState: StateFlow<RemindersUiState> =
            combine(observeRules(), observePreferences(), ::RemindersUiState)
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RemindersUiState())

        fun setPlayOnSilent(value: Boolean) =
            viewModelScope
                .launch {
                    updatePreferences { it.copy(playOnSilent = value) }
                }.let { }

        fun setPlayDuringDnd(value: Boolean) =
            viewModelScope
                .launch {
                    updatePreferences { it.copy(playDuringDnd = value) }
                }.let { }
    }

@Composable
fun RemindersRoute(
    onBack: () -> Unit,
    onEdit: (Prayer) -> Unit,
    viewModel: RemindersViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    RemindersScreen(
        state = state,
        onBack = onBack,
        onEdit = onEdit,
        onPlayOnSilent = viewModel::setPlayOnSilent,
        onPlayDuringDnd = viewModel::setPlayDuringDnd,
    )
}

@Composable
fun RemindersScreen(
    state: RemindersUiState,
    onBack: () -> Unit,
    onEdit: (Prayer) -> Unit,
    onPlayOnSilent: (Boolean) -> Unit,
    onPlayDuringDnd: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val formatter = rememberWaqtFormatter()
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        WaqtTopBar(stringResource(R.string.reminders_title), onBack, stringResource(R.string.reminder_back))
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SectionLabel(stringResource(R.string.reminders_section_prayers))
            WaqtCard {
                state.rules.forEachIndexed { index, rule ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .clickable(role = Role.Button) {
                                onEdit(rule.prayer)
                            }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                rule.prayer.label(),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                if (rule.enabled) {
                                    "${triggerSummary(
                                        rule,
                                        formatter,
                                    )} · ${stringResource(
                                        rule.sound.titleRes(),
                                    )}"
                                } else {
                                    stringResource(R.string.reminders_off)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            WaqtIcons.Chevron,
                            contentDescription = null,
                            tint = WaqtTheme.colors.iconMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    if (index != state.rules.lastIndex) RowDivider()
                }
            }
            SectionLabel(stringResource(R.string.reminders_section_sound), Modifier.padding(top = 8.dp))
            WaqtCard {
                SwitchRow(
                    stringResource(R.string.reminders_on_silent),
                    stringResource(R.string.reminders_on_silent_detail),
                    state.preferences.playOnSilent,
                    onPlayOnSilent,
                )
                RowDivider()
                SwitchRow(
                    stringResource(R.string.reminders_dnd),
                    stringResource(R.string.reminders_dnd_detail),
                    state.preferences.playDuringDnd,
                    onPlayDuringDnd,
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    detail: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(
                min = 64.dp,
            ).toggleable(checked, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(
                detail,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors =
                SwitchDefaults.colors(
                    uncheckedTrackColor = MaterialTheme.colorScheme.surface,
                    uncheckedBorderColor = WaqtTheme.colors.disabled,
                    uncheckedThumbColor = WaqtTheme.colors.disabled,
                ),
        )
    }
}
