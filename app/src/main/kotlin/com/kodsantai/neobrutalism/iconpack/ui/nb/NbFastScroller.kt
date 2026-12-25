package com.kodsantai.neobrutalism.iconpack.ui.nb

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kodsantai.neobrutalism.iconpack.ui.theme.NbTheme
import com.kodsantai.neobrutalism.iconpack.ui.theme.NbType
import kotlin.math.abs
import kotlin.math.roundToInt

private val THUMB_HEIGHT = 56.dp

/**
 * Adds a draggable thumb to the grid in [content], with a bubble naming the section under it. TalkBack users
 * scroll the grid itself instead.
 *
 * The touch target is wider than the thumb and overlaps the last column. So the gesture is watched from here,
 * above the grid: a drag that starts on the thumb is taken before the grid sees it, and a tap is left alone.
 */
@Composable
fun NbFastScroller(
    state: LazyGridState,
    itemCount: Int,
    labelAt: (Int) -> String,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val scrollable by remember(state) {
        derivedStateOf {
            val info = state.layoutInfo
            info.totalItemsCount > info.visibleItemsInfo.size * 2 && info.visibleItemsInfo.isNotEmpty()
        }
    }
    var dragged by remember { mutableStateOf<Float?>(null) }
    // Only read while laying out or handling touches, so scrolling doesn't recompose.
    val position = {
        dragged ?: state.layoutInfo.let { info ->
            val last = (info.totalItemsCount - info.visibleItemsInfo.size).coerceAtLeast(1)
            (state.firstVisibleItemIndex.toFloat() / last).coerceIn(0f, 1f)
        }
    }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    Box(
        modifier.pointerInput(state, bottomPadding, rtl) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val track = (size.height - (bottomPadding + THUMB_HEIGHT).toPx()).coerceAtLeast(1f)
                val top = position() * track
                val fromEdge = if (rtl) down.position.x else size.width - down.position.x
                val onThumb = fromEdge <= NbDimens.minTouch.toPx() && down.position.y in top..top + THUMB_HEIGHT.toPx()
                if (!scrollable || !onThumb) return@awaitEachGesture

                var moved = 0f
                try {
                    while (true) {
                        val change = awaitPointerEvent(PointerEventPass.Initial).changes.find { it.id == down.id }
                        if (change == null || !change.pressed) break
                        val amount = change.positionChange().y
                        moved += amount
                        if (dragged == null && abs(moved) <= viewConfiguration.touchSlop) continue
                        change.consume()
                        val next = (position() + amount / track).coerceIn(0f, 1f)
                        dragged = next
                        val last = (state.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
                        state.requestScrollToItem((next * last).roundToInt())
                    }
                } finally {
                    dragged = null
                }
            }
        },
    ) {
        content()
        if (scrollable) {
            Thumb(
                position, dragged, itemCount, labelAt,
                Modifier.align(Alignment.TopEnd).padding(bottom = bottomPadding),
            )
        }
    }
}

@Composable
private fun Thumb(
    position: () -> Float,
    dragged: Float?,
    itemCount: Int,
    labelAt: (Int) -> String,
    modifier: Modifier,
) {
    val colors = NbTheme.colors
    BoxWithConstraints(modifier.fillMaxHeight().width(NbDimens.minTouch).clearAndSetSemantics {}) {
        val track = with(LocalDensity.current) { (maxHeight - THUMB_HEIGHT).toPx() }.coerceAtLeast(1f)
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset { IntOffset(0, (position() * track).roundToInt()) }
                .systemGestureExclusion()
                .size(width = NbDimens.minTouch, height = THUMB_HEIGHT),
            contentAlignment = Alignment.CenterEnd,
        ) {
            NbSurface(
                Modifier.padding(end = 4.dp).size(width = 14.dp, height = THUMB_HEIGHT),
                color = if (dragged != null) colors.accent else colors.primary,
                radius = 6.dp,
                border = NbDimens.chipBorder,
                shadow = NbDimens.chipShadow,
            ) {}
        }
        val text = dragged?.let { labelAt((it * (itemCount - 1)).roundToInt()) }.orEmpty()
        if (text.isNotEmpty()) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset { IntOffset(-36.dp.roundToPx(), (position() * track).roundToInt()) }
                    .wrapContentWidth(Alignment.End, unbounded = true),
            ) {
                NbSurface(color = colors.primary) {
                    Text(
                        text,
                        Modifier.padding(horizontal = 16.dp, vertical = 10.dp).widthIn(max = 200.dp),
                        style = NbType.heading,
                        color = colors.onColour,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
