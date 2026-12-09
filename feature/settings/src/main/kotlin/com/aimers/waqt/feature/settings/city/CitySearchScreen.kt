// City search (CitySearch.png): search field, "Use my current location", and offline results
// showing the name in the UI language with the other language alongside (FR-LOC-02). Shows the
// GeoNames attribution required by its CC BY 4.0 licence.

package com.aimers.waqt.feature.settings.city

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aimers.waqt.core.designsystem.component.RowDivider
import com.aimers.waqt.core.designsystem.component.SectionLabel
import com.aimers.waqt.core.designsystem.component.WaqtTopBar
import com.aimers.waqt.core.designsystem.icon.WaqtIcons
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.core.domain.model.AppLanguage
import com.aimers.waqt.core.domain.model.City
import com.aimers.waqt.core.ui.WaqtFormatter
import com.aimers.waqt.core.ui.rememberWaqtFormatter
import com.aimers.waqt.feature.settings.R

@Composable
fun CitySearchRoute(
    onBack: () -> Unit,
    onLocationChosen: () -> Unit,
    viewModel: CitySearchViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            viewModel.onLocationPermissionResult(it)
        }
    LaunchedEffect(viewModel) { viewModel.locationChosen.collect { onLocationChosen() } }
    CitySearchScreen(
        state = state,
        onBack = onBack,
        onQueryChange = viewModel::onQueryChange,
        onUseCurrentLocation = { permissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
        onCityChosen = viewModel::onCityChosen,
    )
}

@Composable
fun CitySearchScreen(
    state: CitySearchUiState,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onUseCurrentLocation: () -> Unit,
    onCityChosen: (City) -> Unit,
    modifier: Modifier = Modifier,
) {
    val formatter = rememberWaqtFormatter()
    val colors = WaqtTheme.colors
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding(),
    ) {
        WaqtTopBar(stringResource(R.string.city_title), onBack, stringResource(R.string.settings_back))
        LazyColumn(Modifier.weight(1f)) {
            item {
                val searchLabel = stringResource(R.string.city_search_label)
                Row(
                    Modifier
                        .padding(start = 16.dp, end = 16.dp, top = 20.dp)
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
                        .border(2.dp, colors.primaryText, RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        WaqtIcons.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    BasicTextField(
                        value = state.query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle =
                            MaterialTheme.typography.bodyLarge.copy(
                                fontSize = MaterialTheme.typography.titleMedium.fontSize,
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                        cursorBrush = SolidColor(colors.primaryText),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        modifier =
                            Modifier
                                .weight(1f)
                                .focusRequester(focus)
                                .semantics { contentDescription = searchLabel },
                        decorationBox = { inner ->
                            if (state.query.isEmpty()) {
                                Text(
                                    stringResource(R.string.city_search_hint),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.iconMuted,
                                )
                            }
                            inner()
                        },
                    )
                }
                Text(
                    stringResource(R.string.city_offline_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 20.dp, top = 8.dp),
                )
                CurrentLocationButton(state.detectStatus, onUseCurrentLocation)
                val problem =
                    when (state.detectStatus) {
                        DetectStatus.NO_PERMISSION -> stringResource(R.string.city_location_denied)
                        DetectStatus.UNAVAILABLE -> stringResource(R.string.city_location_unavailable)
                        else -> null
                    }
                if (problem != null) {
                    Text(
                        problem,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onWarningContainer,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    )
                }
                if (state.query.isNotBlank()) {
                    SectionLabel(
                        stringResource(R.string.city_results),
                        Modifier.padding(start = 12.dp, top = 24.dp, bottom = 8.dp),
                    )
                    if (state.results.isEmpty()) {
                        Text(
                            stringResource(R.string.city_no_results),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }
                }
            }
            itemsIndexed(state.results, key = { _, city -> city.id }) { index, city ->
                val shape =
                    when {
                        state.results.size == 1 -> RoundedCornerShape(20.dp)
                        index == 0 -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                        index == state.results.lastIndex -> RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)
                        else -> RoundedCornerShape(0.dp)
                    }
                Column(Modifier.padding(horizontal = 16.dp).background(MaterialTheme.colorScheme.surface, shape)) {
                    CityRow(city, formatter) { onCityChosen(city) }
                    if (index != state.results.lastIndex) RowDivider()
                }
            }
            item {
                Text(
                    stringResource(R.string.city_attribution),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(20.dp),
                )
            }
        }
    }
}

@Composable
private fun CurrentLocationButton(
    status: DetectStatus,
    onClick: () -> Unit,
) {
    val colors = WaqtTheme.colors
    Row(
        Modifier
            .padding(start = 16.dp, end = 16.dp, top = 20.dp)
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .background(colors.primaryContainer, RoundedCornerShape(20.dp))
            .clickable(enabled = status != DetectStatus.DETECTING, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (status == DetectStatus.DETECTING) {
            CircularProgressIndicator(Modifier.size(22.dp), color = colors.primaryText, strokeWidth = 2.dp)
        } else {
            Icon(
                WaqtIcons.MyLocation,
                contentDescription = null,
                tint = colors.primaryText,
                modifier = Modifier.size(22.dp),
            )
        }
        Text(
            stringResource(R.string.city_use_current),
            style = MaterialTheme.typography.titleMedium,
            color = colors.primaryStrongText,
        )
    }
}

@Composable
private fun CityRow(
    city: City,
    formatter: WaqtFormatter,
    onClick: () -> Unit,
) {
    val primary = city.name.forLanguage(formatter.language)
    val secondary =
        when (formatter.language) {
            AppLanguage.ENGLISH -> city.name.bn
            AppLanguage.BANGLA -> city.name.en.takeIf { city.name.bn != null }
        }
    val subtitle =
        listOfNotNull(
            city.region?.forLanguage(formatter.language),
            formatter.countryName(city.countryCode),
        ).joinToString(", ")
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            WaqtIcons.Location,
            contentDescription = null,
            tint = WaqtTheme.colors.iconMuted,
            modifier = Modifier.size(20.dp),
        )
        Column(Modifier.weight(1f)) {
            Text(primary, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (secondary != null) {
            Text(
                secondary,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
