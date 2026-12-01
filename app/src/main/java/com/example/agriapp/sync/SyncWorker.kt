package com.example.agriapp.data.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.agriapp.core.util.UserSession
import com.example.agriapp.data.local.dao.*
import com.example.agriapp.data.local.entity.*
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val supabase: SupabaseClient,
    private val outboxDao: OutboxDao,
    private val userCropDao: UserCropDao,
    private val activityLogDao: ActivityLogDao,
    private val saleDao: SaleDao,
    private val scheduledTaskDao: ScheduledTaskDao,
    private val marketPriceDao: MarketPriceDao,
    private val userSession: UserSession
) : CoroutineWorker(appContext, workerParams) {

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun doWork(): Result {
        val userId = userSession.currentUserId()

        try {
            pullMarketPrices()

            if (userId != "local_user" && userId.isNotBlank()) {
                val pendingItems = outboxDao.getPendingBatch(limit = 50, maxRetries = 5)
                for (item in pendingItems) {
                    try {
                        when (item.entityType) {
                            "UserCrop" -> syncUserCrop(item, userId)
                            "ActivityLog" -> syncActivityLog(item)
                            "Sale" -> syncSale(item)
                            "ScheduledTask" -> syncScheduledTask(item)
                            else -> outboxDao.delete(item.id)
                        }
                        outboxDao.delete(item.id)
                    } catch (e: Exception) {
                        e.printStackTrace()
                        outboxDao.incrementRetry(item.id, e.message ?: "Unknown sync error")
                    }
                }

                pullUserCrops(userId)
                pullActivities(userId)
                pullSales(userId)
                pullTasks(userId)
            }

            if (outboxDao.countPending(maxRetries = 5) > 0) {
                return Result.retry()
            }

            return Result.success()

        } catch (e: Exception) {
            e.printStackTrace()
            return Result.retry()
        }
    }

    private suspend fun pullMarketPrices() {
        try {
            val remotePrices = supabase.from("market_prices").select().decodeList<MarketPriceRemoteModel>()
            if (remotePrices.isNotEmpty()) {
                marketPriceDao.upsertAll(remotePrices.map { remote ->
                    MarketPriceEntity(
                        id = remote.id, cropId = remote.cropId, year = remote.year, month = remote.month,
                        averagePrice = remote.averagePrice, region = remote.region, source = remote.source,
                        updatedAt = remote.updatedAt, syncStatus = "SYNCED", isDeleted = remote.isDeleted
                    )
                })
            }
        } catch (e: Exception) { e.printStackTrace() }
    }

    private suspend fun syncUserCrop(item: OutboxEntity, userId: String) {
        val entity = json.decodeFromString<UserCropEntity>(item.payloadJson)
        if (item.operation == OutboxWriter.Operation.DELETE.name) {
            supabase.from("user_crops").delete { filter { eq("id", entity.id) } }
        } else {
            supabase.from("user_crops").upsert(UserCropRemoteModel(
                id = entity.id, userId = userId, cropId = entity.cropId, displayName = entity.displayName,
                startDate = entity.startDate, expectedHarvestDate = entity.expectedHarvestDate,
                status = entity.status, notes = entity.notes, updatedAt = entity.updatedAt,
                isDeleted = entity.isDeleted, deviceId = entity.deviceId
            ))
        }
    }

    private suspend fun pullUserCrops(userId: String) {
        val remoteCrops = supabase.from("user_crops").select { filter { eq("user_id", userId) } }.decodeList<UserCropRemoteModel>()
        for (remote in remoteCrops) {
            val local = userCropDao.getUserCrop(remote.id)
            if (local == null) {
                userCropDao.insert(UserCropEntity(
                    id = remote.id, cropId = remote.cropId, userId = remote.userId,
                    displayName = remote.displayName, startDate = remote.startDate,
                    expectedHarvestDate = remote.expectedHarvestDate, status = remote.status,
                    notes = remote.notes, remoteId = remote.id, updatedAt = remote.updatedAt,
                    syncStatus = "SYNCED", isDeleted = remote.isDeleted, deviceId = remote.deviceId
                ))
            } else if (local.syncStatus != "PENDING" && local.syncStatus != "CONFLICT") {
                userCropDao.update(local.copy(
                    displayName = remote.displayName, startDate = remote.startDate,
                    expectedHarvestDate = remote.expectedHarvestDate, status = remote.status,
                    notes = remote.notes, updatedAt = remote.updatedAt,
                    isDeleted = remote.isDeleted, syncStatus = "SYNCED"
                ))
            }
        }
    }

    private suspend fun syncActivityLog(item: OutboxEntity) {
        val entity = json.decodeFromString<ActivityLogEntity>(item.payloadJson)
        if (item.operation == OutboxWriter.Operation.DELETE.name) {
            supabase.from("activity_logs").delete { filter { eq("id", entity.id) } }
        } else {
            supabase.from("activity_logs").upsert(ActivityLogRemoteModel(
                id = entity.id, userCropId = entity.userCropId, activityName = entity.activityName,
                activityType = entity.activityType, category = entity.category, cost = entity.cost,
                date = entity.date, notes = entity.notes, updatedAt = entity.updatedAt,
                isDeleted = entity.isDeleted, deviceId = entity.deviceId
            ))
        }
    }

    private suspend fun pullActivities(userId: String) {
        val remoteActivities = supabase.from("activity_logs").select().decodeList<ActivityLogRemoteModel>()
        for (remote in remoteActivities) {
            val local = activityLogDao.getActivity(remote.id)
            if (local == null) {
                activityLogDao.insert(ActivityLogEntity(
                    id = remote.id, userCropId = remote.userCropId, activityName = remote.activityName,
                    activityType = remote.activityType, category = remote.category, cost = remote.cost,
                    date = remote.date, notes = remote.notes, remoteId = remote.id, updatedAt = remote.updatedAt,
                    syncStatus = "SYNCED", isDeleted = remote.isDeleted, deviceId = remote.deviceId
                ))
            } else if (local.syncStatus != "PENDING" && local.syncStatus != "CONFLICT") {
                activityLogDao.update(local.copy(
                    activityName = remote.activityName, activityType = remote.activityType,
                    category = remote.category, cost = remote.cost, date = remote.date, notes = remote.notes,
                    updatedAt = remote.updatedAt, isDeleted = remote.isDeleted, syncStatus = "SYNCED"
                ))
            }
        }
    }

    private suspend fun syncSale(item: OutboxEntity) {
        val entity = json.decodeFromString<SaleEntity>(item.payloadJson)
        if (item.operation == OutboxWriter.Operation.DELETE.name) {
            supabase.from("sales").delete { filter { eq("id", entity.id) } }
        } else {
            supabase.from("sales").upsert(SaleRemoteModel(
                id = entity.id, userCropId = entity.userCropId, quantity = entity.quantity, unit = entity.unit,
                pricePerUnit = entity.pricePerUnit, totalAmount = entity.totalAmount, date = entity.date,
                buyer = entity.buyer, notes = entity.notes, updatedAt = entity.updatedAt,
                isDeleted = entity.isDeleted, deviceId = entity.deviceId
            ))
        }
    }

    private suspend fun pullSales(userId: String) {
        val remoteSales = supabase.from("sales").select().decodeList<SaleRemoteModel>()
        for (remote in remoteSales) {
            val local = saleDao.getSale(remote.id)
            if (local == null) {
                saleDao.insert(SaleEntity(
                    id = remote.id, userCropId = remote.userCropId, quantity = remote.quantity,
                    unit = remote.unit, pricePerUnit = remote.pricePerUnit, totalAmount = remote.totalAmount,
                    date = remote.date, buyer = remote.buyer, notes = remote.notes, remoteId = remote.id,
                    updatedAt = remote.updatedAt, syncStatus = "SYNCED", isDeleted = remote.isDeleted, deviceId = remote.deviceId
                ))
            } else if (local.syncStatus != "PENDING" && local.syncStatus != "CONFLICT") {
                saleDao.update(local.copy(
                    quantity = remote.quantity, unit = remote.unit, pricePerUnit = remote.pricePerUnit,
                    totalAmount = remote.totalAmount, date = remote.date, buyer = remote.buyer,
                    notes = remote.notes, updatedAt = remote.updatedAt, isDeleted = remote.isDeleted, syncStatus = "SYNCED"
                ))
            }
        }
    }

    private suspend fun syncScheduledTask(item: OutboxEntity) {
        val entity = json.decodeFromString<ScheduledTaskEntity>(item.payloadJson)
        if (item.operation == OutboxWriter.Operation.DELETE.name) {
            supabase.from("scheduled_tasks").delete { filter { eq("id", entity.id) } }
        } else {
            supabase.from("scheduled_tasks").upsert(ScheduledTaskRemoteModel(
                id = entity.id, userCropId = entity.userCropId, taskName = entity.taskName,
                description = entity.description, dueDate = entity.dueDate, isCompleted = entity.isCompleted,
                completedAt = entity.completedAt, createdAt = entity.createdAt, updatedAt = entity.updatedAt,
                isDeleted = entity.isDeleted, deviceId = entity.deviceId
            ))
        }
    }

    private suspend fun pullTasks(userId: String) {
        val remoteTasks = supabase.from("scheduled_tasks").select().decodeList<ScheduledTaskRemoteModel>()
        for (remote in remoteTasks) {
            val local = scheduledTaskDao.getTaskById(remote.id)
            if (local == null) {
                scheduledTaskDao.insert(ScheduledTaskEntity(
                    id = remote.id, userCropId = remote.userCropId, taskName = remote.taskName,
                    description = remote.description, dueDate = remote.dueDate, isCompleted = remote.isCompleted,
                    completedAt = remote.completedAt, createdAt = remote.createdAt, remoteId = remote.id,
                    updatedAt = remote.updatedAt, syncStatus = "SYNCED", isDeleted = remote.isDeleted, deviceId = remote.deviceId
                ))
            } else if (local.syncStatus != "PENDING" && local.syncStatus != "CONFLICT") {
                scheduledTaskDao.update(local.copy(
                    taskName = remote.taskName, description = remote.description, dueDate = remote.dueDate,
                    isCompleted = remote.isCompleted, completedAt = remote.completedAt, updatedAt = remote.updatedAt,
                    isDeleted = remote.isDeleted, syncStatus = "SYNCED"
                ))
            }
        }
    }
}

