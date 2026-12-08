package com.jabulile.zaka.ui.form

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import com.jabulile.zaka.ui.components.ZakaIcons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jabulile.zaka.R
import com.jabulile.zaka.core.ExpenseCategory
import com.jabulile.zaka.core.Money
import com.jabulile.zaka.ui.components.ZakaType
import com.jabulile.zaka.ui.theme.TabularFigures
import com.jabulile.zaka.ui.theme.color
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as DateTextStyle

/**
 * The inside of the add and edit sheet, laid out as the design draws it: the
 * amount large and centred, the categories as a cloud of pills, then the
 * note, the date and one big save button.
 *
 * The sheet's own chrome — the grab handle, the title and the close button —
 * belongs to the sheet, not to this, so the same form can sit in any sheet.
 * The amount takes focus as the sheet opens, so the keypad is already up.
 */
@Composable
fun ExpenseFormScreen(
    state: ExpenseFormUiState,
    onAmountChange: (String) -> Unit,
    onCategoryChange: (ExpenseCategory) -> Unit,
    onDateChange: (LocalDate) -> Unit,
    onNoteChange: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val amountFocus = remember { FocusRequester() }
    var picking by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.loaded) {
        if (state.loaded) amountFocus.requestFocus()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 22.dp, end = 22.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        AmountEntry(
            text = state.amountText,
            onChange = onAmountChange,
            focus = amountFocus,
        )

        DateAndNote(
            date = state.date,
            note = state.note,
            onPickDate = { picking = true },
            onNoteChange = onNoteChange,
        )

        GroupedCategoryChips(selected = state.category, onChoose = onCategoryChange)

        Button(
            onClick = onSave,
            enabled = state.canSave,
            modifier = Modifier
                .padding(top = 8.dp)
                .fillMaxWidth()
                .height(58.dp)
                .shadow(
                    elevation = if (state.canSave) 14.dp else 0.dp,
                    shape = RoundedCornerShape(29.dp),
                    ambientColor = MaterialTheme.colorScheme.primary,
                    spotColor = MaterialTheme.colorScheme.primary,
                ),
            shape = RoundedCornerShape(29.dp),
        ) {
            Text(
                text = stringResource(
                    if (state.editing) R.string.form_update else R.string.form_save,
                ),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        if (state.editing) {
            TextButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.form_delete),
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }

    if (picking) {
        ExpenseDateSheet(
            date = state.date,
            onPicked = {
                onDateChange(it)
                picking = false
            },
            onDismiss = { picking = false },
        )
    }
}

@Composable
internal fun FieldLabel(text: String) {
    Text(
        text = text,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * The amount, as the headline of the sheet rather than as one field among
 * four. It is still a real text field — the keypad, the cursor and paste all
 * work — drawn without a box, with the rand sign beside it and the cents
 * quieter than the rands, as the design sets them.
 */
@Composable
internal fun AmountEntry(
    text: String,
    onChange: (String) -> Unit,
    focus: FocusRequester,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(R.string.form_amount)
    val muted = MaterialTheme.colorScheme.outline
    val ink = MaterialTheme.colorScheme.onSurface
    val figure = ZakaType.figure(size = 56, tracking = -2f).merge(TabularFigures)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label.uppercase(),
            style = ZakaType.overline,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        // As the design has it: the rand sign on the left, the field taking
        // the rest of the row, a faint 0.00 until something is typed, and a
        // line under it saying a comma works as well as a dot.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = "${Money.SYMBOL} ", style = figure, color = ink)
            BasicTextField(
                value = text,
                // Past Money.MAX the keypress is simply not taken, rather than letting
                // a number grow that Save would then quietly refuse.
                onValueChange = { if (it.none(Char::isDigit) || Money.parse(it) != null) onChange(it) },
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focus)
                    .semantics { contentDescription = label },
                textStyle = figure.copy(color = ink, textAlign = TextAlign.Start),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                visualTransformation = CentsQuieter(muted),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                decorationBox = { field ->
                    Box {
                        if (text.isEmpty()) {
                            Text(text = "0.00", style = figure, color = ink.copy(alpha = 0.3f))
                        }
                        field()
                    }
                },
            )
        }
        Text(
            text = stringResource(R.string.form_amount_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

/**
 * Draws whatever follows the decimal mark in [colour]. A comma and a dot both
 * count, because both are accepted as the decimal point. Nothing is inserted
 * or removed, so offsets map straight through.
 */
private class CentsQuieter(private val colour: Color) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val mark = text.text.indexOfFirst { it == '.' || it == ',' }
        val styled = if (mark < 0) {
            text
        } else {
            buildAnnotatedString {
                append(text.text.substring(0, mark))
                pushStyle(SpanStyle(color = colour))
                append(text.text.substring(mark))
                pop()
            }
        }
        return TransformedText(styled, OffsetMapping.Identity)
    }
}

/**
 * Every category as a pill, wrapping. The chosen one is outlined and washed
 * in its own colour; the rest are quiet glass with a dot of theirs.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CategoryPills(
    selected: ExpenseCategory?,
    onChoose: (ExpenseCategory) -> Unit,
    modifier: Modifier = Modifier,
    categories: List<ExpenseCategory> = ExpenseCategory.entries,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        categories.forEach { category ->
            CategoryPill(
                category = category,
                chosen = category == selected,
                onClick = { onChoose(category) },
            )
        }
    }
}

@Composable
private fun CategoryPill(
    category: ExpenseCategory,
    chosen: Boolean,
    onClick: () -> Unit,
) {
    val hue = category.color
    val line = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
    Row(
        modifier = Modifier
            .height(44.dp)
            .clip(CircleShape)
            // An unchosen pill was half-white in both themes, which put light
            // dark-mode text on an almost white pill. It now tints from the
            // theme, so its label reads in either.
            .background(
                if (chosen) {
                    hue.copy(alpha = 0.18f)
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
                },
            )
            .border(
                border = if (chosen) BorderStroke(1.5.dp, hue) else BorderStroke(1.dp, line),
                shape = CircleShape,
            )
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = chosen }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(hue, CircleShape),
        )
        Text(
            text = category.label,
            fontSize = 14.sp,
            fontWeight = if (chosen) FontWeight.Bold else FontWeight.SemiBold,
            // The chosen pill's text in a deeper shade of its own colour, as
            // the design has it, rather than in the theme's ink.
            color = if (chosen) hue.deeper() else MaterialTheme.colorScheme.onSurface,
        )
    }
}

private fun Color.deeper(): Color = Color(red * 0.75f, green * 0.75f, blue * 0.75f, 1f)

/**
 * The date and the note as two rows of one glass panel, as the design draws
 * them: an icon, a label, and the value on the right. The date row opens the
 * calendar; the note is typed straight into its row.
 */
@Composable
private fun DateAndNote(
    date: LocalDate,
    note: String,
    onPickDate: () -> Unit,
    onNoteChange: (String) -> Unit,
) {
    val line = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)
    val glass = if (isSystemInDarkTheme()) {
        Color.White.copy(alpha = 0.07f)
    } else {
        Color.White.copy(alpha = 0.62f)
    }
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(glass)
            .border(1.dp, line, shape),
    ) {
        val dateLabel = stringResource(R.string.form_date)
        val shown = friendlyDate(date)
        PanelRow(
            icon = Icons.Outlined.CalendarMonth,
            label = dateLabel,
            modifier = Modifier
                .clickable(onClickLabel = stringResource(R.string.form_date_choose), onClick = onPickDate)
                .semantics(mergeDescendants = true) { contentDescription = "$dateLabel, $shown" },
        ) {
            Text(
                text = shown,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(line),
        )
        val noteLabel = stringResource(R.string.form_note)
        PanelRow(icon = Icons.Outlined.Edit, label = noteLabel) {
            BasicTextField(
                value = note,
                onValueChange = onNoteChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = noteLabel },
                textStyle = TextStyle(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.End,
                ),
                singleLine = true,
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                decorationBox = { field ->
                    Box(contentAlignment = Alignment.CenterEnd) {
                        if (note.isEmpty()) {
                            Text(
                                text = stringResource(R.string.form_note_placeholder),
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            )
                        }
                        field()
                    }
                },
            )
        }
    }
}

