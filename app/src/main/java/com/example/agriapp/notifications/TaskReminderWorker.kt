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
import java.util.Calendar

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
                notifyAllTasksDueToday()
            }
            Result.success()
        } catch (t: Throwable) {
            Timber.e(t, "TaskReminderWorker failed")
            Result.retry()
        }
    }

    private suspend fun notifySingleTask(taskId: String) {
        val task = taskDao.getTaskById(taskId) ?: return
        if (task.isCompleted || task.isDeleted) return

        val userCrop = userCropDao.getUserCrop(task.userCropId)
        val cropName = userCrop?.displayName ?: "your crop"

        notificationHelper.showTaskReminder(
            notificationId = task.id.hashCode(),
            title = "Task due: ${task.taskName}",
            message = "For $cropName. Tap to view details."
        )
    }

    private suspend fun notifyAllTasksDueToday() {
        val (start, end) = todayBounds()
        // Use a broad user filter — every task due today gets notified
        val users = userCropDao.getAllUserIdsForTasks()
        users.forEach { userId ->
            val tasks = taskDao.getTasksDueBy(userId, end)
            tasks.filter { it.dueDate in start until end }.forEach { task ->
                val userCrop = userCropDao.getUserCrop(task.userCropId)
                notificationHelper.showTaskReminder(
                    notificationId = task.id.hashCode(),
                    title = "Task due today: ${task.taskName}",
                    message = "For ${userCrop?.displayName ?: "your crop"}"
                )
            }
        }
    }

    private fun todayBounds(): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
        val start = cal.timeInMillis
        cal.add(Calendar.DAY_OF_YEAR, 1)
        val end = cal.timeInMillis
        return start to end
    }

    companion object {
        const val KEY_TASK_ID = "task_id"
    }
}