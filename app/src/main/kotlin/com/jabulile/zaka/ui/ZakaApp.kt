package com.jabulile.zaka.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jabulile.zaka.R
import com.jabulile.zaka.core.Money
import com.jabulile.zaka.data.BudgetRepository
import com.jabulile.zaka.data.ExpenseRepository
import com.jabulile.zaka.data.LoyaltyCardRepository
import com.jabulile.zaka.data.ZakaPreferences
import com.jabulile.zaka.ui.components.MoneyText
import com.jabulile.zaka.ui.components.ShareCsvWhenRequested
import com.jabulile.zaka.ui.components.ZakaIcons
import com.jabulile.zaka.ui.budget.BudgetScreen
import com.jabulile.zaka.ui.budget.BudgetViewModel
import com.jabulile.zaka.ui.expenses.ExpensesScreen
import com.jabulile.zaka.ui.expenses.ExpensesViewModel
import com.jabulile.zaka.ui.form.ExpenseFormScreen
import com.jabulile.zaka.ui.form.ExpenseFormViewModel
import com.jabulile.zaka.ui.cards.CardCodeScreen
import com.jabulile.zaka.ui.cards.CardFormScreen
import com.jabulile.zaka.ui.cards.CardFormViewModel
import com.jabulile.zaka.ui.cards.CardScannerScreen
import com.jabulile.zaka.ui.cards.CardsScreen
import com.jabulile.zaka.ui.cards.CardsViewModel
import com.jabulile.zaka.ui.insights.InsightsScreen
import com.jabulile.zaka.ui.insights.InsightsViewModel

/**
 * The four tabs, and the month-to-date total that sits above them wherever you
 * are.
 *
 * No navigation library. Four destinations and one modal form do not need a
 * back stack: the tab and the expense being edited are `rememberSaveable`
 * state, which survives rotation and process death, and that is the whole
 * requirement. Revisit this the moment there are deep links or a third level
 * of screen.
 */
enum class ZakaTab(val labelRes: Int, val icon: ImageVector) {
    EXPENSES(R.string.tab_expenses, ZakaIcons.Expenses),
    BUDGET(R.string.tab_budget, ZakaIcons.Budget),
    INSIGHTS(R.string.tab_insights, ZakaIcons.Insights),
    CARDS(R.string.tab_cards, ZakaIcons.Cards),
}

