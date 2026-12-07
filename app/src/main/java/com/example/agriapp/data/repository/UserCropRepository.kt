package com.example.agriapp.data.repository

import androidx.room.withTransaction
import com.example.agriapp.core.util.UserSession
import com.example.agriapp.core.util.UuidProvider
import com.example.agriapp.data.local.AgriDatabase
import com.example.agriapp.data.local.dao.CropDao
import com.example.agriapp.data.local.dao.UserCropDao
import com.example.agriapp.data.local.entity.SyncStatus
import com.example.agriapp.data.local.entity.UserCropEntity
import com.example.agriapp.data.sync.OutboxWriter
import com.example.agriapp.data.sync.SyncScheduler
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserCropRepository @Inject constructor(
    private val userCropDao: UserCropDao,
    private val cropDao: CropDao,
    private val outboxWriter: OutboxWriter,
    private val userSession: UserSession,
    private val database: AgriDatabase,
    private val syncScheduler: SyncScheduler
) {

    fun getUserCrops(): Flow<List<UserCropEntity>> =
        userCropDao.getUserCrops(userSession.currentUserId())

    fun getActiveUserCrops(): Flow<List<UserCropEntity>> =
        userCropDao.getActiveUserCrops(userSession.currentUserId())

    fun getUserCropFlow(id: String): Flow<UserCropEntity?> =
        userCropDao.getUserCropFlow(id)

    suspend fun getUserCrop(id: String): UserCropEntity? =
        userCropDao.getUserCrop(id)

    fun getCropProfitSummary() =
        userCropDao.getCropProfitSummary(userSession.currentUserId())

    /**
     * Create a new user crop. Automatically computes expectedHarvestDate
     * from the master crop's growingDays.
     */
    suspend fun createUserCrop(
        cropId: String,
        displayName: String,
        startDate: Long,
        notes: String? = null
    ): UserCropEntity {
        val masterCrop = cropDao.getCropById(cropId)
            ?: error("Crop $cropId not found")

        val now = System.currentTimeMillis()
        val harvestDate = startDate + masterCrop.growingDays * DAY_MS

        val entity = UserCropEntity(
            id = UuidProvider.newId(),
            cropId = cropId,
            userId = userSession.currentUserId(),
            displayName = displayName,
            startDate = startDate,
            expectedHarvestDate = harvestDate,
            status = STATUS_ACTIVE,
            notes = notes,
            updatedAt = now,
            syncStatus = SyncStatus.PENDING.name,
            isDeleted = false,
            deviceId = outboxWriter.currentDeviceId()
        )

        database.withTransaction {
            userCropDao.insert(entity)
            outboxWriter.enqueue("UserCrop", entity.id, OutboxWriter.Operation.INSERT, entity)
        }
        syncScheduler.scheduleSync()

        return entity
    }

    suspend fun updateUserCrop(entity: UserCropEntity) {
        val updated = entity.copy(
            updatedAt = System.currentTimeMillis(),
            syncStatus = SyncStatus.PENDING.name
        )
        database.withTransaction {
            userCropDao.update(updated)
            outboxWriter.enqueue("UserCrop", updated.id, OutboxWriter.Operation.UPDATE, updated)
        }
        syncScheduler.scheduleSync()
    }

    suspend fun deleteUserCrop(id: String) {
        val existing = userCropDao.getUserCrop(id) ?: return
        val now = System.currentTimeMillis()
        database.withTransaction {
            userCropDao.softDelete(id, now)
            val tombstone = existing.copy(
                isDeleted = true,
                syncStatus = SyncStatus.PENDING.name,
                updatedAt = now
            )
            outboxWriter.enqueue("UserCrop", id, OutboxWriter.Operation.DELETE, tombstone)
        }
        syncScheduler.scheduleSync()
    }

    companion object {
        const val STATUS_ACTIVE = "ACTIVE"
        const val STATUS_HARVESTED = "HARVESTED"
        const val STATUS_ARCHIVED = "ARCHIVED"
        private const val DAY_MS = 86_400_000L
    }
}