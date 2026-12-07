package com.example.agriapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.agriapp.data.local.entity.SaleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SaleDao {

    @Query("""
        SELECT * FROM sales
        WHERE userCropId = :userCropId AND isDeleted = 0
        ORDER BY date DESC, updatedAt DESC
    """)
    fun getSalesForCrop(userCropId: String): Flow<List<SaleEntity>>

    @Query("SELECT * FROM sales WHERE id = :id LIMIT 1")
    suspend fun getSale(id: String): SaleEntity?

    @Query("SELECT * FROM sales WHERE userCropId = :userCropId")
    suspend fun getAllForCropOnce(userCropId: String): List<SaleEntity>

    @Query("""
        SELECT COALESCE(SUM(totalAmount), 0.0) FROM sales
        WHERE userCropId = :userCropId AND isDeleted = 0
    """)
    fun getTotalRevenue(userCropId: String): Flow<Double>

    @Query("""
        SELECT COALESCE(SUM(quantity), 0.0) FROM sales
        WHERE userCropId = :userCropId AND isDeleted = 0
    """)
    fun getTotalQuantity(userCropId: String): Flow<Double>

    @Query("""
        SELECT * FROM sales
        WHERE syncStatus IN ('PENDING', 'CONFLICT', 'DELETED')
    """)
    suspend fun getPendingSync(): List<SaleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(sale: SaleEntity)

    @Update
    suspend fun update(sale: SaleEntity)

    @Query("UPDATE sales SET isDeleted = 1, syncStatus = 'PENDING', updatedAt = :now WHERE id = :id")
    suspend fun softDelete(id: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE sales SET syncStatus = :status, remoteId = :remoteId WHERE id = :id")
    suspend fun markSynced(id: String, status: String = "SYNCED", remoteId: String?)

    @Query("DELETE FROM sales WHERE id = :id")
    suspend fun hardDelete(id: String)
}