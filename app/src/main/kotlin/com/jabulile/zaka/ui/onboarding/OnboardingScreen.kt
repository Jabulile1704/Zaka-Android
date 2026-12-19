package com.jabulile.zaka.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jabulile.zaka.R
import com.jabulile.zaka.ui.components.LineIcons
import com.jabulile.zaka.ui.theme.GlassSurface
import com.jabulile.zaka.ui.theme.WarmOrbs
import com.jabulile.zaka.ui.theme.ZakaBackdrop

private val Brand = Color(0xFF7A5A12)
// Read from the theme, not fixed, so the text stays readable on the dark
// backdrop the dark theme draws.
private val Ink: Color
    @Composable get() = MaterialTheme.colorScheme.onSurface
private val Muted: Color
    @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant

private enum class Art { LOG, INSIGHTS, BUDGET, CARDS, YOURS }

private data class Page(val headingRes: Int, val bodyRes: Int, val art: Art)

private val Pages = listOf(
    Page(R.string.tutorial_log_heading, R.string.tutorial_log_body, Art.LOG),
    Page(R.string.tutorial_insights_heading, R.string.tutorial_insights_body, Art.INSIGHTS),
    Page(R.string.tutorial_budget_heading, R.string.tutorial_budget_body, Art.BUDGET),
    Page(R.string.tutorial_cards_heading, R.string.tutorial_cards_body, Art.CARDS),
    Page(R.string.tutorial_yours_heading, R.string.tutorial_yours_body, Art.YOURS),
)

/**
 * The pages a first-time user sees once, as the design draws them: art,
 * a heading and a line of text, then the step dots and one button.
 *
 * Skip sits top right on every page but the last, where the button itself
 * finishes. Pages turn by swiping either way, or with Next and Back.
 * [onFinished] is called either way; the caller remembers it.
 */
