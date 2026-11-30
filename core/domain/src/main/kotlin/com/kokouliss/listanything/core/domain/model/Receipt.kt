package com.kokouliss.listanything.core.domain.model

/** One thing bought, as a till receipt prints it: its name, how many and what one piece cost, in cents. */
data class ReceiptLine(val text: String, val unitCents: Long, val quantity: Int = 1)

/** A line of the receipt and the open item of the list it stands for. [item] is null when none fits. */
data class ReceiptMatch(val line: ReceiptLine, val item: ListItem?)

// Latin capitals that print like Greek ones. Receipts mix both, and text recognition mixes them up further.
private val LOOKALIKES = mapOf(
    'a' to 'α', 'b' to 'β', 'e' to 'ε', 'z' to 'ζ', 'h' to 'η', 'i' to 'ι', 'k' to 'κ',
    'm' to 'μ', 'n' to 'ν', 'o' to 'ο', 'p' to 'ρ', 't' to 'τ', 'y' to 'υ', 'x' to 'χ',
)

/** The text as receipts and items are compared: [folded], with Latin letters that look Greek written as Greek. */
private fun String.skeleton(): String = folded().map { LOOKALIKES[it] ?: it }.joinToString("")

/** The words of [text] that carry a name: two letters or more. "1L", "2" and "%" are left out. */
private fun words(text: String): List<String> =
    text.skeleton().split(Regex("[^\\p{L}\\p{N}]+")).filter { word -> word.count { it.isLetter() } >= 2 }

/** What a receipt line is remembered by: its words, without amounts and sizes that change from shop to shop. */
fun receiptKey(line: ReceiptLine): String = words(line.text).filter { word -> word.none { it.isDigit() } }.joinToString(" ")

// A price at the end of a line, maybe followed by the VAT class ("1,45 B") or a stray mark. OCR often puts a space after the comma.
private val PRICE_AT_END = Regex("(-?)(\\d{1,5})\\s?[.,]\\s?(\\d{2})(?:\\s+\\S{1,2})?\\s*$")

// Amounts in a line under a name: "2 X 1,89" or "0,845 KG X 1,98".
private val AMOUNT = Regex("\\d+(?:[.,]\\s?\\d+)?")

private val NOT_LETTERS = Regex("[^\\p{L}]+")

// The words of such a line, in both alphabets and as OCR misreads them ("Κα" for "KG").
private val AMOUNT_WORDS = setOf("x", "χ", "kg", "κγ", "κg", "κα", "g", "gr", "γρ", "lb", "ea", "each", "pcs", "τεμ", "τμχ")

// Lines that are not something bought. Compared by the start of each word, so "ΣΥΝΟΛΟ" and "ΣΥΝ." both count.
private val NOT_BOUGHT = listOf(
    "συνολ", "υποσυν", "μερικ", "μετρητ", "ρεστα", "φπα", "εκπτ", "πληρωμ", "καρτα", "αφμ", "δου",
    "υπολοιπ", "πιστωτ", "χρεωστ", "αποδειξ", "τιμολογ",
    "total", "subtotal", "cash", "change", "vat", "tax", "card", "visa", "mastercard", "discount",
    "balance", "payment", "paid",
).map { it.skeleton() }

private fun notBought(text: String): Boolean = words(text).any { word -> NOT_BOUGHT.any { word.startsWith(it) } }

private fun cents(whole: String, fraction: String): Long = whole.toLong() * 100 + fraction.toLong()

/**
 * The things bought on a receipt, from the text recognition read off a photo of it, in their order.
 * A line with a name and a price is one thing. A name on its own line takes the price of the next
 * line when that line only counts or weighs it: "2 X 1,89  3,78" is two at 1,89; "0,845 KG X 1,98
 * 1,67" is one at 1,67. Totals, VAT, payments and discounts are left out.
 */
