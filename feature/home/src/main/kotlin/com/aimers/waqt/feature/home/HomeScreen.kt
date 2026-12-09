// Stateless Home screen layout (Main.png / HomeBangla.png): hero on top, the "Adhan is off"
// banner when notifications are denied (FR-ADH-16), today's prayers card below. Scrolls, so it still works at 200% font size (NFR-12).

package com.aimers.waqt.feature.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.feature.home.components.NextPrayerHero
import com.aimers.waqt.feature.home.components.NotificationsOffBanner
import com.aimers.waqt.feature.home.components.TodayPrayersCard

@Composable
fun HomeScreen(
    state: HomeUiState,
    notificationsOn: Boolean,
    onAllowNotifications: () -> Unit,
    onOpenLocation: () -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenNotifications: () -> Unit,
    onBellToggle: (Prayer, Boolean) -> Unit,
    onEditReminder: (Prayer) -> Unit,
    onOpenMonthlyTable: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        HomeUiState.Loading ->
            Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        HomeUiState.NoLocation ->
            Box(modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.home_no_location), style = MaterialTheme.typography.bodyLarge)
            }
        is HomeUiState.Ready ->
            Column(
                modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
            ) {
                NextPrayerHero(
                    today = state.today,
                    onOpenLocation = onOpenLocation,
                    onToggleLanguage = onToggleLanguage,
                    onOpenNotifications = onOpenNotifications,
                )
                if (!notificationsOn) {
                    NotificationsOffBanner(
                        onAllowNotifications,
                        Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp),
                    )
                }
                TodayPrayersCard(
                    today = state.today,
                    onBellToggle = onBellToggle,
                    onEditReminder = onEditReminder,
                    onOpenMonthlyTable = onOpenMonthlyTable,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp),
                )
                Spacer(Modifier.height(16.dp))
            }
    }
}
