package com.kodsantai.neobrutalism.iconpack.data

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.createBitmap
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Draws icon vectors into bitmaps off the main thread and caches them by exact pixel size. */
class IconBitmapLoader(private val context: Context) {
    private val dispatcher = Dispatchers.Default.limitedParallelism(4)
    private val ids = ConcurrentHashMap<String, Int>()
    private val cache = object : LruCache<Pair<String, Int>, ImageBitmap>(
        minOf(48L * 1024 * 1024, Runtime.getRuntime().maxMemory() / 6).toInt(),
    ) {
        override fun sizeOf(key: Pair<String, Int>, value: ImageBitmap) = value.asAndroidBitmap().byteCount
    }

    fun cached(drawable: String, sizePx: Int): ImageBitmap? = cache[drawable to sizePx]

    suspend fun load(drawable: String, sizePx: Int): ImageBitmap? = cached(drawable, sizePx) ?: withContext(dispatcher) {
        render(drawable, sizePx)?.asImageBitmap()?.also { cache.put(drawable to sizePx, it) }
    }

    /** A new, uncached bitmap for sharing or for a launcher. Null if there is no such drawable. */
    suspend fun export(drawable: String, sizePx: Int): Bitmap? = withContext(dispatcher) { render(drawable, sizePx) }

    /** The catalog only has names, as launchers do. 0 when missing. */
    @SuppressLint("DiscouragedApi")
    fun resourceId(drawable: String): Int = ids.getOrPut(drawable) {
        context.resources.getIdentifier(drawable, "drawable", context.packageName)
    }

    private fun render(drawable: String, sizePx: Int): Bitmap? {
        val id = resourceId(drawable)
        if (id == 0 || sizePx <= 0) return null
        // mutate() because two threads may draw the same icon at different sizes.
        val icon = context.getDrawable(id)?.mutate() ?: return null
        return createBitmap(sizePx, sizePx).also {
            icon.setBounds(0, 0, sizePx, sizePx)
            icon.draw(Canvas(it))
        }
    }
}
