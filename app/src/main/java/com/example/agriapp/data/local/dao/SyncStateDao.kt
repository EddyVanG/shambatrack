package com.example.agriapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.agriapp.data.local.entity.SyncStateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SyncStateDao {

    @Query("SELECT * FROM sync_state WHERE tableName = :tableName LIMIT 1")
    suspend fun get(tableName: String): SyncStateEntity?

    @Query("SELECT * FROM sync_state")
    fun getAllFlow(): Flow<List<SyncStateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(state: SyncStateEntity)

    @Query("""
        UPDATE sync_state
        SET lastSyncAt = :timestamp, lastServerVersion = :version
        WHERE tableName = :tableName
    """)
    suspend fun updateSyncTime(
        tableName: String,
        timestamp: Long,
        version: String?
    )
}