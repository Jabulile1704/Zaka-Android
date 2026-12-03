package com.jabulile.zaka.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * The glass look from the redesign.
 *
 * Android has no backdrop blur that works from API 26, so "glass" here is a
 * frosted, translucent surface with a bright rim and a soft highlight, laid
 * over the warm brass-and-green glow that [zakaGlow] paints behind every
 * screen. The glow is what the glass is seen against; without it the panels
 * would just look like pale cards.
 *
 * Opacity is kept high enough that every amount on a panel still passes
 * contrast against the brightest part of the glow beneath it.
 */

private val Brass = Color(0xFFF0C04E)
private val Mint = Color(0xFF88D6B8)
private val Apricot = Color(0xFFF0B98A)

/** The glass panels' standard corner. */
val GlassShape: Shape = RoundedCornerShape(28.dp)

/**
 * Paints Zaka's ambient glow: a brass bloom top right, a mint one lower left
 * and a faint apricot one at the foot. Use it on a screen's root; it draws
 * behind whatever the screen holds and costs no layout.
 */
@Composable
fun Modifier.zakaGlow(): Modifier {
    val dark = isSystemInDarkTheme()
    val strength = if (dark) .22f else .55f
    return this.drawBehind {
        fun bloom(color: Color, centre: Offset, radius: Float) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = strength), Color.Transparent),
                    center = centre,
                    radius = radius,
                ),
                radius = radius,
                center = centre,
            )
        }
        val w = size.width
        val h = size.height
        bloom(Brass, Offset(w * .95f, h * .04f), w * .95f)
        bloom(Mint, Offset(w * .02f, h * .55f), w * .85f)
        bloom(Apricot, Offset(w * .6f, h * 1.02f), w * .8f)
    }
}

/**
 * A frosted glass surface in [shape]: translucent fill, a light rim and a
 * soft shadow. Apply it before padding, so the padding sits inside the glass.
 */
@Composable
fun Modifier.glass(
    shape: Shape = GlassShape,
    elevation: Dp = 10.dp,
): Modifier {
    val dark = isSystemInDarkTheme()
    val fill = if (dark) Color(0xFF2B2722).copy(alpha = .72f) else Color(0xFFFFFDF8).copy(alpha = .72f)
    val sheen = if (dark) Color.White.copy(alpha = .06f) else Color.White.copy(alpha = .55f)
    val rim = if (dark) Color.White.copy(alpha = .14f) else Color.White.copy(alpha = .85f)
    val shadow = if (dark) Color.Black.copy(alpha = .5f) else Color(0xFF3C2800).copy(alpha = .22f)
    return this
        .shadow(elevation, shape, clip = false, ambientColor = shadow, spotColor = shadow)
        .clip(shape)
        .background(fill)
        .background(Brush.verticalGradient(listOf(sheen, Color.Transparent)))
        .border(1.dp, rim, shape)
}

/** A glass panel holding [content]. */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = GlassShape,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = modifier.glass(shape), content = content)
}

/**
 * The shape for one row of a grouped glass list: the first row rounds its
 * top, the last its bottom, a lone row both.
 */
fun groupedShape(first: Boolean, last: Boolean, radius: Dp = 24.dp): Shape =
    RoundedCornerShape(
        topStart = if (first) radius else 0.dp,
        topEnd = if (first) radius else 0.dp,
        bottomStart = if (last) radius else 0.dp,
        bottomEnd = if (last) radius else 0.dp,
    )
