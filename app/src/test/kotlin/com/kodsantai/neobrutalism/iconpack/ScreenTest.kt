package com.kodsantai.neobrutalism.iconpack

import android.content.ClipboardManager
import android.content.Intent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasScrollToKeyAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import com.kodsantai.neobrutalism.iconpack.core.IconSort
import com.kodsantai.neobrutalism.iconpack.data.Prefs
import com.kodsantai.neobrutalism.iconpack.data.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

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
        compose.onAllNodesWithText("12,142 icons").assertCountEquals(1)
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
        compose.waitForText("12,142 icons")
        compose.chip("Favourites").performClick()
        compose.waitForText("1 icon")
        compose.icon("WhatsApp").assertExists()
        assertEquals(setOf("whatsapp"), Prefs(testApp).favorites.value)
    }

    @Test fun `empty states lead somewhere`() {
        launch()
        compose.chip("Favourites").performClick()
        compose.waitForText("No favourites yet")
        compose.onNodeWithText("Browse all icons").performClick()
        compose.waitForText("12,142 icons")

        compose.onNode(hasSetTextAction()).performTextInput("zzzzqq")
        compose.waitForText("Nothing found")
        compose.onNodeWithText("Clear search").performClick()
        compose.waitForText("12,142 icons")

        compose.onNodeWithText("My apps").performClick()
        compose.waitForText("No matches on this phone")
        compose.onNodeWithText("Turn off My apps").performClick()
        compose.waitForText("12,142 icons")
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
        scrollSettingsTo("category:weather")
        compose.onNodeWithText("Weather").performClick()
        compose.waitForText("92 icons")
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
