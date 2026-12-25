package com.kodsantai.neobrutalism.iconpack.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.kodsantai.neobrutalism.iconpack.R
import com.kodsantai.neobrutalism.iconpack.data.ThemeMode

@Immutable
data class NbColors(
    val background: Color,
    val surface: Color,
    val text: Color,
    val textMuted: Color,
    val outline: Color,
    val shadow: Color,
    /** Behind icons in dark mode, where their baked-in black borders would disappear. */
    val iconPlate: Color?,
    val isDark: Boolean,
) {
    val primary = Color(0xFFFFD02F)
    val accent = Color(0xFFFF7BC0)
    val success = Color(0xFF54D65B)

    /** Text on [primary], [accent] and [success]. */
    val onColour = Color(0xFF111111)
}

val LightColors = NbColors(
    background = Color(0xFFFFF6E3),
    surface = Color(0xFFFFFFFF),
    text = Color(0xFF111111),
    textMuted = Color(0xFF5C574B),
    outline = Color(0xFF111111),
    shadow = Color(0xFF111111),
    iconPlate = null,
    isDark = false,
)

val DarkColors = NbColors(
    background = Color(0xFF17151C),
    surface = Color(0xFF26232E),
    text = Color(0xFFFFF6E3),
    textMuted = Color(0xFFBDB6C9),
    outline = Color(0xFFFFF6E3),
    shadow = Color(0xFF8A819E),
    iconPlate = Color(0xFF6B6480),
    isDark = true,
)

/** Space Grotesk for titles and headings. Body text uses the system font. */
@OptIn(ExperimentalTextApi::class)
val Grotesk = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
)

object NbType {
    val title = TextStyle(fontFamily = Grotesk, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 32.sp)
    val heading = TextStyle(fontFamily = Grotesk, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 24.sp)
    val body = TextStyle(fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 21.sp)
    val label = TextStyle(fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 18.sp)
    val small = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp)
}

private val LocalNbColors = staticCompositionLocalOf { LightColors }

object NbTheme {
    val colors: NbColors
        @Composable @ReadOnlyComposable get() = LocalNbColors.current
}

@Composable
fun ThemeMode.isDark() = when (this) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun NbTheme(dark: Boolean, content: @Composable () -> Unit) {
    val c = if (dark) DarkColors else LightColors
    // Material parts we reuse (sheets, menus, text selection) pick up the same tokens.
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val scheme = base.copy(
        primary = c.primary, onPrimary = c.onColour,
        secondary = c.accent, onSecondary = c.onColour,
        background = c.background, onBackground = c.text,
        surface = c.surface, onSurface = c.text,
        surfaceVariant = c.surface, onSurfaceVariant = c.textMuted,
        surfaceContainer = c.surface, surfaceContainerLow = c.surface, surfaceContainerHigh = c.surface,
        outline = c.outline, outlineVariant = c.outline,
    )
    CompositionLocalProvider(LocalNbColors provides c) {
        MaterialTheme(
            colorScheme = scheme,
            typography = Typography(
                titleLarge = NbType.title, titleMedium = NbType.heading,
                bodyLarge = NbType.body, bodyMedium = NbType.body, labelLarge = NbType.label,
            ),
            content = content,
        )
    }
}
