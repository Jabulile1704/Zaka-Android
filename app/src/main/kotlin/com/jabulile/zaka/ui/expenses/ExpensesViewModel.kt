package com.jabulile.zaka.ui.expenses

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.jabulile.zaka.core.CsvExport
import com.jabulile.zaka.core.CsvFile
import com.jabulile.zaka.core.DayGroup
import com.jabulile.zaka.core.Expense
import com.jabulile.zaka.data.ExpenseRepository
import com.jabulile.zaka.data.ZakaPreferences
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * One immutable state for the whole screen.
 *
 * [days] arrives already bucketed and already totalled, and [today] comes with
 * it so a day heading never has to ask the clock during composition.
 */
/**
 * Which slice of the list is on screen.
 *
 * Filtering happens over days that are already grouped and already totalled,
 * so switching one of these costs a list copy rather than a query. The day
 * totals stay the day's real total: a filter narrows which days are shown,
 * it does not change what a day came to.
 */
enum class ExpenseFilter {
    ALL,
    THIS_WEEK,
    THIS_MONTH,
    ;

    fun applyTo(days: List<DayGroup>, today: LocalDate): List<DayGroup> = when (this) {
        ALL -> days
        // Seven days back including today, not "since Monday": on a Tuesday
        // the second reading leaves you comparing one day against someone
        // else's seven.
        THIS_WEEK -> days.filter { !it.day.isBefore(today.minusDays(6)) }
        THIS_MONTH -> days.filter { YearMonth.from(it.day) == YearMonth.from(today) }
    }
}

data class ExpensesUiState(
    /** Everything, whatever the filter. This is what an export writes. */
    val days: List<DayGroup> = emptyList(),
    val filter: ExpenseFilter = ExpenseFilter.ALL,
    val monthTotal: Double = 0.0,
    /** Last month's total, for the comparison beside this month's. */
    val previousMonthTotal: Double = 0.0,
    /**
     * The last six months' totals, oldest first, this month last. Six bars of
     * context for the price of one query.
     */
    val recentMonths: List<Double> = emptyList(),
    /**
     * Required rather than defaulted to `LocalDate.now()`: a default would
     * read the system zone while everything else here reads the injected
     * clock, which is the sort of disagreement that only shows up abroad.
     */
    val today: LocalDate,
    val loaded: Boolean = false,
    /** Set when an export is ready for the share sheet. */
    val export: CsvFile? = null,
    /** The expense just deleted, while undoing it is still offered. */
    val undoable: Expense? = null,
    /**
     * What comes in each month, as set on the Budget tab, or zero when it has
     * not been said. The headline figure is drawn against it.
     */
    val monthlyIncome: Double = 0.0,
) {
    /** Whether there is an income to draw the month's spending against. */
    val hasIncome: Boolean
        get() = monthlyIncome > 0.0

    /**
     * How much of the month's income has gone, from 0 to 1.
     *
     * Clamped at the top: past the income the bar is full and the figure
     * beside it says by how much. A bar that could run past its own end would
     * have to be drawn at some arbitrary scale, and the one thing it has to
     * say — that there is none left — it already says at full.
     */
    val incomeFraction: Float
        get() = if (hasIncome) (monthTotal / monthlyIncome).toFloat().coerceIn(0f, 1f) else 0f

    /** What is left of the income. Negative once it has been overspent. */
    val incomeLeft: Double
        get() = monthlyIncome - monthTotal

    val isOverIncome: Boolean
        get() = hasIncome && monthTotal > monthlyIncome

    /**
     * What the list draws: [days] narrowed by [filter].
     *
     * Derived rather than stored. It was a second constructor field at first,
     * and the accessibility tests caught that immediately: anything building
     * this state without remembering to filter the list itself got an empty
     * screen. Two fields that must agree are a bug waiting for the one place
     * that forgets.
     */
    val visibleDays: List<DayGroup>
        get() = filter.applyTo(days, today)

    /**
     * Spent per day so far this month.
     *
     * Divided by the days elapsed, not the days in the month: on the third of
     * the month, dividing by thirty-one would flatter you into thinking you
     * were spending a tenth of what you are.
     */
    val perDay: Double
        get() = if (today.dayOfMonth > 0) monthTotal / today.dayOfMonth else 0.0

    /**
     * How this month compares with last, as a fraction. Null when there is
     * nothing to compare against, which is every first month of an install
     * and is not the same as "no change".
     */
    val monthChange: Double?
        get() = if (previousMonthTotal > 0.0) {
            (monthTotal - previousMonthTotal) / previousMonthTotal
        } else {
            null
        }
}

