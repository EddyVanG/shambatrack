package com.example.agriapp.notifications

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.agriapp.core.util.UserSession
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
    private val userSession: UserSession,
    private val notificationHelper: NotificationHelper
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            if (userSession.currentUserId() == UserSession.LOCAL_USER_ID) {
                userSession.loadSession()
            }

            val userId = userSession.currentUserId()
            val taskId = inputData.getString(KEY_TASK_ID)

            if (taskId != null) {
                notifySingleTask(taskId, userId)
            } else {
                notifyTasksDueToday(userId)
            }
            Result.success()
        } catch (t: Throwable) {
            Timber.e(t, "TaskReminderWorker failed")
            Result.retry()
        }
    }

    private suspend fun notifyTasksDueToday(userId: String) {
        val endOfToday = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 23)
            set(java.util.Calendar.MINUTE, 59)
            set(java.util.Calendar.SECOND, 59)
            set(java.util.Calendar.MILLISECOND, 999)
        }.timeInMillis

        val dueTasks = taskDao.getTasksDueBy(endOfToday, userId)
        for (task in dueTasks) {
            val userCrop = userCropDao.getUserCrop(task.userCropId) ?: continue
            if (userCrop.userId != userId) continue

            notificationHelper.showTaskReminder(
                notificationId = task.id.hashCode(),
                title = "Task due: ${task.taskName}",
                message = "For ${userCrop.displayName}. Tap to view details."
            )
        }
    }

    private suspend fun notifySingleTask(taskId: String, userId: String) {
        val task = taskDao.getTaskByIdForUser(taskId, userId) ?: return
        if (task.isCompleted || task.isDeleted) return

        val userCrop = userCropDao.getUserCrop(task.userCropId) ?: return
        if (userCrop.userId != userId) return

        notificationHelper.showTaskReminder(
            notificationId = task.id.hashCode(),
            title = "Task due: ${task.taskName}",
            message = "For ${userCrop.displayName}. Tap to view details."
        )
    }

    companion object {
        const val KEY_TASK_ID = "task_id"
    }
}
