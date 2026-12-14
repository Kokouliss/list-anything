package com.kokouliss.listanything.core.domain.model

/** One list inside a space: groceries, places to eat, things to do. */
data class SharedList(
    val id: String,
    val spaceId: String,
    val name: String,
    val emoji: String,
    /**
     * Set on a wish list by the person the gifts are for. That person's app then hides who said
     * "I'll take this", so the gift stays a surprise.
     */
    val giftForId: String? = null,
    val giftForName: String? = null,
    /**
     * How long a deleted item stays at the bottom of the list, where anyone can bring it back.
     * 0 deletes it right away, [KEEP_DELETED_FOREVER] keeps it until someone removes it.
     */
    val keepDeletedSeconds: Long = 0,
    /** What the items of this list can have. A grocery list needs no map pin or "I'll take this". */
    val features: Set<ListFeature> = DEFAULT_FEATURES,
    val checkedPlacement: CheckedPlacement = CheckedPlacement.BOTTOM,
    /** Checked items are removed by themselves this long after they were checked. 0 never removes them. */
    val clearCheckedSeconds: Long = 0,
    val sort: ListSort = ListSort.MANUAL,
    /** ISO 4217 code of the prices on this list. */
    val currency: String = "EUR",
    /** Members who want no notifications about this list. */
    val mutedBy: Set<String> = emptySet(),
    /** When someone last said "I'm going shopping" with this list, and who. */
    val shoppingAtMillis: Long? = null,
    val shoppingByName: String? = null,
    /** A colour for the page of the list, as ARGB, the same for everyone in the space. Null leaves the paper as it is. */
    val backgroundColor: Int? = null,
    /** A picture lies behind the page, stored next to the list. A list has a colour or a picture, not both. */
    val hasPicture: Boolean = false,
    /** Open items show how long they have waited. */
    val showsAge: Boolean = true,
    /** Put away for everyone in the space: off the page of lists until someone brings it back. */
    val isArchived: Boolean = false,
    /** When the list was thrown away. Set while it waits in the trash of its space. */
    val deletedAtMillis: Long? = null,
) {
    val isDeleted: Boolean get() = deletedAtMillis != null

    /** What the list is set up for, read from its features. A mix nobody named counts as everything. */
    val kind: ListKind get() = ListKind.entries.firstOrNull { it.features == features } ?: ListKind.EVERYTHING
}

/** How long "I'm going shopping" cannot be sent again for a list, so one trip tells the space once. */
const val SHOPPING_QUIET_MILLIS = 30 * 60_000L

const val KEEP_DELETED_FOREVER = -1L

/** [key] is what the database stores, so renaming an entry does not change saved lists. */
enum class ListFeature(val key: String) {
    QUANTITY("quantity"),
    PRICE("price"),
    LINK("link"),
    DUE_DATE("due"),
    PLACE("place"),
    PHOTO("photo"),
    VOICE("voice"),
    CLAIM("claim"),
    VOTE("vote"),

    /** The due day is shown as days left or days since: a list of birthdays, trips and other days to count. */
    COUNTDOWN("countdown"),
}

/** A list thrown away stays in the trash of its space this long, then goes for good. */
const val TRASH_DAYS = 30

/** The lists in the trash whose [TRASH_DAYS] are over. */
fun List<SharedList>.expiredTrash(nowMillis: Long): List<SharedList> =
    filter { list -> list.deletedAtMillis?.let { it + TRASH_DAYS * 86_400_000L <= nowMillis } == true }

/** What a list has when nobody chose: all but the votes and the counting of days, which a list gets only when someone turns them on. */
val DEFAULT_FEATURES: Set<ListFeature> = ListFeature.entries.toSet() - ListFeature.VOTE - ListFeature.COUNTDOWN

/** This list with [features]. A list that stops using votes cannot stay ordered by them. */
fun SharedList.withFeatures(features: Set<ListFeature>): SharedList =
    copy(features = features, sort = if (sort == ListSort.VOTES && ListFeature.VOTE !in features) ListSort.MANUAL else sort)

/** Ready-made feature sets for the kinds of list people make, with the icon a new one starts with. */
enum class ListKind(val emoji: String, val features: Set<ListFeature>) {
    SHOPPING("🛒", setOf(ListFeature.QUANTITY, ListFeature.PRICE, ListFeature.LINK, ListFeature.PHOTO, ListFeature.VOICE)),
    TODO("✅", setOf(ListFeature.DUE_DATE, ListFeature.LINK, ListFeature.PHOTO, ListFeature.VOICE)),
    WISH_LIST("🎁", setOf(ListFeature.PRICE, ListFeature.LINK, ListFeature.PHOTO, ListFeature.CLAIM)),
    PLACES("✈️", setOf(ListFeature.PLACE, ListFeature.LINK, ListFeature.PHOTO, ListFeature.VOICE)),
    NOTES("💡", emptySet()),
    DATES("🎂", setOf(ListFeature.DUE_DATE, ListFeature.COUNTDOWN, ListFeature.PHOTO)),
    EVERYTHING("📝", DEFAULT_FEATURES),
}

enum class CheckedPlacement(val key: String) { BOTTOM("bottom"), IN_PLACE("inPlace"), HIDDEN("hidden") }

enum class ListSort(val key: String) {
    MANUAL("manual"),
    ALPHABETICAL("alpha"),
    DUE_DATE("due"),
    VOTES("votes"),
    NEWEST("newest"),
    PERSON("person"),
}

/** Address of a list. Items are always reached through their list. */
data class ListRef(
    val spaceId: String,
    val listId: String,
)
