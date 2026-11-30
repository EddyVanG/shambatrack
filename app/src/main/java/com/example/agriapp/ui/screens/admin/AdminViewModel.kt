package com.example.agriapp.ui.screens.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agriapp.data.local.entity.CropEntity
import com.example.agriapp.data.repository.CropRepository
import com.example.agriapp.data.sync.SyncScheduler // <-- ADDED
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import javax.inject.Inject

@Serializable
data class AdminAnalytics(
    @SerialName("total_users") val totalUsers: Long = 0,
    @SerialName("total_crops_planted") val totalCrops: Long = 0,
    @SerialName("active_crops") val activeCrops: Long = 0
)

@Serializable
data class MarketPriceUploadRequest(
    val id: String,
    @SerialName("crop_id") val cropId: String,
    val year: Int,
    val month: Int,
    @SerialName("average_price") val averagePrice: Double,
    @SerialName("price_type") val priceType: String,
    @SerialName("updated_at") val updatedAt: Long
)

@HiltViewModel
class AdminViewModel @Inject constructor(
    private val supabase: SupabaseClient,
    private val cropRepo: CropRepository,
    private val syncScheduler: SyncScheduler // <-- ADDED
) : ViewModel() {

    val masterCrops: StateFlow<List<CropEntity>> = cropRepo.getAllCrops()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _analytics = MutableStateFlow(AdminAnalytics())
    val analytics: StateFlow<AdminAnalytics> = _analytics.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    init {
        fetchAnalytics()
    }

    fun fetchAnalytics() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val response = supabase.from("admin_analytics").select().decodeSingle<AdminAnalytics>()
                _analytics.value = response
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun uploadPrice(cropId: String, year: Int, month: Int, price: Double, type: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                // Use a deterministic ID so it overwrites the specific month instead of duplicating
                val deterministicId = "${cropId}_${year}_${month}"

                val newPrice = MarketPriceUploadRequest(
                    id = deterministicId,
                    cropId = cropId,
                    year = year,
                    month = month,
                    averagePrice = price,
                    priceType = type,
                    updatedAt = System.currentTimeMillis()
                )

                // Upsert instead of insert (updates if it exists)
                supabase.from("market_prices").upsert(newPrice)

                _message.value = "Price uploaded successfully!"

                // TRIGGER SYNC to pull it down to Room DB immediately
                syncScheduler.scheduleSync()

                onSuccess()
            } catch (e: Exception) {
                _message.value = "Failed: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearMessage() {
        _message.value = null
    }
}