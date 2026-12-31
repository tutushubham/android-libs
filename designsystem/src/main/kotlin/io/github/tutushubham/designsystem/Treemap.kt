package io.github.tutushubham.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CheckboxColors
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import kotlin.math.floor

/**
 * One entry of a [Treemap]. [value] is a reported or measured number and sets the area; with null or zero the
 * entry has no area and is shown as a row. [valueText] says it, and [detail] adds a line such as a count.
 * The library adds nothing up: a group's [value] is its own.
 *
 * An entry with [children] is a group that can be zoomed into. Selection is made of the ids of entries without
 * children; [selectable] false locks an entry and everything under it. Ids are unique in the whole tree.
 */
@Immutable
public class TreemapItem(
    public val id: String,
    public val label: String,
    public val value: Double?,
    public val valueText: String,
    public val detail: String? = null,
    public val selectable: Boolean = true,
    public val color: Color = Color.Unspecified,
    public val children: List<TreemapItem> = emptyList(),
) {
    // Not a data class: a later property must not change the signature of a public copy().
    private fun parts() = listOf(id, label, value, valueText, detail, selectable, color, children)

    override fun equals(other: Any?): Boolean = this === other || (other is TreemapItem && parts() == other.parts())

    override fun hashCode(): Int = parts().hashCode()

    override fun toString(): String = "TreemapItem(id=$id, label=$label, value=$value)"
}

/** Where a [Treemap] is zoomed to. Keep it above a posture branch; it is saved across recreation. */
@Stable
public class TreemapState internal constructor(
    path: List<String>,
) {
    internal var path: List<String> by mutableStateOf(path)

    /** True inside a group: wire the system back gesture to [zoomOut] while it is. */
    public val zoomedIn: Boolean get() = path.isNotEmpty()

    /** Up one level. */
    public fun zoomOut() {
        path = path.dropLast(1)
    }
}

private val StateSaver: Saver<TreemapState, Any> =
    listSaver(save = { it.path }, restore = { TreemapState(it) })

@Composable
public fun rememberTreemapState(): TreemapState = rememberSaveable(saver = StateSaver) { TreemapState(emptyList()) }

private val MapHeight = 360.dp

/** The width where the parent sets none, such as in a horizontal scroll. */
private val UnboundedMapWidth = 240.dp
private val HalfGap = 1.dp
private val TilePadding = 8.dp
private val MarkSize = 20.dp

private class Entry(
    val item: TreemapItem,
    val container: Color,
    val content: Color,
    /** The ids selection is made of: the entry itself, or what is under it, without anything locked. */
    val leaves: Set<String>,
    val locked: Boolean,
) {
    fun state(selected: Set<String>): ToggleableState {
        val chosen = leaves.count { it in selected }
        return when {
            chosen == 0 -> ToggleableState.Off
            chosen == leaves.size -> ToggleableState.On
            else -> ToggleableState.Indeterminate
        }
    }

    fun toggled(selected: Set<String>): Set<String> = if (state(selected) == ToggleableState.On) selected - leaves else selected + leaves
}

private fun lockedIds(
    items: List<TreemapItem>,
    inLocked: Boolean,
    out: MutableSet<String>,
) {
    items.forEach {
        val locked = inLocked || !it.selectable
        if (locked) out += it.id
        lockedIds(it.children, locked, out)
    }
}

private fun leafIds(
    item: TreemapItem,
    locked: Set<String>,
    out: MutableSet<String>,
) {
    if (item.id in locked) return
    if (item.children.isEmpty()) out += item.id
    item.children.forEach { leafIds(it, locked, out) }
}

private fun TreemapItem.area(): Double? = value?.takeIf { it.isFinite() && it > 0.0 }

/**
 * A map of [items] in which each tile's area is in proportion to its value, with rows under it for every item
 * too small to label or to touch, or without a number, so that nothing is left out. With [asList], and at large
 * text, every item is a row. Tapping a group zooms into it; [TreemapState] holds where.
 *
 * Selection lives in the caller ([selected], [onSelectionChange]) as in [SelectableList]; with no
 * [onSelectionChange] the map only shows. A tile or row without children toggles itself. A group is selected
 * in its row, or in the header once zoomed into. A locked id passed in [selected] shows unticked, is left out
 * of every emitted set, and is reported once by a call without it. Ids no longer in [items] stay: remove them.
 *
 * With a bounded height the whole thing scrolls and its rows are lazy: give it one when there can be many
 * items. Inside a vertical scroll it takes its full height. The map is [mapHeight] high, or the height it has.
 */
