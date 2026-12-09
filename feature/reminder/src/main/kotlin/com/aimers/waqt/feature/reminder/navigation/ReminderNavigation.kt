// Type-safe routes for the reminder editor, sound picker and reminders list. The sound picker
// hands its choice back to the editor through the editor's saved state.

package com.aimers.waqt.feature.reminder.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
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
    composable<ReminderEditorDestination> { entry ->
        val prayer = entry.toRoute<ReminderEditorDestination>().prayer
        ReminderEditorRoute(
            onClose = navController::popBackStack,
            onOpenSoundPicker = { current -> navController.navigate(SoundPickerDestination(prayer, current)) },
        )
    }
    composable<SoundPickerDestination> { entry ->
        val route = entry.toRoute<SoundPickerDestination>()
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
    composable<RemindersDestination> {
        RemindersRoute(
            onBack = navController::popBackStack,
            onEdit = { navController.navigate(ReminderEditorDestination(it)) },
        )
    }
}
