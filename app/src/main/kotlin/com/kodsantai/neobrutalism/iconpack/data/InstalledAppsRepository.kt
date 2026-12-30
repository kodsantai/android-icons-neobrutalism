package com.kodsantai.neobrutalism.iconpack.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.core.graphics.drawable.toBitmap
import com.kodsantai.neobrutalism.iconpack.core.Component
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class InstalledApp(val component: Component, val label: String)

class InstalledAppsRepository(private val context: Context) {
    private val packages get() = context.packageManager

    /** Every launchable activity except our own, by name. */
    suspend fun launchable(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        packages.queryIntentActivities(launcher, 0)
            .filter { it.activityInfo.packageName != context.packageName }
            .map {
                InstalledApp(
                    Component(it.activityInfo.packageName, it.activityInfo.name),
                    it.loadLabel(packages).toString().ifBlank { it.activityInfo.packageName },
                )
            }
            .distinctBy { it.component }
            .sortedBy { it.label.lowercase() }
    }

    /** The app's own icon, or null if it was uninstalled in the meantime. */
    suspend fun icon(component: Component, sizePx: Int): Bitmap? = withContext(Dispatchers.IO) {
        try {
            packages.getActivityIcon(ComponentName(component.packageName, component.className)).toBitmap(sizePx, sizePx)
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }
}
