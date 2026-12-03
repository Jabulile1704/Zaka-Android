package com.jabulile.zaka.ui.cards

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.sp
import com.jabulile.zaka.ui.components.GlassCircleButton
import com.jabulile.zaka.ui.components.ZakaIcons
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import com.jabulile.zaka.ui.components.glass
import com.jabulile.zaka.ui.theme.hexColor
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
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
    modifier: Modifier = Modifier,
    onEdit: (() -> Unit)? = null,
) {
    KeepScreenBrightFor()

    val offered = remember(card.number, card.symbology) {
        CardDisplayMode.available(card.number, card.symbology)
    }
    var mode by rememberSaveable(card.id) {
        mutableStateOf(CardDisplayMode.initial(card.number, card.symbology))
    }

    val symbology = mode.symbology(card.number, card.symbology)
    val code = remember(card.number, symbology) { CodeGenerator.of(card.number, symbology) }

    // The card's own colour fills the screen, so the right card is obvious
    // at a glance from across the counter. The code itself stays on white.
    val tint = card.tintHex.hexColor()
    val ink = if (tint.luminance() > .5f) Color(0xFF1D1B16) else Color.White
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(lerp(tint, Color.White, .15f), lerp(tint, Color.Black, .35f)),
                ),
            )
            .systemBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            GlassCircleButton(
                icon = ZakaIcons.Back,
                contentDescription = stringResource(R.string.card_done),
                onClick = onClose,
            )
            if (onEdit != null) {
                GlassCircleButton(
                    icon = ZakaIcons.Edit,
                    contentDescription = stringResource(R.string.card_edit_action),
                    onClick = onEdit,
                )
            }
        }

        Column {
            Text(
                text = card.name,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                color = ink,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.card_hold_up),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = ink.copy(alpha = .85f),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(28.dp, RoundedCornerShape(28.dp))
                .background(Color.White, RoundedCornerShape(28.dp))
                .padding(horizontal = 16.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (code == null) {
                Text(
                    text = stringResource(R.string.card_cannot_draw),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
            } else {
                CodeImage(
                    code = code,
                    description = stringResource(
                        R.string.card_code_description,
                        symbology.label,
                        card.name,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            // The number in text, for when the scanner gives up and the
            // cashier types it in.
            Text(
                text = card.number,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.sp,
                color = Color(0xFF1D1B16),
                textAlign = TextAlign.Center,
            )
        }

        if (offered.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.Black.copy(alpha = .22f))
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                offered.forEach { candidate ->
                    val chosen = mode == candidate
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (chosen) Color.White else Color.Transparent)
                            .selectable(
                                selected = chosen,
                                onClick = { mode = candidate },
                                role = Role.Tab,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = candidate.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (chosen) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (chosen) Color(0xFF5C4300) else Color.White,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = ZakaIcons.Brightness,
                contentDescription = null,
                tint = ink.copy(alpha = .85f),
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = stringResource(R.string.card_brightness_boosted),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = ink.copy(alpha = .85f),
            )
        }
    }
}
