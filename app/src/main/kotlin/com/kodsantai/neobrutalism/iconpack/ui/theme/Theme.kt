package com.kodsantai.neobrutalism.iconpack.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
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
    /** The outline drawn around a focused component. Keeps 3:1 against [background]. */
    val focusRing: Color,
    val isDark: Boolean,
) {
    val primary = Color(0xFFFFD23F)
    val accent = Color(0xFFFF6B6B)
    val success = Color(0xFF88D498)
    val info = Color(0xFF74B9FF)
    val orange = Color(0xFFFFA552)
    val lavender = Color(0xFFB8A9FA)

    /** Text on every coloured fill above. */
    val onColour = Color(0xFF111111)
}

val LightColors = NbColors(
    background = Color(0xFFFFFDF5),
    surface = Color(0xFFFFFFFF),
    text = Color(0xFF111111),
    textMuted = Color(0xFF55524A),
    outline = Color(0xFF111111),
    shadow = Color(0xFF111111),
    iconPlate = null,
    focusRing = Color(0xFF1F6FEB),
    isDark = false,
)

val DarkColors = NbColors(
    background = Color(0xFF14121A),
    surface = Color(0xFF221F2B),
    text = Color(0xFFFFFDF5),
    textMuted = Color(0xFFBDB6C9),
    outline = Color(0xFFFFFDF5),
    shadow = Color(0xFF8A819E),
    iconPlate = Color(0xFF6B6480),
    focusRing = Color(0xFF74B9FF),
    isDark = true,
)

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
            typography = NbTypography,
            content = content,
        )
    }
}
