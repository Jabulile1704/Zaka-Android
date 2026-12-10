package com.jabulile.zaka.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jabulile.zaka.R
import com.jabulile.zaka.core.ExpenseCategory
import com.jabulile.zaka.data.BackupRepository
import com.jabulile.zaka.data.BudgetRepository
import com.jabulile.zaka.data.ExpenseRepository
import com.jabulile.zaka.data.LoyaltyCardRepository
import com.jabulile.zaka.data.ZakaPreferences
import com.jabulile.zaka.ui.components.ShareCsvWhenRequested
import com.jabulile.zaka.ui.components.LineIcons
import com.jabulile.zaka.ui.components.ZakaIcons
import com.jabulile.zaka.ui.theme.DefaultOrbs
import com.jabulile.zaka.ui.theme.GlassLevel
import com.jabulile.zaka.ui.theme.GlassSurface
import com.jabulile.zaka.ui.theme.WarmOrbs
import com.jabulile.zaka.ui.theme.ZakaBackdrop
import com.jabulile.zaka.ui.theme.ZakaFormSheet
import com.jabulile.zaka.ui.budget.BudgetScreen
import com.jabulile.zaka.ui.budget.BudgetSheet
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
import com.jabulile.zaka.ui.settings.LockControls
import com.jabulile.zaka.ui.settings.SettingsHost
import kotlinx.coroutines.launch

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
    EXPENSES(R.string.tab_expenses, LineIcons.Expenses),
    INSIGHTS(R.string.tab_insights, LineIcons.Insights),
    BUDGET(R.string.tab_budget, LineIcons.Budgets),
    CARDS(R.string.tab_cards, LineIcons.Cards),
}

