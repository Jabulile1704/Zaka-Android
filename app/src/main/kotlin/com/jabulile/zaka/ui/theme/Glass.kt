package com.jabulile.zaka.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.jabulile.zaka.ui.components.LineIcons
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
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

    /**
     * The navigation bar. A little more body than a card, because list text
     * scrolls under it and there is no real blur to soften it, but still
     * clearly glass: the design's bar is the same pane as its cards.
     */
    Bar,

    /** A sheet that floats over scrolling content. More opaque. */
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
            GlassLevel.Bar -> if (dark) 0.78f else 0.72f
            // Solid: the design blurs what is under its sheet, and without
            // that blur any see-through let the list behind read through.
            GlassLevel.Floating -> if (dark) 1f else 1f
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
     * The design's shadow colour: a warm brown at 12%, from its
     * `box-shadow: 0 8px 32px rgba(60,40,0,0.12)`. Deeper in the dark theme,
     * where a brown shadow on a near-black ground would not show at all.
     */
    @Composable
    fun shadowColor(): Color =
        if (isSystemInDarkTheme()) {
            Color.Black.copy(alpha = 0.45f)
        } else {
            Color(0xFF3C2800).copy(alpha = 0.14f)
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
    elevation: Dp = 8.dp,
    content: @Composable () -> Unit,
) {
    val shadow = Glass.shadowColor()
    Surface(
        modifier = modifier.outerShadow(
            shape = shape,
            color = shadow,
            blur = elevation * 2.5f,
            offsetY = elevation,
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
 * A form, drawn as the design's bottom sheet: the screen behind dimmed, and a
 * pane of glass rising from the bottom edge with a grab handle, a title, a
 * close button, and the form under them.
 *
 * Not Material's ModalBottomSheet. The forms here own the back button and
 * the keyboard, and one of them opens a camera; a modal sheet's own drag and
 * dismiss handling fights all three. This is the same shape, drawn over
 * whatever the caller drew first — the live list, for an expense.
 *
 * Tapping the dimmed screen closes it, as it would a sheet. The sheet grows
 * to fit its form up to most of the screen, then scrolls, and rises with the
 * keyboard so the field being typed in stays in view.
 */
@Composable
fun ZakaFormSheet(
    title: String,
    closeLabel: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val appear = remember { MutableTransitionState(false).apply { targetState = true } }
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val tallest = maxHeight * 0.92f
        AnimatedVisibility(visibleState = appear, enter = fadeIn(), exit = fadeOut()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF1D1B16).copy(alpha = 0.18f))
                    .clickable(
                        interactionSource = null,
                        indication = null,
                        onClickLabel = closeLabel,
                        onClick = onClose,
                    ),
            )
        }
        AnimatedVisibility(
            visibleState = appear,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { it },
            exit = slideOutVertically { it },
        ) {
            GlassSurface(
                modifier = Modifier
                    // A sheet as wide as a tablet stretches every form row;
                    // past this it stays a sheet-sized panel, centred.
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .imePadding()
                    .heightIn(max = tallest)
                    // Swallow taps on the sheet so they do not fall through
                    // to the scrim and close it.
                    .clickable(interactionSource = null, indication = null) {},
                shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp),
                level = GlassLevel.Floating,
                elevation = 20.dp,
            ) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    Box(
                        modifier = Modifier
                            .padding(top = 12.dp)
                            .align(Alignment.CenterHorizontally)
                            .size(width = 40.dp, height = 5.dp)
                            .background(
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                RoundedCornerShape(3.dp),
                            ),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 22.dp, end = 22.dp, top = 12.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = title,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.semantics { heading() },
                        )
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f),
                                )
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = closeLabel,
                                    onClick = onClose,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = LineIcons.Close,
                                contentDescription = closeLabel,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    content()
                }
            }
        }
    }
}

/**
 * A soft shadow drawn only outside [shape], never under it.
 *
 * Compose's own shadow is the platform's elevation shadow, which is cast by a
 * solid shape the size of the panel. Under an opaque surface that is
 * invisible; under glass it shows through as a dark rim with a lighter middle
 * — a second, smaller panel inside the first. This draws the blur outside the
 * outline and clips the inside away, which is what CSS `box-shadow` does and
 * what the design's panels were drawn with.
 *
 * Uses a paint shadow layer, which hardware canvases support from API 28. On
 * the two older versions the app supports it draws nothing, and the panel
 * keeps its border.
 */
fun Modifier.outerShadow(
    shape: Shape,
    color: Color,
    blur: Dp,
    offsetY: Dp,
): Modifier = drawWithCache {
    // Built once per size, not on every frame: a list of glass rows would
    // otherwise allocate a path and a paint per row per frame while scrolling.
    val outline = shape.createOutline(size, layoutDirection, this)
    val path = Path().apply { addOutline(outline) }
    val paint = android.graphics.Paint().apply {
        isAntiAlias = true
        this.color = color.toArgb()
        setShadowLayer(blur.toPx() / 2f, 0f, offsetY.toPx(), color.toArgb())
    }
    onDrawBehind {
        if (blur.value <= 0f) return@onDrawBehind
        clipPath(path, clipOp = ClipOp.Difference) {
            drawIntoCanvas { canvas -> canvas.nativeCanvas.drawPath(path.asAndroidPath(), paint) }
        }
    }
}