@Composable
fun ZakaApp(
    expenses: ExpenseRepository,
    cards: LoyaltyCardRepository,
    budgets: BudgetRepository,
    preferences: ZakaPreferences,
    modifier: Modifier = Modifier,
    /** A tab asked for from outside: the tile, or the launcher shortcut. */
    openTab: ZakaTab? = null,
    onTabOpened: () -> Unit = {},
) {
    var tab by rememberSaveable { mutableStateOf(ZakaTab.EXPENSES) }

    // Honoured once and then cleared, so going to another tab by hand is not
    // undone the next time anything recomposes.
    LaunchedEffect(openTab) {
        if (openTab != null) {
            tab = openTab
            onTabOpened()
        }
    }
    var editing by rememberSaveable { mutableStateOf<Long?>(null) }
    var adding by rememberSaveable { mutableStateOf(false) }
    var cardShown by rememberSaveable { mutableStateOf<Long?>(null) }
    var cardEdited by rememberSaveable { mutableStateOf<Long?>(null) }
    var addingCard by rememberSaveable { mutableStateOf(false) }

    val cardsViewModel: CardsViewModel = viewModel(factory = CardsViewModel.factory(cards))
    val cardsState by cardsViewModel.state.collectAsStateWithLifecycle()

    // Anything full screen wins over the tabs, in the order it was opened.
    val editedCardId = cardEdited
    if (addingCard || editedCardId != null) {
        EditCard(
            cards = cards,
            cardId = editedCardId,
            onClose = {
                addingCard = false
                cardEdited = null
            },
            modifier = modifier,
        )
        return
    }

    val shownCard = cardShown?.let { id -> cardsState.cards.firstOrNull { it.id == id } }
    if (shownCard != null) {
        BackHandler { cardShown = null }
        Scaffold(modifier = modifier.fillMaxSize()) { insets ->
            CardCodeScreen(
                card = shownCard,
                onClose = { cardShown = null },
                modifier = Modifier.padding(insets),
            )
        }
        return
    }

    if (adding) {
        AddExpense(
            expenses = expenses,
            onDone = { adding = false },
            modifier = modifier,
        )
        return
    }

    val editingId = editing
    if (editingId != null) {
        EditExpense(
            expenses = expenses,
            expenseId = editingId,
            onClose = { editing = null },
            modifier = modifier,
        )
        return
    }

    val expensesViewModel: ExpensesViewModel =
        viewModel(factory = ExpensesViewModel.factory(expenses))
    val expensesState by expensesViewModel.state.collectAsStateWithLifecycle()

    // Deleting an expense is the one destructive thing the app does, so it
    // is offered back rather than confirmed in advance.
    val snackbars = remember { SnackbarHostState() }
    val deletedNotice = stringResource(R.string.expense_deleted)
    val undoLabel = stringResource(R.string.undo)

    LaunchedEffect(expensesState.undoable) {
        if (expensesState.undoable == null) return@LaunchedEffect
        val outcome = snackbars.showSnackbar(
            message = deletedNotice,
            actionLabel = undoLabel,
            withDismissAction = true,
            duration = SnackbarDuration.Long,
        )
        when (outcome) {
            SnackbarResult.ActionPerformed -> expensesViewModel.undoDelete()
            SnackbarResult.Dismissed -> expensesViewModel.undoExpired()
        }
    }

    val chooserTitle = stringResource(R.string.export_chooser)
    ShareCsvWhenRequested(
        file = expensesState.export,
        chooserTitle = chooserTitle,
        onShared = expensesViewModel::exportShared,
    )
    ShareCsvWhenRequested(
        file = cardsState.export,
        chooserTitle = chooserTitle,
        onShared = cardsViewModel::exportShared,
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbars) },
        bottomBar = {
            Column {
                // Not on Expenses, which now states the month in its own
                // header, and not on Insights, whose whole job is to state it.
                // Printing the same figure twice on one screen taught the eye
                // to skip both.
                if (tab == ZakaTab.CARDS) {
                    MonthToDate(total = expensesState.monthTotal)
                }
                // Five slots, with Add in the middle.
                //
                // It is not a NavigationBarItem, because it is not a
                // destination: nothing is ever "on" the Add tab, and drawing
                // it as a tab meant it could show a selected state it could
                // never actually hold. It is a button that happens to live in
                // the bar, in the easiest place on the screen to reach with a
                // thumb, which is what adding an expense deserves.
                NavigationBar {
                    ZakaTab.entries.forEachIndexed { index, candidate ->
                        if (index == ADD_SLOT) {
                            AddButton(onClick = { adding = true })
                        }
                        NavigationBarItem(
                            selected = tab == candidate,
                            onClick = { tab = candidate },
                            icon = {
                                Icon(imageVector = candidate.icon, contentDescription = null)
                            },
                            label = { Text(stringResource(candidate.labelRes)) },
                        )
                    }
                }
            }
        },
    ) { insets ->
        val content = Modifier.padding(insets)
        when (tab) {
            ZakaTab.EXPENSES -> ExpensesScreen(
                state = expensesState,
                onEdit = { editing = it },
                onDelete = expensesViewModel::delete,
                modifier = content,
                onExport = expensesViewModel::export,
                onFilter = expensesViewModel::filterBy,
            )

            ZakaTab.BUDGET -> Budget(
                budgets = budgets,
                expenses = expenses,
                preferences = preferences,
                modifier = content,
            )

            ZakaTab.INSIGHTS -> Insights(
                expenses = expenses,
                preferences = preferences,
                modifier = content,
            )
            ZakaTab.CARDS -> CardsScreen(
                state = cardsState,
                onShow = { cardShown = it },
                onEdit = { cardEdited = it },
                onDelete = cardsViewModel::delete,
                onAdd = { addingCard = true },
                modifier = content,
                onExport = cardsViewModel::export,
            )
        }
    }
}


/**
 * Where Add sits in the bar: after Expenses and Budget, before Insights and
 * Cards, so it lands in the middle of five.
 */
private const val ADD_SLOT = 2

/**
 * The Add button, in the centre of the navigation bar.
 *
 * Given the same width as a tab so the row stays evenly divided, and the same
 * height so nothing in the bar sits off the baseline, but drawn filled rather
 * than as an icon and a label — it is the one thing down there that does
 * something rather than going somewhere.
 */
