package com.example.agriapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.agriapp.data.local.entity.LocationDataEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LocationDataDao {

    @Query("""
        SELECT * FROM location_data
        WHERE userId = :userId AND isDeleted = 0
        ORDER BY lastUpdated DESC LIMIT 1
    """)
    suspend fun getLocationForUser(userId: String): LocationDataEntity?

    @Query("""
        SELECT * FROM location_data
        WHERE userId = :userId AND isDeleted = 0
        ORDER BY lastUpdated DESC LIMIT 1
    """)
    fun getLocationFlow(userId: String): Flow<LocationDataEntity?>

    @Query("""
        SELECT * FROM location_data
        WHERE syncStatus IN ('PENDING', 'CONFLICT', 'DELETED')
    """)
    suspend fun getPendingSync(): List<LocationDataEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(location: LocationDataEntity)

    @Query("UPDATE location_data SET syncStatus = :status, remoteId = :remoteId WHERE id = :id")
    suspend fun markSynced(id: String, status: String = "SYNCED", remoteId: String?)
}