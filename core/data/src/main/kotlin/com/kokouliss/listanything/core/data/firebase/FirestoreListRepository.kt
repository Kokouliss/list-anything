package com.kokouliss.listanything.core.data.firebase

import android.net.Uri
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import com.kokouliss.listanything.core.data.di.IoDispatcher
import com.kokouliss.listanything.core.domain.model.ActivityKind
import com.kokouliss.listanything.core.domain.model.ImageData
import com.kokouliss.listanything.core.domain.model.ListFeature
import com.kokouliss.listanything.core.domain.model.ListRef
import com.kokouliss.listanything.core.domain.model.SharedList
import com.kokouliss.listanything.core.domain.repository.ListRepository
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

internal fun FirebaseFirestore.lists(spaceId: String): CollectionReference =
    collection(Collections.SPACES).document(spaceId).collection(Collections.LISTS)

internal fun FirebaseFirestore.list(ref: ListRef): DocumentReference = lists(ref.spaceId).document(ref.listId)

internal fun FirebaseFirestore.items(ref: ListRef): CollectionReference = list(ref).collection(Collections.ITEMS)

internal class FirestoreListRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore,
    private val activity: FirestoreActivityRepository,
    private val photoCompressor: PhotoCompressor,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ListRepository {

    override fun observeLists(spaceId: String): Flow<List<SharedList>> =
        db.lists(spaceId).orderBy(Fields.CREATED_AT).snapshots().map { snapshot ->
            snapshot.documents.mapNotNull { it.toSharedList(spaceId) }.filter { !it.isDeleted }
        }

    override fun observeTrash(spaceId: String): Flow<List<SharedList>> =
        db.lists(spaceId).orderBy(Fields.CREATED_AT).snapshots().map { snapshot ->
            snapshot.documents.mapNotNull { it.toSharedList(spaceId) }.filter { it.isDeleted }.sortedByDescending { it.deletedAtMillis }
        }

    // Written on their own, like the background: until the rules that know these fields are published, only they are turned down.
    override suspend fun setTrashed(ref: ListRef, trashed: Boolean) {
        activity.noteList(ref, if (trashed) ActivityKind.LIST_DELETED else ActivityKind.LIST_ADDED)
        db.list(ref)
            .update(Fields.DELETED_AT, if (trashed) FieldValue.serverTimestamp() else FieldValue.delete())
            .logFailure("move list to or from the trash")
    }

    override suspend fun setArchived(ref: ListRef, archived: Boolean) {
        db.list(ref).update(Fields.ARCHIVED, if (archived) true else FieldValue.delete()).logFailure("archive list")
    }

    override fun observeList(ref: ListRef): Flow<SharedList?> =
        db.list(ref).snapshots()
            .map { it.toSharedList(ref.spaceId) }
            .catch { e -> if (e is FirebaseFirestoreException) emit(null) else throw e }

    override suspend fun createList(spaceId: String, name: String, emoji: String, features: Set<ListFeature>) {
        val list = db.lists(spaceId).document()
        list
            .set(
                mapOf(
                    Fields.NAME to name,
                    Fields.EMOJI to emoji,
                    Fields.FEATURES to features.map { it.key },
                    Fields.CREATED_AT to FieldValue.serverTimestamp(),
                ),
            )
            .logFailure("create list")
        activity.noteList(ListRef(spaceId, list.id), ActivityKind.LIST_ADDED)
    }

    override suspend fun updateList(ref: ListRef, name: String, emoji: String) {
        db.list(ref).update(Fields.NAME, name, Fields.EMOJI, emoji).logFailure("update list")
    }

    override suspend fun setGiftForMe(ref: ListRef, enabled: Boolean) {
        val user = auth.requireUser()
        db.list(ref)
            .update(
                Fields.GIFT_FOR_ID, if (enabled) user.uid else FieldValue.delete(),
                Fields.GIFT_FOR_NAME, if (enabled) user.memberName else FieldValue.delete(),
            )
            .logFailure("set wish list")
    }

    override suspend fun updateSettings(ref: ListRef, list: SharedList) {
        db.list(ref).update(list.settingsMap()).logFailure("update list settings")
    }

    // The background and the ageing are written on their own, not with the settings above: until the
    // rules that know these fields are published, only they are turned down, and no other setting.
    override suspend fun setBackgroundColor(ref: ListRef, color: Int?) {
        val list = db.list(ref)
        db.batch()
            .delete(list.backgroundPicture())
            .update(list, Fields.BACKGROUND_COLOR, color ?: FieldValue.delete(), Fields.BACKGROUND_PICTURE, FieldValue.delete())
            .commit()
            .logFailure("set list colour")
    }

    override suspend fun setBackgroundPicture(ref: ListRef, uri: String) {
        // Stored like the photo of an item: one Firestore document, so the same size cap applies.
        val picture = withContext(ioDispatcher) { photoCompressor.compress(Uri.parse(uri)) }
        val list = db.list(ref)
        db.batch()
            .set(list.backgroundPicture(), mapOf(Fields.DATA to Blob.fromBytes(picture.full)))
            .update(list, Fields.BACKGROUND_PICTURE, true, Fields.BACKGROUND_COLOR, FieldValue.delete())
            .commit()
            .logFailure("set list picture")
    }

    override fun observeBackgroundPicture(ref: ListRef): Flow<ImageData?> =
        db.list(ref).backgroundPicture().snapshots()
            .map { snapshot -> snapshot.getBlob(Fields.DATA)?.let { ImageData(it.toBytes()) } }
            .catch { e -> if (e is FirebaseFirestoreException) emit(null) else throw e }

    override suspend fun setShowsAge(ref: ListRef, showsAge: Boolean) {
        // On is the default and is not stored.
        db.list(ref).update(Fields.AGING, if (showsAge) FieldValue.delete() else false).logFailure("set ageing")
    }

    override suspend fun setMuted(ref: ListRef, muted: Boolean) {
        val uid = auth.requireUser().uid
        db.list(ref)
            .update(Fields.MUTED_BY, if (muted) FieldValue.arrayUnion(uid) else FieldValue.arrayRemove(uid))
            .logFailure("mute list")
    }

    override suspend fun announceShopping(ref: ListRef) {
        val user = auth.requireUser()
        db.list(ref)
            .update(
                Fields.SHOPPING,
                mapOf(Fields.BY to user.uid, Fields.NAME to user.memberName, Fields.AT to FieldValue.serverTimestamp()),
            )
            .logFailure("say going shopping")
    }

    override suspend fun copyList(from: ListRef, toSpaceId: String, keepTicks: Boolean, name: String?) {
        try {
            val user = auth.requireUser()
            // Both reads come from the local cache when offline, like deleteList.
            val list = db.list(from).get().await().toSharedList(from.spaceId) ?: return
            val items = db.items(from).get().await().documents.mapNotNull { it.toListItem() }.filter { !it.isDeleted && !it.isArchived }
            val copy = db.lists(toSpaceId).document()
            copy.set(
                list.settingsMap() + mapOf(
                    Fields.NAME to (name ?: list.name),
                    Fields.EMOJI to list.emoji,
                    Fields.CREATED_AT to FieldValue.serverTimestamp(),
                ),
            ).logFailure("copy list")
            // The colour and the ageing go along, in a write of their own like every change to them. A picture stays behind.
            val look = buildMap<String, Any> {
                list.backgroundColor?.let { put(Fields.BACKGROUND_COLOR, it) }
                if (!list.showsAge) put(Fields.AGING, false)
            }
            if (look.isNotEmpty()) copy.update(look).logFailure("copy list look")
            activity.noteList(ListRef(toSpaceId, copy.id), ActivityKind.LIST_ADDED)
            items.chunked(450).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { item ->
                    val fields = item.copy(isChecked = item.isChecked && keepTicks).copyMap(user)
                    batch.set(copy.collection(Collections.ITEMS).document(), fields)
                }
                batch.commit().logFailure("copy items")
            }
        } catch (e: FirebaseFirestoreException) {
            Log.w("ListAnythingSync", "Could not copy list", e)
        }
    }

    override suspend fun deleteList(ref: ListRef) {
        try {
            // The history has it since it went to the trash.
            // Reads from the local cache when offline, so this also works without a connection.
            val items = db.items(ref).get().await().documents.map { it.reference }
            db.deleteItems(items)
            db.list(ref).backgroundPicture().delete().logFailure("delete list picture")
            db.list(ref).delete().logFailure("delete list")
        } catch (e: FirebaseFirestoreException) {
            Log.w("ListAnythingSync", "Could not delete list", e)
        }
    }
}
