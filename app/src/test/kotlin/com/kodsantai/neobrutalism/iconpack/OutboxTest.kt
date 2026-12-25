package com.kodsantai.neobrutalism.iconpack

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.IntentCompat
import com.kodsantai.neobrutalism.iconpack.core.Component
import com.kodsantai.neobrutalism.iconpack.data.InstalledApp
import com.kodsantai.neobrutalism.iconpack.launcher.problemIntent
import com.kodsantai.neobrutalism.iconpack.launcher.requestIntent
import com.kodsantai.neobrutalism.iconpack.launcher.shareIntent
import java.io.File
import java.util.zip.ZipInputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OutboxTest {
    private fun Intent.stream() = IntentCompat.getParcelableExtra(this, Intent.EXTRA_STREAM, Uri::class.java)!!

    @Test fun `request has a capped zip with an appfilter and icons`() = runBlocking {
        installSampleApps(unthemed = 40)
        val apps = testApp.installedApps.launchable().filter { it.component.packageName.startsWith("test.") }
        assertEquals(40, apps.size)
        val gone = InstalledApp(Component("test.gone", "test.gone.Main"), "Gone & <done>")

        val intent = testApp.requestIntent("help@pack.test", listOf(gone) + apps) { testApp.installedApps.icon(it, 192) }

        assertEquals("application/zip", intent.type)
        assertEquals("mailto:", intent.selector!!.dataString)
        assertEquals("help@pack.test", intent.getStringArrayExtra(Intent.EXTRA_EMAIL)!!.single())
        assertTrue(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        val files = HashMap<String, ByteArray>()
        ZipInputStream(testApp.contentResolver.openInputStream(intent.stream())!!).use { zip ->
            while (true) files[(zip.nextEntry ?: break).name] = zip.readBytes()
        }
        val xml = files.getValue("appfilter.xml").decodeToString()
        assertEquals(30, Regex("<item ").findAll(xml).count())
        assertTrue(xml.contains("Gone &amp; &lt;done&gt;"))
        // The uninstalled app is still listed, but has no picture.
        assertEquals(29, files.keys.count { it.endsWith(".png") })
        val png = files.getValue("corner_bakery.png")
        assertEquals(192, BitmapFactory.decodeByteArray(png, 0, png.size).width)
    }

    @Test fun `share sends a 512 pixel png`() = runBlocking {
        val icon = testApp.catalog.catalog().icon("whatsapp")!!
        val chooser = testApp.shareIntent(icon, testApp.iconLoader.export(icon.drawable, 512)!!)
        val send = IntentCompat.getParcelableExtra(chooser, Intent.EXTRA_INTENT, Intent::class.java)!!
        assertEquals("image/png", send.type)
        val bitmap = testApp.contentResolver.openInputStream(send.stream())!!.use(BitmapFactory::decodeStream)
        assertEquals(512, bitmap.width)
    }

    @Test fun `a new export keeps recent ones and drops day-old ones`() = runBlocking {
        val icon = testApp.catalog.catalog().icon("whatsapp")!!
        val bitmap = testApp.iconLoader.export(icon.drawable, 64)!!
        val folder = File(testApp.cacheDir, "share")
        testApp.shareIntent(icon, bitmap)
        val first = folder.listFiles()!!.single()
        testApp.shareIntent(icon, bitmap)
        assertEquals(2, folder.listFiles()!!.size)
        assertTrue(File(first, "whatsapp.png").length() > 0)

        first.setLastModified(System.currentTimeMillis() - 25 * 60 * 60 * 1000L)
        testApp.shareIntent(icon, bitmap)
        assertFalse(first.exists())
        assertEquals(2, folder.listFiles()!!.size)
    }

    @Test fun `problem report names the icon and the app`() = runBlocking {
        val icon = testApp.catalog.catalog().icon("whatsapp")!!
        val body = testApp.problemIntent("help@pack.test", icon, Component("com.whatsapp", "com.whatsapp.Main"))
            .getStringExtra(Intent.EXTRA_TEXT)!!
        listOf("Icon: whatsapp", "ComponentInfo{com.whatsapp/com.whatsapp.Main}", "Version: ", "Android: ")
            .forEach { assertTrue(it, body.contains(it)) }
        val absent = testApp.problemIntent("help@pack.test", icon, null).getStringExtra(Intent.EXTRA_TEXT)!!
        assertTrue(absent.contains("App: not installed"))
    }
}
