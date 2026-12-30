package com.kodsantai.neobrutalism.iconpack.core

/** Where an icon's artwork comes from, written in the optional sixth column of catalog.tsv. */
enum class IconSource(val key: String) {
    ARCTICONS("arcticons"),
    LAWNICONS("lawnicons"),
    ORIGINAL("original"),
    ;

    companion object {
        fun of(key: String) = entries.firstOrNull { it.key == key }
    }
}

/** One icon. [index] is its row in catalog.tsv, which is also the Default sort order. */
class IconEntry(
    val index: Int,
    val drawable: String,
    val name: String,
    val categoryId: String,
    val addedVersion: String,
    val aliases: List<String> = emptyList(),
    /** Null for catalogs without a source column (meta schema 1), and for a value this app doesn't know. */
    val source: IconSource? = null,
) {
    internal val nameKey = searchKey(name)
    internal val searchKeys = (listOf(nameKey, searchKey(drawable)) + aliases.map(::searchKey)).distinct()

    /** Section in A–Z order: the first letter, or '#' for anything else. */
    val initial: Char = nameKey.firstOrNull()?.takeIf(Char::isLetter)?.uppercaseChar() ?: '#'

    override fun toString() = "IconEntry($index, $drawable)"
}

data class Category(val id: String, val title: String, val count: Int)

data class Meta(val version: String, val date: String, val iconCount: Int, val newCount: Int) {
    /** False in the first release, where every icon is new and "Latest" would mean nothing. */
    val showLatest get() = newCount in 1 until iconCount
}

class Catalog(val icons: List<IconEntry>, val categories: List<Category>, val meta: Meta) {
    private val byIndex = icons.associateBy { it.index }
    private val byDrawable = icons.associateBy { it.drawable }
    private val categoryById = categories.associateBy { it.id }

    fun icon(index: Int) = byIndex[index]
    fun icon(drawable: String) = byDrawable[drawable]
    fun category(id: String) = categoryById[id]

    fun isLatest(icon: IconEntry) = icon.addedVersion == meta.version

    companion object {
        /** The meta schema whose catalog rows may carry a sixth `source` column. */
        private const val SOURCE_SCHEMA = 2

        /**
         * Parses the generated TSV files. Malformed rows are skipped without shifting the index of later rows.
         *
         * The sixth catalog column, `source`, is read only when meta.tsv says `schema 2`. Then `arcticons`,
         * `lawnicons` and `original` are known. An empty, missing or unrecognised value gives a null source and keeps
         * the row, because an installed app must not lose icons to a newer catalog. Schema 1, a missing schema and
         * any unknown schema ignore the column, like any other bad metadata. Rejecting bad values is check.py's job.
         */
        fun parse(catalog: Sequence<String>, categories: Sequence<String>, meta: Sequence<String>): Catalog {
            val values = meta.map { it.split('\t') }.filter { it.size == 2 }.associate { it[0] to it[1] }
            val hasSource = values["schema"]?.toIntOrNull() == SOURCE_SCHEMA
            val icons = catalog.mapIndexedNotNull { index, line ->
                val f = line.split('\t')
                if (f.size < 4 || f.take(4).any(String::isBlank)) return@mapIndexedNotNull null
                val aliases = f.getOrNull(4).orEmpty().split('|').filter(String::isNotBlank)
                val source = if (hasSource) f.getOrNull(5)?.let(IconSource::of) else null
                IconEntry(index, f[0], f[1], f[2], f[3], aliases, source)
            }.toList()

            val version = values["version"].orEmpty()
            return Catalog(
                icons = icons,
                categories = categories.mapNotNull { line ->
                    val f = line.split('\t')
                    val count = f.getOrNull(2)?.toIntOrNull() ?: return@mapNotNull null
                    Category(f[0], f[1], count).takeIf { it.id.isNotBlank() && count > 0 }
                }.toList(),
                meta = Meta(
                    version = version,
                    date = values["date"].orEmpty(),
                    iconCount = values["iconCount"]?.toIntOrNull() ?: icons.size,
                    newCount = values["newCount"]?.toIntOrNull() ?: icons.count { it.addedVersion == version },
                ),
            )
        }
    }
}
