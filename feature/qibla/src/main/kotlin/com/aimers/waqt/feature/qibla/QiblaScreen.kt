// Qibla tab, "Kaaba guide" layout (owner change request, 16 Dec 2026, replaces Qibla.png's dial):
// a big turn instruction, a plain circle where a large Kaaba moves as the phone turns until it sits
// under the fixed arrow at the top, a plain-language hint, and distance and direction cards. A firm
// vibration marks alignment (FR-QIB-01…05). Built for older users: no compass letters or ticks.

package com.aimers.waqt.feature.qibla

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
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
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QiblaRoute(viewModel: QiblaViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val view = LocalView.current
    val context = LocalContext.current
    val vibrator = remember(context) { context.vibrator() }
    LaunchedEffect(viewModel) {
        viewModel.alignedEvents.collect {
            // A real vibration, not a haptic click: it is felt even when the system's touch
            // feedback is off, which matters for users who can't see the screen well (FR-QIB-03).
            if (vibrator?.hasVibrator() == true) {
                vibrator.vibrate(VibrationEffect.createOneShot(ALIGNED_PULSE_MS, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                val effect =
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        HapticFeedbackConstants.CONFIRM
                    } else {
                        HapticFeedbackConstants.VIRTUAL_KEY
                    }
                view.performHapticFeedback(effect)
            }
        }
    }
    QiblaScreen(state)
}

private fun Context.vibrator(): Vibrator? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        getSystemService(Vibrator::class.java)
    }

@Composable
fun QiblaScreen(
    state: QiblaUiState,
    modifier: Modifier = Modifier,
) {
    val formatter = rememberWaqtFormatter()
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
                stringResource(R.string.qibla_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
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
                InfoCards(state, bearing, formatter)
            }
            else -> {
                val guide = Guide.of(state, bearing.toFloat())
                StatusPill(guide, formatter, Modifier.padding(top = 18.dp, start = 20.dp, end = 20.dp))
                if (guide is Guide.Calibrate) {
                    CalibrationCard(Modifier.padding(top = 16.dp, start = 20.dp, end = 20.dp))
                }
                KaabaGuide(
                    state,
                    bearing.toFloat(),
                    Modifier
                        .padding(top = 12.dp, start = 24.dp, end = 24.dp)
                        .widthIn(max = 360.dp)
                        .fillMaxWidth(),
                )
                GuideText(guide, formatter)
                InfoCards(state, bearing, formatter)
            }
        }
    }
}

/** What the user should do now; drives the pill, the hint and the "° to go" line. */
private sealed interface Guide {
    data object Waiting : Guide

    data object Calibrate : Guide

    data object Aligned : Guide

    data object Roughly : Guide

    /** [degrees] is the signed turn: positive means turn right. */
    data class Turn(
        val degrees: Float,
    ) : Guide

    companion object {
        fun of(
            state: QiblaUiState,
            bearing: Float,
        ): Guide {
            val heading = state.heading
            return when {
                heading == null -> Waiting
                heading.accuracy.needsCalibration() -> Calibrate
                state.aligned -> Aligned
                state.roughly -> Roughly
                else -> Turn(QiblaMath.delta(heading.trueDegrees, bearing))
            }
        }
    }
}

