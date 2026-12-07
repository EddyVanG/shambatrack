package com.example.agriapp.data.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.agriapp.core.util.UserSession
import com.example.agriapp.data.local.dao.*
import com.example.agriapp.data.local.entity.*
import com.example.agriapp.data.local.seed.DatabaseSeeder
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import timber.log.Timber

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val supabase: SupabaseClient,
    private val outboxDao: OutboxDao,
    private val cropDao: CropDao,
    private val userCropDao: UserCropDao,
    private val activityLogDao: ActivityLogDao,
    private val saleDao: SaleDao,
    private val scheduledTaskDao: ScheduledTaskDao,
    private val marketPriceDao: MarketPriceDao,
    private val databaseSeeder: DatabaseSeeder,
    private val userSession: UserSession
) : CoroutineWorker(appContext, workerParams) {

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun doWork(): Result {
        // Ensure persisted session & seeded master crops exist even if WorkManager
        // launched in a fresh process.
        databaseSeeder.seedIfNeeded()
        if (userSession.currentUserId() == UserSession.LOCAL_USER_ID) {
            userSession.loadSession()
        }
        val userId = userSession.currentUserId()

        // --- 1. OFFLINE CHECK ---
        val connectivityManager =
            applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val networkCapabilities =
            connectivityManager.getNetworkCapabilities(connectivityManager.activeNetwork)
        val isOnline =
            networkCapabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true

        if (!isOnline) {
            userSession.updateSyncState(UserSession.SyncStatus.OFFLINE)
            return Result.retry()
        }

        // --- 2. SYNCING STATE ---
        userSession.updateSyncState(UserSession.SyncStatus.SYNCING)

        try {
            // Ensure Supabase Auth has finished loading persisted tokens before queries
            try {
                supabase.auth.awaitInitialization()
            } catch (t: Throwable) {
                Timber.w(t, "Supabase auth awaitInitialization failed")
            }

            pullMarketPrices()

            var hadPushFailure = false
            if (userId != UserSession.LOCAL_USER_ID && userId.isNotBlank()) {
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
                        hadPushFailure = true
                        Timber.e(e, "Failed syncing outbox item ${item.entityType}:${item.entityLocalId}")
                        outboxDao.incrementRetry(item.id, e.message ?: "Unknown sync error")
                    }
                }

                pullUserCrops(userId)
                pullActivities()
                pullSales()
                pullTasks()
            }

            if (hadPushFailure || outboxDao.countPending(maxRetries = 5) > 0) {
                userSession.updateSyncState(UserSession.SyncStatus.ERROR)
                return Result.retry()
            }

            // --- 3. SUCCESS STATE ---
            userSession.updateSyncState(UserSession.SyncStatus.SUCCESS)
            return Result.success()

        } catch (e: Exception) {
            Timber.e(e, "SyncWorker failed")
            userSession.updateSyncState(UserSession.SyncStatus.ERROR)
            return Result.retry()
        }
    }

    private suspend fun pullMarketPrices() {
        try {
            val remotePrices =
                supabase.from("market_prices").select().decodeList<MarketPriceRemoteModel>()
            if (remotePrices.isNotEmpty()) {
                marketPriceDao.upsertAll(remotePrices.map { remote ->
                    MarketPriceEntity(
                        id = remote.id,
                        cropId = remote.cropId,
                        year = remote.year,
                        month = remote.month,
                        averagePrice = remote.averagePrice,
                        region = remote.region,
                        source = remote.source,
                        priceType = remote.priceType,
                        updatedAt = remote.updatedAt,
                        syncStatus = SyncStatus.SYNCED.name,
                        isDeleted = remote.isDeleted
                    )
                })
            }
        } catch (e: Exception) {
            Timber.e(e, "Failed pulling market prices")
        }
    }

    private suspend fun syncUserCrop(item: OutboxEntity, userId: String) {
        val entity = json.decodeFromString<UserCropEntity>(item.payloadJson)
        if (item.operation == OutboxWriter.Operation.DELETE.name) {
            supabase.from("user_crops").delete { filter { eq("id", entity.id) } }
        } else {
            supabase.from("user_crops").upsert(
                UserCropRemoteModel(
                    id = entity.id,
                    userId = userId,
                    cropId = entity.cropId,
                    displayName = entity.displayName,
                    startDate = entity.startDate,
                    expectedHarvestDate = entity.expectedHarvestDate,
                    status = entity.status,
                    notes = entity.notes,
                    updatedAt = entity.updatedAt,
                    isDeleted = entity.isDeleted,
                    deviceId = entity.deviceId
                )
            )
            userCropDao.markSynced(entity.id, SyncStatus.SYNCED.name, entity.id)
        }
    }

    private suspend fun pullUserCrops(userId: String) {
        val remoteCrops = supabase.from("user_crops")
            .select { filter { eq("user_id", userId) } }
            .decodeList<UserCropRemoteModel>()
        for (remote in remoteCrops) {
            if (cropDao.getCropById(remote.cropId) == null) {
                Timber.w("Skipping remote crop ${remote.id} with unknown cropId ${remote.cropId}")
                continue
            }
            val local = userCropDao.getUserCropIncludingDeleted(remote.id)
            if (local == null) {
                if (!remote.isDeleted) {
                    userCropDao.insert(
                        UserCropEntity(
                            id = remote.id,
                            cropId = remote.cropId,
                            userId = remote.userId,
                            displayName = remote.displayName,
                            startDate = remote.startDate,
                            expectedHarvestDate = remote.expectedHarvestDate,
                            status = remote.status,
                            notes = remote.notes,
                            remoteId = remote.id,
                            updatedAt = remote.updatedAt,
                            syncStatus = SyncStatus.SYNCED.name,
                            isDeleted = remote.isDeleted,
                            deviceId = remote.deviceId
                        )
                    )
                }
            } else if (local.syncStatus != SyncStatus.PENDING.name && local.syncStatus != SyncStatus.CONFLICT.name) {
                userCropDao.update(
                    local.copy(
                        userId = remote.userId,
                        displayName = remote.displayName,
                        startDate = remote.startDate,
                        expectedHarvestDate = remote.expectedHarvestDate,
                        status = remote.status,
                        notes = remote.notes,
                        remoteId = remote.id,
                        updatedAt = remote.updatedAt,
                        isDeleted = remote.isDeleted,
                        syncStatus = SyncStatus.SYNCED.name
                    )
                )
            }
        }
    }

    private suspend fun syncActivityLog(item: OutboxEntity) {
        val entity = json.decodeFromString<ActivityLogEntity>(item.payloadJson)
        if (item.operation == OutboxWriter.Operation.DELETE.name) {
            supabase.from("activity_logs").delete { filter { eq("id", entity.id) } }
        } else {
            supabase.from("activity_logs").upsert(
                ActivityLogRemoteModel(
                    id = entity.id,
                    userCropId = entity.userCropId,
                    activityName = entity.activityName,
                    activityType = entity.activityType,
                    category = entity.category,
                    cost = entity.cost,
                    date = entity.date,
                    notes = entity.notes,
                    updatedAt = entity.updatedAt,
                    isDeleted = entity.isDeleted,
                    deviceId = entity.deviceId
                )
            )
            activityLogDao.markSynced(entity.id, SyncStatus.SYNCED.name, entity.id)
        }
    }

    private suspend fun pullActivities() {
        val remoteActivities =
            supabase.from("activity_logs").select().decodeList<ActivityLogRemoteModel>()
        for (remote in remoteActivities) {
            if (userCropDao.getUserCropIncludingDeleted(remote.userCropId) == null) continue
            val local = activityLogDao.getActivity(remote.id)
            if (local == null) {
                if (!remote.isDeleted) {
                    activityLogDao.insert(
                        ActivityLogEntity(
                            id = remote.id,
                            userCropId = remote.userCropId,
                            activityName = remote.activityName,
                            activityType = remote.activityType,
                            category = remote.category,
                            cost = remote.cost,
                            date = remote.date,
                            notes = remote.notes,
                            remoteId = remote.id,
                            updatedAt = remote.updatedAt,
                            syncStatus = SyncStatus.SYNCED.name,
                            isDeleted = remote.isDeleted,
                            deviceId = remote.deviceId
                        )
                    )
                }
            } else if (local.syncStatus != SyncStatus.PENDING.name && local.syncStatus != SyncStatus.CONFLICT.name) {
                activityLogDao.update(
                    local.copy(
                        activityName = remote.activityName,
                        activityType = remote.activityType,
                        category = remote.category,
                        cost = remote.cost,
                        date = remote.date,
                        notes = remote.notes,
                        remoteId = remote.id,
                        updatedAt = remote.updatedAt,
                        isDeleted = remote.isDeleted,
                        syncStatus = SyncStatus.SYNCED.name
                    )
                )
            }
        }
    }

    private suspend fun syncSale(item: OutboxEntity) {
        val entity = json.decodeFromString<SaleEntity>(item.payloadJson)
        if (item.operation == OutboxWriter.Operation.DELETE.name) {
            supabase.from("sales").delete { filter { eq("id", entity.id) } }
        } else {
            supabase.from("sales").upsert(
                SaleRemoteModel(
                    id = entity.id,
                    userCropId = entity.userCropId,
                    quantity = entity.quantity,
                    unit = entity.unit,
                    pricePerUnit = entity.pricePerUnit,
                    totalAmount = entity.totalAmount,
                    date = entity.date,
                    buyer = entity.buyer,
                    notes = entity.notes,
                    updatedAt = entity.updatedAt,
                    isDeleted = entity.isDeleted,
                    deviceId = entity.deviceId
                )
            )
            saleDao.markSynced(entity.id, SyncStatus.SYNCED.name, entity.id)
        }
    }

    private suspend fun pullSales() {
        val remoteSales = supabase.from("sales").select().decodeList<SaleRemoteModel>()
        for (remote in remoteSales) {
            if (userCropDao.getUserCropIncludingDeleted(remote.userCropId) == null) continue
            val local = saleDao.getSale(remote.id)
            if (local == null) {
                if (!remote.isDeleted) {
                    saleDao.insert(
                        SaleEntity(
                            id = remote.id,
                            userCropId = remote.userCropId,
                            quantity = remote.quantity,
                            unit = remote.unit,
                            pricePerUnit = remote.pricePerUnit,
                            totalAmount = remote.totalAmount,
                            date = remote.date,
                            buyer = remote.buyer,
                            notes = remote.notes,
                            remoteId = remote.id,
                            updatedAt = remote.updatedAt,
                            syncStatus = SyncStatus.SYNCED.name,
                            isDeleted = remote.isDeleted,
                            deviceId = remote.deviceId
                        )
                    )
                }
            } else if (local.syncStatus != SyncStatus.PENDING.name && local.syncStatus != SyncStatus.CONFLICT.name) {
                saleDao.update(
                    local.copy(
                        quantity = remote.quantity,
                        unit = remote.unit,
                        pricePerUnit = remote.pricePerUnit,
                        totalAmount = remote.totalAmount,
                        date = remote.date,
                        buyer = remote.buyer,
                        notes = remote.notes,
                        remoteId = remote.id,
                        updatedAt = remote.updatedAt,
                        isDeleted = remote.isDeleted,
                        syncStatus = SyncStatus.SYNCED.name
                    )
                )
            }
        }
    }

    private suspend fun syncScheduledTask(item: OutboxEntity) {
        val entity = json.decodeFromString<ScheduledTaskEntity>(item.payloadJson)
        if (item.operation == OutboxWriter.Operation.DELETE.name) {
            supabase.from("scheduled_tasks").delete { filter { eq("id", entity.id) } }
        } else {
            supabase.from("scheduled_tasks").upsert(
                ScheduledTaskRemoteModel(
                    id = entity.id,
                    userCropId = entity.userCropId,
                    taskName = entity.taskName,
                    description = entity.description,
                    dueDate = entity.dueDate,
                    isCompleted = entity.isCompleted,
                    completedAt = entity.completedAt,
                    createdAt = entity.createdAt,
                    updatedAt = entity.updatedAt,
                    isDeleted = entity.isDeleted,
                    deviceId = entity.deviceId
                )
            )
            scheduledTaskDao.update(entity.copy(syncStatus = SyncStatus.SYNCED.name, remoteId = entity.id))
        }
    }

    private suspend fun pullTasks() {
        val remoteTasks =
            supabase.from("scheduled_tasks").select().decodeList<ScheduledTaskRemoteModel>()
        for (remote in remoteTasks) {
            if (userCropDao.getUserCropIncludingDeleted(remote.userCropId) == null) continue
            val local = scheduledTaskDao.getTaskById(remote.id)
            if (local == null) {
                if (!remote.isDeleted) {
                    scheduledTaskDao.insert(
                        ScheduledTaskEntity(
                            id = remote.id,
                            userCropId = remote.userCropId,
                            taskName = remote.taskName,
                            description = remote.description,
                            dueDate = remote.dueDate,
                            isCompleted = remote.isCompleted,
                            completedAt = remote.completedAt,
                            createdAt = remote.createdAt,
                            remoteId = remote.id,
                            updatedAt = remote.updatedAt,
                            syncStatus = SyncStatus.SYNCED.name,
                            isDeleted = remote.isDeleted,
                            deviceId = remote.deviceId
                        )
                    )
                }
            } else if (local.syncStatus != SyncStatus.PENDING.name && local.syncStatus != SyncStatus.CONFLICT.name) {
                scheduledTaskDao.update(
                    local.copy(
                        taskName = remote.taskName,
                        description = remote.description,
                        dueDate = remote.dueDate,
                        isCompleted = remote.isCompleted,
                        completedAt = remote.completedAt,
                        remoteId = remote.id,
                        updatedAt = remote.updatedAt,
                        isDeleted = remote.isDeleted,
                        syncStatus = SyncStatus.SYNCED.name
                    )
                )
            }
        }
    }
}

