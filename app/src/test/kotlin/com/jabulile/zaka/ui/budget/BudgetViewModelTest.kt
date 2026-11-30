package com.jabulile.zaka.ui.budget

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.jabulile.zaka.core.Expense
import com.jabulile.zaka.core.ExpenseCategory
import com.jabulile.zaka.data.BudgetRepository
import com.jabulile.zaka.data.ExpenseRepository
import com.jabulile.zaka.data.ZakaDatabase
import com.jabulile.zaka.data.ZakaPreferences
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class BudgetViewModelTest {
    private val zone: ZoneId = ZoneId.of("Africa/Johannesburg")

    // The 20th of November: today plus the nine after it, of a thirty-day month.
    private val clock: Clock = Clock.fixed(
        LocalDate.of(2026, 11, 20).atTime(9, 0).atZone(zone).toInstant(),
        zone,
    )

    private lateinit var database: ZakaDatabase
    private lateinit var budgets: BudgetRepository
    private lateinit var expenses: ExpenseRepository
    private lateinit var preferences: ZakaPreferences

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, ZakaDatabase::class.java)
            .allowMainThreadQueries().build()
        budgets = BudgetRepository(database.budgets())
        expenses = ExpenseRepository(database.expenses(), zone)
        preferences = ZakaPreferences(context).also { it.monthlyIncome = 0.0 }
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    private fun model() = BudgetViewModel(budgets, expenses, preferences, zone, clock)

    private suspend fun spend(amount: Double, category: ExpenseCategory, day: Int) {
        expenses.save(
            Expense(
                amount = amount,
                category = category,
                date = LocalDate.of(2026, 11, day).atStartOfDay(zone).toInstant(),
            ),
        )
    }

    @Test
    fun `what is left counts spending nobody budgeted for`() = runTest {
        preferences.monthlyIncome = 18_000.0
        budgets.set(ExpenseCategory.RENT, 6_500.0)
        spend(6_500.0, ExpenseCategory.RENT, 1)
        spend(1_500.0, ExpenseCategory.TRAVELLING, 5)

        val state = model().state.filter { it.summary.spent > 0 }.first()

        assertEquals(6_500.0, state.summary.budgeted, 1e-9)
        assertEquals("everything counts against income", 8_000.0, state.summary.spent, 1e-9)
        assertEquals(10_000.0, state.summary.left, 1e-9)
    }

    @Test
    fun `a category with a budget is no longer offered for adding one`() = runTest {
        budgets.set(ExpenseCategory.RENT, 6_500.0)

        val state = model().state.filter { it.summary.lines.isNotEmpty() }.first()

        assertTrue(state.summary.lines.any { it.category == ExpenseCategory.RENT })
        assertFalse(ExpenseCategory.RENT in state.unbudgeted)
        assertEquals(ExpenseCategory.entries.size - 1, state.unbudgeted.size)
    }

    @Test
    fun `spending past the income is reported as over, not as nothing left`() = runTest {
        preferences.monthlyIncome = 5_000.0
        spend(6_000.0, ExpenseCategory.RENT, 2)

        val state = model().state.filter { it.summary.spent > 0 }.first()

        assertTrue(state.summary.isOverspent)
        assertEquals(-1_000.0, state.summary.left, 1e-9)
    }

    @Test
    fun `days left counts today as one of them`() = runTest {
        assertEquals(11, model().state.filter { it.loaded }.first().daysLeft)
    }

    @Test
    fun `income survives being set and is used straight away`() = runTest {
        val model = model()
        model.state.filter { it.loaded }.first()

        model.setIncome(21_500.0)

        assertEquals(
            21_500.0,
            model.state.filter { it.summary.income > 0 }.first().summary.income,
            1e-9,
        )
        assertEquals("and is remembered", 21_500.0, preferences.monthlyIncome, 1e-9)
    }

    @Test
    fun `a negative income is refused rather than stored`() = runTest {
        model().setIncome(-100.0)

        assertEquals(0.0, preferences.monthlyIncome, 1e-9)
    }
}
