package com.kodsantai.neobrutalism.iconpack.launcher

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.kodsantai.neobrutalism.iconpack.core.Launcher
import com.kodsantai.neobrutalism.iconpack.core.Launchers

/** A launcher on this device. [support] is null when it can't use icon packs. */
data class InstalledLauncher(val packageName: String, val label: String, val support: Launcher?)

private val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)

/** The default launcher, or null when the user never chose one. */
fun Context.defaultLauncher(): InstalledLauncher? {
    val info = packageManager.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo
    // With no default, Android resolves to its own chooser.
    if (info == null || info.packageName == "android") return null
    return installedLauncher(info.packageName, info.applicationInfo.loadLabel(packageManager).toString())
}

fun Context.supportedLaunchers(): List<InstalledLauncher> = packageManager.queryIntentActivities(home, 0)
    .map { it.activityInfo }
    .distinctBy { it.packageName }
    .map { installedLauncher(it.packageName, it.applicationInfo.loadLabel(packageManager).toString()) }
    .filter { it.support != null }

private fun installedLauncher(packageName: String, label: String): InstalledLauncher {
    val support = Launchers.find(packageName, Build.VERSION.SDK_INT)
    return InstalledLauncher(packageName, label.ifBlank { support?.name ?: packageName }, support)
}

/** The intent that asks [launcher] to use this pack, or null if it has none. */
fun Context.applyIntent(launcher: InstalledLauncher): Intent? {
    val spec = launcher.support?.apply ?: return null
    val action = spec.action
    val intent = if (action == null) {
        packageManager.getLaunchIntentForPackage(launcher.packageName) ?: return null
    } else {
        Intent(action).setPackage(launcher.packageName)
    }
    spec.className?.let { intent.component = ComponentName(launcher.packageName, it) }
    spec.category?.let(intent::addCategory)
    spec.extrasFor(packageName).forEach { (key, value) -> intent.putExtra(key, value) }
    return intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}

/** False when the launcher didn't accept the request. True only means it was asked, not that it applied the pack. */
fun Context.applyTo(launcher: InstalledLauncher): Boolean = tryStart(applyIntent(launcher))

fun Context.openLauncher(launcher: InstalledLauncher) {
    val settings = launcher.support?.settingsClass?.let {
        Intent().setComponent(ComponentName(launcher.packageName, it)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val main = packageManager.getLaunchIntentForPackage(launcher.packageName)
    val homeScreen = Intent(home).setPackage(launcher.packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    for (intent in listOf(settings, main, homeScreen)) if (tryStart(intent)) return
}

/** Starts an activity in another app. That app may be missing, or refuse us. */
fun Context.tryStart(intent: Intent?): Boolean {
    if (intent == null) return false
    return try {
        startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}
