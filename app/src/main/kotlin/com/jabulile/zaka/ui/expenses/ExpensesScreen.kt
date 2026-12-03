package com.jabulile.zaka.ui.expenses

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import com.jabulile.zaka.ui.components.CategoryDot
import com.jabulile.zaka.ui.components.MoneyText
import com.jabulile.zaka.ui.components.ZakaIcons
import com.jabulile.zaka.ui.theme.GlassSurface
import com.jabulile.zaka.ui.theme.ZakaColors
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
) {
    if (state.loaded && state.days.isEmpty()) {
        EmptyExpenses(modifier = modifier.fillMaxSize())
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        // The navigation bar floats clear of the bottom edge and the add
        // button sits above it, so the last row needs room to be scrolled out
        // from under both rather than stopping behind them.
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item(key = "header") { MonthHeader(state = state) }
        item(key = "filters") {
            FilterRow(selected = state.filter, onFilter = onFilter)
        }

        state.visibleDays.forEach { day ->
            item(key = "day-${day.day}") {
                DayCard(
                    day = day,
                    today = state.today,
                    onEdit = onEdit,
                    onDelete = onDelete,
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
private fun MonthHeader(state: ExpensesUiState, modifier: Modifier = Modifier) {
    val change = state.monthChange
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Read through LocalConfiguration, not Locale.getDefault(): the
        // static read is invisible to composition, so the heading would keep
        // last locale's month name until something else happened to redraw it.
        val locale = LocalConfiguration.current.locales[0]
        Text(
            text = state.today.month
                .getDisplayName(TextStyle.FULL, locale)
                .uppercase(locale),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { heading() },
        )

        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.spent_this_month),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                MoneyText(
                    amount = state.monthTotal,
                    style = MaterialTheme.typography.displaySmall,
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.per_day_rate, Money.rounded(state.perDay)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (change != null) {
                        Text("·", color = MaterialTheme.colorScheme.outline)
                        Text(
                            text = stringResource(
                                if (change >= 0) {
                                    R.string.month_change_up
                                } else {
                                    R.string.month_change_down
                                },
                                abs(change * 100).roundToInt(),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (state.hasIncome) {
                    IncomeBar(state = state)
                }

                if (state.recentMonths.size > 1) {
                    MonthTrend(
                        totals = state.recentMonths,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
        }
    }
}

/**
 * The month's spending against the month's income.
 *
 * Only drawn once an income has been set on the Budget tab. Without one there
 * is nothing to be a fraction of, and a bar against an assumed figure would
 * be worse than no bar: it would be a number the app made up.
 *
 * Amber before the end rather than at it. A bar that stays calm until the
 * money is gone tells you at the one moment it is too late to act on.
 */
@Composable
private fun IncomeBar(state: ExpensesUiState, modifier: Modifier = Modifier) {
    val over = state.isOverIncome
    val share = state.incomeFraction
    val colour = when {
        over -> MaterialTheme.colorScheme.error
        share >= NEARLY_GONE -> ZakaColors.warning
        else -> MaterialTheme.colorScheme.primary
    }
    val note = if (over) {
        stringResource(R.string.income_over_by, Money.rounded(-state.incomeLeft))
    } else {
        stringResource(R.string.income_left_of, Money.rounded(state.incomeLeft))
    }
    val spoken = stringResource(
        R.string.income_bar_description,
        Money.string(state.monthTotal),
        Money.string(state.monthlyIncome),
        note,
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = spoken },
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        LinearProgressIndicator(
            progress = { share },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = colour,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
        Text(
            text = note,
            style = MaterialTheme.typography.bodySmall,
            color = if (over) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

/** Where the bar turns amber: four fifths of the income gone. */
private const val NEARLY_GONE = 0.8f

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

/**
 * One day: its date and total as a heading, its expenses on one pane of glass.
 *
 * The day used to be a sticky-ish heading followed by loose rows separated by
 * dividers. Grouping each day onto its own panel is what makes the list read
 * as a stack of days rather than as one long ledger, and it means the dividers
 * can go: the edge of the glass already says where a day ends.
 *
 * One list item rather than one per expense, so the panel can be drawn as a
 * single rounded surface. A day holds a handful of rows, so nothing is lost by
 * composing them together.
 */
@Composable
private fun DayCard(
    day: DayGroup,
    today: LocalDate,
    onEdit: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DayHeading(day = day, today = today)
        GlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column {
                day.expenses.forEach { expense ->
                    ExpenseRow(
                        expense = expense,
                        onEdit = { onEdit(expense.id) },
                        onDelete = { onDelete(expense.id) },
                    )
                }
            }
        }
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
            .padding(horizontal = 4.dp)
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
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        MoneyText(
            amount = day.total,
            style = MaterialTheme.typography.titleSmall,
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

    SwipeToDismissBox(
        state = swipe,
        modifier = modifier,
        // One direction only. A row that deletes whichever way it is pushed is
        // too easy to lose an expense to.
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            // Only while the row is actually being pushed. The row used to be
            // an opaque ListItem, which hid this; on glass the row is
            // transparent, so a bin icon drawn at rest showed through every
            // row in the list, on top of the amount.
            if (swipe.dismissDirection != SwipeToDismissBoxValue.Settled) {
                DeleteBackground()
            }
        },
    ) {
        // Not a ListItem: that paints an opaque container, which would put a
        // solid band over the glass it is sitting on. The row is laid out by
        // hand so the panel shows through it.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    onClickLabel = stringResource(R.string.expense_edit_action),
                    onClick = onEdit,
                )
                .semantics { customActions = rowActions }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CategoryDot(category = expense.category)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = expense.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                // Only when there is a note to be the headline. Without this
                // an expense with no note reads "Airtime" above "Airtime".
                if (expense.hasNote) {
                    Text(
                        text = expense.category.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            MoneyText(
                amount = expense.amount,
                style = MaterialTheme.typography.titleMedium,
            )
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
