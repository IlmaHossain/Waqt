// Time wheel for "Exact time", limited to the prayer's window (FR-ADH-03, UC-02 2a): one
// scrolling list of minutes laid out in hour : minute : AM/PM columns, so every visible
// choice is valid. TalkBack gets "earlier / later" actions instead of scrolling (NFR-12).

package com.aimers.waqt.feature.reminder.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.core.domain.model.AppLanguage
import com.aimers.waqt.core.ui.WaqtFormatter
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import kotlin.math.abs

private val ROW_HEIGHT = 44.dp

/**
 * @param times every selectable minute, in order.
 * @param selected index into [times].
 */
@Composable
fun TimeWheel(
    times: List<Instant>,
    selected: Int,
    zone: ZoneId,
    formatter: WaqtFormatter,
    label: String,
    earlierLabel: String,
    laterLabel: String,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState =
        rememberLazyListState(initialFirstVisibleItemIndex = selected.coerceIn(0, (times.size - 1).coerceAtLeast(0)))
    val scope = rememberCoroutineScope()
    // The item nearest the middle of the wheel (the highlighted row) is the selection.
    val centered by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val middle = (info.viewportStartOffset + info.viewportEndOffset) / 2
            info.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - middle) }?.index ?: selected
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress to centered }
            .distinctUntilChanged()
            .collect { (scrolling, index) ->
                if (!scrolling &&
                    index in times.indices &&
                    index != selected
                ) {
                    onSelect(index)
                }
            }
    }
    LaunchedEffect(selected) {
        if (!listState.isScrollInProgress &&
            selected != centered &&
            selected in times.indices
        ) {
            listState.scrollToItem(selected)
        }
    }

    fun move(by: Int): Boolean {
        val target = (selected + by).coerceIn(0, times.lastIndex)
        onSelect(target)
        scope.launch { listState.animateScrollToItem(target) }
        return true
    }

    val current = times.getOrNull(selected)
    Box(
        modifier
            .fillMaxWidth()
            .height(ROW_HEIGHT * 3)
            .background(MaterialTheme.colorScheme.background, RoundedCornerShape(20.dp))
            .clearAndSetSemantics {
                contentDescription = label
                stateDescription = current?.let { formatter.time(it, zone) }.orEmpty()
                customActions =
                    listOf(
                        CustomAccessibilityAction(earlierLabel) { move(-STEP_FOR_ACCESSIBILITY) },
                        CustomAccessibilityAction(laterLabel) { move(STEP_FOR_ACCESSIBILITY) },
                    )
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .height(ROW_HEIGHT - 4.dp)
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp)),
        )
        LazyColumn(
            state = listState,
            flingBehavior = rememberSnapFlingBehavior(listState),
            contentPadding = PaddingValues(vertical = ROW_HEIGHT),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(times.size) { index ->
                val local = times[index].atZone(zone).toLocalTime()
                val isCenter = index == centered
                val hour = (local.hour % 12).let { if (it == 0) 12 else it }
                val dayPart =
                    formatter.time(local).let { full ->
                        // English "4:30 PM" → "PM"; Bangla "বিকাল ৪:৩০" → "বিকাল".
                        if (formatter.language ==
                            AppLanguage.ENGLISH
                        ) {
                            full.substringAfter(' ')
                        } else {
                            full.substringBefore(' ')
                        }
                    }
                val big = if (isCenter) 26.sp else 16.sp
                val color = if (isCenter) MaterialTheme.colorScheme.onSurface else WaqtTheme.colors.disabled
                val weight = if (isCenter) FontWeight.Bold else FontWeight.Normal
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(ROW_HEIGHT),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        formatter.number(hour),
                        fontSize = big,
                        fontWeight = weight,
                        color = color,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(64.dp),
                    )
                    Text(
                        ":",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isCenter) color else Color.Transparent,
                    )
                    Text(
                        formatter.digits("%02d".format(local.minute)),
                        fontSize = big,
                        fontWeight = weight,
                        color = color,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(64.dp),
                    )
                    Text(
                        dayPart,
                        fontSize = if (isCenter) 20.sp else 16.sp,
                        fontWeight = weight,
                        color = color,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(72.dp),
                    )
                }
            }
        }
    }
}

private const val STEP_FOR_ACCESSIBILITY = 5
