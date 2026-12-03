package com.jabulile.zaka.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The frosted surface the whole app is drawn on.
 *
 * This reverses what the theme used to say. Zaka deliberately refused to
 * imitate glass, on the grounds that Android has no material that refracts
 * what is behind it and that faking it is the clearest sign of an iOS port.
 * The design this implements asks for glass throughout, so glass it is — but
 * built the way Android can actually build it, not by pretending a CSS
 * backdrop filter exists.
 *
 * What CSS does with `backdrop-filter: blur(22px)` has no equivalent here:
 * Compose's `Modifier.blur` blurs the composable's own content, not what is
 * behind it, and a true backdrop blur needs either API 31's `RenderEffect`
 * plumbing or a third-party library. Neither is necessary, because of what is
 * actually behind the glass in this design: a flat cream ground and two very
 * soft colour orbs. Blurring that produces almost exactly the same pixels as
 * not blurring it. So the glass here is translucency, a white hairline and a
 * soft shadow over [ZakaOrbs], which reads the same to the eye.
 *
 * The one place it differs is the navigation bar, which floats over a
 * scrolling list with sharp text behind it. [GlassLevel.Floating] is more
 * opaque for exactly that reason: without a real blur, type showing through
 * type is unreadable rather than frosted.
 */
@Immutable
enum class GlassLevel {
    /** A card in the page flow, over the ground and the orbs. */
    Card,

    /** A bar or sheet that floats over scrolling content. More opaque. */
    Floating,
}

object Glass {
    /** The warm off-white the panels are tinted with. */
    private val LightTint = Color(0xFFFFFDF8)
    private val DarkTint = Color(0xFF262219)

    @Composable
    fun tint(level: GlassLevel): Color {
        val dark = isSystemInDarkTheme()
        val base = if (dark) DarkTint else LightTint
        val alpha = when (level) {
            GlassLevel.Card -> if (dark) 0.52f else 0.55f
            // Enough body to keep list text from reading through the bar.
            GlassLevel.Floating -> if (dark) 0.90f else 0.88f
        }
        return base.copy(alpha = alpha)
    }

    /** The lit top edge that sells a pane of glass more than the blur does. */
    @Composable
    fun border(): BorderStroke {
        val dark = isSystemInDarkTheme()
        return BorderStroke(
            width = 1.dp,
            color = if (dark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.60f),
        )
    }

    /**
     * Deliberately faint.
     *
     * A shadow under a translucent surface is not under it at all: it shows
     * through the glass as a dark rim with a lighter middle, which on screen
     * reads as a second, smaller panel inside the first. At this alpha the
     * shadow still lifts the panel off the ground without being visible
     * through it.
     */
    @Composable
    fun shadowColor(): Color =
        if (isSystemInDarkTheme()) {
            Color.Black.copy(alpha = 0.30f)
        } else {
            Color(0xFF3C2800).copy(alpha = 0.22f)
        }
}

/**
 * One frosted panel.
 *
 * [shape] defaults to a 24dp radius, which is the card radius throughout the
 * design; the bigger panels ask for 28 or 32 explicitly.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    level: GlassLevel = GlassLevel.Card,
    elevation: Dp = 6.dp,
    content: @Composable () -> Unit,
) {
    val shadow = Glass.shadowColor()
    Surface(
        modifier = modifier.shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = shadow,
            spotColor = shadow,
        ),
        shape = shape,
        color = Glass.tint(level),
        border = Glass.border(),
        content = content,
    )
}

/**
 * The two soft colour orbs every screen is lit by.
 *
 * Drawn as radial gradients rather than blurred circles: a radial gradient to
 * transparent *is* a blurred circle, without the cost of an actual blur pass
 * on every frame. [spots] are expressed in fractions of the screen so the
 * same arrangement holds on a phone and a tablet.
 */
@Immutable
data class Orb(
    /** Centre, as a fraction of width and height. May sit outside 0..1. */
    val x: Float,
    val y: Float,
    /** Radius as a fraction of the screen's width. */
    val radius: Float,
    val color: Color,
    val alpha: Float = 0.45f,
)

object ZakaOrbColors {
    val Gold = Color(0xFFF0C04E)
    val Mint = Color(0xFF88D6B8)
}

/** The arrangement the four tabs share: gold top right, mint low left. */
val DefaultOrbs = listOf(
    Orb(x = 1.05f, y = -0.02f, radius = 0.62f, color = ZakaOrbColors.Gold, alpha = 0.45f),
    Orb(x = -0.12f, y = 0.50f, radius = 0.56f, color = ZakaOrbColors.Mint, alpha = 0.45f),
)

/** Gold low left, mint high right: the arrangement Insights and Budget use. */
val WarmOrbs = listOf(
    Orb(x = -0.05f, y = 0.18f, radius = 0.70f, color = ZakaOrbColors.Gold, alpha = 0.55f),
    Orb(x = 1.10f, y = 0.26f, radius = 0.55f, color = ZakaOrbColors.Mint, alpha = 0.55f),
)

@Composable
fun ZakaOrbs(
    modifier: Modifier = Modifier,
    orbs: List<Orb> = DefaultOrbs,
) {
    // The orbs are lighting, not information: at full strength on a dark
    // ground they glow like neon, so they are pulled well back there.
    val strength = if (isSystemInDarkTheme()) 0.38f else 1f
    Canvas(modifier = modifier.fillMaxSize()) {
        orbs.forEach { orb ->
            val radius = size.width * orb.radius
            val centre = Offset(x = size.width * orb.x, y = size.height * orb.y)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        orb.color.copy(alpha = orb.alpha * strength),
                        orb.color.copy(alpha = 0f),
                    ),
                    center = centre,
                    radius = radius,
                ),
                radius = radius,
                center = centre,
            )
        }
    }
}

/**
 * A screen's ground: the paper colour, the orbs, then the screen's content.
 *
 * Every tab starts with this, so no screen has to remember to draw its own
 * background and none of them can disagree about it.
 */
@Composable
fun ZakaBackdrop(
    modifier: Modifier = Modifier,
    orbs: List<Orb> = DefaultOrbs,
    content: @Composable BoxScope.() -> Unit,
) {
    // Read in the composition, not in the draw lambda: a draw scope is not a
    // composable scope and cannot reach MaterialTheme.
    val ground = MaterialTheme.colorScheme.background
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ground),
    ) {
        ZakaOrbs(orbs = orbs)
        content()
    }
}

/**
 * A form, drawn as a sheet of glass rising from the bottom edge.
 *
 * Not a [androidx.compose.material3.ModalBottomSheet]: the forms in this app
 * are whole destinations — they take the back button, they own the keyboard,
 * and one of them opens a camera — and a modal sheet would put all of that
 * inside a dismissable scrim. This gives the same shape and the same glass
 * without pretending the screen underneath is still live.
 *
 * The ground behind it is the orb backdrop rather than the list, which is the
 * one way it departs from the design: the list is not composed while a form is
 * open, so there is nothing there to show through.
 */
@Composable
fun ZakaFormSheet(
    modifier: Modifier = Modifier,
    orbs: List<Orb> = WarmOrbs,
    content: @Composable () -> Unit,
) {
    ZakaBackdrop(modifier = modifier, orbs = orbs) {
        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .align(Alignment.BottomCenter),
            shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp),
            level = GlassLevel.Floating,
            elevation = 20.dp,
            content = content,
        )
    }
}
