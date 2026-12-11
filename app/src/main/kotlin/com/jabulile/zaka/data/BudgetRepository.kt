package com.jabulile.zaka.data

import com.jabulile.zaka.core.ExpenseCategory
import java.time.YearMonth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** One category's budget for a month, and whether it is for that month only. */
data class MonthBudget(val amount: Double, val onceOff: Boolean)

/**
 * The budgets, as categories rather than as rows of text.
 *
 * A stored category that no longer exists is dropped rather than folded into
 * Others, which is what [ExpenseCategory.stored] would do. A custom
 * category is read as itself. Two retired
 * categories both mapping to Others would otherwise collide into one budget
 * and silently halve it.
 */
class BudgetRepository(private val dao: BudgetDao) {
    /**
     * What each category is allowed in [month]: its once-off for that month
     * when it has one, otherwise its every-month budget.
     */
    fun observeFor(month: YearMonth): Flow<Map<ExpenseCategory, MonthBudget>> =
        dao.observeFor(month.key()).map { rows ->
            rows
                .mapNotNull { row ->
                    (ExpenseCategory.entries.firstOrNull { it.raw == row.category } ?: ExpenseCategory.customOrNull(row.category))
                        ?.let { it to row }
                }
                .groupBy({ it.first }, { it.second })
                .mapValues { (_, rows) ->
                    val chosen = rows.firstOrNull { it.month != BudgetEntity.EVERY_MONTH } ?: rows.first()
                    MonthBudget(chosen.amount, onceOff = chosen.month != BudgetEntity.EVERY_MONTH)
                }
        }

    /** Just the amounts for [month], for callers that do not care which kind. */
    fun observeAll(month: YearMonth = YearMonth.now()): Flow<Map<ExpenseCategory, Double>> =
        observeFor(month).map { all -> all.mapValues { it.value.amount } }

    /**
     * Sets a budget for every month, or, with [onlyIn], for that month alone.
     *
     * Choosing every month also clears a once-off for the month it was set
     * in, so the choice is what that month shows straight away.
     */
    suspend fun set(category: ExpenseCategory, amount: Double, onlyIn: YearMonth? = null) {
        val now = onlyIn ?: YearMonth.now()
        dao.removeOnceOffsBefore(now.key())
        if (amount <= 0.0) {
            // A budget of nothing is not a budget, it is the absence of one.
            remove(category, now)
            return
        }
        if (onlyIn != null) {
            dao.put(BudgetEntity(category.raw, amount, onlyIn.key()))
        } else {
            dao.put(BudgetEntity(category.raw, amount, BudgetEntity.EVERY_MONTH))
            dao.remove(category.raw, now.key())
        }
    }

    /** Removes a category's budget: its every-month one and its once-off for [month]. */
    suspend fun remove(category: ExpenseCategory, month: YearMonth = YearMonth.now()) {
        dao.remove(category.raw, BudgetEntity.EVERY_MONTH)
        dao.remove(category.raw, month.key())
    }

    private fun YearMonth.key(): String = toString()
}
