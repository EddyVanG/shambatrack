package com.example.agriapp.data.repository

import com.example.agriapp.core.util.UserSession
import com.example.agriapp.data.local.dao.MarketPriceDao
import com.example.agriapp.data.local.dao.PriceForecastDao
import com.example.agriapp.data.local.entity.MarketPriceEntity
import com.example.agriapp.data.local.entity.PriceForecastEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import javax.inject.Inject
import javax.inject.Singleton

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class PriceRepository @Inject constructor(
    private val marketPriceDao: MarketPriceDao,
    private val priceForecastDao: PriceForecastDao,
    private val userSession: UserSession
) {

    fun getPricesForCrop(cropId: String): Flow<List<MarketPriceEntity>> =
        userSession.region.flatMapLatest { region ->
            marketPriceDao.getPricesForCrop(cropId, region.name)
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