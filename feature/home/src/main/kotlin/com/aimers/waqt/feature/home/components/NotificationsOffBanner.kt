// Persistent "Adhan is off — tap to allow" banner shown while notifications are denied
// (FR-ADH-16, AT-12). Tapping asks for the permission or opens the notification settings.

package com.aimers.waqt.feature.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.aimers.waqt.core.designsystem.icon.WaqtIcons
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.feature.home.R

@Composable
fun NotificationsOffBanner(
    onAllow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = WaqtTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .background(colors.warningContainer, RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onAllow)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            WaqtIcons.BellOff,
            contentDescription = null,
            tint = colors.onAccentContainer,
            modifier = Modifier.size(20.dp),
        )
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.home_adhan_off),
                style = MaterialTheme.typography.titleSmall,
                color = colors.onWarningContainer,
            )
            Text(
                stringResource(R.string.home_adhan_off_detail),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onWarningContainer,
            )
        }
    }
}
