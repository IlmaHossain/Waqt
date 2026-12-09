// One-line description of a reminder rule's trigger ("At start", "15 min after start",
// "At 4:30 PM", "10 min before end"), used in lists and Settings.

package com.aimers.waqt.feature.reminder

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aimers.waqt.core.domain.model.ReminderRule
import com.aimers.waqt.core.domain.model.ReminderTrigger
import com.aimers.waqt.core.ui.WaqtFormatter

@Composable
fun triggerSummary(
    rule: ReminderRule,
    formatter: WaqtFormatter,
): String =
    when (val t = rule.trigger) {
        ReminderTrigger.AtStart -> stringResource(R.string.summary_at_start)
        is ReminderTrigger.AfterStart -> stringResource(R.string.summary_after_start, formatter.number(t.minutes))
        is ReminderTrigger.ExactTime -> stringResource(R.string.summary_exact, formatter.time(t.time))
        is ReminderTrigger.BeforeEnd -> stringResource(R.string.summary_before_end, formatter.number(t.minutes))
    }
