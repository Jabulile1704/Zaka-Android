package com.jabulile.zaka.data

import com.jabulile.zaka.core.DayGroup
import com.jabulile.zaka.core.Expense
import com.jabulile.zaka.core.ExpenseCategory
import com.jabulile.zaka.core.MonthWindow
import com.jabulile.zaka.core.SpendBreakdown
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * Everything the screens need from the expense store, already in the shape
 * they need it.
 *
 * Grouping and totalling happen here rather than in a composable: the list
 * screen gets days that are already bucketed and already added up, so
 * recomposition never re-folds the whole month.
 */
class ExpenseRepository(
    private val dao: ExpenseDao,
    private val zone: ZoneId = ZoneId.systemDefault(),
) {
    fun observeDays(): Flow<List<DayGroup>> =
        dao.observeAll().map { rows -> DayGroup.group(rows.map { it.toDomain() }, zone) }

    fun observeMonth(month: YearMonth): Flow<List<Expense>> =
        MonthWindow.of(month, zone).let { window ->
            dao.observeBetween(window.start.toEpochMilli(), window.endExclusive.toEpochMilli())
                .map { rows -> rows.map { it.toDomain() } }
        }

    fun observeMonthTotal(month: YearMonth): Flow<Double> =
        MonthWindow.of(month, zone).let { window ->
            dao.observeTotalBetween(
                window.start.toEpochMilli(),
                window.endExclusive.toEpochMilli(),
            )
        }

    fun observeMonthBreakdown(month: YearMonth): Flow<Map<ExpenseCategory, Double>> =
        observeMonth(month).map { SpendBreakdown.totals(it) }

    /**
     * Totals for several months at once, in the order asked for.
     *
     * One flow rather than a handful the caller has to stitch together: the
     * header wants this month, last month and the four before it to draw a
     * trend, and combining six flows at the call site would put that plumbing
     * in a view model where it would be copied the next time something needs
     * it. Empty in, empty out.
     */
    fun observeMonthTotals(months: List<YearMonth>): Flow<List<Double>> =
        if (months.isEmpty()) {
            flowOf(emptyList())
        } else {
            combine(months.map { observeMonthTotal(it) }) { totals -> totals.toList() }
        }

    suspend fun find(id: Long): Expense? = dao.find(id)?.toDomain()

    /**
     * Inserts a new expense or updates an existing one, and returns its id.
     * An id of zero means new, which is what the add form hands over.
     *
     * **Null when an update changed nothing**, which happens when the expense
     * was deleted from somewhere else while the form was open. Reporting the
     * id regardless would have been a save that quietly did not happen.
     */
    suspend fun save(expense: Expense): Long? =
        if (expense.id == 0L) {
            dao.insert(expense.toEntity())
        } else {
            expense.id.takeIf { dao.update(expense.toEntity()) > 0 }
        }

    /** Puts a deleted expense back exactly as it was, its id included. */
    suspend fun restore(expense: Expense): Long = dao.insert(expense.toEntity())

    suspend fun delete(id: Long) = dao.deleteById(id)
}
