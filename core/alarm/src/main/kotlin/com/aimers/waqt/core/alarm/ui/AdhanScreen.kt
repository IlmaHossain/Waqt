// Stateless layout of the full-screen adhan alert (Adhan.png): clock, dates, mosque mark,
// "It's time for Asr", the Arabic call to prayer, the playing sound with progress, and
// Snooze 5 min / Stop adhan.

package com.aimers.waqt.core.alarm.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aimers.waqt.core.alarm.AdhanPlayback
import com.aimers.waqt.core.alarm.R
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.core.domain.model.AlarmKind
import com.aimers.waqt.core.domain.model.AppLanguage
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.ScheduledAlarm
import com.aimers.waqt.core.domain.model.TodayState
import com.aimers.waqt.core.ui.WaqtFormatter
import com.aimers.waqt.core.ui.label
import com.aimers.waqt.core.ui.rememberWaqtFormatter
import com.aimers.waqt.core.ui.titleRes
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun AdhanScreen(
    alarm: ScheduledAlarm?,
    playback: AdhanPlayback?,
    today: TodayState?,
    onStop: () -> Unit,
    onSnooze: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = WaqtTheme.colors
    val formatter = rememberWaqtFormatter()
    Box(
        modifier
            .fillMaxSize()
            .background(colors.heroDeep),
    ) {
        Rings(Modifier.fillMaxSize())
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (today != null) {
                Text(
                    formatter.timeShort(today.now, today.location.zoneId),
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 64.sp),
                    color = Color.White,
                    modifier = Modifier.padding(top = 40.dp),
                )
                Text(
                    "${formatter.gregorianDate(today.times.date)} · ${formatter.hijriDate(today.hijriDate)}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center,
                )
            }
            MosqueMark(Modifier.padding(top = 32.dp))
            val prayer = alarm?.prayer
            val isTest = alarm?.kind == AlarmKind.TEST || prayer == null
            Text(
                stringResource(if (isTest) R.string.adhan_test_label else R.string.adhan_time_for).let {
                    if (formatter.language == AppLanguage.ENGLISH) it.uppercase(Locale.ENGLISH) else it
                },
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 3.sp),
                color = colors.accentOnDark,
                modifier = Modifier.padding(top = 28.dp),
            )
            Text(
                if (prayer !=
                    null
                ) {
                    prayer.label(isJumuah = prayer == Prayer.DHUHR && today?.isJumuah == true)
                } else {
                    stringResource(R.string.adhan_test_title)
                },
                style = MaterialTheme.typography.displayMedium,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
            )
            Text(
                stringResource(R.string.adhan_arabic_line),
                style = WaqtTheme.textStyles.arabic.copy(fontSize = 30.sp),
                color = colors.accentPaleText,
            )
            Text(
                stringResource(R.string.adhan_arabic_meaning),
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
            )

            if (alarm != null) PlayerCard(alarm, playback, formatter, Modifier.padding(top = 28.dp))

            Spacer(Modifier.weight(1f).heightIn(min = 24.dp))
            Row(Modifier.fillMaxWidth().padding(top = 24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = onSnooze,
                    modifier = Modifier.weight(0.45f).heightIn(min = 56.dp),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                ) {
                    Text(
                        stringResource(R.string.adhan_snooze_long),
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center,
                    )
                }
                Button(
                    onClick = onStop,
                    modifier = Modifier.weight(0.55f).heightIn(min = 56.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = colors.accentOnDark,
                            contentColor = colors.heroDeep,
                        ),
                ) {
                    Text(
                        stringResource(R.string.adhan_stop_long),
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            Text(
                stringResource(R.string.adhan_volume_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.6f),
                modifier = Modifier.padding(top = 14.dp, bottom = 24.dp),
            )
        }
    }
}

@Composable
private fun PlayerCard(
    alarm: ScheduledAlarm,
    playback: AdhanPlayback?,
    formatter: WaqtFormatter,
    modifier: Modifier = Modifier,
) {
    val colors = WaqtTheme.colors
    val fraction =
        if (playback != null &&
            playback.durationMs > 0
        ) {
            playback.positionMs.toFloat() / playback.durationMs
        } else {
            0f
        }
    Column(
        modifier
            .fillMaxWidth()
            .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(24.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.adhan_now_playing, stringResource(alarm.sound.titleRes())),
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                modifier = Modifier.weight(1f),
            )
            if (playback != null && playback.durationMs > 0) {
                Text(
                    formatter.digits("${clock(playback.positionMs)} / ${clock(playback.durationMs)}"),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    color = Color.White.copy(alpha = 0.6f),
                )
            }
        }
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(36.dp)
                .padding(top = 10.dp),
        ) {
            val bars = 40
            val step = size.width / bars
            val stroke = step * 0.45f
            repeat(bars) { i ->
                val h = size.height * (0.25f + 0.75f * abs(sin(i * 0.9f) * sin(i * 0.37f + 1f)))
                val x = i * step + step / 2
                val played = i.toFloat() / bars < fraction
                drawLine(
                    if (played) colors.accentOnDark else Color.White.copy(alpha = 0.25f),
                    Offset(x, (size.height - h) / 2),
                    Offset(x, (size.height + h) / 2),
                    stroke,
                    StrokeCap.Round,
                )
            }
        }
    }
}

private fun clock(ms: Long): String {
    val seconds = ms / 1000
    return "%d:%02d".format(Locale.ROOT, seconds / 60, seconds % 60)
}

/** Dome-and-door mark inside soft circles (Adhan.png). */
@Composable
private fun MosqueMark(modifier: Modifier = Modifier) {
    val gold = WaqtTheme.colors.accentOnDark
    Box(modifier.size(170.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(170.dp).background(Color.White.copy(alpha = 0.04f), CircleShape))
        Box(Modifier.size(140.dp).background(Color.White.copy(alpha = 0.05f), CircleShape))
        Box(Modifier.size(112.dp).background(gold.copy(alpha = 0.12f), CircleShape))
        Canvas(Modifier.size(48.dp)) {
            val s = size.width / 48f
            val stroke = Stroke(2.2f * s, cap = StrokeCap.Round)
            val dome =
                Path().apply {
                    moveTo(8 * s, 42 * s)
                    lineTo(8 * s, 26 * s)
                    cubicTo(8 * s, 16 * s, 18 * s, 12 * s, 24 * s, 8 * s)
                    cubicTo(30 * s, 12 * s, 40 * s, 16 * s, 40 * s, 26 * s)
                    lineTo(40 * s, 42 * s)
                }
            drawPath(dome, gold, style = stroke)
            drawLine(gold, Offset(4 * s, 42 * s), Offset(44 * s, 42 * s), 2.2f * s, StrokeCap.Round)
            val door =
                Path().apply {
                    moveTo(20 * s, 42 * s)
                    lineTo(20 * s, 33 * s)
                    cubicTo(20 * s, 29 * s, 28 * s, 29 * s, 28 * s, 33 * s)
                    lineTo(28 * s, 42 * s)
                }
            drawPath(door, gold, style = stroke)
            drawCircle(gold, 1.8f * s, Offset(24 * s, 5 * s), style = stroke)
        }
    }
}

/** Faint rings behind the content (7% white). */
@Composable
private fun Rings(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val c = Offset(size.width / 2, size.height * 0.39f)
        val color = Color.White.copy(alpha = 0.06f)
        listOf(0.55f, 0.78f).forEach { drawCircle(color, size.width * it, c, style = Stroke(1.dp.toPx())) }
    }
}
