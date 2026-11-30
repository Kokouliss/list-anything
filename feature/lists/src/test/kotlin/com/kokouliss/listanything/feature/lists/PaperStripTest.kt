package com.kokouliss.listanything.feature.lists

import com.google.common.truth.Truth.assertThat
import com.kokouliss.listanything.core.domain.model.ListItem
import java.util.Random
import kotlin.math.floor
import kotlin.math.hypot
import org.junit.Test

class PaperStripTest {

    private fun item(number: Int, checked: Boolean = false, header: Boolean = false) = ListItem(
        // Twenty letters and digits, like the ids the database gives.
        id = "${'A' + number % 26}${'a' + number / 26}${number}xK7pQ2mVw9ZtLs4RbYc".take(20),
        text = "Item $number",
        isChecked = checked,
        checkedByName = null,
        createdByName = "Panos",
        thumbnail = null,
        location = null,
        createdAtMillis = number.toLong(),
        isHeader = header,
    )

    @Test
    fun `the code names the list and every row, and a heading has no item`() {
        val rows = listOf(item(1, header = true), item(2), item(3))

        val (listId, tokens) = PaperStrip.parse(PaperStrip.payload("list1", rows, rows))!!

        assertThat(listId).isEqualTo("list1")
        assertThat(tokens).containsExactly(null, "Ca2", "Da3").inOrder()
        assertThat(PaperStrip.parse("https://example.com/join?code=ABC")).isNull()
    }

    @Test
    fun `rows take more letters of the ids when the first three are not enough`() {
        val twins = listOf(item(1).copy(id = "abcd1"), item(2).copy(id = "abcd2"))

        assertThat(PaperStrip.parse(PaperStrip.payload("l", twins, twins))!!.second).containsExactly("abcd1", "abcd2").inOrder()
    }

    @Test
    fun `only open items go on paper, a heading with nothing open stays home and never ends a strip`() {
        val done = listOf(item(100, header = true), item(101, checked = true))
        val open = (1..24).map { item(it) }
        val section = listOf(item(200, header = true), item(201), item(202, checked = true))

        val strips = stripRows(open + done + section)

        assertThat(strips.map { strip -> strip.map { it.text } }).containsExactly(
            open.map { it.text },
            listOf("Item 200", "Item 201"),
        ).inOrder()
    }

    @Test
    fun `a scan offers the strip's items that are still open on this list`() {
        val items = listOf(item(1), item(2, checked = true), item(3), item(4, header = true))
        val reads = listOf(
            StripRead("l", listOf("Ba1" to true, "Ca2" to true, "Da3" to false, "Zz9" to true)),
            StripRead("other", listOf("Da3" to true)),
        )

        assertThat(reads.openItems("l", items)).containsExactly(items[0] to true, items[2] to false).inOrder()
    }

    @Test
    fun `ticks in pen and pencil are read from a tilted photo`() {
        val rows = (1..12).map { item(it, header = it == 5) }
        val ticked = mapOf(0 to PEN, 3 to PENCIL, 7 to PEN, 11 to PEN)
        val page = Page(PaperStrip.WIDTH, PaperStrip.height(rows.size)).apply { strip(0f, "list1", rows, ticked) }

        val photo = page.photo(1000, 1500, Point(260f, 120f), Point(690f, 170f), Point(640f, 1400f), Point(180f, 1330f))

        assertThat(readStrips(1000, 1500, photo)).containsExactly(read("list1", rows, ticked.keys))
    }

    @Test
    fun `a strip far from the camera is still read`() {
        val rows = (1..12).map { item(it) }
        val ticked = mapOf(2 to PEN, 9 to PENCIL)
        val page = Page(PaperStrip.WIDTH, PaperStrip.height(rows.size)).apply { strip(0f, "list1", rows, ticked) }

        // About a pixel and a half for each point of the strip: a box is some 18 pixels wide.
        val photo = page.photo(600, 800, Point(200f, 60f), Point(440f, 75f), Point(425f, 740f), Point(180f, 720f))

        assertThat(readStrips(600, 800, photo)).containsExactly(read("list1", rows, ticked.keys))
    }

    @Test
    fun `a full strip is read lying on its side`() {
        val rows = (1..PaperStrip.MAX_ROWS).map { item(it) }
        val ticked = (0 until PaperStrip.MAX_ROWS step 3).associateWith { PEN }
        val page = Page(PaperStrip.WIDTH, PaperStrip.height(rows.size)).apply { strip(0f, "list1", rows, ticked) }

        // The top of the strip is on the right of the photo.
        val photo = page.photo(2400, 800, Point(2330f, 110f), Point(2350f, 640f), Point(60f, 600f), Point(80f, 150f))

        assertThat(readStrips(2400, 800, photo)).containsExactly(read("list1", rows, ticked.keys))
    }

    @Test
    fun `two strips of an uncut page are read from one photo`() {
        val first = (1..10).map { item(it) }
        val second = (11..16).map { item(it) }
        val page = Page(2 * PaperStrip.WIDTH, PaperStrip.height(first.size)).apply {
            strip(0f, "list1", first, mapOf(2 to PEN))
            strip(PaperStrip.WIDTH, "list1", second, mapOf(0 to PEN, 5 to PENCIL))
        }

        val photo = page.photo(1400, 1500, Point(100f, 80f), Point(1300f, 60f), Point(1340f, 1440f), Point(70f, 1400f))

        assertThat(readStrips(1400, 1500, photo))
            .containsExactly(read("list1", first, setOf(2)), read("list1", second, setOf(0, 5)))
    }

