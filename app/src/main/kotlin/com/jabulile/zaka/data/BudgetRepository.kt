package com.jabulile.zaka.data

import com.jabulile.zaka.core.ExpenseCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * The budgets, as categories rather than as rows of text.
 *
 * A stored category that no longer exists is dropped rather than folded into
 * Others, which is what [ExpenseCategory.stored] would do. Two retired
 * categories both mapping to Others would otherwise collide into one budget
 * and silently halve it.
 */
class BudgetRepository(private val dao: BudgetDao) {
    fun observeAll(): Flow<Map<ExpenseCategory, Double>> =
        dao.observeAll().map { rows ->
            rows.mapNotNull { row ->
                ExpenseCategory.entries.firstOrNull { it.raw == row.category }
                    ?.let { it to row.amount }
            }.toMap()
        }

    suspend fun set(category: ExpenseCategory, amount: Double) {
        if (amount > 0.0) {
            dao.put(BudgetEntity(category = category.raw, amount = amount))
        } else {
            // A budget of nothing is not a budget, it is the absence of one.
            dao.remove(category.raw)
        }
    }

    suspend fun remove(category: ExpenseCategory) = dao.remove(category.raw)
}
