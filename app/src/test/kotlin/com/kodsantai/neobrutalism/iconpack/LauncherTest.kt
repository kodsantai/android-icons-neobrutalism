package com.kodsantai.neobrutalism.iconpack

import android.content.Intent
import com.kodsantai.neobrutalism.iconpack.core.Launchers
import com.kodsantai.neobrutalism.iconpack.launcher.InstalledLauncher
import com.kodsantai.neobrutalism.iconpack.launcher.applyIntent
import com.kodsantai.neobrutalism.iconpack.launcher.applyTo
import com.kodsantai.neobrutalism.iconpack.launcher.defaultLauncher
import com.kodsantai.neobrutalism.iconpack.launcher.supportedLaunchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class LauncherTest {
    private fun launcher(packageName: String) =
        InstalledLauncher(packageName, "Test", Launchers.find(packageName, 36))

    @Test fun `apply intents carry the exact action, package and extras`() {
        val self = testApp.packageName
        val expected = mapOf(
            "com.teslacoilsw.launcher" to ("com.teslacoilsw.launcher.APPLY_ICON_THEME" to mapOf(
                "com.teslacoilsw.launcher.extra.ICON_THEME_TYPE" to "GO",
                "com.teslacoilsw.launcher.extra.ICON_THEME_PACKAGE" to self,
                "com.teslacoilsw.launcher.extra.ICON_THEME_RESHAPE" to "OFF",
            )),
            "app.lawnchair" to ("app.lawnchair.APPLY_ICONS" to mapOf("packageName" to self)),
            "app.lawnchair.play" to ("app.lawnchair.APPLY_ICONS" to mapOf("packageName" to self)),
            "ch.deletescape.lawnchair.plah" to ("ch.deletescape.lawnchair.APPLY_ICONS" to mapOf("packageName" to self)),
            "ch.deletescape.lawnchair.ci" to ("ch.deletescape.lawnchair.APPLY_ICONS" to mapOf("packageName" to self)),
            "ginlemon.flowerfree" to ("ginlemon.smartlauncher.setGSLTHEME" to mapOf("package" to self)),
            "ginlemon.flowerpro" to ("ginlemon.smartlauncher.setGSLTHEME" to mapOf("package" to self)),
            "ginlemon.flowerpro.special" to ("ginlemon.smartlauncher.setGSLTHEME" to mapOf("package" to self)),
            "org.adw.launcher" to ("org.adw.launcher.SET_THEME" to mapOf("org.adw.launcher.theme.NAME" to self)),
            "org.adwfreak.launcher" to ("org.adw.launcher.SET_THEME" to mapOf("org.adw.launcher.theme.NAME" to self)),
            "com.anddoes.launcher" to
                ("com.anddoes.launcher.SET_THEME" to mapOf("com.anddoes.launcher.THEME_PACKAGE_NAME" to self)),
            "com.anddoes.launcher.pro" to
                ("com.anddoes.launcher.SET_THEME" to mapOf("com.anddoes.launcher.THEME_PACKAGE_NAME" to self)),
            "bitpit.launcher" to ("bitpit.launcher.APPLY_ICONS" to mapOf("packageName" to self)),
            "com.ss.squarehome2" to
                ("com.ss.squarehome2.ACTION_APPLY_ICONPACK" to mapOf("com.ss.squarehome2.EXTRA_ICONPACK" to self)),
            "com.asus.launcher" to ("com.asus.launcher.intent.action.APPLY_ICONPACK" to
                mapOf("com.asus.launcher.iconpack.PACKAGE_NAME" to self)),
            "com.spocky.projengmenu" to ("com.spocky.projengmenu.APPLY_ICONPACK" to
                mapOf("com.spocky.projengmenu.extra.ICONPACK_PACKAGENAME" to self)),
        )
        for ((packageName, spec) in expected) {
            val intent = testApp.applyIntent(launcher(packageName))!!
            assertEquals(spec.first, intent.action)
            assertEquals(packageName, intent.`package`)
            assertEquals(spec.second, intent.extras!!.keySet().associateWith { intent.getStringExtra(it) })
            assertTrue(packageName, intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
        }
        // Everything with direct apply is covered above, except Action Launcher, which uses its launch intent.
        val direct = Launchers.all.filter { it.apply?.action != null }.flatMap { it.packages }
        assertEquals(direct.toSet(), expected.keys)
        assertEquals(
            "com.ss.squarehome2.ApplyThemeActivity",
            testApp.applyIntent(launcher("com.ss.squarehome2"))!!.component!!.className,
        )
        assertTrue(testApp.applyIntent(launcher("com.asus.launcher"))!!.hasCategory(Intent.CATEGORY_DEFAULT))
    }

    @Test fun `action launcher is started with an extra`() {
        val packageName = "com.actionlauncher.playstore"
        assertNull(testApp.applyIntent(launcher(packageName)))
        installApp(packageName, "$packageName.Main", "Action Launcher")
        val intent = testApp.applyIntent(launcher(packageName))!!
        assertEquals(testApp.packageName, intent.getStringExtra("apply_icon_pack"))
        assertEquals(packageName, intent.component!!.packageName)
    }

    @Test fun `apply reports failure instead of crashing`() {
        shadowOf(testApp).checkActivities(true)
        assertFalse(testApp.applyTo(launcher("app.lawnchair")))
        assertFalse(testApp.applyTo(launcher("fr.neamar.kiss")))
    }

    @Test fun `knows the default launcher`() {
        assertNull(testApp.defaultLauncher())
        installHome("com.teslacoilsw.launcher", "Nova Launcher")
        val nova = testApp.defaultLauncher()!!
        assertEquals("Nova Launcher", nova.label)
        assertNotNull(nova.support)
    }

    @Test fun `lists only launchers that support icon packs`() {
        installHome("com.google.android.apps.nexuslauncher", "Pixel Launcher")
        installHome("bitpit.launcher", "Niagara")
        assertEquals(listOf("Niagara"), testApp.supportedLaunchers().map { it.label })
    }
}
