// Qibla tab layout (Qibla.png): title and place, status pill (facing / turn / calibrate), the
// rotating compass dial with the Kaaba marker and gold needle, bearing in degrees and words, and
// distance and accuracy cards. Haptic tick on alignment (FR-QIB-03).

package com.aimers.waqt.feature.qibla

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aimers.waqt.core.designsystem.icon.WaqtIcons
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.core.domain.calculation.QiblaMath
import com.aimers.waqt.core.domain.model.CompassAccuracy
import com.aimers.waqt.core.domain.model.CompassPoint
import com.aimers.waqt.core.ui.WaqtFormatter
import com.aimers.waqt.core.ui.rememberWaqtFormatter
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QiblaRoute(viewModel: QiblaViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val view = LocalView.current
    LaunchedEffect(viewModel) {
        viewModel.alignedEvents.collect {
            val effect =
                if (Build.VERSION.SDK_INT >=
                    Build.VERSION_CODES.R
                ) {
                    HapticFeedbackConstants.CONFIRM
                } else {
                    HapticFeedbackConstants.VIRTUAL_KEY
                }
            view.performHapticFeedback(effect)
        }
    }
    QiblaScreen(state)
}

@Composable
fun QiblaScreen(
    state: QiblaUiState,
    modifier: Modifier = Modifier,
) {
    val formatter = rememberWaqtFormatter()
    val colors = WaqtTheme.colors
    val bearing = state.direction?.bearingDegrees
    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 24.dp)) {
            Text(
                stringResource(
                    R.string.qibla_title,
                ),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier =
                    Modifier
                        .semantics {
                            heading()
                        },
            )
            state.location?.let { location ->
                val place =
                    listOfNotNull(
                        location.name?.forLanguage(formatter.language),
                        location.countryCode?.let(formatter::countryName),
                    ).joinToString(", ")
                if (place.isNotEmpty()) {
                    Text(
                        stringResource(R.string.qibla_from, place),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            // No map view in v1.0: it needs map tiles over the network (FR-QIB-06, moved to v1.1 by
            // owner decision D6). Phones without a compass get the bearing, distance and a plain hint.
        }
        when {
            bearing == null && state.direction != null -> Message(stringResource(R.string.qibla_at_kaaba))
            bearing == null -> Message(stringResource(R.string.qibla_no_location))
            !state.compassAvailable -> {
                Message(
                    stringResource(
                        R.string.qibla_no_compass,
                        formatter.number(bearing.roundToInt()),
                        directionWords(bearing),
                    ),
                )
                InfoCards(state, formatter)
            }
            else -> {
                StatusPill(state, bearing.toFloat(), formatter, Modifier.padding(top = 18.dp))
                if (state.heading?.accuracy.needsCalibration()) {
                    CalibrationCard(Modifier.padding(top = 16.dp, start = 20.dp, end = 20.dp))
                }
                Dial(
                    state,
                    bearing.toFloat(),
                    Modifier.padding(top = 24.dp, start = 40.dp, end = 40.dp).widthIn(max = 340.dp).fillMaxWidth(),
                )
                Text(
                    formatter.digits("${bearing.roundToInt()}°"),
                    style =
                        MaterialTheme.typography.displaySmall.copy(
                            fontFeatureSettings = "tnum",
                            letterSpacing = (-1).sp,
                        ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    // Full width: a wrap-content box measured too narrow and dropped the ° at 200%.
                    modifier = Modifier.fillMaxWidth().padding(top = 22.dp),
                )
                val words = stringResource(R.string.qibla_is, directionWords(bearing))
                val facing =
                    state.heading?.let {
                        stringResource(
                            R.string.qibla_facing,
                            formatter.number(
                                it.trueDegrees.roundToInt() % 360,
                            ),
                        )
                    }
                Text(
                    listOfNotNull(words, facing).joinToString(" · "),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                InfoCards(state, formatter)
            }
        }
    }
}

@Composable
private fun StatusPill(
    state: QiblaUiState,
    bearing: Float,
    formatter: WaqtFormatter,
    modifier: Modifier = Modifier,
) {
    val colors = WaqtTheme.colors
    val heading = state.heading
    val accuracy = heading?.accuracy
    val needsCalibration = accuracy.needsCalibration()
    val (text, filled) =
        when {
            heading == null -> stringResource(R.string.qibla_waiting) to false
            needsCalibration -> stringResource(R.string.qibla_calibrate) to false
            state.aligned -> stringResource(R.string.qibla_facing_qibla) to true
            state.roughly -> stringResource(R.string.qibla_roughly_facing, formatter.number(ROUGH_DEGREES)) to false
            else -> {
                val turn = QiblaMath.delta(heading.trueDegrees, bearing)
                stringResource(
                    if (turn >
                        0
                    ) {
                        R.string.qibla_turn_right
                    } else {
                        R.string.qibla_turn_left
                    },
                    formatter.number(abs(turn).roundToInt()),
                ) to
                    false
            }
        }
    Row(
        modifier
            .heightIn(min = 40.dp)
            .background(
                when {
                    filled -> MaterialTheme.colorScheme.primary
                    needsCalibration -> colors.warningContainer
                    else -> MaterialTheme.colorScheme.surface
                },
                CircleShape,
            ).then(
                if (filled ||
                    needsCalibration
                ) {
                    Modifier
                } else {
                    Modifier.border(BorderStroke(1.dp, colors.outline), CircleShape)
                },
            ).padding(horizontal = 16.dp, vertical = 8.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (filled) {
            Icon(
                Tick,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(16.dp),
            )
        }
        if (needsCalibration) {
            Icon(
                WaqtIcons.Warning,
                contentDescription = null,
                tint = colors.onAccentContainer,
                modifier = Modifier.size(16.dp),
            )
        }
        Text(
            text,
            style = MaterialTheme.typography.titleSmall,
            color =
                when {
                    filled -> MaterialTheme.colorScheme.onPrimary
                    needsCalibration -> colors.onWarningContainer
                    else -> MaterialTheme.colorScheme.onSurface
                },
            textAlign = TextAlign.Center,
        )
    }
}

/** Low or unreliable magnetometer accuracy: the heading can be tens of degrees off (FR-QIB-05). */
private fun CompassAccuracy?.needsCalibration(): Boolean =
    this == CompassAccuracy.LOW || this == CompassAccuracy.UNRELIABLE

/**
 * Calibration prompt shown while sensor accuracy is low (FR-QIB-05): an animated figure-8 to copy,
 * what to avoid, and "Not now". It goes away by itself once accuracy recovers, and reappears if it
 * drops again, because leaving the composition forgets the dismissal.
 */
@Composable
private fun CalibrationCard(modifier: Modifier = Modifier) {
    val colors = WaqtTheme.colors
    var dismissed by rememberSaveable { mutableStateOf(false) }
    if (dismissed) return
    val phase by rememberInfiniteTransition(label = "figure8").animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(durationMillis = 3200, easing = LinearEasing), RepeatMode.Restart),
        label = "figure8Phase",
    )
    Column(
        modifier
            .fillMaxWidth()
            .background(colors.warningContainer, RoundedCornerShape(20.dp))
            .padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 8.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            val trail = colors.onAccentContainer.copy(alpha = 0.35f)
            val dot = colors.onWarningContainer
            // Decorative: the text beside it says the same thing.
            Canvas(Modifier.size(width = 84.dp, height = 52.dp).clearAndSetSemantics { }) {
                val rx = size.width / 2f - 6.dp.toPx()
                val ry = size.height / 2f - 6.dp.toPx()

                fun point(t: Float) = Offset(size.width / 2f + rx * sin(t), size.height / 2f + ry * sin(2 * t))
                val path =
                    Path().apply {
                        moveTo(point(0f).x, point(0f).y)
                        for (i in 1..64) point((2 * PI * i / 64).toFloat()).let { lineTo(it.x, it.y) }
                        close()
                    }
                drawPath(path, trail, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
                drawCircle(dot, radius = 6.dp.toPx(), center = point(phase))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.qibla_calibrate_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onWarningContainer,
                )
                Text(
                    stringResource(R.string.qibla_calibrate_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onWarningContainer,
                )
            }
        }
        TextButton(onClick = { dismissed = true }, modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp)) {
            Text(stringResource(R.string.qibla_calibrate_dismiss), color = colors.onWarningContainer)
        }
    }
}

/**
 * The compass rose turns opposite to the phone so north on the dial points to real north; the
 * Kaaba marker sits at the Qibla bearing on the rose. The rotation angle is kept continuous so
 * the dial never spins the long way from 359° to 0°.
 */
@Composable
private fun Dial(
    state: QiblaUiState,
    bearing: Float,
    modifier: Modifier = Modifier,
) {
    val colors = WaqtTheme.colors
    val surface = MaterialTheme.colorScheme.surface
    val onSurface = MaterialTheme.colorScheme.onSurface
    val muted = colors.iconMuted
    val primary = MaterialTheme.colorScheme.primary
    val heading = state.heading?.trueDegrees ?: 0f
    // Plain holder (not snapshot state): the continuous angle follows the heading by the shortest turn.
    val unwrapped = remember { FloatArray(1) { -heading } }
    unwrapped[0] -= QiblaMath.delta(-unwrapped[0], heading)
    val rotation = unwrapped[0]
    val description =
        stringResource(R.string.qibla_dial_description, rememberWaqtFormatter().number(bearing.roundToInt()))
    val letters =
        listOf(
            stringResource(R.string.qibla_n),
            stringResource(R.string.qibla_e),
            stringResource(R.string.qibla_s),
            stringResource(R.string.qibla_w),
        )
    Box(
        modifier.aspectRatio(1f).clearAndSetSemantics {
            contentDescription = description
        },
        contentAlignment = Alignment.TopCenter,
    ) {
        Canvas(
            Modifier
                .fillMaxSize()
                .padding(top = 14.dp)
                .graphicsLayer { rotationZ = rotation },
        ) {
            val r = size.minDimension / 2
            val c = center
            drawCircle(surface, r, c)
            drawCircle(colors.outlineVariant, r, c, style = Stroke(1.dp.toPx()))
            drawCircle(colors.outlineVariant, r * 0.68f, c, style = Stroke(1.dp.toPx()))
            for (deg in 0 until 360 step 5) {
                val major = deg % 90 == 0
                val mid = deg % 30 == 0
                val outer = r * 0.94f
                val inner =
                    r *
                        if (major) {
                            0.80f
                        } else if (mid) {
                            0.85f
                        } else {
                            0.88f
                        }
                rotate(deg.toFloat(), c) {
                    drawLine(
                        if (major) onSurface.copy(alpha = 0.6f) else muted.copy(alpha = 0.5f),
                        Offset(
                            c.x,
                            c.y - outer,
                        ),
                        Offset(c.x, c.y - inner),
                        (if (major) 2.5f else 1.2f).dp.toPx(),
                        StrokeCap.Round,
                    )
                }
            }
            // Letters stand upright on the rose; sizes are fractions of the 155 dp design radius.
            val paint =
                android.graphics.Paint().apply {
                    isAntiAlias = true
                    textAlign = android.graphics.Paint.Align.CENTER
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                }
            val letterRadius = r * 0.69f
            val positions = listOf(Offset(0f, -1f), Offset(1f, 0f), Offset(0f, 1f), Offset(-1f, 0f))
            letters.zip(positions).forEachIndexed { i, (letter, direction) ->
                paint.color = (if (i == 0) colors.qiblaNorth else muted).toArgb()
                paint.textSize = r * (if (i == 0) 18f else 16f) / 155f
                val at = c + direction * letterRadius
                drawContext.canvas.nativeCanvas.drawText(
                    letter,
                    at.x,
                    at.y - (paint.ascent() + paint.descent()) / 2,
                    paint,
                )
            }
            // Needle and Kaaba marker at the Qibla bearing.
            rotate(bearing, c) {
                drawLine(colors.accent, c, Offset(c.x, c.y - r * 0.6f), 4.dp.toPx(), StrokeCap.Round)
                val k = 18.dp.toPx()
                val top = c.y - r * 0.9f
                drawRoundRect(
                    colors.kaaba,
                    topLeft = Offset(c.x - k, top),
                    size =
                        androidx.compose.ui.geometry.Size(
                            2 * k,
                            2 * k * 0.95f,
                        ),
                    cornerRadius =
                        androidx.compose.ui.geometry
                            .CornerRadius(5.dp.toPx()),
                )
                drawRoundRect(
                    colors.kaabaOutline,
                    topLeft = Offset(c.x - k, top),
                    size =
                        androidx.compose.ui.geometry.Size(
                            2 * k,
                            2 * k * 0.95f,
                        ),
                    cornerRadius =
                        androidx.compose.ui.geometry
                            .CornerRadius(5.dp.toPx()),
                    style = Stroke(1.5.dp.toPx()),
                )
                drawRect(
                    colors.accent,
                    topLeft = Offset(c.x - k, top + k * 0.45f),
                    size =
                        androidx.compose.ui.geometry.Size(
                            2 * k,
                            k * 0.22f,
                        ),
                )
            }
            drawCircle(primary, 10.dp.toPx(), c)
            drawCircle(surface, 4.dp.toPx(), c)
        }
        // Fixed pointer: the phone's "forward" direction.
        Canvas(Modifier.size(width = 18.dp, height = 14.dp)) {
            val path =
                Path().apply {
                    moveTo(0f, 0f)
                    lineTo(size.width, 0f)
                    lineTo(size.width / 2, size.height)
                    close()
                }
            drawPath(path, onSurface)
        }
    }
}

@Composable
private fun InfoCards(
    state: QiblaUiState,
    formatter: WaqtFormatter,
) {
    val colors = WaqtTheme.colors
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(
            stringResource(R.string.qibla_distance),
            state.direction
                ?.let {
                    stringResource(
                        R.string.qibla_km,
                        formatter.digits(
                            NumberFormat.getIntegerInstance(Locale.ENGLISH).format(it.distanceKm.roundToInt()),
                        ),
                    )
                }.orEmpty(),
            MaterialTheme.colorScheme.onSurface,
            Modifier.weight(1f),
        )
        val accuracy = state.heading?.accuracy
        val (label, color) =
            when {
                !state.compassAvailable ->
                    stringResource(R.string.qibla_accuracy_none) to
                        MaterialTheme.colorScheme.onSurfaceVariant
                accuracy == CompassAccuracy.HIGH -> stringResource(R.string.qibla_accuracy_high) to colors.primaryText
                accuracy == CompassAccuracy.MEDIUM ->
                    stringResource(R.string.qibla_accuracy_medium) to
                        colors.primaryText
                accuracy == null -> "–" to MaterialTheme.colorScheme.onSurfaceVariant
                else -> stringResource(R.string.qibla_accuracy_low) to colors.onAccentContainer
            }
        Card(stringResource(R.string.qibla_accuracy), label, color, Modifier.weight(1f))
    }
}

