package com.dailydrop.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.app.PendingIntent
import android.widget.RemoteViews
import com.dailydrop.app.R
import com.dailydrop.app.DailyDropApplication
import com.dailydrop.app.repository.getEmojiForCount
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.firstOrNull

class PoopCounterWidgetReceiver : AppWidgetProvider() {

    companion object {
        const val ACTION_INCREMENT = "com.dailydrop.app.ACTION_INCREMENT"
        const val ACTION_REFRESH = "com.dailydrop.app.ACTION_REFRESH"
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)

        when (intent.action) {
            ACTION_INCREMENT -> {
                handleIncrement(context)
            }
            ACTION_REFRESH -> {
                refreshAllWidgets(context)
            }
        }
    }

    private fun handleIncrement(context: Context) {
        val app = context.applicationContext as DailyDropApplication
        CoroutineScope(Dispatchers.IO).launch {
            app.repository.incrementCount()
            refreshAllWidgets(context)
        }
    }

    private fun refreshAllWidgets(context: Context) {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val appWidgetIds = appWidgetManager.getAppWidgetIds(
            android.content.ComponentName(context, PoopCounterWidgetReceiver::class.java)
        )
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    private fun updateWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int
    ) {
        val app = context.applicationContext as DailyDropApplication

        CoroutineScope(Dispatchers.IO).launch {
            val counts = app.repository.getTodaysCounts().firstOrNull() ?: emptyList()

            val views = RemoteViews(context.packageName, R.layout.widget_poop_counter)

            // Set up click to increment
            val incrementIntent = Intent(context, PoopCounterWidgetReceiver::class.java).apply {
                action = ACTION_INCREMENT
            }
            val incrementPendingIntent = PendingIntent.getBroadcast(
                context,
                0,
                incrementIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_content, incrementPendingIntent)

            // Build counts text with emojis!
            val countsText = if (counts.isEmpty()) {
                "No data yet 😴\nTap to add your first!"
            } else {
                counts.joinToString("\n") {
                    val emoji = getEmojiForCount(it.count)
                    "$emoji ${it.displayName}: ${it.count} 💩"
                }
            }

            views.setTextViewText(R.id.widget_counts, countsText)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
