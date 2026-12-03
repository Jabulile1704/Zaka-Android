package com.jabulile.zaka.ui.insights

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import com.jabulile.zaka.ui.components.CardLabel
import com.jabulile.zaka.ui.components.GlassBar
import com.jabulile.zaka.ui.components.GlassCircleButton
import com.jabulile.zaka.ui.components.GlowDot
import com.jabulile.zaka.ui.components.GoodNews
import com.jabulile.zaka.ui.components.ScreenHeader
import com.jabulile.zaka.ui.components.SectionLabel
import com.jabulile.zaka.ui.components.monthAndYear
import com.jabulile.zaka.ui.components.glass
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.jabulile.zaka.R
import com.jabulile.zaka.core.Money
import kotlin.math.abs
import com.jabulile.zaka.core.SpendBreakdown
import com.jabulile.zaka.core.SpendSlice
import com.jabulile.zaka.data.BreakdownStyle
import com.jabulile.zaka.ui.components.CategoryMark
import com.jabulile.zaka.ui.components.MoneyText
import com.jabulile.zaka.ui.components.ZakaIcons
import com.jabulile.zaka.ui.theme.color
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The month's total, what that is per day, and where the money went. The
 * arrows step back through months; the choice of donut or bars is remembered.
 */
@Composable
fun InsightsScreen(
    state: InsightsUiState,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onStyle: (BreakdownStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        // The month arrows live in the header, as round glass buttons, so
        // stepping back through months keeps the redesign's title layout.
        ScreenHeader(
            eyebrow = monthAndYear(state.month),
            title = stringResource(R.string.tab_insights),
        ) {
            GlassCircleButton(
                icon = ZakaIcons.Previous,
                contentDescription = stringResource(R.string.insights_previous_month),
                onClick = onPrevious,
            )
            GlassCircleButton(
                icon = ZakaIcons.Next,
                contentDescription = stringResource(R.string.insights_next_month),
                onClick = onNext,
                enabled = state.canGoForward,
            )
        }

        Totals(
            total = state.total,
            perDay = state.perDay,
            change = state.changeFromPrevious,
            recentMonths = state.recentMonths,
            modifier = Modifier
                .padding(start = 16.dp, end = 16.dp, top = 12.dp)
                .glass(shape = RoundedCornerShape(32.dp))
                .padding(22.dp),
        )

        if (state.loaded && state.slices.isEmpty()) {
            Text(
                text = stringResource(R.string.insights_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(24.dp),
            )
            return@Column
        }

        SectionLabel(stringResource(R.string.by_category))
        SpendBars(
            slices = state.slices,
            total = state.total,
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .glass(shape = RoundedCornerShape(24.dp))
                .padding(16.dp),
        )
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun MonthStepper(
    month: YearMonth,
    canGoForward: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val formatter = remember { DateTimeFormatter.ofPattern("MMMM yyyy") }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onPrevious) {
            Icon(
                imageVector = ZakaIcons.Previous,
                contentDescription = stringResource(R.string.insights_previous_month),
            )
        }
        Text(
            text = month.format(formatter),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
        IconButton(onClick = onNext, enabled = canGoForward) {
            Icon(
                imageVector = ZakaIcons.Next,
                contentDescription = stringResource(R.string.insights_next_month),
            )
        }
    }
}

@Composable
private fun Totals(
    total: Double,
    perDay: Double,
    change: Double?,
    modifier: Modifier = Modifier,
    recentMonths: List<Pair<YearMonth, Double>> = emptyList(),
) {
    val totalLabel = stringResource(R.string.insights_total)
    val perDayLabel = stringResource(R.string.insights_per_day)
    // Null when the previous month was empty, which is not the same as no
    // change and must not be drawn as one.
    val changeLabel = change?.let {
        stringResource(
            if (it >= 0) R.string.insights_more_than_last else R.string.insights_less_than_last,
            Money.rounded(abs(it)),
        )
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Column(
            modifier = Modifier.clearAndSetSemantics {
                contentDescription = buildString {
                    append("$totalLabel ${Money.string(total)}")
                    append(", $perDayLabel ${Money.string(perDay)}")
                    changeLabel?.let { append(", $it") }
                }
            },
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            CardLabel(stringResource(R.string.total_spent))
            MoneyText(
                amount = total,
                style = MaterialTheme.typography.displayMedium,
                rounded = true,
            )
            Text(
                text = changeLabel ?: "$perDayLabel ${Money.string(perDay)}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (change != null && change > 0) MaterialTheme.colorScheme.error else GoodNews,
            )
        }
        if (recentMonths.size > 1) {
            TrendBars(
                months = recentMonths,
                modifier = Modifier.padding(top = 16.dp),
            )
        }
    }
}

/** Six months as bars, this one solid brass, each with its month below. */
@Composable
private fun TrendBars(months: List<Pair<YearMonth, Double>>, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    val peak = months.maxOf { it.second }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(126.dp)
            .clearAndSetSemantics { },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        months.forEachIndexed { index, (month, amount) ->
            val last = index == months.lastIndex
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.Bottom),
            ) {
                val share = if (peak > 0) (amount / peak).toFloat() else 0f
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .fillMaxHeight(share.coerceAtLeast(.06f))
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (last) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.primary.copy(alpha = .3f)
                            },
                        ),
                )
                Text(
                    text = month.month.getDisplayName(java.time.format.TextStyle.SHORT, locale),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (last) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = if (last) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

@Composable
private fun StylePicker(
    style: BreakdownStyle,
    onStyle: (BreakdownStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = BreakdownStyle.entries
    SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth()) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                selected = style == option,
                onClick = { onStyle(option) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                label = {
                    Text(
                        stringResource(
                            when (option) {
                                BreakdownStyle.DONUT -> R.string.insights_donut
                                BreakdownStyle.BARS -> R.string.insights_bars
                            },
                        ),
                    )
                },
            )
        }
    }
}

