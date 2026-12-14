package com.kokouliss.listanything.feature.auth

import com.kokouliss.listanything.core.domain.model.BackupSpace
import com.kokouliss.listanything.core.domain.model.CheckedPlacement
import com.kokouliss.listanything.core.domain.model.DEFAULT_FEATURES
import com.kokouliss.listanything.core.domain.model.ItemLocation
import com.kokouliss.listanything.core.domain.model.ListFeature
import com.kokouliss.listanything.core.domain.model.ListItem
import com.kokouliss.listanything.core.domain.model.ListSort
import com.kokouliss.listanything.core.domain.model.MAX_ITEM_LENGTH
import com.kokouliss.listanything.core.domain.model.MAX_NOTE_LENGTH
import com.kokouliss.listanything.core.domain.model.MAX_QUANTITY
import com.kokouliss.listanything.core.domain.model.MAX_VOICE_SECONDS
import com.kokouliss.listanything.core.domain.model.Repeat
import com.kokouliss.listanything.core.domain.model.SharedList
import com.kokouliss.listanything.core.domain.model.normalizeLink
import com.kokouliss.listanything.core.domain.model.withFeatures
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull

/** The entry that holds the lists in an export with photos. The photos and voice notes follow it. */
internal const val BACKUP_LISTS = "lists.json"

// A text this long is no list of ours, and reading on would only fill the phone's memory.
private const val MAX_LISTS_BYTES = 32 * 1024 * 1024

// Twice what the app stores for a photo or a voice note.
private const val MAX_MEDIA_BYTES = 2 * 1024 * 1024

// What firebase/firestore.rules takes. One row over a limit is turned down together with the rows saved with it.
private const val MAX_LIST_NAME_LENGTH = 60
private const val MAX_EMOJI_LENGTH = 16
private const val MAX_PLACE_NAME_LENGTH = 80
private const val MAX_PRICE_CENTS = 999_999_999L

// Days either side of 1970 that a calendar can still show: about 2,700 years.
private const val MAX_DUE_DAY = 1_000_000L

// The room between two rows that come back, the same that a row moved to the end of a list gets.
private const val ROW_GAP = 1024.0

/**
 * The spaces in the text of an export, or null when the text is not one. Every value is brought
 * within what the app stores, because the file may have been changed by hand or made by someone
 * else. Deleted items stay behind; who added, checked or took an item is not read.
 */
internal fun parseBackup(text: String): List<BackupSpace>? {
    val root = try {
        Json.parseToJsonElement(text) as? JsonObject
    } catch (e: SerializationException) {
        null
    } ?: return null
    if (root.text("app") != "List Anything") return null
    return root.objects("spaces").mapNotNull { space ->
        val name = space.name() ?: return@mapNotNull null
        BackupSpace(
            name,
            space.objects("lists").mapNotNull { list ->
                list.toList()?.let { it to list.objects("items").mapIndexedNotNull { index, item -> item.toItem(index) } }
            },
        )
    }
}

private fun JsonObject.toList(): SharedList? {
    val name = name() ?: return null
    val features = (this["features"] as? JsonArray)
        ?.mapNotNull { key -> ListFeature.entries.firstOrNull { it.key == (key as? JsonPrimitive)?.content } }
        ?.toSet()
    return SharedList(
        id = "",
        spaceId = "",
        name = name,
        emoji = text("emoji")?.takeIf { it.length <= MAX_EMOJI_LENGTH }.orEmpty(),
        checkedPlacement = CheckedPlacement.entries.firstOrNull { it.key == text("checkedItems") } ?: CheckedPlacement.BOTTOM,
        sort = ListSort.entries.firstOrNull { it.key == text("sort") } ?: ListSort.MANUAL,
        currency = text("currency")?.takeIf { it.length == 3 } ?: "EUR",
        backgroundColor = long("color")?.toInt(),
        isArchived = flag("archived"),
    ).withFeatures(features ?: DEFAULT_FEATURES)
}

