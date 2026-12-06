package com.kokouliss.listanything.feature.lists

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kokouliss.listanything.core.ui.theme.agedWash
import ds.tokens.DsSpace
import kotlin.random.Random

/** The most specks of dust on the oldest item. */
private const val MAX_SPECKS = 7

/** The corner starts to curl once an item is this far on its way to its oldest. */
private const val CURL_FROM = 0.3f
private val MaxCurl = 16.dp

/**
 * An open item that has waited, at [wear] from 0 (new) to 1 (as old as it gets): its strip of paper
 * yellows, gathers dust and curls at the corner. Still, so it needs nothing for reduced motion, and
 * drawn under the row, so the writing on it keeps its colour. [seed] scatters the dust its own way
 * for each item.
 */
// shortcut: decoration made of a wash, dots and one fold. Swap in drawn textures if the owner wants more.
internal fun Modifier.aged(wear: Float, seed: Int, colors: ColorScheme): Modifier {
    if (wear <= 0f) return this
    val wash = colors.agedWash(wear)
    val dust = colors.secondary.copy(alpha = 0.45f)
    val under = colors.secondary.copy(alpha = 0.25f)
    val flap = colors.surfaceBright
    val crease = colors.outline.copy(alpha = 0.6f)
    return drawBehind {
        drawRect(wash)
        val specks = Random(seed)
        repeat((MAX_SPECKS * wear).toInt()) {
            val center = Offset(specks.nextFloat() * size.width, specks.nextFloat() * size.height)
            drawCircle(dust, radius = (0.6f + specks.nextFloat()).dp.toPx(), center = center)
        }
        val curl = ((wear - CURL_FROM) / (1 - CURL_FROM)).coerceIn(0f, 1f) * MaxCurl.toPx()
        if (curl > 0f) {
            // The top corner at the end of the row, folded down onto the page.
            val corner = if (layoutDirection == LayoutDirection.Ltr) size.width else 0f
            val inward = if (layoutDirection == LayoutDirection.Ltr) -curl else curl
            val gap = Path().apply {
                moveTo(corner + inward, 0f)
                lineTo(corner, 0f)
                lineTo(corner, curl)
                close()
            }
            val fold = Path().apply {
                moveTo(corner + inward, 0f)
                lineTo(corner + inward, curl)
                lineTo(corner, curl)
                close()
            }
            drawPath(gap, under)
            drawPath(fold, flap)
            drawPath(fold, crease, style = Stroke(DsSpace.borderWidth1.toPx()))
        }
    }
}