@Composable
public fun Treemap(
    items: List<TreemapItem>,
    modifier: Modifier = Modifier,
    state: TreemapState = rememberTreemapState(),
    selected: Set<String> = emptySet(),
    onSelectionChange: ((Set<String>) -> Unit)? = null,
    asList: Boolean = false,
    mapHeight: Dp = MapHeight,
) {
    val locked = mutableSetOf<String>().also { lockedIds(items, false, it) }
    val chosen = if (onSelectionChange == null) emptySet() else selected - locked
    if (onSelectionChange != null && chosen.size != selected.size) {
        LaunchedEffect(selected, locked) { onSelectionChange(chosen) }
    }

    // The groups zoomed into that still exist, outermost first.
    val trail = mutableListOf<TreemapItem>()
    var level = items
    for (id in state.path) {
        val group = level.firstOrNull { it.id == id && it.children.isNotEmpty() } ?: break
        trail += group
        level = group.children
    }
    // Data that is still loading is empty; the zoom waits for it.
    if (items.isNotEmpty() && trail.size != state.path.size) {
        SideEffect { state.path = trail.map { it.id } }
    }

    val scheme = MaterialTheme.colorScheme
    val palette =
        listOf(
            scheme.primaryContainer to scheme.onPrimaryContainer,
            scheme.secondaryContainer to scheme.onSecondaryContainer,
            scheme.tertiaryContainer to scheme.onTertiaryContainer,
            scheme.surfaceContainerHighest to scheme.onSurface,
        )

    @Composable
    fun entry(
        item: TreemapItem,
        index: Int,
    ): Entry {
        val (container, content) =
            if (item.color == Color.Unspecified) {
                palette[index % palette.size]
            } else {
                item.color to contentColorFor(item.color).takeOrElse { readableOn(item.color) }
            }
        val leaves = mutableSetOf<String>().also { leafIds(item, locked, it) }
        return Entry(item, container, content, leaves, item.id in locked)
    }

    // Largest first; those without a number last, in the order given.
    val entries = level.sortedByDescending { it.area() ?: 0.0 }.mapIndexed { index, item -> entry(item, index) }
    val header = trail.lastOrNull()?.let { entry(it, 0) }

    val select: ((Set<String>) -> Unit)? = onSelectionChange
    val largeText = LocalDensity.current.fontScale > ROWS_FONT_SCALE
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val labelStyle = MaterialTheme.typography.labelLarge
    val target = DsTokens.spacing.touchTarget
    // Each level has its own scroll position: a group opens at its top, and Back returns to where its parent was.
    val levels = rememberSaveableStateHolder()
    val valueStyle = DsTokens.numbers.medium

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val width = if (constraints.hasBoundedWidth) maxWidth else UnboundedMapWidth
        val height = if (constraints.hasBoundedHeight) min(mapHeight, maxHeight) else mapHeight
        val drawn = if (asList || largeText) emptyList() else entries.filter { it.item.area() != null }
        val rects =
            with(density) {
                squarify(drawn.map { it.item.area() ?: 0.0 }, width.toPx(), height.toPx())
            }
        val tiles = drawn.zip(rects)
        val whole =
            tiles.filter { (e, rect) ->
                density.holds(rect, with(density) { target.toPx() }, e, select != null, measurer, labelStyle, valueStyle)
            }
        val inTiles = whole.mapTo(mutableSetOf()) { it.first }
        val rows = entries.filterNot { it in inTiles }

        val top: @Composable () -> Unit = {
            Column(Modifier.width(width)) {
                header?.let { Header(it, chosen, select, state::zoomOut) }
                if (tiles.isNotEmpty()) {
                    key(state.path) {
                        TreeTiles(tiles, inTiles, height, chosen, select) { state.path = trail.map { it.id } + it }
                    }
                }
            }
        }
        val rowOf: @Composable (Entry) -> Unit = { e ->
            ItemRow(e, chosen, select) { state.path = trail.map { it.id } + e.item.id }
        }

        if (constraints.hasBoundedHeight) {
            val path = trail.joinToString("/") { it.id }
            levels.SaveableStateProvider(path) {
                LazyColumn(Modifier.width(width), state = rememberLazyListState()) {
                    // A key repeated in real data would crash the list.
                    val used = mutableSetOf<String>()
                    item(key = "map") { top() }
                    rows.forEach { e ->
                        var id = "row:${e.item.id}"
                        while (!used.add(id)) id += "#"
                        item(key = id) { rowOf(e) }
                    }
                }
            }
        } else {
            Column(Modifier.width(width)) {
                top()
                rows.forEach { rowOf(it) }
            }
        }
    }
}

private fun readableOn(color: Color): Color = if (color.luminance() > MID_LUMINANCE) Color.Black else Color.White

private const val MID_LUMINANCE = 0.18f

