package com.jabulile.zaka.ui.budget

import com.jabulile.zaka.ui.components.CardLabel
import com.jabulile.zaka.ui.components.GlassBar
import com.jabulile.zaka.ui.components.GlassCircleButton
import com.jabulile.zaka.ui.components.GlowDot
import com.jabulile.zaka.ui.components.GoodNews
import com.jabulile.zaka.ui.components.ScreenHeader
import com.jabulile.zaka.ui.components.SectionLabel
import com.jabulile.zaka.ui.components.ZakaIcons
import com.jabulile.zaka.ui.components.monthAndYear
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.jabulile.zaka.ui.components.glass
import kotlin.math.roundToInt
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jabulile.zaka.R
import com.jabulile.zaka.core.BudgetLine
import com.jabulile.zaka.core.ExpenseCategory
import com.jabulile.zaka.core.Money
import com.jabulile.zaka.ui.components.CategoryMark
import com.jabulile.zaka.ui.components.MoneyText
import com.jabulile.zaka.ui.theme.ZakaColors
import com.jabulile.zaka.ui.theme.color
import java.time.format.TextStyle
import androidx.compose.ui.platform.LocalConfiguration
import kotlin.math.abs

/**
 * What is left of the month.
 *
 * The headline is deliberately what remains rather than what has been spent.
 * Everyone already has a rough idea of what they have spent; nobody knows on
 * the twenty-second what they have left, and that is the number that changes
 * what you do next.
 */
@Composable
fun BudgetScreen(
    state: BudgetUiState,
    onSetIncome: (Double) -> Unit,
    onSetBudget: (ExpenseCategory, Double) -> Unit,
    onRemoveBudget: (ExpenseCategory) -> Unit,
    modifier: Modifier = Modifier,
) {
    var editingIncome by rememberSaveable { mutableStateOf(false) }
    var editingCategory by rememberSaveable { mutableStateOf<ExpenseCategory?>(null) }
    var choosingCategory by rememberSaveable { mutableStateOf(false) }

    if (editingIncome) {
        AmountDialog(
            title = stringResource(R.string.budget_income_title),
            help = stringResource(R.string.budget_income_help),
            initial = state.summary.income,
            onDone = { amount ->
                onSetIncome(amount)
                editingIncome = false
            },
            onCancel = { editingIncome = false },
        )
    }

    editingCategory?.let { category ->
        val current = state.summary.lines.firstOrNull { it.category == category }?.budget ?: 0.0
        AmountDialog(
            title = category.label,
            help = stringResource(R.string.budget_amount_help),
            initial = current,
            onDone = { amount ->
                onSetBudget(category, amount)
                editingCategory = null
            },
            onCancel = { editingCategory = null },
            onRemove = if (current > 0.0) {
                {
                    onRemoveBudget(category)
                    editingCategory = null
                }
            } else {
                null
            },
        )
    }

    if (choosingCategory) {
        CategoryPicker(
            categories = state.unbudgeted,
            onPick = { category ->
                choosingCategory = false
                editingCategory = category
            },
            onCancel = { choosingCategory = false },
        )
    }

    LazyColumn(modifier = modifier.fillMaxSize()) {
        item(key = "title") {
            ScreenHeader(
                eyebrow = monthAndYear(state.month),
                title = stringResource(R.string.tab_budget),
            ) {
                if (state.unbudgeted.isNotEmpty()) {
                    GlassCircleButton(
                        icon = ZakaIcons.Add,
                        contentDescription = stringResource(R.string.budget_add_another),
                        onClick = { choosingCategory = true },
                    )
                }
            }
        }
        item(key = "header") {
            MonthHeader(state = state, onEditIncome = { editingIncome = true })
        }

        if (state.summary.lines.isEmpty()) {
            item(key = "empty") { NoBudgetsYet() }
        } else {
            item(key = "heading") { SectionLabel(stringResource(R.string.by_category)) }
            items(items = state.summary.lines, key = { it.category.raw }) { line ->
                BudgetRow(line = line, onClick = { editingCategory = line.category })
            }
        }
    }
}

