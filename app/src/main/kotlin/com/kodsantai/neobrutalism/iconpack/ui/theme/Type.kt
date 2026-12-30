package com.kodsantai.neobrutalism.iconpack.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.kodsantai.neobrutalism.iconpack.R

/**
 * Bricolage Grotesque for display text and headings, Plus Jakarta Sans for body text and labels. Both are
 * variable fonts. Each style asks for its own weight, and Bricolage also for its optical size.
 */
@OptIn(ExperimentalTextApi::class)
private fun bricolage(weight: Int, opsz: Float) = FontFamily(
    Font(
        R.font.bricolage_grotesque, FontWeight(weight),
        variationSettings = FontVariation.Settings(
            FontVariation.weight(weight), FontVariation.Setting("opsz", opsz),
        ),
    ),
)

@OptIn(ExperimentalTextApi::class)
private fun jakarta(weight: Int) = FontFamily(
    Font(
        R.font.plus_jakarta_sans, FontWeight(weight),
        variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
    ),
)

private fun display(weight: Int, size: Int, line: Int, spacing: Float) = TextStyle(
    fontFamily = bricolage(weight, size.toFloat()), fontWeight = FontWeight(weight),
    fontSize = size.sp, lineHeight = line.sp, letterSpacing = spacing.sp,
)

private fun text(weight: Int, size: Int, line: Int, spacing: Float) = TextStyle(
    fontFamily = jakarta(weight), fontWeight = FontWeight(weight),
    fontSize = size.sp, lineHeight = line.sp, letterSpacing = spacing.sp,
)

/** The scale from the design spec. Sizes are sp, so large text settings still work. Bricolage opsz = size. */
val NbTypography = Typography(
    displayLarge = display(800, 48, 52, -0.5f),
    displayMedium = display(800, 40, 44, -0.5f),
    displaySmall = display(800, 34, 40, -0.25f),
    headlineLarge = display(800, 30, 36, -0.25f),
    headlineMedium = display(700, 28, 32, 0f),
    headlineSmall = display(700, 24, 30, 0f),
    titleLarge = display(700, 22, 28, 0f),
    titleMedium = display(700, 18, 24, 0f),
    titleSmall = text(700, 15, 20, 0.1f),
    bodyLarge = text(500, 16, 24, 0.15f),
    bodyMedium = text(500, 15, 22, 0.1f),
    bodySmall = text(500, 12, 16, 0.2f),
    labelLarge = text(800, 14, 20, 0.3f),
    labelMedium = text(700, 12, 16, 0.4f),
    labelSmall = text(700, 11, 16, 0.5f),
)

/** The names the screens already use, now pointing at the Material roles. */
object NbType {
    val title: TextStyle get() = NbTypography.headlineMedium
    val heading: TextStyle get() = NbTypography.titleMedium
    val body: TextStyle get() = NbTypography.bodyMedium
    val label: TextStyle get() = NbTypography.labelLarge
    val small: TextStyle get() = NbTypography.bodySmall
    val rowTitle: TextStyle get() = NbTypography.titleSmall
    val chip: TextStyle get() = NbTypography.labelMedium
    val sheetTitle: TextStyle get() = NbTypography.headlineSmall
}
