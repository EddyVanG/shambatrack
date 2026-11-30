package com.example.agriapp.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject lateinit var scheduler: TaskNotificationScheduler

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_LOCKED_BOOT_COMPLETED
        ) {
            Timber.i("Boot completed — rescheduling task notifications")
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    // Schedule the daily check again
                    scheduler.scheduleDailyCheck()
                    Timber.i("Daily task check rescheduled after boot")
                } catch (t: Throwable) {
                    Timber.e(t, "Boot reschedule failed")
                }
            }
        }
    }
}