@Composable
private fun MonthHeader(
    state: BudgetUiState,
    onEditIncome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val summary = state.summary
    val editLabel = stringResource(
        if (summary.income > 0) R.string.budget_edit_income else R.string.budget_set_income,
    )
    val daysIn = (state.month.lengthOfMonth() - state.daysLeft).coerceAtLeast(1)
    // The whole card is the way to set or change the income: it is the one
    // number on it that is yours rather than worked out.
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp)
            .glass(shape = RoundedCornerShape(32.dp))
            .clickable(onClickLabel = editLabel, onClick = onEditIncome)
            .padding(22.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (summary.income <= 0.0) {
            // Without an income there is nothing to be left of, so the card
            // says what it needs rather than showing a zero and an empty ring.
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CardLabel(stringResource(R.string.monthly_budget))
                Text(
                    text = stringResource(R.string.budget_no_income),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = editLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        } else {
            UsedRing(
                fraction = summary.fraction,
                color = if (summary.isOverspent) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                },
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                CardLabel(stringResource(R.string.monthly_budget))
                MoneyText(
                    amount = summary.income,
                    style = MaterialTheme.typography.headlineMedium,
                    rounded = true,
                )
                Text(
                    text = stringResource(
                        if (summary.isOverspent) R.string.budget_over_days else R.string.budget_left_days,
                        Money.rounded(abs(summary.left)),
                        daysIn,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (summary.isOverspent) MaterialTheme.colorScheme.error else GoodNews,
                )
            }
        }
    }
}

@Composable
private fun BudgetsHeading(count: Int, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, top = 14.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(R.string.budget_your_budgets),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(R.string.budget_of_categories, count, ExpenseCategory.entries.size),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun BudgetRow(line: BudgetLine, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val note = when {
        line.isOver -> stringResource(R.string.budget_over_by, Money.rounded(abs(line.left)))
        else -> stringResource(R.string.budget_left, Money.rounded(line.left))
    }
    val tint = when {
        line.isOver -> MaterialTheme.colorScheme.error
        line.isNearlyGone -> ZakaColors.warning
        else -> line.category.color
    }
    val spoken = stringResource(
        R.string.budget_row_description,
        line.category.label,
        Money.string(line.spent),
        Money.string(line.budget),
        note,
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 7.dp)
            .glass(shape = RoundedCornerShape(22.dp), elevation = 4.dp)
            .clickable(onClick = onClick)
            .padding(16.dp)
            .clearAndSetSemantics { contentDescription = spoken },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlowDot(color = line.category.color)
                Text(
                    text = line.category.label,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = Money.rounded(line.spent),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = " / ${Money.rounded(line.budget)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        GlassBar(fraction = line.fraction, color = tint)

        Text(
            text = note,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = if (line.isOver) MaterialTheme.colorScheme.error else GoodNews,
        )
    }
}

@Composable
private fun NoBudgetsYet(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.budget_empty_title),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.budget_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * How much of the month's income is used, as a ring. The number beside it
 * says the same thing; the ring is for reading it from arm's length.
 */
@Composable
private fun UsedRing(
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val track = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .5f)
    val percent = (fraction.coerceIn(0f, 1f) * 100).roundToInt()
    val spokenRing = stringResource(R.string.budget_ring_description, percent)
    Box(
        modifier = modifier
            .size(112.dp)
            .clearAndSetSemantics {
                contentDescription = spokenRing
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(112.dp)) {
            val stroke = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
            val inset = stroke.width / 2
            val arcSize = Size(size.width - stroke.width, size.height - stroke.width)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = stroke)
            drawArc(
                color,
                -90f,
                360f * fraction.coerceIn(0f, 1f),
                false,
                Offset(inset, inset),
                arcSize,
                style = stroke,
            )
        }
        Text(
            text = "$percent%",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}
