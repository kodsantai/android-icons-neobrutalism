package com.kodsantai.neobrutalism.iconpack.core

/**
 * How to ask a launcher to apply this pack. A null [action] means "start the launcher itself with [extras]".
 * [SELF] in an extra stands for our own package name.
 */
data class ApplyIntent(
    val action: String?,
    val extras: Map<String, String>,
    val className: String? = null,
    val category: String? = null,
) {
    fun extrasFor(packageName: String) = extras.mapValues { (_, value) -> if (value == SELF) packageName else value }

    companion object {
        const val SELF = "{self}"
    }
}

/** Which manual instructions to show. The texts live in the app's string resources. */
enum class ManualSteps { GENERIC, HOME_SETTINGS, KISS, KVAESITSO, NOTHING, COLOR_OS, SAMSUNG }

/**
 * @param apply null when the launcher only supports manual steps
 * @param settingsClass activity opened by "Open launcher", or null for the launcher's home screen
 * @param minSdk below this Android version the launcher has no icon pack support
 */
data class Launcher(
    val name: String,
    val packages: List<String>,
    val apply: ApplyIntent? = null,
    val steps: ManualSteps = ManualSteps.GENERIC,
    val settingsClass: String? = null,
    val minSdk: Int = 0,
)

object Launchers {
    private const val SELF = ApplyIntent.SELF

    val all = listOf(
        Launcher(
            "Nova Launcher", listOf("com.teslacoilsw.launcher"),
            ApplyIntent(
                "com.teslacoilsw.launcher.APPLY_ICON_THEME",
                mapOf(
                    "com.teslacoilsw.launcher.extra.ICON_THEME_TYPE" to "GO",
                    "com.teslacoilsw.launcher.extra.ICON_THEME_PACKAGE" to SELF,
                    "com.teslacoilsw.launcher.extra.ICON_THEME_RESHAPE" to "OFF",
                ),
            ),
        ),
        Launcher(
            "Lawnchair", listOf("app.lawnchair", "app.lawnchair.play"),
            ApplyIntent("app.lawnchair.APPLY_ICONS", mapOf("packageName" to SELF)),
            settingsClass = "app.lawnchair.ui.preferences.PreferenceActivity",
        ),
        Launcher(
            "Lawnchair (legacy)", listOf("ch.deletescape.lawnchair.plah", "ch.deletescape.lawnchair.ci"),
            ApplyIntent("ch.deletescape.lawnchair.APPLY_ICONS", mapOf("packageName" to SELF)),
        ),
        Launcher(
            "Smart Launcher", listOf("ginlemon.flowerfree", "ginlemon.flowerpro", "ginlemon.flowerpro.special"),
            ApplyIntent("ginlemon.smartlauncher.setGSLTHEME", mapOf("package" to SELF)),
        ),
        Launcher(
            "Niagara Launcher", listOf("bitpit.launcher"),
            ApplyIntent("bitpit.launcher.APPLY_ICONS", mapOf("packageName" to SELF)),
        ),
        Launcher(
            "Action Launcher", listOf("com.actionlauncher.playstore", "com.chrislacy.actionlauncher.pro"),
            ApplyIntent(null, mapOf("apply_icon_pack" to SELF)),
        ),
        Launcher(
            "Apex Launcher", listOf("com.anddoes.launcher", "com.anddoes.launcher.pro"),
            ApplyIntent("com.anddoes.launcher.SET_THEME", mapOf("com.anddoes.launcher.THEME_PACKAGE_NAME" to SELF)),
        ),
        Launcher(
            "ADW Launcher", listOf("org.adw.launcher", "org.adwfreak.launcher"),
            ApplyIntent("org.adw.launcher.SET_THEME", mapOf("org.adw.launcher.theme.NAME" to SELF)),
        ),
        Launcher(
            "Square Home", listOf("com.ss.squarehome2"),
            ApplyIntent(
                "com.ss.squarehome2.ACTION_APPLY_ICONPACK",
                mapOf("com.ss.squarehome2.EXTRA_ICONPACK" to SELF),
                className = "com.ss.squarehome2.ApplyThemeActivity",
            ),
        ),
        Launcher(
            "ZenUI Launcher", listOf("com.asus.launcher"),
            ApplyIntent(
                "com.asus.launcher.intent.action.APPLY_ICONPACK",
                mapOf("com.asus.launcher.iconpack.PACKAGE_NAME" to SELF),
                category = "android.intent.category.DEFAULT",
            ),
        ),
        Launcher(
            "Projectivy Launcher", listOf("com.spocky.projengmenu"),
            ApplyIntent(
                "com.spocky.projengmenu.APPLY_ICONPACK",
                mapOf("com.spocky.projengmenu.extra.ICONPACK_PACKAGENAME" to SELF),
            ),
        ),
        Launcher("Hyperion Launcher", listOf("projekt.launcher")),
        Launcher("Microsoft Launcher", listOf("com.microsoft.launcher")),
        Launcher("KISS Launcher", listOf("fr.neamar.kiss"), steps = ManualSteps.KISS),
        Launcher("Kvaesitso", listOf("de.mm20.launcher2.release"), steps = ManualSteps.KVAESITSO),
        Launcher("Nothing Launcher", listOf("com.nothing.launcher"), steps = ManualSteps.NOTHING),
        Launcher("Motorola Launcher", listOf("com.motorola.launcher3")),
        Launcher("POCO Launcher", listOf("com.mi.android.globallauncher")),
        Launcher("OnePlus Launcher", listOf("net.oneplus.launcher"), steps = ManualSteps.HOME_SETTINGS),
        Launcher(
            "ColorOS Launcher", listOf("com.oppo.launcher", "com.android.launcher"),
            steps = ManualSteps.COLOR_OS, minSdk = 30,
        ),
        // One UI 4 is Android 12.
        Launcher(
            "One UI Home", listOf("com.sec.android.app.launcher"),
            steps = ManualSteps.SAMSUNG, minSdk = 31,
        ),
    )

    /** Named when no supported launcher is installed. */
    val suggested = listOf("Nova Launcher", "Lawnchair", "Smart Launcher", "Niagara Launcher")

    private val byPackage = all.flatMap { launcher -> launcher.packages.map { it to launcher } }.toMap()

    fun find(packageName: String?, sdk: Int): Launcher? = byPackage[packageName]?.takeIf { sdk >= it.minSdk }

    /** Actions a launcher uses to let the user pick a single icon. */
    val pickerActions = setOf(
        "com.novalauncher.THEME",
        "org.adw.launcher.icons.ACTION_PICK_ICON",
        "ch.deletescape.lawnchair.ICONPACK",
        "net.oneplus.launcher.icons.ACTION_PICK_ICON",
        "com.phonemetra.turbo.launcher.icons.ACTION_PICK_ICON",
        "com.spocky.projengmenu.icons.ACTION_PICK_ICON",
        "jp.co.a_tm.android.launcher.icons.ACTION_PICK_ICON",
    )
}
