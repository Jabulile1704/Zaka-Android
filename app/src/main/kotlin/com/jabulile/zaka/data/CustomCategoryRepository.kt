package com.jabulile.zaka.data

import androidx.room.withTransaction
import com.jabulile.zaka.core.ExpenseCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock

/** Why a new category name was not accepted. */
enum class CategoryNameProblem { EMPTY, TAKEN }

/**
 * The categories a person made themselves: offered beside the eighteen when
 * adding an expense or a budget, and shown in Insights like any other.
 */
class CustomCategoryRepository(
    private val database: ZakaDatabase,
    private val clock: Clock = Clock.systemDefaultZone(),
) {
    private val dao get() = database.customCategories()

    fun observeAll(): Flow<List<ExpenseCategory>> =
        dao.observeAll().map { rows ->
            // Kept in step so every row read anywhere draws the chosen icon.
            ExpenseCategory.customIcons = rows.associate { ExpenseCategory.custom(it.name).raw to it.icon }
            rows.map { ExpenseCategory.custom(it.name) }
        }

    /** What is wrong with [name] as a new category, or null when it is fine. */
    suspend fun problemWith(name: String): CategoryNameProblem? {
        val clean = ExpenseCategory.clean(name)
        if (clean.isEmpty()) return CategoryNameProblem.EMPTY
        val taken = ExpenseCategory.entries.map { it.label } + dao.all().map { it.name }
        return if (taken.any { it.equals(clean, ignoreCase = true) }) CategoryNameProblem.TAKEN else null
    }

    /** Adds [name], or returns why it cannot be added. */
    suspend fun add(name: String, icon: String = ExpenseCategory.CUSTOM_ICON): Result {
        problemWith(name)?.let { return Result.Refused(it) }
        val category = ExpenseCategory.custom(name)
        // Known before the list comes back, so the new tile has its icon at once.
        ExpenseCategory.customIcons = ExpenseCategory.customIcons + (category.raw to icon)
        dao.insert(CustomCategoryEntity(category.label, clock.millis(), icon))
        return Result.Added(category)
    }

    /** How many expenses deleting [category] would move to Others. */
    suspend fun expensesUsing(category: ExpenseCategory): Int = dao.expensesUsing(category.raw)

    /**
     * Deletes a custom category. Its expenses move to Others, so no spending
     * disappears from the totals, and its budgets go with it.
     */
    suspend fun delete(category: ExpenseCategory) {
        require(category.isCustom) { "Only a custom category can be deleted" }
        database.withTransaction {
            dao.moveExpenses(category.raw, ExpenseCategory.OTHERS.raw)
            dao.deleteBudgets(category.raw)
            dao.delete(category.label)
        }
    }

    sealed interface Result {
        data class Added(val category: ExpenseCategory) : Result
        data class Refused(val problem: CategoryNameProblem) : Result
    }
}
