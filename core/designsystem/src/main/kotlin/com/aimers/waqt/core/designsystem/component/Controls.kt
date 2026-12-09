// Interactive controls shared by several screens: the two-option segmented control
// (madhab, language, theme), primary and secondary buttons, radio indicator and the
// onboarding step dots (values from docs/design/html/*.html; touch targets >= 48 dp).

package com.aimers.waqt.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aimers.waqt.core.designsystem.theme.WaqtTheme

/**
 * Segmented control (track 12 dp radius, segments 9 dp). Each option may use its own text
 * style, e.g. the Bangla option rendered in Hind Siliguri.
 */
@Composable
fun WaqtSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    groupLabel: String? = null,
    optionStyles: List<TextStyle?> = emptyList(),
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                .padding(4.dp)
                .selectableGroup()
                .then(if (groupLabel != null) Modifier.semantics { contentDescription = groupLabel } else Modifier),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // Selected segment: white in light mode, #2A3430 (outlineVariant) in dark (SettingsDark.html).
        val selectedBackground =
            if (WaqtTheme.colors.isDark) WaqtTheme.colors.outlineVariant else MaterialTheme.colorScheme.surface
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .background(if (selected) selectedBackground else Color.Transparent, RoundedCornerShape(9.dp))
                        .selectable(selected = selected, role = Role.RadioButton, onClick = { onSelect(index) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style =
                        (optionStyles.getOrNull(index) ?: MaterialTheme.typography.titleSmall)
                            .copy(fontSize = MaterialTheme.typography.titleSmall.fontSize),
                    color =
                        if (selected) {
                            WaqtTheme.colors.primaryStrongText
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                )
            }
        }
    }
}

/** Full-width filled button, 56 dp tall, 18 dp radius. */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
        shape = RoundedCornerShape(18.dp),
        colors =
            ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

/** Full-width outlined button on a white surface, 52 dp tall. */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = onClick,
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        colors =
            ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

/** 22 dp radio circle: thick primary ring when selected, thin grey ring otherwise. */
@Composable
fun RadioIndicator(
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .size(22.dp)
            .border(
                width = if (selected) 7.dp else 2.dp,
                color = if (selected) WaqtTheme.colors.primaryText else WaqtTheme.colors.disabled,
                shape = CircleShape,
            ),
    )
}

/** Onboarding progress: a 24 dp pill for the current step, 6 dp dots for the others. */
@Composable
fun StepDots(
    current: Int,
    total: Int,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(total) { index ->
            Box(
                Modifier
                    .size(width = if (index == current) 24.dp else 6.dp, height = 6.dp)
                    .background(if (index <= current) activeColor else inactiveColor, RoundedCornerShape(6.dp)),
            )
        }
    }
}
