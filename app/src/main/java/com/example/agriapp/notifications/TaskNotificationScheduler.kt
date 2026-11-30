package com.example.agriapp.notifications

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskNotificationScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {

    fun scheduleForTask(taskId: String, dueDateMillis: Long) {
        val now = System.currentTimeMillis()
        val delay = dueDateMillis - now
        if (delay <= 0) return  // don't schedule for past dates

        // Fire reminder at 8 AM on due date
        val delayMillis = computeDelayToMorning(dueDateMillis)

        val request = OneTimeWorkRequestBuilder<TaskReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(TaskReminderWorker.KEY_TASK_ID to taskId))
            .addTag(tagForTask(taskId))
            .build()

        WorkManager.getInstance(context)
            .enqueueUniqueWork(
                uniqueNameForTask(taskId),
                ExistingWorkPolicy.REPLACE,
                request
            )
    }

    fun cancelForTask(taskId: String) {
        WorkManager.getInstance(context)
            .cancelUniqueWork(uniqueNameForTask(taskId))
    }

    /**
     * Schedules a recurring daily check at 8 AM. Called on app launch.
     */
    fun scheduleDailyCheck() {
        val request = androidx.work.PeriodicWorkRequestBuilder<TaskReminderWorker>(
            24, TimeUnit.HOURS
        )
            .setInitialDelay(computeDelayToNext8Am(), TimeUnit.MILLISECONDS)
            .addTag("daily_task_check")
            .build()

        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(
                "daily_task_check",
                androidx.work.ExistingPeriodicWorkPolicy.KEEP,
                request
            )
    }

    private fun computeDelayToMorning(dueDateMillis: Long): Long {
        val due = java.util.Calendar.getInstance().apply {
            timeInMillis = dueDateMillis
            set(java.util.Calendar.HOUR_OF_DAY, 8)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val target = due.timeInMillis
        val now = System.currentTimeMillis()
        return (target - now).coerceAtLeast(0L)
    }

    private fun computeDelayToNext8Am(): Long {
        val cal = java.util.Calendar.getInstance()
        cal.add(java.util.Calendar.DAY_OF_YEAR, 1)
        cal.set(java.util.Calendar.HOUR_OF_DAY, 8)
        cal.set(java.util.Calendar.MINUTE, 0)
        cal.set(java.util.Calendar.SECOND, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
        return cal.timeInMillis - System.currentTimeMillis()
    }

    private fun uniqueNameForTask(taskId: String) = "task_reminder_$taskId"
    private fun tagForTask(taskId: String) = "task_$taskId"
}