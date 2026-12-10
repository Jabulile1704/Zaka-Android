package com.jabulile.zaka.ui.form

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jabulile.zaka.R
import com.jabulile.zaka.core.ExpenseCategory
import com.jabulile.zaka.ui.components.ZakaIcons
import com.jabulile.zaka.ui.components.ZakaType

/** The twelve shown before "Show all": the ones most people log most. */
private val Featured = listOf(
    ExpenseCategory.GROCERIES, ExpenseCategory.TRANSPORT, ExpenseCategory.RENT, ExpenseCategory.UTILITIES,
    ExpenseCategory.AIRTIME, ExpenseCategory.WIFI, ExpenseCategory.EDUCATION, ExpenseCategory.HEALTH,
    ExpenseCategory.TAKEAWAYS, ExpenseCategory.SHOPPING, ExpenseCategory.GYM, ExpenseCategory.OTHERS,
)

private const val COLUMNS = 4

/**
 * Up to twelve tiles in a grid of four. Nothing is coloured but the chosen
 * tile, which takes the app's brass. A category picked from the full list
 * that is not among the twelve takes the last place, so the choice stays
 * visible.
 */
@Composable
internal fun CategoryGrid(
    selected: ExpenseCategory?,
    onChoose: (ExpenseCategory) -> Unit,
    categories: Collection<ExpenseCategory>,
    modifier: Modifier = Modifier,
) {
    var showingAll by rememberSaveable { mutableStateOf(false) }
    val available = categories.toSet()
    val shown = remember(selected, available) {
        val base = Featured.filter { it in available }.ifEmpty { ExpenseCategory.entries.filter { it in available } }
        val rest = ExpenseCategory.entries.filter { it in available && it !in base }
        val picked = (base + rest).take(12)
        if (selected != null && selected in available && selected !in picked) picked.dropLast(1) + selected else picked
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.form_category).uppercase(),
            style = ZakaType.overline,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { heading() },
        )
        TileGrid(shown, selected, onChoose)
        if (available.size > shown.size) {
            TextButton(
                onClick = { showingAll = true },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text(
                    stringResource(R.string.form_show_all_categories, available.size),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }

    if (showingAll) {
        AllCategories(
            selected = selected,
            available = available,
            onDone = { chosen ->
                if (chosen != null) onChoose(chosen)
                showingAll = false
            },
        )
    }
}

@Composable
private fun TileGrid(
    items: List<ExpenseCategory>,
    selected: ExpenseCategory?,
    onChoose: (ExpenseCategory) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items.chunked(COLUMNS).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { category ->
                    CategoryTile(
                        category = category,
                        chosen = category == selected,
                        onClick = { onChoose(category) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun CategoryTile(
    category: ExpenseCategory,
    chosen: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val brass = MaterialTheme.colorScheme.primary
    val dark = isSystemInDarkTheme()
    val idle = if (dark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.72f)
    val line = if (dark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.9f)
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (chosen) brass.copy(alpha = if (dark) 0.18f else 0.12f) else idle)
            .border(if (chosen) 1.5.dp else 1.dp, if (chosen) brass else line, shape)
            .selectable(selected = chosen, role = Role.RadioButton, onClick = onClick)
            .padding(top = 12.dp, bottom = 10.dp, start = 2.dp, end = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = ZakaIcons.of(category),
            contentDescription = null,
            tint = if (chosen) brass else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = category.label,
            fontSize = 11.5.sp,
            fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium,
            color = if (chosen) brass else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Every category on its own page, in the three groups, with a search. The
 * choice is only handed back on "Use …", so backing out changes nothing.
 */
@Composable
private fun AllCategories(
    selected: ExpenseCategory?,
    available: Set<ExpenseCategory>,
    onDone: (ExpenseCategory?) -> Unit,
) {
    var picked by rememberSaveable { mutableStateOf(selected) }
    var query by rememberSaveable { mutableStateOf("") }
    Dialog(
        onDismissRequest = { onDone(null) },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onDone(null) }) {
                    Icon(ZakaIcons.Previous, contentDescription = stringResource(R.string.form_cancel))
                }
                Text(
                    text = stringResource(R.string.form_all_categories),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                Spacer(Modifier.size(48.dp))
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                placeholder = { Text(stringResource(R.string.form_search_categories, available.size)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
            )
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CategoryGroup.entries.forEach { group ->
                    val items = group.categories.filter {
                        it in available && it.label.contains(query.trim(), ignoreCase = true)
                    }
                    if (items.isEmpty()) return@forEach
                    Text(
                        text = stringResource(group.title).uppercase(),
                        style = ZakaType.overline,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 10.dp).semantics { heading() },
                    )
                    TileGrid(items, picked) { picked = it }
                }
            }
            val choice = picked
            Button(
                onClick = { onDone(choice) },
                enabled = choice != null,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = CircleShape,
            ) {
                Text(
                    text = if (choice != null) stringResource(R.string.form_use_category, choice.label) else stringResource(R.string.form_all_categories),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                )
            }
        }
    }
}
