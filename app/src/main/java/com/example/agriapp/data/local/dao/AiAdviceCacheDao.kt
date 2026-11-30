package com.example.agriapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.agriapp.data.local.entity.AiAdviceCacheEntity

@Dao
interface AiAdviceCacheDao {

    @Query("""
        SELECT * FROM ai_advice_cache
        WHERE cacheKey = :cacheKey AND expiresAt > :now
        LIMIT 1
    """)
    suspend fun getValidCache(
        cacheKey: String,
        now: Long = System.currentTimeMillis()
    ): AiAdviceCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: AiAdviceCacheEntity)

    @Query("DELETE FROM ai_advice_cache WHERE expiresAt < :now")
    suspend fun deleteExpired(now: Long = System.currentTimeMillis())

    @Query("DELETE FROM ai_advice_cache")
    suspend fun deleteAll()
}