package com.kokouliss.listanything.feature.lists

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import com.kokouliss.listanything.core.domain.model.ListItem
import java.io.File

// A4 in PostScript points, with a margin all round.
private const val PAGE_WIDTH = 595
private const val PAGE_HEIGHT = 842
private const val MARGIN = 48

/**
 * Writes the list as a PDF into the app's cache and returns the file, which the file provider can
 * hand to other apps. Lines wrap, and a page break never cuts a line in half.
 */
internal fun writeListPdf(context: Context, name: String, lines: List<Line>): File {
    val text = SpannableStringBuilder()
    lines.forEachIndexed { index, line ->
        if (index > 0) text.append(if (line.kind == Line.Kind.HEADER || line.kind == Line.Kind.TOTAL) "\n\n" else "\n")
        val start = text.length
        text.append(if (line.kind == Line.Kind.NOTE) "      ${line.text}" else line.text)
        val spans = when (line.kind) {
            Line.Kind.TITLE -> listOf(RelativeSizeSpan(1.6f), StyleSpan(Typeface.BOLD))
            Line.Kind.HEADER, Line.Kind.TOTAL -> listOf(StyleSpan(Typeface.BOLD))
            Line.Kind.NOTE -> listOf(StyleSpan(Typeface.ITALIC))
            Line.Kind.ITEM -> emptyList()
        }
        spans.forEach { text.setSpan(it, start, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) }
    }
    val paint = TextPaint().apply {
        isAntiAlias = true
        textSize = 12f
    }
    val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, PAGE_WIDTH - 2 * MARGIN).setLineSpacing(4f, 1f).build()

    val pdf = PdfDocument()
    var first = 0
    while (first < layout.lineCount) {
        val top = layout.getLineTop(first)
        var end = first + 1
        while (end < layout.lineCount && layout.getLineBottom(end) - top <= PAGE_HEIGHT - 2 * MARGIN) end++
        val page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pdf.pages.size + 1).create())
        with(page.canvas) {
            clipRect(MARGIN, MARGIN, PAGE_WIDTH - MARGIN, MARGIN + layout.getLineBottom(end - 1) - top)
            translate(MARGIN.toFloat(), (MARGIN - top).toFloat())
            layout.draw(this)
        }
        pdf.finishPage(page)
        first = end
    }
    return pdf.save(context, name)
}

private fun PdfDocument.save(context: Context, name: String): File {
    // Letters and digits of any language stay in the file name; the rest could confuse the receiving app.
    val safeName = name.replace(Regex("[^\\p{L}\\p{N} ]"), "").trim().ifEmpty { "list" }
    val file = File(context.cacheDir, "share/$safeName.pdf").apply { parentFile?.mkdirs() }
    file.outputStream().use { writeTo(it) }
    close()
    return file
}

/** Strips side by side on one A4 page, as many as fit across. */
private val STRIPS_PER_PAGE = (PAGE_WIDTH / PaperStrip.WIDTH).toInt()

/** Paper mode: the open items of the list as strips to print, cut out, tick with a pen and scan back. */
internal fun writeStripPdf(context: Context, name: String, page: StripPage): File {
    val pdf = PdfDocument()
    page.strips.chunked(STRIPS_PER_PAGE).forEachIndexed { index, strips ->
        val sheet = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, index + 1).create())
        drawStrips(sheet.canvas, page, strips, firstNumber = index * STRIPS_PER_PAGE + 1)
        pdf.finishPage(sheet)
    }
    return pdf.save(context, name)
}

/** What goes on every strip of a list. [hint] tells whoever holds the paper what to do with it. */
internal class StripPage(val title: String, val listId: String, val hint: String, val allItems: List<ListItem>, val strips: List<List<ListItem>>)

