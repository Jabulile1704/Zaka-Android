package com.jabulile.zaka.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jabulile.zaka.R
import com.jabulile.zaka.ui.cards.CardsQuickAccess
import com.jabulile.zaka.ui.theme.DefaultOrbs
import com.jabulile.zaka.ui.theme.GlassSurface
import com.jabulile.zaka.ui.theme.WarmOrbs
import com.jabulile.zaka.ui.theme.ZakaBackdrop

/** One page of the tutorial. */
private data class Page(
    val headingRes: Int,
    val bodyRes: Int,
    val tint: Color,
    val art: OnboardingArt,
    /** Set on the one page that asks the user to turn something on. */
    val offersQuickAccess: Boolean = false,
)

private val Pages = listOf(
    Page(R.string.tutorial_welcome_heading, R.string.tutorial_welcome_body, Color(0xFFEFE9DC), OnboardingArt.COIN),
    Page(R.string.tutorial_log_heading, R.string.tutorial_log_body, Color(0xFFF2E8D4), OnboardingArt.AMOUNT),
    Page(R.string.tutorial_insights_heading, R.string.tutorial_insights_body, Color(0xFFDCEBE2), OnboardingArt.DONUT),
    Page(R.string.tutorial_cards_heading, R.string.tutorial_cards_body, Color(0xFFF4E6DC), OnboardingArt.BARCODE),
    Page(
        R.string.tutorial_reach_heading,
        R.string.tutorial_reach_body,
        Color(0xFFE8E4F4),
        OnboardingArt.TILE,
        offersQuickAccess = true,
    ),
    Page(R.string.tutorial_private_heading, R.string.tutorial_private_body, Color(0xFFDDEBE3), OnboardingArt.LOCK),
)

/**
 * The tutorial a first-time user sees once, before the app.
 *
 * Five pages, and Skip is present on every one of them and reachable first.
 * A tutorial you cannot leave is a wall, and the people most likely to want
 * out are the ones who already know what an expense tracker is.
 *
 * [onFinished] is called when the last page is accepted or Skip is pressed;
 * the caller is responsible for remembering that it happened.
 */
@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    val page = Pages[index]
    val last = index == Pages.lastIndex

    BackHandler(enabled = index > 0) { index -= 1 }

    // The orbs swap sides with every other page, so turning a page changes the
    // light as well as the words.
    ZakaBackdrop(
        modifier = modifier,
        orbs = if (index % 2 == 0) DefaultOrbs else WarmOrbs,
    ) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
    ) { insets ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(insets),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                if (!last) {
                    TextButton(onClick = onFinished) {
                        Text(stringResource(R.string.tutorial_skip))
                    }
                } else {
                    Spacer(Modifier.height(48.dp))
                }
            }

            AnimatedContent(
                targetState = index,
                transitionSpec = {
                    (fadeIn(tween(260)) + slideInVertically(tween(260)) { it / 12 })
                        .togetherWith(fadeOut(tween(120)))
                },
                label = "tutorial page",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { shown ->
                val current = Pages[shown]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    GlassSurface(
                        modifier = Modifier
                            .size(width = 196.dp, height = 290.dp)
                            .clearAndSetSemantics { contentDescription = "" },
                        shape = RoundedCornerShape(28.dp),
                    ) {
                    Box(
                        // The page's own tint, laid over the glass rather than
                        // instead of it: at this alpha it reads as the panel
                        // being lit that colour.
                        modifier = Modifier
                            .fillMaxSize()
                            .background(current.tint.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        OnboardingArtwork(current.art)
                    }
                    }

                    Spacer(Modifier.height(28.dp))

                    Text(
                        text = stringResource(current.headingRes),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(current.bodyRes),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )

                    if (current.offersQuickAccess) {
                        Spacer(Modifier.height(18.dp))
                        QuickAccessOffer()
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clearAndSetSemantics {
                        contentDescription = ""
                    },
                ) {
                    Pages.indices.forEach { dot ->
                        Box(
                            modifier = Modifier
                                .height(7.dp)
                                .width(if (dot == index) 22.dp else 7.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        dot == index -> MaterialTheme.colorScheme.primary
                                        dot < index -> MaterialTheme.colorScheme.primary.copy(alpha = .4f)
                                        else -> MaterialTheme.colorScheme.surfaceContainerHighest
                                    },
                                ),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (index > 0) {
                        OutlinedButton(
                            onClick = { index -= 1 },
                            modifier = Modifier.height(50.dp),
                        ) {
                            Text(stringResource(R.string.tutorial_back))
                        }
                    }
                    Button(
                        onClick = { if (last) onFinished() else index += 1 },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                    ) {
                        Text(
                            stringResource(
                                if (last) R.string.tutorial_start else R.string.tutorial_next,
                            ),
                        )
                    }
                }

                Text(
                    text = if (last) {
                        stringResource(R.string.tutorial_shown_once)
                    } else {
                        stringResource(R.string.tutorial_progress, index + 1, Pages.size)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    }
}

/**
 * The one place in the tutorial that asks for something.
 *
 * It asks rather than assumes: the tile goes in through the system's own
 * dialog, which the user can refuse, and the side-key instructions only
 * appear on phones where that key can actually be reassigned. A tutorial
 * that told a Pixel owner to remap their power button would be worse than
 * saying nothing.
 */
@Composable
private fun QuickAccessOffer(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var tileAdded by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (CardsQuickAccess.canRequestTile) {
            Button(
                onClick = {
                    CardsQuickAccess.requestTile(context) { added -> tileAdded = added }
                },
                enabled = !tileAdded,
                modifier = Modifier.height(48.dp),
            ) {
                Text(
                    stringResource(
                        if (tileAdded) R.string.tutorial_tile_added else R.string.tutorial_tile_add,
                    ),
                )
            }
        } else {
            // No request API before Android 13, so the only honest offer is
            // telling someone where the control is.
            Text(
                text = stringResource(R.string.tutorial_tile_manual),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }

        if (CardsQuickAccess.sideKeyIsRemappable) {
            Text(
                text = stringResource(R.string.tutorial_side_key),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            OutlinedButton(
                onClick = { CardsQuickAccess.openSettings(context) },
                modifier = Modifier.height(44.dp),
            ) {
                Text(stringResource(R.string.tutorial_side_key_open))
            }
        }
    }
}
