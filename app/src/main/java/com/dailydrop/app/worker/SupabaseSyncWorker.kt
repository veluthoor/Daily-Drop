package com.dailydrop.app.worker

import android.content.Context
import android.util.Log
import androidx.work.*
import com.dailydrop.app.data.AppDatabase
import com.dailydrop.app.data.UserPreferences
import com.dailydrop.app.network.SupabaseClient
import com.dailydrop.app.repository.PoopRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class SupabaseSyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    companion object {
        private const val TAG = "SupabaseSyncWorker"
        private const val WORK_NAME = "supabase_sync"
        private const val SYNC_INTERVAL_MINUTES = 5L

        fun schedule(context: Context) {
            // Only schedule if Supabase is configured
            if (!SupabaseClient.isConfigured()) {
                Log.d(TAG, "Supabase not configured, skipping sync worker schedule")
                return
            }

            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val syncRequest = PeriodicWorkRequestBuilder<SupabaseSyncWorker>(
                SYNC_INTERVAL_MINUTES, TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    WorkRequest.MIN_BACKOFF_MILLIS,
                    TimeUnit.MILLISECONDS
                )
                .build()

            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(
                    WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    syncRequest
                )

            Log.d(TAG, "Scheduled Supabase sync worker")
        }

        fun cancelSync(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
            Log.d(TAG, "Cancelled Supabase sync worker")
        }

        fun syncNow(context: Context) {
            if (!SupabaseClient.isConfigured()) {
                Log.d(TAG, "Supabase not configured, skipping immediate sync")
                return
            }

            val syncRequest = OneTimeWorkRequestBuilder<SupabaseSyncWorker>()
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()

            WorkManager.getInstance(context).enqueue(syncRequest)
            Log.d(TAG, "Triggered immediate Supabase sync")
        }
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            if (!SupabaseClient.isConfigured()) {
                Log.d(TAG, "Supabase not configured, skipping sync")
                return@withContext Result.success()
            }

            Log.d(TAG, "Starting Supabase sync...")

            val database = AppDatabase.getDatabase(applicationContext)
            val preferences = UserPreferences(applicationContext)
            val repository = PoopRepository(database, preferences)

            // Sync data from Supabase
            repository.syncFromSupabase()

            Log.d(TAG, "Supabase sync completed successfully")
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Supabase sync failed", e)

            // Retry on failure
            if (runAttemptCount < 3) {
                Result.retry()
            } else {
                Result.failure()
            }
        }
    }
}
