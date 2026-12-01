package com.kokouliss.listanything.feature.lists

import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.NotFoundException
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.ReaderException
import com.google.zxing.Result
import com.google.zxing.ResultPoint
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.multi.GenericMultipleBarcodeReader
import com.google.zxing.multi.MultipleBarcodeReader
import com.google.zxing.multi.qrcode.QRCodeMultiReader
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.ByteMatrix
import com.google.zxing.qrcode.encoder.Encoder
import com.kokouliss.listanything.core.domain.model.ListItem
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * A list on paper: a narrow strip with a box per item, a code at the top that names the list and
 * the item of every row, and a small code at the bottom. A photo of the strip is read back by
 * finding both codes, which says where every box is, and looking for ink in each box.
 *
 * Everything here is measured in PostScript points from the strip's top left corner. A printed
 * strip is read by these numbers, so a change to any of them needs a new [PREFIX].
 */
internal object PaperStrip {
    const val WIDTH = 180f
    const val MARGIN = 14f
    const val CODE_TOP = 48f
    const val CODE_SIZE = 84f
    const val ROWS_TOP = 142f
    const val ROW_HEIGHT = 24f
    const val BOX = 12f
    const val END_GAP = 8f
    const val END_SIZE = 30f

    /** A full strip is as long as an A4 page allows. */
    const val MAX_ROWS = 25

    private const val PREFIX = "LAP1"
    const val END_TEXT = "LAPE"
    private const val MIN_TOKEN = 3

    fun boxTop(row: Int): Float = ROWS_TOP + row * ROW_HEIGHT + (ROW_HEIGHT - BOX) / 2
    fun endTop(rows: Int): Float = ROWS_TOP + rows * ROW_HEIGHT + END_GAP
    fun height(rows: Int): Float = endTop(rows) + END_SIZE + MARGIN

    fun code(text: String): ByteMatrix = Encoder.encode(text, ErrorCorrectionLevel.M).matrix

    /**
     * What the top code says: the list, and for every row the first letters of its item's id, or
     * dashes for a heading. Short on purpose, because a code with less in it has bigger squares
     * and reads from further away.
     */
    fun payload(listId: String, rows: List<ListItem>, allItems: List<ListItem>): String {
        val ids = allItems.map { it.id }
        val length = (MIN_TOKEN..ids.maxOf { it.length }).first { n -> ids.distinctBy { it.take(n) }.size == ids.size }
        return "$PREFIX:$listId:$length:" + rows.joinToString("") { if (it.isHeader) "-".repeat(length) else it.id.take(length).padEnd(length) }
    }

    /** The list and the row tokens of a top code, a null token for a heading. Null for any other text. */
    fun parse(text: String): Pair<String, List<String?>>? {
        val parts = text.split(":")
        if (parts.size != 4 || parts[0] != PREFIX) return null
        val length = parts[2].toIntOrNull()?.takeIf { it > 0 } ?: return null
        if (parts[3].isEmpty() || parts[3].length % length != 0) return null
        return parts[1] to parts[3].chunked(length).map { token -> token.trim().takeUnless { it.all { c -> c == '-' } } }
    }
}

/** The rows of the list that go on paper: what is still open, under its headings, [PaperStrip.MAX_ROWS] to a strip. */
internal fun stripRows(items: List<ListItem>): List<List<ListItem>> {
    val open = items.filterIndexed { index, item ->
        // A heading goes along only when something under it is still open.
        if (item.isHeader) items.drop(index + 1).takeWhile { !it.isHeader }.any { !it.isChecked } else !item.isChecked
    }
    val strips = mutableListOf<MutableList<ListItem>>()
    open.forEach { item ->
        if (strips.isEmpty() || strips.last().size == PaperStrip.MAX_ROWS) {
            // A heading never ends a strip: it moves to the next one with its items.
            val heading = strips.lastOrNull()?.takeIf { it.last().isHeader }?.removeAt(PaperStrip.MAX_ROWS - 1)
            strips += listOfNotNull(heading).toMutableList()
        }
        strips.last() += item
    }
    return strips
}

