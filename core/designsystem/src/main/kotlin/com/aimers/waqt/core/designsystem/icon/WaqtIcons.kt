// Waqt's outline icons, built from the inline SVG paths in docs/design/html (24 × 24
// viewport, 2 dp stroke, round caps and joins, per tokens.md "Icons"). Tint them with
// Icon(tint = …); the stroke colour here is a placeholder that Icon replaces.

package com.aimers.waqt.core.designsystem.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

object WaqtIcons {
    val Location: ImageVector by lazy {
        icon("location", "M12 22s7-6.5 7-12a7 7 0 1 0-14 0c0 5.5 7 12 7 12z", circle(12f, 10f, 2.5f))
    }
    val Bell: ImageVector by lazy { icon("bell", BELL_BODY, BELL_CLAPPER) }
    val BellRinging: ImageVector by lazy {
        icon("bell_ringing", BELL_BODY, BELL_CLAPPER, "M2 8c0-2.2.7-4.3 2-6", "M22 8a10 10 0 0 0-2-6")
    }
    val BellOff: ImageVector by lazy {
        icon(
            "bell_off",
            "M8.7 3A6 6 0 0 1 18 8a21.3 21.3 0 0 0 .6 5",
            "M17 17H3s3-2 3-9a4.67 4.67 0 0 1 .3-1.7",
            BELL_CLAPPER,
            "m2 2 20 20",
        )
    }
    val Alarm: ImageVector by lazy { icon("alarm", circle(12f, 13f, 8f), "M12 9v4l2 2", "M5 3 2 6", "m22 6-3-3") }
    val Clock: ImageVector by lazy { icon("clock", circle(12f, 12f, 9f), "M12 7v5l3 2") }
    val Compass: ImageVector by lazy { icon("compass", circle(12f, 12f, 9f), "m15.5 8.5-2 5-5 2 2-5z") }
    val Calendar: ImageVector by lazy { icon("calendar", roundRect(3f, 5f, 18f, 16f, 3f), "M3 10h18M8 3v4M16 3v4") }
    val Settings: ImageVector by lazy { icon("settings", circle(12f, 12f, 3f), GEAR) }
    val Back: ImageVector by lazy { icon("back", "m15 6-6 6 6 6") }
    val Chevron: ImageVector by lazy { icon("chevron", "m9 6 6 6-6 6") }
    val Search: ImageVector by lazy { icon("search", circle(11f, 11f, 7f), "m20 20-4-4") }
    val MyLocation: ImageVector by lazy {
        icon("my_location", circle(12f, 12f, 3f), "M12 2v3M12 19v3M2 12h3M19 12h3", circle(12f, 12f, 7f))
    }
    val Warning: ImageVector by lazy {
        icon(
            "warning",
            "M12 9v4M12 17h.01",
            "M10.3 3.9 1.8 18a2 2 0 0 0 1.7 3h17a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0z",
        )
    }
    val Info: ImageVector by lazy {
        icon("info", "M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20z", "M12 16v-4M12 8h.01")
    }
    val Minus: ImageVector by lazy { icon("minus", "M5 12h14") }
    val Plus: ImageVector by lazy { icon("plus", "M12 5v14M5 12h14") }
    val Close: ImageVector by lazy { icon("close", "M6 6l12 12M18 6 6 18") }

    /** Crescent and star from the welcome screen (48 × 48 viewport). */
    val Crescent: ImageVector by lazy {
        icon(
            "crescent",
            "M30 8a16 16 0 1 0 10 26A13 13 0 0 1 30 8z",
            "m36 12 1.5 3 3 1.5-3 1.5-1.5 3-1.5-3-3-1.5 3-1.5z",
            viewport = 48f,
        )
    }

    private const val BELL_BODY = "M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9"
    private const val BELL_CLAPPER = "M10.3 21a1.94 1.94 0 0 0 3.4 0"
    private const val GEAR =
        "M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 " +
            "1.65 1.65 0 0 0-1 1.51V21a2 2 0 1 1-4 0v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06" +
            "a2 2 0 1 1-2.83-2.83l.06-.06A1.65 1.65 0 0 0 4.6 15a1.65 1.65 0 0 0-1.51-1H3a2 2 0 1 1 0-4h.09" +
            "A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06" +
            "A1.65 1.65 0 0 0 9 4.6" +
            "a1.65 1.65 0 0 0 1-1.51V3a2 2 0 1 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06" +
            "a2 2 0 1 1 2.83 2.83l-.06.06A1.65 1.65 0 0 0 19.4 9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 1 1 0 4h-.09" +
            "a1.65 1.65 0 0 0-1.51 1z"

    private fun circle(
        cx: Float,
        cy: Float,
        r: Float,
    ) = "M${cx - r} ${cy}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0z"

    private fun roundRect(
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        r: Float,
    ) = "M${x + r} ${y}h${w - 2 * r}a$r $r 0 0 1 $r ${r}v${h - 2 * r}a$r $r 0 0 1 ${-r} $r" +
        "h${-(w - 2 * r)}a$r $r 0 0 1 ${-r} ${-r}v${-(h - 2 * r)}a$r $r 0 0 1 $r ${-r}z"

    private fun icon(
        name: String,
        vararg paths: String,
        viewport: Float = 24f,
    ): ImageVector =
        ImageVector
            .Builder(
                name = name,
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = viewport,
                viewportHeight = viewport,
            ).apply {
                paths.forEach { d ->
                    addPath(
                        pathData = PathParser().parsePathString(d).toNodes(),
                        stroke = SolidColor(Color.Black),
                        strokeLineWidth = 2f,
                        strokeLineCap = StrokeCap.Round,
                        strokeLineJoin = StrokeJoin.Round,
                    )
                }
            }.build()
}
