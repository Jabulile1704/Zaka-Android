package com.jabulile.zaka.ui.form

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jabulile.zaka.R
import kotlinx.coroutines.launch
import com.jabulile.zaka.ui.components.LocalCustomCategories
import com.jabulile.zaka.ui.components.CustomCategories
import com.jabulile.zaka.data.CustomCategoryRepository
import com.jabulile.zaka.data.CategoryNameProblem
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import com.jabulile.zaka.core.ExpenseCategory
import com.jabulile.zaka.ui.theme.Inter

/** The twelve shown before "Show all": the ones most people log most. */
private val Featured = listOf(
    ExpenseCategory.GROCERIES, ExpenseCategory.TRANSPORT, ExpenseCategory.RENT, ExpenseCategory.UTILITIES,
    ExpenseCategory.AIRTIME, ExpenseCategory.WIFI, ExpenseCategory.EDUCATION, ExpenseCategory.HEALTH,
    ExpenseCategory.TAKEAWAYS, ExpenseCategory.SHOPPING, ExpenseCategory.GYM, ExpenseCategory.OTHERS,
)

private const val COLUMNS = 4

/**
 * Design "2 · Icon grid", light and dark, taken from its artboards.
 * Nothing is coloured but the chosen tile, which takes the brass.
 */
@Immutable
private data class GridColors(
    val page: Color,
    val ink: Color,
    val muted: Color,
    val brass: Color,
    val onBrass: Color,
    val tile: Color,
    val tileLine: Color,
    val chosenFill: Color,
    val shadow: Color,
    val shadowAlpha: Float,
    val buttonShadow: Color,
    val buttonShadowAlpha: Float,
    val roundButton: Color,
    val roundShadowAlpha: Float,
    val orbGold: Color,
    val orbMint: Color,
)

private val LightGrid = GridColors(
    page = Color(0xFFFBF8F3),
    ink = Color(0xFF1D1B16),
    muted = Color(0xFF6B6457),
    brass = Color(0xFF7A5A12),
    onBrass = Color.White,
    tile = Color.White.copy(alpha = 0.72f),
    tileLine = Color.White.copy(alpha = 0.9f),
    chosenFill = Color(0xFF7A5A12).copy(alpha = 0.12f),
    shadow = Color(0xFF3C2800),
    shadowAlpha = 0.06f,
    buttonShadow = Color(0xFF7A5A12),
    buttonShadowAlpha = 0.3f,
    roundButton = Color.White.copy(alpha = 0.75f),
    roundShadowAlpha = 0.1f,
    orbGold = Color(0xFFF3D27F).copy(alpha = 0.75f),
    orbMint = Color(0xFFB4E3CF).copy(alpha = 0.7f),
)

private val DarkGrid = GridColors(
    page = Color(0xFF14120E),
    ink = Color(0xFFF3EEE4),
    muted = Color(0xFFA39C8E),
    brass = Color(0xFFD9A93F),
    onBrass = Color(0xFF14120E),
    tile = Color.White.copy(alpha = 0.06f),
    tileLine = Color.White.copy(alpha = 0.10f),
    chosenFill = Color(0xFFD9A93F).copy(alpha = 0.16f),
    shadow = Color.Black,
    shadowAlpha = 0.25f,
    buttonShadow = Color.Black,
    buttonShadowAlpha = 0.4f,
    roundButton = Color.White.copy(alpha = 0.10f),
    roundShadowAlpha = 0.3f,
    orbGold = Color(0xFFF3D27F).copy(alpha = 0.18f),
    orbMint = Color(0xFFB4E3CF).copy(alpha = 0.14f),
)

private val gridColors: GridColors
    @Composable get() = if (isSystemInDarkTheme()) DarkGrid else LightGrid

/**
 * Up to twelve tiles in a grid of four, then "Show all 18 ›". A category
 * picked from the full list that is not among the twelve takes the last
 * place, so the choice stays visible.
 */
