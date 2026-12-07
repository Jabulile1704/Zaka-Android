package com.jabulile.zaka.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

private const val FIRST_MILLIS = 1100
private const val CHANGE_MILLIS = 600

/**
 * A fill that starts at zero and eases up to [target] when it first appears,
 * then eases to each new value as the figures change. Follows the system's
 * animation scale, so it is instant when animations are turned off.
 */
@Composable
fun animatedFill(target: Float, delayMillis: Int = 0): Float {
    val fill = remember { Animatable(0f) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(target) {
        fill.animateTo(
            targetValue = target,
            animationSpec = tween(
                durationMillis = if (first) FIRST_MILLIS else CHANGE_MILLIS,
                delayMillis = if (first) delayMillis else 0,
                easing = FastOutSlowInEasing,
            ),
        )
        first = false
    }
    return fill.value
}

/**
 * An amount that counts up from zero when it first appears, and from the old
 * figure to the new one when it changes. Animates a 0-to-1 progress rather
 * than the amount itself, so a large figure lands on exactly the right cents.
 */
@Composable
fun animatedAmount(target: Double): Double {
    val progress = remember { Animatable(0f) }
    var from by remember { mutableDoubleStateOf(0.0) }
    var to by remember { mutableDoubleStateOf(target) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(target) {
        if (!first) {
            from = from + (to - from) * progress.value
            progress.snapTo(0f)
        }
        to = target
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = if (first) FIRST_MILLIS else CHANGE_MILLIS,
                easing = FastOutSlowInEasing,
            ),
        )
        from = target
        first = false
    }
    val p = progress.value
    return if (p >= 1f) to else from + (to - from) * p
}
