// Stateful entry point for Home: collects the ViewModel's state, re-checks the notification
// permission on every resume, and asks for it from the "Adhan is off" banner (FR-ADH-16, AT-12):
// the system dialog when Android still allows it, otherwise the app's notification settings.

package com.aimers.waqt.feature.home

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.ui.SystemSettingsIntents

@Composable
fun HomeRoute(
    onOpenLocation: () -> Unit,
    onOpenNotifications: () -> Unit,
    onEditReminder: (Prayer) -> Unit,
    onOpenMonthlyTable: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val notificationsOn by viewModel.notificationsOn.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshPermissions()
        onPauseOrDispose { }
    }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            // Denied again (or "don't ask again"): the dialog won't show, so open settings instead.
            if (!granted) SystemSettingsIntents.openNotificationSettings(context)
            viewModel.refreshPermissions()
        }
    HomeScreen(
        state = state,
        notificationsOn = notificationsOn,
        onAllowNotifications = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                SystemSettingsIntents.openNotificationSettings(context)
            }
        },
        onOpenLocation = onOpenLocation,
        onToggleLanguage = viewModel::onToggleLanguage,
        onOpenNotifications = onOpenNotifications,
        onBellToggle = viewModel::onBellToggle,
        onEditReminder = onEditReminder,
        onOpenMonthlyTable = onOpenMonthlyTable,
        modifier = modifier,
    )
}
