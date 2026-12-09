// The 150 dp countdown ring in the hero: gold progress arc on a 12% white track
// (stroke 10 dp, tokens.md), with "Asr in / 00:24 / min left" in the middle.

package com.aimers.waqt.feature.home.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import com.aimers.waqt.core.designsystem.theme.WaqtSpacing
import com.aimers.waqt.core.designsystem.theme.WaqtTheme

/**
 * @param progress 0…1 of the current period already passed.
 * @param accessibilityLabel full sentence read by TalkBack instead of the three lines.
 */
@Composable
fun CountdownRing(
    progress: Float,
    topLabel: String,
    countdown: String,
    bottomLabel: String,
    accessibilityLabel: String,
    modifier: Modifier = Modifier,
) {
    val animated by animateFloatAsState(progress.coerceIn(0f, 1f), label = "countdown-progress")
    val gold = WaqtTheme.colors.accentOnDark
    Box(
        modifier
            .size(WaqtSpacing.countdownRingSize)
            .clearAndSetSemantics { contentDescription = accessibilityLabel },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = WaqtSpacing.countdownRingStroke.toPx()
            val inset = stroke / 2
            val arcSize =
                androidx.compose.ui.geometry
                    .Size(size.minDimension - stroke, size.minDimension - stroke)
            val topLeft =
                androidx.compose.ui.geometry.Offset(
                    (size.width - size.minDimension) / 2 + inset,
                    (size.height - size.minDimension) / 2 + inset,
                )
            drawArc(Color.White.copy(alpha = 0.12f), 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
            drawArc(gold, -90f, 360f * animated, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                topLabel,
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontSize = MaterialTheme.typography.labelMedium.fontSize,
                    ),
                color = Color.White.copy(alpha = 0.75f),
                textAlign = TextAlign.Center,
            )
            Text(countdown, style = WaqtTheme.textStyles.countdown, color = Color.White, maxLines = 1, softWrap = false)
            Text(
                bottomLabel,
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontSize = MaterialTheme.typography.labelMedium.fontSize,
                    ),
                color = Color.White.copy(alpha = 0.75f),
            )
        }
    }
}
