package com.jabulile.zaka.core

/**
 * What one category is allowed for the month, and what has gone against it.
 *
 * The arithmetic lives here rather than in a composable because every piece
 * of it is a judgement that wants a test: what "left" means once you are over,
 * what fraction of the bar to fill when you are at 180%, and whether a budget
 * of nothing is over the moment you spend a rand.
 */
data class BudgetLine(
    val category: ExpenseCategory,
    val budget: Double,
    val spent: Double,
) {
    /** Negative once the budget is gone, which is the number people want. */
    val left: Double get() = budget - spent

    val isOver: Boolean get() = spent > budget

    /**
     * How much of the bar to fill, 0 to 1.
     *
     * Clamped, because a bar cannot be 180% long. Being over is said with
     * colour and with [left]; stretching the bar would only make a category
     * that is twice over look the same as one that is barely over.
     */
    val fraction: Float
        get() = when {
            budget <= 0.0 -> if (spent > 0.0) 1f else 0f
            else -> (spent / budget).coerceIn(0.0, 1.0).toFloat()
        }

    /**
     * Close enough to matter but not yet over. Used to warn before it is too
     * late to do anything, which is the only time a warning is any use.
     */
    val isNearlyGone: Boolean get() = !isOver && budget > 0.0 && spent / budget >= NEARLY

    private companion object {
        const val NEARLY = 0.9
    }
}

/** The month as a whole: what came in, what is budgeted, what has gone. */
data class BudgetSummary(
    val income: Double,
    /**
     * Everything spent this month, including categories with no budget.
     * Carried separately rather than summed from [lines]: a month's spending
     * is not only the part of it somebody thought to budget for.
     */
    val spent: Double,
    val lines: List<BudgetLine>,
) {
    val budgeted: Double get() = lines.sumOf { it.budget }

    val left: Double get() = income - spent

    val isOverspent: Boolean get() = income > 0.0 && spent > income

    /** How much of the income has gone, 0 to 1, clamped as in [BudgetLine]. */
    val fraction: Float
        get() = when {
            income <= 0.0 -> if (spent > 0.0) 1f else 0f
            else -> (spent / income).coerceIn(0.0, 1.0).toFloat()
        }

    companion object {
        /**
         * Builds the month, biggest budget first.
         *
         * Ordered by what was budgeted rather than by what was spent, so the
         * rows do not reshuffle themselves every time money is logged. A list
         * that reorders under you while you read it is worse than one that is
         * in a slightly less useful order.
         */
        fun of(
            income: Double,
            budgets: Map<ExpenseCategory, Double>,
            spending: Map<ExpenseCategory, Double>,
            totalSpent: Double = spending.values.sum(),
        ): BudgetSummary {
            val lines = budgets.entries
                .map { (category, amount) ->
                    BudgetLine(
                        category = category,
                        budget = amount,
                        spent = spending[category] ?: 0.0,
                    )
                }
                .sortedWith(compareByDescending<BudgetLine> { it.budget }.thenBy { it.category.label })
            return BudgetSummary(income = income, spent = totalSpent, lines = lines)
        }
    }
}
