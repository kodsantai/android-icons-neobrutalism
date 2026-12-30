@file:OptIn(ExperimentalRoborazziApi::class)

package com.kodsantai.neobrutalism.iconpack

import android.content.Intent
import android.view.KeyEvent
import android.view.ViewGroup
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.drawable.AdaptiveIconDrawable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasScrollToKeyAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.test.core.app.ActivityScenario
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.kodsantai.neobrutalism.iconpack.core.IconSort
import com.kodsantai.neobrutalism.iconpack.data.ThemeMode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.util.ReflectionHelpers
import org.robolectric.util.ReflectionHelpers.ClassParameter

@RunWith(RobolectricTestRunner::class)
class ScreenshotTest {
    /** Text and curves can differ by a few pixels between machines. */
    private val options = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.002f))
    @get:Rule val compose = createEmptyComposeRule()

    private fun launch(
        theme: ThemeMode,
        intent: Intent = Intent(testApp, MainActivity::class.java),
    ): ActivityScenario<MainActivity> {
        testApp.prefs.setTheme(theme)
        return ActivityScenario.launch<MainActivity>(intent).also { compose.waitForGrid() }
    }

    private fun shoot(name: String) {
        // Icons are drawn on background threads, outside what Compose waits for.
        repeat(5) {
            compose.waitForIdle()
            Thread.sleep(120)
        }
        compose.waitForIdle()
        captureScreenRoboImage("src/test/screenshots/$name.png", options)
    }

    private fun openWhatsApp() {
        compose.onNode(hasSetTextAction()).performTextInput("whats")
        // Leaves the field, so a blinking cursor can't change the screenshot.
        compose.onNode(hasSetTextAction()).performImeAction()
        compose.waitForLabel("WhatsApp, icon")
        compose.icon("WhatsApp").performClick()
    }

    private fun settings() {
        compose.onNodeWithText("Settings").performClick()
        compose.waitForText("% themed", substring = true)
    }

    @Test fun `icons light`() = icons(ThemeMode.LIGHT)
    @Test fun `icons dark`() = icons(ThemeMode.DARK)
    private fun icons(theme: ThemeMode) {
        launch(theme)
        shoot("icons_${theme.name.lowercase()}")
    }

    @Test fun `icons with large text`() {
        RuntimeEnvironment.setFontScale(2f)
        launch(ThemeMode.LIGHT)
        shoot("icons_font_200")
    }

    @Test fun `dialog light`() = dialog(ThemeMode.LIGHT)
    @Test fun `dialog dark`() = dialog(ThemeMode.DARK)
    private fun dialog(theme: ThemeMode) {
        testApp.prefs.setFavorite("whatsapp", true)
        launch(theme)
        openWhatsApp()
        shoot("dialog_${theme.name.lowercase()}")
        if (theme == ThemeMode.LIGHT) {
            compose.onNodeWithText("Wallpaper").performClick()
            shoot("dialog_wallpaper")
        }
    }

    @Test fun `dialog with large text`() {
        RuntimeEnvironment.setFontScale(2f)
        launch(ThemeMode.LIGHT)
        openWhatsApp()
        shoot("dialog_font_200")
    }

    @Test fun `my apps`() {
        installSampleApps()
        launch(ThemeMode.LIGHT)
        compose.onNodeWithText("My apps").performClick()
        compose.waitForText("3 icons")
        shoot("my_apps")
    }

    @Test fun `favourites empty`() {
        launch(ThemeMode.LIGHT)
        compose.chip("Favourites").performClick()
        compose.waitForText("No favourites yet")
        shoot("favourites_empty")
    }

    @Test fun `sort menu`() {
        testApp.prefs.setSort(IconSort.NAME)
        launch(ThemeMode.LIGHT)
        compose.onNodeWithText("Sort: A–Z").performClick()
        compose.waitForText("Default")
        shoot("sort_menu")
    }

    @Test fun `fast scroll`() {
        testApp.prefs.setSort(IconSort.NAME)
        launch(ThemeMode.LIGHT)
        compose.onRoot().performTouchInput {
            down(Offset(right - 10.dp.toPx(), 220.dp.toPx()))
            repeat(10) { moveBy(Offset(0f, 25.dp.toPx())) }
        }
        shoot("fast_scroll")
    }

    /** The adaptive icon under a round and a square mask, next to its monochrome layer. */
    @Test fun `app icon`() {
        val icon = testApp.getDrawable(R.mipmap.nb_launcher) as AdaptiveIconDrawable
        val size = 432
        val sheet = createBitmap(size * 3 + 120, size + 60)
        val canvas = Canvas(sheet)
        canvas.drawColor(Color.parseColor("#7DB3FF"))
        listOf(0.5f, 0.24f, 0.5f).forEachIndexed { i, corner ->
            canvas.save()
            canvas.translate(30f + i * (size + 30), 30f)
            val end = size.toFloat()
            canvas.clipPath(Path().apply { addRoundRect(0f, 0f, end, end, end * corner, end * corner, Path.Direction.CW) })
            // Layers are 108 units with the middle 72 visible.
            val bleed = size / 4
            val layers = if (i < 2) listOf(icon.background, icon.foreground) else listOf(icon.monochrome!!)
            if (i == 2) canvas.drawColor(Color.parseColor("#D8E2FF"))
            layers.forEach {
                it.setBounds(-bleed, -bleed, size + bleed, size + bleed)
                it.draw(canvas)
            }
            canvas.restore()
        }
        sheet.captureRoboImage("src/test/screenshots/app_icon.png", options)
    }

    @Test fun `settings light`() = settings(ThemeMode.LIGHT)
    @Test fun `settings dark`() = settings(ThemeMode.DARK)
    private fun settings(theme: ThemeMode) {
        installSampleApps()
        installHome("com.teslacoilsw.launcher", "Nova Launcher")
        launch(theme)
        settings()
        shoot("settings_top_${theme.name.lowercase()}")
        compose.onNode(hasScrollToKeyAction()).performScrollToKey("version")
        shoot("settings_bottom_${theme.name.lowercase()}")
    }

    @Test fun `apply steps`() {
        installHome("fr.neamar.kiss", "KISS")
        launch(ThemeMode.LIGHT)
        settings()
        compose.onNodeWithText("How to apply on KISS").performClick()
        compose.waitForText("Open launcher")
        shoot("apply_steps")
    }

    @Test fun `choose launcher`() {
        installHome("com.google.android.apps.nexuslauncher", "Pixel Launcher")
        launch(ThemeMode.DARK)
        settings()
        compose.onNodeWithText("Choose a launcher").performClick()
        compose.waitForText("Pixel Launcher doesn’t", substring = true)
        shoot("apply_choose_dark")
    }

    @Test fun `request sheet`() {
        installSampleApps(unthemed = 12)
        launch(ThemeMode.LIGHT)
        settings()
        compose.onNodeWithText("Request 12").performClick()
        compose.waitForText("Send 12 by email")
        shoot("request_sheet")
    }

    /** A grouped row with keyboard focus draws the ring inside its bounds. */
    @Test fun `settings row focused`() {
        val scenario = launch(ThemeMode.LIGHT)
        settings()
        // Buttons only take focus in keyboard mode. Robolectric starts in touch mode and without window focus.
        scenario.onActivity {
            val root = ReflectionHelpers.callInstanceMethod<Any>(it.window.decorView, "getViewRootImpl")
            ReflectionHelpers.callInstanceMethod<Any>(root, "windowFocusChanged", ClassParameter.from(Boolean::class.java, true))
            ReflectionHelpers.callInstanceMethod<Any>(root, "ensureTouchMode", ClassParameter.from(Boolean::class.java, false))
            it.findViewById<ViewGroup>(android.R.id.content).getChildAt(0).requestFocus()
            it.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_SHIFT_LEFT))
            it.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_SHIFT_LEFT))
        }
        compose.waitForIdle()
        // Entering keyboard mode focuses the first control, which can scroll the list, so scroll afterwards.
        compose.onNode(hasScrollToKeyAction()).performScrollToKey("version")
        compose.onNodeWithText("Licences").performSemanticsAction(SemanticsActions.RequestFocus)
        compose.onNodeWithText("Licences").assertIsFocused()
        shoot("settings_row_focused")
    }

    @Test fun licences() {
        launch(ThemeMode.LIGHT)
        settings()
        compose.onNode(hasScrollToKeyAction()).performScrollToKey("version")
        compose.onNodeWithText("Licences").performClick()
        compose.waitForText("Bricolage Grotesque")
        shoot("licences")
    }

    @Test fun picker() {
        launch(ThemeMode.LIGHT, Intent("com.novalauncher.THEME").setClass(testApp, MainActivity::class.java))
        compose.waitForText("Pick an icon")
        shoot("picker")
    }

    /** Puts ordinary app icons through iconback, scale, iconmask and iconupon, as Nova does. */
    @Test fun masks() {
        val loader = testApp.iconLoader
        fun part(name: String) = BitmapFactory.decodeResource(testApp.resources, loader.resourceId(name))
        val mask = part("iconmask")
        val upon = part("iconupon")
        val sheet = createBitmap(4 * 216 + 24, 4 * 216 + 24)
        val canvas = Canvas(sheet)
        canvas.drawColor(Color.parseColor("#7DB3FF"))
        val labels = "ABCDEFGH"
        for (i in 0 until 16) {
            val source = PlainIcon(Color.HSVToColor(floatArrayOf(i * 47f % 360, 0.6f, 0.85f)), labels[i % 8].toString(), round = i % 2 == 1)
            val x = 24f + i % 4 * 216
            val y = 24f + i / 4 * 216
            canvas.drawBitmap(themed(source.toBitmap(192, 192), part("iconback_${i % 8 + 1}"), mask, upon), x, y, null)
        }
        sheet.captureRoboImage("src/test/screenshots/masks.png", options)
    }

    private fun themed(icon: Bitmap, back: Bitmap, mask: Bitmap, upon: Bitmap): Bitmap {
        val size = 192
        val scale = 0.62f
        val clipped = createBitmap(size, size)
        Canvas(clipped).run {
            val inset = size * (1 - scale) / 2
            translate(inset, inset)
            scale(scale, scale)
            drawBitmap(icon, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
        }
        Canvas(clipped).drawBitmap(mask, 0f, 0f, Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT) })
        return createBitmap(size, size).also {
            Canvas(it).run {
                drawBitmap(back, 0f, 0f, null)
                drawBitmap(clipped, 0f, 0f, null)
                drawBitmap(upon, 0f, 0f, null)
            }
        }
    }
}
