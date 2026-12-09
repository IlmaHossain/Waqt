// Home hero (372 dp minimum, rounded bottom): location / language / bell chips, Gregorian
// and Hijri dates (FR-HOME-02), the countdown ring and the current-prayer block with an
// optional custom-reminder chip (FR-HOME-01, FR-HOME-04).

package com.aimers.waqt.feature.home.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aimers.waqt.core.designsystem.icon.WaqtIcons
import com.aimers.waqt.core.designsystem.theme.WaqtExtraShapes
import com.aimers.waqt.core.designsystem.theme.WaqtSpacing
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.core.domain.model.AppLanguage
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.TodayState
import com.aimers.waqt.core.ui.WaqtFormatter
import com.aimers.waqt.core.ui.label
import com.aimers.waqt.core.ui.rememberWaqtFormatter
import com.aimers.waqt.feature.home.R
import java.time.Duration

@Composable
fun NextPrayerHero(
    today: TodayState,
    onOpenLocation: () -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val formatter = rememberWaqtFormatter()
    val colors = WaqtTheme.colors
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = WaqtSpacing.heroHeight)
            .background(colors.hero, WaqtExtraShapes.heroBottom),
    ) {
        GirihPattern(Modifier.matchParentSize())
        Column(
            Modifier
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(bottom = 28.dp),
        ) {
            HeroChips(today, formatter, onOpenLocation, onToggleLanguage, onOpenNotifications)
            Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 18.dp)) {
                Text(
                    formatter.gregorianDate(today.times.date),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                    color = Color.White.copy(alpha = 0.85f),
                )
                Text(
                    formatter.hijriDate(today.hijriDate),
                    style =
                        MaterialTheme.typography.bodyLarge.copy(
                            fontSize =
                                MaterialTheme.typography.titleSmall.fontSize * 0.94f,
                        ),
                    color = colors.accentOnDark,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Row(
                Modifier.padding(start = 24.dp, end = 24.dp, top = 22.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                RingForMoment(today, formatter)
                NowBlock(today, formatter, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun HeroChips(
    today: TodayState,
    formatter: WaqtFormatter,
    onOpenLocation: () -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenNotifications: () -> Unit,
) {
    val chipBackground = Color.White.copy(alpha = 0.10f)
    val name = today.location.name?.forLanguage(formatter.language)
    val country = today.location.countryCode?.let(formatter::countryName)
    val place =
        listOfNotNull(
            name,
            country,
        ).joinToString(", ").ifEmpty { stringResource(R.string.home_unnamed_location) }
    // FlowRow: at large font sizes the language and bell chips move to a second line instead
    // of squeezing the place name until words break (NFR-12).
    FlowRow(
        Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier
                .heightIn(min = 48.dp)
                .background(chipBackground, CircleShape)
                .clickable(
                    role = Role.Button,
                    onClickLabel = stringResource(R.string.home_change_location),
                    onClick = onOpenLocation,
                ).padding(start = 10.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                WaqtIcons.Location,
                contentDescription = null,
                tint = WaqtTheme.colors.accentOnDark,
                modifier = Modifier.size(18.dp),
            )
            Text(
                place,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = Color.White,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            val switchLabel = stringResource(R.string.home_switch_language)
            Box(
                Modifier
                    .heightIn(min = 48.dp)
                    .background(chipBackground, CircleShape)
                    .clickable(role = Role.Button, onClick = onToggleLanguage)
                    .semantics { contentDescription = switchLabel }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(R.string.home_language_chip),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                )
            }
            Box(
                Modifier
                    .size(48.dp)
                    .background(chipBackground, CircleShape)
                    .clickable(role = Role.Button, onClick = onOpenNotifications),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    WaqtIcons.Bell,
                    contentDescription = stringResource(R.string.home_notifications),
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun RingForMoment(
    today: TodayState,
    formatter: WaqtFormatter,
) {
    val moment = today.moment
    val periodStart = moment.current?.start ?: today.times[Prayer.SUNRISE].start
    val periodLength = Duration.between(periodStart, moment.next.start).seconds.coerceAtLeast(1)
    val progress = 1f - moment.timeUntilNext.seconds.toFloat() / periodLength
    val nextName = moment.next.prayer.label(isJumuah = moment.next.prayer == Prayer.DHUHR && today.isJumuah)
    val countdown = formatter.countdown(moment.timeUntilNext)
    val underHour = moment.timeUntilNext < Duration.ofMinutes(59).plusSeconds(1)
    CountdownRing(
        progress = progress,
        topLabel = stringResource(R.string.home_next_in, nextName),
        countdown = countdown,
        bottomLabel = stringResource(if (underHour) R.string.home_minutes_left else R.string.home_hours_left),
        accessibilityLabel = stringResource(R.string.home_countdown_a11y, nextName, countdown),
    )
}

@Composable
private fun NowBlock(
    today: TodayState,
    formatter: WaqtFormatter,
    modifier: Modifier = Modifier,
) {
    val zone = today.location.zoneId
    val current = today.moment.current
    val next = today.moment.next
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column {
            Text(
                stringResource(R.string.home_now).let {
                    if (formatter.language ==
                        AppLanguage.ENGLISH
                    ) {
                        it.uppercase()
                    } else {
                        it
                    }
                },
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.65f),
            )
            if (current != null) {
                Text(
                    current.prayer.label(current.prayer == Prayer.DHUHR && today.isJumuah),
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                )
                Text(
                    stringResource(R.string.home_ends_at, formatter.time(current.end, zone)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.75f),
                )
            } else {
                Text(
                    stringResource(R.string.home_no_prayer_now),
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                )
                Text(
                    stringResource(
                        R.string.home_next_at,
                        next.prayer.label(
                            next.prayer == Prayer.DHUHR && today.isJumuah,
                        ),
                        formatter.time(next.start, zone),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.75f),
                )
            }
        }
        val reminder = today.reminders[next.prayer]?.takeIf { it.isCustom }?.resolved
        if (reminder != null) {
            Row(
                Modifier
                    .wrapContentWidth()
                    .background(WaqtTheme.colors.accentOnDark.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    WaqtIcons.Alarm,
                    contentDescription = null,
                    tint = WaqtTheme.colors.accentOnDark,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    stringResource(R.string.home_reminder_at, formatter.time(reminder.triggerAt, zone)),
                    style =
                        MaterialTheme.typography.labelMedium.copy(
                            letterSpacing = MaterialTheme.typography.labelSmall.letterSpacing,
                        ),
                    color = WaqtTheme.colors.accentPaleText,
                )
            }
        }
    }
}

/** Decorative stars and circles at 7% white (hero texture only, tokens.md). */
@Composable
private fun GirihPattern(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val scale = size.width / 390f
        val stroke = Stroke(width = 1.dp.toPx())
        val color = Color.White.copy(alpha = 0.07f)

        fun star(
            cx: Float,
            cy: Float,
            r: Float,
        ) {
            val inner = r * 0.43f
            val path =
                Path().apply {
                    for (i in 0 until 8) {
                        val angle = Math.toRadians(i * 45.0 - 90)
                        val radius = if (i % 2 == 0) r else inner
                        val x = (cx + radius * kotlin.math.cos(angle)).toFloat() * scale
                        val y = (cy + radius * kotlin.math.sin(angle)).toFloat() * scale
                        if (i == 0) moveTo(x, y) else lineTo(x, y)
                    }
                    close()
                }
            drawPath(path, color, style = stroke)
        }
        star(350f, 40f, 20f)
        star(331f, 110f, 31f)
        star(66f, 300f, 26f)
        drawCircle(color, 60f * scale, Offset(350f * scale, 320f * scale), style = stroke)
        drawCircle(color, 40f * scale, Offset(350f * scale, 320f * scale), style = stroke)
        drawCircle(color, 44f * scale, Offset(30f * scale, 60f * scale), style = stroke)
    }
}
