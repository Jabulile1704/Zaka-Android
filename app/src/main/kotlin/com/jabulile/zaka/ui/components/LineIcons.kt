package com.jabulile.zaka.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * The design's own line icons, stroked rather than filled.
 *
 * Taken path for path from the Claude Design canvas, on its 24-unit grid, so
 * the navigation bar and the header buttons draw exactly what the mock-ups
 * do. Material's filled icons were close in meaning and wrong in weight: a
 * solid receipt next to a hairline border reads as two different apps.
 *
 * Drawn in black and tinted by whoever uses them, which is how Icon colours a
 * vector whether it is filled or stroked.
 */
object LineIcons {
    val Expenses: ImageVector = line("Expenses", "M4 6h16M4 12h16M4 18h10")

    val Insights: ImageVector = line("Insights", "M5 20V10M12 20V4M19 20v-7")

    val Budgets: ImageVector = line(
        "Budgets",
        // A circle of radius 8, as two arcs, and the hand.
        "M12 4a8 8 0 1 1 0 16a8 8 0 1 1 0 -16",
        "M12 4v8l5.5 5.5",
    )

    val Cards: ImageVector = line(
        "Cards",
        // An 18 by 13 rectangle with radius 3 corners, and the stripe.
        "M6 6h12a3 3 0 0 1 3 3v7a3 3 0 0 1 -3 3h-12a3 3 0 0 1 -3 -3v-7a3 3 0 0 1 3 -3z",
        "M3 10h18",
    )

    val Plus: ImageVector = line("Plus", "M12 5v14M5 12h14", width = 2.2f)

    val Close: ImageVector = line("Close", "M6 6l12 12M18 6L6 18", width = 2.2f)

    val Brightness: ImageVector = line(
        "Brightness",
        "M12 3v3M12 18v3M3 12h3M18 12h3",
        "M12 8a4 4 0 1 1 0 8a4 4 0 1 1 0 -8",
    )

    val Previous: ImageVector = line("Previous", "M15 6l-6 6l6 6", width = 2.2f)

    val Next: ImageVector = line("Next", "M9 6l6 6l-6 6", width = 2.2f)

    /** Two sliders, for settings. */
    val Settings: ImageVector = line(
        "Settings",
        "M4 7h9M17 7h3M4 17h3M11 17h9",
        "M15 5a2 2 0 1 1 0 4a2 2 0 1 1 0 -4",
        "M9 15a2 2 0 1 1 0 4a2 2 0 1 1 0 -4",
    )

    val Lock: ImageVector = line(
        "Lock",
        "M6 11h12v9H6z",
        "M8.5 11V8a3.5 3.5 0 0 1 7 0v3",
    )

    private fun line(name: String, vararg paths: String, width: Float = 2f): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            paths.forEach { data ->
                addPath(
                    pathData = addPathNodes(data),
                    fill = null,
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = width,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()
}
