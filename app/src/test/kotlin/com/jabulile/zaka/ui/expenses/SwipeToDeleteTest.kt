package com.jabulile.zaka.ui.expenses

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.performTouchInput
import com.jabulile.zaka.core.DayGroup
import com.jabulile.zaka.core.Expense
import com.jabulile.zaka.core.ExpenseCategory
import com.jabulile.zaka.ui.theme.ZakaTheme
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Swiping a row away, and what happens when the same row comes back.
 *
 * The view model tests prove that undo restores an expense with its original
 * id. They cannot see what that does to the list, because they never render
 * one — and what it did was delete it again. The row's swipe state is saved
 * against the expense id, so an expense put back under the id it had came
 * back with the box still held open and dismissed itself on the first frame.
 * Undo looked like it did nothing.
 */
@RunWith(RobolectricTestRunner::class)
class SwipeToDeleteTest {
    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 11, 25)

    /**
     * A deliberate drag rather than [swipeLeft], which only travels the width
     * of the node it is called on — far short of the dismiss threshold when
     * that node is a short line of text.
     */
    private fun androidx.compose.ui.test.TouchInjectionScope.dragRowAway() {
        down(centerRight)
        repeat(24) { moveBy(Offset(-60f, 0f)) }
        up()
    }

    private fun expense(id: Long) = Expense(
        id = id,
        amount = 45.50,
        category = ExpenseCategory.TRANSPORT,
        date = Instant.parse("2026-11-25T10:00:00Z"),
        note = "Uber home",
    )

    private fun stateOf(expenses: List<Expense>) = ExpensesUiState(
        days = if (expenses.isEmpty()) emptyList() else listOf(DayGroup(today, expenses)),
        today = today,
        loaded = true,
    )

    @Test
    fun `a swipe deletes the row once`() {
        var deletions = 0
        compose.setContent {
            ZakaTheme {
                ExpensesScreen(
                    state = stateOf(listOf(expense(7))),
                    onEdit = {},
                    onDelete = { deletions += 1 },
                )
            }
        }

        compose.onNodeWithText("Uber home").performTouchInput { dragRowAway() }
        compose.waitForIdle()

        assertEquals(1, deletions)
    }

    @Test
    fun `an expense put back under its own id does not delete itself again`() {
        var deletions = 0
        var expenses by mutableStateOf(listOf(expense(7)))

        compose.setContent {
            ZakaTheme {
                ExpensesScreen(
                    state = stateOf(expenses),
                    onEdit = {},
                    onDelete = {
                        deletions += 1
                        expenses = emptyList()
                    },
                )
            }
        }

        compose.onNodeWithText("Uber home").performTouchInput { dragRowAway() }
        compose.waitForIdle()
        assertEquals("the swipe deletes it", 1, deletions)

        // Undo: the very same expense, under the very same id.
        expenses = listOf(expense(7))
        compose.waitForIdle()

        assertEquals("and it stays deleted exactly once", 1, deletions)
        compose.onNodeWithText("Uber home").assertExists()
    }
}
