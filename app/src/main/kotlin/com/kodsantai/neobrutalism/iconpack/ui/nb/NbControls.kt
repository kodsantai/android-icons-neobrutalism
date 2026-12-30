package com.kodsantai.neobrutalism.iconpack.ui.nb

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.kodsantai.neobrutalism.iconpack.R
import com.kodsantai.neobrutalism.iconpack.ui.theme.NbTheme
import com.kodsantai.neobrutalism.iconpack.ui.theme.NbType

@Composable
fun NbIcon(@DrawableRes icon: Int, tint: Color, modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Icon(painterResource(icon), contentDescription = null, modifier = modifier.size(size), tint = tint)
}

@Composable
fun NbButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = NbTheme.colors.primary,
    enabled: Boolean = true,
    large: Boolean = false,
    @DrawableRes icon: Int? = null,
) {
    val colors = NbTheme.colors
    val interactions = remember { MutableInteractionSource() }
    val content = when {
        !enabled -> colors.text.copy(alpha = NbDimens.DISABLED_ALPHA)
        color == colors.surface -> colors.text
        else -> colors.onColour
    }
    NbSurface(
        modifier.clickable(interactions, indication = null, enabled = enabled, role = Role.Button, onClick = onClick),
        color = if (enabled) color else colors.surface,
        shadow = if (enabled) NbDimens.shadow else 0.dp,
        interactions = interactions,
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .heightIn(min = if (large) 60.dp else NbDimens.minTouch)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) NbIcon(icon, content)
            Text(
                text,
                style = if (large) NbType.heading else NbType.label,
                color = content,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** A square icon button. Pass [checked] to make it a toggle, such as the favourite heart. */
@Composable
fun NbIconButton(
    @DrawableRes icon: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = NbTheme.colors.surface,
    enabled: Boolean = true,
    checked: Boolean? = null,
) {
    val colors = NbTheme.colors
    val interactions = remember { MutableInteractionSource() }
    val action = if (checked == null) {
        Modifier.clickable(interactions, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
    } else {
        Modifier.toggleable(checked, interactions, indication = null, enabled = enabled, role = Role.Checkbox) { onClick() }
    }
    NbSurface(
        modifier.size(NbDimens.minTouch).then(action).semantics { contentDescription = label },
        color = color,
        shadow = if (enabled) NbDimens.shadow else 0.dp,
        interactions = interactions,
        contentAlignment = Alignment.Center,
    ) {
        Box(contentAlignment = Alignment.Center) {
            NbIcon(
                icon,
                tint = when {
                    !enabled -> colors.text.copy(alpha = NbDimens.DISABLED_ALPHA)
                    color == colors.surface -> colors.text
                    else -> colors.onColour
                },
            )
        }
    }
}

/** One option out of several. Selection shows as a fill plus a check mark. */
@Composable
fun NbChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    count: Int? = null,
    @DrawableRes icon: Int? = null,
) {
    val interactions = remember { MutableInteractionSource() }
    ChipSurface(
        modifier.minimumInteractiveComponentSize()
            .selectable(selected, interactions, indication = null, role = Role.RadioButton, onClick = onClick),
        selected, interactions,
    ) { color ->
        (if (selected) R.drawable.nb_ic_check else icon)?.let { NbIcon(it, color, size = 16.dp) }
        ChipText(label, color)
        if (count != null) {
            Text(
                "%,d".format(count),
                style = NbType.chip,
                color = if (selected) color else NbTheme.colors.textMuted,
                maxLines = 1,
            )
        }
    }
}

/** An on/off chip. It is green when on. */
@Composable
fun NbToggle(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
) {
    val interactions = remember { MutableInteractionSource() }
    ChipSurface(
        modifier.minimumInteractiveComponentSize()
            .toggleable(checked, interactions, indication = null, role = Role.Switch, onValueChange = onChange),
        checked, interactions, selectedColor = NbTheme.colors.success,
    ) { color ->
        NbIcon(if (checked) R.drawable.nb_ic_check else icon, color, size = 16.dp)
        ChipText(label, color)
    }
}

/** A chip that opens a menu of [options]. */
@Composable
fun <T> NbDropdown(
    label: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NbTheme.colors
    val interactions = remember { MutableInteractionSource() }
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        ChipSurface(
            Modifier.minimumInteractiveComponentSize().clickable(
                interactions, indication = null, role = Role.DropdownList, onClick = { open = true },
            ),
            selected = false, interactions,
        ) { color ->
            ChipText(label, color)
            NbIcon(R.drawable.nb_ic_arrow_down, color, size = 16.dp)
        }
        if (open) {
            // An empty box under the chip, so the menu hangs from the chip's end.
            Box(Modifier.align(Alignment.BottomEnd)) {
                Popup(Alignment.TopEnd, onDismissRequest = { open = false }, properties = PopupProperties(focusable = true)) {
                    NbSurface {
                        Column(Modifier.width(IntrinsicSize.Max).padding(6.dp).selectableGroup()) {
                            for ((option, text) in options) {
                                MenuRow(text, option == selected) {
                                    open = false
                                    onSelect(option)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuRow(text: String, selected: Boolean, onClick: () -> Unit) {
    val colors = NbTheme.colors
    val color = if (selected) colors.onColour else colors.text
    Row(
        Modifier.fillMaxWidth().heightIn(min = NbDimens.minTouch)
            .clip(RectangleShape)
            .background(if (selected) colors.primary else colors.surface)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            Modifier.weight(1f),
            style = if (selected) NbType.rowTitle else NbType.body,
            color = color,
        )
        // Always takes its space, so the menu is as wide with a check as without.
        Box(Modifier.size(20.dp)) { if (selected) NbIcon(R.drawable.nb_ic_check, color) }
    }
}

/** A small label that isn't clickable. */
@Composable
fun NbTag(text: String, modifier: Modifier = Modifier, color: Color = NbTheme.colors.surface) {
    val colors = NbTheme.colors
    NbSurface(modifier, color, NbDimens.chipBorder, NbDimens.chipShadow) {
        Text(
            text,
            Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            style = NbType.chip,
            color = if (color == colors.surface) colors.text else colors.onColour,
        )
    }
}

@Composable
private fun ChipSurface(
    modifier: Modifier,
    selected: Boolean,
    interactions: MutableInteractionSource,
    selectedColor: Color = NbTheme.colors.primary,
    content: @Composable RowScope.(Color) -> Unit,
) {
    val colors = NbTheme.colors
    NbSurface(
        modifier,
        color = if (selected) selectedColor else colors.surface,
        border = NbDimens.chipBorder,
        shadow = NbDimens.chipShadow,
        interactions = interactions,
    ) {
        Row(
            Modifier.heightIn(min = 38.dp).padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) { content(if (selected) colors.onColour else colors.text) }
    }
}

@Composable
private fun ChipText(label: String, color: Color) {
    Text(
        label,
        style = NbType.chip,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
fun NbSearchField(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier) {
    val colors = NbTheme.colors
    val focus = LocalFocusManager.current
    val interactions = remember { MutableInteractionSource() }
    // Focus lifts the field, which makes its 3dp shadow read as 5dp, and draws the ring.
    NbSurface(modifier.fillMaxWidth(), shadow = NbDimens.shadowSm, interactions = interactions) {
        Row(Modifier.heightIn(min = 54.dp).padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            NbIcon(R.drawable.nb_ic_search, colors.text)
            BasicTextField(
                value = value,
                onValueChange = onChange,
                interactionSource = interactions,
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 8.dp),
                textStyle = NbType.body.copy(color = colors.text),
                singleLine = true,
                cursorBrush = SolidColor(colors.text),
                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                decorationBox = { field ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty()) Text(hint, style = NbType.body, color = colors.textMuted, maxLines = 1)
                        field()
                    }
                },
            )
            if (value.isNotEmpty()) {
                Box(
                    Modifier.size(NbDimens.minTouch).clickable(role = Role.Button) { onChange("") },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(R.drawable.nb_ic_close),
                        contentDescription = stringResource(R.string.search_clear),
                        modifier = Modifier.size(18.dp),
                        tint = colors.text,
                    )
                }
            }
        }
    }
}
