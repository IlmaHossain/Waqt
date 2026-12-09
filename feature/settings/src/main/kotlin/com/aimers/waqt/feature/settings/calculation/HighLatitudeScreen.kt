// High-latitude rule picker (FR-PT-04): Automatic (applies above 48° latitude) or one of the
// three rules. TODO(SRS-question): no design exists for this screen; it reuses the method
// picker's radio-row style.

package com.aimers.waqt.feature.settings.calculation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aimers.waqt.core.designsystem.component.RadioIndicator
import com.aimers.waqt.core.designsystem.component.RowDivider
import com.aimers.waqt.core.designsystem.component.WaqtCard
import com.aimers.waqt.core.designsystem.component.WaqtTopBar
import com.aimers.waqt.core.domain.model.HighLatitudeRule
import com.aimers.waqt.core.ui.titleRes
import com.aimers.waqt.feature.settings.R

@Composable
fun HighLatitudeRoute(
    onBack: () -> Unit,
    viewModel: CalculationViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HighLatitudeScreen(state = state, onBack = onBack, onSelect = viewModel::selectHighLatitudeRule)
}

@Composable
fun HighLatitudeScreen(
    state: CalculationUiState,
    onBack: () -> Unit,
    onSelect: (HighLatitudeRule?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options: List<HighLatitudeRule?> = listOf(null) + HighLatitudeRule.entries
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        WaqtTopBar(stringResource(R.string.method_high_latitude), onBack, stringResource(R.string.settings_back))
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
            Text(
                stringResource(R.string.high_latitude_intro),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 16.dp),
            )
            WaqtCard(Modifier.selectableGroup()) {
                options.forEachIndexed { index, rule ->
                    val selected = state.settings.highLatitudeRule == rule
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .selectable(selected, role = Role.RadioButton) { onSelect(rule) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        RadioIndicator(selected)
                        Column(Modifier.weight(1f)) {
                            Text(
                                stringResource(rule.titleRes()),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                stringResource(rule.detailRes()),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (index != options.lastIndex) RowDivider()
                }
            }
        }
    }
}

private fun HighLatitudeRule?.detailRes(): Int =
    when (this) {
        null -> R.string.high_latitude_auto_detail
        HighLatitudeRule.MIDDLE_OF_THE_NIGHT -> R.string.high_latitude_middle_detail
        HighLatitudeRule.SEVENTH_OF_THE_NIGHT -> R.string.high_latitude_seventh_detail
        HighLatitudeRule.TWILIGHT_ANGLE -> R.string.high_latitude_twilight_detail
    }