@Composable
private fun StatusPill(
    guide: Guide,
    formatter: WaqtFormatter,
    modifier: Modifier = Modifier,
) {
    val colors = WaqtTheme.colors
    val text =
        when (guide) {
            Guide.Waiting -> stringResource(R.string.qibla_waiting)
            Guide.Calibrate -> stringResource(R.string.qibla_calibrate)
            Guide.Aligned -> stringResource(R.string.qibla_facing_qibla)
            Guide.Roughly -> stringResource(R.string.qibla_roughly_facing, formatter.number(ROUGH_DEGREES))
            is Guide.Turn ->
                stringResource(if (guide.degrees > 0) R.string.qibla_turn_right else R.string.qibla_turn_left)
        }
    val (container, content) =
        when (guide) {
            Guide.Aligned -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.onPrimary
            Guide.Calibrate -> colors.warningContainer to colors.onWarningContainer
            is Guide.Turn -> colors.accentContainer to colors.onAccentContainer
            else -> MaterialTheme.colorScheme.surfaceContainer to MaterialTheme.colorScheme.onSurface
        }
    Row(
        modifier
            .heightIn(min = 40.dp)
            .background(container, CircleShape)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val icon =
            when (guide) {
                Guide.Aligned -> Tick
                Guide.Calibrate -> WaqtIcons.Warning
                is Guide.Turn -> TurnArrow
                else -> null
            }
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                tint = content,
                modifier =
                    Modifier.size(18.dp).graphicsLayer {
                        // The arrow is drawn turning left; mirror it for "turn right".
                        if (guide is Guide.Turn && guide.degrees > 0) scaleX = -1f
                    },
            )
        }
        Text(
            text,
            style = MaterialTheme.typography.titleSmall,
            color = content,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun GuideText(
    guide: Guide,
    formatter: WaqtFormatter,
) {
    val hint =
        when (guide) {
            Guide.Aligned -> stringResource(R.string.qibla_guide_aligned)
            Guide.Roughly -> stringResource(R.string.qibla_guide_roughly)
            is Guide.Turn ->
                stringResource(if (guide.degrees > 0) R.string.qibla_guide_right else R.string.qibla_guide_left)
            else -> null
        }
    if (hint != null) {
        Text(
            hint,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 8.dp),
        )
    }
    if (guide is Guide.Turn) {
        Text(
            stringResource(R.string.qibla_degrees_to_go, formatter.number(abs(guide.degrees).roundToInt())),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        )
    }
}

/**
 * The Kaaba guide: a plain circle that does not turn. The Kaaba sits on its rim at the Qibla's
 * angle relative to where the phone points, so turning the phone moves the Kaaba around the rim;
 * the user turns until it is under the fixed arrow at the top (FR-QIB-02). A dotted gold arc shows
 * the way to turn and the circle turns green when aligned (FR-QIB-03). Before the first compass
 * reading the Kaaba is drawn at its bearing from north.
 */
@Composable
private fun KaabaGuide(
    state: QiblaUiState,
    bearing: Float,
    modifier: Modifier = Modifier,
) {
    val colors = WaqtTheme.colors
    val surface = MaterialTheme.colorScheme.surfaceContainer
    val onSurface = MaterialTheme.colorScheme.onSurface
    val primary = MaterialTheme.colorScheme.primary
    val heading = state.heading
    val aligned = state.aligned && !heading?.accuracy.needsCalibration()
    // Clockwise from the top of the screen, in (-180, 180].
    val relative = QiblaMath.delta(heading?.trueDegrees ?: 0f, bearing)
    val showPath = heading != null && !aligned && abs(relative) > ARC_MIN_DEGREES
    val description =
        stringResource(R.string.qibla_dial_description, rememberWaqtFormatter().number(bearing.roundToInt()))
    Canvas(modifier.aspectRatio(1f).clearAndSetSemantics { contentDescription = description }) {
        // Layout in units of a 380-wide square: rim radius 130, Kaaba disc radius 40; lines are in dp.
        val u = size.minDimension / GUIDE_UNITS
        val c = center
        val rim = 130 * u
        drawCircle(if (aligned) colors.primaryContainer else surface, rim, c)
        drawCircle(
            if (aligned) primary else colors.outlineVariant,
            rim,
            c,
            style = Stroke(if (aligned) 2.dp.toPx() else 1.dp.toPx()),
        )
        if (showPath) {
            drawArc(
                colors.accent,
                startAngle = -90f,
                sweepAngle = relative,
                useCenter = false,
                topLeft = Offset(c.x - rim, c.y - rim),
                size = Size(2 * rim, 2 * rim),
                style =
                    Stroke(
                        width = 4.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.01f, 10.dp.toPx())),
                    ),
            )
        }
        val angle = Math.toRadians(relative.toDouble())
        val direction = Offset(sin(angle).toFloat(), -cos(angle).toFloat())
        val kaaba = c + direction * rim
        drawLine(colors.accent, c, c + direction * (rim - 46 * u), 3.dp.toPx(), StrokeCap.Round)
        drawCircle(primary, 8.dp.toPx(), c)
        drawCircle(surface, 3.dp.toPx(), c)
        // The fixed arrow: where the phone points.
        val arrow =
            Path().apply {
                moveTo(c.x - 9.dp.toPx(), 0f)
                lineTo(c.x + 9.dp.toPx(), 0f)
                lineTo(c.x, 14.dp.toPx())
                close()
            }
        drawPath(arrow, if (aligned) primary else onSurface)
        if (aligned) drawCircle(primary.copy(alpha = 0.18f), 44 * u, kaaba)
        drawCircle(colors.accentPaleText, 40 * u, kaaba)
        drawCircle(if (aligned) primary else colors.accent, 40 * u, kaaba, style = Stroke(2.dp.toPx()))
        drawKaaba(kaaba, u, colors.kaaba, colors.accentOnDark)
    }
}

