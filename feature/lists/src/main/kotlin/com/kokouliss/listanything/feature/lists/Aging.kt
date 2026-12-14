package com.kokouliss.listanything.feature.lists

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.lerp
import com.kokouliss.listanything.core.ui.theme.Motion
import com.kokouliss.listanything.core.ui.theme.agedWash
import ds.tokens.DsSpace
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/** How far apart the humps of the dust along the foot of an item lie. */
private val Hump = DsSpace.space8

/** The most specks in the air over the oldest item. */
internal const val MAX_MOTES = 6

/** A cobweb grows in the corner once an item is this far on its way to its oldest. */
private const val WEB_FROM = 0.5f

/** The threads of the web from the corner, each as a share of its reach: uneven, as a spider leaves them. */
private val WebSpokes = floatArrayOf(1f, 0.8f, 0.95f, 0.75f, 0.9f)
private val WebRings = floatArrayOf(0.4f, 0.7f, 1f)

/** The grain of the dust: as fine as a ruled line. */
private val Grain = DsSpace.borderWidth1

private const val TURN = 2 * PI.toFloat()

/** How many specks hang in the air over an item at [wear]: one from the first aged day, more as it waits. */
internal fun motesFor(wear: Float): Int = if (wear <= 0f) 0 else (1 + (MAX_MOTES * wear).toInt()).coerceAtMost(MAX_MOTES)

/**
 * One speck of dust in the air over an old item. It falls from the top of the row to its foot
 * [falls] times in one [Motion.DUST_LOOP] and sways [sways] times on the way: whole numbers, so
 * the loop has no seam.
 */
internal class Mote(random: Random) {
    /** Where across the row it falls, from 0 to 1. */
    val across = random.nextFloat()
    private val falls = 1 + random.nextInt(2)
    private val sways = 2 + random.nextInt(3)
    private val fallStart = random.nextFloat()
    private val swayStart = random.nextFloat()

    /** Its size, as a share of the biggest. */
    val size = 0.5f + 0.5f * random.nextFloat()

    /** How far down the row it is, from 0 (top) to 1 (foot), once [turn] (0 to 1) of the loop has gone by. */
    fun fall(turn: Float): Float = (falls * turn + fallStart).mod(1f)

    /** How far to the side of its line it is, from -1 to 1. */
    fun sway(turn: Float): Float = sin(TURN * (sways * turn + swayStart))

    /** How clearly it shows, from 0 to 1: it comes out of the air at the top and is gone as it lands. */
    fun glow(turn: Float): Float = sin(TURN / 2 * fall(turn))
}

/**
 * An open item that has waited, at [wear] from 0 (new) to 1 (as old as it gets): its strip of paper
 * yellows, dust and lint pile up along its foot, a few specks drift down through the air above it,
 * and a cobweb grows in its top corner. Drawn under the row, so the writing on it keeps its colour.
 * [seed] scatters the dust its own way for each item.
 *
 * Only the specks in the air move, by [dustMillis]: read while drawing, so a frame redraws the row
 * and composes nothing. Without it, for a phone with animations off, none hang in the air: a
 * speck that stands still beside a word reads as a stray dot.
 */
