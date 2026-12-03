package com.jabulile.zaka.ui.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jabulile.zaka.R
import com.jabulile.zaka.core.CardDisplayMode
import com.jabulile.zaka.core.CodeGenerator
import com.jabulile.zaka.core.CodeMatrix
import com.jabulile.zaka.core.LoyaltyCard
import com.jabulile.zaka.ui.components.CodeImage
import com.jabulile.zaka.ui.components.GlassIconButton
import com.jabulile.zaka.ui.components.LineIcons
import com.jabulile.zaka.ui.components.ScreenHeader
import com.jabulile.zaka.ui.components.ZakaIcons
import com.jabulile.zaka.ui.theme.GlassSurface
import com.jabulile.zaka.ui.theme.hexColor

/** How far each card in the wallet sits below the one behind it. */
private val Peek = 70.dp

/** A card behind the front one. Only its top [Peek] shows. */
private val BackCardHeight = 200.dp

/** The front card, tall enough to carry its barcode. */
private val FrontCardHeight = 220.dp

/**
 * The cards as a wallet, as the design draws them: stacked, each tucked under
 * the next with its name showing, and the newest at the front with its
 * barcode already on it.
 *
 * Tapping any card still opens it full screen and bright, which is what is
 * held up at a till; the barcode on the front card is there to recognise it
 * by, not to scan.
 */
@Composable
fun CardsScreen(
    state: CardsUiState,
    onShow: (Long) -> Unit,
    onEdit: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
    onExport: () -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        ScreenHeader(title = stringResource(R.string.tab_cards)) {
            GlassIconButton(
                icon = LineIcons.Plus,
                contentDescription = stringResource(R.string.card_add),
                onClick = onAdd,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (state.loaded && state.cards.isEmpty()) {
                EmptyCards()
            } else if (state.cards.isNotEmpty()) {
                Wallet(
                    cards = state.cards,
                    onShow = onShow,
                    onEdit = onEdit,
                    onDelete = onDelete,
                )
                BrightnessNote()
                ExportCardsRow(onExport = onExport)
            }
        }
    }
}

@Composable
private fun Wallet(
    cards: List<LoyaltyCard>,
    onShow: (Long) -> Unit,
    onEdit: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Drawn oldest first so the newest, drawn last, lands on top at the front.
    val drawn = cards.asReversed()
    val height = Peek * (drawn.size - 1) + FrontCardHeight
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
    ) {
        drawn.forEachIndexed { index, card ->
            val front = index == drawn.lastIndex
            WalletCard(
                card = card,
                front = front,
                onShow = { onShow(card.id) },
                onEdit = { onEdit(card.id) },
                onDelete = { onDelete(card.id) },
                modifier = Modifier
                    .offset(y = Peek * index)
                    .fillMaxWidth()
                    .height(if (front) FrontCardHeight else BackCardHeight),
            )
        }
    }
}

@Composable
private fun WalletCard(
    card: LoyaltyCard,
    front: Boolean,
    onShow: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val editLabel = stringResource(R.string.card_edit_action)
    val deleteLabel = stringResource(R.string.card_delete_action)
    val tint = card.tintHex.hexColor()
    // Light brand colours — the design's gold — get dark type, as the design
    // sets it; everything else gets white. Decided by the colour itself,
    // because these are colours a user picked.
    val ink = if (tint.luminance() > 0.45f) Color(0xFF3F2E00) else Color.White
    val shape = RoundedCornerShape(26.dp)

    Box(
        modifier = modifier
            .shadow(elevation = 16.dp, shape = shape, clip = false)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    // Opaque, though the design's are faintly translucent:
                    // its cards blur what is behind them, and without that
                    // blur the edge of the card behind showed through sharp.
                    listOf(tint, tint.darker()),
                ),
            )
            .border(1.dp, Color.White.copy(alpha = 0.45f), shape)
            .clickable(
                onClickLabel = stringResource(R.string.card_show_action),
                onClick = onShow,
            )
            // Editing and deleting are explicit actions rather than gestures,
            // so neither needs anything but a screen reader to reach.
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction(editLabel) { onEdit(); true },
                    CustomAccessibilityAction(deleteLabel) { onDelete(); true },
                )
            }
            .padding(20.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = card.name,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = ink,
                    maxLines = 1,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (front) {
                    Text(
                        text = stringResource(R.string.card_tap_to_show),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = ink,
                    )
                }
            }
            if (!front) {
                Text(
                    text = card.subtitle(),
                    fontSize = 13.sp,
                    color = ink.copy(alpha = 0.9f),
                    modifier = Modifier.padding(top = 2.dp),
                )
            } else {
                Box(modifier = Modifier.weight(1f))
                FrontCode(card = card)
            }
        }
    }
}

/** The front card's barcode, on white, with its number under it. */
@Composable
private fun FrontCode(card: LoyaltyCard) {
    val code = remember(card.number, card.symbology) {
        val mode = CardDisplayMode.initial(card.number, card.symbology)
        CodeGenerator.of(card.number, mode.symbology(card.number, card.symbology))
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            // Opaque white, the same white the barcode is drawn on, so the
            // two read as one panel rather than a box inside a box.
            .background(Color.White)
            .padding(bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (code != null) {
            CodeImage(
                code = code,
                description = stringResource(
                    R.string.card_code_description,
                    card.symbology.label,
                    card.name,
                ),
                modifier = if (code is CodeMatrix.Linear) {
                    Modifier.fillMaxWidth()
                } else {
                    Modifier.width(72.dp)
                },
                barHeight = 40.dp,
            )
        }
        Text(
            text = card.number,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 2.sp,
            color = Color(0xFF1D1B16),
            maxLines = 1,
        )
    }
}

@Composable
private fun LoyaltyCard.subtitle(): String =
    if (lastFour.isEmpty()) symbology.label else stringResource(R.string.card_last_four, lastFour)

private fun Color.darker(): Color = Color(red * 0.45f, green * 0.45f, blue * 0.45f, 1f)

/** The design's reassurance that the screen brightens by itself. */
@Composable
private fun BrightnessNote(modifier: Modifier = Modifier) {
    GlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = LineIcons.Brightness,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = stringResource(R.string.cards_brightness_note),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ExportCardsRow(onExport: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onExport)
            .padding(horizontal = 4.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = ZakaIcons.Export,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = stringResource(R.string.export_cards),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun EmptyCards(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.cards_empty_title),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.cards_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
