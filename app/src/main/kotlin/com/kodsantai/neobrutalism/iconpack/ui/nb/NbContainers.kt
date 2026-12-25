package com.kodsantai.neobrutalism.iconpack.ui.nb

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kodsantai.neobrutalism.iconpack.R
import com.kodsantai.neobrutalism.iconpack.ui.theme.NbTheme
import com.kodsantai.neobrutalism.iconpack.ui.theme.NbType

@Composable
fun NbCard(
    modifier: Modifier = Modifier,
    color: Color = NbTheme.colors.surface,
    content: @Composable ColumnScope.() -> Unit,
) {
    NbSurface(modifier.fillMaxWidth(), color) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
fun NbHeading(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.semantics { heading() }, style = NbType.heading, color = NbTheme.colors.text)
}

/** A full-width row card with an optional leading slot. */
@Composable
fun NbListRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    val colors = NbTheme.colors
    val interactions = remember { MutableInteractionSource() }
    NbSurface(
        modifier.fillMaxWidth()
            .clickable(interactions, indication = null, role = Role.Button, onClick = onClick),
        interactions = interactions,
    ) {
        Row(
            Modifier.heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leading?.invoke()
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = NbType.heading.copy(fontSize = NbType.body.fontSize), color = colors.text)
                if (subtitle != null) Text(subtitle, style = NbType.small, color = colors.textMuted)
            }
            NbIcon(R.drawable.nb_ic_chevron_right, colors.text)
        }
    }
}

/** Leading slot for a row that has a glyph rather than icon previews. */
@Composable
fun NbGlyph(@DrawableRes icon: Int, color: Color) {
    val colors = NbTheme.colors
    Box(
        Modifier.size(40.dp).background(color, RoundedCornerShape(NbDimens.chipRadius))
            .border(NbDimens.chipBorder, colors.outline, RoundedCornerShape(NbDimens.chipRadius)),
        contentAlignment = Alignment.Center,
    ) { NbIcon(icon, colors.onColour) }
}

@Composable
fun NbProgressBar(fraction: Float, modifier: Modifier = Modifier) {
    val colors = NbTheme.colors
    val shape = RoundedCornerShape(NbDimens.chipRadius)
    val shown by animateFloatAsState(fraction.coerceIn(0f, 1f), label = "progress")
    Box(
        modifier.fillMaxWidth().height(24.dp)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f) }
            .clip(shape).background(colors.background).border(NbDimens.border, colors.outline, shape),
    ) {
        Box(
            Modifier.fillMaxHeight().fillMaxWidth(shown)
                .background(colors.success).border(NbDimens.border, colors.outline, shape),
        )
    }
}

/** A centred card over a dimmed screen. It scrolls when large text makes it taller than the screen. */
@Composable
fun NbDialog(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false)) {
        NbSurface(Modifier.safeDrawingPadding().padding(20.dp).widthIn(max = 420.dp).fillMaxWidth()) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content,
            )
        }
    }
}

/** A sheet with a title. [content] scrolls by itself, so it can hold a lazy list. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NbBottomSheet(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val colors = NbTheme.colors
    val shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    // Leaves the status bar and a strip of scrim to tap on, however long the content is.
    val maxHeight = with(LocalDensity.current) { (LocalWindowInfo.current.containerSize.height * 0.9f).toDp() }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        shape = shape,
        containerColor = colors.background,
        contentColor = colors.text,
        tonalElevation = 0.dp,
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0) },
    ) {
        Column(
            Modifier.fillMaxWidth().heightIn(max = maxHeight).border(NbDimens.border, colors.outline, shape)
                .navigationBarsPadding().padding(horizontal = 16.dp).padding(top = 12.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier.align(Alignment.CenterHorizontally).size(width = 44.dp, height = 6.dp)
                    .background(colors.outline, CircleShape),
            )
            Text(title, Modifier.semantics { heading() }, style = NbType.title, color = colors.text)
            content()
        }
    }
}

class NbNavItem(val label: String, val icon: Int)

/** A floating pill with every tab. The selected one has a fill and an outline. */
@Composable
fun NbBottomNav(items: List<NbNavItem>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = NbTheme.colors
    NbSurface(modifier, radius = 18.dp) {
        Row(Modifier.padding(8.dp).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items.forEachIndexed { index, item ->
                val current = index == selected
                val shape = RoundedCornerShape(NbDimens.radius)
                val content = if (current) colors.onColour else colors.text
                Row(
                    Modifier.heightIn(min = NbDimens.minTouch).clip(shape)
                        .then(
                            if (current) {
                                Modifier.background(colors.primary).border(NbDimens.chipBorder, colors.outline, shape)
                            } else {
                                Modifier
                            },
                        )
                        .selectable(current, interactionSource = null, indication = null, role = Role.Tab) { onSelect(index) }
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NbIcon(item.icon, content)
                    Text(item.label, style = NbType.label, color = content, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun NbEmptyState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int = R.drawable.nb_ic_search,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    val colors = NbTheme.colors
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        NbSurface(Modifier.size(84.dp), color = colors.accent, contentAlignment = Alignment.Center) {
            Box(contentAlignment = Alignment.Center) { NbIcon(icon, colors.onColour, size = 36.dp) }
        }
        Spacer(Modifier.height(4.dp))
        Text(title, style = NbType.heading, color = colors.text, textAlign = TextAlign.Center)
        Text(body, style = NbType.body, color = colors.textMuted, textAlign = TextAlign.Center)
        if (action != null) NbButton(action, onAction)
    }
}
