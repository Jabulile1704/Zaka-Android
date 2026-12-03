package com.jabulile.zaka.ui.expenses

import com.jabulile.zaka.ui.components.monthAndYear
import androidx.compose.ui.text.font.FontWeight
import com.jabulile.zaka.core.BudgetSummary
import com.jabulile.zaka.ui.components.CardLabel
import com.jabulile.zaka.ui.components.GlassBar
import com.jabulile.zaka.ui.components.GlowDot
import com.jabulile.zaka.ui.components.GoodNews
import com.jabulile.zaka.ui.components.ScreenHeader
import com.jabulile.zaka.ui.theme.color
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.graphics.Color
import com.jabulile.zaka.ui.components.glass
import com.jabulile.zaka.ui.components.groupedShape
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jabulile.zaka.R
import com.jabulile.zaka.core.DayGroup
import com.jabulile.zaka.core.Expense
import com.jabulile.zaka.core.Money
import com.jabulile.zaka.ui.components.CategoryMark
import com.jabulile.zaka.ui.components.MoneyText
import com.jabulile.zaka.ui.components.ZakaIcons
import java.time.LocalDate
import java.time.format.TextStyle
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Everything logged, grouped by day, newest first. Tap a row to edit it, swipe
 * it away to delete it.
 */
@Composable
fun ExpensesScreen(
    state: ExpensesUiState,
    onEdit: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onExport: () -> Unit = {},
    onFilter: (ExpenseFilter) -> Unit = {},
    /** This month's budget, when one is set: the header measures against it. */
    budget: BudgetSummary? = null,
) {
    if (state.loaded && state.days.isEmpty()) {
        EmptyExpenses(modifier = modifier.fillMaxSize())
        return
    }

    LazyColumn(modifier = modifier.fillMaxSize()) {
        item(key = "title") {
            ScreenHeader(
                eyebrow = monthAndYear(state.today),
                title = stringResource(R.string.tab_expenses),
            )
        }
        item(key = "header") { MonthHeader(state = state, budget = budget) }
        item(key = "filters") {
            FilterRow(selected = state.filter, onFilter = onFilter)
        }

        state.visibleDays.forEach { day ->
            item(key = "day-${day.day}") {
                DayHeading(day = day, today = state.today)
            }
            itemsIndexed(items = day.expenses, key = { _, item -> item.id }) { index, expense ->
                ExpenseRow(
                    expense = expense,
                    first = index == 0,
                    last = index == day.expenses.lastIndex,
                    onEdit = { onEdit(expense.id) },
                    onDelete = { onDelete(expense.id) },
                )
            }
        }

        if (state.visibleDays.isEmpty()) {
            item(key = "nothing-in-filter") { NothingInFilter() }
        }

        item(key = "export") { ExportRow(onExport = onExport) }
    }
}

/**
 * The month, its total, the rate it is going at, and six months of shape.
 *
 * All of this was already in the app and only the total was stated, in
 * thirteen-point type in the strip above the tabs. A tracker whose headline
 * number is its smallest number has its priorities the wrong way round.
 */
@Composable
private fun MonthHeader(
    state: ExpensesUiState,
    budget: BudgetSummary?,
    modifier: Modifier = Modifier,
) {
    val change = state.monthChange
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp)
            .glass()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        CardLabel(stringResource(R.string.spent_this_month))

        MoneyText(
            amount = state.monthTotal,
            style = MaterialTheme.typography.displaySmall,
        )

        if (budget != null && budget.income > 0.0) {
            Text(
                text = stringResource(
                    if (budget.isOverspent) R.string.budget_over_your else R.string.budget_left_of_your,
                    Money.rounded(abs(budget.left)),
                    Money.rounded(budget.income),
                ),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (budget.isOverspent) MaterialTheme.colorScheme.error else GoodNews,
            )
            GlassBar(
                fraction = budget.fraction,
                color = if (budget.isOverspent) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                },
                height = 8.dp,
                modifier = Modifier.padding(top = 6.dp),
            )
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.per_day_rate, Money.rounded(state.perDay)),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = GoodNews,
                )
                if (change != null) {
                    Text("·", color = MaterialTheme.colorScheme.outline)
                    Text(
                        text = stringResource(
                            if (change >= 0) R.string.month_change_up else R.string.month_change_down,
                            abs(change * 100).roundToInt(),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/**
 * Six bars, the last one this month.
 *
 * Deliberately unlabelled. It is there to answer "is this month unusual?" at
 * a glance, and axis labels on a 34dp chart would be unreadable and would
 * invite it to be read as data, which the Insights tab does properly.
 */
@Composable
private fun MonthTrend(totals: List<Double>, modifier: Modifier = Modifier) {
    val peak = totals.maxOrNull() ?: 0.0
    val description = stringResource(R.string.month_trend_description, totals.size)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        totals.forEachIndexed { index, total ->
            val share = if (peak > 0) (total / peak).toFloat() else 0f
            Box(
                modifier = Modifier
                    .weight(1f)
                    // A month with nothing in it still gets a sliver, so the
                    // row reads as six months rather than as four.
                    .fillMaxHeight(share.coerceAtLeast(.06f))
                    .clip(RoundedCornerShape(3.dp))
                    .background(
                        if (index == totals.lastIndex) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                    ),
            )
        }
    }
}

@Composable
private fun FilterRow(
    selected: ExpenseFilter,
    onFilter: (ExpenseFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ExpenseFilter.entries.forEach { choice ->
            FilterChip(
                selected = choice == selected,
                onClick = { onFilter(choice) },
                label = { Text(stringResource(choice.labelRes())) },
            )
        }
    }
}

private fun ExpenseFilter.labelRes(): Int = when (this) {
    ExpenseFilter.ALL -> R.string.filter_all
    ExpenseFilter.THIS_WEEK -> R.string.filter_this_week
    ExpenseFilter.THIS_MONTH -> R.string.filter_this_month
}

@Composable
private fun NothingInFilter(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.filter_nothing),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 40.dp),
    )
}

