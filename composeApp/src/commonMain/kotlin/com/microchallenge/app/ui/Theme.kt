package com.microchallenge.app.ui

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.microchallenge.app.ui.design.AppFontFamilies
import com.microchallenge.app.ui.design.LocalAppFonts
import com.microchallenge.app.ui.design.rememberAppFontFamilies
import com.microchallenge.app.ui.design.LocalReduceMotion
import com.microchallenge.app.ui.design.Palette

/**
 * Arcade look for a teen/adult audience: always-dark deep indigo with skill
 * gradients and warm reward colors. No dynamic color, so the brand stays consistent.
 * Tokens live in [com.microchallenge.app.ui.design].
 */
private val Arcade = darkColorScheme(
    primary = Palette.Primary,
    onPrimary = Color.White,
    primaryContainer = Palette.Surface3,
    onPrimaryContainer = Palette.Text,
    secondary = Palette.Accent,
    onSecondary = Color(0xFF00262D),
    tertiary = Palette.Xp,
    onTertiary = Color(0xFF2A1C00),
    background = Palette.Night,
    onBackground = Palette.Text,
    surface = Palette.Surface1,
    onSurface = Palette.Text,
    surfaceVariant = Palette.Surface2,
    onSurfaceVariant = Palette.TextDim,
    surfaceContainer = Palette.Surface1,
    surfaceContainerHigh = Palette.Surface2,
    surfaceContainerHighest = Palette.Surface3,
    outline = Palette.Outline,
    outlineVariant = Palette.Outline,
    error = Palette.Wrong,
    onError = Color(0xFF2D0000),
)

private fun display(family: FontFamily, size: Int, weight: FontWeight, line: Int = (size * 1.15f).toInt(), spacing: Float = 0f) =
    TextStyle(fontFamily = family, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp,
        letterSpacing = spacing.sp)

private fun body(family: FontFamily, size: Int, weight: FontWeight, line: Int = (size * 1.45f).toInt(), spacing: Float = 0f) =
    TextStyle(fontFamily = family, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp,
        letterSpacing = spacing.sp)

private fun arcadeType(fonts: AppFontFamilies) = Typography(
    displayLarge = display(fonts.display, 64, FontWeight.Black),
    displayMedium = display(fonts.display, 48, FontWeight.Black),
    displaySmall = display(fonts.display, 36, FontWeight.ExtraBold),
    headlineLarge = display(fonts.display, 32, FontWeight.ExtraBold),
    headlineMedium = display(fonts.display, 28, FontWeight.ExtraBold),
    headlineSmall = display(fonts.display, 24, FontWeight.Bold),
    titleLarge = display(fonts.display, 22, FontWeight.Bold),
    titleMedium = display(fonts.display, 18, FontWeight.SemiBold),
    titleSmall = display(fonts.display, 15, FontWeight.SemiBold),
    bodyLarge = body(fonts.body, 16, FontWeight.Normal),
    bodyMedium = body(fonts.body, 14, FontWeight.Normal),
    bodySmall = body(fonts.body, 12, FontWeight.Normal),
    labelLarge = body(fonts.body, 14, FontWeight.SemiBold, spacing = 0.2f),
    labelMedium = body(fonts.body, 12, FontWeight.SemiBold, spacing = 0.4f),
    labelSmall = body(fonts.body, 11, FontWeight.Medium, spacing = 0.6f),
)

@Composable
fun MicroMindTheme(reduceMotion: Boolean = false, content: @Composable () -> Unit) {
    val fonts = rememberAppFontFamilies()
    val typography = remember(fonts) { arcadeType(fonts) }
    MaterialTheme(colorScheme = Arcade, typography = typography) {
        // Text with no colour of its own takes LocalContentColor, which is black unless a
        // Surface sets it. No screen sits in a Surface, so set the light text colour here:
        // every Text on the dark theme (instructions, prompts, labels) stays readable.
        CompositionLocalProvider(
            LocalContentColor provides Palette.Text,
            LocalReduceMotion provides reduceMotion,
            LocalAppFonts provides fonts,
            content = content,
        )
    }
}
