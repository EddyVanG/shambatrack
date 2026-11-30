package com.example.agriapp.data.local.seed

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// ---------- crops.json ----------
@Serializable
data class CropSeedRoot(val crops: List<CropSeed>)

@Serializable
data class CropSeed(
    val id: String,
    val name: String,
    val type: String,
    val growingDays: Int,
    val idealTempMin: Double,
    val idealTempMax: Double,
    val idealRainfallMin: Double,
    val idealRainfallMax: Double,
    val soilPhMin: Double,
    val soilPhMax: Double,
    val spacing: String,
    val seedRate: String,
    val imageResName: String? = null
)

// ---------- growing_steps.json ----------
@Serializable
data class GrowingStepSeedRoot(val steps: List<GrowingStepSeed>)

@Serializable
data class GrowingStepSeed(
    val id: String,
    val cropId: String,
    val weekNumber: Int,
    val stepName: String,
    val description: String,
    val inputRequired: String? = null,
    val inputQuantity: String? = null,
    val sortOrder: Int = 0
)

// ---------- market_prices.json ----------
@Serializable
data class MarketPriceSeedRoot(val prices: List<MarketPriceSeed>)

@Serializable
data class MarketPriceSeed(
    val id: String,
    val cropId: String,
    val year: Int,
    val month: Int,
    val averagePrice: Double,
    val region: String? = null,
    val source: String? = null
)

// ---------- advice_rules.json ----------
@Serializable
data class AdviceRulesSeedRoot(
    val version: Int,
    val rules: List<AdviceRuleSeed>
)

@Serializable
data class AdviceRuleSeed(
    val id: String,
    val cropId: String? = null,
    val stageWeeksMin: Int,
    val stageWeeksMax: Int,
    val condition: String,
    val advice: String,
    val priority: Int = 3,
    val category: String = "general"
)

// ---------- regions.json ----------
@Serializable
data class RegionSeedRoot(val regions: List<RegionSeed>)

@Serializable
data class RegionSeed(
    val name: String,
    val county: String,
    val latitude: Double,
    val longitude: Double,
    val zone: String
)