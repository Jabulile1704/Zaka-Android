package com.jabulile.zaka.ui.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jabulile.zaka.R
import com.jabulile.zaka.core.CodeGenerator
import com.jabulile.zaka.ui.theme.Inter
import com.jabulile.zaka.ui.theme.hexColor

/**
 * Add or edit a card: design "A · Live card first".
 *
 * The card sits at the top exactly as the till will see it and changes as the
 * form fills. Scanning comes first; a popular store is one tap; the name and
 * number are two rows on a glass panel; six colours; save.
 *
 * There is no barcode-type choice on screen. A scan says what it read, and a
 * typed number is drawn as whatever it looks like (thirteen valid digits as
 * EAN-13, anything else as Code 128), which is what the type chips always
 * defaulted to. A saved card keeps the type it was saved with.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CardFormScreen(
    state: CardFormUiState,
    onName: (String) -> Unit,
    onNumber: (String) -> Unit,
    onTint: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    onScan: (() -> Unit)? = null,
) {
    val colors = addCardColors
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

    val code = remember(state.number, state.symbology) {
        CodeGenerator.of(state.number, state.symbology)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.page),
    ) {
        // The warm glow behind the top-left corner: a 340 circle at -80,-80,
        // blurred 90 at 70%. A radial fade draws the same thing on every
        // Android version, where a blur needs Android 12.
        Box(
            modifier = Modifier
                .offset(x = (-170).dp, y = (-170).dp)
                .size(520.dp)
                .background(
                    // A 170 disc blurred 90 (sigma 45): full strength to
                    // about 120 out, half at its edge, gone by 260.
                    Brush.radialGradient(
                        0f to colors.orb.copy(alpha = 0.62f),
                        0.45f to colors.orb.copy(alpha = 0.56f),
                        0.65f to colors.orb.copy(alpha = 0.3f),
                        0.85f to colors.orb.copy(alpha = 0.07f),
                        1f to Color.Transparent,
                    ),
                ),
        )

        val screen = maxHeight
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = screen)
                    // The design puts the header 54 from the top of the
                    // screen; a taller status bar pushes it down.
                    .padding(top = maxOf(statusTop + 10.dp, 54.dp))
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            ) {
                Header(
                    title = stringResource(if (state.editing) R.string.card_edit else R.string.card_new),
                    onClose = onCancel,
                )

                CardFace(
                    name = state.name,
                    number = state.number,
                    tintHex = state.tintHex,
                    code = code,
                    height = 210.dp,
                    modifier = Modifier.padding(top = 20.dp),
                )
                Text(
                    text = stringResource(R.string.card_preview_caption),
                    color = colors.muted,
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                )

                if (onScan != null) {
                    ScanButton(onClick = onScan, modifier = Modifier.padding(top = 18.dp))
                }

                Text(
                    text = stringResource(R.string.card_popular_stores),
                    color = colors.muted,
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .padding(top = 18.dp, bottom = 8.dp)
                        .semantics { heading() },
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    PopularStores.forEach { store ->
                        StoreChip(
                            label = store,
                            chosen = state.name.isStore(store),
                            onClick = { onName(store) },
                        )
                    }
                }

                FieldsPanel(
                    name = state.name,
                    number = state.number,
                    onName = onName,
                    onNumber = onNumber,
                    modifier = Modifier.padding(top = 16.dp),
                )
                if (state.number.isNotBlank() && !state.drawable) {
                    Text(
                        text = stringResource(R.string.card_number_undrawable, state.symbology.label),
                        color = colors.bad,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 8.dp, start = 4.dp),
                    )
                }

                Swatches(
                    chosen = state.tintHex,
                    onTint = onTint,
                    modifier = Modifier.padding(top = 16.dp),
                )

                // margin-top: auto. The save button sits at the foot of the
                // screen, and simply follows the rest when there is no room.
                Spacer(modifier = Modifier.weight(1f).heightIn(min = 24.dp))

                SaveButton(
                    label = stringResource(if (state.editing) R.string.form_update else R.string.card_save),
                    enabled = state.canSave,
                    onClick = onSave,
                )

                if (state.editing) {
                    Text(
                        text = stringResource(R.string.card_delete_action),
                        color = colors.bad,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(role = Role.Button) { confirmingDelete = true }
                            .padding(vertical = 12.dp),
                    )
                }
            }
        }
    }
}

/** Close on the left, the title in the middle, an empty 40 on the right to keep it centred. */
@Composable
private fun Header(title: String, onClose: () -> Unit) {
    val colors = addCardColors
    val closeLabel = stringResource(R.string.form_close)
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(colors.closeFill)
                .clickable(role = Role.Button, onClickLabel = closeLabel, onClick = onClose)
                .semantics { contentDescription = closeLabel },
            contentAlignment = Alignment.Center,
        ) {
            Icon(AddCardIcons.Close, contentDescription = null, tint = colors.ink, modifier = Modifier.size(18.dp))
        }
        Text(
            text = title,
            color = colors.ink,
            fontSize = 17.sp,
            lineHeight = 21.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        Spacer(modifier = Modifier.width(40.dp))
    }
}

