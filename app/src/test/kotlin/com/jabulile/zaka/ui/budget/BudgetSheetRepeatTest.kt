package com.jabulile.zaka.ui.budget

import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.jabulile.zaka.core.BudgetSummary
import com.jabulile.zaka.core.ExpenseCategory
import com.jabulile.zaka.ui.theme.ZakaTheme
import java.time.YearMonth
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Every month, or this month only, in the budget sheet. */
@RunWith(RobolectricTestRunner::class)
class BudgetSheetRepeatTest {
    @get:Rule
    val compose = createComposeRule()

    @Before
    fun english() = Locale.setDefault(Locale.ENGLISH)

    private val december = YearMonth.of(2026, 12)

    private fun state(onceOff: Set<ExpenseCategory>) = BudgetUiState(
        summary = BudgetSummary.of(
            income = 18_000.0,
            budgets = mapOf(ExpenseCategory.DATES to 900.0),
            spending = emptyMap(),
        ),
        unbudgeted = ExpenseCategory.entries.filterNot { it == ExpenseCategory.DATES },
        onceOff = onceOff,
        month = december,
        loaded = true,
    )

    @Test
    fun `a new budget starts as every month, and saving says so`() {
        var saved: Triple<ExpenseCategory, Double, Boolean>? = null
        compose.setContent {
            ZakaTheme {
                BudgetSheet(
                    state = state(emptySet()),
                    editing = ExpenseCategory.DATES,
                    onSave = { c, a, once -> saved = Triple(c, a, once) },
                    onRemove = {},
                    onClose = {},
                )
            }
        }
        compose.onNodeWithText("Every month").assertIsSelected()
        compose.onNodeWithText("December only").assertIsNotSelected()
        compose.onNodeWithText("Save budget").performScrollTo().performClick()
        assertEquals(Triple(ExpenseCategory.DATES, 900.0, false), saved)
    }

    @Test
    fun `editing a once-off reopens as this month only`() {
        var saved: Triple<ExpenseCategory, Double, Boolean>? = null
        compose.setContent {
            ZakaTheme {
                BudgetSheet(
                    state = state(setOf(ExpenseCategory.DATES)),
                    editing = ExpenseCategory.DATES,
                    onSave = { c, a, once -> saved = Triple(c, a, once) },
                    onRemove = {},
                    onClose = {},
                )
            }
        }
        compose.onNodeWithText("December only").assertIsSelected()
        compose.onNodeWithText("Save budget").performScrollTo().performClick()
        assertEquals(true, saved?.third)
    }
}
