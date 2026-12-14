package com.kokouliss.listanything.core.domain.model

import com.kokouliss.listanything.core.domain.repository.ItemRepository
import com.kokouliss.listanything.core.domain.repository.ListRepository
import com.kokouliss.listanything.core.domain.repository.SpaceRepository
import kotlinx.coroutines.flow.first

/** A space with its lists and their items, as read for an export. */
data class ExportedSpace(val space: Space, val lists: List<Pair<SharedList, List<ListItem>>>)

/**
 * A space as a backup file holds it: its name, and its lists with their items. The ids of the lists
 * are empty and those of the items are the file's own; all of them get new ones when they come back.
 */
data class BackupSpace(val name: String, val lists: List<Pair<SharedList, List<ListItem>>>)

/** Where the photo and the voice note of the item [itemId] sit in an export that carries them. */
fun photoPath(itemId: String): String = "photos/$itemId.jpg"

fun voicePath(itemId: String): String = "voice/$itemId.m4a"

/** Everything the signed-in person can see, read once. Lists in the trash are left out. */
suspend fun readAll(spaces: SpaceRepository, lists: ListRepository, items: ItemRepository): List<ExportedSpace> =
    spaces.observeSpaces().first().map { space ->
        ExportedSpace(space, lists.observeLists(space.id).first().map { list -> list to items.observeItems(ListRef(space.id, list.id)).first() })
    }

/**
 * [spaces] as one JSON text a person can keep, read into another program or bring back into the
 * app: every space, list and item with its words, ticks, dates and details. With [withMedia] each
 * item names the file of its photo and of its voice note, which the caller stores beside this text.
 * Drawings and the chat are not in it.
 */
fun exportJson(spaces: List<ExportedSpace>, exportedAtMillis: Long, withMedia: Boolean = false): String = obj(
    "app" to "List Anything",
    // 2 added the ids, the settings of a list and the files of photos and voice notes.
    "format" to 2,
    "exportedAt" to exportedAtMillis,
    "spaces" to spaces.map { (space, lists) ->
        obj(
            "name" to space.name,
            "members" to space.members.map { it.name },
            "lists" to lists.map { (list, items) ->
                obj(
                    "name" to list.name,
                    "emoji" to list.emoji,
                    "archived" to list.isArchived.takeIf { it },
                    "currency" to list.currency,
                    "features" to list.features.map { it.key },
                    "sort" to list.sort.key,
                    "checkedItems" to list.checkedPlacement.key,
                    "color" to list.backgroundColor,
                    "items" to items.sortedBy { it.sortKey }.map { it.toJson(withMedia) },
                )
            },
        )
    },
).text

private fun ListItem.toJson(withMedia: Boolean): Raw = obj(
    "id" to id,
    "text" to text,
    "section" to isHeader.takeIf { it },
    "checked" to isChecked.takeUnless { isHeader },
    "quantity" to quantity.takeIf { it > 1 },
    "note" to note,
    "link" to link,
    "priceCents" to priceCents,
    "dueDay" to dueDay,
    "repeat" to repeat?.key,
    "progress" to progress,
    "pinned" to isPinned.takeIf { it },
    "archived" to isArchived.takeIf { it },
    "deleted" to isDeleted.takeIf { it },
    "addedBy" to createdByName.takeUnless { isHeader },
    "addedAt" to createdAtMillis,
    "takenBy" to claimedByName,
    "place" to location?.let { obj("latitude" to it.latitude, "longitude" to it.longitude, "name" to it.name) },
    "photo" to photoPath(id).takeIf { withMedia && thumbnail != null },
    "voice" to voicePath(id).takeIf { withMedia && voiceSeconds != null },
    "voiceSeconds" to voiceSeconds.takeIf { withMedia },
)

/** A piece of finished JSON, so [json] does not quote it again. */
private class Raw(val text: String)

/** An object of the pairs whose value is not null. */
private fun obj(vararg pairs: Pair<String, Any?>): Raw =
    Raw(pairs.filter { it.second != null }.joinToString(",", "{", "}") { (name, value) -> json(name) + ":" + json(value) })

private fun json(value: Any?): String = when (value) {
    null -> "null"
    is Raw -> value.text
    is Number, is Boolean -> value.toString()
    is List<*> -> value.joinToString(",", "[", "]") { json(it) }
    else -> buildString {
        append('"')
        value.toString().forEach { char ->
            when {
                char == '"' -> append("\\\"")
                char == '\\' -> append("\\\\")
                char == '\n' -> append("\\n")
                // Every other control character, written out so the text stays one valid line.
                char < ' ' -> append("\\u%04x".format(char.code))
                else -> append(char)
            }
        }
        append('"')
    }
}
