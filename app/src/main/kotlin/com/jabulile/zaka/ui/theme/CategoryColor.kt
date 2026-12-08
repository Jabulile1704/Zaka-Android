package com.jabulile.zaka.ui.theme

import androidx.compose.ui.graphics.Color
import com.jabulile.zaka.core.ExpenseCategory

/**
 * The category's colour as Compose sees it.
 *
 * The core module keeps these as hex triples so it stays free of Android; this
 * is the one place that turns them into a [Color].
 */
val ExpenseCategory.color: Color
    get() = colorHex.hexColor()

/**
 * Six hexadecimal digits, as Compose sees them. Opaque by definition.
 *
 * Never throws: a card's tint can arrive from a backup file someone edited,
 * and a colour is not worth a crash. A leading '#' is accepted; anything else
 * unreadable falls back to a neutral slate.
 */
fun String.hexColor(): Color {
    val digits = trim().removePrefix("#")
    val value = if (digits.length == 6 && digits.all { it.isHexDigit() }) digits.toLong(radix = 16) else null
    return Color((value ?: FALLBACK_TINT) or 0xFF000000L)
}

private fun Char.isHexDigit() = this in '0'..'9' || this in 'a'..'f' || this in 'A'..'F'

private const val FALLBACK_TINT = 0x334155L
