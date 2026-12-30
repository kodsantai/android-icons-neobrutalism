package com.kodsantai.neobrutalism.iconpack

import android.content.ClipboardManager
import android.content.Intent
import android.view.ViewGroup
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasScrollToKeyAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ActivityScenario
import com.kodsantai.neobrutalism.iconpack.core.IconSort
import com.kodsantai.neobrutalism.iconpack.data.Prefs
import com.kodsantai.neobrutalism.iconpack.data.ThemeMode
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowToast

@RunWith(RobolectricTestRunner::class)
class ScreenTest {
    @get:Rule val compose = createEmptyComposeRule()

    private fun launch(): ActivityScenario<MainActivity> = ActivityScenario.launch(MainActivity::class.java).also {
        compose.waitForGrid()
    }

    private fun openSettings() {
        compose.onNodeWithText("Settings").performClick()
        compose.waitForText("% themed", substring = true)
    }

    private fun scrollSettingsTo(key: String) =
        compose.onNode(hasScrollToKeyAction()).performScrollToKey(key)

    @Test fun `opens on all icons without a latest chip`() {
        launch()
        compose.onNodeWithText("Icons").assertIsSelected()
        compose.chip("All").assertIsSelected()
        compose.onAllNodesWithText("20,753 icons").assertCountEquals(1)
        compose.onAllNodesWithText("Latest").assertCountEquals(0)
    }

    @Test fun `my apps combines with a category`() {
        installSampleApps()
        launch()
        compose.onNodeWithText("My apps").performClick()
        compose.waitForText("3 icons")
        compose.onNodeWithText("My apps").assertIsOn()
        compose.chip("Google").performClick()
        compose.waitForText("1 icon")
        compose.icon("Gmail").assertExists()
    }

    @Test fun `sorts by name`() {
        installSampleApps()
        launch()
        compose.onNodeWithText("My apps").performClick()
        compose.waitForText("3 icons")
        compose.onNodeWithText("Sort: Default").performClick()
        compose.onNodeWithText("A–Z").performClick()
        compose.waitForText("Sort: A–Z")
        compose.waitUntil(10_000) {
            val x = listOf("Gmail", "Spotify", "WhatsApp").map { compose.icon(it).fetchSemanticsNode().positionInRoot.x }
            x == x.sorted()
        }
        assertEquals("NAME", Prefs(testApp).sort.value.name)
    }

    @Test fun `favourites survive recreation`() {
        val scenario = launch()
        compose.onNode(hasSetTextAction()).performTextInput("whatsapp")
        compose.waitForLabel("WhatsApp, icon")
        compose.icon("WhatsApp").performClick()
        compose.onNodeWithContentDescription("Favourite").performClick()
        compose.onNodeWithContentDescription("Favourite").assertIsOn()
        compose.onNodeWithContentDescription("Close").performClick()
        compose.onNodeWithContentDescription("Clear search").performClick()

        scenario.recreate()
        compose.waitForText("20,753 icons")
        compose.chip("Favourites").performClick()
        compose.waitForText("1 icon")
        compose.icon("WhatsApp").assertExists()
        assertEquals(setOf("whatsapp"), Prefs(testApp).favorites.value)
    }

    private fun openIcon(query: String, label: String) {
        compose.onNode(hasSetTextAction()).performTextInput(query)
        compose.waitForLabel("$label, icon")
        compose.icon(label).performClick()
        compose.waitForText("Copy name")
    }

    @Test fun `dialog credits Arcticons and opens the licences`() {
        launch()
        openIcon("whatsapp", "WhatsApp")
        compose.onNodeWithText("Based on Arcticons · CC BY-SA 4.0").assertExists().performClick()
        compose.waitForText("Licences")
        compose.onAllNodesWithText("Copy name").assertCountEquals(0)
        compose.onAllNodesWithText("Arcticons").assertCountEquals(1)
    }

    @Test fun `dialog credits Lawnicons`() {
        launch()
        openIcon("kaspium", "Kaspium")
        compose.onNodeWithText("Based on Lawnicons · Apache-2.0").assertExists()
        compose.onAllNodesWithText("Based on Arcticons", substring = true).assertCountEquals(0)
    }

    @Test fun `dialog has no credit for our own icons`() {
        launch()
        openIcon("music folder (red", "Music folder (red)")
        compose.onAllNodesWithText("Based on", substring = true).assertCountEquals(0)
    }

