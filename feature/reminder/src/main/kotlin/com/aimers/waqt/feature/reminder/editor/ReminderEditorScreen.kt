// Reminder editor (Reminder.png, UC-02), shown as a modal bottom sheet over the screen that
// opened it: on/off switch, today's window bar with the reminder marker (FR-ADH-03) and makruh
// band (FR-PT-09), four trigger modes (FR-ADH-02), the time wheel or minutes stepper, sound,
// early heads-up (FR-ADH-05) and the clamp note/warning (FR-ADH-04). Unsaved edits ask before
// the sheet is swiped away.

package com.aimers.waqt.feature.reminder.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aimers.waqt.core.designsystem.component.PrimaryButton
import com.aimers.waqt.core.designsystem.component.RowDivider
import com.aimers.waqt.core.designsystem.component.WaqtSegmentedControl
import com.aimers.waqt.core.designsystem.icon.WaqtIcons
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.core.domain.model.ReminderRule
import com.aimers.waqt.core.domain.model.ReminderTrigger
import com.aimers.waqt.core.ui.WaqtFormatter
import com.aimers.waqt.core.ui.label
import com.aimers.waqt.core.ui.rememberWaqtFormatter
import com.aimers.waqt.core.ui.summary
import com.aimers.waqt.core.ui.titleRes
import com.aimers.waqt.feature.reminder.R
import com.aimers.waqt.feature.reminder.components.MinutesStepper
import com.aimers.waqt.feature.reminder.components.SoundIcon
import kotlinx.coroutines.launch
import java.time.Duration

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderEditorRoute(
    onClose: () -> Unit,
    onOpenSoundPicker: (current: String) -> Unit,
    pickedSound: String? = null,
    onPickedSoundConsumed: () -> Unit = {},
    viewModel: ReminderEditorViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val closeLabel = stringResource(R.string.editor_close_sheet)
    LaunchedEffect(pickedSound) {
        pickedSound?.let {
            viewModel.onSoundPicked(it)
            onPickedSoundConsumed()
        }
    }
    val sheetState =
        rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
            // A swipe or scrim tap with unsaved edits asks first instead of closing.
            confirmValueChange = { target ->
                if (target == SheetValue.Hidden && state.hasUnsavedChanges) {
                    viewModel.requestDiscard()
                    false
                } else {
                    true
                }
            },
        )
    val scope = rememberCoroutineScope()
    val close: () -> Unit = {
        scope.launch { sheetState.hide() }.invokeOnCompletion { onClose() }
    }
    LaunchedEffect(viewModel) { viewModel.savedEvents.collect { close() } }
    val askDiscard by viewModel.askDiscard.collectAsStateWithLifecycle()
    if (askDiscard) {
        AlertDialog(
            onDismissRequest = viewModel::keepEditing,
            title = { Text(stringResource(R.string.editor_discard_title)) },
            text = { Text(stringResource(R.string.editor_discard_body)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.keepEditing()
                    onClose()
                }) { Text(stringResource(R.string.editor_discard_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = viewModel::keepEditing) { Text(stringResource(R.string.editor_discard_keep)) }
            },
        )
    }
    // The nav dialog window must not dim too; the sheet draws its own scrim.
    (LocalView.current.parent as? DialogWindowProvider)?.window?.let { window ->
        SideEffect { window.setDimAmount(0f) }
    }
    val closeOrAsk: () -> Unit = { if (state.hasUnsavedChanges) viewModel.requestDiscard() else close() }
    ModalBottomSheet(
        // Back (and anything else that hides the sheet) lands here: with unsaved edits the sheet
        // comes back up and asks first, so a change is never lost silently.
        onDismissRequest = {
            if (state.hasUnsavedChanges) {
                viewModel.requestDiscard()
                scope.launch { sheetState.show() }
            } else {
                onClose()
            }
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                modifier =
                    Modifier.semantics {
                        contentDescription = closeLabel
                        onClick(closeLabel) {
                            closeOrAsk()
                            true
                        }
                    },
            )
        },
    ) {
        ReminderEditorScreen(
            state = state,
            onClose = { if (state.hasUnsavedChanges) viewModel.requestDiscard() else close() },
            onEnabled = viewModel::setEnabled,
            onMode = viewModel::setMode,
            onMinutes = viewModel::setMinutes,
            onExactTime = { viewModel.setExactTime(it) },
            onOpenSoundPicker = { state.rule?.let { onOpenSoundPicker(it.sound.name) } },
            onHeadsUp = viewModel::setHeadsUp,
            onHeadsUpMinutes = viewModel::changeHeadsUpMinutes,
            onSave = viewModel::save,
        )
    }
}

