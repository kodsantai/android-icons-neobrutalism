package com.kodsantai.neobrutalism.iconpack.ui.nb

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.shape.AbsoluteRoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kodsantai.neobrutalism.iconpack.ui.theme.NbTheme

object NbDimens {
    val border = 3.dp
    val radius = 12.dp
    val shadow = 4.dp
    val chipBorder = 2.dp
    val chipRadius = 8.dp
    val chipShadow = 2.dp
    val minTouch = 48.dp
}

/**
 * The base of every component: a flat fill, a chunky outline and a hard shadow. When [interactions] reports a
 * press, the surface moves down onto its shadow. Callers add the click handling to [modifier].
 */
@Composable
fun NbSurface(
    modifier: Modifier = Modifier,
    color: Color = NbTheme.colors.surface,
    radius: Dp = NbDimens.radius,
    border: Dp = NbDimens.border,
    shadow: Dp = NbDimens.shadow,
    interactions: InteractionSource? = null,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = NbTheme.colors
    val shape = AbsoluteRoundedCornerShape(radius)
    val depth = interactions?.pressDepth()
    val focused = interactions?.collectIsFocusedAsState()?.value == true
    // The shadow falls to the right in RTL too, because the icons have theirs baked in.
    Box(
        modifier
            .drawBehind {
                val offset = shadow.toPx()
                if (offset > 0) {
                    drawRoundRect(
                        color = colors.shadow,
                        topLeft = Offset(offset, offset),
                        size = Size(size.width - offset, size.height - offset),
                        cornerRadius = CornerRadius(radius.toPx()),
                    )
                }
            }
            .absolutePadding(right = shadow, bottom = shadow)
            .graphicsLayer {
                val shift = shadow.toPx() * (depth?.value ?: 0f)
                translationX = shift
                translationY = shift
            }
            .background(color, shape)
            // There is no ripple, so keyboard and remote users get a coloured outline instead.
            .border(border, if (focused) colors.accent else colors.outline, shape),
        contentAlignment = contentAlignment,
        propagateMinConstraints = true,
        content = content,
    )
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