/** A small upright Kaaba (cube with its gold band), about 40 × 46 units, centred on [at]. */
private fun DrawScope.drawKaaba(
    at: Offset,
    u: Float,
    body: Color,
    band: Color,
) {
    fun face(vararg points: Float): Path =
        Path().apply {
            moveTo(at.x + points[0] * u, at.y + points[1] * u)
            for (i in 2 until points.size step 2) lineTo(at.x + points[i] * u, at.y + points[i + 1] * u)
            close()
        }
    drawPath(face(-20f, -14f, 0f, -22f, 20f, -14f, 0f, -6f), lerp(body, Color.White, 0.2f))
    drawPath(face(-20f, -14f, 0f, -6f, 0f, 24f, -20f, 16f), body)
    drawPath(face(20f, -14f, 0f, -6f, 0f, 24f, 20f, 16f), lerp(body, Color.White, 0.09f))
    drawPath(face(-20f, -6f, 0f, 2f, 20f, -6f, 20f, -1f, 0f, 7f, -20f, -1f), band)
}

@Composable
private fun InfoCards(
    state: QiblaUiState,
    bearing: Double,
    formatter: WaqtFormatter,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 24.dp),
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
            modifier = Modifier.weight(1f).fillMaxHeight(),
            detail = stringResource(R.string.qibla_distance_detail),
        )
        // The bearing in degrees stays available (FR-QIB-04), with the direction in words under it.
        Card(
            stringResource(R.string.qibla_direction),
            formatter.digits("${bearing.roundToInt()}°"),
            Modifier.weight(1f).fillMaxHeight(),
            detail = directionWords(bearing).replaceFirstChar { it.titlecase() },
        )
    }
}

@Composable
private fun Card(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
) {
    Column(
        modifier
            // surfaceContainer, not surface: with dynamic colour, surface matches the background.
            .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(
            title,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            value,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 4.dp),
        )
        if (detail != null) {
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private val TurnArrow by lazy {
    ImageVector
        .Builder("turnLeft", 24.dp, 24.dp, 24f, 24f)
        .apply {
            addPath(
                PathParser().parsePathString("M9 14 4 9l5-5M4 9h10.5a5.5 5.5 0 0 1 0 11H11").toNodes(),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }.build()
}

/** One firm pulse when the phone comes into line (FR-QIB-03). */
private const val ALIGNED_PULSE_MS = 150L

/** Below this the Kaaba is next to the arrow and a path would only clutter it. */
private const val ARC_MIN_DEGREES = 3f

private const val GUIDE_UNITS = 380f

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
                .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(18.dp))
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