@Composable
private fun Card(
    title: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .background(
                MaterialTheme.colorScheme.surface,
                RoundedCornerShape(18.dp),
            ).padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(
            title,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            value,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
            color = valueColor,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun Message(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
        modifier =
            Modifier
                .padding(16.dp)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(18.dp))
                .padding(16.dp),
    )
}

/** "west, slightly north" in the UI language. */
@Composable
private fun directionWords(bearing: Double): String {
    val d = QiblaMath.describe(bearing)
    val main = stringResource(d.main.wordRes())
    return d.leaningTo?.let { stringResource(R.string.qibla_slightly, main, stringResource(it.wordRes())) } ?: main
}

private fun CompassPoint.wordRes(): Int =
    when (this) {
        CompassPoint.N -> R.string.qibla_north
        CompassPoint.NE -> R.string.qibla_northeast
        CompassPoint.E -> R.string.qibla_east
        CompassPoint.SE -> R.string.qibla_southeast
        CompassPoint.S -> R.string.qibla_south
        CompassPoint.SW -> R.string.qibla_southwest
        CompassPoint.W -> R.string.qibla_west
        CompassPoint.NW -> R.string.qibla_northwest
    }

private val Tick by lazy {
    androidx.compose.ui.graphics.vector.ImageVector
        .Builder("tick", 24.dp, 24.dp, 24f, 24f)
        .apply {
            addPath(
                androidx.compose.ui.graphics.vector
                    .PathParser()
                    .parsePathString("M5 12l5 5L20 7")
                    .toNodes(),
                stroke =
                    androidx.compose.ui.graphics
                        .SolidColor(Color.Black),
                strokeLineWidth = 2.5f,
                strokeLineCap = StrokeCap.Round,
            )
        }.build()
}

/** Shown in "Roughly facing the Qibla (±10°)" (D7); matches AlignmentTracker.roughDegrees. */
private const val ROUGH_DEGREES = 10