@Composable
private fun PanelRow(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    value: @Composable () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            value()
        }
    }
}

/**
 * The date, said the way a person would: "Today, 3 Dec", "Yesterday, 2 Dec",
 * otherwise the weekday.
 */
@Composable
internal fun friendlyDate(date: LocalDate): String {
    val locale = LocalConfiguration.current.locales[0]
    val today = remember { LocalDate.now() }
    val dayMonth = remember(locale) { DateTimeFormatter.ofPattern("d MMM", locale) }
    val lead = when (date) {
        today -> stringResource(R.string.form_date_today)
        today.minusDays(1) -> stringResource(R.string.form_date_yesterday)
        else -> date.dayOfWeek.getDisplayName(DateTextStyle.SHORT, locale)
    }
    return "$lead, ${date.format(dayMonth)}"
}

/**
 * Every category, in the three groups the design sorts them into, so the one
 * you want is found by kind rather than by reading eighteen pills.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GroupedCategoryChips(
    selected: ExpenseCategory,
    onChoose: (ExpenseCategory) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        CategoryGroup.entries.forEach { group ->
            val title = stringResource(group.title)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = title.uppercase(),
                    style = ZakaType.overline,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.semantics { heading() },
                )
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    group.categories.forEach { category ->
                        CategoryChip(
                            category = category,
                            chosen = category == selected,
                            onClick = { onChoose(category) },
                        )
                    }
                }
            }
        }
    }
}

/**
 * One chip: the category's icon in its colour, then its name. The chosen one
 * fills with that colour and turns its icon and text white.
 */