@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pager = rememberPagerState { Pages.size }
    val scope = rememberCoroutineScope()
    val index = pager.currentPage
    val last = index == Pages.lastIndex
    fun goTo(page: Int) { scope.launch { pager.animateScrollToPage(page) } }

    BackHandler(enabled = index > 0) { goTo(index - 1) }

    ZakaBackdrop(modifier = modifier, orbs = WarmOrbs) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.safeDrawing)
                .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (index > 0) {
                    TextButton(onClick = { goTo(index - 1) }) {
                        Icon(LineIcons.Previous, contentDescription = null, tint = Muted, modifier = Modifier.size(18.dp))
                        Text(
                            stringResource(R.string.tutorial_back),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Muted,
                        )
                    }
                } else {
                    Spacer(Modifier.width(1.dp))
                }
                if (!last) {
                    TextButton(onClick = onFinished) {
                        Text(
                            stringResource(R.string.tutorial_skip),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Muted,
                        )
                    }
                }
            }

            HorizontalPager(
                state = pager,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                pageSpacing = 24.dp,
            ) { shown ->
                val page = Pages[shown]
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clearAndSetSemantics { },
                        contentAlignment = Alignment.Center,
                    ) {
                        when (page.art) {
                            Art.LOG -> LogArt()
                            Art.INSIGHTS -> InsightsArt()
                            Art.BUDGET -> BudgetArt()
                            Art.CARDS -> CardsArt()
                            Art.YOURS -> YoursArt()
                        }
                    }
                    Text(
                        text = stringResource(page.headingRes),
                        fontSize = 32.sp,
                        lineHeight = 37.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp,
                        color = Ink,
                        modifier = Modifier
                            .padding(top = 12.dp)
                            .semantics { heading() },
                    )
                    Text(
                        text = stringResource(page.bodyRes),
                        fontSize = 17.sp,
                        lineHeight = 25.sp,
                        color = Muted,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val stepText = stringResource(R.string.tutorial_step, index + 1, Pages.size)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.clearAndSetSemantics { contentDescription = stepText },
                ) {
                    Pages.indices.forEach { dot ->
                        val width by animateDpAsState(if (dot == index) 26.dp else 8.dp, label = "dot")
                        Box(
                            modifier = Modifier
                                .size(width = width, height = 8.dp)
                                .clip(CircleShape)
                                .background(if (dot == index) Brand else Muted.copy(alpha = 0.25f)),
                        )
                    }
                }
                Button(
                    onClick = { if (last) onFinished() else goTo(index + 1) },
                    modifier = Modifier.height(58.dp),
                    shape = RoundedCornerShape(29.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Brand, contentColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 30.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
                ) {
                    Text(
                        stringResource(if (last) R.string.tutorial_start else R.string.tutorial_next),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

/** Three logged spends on glass, and the + button that logs them. */
@Composable
private fun LogArt() {
    Box(modifier = Modifier.size(width = 300.dp, height = 320.dp)) {
        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 30.dp),
            shape = RoundedCornerShape(28.dp),
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
                listOf(
                    Triple("Groceries", "R 642.90", Color(0xFF10684F)),
                    Triple("Transport", "R 850.00", Color(0xFF2F6FB5)),
                    Triple("Takeaways", "R 189.00", Color(0xFFC2571A)),
                ).forEach { (name, amount, colour) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(Modifier.size(12.dp).background(colour, CircleShape))
                        Text(name, fontWeight = FontWeight.SemiBold, color = Ink, modifier = Modifier.weight(1f))
                        Text(amount, fontWeight = FontWeight.Bold, color = Ink)
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 6.dp, y = (-40).dp)
                .size(72.dp)
                .background(Brand, RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(LineIcons.Plus, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
        }
    }
}

/** A month's total over four bars, the last one this month. */
@Composable
private fun InsightsArt() {
    GlassSurface(modifier = Modifier.width(300.dp), shape = RoundedCornerShape(32.dp)) {
        Column(modifier = Modifier.padding(22.dp)) {
            Text(
                stringResource(R.string.tutorial_this_month).uppercase(),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp,
                color = Muted,
            )
            Text(
                "R 4 382",
                fontSize = 40.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-1).sp,
                color = Ink,
                modifier = Modifier.padding(top = 4.dp, bottom = 18.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                listOf(70, 110, 84, 140).forEachIndexed { i, h ->
                    Box(
                        Modifier
                            .weight(1f)
                            .height(h.dp)
                            .background(
                                if (i == 3) Brand else Brand.copy(alpha = 0.3f),
                                RoundedCornerShape(10.dp),
                            ),
                    )
                }
            }
        }
    }
}

/** A budget ring, 72% of the way round. */
@Composable
private fun BudgetArt() {
    GlassSurface(modifier = Modifier.size(260.dp), shape = CircleShape) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            val track = Muted.copy(alpha = 0.14f)
            Canvas(modifier = Modifier.size(200.dp)) {
                val stroke = size.width * 12f / 112f
                val inset = size.width * 10f / 112f
                val arcSize = androidx.compose.ui.geometry.Size(size.width - inset * 2, size.height - inset * 2)
                val topLeft = androidx.compose.ui.geometry.Offset(inset, inset)
                drawArc(track, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
                drawArc(
                    Color(0xFF10684F), -90f, 360f * 0.72f, false, topLeft, arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("72%", fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                Text(
                    stringResource(R.string.tutorial_of_budget),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Muted,
                )
            }
        }
    }
}

/** Three cards fanned out, as if spilling out of a wallet. */
@Composable
private fun CardsArt() {
    Box(modifier = Modifier.size(width = 320.dp, height = 340.dp)) {
        listOf(
            Triple(20, -6f, listOf(Color(0xFF10684F), Color(0xFF003828))),
            Triple(80, 3f, listOf(Color(0xFF2F6FB5), Color(0xFF143764))),
            Triple(150, -2f, listOf(Color(0xFFF0C04E), Color(0xFF7A5A12))),
        ).forEach { (top, angle, colours) ->
            val shape = RoundedCornerShape(26.dp)
            Box(
                modifier = Modifier
                    .offset(y = top.dp)
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
                    .height(170.dp)
                    .rotate(angle)
                    .clip(shape)
                    .background(Brush.linearGradient(colours))
                    .border(1.dp, Color.White.copy(alpha = 0.45f), shape),
            )
        }
    }
}

/** What is new: categories of your own, light or dark, and backups. */
@Composable
private fun YoursArt() {
    GlassSurface(modifier = Modifier.width(300.dp), shape = RoundedCornerShape(28.dp)) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
            listOf(
                R.string.tutorial_yours_custom to LineIcons.Plus,
                R.string.tutorial_yours_dark to LineIcons.Brightness,
                R.string.tutorial_yours_backup to LineIcons.Lock,
            ).forEach { (label, icon) ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier.size(40.dp).background(Brand.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(icon, contentDescription = null, tint = Brand, modifier = Modifier.size(20.dp))
                    }
                    Text(stringResource(label), fontWeight = FontWeight.SemiBold, color = Ink)
                }
            }
        }
    }
}
