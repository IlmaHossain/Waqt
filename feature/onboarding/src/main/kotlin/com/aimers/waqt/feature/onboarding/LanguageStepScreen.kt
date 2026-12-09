// Onboarding step 1 (OnboardLanguage.png): bilingual welcome on the dark hero and a sheet to
// pick Bangla or English (FR-ONB-02). The button and hint are shown in the language being
// picked, before it is applied.

package com.aimers.waqt.feature.onboarding

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aimers.waqt.core.designsystem.component.PrimaryButton
import com.aimers.waqt.core.designsystem.component.RadioIndicator
import com.aimers.waqt.core.designsystem.component.StepDots
import com.aimers.waqt.core.designsystem.icon.WaqtIcons
import com.aimers.waqt.core.designsystem.theme.HindSiliguriFontFamily
import com.aimers.waqt.core.designsystem.theme.InterFontFamily
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.core.domain.model.AppLanguage
import com.aimers.waqt.core.ui.rememberWaqtFormatter
import java.util.Locale

@Composable
fun LanguageStepScreen(
    selected: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = WaqtTheme.colors
    Box(
        modifier
            .fillMaxSize()
            .background(colors.hero),
    ) {
        WelcomePattern(Modifier.fillMaxSize())
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(start = 24.dp, end = 24.dp, top = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val formatter = rememberWaqtFormatter()
                val stepLabel = stringResource(R.string.onboarding_step_a11y, formatter.number(1), formatter.number(3))
                StepDots(
                    0,
                    3,
                    colors.accentOnDark,
                    Color.White.copy(alpha = 0.3f),
                    Modifier.semantics {
                        contentDescription =
                            stepLabel
                    },
                )
                Text(
                    formatter.digits("1 / 3"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.6f),
                )
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 56.dp, bottom = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .size(104.dp)
                        .background(colors.accentOnDark.copy(alpha = 0.14f), RoundedCornerShape(32.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        WaqtIcons.Crescent,
                        contentDescription = null,
                        tint = colors.accentOnDark,
                        modifier = Modifier.size(56.dp),
                    )
                }
                Text(
                    stringResource(R.string.onboarding_salam),
                    style = WaqtTheme.textStyles.arabic,
                    color = colors.accentPaleText,
                    modifier = Modifier.padding(top = 24.dp),
                )
                Text(
                    stringResource(R.string.onboarding_welcome_en),
                    style =
                        TextStyle(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 28.sp,
                            lineHeight = 34.sp,
                        ),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp, start = 24.dp, end = 24.dp),
                )
                Text(
                    stringResource(R.string.onboarding_welcome_bn),
                    style =
                        TextStyle(
                            fontFamily = HindSiliguriFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 18.sp,
                        ),
                    color = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            Spacer(Modifier.weight(1f))
            LanguageSheet(selected, onSelect, onContinue)
        }
    }
}

@Composable
private fun LanguageSheet(
    selected: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    onContinue: () -> Unit,
) {
    val inSelected = localizedStrings(selected)
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column {
            Text(
                stringResource(R.string.onboarding_choose_language_en),
                style = TextStyle(fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 17.sp),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                stringResource(R.string.onboarding_choose_language_bn),
                style = TextStyle(fontFamily = HindSiliguriFontFamily, fontSize = 14.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LanguageOption(
                selected = selected == AppLanguage.BANGLA,
                tile = "অ",
                title = stringResource(R.string.onboarding_bangla_title),
                subtitle = stringResource(R.string.onboarding_bangla_subtitle),
                fontFamily = HindSiliguriFontFamily,
                onClick = { onSelect(AppLanguage.BANGLA) },
            )
            LanguageOption(
                selected = selected == AppLanguage.ENGLISH,
                tile = "Aa",
                title = stringResource(R.string.onboarding_english_title),
                subtitle = stringResource(R.string.onboarding_english_subtitle),
                fontFamily = InterFontFamily,
                onClick = { onSelect(AppLanguage.ENGLISH) },
            )
        }
        PrimaryButton(text = inSelected.continueLabel, onClick = onContinue, modifier = Modifier.padding(top = 8.dp))
        Text(
            inSelected.changeLater,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Normal),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun LanguageOption(
    selected: Boolean,
    tile: String,
    title: String,
    subtitle: String,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    onClick: () -> Unit,
) {
    val colors = WaqtTheme.colors
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .background(if (selected) colors.selectedContainer else MaterialTheme.colorScheme.surface, shape)
            .border(if (selected) BorderStroke(2.dp, colors.primaryText) else BorderStroke(1.dp, colors.outline), shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier
                .size(40.dp)
                .background(colors.surfaceVariant, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                tile,
                style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp),
                color = colors.primaryText,
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontSize = 17.sp),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = fontFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        RadioIndicator(selected)
    }
}

private data class SelectedLanguageStrings(
    val continueLabel: String,
    val changeLater: String,
)

/** Reads two strings in [language] even though the app is still in the old language. */
@Composable
private fun localizedStrings(language: AppLanguage): SelectedLanguageStrings {
    val context = LocalContext.current
    val currentConfig = LocalConfiguration.current
    return remember(language, context, currentConfig) {
        val config =
            Configuration(currentConfig).apply {
                setLocale(if (language == AppLanguage.BANGLA) Locale.forLanguageTag("bn") else Locale.ENGLISH)
            }
        val localized = context.createConfigurationContext(config).resources
        SelectedLanguageStrings(
            continueLabel = localized.getString(R.string.onboarding_continue),
            changeLater = localized.getString(R.string.onboarding_change_later),
        )
    }
}

/** Faint circles and an eight-point star behind the welcome text (7% white). */
@Composable
private fun WelcomePattern(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val scale = size.width / 390f
        val color = Color.White.copy(alpha = 0.07f)
        val stroke = Stroke(1.dp.toPx())
        val center = Offset(195f * scale, 210f * scale)
        drawCircle(color, 120f * scale, center, style = stroke)
        drawCircle(color, 170f * scale, center, style = stroke)
        val path =
            Path().apply {
                val points =
                    listOf(
                        195f to 60f,
                        229f to 136f,
                        305f to 170f,
                        229f to 204f,
                        195f to 280f,
                        161f to 204f,
                        85f to 170f,
                        161f to 136f,
                    )
                points.forEachIndexed { i, (x, y) ->
                    if (i ==
                        0
                    ) {
                        moveTo(x * scale, (y + 40f) * scale)
                    } else {
                        lineTo(x * scale, (y + 40f) * scale)
                    }
                }
                close()
            }
        drawPath(path, color, style = stroke)
    }
}
