package com.example.agriapp.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class WeatherDay(
    val dateIso: String,
    val tempMin: Double,
    val tempMax: Double,
    val rainfallMm: Double,
    val rainProbability: Int,
    val windSpeedKmh: Double,
    val uvIndex: Double,
    val humidity: Int,
    val weatherCode: Int = 0,
    // FAO-56 reference evapotranspiration in mm/day; nullable for older cached forecasts.
    val et0Mm: Double? = null
)

@Serializable
data class WeatherSnapshot(
    val regionKey: String,
    val latitude: Double,
    val longitude: Double,
    val currentTemp: Double? = null,
    val currentHumidity: Int? = null,
    val currentWind: Double? = null,
    val currentCode: Int? = null,
    val days: List<WeatherDay> = emptyList(),
    val fetchedAt: Long,
    val expiresAt: Long
) {
    val isExpired: Boolean
        get() = System.currentTimeMillis() > expiresAt
}
