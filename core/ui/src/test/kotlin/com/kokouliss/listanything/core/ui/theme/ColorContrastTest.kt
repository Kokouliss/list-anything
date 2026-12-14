package com.kokouliss.listanything.core.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.kokouliss.listanything.core.ui.PaperTone
import kotlin.test.assertTrue
import org.junit.Test

/** The palette is chosen by hand, so this keeps a later change of one colour readable. */
class ColorContrastTest {

    /** The WCAG contrast ratio, from 1 (the same colour) to 21 (black on white). */
    private fun contrast(a: Color, b: Color): Float {
        val (light, dark) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (light + 0.05f) / (dark + 0.05f)
    }

    @Test
    fun textAndIconsKeepAtLeast4_5to1() {
        for (colors in PaperTone.entries.map(::lightColors) + DarkColors) {
            val pairs = with(colors) {
                listOf(
                    onPrimary to primary,
                    onPrimaryContainer to primaryContainer,
                    onSecondaryContainer to secondaryContainer,
                    onTertiaryContainer to tertiaryContainer,
                    onErrorContainer to errorContainer,
                    inverseOnSurface to inverseSurface,
                    onSurface to surface,
                    onSurface to surfaceContainerLow,
                    onSurface to surfaceContainerHighest,
                    onSurface to surfaceBright,
                    onSurfaceVariant to surfaceBright,
                    primary to surfaceBright,
                    onSurfaceVariant to surface,
                    onSurfaceVariant to surfaceContainerLow,
                    onSurfaceVariant to surfaceContainerHighest,
                    primary to surface,
                    primary to surfaceContainerLow,
                    error to surface,
                )
            }
            pairs.forEach { (text, paper) ->
                assertTrue(contrast(text, paper) >= 4.5f, "$text on $paper is ${contrast(text, paper)}")
            }
        }
    }

    @Test
    fun outlinesAndBubblesKeepAtLeast3to1() {
        for (colors in PaperTone.entries.map(::lightColors) + DarkColors) {
            assertTrue(contrast(colors.outline, colors.surface) >= 3f)
            // Chip borders take the outline, and chips sit on white cards and sheets as well as on paper.
            assertTrue(contrast(colors.outline, colors.surfaceContainerLow) >= 3f)
            // The margin line of a list on paper. It is drawn faint on purpose (marginLineColor).
            assertTrue(contrast(colors.tertiary, colors.surface) >= 3f)
        }
        LightBubbles.forEach { (fill, _) -> assertTrue(contrast(fill, LightColors.background) >= 3f, "$fill") }
        DarkBubbles.forEach { (fill, _) -> assertTrue(contrast(fill, DarkColors.background) >= 3f, "$fill") }
    }

    @Test
    fun writingOnAColouredOrPicturedListKeepsAtLeast4_5to1() {
        for (colors in listOf(LightColors, DarkColors)) {
            // Every colour a list can take, and the paper over the darkest and the lightest picture.
            val pages = ChatColors.map { colors.listPaper(it) } +
                listOf(Color.Black, Color.White).map { picture -> mix(colors.pictureVeil().copy(alpha = 1f), picture, colors.pictureVeil().alpha) }
            pages.forEach { page ->
                // Overdue dates are red; an item with a date never ages, so red is not checked on aged paper.
                listOf(colors.onSurface, colors.onSurfaceVariant, colors.primary, colors.error).forEach { text ->
                    assertTrue(contrast(text, page) >= 4.5f, "$text on $page is ${contrast(text, page)}")
                }
                val oldest = colors.agedWash(1f).let { mix(it.copy(alpha = 1f), page, it.alpha) }
                listOf(colors.onSurface, colors.onSurfaceVariant, colors.primary).forEach { text ->
                    assertTrue(contrast(text, oldest) >= 4.5f, "$text on aged $oldest is ${contrast(text, oldest)}")
                }
            }
        }
    }

    @Test
    fun bubbleTextKeepsAtLeast4_5to1() {
        (LightBubbles + DarkBubbles).forEach { (fill, text) ->
            assertTrue(contrast(text, fill) >= 4.5f, "$text on $fill is ${contrast(text, fill)}")
        }
    }
}
