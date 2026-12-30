package com.kodsantai.neobrutalism.iconpack.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LaunchersTest {
    @Test fun `finds direct launchers by any of their packages`() {
        listOf("app.lawnchair", "app.lawnchair.play").forEach {
            assertEquals("app.lawnchair.APPLY_ICONS", Launchers.find(it, 36)?.apply?.action)
        }
    }

    @Test fun `nova extras name our package`() {
        val extras = Launchers.find("com.teslacoilsw.launcher", 36)!!.apply!!.extrasFor("my.pack")
        assertEquals("my.pack", extras["com.teslacoilsw.launcher.extra.ICON_THEME_PACKAGE"])
        assertEquals("GO", extras["com.teslacoilsw.launcher.extra.ICON_THEME_TYPE"])
        assertEquals("OFF", extras["com.teslacoilsw.launcher.extra.ICON_THEME_RESHAPE"])
    }

    @Test fun `every direct launcher passes our package`() {
        Launchers.all.mapNotNull { it.apply }.forEach { assertTrue("$it", "p" in it.extrasFor("p").values) }
    }

    @Test fun `manual launchers have no intent`() {
        assertNull(Launchers.find("fr.neamar.kiss", 36)!!.apply)
    }

    @Test fun `unsupported launchers are unknown`() {
        assertNull(Launchers.find("com.google.android.apps.nexuslauncher", 36))
        assertNull(Launchers.find(null, 36))
    }

    @Test fun `old android versions of oem launchers are unsupported`() {
        assertNull(Launchers.find("com.sec.android.app.launcher", 30))
        assertNotNull(Launchers.find("com.sec.android.app.launcher", 31))
        assertNull(Launchers.find("com.oppo.launcher", 29))
        assertNotNull(Launchers.find("com.android.launcher", 30))
    }

    @Test fun `no package is listed twice`() {
        val packages = Launchers.all.flatMap { it.packages }
        assertEquals(packages.distinct(), packages)
    }

    @Test fun `suggested launchers are supported`() {
        assertTrue(Launchers.all.map { it.name }.containsAll(Launchers.suggested))
    }
}
