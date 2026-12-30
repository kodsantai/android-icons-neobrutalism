package com.kodsantai.neobrutalism.iconpack.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kodsantai.neobrutalism.iconpack.BuildConfig
import com.kodsantai.neobrutalism.iconpack.IconPackApp
import com.kodsantai.neobrutalism.iconpack.MainViewModel
import com.kodsantai.neobrutalism.iconpack.R
import com.kodsantai.neobrutalism.iconpack.Tab
import com.kodsantai.neobrutalism.iconpack.core.IconEntry
import com.kodsantai.neobrutalism.iconpack.launcher.InstalledLauncher
import com.kodsantai.neobrutalism.iconpack.launcher.REQUEST_ICON_SIZE
import com.kodsantai.neobrutalism.iconpack.launcher.SHARE_SIZE
import com.kodsantai.neobrutalism.iconpack.launcher.applyTo
import com.kodsantai.neobrutalism.iconpack.launcher.contactIntent
import com.kodsantai.neobrutalism.iconpack.launcher.installedLauncher
import com.kodsantai.neobrutalism.iconpack.launcher.openLauncher
import com.kodsantai.neobrutalism.iconpack.launcher.problemIntent
import com.kodsantai.neobrutalism.iconpack.launcher.requestIntent
import com.kodsantai.neobrutalism.iconpack.launcher.requestText
import com.kodsantai.neobrutalism.iconpack.launcher.shareIntent
import com.kodsantai.neobrutalism.iconpack.launcher.tryStart
import com.kodsantai.neobrutalism.iconpack.ui.icons.IconDialog
import com.kodsantai.neobrutalism.iconpack.ui.icons.IconDialogActions
import com.kodsantai.neobrutalism.iconpack.ui.icons.IconsScreen
import com.kodsantai.neobrutalism.iconpack.ui.nb.LocalIconLoader
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbBottomNav
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbDimens
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbIconButton
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbNavItem
import com.kodsantai.neobrutalism.iconpack.ui.settings.ApplyStepsSheet
import com.kodsantai.neobrutalism.iconpack.ui.settings.LaunchersSheet
import com.kodsantai.neobrutalism.iconpack.ui.settings.LicencesSheet
import com.kodsantai.neobrutalism.iconpack.ui.settings.RequestSheet
import com.kodsantai.neobrutalism.iconpack.ui.settings.SendResult
import com.kodsantai.neobrutalism.iconpack.ui.settings.SettingsActions
import com.kodsantai.neobrutalism.iconpack.ui.settings.SettingsScreen
import com.kodsantai.neobrutalism.iconpack.ui.settings.WhatsNewSheet
import com.kodsantai.neobrutalism.iconpack.ui.theme.NbTheme
import com.kodsantai.neobrutalism.iconpack.ui.theme.NbType
import java.io.IOException
import kotlinx.coroutines.launch

private sealed interface Sheet {
    data class Steps(val launcher: InstalledLauncher) : Sheet
    data object Launchers : Sheet
    data object Request : Sheet
    data object WhatsNew : Sheet
    data object Licences : Sheet
}

/** The sheets without data of their own. They are saved by position. */
private val plainSheets = listOf(Sheet.Launchers, Sheet.Request, Sheet.WhatsNew, Sheet.Licences)

private val SheetSaver = listSaver<Sheet?, String>(
    save = { sheet ->
        when (sheet) {
            null -> emptyList()
            is Sheet.Steps -> listOf(sheet.launcher.packageName, sheet.launcher.label)
            else -> listOf(plainSheets.indexOf(sheet).toString())
        }
    },
    restore = { saved ->
        if (saved.size == 2) Sheet.Steps(installedLauncher(saved[0], saved[1])) else plainSheets[saved[0].toInt()]
    },
)

private fun Context.copy(text: String) =
    getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(null, text))

