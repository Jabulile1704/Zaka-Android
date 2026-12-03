package com.jabulile.zaka.ui.cards

import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.remember
import com.jabulile.zaka.core.CodeGenerator
import com.jabulile.zaka.core.CodeMatrix
import com.jabulile.zaka.ui.components.CodeImage
import com.jabulile.zaka.ui.components.GlassCircleButton
import com.jabulile.zaka.ui.components.ScreenHeader
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import com.jabulile.zaka.ui.components.glass
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jabulile.zaka.R
import com.jabulile.zaka.core.LoyaltyCard
import com.jabulile.zaka.ui.components.ZakaIcons
import com.jabulile.zaka.ui.theme.hexColor

/**
 * The cards, newest first. Tap one to hold it up at a till; tap the row at the
 * end to add another.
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
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "title") {
            ScreenHeader(eyebrow = "", title = stringResource(R.string.cards_title)) {
                GlassCircleButton(
                    icon = ZakaIcons.Add,
                    contentDescription = stringResource(R.string.card_add),
                    onClick = onAdd,
                )
            }
        }

        if (state.loaded && state.cards.isEmpty()) {
            item(key = "empty") { EmptyCards(modifier = Modifier.padding(horizontal = 16.dp)) }
            item(key = "add") { AddCardRow(onAdd = onAdd, modifier = Modifier.padding(horizontal = 16.dp)) }
        }

        if (state.cards.isNotEmpty()) {
            item(key = "wallet") {
                Wallet(
                    cards = state.cards,
                    onShow = onShow,
                    onEdit = onEdit,
                    onDelete = onDelete,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            item(key = "tip") { BrightnessTip(modifier = Modifier.padding(horizontal = 16.dp)) }
            item(key = "export") {
                ExportCardsRow(onExport = onExport, modifier = Modifier.padding(horizontal = 16.dp))
            }
        }
    }
}

/**
 * The cards stacked like a wallet: each one tucked behind the next with only
 * its name showing, and the front card in full with its barcode.
 */
@Composable
private fun Wallet(
    cards: List<LoyaltyCard>,
    onShow: (Long) -> Unit,
    onEdit: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val peek = 72.dp
    val front = 220.dp
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(peek * (cards.size - 1) + front),
    ) {
        cards.forEachIndexed { index, card ->
            val isFront = index == cards.lastIndex
            CardTile(
                card = card,
                onShow = { onShow(card.id) },
                onEdit = { onEdit(card.id) },
                onDelete = { onDelete(card.id) },
                showCode = isFront,
                modifier = Modifier
                    .offset(y = peek * index)
                    .height(if (isFront) front else 200.dp),
            )
        }
    }
}

@Composable
private fun BrightnessTip(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .glass(shape = RoundedCornerShape(22.dp), elevation = 4.dp)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = ZakaIcons.Brightness,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = stringResource(R.string.cards_brightness_tip),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ExportCardsRow(onExport: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onExport)
            .padding(horizontal = 4.dp, vertical = 16.dp),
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
private fun CardTile(
    card: LoyaltyCard,
    onShow: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    showCode: Boolean = false,
) {
    val editLabel = stringResource(R.string.card_edit_action)
    val deleteLabel = stringResource(R.string.card_delete_action)

    // Drawn as the card itself: its colour as a glossy gradient, its name
    // large, the way it looks when you pull it out of a wallet.
    val tint = card.tintHex.hexColor()
    val ink = if (tint.luminance() > .5f) Color(0xFF1D1B16) else Color.White
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(14.dp, shape, ambientColor = tint, spotColor = tint)
            .clip(shape)
            .background(Brush.linearGradient(listOf(tint, lerp(tint, Color.Black, .3f))))
            .background(
                Brush.verticalGradient(listOf(Color.White.copy(alpha = .22f), Color.Transparent)),
            )
            .border(1.dp, Color.White.copy(alpha = .4f), shape)
            .clickable(
                onClickLabel = stringResource(R.string.card_show_action),
                onClick = onShow,
            )
            // Editing and deleting are a long-press menu elsewhere; here they
            // are explicit actions, so neither needs a gesture to reach.
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction(editLabel) { onEdit(); true },
                    CustomAccessibilityAction(deleteLabel) { onDelete(); true },
                )
            }
            .padding(20.dp),
    ) {
        Column(modifier = Modifier.align(Alignment.TopStart)) {
            Text(
                text = card.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = ink,
            )
            Text(
                text = if (card.lastFour.isEmpty()) {
                    card.symbology.label
                } else {
                    stringResource(R.string.card_last_four, card.lastFour)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = ink.copy(alpha = .9f),
            )
        }
        if (showCode) {
            Text(
                text = stringResource(R.string.card_tap_to_show),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = ink,
                modifier = Modifier.align(Alignment.TopEnd),
            )
            val code = remember(card.number, card.symbology) {
                CodeGenerator.of(card.number, card.symbology)
            }
            if (code is CodeMatrix.Linear) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color.White.copy(alpha = .92f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CodeImage(
                        code = code,
                        description = "",
                        barHeight = 44.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        } else {
            Icon(
                imageVector = ZakaIcons.Next,
                contentDescription = null,
                tint = ink,
                modifier = Modifier.align(Alignment.TopEnd),
            )
        }
    }
}

@Composable
private fun AddCardRow(onAdd: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .glass(shape = RoundedCornerShape(26.dp), elevation = 4.dp)
            .clickable(onClick = onAdd),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = ZakaIcons.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = stringResource(R.string.card_add),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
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
