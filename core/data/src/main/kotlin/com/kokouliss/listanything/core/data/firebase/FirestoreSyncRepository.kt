package com.kokouliss.listanything.core.data.firebase

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import com.google.firebase.FirebaseException
import com.google.firebase.firestore.FirebaseFirestore
import com.kokouliss.listanything.core.domain.repository.SyncRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

@Singleton
internal class FirestoreSyncRepository @Inject constructor(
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

    private companion object {
        const val KEY_LAST = "last"
    }
}
