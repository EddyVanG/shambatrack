package com.example.agriapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.agriapp.data.local.entity.PriceForecastEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PriceForecastDao {

    @Query("""
        SELECT * FROM price_forecasts
        WHERE cropId = :cropId AND isDeleted = 0
        ORDER BY targetYear ASC, targetMonth ASC
    """)
    fun getForecastsForCrop(cropId: String): Flow<List<PriceForecastEntity>>

    @Query("""
        SELECT * FROM price_forecasts
        WHERE cropId = :cropId AND targetYear = :year AND targetMonth = :month
          AND (region IS NULL OR region = :region) AND isDeleted = 0
        ORDER BY region DESC LIMIT 1
    """)
    suspend fun getForecastForMonth(
        cropId: String,
        year: Int,
        month: Int,
        region: String?
    ): PriceForecastEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(forecasts: List<PriceForecastEntity>)

    @Query("DELETE FROM price_forecasts")
    suspend fun deleteAll()
}