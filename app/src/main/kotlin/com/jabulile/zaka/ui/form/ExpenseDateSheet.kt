package com.jabulile.zaka.ui.form

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.widthIn
import com.jabulile.zaka.R
import com.jabulile.zaka.ui.components.ZakaIcons
import com.jabulile.zaka.ui.components.ZakaType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as DateTextStyle
import java.time.temporal.TemporalAdjusters

/**
 * The calendar the date row opens, as a glass card at the bottom of the
 * screen: the chosen day said in full, quick picks for the days people
 * usually mean, a month grid that starts on Monday, and a button that says
 * which day it will use.
 *
 * An expense has already happened, so days after today can't be chosen and
 * the calendar won't go past this month.
 */
@Composable
fun ExpenseDateSheet(
    date: LocalDate,
    onPicked: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    today: LocalDate = LocalDate.now(),
) {
    var chosen by rememberSaveable { mutableStateOf(date.coerceAtMost(today)) }
    var shown by rememberSaveable { mutableStateOf(YearMonth.from(chosen)) }
    val locale = LocalConfiguration.current.locales[0]
    val full = remember(locale) { DateTimeFormatter.ofPattern("EEEE, d MMMM", locale) }
    val short = remember(locale) { DateTimeFormatter.ofPattern("d MMMM", locale) }
    val monthTitle = remember(locale) { DateTimeFormatter.ofPattern("MMMM yyyy", locale) }
    val thisMonth = YearMonth.from(today)
    val ink = MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.primary

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = null,
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(start = 12.dp, end = 12.dp, bottom = 16.dp)
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .shadow(24.dp, RoundedCornerShape(32.dp))
                    .clip(RoundedCornerShape(32.dp))
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 1f))
                    .border(1.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(32.dp))
                    // Swallow taps on the card so they don't close it.
                    .clickable(interactionSource = null, indication = null, onClick = {})
                    .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.date_sheet_title).uppercase(),
                        style = ZakaType.overline,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = chosen.format(full),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = ink,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }

                val yesterday = today.minusDays(1)
                val lastFriday = lastFridayBefore(today)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickPick(stringResource(R.string.form_date_today), chosen == today) {
                        chosen = today; shown = YearMonth.from(today)
                    }
                    QuickPick(stringResource(R.string.form_date_yesterday), chosen == yesterday) {
                        chosen = yesterday; shown = YearMonth.from(yesterday)
                    }
                    QuickPick(
                        stringResource(
                            R.string.date_sheet_last,
                            DayOfWeek.FRIDAY.getDisplayName(DateTextStyle.FULL, locale),
                        ),
                        chosen == lastFriday,
                    ) {
                        chosen = lastFriday; shown = YearMonth.from(lastFriday)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    MonthArrow(
                        icon = ZakaIcons.Previous,
                        label = stringResource(R.string.date_sheet_previous),
                        enabled = true,
                    ) { shown = shown.minusMonths(1) }
                    Text(
                        text = shown.format(monthTitle),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = ink,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                    MonthArrow(
                        icon = ZakaIcons.Next,
                        label = stringResource(R.string.date_sheet_next),
                        enabled = shown < thisMonth,
                    ) { shown = shown.plusMonths(1) }
                }

                MonthGrid(
                    month = shown,
                    chosen = chosen,
                    today = today,
                    onChoose = { chosen = it },
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        shape = RoundedCornerShape(26.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.form_cancel),
                            fontWeight = FontWeight.Bold,
                            color = ink,
                        )
                    }
                    Button(
                        onClick = { onPicked(chosen) },
                        modifier = Modifier
                            .weight(1.6f)
                            .height(52.dp),
                        shape = RoundedCornerShape(26.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.date_sheet_use, chosen.format(short)),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/** The most recent Friday at least two days back, so it never repeats Today or Yesterday. */
internal fun lastFridayBefore(today: LocalDate): LocalDate =
    today.minusDays(2).with(TemporalAdjusters.previousOrSame(DayOfWeek.FRIDAY))

@Composable
private fun QuickPick(label: String, on: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = Modifier
            .height(36.dp)
            .clip(shape)
            .background(if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
            .border(
                BorderStroke(1.dp, if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)),
                shape,
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (on) FontWeight.Bold else FontWeight.SemiBold,
            color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun MonthArrow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(44.dp),
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
            disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.03f),
        ),
    ) {
        Icon(imageVector = icon, contentDescription = label)
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    chosen: LocalDate,
    today: LocalDate,
    onChoose: (LocalDate) -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val spoken = remember(locale) { DateTimeFormatter.ofPattern("d MMMM", locale) }
    val accent = MaterialTheme.colorScheme.primary
    val ink = MaterialTheme.colorScheme.onSurface
    val faint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val lead = month.atDay(1).dayOfWeek.value - 1 // Monday first
    val days = month.lengthOfMonth()
    val cells = ((lead + days + 6) / 7) * 7

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row {
            DayOfWeek.entries.forEach { day ->
                Text(
                    text = day.getDisplayName(DateTextStyle.NARROW, locale),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = 4.dp),
                )
            }
        }
        for (week in 0 until cells / 7) {
            Row {
                for (col in 0 until 7) {
                    val n = week * 7 + col - lead + 1
                    if (n < 1 || n > days) {
                        Spacer(modifier = Modifier.weight(1f).height(44.dp))
                    } else {
                        val day = month.atDay(n)
                        val future = day.isAfter(today)
                        val isChosen = day == chosen
                        val name = day.format(spoken)
                        val described = when {
                            isChosen -> stringResource(R.string.date_sheet_day_selected, name)
                            future -> stringResource(R.string.date_sheet_day_future, name)
                            else -> stringResource(R.string.date_sheet_day, name)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(if (isChosen) accent else Color.Transparent)
                                    .border(
                                        width = if (day == today && !isChosen) 1.5.dp else 0.dp,
                                        color = if (day == today && !isChosen) accent.copy(alpha = 0.5f) else Color.Transparent,
                                        shape = CircleShape,
                                    )
                                    .clickable(enabled = !future, role = Role.Button) { onChoose(day) }
                                    .semantics { contentDescription = described },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = n.toString(),
                                    fontSize = 15.sp,
                                    fontWeight = when {
                                        isChosen -> FontWeight.ExtraBold
                                        future -> FontWeight.Medium
                                        else -> FontWeight.SemiBold
                                    },
                                    color = when {
                                        isChosen -> MaterialTheme.colorScheme.onPrimary
                                        future -> faint
                                        else -> ink
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
