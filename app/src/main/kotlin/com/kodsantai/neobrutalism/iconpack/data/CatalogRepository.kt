package com.kodsantai.neobrutalism.iconpack.data

import com.kodsantai.neobrutalism.iconpack.core.Catalog
import com.kodsantai.neobrutalism.iconpack.core.ComponentIndex
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Reads the generated TSV assets once and keeps the result. */
class CatalogRepository(private val open: (String) -> InputStream) {
    private val catalogLock = Mutex()
    private val componentsLock = Mutex()
    private var catalog: Catalog? = null
    private var components: ComponentIndex? = null

    suspend fun catalog(): Catalog = catalogLock.withLock {
        catalog ?: withContext(Dispatchers.IO) {
            read("catalog.tsv") { icons ->
                read("categories.tsv") { categories ->
                    read("meta.tsv") { meta -> Catalog.parse(icons, categories, meta) }
                }
            }
        }.also { catalog = it }
    }

    suspend fun components(): ComponentIndex = componentsLock.withLock {
        components ?: withContext(Dispatchers.IO) {
            read("components.tsv", ComponentIndex::parse)
        }.also { components = it }
    }

    private fun <T> read(name: String, parse: (Sequence<String>) -> T): T =
        open(name).bufferedReader().useLines(parse)
}
