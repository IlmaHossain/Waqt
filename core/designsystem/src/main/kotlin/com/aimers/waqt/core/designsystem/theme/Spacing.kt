// Spacing and fixed sizes from tokens.md (margins, gaps, touch target, bottom bar, hero
// and countdown ring), so screens use named values instead of magic numbers.

package com.aimers.waqt.core.designsystem.theme

import androidx.compose.ui.unit.dp

/** Spacing and fixed sizes from tokens.md ("Spacing & layout"). */
object WaqtSpacing {
    val gapSmall = 8.dp
    val gapMedium = 12.dp
    val gapLarge = 16.dp

    /** Side margin for cards. */
    val screenMargin = 16.dp

    /** Side margin for text blocks. */
    val textMargin = 20.dp

    /** Minimum touch target in code (designs show 44). */
    val minTouchTarget = 48.dp

    val bottomBarHeight = 80.dp
    val navIndicatorWidth = 56.dp
    val navIndicatorHeight = 30.dp

    val heroHeight = 372.dp
    val countdownRingSize = 150.dp
    val countdownRingStroke = 10.dp

    val iconInRow = 20.dp
    val iconBack = 22.dp
}
