package com.kodsantai.neobrutalism.iconpack

import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.core.content.FileProvider
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

/** The real app and the real icon data, but with contact details set. */
class TestApp : IconPackApp() {
    override var config = AppConfig("help@pack.test", "https://pack.test/privacy")

    override fun onCreate() {
        super.onCreate()
        // FileProvider caches folders in a static field, but every test gets its own data folder.
        FileProvider::class.java.getDeclaredField("sCache").run {
            isAccessible = true
            (get(null) as MutableMap<*, *>).clear()
        }
    }
}

val testApp get() = RuntimeEnvironment.getApplication() as TestApp

/** Installs an app with one launchable activity. */
fun installApp(packageName: String, className: String, label: String, icon: Drawable? = null, home: Boolean = false) {
    val packages = shadowOf(testApp.packageManager)
    val component = ComponentName(packageName, className)
    val activity = ActivityInfo().apply {
        this.packageName = packageName
        name = className
        nonLocalizedLabel = label
        exported = true
        applicationInfo = ApplicationInfo().apply {
            this.packageName = packageName
            nonLocalizedLabel = label
        }
    }
    packages.addOrUpdateActivity(activity)
    packages.addIntentFilterForActivity(
        component,
        IntentFilter(Intent.ACTION_MAIN).apply {
            if (home) {
                addCategory(Intent.CATEGORY_HOME)
                addCategory(Intent.CATEGORY_DEFAULT)
            } else {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
        },
    )
    packages.addActivityIcon(component, icon ?: PlainIcon(Color.HSVToColor(floatArrayOf(label.hashCode().mod(360).toFloat(), 0.7f, 0.9f)), label))
}

fun installHome(packageName: String, label: String) = installApp(packageName, "$packageName.Home", label, home = true)

/** A few apps this pack knows, and some it does not. */
fun installSampleApps(unthemed: Int = 4) {
    installApp("com.whatsapp", "com.whatsapp.Main", "WhatsApp")
    installApp("com.spotify.music", "com.spotify.music.MainActivity", "Spotify")
    installApp("com.google.android.gm", "com.google.android.gm.ConversationListActivityGmail", "Gmail")
    val names = listOf("Corner Bakery", "Tidal Clock", "Harbour Bus", "Paper Plane", "Quiet Hours")
    repeat(unthemed) {
        val name = names.getOrNull(it) ?: "Local app ${it + 1}"
        installApp("test.unknown.app$it", "test.unknown.app$it.Main", name)
    }
}

/** An ordinary full-bleed app icon with a letter on it. */
class PlainIcon(private val color: Int, private val label: String, private val round: Boolean = false) : Drawable() {
    override fun draw(canvas: Canvas) {
        val b = bounds
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = this@PlainIcon.color }
        val radius = b.width() * if (round) 0.5f else 0.22f
        canvas.drawRoundRect(0f, 0f, b.width().toFloat(), b.height().toFloat(), radius, radius, paint)
        paint.color = Color.WHITE
        paint.textSize = b.height() * 0.6f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText(label.take(1), b.width() / 2f, b.height() * 0.71f, paint)
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(filter: ColorFilter?) = Unit
    override fun getIntrinsicWidth() = 192
    override fun getIntrinsicHeight() = 192

    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

fun ComposeTestRule.waitForText(text: String, substring: Boolean = false) = waitUntil(20_000) {
    onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()
}

fun ComposeTestRule.waitForLabel(label: String) = waitUntil(20_000) {
    onAllNodes(hasContentDescription(label)).fetchSemanticsNodes().isNotEmpty()
}

/** Waits until the grid shows icons. */
fun ComposeTestRule.waitForGrid() = waitUntil(20_000) {
    onAllNodes(hasContentDescription(", icon", substring = true)).fetchSemanticsNodes().isNotEmpty()
}

/** An icon cell. The description sits on a child, so match the merged clickable parent. */
fun SemanticsNodeInteractionsProvider.icon(name: String): SemanticsNodeInteraction =
    onNode(hasContentDescription("$name, icon"))

/** A chip, by label. Its text is merged with the count. */
fun SemanticsNodeInteractionsProvider.chip(label: String): SemanticsNodeInteraction = onNode(hasText(label))
