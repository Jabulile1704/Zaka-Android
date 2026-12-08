package com.jabulile.zaka.ui.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.jabulile.zaka.ui.components.ZakaIcons
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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

    // Glass that reads on any card colour: a white wash on dark cards, a
    // faint dark wash on light ones, each with a hairline of the same.
    val glass = if (light) Color.Black.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.22f)
    val glassLine = if (light) Color.Black.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.4f)

    Column(
        modifier = modifier
            .fillMaxSize()
            // Colour first, then the inset padding: the wash reaches the very
            // edges of the screen while the content stays out of the status
            // and navigation bars.
            .background(wash)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            // On a tablet the colour still fills the screen, but the code and
            // its controls stay phone-width in the middle: a barcode stretched
            // across a tablet is harder for a till scanner, not easier.
            .wrapContentWidth(Alignment.CenterHorizontally)
            .widthIn(max = 600.dp)
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlassCircle(
                icon = ZakaIcons.Previous,
                label = stringResource(R.string.card_done),
                glass = glass,
                line = glassLine,
                ink = ink,
                onClick = onClose,
            )
            Spacer(modifier = Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassCircle(
                    icon = Icons.Outlined.Edit,
                    label = stringResource(R.string.card_edit_short),
                    glass = glass,
                    line = glassLine,
                    ink = ink,
                    onClick = onEdit,
                )
                GlassCircle(
                    icon = Icons.Outlined.Delete,
                    label = stringResource(R.string.card_delete_short),
                    glass = glass,
                    line = glassLine,
                    ink = ink,
                    onClick = { confirmingDelete = true },
                )
            }
        }

        Column {
            Text(
                text = card.name,
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                color = ink,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.card_hold_up),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = ink.copy(alpha = 0.85f),
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        if (code == null) {
            Text(
                text = stringResource(R.string.card_cannot_draw),
                style = MaterialTheme.typography.bodyMedium,
                color = ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            // White, and opaque, whatever the theme: a scanner reads contrast,
            // and a dark-mode barcode on a coloured ground does not scan.
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(24.dp, RoundedCornerShape(28.dp)),
                shape = RoundedCornerShape(28.dp),
                color = Color.White,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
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
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.sp,
                        color = Color(0xFF1D1B16),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        if (offered.size > 1) {
            GlassToggle(
                options = offered,
                selected = mode,
                onSelect = { mode = it },
                glass = glass,
                line = glassLine,
                ink = ink,
                chosenInk = if (light) Color(0xFF1D1B16) else tint.deeper(),
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        // Said out loud, because the screen going bright by itself is
        // otherwise alarming.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.LightMode,
                contentDescription = null,
                tint = ink.copy(alpha = 0.85f),
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = stringResource(R.string.card_brightness_boosted),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = ink.copy(alpha = 0.85f),
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}

private fun Color.deeper(): Color = Color(red * 0.55f, green * 0.55f, blue * 0.55f, 1f)

/** A round glass button with an icon, 48dp, as the design draws Back and Edit. */
@Composable
private fun GlassCircle(
    icon: ImageVector,
    label: String,
    glass: Color,
    line: Color,
    ink: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(glass)
            .border(1.dp, line, CircleShape)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = ink, modifier = Modifier.size(22.dp))
    }
}

/**
 * Barcode or QR code, as one glass bar with a white pill sliding under the
 * chosen side.
 */
@Composable
private fun GlassToggle(
    options: List<CardDisplayMode>,
    selected: CardDisplayMode,
    onSelect: (CardDisplayMode) -> Unit,
    glass: Color,
    line: Color,
    ink: Color,
    chosenInk: Color,
) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(glass)
            .border(1.dp, line, shape)
            .padding(6.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        options.forEach { option ->
            val on = option == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (on) Color.White else Color.Transparent)
                    .selectable(selected = on, role = Role.RadioButton) { onSelect(option) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = option.label,
                    fontSize = 15.sp,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (on) chosenInk else ink,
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