/** @param onPick set in picker mode: only the Icons screen shows, and a tap returns the icon to the launcher */
@Composable
fun AppScreen(vm: MainViewModel, onPick: ((IconEntry) -> Unit)?) {
    val context = LocalContext.current
    val app = context.applicationContext as IconPackApp
    val scope = rememberCoroutineScope()
    val selectedTab by vm.tab.collectAsStateWithLifecycle()
    val tab = if (onPick != null) Tab.ICONS else selectedTab
    var sheet by rememberSaveable(stateSaver = SheetSaver) { mutableStateOf(null) }
    val gridState = rememberLazyGridState()
    val settingsState = rememberLazyListState()

    fun start(intent: Intent) {
        if (!context.tryStart(intent)) Toast.makeText(context, R.string.no_app, Toast.LENGTH_SHORT).show()
    }

    fun exportFailed() = Toast.makeText(context, R.string.export_failed, Toast.LENGTH_LONG).show()

    fun apply(launcher: InstalledLauncher) {
        sheet = if (context.applyTo(launcher)) null else Sheet.Steps(launcher)
    }

    CompositionLocalProvider(LocalIconLoader provides app.iconLoader) {
        Box(Modifier.fillMaxSize().background(NbTheme.colors.background)) {
            val navBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            // The keyboard covers the system bar and our navigation, so neither needs room while it is up.
            val typing by rememberKeyboardVisible()
            val bottomPadding = when {
                typing -> 16.dp
                onPick != null -> navBar + 16.dp
                else -> navBar + 104.dp
            }
            Column(
                Modifier.windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                ).then(if (typing) Modifier.imePadding() else Modifier),
            ) {
                if (onPick != null) PickerBar()
                when (tab) {
                    Tab.ICONS -> IconsScreen(
                        vm, gridState, bottomPadding,
                        onClick = onPick ?: vm::openPreview,
                        onLongClick = if (onPick != null) vm::openPreview else null,
                    )
                    Tab.SETTINGS -> SettingsScreen(
                        vm, settingsState, bottomPadding, BuildConfig.VERSION_NAME,
                        SettingsActions(
                            apply = {
                                val launcher = vm.launcher.value
                                if (launcher?.support == null) sheet = Sheet.Launchers else apply(launcher)
                            },
                            request = { sheet = Sheet.Request },
                            whatsNew = { sheet = Sheet.WhatsNew },
                            licences = { sheet = Sheet.Licences },
                            contact = vm.config.supportEmail?.let { { start(context.contactIntent(it)) } },
                            privacy = vm.config.privacyPolicyUrl?.let {
                                { start(Intent(Intent.ACTION_VIEW, it.toUri())) }
                            },
                        ),
                    )
                }
            }
            if (onPick == null) {
                NbBottomNav(
                    listOf(
                        NbNavItem(stringResource(R.string.tab_icons), R.drawable.nb_ic_grid),
                        NbNavItem(stringResource(R.string.tab_settings), R.drawable.nb_ic_settings),
                    ),
                    selected = tab.ordinal,
                    onSelect = { vm.openTab(Tab.entries[it]) },
                    Modifier.align(Alignment.BottomCenter).padding(bottom = navBar + 16.dp),
                )
            }
        }

        BackHandler(enabled = tab == Tab.SETTINGS) { vm.openTab(Tab.ICONS) }

        vm.preview?.let { preview ->
            val icon = preview.icon
            val favorites by vm.prefs.favorites.collectAsStateWithLifecycle()
            val background by vm.prefs.previewBackground.collectAsStateWithLifecycle()
            IconDialog(
                preview, icon.drawable in favorites, background,
                IconDialogActions(
                    move = vm::movePreview,
                    setFavorite = { vm.setFavorite(icon, it) },
                    setBackground = vm.prefs::setPreviewBackground,
                    copyName = { context.copy(icon.drawable) },
                    share = {
                        scope.launch {
                            val bitmap = app.iconLoader.export(icon.drawable, SHARE_SIZE) ?: return@launch
                            try {
                                start(context.shareIntent(icon, bitmap))
                            } catch (_: IOException) {
                                exportFailed()
                            }
                        }
                    },
                    report = vm.config.supportEmail?.let {
                        { start(context.problemIntent(it, icon, vm.device.value?.componentByIcon?.get(icon.index))) }
                    },
                    use = onPick?.let { pick -> { pick(icon) } },
                    openLicences = {
                        vm.closePreview()
                        sheet = Sheet.Licences
                    },
                    dismiss = vm::closePreview,
                ),
            )
        }

        val close = { sheet = null }
        when (val open = sheet) {
            null -> Unit
            is Sheet.Steps -> ApplyStepsSheet(open.launcher, { context.openLauncher(open.launcher) }, close)
            Sheet.Launchers -> {
                val current by vm.launcher.collectAsStateWithLifecycle()
                val supported by vm.launchers.collectAsStateWithLifecycle()
                LaunchersSheet(current, supported, ::apply, close)
            }
            Sheet.Request -> {
                val device by vm.device.collectAsStateWithLifecycle()
                val email = vm.config.supportEmail.orEmpty()
                RequestSheet(
                    apps = device?.unthemed.orEmpty(),
                    email = email,
                    loadIcon = { component, size -> app.installedApps.icon(component, size)?.asImageBitmap() },
                    onSend = { apps ->
                        try {
                            val mail = context.requestIntent(email, apps) { app.installedApps.icon(it, REQUEST_ICON_SIZE) }
                            if (context.tryStart(mail)) SendResult.SENT else SendResult.NO_MAIL_APP
                        } catch (_: IOException) {
                            exportFailed()
                            SendResult.FAILED
                        }
                    },
                    onCopy = {
                        context.copy(requestText(it))
                        Toast.makeText(context, R.string.copied, Toast.LENGTH_SHORT).show()
                    },
                    onDismiss = close,
                )
            }
            Sheet.WhatsNew -> WhatsNewSheet(app, close)
            Sheet.Licences -> LicencesSheet(app, close)
        }
    }
}

/** Changes only when the keyboard opens or closes, not on every frame of its animation. */
@Composable
private fun rememberKeyboardVisible(): State<Boolean> {
    val keyboard = WindowInsets.ime
    val bars = WindowInsets.navigationBars
    val density = LocalDensity.current
    return remember(keyboard, bars, density) {
        derivedStateOf { keyboard.getBottom(density) > bars.getBottom(density) }
    }
}

@Composable
private fun PickerBar() {
    val activity = LocalActivity.current
    val line = NbTheme.colors.outline
    // A flat bar with a 3dp ink line along its bottom edge.
    Row(
        Modifier.fillMaxWidth()
            .drawBehind { drawRect(line, Offset(0f, size.height - NbDimens.border.toPx()), Size(size.width, NbDimens.border.toPx())) }
            .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 15.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NbIconButton(R.drawable.nb_ic_close, stringResource(R.string.picker_cancel), { activity?.finish() })
        Text(
            stringResource(R.string.picker_title),
            Modifier.weight(1f).semantics { heading() },
            style = NbType.title,
            color = NbTheme.colors.text,
        )
    }
}
