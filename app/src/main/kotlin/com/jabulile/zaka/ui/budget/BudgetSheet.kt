package com.jabulile.zaka.ui.budget

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.jabulile.zaka.ui.components.ZakaType
import java.time.format.TextStyle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jabulile.zaka.R
import com.jabulile.zaka.core.ExpenseCategory
import com.jabulile.zaka.core.Money
import java.util.Locale
import com.jabulile.zaka.ui.form.AmountEntry
import com.jabulile.zaka.ui.components.LocalCustomCategories
import com.jabulile.zaka.ui.form.GroupedCategoryChips
import com.jabulile.zaka.ui.theme.ZakaFormSheet

/**
 * Setting a category's monthly budget, in the same sheet the add-expense
 * screen uses: the amount as the headline, then the category as pills.
 *
 * Adding offers all categories, starting on one with no budget yet; picking
 * one that already has a budget fills in its amount and kind, so saving
 * changes that budget. Editing shows the one category being changed and
 * offers to remove its budget.
 */
@Composable
fun BudgetSheet(
    state: BudgetUiState,
    editing: ExpenseCategory?,
    onSave: (ExpenseCategory, Double, Boolean) -> Unit,
    onRemove: (ExpenseCategory) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val current = editing?.let { c -> state.summary.lines.firstOrNull { it.category == c }?.budget } ?: 0.0
    // Blank rather than "0.00" when there is nothing yet, so typing starts clean.
    var text by rememberSaveable {
        mutableStateOf(
            // Exact, cents included and no grouping: the rounded figure would
            // have saved a changed budget when nothing was changed.
            if (current > 0.0) String.format(Locale.ROOT, "%.2f", current).removeSuffix(".00") else "",
        )
    }
    val choices = if (editing != null) listOf(editing) else LocalCustomCategories.current.all
    var chosen by rememberSaveable { mutableStateOf(editing ?: state.unbudgeted.firstOrNull() ?: choices.firstOrNull()) }
    // A new budget starts as every month, the usual case; editing keeps
    // whichever kind it already is.
    var onceOff by rememberSaveable { mutableStateOf(editing != null && editing in state.onceOff) }
    val monthName = state.month.month.getDisplayName(TextStyle.FULL, LocalConfiguration.current.locales[0])
    val parsed = Money.parse(text)
    val canSave = chosen != null && parsed != null && parsed > 0.0

    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    ZakaFormSheet(
        title = stringResource(if (editing != null) R.string.budget_edit else R.string.budget_new),
        closeLabel = stringResource(R.string.form_close),
        onClose = onClose,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 22.dp, end = 22.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AmountEntry(text = text, onChange = { text = it }, focus = focus)

            GroupedCategoryChips(
                selected = chosen,
                onChoose = { picked ->
                    if (picked != chosen) {
                        val existing = state.summary.lines.firstOrNull { it.category == picked }?.budget ?: 0.0
                        // An existing budget is shown as it is; leaving one
                        // takes its figure away again, so a new one starts clean.
                        val wasExisting = (state.summary.lines.firstOrNull { it.category == chosen }?.budget ?: 0.0) > 0.0
                        if (existing > 0.0) {
                            text = String.format(Locale.ROOT, "%.2f", existing).removeSuffix(".00")
                            onceOff = picked in state.onceOff
                        } else if (wasExisting) {
                            text = ""
                            onceOff = false
                        }
                    }
                    chosen = picked
                },
                categories = choices,
            )

            RepeatChoice(
                onceOff = onceOff,
                monthName = monthName,
                onChoose = { onceOff = it },
            )

            Text(
                text = if (onceOff) {
                    stringResource(R.string.budget_once_help, monthName)
                } else {
                    stringResource(R.string.budget_amount_help)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Button(
                onClick = { chosen?.let { c -> parsed?.let { onSave(c, it, onceOff) } } },
                enabled = canSave,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .fillMaxWidth()
                    .height(58.dp)
                    .shadow(
                        elevation = if (canSave) 14.dp else 0.dp,
                        shape = RoundedCornerShape(29.dp),
                        ambientColor = MaterialTheme.colorScheme.primary,
                        spotColor = MaterialTheme.colorScheme.primary,
                    ),
                shape = RoundedCornerShape(29.dp),
            ) {
                Text(
                    text = stringResource(R.string.budget_save_budget),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            if (editing != null && current > 0.0) {
                TextButton(onClick = { onRemove(editing) }, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.budget_remove_budget),
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

/**
 * Every month, or this month only: two halves of one pill, the chosen half
 * filled with the theme colour. Every month comes first because it is the
 * usual case and the one that needs no remembering.
 */
@Composable
private fun RepeatChoice(
    onceOff: Boolean,
    monthName: String,
    onChoose: (Boolean) -> Unit,
) {
    val label = stringResource(R.string.budget_repeat_label)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label.uppercase(),
            style = ZakaType.overline,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { heading() },
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f), CircleShape)
                .padding(4.dp)
                .selectableGroup(),
        ) {
            RepeatOption(
                text = stringResource(R.string.budget_repeat_every),
                chosen = !onceOff,
                onClick = { onChoose(false) },
            )
            RepeatOption(
                text = stringResource(R.string.budget_repeat_once, monthName),
                chosen = onceOff,
                onClick = { onChoose(true) },
            )
        }
    }
}

@Composable
private fun RowScope.RepeatOption(text: String, chosen: Boolean, onClick: () -> Unit) {
    val fill by animateColorAsState(
        if (chosen) MaterialTheme.colorScheme.primary else Color.Transparent,
        label = "fill",
    )
    val ink by animateColorAsState(
        if (chosen) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "ink",
    )
    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(CircleShape)
            .background(fill)
            .selectable(selected = chosen, onClick = onClick, role = Role.RadioButton),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, color = ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1)
    }
}
