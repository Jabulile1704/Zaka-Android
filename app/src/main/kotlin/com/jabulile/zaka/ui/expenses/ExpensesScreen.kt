package com.jabulile.zaka.ui.expenses

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.shape.CircleShape
import com.jabulile.zaka.ui.components.LineIcons
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.jabulile.zaka.ui.components.MoneyFigure
import com.jabulile.zaka.ui.components.animatedAmount
import com.jabulile.zaka.ui.components.animatedFill
import com.jabulile.zaka.ui.components.ScreenHeader
import com.jabulile.zaka.ui.components.GlassIconButton
import com.jabulile.zaka.ui.components.ZakaType
import java.time.format.DateTimeFormatter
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
    onSettings: () -> Unit = {},
) {
    val locale = LocalConfiguration.current.locales[0]
    val header = @Composable {
        ScreenHeader(
            title = stringResource(R.string.tab_expenses),
            subtitle = state.today.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale)),
        ) {
            GlassIconButton(
                icon = LineIcons.Settings,
                contentDescription = stringResource(R.string.settings_title),
                onClick = onSettings,
            )
        }
    }

    // The header stays on the empty screen too: a new phone is exactly
    // where someone goes looking for "restore a backup".
    if (state.loaded && state.days.isEmpty()) {
        Column(modifier = modifier.fillMaxSize()) {
            header()
            EmptyExpenses(modifier = Modifier.fillMaxWidth().weight(1f))
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        // The navigation bar floats clear of the bottom edge and the add
        // button sits above it, so the last row needs room to be scrolled out
        // from under both rather than stopping behind them.
        contentPadding = PaddingValues(bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item(key = "title") { header() }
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
 * The month's spending, as the design's first panel: the figure, what is left
 * of the income, and a bar of how much has gone.
 *
 * The six-month trend that used to sit here is on Insights now, where the
 * design puts it, labelled.
 */
@Composable
private fun MonthHeader(state: ExpensesUiState, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.spent_this_month)
    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 4.dp),
        shape = RoundedCornerShape(28.dp),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = label.uppercase(LocalConfiguration.current.locales[0]),
                style = ZakaType.overline,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // Counts up from R0 when the screen opens; screen readers get
            // the real total from the bar's description below.
            MoneyFigure(
                amount = animatedAmount(state.monthTotal),
                style = ZakaType.figure(size = 40),
                centsStyle = SpanStyle(
                    fontSize = 22.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
            if (state.hasIncome) {
                IncomeBar(state = state)
            } else {
                Text(
                    text = stringResource(R.string.per_day_rate, Money.rounded(state.perDay)),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * What is left of the income, then the bar. Only drawn once an income has
 * been set on the Budgets tab: without one there is nothing to be a fraction
 * of, and a bar against an assumed figure would be a number the app made up.
 *
 * Amber at four fifths, red past the end: a bar that stays calm until the
 * money is gone tells you at the one moment it is too late to act on.
 */
@Composable
private fun IncomeBar(state: ExpensesUiState, modifier: Modifier = Modifier) {
    val over = state.isOverIncome
    val share = state.incomeFraction
    val colour = when {
        over -> ZakaColors.overBar
        share >= NEARLY_GONE -> ZakaColors.warning
        else -> MaterialTheme.colorScheme.primary
    }
    val note = if (over) {
        stringResource(
            R.string.income_over_by_of,
            Money.rounded(-state.incomeLeft),
            Money.rounded(state.monthlyIncome),
        )
    } else {
        stringResource(
            R.string.income_left_of_your,
            Money.rounded(state.incomeLeft),
            Money.rounded(state.monthlyIncome),
        )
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
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = note,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (over) ZakaColors.overText else ZakaColors.goodText,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .background(
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.15f),
                    RoundedCornerShape(4.dp),
                ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFill(share))
                    .height(8.dp)
                    .background(colour, RoundedCornerShape(4.dp)),
            )
        }
    }
}

/** Where the bar turns amber: four fifths of the income gone. */
private const val NEARLY_GONE = 0.8f

/**
 * One Filter button in place of three chips. It says which filter is on, and
 * tapping it opens the choices; the list underneath gets the row back.
 */
@Composable
private fun FilterRow(
    selected: ExpenseFilter,
    onFilter: (ExpenseFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    val filterLabel = stringResource(R.string.filter_button)
    val current = stringResource(selected.labelRes())
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        contentAlignment = Alignment.TopEnd,
    ) {
        Box {
        GlassSurface(
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClickLabel = filterLabel) { open = true }
                .semantics { contentDescription = "$filterLabel, $current" },
            shape = CircleShape,
            elevation = 2.dp,
        ) {
            Row(
                modifier = Modifier
                    .height(40.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    LineIcons.Expenses,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
                Text(filterLabel, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    "· $current",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            shape = RoundedCornerShape(18.dp),
        ) {
            ExpenseFilter.entries.forEach { choice ->
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(choice.labelRes()),
                            fontWeight = if (choice == selected) FontWeight.Bold else FontWeight.Normal,
                        )
                    },
                    trailingIcon = if (choice == selected) {
                        { Icon(Icons.Default.Check, contentDescription = null) }
                    } else {
                        null
                    },
                    onClick = {
                        onFilter(choice)
                        open = false
                    },
                )
            }
        }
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
            .padding(horizontal = 20.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DayHeading(day = day, today = today)
        GlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                day.expenses.forEachIndexed { index, expense ->
                    ExpenseRow(
                        expense = expense,
                        onEdit = { onEdit(expense.id) },
                        onDelete = { onDelete(expense.id) },
                    )
                    if (index < day.expenses.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f),
                        )
                    }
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
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The day's name only, as the design has it. Its total is still read
        // out with the heading, for anyone listening rather than looking.
        Text(
            text = title,
            style = ZakaType.section,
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
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CategoryDot(category = expense.category)
            Spacer(Modifier.width(8.dp))
            // The category first and the note under it, as the design sets
            // the row: the category is what the eye scans a day for.
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = expense.category.label,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (expense.hasNote) {
                    Text(
                        text = expense.note,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            MoneyText(
                amount = expense.amount,
                style = androidx.compose.ui.text.TextStyle(
                    fontFamily = com.jabulile.zaka.ui.theme.Inter,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                ),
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
