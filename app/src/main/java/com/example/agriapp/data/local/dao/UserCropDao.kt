package com.example.agriapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.agriapp.data.local.entity.UserCropEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserCropDao {

    @Query("""
        SELECT * FROM user_crops
        WHERE userId = :userId AND isDeleted = 0
        ORDER BY startDate DESC
    """)
    fun getUserCrops(userId: String): Flow<List<UserCropEntity>>

    @Query("""
        SELECT * FROM user_crops
        WHERE userId = :userId AND status = 'ACTIVE' AND isDeleted = 0
        ORDER BY startDate DESC
    """)
    fun getActiveUserCrops(userId: String): Flow<List<UserCropEntity>>

    @Query("SELECT * FROM user_crops WHERE id = :id AND isDeleted = 0 LIMIT 1")
    fun getUserCropFlow(id: String): Flow<UserCropEntity?>

    @Query("SELECT * FROM user_crops WHERE id = :id AND isDeleted = 0 LIMIT 1")
    suspend fun getUserCrop(id: String): UserCropEntity?

    @Query("SELECT * FROM user_crops WHERE id = :id LIMIT 1")
    suspend fun getUserCropIncludingDeleted(id: String): UserCropEntity?

    @Query("SELECT * FROM user_crops WHERE userId = :userId")
    suspend fun getAllForUserOnce(userId: String): List<UserCropEntity>

    @Query("""
        SELECT uc.id AS userCropId,
               uc.cropId AS cropId,
               uc.displayName AS displayName,
               COALESCE((SELECT SUM(cost) FROM activity_logs 
                         WHERE userCropId = uc.id AND isDeleted = 0), 0.0) AS totalCost,
               COALESCE((SELECT SUM(totalAmount) FROM sales 
                         WHERE userCropId = uc.id AND isDeleted = 0), 0.0) AS totalRevenue
        FROM user_crops uc
        WHERE uc.userId = :userId AND uc.isDeleted = 0
        ORDER BY uc.startDate DESC
    """)
    fun getCropProfitSummary(userId: String): Flow<List<CropProfit>>

    @Query("""
        SELECT * FROM user_crops
        WHERE syncStatus IN ('PENDING', 'CONFLICT', 'DELETED')
    """)
    suspend fun getPendingSync(): List<UserCropEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(crop: UserCropEntity)

    @Update
    suspend fun update(crop: UserCropEntity)

    @Query("UPDATE user_crops SET isDeleted = 1, syncStatus = 'PENDING', updatedAt = :now WHERE id = :id")
    suspend fun softDelete(id: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE user_crops SET syncStatus = :status, remoteId = :remoteId WHERE id = :id")
    suspend fun markSynced(id: String, status: String = "SYNCED", remoteId: String?)

    @Query("DELETE FROM user_crops WHERE id = :id")
    suspend fun hardDelete(id: String)
    @Query("SELECT DISTINCT userId FROM user_crops WHERE isDeleted = 0")
    suspend fun getAllUserIdsForTasks(): List<String>
}