package com.jabulile.zaka.ui.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jabulile.zaka.R
import com.jabulile.zaka.core.CardDisplayMode
import com.jabulile.zaka.core.CodeGenerator
import com.jabulile.zaka.core.LoyaltyCard
import com.jabulile.zaka.ui.components.CodeImage
import com.jabulile.zaka.ui.components.KeepScreenBrightFor
import com.jabulile.zaka.ui.theme.hexColor

/**
 * One card, held up at a counter.
 *
 * Which forms are offered, and which one opens, are [CardDisplayMode]'s
 * decisions — the same tested rules the iOS app uses. A card saved as Code 128
 * is never promoted to EAN-13 because its digits happen to validate, and a
 * number that cannot be drawn as a linear barcode is only offered as a QR.
 */
@Composable
fun CardCodeScreen(
    card: LoyaltyCard,
    onClose: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    KeepScreenBrightFor()
    var confirmingDelete by rememberSaveable(card.id) { mutableStateOf(false) }
    if (confirmingDelete) {
        ConfirmCardDelete(
            name = card.name,
            onConfirm = {
                confirmingDelete = false
                onDelete()
            },
            onDismiss = { confirmingDelete = false },
        )
    }

    val offered = remember(card.number, card.symbology) {
        CardDisplayMode.available(card.number, card.symbology)
    }
    var mode by rememberSaveable(card.id) {
        mutableStateOf(CardDisplayMode.initial(card.number, card.symbology))
    }

    val symbology = mode.symbology(card.number, card.symbology)
    val code = remember(card.number, symbology) { CodeGenerator.of(card.number, symbology) }

    val tint = card.tintHex.hexColor()
    // Light cards (white, yellow) get dark type and a gentler fade, so the
    // type stays readable from the top of the screen to the bottom.
    val light = tint.luminance() > 0.45f
    val ink = if (light) Color(0xFF1D1B16) else Color.White
    val fade = if (light) 0.78f else 0.4f
    // The card's own colour, full bleed. This screen is held up to a stranger
    // at a till, and the brand filling the whole screen is what makes it
    // recognisable across a counter.
    val wash = Brush.linearGradient(
        listOf(
            tint,
            Color(
                red = tint.red * fade,
                green = tint.green * fade,
                blue = tint.blue * fade,
                alpha = 1f,
            ),
        ),
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            // Colour first, then the inset padding: the wash reaches the very
            // edges of the screen while the content stays out of the status
            // and navigation bars.
            .background(wash)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
    ) {
        Text(
            text = card.name,
            style = MaterialTheme.typography.headlineSmall,
            color = ink,
            modifier = Modifier.semantics { heading() },
        )

        if (code == null) {
            Text(
                text = stringResource(R.string.card_cannot_draw),
                style = MaterialTheme.typography.bodyMedium,
                color = ink,
                textAlign = TextAlign.Center,
            )
        } else {
            // White, and opaque, whatever the theme: a scanner reads contrast,
            // and a dark-mode barcode on a coloured ground does not scan.
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CodeImage(
                        code = code,
                        description = stringResource(
                            R.string.card_code_description,
                            symbology.label,
                            card.name,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    // The number in text, for when the scanner gives up and
                    // the cashier types it in.
                    Text(
                        text = card.number,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.Black,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        // Said out loud, because the screen going bright by itself is
        // otherwise alarming.
        Text(
            text = stringResource(R.string.card_brightness_boosted),
            style = MaterialTheme.typography.labelMedium,
            color = ink.copy(alpha = 0.8f),
            textAlign = TextAlign.Center,
        )

        if (offered.size > 1) {
            SingleChoiceSegmentedButtonRow {
                offered.forEachIndexed { index, candidate ->
                    SegmentedButton(
                        selected = mode == candidate,
                        onClick = { mode = candidate },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = offered.size,
                        ),
                        label = { Text(candidate.label) },
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onEdit) {
                Text(text = stringResource(R.string.card_edit_short), color = ink)
            }
            TextButton(onClick = { confirmingDelete = true }) {
                Text(text = stringResource(R.string.card_delete_short), color = ink)
            }
            TextButton(onClick = onClose) {
                Text(
                    text = stringResource(R.string.card_done),
                    color = ink,
                )
            }
        }
    }
}

/** Deleting a card cannot be undone, so it is asked about first. */
@Composable
internal fun ConfirmCardDelete(
    name: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.card_delete_confirm_title, name)) },
        text = { Text(stringResource(R.string.card_delete_confirm_body)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(R.string.card_delete_confirm),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
