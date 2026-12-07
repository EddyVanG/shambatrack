
package com.example.agriapp.ui.screens.weather

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agriapp.core.util.UserSession
import com.example.agriapp.data.repository.WeatherRepository
import com.example.agriapp.domain.model.WeatherSnapshot
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class WeatherUiState(
    val isLoading: Boolean = false,
    val snapshot: WeatherSnapshot? = null,
    val locationName: String = "Loading...",
    val error: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class WeatherViewModel @Inject constructor(
    private val weatherRepo: WeatherRepository,
    private val userSession: UserSession
) : ViewModel() {

    private val refreshRequests = MutableSharedFlow<Unit>(
        extraBufferCapacity = 1
    )

    val state: StateFlow<WeatherUiState> =
        userSession.region.flatMapLatest { region ->

            val invalidLocation =
                region.name.isBlank() ||
                        region.name.equals("Unknown", ignoreCase = true) ||
                        (region.lat == 0.0 && region.lon == 0.0) ||
                        region.lat !in -90.0..90.0 ||
                        region.lon !in -180.0..180.0

            if (invalidLocation) {

                flowOf(
                    WeatherUiState(
                        isLoading = false,
                        snapshot = null,
                        locationName = "Location unavailable",
                        error = "Your farm location is missing GPS coordinates. Please set your location and try again."
                    )
                )

            } else {

                merge(
                    flowOf(false),
                    refreshRequests.map { true }
                ).flatMapLatest { forceRefresh ->

                    flow {
                        emit(
                            WeatherUiState(
                                isLoading = true,
                                snapshot = null,
                                locationName = region.name,
                                error = null
                            )
                        )

                        try {
                            Log.d(
                                "WEATHER_DEBUG",
                                "Fetching weather for ${region.name}: " +
                                        "${region.lat}, ${region.lon}"
                            )

                            val snapshot = weatherRepo.fetchWeather(
                                regionKey = region.name,
                                latitude = region.lat,
                                longitude = region.lon,
                                forceRefresh = forceRefresh
                            )

                            emit(
                                WeatherUiState(
                                    isLoading = false,
                                    snapshot = snapshot,
                                    locationName = region.name,
                                    error = if (snapshot == null) {
                                        "Could not load weather. Check your internet connection and try again."
                                    } else {
                                        null
                                    }
                                )
                            )

                        } catch (exception: CancellationException) {
                            throw exception

                        } catch (exception: Exception) {
                            Log.e(
                                "WEATHER_DEBUG",
                                "Weather loading failed",
                                exception
                            )

                            emit(
                                WeatherUiState(
                                    isLoading = false,
                                    snapshot = null,
                                    locationName = region.name,
                                    error = "Unable to load weather. Please try again."
                                )
                            )
                        }
                    }
                }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = WeatherUiState(
                isLoading = true,
                locationName = "Loading location..."
            )
        )

    fun refreshWeather() {
        refreshRequests.tryEmit(Unit)
    }
}
