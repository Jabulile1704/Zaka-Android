package com.jabulile.zaka.ui

import com.jabulile.zaka.ui.components.GlassCircleButton
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.jabulile.zaka.ui.components.glass
import com.jabulile.zaka.ui.components.zakaGlow
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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

    val shownCard = cardShown?.let { id -> cardsState.cards.firstOrNull { it.id == id } }
    if (shownCard != null) {
        BackHandler { cardShown = null }
        CardCodeScreen(
            card = shownCard,
            onClose = { cardShown = null },
            onEdit = {
                cardShown = null
                cardEdited = shownCard.id
            },
            modifier = modifier.fillMaxSize(),
        )
        return
    }

    val expensesViewModel: ExpensesViewModel =
        viewModel(factory = ExpensesViewModel.factory(expenses))
    // The same BudgetViewModel the Budgets tab uses (same class, same key), so
    // the Expenses header can measure the month against the budget.
    val budgetModel: BudgetViewModel =
        viewModel(factory = BudgetViewModel.factory(budgets, expenses, preferences))
    val budgetState by budgetModel.state.collectAsStateWithLifecycle()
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

    // The glow is painted once, behind everything, and every screen and bar
    // on top of it is see-through, so the glass panels have something to be
    // glass against.
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .zakaGlow(),
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbars) },
        floatingActionButton = {
            AddButton(onClick = { adding = true })
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GlassTabBar(selected = tab, onSelect = { tab = it })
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
                budget = budgetState.summary,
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

    // The forms slide up as glass sheets over whichever tab you were on,
    // rather than replacing it, so you never lose your place.
    if (adding) {
        AddExpense(expenses = expenses, onDone = { adding = false })
    }

    val editingId = editing
    if (editingId != null) {
        EditExpense(expenses = expenses, expenseId = editingId, onClose = { editing = null })
    }

    val editedCardId = cardEdited
    if (addingCard || editedCardId != null) {
        EditCard(
            cards = cards,
            cardId = editedCardId,
            onClose = {
                addingCard = false
                cardEdited = null
            },
        )
    }
}

/**
 * The floating glass tab bar: four destinations in a frosted pill that sits
 * above the content rather than across the bottom edge of the screen.
 *
 * Add is no longer a slot in here. It is the brass button that floats just
 * above the bar's right end, which keeps it in thumb reach without pretending
 * to be a destination that can be "selected".
 */
@Composable
private fun GlassTabBar(
    selected: ZakaTab,
    onSelect: (ZakaTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
            .glass(shape = RoundedCornerShape(36.dp))
            .selectableGroup()
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ZakaTab.entries.forEach { candidate ->
            val isSelected = candidate == selected
            val highlight by animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.primary.copy(alpha = .16f)
                } else {
                    Color.Transparent
                },
                label = "tab highlight",
            )
            val tint = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(highlight)
                    .selectable(
                        selected = isSelected,
                        onClick = { onSelect(candidate) },
                        role = Role.Tab,
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = candidate.icon,
                    contentDescription = null,
                    tint = tint,
                )
                Text(
                    text = stringResource(candidate.labelRes),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = tint,
                    maxLines = 1,
                )
            }
        }
    }
}

/** The brass Add button, floating above the right end of the tab bar. */
@Composable
private fun AddButton(onClick: () -> Unit) {
    FloatingActionButton(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.size(64.dp),
    ) {
        Icon(
            imageVector = ZakaIcons.Add,
            contentDescription = stringResource(R.string.add_expense),
        )
    }
}

/**
 * A glass bottom sheet with a title, for the expense and card forms.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GlassSheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheet,
        shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp),
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = .985f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.semantics { heading() },
            )
            GlassCircleButton(
                icon = ZakaIcons.Close,
                contentDescription = stringResource(R.string.sheet_close),
                onClick = onDismiss,
                modifier = Modifier.size(44.dp),
            )
        }
        content()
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
    GlassSheet(title = stringResource(R.string.sheet_new_expense), onDismiss = onDone) {
        ExpenseFormScreen(
            state = state,
            onAmountChange = form::amountChanged,
            onCategoryChange = form::categoryChosen,
            onDateChange = form::dateChosen,
            onNoteChange = form::noteChanged,
            onSave = form::save,
            onDelete = form::delete,
            modifier = modifier,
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
    // The scanner still takes the whole screen: a camera preview squeezed
    // into a sheet is harder to aim.
    if (scanning) {
        BackHandler { scanning = false }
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

    GlassSheet(
        title = stringResource(
            if (cardId == null) R.string.sheet_new_card else R.string.sheet_edit_card,
        ),
        onDismiss = onClose,
    ) {
        CardFormScreen(
            state = state,
            onName = form::nameChanged,
            onNumber = form::numberChanged,
            onSymbology = form::symbologyChosen,
            onTint = form::tintChosen,
            onSave = form::save,
            onDelete = form::delete,
            onCancel = onClose,
            modifier = modifier,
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
    GlassSheet(title = stringResource(R.string.sheet_edit_expense), onDismiss = onClose) {
        ExpenseFormScreen(
            state = state,
            onAmountChange = form::amountChanged,
            onCategoryChange = form::categoryChosen,
            onDateChange = form::dateChosen,
            onNoteChange = form::noteChanged,
            onSave = form::save,
            onDelete = form::delete,
            onCancel = onClose,
            modifier = modifier,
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
    Row(
        modifier = modifier
            .fillMaxWidth()
            .glass(shape = RoundedCornerShape(22.dp), elevation = 4.dp)
            .padding(horizontal = 20.dp, vertical = 12.dp)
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
