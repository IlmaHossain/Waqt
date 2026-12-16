// Labels and the explanation sheet for each prayer's preferred, makruh and excuse-only times
// (FR-PT-09), shared by Home, the reminder editor and the monthly table. Times that a scholar
// has not confirmed yet read "about …" and the sheet says so in a friendly note.

package com.aimers.waqt.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aimers.waqt.core.designsystem.icon.WaqtIcons
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.core.domain.model.PrayerVirtue
import com.aimers.waqt.core.domain.model.VirtueBoundary
import com.aimers.waqt.core.domain.model.VirtueKind
import com.aimers.waqt.core.domain.model.VirtueMarker
import java.time.ZoneId

/** "Makruh from 4:47 PM", or "Makruh from about 4:47 PM" when a scholar has not confirmed it. */
@Composable
fun VirtueMarker.label(
    formatter: WaqtFormatter,
    zone: ZoneId,
): String {
    val time = formatter.time(at, zone)
    val (confirmed, approximate) =
        when (kind) {
            VirtueKind.PREFERRED_UNTIL -> R.string.virtue_preferred_until to R.string.virtue_preferred_until_approx
            VirtueKind.MAKRUH_FROM -> R.string.virtue_makruh_from to R.string.virtue_makruh_from_approx
            VirtueKind.EXCUSE_ONLY_FROM -> R.string.virtue_excuse_from to R.string.virtue_excuse_from_approx
        }
    return stringResource(if (needsScholarReview) approximate else confirmed, time)
}

/** One line for a prayer row, e.g. "Preferred until 9:29 PM · Makruh from 11:38 PM"; null if none. */
@Composable
fun PrayerVirtue.summary(
    formatter: WaqtFormatter,
    zone: ZoneId,
): String? = markers.takeIf { it.isNotEmpty() }?.map { it.label(formatter, zone) }?.joinToString(" · ")

/** What the boundary means, in plain words. */
@Composable
fun VirtueBoundary.explanation(formatter: WaqtFormatter): String =
    when (this) {
        is VirtueBoundary.SunAltitudeBeforeSunset -> stringResource(R.string.virtue_rule_yellowing)
        is VirtueBoundary.SunAltitudeAfterSunset -> stringResource(R.string.virtue_rule_stars)
        is VirtueBoundary.MinutesBeforeSunrise ->
            stringResource(R.string.virtue_rule_before_sunrise, formatter.number(minutes.toInt()))
        is VirtueBoundary.MinutesAfterSunset ->
            stringResource(R.string.virtue_rule_after_sunset, formatter.number(minutes.toInt()))
        is VirtueBoundary.MinutesBeforeNextFajr ->
            stringResource(R.string.virtue_rule_before_fajr, formatter.number(minutes.toInt()))
        is VirtueBoundary.NightFraction ->
            stringResource(if (denominator == 2) R.string.virtue_rule_night_half else R.string.virtue_rule_night_third)
        VirtueBoundary.DoubleShadow -> stringResource(R.string.virtue_rule_double_shadow)
    }

/** The friendly "waiting for a scholar's check" card; shown wherever an "about" time appears. */
@Composable
fun ScholarReviewNote(modifier: Modifier = Modifier) {
    val colors = WaqtTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .background(colors.warningContainer, RoundedCornerShape(14.dp))
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            WaqtIcons.Info,
            contentDescription = null,
            tint = colors.onWarningContainer,
            modifier = Modifier.size(20.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(R.string.virtue_scholar_title),
                style = MaterialTheme.typography.titleSmall,
                color = colors.onWarningContainer,
            )
            Text(
                stringResource(R.string.virtue_scholar_note),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onWarningContainer,
            )
        }
    }
}

/**
 * Bottom sheet explaining one prayer's preferred / makruh / excuse-only times: each time with
 * its rule, that the prayer still counts, and the scholar note when any time is approximate.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerVirtueSheet(
    title: String,
    virtue: PrayerVirtue,
    zone: ZoneId,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        PrayerVirtueSheetContent(title, virtue, zone)
    }
}

/** The sheet's content, stateless so it can be tested without the sheet window. */
@Composable
fun PrayerVirtueSheetContent(
    title: String,
    virtue: PrayerVirtue,
    zone: ZoneId,
) {
    val formatter = rememberWaqtFormatter()
    Column(
        Modifier
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        virtue.markers.forEach { marker ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    marker.label(formatter, zone),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    marker.rule.explanation(formatter),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            stringResource(R.string.virtue_still_valid),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (virtue.markers.any { it.needsScholarReview }) ScholarReviewNote()
    }
}
