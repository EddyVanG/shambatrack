package com.example.agriapp.data.repository

import androidx.room.withTransaction
import com.example.agriapp.core.util.UserSession
import com.example.agriapp.core.util.UuidProvider
import com.example.agriapp.data.local.AgriDatabase
import com.example.agriapp.data.local.dao.ScheduledTaskDao
import com.example.agriapp.data.local.entity.ScheduledTaskEntity
import com.example.agriapp.data.local.entity.SyncStatus
import com.example.agriapp.data.sync.OutboxWriter
import com.example.agriapp.data.sync.SyncScheduler
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskRepository @Inject constructor(
    private val taskDao: ScheduledTaskDao,
    private val outboxWriter: OutboxWriter,
    private val userSession: UserSession,
    private val database: AgriDatabase,
    private val syncScheduler: SyncScheduler
) {

    fun getTasksForCrop(userCropId: String): Flow<List<ScheduledTaskEntity>> =
        taskDao.getTasksForCrop(userCropId)

    // UPDATED: Removed userSession filter so all tasks show up
    fun getUpcomingTasks(): Flow<List<ScheduledTaskEntity>> =
        taskRepoTasks()

    private fun taskRepoTasks(): Flow<List<ScheduledTaskEntity>> =
        taskDao.getUpcomingTasks()

    // UPDATED: Removed userSession filter
    fun getTasksDueToday(startOfDay: Long, endOfDay: Long): Flow<List<ScheduledTaskEntity>> =
        taskDao.getTasksDueToday(startOfDay, endOfDay)

    // UPDATED: Removed userSession filter
    suspend fun getTasksDueBy(endOfDay: Long): List<ScheduledTaskEntity> =
        taskDao.getTasksDueBy(endOfDay)

    suspend fun scheduleTask(
        userCropId: String,
        taskName: String,
        description: String?,
        dueDate: Long
    ): ScheduledTaskEntity {
        val now = System.currentTimeMillis()
        val entity = ScheduledTaskEntity(
            id = UuidProvider.newId(),
            userCropId = userCropId,
            taskName = taskName,
            description = description,
            dueDate = dueDate,
            isCompleted = false,
            createdAt = now,
            updatedAt = now,
            syncStatus = SyncStatus.PENDING.name,
            isDeleted = false,
            deviceId = outboxWriter.currentDeviceId()
        )

        database.withTransaction {
            taskDao.insert(entity)
            outboxWriter.enqueue("ScheduledTask", entity.id, OutboxWriter.Operation.INSERT, entity)
        }
        syncScheduler.scheduleSync()
        return entity
    }

    suspend fun completeTask(id: String) {
        val existing = taskDao.getTaskById(id) ?: return
        val now = System.currentTimeMillis()
        val completed = existing.copy(
            isCompleted = true,
            completedAt = now,
            updatedAt = now,
            syncStatus = SyncStatus.PENDING.name
        )
        database.withTransaction {
            taskDao.markCompleted(id, now)
            outboxWriter.enqueue("ScheduledTask", id, OutboxWriter.Operation.UPDATE, completed)
        }
        syncScheduler.scheduleSync()
    }

    suspend fun updateTask(entity: ScheduledTaskEntity) {
        val updated = entity.copy(
            updatedAt = System.currentTimeMillis(),
            syncStatus = SyncStatus.PENDING.name
        )
        database.withTransaction {
            taskDao.update(updated)
            outboxWriter.enqueue("ScheduledTask", updated.id, OutboxWriter.Operation.UPDATE, updated)
        }
        syncScheduler.scheduleSync()
    }

    suspend fun deleteTask(id: String) {
        val existing = taskDao.getTaskById(id) ?: return
        val now = System.currentTimeMillis()
        val tombstone = existing.copy(
            isDeleted = true,
            updatedAt = now,
            syncStatus = SyncStatus.PENDING.name
        )
        database.withTransaction {
            taskDao.softDelete(id, now)
            outboxWriter.enqueue("ScheduledTask", id, OutboxWriter.Operation.DELETE, tombstone)
        }
        syncScheduler.scheduleSync()
    }
}