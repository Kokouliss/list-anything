package com.kokouliss.listanything.core.domain.model

import com.kokouliss.listanything.core.domain.repository.ItemRepository
import com.kokouliss.listanything.core.domain.repository.ListRepository
import com.kokouliss.listanything.core.domain.repository.SpaceRepository
import kotlinx.coroutines.flow.first

/** A space with its lists and their items, as read for an export. */
data class ExportedSpace(val space: Space, val lists: List<Pair<SharedList, List<ListItem>>>)

/** Everything the signed-in person can see, read once. Lists in the trash are left out. */
suspend fun readAll(spaces: SpaceRepository, lists: ListRepository, items: ItemRepository): List<ExportedSpace> =
    spaces.observeSpaces().first().map { space ->
        ExportedSpace(space, lists.observeLists(space.id).first().map { list -> list to items.observeItems(ListRef(space.id, list.id)).first() })
    }

/**
 * [spaces] as one JSON text a person can keep or read into another program: every space, list and
 * item with its words, ticks, dates and details. Photos, voice notes, drawings and the chat are not in it.
 */
fun exportJson(spaces: List<ExportedSpace>, exportedAtMillis: Long): String = obj(
    "app" to "List Anything",
    "format" to 1,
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
                    "items" to items.sortedBy { it.sortKey }.map { it.toJson() },
                )
            },
        )
    },
).text

private fun ListItem.toJson(): Raw = obj(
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