internal fun Modifier.aged(wear: Float, seed: Int, colors: ColorScheme, dustMillis: (() -> Long)? = null): Modifier {
    if (wear <= 0f) return this
    val wash = colors.agedWash(wear)
    val dust = colors.outline
    return drawWithCache {
        val ltr = layoutDirection == LayoutDirection.Ltr
        // Dust lies in humps along the foot of the strip: thin tufts with bare paper between them
        // at first, one deep layer in the end. Each kind of dust has its own source of chance, so
        // one more day adds to it and scatters none of it anew.
        val humps = Random(seed).let { random ->
            val tall = lerp(DsSpace.space2, DsSpace.space8, wear).toPx()
            val bare = 4f - 3.4f * wear
            FloatArray((size.width / Hump.toPx()).toInt() + 2) { tall * random.nextFloat().pow(bare) }
        }
        val stride = size.width / (humps.size - 1)
        fun depthAt(x: Float): Float {
            val at = (x / stride).coerceIn(0f, humps.size - 1.001f)
            val left = at.toInt()
            return humps[left] + (humps[left + 1] - humps[left]) * (at - left)
        }
        // The same layer three times, each lower and on top of the last, so it thins out toward its top.
        fun layer(share: Float) = Path().apply {
            moveTo(0f, size.height)
            lineTo(0f, size.height - humps[0] * share)
            for (index in 1 until humps.size - 1) {
                quadraticTo(
                    index * stride,
                    size.height - humps[index] * share,
                    (index + 0.5f) * stride,
                    size.height - (humps[index] + humps[index + 1]) / 2 * share,
                )
            }
            lineTo(size.width, size.height - humps.last() * share)
            lineTo(size.width, size.height)
            close()
        }
        val pile = listOf(layer(1f), layer(0.7f), layer(0.4f))
        // Hairs of lint lie curled in it, which is what tells dust from dirt.
        val lint = Random(seed + 1).let { random ->
            Path().apply {
                repeat((size.width / Hump.toPx() * wear).toInt()) {
                    val x = random.nextFloat() * size.width
                    val y = size.height - depthAt(x) * random.nextFloat()
                    // Lying low to either side, never down through the foot of the row.
                    val lean = TURN / 8 * random.nextFloat()
                    val angle = if (random.nextBoolean()) -lean else lean - TURN / 2
                    val length = lerp(DsSpace.space2, DsSpace.space8, random.nextFloat()).toPx()
                    val bend = (random.nextFloat() - 0.5f) * DsSpace.space6.toPx()
                    val endX = x + cos(angle) * length
                    val endY = y + sin(angle) * length
                    moveTo(x, y)
                    quadraticTo(
                        (x + endX) / 2 - sin(angle) * bend,
                        ((y + endY) / 2 + cos(angle) * bend).coerceAtMost(size.height),
                        endX,
                        endY,
                    )
                }
            }
        }
        // Grains in the layer, and a few that have only just come down above it.
        val grains = Random(seed + 2).let { random ->
            List((size.width / Hump.toPx() * 2 * wear).toInt()) {
                val x = random.nextFloat() * size.width
                Offset(x, size.height - random.nextFloat().pow(2) * (depthAt(x) + DsSpace.space12.toPx()))
            }
        }
        val grown = (wear - WEB_FROM) / (1 - WEB_FROM)
        val web = if (grown <= 0f) null else Path().apply {
            // In the top corner at the end of the row.
            val corner = Offset(if (ltr) size.width else 0f, 0f)
            val reach = lerp(DsSpace.space16, DsSpace.space24 + DsSpace.space4, grown).toPx()
            val ends = WebSpokes.mapIndexed { index, share ->
                val angle = TURN / 4 * index / WebSpokes.lastIndex
                corner + Offset((if (ltr) -1 else 1) * cos(angle), sin(angle)) * (reach * share)
            }
            ends.forEach {
                moveTo(corner.x, corner.y)
                lineTo(it.x, it.y)
            }
            // Between the threads the rounds hang slack, toward the corner.
            WebRings.forEach { ring ->
                ends.zipWithNext { a, b ->
                    val from = corner + (a - corner) * ring
                    val to = corner + (b - corner) * ring
                    val slack = corner + ((from + to) / 2f - corner) * 0.82f
                    moveTo(from.x, from.y)
                    quadraticTo(slack.x, slack.y, to.x, to.y)
                }
            }
        }
        val motes = Random(seed + 3).let { random -> List(if (dustMillis == null) 0 else motesFor(wear)) { Mote(random) } }
        // As far as a speck strays from its line: it never drifts through the box to tick, where it would look like a mark.
        val stray = DsSpace.space12.toPx()
        val clear = PageMargin.toPx() + stray
        val hair = Stroke(Grain.toPx() / 2, cap = StrokeCap.Round)
        onDrawBehind {
            drawRect(wash)
            pile.forEach { drawPath(it, dust, alpha = 0.11f) }
            drawPath(lint, dust, alpha = 0.45f, style = hair)
            drawPoints(grains, PointMode.Points, dust, Grain.toPx(), StrokeCap.Round, alpha = 0.4f)
            web?.let { drawPath(it, dust, alpha = 0.55f, style = hair) }
            val turn = (dustMillis?.invoke() ?: 0L).mod(Motion.DUST_LOOP) / Motion.DUST_LOOP.toFloat()
            motes.forEach { mote ->
                val fall = mote.fall(turn)
                val line = clear + mote.across * (size.width - clear)
                val center = Offset(
                    // It leans a little to one side as it falls, and wanders about that line.
                    (if (ltr) line else size.width - line) + (fall - 0.5f) * stray * 4 / 3 + mote.sway(turn) * stray / 3,
                    fall * size.height,
                )
                val glow = mote.glow(turn)
                // A soft edge round a small heart, so it reads as a speck in the light, not a dot of ink.
                drawCircle(dust, mote.size * Grain.toPx() * 3.5f, center, alpha = 0.07f * glow)
                drawCircle(dust, mote.size * Grain.toPx() * 2.4f, center, alpha = 0.12f * glow)
                drawCircle(dust, mote.size * Grain.toPx() * 1.4f, center, alpha = 0.5f * glow)
            }
        }
    }
}
