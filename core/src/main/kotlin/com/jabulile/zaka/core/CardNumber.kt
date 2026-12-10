package com.jabulile.zaka.core

/** The part of a loyalty card that is safe to show in a list. */
object CardNumber {
    /** The last four digits, or every digit there is when there are fewer. */
    fun lastFour(number: String): String {
        val digits = number.filter { it.isAsciiDigit() }
        return if (digits.length > 4) digits.takeLast(4) else digits
    }
}

/** The palette a card tile is tinted from. */
object CardTint {
    val palette: List<String> = listOf(
        // The first eight are the originals; saved cards keep whatever hex
        // they were given, so only adding to the end is safe.
        "0F8E6F", "1E64B4", "B3246B", "C2410C",
        "6D28D9", "0E7490", "B45309", "334155",
        "111111", "F5F5F4", "FACC15", "DC2626",
        "16A34A", "EC4899", "1E3A8A", "78350F",
        "6B7280", "D4A017",
        // The add-card design's six: these four join the two already above.
        "1F6FD1", "1A1A1A", "C8922F", "7C3AED",
        // Light blue and orange; yellow (FACC15) is already above.
        "38BDF8", "F97316",
    )
}