/** One strip found in a photo: its list, and for each box its row token and whether there is ink in it. */
internal data class StripRead(val listId: String, val boxes: List<Pair<String, Boolean>>)

/**
 * The items of the scanned strips that can still be ticked, each with what the paper says. An
 * item that was checked or deleted since printing is left out, and so is a row whose letters
 * fit two items by now.
 */
internal fun List<StripRead>.openItems(listId: String, items: List<ListItem>): List<Pair<ListItem, Boolean>> =
    filter { it.listId == listId }.flatMap { it.boxes }.mapNotNull { (token, ticked) ->
        items.singleOrNull { !it.isHeader && it.id.startsWith(token) }?.takeUnless { it.isChecked }?.let { it to ticked }
    }.distinctBy { it.first.id }

/**
 * Reads every strip in a photo. [dark] holds one byte per pixel, row by row, low where the photo
 * is dark in any colour, so that blue and red pens count like black ones.
 */
internal fun readStrips(width: Int, height: Int, dark: ByteArray): List<StripRead> {
    val source = PlanarYUVLuminanceSource(dark, width, height, 0, 0, width, height, false)
    val codes = findCodes(BinaryBitmap(HybridBinarizer(source)))
    val ends = codes.filter { it.text == PaperStrip.END_TEXT }
    val endSide = PaperStrip.code(PaperStrip.END_TEXT).width
    return codes.mapNotNull { top ->
        val (listId, tokens) = PaperStrip.parse(top.text) ?: return@mapNotNull null
        val side = PaperStrip.code(top.text).width
        val topAt = codePoints(PaperStrip.MARGIN, PaperStrip.CODE_TOP, PaperStrip.CODE_SIZE, side)
        val endAt = codePoints(PaperStrip.MARGIN, PaperStrip.endTop(tokens.size), PaperStrip.END_SIZE, endSide)
        // Where things are, going by the top code alone: close enough to find the bottom code, not to read boxes.
        val (bottomLeft, topLeft, topRight) = top.resultPoints
        fun guess(spot: Point): Point {
            val across = (spot.x - topAt[1].x) / (topAt[2].x - topAt[1].x)
            val down = (spot.y - topAt[1].y) / (topAt[0].y - topAt[1].y)
            return Point(
                topLeft.x + across * (topRight.x - topLeft.x) + down * (bottomLeft.x - topLeft.x),
                topLeft.y + across * (topRight.y - topLeft.y) + down * (bottomLeft.y - topLeft.y),
            )
        }
        val endGuess = guess(endAt[1])
        val reach = hypot(endGuess.x - topLeft.x, endGuess.y - topLeft.y) * MAX_DRIFT
        fun Result.isNear() = hypot(resultPoints[1].x - endGuess.x, resultPoints[1].y - endGuess.y) < reach
        // The nearest bottom code found is this strip's. When none was, the photo is read again just around the guess.
        val end = ends.filter { it.isNear() }.minByOrNull { hypot(it.resultPoints[1].x - endGuess.x, it.resultPoints[1].y - endGuess.y) }
            ?: findEndAround(source, guess(Point(PaperStrip.MARGIN + PaperStrip.END_SIZE / 2, PaperStrip.endTop(tokens.size) + PaperStrip.END_SIZE / 2)), reach)
                ?.takeIf { it.isNear() }
            ?: return@mapNotNull null
        val projection = Projection.fit(
            (topAt zip top.resultPoints.map { Point(it.x, it.y) }) + (endAt zip end.resultPoints.map { Point(it.x, it.y) }),
        ) ?: return@mapNotNull null
        val ticks = tokens.mapIndexedNotNull { row, token ->
            token?.let { it to isTicked(dark, width, height, projection, PaperStrip.MARGIN, PaperStrip.boxTop(row)) }
        }
        // Boxes that are not where they should be mean the photo was read wrongly: better nothing than guesses.
        if (ticks.count { it.second == null } * 2 > ticks.size) return@mapNotNull null
        StripRead(listId, ticks.map { it.first to (it.second == true) })
    }
}

