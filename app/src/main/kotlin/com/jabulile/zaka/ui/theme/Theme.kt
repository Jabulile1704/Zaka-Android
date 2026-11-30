package com.jabulile.zaka.ui.theme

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
 * Material 3 Expressive, not a Liquid Glass impersonation.
 *
 * The iOS app is built on glass that refracts what is behind it; Android has
 * no such material and faking it is the clearest sign of a port. So the
 * information architecture carries over and the surface does not: expressive
 * colour, shape and motion.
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
        content = content,
    )
}

/** Colours Zaka needs that Material's scheme has no role for. */
object ZakaColors {
    val warning: Color
        @Composable get() = if (isSystemInDarkTheme()) ZakaWarningDark else ZakaWarningLight
}
