// Sound picker (SoundPicker.png): five full adhan voices with play/pause previews (FR-ADH-06,
// FR-ADH-08), then short and quiet options, and the note that Fajr uses its Fajr version
// (FR-ADH-07). The choice goes back to the editor's draft, not straight to storage.

package com.aimers.waqt.feature.reminder.sound

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aimers.waqt.core.designsystem.component.RadioIndicator
import com.aimers.waqt.core.designsystem.component.RowDivider
import com.aimers.waqt.core.designsystem.component.SectionLabel
import com.aimers.waqt.core.designsystem.component.WaqtTopBar
import com.aimers.waqt.core.designsystem.icon.WaqtIcons
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.core.domain.model.AdhanSound
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.usecase.PreviewSoundUseCase
import com.aimers.waqt.core.ui.detailRes
import com.aimers.waqt.core.ui.label
import com.aimers.waqt.core.ui.titleRes
import com.aimers.waqt.feature.reminder.R
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class SoundPickerViewModel
    @Inject
    constructor(
        private val preview: PreviewSoundUseCase,
    ) : ViewModel() {
        val previewing: StateFlow<AdhanSound?> = preview.playing

        /** Fajr previews its own version (FR-ADH-07, FR-ADH-08). */
        fun togglePreview(
            sound: AdhanSound,
            prayer: Prayer,
        ) = if (previewing.value == sound) preview.stop() else preview.play(sound, fajrVersion = prayer == Prayer.FAJR)

        fun stopPreview() = preview.stop()

        override fun onCleared() = preview.stop()
    }

@Composable
fun SoundPickerRoute(
    prayer: Prayer,
    current: AdhanSound,
    onPick: (AdhanSound) -> Unit,
    onBack: () -> Unit,
    viewModel: SoundPickerViewModel = hiltViewModel(),
) {
    val previewing by viewModel.previewing.collectAsStateWithLifecycle()
    DisposableEffect(Unit) { onDispose { viewModel.stopPreview() } }
    SoundPickerScreen(
        prayer = prayer,
        current = current,
        previewing = previewing,
        onPick = onPick,
        onTogglePreview = { viewModel.togglePreview(it, prayer) },
        onBack = onBack,
    )
}

@Composable
fun SoundPickerScreen(
    prayer: Prayer,
    current: AdhanSound,
    previewing: AdhanSound?,
    onPick: (AdhanSound) -> Unit,
    onTogglePreview: (AdhanSound) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = WaqtTheme.colors
    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        WaqtTopBar(stringResource(R.string.sound_title, prayer.label()), onBack, stringResource(R.string.reminder_back))
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            SectionLabel(
                stringResource(R.string.sound_section_full),
                Modifier.padding(start = 4.dp, top = 12.dp, bottom = 8.dp),
            )
            SoundGroup(AdhanSound.recordedAdhans, current, previewing, onPick, onTogglePreview, withPreview = true)
            SectionLabel(
                stringResource(R.string.sound_section_short),
                Modifier.padding(start = 4.dp, top = 20.dp, bottom = 8.dp),
            )
            SoundGroup(
                AdhanSound.entries.filterNot {
                    it.isFullAdhan
                },
                current,
                previewing,
                onPick,
                onTogglePreview,
                withPreview = false,
            )
            Row(
                Modifier
                    .padding(top = 20.dp, bottom = 12.dp)
                    .fillMaxWidth()
                    .background(colors.warningContainer, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    WaqtIcons.Warning,
                    contentDescription = null,
                    tint = colors.onAccentContainer,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    stringResource(R.string.sound_fajr_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onWarningContainer,
                )
            }
            // Attribution required by the Fajr recording's CC BY 3.0 licence.
            Text(
                stringResource(R.string.sound_credits),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 24.dp),
            )
        }
    }
}

@Composable
private fun SoundGroup(
    sounds: List<AdhanSound>,
    current: AdhanSound,
    previewing: AdhanSound?,
    onPick: (AdhanSound) -> Unit,
    onPreview: (AdhanSound) -> Unit,
    withPreview: Boolean,
) {
    val colors = WaqtTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(22.dp))
            .selectableGroup(),
    ) {
        sounds.forEachIndexed { index, sound ->
            val selected = sound == current
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .background(if (selected) colors.selectedContainer else Color.Transparent)
                    .padding(start = 16.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .selectable(selected, role = Role.RadioButton) { onPick(sound) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    RadioIndicator(selected)
                    Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                        Text(
                            stringResource(sound.titleRes()),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (withPreview) {
                            Text(
                                stringResource(sound.detailRes()),
                                style =
                                    MaterialTheme.typography.labelSmall.copy(
                                        fontSize = MaterialTheme.typography.labelMedium.fontSize,
                                    ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (!withPreview) {
                        Text(
                            stringResource(sound.detailRes()),
                            style =
                                MaterialTheme.typography.labelSmall.copy(
                                    fontSize = MaterialTheme.typography.labelMedium.fontSize,
                                ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (withPreview) {
                    val playing = previewing == sound
                    val name = stringResource(sound.titleRes())
                    IconButton(onClick = { onPreview(sound) }, modifier = Modifier.size(48.dp)) {
                        Box(
                            Modifier
                                .size(
                                    40.dp,
                                ).background(
                                    if (playing) MaterialTheme.colorScheme.primary else colors.surfaceVariant,
                                    CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                if (playing) PauseIcon else PlayIcon,
                                contentDescription =
                                    stringResource(
                                        if (playing) R.string.sound_stop_preview else R.string.sound_play_preview,
                                        name,
                                    ),
                                tint = if (playing) MaterialTheme.colorScheme.onPrimary else colors.primaryText,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
            if (index != sounds.lastIndex) RowDivider()
        }
    }
}

private val PlayIcon: ImageVector by lazy { filledIcon("play", "M7 4.5v15l12-7.5z") }
private val PauseIcon: ImageVector by lazy { filledIcon("pause", "M6 4h4v16H6zM14 4h4v16h-4z") }

private fun filledIcon(
    name: String,
    d: String,
) = ImageVector
    .Builder(name, 24.dp, 24.dp, 24f, 24f)
    .apply {
        addPath(PathParser().parsePathString(d).toNodes(), fill = SolidColor(Color.Black))
    }.build()
