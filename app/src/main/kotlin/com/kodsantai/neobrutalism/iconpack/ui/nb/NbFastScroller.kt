package com.kodsantai.neobrutalism.iconpack.ui.nb

import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.kodsantai.neobrutalism.iconpack.ui.theme.NbTheme
import com.kodsantai.neobrutalism.iconpack.ui.theme.NbType
import kotlin.math.roundToInt

private val THUMB_HEIGHT = 56.dp

/** A draggable thumb with a bubble naming the section under it. TalkBack users scroll the grid itself instead. */
@Composable
fun NbFastScroller(state: LazyGridState, labelAt: (Int) -> String, modifier: Modifier = Modifier) {
    val scrollable by remember(state) {
        derivedStateOf {
            val info = state.layoutInfo
            info.totalItemsCount > info.visibleItemsInfo.size * 2 && info.visibleItemsInfo.isNotEmpty()
        }
    }
    if (!scrollable) return

    val colors = NbTheme.colors
    val label by rememberUpdatedState(labelAt)
    var dragged by remember { mutableStateOf<Float?>(null) }
    BoxWithConstraints(modifier.fillMaxHeight().width(28.dp).clearAndSetSemantics {}) {
        val track = with(LocalDensity.current) { (maxHeight - THUMB_HEIGHT).toPx() }.coerceAtLeast(1f)
        // Read in the layout phase only, so scrolling doesn't recompose.
        val position = {
            dragged ?: state.layoutInfo.let { info ->
                val last = (info.totalItemsCount - info.visibleItemsInfo.size).coerceAtLeast(1)
                (state.firstVisibleItemIndex.toFloat() / last).coerceIn(0f, 1f)
            }
        }
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset { IntOffset(0, (position() * track).roundToInt()) }
                .systemGestureExclusion()
                .size(width = 28.dp, height = THUMB_HEIGHT)
                .pointerInput(state, track) {
                    detectVerticalDragGestures(
                        onDragStart = { dragged = position() },
                        onDragEnd = { dragged = null },
                        onDragCancel = { dragged = null },
                    ) { change, amount ->
                        change.consume()
                        val next = ((dragged ?: position()) + amount / track).coerceIn(0f, 1f)
                        dragged = next
                        val last = state.layoutInfo.totalItemsCount - 1
                        state.requestScrollToItem((next * last).roundToInt().coerceAtLeast(0))
                    }
                },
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
        dragged?.let { at ->
            val last = (state.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
            val text = label((at * last).roundToInt())
            if (text.isNotEmpty()) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset { IntOffset(-36.dp.roundToPx(), (at * track).roundToInt()) }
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
}
