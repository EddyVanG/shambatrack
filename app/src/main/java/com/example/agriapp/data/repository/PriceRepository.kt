package com.example.agriapp.data.repository

import com.example.agriapp.core.util.UserSession
import com.example.agriapp.data.local.dao.MarketPriceDao
import com.example.agriapp.data.local.dao.PriceForecastDao
import com.example.agriapp.data.local.entity.MarketPriceEntity
import com.example.agriapp.data.local.entity.PriceForecastEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PriceRepository @Inject constructor(
    private val marketPriceDao: MarketPriceDao,
    private val priceForecastDao: PriceForecastDao,
    private val userSession: UserSession // <-- INJECTED
) {

    // UPDATED: Automatically filters by the logged-in user's region
    fun getPricesForCrop(cropId: String): Flow<List<MarketPriceEntity>> {
        val currentRegion = userSession.currentRegion().name
        return marketPriceDao.getPricesForCrop(cropId, currentRegion)
    }

    fun getPricesForCropAndRegion(cropId: String, region: String): Flow<List<MarketPriceEntity>> =
        marketPriceDao.getPricesForCropAndRegion(cropId, region)

    suspend fun getPriceForMonth(
        cropId: String,
        year: Int,
        month: Int,
        region: String?
    ): MarketPriceEntity? = marketPriceDao.getPriceForMonth(cropId, year, month, region)

    fun getForecastsForCrop(cropId: String): Flow<List<PriceForecastEntity>> =
        priceForecastDao.getForecastsForCrop(cropId)

    suspend fun getForecastForMonth(
        cropId: String,
        year: Int,
        month: Int,
        region: String?
    ): PriceForecastEntity? = priceForecastDao.getForecastForMonth(cropId, year, month, region)
}