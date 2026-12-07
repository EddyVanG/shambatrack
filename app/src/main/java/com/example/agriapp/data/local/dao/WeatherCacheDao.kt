
package com.example.agriapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.agriapp.data.local.entity.WeatherCacheEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WeatherCacheDao {

    @Query(
        "SELECT * FROM weather_cache " +
                "WHERE regionKey = :regionKey LIMIT 1"
    )
    suspend fun getCache(
        regionKey: String
    ): WeatherCacheEntity?

    @Query(
        "SELECT * FROM weather_cache " +
                "WHERE regionKey = :regionKey LIMIT 1"
    )
    fun getCacheFlow(
        regionKey: String
    ): Flow<WeatherCacheEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(
        cache: WeatherCacheEntity
    )

    @Query("DELETE FROM weather_cache WHERE expiresAt < :now")
    suspend fun deleteExpired(
        now: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM weather_cache")
    suspend fun deleteAll()
}