    @Test fun `licences list every source and the app licence`() {
        launch()
        openSettings()
        scrollSettingsTo("version")
        compose.onNodeWithText("Licences").performClick()
        compose.waitForText("Bricolage Grotesque")
        for (title in listOf("Arcticons", "Lawnicons", "This app", "Brand colours")) {
            compose.onAllNodesWithText(title).assertCountEquals(1)
        }
        compose.onNodeWithText("Icons are based on Arcticons by the Arcticons Team", substring = true).assertExists()
        compose.onNodeWithText("GNU General Public License 3.0", substring = true).assertExists()
    }

    @Test fun `empty states lead somewhere`() {
        launch()
        compose.chip("Favourites").performClick()
        compose.waitForText("No favourites yet")
        compose.onNodeWithText("Browse all icons").performClick()
        compose.waitForText("20,753 icons")

        compose.onNode(hasSetTextAction()).performTextInput("zzzzqq")
        compose.waitForText("Nothing found")
        compose.onNodeWithText("Clear search").performClick()
        compose.waitForText("20,753 icons")

        compose.onNodeWithText("My apps").performClick()
        compose.waitForText("No matches on this phone")
        compose.onNodeWithText("Turn off My apps").performClick()
        compose.waitForText("20,753 icons")
    }

    @Test fun `dialog walks the current list and copies the name`() {
        testApp.prefs.setFavorite("whatsapp", true)
        testApp.prefs.setFavorite("spotify", true)
        launch()
        compose.chip("Favourites").performClick()
        compose.waitForText("2 icons")

        // Default order puts Communication before Music.
        compose.icon("WhatsApp").performClick()
        compose.onNodeWithContentDescription("Previous icon").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Next icon").performClick()
        compose.onNodeWithText("spotify").assertExists()
        compose.onNodeWithContentDescription("Next icon").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Previous icon").assertIsEnabled()

        compose.onNodeWithText("Copy name").performClick()
        val clip = testApp.getSystemService(ClipboardManager::class.java).primaryClip!!
        assertEquals("spotify", clip.getItemAt(0).text)
        compose.onNodeWithText("Copied").assertExists()
    }

    @Test fun `category in settings opens the icons tab with only that filter`() {
        launch()
        compose.onNodeWithText("My apps").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("zzzz")
        openSettings()
        scrollSettingsTo("category_list")
        // The categories are one tall card, so its row can sit under the floating navigation. Click it by action.
        compose.onNodeWithText("Weather").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForText("123 icons")
        compose.chip("Weather").assertIsSelected()
        compose.onNodeWithText("Icons").assertIsSelected()
    }

    @Test fun `theme choice persists`() {
        launch()
        openSettings()
        scrollSettingsTo("theme_options")
        compose.onNodeWithText("Dark").performClick()
        compose.onNodeWithText("Dark").assertIsSelected()
        assertEquals(ThemeMode.DARK, Prefs(testApp).theme.value)
    }

    @Test fun `progress counts apps and hides the request at zero`() {
        installSampleApps(unthemed = 0)
        launch()
        openSettings()
        compose.waitForText("100% themed")
        compose.onNodeWithText("3 of 3 apps").assertExists()
        compose.onAllNodesWithText("Request", substring = true).assertCountEquals(0)
    }

    @Test fun `progress works with no apps at all`() {
        launch()
        openSettings()
        compose.onNodeWithText("0% themed").assertExists()
        compose.onNodeWithText("0 of 0 apps").assertExists()
    }

    @Test fun `request falls back to copying when there is no mail app`() {
        installSampleApps(unthemed = 35)
        launch()
        openSettings()
        compose.onNodeWithText("Request 35").performClick()
        compose.waitForText("Send 30 by email")
        shadowOf(testApp).checkActivities(true)
        compose.onNodeWithText("Send 30 by email").performClick()
        compose.waitForText("No email app found", substring = true)
        compose.onNodeWithText("Copy list").performClick()
        val clip = testApp.getSystemService(ClipboardManager::class.java).primaryClip!!
        assertTrue(clip.getItemAt(0).text.contains("ComponentInfo{test.unknown.app0/test.unknown.app0.Main}"))
    }