/** Whether a tile can be a 48dp target that shows its label and value whole, and its mark if it has one. */
private fun Density.holds(
    rect: Rect,
    target: Float,
    entry: Entry,
    selection: Boolean,
    measurer: TextMeasurer,
    labelStyle: TextStyle,
    valueStyle: TextStyle,
): Boolean {
    val tileWidth = rect.width - 2 * HalfGap.toPx()
    val tileHeight = rect.height - 2 * HalfGap.toPx()
    if (tileWidth < target || tileHeight < target) return false
    val mark = if (selection && entry.leaves.isNotEmpty()) (MarkSize + TilePadding).toPx() else 0f
    val inner = floor(tileWidth - 2 * TilePadding.toPx()).toInt()
    val labelWidth = floor(inner - mark).toInt()
    if (labelWidth <= 0) return false
    // A word broken in two is not shown whole.
    if (entry.item.label
            .split(' ')
            .any { measurer.measure(it, labelStyle, softWrap = false).size.width > labelWidth }
    ) {
        return false
    }
    if (measurer.measure(entry.item.valueText, valueStyle, softWrap = false).size.width > inner) return false
    val used =
        measurer.measure(entry.item.label, labelStyle, constraints = Constraints(maxWidth = labelWidth)).size.height +
            measurer.measure(entry.item.valueText, valueStyle, softWrap = false).size.height
    return used <= tileHeight - 2 * TilePadding.toPx()
}

@Composable
private fun TreeTiles(
    tiles: List<Pair<Entry, Rect>>,
    whole: Set<Entry>,
    height: Dp,
    selected: Set<String>,
    select: ((Set<String>) -> Unit)?,
    zoomInto: (String) -> Unit,
) {
    val progress = arrivalProgress(dsSpatialSpec())
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val density = LocalDensity.current
    Box(
        Modifier
            .fillMaxWidth()
            .height(height)
            .graphicsLayer {
                val scale = ZOOM_FROM + (1 - ZOOM_FROM) * progress
                scaleX = scale
                scaleY = scale
                alpha = progress.coerceIn(0f, 1f)
            },
    ) {
        // The tiles that are too small to use are paint only: their rows carry them.
        Canvas(Modifier.fillMaxSize()) {
            val gap = HalfGap.toPx()
            tiles.forEach { (e, rect) ->
                if (e !in whole) {
                    val w = (rect.width - 2 * gap).coerceAtLeast(0f)
                    val h = (rect.height - 2 * gap).coerceAtLeast(0f)
                    val left = if (rtl) size.width - rect.right else rect.left
                    drawRoundRect(e.container, Offset(left + gap, rect.top + gap), Size(w, h), CornerRadius(gap * 2))
                }
            }
        }
        tiles.forEach { (e, rect) ->
            if (e in whole) {
                with(density) {
                    // offset mirrors in right-to-left, as the canvas above does.
                    MapTile(
                        e,
                        selected,
                        select,
                        zoomInto,
                        Modifier
                            .offset(rect.left.toDp(), rect.top.toDp())
                            .size(rect.width.toDp(), rect.height.toDp())
                            .padding(HalfGap),
                    )
                }
            }
        }
    }
}

private const val ZOOM_FROM = 0.92f
private val TileShape = RoundedCornerShape(8.dp)

@Composable
private fun MapTile(
    e: Entry,
    selected: Set<String>,
    select: ((Set<String>) -> Unit)?,
    zoomInto: (String) -> Unit,
    modifier: Modifier,
) {
    val group = e.item.children.isNotEmpty()
    val selectable = select != null && e.leaves.isNotEmpty()
    val state = e.state(selected)
    val words = stateWords(state)
    val action =
        when {
            group -> {
                Modifier
                    .clickable(onClickLabel = stringResource(R.string.ds_show_contents), role = Role.Button) {
                        zoomInto(e.item.id)
                    }.semantics { if (selectable) stateDescription = words }
            }

            selectable -> {
                Modifier.toggleable(value = state == ToggleableState.On, role = Role.Checkbox) {
                    select?.invoke(e.toggled(selected))
                }
            }

            else -> {
                Modifier.semantics(mergeDescendants = true) { if (select != null && e.locked) disabled() }
            }
        }
    val border = if (state == ToggleableState.Off) Modifier else Modifier.border(3.dp, e.content, TileShape)
    Box(
        modifier
            .clip(TileShape)
            .background(e.container)
            .then(border)
            .then(action),
    ) {
        CompositionLocalProvider(LocalContentColor provides e.content) {
            Column(Modifier.fillMaxSize().padding(TilePadding)) {
                Text(
                    e.item.label,
                    modifier = if (selectable) Modifier.padding(end = MarkSize + TilePadding) else Modifier,
                    style = MaterialTheme.typography.labelLarge.ownDirection(),
                )
                Text(e.item.valueText, style = DsTokens.numbers.medium.ownDirection(), softWrap = false)
                e.item.detail?.let { Detail(it) }
            }
            // A group shows a mark only once something in it is selected: tapping it zooms.
            if (selectable && (!group || state != ToggleableState.Off)) {
                TriStateCheckbox(
                    state = state,
                    onClick = null,
                    modifier = Modifier.align(Alignment.TopEnd).padding(TilePadding).size(MarkSize),
                    colors = markColors(e),
                )
            }
        }
    }
}

