package com.kodsantai.neobrutalism.iconpack.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kodsantai.neobrutalism.iconpack.DeviceState
import com.kodsantai.neobrutalism.iconpack.MainViewModel
import com.kodsantai.neobrutalism.iconpack.R
import com.kodsantai.neobrutalism.iconpack.core.Catalog
import com.kodsantai.neobrutalism.iconpack.data.ThemeMode
import com.kodsantai.neobrutalism.iconpack.data.heroIcons
import com.kodsantai.neobrutalism.iconpack.launcher.InstalledLauncher
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbButton
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbCard
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbChip
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbGlyph
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbHeading
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbIconTile
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbListGroup
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbListRow
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbProgressBar
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbTag
import com.kodsantai.neobrutalism.iconpack.ui.theme.NbTheme
import com.kodsantai.neobrutalism.iconpack.ui.theme.NbType
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.FormatStyle

class SettingsActions(
    val apply: () -> Unit,
    val request: () -> Unit,
    val whatsNew: () -> Unit,
    val licences: () -> Unit,
    /** Null when no support email is set. */
    val contact: (() -> Unit)?,
    /** Null when no URL is set. */
    val privacy: (() -> Unit)?,
)

@Composable
fun SettingsScreen(
    vm: MainViewModel,
    listState: LazyListState,
    bottomPadding: Dp,
    versionName: String,
    actions: SettingsActions,
    modifier: Modifier = Modifier,
) {
    val catalog = vm.catalog.collectAsStateWithLifecycle().value ?: return
    val device by vm.device.collectAsStateWithLifecycle()
    val launcher by vm.launcher.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val theme by vm.prefs.theme.collectAsStateWithLifecycle()
    val colors = NbTheme.colors

    LazyColumn(
        modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 12.dp, top = 16.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val row = Modifier.widthIn(max = 640.dp).fillMaxWidth()
        item(key = "header") { Header(catalog, row) }
        item(key = "hero") { Hero(catalog, row) }
        item(key = "apply") {
            NbButton(applyLabel(launcher), actions.apply, row, color = colors.accent, large = true)
        }
        item(key = "progress") { Progress(device, actions.request.takeIf { vm.config.supportEmail != null }, row) }
        item(key = "new") {
            NbListRow(
                stringResource(R.string.whats_new), actions.whatsNew, row,
                subtitle = stringResource(R.string.version, versionName),
                leading = { NbGlyph(R.drawable.nb_ic_star, colors.primary) },
            )
        }

        item(key = "categories") { NbHeading(stringResource(R.string.categories), row.padding(top = 12.dp)) }
        item(key = "category_list") {
            NbListGroup(categories.size, row) { index ->
                val sample = categories[index]
                NbListRow(
                    sample.category.title, { vm.openCategory(sample.category.id) },
                    subtitle = pluralStringResource(R.plurals.icon_count, sample.category.count, sample.category.count),
                    grouped = true,
                    leading = {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            sample.icons.forEach { NbIconTile(it.drawable, 36.dp) }
                        }
                    },
                )
            }
        }

        item(key = "theme") { NbHeading(stringResource(R.string.theme), row.padding(top = 12.dp)) }
        item(key = "theme_options") { ThemePicker(theme, vm.prefs::setTheme, row) }

        item(key = "about") { NbHeading(stringResource(R.string.about), row.padding(top = 12.dp)) }
        item(key = "about_list") {
            val contact = stringResource(R.string.contact)
            val contactBody = stringResource(R.string.contact_body)
            val licences = stringResource(R.string.licences)
            val licencesBody = stringResource(R.string.licences_body)
            val privacy = stringResource(R.string.privacy)
            val privacyBody = stringResource(R.string.privacy_body)
            val rows = buildList<@Composable () -> Unit> {
                actions.contact?.let { go ->
                    add { NbListRow(contact, go, subtitle = contactBody, grouped = true) { NbGlyph(R.drawable.nb_ic_mail, colors.accent) } }
                }
                add { NbListRow(licences, actions.licences, subtitle = licencesBody, grouped = true) { NbGlyph(R.drawable.nb_ic_document, colors.success) } }
                actions.privacy?.let { go ->
                    add { NbListRow(privacy, go, subtitle = privacyBody, grouped = true) { NbGlyph(R.drawable.nb_ic_lock, colors.primary) } }
                }
            }
            NbListGroup(rows.size, row) { rows[it]() }
        }
        item(key = "version") {
            Text(
                stringResource(R.string.version, versionName),
                Modifier.padding(top = 8.dp),
                style = NbType.label,
                color = colors.textMuted,
            )
        }
    }
}

@Composable
private fun applyLabel(launcher: InstalledLauncher?): String {
    val support = launcher?.support ?: return stringResource(R.string.apply_choose)
    return stringResource(if (support.apply != null) R.string.apply_to else R.string.apply_how, launcher.label)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Header(catalog: Catalog, modifier: Modifier) {
    val meta = catalog.meta
    val date = remember(meta.date) {
        try {
            LocalDate.parse(meta.date).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
        } catch (_: DateTimeParseException) {
            null
        }
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(R.string.app_name),
            Modifier.semantics { heading() },
            style = NbType.title,
            color = NbTheme.colors.text,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            NbTag(pluralStringResource(R.plurals.icon_count, meta.iconCount, meta.iconCount), color = NbTheme.colors.primary)
            if (meta.showLatest) {
                NbTag(
                    pluralStringResource(R.plurals.new_count, meta.newCount, meta.newCount),
                    color = NbTheme.colors.success,
                )
            }
            if (date != null) NbTag(date)
        }
    }
}

@Composable
private fun Hero(catalog: Catalog, modifier: Modifier) {
    val icons = remember(catalog) { catalog.heroIcons() }
    NbCard(modifier, color = NbTheme.colors.primary) {
        icons.chunked(4).forEach { line ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                line.forEach { NbIconTile(it.drawable, 76.dp, plate = null) }
            }
        }
    }
}

@Composable
private fun Progress(device: DeviceState?, onRequest: (() -> Unit)?, modifier: Modifier) {
    val colors = NbTheme.colors
    NbCard(modifier) {
        if (device == null) {
            Text(stringResource(R.string.themed_loading), style = NbType.body, color = colors.textMuted)
            NbProgressBar(0f)
            return@NbCard
        }
        val coverage = device.coverage
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                NbHeading(stringResource(R.string.themed_percent, coverage.percent))
                Text(
                    stringResource(R.string.themed_count, coverage.themed, coverage.total),
                    style = NbType.body,
                    color = colors.textMuted,
                )
            }
            if (coverage.missing > 0 && onRequest != null) {
                NbButton(stringResource(R.string.request_count, coverage.missing), onRequest)
            }
        }
        NbProgressBar(if (coverage.total == 0) 0f else coverage.themed.toFloat() / coverage.total)
        when {
            coverage.missing == 0 && coverage.total > 0 -> R.string.themed_done
            coverage.missing > 0 && onRequest != null -> R.string.themed_missing
            else -> null
        }?.let { Text(stringResource(it), style = NbType.small, color = colors.textMuted) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemePicker(selected: ThemeMode, onSelect: (ThemeMode) -> Unit, modifier: Modifier) {
    FlowRow(modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((mode, label) in listOf(
            ThemeMode.SYSTEM to R.string.theme_system,
            ThemeMode.LIGHT to R.string.theme_light,
            ThemeMode.DARK to R.string.theme_dark,
        )) {
            NbChip(stringResource(label), mode == selected, { onSelect(mode) })
        }
    }
}
