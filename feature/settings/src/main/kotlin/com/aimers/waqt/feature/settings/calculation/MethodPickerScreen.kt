// Calculation method picker (MethodPicker.png): radio list with each method's angles and
// region, a "For you" badge on the country's recommendation, Fajr/Isha steppers when "Custom
// angles" is chosen, and a link to the high-latitude rule (FR-PT-02, FR-PT-04).

package com.aimers.waqt.feature.settings.calculation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aimers.waqt.core.designsystem.component.NavRow
import com.aimers.waqt.core.designsystem.component.RadioIndicator
import com.aimers.waqt.core.designsystem.component.RowDivider
import com.aimers.waqt.core.designsystem.component.WaqtCard
import com.aimers.waqt.core.designsystem.component.WaqtTopBar
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.core.domain.model.CalculationMethod
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.ui.anglesDescription
import com.aimers.waqt.core.ui.regionRes
import com.aimers.waqt.core.ui.rememberWaqtFormatter
import com.aimers.waqt.core.ui.titleRes
import com.aimers.waqt.feature.settings.R
import com.aimers.waqt.feature.settings.components.Stepper

/** Methods in the order shown; FR-PT-02's required ones first. */
private val methodOrder =
    listOf(
        CalculationMethod.KARACHI,
        CalculationMethod.MUSLIM_WORLD_LEAGUE,
        CalculationMethod.NORTH_AMERICA,
        CalculationMethod.UMM_AL_QURA,
        CalculationMethod.EGYPTIAN,
        CalculationMethod.MOONSIGHTING_COMMITTEE,
        CalculationMethod.DUBAI,
        CalculationMethod.QATAR,
        CalculationMethod.KUWAIT,
        CalculationMethod.SINGAPORE,
        CalculationMethod.TURKEY,
        CalculationMethod.CUSTOM,
    )

@Composable
fun MethodPickerRoute(
    onBack: () -> Unit,
    onOpenHighLatitude: () -> Unit,
    viewModel: CalculationViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    MethodPickerScreen(
        state = state,
        onBack = onBack,
        onOpenHighLatitude = onOpenHighLatitude,
        onSelectMethod = viewModel::selectMethod,
        onChangeAngle = viewModel::changeCustomAngle,
    )
}

@Composable
fun MethodPickerScreen(
    state: CalculationUiState,
    onBack: () -> Unit,
    onOpenHighLatitude: () -> Unit,
    onSelectMethod: (CalculationMethod) -> Unit,
    onChangeAngle: (fajr: Boolean, delta: Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    val formatter = rememberWaqtFormatter()
    val colors = WaqtTheme.colors
    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        WaqtTopBar(stringResource(R.string.method_title), onBack, stringResource(R.string.settings_back))
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Text(
                stringResource(R.string.method_intro),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 16.dp),
            )
            WaqtCard(Modifier.padding(horizontal = 16.dp).selectableGroup(), contentPadding = false) {
                methodOrder.forEachIndexed { index, method ->
                    val selected = state.settings.method == method
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .background(
                                if (selected) colors.selectedContainer else Color.Transparent,
                                if (index ==
                                    0
                                ) {
                                    RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                                } else {
                                    RoundedCornerShape(0.dp)
                                },
                            ).selectable(selected, role = Role.RadioButton) { onSelectMethod(method) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        RadioIndicator(selected)
                        Column(Modifier.weight(1f)) {
                            Text(
                                stringResource(method.titleRes()),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            val detail =
                                if (method == CalculationMethod.CUSTOM) {
                                    stringResource(R.string.method_custom_detail)
                                } else {
                                    listOfNotNull(
                                        anglesDescription(
                                            method,
                                            state.settings,
                                            formatter,
                                        ),
                                        method.regionRes()?.let {
                                            stringResource(it)
                                        },
                                    ).joinToString(" · ")
                                }
                            Text(
                                detail,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (method == state.recommendedMethod) {
                            Text(
                                stringResource(R.string.method_for_you),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.onAccentContainer,
                                modifier =
                                    Modifier
                                        .background(colors.accentContainer, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                    if (method == CalculationMethod.CUSTOM && selected) {
                        CustomAngles(state.settings, formatter, onChangeAngle)
                    }
                    if (index != methodOrder.lastIndex) RowDivider(Modifier.padding(horizontal = 16.dp))
                }
            }
            WaqtCard(Modifier.padding(16.dp)) {
                NavRow(
                    title = stringResource(R.string.method_high_latitude),
                    onClick = onOpenHighLatitude,
                    subtitle =
                        stringResource(
                            R.string.method_high_latitude_subtitle,
                            stringResource(state.settings.highLatitudeRule.titleRes()),
                        ),
                )
            }
        }
    }
}

@Composable
private fun CustomAngles(
    settings: CalculationSettings,
    formatter: com.aimers.waqt.core.ui.WaqtFormatter,
    onChangeAngle: (fajr: Boolean, delta: Double) -> Unit,
) {
    Column(Modifier.padding(start = 54.dp, end = 16.dp, bottom = 12.dp)) {
        listOf(true, false).forEach { fajr ->
            val value = if (fajr) settings.customFajrAngle else settings.customIshaAngle
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(if (fajr) R.string.method_custom_fajr else R.string.method_custom_isha),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Stepper(
                    valueText = formatter.digits("$value°"),
                    canDecrease = value > CalculationSettings.ANGLE_RANGE.start,
                    canIncrease = value < CalculationSettings.ANGLE_RANGE.endInclusive,
                    onDecrease = { onChangeAngle(fajr, -ANGLE_STEP) },
                    onIncrease = { onChangeAngle(fajr, ANGLE_STEP) },
                    decreaseLabel = stringResource(R.string.method_angle_decrease),
                    increaseLabel = stringResource(R.string.method_angle_increase),
                )
            }
        }
    }
}

private const val ANGLE_STEP = 0.5
