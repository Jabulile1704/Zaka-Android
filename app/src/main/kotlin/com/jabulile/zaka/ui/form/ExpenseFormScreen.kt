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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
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

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FieldLabel(stringResource(R.string.form_category))
            CategoryPills(selected = state.category, onChoose = onCategoryChange)
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FieldLabel(stringResource(R.string.form_note))
            NoteField(value = state.note, onChange = onNoteChange)
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FieldLabel(stringResource(R.string.form_date))
            DateField(date = state.date, onPick = { picking = true })
        }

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
        DateChooser(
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
                onValueChange = onChange,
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

/** The design's input: 52dp, softly rounded, a white wash and a hairline. */
@Composable
private fun InputBox(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(16.dp))
            // White wash on light glass; a faint light wash on dark glass, so
            // the light text typed into it stays readable.
            .background(
                if (isSystemInDarkTheme()) {
                    Color.White.copy(alpha = 0.07f)
                } else {
                    Color.White.copy(alpha = 0.6f)
                },
            )
            .border(
                1.dp,
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f),
                RoundedCornerShape(16.dp),
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        content()
    }
}

private val InputText = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Medium)

@Composable
private fun NoteField(value: String, onChange: (String) -> Unit) {
    val label = stringResource(R.string.form_note)
    InputBox {
        BasicTextField(
            value = value,
            onValueChange = onChange,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = label },
            textStyle = InputText.copy(color = MaterialTheme.colorScheme.onSurface),
            singleLine = true,
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        )
    }
}

/**
 * The date, said the way a person would: "Today, 3 Dec", "Yesterday, 2 Dec",
 * otherwise the weekday. Tapping it opens the platform picker.
 */
@Composable
private fun DateField(date: LocalDate, onPick: () -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val today = remember { LocalDate.now() }
    val dayMonth = remember(locale) { DateTimeFormatter.ofPattern("d MMM", locale) }
    val lead = when (date) {
        today -> stringResource(R.string.form_date_today)
        today.minusDays(1) -> stringResource(R.string.form_date_yesterday)
        else -> date.dayOfWeek.getDisplayName(DateTextStyle.SHORT, locale)
    }
    val shown = "$lead, ${date.format(dayMonth)}"
    val label = stringResource(R.string.form_date)
    InputBox(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClickLabel = label, onClick = onPick)
            .semantics { contentDescription = "$label, $shown" },
    ) {
        Text(
            text = shown,
            style = InputText,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/**
 * The date picker works in UTC milliseconds, so the local date has to be
 * carried across at UTC midnight and read back the same way. Using the device
 * zone here would shift the selection by a day either side of midnight.
 */
@Composable
private fun DateChooser(
    date: LocalDate,
    onPicked: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val picker = rememberDatePickerState(
        initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = picker.selectedDateMillis
                    if (millis != null) {
                        onPicked(
                            Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate(),
                        )
                    } else {
                        onDismiss()
                    }
                },
            ) {
                Text(stringResource(R.string.form_date_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.form_cancel))
            }
        },
    ) {
        DatePicker(state = picker)
    }
}
