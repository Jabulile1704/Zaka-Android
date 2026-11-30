package com.jabulile.zaka.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BudgetTest {
    private val delta = 1e-9

    @Test
    fun `what is left is what the budget has not taken yet`() {
        val line = BudgetLine(ExpenseCategory.GROCERIES, budget = 2500.0, spent = 1966.0)

        assertEquals(534.0, line.left, delta)
        assertFalse(line.isOver)
        assertEquals(0.7864f, line.fraction, 1e-4f)
    }

    @Test
    fun `going over reports a negative figure, not zero`() {
        // "R0 left" and "R350 over" are different pieces of news.
        val line = BudgetLine(ExpenseCategory.EDUCATION, budget = 1500.0, spent = 1850.0)

        assertTrue(line.isOver)
        assertEquals(-350.0, line.left, delta)
    }

    @Test
    fun `a bar never fills past its own length`() {
        val line = BudgetLine(ExpenseCategory.TAKEAWAYS, budget = 100.0, spent = 400.0)

        assertEquals("four times over still draws as full", 1f, line.fraction, 0f)
    }

    @Test
    fun `a budget of nothing is over the moment anything is spent`() {
        assertTrue(BudgetLine(ExpenseCategory.DATES, 0.0, 1.0).isOver)
        assertEquals(1f, BudgetLine(ExpenseCategory.DATES, 0.0, 1.0).fraction, 0f)
        assertFalse("but not before that", BudgetLine(ExpenseCategory.DATES, 0.0, 0.0).isOver)
        assertEquals(0f, BudgetLine(ExpenseCategory.DATES, 0.0, 0.0).fraction, 0f)
    }

    @Test
    fun `nearly gone warns before it is too late, and stops once it is`() {
        assertFalse(BudgetLine(ExpenseCategory.GYM, 500.0, 400.0).isNearlyGone)
        assertTrue(BudgetLine(ExpenseCategory.GYM, 500.0, 450.0).isNearlyGone)
        assertFalse("over is its own state", BudgetLine(ExpenseCategory.GYM, 500.0, 600.0).isNearlyGone)
    }

    @Test
    fun `the month counts spending that nobody budgeted for`() {
        val summary = BudgetSummary.of(
            income = 18_000.0,
            budgets = mapOf(ExpenseCategory.RENT to 6_500.0),
            spending = mapOf(
                ExpenseCategory.RENT to 6_500.0,
                ExpenseCategory.TAKEAWAYS to 215.0,
            ),
        )

        assertEquals("budgeted is only what was budgeted", 6_500.0, summary.budgeted, delta)
        assertEquals("spent is everything", 6_715.0, summary.spent, delta)
        assertEquals(11_285.0, summary.left, delta)
        assertFalse(summary.isOverspent)
    }

    @Test
    fun `rows are ordered by budget so they do not reshuffle as money is logged`() {
        val summary = BudgetSummary.of(
            income = 0.0,
            budgets = mapOf(
                ExpenseCategory.TAKEAWAYS to 600.0,
                ExpenseCategory.RENT to 6_500.0,
                ExpenseCategory.GYM to 600.0,
            ),
            spending = mapOf(ExpenseCategory.TAKEAWAYS to 5_000.0),
        )

        assertEquals(
            "biggest budget first, then by name for a tie",
            listOf(ExpenseCategory.RENT, ExpenseCategory.GYM, ExpenseCategory.TAKEAWAYS),
            summary.lines.map { it.category },
        )
    }

    @Test
    fun `with no income stated there is nothing to be overspent against`() {
        val summary = BudgetSummary.of(
            income = 0.0,
            budgets = emptyMap(),
            spending = mapOf(ExpenseCategory.RENT to 6_500.0),
        )

        assertFalse("no income is not the same as having spent too much", summary.isOverspent)
        assertEquals(1f, summary.fraction, 0f)
    }
}
