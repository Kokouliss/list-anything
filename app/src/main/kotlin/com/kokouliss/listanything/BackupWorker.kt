package com.kokouliss.listanything

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.content.edit
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.kokouliss.listanything.core.data.isBackendConfigured
import com.kokouliss.listanything.core.domain.model.exportJson
import com.kokouliss.listanything.core.domain.model.readAll
import com.kokouliss.listanything.core.domain.repository.AuthRepository
import com.kokouliss.listanything.core.domain.repository.ItemRepository
import com.kokouliss.listanything.core.domain.repository.ListRepository
import com.kokouliss.listanything.core.domain.repository.SpaceRepository
import com.kokouliss.listanything.core.ui.DevicePrefs
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.first

/**
 * Once a week, a copy of every list as one file in the folder chosen under "Sync and backup".
 * It looks once a day, so the first copy comes within a day of choosing the folder.
 */
internal class BackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Dependencies {
        fun spaceRepository(): SpaceRepository
        fun listRepository(): ListRepository
        fun itemRepository(): ItemRepository
        fun authRepository(): AuthRepository
    }

    override suspend fun doWork(): Result {
        val context = applicationContext
        val prefs = DevicePrefs.of(context)
        val folder = prefs.backupFolder?.let(Uri::parse) ?: return Result.success()
        val store = context.getSharedPreferences("backup", Context.MODE_PRIVATE)
        val today = LocalDate.now()
        if (!isBackendConfigured(context) || today.toEpochDay() - store.getLong(KEY_LAST_DAY, 0) < DAYS_BETWEEN) return Result.success()
        return try {
            val dependencies = EntryPointAccessors.fromApplication(context, Dependencies::class.java)
            if (dependencies.authRepository().currentUser.first() == null) return Result.success()
            val text = exportJson(
                readAll(dependencies.spaceRepository(), dependencies.listRepository(), dependencies.itemRepository()),
                System.currentTimeMillis(),
            )
            // shortcut: every copy stays in the folder; delete the oldest here if people's folders fill up.
            val parent = DocumentsContract.buildDocumentUriUsingTree(folder, DocumentsContract.getTreeDocumentId(folder))
            val file = DocumentsContract.createDocument(context.contentResolver, parent, "application/json", "list-anything-$today.json")
                ?: return Result.retry()
            context.contentResolver.openOutputStream(file)?.use { it.write(text.toByteArray()) } ?: return Result.retry()
            store.edit { putLong(KEY_LAST_DAY, today.toEpochDay()) }
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: SecurityException) {
            // The folder was taken away in the phone's settings: the setting shows "Off" again.
            prefs.backupFolder = null
            Result.success()
        } catch (e: Exception) {
            // Offline, or the folder's app did not answer. WorkManager tries again a little later.
            Result.retry()
        }
    }

    companion object {
        private const val KEY_LAST_DAY = "last_day"
        private const val DAYS_BETWEEN = 7

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<BackupWorker>(1, TimeUnit.DAYS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork("backup", ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
