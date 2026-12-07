package com.example.agriapp

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.example.agriapp.core.util.UserSession
import com.example.agriapp.data.local.seed.DatabaseSeeder
import com.example.agriapp.data.sync.SyncScheduler
import com.example.agriapp.notifications.NotificationHelper
import com.example.agriapp.notifications.TaskNotificationScheduler
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltAndroidApp
class AgriApp : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var databaseSeeder: DatabaseSeeder
    @Inject lateinit var notificationHelper: NotificationHelper
    @Inject lateinit var taskScheduler: TaskNotificationScheduler
    @Inject lateinit var userSession: UserSession
    @Inject lateinit var syncScheduler: SyncScheduler

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()

        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }
        Timber.i("AgriApp started")

        // Notification channels (safe to call repeatedly)
        notificationHelper.createChannels()

        // Daily task check
        taskScheduler.scheduleDailyCheck()

        // Seed DB on first launch, restore session, and trigger sync
        appScope.launch {
            try {
                databaseSeeder.seedIfNeeded()
                userSession.loadSession()
                syncScheduler.scheduleSync()
            } catch (t: Throwable) {
                Timber.e(t, "Startup initialization failed")
            }
        }
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .setMinimumLoggingLevel(
                if (BuildConfig.DEBUG) android.util.Log.DEBUG
                else android.util.Log.INFO
            )
            .build()
}