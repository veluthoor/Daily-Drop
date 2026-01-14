package com.dailydrop.app.worker

import android.content.Context
import android.content.Intent
import androidx.work.*
import com.dailydrop.app.DailyDropApplication
import com.dailydrop.app.widget.PoopCounterWidgetReceiver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

class MidnightResetWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val app = applicationContext as DailyDropApplication

        // Clean up old data
        app.repository.cleanupOldData()

        // Refresh widgets
        val refreshIntent = Intent(applicationContext, PoopCounterWidgetReceiver::class.java).apply {
            action = PoopCounterWidgetReceiver.ACTION_REFRESH
        }
        applicationContext.sendBroadcast(refreshIntent)

        // Schedule next day's reset
        scheduleMidnightReset(applicationContext)

        Result.success()
    }

    companion object {
        const val WORK_NAME = "midnight_reset"

        fun scheduleMidnightReset(context: Context) {
            val now = LocalDateTime.now()
            val midnight = LocalDateTime.of(now.toLocalDate().plusDays(1), LocalTime.MIDNIGHT)
            val delayMillis = Duration.between(now, midnight).toMillis()

            val resetRequest = OneTimeWorkRequestBuilder<MidnightResetWorker>()
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                resetRequest
            )
        }
    }
}
