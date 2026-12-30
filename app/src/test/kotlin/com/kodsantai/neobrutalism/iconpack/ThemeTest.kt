package com.kodsantai.neobrutalism.iconpack

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import com.kodsantai.neobrutalism.iconpack.ui.nb.NbDimens
import com.kodsantai.neobrutalism.iconpack.ui.nb.surfaceShift
import com.kodsantai.neobrutalism.iconpack.ui.theme.DarkColors
import com.kodsantai.neobrutalism.iconpack.ui.theme.LightColors
import com.kodsantai.neobrutalism.iconpack.ui.theme.NbType
import com.kodsantai.neobrutalism.iconpack.ui.theme.NbTypography
import org.junit.Assert.assertEquals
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
                c.onColour to c.info, c.onColour to c.orange, c.onColour to c.lavender,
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

    @Test fun `focus ring stands out on both backgrounds and surfaces`() {
        for (c in listOf(LightColors, DarkColors)) {
            assertTrue("dark=${c.isDark} background", contrast(c.focusRing, c.background) >= 3f)
            assertTrue("dark=${c.isDark} surface", contrast(c.focusRing, c.surface) >= 3f)
        }
        assertEquals(Color(0xFF1F6FEB), LightColors.focusRing)
        assertEquals(Color(0xFF74B9FF), DarkColors.focusRing)
    }

    @Test fun `palette matches the design tokens`() {
        assertEquals(Color(0xFFFFFDF5), LightColors.background)
        assertEquals(Color(0xFF14121A), DarkColors.background)
        assertEquals(Color(0xFFFFD23F), LightColors.primary)
        assertEquals(Color(0xFFFF6B6B), LightColors.accent)
        assertEquals(Color(0xFF88D498), LightColors.success)
    }

    @Test fun `a full press is flush with the shadow, lifted or not`() {
        assertEquals(5f, surfaceShift(shadow = 5f, lift = 2f, lifted = true, depth = 1f))
        assertEquals(-2f, surfaceShift(shadow = 5f, lift = 2f, lifted = true, depth = 0f))
        assertEquals(3f, surfaceShift(shadow = 3f, lift = 2f, lifted = false, depth = 1f))
        assertEquals(0f, surfaceShift(shadow = 3f, lift = 2f, lifted = false, depth = 0f))
    }

    @Test fun `shadows grow from sm to lg`() {
        assertEquals(listOf(3f, 5f, 8f), listOf(NbDimens.shadowSm, NbDimens.shadow, NbDimens.shadowLg).map { it.value })
    }

    @Test fun `type roles keep their weights and sizes`() {
        assertEquals(FontWeight(800), NbTypography.displayLarge.fontWeight)
        assertEquals(28f, NbType.title.fontSize.value)
        assertEquals(18f, NbType.heading.fontSize.value)
        assertEquals(15f, NbType.body.fontSize.value)
        assertEquals(FontWeight(800), NbType.label.fontWeight)
        assertEquals(12f, NbType.small.fontSize.value)
    }

    @Test fun `placeholders count as unset`() {
        assertNull(AppConfig("support@example.com", "https://example.com/privacy").supportEmail)
        assertNull(AppConfig("", "https://example.com/privacy").privacyPolicyUrl)
        assertFalse(AppConfig("a@b.test", "https://b.test").supportEmail.isNullOrEmpty())
    }
}