/**
 * At the end of the list rather than behind an icon in a bar the app does not
 * have. Exporting is rare and deliberate, and the bottom of everything you
 * have recorded is a reasonable place to be offered a copy of it.
 */
@Composable
private fun ExportRow(onExport: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onExport)
            .padding(horizontal = 16.dp, vertical = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = ZakaIcons.Export,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = stringResource(R.string.export_expenses),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun DayHeading(
    day: DayGroup,
    today: LocalDate,
    modifier: Modifier = Modifier,
) {
    val title = day.title(today)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 8.dp)
            // One announcement for the heading, not two unrelated fragments.
            .clearAndSetSemantics {
                heading()
                contentDescription = "$title, ${Money.string(day.total)}"
            },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        MoneyText(
            amount = day.total,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ExpenseRow(
    expense: Expense,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    first: Boolean = true,
    last: Boolean = true,
) {
    // The delete happens here, in confirmValueChange, and the box is then told
    // *not* to settle into the dismissed state.
    //
    // Letting it settle was a real defect. A LazyColumn keys these rows by
    // expense id and this state is saved against that key, so an expense put
    // back by undo — with its original id, which is the whole point of undo —
    // came back with the box still holding itself open, fired this again on
    // its first frame and deleted itself a second time. Undo looked like it
    // did nothing at all.
    //
    // The row leaves the screen because the list no longer contains it, which
    // is the only thing that should ever remove it.
    //
    // Guarded so it can only fire once for this row: because the box is told
    // not to settle, it springs back, and a second flick before the list has
    // caught up would otherwise ask for the same expense twice. The guard is
    // a plain `remember`, so a row that leaves the list and comes back gets a
    // fresh one and can be deleted again.
    val alreadyAsked = remember(expense.id) { mutableStateOf(false) }
    val swipe = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart && !alreadyAsked.value) {
                alreadyAsked.value = true
                onDelete()
            }
            false
        },
    )
    val deleteLabel = stringResource(R.string.expense_delete_action)

    // Remembered, not rebuilt: a new action on every recomposition
    // invalidates the semantics node with it, on a list that re-emits
    // whenever any expense changes.
    val rowActions = remember(deleteLabel, onDelete) {
        listOf(CustomAccessibilityAction(deleteLabel) { onDelete(); true })
    }

    // A day's expenses read as one glass panel: the first row rounds the top,
    // the last the bottom, and a hairline separates the rows between.
    SwipeToDismissBox(
        state = swipe,
        modifier = modifier
            .padding(horizontal = 16.dp)
            .glass(shape = groupedShape(first = first, last = last), elevation = 0.dp),
        // One direction only. A row that deletes whichever way it is pushed is
        // too easy to lose an expense to.
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        // Only while a swipe is under way: the glass row is see-through, and
        // a bin icon showing through every row at rest would read as a
        // permanent warning.
        backgroundContent = {
            if (swipe.dismissDirection == SwipeToDismissBoxValue.EndToStart) {
                DeleteBackground()
            }
        },
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        onClickLabel = stringResource(R.string.expense_edit_action),
                        onClick = onEdit,
                    )
                    .semantics { customActions = rowActions }
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlowDot(color = expense.category.color)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = expense.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    // Only when there is a note to be the headline. Without
                    // this an expense with no note reads "Airtime" above
                    // "Airtime".
                    if (expense.hasNote) {
                        Text(
                            text = expense.category.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                MoneyText(
                    amount = expense.amount,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
            if (!last) {
                HorizontalDivider(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 18.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .6f),
                )
            }
        }
    }
}

@Composable
private fun DeleteBackground(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Icon(
            imageVector = ZakaIcons.Delete,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
        )
    }
}

@Composable
private fun EmptyExpenses(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.expenses_empty_title),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.expenses_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
