package com.kodsantai.neobrutalism.iconpack.ui.settings

import androidx.annotation.ArrayRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.kodsantai.neobrutalism.iconpack.IconPackApp
import com.kodsantai.neobrutalism.iconpack.R
import com.kodsantai.neobrutalism.iconpack.core.Component
import com.kodsantai.neobrutalism.iconpack.core.Launchers
import com.kodsantai.neobrutalism.iconpack.core.MAX_REQUEST_APPS
import com.kodsantai.neobrutalism.iconpack.core.IconSource
import com.kodsantai.neobrutalism.iconpack.core.ManualSteps
import com.kodsantai.neobrutalism.iconpack.data.InstalledApp
import com.kodsantai.neobrutalism.iconpack.launcher.InstalledLauncher
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbBottomSheet
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbButton
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbCard
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbDimens
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbHeading
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbIcon
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbListRow
import com.kodsantai.neobrutalism.iconpack.ui.theme.NbTheme
import com.kodsantai.neobrutalism.iconpack.ui.theme.NbType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@ArrayRes
private fun ManualSteps.text() = when (this) {
    ManualSteps.GENERIC -> R.array.steps_generic
    ManualSteps.HOME_SETTINGS -> R.array.steps_home_settings
    ManualSteps.KISS -> R.array.steps_kiss
    ManualSteps.KVAESITSO -> R.array.steps_kvaesitso
    ManualSteps.NOTHING -> R.array.steps_nothing
    ManualSteps.COLOR_OS -> R.array.steps_color_os
    ManualSteps.SAMSUNG -> R.array.steps_samsung
}

@Composable
private fun Body(text: String, muted: Boolean = false) =
    Text(text, style = NbType.body, color = if (muted) NbTheme.colors.textMuted else NbTheme.colors.text)

/** Numbered steps for launchers without direct apply, and the fallback when direct apply fails. */
@Composable
fun ApplyStepsSheet(launcher: InstalledLauncher, onOpen: () -> Unit, onDismiss: () -> Unit) {
    val colors = NbTheme.colors
    val steps = launcher.support?.steps ?: ManualSteps.GENERIC
    NbBottomSheet(stringResource(R.string.apply_steps_title, launcher.label), onDismiss) {
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Body(stringResource(R.string.apply_steps_body), muted = true)
            NbCard {
                stringArrayResource(steps.text()).forEachIndexed { index, step ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        val shape = RectangleShape
                        Box(
                            Modifier.size(30.dp).background(colors.primary, shape)
                                .border(NbDimens.chipBorder, colors.outline, shape),
                            contentAlignment = Alignment.Center,
                        ) { Text("${index + 1}", style = NbType.label, color = colors.onColour) }
                        Box(Modifier.weight(1f).padding(top = 4.dp)) { Body(step) }
                    }
                }
            }
        }
        NbButton(stringResource(R.string.open_launcher), onOpen, Modifier.fillMaxWidth(), color = colors.accent, large = true)
    }
}

/** For a default launcher without icon pack support, or none at all. */
@Composable
fun LaunchersSheet(
    current: InstalledLauncher?,
    supported: List<InstalledLauncher>,
    onChoose: (InstalledLauncher) -> Unit,
    onDismiss: () -> Unit,
) {
    NbBottomSheet(stringResource(R.string.launchers_title), onDismiss) {
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val text = when {
                supported.isEmpty() && current != null -> stringResource(R.string.launchers_none, current.label)
                supported.isEmpty() -> stringResource(R.string.launchers_none_unknown)
                current != null -> stringResource(R.string.launchers_unsupported, current.label)
                else -> stringResource(R.string.launchers_unknown)
            }
            Body(text)
            if (supported.isEmpty()) {
                NbCard(color = NbTheme.colors.primary) {
                    Text(
                        stringResource(R.string.launchers_try, Launchers.suggested.joinToString()),
                        style = NbType.body,
                        color = NbTheme.colors.onColour,
                    )
                }
            }
            supported.forEach { NbListRow(it.label, { onChoose(it) }) }
        }
    }
}

enum class SendResult { SENT, NO_MAIL_APP, FAILED }

@Composable
fun RequestSheet(
    apps: List<InstalledApp>,
    email: String,
    loadIcon: suspend (Component, Int) -> ImageBitmap?,
    onSend: suspend (List<InstalledApp>) -> SendResult,
    onCopy: (List<InstalledApp>) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = NbTheme.colors
    // Components as text, or null until the user changes the default choice of the first apps.
    var picked by rememberSaveable { mutableStateOf<Set<String>?>(null) }
    var sending by remember { mutableStateOf<List<InstalledApp>?>(null) }
    var noMailApp by rememberSaveable { mutableStateOf(false) }
    val chosen = picked?.let { names -> apps.filter { it.component.toString() in names } } ?: apps.take(MAX_REQUEST_APPS)
    val selected = chosen.map { it.component.toString() }.toSet()

    LaunchedEffect(sending) {
        val batch = sending ?: return@LaunchedEffect
        when (onSend(batch)) {
            SendResult.SENT -> onDismiss()
            SendResult.NO_MAIL_APP -> noMailApp = true
            SendResult.FAILED -> Unit
        }
        sending = null
    }

    NbBottomSheet(stringResource(R.string.request_title), onDismiss) {
        LazyColumn(
            Modifier.weight(1f, fill = false),
            contentPadding = PaddingValues(bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Body(pluralStringResource(R.plurals.request_body, MAX_REQUEST_APPS, MAX_REQUEST_APPS))
                    Text(stringResource(R.string.request_privacy), style = NbType.small, color = colors.textMuted)
                }
            }
            items(apps, key = { it.component.toString() }) { app ->
                val component = app.component.toString()
                val on = component in selected
                RequestRow(app, on, enabled = on || selected.size < MAX_REQUEST_APPS, loadIcon) {
                    picked = if (on) selected - component else selected + component
                }
            }
        }
        if (noMailApp) Body(stringResource(R.string.request_no_mail, email))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!noMailApp) {
                NbButton(
                    stringResource(R.string.request_send, chosen.size), { sending = chosen }, Modifier.weight(1f),
                    color = colors.accent, enabled = chosen.isNotEmpty() && sending == null, icon = R.drawable.nb_ic_mail,
                )
            }
            NbButton(
                stringResource(R.string.request_copy), { onCopy(chosen) },
                if (noMailApp) Modifier.weight(1f) else Modifier,
                color = if (noMailApp) colors.accent else colors.surface,
                enabled = chosen.isNotEmpty(),
            )
        }
    }
}

