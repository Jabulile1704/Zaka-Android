package com.jabulile.zaka.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jabulile.zaka.core.ExpenseCategory
import com.jabulile.zaka.ui.theme.color

/**
 * The category, as a glyph on its own colour.
 *
 * Decorative by default: the row next to it already names the category in
 * text, so repeating it to a screen reader would be noise. Pass a
 * [contentDescription] where the mark stands alone.
 */
@Composable
fun CategoryMark(
    category: ExpenseCategory,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    contentDescription: String? = null,
) {
    Box(
        modifier = modifier
            .size(size)
            .background(category.color, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = ZakaIcons.of(category),
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(size * 0.55f),
        )
    }
}

/**
 * The category, as a small lit dot.
 *
 * The glass design identifies a row by a 12px dot rather than the 40dp glyph
 * tile [CategoryMark] draws: on a translucent panel the filled tile reads as a
 * second, competing surface, while a dot reads as a mark on the glass. The
 * halo is a wider circle of the same colour at low alpha, which is what gives
 * the dot the glow the design asks for without a blur pass.
 */
@Composable
fun CategoryDot(
    category: ExpenseCategory,
    modifier: Modifier = Modifier,
    size: Dp = 12.dp,
    contentDescription: String? = null,
) {
    val colour = category.color
    Box(
        modifier = modifier.size(size * 2.2f),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(size * 2.2f)
                .background(colour.copy(alpha = 0.22f), CircleShape),
        )
        Box(
            modifier = Modifier
                .size(size * 1.55f)
                .background(colour.copy(alpha = 0.35f), CircleShape),
        )
        Box(
            modifier = Modifier
                .size(size)
                .background(colour, CircleShape)
                .semantics { contentDescription?.let { this.contentDescription = it } },
        )
    }
}
