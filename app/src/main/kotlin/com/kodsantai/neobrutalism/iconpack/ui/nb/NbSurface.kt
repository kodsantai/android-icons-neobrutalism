package com.kodsantai.neobrutalism.iconpack.ui.nb

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kodsantai.neobrutalism.iconpack.ui.theme.NbTheme

object NbDimens {
    val border = 3.dp
    val chipBorder = 2.dp

    /** Hard shadows: no blur, always falling to the bottom right. */
    val shadowSm = 3.dp
    val shadow = 5.dp
    val shadowLg = 8.dp
    val chipShadow = shadowSm
    val minTouch = 48.dp

    /** Hover and focus move the surface up and left, so its shadow shows this much more. */
    val lift = 2.dp
    val focusRing = 3.dp
    val focusGap = 3.dp

    /** Content of a disabled component. */
    const val DISABLED_ALPHA = 0.38f
}

/**
 * The base of every component: a flat fill, a chunky outline and a hard shadow. When [interactions] reports a
 * press, the surface moves down onto its shadow. On hover or focus it lifts, and focus also draws a ring outside
 * the border. Callers add the click handling to [modifier].
 */
@Composable
fun NbSurface(
    modifier: Modifier = Modifier,
    color: Color = NbTheme.colors.surface,
    border: Dp = NbDimens.border,
    shadow: Dp = NbDimens.shadow,
    interactions: InteractionSource? = null,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = NbTheme.colors
    val shape = RectangleShape
    val depth = interactions?.pressDepth()
    val focused = interactions?.collectIsFocusedAsState()?.value == true
    val hovered = interactions?.collectIsHoveredAsState()?.value == true
    val lifted = (focused || hovered) && shadow > 0.dp
    // The shadow falls to the right in RTL too, because the icons have theirs baked in.
    Box(
        modifier
            .drawBehind {
                val offset = shadow.toPx()
                if (offset > 0) {
                    drawRect(
                        color = colors.shadow,
                        topLeft = Offset(offset, offset),
                        size = Size(size.width - offset, size.height - offset),
                    )
                }
            }
            .absolutePadding(right = shadow, bottom = shadow)
            .graphicsLayer {
                // The shadow stays put, so a lift shows as a longer shadow.
                val shift = surfaceShift(shadow.toPx(), NbDimens.lift.toPx(), lifted, depth?.value ?: 0f)
                translationX = shift
                translationY = shift
            }
            .then(if (focused) Modifier.focusRing(colors.focusRing) else Modifier)
            .background(color, shape)
            .border(border, colors.outline, shape),
        contentAlignment = contentAlignment,
        propagateMinConstraints = true,
        content = content,
    )
}

/** There is no ripple, so keyboard and remote users get a ring set off from the border by a gap. */
private fun Modifier.focusRing(color: Color) = drawBehind {
    val outside = (NbDimens.focusGap + NbDimens.focusRing / 2).toPx()
    drawRect(
        color = color,
        topLeft = Offset(-outside, -outside),
        size = Size(size.width + outside * 2, size.height + outside * 2),
        style = Stroke(NbDimens.focusRing.toPx()),
    )
}

/**
 * How far the body moves down and right. At rest it is 0, or -[lift] when lifted. A full press ([depth] 1) always
 * ends flush with the shadow, at [shadow].
 */
internal fun surfaceShift(shadow: Float, lift: Float, lifted: Boolean, depth: Float): Float {
    val rest = if (lifted) -lift else 0f
    return rest + (shadow - rest) * depth
}

/**
 * 0 at rest, 1 fully pressed. Each step runs to its end before the next one starts, so even a quick tap shows.
 * Compose finishes it at once when the user has turned animations off.
 */
@Composable
fun InteractionSource.pressDepth(): State<Float> {
    val depth = remember(this) { Animatable(0f) }
    LaunchedEffect(this) {
        interactions.collect {
            when (it) {
                is PressInteraction.Press -> depth.animateTo(1f, tween(80))
                is PressInteraction.Release, is PressInteraction.Cancel -> depth.animateTo(0f, tween(80))
            }
        }
    }
    return depth.asState()
}
