package com.jabulile.zaka.ui.insights

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jabulile.zaka.R
import com.jabulile.zaka.core.Money
import com.jabulile.zaka.core.SpendSlice
import com.jabulile.zaka.ui.components.GlassIconButton
import com.jabulile.zaka.ui.components.LineIcons
import com.jabulile.zaka.ui.components.MoneyText
import com.jabulile.zaka.ui.components.ScreenHeader
import com.jabulile.zaka.ui.components.ZakaType
import com.jabulile.zaka.ui.theme.GlassSurface
import com.jabulile.zaka.ui.theme.ZakaColors
import com.jabulile.zaka.ui.theme.color
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * The month's total and its shape, as the design draws it: one panel with
 * the total and six months of bars, then where the money went, category by
 * category.
 *
 * The arrows that step through months sit where the other tabs keep their
 * one action. The design has none, but without them the screen could only
 * ever show this month, and looking back is most of what Insights is for.
 */
@Composable
fun InsightsScreen(
    state: InsightsUiState,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val monthYear = DateTimeFormatter.ofPattern("MMMM yyyy", locale)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        ScreenHeader(
            title = stringResource(R.string.tab_insights),
            subtitle = state.month.format(monthYear),
        ) {
            GlassIconButton(
                icon = LineIcons.Previous,
                contentDescription = stringResource(R.string.insights_previous_month),
                onClick = onPrevious,
            )
            GlassIconButton(
                icon = LineIcons.Next,
                contentDescription = stringResource(R.string.insights_next_month),
                onClick = onNext,
                enabled = state.canGoForward,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                // Clear of the floating navigation bar at the bottom.
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            TotalPanel(state = state)

            if (state.loaded && state.slices.isEmpty()) {
                Text(
                    text = stringResource(R.string.insights_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            } else if (state.slices.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.insights_by_category),
                    style = ZakaType.section,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(start = 4.dp, top = 8.dp)
                        .semantics { heading() },
                )
                CategoryPanel(slices = state.slices, total = state.total)
            }
        }
    }
}

@Composable
private fun TotalPanel(state: InsightsUiState, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    val change = state.changeFromPrevious
    val previousName = state.month.minusMonths(1).month.getDisplayName(TextStyle.FULL, locale)
    val changeText = change?.let {
        stringResource(
            if (it > 0) R.string.insights_more_than else R.string.insights_less_than,
            Money.rounded(abs(it)),
            previousName,
        )
    }
    val totalLabel = stringResource(R.string.insights_total_spent)

    GlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Column(
                modifier = Modifier.clearAndSetSemantics {
                    contentDescription = buildString {
                        append("$totalLabel ${Money.string(state.total)}")
                        changeText?.let { append(", $it") }
                    }
                },
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = totalLabel.uppercase(locale),
                    style = ZakaType.overline,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                MoneyText(
                    amount = state.total,
                    style = ZakaType.figure(size = 46, tracking = -1.5f),
                    rounded = true,
                )
                if (changeText != null) {
                    Text(
                        text = changeText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        // Green for less, the over-budget rust for more: the
                        // direction is the news, so it carries the colour.
                        color = if (change > 0) ZakaColors.overText else ZakaColors.goodText,
                    )
                }
            }

            if (state.recentMonths.isNotEmpty()) {
                MonthBars(
                    months = state.recentMonths,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
        }
    }
}

/**
 * Six months, the last one the month on screen, each labelled.
 *
 * The bars are scaled to the tallest of the six, and an empty month still
 * gets a sliver so the row reads as six months rather than as four.
 */
@Composable
private fun MonthBars(
    months: List<Pair<YearMonth, Double>>,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val peak = months.maxOf { it.second }.takeIf { it > 0 } ?: 1.0
    val description = stringResource(R.string.month_trend_description, months.size)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(110.dp)
            .clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        months.forEachIndexed { index, (month, total) ->
            val current = index == months.lastIndex
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.Bottom),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .fillMaxHeight((total / peak).toFloat().coerceIn(0.05f, 1f))
                        .background(
                            if (current) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                            },
                            RoundedCornerShape(10.dp),
                        ),
                )
                Text(
                    text = month.month.getDisplayName(TextStyle.SHORT, locale),
                    fontSize = 11.sp,
                    fontWeight = if (current) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = if (current) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

/** Every category in the month, its amount, and a bar of its share. */
@Composable
private fun CategoryPanel(
    slices: List<SpendSlice>,
    total: Double,
    modifier: Modifier = Modifier,
) {
    val track = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f)
    val merged = MaterialTheme.colorScheme.outline
    GlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            slices.forEach { slice ->
                val share = slice.share(total).toFloat().coerceIn(0f, 1f)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clearAndSetSemantics {
                            contentDescription = "${slice.label}, " +
                                "${(share * 100).roundToInt()}%, ${Money.string(slice.amount)}"
                        },
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = slice.label,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        MoneyText(
                            amount = slice.amount,
                            style = androidx.compose.ui.text.TextStyle(
                                fontFamily = com.jabulile.zaka.ui.theme.Inter,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            rounded = true,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .background(track, RoundedCornerShape(4.dp)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(share)
                                .height(8.dp)
                                .background(
                                    slice.category?.color ?: merged,
                                    RoundedCornerShape(4.dp),
                                ),
                        )
                    }
                }
            }
        }
    }
}
