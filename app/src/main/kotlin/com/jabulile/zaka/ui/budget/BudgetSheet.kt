package com.jabulile.zaka.ui.budget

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
import com.jabulile.zaka.ui.form.CategoryPills
import com.jabulile.zaka.ui.form.FieldLabel
import com.jabulile.zaka.ui.theme.ZakaFormSheet

/**
 * Setting a category's monthly budget, in the same sheet the add-expense
 * screen uses: the amount as the headline, then the category as pills.
 *
 * Adding offers only the categories with no budget yet; editing shows the
 * one category being changed and offers to remove its budget.
 */
@Composable
fun BudgetSheet(
    state: BudgetUiState,
    editing: ExpenseCategory?,
    onSave: (ExpenseCategory, Double) -> Unit,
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
    val choices = if (editing != null) listOf(editing) else state.unbudgeted
    var chosen by rememberSaveable { mutableStateOf(editing ?: choices.firstOrNull()) }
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

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FieldLabel(stringResource(R.string.form_category))
                CategoryPills(
                    selected = chosen,
                    onChoose = { chosen = it },
                    categories = choices,
                )
            }

            Text(
                text = stringResource(R.string.budget_amount_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Button(
                onClick = { chosen?.let { c -> parsed?.let { onSave(c, it) } } },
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