/**
 * Every code in the photo. Two readers, because each misses codes the other finds: one looks for
 * all the corner squares at once, the other finds one code and looks again around it.
 */
private fun findCodes(image: BinaryBitmap): List<Result> {
    val hints = mapOf(DecodeHintType.TRY_HARDER to true)
    fun MultipleBarcodeReader.all() = try {
        decodeMultiple(image, hints).toList()
    } catch (e: NotFoundException) {
        emptyList()
    }
    val found = QRCodeMultiReader().all() + GenericMultipleBarcodeReader(QRCodeReader()).all()
    // The same code found twice has the same words and nearly the same corners.
    return found.filter { it.resultPoints.size >= 3 }.distinctBy { "${it.text}@${(it.resultPoints[1].x / 50).roundToInt()},${(it.resultPoints[1].y / 50).roundToInt()}" }
}

/** Reads the bottom code in a square of the photo around [middle], or null. */
private fun findEndAround(source: PlanarYUVLuminanceSource, middle: Point, reach: Float): Result? {
    val left = (middle.x - reach).roundToInt().coerceIn(0, source.width - 1)
    val top = (middle.y - reach).roundToInt().coerceIn(0, source.height - 1)
    val right = (middle.x + reach).roundToInt().coerceIn(left + 1, source.width)
    val bottom = (middle.y + reach).roundToInt().coerceIn(top + 1, source.height)
    val found = try {
        QRCodeReader().decode(BinaryBitmap(HybridBinarizer(source.crop(left, top, right - left, bottom - top))), mapOf(DecodeHintType.TRY_HARDER to true))
    } catch (e: ReaderException) {
        return null
    }
    if (found.text != PaperStrip.END_TEXT || found.resultPoints.size < 3) return null
    // The points come back in the square's own spots; the rest of the reading uses the photo's.
    return Result(found.text, found.rawBytes, found.resultPoints.map { ResultPoint(it.x + left, it.y + top) }.toTypedArray(), found.barcodeFormat)
}

internal data class Point(val x: Float, val y: Float)

/**
 * The spots of a code that a reader reports, in its order: the middles of the bottom left, top
 * left and top right corner squares, then the small square near the bottom right corner, which
 * only codes bigger than the smallest have.
 */
private fun codePoints(left: Float, top: Float, size: Float, side: Int): List<Point> {
    val module = size / side
    fun at(column: Float, row: Float) = Point(left + column * module, top + row * module)
    return listOfNotNull(
        at(CORNER, side - CORNER),
        at(CORNER, CORNER),
        at(side - CORNER, CORNER),
        at(side - SMALL_SQUARE, side - SMALL_SQUARE).takeIf { side > SMALLEST_CODE },
    )
}

/** Turns a spot on the strip into a spot in the photo, however the phone was tilted or turned. */
internal class Projection private constructor(private val h: DoubleArray) {
    fun x(x: Float, y: Float): Double = SCALE * (h[0] * x / SCALE + h[1] * y / SCALE + h[2]) / (h[6] * x / SCALE + h[7] * y / SCALE + 1)
    fun y(x: Float, y: Float): Double = SCALE * (h[3] * x / SCALE + h[4] * y / SCALE + h[5]) / (h[6] * x / SCALE + h[7] * y / SCALE + 1)

