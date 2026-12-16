// Prayer-based day parts for notification text (FR-LANG-03, ticket 17), read from the saved
// location and settings when an alarm fires. Never blocks the adhan: it returns null before
// the first unlock (settings are unreadable then) or if reading takes too long.

package com.aimers.waqt.core.alarm

import android.content.Context
import com.aimers.waqt.core.domain.usecase.GetDayPartUseCase
import com.aimers.waqt.core.domain.usecase.ObserveCalculationSettingsUseCase
import com.aimers.waqt.core.domain.usecase.ObserveLocationUseCase
import com.aimers.waqt.core.ui.DayPartSource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

/** Builds the same [DayPartSource] the app's screens use, outside Compose. */
class NotificationDayParts
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val observeLocation: ObserveLocationUseCase,
        private val observeCalculationSettings: ObserveCalculationSettingsUseCase,
        private val getDayPart: GetDayPartUseCase,
    ) {
        /** `null` before the first unlock, with no saved location, or after [TIMEOUT_MS]. */
        suspend fun load(): DayPartSource? {
            if (!DirectBootStore.isUserUnlocked(context)) return null
            return withTimeoutOrNull(TIMEOUT_MS) {
                val location = observeLocation.location.first() ?: return@withTimeoutOrNull null
                val settings = observeCalculationSettings().first()
                DayPartSource { instant, _ -> getDayPart(instant, location, settings) }
            }
        }

        private companion object {
            const val TIMEOUT_MS = 2_000L
        }
    }
