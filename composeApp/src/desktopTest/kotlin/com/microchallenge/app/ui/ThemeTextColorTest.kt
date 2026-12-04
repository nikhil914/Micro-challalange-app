package com.microchallenge.app.ui

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import com.microchallenge.app.ui.design.Palette
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Guards against text turning invisible on the dark theme. Text with no colour of its own
 * takes LocalContentColor, which is black by default, so the theme must set it.
 */
@OptIn(ExperimentalTestApi::class)
class ThemeTextColorTest {
    @Test fun plainTextIsLightInsideTheTheme() = runComposeUiTest {
        var content = Color.Unspecified
        var background = Color.Unspecified
        setContent {
            MicroMindTheme {
                content = LocalContentColor.current
                background = MaterialTheme.colorScheme.background
            }
        }
        waitForIdle()
        assertEquals(Palette.Text, content)
        assertTrue(content.luminance() > 0.8f, "default text colour must be light")
        assertTrue(contrast(content, background) >= 7f, "default text must stand out on the background")
    }

    @Test fun everyTextTokenIsReadableOnEverySurface() {
        val texts = listOf(Palette.Text, Palette.TextDim, Palette.TextFaint)
        val surfaces = listOf(Palette.Night, Palette.Surface1, Palette.Surface2, Palette.Surface3)
        for (t in texts) for (s in surfaces) {
            // WCAG AA for large text and UI labels.
            assertTrue(contrast(t, s) >= 3f, "text $t on $s has contrast ${contrast(t, s)}")
        }
    }

    private fun contrast(a: Color, b: Color): Float {
        val la = a.luminance() + 0.05f
        val lb = b.luminance() + 0.05f
        return maxOf(la, lb) / minOf(la, lb)
    }
}