    @Test
    fun `a photo without the bottom code reads as nothing rather than as guesses`() {
        val rows = (1..12).map { item(it) }
        val page = Page(PaperStrip.WIDTH, PaperStrip.height(rows.size)).apply { strip(0f, "list1", rows, mapOf(1 to PEN)) }

        // The strip runs out of the bottom of the photo.
        val photo = page.photo(1000, 1000, Point(260f, 120f), Point(690f, 120f), Point(690f, 1400f), Point(260f, 1400f))

        assertThat(readStrips(1000, 1000, photo)).isEmpty()
    }

    private fun read(listId: String, rows: List<ListItem>, ticked: Set<Int>) = StripRead(
        listId,
        PaperStrip.parse(PaperStrip.payload(listId, rows, rows))!!.second.mapIndexedNotNull { row, token -> token?.let { it to (row in ticked) } },
    )

    /** A sheet of paper drawn the way the PDF draws it, in grey levels, and photographed. */
    private class Page(private val width: Float, private val height: Float) {
        private val columns = (width * DOTS).toInt()
        private val lines = (height * DOTS).toInt()
        private val grey = IntArray(columns * lines) { PAPER }

        private fun fill(left: Float, top: Float, right: Float, bottom: Float, level: Int) {
            for (y in (top * DOTS).toInt() until (bottom * DOTS).toInt()) {
                for (x in (left * DOTS).toInt() until (right * DOTS).toInt()) grey[y * columns + x] = level
            }
        }

        private fun code(text: String, left: Float, top: Float, size: Float) {
            val matrix = PaperStrip.code(text)
            val module = size / matrix.width
            for (row in 0 until matrix.height) {
                for (column in 0 until matrix.width) {
                    if (matrix.get(column, row).toInt() == 1) {
                        fill(left + column * module, top + row * module, left + (column + 1) * module, top + (row + 1) * module, PRINT)
                    }
                }
            }
        }

        private fun stroke(fromX: Float, fromY: Float, toX: Float, toY: Float, level: Int) {
            val steps = (hypot(toX - fromX, toY - fromY) * DOTS * 2).toInt()
            for (step in 0..steps) {
                val x = fromX + (toX - fromX) * step / steps
                val y = fromY + (toY - fromY) * step / steps
                fill(x - 0.6f, y - 0.6f, x + 0.6f, y + 0.6f, level)
            }
        }

        fun strip(left: Float, listId: String, rows: List<ListItem>, ticked: Map<Int, Int>) {
            val x = left + PaperStrip.MARGIN
            code(PaperStrip.payload(listId, rows, rows), x, PaperStrip.CODE_TOP, PaperStrip.CODE_SIZE)
            code(PaperStrip.END_TEXT, x, PaperStrip.endTop(rows.size), PaperStrip.END_SIZE)
            rows.forEachIndexed { row, item ->
                val y = PaperStrip.boxTop(row)
                // Printed words beside the box, as a bar.
                fill(x + PaperStrip.BOX + 8, y + 3, x + 120, y + 9, PRINT)
                if (item.isHeader) return@forEachIndexed
                fill(x - 0.5f, y - 0.5f, x + PaperStrip.BOX + 0.5f, y + PaperStrip.BOX + 0.5f, PRINT)
                fill(x + 0.5f, y + 0.5f, x + PaperStrip.BOX - 0.5f, y + PaperStrip.BOX - 0.5f, PAPER)
                ticked[row]?.let { level ->
                    // A tick that starts inside the box and shoots out of its top right corner.
                    stroke(x + 2.5f, y + 6, x + 5, y + 9.5f, level)
                    stroke(x + 5, y + 9.5f, x + 14, y - 2, level)
                }
            }
        }

        /** The page as a camera sees it with the page's corners at these spots of the photo, clockwise from its top left. */
        fun photo(photoWidth: Int, photoHeight: Int, topLeft: Point, topRight: Point, bottomRight: Point, bottomLeft: Point): ByteArray {
            val toPage = Projection.fit(
                listOf(topLeft to Point(0f, 0f), topRight to Point(width, 0f), bottomRight to Point(width, height), bottomLeft to Point(0f, height)),
            )!!
            val noise = Random(1)
            return ByteArray(photoWidth * photoHeight) { i ->
                val x = toPage.x((i % photoWidth).toFloat(), (i / photoWidth).toFloat()) * DOTS - 0.5
                val y = toPage.y((i % photoWidth).toFloat(), (i / photoWidth).toFloat()) * DOTS - 0.5
                val column = floor(x).toInt()
                val line = floor(y).toInt()
                val level = if (column < 0 || line < 0 || column >= columns - 1 || line >= lines - 1) {
                    TABLE.toDouble()
                } else {
                    // Blends the four dots around the spot, as a lens does.
                    val fx = x - column
                    val fy = y - line
                    val at = line * columns + column
                    (grey[at] * (1 - fx) + grey[at + 1] * fx) * (1 - fy) + (grey[at + columns] * (1 - fx) + grey[at + columns + 1] * fx) * fy
                }
                (level + noise.nextInt(2 * NOISE + 1) - NOISE).toInt().coerceIn(0, 255).toByte()
            }
        }
    }

    private companion object {
        const val DOTS = 4
        const val PAPER = 235
        const val PRINT = 25
        const val TABLE = 110
        const val PEN = 70
        const val PENCIL = 150
        const val NOISE = 8
    }
}