    @Test fun `request opens an email`() {
        installSampleApps()
        launch()
        openSettings()
        compose.onNodeWithText("Request 4").performClick()
        compose.waitForText("Send 4 by email")
        compose.onNodeWithText("Send 4 by email").performClick()
        var sent: Intent? = null
        compose.waitUntil(20_000) {
            sent = sent ?: shadowOf(testApp).nextStartedActivity
            sent != null
        }
        assertEquals(Intent.ACTION_SEND, sent!!.action)
    }

    @Test fun `apply asks the default launcher`() {
        installHome("com.teslacoilsw.launcher", "Nova Launcher")
        launch()
        openSettings()
        shadowOf(testApp).clearNextStartedActivities()
        compose.onNodeWithText("Apply to Nova Launcher").performClick()
        compose.waitForIdle()
        assertEquals("com.teslacoilsw.launcher.APPLY_ICON_THEME", shadowOf(testApp).nextStartedActivity.action)
    }

    @Test fun `apply shows the steps when the launcher refuses`() {
        installHome("app.lawnchair", "Lawnchair")
        launch()
        openSettings()
        shadowOf(testApp).checkActivities(true)
        compose.onNodeWithText("Apply to Lawnchair").performClick()
        compose.waitForText("Apply on Lawnchair")
        compose.onNodeWithText("Open launcher").assertExists()
    }

    @Test fun `unsupported launcher offers the supported ones`() {
        installHome("com.google.android.apps.nexuslauncher", "Pixel Launcher")
        launch()
        openSettings()
        compose.onNodeWithText("Choose a launcher").performClick()
        compose.waitForText("Pixel Launcher doesn’t support icon packs, and no launcher that does is installed.")
    }

    @Test fun `contact features are hidden while the placeholders are set`() {
        testApp.config = AppConfig()
        installSampleApps()
        launch()
        openSettings()
        compose.onNodeWithText("3 of 7 apps").assertExists()
        compose.onAllNodesWithText("Request", substring = true).assertCountEquals(0)
        scrollSettingsTo("version")
        compose.onNodeWithText("Licences").assertExists()
        compose.onAllNodesWithText("Contact support").assertCountEquals(0)
        compose.onAllNodesWithText("Privacy policy").assertCountEquals(0)
    }

    @Test fun `fast scroller jumps through the list`() {
        testApp.prefs.setSort(IconSort.NAME)
        launch()
        compose.icon("#mono").assertExists()
        // The scroller has no semantics on purpose, so drag it by position.
        compose.onRoot().performTouchInput {
            down(Offset(right - 10.dp.toPx(), 220.dp.toPx()))
            repeat(10) { moveBy(Offset(0f, 30.dp.toPx())) }
            up()
        }
        compose.waitForIdle()
        compose.icon("#mono").assertDoesNotExist()
    }

    @Test fun `scroller reacts beside the thumb and lets taps through`() {
        testApp.prefs.setSort(IconSort.NAME)
        launch()
        // 40 dp from the edge is inside the 48 dp target and also inside the last column.
        fun beside(scope: TouchInjectionScope) = with(scope) { Offset(right - 40.dp.toPx(), 220.dp.toPx()) }
        compose.onRoot().performTouchInput { click(beside(this)) }
        compose.waitForText("Copy name")
        compose.onNodeWithContentDescription("Close").performClick()
        compose.icon("#mono").assertExists()

        compose.onRoot().performTouchInput {
            down(beside(this))
            repeat(10) { moveBy(Offset(0f, 30.dp.toPx())) }
            up()
        }
        compose.waitForIdle()
        compose.icon("#mono").assertDoesNotExist()
        compose.onAllNodesWithText("Copy name").assertCountEquals(0)
    }

    @Test fun `keyboard leaves the results visible`() {
        val scenario = launch()
        compose.onNode(hasSetTextAction()).performTextInput("a")
        val root = compose.onRoot().getUnclippedBoundsInRoot()
        fun gridBottom() = compose.onAllNodes(hasScrollToIndexAction()).let { nodes ->
            List(nodes.fetchSemanticsNodes().size) { nodes[it].getUnclippedBoundsInRoot().bottom }.max()
        }
        scenario.setInsets(navigation = 48, keyboard = 0)
        compose.waitForIdle()
        assertEquals(root.bottom.value, gridBottom().value, 1f)

        // The keyboard inset already includes the navigation bar, so the list ends exactly at the keyboard.
        scenario.setInsets(navigation = 48, keyboard = 320)
        compose.waitForIdle()
        assertEquals(root.bottom.value - 320, gridBottom().value, 1f)

        compose.onNode(hasSetTextAction()).performTextInput("zzzzqq")
        compose.waitForText("Nothing found")
        val button = compose.onNodeWithText("Clear search").getUnclippedBoundsInRoot()
        assertTrue("$button", button.bottom.value <= root.bottom.value - 320)
    }

