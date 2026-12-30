package com.kodsantai.neobrutalism.iconpack

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.core.graphics.get
import com.kodsantai.neobrutalism.iconpack.core.Component
import com.kodsantai.neobrutalism.iconpack.core.IconSource
import com.kodsantai.neobrutalism.iconpack.core.Launchers
import com.kodsantai.neobrutalism.iconpack.ui.icons.credit
import com.kodsantai.neobrutalism.iconpack.ui.settings.CC_BY_SA
import com.kodsantai.neobrutalism.iconpack.ui.settings.GPL
import com.kodsantai.neobrutalism.iconpack.ui.settings.licenceTitle
import java.io.InputStream
import javax.xml.parsers.DocumentBuilderFactory
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.w3c.dom.Element
import org.xmlpull.v1.XmlPullParser

/** Checks the app as a launcher sees it: resources by name, both appfilters and the manifest. */
@RunWith(RobolectricTestRunner::class)
class PackTest {
    private val loader get() = testApp.iconLoader
    private val catalog = runBlocking { testApp.catalog.catalog() }

    @Test fun `every catalog icon exists by name`() {
        assertTrue(catalog.icons.size >= 10_000)
        assertEquals(emptyList<String>(), catalog.icons.map { it.drawable }.filter { loader.resourceId(it) == 0 })
    }

    @Test fun `every catalog row has a known source`() {
        assertEquals(emptyList<String>(), catalog.icons.filter { it.source == null }.map { it.drawable })
        assertEquals(IconSource.entries.toSet(), catalog.icons.mapNotNull { it.source }.toSet())
    }

    @Test fun `every source in the catalog is credited`() {
        val sources = catalog.icons.mapNotNull { it.source }.toSet()
        sources.filter { it != IconSource.ORIGINAL }.forEach { source ->
            val title = source.licenceTitle()
            assertNotNull(source.name, title)
            assertTrue(source.name, testApp.getString(title!!).isNotBlank())
            assertNotNull(source.name, IconSource.valueOf(source.name).credit())
        }
        assertEquals(null, IconSource.ORIGINAL.credit())
        assertEquals(null, null.credit())
    }

    @Test fun `licence texts are shipped`() {
        for (name in listOf("cc-by-sa-4.0", "gpl-3.0", "apache-2.0")) {
            val text = testApp.openAsset("licences/$name.txt").bufferedReader().use { it.readText() }
            assertTrue(name, text.length > 10_000)
        }
        assertTrue(testApp.openAsset(CC_BY_SA).bufferedReader().readLine().startsWith("Attribution-ShareAlike 4.0"))
        assertTrue(testApp.openAsset(GPL).bufferedReader().readText().contains("GNU GENERAL PUBLIC LICENSE"))
    }

    @Test fun `icons draw something`() = runBlocking {
        val step = catalog.icons.size / 200
        catalog.icons.filterIndexed { i, _ -> i % step == 0 }.forEach { icon ->
            val bitmap = loader.export(icon.drawable, 48)!!
            assertTrue(icon.drawable, (0 until 48).any { Color.alpha(bitmap[it, 24]) > 0 })
        }
    }

    @Test fun `masks decode at 192 pixels with the right holes`() {
        fun decode(name: String) = BitmapFactory.decodeResource(testApp.resources, loader.resourceId(name)).also {
            assertEquals(name, listOf(192, 192), listOf(it.width, it.height))
        }
        (1..8).forEach { assertEquals(255, Color.alpha(decode("iconback_$it")[96, 96])) }
        val mask = decode("iconmask")
        assertEquals(0, Color.alpha(mask[96, 96]))
        assertEquals(255, Color.alpha(mask[1, 1]))
        assertEquals(0, Color.alpha(decode("iconupon")[96, 96]))
    }

    @Test fun `appfilter only names icons that exist`() {
        val root = parse(testApp.assets.open("appfilter.xml"))
        val items = root.elements("item")
        assertTrue(items.size > 10_000)
        val names = items.map { it.getAttribute("drawable") }.distinct()
        assertEquals(emptyList<String>(), names.filter { loader.resourceId(it) == 0 })
        root.elements("calendar").forEach { calendar ->
            val prefix = calendar.getAttribute("prefix")
            (1..31).forEach { assertTrue("$prefix$it", loader.resourceId("$prefix$it") != 0) }
        }
    }

