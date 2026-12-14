package com.kokouliss.listanything.core.data.firebase

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.kokouliss.listanything.core.domain.model.BackupSpace
import com.kokouliss.listanything.core.domain.model.ListRef
import com.kokouliss.listanything.core.domain.repository.SyncRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

@Singleton
internal class FirestoreSyncRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore,
    @ApplicationContext context: Context,
) : SyncRepository {

    private val store = context.getSharedPreferences("sync", Context.MODE_PRIVATE)

    override val lastSyncMillis = MutableStateFlow(store.getLong(KEY_LAST, 0L))

    override suspend fun sendPending(timeoutMillis: Long): Boolean {
        val sent = try {
            withTimeoutOrNull(timeoutMillis) { db.waitForPendingWrites().await() } != null
        } catch (e: FirebaseException) {
            // Signed out halfway, for one.
            Log.w("ListAnythingSync", "Could not wait for the changes to be sent", e)
            false
        }
        if (sent) {
            val now = System.currentTimeMillis()
            store.edit { putLong(KEY_LAST, now) }
            lastSyncMillis.value = now
        }
        return sent
    }

    override suspend fun clearLocalCopy(): Boolean {
        // A change that never left the phone would be lost with the copy.
        if (!sendPending()) return false
        return try {
            db.terminate().await()
            db.clearPersistence().await()
            true
        } catch (e: FirebaseException) {
            Log.w("ListAnythingSync", "Could not clear the copy on this phone", e)
            false
        }
    }

    override suspend fun restore(spaces: List<BackupSpace>): Map<String, Pair<ListRef, String>> {
        val user = auth.requireUser()
        val places = mutableMapOf<String, Pair<ListRef, String>>()
        spaces.forEach { backup ->
            val space = db.newSpace(user, backup.name)
            backup.lists.forEach { (list, items) ->
                val copy = db.lists(space.id).document()
                copy.set(
                    list.settingsMap() + buildMap {
                        put(Fields.NAME, list.name)
                        put(Fields.EMOJI, list.emoji)
                        put(Fields.CREATED_AT, FieldValue.serverTimestamp())
                        list.backgroundColor?.let { put(Fields.BACKGROUND_COLOR, it) }
                        if (list.isArchived) put(Fields.ARCHIVED, true)
                    },
                ).logFailure("restore list")
                val ref = ListRef(space.id, copy.id)
                items.chunked(450).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { item ->
                        val row = copy.collection(Collections.ITEMS).document()
                        // A copy leaves a put-away section behind; a backup brings it back put away.
                        batch.set(row, item.copyMap(user) + if (item.isArchived) mapOf(Fields.ARCHIVED to true) else emptyMap())
                        places[item.id] = ref to row.id
                    }
                    batch.commit().logFailure("restore items")
                }
            }
        }
        return places
    }

    private companion object {
        const val KEY_LAST = "last"
    }
}
