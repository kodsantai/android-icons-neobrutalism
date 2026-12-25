package com.kodsantai.neobrutalism.iconpack.core

/** [key] round-trips through [IconFilter.of] so a filter can live in saved state. */
sealed class IconFilter(val key: String) {
    data object Favorites : IconFilter("favorites")
    data object All : IconFilter("all")
    data object Latest : IconFilter("latest")
    data class InCategory(val id: String) : IconFilter("category:$id")

    companion object {
        fun of(key: String?): IconFilter = when {
            key == Favorites.key -> Favorites
            key == Latest.key -> Latest
            key != null && key.startsWith("category:") -> InCategory(key.removePrefix("category:"))
            else -> All
        }
    }
}

enum class IconSort { DEFAULT, NAME }

/** Names that do not start with a letter come first, under '#'. */
private val BY_NAME = compareBy<IconEntry>({ it.initial != '#' }, { it.nameKey }, { it.index })

/**
 * Filter, then My apps, then search, then sort. A search is ranked by match quality, and the
 * chosen sort breaks ties.
 *
 * @param mine indexes of icons whose app is installed, or null when My apps is off
 */
fun Catalog.browse(
    filter: IconFilter = IconFilter.All,
    mine: Set<Int>? = null,
    query: String = "",
    sort: IconSort = IconSort.DEFAULT,
    favorites: Set<String> = emptySet(),
): List<IconEntry> {
    val found = icons.filter { icon ->
        when (filter) {
            IconFilter.All -> true
            IconFilter.Favorites -> icon.drawable in favorites
            IconFilter.Latest -> isLatest(icon)
            is IconFilter.InCategory -> icon.categoryId == filter.id
        } && (mine == null || icon.index in mine)
    }
    val sorted = if (sort == IconSort.NAME) found.sortedWith(BY_NAME) else found

    val key = searchKey(query)
    if (key.isEmpty()) return sorted
    return sorted.mapNotNull { icon -> icon.rank(key)?.let { it to icon } }
        .sortedBy { it.first }
        .map { it.second }
}

/** What the fast scroller bubble says for [icon]. */
fun Catalog.sectionLabel(icon: IconEntry, sort: IconSort): String =
    if (sort == IconSort.NAME) icon.initial.toString() else category(icon.categoryId)?.title.orEmpty()