// --- DTOs ---
@Serializable
data class UserCropRemoteModel(
    val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("crop_id") val cropId: String,
    @SerialName("display_name") val displayName: String,
    @SerialName("start_date") val startDate: Long,
    @SerialName("expected_harvest_date") val expectedHarvestDate: Long,
    val status: String,
    val notes: String? = null,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("is_deleted") val isDeleted: Boolean = false,
    @SerialName("device_id") val deviceId: String? = null
)

@Serializable
data class ActivityLogRemoteModel(
    val id: String,
    @SerialName("user_crop_id") val userCropId: String,
    @SerialName("activity_name") val activityName: String,
    @SerialName("activity_type") val activityType: String,
    val category: String,
    val cost: Double,
    val date: Long,
    val notes: String? = null,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("is_deleted") val isDeleted: Boolean = false,
    @SerialName("device_id") val deviceId: String? = null
)

@Serializable
data class SaleRemoteModel(
    val id: String,
    @SerialName("user_crop_id") val userCropId: String,
    val quantity: Double,
    val unit: String,
    @SerialName("price_per_unit") val pricePerUnit: Double,
    @SerialName("total_amount") val totalAmount: Double,
    val date: Long,
    val buyer: String? = null,
    val notes: String? = null,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("is_deleted") val isDeleted: Boolean = false,
    @SerialName("device_id") val deviceId: String? = null
)

@Serializable
data class ScheduledTaskRemoteModel(
    val id: String,
    @SerialName("user_crop_id") val userCropId: String,
    @SerialName("task_name") val taskName: String,
    val description: String? = null,
    @SerialName("due_date") val dueDate: Long,
    @SerialName("is_completed") val isCompleted: Boolean = false,
    @SerialName("completed_at") val completedAt: Long? = null,
    @SerialName("created_at") val createdAt: Long = System.currentTimeMillis(),
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("is_deleted") val isDeleted: Boolean = false,
    @SerialName("device_id") val deviceId: String? = null
)

@Serializable
data class MarketPriceRemoteModel(
    val id: String,
    @SerialName("crop_id") val cropId: String,
    val year: Int,
    val month: Int,
    @SerialName("average_price") val averagePrice: Double,
    val region: String? = null,
    val source: String? = null,
    @SerialName("price_type") val priceType: String = "HISTORICAL",
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("is_deleted") val isDeleted: Boolean = false
)