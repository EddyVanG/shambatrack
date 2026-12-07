package com.example.agriapp.notifications

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.agriapp.data.local.dao.ScheduledTaskDao
import com.example.agriapp.data.local.dao.UserCropDao
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import timber.log.Timber

@HiltWorker
class TaskReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val taskDao: ScheduledTaskDao,
    private val userCropDao: UserCropDao,
    private val notificationHelper: NotificationHelper
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val taskId = inputData.getString(KEY_TASK_ID)

        return try {
            if (taskId != null) {
                notifySingleTask(taskId)
            } else {
                notifyTasksDueToday()
            }
            Result.success()
        } catch (t: Throwable) {
            Timber.e(t, "TaskReminderWorker failed")
            Result.retry()
        }
    }

    private suspend fun notifyTasksDueToday() {
        val endOfToday = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 23)
            set(java.util.Calendar.MINUTE, 59)
            set(java.util.Calendar.SECOND, 59)
            set(java.util.Calendar.MILLISECOND, 999)
        }.timeInMillis

        val dueTasks = taskDao.getTasksDueBy(endOfToday)
        for (task in dueTasks) {
            val userCrop = userCropDao.getUserCrop(task.userCropId)
            val cropName = userCrop?.displayName ?: "your crop"
            notificationHelper.showTaskReminder(
                notificationId = task.id.hashCode(),
                title = "Task due: ${task.taskName}",
                message = "For $cropName. Tap to view details."
            )
        }
    }

    private suspend fun notifySingleTask(taskId: String) {
        // 1. Fetch task safely (this method must exist in ScheduledTaskDao)
        val task = taskDao.getTaskById(taskId) ?: return

        // 2. Check if already completed/deleted
        if (task.isCompleted || task.isDeleted) return

        // 3. Fetch crop name safely
        val userCrop = userCropDao.getUserCrop(task.userCropId)
        val cropName = userCrop?.displayName ?: "your crop"

        // 4. Show notification
        notificationHelper.showTaskReminder(
            notificationId = task.id.hashCode(),
            title = "Task due: ${task.taskName}",
            message = "For $cropName. Tap to view details."
        )
    }

    companion object {
        const val KEY_TASK_ID = "task_id"
    }
}