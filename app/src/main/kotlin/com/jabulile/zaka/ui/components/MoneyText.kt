package com.jabulile.zaka.ui.components

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import com.jabulile.zaka.core.Money
import com.jabulile.zaka.ui.theme.TabularFigures

/**
 * An amount in rand, with tabular figures.
 *
 * Proportional digits make a total jump as it changes, which it does on every
 * keystroke in the add form and on every delete in the list.
 */
@Composable
fun MoneyText(
    amount: Double,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    rounded: Boolean = false,
) {
    Text(
        text = if (rounded) Money.rounded(amount) else Money.string(amount),
        modifier = modifier,
        style = style.merge(TabularFigures),
        color = color,
    )
}

/**
 * A headline amount, the design's way: the rands heavy, the cents smaller and
 * quieter beside them.
 *
 * The cents are found as the last two digits after the last separator, so it
 * follows whatever decimal mark the locale's formatter used. An amount drawn
 * without cents ([rounded]) is drawn whole.
 */
@Composable
fun MoneyFigure(
    amount: Double,
    style: TextStyle,
    centsStyle: androidx.compose.ui.text.SpanStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    rounded: Boolean = false,
) {
    val text = if (rounded) Money.rounded(amount) else Money.string(amount)
    val cut = text.length - 3
    val hasCents = !rounded && cut > 0 && !text[cut].isDigit() &&
        text.substring(cut + 1).all { it.isDigit() }
    val shown = androidx.compose.ui.text.buildAnnotatedString {
        if (hasCents) {
            append(text.substring(0, cut))
            pushStyle(centsStyle)
            append(text.substring(cut))
            pop()
        } else {
            append(text)
        }
    }
    Text(
        text = shown,
        modifier = modifier,
        style = style.merge(TabularFigures),
        color = color,
    )
}