@Composable
internal fun CategoryGrid(
    selected: ExpenseCategory?,
    onChoose: (ExpenseCategory) -> Unit,
    categories: Collection<ExpenseCategory>,
    modifier: Modifier = Modifier,
) {
    val colors = gridColors
    var showingAll by rememberSaveable { mutableStateOf(false) }
    val available = categories.toSet()
    val shown = remember(selected, available) {
        val base = Featured.filter { it in available }
        val rest = ExpenseCategory.entries.filter { it in available && it !in base }
        val picked = (base + rest).take(12)
        if (selected != null && selected in available && selected !in picked) picked.dropLast(1) + selected else picked
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Overline(stringResource(R.string.form_category))
        TileGrid(shown, selected, onChoose, labelSize = 11.5.sp)
        // Always there, even when every category already fits: the full
        // page is also where a new category of your own is made.
        run {
            Text(
                text = stringResource(R.string.form_show_all_categories, available.size),
                color = colors.muted,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 2.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button) { showingAll = true }
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }
    }

    if (showingAll) {
        AllCategories(
            selected = selected,
            available = available,
            onDone = { chosen ->
                if (chosen != null) onChoose(chosen)
                showingAll = false
            },
            // The form's own choice was deleted: its expenses went to
            // Others, so the form goes there too rather than save to a
            // category that no longer exists.
            onDeleted = { if (it == selected) onChoose(ExpenseCategory.OTHERS) },
        )
    }
}

/** "CATEGORY", "ESSENTIALS": 11, bold, spaced 1.2, muted; 14 above and 6 below. */
@Composable
private fun Overline(text: String) {
    Text(
        text = text.uppercase(),
        color = gridColors.muted,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
        modifier = Modifier
            .padding(start = 2.dp, end = 2.dp, top = 14.dp, bottom = 6.dp)
            .semantics { heading() },
    )
}

