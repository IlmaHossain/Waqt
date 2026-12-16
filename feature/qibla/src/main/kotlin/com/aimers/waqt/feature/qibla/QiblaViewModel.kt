// Qibla screen state: direction and distance from the current location, the smoothed true
// heading while the screen is visible, alignment with hysteresis, and a one-off event for the
// haptic tick when the phone comes into line (FR-QIB-01…05).

package com.aimers.waqt.feature.qibla

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aimers.waqt.core.domain.calculation.Alignment
import com.aimers.waqt.core.domain.calculation.AlignmentTracker
import com.aimers.waqt.core.domain.model.CompassHeading
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.QiblaDirection
import com.aimers.waqt.core.domain.usecase.GetQiblaDirectionUseCase
import com.aimers.waqt.core.domain.usecase.ObserveCompassUseCase
import com.aimers.waqt.core.domain.usecase.ObserveLocationUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class QiblaUiState(
    val location: GeoLocation? = null,
    val direction: QiblaDirection? = null,
    val compassAvailable: Boolean = true,
    val heading: CompassHeading? = null,
    val aligned: Boolean = false,
    /** Within ±10° at medium or high compass accuracy, but not [aligned] (FR-QIB-03, D7). */
    val roughly: Boolean = false,
)

@HiltViewModel
class QiblaViewModel
    @Inject
    constructor(
        observeLocation: ObserveLocationUseCase,
        private val getQiblaDirection: GetQiblaDirectionUseCase,
        private val observeCompass: ObserveCompassUseCase,
    ) : ViewModel() {
        private val tracker = AlignmentTracker()
        private val haptics = Channel<Unit>(Channel.CONFLATED)

        /** Fires when the phone comes into line with the Qibla (FR-QIB-03). */
        val alignedEvents: Flow<Unit> = haptics.receiveAsFlow()

        @OptIn(ExperimentalCoroutinesApi::class)
        val uiState: StateFlow<QiblaUiState> =
            observeLocation.location
                .flatMapLatest { location ->
                    if (location == null) return@flatMapLatest flowOf(QiblaUiState())
                    val direction = getQiblaDirection(location)
                    val base = QiblaUiState(location, direction, compassAvailable = observeCompass.isAvailable())
                    if (!base.compassAvailable) return@flatMapLatest flowOf(base)
                    observeCompass(location)
                        .map { heading ->
                            val bearing = direction.bearingDegrees?.toFloat()
                            if (bearing != null &&
                                tracker.update(heading.trueDegrees, bearing, heading.accuracy) &&
                                tracker.aligned
                            ) {
                                haptics.trySend(Unit)
                            }
                            base.copy(
                                heading = heading,
                                aligned = tracker.aligned,
                                roughly = tracker.alignment == Alignment.ROUGHLY,
                            )
                        }.onStart { emit(base) }
                }
                // The sensor stops a second after the screen is no longer visible (NFR-09).
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), QiblaUiState())

        private companion object {
            const val STOP_TIMEOUT_MS = 1_000L
        }
    }
