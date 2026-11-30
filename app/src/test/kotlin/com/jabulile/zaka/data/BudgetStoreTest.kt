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
}
