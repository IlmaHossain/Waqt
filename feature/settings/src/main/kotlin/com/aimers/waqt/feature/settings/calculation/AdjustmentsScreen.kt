// Manual adjustments (FR-PT-05): shift any time by −30…+30 minutes to match a local mosque.
// TODO(SRS-question): no design exists for this screen; it reuses Settings' card and stepper.

package com.aimers.waqt.feature.settings.calculation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aimers.waqt.core.designsystem.component.RowDivider
import com.aimers.waqt.core.designsystem.component.WaqtCard
import com.aimers.waqt.core.designsystem.component.WaqtTopBar
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.ui.label
import com.aimers.waqt.core.ui.rememberWaqtFormatter
import com.aimers.waqt.feature.settings.R
import com.aimers.waqt.feature.settings.components.Stepper

@Composable
fun AdjustmentsRoute(
    onBack: () -> Unit,
    viewModel: CalculationViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AdjustmentsScreen(
        state = state,
        onBack = onBack,
        onChange = viewModel::changeAdjustment,
        onReset = viewModel::resetAdjustments,
    )
}

@Composable
fun AdjustmentsScreen(
    state: CalculationUiState,
    onBack: () -> Unit,
    onChange: (Prayer, Int) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val formatter = rememberWaqtFormatter()
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        WaqtTopBar(stringResource(R.string.settings_adjustments), onBack, stringResource(R.string.settings_back))
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
            Text(
                stringResource(R.string.adjustments_intro),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 16.dp),
            )
            WaqtCard {
                Prayer.entries.forEachIndexed { index, prayer ->
                    val minutes = state.settings.adjustmentFor(prayer)
                    val name = prayer.label()
                    Row(Modifier.fillMaxWidth().heightIn(min = 60.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            name,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Stepper(
                            valueText = stringResource(R.string.adjustments_minutes, formatter.signedNumber(minutes)),
                            canDecrease = minutes > CalculationSettings.ADJUSTMENT_RANGE.first,
                            canIncrease = minutes < CalculationSettings.ADJUSTMENT_RANGE.last,
                            onDecrease = { onChange(prayer, -1) },
                            onIncrease = { onChange(prayer, 1) },
                            decreaseLabel = stringResource(R.string.adjustments_decrease, name),
                            increaseLabel = stringResource(R.string.adjustments_increase, name),
                        )
                    }
                    if (index != Prayer.entries.lastIndex) RowDivider()
                }
            }
            TextButton(
                onClick = onReset,
                modifier = Modifier.padding(top = 8.dp).heightIn(min = 48.dp),
            ) {
                Text(
                    stringResource(R.string.adjustments_reset),
                    style = MaterialTheme.typography.titleSmall,
                    color = WaqtTheme.colors.primaryText,
                )
            }
        }
    }
}
