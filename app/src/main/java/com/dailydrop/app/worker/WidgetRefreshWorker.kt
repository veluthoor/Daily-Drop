package com.dailydrop.app.worker

import android.content.Context
import android.content.Intent
import androidx.work.*
import com.dailydrop.app.widget.PoopCounterWidgetReceiver
import java.util.concurrent.TimeUnit

class WidgetRefreshWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val refreshIntent = Intent(applicationContext, PoopCounterWidgetReceiver::class.java).apply {
            action = PoopCounterWidgetReceiver.ACTION_REFRESH
        }
        applicationContext.sendBroadcast(refreshIntent)

        return Result.success()
    }

    companion object {
        const val WORK_NAME = "widget_refresh"

        fun schedulePeriodicRefresh(context: Context) {
            val refreshRequest = PeriodicWorkRequestBuilder<WidgetRefreshWorker>(
                5, TimeUnit.MINUTES
            ).build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                refreshRequest
            )
        }
    }
}
