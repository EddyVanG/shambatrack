package com.example.agriapp.ui.screens.weather

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agriapp.data.repository.LocationRepository
import com.example.agriapp.data.repository.WeatherRepository
import com.example.agriapp.domain.model.WeatherSnapshot
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WeatherUiState(
    val isLoading: Boolean = false,
    val snapshot: WeatherSnapshot? = null,
    val regionName: String = "Nairobi",
    val error: String? = null,
    val isFromCache: Boolean = false
)

@HiltViewModel
class WeatherViewModel @Inject constructor(
    private val weatherRepo: WeatherRepository,
    private val locationRepo: LocationRepository
) : ViewModel() {

    private val _state = MutableStateFlow(WeatherUiState())
    val state: StateFlow<WeatherUiState> = _state.asStateFlow()

    init {
        loadWeather(forceRefresh = false)
    }

    fun loadWeather(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)

            val loc = locationRepo.getCurrentLocation()
            val region = loc?.regionName ?: DEFAULT_REGION
            val lat = loc?.latitude ?: DEFAULT_LAT
            val lng = loc?.longitude ?: DEFAULT_LNG

            val snapshot = weatherRepo.fetchWeather(
                regionKey = region,
                latitude = lat,
                longitude = lng,
                forceRefresh = forceRefresh
            )

            _state.value = WeatherUiState(
                isLoading = false,
                snapshot = snapshot,
                regionName = region,
                error = if (snapshot == null) "Could not load weather. Check connection." else null,
                isFromCache = snapshot?.isExpired == true
            )
        }
    }

    fun onRegionSelected(region: String) {
        viewModelScope.launch {
            locationRepo.saveLocation(
                latitude = latForRegion(region),
                longitude = lngForRegion(region),
                regionName = region,
                county = region,
                isManual = true
            )
            loadWeather(forceRefresh = true)
        }
    }

    // Rough centroids — expand later from regions.json
    private fun latForRegion(region: String): Double = when (region) {
        "Nairobi" -> -1.2864
        "Nakuru" -> -0.3031
        "Kiambu" -> -1.1714
        "Meru" -> 0.0500
        "Kisumu" -> -0.1000
        "Eldoret" -> 0.5167
        else -> DEFAULT_LAT
    }

    private fun lngForRegion(region: String): Double = when (region) {
        "Nairobi" -> 36.8172
        "Nakuru" -> 36.0800
        "Kiambu" -> 36.8356
        "Meru" -> 37.6500
        "Kisumu" -> 34.7500
        "Eldoret" -> 35.2833
        else -> DEFAULT_LNG
    }

    companion object {
        private const val DEFAULT_REGION = "Nairobi"
        private const val DEFAULT_LAT = -1.2864
        private const val DEFAULT_LNG = 36.8172

        val REGIONS = listOf(
            "Nairobi", "Nakuru", "Kiambu", "Meru",
            "Kisumu", "Eldoret", "Nyeri", "Machakos"
        )
    }
}