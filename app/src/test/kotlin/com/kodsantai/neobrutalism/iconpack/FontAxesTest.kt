package com.kodsantai.neobrutalism.iconpack

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Robolectric could ignore the variable font axes and draw every weight the same. This renders the text and
 * counts ink, so such a change would fail here instead of going unseen in the screenshots.
 */
@OptIn(ExperimentalTextApi::class)
@RunWith(RobolectricTestRunner::class)
class FontAxesTest {
    @get:Rule val compose = createComposeRule()
    private val family = mutableStateOf<FontFamily>(FontFamily.Default)

    @Before fun show() {
        compose.setContent {
            Text(
                "Hamburgefonstiv",
                Modifier.width(400.dp).background(Color.White),
                style = TextStyle(fontFamily = family.value, fontSize = 24.sp, color = Color.Black),
            )
        }
    }

    private fun ink(font: Int, vararg settings: FontVariation.Setting): Int {
        family.value = FontFamily(Font(font, FontWeight.Normal, variationSettings = FontVariation.Settings(*settings)))
        compose.waitForIdle()
        val pixels = compose.onRoot().captureToImage().toPixelMap()
        var dark = 0
        for (x in 0 until pixels.width) for (y in 0 until pixels.height) if (pixels[x, y].red < 0.5f) dark++
        return dark
    }

    @Test fun `weight axis changes Jakarta`() {
        val light = ink(R.font.plus_jakarta_sans, FontVariation.weight(300))
        val heavy = ink(R.font.plus_jakarta_sans, FontVariation.weight(800))
        assertTrue("300=$light 800=$heavy", heavy > light * 1.3)
    }

    @Test fun `weight axis changes Bricolage`() {
        val light = ink(R.font.bricolage_grotesque, FontVariation.weight(300), FontVariation.Setting("opsz", 24f))
        val heavy = ink(R.font.bricolage_grotesque, FontVariation.weight(800), FontVariation.Setting("opsz", 24f))
        assertTrue("300=$light 800=$heavy", heavy > light * 1.3)
    }

    @Test fun `opsz axis changes Bricolage`() {
        val small = ink(R.font.bricolage_grotesque, FontVariation.weight(700), FontVariation.Setting("opsz", 12f))
        val large = ink(R.font.bricolage_grotesque, FontVariation.weight(700), FontVariation.Setting("opsz", 96f))
        assertTrue("opsz12=$small opsz96=$large", small != large)
    }
}