    companion object {
        // Keeps the numbers of the sums near one, where they stay exact.
        private const val SCALE = 1000.0

        /**
         * The projection that fits all [pairs] of strip and photo spots best. All of them count, so
         * one spot found a little off bends the result less than it would with four spots only.
         */
        fun fit(pairs: List<Pair<Point, Point>>): Projection? {
            if (pairs.size < 4) return null
            val sums = Array(8) { DoubleArray(9) }
            pairs.forEach { (from, to) ->
                val x = from.x / SCALE
                val y = from.y / SCALE
                val u = to.x / SCALE
                val v = to.y / SCALE
                listOf(
                    doubleArrayOf(x, y, 1.0, 0.0, 0.0, 0.0, -u * x, -u * y, u),
                    doubleArrayOf(0.0, 0.0, 0.0, x, y, 1.0, -v * x, -v * y, v),
                ).forEach { row -> for (i in 0 until 8) for (j in 0..8) sums[i][j] += row[i] * row[j] }
            }
            for (column in 0 until 8) {
                val pivot = (column until 8).maxBy { abs(sums[it][column]) }
                if (abs(sums[pivot][column]) < 1e-12) return null
                sums[column] = sums[pivot].also { sums[pivot] = sums[column] }
                for (row in 0 until 8) {
                    if (row == column) continue
                    val factor = sums[row][column] / sums[column][column]
                    for (j in column..8) sums[row][j] -= factor * sums[column][j]
                }
            }
            return Projection(DoubleArray(8) { sums[it][8] / sums[it][it] })
        }
    }
}

/**
 * Whether the box at [left], [top] on the strip has ink in it, or null when no box is there. The
 * projection may be a little off, so the box outline is looked for near where it should be first.
 */
private fun isTicked(dark: ByteArray, width: Int, height: Int, projection: Projection, left: Float, top: Float): Boolean? {
    val box = (PaperStrip.BOX / STEP).roundToInt()
    val size = box + 2 * AROUND
    val patch = IntArray(size * size) { i ->
        val x = left + (i % size - AROUND + 0.5f) * STEP
        val y = top + (i / size - AROUND + 0.5f) * STEP
        val px = projection.x(x, y).roundToInt()
        val py = projection.y(x, y).roundToInt()
        if (px !in 0 until width || py !in 0 until height) return null
        dark[py * width + px].toInt() and 0xFF
    }
    val sorted = patch.sorted()
    val paper = sorted[sorted.size * 9 / 10]
    val ink = sorted[sorted.size / 50]
    if (paper - ink < MIN_CONTRAST) return null
    val limit = paper - (paper - ink) * 3 / 10
    fun isDark(column: Int, row: Int) = patch[row * size + column] < limit
    fun outline(dx: Int, dy: Int) = (0 until box).count { isDark(dx + it, dy) } + (0 until box).count { isDark(dx + it, dy + box - 1) } +
        (0 until box).count { isDark(dx, dy + it) } + (0 until box).count { isDark(dx + box - 1, dy + it) }
    val shifts = (AROUND - SEARCH..AROUND + SEARCH).flatMap { dy -> (AROUND - SEARCH..AROUND + SEARCH).map { dx -> dx to dy } }
    val (dx, dy) = shifts.maxBy { (dx, dy) -> outline(dx, dy) * 100 - abs(dx - AROUND) - abs(dy - AROUND) }
    if (outline(dx, dy) < box * 4 * 6 / 10) return null
    val inside = (INSET until box - INSET).sumOf { row -> (INSET until box - INSET).count { isDark(dx + it, dy + row) } }
    return inside * INK_SHARE >= (box - 2 * INSET) * (box - 2 * INSET)
}

// The middle of a corner square is three and a half squares in from the code's edge; the small square's is six and a half.
private const val CORNER = 3.5f
private const val SMALL_SQUARE = 6.5f
private const val SMALLEST_CODE = 21

/** How far from the guess the bottom code may be, as a share of the way there. */
private const val MAX_DRIFT = 0.35f

/** A box is looked at in a grid this fine, in points. The numbers below count squares of that grid. */
private const val STEP = 0.5f
private const val AROUND = 10
private const val SEARCH = 8

/** The outline and what bleeds from it are left out of the inside of a box. */
private const val INSET = 5

/** Paper and print must differ by this much of 255, or nothing was printed there. */
private const val MIN_CONTRAST = 40

/** A tick covers at least one part in this many of the inside of its box. A pen line through it covers about five times that. */
private const val INK_SHARE = 25