@Composable
private fun CategoryChip(
    category: ExpenseCategory,
    chosen: Boolean,
    onClick: () -> Unit,
) {
    val hue = category.color
    val line = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.22f)
    val idle = if (isSystemInDarkTheme()) {
        Color.White.copy(alpha = 0.07f)
    } else {
        Color.White.copy(alpha = 0.65f)
    }
    Row(
        modifier = Modifier
            .height(44.dp)
            .clip(CircleShape)
            .background(if (chosen) hue else idle)
            .border(1.dp, if (chosen) hue else line, CircleShape)
            .selectable(selected = chosen, role = Role.RadioButton, onClick = onClick)
            .padding(start = 10.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = ZakaIcons.of(category),
            contentDescription = null,
            tint = if (chosen) Color.White else hue,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = category.label,
            fontSize = 13.sp,
            fontWeight = if (chosen) FontWeight.Bold else FontWeight.SemiBold,
            color = if (chosen) Color.White else MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** How the add-expense sheet groups the categories. Every category is in one. */
internal enum class CategoryGroup(val title: Int, val categories: List<ExpenseCategory>) {
    ESSENTIALS(
        R.string.form_group_essentials,
        listOf(
            ExpenseCategory.GROCERIES,
            ExpenseCategory.TRANSPORT,
            ExpenseCategory.RENT,
            ExpenseCategory.UTILITIES,
            ExpenseCategory.AIRTIME,
            ExpenseCategory.WIFI,
            ExpenseCategory.EDUCATION,
        ),
    ),
    COVER(
        R.string.form_group_cover,
        listOf(
            ExpenseCategory.HEALTH,
            ExpenseCategory.ACCOUNTS,
            ExpenseCategory.SUBSCRIPTIONS,
            ExpenseCategory.CASH,
        ),
    ),
    LIFESTYLE(
        R.string.form_group_lifestyle,
        listOf(
            ExpenseCategory.TAKEAWAYS,
            ExpenseCategory.SHOPPING,
            ExpenseCategory.GYM,
            ExpenseCategory.PERSONAL_CARE,
            ExpenseCategory.DATES,
            ExpenseCategory.TRAVELLING,
            ExpenseCategory.OTHERS,
        ),
    ),
}
