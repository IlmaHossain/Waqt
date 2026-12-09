// City search ViewModel: debounced offline search as the user types (NFR-07: ≤ 150 ms per
// query), choosing a result (FR-LOC-02) or the device location (FR-LOC-01), then saving it.

package com.aimers.waqt.feature.settings.city

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aimers.waqt.core.domain.model.City
import com.aimers.waqt.core.domain.model.LocationMode
import com.aimers.waqt.core.domain.usecase.DetectCurrentLocationUseCase
import com.aimers.waqt.core.domain.usecase.DetectLocationResult
import com.aimers.waqt.core.domain.usecase.SearchCitiesUseCase
import com.aimers.waqt.core.domain.usecase.SetLocationUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class DetectStatus { IDLE, DETECTING, NO_PERMISSION, UNAVAILABLE }

data class CitySearchUiState(
    val query: String = "",
    val results: List<City> = emptyList(),
    val detectStatus: DetectStatus = DetectStatus.IDLE,
)

@OptIn(FlowPreview::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class CitySearchViewModel
    @Inject
    constructor(
        private val searchCities: SearchCitiesUseCase,
        private val setLocation: SetLocationUseCase,
        private val detectCurrentLocation: DetectCurrentLocationUseCase,
    ) : ViewModel() {
        private val query = MutableStateFlow("")
        private val detectStatus = MutableStateFlow(DetectStatus.IDLE)
        private val done = Channel<Unit>(Channel.BUFFERED)

        /** Emits once a location has been saved; the screen then leaves. */
        val locationChosen: Flow<Unit> = done.receiveAsFlow()

        private val results: Flow<List<City>> = query.debounce(DEBOUNCE_MS).mapLatest { searchCities(it) }

        val uiState: StateFlow<CitySearchUiState> =
            combine(query.asStateFlow(), results, detectStatus) { q, r, d ->
                CitySearchUiState(q, if (q.isBlank()) emptyList() else r, d)
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CitySearchUiState())

        fun onQueryChange(value: String) {
            query.value = value
        }

        fun onCityChosen(city: City) {
            viewModelScope.launch {
                setLocation(city.toGeoLocation(), LocationMode.MANUAL)
                done.send(Unit)
            }
        }

        fun onLocationPermissionResult(granted: Boolean) {
            if (granted) detect() else detectStatus.value = DetectStatus.NO_PERMISSION
        }

        private fun detect() {
            detectStatus.value = DetectStatus.DETECTING
            viewModelScope.launch {
                when (val result = detectCurrentLocation()) {
                    is DetectLocationResult.Found -> {
                        setLocation(result.location, LocationMode.GPS)
                        detectStatus.value = DetectStatus.IDLE
                        done.send(Unit)
                    }
                    DetectLocationResult.NoPermission -> detectStatus.value = DetectStatus.NO_PERMISSION
                    DetectLocationResult.Unavailable -> detectStatus.value = DetectStatus.UNAVAILABLE
                }
            }
        }

        private companion object {
            const val DEBOUNCE_MS = 150L
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
