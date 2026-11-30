package com.kokouliss.listanything.core.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ReceiptTest {

    // What Tesseract (Greek + English, fast models) read off a photo-like drawing of a Greek supermarket
    // receipt: slightly blurred and turned, with its usual slips ("11." for "1L", "SETA" for "ΦΕΤΑ").
    private val read = """
        | ΣΚΛΑΒΕΝΙΤΗΣ Α.Ε.Ε.
        ΛΕΩΦ. ΚΝΩΣΟΥ 126 ΗΡΑΚΛΕΙΟ
        ΑΦΜ 094062259 ΔΟΥ SAE ΑΘΗΝΩΝ
        ΑΠΟΛΕΙΞΗ ΛΙΑΝΙΚΗΣ 30/11/2026 13:42
        ΓΑΛΑ ΔΕΛΤΑ ΦΡΕΣΚΟ 11. 1,45 Β
        ΑΥΓΑ ΒΛΑΧΑΚΗ L 6TEM 2,89 B
        ΨΩΜΙ ΤΟΣΤ ΚΑΡΑΜΟΛΕΓΚΟΣ 1,75 Β
        ΝΤΟΜΑΤΕΣ ΧΥΜΑ
        0,845 KG X 1,98 1,67 B
        SETA AQAQNH ΠΟΠ 400rP 4,95 B
        ΕΛΑΙΟΛΑΔΟ ΑΛΤΙΣ 1L 9,80 B
        COCA COLA ZERO 1,5L
        2 X 1,89 3,78 A
        ΧΑΡΤΙ ΥΓΕΙΑΣ ZEWA 8TEM 4,20 A
        ΜΠΑΝΑΝΕΣ CHIQUITA
        1,120 KG X 1,69 1,89 B
        ΕΚΠΤΩΣΗ -0,50
        ΣΥΝΟΛΟ 31, 88
        ΜΕΤΡΗΤΑ 50,00
        ΡΕΣΤΑ 18,12
        ΦΠΑ 13% 2,31 δΠΑ 24% 1,54
        ΕΥΧΑΡΙΣΤΟΥΜΕ ΠΟΛΥ
        a
    """.trimIndent()

    private fun item(text: String, checked: Boolean = false) =
        ListItem(text, text, checked, null, "", null, null, 0)

    @Test
    fun `a receipt gives what was bought with prices, and leaves out totals, payments and VAT`() {
        val lines = parseReceipt(read)

        assertThat(lines.map { it.text to it.unitCents }).containsExactly(
            "ΓΑΛΑ ΔΕΛΤΑ ΦΡΕΣΚΟ 11" to 145L,
            "ΑΥΓΑ ΒΛΑΧΑΚΗ L 6TEM" to 289L,
            "ΨΩΜΙ ΤΟΣΤ ΚΑΡΑΜΟΛΕΓΚΟΣ" to 175L,
            "ΝΤΟΜΑΤΕΣ ΧΥΜΑ" to 167L,
            "SETA AQAQNH ΠΟΠ 400rP" to 495L,
            "ΕΛΑΙΟΛΑΔΟ ΑΛΤΙΣ 1L" to 980L,
            "COCA COLA ZERO 1,5L" to 189L,
            "ΧΑΡΤΙ ΥΓΕΙΑΣ ZEWA 8TEM" to 420L,
            "ΜΠΑΝΑΝΕΣ CHIQUITA" to 189L,
        ).inOrder()
        // "2 X 1,89" under a name is two of it at 1,89 each; a weight is one at the price paid.
        assertThat(lines.single { it.text.startsWith("COCA") }.quantity).isEqualTo(2)
        assertThat(lines.single { it.text.startsWith("ΝΤΟΜ") }.quantity).isEqualTo(1)
    }

    @Test
    fun `English receipts read the same way`() {
        val lines = parseReceipt(
            """
            TESCO
            SEMI SKIMMED MILK 2L   £1.45
            FREE RANGE EGGS x6     2.10
            BANANAS LOOSE
            0.920 kg @ 0.94/kg     0.86
            BALANCE DUE            4.41
            CARD                   4.41
            """.trimIndent(),
        )
        // "£1.45" keeps its price; the pound sign is not part of the name.
        assertThat(lines.map { it.text to it.unitCents }).containsExactly(
            "SEMI SKIMMED MILK 2L" to 145L,
            "FREE RANGE EGGS x6" to 210L,
            "BANANAS LOOSE" to 86L,
        ).inOrder()
    }

    @Test
    fun `items match receipt lines by their words, in Greek or with Latin look-alike letters`() {
        val items = listOf(item("Γάλα φρέσκο"), item("Αυγά"), item("Ντομάτες"), item("Φέτα"), item("Μπανάνα"), item("Λεμόνια"), item("Coca cola"))
        val matches = matchReceipt(parseReceipt(read), items)

        val paired = matches.filter { it.item != null }.associate { it.item!!.text to it.line.text }
        assertThat(paired).containsExactly(
            "Γάλα φρέσκο", "ΓΑΛΑ ΔΕΛΤΑ ΦΡΕΣΚΟ 11",
            "Αυγά", "ΑΥΓΑ ΒΛΑΧΑΚΗ L 6TEM",
            "Ντομάτες", "ΝΤΟΜΑΤΕΣ ΧΥΜΑ",
            // "SETA" is how the recognizer read "ΦΕΤΑ": one letter off.
            "Φέτα", "SETA AQAQNH ΠΟΠ 400rP",
            "Μπανάνα", "ΜΠΑΝΑΝΕΣ CHIQUITA",
            "Coca cola", "COCA COLA ZERO 1,5L",
        )
        // Lemons were not bought: they stay open, and no line takes them.
        assertThat(matches.none { it.item?.text == "Λεμόνια" }).isTrue()
    }

    @Test
    fun `half the words of an item are enough`() {
        val matches = matchReceipt(listOf(ReceiptLine("ΦΕΤΑ ΔΩΔΩΝΗ ΠΟΠ 400ΓΡ", 495)), listOf(item("Τυρί φέτα"), item("Χυμός")))
        assertThat(matches.single().item?.text).isEqualTo("Τυρί φέτα")
    }

    @Test
    fun `checked items, headings and deleted items are never matched, and each item only once`() {
        val items = listOf(
            item("Γάλα", checked = true),
            ListItem("h", "Γάλα", false, null, "", null, null, 0, isHeader = true),
            ListItem("d", "Αυγά", false, null, "", null, null, 0, deletedAtMillis = 1),
            item("Ψωμί"),
        )
        val lines = listOf(ReceiptLine("ΓΑΛΑ", 100), ReceiptLine("ΑΥΓΑ", 200), ReceiptLine("ΨΩΜΙ ΤΟΣΤ", 150), ReceiptLine("ΨΩΜΙ ΧΩΡΙΑΤΙΚΟ", 180))

        val matches = matchReceipt(lines, items)

        assertThat(matches.mapNotNull { it.item?.text }).containsExactly("Ψωμί")
    }

    @Test
    fun `a line paired by hand before is paired the same way next time`() {
        val line = ReceiptLine("ΓΙΑΟΥΡΤΙ ΦΑΓΕ 2% 3Χ200ΓΡ", 389)
        val items = listOf(item("Yogurt"), item("Total"))

        assertThat(matchReceipt(listOf(line), items).single().item).isNull()

        val remembered = mapOf(receiptKey(line) to "Yogurt".folded())
        assertThat(matchReceipt(listOf(line), items, remembered).single().item?.text).isEqualTo("Yogurt")
        // The key leaves out sizes and amounts, so the same thing in another size is known too.
        assertThat(receiptKey(ReceiptLine("ΓΙΑΟΥΡΤΙ ΦΑΓΕ 2% 1Κ", 389))).isEqualTo(receiptKey(line))
    }

    @Test
    fun `nothing readable gives nothing`() {
        assertThat(parseReceipt("")).isEmpty()
        assertThat(parseReceipt("----\n|||\n12,30\n")).isEmpty()
    }
}
