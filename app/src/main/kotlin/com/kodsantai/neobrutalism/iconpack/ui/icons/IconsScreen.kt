package com.kodsantai.neobrutalism.iconpack.ui.icons

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kodsantai.neobrutalism.iconpack.IconsState
import com.kodsantai.neobrutalism.iconpack.MainViewModel
import com.kodsantai.neobrutalism.iconpack.R
import com.kodsantai.neobrutalism.iconpack.core.Catalog
import com.kodsantai.neobrutalism.iconpack.core.IconEntry
import com.kodsantai.neobrutalism.iconpack.core.IconFilter
import com.kodsantai.neobrutalism.iconpack.core.IconSort
import com.kodsantai.neobrutalism.iconpack.core.sectionLabel
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbChip
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbDropdown
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbEmptyState
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbFastScroller
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbIconTile
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbSearchField
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbToggle
import com.kodsantai.neobrutalism.iconpack.ui.nb.pressDepth
import com.kodsantai.neobrutalism.iconpack.ui.theme.NbTheme
import com.kodsantai.neobrutalism.iconpack.ui.theme.NbType

/**
 * @param bottomPadding space the floating navigation needs at the end of the grid
 * @param onLongClick only in picker mode, where a plain tap already picks the icon
 */
@Composable
fun IconsScreen(
    vm: MainViewModel,
    gridState: LazyGridState,
    bottomPadding: Dp,
    onClick: (IconEntry) -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: ((IconEntry) -> Unit)? = null,
) {
    val catalog = vm.catalog.collectAsStateWithLifecycle().value ?: return
    val state by vm.icons.collectAsStateWithLifecycle()
    val favorites by vm.prefs.favorites.collectAsStateWithLifecycle()

    ScrollToTopOnChange(state, gridState)

    Column(modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        NbSearchField(
            vm.query, vm::search, stringResource(R.string.search_hint),
            Modifier.padding(start = 16.dp, end = 12.dp, top = 12.dp),
        )
        FilterChips(catalog, state.browse.filter, favorites.count { catalog.icon(it) != null }, vm::show)
        Controls(state, vm::setMyApps, vm.prefs::setSort)
        Box(Modifier.weight(1f).fillMaxWidth()) {
            val icons = state.icons
            when {
                icons == null -> Unit
                icons.isEmpty() -> Empty(state, favorites.isNotEmpty(), vm, Modifier.align(Alignment.Center).padding(bottom = bottomPadding))
                else -> {
                    IconGrid(icons, gridState, bottomPadding, onClick, onLongClick)
                    NbFastScroller(
                        gridState,
                        itemCount = icons.size,
                        labelAt = { index ->
                            icons.getOrNull(index)?.let { catalog.sectionLabel(it, state.browse.sort) }.orEmpty()
                        },
                        Modifier.align(Alignment.TopEnd).padding(bottom = bottomPadding),
                    )
                }
            }
        }
    }
}

/** A new filter, search or sort starts at the top. Coming back from Settings or rotating keeps the position. */
@Composable
private fun ScrollToTopOnChange(state: IconsState, gridState: LazyGridState) {
    if (state.icons == null) return
    val key = with(state.browse) { "${filter.key}/$myApps/$sort/${state.query}" }
    var shown by rememberSaveable { mutableStateOf(key) }
    LaunchedEffect(key) {
        if (shown != key) {
            shown = key
            gridState.scrollToItem(0)
        }
    }
}

