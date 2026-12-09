// Permission explainers after setup (FR-ONB-05): notifications (PermNotifications.png) and
// exact alarms (PermExactAlarm.png), each with a "Not now" / "Skip" option. Denying them still
// works: Home shows a banner and alarms are booked inexactly (FR-ADH-16).

package com.aimers.waqt.feature.onboarding

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aimers.waqt.core.designsystem.component.PrimaryButton
import com.aimers.waqt.core.designsystem.component.SectionLabel
import com.aimers.waqt.core.designsystem.icon.WaqtIcons
import com.aimers.waqt.core.designsystem.theme.WaqtExtraShapes
import com.aimers.waqt.core.designsystem.theme.WaqtTheme

@Composable
fun NotificationPermissionScreen(
    onAllow: () -> Unit,
    onNotNow: () -> Unit,
) {
    val colors = WaqtTheme.colors
    PermissionLayout(
        hero = {
            Row(
                Modifier
                    .padding(horizontal = 24.dp)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(24.dp))
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    Modifier.size(40.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        WaqtIcons.Crescent,
                        contentDescription = null,
                        tint = colors.accentOnDark,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.perm_sample_app),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        stringResource(R.string.perm_sample_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        stringResource(R.string.perm_sample_text),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        title = stringResource(R.string.perm_notifications_title),
        body = stringResource(R.string.perm_notifications_body),
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 20.dp)) {
                Bullet(
                    WaqtIcons.Bell,
                    colors.primaryContainer,
                    colors.primaryText,
                    stringResource(R.string.perm_notifications_point_adhan),
                )
                Bullet(
                    WaqtIcons.Clock,
                    colors.accentContainer,
                    colors.onAccentContainer,
                    stringResource(R.string.perm_notifications_point_reminders),
                )
                Bullet(
                    WaqtIcons.Close,
                    colors.surfaceVariant,
                    colors.iconMuted,
                    stringResource(R.string.perm_notifications_point_no_ads),
                )
            }
        },
        primary = stringResource(R.string.perm_notifications_allow),
        onPrimary = onAllow,
        secondary = stringResource(R.string.perm_not_now),
        onSecondary = onNotNow,
    )
}

@Composable
fun ExactAlarmPermissionScreen(
    onOpenSettings: () -> Unit,
    onSkip: () -> Unit,
) {
    val colors = WaqtTheme.colors
    PermissionLayout(
        hero = {
            Box(
                Modifier.size(136.dp).background(colors.accentOnDark.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    WaqtIcons.Alarm,
                    contentDescription = null,
                    tint = colors.accentOnDark,
                    modifier = Modifier.size(64.dp),
                )
            }
        },
        title = stringResource(R.string.perm_exact_title),
        body = stringResource(R.string.perm_exact_body),
        content = {
            Column(
                Modifier
                    .padding(top = 20.dp)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(24.dp))
                    .padding(16.dp),
            ) {
                SectionLabel(stringResource(R.string.perm_exact_next_screen), Modifier.padding(bottom = 12.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(
                            MaterialTheme.colorScheme.background,
                            RoundedCornerShape(16.dp),
                        ).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.perm_exact_setting_name),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(checked = true, onCheckedChange = null)
                }
                Text(
                    stringResource(R.string.perm_exact_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        },
        primary = stringResource(R.string.perm_exact_open),
        onPrimary = onOpenSettings,
        secondary = stringResource(R.string.perm_exact_skip),
        onSecondary = onSkip,
    )
}

@Composable
private fun PermissionLayout(
    hero: @Composable () -> Unit,
    title: String,
    body: String,
    content: @Composable () -> Unit,
    primary: String,
    onPrimary: () -> Unit,
    secondary: String,
    onSecondary: () -> Unit,
) {
    val colors = WaqtTheme.colors
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 300.dp)
                    .background(colors.hero, WaqtExtraShapes.heroBottom),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.matchParentSize()) {
                    val c = Offset(size.width / 2, size.height * 0.5f)
                    val ring = Color.White.copy(alpha = 0.07f)
                    listOf(0.38f, 0.52f).forEach { drawCircle(ring, size.width * it, c, style = Stroke(1.dp.toPx())) }
                }
                Box(Modifier.padding(top = 56.dp, bottom = 32.dp)) { hero() }
            }
            Column(Modifier.padding(horizontal = 24.dp, vertical = 28.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier =
                        Modifier
                            .semantics {
                                heading()
                            },
                )
                Text(
                    body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
                content()
            }
            Spacer(Modifier.height(8.dp))
        }
        Column(
            Modifier.padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PrimaryButton(primary, onPrimary)
            TextButton(onClick = onSecondary, modifier = Modifier.padding(top = 8.dp).heightIn(min = 48.dp)) {
                Text(
                    secondary,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun Bullet(
    icon: ImageVector,
    background: Color,
    tint: Color,
    text: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(
            Modifier.size(36.dp).background(background, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}
