package com.example.agriapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.agriapp.data.local.entity.ActivityLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ActivityLogDao {

    @Query("""
        SELECT * FROM activity_logs
        WHERE userCropId = :userCropId AND isDeleted = 0
        ORDER BY date DESC, updatedAt DESC
    """)
    fun getActivitiesForCrop(userCropId: String): Flow<List<ActivityLogEntity>>

    @Query("SELECT * FROM activity_logs WHERE id = :id LIMIT 1")
    suspend fun getActivity(id: String): ActivityLogEntity?

    @Query("SELECT * FROM activity_logs WHERE userCropId = :userCropId")
    suspend fun getAllForCropOnce(userCropId: String): List<ActivityLogEntity>

    @Query("""
        SELECT COALESCE(SUM(cost), 0.0) FROM activity_logs
        WHERE userCropId = :userCropId AND isDeleted = 0
    """)
    fun getTotalCost(userCropId: String): Flow<Double>

    @Query("""
        SELECT category AS category, SUM(cost) AS total
        FROM activity_logs
        WHERE userCropId = :userCropId AND isDeleted = 0
        GROUP BY category
        ORDER BY total DESC
    """)
    fun getCostByCategory(userCropId: String): Flow<List<CategorySum>>

    @Query("""
        SELECT * FROM activity_logs
        WHERE syncStatus IN ('PENDING', 'CONFLICT', 'DELETED')
    """)
    suspend fun getPendingSync(): List<ActivityLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(activity: ActivityLogEntity)

    @Update
    suspend fun update(activity: ActivityLogEntity)

    @Query("UPDATE activity_logs SET isDeleted = 1, syncStatus = 'PENDING', updatedAt = :now WHERE id = :id")
    suspend fun softDelete(id: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE activity_logs SET syncStatus = :status, remoteId = :remoteId WHERE id = :id")
    suspend fun markSynced(id: String, status: String = "SYNCED", remoteId: String?)

    @Query("DELETE FROM activity_logs WHERE id = :id")
    suspend fun hardDelete(id: String)
}