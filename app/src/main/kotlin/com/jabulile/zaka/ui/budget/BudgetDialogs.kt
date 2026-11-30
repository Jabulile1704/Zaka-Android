package com.jabulile.zaka.ui.budget

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.jabulile.zaka.R
import com.jabulile.zaka.core.ExpenseCategory
import com.jabulile.zaka.core.Money
import com.jabulile.zaka.ui.theme.color

/**
 * Asks for one amount.
 *
 * Parsed with [Money.parse], the same function the expense form uses, so a
 * comma and a full stop both mean the decimal point here too. A budget screen
 * that rejected "1 200,50" while the add screen accepted it would be the
 * worst kind of inconsistency: one the user is blamed for.
 */
@Composable
fun AmountDialog(
    title: String,
    help: String,
    initial: Double,
    onDone: (Double) -> Unit,
    onCancel: () -> Unit,
    onRemove: (() -> Unit)? = null,
) {
    // Blank rather than "0.0" when there is nothing yet: a field you have to
    // clear before you can type is a field that gets typed into wrongly.
    var text by remember {
        mutableStateOf(if (initial > 0.0) Money.rounded(initial).removePrefix(Money.SYMBOL) else "")
    }
    val parsed = Money.parse(text)
    val valid = text.isBlank() || parsed != null

    // A dialog whose only job is to take one number should arrive with the
    // field ready and the keypad up. Without this it takes two taps to begin
    // typing, and the first one is easy to miss.
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    isError = !valid,
                    prefix = { Text(Money.SYMBOL) },
                    label = { Text(stringResource(R.string.budget_amount_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focus),
                )
                Text(
                    text = help,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onDone(if (text.isBlank()) 0.0 else parsed ?: 0.0) },
                enabled = valid,
            ) {
                Text(stringResource(R.string.budget_save))
            }
        },
        dismissButton = {
            Row {
                if (onRemove != null) {
                    TextButton(onClick = onRemove) {
                        Text(
                            stringResource(R.string.budget_remove),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                TextButton(onClick = onCancel) { Text(stringResource(R.string.budget_cancel)) }
            }
        },
    )
}

/** Which category to budget next. Only the ones without a budget are offered. */
@Composable
fun CategoryPicker(
    categories: List<ExpenseCategory>,
    onPick: (ExpenseCategory) -> Unit,
    onCancel: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.budget_pick_category)) },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                items(items = categories, key = { it.raw }) { category ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(category) }
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(category.color),
                        )
                        Text(category.label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onCancel) { Text(stringResource(R.string.budget_cancel)) }
        },
    )
}
