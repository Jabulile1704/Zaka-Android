package com.jabulile.zaka.ui.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.jabulile.zaka.R
import com.jabulile.zaka.core.BarcodeSymbology
import com.jabulile.zaka.core.CardTint
import com.jabulile.zaka.core.CodeGenerator
import com.jabulile.zaka.ui.components.CodeImage
import com.jabulile.zaka.ui.components.ZakaIcons
import com.jabulile.zaka.ui.theme.hexColor

/**
 * Add or edit a card. Same form, two modes.
 *
 * The barcode type follows the number as it is typed — thirteen valid digits
 * read as EAN-13, anything else as Code 128 — until the user picks one, at
 * which point it stops moving under them.
 */
@Composable
fun CardFormScreen(
    state: CardFormUiState,
    onName: (String) -> Unit,
    onNumber: (String) -> Unit,
    onSymbology: (BarcodeSymbology) -> Unit,
    onTint: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    onScan: (() -> Unit)? = null,
) {
    var confirmingDelete by rememberSaveable { mutableStateOf(false) }
    if (confirmingDelete) {
        ConfirmCardDelete(
            name = state.name,
            onConfirm = {
                confirmingDelete = false
                onDelete()
            },
            onDismiss = { confirmingDelete = false },
        )
    }

    val preview = remember(state.number, state.symbology) {
        CodeGenerator.of(state.number, state.symbology)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // The card as it will look at the till, updating as the form fills.
        LivePreview(
            name = state.name,
            number = state.number,
            tintHex = state.tintHex,
            preview = preview,
        )
        Text(
            text = stringResource(R.string.card_preview_caption),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )

        if (onScan != null) {
            Button(
                onClick = onScan,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(18.dp),
            ) {
                Icon(
                    imageVector = ZakaIcons.Scan,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.size(10.dp))
                Text(stringResource(R.string.card_scan_card), fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }

        Text(
            text = stringResource(R.string.card_popular_stores),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { heading() },
        )
        StorePicker(chosen = state.name, onPick = onName)

        OutlinedTextField(
            value = state.name,
            onValueChange = onName,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.card_name)) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
        )

        OutlinedTextField(
            value = state.number,
            onValueChange = onNumber,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.card_number)) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            isError = state.number.isNotEmpty() && !state.drawable,
            supportingText = {
                Text(
                    if (state.number.isEmpty()) {
                        stringResource(R.string.card_number_hint)
                    } else if (!state.drawable) {
                        stringResource(R.string.card_number_undrawable, state.symbology.label)
                    } else {
                        state.symbology.hint
                    },
                )
            },
        )

        Text(
            text = stringResource(R.string.card_type),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { heading() },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BarcodeSymbology.entries.forEach { candidate ->
                FilterChip(
                    selected = state.symbology == candidate,
                    onClick = { onSymbology(candidate) },
                    label = { Text(candidate.label) },
                    enabled = candidate.accepts(state.number),
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Text(
            text = stringResource(R.string.card_colour),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { heading() },
        )
        TintPicker(chosen = state.tintHex, onTint = onTint)

        Button(
            onClick = onSave,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(18.dp),
            enabled = state.canSave,
        ) {
            Text(
                stringResource(if (state.editing) R.string.form_update else R.string.card_save),
            )
        }

        TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.form_cancel))
        }

        if (state.editing) {
            TextButton(onClick = { confirmingDelete = true }, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.card_delete_action),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TintPicker(
    chosen: String,
    onTint: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Wraps onto more lines, since the palette no longer fits on one.
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CardTint.palette.forEach { hex ->
            val selected = hex == chosen
            val label = stringResource(R.string.card_colour_swatch, hex)
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(hex.hexColor(), CircleShape)
                    // A hairline on every swatch, so white and black stay
                    // visible against light and dark backgrounds.
                    .border(
                        width = if (selected) 3.dp else 1.dp,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        shape = CircleShape,
                    )
                    .clickable { onTint(hex) }
                    .semantics {
                        contentDescription = label
                        this.selected = selected
                    },
            )
        }
    }
}

/** Shops people in South Africa most often carry a card for; a tap fills the name. */
private val PopularStores = listOf("Clicks", "Dis-Chem", "Checkers", "Pick n Pay", "Woolworths", "Shoprite")

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StorePicker(chosen: String, onPick: (String) -> Unit, modifier: Modifier = Modifier) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        PopularStores.forEach { store ->
            FilterChip(
                selected = chosen.trim().equals(store, ignoreCase = true),
                onClick = { onPick(store) },
                label = { Text(store) },
                shape = RoundedCornerShape(18.dp),
            )
        }
    }
}

/**
 * A full-size card in the chosen colour, with the name and the code drawn the
 * way the till will see them. Before there is a number it says what goes there.
 */
@Composable
private fun LivePreview(
    name: String,
    number: String,
    tintHex: String,
    preview: com.jabulile.zaka.core.CodeMatrix?,
    modifier: Modifier = Modifier,
) {
    val tint = tintHex.hexColor()
    val ink = if (tint.luminance() > 0.45f) Color(0xFF3F2E00) else Color.White
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp)
            .shadow(14.dp, shape, clip = false)
            .clip(shape)
            .background(Brush.linearGradient(listOf(tint, Color(tint.red * 0.55f, tint.green * 0.55f, tint.blue * 0.55f))))
            .border(1.dp, Color.White.copy(alpha = 0.45f), shape)
            .padding(18.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = name.ifBlank { stringResource(R.string.card_preview_placeholder_name) },
                color = ink,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.card_preview_badge),
                color = ink.copy(alpha = 0.75f),
                style = MaterialTheme.typography.labelMedium,
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        if (preview != null) {
            // The same white panel as the Cards list: the code, then the number.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .padding(bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                CodeImage(
                    code = preview,
                    description = stringResource(R.string.card_preview_description),
                    // A square QR code at full width would burst out of the card.
                    modifier = if (preview is com.jabulile.zaka.core.CodeMatrix.Linear) {
                        Modifier.fillMaxWidth()
                    } else {
                        Modifier.width(96.dp)
                    },
                    barHeight = 44.dp,
                )
                Text(
                    text = number.trim(),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.sp,
                    color = Color(0xFF1D1B16),
                    maxLines = 1,
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.22f))
                    .border(1.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.card_preview_placeholder_code),
                    color = ink,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}
