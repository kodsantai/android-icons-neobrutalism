package com.kodsantai.neobrutalism.iconpack.ui.nb

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kodsantai.neobrutalism.iconpack.data.IconBitmapLoader
import com.kodsantai.neobrutalism.iconpack.ui.theme.NbTheme

val LocalIconLoader = staticCompositionLocalOf<IconBitmapLoader> { error("No IconBitmapLoader provided") }

/**
 * An icon from the pack, drawn off the main thread. It has an outlined placeholder until it is ready, and a
 * [plate] behind it in dark mode so its black border stays visible.
 */
@Composable
fun NbIconTile(drawable: String, size: Dp, modifier: Modifier = Modifier, plate: Color? = NbTheme.colors.iconPlate) {
    val loader = LocalIconLoader.current
    // Same inset with and without a plate, so nothing moves when the theme changes.
    val inset = size / 16
    val pixels = with(LocalDensity.current) { (size - inset * 2).roundToPx() }
    var bitmap by remember(drawable, pixels) { mutableStateOf(loader.cached(drawable, pixels)) }
    if (bitmap == null) {
        LaunchedEffect(drawable, pixels) { bitmap = loader.load(drawable, pixels) }
    }
    val shape = RoundedCornerShape(size / 5)
    Box(
        modifier.size(size)
            .then(if (plate != null) Modifier.background(plate, shape) else Modifier)
            .padding(inset),
    ) {
        val ready = bitmap
        if (ready != null) {
            Image(ready, contentDescription = null, modifier = Modifier.matchParentSize())
        } else {
            Box(Modifier.matchParentSize().border(2.dp, NbTheme.colors.outline.copy(alpha = 0.2f), shape))
        }
    }
}
