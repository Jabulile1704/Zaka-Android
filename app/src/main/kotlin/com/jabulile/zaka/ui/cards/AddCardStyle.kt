package com.jabulile.zaka.ui.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jabulile.zaka.R
import com.jabulile.zaka.core.CodeMatrix
import com.jabulile.zaka.ui.components.CodeImage
import com.jabulile.zaka.ui.theme.hexColor
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * The add-card design's own values, taken straight from its artboards
 * ("A · Live card first" and its two scan screens). The light set is the
 * design to the pixel; the design has no dark version, so the dark set keeps
 * the same roles and contrast on a dark page.
 */
@Immutable
internal data class AddCardColors(
    val page: Color,
    val orb: Color,
    val ink: Color,
    val muted: Color,
    val brass: Color,
    val brassButton: Color,
    val onBrassButton: Color,
    val chip: Color,
    val chipBorder: Color,
    val chipChosen: Color,
    val panel: Color,
    val panelBorder: Color,
    val divider: Color,
    val closeFill: Color,
    val good: Color,
    val bad: Color,
)

private val LightAddCard = AddCardColors(
    page = Color(0xFFFBF8F3),
    orb = Color(0xFFF3D27F),
    ink = Color(0xFF1D1B16),
    muted = Color(0xFF6B6457),
    brass = Color(0xFF7A5A12),
    brassButton = Color(0xFF7A5A12),
    onBrassButton = Color.White,
    chip = Color.White,
    chipBorder = Color(0xFF1D1B16).copy(alpha = 0.12f),
    chipChosen = Color(0xFF7A5A12).copy(alpha = 0.12f),
    panel = Color.White.copy(alpha = 0.72f),
    panelBorder = Color.White.copy(alpha = 0.9f),
    divider = Color(0xFF1D1B16).copy(alpha = 0.08f),
    closeFill = Color(0xFF1D1B16).copy(alpha = 0.06f),
    good = Color(0xFF1B7A3E),
    bad = Color(0xFFB3261E),
)

private val DarkAddCard = AddCardColors(
    page = Color(0xFF15120D),
    orb = Color(0xFF6B5420),
    ink = Color(0xFFF2EDE4),
    muted = Color(0xFFB3A994),
    brass = Color(0xFFE0B04A),
    brassButton = Color(0xFFC8922F),
    onBrassButton = Color(0xFF1D1B16),
    chip = Color(0xFF221E17),
    chipBorder = Color.White.copy(alpha = 0.12f),
    chipChosen = Color(0xFFE0B04A).copy(alpha = 0.18f),
    panel = Color.White.copy(alpha = 0.06f),
    panelBorder = Color.White.copy(alpha = 0.10f),
    divider = Color.White.copy(alpha = 0.08f),
    closeFill = Color.White.copy(alpha = 0.08f),
    good = Color(0xFF6FD39A),
    bad = Color(0xFFF2B8B5),
)

internal val addCardColors: AddCardColors
    @Composable get() = if (isSystemInDarkTheme()) DarkAddCard else LightAddCard

/** The scanner sits on the camera, so it has one set whatever the theme. */
internal object ScanColors {
    val gold = Color(0xFFF2B930)
    val foundBracket = Color(0xFF3FD17A)
    val foundBadge = Color(0xFF1B7A3E)
    val scrim = Color(0xFF0F0C08).copy(alpha = 0.55f)
    val glassButton = Color.White.copy(alpha = 0.16f)
    val switchTrack = Color.White.copy(alpha = 0.14f)
    val pill = Color.Black.copy(alpha = 0.45f)
    val panel = Color(0xFFFBF8F3).copy(alpha = 0.96f)
}

/**
 * The six colours the design offers, each with the far end of its gradient
 * exactly as drawn. They are stored by their first colour, like every tint.
 */
internal val FeaturedTints: List<Pair<String, String>> = listOf(
    "1F6FD1" to "0E4A99",
    "16A34A" to "0B6B30",
    "DC2626" to "8F1414",
    "1A1A1A" to "3A3A3A",
    "C8922F" to "7A5A12",
    "7C3AED" to "4C1D95",
    // Added after the design, in the same manner: a bright start, a deep end.
    "38BDF8" to "0369A1", // light blue
    "FACC15" to "CA8A04", // yellow
    "F97316" to "C2410C", // orange
)

/** A new card starts blue, the design's first swatch. */
internal const val DefaultTint = "1F6FD1"

/** The far end of a card's gradient: the design's own for its six, else a darker shade. */
internal fun gradientEnd(tintHex: String): Color {
    FeaturedTints.firstOrNull { it.first.equals(tintHex, ignoreCase = true) }?.let { return it.second.hexColor() }
    val tint = tintHex.hexColor()
    return Color(tint.red * 0.55f, tint.green * 0.55f, tint.blue * 0.55f)
}

/**
 * CSS `linear-gradient(135deg, a, b)`, measured the way CSS measures it: the
 * gradient line runs through the centre at 135 degrees and is just long
 * enough for both far corners to land on its ends. Compose's default
 * corner-to-corner gradient is a different angle on any box that is not square.
 */