@Composable
fun ReminderEditorScreen(
    state: ReminderEditorUiState,
    onClose: () -> Unit,
    onEnabled: (Boolean) -> Unit,
    onMode: (TriggerMode) -> Unit,
    onMinutes: (Int) -> Unit,
    onExactTime: (java.time.LocalTime) -> Unit,
    onOpenSoundPicker: () -> Unit,
    onHeadsUp: (Boolean) -> Unit,
    onHeadsUpMinutes: (Int) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val formatter = rememberWaqtFormatter()
    val colors = WaqtTheme.colors
    val rule = state.rule
    val window = state.window
    val times = state.times
    val name = state.prayer.label()
    Column(modifier) {
        Column(
            Modifier
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
        ) {
            Column(
                Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(
                                R.string.editor_title,
                                name,
                            ),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier =
                                Modifier
                                    .semantics {
                                        heading()
                                    },
                        )
                        if (window != null && times != null) {
                            Text(
                                stringResource(
                                    R.string.editor_window,
                                    formatter.time(window.start, times.zoneId),
                                    formatter.time(window.end, times.zoneId),
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Switch(
                        checked = rule?.enabled == true,
                        onCheckedChange = onEnabled,
                        colors = switchColors(),
                    )
                }
                if (rule != null && window != null && times != null) {
                    WindowBar(state, formatter)
                    if (state.remindsInDislikedTime) {
                        Text(
                            stringResource(R.string.editor_in_makruh_time),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onWarningContainer,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .background(colors.warningContainer, RoundedCornerShape(12.dp))
                                    .padding(12.dp),
                        )
                    }
                    Column {
                        Text(
                            stringResource(R.string.editor_when),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                        WaqtSegmentedControl(
                            options =
                                listOf(
                                    stringResource(R.string.editor_mode_at_start),
                                    stringResource(R.string.editor_mode_after_start),
                                    stringResource(R.string.editor_mode_exact),
                                    stringResource(R.string.editor_mode_before_end),
                                ),
                            selectedIndex = state.mode.ordinal,
                            onSelect = { onMode(TriggerMode.entries[it]) },
                            groupLabel = stringResource(R.string.editor_when),
                            optionStyles = List(4) { MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.sp) },
                        )
                    }
                    TriggerDetail(state, formatter, onMinutes, onExactTime)
                    Column {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clickable(role = Role.Button, onClick = onOpenSoundPicker),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SoundIcon(colors.primaryContainer, colors.primaryText, WaqtIcons.Bell)
                            Column(Modifier.weight(1f)) {
                                Text(
                                    stringResource(R.string.editor_sound),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    stringResource(
                                        if (rule.sound.isFullAdhan) {
                                            R.string.editor_sound_full
                                        } else {
                                            R.string.editor_sound_short
                                        },
                                        stringResource(rule.sound.titleRes()),
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(
                                WaqtIcons.Chevron,
                                contentDescription = null,
                                tint = colors.iconMuted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        RowDivider(Modifier.padding(start = 48.dp))
                        HeadsUpRow(rule, name, formatter, onHeadsUp, onHeadsUpMinutes)
                    }
                    ClampNote(state, formatter)
                }
            }
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = onClose,
                    modifier = Modifier.weight(0.42f).heightIn(min = 56.dp),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, colors.outline),
                ) {
                    Text(
                        stringResource(R.string.editor_cancel),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                PrimaryButton(
                    stringResource(R.string.editor_save),
                    onSave,
                    Modifier.weight(0.58f),
                    enabled =
                        rule != null,
                )
            }
        }
    }
}

@Composable
private fun switchColors() =
    SwitchDefaults.colors(
        checkedTrackColor = MaterialTheme.colorScheme.primary,
        uncheckedTrackColor = MaterialTheme.colorScheme.surface,
        uncheckedBorderColor = WaqtTheme.colors.disabled,
        uncheckedThumbColor = WaqtTheme.colors.disabled,
    )

/** Start → reminder → end bar (FR-ADH-03). */
@Composable
private fun WindowBar(
    state: ReminderEditorUiState,
    formatter: WaqtFormatter,
) {
    val window = state.window ?: return
    val zone = state.times?.zoneId ?: return
    val colors = WaqtTheme.colors
    val at = state.resolved?.triggerAt ?: window.start
    val fraction =
        (
            Duration
                .between(
                    window.start,
                    at,
                ).seconds
                .toFloat() / window.duration.seconds.coerceAtLeast(1)
        ).coerceIn(0f, 1f)
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background, RoundedCornerShape(16.dp))
            .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 12.dp),
    ) {
        val marker = colors.accent
        val track = colors.navIndicator
        val fill = MaterialTheme.colorScheme.primary
        val ring = MaterialTheme.colorScheme.surface
        val disliked = state.virtue?.dislikedFrom
        val dislikedFraction =
            disliked?.let {
                (Duration.between(window.start, it.at).seconds.toFloat() / window.duration.seconds.coerceAtLeast(1))
                    .coerceIn(0f, 1f)
            }
        val band = colors.accent.copy(alpha = 0.45f)
        Canvas(Modifier.fillMaxWidth().height(20.dp)) {
            val y = size.height / 2
            val stroke = 8.dp.toPx()
            drawLine(track, Offset(stroke / 2, y), Offset(size.width - stroke / 2, y), stroke, StrokeCap.Round)
            // The makruh / excuse-only part of the window (FR-PT-09).
            dislikedFraction?.let { f ->
                val x0 = stroke / 2 + (size.width - stroke) * f
                drawLine(band, Offset(x0, y), Offset(size.width - stroke / 2, y), stroke, StrokeCap.Round)
            }
            val x = stroke / 2 + (size.width - stroke) * fraction
            drawLine(fill, Offset(stroke / 2, y), Offset(x, y), stroke, StrokeCap.Round)
            drawCircle(ring, 10.dp.toPx(), Offset(x, y))
            drawCircle(marker, 7.dp.toPx(), Offset(x, y))
        }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            val small = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Normal)
            Text(
                stringResource(R.string.editor_starts, formatter.time(window.start, zone)),
                style = small,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.rule?.enabled == true) {
                Text(
                    stringResource(R.string.editor_remind, formatter.time(at, zone)),
                    style = small.copy(fontWeight = FontWeight.Bold),
                    color = colors.onAccentContainer,
                    textAlign = TextAlign.Center,
                )
            }
            Text(
                stringResource(R.string.editor_ends, formatter.time(window.end, zone)),
                style = small,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        state.virtue?.summary(formatter, zone)?.let { line ->
            Text(
                line,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Normal),
                color = colors.onAccentContainer,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

@Composable
private fun TriggerDetail(
    state: ReminderEditorUiState,
    formatter: WaqtFormatter,
    onMinutes: (Int) -> Unit,
    onExactTime: (java.time.LocalTime) -> Unit,
) {
    val rule = state.rule ?: return
    val window = state.window ?: return
    val zone = state.times?.zoneId ?: return
    when (val trigger = rule.trigger) {
        ReminderTrigger.AtStart -> Unit
        is ReminderTrigger.AfterStart ->
            MinutesStepper(
                label = stringResource(R.string.editor_minutes_after),
                minutes = trigger.minutes,
                max = state.maxMinutes,
                formatter = formatter,
                onChange = onMinutes,
            )
        is ReminderTrigger.BeforeEnd ->
            MinutesStepper(
                label = stringResource(R.string.editor_minutes_before),
                minutes = trigger.minutes,
                max = state.maxMinutes,
                formatter = formatter,
                onChange = onMinutes,
            )
        is ReminderTrigger.ExactTime -> {
            // Every whole minute from the start to one minute before the end (FR-ADH-04 bound).
            val first =
                window.start
                    .plusSeconds(
                        59,
                    ).let { it.minusSeconds(it.epochSecond % 60).minusNanos(it.nano.toLong()) }
            val count = ((window.end.epochSecond - 60 - first.epochSecond) / 60 + 1).toInt().coerceAtLeast(1)
            val choices = remember(first, count) { List(count) { first.plusSeconds(it * 60L) } }
            val resolved = state.resolved?.triggerAt ?: first
            val selected = choices.indexOfFirst { !it.isBefore(resolved) }.let { if (it < 0) choices.lastIndex else it }
            TimeWheel(
                times = choices,
                selected = selected,
                zone = zone,
                formatter = formatter,
                label = stringResource(R.string.editor_wheel_label),
                earlierLabel = stringResource(R.string.editor_wheel_earlier),
                laterLabel = stringResource(R.string.editor_wheel_later),
                onSelect = { index -> onExactTime(choices[index].atZone(zone).toLocalTime()) },
            )
        }
    }
}

@Composable
private fun HeadsUpRow(
    rule: ReminderRule,
    prayerName: String,
    formatter: WaqtFormatter,
    onHeadsUp: (Boolean) -> Unit,
    onHeadsUpMinutes: (Int) -> Unit,
) {
    val colors = WaqtTheme.colors
    val minutes = rule.preReminderMinutes
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .toggleable(value = minutes != null, role = Role.Switch, onValueChange = onHeadsUp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SoundIcon(colors.accentContainer, colors.onAccentContainer, WaqtIcons.Clock)
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.editor_heads_up),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    stringResource(
                        R.string.editor_heads_up_detail,
                        formatter.number(minutes ?: DEFAULT_HEADS_UP),
                        prayerName,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = minutes != null, onCheckedChange = null, colors = switchColors())
        }
        if (minutes != null) {
            MinutesStepper(
                label = stringResource(R.string.editor_heads_up_minutes),
                minutes = minutes,
                max = ReminderRule.PRE_REMINDER_RANGE.last,
                min = ReminderRule.PRE_REMINDER_RANGE.first,
                step = 5,
                formatter = formatter,
                onChange = { onHeadsUpMinutes(it - minutes) },
                modifier = Modifier.padding(start = 48.dp, bottom = 8.dp),
            )
        }
    }
}

/** Explains the clamp for exact times, and warns when it applies today (FR-ADH-04, AT-03). */
@Composable
private fun ClampNote(
    state: ReminderEditorUiState,
    formatter: WaqtFormatter,
) {
    val rule = state.rule ?: return
    val zone = state.times?.zoneId ?: return
    val resolved = state.resolved
    val text =
        when {
            resolved?.wasClamped == true ->
                stringResource(
                    R.string.editor_clamped_today,
                    formatter.time(resolved.triggerAt, zone),
                )
            rule.trigger is ReminderTrigger.ExactTime ->
                stringResource(
                    R.string.editor_clamp_info,
                    state.prayer.label(),
                    formatter.time((rule.trigger as ReminderTrigger.ExactTime).time),
                )
            else -> return
        }
    val colors = WaqtTheme.colors
    Row(
        Modifier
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
        Text(text, style = MaterialTheme.typography.bodyMedium, color = colors.onWarningContainer)
    }
}

private const val DEFAULT_HEADS_UP = 10
