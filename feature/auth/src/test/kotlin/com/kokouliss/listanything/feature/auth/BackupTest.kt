package com.kokouliss.listanything.feature.auth

import com.google.common.truth.Truth.assertThat
import com.kokouliss.listanything.core.domain.model.CheckedPlacement
import com.kokouliss.listanything.core.domain.model.ExportedSpace
import com.kokouliss.listanything.core.domain.model.ItemLocation
import com.kokouliss.listanything.core.domain.model.ListFeature
import com.kokouliss.listanything.core.domain.model.ListItem
import com.kokouliss.listanything.core.domain.model.ListSort
import com.kokouliss.listanything.core.domain.model.Repeat
import com.kokouliss.listanything.core.domain.model.SharedList
import com.kokouliss.listanything.core.domain.model.Space
import com.kokouliss.listanything.core.domain.model.exportJson
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipOutputStream
import org.junit.Test

class BackupTest {

    @Test
    fun `what an export holds comes back as it was`() {
        val list = SharedList(
            id = "l1",
            spaceId = "s1",
            name = "The \"big\" shop",
            emoji = "x",
            features = setOf(ListFeature.PRICE, ListFeature.VOTE),
            checkedPlacement = CheckedPlacement.HIDDEN,
            sort = ListSort.VOTES,
            currency = "USD",
            backgroundColor = -256,
            isArchived = true,
        )
        val items = listOf(
            item("h", "Dairy", 1).copy(isHeader = true),
            item("a", "Milk", 2).copy(
                isChecked = true,
                note = "two\nlines",
                quantity = 3,
                priceCents = 129,
                dueDay = 20_000,
                repeat = Repeat.WEEKLY,
                isPinned = true,
                progress = 40,
                link = "https://shop.gr/milk",
                location = ItemLocation(35.5, 24.0, "Market"),
                voiceSeconds = 9,
            ),
            item("b", "Gone", 3).copy(deletedAtMillis = 5),
            item("c", "Feta", 4).copy(isArchived = true),
        )
        val space = Space("s1", "Home", "u1", "CODE", emptyList(), emptyList())
        val text = exportJson(listOf(ExportedSpace(space, listOf(list to items))), exportedAtMillis = 7, withMedia = true)

        val back = parseBackup(text)!!.single()

        assertThat(back.name).isEqualTo("Home")
        val (backList, rows) = back.lists.single()
        assertThat(backList.copy(id = "l1", spaceId = "s1")).isEqualTo(list)
        // The deleted row stays behind; the others keep their ids, for their photos, and their order.
        assertThat(rows.map { it.id }).containsExactly("h", "a", "c").inOrder()
        assertThat(rows.map { it.order }).isInStrictOrder()
        assertThat(rows[0].isHeader).isTrue()
        assertThat(rows[1].copy(order = null, createdByName = "Panos", createdAtMillis = 2)).isEqualTo(items[1])
        assertThat(rows[2].isArchived).isTrue()
    }

    @Test
    fun `a text that is no export of ours is turned away`() {
        assertThat(parseBackup("not json")).isNull()
        assertThat(parseBackup("[1]")).isNull()
        assertThat(parseBackup("{\"spaces\":[{\"name\":\"Home\"}]}")).isNull()
    }

    @Test
    fun `values no list of ours could hold are cut to size or left out`() {
        val text = """
            {"app":"List Anything","spaces":[{"name":"Home","lists":[
              {"name":"  ","items":[{"text":"lost with its list"}]},
              {"name":"Shop","emoji":"this is far too long for an icon","currency":"EURO","sort":"votes","features":["price","nonsense"],"items":[
                {"text":"${"x".repeat(500)}","quantity":100000,"priceCents":-1,"dueDay":9000000000000000,"repeat":"week","progress":500,
                 "voiceSeconds":9999,"place":{"latitude":91,"longitude":0},"checked":"true"},
                {"text":7},
                {"section":true,"text":"Dairy","checked":true}
              ]}
            ]}]}
        """.trimIndent()

        val (list, rows) = parseBackup(text)!!.single().lists.single()

        assertThat(list.emoji).isEmpty()
        assertThat(list.currency).isEqualTo("EUR")
        assertThat(list.features).containsExactly(ListFeature.PRICE)
        // Votes are not among the features, so the list cannot be ordered by them.
        assertThat(list.sort).isEqualTo(ListSort.MANUAL)
        assertThat(rows).hasSize(2)
        val row = rows[0]
        assertThat(row.text).hasLength(200)
        assertThat(row.quantity).isEqualTo(999)
        assertThat(row.priceCents).isNull()
        assertThat(row.dueDay).isNull()
        // No rhythm without a day to count from.
        assertThat(row.repeat).isNull()
        assertThat(row.progress).isNull()
        assertThat(row.voiceSeconds).isNull()
        assertThat(row.location).isNull()
        assertThat(row.isChecked).isFalse()
        // A heading has no tick.
        assertThat(rows[1].isHeader).isTrue()
        assertThat(rows[1].isChecked).isFalse()
    }

    @Test
    fun `an export with photos gives its lists first and then each photo by its path`() {
        val file = ByteArrayOutputStream()
        ZipOutputStream(file).use { zip ->
            zip.entry("photos/a.jpg", byteArrayOf(1, 2))
            zip.entry(BACKUP_LISTS, "{\"app\":\"List Anything\"}".toByteArray())
            // Larger than any photo the app keeps.
            zip.entry("photos/huge.jpg", ByteArray(3 * 1024 * 1024))
            zip.entry("voice/a.m4a", byteArrayOf(3))
        }
        val bytes = file.toByteArray()

        assertThat(readListsText(ByteArrayInputStream(bytes))).isEqualTo("{\"app\":\"List Anything\"}")
        val media = mutableListOf<Pair<String, Int>>()
        eachMedia(ByteArrayInputStream(bytes)) { path, content -> media += path to content.size }
        assertThat(media).containsExactly("photos/a.jpg" to 2, "voice/a.m4a" to 1).inOrder()
    }

    @Test
    fun `a text export is read whole and has no photos`() {
        val text = "{\"app\":\"List Anything\"}".toByteArray()

        assertThat(readListsText(ByteArrayInputStream(text))).isEqualTo("{\"app\":\"List Anything\"}")
        eachMedia(ByteArrayInputStream(text)) { path, _ -> error("No entry expected, got $path") }
        // A zip without the lists entry.
        val empty = ByteArrayOutputStream().also { ZipOutputStream(it).use { zip -> zip.entry("readme.txt", byteArrayOf(1)) } }
        assertThat(readListsText(ByteArrayInputStream(empty.toByteArray()))).isNull()
    }

    private fun item(id: String, text: String, createdAt: Long) = ListItem(id, text, false, null, "Panos", null, null, createdAt)
}
