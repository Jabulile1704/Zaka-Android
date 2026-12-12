package com.jabulile.zaka.ui.components

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.jabulile.zaka.core.ExpenseCategory
import com.jabulile.zaka.data.CustomCategoryRepository

/**
 * The person's own categories, and what can be done with them, for any
 * category picker on screen. Provided once at the top of the app, so the
 * expense and budget sheets offer the same list without each threading it
 * through.
 */
@Immutable
data class CustomCategories(
    val list: List<ExpenseCategory> = emptyList(),
    val add: suspend (String, String) -> CustomCategoryRepository.Result = { _, _ ->
        CustomCategoryRepository.Result.Refused(com.jabulile.zaka.data.CategoryNameProblem.EMPTY)
    },
    val expensesUsing: suspend (ExpenseCategory) -> Int = { 0 },
    val delete: suspend (ExpenseCategory) -> Unit = {},
) {
    /** The eighteen built in, then the person's own. */
    val all: List<ExpenseCategory> get() = ExpenseCategory.entries + list
}

val LocalCustomCategories = staticCompositionLocalOf { CustomCategories() }
