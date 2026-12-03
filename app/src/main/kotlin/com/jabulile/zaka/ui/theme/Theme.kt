package com.jabulile.zaka.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/**
 * Material 3 Expressive, on glass.
 *
 * The colour, shape and motion are Material's. The surface is the glass the
 * app's own design asks for, built the way Android can build it rather than
 * by imitating a backdrop filter — [Glass] explains what that means and where
 * it differs from the design.
 *
 * Dynamic colour is off by default, which is a deliberate reversal. Letting
 * the wallpaper choose is the Material default and it is usually right, but
 * this app's mark is a rand coin and its whole identity is that brass. On a
 * device with a blue wallpaper every chip, button and selected tab came out
 * lavender and nothing on screen agreed with the icon. [dynamicColor] remains
 * a parameter so a caller can ask for it, and previews and tests can pin it.
 */
@Composable
fun ZakaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        darkTheme -> ZakaDarkColors
        else -> ZakaLightColors
    }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        shapes = ZakaShapes,
        typography = ZakaTypography,
    ) {
        // The glass screens sit on a see-through Scaffold, and a transparent
        // container gives Material nothing to derive a content colour from,
        // so text with no colour of its own fell back to plain black: fine
        // on the light glass, unreadable on the dark. Every screen now
        // starts from the theme's own on-background colour instead.
        CompositionLocalProvider(
            LocalContentColor provides colorScheme.onBackground,
            content = content,
        )
    }
}

/** Colours Zaka needs that Material's scheme has no role for. */
object ZakaColors {
    val warning: Color
        @Composable get() = if (isSystemInDarkTheme()) ZakaWarningDark else ZakaWarningLight

    /** The design's green for good news: "R 618 left", "R 410 less". */
    val goodText: Color
        @Composable get() = if (isSystemInDarkTheme()) Color(0xFF88D6B8) else Color(0xFF00513B)

    /** The design's rust for over: "R 193 over budget". */
    val overText: Color
        @Composable get() = if (isSystemInDarkTheme()) Color(0xFFFFB59A) else Color(0xFF8A2A0A)

    /** The design's red for a bar that has run out. */
    val overBar: Color
        @Composable get() = if (isSystemInDarkTheme()) Color(0xFFF2B8B5) else Color(0xFFB3261E)
}
