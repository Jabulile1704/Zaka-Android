package com.jabulile.zaka.ui.components

import androidx.compose.ui.platform.LocalConfiguration
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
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

/**
 * The top of every tab, as in the redesign: a small eyebrow line (usually the
 * month) above a big heavy title, with room for one or two round glass
 * buttons on the right.
 */
@Composable
fun ScreenHeader(
    eyebrow: String,
    title: String,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (eyebrow.isNotEmpty()) {
                Text(
                    text = eyebrow,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = title,
                fontSize = 34.sp,
                lineHeight = 40.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp,
                style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier.semantics { heading() },
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = actions,
        )
    }
}

/** A 48dp round glass button holding one icon. */
@Composable
fun GlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .glass(shape = CircleShape, elevation = 6.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) tint else tint.copy(alpha = .38f),
            modifier = Modifier.size(22.dp),
        )
    }
}

/** A category's colour as a small glowing dot. */
@Composable
fun GlowDot(color: Color, modifier: Modifier = Modifier, size: Dp = 12.dp) {
    Box(
        modifier = modifier
            .size(size)
            .shadow(8.dp, CircleShape, ambientColor = color, spotColor = color)
            .background(color, CircleShape),
    )
}

/** The small bold grey label above a group, e.g. "Today" or "By category". */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 8.dp)
            .semantics { heading() },
    )
}

/** A rounded progress bar: [fraction] of the track filled with [color]. */
@Composable
fun GlassBar(
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 10.dp,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .15f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(height)
                .clip(CircleShape)
                .background(color),
        )
    }
}

/** The small uppercase label at the top of a glass card. */
@Composable
fun CardLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.6.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

/** The green that the redesign uses for good news ("R618 left"). */
val GoodNews: Color
    @Composable get() = if (isSystemInDarkTheme()) Color(0xFF88D6B8) else Color(0xFF00513B)

/** "December 2026", in the reader's own language. */
@Composable
fun monthAndYear(month: YearMonth): String {
    val locale = LocalConfiguration.current.locales[0]
    val name = month.month.getDisplayName(TextStyle.FULL_STANDALONE, locale)
        .replaceFirstChar { it.titlecase(locale) }
    return "$name ${month.year}"
}

/** The month [day] falls in, as "December 2026". */
@Composable
fun monthAndYear(day: LocalDate): String = monthAndYear(YearMonth.from(day))
