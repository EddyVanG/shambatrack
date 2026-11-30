package com.example.agriapp.data.local.dao

data class CategorySum(
    val category: String,
    val total: Double
)

data class MonthSum(
    val year: Int,
    val month: Int,
    val total: Double
)

data class CropProfit(
    val userCropId: String,
    val cropId: String,
    val displayName: String,
    val totalCost: Double,
    val totalRevenue: Double
) {
    val netProfit: Double get() = totalRevenue - totalCost
}