package com.kokouliss.listanything.core.domain.repository

import com.kokouliss.listanything.core.domain.model.ImageData
import com.kokouliss.listanything.core.domain.model.ListFeature
import com.kokouliss.listanything.core.domain.model.ListRef
import com.kokouliss.listanything.core.domain.model.SharedList
import kotlinx.coroutines.flow.Flow

/** The lists inside a space. Every member of the space can read and change them. */
interface ListRepository {
    fun observeLists(spaceId: String): Flow<List<SharedList>>

    /** Emits null once the list is deleted or the user loses access to its space. */
    fun observeList(ref: ListRef): Flow<SharedList?>

    suspend fun createList(spaceId: String, name: String, emoji: String, features: Set<ListFeature>)

    suspend fun updateList(ref: ListRef, name: String, emoji: String)

    /**
     * Turns the list into a wish list for the signed-in user, whose app then hides who takes
     * which item, or back into a normal list.
     */
    suspend fun setGiftForMe(ref: ListRef, enabled: Boolean)

    /** Saves the settings of [list]: features, checked items, sort, currency and how long deleted items stay. */
    suspend fun updateSettings(ref: ListRef, list: SharedList)

    /**
     * Gives the page of the list a colour (ARGB) for everyone in the space, or with null its plain
     * paper back. A picture behind it goes.
     */
    suspend fun setBackgroundColor(ref: ListRef, color: Int?)

    /**
     * Puts the picture at [uri] behind the page of the list for everyone in the space, in place of
     * a colour. Throws when the picture cannot be read.
     */
    suspend fun setBackgroundPicture(ref: ListRef, uri: String)

    /** The picture behind the page of the list. Null while it has not reached this device. */
    fun observeBackgroundPicture(ref: ListRef): Flow<ImageData?>

    /** Open items show how long they have waited, or stop showing it, for everyone in the space. */
    suspend fun setShowsAge(ref: ListRef, showsAge: Boolean)

    /** Turns notifications about the list off, or on again, for the signed-in user. */
    suspend fun setMuted(ref: ListRef, muted: Boolean)

    /**
     * Notes on the list that the signed-in user is going shopping now. firebase/functions then
     * tells everyone else in the space at once.
     */
    suspend fun announceShopping(ref: ListRef)

    /**
     * Makes a copy of the list, with its settings and items, in another space the user is a member
     * of. Photos, voice notes, the picture behind the page, who checked what and who takes what
     * stay behind.
     */
    suspend fun copyList(from: ListRef, toSpaceId: String, keepTicks: Boolean = true, name: String? = null)

    /** The lists of the space that wait in its trash, newest first. [observeLists] leaves them out. */
    fun observeTrash(spaceId: String): Flow<List<SharedList>>

    /** Moves the list to the trash of its space, where it stays for `TRASH_DAYS`, or with [trashed] false brings it back. */
    suspend fun setTrashed(ref: ListRef, trashed: Boolean)

    /** Puts the list away for everyone in the space, or brings it back. */
    suspend fun setArchived(ref: ListRef, archived: Boolean)

    /** Deletes the list for good, together with its items, their photos and the picture behind its page. */
    suspend fun deleteList(ref: ListRef)
}
