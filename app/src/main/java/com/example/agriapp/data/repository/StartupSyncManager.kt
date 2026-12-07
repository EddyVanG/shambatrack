package com.example.agriapp.data.repository

import androidx.room.withTransaction
import com.example.agriapp.core.util.UserSession
import com.example.agriapp.data.local.AgriDatabase
import com.example.agriapp.data.local.dao.ActivityLogDao
import com.example.agriapp.data.local.dao.OutboxDao
import com.example.agriapp.data.local.dao.SaleDao
import com.example.agriapp.data.local.dao.ScheduledTaskDao
import com.example.agriapp.data.local.dao.UserCropDao
import com.example.agriapp.data.local.entity.SyncStatus
import com.example.agriapp.data.sync.OutboxWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StartupSyncManager @Inject constructor(
    private val db: AgriDatabase,
    private val userSession: UserSession,
    private val userCropDao: UserCropDao,
    private val activityLogDao: ActivityLogDao,
    private val saleDao: SaleDao,
    private val scheduledTaskDao: ScheduledTaskDao,
    private val outboxDao: OutboxDao,
    private val outboxWriter: OutboxWriter
) {
    suspend fun claimLocalData() = withContext(Dispatchers.IO) {
        val newUserId = userSession.currentUserId()
        if (newUserId == UserSession.LOCAL_USER_ID || newUserId.isBlank()) return@withContext

        val now = System.currentTimeMillis()
        db.withTransaction {
            val localCrops = userCropDao.getAllForUserOnce(UserSession.LOCAL_USER_ID)
            for (crop in localCrops) {
                val claimedCrop = crop.copy(
                    userId = newUserId,
                    syncStatus = SyncStatus.PENDING.name,
                    updatedAt = now
                )
                userCropDao.update(claimedCrop)
                outboxDao.deleteForEntity("UserCrop", claimedCrop.id)
                outboxWriter.enqueue(
                    entityType = "UserCrop",
                    entityLocalId = claimedCrop.id,
                    operation = if (claimedCrop.isDeleted) OutboxWriter.Operation.DELETE else OutboxWriter.Operation.INSERT,
                    payload = claimedCrop
                )

                for (activity in activityLogDao.getAllForCropOnce(claimedCrop.id)) {
                    val pendingActivity = activity.copy(syncStatus = SyncStatus.PENDING.name, updatedAt = now)
                    activityLogDao.update(pendingActivity)
                    outboxDao.deleteForEntity("ActivityLog", pendingActivity.id)
                    outboxWriter.enqueue(
                        entityType = "ActivityLog",
                        entityLocalId = pendingActivity.id,
                        operation = if (pendingActivity.isDeleted) OutboxWriter.Operation.DELETE else OutboxWriter.Operation.INSERT,
                        payload = pendingActivity
                    )
                }

                for (sale in saleDao.getAllForCropOnce(claimedCrop.id)) {
                    val pendingSale = sale.copy(syncStatus = SyncStatus.PENDING.name, updatedAt = now)
                    saleDao.update(pendingSale)
                    outboxDao.deleteForEntity("Sale", pendingSale.id)
                    outboxWriter.enqueue(
                        entityType = "Sale",
                        entityLocalId = pendingSale.id,
                        operation = if (pendingSale.isDeleted) OutboxWriter.Operation.DELETE else OutboxWriter.Operation.INSERT,
                        payload = pendingSale
                    )
                }

                for (task in scheduledTaskDao.getAllForCropOnce(claimedCrop.id)) {
                    val pendingTask = task.copy(syncStatus = SyncStatus.PENDING.name, updatedAt = now)
                    scheduledTaskDao.update(pendingTask)
                    outboxDao.deleteForEntity("ScheduledTask", pendingTask.id)
                    outboxWriter.enqueue(
                        entityType = "ScheduledTask",
                        entityLocalId = pendingTask.id,
                        operation = if (pendingTask.isDeleted) OutboxWriter.Operation.DELETE else OutboxWriter.Operation.INSERT,
                        payload = pendingTask
                    )
                }
            }
        }
    }
}