/**
 * The reveal sweep comes from [SpendBreakdown.sweep] in `:core`, so what the
 * chart draws part-way through an animation is the same tested arithmetic that
 * keeps the circle whole at every step.
 */
@Composable
private fun SpendDonut(
    slices: List<SpendSlice>,
    total: Double,
    modifier: Modifier = Modifier,
) {
    val key = slices.joinToString { it.id }
    var target by remember(key) { mutableFloatStateOf(0f) }
    LaunchedEffect(key) { target = 1f }
    val progress by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 700),
        label = "donut reveal",
    )

    val empty = MaterialTheme.colorScheme.surfaceContainerHighest
    val mergedColor = MaterialTheme.colorScheme.outline
    val colors = slices.map { it.category?.color ?: mergedColor }
    val sweep = SpendBreakdown.sweep(slices, progress.toDouble())

    // Sized, not full width. Filling the width made the donut as tall as it
    // was wide and pushed the legend off the bottom of the screen, which is
    // the half that names the colours.
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier.size(DONUT_SIZE),
            contentAlignment = Alignment.Center,
        ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val thickness = 32.dp.toPx()
            val diameter = min(size.width, size.height) - thickness
            val arcSize = Size(diameter, diameter)
            val topLeft = Offset(
                x = (size.width - diameter) / 2f,
                y = (size.height - diameter) / 2f,
            )

            drawArc(
                color = empty,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = thickness),
            )

            if (total <= 0) return@Canvas

            var start = -90f
            sweep.drawn.forEachIndexed { index, drawn ->
                val degrees = (drawn / total * 360.0).toFloat()
                drawArc(
                    color = colors[index],
                    startAngle = start,
                    sweepAngle = degrees,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = thickness),
                )
                start += degrees
            }
        }
        MoneyText(
            amount = total,
            style = MaterialTheme.typography.titleLarge,
            rounded = true,
        )
        }
    }
}

private val DONUT_SIZE = 220.dp

@Composable
private fun Legend(
    slices: List<SpendSlice>,
    total: Double,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        slices.forEach { slice ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clearAndSetSemantics {
                        contentDescription = slice.announcement(total)
                    },
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SliceMark(slice = slice)
                Text(text = slice.label, modifier = Modifier.fillMaxWidth(0.5f))
                Text(
                    text = slice.percentage(total),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                MoneyText(amount = slice.amount, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun SpendBars(
    slices: List<SpendSlice>,
    total: Double,
    modifier: Modifier = Modifier,
) {
    val mergedColor = MaterialTheme.colorScheme.outline

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        slices.forEach { slice ->
            val share = slice.share(total).toFloat()
            val color = slice.category?.color ?: mergedColor
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clearAndSetSemantics {
                        contentDescription = slice.announcement(total)
                    },
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlowDot(color = color, size = 10.dp)
                    Text(
                        text = slice.label,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    MoneyText(
                        amount = slice.amount,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                        rounded = true,
                    )
                }
                GlassBar(fraction = share, color = color, height = 8.dp)
            }
        }
    }
}

@Composable
private fun SliceMark(slice: SpendSlice, modifier: Modifier = Modifier) {
    val category = slice.category
    if (category != null) {
        CategoryMark(category = category, modifier = modifier, size = 28.dp)
    } else {
        Box(
            modifier = modifier
                .size(28.dp)
                .background(MaterialTheme.colorScheme.outline, CircleShape),
        )
    }
}

private fun SpendSlice.percentage(total: Double): String =
    "${(share(total) * 100).roundToInt()}%"

private fun SpendSlice.announcement(total: Double): String =
    "$label, ${percentage(total)}, ${Money.string(amount)}"