@Composable
private fun RowScope.AddButton(onClick: () -> Unit) {
    val label = stringResource(R.string.add_expense)
    Box(
        modifier = Modifier
            .weight(1f)
            // A fixed height, not fillMaxHeight: inside the bar's Row that
            // asked for every pixel going, which grew the bottom bar to the
            // whole screen and left the list nothing to draw in.
            .height(56.dp)
            .clickable(
                onClick = onClick,
                role = Role.Button,
                onClickLabel = label,
            )
            .clearAndSetSemantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 56.dp, height = 34.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = ZakaIcons.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}

@Composable
private fun Insights(
    expenses: ExpenseRepository,
    preferences: ZakaPreferences,
    modifier: Modifier = Modifier,
) {
    val insights: InsightsViewModel =
        viewModel(factory = InsightsViewModel.factory(expenses, preferences))
    val state by insights.state.collectAsStateWithLifecycle()

    InsightsScreen(
        state = state,
        onPrevious = insights::previousMonth,
        onNext = insights::nextMonth,
        onStyle = insights::styleChosen,
        modifier = modifier,
    )
}

@Composable
private fun AddExpense(
    expenses: ExpenseRepository,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val form: ExpenseFormViewModel =
        viewModel(key = "add", factory = ExpenseFormViewModel.factory(expenses, null))
    val state by form.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.finished) {
        if (state.finished) {
            // Blank the form before leaving, so coming back to the tab is not
            // the last expense waiting to be saved again.
            form.reset()
            onDone()
        }
    }
    BackHandler(onBack = onDone)

    Scaffold(modifier = modifier.fillMaxSize()) { insets ->
        ExpenseFormScreen(
            state = state,
            onAmountChange = form::amountChanged,
            onCategoryChange = form::categoryChosen,
            onDateChange = form::dateChosen,
            onNoteChange = form::noteChanged,
            onSave = form::save,
            onDelete = form::delete,
            modifier = Modifier.padding(insets),
        )
    }
}

@Composable
private fun Budget(
    budgets: BudgetRepository,
    expenses: ExpenseRepository,
    preferences: ZakaPreferences,
    modifier: Modifier = Modifier,
) {
    val model: BudgetViewModel =
        viewModel(factory = BudgetViewModel.factory(budgets, expenses, preferences))
    val state by model.state.collectAsStateWithLifecycle()

    BudgetScreen(
        state = state,
        onSetIncome = model::setIncome,
        onSetBudget = model::setBudget,
        onRemoveBudget = model::removeBudget,
        modifier = modifier,
    )
}

@Composable
private fun EditCard(
    cards: LoyaltyCardRepository,
    cardId: Long?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val form: CardFormViewModel = viewModel(
        key = "card-${cardId ?: "new"}",
        factory = CardFormViewModel.factory(cards, cardId),
    )
    val state by form.state.collectAsStateWithLifecycle()
    var scanning by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.finished) {
        if (state.finished) {
            form.reset()
            onClose()
        }
    }
    BackHandler { if (scanning) scanning = false else onClose() }

    if (scanning) {
        Scaffold(modifier = modifier.fillMaxSize()) { insets ->
            CardScannerScreen(
                onScanned = {
                    form.scanned(it)
                    scanning = false
                },
                onCancel = { scanning = false },
                modifier = Modifier.padding(insets),
            )
        }
        return
    }

    Scaffold(modifier = modifier.fillMaxSize()) { insets ->
        CardFormScreen(
            state = state,
            onName = form::nameChanged,
            onNumber = form::numberChanged,
            onSymbology = form::symbologyChosen,
            onTint = form::tintChosen,
            onSave = form::save,
            onDelete = form::delete,
            onCancel = onClose,
            modifier = Modifier.padding(insets),
            onScan = { scanning = true },
        )
    }
}

@Composable
private fun EditExpense(
    expenses: ExpenseRepository,
    expenseId: Long,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val form: ExpenseFormViewModel = viewModel(
        key = "edit-$expenseId",
        factory = ExpenseFormViewModel.factory(expenses, expenseId),
    )
    val state by form.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.finished) {
        if (state.finished) onClose()
    }
    BackHandler(onBack = onClose)

    Scaffold(modifier = modifier.fillMaxSize()) { insets ->
        ExpenseFormScreen(
            state = state,
            onAmountChange = form::amountChanged,
            onCategoryChange = form::categoryChosen,
            onDateChange = form::dateChosen,
            onNoteChange = form::noteChanged,
            onSave = form::save,
            onDelete = form::delete,
            onCancel = onClose,
            modifier = Modifier.padding(insets),
        )
    }
}

/**
 * The strip the iOS app keeps above its tab bar. It is the one number worth
 * seeing from anywhere in the app, so it does not belong to any one screen.
 */
@Composable
private fun MonthToDate(total: Double, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.month_to_date)
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .clearAndSetSemantics {
                        contentDescription = "$label, ${Money.string(total)}"
                    },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                MoneyText(
                    amount = total,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}
