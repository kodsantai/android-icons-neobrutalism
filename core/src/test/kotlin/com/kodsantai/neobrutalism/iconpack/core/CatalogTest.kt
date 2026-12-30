package com.kodsantai.neobrutalism.iconpack.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogTest {
    private val meta = sequenceOf("schema\t1", "version\t1.1.0", "date\t2026-12-25", "iconCount\t3", "newCount\t1")

    private fun parse(vararg rows: String) = Catalog.parse(rows.asSequence(), sequenceOf("social\tSocial\t2"), meta)

    @Test fun `parses every field`() {
        val icon = parse("whatsapp\tWhatsApp\tsocial\t1.0.0\tWA|WhatsApp Messenger").icons.single()
        assertEquals("whatsapp", icon.drawable)
        assertEquals("WhatsApp", icon.name)
        assertEquals("social", icon.categoryId)
        assertEquals("1.0.0", icon.addedVersion)
        assertEquals(listOf("WA", "WhatsApp Messenger"), icon.aliases)
    }

    @Test fun `aliases may be empty or missing`() {
        val catalog = parse("a\tA\tsocial\t1.0.0\t", "b\tB\tsocial\t1.0.0")
        assertEquals(listOf(emptyList<String>(), emptyList()), catalog.icons.map { it.aliases })
    }

    @Test fun `malformed rows are skipped and keep later indexes stable`() {
        val catalog = parse("a\tA\tsocial\t1.0.0\t", "broken", "", "\tNo drawable\tsocial\t1.0.0\t", "b\tB\tsocial\t1.0.0\t")
        assertEquals(listOf(0, 4), catalog.icons.map { it.index })
        assertEquals("b", catalog.icon(4)?.drawable)
        assertNull(catalog.icon(1))
    }

    @Test fun `malformed and empty categories are skipped`() {
        val categories = sequenceOf("social\tSocial\t2", "bad", "x\tX\tmany", "misc\tMisc\t0")
        assertEquals(listOf("social"), Catalog.parse(emptySequence(), categories, meta).categories.map { it.id })
    }

    @Test fun `reads meta`() {
        assertEquals(Meta("1.1.0", "2026-12-25", 3, 1), parse().meta)
    }

    @Test fun `broken meta falls back to counting`() {
        val catalog = Catalog.parse(
            sequenceOf("a\tA\tsocial\t1.0.0\t"), emptySequence(), sequenceOf("version\t1.0.0", "iconCount\toops", "junk"),
        )
        assertEquals(Meta("1.0.0", "", 1, 1), catalog.meta)
    }

    private fun parseWith(schema: String?, vararg rows: String) = Catalog.parse(
        rows.asSequence(), sequenceOf("social\tSocial\t2"),
        listOfNotNull(schema?.let { "schema\t$it" }, "version\t1.1.0").asSequence(),
    )

    @Test fun `five column rows keep working and have no source`() {
        for (schema in listOf("1", "2")) {
            val icon = parseWith(schema, "a\tA\tsocial\t1.0.0\tAlias").icons.single()
            assertEquals(listOf("Alias"), icon.aliases)
            assertNull(icon.source)
        }
    }

    @Test fun `schema 2 reads every source value`() {
        val catalog = parseWith(
            "2",
            "a\tA\tsocial\t1.0.0\t\tarcticons",
            "b\tB\tsocial\t1.0.0\tAlias\tlawnicons",
            "c\tC\tsocial\t1.0.0\t\toriginal",
        )
        assertEquals(listOf(IconSource.ARCTICONS, IconSource.LAWNICONS, IconSource.ORIGINAL), catalog.icons.map { it.source })
        assertEquals(listOf("Alias"), catalog.icon("b")?.aliases)
    }

    @Test fun `schema 2 may mix five and six column rows`() {
        val catalog = parseWith("2", "a\tA\tsocial\t1.0.0\t", "b\tB\tsocial\t1.0.0\t\toriginal", "c\tC\tsocial\t1.0.0")
        assertEquals(listOf(null, IconSource.ORIGINAL, null), catalog.icons.map { it.source })
    }

    @Test fun `an unknown or empty source keeps the row with a null source`() {
        val catalog = parseWith("2", "a\tA\tsocial\t1.0.0\t\tpaintbrush", "b\tB\tsocial\t1.0.0\t\t", "c\tC\tsocial\t1.0.0\t\tARCTICONS")
        assertEquals(listOf(0, 1, 2), catalog.icons.map { it.index })
        assertEquals(listOf(null, null, null), catalog.icons.map { it.source })
    }

    @Test fun `schema 1, a missing schema and an unknown schema ignore the source column`() {
        for (schema in listOf("1", null, "3", "oops")) {
            val icon = parseWith(schema, "a\tA\tsocial\t1.0.0\t\tarcticons").icons.single()
            assertNull("schema=$schema", icon.source)
            assertEquals("a", icon.drawable)
        }
    }

    @Test fun `schema does not change the meta values`() {
        assertEquals(parseWith("1").meta, parseWith("2").meta)
        assertEquals(parseWith("1").meta, parseWith("9").meta)
    }

    @Test fun `source keys are the ones the generator writes`() {
        assertEquals(listOf("arcticons", "lawnicons", "original"), IconSource.entries.map { it.key })
    }

    @Test fun `latest is hidden when everything or nothing is new`() {
        assertFalse(Meta("1.0.0", "", 10, 10).showLatest)
        assertFalse(Meta("1.0.1", "", 10, 0).showLatest)
        assertTrue(Meta("1.1.0", "", 10, 3).showLatest)
    }
}
