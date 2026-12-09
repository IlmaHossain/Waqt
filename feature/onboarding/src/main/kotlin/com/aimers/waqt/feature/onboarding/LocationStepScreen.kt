// Onboarding step 2 (OnboardLocation.png): explains why location is needed and offers
// "Use my location" (coarse permission only, FR-LOC-01) or a manual city (FR-LOC-02).

package com.aimers.waqt.feature.onboarding

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.aimers.waqt.core.designsystem.component.PrimaryButton
import com.aimers.waqt.core.designsystem.component.SecondaryButton
import com.aimers.waqt.core.designsystem.icon.WaqtIcons
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.feature.onboarding.components.OnboardingHeader

@Composable
fun LocationStepScreen(
    status: LocationStatus,
    onBack: () -> Unit,
    onUseMyLocation: () -> Unit,
    onChooseCity: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        OnboardingHeader(step = 1, onBack = onBack)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            MapIllustration(
                Modifier
                    .padding(top = 20.dp)
                    .fillMaxWidth()
                    .aspectRatio(350f / 260f),
            )
            Text(
                stringResource(R.string.onboarding_location_title),
                style =
                    MaterialTheme.typography.headlineMedium.copy(
                        fontSize =
                            MaterialTheme.typography.headlineLarge.fontSize * 0.93f,
                    ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier =
                    Modifier
                        .padding(top = 28.dp, start = 4.dp)
                        .semantics { heading() },
            )
            Text(
                stringResource(R.string.onboarding_location_body),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp, start = 4.dp),
            )
            val message =
                when (status) {
                    LocationStatus.NO_PERMISSION -> stringResource(R.string.onboarding_location_denied)
                    LocationStatus.UNAVAILABLE -> stringResource(R.string.onboarding_location_unavailable)
                    else -> null
                }
            if (message != null) {
                Text(
                    message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = WaqtTheme.colors.onWarningContainer,
                    modifier =
                        Modifier
                            .padding(top = 16.dp)
                            .fillMaxWidth()
                            .background(WaqtTheme.colors.warningContainer, RoundedCornerShape(14.dp))
                            .padding(14.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            Spacer(Modifier.height(24.dp))
        }
        Column(
            Modifier.padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (status == LocationStatus.DETECTING) {
                Box(Modifier.fillMaxWidth().height(56.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp),
                    )
                }
            } else {
                PrimaryButton(
                    stringResource(R.string.onboarding_use_my_location),
                    onUseMyLocation,
                    icon = WaqtIcons.MyLocation,
                )
            }
            SecondaryButton(stringResource(R.string.onboarding_choose_city), onChooseCity)
        }
    }
}

/** Mint map card with a pin, drawn from the SVG in OnboardLocation.html. */
@Composable
private fun MapIllustration(modifier: Modifier = Modifier) {
    val colors = WaqtTheme.colors
    Canvas(
        modifier.background(colors.primaryContainer, RoundedCornerShape(28.dp)),
    ) {
        val sx = size.width / 350f
        val sy = size.height / 260f
        val lineColor = colors.primaryText.copy(alpha = 0.25f)
        val stroke = Stroke(1.5.dp.toPx())

        fun p(
            x: Float,
            y: Float,
        ) = Offset(x * sx, y * sy)
        listOf(
            Path().apply {
                moveTo(0f, 70 * sy)
                cubicTo(80 * sx, 50 * sy, 120 * sx, 110 * sy, 200 * sx, 90 * sy)
                cubicTo(
                    280 * sx,
                    70 * sy,
                    320 * sx,
                    40 * sy,
                    350 * sx,
                    60 * sy,
                )
            },
            Path().apply {
                moveTo(0f, 170 * sy)
                cubicTo(60 * sx, 150 * sy, 140 * sx, 200 * sy, 210 * sx, 180 * sy)
                cubicTo(
                    280 * sx,
                    160 * sy,
                    300 * sx,
                    140 * sy,
                    350 * sx,
                    160 * sy,
                )
            },
            Path().apply {
                moveTo(120 * sx, 0f)
                cubicTo(130 * sx, 80 * sy, 100 * sx, 160 * sy, 130 * sx, 260 * sy)
            },
            Path().apply {
                moveTo(260 * sx, 0f)
                cubicTo(250 * sx, 90 * sy, 280 * sx, 170 * sy, 250 * sx, 260 * sy)
            },
        ).forEach { drawPath(it, lineColor, style = stroke) }
        drawCircle(colors.primary.copy(alpha = 0.08f), 80 * sx, p(175f, 130f))
        drawCircle(colors.primary.copy(alpha = 0.12f), 46 * sx, p(175f, 130f))
        val pin =
            Path().apply {
                moveTo(175 * sx, 156 * sy)
                cubicTo(175 * sx, 156 * sy, 201 * sx, 132 * sy, 201 * sx, 112 * sy)
                cubicTo(201 * sx, 97.6f * sy, 189.4f * sx, 86 * sy, 175 * sx, 86 * sy)
                cubicTo(160.6f * sx, 86 * sy, 149 * sx, 97.6f * sy, 149 * sx, 112 * sy)
                cubicTo(149 * sx, 132 * sy, 175 * sx, 156 * sy, 175 * sx, 156 * sy)
                close()
            }
        drawPath(pin, colors.primary)
        drawCircle(colors.accentOnDark, 9 * sx, p(175f, 112f))
    }
}
