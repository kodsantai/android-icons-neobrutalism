package com.kodsantai.neobrutalism.iconpack

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.core.content.IntentCompat
import androidx.test.core.app.ActivityScenario
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PickerTest {
    @get:Rule val compose = createEmptyComposeRule()

    private fun launch(): ActivityScenario<MainActivity> {
        // Lawnchair names the activity explicitly, so do the same.
        val intent = Intent("com.novalauncher.THEME").setClass(testApp, MainActivity::class.java)
        return ActivityScenario.launchActivityForResult<MainActivity>(intent).also {
            compose.waitForText("Pick an icon")
            compose.waitForText("12,142 icons")
            compose.onNode(hasSetTextAction()).performTextInput("whatsapp")
            compose.waitForLabel("WhatsApp, icon")
        }
    }

    private fun assertPicked(scenario: ActivityScenario<MainActivity>) {
        // The icon is drawn in the background before the activity finishes.
        compose.waitUntil(20_000) {
            var finishing = false
            scenario.onActivity { finishing = it.isFinishing }
            finishing
        }
        val result = scenario.result
        assertEquals(Activity.RESULT_OK, result.resultCode)
        val bitmap = IntentCompat.getParcelableExtra(result.resultData, "icon", Bitmap::class.java)!!
        assertEquals(192 to Bitmap.Config.ARGB_8888, bitmap.width to bitmap.config)
        @Suppress("DEPRECATION")
        val resource = IntentCompat.getParcelableExtra(
            result.resultData, Intent.EXTRA_SHORTCUT_ICON_RESOURCE, Intent.ShortcutIconResource::class.java,
        )!!
        assertEquals("${testApp.packageName}:drawable/whatsapp", resource.resourceName)
    }

    @Test fun `tap returns the bitmap and the resource`() {
        val scenario = launch()
        compose.onAllNodesWithText("Settings").assertCountEquals(0)
        compose.icon("WhatsApp").performClick()
        assertPicked(scenario)
    }

    @Test fun `long press previews first`() {
        val scenario = launch()
        compose.icon("WhatsApp").performTouchInput { longClick() }
        compose.waitForText("Use this icon")
        compose.onNodeWithText("Use this icon").performClick()
        assertPicked(scenario)
    }

    @Test fun `back cancels`() {
        val scenario = launch()
        scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        assertEquals(Activity.RESULT_CANCELED, scenario.result.resultCode)
    }
}
