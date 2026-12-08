package com.example.agriapp.sync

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
import com.example.agriapp.data.sync.OutboxWriter
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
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
        return try {
            databaseSeeder.seedIfNeeded()

            if (userSession.currentUserId() == UserSession.LOCAL_USER_ID) {
                userSession.loadSession()
            }

            val sessionUserId = userSession.currentUserId()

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

            userSession.updateSyncState(UserSession.SyncStatus.SYNCING)

            // Market prices are public/reference data and may be refreshed for guests too.
            pullMarketPrices()

            // Guest records remain safely in the local database and outbox until sign-in.
            if (sessionUserId == UserSession.LOCAL_USER_ID || sessionUserId.isBlank()) {
                userSession.updateSyncState(UserSession.SyncStatus.IDLE)
                return Result.success()
            }

            supabase.auth.awaitInitialization()
            val authenticatedUserId = supabase.auth.currentUserOrNull()?.id
                ?: error("The saved app session has no active Supabase authentication session.")

            require(authenticatedUserId == sessionUserId) {
                "The app session and Supabase account do not match. Sign in again before syncing."
            }

            var hadPushFailure = false
            val pendingItems = outboxDao.getPendingBatch(limit = 50, maxRetries = MAX_RETRIES)

            for (item in pendingItems) {
                try {
                    when (item.entityType) {
                        "UserCrop" -> syncUserCrop(item, authenticatedUserId)
                        "ActivityLog" -> syncActivityLog(item, authenticatedUserId)
                        "Sale" -> syncSale(item, authenticatedUserId)
                        "ScheduledTask" -> syncScheduledTask(item, authenticatedUserId)
                        else -> error("Unsupported outbox entity type '${item.entityType}'. Record retained for investigation.")
                    }
                    outboxDao.delete(item.id)
                } catch (e: Exception) {
                    hadPushFailure = true
                    Timber.e(
                        e,
                        "Failed syncing outbox item %s:%s",
                        item.entityType,
                        item.entityLocalId
                    )
                    outboxDao.incrementRetry(item.id, e.message ?: "Unknown sync error")
                }
            }

            pullUserCrops(authenticatedUserId)
            pullActivities(authenticatedUserId)
            pullSales(authenticatedUserId)
            pullTasks(authenticatedUserId)

            val retryableCount = outboxDao.countPending(MAX_RETRIES)
            val retainedCount = outboxDao.countAll()

            if (hadPushFailure || retryableCount > 0) {
                userSession.updateSyncState(UserSession.SyncStatus.ERROR)
                return Result.retry()
            }

            // Exhausted or unsupported items are never silently deleted or reported as synced.
            if (retainedCount > 0) {
                userSession.updateSyncState(UserSession.SyncStatus.ERROR)
                Timber.e("%d outbox item(s) remain after reaching the retry limit.", retainedCount)
                return Result.failure()
            }

            userSession.updateSyncState(UserSession.SyncStatus.SUCCESS)
            Result.success()
        } catch (e: Exception) {
            Timber.e(e, "SyncWorker failed")
            userSession.updateSyncState(UserSession.SyncStatus.ERROR)
            Result.retry()
        }
    }

    private suspend fun pullMarketPrices() {
        try {
            val remotePrices =
                supabase.from("market_prices").select().decodeList<MarketPriceRemoteModel>()

            if (remotePrices.isNotEmpty()) {
                marketPriceDao.upsertAll(
                    remotePrices.map { remote ->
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
                    }
                )
            }
        } catch (e: Exception) {
            // Market-price refresh is non-blocking; user data sync must still run.
            Timber.e(e, "Failed pulling market prices")
        }
    }

    private suspend fun requireOwnedCrop(userCropId: String, userId: String): UserCropEntity {
        val crop = userCropDao.getUserCropIncludingDeleted(userCropId)
            ?: error("Cannot sync child record: parent crop '$userCropId' does not exist locally.")

        require(crop.userId == userId) {
            "Refusing to sync record for crop '$userCropId' because it belongs to another user."
        }
        return crop
    }

    private suspend fun syncUserCrop(item: OutboxEntity, userId: String) {
        val entity = json.decodeFromString<UserCropEntity>(item.payloadJson)

        require(entity.userId == userId) {
            "Refusing to sync crop '${entity.id}': its local owner does not match the signed-in account."
        }

        val deleted = item.operation == OutboxWriter.Operation.DELETE.name || entity.isDeleted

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
                isDeleted = deleted,
                deviceId = entity.deviceId
            )
        )
        userCropDao.markSynced(entity.id, SyncStatus.SYNCED.name, entity.id)
    }

    private suspend fun pullUserCrops(userId: String) {
        val remoteCrops = supabase.from("user_crops")
            .select { filter { eq("user_id", userId) } }
            .decodeList<UserCropRemoteModel>()

        for (remote in remoteCrops) {
            if (remote.userId != userId) continue

            if (cropDao.getCropById(remote.cropId) == null) {
                Timber.w("Skipping remote crop %s with unknown cropId %s", remote.id, remote.cropId)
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
                            isDeleted = false,
                            deviceId = remote.deviceId
                        )
                    )
                }
            } else if (
                local.userId == userId &&
                local.syncStatus != SyncStatus.PENDING.name &&
                local.syncStatus != SyncStatus.CONFLICT.name
            ) {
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

    private suspend fun syncActivityLog(item: OutboxEntity, userId: String) {
        val entity = json.decodeFromString<ActivityLogEntity>(item.payloadJson)
        requireOwnedCrop(entity.userCropId, userId)
        val deleted = item.operation == OutboxWriter.Operation.DELETE.name || entity.isDeleted

        supabase.from("activity_logs").upsert(
            ActivityLogRemoteModel(
                id = entity.id,
                userId = userId,
                userCropId = entity.userCropId,
                activityName = entity.activityName,
                activityType = entity.activityType,
                category = entity.category,
                cost = entity.cost,
                date = entity.date,
                notes = entity.notes,
                updatedAt = entity.updatedAt,
                deletedAt = if (deleted) entity.updatedAt else null,
                deviceId = entity.deviceId
            )
        )
        activityLogDao.markSynced(entity.id, SyncStatus.SYNCED.name, entity.id)
    }

    private suspend fun pullActivities(userId: String) {
        val remoteActivities = supabase.from("activity_logs")
            .select { filter { eq("user_id", userId) } }
            .decodeList<ActivityLogRemoteModel>()

        for (remote in remoteActivities) {
            if (remote.userId != userId) continue
            val parent = userCropDao.getUserCropIncludingDeleted(remote.userCropId) ?: continue
            if (parent.userId != userId) continue

            val local = activityLogDao.getActivity(remote.id)
            val deleted = remote.deletedAt != null

            if (local == null) {
                if (!deleted) {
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
                            isDeleted = false,
                            deviceId = remote.deviceId
                        )
                    )
                }
            } else if (
                local.syncStatus != SyncStatus.PENDING.name &&
                local.syncStatus != SyncStatus.CONFLICT.name
            ) {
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
                        isDeleted = deleted,
                        syncStatus = SyncStatus.SYNCED.name
                    )
                )
            }
        }
    }

    private suspend fun syncSale(item: OutboxEntity, userId: String) {
        val entity = json.decodeFromString<SaleEntity>(item.payloadJson)
        requireOwnedCrop(entity.userCropId, userId)
        val deleted = item.operation == OutboxWriter.Operation.DELETE.name || entity.isDeleted

        supabase.from("sales").upsert(
            SaleRemoteModel(
                id = entity.id,
                userId = userId,
                userCropId = entity.userCropId,
                quantity = entity.quantity,
                unit = entity.unit,
                pricePerUnit = entity.pricePerUnit,
                totalAmount = entity.totalAmount,
                date = entity.date,
                buyer = entity.buyer,
                notes = entity.notes,
                updatedAt = entity.updatedAt,
                deletedAt = if (deleted) entity.updatedAt else null,
                deviceId = entity.deviceId
            )
        )
        saleDao.markSynced(entity.id, SyncStatus.SYNCED.name, entity.id)
    }

    private suspend fun pullSales(userId: String) {
        val remoteSales = supabase.from("sales")
            .select { filter { eq("user_id", userId) } }
            .decodeList<SaleRemoteModel>()

        for (remote in remoteSales) {
            if (remote.userId != userId) continue
            val parent = userCropDao.getUserCropIncludingDeleted(remote.userCropId) ?: continue
            if (parent.userId != userId) continue

            val local = saleDao.getSale(remote.id)
            val deleted = remote.deletedAt != null

            if (local == null) {
                if (!deleted) {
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
                            isDeleted = false,
                            deviceId = remote.deviceId
                        )
                    )
                }
            } else if (
                local.syncStatus != SyncStatus.PENDING.name &&
                local.syncStatus != SyncStatus.CONFLICT.name
            ) {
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
                        isDeleted = deleted,
                        syncStatus = SyncStatus.SYNCED.name
                    )
                )
            }
        }
    }

    private suspend fun syncScheduledTask(item: OutboxEntity, userId: String) {
        val entity = json.decodeFromString<ScheduledTaskEntity>(item.payloadJson)
        requireOwnedCrop(entity.userCropId, userId)
        val deleted = item.operation == OutboxWriter.Operation.DELETE.name || entity.isDeleted

        supabase.from("scheduled_tasks").upsert(
            ScheduledTaskRemoteModel(
                id = entity.id,
                userId = userId,
                userCropId = entity.userCropId,
                taskName = entity.taskName,
                description = entity.description,
                dueDate = entity.dueDate,
                isCompleted = entity.isCompleted,
                completedAt = entity.completedAt,
                createdAtMs = entity.createdAt,
                updatedAt = entity.updatedAt,
                deletedAt = if (deleted) entity.updatedAt else null,
                deviceId = entity.deviceId
            )
        )
        scheduledTaskDao.update(
            entity.copy(
                syncStatus = SyncStatus.SYNCED.name,
                remoteId = entity.id,
                isDeleted = deleted
            )
        )
    }

    private suspend fun pullTasks(userId: String) {
        val remoteTasks = supabase.from("scheduled_tasks")
            .select { filter { eq("user_id", userId) } }
            .decodeList<ScheduledTaskRemoteModel>()

        for (remote in remoteTasks) {
            if (remote.userId != userId) continue
            val parent = userCropDao.getUserCropIncludingDeleted(remote.userCropId) ?: continue
            if (parent.userId != userId) continue

            val local = scheduledTaskDao.getTaskById(remote.id)
            val deleted = remote.deletedAt != null

            if (local == null) {
                if (!deleted) {
                    scheduledTaskDao.insert(
                        ScheduledTaskEntity(
                            id = remote.id,
                            userCropId = remote.userCropId,
                            taskName = remote.taskName,
                            description = remote.description,
                            dueDate = remote.dueDate,
                            isCompleted = remote.isCompleted,
                            completedAt = remote.completedAt,
                            createdAt = remote.createdAtMs,
                            remoteId = remote.id,
                            updatedAt = remote.updatedAt,
                            syncStatus = SyncStatus.SYNCED.name,
                            isDeleted = false,
                            deviceId = remote.deviceId
                        )
                    )
                }
            } else if (
                local.syncStatus != SyncStatus.PENDING.name &&
                local.syncStatus != SyncStatus.CONFLICT.name
            ) {
                scheduledTaskDao.update(
                    local.copy(
                        taskName = remote.taskName,
                        description = remote.description,
                        dueDate = remote.dueDate,
                        isCompleted = remote.isCompleted,
                        completedAt = remote.completedAt,
                        createdAt = remote.createdAtMs,
                        remoteId = remote.id,
                        updatedAt = remote.updatedAt,
                        isDeleted = deleted,
                        syncStatus = SyncStatus.SYNCED.name
                    )
                )
            }
        }
    }

    companion object {
        private const val MAX_RETRIES = 5
    }
}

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
    @SerialName("user_id") val userId: String,
    @SerialName("user_crop_id") val userCropId: String,
    @SerialName("activity_name") val activityName: String,
    @SerialName("activity_type") val activityType: String,
    val category: String,
    val cost: Double,
    val date: Long,
    val notes: String? = null,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("deleted_at") val deletedAt: Long? = null,
    @SerialName("device_id") val deviceId: String? = null
)

@Serializable
data class SaleRemoteModel(
    val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("user_crop_id") val userCropId: String,
    val quantity: Double,
    val unit: String,
    @SerialName("price_per_unit") val pricePerUnit: Double,
    @SerialName("total_amount") val totalAmount: Double,
    val date: Long,
    val buyer: String? = null,
    val notes: String? = null,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("deleted_at") val deletedAt: Long? = null,
    @SerialName("device_id") val deviceId: String? = null
)

@Serializable
data class ScheduledTaskRemoteModel(
    val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("user_crop_id") val userCropId: String,
    @SerialName("task_name") val taskName: String,
    val description: String? = null,
    @SerialName("due_date") val dueDate: Long,
    @SerialName("is_completed") val isCompleted: Boolean = false,
    @SerialName("completed_at") val completedAt: Long? = null,
    @SerialName("created_at_ms") val createdAtMs: Long,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("deleted_at") val deletedAt: Long? = null,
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
