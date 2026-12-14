package com.kokouliss.listanything.core.domain.repository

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
}
