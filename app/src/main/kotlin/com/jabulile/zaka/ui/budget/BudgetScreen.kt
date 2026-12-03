package com.jabulile.zaka.ui.budget

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jabulile.zaka.R
import com.jabulile.zaka.core.BudgetLine
import com.jabulile.zaka.core.ExpenseCategory
import com.jabulile.zaka.core.Money
import com.jabulile.zaka.ui.components.CategoryDot
import com.jabulile.zaka.ui.components.GlassIconButton
import com.jabulile.zaka.ui.components.LineIcons
import com.jabulile.zaka.ui.components.MoneyText
import com.jabulile.zaka.ui.components.ScreenHeader
import com.jabulile.zaka.ui.components.ZakaType
import com.jabulile.zaka.ui.theme.GlassSurface
import com.jabulile.zaka.ui.theme.ZakaColors
import com.jabulile.zaka.ui.theme.color
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.roundToInt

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

    val locale = LocalConfiguration.current.locales[0]
    val monthYear = DateTimeFormatter.ofPattern("MMMM yyyy", locale)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        // Clear of the floating navigation bar, so the last budget can be
        // scrolled out from under it.
        contentPadding = PaddingValues(bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "title") {
            ScreenHeader(
                title = stringResource(R.string.tab_budget),
                subtitle = state.month.format(monthYear),
            ) {
                GlassIconButton(
                    icon = LineIcons.Plus,
                    contentDescription = stringResource(R.string.budget_add_another),
                    onClick = { choosingCategory = true },
                    enabled = state.unbudgeted.isNotEmpty(),
                )
            }
        }

        item(key = "summary") {
            SummaryPanel(state = state, onEditIncome = { editingIncome = true })
        }

        if (state.summary.lines.isEmpty()) {
            item(key = "empty") { NoBudgetsYet() }
        } else {
            item(key = "heading") {
                Text(
                    text = stringResource(R.string.insights_by_category),
                    style = ZakaType.section,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(start = 24.dp, top = 6.dp)
                        .semantics { heading() },
                )
            }
            items(items = state.summary.lines, key = { it.category.raw }) { line ->
                BudgetCard(line = line, onClick = { editingCategory = line.category })
            }
        }
    }
}

/**
 * The month at a glance: a ring of how much of the income has gone, and
 * beside it the income itself and what is left of it.
 *
 * The whole panel is the way to change the income. The design has no button
 * for it, and the figure you would want to correct is the one you would tap.
 */
@Composable
private fun SummaryPanel(
    state: BudgetUiState,
    onEditIncome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val summary = state.summary
    val editLabel = stringResource(
        if (summary.income > 0) R.string.budget_edit_income else R.string.budget_set_income,
    )
    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = RoundedCornerShape(32.dp),
    ) {
        Box(
            modifier = Modifier.clickable(
                onClickLabel = editLabel,
                role = Role.Button,
                onClick = onEditIncome,
            ),
        ) {
            if (summary.income <= 0.0) {
                // Without an income there is nothing to be left of, so the
                // panel says what it needs rather than showing a zero and an
                // empty ring.
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.budget_monthly).uppercase(),
                        style = ZakaType.overline,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.budget_no_income),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = editLabel,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            } else {
                val over = summary.isOverspent
                val daysIn = state.month.lengthOfMonth() - state.daysLeft + 1
                val left = if (over) {
                    stringResource(R.string.budget_summary_over, Money.rounded(abs(summary.left)), daysIn)
                } else {
                    stringResource(R.string.budget_summary_left, Money.rounded(summary.left), daysIn)
                }
                Row(
                    modifier = Modifier.padding(22.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BudgetRing(
                        fraction = summary.fraction,
                        color = if (over) ZakaColors.overBar else MaterialTheme.colorScheme.primary,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.budget_monthly).uppercase(),
                            style = ZakaType.overline,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        MoneyText(
                            amount = summary.income,
                            style = ZakaType.figure(size = 30),
                            rounded = true,
                        )
                        Text(
                            text = left,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (over) ZakaColors.overText else ZakaColors.goodText,
                        )
                    }
                }
            }
        }
    }
}

/**
 * The share of the income gone, as a 112dp ring with the percentage inside.
 *
 * Past the income the ring is drawn full in the over colour rather than
 * wrapping round a second time: a second lap would read as "nearly done" at
 * exactly the wrong moment. The percentage inside still says how far over.
 */
@Composable
private fun BudgetRing(
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val track = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.14f)
    val percent = (fraction * 100).roundToInt()
    val description = stringResource(R.string.budget_ring_description, percent)
    Box(
        modifier = modifier
            .size(112.dp)
            .clearAndSetSemantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val thickness = 12.dp.toPx()
            val inset = thickness / 2f
            val arcSize = Size(size.width - thickness, size.height - thickness)
            val topLeft = Offset(inset, inset)
            drawArc(
                color = track,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = thickness),
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * fraction.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = thickness, cap = StrokeCap.Round),
            )
        }
        Text(
            text = "$percent%",
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** One category's budget, on its own pane, as the design lays it out. */
@Composable
private fun BudgetCard(line: BudgetLine, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val note = if (line.isOver) {
        stringResource(R.string.budget_over_budget, Money.rounded(abs(line.left)))
    } else {
        stringResource(R.string.budget_left, Money.rounded(line.left))
    }
    val bar = when {
        line.isOver -> ZakaColors.overBar
        else -> line.category.color
    }
    val spoken = stringResource(
        R.string.budget_row_description,
        line.category.label,
        Money.string(line.spent),
        Money.string(line.budget),
        note,
    )
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val ink = MaterialTheme.colorScheme.onSurface

    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = RoundedCornerShape(22.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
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
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CategoryDot(category = line.category)
                    Text(
                        text = line.category.label,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = ink, fontWeight = FontWeight.Bold)) {
                            append(Money.rounded(line.spent))
                        }
                        append(" / ")
                        append(Money.rounded(line.budget))
                    },
                    fontSize = 14.sp,
                    color = muted,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .background(muted.copy(alpha = 0.12f), RoundedCornerShape(5.dp)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(line.fraction.coerceIn(0f, 1f))
                        .height(10.dp)
                        .background(bar, RoundedCornerShape(5.dp)),
                )
            }
            Text(
                text = note,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (line.isOver) ZakaColors.overText else ZakaColors.goodText,
            )
        }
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
