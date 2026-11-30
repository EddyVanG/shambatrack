package com.example.agriapp.data.repository

import com.example.agriapp.core.util.UserSession
import com.example.agriapp.data.local.dao.ActivityLogDao
import com.example.agriapp.data.local.dao.CategorySum
import com.example.agriapp.data.local.dao.CropProfit
import com.example.agriapp.data.local.dao.SaleDao
import com.example.agriapp.data.local.dao.UserCropDao
import com.example.agriapp.data.local.entity.UserCropEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReportRepository @Inject constructor(
    private val userCropDao: UserCropDao,
    private val activityDao: ActivityLogDao,
    private val saleDao: SaleDao,
    private val userSession: UserSession
) {

    data class CropFinancialSummary(
        val userCrop: UserCropEntity,
        val totalCost: Double,
        val totalRevenue: Double
    ) {
        val netProfit: Double get() = totalRevenue - totalCost
        val isProfit: Boolean get() = netProfit >= 0
        val roiPercent: Double
            get() = if (totalCost > 0.0) (netProfit / totalCost) * 100.0 else 0.0
    }

    /**
     * Combined stream of cost + revenue for a single crop.
     */
    fun getFinancialSummary(userCrop: UserCropEntity): Flow<CropFinancialSummary> =
        combine(
            activityDao.getTotalCost(userCrop.id),
            saleDao.getTotalRevenue(userCrop.id)
        ) { cost, revenue ->
            CropFinancialSummary(userCrop, cost, revenue)
        }

    fun getCostBreakdown(userCropId: String): Flow<List<CategorySum>> =
        activityDao.getCostByCategory(userCropId)

    /**
     * Profit comparison across all user's crops.
     */
    fun compareAllCrops(): Flow<List<CropProfit>> =
        userCropDao.getCropProfitSummary(userSession.currentUserId())

    /**
     * Farm-wide totals.
     */
    data class FarmTotals(
        val totalCost: Double,
        val totalRevenue: Double,
        val netProfit: Double
    )

    fun getFarmTotals(): Flow<FarmTotals> =
        compareAllCrops().map { list ->
            FarmTotals(
                totalCost = list.sumOf { it.totalCost },
                totalRevenue = list.sumOf { it.totalRevenue },
                netProfit = list.sumOf { it.netProfit }
            )
        }
}