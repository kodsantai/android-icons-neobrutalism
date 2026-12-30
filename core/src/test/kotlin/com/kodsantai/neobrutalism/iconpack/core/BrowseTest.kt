package com.kodsantai.neobrutalism.iconpack.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowseTest {
    private val icons = listOf(
        "maps" to "Maps", "youtube" to "YouTube", "zalo" to "Zalo", "cafe" to "Café Crème",
        "nine_gag" to "9GAG", "amaps" to "Offline maps", "bitmaps" to "Bitmapster", "lodz" to "Łódź Go",
    ).mapIndexed { i, (drawable, name) ->
        IconEntry(
            index = i,
            drawable = drawable,
            name = name,
            categoryId = if (i < 2) "google" else "other",
            addedVersion = if (i == 2) "1.1.0" else "1.0.0",
            aliases = if (i == 1) listOf("YT Premium") else emptyList(),
        )
    }
    private val catalog = Catalog(
        icons, listOf(Category("google", "Google", 2), Category("other", "Other", 6)), Meta("1.1.0", "", 8, 1),
    )

    private fun List<IconEntry>.names() = map { it.drawable }

    @Test fun `default order is catalog order`() {
        assertEquals(icons.names(), catalog.browse().names())
    }

    @Test fun `filters`() {
        assertEquals(listOf("maps", "youtube"), catalog.browse(IconFilter.InCategory("google")).names())
        assertEquals(listOf("zalo"), catalog.browse(IconFilter.Latest).names())
        assertEquals(listOf("zalo"), catalog.browse(IconFilter.Favorites, favorites = setOf("zalo", "gone")).names())
        assertTrue(catalog.browse(IconFilter.InCategory("nope")).isEmpty())
    }

    @Test fun `my apps narrows any filter`() {
        assertEquals(listOf("youtube", "zalo"), catalog.browse(mine = setOf(1, 2)).names())
        assertEquals(listOf("youtube"), catalog.browse(IconFilter.InCategory("google"), mine = setOf(1, 2)).names())
        assertTrue(catalog.browse(IconFilter.Favorites, mine = setOf(1), favorites = setOf("zalo")).isEmpty())
        assertTrue(catalog.browse(mine = emptySet()).isEmpty())
    }

    @Test fun `everything combined`() {
        val found = catalog.browse(
            IconFilter.InCategory("other"), mine = setOf(0, 5, 6), query = "maps", sort = IconSort.NAME,
        )
        assertEquals(listOf("amaps", "bitmaps"), found.names())
    }

    @Test fun `a to z puts non letters first and ignores case and accents`() {
        assertEquals(
            listOf("nine_gag", "bitmaps", "cafe", "lodz", "maps", "amaps", "youtube", "zalo"),
            catalog.browse(sort = IconSort.NAME).names(),
        )
    }

    @Test fun `search ranks prefix then word start then contains`() {
        assertEquals(listOf("maps", "amaps", "bitmaps"), catalog.browse(query = "maps").names())
    }

    @Test fun `search ignores accents and case both ways`() {
        assertEquals(listOf("cafe"), catalog.browse(query = "CAFE creme").names())
        assertEquals(listOf("cafe"), catalog.browse(query = "crè").names())
        assertEquals(listOf("lodz"), catalog.browse(query = "lodz").names())
    }

    @Test fun `search matches aliases and drawable names`() {
        assertEquals(listOf("youtube"), catalog.browse(query = "premium").names())
        assertEquals(listOf("nine_gag"), catalog.browse(query = "nine_g").names())
        assertEquals(listOf("nine_gag"), catalog.browse(query = "nine gag").names())
    }

    @Test fun `blank search keeps the sort`() {
        assertEquals(catalog.browse(sort = IconSort.NAME), catalog.browse(query = "  ", sort = IconSort.NAME))
    }

    @Test fun `section labels follow the sort`() {
        assertEquals("Google", catalog.sectionLabel(icons[0], IconSort.DEFAULT))
        assertEquals("M", catalog.sectionLabel(icons[0], IconSort.NAME))
        assertEquals("#", catalog.sectionLabel(icons[4], IconSort.NAME))
        assertEquals("L", catalog.sectionLabel(icons[7], IconSort.NAME))
    }

    @Test fun `filter keys round trip`() {
        listOf(IconFilter.All, IconFilter.Favorites, IconFilter.Latest, IconFilter.InCategory("food"))
            .forEach { assertEquals(it, IconFilter.of(it.key)) }
        assertEquals(IconFilter.All, IconFilter.of(null))
        assertEquals(IconFilter.All, IconFilter.of("junk"))
    }
}