    @Test fun `intent extras can't reach the saved state`() {
        val intent = Intent(testApp, MainActivity::class.java)
            .putExtra("tab", "x").putExtra("my_apps", "x").putExtra("query", 7).putExtra("filter", "category:google")
        ActivityScenario.launch<MainActivity>(intent)
        compose.waitForGrid()
        compose.onNodeWithText("Icons").assertIsSelected()
        compose.chip("All").assertIsSelected()
    }

    @Test fun `request sheet and choice survive recreation`() {
        installSampleApps()
        val scenario = launch()
        openSettings()
        compose.onNodeWithText("Request 4").performClick()
        compose.waitForText("Send 4 by email")
        compose.onNodeWithText("Tidal Clock").performClick()
        compose.waitForText("Send 3 by email")

        scenario.recreate()
        compose.waitForText("Send 3 by email")
        compose.onNodeWithText("Tidal Clock").assertIsOff()
        compose.onNodeWithText("Corner Bakery").assertIsOn()
    }

    @Test fun `apply steps survive recreation`() {
        installHome("fr.neamar.kiss", "KISS")
        val scenario = launch()
        openSettings()
        compose.onNodeWithText("How to apply on KISS").performClick()
        compose.waitForText("Open KISS settings.")
        scenario.recreate()
        compose.waitForText("Open KISS settings.")
    }

    @Test fun `full storage shows a message and keeps the request open`() {
        installSampleApps()
        // A file where the export folder should be fails the same way as a full disk: with an IOException.
        File(testApp.cacheDir, "request").writeText("")
        launch()
        openSettings()
        compose.onNodeWithText("Request 4").performClick()
        compose.waitForText("Send 4 by email")
        compose.onNodeWithText("Send 4 by email").performClick()
        compose.waitUntil(20_000) { ShadowToast.getTextOfLatestToast() != null }
        assertEquals(testApp.getString(R.string.export_failed), ShadowToast.getTextOfLatestToast())
        compose.onNodeWithText("Send 4 by email").assertIsEnabled()
    }

    @Test fun `full storage shows a message when sharing`() {
        File(testApp.cacheDir, "share").writeText("")
        testApp.prefs.setFavorite("whatsapp", true)
        launch()
        compose.chip("Favourites").performClick()
        compose.waitForText("1 icon")
        compose.icon("WhatsApp").performClick()
        compose.onNodeWithContentDescription("Share icon").performClick()
        compose.waitUntil(20_000) { ShadowToast.getTextOfLatestToast() != null }
        assertEquals(testApp.getString(R.string.export_failed), ShadowToast.getTextOfLatestToast())
    }

    private fun ActivityScenario<MainActivity>.setInsets(navigation: Int, keyboard: Int) = onActivity { activity ->
        val density = activity.resources.displayMetrics.density
        fun bottom(dp: Int) = Insets.of(0, 0, 0, (dp * density).toInt())
        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.navigationBars(), bottom(navigation))
            .setInsets(WindowInsetsCompat.Type.ime(), bottom(keyboard))
            .setVisible(WindowInsetsCompat.Type.ime(), keyboard > 0)
            .build()
        val content = activity.findViewById<ViewGroup>(android.R.id.content)
        ViewCompat.dispatchApplyWindowInsets(content.getChildAt(0), insets)
    }

    @Test fun `filter survives recreation`() {
        val google = testApp.assets.open("categories.tsv").bufferedReader().readLines()
            .single { it.startsWith("google\t") }.substringAfterLast('\t')
        val scenario = launch()
        compose.chip("Google").performClick()
        compose.waitForText("$google icons")
        scenario.recreate()
        compose.waitForText("$google icons")
        compose.chip("Google").assertIsSelected()
    }
}