    @Test fun `resource and asset appfilters agree`() {
        val asset = parse(testApp.assets.open("appfilter.xml")).elements("item").map { it.getAttribute("component") }
        val compiled = mutableListOf<String>()
        testApp.resources.getXml(xmlId("appfilter")).use { xml ->
            while (xml.next() != XmlPullParser.END_DOCUMENT) {
                if (xml.eventType == XmlPullParser.START_TAG && xml.name == "item") {
                    compiled += xml.getAttributeValue(null, "component")
                }
            }
        }
        assertEquals(asset, compiled)
    }

    @Test fun `components in the index match the appfilter`() = runBlocking {
        val index = testApp.catalog.components()
        parse(testApp.assets.open("appfilter.xml")).elements("item").forEach { item ->
            val (pkg, cls) = item.getAttribute("component").removePrefix("ComponentInfo{").removeSuffix("}").split('/')
            val icon = index[Component.of(pkg, cls)]?.let(catalog::icon)
            assertEquals("$pkg/$cls", item.getAttribute("drawable"), icon?.drawable)
        }
    }

    @Test fun `launcher metadata is present`() {
        assertTrue(xmlId("drawable") != 0)
        val theme = parse(testApp.assets.open("themecfg.xml"))
        assertEquals(testApp.packageName, theme.elements("pkgName").single().textContent)
        val preview = theme.elements("preview").single().getAttribute("img1")
        assertTrue(loader.resourceId(preview) != 0)
        assertNotNull(testApp.resources.getXml(xmlId("themecfg")))
    }

    @Test fun `requests no permissions`() {
        val info = testApp.packageManager.getPackageInfo(testApp.packageName, PackageManager.GET_PERMISSIONS)
        // AndroidX adds this one for its own receivers. It is private to the app.
        val own = "${testApp.packageName}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"
        assertEquals(emptyList<String>(), info.requestedPermissions.orEmpty().filter { it != own })
    }

    @Test fun `every launcher finds the main activity`() {
        val default = Intent.CATEGORY_DEFAULT
        val main = Intent.ACTION_MAIN
        listOf(
            main to Intent.CATEGORY_LAUNCHER,
            main to "com.teslacoilsw.launcher.THEME",
            "com.novalauncher.THEME" to "com.novalauncher.category.CUSTOM_ICON_PICKER",
            "org.adw.launcher.THEMES" to default,
            "org.adw.launcher.icons.ACTION_PICK_ICON" to default,
            main to "com.anddoes.launcher.THEME",
            "ch.deletescape.lawnchair.ICONPACK" to "ch.deletescape.lawnchair.PICK_ICON",
            "ginlemon.smartlauncher.THEMES" to default,
            "com.dlto.atom.launcher.THEME" to null,
            "com.gau.go.launcherex.theme" to default,
            main to "com.fede.launcher.THEME_ICONPACK",
            "home.solo.launcher.free.THEMES" to null,
            "home.solo.launcher.free.ACTION_ICON" to null,
            "net.oneplus.launcher.icons.ACTION_PICK_ICON" to default,
            "com.motorola.launcher.ACTION_ICON_PACK" to default,
            "com.motorola.launcher3.ICON_PACK_CHANGED" to default,
            "com.sonymobile.home.ICON_PACK" to default,
            "com.lge.launcher2.THEME" to default,
            "com.phonemetra.turbo.launcher.THEMES" to default,
            "com.phonemetra.turbo.launcher.icons.ACTION_PICK_ICON" to default,
            "com.spocky.projengmenu.icons.ACTION_PICK_ICON" to default,
            "jp.co.a_tm.android.launcher.icons.ACTION_PICK_ICON" to default,
        ).forEach { (action, category) -> assertTrue("$action $category", finds(action, category)) }
        Launchers.pickerActions.forEach { assertTrue(it, finds(it, null)) }
    }

    private fun finds(action: String, category: String?): Boolean {
        val intent = Intent(action).setPackage(testApp.packageName)
        category?.let(intent::addCategory)
        return testApp.packageManager.queryIntentActivities(intent, 0)
            .any { it.activityInfo.name == MainActivity::class.java.name }
    }

    @Suppress("DiscouragedApi")
    private fun xmlId(name: String) = testApp.resources.getIdentifier(name, "xml", testApp.packageName)

    private fun parse(stream: InputStream): Element =
        stream.use { DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(it).documentElement }

    private fun Element.elements(tag: String) =
        getElementsByTagName(tag).let { nodes -> List(nodes.length) { nodes.item(it) as Element } }
}