/** Draws [strips] across the top of an A4 [canvas], each with a dashed line to cut along. */
internal fun drawStrips(canvas: Canvas, page: StripPage, strips: List<List<ListItem>>, firstNumber: Int) {
    val ink = Paint().apply { color = INK }
    val cut = Paint().apply {
        color = Color.GRAY
        style = Paint.Style.STROKE
        strokeWidth = 0.5f
        pathEffect = DashPathEffect(floatArrayOf(4f, 3f), 0f)
    }
    val box = Paint().apply {
        color = INK
        style = Paint.Style.STROKE
        strokeWidth = 1f
    }
    val text = TextPaint().apply {
        isAntiAlias = true
        textSize = 10f
        color = INK
    }
    val bold = TextPaint(text).apply { typeface = Typeface.DEFAULT_BOLD }
    val title = TextPaint(bold).apply { textSize = 12f }
    val small = TextPaint(text).apply {
        textSize = 7f
        color = Color.DKGRAY
    }
    fun Canvas.line(words: String, paint: TextPaint, x: Float, baseline: Float, width: Float) =
        drawText(TextUtils.ellipsize(words, paint, width, TextUtils.TruncateAt.END).toString(), x, baseline, paint)
    // One shape for the whole code: squares drawn one by one leave hairlines between them, which a printer prints.
    fun Canvas.code(words: String, x: Float, y: Float, size: Float) {
        val matrix = PaperStrip.code(words)
        val module = size / matrix.width
        val shape = Path()
        for (row in 0 until matrix.height) {
            var column = 0
            while (column < matrix.width) {
                if (matrix.get(column, row).toInt() != 1) {
                    column++
                    continue
                }
                val start = column
                while (column < matrix.width && matrix.get(column, row).toInt() == 1) column++
                shape.addRect(x + start * module, y + row * module, x + column * module, y + (row + 1) * module, Path.Direction.CW)
            }
        }
        drawPath(shape, ink)
    }

    val left = (PAGE_WIDTH - strips.size * PaperStrip.WIDTH) / 2
    strips.forEachIndexed { index, rows ->
        canvas.save()
        canvas.translate(left + index * PaperStrip.WIDTH, STRIP_TOP)
        val inner = PaperStrip.WIDTH - 2 * PaperStrip.MARGIN
        canvas.drawRect(0f, 0f, PaperStrip.WIDTH, PaperStrip.height(rows.size), cut)
        canvas.line(page.title, title, PaperStrip.MARGIN, 30f, inner)
        canvas.code(PaperStrip.payload(page.listId, rows, page.allItems), PaperStrip.MARGIN, PaperStrip.CODE_TOP, PaperStrip.CODE_SIZE)
        // The hint beside the code, clear of the code's own margin, in as many lines as it needs.
        val hintLeft = PaperStrip.MARGIN + PaperStrip.CODE_SIZE + 10
        val hint = StaticLayout.Builder.obtain(page.hint, 0, page.hint.length, small, (PaperStrip.WIDTH - PaperStrip.MARGIN - hintLeft).toInt()).build()
        canvas.save()
        canvas.translate(hintLeft, PaperStrip.CODE_TOP)
        hint.draw(canvas)
        canvas.restore()
        rows.forEachIndexed { row, item ->
            val top = PaperStrip.boxTop(row)
            val baseline = top + PaperStrip.BOX - 2
            if (item.isHeader) {
                canvas.line(item.text, bold, PaperStrip.MARGIN, baseline, inner)
            } else {
                canvas.drawRect(PaperStrip.MARGIN, top, PaperStrip.MARGIN + PaperStrip.BOX, top + PaperStrip.BOX, box)
                val words = if (item.quantity > 1) "${item.text} ×${item.quantity}" else item.text
                val wordsLeft = PaperStrip.MARGIN + PaperStrip.BOX + 8
                canvas.line(words, text, wordsLeft, baseline, PaperStrip.WIDTH - PaperStrip.MARGIN - wordsLeft)
            }
        }
        val endTop = PaperStrip.endTop(rows.size)
        canvas.code(PaperStrip.END_TEXT, PaperStrip.MARGIN, endTop, PaperStrip.END_SIZE)
        val numberLeft = PaperStrip.MARGIN + PaperStrip.END_SIZE + 10
        canvas.line("List Anything · ${firstNumber + index}/${page.strips.size}", small, numberLeft, endTop + PaperStrip.END_SIZE / 2 + 3, PaperStrip.WIDTH - PaperStrip.MARGIN - numberLeft)
        canvas.restore()
    }
}

/** Off-black, the house rule for dark on white; dark enough for any camera to read the codes. */
private val INK = Color.rgb(0x11, 0x11, 0x11) // od-ignore: printed ink on paper, no screen token applies

/** The strips start a little below the top edge, where most printers can print. */
private const val STRIP_TOP = 24f
