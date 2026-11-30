package com.example.agriapp.data.local.seed

import android.content.Context
import kotlinx.serialization.json.Json
import java.io.InputStream

class AssetJsonParser(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
    }

    private fun readAsset(filename: String): String =
        context.assets.open(filename).bufferedReader().use { it.readText() }
    fun parseCrops(): List<CropSeed> =
        json.decodeFromString<CropSeedRoot>(readAsset("crops.json")).crops

    fun parseGrowingSteps(): List<GrowingStepSeed> =
        json.decodeFromString<GrowingStepSeedRoot>(readAsset("growing_steps.json")).steps

    fun parseMarketPrices(): List<MarketPriceSeed> =
        json.decodeFromString<MarketPriceSeedRoot>(readAsset("market_prices.json")).prices

    fun parseAdviceRules(): AdviceRulesSeedRoot =
        json.decodeFromString<AdviceRulesSeedRoot>(readAsset("advice_rules.json"))

    fun parseRegions(): List<RegionSeed> =
        json.decodeFromString<RegionSeedRoot>(readAsset("regions.json")).regions
}