@Composable
fun ZakaApp(
    expenses: ExpenseRepository,
    cards: LoyaltyCardRepository,
    budgets: BudgetRepository,
    preferences: ZakaPreferences,
    backups: BackupRepository,
    lock: LockControls,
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
    // The budget sheet: open, and which category it edits (null when adding).
    var budgetSheetOpen by rememberSaveable { mutableStateOf(false) }
    var budgetEditing by rememberSaveable { mutableStateOf<ExpenseCategory?>(null) }
    var cardShown by rememberSaveable { mutableStateOf<Long?>(null) }
    var cardEdited by rememberSaveable { mutableStateOf<Long?>(null) }
    var addingCard by rememberSaveable { mutableStateOf(false) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }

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
        // No Scaffold: its insets padding would have left cream bands above
        // and below, and this is the one screen in the app that is meant to
        // be the card's colour edge to edge. The screen keeps itself clear of
        // the system bars from the inside instead.
        CardCodeScreen(
            card = shownCard,
            onClose = { cardShown = null },
            // The code screen stays underneath, so saving comes back to it.
            onEdit = { cardEdited = shownCard.id },
            onDelete = {
                cardShown = null
                cardsViewModel.delete(shownCard.id)
            },
            modifier = modifier.fillMaxSize(),
        )
        return
    }

    val expensesViewModel: ExpensesViewModel =
        viewModel(factory = ExpensesViewModel.factory(expenses, preferences))
    val expensesState by expensesViewModel.state.collectAsStateWithLifecycle()

    // Deleting an expense is the one destructive thing the app does, so it
    // is offered back rather than confirmed in advance.
    val snackbars = remember { SnackbarHostState() }
    val appScope = rememberCoroutineScope()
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

    // The expense sheet is drawn over the tabs rather than instead of them,
    // so the list stays where it was, dimmed, behind the glass — which is
    // what the design shows and what makes the sheet read as a sheet.
    val wide = LocalConfiguration.current.screenWidthDp >= WIDE_SCREEN_DP
    Box(modifier = modifier.fillMaxSize()) {
    ZakaBackdrop(
        orbs = if (tab == ZakaTab.EXPENSES || tab == ZakaTab.CARDS) DefaultOrbs else WarmOrbs,
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            // The backdrop behind this Scaffold is the background now, so the
            // Scaffold must not paint its own over the orbs.
            containerColor = Color.Transparent,
            // Transparent has no matching content colour of its own, so say
            // which one: without this, unstyled text inherits black and
            // vanishes on dark glass.
            contentColor = MaterialTheme.colorScheme.onBackground,
            snackbarHost = { SnackbarHost(snackbars) },
            floatingActionButton = {
                // Add left the navigation bar. It sat in the middle of five
                // slots, which put it under the thumb but also inside a row
                // of destinations, where the one control that does something
                // rather than going somewhere had to be drawn as not-a-tab to
                // avoid claiming a selected state it could never hold. As a
                // floating button it is simply a button, and the bar is four
                // destinations and nothing else.
                if (tab == ZakaTab.EXPENSES) {
                    AddFab(onClick = { adding = true })
                }
            },
            bottomBar = { if (!wide) GlassNavBar(current = tab, onSelect = { tab = it }) },
        ) { insets ->
            // On a tablet, or a phone on its side, the tabs move to a rail
            // down the left and each screen keeps a readable width, centred,
            // rather than stretching a phone layout across the whole glass.
            Row(modifier = Modifier.padding(insets).fillMaxSize()) {
                if (wide) GlassNavRail(current = tab, onSelect = { tab = it })
                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter,
                ) {
            val content = Modifier.widthIn(max = WIDE_CONTENT_MAX).fillMaxSize()
            when (tab) {
                ZakaTab.EXPENSES -> ExpensesScreen(
                    state = expensesState,
                    onEdit = { editing = it },
                    onDelete = expensesViewModel::delete,
                    modifier = content,
                    onExport = expensesViewModel::export,
                    onFilter = expensesViewModel::filterBy,
                    onSettings = { settingsOpen = true },
                )

                ZakaTab.BUDGET -> Budget(
                    budgets = budgets,
                    expenses = expenses,
                    preferences = preferences,
                    onAddBudget = {
                        budgetEditing = null
                        budgetSheetOpen = true
                    },
                    onEditBudget = {
                        budgetEditing = it
                        budgetSheetOpen = true
                    },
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
        }
    }

    if (budgetSheetOpen) {
        val budgetModel: BudgetViewModel =
            viewModel(factory = BudgetViewModel.factory(budgets, expenses, preferences))
        val budgetState by budgetModel.state.collectAsStateWithLifecycle()
        val close = { budgetSheetOpen = false }
        BackHandler(onBack = close)
        BudgetSheet(
            state = budgetState,
            editing = budgetEditing,
            onSave = { category, amount, onceOff ->
                budgetModel.setBudget(category, amount, onceOff)
                close()
            },
            onRemove = {
                budgetModel.removeBudget(it)
                close()
            },
            onClose = close,
        )
    }

    if (settingsOpen) {
        SettingsHost(
            backups = backups,
            lock = lock,
            onClose = { settingsOpen = false },
            onRestored = { message -> appScope.launch { snackbars.showSnackbar(message) } },
        )
    }

    if (adding) {
        AddExpense(
            expenses = expenses,
            onDone = { adding = false },
        )
    }

    editing?.let { editingId ->
        EditExpense(
            expenses = expenses,
            expenseId = editingId,
            onClose = { editing = null },
        )
    }
    }
}

/**
 * The navigation bar: four destinations on one floating pill of glass.
 *
 * Drawn to the design's measurements: 72dp tall, fully rounded, 16dp in from
 * each side and lifted clear of the bottom edge. A plain Row rather than
 * Material's NavigationBar, which is a full-bleed band fixed to the edge.
 * Still the Scaffold's bottomBar, so the Scaffold reserves its height and a
 * list can scroll its last row out from under it.
 */
@Composable
private fun GlassNavBar(
    current: ZakaTab,
    onSelect: (ZakaTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp)
            .height(72.dp),
        shape = RoundedCornerShape(36.dp),
        level = GlassLevel.Bar,
        elevation = 10.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ZakaTab.entries.forEach { candidate ->
                NavTab(
                    tab = candidate,
                    selected = current == candidate,
                    onClick = { onSelect(candidate) },
                )
            }
        }
    }
}

/**
 * One destination. The whole quarter of the bar is the touch target; only the
 * pill drawn inside it shows which one is selected. The chosen pill fills
 * with the theme's colour, and its icon springs up a little as it is chosen,
 * so the bar answers a tap rather than just recolouring.
 */
@Composable
private fun RowScope.NavTab(
    tab: ZakaTab,
    selected: Boolean,
    onClick: () -> Unit,
) {
    NavItem(
        tab = tab,
        selected = selected,
        onClick = onClick,
        modifier = Modifier.weight(1f).fillMaxHeight(),
    )
}