class ExpensesViewModel(
    private val expenses: ExpenseRepository,
    private val zone: ZoneId = ZoneId.systemDefault(),
    private val clock: Clock = Clock.system(zone),
    /**
     * The monthly income, from the preferences' own flow.
     *
     * A flow rather than the [ZakaPreferences] object: this view model has no
     * other use for preferences, and taking the figure itself keeps it
     * testable without a Context.
     */
    private val income: Flow<Double> = flowOf(0.0),
) : ViewModel() {
    /**
     * The date is read inside the flow, not when this view model is built.
     *
     * Reading it once at construction pinned the month-to-date total to
     * whichever month the process started in: leave the app open overnight on
     * the first and the strip above the tabs keeps totalling last month while
     * the list above it shows this one. Day headings went stale the same way.
     *
     * `WhileSubscribed` restarts this block when the screen is observed again,
     * so returning to the app after midnight re-reads both.
     */
    private val pending = MutableStateFlow<CsvFile?>(null)
    private val undoable = MutableStateFlow<Expense?>(null)
    private val filter = MutableStateFlow(ExpenseFilter.ALL)

    val state: StateFlow<ExpensesUiState> =
        flow {
            val today = LocalDate.now(clock)
            val thisMonth = YearMonth.from(today)
            // Oldest first, this month last, so the bars read left to right.
            val months = (MONTHS_OF_CONTEXT - 1 downTo 0)
                .map { thisMonth.minusMonths(it.toLong()) }

            emitAll(
                combine(
                    expenses.observeDays(),
                    expenses.observeMonthTotals(months),
                    pending,
                    undoable,
                    filter,
                    // Sixth flow: combine is typed up to five, so the income
                    // joins through a nested one.
                    income,
                ) { values ->
                    @Suppress("UNCHECKED_CAST")
                    val days = values[0] as List<DayGroup>
                    @Suppress("UNCHECKED_CAST")
                    val totals = values[1] as List<Double>
                    val export = values[2] as CsvFile?
                    val undoable = values[3] as Expense?
                    val filter = values[4] as ExpenseFilter
                    val income = values[5] as Double
                    ExpensesUiState(
                        days = days,
                        filter = filter,
                        monthTotal = totals.lastOrNull() ?: 0.0,
                        previousMonthTotal = totals.getOrElse(totals.size - 2) { 0.0 },
                        recentMonths = totals,
                        today = today,
                        loaded = true,
                        export = export,
                        undoable = undoable,
                        monthlyIncome = income,
                    )
                },
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = ExpensesUiState(today = LocalDate.now(clock)),
        )

    /**
     * Deletes, and keeps the record so it can be put back.
     *
     * One swipe used to remove an expense permanently, with no confirmation
     * and no way back. Holding the deleted record until the notice goes away
     * is cheaper than a confirmation dialog on every delete, and it does not
     * punish the common case of meaning it.
     */
    fun delete(id: Long) {
        viewModelScope.launch {
            val doomed = expenses.find(id) ?: return@launch
            expenses.delete(id)
            undoable.value = doomed
        }
    }

    /** Puts the last deleted expense back, with its original id and place. */
    fun undoDelete() {
        val restored = undoable.value ?: return
        undoable.value = null
        viewModelScope.launch { expenses.restore(restored) }
    }

    /** The offer has been shown and has expired. */
    fun undoExpired() {
        undoable.value = null
    }

    fun filterBy(choice: ExpenseFilter) {
        filter.value = choice
    }

    /**
     * Everything logged, as CSV. Built from the state the screen already
     * holds rather than from a second query: the list is the whole table.
     */
    fun export() {
        val all = state.value.days.flatMap { it.expenses }
        pending.value = CsvExport.expenses(all, zone, LocalDate.now(clock))
    }

    fun exportShared() {
        pending.value = null
    }

    companion object {
        /** Long enough to survive a rotation without re-querying. */
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        /** This month and the five before it: enough to see a shape. */
        private const val MONTHS_OF_CONTEXT = 6

        fun factory(
            expenses: ExpenseRepository,
            preferences: ZakaPreferences,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ExpensesViewModel(
                    expenses = expenses,
                    income = preferences.monthlyIncomeFlow,
                )
            }
        }
    }
}
