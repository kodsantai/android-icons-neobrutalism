package com.kodsantai.neobrutalism.iconpack

import android.app.Application
import com.kodsantai.neobrutalism.iconpack.data.CatalogRepository
import com.kodsantai.neobrutalism.iconpack.data.IconBitmapLoader
import com.kodsantai.neobrutalism.iconpack.data.InstalledAppsRepository
import com.kodsantai.neobrutalism.iconpack.data.Prefs
import java.io.InputStream

/** Holds the app's few singletons. Open so tests can swap the config and the assets. */
open class IconPackApp : Application() {
    open val config = AppConfig()
    val prefs by lazy { Prefs(this) }
    val catalog by lazy { CatalogRepository(::openAsset) }
    val installedApps by lazy { InstalledAppsRepository(this) }
    val iconLoader by lazy { IconBitmapLoader(this) }

    open fun openAsset(name: String): InputStream = assets.open(name)
}
