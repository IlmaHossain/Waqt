// Corner radii from tokens.md: Material 3 shape slots plus Waqt-only shapes such as the
// hero's rounded bottom and the bottom-sheet top.

package com.aimers.waqt.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Corner radii from tokens.md:
 * extraSmall 10 = icon tile · small 14 = segmented track · medium 16 = primary button ·
 * large 24 = cards / grouped lists · extraLarge 28 = bottom sheet.
 */
val WaqtShapes =
    Shapes(
        extraSmall = RoundedCornerShape(10.dp),
        small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(28.dp),
    )

/** Shapes with no M3 slot. */
object WaqtExtraShapes {
    val heroBottom = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)
    val bottomSheetTop = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val segment = RoundedCornerShape(10.dp)
    val card = RoundedCornerShape(20.dp)
    val pill = RoundedCornerShape(percent = 50)
}