/** The detail line, only where all of it fits under the label and value; the list has it otherwise. */
@Composable
private fun Detail(text: String) {
    var fits by remember(text) { mutableStateOf(true) }
    Text(
        text,
        modifier = Modifier.alpha(if (fits) 1f else 0f),
        style = MaterialTheme.typography.labelSmall.ownDirection(),
        onTextLayout = { fits = !it.hasVisualOverflow },
    )
}

@Composable
private fun markColors(e: Entry): CheckboxColors =
    CheckboxDefaults.colors(checkedColor = e.content, uncheckedColor = e.content, checkmarkColor = e.container)

@Composable
private fun stateWords(state: ToggleableState): String =
    stringResource(
        when (state) {
            ToggleableState.On -> R.string.ds_selected
            ToggleableState.Indeterminate -> R.string.ds_partly_selected
            ToggleableState.Off -> R.string.ds_not_selected
        },
    )

/** Back, what is zoomed into, and the selection of all of it. */
@Composable
private fun Header(
    e: Entry,
    selected: Set<String>,
    select: ((Set<String>) -> Unit)?,
    zoomOut: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = zoomOut) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.ds_back))
        }
        Column(Modifier.weight(1f).semantics(mergeDescendants = true) { heading() }) {
            Text(e.item.label, style = MaterialTheme.typography.titleMedium.ownDirection())
            Text(e.item.valueText, style = MaterialTheme.typography.bodySmall.ownDirection())
        }
        if (select != null && e.leaves.isNotEmpty()) SelectBox(e, selected, select)
    }
}

/** A group's own checkbox: its row or header holds something else, so it names what it selects. */
@Composable
private fun SelectBox(
    e: Entry,
    selected: Set<String>,
    select: (Set<String>) -> Unit,
) {
    val name = stringResource(R.string.ds_select, e.item.label)
    val state = e.state(selected)
    Box(
        Modifier
            .size(DsTokens.spacing.touchTarget)
            .triStateToggleable(state = state, role = Role.Checkbox) { select(e.toggled(selected)) }
            .semantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) {
        TriStateCheckbox(state = state, onClick = null)
    }
}

@Composable
private fun ItemRow(
    e: Entry,
    selected: Set<String>,
    select: ((Set<String>) -> Unit)?,
    open: () -> Unit,
) {
    val group = e.item.children.isNotEmpty()
    val row = Modifier.fillMaxWidth().heightIn(min = DsTokens.spacing.touchTarget)
    val openLabel = stringResource(R.string.ds_show_contents)
    if (group) {
        Row(row, verticalAlignment = Alignment.CenterVertically) {
            if (select != null && e.leaves.isNotEmpty()) SelectBox(e, selected, select)
            RowWords(
                e,
                Modifier
                    .weight(1f)
                    .heightIn(min = DsTokens.spacing.touchTarget)
                    .clickable(onClickLabel = openLabel, role = Role.Button, onClick = open),
            )
        }
    } else if (select != null) {
        val state = e.state(selected)
        val enabled = e.leaves.isNotEmpty()
        Row(
            row
                .toggleable(value = state == ToggleableState.On, enabled = enabled, role = Role.Checkbox) {
                    select(e.toggled(selected))
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(DsTokens.spacing.touchTarget), contentAlignment = Alignment.Center) {
                TriStateCheckbox(state = state, onClick = null, enabled = enabled)
            }
            RowWords(e, Modifier.weight(1f))
        }
    } else {
        RowWords(e, row.semantics(mergeDescendants = true) {})
    }
}

/** The tile's colour, the label, the value and the detail; long text wraps. */
@Composable
private fun RowWords(
    e: Entry,
    modifier: Modifier,
) {
    Row(
        modifier.padding(horizontal = DsTokens.spacing.s, vertical = DsTokens.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DsTokens.spacing.s),
    ) {
        Box(Modifier.size(12.dp).clip(RoundedCornerShape(2.dp)).background(e.container))
        Column(Modifier.weight(1f)) {
            Text(e.item.label, style = MaterialTheme.typography.bodyLarge.ownDirection())
            Text(e.item.valueText, style = MaterialTheme.typography.bodyMedium.ownDirection())
            e.item.detail?.let {
                Text(it, style = MaterialTheme.typography.bodySmall.ownDirection(), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
