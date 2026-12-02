package com.microchallenge.app.ui.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.microchallenge.app.resources.Res
import com.microchallenge.app.resources.inter_bold
import com.microchallenge.app.resources.inter_medium
import com.microchallenge.app.resources.inter_regular
import com.microchallenge.app.resources.inter_semibold
import com.microchallenge.app.resources.outfit_black
import com.microchallenge.app.resources.outfit_bold
import com.microchallenge.app.resources.outfit_extrabold
import com.microchallenge.app.resources.outfit_medium
import com.microchallenge.app.resources.outfit_semibold
import org.jetbrains.compose.resources.Font

/** The two bundled font families, loaded once by [MicroMindTheme][com.microchallenge.app.ui.MicroMindTheme]. */
class AppFontFamilies(val display: FontFamily, val body: FontFamily)

val LocalAppFonts = staticCompositionLocalOf { AppFontFamilies(FontFamily.Default, FontFamily.Default) }

/** Bundled OFL fonts (see docs/CREDITS.md). Outfit for headings and numbers, Inter for body text. */
object AppFonts {
    val display: FontFamily
        @Composable @ReadOnlyComposable get() = LocalAppFonts.current.display
    val body: FontFamily
        @Composable @ReadOnlyComposable get() = LocalAppFonts.current.body
}

/** Loads the fonts from composeResources/font (Compose Multiplatform resources, every platform). */
@Composable
fun rememberAppFontFamilies(): AppFontFamilies {
    val display = FontFamily(
        Font(Res.font.outfit_medium, FontWeight.Medium),
        Font(Res.font.outfit_semibold, FontWeight.SemiBold),
        Font(Res.font.outfit_bold, FontWeight.Bold),
        Font(Res.font.outfit_extrabold, FontWeight.ExtraBold),
        Font(Res.font.outfit_black, FontWeight.Black),
    )
    val body = FontFamily(
        Font(Res.font.inter_regular, FontWeight.Normal),
        Font(Res.font.inter_medium, FontWeight.Medium),
        Font(Res.font.inter_semibold, FontWeight.SemiBold),
        Font(Res.font.inter_bold, FontWeight.Bold),
    )
    return remember(display, body) { AppFontFamilies(display, body) }
}
