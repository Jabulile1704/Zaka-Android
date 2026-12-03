package com.jabulile.zaka.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.jabulile.zaka.R

/**
 * Inter, the redesign's typeface, bundled as a Latin subset in res/font
 * (licence in docs/licenses/Inter-OFL.txt).
 *
 * Material's type scale is kept for sizes and line heights; only the family
 * changes, and the big display and headline styles get the heavier weights
 * the glass screens are drawn with.
 */
val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_extrabold, FontWeight.ExtraBold),
)

private val Base = Typography()

internal val ZakaTypography = Typography(
    displayLarge = Base.displayLarge.copy(fontFamily = Inter, fontWeight = FontWeight.ExtraBold),
    displayMedium = Base.displayMedium.copy(fontFamily = Inter, fontWeight = FontWeight.ExtraBold),
    displaySmall = Base.displaySmall.copy(fontFamily = Inter, fontWeight = FontWeight.ExtraBold),
    headlineLarge = Base.headlineLarge.copy(fontFamily = Inter, fontWeight = FontWeight.ExtraBold),
    headlineMedium = Base.headlineMedium.copy(fontFamily = Inter, fontWeight = FontWeight.ExtraBold),
    headlineSmall = Base.headlineSmall.copy(fontFamily = Inter, fontWeight = FontWeight.Bold),
    titleLarge = Base.titleLarge.copy(fontFamily = Inter, fontWeight = FontWeight.Bold),
    titleMedium = Base.titleMedium.copy(fontFamily = Inter, fontWeight = FontWeight.SemiBold),
    titleSmall = Base.titleSmall.copy(fontFamily = Inter, fontWeight = FontWeight.SemiBold),
    bodyLarge = Base.bodyLarge.copy(fontFamily = Inter),
    bodyMedium = Base.bodyMedium.copy(fontFamily = Inter),
    bodySmall = Base.bodySmall.copy(fontFamily = Inter),
    labelLarge = Base.labelLarge.copy(fontFamily = Inter, fontWeight = FontWeight.SemiBold),
    labelMedium = Base.labelMedium.copy(fontFamily = Inter, fontWeight = FontWeight.SemiBold),
    labelSmall = Base.labelSmall.copy(fontFamily = Inter, fontWeight = FontWeight.SemiBold),
)

/**
 * Figures that do not jiggle. Merge this into any text showing an amount: the
 * month total updates as you type, and proportional digits make it jump.
 */
internal val TabularFigures = TextStyle(fontFeatureSettings = "tnum")
