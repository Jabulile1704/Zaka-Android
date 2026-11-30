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
import kotlinx.coroutines.flow.MutableStateFlow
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
    val month: YearMonth,
    /** Days left in the month, today included. The figure that makes it urgent. */
    val daysLeft: Int = 0,
    val loaded: Boolean = false,
)

/**
 * The budget screen's state: what comes in, what is allowed out, and what has
 * actually gone.
 *
 * Budgets carry forward rather than being set per month. Re-entering them
 * every month is the thing that makes people stop using a budget app, and a
 * budget that resets to nothing on the first is worse than no budget at all.
 */
class BudgetViewModel(
    private val budgets: BudgetRepository,
    private val expenses: ExpenseRepository,
    private val preferences: ZakaPreferences,
    private val zone: ZoneId = ZoneId.systemDefault(),
    private val clock: Clock = Clock.system(zone),
) : ViewModel() {
    // Seeded from storage and then kept here, so an edit shows immediately
    // rather than waiting for a round trip through SharedPreferences.
    private val income = MutableStateFlow(preferences.monthlyIncome)

    val state: StateFlow<BudgetUiState> =
        flow {
            // Read inside the flow, not at construction: the month and the
            // days left both go stale if the app is left open overnight.
            val today = LocalDate.now(clock)
            val month = YearMonth.from(today)
            emitAll(
                combine(
                    budgets.observeAll(),
                    expenses.observeMonthBreakdown(month),
                    expenses.observeMonthTotal(month),
                    income,
                ) { budgets, spending, total, income ->
                    BudgetUiState(
                        summary = BudgetSummary.of(
                            income = income,
                            budgets = budgets,
                            spending = spending,
                            totalSpent = total,
                        ),
                        unbudgeted = ExpenseCategory.entries.filterNot { it in budgets },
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
        val cleaned = amount.coerceAtLeast(0.0)
        preferences.monthlyIncome = cleaned
        income.value = cleaned
    }

    /** Sets a budget, or clears it when the amount is nothing. */
    fun setBudget(category: ExpenseCategory, amount: Double) {
        viewModelScope.launch { budgets.set(category, amount) }
    }

    fun removeBudget(category: ExpenseCategory) {
        viewModelScope.launch { budgets.remove(category) }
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
