package com.example.agriapp.data.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.agriapp.core.util.UserSession
import com.example.agriapp.data.local.dao.MarketPriceDao // <-- ADDED
import com.example.agriapp.data.local.dao.OutboxDao
import com.example.agriapp.data.local.dao.UserCropDao
import com.example.agriapp.data.local.entity.MarketPriceEntity // <-- ADDED
import com.example.agriapp.data.local.entity.UserCropEntity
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
    private val marketPriceDao: MarketPriceDao, // <-- INJECTED
    private val userSession: UserSession
) : CoroutineWorker(appContext, workerParams) {

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun doWork(): Result {
        val userId = userSession.currentUserId()

        try {
            // --- 1. ADMIN UPDATES (Global Pull) ---
            // This happens for everyone, even if not logged in
            pullMarketPrices()

            // --- 2. USER DATA SYNC (Push & Pull) ---
            if (userId != "local_user" && userId.isNotBlank()) {
                // Push local changes
                val pendingItems = outboxDao.getPendingBatch(limit = 50, maxRetries = 5)
                for (item in pendingItems) {
                    try {
                        when (item.entityType) {
                            "UserCrop" -> syncUserCrop(item, userId)
                            else -> outboxDao.delete(item.id)
                        }
                        outboxDao.delete(item.id)
                    } catch (e: Exception) {
                        e.printStackTrace()
                        outboxDao.incrementRetry(item.id, e.message ?: "Unknown sync error")
                    }
                }

                // Pull user-specific changes
                pullUserCrops(userId)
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
            val remotePrices = supabase.from("market_prices")
                .select()
                .decodeList<MarketPriceRemoteModel>()

            if (remotePrices.isNotEmpty()) {
                val localEntities = remotePrices.map { remote ->
                    MarketPriceEntity(
                        id = remote.id,
                        cropId = remote.cropId,
                        year = remote.year,
                        month = remote.month,
                        averagePrice = remote.averagePrice,
                        region = remote.region,
                        source = remote.source,
                        updatedAt = remote.updatedAt,
                        syncStatus = "SYNCED",
                        isDeleted = remote.isDeleted
                    )
                }
                // Overwrite local DB with latest admin prices
                marketPriceDao.upsertAll(localEntities)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            // Don't fail the whole worker if admin sync fails; just log it.
        }
    }

    private suspend fun syncUserCrop(item: com.example.agriapp.data.local.entity.OutboxEntity, userId: String) {
        val entity = json.decodeFromString<UserCropEntity>(item.payloadJson)

        if (item.operation == OutboxWriter.Operation.DELETE.name) {
            supabase.from("user_crops").delete {
                filter { eq("id", entity.id) }
            }
        } else {
            val remoteModel = UserCropRemoteModel(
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
            supabase.from("user_crops").upsert(remoteModel)
        }
    }

    private suspend fun pullUserCrops(userId: String) {
        val remoteCrops = supabase.from("user_crops")
            .select { filter { eq("user_id", userId) } }
            .decodeList<UserCropRemoteModel>()

        for (remote in remoteCrops) {
            val local = userCropDao.getUserCrop(remote.id)
            if (local == null) {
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
                        syncStatus = "SYNCED",
                        isDeleted = remote.isDeleted,
                        deviceId = remote.deviceId
                    )
                )
            } else if (local.syncStatus != "PENDING" && local.syncStatus != "CONFLICT") {
                userCropDao.update(
                    local.copy(
                        displayName = remote.displayName,
                        startDate = remote.startDate,
                        expectedHarvestDate = remote.expectedHarvestDate,
                        status = remote.status,
                        notes = remote.notes,
                        updatedAt = remote.updatedAt,
                        isDeleted = remote.isDeleted,
                        syncStatus = "SYNCED"
                    )
                )
            }
        }
    }
}

// --- DTOs (Data Transfer Objects) ---

@Serializable
data class UserCropRemoteModel(
    val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("crop_id") val cropId: String,
    @SerialName("display_name") val displayName: String,
    @SerialName("start_date") val startDate: Long,
    @SerialName("expected_harvest_date") val expectedHarvestDate: Long,
    val status: String,
    val notes: String?,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("is_deleted") val isDeleted: Boolean,
    @SerialName("device_id") val deviceId: String?
)

@Serializable
data class MarketPriceRemoteModel(
    val id: String,
    @SerialName("crop_id") val cropId: String,
    val year: Int,
    val month: Int,
    @SerialName("average_price") val averagePrice: Double,
    val region: String?,
    val source: String?,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("is_deleted") val isDeleted: Boolean
)