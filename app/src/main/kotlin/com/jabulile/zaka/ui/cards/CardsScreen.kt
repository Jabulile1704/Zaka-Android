package com.jabulile.zaka.ui.cards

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jabulile.zaka.R
import com.jabulile.zaka.core.LoyaltyCard
import com.jabulile.zaka.ui.components.ZakaIcons
import com.jabulile.zaka.ui.theme.GlassLevel
import com.jabulile.zaka.ui.theme.GlassSurface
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
        // Negative spacing: the cards overlap like cards in a wallet, each one
        // tucked a little under the one below it. The visible strip of each is
        // its name and number, which is all you need to pick one out.
        verticalArrangement = Arrangement.spacedBy((-18).dp),
    ) {
        if (state.loaded && state.cards.isEmpty()) {
            item { EmptyCards() }
        }

        items(items = state.cards, key = { it.id }) { card ->
            CardTile(
                card = card,
                onShow = { onShow(card.id) },
                onEdit = { onEdit(card.id) },
                onDelete = { onDelete(card.id) },
            )
        }

        item {
            // Spaced back out: the overlap is for the cards themselves, not
            // for the rows under them.
            Column(modifier = Modifier.padding(top = 26.dp)) {
                AddCardRow(onAdd = onAdd)
                if (state.cards.isNotEmpty()) {
                    ExportCardsRow(onExport = onExport)
                }
            }
        }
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
) {
    val editLabel = stringResource(R.string.card_edit_action)
    val deleteLabel = stringResource(R.string.card_delete_action)

    val tint = card.tintHex.hexColor()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(112.dp)
            .shadow(
                elevation = 14.dp,
                shape = RoundedCornerShape(24.dp),
                clip = false,
                ambientColor = tint,
                spotColor = tint,
            )
            .clip(RoundedCornerShape(24.dp))
            .background(
                // Its own colour into a darker shade of itself, which is what
                // makes a flat rectangle read as a physical card. Darkened by
                // multiplying the channels rather than blending towards a
                // fixed brown, so a blue card stays blue.
                Brush.linearGradient(
                    listOf(
                        tint,
                        Color(
                            red = tint.red * 0.45f,
                            green = tint.green * 0.45f,
                            blue = tint.blue * 0.45f,
                            alpha = 1f,
                        ),
                    ),
                ),
            )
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
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 18.dp),
        ) {
            Text(
                text = card.name,
                style = MaterialTheme.typography.titleLarge,
                // White on the card whatever the tint: these are brand
                // colours a user typed in, so there is no guarantee the
                // theme's onSurface would be readable on one.
                color = Color.White,
            )
            Text(
                text = if (card.lastFour.isEmpty()) {
                    card.symbology.label
                } else {
                    stringResource(R.string.card_last_four, card.lastFour)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.78f),
            )
        }
        Icon(
            imageVector = ZakaIcons.Next,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.7f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 16.dp, top = 22.dp),
        )
    }
}

@Composable
private fun AddCardRow(onAdd: () -> Unit, modifier: Modifier = Modifier) {
    GlassSurface(
        modifier = modifier.fillMaxWidth(),
        level = GlassLevel.Floating,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onAdd)
                .padding(16.dp),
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
