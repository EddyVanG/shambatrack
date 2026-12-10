package com.example.agriapp.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class OpenMeteoResponse(
    val latitude: Double,
    val longitude: Double,
    val timezone: String? = null,
    @SerialName("daily")
    val daily: DailyDto? = null,
    @SerialName("current")
    val current: CurrentDto? = null
)

@Serializable
data class DailyDto(
    val time: List<String> = emptyList(),
    @SerialName("temperature_2m_max")
    val temperatureMax: List<Double> = emptyList(),
    @SerialName("temperature_2m_min")
    val temperatureMin: List<Double> = emptyList(),
    @SerialName("precipitation_sum")
    val precipitationSum: List<Double> = emptyList(),
    @SerialName("precipitation_probability_max")
    val precipitationProbabilityMax: List<Int> = emptyList(),
    @SerialName("windspeed_10m_max")
    val windspeedMax: List<Double> = emptyList(),
    @SerialName("uv_index_max")
    val uvIndexMax: List<Double> = emptyList(),
    @SerialName("relative_humidity_2m_mean")
    val humidityMean: List<Int> = emptyList(),
    @SerialName("weather_code")
    val weatherCode: List<Int> = emptyList(),
    @SerialName("et0_fao_evapotranspiration")
    val et0: List<Double> = emptyList()
)

@Serializable
data class CurrentDto(
    @SerialName("temperature_2m")
    val temperature: Double? = null,
    @SerialName("relative_humidity_2m")
    val humidity: Int? = null,
    @SerialName("wind_speed_10m")
    val windSpeed: Double? = null,
    @SerialName("weather_code")
    val weatherCode: Int? = null
)
