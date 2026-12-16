// Onboarding step 3 (OnboardMethod.png): the recommended method for the country with a
// "Change" link (FR-ONB-03), Hanafi / Shafi'i cards, and a live preview of today's five
// times that updates when the madhab changes (FR-ONB-04).

package com.aimers.waqt.feature.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aimers.waqt.core.designsystem.component.PrimaryButton
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.core.domain.model.AppLanguage
import com.aimers.waqt.core.domain.model.Madhab
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.ui.anglesDescription
import com.aimers.waqt.core.ui.label
import com.aimers.waqt.core.ui.rememberWaqtFormatter
import com.aimers.waqt.core.ui.titleRes
import com.aimers.waqt.feature.onboarding.components.OnboardingHeader

@Composable
fun MethodStepScreen(
    state: OnboardingUiState,
    onShown: () -> Unit,
    onBack: () -> Unit,
    onChangeMethod: () -> Unit,
    onSelectMadhab: (Madhab) -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(Unit) { onShown() }
    val formatter = rememberWaqtFormatter()
    val colors = WaqtTheme.colors
    val country = state.location?.countryCode?.let(formatter::countryName)
    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        OnboardingHeader(step = 2, onBack = onBack)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp)) {
                Text(
                    stringResource(R.string.onboarding_method_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    if (country !=
                        null
                    ) {
                        stringResource(R.string.onboarding_method_body, country)
                    } else {
                        stringResource(R.string.onboarding_method_body_generic)
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            // Recommended method card
            Row(
                Modifier
                    .padding(start = 20.dp, end = 20.dp, top = 18.dp)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
                    .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    if (state.recommended?.method == state.settings.method) {
                        Text(
                            stringResource(R.string.onboarding_recommended).let {
                                if (formatter.language ==
                                    AppLanguage.ENGLISH
                                ) {
                                    it.uppercase()
                                } else {
                                    it
                                }
                            },
                            style =
                                MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                ),
                            color = colors.onAccentContainer,
                            modifier =
                                Modifier
                                    .background(colors.accentContainer, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Text(
                        stringResource(state.settings.method.titleRes()),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    Text(
                        anglesDescription(state.settings.method, state.settings, formatter),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = onChangeMethod, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(
                        stringResource(R.string.onboarding_change),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.primaryText,
                    )
                }
            }
            Text(
                stringResource(R.string.onboarding_madhab_title),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier =
                    Modifier
                        .padding(start = 24.dp, end = 24.dp, top = 20.dp)
                        .semantics { heading() },
            )
            // Four schools in a 2 × 2 grid (FR-PT-03); one selectable group for TalkBack.
            Column(
                Modifier
                    .padding(start = 20.dp, end = 20.dp, top = 10.dp)
                    .selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Madhab.entries.chunked(2).forEach { pair ->
                    Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pair.forEach { madhab ->
                            MadhabCard(
                                madhab = madhab,
                                selected = state.settings.madhab == madhab,
                                onClick = { onSelectMadhab(madhab) },
                                modifier =
                                    Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                            )
                        }
                    }
                }
            }
            state.preview?.let { preview ->
                Column(
                    Modifier
                        .padding(start = 20.dp, end = 20.dp, top = 16.dp)
                        .fillMaxWidth()
                        .background(colors.hero, RoundedCornerShape(20.dp))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    val city = state.location?.name?.forLanguage(formatter.language)
                    Text(
                        if (city !=
                            null
                        ) {
                            stringResource(R.string.onboarding_preview_title, city)
                        } else {
                            stringResource(R.string.onboarding_preview_title_generic)
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = Color.White.copy(alpha = 0.7f),
                    )
                    Row(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                        Prayer.obligatory.forEach { prayer ->
                            val highlight = prayer == Prayer.ASR
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    prayer.label(),
                                    style =
                                        MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Normal,
                                        ),
                                    color = if (highlight) colors.accentOnDark else Color.White.copy(alpha = 0.65f),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                )
                                Text(
                                    formatter.timeShort(preview[prayer].start, preview.zoneId),
                                    style =
                                        MaterialTheme.typography.titleSmall.copy(
                                            fontSize = 14.sp,
                                            fontWeight = if (highlight) FontWeight.Bold else FontWeight.SemiBold,
                                        ),
                                    color = if (highlight) colors.accentOnDark else Color.White,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
        PrimaryButton(
            text = stringResource(R.string.onboarding_finish),
            onClick = onFinish,
            enabled = state.location != null,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        )
    }
}

@Composable
private fun MadhabCard(
    madhab: Madhab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = WaqtTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .heightIn(min = 150.dp)
            .background(if (selected) colors.selectedContainer else MaterialTheme.colorScheme.surface, shape)
            .border(if (selected) BorderStroke(2.dp, colors.primaryText) else BorderStroke(1.dp, colors.outline), shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ShadowIllustration(longShadow = madhab.asrShadowFactor == 2)
        Text(
            stringResource(madhab.titleRes()),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            stringResource(
                if (madhab.asrShadowFactor == 2) {
                    R.string.onboarding_hanafi_detail
                } else {
                    R.string.onboarding_shafi_detail
                },
            ),
            style =
                MaterialTheme.typography.labelSmall.copy(
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Normal,
                ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Stick, sun and shadow: the shadow is twice the stick (Hanafi) or equal to it (Shafi'i). */
@Composable
private fun ShadowIllustration(longShadow: Boolean) {
    val colors = WaqtTheme.colors
    Canvas(Modifier.size(width = 64.dp, height = 40.dp)) {
        val s = size.width / 64f
        drawLine(colors.outline, Offset(4 * s, 36 * s), Offset(60 * s, 36 * s), 2 * s)
        drawLine(colors.primaryText, Offset(12 * s, 36 * s), Offset(12 * s, 14 * s), 3 * s, StrokeCap.Round)
        drawLine(
            colors.accent,
            Offset(12 * s, 36 * s),
            Offset((if (longShadow) 56 else 34) * s, 36 * s),
            4 * s,
            StrokeCap.Round,
        )
        drawCircle(colors.accentOnDark, 5 * s, Offset(56 * s, 8 * s))
    }
}
