// Repository interfaces (ports) the domain needs: settings, current location and
// reminder rules. The data layer implements them; the domain never knows how data is
// stored.

package com.aimers.waqt.core.domain.repository

import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.ReminderRule
import kotlinx.coroutines.flow.Flow

// Ports implemented by the data layer (:core:datastore, :core:database, :core:location) and bound with Hilt.

interface CalculationSettingsRepository {
    val settings: Flow<CalculationSettings>

    suspend fun update(transform: (CalculationSettings) -> CalculationSettings)
}

interface LocationRepository {
    /** The location used for prayer times, or `null` before onboarding picks one. */
    val currentLocation: Flow<GeoLocation?>
}

interface ReminderRuleRepository {
    /** One rule per prayer (FR-ADH-01). */
    val rules: Flow<List<ReminderRule>>

    suspend fun save(rule: ReminderRule)
}