private fun JsonObject.toItem(index: Int): ListItem? {
    if (flag("deleted")) return null
    val words = text("text")?.trim()?.take(MAX_ITEM_LENGTH)?.ifEmpty { null } ?: return null
    val heading = flag("section")
    val due = long("dueDay")?.takeIf { it in -MAX_DUE_DAY..MAX_DUE_DAY }
    val place = this["place"] as? JsonObject
    val latitude = place?.number("latitude")?.takeIf { it in -90.0..90.0 }
    val longitude = place?.number("longitude")?.takeIf { it in -180.0..180.0 }
    return ListItem(
        // Only an item with an id can have a photo or a voice note in the file.
        id = text("id") ?: "row $index",
        text = words,
        isChecked = flag("checked") && !heading,
        checkedByName = null,
        createdByName = "",
        thumbnail = null,
        location = if (latitude != null && longitude != null) {
            ItemLocation(latitude, longitude, place?.text("name")?.take(MAX_PLACE_NAME_LENGTH))
        } else {
            null
        },
        createdAtMillis = 0,
        link = text("link")?.let(::normalizeLink),
        note = text("note")?.take(MAX_NOTE_LENGTH)?.ifBlank { null },
        quantity = (long("quantity") ?: 1).coerceIn(1, MAX_QUANTITY.toLong()).toInt(),
        priceCents = long("priceCents")?.takeIf { it in 0..MAX_PRICE_CENTS },
        dueDay = due,
        isHeader = heading,
        // The file lists the rows in the order of the list.
        order = (index + 1) * ROW_GAP,
        voiceSeconds = long("voiceSeconds")?.takeIf { it in 1..MAX_VOICE_SECONDS }?.toInt(),
        repeat = Repeat.entries.firstOrNull { it.key == text("repeat") }?.takeIf { due != null },
        isPinned = flag("pinned"),
        progress = long("progress")?.takeIf { it in 0..100 }?.toInt(),
        isArchived = flag("archived"),
    )
}

private fun JsonObject.name(): String? = text("name")?.trim()?.take(MAX_LIST_NAME_LENGTH)?.ifEmpty { null }

private fun JsonObject.text(name: String): String? = (this[name] as? JsonPrimitive)?.takeIf { it.isString }?.content

private fun JsonObject.long(name: String): Long? = (this[name] as? JsonPrimitive)?.takeIf { !it.isString }?.longOrNull

private fun JsonObject.number(name: String): Double? = (this[name] as? JsonPrimitive)?.takeIf { !it.isString }?.doubleOrNull

private fun JsonObject.flag(name: String): Boolean = (this[name] as? JsonPrimitive)?.takeIf { !it.isString }?.booleanOrNull == true

private fun JsonObject.objects(name: String): List<JsonObject> = (this[name] as? JsonArray)?.filterIsInstance<JsonObject>().orEmpty()

/** Adds [bytes] to the zip under [name]. */
internal fun ZipOutputStream.entry(name: String, bytes: ByteArray) {
    putNextEntry(ZipEntry(name))
    write(bytes)
    closeEntry()
}

/**
 * The lists text of a backup file: all of a text export, or the lists entry of an export with
 * photos. Null when the file has none, or more of it than any list of ours.
 */
internal fun readListsText(input: InputStream): String? {
    val file = input.buffered()
    file.mark(2)
    val isZip = file.read() == 'P'.code && file.read() == 'K'.code
    file.reset()
    if (!isZip) return file.readCapped(MAX_LISTS_BYTES)?.decodeToString()
    val zip = ZipInputStream(file)
    while (true) {
        val entry = zip.nextEntry ?: return null
        if (entry.name == BACKUP_LISTS) return zip.readCapped(MAX_LISTS_BYTES)?.decodeToString()
    }
}

/**
 * Hands every other entry of the export with photos at [input] to [use], by its path in the file,
 * one at a time, so that a file full of photos never sits in memory at once. A text export has
 * none. An entry larger than a photo or a voice note can be is passed over.
 */
internal inline fun eachMedia(input: InputStream, use: (path: String, bytes: ByteArray) -> Unit) {
    val zip = ZipInputStream(input.buffered())
    while (true) {
        val entry = zip.nextEntry ?: return
        if (entry.isDirectory || entry.name == BACKUP_LISTS) continue
        zip.readCapped(MAX_MEDIA_BYTES)?.let { use(entry.name, it) }
    }
}

/** What is left of the stream, or null when that is more than [max] bytes. */
internal fun InputStream.readCapped(max: Int): ByteArray? {
    val bytes = ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (true) {
        val count = read(buffer)
        if (count < 0) return bytes.toByteArray()
        if (bytes.size() + count > max) return null
        bytes.write(buffer, 0, count)
    }
}