@Composable
private fun NavItem(
    tab: ZakaTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(tab.labelRes)
    val fill by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        label = "fill",
    )
    val tint by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "tint",
    )
    val lift by animateFloatAsState(
        targetValue = if (selected) 1.12f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "lift",
    )
    Box(
        modifier = modifier.selectable(
            selected = selected,
            onClick = onClick,
            role = Role.Tab,
            indication = null,
            interactionSource = null,
        ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(26.dp))
                .background(fill)
                .padding(horizontal = if (selected) 14.dp else 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(
                imageVector = tab.icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(22.dp).graphicsLayer {
                    scaleX = lift
                    scaleY = lift
                },
            )
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = tint,
                maxLines = 1,
            )
        }
    }
}

/**
 * The navigation bar's wide-screen form: the same four destinations on a
 * floating column of glass down the left, as Material does for tablets.
 */
@Composable
private fun GlassNavRail(
    current: ZakaTab,
    onSelect: (ZakaTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassSurface(
        modifier = modifier
            .fillMaxHeight()
            .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 8.dp)
            .width(96.dp),
        shape = RoundedCornerShape(36.dp),
        level = GlassLevel.Bar,
        elevation = 10.dp,
    ) {
        // Scrolls only when it has to: a phone on its side is short enough
        // that four tabs can run out of room.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ZakaTab.entries.forEach { candidate ->
                NavItem(
                    tab = candidate,
                    selected = current == candidate,
                    onClick = { onSelect(candidate) },
                    modifier = Modifier.fillMaxWidth().height(64.dp),
                )
            }
        }
    }
}

/** From this width on, the bottom bar becomes a rail and screens stop stretching. */
private const val WIDE_SCREEN_DP = 600

/** The widest a screen's content grows on a tablet: a comfortable reading width. */
private val WIDE_CONTENT_MAX = 720.dp

/**
 * Add, as a floating button over the list.
 *
 * A squircle rather than Material's circle, to match the card radii either
 * side of it, and only on Expenses: the other three tabs have their own "add"
 * in the header, for a budget or a card, and two plus signs on one screen
 * meaning two different things is worse than none.
 */
@Composable
private fun AddFab(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.add_expense)
    FloatingActionButton(
        onClick = onClick,
        modifier = modifier
            .size(64.dp)
            .semantics { contentDescription = label },
        shape = RoundedCornerShape(22.dp),
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    ) {
        Icon(
            imageVector = LineIcons.Plus,
            contentDescription = null,
            modifier = Modifier.size(28.dp),
        )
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
    // Back closes the sheet the same way X does, draft cleared, so the next
    // + always opens a blank form.
    BackHandler {
        form.reset()
        onDone()
    }

    ZakaFormSheet(
        title = stringResource(R.string.form_new_expense),
        closeLabel = stringResource(R.string.form_close),
        onClose = {
            form.reset()
            onDone()
        },
        modifier = modifier,
    ) {
        ExpenseFormScreen(
            state = state,
            onAmountChange = form::amountChanged,
            onCategoryChange = form::categoryChosen,
            onDateChange = form::dateChosen,
            onNoteChange = form::noteChanged,
            onSave = form::save,
            onDelete = form::delete,
        )
    }
}

@Composable
private fun Budget(
    budgets: BudgetRepository,
    expenses: ExpenseRepository,
    preferences: ZakaPreferences,
    onAddBudget: () -> Unit,
    onEditBudget: (ExpenseCategory) -> Unit,
    modifier: Modifier = Modifier,
) {
    val model: BudgetViewModel =
        viewModel(factory = BudgetViewModel.factory(budgets, expenses, preferences))
    val state by model.state.collectAsStateWithLifecycle()

    BudgetScreen(
        state = state,
        onSetIncome = model::setIncome,
        onAddBudget = onAddBudget,
        onEditBudget = onEditBudget,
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
        Scaffold(modifier = modifier.fillMaxSize(), containerColor = Color.Black) { insets ->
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

    ZakaBackdrop(modifier = modifier, orbs = DefaultOrbs) {
    ZakaFormSheet(
        title = stringResource(if (cardId == null) R.string.card_new else R.string.card_edit),
        closeLabel = stringResource(R.string.form_close),
        onClose = onClose,
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
        ) { insets ->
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

    ZakaFormSheet(
        title = stringResource(R.string.form_edit_expense),
        closeLabel = stringResource(R.string.form_close),
        onClose = onClose,
        modifier = modifier,
    ) {
        ExpenseFormScreen(
            state = state,
            onAmountChange = form::amountChanged,
            onCategoryChange = form::categoryChosen,
            onDateChange = form::dateChosen,
            onNoteChange = form::noteChanged,
            onSave = form::save,
            onDelete = form::delete,
        )
    }
}
