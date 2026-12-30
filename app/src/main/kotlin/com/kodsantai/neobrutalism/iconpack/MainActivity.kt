package com.kodsantai.neobrutalism.iconpack

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.DEFAULT_ARGS_KEY
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.MutableCreationExtras
import com.kodsantai.neobrutalism.iconpack.core.IconEntry
import com.kodsantai.neobrutalism.iconpack.core.Launchers
import com.kodsantai.neobrutalism.iconpack.ui.AppScreen
import com.kodsantai.neobrutalism.iconpack.ui.theme.NbTheme
import com.kodsantai.neobrutalism.iconpack.ui.theme.isDark
import kotlinx.coroutines.launch

/** What launchers expect in the "icon" extra. */
private const val PICKED_ICON_SIZE = 192

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    // By default the extras of the launching intent end up in the view model's saved state. This activity is
    // exported, so any app could set or break that state. Start from nothing instead.
    override val defaultViewModelCreationExtras: CreationExtras
        get() = MutableCreationExtras(super.defaultViewModelCreationExtras).apply { set(DEFAULT_ARGS_KEY, Bundle()) }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        splash.setKeepOnScreenCondition { vm.catalog.value == null }

        // A launcher opened us to choose one icon. Leaving without a choice returns RESULT_CANCELED by default.
        val picking = intent?.action in Launchers.pickerActions
        setContent {
            val theme by vm.prefs.theme.collectAsStateWithLifecycle()
            val dark = theme.isDark()
            LaunchedEffect(dark) {
                // Transparent bars whose symbols follow our theme setting, not only the system's.
                val transparent = android.graphics.Color.TRANSPARENT
                val bars = SystemBarStyle.auto(transparent, transparent) { dark }
                enableEdgeToEdge(bars, bars)
            }
            NbTheme(dark) { AppScreen(vm, onPick = if (picking) ::returnIcon else null) }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.refreshDevice()
    }

    private fun returnIcon(icon: IconEntry) {
        val loader = (application as IconPackApp).iconLoader
        lifecycleScope.launch {
            val bitmap = loader.export(icon.drawable, PICKED_ICON_SIZE) ?: return@launch
            val resource = Intent.ShortcutIconResource.fromContext(this@MainActivity, loader.resourceId(icon.drawable))
            setResult(
                RESULT_OK,
                // Most launchers read the bitmap. Lawnchair reads the resource.
                Intent().putExtra("icon", bitmap)
                    .putExtra(@Suppress("DEPRECATION") Intent.EXTRA_SHORTCUT_ICON_RESOURCE, resource),
            )
            finish()
        }
    }
}
