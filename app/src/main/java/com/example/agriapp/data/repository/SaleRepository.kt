package com.example.agriapp.data.repository

import androidx.room.withTransaction
import com.example.agriapp.core.util.UuidProvider
import com.example.agriapp.data.local.AgriDatabase
import com.example.agriapp.data.local.dao.SaleDao
import com.example.agriapp.data.local.entity.SaleEntity
import com.example.agriapp.data.local.entity.SyncStatus
import com.example.agriapp.data.sync.OutboxWriter
import com.example.agriapp.data.sync.SyncScheduler
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SaleRepository @Inject constructor(
    private val saleDao: SaleDao,
    private val outboxWriter: OutboxWriter,
    private val database: AgriDatabase,
    private val syncScheduler: SyncScheduler
) {

    fun getSales(userCropId: String): Flow<List<SaleEntity>> =
        saleDao.getSalesForCrop(userCropId)

    fun getTotalRevenue(userCropId: String): Flow<Double> =
        saleDao.getTotalRevenue(userCropId)

    fun getTotalQuantity(userCropId: String): Flow<Double> =
        saleDao.getTotalQuantity(userCropId)

    suspend fun getSale(id: String): SaleEntity? = saleDao.getSale(id)

    suspend fun logSale(
        userCropId: String,
        quantity: Double,
        unit: String,
        pricePerUnit: Double,
        date: Long,
        buyer: String? = null,
        notes: String? = null
    ): SaleEntity {
        val now = System.currentTimeMillis()
        val entity = SaleEntity(
            id = UuidProvider.newId(),
            userCropId = userCropId,
            quantity = quantity,
            unit = unit,
            pricePerUnit = pricePerUnit,
            totalAmount = quantity * pricePerUnit,
            date = date,
            buyer = buyer,
            notes = notes,
            updatedAt = now,
            syncStatus = SyncStatus.PENDING.name,
            isDeleted = false,
            deviceId = outboxWriter.currentDeviceId()
        )

        database.withTransaction {
            saleDao.insert(entity)
            outboxWriter.enqueue("Sale", entity.id, OutboxWriter.Operation.INSERT, entity)
        }
        syncScheduler.scheduleSync()

        return entity
    }

    suspend fun updateSale(entity: SaleEntity) {
        val recalculated = entity.copy(
            totalAmount = entity.quantity * entity.pricePerUnit,
            updatedAt = System.currentTimeMillis(),
            syncStatus = SyncStatus.PENDING.name
        )
        database.withTransaction {
            saleDao.update(recalculated)
            outboxWriter.enqueue("Sale", recalculated.id, OutboxWriter.Operation.UPDATE, recalculated)
        }
        syncScheduler.scheduleSync()
    }

    suspend fun deleteSale(id: String) {
        val existing = saleDao.getSale(id) ?: return
        val now = System.currentTimeMillis()
        database.withTransaction {
            saleDao.softDelete(id, now)
            val tombstone = existing.copy(
                isDeleted = true,
                syncStatus = SyncStatus.PENDING.name,
                updatedAt = now
            )
            outboxWriter.enqueue("Sale", id, OutboxWriter.Operation.DELETE, tombstone)
        }
        syncScheduler.scheduleSync()
    }
}