// --- DTOs ---
@Serializable
data class UserCropRemoteModel(
    val id: String, @SerialName("user_id") val userId: String, @SerialName("crop_id") val cropId: String,
    @SerialName("display_name") val displayName: String, @SerialName("start_date") val startDate: Long,
    @SerialName("expected_harvest_date") val expectedHarvestDate: Long, val status: String, val notes: String?,
    @SerialName("updated_at") val updatedAt: Long, @SerialName("is_deleted") val isDeleted: Boolean,
    @SerialName("device_id") val deviceId: String?
)

@Serializable
data class ActivityLogRemoteModel(
    val id: String, @SerialName("user_crop_id") val userCropId: String, @SerialName("activity_name") val activityName: String,
    @SerialName("activity_type") val activityType: String, val category: String, val cost: Double, val date: Long,
    val notes: String?, @SerialName("updated_at") val updatedAt: Long, @SerialName("is_deleted") val isDeleted: Boolean,
    @SerialName("device_id") val deviceId: String?
)

@Serializable
data class SaleRemoteModel(
    val id: String, @SerialName("user_crop_id") val userCropId: String, val quantity: Double, val unit: String,
    @SerialName("price_per_unit") val pricePerUnit: Double, @SerialName("total_amount") val totalAmount: Double,
    val date: Long, val buyer: String?, val notes: String?, @SerialName("updated_at") val updatedAt: Long,
    @SerialName("is_deleted") val isDeleted: Boolean, @SerialName("device_id") val deviceId: String?
)

@Serializable
data class ScheduledTaskRemoteModel(
    val id: String, @SerialName("user_crop_id") val userCropId: String, @SerialName("task_name") val taskName: String,
    val description: String?, @SerialName("due_date") val dueDate: Long, @SerialName("is_completed") val isCompleted: Boolean,
    @SerialName("completed_at") val completedAt: Long?, @SerialName("created_at") val createdAt: Long,
    @SerialName("updated_at") val updatedAt: Long, @SerialName("is_deleted") val isDeleted: Boolean,
    @SerialName("device_id") val deviceId: String?
)

@Serializable
data class MarketPriceRemoteModel(
    val id: String, @SerialName("crop_id") val cropId: String, val year: Int, val month: Int,
    @SerialName("average_price") val averagePrice: Double, val region: String?, val source: String?,
    @SerialName("updated_at") val updatedAt: Long, @SerialName("is_deleted") val isDeleted: Boolean
)