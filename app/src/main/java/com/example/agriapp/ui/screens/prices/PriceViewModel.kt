package com.example.agriapp.ui.screens.prices

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agriapp.core.constants.CropConstants
import com.example.agriapp.data.local.entity.CropEntity
import com.example.agriapp.data.local.entity.MarketPriceEntity
import com.example.agriapp.data.repository.CropRepository
import com.example.agriapp.data.repository.PriceRepository
import com.example.agriapp.data.sync.SyncScheduler // <-- ADDED
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class PriceTrend(
    val current: Double,
    val previous: Double,
    val percentChange: Double,
    val isUp: Boolean
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PriceViewModel @Inject constructor(
    private val priceRepo: PriceRepository,
    cropRepo: CropRepository,
    private val syncScheduler: SyncScheduler // <-- INJECTED
) : ViewModel() {

    val crops: StateFlow<List<CropEntity>> = cropRepo.getAllCrops()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _selectedCropId = MutableStateFlow(CropConstants.CROP_POTATOES)
    val selectedCropId: StateFlow<String> = _selectedCropId.asStateFlow()

    val prices: StateFlow<List<MarketPriceEntity>> = _selectedCropId
        .flatMapLatest { cropId -> priceRepo.getPricesForCrop(cropId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun onCropSelected(cropId: String) {
        _selectedCropId.value = cropId
    }

    // --- ADDED REFRESH FUNCTION ---
    fun refreshPrices() {
        syncScheduler.scheduleSync()
    }

    /**
     * Compares average of last 3 months vs previous 3 months.
     */
    fun trendFor(prices: List<MarketPriceEntity>): PriceTrend? {
        if (prices.size < 6) return null
        val sorted = prices.sortedWith(
            compareBy<MarketPriceEntity> { it.year }.thenBy { it.month }
        )
        val last3 = sorted.takeLast(3).map { it.averagePrice }.average()
        val prev3 = sorted.dropLast(3).takeLast(3).map { it.averagePrice }.average()
        if (prev3 == 0.0) return null
        val change = ((last3 - prev3) / prev3) * 100.0
        return PriceTrend(
            current = last3,
            previous = prev3,
            percentChange = change,
            isUp = change >= 0
        )
    }

    /**
     * Formats prices into chart data: "MMM yy" -> price.
     */
    fun chartDataFor(prices: List<MarketPriceEntity>): List<Pair<String, Double>> {
        val monthShort = listOf(
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
        )
        return prices
            .sortedWith(compareBy({ it.year }, { it.month }))
            .takeLast(18) // last 18 months for readability
            .map { p ->
                val lbl = "${monthShort[(p.month - 1).coerceIn(0, 11)]} ${p.year % 100}"
                lbl to p.averagePrice
            }
    }
}