@Composable
private fun FilterChips(catalog: Catalog, selected: IconFilter, favorites: Int, onSelect: (IconFilter) -> Unit) {
    val options = buildList {
        add(Triple(IconFilter.Favorites, stringResource(R.string.filter_favorites), favorites))
        add(Triple(IconFilter.All, stringResource(R.string.filter_all), catalog.meta.iconCount))
        if (catalog.meta.showLatest) {
            add(Triple(IconFilter.Latest, stringResource(R.string.filter_latest), catalog.meta.newCount))
        }
        catalog.categories.forEach { add(Triple(IconFilter.InCategory(it.id), it.title, it.count)) }
    }
    val row = rememberLazyListState()
    // Bring the chip into view when the filter was set from the category list in Settings.
    LaunchedEffect(selected) {
        val index = options.indexOfFirst { it.first == selected }
        if (index >= 0 && row.layoutInfo.visibleItemsInfo.none { it.index == index && it.offset >= 0 }) {
            row.animateScrollToItem(index)
        }
    }
    LazyRow(
        Modifier.selectableGroup(),
        state = row,
        contentPadding = PaddingValues(start = 16.dp, end = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(options, key = { it.first.key }) { (filter, label, count) ->
            NbChip(
                label = label,
                selected = filter == selected,
                onClick = { onSelect(filter) },
                count = count,
                icon = if (filter == IconFilter.Favorites) R.drawable.nb_ic_heart_filled else null,
            )
        }
    }
}

/** Wraps onto a second line when large text needs it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Controls(state: IconsState, onMyApps: (Boolean) -> Unit, onSort: (IconSort) -> Unit) {
    val sorts = listOf(
        IconSort.DEFAULT to stringResource(R.string.sort_default),
        IconSort.NAME to stringResource(R.string.sort_name),
    )
    FlowRow(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        val count = state.icons?.size
        Text(
            if (count == null) "" else pluralStringResource(R.plurals.icon_count, count, count),
            Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
            style = NbType.label,
            color = NbTheme.colors.textMuted,
        )
        NbToggle(stringResource(R.string.my_apps), state.browse.myApps, onMyApps, R.drawable.nb_ic_phone)
        NbDropdown(
            label = stringResource(R.string.sort_label, sorts.first { it.first == state.browse.sort }.second),
            options = sorts,
            selected = state.browse.sort,
            onSelect = onSort,
        )
    }
}

@Composable
private fun IconGrid(
    icons: List<IconEntry>,
    gridState: LazyGridState,
    bottomPadding: Dp,
    onClick: (IconEntry) -> Unit,
    onLongClick: ((IconEntry) -> Unit)?,
) {
    val wide = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() } >= 600.dp
    LazyVerticalGrid(
        columns = if (wide) GridCells.Adaptive(88.dp) else GridCells.Fixed(4),
        state = gridState,
        // The end leaves room for the fast scroller.
        contentPadding = PaddingValues(start = 12.dp, end = 24.dp, top = 4.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(icons, key = { it.drawable }, contentType = { "icon" }) { icon ->
            IconCell(icon, { onClick(icon) }, onLongClick?.let { { it(icon) } })
        }
    }
}

@Composable
private fun IconCell(icon: IconEntry, onClick: () -> Unit, onLongClick: (() -> Unit)?) {
    val interactions = remember { MutableInteractionSource() }
    val depth by interactions.pressDepth()
    val description = stringResource(R.string.icon_cell, icon.name)
    Box(
        Modifier.combinedClickable(
            interactionSource = interactions,
            indication = null,
            role = Role.Button,
            onLongClickLabel = stringResource(R.string.picker_preview).takeIf { onLongClick != null },
            onLongClick = onLongClick,
            onClick = onClick,
        ),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(4.dp).clearAndSetSemantics { contentDescription = description },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            NbIconTile(
                icon.drawable, 74.dp,
                Modifier.graphicsLayer {
                    translationX = 3.dp.toPx() * depth
                    translationY = 3.dp.toPx() * depth
                },
            )
            Text(
                icon.name,
                style = NbType.small,
                color = NbTheme.colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun Empty(state: IconsState, hasFavorites: Boolean, vm: MainViewModel, modifier: Modifier) {
    val browse = state.browse
    when {
        state.query.isNotBlank() -> NbEmptyState(
            stringResource(R.string.empty_search_title),
            stringResource(R.string.empty_search_body, state.query.trim()),
            modifier,
            action = stringResource(R.string.search_clear),
            onAction = { vm.search("") },
        )
        browse.filter == IconFilter.Favorites && !hasFavorites -> NbEmptyState(
            stringResource(R.string.empty_favorites_title),
            stringResource(R.string.empty_favorites_body),
            modifier,
            icon = R.drawable.nb_ic_heart,
            action = stringResource(R.string.empty_favorites_action),
            onAction = {
                vm.setMyApps(false)
                vm.show(IconFilter.All)
            },
        )
        browse.myApps -> NbEmptyState(
            stringResource(R.string.empty_my_apps_title),
            stringResource(R.string.empty_my_apps_body),
            modifier,
            icon = R.drawable.nb_ic_phone,
            action = stringResource(R.string.empty_my_apps_action),
            onAction = { vm.setMyApps(false) },
        )
        else -> NbEmptyState(
            stringResource(R.string.empty_filter_title), stringResource(R.string.empty_filter_body), modifier,
        )
    }
}