fun parseReceipt(text: String): List<ReceiptLine> {
    val bought = mutableListOf<ReceiptLine>()
    var name: String? = null
    text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.forEach { line ->
        if (notBought(line)) {
            name = null
            return@forEach
        }
        val price = PRICE_AT_END.find(line)
        if (price == null) {
            // A name waiting for its price on the next line. Lines without letters are rules and noise.
            name = line.takeIf { words(it).isNotEmpty() }
            return@forEach
        }
        val (minus, whole, fraction) = price.destructured
        val lineCents = cents(whole, fraction)
        val before = line.substring(0, price.range.first).trim()
        if (minus.isNotEmpty() || lineCents == 0L) {
            name = null
            return@forEach
        }
        // Nothing but amounts, units and "X": the line counts or weighs the name above it.
        if (before.split(NOT_LETTERS).all { it.isEmpty() || it.lowercase() in AMOUNT_WORDS }) {
            val above = name ?: return@forEach
            val amounts = AMOUNT.findAll(before).map { it.value.replace(" ", "") }.toList()
            val count = amounts.firstOrNull()?.toIntOrNull()
            val unit = amounts.getOrNull(1)?.let { PRICE_AT_END.find(it) }?.destructured?.let { (_, w, f) -> cents(w, f) }
            bought += if (count != null && count in 2..MAX_QUANTITY && unit != null) {
                ReceiptLine(above.clean(), unit, count)
            } else {
                ReceiptLine(above.clean(), lineCents)
            }
        } else {
            bought += ReceiptLine(before.clean(), lineCents)
        }
        name = null
    }
    return bought.filter { words(it.text).isNotEmpty() }
}

// Marks that text recognition reads off creases and the edge of the paper.
private fun String.clean(): String = trim { !it.isLetterOrDigit() && it != ')' && it != '%' }.take(MAX_ITEM_LENGTH)

/** How well one word of an item matches one word printed on a receipt, 0 to 1. */
private fun wordScore(item: String, printed: String): Double {
    if (item == printed) return 1.0
    val shorter = minOf(item.length, printed.length)
    // Receipts cut words short: "ΦΡΕΣΚ" for "φρέσκο".
    if (shorter >= 3 && (item.startsWith(printed) || printed.startsWith(item))) return 0.9
    // One letter read wrong.
    if (shorter >= 4 && oneEditApart(item, printed)) return 0.8
    // The same word in another form: "ντομάτα" and "ΝΤΟΜΑΤΕΣ".
    val common = item.zip(printed).takeWhile { (a, b) -> a == b }.size
    if (common >= 4 && common >= shorter - 2) return 0.7
    return 0.0
}

private fun oneEditApart(a: String, b: String): Boolean {
    if (kotlin.math.abs(a.length - b.length) > 1) return false
    var i = 0
    var j = 0
    var edits = 0
    while (i < a.length && j < b.length) {
        if (a[i] == b[j]) {
            i++
            j++
            continue
        }
        if (++edits > 1) return false
        when {
            a.length > b.length -> i++
            b.length > a.length -> j++
            else -> {
                i++
                j++
            }
        }
    }
    return edits + (a.length - i) + (b.length - j) <= 1
}

/** How well an item's name matches a receipt line: each word of the item, at its best fit, averaged. */
private fun score(item: List<String>, printed: List<String>): Double =
    if (item.isEmpty()) 0.0 else item.sumOf { word -> printed.maxOfOrNull { wordScore(word, it) } ?: 0.0 } / item.size

/** Half the item's words have to be on the line: "Τυρί φέτα" fits "ΦΕΤΑ ΔΩΔΩΝΗ ΠΟΠ". */
private const val ENOUGH = 0.5

/**
 * Pairs each receipt line with the open item of the list it most likely is, each item at most once.
 * [remembered] holds what the user paired by hand before: a line's [receiptKey] to the [folded]
 * name of the item. Those win over any guess.
 */
fun matchReceipt(lines: List<ReceiptLine>, items: List<ListItem>, remembered: Map<String, String> = emptyMap()): List<ReceiptMatch> {
    val open = items.filter { !it.isHeader && !it.isDeleted && !it.isChecked }
    val itemWords = open.map { words(it.text) }
    val candidates = lines.flatMapIndexed { lineIndex, line ->
        val printed = words(line.text)
        val known = remembered[receiptKey(line)]
        open.mapIndexedNotNull { itemIndex, item ->
            val fit = if (known != null && item.text.folded() == known) 2.0 else score(itemWords[itemIndex], printed)
            Triple(lineIndex, itemIndex, fit).takeIf { fit >= ENOUGH }
        }
    }
    val paired = arrayOfNulls<ListItem>(lines.size)
    val taken = HashSet<Int>()
    // Best fits first, so one weak guess does not take the item a better line needs.
    candidates.sortedByDescending { it.third }.forEach { (lineIndex, itemIndex, _) ->
        if (paired[lineIndex] == null && itemIndex !in taken) {
            paired[lineIndex] = open[itemIndex]
            taken += itemIndex
        }
    }
    return lines.mapIndexed { index, line -> ReceiptMatch(line, paired[index]) }
}
