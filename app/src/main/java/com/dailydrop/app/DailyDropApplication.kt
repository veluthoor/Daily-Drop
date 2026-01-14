package com.dailydrop.app

import android.app.Application
import com.dailydrop.app.data.AppDatabase
import com.dailydrop.app.data.UserPreferences
import com.dailydrop.app.repository.PoopRepository
import com.dailydrop.app.worker.MidnightResetWorker
import com.dailydrop.app.worker.SupabaseSyncWorker
import com.dailydrop.app.worker.WidgetRefreshWorker

class DailyDropApplication : Application() {
    val database by lazy { AppDatabase.getDatabase(this) }
    val preferences by lazy { UserPreferences(this) }
    val repository by lazy { PoopRepository(database, preferences) }

    override fun onCreate() {
        super.onCreate()

        // Schedule midnight reset
        MidnightResetWorker.scheduleMidnightReset(this)

        // Schedule periodic widget refresh
        WidgetRefreshWorker.schedulePeriodicRefresh(this)

        // Schedule Supabase sync (only if configured)
        SupabaseSyncWorker.schedule(this)
    }
}
