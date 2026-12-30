package com.kodsantai.neobrutalism.iconpack

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.kodsantai.neobrutalism.iconpack.core.Catalog
import com.kodsantai.neobrutalism.iconpack.core.Category
import com.kodsantai.neobrutalism.iconpack.core.Component
import com.kodsantai.neobrutalism.iconpack.core.Coverage
import com.kodsantai.neobrutalism.iconpack.core.IconEntry
import com.kodsantai.neobrutalism.iconpack.core.IconFilter
import com.kodsantai.neobrutalism.iconpack.core.IconSort
import com.kodsantai.neobrutalism.iconpack.core.browse
import com.kodsantai.neobrutalism.iconpack.data.InstalledApp
import com.kodsantai.neobrutalism.iconpack.data.sampleIcons
import com.kodsantai.neobrutalism.iconpack.launcher.InstalledLauncher
import com.kodsantai.neobrutalism.iconpack.launcher.defaultLauncher
import com.kodsantai.neobrutalism.iconpack.launcher.supportedLaunchers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Tab { ICONS, SETTINGS }

/** What the user chose to look at. */
data class Browse(val filter: IconFilter, val myApps: Boolean, val sort: IconSort)

/** [icons] is null while the list is still being worked out. */
data class IconsState(val browse: Browse, val query: String = "", val icons: List<IconEntry>? = null)

/** What this pack covers on this device. */
class DeviceState(
    val coverage: Coverage,
    val unthemed: List<InstalledApp>,
    val componentByIcon: Map<Int, Component>,
)

/** A category with a few icons to show next to its name. */
class CategorySample(val category: Category, val icons: List<IconEntry>)

/** The icon dialog. It keeps its own list, so removing a favourite doesn't move the user elsewhere. */
data class Preview(val icons: List<IconEntry>, val position: Int) {
    val icon get() = icons[position]
    val hasPrevious get() = position > 0
    val hasNext get() = position < icons.lastIndex
}

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class MainViewModel(app: Application, private val saved: SavedStateHandle) : AndroidViewModel(app) {
    private val graph = app as IconPackApp
    val prefs = graph.prefs
    val config = graph.config

    private val _catalog = MutableStateFlow<Catalog?>(null)
    private val _device = MutableStateFlow<DeviceState?>(null)
    private val _launcher = MutableStateFlow<InstalledLauncher?>(null)
    private val _launchers = MutableStateFlow<List<InstalledLauncher>>(emptyList())

    val catalog = _catalog.asStateFlow()

    /** Null until the installed apps have been matched. */
    val device = _device.asStateFlow()

    /** The default launcher, supported or not. */
    val launcher = _launcher.asStateFlow()

    /** Installed launchers that support icon packs. */
    val launchers = _launchers.asStateFlow()

    val tab: StateFlow<Tab> = saved.getStateFlow(TAB, Tab.ICONS)

    /** Compose state, so typing never lags behind the text field. */
    var query by mutableStateOf(saved[QUERY] ?: "")
        private set

    var preview by mutableStateOf<Preview?>(null)
        private set

    private val filter = saved.getStateFlow(FILTER, IconFilter.All.key).map(IconFilter::of)
    private val myApps = saved.getStateFlow(MY_APPS, false)

    // The sort is a preference as well as part of the screen, so Prefs holds the only copy.
    private val browse = combine(filter, myApps, prefs.sort, ::Browse)

    val icons: StateFlow<IconsState> = combine(
        catalog.filterNotNull(),
        browse,
        saved.getStateFlow(QUERY, "").debounce { if (it.isBlank()) 0L else 100L },
        prefs.favorites,
        device,
    ) { catalog, browse, query, favorites, device ->
        val state = IconsState(browse, query)
        when {
            !browse.myApps -> state.copy(icons = catalog.browse(browse.filter, null, query, browse.sort, favorites))
            device == null -> state
            else -> state.copy(
                icons = catalog.browse(browse.filter, device.componentByIcon.keys, query, browse.sort, favorites),
            )
        }
    }.distinctUntilChanged().flowOn(Dispatchers.Default).stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        IconsState(Browse(IconFilter.of(saved[FILTER]), saved[MY_APPS] ?: false, prefs.sort.value), query),
    )

    val categories: StateFlow<List<CategorySample>> = catalog.filterNotNull().mapLatest { catalog ->
        val byCategory = catalog.icons.groupBy { it.categoryId }
        catalog.categories.map { CategorySample(it, sampleIcons(byCategory[it.id].orEmpty())) }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        viewModelScope.launch { _catalog.value = graph.catalog.catalog() }
    }

    /** Call on every resume: the user may have installed apps or changed launcher meanwhile. */
    fun refreshDevice() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                _launcher.value = graph.defaultLauncher()
                _launchers.value = graph.supportedLaunchers()
            }
            val apps = graph.installedApps.launchable()
            val components = graph.catalog.components()
            val catalog = graph.catalog.catalog()
            _device.value = withContext(Dispatchers.Default) {
                // An index with no catalog row would be an icon we can't show, so it doesn't count.
                fun iconOf(app: InstalledApp) = components[app.component]?.takeIf { catalog.icon(it) != null }
                val (themed, unthemed) = apps.partition { iconOf(it) != null }
                DeviceState(
                    coverage = Coverage(themed.size, apps.size),
                    unthemed = unthemed,
                    componentByIcon = themed.associate { iconOf(it)!! to it.component },
                )
            }
        }
    }

    fun openTab(tab: Tab) {
        saved[TAB] = tab
    }

    fun search(text: String) {
        query = text
        saved[QUERY] = text
    }

    fun show(filter: IconFilter) {
        saved[FILTER] = filter.key
    }

    fun setMyApps(on: Boolean) {
        saved[MY_APPS] = on
    }

    /** From the category list in Settings: show exactly that category. */
    fun openCategory(id: String) {
        search("")
        setMyApps(false)
        show(IconFilter.InCategory(id))
        openTab(Tab.ICONS)
    }

    fun openPreview(icon: IconEntry) {
        val list = icons.value.icons.orEmpty()
        val position = list.indexOfFirst { it.index == icon.index }
        preview = if (position >= 0) Preview(list, position) else Preview(listOf(icon), 0)
    }

    fun movePreview(step: Int) {
        val current = preview ?: return
        preview = current.copy(position = (current.position + step).coerceIn(current.icons.indices))
    }

    fun closePreview() {
        preview = null
    }

    fun setFavorite(icon: IconEntry, favorite: Boolean) = prefs.setFavorite(icon.drawable, favorite)

    private companion object {
        const val TAB = "tab"
        const val QUERY = "query"
        const val FILTER = "filter"
        const val MY_APPS = "my_apps"
    }
}