internal fun Modifier.cssGradient135(start: Color, end: Color, radius: Dp): Modifier = drawBehind {
    val angle = Math.toRadians(135.0)
    val dx = sin(angle).toFloat()
    val dy = -cos(angle).toFloat()
    val half = (abs(size.width * dx) + abs(size.height * dy)) / 2f
    val c = Offset(size.width / 2f, size.height / 2f)
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(start, end),
            start = Offset(c.x - dx * half, c.y - dy * half),
            end = Offset(c.x + dx * half, c.y + dy * half),
        ),
        cornerRadius = CornerRadius(radius.toPx()),
    )
}

/** A card number in fours, as it is printed on most cards: "6005 5512 3498 4". */
internal fun groupedNumber(number: String): String {
    val trimmed = number.trim()
    if (trimmed.isEmpty() || !trimmed.all(Char::isDigit)) return trimmed
    return trimmed.chunked(4).joinToString(" ")
}

/**
 * The card itself: the colour, the shop's name, "Loyalty", and the code on a
 * white panel with its number under it, as the till will see it.
 */
@Composable
internal fun CardFace(
    name: String,
    number: String,
    tintHex: String,
    code: CodeMatrix?,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    val tint = tintHex.hexColor()
    val ink = if (tint.luminance() > 0.5f) Color(0xFF1D1B16) else Color.White
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            // box-shadow: 0 18px 36px rgba(0,0,0,.18)
            .dropShadow(shape, Shadow(radius = 36.dp, color = Color.Black, offset = DpOffset(0.dp, 18.dp), alpha = 0.18f))
            .cssGradient135(tint, gradientEnd(tintHex), 22.dp)
            .padding(18.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Text(
                text = name.ifBlank { stringResource(R.string.card_preview_placeholder_name) },
                color = ink,
                fontSize = 18.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.card_preview_badge),
                color = ink.copy(alpha = 0.75f),
                fontSize = 12.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        if (code != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (code is CodeMatrix.Linear) {
                    PreviewBars(
                        code = code,
                        description = stringResource(R.string.card_preview_description),
                    )
                } else {
                    // A square code at full width would burst out of the card.
                    CodeImage(
                        code = code,
                        description = stringResource(R.string.card_preview_description),
                        modifier = Modifier.width(64.dp),
                        padding = 0.dp,
                    )
                }
                Text(
                    text = groupedNumber(number),
                    color = Color(0xFF111111),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                )
            }
        } else {
            // Before there is a number: the same panel's footprint, see-through.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(79.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.18f))
                    .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.card_preview_placeholder_code),
                    color = ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

/**
 * The bars across the whole panel, 44 high, as the design draws them. This
 * is a picture of the card, not the code the till reads: the till screen
 * draws its own, with quiet zones and whole-pixel bars, at full size.
 */
@Composable
private fun PreviewBars(code: CodeMatrix.Linear, description: String) {
    androidx.compose.foundation.Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .semantics { this.contentDescription = description },
    ) {
        val module = size.width / code.width
        code.modules.forEachIndexed { index, dark ->
            if (dark) {
                drawRect(
                    color = Color(0xFF111111),
                    topLeft = Offset(index * module, 0f),
                    size = androidx.compose.ui.geometry.Size(module + 0.5f, size.height),
                )
            }
        }
    }
}

/** The design's pill: 36 high, 14 either side, a brass outline when chosen. */
@Composable
internal fun StoreChip(label: String, chosen: Boolean, onClick: () -> Unit) {
    val colors = addCardColors
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = Modifier
            .heightIn(min = 36.dp)
            .clip(shape)
            .background(if (chosen) colors.chipChosen else colors.chip)
            .border(1.dp, if (chosen) colors.brass else colors.chipBorder, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { selected = chosen }
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (chosen) colors.brass else colors.ink,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** Shops people in South Africa most often carry a card for; a tap fills the name. */
internal val PopularStores = listOf("Clicks", "Dis-Chem", "Checkers", "Pick n Pay", "Woolworths", "Shoprite", "Spar", "Makro")

/** The design's line icons, drawn from its own SVG paths on a 24 grid. */
internal object AddCardIcons {
    val Close = line(2.2f, "M6 6l12 12M18 6L6 18")
    val Camera = line(2f, "M4 8h3l2-3h6l2 3h3v11H4z", "M15.5 13a3.5 3.5 0 1 1-7 0a3.5 3.5 0 1 1 7 0")
    val Check = line(3f, "M5 12l5 5 9-10")
    val Back = line(2.4f, "M15 5l-7 7 7 7")
    val Torch = line(2f, "M8 2h8l-1 7h-6z", "M9 9h6v13H9z", round = false)
    val Pencil = line(2f, "M4 20h4L19 9l-4-4L4 16z")

    private fun line(width: Float, vararg paths: String, round: Boolean = true): ImageVector =
        ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
            .apply {
                paths.forEach { d ->
                    addPath(
                        pathData = PathParser().parsePathString(d).toNodes(),
                        stroke = SolidColor(Color.Black),
                        strokeLineWidth = width,
                        strokeLineCap = if (round) StrokeCap.Round else StrokeCap.Butt,
                        strokeLineJoin = StrokeJoin.Round,
                    )
                }
            }
            .build()
}
