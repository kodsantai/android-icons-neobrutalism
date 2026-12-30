package com.kodsantai.neobrutalism.iconpack.data

import com.kodsantai.neobrutalism.iconpack.core.Catalog
import com.kodsantai.neobrutalism.iconpack.core.IconEntry

/** Shown in the hero card. */
private val HERO = listOf(
    "whatsapp", "instagram", "youtube", "spotify", "google_mail", "google_maps", "telegram", "google_chrome",
)

/** Shown next to category names, so people recognise the category at a glance. */
private val FAMILIAR = setOf(
    "generic_dialer", "generic_camera", "generic_settings", "google_mail", "google_maps", "google_play_store",
    "samsung_notes", "samsung_health", "samsung_browser", "instagram", "facebook", "tiktok",
    "whatsapp", "telegram", "messenger", "youtube", "spotify", "netflix", "google_photos", "snapseed", "adobe_lightroom",
    "minecraft", "roblox", "pokemon_go", "paypal", "revolut", "wise", "amazon_shopping", "ebay", "ikea",
    "ubereats", "mcdonalds", "starbucks", "uber", "airbnb", "waze", "strava", "fitbit", "headspace",
    "duolingo", "khan_academy", "coursera", "notion", "microsoft_word", "todoist", "bbc_news", "medium", "flipboard",
    "generic_files", "bitwarden", "termux", "accuweather", "windy", "nova_launcher", "lawnchair", "zedge",
)

/** Names missing from the catalog are skipped, and ordinary icons fill the gaps. */
fun Catalog.heroIcons(): List<IconEntry> =
    (HERO.mapNotNull { icon(it) } + icons.take(HERO.size)).distinct().take(HERO.size)

/** Three icons for a category: familiar ones if it has any, then ones spread across it for variety. */
fun sampleIcons(icons: List<IconEntry>): List<IconEntry> {
    val spread = List(3) { icons.getOrNull(it * icons.size / 3) }.filterNotNull()
    return (icons.filter { it.drawable in FAMILIAR } + spread).distinct().take(3)
}