@Composable
private fun RequestRow(
    app: InstalledApp,
    checked: Boolean,
    enabled: Boolean,
    loadIcon: suspend (Component, Int) -> ImageBitmap?,
    onToggle: () -> Unit,
) {
    val colors = NbTheme.colors
    val pixels = with(LocalDensity.current) { 40.dp.roundToPx() }
    val icon by produceState<ImageBitmap?>(null, app.component) { value = loadIcon(app.component, pixels) }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp)
            .toggleable(checked, enabled = enabled, role = Role.Checkbox) { onToggle() },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp)) { icon?.let { Image(it, null, Modifier.size(40.dp)) } }
        Text(app.label, Modifier.weight(1f), style = NbType.body, color = if (enabled) colors.text else colors.textMuted)
        val shape = RectangleShape
        Box(
            Modifier.size(26.dp).background(if (checked) colors.success else Color.Transparent, shape)
                .border(NbDimens.border, if (enabled) colors.outline else colors.textMuted, shape),
            contentAlignment = Alignment.Center,
        ) { if (checked) NbIcon(R.drawable.nb_ic_check, colors.onColour, size = 16.dp) }
    }
}

/** Text from an asset, read off the main thread. */
@Composable
private fun assetText(app: IconPackApp, name: String): String? =
    produceState<String?>(null, name) {
        value = withContext(Dispatchers.IO) { app.openAsset(name).bufferedReader().use { it.readText() } }
    }.value

/** changelog.txt has a version on its own line, followed by "- " lines. */
@Composable
fun WhatsNewSheet(app: IconPackApp, onDismiss: () -> Unit) {
    NbBottomSheet(stringResource(R.string.whats_new), onDismiss) {
        val text = assetText(app, "changelog.txt").orEmpty()
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            text.lines().filter(String::isNotBlank).forEach { line ->
                if (line.startsWith("- ")) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.padding(top = 7.dp).size(8.dp).background(NbTheme.colors.text))
                        Body(line.removePrefix("- "))
                    }
                } else {
                    NbHeading(stringResource(R.string.version, line))
                }
            }
        }
    }
}

/** The licence card of each icon source, so the Licences sheet can be checked against the catalog. */
@StringRes
fun IconSource.licenceTitle(): Int? = when (this) {
    IconSource.ARCTICONS -> R.string.licence_arcticons
    IconSource.LAWNICONS -> R.string.licence_lawnicons
    IconSource.ORIGINAL -> null     // our own artwork needs no attribution
}

const val CC_BY_SA = "licences/cc-by-sa-4.0.txt"
const val GPL = "licences/gpl-3.0.txt"
private const val ARCTICONS_URL = "https://github.com/Arcticons-Team/Arcticons"

@Composable
fun LicencesSheet(app: IconPackApp, onDismiss: () -> Unit) {
    NbBottomSheet(stringResource(R.string.licences), onDismiss) {
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Body(stringResource(R.string.trademarks))
            Licence(app, R.string.licence_arcticons, R.string.licence_arcticons_body, CC_BY_SA, ARCTICONS_URL)
            Licence(app, R.string.licence_lawnicons, R.string.licence_lawnicons_body, "licences/apache-2.0.txt")
            Licence(app, R.string.licence_simple_icons, R.string.licence_simple_icons_body, null)
            Licence(app, R.string.licence_app, R.string.licence_app_body, GPL)
            Licence(app, R.string.licence_font_display, R.string.licence_font_display_body, "licences/bricolage-grotesque-ofl.txt")
            Licence(app, R.string.licence_font_body_text, R.string.licence_font_body_text_body, "licences/plus-jakarta-sans-ofl.txt")
            Licence(app, R.string.licence_androidx, R.string.licence_androidx_body, "licences/apache-2.0.txt")
        }
    }
}

@Composable
private fun Licence(app: IconPackApp, title: Int, body: Int, asset: String?, link: String? = null) {
    var open by rememberSaveable(title) { mutableStateOf(false) }
    val uri = LocalUriHandler.current
    NbCard {
        NbHeading(stringResource(title))
        Body(stringResource(body), muted = true)
        if (link != null) {
            NbButton(stringResource(R.string.licence_arcticons_link), { uri.openUri(link) }, color = NbTheme.colors.surface)
        }
        if (asset != null) {
            NbButton(
                stringResource(if (open) R.string.licence_hide else R.string.licence_read), { open = !open },
                color = NbTheme.colors.surface,
            )
            if (open) Text(assetText(app, asset).orEmpty(), style = NbType.small, color = NbTheme.colors.text)
        }
    }
}
