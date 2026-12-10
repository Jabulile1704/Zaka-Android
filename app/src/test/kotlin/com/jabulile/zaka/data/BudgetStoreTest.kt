package com.jabulile.zaka.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.jabulile.zaka.core.ExpenseCategory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BudgetStoreTest {
    private lateinit var database: ZakaDatabase
    private lateinit var budgets: BudgetRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            ZakaDatabase::class.java,
        ).allowMainThreadQueries().build()
        budgets = BudgetRepository(database.budgets())
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun `a budget is stored against its category and read back`() = runTest {
        budgets.set(ExpenseCategory.RENT, 6_500.0)

        assertEquals(mapOf(ExpenseCategory.RENT to 6_500.0), budgets.observeAll().first())
    }

    @Test
    fun `setting the same category again replaces it rather than adding a second`() = runTest {
        budgets.set(ExpenseCategory.GROCERIES, 2_000.0)
        budgets.set(ExpenseCategory.GROCERIES, 2_500.0)

        val all = budgets.observeAll().first()
        assertEquals("one budget, not two", 1, all.size)
        assertEquals(2_500.0, all.getValue(ExpenseCategory.GROCERIES), 1e-9)
    }

    @Test
    fun `a budget of nothing removes it`() = runTest {
        budgets.set(ExpenseCategory.GYM, 500.0)
        budgets.set(ExpenseCategory.GYM, 0.0)

        assertTrue("zero is the absence of a budget", budgets.observeAll().first().isEmpty())
    }

    @Test
    fun `a stored category that no longer exists is dropped, not folded into Others`() = runTest {
        // Two retired categories both mapping to Others would otherwise
        // collide on one key and silently lose a budget.
        database.budgets().put(BudgetEntity(category = "haircut-that-was", amount = 300.0))
        database.budgets().put(BudgetEntity(category = "also-gone", amount = 200.0))
        budgets.set(ExpenseCategory.RENT, 6_500.0)

        val all = budgets.observeAll().first()
        assertEquals(1, all.size)
        assertFalse(ExpenseCategory.OTHERS in all)
    }

    private val december = java.time.YearMonth.of(2026, 12)
    private val january = java.time.YearMonth.of(2027, 1)

    @Test
    fun `a once-off budget wins for its own month and is gone the month after`() = runTest {
        budgets.set(ExpenseCategory.GROCERIES, 2_500.0)
        budgets.set(ExpenseCategory.GROCERIES, 4_000.0, onlyIn = december)

        assertEquals(MonthBudget(4_000.0, onceOff = true), budgets.observeFor(december).first()[ExpenseCategory.GROCERIES])
        assertEquals(MonthBudget(2_500.0, onceOff = false), budgets.observeFor(january).first()[ExpenseCategory.GROCERIES])
    }

    @Test
    fun `a once-off with no every-month budget behind it leaves nothing next month`() = runTest {
        budgets.set(ExpenseCategory.TRAVELLING, 3_000.0, onlyIn = december)

        assertEquals(3_000.0, budgets.observeAll(december).first()[ExpenseCategory.TRAVELLING]!!, 0.0)
        assertTrue(budgets.observeAll(january).first().isEmpty())
    }

    @Test
    fun `choosing every month replaces this month's once-off`() = runTest {
        budgets.set(ExpenseCategory.GYM, 800.0, onlyIn = december)
        budgets.set(ExpenseCategory.GYM, 500.0, onlyIn = null)

        val now = java.time.YearMonth.now()
        // The every-month save clears the once-off for the month it was made in.
        budgets.set(ExpenseCategory.GYM, 900.0, onlyIn = now)
        budgets.set(ExpenseCategory.GYM, 500.0)
        assertEquals(MonthBudget(500.0, onceOff = false), budgets.observeFor(now).first()[ExpenseCategory.GYM])
    }

    @Test
    fun `removing a budget clears both kinds for that month`() = runTest {
        budgets.set(ExpenseCategory.RENT, 6_500.0)
        budgets.set(ExpenseCategory.RENT, 7_000.0, onlyIn = december)

        budgets.remove(ExpenseCategory.RENT, december)

        assertTrue(budgets.observeFor(december).first().isEmpty())
    }

    @Test
    fun `once-offs for months already over are tidied away`() = runTest {
        database.budgets().put(BudgetEntity("dates", 600.0, "2025-02"))
        budgets.set(ExpenseCategory.RENT, 6_500.0, onlyIn = december)

        assertTrue(database.budgets().all().none { it.month == "2025-02" })
    }
}
