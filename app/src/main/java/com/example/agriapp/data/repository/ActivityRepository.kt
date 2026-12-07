package com.example.agriapp.data.repository

import androidx.room.withTransaction
import com.example.agriapp.core.util.UuidProvider
import com.example.agriapp.data.local.AgriDatabase
import com.example.agriapp.data.local.dao.ActivityLogDao
import com.example.agriapp.data.local.dao.CategorySum
import com.example.agriapp.data.local.entity.ActivityLogEntity
import com.example.agriapp.data.local.entity.SyncStatus
import com.example.agriapp.data.sync.OutboxWriter
import com.example.agriapp.data.sync.SyncScheduler
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ActivityRepository @Inject constructor(
    private val activityLogDao: ActivityLogDao,
    private val outboxWriter: OutboxWriter,
    private val database: AgriDatabase,
    private val syncScheduler: SyncScheduler
) {

    fun getActivities(userCropId: String): Flow<List<ActivityLogEntity>> =
        activityLogDao.getActivitiesForCrop(userCropId)

    fun getTotalCost(userCropId: String): Flow<Double> =
        activityLogDao.getTotalCost(userCropId)

    fun getCostByCategory(userCropId: String): Flow<List<CategorySum>> =
        activityLogDao.getCostByCategory(userCropId)

    suspend fun getActivity(id: String): ActivityLogEntity? =
        activityLogDao.getActivity(id)

    suspend fun logActivity(
        userCropId: String,
        activityName: String,
        activityType: String,
        category: String,
        cost: Double,
        date: Long,
        notes: String? = null
    ): ActivityLogEntity {
        val now = System.currentTimeMillis()
        val entity = ActivityLogEntity(
            id = UuidProvider.newId(),
            userCropId = userCropId,
            activityName = activityName,
            activityType = activityType,
            category = category,
            cost = cost,
            date = date,
            notes = notes,
            updatedAt = now,
            syncStatus = SyncStatus.PENDING.name,
            isDeleted = false,
            deviceId = outboxWriter.currentDeviceId()
        )

        database.withTransaction {
            activityLogDao.insert(entity)
            outboxWriter.enqueue("ActivityLog", entity.id, OutboxWriter.Operation.INSERT, entity)
        }
        syncScheduler.scheduleSync()

        return entity
    }

    suspend fun updateActivity(entity: ActivityLogEntity) {
        val updated = entity.copy(
            updatedAt = System.currentTimeMillis(),
            syncStatus = SyncStatus.PENDING.name
        )
        database.withTransaction {
            activityLogDao.update(updated)
            outboxWriter.enqueue("ActivityLog", updated.id, OutboxWriter.Operation.UPDATE, updated)
        }
        syncScheduler.scheduleSync()
    }

    suspend fun deleteActivity(id: String) {
        val existing = activityLogDao.getActivity(id) ?: return
        val now = System.currentTimeMillis()
        database.withTransaction {
            activityLogDao.softDelete(id, now)
            val tombstone = existing.copy(
                isDeleted = true,
                syncStatus = SyncStatus.PENDING.name,
                updatedAt = now
            )
            outboxWriter.enqueue("ActivityLog", id, OutboxWriter.Operation.DELETE, tombstone)
        }
        syncScheduler.scheduleSync()
    }
}