@Composable
private fun TileGrid(
    items: List<ExpenseCategory>,
    selected: ExpenseCategory?,
    onChoose: (ExpenseCategory) -> Unit,
    labelSize: TextUnit,
    onLongPress: ((ExpenseCategory) -> Unit)? = null,
    onNew: (() -> Unit)? = null,
) {
    // The "New" tile, when there is one, takes the place after the last
    // category, so it reads as one more in the group.
    val cells: List<ExpenseCategory?> = items + if (onNew != null) listOf(null) else emptyList()
    Column(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        cells.chunked(COLUMNS).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { category ->
                    if (category == null) {
                        NewTile(onClick = { onNew?.invoke() }, labelSize = labelSize, modifier = Modifier.weight(1f))
                    } else {
                        CategoryTile(
                            category = category,
                            chosen = category == selected,
                            onClick = { onChoose(category) },
                            labelSize = labelSize,
                            onLongClick = if (onLongPress != null && category.isCustom) {
                                { onLongPress(category) }
                            } else {
                                null
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                repeat(COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** 12 above, 10 below, corners 14, the line icon at 22, the name at 11.5. */
@Composable
private fun CategoryTile(
    category: ExpenseCategory,
    chosen: Boolean,
    onClick: () -> Unit,
    labelSize: TextUnit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
) {
    val colors = gridColors
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            // box-shadow: 0 6px 18px
            .dropShadow(shape, Shadow(radius = 18.dp, color = colors.shadow, offset = DpOffset(0.dp, 6.dp), alpha = colors.shadowAlpha))
            .clip(shape)
            .background(if (chosen) colors.chosenFill else colors.tile)
            .border(if (chosen) 1.5.dp else 1.dp, if (chosen) colors.brass else colors.tileLine, shape)
            .then(
                if (onLongClick != null) {
                    Modifier
                        .semantics { selected = chosen }
                        .combinedClickable(role = Role.RadioButton, onClick = onClick, onLongClick = onLongClick)
                } else {
                    Modifier.selectable(selected = chosen, role = Role.RadioButton, onClick = onClick)
                },
            )
            .padding(top = 12.dp, bottom = 10.dp, start = 2.dp, end = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = CategoryLineIcons.of(category),
            contentDescription = null,
            tint = if (chosen) colors.brass else colors.muted,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = category.label,
            color = if (chosen) colors.brass else colors.ink,
            fontSize = labelSize,
            lineHeight = 14.sp,
            fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = if (category.isCustom) TextOverflow.Ellipsis else TextOverflow.Visible,
        )
    }
}

/** A tile like the others, with a plus: makes a category of your own. */
@Composable
private fun NewTile(onClick: () -> Unit, labelSize: TextUnit, modifier: Modifier = Modifier) {
    val colors = gridColors
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .border(1.dp, colors.muted.copy(alpha = 0.45f), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(top = 12.dp, bottom = 10.dp, start = 2.dp, end = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(CategoryLineIcons.Plus, contentDescription = null, tint = colors.brass, modifier = Modifier.size(22.dp))
        Text(
            text = stringResource(R.string.category_new),
            color = colors.brass,
            fontSize = labelSize,
            lineHeight = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

/**
 * Every category on its own page, in the three groups, with a search. The
 * choice is only handed back on "Use …", so backing out changes nothing.
 */
@Composable
private fun AllCategories(
    selected: ExpenseCategory?,
    available: Set<ExpenseCategory>,
    onDone: (ExpenseCategory?) -> Unit,
    onDeleted: (ExpenseCategory) -> Unit,
) {
    var picked by rememberSaveable { mutableStateOf(selected) }
    var query by rememberSaveable { mutableStateOf("") }
    var naming by rememberSaveable { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<ExpenseCategory?>(null) }
    val custom = LocalCustomCategories.current
    Dialog(
        onDismissRequest = { onDone(null) },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val colors = gridColors
        val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        Box(modifier = Modifier.fillMaxSize().background(colors.page)) {
            Orbs(colors)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = maxOf(top + 10.dp, 54.dp))
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(start = 18.dp, end = 18.dp, bottom = 22.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RoundButton(label = stringResource(R.string.form_cancel), onClick = { onDone(null) }, colors = colors)
                    Text(
                        text = stringResource(R.string.form_all_categories),
                        color = colors.ink,
                        fontSize = 17.sp,
                        lineHeight = 21.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f).semantics { heading() },
                    )
                    Spacer(Modifier.width(38.dp))
                }
                SearchBox(
                    query = query,
                    onQuery = { query = it },
                    placeholder = stringResource(R.string.form_search_categories, available.size),
                    colors = colors,
                )
                Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    CategoryGroup.entries.forEach { group ->
                        val items = group.categories.filter {
                            it in available && it.label.contains(query.trim(), ignoreCase = true)
                        }
                        if (items.isEmpty()) return@forEach
                        Overline(stringResource(group.title))
                        TileGrid(items, picked, { picked = it }, labelSize = 11.sp)
                    }
                    // Your own, after the eighteen, with the tile that makes another.
                    val yours = available.filter {
                        it.isCustom && it.label.contains(query.trim(), ignoreCase = true)
                    }
                    Overline(stringResource(R.string.form_group_yours))
                    TileGrid(
                        items = yours,
                        selected = picked,
                        onChoose = { picked = it },
                        labelSize = 11.sp,
                        onLongPress = { deleting = it },
                        onNew = { naming = true },
                    )
                    if (yours.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.category_delete_hint),
                            color = colors.muted,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(start = 2.dp, top = 8.dp),
                        )
                    }
                }
                val choice = picked
                Box(
                    modifier = Modifier
                        .padding(top = 14.dp)
                        .fillMaxWidth()
                        .height(54.dp)
                        // box-shadow: 0 10px 24px
                        .dropShadow(CircleShape, Shadow(radius = 24.dp, color = colors.buttonShadow, offset = DpOffset(0.dp, 10.dp), alpha = colors.buttonShadowAlpha))
                        .clip(CircleShape)
                        .background(colors.brass.copy(alpha = if (choice != null) 1f else 0.4f))
                        .clickable(enabled = choice != null, role = Role.Button) { onDone(choice) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (choice != null) stringResource(R.string.form_use_category, choice.label) else stringResource(R.string.form_all_categories),
                        color = colors.onBrass,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        if (naming) {
            NewCategoryDialog(
                add = custom.add,
                onAdded = {
                    picked = it
                    naming = false
                },
                onDismiss = { naming = false },
            )
        }
        deleting?.let { category ->
            DeleteCategoryDialog(
                category = category,
                custom = custom,
                onDeleted = {
                    if (picked == category) picked = null
                    onDeleted(category)
                    deleting = null
                },
                onDismiss = { deleting = null },
            )
        }
    }
}

/** The page's two soft lights: gold top left, mint lower right. */
@Composable
private fun Orbs(colors: GridColors) {
    Box(
        modifier = Modifier
            .offset(x = (-180).dp, y = (-180).dp)
            .size(540.dp)
            .background(Brush.radialGradient(0f to colors.orbGold, 0.4f to colors.orbGold.copy(alpha = colors.orbGold.alpha * 0.9f), 0.65f to colors.orbGold.copy(alpha = colors.orbGold.alpha * 0.45f), 1f to Color.Transparent)),
    )
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomEnd) {
        Box(
            modifier = Modifier
                .offset(x = 210.dp, y = 90.dp)
                .padding(bottom = 120.dp)
                .size(560.dp)
                .background(Brush.radialGradient(0f to colors.orbMint, 0.4f to colors.orbMint.copy(alpha = colors.orbMint.alpha * 0.9f), 0.65f to colors.orbMint.copy(alpha = colors.orbMint.alpha * 0.45f), 1f to Color.Transparent)),
        )
    }
}

@Composable
private fun RoundButton(label: String, onClick: () -> Unit, colors: GridColors) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .dropShadow(CircleShape, Shadow(radius = 12.dp, color = colors.shadow, offset = DpOffset(0.dp, 4.dp), alpha = colors.roundShadowAlpha))
            .clip(CircleShape)
            .background(colors.roundButton)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(CategoryLineIcons.Back, contentDescription = null, tint = colors.ink, modifier = Modifier.size(16.dp))
    }
}

/** 46 high, corners 16, the glass of the tiles, a magnifier and the count. */
@Composable
private fun SearchBox(query: String, onQuery: (String) -> Unit, placeholder: String, colors: GridColors) {
    val shape = RoundedCornerShape(16.dp)
    val style = TextStyle(fontFamily = Inter, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colors.ink)
    Row(
        modifier = Modifier
            .padding(top = 16.dp)
            .fillMaxWidth()
            .height(46.dp)
            .dropShadow(shape, Shadow(radius = 18.dp, color = colors.shadow, offset = DpOffset(0.dp, 6.dp), alpha = colors.shadowAlpha))
            .clip(shape)
            .background(colors.tile)
            .border(1.dp, colors.tileLine, shape)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(CategoryLineIcons.Search, contentDescription = null, tint = colors.muted, modifier = Modifier.size(18.dp))
        BasicTextField(
            value = query,
            onValueChange = onQuery,
            singleLine = true,
            textStyle = style,
            cursorBrush = SolidColor(colors.brass),
            modifier = Modifier.weight(1f).semantics { contentDescription = placeholder },
            decorationBox = { field ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) Text(placeholder, style = style.copy(color = colors.muted))
                    field()
                }
            },
        )
    }
}

/** The design's line icons for each category: 24 grid, stroke 1.7, round ends. */
internal object CategoryLineIcons {
    private val paths = mapOf(
        ExpenseCategory.GROCERIES to "M4 9h16l-2 10H6zM9 9l3-5 3 5",
        ExpenseCategory.TRANSPORT to "M4 15l2-6h12l2 6v3H4zM7 18v2M17 18v2",
        ExpenseCategory.RENT to "M4 11l8-7 8 7v9H4zM10 20v-6h4v6",
        ExpenseCategory.UTILITIES to "M13 2L5 14h6l-1 8 8-12h-6z",
        ExpenseCategory.AIRTIME to "M8 3h8v18H8zM11 18h2",
        ExpenseCategory.WIFI to "M2 9a15 15 0 0 1 20 0M5 13a10 10 0 0 1 14 0M8.5 16.5a5 5 0 0 1 7 0M12 20h.01",
        ExpenseCategory.EDUCATION to "M2 9l10-5 10 5-10 5zM6 11v5c3 2 9 2 12 0v-5",
        ExpenseCategory.HEALTH to "M10 4h4v6h6v4h-6v6h-4v-6H4v-4h6z",
        ExpenseCategory.ACCOUNTS to "M3 6h18v12H3zM3 10h18",
        ExpenseCategory.SUBSCRIPTIONS to "M4 12a8 8 0 0 1 14-5l2-2v6h-6l2-2a5 5 0 1 0 1 6",
        ExpenseCategory.CASH to "M3 7h18v10H3zM12 9a3 3 0 1 0 0 6a3 3 0 1 0 0-6",
        ExpenseCategory.TAKEAWAYS to "M6 8h12l-1 12H7zM9 8a3 3 0 0 1 6 0",
        ExpenseCategory.SHOPPING to "M5 8h14l-1 12H6zM9 8a3 3 0 0 1 6 0",
        ExpenseCategory.GYM to "M3 10v4M6 8v8M18 8v8M21 10v4M6 12h12",
        ExpenseCategory.PERSONAL_CARE to "M12 3c3 4 5 7 5 10a5 5 0 0 1-10 0c0-3 2-6 5-10z",
        ExpenseCategory.DATES to "M12 20s-7-4.5-7-10a4 4 0 0 1 7-2.5A4 4 0 0 1 19 10c0 5.5-7 10-7 10z",
        ExpenseCategory.TRAVELLING to "M2 16l20-6-4-2-6 2-6-4-2 1 4 5-4 1-1 3z",
        ExpenseCategory.OTHERS to "M5 5h6v6H5zM13 5h6v6h-6zM5 13h6v6H5zM13 13h6v6h-6z",
    )

    private val cache = paths.mapValues { (_, d) -> line(1.7f, d) }

    private val custom = line(1.7f, "M3 12V4h8l10 10-8 8zM7.5 7.5h.01")

    fun of(category: ExpenseCategory): ImageVector = cache[category] ?: custom

    val Plus = line(1.9f, "M12 5v14M5 12h14")

    val Back = line(2.2f, "M15 5l-7 7 7 7")
    val Search = line(2f, "M18 11a7 7 0 1 1-14 0a7 7 0 1 1 14 0M20 20l-4-4")

    private fun line(width: Float, d: String): ImageVector =
        ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
            .addPath(
                pathData = PathParser().parsePathString(d).toNodes(),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = width,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
            .build()
}

/** Asks for a name, says when it is empty or taken, and adds it. */
@Composable
private fun NewCategoryDialog(
    add: suspend (String) -> CustomCategoryRepository.Result,
    onAdded: (ExpenseCategory) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var problem by remember { mutableStateOf<CategoryNameProblem?>(null) }
    val scope = rememberCoroutineScope()
    val submit = {
        scope.launch {
            when (val result = add(name)) {
                is CustomCategoryRepository.Result.Added -> onAdded(result.category)
                is CustomCategoryRepository.Result.Refused -> problem = result.problem
            }
        }
        Unit
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.category_new_title)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it.take(ExpenseCategory.MAX_NAME)
                    problem = null
                },
                placeholder = { Text(stringResource(R.string.category_new_hint)) },
                singleLine = true,
                isError = problem != null,
                supportingText = problem?.let {
                    {
                        Text(
                            stringResource(
                                if (it == CategoryNameProblem.TAKEN) R.string.category_name_taken else R.string.category_name_empty,
                            ),
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
            )
        },
        confirmButton = { TextButton(onClick = submit) { Text(stringResource(R.string.category_new_add)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.form_cancel)) } },
    )
}

/** Says how many expenses will move to Others before deleting. */
@Composable
private fun DeleteCategoryDialog(
    category: ExpenseCategory,
    custom: CustomCategories,
    onDeleted: () -> Unit,
    onDismiss: () -> Unit,
) {
    var using by remember(category) { mutableStateOf<Int?>(null) }
    LaunchedEffect(category) { using = custom.expensesUsing(category) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.category_delete_title, category.label)) },
        text = {
            val count = using
            if (count != null) {
                Text(
                    if (count == 0) {
                        stringResource(R.string.category_delete_none)
                    } else {
                        pluralStringResource(R.plurals.category_delete_moves, count, count)
                    },
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = using != null,
                onClick = {
                    scope.launch {
                        custom.delete(category)
                        onDeleted()
                    }
                },
            ) { Text(stringResource(R.string.category_delete), color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.form_cancel)) } },
    )
}