@Composable
private fun ScanButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = addCardColors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(colors.brassButton)
            .clickable(role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(AddCardIcons.Camera, contentDescription = null, tint = colors.onBrassButton, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = stringResource(R.string.card_scan_card),
            color = colors.onBrassButton,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

/**
 * "Card name" and "Number" as two rows on frosted glass, the value typed in
 * on the right. The number is set in a monospace face, as on the card.
 */
@Composable
private fun FieldsPanel(
    name: String,
    number: String,
    onName: (String) -> Unit,
    onNumber: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = addCardColors
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            // box-shadow: 0 8px 24px rgba(60,40,0,.08)
            .dropShadow(shape, Shadow(radius = 24.dp, color = Color(0xFF3C2800), offset = DpOffset(0.dp, 8.dp), alpha = 0.08f))
            .clip(shape)
            .background(colors.panel)
            .border(1.dp, colors.panelBorder, shape),
    ) {
        FieldRow(
            label = stringResource(R.string.card_name),
            value = name,
            onValue = onName,
            placeholder = stringResource(R.string.card_name_placeholder),
            keyboard = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next,
            ),
        )
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.divider))
        FieldRow(
            label = stringResource(R.string.card_number_label),
            value = number,
            onValue = onNumber,
            placeholder = stringResource(R.string.card_number_placeholder),
            monospace = true,
            keyboard = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Done),
        )
    }
}

@Composable
private fun FieldRow(
    label: String,
    value: String,
    onValue: (String) -> Unit,
    placeholder: String,
    keyboard: KeyboardOptions,
    monospace: Boolean = false,
) {
    val colors = addCardColors
    val style = TextStyle(
        fontFamily = if (monospace) FontFamily.Monospace else Inter,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Medium,
        color = colors.muted,
        textAlign = TextAlign.End,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = colors.ink,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
        )
        BasicTextField(
            value = value,
            onValueChange = onValue,
            singleLine = true,
            textStyle = style,
            keyboardOptions = keyboard,
            cursorBrush = SolidColor(colors.brass),
            modifier = Modifier
                .weight(1f)
                .padding(start = 16.dp)
                .semantics { contentDescription = label },
            decorationBox = { field ->
                Box(contentAlignment = Alignment.CenterEnd) {
                    if (value.isEmpty()) {
                        Text(text = placeholder, style = style.copy(color = colors.muted.copy(alpha = 0.55f)))
                    }
                    field()
                }
            },
        )
    }
}

/**
 * The design's six colours, centred. The chosen one gets a white ring inside,
 * a brass ring outside, and a tick. A card saved in one of the older colours
 * keeps it, shown as a seventh swatch, so editing never changes it silently.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Swatches(chosen: String, onTint: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = addCardColors
    val tints = buildList {
        addAll(FeaturedTints.map { it.first })
        if (none { it.equals(chosen, ignoreCase = true) }) add(chosen)
    }
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        // 36 swatches 10 apart: each sits in a 40 box (room for the outer
        // ring), so the gap between boxes is 6. Nine no longer fit across a
        // phone, so they sit in centred rows of five.
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        maxItemsInEachRow = 5,
    ) {
        tints.forEach { hex ->
            val selected = hex.equals(chosen, ignoreCase = true)
            val label = stringResource(R.string.card_colour_swatch, hex)
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .then(if (selected) Modifier.border(2.dp, colors.brass, CircleShape) else Modifier)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .cssGradient135(hex.hexColor(), gradientEnd(hex), 18.dp)
                    .then(if (selected) Modifier.border(3.dp, Color.White, CircleShape) else Modifier)
                    .clickable(role = Role.RadioButton) { onTint(hex) }
                    .semantics {
                        contentDescription = label
                        this.selected = selected
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(AddCardIcons.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

/** An outline in brass, as drawn: the scan button above is the loud one. */
@Composable
private fun SaveButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    val colors = addCardColors
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(shape)
            .border(1.5.dp, colors.brass, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, color = colors.brass, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

/** "Dis-Chem" and "Dis-Chem Benefit" are both the Dis-Chem chip; "Clicksy" is not Clicks. */
internal fun String.isStore(store: String): Boolean {
    val name = trim()
    if (!name.startsWith(store, ignoreCase = true)) return false
    return name.length == store.length || !name[store.length].isLetterOrDigit()
}
