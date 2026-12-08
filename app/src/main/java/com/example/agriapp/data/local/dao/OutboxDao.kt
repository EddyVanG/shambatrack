package com.example.agriapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.agriapp.data.local.entity.OutboxEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface OutboxDao {

    @Query("""
        SELECT * FROM outbox
        WHERE retryCount < :maxRetries
        ORDER BY createdAt ASC
        LIMIT :limit
    """)
    suspend fun getPendingBatch(
        limit: Int,
        maxRetries: Int
    ): List<OutboxEntity>

    @Query("SELECT COUNT(*) FROM outbox")
    fun countFlow(): Flow<Int>

    @Query("SELECT COUNT(*) FROM outbox")
    suspend fun countAll(): Int

    @Query("SELECT COUNT(*) FROM outbox WHERE retryCount < :maxRetries")
    suspend fun countPending(maxRetries: Int): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: OutboxEntity)

    @Query("DELETE FROM outbox WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM outbox WHERE entityType = :entityType AND entityLocalId = :entityLocalId")
    suspend fun deleteForEntity(entityType: String, entityLocalId: String)

    @Query("""
        UPDATE outbox
        SET retryCount = retryCount + 1, lastError = :error
        WHERE id = :id
    """)
    suspend fun incrementRetry(id: String, error: String?)

    @Query("DELETE FROM outbox")
    suspend fun clearAll()
}