// Step header shared by steps 2 and 3: back button, progress dots and "2 / 3" counter.
// (Step 1 draws its own version on the dark hero.)

package com.aimers.waqt.feature.onboarding.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aimers.waqt.core.designsystem.component.StepDots
import com.aimers.waqt.core.designsystem.icon.WaqtIcons
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.core.ui.rememberWaqtFormatter
import com.aimers.waqt.feature.onboarding.R

/** @param step 0-based. */
@Composable
fun OnboardingHeader(
    step: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val formatter = rememberWaqtFormatter()
    val stepLabel =
        stringResource(R.string.onboarding_step_a11y, formatter.number(step + 1), formatter.number(TOTAL_STEPS))
    Row(
        modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = 8.dp, end = 20.dp, top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Icon(
                WaqtIcons.Back,
                stringResource(R.string.onboarding_back),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp),
            )
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            StepDots(
                current = step,
                total = TOTAL_STEPS,
                activeColor = MaterialTheme.colorScheme.primary,
                inactiveColor = WaqtTheme.colors.outline,
                modifier = Modifier.semantics { contentDescription = stepLabel },
            )
        }
        Text(
            formatter.digits("${step + 1} / $TOTAL_STEPS"),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.widthIn(min = 48.dp),
        )
    }
}

const val TOTAL_STEPS = 3
