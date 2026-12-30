package com.kodsantai.neobrutalism.iconpack.ui.icons

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.kodsantai.neobrutalism.iconpack.Preview
import com.kodsantai.neobrutalism.iconpack.R
import com.kodsantai.neobrutalism.iconpack.core.IconSource
import com.kodsantai.neobrutalism.iconpack.data.PreviewBackground
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbButton
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbChip
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbDialog
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbDimens
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbIconButton
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbIconTile
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbSurface
import com.kodsantai.neobrutalism.iconpack.ui.theme.DarkColors
import com.kodsantai.neobrutalism.iconpack.ui.theme.LightColors
import com.kodsantai.neobrutalism.iconpack.ui.theme.NbTheme
import com.kodsantai.neobrutalism.iconpack.ui.theme.NbType
import kotlinx.coroutines.delay

class IconDialogActions(
    val move: (Int) -> Unit,
    val setFavorite: (Boolean) -> Unit,
    val setBackground: (PreviewBackground) -> Unit,
    val copyName: () -> Unit,
    val share: () -> Unit,
    /** Null when no support email is set. */
    val report: (() -> Unit)?,
    /** Only in picker mode. */
    val use: (() -> Unit)?,
    /** Shows the licences, from the credit line under the icon's name. */
    val openLicences: () -> Unit,
    val dismiss: () -> Unit,
)

/** The credit line of an icon, or null when its source needs none: our own artwork, or a catalog without sources. */
@StringRes
fun IconSource?.credit(): Int? = when (this) {
    IconSource.ARCTICONS -> R.string.credit_arcticons
    IconSource.LAWNICONS -> R.string.credit_lawnicons
    IconSource.ORIGINAL, null -> null
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IconDialog(preview: Preview, favorite: Boolean, background: PreviewBackground?, actions: IconDialogActions) {
    val colors = NbTheme.colors
    val icon = preview.icon
    val shown = background ?: if (colors.isDark) PreviewBackground.DARK else PreviewBackground.LIGHT

    // Counts taps, so copying twice restarts the confirmation.
    var copies by remember(icon) { mutableIntStateOf(0) }
    var confirmed by remember(icon) { mutableIntStateOf(0) }
    LaunchedEffect(icon, copies) {
        if (copies > 0) {
            delay(1_500)
            confirmed = copies
        }
    }

    NbDialog(actions.dismiss) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            NbIconButton(R.drawable.nb_ic_close, stringResource(R.string.close), actions.dismiss)
            NbIconButton(
                icon = if (favorite) R.drawable.nb_ic_heart_filled else R.drawable.nb_ic_heart,
                label = stringResource(R.string.favorite),
                onClick = { actions.setFavorite(!favorite) },
                color = if (favorite) colors.accent else colors.surface,
                checked = favorite,
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NbIconButton(
                R.drawable.nb_ic_chevron_left, stringResource(R.string.previous_icon),
                onClick = { actions.move(-1) }, enabled = preview.hasPrevious,
            )
            NbSurface(Modifier.weight(1f, fill = false).widthIn(max = 210.dp).aspectRatio(1f)) {
                Box(
                    Modifier.padding(NbDimens.border).clip(RectangleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    PreviewBackdrop(shown, Modifier.matchParentSize())
                    // The plate belongs to dark surfaces, so it follows the preview rather than the app theme.
                    NbIconTile(
                        icon.drawable, 152.dp,
                        plate = DarkColors.iconPlate.takeIf { shown == PreviewBackground.DARK },
                    )
                }
            }
            NbIconButton(
                R.drawable.nb_ic_chevron_right, stringResource(R.string.next_icon),
                onClick = { actions.move(1) }, enabled = preview.hasNext,
            )
        }
        Spacer(Modifier.height(12.dp))
        FlowRow(
            Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            for ((option, label) in listOf(
                PreviewBackground.LIGHT to R.string.preview_light,
                PreviewBackground.DARK to R.string.preview_dark,
                PreviewBackground.WALLPAPER to R.string.preview_wallpaper,
            )) {
                NbChip(stringResource(label), option == shown, { actions.setBackground(option) })
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            icon.name,
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = NbType.heading.copy(fontSize = NbType.title.fontSize * 0.8f, lineHeight = NbType.title.lineHeight),
            color = colors.text,
            textAlign = TextAlign.Center,
        )
        Text(icon.drawable, style = NbType.small, color = colors.textMuted, textAlign = TextAlign.Center)
        icon.source.credit()?.let { credit ->
            Text(
                stringResource(credit),
                Modifier.minimumInteractiveComponentSize()
                    .clickable(onClickLabel = stringResource(R.string.credit_open), role = Role.Button, onClick = actions.openLicences),
                style = NbType.chip,
                color = colors.textMuted,
                textDecoration = TextDecoration.Underline,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (actions.use != null) {
                NbButton(stringResource(R.string.picker_use), actions.use, Modifier.weight(1f))
            } else {
                val copied = copies > confirmed
                NbButton(
                    stringResource(if (copied) R.string.copied else R.string.copy_name),
                    onClick = {
                        copies++
                        actions.copyName()
                    },
                    Modifier.weight(1f),
                    color = if (copied) colors.success else colors.primary,
                    icon = if (copied) R.drawable.nb_ic_check else R.drawable.nb_ic_copy,
                )
            }
            NbIconButton(R.drawable.nb_ic_share, stringResource(R.string.share_icon), actions.share)
        }
        if (actions.report != null) {
            Spacer(Modifier.height(12.dp))
            NbButton(
                stringResource(R.string.report_problem), actions.report,
                Modifier.fillMaxWidth(), color = colors.surface, icon = R.drawable.nb_ic_flag,
            )
        }
    }
}

@Composable
private fun PreviewBackdrop(background: PreviewBackground, modifier: Modifier) = when (background) {
    PreviewBackground.LIGHT -> Box(modifier.background(LightColors.background))
    PreviewBackground.DARK -> Box(modifier.background(DarkColors.background))
    PreviewBackground.WALLPAPER -> WallpaperPattern(modifier)
}

/** Stands in for a real wallpaper, which would need a permission to read. */
@Composable
private fun WallpaperPattern(modifier: Modifier) {
    // The accents are the same in both themes.
    val colors = NbTheme.colors
    Canvas(modifier) {
        val ink = colors.onColour
        val line = Stroke(3.dp.toPx())
        val w = size.width
        drawRect(colors.info)
        fun disc(color: Color, x: Float, y: Float, r: Float) {
            drawCircle(color, r * w, Offset(x * w, y * w))
            drawCircle(ink, r * w, Offset(x * w, y * w), style = line)
        }
        disc(colors.primary, 0.12f, 0.14f, 0.24f)
        disc(colors.accent, 0.95f, 0.85f, 0.32f)
        rotate(-18f) {
            val topLeft = Offset(-0.2f * w, 0.62f * w)
            val band = Size(1.4f * w, 0.18f * w)
            drawRect(colors.success, topLeft, band)
            drawRect(ink, topLeft, band, style = line)
        }
    }
}
