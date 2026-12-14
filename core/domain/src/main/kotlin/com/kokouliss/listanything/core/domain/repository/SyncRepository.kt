package com.kokouliss.listanything.core.domain.repository

import com.kokouliss.listanything.core.domain.model.BackupSpace
import com.kokouliss.listanything.core.domain.model.ListRef
import kotlinx.coroutines.flow.Flow

/** Whether what was done on this phone has reached the cloud. */
interface SyncRepository {
    /** When everything on this phone was last known to be in the cloud. 0 before the first time. */
    val lastSyncMillis: Flow<Long>

    /**
     * Waits until every change made on this phone has reached the cloud, and notes the time. False
     * when [timeoutMillis] pass first: there is no connection, or the server turned a change down.
     */
    suspend fun sendPending(timeoutMillis: Long = 10_000): Boolean

    /**
     * Throws away the copy of the lists on this phone, so the next start fetches everything again.
     * False, with nothing thrown away, while a change still waits to be sent. The app must restart
     * right after a true: nothing can be read until then.
     */
    suspend fun clearLocalCopy(): Boolean

    /**
     * Adds [spaces], read from a backup file, as new spaces that the signed-in user owns alone, with
     * their lists and items. Nothing that exists is changed. Like every change it is on this phone at
     * once and reaches the cloud when there is a connection. Returns where each item went, by its
     * id in the file, so that its photo and voice note can follow.
     */
    suspend fun restore(spaces: List<BackupSpace>): Map<String, Pair<ListRef, String>>
}
