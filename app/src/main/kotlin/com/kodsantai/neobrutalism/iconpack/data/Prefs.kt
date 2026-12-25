package com.kodsantai.neobrutalism.iconpack.data

import android.content.Context
import androidx.core.content.edit
import com.kodsantai.neobrutalism.iconpack.core.IconSort
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class PreviewBackground { LIGHT, DARK, WALLPAPER }

class Prefs(context: Context) {
    private val store = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    // The set returned by SharedPreferences must not be modified, so copy it.
    private val _favorites = MutableStateFlow(store.getStringSet("favorites", null).orEmpty().toSet())
    private val _theme = MutableStateFlow(read("theme", ThemeMode.SYSTEM))
    private val _sort = MutableStateFlow(read("sort", IconSort.DEFAULT))
    private val _previewBackground = MutableStateFlow(
        PreviewBackground.entries.find { it.name == store.getString("preview_bg", null) },
    )

    /** Drawable names. */
    val favorites = _favorites.asStateFlow()
    val theme = _theme.asStateFlow()
    val sort = _sort.asStateFlow()

    /** Null until the user picks one, so the preview can follow the theme. */
    val previewBackground: StateFlow<PreviewBackground?> = _previewBackground.asStateFlow()

    fun setFavorite(drawable: String, favorite: Boolean) {
        val next = if (favorite) _favorites.value + drawable else _favorites.value - drawable
        _favorites.value = next
        store.edit { putStringSet("favorites", next) }
    }

    fun setTheme(value: ThemeMode) = save("theme", value, _theme)
    fun setSort(value: IconSort) = save("sort", value, _sort)
    fun setPreviewBackground(value: PreviewBackground) = save("preview_bg", value, _previewBackground)

    private inline fun <reified T : Enum<T>> read(key: String, default: T): T =
        enumValues<T>().find { it.name == store.getString(key, null) } ?: default

    private fun <T : Enum<*>> save(key: String, value: T, flow: MutableStateFlow<in T>) {
        flow.value = value
        store.edit { putString(key, value.name) }
    }
}
