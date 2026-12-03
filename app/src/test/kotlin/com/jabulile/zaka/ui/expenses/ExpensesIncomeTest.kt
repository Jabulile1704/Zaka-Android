package com.jabulile.zaka.ui.expenses

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The arithmetic behind the bar on the main screen.
 *
 * Plain state, no database: these are four lines of division whose edges —
 * no income at all, and spending past it — are exactly where a bar drawn from
 * them would mislead.
 */
class ExpensesIncomeTest {
    private val today: LocalDate = LocalDate.of(2026, 12, 3)

    private fun state(spent: Double, income: Double) = ExpensesUiState(
        monthTotal = spent,
        monthlyIncome = income,
        today = today,
    )

    @Test
    fun `no income means no bar`() {
        val state = state(spent = 1_200.0, income = 0.0)

        assertFalse("nothing to be a fraction of", state.hasIncome)
        assertEquals(0f, state.incomeFraction, 1e-6f)
        assertFalse(state.isOverIncome)
    }

    @Test
    fun `part of the way through`() {
        val state = state(spent = 4_500.0, income = 18_000.0)

        assertTrue(state.hasIncome)
        assertEquals(0.25f, state.incomeFraction, 1e-6f)
        assertEquals(13_500.0, state.incomeLeft, 1e-9)
        assertFalse(state.isOverIncome)
    }

    @Test
    fun `overspending fills the bar rather than running past it`() {
        val state = state(spent = 21_000.0, income = 18_000.0)

        assertTrue(state.isOverIncome)
        assertEquals("clamped at full", 1f, state.incomeFraction, 1e-6f)
        assertEquals("and by how much is a number, not a bar", -3_000.0, state.incomeLeft, 1e-9)
    }

    @Test
    fun `spending exactly the income is not yet over it`() {
        val state = state(spent = 18_000.0, income = 18_000.0)

        assertFalse(state.isOverIncome)
        assertEquals(1f, state.incomeFraction, 1e-6f)
        assertEquals(0.0, state.incomeLeft, 1e-9)
    }
}
