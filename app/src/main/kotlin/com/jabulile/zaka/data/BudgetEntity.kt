package com.jabulile.zaka.data

import androidx.room.ColumnInfo
import androidx.room.Entity

/**
 * What one category is allowed: every month, or one month only.
 *
 * [month] is blank for a budget that carries forward, so setting rent once
 * sets it for every month until it is changed. A month such as "2026-12"
 * makes it a once-off for that month alone; for that month it wins over the
 * every-month budget, and the month after, the every-month one applies again.
 *
 * Keyed by category and month together, so the database itself keeps it to
 * one every-month budget and one once-off per month for each category.
 */
@Entity(tableName = "budgets", primaryKeys = ["category", "month"])
data class BudgetEntity(
    val category: String,
    val amount: Double,
    @ColumnInfo(defaultValue = EVERY_MONTH)
    val month: String = EVERY_MONTH,
) {
    companion object {
        /** The [month] of a budget that applies to every month. */
        const val EVERY_MONTH = ""
    }
}
