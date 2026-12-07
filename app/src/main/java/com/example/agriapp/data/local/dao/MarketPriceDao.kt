package com.example.agriapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.agriapp.data.local.entity.MarketPriceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MarketPriceDao {

    @Query("""
        SELECT * FROM market_prices
        WHERE cropId = :cropId
          AND (
              region IS NULL
              OR (region != '' AND (region = :region OR :region LIKE '%' || region || '%'))
          )
          AND isDeleted = 0
        ORDER BY year ASC, month ASC
    """)
    fun getPricesForCrop(cropId: String, region: String): Flow<List<MarketPriceEntity>>

    @Query("""
        SELECT * FROM market_prices
        WHERE cropId = :cropId AND region = :region AND isDeleted = 0
        ORDER BY year ASC, month ASC
    """)
    fun getPricesForCropAndRegion(cropId: String, region: String): Flow<List<MarketPriceEntity>>

    @Query("""
        SELECT * FROM market_prices
        WHERE cropId = :cropId AND year = :year AND month = :month
          AND (region IS NULL OR region = :region) AND isDeleted = 0
        ORDER BY region DESC LIMIT 1
    """)
    suspend fun getPriceForMonth(
        cropId: String,
        year: Int,
        month: Int,
        region: String?
    ): MarketPriceEntity?

    @Query("SELECT COUNT(*) FROM market_prices WHERE cropId = :cropId")
    suspend fun countForCrop(cropId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(prices: List<MarketPriceEntity>)

    @Query("DELETE FROM market_prices")
    suspend fun deleteAll()
}