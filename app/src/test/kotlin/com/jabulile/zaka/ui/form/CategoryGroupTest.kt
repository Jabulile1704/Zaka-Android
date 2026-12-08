package com.jabulile.zaka.ui.form

import com.jabulile.zaka.core.ExpenseCategory
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class CategoryGroupTest {
    @Test
    fun everyCategoryIsInExactlyOneGroup() {
        val grouped = CategoryGroup.entries.flatMap { it.categories }
        assertEquals(ExpenseCategory.entries.toSet(), grouped.toSet())
        assertEquals(grouped.size, grouped.toSet().size)
    }

    @Test
    fun lastFridayNeverRepeatsTodayOrYesterday() {
        // Thursday 3 Dec 2026 -> Friday 27 Nov.
        assertEquals(LocalDate.of(2026, 11, 27), lastFridayBefore(LocalDate.of(2026, 12, 3)))
        // Friday 4 Dec: a week back, not today.
        assertEquals(LocalDate.of(2026, 11, 27), lastFridayBefore(LocalDate.of(2026, 12, 4)))
        // Saturday 5 Dec: yesterday is Friday 4, so the one before.
        assertEquals(LocalDate.of(2026, 11, 27), lastFridayBefore(LocalDate.of(2026, 12, 5)))
        // Sunday 6 Dec: Friday 4 Dec is two days back.
        assertEquals(LocalDate.of(2026, 12, 4), lastFridayBefore(LocalDate.of(2026, 12, 6)))
    }
}
