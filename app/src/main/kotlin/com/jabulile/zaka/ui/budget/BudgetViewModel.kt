package com.jabulile.zaka.ui.budget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.jabulile.zaka.core.BudgetSummary
import com.jabulile.zaka.core.ExpenseCategory
import com.jabulile.zaka.data.BudgetRepository
import com.jabulile.zaka.data.ExpenseRepository
import com.jabulile.zaka.data.ZakaPreferences
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BudgetUiState(
    val summary: BudgetSummary = BudgetSummary(income = 0.0, spent = 0.0, lines = emptyList()),
    /** Categories with no budget set, offered for adding one. */
    val unbudgeted: List<ExpenseCategory> = emptyList(),
    /** Categories whose budget this month is a once-off, for this month only. */
    val onceOff: Set<ExpenseCategory> = emptySet(),
    val month: YearMonth,
    /** Days left in the month, today included. The figure that makes it urgent. */
    val daysLeft: Int = 0,
    val loaded: Boolean = false,
)

/**
 * The budget screen's state: what comes in, what is allowed out, and what has
 * actually gone.
 *
 * Budgets carry forward by default rather than being set per month.
 * Re-entering them every month is the thing that makes people stop using a
 * budget app. A once-off is the exception the person chooses: a month with a
 * holiday or a birthday in it, after which the usual budget applies again.
 */
class BudgetViewModel(
    private val budgets: BudgetRepository,
    private val expenses: ExpenseRepository,
    private val preferences: ZakaPreferences,
    private val zone: ZoneId = ZoneId.systemDefault(),
    private val clock: Clock = Clock.system(zone),
) : ViewModel() {
    // The preferences' own flow, not a copy held here: the expenses screen
    // draws a bar against the same figure, and two copies of it drift.
    private val income = preferences.monthlyIncomeFlow

    val state: StateFlow<BudgetUiState> =
        flow {
            // Read inside the flow, not at construction: the month and the
            // days left both go stale if the app is left open overnight.
            val today = LocalDate.now(clock)
            val month = YearMonth.from(today)
            emitAll(
                combine(
                    budgets.observeFor(month),
                    expenses.observeMonthBreakdown(month),
                    expenses.observeMonthTotal(month),
                    income,
                ) { monthBudgets, spending, total, income ->
                    val budgets = monthBudgets.mapValues { it.value.amount }
                    BudgetUiState(
                        summary = BudgetSummary.of(
                            income = income,
                            budgets = budgets,
                            spending = spending,
                            totalSpent = total,
                        ),
                        unbudgeted = ExpenseCategory.entries.filterNot { it in budgets },
                        onceOff = monthBudgets.filterValues { it.onceOff }.keys,
                        month = month,
                        daysLeft = month.lengthOfMonth() - today.dayOfMonth + 1,
                        loaded = true,
                    )
                },
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = BudgetUiState(month = YearMonth.now(clock)),
        )

    fun setIncome(amount: Double) {
        preferences.monthlyIncome = amount.coerceAtLeast(0.0)
    }

    /**
     * Sets a budget, or clears it when the amount is nothing. [onceOff] makes
     * it this month's only; otherwise it carries forward every month.
     */
    fun setBudget(category: ExpenseCategory, amount: Double, onceOff: Boolean = false) {
        val month = YearMonth.now(clock)
        viewModelScope.launch { budgets.set(category, amount, onlyIn = if (onceOff) month else null) }
    }

    fun removeBudget(category: ExpenseCategory) {
        viewModelScope.launch { budgets.remove(category, YearMonth.now(clock)) }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        fun factory(
            budgets: BudgetRepository,
            expenses: ExpenseRepository,
            preferences: ZakaPreferences,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { BudgetViewModel(budgets, expenses, preferences) }
        }
    }
}
