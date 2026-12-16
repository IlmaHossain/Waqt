// Type-safe routes for the reminder editor, sound picker and reminders list. The sound picker
// hands its choice back to the editor through the editor's saved state.

package com.aimers.waqt.feature.reminder.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.toRoute
import com.aimers.waqt.core.domain.model.AdhanSound
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.feature.reminder.editor.ReminderEditorRoute
import com.aimers.waqt.feature.reminder.editor.ReminderEditorViewModel
import com.aimers.waqt.feature.reminder.list.RemindersRoute
import com.aimers.waqt.feature.reminder.sound.SoundPickerRoute
import kotlinx.serialization.Serializable

@Serializable data class ReminderEditorDestination(
    val prayer: Prayer,
)

@Serializable data class SoundPickerDestination(
    val prayer: Prayer,
    val current: String,
)

@Serializable data object RemindersDestination

fun NavGraphBuilder.reminderScreens(navController: NavController) {
    // A dialog destination keeps the opening screen (Home or the reminders list) drawn behind
    // the editor's bottom sheet; the sheet itself brings the scrim, handle and swipe-to-close.
    dialog<ReminderEditorDestination>(
        dialogProperties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) { entry ->
        val prayer = entry.toRoute<ReminderEditorDestination>().prayer
        // The picker writes to this entry's own saved state; hand it to the editor from here, because
        // the ViewModel's injected SavedStateHandle is not guaranteed to be the same instance.
        val picked by entry.savedStateHandle
            .getStateFlow<String?>(ReminderEditorViewModel.KEY_PICKED_SOUND, null)
            .collectAsStateWithLifecycle()
        ReminderEditorRoute(
            pickedSound = picked,
            onPickedSoundConsumed = { entry.savedStateHandle.remove<String>(ReminderEditorViewModel.KEY_PICKED_SOUND) },
            onClose = navController::popBackStack,
            onOpenSoundPicker = { current -> navController.navigate(SoundPickerDestination(prayer, current)) },
        )
    }
    // Also a (full-screen) dialog: navigating from a dialog to a normal destination would pop the
    // editor's dialog and lose its unsaved draft. Dialogs stack, so Back returns to the sheet.
    dialog<SoundPickerDestination>(
        dialogProperties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) { entry ->
        val route = entry.toRoute<SoundPickerDestination>()
        // Draw edge to edge over the editor, with the app background behind the picker.
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            SoundPickerRoute(
                prayer = route.prayer,
                current = AdhanSound.entries.firstOrNull { it.name == route.current } ?: AdhanSound.MAKKAH,
                onPick = { sound ->
                    navController.previousBackStackEntry?.savedStateHandle?.set(
                        ReminderEditorViewModel.KEY_PICKED_SOUND,
                        sound.name,
                    )
                    navController.popBackStack()
                },
                onBack = navController::popBackStack,
            )
        }
    }
    composable<RemindersDestination> {
        RemindersRoute(
            onBack = navController::popBackStack,
            onEdit = { navController.navigate(ReminderEditorDestination(it)) },
        )
    }
}
