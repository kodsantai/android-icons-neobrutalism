package com.kodsantai.neobrutalism.iconpack

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.kodsantai.neobrutalism.iconpack.ui.theme.DarkColors
import com.kodsantai.neobrutalism.iconpack.ui.theme.LightColors
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeTest {
    private fun contrast(a: Color, b: Color): Float {
        val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
        return (light + 0.05f) / (dark + 0.05f)
    }

    @Test fun `text is readable on every surface`() {
        for (c in listOf(LightColors, DarkColors)) {
            val pairs = listOf(
                c.text to c.background, c.text to c.surface,
                c.textMuted to c.background, c.textMuted to c.surface,
                c.onColour to c.primary, c.onColour to c.accent, c.onColour to c.success,
            )
            pairs.forEach { (text, on) -> assertTrue("dark=${c.isDark} $text on $on", contrast(text, on) >= 4.5f) }
        }
    }

    @Test fun `outlines and icon plates stand out`() {
        for (c in listOf(LightColors, DarkColors)) {
            assertTrue(contrast(c.outline, c.background) >= 3f)
            assertTrue(contrast(c.shadow, c.background) >= 3f)
        }
        assertTrue(contrast(Color(0xFF111111), DarkColors.iconPlate!!) >= 3f)
    }

    @Test fun `placeholders count as unset`() {
        assertNull(AppConfig("support@example.com", "https://example.com/privacy").supportEmail)
        assertNull(AppConfig("", "https://example.com/privacy").privacyPolicyUrl)
        assertFalse(AppConfig("a@b.test", "https://b.test").supportEmail.isNullOrEmpty())
    }
}
