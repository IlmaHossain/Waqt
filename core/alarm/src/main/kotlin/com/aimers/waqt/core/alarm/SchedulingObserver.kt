// Rebooks alarms whenever anything that affects them changes: location, calculation settings,
// reminder rules, or onboarding finishing (FR-ADH-13, FR-ADH-14). Started once from the
// Application; receivers and the daily job cover the times the app isn't running.

package com.aimers.waqt.core.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import com.aimers.waqt.core.domain.repository.AppPreferencesRepository
import com.aimers.waqt.core.domain.repository.CalculationSettingsRepository
import com.aimers.waqt.core.domain.repository.LocationRepository
import com.aimers.waqt.core.domain.repository.ReminderRuleRepository
import com.aimers.waqt.core.domain.usecase.RecordAdhanOutcomeUseCase
import com.aimers.waqt.core.domain.usecase.ScheduleAllRemindersUseCase
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SchedulingObserver
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val locationRepository: LocationRepository,
        private val calculationSettingsRepository: CalculationSettingsRepository,
        private val reminderRuleRepository: ReminderRuleRepository,
        private val appPreferencesRepository: AppPreferencesRepository,
        private val scheduleAll: ScheduleAllRemindersUseCase,
        private val recordOutcome: RecordAdhanOutcomeUseCase,
    ) {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        private var started = false

        /** Starts now, or at the first unlock if the phone was just restarted (storage still encrypted). */
        fun start() {
            if (started) return
            if (!DirectBootStore.isUserUnlocked(context)) {
                ContextCompat.registerReceiver(
                    context,
                    object : BroadcastReceiver() {
                        override fun onReceive(
                            c: Context,
                            intent: Intent,
                        ) {
                            context.unregisterReceiver(this)
                            start()
                        }
                    },
                    IntentFilter(Intent.ACTION_USER_UNLOCKED),
                    ContextCompat.RECEIVER_NOT_EXPORTED,
                )
                return
            }
            startObserving()
        }

        @OptIn(FlowPreview::class)
        private fun startObserving() {
            started = true
            AdhanNotifications.createChannels(context)
            DailyRescheduleWorker.enqueue(context)
            scope.launch {
                // First, log adhans that played before the first unlock (else they'd count as missed).
                DirectBootStore(context).flushPendingOutcomes(recordOutcome)
                combine(
                    locationRepository.currentLocation,
                    calculationSettingsRepository.settings,
                    reminderRuleRepository.rules,
                    appPreferencesRepository.preferences.map { it.onboardingDone }.distinctUntilChanged(),
                ) { location, settings, rules, onboarded -> listOf(location, settings, rules, onboarded) }
                    .distinctUntilChanged()
                    .debounce(DEBOUNCE_MS)
                    .collectLatest { scheduleAll() }
            }
        }

        private companion object {
            const val DEBOUNCE_MS = 300L
        }
    }
