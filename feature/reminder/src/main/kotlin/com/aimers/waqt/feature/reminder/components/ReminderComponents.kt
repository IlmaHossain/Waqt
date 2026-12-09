// Small pieces shared by the reminder screens: the tinted icon tile and a minutes stepper
// (bounded so a reminder can't leave its window, SRS §6).

package com.aimers.waqt.feature.reminder.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aimers.waqt.core.designsystem.icon.WaqtIcons
import com.aimers.waqt.core.ui.WaqtFormatter
import com.aimers.waqt.feature.reminder.R

@Composable
fun SoundIcon(
    background: Color,
    tint: Color,
    icon: ImageVector,
) {
    Box(Modifier.size(36.dp).background(background, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
    }
}

@Composable
fun MinutesStepper(
    label: String,
    minutes: Int,
    max: Int,
    formatter: WaqtFormatter,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    min: Int = 0,
    step: Int = 5,
) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .background(MaterialTheme.colorScheme.background, RoundedCornerShape(16.dp)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f).padding(start = 16.dp),
        )
        OutlinedIconButton(
            onClick = { onChange((minutes - step).coerceAtLeast(min)) },
            enabled = minutes > min,
            modifier = Modifier.size(48.dp),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Icon(
                WaqtIcons.Minus,
                contentDescription = stringResource(R.string.editor_minutes_less),
                modifier = Modifier.size(18.dp),
            )
        }
        Text(
            stringResource(R.string.editor_minutes_value, formatter.number(minutes)),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 64.dp).semantics { liveRegion = LiveRegionMode.Polite },
        )
        OutlinedIconButton(
            onClick = { onChange((minutes + step).coerceAtMost(max)) },
            enabled = minutes < max,
            modifier = Modifier.size(48.dp),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Icon(
                WaqtIcons.Plus,
                contentDescription = stringResource(R.string.editor_minutes_more),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
